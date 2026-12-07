package com.example.data

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.Charset
import java.util.Locale

private const val TAG = "SchoolWebsiteParser"
private const val MAX_HTML_BYTES = 350_000

data class SchoolSiteCandidate(
    val name: String,
    val websiteUrl: String,
    val addressHint: String
)

data class FetchedSchoolPages(
    val normalizedBaseUrl: String,
    val discoveredScheduleUrls: List<String>,
    val combinedVisibleText: String
)

object SchoolWebsiteParser {

    private val scheduleKeywords = listOf(
        "распис", "урок", "занят", "звонк", "учител", "педагог", "кабинет", "преподав",
        "сотрудник", "состав", "учебн", "класс", "ученик", "школьник",
        "schedule", "timetable", "teachers", "sveden/employees", "sveden/education",
        "employees", "pedagog", "raspisanie", "uchenik"
    )

    private val prioritySubpaths = listOf(
        "/raspisanie",
        "/schedule",
        "/sveden/employees",
        "/sveden/education"
    )

    fun normalizeAndValidatePublicUrl(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return null
        val withScheme = if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }

        return try {
            val url = URL(withScheme)
            val protocol = url.protocol.lowercase(Locale.ROOT)
            if (protocol != "http" && protocol != "https") return null
            val host = url.host.lowercase(Locale.ROOT)
            if (host.isBlank() ||
                host == "localhost" ||
                host.endsWith(".local") ||
                host.endsWith(".internal")
            ) {
                return null
            }
            if (isDisallowedIpLiteral(host)) return null
            url.toString()
        } catch (_: Exception) {
            null
        }
    }

    private fun isDisallowedIpLiteral(host: String): Boolean {
        val clean = host.removePrefix("[").removeSuffix("]")
        val ipv4Regex = Regex("^(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})$")
        val match = ipv4Regex.matchEntire(clean)
        if (match != null) {
            val a = match.groupValues[1].toIntOrNull() ?: return true
            val b = match.groupValues[2].toIntOrNull() ?: return true
            return a == 127 || a == 10 || a == 0 ||
                (a == 169 && b == 254) ||
                (a == 172 && b in 16..31) ||
                (a == 192 && b == 168)
        }
        return clean == "::1" || clean.startsWith("fe80:") || clean.startsWith("fc") || clean.startsWith("fd")
    }

    private fun isResolvedHostPublic(url: URL): Boolean {
        return try {
            val addrs = InetAddress.getAllByName(url.host)
            addrs.isNotEmpty() && addrs.none { addr ->
                addr.isAnyLocalAddress ||
                    addr.isLoopbackAddress ||
                    addr.isLinkLocalAddress ||
                    addr.isSiteLocalAddress ||
                    addr.isMulticastAddress
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun sameSchoolSiteHost(a: String, b: String): Boolean {
        val normA = a.lowercase(Locale.ROOT).removePrefix("www.")
        val normB = b.lowercase(Locale.ROOT).removePrefix("www.")
        return normA == normB
    }

    suspend fun searchSchoolWebsites(schoolQuery: String): List<SchoolSiteCandidate> = withContext(Dispatchers.IO) {
        val clean = schoolQuery.trim()
        if (clean.isEmpty()) return@withContext emptyList()
        var conn: HttpURLConnection? = null
        try {
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val apiUrl = "https://nominatim.openstreetmap.org/search?q=$encoded&format=json&extratags=1&addressdetails=1&limit=8"
            conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("User-Agent", "DoskaDZ-SchoolHelper/3.0")
                setRequestProperty("Accept-Language", "ru-RU,ru;q=0.9")
            }
            if (conn.responseCode != 200) return@withContext emptyList()
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val arr = JSONArray(body)
            val candidates = mutableListOf<SchoolSiteCandidate>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val extratags = obj.optJSONObject("extratags")
                val rawSite = extratags?.optString("website")
                    ?.ifBlank { extratags.optString("contact:website") }
                    ?.ifBlank { extratags.optString("url") }
                    .orEmpty()
                val validSite = normalizeAndValidatePublicUrl(rawSite)
                if (validSite != null) {
                    val displayName = obj.optString("display_name").take(140)
                    val title = obj.optString("name").ifBlank { clean }.take(80)
                    candidates.add(
                        SchoolSiteCandidate(
                            name = title,
                            websiteUrl = validSite,
                            addressHint = displayName
                        )
                    )
                }
            }
            candidates.distinctBy { it.websiteUrl }
        } catch (e: Exception) {
            Log.w(TAG, "School website lookup failed", e)
            emptyList()
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun fetchSchoolPages(rawUrl: String): FetchedSchoolPages = withContext(Dispatchers.IO) {
        val validated = normalizeAndValidatePublicUrl(rawUrl)
            ?: throw IllegalArgumentException("Некорректный или небезопасный адрес сайта школы.")

        val rootUrl = URL(validated)
        require(isResolvedHostPublic(rootUrl)) { "Адрес сайта недоступен или является локальным." }

        val mainPage = downloadHtmlWithRedirects(rootUrl)
            ?: throw IllegalStateException("Не удалось открыть сайт $validated (проверьте ссылку или доступность сайта).")

        val finalRootUrl = mainPage.first
        val mainHtml = mainPage.second

        val anchorLinks = extractSameHostLinks(finalRootUrl, mainHtml)
        val fallbackOrigin = "${finalRootUrl.protocol}://${finalRootUrl.host}"
        val probedLinks = prioritySubpaths.mapNotNull { path ->
            normalizeAndValidatePublicUrl("$fallbackOrigin$path")
        }

        val candidateLinks = (anchorLinks + probedLinks)
            .distinct()
            .filter { it != finalRootUrl.toString() && it != validated }
            .take(5)

        val sb = StringBuilder()
        sb.appendLine("=== СТРАНИЦА ШКОЛЫ ($finalRootUrl) ===")
        val mainText = stripHtmlToReadableText(mainHtml)
        sb.appendLine(mainText.take(14_000))

        val loadedUrls = mutableListOf<String>()
        candidateLinks.forEach { link ->
            try {
                val subUrl = URL(link)
                if (isResolvedHostPublic(subUrl)) {
                    val subPage = downloadHtmlWithRedirects(subUrl)
                    if (subPage != null) {
                        val subText = stripHtmlToReadableText(subPage.second)
                        if (subText.length >= 80) {
                            loadedUrls.add(subPage.first.toString())
                            sb.appendLine("\n=== РАЗДЕЛ (${subPage.first}) ===")
                            sb.appendLine(subText.take(11_000))
                        }
                    }
                }
            } catch (_: Exception) {
            }
        }

        val combined = sb.toString().trim()
        if (combined.length < 120) {
            throw IllegalStateException("Сайт открылся, но текст на странице нечитаем или загружается только через JavaScript. Вставьте текст или скриншот вручную.")
        }

        FetchedSchoolPages(
            normalizedBaseUrl = finalRootUrl.toString(),
            discoveredScheduleUrls = loadedUrls,
            combinedVisibleText = combined.take(36_000)
        )
    }

    private fun downloadHtmlWithRedirects(startUrl: URL): Pair<URL, String>? {
        var currentUrl = startUrl
        for (hop in 0..3) {
            var conn: HttpURLConnection? = null
            try {
                conn = (currentUrl.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 6000
                    readTimeout = 8000
                    instanceFollowRedirects = false
                    setRequestProperty(
                        "User-Agent",
                        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Mobile Safari/537.36"
                    )
                    setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                    setRequestProperty("Accept-Language", "ru-RU,ru;q=0.9,en;q=0.5")
                }
                val code = conn.responseCode
                if (code in listOf(301, 302, 303, 307, 308)) {
                    val location = conn.getHeaderField("Location").orEmpty()
                    if (location.isBlank()) return null
                    val nextStr = normalizeAndValidatePublicUrl(URL(currentUrl, location).toString()) ?: return null
                    val nextUrl = URL(nextStr)
                    if (!isResolvedHostPublic(nextUrl)) return null
                    currentUrl = nextUrl
                    continue
                }
                if (code !in 200..299) return null
                val rawBytes = readBoundedBytes(conn)
                if (rawBytes.isEmpty()) return null
                val charset = detectCharset(conn.contentType, rawBytes)
                return currentUrl to String(rawBytes, charset)
            } catch (e: Exception) {
                Log.d(TAG, "Fetch failed for $currentUrl: ${e.message}")
                return null
            } finally {
                conn?.disconnect()
            }
        }
        return null
    }

    private fun readBoundedBytes(conn: HttpURLConnection): ByteArray {
        val buffer = ByteArray(8192)
        val out = ByteArrayOutputStream()
        conn.inputStream.use { input ->
            var total = 0
            while (total < MAX_HTML_BYTES) {
                val read = input.read(buffer, 0, minOf(buffer.size, MAX_HTML_BYTES - total))
                if (read <= 0) break
                out.write(buffer, 0, read)
                total += read
            }
        }
        return out.toByteArray()
    }

    private fun detectCharset(contentType: String?, bytes: ByteArray): Charset {
        val header = contentType.orEmpty().lowercase(Locale.ROOT)
        if ("windows-1251" in header || "cp1251" in header) {
            return runCatching { Charset.forName("windows-1251") }.getOrDefault(Charsets.UTF_8)
        }
        val headAscii = String(bytes, 0, minOf(bytes.size, 4096), Charsets.ISO_8859_1).lowercase(Locale.ROOT)
        if ("charset=windows-1251" in headAscii || "charset=\"windows-1251\"" in headAscii || "cp1251" in headAscii) {
            return runCatching { Charset.forName("windows-1251") }.getOrDefault(Charsets.UTF_8)
        }
        return Charsets.UTF_8
    }

    private fun extractSameHostLinks(baseUrl: URL, html: String): List<String> {
        val anchorRegex = Regex(
            """<a\s+[^>]*href\s*=\s*["']([^"']+)["'][^>]*>(.*?)</a>""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )
        val scored = mutableListOf<Pair<Int, String>>()
        anchorRegex.findAll(html).forEach { match ->
            val href = match.groupValues[1].trim()
            if (href.startsWith("#") || href.startsWith("javascript:", true) || href.startsWith("mailto:", true)) {
                return@forEach
            }
            val label = match.groupValues[2].replace(Regex("<[^>]+>"), " ").trim()
            val combined = "$href $label".lowercase(Locale.ROOT)
            val hits = scheduleKeywords.count { it in combined }
            if (hits > 0) {
                try {
                    val resolved = URL(baseUrl, href)
                    if (sameSchoolSiteHost(resolved.host, baseUrl.host)) {
                        val valid = normalizeAndValidatePublicUrl(resolved.toString())
                        if (valid != null && !valid.endsWith(".jpg", true) && !valid.endsWith(".png", true)) {
                            scored.add(hits to valid)
                        }
                    }
                } catch (_: Exception) {
                }
            }
        }
        return scored.sortedByDescending { it.first }.map { it.second }.distinct()
    }

    private fun stripHtmlToReadableText(html: String): String {
        return html
            .replace(Regex("<script[^>]*>.*?</script>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
            .replace(Regex("<style[^>]*>.*?</style>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
            .replace(Regex("</(tr|p|div|li|h1|h2|h3|h4|h5|section|br)>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("<(td|th)[^>]*>", RegexOption.IGNORE_CASE), " | ")
            .replace(Regex("<[^>]+>"), " ")
            .replace("&nbsp;", " ")
            .replace("&quot;", "\"")
            .replace("&laquo;", "«")
            .replace("&raquo;", "»")
            .replace("&mdash;", "—")
            .replace("&ndash;", "–")
            .replace("&amp;", "&")
            .replace(Regex("[ \\t]+"), " ")
            .replace(Regex("\\n\\s*\\n+"), "\n")
            .trim()
    }
}

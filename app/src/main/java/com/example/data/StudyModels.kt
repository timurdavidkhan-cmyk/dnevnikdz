package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp
import java.util.Calendar

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class Lesson(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dayOfWeek: Long = 1L,
    val orderIndex: Long = 1L,
    val subject: String = "",
    val startTime: String = "09:00",
    val endTime: String = "09:45",
    val room: String = "",
    val teacher: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HomeworkItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subject: String = "",
    val title: String = "",
    val details: String = "",
    val aiHelp: String = "",
    val localPhotoPath: String = "",
    val sourceType: String = "manual",
    val targetDayOfWeek: Long = 0L,
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val className: String = "",
    val institution: String = "",
    val schoolWebsiteUrl: String = "",
    val points: Long = 0L,
    val favoriteStickerId: String = "starter",
    val unlockedStickers: List<String> = listOf("starter"),
    val equippedTitle: String = "Новичок",
    val unlockedTitles: List<String> = listOf("Новичок"),
    val activeThemeId: String = "chalkboard",
    val unlockedThemes: List<String> = listOf("chalkboard"),
    val avatarFrameId: String = "none",
    val unlockedFrames: List<String> = listOf("none"),
    val role: String = "student",
    val blocked: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val className: String = "",
    val institution: String = "",
    val points: Long = 0L,
    val stickersCount: Long = 1L,
    val badgeEmoji: String = "⭐",
    val badgeTitle: String = "Новичок",
    @get:PropertyName("isPublic")
    @PropertyName("isPublic")
    val isPublic: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TextbookItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subject: String = "",
    val title: String = "",
    val author: String = "",
    val grade: String = "",
    val fileUriOrUrl: String = "",
    val localPhotoPath: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val senderName: String = "",
    val message: String = "",
    val adminReply: String = "",
    val status: String = "open",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class HomeworkSource(val wireValue: String, val labelRu: String) {
    CAMERA("camera", "С доски (камера)"),
    GALLERY("gallery", "Из галереи"),
    MANUAL("manual", "Вручную");

    companion object {
        fun fromWire(value: String): HomeworkSource =
            entries.firstOrNull { it.wireValue == value } ?: MANUAL
    }
}

data class LiveStudyStatus(
    val dayOfWeek: Int,
    val dayLabel: String,
    val statusBadge: String,
    val isLessonActive: Boolean,
    val currentLesson: Lesson?,
    val nextLesson: Lesson?,
    val nextLessonDayLabel: String?,
    val minutesRemaining: Int?,
    val minutesUntilNext: Int?,
    val lessonProgress: Float,
    val highlightedHomework: HomeworkItem?,
    val activeHomeworkCount: Int
)

data class DiaryLessonDraft(
    val orderIndex: Int,
    val subject: String,
    val startTime: String,
    val endTime: String,
    val room: String = "",
    val teacher: String = "",
    val homeworkSummary: String = "",
    val dayOfWeek: Int = 0
)

data class TeacherDirectoryEntry(
    val subject: String,
    val teacherName: String,
    val room: String = ""
)

data class SchoolWebsiteParseResult(
    val schoolTitle: String,
    val sourceUrl: String,
    val discoveredScheduleUrls: List<String>,
    val lessons: List<DiaryLessonDraft>,
    val teachers: List<TeacherDirectoryEntry>
)

data class StickerDef(
    val id: String,
    val emoji: String,
    val title: String,
    val description: String,
    val requiredPoints: Int,
    val accentHex: Long
)

object StickerCatalog {
    val all: List<StickerDef> = listOf(
        StickerDef("starter", "🎒", "Первооткрыватель", "Заполни профиль ученика", 0, 0xFF1E3A34),
        StickerDef("photo_hunter", "📸", "Снайпер доски", "Загрузи первое ДЗ по фото", 20, 0xFFB45309),
        StickerDef("schedule_lord", "🗓️", "Мастер расписания", "Загрузи уроки из дневника или сайта", 50, 0xFF2E6B5E),
        StickerDef("punctual", "⏰", "Без опозданий", "Настрой дорогу и будильник в школу", 80, 0xFF0F766E),
        StickerDef("bookworm", "📚", "Книгочей", "Добавь свой учебник или изучи шпаргалки", 110, 0xFF7C2D12),
        StickerDef("snake_pro", "🐍", "Повелитель Змейки", "Сыграй в классическую Змейку", 140, 0xFF15803D),
        StickerDef("grandmaster", "♟️", "Гроссмейстер", "Сыграй партию в Шахматы или Шашки", 180, 0xFF1D4ED8),
        StickerDef("gold_star", "🌟", "Звезда класса", "Набери 250+ учебных баллов", 250, 0xFFD97706),
        StickerDef("legend", "👑", "Легенда школы", "Особая награда или 500+ баллов", 500, 0xFF9333EA)
    )

    fun byId(id: String): StickerDef = all.firstOrNull { it.id == id } ?: all.first()
}

data class CheatSheetItem(
    val id: String,
    val subject: String,
    val title: String,
    val summary: String,
    val content: String
)

object CheatSheetsCatalog {
    val items: List<CheatSheetItem> = listOf(
        CheatSheetItem(
            id = "alg_quad",
            subject = "Алгебра",
            title = "Квадратные уравнения и ФСУ",
            summary = "Дискриминант, Виет, разность квадратов",
            content = """
                • ax² + bx + c = 0:
                  D = b² - 4ac
                  x₁,₂ = (-b ± √D) / (2a)
                • Теорема Виета (при a = 1):
                  x₁ + x₂ = -b,  x₁ · x₂ = c
                • Формулы сокращённого умножения:
                  (a ± b)² = a² ± 2ab + b²
                  a² - b² = (a - b)(a + b)
                  a³ ± b³ = (a ± b)(a² ∓ ab + b²)
                • Степени и логарифмы:
                  aᵐ · aⁿ = aᵐ⁺ⁿ,  (aᵐ)ⁿ = aᵐⁿ
            """.trimIndent()
        ),
        CheatSheetItem(
            id = "geom_tri",
            subject = "Геометрия",
            title = "Площади фигур и тригонометрия",
            summary = "Треугольники, круг, sin/cos/tg",
            content = """
                • Треугольник:
                  S = ½ · a · h  |  S = ½ · a · b · sin(γ)
                  Теорема Пифагора: c² = a² + b²
                  Теорема косинусов: c² = a² + b² - 2ab·cos(γ)
                  Теорема синусов: a/sinα = b/sinβ = c/sinγ = 2R
                • Круг и окружность:
                  C = 2πR,  S = πR²
                • Таблица углов:
                  sin 30° = ½,  sin 45° = √2/2,  sin 60° = √3/2
                  cos 30° = √3/2,  cos 45° = √2/2,  cos 60° = ½
                  sin²α + cos²α = 1
            """.trimIndent()
        ),
        CheatSheetItem(
            id = "phys_mech",
            subject = "Физика",
            title = "Механика, электричество и законы Ньютона",
            summary = "v, F=ma, закон Ома, работа и мощность",
            content = """
                • Кинематика:
                  S = v₀t + at²/2,  v = v₀ + at
                • Динамика:
                  F = ma,  Fтяж = mg (g ≈ 9.8 м/с²)
                  Fтр = μN,  p = mv (импульс)
                • Энергия:
                  Eк = mv²/2,  Eп = mgh,  A = F·S·cosα,  N = A/t
                • Электричество:
                  Закон Ома: I = U / R
                  Мощность: P = U · I = I²R
                  Количество теплоты: Q = I²Rt
            """.trimIndent()
        ),
        CheatSheetItem(
            id = "chem_base",
            subject = "Химия",
            title = "Моль, растворы и классы веществ",
            summary = "n = m/M, массовая доля, pH, ОВР",
            content = """
                • Основные формулы:
                  n = m / M (количество вещества, моль)
                  n = V / Vm (Vm = 22.4 л/моль при н.у.)
                  n = N / Nₐ (Nₐ = 6.02·10²³ моль⁻¹)
                  ω = m(вещества) / m(раствора) · 100%
                • Классы неорганических веществ:
                  Оксиды (основные, кислотные, амфотерные)
                  Кислоты: HCl, H₂SO₄, HNO₃, H₃PO₄
                  Основания: NaOH, KOH, Ca(OH)₂
                • Окислительно-восстановительные реакции:
                  Отдал электроны → окислился (восстановитель)
                  Принял электроны → восстановился (окислитель)
            """.trimIndent()
        ),
        CheatSheetItem(
            id = "rus_orth",
            subject = "Русский язык",
            title = "Корни с чередованием, Н/НН и запятые",
            summary = "Главные правила для диктантов и ОГЭ/ЕГЭ",
            content = """
                • Чередующиеся гласные:
                  -гар-/-гор- (без ударения О), -зар-/-зор- (без ударения А)
                  -кас-/-кос-, -лаг-/-лож-, -раст-/-ращ-/-рос-
                  -бер-/-бир-, -мер-/-мир-, -тер-/-тир- (есть суффикс А → И)
                • Н и НН в причастиях и прилагательных:
                  НН: есть приставка (кроме не-), зависимые слова, суффиксы -ова-/-ева-, совершенный вид
                  Исключения: стеклянный, оловянный, деревянный; ветреный (но безветренный)
                • Пунктуация:
                  Причастный оборот обособляется, если стоит ПОСЛЕ определяемого слова.
                  Деепричастный оборот обособляется всегда (кроме фразеологизмов).
            """.trimIndent()
        ),
        CheatSheetItem(
            id = "eng_tenses",
            subject = "Английский язык",
            title = "12 времён, Conditionals и артикли",
            summary = "Simple / Continuous / Perfect + условные",
            content = """
                • Simple: факт / привычка (V / V+s; V₂/Ved; will + V)
                • Continuous: процесс в момент (am/is/are + V-ing; was/were + V-ing)
                • Perfect: результат к моменту (have/has + V₃; had + V₃)
                • Conditionals:
                  0: If + Present, Present (факты)
                  1: If + Present, will + V (реально в будущем)
                  2: If + Past, would + V (воображаемое сейчас)
                  3: If + Past Perfect, would have + V₃ (прошлое)
            """.trimIndent()
        ),
        CheatSheetItem(
            id = "hist_dates",
            subject = "История",
            title = "Ключевые даты и эпохи",
            summary = "Древняя Русь, реформы, XIX–XX века",
            content = """
                • 862 — Призвание варягов; 882 — Объединение Киева и Новгорода (Олег)
                • 988 — Крещение Руси (князь Владимир)
                • 1242 — Ледовое побоище (Александр Невский)
                • 1380 — Куликовская битва (Дмитрий Донской)
                • 1480 — Стояние на реке Угре, освобождение от ордынской зависимости
                • 1703 — Основание Санкт-Петербурга (Пётр I)
                • 1812 — Отечественная война, Бородино
                • 1861 — Отмена крепостного права (Александр II)
                • 1941–1945 — Великая Отечественная война
                • 1961 (12 апреля) — Первый полёт человека в космос (Ю. Гагарин)
            """.trimIndent()
        ),
        CheatSheetItem(
            id = "info_bin",
            subject = "Информатика",
            title = "Степени двойки, логика и Python",
            summary = "Биты/байты, алгебра логики, алгоритмы",
            content = """
                • Степени двойки:
                  2¹=2, 2²=4, 2³=8, 2⁴=16, 2⁵=32, 2⁶=64, 2⁷=128, 2⁸=256, 2⁹=512, 2¹⁰=1024
                • Единицы информации:
                  1 байт = 8 бит; 1 Кбайт = 1024 байта; 1 Мбайт = 1024 Кбайт
                • Алгебра логики:
                  НЕ (¬): инверсия | И (∧): 1 только при 1 и 1 | ИЛИ (∨): 0 только при 0 и 0
                  Импликация (A → B) = ¬A ∨ B
                • Python:
                  a // b (целочисленное деление), a % b (остаток), a ** b (степень)
                  bin(x), oct(x), hex(x), int("1010", 2)
            """.trimIndent()
        )
    )
}

object ScheduleTimeUtils {
    private val timeRegex = Regex("^([01][0-9]|2[0-3]):[0-5][0-9]$")
    private val looseTimeRegex = Regex("([01]?[0-9]|2[0-3])[:.]([0-5][0-9])")

    fun isValidTime(time: String): Boolean = timeRegex.matches(time.trim())

    fun normalizeTime(raw: String): String? {
        val match = looseTimeRegex.find(raw.trim()) ?: return null
        val h = match.groupValues[1].toIntOrNull()?.coerceIn(0, 23) ?: return null
        val m = match.groupValues[2].toIntOrNull()?.coerceIn(0, 59) ?: return null
        return "%02d:%02d".format(h, m)
    }

    fun formatMinutes(totalMinutes: Int): String {
        val wrapped = ((totalMinutes % 1440) + 1440) % 1440
        val h = wrapped / 60
        val m = wrapped % 60
        return "%02d:%02d".format(h, m)
    }

    fun defaultSlotForIndex(orderIndex: Int): Pair<String, String> {
        val presets = listOf(
            "08:30" to "09:15",
            "09:25" to "10:10",
            "10:30" to "11:15",
            "11:25" to "12:10",
            "12:20" to "13:05",
            "13:15" to "14:00",
            "14:10" to "14:55",
            "15:05" to "15:50"
        )
        return presets.getOrElse((orderIndex - 1).coerceIn(0, presets.lastIndex)) {
            val startMin = 8 * 60 + 30 + (orderIndex - 1).coerceAtLeast(0) * 55
            formatMinutes(startMin) to formatMinutes(startMin + 45)
        }
    }

    fun parseQuickTextSchedule(rawText: String): List<DiaryLessonDraft> {
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val result = mutableListOf<DiaryLessonDraft>()
        lines.forEachIndexed { idx, line ->
            val orderMatch = Regex("^(\\d{1,2})[.):\\s-]+(.+)$").find(line)
            val order = orderMatch?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(1, 15) ?: (idx + 1).coerceIn(1, 15)
            var body = (orderMatch?.groupValues?.get(2) ?: line).trim()

            val timeMatches = looseTimeRegex.findAll(body).toList()
            val defaultSlot = defaultSlotForIndex(order)
            val startTime = if (timeMatches.isNotEmpty()) {
                normalizeTime(timeMatches[0].value) ?: defaultSlot.first
            } else {
                defaultSlot.first
            }
            val endTime = if (timeMatches.size >= 2) {
                normalizeTime(timeMatches[1].value) ?: defaultSlot.second
            } else {
                val startMin = parseMinutes(startTime) ?: (8 * 60 + 30)
                formatMinutes(startMin + 45)
            }

            timeMatches.forEach { m ->
                body = body.replace(m.value, " ")
            }
            body = body.replace(Regex("[-–—]+"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()

            val roomMatch = Regex("(каб\\.?\\s*[\\w\\d-]+|\\b\\d{2,3}[а-яА-Яa-zA-Z]?\\b)$", RegexOption.IGNORE_CASE).find(body)
            val room = roomMatch?.value?.trim()?.take(40) ?: ""
            if (roomMatch != null) {
                body = body.removeRange(roomMatch.range).trim()
            }

            if (body.isNotBlank()) {
                result.add(
                    DiaryLessonDraft(
                        orderIndex = order,
                        subject = body.take(80),
                        startTime = startTime,
                        endTime = endTime,
                        room = room
                    )
                )
            }
        }
        return result
    }

    fun parseMinutes(time: String): Int? {
        if (!isValidTime(time)) return null
        val parts = time.split(":")
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        return h * 60 + m
    }

    fun todayIsoDay(calendar: Calendar = Calendar.getInstance()): Int =
        when (calendar.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            Calendar.SUNDAY -> 7
            else -> 1
        }

    fun dayNameFull(day: Int): String = when (day) {
        1 -> "Понедельник"
        2 -> "Вторник"
        3 -> "Среда"
        4 -> "Четверг"
        5 -> "Пятница"
        6 -> "Суббота"
        7 -> "Воскресенье"
        else -> "День"
    }

    fun dayNameShort(day: Int): String = when (day) {
        1 -> "Пн"
        2 -> "Вт"
        3 -> "Ср"
        4 -> "Чт"
        5 -> "Пт"
        6 -> "Сб"
        7 -> "Вс"
        else -> "—"
    }

    fun computeLiveStatus(
        lessons: List<Lesson>,
        homeworks: List<HomeworkItem>,
        calendar: Calendar = Calendar.getInstance()
    ): LiveStudyStatus {
        val today = todayIsoDay(calendar)
        val nowMinutes = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)

        val todayLessons = lessons
            .filter { it.dayOfWeek.toInt() == today }
            .sortedWith(compareBy<Lesson>({ parseMinutes(it.startTime) ?: Int.MAX_VALUE }, { it.orderIndex }))

        val current = todayLessons.firstOrNull { lesson ->
            val start = parseMinutes(lesson.startTime) ?: return@firstOrNull false
            val end = parseMinutes(lesson.endTime) ?: return@firstOrNull false
            nowMinutes in start until end
        }

        val nextToday = todayLessons.firstOrNull { lesson ->
            val start = parseMinutes(lesson.startTime) ?: return@firstOrNull false
            start > nowMinutes
        }

        var nextOverall: Lesson? = nextToday
        var nextDayLabel: String? = if (nextToday != null) "сегодня" else null

        if (nextOverall == null && lessons.isNotEmpty()) {
            for (offset in 1..7) {
                val candidateDay = ((today - 1 + offset) % 7) + 1
                val dayLessons = lessons
                    .filter { it.dayOfWeek.toInt() == candidateDay }
                    .sortedWith(compareBy<Lesson>({ parseMinutes(it.startTime) ?: Int.MAX_VALUE }, { it.orderIndex }))
                if (dayLessons.isNotEmpty()) {
                    nextOverall = dayLessons.first()
                    nextDayLabel = if (offset == 1) "завтра" else dayNameShort(candidateDay)
                    break
                }
            }
        }

        val progress: Float
        val remaining: Int?
        if (current != null) {
            val start = parseMinutes(current.startTime) ?: nowMinutes
            val end = parseMinutes(current.endTime) ?: (start + 45)
            val total = (end - start).coerceAtLeast(1)
            progress = ((nowMinutes - start).toFloat() / total.toFloat()).coerceIn(0f, 1f)
            remaining = (end - nowMinutes).coerceAtLeast(0)
        } else {
            progress = 0f
            remaining = null
        }

        val untilNext = nextToday?.let { lesson ->
            val start = parseMinutes(lesson.startTime)
            if (start != null) (start - nowMinutes).coerceAtLeast(0) else null
        }

        val statusBadge = when {
            current != null -> "Идёт урок"
            nextToday != null && todayLessons.any { (parseMinutes(it.endTime) ?: Int.MAX_VALUE) <= nowMinutes } -> "Перемена"
            nextToday != null -> "Скоро уроки"
            todayLessons.isNotEmpty() -> "Уроки закончены"
            else -> "Нет уроков"
        }

        val pendingHomeworks = homeworks.filter { !it.completed }
        val highlightedHomework = pickBestHomework(
            pending = pendingHomeworks,
            current = current,
            next = nextOverall,
            today = today
        )

        return LiveStudyStatus(
            dayOfWeek = today,
            dayLabel = dayNameFull(today),
            statusBadge = statusBadge,
            isLessonActive = current != null,
            currentLesson = current,
            nextLesson = nextOverall,
            nextLessonDayLabel = nextDayLabel,
            minutesRemaining = remaining,
            minutesUntilNext = untilNext,
            lessonProgress = progress,
            highlightedHomework = highlightedHomework,
            activeHomeworkCount = pendingHomeworks.size
        )
    }

    private fun pickBestHomework(
        pending: List<HomeworkItem>,
        current: Lesson?,
        next: Lesson?,
        today: Int
    ): HomeworkItem? {
        if (pending.isEmpty()) return null
        if (current != null) {
            pending.firstOrNull {
                it.subject.equals(current.subject, ignoreCase = true)
            }?.let { return it }
        }
        if (next != null) {
            pending.firstOrNull {
                it.subject.equals(next.subject, ignoreCase = true)
            }?.let { return it }
        }
        pending.firstOrNull { it.targetDayOfWeek.toInt() == today }?.let { return it }
        return pending.firstOrNull()
    }
}

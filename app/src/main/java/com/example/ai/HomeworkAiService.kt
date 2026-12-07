package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.DiaryLessonDraft
import com.example.data.ScheduleTimeUtils
import com.example.data.SchoolWebsiteParseResult
import com.example.data.TeacherDirectoryEntry
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "HomeworkAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class HomeworkAnalysisResult(
    val subject: String,
    val shortWidgetSummary: String,
    val recognizedTask: String,
    val stepByStepHelp: String
)

data class DiaryParseResult(
    val detectedDayOfWeek: Int,
    val lessons: List<DiaryLessonDraft>
)

data class AiChatMessage(
    val isUser: Boolean,
    val text: String
)

class HomeworkAiService {

    private val analysisSchema = Schema.obj(
        properties = mapOf(
            "subject" to Schema.string(description = "School subject name in Russian, e.g. Алгебра, Физика, Русский язык."),
            "shortWidgetSummary" to Schema.string(description = "Concise 1-line summary under 60 chars suitable for a home screen widget."),
            "recognizedTask" to Schema.string(description = "Accurate transcription of the homework text from the blackboard or photo in Russian."),
            "stepByStepHelp" to Schema.string(description = "Clear step-by-step explanation, formulas, and solution guide in Russian.")
        )
    )

    private val diarySchema = Schema.obj(
        properties = mapOf(
            "detectedDayOfWeek" to Schema.integer(description = "Primary day of week from 1 (Monday) to 7 (Sunday), or 0 if multiple/unspecified."),
            "lessons" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "dayOfWeek" to Schema.integer(description = "Day of week 1..7 for this lesson, or 0 to use target day."),
                        "orderIndex" to Schema.integer(description = "Lesson number 1..15."),
                        "subject" to Schema.string(description = "Subject name in Russian."),
                        "startTime" to Schema.string(description = "Start time in HH:mm 24h format. Infer standard school bells starting 08:30 if omitted."),
                        "endTime" to Schema.string(description = "End time in HH:mm 24h format (usually 45 minutes after startTime)."),
                        "room" to Schema.string(description = "Classroom/cabinet number or empty string."),
                        "teacher" to Schema.string(description = "Teacher name if shown, or empty string."),
                        "homeworkSummary" to Schema.string(description = "Homework text shown for this lesson in the diary, or empty string.")
                    )
                ),
                description = "Ordered list of lessons extracted from one or multiple electronic diary screenshots or text."
            )
        )
    )

    private val schoolSiteSchema = Schema.obj(
        properties = mapOf(
            "schoolTitle" to Schema.string(description = "Official school name found on the site."),
            "teachers" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "subject" to Schema.string(description = "Subject taught."),
                        "teacherName" to Schema.string(description = "Teacher full name in Russian."),
                        "room" to Schema.string(description = "Cabinet/room if mentioned.")
                    )
                ),
                description = "Teachers and subjects found on the school website."
            ),
            "lessons" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "dayOfWeek" to Schema.integer(description = "Day of week 1..7."),
                        "orderIndex" to Schema.integer(description = "Lesson number 1..15."),
                        "subject" to Schema.string(description = "Subject name in Russian."),
                        "startTime" to Schema.string(description = "Start time HH:mm."),
                        "endTime" to Schema.string(description = "End time HH:mm."),
                        "room" to Schema.string(description = "Classroom or empty."),
                        "teacher" to Schema.string(description = "Teacher for this subject/lesson or empty.")
                    )
                ),
                description = "Extracted school schedule lessons."
            )
        )
    )

    private fun analysisConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = analysisSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun diaryConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = diarySchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun schoolSiteConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = schoolSiteSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryAnalysisModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = analysisConfig(ThinkingLevel.LOW),
            systemInstruction = content {
                text(
                    "Ты внимательный ИИ-репетитор для школьников и студентов. " +
                        "Распознавай фото классной доски, учебников и тетрадей на русском языке. " +
                        "Отвечай понятно, структурированно и помогай разобраться с каждым шагом."
                )
            }
        )
    }

    private val fallbackAnalysisModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = analysisConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content {
                text(
                    "Ты внимательный ИИ-репетитор для школьников и студентов. " +
                        "Распознавай фото классной доски, учебников и тетрадей на русском языке. " +
                        "Отвечай понятно, структурированно и помогай разобраться с каждым шагом."
                )
            }
        )
    }

    private val primaryDiaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = diaryConfig(ThinkingLevel.LOW),
            systemInstruction = content {
                text(
                    "Ты точный парсер расписания и электронных дневников (Дневник.ру, МЭШ, Элжур, Сетевой город, фото журналов и списки из чатов). " +
                        "Извлекай все уроки по порядку, время, кабинет и домашнее задание, если оно указано."
                )
            }
        )
    }

    private val fallbackDiaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = diaryConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content {
                text(
                    "Ты точный парсер расписания и электронных дневников (Дневник.ру, МЭШ, Элжур, Сетевой город, фото журналов и списки из чатов). " +
                        "Извлекай все уроки по порядку с нескольких фото сразу, время, кабинет, преподавателя и домашнее задание."
                )
            }
        )
    }

    private val primarySchoolSiteModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = schoolSiteConfig(ThinkingLevel.LOW),
            systemInstruction = content {
                text(
                    "Ты анализатор школьных сайтов. Извлекай название школы, список учителей по предметам " +
                        "и расписание уроков с кабинетами и звонками. Если на сайте нет точного расписания класса, " +
                        "но есть учителя и предметы, верни найденных учителей и пустой/частичный список уроков без выдумывания."
                )
            }
        )
    }

    private val fallbackSchoolSiteModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = schoolSiteConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content {
                text(
                    "Ты анализатор школьных сайтов. Извлекай название школы, список учителей по предметам " +
                        "и расписание уроков с кабинетами и звонками."
                )
            }
        )
    }

    private fun chatConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val tutorInstruction = content {
        text(
            "Ты дружелюбный и точный ИИ-помощник по домашним заданиям «Доска ДЗ». " +
                "Объясняй решения по шагам, проверяй ответы ученика, подсказывай формулы и правила простым языком на русском."
        )
    }

    private val primaryChatModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = chatConfig(ThinkingLevel.LOW),
            systemInstruction = tutorInstruction
        )
    }

    private val fallbackChatModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = chatConfig(ThinkingLevel.MINIMAL),
            systemInstruction = tutorInstruction
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun parseDiarySchedule(
        bitmaps: List<Bitmap>,
        rawText: String,
        targetDayHint: Int,
        studentClassHint: String = ""
    ): DiaryParseResult {
        val cleanClass = studentClassHint.trim()
        val promptContent = content {
            bitmaps.forEach { bmp ->
                image(bmp)
            }
            val textPart = if (rawText.isNotBlank()) "Текст расписания/дневника:\n$rawText\n\n" else ""
            val classRule = if (cleanClass.isNotBlank()) {
                "ВАЖНО — КЛАСС УЧЕНИКА: «$cleanClass». " +
                    "Если на фото или в тексте общее расписание сразу на несколько классов или на всю школу (таблица со столбцами/блоками классов), " +
                    "извлеки ТОЛЬКО уроки для класса «$cleanClass» (допускаются отличия в пробеле, дефисе, регистре или похожей кириллице/латинице) и НЕ включай уроки других классов! "
            } else {
                ""
            }
            text(
                "${textPart}${classRule}Распознай расписание уроков, учителей и домашние задания со всех переданных скриншотов (${bitmaps.size} фото) или текста. " +
                    "Если указан день недели (Пн..Вс), поставь dayOfWeek (1..7) для каждого урока и detectedDayOfWeek; иначе используй $targetDayHint. " +
                    "Если точное время звонков не видно, расставь стандартные уроки по 45 минут начиная с 08:30. " +
                    "Если рядом с предметом написано ДЗ, запиши его в homeworkSummary, а учителя — в teacher."
            )
        }

        val jsonString = runWithFallback(primaryDiaryModel, fallbackDiaryModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("ИИ не смог прочитать расписание. Попробуйте другое фото.")
        }

        val root = JSONObject(jsonString)
        val detectedDay = root.optInt("detectedDayOfWeek", targetDayHint).coerceIn(0, 7)
        val array = root.optJSONArray("lessons")
        val lessons = mutableListOf<DiaryLessonDraft>()
        if (array != null) {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val subject = item.optString("subject").trim().take(80)
                if (subject.isEmpty()) continue
                val order = item.optInt("orderIndex", i + 1).coerceIn(1, 15)
                val fallbackSlot = ScheduleTimeUtils.defaultSlotForIndex(order)
                val startTime = ScheduleTimeUtils.normalizeTime(item.optString("startTime")) ?: fallbackSlot.first
                var endTime = ScheduleTimeUtils.normalizeTime(item.optString("endTime")) ?: fallbackSlot.second
                val sMin = ScheduleTimeUtils.parseMinutes(startTime) ?: 510
                val eMin = ScheduleTimeUtils.parseMinutes(endTime) ?: (sMin + 45)
                if (eMin <= sMin) {
                    endTime = ScheduleTimeUtils.formatMinutes(sMin + 45)
                }
                val itemDay = item.optInt("dayOfWeek", 0).coerceIn(0, 7)
                lessons.add(
                    DiaryLessonDraft(
                        orderIndex = order,
                        subject = subject,
                        startTime = startTime,
                        endTime = endTime,
                        room = item.optString("room").trim().take(40),
                        teacher = item.optString("teacher").trim().take(80),
                        homeworkSummary = item.optString("homeworkSummary").trim().take(200),
                        dayOfWeek = itemDay
                    )
                )
            }
        }
        return DiaryParseResult(
            detectedDayOfWeek = if (detectedDay in 1..7) detectedDay else targetDayHint,
            lessons = lessons
        )
    }

    suspend fun parseSchoolWebsiteSchedule(
        websiteUrl: String,
        classNameHint: String,
        pageText: String,
        discoveredUrls: List<String>
    ): SchoolWebsiteParseResult {
        val cleanClass = classNameHint.trim()
        val promptContent = content {
            val classInfo = if (cleanClass.isNotBlank()) {
                "ВАЖНО — класс ученика: «$cleanClass». Если на сайте расписание для нескольких классов, в lessons добавь ТОЛЬКО уроки класса «$cleanClass». "
            } else ""
            text(
                "${classInfo}Сайт школы: $websiteUrl\n" +
                    "Содержимое страниц сайта:\n$pageText\n\n" +
                    "Извлеки официальное название школы (schoolTitle), список учителей и предметы (teachers), " +
                    "а также расписание уроков (lessons) с привязкой к учителям и кабинетам, если оно есть в тексте."
            )
        }

        val jsonString = runWithFallback(primarySchoolSiteModel, fallbackSchoolSiteModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }.trim()

        if (jsonString.isBlank()) {
            throw IllegalStateException("ИИ не смог разобрать содержимое сайта школы.")
        }

        val root = JSONObject(jsonString)
        val schoolTitle = root.optString("schoolTitle").trim().take(120)
        val teachersArr = root.optJSONArray("teachers")
        val teachers = mutableListOf<TeacherDirectoryEntry>()
        if (teachersArr != null) {
            for (i in 0 until teachersArr.length()) {
                val obj = teachersArr.optJSONObject(i) ?: continue
                val tName = obj.optString("teacherName").trim().take(80)
                val subj = obj.optString("subject").trim().take(80)
                if (tName.isNotEmpty() || subj.isNotEmpty()) {
                    teachers.add(
                        TeacherDirectoryEntry(
                            subject = subj.ifBlank { "Предмет" },
                            teacherName = tName.ifBlank { "Учитель" },
                            room = obj.optString("room").trim().take(40)
                        )
                    )
                }
            }
        }

        val lessonsArr = root.optJSONArray("lessons")
        val lessons = mutableListOf<DiaryLessonDraft>()
        if (lessonsArr != null) {
            for (i in 0 until lessonsArr.length()) {
                val obj = lessonsArr.optJSONObject(i) ?: continue
                val subj = obj.optString("subject").trim().take(80)
                if (subj.isEmpty()) continue
                val order = obj.optInt("orderIndex", i + 1).coerceIn(1, 15)
                val day = obj.optInt("dayOfWeek", 1).coerceIn(1, 7)
                val fallbackSlot = ScheduleTimeUtils.defaultSlotForIndex(order)
                val startTime = ScheduleTimeUtils.normalizeTime(obj.optString("startTime")) ?: fallbackSlot.first
                var endTime = ScheduleTimeUtils.normalizeTime(obj.optString("endTime")) ?: fallbackSlot.second
                val sMin = ScheduleTimeUtils.parseMinutes(startTime) ?: 510
                val eMin = ScheduleTimeUtils.parseMinutes(endTime) ?: (sMin + 45)
                if (eMin <= sMin) {
                    endTime = ScheduleTimeUtils.formatMinutes(sMin + 45)
                }
                val explicitTeacher = obj.optString("teacher").trim().take(80)
                val matchedTeacher = explicitTeacher.ifBlank {
                    teachers.firstOrNull { it.subject.equals(subj, ignoreCase = true) }?.teacherName.orEmpty()
                }
                lessons.add(
                    DiaryLessonDraft(
                        orderIndex = order,
                        subject = subj,
                        startTime = startTime,
                        endTime = endTime,
                        room = obj.optString("room").trim().take(40),
                        teacher = matchedTeacher,
                        dayOfWeek = day
                    )
                )
            }
        }

        return SchoolWebsiteParseResult(
            schoolTitle = schoolTitle.ifBlank { websiteUrl },
            sourceUrl = websiteUrl,
            discoveredScheduleUrls = discoveredUrls,
            lessons = lessons,
            teachers = teachers
        )
    }

    suspend fun explainTextbookTopic(
        title: String,
        subject: String,
        notes: String,
        bitmap: Bitmap?,
        question: String
    ): String {
        val context = "Учебник: $title (Предмет: $subject)\nЗаметки: $notes"
        return streamTutorChat(
            history = emptyList(),
            userQuestion = question.ifBlank { "Кратко объясни главную тему и ключевые формулы/правила по этому материалу." },
            homeworkContext = context,
            photo = bitmap,
            onChunk = {}
        )
    }

    suspend fun analyzeHomework(
        bitmap: Bitmap?,
        subjectHint: String,
        studentNote: String,
        knownSubjects: List<String>
    ): HomeworkAnalysisResult {
        val promptContent = content {
            if (bitmap != null) {
                image(bitmap)
            }
            val subjectsInfo = if (knownSubjects.isNotEmpty()) {
                "Список предметов ученика: ${knownSubjects.distinct().joinToString(", ")}. "
            } else {
                ""
            }
            val hintInfo = if (subjectHint.isNotBlank()) {
                "Предположительный предмет: $subjectHint. "
            } else {
                ""
            }
            val noteInfo = if (studentNote.isNotBlank()) {
                "Комментарий или текст задания от ученика: $studentNote. "
            } else {
                ""
            }
            text(
                "${subjectsInfo}${hintInfo}${noteInfo}" +
                    "Проанализируй домашнее задание (с доски, тетради или текста). " +
                    "1) Определи точный предмет (subject). " +
                    "2) Сформируй очень короткую строку для виджета рабочего стола (shortWidgetSummary, до 60 символов, например: «§14, №124–127»). " +
                    "3) Аккуратно перепиши условие/текст задания (recognizedTask). " +
                    "4) Дай подробный пошаговый разбор и подсказки к решению (stepByStepHelp)."
            )
        }

        val jsonString = runWithFallback(primaryAnalysisModel, fallbackAnalysisModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("ИИ вернул пустой ответ. Попробуйте ещё раз.")
        }

        val json = JSONObject(jsonString)
        return HomeworkAnalysisResult(
            subject = json.optString("subject").ifBlank { subjectHint.ifBlank { "Предмет" } }.take(80),
            shortWidgetSummary = json.optString("shortWidgetSummary").ifBlank { "Задание по фото" }.take(200),
            recognizedTask = json.optString("recognizedTask").take(4000),
            stepByStepHelp = json.optString("stepByStepHelp").take(12000)
        )
    }

    suspend fun streamTutorChat(
        history: List<AiChatMessage>,
        userQuestion: String,
        homeworkContext: String,
        photo: Bitmap?,
        onChunk: (String) -> Unit
    ): String {
        val chatHistory: List<Content> = buildList {
            if (homeworkContext.isNotBlank()) {
                add(content("user") { text("Контекст домашнего задания:\n$homeworkContext") })
                add(content("model") { text("Понял контекст задания. Готов помочь разобраться с любым шагом!") })
            }
            history.forEach { msg ->
                add(content(if (msg.isUser) "user" else "model") { text(msg.text) })
            }
        }

        val userTurn = content("user") {
            if (photo != null) {
                image(photo)
            }
            text(userQuestion)
        }

        return runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val chat = model.startChat(history = chatHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(userTurn).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }
}

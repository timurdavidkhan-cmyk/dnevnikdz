package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

interface StudyStore {
    fun observeLessons(): Flow<List<Lesson>>
    fun observeHomeworks(): Flow<List<HomeworkItem>>
    fun observeUserProfile(): Flow<UserProfile?>
    fun observeLeaderboard(): Flow<List<LeaderboardEntry>>
    fun observeTextbooks(): Flow<List<TextbookItem>>
    fun observeSupportTickets(): Flow<List<SupportTicket>>
    fun observeAllProfilesForAdmin(): Flow<List<UserProfile>>
    fun observeAllSupportTicketsForAdmin(): Flow<List<SupportTicket>>

    suspend fun hasServerAdminAccess(): Boolean

    suspend fun saveLesson(
        lessonId: String?,
        dayOfWeek: Int,
        orderIndex: Int,
        subject: String,
        startTime: String,
        endTime: String,
        room: String,
        teacher: String
    ): Result<Unit>

    suspend fun deleteLesson(lessonId: String): Result<Unit>

    suspend fun addStarterSchedule(dayOfWeek: Int): Result<Unit>

    suspend fun replaceDaySchedule(
        dayOfWeek: Int,
        drafts: List<DiaryLessonDraft>,
        replaceExisting: Boolean,
        importHomeworks: Boolean,
        source: HomeworkSource
    ): Result<Int>

    suspend fun clearDaySchedule(dayOfWeek: Int): Result<Unit>

    suspend fun addHomework(
        subject: String,
        title: String,
        details: String,
        aiHelp: String,
        localPhotoPath: String,
        source: HomeworkSource,
        targetDayOfWeek: Int
    ): Result<String>

    suspend fun updateHomework(
        homeworkId: String,
        subject: String,
        title: String,
        details: String,
        aiHelp: String,
        localPhotoPath: String,
        sourceType: String,
        targetDayOfWeek: Int,
        completed: Boolean
    ): Result<Unit>

    suspend fun toggleHomeworkCompleted(homeworkId: String, completed: Boolean): Result<Unit>

    suspend fun deleteHomework(homeworkId: String, localPhotoPath: String): Result<Unit>

    suspend fun saveUserProfile(
        displayName: String,
        className: String,
        institution: String,
        schoolWebsiteUrl: String
    ): Result<Unit>

    suspend fun awardPointsAndSticker(
        pointsDelta: Long,
        stickerIdToUnlock: String?
    ): Result<Unit>

    suspend fun spendPoints(costPoints: Long): Result<Long>

    suspend fun updateCustomization(
        costPoints: Long,
        equippedTitle: String? = null,
        unlockedTitles: List<String>? = null,
        activeThemeId: String? = null,
        unlockedThemes: List<String>? = null,
        avatarFrameId: String? = null,
        unlockedFrames: List<String>? = null
    ): Result<Unit>

    suspend fun setFavoriteSticker(stickerId: String): Result<Unit>

    suspend fun addTextbook(
        subject: String,
        title: String,
        author: String,
        grade: String,
        fileUriOrUrl: String,
        localPhotoPath: String,
        notes: String
    ): Result<String>

    suspend fun deleteTextbook(bookId: String, localPhotoPath: String): Result<Unit>

    suspend fun sendSupportTicket(senderName: String, message: String): Result<String>

    suspend fun adminUpdateUserProfile(
        targetUserId: String,
        points: Long,
        blocked: Boolean,
        role: String,
        unlockedStickers: List<String>,
        equippedTitle: String,
        unlockedTitles: List<String>,
        activeThemeId: String,
        unlockedThemes: List<String>,
        avatarFrameId: String,
        unlockedFrames: List<String>
    ): Result<Unit>

    suspend fun adminReplySupportTicket(
        ticketId: String,
        replyText: String,
        newStatus: String
    ): Result<Unit>
}

class FirestoreStudyStore(
    private val repository: StudyRepository,
    private val userId: String
) : StudyStore {
    override fun observeLessons(): Flow<List<Lesson>> = repository.observeLessons(userId)

    override fun observeHomeworks(): Flow<List<HomeworkItem>> = repository.observeHomeworks(userId)

    override fun observeUserProfile(): Flow<UserProfile?> = repository.observeUserProfile(userId)

    override fun observeLeaderboard(): Flow<List<LeaderboardEntry>> = repository.observeLeaderboard()

    override fun observeTextbooks(): Flow<List<TextbookItem>> = repository.observeTextbooks(userId)

    override fun observeSupportTickets(): Flow<List<SupportTicket>> = repository.observeSupportTickets(userId)

    override fun observeAllProfilesForAdmin(): Flow<List<UserProfile>> = flow {
        if (repository.hasServerAdminAccess()) {
            emitAll(repository.observeAllProfilesForAdmin())
        } else {
            emit(emptyList())
        }
    }

    override fun observeAllSupportTicketsForAdmin(): Flow<List<SupportTicket>> = flow {
        if (repository.hasServerAdminAccess()) {
            emitAll(repository.observeAllSupportTicketsForAdmin())
        } else {
            emit(emptyList())
        }
    }

    override suspend fun hasServerAdminAccess(): Boolean = repository.hasServerAdminAccess()

    override suspend fun saveLesson(
        lessonId: String?,
        dayOfWeek: Int,
        orderIndex: Int,
        subject: String,
        startTime: String,
        endTime: String,
        room: String,
        teacher: String
    ): Result<Unit> = repository.saveLesson(
        lessonId = lessonId,
        dayOfWeek = dayOfWeek,
        orderIndex = orderIndex,
        subject = subject,
        startTime = startTime,
        endTime = endTime,
        room = room,
        teacher = teacher
    )

    override suspend fun deleteLesson(lessonId: String): Result<Unit> =
        repository.deleteLesson(lessonId)

    override suspend fun addStarterSchedule(dayOfWeek: Int): Result<Unit> =
        repository.addStarterSchedule(dayOfWeek)

    override suspend fun replaceDaySchedule(
        dayOfWeek: Int,
        drafts: List<DiaryLessonDraft>,
        replaceExisting: Boolean,
        importHomeworks: Boolean,
        source: HomeworkSource
    ): Result<Int> = repository.replaceDaySchedule(
        dayOfWeek = dayOfWeek,
        drafts = drafts,
        replaceExisting = replaceExisting,
        importHomeworks = importHomeworks,
        source = source
    )

    override suspend fun clearDaySchedule(dayOfWeek: Int): Result<Unit> =
        repository.clearDaySchedule(dayOfWeek)

    override suspend fun addHomework(
        subject: String,
        title: String,
        details: String,
        aiHelp: String,
        localPhotoPath: String,
        source: HomeworkSource,
        targetDayOfWeek: Int
    ): Result<String> = repository.addHomework(
        subject = subject,
        title = title,
        details = details,
        aiHelp = aiHelp,
        localPhotoPath = localPhotoPath,
        source = source,
        targetDayOfWeek = targetDayOfWeek
    )

    override suspend fun updateHomework(
        homeworkId: String,
        subject: String,
        title: String,
        details: String,
        aiHelp: String,
        localPhotoPath: String,
        sourceType: String,
        targetDayOfWeek: Int,
        completed: Boolean
    ): Result<Unit> = repository.updateHomework(
        homeworkId = homeworkId,
        subject = subject,
        title = title,
        details = details,
        aiHelp = aiHelp,
        localPhotoPath = localPhotoPath,
        sourceType = sourceType,
        targetDayOfWeek = targetDayOfWeek,
        completed = completed
    )

    override suspend fun toggleHomeworkCompleted(
        homeworkId: String,
        completed: Boolean
    ): Result<Unit> = repository.toggleHomeworkCompleted(homeworkId, completed)

    override suspend fun deleteHomework(
        homeworkId: String,
        localPhotoPath: String
    ): Result<Unit> = repository.deleteHomework(homeworkId, localPhotoPath)

    override suspend fun saveUserProfile(
        displayName: String,
        className: String,
        institution: String,
        schoolWebsiteUrl: String
    ): Result<Unit> = repository.saveUserProfile(
        displayName = displayName,
        className = className,
        institution = institution,
        schoolWebsiteUrl = schoolWebsiteUrl
    )

    override suspend fun awardPointsAndSticker(
        pointsDelta: Long,
        stickerIdToUnlock: String?
    ): Result<Unit> = repository.awardPointsAndSticker(pointsDelta, stickerIdToUnlock)

    override suspend fun spendPoints(costPoints: Long): Result<Long> =
        repository.spendPoints(costPoints)

    override suspend fun updateCustomization(
        costPoints: Long,
        equippedTitle: String?,
        unlockedTitles: List<String>?,
        activeThemeId: String?,
        unlockedThemes: List<String>?,
        avatarFrameId: String?,
        unlockedFrames: List<String>?
    ): Result<Unit> = repository.updateCustomization(
        costPoints = costPoints,
        equippedTitle = equippedTitle,
        unlockedTitles = unlockedTitles,
        activeThemeId = activeThemeId,
        unlockedThemes = unlockedThemes,
        avatarFrameId = avatarFrameId,
        unlockedFrames = unlockedFrames
    )

    override suspend fun setFavoriteSticker(stickerId: String): Result<Unit> =
        repository.setFavoriteSticker(stickerId)

    override suspend fun addTextbook(
        subject: String,
        title: String,
        author: String,
        grade: String,
        fileUriOrUrl: String,
        localPhotoPath: String,
        notes: String
    ): Result<String> = repository.addTextbook(
        subject = subject,
        title = title,
        author = author,
        grade = grade,
        fileUriOrUrl = fileUriOrUrl,
        localPhotoPath = localPhotoPath,
        notes = notes
    )

    override suspend fun deleteTextbook(bookId: String, localPhotoPath: String): Result<Unit> =
        repository.deleteTextbook(bookId, localPhotoPath)

    override suspend fun sendSupportTicket(senderName: String, message: String): Result<String> =
        repository.sendSupportTicket(senderName, message)

    override suspend fun adminUpdateUserProfile(
        targetUserId: String,
        points: Long,
        blocked: Boolean,
        role: String,
        unlockedStickers: List<String>,
        equippedTitle: String,
        unlockedTitles: List<String>,
        activeThemeId: String,
        unlockedThemes: List<String>,
        avatarFrameId: String,
        unlockedFrames: List<String>
    ): Result<Unit> = repository.adminUpdateUserProfile(
        targetUserId = targetUserId,
        points = points,
        blocked = blocked,
        role = role,
        unlockedStickers = unlockedStickers,
        equippedTitle = equippedTitle,
        unlockedTitles = unlockedTitles,
        activeThemeId = activeThemeId,
        unlockedThemes = unlockedThemes,
        avatarFrameId = avatarFrameId,
        unlockedFrames = unlockedFrames
    )

    override suspend fun adminReplySupportTicket(
        ticketId: String,
        replyText: String,
        newStatus: String
    ): Result<Unit> = repository.adminReplySupportTicket(ticketId, replyText, newStatus)
}

object GuestSessionPrefs {
    private const val PREFS_NAME = "doska_dz_guest_session"
    private const val KEY_IS_GUEST = "is_guest_active"

    fun isGuestActive(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_IS_GUEST, false)

    fun setGuestActive(context: Context, active: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_IS_GUEST, active)
            .apply()
    }
}

class LocalGuestStudyStore(context: Context) : StudyStore {
    private val prefs = context.applicationContext.getSharedPreferences(
        "doska_dz_guest_data",
        Context.MODE_PRIVATE
    )

    private val lessonsFlow = MutableStateFlow(readLessons())
    private val homeworksFlow = MutableStateFlow(readHomeworks())
    private val profileFlow = MutableStateFlow(readProfile())
    private val leaderboardFlow = MutableStateFlow(buildLocalLeaderboard(profileFlow.value))
    private val textbooksFlow = MutableStateFlow(readTextbooks())
    private val ticketsFlow = MutableStateFlow(readTickets())

    override fun observeLessons(): Flow<List<Lesson>> = lessonsFlow.asStateFlow()
    override fun observeHomeworks(): Flow<List<HomeworkItem>> = homeworksFlow.asStateFlow()
    override fun observeUserProfile(): Flow<UserProfile?> = profileFlow.asStateFlow()
    override fun observeLeaderboard(): Flow<List<LeaderboardEntry>> = leaderboardFlow.asStateFlow()
    override fun observeTextbooks(): Flow<List<TextbookItem>> = textbooksFlow.asStateFlow()
    override fun observeSupportTickets(): Flow<List<SupportTicket>> = ticketsFlow.asStateFlow()

    override fun observeAllProfilesForAdmin(): Flow<List<UserProfile>> =
        MutableStateFlow(listOfNotNull(profileFlow.value)).asStateFlow()

    override fun observeAllSupportTicketsForAdmin(): Flow<List<SupportTicket>> = ticketsFlow.asStateFlow()

    override suspend fun hasServerAdminAccess(): Boolean = true

    override suspend fun saveLesson(
        lessonId: String?,
        dayOfWeek: Int,
        orderIndex: Int,
        subject: String,
        startTime: String,
        endTime: String,
        room: String,
        teacher: String
    ): Result<Unit> = runCatching {
        val cleanSubject = subject.trim().take(80)
        require(cleanSubject.isNotEmpty()) { "Укажите название предмета." }
        require(dayOfWeek in 1..7) { "Некорректный день недели." }
        require(orderIndex in 1..15) { "Номер урока должен быть от 1 до 15." }
        val cleanStart = startTime.trim()
        val cleanEnd = endTime.trim()
        require(ScheduleTimeUtils.isValidTime(cleanStart)) { "Формат начала урока: ЧЧ:ММ" }
        require(ScheduleTimeUtils.isValidTime(cleanEnd)) { "Формат окончания урока: ЧЧ:ММ" }
        val startMin = ScheduleTimeUtils.parseMinutes(cleanStart) ?: 0
        val endMin = ScheduleTimeUtils.parseMinutes(cleanEnd) ?: 0
        require(endMin > startMin) { "Время окончания должно быть позже начала урока." }

        val current = lessonsFlow.value.toMutableList()
        if (lessonId.isNullOrBlank()) {
            current.add(
                Lesson(
                    id = "guest_lesson_${UUID.randomUUID()}",
                    userId = "guest",
                    dayOfWeek = dayOfWeek.toLong(),
                    orderIndex = orderIndex.toLong(),
                    subject = cleanSubject,
                    startTime = cleanStart,
                    endTime = cleanEnd,
                    room = room.trim().take(40),
                    teacher = teacher.trim().take(80)
                )
            )
        } else {
            val idx = current.indexOfFirst { it.id == lessonId }
            if (idx >= 0) {
                current[idx] = current[idx].copy(
                    dayOfWeek = dayOfWeek.toLong(),
                    orderIndex = orderIndex.toLong(),
                    subject = cleanSubject,
                    startTime = cleanStart,
                    endTime = cleanEnd,
                    room = room.trim().take(40),
                    teacher = teacher.trim().take(80)
                )
            }
        }
        persistLessons(current)
    }

    override suspend fun deleteLesson(lessonId: String): Result<Unit> = runCatching {
        persistLessons(lessonsFlow.value.filterNot { it.id == lessonId })
    }

    override suspend fun addStarterSchedule(dayOfWeek: Int): Result<Unit> = runCatching {
        val starter = listOf(
            Triple(1L, "Алгебра", "08:30" to "09:15") to "каб. 204",
            Triple(2L, "Физика", "09:25" to "10:10") to "каб. 312",
            Triple(3L, "Русский язык", "10:30" to "11:15") to "каб. 108",
            Triple(4L, "Английский язык", "11:25" to "12:10") to "каб. 215"
        ).map { (info, room) ->
            Lesson(
                id = "guest_lesson_${UUID.randomUUID()}",
                userId = "guest",
                dayOfWeek = dayOfWeek.toLong(),
                orderIndex = info.first,
                subject = info.second,
                startTime = info.third.first,
                endTime = info.third.second,
                room = room,
                teacher = ""
            )
        }
        persistLessons(lessonsFlow.value + starter)
    }

    override suspend fun replaceDaySchedule(
        dayOfWeek: Int,
        drafts: List<DiaryLessonDraft>,
        replaceExisting: Boolean,
        importHomeworks: Boolean,
        source: HomeworkSource
    ): Result<Int> = runCatching {
        require(dayOfWeek in 1..7) { "Некорректный день недели." }
        require(drafts.isNotEmpty()) { "Список уроков пуст." }

        val bounded = drafts.take(45)
        val affectedDays = bounded.map { d ->
            if (d.dayOfWeek in 1..7) d.dayOfWeek else dayOfWeek
        }.distinct()

        val baseLessons = if (replaceExisting) {
            lessonsFlow.value.filterNot { it.dayOfWeek.toInt() in affectedDays }
        } else {
            lessonsFlow.value
        }

        val addedLessons = mutableListOf<Lesson>()
        val addedHomeworks = mutableListOf<HomeworkItem>()

        bounded.forEach { draft ->
            val cleanSubject = draft.subject.trim().take(80)
            if (cleanSubject.isEmpty()) return@forEach
            val targetDay = if (draft.dayOfWeek in 1..7) draft.dayOfWeek else dayOfWeek
            val order = draft.orderIndex.coerceIn(1, 15)
            val fallbackSlot = ScheduleTimeUtils.defaultSlotForIndex(order)
            val startTime = ScheduleTimeUtils.normalizeTime(draft.startTime) ?: fallbackSlot.first
            var endTime = ScheduleTimeUtils.normalizeTime(draft.endTime) ?: fallbackSlot.second
            val startMin = ScheduleTimeUtils.parseMinutes(startTime) ?: 510
            val endMin = ScheduleTimeUtils.parseMinutes(endTime) ?: (startMin + 45)
            if (endMin <= startMin) {
                endTime = ScheduleTimeUtils.formatMinutes(startMin + 45)
            }

            addedLessons.add(
                Lesson(
                    id = "guest_lesson_${UUID.randomUUID()}",
                    userId = "guest",
                    dayOfWeek = targetDay.toLong(),
                    orderIndex = order.toLong(),
                    subject = cleanSubject,
                    startTime = startTime,
                    endTime = endTime,
                    room = draft.room.trim().take(40),
                    teacher = draft.teacher.trim().take(80)
                )
            )

            if (importHomeworks && draft.homeworkSummary.isNotBlank()) {
                val cleanHw = draft.homeworkSummary.trim()
                addedHomeworks.add(
                    HomeworkItem(
                        id = "guest_hw_${UUID.randomUUID()}",
                        userId = "guest",
                        subject = cleanSubject,
                        title = cleanHw.take(200),
                        details = cleanHw.take(4000),
                        aiHelp = "",
                        localPhotoPath = "",
                        sourceType = source.wireValue,
                        targetDayOfWeek = targetDay.toLong(),
                        completed = false
                    )
                )
            }
        }

        persistLessons(baseLessons + addedLessons)
        if (addedHomeworks.isNotEmpty()) {
            persistHomeworks(addedHomeworks + homeworksFlow.value)
        }
        addedLessons.size
    }

    override suspend fun clearDaySchedule(dayOfWeek: Int): Result<Unit> = runCatching {
        persistLessons(lessonsFlow.value.filterNot { it.dayOfWeek.toInt() == dayOfWeek })
    }

    override suspend fun addHomework(
        subject: String,
        title: String,
        details: String,
        aiHelp: String,
        localPhotoPath: String,
        source: HomeworkSource,
        targetDayOfWeek: Int
    ): Result<String> = runCatching {
        val cleanSubject = subject.trim().take(80)
        val cleanTitle = title.trim().take(200)
        require(cleanSubject.isNotEmpty()) { "Укажите предмет для домашнего задания." }
        require(cleanTitle.isNotEmpty()) { "Укажите краткое задание (оно попадёт на виджет)." }

        val id = "guest_hw_${UUID.randomUUID()}"
        val item = HomeworkItem(
            id = id,
            userId = "guest",
            subject = cleanSubject,
            title = cleanTitle,
            details = details.trim().take(4000),
            aiHelp = aiHelp.trim().take(12000),
            localPhotoPath = localPhotoPath.trim().take(500),
            sourceType = source.wireValue,
            targetDayOfWeek = targetDayOfWeek.coerceIn(0, 7).toLong(),
            completed = false
        )
        persistHomeworks(listOf(item) + homeworksFlow.value)
        id
    }

    override suspend fun updateHomework(
        homeworkId: String,
        subject: String,
        title: String,
        details: String,
        aiHelp: String,
        localPhotoPath: String,
        sourceType: String,
        targetDayOfWeek: Int,
        completed: Boolean
    ): Result<Unit> = runCatching {
        val cleanSubject = subject.trim().take(80)
        val cleanTitle = title.trim().take(200)
        require(cleanSubject.isNotEmpty() && cleanTitle.isNotEmpty()) {
            "Предмет и краткое описание обязательны."
        }
        val safeSource = HomeworkSource.fromWire(sourceType).wireValue
        val updated = homeworksFlow.value.map { hw ->
            if (hw.id == homeworkId) {
                hw.copy(
                    subject = cleanSubject,
                    title = cleanTitle,
                    details = details.trim().take(4000),
                    aiHelp = aiHelp.trim().take(12000),
                    localPhotoPath = localPhotoPath.trim().take(500),
                    sourceType = safeSource,
                    targetDayOfWeek = targetDayOfWeek.coerceIn(0, 7).toLong(),
                    completed = completed
                )
            } else hw
        }
        persistHomeworks(updated)
    }

    override suspend fun toggleHomeworkCompleted(
        homeworkId: String,
        completed: Boolean
    ): Result<Unit> = runCatching {
        val updated = homeworksFlow.value.map { hw ->
            if (hw.id == homeworkId) hw.copy(completed = completed) else hw
        }
        persistHomeworks(updated)
    }

    override suspend fun deleteHomework(
        homeworkId: String,
        localPhotoPath: String
    ): Result<Unit> = runCatching {
        persistHomeworks(homeworksFlow.value.filterNot { it.id == homeworkId })
        PhotoStorageHelper.deletePhotoIfExists(localPhotoPath)
    }

    override suspend fun saveUserProfile(
        displayName: String,
        className: String,
        institution: String,
        schoolWebsiteUrl: String
    ): Result<Unit> = runCatching {
        val cleanName = displayName.trim().take(60)
        require(cleanName.isNotEmpty()) { "Укажите ваше имя." }
        val existing = profileFlow.value
        val updated = (existing ?: UserProfile(id = "guest", userId = "guest", points = 15L)).copy(
            displayName = cleanName,
            className = className.trim().take(30),
            institution = institution.trim().take(120),
            schoolWebsiteUrl = schoolWebsiteUrl.trim().take(300)
        )
        persistProfile(updated)
    }

    override suspend fun awardPointsAndSticker(
        pointsDelta: Long,
        stickerIdToUnlock: String?
    ): Result<Unit> = runCatching {
        val existing = profileFlow.value ?: return@runCatching
        val newPoints = (existing.points + pointsDelta).coerceIn(0L, 1_000_000L)
        val newStickers = computeUnlockedStickers(
            points = newPoints,
            existing = existing.unlockedStickers,
            unlockId = stickerIdToUnlock
        )
        persistProfile(existing.copy(points = newPoints, unlockedStickers = newStickers))
    }

    override suspend fun spendPoints(costPoints: Long): Result<Long> = runCatching {
        val existing = profileFlow.value
            ?: throw IllegalStateException("Сначала заполните профиль ученика.")
        require(costPoints >= 0L) { "Некорректная стоимость." }
        if (existing.points < costPoints) {
            throw IllegalStateException("Недостаточно баллов (нужно $costPoints б.).")
        }
        val remaining = (existing.points - costPoints).coerceIn(0L, 1_000_000L)
        persistProfile(existing.copy(points = remaining))
        remaining
    }

    override suspend fun updateCustomization(
        costPoints: Long,
        equippedTitle: String?,
        unlockedTitles: List<String>?,
        activeThemeId: String?,
        unlockedThemes: List<String>?,
        avatarFrameId: String?,
        unlockedFrames: List<String>?
    ): Result<Unit> = runCatching {
        val existing = profileFlow.value
            ?: throw IllegalStateException("Сначала заполните профиль ученика.")
        if (costPoints > 0L && existing.points < costPoints) {
            throw IllegalStateException("Недостаточно баллов (нужно $costPoints б.).")
        }
        val remaining = (existing.points - costPoints.coerceAtLeast(0L)).coerceIn(0L, 1_000_000L)
        persistProfile(
            existing.copy(
                points = remaining,
                equippedTitle = (equippedTitle ?: existing.equippedTitle).ifBlank { "Новичок" }.take(50),
                unlockedTitles = (unlockedTitles ?: existing.unlockedTitles).ifEmpty { listOf("Новичок") }.distinct().take(20),
                activeThemeId = (activeThemeId ?: existing.activeThemeId).ifBlank { "chalkboard" }.take(40),
                unlockedThemes = (unlockedThemes ?: existing.unlockedThemes).ifEmpty { listOf("chalkboard") }.distinct().take(15),
                avatarFrameId = (avatarFrameId ?: existing.avatarFrameId).ifBlank { "none" }.take(40),
                unlockedFrames = (unlockedFrames ?: existing.unlockedFrames).ifEmpty { listOf("none") }.distinct().take(15)
            )
        )
    }

    override suspend fun setFavoriteSticker(stickerId: String): Result<Unit> = runCatching {
        val existing = profileFlow.value ?: return@runCatching
        persistProfile(existing.copy(favoriteStickerId = stickerId.trim().take(40)))
    }

    override suspend fun addTextbook(
        subject: String,
        title: String,
        author: String,
        grade: String,
        fileUriOrUrl: String,
        localPhotoPath: String,
        notes: String
    ): Result<String> = runCatching {
        val cleanSubject = subject.trim().take(80)
        val cleanTitle = title.trim().take(120)
        require(cleanSubject.isNotEmpty() && cleanTitle.isNotEmpty()) {
            "Укажите предмет и название учебника."
        }
        val id = "guest_book_${UUID.randomUUID()}"
        val book = TextbookItem(
            id = id,
            userId = "guest",
            subject = cleanSubject,
            title = cleanTitle,
            author = author.trim().take(80),
            grade = grade.trim().take(20),
            fileUriOrUrl = fileUriOrUrl.trim().take(600),
            localPhotoPath = localPhotoPath.trim().take(500),
            notes = notes.trim().take(4000)
        )
        persistTextbooks(listOf(book) + textbooksFlow.value)
        id
    }

    override suspend fun deleteTextbook(bookId: String, localPhotoPath: String): Result<Unit> = runCatching {
        persistTextbooks(textbooksFlow.value.filterNot { it.id == bookId })
        PhotoStorageHelper.deletePhotoIfExists(localPhotoPath)
    }

    override suspend fun sendSupportTicket(senderName: String, message: String): Result<String> = runCatching {
        val cleanMsg = message.trim().take(1500)
        require(cleanMsg.isNotEmpty()) { "Введите сообщение." }
        val id = "guest_ticket_${UUID.randomUUID()}"
        val ticket = SupportTicket(
            id = id,
            userId = "guest",
            senderName = senderName.trim().ifBlank { "Гость" }.take(60),
            message = cleanMsg,
            adminReply = "",
            status = "open"
        )
        persistTickets(ticketsFlow.value + ticket)
        id
    }

    override suspend fun adminUpdateUserProfile(
        targetUserId: String,
        points: Long,
        blocked: Boolean,
        role: String,
        unlockedStickers: List<String>,
        equippedTitle: String,
        unlockedTitles: List<String>,
        activeThemeId: String,
        unlockedThemes: List<String>,
        avatarFrameId: String,
        unlockedFrames: List<String>
    ): Result<Unit> = runCatching {
        val existing = profileFlow.value ?: return@runCatching
        if (existing.userId == targetUserId) {
            persistProfile(
                existing.copy(
                    points = points.coerceIn(0L, 1_000_000L),
                    blocked = blocked,
                    role = if (role == "admin") "admin" else "student",
                    unlockedStickers = unlockedStickers.distinct().take(30),
                    equippedTitle = equippedTitle.ifBlank { "Новичок" }.take(50),
                    unlockedTitles = (unlockedTitles + "Новичок").distinct().take(20),
                    activeThemeId = activeThemeId.ifBlank { "chalkboard" }.take(40),
                    unlockedThemes = (unlockedThemes + "chalkboard").distinct().take(15),
                    avatarFrameId = avatarFrameId.ifBlank { "none" }.take(40),
                    unlockedFrames = (unlockedFrames + "none").distinct().take(15)
                )
            )
        }
    }

    override suspend fun adminReplySupportTicket(
        ticketId: String,
        replyText: String,
        newStatus: String
    ): Result<Unit> = runCatching {
        val safeStatus = when (newStatus) {
            "open", "answered", "closed" -> newStatus
            else -> "answered"
        }
        val updated = ticketsFlow.value.map { t ->
            if (t.id == ticketId) {
                t.copy(adminReply = replyText.trim().take(1500), status = safeStatus)
            } else t
        }
        persistTickets(updated)
    }

    private fun buildLocalLeaderboard(profile: UserProfile?): List<LeaderboardEntry> {
        if (profile == null || profile.displayName.isBlank()) return emptyList()
        return listOf(
            LeaderboardEntry(
                id = profile.userId,
                userId = profile.userId,
                displayName = profile.displayName,
                className = profile.className,
                institution = profile.institution,
                points = profile.points,
                stickersCount = profile.unlockedStickers.size.toLong(),
                badgeEmoji = StickerCatalog.byId(profile.favoriteStickerId).emoji,
                badgeTitle = profile.equippedTitle.ifBlank { "Новичок" },
                isPublic = true
            )
        )
    }

    private fun persistProfile(profile: UserProfile) {
        val obj = JSONObject().apply {
            put("userId", profile.userId)
            put("displayName", profile.displayName)
            put("className", profile.className)
            put("institution", profile.institution)
            put("schoolWebsiteUrl", profile.schoolWebsiteUrl)
            put("points", profile.points)
            put("favoriteStickerId", profile.favoriteStickerId)
            put("unlockedStickers", JSONArray(profile.unlockedStickers))
            put("equippedTitle", profile.equippedTitle)
            put("unlockedTitles", JSONArray(profile.unlockedTitles))
            put("activeThemeId", profile.activeThemeId)
            put("unlockedThemes", JSONArray(profile.unlockedThemes))
            put("avatarFrameId", profile.avatarFrameId)
            put("unlockedFrames", JSONArray(profile.unlockedFrames))
            put("role", profile.role)
            put("blocked", profile.blocked)
        }
        prefs.edit().putString("guest_profile", obj.toString()).apply()
        profileFlow.value = profile
        leaderboardFlow.value = buildLocalLeaderboard(profile)
    }

    private fun readProfile(): UserProfile? {
        val raw = prefs.getString("guest_profile", null) ?: return null
        return try {
            val obj = JSONObject(raw)
            fun readStrList(key: String, fallback: List<String>): List<String> {
                val arr = obj.optJSONArray(key) ?: return fallback
                val list = (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
                return list.ifEmpty { fallback }
            }
            UserProfile(
                id = "guest",
                userId = obj.optString("userId", "guest"),
                displayName = obj.optString("displayName"),
                className = obj.optString("className"),
                institution = obj.optString("institution"),
                schoolWebsiteUrl = obj.optString("schoolWebsiteUrl"),
                points = obj.optLong("points", 0L),
                favoriteStickerId = obj.optString("favoriteStickerId", "starter"),
                unlockedStickers = readStrList("unlockedStickers", listOf("starter")),
                equippedTitle = obj.optString("equippedTitle", "Новичок"),
                unlockedTitles = readStrList("unlockedTitles", listOf("Новичок")),
                activeThemeId = obj.optString("activeThemeId", "chalkboard"),
                unlockedThemes = readStrList("unlockedThemes", listOf("chalkboard")),
                avatarFrameId = obj.optString("avatarFrameId", "none"),
                unlockedFrames = readStrList("unlockedFrames", listOf("none")),
                role = obj.optString("role", "student"),
                blocked = obj.optBoolean("blocked", false)
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun persistTextbooks(list: List<TextbookItem>) {
        val array = JSONArray()
        list.forEach { b ->
            array.put(
                JSONObject().apply {
                    put("id", b.id)
                    put("subject", b.subject)
                    put("title", b.title)
                    put("author", b.author)
                    put("grade", b.grade)
                    put("fileUriOrUrl", b.fileUriOrUrl)
                    put("localPhotoPath", b.localPhotoPath)
                    put("notes", b.notes)
                }
            )
        }
        prefs.edit().putString("guest_textbooks", array.toString()).apply()
        textbooksFlow.value = list
    }

    private fun readTextbooks(): List<TextbookItem> {
        val raw = prefs.getString("guest_textbooks", null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).map { idx ->
                val obj = array.getJSONObject(idx)
                TextbookItem(
                    id = obj.optString("id"),
                    userId = "guest",
                    subject = obj.optString("subject"),
                    title = obj.optString("title"),
                    author = obj.optString("author"),
                    grade = obj.optString("grade"),
                    fileUriOrUrl = obj.optString("fileUriOrUrl"),
                    localPhotoPath = obj.optString("localPhotoPath"),
                    notes = obj.optString("notes")
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun persistTickets(list: List<SupportTicket>) {
        val array = JSONArray()
        list.forEach { t ->
            array.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("senderName", t.senderName)
                    put("message", t.message)
                    put("adminReply", t.adminReply)
                    put("status", t.status)
                }
            )
        }
        prefs.edit().putString("guest_tickets", array.toString()).apply()
        ticketsFlow.value = list
    }

    private fun readTickets(): List<SupportTicket> {
        val raw = prefs.getString("guest_tickets", null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).map { idx ->
                val obj = array.getJSONObject(idx)
                SupportTicket(
                    id = obj.optString("id"),
                    userId = "guest",
                    senderName = obj.optString("senderName"),
                    message = obj.optString("message"),
                    adminReply = obj.optString("adminReply"),
                    status = obj.optString("status", "open")
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun persistLessons(list: List<Lesson>) {
        val sorted = list.sortedWith(
            compareBy<Lesson>(
                { it.dayOfWeek },
                { ScheduleTimeUtils.parseMinutes(it.startTime) ?: Int.MAX_VALUE },
                { it.orderIndex }
            )
        )
        val array = JSONArray()
        sorted.forEach { lesson ->
            array.put(
                JSONObject().apply {
                    put("id", lesson.id)
                    put("dayOfWeek", lesson.dayOfWeek)
                    put("orderIndex", lesson.orderIndex)
                    put("subject", lesson.subject)
                    put("startTime", lesson.startTime)
                    put("endTime", lesson.endTime)
                    put("room", lesson.room)
                    put("teacher", lesson.teacher)
                }
            )
        }
        prefs.edit().putString("guest_lessons", array.toString()).apply()
        lessonsFlow.value = sorted
    }

    private fun persistHomeworks(list: List<HomeworkItem>) {
        val sorted = list.sortedBy { it.completed }
        val array = JSONArray()
        sorted.forEach { hw ->
            array.put(
                JSONObject().apply {
                    put("id", hw.id)
                    put("subject", hw.subject)
                    put("title", hw.title)
                    put("details", hw.details)
                    put("aiHelp", hw.aiHelp)
                    put("localPhotoPath", hw.localPhotoPath)
                    put("sourceType", hw.sourceType)
                    put("targetDayOfWeek", hw.targetDayOfWeek)
                    put("completed", hw.completed)
                }
            )
        }
        prefs.edit().putString("guest_homeworks", array.toString()).apply()
        homeworksFlow.value = sorted
    }

    private fun readLessons(): List<Lesson> {
        val raw = prefs.getString("guest_lessons", null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).map { idx ->
                val obj = array.getJSONObject(idx)
                Lesson(
                    id = obj.optString("id"),
                    userId = "guest",
                    dayOfWeek = obj.optLong("dayOfWeek", 1L),
                    orderIndex = obj.optLong("orderIndex", 1L),
                    subject = obj.optString("subject"),
                    startTime = obj.optString("startTime", "09:00"),
                    endTime = obj.optString("endTime", "09:45"),
                    room = obj.optString("room"),
                    teacher = obj.optString("teacher")
                )
            }.sortedWith(
                compareBy<Lesson>(
                    { it.dayOfWeek },
                    { ScheduleTimeUtils.parseMinutes(it.startTime) ?: Int.MAX_VALUE },
                    { it.orderIndex }
                )
            )
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun readHomeworks(): List<HomeworkItem> {
        val raw = prefs.getString("guest_homeworks", null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).map { idx ->
                val obj = array.getJSONObject(idx)
                HomeworkItem(
                    id = obj.optString("id"),
                    userId = "guest",
                    subject = obj.optString("subject"),
                    title = obj.optString("title"),
                    details = obj.optString("details"),
                    aiHelp = obj.optString("aiHelp"),
                    localPhotoPath = obj.optString("localPhotoPath"),
                    sourceType = obj.optString("sourceType", "manual"),
                    targetDayOfWeek = obj.optLong("targetDayOfWeek", 0L),
                    completed = obj.optBoolean("completed", false)
                )
            }.sortedBy { it.completed }
        } catch (_: Exception) {
            emptyList()
        }
    }
}

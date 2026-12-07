package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class StudyRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Войдите в аккаунт Google перед работой с расписанием.")
    }

    fun observeLessons(userId: String): Flow<List<Lesson>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/lessons"
        emitAll(
            db.collection("users").document(userId).collection("lessons")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Lesson::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<Lesson>({ it.dayOfWeek }, { ScheduleTimeUtils.parseMinutes(it.startTime) ?: Int.MAX_VALUE }, { it.orderIndex })
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeHomeworks(userId: String): Flow<List<HomeworkItem>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/homeworks"
        emitAll(
            db.collection("users").document(userId).collection("homeworks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        HomeworkItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<HomeworkItem>({ it.completed }, { -(it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L) })
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveLesson(
        lessonId: String?,
        dayOfWeek: Int,
        orderIndex: Int,
        subject: String,
        startTime: String,
        endTime: String,
        room: String,
        teacher: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/lessons/${lessonId ?: "new"}"
        return try {
            val activeUid = requireUserId()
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

            val cleanRoom = room.trim().take(40)
            val cleanTeacher = teacher.trim().take(80)

            val lessonsCol = db.collection("users").document(activeUid).collection("lessons")
            if (lessonId.isNullOrBlank()) {
                val docRef = lessonsCol.document()
                val payload = mapOf(
                    "userId" to activeUid,
                    "dayOfWeek" to dayOfWeek.toLong(),
                    "orderIndex" to orderIndex.toLong(),
                    "subject" to cleanSubject,
                    "startTime" to cleanStart,
                    "endTime" to cleanEnd,
                    "room" to cleanRoom,
                    "teacher" to cleanTeacher,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val docRef = lessonsCol.document(lessonId)
                docRef.update(
                    mapOf(
                        "dayOfWeek" to dayOfWeek.toLong(),
                        "orderIndex" to orderIndex.toLong(),
                        "subject" to cleanSubject,
                        "startTime" to cleanStart,
                        "endTime" to cleanEnd,
                        "room" to cleanRoom,
                        "teacher" to cleanTeacher,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (lessonId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteLesson(lessonId: String): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/lessons/$lessonId"
        return try {
            val activeUid = requireUserId()
            require(lessonId.isNotBlank()) { "ID урока пустой." }
            db.collection("users").document(activeUid).collection("lessons")
                .document(lessonId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addStarterSchedule(dayOfWeek: Int): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/lessons"
        return try {
            val activeUid = requireUserId()
            val col = db.collection("users").document(activeUid).collection("lessons")
            val batch = db.batch()
            val starter = listOf(
                Triple(1L, "Алгебра", "08:30" to "09:15") to "каб. 204",
                Triple(2L, "Физика", "09:25" to "10:10") to "каб. 312",
                Triple(3L, "Русский язык", "10:30" to "11:15") to "каб. 108",
                Triple(4L, "Английский язык", "11:25" to "12:10") to "каб. 215"
            )
            starter.forEach { (info, room) ->
                val (order, subj, times) = info
                val docRef = col.document()
                batch.set(
                    docRef,
                    mapOf(
                        "userId" to activeUid,
                        "dayOfWeek" to dayOfWeek.toLong(),
                        "orderIndex" to order,
                        "subject" to subj,
                        "startTime" to times.first,
                        "endTime" to times.second,
                        "room" to room,
                        "teacher" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun replaceDaySchedule(
        dayOfWeek: Int,
        drafts: List<DiaryLessonDraft>,
        replaceExisting: Boolean,
        importHomeworks: Boolean,
        source: HomeworkSource
    ): Result<Int> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/lessons"
        return try {
            val activeUid = requireUserId()
            require(dayOfWeek in 1..7) { "Некорректный день недели." }
            require(drafts.isNotEmpty()) { "Список уроков пуст." }

            val lessonsCol = db.collection("users").document(activeUid).collection("lessons")
            val hwCol = db.collection("users").document(activeUid).collection("homeworks")
            val batch = db.batch()

            val boundedDrafts = drafts.take(45)
            val affectedDays = boundedDrafts.map { d ->
                if (d.dayOfWeek in 1..7) d.dayOfWeek else dayOfWeek
            }.distinct()

            if (replaceExisting) {
                affectedDays.forEach { targetDay ->
                    val existingSnapshot = lessonsCol.whereEqualTo("dayOfWeek", targetDay.toLong()).get().await()
                    existingSnapshot.documents.forEach { doc ->
                        batch.delete(doc.reference)
                    }
                }
            }

            var savedLessonsCount = 0
            boundedDrafts.forEach { draft ->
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

                val lessonDoc = lessonsCol.document()
                batch.set(
                    lessonDoc,
                    mapOf(
                        "userId" to activeUid,
                        "dayOfWeek" to targetDay.toLong(),
                        "orderIndex" to order.toLong(),
                        "subject" to cleanSubject,
                        "startTime" to startTime,
                        "endTime" to endTime,
                        "room" to draft.room.trim().take(40),
                        "teacher" to draft.teacher.trim().take(80),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                savedLessonsCount++

                if (importHomeworks && draft.homeworkSummary.isNotBlank()) {
                    val hwDoc = hwCol.document()
                    val cleanHw = draft.homeworkSummary.trim()
                    batch.set(
                        hwDoc,
                        mapOf(
                            "userId" to activeUid,
                            "subject" to cleanSubject,
                            "title" to cleanHw.take(200),
                            "details" to cleanHw.take(4000),
                            "aiHelp" to "",
                            "localPhotoPath" to "",
                            "sourceType" to source.wireValue,
                            "targetDayOfWeek" to targetDay.toLong(),
                            "completed" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            batch.commit().await()
            Result.success(savedLessonsCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun clearDaySchedule(dayOfWeek: Int): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/lessons"
        return try {
            val activeUid = requireUserId()
            require(dayOfWeek in 1..7) { "Некорректный день недели." }
            val lessonsCol = db.collection("users").document(activeUid).collection("lessons")
            val existing = lessonsCol.whereEqualTo("dayOfWeek", dayOfWeek.toLong()).get().await()
            if (existing.isEmpty) return Result.success(Unit)
            val batch = db.batch()
            existing.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addHomework(
        subject: String,
        title: String,
        details: String,
        aiHelp: String,
        localPhotoPath: String,
        source: HomeworkSource,
        targetDayOfWeek: Int
    ): Result<String> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/homeworks"
        return try {
            val activeUid = requireUserId()
            val cleanSubject = subject.trim().take(80)
            val cleanTitle = title.trim().take(200)
            require(cleanSubject.isNotEmpty()) { "Укажите предмет для домашнего задания." }
            require(cleanTitle.isNotEmpty()) { "Укажите краткое задание (оно попадёт на виджет)." }
            val cleanDetails = details.trim().take(4000)
            val cleanAiHelp = aiHelp.trim().take(12000)
            val cleanPhotoPath = localPhotoPath.trim().take(500)
            val safeDay = targetDayOfWeek.coerceIn(0, 7)

            val docRef = db.collection("users").document(activeUid)
                .collection("homeworks").document()
            val payload = mapOf(
                "userId" to activeUid,
                "subject" to cleanSubject,
                "title" to cleanTitle,
                "details" to cleanDetails,
                "aiHelp" to cleanAiHelp,
                "localPhotoPath" to cleanPhotoPath,
                "sourceType" to source.wireValue,
                "targetDayOfWeek" to safeDay.toLong(),
                "completed" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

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
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/homeworks/$homeworkId"
        return try {
            val activeUid = requireUserId()
            require(homeworkId.isNotBlank()) { "ID задания пустой." }
            val cleanSubject = subject.trim().take(80)
            val cleanTitle = title.trim().take(200)
            require(cleanSubject.isNotEmpty() && cleanTitle.isNotEmpty()) {
                "Предмет и краткое описание обязательны."
            }
            val safeSource = HomeworkSource.fromWire(sourceType).wireValue
            db.collection("users").document(activeUid).collection("homeworks")
                .document(homeworkId)
                .update(
                    mapOf(
                        "subject" to cleanSubject,
                        "title" to cleanTitle,
                        "details" to details.trim().take(4000),
                        "aiHelp" to aiHelp.trim().take(12000),
                        "localPhotoPath" to localPhotoPath.trim().take(500),
                        "sourceType" to safeSource,
                        "targetDayOfWeek" to targetDayOfWeek.coerceIn(0, 7).toLong(),
                        "completed" to completed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleHomeworkCompleted(homeworkId: String, completed: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/homeworks/$homeworkId"
        return try {
            val activeUid = requireUserId()
            require(homeworkId.isNotBlank()) { "ID задания пустой." }
            db.collection("users").document(activeUid).collection("homeworks")
                .document(homeworkId)
                .update(
                    mapOf(
                        "completed" to completed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteHomework(homeworkId: String, localPhotoPath: String): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/homeworks/$homeworkId"
        return try {
            val activeUid = requireUserId()
            require(homeworkId.isNotBlank()) { "ID задания пустой." }
            db.collection("users").document(activeUid).collection("homeworks")
                .document(homeworkId).delete().await()
            PhotoStorageHelper.deletePhotoIfExists(localPhotoPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "userProfiles/$userId"
        emitAll(
            db.collection("userProfiles").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveUserProfile(
        displayName: String,
        className: String,
        institution: String,
        schoolWebsiteUrl: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "userProfiles/${uid ?: "unauthenticated"}"
        return try {
            val activeUid = requireUserId()
            val cleanName = displayName.trim().take(60)
            require(cleanName.isNotEmpty()) { "Укажите ваше имя." }
            val cleanClass = className.trim().take(30)
            val cleanInstitution = institution.trim().take(120)
            val cleanSite = schoolWebsiteUrl.trim().take(300)

            val docRef = db.collection("userProfiles").document(activeUid)
            val existing = docRef.get().await()
            val currentPoints: Long
            val currentStickers: List<String>
            val currentFav: String
            val currentTitle: String

            if (!existing.exists()) {
                currentPoints = 15L
                currentStickers = listOf("starter")
                currentFav = "starter"
                currentTitle = "Новичок"
                docRef.set(
                    mapOf(
                        "userId" to activeUid,
                        "displayName" to cleanName,
                        "className" to cleanClass,
                        "institution" to cleanInstitution,
                        "schoolWebsiteUrl" to cleanSite,
                        "points" to currentPoints,
                        "favoriteStickerId" to currentFav,
                        "unlockedStickers" to currentStickers,
                        "equippedTitle" to currentTitle,
                        "unlockedTitles" to listOf("Новичок"),
                        "activeThemeId" to "chalkboard",
                        "unlockedThemes" to listOf("chalkboard"),
                        "avatarFrameId" to "none",
                        "unlockedFrames" to listOf("none"),
                        "role" to "student",
                        "blocked" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val parsed = existing.toObject(UserProfile::class.java)
                currentPoints = parsed?.points ?: 0L
                currentStickers = (parsed?.unlockedStickers ?: listOf("starter"))
                    .ifEmpty { listOf("starter") }
                    .distinct()
                    .take(30)
                currentFav = (parsed?.favoriteStickerId ?: "starter").take(40)
                currentTitle = (parsed?.equippedTitle ?: "Новичок").take(50)
                docRef.update(
                    mapOf(
                        "displayName" to cleanName,
                        "className" to cleanClass,
                        "institution" to cleanInstitution,
                        "schoolWebsiteUrl" to cleanSite,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            syncLeaderboardEntry(
                userId = activeUid,
                displayName = cleanName,
                className = cleanClass,
                institution = cleanInstitution,
                points = currentPoints,
                stickersCount = currentStickers.size.toLong(),
                badgeEmoji = StickerCatalog.byId(currentFav).emoji,
                badgeTitle = currentTitle
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun awardPointsAndSticker(
        pointsDelta: Long,
        stickerIdToUnlock: String?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "userProfiles/${uid ?: "unauthenticated"}"
        return try {
            val activeUid = requireUserId()
            val docRef = db.collection("userProfiles").document(activeUid)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) return Result.success(Unit)
            val existing = snapshot.toObject(UserProfile::class.java) ?: return Result.success(Unit)
            val newPoints = (existing.points + pointsDelta).coerceIn(0L, 1_000_000L)
            val updatedStickers = computeUnlockedStickers(
                points = newPoints,
                existing = existing.unlockedStickers,
                unlockId = stickerIdToUnlock
            )
            val fav = existing.favoriteStickerId.ifBlank { "starter" }.take(40)

            docRef.update(
                mapOf(
                    "points" to newPoints,
                    "unlockedStickers" to updatedStickers,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            syncLeaderboardEntry(
                userId = activeUid,
                displayName = existing.displayName,
                className = existing.className,
                institution = existing.institution,
                points = newPoints,
                stickersCount = updatedStickers.size.toLong(),
                badgeEmoji = StickerCatalog.byId(fav).emoji,
                badgeTitle = existing.equippedTitle.ifBlank { "Новичок" }
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun spendPoints(costPoints: Long): Result<Long> {
        val uid = auth.currentUser?.uid
        val path = "userProfiles/${uid ?: "unauthenticated"}"
        return try {
            val activeUid = requireUserId()
            require(costPoints >= 0L) { "Некорректная стоимость." }
            val docRef = db.collection("userProfiles").document(activeUid)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                return Result.failure(IllegalStateException("Сначала заполните профиль ученика."))
            }
            val existing = snapshot.toObject(UserProfile::class.java)
                ?: return Result.failure(IllegalStateException("Профиль не найден."))
            if (existing.points < costPoints) {
                return Result.failure(IllegalStateException("Недостаточно баллов (нужно $costPoints б.)."))
            }
            val newPoints = (existing.points - costPoints).coerceIn(0L, 1_000_000L)
            docRef.update(
                mapOf(
                    "points" to newPoints,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            syncLeaderboardEntry(
                userId = activeUid,
                displayName = existing.displayName,
                className = existing.className,
                institution = existing.institution,
                points = newPoints,
                stickersCount = existing.unlockedStickers.size.toLong(),
                badgeEmoji = StickerCatalog.byId(existing.favoriteStickerId).emoji,
                badgeTitle = existing.equippedTitle.ifBlank { "Новичок" }
            )
            Result.success(newPoints)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCustomization(
        costPoints: Long,
        equippedTitle: String?,
        unlockedTitles: List<String>?,
        activeThemeId: String?,
        unlockedThemes: List<String>?,
        avatarFrameId: String?,
        unlockedFrames: List<String>?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "userProfiles/${uid ?: "unauthenticated"}"
        return try {
            val activeUid = requireUserId()
            val docRef = db.collection("userProfiles").document(activeUid)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                return Result.failure(IllegalStateException("Сначала сохраните профиль ученика."))
            }
            val existing = snapshot.toObject(UserProfile::class.java)
                ?: return Result.failure(IllegalStateException("Профиль не найден."))
            if (costPoints > 0L && existing.points < costPoints) {
                return Result.failure(IllegalStateException("Недостаточно баллов (нужно $costPoints б.)."))
            }
            val newPoints = (existing.points - costPoints.coerceAtLeast(0L)).coerceIn(0L, 1_000_000L)
            val nextTitle = (equippedTitle ?: existing.equippedTitle).ifBlank { "Новичок" }.take(50)
            val nextTitles = (unlockedTitles ?: existing.unlockedTitles).ifEmpty { listOf("Новичок") }.distinct().take(20)
            val nextTheme = (activeThemeId ?: existing.activeThemeId).ifBlank { "chalkboard" }.take(40)
            val nextThemes = (unlockedThemes ?: existing.unlockedThemes).ifEmpty { listOf("chalkboard") }.distinct().take(15)
            val nextFrame = (avatarFrameId ?: existing.avatarFrameId).ifBlank { "none" }.take(40)
            val nextFrames = (unlockedFrames ?: existing.unlockedFrames).ifEmpty { listOf("none") }.distinct().take(15)

            docRef.update(
                mapOf(
                    "points" to newPoints,
                    "equippedTitle" to nextTitle,
                    "unlockedTitles" to nextTitles,
                    "activeThemeId" to nextTheme,
                    "unlockedThemes" to nextThemes,
                    "avatarFrameId" to nextFrame,
                    "unlockedFrames" to nextFrames,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            syncLeaderboardEntry(
                userId = activeUid,
                displayName = existing.displayName,
                className = existing.className,
                institution = existing.institution,
                points = newPoints,
                stickersCount = existing.unlockedStickers.size.toLong(),
                badgeEmoji = StickerCatalog.byId(existing.favoriteStickerId).emoji,
                badgeTitle = nextTitle
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setFavoriteSticker(stickerId: String): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "userProfiles/${uid ?: "unauthenticated"}"
        return try {
            val activeUid = requireUserId()
            val cleanId = stickerId.trim().take(40)
            val docRef = db.collection("userProfiles").document(activeUid)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) return Result.success(Unit)
            val existing = snapshot.toObject(UserProfile::class.java) ?: return Result.success(Unit)
            docRef.update(
                mapOf(
                    "favoriteStickerId" to cleanId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            syncLeaderboardEntry(
                userId = activeUid,
                displayName = existing.displayName,
                className = existing.className,
                institution = existing.institution,
                points = existing.points,
                stickersCount = existing.unlockedStickers.size.toLong(),
                badgeEmoji = StickerCatalog.byId(cleanId).emoji,
                badgeTitle = existing.equippedTitle.ifBlank { "Новичок" }
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun syncLeaderboardEntry(
        userId: String,
        displayName: String,
        className: String,
        institution: String,
        points: Long,
        stickersCount: Long,
        badgeEmoji: String,
        badgeTitle: String = "Новичок"
    ) {
        val cleanName = displayName.trim().take(60)
        if (cleanName.isEmpty()) return
        val lbDoc = db.collection("leaderboard").document(userId)
        lbDoc.set(
            mapOf(
                "userId" to userId,
                "displayName" to cleanName,
                "className" to className.trim().take(30),
                "institution" to institution.trim().take(120),
                "points" to points.coerceIn(0L, 1_000_000L),
                "stickersCount" to stickersCount.coerceIn(0L, 30L),
                "badgeEmoji" to badgeEmoji.take(12),
                "badgeTitle" to badgeTitle.trim().take(50),
                "isPublic" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    fun observeLeaderboard(): Flow<List<LeaderboardEntry>> = flow {
        val path = "leaderboard"
        emitAll(
            db.collection("leaderboard")
                .whereEqualTo("isPublic", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LeaderboardEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.points }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeTextbooks(userId: String): Flow<List<TextbookItem>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/textbooks"
        emitAll(
            db.collection("users").document(userId).collection("textbooks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        TextbookItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addTextbook(
        subject: String,
        title: String,
        author: String,
        grade: String,
        fileUriOrUrl: String,
        localPhotoPath: String,
        notes: String
    ): Result<String> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/textbooks"
        return try {
            val activeUid = requireUserId()
            val cleanSubject = subject.trim().take(80)
            val cleanTitle = title.trim().take(120)
            require(cleanSubject.isNotEmpty() && cleanTitle.isNotEmpty()) {
                "Укажите предмет и название учебника."
            }
            val docRef = db.collection("users").document(activeUid).collection("textbooks").document()
            docRef.set(
                mapOf(
                    "userId" to activeUid,
                    "subject" to cleanSubject,
                    "title" to cleanTitle,
                    "author" to author.trim().take(80),
                    "grade" to grade.trim().take(20),
                    "fileUriOrUrl" to fileUriOrUrl.trim().take(600),
                    "localPhotoPath" to localPhotoPath.trim().take(500),
                    "notes" to notes.trim().take(4000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTextbook(bookId: String, localPhotoPath: String): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/textbooks/$bookId"
        return try {
            val activeUid = requireUserId()
            require(bookId.isNotBlank()) { "ID учебника пустой." }
            db.collection("users").document(activeUid).collection("textbooks")
                .document(bookId).delete().await()
            PhotoStorageHelper.deletePhotoIfExists(localPhotoPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeSupportTickets(userId: String): Flow<List<SupportTicket>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "supportTickets"
        emitAll(
            db.collection("supportTickets")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SupportTicket::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun sendSupportTicket(senderName: String, message: String): Result<String> {
        val uid = auth.currentUser?.uid
        val path = "supportTickets"
        return try {
            val activeUid = requireUserId()
            val cleanMsg = message.trim().take(1500)
            require(cleanMsg.isNotEmpty()) { "Введите сообщение." }
            val cleanSender = senderName.trim().ifBlank { "Ученик" }.take(60)
            val docRef = db.collection("supportTickets").document()
            docRef.set(
                mapOf(
                    "userId" to activeUid,
                    "senderName" to cleanSender,
                    "message" to cleanMsg,
                    "adminReply" to "",
                    "status" to "open",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun hasServerAdminAccess(): Boolean {
        val user = auth.currentUser ?: return false
        if (user.isEmailVerified && user.email == "timurdavidkhan@gmail.com") {
            return true
        }
        return try {
            val doc = db.collection("admins").document(user.uid).get().await()
            doc.exists()
        } catch (_: Exception) {
            false
        }
    }

    fun observeAllProfilesForAdmin(): Flow<List<UserProfile>> = flow {
        val path = "userProfiles"
        emitAll(
            db.collection("userProfiles")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.points }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllSupportTicketsForAdmin(): Flow<List<SupportTicket>> = flow {
        val path = "supportTickets"
        emitAll(
            db.collection("supportTickets")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SupportTicket::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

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
    ): Result<Unit> {
        val path = "userProfiles/$targetUserId"
        return try {
            requireUserId()
            val safeRole = if (role == "admin") "admin" else "student"
            val safePoints = points.coerceIn(0L, 1_000_000L)
            val safeStickers = unlockedStickers.distinct().take(30)
            val safeTitle = equippedTitle.ifBlank { "Новичок" }.take(50)
            val safeTitles = (unlockedTitles + "Новичок").distinct().take(20)
            val safeTheme = activeThemeId.ifBlank { "chalkboard" }.take(40)
            val safeThemes = (unlockedThemes + "chalkboard").distinct().take(15)
            val safeFrame = avatarFrameId.ifBlank { "none" }.take(40)
            val safeFrames = (unlockedFrames + "none").distinct().take(15)

            val docRef = db.collection("userProfiles").document(targetUserId)
            val snap = docRef.get().await()
            val existing = snap.toObject(UserProfile::class.java)
            docRef.update(
                mapOf(
                    "points" to safePoints,
                    "blocked" to blocked,
                    "role" to safeRole,
                    "unlockedStickers" to safeStickers,
                    "equippedTitle" to safeTitle,
                    "unlockedTitles" to safeTitles,
                    "activeThemeId" to safeTheme,
                    "unlockedThemes" to safeThemes,
                    "avatarFrameId" to safeFrame,
                    "unlockedFrames" to safeFrames,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (existing != null) {
                syncLeaderboardEntry(
                    userId = targetUserId,
                    displayName = existing.displayName,
                    className = existing.className,
                    institution = existing.institution,
                    points = safePoints,
                    stickersCount = safeStickers.size.toLong(),
                    badgeEmoji = StickerCatalog.byId(existing.favoriteStickerId).emoji,
                    badgeTitle = safeTitle
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminReplySupportTicket(
        ticketId: String,
        replyText: String,
        newStatus: String
    ): Result<Unit> {
        val path = "supportTickets/$ticketId"
        return try {
            requireUserId()
            val safeStatus = when (newStatus) {
                "open", "answered", "closed" -> newStatus
                else -> "answered"
            }
            db.collection("supportTickets").document(ticketId)
                .update(
                    mapOf(
                        "adminReply" to replyText.trim().take(1500),
                        "status" to safeStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}

internal fun computeUnlockedStickers(
    points: Long,
    existing: List<String>,
    unlockId: String?
): List<String> {
    val set = existing.filter { it.isNotBlank() }.toMutableSet()
    set.add("starter")
    if (!unlockId.isNullOrBlank()) {
        set.add(unlockId.trim().take(40))
    }
    if (points >= 250L) set.add("gold_star")
    if (points >= 500L) set.add("legend")
    return set.toList().take(30)
}

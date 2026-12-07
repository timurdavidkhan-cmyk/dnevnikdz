package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiChatMessage
import com.example.ai.HomeworkAiService
import com.example.ai.HomeworkAnalysisResult
import com.example.data.AvatarFrameDef
import com.example.data.CommuteHelper
import com.example.data.CommutePlan
import com.example.data.CommutePrefsStore
import com.example.data.CommuteSettings
import com.example.data.DiaryLessonDraft
import com.example.data.EconomyPrefsStore
import com.example.data.HomeworkItem
import com.example.data.HomeworkSource
import com.example.data.LeaderboardEntry
import com.example.data.Lesson
import com.example.data.LiveStudyStatus
import com.example.data.PetShopItem
import com.example.data.PetSpecies
import com.example.data.PhotoStorageHelper
import com.example.data.QuestProgressItem
import com.example.data.ScheduleTimeUtils
import com.example.data.SchoolSiteCandidate
import com.example.data.SchoolWebsiteParseResult
import com.example.data.SchoolWebsiteParser
import com.example.data.StudyStore
import com.example.data.SupportTicket
import com.example.data.TamagotchiState
import com.example.data.TextbookItem
import com.example.data.ThemeDef
import com.example.data.TitleDef
import com.example.data.TransportMode
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.notifications.NotificationSettings
import com.example.notifications.StudyNotificationHelper
import com.example.widget.WidgetSnapshotStore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.security.MessageDigest
import java.util.Calendar
import java.util.Locale

private const val TAG = "StudyViewModel"
private const val STOP_TIMEOUT_MS = 5_000L
private const val ADMIN_UNLOCK_HASH = "e24df920078c3dd4e7e8d2442f00e5c9ab2a231bb3918d65cc50906e49ecaef4"

sealed interface AiTaskState {
    data object Idle : AiTaskState
    data object Loading : AiTaskState
    data class Success(val result: HomeworkAnalysisResult) : AiTaskState
    data class Error(val message: String) : AiTaskState
}

sealed interface DiaryImportState {
    data object Idle : DiaryImportState
    data object Loading : DiaryImportState
    data class Preview(
        val detectedDayOfWeek: Int,
        val drafts: List<DiaryLessonDraft>,
        val photoPaths: List<String>
    ) : DiaryImportState
    data class Error(val message: String) : DiaryImportState
}

sealed interface ChatStreamState {
    data object Idle : ChatStreamState
    data object Loading : ChatStreamState
    data class Streaming(val partialText: String) : ChatStreamState
    data class Error(val message: String) : ChatStreamState
}

sealed interface SchoolWebsiteState {
    data object Idle : SchoolWebsiteState
    data object Searching : SchoolWebsiteState
    data class Candidates(val items: List<SchoolSiteCandidate>) : SchoolWebsiteState
    data object Loading : SchoolWebsiteState
    data class Success(val result: SchoolWebsiteParseResult) : SchoolWebsiteState
    data class Error(val message: String) : SchoolWebsiteState
}

sealed interface TextbookAiState {
    data object Idle : TextbookAiState
    data object Loading : TextbookAiState
    data class Answer(val bookTitle: String, val text: String) : TextbookAiState
    data class Error(val message: String) : TextbookAiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class StudyViewModel(
    private val store: StudyStore,
    private val aiService: HomeworkAiService,
    private val appContext: Context,
    private val sessionKey: String = "guest"
) : ViewModel() {

    private val tickerFlow = flow {
        while (true) {
            emit(Calendar.getInstance())
            delay(30_000L)
        }
    }

    val lessonsState: StateFlow<UiState<List<Lesson>>> = store.observeLessons()
        .map<List<Lesson>, UiState<List<Lesson>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing lessons", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Не удалось загрузить расписание"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val homeworksState: StateFlow<UiState<List<HomeworkItem>>> = store.observeHomeworks()
        .map<List<HomeworkItem>, UiState<List<HomeworkItem>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing homeworks", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Не удалось загрузить домашние задания"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val userProfileState: StateFlow<UiState<UserProfile?>> = store.observeUserProfile()
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing user profile", error)
            emit(UiState.Error(error.localizedMessage ?: "Не удалось загрузить профиль"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> = store.observeLeaderboard()
        .map<List<LeaderboardEntry>, UiState<List<LeaderboardEntry>>> { UiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing leaderboard", error)
            emit(UiState.Error(error.localizedMessage ?: "Не удалось загрузить лидерборд"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val textbooksState: StateFlow<UiState<List<TextbookItem>>> = store.observeTextbooks()
        .map<List<TextbookItem>, UiState<List<TextbookItem>>> { UiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing textbooks", error)
            emit(UiState.Error(error.localizedMessage ?: "Не удалось загрузить учебники"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val supportTicketsState: StateFlow<UiState<List<SupportTicket>>> = store.observeSupportTickets()
        .map<List<SupportTicket>, UiState<List<SupportTicket>>> { UiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing support tickets", error)
            emit(UiState.Error(error.localizedMessage ?: "Не удалось загрузить обращения"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    private val _isAdminUnlocked = MutableStateFlow(false)
    val isAdminUnlocked: StateFlow<Boolean> = _isAdminUnlocked.asStateFlow()

    private val _hasServerAdminAccess = MutableStateFlow(false)
    val hasServerAdminAccess: StateFlow<Boolean> = _hasServerAdminAccess.asStateFlow()

    private val _openAdminWindowRequested = MutableStateFlow(false)
    val openAdminWindowRequested: StateFlow<Boolean> = _openAdminWindowRequested.asStateFlow()

    private var adminKeywordCount = 0

    val adminProfilesState: StateFlow<List<UserProfile>> = _isAdminUnlocked
        .flatMapLatest { unlocked ->
            if (unlocked) store.observeAllProfilesForAdmin().catch { emit(emptyList()) }
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val adminTicketsState: StateFlow<List<SupportTicket>> = _isAdminUnlocked
        .flatMapLatest { unlocked ->
            if (unlocked) store.observeAllSupportTicketsForAdmin().catch { emit(emptyList()) }
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val liveStatus: StateFlow<LiveStudyStatus> = combine(
        lessonsState,
        homeworksState,
        tickerFlow
    ) { lessonsUi, hwUi, now ->
        val lessons = (lessonsUi as? UiState.Success)?.data ?: emptyList()
        val homeworks = (hwUi as? UiState.Success)?.data ?: emptyList()
        ScheduleTimeUtils.computeLiveStatus(lessons, homeworks, now)
    }.onEach {
        val lessons = (lessonsState.value as? UiState.Success)?.data
        val homeworks = (homeworksState.value as? UiState.Success)?.data
        if (lessons != null && homeworks != null) {
            WidgetSnapshotStore.saveSnapshot(appContext, lessons, homeworks)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = ScheduleTimeUtils.computeLiveStatus(emptyList(), emptyList())
    )

    private val _selectedDay = MutableStateFlow(ScheduleTimeUtils.todayIsoDay())
    val selectedDay: StateFlow<Int> = _selectedDay.asStateFlow()

    private val _aiAnalysisState = MutableStateFlow<AiTaskState>(AiTaskState.Idle)
    val aiAnalysisState: StateFlow<AiTaskState> = _aiAnalysisState.asStateFlow()

    private val _diaryImportState = MutableStateFlow<DiaryImportState>(DiaryImportState.Idle)
    val diaryImportState: StateFlow<DiaryImportState> = _diaryImportState.asStateFlow()

    private val _schoolWebsiteState = MutableStateFlow<SchoolWebsiteState>(SchoolWebsiteState.Idle)
    val schoolWebsiteState: StateFlow<SchoolWebsiteState> = _schoolWebsiteState.asStateFlow()

    private val _textbookAiState = MutableStateFlow<TextbookAiState>(TextbookAiState.Idle)
    val textbookAiState: StateFlow<TextbookAiState> = _textbookAiState.asStateFlow()

    private val _notificationSettings = MutableStateFlow(StudyNotificationHelper.loadSettings(appContext))
    val notificationSettings: StateFlow<NotificationSettings> = _notificationSettings.asStateFlow()

    private val _tamagotchiState = MutableStateFlow(EconomyPrefsStore.loadTamagotchi(appContext, sessionKey))
    val tamagotchiState: StateFlow<TamagotchiState> = _tamagotchiState.asStateFlow()

    private val _questsState = MutableStateFlow(EconomyPrefsStore.getQuestsSnapshot(appContext, sessionKey))
    val questsState: StateFlow<List<QuestProgressItem>> = _questsState.asStateFlow()

    private val _focusTimerSecondsRemaining = MutableStateFlow(0)
    val focusTimerSecondsRemaining: StateFlow<Int> = _focusTimerSecondsRemaining.asStateFlow()

    private val _focusTimerTotalSeconds = MutableStateFlow(15 * 60)
    val focusTimerTotalSeconds: StateFlow<Int> = _focusTimerTotalSeconds.asStateFlow()

    private val _focusTimerRunning = MutableStateFlow(false)
    val focusTimerRunning: StateFlow<Boolean> = _focusTimerRunning.asStateFlow()

    private var focusTimerJob: Job? = null

    private val _commuteSettings = MutableStateFlow(CommutePrefsStore.load(appContext, sessionKey))
    val commuteSettings: StateFlow<CommuteSettings> = _commuteSettings.asStateFlow()

    private val _commutePlan = MutableStateFlow<CommutePlan?>(null)
    val commutePlan: StateFlow<CommutePlan?> = _commutePlan.asStateFlow()

    private val _isCalculatingCommute = MutableStateFlow(false)
    val isCalculatingCommute: StateFlow<Boolean> = _isCalculatingCommute.asStateFlow()

    private val _commuteError = MutableStateFlow<String?>(null)
    val commuteError: StateFlow<String?> = _commuteError.asStateFlow()

    val autoFirstLessonHint: StateFlow<Pair<String, String>> = lessonsState
        .map { ui ->
            val lessons = (ui as? UiState.Success)?.data ?: emptyList()
            resolveAutoFirstLesson(lessons)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), "08:30" to "По умолчанию")

    private val _chatMessages = MutableStateFlow<Map<String, List<AiChatMessage>>>(emptyMap())
    val chatMessages: StateFlow<Map<String, List<AiChatMessage>>> = _chatMessages.asStateFlow()

    private val _chatStreamState = MutableStateFlow<ChatStreamState>(ChatStreamState.Idle)
    val chatStreamState: StateFlow<ChatStreamState> = _chatStreamState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        viewModelScope.launch {
            autoFirstLessonHint.collect {
                val s = _commuteSettings.value
                if (s.homeLat != null && s.schoolLat != null) {
                    recalculateCommute()
                }
            }
        }
        checkTamagotchiAttentionNotification(force = false)
    }

    fun selectDay(day: Int) {
        _selectedDay.value = day.coerceIn(1, 7)
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun resetAiAnalysis() {
        _aiAnalysisState.value = AiTaskState.Idle
    }

    fun resetDiaryImport() {
        _diaryImportState.value = DiaryImportState.Idle
    }

    fun resetSchoolWebsiteState() {
        _schoolWebsiteState.value = SchoolWebsiteState.Idle
    }

    fun resetTextbookAiState() {
        _textbookAiState.value = TextbookAiState.Idle
    }

    fun consumeAdminWindowRequest() {
        _openAdminWindowRequested.value = false
    }

    fun openAdminWindow() {
        if (_isAdminUnlocked.value) {
            _openAdminWindowRequested.value = true
        }
    }

    // --- Profile, Stickers & Leaderboard ---

    fun saveUserProfile(
        displayName: String,
        className: String,
        institution: String,
        schoolWebsiteUrl: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            store.saveUserProfile(
                displayName = displayName,
                className = className,
                institution = institution,
                schoolWebsiteUrl = schoolWebsiteUrl
            ).onSuccess {
                _snackbarMessage.value = "Профиль ученика сохранён"
                onDone()
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Не удалось сохранить профиль"
            }
        }
    }

    fun setFavoriteSticker(stickerId: String) {
        viewModelScope.launch {
            store.setFavoriteSticker(stickerId)
                .onSuccess { _snackbarMessage.value = "Значок профиля обновлён" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Ошибка выбора стикера" }
        }
    }

    // --- Scarce Quests, Games & Focus Timer ---

    private fun incrementQuest(questId: String, delta: Int = 1) {
        _questsState.value = EconomyPrefsStore.incrementQuestProgress(appContext, sessionKey, questId, delta)
    }

    fun claimQuest(questId: String) {
        val item = _questsState.value.firstOrNull { it.def.id == questId } ?: return
        if (!item.isReadyToClaim) {
            _snackbarMessage.value = if (item.isClaimed) "Награда уже получена" else "Задание ещё не выполнено"
            return
        }
        viewModelScope.launch {
            store.awardPointsAndSticker(
                pointsDelta = item.def.rewardPoints.toLong(),
                stickerIdToUnlock = item.def.unlockStickerId
            ).onSuccess {
                _questsState.value = EconomyPrefsStore.markQuestClaimed(appContext, sessionKey, questId)
                _snackbarMessage.value = "+${item.def.rewardPoints} б. за задание «${item.def.title}»!"
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Не удалось начислить награду"
            }
        }
    }

    fun recordBoardGameWin(gameKey: String) {
        incrementQuest("daily_board_win", 1)
        val name = if (gameKey == "chess") "Шахматы" else "Шашки"
        _snackbarMessage.value = "Победа в игре «$name»! Загляни в Задания за редкими баллами 🏆"
    }

    fun recordSnakeScore(score: Int) {
        if (score >= 50) {
            incrementQuest("daily_snake_50", 1)
            _snackbarMessage.value = "Счёт $score в Змейке! Задание «Змейка 50+» выполнено 🐍"
        }
    }

    fun recordCheatSheetStudied() {
        incrementQuest("daily_study_cheat", 1)
    }

    fun startFocusTimer(minutes: Int = 15) {
        focusTimerJob?.cancel()
        val totalSec = (minutes.coerceIn(1, 60)) * 60
        _focusTimerTotalSeconds.value = totalSec
        _focusTimerSecondsRemaining.value = totalSec
        _focusTimerRunning.value = true
        focusTimerJob = viewModelScope.launch {
            while (_focusTimerSecondsRemaining.value > 0 && _focusTimerRunning.value) {
                delay(1000L)
                _focusTimerSecondsRemaining.value = (_focusTimerSecondsRemaining.value - 1).coerceAtLeast(0)
            }
            if (_focusTimerSecondsRemaining.value == 0 && _focusTimerRunning.value) {
                _focusTimerRunning.value = false
                incrementQuest("daily_focus_timer", 1)
                _snackbarMessage.value = "Фокус-сессия завершена! Забери +25 б. в Заданиях ⏱️"
                StudyNotificationHelper.showReminderNotification(
                    appContext,
                    "Фокус-таймер завершён ✅",
                    "Отличная концентрация! Задание дня готово к получению баллов."
                )
            }
        }
    }

    fun stopFocusTimer() {
        focusTimerJob?.cancel()
        _focusTimerRunning.value = false
        _focusTimerSecondsRemaining.value = 0
    }

    // --- Tamagotchi & Customization Shop ---

    fun selectPetSpecies(species: PetSpecies, customName: String) {
        val cleanName = customName.trim().ifBlank { species.titleRu }.take(24)
        val updated = _tamagotchiState.value.copy(
            speciesId = species.id,
            petName = cleanName
        )
        EconomyPrefsStore.saveTamagotchi(appContext, sessionKey, updated)
        _tamagotchiState.value = EconomyPrefsStore.loadTamagotchi(appContext, sessionKey)
        _snackbarMessage.value = "Питомец обновлён: ${species.emojiHappy} $cleanName"
    }

    fun buyAndUsePetItem(item: PetShopItem) {
        viewModelScope.launch {
            store.spendPoints(item.costPoints.toLong())
                .onSuccess { remainingPoints ->
                    val current = EconomyPrefsStore.loadTamagotchi(appContext, sessionKey)
                    val next = current.copy(
                        hunger = (current.hunger + item.hungerDelta).coerceIn(0, 100),
                        happiness = (current.happiness + item.happinessDelta).coerceIn(0, 100),
                        energy = (current.energy + item.energyDelta).coerceIn(0, 100),
                        xp = current.xp + item.xpGain
                    )
                    EconomyPrefsStore.saveTamagotchi(appContext, sessionKey, next)
                    _tamagotchiState.value = EconomyPrefsStore.loadTamagotchi(appContext, sessionKey)
                    _snackbarMessage.value = "${item.emoji} ${item.title} (-${item.costPoints} б., осталось $remainingPoints б.)"
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Недостаточно баллов"
                }
        }
    }

    fun restPet() {
        val current = EconomyPrefsStore.loadTamagotchi(appContext, sessionKey)
        val next = current.copy(
            energy = (current.energy + 25).coerceIn(0, 100),
            hunger = (current.hunger - 5).coerceIn(0, 100),
            xp = current.xp + 5
        )
        EconomyPrefsStore.saveTamagotchi(appContext, sessionKey, next)
        _tamagotchiState.value = EconomyPrefsStore.loadTamagotchi(appContext, sessionKey)
        _snackbarMessage.value = "${next.petName} отдохнул и восстановил силы 💤"
    }

    fun adminResetTamagotchi() {
        val reset = TamagotchiState(
            speciesId = PetSpecies.OWL.id,
            petName = "Букля",
            hunger = 75,
            happiness = 75,
            energy = 75,
            xp = 0,
            level = 1
        )
        EconomyPrefsStore.saveTamagotchi(appContext, sessionKey, reset)
        _tamagotchiState.value = reset
        _snackbarMessage.value = "Локальный питомец сброшен"
    }

    fun checkTamagotchiAttentionNotification(force: Boolean = false): Boolean {
        val pet = EconomyPrefsStore.loadTamagotchi(appContext, sessionKey)
        _tamagotchiState.value = pet
        val needsCare = pet.isHungry || pet.isSad || pet.isTired
        if (!force && !needsCare) return false
        val msg = when {
            pet.isHungry -> "очень проголодался!"
            pet.isTired -> "сильно устал и хочет отдохнуть!"
            pet.isSad -> "скучает без внимания!"
            else -> "машет лапкой и ждёт тебя на переменке!"
        }
        return StudyNotificationHelper.showTamagotchiNotification(
            context = appContext,
            petName = pet.petName,
            petEmoji = pet.currentEmoji,
            statusMsg = msg,
            force = force
        )
    }

    fun buyOrEquipTitle(def: TitleDef) {
        val profile = (userProfileState.value as? UiState.Success)?.data
        if (profile == null) {
            _snackbarMessage.value = "Сначала заполните профиль ученика"
            return
        }
        val owned = profile.unlockedTitles.contains(def.title) || def.pricePoints == 0
        viewModelScope.launch {
            val cost = if (owned) 0L else def.pricePoints.toLong()
            val updatedList = (profile.unlockedTitles + def.title).distinct()
            store.updateCustomization(
                costPoints = cost,
                equippedTitle = def.title,
                unlockedTitles = updatedList
            ).onSuccess {
                _snackbarMessage.value = if (owned) "Титул «${def.title}» надет" else "Куплен титул «${def.title}» (-$cost б.)!"
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Недостаточно баллов"
            }
        }
    }

    fun buyOrEquipTheme(def: ThemeDef) {
        val profile = (userProfileState.value as? UiState.Success)?.data
        if (profile == null) {
            _snackbarMessage.value = "Сначала заполните профиль ученика"
            return
        }
        val owned = profile.unlockedThemes.contains(def.id) || def.pricePoints == 0
        viewModelScope.launch {
            val cost = if (owned) 0L else def.pricePoints.toLong()
            val updatedList = (profile.unlockedThemes + def.id).distinct()
            store.updateCustomization(
                costPoints = cost,
                activeThemeId = def.id,
                unlockedThemes = updatedList
            ).onSuccess {
                _snackbarMessage.value = if (owned) "Тема «${def.name}» включена" else "Куплена тема «${def.name}» (-$cost б.)!"
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Недостаточно баллов"
            }
        }
    }

    fun buyOrEquipFrame(def: AvatarFrameDef) {
        val profile = (userProfileState.value as? UiState.Success)?.data
        if (profile == null) {
            _snackbarMessage.value = "Сначала заполните профиль ученика"
            return
        }
        val owned = profile.unlockedFrames.contains(def.id) || def.pricePoints == 0
        viewModelScope.launch {
            val cost = if (owned) 0L else def.pricePoints.toLong()
            val updatedList = (profile.unlockedFrames + def.id).distinct()
            store.updateCustomization(
                costPoints = cost,
                avatarFrameId = def.id,
                unlockedFrames = updatedList
            ).onSuccess {
                _snackbarMessage.value = if (owned) "Рамка «${def.title}» выбрана" else "Куплена рамка «${def.title}» (-$cost б.)!"
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Недостаточно баллов"
            }
        }
    }

    // --- Notifications ---

    fun updateNotificationSettings(settings: NotificationSettings) {
        _notificationSettings.value = settings
        StudyNotificationHelper.saveSettings(appContext, settings)
    }

    fun triggerLessonFocusReminderIfActive(force: Boolean = false): Boolean {
        val status = liveStatus.value
        val subject = status.currentLesson?.subject
        return if (subject != null) {
            StudyNotificationHelper.showLessonFocusNotification(
                context = appContext,
                subject = subject,
                minutesRemaining = status.minutesRemaining,
                force = force
            )
        } else if (force) {
            StudyNotificationHelper.showLessonFocusNotification(
                context = appContext,
                subject = status.nextLesson?.subject ?: "Домашняя работа",
                minutesRemaining = null,
                force = true
            )
        } else {
            false
        }
    }

    // --- Multi-photo Diary & Schedule ---

    fun parseDiaryFromPhotos(
        photoPaths: List<String>,
        rawText: String,
        targetDayHint: Int,
        classFilterOverride: String = ""
    ) {
        viewModelScope.launch {
            _diaryImportState.value = DiaryImportState.Loading
            val loadedBitmaps = mutableListOf<Bitmap>()
            try {
                photoPaths.take(5).forEach { path ->
                    if (path.isNotBlank()) {
                        PhotoStorageHelper.loadBitmapFromPath(path)?.let { loadedBitmaps.add(it) }
                    }
                }
                if (loadedBitmaps.isEmpty() && rawText.isBlank()) {
                    _diaryImportState.value = DiaryImportState.Error(
                        "Добавьте одно или несколько фото расписания / дневника или вставьте текст."
                    )
                    return@launch
                }
                val profile = (userProfileState.value as? UiState.Success)?.data
                val effectiveClass = classFilterOverride.trim().ifBlank {
                    profile?.className?.trim().orEmpty()
                }
                val result = aiService.parseDiarySchedule(
                    bitmaps = loadedBitmaps,
                    rawText = rawText,
                    targetDayHint = targetDayHint,
                    studentClassHint = effectiveClass
                )
                if (result.lessons.isEmpty()) {
                    _diaryImportState.value = DiaryImportState.Error(
                        "Уроки не распознаны. Проверьте чёткость фото или фильтр класса «${effectiveClass.ifBlank { "любой" }}»."
                    )
                } else {
                    _diaryImportState.value = DiaryImportState.Preview(
                        detectedDayOfWeek = result.detectedDayOfWeek,
                        drafts = result.lessons,
                        photoPaths = photoPaths
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Diary parse timed out", e)
                _diaryImportState.value = DiaryImportState.Error("ИИ не успел разобрать фото. Попробуйте ещё раз.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Diary parse failed", e)
                _diaryImportState.value = DiaryImportState.Error(
                    e.localizedMessage ?: "Не удалось распознать расписание."
                )
            } finally {
                loadedBitmaps.forEach { it.recycle() }
            }
        }
    }

    fun parseDiaryFromQuickText(
        rawText: String,
        targetDayHint: Int
    ) {
        val drafts = ScheduleTimeUtils.parseQuickTextSchedule(rawText)
        if (drafts.isEmpty()) {
            _diaryImportState.value = DiaryImportState.Error(
                "Добавьте хотя бы одну строку с предметом, например: «1. Алгебра 08:30»."
            )
        } else {
            _diaryImportState.value = DiaryImportState.Preview(
                detectedDayOfWeek = targetDayHint,
                drafts = drafts,
                photoPaths = emptyList()
            )
        }
    }

    fun applyDiaryImport(
        dayOfWeek: Int,
        drafts: List<DiaryLessonDraft>,
        replaceExisting: Boolean,
        importHomeworks: Boolean,
        source: HomeworkSource,
        onApplied: () -> Unit
    ) {
        viewModelScope.launch {
            val res = store.replaceDaySchedule(
                dayOfWeek = dayOfWeek,
                drafts = drafts,
                replaceExisting = replaceExisting,
                importHomeworks = importHomeworks,
                source = source
            )
            res.onSuccess { count ->
                val targetDay = drafts.firstOrNull { it.dayOfWeek in 1..7 }?.dayOfWeek ?: dayOfWeek
                _selectedDay.value = targetDay.coerceIn(1, 7)
                _diaryImportState.value = DiaryImportState.Idle
                incrementQuest("once_import_schedule", 1)
                _snackbarMessage.value = "Расписание обновлено: $count ур."
                recalculateCommute()
                onApplied()
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Не удалось сохранить расписание"
            }
        }
    }

    // --- School Website Finder & Schedule/Teacher Parser ---

    fun searchSchoolWebsites(query: String) {
        viewModelScope.launch {
            _schoolWebsiteState.value = SchoolWebsiteState.Searching
            try {
                val results = SchoolWebsiteParser.searchSchoolWebsites(query)
                if (results.isEmpty()) {
                    _schoolWebsiteState.value = SchoolWebsiteState.Error(
                        "Сайт школы не найден в открытом каталоге — вставьте ссылку вручную или скопируйте текст расписания со страницы."
                    )
                } else {
                    _schoolWebsiteState.value = SchoolWebsiteState.Candidates(results)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _schoolWebsiteState.value = SchoolWebsiteState.Error(
                    e.localizedMessage ?: "Ошибка поиска сайта школы"
                )
            }
        }
    }

    fun loadAndParseSchoolWebsite(rawUrl: String, classFilterOverride: String = "") {
        viewModelScope.launch {
            _schoolWebsiteState.value = SchoolWebsiteState.Loading
            try {
                val pages = SchoolWebsiteParser.fetchSchoolPages(rawUrl)
                val profile = (userProfileState.value as? UiState.Success)?.data
                val effectiveClass = classFilterOverride.trim().ifBlank { profile?.className.orEmpty() }
                val parsed = aiService.parseSchoolWebsiteSchedule(
                    websiteUrl = pages.normalizedBaseUrl,
                    classNameHint = effectiveClass,
                    pageText = pages.combinedVisibleText,
                    discoveredUrls = pages.discoveredScheduleUrls
                )
                if (profile != null && profile.displayName.isNotBlank()) {
                    store.saveUserProfile(
                        displayName = profile.displayName,
                        className = profile.className,
                        institution = profile.institution.ifBlank { parsed.schoolTitle },
                        schoolWebsiteUrl = pages.normalizedBaseUrl
                    )
                }
                _schoolWebsiteState.value = SchoolWebsiteState.Success(parsed)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "School website load failed", e)
                _schoolWebsiteState.value = SchoolWebsiteState.Error(
                    (e.localizedMessage ?: "Не удалось загрузить сайт школы") +
                        " Если сайт защищён JS, вставьте скопированный текст ниже."
                )
            }
        }
    }

    fun parseManualSchoolWebsiteText(pastedText: String, sourceUrl: String, classFilterOverride: String = "") {
        val cleanText = pastedText.trim()
        if (cleanText.isEmpty()) return
        viewModelScope.launch {
            _schoolWebsiteState.value = SchoolWebsiteState.Loading
            try {
                val profile = (userProfileState.value as? UiState.Success)?.data
                val effectiveClass = classFilterOverride.trim().ifBlank { profile?.className.orEmpty() }
                val parsed = aiService.parseSchoolWebsiteSchedule(
                    websiteUrl = sourceUrl.ifBlank { "manual-paste" },
                    classNameHint = effectiveClass,
                    pageText = cleanText,
                    discoveredUrls = emptyList()
                )
                _schoolWebsiteState.value = SchoolWebsiteState.Success(parsed)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _schoolWebsiteState.value = SchoolWebsiteState.Error(
                    e.localizedMessage ?: "Не удалось разобрать вставленный текст сайта"
                )
            }
        }
    }

    fun applySchoolWebsiteLessons(
        drafts: List<DiaryLessonDraft>,
        fallbackDay: Int,
        onApplied: () -> Unit
    ) {
        applyDiaryImport(
            dayOfWeek = fallbackDay,
            drafts = drafts,
            replaceExisting = true,
            importHomeworks = false,
            source = HomeworkSource.MANUAL,
            onApplied = onApplied
        )
    }

    // --- Textbooks & AI ---

    fun addTextbook(
        subject: String,
        title: String,
        author: String,
        grade: String,
        fileUriOrUrl: String,
        localPhotoPath: String,
        notes: String,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            store.addTextbook(
                subject = subject,
                title = title,
                author = author,
                grade = grade,
                fileUriOrUrl = fileUriOrUrl,
                localPhotoPath = localPhotoPath,
                notes = notes
            ).onSuccess {
                incrementQuest("daily_study_cheat", 1)
                _snackbarMessage.value = "Учебник добавлен в библиотеку"
                onSaved()
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Не удалось добавить учебник"
            }
        }
    }

    fun deleteTextbook(book: TextbookItem) {
        viewModelScope.launch {
            store.deleteTextbook(book.id, book.localPhotoPath)
                .onSuccess { _snackbarMessage.value = "Учебник удалён" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Не удалось удалить учебник" }
        }
    }

    fun askAiAboutTextbook(book: TextbookItem, question: String) {
        viewModelScope.launch {
            _textbookAiState.value = TextbookAiState.Loading
            var bitmap: Bitmap? = null
            try {
                if (book.localPhotoPath.isNotBlank()) {
                    bitmap = PhotoStorageHelper.loadBitmapFromPath(book.localPhotoPath)
                }
                val answer = aiService.explainTextbookTopic(
                    title = book.title,
                    subject = book.subject,
                    notes = book.notes,
                    bitmap = bitmap,
                    question = question
                )
                _textbookAiState.value = TextbookAiState.Answer(book.title, answer)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _textbookAiState.value = TextbookAiState.Error(
                    e.localizedMessage ?: "Не удалось получить объяснение по учебнику"
                )
            } finally {
                bitmap?.recycle()
            }
        }
    }

    // --- Support Chat & Completely Silent Hidden Admin Window Unlock ---

    fun sendSupportMessage(rawText: String, senderFallback: String) {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return

        // Silent sequence: 5x "админ" does NOTHING visibly and is NEVER sent/forwarded to support tickets
        if (trimmed.lowercase(Locale.ROOT) == "админ") {
            adminKeywordCount = (adminKeywordCount + 1).coerceAtMost(10)
            return
        }

        // Silent unlock on password after 5x "админ", opening separate Admin Window immediately
        if (adminKeywordCount >= 5 && sha256Hex(trimmed) == ADMIN_UNLOCK_HASH) {
            adminKeywordCount = 0
            viewModelScope.launch {
                _hasServerAdminAccess.value = store.hasServerAdminAccess()
                _isAdminUnlocked.value = true
                _openAdminWindowRequested.value = true
            }
            return
        }

        adminKeywordCount = 0
        viewModelScope.launch {
            val profile = (userProfileState.value as? UiState.Success)?.data
            val name = profile?.displayName?.ifBlank { senderFallback } ?: senderFallback
            store.sendSupportTicket(name, trimmed)
                .onSuccess { _snackbarMessage.value = "Сообщение отправлено в поддержку" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Ошибка отправки" }
        }
    }

    fun lockAdminMode() {
        _isAdminUnlocked.value = false
        _openAdminWindowRequested.value = false
    }

    fun adminUpdateUserProfile(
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
    ) {
        viewModelScope.launch {
            store.adminUpdateUserProfile(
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
                .onSuccess { _snackbarMessage.value = "Профиль обновлён администратором" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Недостаточно прав на сервере для изменения чужого профиля" }
        }
    }

    fun adminReplyTicket(ticketId: String, replyText: String, status: String) {
        viewModelScope.launch {
            store.adminReplySupportTicket(ticketId, replyText, status)
                .onSuccess { _snackbarMessage.value = "Ответ поддержки отправлен" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Недостаточно прав на сервере для ответа" }
        }
    }

    private fun sha256Hex(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    // --- Lessons CRUD ---

    fun clearDaySchedule(dayOfWeek: Int) {
        viewModelScope.launch {
            store.clearDaySchedule(dayOfWeek)
                .onSuccess {
                    _snackbarMessage.value = "Расписание на ${ScheduleTimeUtils.dayNameFull(dayOfWeek).lowercase()} очищено"
                    recalculateCommute()
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Не удалось очистить расписание" }
        }
    }

    fun saveLesson(
        lessonId: String?,
        dayOfWeek: Int,
        orderIndex: Int,
        subject: String,
        startTime: String,
        endTime: String,
        room: String,
        teacher: String,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            store.saveLesson(
                lessonId = lessonId,
                dayOfWeek = dayOfWeek,
                orderIndex = orderIndex,
                subject = subject,
                startTime = startTime,
                endTime = endTime,
                room = room,
                teacher = teacher
            ).onSuccess {
                _snackbarMessage.value = if (lessonId == null) "Урок добавлен" else "Урок обновлён"
                recalculateCommute()
                onSaved()
            }.onFailure { _snackbarMessage.value = it.localizedMessage ?: "Ошибка сохранения урока" }
        }
    }

    fun deleteLesson(lessonId: String) {
        viewModelScope.launch {
            store.deleteLesson(lessonId)
                .onSuccess {
                    _snackbarMessage.value = "Урок удалён"
                    recalculateCommute()
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Не удалось удалить урок" }
        }
    }

    fun addStarterScheduleForDay(dayOfWeek: Int) {
        viewModelScope.launch {
            store.addStarterSchedule(dayOfWeek)
                .onSuccess {
                    _snackbarMessage.value = "Пример расписания добавлен"
                    recalculateCommute()
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Не удалось добавить уроки" }
        }
    }

    // --- Commute ---

    fun useCurrentGpsLocation() {
        viewModelScope.launch {
            _isCalculatingCommute.value = true
            _commuteError.value = null
            try {
                val loc = CommuteHelper.fetchCurrentLocation(appContext)
                if (loc == null) {
                    _commuteError.value = "Не удалось получить координаты GPS. Включите геолокацию или введите адрес дома вручную."
                    _isCalculatingCommute.value = false
                    return@launch
                }
                val addressLabel = CommuteHelper.reverseGeocode(appContext, loc.latitude, loc.longitude)
                val updated = _commuteSettings.value.copy(
                    homeLabel = addressLabel,
                    homeLat = loc.latitude,
                    homeLng = loc.longitude
                )
                updateCommuteSettings(updated)
                _snackbarMessage.value = "Точка отправления: $addressLabel"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _commuteError.value = e.localizedMessage ?: "Ошибка определения местоположения"
            } finally {
                _isCalculatingCommute.value = false
            }
        }
    }

    fun updateRouteAndCalculate(
        homeQuery: String,
        schoolName: String,
        schoolAddressQuery: String
    ) {
        viewModelScope.launch {
            _isCalculatingCommute.value = true
            _commuteError.value = null
            try {
                var current = _commuteSettings.value
                val cleanHome = homeQuery.trim()
                val cleanSchoolName = schoolName.trim()
                val cleanSchoolAddr = schoolAddressQuery.trim()

                if (cleanHome.isNotBlank() && (cleanHome != current.homeLabel || current.homeLat == null)) {
                    val geoHome = CommuteHelper.geocodeAddress(appContext, cleanHome)
                    if (geoHome == null) {
                        _commuteError.value = "Не удалось найти адрес дома «$cleanHome». Нажмите «Моё местоположение» или уточните город."
                        _isCalculatingCommute.value = false
                        return@launch
                    }
                    current = current.copy(homeLabel = geoHome.displayName, homeLat = geoHome.lat, homeLng = geoHome.lng)
                }

                val schoolLookup = cleanSchoolAddr.ifBlank { cleanSchoolName }
                if (schoolLookup.isBlank()) {
                    _commuteError.value = "Укажите название или адрес школы."
                    _isCalculatingCommute.value = false
                    return@launch
                }

                if (schoolLookup != current.schoolAddress || cleanSchoolName != current.schoolName || current.schoolLat == null) {
                    val geoSchool = CommuteHelper.geocodeAddress(appContext, schoolLookup)
                    if (geoSchool == null) {
                        _commuteError.value = "Не удалось найти школу на карте. Укажите город и улицу."
                        _isCalculatingCommute.value = false
                        return@launch
                    }
                    current = current.copy(
                        schoolName = cleanSchoolName.ifBlank { schoolLookup },
                        schoolAddress = cleanSchoolAddr.ifBlank { geoSchool.displayName },
                        schoolLat = geoSchool.lat,
                        schoolLng = geoSchool.lng
                    )
                }

                if (current.homeLat == null || current.homeLng == null) {
                    _commuteError.value = "Укажите откуда едете или нажмите «Моё местоположение»."
                    _isCalculatingCommute.value = false
                    return@launch
                }

                updateCommuteSettings(current, recalculate = true)
                incrementQuest("once_setup_commute", 1)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _commuteError.value = e.localizedMessage ?: "Ошибка расчёта маршрута"
            } finally {
                _isCalculatingCommute.value = false
            }
        }
    }

    fun setTransportMode(mode: TransportMode) {
        updateCommuteSettings(_commuteSettings.value.copy(transportMode = mode))
    }

    fun setPrepMinutes(minutes: Int) {
        updateCommuteSettings(_commuteSettings.value.copy(prepMinutes = minutes.coerceIn(10, 120)))
    }

    fun setLessonTimeOverride(rawTime: String) {
        val clean = rawTime.trim()
        val normalized = if (clean.isEmpty()) "" else ScheduleTimeUtils.normalizeTime(clean) ?: clean
        updateCommuteSettings(_commuteSettings.value.copy(overrideLessonTime = normalized))
    }

    fun recalculateCommute() {
        val settings = _commuteSettings.value
        if (settings.homeLat == null || settings.homeLng == null || settings.schoolLat == null || settings.schoolLng == null) {
            return
        }
        viewModelScope.launch {
            _isCalculatingCommute.value = true
            try {
                val lessons = (lessonsState.value as? UiState.Success)?.data ?: emptyList()
                val (autoTime, autoHint) = resolveAutoFirstLesson(lessons)
                val normalizedOverride = ScheduleTimeUtils.normalizeTime(settings.overrideLessonTime)
                val targetTime = normalizedOverride ?: autoTime
                val targetHint = if (normalizedOverride != null) "Указано вручную" else autoHint

                val plan = CommuteHelper.calculateCommutePlan(
                    settings = settings,
                    lessonStartTime = targetTime,
                    lessonDayHint = targetHint
                )
                _commutePlan.value = plan
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Commute calculation failed", e)
            } finally {
                _isCalculatingCommute.value = false
            }
        }
    }

    private fun updateCommuteSettings(updated: CommuteSettings, recalculate: Boolean = true) {
        _commuteSettings.value = updated
        CommutePrefsStore.save(appContext, sessionKey, updated)
        if (recalculate && updated.homeLat != null && updated.schoolLat != null) {
            recalculateCommute()
        }
    }

    private fun resolveAutoFirstLesson(lessons: List<Lesson>): Pair<String, String> {
        if (lessons.isEmpty()) return "08:30" to "По умолчанию"
        val nowCal = Calendar.getInstance()
        val today = ScheduleTimeUtils.todayIsoDay(nowCal)
        val nowMinutes = nowCal.get(Calendar.HOUR_OF_DAY) * 60 + nowCal.get(Calendar.MINUTE)

        val todayFirst = lessons
            .filter { it.dayOfWeek.toInt() == today }
            .sortedWith(compareBy<Lesson>({ ScheduleTimeUtils.parseMinutes(it.startTime) ?: Int.MAX_VALUE }, { it.orderIndex }))
            .firstOrNull()

        if (todayFirst != null) {
            val firstStart = ScheduleTimeUtils.parseMinutes(todayFirst.startTime) ?: 510
            if (nowMinutes <= firstStart + 15) {
                return todayFirst.startTime to "Сегодня (${ScheduleTimeUtils.dayNameShort(today)})"
            }
        }

        for (offset in 1..7) {
            val candidateDay = ((today - 1 + offset) % 7) + 1
            val firstOnDay = lessons
                .filter { it.dayOfWeek.toInt() == candidateDay }
                .sortedWith(compareBy<Lesson>({ ScheduleTimeUtils.parseMinutes(it.startTime) ?: Int.MAX_VALUE }, { it.orderIndex }))
                .firstOrNull()
            if (firstOnDay != null) {
                val hint = if (offset == 1) "Завтра (${ScheduleTimeUtils.dayNameShort(candidateDay)})" else ScheduleTimeUtils.dayNameFull(candidateDay)
                return firstOnDay.startTime to hint
            }
        }
        return "08:30" to "По умолчанию"
    }

    // --- Homework & AI Tutor ---

    suspend fun importPhotoToPrivateStorage(uri: Uri): String? {
        return PhotoStorageHelper.saveCompressedHomeworkPhoto(appContext, uri)
    }

    fun analyzeHomeworkPhoto(
        localPhotoPath: String,
        subjectHint: String,
        studentNote: String
    ) {
        viewModelScope.launch {
            _aiAnalysisState.value = AiTaskState.Loading
            try {
                val bitmap = PhotoStorageHelper.loadBitmapFromPath(localPhotoPath)
                if (bitmap == null && studentNote.isBlank()) {
                    _aiAnalysisState.value = AiTaskState.Error("Выберите фото или введите текст задания")
                    return@launch
                }
                val knownSubjects = (lessonsState.value as? UiState.Success)?.data
                    ?.map { it.subject } ?: emptyList()

                val result = aiService.analyzeHomework(
                    bitmap = bitmap,
                    subjectHint = subjectHint,
                    studentNote = studentNote,
                    knownSubjects = knownSubjects
                )
                bitmap?.recycle()
                _aiAnalysisState.value = AiTaskState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI analysis timed out", e)
                _aiAnalysisState.value = AiTaskState.Error("ИИ не успел ответить. Попробуйте ещё раз.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI analysis failed", e)
                _aiAnalysisState.value = AiTaskState.Error(
                    e.localizedMessage ?: "Ошибка при обращении к ИИ-помощнику"
                )
            }
        }
    }

    fun saveNewHomework(
        subject: String,
        title: String,
        details: String,
        aiHelp: String,
        localPhotoPath: String,
        source: HomeworkSource,
        targetDayOfWeek: Int,
        onSaved: (String) -> Unit
    ) {
        viewModelScope.launch {
            val res = store.addHomework(
                subject = subject,
                title = title,
                details = details,
                aiHelp = aiHelp,
                localPhotoPath = localPhotoPath,
                source = source,
                targetDayOfWeek = targetDayOfWeek
            )
            res.onSuccess { newId ->
                if (localPhotoPath.isNotBlank()) {
                    incrementQuest("daily_photo_hw", 1)
                }
                _snackbarMessage.value = "ДЗ сохранено и добавлено на виджет"
                _aiAnalysisState.value = AiTaskState.Idle
                onSaved(newId)
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Ошибка сохранения ДЗ"
            }
        }
    }

    fun updateExistingHomework(
        item: HomeworkItem,
        newAiHelp: String? = null,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            store.updateHomework(
                homeworkId = item.id,
                subject = item.subject,
                title = item.title,
                details = item.details,
                aiHelp = newAiHelp ?: item.aiHelp,
                localPhotoPath = item.localPhotoPath,
                sourceType = item.sourceType,
                targetDayOfWeek = item.targetDayOfWeek.toInt(),
                completed = item.completed
            ).onSuccess {
                _snackbarMessage.value = "Задание обновлено"
                onDone()
            }.onFailure { _snackbarMessage.value = it.localizedMessage ?: "Не удалось обновить задание" }
        }
    }

    fun toggleHomeworkCompleted(item: HomeworkItem) {
        viewModelScope.launch {
            val markingDone = !item.completed
            store.toggleHomeworkCompleted(item.id, markingDone)
                .onSuccess {
                    if (markingDone) {
                        incrementQuest("daily_complete_2_hw", 1)
                        _snackbarMessage.value = "ДЗ выполнено! Засчитано в Задания"
                    }
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Ошибка обновления статуса" }
        }
    }

    fun deleteHomework(item: HomeworkItem, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            store.deleteHomework(item.id, item.localPhotoPath)
                .onSuccess {
                    _snackbarMessage.value = "ДЗ удалено"
                    onDeleted()
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Не удалось удалить ДЗ" }
        }
    }

    fun askTutorAboutHomework(homework: HomeworkItem, question: String, includePhoto: Boolean) {
        val cleanQuestion = question.trim()
        if (cleanQuestion.isEmpty()) return

        viewModelScope.launch {
            val historyForItem = _chatMessages.value[homework.id].orEmpty()
            val updatedWithUser = historyForItem + AiChatMessage(isUser = true, text = cleanQuestion)
            _chatMessages.value = _chatMessages.value + (homework.id to updatedWithUser)
            _chatStreamState.value = ChatStreamState.Loading

            try {
                val bitmap = if (includePhoto && homework.localPhotoPath.isNotBlank()) {
                    PhotoStorageHelper.loadBitmapFromPath(homework.localPhotoPath)
                } else {
                    null
                }
                val contextText = buildString {
                    appendLine("Предмет: ${homework.subject}")
                    appendLine("Краткое ДЗ: ${homework.title}")
                    if (homework.details.isNotBlank()) appendLine("Условие: ${homework.details}")
                    if (homework.aiHelp.isNotBlank()) appendLine("Предыдущий разбор: ${homework.aiHelp}")
                }

                val reply = aiService.streamTutorChat(
                    history = historyForItem,
                    userQuestion = cleanQuestion,
                    homeworkContext = contextText,
                    photo = bitmap,
                    onChunk = { partial ->
                        _chatStreamState.value = ChatStreamState.Streaming(partial)
                    }
                )
                bitmap?.recycle()

                if (reply.isNotBlank()) {
                    _chatMessages.value = _chatMessages.value + (
                        homework.id to (updatedWithUser + AiChatMessage(isUser = false, text = reply))
                        )
                    _chatStreamState.value = ChatStreamState.Idle
                } else {
                    _chatStreamState.value = ChatStreamState.Error("ИИ вернул пустой ответ.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Tutor chat timed out", e)
                _chatStreamState.value = ChatStreamState.Error("Время ожидания истекло. Попробуйте ещё раз.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Tutor chat failed", e)
                _chatStreamState.value = ChatStreamState.Error(e.localizedMessage ?: "Не удалось получить ответ ИИ")
            }
        }
    }

    fun regenerateAiHelpForHomework(homework: HomeworkItem) {
        viewModelScope.launch {
            _chatStreamState.value = ChatStreamState.Loading
            try {
                val bitmap = PhotoStorageHelper.loadBitmapFromPath(homework.localPhotoPath)
                val result = aiService.analyzeHomework(
                    bitmap = bitmap,
                    subjectHint = homework.subject,
                    studentNote = homework.details.ifBlank { homework.title },
                    knownSubjects = listOf(homework.subject)
                )
                bitmap?.recycle()
                updateExistingHomework(
                    item = homework.copy(details = homework.details.ifBlank { result.recognizedTask }),
                    newAiHelp = result.stepByStepHelp
                )
                _chatStreamState.value = ChatStreamState.Idle
            } catch (e: TimeoutCancellationException) {
                _chatStreamState.value = ChatStreamState.Error("ИИ не успел ответить. Попробуйте снова.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Regenerate AI help failed", e)
                _chatStreamState.value = ChatStreamState.Error(e.localizedMessage ?: "Ошибка генерации подсказки")
            }
        }
    }
}

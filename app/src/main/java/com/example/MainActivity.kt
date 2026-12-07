package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.HomeworkAiService
import com.example.auth.AuthScreen
import com.example.auth.signOutUser
import com.example.data.FirestoreStudyStore
import com.example.data.GuestSessionPrefs
import com.example.data.HomeworkSource
import com.example.data.LocalGuestStudyStore
import com.example.data.PhotoStorageHelper
import com.example.data.StudyRepository
import com.example.data.UiState
import com.example.firebase.configureAppCheck
import com.example.ui.AddHomeworkSheet
import com.example.ui.AdminPanelScreen
import com.example.ui.CommuteScreen
import com.example.ui.DiaryImportSheet
import com.example.ui.GamesScreen
import com.example.ui.HomeworkAiScreen
import com.example.ui.HomeworkDetailScreen
import com.example.ui.HubScreen
import com.example.ui.HubSubDestination
import com.example.ui.LibraryScreen
import com.example.ui.PetAndShopScreen
import com.example.ui.ProfileRegistrationSheet
import com.example.ui.ScheduleScreen
import com.example.ui.SchoolWebsiteSheet
import com.example.ui.StickersAndLeaderboardScreen
import com.example.ui.StudyViewModel
import com.example.ui.SupportAndAdminScreen
import com.example.ui.TodayScreen
import com.example.ui.theme.DoskaDzTheme
import com.example.widget.StudyWidgetProvider
import com.example.widget.WidgetSnapshotStore
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private enum class MainTab(val label: String) {
    TODAY("Сегодня"),
    SCHEDULE("Расписание"),
    HOMEWORK("ДЗ и ИИ"),
    COMMUTE("Дорога"),
    HUB("Хаб")
}

private enum class CaptureTarget {
    HOMEWORK,
    DIARY
}

class MainActivity : ComponentActivity() {

    private var openCaptureTrigger by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        if (intent?.getBooleanExtra(StudyWidgetProvider.EXTRA_OPEN_CAPTURE, false) == true) {
            openCaptureTrigger = true
        }

        setContent {
            DoskaDzTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppRoot(
                        openCaptureRequested = openCaptureTrigger,
                        onConsumeCaptureRequest = { openCaptureTrigger = false }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(StudyWidgetProvider.EXTRA_OPEN_CAPTURE, false)) {
            openCaptureTrigger = true
        }
    }
}

@Composable
private fun AppRoot(
    openCaptureRequested: Boolean,
    onConsumeCaptureRequest: () -> Unit
) {
    val context = LocalContext.current
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isGuestMode by remember { mutableStateOf(GuestSessionPrefs.isGuestActive(context)) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            val updated = auth.currentUser
            currentUser = updated
            if (updated != null && isGuestMode) {
                GuestSessionPrefs.setGuestActive(context, false)
                isGuestMode = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    when {
        user != null -> {
            key(user.uid) {
                StudyAppContent(
                    sessionKey = user.uid,
                    isGuest = false,
                    userDisplayName = user.displayName ?: user.email ?: "Ученик",
                    openCaptureRequested = openCaptureRequested,
                    onConsumeCaptureRequest = onConsumeCaptureRequest,
                    onExitSession = {}
                )
            }
        }
        isGuestMode -> {
            key("guest") {
                StudyAppContent(
                    sessionKey = "guest",
                    isGuest = true,
                    userDisplayName = "Гость (локально)",
                    openCaptureRequested = openCaptureRequested,
                    onConsumeCaptureRequest = onConsumeCaptureRequest,
                    onExitSession = {
                        GuestSessionPrefs.setGuestActive(context, false)
                        isGuestMode = false
                    }
                )
            }
        }
        else -> {
            AuthScreen(
                onAuthSuccess = {
                    GuestSessionPrefs.setGuestActive(context, false)
                    isGuestMode = false
                    currentUser = Firebase.auth.currentUser
                },
                onContinueAsGuest = {
                    GuestSessionPrefs.setGuestActive(context, true)
                    isGuestMode = true
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StudyAppContent(
    sessionKey: String,
    isGuest: Boolean,
    userDisplayName: String,
    openCaptureRequested: Boolean,
    onConsumeCaptureRequest: () -> Unit,
    onExitSession: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val viewModel: StudyViewModel = viewModel(
        key = sessionKey,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val store = if (isGuest) {
                    LocalGuestStudyStore(app.applicationContext)
                } else {
                    val databaseId = app.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(databaseId)
                    FirestoreStudyStore(
                        repository = StudyRepository(db),
                        userId = sessionKey
                    )
                }
                StudyViewModel(
                    store = store,
                    aiService = HomeworkAiService(),
                    appContext = app.applicationContext,
                    sessionKey = sessionKey
                )
            }
        }
    )

    val lessonsState by viewModel.lessonsState.collectAsStateWithLifecycle()
    val homeworksState by viewModel.homeworksState.collectAsStateWithLifecycle()
    val userProfileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val leaderboardState by viewModel.leaderboardState.collectAsStateWithLifecycle()
    val textbooksState by viewModel.textbooksState.collectAsStateWithLifecycle()
    val supportTicketsState by viewModel.supportTicketsState.collectAsStateWithLifecycle()
    val liveStatus by viewModel.liveStatus.collectAsStateWithLifecycle()
    val selectedDay by viewModel.selectedDay.collectAsStateWithLifecycle()
    val aiAnalysisState by viewModel.aiAnalysisState.collectAsStateWithLifecycle()
    val diaryImportState by viewModel.diaryImportState.collectAsStateWithLifecycle()
    val schoolWebsiteState by viewModel.schoolWebsiteState.collectAsStateWithLifecycle()
    val textbookAiState by viewModel.textbookAiState.collectAsStateWithLifecycle()
    val notificationSettings by viewModel.notificationSettings.collectAsStateWithLifecycle()
    val isAdminUnlocked by viewModel.isAdminUnlocked.collectAsStateWithLifecycle()
    val hasServerAdminAccess by viewModel.hasServerAdminAccess.collectAsStateWithLifecycle()
    val openAdminWindowRequested by viewModel.openAdminWindowRequested.collectAsStateWithLifecycle()
    val adminProfiles by viewModel.adminProfilesState.collectAsStateWithLifecycle()
    val adminTickets by viewModel.adminTicketsState.collectAsStateWithLifecycle()

    val tamagotchiState by viewModel.tamagotchiState.collectAsStateWithLifecycle()
    val questsState by viewModel.questsState.collectAsStateWithLifecycle()
    val focusSecondsRemaining by viewModel.focusTimerSecondsRemaining.collectAsStateWithLifecycle()
    val focusTotalSeconds by viewModel.focusTimerTotalSeconds.collectAsStateWithLifecycle()
    val focusRunning by viewModel.focusTimerRunning.collectAsStateWithLifecycle()

    val commuteSettings by viewModel.commuteSettings.collectAsStateWithLifecycle()
    val commutePlan by viewModel.commutePlan.collectAsStateWithLifecycle()
    val autoFirstLessonHint by viewModel.autoFirstLessonHint.collectAsStateWithLifecycle()
    val isCalculatingCommute by viewModel.isCalculatingCommute.collectAsStateWithLifecycle()
    val commuteError by viewModel.commuteError.collectAsStateWithLifecycle()
    val chatMessagesMap by viewModel.chatMessages.collectAsStateWithLifecycle()
    val chatStreamState by viewModel.chatStreamState.collectAsStateWithLifecycle()
    val snackbarMsg by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val userProfile = (userProfileState as? UiState.Success)?.data

    var currentTab by remember { mutableStateOf(MainTab.TODAY) }
    var hubSubDestination by remember { mutableStateOf(HubSubDestination.NONE) }
    var selectedHomeworkId by remember { mutableStateOf<String?>(null) }
    var showAdminWindow by remember { mutableStateOf(false) }

    var showProfileSheet by remember { mutableStateOf(false) }
    var isFirstOnboarding by remember { mutableStateOf(false) }
    var hasTriggeredOnboarding by remember { mutableStateOf(false) }

    var showAddHomeworkSheet by remember { mutableStateOf(false) }
    var draftPhotoPath by remember { mutableStateOf("") }
    var draftSource by remember { mutableStateOf(HomeworkSource.MANUAL) }

    var showDiaryImportSheet by remember { mutableStateOf(false) }
    var diaryPhotoPaths by remember { mutableStateOf<List<String>>(emptyList()) }
    var diarySource by remember { mutableStateOf(HomeworkSource.GALLERY) }

    var showSchoolWebsiteSheet by remember { mutableStateOf(false) }

    var pendingCaptureTarget by remember { mutableStateOf(CaptureTarget.HOMEWORK) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var showCaptureChooser by remember { mutableStateOf(false) }

    // Trigger playful "Занимайся уроком, а не в телефоне сиди 😉" when user leaves app during active lesson
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                viewModel.triggerLessonFocusReminderIfActive(force = false)
            } else if (event == Lifecycle.Event.ON_START) {
                viewModel.checkTamagotchiAttentionNotification(force = false)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(openAdminWindowRequested) {
        if (openAdminWindowRequested) {
            showAdminWindow = true
            viewModel.consumeAdminWindowRequest()
        }
    }

    LaunchedEffect(isAdminUnlocked) {
        if (!isAdminUnlocked) {
            showAdminWindow = false
        }
    }

    LaunchedEffect(userProfileState) {
        val success = userProfileState as? UiState.Success ?: return@LaunchedEffect
        val existing = success.data
        if (!hasTriggeredOnboarding && (existing == null || existing.displayName.isBlank())) {
            hasTriggeredOnboarding = true
            isFirstOnboarding = true
            showProfileSheet = true
        }
    }

    LaunchedEffect(snackbarMsg) {
        val msg = snackbarMsg
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    LaunchedEffect(openCaptureRequested) {
        if (openCaptureRequested) {
            onConsumeCaptureRequest()
            showCaptureChooser = true
        }
    }

    val singlePhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                scope.launch {
                    val savedPath = viewModel.importPhotoToPrivateStorage(uri)
                    if (savedPath != null) {
                        draftPhotoPath = savedPath
                        draftSource = HomeworkSource.GALLERY
                        viewModel.resetAiAnalysis()
                        showAddHomeworkSheet = true
                    } else {
                        viewModel.showMessage("Не удалось обработать выбранное фото")
                    }
                }
            }
        }
    )

    val multiDiaryPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(5),
        onResult = { uris ->
            if (uris.isNotEmpty()) {
                scope.launch {
                    val savedList = uris.mapNotNull { viewModel.importPhotoToPrivateStorage(it) }
                    if (savedList.isNotEmpty()) {
                        diaryPhotoPaths = (diaryPhotoPaths + savedList).distinct().take(5)
                        diarySource = HomeworkSource.GALLERY
                        viewModel.resetDiaryImport()
                        showDiaryImportSheet = true
                    } else {
                        viewModel.showMessage("Не удалось обработать выбранные фото")
                    }
                }
            }
        }
    )

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
        onResult = { success ->
            val capturedUri = pendingCameraUri
            if (success && capturedUri != null) {
                scope.launch {
                    val savedPath = viewModel.importPhotoToPrivateStorage(capturedUri)
                    if (savedPath != null) {
                        if (pendingCaptureTarget == CaptureTarget.DIARY) {
                            diaryPhotoPaths = (diaryPhotoPaths + savedPath).distinct().take(5)
                            diarySource = HomeworkSource.CAMERA
                            viewModel.resetDiaryImport()
                            showDiaryImportSheet = true
                        } else {
                            draftPhotoPath = savedPath
                            draftSource = HomeworkSource.CAMERA
                            viewModel.resetAiAnalysis()
                            showAddHomeworkSheet = true
                        }
                    } else {
                        viewModel.showMessage("Не удалось сохранить снимок с камеры")
                    }
                }
            }
        }
    )

    fun launchCameraCaptureFor(target: CaptureTarget) {
        pendingCaptureTarget = target
        try {
            val (uri, _) = PhotoStorageHelper.createCameraCaptureUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } catch (_: Exception) {
            viewModel.showMessage("Камера недоступна: выберите фото из галереи")
        }
    }

    fun launchHomeworkGallery() {
        pendingCaptureTarget = CaptureTarget.HOMEWORK
        singlePhotoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    fun launchDiaryMultiGallery() {
        pendingCaptureTarget = CaptureTarget.DIARY
        multiDiaryPhotoLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    fun launchManualHomework() {
        draftPhotoPath = ""
        draftSource = HomeworkSource.MANUAL
        viewModel.resetAiAnalysis()
        showAddHomeworkSheet = true
    }

    fun launchDiaryImport() {
        diaryPhotoPaths = emptyList()
        diarySource = HomeworkSource.GALLERY
        viewModel.resetDiaryImport()
        showDiaryImportSheet = true
    }

    val allHomeworks = (homeworksState as? UiState.Success)?.data ?: emptyList()
    val detailHomework = selectedHomeworkId?.let { id ->
        allHomeworks.firstOrNull { it.id == id }
    }

    DoskaDzTheme(themeId = userProfile?.activeThemeId ?: "chalkboard") {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            when {
                showAdminWindow && isAdminUnlocked -> {
                    BackHandler { showAdminWindow = false }
                    AdminPanelScreen(
                        isGuest = isGuest,
                        hasServerAdminAccess = hasServerAdminAccess,
                        adminProfiles = adminProfiles,
                        adminTickets = adminTickets,
                        onAdminUpdateUser = viewModel::adminUpdateUserProfile,
                        onAdminResetTamagotchi = { viewModel.adminResetTamagotchi() },
                        onAdminReplyTicket = viewModel::adminReplyTicket,
                        onLockAdmin = {
                            viewModel.lockAdminMode()
                            showAdminWindow = false
                        },
                        onBack = { showAdminWindow = false }
                    )
                }

                detailHomework != null -> {
                    HomeworkDetailScreen(
                        homework = detailHomework,
                        chatMessages = chatMessagesMap[detailHomework.id].orEmpty(),
                        chatStreamState = chatStreamState,
                        onBack = { selectedHomeworkId = null },
                        onToggleCompleted = { viewModel.toggleHomeworkCompleted(detailHomework) },
                        onDelete = {
                            viewModel.deleteHomework(detailHomework) {
                                selectedHomeworkId = null
                            }
                        },
                        onRegenerateAiHelp = { viewModel.regenerateAiHelpForHomework(detailHomework) },
                        onSendQuestion = { q, includePhoto ->
                            viewModel.askTutorAboutHomework(detailHomework, q, includePhoto)
                        }
                    )
                }

                hubSubDestination == HubSubDestination.PET_SHOP ||
                    hubSubDestination == HubSubDestination.QUESTS ||
                    hubSubDestination == HubSubDestination.SHOP -> {
                    BackHandler { hubSubDestination = HubSubDestination.NONE }
                    val initialPetTab = when (hubSubDestination) {
                        HubSubDestination.QUESTS -> 1
                        HubSubDestination.SHOP -> 2
                        else -> 0
                    }
                    PetAndShopScreen(
                        initialTab = initialPetTab,
                        profile = userProfile,
                        tamagotchiState = tamagotchiState,
                        questsState = questsState,
                        onSelectPet = viewModel::selectPetSpecies,
                        onBuyPetItem = viewModel::buyAndUsePetItem,
                        onRestPet = viewModel::restPet,
                        onTestPetNotification = {
                            val sent = viewModel.checkTamagotchiAttentionNotification(force = true)
                            viewModel.showMessage(
                                if (sent) "Уведомление от питомца отправлено!"
                                else "Разрешите уведомления в настройках телефона"
                            )
                        },
                        onClaimQuest = viewModel::claimQuest,
                        onBuyOrEquipTitle = viewModel::buyOrEquipTitle,
                        onBuyOrEquipTheme = viewModel::buyOrEquipTheme,
                        onBuyOrEquipFrame = viewModel::buyOrEquipFrame,
                        onBack = { hubSubDestination = HubSubDestination.NONE }
                    )
                }

                hubSubDestination == HubSubDestination.LIBRARY -> {
                    BackHandler { hubSubDestination = HubSubDestination.NONE }
                    LibraryScreen(
                        textbooksState = textbooksState,
                        textbookAiState = textbookAiState,
                        onImportPhoto = viewModel::importPhotoToPrivateStorage,
                        onAddTextbook = viewModel::addTextbook,
                        onDeleteTextbook = viewModel::deleteTextbook,
                        onAskAiTextbook = viewModel::askAiAboutTextbook,
                        onResetTextbookAi = viewModel::resetTextbookAiState,
                        onCheatSheetOpened = viewModel::recordCheatSheetStudied,
                        onShowMessage = viewModel::showMessage,
                        onBack = { hubSubDestination = HubSubDestination.NONE }
                    )
                }

                hubSubDestination == HubSubDestination.GAMES -> {
                    BackHandler { hubSubDestination = HubSubDestination.NONE }
                    GamesScreen(
                        liveStatus = liveStatus,
                        onBack = { hubSubDestination = HubSubDestination.NONE },
                        onLessonActiveWarning = {
                            viewModel.triggerLessonFocusReminderIfActive(force = true)
                        },
                        onBoardWin = viewModel::recordBoardGameWin,
                        onSnakeHighScore = viewModel::recordSnakeScore
                    )
                }

                hubSubDestination == HubSubDestination.STICKERS || hubSubDestination == HubSubDestination.LEADERBOARD -> {
                    BackHandler { hubSubDestination = HubSubDestination.NONE }
                    StickersAndLeaderboardScreen(
                        initialTab = if (hubSubDestination == HubSubDestination.LEADERBOARD) 1 else 0,
                        profile = userProfile,
                        leaderboardState = leaderboardState,
                        currentUserId = sessionKey,
                        onSelectFavoriteSticker = viewModel::setFavoriteSticker,
                        onBack = { hubSubDestination = HubSubDestination.NONE }
                    )
                }

                hubSubDestination == HubSubDestination.SUPPORT -> {
                    BackHandler { hubSubDestination = HubSubDestination.NONE }
                    SupportAndAdminScreen(
                        userDisplayName = userProfile?.displayName?.ifBlank { userDisplayName } ?: userDisplayName,
                        ticketsState = supportTicketsState,
                        onSendMessage = { msg ->
                            viewModel.sendSupportMessage(
                                rawText = msg,
                                senderFallback = userProfile?.displayName?.ifBlank { userDisplayName } ?: userDisplayName
                            )
                        },
                        onShowMessage = viewModel::showMessage,
                        onBack = { hubSubDestination = HubSubDestination.NONE }
                    )
                }

        else -> {
            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        ),
                        title = {
                            Column {
                                Text(
                                    text = "Доска ДЗ",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                val subtitle = userProfile?.displayName?.ifBlank { userDisplayName } ?: userDisplayName
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        actions = {
                            if (isGuest) {
                                IconButton(
                                    onClick = onExitSession,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("switch_to_google_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Login,
                                        contentDescription = "Войти через Google"
                                    )
                                }
                            } else {
                                IconButton(
                                    onClick = {
                                        WidgetSnapshotStore.clearSnapshot(context)
                                        signOutUser(credentialManager, scope)
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("sign_out_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                                        contentDescription = "Выйти из аккаунта"
                                    )
                                }
                            }
                        }
                    )
                },
                bottomBar = {
                    NavigationBar {
                        NavigationBarItem(
                            selected = currentTab == MainTab.TODAY,
                            onClick = { currentTab = MainTab.TODAY },
                            icon = { Icon(Icons.Rounded.Today, contentDescription = null) },
                            label = { Text(MainTab.TODAY.label, maxLines = 1) },
                            modifier = Modifier.testTag("nav_today")
                        )
                        NavigationBarItem(
                            selected = currentTab == MainTab.SCHEDULE,
                            onClick = { currentTab = MainTab.SCHEDULE },
                            icon = { Icon(Icons.Rounded.CalendarMonth, contentDescription = null) },
                            label = { Text(MainTab.SCHEDULE.label, maxLines = 1) },
                            modifier = Modifier.testTag("nav_schedule")
                        )
                        NavigationBarItem(
                            selected = currentTab == MainTab.HOMEWORK,
                            onClick = { currentTab = MainTab.HOMEWORK },
                            icon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null) },
                            label = { Text(MainTab.HOMEWORK.label, maxLines = 1) },
                            modifier = Modifier.testTag("nav_homework")
                        )
                        NavigationBarItem(
                            selected = currentTab == MainTab.COMMUTE,
                            onClick = { currentTab = MainTab.COMMUTE },
                            icon = { Icon(Icons.Rounded.DirectionsBus, contentDescription = null) },
                            label = { Text(MainTab.COMMUTE.label, maxLines = 1) },
                            modifier = Modifier.testTag("nav_commute")
                        )
                        NavigationBarItem(
                            selected = currentTab == MainTab.HUB,
                            onClick = { currentTab = MainTab.HUB },
                            icon = { Icon(Icons.Rounded.GridView, contentDescription = null) },
                            label = { Text(MainTab.HUB.label, maxLines = 1) },
                            modifier = Modifier.testTag("nav_hub")
                        )
                    }
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (userProfile?.blocked == true) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Профиль ограничен администратором. Обратитесь в поддержку.",
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        when (currentTab) {
                            MainTab.TODAY -> TodayScreen(
                                liveStatus = liveStatus,
                                userProfile = userProfile,
                                tamagotchiState = tamagotchiState,
                                lessonsState = lessonsState,
                                homeworksState = homeworksState,
                                commutePlan = commutePlan,
                                onTakePhotoClick = { launchCameraCaptureFor(CaptureTarget.HOMEWORK) },
                                onPickGalleryClick = ::launchHomeworkGallery,
                                onManualHomeworkClick = ::launchManualHomework,
                                onOpenDiaryImport = ::launchDiaryImport,
                                onOpenCommuteTab = { currentTab = MainTab.COMMUTE },
                                onOpenScheduleTab = { currentTab = MainTab.SCHEDULE },
                                onOpenLibraryShortcut = {
                                    currentTab = MainTab.HUB
                                    hubSubDestination = HubSubDestination.LIBRARY
                                },
                                onOpenSchoolSiteShortcut = {
                                    viewModel.resetSchoolWebsiteState()
                                    showSchoolWebsiteSheet = true
                                },
                                onOpenStickersShortcut = {
                                    currentTab = MainTab.HUB
                                    hubSubDestination = HubSubDestination.STICKERS
                                },
                                onOpenPetShortcut = {
                                    currentTab = MainTab.HUB
                                    hubSubDestination = HubSubDestination.PET_SHOP
                                },
                                onOpenHomeworkDetail = { hw -> selectedHomeworkId = hw.id }
                            )

                            MainTab.SCHEDULE -> ScheduleScreen(
                                selectedDay = selectedDay,
                                onSelectDay = viewModel::selectDay,
                                lessonsState = lessonsState,
                                homeworksState = homeworksState,
                                onSaveLesson = viewModel::saveLesson,
                                onDeleteLesson = viewModel::deleteLesson,
                                onClearDay = viewModel::clearDaySchedule,
                                onOpenDiaryImport = ::launchDiaryImport,
                                onOpenSchoolWebsite = {
                                    viewModel.resetSchoolWebsiteState()
                                    showSchoolWebsiteSheet = true
                                },
                                onSeedStarterDay = viewModel::addStarterScheduleForDay
                            )

                            MainTab.HOMEWORK -> HomeworkAiScreen(
                                homeworksState = homeworksState,
                                onTakePhotoClick = { launchCameraCaptureFor(CaptureTarget.HOMEWORK) },
                                onPickGalleryClick = ::launchHomeworkGallery,
                                onManualAddClick = ::launchManualHomework,
                                onToggleCompleted = viewModel::toggleHomeworkCompleted,
                                onOpenDetail = { hw -> selectedHomeworkId = hw.id }
                            )

                            MainTab.COMMUTE -> CommuteScreen(
                                settings = commuteSettings,
                                plan = commutePlan,
                                autoFirstLesson = autoFirstLessonHint,
                                isCalculating = isCalculatingCommute,
                                errorMessage = commuteError,
                                onUseGpsLocation = viewModel::useCurrentGpsLocation,
                                onCalculateRoute = viewModel::updateRouteAndCalculate,
                                onSelectTransport = viewModel::setTransportMode,
                                onSelectPrepMinutes = viewModel::setPrepMinutes,
                                onLessonTimeOverrideChange = viewModel::setLessonTimeOverride,
                                onShowMessage = viewModel::showMessage
                            )

                            MainTab.HUB -> HubScreen(
                                profile = userProfile,
                                fallbackName = userDisplayName,
                                tamagotchiState = tamagotchiState,
                                readyQuestsCount = questsState.count { it.isReadyToClaim },
                                focusSecondsRemaining = focusSecondsRemaining,
                                focusTotalSeconds = focusTotalSeconds,
                                focusRunning = focusRunning,
                                isAdminUnlocked = isAdminUnlocked,
                                notificationSettings = notificationSettings,
                                onUpdateNotifications = viewModel::updateNotificationSettings,
                                onTestLessonNotification = {
                                    val sent = viewModel.triggerLessonFocusReminderIfActive(force = true)
                                    viewModel.showMessage(
                                        if (sent) "Напоминание отправлено!"
                                        else "Разрешите уведомления в настройках телефона"
                                    )
                                },
                                onTestPetNotification = {
                                    val sent = viewModel.checkTamagotchiAttentionNotification(force = true)
                                    viewModel.showMessage(
                                        if (sent) "Уведомление от питомца отправлено!"
                                        else "Разрешите уведомления в настройках телефона"
                                    )
                                },
                                onStartFocus = viewModel::startFocusTimer,
                                onStopFocus = viewModel::stopFocusTimer,
                                onEditProfile = {
                                    isFirstOnboarding = false
                                    showProfileSheet = true
                                },
                                onOpenSchoolWebsite = {
                                    viewModel.resetSchoolWebsiteState()
                                    showSchoolWebsiteSheet = true
                                },
                                onNavigateSub = { dest -> hubSubDestination = dest },
                                onOpenAdminWindow = { showAdminWindow = true },
                                onShowMessage = viewModel::showMessage
                            )
                        }
                    }
                }
            }
        }
    }
    }
    }

    if (showProfileSheet) {
        ProfileRegistrationSheet(
            existingProfile = userProfile,
            suggestedName = if (isGuest) "" else (Firebase.auth.currentUser?.displayName ?: ""),
            isFirstRegistration = isFirstOnboarding,
            onSave = { name, cls, inst, site ->
                viewModel.saveUserProfile(name, cls, inst, site) {
                    showProfileSheet = false
                }
            },
            onDismiss = { showProfileSheet = false }
        )
    }

    if (showAddHomeworkSheet) {
        AddHomeworkSheet(
            initialPhotoPath = draftPhotoPath,
            initialSource = draftSource,
            lessons = (lessonsState as? UiState.Success)?.data ?: emptyList(),
            aiAnalysisState = aiAnalysisState,
            onPickCamera = { launchCameraCaptureFor(CaptureTarget.HOMEWORK) },
            onPickGallery = ::launchHomeworkGallery,
            onAnalyzeWithAi = viewModel::analyzeHomeworkPhoto,
            onSave = { subj, title, details, aiHelp, photoPath, source, targetDay ->
                viewModel.saveNewHomework(
                    subject = subj,
                    title = title,
                    details = details,
                    aiHelp = aiHelp,
                    localPhotoPath = photoPath,
                    source = source,
                    targetDayOfWeek = targetDay
                ) { newId ->
                    showAddHomeworkSheet = false
                    selectedHomeworkId = newId
                }
            },
            onDismiss = {
                showAddHomeworkSheet = false
                viewModel.resetAiAnalysis()
            }
        )
    }

    if (showDiaryImportSheet) {
        DiaryImportSheet(
            initialDay = selectedDay,
            studentClassName = userProfile?.className.orEmpty(),
            photoPaths = diaryPhotoPaths,
            initialSource = diarySource,
            diaryImportState = diaryImportState,
            onPickGalleryMultiple = ::launchDiaryMultiGallery,
            onPickCamera = { launchCameraCaptureFor(CaptureTarget.DIARY) },
            onRemovePhoto = { path ->
                diaryPhotoPaths = diaryPhotoPaths.filterNot { it == path }
            },
            onParseAi = viewModel::parseDiaryFromPhotos,
            onParseQuickText = viewModel::parseDiaryFromQuickText,
            onApplySchedule = { day, drafts, replace, importHw, src ->
                viewModel.applyDiaryImport(
                    dayOfWeek = day,
                    drafts = drafts,
                    replaceExisting = replace,
                    importHomeworks = importHw,
                    source = src
                ) {
                    showDiaryImportSheet = false
                }
            },
            onDismiss = {
                showDiaryImportSheet = false
                viewModel.resetDiaryImport()
            }
        )
    }

    if (showSchoolWebsiteSheet) {
        SchoolWebsiteSheet(
            initialInstitution = userProfile?.institution?.ifBlank { commuteSettings.schoolName } ?: commuteSettings.schoolName,
            initialWebsiteUrl = userProfile?.schoolWebsiteUrl.orEmpty(),
            studentClassName = userProfile?.className.orEmpty(),
            initialDay = selectedDay,
            schoolWebsiteState = schoolWebsiteState,
            onSearchSchoolWebsites = viewModel::searchSchoolWebsites,
            onLoadWebsite = viewModel::loadAndParseSchoolWebsite,
            onParseManualText = viewModel::parseManualSchoolWebsiteText,
            onApplyLessons = { drafts, fallbackDay ->
                viewModel.applySchoolWebsiteLessons(drafts, fallbackDay) {
                    showSchoolWebsiteSheet = false
                }
            },
            onDismiss = {
                showSchoolWebsiteSheet = false
                viewModel.resetSchoolWebsiteState()
            }
        )
    }

    if (showCaptureChooser) {
        AlertDialog(
            onDismissRequest = { showCaptureChooser = false },
            title = { Text("Загрузить ДЗ") },
            text = { Text("Выберите способ: сфотографировать доску или загрузить фото из галереи.") },
            confirmButton = {
                Row {
                    TextButton(
                        onClick = {
                            showCaptureChooser = false
                            launchHomeworkGallery()
                        }
                    ) {
                        Text("Галерея")
                    }
                    TextButton(
                        onClick = {
                            showCaptureChooser = false
                            launchCameraCaptureFor(CaptureTarget.HOMEWORK)
                        }
                    ) {
                        Text("Камера")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showCaptureChooser = false }) {
                    Text("Отмена")
                }
            }
        )
    }
}

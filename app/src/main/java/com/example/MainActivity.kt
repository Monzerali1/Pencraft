package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.firebase.AiCoachRepository
import com.example.data.firebase.PenCraftRepository
import com.example.data.firebase.SettingsPreferences
import com.example.data.firebase.UserUiSettings
import com.example.data.firebase.configureAppCheck
import com.example.data.local.LocalRoomRepository
import com.example.data.model.AppLanguage
import com.example.data.model.CefrLevel
import com.example.domain.SpacedRepetitionEngine
import com.example.ui.AccountCenterScreen
import com.example.ui.HomeDashboardScreen
import com.example.ui.KidsModeScreen
import com.example.ui.MainViewModel
import com.example.ui.PlacementQuizScreen
import com.example.ui.PracticeLabScreen
import com.example.ui.ProgressAndSettingsScreen
import com.example.ui.SpacedReviewScreen
import com.example.ui.UiState
import com.example.ui.WritingStudioScreen
import com.example.ui.components.GlassBackdrop
import com.example.ui.onGoogleSignInClicked
import com.example.ui.signOutUser
import com.example.ui.theme.PenCraftTheme
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure App Check with launch intent before Compose UI, ViewModels, or Firebase ops
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        val settingsPrefs = SettingsPreferences(applicationContext)

        setContent {
            val settings by settingsPrefs.settingsFlow.collectAsStateWithLifecycle(initialValue = UserUiSettings())
            val scope = rememberCoroutineScope()
            var isKidsModeActive by remember { mutableStateOf(false) }

            val layoutDirection = if (settings.language == AppLanguage.AR) LayoutDirection.Rtl else LayoutDirection.Ltr
            CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                PenCraftTheme(
                    darkTheme = settings.darkTheme,
                    useDyslexiaFont = settings.useDyslexiaFont,
                    highContrast = settings.highContrast,
                    isKidsMode = isKidsModeActive
                ) {
                    PenCraftRoot(
                        settings = settings,
                        isKidsModeActive = isKidsModeActive,
                        onSetKidsMode = { isKidsModeActive = it },
                        onToggleLanguage = { lang -> scope.launch { settingsPrefs.setLanguage(lang) } },
                        onToggleDarkTheme = { dark -> scope.launch { settingsPrefs.setDarkTheme(dark) } },
                        onToggleDyslexiaFont = { dys -> scope.launch { settingsPrefs.setDyslexiaFont(dys) } },
                        onToggleHighContrast = { hc -> scope.launch { settingsPrefs.setHighContrast(hc) } },
                        onSelectLocalAccount = { accId -> scope.launch { settingsPrefs.setActiveLocalAccountId(accId) } }
                    )
                }
            }
        }
    }
}

@Composable
fun PenCraftRoot(
    settings: UserUiSettings,
    isKidsModeActive: Boolean,
    onSetKidsMode: (Boolean) -> Unit,
    onToggleLanguage: (AppLanguage) -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onToggleDyslexiaFont: (Boolean) -> Unit,
    onToggleHighContrast: (Boolean) -> Unit,
    onSelectLocalAccount: (String) -> Unit
) {
    val context = LocalContext.current
    val isFirebaseAvailable = remember(context) {
        try {
            FirebaseApp.getApps(context).isNotEmpty()
        } catch (_: Exception) {
            false
        }
    }
    var currentUser by remember {
        mutableStateOf(
            if (isFirebaseAvailable) {
                try {
                    Firebase.auth.currentUser
                } catch (_: Exception) {
                    null
                }
            } else {
                null
            }
        )
    }
    DisposableEffect(isFirebaseAvailable) {
        if (!isFirebaseAvailable) {
            onDispose {}
        } else {
            val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
            Firebase.auth.addAuthStateListener(listener)
            onDispose { Firebase.auth.removeAuthStateListener(listener) }
        }
    }

    val user = currentUser
    val isCloudSynced = user != null
    val activeUid = user?.uid ?: settings.activeLocalAccountId

    key(activeUid, isCloudSynced) {
        AppWorkspaceShell(
            currentUserId = activeUid,
            isCloudSynced = isCloudSynced,
            defaultDisplayName = user?.displayName.orEmpty(),
            settings = settings,
            isKidsModeActive = isKidsModeActive,
            onSetKidsMode = onSetKidsMode,
            onToggleLanguage = onToggleLanguage,
            onToggleDarkTheme = onToggleDarkTheme,
            onToggleDyslexiaFont = onToggleDyslexiaFont,
            onToggleHighContrast = onToggleHighContrast,
            onSelectLocalAccount = onSelectLocalAccount,
            onAuthStateUpdated = {
                currentUser = if (isFirebaseAvailable) {
                    try {
                        Firebase.auth.currentUser
                    } catch (_: Exception) {
                        null
                    }
                } else {
                    null
                }
            }
        )
    }
}

@Composable
private fun AppWorkspaceShell(
    currentUserId: String,
    isCloudSynced: Boolean,
    defaultDisplayName: String,
    settings: UserUiSettings,
    isKidsModeActive: Boolean,
    onSetKidsMode: (Boolean) -> Unit,
    onToggleLanguage: (AppLanguage) -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onToggleDyslexiaFont: (Boolean) -> Unit,
    onToggleHighContrast: (Boolean) -> Unit,
    onSelectLocalAccount: (String) -> Unit,
    onAuthStateUpdated: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val localAccountRepo = remember(context, currentUserId) {
        LocalRoomRepository(context.applicationContext, currentUserId)
    }
    val localAccounts by localAccountRepo.observeAccounts().collectAsStateWithLifecycle(initialValue = emptyList())

    val viewModel: MainViewModel = viewModel(
        key = "${currentUserId}_$isCloudSynced",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val repository = if (isCloudSynced) {
                    val databaseId = app.getString(R.string.firestore_database_id)
                    PenCraftRepository(FirebaseFirestore.getInstance(databaseId))
                } else {
                    LocalRoomRepository(app, currentUserId)
                }
                MainViewModel(
                    repository = repository,
                    aiCoachRepository = AiCoachRepository(),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val profileProvisionError by viewModel.profileProvisionError.collectAsStateWithLifecycle()
    val reviewState by viewModel.reviewCardsState.collectAsStateWithLifecycle()
    val writingState by viewModel.writingEntriesState.collectAsStateWithLifecycle()
    val childrenState by viewModel.childProfilesState.collectAsStateWithLifecycle()
    val aiCoachState by viewModel.aiCoachState.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        statusBanner?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearStatusBanner()
        }
    }

    LaunchedEffect(currentUserId, profileState) {
        val successState = profileState as? UiState.Success
        if (successState != null && successState.data == null) {
            viewModel.autoProvisionProfileIfNeeded(defaultDisplayName)
        }
    }

    val isAr = settings.language == AppLanguage.AR

    when (val pState = profileState) {
        UiState.Loading -> {
            GlassBackdrop {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        }
        is UiState.Error -> {
            GlassBackdrop {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(pState.message)
                    Spacer(Modifier.height(16.dp))
                    if (isCloudSynced) {
                        OutlinedButton(onClick = { signOutUser(credentialManager, scope, onAuthStateUpdated) }) {
                            Text(if (isAr) "العودة للوضع المحلي" else "Switch to Local Mode")
                        }
                    } else {
                        Button(onClick = { viewModel.autoProvisionProfileIfNeeded(defaultDisplayName) }) {
                            Text(if (isAr) "إعادة المحاولة" else "Retry")
                        }
                    }
                }
            }
        }
        is UiState.Success -> {
            val profile = pState.data
            if (profile == null) {
                GlassBackdrop {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (profileProvisionError != null) {
                            Text(profileProvisionError.orEmpty())
                            Spacer(Modifier.height(14.dp))
                            Button(onClick = { viewModel.autoProvisionProfileIfNeeded(defaultDisplayName) }) {
                                Text(if (isAr) "إعادة المحاولة" else "Retry")
                            }
                            if (isCloudSynced) {
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(onClick = { signOutUser(credentialManager, scope, onAuthStateUpdated) }) {
                                    Text(if (isAr) "العودة للوضع المحلي" else "Switch to Local Mode")
                                }
                            }
                        } else {
                            CircularProgressIndicator()
                            Spacer(Modifier.height(12.dp))
                            Text(if (isAr) "جارٍ تجهيز مساحتك التعليمية..." else "Setting up your workspace...")
                        }
                    }
                }
            } else {
                val reviewCards = (reviewState as? UiState.Success)?.data.orEmpty()
                val dueCount = reviewCards.count { SpacedRepetitionEngine.isDue(it) }
                val writingEntries = (writingState as? UiState.Success)?.data.orEmpty()
                val childProfiles = (childrenState as? UiState.Success)?.data.orEmpty()
                var showPlacementScreen by remember { mutableStateOf(false) }
                var showAccountCenter by remember { mutableStateOf(false) }

                if (showAccountCenter) {
                    BackHandler { showAccountCenter = false }
                    AccountCenterScreen(
                        language = settings.language,
                        activeAccountId = currentUserId,
                        accounts = localAccounts,
                        onBack = { showAccountCenter = false },
                        onLoginWithUsername = { username ->
                            localAccountRepo.loginByUsername(username).onSuccess { acc ->
                                if (isCloudSynced) {
                                    signOutUser(credentialManager, scope) {
                                        onSelectLocalAccount(acc.accountId)
                                        onAuthStateUpdated()
                                        showAccountCenter = false
                                    }
                                } else {
                                    onSelectLocalAccount(acc.accountId)
                                    showAccountCenter = false
                                }
                            }
                        },
                        onSelectExistingAccount = { acc ->
                            if (isCloudSynced) {
                                signOutUser(credentialManager, scope) {
                                    onSelectLocalAccount(acc.accountId)
                                    onAuthStateUpdated()
                                    showAccountCenter = false
                                }
                            } else {
                                onSelectLocalAccount(acc.accountId)
                                showAccountCenter = false
                            }
                        },
                        onRegisterNewAccount = { username, displayName, ageTrack, cefrLevel, dailyGoal ->
                            localAccountRepo.registerAccount(username, displayName, ageTrack, cefrLevel, dailyGoal)
                                .onSuccess { acc ->
                                    if (isCloudSynced) {
                                        signOutUser(credentialManager, scope) {
                                            onSelectLocalAccount(acc.accountId)
                                            onAuthStateUpdated()
                                            showAccountCenter = false
                                        }
                                    } else {
                                        onSelectLocalAccount(acc.accountId)
                                        showAccountCenter = false
                                    }
                                }
                        }
                    )
                } else if (showPlacementScreen) {
                    BackHandler { showPlacementScreen = false }
                    PlacementQuizScreen(
                        language = settings.language,
                        onBack = { showPlacementScreen = false },
                        onCompleted = { estimatedLevel ->
                            viewModel.updatePlacementResult(profile.displayName, estimatedLevel)
                            showPlacementScreen = false
                        }
                    )
                } else if (isKidsModeActive) {
                    BackHandler { onSetKidsMode(false) }
                    GlassBackdrop {
                        Scaffold(
                            containerColor = Color.Transparent,
                            snackbarHost = { SnackbarHost(snackbarHostState) }
                        ) { innerPadding ->
                            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                                KidsModeScreen(
                                    language = settings.language,
                                    childProfiles = childProfiles,
                                    onEnsureDefaultChild = { viewModel.saveChildProfile("Hero", 6, 10) },
                                    onRewardLetter = { child, letter -> viewModel.rewardChildLetter(child, letter) },
                                    onExitKidsMode = { onSetKidsMode(false) }
                                )
                            }
                        }
                    }
                } else {
                    var selectedTab by remember { mutableIntStateOf(0) }
                    var practiceSubTab by remember { mutableIntStateOf(0) }
                    var examModeFlag by remember { mutableStateOf(false) }

                    if (selectedTab != 0) {
                        BackHandler { selectedTab = 0 }
                    }

                    GlassBackdrop {
                        Scaffold(
                            containerColor = Color.Transparent,
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            bottomBar = {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                                    tonalElevation = 4.dp
                                ) {
                                    NavigationBarItem(
                                        selected = selectedTab == 0,
                                        onClick = { selectedTab = 0 },
                                        icon = { Icon(Icons.Default.Home, contentDescription = null) },
                                        label = { Text(if (isAr) "الرئيسية" else "Home") },
                                        modifier = Modifier.testTag("nav_home")
                                    )
                                    NavigationBarItem(
                                        selected = selectedTab == 1,
                                        onClick = { selectedTab = 1 },
                                        icon = { Icon(Icons.Default.AutoFixHigh, contentDescription = null) },
                                        label = { Text(if (isAr) "التدريب" else "Practice") },
                                        modifier = Modifier.testTag("nav_practice")
                                    )
                                    NavigationBarItem(
                                        selected = selectedTab == 2,
                                        onClick = { selectedTab = 2 },
                                        icon = { Icon(Icons.Default.EditNote, contentDescription = null) },
                                        label = { Text(if (isAr) "الكتابة" else "Write") },
                                        modifier = Modifier.testTag("nav_write")
                                    )
                                    NavigationBarItem(
                                        selected = selectedTab == 3,
                                        onClick = { selectedTab = 3 },
                                        icon = { Icon(Icons.Default.Replay, contentDescription = null) },
                                        label = { Text(if (isAr) "المراجعة" else "Review") },
                                        modifier = Modifier.testTag("nav_review")
                                    )
                                    NavigationBarItem(
                                        selected = selectedTab == 4,
                                        onClick = { selectedTab = 4 },
                                        icon = { Icon(Icons.Default.Person, contentDescription = null) },
                                        label = { Text(if (isAr) "التقدم" else "Progress") },
                                        modifier = Modifier.testTag("nav_progress")
                                    )
                                }
                            }
                        ) { innerPadding ->
                            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                                when (selectedTab) {
                                    0 -> HomeDashboardScreen(
                                        language = settings.language,
                                        profile = profile,
                                        dueCardsCount = dueCount,
                                        recentEntries = writingEntries,
                                        onNavigateToPractice = { sub ->
                                            practiceSubTab = sub
                                            selectedTab = 1
                                        },
                                        onNavigateToWriting = { exam ->
                                            examModeFlag = exam
                                            selectedTab = 2
                                        },
                                        onNavigateToReview = { selectedTab = 3 },
                                        onOpenKidsMode = { onSetKidsMode(true) },
                                        onOpenPlacement = { showPlacementScreen = true },
                                        onOpenAccountCenter = { showAccountCenter = true },
                                        onToggleLanguage = {
                                            onToggleLanguage(if (settings.language == AppLanguage.AR) AppLanguage.EN else AppLanguage.AR)
                                        }
                                    )
                                    1 -> PracticeLabScreen(
                                        language = settings.language,
                                        initialSubTab = practiceSubTab,
                                        onSpellingMistake = { item -> viewModel.addSpellingMistakeToFsrs(item) },
                                        onAddCollocationToFsrs = { unit -> viewModel.addCollocationToFsrs(unit) },
                                        onMasteryAchieved = { id, score, xp -> viewModel.recordLessonCompletion(id, score, xp) }
                                    )
                                    2 -> WritingStudioScreen(
                                        language = settings.language,
                                        cefrLevel = CefrLevel.fromRaw(profile.cefrLevel),
                                        initialExamMode = examModeFlag,
                                        aiCoachState = aiCoachState,
                                        savedEntries = writingEntries,
                                        onAnalyzeAndSave = { title, mode, plan, draft ->
                                            viewModel.analyzeAndSaveWriting(
                                                title = title,
                                                mode = mode,
                                                planNotes = plan,
                                                draftText = draft,
                                                targetCefr = CefrLevel.fromRaw(profile.cefrLevel),
                                                language = settings.language
                                            )
                                        },
                                        onResetAiState = { viewModel.clearAiState() }
                                    )
                                    3 -> SpacedReviewScreen(
                                        language = settings.language,
                                        cards = reviewCards,
                                        onGradeCard = { card, grade -> viewModel.gradeReviewCard(card, grade) }
                                    )
                                    4 -> ProgressAndSettingsScreen(
                                        language = settings.language,
                                        settings = settings,
                                        profile = profile,
                                        childProfiles = childProfiles,
                                        isCloudSynced = isCloudSynced,
                                        onToggleLanguage = onToggleLanguage,
                                        onToggleDarkTheme = onToggleDarkTheme,
                                        onToggleDyslexiaFont = onToggleDyslexiaFont,
                                        onToggleHighContrast = onToggleHighContrast,
                                        onAddChildProfile = { nick, age, limit ->
                                            viewModel.saveChildProfile(nick, age, limit)
                                        },
                                        onOpenKidsMode = { onSetKidsMode(true) },
                                        onOpenAccountCenter = { showAccountCenter = true },
                                        onConnectGoogleAccount = {
                                            onGoogleSignInClicked(
                                                context = context,
                                                credentialManager = credentialManager,
                                                onAuthSuccess = { onAuthStateUpdated() },
                                                onAuthError = { msg ->
                                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                                },
                                                scope = scope
                                            )
                                        },
                                        onSignOut = {
                                            signOutUser(credentialManager, scope, onAuthStateUpdated)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

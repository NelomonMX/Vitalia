package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import android.provider.ContactsContract
import com.example.data.AiCoachRepository
import com.example.data.HealthSyncManager
import com.example.data.LocalGuestStore
import com.example.data.PreferencesRepository
import com.example.data.SmartReminderScheduler
import com.example.data.SocialShareHelper
import com.example.data.ThemeMode
import com.example.data.UiState
import com.example.data.UserPreferencesState
import com.example.data.VitaliaRepository
import com.example.data.configureAppCheck
import com.example.ui.AuthScreen
import com.example.ui.VitaliaViewModel
import com.example.ui.components.InteractiveTutorialDialog
import com.example.ui.components.LinkGooglePromptDialog
import com.example.ui.components.WelcomeBackDialog
import com.example.ui.onGoogleSignInClicked
import com.example.ui.screens.AiCoachScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.NutritionRecipesScreen
import com.example.ui.screens.PhysioScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.RecapAndBadgesScreen
import com.example.ui.screens.ShoppingListScreen
import com.example.ui.signOutUser
import com.example.ui.theme.VitaliaTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

const val ROUTE_HOME = "home"
const val ROUTE_NUTRITION = "nutrition"
const val ROUTE_PHYSIO = "physio"
const val ROUTE_SHOPPING = "shopping"
const val ROUTE_COACH = "coach"
const val ROUTE_PROFILE = "profile"
const val ROUTE_RECAP = "recap"

private data class BottomNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val bottomTabs = listOf(
    BottomNavTab(ROUTE_HOME, "Inicio", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    BottomNavTab(ROUTE_NUTRITION, "Menús", Icons.Rounded.RestaurantMenu, Icons.Outlined.RestaurantMenu, "nav_nutrition"),
    BottomNavTab(ROUTE_PHYSIO, "Fisio", Icons.Rounded.SelfImprovement, Icons.Outlined.SelfImprovement, "nav_physio"),
    BottomNavTab(ROUTE_SHOPPING, "Súper", Icons.Rounded.ShoppingCart, Icons.Outlined.ShoppingCart, "nav_shopping"),
    BottomNavTab(ROUTE_COACH, "Coach IA", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_coach")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI, ViewModel, or Firebase operation
        configureAppCheck(this, intent)

        SmartReminderScheduler.ensureNotificationChannels(this)
        enableEdgeToEdge()

        setContent {
            VitaliaRoot()
        }
    }
}

@Composable
fun VitaliaRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefsRepo = remember(context) { PreferencesRepository(context.applicationContext) }
    val preferences by prefsRepo.preferencesFlow.collectAsStateWithLifecycle(initialValue = UserPreferencesState())

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    VitaliaTheme(themeMode = preferences.themeMode) {
        val user = currentUser
        if (user == null && !preferences.isGuestMode) {
            AuthScreen(
                isDarkTheme = preferences.themeMode == ThemeMode.DARK,
                onToggleTheme = {
                    scope.launch {
                        val next = if (preferences.themeMode == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK
                        prefsRepo.setThemeMode(next)
                    }
                },
                onAuthSuccess = {
                    scope.launch { prefsRepo.setGuestMode(false) }
                    currentUser = Firebase.auth.currentUser
                },
                onContinueAsGuest = {
                    scope.launch { prefsRepo.setGuestMode(true) }
                }
            )
        } else {
            val uid = user?.uid
            val scopeKey = uid ?: "guest_local"
            key(scopeKey) {
                VitaliaMainApp(
                    currentUserId = uid,
                    preferences = preferences,
                    onGoogleAccountLinked = {
                        scope.launch { prefsRepo.setGuestMode(false) }
                        currentUser = Firebase.auth.currentUser
                    },
                    onExitToAuth = {
                        scope.launch { prefsRepo.setGuestMode(false) }
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VitaliaMainApp(
    currentUserId: String?,
    preferences: UserPreferencesState,
    onGoogleAccountLinked: () -> Unit,
    onExitToAuth: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: VitaliaViewModel = viewModel(
        key = currentUserId ?: "guest_local",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val prefsRepo = PreferencesRepository(app)
                VitaliaViewModel(
                    repository = VitaliaRepository(db),
                    aiRepository = AiCoachRepository(),
                    healthSyncManager = HealthSyncManager(app),
                    preferencesRepository = prefsRepo,
                    localGuestStore = LocalGuestStore(prefsRepo),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedGoalFilter by viewModel.selectedGoalFilter.collectAsStateWithLifecycle()
    val healthSnapshot by viewModel.healthSnapshot.collectAsStateWithLifecycle()
    val coachMessages by viewModel.coachMessages.collectAsStateWithLifecycle()
    val coachStreamState by viewModel.coachStreamState.collectAsStateWithLifecycle()
    val aiRecipeState by viewModel.aiRecipeState.collectAsStateWithLifecycle()
    val recapAiInsight by viewModel.recapAiInsight.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val linkAccountPrompt by viewModel.linkAccountPrompt.collectAsStateWithLifecycle()
    val welcomeBackState by viewModel.welcomeBackState.collectAsStateWithLifecycle()
    val lastWaterAddedDelta by viewModel.lastWaterAddedDelta.collectAsStateWithLifecycle()

    var showTutorialDialog by remember { mutableStateOf(false) }
    var isLinkingGoogle by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusMessage()
    }

    var hasNotifPerm by remember {
        mutableStateOf(SmartReminderScheduler.hasNotificationPermission(context))
    }
    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted
    }

    val healthManager = remember(context) { HealthSyncManager(context.applicationContext) }
    var hasActivityPerm by remember {
        mutableStateOf(healthManager.hasActivityRecognitionPermission())
    }
    val activityPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasActivityPerm = granted
    }

    val healthConnectLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) {
        viewModel.refreshHealthSync()
    }

    // Zero-permission contact picker for inviting friends
    val contactPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickContact()
    ) { contactUri ->
        if (contactUri != null) {
            val contactName = try {
                context.contentResolver.query(
                    contactUri,
                    arrayOf(ContactsContract.Contacts.DISPLAY_NAME),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
            } catch (_: SecurityException) {
                null
            } catch (_: Exception) {
                null
            }
            val inviterName = (dashboardState as? UiState.Success)?.data?.profile?.displayName ?: "Tu amigo"
            val ok = SocialShareHelper.shareFriendInviteCard(
                context = context,
                inviterName = inviterName,
                contactDisplayName = contactName
            )
            if (ok) {
                viewModel.recordFriendInvite()
                viewModel.showStatusMessage("¡Invitación lista! Se registró tu insignia de Embajador.")
            } else {
                viewModel.showStatusMessage("No se pudo abrir el menú de invitación.")
            }
        }
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val isProfileRoute = currentDestination?.route == ROUTE_PROFILE
    val isRecapRoute = currentDestination?.route == ROUTE_RECAP
    val isSecondaryRoute = isProfileRoute || isRecapRoute

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    Spacer(Modifier.height(12.dp))
                    bottomTabs.forEach { tab ->
                        val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateToTab(tab.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label) },
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
            }

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background,
                            titleContentColor = MaterialTheme.colorScheme.onBackground
                        ),
                        navigationIcon = {
                            if (isSecondaryRoute) {
                                IconButton(onClick = { navController.popBackStack() }) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Volver"
                                    )
                                }
                            }
                        },
                        title = {
                            val titleText = when {
                                isProfileRoute -> "Perfil y Metas"
                                isRecapRoute -> "Recap y Medallas"
                                else -> "Vitalia"
                            }
                            Text(
                                text = titleText,
                                style = MaterialTheme.typography.titleLarge
                            )
                        },
                        actions = {
                            if (!isRecapRoute) {
                                IconButton(
                                    onClick = { navController.navigate(ROUTE_RECAP) },
                                    modifier = Modifier.testTag("open_recap_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.EmojiEvents,
                                        contentDescription = "Recap anual y medallas"
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    val next = if (preferences.themeMode == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK
                                    viewModel.setThemeMode(next)
                                },
                                modifier = Modifier.testTag("toggle_theme_button")
                            ) {
                                Icon(
                                    imageVector = if (preferences.themeMode == ThemeMode.DARK) {
                                        Icons.Rounded.LightMode
                                    } else {
                                        Icons.Rounded.DarkMode
                                    },
                                    contentDescription = "Alternar modo oscuro"
                                )
                            }
                            if (!isProfileRoute) {
                                IconButton(
                                    onClick = { navController.navigate(ROUTE_PROFILE) },
                                    modifier = Modifier.testTag("open_profile_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = "Perfil y configuración"
                                    )
                                }
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!useRail && !isSecondaryRoute) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            bottomTabs.forEach { tab ->
                                val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                when (val state = dashboardState) {
                    is UiState.Loading -> {
                        Box(
                            modifier = Modifier.fillMaxSize().padding(innerPadding),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator()
                                Text(
                                    text = "Cargando tu plan metabólico...",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                    is UiState.Error -> {
                        Box(
                            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = state.message,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Button(onClick = { viewModel.refreshHealthSync() }) {
                                    Text("Reintentar")
                                }
                            }
                        }
                    }
                    is UiState.Success -> {
                        val data = state.data
                        NavHost(
                            navController = navController,
                            startDestination = ROUTE_HOME,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            composable(ROUTE_HOME) {
                                HomeDashboardScreen(
                                    data = data,
                                    healthSnapshot = healthSnapshot,
                                    searchQuery = searchQuery,
                                    onSearchQueryChange = viewModel::setSearchQuery,
                                    onOpenSearchRecipes = { navigateToTab(ROUTE_NUTRITION) },
                                    onOpenCoach = { navigateToTab(ROUTE_COACH) },
                                    onOpenPhysio = { navigateToTab(ROUTE_PHYSIO) },
                                    onOpenRecapAndBadges = { navController.navigate(ROUTE_RECAP) },
                                    onShareDailyProgress = {
                                        val ok = SocialShareHelper.shareDailyProgressCard(context, data)
                                        if (!ok) {
                                            viewModel.showStatusMessage("No se pudo abrir el menú para compartir.")
                                        }
                                    },
                                    onOpenTutorial = { showTutorialDialog = true },
                                    onRecoverStreak = { viewModel.recoverBrokenStreak(useFreezeToken = true) },
                                    onShareStreak = {
                                        val ok = SocialShareHelper.shareStreakCard(
                                            context = context,
                                            userName = data.profile.displayName,
                                            streak = data.streakStatus,
                                            goal = data.profile.resolvedGoal()
                                        )
                                        if (!ok) viewModel.showStatusMessage("No se pudo compartir tu racha.")
                                    },
                                    onInviteFriendsShare = {
                                        val ok = SocialShareHelper.shareFriendInviteCard(
                                            context = context,
                                            inviterName = data.profile.displayName
                                        )
                                        if (ok) {
                                            viewModel.recordFriendInvite()
                                        } else {
                                            viewModel.showStatusMessage("No se pudo abrir el menú de invitación.")
                                        }
                                    },
                                    onInviteFromContacts = {
                                        runCatching { contactPickerLauncher.launch(null) }
                                            .onFailure {
                                                val ok = SocialShareHelper.shareFriendInviteCard(context, data.profile.displayName)
                                                if (ok) viewModel.recordFriendInvite()
                                            }
                                    },
                                    onRequestLinkGoogle = viewModel::requestLinkAccountPrompt,
                                    lastWaterAddedDelta = lastWaterAddedDelta,
                                    onAdjustWater = viewModel::adjustWater,
                                    onUndoWater = viewModel::undoLastWater,
                                    onAddGlucose = viewModel::addGlucoseLog,
                                    onDeleteGlucose = viewModel::deleteGlucoseLog,
                                    onAddManualMeal = { name, slot, kcal, p, c, f ->
                                        viewModel.logCustomMeal(name, slot, kcal, p, c, f)
                                    },
                                    onDeleteMeal = viewModel::deleteMeal,
                                    onSyncHealthConnect = viewModel::refreshHealthSync,
                                    onRequestHealthPermissions = {
                                        healthConnectLauncher.launch(viewModel.getHealthConnectPermissions())
                                    },
                                    onUpdateManualSteps = viewModel::updateManualSteps
                                )
                            }

                            composable(ROUTE_NUTRITION) {
                                NutritionRecipesScreen(
                                    activeGoal = data.profile.resolvedGoal(),
                                    customRecipes = data.customRecipes,
                                    searchQuery = searchQuery,
                                    selectedFilter = selectedGoalFilter,
                                    aiRecipeState = aiRecipeState,
                                    onSearchQueryChange = viewModel::setSearchQuery,
                                    onSelectFilter = viewModel::setGoalFilter,
                                    onLogRecipe = { recipe -> viewModel.logCuratedRecipe(recipe) },
                                    onAddIngredientsToShopping = viewModel::addRecipeIngredientsToShopping,
                                    onGenerateAiRecipe = viewModel::generateAiRecipe,
                                    onSaveAiRecipe = viewModel::saveGeneratedAiRecipe,
                                    onLogCustomMeal = viewModel::logCustomMeal,
                                    onAddCustomIngredientsToShopping = viewModel::addCustomIngredientsToShopping,
                                    onClearAiRecipe = viewModel::clearAiRecipeState
                                )
                            }

                            composable(ROUTE_PHYSIO) {
                                PhysioScreen(
                                    rehabLogs = data.rehabLogs,
                                    searchQuery = searchQuery,
                                    onSearchQueryChange = viewModel::setSearchQuery,
                                    onCompleteSession = viewModel::completePhysioSession,
                                    onSharePhysioMilestone = { latest ->
                                        val ok = SocialShareHelper.sharePhysioMilestoneCard(
                                            context = context,
                                            userName = data.profile.displayName,
                                            totalSessions = data.rehabLogs.size,
                                            latestLog = latest
                                        )
                                        if (!ok) {
                                            viewModel.showStatusMessage("No se pudo abrir el menú para compartir.")
                                        }
                                    }
                                )
                            }

                            composable(ROUTE_SHOPPING) {
                                ShoppingListScreen(
                                    items = data.shoppingItems,
                                    searchQuery = searchQuery,
                                    onSearchQueryChange = viewModel::setSearchQuery,
                                    onToggleItem = viewModel::toggleShoppingItem,
                                    onDeleteItem = viewModel::deleteShoppingItem,
                                    onAddManualItem = viewModel::addManualShoppingItem,
                                    onClearChecked = viewModel::clearCheckedShoppingItems
                                )
                            }

                            composable(ROUTE_COACH) {
                                AiCoachScreen(
                                    profile = data.profile,
                                    coachPersona = preferences.coachPersona,
                                    todayWaterMl = data.todayWaterMl,
                                    latestTodayGlucose = data.latestTodayGlucose,
                                    messages = coachMessages,
                                    streamState = coachStreamState,
                                    onSendMessage = viewModel::sendCoachMessage,
                                    onShareTodayProgress = { viewModel.shareTodayProgressWithCoach() },
                                    onSaveCoachConfig = viewModel::updateCoachConfiguration,
                                    onResetChat = viewModel::resetCoachConversation
                                )
                            }

                            composable(ROUTE_PROFILE) {
                                ProfileSettingsScreen(
                                    profile = data.profile,
                                    preferences = preferences,
                                    healthSnapshot = healthSnapshot,
                                    hasNotificationPermission = hasNotifPerm,
                                    hasActivityPermission = hasActivityPerm,
                                    isGuestMode = data.isGuestMode,
                                    userEmail = Firebase.auth.currentUser?.email,
                                    unlockedBadgesCount = data.badgeProgressList.count { it.isUnlocked },
                                    totalBadgesCount = data.badgeProgressList.size,
                                    currentRecapYear = data.annualRecap.year,
                                    onOpenRecapAndBadges = { navController.navigate(ROUTE_RECAP) },
                                    onShareProgress = {
                                        val ok = SocialShareHelper.shareDailyProgressCard(context, data)
                                        if (!ok) {
                                            viewModel.showStatusMessage("No se pudo abrir el menú para compartir.")
                                        }
                                    },
                                    onOpenTutorial = { showTutorialDialog = true },
                                    onInviteFriends = {
                                        val ok = SocialShareHelper.shareFriendInviteCard(context, data.profile.displayName)
                                        if (ok) viewModel.recordFriendInvite()
                                    },
                                    onLinkGoogleAccount = viewModel::requestLinkAccountPrompt,
                                    onSaveProfile = viewModel::saveUserProfile,
                                    onSelectTheme = viewModel::setThemeMode,
                                    onRequestNotificationPermission = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    },
                                    onRequestActivityPermission = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                            activityPermLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                                        }
                                    },
                                    onRequestHealthConnectPermissions = {
                                        healthConnectLauncher.launch(viewModel.getHealthConnectPermissions())
                                    },
                                    onOpenHealthConnectPlayStore = {
                                        runCatching { context.startActivity(viewModel.getHealthConnectInstallIntent()) }
                                    },
                                    onUpdateWaterReminder = viewModel::updateWaterReminder,
                                    onUpdateWorkoutReminder = viewModel::updateWorkoutReminder,
                                    onTestWaterNotification = {
                                        if (hasNotifPerm) {
                                            viewModel.triggerSmartNotificationTest(context, isWater = true)
                                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    },
                                    onTestWorkoutNotification = {
                                        if (hasNotifPerm) {
                                            viewModel.triggerSmartNotificationTest(context, isWater = false)
                                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    },
                                    onSignOut = {
                                        if (data.isGuestMode) {
                                            onExitToAuth()
                                        } else {
                                            signOutUser(credentialManager, scope) {
                                                onExitToAuth()
                                            }
                                        }
                                    }
                                )
                            }

                            composable(ROUTE_RECAP) {
                                RecapAndBadgesScreen(
                                    data = data,
                                    recapAiInsight = recapAiInsight,
                                    onSelectYear = viewModel::selectRecapYear,
                                    onGenerateAiRecap = viewModel::generateRecapInsight,
                                    onShareAnnualRecap = {
                                        val ok = SocialShareHelper.shareAnnualRecapCard(
                                            context = context,
                                            userName = data.profile.displayName,
                                            goal = data.profile.resolvedGoal(),
                                            recap = data.annualRecap
                                        )
                                        if (!ok) {
                                            viewModel.showStatusMessage("No se pudo abrir el menú para compartir.")
                                        }
                                    },
                                    onShareBadge = { badge ->
                                        val ok = SocialShareHelper.shareBadgeCard(
                                            context = context,
                                            userName = data.profile.displayName,
                                            badge = badge
                                        )
                                        if (!ok) {
                                            viewModel.showStatusMessage("No se pudo abrir el menú para compartir.")
                                        }
                                    }
                                )
                            }
                        }

                        welcomeBackState?.let { welcome ->
                            WelcomeBackDialog(
                                state = welcome,
                                onResumeWhereLeftOff = viewModel::dismissWelcomeBackKeepGoing,
                                onRequestFreshHelp = {
                                    viewModel.requestFreshStartAiHelp()
                                    navigateToTab(ROUTE_COACH)
                                },
                                onRecoverStreak = { useFreeze ->
                                    viewModel.recoverBrokenStreak(useFreeze)
                                }
                            )
                        }

                        if (showTutorialDialog) {
                            InteractiveTutorialDialog(
                                alreadyCompleted = data.profile.tutorialCompleted,
                                onDismiss = { showTutorialDialog = false },
                                onCompleteTutorial = viewModel::completeTutorial
                            )
                        }

                        linkAccountPrompt?.let { promptMsg ->
                            LinkGooglePromptDialog(
                                message = promptMsg,
                                isSigningIn = isLinkingGoogle,
                                onLinkGoogle = {
                                    isLinkingGoogle = true
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = {
                                            isLinkingGoogle = false
                                            viewModel.dismissLinkAccountPrompt()
                                            onGoogleAccountLinked()
                                        },
                                        onAuthError = { msg ->
                                            isLinkingGoogle = false
                                            viewModel.showStatusMessage(msg)
                                        },
                                        scope = scope,
                                        onAuthCancelled = {
                                            isLinkingGoogle = false
                                        }
                                    )
                                },
                                onContinueWithoutAccount = viewModel::dismissLinkAccountPrompt
                            )
                        }
                    }
                }
            }
        }
    }
}

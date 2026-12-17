package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AchievementRecord
import com.example.data.ActivityLevel
import com.example.data.AiCoachRepository
import com.example.data.AnnualRecapSummary
import com.example.data.BadgeCatalog
import com.example.data.BadgeProgress
import com.example.data.CoachInstructionBuilder
import com.example.data.CoachPersonaSettings
import com.example.data.CoachSupportStyle
import com.example.data.CuratedRecipe
import com.example.data.CustomRecipe
import com.example.data.DailyLog
import com.example.data.DayProgressSummary
import com.example.data.Gender
import com.example.data.GeneratedRecipeData
import com.example.data.GlucoseLog
import com.example.data.GlucoseMoment
import com.example.data.HealthSyncManager
import com.example.data.HealthSyncSnapshot
import com.example.data.LocalGuestStore
import com.example.data.MealLog
import com.example.data.MealSlot
import com.example.data.MetabolicCalculator
import com.example.data.NutritionGoal
import com.example.data.PhysioProtocol
import com.example.data.PreferencesRepository
import com.example.data.RecapCalculator
import com.example.data.RecipeIngredient
import com.example.data.RehabLog
import com.example.data.ReminderWorker
import com.example.data.ShoppingItem
import com.example.data.SmartReminderScheduler
import com.example.data.StreakCalculator
import com.example.data.StreakStatus
import com.example.data.ThemeMode
import com.example.data.UiState
import com.example.data.UserPreferencesState
import com.example.data.UserProfile
import com.example.data.VitaliaRepository
import com.google.firebase.Firebase
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import java.util.UUID

data class CoachChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String
)

data class WelcomeBackState(
    val displayName: String,
    val isReinstallDetected: Boolean,
    val daysAway: Int,
    val currentStreak: Int,
    val recoverableStreak: Int,
    val freezeTokens: Int,
    val savedMealsCount: Int,
    val savedRehabCount: Int,
    val savedBadgesCount: Int
)

data class VitaliaDashboardData(
    val isGuestMode: Boolean,
    val profile: UserProfile,
    val streakStatus: StreakStatus,
    val todayMeals: List<MealLog>,
    val todayCalories: Int,
    val todayProteinG: Int,
    val todayCarbsG: Int,
    val todayFatG: Int,
    val todayFiberG: Int,
    val todayWaterMl: Int,
    val todaySteps: Int,
    val todayActiveCalories: Int,
    val weeklyProgress: List<DayProgressSummary>,
    val shoppingItems: List<ShoppingItem>,
    val customRecipes: List<CustomRecipe>,
    val rehabLogs: List<RehabLog>,
    val achievements: List<AchievementRecord>,
    val todayGlucoseLogs: List<GlucoseLog>,
    val latestTodayGlucose: GlucoseLog?,
    val badgeProgressList: List<BadgeProgress>,
    val annualRecap: AnnualRecapSummary
)

class VitaliaViewModel(
    private val repository: VitaliaRepository,
    private val aiRepository: AiCoachRepository,
    private val healthSyncManager: HealthSyncManager,
    private val preferencesRepository: PreferencesRepository,
    private val localGuestStore: LocalGuestStore,
    private val currentUserId: String?
) : ViewModel() {

    private val isGuest = currentUserId == null

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedGoalFilter = MutableStateFlow<NutritionGoal?>(null)
    val selectedGoalFilter: StateFlow<NutritionGoal?> = _selectedGoalFilter.asStateFlow()

    private val _healthSnapshot = MutableStateFlow(
        HealthSyncSnapshot(
            availability = healthSyncManager.checkAvailability(),
            permissionsGranted = false,
            todaySteps = 0,
            todayActiveCalories = 0,
            weeklyStepsByDate = emptyMap(),
            sourceLabel = "Toca Sincronizar"
        )
    )
    val healthSnapshot: StateFlow<HealthSyncSnapshot> = _healthSnapshot.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _linkAccountPrompt = MutableStateFlow<String?>(null)
    val linkAccountPrompt: StateFlow<String?> = _linkAccountPrompt.asStateFlow()

    private val _welcomeBackState = MutableStateFlow<WelcomeBackState?>(null)
    val welcomeBackState: StateFlow<WelcomeBackState?> = _welcomeBackState.asStateFlow()

    private val _lastWaterAddedDelta = MutableStateFlow<Int?>(null)
    val lastWaterAddedDelta: StateFlow<Int?> = _lastWaterAddedDelta.asStateFlow()

    private var hasPromptedGuestLink = false
    private var hasCheckedWelcomeBack = false

    private val _coachMessages = MutableStateFlow<List<CoachChatMessage>>(
        listOf(
            CoachChatMessage(
                id = "welcome",
                isUser = false,
                text = "¡Hola! Soy Vitalia Coach. Conozco tu meta metabólica, tus macros de hoy y tus rutinas de fisioterapia. ¿En qué te ayudo hoy?"
            )
        )
    )
    val coachMessages: StateFlow<List<CoachChatMessage>> = _coachMessages.asStateFlow()

    private val _coachStreamState = MutableStateFlow<UiState<String>>(UiState.Success(""))
    val coachStreamState: StateFlow<UiState<String>> = _coachStreamState.asStateFlow()

    private val _aiRecipeState = MutableStateFlow<UiState<GeneratedRecipeData>?>(null)
    val aiRecipeState: StateFlow<UiState<GeneratedRecipeData>?> = _aiRecipeState.asStateFlow()

    private val _recapAiInsight = MutableStateFlow<UiState<String>?>(null)
    val recapAiInsight: StateFlow<UiState<String>?> = _recapAiInsight.asStateFlow()

    private val _selectedRecapYear = MutableStateFlow(LocalDate.now().year)
    val selectedRecapYear: StateFlow<Int> = _selectedRecapYear.asStateFlow()

    private val attemptedUnlockIds = mutableSetOf<String>()
    private val chatHistory = mutableListOf<Content>()

    val preferencesState: StateFlow<UserPreferencesState> = preferencesRepository.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UserPreferencesState()
        )

    private val guestDashboardFlow = combine(
        localGuestStore.stateFlow,
        _healthSnapshot,
        _selectedRecapYear
    ) { guest, health, selectedYear ->
        buildDashboardData(
            isGuestMode = true,
            profile = guest.profile,
            meals = guest.meals,
            dailyLogs = guest.dailyLogs,
            shopping = guest.shoppingItems,
            customRecipes = guest.customRecipes,
            rehabLogs = guest.rehabLogs,
            achievements = guest.achievements,
            glucoseLogs = guest.glucoseLogs,
            health = health,
            selectedYear = selectedYear
        )
    }

    private val cloudCombinedPartAFlow = if (currentUserId != null) {
        combine(
            repository.observeProfile(currentUserId),
            repository.observeMealLogs(currentUserId),
            repository.observeDailyLogs(currentUserId),
            repository.observeShoppingItems(currentUserId),
            repository.observeCustomRecipes(currentUserId)
        ) { profile, meals, dailyLogs, shopping, customRecipes ->
            CombinedPartA(profile, meals, dailyLogs, shopping, customRecipes)
        }
    } else {
        MutableStateFlow(CombinedPartA(null, emptyList(), emptyList(), emptyList(), emptyList()))
    }

    private val cloudSecondaryFlow = if (currentUserId != null) {
        combine(
            repository.observeRehabLogs(currentUserId),
            repository.observeAchievements(currentUserId),
            repository.observeGlucoseLogs(currentUserId),
            _healthSnapshot,
            _selectedRecapYear
        ) { rehabLogs, achievements, glucoseLogs, health, selectedYear ->
            CombinedPartB(rehabLogs, achievements, glucoseLogs, health, selectedYear)
        }
    } else {
        MutableStateFlow(
            CombinedPartB(emptyList(), emptyList(), emptyList(), _healthSnapshot.value, LocalDate.now().year)
        )
    }

    private val cloudDashboardFlow = combine(
        cloudCombinedPartAFlow,
        cloudSecondaryFlow
    ) { partA, partB ->
        val uid = currentUserId.orEmpty()
        val profile = partA.profile ?: UserProfile(
            userId = uid,
            displayName = Firebase.auth.currentUser?.displayName ?: "Usuario Vitalia"
        )
        buildDashboardData(
            isGuestMode = false,
            profile = profile,
            meals = partA.meals,
            dailyLogs = partA.dailyLogs,
            shopping = partA.shopping,
            customRecipes = partA.customRecipes,
            rehabLogs = partB.rehabLogs,
            achievements = partB.achievements,
            glucoseLogs = partB.glucoseLogs,
            health = partB.health,
            selectedYear = partB.selectedYear
        )
    }

    val dashboardState: StateFlow<UiState<VitaliaDashboardData>> =
        (if (isGuest) guestDashboardFlow else cloudDashboardFlow)
            .map<VitaliaDashboardData, UiState<VitaliaDashboardData>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing dashboard streams", rootError)
                emit(UiState.Error(rootError.message ?: "No se pudieron cargar tus datos."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    init {
        viewModelScope.launch {
            localGuestStore.load()
            if (currentUserId != null) {
                val displayName = Firebase.auth.currentUser?.displayName
                repository.ensureDefaultProfileIfMissing(currentUserId, displayName)
                val pendingGuest = localGuestStore.current()
                val importRes = repository.importGuestSnapshot(pendingGuest)
                if (importRes.isSuccess && (pendingGuest.meals.isNotEmpty() || pendingGuest.dailyLogs.isNotEmpty() ||
                        pendingGuest.rehabLogs.isNotEmpty() || pendingGuest.glucoseLogs.isNotEmpty() ||
                        pendingGuest.profile.tutorialCompleted || pendingGuest.profile.streakDays > 0 ||
                        pendingGuest.profile.invitesSentCount > 0)
                ) {
                    localGuestStore.clear()
                    _statusMessage.value = "Tu actividad local se guardó en tu cuenta de Google."
                }
            }
        }
        observeBadgeUnlocksAndWelcome()
        refreshHealthSync()
        observeStepSensorFallback()
    }

    private suspend fun buildDashboardData(
        isGuestMode: Boolean,
        profile: UserProfile,
        meals: List<MealLog>,
        dailyLogs: List<DailyLog>,
        shopping: List<ShoppingItem>,
        customRecipes: List<CustomRecipe>,
        rehabLogs: List<RehabLog>,
        achievements: List<AchievementRecord>,
        glucoseLogs: List<GlucoseLog>,
        health: HealthSyncSnapshot,
        selectedYear: Int
    ): VitaliaDashboardData {
        val todayKey = VitaliaRepository.todayDateKey()
        val todayMeals = meals.filter { it.dateKey == todayKey }
        val todayGlucose = glucoseLogs
            .filter { it.dateKey == todayKey }
            .sortedByDescending { it.timestampMs }
        val dailyByDate = dailyLogs.associateBy { it.dateKey }
        val todayLog = dailyByDate[todayKey]

        val resolvedTodaySteps = maxOf(todayLog?.steps ?: 0, health.todaySteps)
        val resolvedActiveKcal = maxOf(todayLog?.activeCalories ?: 0, health.todayActiveCalories)

        val spanishLocale = Locale("es", "ES")
        val weekly = VitaliaRepository.lastNDaysKeys(7).map { date ->
            val key = date.toString()
            val dayMeals = meals.filter { it.dateKey == key }
            val dayLog = dailyByDate[key]
            val hcSteps = health.weeklyStepsByDate[key] ?: 0
            val dayRehab = rehabLogs.count { it.dateKey == key }
            val shortDay = date.dayOfWeek.getDisplayName(TextStyle.SHORT, spanishLocale)
                .replace(".", "")
                .take(3)
                .replaceFirstChar { it.uppercase() }

            DayProgressSummary(
                dateKey = key,
                dayShortLabel = shortDay,
                calories = dayMeals.sumOf { it.calories },
                proteinG = dayMeals.sumOf { it.proteinG },
                carbsG = dayMeals.sumOf { it.carbsG },
                fatG = dayMeals.sumOf { it.fatG },
                waterMl = dayLog?.waterMl ?: 0,
                steps = maxOf(dayLog?.steps ?: 0, hcSteps),
                activeCalories = dayLog?.activeCalories ?: 0,
                rehabSessions = dayRehab
            )
        }

        val todayWater = todayLog?.waterMl ?: 0
        preferencesRepository.updateSmartReminderContext(
            waterRemainingMl = (profile.waterTargetMl - todayWater).coerceAtLeast(0),
            goalLabel = profile.resolvedGoal().shortLabel
        )

        val streakStatus = StreakCalculator.evaluate(profile, todayKey)
        val badges = BadgeCatalog.evaluateBadges(
            profile = profile,
            meals = meals,
            dailyLogs = dailyLogs,
            rehabLogs = rehabLogs,
            customRecipes = customRecipes,
            shoppingItems = shopping,
            existingAchievements = achievements,
            todayStepsOverride = resolvedTodaySteps
        )

        val recap = RecapCalculator.buildRecap(
            year = selectedYear,
            meals = meals,
            dailyLogs = dailyLogs,
            rehabLogs = rehabLogs,
            customRecipes = customRecipes,
            achievements = achievements
        )

        return VitaliaDashboardData(
            isGuestMode = isGuestMode,
            profile = profile,
            streakStatus = streakStatus,
            todayMeals = todayMeals,
            todayCalories = todayMeals.sumOf { it.calories },
            todayProteinG = todayMeals.sumOf { it.proteinG },
            todayCarbsG = todayMeals.sumOf { it.carbsG },
            todayFatG = todayMeals.sumOf { it.fatG },
            todayFiberG = todayMeals.sumOf { it.fiberG },
            todayWaterMl = todayWater,
            todaySteps = resolvedTodaySteps,
            todayActiveCalories = resolvedActiveKcal,
            weeklyProgress = weekly,
            shoppingItems = shopping.sortedWith(compareBy<ShoppingItem> { it.checked }.thenBy { it.category }),
            customRecipes = customRecipes,
            rehabLogs = rehabLogs,
            achievements = achievements,
            todayGlucoseLogs = todayGlucose,
            latestTodayGlucose = todayGlucose.firstOrNull(),
            badgeProgressList = badges,
            annualRecap = recap
        )
    }

    private fun observeBadgeUnlocksAndWelcome() {
        viewModelScope.launch {
            dashboardState.collect { state ->
                val data = (state as? UiState.Success)?.data ?: return@collect
                val existingIds = data.achievements.mapTo(mutableSetOf()) { it.badgeId }
                val currentYear = LocalDate.now().year
                val newlyEarned = data.badgeProgressList.filter { progress ->
                    progress.isUnlocked &&
                        progress.definition.id !in existingIds &&
                        synchronized(attemptedUnlockIds) {
                            attemptedUnlockIds.add(progress.definition.id)
                        }
                }

                if (newlyEarned.isNotEmpty()) {
                    if (currentUserId != null) {
                        for (badge in newlyEarned) {
                            val res = repository.unlockAchievement(badge.definition, currentYear)
                            if (res.isSuccess) {
                                _statusMessage.value = "¡Medalla desbloqueada: ${badge.definition.title}!"
                            }
                        }
                    } else {
                        localGuestStore.update { snap ->
                            val appended = newlyEarned.map {
                                AchievementRecord(
                                    id = it.definition.id,
                                    userId = "guest_local",
                                    badgeId = it.definition.id,
                                    title = it.definition.title,
                                    tier = it.definition.tier.name,
                                    unlockedYear = currentYear
                                )
                            }
                            snap.copy(achievements = (snap.achievements + appended).distinctBy { it.badgeId })
                        }
                        _statusMessage.value = "¡Medalla desbloqueada: ${newlyEarned.first().definition.title}!"
                    }
                }

                if (currentUserId != null && !hasCheckedWelcomeBack) {
                    val hasPriorHistory = data.profile.lastActiveDateKey.isNotBlank() ||
                        data.profile.streakDays > 0 ||
                        data.profile.longestStreakDays > 0 ||
                        data.rehabLogs.isNotEmpty() ||
                        data.achievements.isNotEmpty() ||
                        data.annualRecap.totalMealsLogged > 0

                    if (hasPriorHistory) {
                        hasCheckedWelcomeBack = true
                        val (lastUid, lastDate) = preferencesRepository.getLastWelcomeMarker()
                        val todayKey = VitaliaRepository.todayDateKey()
                        val isReinstall = lastUid != currentUserId
                        val isAwayReturn = data.streakStatus.daysSinceLastActive >= 1 && lastDate != todayKey
                        if (isReinstall || isAwayReturn) {
                            _welcomeBackState.value = WelcomeBackState(
                                displayName = data.profile.displayName,
                                isReinstallDetected = isReinstall,
                                daysAway = data.streakStatus.daysSinceLastActive,
                                currentStreak = data.streakStatus.currentStreak,
                                recoverableStreak = data.streakStatus.recoverableStreakDays,
                                freezeTokens = data.streakStatus.freezeTokens,
                                savedMealsCount = data.annualRecap.totalMealsLogged,
                                savedRehabCount = data.rehabLogs.size,
                                savedBadgesCount = data.badgeProgressList.count { it.isUnlocked }
                            )
                        }
                    }
                }
            }
        }
    }

    private fun triggerGuestSavePrompt(actionDescription: String) {
        if (isGuest && !hasPromptedGuestLink) {
            hasPromptedGuestLink = true
            _linkAccountPrompt.value =
                "Guardaste $actionDescription solo en este dispositivo. Para conservar tu historial, racha y medallas aunque desinstales la app, vincula tu cuenta de Google. Si prefieres, puedes seguir usando la app sin vincular."
        }
    }

    fun requestLinkAccountPrompt() {
        _linkAccountPrompt.value =
            "Vincula tu cuenta de Google para respaldar en la nube tu racha, medallas, comidas y fisioterapia, y recuperarlos si cambias de equipo o desinstalas Vitalia."
    }

    fun dismissLinkAccountPrompt() {
        _linkAccountPrompt.value = null
    }

    fun dismissWelcomeBackKeepGoing() {
        val uid = currentUserId
        _welcomeBackState.value = null
        if (uid != null) {
            viewModelScope.launch {
                preferencesRepository.markWelcomeBackSeen(uid, VitaliaRepository.todayDateKey())
            }
        }
    }

    fun requestFreshStartAiHelp() {
        val dash = (dashboardState.value as? UiState.Success)?.data
        val name = dash?.profile?.displayName?.substringBefore(" ") ?: "usuario"
        dismissWelcomeBackKeepGoing()
        sendCoachMessage(
            "¡Hola Vitalia Coach! Acabo de regresar ($name). Dame un plan motivador y sencillo para retomar hoy mi meta de ${dash?.profile?.resolvedGoal()?.label ?: "salud"}."
        )
    }

    fun recoverBrokenStreak(useFreezeToken: Boolean = true) {
        viewModelScope.launch {
            if (currentUserId != null) {
                val res = repository.recoverBrokenStreak(useFreezeToken)
                preferencesRepository.markWelcomeBackSeen(currentUserId, VitaliaRepository.todayDateKey())
                _welcomeBackState.value = null
                _statusMessage.value = res.fold(
                    onSuccess = { "¡Racha recuperada! Ahora llevas ${it.streakDays} días seguidos." },
                    onFailure = { "No se pudo recuperar la racha." }
                )
            } else {
                localGuestStore.update { snap ->
                    val next = StreakCalculator.recoverBrokenStreak(snap.profile, useFreezeToken)
                    snap.copy(
                        profile = snap.profile.copy(
                            streakDays = next.streakDays,
                            longestStreakDays = next.longestStreakDays,
                            streakFreezeTokens = next.streakFreezeTokens,
                            lastActiveDateKey = next.lastActiveDateKey,
                            previousBrokenStreak = 0
                        )
                    )
                }
                _welcomeBackState.value = null
                _statusMessage.value = "¡Racha recuperada localmente!"
            }
        }
    }

    fun completeTutorial() {
        viewModelScope.launch {
            if (currentUserId != null) {
                val res = repository.markTutorialCompleted()
                _statusMessage.value = if (res.isSuccess) {
                    "¡Tutorial completado! Desbloqueaste tu insignia Explorador y tu racha."
                } else {
                    "No se pudo guardar el avance del tutorial."
                }
            } else {
                localGuestStore.update { snap ->
                    val nextStreak = StreakCalculator.advanceOnActivity(snap.profile)
                    snap.copy(
                        profile = snap.profile.copy(
                            tutorialCompleted = true,
                            streakDays = nextStreak.streakDays,
                            longestStreakDays = nextStreak.longestStreakDays,
                            streakFreezeTokens = nextStreak.streakFreezeTokens,
                            lastActiveDateKey = nextStreak.lastActiveDateKey,
                            previousBrokenStreak = nextStreak.previousBrokenStreak
                        )
                    )
                }
                _statusMessage.value = "¡Tutorial completado! Racha encendida e insignia desbloqueada."
                triggerGuestSavePrompt("tu tutorial y racha")
            }
        }
    }

    fun recordFriendInvite() {
        viewModelScope.launch {
            if (currentUserId != null) {
                repository.incrementInvitesSent()
            } else {
                localGuestStore.update { snap ->
                    val nextStreak = StreakCalculator.advanceOnActivity(snap.profile)
                    snap.copy(
                        profile = snap.profile.copy(
                            invitesSentCount = snap.profile.invitesSentCount + 1,
                            streakDays = nextStreak.streakDays,
                            longestStreakDays = nextStreak.longestStreakDays,
                            streakFreezeTokens = nextStreak.streakFreezeTokens,
                            lastActiveDateKey = nextStreak.lastActiveDateKey,
                            previousBrokenStreak = nextStreak.previousBrokenStreak
                        )
                    )
                }
            }
        }
    }

    private fun observeStepSensorFallback() {
        viewModelScope.launch {
            healthSyncManager.observeDeviceStepSensor().collect { totalSinceBoot ->
                val todaySteps = preferencesRepository.computeTodayStepsFromSensor(totalSinceBoot)
                val current = _healthSnapshot.value
                if (!current.permissionsGranted && todaySteps > current.todaySteps) {
                    val estCalories = (todaySteps * 0.04).toInt()
                    _healthSnapshot.value = current.copy(
                        todaySteps = todaySteps,
                        todayActiveCalories = maxOf(current.todayActiveCalories, estCalories),
                        sourceLabel = "Sensor de pasos del dispositivo"
                    )
                    syncStepsInternal(todaySteps, estCalories, recordStreak = false)
                }
            }
        }
    }

    fun refreshHealthSync() {
        viewModelScope.launch {
            val snap = healthSyncManager.readWeeklySnapshot()
            _healthSnapshot.value = snap
            if (snap.permissionsGranted && snap.todaySteps > 0) {
                syncStepsInternal(snap.todaySteps, snap.todayActiveCalories, recordStreak = true)
            }
        }
    }

    private suspend fun syncStepsInternal(steps: Int, activeCalories: Int, recordStreak: Boolean) {
        val today = VitaliaRepository.todayDateKey()
        if (currentUserId != null) {
            repository.syncDailyActivity(today, steps, activeCalories)
            if (recordStreak && steps > 0) repository.recordDailyStreakActivity(today)
        } else {
            localGuestStore.update { snap ->
                val existing = snap.dailyLogs.firstOrNull { it.dateKey == today }
                val updatedDaily = if (existing != null) {
                    snap.dailyLogs.map {
                        if (it.dateKey == today) it.copy(steps = steps, activeCalories = activeCalories) else it
                    }
                } else {
                    snap.dailyLogs + DailyLog(
                        id = today,
                        userId = "guest_local",
                        dateKey = today,
                        waterMl = 0,
                        steps = steps,
                        activeCalories = activeCalories
                    )
                }
                val nextProfile = if (recordStreak && steps > 0) {
                    val st = StreakCalculator.advanceOnActivity(snap.profile, today)
                    snap.profile.copy(
                        streakDays = st.streakDays,
                        longestStreakDays = st.longestStreakDays,
                        streakFreezeTokens = st.streakFreezeTokens,
                        lastActiveDateKey = st.lastActiveDateKey,
                        previousBrokenStreak = st.previousBrokenStreak
                    )
                } else snap.profile
                snap.copy(profile = nextProfile, dailyLogs = updatedDaily)
            }
        }
    }

    fun getHealthConnectPermissions(): Set<String> = healthSyncManager.requiredPermissions

    fun getHealthConnectInstallIntent() = healthSyncManager.buildInstallOrUpdateIntent()

    fun updateManualSteps(steps: Int) {
        viewModelScope.launch {
            val activeKcal = (steps * 0.04).toInt()
            if (currentUserId != null) {
                val result = repository.syncDailyActivity(
                    dateKey = VitaliaRepository.todayDateKey(),
                    steps = steps,
                    activeCalories = activeKcal
                )
                if (result.isSuccess && steps > 0) {
                    repository.recordDailyStreakActivity()
                }
                _statusMessage.value = if (result.isSuccess) {
                    "Pasos actualizados: $steps"
                } else {
                    "No se pudieron guardar los pasos."
                }
            } else {
                syncStepsInternal(steps, activeKcal, recordStreak = steps > 0)
                _statusMessage.value = "Pasos actualizados localmente: $steps"
                triggerGuestSavePrompt("tus pasos")
            }
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setGoalFilter(goal: NutritionGoal?) {
        _selectedGoalFilter.value = goal
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun adjustWater(deltaMl: Int) {
        viewModelScope.launch {
            val today = VitaliaRepository.todayDateKey()
            if (deltaMl > 0) {
                _lastWaterAddedDelta.value = deltaMl
            }
            if (currentUserId != null) {
                val result = repository.adjustWater(today, deltaMl)
                if (result.isSuccess && deltaMl > 0) {
                    repository.recordDailyStreakActivity(today)
                } else if (result.isFailure) {
                    _statusMessage.value = "Error al actualizar hidratación."
                }
            } else {
                localGuestStore.update { snap ->
                    val existing = snap.dailyLogs.firstOrNull { it.dateKey == today }
                    val updatedDaily = if (existing != null) {
                        snap.dailyLogs.map {
                            if (it.dateKey == today) it.copy(waterMl = (it.waterMl + deltaMl).coerceIn(0, 12000)) else it
                        }
                    } else {
                        snap.dailyLogs + DailyLog(
                            id = today,
                            userId = "guest_local",
                            dateKey = today,
                            waterMl = deltaMl.coerceIn(0, 12000),
                            steps = 0,
                            activeCalories = 0
                        )
                    }
                    val nextProfile = if (deltaMl > 0) {
                        val st = StreakCalculator.advanceOnActivity(snap.profile, today)
                        snap.profile.copy(
                            streakDays = st.streakDays,
                            longestStreakDays = st.longestStreakDays,
                            streakFreezeTokens = st.streakFreezeTokens,
                            lastActiveDateKey = st.lastActiveDateKey,
                            previousBrokenStreak = st.previousBrokenStreak
                        )
                    } else snap.profile
                    snap.copy(profile = nextProfile, dailyLogs = updatedDaily)
                }
                if (deltaMl > 0) triggerGuestSavePrompt("tu hidratación")
            }
        }
    }

    fun undoLastWater() {
        val lastDelta = _lastWaterAddedDelta.value ?: 250
        _lastWaterAddedDelta.value = null
        adjustWater(-lastDelta)
        _statusMessage.value = "Se revirtió -$lastDelta ml de agua."
    }

    fun addGlucoseLog(
        valueMgDl: Int,
        moment: GlucoseMoment,
        timeLabel: String,
        note: String
    ) {
        viewModelScope.launch {
            val today = VitaliaRepository.todayDateKey()
            val nowTime = java.time.LocalTime.now()
                .format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
            val log = GlucoseLog(
                id = UUID.randomUUID().toString(),
                userId = currentUserId ?: "guest_local",
                dateKey = today,
                valueMgDl = valueMgDl.coerceIn(20, 600),
                moment = moment.name,
                timeLabel = timeLabel.trim().ifBlank { nowTime }.take(16),
                note = note.trim().take(120),
                timestampMs = System.currentTimeMillis()
            )
            if (currentUserId != null) {
                val res = repository.addGlucoseLog(log)
                if (res.isSuccess) {
                    repository.recordDailyStreakActivity(today)
                    _statusMessage.value = "Glucosa registrada: ${log.valueMgDl} mg/dL (${moment.label})"
                } else {
                    _statusMessage.value = "No se pudo guardar el registro de glucosa."
                }
            } else {
                localGuestStore.update { snap ->
                    val st = StreakCalculator.advanceOnActivity(snap.profile, today)
                    snap.copy(
                        profile = snap.profile.copy(
                            streakDays = st.streakDays,
                            longestStreakDays = st.longestStreakDays,
                            streakFreezeTokens = st.streakFreezeTokens,
                            lastActiveDateKey = st.lastActiveDateKey,
                            previousBrokenStreak = st.previousBrokenStreak
                        ),
                        glucoseLogs = snap.glucoseLogs + log
                    )
                }
                _statusMessage.value = "Glucosa guardada localmente: ${log.valueMgDl} mg/dL (${moment.label})"
                triggerGuestSavePrompt("tu registro de glucosa")
            }
        }
    }

    fun deleteGlucoseLog(logId: String) {
        viewModelScope.launch {
            if (currentUserId != null) {
                val res = repository.deleteGlucoseLog(logId)
                _statusMessage.value = if (res.isSuccess) {
                    "Registro de glucosa eliminado."
                } else {
                    "No se pudo eliminar el registro."
                }
            } else {
                localGuestStore.update { snap ->
                    snap.copy(glucoseLogs = snap.glucoseLogs.filterNot { it.id == logId })
                }
                _statusMessage.value = "Registro de glucosa eliminado."
            }
        }
    }

    fun logCuratedRecipe(recipe: CuratedRecipe, slot: MealSlot = recipe.mealSlot) {
        viewModelScope.launch {
            val meal = MealLog(
                id = UUID.randomUUID().toString(),
                userId = currentUserId ?: "guest_local",
                dateKey = VitaliaRepository.todayDateKey(),
                name = recipe.title,
                mealSlot = slot.name,
                calories = recipe.calories,
                proteinG = recipe.proteinG,
                carbsG = recipe.carbsG,
                fatG = recipe.fatG,
                fiberG = recipe.fiberG,
                glycemicTag = recipe.glycemicIndexLabel
            )
            if (currentUserId != null) {
                val result = repository.addMealLog(meal)
                if (result.isSuccess) repository.recordDailyStreakActivity()
                _statusMessage.value = if (result.isSuccess) {
                    "Registrado en ${slot.label}: ${recipe.title}"
                } else {
                    "No se pudo registrar la comida."
                }
            } else {
                localGuestStore.update { snap ->
                    val st = StreakCalculator.advanceOnActivity(snap.profile)
                    snap.copy(
                        profile = snap.profile.copy(
                            streakDays = st.streakDays,
                            longestStreakDays = st.longestStreakDays,
                            streakFreezeTokens = st.streakFreezeTokens,
                            lastActiveDateKey = st.lastActiveDateKey,
                            previousBrokenStreak = st.previousBrokenStreak
                        ),
                        meals = snap.meals + meal
                    )
                }
                _statusMessage.value = "Registrado en ${slot.label}: ${recipe.title}"
                triggerGuestSavePrompt("tu comida")
            }
        }
    }

    fun logCustomMeal(
        name: String,
        slot: MealSlot,
        calories: Int,
        proteinG: Int,
        carbsG: Int,
        fatG: Int,
        fiberG: Int = 4,
        glycemicTag: String = "Manual"
    ) {
        viewModelScope.launch {
            val meal = MealLog(
                id = UUID.randomUUID().toString(),
                userId = currentUserId ?: "guest_local",
                dateKey = VitaliaRepository.todayDateKey(),
                name = name,
                mealSlot = slot.name,
                calories = calories,
                proteinG = proteinG,
                carbsG = carbsG,
                fatG = fatG,
                fiberG = fiberG,
                glycemicTag = glycemicTag
            )
            if (currentUserId != null) {
                val result = repository.addMealLog(meal)
                if (result.isSuccess) repository.recordDailyStreakActivity()
                _statusMessage.value = if (result.isSuccess) {
                    "Comida añadida: $name"
                } else {
                    "No se pudo guardar la comida."
                }
            } else {
                localGuestStore.update { snap ->
                    val st = StreakCalculator.advanceOnActivity(snap.profile)
                    snap.copy(
                        profile = snap.profile.copy(
                            streakDays = st.streakDays,
                            longestStreakDays = st.longestStreakDays,
                            streakFreezeTokens = st.streakFreezeTokens,
                            lastActiveDateKey = st.lastActiveDateKey,
                            previousBrokenStreak = st.previousBrokenStreak
                        ),
                        meals = snap.meals + meal
                    )
                }
                _statusMessage.value = "Comida añadida: $name"
                triggerGuestSavePrompt("tu comida")
            }
        }
    }

    fun deleteMeal(mealId: String) {
        viewModelScope.launch {
            if (currentUserId != null) {
                val res = repository.deleteMealLog(mealId)
                if (res.isFailure) _statusMessage.value = "Error al eliminar comida."
            } else {
                localGuestStore.update { snap ->
                    snap.copy(meals = snap.meals.filterNot { it.id == mealId })
                }
            }
        }
    }

    fun addRecipeIngredientsToShopping(recipe: CuratedRecipe) {
        viewModelScope.launch {
            if (currentUserId != null) {
                val res = repository.addShoppingItems(recipe.ingredients, recipe.title)
                _statusMessage.value = if (res.isSuccess) {
                    "${recipe.ingredients.size} ingredientes añadidos a tu lista."
                } else {
                    "Error al agregar ingredientes."
                }
            } else {
                val mapped = recipe.ingredients.map {
                    ShoppingItem(
                        id = UUID.randomUUID().toString(),
                        userId = "guest_local",
                        name = it.name,
                        quantity = it.quantity,
                        category = it.category,
                        checked = false,
                        recipeName = recipe.title
                    )
                }
                localGuestStore.update { snap -> snap.copy(shoppingItems = snap.shoppingItems + mapped) }
                _statusMessage.value = "${recipe.ingredients.size} ingredientes añadidos localmente."
            }
        }
    }

    fun addCustomIngredientsToShopping(ingredients: List<String>, recipeTitle: String) {
        viewModelScope.launch {
            val mapped = ingredients.map { raw ->
                RecipeIngredient(name = raw, quantity = "Al gusto", category = "OTROS")
            }
            if (currentUserId != null) {
                val res = repository.addShoppingItems(mapped, recipeTitle)
                _statusMessage.value = if (res.isSuccess) {
                    "Ingredientes añadidos a tu lista de compras."
                } else {
                    "No se pudieron agregar los ingredientes."
                }
            } else {
                val items = mapped.map {
                    ShoppingItem(
                        id = UUID.randomUUID().toString(),
                        userId = "guest_local",
                        name = it.name,
                        quantity = it.quantity,
                        category = it.category,
                        checked = false,
                        recipeName = recipeTitle
                    )
                }
                localGuestStore.update { snap -> snap.copy(shoppingItems = snap.shoppingItems + items) }
                _statusMessage.value = "Ingredientes añadidos a tu lista local."
            }
        }
    }

    fun addManualShoppingItem(name: String, quantity: String, category: String) {
        viewModelScope.launch {
            if (currentUserId != null) {
                val res = repository.addShoppingItems(
                    listOf(RecipeIngredient(name = name, quantity = quantity, category = category)),
                    recipeName = null
                )
                if (res.isFailure) _statusMessage.value = "Error al añadir producto."
            } else {
                val item = ShoppingItem(
                    id = UUID.randomUUID().toString(),
                    userId = "guest_local",
                    name = name,
                    quantity = quantity,
                    category = category,
                    checked = false
                )
                localGuestStore.update { snap -> snap.copy(shoppingItems = snap.shoppingItems + item) }
            }
        }
    }

    fun toggleShoppingItem(item: ShoppingItem) {
        viewModelScope.launch {
            if (currentUserId != null) {
                repository.toggleShoppingItem(item.id, !item.checked)
            } else {
                localGuestStore.update { snap ->
                    snap.copy(
                        shoppingItems = snap.shoppingItems.map {
                            if (it.id == item.id) it.copy(checked = !item.checked) else it
                        }
                    )
                }
            }
        }
    }

    fun deleteShoppingItem(itemId: String) {
        viewModelScope.launch {
            if (currentUserId != null) {
                repository.deleteShoppingItem(itemId)
            } else {
                localGuestStore.update { snap ->
                    snap.copy(shoppingItems = snap.shoppingItems.filterNot { it.id == itemId })
                }
            }
        }
    }

    fun clearCheckedShoppingItems(items: List<ShoppingItem>) {
        viewModelScope.launch {
            if (currentUserId != null) {
                val res = repository.clearCheckedShoppingItems(items)
                if (res.isSuccess) _statusMessage.value = "Lista limpiada."
            } else {
                localGuestStore.update { snap ->
                    snap.copy(shoppingItems = snap.shoppingItems.filterNot { it.checked })
                }
                _statusMessage.value = "Lista limpiada."
            }
        }
    }

    fun completePhysioSession(
        protocol: PhysioProtocol,
        durationMinutes: Int,
        painBefore: Int,
        painAfter: Int
    ) {
        viewModelScope.launch {
            val log = RehabLog(
                id = UUID.randomUUID().toString(),
                userId = currentUserId ?: "guest_local",
                protocolId = protocol.id,
                protocolTitle = protocol.title,
                conditionCategory = protocol.conditionCategory,
                durationMinutes = durationMinutes,
                painBefore = painBefore,
                painAfter = painAfter,
                dateKey = VitaliaRepository.todayDateKey()
            )
            if (currentUserId != null) {
                val res = repository.addRehabLog(log)
                if (res.isSuccess) repository.recordDailyStreakActivity()
                healthSyncManager.writePhysioWorkoutSession(protocol.title, durationMinutes)
                _statusMessage.value = if (res.isSuccess) {
                    "Sesión registrada: ${protocol.title}"
                } else {
                    "No se pudo guardar la sesión."
                }
            } else {
                localGuestStore.update { snap ->
                    val st = StreakCalculator.advanceOnActivity(snap.profile)
                    snap.copy(
                        profile = snap.profile.copy(
                            streakDays = st.streakDays,
                            longestStreakDays = st.longestStreakDays,
                            streakFreezeTokens = st.streakFreezeTokens,
                            lastActiveDateKey = st.lastActiveDateKey,
                            previousBrokenStreak = st.previousBrokenStreak
                        ),
                        rehabLogs = snap.rehabLogs + log
                    )
                }
                _statusMessage.value = "Sesión guardada localmente: ${protocol.title}"
                triggerGuestSavePrompt("tu sesión de fisioterapia")
            }
        }
    }

    fun saveUserProfile(
        displayName: String,
        goal: NutritionGoal,
        age: Int,
        weightKg: Double,
        heightCm: Double,
        gender: Gender,
        activityLevel: ActivityLevel,
        stepsTarget: Int
    ) {
        viewModelScope.launch {
            val targets = MetabolicCalculator.calculateTargets(
                age = age,
                weightKg = weightKg,
                heightCm = heightCm,
                gender = gender,
                activityLevel = activityLevel,
                goal = goal
            )
            if (currentUserId != null) {
                val updated = UserProfile(
                    userId = currentUserId,
                    displayName = displayName,
                    goalType = goal.name,
                    age = age,
                    weightKg = weightKg,
                    heightCm = heightCm,
                    gender = gender.name,
                    activityLevel = activityLevel.name,
                    dailyCalorieTarget = targets.calories,
                    proteinTargetG = targets.proteinG,
                    carbsTargetG = targets.carbsG,
                    fatTargetG = targets.fatG,
                    waterTargetMl = targets.waterMl,
                    stepsTarget = stepsTarget.coerceIn(1000, 50000)
                )
                val res = repository.saveProfile(updated)
                _statusMessage.value = if (res.isSuccess) {
                    "Metas recalculadas: ${targets.calories} kcal/día"
                } else {
                    "Error al guardar tu perfil."
                }
            } else {
                localGuestStore.update { snap ->
                    snap.copy(
                        profile = snap.profile.copy(
                            displayName = displayName.ifBlank { "Invitado Vitalia" },
                            goalType = goal.name,
                            age = age,
                            weightKg = weightKg,
                            heightCm = heightCm,
                            gender = gender.name,
                            activityLevel = activityLevel.name,
                            dailyCalorieTarget = targets.calories,
                            proteinTargetG = targets.proteinG,
                            carbsTargetG = targets.carbsG,
                            fatTargetG = targets.fatG,
                            waterTargetMl = targets.waterMl,
                            stepsTarget = stepsTarget.coerceIn(1000, 50000)
                        )
                    )
                }
                _statusMessage.value = "Metas actualizadas localmente: ${targets.calories} kcal/día"
                triggerGuestSavePrompt("tu perfil metabólico")
            }
        }
    }

    fun updateCoachConfiguration(
        settings: CoachPersonaSettings,
        caloriesTarget: Int? = null,
        waterTargetMl: Int? = null,
        proteinTargetG: Int? = null,
        carbsTargetG: Int? = null,
        fatTargetG: Int? = null
    ) {
        viewModelScope.launch {
            preferencesRepository.updateCoachPersona(settings)
            val currentProfile = (dashboardState.value as? UiState.Success)?.data?.profile
            if (currentProfile != null && (caloriesTarget != null || waterTargetMl != null || proteinTargetG != null || carbsTargetG != null || fatTargetG != null)) {
                val safeCal = (caloriesTarget ?: currentProfile.dailyCalorieTarget).coerceIn(800, 8000)
                val safeWater = (waterTargetMl ?: currentProfile.waterTargetMl).coerceIn(500, 8000)
                val safeProt = (proteinTargetG ?: currentProfile.proteinTargetG).coerceIn(20, 500)
                val safeCarbs = (carbsTargetG ?: currentProfile.carbsTargetG).coerceIn(20, 800)
                val safeFat = (fatTargetG ?: currentProfile.fatTargetG).coerceIn(15, 300)

                val changed = safeCal != currentProfile.dailyCalorieTarget ||
                    safeWater != currentProfile.waterTargetMl ||
                    safeProt != currentProfile.proteinTargetG ||
                    safeCarbs != currentProfile.carbsTargetG ||
                    safeFat != currentProfile.fatTargetG

                if (changed) {
                    val updatedProfile = currentProfile.copy(
                        dailyCalorieTarget = safeCal,
                        waterTargetMl = safeWater,
                        proteinTargetG = safeProt,
                        carbsTargetG = safeCarbs,
                        fatTargetG = safeFat
                    )
                    if (currentUserId != null) {
                        repository.saveProfile(updatedProfile)
                    } else {
                        localGuestStore.update { snap -> snap.copy(profile = updatedProfile) }
                    }
                }
            }
            _statusMessage.value = "Instrucciones del Coach guardadas (${settings.style.label})."
        }
    }

    fun resetCoachConversation() {
        chatHistory.clear()
        val dash = (dashboardState.value as? UiState.Success)?.data
        val styleLabel = preferencesState.value.coachPersona.style.label
        val greeting = if (dash != null) {
            val p = dash.profile
            "¡Listo! Nueva conversación iniciada con estilo \"$styleLabel\" y tus metas (${p.dailyCalorieTarget} kcal · ${p.waterTargetMl} ml · ${p.proteinTargetG}g P / ${p.carbsTargetG}g C / ${p.fatTargetG}g G). ¿En qué te ayudo ahora?"
        } else {
            "¡Listo! Nueva conversación iniciada con tu estilo \"$styleLabel\". ¿Cómo te sientes hoy?"
        }
        _coachMessages.value = listOf(
            CoachChatMessage(
                id = "welcome_${System.currentTimeMillis()}",
                isUser = false,
                text = greeting
            )
        )
        _coachStreamState.value = UiState.Success("")
    }

    fun shareTodayProgressWithCoach(): Boolean {
        val currentDash = (dashboardState.value as? UiState.Success)?.data
        if (currentDash == null) {
            _statusMessage.value = "Cargando tus datos de hoy..."
            return false
        }
        val hasWater = currentDash.todayWaterMl > 0
        val latestGlucose = currentDash.latestTodayGlucose
        if (!hasWater && latestGlucose == null) {
            val tipMsg = CoachChatMessage(
                id = "tip_no_data_${System.currentTimeMillis()}",
                isUser = false,
                text = "Aún no registras agua ni glucosa hoy en Inicio. Suma tu primer vaso (+250 ml) o guarda una lectura en + Glucosa y aquí analizamos tus números paso a paso."
            )
            _coachMessages.value = _coachMessages.value + tipMsg
            _statusMessage.value = "Aún no hay agua o glucosa registrada hoy en Inicio."
            return false
        }

        val p = currentDash.profile
        val waterPart = "Hidratación de hoy: ${currentDash.todayWaterMl} / ${p.waterTargetMl} ml"
        val glucosePart = if (latestGlucose != null) {
            val notePart = latestGlucose.note.takeIf { it.isNotBlank() }?.let { " (nota: $it)" }.orEmpty()
            "Última glucosa registrada hoy: ${latestGlucose.valueMgDl} mg/dL · Momento: ${latestGlucose.resolvedMoment().label} · Hora: ${latestGlucose.timeLabel}$notePart"
        } else {
            "Glucosa: aún sin registro hoy"
        }
        val nutritionPart = if (currentDash.todayCalories > 0) {
            "\n- Nutrición de hoy: ${currentDash.todayCalories} / ${p.dailyCalorieTarget} kcal · Proteína ${currentDash.todayProteinG}g · Carbs ${currentDash.todayCarbsG}g · Grasas ${currentDash.todayFatG}g"
        } else {
            ""
        }

        val autoMessage = """
            Comparto mi progreso de hoy:
            - $waterPart
            - $glucosePart$nutritionPart
            ¿Cómo ves mi avance hoy y qué paso sencillo me sugieres ahora?
        """.trimIndent()

        sendCoachMessage(autoMessage)
        return true
    }

    fun sendCoachMessage(userInput: String) {
        val trimmed = userInput.trim()
        if (trimmed.isEmpty()) return

        val currentDash = (dashboardState.value as? UiState.Success)?.data
        val activeProfile = currentDash?.profile ?: UserProfile()
        val activePersona = preferencesState.value.coachPersona
        val systemInstructionText = CoachInstructionBuilder.buildSystemInstruction(
            profile = activeProfile,
            settings = activePersona
        )

        val contextBanner = if (currentDash != null) {
            val p = currentDash.profile
            val recentRehab = currentDash.rehabLogs.firstOrNull()?.protocolTitle?.let { ", Última fisio=$it" }.orEmpty()
            val glucoseCtx = currentDash.latestTodayGlucose?.let {
                ", Última glucosa=${it.valueMgDl} mg/dL (${it.resolvedMoment().label}, ${it.timeLabel})"
            }.orEmpty()
            "[Estado actual de hoy: Meta=${p.resolvedGoal().label}, Calorías=${currentDash.todayCalories}/${p.dailyCalorieTarget} kcal, Proteína=${currentDash.todayProteinG}/${p.proteinTargetG}g, Carbs=${currentDash.todayCarbsG}/${p.carbsTargetG}g, Grasas=${currentDash.todayFatG}/${p.fatTargetG}g, Agua=${currentDash.todayWaterMl}/${p.waterTargetMl}ml, Pasos=${currentDash.todaySteps}/${p.stepsTarget}, Racha=${currentDash.streakStatus.currentStreak} días$glucoseCtx$recentRehab]\n"
        } else {
            ""
        }

        val userMsgId = "u_${System.currentTimeMillis()}"
        val modelMsgId = "m_${System.currentTimeMillis() + 1}"
        _coachMessages.value = _coachMessages.value +
            CoachChatMessage(userMsgId, isUser = true, text = trimmed) +
            CoachChatMessage(modelMsgId, isUser = false, text = "")
        _coachStreamState.value = UiState.Loading

        viewModelScope.launch {
            try {
                val promptWithContext = contextBanner + trimmed
                val reply = aiRepository.streamCoachReply(
                    history = chatHistory.toList(),
                    userPrompt = promptWithContext,
                    systemInstructionText = systemInstructionText
                ) { partial ->
                    _coachStreamState.value = UiState.Success(partial)
                    _coachMessages.value = _coachMessages.value.map { msg ->
                        if (msg.id == modelMsgId) msg.copy(text = partial) else msg
                    }
                }
                if (reply.isNotBlank()) {
                    chatHistory.add(content("user") { text(promptWithContext) })
                    chatHistory.add(content("model") { text(reply) })
                    _coachStreamState.value = UiState.Success(reply)
                } else {
                    _coachStreamState.value = UiState.Error("El asistente no generó texto.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Coach stream timed out", e)
                _coachMessages.value = _coachMessages.value.filterNot { it.id == modelMsgId && it.text.isEmpty() }
                _coachStreamState.value = UiState.Error("Tiempo de espera agotado. Intenta de nuevo.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Coach stream failed", e)
                _coachMessages.value = _coachMessages.value.filterNot { it.id == modelMsgId && it.text.isEmpty() }
                _coachStreamState.value = UiState.Error(e.localizedMessage ?: "No se pudo conectar con Vitalia Coach.")
            }
        }
    }

    fun generateAiRecipe(goal: NutritionGoal, mealSlot: MealSlot, preferences: String) {
        val currentDash = (dashboardState.value as? UiState.Success)?.data
        val targetDaily = currentDash?.profile?.dailyCalorieTarget ?: 1900
        val mealBudget = when (mealSlot) {
            MealSlot.DESAYUNO -> (targetDaily * 0.25).toInt()
            MealSlot.ALMUERZO -> (targetDaily * 0.35).toInt()
            MealSlot.CENA -> (targetDaily * 0.25).toInt()
            MealSlot.SNACK -> (targetDaily * 0.15).toInt()
        }

        _aiRecipeState.value = UiState.Loading
        viewModelScope.launch {
            try {
                val generated = aiRepository.generateStructuredRecipe(
                    goal = goal,
                    mealSlot = mealSlot,
                    preferences = preferences,
                    calorieBudget = mealBudget
                )
                _aiRecipeState.value = UiState.Success(generated)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI recipe timed out", e)
                _aiRecipeState.value = UiState.Error("La generación tardó demasiado. Intenta de nuevo.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI recipe generation failed", e)
                _aiRecipeState.value = UiState.Error(e.localizedMessage ?: "Error al generar la receta con IA.")
            }
        }
    }

    fun saveGeneratedAiRecipe(data: GeneratedRecipeData, goal: NutritionGoal) {
        viewModelScope.launch {
            val recipe = CustomRecipe(
                id = UUID.randomUUID().toString(),
                userId = currentUserId ?: "guest_local",
                title = data.title,
                goalCategory = goal.name,
                prepMinutes = data.prepMinutes,
                calories = data.calories,
                proteinG = data.proteinG,
                carbsG = data.carbsG,
                fatG = data.fatG,
                fiberG = data.fiberG,
                glycemicNote = data.glycemicNote,
                ingredients = data.ingredients,
                steps = data.steps
            )
            if (currentUserId != null) {
                val res = repository.saveCustomRecipe(recipe)
                _statusMessage.value = if (res.isSuccess) {
                    "Receta guardada en 'Mis IA'"
                } else {
                    "No se pudo guardar la receta."
                }
            } else {
                localGuestStore.update { snap ->
                    snap.copy(customRecipes = snap.customRecipes + recipe)
                }
                _statusMessage.value = "Receta guardada localmente en 'Mis IA'"
                triggerGuestSavePrompt("tu receta IA")
            }
        }
    }

    fun clearAiRecipeState() {
        _aiRecipeState.value = null
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun updateWaterReminder(enabled: Boolean, intervalHours: Int) {
        viewModelScope.launch {
            preferencesRepository.updateWaterReminder(enabled, intervalHours)
            _statusMessage.value = if (enabled) {
                "Recordatorio de agua cada $intervalHours h activado"
            } else {
                "Recordatorio de agua desactivado"
            }
        }
    }

    fun updateWorkoutReminder(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            preferencesRepository.updateWorkoutReminder(enabled, hour, minute)
            val hh = hour.toString().padStart(2, '0')
            val mm = minute.toString().padStart(2, '0')
            _statusMessage.value = if (enabled) {
                "Entreno/Fisioterapia programado a las $hh:$mm"
            } else {
                "Recordatorio de entreno desactivado"
            }
        }
    }

    fun triggerSmartNotificationTest(context: Context, isWater: Boolean) {
        val currentDash = (dashboardState.value as? UiState.Success)?.data
        val remaining = if (currentDash != null) {
            (currentDash.profile.waterTargetMl - currentDash.todayWaterMl).coerceAtLeast(0)
        } else 1200
        val goalLabel = currentDash?.profile?.resolvedGoal()?.shortLabel ?: "Vitalia"
        SmartReminderScheduler.postNotificationNow(
            context = context,
            type = if (isWater) ReminderWorker.TYPE_WATER else ReminderWorker.TYPE_WORKOUT,
            remainingWaterMl = remaining,
            goalLabel = goalLabel
        )
    }

    fun selectRecapYear(year: Int) {
        _selectedRecapYear.value = year
        _recapAiInsight.value = null
    }

    fun generateRecapInsight() {
        val currentDash = (dashboardState.value as? UiState.Success)?.data ?: return
        _recapAiInsight.value = UiState.Loading
        viewModelScope.launch {
            try {
                val insight = aiRepository.generateAnnualRecapInsight(
                    userName = currentDash.profile.displayName,
                    goal = currentDash.profile.resolvedGoal(),
                    recap = currentDash.annualRecap
                )
                _recapAiInsight.value = if (insight.isNotBlank()) {
                    UiState.Success(insight)
                } else {
                    UiState.Error("No se pudo generar el resumen IA.")
                }
            } catch (e: TimeoutCancellationException) {
                _recapAiInsight.value = UiState.Error("Tiempo de espera agotado al generar el resumen.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Recap AI insight failed", e)
                _recapAiInsight.value = UiState.Error(e.localizedMessage ?: "Error al generar tu resumen anual IA.")
            }
        }
    }

    fun showStatusMessage(message: String) {
        _statusMessage.value = message
    }

    private data class CombinedPartA(
        val profile: UserProfile?,
        val meals: List<MealLog>,
        val dailyLogs: List<DailyLog>,
        val shopping: List<ShoppingItem>,
        val customRecipes: List<CustomRecipe>
    )

    private data class CombinedPartB(
        val rehabLogs: List<RehabLog>,
        val achievements: List<AchievementRecord>,
        val glucoseLogs: List<GlucoseLog>,
        val health: HealthSyncSnapshot,
        val selectedYear: Int
    )

    private companion object {
        const val TAG = "VitaliaViewModel"
    }
}

package com.example

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.HabitRepository
import com.example.data.LOCAL_OFFLINE_USER_ID
import com.example.model.DateUtils
import com.example.model.HabitFilter
import com.example.model.HabitLogState
import com.example.model.MoodCorrelationCalculator
import com.example.model.StreakCalculator
import com.example.model.UserSettings
import com.example.notification.HabitNotificationHelper
import com.example.ui.HabitViewModel
import com.example.ui.UiState
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.FirstTimeHabitDraft
import com.example.ui.components.AnalyticsVisualSwitcherCard
import com.example.ui.components.BottomDockBar
import com.example.ui.components.ConfirmDialogModal
import com.example.ui.components.CreateHabitModal
import com.example.ui.components.DailyGoalsFilterHeader
import com.example.ui.components.DailyMoodEnergyPill
import com.example.ui.components.EmptyHabitsCard
import com.example.ui.components.EvoHeaderBar
import com.example.ui.components.FxEngineState
import com.example.ui.components.FxParticleOverlay
import com.example.ui.components.GoalTimerNotificationModal
import com.example.ui.components.HabitCardItem
import com.example.ui.components.HeroSummaryCard
import com.example.ui.components.ImportJsonDialogModal
import com.example.ui.components.NeuCard
import com.example.ui.components.OfflineSyncCenterModal
import com.example.ui.components.ProgressVisualShareHelper
import com.example.ui.components.SettingsModal
import com.example.ui.components.WeekLogSelectorStrip
import com.example.ui.performance.DisplayRefreshRateOptimizer
import com.example.ui.performance.computeAdaptiveDeviceSpec
import com.example.ui.performance.rememberDisplayPerformanceInfo
import com.example.ui.theme.EvoHabitTheme
import com.example.ui.theme.LocalEvoPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        DisplayRefreshRateOptimizer.enablePeakRefreshRate(this)
        HabitNotificationHelper.ensureChannelCreated(this)
        setContent {
            AppNavigation()
        }
    }

    override fun onResume() {
        super.onResume()
        DisplayRefreshRateOptimizer.enablePeakRefreshRate(this)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            DisplayRefreshRateOptimizer.enablePeakRefreshRate(this)
        }
    }
}

@Composable
fun AppNavigation() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember(context) {
        context.applicationContext.getSharedPreferences("evo_habit_offline_store", Context.MODE_PRIVATE)
    }
    var isFirstTimeSetupDone by remember {
        mutableStateOf(prefs.getBoolean("first_time_habit_setup_completed_v4", false))
    }
    var setupSessionCounter by remember { mutableStateOf(0) }

    if (!isFirstTimeSetupDone) {
        AuthScreen(
            onCompleteFirstTimeSetup = { drafts: List<FirstTimeHabitDraft> ->
                scope.launch {
                    if (drafts.isNotEmpty()) {
                        val repo = HabitRepository(context = context.applicationContext)
                        drafts.forEachIndexed { idx, draft ->
                            repo.createHabit(
                                userId = LOCAL_OFFLINE_USER_ID,
                                title = draft.title,
                                subtitle = draft.subtitle,
                                icon = draft.icon,
                                color = draft.colorHex,
                                sortOrder = idx.toLong(),
                                timerMinutes = draft.timerMinutes,
                                reminderEnabled = draft.reminderEnabled,
                                reminderHour = draft.reminderHour,
                                reminderMinute = draft.reminderMinute
                            )
                        }
                    }
                    prefs.edit()
                        .putBoolean("offline_session_active", true)
                        .putBoolean("first_time_habit_setup_completed_v4", true)
                        .apply()
                    setupSessionCounter += 1
                    isFirstTimeSetupDone = true
                }
            },
            onContinueOfflineSync = {
                prefs.edit()
                    .putBoolean("offline_session_active", true)
                    .putBoolean("first_time_habit_setup_completed_v4", true)
                    .apply()
                setupSessionCounter += 1
                isFirstTimeSetupDone = true
            }
        )
    } else {
        key(LOCAL_OFFLINE_USER_ID, setupSessionCounter) {
            EvoHabitAuthenticatedApp(
                currentUserId = LOCAL_OFFLINE_USER_ID,
                onReopenFirstTimeSetup = {
                    isFirstTimeSetupDone = false
                }
            )
        }
    }
}

@Composable
fun EvoHabitAuthenticatedApp(
    currentUserId: String = LOCAL_OFFLINE_USER_ID,
    onReopenFirstTimeSetup: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val viewModel: HabitViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                HabitViewModel(
                    HabitRepository(context = app.applicationContext),
                    currentUserId
                )
            }
        }
    )

    val dashboardState by viewModel.uiState.collectAsStateWithLifecycle()
    val habitsState by viewModel.habitsState.collectAsStateWithLifecycle()
    val settingsState by viewModel.settingsState.collectAsStateWithLifecycle()

    val settings = (settingsState as? UiState.Success)?.data ?: UserSettings(userId = currentUserId)
    val syncSnapshot = (habitsState as? UiState.Success)?.data
    val habits = syncSnapshot?.habits ?: emptyList()
    val dailyMoods = syncSnapshot?.dailyMoods ?: emptyMap()
    val lastSyncedLabel = syncSnapshot?.lastSyncedLabel ?: "Just now"

    val fxState = remember { FxEngineState() }
    var heroOffset by remember { mutableStateOf(Offset.Zero) }
    var heroSize by remember { mutableStateOf(Size.Zero) }

    // Notification Permission Launcher (Android 13+)
    var pendingTestNotification by remember { mutableStateOf(false) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            HabitNotificationHelper.scheduleDailyReminder(
                context = context,
                enabled = true,
                hourOfDay = settings.reminderHour.toInt(),
                minute = settings.reminderMinute.toInt()
            )
            if (pendingTestNotification) {
                pendingTestNotification = false
                HabitNotificationHelper.sendHabitReminderNotification(context)
                viewModel.showToast("Test reminder notification sent!", "fa-bell", "#00b894")
            }
        } else {
            pendingTestNotification = false
            viewModel.showToast("Notification permission denied", "fa-triangle-exclamation", "#ff7675")
        }
    }

    LaunchedEffect(settings.notificationsEnabled, settings.reminderHour, settings.reminderMinute) {
        if (settings.notificationsEnabled && HabitNotificationHelper.hasNotificationPermission(context)) {
            HabitNotificationHelper.scheduleDailyReminder(
                context = context,
                enabled = true,
                hourOfDay = settings.reminderHour.toInt(),
                minute = settings.reminderMinute.toInt()
            )
        }
    }

    val weekDays = remember { DateUtils.getCurrentWeekDays() }
    val overallStreak = remember(habits) { StreakCalculator.calculateOverallStreak(habits) }
    val moodReport = remember(habits, dailyMoods) {
        MoodCorrelationCalculator.analyze(habits, dailyMoods)
    }
    val filteredHabits = remember(habits, dashboardState.selectedDateKey, dashboardState.filter) {
        habits.filter { h ->
            val st = h.statusOn(dashboardState.selectedDateKey)
            when (dashboardState.filter) {
                HabitFilter.ALL -> true
                HabitFilter.PENDING -> st == HabitLogState.NONE
                HabitFilter.DONE -> st != HabitLogState.NONE
            }
        }
    }
    val allDoneForDay = remember(habits, dashboardState.selectedDateKey) {
        habits.isNotEmpty() && habits.all { it.isCompletedOn(dashboardState.selectedDateKey) }
    }

    fun triggerHeroCelebration() {
        if (heroSize.width <= 0f) return
        val colors = listOf("#6c5ce7", "#00b894", "#ff7675", "#fdcb6e", "#0984e3", "#fd79a8")
        scope.launch {
            for (b in 0 until 4) {
                val bx = heroOffset.x + heroSize.width * (0.18f + b * 0.21f)
                val by = heroOffset.y + heroSize.height * 0.45f
                fxState.spawnBurst(bx, by, colors[b % colors.size], 18)
                delay(95L)
            }
        }
    }

    fun handleToggleGoalTimer(habit: com.example.model.Habit) {
        viewModel.toggleGoalTimer(habit) { isNowRunning, remainingFormatted ->
            if (isNowRunning) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !HabitNotificationHelper.hasNotificationPermission(context)
                ) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    HabitNotificationHelper.sendGoalTimerStartedNotification(
                        context = context,
                        habit = habit,
                        remainingFormatted = remainingFormatted
                    )
                }
            } else {
                HabitNotificationHelper.cancelGoalTimerNotification(context, habit.id)
            }
        }
    }

    // Fire goal timer completion notification & celebration when any goal timer reaches 00:00
    LaunchedEffect(dashboardState.lastCompletedTimerEvent) {
        val completedEvent = dashboardState.lastCompletedTimerEvent ?: return@LaunchedEffect
        HabitNotificationHelper.cancelGoalTimerNotification(context, completedEvent.habitId)
        HabitNotificationHelper.sendGoalTimerFinishedNotification(
            context = context,
            habitTitle = completedEvent.habitTitle,
            habitId = completedEvent.habitId,
            timerMinutes = completedEvent.timerMinutes
        )
        triggerHeroCelebration()
    }

    EvoHabitTheme(themeMode = settings.theme) {
        val palette = LocalEvoPalette.current

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bgMain)
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
                contentAlignment = Alignment.TopCenter
            ) {
                val adaptiveSpec = remember(maxWidth, maxHeight) {
                    computeAdaptiveDeviceSpec(
                        maxWidth = maxWidth,
                        maxHeight = maxHeight
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = if (adaptiveSpec.isTwoPaneLayout) 1240.dp else 560.dp)
                ) {
                    EvoHeaderBar(
                        isSyncingNow = dashboardState.isSyncingNow,
                        horizontalPadding = adaptiveSpec.horizontalPadding,
                        onSyncClick = { viewModel.openOfflineSyncModal() },
                        onOpenSettings = { viewModel.openSettingsModal() }
                    )

                    if (adaptiveSpec.isTwoPaneLayout) {
                        // Canonical Two-Pane Dashboard for Foldables, Tablets & Landscape Smartphones
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(horizontal = adaptiveSpec.horizontalPadding),
                            horizontalArrangement = Arrangement.spacedBy(adaptiveSpec.cardSpacing)
                        ) {
                            // Left Pane: Hero Ring + Week Log Selector + Weekly Streak Bar Chart
                            LazyColumn(
                                modifier = Modifier
                                    .weight(adaptiveSpec.leftPaneWeight)
                                    .fillMaxHeight(),
                                contentPadding = PaddingValues(
                                    top = 6.dp,
                                    bottom = adaptiveSpec.bottomContentPadding
                                ),
                                verticalArrangement = Arrangement.spacedBy(adaptiveSpec.cardSpacing)
                            ) {
                                item(key = "daily_mood_pill", contentType = "mood_pill") {
                                    DailyMoodEnergyPill(
                                        selectedDateKey = dashboardState.selectedDateKey,
                                        selectedMoodScore = dailyMoods[dashboardState.selectedDateKey],
                                        moodReport = moodReport,
                                        onSelectMood = { viewModel.setDailyMood(it) },
                                        onOpenInsights = { viewModel.openSettingsModal(initialTab = 1) }
                                    )
                                }

                                item(key = "hero_summary", contentType = "hero") {
                                    HeroSummaryCard(
                                        habits = habits,
                                        selectedDateKey = dashboardState.selectedDateKey,
                                        overallStreak = overallStreak,
                                        celebrateTrigger = dashboardState.celebrateRingTrigger,
                                        onSelectToday = { viewModel.selectToday() },
                                        onCardPositioned = { offset, size ->
                                            heroOffset = offset
                                            heroSize = size
                                        },
                                        ringSize = adaptiveSpec.heroRingSize
                                    )
                                }

                                item(key = "week_selector", contentType = "week_strip") {
                                    WeekLogSelectorStrip(
                                        weekDays = weekDays,
                                        habits = habits,
                                        selectedDateKey = dashboardState.selectedDateKey,
                                        onSelectDateKey = { viewModel.selectDateKey(it) }
                                    )
                                }

                                item(key = "analytics_switcher", contentType = "analytics_switcher") {
                                    AnalyticsVisualSwitcherCard(
                                        viewMode = dashboardState.analyticsViewMode,
                                        weekDays = weekDays,
                                        habits = habits,
                                        dailyMoods = dailyMoods,
                                        selectedDateKey = dashboardState.selectedDateKey,
                                        moodReport = moodReport,
                                        onSelectViewMode = { viewModel.setAnalyticsViewMode(it) },
                                        onSelectDateKey = { viewModel.selectDateKey(it) },
                                        onShareVisual = {
                                            val shared = ProgressVisualShareHelper.shareAnalyticsVisual(
                                                context = context,
                                                viewMode = dashboardState.analyticsViewMode,
                                                palette = palette,
                                                habits = habits,
                                                dailyMoods = dailyMoods,
                                                weekDays = weekDays,
                                                overallStreak = overallStreak
                                            )
                                            if (!shared) {
                                                viewModel.showToast("Unable to share visual right now", "fa-triangle-exclamation", "#ff7675")
                                            }
                                        },
                                        onOpenMoodInsights = { viewModel.openSettingsModal(initialTab = 1) }
                                    )
                                }
                            }

                            // Right Pane: Daily Goals Filter & Adaptive Habit Cards Grid
                            LazyColumn(
                                modifier = Modifier
                                    .weight(adaptiveSpec.rightPaneWeight)
                                    .fillMaxHeight(),
                                contentPadding = PaddingValues(
                                    top = 6.dp,
                                    bottom = adaptiveSpec.bottomContentPadding
                                ),
                                verticalArrangement = Arrangement.spacedBy(adaptiveSpec.cardSpacing)
                            ) {
                                item(key = "daily_goals_header", contentType = "filter_header") {
                                    DailyGoalsFilterHeader(
                                        totalCount = habits.size,
                                        activeFilter = dashboardState.filter,
                                        onSelectFilter = { viewModel.setFilter(it) }
                                    )
                                }

                                when (val hState = habitsState) {
                                    is UiState.Loading -> {
                                        item(key = "loading_indicator", contentType = "loading") {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 32.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                CircularProgressIndicator(color = palette.accentPrimary)
                                            }
                                        }
                                    }
                                    is UiState.Error -> {
                                        item(key = "error_card", contentType = "error") {
                                            NeuCard(modifier = Modifier.fillMaxWidth()) {
                                                Text(
                                                    text = hState.message,
                                                    color = palette.accentFlame,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                    is UiState.Success -> {
                                        if (habits.isEmpty() || filteredHabits.isEmpty()) {
                                            item(key = "empty_habits", contentType = "empty") {
                                                EmptyHabitsCard(
                                                    isEmptyAll = habits.isEmpty(),
                                                    activeFilter = dashboardState.filter,
                                                    onAddFirstHabit = { viewModel.openCreateHabitModal() },
                                                    onResetFilter = { viewModel.setFilter(HabitFilter.ALL) }
                                                )
                                            }
                                        } else if (adaptiveSpec.habitColumns == 2) {
                                            val rows = filteredHabits.chunked(2)
                                            itemsIndexed(
                                                items = rows,
                                                key = { rowIdx, pair -> "grid_row_${rowIdx}_${pair.first().id}" },
                                                contentType = { _, _ -> "habit_grid_row" }
                                            ) { rowIdx, pair ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                ) {
                                                    pair.forEachIndexed { colIdx, habit ->
                                                        val itemIndex = rowIdx * 2 + colIdx
                                                        val isJustToggled = dashboardState.lastToggledHabitId == habit.id
                                                        val isJustCompleted = isJustToggled && dashboardState.lastToggledCompleted
                                                        HabitCardItem(
                                                            habit = habit,
                                                            index = itemIndex,
                                                            selectedDateKey = dashboardState.selectedDateKey,
                                                            weekDays = weekDays,
                                                            manageMode = dashboardState.manageMode,
                                                            isJustToggled = isJustToggled,
                                                            isJustCompleted = isJustCompleted,
                                                            staggerKey = dashboardState.staggerKey,
                                                            goalTimerState = dashboardState.activeTimers[habit.id],
                                                            onCycleHabitState = { h, isLongPress, burstPos ->
                                                                viewModel.cycleHabitState(h, isLongPress) { newState, newStreak, allDoneNow ->
                                                                    when (newState) {
                                                                        HabitLogState.DONE -> {
                                                                            fxState.spawnBurst(burstPos.x, burstPos.y, h.color, 20)
                                                                            fxState.spawnFloatingBadge(
                                                                                burstPos.x,
                                                                                burstPos.y - 24f,
                                                                                "+1 (${newStreak}d)",
                                                                                h.color
                                                                            )
                                                                        }
                                                                        HabitLogState.PARTIAL -> {
                                                                            fxState.spawnBurst(burstPos.x, burstPos.y, "#F59E0B", 12)
                                                                            fxState.spawnFloatingBadge(
                                                                                burstPos.x,
                                                                                burstPos.y - 24f,
                                                                                "50% (${newStreak}d)",
                                                                                "#F59E0B"
                                                                            )
                                                                        }
                                                                        HabitLogState.SKIP -> {
                                                                            fxState.spawnFloatingBadge(
                                                                                burstPos.x,
                                                                                burstPos.y - 24f,
                                                                                "Rest Safe",
                                                                                "#636E72"
                                                                            )
                                                                        }
                                                                        HabitLogState.NONE -> Unit
                                                                    }
                                                                    if (allDoneNow) {
                                                                        triggerHeroCelebration()
                                                                    }
                                                                }
                                                            },
                                                            onDeleteHabit = { viewModel.promptDeleteHabit(it) },
                                                            onToggleGoalTimer = { handleToggleGoalTimer(it) },
                                                            onOpenGoalTimerModal = { viewModel.openGoalTimerModal(it) },
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                    }
                                                    if (pair.size == 1) {
                                                        Spacer(modifier = Modifier.weight(1f))
                                                    }
                                                }
                                            }
                                        } else {
                                            itemsIndexed(
                                                items = filteredHabits,
                                                key = { _, habit -> habit.id },
                                                contentType = { _, _ -> "habit_row" }
                                            ) { idx, habit ->
                                                val isJustToggled = dashboardState.lastToggledHabitId == habit.id
                                                val isJustCompleted = isJustToggled && dashboardState.lastToggledCompleted
                                                HabitCardItem(
                                                    habit = habit,
                                                    index = idx,
                                                    selectedDateKey = dashboardState.selectedDateKey,
                                                    weekDays = weekDays,
                                                    manageMode = dashboardState.manageMode,
                                                    isJustToggled = isJustToggled,
                                                    isJustCompleted = isJustCompleted,
                                                    staggerKey = dashboardState.staggerKey,
                                                    goalTimerState = dashboardState.activeTimers[habit.id],
                                                    onCycleHabitState = { h, isLongPress, burstPos ->
                                                        viewModel.cycleHabitState(h, isLongPress) { newState, newStreak, allDoneNow ->
                                                            when (newState) {
                                                                HabitLogState.DONE -> {
                                                                    fxState.spawnBurst(burstPos.x, burstPos.y, h.color, 20)
                                                                    fxState.spawnFloatingBadge(
                                                                        burstPos.x,
                                                                        burstPos.y - 24f,
                                                                        "+1 (${newStreak}d)",
                                                                        h.color
                                                                    )
                                                                }
                                                                HabitLogState.PARTIAL -> {
                                                                    fxState.spawnBurst(burstPos.x, burstPos.y, "#F59E0B", 12)
                                                                    fxState.spawnFloatingBadge(
                                                                        burstPos.x,
                                                                        burstPos.y - 24f,
                                                                        "50% (${newStreak}d)",
                                                                        "#F59E0B"
                                                                    )
                                                                }
                                                                HabitLogState.SKIP -> {
                                                                    fxState.spawnFloatingBadge(
                                                                        burstPos.x,
                                                                        burstPos.y - 24f,
                                                                        "Rest Safe",
                                                                        "#636E72"
                                                                    )
                                                                }
                                                                HabitLogState.NONE -> Unit
                                                            }
                                                            if (allDoneNow) {
                                                                triggerHeroCelebration()
                                                            }
                                                        }
                                                    },
                                                    onDeleteHabit = { viewModel.promptDeleteHabit(it) },
                                                    onToggleGoalTimer = { handleToggleGoalTimer(it) },
                                                    onOpenGoalTimerModal = { viewModel.openGoalTimerModal(it) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Responsive Single-Pane Portrait Smartphone Layout (Compact Small & Standard)
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentPadding = PaddingValues(
                                start = adaptiveSpec.horizontalPadding,
                                end = adaptiveSpec.horizontalPadding,
                                top = 6.dp,
                                bottom = adaptiveSpec.bottomContentPadding
                            ),
                            verticalArrangement = Arrangement.spacedBy(adaptiveSpec.cardSpacing)
                        ) {
                            item(key = "daily_mood_pill", contentType = "mood_pill") {
                                DailyMoodEnergyPill(
                                    selectedDateKey = dashboardState.selectedDateKey,
                                    selectedMoodScore = dailyMoods[dashboardState.selectedDateKey],
                                    moodReport = moodReport,
                                    onSelectMood = { viewModel.setDailyMood(it) },
                                    onOpenInsights = { viewModel.openSettingsModal(initialTab = 1) }
                                )
                            }

                            item(key = "hero_summary", contentType = "hero") {
                                HeroSummaryCard(
                                    habits = habits,
                                    selectedDateKey = dashboardState.selectedDateKey,
                                    overallStreak = overallStreak,
                                    celebrateTrigger = dashboardState.celebrateRingTrigger,
                                    onSelectToday = { viewModel.selectToday() },
                                    onCardPositioned = { offset, size ->
                                        heroOffset = offset
                                        heroSize = size
                                    },
                                    ringSize = adaptiveSpec.heroRingSize
                                )
                            }

                            item(key = "week_selector", contentType = "week_strip") {
                                WeekLogSelectorStrip(
                                    weekDays = weekDays,
                                    habits = habits,
                                    selectedDateKey = dashboardState.selectedDateKey,
                                    onSelectDateKey = { viewModel.selectDateKey(it) }
                                )
                            }

                            item(key = "analytics_switcher", contentType = "analytics_switcher") {
                                AnalyticsVisualSwitcherCard(
                                    viewMode = dashboardState.analyticsViewMode,
                                    weekDays = weekDays,
                                    habits = habits,
                                    dailyMoods = dailyMoods,
                                    selectedDateKey = dashboardState.selectedDateKey,
                                    moodReport = moodReport,
                                    onSelectViewMode = { viewModel.setAnalyticsViewMode(it) },
                                    onSelectDateKey = { viewModel.selectDateKey(it) },
                                    onShareVisual = {
                                        val shared = ProgressVisualShareHelper.shareAnalyticsVisual(
                                            context = context,
                                            viewMode = dashboardState.analyticsViewMode,
                                            palette = palette,
                                            habits = habits,
                                            dailyMoods = dailyMoods,
                                            weekDays = weekDays,
                                            overallStreak = overallStreak
                                        )
                                        if (!shared) {
                                            viewModel.showToast("Unable to share visual right now", "fa-triangle-exclamation", "#ff7675")
                                        }
                                    },
                                    onOpenMoodInsights = { viewModel.openSettingsModal(initialTab = 1) }
                                )
                            }

                            item(key = "daily_goals_header", contentType = "filter_header") {
                                DailyGoalsFilterHeader(
                                    totalCount = habits.size,
                                    activeFilter = dashboardState.filter,
                                    onSelectFilter = { viewModel.setFilter(it) }
                                )
                            }

                            when (val hState = habitsState) {
                                is UiState.Loading -> {
                                    item(key = "loading_indicator", contentType = "loading") {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 32.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CircularProgressIndicator(color = palette.accentPrimary)
                                        }
                                    }
                                }
                                is UiState.Error -> {
                                    item(key = "error_card", contentType = "error") {
                                        NeuCard(modifier = Modifier.fillMaxWidth()) {
                                            Text(
                                                text = hState.message,
                                                color = palette.accentFlame,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                                is UiState.Success -> {
                                    if (habits.isEmpty() || filteredHabits.isEmpty()) {
                                        item(key = "empty_habits", contentType = "empty") {
                                            EmptyHabitsCard(
                                                isEmptyAll = habits.isEmpty(),
                                                activeFilter = dashboardState.filter,
                                                onAddFirstHabit = { viewModel.openCreateHabitModal() },
                                                onResetFilter = { viewModel.setFilter(HabitFilter.ALL) }
                                            )
                                        }
                                    } else if (adaptiveSpec.habitColumns == 2) {
                                        // 2-Column Bento Modular Grid
                                        val rows = filteredHabits.chunked(2)
                                        itemsIndexed(
                                            items = rows,
                                            key = { rowIdx, pair -> "bento_row_${rowIdx}_${pair.first().id}" },
                                            contentType = { _, _ -> "bento_row" }
                                        ) { rowIdx, pair ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                pair.forEachIndexed { colIdx, habit ->
                                                    val itemIndex = rowIdx * 2 + colIdx
                                                    val isJustToggled = dashboardState.lastToggledHabitId == habit.id
                                                    val isJustCompleted = isJustToggled && dashboardState.lastToggledCompleted
                                                    HabitCardItem(
                                                        habit = habit,
                                                        index = itemIndex,
                                                        selectedDateKey = dashboardState.selectedDateKey,
                                                        weekDays = weekDays,
                                                        manageMode = dashboardState.manageMode,
                                                        isJustToggled = isJustToggled,
                                                        isJustCompleted = isJustCompleted,
                                                        staggerKey = dashboardState.staggerKey,
                                                        goalTimerState = dashboardState.activeTimers[habit.id],
                                                        onCycleHabitState = { h, isLongPress, burstPos ->
                                                            viewModel.cycleHabitState(h, isLongPress) { newState, newStreak, allDoneNow ->
                                                                when (newState) {
                                                                    HabitLogState.DONE -> {
                                                                        fxState.spawnBurst(burstPos.x, burstPos.y, h.color, 20)
                                                                        fxState.spawnFloatingBadge(
                                                                            burstPos.x,
                                                                            burstPos.y - 24f,
                                                                            "+1 (${newStreak}d)",
                                                                            h.color
                                                                        )
                                                                    }
                                                                    HabitLogState.PARTIAL -> {
                                                                        fxState.spawnBurst(burstPos.x, burstPos.y, "#F59E0B", 12)
                                                                        fxState.spawnFloatingBadge(
                                                                            burstPos.x,
                                                                            burstPos.y - 24f,
                                                                            "50% (${newStreak}d)",
                                                                            "#F59E0B"
                                                                        )
                                                                    }
                                                                    HabitLogState.SKIP -> {
                                                                        fxState.spawnFloatingBadge(
                                                                            burstPos.x,
                                                                            burstPos.y - 24f,
                                                                            "Rest Safe",
                                                                            "#636E72"
                                                                        )
                                                                    }
                                                                    HabitLogState.NONE -> Unit
                                                                }
                                                                if (allDoneNow) {
                                                                    triggerHeroCelebration()
                                                                }
                                                            }
                                                        },
                                                        onDeleteHabit = { viewModel.promptDeleteHabit(it) },
                                                        onToggleGoalTimer = { handleToggleGoalTimer(it) },
                                                        onOpenGoalTimerModal = { viewModel.openGoalTimerModal(it) },
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                                if (pair.size == 1) {
                                                    Spacer(modifier = Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    } else {
                                        itemsIndexed(
                                            items = filteredHabits,
                                            key = { _, habit -> habit.id },
                                            contentType = { _, _ -> "habit_row" }
                                        ) { idx, habit ->
                                            val isJustToggled = dashboardState.lastToggledHabitId == habit.id
                                            val isJustCompleted = isJustToggled && dashboardState.lastToggledCompleted
                                            HabitCardItem(
                                                habit = habit,
                                                index = idx,
                                                selectedDateKey = dashboardState.selectedDateKey,
                                                weekDays = weekDays,
                                                manageMode = dashboardState.manageMode,
                                                isJustToggled = isJustToggled,
                                                isJustCompleted = isJustCompleted,
                                                staggerKey = dashboardState.staggerKey,
                                                goalTimerState = dashboardState.activeTimers[habit.id],
                                                onCycleHabitState = { h, isLongPress, burstPos ->
                                                    viewModel.cycleHabitState(h, isLongPress) { newState, newStreak, allDoneNow ->
                                                        when (newState) {
                                                            HabitLogState.DONE -> {
                                                                fxState.spawnBurst(burstPos.x, burstPos.y, h.color, 20)
                                                                fxState.spawnFloatingBadge(
                                                                    burstPos.x,
                                                                    burstPos.y - 24f,
                                                                    "+1 (${newStreak}d)",
                                                                    h.color
                                                                )
                                                            }
                                                            HabitLogState.PARTIAL -> {
                                                                fxState.spawnBurst(burstPos.x, burstPos.y, "#F59E0B", 12)
                                                                fxState.spawnFloatingBadge(
                                                                    burstPos.x,
                                                                    burstPos.y - 24f,
                                                                    "50% (${newStreak}d)",
                                                                    "#F59E0B"
                                                                )
                                                            }
                                                            HabitLogState.SKIP -> {
                                                                fxState.spawnFloatingBadge(
                                                                    burstPos.x,
                                                                    burstPos.y - 24f,
                                                                    "Rest Safe",
                                                                    "#636E72"
                                                                )
                                                            }
                                                            HabitLogState.NONE -> Unit
                                                        }
                                                        if (allDoneNow) {
                                                            triggerHeroCelebration()
                                                        }
                                                    }
                                                },
                                                onDeleteHabit = { viewModel.promptDeleteHabit(it) },
                                                onToggleGoalTimer = { handleToggleGoalTimer(it) },
                                                onOpenGoalTimerModal = { viewModel.openGoalTimerModal(it) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Responsive Floating Bottom Navigation Dock
                BottomDockBar(
                    isTodaySelected = dashboardState.selectedDateKey == DateUtils.getTodayKey(),
                    allCompletedForDay = allDoneForDay,
                    manageMode = dashboardState.manageMode,
                    onSelectToday = { pos ->
                        fxState.spawnBurst(pos.x, pos.y, "#6c5ce7", 10)
                        viewModel.selectToday()
                    },
                    onCheckAll = { pos ->
                        viewModel.checkOrUncheckAllForSelectedDay {
                            fxState.spawnBurst(pos.x, pos.y, "#00b894", 16)
                            triggerHeroCelebration()
                        }
                    },
                    onOpenNewHabit = { pos ->
                        fxState.spawnBurst(pos.x, pos.y, dashboardState.newHabitColor, 14)
                        viewModel.openCreateHabitModal()
                    },
                    onToggleManage = { pos ->
                        if (!dashboardState.manageMode) {
                            fxState.spawnBurst(pos.x, pos.y, "#ff7675", 10)
                        }
                        viewModel.toggleManageMode()
                    },
                    onOpenSettings = { pos ->
                        fxState.spawnBurst(pos.x, pos.y, "#6c5ce7", 10)
                        viewModel.openSettingsModal()
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }

            // Modals & Bottom Sheets
            if (dashboardState.showCreateHabitModal) {
                CreateHabitModal(
                    selectedIcon = dashboardState.newHabitIcon,
                    selectedColorHex = dashboardState.newHabitColor,
                    onSelectIcon = { viewModel.selectNewHabitIcon(it) },
                    onSelectColor = { viewModel.selectNewHabitColor(it) },
                    onDismiss = { viewModel.closeCreateHabitModal() },
                    onSaveHabit = { title, sub, timerMins, remEnabled, remHour, remMin ->
                        viewModel.createNewHabit(
                            title = title,
                            subtitle = sub,
                            timerMinutes = timerMins,
                            reminderEnabled = remEnabled,
                            reminderHour = remHour,
                            reminderMinute = remMin
                        )
                    }
                )
            }

            dashboardState.habitIdForTimerModal?.let { modalHabitId ->
                val targetHabit = habits.find { it.id == modalHabitId }
                if (targetHabit != null) {
                    GoalTimerNotificationModal(
                        habit = targetHabit,
                        timerState = dashboardState.activeTimers[targetHabit.id],
                        onToggleTimer = { handleToggleGoalTimer(targetHabit) },
                        onResetTimer = {
                            viewModel.resetGoalTimer(targetHabit)
                            HabitNotificationHelper.cancelGoalTimerNotification(context, targetHabit.id)
                        },
                        onSaveTimerAndReminder = { mins, enabled, hr, min ->
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !HabitNotificationHelper.hasNotificationPermission(context)
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            viewModel.updateGoalTimerAndReminder(
                                habit = targetHabit,
                                timerMinutes = mins,
                                reminderEnabled = enabled,
                                reminderHour = hr,
                                reminderMinute = min
                            )
                        },
                        onSendGoalTestAlert = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !HabitNotificationHelper.hasNotificationPermission(context)
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                val sent = HabitNotificationHelper.sendGoalReminderNotification(
                                    context = context,
                                    habitId = targetHabit.id,
                                    habitTitle = targetHabit.title,
                                    habitSubtitle = targetHabit.subtitle,
                                    timerMinutes = targetHabit.timerMinutes
                                )
                                if (sent) {
                                    viewModel.showToast(
                                        "Alert sent for \"${targetHabit.title}\"!",
                                        "fa-bell",
                                        targetHabit.color
                                    )
                                }
                            }
                        },
                        onDismiss = { viewModel.closeGoalTimerModal() }
                    )
                }
            }

            if (dashboardState.showOfflineSyncModal) {
                OfflineSyncCenterModal(
                    habits = habits,
                    isSyncingNow = dashboardState.isSyncingNow,
                    lastSyncedLabel = lastSyncedLabel,
                    onSyncNow = {
                        viewModel.syncNow()
                        triggerHeroCelebration()
                    },
                    onExportBackup = {
                        val json = viewModel.exportBackupJson()
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("EvoHabit Backup JSON", json))
                        try {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "application/json"
                                putExtra(Intent.EXTRA_SUBJECT, "EvoHabit Backup JSON")
                                putExtra(Intent.EXTRA_TEXT, json)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Export Evo Habit JSON"))
                        } catch (_: Exception) {
                            viewModel.showToast("Backup JSON copied to clipboard!", "fa-circle-check", "#6c5ce7")
                        }
                    },
                    onOpenImportDialog = { viewModel.openImportJsonModal() },
                    onDismiss = { viewModel.closeOfflineSyncModal() }
                )
            }

            if (dashboardState.showSettingsModal) {
                SettingsModal(
                    settings = settings,
                    habits = habits,
                    dailyMoods = dailyMoods,
                    initialTabIndex = dashboardState.settingsInitialTab,
                    isSyncingNow = dashboardState.isSyncingNow,
                    lastSyncedLabel = lastSyncedLabel,
                    onSyncNow = { viewModel.syncNow() },
                    onToggleSound = { viewModel.toggleSoundEnabled() },
                    onToggleNotifications = {
                        val next = !settings.notificationsEnabled
                        if (next && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !HabitNotificationHelper.hasNotificationPermission(context)
                        ) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        viewModel.setNotificationsEnabled(next) { enabled, hr, min ->
                            HabitNotificationHelper.scheduleDailyReminder(context, enabled, hr, min)
                        }
                    },
                    onChangeReminderHour = { hr ->
                        viewModel.setReminderHour(hr) { enabled, hour, min ->
                            HabitNotificationHelper.scheduleDailyReminder(context, enabled, hour, min)
                        }
                    },
                    onChangeReminderTime = { hr, min ->
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !HabitNotificationHelper.hasNotificationPermission(context)
                        ) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        viewModel.setReminderTime(hr, min) { enabled, hour, minute ->
                            HabitNotificationHelper.scheduleDailyReminder(context, enabled, hour, minute)
                        }
                    },
                    onSendTestNotification = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !HabitNotificationHelper.hasNotificationPermission(context)
                        ) {
                            pendingTestNotification = true
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            val sent = HabitNotificationHelper.sendHabitReminderNotification(context)
                            if (sent) {
                                viewModel.showToast("Reminder notification sent! Check status bar", "fa-bell", "#00b894")
                            }
                        }
                    },
                    onExportData = {
                        val json = viewModel.exportBackupJson()
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("EvoHabit Backup JSON", json))
                        try {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "application/json"
                                putExtra(Intent.EXTRA_SUBJECT, "EvoHabit Backup JSON")
                                putExtra(Intent.EXTRA_TEXT, json)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Export Evo Habit JSON"))
                        } catch (_: Exception) {
                            viewModel.showToast("Backup JSON copied to clipboard!", "fa-circle-check", "#6c5ce7")
                        }
                    },
                    onOpenImportDialog = { viewModel.openImportJsonModal() },
                    onPromptClearAll = { viewModel.promptClearAllData() },
                    onOpenFirstTimeSetup = {
                        viewModel.closeSettingsModal()
                        onReopenFirstTimeSetup()
                    },
                    onSetRating = { viewModel.setAppRating(it) },
                    onSubmitReview = { viewModel.submitPlayStoreReview() },
                    onDismiss = { viewModel.closeSettingsModal() }
                )
            }

            if (dashboardState.showImportJsonModal) {
                ImportJsonDialogModal(
                    onImportJson = { viewModel.importBackupJson(it) },
                    onDismiss = { viewModel.closeImportJsonModal() }
                )
            }

            dashboardState.habitPendingDelete?.let { habit ->
                ConfirmDialogModal(
                    title = "Delete Habit?",
                    description = "Remove \"${habit.title}\" and its streak history from your tracker?",
                    iconName = "fa-trash-can",
                    onConfirm = { viewModel.confirmDeletePendingHabit() },
                    onDismiss = { viewModel.dismissDeleteHabitPrompt() }
                )
            }

            if (dashboardState.confirmClearAllOpen) {
                ConfirmDialogModal(
                    title = "Clear Whole App Data?",
                    description = "This will permanently remove all your habits, check-in logs, and streak history.",
                    iconName = "fa-trash-can",
                    onConfirm = { viewModel.confirmClearAllData() },
                    onDismiss = { viewModel.dismissClearAllPrompt() }
                )
            }

            // High-FPS Particle, Confetti, Floating Streak Badge & Tactile Toast Overlay
            FxParticleOverlay(
                fxState = fxState,
                toast = dashboardState.activeToast,
                modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
            )
        }
    }
}

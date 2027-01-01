package com.example.garminpulse.ui.main

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.VerticalDivider
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import com.example.garminpulse.ActivityDetailNavKey
import com.example.garminpulse.MetricDetailNavKey
import com.example.garminpulse.data.DetailMetricType
import com.example.garminpulse.data.StructuredWorkout
import com.example.garminpulse.theme.BgDarkSlate
import com.example.garminpulse.theme.CoachGold
import com.example.garminpulse.theme.EpixEmerald
import com.example.garminpulse.theme.GarminCyan
import com.example.garminpulse.theme.GarminPulseTheme
import com.example.garminpulse.theme.GarminThemeState
import com.example.garminpulse.theme.SolarAmber
import com.example.garminpulse.theme.SurfaceBorder
import com.example.garminpulse.theme.SurfaceCard
import com.example.garminpulse.theme.SurfaceCardElevated
import com.example.garminpulse.theme.TextMuted
import com.example.garminpulse.theme.TextPrimary
import com.example.garminpulse.theme.TextSecondary

@Composable
fun MainScreen(
    onItemClick: (NavKey) -> Unit,
    modifier: Modifier = Modifier,
    pulseViewModel: GarminPulseViewModel? = null,
) {
    val context = LocalContext.current
    val vm = pulseViewModel ?: viewModel { GarminPulseViewModel(context) }
    val state by vm.state.collectAsStateWithLifecycle()

    // When on a secondary tab (Aktivitäten, Historie, AI Coach, API & Uhr), back button returns to Heute tab
    BackHandler(enabled = state.selectedTab != DashboardTab.TODAY) {
        vm.selectTab(DashboardTab.TODAY)
    }

    val isExpandedTablet = isExpandedTabletWidth()

    GarminPulseScaffold(
        state = state,
        onSelectTab = { vm.selectTab(it) },
        onTriggerSync = { vm.triggerGarminSync() },
        scrollableContent = state.selectedTab != DashboardTab.AI_COACH &&
            !(isExpandedTablet && state.selectedTab == DashboardTab.ACTIVITIES),
        modifier = modifier,
    ) {
        when (state.selectedTab) {
            DashboardTab.TODAY -> TodayDashboardTab(
                state = state,
                isPerformanceTab = false,
                onSwitchSubTab = { vm.selectTab(it) },
                onSelectDayIndex = { vm.selectDayIndex(it) },
                onOpenMetricDetail = { metric ->
                    onItemClick(MetricDetailNavKey(metric.name))
                },
                onOpenAiCoach = { vm.selectTab(DashboardTab.AI_COACH) },
                onOpenActivity = { act ->
                    onItemClick(ActivityDetailNavKey(act.activityId))
                },
                onOpenHeroConfig = { vm.openHeroConfigDialog() },
                onCloseHeroConfig = { vm.closeHeroConfigDialog() },
                onSaveHeroConfig = { vm.updateHeroSectionConfig(it) },
                onTriggerSync = { vm.triggerGarminSync() },
                onRefreshBriefing = { vm.refreshDailyBriefing(forceRefresh = true) },
            )

            DashboardTab.PERFORMANCE -> TodayDashboardTab(
                state = state,
                isPerformanceTab = true,
                onSwitchSubTab = { vm.selectTab(it) },
                onSelectDayIndex = { vm.selectDayIndex(it) },
                onOpenMetricDetail = { metric ->
                    onItemClick(MetricDetailNavKey(metric.name))
                },
                onOpenAiCoach = { vm.selectTab(DashboardTab.AI_COACH) },
                onOpenActivity = { act ->
                    onItemClick(ActivityDetailNavKey(act.activityId))
                },
            )

            DashboardTab.ACTIVITIES -> ActivitiesFeedTab(
                state = state,
                onSelectFilter = { vm.selectSportFilter(it) },
                onSelectActivity = { act ->
                    onItemClick(ActivityDetailNavKey(act.activityId))
                },
                hrZoneFloors = state.activeDayHealth.hrZoneFloors,
                maxHrConfigured = state.activeDayHealth.maxHrConfigured,
            )

            DashboardTab.TRENDS -> HistoricalTrendsTab(
                state = state,
                onSelectRange = { vm.selectTrendRange(it) },
            )

            DashboardTab.AI_COACH -> AiCoachAndEpixTab(
                state = state,
                onSelectCalendarDate = { vm.selectCalendarDate(it) },
                onOpenRescheduleDialog = { vm.openRescheduleDialog(it) },
                onCloseRescheduleDialog = { vm.closeRescheduleDialog() },
                onRescheduleWorkout = { workout, targetDate -> vm.rescheduleWorkoutToDate(workout, targetDate) },
                onDeletePlannedWorkout = { id, date -> vm.deletePlannedWorkout(id, date) },
                onToggleWorkoutCompleted = { id -> vm.togglePlannedWorkoutCompleted(id) },
                onMarkWorkoutCompleted = { item -> vm.markPlannedWorkoutCompleted(item) },
                onRestoreDailyWorkout = { vm.restoreDailyWorkout(it) },
                onClearAllPlannedWorkouts = { vm.clearAllPlannedWorkouts() },
                onSendWorkoutToWatch = { vm.sendWorkoutToEpixWatch(it) },
                onSendChatMessage = { vm.sendCoachChatMessage(it) },
                onSelectPreviewStep = { vm.selectPreviewStep(it) },
                onSelectSuggestion = { vm.selectDailySuggestion(it) },
                onSelectDailySuggestionSport = { vm.selectDailySuggestionSport(it) },
                onSelectGuidanceMode = { vm.selectTargetGuidanceMode(it) },
                onSelectCyclingGuidanceMode = { vm.selectCyclingGuidanceMode(it) },
                onUpdateCyclingFtp = { vm.updateCyclingFtpWatts(it) },
                onApplyPaceRecommendation = { vm.applyPaceRecommendation() },
                onDismissPaceRecommendation = { vm.dismissPaceRecommendation() },
                onCreateTrainingPlan = { req ->
                    vm.createTrainingPlan(req)
                },
                onExtendOpenEndPlan = { vm.extendOpenEndPlan() },
                onClearTrainingPlan = { vm.clearTrainingPlan() },
                onSendWeekToWatch = { mondayDate -> vm.sendWeekWorkoutsToEpixWatch(mondayDate) },
                onSelectPlannedWorkout = { id, date -> vm.selectPlannedWorkout(id, date) },
                onAddManualWorkout = { req ->
                    vm.addManualPlannedWorkout(req)
                },
                onDismissStatusBanner = { vm.dismissBanner() },
                onClearCoachChat = { vm.clearCoachChat() },
            )

            DashboardTab.API_SETTINGS -> ApiAndWatchSettingsTab(
                state = state,
                onSyncPersonalApi = { key ->
                    vm.syncWithGarminPersonalApi(key)
                },
                onSaveGeminiConfig = { key, model ->
                    vm.saveGeminiConfig(key, model)
                },
                onSaveIntervalsConfig = { id, key ->
                    vm.saveIntervalsConfig(id, key)
                },
                onSaveSyncServerConfig = { url, token, forcePush ->
                    vm.saveSyncServerConfig(url, token, forcePush)
                },
                onFetchGeminiModels = { key ->
                    vm.fetchAvailableGeminiModels(key)
                },
                onSelectThemeMode = { mode ->
                    vm.setThemeMode(mode)
                },
            )
        }
    }
}

@Composable
fun MetricDetailScreenRoute(
    metricName: String,
    pulseViewModel: GarminPulseViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by pulseViewModel.state.collectAsStateWithLifecycle()
    val metric = runCatching { DetailMetricType.valueOf(metricName) }.getOrDefault(DetailMetricType.READINESS)

    GarminPulseScaffold(
        state = state,
        onSelectTab = { tab ->
            pulseViewModel.selectTab(tab)
            onBack()
        },
        onTriggerSync = { pulseViewModel.triggerGarminSync() },
        modifier = modifier,
    ) {
        MetricDetailHistoryView(
            metric = metric,
            state = state,
            onSelectRange = { pulseViewModel.selectTrendRange(it) },
            onBack = onBack,
        )
    }
}

@Composable
fun ActivityDetailScreenRoute(
    activityId: Long,
    pulseViewModel: GarminPulseViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by pulseViewModel.state.collectAsStateWithLifecycle()
    val activity = state.activities.find { it.activityId == activityId } ?: state.activities.firstOrNull()

    GarminPulseScaffold(
        state = state,
        onSelectTab = { tab ->
            pulseViewModel.selectTab(tab)
            onBack()
        },
        onTriggerSync = { pulseViewModel.triggerGarminSync() },
        modifier = modifier,
    ) {
        if (activity != null) {
            ActivityDetailView(
                activity = activity,
                onBack = onBack,
                hrZoneFloors = state.activeDayHealth.hrZoneFloors,
                maxHrConfigured = state.activeDayHealth.maxHrConfigured,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GarminPulseScaffold(
    state: GarminDashboardState,
    onSelectTab: (DashboardTab) -> Unit,
    onTriggerSync: () -> Unit = {},
    scrollableContent: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val isTablet = isTabletWidth()

    if (!isTablet) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = BgDarkSlate,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                GarminTopHeaderBar(
                    state = state,
                    onApiBadgeClick = {
                        onSelectTab(
                            if (state.selectedTab == DashboardTab.API_SETTINGS) DashboardTab.TODAY else DashboardTab.API_SETTINGS
                        )
                    },
                    onCoachBadgeClick = { onSelectTab(DashboardTab.AI_COACH) },
                    onTriggerSync = onTriggerSync,
                )
            },
            bottomBar = {
                if (!WindowInsets.isImeVisible) {
                    GarminBottomNavigationBar(
                        selectedTab = state.selectedTab,
                        onSelectTab = onSelectTab,
                    )
                }
            },
        ) { innerPadding ->
            if (scrollableContent) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .clipToBounds()
                        .imePadding()
                        .padding(horizontal = 16.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    Spacer(modifier = Modifier.height(8.dp))
                    content()
                    Spacer(modifier = Modifier.height(24.dp))
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .clipToBounds()
                        .imePadding()
                        .padding(horizontal = 16.dp),
                ) {
                    content()
                }
            }
        }
    } else {
        Row(
            modifier = modifier
                .fillMaxSize()
                .background(BgDarkSlate),
        ) {
            GarminNavigationRail(
                selectedTab = state.selectedTab,
                onSelectTab = onSelectTab,
            )
            Scaffold(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                containerColor = BgDarkSlate,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    GarminTopHeaderBar(
                        state = state,
                        onApiBadgeClick = {
                            onSelectTab(
                                if (state.selectedTab == DashboardTab.API_SETTINGS) DashboardTab.TODAY else DashboardTab.API_SETTINGS
                            )
                        },
                        onCoachBadgeClick = { onSelectTab(DashboardTab.AI_COACH) },
                        onTriggerSync = onTriggerSync,
                    )
                },
            ) { innerPadding ->
                Box(
                    contentAlignment = Alignment.TopCenter,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .navigationBarsPadding()
                        .clipToBounds()
                        .imePadding(),
                ) {
                    if (scrollableContent) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 1240.dp)
                                .padding(horizontal = 24.dp)
                                .verticalScroll(rememberScrollState()),
                        ) {
                            Spacer(modifier = Modifier.height(10.dp))
                            content()
                            Spacer(modifier = Modifier.height(28.dp))
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 1240.dp)
                                .padding(horizontal = 24.dp),
                        ) {
                            content()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GarminNavigationRail(
    selectedTab: DashboardTab,
    onSelectTab: (DashboardTab) -> Unit,
) {
    val mainTabs = listOf(
        DashboardTab.TODAY,
        DashboardTab.PERFORMANCE,
        DashboardTab.ACTIVITIES,
        DashboardTab.TRENDS,
        DashboardTab.AI_COACH,
    )
    Row(modifier = Modifier.fillMaxHeight()) {
        Surface(
            color = SurfaceCard,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier
                .width(88.dp)
                .fillMaxHeight(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(vertical = 14.dp, horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    mainTabs.forEach { tab ->
                        val selected = selectedTab == tab
                        val iconVector = when (tab) {
                            DashboardTab.TODAY -> if (selected) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder
                            DashboardTab.PERFORMANCE -> Icons.Rounded.Bolt
                            DashboardTab.ACTIVITIES -> Icons.AutoMirrored.Rounded.DirectionsRun
                            DashboardTab.TRENDS -> Icons.AutoMirrored.Rounded.ShowChart
                            DashboardTab.AI_COACH -> Icons.Rounded.AutoAwesome
                            DashboardTab.API_SETTINGS -> Icons.Rounded.Settings
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectTab(tab) }
                                .padding(vertical = 6.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .width(52.dp)
                                    .height(32.dp)
                                    .background(
                                        color = if (selected) GarminCyan.copy(alpha = 0.14f) else Color.Transparent,
                                        shape = RoundedCornerShape(16.dp),
                                    ),
                            ) {
                                Icon(
                                    imageVector = iconVector,
                                    contentDescription = tab.label,
                                    tint = if (selected) GarminCyan else TextSecondary,
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = tab.label,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) GarminCyan else TextSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                }

                // Settings pinned cleanly at the bottom of the tablet rail
                val settingsSelected = selectedTab == DashboardTab.API_SETTINGS
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectTab(DashboardTab.API_SETTINGS) }
                        .padding(vertical = 6.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .width(52.dp)
                            .height(32.dp)
                            .background(
                                color = if (settingsSelected) GarminCyan.copy(alpha = 0.14f) else Color.Transparent,
                                shape = RoundedCornerShape(16.dp),
                            ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Einstellungen",
                            tint = if (settingsSelected) GarminCyan else TextSecondary,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "Setup",
                        fontSize = 10.sp,
                        fontWeight = if (settingsSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (settingsSelected) GarminCyan else TextSecondary,
                        maxLines = 1,
                    )
                }
            }
        }
        VerticalDivider(thickness = 0.5.dp, color = SurfaceBorder)
    }
}

@Composable
private fun GarminTopHeaderBar(
    state: GarminDashboardState,
    onApiBadgeClick: () -> Unit,
    onCoachBadgeClick: () -> Unit,
    onTriggerSync: () -> Unit = {},
) {
    val context = LocalContext.current
    var showSyncHelpDialog by remember { mutableStateOf(false) }

    Surface(
        color = BgDarkSlate,
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable { showSyncHelpDialog = true },
            ) {
                Text(
                    text = when (state.selectedTab) {
                        DashboardTab.TODAY -> "Heute & Gesundheit"
                        DashboardTab.PERFORMANCE -> "Fitness & Leistung"
                        DashboardTab.ACTIVITIES -> "Aktivitäten"
                        DashboardTab.TRENDS -> "Langzeit-Trends"
                        DashboardTab.AI_COACH -> "KI-Coach"
                        DashboardTab.API_SETTINGS -> "Einstellungen"
                    },
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp,
                    color = TextPrimary,
                    maxLines = 1,
                )
                val syncTimeStr = state.todayHealth?.formatGarminSyncTime().orEmpty()
                val deviceLabel = state.apiConfig.watchModel.trim()
                    .ifBlank { state.activities.firstOrNull()?.deviceName?.trim().orEmpty() }
                    .ifBlank { "Garmin" }
                val hasGarminKey = state.apiConfig.personalApiKey.isNotBlank() || state.apiConfig.bearerToken.isNotBlank()
                val hasPiSync = state.apiConfig.syncServerUrl.isNotBlank()
                val hasData = state.healthHistory.isNotEmpty()
                val subtitle = when {
                    syncTimeStr.isNotBlank() -> "$deviceLabel • Stand $syncTimeStr"
                    hasData && hasPiSync && !hasGarminKey -> "Webserver-Sync • Stand ${state.todayHealth?.date.orEmpty()}"
                    hasData -> "$deviceLabel • Synchronisiert"
                    hasGarminKey -> "Garmin Connect • Bereit zum Sync"
                    hasPiSync -> "Webserver-Sync • Bereit"
                    else -> "Nicht verbunden • Einrichtung in Einstellungen"
                }
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = TextSecondary,
                    maxLines = 1,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                // Watch Icon: Opens Garmin Connect app to trigger Bluetooth sync
                Surface(
                    shape = CircleShape,
                    color = SurfaceCard,
                    modifier = Modifier
                        .size(36.dp)
                        .border(0.5.dp, SurfaceBorder, CircleShape)
                        .clickable {
                            val launchIntent = context.packageManager.getLaunchIntentForPackage("com.garmin.android.apps.connectmobile")
                            if (launchIntent != null) {
                                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                context.startActivity(launchIntent)
                                Toast.makeText(context, "Garmin Connect geöffnet – Bluetooth-Sync zur Uhr startet...", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Garmin Connect App nicht installiert", Toast.LENGTH_SHORT).show()
                            }
                        },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Watch,
                            contentDescription = "Garmin Connect öffnen",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                val infiniteTransition = rememberInfiniteTransition(label = "sync_spin")
                val spinAngle by infiniteTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = 360f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(1000, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart,
                    ),
                    label = "sync_rotation",
                )

                // Sync Icon Button
                Surface(
                    shape = CircleShape,
                    color = if (state.isSyncing) EpixEmerald.copy(alpha = 0.14f) else SurfaceCard,
                    modifier = Modifier
                        .size(36.dp)
                        .border(
                            width = 0.5.dp,
                            color = if (state.isSyncing) EpixEmerald.copy(alpha = 0.45f) else SurfaceBorder,
                            shape = CircleShape,
                        )
                        .clickable(enabled = !state.isSyncing) { onTriggerSync() },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = "Synchronisieren",
                            tint = if (state.isSyncing) EpixEmerald else GarminCyan,
                            modifier = Modifier
                                .size(18.dp)
                                .rotate(if (state.isSyncing) spinAngle else 0f)
                                .scale(scaleX = -1f, scaleY = 1f),
                        )
                    }
                }

                // Settings Icon Button
                val isSettingsOpen = state.selectedTab == DashboardTab.API_SETTINGS
                Surface(
                    shape = CircleShape,
                    color = if (isSettingsOpen) GarminCyan.copy(alpha = 0.14f) else SurfaceCard,
                    modifier = Modifier
                        .size(36.dp)
                        .border(
                            width = 0.5.dp,
                            color = if (isSettingsOpen) GarminCyan.copy(alpha = 0.45f) else SurfaceBorder,
                            shape = CircleShape,
                        )
                        .clickable { onApiBadgeClick() },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Einstellungen",
                            tint = if (isSettingsOpen) GarminCyan else TextSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }

    if (showSyncHelpDialog) {
        val syncTimeStr = state.todayHealth?.formatGarminSyncTime().orEmpty()
        AlertDialog(
            onDismissRequest = { showSyncHelpDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Watch,
                        contentDescription = null,
                        tint = GarminCyan,
                        modifier = Modifier.size(20.dp),
                    )
                    Text("Garmin Synchronisation", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SurfaceCardElevated,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Cloud-Stand:", fontSize = 12.sp, color = TextSecondary)
                            Text(
                                text = if (syncTimeStr.isNotBlank()) syncTimeStr else "Noch nicht synchronisiert",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = EpixEmerald,
                            )
                        }
                    }
                    Text(
                        text = "Deine Garmin-Uhr speichert Schritte, Puls und Body Battery lokal auf der Uhr und überträgt sie per Bluetooth an Garmin Connect.\n\n" +
                            "1. Tippe auf „Garmin Connect öffnen“, damit die Uhr per Bluetooth synchronisiert.\n" +
                            "2. Sobald der Kreis in Garmin Connect voll ist, tippe hier auf „Cloud-Sync“, um die neuesten Daten zu laden.",
                        fontSize = 12.sp,
                        color = TextSecondary,
                        lineHeight = 17.sp,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val launchIntent = context.packageManager.getLaunchIntentForPackage("com.garmin.android.apps.connectmobile")
                        if (launchIntent != null) {
                            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            context.startActivity(launchIntent)
                            Toast.makeText(context, "Garmin Connect geöffnet – Bluetooth-Sync startet...", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Garmin Connect App nicht installiert", Toast.LENGTH_SHORT).show()
                        }
                        showSyncHelpDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GarminCyan),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text("Garmin Connect öffnen", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BgDarkSlate)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showSyncHelpDialog = false
                        onTriggerSync()
                    },
                ) {
                    Text("Cloud-Sync", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = GarminCyan)
                }
            },
            containerColor = SurfaceCard,
            shape = RoundedCornerShape(20.dp),
        )
    }
}

@Composable
private fun GarminBottomNavigationBar(
    selectedTab: DashboardTab,
    onSelectTab: (DashboardTab) -> Unit,
) {
    Surface(
        color = SurfaceCard,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = 0.5.dp, color = SurfaceBorder)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val bottomTabs = listOf(
                    DashboardTab.TODAY,
                    DashboardTab.PERFORMANCE,
                    DashboardTab.ACTIVITIES,
                    DashboardTab.TRENDS,
                    DashboardTab.AI_COACH,
                )
                bottomTabs.forEach { tab ->
                    val selected = selectedTab == tab
                    val iconVector = when (tab) {
                        DashboardTab.TODAY -> if (selected) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder
                        DashboardTab.PERFORMANCE -> Icons.Rounded.Bolt
                        DashboardTab.ACTIVITIES -> Icons.AutoMirrored.Rounded.DirectionsRun
                        DashboardTab.TRENDS -> Icons.AutoMirrored.Rounded.ShowChart
                        DashboardTab.AI_COACH -> Icons.Rounded.AutoAwesome
                        DashboardTab.API_SETTINGS -> Icons.Rounded.Settings
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectTab(tab) }
                            .padding(vertical = 2.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .width(44.dp)
                                .height(28.dp)
                                .background(
                                    color = if (selected) GarminCyan.copy(alpha = 0.14f) else Color.Transparent,
                                    shape = RoundedCornerShape(16.dp),
                                ),
                        ) {
                            Icon(
                                imageVector = iconVector,
                                contentDescription = tab.label,
                                tint = if (selected) GarminCyan else TextSecondary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) GarminCyan else TextSecondary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun MainScreen(data: List<String>, modifier: Modifier = Modifier) {
    Column(modifier) { data.forEach { Greeting(it) } }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(text = "Hello $name!", modifier = modifier)
}

@Preview(showBackground = true)
@Composable
fun MainScreenPreview() {
    GarminPulseTheme { MainScreen(listOf("Android")) }
}

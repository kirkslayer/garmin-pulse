package com.example.garminpulse.ui.main

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import com.example.garminpulse.data.AiCoachEngine
import com.example.garminpulse.data.CyclingGuidanceMode
import com.example.garminpulse.data.DailyHealthSummary
import com.example.garminpulse.data.DailySuggestionSport
import com.example.garminpulse.data.GarminActivity
import com.example.garminpulse.data.GoalRealismTier
import com.example.garminpulse.data.ManualWorkoutRequest
import com.example.garminpulse.data.ManualWorkoutTemplate
import com.example.garminpulse.data.PlanDifficultyLevel
import com.example.garminpulse.data.PlanFocusPriority
import com.example.garminpulse.data.PlanGoalAmbition
import com.example.garminpulse.data.PlanGoalDistance
import com.example.garminpulse.data.PlanPerformanceForecast
import com.example.garminpulse.data.PlanPrimarySport
import com.example.garminpulse.data.PlanProgressionStyle
import com.example.garminpulse.data.PlanTerrainProfile
import com.example.garminpulse.data.PlannedWorkout
import com.example.garminpulse.data.StructuredWorkout
import com.example.garminpulse.data.TargetGuidanceMode
import com.example.garminpulse.data.TrainingPhase
import com.example.garminpulse.data.TrainingPlan
import com.example.garminpulse.data.WorkoutStepDisplayBlock
import com.example.garminpulse.data.estimateTypicalCyclingSpeedKmh
import com.example.garminpulse.data.formatCyclingPowerZone
import com.example.garminpulse.data.formatExpectedDistance
import com.example.garminpulse.data.matchesPlannedSport
import com.example.garminpulse.data.groupWorkoutStepsIntoBlocks
import com.example.garminpulse.data.TrainingPlanGenerator
import com.example.garminpulse.data.TrainingPlanRequest
import com.example.garminpulse.data.WorkoutStep
import com.example.garminpulse.data.calculateDynamicPaceZones
import com.example.garminpulse.data.getGarminHrZoneRange
import com.example.garminpulse.theme.AppThemeMode
import com.example.garminpulse.theme.EpixEmerald
import com.example.garminpulse.theme.GarminCyan
import com.example.garminpulse.theme.GarminThemeState
import com.example.garminpulse.theme.HeartCrimson
import com.example.garminpulse.theme.HrvViolet
import com.example.garminpulse.theme.ReadinessGreen
import com.example.garminpulse.theme.SleepIndigo
import com.example.garminpulse.theme.SolarAmber
import com.example.garminpulse.theme.StressOrange
import com.example.garminpulse.theme.SurfaceBorder
import com.example.garminpulse.theme.SurfaceCard
import com.example.garminpulse.theme.SurfaceCardElevated
import com.example.garminpulse.theme.TextMuted
import com.example.garminpulse.theme.TextPrimary
import com.example.garminpulse.theme.TextSecondary
import com.example.garminpulse.theme.Zone1Gray
import com.example.garminpulse.theme.Zone2Blue
import com.example.garminpulse.theme.Zone3Green
import com.example.garminpulse.theme.Zone4Orange
import com.example.garminpulse.theme.Zone5Red
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale

private val inlineMarkdownRegex =
    Regex("""(\*\*\*[^*]+?\*\*\*|\*\*[^*]+?\*\*|(?<!\*)\*[^\s*](?:[^*]*?[^\s*])?\*(?!\*)|`[^`]+`)""")
private val subBulletRegex = Regex("""^\s+[*•\-]\s+""")
private val topBulletRegex = Regex("""^[*•\-]\s+""")
private val hrRuleRegex = Regex("""^\s*([-*_])\1{2,}\s*$""")

/**
 * Konvertiert Markdown (Überschriften, Fett, Kursiv, Code, verschachtelte Bullets und Trennlinien)
 * in einen Jetpack Compose AnnotatedString für die saubere Darstellung im KI-Coach-Chat.
 */
fun parseMarkdownToAnnotatedString(text: String): AnnotatedString {
    return buildAnnotatedString {
        val lines = text.lines()
        lines.forEachIndexed { lineIdx, rawLine ->
            var line = rawLine
            var isHeading = false

            when {
                hrRuleRegex.matches(line) -> {
                    withStyle(SpanStyle(color = TextMuted.copy(alpha = 0.45f))) {
                        append("────────────────────────")
                    }
                    if (lineIdx < lines.size - 1) append("\n")
                    return@forEachIndexed
                }
                line.startsWith("### ") -> {
                    line = line.removePrefix("### ")
                    isHeading = true
                }
                line.startsWith("## ") -> {
                    line = line.removePrefix("## ")
                    isHeading = true
                }
                line.startsWith("# ") -> {
                    line = line.removePrefix("# ")
                    isHeading = true
                }
                subBulletRegex.containsMatchIn(line) -> {
                    append("   ◦ ")
                    line = line.replaceFirst(subBulletRegex, "")
                }
                topBulletRegex.containsMatchIn(line) -> {
                    append("• ")
                    line = line.replaceFirst(topBulletRegex, "")
                }
            }

            var lastIndex = 0
            val matches = inlineMarkdownRegex.findAll(line).toList()

            for (match in matches) {
                if (match.range.first > lastIndex) {
                    val plain = line.substring(lastIndex, match.range.first)
                    if (isHeading) {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(plain) }
                    } else {
                        append(plain)
                    }
                }

                val matchedStr = match.value
                when {
                    matchedStr.startsWith("***") && matchedStr.endsWith("***") -> {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic)) {
                            append(matchedStr.removeSurrounding("***"))
                        }
                    }
                    matchedStr.startsWith("**") && matchedStr.endsWith("**") -> {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                            append(matchedStr.removeSurrounding("**"))
                        }
                    }
                    matchedStr.startsWith("`") && matchedStr.endsWith("`") -> {
                        withStyle(SpanStyle(fontFamily = FontFamily.Monospace)) {
                            append(matchedStr.removeSurrounding("`"))
                        }
                    }
                    matchedStr.startsWith("*") && matchedStr.endsWith("*") -> {
                        withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                            append(matchedStr.removeSurrounding("*"))
                        }
                    }
                    else -> append(matchedStr)
                }
                lastIndex = match.range.last + 1
            }

            if (lastIndex < line.length) {
                val remaining = line.substring(lastIndex)
                if (isHeading) {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(remaining) }
                } else {
                    append(remaining)
                }
            }

            if (lineIdx < lines.size - 1) {
                append("\n")
            }
        }
    }
}

private fun phaseColor(phase: TrainingPhase): Color = when (phase) {
    TrainingPhase.BASE -> Zone2Blue
    TrainingPhase.BUILD -> Zone3Green
    TrainingPhase.PEAK -> Zone4Orange
    TrainingPhase.TAPER -> HrvViolet
}

private fun sportMeta(sportType: String): Triple<ImageVector, Color, String> {
    val s = sportType.uppercase()
    return when {
        s.contains("CYCL") || s.contains("BIKE") || s.contains("RIDE") ->
            Triple(Icons.AutoMirrored.Rounded.DirectionsBike, ReadinessGreen, "Rad")
        s.contains("STRENGTH") || s.contains("WEIGHT") ->
            Triple(Icons.Rounded.FitnessCenter, HrvViolet, "Kraft")
        else ->
            Triple(Icons.AutoMirrored.Rounded.DirectionsRun, GarminCyan, "Lauf")
    }
}

private fun workoutCategoryColor(workout: StructuredWorkout, isRaceDay: Boolean = false): Color {
    val sport = workout.sportType.uppercase()
    val focus = workout.focusCategory.lowercase()
    val title = workout.title.lowercase()
    val isStrength = sport.contains("STRENGTH") || sport.contains("WEIGHT")
    val isCycling = sport.contains("CYCL") || sport.contains("BIKE") || sport.contains("RIDE")
    return when {
        isStrength -> HrvViolet
        isRaceDay || "wettkampf" in focus || "vo2" in focus || "anaerob" in focus || "vo2" in title -> HeartCrimson
        isCycling -> when {
            "schwelle" in focus || "over-under" in focus || "berg" in focus || "intervall" in focus -> StressOrange
            "kraftausdauer" in focus || "sweet" in focus || "tempo" in focus || "ga2" in focus -> SolarAmber
            "regeneration" in focus || "erholung" in focus || "coffee" in title || "taper" in focus -> Zone1Gray
            else -> ReadinessGreen
        }
        "long run" in focus || "langer dauerlauf" in title || "sandwich" in title -> SleepIndigo
        "kraftausdauer" in focus || "schwelle" in focus || "intervall" in focus || "fahrtspiel" in focus || "over-under" in focus || "hügel" in focus || "pyramide" in title -> StressOrange
        "tempo" in focus || "ga2" in focus || "ökonomie" in focus || "progression" in focus || "wechseltempo" in focus -> EpixEmerald
        "regeneration" in focus || "recovery" in focus || "erholung" in focus || "flush" in focus || "shakeout" in title || "entlastung" in focus || "taper" in focus -> Zone1Gray
        else -> GarminCyan
    }
}

private fun shortDayName(dayOfWeek: DayOfWeek): String = when (dayOfWeek) {
    DayOfWeek.MONDAY -> "Mo"
    DayOfWeek.TUESDAY -> "Di"
    DayOfWeek.WEDNESDAY -> "Mi"
    DayOfWeek.THURSDAY -> "Do"
    DayOfWeek.FRIDAY -> "Fr"
    DayOfWeek.SATURDAY -> "Sa"
    DayOfWeek.SUNDAY -> "So"
}

private fun fullDayName(dayOfWeek: DayOfWeek): String = when (dayOfWeek) {
    DayOfWeek.MONDAY -> "Montag"
    DayOfWeek.TUESDAY -> "Dienstag"
    DayOfWeek.WEDNESDAY -> "Mittwoch"
    DayOfWeek.THURSDAY -> "Donnerstag"
    DayOfWeek.FRIDAY -> "Freitag"
    DayOfWeek.SATURDAY -> "Samstag"
    DayOfWeek.SUNDAY -> "Sonntag"
}

private fun formatShortDateWithDay(dateStr: String): String {
    val d = runCatching { LocalDate.parse(dateStr) }.getOrNull() ?: return dateStr
    return "${shortDayName(d.dayOfWeek)} ${d.format(DateTimeFormatter.ofPattern("d.M."))}"
}

private fun formatHoursMinutes(minutes: Int): String {
    if (minutes < 60) return "$minutes Min"
    val h = minutes / 60
    val m = minutes % 60
    return if (m == 0) "${h}h" else "${h}h ${m}m"
}

@Composable
fun AiCoachAndEpixTab(
    state: GarminDashboardState,
    onSelectCalendarDate: (String) -> Unit = {},
    onOpenRescheduleDialog: (PlannedWorkout) -> Unit = {},
    onCloseRescheduleDialog: () -> Unit = {},
    onRescheduleWorkout: (PlannedWorkout, String) -> Unit = { _, _ -> },
    onDeletePlannedWorkout: (String, String) -> Unit = { _, _ -> },
    onToggleWorkoutCompleted: (String) -> Unit = {},
    onMarkWorkoutCompleted: (PlannedWorkout) -> Unit = {},
    onRestoreDailyWorkout: (String) -> Unit = {},
    onClearAllPlannedWorkouts: () -> Unit = {},
    onSendWorkoutToWatch: (StructuredWorkout) -> Unit = {},
    onSendChatMessage: (String) -> Unit = {},
    onSelectPreviewStep: (Int) -> Unit = {},
    onSelectSuggestion: (Int) -> Unit = {},
    onSelectDailySuggestionSport: (DailySuggestionSport) -> Unit = {},
    onSelectGuidanceMode: (TargetGuidanceMode) -> Unit = {},
    onSelectCyclingGuidanceMode: (CyclingGuidanceMode) -> Unit = {},
    onUpdateCyclingFtp: (Int) -> Unit = {},
    onApplyPaceRecommendation: () -> Unit = {},
    onDismissPaceRecommendation: () -> Unit = {},
    onCreateTrainingPlan: (TrainingPlanRequest) -> Unit = {},
    onExtendOpenEndPlan: () -> Unit = {},
    onClearTrainingPlan: () -> Unit = {},
    onSendWeekToWatch: (String) -> Unit = {},
    onSelectPlannedWorkout: (String, String) -> Unit = { _, _ -> },
    onAddManualWorkout: (ManualWorkoutRequest) -> Unit = {},
    onDismissStatusBanner: () -> Unit = {},
    onClearCoachChat: () -> Unit = {},
) {
    var activeSubTab by remember { mutableIntStateOf(0) } // 0 = Trainingsplan, 1 = KI-Coach
    var showPlanSetup by remember { mutableStateOf(false) }
    var showEndPlanConfirm by remember { mutableStateOf(false) }
    var manualAddTargetDate by remember { mutableStateOf<String?>(null) }
    var activeStrengthTimerTarget by remember { mutableStateOf<PlannedWorkout?>(null) }

    val activePlan = state.activeTrainingPlan
    val hasDirectPush = state.apiConfig.intervalsAthleteId.isNotBlank() && state.apiConfig.intervalsApiKey.isNotBlank()
    val primaryButtonFg = if (GarminThemeState.isLightMode) Color.White else Color(0xFF001F29)

    if (showPlanSetup) {
        FullScreenTrainingPlanSetup(
            initialPlan = activePlan,
            todayHealth = state.todayHealth ?: state.activeDayHealth,
            recentActivities = state.activities,
            initialConstraintNote = activePlan?.constraintNote?.ifBlank { state.customCoachPrompt } ?: state.customCoachPrompt,
            initialCyclingGuidanceMode = state.cyclingGuidanceMode,
            initialFtpWatts = state.cyclingFtpWatts,
            hasGeminiKey = state.apiConfig.geminiApiKey.isNotBlank(),
            onClose = { showPlanSetup = false },
            onCreatePlan = { req ->
                showPlanSetup = false
                activeSubTab = if (req.askCoachReview && state.apiConfig.geminiApiKey.isNotBlank()) 1 else 0
                onCreateTrainingPlan(req)
            },
        )
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Fixierter Sub-Tab-Umschalter: Trainingsplan (Runna-Stil) | KI-Coach (Vollbild-Chat)
        Spacer(modifier = Modifier.height(4.dp))
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = SurfaceCardElevated,
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf(0 to "Trainingsplan", 1 to "KI-Coach").forEach { (idx, label) ->
                    val isSelected = activeSubTab == idx
                    Surface(
                        shape = RoundedCornerShape(11.dp),
                        color = if (isSelected) SurfaceCard else Color.Transparent,
                        shadowElevation = if (isSelected) 1.dp else 0.dp,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clickable { activeSubTab = idx },
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = if (idx == 0) Icons.Rounded.CalendarToday else Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = if (isSelected) GarminCyan else TextSecondary,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) TextPrimary else TextSecondary,
                            )
                            if (idx == 1 && state.isCoachResponding) {
                                Spacer(modifier = Modifier.width(5.dp))
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(GarminCyan)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (activeSubTab == 0) {
            TrainingPlanSubTab(
                state = state,
                activePlan = activePlan,
                hasDirectPush = hasDirectPush,
                primaryButtonFg = primaryButtonFg,
                onOpenSetup = { showPlanSetup = true },
                onRequestEndPlan = { showEndPlanConfirm = true },
                onExtendOpenEndPlan = onExtendOpenEndPlan,
                onOpenCoachChat = { activeSubTab = 1 },
                onSelectCalendarDate = onSelectCalendarDate,
                onSelectPlannedWorkout = onSelectPlannedWorkout,
                onOpenRescheduleDialog = onOpenRescheduleDialog,
                onMoveOrSwapWorkout = onRescheduleWorkout,
                onDeletePlannedWorkout = onDeletePlannedWorkout,
                onToggleWorkoutCompleted = onToggleWorkoutCompleted,
                onStartStrengthTimer = { target -> activeStrengthTimerTarget = target },
                onRestoreDailyWorkout = onRestoreDailyWorkout,
                onClearAllPlannedWorkouts = onClearAllPlannedWorkouts,
                onSendWorkoutToWatch = onSendWorkoutToWatch,
                onSelectPreviewStep = onSelectPreviewStep,
                onSelectSuggestion = onSelectSuggestion,
                onSelectDailySuggestionSport = onSelectDailySuggestionSport,
                onSelectGuidanceMode = onSelectGuidanceMode,
                onSelectCyclingGuidanceMode = onSelectCyclingGuidanceMode,
                onUpdateCyclingFtp = onUpdateCyclingFtp,
                onApplyPaceRecommendation = onApplyPaceRecommendation,
                onDismissPaceRecommendation = onDismissPaceRecommendation,
                onSendWeekToWatch = onSendWeekToWatch,
                onOpenAddManualWorkout = { dateStr -> manualAddTargetDate = dateStr },
                onDismissStatusBanner = onDismissStatusBanner,
                modifier = Modifier.weight(1f),
            )
        } else {
            CoachChatSubTab(
                state = state,
                activePlan = activePlan,
                hasDirectPush = hasDirectPush,
                primaryButtonFg = primaryButtonFg,
                onSendChatMessage = onSendChatMessage,
                onClearCoachChat = onClearCoachChat,
                onSendWorkoutToWatch = onSendWorkoutToWatch,
                onSelectWorkoutInPlan = { dateStr ->
                    onSelectCalendarDate(dateStr)
                    activeSubTab = 0
                },
                onOpenPlanSetup = { showPlanSetup = true },
                modifier = Modifier.weight(1f),
            )
        }
    }

    // DIALOG: MANUELLES TRAINING HINZUFÜGEN (Day-to-Day)
    manualAddTargetDate?.let { targetDate ->
        AddManualWorkoutDialog(
            dateStr = targetDate,
            todayHealth = state.todayHealth ?: state.activeDayHealth,
            recentActivities = state.activities,
            onDismiss = { manualAddTargetDate = null },
            onConfirm = { req ->
                manualAddTargetDate = null
                onAddManualWorkout(req)
            },
        )
    }

    // DIALOG: PLAN BEENDEN BESTÄTIGUNG
    if (showEndPlanConfirm && activePlan != null) {
        AlertDialog(
            onDismissRequest = { showEndPlanConfirm = false },
            title = {
                Text("Trainingsplan beenden?", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            },
            text = {
                Text(
                    text = "Alle geplanten Einheiten von „${activePlan.name}“ werden aus dem Kalender entfernt und du wechselst zurück in den Day-to-Day Modus.",
                    fontSize = 13.sp,
                    color = TextSecondary,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showEndPlanConfirm = false
                        onClearTrainingPlan()
                    },
                ) {
                    Text("Beenden", color = HeartCrimson, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEndPlanConfirm = false }) {
                    Text("Abbrechen", color = TextSecondary)
                }
            },
            containerColor = SurfaceCard,
        )
    }

    // DIALOG: TRAINING VERSCHIEBEN ODER TAUSCHEN (vor- und rückwärts ab heute)
    val rescheduleTarget = state.workoutToReschedule
    if (rescheduleTarget != null) {
        val today = LocalDate.now()
        val targetBase = runCatching { LocalDate.parse(rescheduleTarget.scheduledDate) }.getOrDefault(today)
        val rangeStart = maxOf(today, targetBase.minusDays(6))
        val rangeEnd = targetBase.plusDays(7)
        val daysOptions = generateSequence(rangeStart) { it.plusDays(1) }
            .takeWhile { !it.isAfter(rangeEnd) }
            .toList()

        AlertDialog(
            onDismissRequest = onCloseRescheduleDialog,
            title = {
                Text("Verschieben oder tauschen", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Neuer Tag für „${rescheduleTarget.workout.title}“:",
                        fontSize = 12.sp,
                        color = TextSecondary,
                    )
                    daysOptions.forEach { date ->
                        val dateStr = date.toString()
                        val isCurrentDay = dateStr == rescheduleTarget.scheduledDate
                        val existingOther = state.plannedWorkouts.firstOrNull {
                            it.scheduledDate == dateStr &&
                                it.id != rescheduleTarget.id &&
                                it.workout.sportType.equals(rescheduleTarget.workout.sportType, ignoreCase = true)
                        } ?: state.plannedWorkouts.firstOrNull {
                            it.scheduledDate == dateStr && it.id != rescheduleTarget.id
                        }
                        val dayLabel = when (date) {
                            today -> "Heute (${shortDayName(date.dayOfWeek)})"
                            today.plusDays(1) -> "Morgen (${shortDayName(date.dayOfWeek)})"
                            else -> fullDayName(date.dayOfWeek)
                        }
                        val formattedDate = date.format(DateTimeFormatter.ofPattern("d. MMM"))

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isCurrentDay) GarminCyan.copy(alpha = 0.14f) else SurfaceCardElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = if (isCurrentDay) 1.dp else 0.5.dp,
                                    color = if (isCurrentDay) GarminCyan else SurfaceBorder,
                                    shape = RoundedCornerShape(10.dp),
                                )
                                .clickable { onRescheduleWorkout(rescheduleTarget, dateStr) },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "$dayLabel, $formattedDate",
                                        fontSize = 13.sp,
                                        fontWeight = if (isCurrentDay) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isCurrentDay) GarminCyan else TextPrimary,
                                    )
                                    if (!isCurrentDay && existingOther != null) {
                                        Text(
                                            text = "Tauschen: ${existingOther.workout.title}",
                                            fontSize = 10.sp,
                                            color = SolarAmber,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                if (isCurrentDay) {
                                    Text("Aktuell", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = GarminCyan)
                                } else if (existingOther != null) {
                                    Text("Tausch", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = SolarAmber)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = onCloseRescheduleDialog) {
                    Text("Abbrechen", color = TextSecondary)
                }
            },
            containerColor = SurfaceCard,
        )
    }

    activeStrengthTimerTarget?.let { target ->
        StrengthWorkoutTimerDialog(
            plannedItem = target,
            workout = target.workout,
            onDismiss = { activeStrengthTimerTarget = null },
            onFinishAndMarkCompleted = {
                onMarkWorkoutCompleted(target)
                activeStrengthTimerTarget = null
            },
        )
    }
}

@Composable
private fun TrainingPlanSubTab(
    state: GarminDashboardState,
    activePlan: TrainingPlan?,
    hasDirectPush: Boolean,
    primaryButtonFg: Color,
    onOpenSetup: () -> Unit,
    onRequestEndPlan: () -> Unit,
    onExtendOpenEndPlan: () -> Unit,
    onOpenCoachChat: () -> Unit,
    onSelectCalendarDate: (String) -> Unit,
    onSelectPlannedWorkout: (String, String) -> Unit,
    onOpenRescheduleDialog: (PlannedWorkout) -> Unit,
    onMoveOrSwapWorkout: (PlannedWorkout, String) -> Unit,
    onDeletePlannedWorkout: (String, String) -> Unit,
    onToggleWorkoutCompleted: (String) -> Unit,
    onStartStrengthTimer: (PlannedWorkout) -> Unit = {},
    onRestoreDailyWorkout: (String) -> Unit,
    onClearAllPlannedWorkouts: () -> Unit,
    onSendWorkoutToWatch: (StructuredWorkout) -> Unit,
    onSelectPreviewStep: (Int) -> Unit,
    onSelectSuggestion: (Int) -> Unit,
    onSelectDailySuggestionSport: (DailySuggestionSport) -> Unit,
    onSelectGuidanceMode: (TargetGuidanceMode) -> Unit,
    onSelectCyclingGuidanceMode: (CyclingGuidanceMode) -> Unit,
    onUpdateCyclingFtp: (Int) -> Unit,
    onApplyPaceRecommendation: () -> Unit,
    onDismissPaceRecommendation: () -> Unit,
    onSendWeekToWatch: (String) -> Unit,
    onOpenAddManualWorkout: (String) -> Unit,
    onDismissStatusBanner: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val plannedItem = state.selectedDayPlannedWorkout
    val displayedWorkout = plannedItem?.workout ?: state.activeWorkout
    val todayStr = LocalDate.now().toString()
    val isViewingDailySuggestion = activePlan == null && plannedItem?.id == "daily-suggested-today"
    val activeDailySuggestionPlanned = state.activeWorkout?.let {
        PlannedWorkout(
            id = "daily-suggested-today",
            scheduledDate = todayStr,
            workout = it,
        )
    }
    var showAlternativeSuggestions by remember { mutableStateOf(false) }
    var previewingAlternativeSuggestion by remember { mutableStateOf(false) }
    var isDraggingCard by remember { mutableStateOf(false) }

    LaunchedEffect(state.selectedCalendarDate, state.selectedPlannedWorkoutId, activePlan?.id) {
        previewingAlternativeSuggestion = false
    }

    val isExpandedTablet = isExpandedTabletWidth()

    val leftPaneContent: @Composable () -> Unit = {
        // 1. STATUS / RUNNA-PLAN-HEADER
        TrainingPlanStatusCard(
            activePlan = activePlan,
            todayHealth = state.todayHealth ?: state.activeDayHealth,
            plannedWorkouts = state.plannedWorkouts,
            activities = state.activities,
            onOpenWizard = onOpenSetup,
            onRequestEndPlan = onRequestEndPlan,
            onExtendOpenEndPlan = onExtendOpenEndPlan,
            onClearAllPlanned = onClearAllPlannedWorkouts,
            onJumpToWeek = { startDate -> onSelectCalendarDate(startDate) },
            onOpenCoachChat = onOpenCoachChat,
            primaryButtonFg = primaryButtonFg,
        )

        // Status-Banner
        state.statusBannerMessage?.let { banner ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = GarminCyan.copy(alpha = if (GarminThemeState.isLightMode) 0.10f else 0.16f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = banner,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .clickable { onDismissStatusBanner() },
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Hinweis schließen",
                            tint = TextSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }

        // 2. STRENGE SOLL-IST PACE-EMPFEHLUNG
        state.paceRecommendation?.let { rec ->
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SurfaceCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(0.5.dp, SurfaceBorder, RoundedCornerShape(20.dp)),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = null,
                            tint = GarminCyan,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = rec.headline,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                        )
                    }
                    Text(text = rec.rationale, fontSize = 12.sp, color = TextSecondary, lineHeight = 17.sp)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        rec.matchedComparisons.forEach { cmp ->
                            val deltaSign = if (cmp.deltaSecPerKm > 0) "+${cmp.deltaSecPerKm}" else "${cmp.deltaSecPerKm}"
                            Text(
                                text = "• ${cmp.date.takeLast(5)} ${cmp.plannedTitle}: Soll ${cmp.formatSecPace(cmp.plannedPaceSecKm)} → GAP ${cmp.formatSecPace(cmp.actualGapPaceSecKm)} ($deltaSign s/km, Ø ${cmp.actualAvgHr} bpm)",
                                fontSize = 11.sp,
                                color = TextSecondary,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = onApplyPaceRecommendation,
                            colors = ButtonDefaults.buttonColors(containerColor = GarminCyan, contentColor = primaryButtonFg),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = if (rec.affectedFutureWorkoutsCount > 0) {
                                    "Übernehmen (${rec.affectedFutureWorkoutsCount} Einheiten)"
                                } else {
                                    "Zielpace übernehmen"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        TextButton(onClick = onDismissPaceRecommendation) {
                            Text("Ignorieren", fontSize = 12.sp, color = TextSecondary)
                        }
                    }
                }
            }
        }

        // 3. SEITLICH DURCHWISCHBARER WOCHENKALENDER
        TrainingWeekCalendarCard(
            state = state,
            activePlan = activePlan,
            selectedDate = state.selectedCalendarDate,
            selectedWorkoutId = plannedItem?.id,
            hasDirectPush = hasDirectPush,
            primaryButtonFg = primaryButtonFg,
            onSelectCalendarDate = onSelectCalendarDate,
            onSelectPlannedWorkout = onSelectPlannedWorkout,
            onMoveOrSwapWorkout = onMoveOrSwapWorkout,
            onDraggingChanged = { isDraggingCard = it },
            onDeletePlannedWorkout = onDeletePlannedWorkout,
            onToggleWorkoutCompleted = onToggleWorkoutCompleted,
            onRestoreDailyWorkout = onRestoreDailyWorkout,
            onSendWeekToWatch = onSendWeekToWatch,
            onOpenAddManualWorkout = onOpenAddManualWorkout,
        )

        // 4. TAGESVORSCHLÄGE (nur wenn heute der Tagesvorschlag selbst aktiv ist – nicht bei manuellen/geplanten Trainings!)
        if (isViewingDailySuggestion && state.dailySuggestions.isNotEmpty()) {
            DailySuggestionsCard(
                state = state,
                onSelectSuggestion = onSelectSuggestion,
                onSelectSport = onSelectDailySuggestionSport,
                onSelectGuidanceMode = onSelectGuidanceMode,
                onSelectCyclingGuidanceMode = onSelectCyclingGuidanceMode,
                onUpdateCyclingFtp = onUpdateCyclingFtp,
            )
        }

    }
    val altSuggestionsContent: @Composable () -> Unit = {
        // 6. ALTERNATIVE TAGESVORSCHLÄGE (klappbar unter den Details bei aktivem Plan, manuellem Training oder Ruhetag)
        if (!isViewingDailySuggestion && state.dailySuggestions.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SurfaceCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(0.5.dp, SurfaceBorder, RoundedCornerShape(16.dp))
                    .clickable {
                        showAlternativeSuggestions = !showAlternativeSuggestions
                        if (!showAlternativeSuggestions) {
                            previewingAlternativeSuggestion = false
                        }
                    },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Alternative Tagesvorschläge",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                        )
                        Text(
                            text = "${state.dailySuggestions.size} flexible Optionen · Laufen, Rennrad & Kraft",
                            fontSize = 11.sp,
                            color = TextSecondary,
                        )
                    }
                    Icon(
                        imageVector = if (showAlternativeSuggestions) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = TextSecondary,
                    )
                }
            }
            if (showAlternativeSuggestions) {
                DailySuggestionsCard(
                    state = state,
                    onSelectSuggestion = { idx ->
                        onSelectSuggestion(idx)
                        previewingAlternativeSuggestion = true
                    },
                    onSelectSport = { sport ->
                        onSelectDailySuggestionSport(sport)
                        previewingAlternativeSuggestion = true
                    },
                    onSelectGuidanceMode = onSelectGuidanceMode,
                    onSelectCyclingGuidanceMode = onSelectCyclingGuidanceMode,
                    onUpdateCyclingFtp = onUpdateCyclingFtp,
                )
                if (!isExpandedTablet && activeDailySuggestionPlanned != null) {
                    SelectedWorkoutDetailsCard(
                        plannedItem = activeDailySuggestionPlanned,
                        workout = activeDailySuggestionPlanned.workout,
                        guidanceMode = state.targetGuidanceMode,
                        cyclingGuidanceMode = state.cyclingGuidanceMode,
                        ftpWatts = state.cyclingFtpWatts,
                        recentActivities = state.activities,
                        hasDirectPush = hasDirectPush,
                        activePreviewStepIndex = state.activePreviewStepIndex,
                        primaryButtonFg = primaryButtonFg,
                        onSelectGuidanceMode = onSelectGuidanceMode,
                        onSelectCyclingGuidanceMode = onSelectCyclingGuidanceMode,
                        onUpdateCyclingFtp = onUpdateCyclingFtp,
                        onOpenRescheduleDialog = onOpenRescheduleDialog,
                        onToggleWorkoutCompleted = onToggleWorkoutCompleted,
                        onStartStrengthTimer = onStartStrengthTimer,
                        onSendWorkoutToWatch = onSendWorkoutToWatch,
                        onSelectPreviewStep = onSelectPreviewStep,
                    )
                }
            }
        }

    }

    if (isExpandedTablet) {
        Row(
            modifier = modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(0.48f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState(), enabled = !isDraggingCard),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                leftPaneContent()
                altSuggestionsContent()
                Spacer(modifier = Modifier.height(20.dp))
            }
            Column(
                modifier = Modifier
                    .weight(0.52f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                val tabletDetailPlanned = if (showAlternativeSuggestions && previewingAlternativeSuggestion && activeDailySuggestionPlanned != null) {
                    activeDailySuggestionPlanned
                } else {
                    plannedItem
                }
                val tabletDetailWorkout = tabletDetailPlanned?.workout ?: displayedWorkout
                if (tabletDetailPlanned != null && tabletDetailWorkout != null) {
                    SelectedWorkoutDetailsCard(
                        plannedItem = tabletDetailPlanned,
                        workout = tabletDetailWorkout,
                        guidanceMode = state.targetGuidanceMode,
                        cyclingGuidanceMode = state.cyclingGuidanceMode,
                        ftpWatts = state.cyclingFtpWatts,
                        recentActivities = state.activities,
                        hasDirectPush = hasDirectPush,
                        activePreviewStepIndex = state.activePreviewStepIndex,
                        primaryButtonFg = primaryButtonFg,
                        onSelectGuidanceMode = onSelectGuidanceMode,
                        onSelectCyclingGuidanceMode = onSelectCyclingGuidanceMode,
                        onUpdateCyclingFtp = onUpdateCyclingFtp,
                        onOpenRescheduleDialog = onOpenRescheduleDialog,
                        onToggleWorkoutCompleted = onToggleWorkoutCompleted,
                        onStartStrengthTimer = onStartStrengthTimer,
                        onSendWorkoutToWatch = onSendWorkoutToWatch,
                        onSelectPreviewStep = onSelectPreviewStep,
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SurfaceCard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(0.5.dp, SurfaceBorder, RoundedCornerShape(20.dp)),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.CalendarToday, null, tint = TextMuted, modifier = Modifier.size(28.dp))
                            Text(
                                text = "Ruhetag · ${formatShortDateWithDay(state.selectedCalendarDate)}",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary,
                            )
                            Text(
                                text = "Wähle links eine geplante Einheit oder füge über + ein manuelles Training hinzu.",
                                fontSize = 12.sp,
                                color = TextSecondary,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState(), enabled = !isDraggingCard),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            leftPaneContent()
        // 5. DETAILS & SCHRITTE DES AUSGEWÄHLTEN WORKOUTS
        if (plannedItem != null && displayedWorkout != null) {
            SelectedWorkoutDetailsCard(
                plannedItem = plannedItem,
                workout = displayedWorkout,
                guidanceMode = state.targetGuidanceMode,
                cyclingGuidanceMode = state.cyclingGuidanceMode,
                ftpWatts = state.cyclingFtpWatts,
                recentActivities = state.activities,
                hasDirectPush = hasDirectPush,
                activePreviewStepIndex = state.activePreviewStepIndex,
                primaryButtonFg = primaryButtonFg,
                onSelectGuidanceMode = onSelectGuidanceMode,
                onSelectCyclingGuidanceMode = onSelectCyclingGuidanceMode,
                onUpdateCyclingFtp = onUpdateCyclingFtp,
                onOpenRescheduleDialog = onOpenRescheduleDialog,
                onToggleWorkoutCompleted = onToggleWorkoutCompleted,
                onStartStrengthTimer = onStartStrengthTimer,
                onSendWorkoutToWatch = onSendWorkoutToWatch,
                onSelectPreviewStep = onSelectPreviewStep,
            )
        }

            altSuggestionsContent()
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun CoachChatSubTab(
    state: GarminDashboardState,
    activePlan: TrainingPlan?,
    hasDirectPush: Boolean,
    primaryButtonFg: Color,
    onSendChatMessage: (String) -> Unit,
    onClearCoachChat: () -> Unit,
    onSendWorkoutToWatch: (StructuredWorkout) -> Unit,
    onSelectWorkoutInPlan: (String) -> Unit,
    onOpenPlanSetup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var chatInput by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    // Scrollt automatisch zur neuesten Nachricht / Lade-Anzeige
    val itemCount = state.coachChatMessages.size + if (state.isCoachResponding) 1 else 0
    LaunchedEffect(itemCount) {
        if (itemCount > 0) {
            listState.animateScrollToItem(itemCount - 1)
        }
    }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxWidth(),
    ) {
    Column(modifier = Modifier.fillMaxSize().widthIn(max = 860.dp)) {
        // Kompakter Status-Streifen
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f),
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (state.apiConfig.geminiApiKey.isNotBlank()) EpixEmerald.copy(alpha = 0.14f) else SolarAmber.copy(alpha = 0.14f),
                ) {
                    Text(
                        text = if (state.apiConfig.geminiApiKey.isNotBlank()) state.apiConfig.geminiModel else "Lokal",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (state.apiConfig.geminiApiKey.isNotBlank()) EpixEmerald else SolarAmber,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                activePlan?.let { p ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = SurfaceCardElevated,
                    ) {
                        Text(
                            text = p.name,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }
            if (state.coachChatMessages.isNotEmpty()) {
                IconButton(
                    onClick = onClearCoachChat,
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Chat leeren",
                        tint = TextMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        // Scrollbare Chat-Fläche mit fester Höhe (wächst NIEMALS nach unten aus!)
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = SurfaceCard,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .border(0.5.dp, SurfaceBorder, RoundedCornerShape(20.dp)),
        ) {
            if (state.coachChatMessages.isEmpty() && !state.isCoachResponding) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = GarminCyan.copy(alpha = 0.14f),
                        modifier = Modifier.size(48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = GarminCyan,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Dein persönlicher KI-Coach",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Für spontane Änderungen (z. B. nach einer Rad-Ausfahrt), HRV-Fragen oder gezielte Einzel-Workouts. Für komplette mehrwöchige Pläne nutze den geführten Plan-Assistenten.",
                        fontSize = 12.sp,
                        color = TextSecondary,
                        lineHeight = 17.sp,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        listOf(
                            "Ich war gestern spontan Radfahren – Woche anpassen?",
                            "Wie steht meine HRV & Erholung heute?",
                            "Plane mir kommende Woche (3× Lauf + 1× Rad)",
                            "Passe mein Training schonend an die Bandscheibe an",
                        ).forEach { prompt ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SurfaceCardElevated,
                                border = BorderStroke(0.5.dp, SurfaceBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSendChatMessage(prompt) },
                            ) {
                                Text(
                                    text = prompt,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TextPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                )
                            }
                        }
                        if (activePlan == null) {
                            TextButton(
                                onClick = onOpenPlanSetup,
                                modifier = Modifier.align(Alignment.CenterHorizontally),
                            ) {
                                Text(
                                    text = "Geführten Trainingsplan erstellen",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = GarminCyan,
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(state.coachChatMessages, key = { it.id }) { msg ->
                        val isUser = msg.isFromUser
                        val workoutsInMsg = msg.structuredWorkouts.ifEmpty {
                            listOfNotNull(msg.structuredWorkout)
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(
                                    topStart = 16.dp,
                                    topEnd = 16.dp,
                                    bottomStart = if (isUser) 16.dp else 4.dp,
                                    bottomEnd = if (isUser) 4.dp else 16.dp,
                                ),
                                color = if (isUser) {
                                    GarminCyan.copy(alpha = if (GarminThemeState.isLightMode) 0.16f else 0.22f)
                                } else {
                                    SurfaceCardElevated
                                },
                                border = BorderStroke(0.5.dp, SurfaceBorder.copy(alpha = 0.6f)),
                                modifier = Modifier.padding(
                                    start = if (isUser) 36.dp else 0.dp,
                                    end = if (isUser) 0.dp else 20.dp,
                                ),
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = if (isUser) "Du • ${msg.timestampFormatted}" else "Coach • ${msg.timestampFormatted}",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isUser) GarminCyan else TextSecondary,
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = parseMarkdownToAnnotatedString(msg.text),
                                        fontSize = 13.sp,
                                        letterSpacing = 0.sp,
                                        color = TextPrimary,
                                        lineHeight = 19.sp,
                                    )

                                    if (workoutsInMsg.size > 1) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        MultiWorkoutBatchCard(
                                            workouts = workoutsInMsg,
                                            recentActivities = state.activities,
                                            hasDirectPush = hasDirectPush,
                                            onSendSingle = onSendWorkoutToWatch,
                                            onSelectDate = onSelectWorkoutInPlan,
                                        )
                                    } else if (workoutsInMsg.size == 1) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        SingleWorkoutChatCard(
                                            workout = workoutsInMsg.first(),
                                            recentActivities = state.activities,
                                            hasDirectPush = hasDirectPush,
                                            onSendWorkoutToWatch = onSendWorkoutToWatch,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (state.isCoachResponding) {
                        item(key = "coach-typing") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = GarminCyan,
                                )
                                Text(
                                    text = "Coach analysiert deine Biomarker...",
                                    fontSize = 11.sp,
                                    color = TextSecondary,
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Fixierte Eingabeleiste direkt unten / bündig über Tastatur
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            OutlinedTextField(
                value = chatInput,
                onValueChange = { chatInput = it },
                placeholder = {
                    Text(
                        "Frage, Anpassung oder Wunsch...",
                        fontSize = 13.sp,
                        letterSpacing = 0.sp,
                        color = TextMuted,
                    )
                },
                textStyle = TextStyle(fontSize = 13.sp, letterSpacing = 0.sp, color = TextPrimary),
                shape = RoundedCornerShape(16.dp),
                minLines = 1,
                maxLines = 3,
                modifier = Modifier.weight(1f),
            )
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (chatInput.isNotBlank() && !state.isCoachResponding) GarminCyan else SurfaceCardElevated,
                modifier = Modifier
                    .size(52.dp)
                    .clickable(enabled = chatInput.isNotBlank() && !state.isCoachResponding) {
                        val msg = chatInput.trim()
                        if (msg.isNotBlank()) {
                            onSendChatMessage(msg)
                            chatInput = ""
                        }
                    },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Senden",
                        tint = if (chatInput.isNotBlank() && !state.isCoachResponding) primaryButtonFg else TextMuted,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
    }
}

@Composable
private fun TrainingPlanStatusCard(
    activePlan: TrainingPlan?,
    todayHealth: DailyHealthSummary,
    plannedWorkouts: List<PlannedWorkout>,
    activities: List<GarminActivity>,
    onOpenWizard: () -> Unit,
    onRequestEndPlan: () -> Unit,
    onExtendOpenEndPlan: () -> Unit,
    onClearAllPlanned: () -> Unit,
    onJumpToWeek: (String) -> Unit,
    onOpenCoachChat: () -> Unit,
    primaryButtonFg: Color,
) {
    var showAllWeeks by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SurfaceCard,
        modifier = Modifier
            .fillMaxWidth()
            .border(0.5.dp, SurfaceBorder, RoundedCornerShape(20.dp)),
    ) {
        if (activePlan == null) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(EpixEmerald)
                            )
                            Text(
                                text = "Day-to-Day Modus",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary,
                            )
                        }
                        Text(
                            text = if (plannedWorkouts.isNotEmpty()) {
                                "${plannedWorkouts.size} geplante Einheiten im Kalender"
                            } else {
                                "Starte einen strukturierten Plan (Laufen, optional Rennrad & Kraft) nach Daniels / Pfitzinger / 80-20."
                            },
                            fontSize = 11.sp,
                            color = TextSecondary,
                            lineHeight = 15.sp,
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onOpenWizard,
                        colors = ButtonDefaults.buttonColors(containerColor = GarminCyan, contentColor = primaryButtonFg),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Trainingsplan erstellen", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    if (plannedWorkouts.isNotEmpty()) {
                        TextButton(onClick = onClearAllPlanned) {
                            Text("Leeren", fontSize = 12.sp, color = TextMuted)
                        }
                    }
                }
            }
        } else {
            val today = LocalDate.now()
            val raceLocalDate = runCatching { LocalDate.parse(activePlan.raceDate) }.getOrNull()
            val daysUntilRace = raceLocalDate?.let { ChronoUnit.DAYS.between(today, it) } ?: 0L
            val weeksUntilRace = ((daysUntilRace + 6) / 7).coerceAtLeast(0L)
            val currentWeek = activePlan.weeks.firstOrNull {
                today.toString() >= it.startDate && today.toString() <= it.endDate
            } ?: activePlan.weeks.firstOrNull()

            // Fortschritt der aktuellen Woche (erledigte Einheiten)
            val currentWeekPlanned = currentWeek?.let { wk ->
                plannedWorkouts.filter { it.scheduledDate >= wk.startDate && it.scheduledDate <= wk.endDate }
            }.orEmpty()
            val completedThisWeek = currentWeekPlanned.count { pw ->
                pw.isCompleted || activities.any { it.date == pw.scheduledDate && it.matchesPlannedSport(pw.workout.sportType) }
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Flag,
                                contentDescription = null,
                                tint = GarminCyan,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = activePlan.name,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        val raceFmt = raceLocalDate?.format(DateTimeFormatter.ofPattern("d. MMM yyyy")) ?: activePlan.raceDate
                        Text(
                            text = if (activePlan.isOpenEnd) {
                                "Open-End · Fortlaufende 3:1 Mesozyklen (${activePlan.totalWeeks} Wo. Horizont)"
                            } else {
                                "${activePlan.goalDistance.label} • Ziel $raceFmt ($weeksUntilRace Wo.)"
                            },
                            fontSize = 11.sp,
                            color = TextSecondary,
                        )
                    }

                    currentWeek?.let { wk ->
                        val pColor = phaseColor(wk.phase)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = pColor.copy(alpha = 0.14f),
                        ) {
                            Text(
                                text = "W${wk.weekNumber}/${activePlan.totalWeeks} · ${wk.phase.shortLabel}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = pColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                // Sportarten-Mix Pills + Wochenfortschritt
                val isCyclingPlan = activePlan.primarySport == PlanPrimarySport.CYCLING
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (isCyclingPlan) {
                        Surface(shape = RoundedCornerShape(6.dp), color = EpixEmerald.copy(alpha = 0.12f)) {
                            Text(
                                text = "${activePlan.sessionsPerWeek}× Rad",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = EpixEmerald,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            )
                        }
                        Surface(shape = RoundedCornerShape(6.dp), color = ReadinessGreen.copy(alpha = 0.14f)) {
                            Text(
                                text = if (activePlan.cyclingGuidanceMode == CyclingGuidanceMode.POWER) {
                                    "FTP ${activePlan.ftpWatts} W"
                                } else {
                                    "HF −5 bpm"
                                },
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ReadinessGreen,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            )
                        }
                        if (activePlan.crossRunSessionsPerWeek > 0) {
                            Surface(shape = RoundedCornerShape(6.dp), color = GarminCyan.copy(alpha = 0.12f)) {
                                Text(
                                    text = "${activePlan.crossRunSessionsPerWeek}× Lauf (${activePlan.crossRunDurationMinutes}m)",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = GarminCyan,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                )
                            }
                        }
                    } else {
                        Surface(shape = RoundedCornerShape(6.dp), color = GarminCyan.copy(alpha = 0.12f)) {
                            Text(
                                text = "${activePlan.sessionsPerWeek}× Lauf",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = GarminCyan,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            )
                        }
                        if (activePlan.cyclingSessionsPerWeek > 0) {
                            Surface(shape = RoundedCornerShape(6.dp), color = EpixEmerald.copy(alpha = 0.12f)) {
                                Text(
                                    text = "${activePlan.cyclingSessionsPerWeek}× Rad (${activePlan.cyclingDurationMinutes}m)",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = EpixEmerald,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                    if (activePlan.strengthSessionsPerWeek > 0) {
                        Surface(shape = RoundedCornerShape(6.dp), color = HrvViolet.copy(alpha = 0.12f)) {
                            Text(
                                text = "${activePlan.strengthSessionsPerWeek}× Kraft",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = HrvViolet,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            )
                        }
                    }
                    if (currentWeekPlanned.isNotEmpty()) {
                        Surface(shape = RoundedCornerShape(6.dp), color = SurfaceCardElevated) {
                            Text(
                                text = "$completedThisWeek/${currentWeekPlanned.size} diese Wo.",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextSecondary,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            )
                        }
                    }
                    Surface(shape = RoundedCornerShape(6.dp), color = SurfaceCardElevated) {
                        Text(
                            text = "${activePlan.progressionStyle.label.substringBefore(" ")} · ${activePlan.difficultyLevel.label}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        )
                    }
                }

                // Kompakte Endzeit-/Leistungsprognose (Laufen) bzw. Volumen-Progression (Rennrad)
                if (isCyclingPlan) {
                    val startBikeMin = activePlan.weeks.firstOrNull()?.targetCyclingMinutes ?: 0
                    val peakBikeMin = activePlan.weeks.filter { !it.isDeload }.maxOfOrNull { it.targetCyclingMinutes } ?: startBikeMin
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.DirectionsBike, null, tint = EpixEmerald, modifier = Modifier.size(13.dp))
                        Text(
                            text = "Rad-Umfang: ~${formatHoursMinutes(startBikeMin)} → Peak ~${formatHoursMinutes(peakBikeMin)} / Wo.",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextSecondary,
                        )
                    }
                } else {
                    val statusForecast = remember(activePlan, todayHealth.date, activities.size) {
                        val pz = calculateDynamicPaceZones(todayHealth, activities)
                        TrainingPlanGenerator.forecastPlanPerformance(
                            goalDistance = activePlan.goalDistance,
                            totalWeeks = activePlan.totalWeeks,
                            sessionsPerWeek = activePlan.sessionsPerWeek,
                            paceZones = pz,
                            cyclingSessionsPerWeek = activePlan.cyclingSessionsPerWeek,
                            strengthSessionsPerWeek = activePlan.strengthSessionsPerWeek,
                            progressionStyle = activePlan.progressionStyle,
                            difficultyLevel = activePlan.difficultyLevel,
                            focusPriority = activePlan.focusPriority,
                            constraintNote = activePlan.constraintNote,
                            targetTimeMinutes = activePlan.targetTimeMinutes,
                            isOpenEnd = activePlan.isOpenEnd,
                            todayHealth = todayHealth,
                            recentActivities = activities,
                            cyclingDurationMinutes = activePlan.cyclingDurationMinutes,
                        )
                    }
                    val statusForecastText = if (statusForecast.projectedFastMinutes != null && statusForecast.projectedConservativeMinutes != null) {
                        "Prognose Plan-Ende: ${TrainingPlanGenerator.formatDurationHoursMin(statusForecast.projectedFastMinutes)} – ${TrainingPlanGenerator.formatDurationHoursMin(statusForecast.projectedConservativeMinutes)}"
                    } else {
                        val projLt = String.format(Locale.US, "%d:%02d", statusForecast.projectedThresholdPaceSecKm / 60, statusForecast.projectedThresholdPaceSecKm % 60)
                        "Prognose (+12W): Schwelle ~$projLt /km · HM ~${TrainingPlanGenerator.formatDurationHoursMin(statusForecast.projectedHmMinutes)}"
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val fcColor = when (statusForecast.realismTier) {
                            GoalRealismTier.UNREALISTIC -> HeartCrimson
                            GoalRealismTier.AMBITIOUS -> SolarAmber
                            else -> EpixEmerald
                        }
                        Icon(Icons.Rounded.Speed, null, tint = fcColor, modifier = Modifier.size(13.dp))
                        Text(
                            text = if (statusForecast.realismTier == GoalRealismTier.UNREALISTIC) {
                                "$statusForecastText (Ziel prüfen)"
                            } else {
                                statusForecastText
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (statusForecast.realismTier == GoalRealismTier.UNREALISTIC) HeartCrimson else TextSecondary,
                        )
                    }
                }

                // 4-Phasen Makrozyklus-Balken
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp)),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        activePlan.weeks.forEach { wk ->
                            val isCurrent = wk.weekNumber == currentWeek?.weekNumber
                            val isPast = currentWeek != null && wk.weekNumber < currentWeek.weekNumber
                            val baseColor = phaseColor(wk.phase)
                            val segmentColor = when {
                                isCurrent -> baseColor
                                isPast -> baseColor.copy(alpha = 0.55f)
                                wk.isDeload -> baseColor.copy(alpha = 0.22f)
                                else -> baseColor.copy(alpha = 0.32f)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(10.dp)
                                    .background(segmentColor)
                                    .then(
                                        if (isCurrent) Modifier.border(1.dp, TextPrimary.copy(alpha = 0.85f))
                                        else Modifier
                                    )
                                    .clickable { onJumpToWeek(wk.startDate) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        TrainingPhase.entries.forEach { phase ->
                            val count = activePlan.weeks.count { it.phase == phase }
                            if (count > 0) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(phaseColor(phase))
                                    )
                                    Text(
                                        text = "${phase.shortLabel} ${count}W",
                                        fontSize = 10.sp,
                                        color = TextSecondary,
                                    )
                                }
                            }
                        }
                    }
                }

                // Aktionen
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = { showAllWeeks = !showAllWeeks },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Icon(
                            imageVector = if (showAllWeeks) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = GarminCyan,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("Alle Wochen", fontSize = 11.sp, color = GarminCyan, fontWeight = FontWeight.SemiBold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (activePlan.isOpenEnd) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = EpixEmerald.copy(alpha = 0.14f),
                                modifier = Modifier.clickable { onExtendOpenEndPlan() },
                            ) {
                                Text(
                                    text = "+4 Wo.",
                                    fontSize = 11.sp,
                                    color = EpixEmerald,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                        TextButton(
                            onClick = onOpenCoachChat,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text("Anpassen", fontSize = 11.sp, color = TextPrimary, fontWeight = FontWeight.Medium)
                        }
                        TextButton(
                            onClick = onOpenWizard,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text("Neu", fontSize = 11.sp, color = GarminCyan, fontWeight = FontWeight.SemiBold)
                        }
                        TextButton(
                            onClick = onRequestEndPlan,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text("Ende", fontSize = 11.sp, color = TextMuted)
                        }
                    }
                }

                // Klappbare Runna-artige Makrozyklus-Übersicht
                if (showAllWeeks) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(top = 4.dp),
                    ) {
                        activePlan.weeks.forEach { wk ->
                            val isCurrent = wk.weekNumber == currentWeek?.weekNumber
                            val pColor = phaseColor(wk.phase)
                            val wkDateFmt = runCatching {
                                LocalDate.parse(wk.startDate).format(DateTimeFormatter.ofPattern("d.M."))
                            }.getOrDefault(wk.startDate)
                            val meta = buildString {
                                append("~${String.format(Locale.GERMANY, "%.0f km", wk.targetDistanceKm)}")
                                if (wk.targetCyclingMinutes > 0) append(" · ${formatHoursMinutes(wk.targetCyclingMinutes)} Rad")
                                if (wk.strengthSessionCount > 0) append(" · ${wk.strengthSessionCount}× Kraft")
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isCurrent) pColor.copy(alpha = 0.14f) else SurfaceCardElevated,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onJumpToWeek(wk.startDate)
                                        showAllWeeks = false
                                    },
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(pColor)
                                        )
                                        Text(
                                            text = "W${wk.weekNumber} ($wkDateFmt) · ${wk.phase.shortLabel}",
                                            fontSize = 11.sp,
                                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                                            color = if (isCurrent) pColor else TextPrimary,
                                        )
                                        if (wk.isDeload) {
                                            Text("Deload", fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = SolarAmber)
                                        }
                                    }
                                    Text(text = meta, fontSize = 10.sp, color = TextSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FullScreenTrainingPlanSetup(
    initialPlan: TrainingPlan?,
    todayHealth: DailyHealthSummary,
    recentActivities: List<GarminActivity>,
    initialConstraintNote: String,
    initialCyclingGuidanceMode: CyclingGuidanceMode = CyclingGuidanceMode.HEART_RATE,
    initialFtpWatts: Int = 220,
    hasGeminiKey: Boolean,
    onClose: () -> Unit,
    onCreatePlan: (TrainingPlanRequest) -> Unit,
) {
    var step by remember { mutableIntStateOf(0) } // 0=Ziel, 1=Haupttage, 2=Zusatzsport, 3=Profil
    var primarySport by remember {
        mutableStateOf(initialPlan?.primarySport ?: PlanPrimarySport.RUNNING)
    }
    var selectedDistance by remember {
        mutableStateOf(initialPlan?.goalDistance ?: PlanGoalDistance.HALF_MARATHON)
    }
    var isOpenEnd by remember {
        mutableStateOf(
            initialPlan?.isOpenEnd == true ||
                initialPlan?.goalDistance == PlanGoalDistance.SPEED_OPEN_END ||
                initialPlan?.goalDistance == PlanGoalDistance.BIKE_OPEN_END
        )
    }
    var planName by remember {
        mutableStateOf(initialPlan?.name ?: "Wien Halbmarathon")
    }
    var goalAmbition by remember {
        mutableStateOf(initialPlan?.goalAmbition ?: PlanGoalAmbition.TARGET_TIME)
    }
    val paceZones = remember(todayHealth.date, recentActivities.size) {
        calculateDynamicPaceZones(todayHealth, recentActivities)
    }
    var targetTimeMinutes by remember {
        mutableIntStateOf(
            initialPlan?.targetTimeMinutes
                ?: TrainingPlanGenerator.estimateDefaultTargetTimeMinutes(
                    initialPlan?.goalDistance ?: PlanGoalDistance.HALF_MARATHON,
                    paceZones,
                )
                ?: 115
        )
    }
    var totalWeeks by remember {
        mutableIntStateOf(initialPlan?.totalWeeks ?: 16)
    }
    var runSessionsPerWeek by remember {
        mutableIntStateOf(initialPlan?.sessionsPerWeek ?: 3)
    }
    var selectedRunDays by remember {
        mutableStateOf(initialPlan?.trainingDays ?: TrainingPlanGenerator.defaultTrainingDays(3))
    }
    var longRunDay by remember {
        mutableIntStateOf(initialPlan?.longRunDay ?: 7)
    }

    // Rad-Steuerung (HF −5 bpm oder Wattmeter FTP)
    var cyclingGuidanceMode by remember {
        mutableStateOf(initialPlan?.cyclingGuidanceMode ?: initialCyclingGuidanceMode)
    }
    val estimatedFtp = remember(recentActivities.size, initialFtpWatts) {
        TrainingPlanGenerator.estimateDefaultCyclingFtp(recentActivities, fallback = initialFtpWatts)
    }
    var ftpWatts by remember {
        mutableIntStateOf(initialPlan?.ftpWatts ?: estimatedFtp)
    }

    // Zusatzsport: Rennrad (bei Laufplan), Laufen (bei Radplan) & Kraft
    var cyclingSessions by remember {
        mutableIntStateOf(initialPlan?.cyclingSessionsPerWeek ?: 0)
    }
    var cyclingDurationMin by remember {
        mutableIntStateOf(initialPlan?.cyclingDurationMinutes ?: 75)
    }
    var cyclingDays by remember {
        mutableStateOf(
            initialPlan?.cyclingDays?.takeIf { it.isNotEmpty() }
                ?: TrainingPlanGenerator.suggestCrossTrainingDays(selectedRunDays, 1)
        )
    }
    var crossRunSessions by remember {
        mutableIntStateOf(initialPlan?.crossRunSessionsPerWeek ?: 0)
    }
    var crossRunDurationMin by remember {
        mutableIntStateOf(initialPlan?.crossRunDurationMinutes ?: 40)
    }
    var crossRunDays by remember {
        mutableStateOf(
            initialPlan?.crossRunDays?.takeIf { it.isNotEmpty() }
                ?: TrainingPlanGenerator.suggestCrossTrainingDays(selectedRunDays, 1)
        )
    }
    var strengthSessions by remember {
        mutableIntStateOf(initialPlan?.strengthSessionsPerWeek ?: 0)
    }
    var strengthDays by remember {
        mutableStateOf(
            initialPlan?.strengthDays?.takeIf { it.isNotEmpty() }
                ?: TrainingPlanGenerator.suggestCrossTrainingDays(
                    selectedRunDays,
                    1,
                    excludeDays = if (primarySport == PlanPrimarySport.CYCLING) crossRunDays else cyclingDays,
                )
        )
    }

    // Profil
    var terrainProfile by remember {
        mutableStateOf(initialPlan?.terrainProfile ?: PlanTerrainProfile.FLAT)
    }
    var focusPriority by remember {
        mutableStateOf(initialPlan?.focusPriority ?: PlanFocusPriority.BALANCED)
    }
    var progressionStyle by remember {
        mutableStateOf(initialPlan?.progressionStyle ?: PlanProgressionStyle.PROGRESSIVE)
    }
    var difficultyLevel by remember {
        mutableStateOf(initialPlan?.difficultyLevel ?: PlanDifficultyLevel.BALANCED)
    }
    var constraintNote by remember {
        mutableStateOf(initialConstraintNote)
    }
    var askCoachReview by remember {
        mutableStateOf(hasGeminiKey)
    }

    val isCyclingPlan = primarySport == PlanPrimarySport.CYCLING
    val today = LocalDate.now()
    val raceDate = remember(totalWeeks) {
        val thisMonday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        thisMonday.plusWeeks((totalWeeks - 1).toLong()).plusDays(6)
    }
    val raceDatePreview = raceDate.format(DateTimeFormatter.ofPattern("d. MMM yyyy"))
    val allocation = remember(totalWeeks, selectedDistance) {
        TrainingPlanGenerator.calculatePhaseAllocation(totalWeeks, selectedDistance)
    }
    val baselineMin = remember(runSessionsPerWeek, recentActivities) {
        TrainingPlanGenerator.estimateBaselineWeeklyMinutes(recentActivities, runSessionsPerWeek, today)
    }
    val baselineBikeMin = remember(runSessionsPerWeek, recentActivities) {
        TrainingPlanGenerator.estimateBaselineWeeklyCyclingMinutes(recentActivities, runSessionsPerWeek, today)
    }
    val forecast = remember(
        selectedDistance, totalWeeks, runSessionsPerWeek, paceZones,
        cyclingSessions, cyclingDurationMin, strengthSessions, progressionStyle, difficultyLevel,
        focusPriority, constraintNote, targetTimeMinutes, goalAmbition, isOpenEnd,
        todayHealth.date, recentActivities.size,
    ) {
        TrainingPlanGenerator.forecastPlanPerformance(
            goalDistance = selectedDistance,
            totalWeeks = totalWeeks,
            sessionsPerWeek = runSessionsPerWeek,
            paceZones = paceZones,
            cyclingSessionsPerWeek = cyclingSessions,
            strengthSessionsPerWeek = strengthSessions,
            progressionStyle = progressionStyle,
            difficultyLevel = difficultyLevel,
            focusPriority = focusPriority,
            constraintNote = constraintNote,
            targetTimeMinutes = if (goalAmbition == PlanGoalAmbition.TARGET_TIME && !isOpenEnd && selectedDistance.distanceKm > 0f) targetTimeMinutes else null,
            isOpenEnd = isOpenEnd || selectedDistance == PlanGoalDistance.SPEED_OPEN_END || selectedDistance == PlanGoalDistance.BIKE_OPEN_END,
            todayHealth = todayHealth,
            recentActivities = recentActivities,
            cyclingDurationMinutes = cyclingDurationMin,
        )
    }
    val targetPaceStr = if (!isCyclingPlan && selectedDistance.distanceKm > 0f && targetTimeMinutes > 0) {
        val secPerKm = ((targetTimeMinutes * 60f) / selectedDistance.distanceKm).toInt()
        String.format(Locale.US, "%d:%02d /km", secPerKm / 60, secPerKm % 60)
    } else null
    val primaryButtonFg = if (GarminThemeState.isLightMode) Color.White else Color(0xFF001F29)
    val stepTitles = listOf("1 · Ziel", if (isCyclingPlan) "2 · Radtage" else "2 · Laufen", "3 · Zusatzsport", "4 · Profil")
    val setupAccent = if (isCyclingPlan) EpixEmerald else GarminCyan

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier.fillMaxSize(),
    ) {
    Column(modifier = Modifier.fillMaxSize().widthIn(max = 780.dp)) {
        // Header mit Zurück & Fortschritt
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(
                onClick = { if (step > 0) step-- else onClose() },
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Zurück",
                    tint = TextPrimary,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when (step) {
                        0 -> "Was ist dein Ziel?"
                        1 -> if (isCyclingPlan) "Zeitraum & Radtage" else "Zeitraum & Lauftage"
                        2 -> if (isCyclingPlan) "Laufen & Kraft integrieren" else "Rennrad & Kraft integrieren"
                        else -> if (isCyclingPlan) "Profil, Fokus & Hinweise" else "Strecke, Fokus & Hinweise"
                    },
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                )
                Text(
                    text = if (isCyclingPlan) "Polarisiert · Sweet Spot · Coggan-Zonen" else "Daniels · Pfitzinger · 80/20 Methodik",
                    fontSize = 11.sp,
                    color = TextSecondary,
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            stepTitles.forEachIndexed { idx, label ->
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (idx <= step) setupAccent else SurfaceBorder)
                    )
                    Text(
                        text = label,
                        fontSize = 9.sp,
                        fontWeight = if (idx == step) FontWeight.Bold else FontWeight.Medium,
                        color = if (idx == step) setupAccent else TextSecondary,
                        maxLines = 1,
                    )
                }
            }
        }

        // Scrollbarer Schritt-Inhalt
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when (step) {
                0 -> {
                    // Hauptsportart-Umschalter: Laufen | Rennrad
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = SurfaceCard,
                        modifier = Modifier.fillMaxWidth().border(0.5.dp, SurfaceBorder, RoundedCornerShape(18.dp)),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Hauptsportart", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SurfaceCardElevated,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(3.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    PlanPrimarySport.entries.forEach { sport ->
                                        val isSel = primarySport == sport
                                        val sColor = if (sport == PlanPrimarySport.CYCLING) EpixEmerald else GarminCyan
                                        val sIcon = if (sport == PlanPrimarySport.CYCLING) {
                                            Icons.AutoMirrored.Rounded.DirectionsBike
                                        } else {
                                            Icons.AutoMirrored.Rounded.DirectionsRun
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(9.dp),
                                            color = if (isSel) SurfaceCard else Color.Transparent,
                                            shadowElevation = if (isSel) 1.dp else 0.dp,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable {
                                                    if (primarySport != sport) {
                                                        primarySport = sport
                                                        val defaultDist = if (sport == PlanPrimarySport.CYCLING) {
                                                            PlanGoalDistance.BIKE_GRAN_FONDO
                                                        } else {
                                                            PlanGoalDistance.HALF_MARATHON
                                                        }
                                                        selectedDistance = defaultDist
                                                        isOpenEnd = false
                                                        totalWeeks = defaultDist.defaultWeeks
                                                        goalAmbition = if (sport == PlanPrimarySport.CYCLING) {
                                                            PlanGoalAmbition.FINISH
                                                        } else {
                                                            PlanGoalAmbition.TARGET_TIME
                                                        }
                                                        if (sport == PlanPrimarySport.RUNNING) {
                                                            TrainingPlanGenerator.estimateDefaultTargetTimeMinutes(defaultDist, paceZones)?.let {
                                                                targetTimeMinutes = it
                                                            }
                                                        }
                                                        planName = if (sport == PlanPrimarySport.CYCLING) {
                                                            "Gran Fondo Trainingsplan"
                                                        } else {
                                                            "Halbmarathon Trainingsplan"
                                                        }
                                                    }
                                                },
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(vertical = 9.dp),
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Icon(sIcon, null, tint = if (isSel) sColor else TextSecondary, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = sport.label,
                                                    fontSize = 13.sp,
                                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isSel) TextPrimary else TextSecondary,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = SurfaceCard,
                        modifier = Modifier.fillMaxWidth().border(0.5.dp, SurfaceBorder, RoundedCornerShape(18.dp)),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                value = planName,
                                onValueChange = { planName = it },
                                label = { Text("Name deines Ziels / Plans", fontSize = 12.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Text(
                                text = if (isCyclingPlan) "Welches Rad-Ziel planst du?" else "Welche Distanz planst du?",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextSecondary,
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                PlanGoalDistance.entries.filter { it.primarySport == primarySport }.forEach { dist ->
                                    val isSel = selectedDistance == dist
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSel) setupAccent.copy(alpha = 0.16f) else SurfaceCardElevated,
                                        modifier = Modifier
                                            .border(if (isSel) 1.dp else 0.5.dp, if (isSel) setupAccent else SurfaceBorder, RoundedCornerShape(10.dp))
                                            .clickable {
                                                selectedDistance = dist
                                                val distIsOpenEnd = dist == PlanGoalDistance.SPEED_OPEN_END || dist == PlanGoalDistance.BIKE_OPEN_END
                                                isOpenEnd = distIsOpenEnd
                                                totalWeeks = if (distIsOpenEnd) 12 else dist.defaultWeeks.coerceIn(dist.minWeeks, dist.maxWeeks)
                                                if (!isCyclingPlan) {
                                                    TrainingPlanGenerator.estimateDefaultTargetTimeMinutes(dist, paceZones)?.let {
                                                        targetTimeMinutes = it
                                                    }
                                                }
                                                if ((dist == PlanGoalDistance.GENERAL_FITNESS || distIsOpenEnd) && goalAmbition == PlanGoalAmbition.TARGET_TIME) {
                                                    goalAmbition = PlanGoalAmbition.FITNESS
                                                }
                                                if (planName.isBlank() || planName.endsWith("Trainingsplan") || planName == "Grundlagen-Aufbau" || planName == "Schneller werden (Open-End)") {
                                                    planName = when (dist) {
                                                        PlanGoalDistance.GENERAL_FITNESS, PlanGoalDistance.BIKE_BASE -> "Grundlagen-Aufbau"
                                                        PlanGoalDistance.SPEED_OPEN_END, PlanGoalDistance.BIKE_OPEN_END -> "Schneller werden (Open-End)"
                                                        else -> "${dist.label} Trainingsplan"
                                                    }
                                                }
                                            },
                                    ) {
                                        Text(
                                            text = dist.label,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (isSel) setupAccent else TextPrimary,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (isCyclingPlan) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = SurfaceCard,
                            modifier = Modifier.fillMaxWidth().border(0.5.dp, SurfaceBorder, RoundedCornerShape(18.dp)),
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                CyclingGuidanceSelector(
                                    cyclingGuidanceMode = cyclingGuidanceMode,
                                    ftpWatts = ftpWatts,
                                    onSelectMode = { cyclingGuidanceMode = it },
                                    onUpdateFtp = { ftpWatts = it.coerceIn(100, 500) },
                                )
                                val peakMult = when (difficultyLevel) {
                                    PlanDifficultyLevel.RELAXED -> 1.15f
                                    PlanDifficultyLevel.BALANCED -> 1.28f
                                    PlanDifficultyLevel.CHALLENGING -> 1.40f
                                }
                                val estPeakBikeMin = (baselineBikeMin * peakMult).toInt().coerceAtLeast(baselineBikeMin + 20)
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = EpixEmerald.copy(alpha = if (GarminThemeState.isLightMode) 0.08f else 0.14f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(0.6.dp, EpixEmerald.copy(alpha = 0.40f), RoundedCornerShape(12.dp)),
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.AutoMirrored.Rounded.DirectionsBike, null, tint = EpixEmerald, modifier = Modifier.size(14.dp))
                                            Text("Umfangs-Vorschau (Basis → Peak)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = EpixEmerald)
                                        }
                                        Text(
                                            text = "Start ~${formatHoursMinutes(baselineBikeMin)}/Wo. → Peak ~${formatHoursMinutes(estPeakBikeMin)}/Wo. (${if (isOpenEnd) "3:1 Open-End" else "$totalWeeks Wochen"}).",
                                            fontSize = 11.sp,
                                            color = TextPrimary,
                                        )
                                        Text(
                                            text = if (cyclingGuidanceMode == CyclingGuidanceMode.POWER) {
                                                "Intervalle & Long Rides werden über Coggan-Wattzonen (FTP $ftpWatts W) gesteuert."
                                            } else {
                                                "Steuerung über kalibrierte Rad-Herzfrequenz (−5 bpm Offset gegenüber Laufen)."
                                            },
                                            fontSize = 10.sp,
                                            color = TextSecondary,
                                            lineHeight = 14.sp,
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = SurfaceCard,
                        modifier = Modifier.fillMaxWidth().border(0.5.dp, SurfaceBorder, RoundedCornerShape(18.dp)),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Worum geht es dir vor allem?", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
                            PlanGoalAmbition.entries.forEach { amb ->
                                val disabled = amb == PlanGoalAmbition.TARGET_TIME &&
                                    (selectedDistance == PlanGoalDistance.GENERAL_FITNESS || selectedDistance == PlanGoalDistance.SPEED_OPEN_END)
                                if (!disabled) {
                                    val isSel = goalAmbition == amb
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSel) GarminCyan.copy(alpha = 0.14f) else SurfaceCardElevated,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(if (isSel) 1.dp else 0.5.dp, if (isSel) GarminCyan else SurfaceBorder, RoundedCornerShape(12.dp))
                                            .clickable { goalAmbition = amb },
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 11.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(amb.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (isSel) GarminCyan else TextPrimary)
                                                Text(amb.subtitle, fontSize = 11.sp, color = TextSecondary)
                                            }
                                            if (isSel) Icon(Icons.Rounded.Check, null, tint = GarminCyan, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }

                            if (goalAmbition == PlanGoalAmbition.TARGET_TIME && selectedDistance.distanceKm > 0f) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Surface(shape = RoundedCornerShape(12.dp), color = SurfaceCardElevated, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("Angestrebte Zielzeit", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
                                            targetPaceStr?.let { Text("≈ $it", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GarminCyan) }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = SurfaceCard,
                                                modifier = Modifier.border(0.5.dp, SurfaceBorder, RoundedCornerShape(10.dp)).clickable {
                                                    targetTimeMinutes = (targetTimeMinutes - 5).coerceAtLeast(15)
                                                },
                                            ) {
                                                Icon(Icons.Rounded.Remove, "Schneller", tint = TextPrimary, modifier = Modifier.padding(8.dp).size(18.dp))
                                            }
                                            Text(
                                                text = "${targetTimeMinutes / 60}:${String.format(Locale.US, "%02d", targetTimeMinutes % 60)} Std.",
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = TextPrimary,
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = SurfaceCard,
                                                modifier = Modifier.border(0.5.dp, SurfaceBorder, RoundedCornerShape(10.dp)).clickable {
                                                    targetTimeMinutes = (targetTimeMinutes + 5).coerceAtMost(420)
                                                },
                                            ) {
                                                Icon(Icons.Rounded.Add, "Langsamer", tint = TextPrimary, modifier = Modifier.padding(8.dp).size(18.dp))
                                            }
                                        }
                                        Text(
                                            text = "Vorschlag aus deiner aktuellen Schwellenpace (${paceZones.thresholdPaceFormatted()}).",
                                            fontSize = 10.sp,
                                            color = TextMuted,
                                        )
                                    }
                                }

                                // Live Realitäts-Check & Prognose
                                val tierColor = when (forecast.realismTier) {
                                    GoalRealismTier.REALISTIC -> EpixEmerald
                                    GoalRealismTier.AMBITIOUS -> SolarAmber
                                    GoalRealismTier.UNREALISTIC -> HeartCrimson
                                    null -> GarminCyan
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = tierColor.copy(alpha = if (GarminThemeState.isLightMode) 0.10f else 0.16f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(0.8.dp, tierColor.copy(alpha = 0.55f), RoundedCornerShape(12.dp)),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(tierColor)
                                            )
                                            Text(
                                                text = forecast.realismHeadline,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = tierColor,
                                            )
                                        }
                                        Text(
                                            text = forecast.realismDetail,
                                            fontSize = 11.sp,
                                            color = TextPrimary,
                                            lineHeight = 15.sp,
                                        )
                                        if (forecast.modelFactors.isNotEmpty()) {
                                            Text(
                                                text = forecast.modelFactors.joinToString("\n"),
                                                fontSize = 10.sp,
                                                color = TextSecondary,
                                                lineHeight = 13.sp,
                                            )
                                        }
                                        if (forecast.realismTier != null && forecast.realismTier != GoalRealismTier.REALISTIC && forecast.projectedMidMinutes != null) {
                                            val mid = forecast.projectedMidMinutes
                                            val midRounded = (((mid + 2) / 5) * 5).coerceAtLeast(15)
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = tierColor.copy(alpha = 0.18f),
                                                modifier = Modifier.clickable { targetTimeMinutes = midRounded },
                                            ) {
                                                Text(
                                                    text = "Prognose übernehmen (${TrainingPlanGenerator.formatDurationHoursMin(midRounded)})",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = tierColor,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                // Kompakte Leistungsprognose für Finish / Form / Open-End
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = EpixEmerald.copy(alpha = if (GarminThemeState.isLightMode) 0.08f else 0.14f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(0.6.dp, EpixEmerald.copy(alpha = 0.40f), RoundedCornerShape(12.dp)),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(Icons.Rounded.Speed, null, tint = EpixEmerald, modifier = Modifier.size(14.dp))
                                            Text(forecast.realismHeadline, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = EpixEmerald)
                                        }
                                        Text(
                                            text = forecast.realismDetail,
                                            fontSize = 11.sp,
                                            color = TextPrimary,
                                            lineHeight = 15.sp,
                                        )
                                        if (forecast.modelFactors.isNotEmpty()) {
                                            Text(
                                                text = forecast.modelFactors.joinToString("\n"),
                                                fontSize = 10.sp,
                                                color = TextSecondary,
                                                lineHeight = 13.sp,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    }
                }

                1 -> {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = SurfaceCard,
                        modifier = Modifier.fillMaxWidth().border(0.5.dp, SurfaceBorder, RoundedCornerShape(18.dp)),
                    ) {
                        if (isOpenEnd) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.Sync,
                                        null,
                                        tint = GarminCyan,
                                        modifier = Modifier.size(18.dp).scale(scaleX = -1f, scaleY = 1f),
                                    )
                                    Text("Fortlaufender Open-End Plan", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                }
                                Text(
                                    text = "Ohne fixes Wettkampfdatum trainierst du in rollierenden 4-Wochen 3:1 Mesozyklen (Basis → Aufbau → Speed, jede 4. Woche Deload). Der Plan startet mit einem 12-Wochen-Horizont und lässt sich jederzeit per „+4 Wo.“ verlängern.",
                                    fontSize = 11.sp,
                                    color = TextSecondary,
                                    lineHeight = 16.sp,
                                )
                            }
                        } else {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Wie viele Wochen?", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
                                    Text("Ziel: ${shortDayName(raceDate.dayOfWeek)}, $raceDatePreview", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = GarminCyan)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = SurfaceCardElevated,
                                        modifier = Modifier.border(0.5.dp, SurfaceBorder, RoundedCornerShape(10.dp)).clickable {
                                            totalWeeks = (totalWeeks - 1).coerceAtLeast(selectedDistance.minWeeks)
                                        },
                                    ) {
                                        Icon(Icons.Rounded.Remove, "Weniger", tint = TextPrimary, modifier = Modifier.padding(8.dp).size(18.dp))
                                    }
                                    Text("$totalWeeks Wochen", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = SurfaceCardElevated,
                                        modifier = Modifier.border(0.5.dp, SurfaceBorder, RoundedCornerShape(10.dp)).clickable {
                                            totalWeeks = (totalWeeks + 1).coerceAtMost(selectedDistance.maxWeeks)
                                        },
                                    ) {
                                        Icon(Icons.Rounded.Add, "Mehr", tint = TextPrimary, modifier = Modifier.padding(8.dp).size(18.dp))
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(8, 12, 16, 20).filter { it in selectedDistance.minWeeks..selectedDistance.maxWeeks }.forEach { w ->
                                        val isSel = totalWeeks == w
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isSel) GarminCyan.copy(alpha = 0.14f) else SurfaceCardElevated,
                                            modifier = Modifier.weight(1f).border(0.5.dp, if (isSel) GarminCyan else SurfaceBorder, RoundedCornerShape(8.dp)).clickable { totalWeeks = w },
                                        ) {
                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 7.dp)) {
                                                Text("${w}W", fontSize = 11.sp, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium, color = if (isSel) GarminCyan else TextPrimary)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = SurfaceCard,
                        modifier = Modifier.fillMaxWidth().border(0.5.dp, SurfaceBorder, RoundedCornerShape(18.dp)),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = if (isCyclingPlan) "Rad-Einheiten pro Woche" else "Lauf-Einheiten pro Woche",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextSecondary,
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(2, 3, 4, 5, 6).forEach { count ->
                                    val isSel = runSessionsPerWeek == count
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSel) setupAccent.copy(alpha = 0.16f) else SurfaceCardElevated,
                                        modifier = Modifier.weight(1f).border(0.5.dp, if (isSel) setupAccent else SurfaceBorder, RoundedCornerShape(10.dp)).clickable {
                                            runSessionsPerWeek = count
                                            val defaults = TrainingPlanGenerator.defaultTrainingDays(count)
                                            selectedRunDays = defaults
                                            longRunDay = defaults.last()
                                            if (isCyclingPlan) {
                                                if (crossRunSessions > 0) {
                                                    crossRunDays = TrainingPlanGenerator.suggestCrossTrainingDays(defaults, crossRunSessions)
                                                }
                                                if (strengthSessions > 0) {
                                                    strengthDays = TrainingPlanGenerator.suggestCrossTrainingDays(defaults, strengthSessions, excludeDays = crossRunDays)
                                                }
                                            } else {
                                                if (cyclingSessions > 0) {
                                                    cyclingDays = TrainingPlanGenerator.suggestCrossTrainingDays(defaults, cyclingSessions)
                                                }
                                                if (strengthSessions > 0) {
                                                    strengthDays = TrainingPlanGenerator.suggestCrossTrainingDays(defaults, strengthSessions, excludeDays = cyclingDays)
                                                }
                                            }
                                        },
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 9.dp)) {
                                            Text("${count}×", fontSize = 12.sp, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium, color = if (isSel) setupAccent else TextPrimary)
                                        }
                                    }
                                }
                            }

                            Text(
                                text = if (isCyclingPlan) {
                                    "Rad-Tage (${selectedRunDays.size}/$runSessionsPerWeek gewählt)"
                                } else {
                                    "Lauftage (${selectedRunDays.size}/$runSessionsPerWeek gewählt)"
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextSecondary,
                            )
                            DayToggleRow(
                                selectedDays = selectedRunDays,
                                maxDays = runSessionsPerWeek,
                                accentColor = setupAccent,
                                lockedDay = longRunDay,
                                onUpdate = { updated ->
                                    selectedRunDays = updated
                                    if (longRunDay !in updated && updated.isNotEmpty()) longRunDay = updated.last()
                                },
                            )

                            Text(
                                text = if (isCyclingPlan) "Long-Ride Tag" else "Long-Run Tag",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextSecondary,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                selectedRunDays.sorted().forEach { dayVal ->
                                    val isLong = longRunDay == dayVal
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isLong) EpixEmerald.copy(alpha = 0.16f) else SurfaceCardElevated,
                                        modifier = Modifier.border(0.5.dp, if (isLong) EpixEmerald else SurfaceBorder, RoundedCornerShape(8.dp)).clickable { longRunDay = dayVal },
                                    ) {
                                        Text(
                                            text = shortDayName(DayOfWeek.of(dayVal)),
                                            fontSize = 11.sp,
                                            fontWeight = if (isLong) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isLong) EpixEmerald else TextPrimary,
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    if (isCyclingPlan) {
                        // Laufen als Cross-Training bei reinem Rad-Plan
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = SurfaceCard,
                            modifier = Modifier.fillMaxWidth().border(0.5.dp, SurfaceBorder, RoundedCornerShape(18.dp)),
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.AutoMirrored.Rounded.DirectionsRun, null, tint = GarminCyan, modifier = Modifier.size(20.dp))
                                    Column {
                                        Text("Laufen (Cross-Training)", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                        Text("Lockere GA1-Läufe für Herz-Kreislauf & Knochendichte", fontSize = 11.sp, color = TextSecondary)
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(0 to "Keine", 1 to "1× / Wo.", 2 to "2× / Wo.").forEach { (cnt, lbl) ->
                                        val isSel = crossRunSessions == cnt
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isSel) GarminCyan.copy(alpha = 0.16f) else SurfaceCardElevated,
                                            modifier = Modifier.weight(1f).border(0.5.dp, if (isSel) GarminCyan else SurfaceBorder, RoundedCornerShape(10.dp)).clickable {
                                                crossRunSessions = cnt
                                                if (cnt > 0) crossRunDays = TrainingPlanGenerator.suggestCrossTrainingDays(selectedRunDays, cnt)
                                            },
                                        ) {
                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 9.dp)) {
                                                Text(lbl, fontSize = 11.sp, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium, color = if (isSel) GarminCyan else TextPrimary)
                                            }
                                        }
                                    }
                                }
                                if (crossRunSessions > 0) {
                                    Text("Typische Dauer pro Lauf", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(30, 40, 50, 60).forEach { min ->
                                            val isSel = crossRunDurationMin == min
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (isSel) GarminCyan.copy(alpha = 0.16f) else SurfaceCardElevated,
                                                modifier = Modifier.weight(1f).border(0.5.dp, if (isSel) GarminCyan else SurfaceBorder, RoundedCornerShape(8.dp)).clickable { crossRunDurationMin = min },
                                            ) {
                                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 7.dp)) {
                                                    Text("$min Min", fontSize = 11.sp, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium, color = if (isSel) GarminCyan else TextPrimary)
                                                }
                                            }
                                        }
                                    }
                                    Text("Lauftag(e) (${crossRunDays.size}/$crossRunSessions gewählt)", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
                                    DayToggleRow(
                                        selectedDays = crossRunDays,
                                        maxDays = crossRunSessions,
                                        accentColor = GarminCyan,
                                        lockedDay = null,
                                        onUpdate = { crossRunDays = it },
                                    )
                                }
                            }
                        }
                    } else {
                        // Rennrad
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = SurfaceCard,
                            modifier = Modifier.fillMaxWidth().border(0.5.dp, SurfaceBorder, RoundedCornerShape(18.dp)),
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.AutoMirrored.Rounded.DirectionsBike, null, tint = EpixEmerald, modifier = Modifier.size(20.dp))
                                    Column {
                                        Text("Rennrad / Ausfahrt", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                        Text("Aerobes Volumen ohne Stoßbelastung", fontSize = 11.sp, color = TextSecondary)
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(0 to "Keine", 1 to "1× / Wo.", 2 to "2× / Wo.").forEach { (cnt, lbl) ->
                                        val isSel = cyclingSessions == cnt
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isSel) EpixEmerald.copy(alpha = 0.16f) else SurfaceCardElevated,
                                            modifier = Modifier.weight(1f).border(0.5.dp, if (isSel) EpixEmerald else SurfaceBorder, RoundedCornerShape(10.dp)).clickable {
                                                cyclingSessions = cnt
                                                if (cnt > 0) cyclingDays = TrainingPlanGenerator.suggestCrossTrainingDays(selectedRunDays, cnt)
                                            },
                                        ) {
                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 9.dp)) {
                                                Text(lbl, fontSize = 11.sp, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium, color = if (isSel) EpixEmerald else TextPrimary)
                                            }
                                        }
                                    }
                                }
                                if (cyclingSessions > 0) {
                                    Text("Typische Dauer pro Ausfahrt", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(60, 75, 90, 120).forEach { min ->
                                            val isSel = cyclingDurationMin == min
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (isSel) EpixEmerald.copy(alpha = 0.16f) else SurfaceCardElevated,
                                                modifier = Modifier.weight(1f).border(0.5.dp, if (isSel) EpixEmerald else SurfaceBorder, RoundedCornerShape(8.dp)).clickable { cyclingDurationMin = min },
                                            ) {
                                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 7.dp)) {
                                                    Text(formatHoursMinutes(min), fontSize = 11.sp, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium, color = if (isSel) EpixEmerald else TextPrimary)
                                                }
                                            }
                                        }
                                    }
                                    Text("Rad-Tag(e) (${cyclingDays.size}/$cyclingSessions gewählt)", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
                                    DayToggleRow(
                                        selectedDays = cyclingDays,
                                        maxDays = cyclingSessions,
                                        accentColor = EpixEmerald,
                                        lockedDay = null,
                                        onUpdate = { cyclingDays = it },
                                    )
                                }
                            }
                        }
                    }

                    // Kraft & Rumpf
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = SurfaceCard,
                        modifier = Modifier.fillMaxWidth().border(0.5.dp, SurfaceBorder, RoundedCornerShape(18.dp)),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.FitnessCenter, null, tint = HrvViolet, modifier = Modifier.size(20.dp))
                                Column {
                                    Text("Kraft & Rumpfstabilität", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                    Text("30 Min. · Verletzungsprävention & Ökonomie", fontSize = 11.sp, color = TextSecondary)
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(0 to "Keine", 1 to "1× / Wo.", 2 to "2× / Wo.").forEach { (cnt, lbl) ->
                                    val isSel = strengthSessions == cnt
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSel) HrvViolet.copy(alpha = 0.16f) else SurfaceCardElevated,
                                        modifier = Modifier.weight(1f).border(0.5.dp, if (isSel) HrvViolet else SurfaceBorder, RoundedCornerShape(10.dp)).clickable {
                                            strengthSessions = cnt
                                            if (cnt > 0) {
                                                strengthDays = TrainingPlanGenerator.suggestCrossTrainingDays(
                                                    selectedRunDays,
                                                    cnt,
                                                    excludeDays = if (isCyclingPlan) crossRunDays else cyclingDays,
                                                )
                                            }
                                        },
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 9.dp)) {
                                            Text(lbl, fontSize = 11.sp, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium, color = if (isSel) HrvViolet else TextPrimary)
                                        }
                                    }
                                }
                            }
                            if (strengthSessions > 0) {
                                Text("Kraft-Tag(e) (${strengthDays.size}/$strengthSessions gewählt)", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
                                DayToggleRow(
                                    selectedDays = strengthDays,
                                    maxDays = strengthSessions,
                                    accentColor = HrvViolet,
                                    lockedDay = null,
                                    onUpdate = { strengthDays = it },
                                )
                            }
                        }
                    }

                    Surface(shape = RoundedCornerShape(14.dp), color = SurfaceCardElevated, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = if (isCyclingPlan) {
                                "Sportwissenschaft: Rad-Einheiten nutzen entweder Coggan-Wattzonen (FTP $ftpWatts W) oder kalibrierte Rad-HF (−5 bpm). Kraft & Rumpf verbessern Kraftübertragung und Haltung auf langen Ausfahrten."
                            } else {
                                "Sportwissenschaft: Beim Radfahren liegt die Herzfrequenz physiologisch ~5 bpm unter der Lauf-HF – die Zielbereiche werden automatisch kalibriert. Kraft/Rumpf stabilisiert Hüfte & LWS und pausiert in der Wettkampfwoche."
                            },
                            fontSize = 11.sp,
                            color = TextSecondary,
                            lineHeight = 16.sp,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                else -> {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = SurfaceCard,
                        modifier = Modifier.fillMaxWidth().border(0.5.dp, SurfaceBorder, RoundedCornerShape(18.dp)),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = if (isCyclingPlan) "Wie fährst du meistens?" else "Wo läufst du meistens?",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextSecondary,
                            )
                            PlanTerrainProfile.entries.forEach { tp ->
                                val isSel = terrainProfile == tp
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSel) GarminCyan.copy(alpha = 0.14f) else SurfaceCardElevated,
                                    modifier = Modifier.fillMaxWidth().border(0.5.dp, if (isSel) GarminCyan else SurfaceBorder, RoundedCornerShape(10.dp)).clickable { terrainProfile = tp },
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(tp.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = if (isSel) GarminCyan else TextPrimary)
                                            Text(tp.description, fontSize = 10.sp, color = TextSecondary)
                                        }
                                        if (isSel) Icon(Icons.Rounded.Check, null, tint = GarminCyan, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = SurfaceCard,
                        modifier = Modifier.fillMaxWidth().border(0.5.dp, SurfaceBorder, RoundedCornerShape(18.dp)),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Schwerpunkt", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                PlanFocusPriority.entries.forEach { fp ->
                                    val isSel = focusPriority == fp
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSel) GarminCyan.copy(alpha = 0.16f) else SurfaceCardElevated,
                                        modifier = Modifier.border(0.5.dp, if (isSel) GarminCyan else SurfaceBorder, RoundedCornerShape(10.dp)).clickable { focusPriority = fp },
                                    ) {
                                        Text(
                                            text = fp.label,
                                            fontSize = 11.sp,
                                            fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (isSel) GarminCyan else TextPrimary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = constraintNote,
                                onValueChange = { constraintNote = it },
                                label = { Text("Beschwerden / Hinweise (optional)", fontSize = 11.sp) },
                                placeholder = { Text("z. B. Bandscheibe schonen, Knie empfindlich…", fontSize = 11.sp) },
                                minLines = 2,
                                maxLines = 3,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )

                            if (hasGeminiKey) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("KI-Coach-Check im Chat", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                                        Text("Öffnet nach Erstellung eine persönliche Einschätzung", fontSize = 10.sp, color = TextSecondary)
                                    }
                                    Switch(checked = askCoachReview, onCheckedChange = { askCoachReview = it })
                                }
                            }
                        }
                    }

                    // Runna-Regler: Volumenverlauf (Progressiv vs. Linear)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = SurfaceCard,
                        modifier = Modifier.fillMaxWidth().border(0.5.dp, SurfaceBorder, RoundedCornerShape(18.dp)),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Volumenverlauf", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PlanProgressionStyle.entries.forEach { ps ->
                                    val isSel = progressionStyle == ps
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSel) GarminCyan.copy(alpha = 0.14f) else SurfaceCardElevated,
                                        modifier = Modifier
                                            .weight(1f)
                                            .border(if (isSel) 1.dp else 0.5.dp, if (isSel) GarminCyan else SurfaceBorder, RoundedCornerShape(12.dp))
                                            .clickable { progressionStyle = ps },
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Text(
                                                text = ps.label,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSel) GarminCyan else TextPrimary,
                                                maxLines = 1,
                                            )
                                            Text(
                                                text = ps.subtitle,
                                                fontSize = 10.sp,
                                                color = TextSecondary,
                                                lineHeight = 13.sp,
                                            )
                                        }
                                    }
                                }
                            }

                            Text("Forderungsgrad", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                PlanDifficultyLevel.entries.forEach { dl ->
                                    val isSel = difficultyLevel == dl
                                    val dlColor = when (dl) {
                                        PlanDifficultyLevel.RELAXED -> EpixEmerald
                                        PlanDifficultyLevel.BALANCED -> GarminCyan
                                        PlanDifficultyLevel.CHALLENGING -> StressOrange
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSel) dlColor.copy(alpha = 0.16f) else SurfaceCardElevated,
                                        modifier = Modifier
                                            .weight(1f)
                                            .border(if (isSel) 1.dp else 0.5.dp, if (isSel) dlColor else SurfaceBorder, RoundedCornerShape(10.dp))
                                            .clickable { difficultyLevel = dl },
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 9.dp)) {
                                            Text(
                                                text = dl.label,
                                                fontSize = 11.sp,
                                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSel) dlColor else TextPrimary,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                text = difficultyLevel.subtitle,
                                fontSize = 10.sp,
                                color = TextMuted,
                            )
                        }
                    }

                    // Struktur-Vorschau
                    Surface(shape = RoundedCornerShape(14.dp), color = SurfaceCardElevated, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Deine Plan-Struktur", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            Text(
                                text = if (isOpenEnd) {
                                    "3:1 Mesozyklen: Basis 4W · Aufbau 4W · Speed 4W (Open-End)"
                                } else {
                                    "Basis ${allocation.baseWeeks}W · Aufbau ${allocation.buildWeeks}W · Peak ${allocation.peakWeeks}W · Taper ${allocation.taperWeeks}W"
                                },
                                fontSize = 11.sp,
                                color = setupAccent,
                                fontWeight = FontWeight.SemiBold,
                            )
                            if (isCyclingPlan) {
                                val mixText = buildString {
                                    append("$runSessionsPerWeek× Rad (~${formatHoursMinutes(baselineBikeMin)} Start)")
                                    if (crossRunSessions > 0) append(" · $crossRunSessions× Lauf (${crossRunDurationMin}m)")
                                    if (strengthSessions > 0) append(" · $strengthSessions× Kraft")
                                }
                                Text(text = mixText, fontSize = 11.sp, color = TextPrimary)
                                val steerText = if (cyclingGuidanceMode == CyclingGuidanceMode.POWER) "Watt (FTP $ftpWatts W)" else "HF (−5 bpm)"
                                Text(
                                    text = "${progressionStyle.label} · ${difficultyLevel.label} · 3:1 Entlastung · $steerText",
                                    fontSize = 10.sp,
                                    color = TextSecondary,
                                )
                            } else {
                                val mixText = buildString {
                                    append("$runSessionsPerWeek× Laufen (~$baselineMin Min Start)")
                                    if (cyclingSessions > 0) append(" · $cyclingSessions× Rad (${formatHoursMinutes(cyclingDurationMin)})")
                                    if (strengthSessions > 0) append(" · $strengthSessions× Kraft")
                                }
                                Text(text = mixText, fontSize = 11.sp, color = TextPrimary)
                                Text(
                                    text = "${progressionStyle.label} · ${difficultyLevel.label} · 3:1 Entlastung · ${if (terrainProfile != PlanTerrainProfile.FLAT) "HF-Steuerung" else "Pace & HF"}",
                                    fontSize = 10.sp,
                                    color = TextSecondary,
                                )
                                val forecastSummaryColor = when (forecast.realismTier) {
                                    GoalRealismTier.UNREALISTIC -> HeartCrimson
                                    GoalRealismTier.AMBITIOUS -> SolarAmber
                                    else -> EpixEmerald
                                }
                                Text(
                                    text = "${forecast.realismHeadline}: ${forecast.realismDetail}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = forecastSummaryColor,
                                    lineHeight = 14.sp,
                                )
                                if (forecast.modelFactors.isNotEmpty()) {
                                    Text(
                                        text = forecast.modelFactors.joinToString(" · "),
                                        fontSize = 9.5.sp,
                                        color = TextMuted,
                                        lineHeight = 13.sp,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Fixierte untere Button-Leiste
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = { if (step > 0) step-- else onClose() },
                colors = ButtonDefaults.buttonColors(containerColor = SurfaceCardElevated, contentColor = TextPrimary),
                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(48.dp),
            ) {
                Text(if (step > 0) "Zurück" else "Abbrechen", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }
            Button(
                onClick = {
                    if (step < 3) {
                        step++
                    } else {
                        val safeMainDays = if (selectedRunDays.size == runSessionsPerWeek) selectedRunDays else TrainingPlanGenerator.defaultTrainingDays(runSessionsPerWeek)
                        val safeLong = if (safeMainDays.contains(longRunDay)) longRunDay else safeMainDays.last()
                        val safeCycleDays = if (!isCyclingPlan && cyclingSessions > 0) {
                            if (cyclingDays.size == cyclingSessions) cyclingDays else TrainingPlanGenerator.suggestCrossTrainingDays(safeMainDays, cyclingSessions)
                        } else emptyList()
                        val safeCrossRunDays = if (isCyclingPlan && crossRunSessions > 0) {
                            if (crossRunDays.size == crossRunSessions) crossRunDays else TrainingPlanGenerator.suggestCrossTrainingDays(safeMainDays, crossRunSessions)
                        } else emptyList()
                        val safeStrDays = if (strengthSessions > 0) {
                            if (strengthDays.size == strengthSessions) {
                                strengthDays
                            } else {
                                TrainingPlanGenerator.suggestCrossTrainingDays(
                                    safeMainDays,
                                    strengthSessions,
                                    excludeDays = if (isCyclingPlan) safeCrossRunDays else safeCycleDays,
                                )
                            }
                        } else emptyList()
                        onCreatePlan(
                            TrainingPlanRequest(
                                name = planName.trim().ifBlank { "${selectedDistance.label} Trainingsplan" },
                                goalDistance = selectedDistance,
                                raceDate = raceDate,
                                totalWeeks = totalWeeks,
                                sessionsPerWeek = runSessionsPerWeek,
                                trainingDays = safeMainDays,
                                longRunDay = safeLong,
                                goalAmbition = if (isCyclingPlan) PlanGoalAmbition.FINISH else goalAmbition,
                                targetTimeMinutes = if (!isCyclingPlan && goalAmbition == PlanGoalAmbition.TARGET_TIME && selectedDistance.distanceKm > 0f) targetTimeMinutes else null,
                                terrainProfile = terrainProfile,
                                focusPriority = focusPriority,
                                constraintNote = constraintNote.trim(),
                                askCoachReview = askCoachReview,
                                cyclingSessionsPerWeek = if (isCyclingPlan) 0 else cyclingSessions,
                                cyclingDays = safeCycleDays,
                                cyclingDurationMinutes = cyclingDurationMin,
                                strengthSessionsPerWeek = strengthSessions,
                                strengthDays = safeStrDays,
                                isOpenEnd = isOpenEnd || selectedDistance == PlanGoalDistance.SPEED_OPEN_END || selectedDistance == PlanGoalDistance.BIKE_OPEN_END,
                                progressionStyle = progressionStyle,
                                difficultyLevel = difficultyLevel,
                                primarySport = primarySport,
                                cyclingGuidanceMode = cyclingGuidanceMode,
                                ftpWatts = ftpWatts,
                                crossRunSessionsPerWeek = if (isCyclingPlan) crossRunSessions else 0,
                                crossRunDays = safeCrossRunDays,
                                crossRunDurationMinutes = crossRunDurationMin,
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = setupAccent, contentColor = primaryButtonFg),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1.4f).height(48.dp),
            ) {
                Text(if (step < 3) "Weiter" else "Plan erstellen", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
    }
    }
}

@Composable
private fun DayToggleRow(
    selectedDays: List<Int>,
    maxDays: Int,
    accentColor: Color,
    lockedDay: Int?,
    onUpdate: (List<Int>) -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        val labels = listOf(1 to "Mo", 2 to "Di", 3 to "Mi", 4 to "Do", 5 to "Fr", 6 to "Sa", 7 to "So")
        labels.forEach { (dayVal, lbl) ->
            val isSel = selectedDays.contains(dayVal)
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isSel) accentColor.copy(alpha = 0.18f) else SurfaceCardElevated,
                modifier = Modifier
                    .weight(1f)
                    .border(0.5.dp, if (isSel) accentColor else SurfaceBorder, RoundedCornerShape(8.dp))
                    .clickable {
                        val mutable = selectedDays.toMutableList()
                        if (isSel && mutable.size > 1) {
                            mutable.remove(dayVal)
                        } else if (!isSel) {
                            mutable.add(dayVal)
                            if (mutable.size > maxDays) {
                                val drop = mutable.firstOrNull { it != lockedDay && it != dayVal }
                                if (drop != null) mutable.remove(drop)
                            }
                        }
                        onUpdate(mutable.sorted())
                    },
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                    Text(
                        text = lbl,
                        fontSize = 11.sp,
                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSel) accentColor else TextSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun MultiWorkoutBatchCard(
    workouts: List<StructuredWorkout>,
    recentActivities: List<GarminActivity> = emptyList(),
    hasDirectPush: Boolean,
    onSendSingle: (StructuredWorkout) -> Unit,
    onSelectDate: (String) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceCard,
        border = BorderStroke(0.5.dp, EpixEmerald.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(shape = RoundedCornerShape(6.dp), color = EpixEmerald.copy(alpha = 0.14f)) {
                    Text(
                        text = "${workouts.size} EINHEITEN EINGETRAGEN",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = EpixEmerald,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                    )
                }
                Text(
                    text = "${workouts.sumOf { it.estimatedDurationMinutes }} Min",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextSecondary,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                workouts.forEach { sw ->
                    val (icon, _, _) = sportMeta(sw.sportType)
                    val color = workoutCategoryColor(sw)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = color.copy(alpha = if (GarminThemeState.isLightMode) 0.08f else 0.14f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { if (sw.targetDate.isNotBlank()) onSelectDate(sw.targetDate) },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 9.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(icon, null, tint = color, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${formatShortDateWithDay(sw.targetDate)} • ${sw.title}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val distLbl = sw.formatExpectedDistance(recentActivities)
                                Text(
                                    text = "${sw.estimatedDurationMinutes} Min${distLbl?.let { " • $it" } ?: ""} • Load ${sw.estimatedTrainingLoad}",
                                    fontSize = 10.sp,
                                    color = TextSecondary,
                                )
                            }
                            IconButton(onClick = { onSendSingle(sw) }, modifier = Modifier.size(30.dp)) {
                                Icon(
                                    imageVector = if (hasDirectPush) Icons.Rounded.Bolt else Icons.Rounded.Watch,
                                    contentDescription = "An Uhr senden",
                                    tint = EpixEmerald,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SingleWorkoutChatCard(
    workout: StructuredWorkout,
    recentActivities: List<GarminActivity> = emptyList(),
    hasDirectPush: Boolean,
    onSendWorkoutToWatch: (StructuredWorkout) -> Unit,
) {
    val todayDateStr = LocalDate.now().toString()
    val tomorrowDateStr = LocalDate.now().plusDays(1).toString()
    val isTargetTomorrow = workout.targetDate == tomorrowDateStr
    val isFuture = workout.targetDate.isNotBlank() && workout.targetDate != todayDateStr
    val (sportIcon, sportColor, _) = sportMeta(workout.sportType)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceCard,
        border = BorderStroke(0.5.dp, sportColor.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Icon(sportIcon, null, tint = sportColor, modifier = Modifier.size(14.dp))
                    Text(
                        text = when {
                            isTargetTomorrow -> "MORGEN • ${formatShortDateWithDay(tomorrowDateStr)}"
                            isFuture -> formatShortDateWithDay(workout.targetDate).uppercase()
                            else -> "HEUTE"
                        },
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = sportColor,
                    )
                }
                val distLbl = workout.formatExpectedDistance(recentActivities)
                Text(
                    text = "${workout.estimatedDurationMinutes} Min${distLbl?.let { " • $it" } ?: ""} • Last ~${workout.estimatedTrainingLoad}",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextSecondary,
                )
            }

            Text(workout.title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                groupWorkoutStepsIntoBlocks(workout.steps).take(6).forEach { block ->
                    when (block) {
                        is WorkoutStepDisplayBlock.Single -> {
                            val stp = block.step
                            val min = stp.durationSeconds / 60
                            val sec = stp.durationSeconds % 60
                            val durStr = if (sec > 0) {
                                if (min > 0) "${min}m ${sec}s" else "${sec}s"
                            } else "${min}m"
                            val pColor = when (stp.phase.uppercase()) {
                                "WARMUP", "COOLDOWN" -> Zone2Blue
                                "INTERVAL", "MAIN" -> Zone4Orange
                                else -> Zone1Gray
                            }
                            Surface(shape = RoundedCornerShape(8.dp), color = SurfaceCardElevated, modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 5.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    val stepDistChat = stp.formatExpectedDistance(workout.sportType, recentActivities)
                                    val stepMetaChat = if (stepDistChat != null) "$durStr · $stepDistChat" else durStr
                                    Text(
                                        text = if (stp.waitForLapPress) "${stp.title} (~$stepMetaChat · Back/Lap)" else "${stp.title} ($stepMetaChat)",
                                        fontSize = 11.sp,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    val isStrengthCard = workout.sportType.uppercase().contains("STRENGTH")
                                    Text(
                                        text = if (isStrengthCard && stp.targetPaceOrPower.isNotBlank()) {
                                            stp.targetPaceOrPower
                                        } else {
                                            "HF ${stp.targetHrBpmMin}–${stp.targetHrBpmMax}"
                                        },
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isStrengthCard) HrvViolet else pColor,
                                    )
                                }
                            }
                        }

                        is WorkoutStepDisplayBlock.RepeatLoop -> {
                            val isStrengthCard = workout.sportType.uppercase().contains("STRENGTH")
                            val isCyclingCard = workout.sportType.uppercase().let {
                                it.contains("CYCL") || it.contains("BIKE") || it.contains("RIDE")
                            }
                            val loopColor = when {
                                isStrengthCard -> HrvViolet
                                isCyclingCard -> ReadinessGreen
                                else -> GarminCyan
                            }
                            val summaryParts = block.patternSteps.joinToString(" + ") { stp ->
                                if (isStrengthCard && stp.targetPaceOrPower.isNotBlank()) {
                                    "${stp.title} (${stp.targetPaceOrPower})"
                                } else {
                                    val min = stp.durationSeconds / 60
                                    val sec = stp.durationSeconds % 60
                                    val d = if (sec > 0) {
                                        if (min > 0) "${min}m ${sec}s" else "${sec}s"
                                    } else "${min}m"
                                    val durPrefix = if (stp.waitForLapPress) "~$d · Back/Lap" else d
                                    "${stp.title} ($durPrefix)"
                                }
                            }
                            val primaryStep = block.patternSteps.first()
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = loopColor.copy(alpha = if (GarminThemeState.isLightMode) 0.08f else 0.14f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(0.6.dp, loopColor.copy(alpha = 0.35f), RoundedCornerShape(8.dp)),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 5.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(Icons.Rounded.Repeat, null, tint = loopColor, modifier = Modifier.size(12.dp))
                                        Text(
                                            text = "${block.repeatCount}× $summaryParts",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = TextPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    val isStrengthCardRight = workout.sportType.uppercase().contains("STRENGTH")
                                    val loopDistChat = if (!isStrengthCardRight) block.formatExpectedDistance(workout.sportType, workout.steps, recentActivities) else null
                                    Text(
                                        text = if (isStrengthCardRight) {
                                            "${block.repeatCount} Runden"
                                        } else if (loopDistChat != null) {
                                            "$loopDistChat · HF ${primaryStep.targetHrBpmMin}–${primaryStep.targetHrBpmMax}"
                                        } else {
                                            "HF ${primaryStep.targetHrBpmMin}–${primaryStep.targetHrBpmMax}"
                                        },
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = loopColor,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = { onSendWorkoutToWatch(workout) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (hasDirectPush) EpixEmerald else GarminCyan,
                    contentColor = if (hasDirectPush) Color(0xFF00210E) else Color.White,
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().height(40.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
            ) {
                Icon(if (hasDirectPush) Icons.Rounded.Bolt else Icons.Rounded.Watch, null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (hasDirectPush) "An Uhr senden" else "Als .FIT exportieren",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun DailySuggestionsCard(
    state: GarminDashboardState,
    onSelectSuggestion: (Int) -> Unit,
    onSelectSport: (DailySuggestionSport) -> Unit,
    onSelectGuidanceMode: (TargetGuidanceMode) -> Unit,
    onSelectCyclingGuidanceMode: (CyclingGuidanceMode) -> Unit = {},
    onUpdateCyclingFtp: (Int) -> Unit = {},
) {
    val activeSport = state.dailySuggestionSport
    val headerAccent = when (activeSport) {
        DailySuggestionSport.CYCLING -> ReadinessGreen
        DailySuggestionSport.STRENGTH -> HrvViolet
        DailySuggestionSport.RUNNING -> EpixEmerald
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SurfaceCard,
        modifier = Modifier
            .fillMaxWidth()
            .border(0.5.dp, SurfaceBorder, RoundedCornerShape(20.dp)),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Trainingsvorschläge für heute", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    Text(
                        text = when (activeSport) {
                            DailySuggestionSport.CYCLING -> {
                                if (state.cyclingGuidanceMode == CyclingGuidanceMode.POWER) {
                                    "3 Rad-Einheiten · Watt (FTP ${state.cyclingFtpWatts} W)"
                                } else {
                                    "3 Rad-Einheiten inkl. −5 bpm Rad-HF Offset"
                                }
                            }
                            DailySuggestionSport.STRENGTH -> "3 geführte Kraft- & Mobility-Routinen"
                            DailySuggestionSport.RUNNING -> "Wähle eine Lauf-Einheit für heute"
                        },
                        fontSize = 11.sp,
                        color = TextSecondary,
                    )
                }
                Surface(shape = RoundedCornerShape(8.dp), color = headerAccent.copy(alpha = 0.14f)) {
                    Text(
                        text = "${state.dailySuggestions.size} Optionen",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = headerAccent,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
            }

            // Kompakter Sportart-Umschalter: Laufen | Rennrad | Kraft
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SurfaceCardElevated,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    DailySuggestionSport.entries.forEach { sport ->
                        val isSelected = activeSport == sport
                        val sportColor = when (sport) {
                            DailySuggestionSport.CYCLING -> ReadinessGreen
                            DailySuggestionSport.STRENGTH -> HrvViolet
                            DailySuggestionSport.RUNNING -> GarminCyan
                        }
                        val sportIcon = when (sport) {
                            DailySuggestionSport.CYCLING -> Icons.AutoMirrored.Rounded.DirectionsBike
                            DailySuggestionSport.STRENGTH -> Icons.Rounded.FitnessCenter
                            DailySuggestionSport.RUNNING -> Icons.AutoMirrored.Rounded.DirectionsRun
                        }
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = if (isSelected) SurfaceCard else Color.Transparent,
                            shadowElevation = if (isSelected) 1.dp else 0.dp,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSelectSport(sport) },
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = sportIcon,
                                    contentDescription = null,
                                    tint = if (isSelected) sportColor else TextSecondary,
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = sport.label,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) TextPrimary else TextSecondary,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                state.dailySuggestions.forEachIndexed { idx, suggestion ->
                    val isSelected = idx == state.selectedSuggestionIndex
                    val catColor = workoutCategoryColor(suggestion)
                    val optionTag = if (idx == 0) "Option 1 • Empfohlen" else "Option ${idx + 1} • ${suggestion.focusCategory.substringBefore(" (")}"
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) catColor.copy(alpha = if (GarminThemeState.isLightMode) 0.14f else 0.20f) else catColor.copy(alpha = if (GarminThemeState.isLightMode) 0.05f else 0.08f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                if (isSelected) 1.2.dp else 0.5.dp,
                                if (isSelected) catColor else catColor.copy(alpha = 0.28f),
                                RoundedCornerShape(12.dp),
                            )
                            .clickable { onSelectSuggestion(idx) },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(optionTag, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = catColor)
                                Text(suggestion.title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                val distLbl = suggestion.formatExpectedDistance(state.activities)
                                Text(
                                    text = "${suggestion.estimatedDurationMinutes} Min${distLbl?.let { " • $it" } ?: ""} • Load ${suggestion.estimatedTrainingLoad} • ${suggestion.focusCategory}",
                                    fontSize = 11.sp,
                                    color = TextSecondary,
                                )
                            }
                            if (isSelected) {
                                Icon(Icons.Rounded.Check, "Gewählt", tint = catColor, modifier = Modifier.size(18.dp))
                            } else {
                                Text("Wählen", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
                            }
                        }
                    }
                }
            }

            when (activeSport) {
                DailySuggestionSport.CYCLING -> CyclingGuidanceSelector(
                    cyclingGuidanceMode = state.cyclingGuidanceMode,
                    ftpWatts = state.cyclingFtpWatts,
                    onSelectMode = onSelectCyclingGuidanceMode,
                    onUpdateFtp = onUpdateCyclingFtp,
                )
                DailySuggestionSport.RUNNING -> GuidanceModeSelector(
                    guidanceMode = state.targetGuidanceMode,
                    onSelectGuidanceMode = onSelectGuidanceMode,
                )
                DailySuggestionSport.STRENGTH -> Unit
            }
        }
    }
}

@Composable
private fun CyclingGuidanceSelector(
    cyclingGuidanceMode: CyclingGuidanceMode,
    ftpWatts: Int,
    onSelectMode: (CyclingGuidanceMode) -> Unit,
    onUpdateFtp: (Int) -> Unit,
) {
    Surface(shape = RoundedCornerShape(14.dp), color = SurfaceCardElevated, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("RAD-STEUERUNG FÜR DIE UHR", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextSecondary, letterSpacing = 0.5.sp)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val isHr = cyclingGuidanceMode == CyclingGuidanceMode.HEART_RATE
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isHr) HeartCrimson.copy(alpha = 0.14f) else SurfaceCard,
                    modifier = Modifier
                        .weight(1f)
                        .border(if (isHr) 1.dp else 0.5.dp, if (isHr) HeartCrimson else SurfaceBorder, RoundedCornerShape(10.dp))
                        .clickable { onSelectMode(CyclingGuidanceMode.HEART_RATE) },
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 9.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Favorite, null, tint = if (isHr) HeartCrimson else TextSecondary, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "HF (−5 bpm)",
                            fontSize = 12.sp,
                            fontWeight = if (isHr) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isHr) HeartCrimson else TextPrimary,
                            maxLines = 1,
                        )
                    }
                }
                val isPower = cyclingGuidanceMode == CyclingGuidanceMode.POWER
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isPower) ReadinessGreen.copy(alpha = 0.14f) else SurfaceCard,
                    modifier = Modifier
                        .weight(1f)
                        .border(if (isPower) 1.dp else 0.5.dp, if (isPower) ReadinessGreen else SurfaceBorder, RoundedCornerShape(10.dp))
                        .clickable { onSelectMode(CyclingGuidanceMode.POWER) },
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 9.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Bolt, null, tint = if (isPower) ReadinessGreen else TextSecondary, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Watt (FTP)",
                            fontSize = 12.sp,
                            fontWeight = if (isPower) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isPower) ReadinessGreen else TextPrimary,
                            maxLines = 1,
                        )
                    }
                }
            }
            if (cyclingGuidanceMode == CyclingGuidanceMode.POWER) {
                Surface(shape = RoundedCornerShape(10.dp), color = SurfaceCard, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("FTP: $ftpWatts W", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = SurfaceCardElevated,
                                    modifier = Modifier
                                        .border(0.5.dp, SurfaceBorder, RoundedCornerShape(8.dp))
                                        .clickable { onUpdateFtp((ftpWatts - 5).coerceAtLeast(100)) },
                                ) {
                                    Icon(Icons.Rounded.Remove, "FTP −5 W", tint = TextPrimary, modifier = Modifier.padding(6.dp).size(16.dp))
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = SurfaceCardElevated,
                                    modifier = Modifier
                                        .border(0.5.dp, SurfaceBorder, RoundedCornerShape(8.dp))
                                        .clickable { onUpdateFtp((ftpWatts + 5).coerceAtMost(500)) },
                                ) {
                                    Icon(Icons.Rounded.Add, "FTP +5 W", tint = TextPrimary, modifier = Modifier.padding(6.dp).size(16.dp))
                                }
                            }
                        }
                        Text(
                            text = "Z2 ${formatCyclingPowerZone(2, ftpWatts)} · Z4 ${formatCyclingPowerZone(4, ftpWatts)}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ReadinessGreen,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                        )
                    }
                }
            } else {
                Text(
                    text = "Kalibrierte Rad-HF (−5 bpm gegenüber Laufen) – ideal ohne Wattmeter.",
                    fontSize = 11.sp,
                    color = TextMuted,
                )
            }
        }
    }
}

@Composable
private fun GuidanceModeSelector(
    guidanceMode: TargetGuidanceMode,
    onSelectGuidanceMode: (TargetGuidanceMode) -> Unit,
) {
    Surface(shape = RoundedCornerShape(14.dp), color = SurfaceCardElevated, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("ZIEL-VORGABE FÜR DIE UHR", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextSecondary, letterSpacing = 0.5.sp)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val isHr = guidanceMode == TargetGuidanceMode.HEART_RATE
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isHr) HeartCrimson.copy(alpha = 0.14f) else SurfaceCard,
                    modifier = Modifier.weight(1f).border(if (isHr) 1.dp else 0.5.dp, if (isHr) HeartCrimson else SurfaceBorder, RoundedCornerShape(10.dp)).clickable { onSelectGuidanceMode(TargetGuidanceMode.HEART_RATE) },
                ) {
                    Row(modifier = Modifier.padding(vertical = 9.dp, horizontal = 8.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Favorite, null, tint = if (isHr) HeartCrimson else TextSecondary, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Herzfrequenz", fontSize = 12.sp, fontWeight = if (isHr) FontWeight.SemiBold else FontWeight.Medium, color = if (isHr) HeartCrimson else TextPrimary)
                    }
                }
                val isPace = guidanceMode == TargetGuidanceMode.PACE
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isPace) GarminCyan.copy(alpha = 0.14f) else SurfaceCard,
                    modifier = Modifier.weight(1f).border(if (isPace) 1.dp else 0.5.dp, if (isPace) GarminCyan else SurfaceBorder, RoundedCornerShape(10.dp)).clickable { onSelectGuidanceMode(TargetGuidanceMode.PACE) },
                ) {
                    Row(modifier = Modifier.padding(vertical = 9.dp, horizontal = 8.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Rounded.DirectionsRun, null, tint = if (isPace) GarminCyan else TextSecondary, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Pace (min/km)", fontSize = 12.sp, fontWeight = if (isPace) FontWeight.SemiBold else FontWeight.Medium, color = if (isPace) GarminCyan else TextPrimary)
                    }
                }
            }
            Text("Bei hügeligem Terrain steuert die Herzfrequenz die Belastung stabiler als die Pace.", fontSize = 11.sp, color = TextMuted)
        }
    }
}

@Composable
private fun SelectedWorkoutDetailsCard(
    plannedItem: PlannedWorkout,
    workout: StructuredWorkout,
    guidanceMode: TargetGuidanceMode,
    cyclingGuidanceMode: CyclingGuidanceMode = CyclingGuidanceMode.HEART_RATE,
    ftpWatts: Int = 220,
    recentActivities: List<GarminActivity> = emptyList(),
    hasDirectPush: Boolean,
    activePreviewStepIndex: Int,
    primaryButtonFg: Color,
    onSelectGuidanceMode: (TargetGuidanceMode) -> Unit,
    onSelectCyclingGuidanceMode: (CyclingGuidanceMode) -> Unit = {},
    onUpdateCyclingFtp: (Int) -> Unit = {},
    onOpenRescheduleDialog: (PlannedWorkout) -> Unit,
    onToggleWorkoutCompleted: (String) -> Unit = {},
    onStartStrengthTimer: (PlannedWorkout) -> Unit = {},
    onSendWorkoutToWatch: (StructuredWorkout) -> Unit,
    onSelectPreviewStep: (Int) -> Unit,
) {
    val (sportIcon, _, sportLabel) = sportMeta(workout.sportType)
    val categoryColor = workoutCategoryColor(workout, plannedItem.isRaceDay)
    val isCycling = workout.sportType.uppercase().let { it.contains("CYCL") || it.contains("BIKE") || it.contains("RIDE") }
    val isStrength = workout.sportType.uppercase().contains("STRENGTH")
    val isRunning = !isCycling && !isStrength
    val matchingDone = remember(plannedItem.scheduledDate, workout.sportType, recentActivities) {
        recentActivities.firstOrNull {
            it.date == plannedItem.scheduledDate && it.matchesPlannedSport(workout.sportType)
        }
    }
    val isWorkoutDone = matchingDone != null || plannedItem.isCompleted

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SurfaceCard,
        modifier = Modifier.fillMaxWidth().border(0.5.dp, categoryColor.copy(alpha = 0.45f), RoundedCornerShape(20.dp)),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(shape = RoundedCornerShape(6.dp), color = categoryColor.copy(alpha = 0.14f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)) {
                        Icon(sportIcon, null, tint = categoryColor, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(workout.focusCategory.ifBlank { sportLabel }.uppercase(), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = categoryColor)
                    }
                }
                Surface(shape = RoundedCornerShape(6.dp), color = SurfaceCardElevated) {
                    Text(
                        text = formatShortDateWithDay(plannedItem.scheduledDate),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
                Surface(shape = RoundedCornerShape(6.dp), color = SurfaceCardElevated) {
                    val distLbl = workout.formatExpectedDistance(recentActivities)
                    Text(
                        text = "${workout.estimatedDurationMinutes} Min${distLbl?.let { " • $it" } ?: ""} • Load ${workout.estimatedTrainingLoad}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextSecondary,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
                if (isWorkoutDone) {
                    Surface(shape = RoundedCornerShape(6.dp), color = EpixEmerald.copy(alpha = 0.16f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        ) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = EpixEmerald, modifier = Modifier.size(11.dp))
                            Text(
                                text = "Absolviert",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = EpixEmerald,
                            )
                        }
                    }
                }
            }

            if (matchingDone != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EpixEmerald.copy(alpha = if (GarminThemeState.isLightMode) 0.10f else 0.16f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.6.dp, EpixEmerald.copy(alpha = 0.40f), RoundedCornerShape(12.dp)),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.CheckCircle, null, tint = EpixEmerald, modifier = Modifier.size(18.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Garmin-Aktivität erkannt: ${matchingDone.name}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val doneDist = if (matchingDone.distanceMeters >= 100f) {
                                " · ${String.format(Locale.GERMANY, "%.1f", matchingDone.distanceMeters / 1000f)} km"
                            } else ""
                            val doneHr = if (matchingDone.avgHeartRate > 0) " · Ø ${matchingDone.avgHeartRate} bpm" else ""
                            Text(
                                text = "${matchingDone.durationSeconds / 60} Min$doneDist$doneHr",
                                fontSize = 11.sp,
                                color = EpixEmerald,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(workout.title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Text(workout.coachReasoning, fontSize = 12.sp, color = TextSecondary, lineHeight = 17.sp)
            }

            if (isRunning) {
                GuidanceModeSelector(guidanceMode = guidanceMode, onSelectGuidanceMode = onSelectGuidanceMode)
            } else if (isCycling) {
                CyclingGuidanceSelector(
                    cyclingGuidanceMode = cyclingGuidanceMode,
                    ftpWatts = ftpWatts,
                    onSelectMode = onSelectCyclingGuidanceMode,
                    onUpdateFtp = onUpdateCyclingFtp,
                )
            }

            if (isStrength && workout.steps.isNotEmpty()) {
                Button(
                    onClick = { onStartStrengthTimer(plannedItem) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HrvViolet,
                        contentColor = Color.White,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(19.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Workout starten",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onOpenRescheduleDialog(plannedItem) },
                    colors = ButtonDefaults.buttonColors(containerColor = SurfaceCardElevated, contentColor = TextPrimary),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.CalendarToday, null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Verschieben", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                }
                Button(
                    onClick = { onSendWorkoutToWatch(workout) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (hasDirectPush) EpixEmerald else GarminCyan,
                        contentColor = if (hasDirectPush) Color(0xFF00210E) else primaryButtonFg,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1.3f),
                ) {
                    Icon(if (hasDirectPush) Icons.Rounded.Bolt else Icons.Rounded.Watch, null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(if (hasDirectPush) "An Uhr senden" else ".FIT exportieren", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                }
            }

            if (isStrength && matchingDone == null) {
                val isDone = plannedItem.isCompleted
                val toggleBg = if (isDone) {
                    EpixEmerald.copy(alpha = if (GarminThemeState.isLightMode) 0.12f else 0.18f)
                } else {
                    HrvViolet.copy(alpha = if (GarminThemeState.isLightMode) 0.08f else 0.14f)
                }
                val toggleBorder = if (isDone) EpixEmerald.copy(alpha = 0.55f) else HrvViolet.copy(alpha = 0.42f)
                val toggleFg = if (isDone) EpixEmerald else HrvViolet
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = toggleBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.8.dp, toggleBorder, RoundedCornerShape(12.dp))
                        .clickable { onToggleWorkoutCompleted(plannedItem.id) },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (isDone) Icons.Rounded.CheckCircle else Icons.Rounded.CheckCircleOutline,
                            contentDescription = null,
                            tint = toggleFg,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isDone) "Erledigt — Markierung entfernen" else "Krafttraining als erledigt markieren",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = toggleFg,
                        )
                    }
                }
            }

            val stepBlocks = remember(workout.id, workout.steps) { groupWorkoutStepsIntoBlocks(workout.steps) }
            val hasRepeatLoops = stepBlocks.any { it is WorkoutStepDisplayBlock.RepeatLoop }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (hasRepeatLoops) {
                        "Workout-Schritte (${stepBlocks.size} Blöcke · ${workout.steps.size} Schritte)"
                    } else {
                        "Workout-Schritte (${workout.steps.size})"
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                )
                if (workout.syncedToWatch) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.CheckCircle, null, tint = EpixEmerald, modifier = Modifier.size(14.dp))
                        Text("Synchronisiert", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = EpixEmerald)
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                stepBlocks.forEachIndexed { blockIdx, block ->
                    when (block) {
                        is WorkoutStepDisplayBlock.Single -> {
                            WorkoutStepRow(
                                step = block.step,
                                orderPrefix = "${blockIdx + 1}. ",
                                isSelectedOnWatch = block.originalIndex == activePreviewStepIndex,
                                onClick = { onSelectPreviewStep(block.originalIndex) },
                                guidanceMode = if (isRunning) guidanceMode else TargetGuidanceMode.HEART_RATE,
                                isCycling = isCycling,
                                isStrength = isStrength,
                                cyclingGuidanceMode = cyclingGuidanceMode,
                                ftpWatts = ftpWatts,
                                sportType = workout.sportType,
                                recentActivities = recentActivities,
                            )
                        }

                        is WorkoutStepDisplayBlock.RepeatLoop -> {
                            WorkoutRepeatLoopBlock(
                                blockNumber = blockIdx + 1,
                                loop = block,
                                activePreviewStepIndex = activePreviewStepIndex,
                                onSelectPreviewStep = onSelectPreviewStep,
                                guidanceMode = if (isRunning) guidanceMode else TargetGuidanceMode.HEART_RATE,
                                isCycling = isCycling,
                                isStrength = isStrength,
                                cyclingGuidanceMode = cyclingGuidanceMode,
                                ftpWatts = ftpWatts,
                                sportType = workout.sportType,
                                allSteps = workout.steps,
                                recentActivities = recentActivities,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrainingWeekCalendarCard(
    state: GarminDashboardState,
    activePlan: TrainingPlan?,
    selectedDate: String,
    selectedWorkoutId: String?,
    hasDirectPush: Boolean,
    primaryButtonFg: Color,
    onSelectCalendarDate: (String) -> Unit,
    onSelectPlannedWorkout: (String, String) -> Unit,
    onMoveOrSwapWorkout: (PlannedWorkout, String) -> Unit,
    onDraggingChanged: (Boolean) -> Unit,
    onDeletePlannedWorkout: (String, String) -> Unit,
    onToggleWorkoutCompleted: (String) -> Unit = {},
    onRestoreDailyWorkout: (String) -> Unit,
    onSendWeekToWatch: (String) -> Unit,
    onOpenAddManualWorkout: (String) -> Unit = {},
) {
    val today = LocalDate.now()
    val todayStr = today.toString()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    var draggingWorkout by remember { mutableStateOf<PlannedWorkout?>(null) }
    var dragPointerRootX by remember { mutableFloatStateOf(0f) }
    var dragPointerRootY by remember { mutableFloatStateOf(0f) }
    var dragGrabOffsetY by remember { mutableFloatStateOf(0f) }
    var hoverTargetDate by remember { mutableStateOf<String?>(null) }
    var edgeFlipDir by remember { mutableIntStateOf(0) }
    var pagerRootBounds by remember { mutableStateOf<Rect?>(null) }
    val daySlotBoundsByPage = remember { mutableStateMapOf<Int, MutableMap<String, Rect>>() }
    val isAnyDragging = draggingWorkout != null
    val thisWeekMonday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val baseDate = runCatching { LocalDate.parse(selectedDate) }.getOrDefault(today)
    val selectedMonday = baseDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    val weekMondays = remember(activePlan?.id, activePlan?.startDate, activePlan?.raceDate, thisWeekMonday) {
        if (activePlan != null && activePlan.weeks.isNotEmpty()) {
            val firstPlanMon = runCatching { LocalDate.parse(activePlan.weeks.first().startDate) }.getOrDefault(thisWeekMonday)
            val lastPlanMon = runCatching { LocalDate.parse(activePlan.weeks.last().startDate) }.getOrDefault(thisWeekMonday)
            val startMon = minOf(thisWeekMonday, firstPlanMon)
            val endMon = maxOf(thisWeekMonday.plusWeeks(4), lastPlanMon)
            generateSequence(startMon) { it.plusWeeks(1) }
                .takeWhile { !it.isAfter(endMon) }
                .toList()
        } else {
            (-2..12).map { thisWeekMonday.plusWeeks(it.toLong()) }
        }
    }

    val targetPageIndex = weekMondays.indexOfFirst { it == selectedMonday }
        .takeIf { it >= 0 }
        ?: weekMondays.indexOfFirst { it == thisWeekMonday }.coerceAtLeast(0)

    val pagerState = rememberPagerState(initialPage = targetPageIndex) { weekMondays.size }
    val pillListState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    fun resolveHoverTarget(pageIdx: Int, pointerY: Float): String? {
        val slots = daySlotBoundsByPage[pageIdx] ?: return null
        if (slots.isEmpty()) return null
        val direct = slots.entries.firstOrNull { pointerY in it.value.top..it.value.bottom }?.key
        return direct ?: slots.entries.minByOrNull {
            val centerY = (it.value.top + it.value.bottom) / 2f
            kotlin.math.abs(centerY - pointerY)
        }?.key
    }

    LaunchedEffect(targetPageIndex) {
        if (draggingWorkout != null) return@LaunchedEffect
        if (pagerState.currentPage != targetPageIndex) {
            pagerState.animateScrollToPage(targetPageIndex)
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        pillListState.animateScrollToItem((pagerState.currentPage - 2).coerceAtLeast(0))
    }

    LaunchedEffect(pagerState.currentPage, draggingWorkout?.id, dragPointerRootY) {
        if (draggingWorkout != null) {
            hoverTargetDate = resolveHoverTarget(pagerState.currentPage, dragPointerRootY)
        }
    }

    LaunchedEffect(draggingWorkout?.id, edgeFlipDir) {
        if (draggingWorkout == null || edgeFlipDir == 0) return@LaunchedEffect
        delay(420L)
        while (draggingWorkout != null && edgeFlipDir != 0) {
            val nextPage = (pagerState.currentPage + edgeFlipDir).coerceIn(0, weekMondays.lastIndex)
            if (nextPage == pagerState.currentPage) break
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            pagerState.animateScrollToPage(nextPage)
            hoverTargetDate = resolveHoverTarget(nextPage, dragPointerRootY)
            delay(650L)
        }
    }

    LaunchedEffect(pagerState.settledPage) {
        if (draggingWorkout != null) return@LaunchedEffect
        val pageMonday = weekMondays.getOrNull(pagerState.settledPage) ?: return@LaunchedEffect
        val curSelMon = runCatching { LocalDate.parse(selectedDate) }.getOrDefault(today)
            .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        if (pageMonday != curSelMon) {
            val pageEnd = pageMonday.plusDays(6)
            val nextDate = when {
                today in pageMonday..pageEnd -> todayStr
                else -> state.plannedWorkouts.firstOrNull {
                    it.scheduledDate >= pageMonday.toString() && it.scheduledDate <= pageEnd.toString()
                }?.scheduledDate ?: pageMonday.toString()
            }
            onSelectCalendarDate(nextDate)
        }
    }

    val currentMonday = weekMondays.getOrNull(pagerState.currentPage) ?: selectedMonday
    val formatter = DateTimeFormatter.ofPattern("d. MMM")
    val rangeStr = "${currentMonday.format(formatter)} – ${currentMonday.plusDays(6).format(formatter)}"
    val currentPlanWeek = activePlan?.weeks?.firstOrNull { it.startDate == currentMonday.toString() }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SurfaceCard,
        modifier = Modifier.fillMaxWidth().border(0.5.dp, SurfaceBorder, RoundedCornerShape(20.dp)),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                val canGoPrev = pagerState.currentPage > 0
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SurfaceCardElevated,
                    modifier = Modifier.size(34.dp).clickable(enabled = canGoPrev) {
                        coroutineScope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                    },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.ChevronLeft, "Vorige Woche", tint = if (canGoPrev) TextPrimary else TextMuted.copy(alpha = 0.4f), modifier = Modifier.size(20.dp))
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (currentPlanWeek != null) "Woche ${currentPlanWeek.weekNumber}/${activePlan.totalWeeks} · ${currentPlanWeek.phase.shortLabel}" else "Trainingswoche",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = currentPlanWeek?.let { phaseColor(it.phase) } ?: TextSecondary,
                    )
                    Text(rangeStr, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                }

                val canGoNext = pagerState.currentPage < weekMondays.lastIndex
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SurfaceCardElevated,
                    modifier = Modifier.size(34.dp).clickable(enabled = canGoNext) {
                        coroutineScope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.ChevronRight, "Nächste Woche", tint = if (canGoNext) TextPrimary else TextMuted.copy(alpha = 0.4f), modifier = Modifier.size(20.dp))
                    }
                }
            }

            // Wochen-Schnellleiste
            LazyRow(state = pillListState, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                itemsIndexed(weekMondays) { index, mon ->
                    val planWk = activePlan?.weeks?.firstOrNull { it.startDate == mon.toString() }
                    val isCurrentPage = index == pagerState.currentPage
                    val pillColor = planWk?.let { phaseColor(it.phase) } ?: GarminCyan
                    val label = when {
                        planWk != null && planWk.isDeload -> "W${planWk.weekNumber}·D"
                        planWk != null -> "W${planWk.weekNumber}"
                        mon == thisWeekMonday -> "Heute"
                        else -> mon.format(DateTimeFormatter.ofPattern("d.M."))
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isCurrentPage) pillColor.copy(alpha = 0.20f) else SurfaceCardElevated,
                        modifier = Modifier
                            .border(if (isCurrentPage) 1.dp else 0.5.dp, if (isCurrentPage) pillColor else SurfaceBorder.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .clickable { coroutineScope.launch { pagerState.animateScrollToPage(index) } },
                    ) {
                        Text(
                            text = label,
                            fontSize = 10.sp,
                            fontWeight = if (isCurrentPage) FontWeight.Bold else FontWeight.Medium,
                            color = if (isCurrentPage) pillColor else TextSecondary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        )
                    }
                }
            }

            // Seitlich durchwischbarer Wochen-Pager (während Drag per Rand-Auto-Flip wochenübergreifend!)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { coords -> pagerRootBounds = coords.boundsInRoot() },
            ) {
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 3,
                    pageSpacing = 12.dp,
                    userScrollEnabled = !isAnyDragging,
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier.fillMaxWidth(),
                ) { pageIndex ->
                    val monday = weekMondays[pageIndex]
                    val weekDays = (0..6).map { monday.plusDays(it.toLong()) }
                    val planWeekSummary = activePlan?.weeks?.firstOrNull { it.startDate == monday.toString() }
                    val pendingWeekWorkouts = state.plannedWorkouts.count { p ->
                        val doneForWorkout = p.isCompleted || state.activities.any { it.date == p.scheduledDate && it.matchesPlannedSport(p.workout.sportType) }
                        p.scheduledDate >= monday.toString() &&
                            p.scheduledDate <= monday.plusDays(6).toString() &&
                            p.scheduledDate >= todayStr &&
                            !doneForWorkout &&
                            p.scheduledDate !in state.restDays
                    }

                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (planWeekSummary != null || (hasDirectPush && pendingWeekWorkouts > 0)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            if (planWeekSummary != null) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                                    val summaryTxt = buildString {
                                        append("~${String.format(Locale.GERMANY, "%.0f km", planWeekSummary.targetDistanceKm)}")
                                        if (planWeekSummary.targetCyclingMinutes > 0) append(" · ${formatHoursMinutes(planWeekSummary.targetCyclingMinutes)} Rad")
                                        if (planWeekSummary.strengthSessionCount > 0) append(" · ${planWeekSummary.strengthSessionCount}× Kraft")
                                    }
                                    Text(summaryTxt, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = TextSecondary)
                                    if (planWeekSummary.isDeload) {
                                        Surface(shape = RoundedCornerShape(5.dp), color = SolarAmber.copy(alpha = 0.16f)) {
                                            Text("Deload", fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = SolarAmber, modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp))
                                        }
                                    }
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }

                            if (hasDirectPush && pendingWeekWorkouts > 0) {
                                Button(
                                    onClick = { onSendWeekToWatch(monday.toString()) },
                                    enabled = !state.isSendingWeekToWatch,
                                    colors = ButtonDefaults.buttonColors(containerColor = GarminCyan, contentColor = primaryButtonFg),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(30.dp),
                                ) {
                                    if (state.isSendingWeekToWatch) {
                                        CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 1.5.dp, color = primaryButtonFg)
                                    } else {
                                        Icon(Icons.Rounded.Bolt, null, modifier = Modifier.size(13.dp))
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Senden ($pendingWeekWorkouts)", fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        weekDays.forEach { date ->
                            val dateStr = date.toString()
                            val isToday = date == today
                            val isPastDate = dateStr < todayStr
                            val isDaySelected = dateStr == selectedDate
                            val dayLabel = shortDayName(date.dayOfWeek)
                            val dayActivities = state.activities.filter { it.date == dateStr }
                            val isRestDay = state.restDays.contains(dateStr)
                            val dayWorkouts = if (isRestDay) emptyList() else {
                                val planned = state.plannedWorkouts.filter { it.scheduledDate == dateStr }
                                if (planned.isNotEmpty()) planned
                                else if (isToday && state.activeWorkout != null && activePlan == null) {
                                    listOf(PlannedWorkout(id = "daily-suggested-today", scheduledDate = dateStr, workout = state.activeWorkout!!))
                                } else emptyList()
                            }
                            val isSourceDay = draggingWorkout?.scheduledDate == dateStr
                            val isHoverTarget = draggingWorkout != null &&
                                hoverTargetDate == dateStr &&
                                dateStr != draggingWorkout?.scheduledDate
                            val willSwap = isHoverTarget && !isPastDate && dayWorkouts.isNotEmpty()
                            val dropBorderColor = when {
                                isHoverTarget && isPastDate -> TextMuted.copy(alpha = 0.4f)
                                willSwap -> SolarAmber
                                isHoverTarget -> GarminCyan
                                else -> null
                            }

                            Column(
                                verticalArrangement = Arrangement.spacedBy(7.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .zIndex(if (isSourceDay) 10f else 0f)
                                    .onGloballyPositioned { coords ->
                                        daySlotBoundsByPage.getOrPut(pageIndex) { mutableMapOf() }[dateStr] = coords.boundsInRoot()
                                    },
                            ) {
                                // Ruhetag oder absolvierte Aktivität(en) ohne weitere offene Einheiten
                                if (dayWorkouts.isEmpty()) {
                                    val completedAct = dayActivities.firstOrNull()
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = when {
                                            isHoverTarget && !isPastDate -> GarminCyan.copy(alpha = 0.12f)
                                            isDaySelected -> SurfaceCardElevated
                                            else -> SurfaceCard
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(
                                                width = if (dropBorderColor != null) 1.5.dp else if (isDaySelected) 1.dp else 0.5.dp,
                                                color = dropBorderColor ?: if (isDaySelected) GarminCyan else SurfaceBorder.copy(alpha = 0.45f),
                                                shape = RoundedCornerShape(12.dp),
                                            )
                                            .clickable { onSelectCalendarDate(dateStr) },
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                modifier = Modifier.weight(1f),
                                            ) {
                                                DayBadgeColumn(dayLabel, date.dayOfMonth, isToday, isDaySelected)
                                                if (completedAct != null) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                            Icon(Icons.Rounded.CheckCircle, null, tint = EpixEmerald, modifier = Modifier.size(13.dp))
                                                            Text("Absolviert", fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = EpixEmerald)
                                                        }
                                                        Text(completedAct.name, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        val distKm = String.format(Locale.GERMANY, "%.1f km", completedAct.distanceMeters / 1000f)
                                                        val paceStr = String.format("%d:%02d /km", completedAct.avgPaceSecPerKm / 60, completedAct.avgPaceSecPerKm % 60)
                                                        Text("$distKm • $paceStr • TE ${String.format(Locale.GERMANY, "%.1f", completedAct.aerobicTrainingEffect)}", fontSize = 10.sp, color = TextSecondary)
                                                    }
                                                } else {
                                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                                        Text("Ruhetag", fontSize = 12.sp, color = TextMuted)
                                                        if (isToday && isRestDay) {
                                                            Surface(shape = RoundedCornerShape(6.dp), color = SurfaceCardElevated, modifier = Modifier.clickable { onRestoreDailyWorkout(dateStr) }) {
                                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)) {
                                                                    Icon(Icons.Rounded.Restore, null, tint = GarminCyan, modifier = Modifier.size(12.dp))
                                                                    Text("Vorschlag", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = GarminCyan)
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                            if (isHoverTarget) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = if (isPastDate) SurfaceCardElevated else GarminCyan.copy(alpha = 0.18f),
                                                ) {
                                                    Text(
                                                        text = if (isPastDate) "Vergangen" else "Hier ablegen",
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isPastDate) TextMuted else GarminCyan,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                                    )
                                                }
                                            } else if (activePlan == null && !isPastDate) {
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = GarminCyan.copy(alpha = 0.14f),
                                                    modifier = Modifier
                                                        .size(30.dp)
                                                        .clickable { onOpenAddManualWorkout(dateStr) },
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Add,
                                                            contentDescription = "Training hinzufügen",
                                                            tint = GarminCyan,
                                                            modifier = Modifier.size(18.dp),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    // Eine oder mehrere geplante Einheiten (Multi-Sport!) an diesem Tag
                                    dayWorkouts.forEachIndexed { wIdx, dw ->
                                        val isDraggingThis = draggingWorkout?.id == dw.id
                                        val isWorkoutSelected = isDaySelected && (selectedWorkoutId == dw.id || (selectedWorkoutId == null && wIdx == 0))
                                        val (sportIcon, _, _) = sportMeta(dw.workout.sportType)
                                        val catColor = workoutCategoryColor(dw.workout, dw.isRaceDay)
                                        val matchingDone = dayActivities.firstOrNull {
                                            it.matchesPlannedSport(dw.workout.sportType)
                                        }
                                        val isStrengthWorkout = dw.workout.sportType.uppercase().contains("STRENGTH")
                                        val isWorkoutDone = matchingDone != null || dw.isCompleted
                                        val canDrag = !isWorkoutDone

                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = when {
                                                isDraggingThis -> SurfaceCardElevated
                                                isHoverTarget && wIdx == 0 && !isPastDate -> SolarAmber.copy(alpha = 0.12f)
                                                isWorkoutSelected -> catColor.copy(alpha = if (GarminThemeState.isLightMode) 0.12f else 0.20f)
                                                else -> catColor.copy(alpha = if (GarminThemeState.isLightMode) 0.06f else 0.12f)
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .zIndex(if (isDraggingThis) 10f else 0f)
                                                .graphicsLayer {
                                                    if (isDraggingThis) {
                                                        alpha = 0.28f
                                                    }
                                                }
                                                .border(
                                                    width = when {
                                                        isDraggingThis -> 1.5.dp
                                                        dropBorderColor != null && wIdx == 0 -> 1.5.dp
                                                        isWorkoutSelected -> 1.dp
                                                        else -> 0.5.dp
                                                    },
                                                    color = when {
                                                        isDraggingThis -> catColor
                                                        dropBorderColor != null && wIdx == 0 -> dropBorderColor
                                                        isWorkoutSelected -> catColor.copy(alpha = 0.9f)
                                                        dw.isRaceDay -> HeartCrimson.copy(alpha = 0.65f)
                                                        else -> catColor.copy(alpha = 0.28f)
                                                    },
                                                    shape = RoundedCornerShape(12.dp),
                                                )
                                                .then(
                                                    if (canDrag) {
                                                        val edgeThresholdPx = with(density) { 54.dp.toPx() }
                                                        Modifier.pointerInput(dw.id, dateStr, todayStr, pageIndex) {
                                                            detectDragGesturesAfterLongPress(
                                                                onDragStart = { startOffset ->
                                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                    val slotRect = daySlotBoundsByPage[pageIndex]?.get(dateStr)
                                                                    dragPointerRootX = (slotRect?.left ?: 0f) + startOffset.x
                                                                    dragPointerRootY = (slotRect?.top ?: 0f) + startOffset.y
                                                                    dragGrabOffsetY = startOffset.y.coerceIn(0f, 90f)
                                                                    draggingWorkout = dw
                                                                    edgeFlipDir = 0
                                                                    hoverTargetDate = dateStr
                                                                    onDraggingChanged(true)
                                                                },
                                                                onDrag = { change, dragAmount ->
                                                                    change.consume()
                                                                    dragPointerRootX += dragAmount.x
                                                                    dragPointerRootY += dragAmount.y
                                                                    val pBounds = pagerRootBounds
                                                                    edgeFlipDir = when {
                                                                        pBounds != null && dragPointerRootX >= pBounds.right - edgeThresholdPx && pagerState.currentPage < weekMondays.lastIndex -> 1
                                                                        pBounds != null && dragPointerRootX <= pBounds.left + edgeThresholdPx && pagerState.currentPage > 0 -> -1
                                                                        else -> 0
                                                                    }
                                                                    hoverTargetDate = resolveHoverTarget(pagerState.currentPage, dragPointerRootY)
                                                                },
                                                                onDragEnd = {
                                                                    val src = draggingWorkout
                                                                    val target = hoverTargetDate
                                                                    draggingWorkout = null
                                                                    hoverTargetDate = null
                                                                    edgeFlipDir = 0
                                                                    onDraggingChanged(false)
                                                                    if (src != null && target != null && target != src.scheduledDate && target >= todayStr) {
                                                                        onMoveOrSwapWorkout(src, target)
                                                                        onSelectCalendarDate(target)
                                                                    }
                                                                },
                                                                onDragCancel = {
                                                                    draggingWorkout = null
                                                                    hoverTargetDate = null
                                                                    edgeFlipDir = 0
                                                                    onDraggingChanged(false)
                                                                },
                                                            )
                                                        }
                                                    } else Modifier
                                                )
                                                .clickable { onSelectPlannedWorkout(dw.id, dateStr) },
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                                    Box(
                                                        modifier = Modifier
                                                            .width(4.dp)
                                                            .height(38.dp)
                                                            .clip(RoundedCornerShape(2.dp))
                                                            .background(catColor)
                                                    )
                                                    if (wIdx == 0) {
                                                        DayBadgeColumn(dayLabel, date.dayOfMonth, isToday, isWorkoutSelected)
                                                    } else {
                                                        Box(modifier = Modifier.width(42.dp), contentAlignment = Alignment.Center) {
                                                            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(catColor.copy(alpha = 0.7f)))
                                                        }
                                                    }
                                                    Surface(shape = RoundedCornerShape(8.dp), color = catColor.copy(alpha = 0.16f), modifier = Modifier.size(28.dp)) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(sportIcon, null, tint = catColor, modifier = Modifier.size(15.dp))
                                                        }
                                                    }
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                            val pillColor = if (isWorkoutDone) EpixEmerald else catColor
                                                            Surface(shape = RoundedCornerShape(4.dp), color = pillColor.copy(alpha = 0.15f)) {
                                                                Text(
                                                                    text = if (isWorkoutDone) "Absolviert" else dw.workout.focusCategory,
                                                                    fontSize = 9.sp,
                                                                    fontWeight = FontWeight.SemiBold,
                                                                    color = pillColor,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis,
                                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                                )
                                                            }
                                                            if (dw.workout.syncedToWatch || isWorkoutDone) {
                                                                Icon(Icons.Rounded.CheckCircle, null, tint = EpixEmerald, modifier = Modifier.size(11.dp))
                                                            }
                                                        }
                                                        val distLbl = dw.workout.formatExpectedDistance(state.activities)
                                                        Text(dw.workout.title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        Text("${dw.workout.estimatedDurationMinutes} Min${distLbl?.let { " • $it" } ?: ""} • Load ${dw.workout.estimatedTrainingLoad}", fontSize = 10.sp, color = TextSecondary)
                                                    }
                                                }
                                                if (isHoverTarget && wIdx == 0) {
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = if (isPastDate) SurfaceCardElevated else SolarAmber.copy(alpha = 0.18f),
                                                    ) {
                                                        Text(
                                                            text = if (isPastDate) "Vergangen" else "Tauschen",
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (isPastDate) TextMuted else SolarAmber,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                                        )
                                                    }
                                                } else if (isStrengthWorkout && matchingDone == null) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        IconButton(onClick = { onToggleWorkoutCompleted(dw.id) }, modifier = Modifier.size(28.dp)) {
                                                            Icon(
                                                                imageVector = if (dw.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.CheckCircleOutline,
                                                                contentDescription = if (dw.isCompleted) "Markierung entfernen" else "Als erledigt markieren",
                                                                tint = if (dw.isCompleted) EpixEmerald else HrvViolet.copy(alpha = 0.72f),
                                                                modifier = Modifier.size(18.dp),
                                                            )
                                                        }
                                                        if (!dw.isCompleted) {
                                                            IconButton(onClick = { onDeletePlannedWorkout(dw.id, dateStr) }, modifier = Modifier.size(26.dp)) {
                                                                Icon(Icons.Rounded.Close, "Entfernen", tint = TextMuted, modifier = Modifier.size(15.dp))
                                                            }
                                                        }
                                                    }
                                                } else if (!isWorkoutDone) {
                                                    IconButton(onClick = { onDeletePlannedWorkout(dw.id, dateStr) }, modifier = Modifier.size(28.dp)) {
                                                        Icon(Icons.Rounded.Close, "Entfernen", tint = TextMuted, modifier = Modifier.size(15.dp))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (pendingWeekWorkouts > 0) {
                        Text(
                            text = "Tipp: Einheit gedrückt halten & ziehen – zum linken/rechten Rand ziehen wechselt die Woche",
                            fontSize = 10.sp,
                            color = TextMuted,
                            modifier = Modifier.padding(top = 2.dp, start = 4.dp),
                        )
                    }
                }
            }

            // Edge-Zonen-Indikatoren + schwebende Drag-Vorschau für wochenübergreifendes Verschieben
            val activeDrag = draggingWorkout
            val pBounds = pagerRootBounds
            if (activeDrag != null && pBounds != null) {
                if (pagerState.currentPage > 0) {
                    val activeLeft = edgeFlipDir == -1
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (activeLeft) GarminCyan.copy(alpha = 0.24f) else SurfaceCardElevated.copy(alpha = 0.85f),
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .zIndex(15f)
                            .border(
                                width = if (activeLeft) 1.5.dp else 0.5.dp,
                                color = if (activeLeft) GarminCyan else SurfaceBorder,
                                shape = RoundedCornerShape(10.dp),
                            ),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 14.dp),
                        ) {
                            Icon(Icons.Rounded.ChevronLeft, null, tint = if (activeLeft) GarminCyan else TextMuted, modifier = Modifier.size(18.dp))
                            Text("Vorige", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = if (activeLeft) GarminCyan else TextMuted)
                        }
                    }
                }
                if (pagerState.currentPage < weekMondays.lastIndex) {
                    val activeRight = edgeFlipDir == 1
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (activeRight) GarminCyan.copy(alpha = 0.24f) else SurfaceCardElevated.copy(alpha = 0.85f),
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .zIndex(15f)
                            .border(
                                width = if (activeRight) 1.5.dp else 0.5.dp,
                                color = if (activeRight) GarminCyan else SurfaceBorder,
                                shape = RoundedCornerShape(10.dp),
                            ),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 14.dp),
                        ) {
                            Icon(Icons.Rounded.ChevronRight, null, tint = if (activeRight) GarminCyan else TextMuted, modifier = Modifier.size(18.dp))
                            Text("Nächste", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = if (activeRight) GarminCyan else TextMuted)
                        }
                    }
                }

                val ghostCatColor = workoutCategoryColor(activeDrag.workout, activeDrag.isRaceDay)
                val targetDateLabel = when {
                    edgeFlipDir == -1 -> "‹ Vorige Woche"
                    edgeFlipDir == 1 -> "Nächste Woche ›"
                    hoverTargetDate != null -> runCatching {
                        val td = LocalDate.parse(hoverTargetDate)
                        "→ ${shortDayName(td.dayOfWeek)}, ${td.format(DateTimeFormatter.ofPattern("d. MMM"))}"
                    }.getOrDefault("")
                    else -> ""
                }
                val ghostY = (dragPointerRootY - pBounds.top - dragGrabOffsetY).coerceIn(0f, (pBounds.height - 56f).coerceAtLeast(0f))
                val ghostX = ((dragPointerRootX - pBounds.center.x) * 0.12f).coerceIn(-28f, 28f)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceCardElevated,
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .fillMaxWidth(0.86f)
                        .align(Alignment.TopCenter)
                        .zIndex(20f)
                        .graphicsLayer {
                            translationX = ghostX
                            translationY = ghostY
                            scaleX = 1.03f
                            scaleY = 1.03f
                        }
                        .border(1.5.dp, ghostCatColor, RoundedCornerShape(12.dp)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(28.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(ghostCatColor),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeDrag.workout.title,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${activeDrag.workout.estimatedDurationMinutes} Min · Load ${activeDrag.workout.estimatedTrainingLoad}",
                                fontSize = 10.sp,
                                color = TextSecondary,
                            )
                        }
                        if (targetDateLabel.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = (if (edgeFlipDir != 0) GarminCyan else ghostCatColor).copy(alpha = 0.18f),
                            ) {
                                Text(
                                    text = targetDateLabel,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (edgeFlipDir != 0) GarminCyan else ghostCatColor,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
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

@Composable
private fun DayBadgeColumn(dayLabel: String, dayOfMonth: Int, isToday: Boolean, isSelected: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(42.dp)) {
        Text(
            text = dayLabel,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (isToday || isSelected) GarminCyan else TextPrimary,
        )
        Text(
            text = "$dayOfMonth.",
            fontSize = 11.sp,
            color = if (isToday) GarminCyan else TextSecondary,
        )
        if (isToday) {
            Surface(shape = RoundedCornerShape(3.dp), color = GarminCyan.copy(alpha = 0.16f), modifier = Modifier.padding(top = 2.dp)) {
                Text("HEUTE", fontSize = 7.sp, fontWeight = FontWeight.Bold, color = GarminCyan, modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp))
            }
        }
    }
}

@Composable
private fun WorkoutRepeatLoopBlock(
    blockNumber: Int,
    loop: WorkoutStepDisplayBlock.RepeatLoop,
    activePreviewStepIndex: Int,
    onSelectPreviewStep: (Int) -> Unit,
    guidanceMode: TargetGuidanceMode = TargetGuidanceMode.HEART_RATE,
    isCycling: Boolean = false,
    isStrength: Boolean = false,
    cyclingGuidanceMode: CyclingGuidanceMode = CyclingGuidanceMode.HEART_RATE,
    ftpWatts: Int = 220,
    sportType: String = if (isStrength) "STRENGTH_TRAINING" else if (isCycling) "CYCLING" else "RUNNING",
    allSteps: List<WorkoutStep> = emptyList(),
    recentActivities: List<GarminActivity> = emptyList(),
) {
    val accentColor = when {
        isStrength -> HrvViolet
        isCycling -> ReadinessGreen
        else -> GarminCyan
    }
    val isLight = GarminThemeState.isLightMode
    val totalMin = loop.totalDurationSeconds / 60
    val totalSec = loop.totalDurationSeconds % 60
    val formattedTotal = if (totalSec == 0) "$totalMin:00 min" else String.format("%d:%02d min", totalMin, totalSec)
    val totalDurText = if (loop.hasApproximateDuration) "~$formattedTotal" else formattedTotal
    val loopDist = remember(loop, sportType, allSteps, recentActivities.size) {
        loop.formatExpectedDistance(sportType, allSteps, recentActivities)
    }
    val loopHeaderRight = if (loopDist != null) "$totalDurText · $loopDist" else totalDurText
    val firstIdx = loop.originalIndices.firstOrNull() ?: 0

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = accentColor.copy(alpha = if (isLight) 0.06f else 0.10f),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accentColor.copy(alpha = 0.38f), RoundedCornerShape(16.dp)),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "$blockNumber.",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accentColor.copy(alpha = if (isLight) 0.14f else 0.22f),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Repeat,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "${loop.repeatCount}× Wiederholen",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
                Text(
                    text = loopHeaderRight,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextSecondary,
                    softWrap = false,
                    maxLines = 1,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .fillMaxHeight()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(accentColor.copy(alpha = 0.45f))
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    loop.patternSteps.forEachIndexed { patIdx, patStep ->
                        val isSelected = activePreviewStepIndex in loop.originalIndices &&
                            ((activePreviewStepIndex - firstIdx) % loop.patternSteps.size == patIdx)
                        WorkoutStepRow(
                            step = patStep,
                            orderPrefix = "",
                            isSelectedOnWatch = isSelected,
                            onClick = { onSelectPreviewStep(firstIdx + patIdx) },
                            guidanceMode = guidanceMode,
                            isCycling = isCycling,
                            isStrength = isStrength,
                            cyclingGuidanceMode = cyclingGuidanceMode,
                            ftpWatts = ftpWatts,
                            sportType = sportType,
                            recentActivities = recentActivities,
                        )
                    }
                }
            }

            if (loop.omitLastStepOnFinalRep) {
                Text(
                    text = "Nach der letzten Wiederholung ohne abschließende Pause weiter.",
                    fontSize = 10.sp,
                    color = TextMuted,
                    modifier = Modifier.padding(start = 11.dp),
                )
            }
        }
    }
}

@Composable
private fun WorkoutStepRow(
    step: WorkoutStep,
    isSelectedOnWatch: Boolean,
    onClick: () -> Unit,
    guidanceMode: TargetGuidanceMode = TargetGuidanceMode.HEART_RATE,
    isCycling: Boolean = false,
    isStrength: Boolean = false,
    cyclingGuidanceMode: CyclingGuidanceMode = CyclingGuidanceMode.HEART_RATE,
    ftpWatts: Int = 220,
    orderPrefix: String? = "${step.stepOrder}. ",
    sportType: String = if (isStrength) "STRENGTH_TRAINING" else if (isCycling) "CYCLING" else "RUNNING",
    recentActivities: List<GarminActivity> = emptyList(),
) {
    val zoneColor = if (isStrength) {
        when (step.phase.uppercase()) {
            "WARMUP", "COOLDOWN" -> Zone2Blue
            "RECOVERY" -> Zone1Gray
            else -> HrvViolet
        }
    } else {
        when (step.targetHrZone) {
            1 -> Zone1Gray
            2 -> Zone2Blue
            3 -> Zone3Green
            4 -> Zone4Orange
            else -> Zone5Red
        }
    }
    val min = step.durationSeconds / 60
    val sec = step.durationSeconds % 60
    val rawDur = if (sec == 0) "${min}:00 min" else String.format("%d:%02d min", min, sec)
    val durText = if (step.waitForLapPress) "~$rawDur" else rawDur
    val isLight = GarminThemeState.isLightMode
    val cardBg = if (isSelectedOnWatch) {
        if (isLight) zoneColor.copy(alpha = 0.12f) else zoneColor.copy(alpha = 0.18f)
    } else SurfaceCardElevated
    val cardBorder = if (isSelectedOnWatch) zoneColor else SurfaceBorder.copy(alpha = 0.55f)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cardBg,
        modifier = Modifier
            .fillMaxWidth()
            .border(if (isSelectedOnWatch) 1.5.dp else 0.5.dp, cardBorder, RoundedCornerShape(14.dp))
            .clickable { onClick() },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(modifier = Modifier.width(5.dp).height(40.dp).clip(RoundedCornerShape(3.dp)).background(zoneColor))
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${orderPrefix.orEmpty()}${step.title}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                            maxLines = if (isStrength) 2 else 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (!isStrength) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Z${step.targetHrZone}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = zoneColor, maxLines = 1, softWrap = false)
                        }
                        if (step.waitForLapPress) {
                            Spacer(modifier = Modifier.width(5.dp))
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = SolarAmber.copy(alpha = 0.16f),
                            ) {
                                Text(
                                    text = "Back/Lap",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SolarAmber,
                                    softWrap = false,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = step.notes,
                        fontSize = 11.sp,
                        color = TextSecondary,
                        maxLines = if (isStrength) 4 else 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 15.sp,
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(start = 8.dp)) {
                if (isStrength) {
                    val isActiveExercise = step.phase.uppercase() !in setOf("WARMUP", "RECOVERY", "COOLDOWN")
                    Text(
                        text = step.targetPaceOrPower.ifBlank { durText },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isActiveExercise) HrvViolet else TextSecondary,
                        softWrap = false,
                        maxLines = 1,
                    )
                    Text(
                        text = durText,
                        fontSize = 10.sp,
                        color = TextSecondary,
                        softWrap = false,
                        maxLines = 1,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                } else {
                    val stepDist = remember(step, sportType, recentActivities.size) {
                        step.formatExpectedDistance(sportType, recentActivities)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(durText, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = TextPrimary, softWrap = false, maxLines = 1, style = TextStyle(fontFeatureSettings = "tnum"))
                        if (stepDist != null) {
                            Text("· $stepDist", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = TextSecondary, softWrap = false, maxLines = 1, style = TextStyle(fontFeatureSettings = "tnum"))
                        }
                    }
                }
                if (isStrength) {
                    // Kein Puls-Hinweis bei Kraft-/Mobility-Sätzen
                } else if (isCycling && cyclingGuidanceMode == CyclingGuidanceMode.POWER) {
                    Text(formatCyclingPowerZone(step.targetHrZone, ftpWatts), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = ReadinessGreen, softWrap = false, maxLines = 1)
                    Text("${step.targetHrBpmMin}–${step.targetHrBpmMax} bpm (Z${step.targetHrZone})", fontSize = 10.sp, color = TextSecondary, softWrap = false, maxLines = 1)
                } else if (guidanceMode == TargetGuidanceMode.HEART_RATE) {
                    Text("${step.targetHrBpmMin}–${step.targetHrBpmMax} bpm", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = zoneColor, softWrap = false, maxLines = 1)
                    Text(step.targetPaceOrPower, fontSize = 10.sp, color = TextSecondary, softWrap = false, maxLines = 1)
                } else {
                    Text(step.targetPaceOrPower, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = GarminCyan, softWrap = false, maxLines = 1)
                    Text("${step.targetHrBpmMin}–${step.targetHrBpmMax} bpm (Z${step.targetHrZone})", fontSize = 10.sp, color = TextSecondary, softWrap = false, maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun ApiAndWatchSettingsTab(
    state: GarminDashboardState,
    onSyncPersonalApi: (String) -> Unit,
    onSaveGeminiConfig: (String, String) -> Unit = { _, _ -> },
    onSaveIntervalsConfig: (String, String) -> Unit = { _, _ -> },
    onSaveSyncServerConfig: (String, String, Boolean) -> Unit = { _, _, _ -> },
    onFetchGeminiModels: (String) -> Unit = {},
    onSelectThemeMode: (AppThemeMode) -> Unit = {},
) {
    var apiKeyInput by remember(state.apiConfig.personalApiKey) {
        mutableStateOf(state.apiConfig.personalApiKey)
    }
    var geminiKeyInput by remember(state.apiConfig.geminiApiKey) {
        mutableStateOf(state.apiConfig.geminiApiKey)
    }
    var selectedGeminiModel by remember(state.apiConfig.geminiModel) {
        mutableStateOf(state.apiConfig.geminiModel.ifBlank { "gemini-3.5-flash-lite" })
    }
    var intervalsAthleteIdInput by remember(state.apiConfig.intervalsAthleteId) {
        mutableStateOf(state.apiConfig.intervalsAthleteId)
    }
    var intervalsApiKeyInput by remember(state.apiConfig.intervalsApiKey) {
        mutableStateOf(state.apiConfig.intervalsApiKey)
    }
    var syncServerUrlInput by remember(state.apiConfig.syncServerUrl) {
        mutableStateOf(state.apiConfig.syncServerUrl)
    }
    var syncServerTokenInput by remember(state.apiConfig.syncServerToken) {
        mutableStateOf(state.apiConfig.syncServerToken)
    }
    var showSyncToken by remember { mutableStateOf(false) }
    var modelDropdownExpanded by remember { mutableStateOf(false) }
    var showGeminiKey by remember { mutableStateOf(false) }
    var showGarminKey by remember { mutableStateOf(false) }
    var showIntervalsKey by remember { mutableStateOf(false) }

    val primaryButtonBg = GarminCyan
    val primaryButtonFg = if (GarminThemeState.isLightMode) Color.White else Color(0xFF001F29)
    val context = LocalContext.current

    val isTablet = isTabletWidth()
    if (isTablet) {
        AdaptiveTwoPane(
            isTwoPane = true,
            horizontalSpacing = 16.dp,
            verticalSpacing = 14.dp,
            leftWeight = 1f,
            rightWeight = 1f,
            left = {
        // 1. Erscheinungsbild (Auto / Hell / Dunkel)
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = SurfaceCard,
            modifier = Modifier
                .fillMaxWidth()
                .border(0.5.dp, SurfaceBorder, RoundedCornerShape(20.dp)),
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Erscheinungsbild",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        Triple(AppThemeMode.AUTO, Icons.Rounded.BrightnessAuto, "Auto"),
                        Triple(AppThemeMode.LIGHT, Icons.Rounded.LightMode, "Hell"),
                        Triple(AppThemeMode.DARK, Icons.Rounded.DarkMode, "Dunkel"),
                    ).forEach { (mode, icon, label) ->
                        val isSelected = state.themeMode == mode
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) GarminCyan.copy(alpha = 0.14f) else SurfaceCardElevated,
                            modifier = Modifier
                                .weight(1f)
                                .border(
                                    width = if (isSelected) 1.dp else 0.5.dp,
                                    color = if (isSelected) GarminCyan else SurfaceBorder,
                                    shape = RoundedCornerShape(12.dp),
                                )
                                .clickable { onSelectThemeMode(mode) },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                                modifier = Modifier.padding(vertical = 10.dp),
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (isSelected) GarminCyan else TextSecondary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (isSelected) GarminCyan else TextPrimary,
                                )
                            }
                        }
                    }
                }
                Text(
                    text = "Auto folgt automatisch dem Hell-/Dunkel-Design deines Smartphones.",
                    fontSize = 11.sp,
                    color = TextSecondary,
                )
            }
        }

        // 2. Google Gemini KI-Coach Card (Dropdown instead of chip wall)
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = SurfaceCard,
            modifier = Modifier
                .fillMaxWidth()
                .border(0.5.dp, SurfaceBorder, RoundedCornerShape(20.dp)),
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = GarminCyan,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Google Gemini KI-Coach",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                        )
                    }
                    Text(
                        text = if (state.apiConfig.geminiApiKey.isNotBlank()) "Aktiv" else "Kein Key",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (state.apiConfig.geminiApiKey.isNotBlank()) EpixEmerald else SolarAmber,
                    )
                }

                Text(
                    text = "Analysiert deine Garmin-Biomarker für Tagesbriefing & Trainingsplanung.",
                    fontSize = 12.sp,
                    color = TextSecondary,
                )

                val modelOptions = state.availableGeminiModels.ifEmpty {
                    listOf(
                        "gemini-3.5-flash-lite" to "3.5 Flash-Lite",
                        "gemini-3.8-flash" to "3.8 Flash",
                        "gemini-4-neon" to "4 Neon",
                    )
                }
                val selectedModelLabel = modelOptions
                    .firstOrNull { it.first == selectedGeminiModel }
                    ?.second
                    ?: selectedGeminiModel

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SurfaceCardElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(0.5.dp, SurfaceBorder, RoundedCornerShape(12.dp))
                                .clickable { modelDropdownExpanded = true },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (state.availableGeminiModels.isNotEmpty()) {
                                            "Modell (${state.availableGeminiModels.size} verfügbar)"
                                        } else {
                                            "Modell"
                                        },
                                        fontSize = 10.sp,
                                        color = TextSecondary,
                                    )
                                    Text(
                                        text = selectedModelLabel,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Icon(
                                    imageVector = if (modelDropdownExpanded) {
                                        Icons.Rounded.KeyboardArrowUp
                                    } else {
                                        Icons.Rounded.KeyboardArrowDown
                                    },
                                    contentDescription = "Modell auswählen",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = modelDropdownExpanded,
                            onDismissRequest = { modelDropdownExpanded = false },
                            modifier = Modifier
                                .widthIn(min = 240.dp)
                                .heightIn(max = 320.dp)
                                .background(SurfaceCard),
                        ) {
                            modelOptions.forEach { (modelId, label) ->
                                val isSelected = selectedGeminiModel == modelId
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = label,
                                            fontSize = 13.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) GarminCyan else TextPrimary,
                                        )
                                    },
                                    trailingIcon = if (isSelected) {
                                        {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = GarminCyan,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    } else null,
                                    onClick = {
                                        selectedGeminiModel = modelId
                                        modelDropdownExpanded = false
                                    },
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceCardElevated,
                        modifier = Modifier
                            .size(50.dp)
                            .border(0.5.dp, SurfaceBorder, RoundedCornerShape(12.dp))
                            .clickable(enabled = !state.isLoadingGeminiModels && geminiKeyInput.isNotBlank()) {
                                onFetchGeminiModels(geminiKeyInput.trim())
                            },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (state.isLoadingGeminiModels) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = GarminCyan,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Modelle laden",
                                    tint = if (geminiKeyInput.isBlank()) TextMuted else GarminCyan,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = geminiKeyInput,
                    onValueChange = { geminiKeyInput = it },
                    label = { Text("Google AI Studio API Key") },
                    placeholder = { Text("API-Key einfügen") },
                    singleLine = true,
                    visualTransformation = if (showGeminiKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showGeminiKey = !showGeminiKey }) {
                            Icon(
                                imageVector = if (showGeminiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (showGeminiKey) "Key verbergen" else "Key anzeigen",
                                tint = TextSecondary,
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Button(
                    onClick = { onSaveGeminiConfig(geminiKeyInput.trim(), selectedGeminiModel) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primaryButtonBg,
                        contentColor = primaryButtonFg,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Gemini-Einstellungen speichern",
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        // 5. Local SQLite Database Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = SurfaceCard,
            modifier = Modifier
                .fillMaxWidth()
                .border(0.5.dp, SurfaceBorder, RoundedCornerShape(20.dp)),
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Lokale Datenbank",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceCardElevated,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                    ) {
                        DbStatBox("${state.dbStats.first}", "Tage Historie")
                        DbStatBox("${state.dbStats.second}", "Aktivitäten")
                        DbStatBox("${state.dbStats.third}", "AI Trainings")
                    }
                }
            }
        }            },
            right = {
        // 3. Garmin Connect Personal API Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = SurfaceCard,
            modifier = Modifier
                .fillMaxWidth()
                .border(0.5.dp, SurfaceBorder, RoundedCornerShape(20.dp)),
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Garmin Connect Personal API",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                )
                Text(
                    text = "Synchronisiert deine Daten über personal.connectapi.garmin.com lokal in SQLite.",
                    fontSize = 12.sp,
                    color = TextSecondary,
                )

                OutlinedTextField(
                    value = apiKeyInput,
                    onValueChange = { apiKeyInput = it },
                    label = { Text("Garmin Personal API Key") },
                    placeholder = { Text("API-Key einfügen") },
                    singleLine = true,
                    visualTransformation = if (showGarminKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showGarminKey = !showGarminKey }) {
                            Icon(
                                imageVector = if (showGarminKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (showGarminKey) "Key verbergen" else "Key anzeigen",
                                tint = TextSecondary,
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Button(
                    onClick = { onSyncPersonalApi(apiKeyInput) },
                    enabled = !state.isSyncing,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primaryButtonBg,
                        contentColor = primaryButtonFg,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = if (state.isSyncing) {
                            "Synchronisiere..."
                        } else {
                            "Token abrufen & synchronisieren"
                        },
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                // Compact Status Strip (no nested border)
                val hasToken = state.apiConfig.bearerToken.isNotBlank()
                val lastSyncTime = state.todayHealth?.formatGarminSyncTime().orEmpty()
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceCardElevated,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (hasToken) "Bearer-Token aktiv" else "Kein Live-Token",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (hasToken) EpixEmerald else SolarAmber,
                        )
                        if (lastSyncTime.isNotBlank()) {
                            Text(
                                text = "Stand $lastSyncTime",
                                fontSize = 11.sp,
                                color = TextSecondary,
                            )
                        }
                    }
                }

                // Borderless tonal button to open Garmin Connect
                Button(
                    onClick = {
                        val launchIntent = context.packageManager.getLaunchIntentForPackage("com.garmin.android.apps.connectmobile")
                        if (launchIntent != null) {
                            context.startActivity(launchIntent)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SurfaceCardElevated,
                        contentColor = GarminCyan,
                    ),
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = 0.dp,
                        pressedElevation = 0.dp,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Watch,
                            contentDescription = null,
                            tint = GarminCyan,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Garmin Connect öffnen & Uhr syncen",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                        )
                    }
                }
            }
        }

        // 4. Intervals.icu Cloud-to-Cloud Garmin Sync Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = SurfaceCard,
            modifier = Modifier
                .fillMaxWidth()
                .border(0.5.dp, SurfaceBorder, RoundedCornerShape(20.dp)),
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = null,
                            tint = GarminCyan,
                            modifier = Modifier.size(18.dp).scale(scaleX = -1f, scaleY = 1f),
                        )
                        Text(
                            text = "Intervals.icu Garmin-Sync",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                        )
                    }
                    val isConnected = state.apiConfig.intervalsApiKey.isNotBlank() && state.apiConfig.intervalsAthleteId.isNotBlank()
                    Text(
                        text = if (isConnected) "Verbunden" else "Nicht aktiv",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isConnected) EpixEmerald else SolarAmber,
                    )
                }

                Text(
                    text = "Überträgt geplante Workouts automatisch in deinen Garmin-Kalender & auf deine Uhr.",
                    fontSize = 12.sp,
                    color = TextSecondary,
                )

                OutlinedTextField(
                    value = intervalsAthleteIdInput,
                    onValueChange = { intervalsAthleteIdInput = it },
                    label = { Text("Intervals.icu Athleten-ID") },
                    placeholder = { Text("z.B. i123456") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = intervalsApiKeyInput,
                    onValueChange = { intervalsApiKeyInput = it },
                    label = { Text("Intervals.icu API Key") },
                    placeholder = { Text("API-Key einfügen") },
                    singleLine = true,
                    visualTransformation = if (showIntervalsKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showIntervalsKey = !showIntervalsKey }) {
                            Icon(
                                imageVector = if (showIntervalsKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (showIntervalsKey) "Key verbergen" else "Key anzeigen",
                                tint = TextSecondary,
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Button(
                    onClick = { onSaveIntervalsConfig(intervalsAthleteIdInput.trim(), intervalsApiKeyInput.trim()) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primaryButtonBg,
                        contentColor = primaryButtonFg,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Intervals.icu speichern",
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        PiSyncSettingsCard(
            urlInput = syncServerUrlInput,
            tokenInput = syncServerTokenInput,
            showToken = showSyncToken,
            isConnected = state.apiConfig.syncServerUrl.isNotBlank(),
            isSyncing = state.isSyncing,
            primaryButtonBg = primaryButtonBg,
            primaryButtonFg = primaryButtonFg,
            onUrlChange = { syncServerUrlInput = it },
            onTokenChange = { syncServerTokenInput = it },
            onToggleShowToken = { showSyncToken = !showSyncToken },
            onSaveAndSync = { onSaveSyncServerConfig(syncServerUrlInput, syncServerTokenInput, false) },
            onForcePush = { onSaveSyncServerConfig(syncServerUrlInput, syncServerTokenInput, true) },
        )

            },
        )
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. Erscheinungsbild (Auto / Hell / Dunkel)
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = SurfaceCard,
            modifier = Modifier
                .fillMaxWidth()
                .border(0.5.dp, SurfaceBorder, RoundedCornerShape(20.dp)),
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Erscheinungsbild",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        Triple(AppThemeMode.AUTO, Icons.Rounded.BrightnessAuto, "Auto"),
                        Triple(AppThemeMode.LIGHT, Icons.Rounded.LightMode, "Hell"),
                        Triple(AppThemeMode.DARK, Icons.Rounded.DarkMode, "Dunkel"),
                    ).forEach { (mode, icon, label) ->
                        val isSelected = state.themeMode == mode
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) GarminCyan.copy(alpha = 0.14f) else SurfaceCardElevated,
                            modifier = Modifier
                                .weight(1f)
                                .border(
                                    width = if (isSelected) 1.dp else 0.5.dp,
                                    color = if (isSelected) GarminCyan else SurfaceBorder,
                                    shape = RoundedCornerShape(12.dp),
                                )
                                .clickable { onSelectThemeMode(mode) },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                                modifier = Modifier.padding(vertical = 10.dp),
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (isSelected) GarminCyan else TextSecondary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (isSelected) GarminCyan else TextPrimary,
                                )
                            }
                        }
                    }
                }
                Text(
                    text = "Auto folgt automatisch dem Hell-/Dunkel-Design deines Smartphones.",
                    fontSize = 11.sp,
                    color = TextSecondary,
                )
            }
        }

        // 2. Google Gemini KI-Coach Card (Dropdown instead of chip wall)
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = SurfaceCard,
            modifier = Modifier
                .fillMaxWidth()
                .border(0.5.dp, SurfaceBorder, RoundedCornerShape(20.dp)),
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = GarminCyan,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Google Gemini KI-Coach",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                        )
                    }
                    Text(
                        text = if (state.apiConfig.geminiApiKey.isNotBlank()) "Aktiv" else "Kein Key",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (state.apiConfig.geminiApiKey.isNotBlank()) EpixEmerald else SolarAmber,
                    )
                }

                Text(
                    text = "Analysiert deine Garmin-Biomarker für Tagesbriefing & Trainingsplanung.",
                    fontSize = 12.sp,
                    color = TextSecondary,
                )

                val modelOptions = state.availableGeminiModels.ifEmpty {
                    listOf(
                        "gemini-3.5-flash-lite" to "3.5 Flash-Lite",
                        "gemini-3.8-flash" to "3.8 Flash",
                        "gemini-4-neon" to "4 Neon",
                    )
                }
                val selectedModelLabel = modelOptions
                    .firstOrNull { it.first == selectedGeminiModel }
                    ?.second
                    ?: selectedGeminiModel

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SurfaceCardElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(0.5.dp, SurfaceBorder, RoundedCornerShape(12.dp))
                                .clickable { modelDropdownExpanded = true },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (state.availableGeminiModels.isNotEmpty()) {
                                            "Modell (${state.availableGeminiModels.size} verfügbar)"
                                        } else {
                                            "Modell"
                                        },
                                        fontSize = 10.sp,
                                        color = TextSecondary,
                                    )
                                    Text(
                                        text = selectedModelLabel,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Icon(
                                    imageVector = if (modelDropdownExpanded) {
                                        Icons.Rounded.KeyboardArrowUp
                                    } else {
                                        Icons.Rounded.KeyboardArrowDown
                                    },
                                    contentDescription = "Modell auswählen",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = modelDropdownExpanded,
                            onDismissRequest = { modelDropdownExpanded = false },
                            modifier = Modifier
                                .widthIn(min = 240.dp)
                                .heightIn(max = 320.dp)
                                .background(SurfaceCard),
                        ) {
                            modelOptions.forEach { (modelId, label) ->
                                val isSelected = selectedGeminiModel == modelId
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = label,
                                            fontSize = 13.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) GarminCyan else TextPrimary,
                                        )
                                    },
                                    trailingIcon = if (isSelected) {
                                        {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = GarminCyan,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    } else null,
                                    onClick = {
                                        selectedGeminiModel = modelId
                                        modelDropdownExpanded = false
                                    },
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceCardElevated,
                        modifier = Modifier
                            .size(50.dp)
                            .border(0.5.dp, SurfaceBorder, RoundedCornerShape(12.dp))
                            .clickable(enabled = !state.isLoadingGeminiModels && geminiKeyInput.isNotBlank()) {
                                onFetchGeminiModels(geminiKeyInput.trim())
                            },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (state.isLoadingGeminiModels) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = GarminCyan,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Modelle laden",
                                    tint = if (geminiKeyInput.isBlank()) TextMuted else GarminCyan,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = geminiKeyInput,
                    onValueChange = { geminiKeyInput = it },
                    label = { Text("Google AI Studio API Key") },
                    placeholder = { Text("API-Key einfügen") },
                    singleLine = true,
                    visualTransformation = if (showGeminiKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showGeminiKey = !showGeminiKey }) {
                            Icon(
                                imageVector = if (showGeminiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (showGeminiKey) "Key verbergen" else "Key anzeigen",
                                tint = TextSecondary,
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Button(
                    onClick = { onSaveGeminiConfig(geminiKeyInput.trim(), selectedGeminiModel) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primaryButtonBg,
                        contentColor = primaryButtonFg,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Gemini-Einstellungen speichern",
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        // 3. Garmin Connect Personal API Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = SurfaceCard,
            modifier = Modifier
                .fillMaxWidth()
                .border(0.5.dp, SurfaceBorder, RoundedCornerShape(20.dp)),
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Garmin Connect Personal API",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                )
                Text(
                    text = "Synchronisiert deine Daten über personal.connectapi.garmin.com lokal in SQLite.",
                    fontSize = 12.sp,
                    color = TextSecondary,
                )

                OutlinedTextField(
                    value = apiKeyInput,
                    onValueChange = { apiKeyInput = it },
                    label = { Text("Garmin Personal API Key") },
                    placeholder = { Text("API-Key einfügen") },
                    singleLine = true,
                    visualTransformation = if (showGarminKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showGarminKey = !showGarminKey }) {
                            Icon(
                                imageVector = if (showGarminKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (showGarminKey) "Key verbergen" else "Key anzeigen",
                                tint = TextSecondary,
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Button(
                    onClick = { onSyncPersonalApi(apiKeyInput) },
                    enabled = !state.isSyncing,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primaryButtonBg,
                        contentColor = primaryButtonFg,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = if (state.isSyncing) {
                            "Synchronisiere..."
                        } else {
                            "Token abrufen & synchronisieren"
                        },
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                // Compact Status Strip (no nested border)
                val hasToken = state.apiConfig.bearerToken.isNotBlank()
                val lastSyncTime = state.todayHealth?.formatGarminSyncTime().orEmpty()
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceCardElevated,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (hasToken) "Bearer-Token aktiv" else "Kein Live-Token",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (hasToken) EpixEmerald else SolarAmber,
                        )
                        if (lastSyncTime.isNotBlank()) {
                            Text(
                                text = "Stand $lastSyncTime",
                                fontSize = 11.sp,
                                color = TextSecondary,
                            )
                        }
                    }
                }

                // Borderless tonal button to open Garmin Connect
                Button(
                    onClick = {
                        val launchIntent = context.packageManager.getLaunchIntentForPackage("com.garmin.android.apps.connectmobile")
                        if (launchIntent != null) {
                            context.startActivity(launchIntent)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SurfaceCardElevated,
                        contentColor = GarminCyan,
                    ),
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = 0.dp,
                        pressedElevation = 0.dp,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Watch,
                            contentDescription = null,
                            tint = GarminCyan,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Garmin Connect öffnen & Uhr syncen",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                        )
                    }
                }
            }
        }

        // 4. Intervals.icu Cloud-to-Cloud Garmin Sync Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = SurfaceCard,
            modifier = Modifier
                .fillMaxWidth()
                .border(0.5.dp, SurfaceBorder, RoundedCornerShape(20.dp)),
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = null,
                            tint = GarminCyan,
                            modifier = Modifier.size(18.dp).scale(scaleX = -1f, scaleY = 1f),
                        )
                        Text(
                            text = "Intervals.icu Garmin-Sync",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                        )
                    }
                    val isConnected = state.apiConfig.intervalsApiKey.isNotBlank() && state.apiConfig.intervalsAthleteId.isNotBlank()
                    Text(
                        text = if (isConnected) "Verbunden" else "Nicht aktiv",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isConnected) EpixEmerald else SolarAmber,
                    )
                }

                Text(
                    text = "Überträgt geplante Workouts automatisch in deinen Garmin-Kalender & auf deine Uhr.",
                    fontSize = 12.sp,
                    color = TextSecondary,
                )

                OutlinedTextField(
                    value = intervalsAthleteIdInput,
                    onValueChange = { intervalsAthleteIdInput = it },
                    label = { Text("Intervals.icu Athleten-ID") },
                    placeholder = { Text("z.B. i123456") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = intervalsApiKeyInput,
                    onValueChange = { intervalsApiKeyInput = it },
                    label = { Text("Intervals.icu API Key") },
                    placeholder = { Text("API-Key einfügen") },
                    singleLine = true,
                    visualTransformation = if (showIntervalsKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showIntervalsKey = !showIntervalsKey }) {
                            Icon(
                                imageVector = if (showIntervalsKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (showIntervalsKey) "Key verbergen" else "Key anzeigen",
                                tint = TextSecondary,
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Button(
                    onClick = { onSaveIntervalsConfig(intervalsAthleteIdInput.trim(), intervalsApiKeyInput.trim()) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primaryButtonBg,
                        contentColor = primaryButtonFg,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Intervals.icu speichern",
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        PiSyncSettingsCard(
            urlInput = syncServerUrlInput,
            tokenInput = syncServerTokenInput,
            showToken = showSyncToken,
            isConnected = state.apiConfig.syncServerUrl.isNotBlank(),
            isSyncing = state.isSyncing,
            primaryButtonBg = primaryButtonBg,
            primaryButtonFg = primaryButtonFg,
            onUrlChange = { syncServerUrlInput = it },
            onTokenChange = { syncServerTokenInput = it },
            onToggleShowToken = { showSyncToken = !showSyncToken },
            onSaveAndSync = { onSaveSyncServerConfig(syncServerUrlInput, syncServerTokenInput, false) },
            onForcePush = { onSaveSyncServerConfig(syncServerUrlInput, syncServerTokenInput, true) },
        )

        // 5. Local SQLite Database Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = SurfaceCard,
            modifier = Modifier
                .fillMaxWidth()
                .border(0.5.dp, SurfaceBorder, RoundedCornerShape(20.dp)),
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Lokale Datenbank",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceCardElevated,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                    ) {
                        DbStatBox("${state.dbStats.first}", "Tage Historie")
                        DbStatBox("${state.dbStats.second}", "Aktivitäten")
                        DbStatBox("${state.dbStats.third}", "AI Trainings")
                    }
                }
            }
        }        }
    }
}

@Composable
private fun PiSyncSettingsCard(
    urlInput: String,
    tokenInput: String,
    showToken: Boolean,
    isConnected: Boolean,
    isSyncing: Boolean,
    primaryButtonBg: Color,
    primaryButtonFg: Color,
    onUrlChange: (String) -> Unit,
    onTokenChange: (String) -> Unit,
    onToggleShowToken: () -> Unit,
    onSaveAndSync: () -> Unit,
    onForcePush: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SurfaceCard,
        modifier = Modifier
            .fillMaxWidth()
            .border(0.5.dp, SurfaceBorder, RoundedCornerShape(20.dp)),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Webserver & Tablet-Sync",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                )
                Text(
                    text = if (isConnected) "Aktiv" else "Optional",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isConnected) EpixEmerald else TextMuted,
                )
            }
            Text(
                text = "Gleicht Trainingsplan, geplante Workouts und erledigte Krafttrainings zwischen Pixel, Tablet und Web-App über deinen Raspberry Pi ab.",
                fontSize = 12.sp,
                color = TextSecondary,
                lineHeight = 17.sp,
            )
            OutlinedTextField(
                value = urlInput,
                onValueChange = onUrlChange,
                label = { Text("Server-URL") },
                placeholder = { Text("https://fitness.deinedomain.tld") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = tokenInput,
                onValueChange = onTokenChange,
                label = { Text("Sync-Token") },
                placeholder = { Text("SYNC_TOKEN aus .env") },
                singleLine = true,
                visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = onToggleShowToken) {
                        Icon(
                            imageVector = if (showToken) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (showToken) "Token verbergen" else "Token anzeigen",
                            tint = TextSecondary,
                        )
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = onSaveAndSync,
                enabled = !isSyncing,
                colors = ButtonDefaults.buttonColors(
                    containerColor = primaryButtonBg,
                    contentColor = primaryButtonFg,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Speichern & Syncen", fontWeight = FontWeight.SemiBold)
            }
            if (urlInput.isNotBlank()) {
                TextButton(
                    onClick = onForcePush,
                    enabled = !isSyncing,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    Text(
                        text = "Lokal → Server erzwingen",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = GarminCyan,
                    )
                }
            }
        }
    }
}

@Composable
private fun DbStatBox(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            style = TextStyle(fontFeatureSettings = "tnum"),
        )
        Text(text = label, fontSize = 11.sp, color = TextSecondary)
    }
}


@Composable
private fun AddManualWorkoutDialog(
    dateStr: String,
    todayHealth: DailyHealthSummary,
    recentActivities: List<GarminActivity>,
    onDismiss: () -> Unit,
    onConfirm: (ManualWorkoutRequest) -> Unit,
) {
    val defaults = remember(dateStr, todayHealth.date, recentActivities.size) {
        AiCoachEngine.recommendManualWorkoutDefaults(dateStr, todayHealth, recentActivities)
    }
    var selectedSport by remember { mutableStateOf(defaults.initialTemplate.sportGroup) }
    var selectedTemplate by remember { mutableStateOf(defaults.initialTemplate) }
    var durationMinutes by remember {
        mutableIntStateOf(defaults.durationByTemplate[defaults.initialTemplate] ?: defaults.initialTemplate.defaultMinutes)
    }
    var hillReps by remember { mutableIntStateOf(defaults.hillRepsByTemplate[ManualWorkoutTemplate.HILL_INTERVALS] ?: 6) }
    var hillSprintSeconds by remember { mutableIntStateOf(defaults.hillSprintSecByTemplate[ManualWorkoutTemplate.HILL_INTERVALS] ?: 60) }
    var hillWaitForLapPress by remember { mutableStateOf(true) }
    var customTitle by remember { mutableStateOf("") }
    var customNotes by remember { mutableStateOf("") }

    val isHills = selectedSport == "HILLS"
    val paceZones = remember(todayHealth.date, recentActivities.size) {
        calculateDynamicPaceZones(todayHealth, recentActivities)
    }
    val templatesForSport = remember(selectedSport) {
        ManualWorkoutTemplate.entries.filter { it.sportGroup == selectedSport }
    }
    val quickDurations = remember(selectedSport) {
        when (selectedSport) {
            "CYCLING" -> listOf(45, 60, 75, 90, 120)
            "STRENGTH_TRAINING" -> listOf(20, 30, 45)
            else -> listOf(30, 45, 60, 75)
        }
    }
    val sportColor = when (selectedSport) {
        "HILLS" -> StressOrange
        "CYCLING" -> ReadinessGreen
        "STRENGTH_TRAINING" -> HrvViolet
        else -> GarminCyan
    }
    val estHillTotalMin = remember(hillReps, hillSprintSeconds) {
        val recSec = when {
            hillSprintSeconds <= 30 -> 50
            hillSprintSeconds <= 90 -> (hillSprintSeconds * 1.5f).toInt().coerceIn(60, 120)
            else -> 150
        }
        ((10 * 60 + 8 * 60 + hillReps * hillSprintSeconds + (hillReps - 1) * recSec) / 60).coerceAtLeast(18)
    }
    val primaryButtonFg = if (GarminThemeState.isLightMode) Color.White else Color(0xFF001F29)
    val (baseHrMin, baseHrMax) = getGarminHrZoneRange(
        selectedTemplate.primaryZone,
        todayHealth.hrZoneFloors,
        todayHealth.maxHrConfigured,
    )
    val zonePreviewText = when (selectedSport) {
        "HILLS" -> {
            val durLbl = if (hillSprintSeconds >= 60 && hillSprintSeconds % 60 == 0) "${hillSprintSeconds / 60}m" else "${hillSprintSeconds}s"
            val lapLbl = if (hillWaitForLapPress) " · Back/Lap aktiv" else ""
            "${hillReps}×$durLbl (~$estHillTotalMin Min) · Z4 $baseHrMin–$baseHrMax bpm$lapLbl"
        }
        "CYCLING" -> {
            val estKm = ((durationMinutes / 60f) * estimateTypicalCyclingSpeedKmh(recentActivities)).toInt()
            "~$estKm km · Ziel Z${selectedTemplate.primaryZone}: ${(baseHrMin - 5).coerceAtLeast(85)}–${(baseHrMax - 5).coerceAtLeast(95)} bpm (Rad-HF −5 bpm)"
        }
        "STRENGTH_TRAINING" -> "Fokus: ${selectedTemplate.focusCategory} · ${if (durationMinutes <= 22) 2 else 3} Runden · Technik & Stabilität"
        else -> {
            val mul = when (selectedTemplate.primaryZone.coerceIn(1, 5)) {
                1 -> 1.27f
                2 -> 1.17f
                3 -> 1.075f
                4 -> 1.00f
                else -> 0.92f
            }
            val zonePaceSec = (paceZones.thresholdPaceSecKm * mul).coerceIn(180f, 900f)
            val estKm = (durationMinutes * 60f) / zonePaceSec
            String.format(Locale.GERMANY, "~%.1f km · ", estKm) +
                "Ziel Z${selectedTemplate.primaryZone}: $baseHrMin–$baseHrMax bpm · ${paceZones.rangeForZone(selectedTemplate.primaryZone)}"
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Training für ${formatShortDateWithDay(dateStr)}",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Dynamischer Fitness- / Erholungs-Hinweis
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (defaults.isCautionDay) {
                        SolarAmber.copy(alpha = if (GarminThemeState.isLightMode) 0.14f else 0.20f)
                    } else {
                        SurfaceCardElevated
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = defaults.recommendationHint,
                        fontSize = 10.sp,
                        fontWeight = if (defaults.isCautionDay) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (defaults.isCautionDay) SolarAmber else TextSecondary,
                        lineHeight = 14.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    )
                }

                // 4-Wege Sportart-Umschalter (inkl. separatem Berg-Reiter)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceCardElevated,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        listOf(
                            Triple("RUNNING", "Laufen", Icons.AutoMirrored.Rounded.DirectionsRun),
                            Triple("HILLS", "Berg", Icons.Rounded.Terrain),
                            Triple("CYCLING", "Rennrad", Icons.AutoMirrored.Rounded.DirectionsBike),
                            Triple("STRENGTH_TRAINING", "Kraft", Icons.Rounded.FitnessCenter),
                        ).forEach { (sportKey, lbl, icon) ->
                            val isSel = selectedSport == sportKey
                            val tint = when (sportKey) {
                                "HILLS" -> StressOrange
                                "CYCLING" -> ReadinessGreen
                                "STRENGTH_TRAINING" -> HrvViolet
                                else -> GarminCyan
                            }
                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                color = if (isSel) SurfaceCard else Color.Transparent,
                                shadowElevation = if (isSel) 1.dp else 0.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        if (selectedSport != sportKey) {
                                            selectedSport = sportKey
                                            val firstTpl = ManualWorkoutTemplate.entries.first { it.sportGroup == sportKey }
                                            if (customTitle == selectedTemplate.label) customTitle = ""
                                            selectedTemplate = firstTpl
                                            durationMinutes = defaults.durationByTemplate[firstTpl] ?: firstTpl.defaultMinutes
                                            if (firstTpl.sportGroup == "HILLS") {
                                                hillReps = defaults.hillRepsByTemplate[firstTpl] ?: 6
                                                hillSprintSeconds = defaults.hillSprintSecByTemplate[firstTpl] ?: 60
                                            }
                                        }
                                    },
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 7.dp, horizontal = 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (isSel) tint else TextSecondary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = lbl,
                                        fontSize = 10.sp,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSel) TextPrimary else TextSecondary,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }
                }

                // Vorlagen-Auswahl
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Trainingstyp", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        templatesForSport.forEach { tpl ->
                            val isSel = selectedTemplate == tpl
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSel) sportColor.copy(alpha = 0.16f) else SurfaceCardElevated,
                                modifier = Modifier
                                    .border(
                                        width = if (isSel) 1.dp else 0.5.dp,
                                        color = if (isSel) sportColor else SurfaceBorder,
                                        shape = RoundedCornerShape(10.dp),
                                    )
                                    .clickable {
                                        if (customTitle == selectedTemplate.label) customTitle = ""
                                        selectedTemplate = tpl
                                        durationMinutes = defaults.durationByTemplate[tpl] ?: tpl.defaultMinutes
                                        if (tpl.sportGroup == "HILLS") {
                                            hillReps = defaults.hillRepsByTemplate[tpl] ?: 6
                                            hillSprintSeconds = defaults.hillSprintSecByTemplate[tpl] ?: 60
                                        }
                                    },
                            ) {
                                Text(
                                    text = tpl.label,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSel) sportColor else TextPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                )
                            }
                        }
                    }
                }

                if (isHills) {
                    // Bergintervall-Konfiguration: Wiederholungen, Sprint-Dauer & Back/Lap
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceCardElevated,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            Text("Wiederholungen", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = SurfaceCard,
                                    modifier = Modifier
                                        .border(0.5.dp, SurfaceBorder, RoundedCornerShape(8.dp))
                                        .clickable { hillReps = (hillReps - 1).coerceAtLeast(2) },
                                ) {
                                    Icon(Icons.Rounded.Remove, "Weniger", tint = TextPrimary, modifier = Modifier.padding(7.dp).size(18.dp))
                                }
                                Text(
                                    text = "${hillReps}×",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = SurfaceCard,
                                    modifier = Modifier
                                        .border(0.5.dp, SurfaceBorder, RoundedCornerShape(8.dp))
                                        .clickable { hillReps = (hillReps + 1).coerceAtMost(14) },
                                ) {
                                    Icon(Icons.Rounded.Add, "Mehr", tint = TextPrimary, modifier = Modifier.padding(7.dp).size(18.dp))
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                listOf(4, 6, 8, 10).forEach { r ->
                                    val isSel = hillReps == r
                                    Surface(
                                        shape = RoundedCornerShape(7.dp),
                                        color = if (isSel) sportColor.copy(alpha = 0.16f) else SurfaceCard,
                                        modifier = Modifier
                                            .weight(1f)
                                            .border(0.5.dp, if (isSel) sportColor else SurfaceBorder, RoundedCornerShape(7.dp))
                                            .clickable { hillReps = r },
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 5.dp)) {
                                            Text("${r}×", fontSize = 10.sp, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium, color = if (isSel) sportColor else TextPrimary)
                                        }
                                    }
                                }
                            }

                            Text("Bergaufsprint-Dauer", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                listOf(20 to "20s", 30 to "30s", 45 to "45s", 60 to "60s", 90 to "90s", 180 to "3m").forEach { (sec, lbl) ->
                                    val isSel = hillSprintSeconds == sec
                                    Surface(
                                        shape = RoundedCornerShape(7.dp),
                                        color = if (isSel) sportColor.copy(alpha = 0.16f) else SurfaceCard,
                                        modifier = Modifier
                                            .border(0.5.dp, if (isSel) sportColor else SurfaceBorder, RoundedCornerShape(7.dp))
                                            .clickable { hillSprintSeconds = sec },
                                    ) {
                                        Text(
                                            text = lbl,
                                            fontSize = 10.sp,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSel) sportColor else TextPrimary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text("Back/Lap-Taste vor jedem Sprint", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                                    Text("Uhr wartet unten am Hügel auf Back/Lap", fontSize = 10.sp, color = TextMuted)
                                }
                                Switch(checked = hillWaitForLapPress, onCheckedChange = { hillWaitForLapPress = it })
                            }
                        }
                    }
                } else {
                    // Dauer-Stepper + Schnellwahl
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceCardElevated,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Dauer", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = SurfaceCard,
                                    modifier = Modifier
                                        .border(0.5.dp, SurfaceBorder, RoundedCornerShape(8.dp))
                                        .clickable { durationMinutes = (durationMinutes - 5).coerceAtLeast(15) },
                                ) {
                                    Icon(Icons.Rounded.Remove, "Kürzer", tint = TextPrimary, modifier = Modifier.padding(7.dp).size(18.dp))
                                }
                                Text(
                                    text = formatHoursMinutes(durationMinutes),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = SurfaceCard,
                                    modifier = Modifier
                                        .border(0.5.dp, SurfaceBorder, RoundedCornerShape(8.dp))
                                        .clickable { durationMinutes = (durationMinutes + 5).coerceAtMost(240) },
                                ) {
                                    Icon(Icons.Rounded.Add, "Länger", tint = TextPrimary, modifier = Modifier.padding(7.dp).size(18.dp))
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                quickDurations.forEach { min ->
                                    val isSel = durationMinutes == min
                                    Surface(
                                        shape = RoundedCornerShape(7.dp),
                                        color = if (isSel) sportColor.copy(alpha = 0.16f) else SurfaceCard,
                                        modifier = Modifier
                                            .weight(1f)
                                            .border(0.5.dp, if (isSel) sportColor else SurfaceBorder, RoundedCornerShape(7.dp))
                                            .clickable { durationMinutes = min },
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 5.dp)) {
                                            Text(
                                                text = if (min >= 60 && min % 60 == 0) "${min / 60}h" else "${min}m",
                                                fontSize = 10.sp,
                                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSel) sportColor else TextPrimary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Live Zonen-Vorschau
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = sportColor.copy(alpha = if (GarminThemeState.isLightMode) 0.10f else 0.16f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = zonePreviewText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    )
                }

                // Optionale Felder
                OutlinedTextField(
                    value = customTitle,
                    onValueChange = { customTitle = it },
                    label = { Text("Titel (optional)", fontSize = 11.sp) },
                    placeholder = { Text(selectedTemplate.label, fontSize = 11.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = customNotes,
                    onValueChange = { customNotes = it },
                    label = { Text("Notiz (optional)", fontSize = 11.sp) },
                    placeholder = { Text("z. B. mit Freund, wellige Strecke…", fontSize = 11.sp) },
                    minLines = 1,
                    maxLines = 2,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        ManualWorkoutRequest(
                            dateStr = dateStr,
                            template = selectedTemplate,
                            durationMinutes = if (isHills) estHillTotalMin else durationMinutes,
                            customTitle = customTitle,
                            customNotes = customNotes,
                            hillReps = hillReps,
                            hillSprintSeconds = hillSprintSeconds,
                            hillWaitForLapPress = hillWaitForLapPress,
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = sportColor, contentColor = primaryButtonFg),
                shape = RoundedCornerShape(10.dp),
            ) {
                Text("Eintragen", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Abbrechen", fontSize = 12.sp, color = TextSecondary)
            }
        },
        containerColor = SurfaceCard,
        shape = RoundedCornerShape(20.dp),
    )
}

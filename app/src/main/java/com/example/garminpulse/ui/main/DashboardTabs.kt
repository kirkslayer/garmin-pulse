package com.example.garminpulse.ui.main

import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.text.TextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.garminpulse.data.AiDailyBriefing
import com.example.garminpulse.data.DailyHealthSummary
import com.example.garminpulse.data.DetailMetricType
import com.example.garminpulse.data.GarminActivity
import com.example.garminpulse.data.HeroMetricType
import com.example.garminpulse.data.HeroSectionConfig
import com.example.garminpulse.data.PlannedWorkout
import com.example.garminpulse.data.formatExpectedDistance
import com.example.garminpulse.data.formatOpenMeteoWeatherSummary
import com.example.garminpulse.data.getIntradayBodyBattery
import com.example.garminpulse.data.getIntradayHeartRate
import com.example.garminpulse.data.getIntradayStress
import com.example.garminpulse.data.matchesPlannedSport
import com.example.garminpulse.theme.CoachGold
import com.example.garminpulse.theme.EpixEmerald
import com.example.garminpulse.theme.GarminCyan
import com.example.garminpulse.theme.HeartCrimson
import com.example.garminpulse.theme.HrvViolet
import com.example.garminpulse.theme.SleepIndigo
import com.example.garminpulse.theme.SolarAmber
import com.example.garminpulse.theme.StressOrange
import com.example.garminpulse.theme.SurfaceBorder
import com.example.garminpulse.theme.SurfaceCard
import com.example.garminpulse.theme.SurfaceCardElevated
import com.example.garminpulse.theme.TextMuted
import com.example.garminpulse.theme.TextPrimary
import com.example.garminpulse.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun TodayDashboardTab(
    state: GarminDashboardState,
    isPerformanceTab: Boolean = false,
    onSwitchSubTab: (DashboardTab) -> Unit = {},
    onSelectDayIndex: (Int) -> Unit,
    onOpenMetricDetail: (DetailMetricType) -> Unit,
    onOpenAiCoach: () -> Unit,
    onOpenActivity: (GarminActivity) -> Unit,
    onOpenPlannedWorkout: (String) -> Unit = {},
    onOpenHeroConfig: () -> Unit = {},
    onCloseHeroConfig: () -> Unit = {},
    onSaveHeroConfig: (HeroSectionConfig) -> Unit = {},
    onTriggerSync: () -> Unit = {},
    onRefreshBriefing: () -> Unit = {},
) {
    val today = state.activeDayHealth
    val workout = state.activeWorkout
    val latestAct = state.activities.firstOrNull()
    val isHistoryDay = state.selectedDayIndex > 0
    val bbDisplayVal = if (isHistoryDay && today.bodyBatteryAtWake > 0) today.bodyBatteryAtWake else today.bodyBatteryCurrent

    val last7Days = state.healthHistory.take(7).reversed()
    val weekdayLetters7 = last7Days.map { day ->
        runCatching {
            when (java.time.LocalDate.parse(day.date).dayOfWeek) {
                java.time.DayOfWeek.MONDAY -> "M"
                java.time.DayOfWeek.TUESDAY -> "D"
                java.time.DayOfWeek.WEDNESDAY -> "M"
                java.time.DayOfWeek.THURSDAY -> "D"
                java.time.DayOfWeek.FRIDAY -> "F"
                java.time.DayOfWeek.SATURDAY -> "S"
                java.time.DayOfWeek.SUNDAY -> "S"
                else -> "T"
            }
        }.getOrDefault("T")
    }

    val isTablet = isTabletWidth()

    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        // Soft, Pill-Shaped Day Switcher Bar (Google Health style)
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = SurfaceCard,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 11.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable(enabled = state.selectedDayIndex < state.healthHistory.lastIndex) {
                        onSelectDayIndex(state.selectedDayIndex + 1)
                    },
                ) {
                    val enabled = state.selectedDayIndex < state.healthHistory.lastIndex
                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = "Älter",
                        tint = if (enabled) GarminCyan else TextMuted,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Älter",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (enabled) GarminCyan else TextMuted,
                    )
                }

                Text(
                    text = if (!isHistoryDay) "Heute • ${today.date}" else today.date,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable(enabled = state.selectedDayIndex > 0) {
                        onSelectDayIndex(state.selectedDayIndex - 1)
                    },
                ) {
                    val enabled = state.selectedDayIndex > 0
                    Text(
                        text = "Neuer",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (enabled) GarminCyan else TextMuted,
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "Neuer",
                        tint = if (enabled) GarminCyan else TextMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        if (!isPerformanceTab) {
            // =========================================================================
            // TAB 1: GESUNDHEIT (Modern Google Health / Fitbit Design)
            // =========================================================================

            if (state.showHeroConfigDialog) {
                HeroSectionConfigDialog(
                    initialConfig = state.heroConfig,
                    onDismiss = onCloseHeroConfig,
                    onSave = onSaveHeroConfig,
                )
            }

            AdaptiveTwoPane(
                isTwoPane = isTablet,
                horizontalSpacing = 16.dp,
                verticalSpacing = 18.dp,
                leftWeight = 1f,
                rightWeight = 1.05f,
                left = {
                    GoogleHealthHeroTopSection(
                        today = today,
                        heroConfig = state.heroConfig,
                        isHistoryDay = isHistoryDay,
                        onConfigureClick = onOpenHeroConfig,
                        onMetricClick = { heroMetric ->
                            val detail = when (heroMetric) {
                                HeroMetricType.STEPS -> DetailMetricType.STEPS
                                HeroMetricType.HEART_RATE -> DetailMetricType.RHR
                                HeroMetricType.BODY_BATTERY -> DetailMetricType.BODY_BATTERY
                                HeroMetricType.SLEEP -> DetailMetricType.SLEEP
                                HeroMetricType.CALORIES -> DetailMetricType.CALORIES
                                HeroMetricType.HRV -> DetailMetricType.HRV
                                HeroMetricType.READINESS -> DetailMetricType.READINESS
                                HeroMetricType.STRESS -> DetailMetricType.STRESS
                                HeroMetricType.FLOORS -> DetailMetricType.STEPS
                                HeroMetricType.DISTANCE -> DetailMetricType.STEPS
                                HeroMetricType.INTENSITY_MINUTES -> DetailMetricType.TRAINING_LOAD
                            }
                            onOpenMetricDetail(detail)
                        },
                    )
                },
                right = {
                    AiDailySummaryCard(
                        today = today,
                        isHistoryDay = isHistoryDay,
                        briefing = state.dailyBriefings[today.date],
                        isLoading = state.isBriefingLoading,
                        errorMessage = state.briefingError,
                        hasGeminiKey = state.apiConfig.geminiApiKey.isNotBlank(),
                        onRefreshBriefing = onRefreshBriefing,
                        onAskCoach = onOpenAiCoach,
                    )
                },
            )

            val dayActivities = remember(state.activities, today.date) {
                state.activities.filter { it.date == today.date }
            }
            val dayPlanned = remember(state.plannedWorkouts, today.date) {
                state.plannedWorkouts.filter { it.scheduledDate == today.date }
            }
            if (dayActivities.isNotEmpty() || dayPlanned.isNotEmpty()) {
                TodayTrainingSummaryCard(
                    dateStr = today.date,
                    isHistoryDay = isHistoryDay,
                    dayActivities = dayActivities,
                    dayPlanned = dayPlanned,
                    recentActivities = state.activities,
                    onOpenActivity = onOpenActivity,
                    onOpenPlannedWorkout = onOpenPlannedWorkout,
                )
            }

            val sleepSection: @Composable () -> Unit = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // 4. "So hast du geschlafen" (Like Google Health Screenshot 4)
            Text(
                text = "So hast du geschlafen",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                modifier = Modifier.padding(top = 4.dp),
            )

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = SurfaceCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(0.5.dp, SurfaceBorder, RoundedCornerShape(24.dp))
                    .clickable { onOpenMetricDetail(DetailMetricType.SLEEP) },
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SleepIndigo.copy(alpha = 0.14f),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bedtime,
                                    contentDescription = null,
                                    tint = SleepIndigo,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "Schlaf",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SleepIndigo,
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = EpixEmerald.copy(alpha = 0.15f),
                        ) {
                            Text(
                                text = "Schlafindex ${today.sleepScore}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = EpixEmerald,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    val hrs = today.sleepDurationMinutes / 60
                    val mins = today.sleepDurationMinutes % 60
                    Text(
                        text = "Du hast $hrs Std. $mins Min. geschlafen",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextPrimary,
                    )
                    val needH = today.nextSleepNeedMinutes / 60
                    val needM = today.nextSleepNeedMinutes % 60
                    Text(
                        text = "${today.sleepStartTimeLocal}–${today.sleepEndTimeLocal} Uhr • Empfehlung heute Nacht: ${needH}h ${needM}m",
                        fontSize = 13.sp,
                        color = TextSecondary,
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Inner elevated rounded box for the 4-stage Hypnogram (just like Google Health Screenshot 4!)
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = SurfaceCardElevated.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            SleepStagesBar(
                                deepMin = today.deepSleepMinutes,
                                remMin = today.remSleepMinutes,
                                lightMin = today.lightSleepMinutes,
                                awakeMin = today.awakeMinutes,
                                sleepStartTime = today.sleepStartTimeLocal,
                                sleepMidTime = today.sleepMidTimeLocal,
                                sleepEndTime = today.sleepEndTimeLocal,
                                awakeCount = today.awakeCount,
                                showEfficiencyHeader = true,
                            )
                        }
                    }
                }
            }

                }
            }
            val weightSection: @Composable () -> Unit = {
            // 2. WEIGHT QUICK ENTRY PILL CARD (Like Google Health Screenshot 1: "Gewicht eingetragen • 88,5 kg")
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = SurfaceCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(0.5.dp, SurfaceBorder, RoundedCornerShape(24.dp))
                    .clickable { onOpenMetricDetail(DetailMetricType.BODY_COMPOSITION) },
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(GarminCyan.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MonitorWeight,
                                    contentDescription = null,
                                    tint = GarminCyan,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = "Gewicht & Körperkomposition",
                                    fontSize = 12.sp,
                                    color = TextSecondary,
                                )
                                Text(
                                    text = if (today.weightKg > 0f) "${today.weightKg} kg" else "–",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = TextPrimary,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                )
                                Text(
                                    text = if (today.weightKg > 0f || today.bmi > 0f || today.fitnessAge > 0f) {
                                        val bmiPart = if (today.bmi > 0f) "BMI ${today.bmi}" else "BMI –"
                                        val faPart = if (today.fitnessAge > 0f) "Fitness-Alter ${today.fitnessAge} J." else "Fitness-Alter –"
                                        "$bmiPart • $faPart"
                                    } else {
                                        "Noch keine Waagen-Daten"
                                    },
                                    fontSize = 12.sp,
                                    color = TextSecondary,
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(SurfaceCardElevated)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = "Verlauf",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = GarminCyan,
                            )
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = GarminCyan,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CleanMetricBox(
                            "Körperfett",
                            if (today.bodyFatPct > 0f) "${today.bodyFatPct} %" else "–",
                            if (today.fitnessAgeBodyFatTarget > 0f) "Ziel ${today.fitnessAgeBodyFatTarget}%" else "–",
                            SolarAmber,
                            Modifier.weight(1f),
                        )
                        CleanMetricBox(
                            "Muskelmasse",
                            if (today.muscleMassKg > 0f) "${today.muscleMassKg} kg" else "–",
                            if (today.bodyWaterPct > 0f) "Wasser ${today.bodyWaterPct}%" else "–",
                            EpixEmerald,
                            Modifier.weight(1f),
                        )
                        CleanMetricBox(
                            "Fitness-Alter",
                            if (today.fitnessAge > 0f) "${today.fitnessAge} J." else "–",
                            if (today.achievableFitnessAge > 0f) "Ziel ${today.achievableFitnessAge} J." else "–",
                            HrvViolet,
                            Modifier.weight(1f),
                        )
                    }
                }
            }
            }
            if (isTablet) {
                AdaptiveTwoPane(
                    isTwoPane = true,
                    horizontalSpacing = 16.dp,
                    verticalSpacing = 14.dp,
                    leftWeight = 1.12f,
                    rightWeight = 0.88f,
                    left = { sleepSection() },
                    right = {
                        Spacer(modifier = Modifier.height(26.dp))
                        weightSection()
                    },
                )
            } else {
                sleepSection()
            }
            // 5. "Deine Regenerationssignale & Wichtige Messwerte" (Wide Cards with 7-Day Mini Charts)
            Text(
                text = "Deine Regenerationssignale",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                modifier = Modifier.padding(top = 4.dp),
            )

            AdaptiveTwoColumnCards(
                isTwoColumn = isTablet,
                horizontalSpacing = 14.dp,
                verticalSpacing = 14.dp,
                cards = listOf(
                    { // RHR Wide Card
            GoogleHealthWideMetricCard(
                title = "Ruheherzfrequenz (RHF)",
                mainValue = "${today.restingHeartRate}",
                unit = "bpm",
                subtitle = "Min ${today.minHeartRate} • Max ${today.maxHeartRate} bpm",
                statusBadgeText = "Im Zielbereich",
                statusBadgeColor = EpixEmerald,
                accentColor = EpixEmerald,
                weekValues = last7Days.map { it.restingHeartRate.toFloat() },
                weekdayLetters = weekdayLetters7,
                chartStyle = MiniChartStyle.LINE_WITH_TARGET_BAND,
                targetRangeLow = 42f,
                targetRangeHigh = 56f,
                onClick = { onOpenMetricDetail(DetailMetricType.RHR) },
            ) },
                    { // HRV Wide Card (clicking opens last night's 5-min readings immediately!)
            val hrvInNorm = today.hrvNightlyAvg >= today.hrvBaselineBalancedLow
            GoogleHealthWideMetricCard(
                title = "Herzfrequenzvariabilität (HFV nächtlich)",
                mainValue = "${today.hrvNightlyAvg}",
                unit = "ms",
                subtitle = "7T-Ø ${today.hrvWeeklyAvg} ms • Norm ${today.hrvBaselineBalancedLow}–${today.hrvBaselineBalancedUpper} ms",
                statusBadgeText = if (hrvInNorm) "Im Zielbereich" else "Unter Norm",
                statusBadgeColor = if (hrvInNorm) EpixEmerald else SolarAmber,
                accentColor = HrvViolet,
                weekValues = last7Days.map { it.hrvNightlyAvg.toFloat() },
                weekdayLetters = weekdayLetters7,
                chartStyle = MiniChartStyle.LINE_WITH_TARGET_BAND,
                targetRangeLow = today.hrvBaselineBalancedLow.toFloat(),
                targetRangeHigh = today.hrvBaselineBalancedUpper.toFloat(),
                onClick = { onOpenMetricDetail(DetailMetricType.HRV) },
            ) },
                    { // Body Battery Wide Card with Min-Max Range Pills
            GoogleHealthWideMetricCard(
                title = if (isHistoryDay) "Body Battery (Tagesbereich)" else "Body Battery",
                mainValue = if (isHistoryDay) "${today.bodyBatteryLow}–${today.bodyBatteryHigh}" else "$bbDisplayVal",
                unit = if (isHistoryDay) "" else "/ 100",
                subtitle = "Max ${today.bodyBatteryHigh} • Min ${today.bodyBatteryLow} (+${today.bodyBatteryCharged} / -${today.bodyBatteryDrained})",
                statusBadgeText = if (isHistoryDay) null else "Jetzt $bbDisplayVal%",
                statusBadgeColor = GarminCyan,
                accentColor = GarminCyan,
                weekValues = last7Days.map { it.bodyBatteryHigh.toFloat() },
                weekSecondaryValues = last7Days.map { it.bodyBatteryLow.toFloat() },
                weekdayLetters = weekdayLetters7,
                chartStyle = MiniChartStyle.MIN_MAX_RANGE_PILLS,
                onClick = { onOpenMetricDetail(DetailMetricType.BODY_BATTERY) },
            ) },
                    { // Burned Calories Wide Card with Rounded Pill Bars (like Screenshot 2!)
            GoogleHealthWideMetricCard(
                title = "Verbrannte Kalorien",
                mainValue = String.format("%,d", today.totalCalories).replace(',', ' '),
                unit = "kcal",
                subtitle = "Aktiv ${today.activeCalories} kcal • ${today.totalIntensityMinutes} Int.-Minuten",
                statusBadgeText = "Details",
                statusBadgeColor = SolarAmber,
                accentColor = Color(0xFF009688),
                weekValues = last7Days.map { it.totalCalories.toFloat() },
                weekdayLetters = weekdayLetters7,
                chartStyle = MiniChartStyle.ROUNDED_PILL_BARS,
                onClick = { onOpenMetricDetail(DetailMetricType.CALORIES) },
            ) },
                    { // Stress & Respiration Wide Card
            GoogleHealthWideMetricCard(
                title = "Stress & Atmung",
                mainValue = "${today.stressAvg}",
                unit = "/ 100",
                subtitle = "Ruhe-Anteil ${today.restStressPct.roundToInt()}% • Atmung Ø ${today.respirationAvg} brpm",
                statusBadgeText = if (today.stressAvg <= 35) "Entspannt" else "Erhöhte Last",
                statusBadgeColor = if (today.stressAvg <= 35) EpixEmerald else StressOrange,
                accentColor = StressOrange,
                weekValues = last7Days.map { it.stressAvg.toFloat() },
                weekdayLetters = weekdayLetters7,
                chartStyle = MiniChartStyle.LINE_WITH_TARGET_BAND,
                onClick = { onOpenMetricDetail(DetailMetricType.STRESS) },
            ) },
                ),
            )
            if (!isTablet) {
                weightSection()
            }
        } else {
            // =========================================================================
            // TAB 2: LEISTUNG & FITNESS (Modern Google Health / Fitbit Design)
            // =========================================================================

            if (isTablet) {
                AdaptiveTwoPane(
                    isTwoPane = true,
                    horizontalSpacing = 16.dp,
                    verticalSpacing = 16.dp,
                    leftWeight = 1.04f,
                    rightWeight = 0.96f,
                    left = {
            // 1. CONVERSATIONAL HERO: Training Readiness Card
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = SurfaceCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenMetricDetail(DetailMetricType.READINESS) },
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isHistoryDay) "Trainingsbereitschaft" else "Deine Trainingsbereitschaft",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                            )
                            Text(
                                text = "Modell-Schätzung • Basis: Garmin HRV, Schlaf & EPOC",
                                fontSize = 10.sp,
                                color = TextMuted,
                            )
                        }
                        val recBadgeColor = when {
                            today.estimatedRecoveryHours >= 24 -> HeartCrimson
                            today.estimatedRecoveryHours >= 12 -> StressOrange
                            else -> EpixEmerald
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = recBadgeColor.copy(alpha = 0.16f),
                        ) {
                            Text(
                                text = if (today.estimatedRecoveryHours > 0) "Erholung ~${today.estimatedRecoveryHours} Std." else "Vollständig erholt",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = recBadgeColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TrainingReadinessGauge(
                            score = today.trainingReadinessScore,
                            subLabel = when {
                                today.trainingReadinessScore >= 95 -> "Prime"
                                today.trainingReadinessScore >= 75 -> "Hoch"
                                today.trainingReadinessScore >= 50 -> "Moderat"
                                today.trainingReadinessScore >= 25 -> "Niedrig"
                                else -> "Schlecht"
                            },
                        )

                        Spacer(modifier = Modifier.width(18.dp))

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = today.readinessLabel,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = TextPrimary,
                            )
                            Text(
                                text = when {
                                    today.trainingReadinessScore < 25 -> "Starke Ermüdung – heute aktive Erholung oder Ruhetag priorisieren."
                                    today.trainingReadinessScore < 50 -> "Reduzierte Bereitschaft – hör auf deinen Körper und vermeide harte Reize."
                                    today.trainingReadinessScore < 75 -> "Solide Basis für lockeres bis moderates Ausdauertraining."
                                    today.hrvStatus.uppercase() in setOf("UNBALANCED", "LOW", "POOR") ->
                                        "Hohe Bereitschaft – behalte jedoch deine unausgewogene HRV im Blick."
                                    else -> "Alle Signale im grünen Bereich – bereit für intensive Reize."
                                },
                                fontSize = 13.sp,
                                color = TextSecondary,
                                lineHeight = 18.sp,
                            )
                        }
                    }

                    // 3x2 Soft Readiness Factor Pills
                    val hrvStatusDisplay = if (today.hrvWeeklyAvg > 0) today.hrvWeeklyAvg else today.hrvNightlyAvg
                    val hrvPillColor = when (today.hrvStatus.uppercase()) {
                        "LOW", "POOR" -> HeartCrimson
                        "UNBALANCED" -> SolarAmber
                        else -> EpixEmerald
                    }
                    val acutePillColor = when {
                        today.loadRatio > 1.8f -> HeartCrimson
                        today.loadRatio > 1.5f -> SolarAmber
                        else -> EpixEmerald
                    }
                    val stressPillColor = readinessFactorColor(today.readinessStressHistoryFactorPct)
                    val recoveryPillValue = if (today.estimatedRecoveryHours == 0) {
                        "Erholt (0h)"
                    } else {
                        "~${today.estimatedRecoveryHours} Std."
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ReadinessFactorPill("Schlaf", "${today.sleepScore}/100", today.readinessSleepFactorPct, readinessFactorColor(today.readinessSleepFactorPct), Modifier.weight(1f))
                        ReadinessFactorPill("Erholung", recoveryPillValue, today.readinessRecoveryFactorPct, readinessFactorColor(today.readinessRecoveryFactorPct), Modifier.weight(1f))
                        ReadinessFactorPill("HRV-Status", "$hrvStatusDisplay ms", today.readinessHrvFactorPct, hrvPillColor, Modifier.weight(1f))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ReadinessFactorPill("Akutlast", "${today.acuteLoad} (${String.format("%.2f", today.loadRatio)})", today.readinessAcuteLoadFactorPct, acutePillColor, Modifier.weight(1f))
                        ReadinessFactorPill("Schlafbedarf", "${today.nextSleepNeedMinutes / 60}h ${today.nextSleepNeedMinutes % 60}m", today.readinessSleepHistoryFactorPct, readinessFactorColor(today.readinessSleepHistoryFactorPct), Modifier.weight(1f))
                        ReadinessFactorPill("Stress", "Ø ${today.stressAvg}/100", today.readinessStressHistoryFactorPct, stressPillColor, Modifier.weight(1f))
                    }
                }
            }

            // VO2Max Gauge Card with 5-zone scale bar & Firstbeat Rating
            val latestRunWithRi = state.activities.firstOrNull { it.polarRunningIndex > 0 }
            Vo2MaxGaugeCard(
                vo2Max = today.vo2MaxRunning,
                lthrBpm = today.lactateThresholdHr,
                lthrPaceFormatted = today.lactateThresholdPaceFormatted,
                modifier = Modifier.clickable { onOpenMetricDetail(DetailMetricType.VO2MAX_LTHR) },
            )

            // Dedicated Polar Running Index Card on the Performance Tab if a run exists
            if (latestRunWithRi != null) {
                val pMin = latestRunWithRi.avgPaceSecPerKm / 60
                val pSec = latestRunWithRi.avgPaceSecPerKm % 60
                PolarRunningIndexCard(
                    runningIndex = latestRunWithRi.polarRunningIndex,
                    rating = latestRunWithRi.polarRunningRating,
                    paceFormatted = String.format("%d:%02d /km", pMin, pSec),
                    elevationGainMeters = latestRunWithRi.elevationGainMeters,
                    avgHeartRate = latestRunWithRi.avgHeartRate,
                    modifier = Modifier.clickable { onOpenMetricDetail(DetailMetricType.VO2MAX_LTHR) },
                )
            }

            // AI Coach Creation Card (Like Google Health Screenshot 2: "Training erstellen • Mit dem Coach chatten")
            if (workout != null) {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = SurfaceCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenAiCoach() },
                ) {
                    Row(
                        modifier = Modifier.padding(20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "Heutige Trainings-Empfehlung",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                            )
                            Text(
                                text = "${workout.title} (${workout.estimatedDurationMinutes} Min.) • Angepasst an deine Erholung",
                                fontSize = 12.sp,
                                color = TextSecondary,
                                lineHeight = 16.sp,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = SurfaceCardElevated,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = GarminCyan,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = "Öffnen",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = GarminCyan,
                                )
                            }
                        }
                    }
                }
            }
                    },
                    right = {
            // 2. "Letzte Aktivitäten" with 7-Day Bubble Strip (Like Google Health Screenshot 2!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Letzte Aktivitäten",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { onSwitchSubTab(DashboardTab.ACTIVITIES) },
                ) {
                    Text(
                        text = "Alle Aktivitäten",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = GarminCyan,
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = GarminCyan,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            GoogleHealthWeekActivityStrip(
                recentDates = last7Days.map { it.date },
                activityDates = state.activities.map { it.date }.toSet(),
            )

            state.activities.take(2).forEach { act ->
                ActivitySummaryCard(
                    activity = act,
                    onClick = { onOpenActivity(act) },
                )
            }

            // 3. "Wichtige Messwerte • Cardio-Fitness" (Like Google Health Screenshot 2!)
            Text(
                text = "Wichtige Messwerte • Cardio-Fitness",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                modifier = Modifier.padding(top = 4.dp),
            )

            // Cardio-Belastung Wide Card
            val weekGoogleCardio = state.activities.take(7).sumOf { it.effectiveCardioLoad }.coerceAtLeast(246)
            val acwr = today.loadRatio
            val statusText = when {
                acwr > 1.5f -> "Sehr hoch"
                acwr > 1.3f -> "Gefordert"
                acwr >= 0.8f -> "Optimal"
                else -> "Leicht"
            }
            val statusColor = when {
                acwr > 1.5f -> SolarAmber
                acwr > 1.3f -> Color(0xFF00897B)
                acwr >= 0.8f -> EpixEmerald
                else -> GarminCyan
            }
            GoogleHealthWideMetricCard(
                title = "Cardio-Belastung",
                mainValue = "$weekGoogleCardio",
                unit = "Punkte",
                subtitle = "7-Tage-Last • Akut-zu-Chronisch-Verhältnis: ACWR ${String.format(java.util.Locale.GERMANY, "%.2f", acwr)}",
                statusBadgeText = statusText,
                statusBadgeColor = statusColor,
                accentColor = Color(0xFF00897B),
                weekValues = last7Days.map { day ->
                    val actsOnDay = state.activities.filter { it.date == day.date }
                    if (actsOnDay.isNotEmpty()) actsOnDay.sumOf { it.effectiveCardioLoad }.toFloat()
                    else (day.acuteLoad * 0.35f).coerceAtLeast(0f)
                },
                weekdayLetters = weekdayLetters7,
                chartStyle = MiniChartStyle.LINE_WITH_TARGET_BAND,
                onClick = { onOpenMetricDetail(DetailMetricType.TRAINING_LOAD) },
            )

            // 4-Week Load Focus & ACWR Corridor Card
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = SurfaceCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenMetricDetail(DetailMetricType.TRAINING_LOAD) },
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "4-Wochen Belastungsfokus & Zielkorridor",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                    )

                    AcwrHealthCorridorBar(
                        loadRatio = today.loadRatio,
                        acuteLoad = today.acuteLoad,
                        chronicLoad = today.chronicLoad,
                    )

                    val maxFocus = maxOf(
                        today.loadFocusLowAerobic,
                        today.loadFocusHighAerobic,
                        today.loadFocusAnaerobic,
                        today.loadFocusLowTargetMax,
                        250
                    ).toFloat()

                    LoadFocusTargetBarRow(
                        label = "Niedrig Aerob (Z1–Z2)",
                        value = today.loadFocusLowAerobic,
                        targetMin = today.loadFocusLowTargetMin,
                        targetMax = today.loadFocusLowTargetMax,
                        maxVal = maxFocus,
                        color = GarminCyan,
                    )
                    LoadFocusTargetBarRow(
                        label = "Hoch Aerob (Z3–Z4)",
                        value = today.loadFocusHighAerobic,
                        targetMin = today.loadFocusHighTargetMin,
                        targetMax = today.loadFocusHighTargetMax,
                        maxVal = maxFocus,
                        color = SolarAmber,
                    )
                    LoadFocusTargetBarRow(
                        label = "Anaerob (Z5 Sprint)",
                        value = today.loadFocusAnaerobic,
                        targetMin = today.loadFocusAnaerobicTargetMin,
                        targetMax = today.loadFocusAnaerobicTargetMax,
                        maxVal = maxFocus,
                        color = HrvViolet,
                    )
                }
            }

                    },
                )
            } else {
            // 1. CONVERSATIONAL HERO: Training Readiness Card
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = SurfaceCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenMetricDetail(DetailMetricType.READINESS) },
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isHistoryDay) "Trainingsbereitschaft" else "Deine Trainingsbereitschaft",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                            )
                            Text(
                                text = "Modell-Schätzung • Basis: Garmin HRV, Schlaf & EPOC",
                                fontSize = 10.sp,
                                color = TextMuted,
                            )
                        }
                        val recBadgeColor = when {
                            today.estimatedRecoveryHours >= 24 -> HeartCrimson
                            today.estimatedRecoveryHours >= 12 -> StressOrange
                            else -> EpixEmerald
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = recBadgeColor.copy(alpha = 0.16f),
                        ) {
                            Text(
                                text = if (today.estimatedRecoveryHours > 0) "Erholung ~${today.estimatedRecoveryHours} Std." else "Vollständig erholt",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = recBadgeColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TrainingReadinessGauge(
                            score = today.trainingReadinessScore,
                            subLabel = when {
                                today.trainingReadinessScore >= 95 -> "Prime"
                                today.trainingReadinessScore >= 75 -> "Hoch"
                                today.trainingReadinessScore >= 50 -> "Moderat"
                                today.trainingReadinessScore >= 25 -> "Niedrig"
                                else -> "Schlecht"
                            },
                        )

                        Spacer(modifier = Modifier.width(18.dp))

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = today.readinessLabel,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = TextPrimary,
                            )
                            Text(
                                text = when {
                                    today.trainingReadinessScore < 25 -> "Starke Ermüdung – heute aktive Erholung oder Ruhetag priorisieren."
                                    today.trainingReadinessScore < 50 -> "Reduzierte Bereitschaft – hör auf deinen Körper und vermeide harte Reize."
                                    today.trainingReadinessScore < 75 -> "Solide Basis für lockeres bis moderates Ausdauertraining."
                                    today.hrvStatus.uppercase() in setOf("UNBALANCED", "LOW", "POOR") ->
                                        "Hohe Bereitschaft – behalte jedoch deine unausgewogene HRV im Blick."
                                    else -> "Alle Signale im grünen Bereich – bereit für intensive Reize."
                                },
                                fontSize = 13.sp,
                                color = TextSecondary,
                                lineHeight = 18.sp,
                            )
                        }
                    }

                    // 3x2 Soft Readiness Factor Pills
                    val hrvStatusDisplay = if (today.hrvWeeklyAvg > 0) today.hrvWeeklyAvg else today.hrvNightlyAvg
                    val hrvPillColor = when (today.hrvStatus.uppercase()) {
                        "LOW", "POOR" -> HeartCrimson
                        "UNBALANCED" -> SolarAmber
                        else -> EpixEmerald
                    }
                    val acutePillColor = when {
                        today.loadRatio > 1.8f -> HeartCrimson
                        today.loadRatio > 1.5f -> SolarAmber
                        else -> EpixEmerald
                    }
                    val stressPillColor = readinessFactorColor(today.readinessStressHistoryFactorPct)
                    val recoveryPillValue = if (today.estimatedRecoveryHours == 0) {
                        "Erholt (0h)"
                    } else {
                        "~${today.estimatedRecoveryHours} Std."
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ReadinessFactorPill("Schlaf", "${today.sleepScore}/100", today.readinessSleepFactorPct, readinessFactorColor(today.readinessSleepFactorPct), Modifier.weight(1f))
                        ReadinessFactorPill("Erholung", recoveryPillValue, today.readinessRecoveryFactorPct, readinessFactorColor(today.readinessRecoveryFactorPct), Modifier.weight(1f))
                        ReadinessFactorPill("HRV-Status", "$hrvStatusDisplay ms", today.readinessHrvFactorPct, hrvPillColor, Modifier.weight(1f))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ReadinessFactorPill("Akutlast", "${today.acuteLoad} (${String.format("%.2f", today.loadRatio)})", today.readinessAcuteLoadFactorPct, acutePillColor, Modifier.weight(1f))
                        ReadinessFactorPill("Schlafbedarf", "${today.nextSleepNeedMinutes / 60}h ${today.nextSleepNeedMinutes % 60}m", today.readinessSleepHistoryFactorPct, readinessFactorColor(today.readinessSleepHistoryFactorPct), Modifier.weight(1f))
                        ReadinessFactorPill("Stress", "Ø ${today.stressAvg}/100", today.readinessStressHistoryFactorPct, stressPillColor, Modifier.weight(1f))
                    }
                }
            }

            // 2. "Letzte Aktivitäten" with 7-Day Bubble Strip (Like Google Health Screenshot 2!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Letzte Aktivitäten",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { onSwitchSubTab(DashboardTab.ACTIVITIES) },
                ) {
                    Text(
                        text = "Alle Aktivitäten",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = GarminCyan,
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = GarminCyan,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            GoogleHealthWeekActivityStrip(
                recentDates = last7Days.map { it.date },
                activityDates = state.activities.map { it.date }.toSet(),
            )

            state.activities.take(2).forEach { act ->
                ActivitySummaryCard(
                    activity = act,
                    onClick = { onOpenActivity(act) },
                )
            }

            // 3. "Wichtige Messwerte • Cardio-Fitness" (Like Google Health Screenshot 2!)
            Text(
                text = "Wichtige Messwerte • Cardio-Fitness",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                modifier = Modifier.padding(top = 4.dp),
            )

            // Cardio-Belastung Wide Card
            val weekGoogleCardio = state.activities.take(7).sumOf { it.effectiveCardioLoad }.coerceAtLeast(246)
            val acwr = today.loadRatio
            val statusText = when {
                acwr > 1.5f -> "Sehr hoch"
                acwr > 1.3f -> "Gefordert"
                acwr >= 0.8f -> "Optimal"
                else -> "Leicht"
            }
            val statusColor = when {
                acwr > 1.5f -> SolarAmber
                acwr > 1.3f -> Color(0xFF00897B)
                acwr >= 0.8f -> EpixEmerald
                else -> GarminCyan
            }
            GoogleHealthWideMetricCard(
                title = "Cardio-Belastung",
                mainValue = "$weekGoogleCardio",
                unit = "Punkte",
                subtitle = "7-Tage-Last • Akut-zu-Chronisch-Verhältnis: ACWR ${String.format(java.util.Locale.GERMANY, "%.2f", acwr)}",
                statusBadgeText = statusText,
                statusBadgeColor = statusColor,
                accentColor = Color(0xFF00897B),
                weekValues = last7Days.map { day ->
                    val actsOnDay = state.activities.filter { it.date == day.date }
                    if (actsOnDay.isNotEmpty()) actsOnDay.sumOf { it.effectiveCardioLoad }.toFloat()
                    else (day.acuteLoad * 0.35f).coerceAtLeast(0f)
                },
                weekdayLetters = weekdayLetters7,
                chartStyle = MiniChartStyle.LINE_WITH_TARGET_BAND,
                onClick = { onOpenMetricDetail(DetailMetricType.TRAINING_LOAD) },
            )

            // VO2Max Gauge Card with 5-zone scale bar & Firstbeat Rating
            val latestRunWithRi = state.activities.firstOrNull { it.polarRunningIndex > 0 }
            Vo2MaxGaugeCard(
                vo2Max = today.vo2MaxRunning,
                lthrBpm = today.lactateThresholdHr,
                lthrPaceFormatted = today.lactateThresholdPaceFormatted,
                modifier = Modifier.clickable { onOpenMetricDetail(DetailMetricType.VO2MAX_LTHR) },
            )

            // Dedicated Polar Running Index Card on the Performance Tab if a run exists
            if (latestRunWithRi != null) {
                val pMin = latestRunWithRi.avgPaceSecPerKm / 60
                val pSec = latestRunWithRi.avgPaceSecPerKm % 60
                PolarRunningIndexCard(
                    runningIndex = latestRunWithRi.polarRunningIndex,
                    rating = latestRunWithRi.polarRunningRating,
                    paceFormatted = String.format("%d:%02d /km", pMin, pSec),
                    elevationGainMeters = latestRunWithRi.elevationGainMeters,
                    avgHeartRate = latestRunWithRi.avgHeartRate,
                    modifier = Modifier.clickable { onOpenMetricDetail(DetailMetricType.VO2MAX_LTHR) },
                )
            }

            // 4-Week Load Focus & ACWR Corridor Card
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = SurfaceCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenMetricDetail(DetailMetricType.TRAINING_LOAD) },
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "4-Wochen Belastungsfokus & Zielkorridor",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                    )

                    AcwrHealthCorridorBar(
                        loadRatio = today.loadRatio,
                        acuteLoad = today.acuteLoad,
                        chronicLoad = today.chronicLoad,
                    )

                    val maxFocus = maxOf(
                        today.loadFocusLowAerobic,
                        today.loadFocusHighAerobic,
                        today.loadFocusAnaerobic,
                        today.loadFocusLowTargetMax,
                        250
                    ).toFloat()

                    LoadFocusTargetBarRow(
                        label = "Niedrig Aerob (Z1–Z2)",
                        value = today.loadFocusLowAerobic,
                        targetMin = today.loadFocusLowTargetMin,
                        targetMax = today.loadFocusLowTargetMax,
                        maxVal = maxFocus,
                        color = GarminCyan,
                    )
                    LoadFocusTargetBarRow(
                        label = "Hoch Aerob (Z3–Z4)",
                        value = today.loadFocusHighAerobic,
                        targetMin = today.loadFocusHighTargetMin,
                        targetMax = today.loadFocusHighTargetMax,
                        maxVal = maxFocus,
                        color = SolarAmber,
                    )
                    LoadFocusTargetBarRow(
                        label = "Anaerob (Z5 Sprint)",
                        value = today.loadFocusAnaerobic,
                        targetMin = today.loadFocusAnaerobicTargetMin,
                        targetMax = today.loadFocusAnaerobicTargetMax,
                        maxVal = maxFocus,
                        color = HrvViolet,
                    )
                }
            }

            // AI Coach Creation Card (Like Google Health Screenshot 2: "Training erstellen • Mit dem Coach chatten")
            if (workout != null) {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = SurfaceCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenAiCoach() },
                ) {
                    Row(
                        modifier = Modifier.padding(20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "Heutige Trainings-Empfehlung",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                            )
                            Text(
                                text = "${workout.title} (${workout.estimatedDurationMinutes} Min.) • Angepasst an deine Erholung",
                                fontSize = 12.sp,
                                color = TextSecondary,
                                lineHeight = 16.sp,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = SurfaceCardElevated,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = GarminCyan,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = "Öffnen",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = GarminCyan,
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

/**
 * Genuine, cached, trend-aware Gemini AI Daily Briefing Card.
 */
@Composable
private fun AiDailySummaryCard(
    today: DailyHealthSummary,
    isHistoryDay: Boolean,
    briefing: AiDailyBriefing?,
    isLoading: Boolean,
    errorMessage: String?,
    hasGeminiKey: Boolean,
    onRefreshBriefing: () -> Unit = {},
    onAskCoach: () -> Unit = {},
) {
    val currentHour = remember { LocalTime.now().hour }
    val headerLabel = when {
        isHistoryDay -> "KI-Tagesanalyse • Bereitschaft ${today.trainingReadinessScore}/100"
        currentHour < 12 -> "KI-Morgenbriefing • Bereitschaft ${today.trainingReadinessScore}/100"
        currentHour < 18 -> "KI-Tagesbriefing • Bereitschaft ${today.trainingReadinessScore}/100"
        else -> "KI-Abendrückblick • Bereitschaft ${today.trainingReadinessScore}/100"
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = SurfaceCard,
        modifier = Modifier
            .fillMaxWidth()
            .border(0.5.dp, SurfaceBorder, RoundedCornerShape(24.dp)),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = GarminCyan,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = headerLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (hasGeminiKey) {
                    Surface(
                        shape = CircleShape,
                        color = SurfaceCardElevated,
                        modifier = Modifier
                            .size(30.dp)
                            .clickable(enabled = !isLoading) { onRefreshBriefing() },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = GarminCyan,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Briefing aktualisieren",
                                    tint = GarminCyan,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }

            when {
                !hasGeminiKey -> {
                    Text(
                        text = "Gemini-Briefing nicht aktiviert",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextPrimary,
                        lineHeight = 24.sp,
                    )
                    Text(
                        text = "Hinterlege deinen Gemini API-Key unter „API & Uhr“, um statt statischer Texte echte 7-Tage-Trendanalysen und konkrete Tagesempfehlungen zu erhalten.",
                        fontSize = 14.sp,
                        color = TextSecondary,
                        lineHeight = 20.sp,
                    )
                }

                briefing != null -> {
                    Text(
                        text = briefing.headline,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextPrimary,
                        lineHeight = 24.sp,
                    )
                    if (briefing.summary.isNotBlank()) {
                        Text(
                            text = parseMarkdownToAnnotatedString(briefing.summary),
                            fontSize = 14.sp,
                            color = TextSecondary,
                            lineHeight = 20.sp,
                        )
                    }
                    if (briefing.actionTip.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SurfaceCardElevated,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Flag,
                                    contentDescription = null,
                                    tint = GarminCyan,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .padding(top = 1.dp),
                                )
                                Text(
                                    text = parseMarkdownToAnnotatedString(briefing.actionTip),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TextPrimary,
                                    lineHeight = 18.sp,
                                )
                            }
                        }
                    }
                    if (isLoading) {
                        Text(
                            text = "Aktualisiere mit Gemini...",
                            fontSize = 11.sp,
                            color = GarminCyan,
                        )
                    }
                }

                isLoading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(vertical = 8.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = GarminCyan,
                        )
                        Text(
                            text = "Gemini analysiert deine 7-Tage-Trends...",
                            fontSize = 13.sp,
                            color = TextSecondary,
                        )
                    }
                }

                errorMessage != null -> {
                    Text(
                        text = errorMessage,
                        fontSize = 13.sp,
                        color = TextSecondary,
                        lineHeight = 18.sp,
                    )
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = SurfaceCardElevated,
                        modifier = Modifier.clickable { onRefreshBriefing() },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = GarminCyan,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Erneut versuchen",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = GarminCyan,
                            )
                        }
                    }
                }

                else -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = SurfaceCardElevated,
                        modifier = Modifier.clickable { onRefreshBriefing() },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = GarminCyan,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = "KI-Briefing laden",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = GarminCyan,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (briefing != null && briefing.generatedAt.isNotBlank()) "Gemini • ${briefing.generatedAt}" else "",
                    fontSize = 11.sp,
                    color = TextMuted,
                )
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SurfaceCardElevated,
                    modifier = Modifier.clickable { onAskCoach() },
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChatBubbleOutline,
                            contentDescription = null,
                            tint = GarminCyan,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = "Coach fragen",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = GarminCyan,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReadinessFactorPill(
    label: String,
    value: String,
    pct: Int,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SurfaceCardElevated,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            LinearProgressIndicator(
                progress = { (pct / 100f).coerceIn(0.05f, 1f) },
                color = color,
                trackColor = SurfaceBorder,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
            )
        }
    }
}

@Composable
private fun CleanMetricBox(
    label: String,
    value: String,
    sub: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceCardElevated.copy(alpha = 0.6f),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(valueColor),
                )
                Text(
                    text = label,
                    fontSize = 10.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = value,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                style = TextStyle(fontFeatureSettings = "tnum"),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = sub,
                fontSize = 9.sp,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun LoadFocusBarRow(
    label: String,
    value: Int,
    maxVal: Float,
    color: Color,
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = label, fontSize = 11.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(text = "$value Load", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = color, maxLines = 1)
        }
        LinearProgressIndicator(
            progress = { (value / maxVal).coerceIn(0.04f, 1f) },
            color = color,
            trackColor = SurfaceBorder,
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp)),
        )
    }
}

private fun readinessFactorColor(pct: Int): Color = when {
    pct >= 75 -> EpixEmerald
    pct >= 45 -> SolarAmber
    else -> HeartCrimson
}

@Composable
private fun ReadinessFactorBarRow(
    label: String,
    scorePct: Int,
    statusText: String,
    color: Color,
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                fontSize = 11.sp,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "$statusText · $scorePct%",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = color,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        LinearProgressIndicator(
            progress = { (scorePct / 100f).coerceIn(0.04f, 1f) },
            color = color,
            trackColor = SurfaceBorder,
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp)),
        )
    }
}

@Composable
private fun ReadinessFactorsCard(today: DailyHealthSummary) {
    val sleepStatus = when {
        today.readinessSleepFactorPct >= 75 -> "Gut"
        today.readinessSleepFactorPct >= 45 -> "Ausreichend"
        else -> "Schlecht"
    }
    val recLabel = if (today.estimatedRecoveryHours == 0) {
        "Erholungszeit (Erholt · 0h)"
    } else {
        "Erholungszeit (~${today.estimatedRecoveryHours}h verbleibend)"
    }
    val recStatus = when {
        today.estimatedRecoveryHours == 0 -> "Erholt"
        today.estimatedRecoveryHours <= 24 -> "Mäßig"
        else -> "Hoch"
    }
    val hrvVal = if (today.hrvWeeklyAvg > 0) today.hrvWeeklyAvg else today.hrvNightlyAvg
    val hrvUpper = today.hrvStatus.uppercase()
    val hrvStatusText = when (hrvUpper) {
        "BALANCED" -> "Ausgewogen"
        "UNBALANCED" -> "Unausgewogen"
        "LOW", "POOR" -> "Niedrig"
        else -> today.hrvStatus
    }
    val hrvColor = when (hrvUpper) {
        "BALANCED" -> EpixEmerald
        "UNBALANCED" -> SolarAmber
        "LOW", "POOR" -> HeartCrimson
        else -> readinessFactorColor(today.readinessHrvFactorPct)
    }
    val acwr = today.loadRatio
    val acuteStatus = when {
        acwr < 0.8f -> "Niedrig"
        acwr <= 1.3f -> "Optimal"
        acwr <= 1.5f -> "Erhöht"
        else -> "Hoch"
    }
    val acuteColor = when {
        acwr <= 1.3f -> EpixEmerald
        acwr <= 1.5f -> SolarAmber
        else -> HeartCrimson
    }
    val sleepHistStatus = when {
        today.readinessSleepHistoryFactorPct >= 75 -> "Gut"
        today.readinessSleepHistoryFactorPct >= 45 -> "Ausreichend"
        else -> "Schlecht"
    }
    val stressStatus = when {
        today.readinessStressHistoryFactorPct >= 75 -> "Niedrig"
        today.readinessStressHistoryFactorPct >= 45 -> "Mäßig"
        else -> "Hoch"
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SurfaceCard,
        modifier = Modifier.fillMaxWidth().border(0.5.dp, SurfaceBorder, RoundedCornerShape(20.dp)),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Readiness-Faktoren (${today.date})", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
            ReadinessFactorBarRow(
                label = "Schlaf (Score ${today.sleepScore}/100)",
                scorePct = today.readinessSleepFactorPct,
                statusText = sleepStatus,
                color = readinessFactorColor(today.readinessSleepFactorPct),
            )
            ReadinessFactorBarRow(
                label = recLabel,
                scorePct = today.readinessRecoveryFactorPct,
                statusText = recStatus,
                color = readinessFactorColor(today.readinessRecoveryFactorPct),
            )
            ReadinessFactorBarRow(
                label = "HRV-Status ($hrvVal ms Ø · Korridor ${today.hrvBaselineBalancedLow}–${today.hrvBaselineBalancedUpper} ms)",
                scorePct = today.readinessHrvFactorPct,
                statusText = hrvStatusText,
                color = hrvColor,
            )
            ReadinessFactorBarRow(
                label = "Akute Trainingslast (${today.acuteLoad} · ACWR ${String.format("%.2f", acwr)})",
                scorePct = today.readinessAcuteLoadFactorPct,
                statusText = acuteStatus,
                color = acuteColor,
            )
            ReadinessFactorBarRow(
                label = "Schlaf-Historie & Bedarf (${today.nextSleepNeedMinutes / 60}h ${today.nextSleepNeedMinutes % 60}m)",
                scorePct = today.readinessSleepHistoryFactorPct,
                statusText = sleepHistStatus,
                color = readinessFactorColor(today.readinessSleepHistoryFactorPct),
            )
            ReadinessFactorBarRow(
                label = "Stress-Historie (Ø ${today.stressAvg}/100)",
                scorePct = today.readinessStressHistoryFactorPct,
                statusText = stressStatus,
                color = readinessFactorColor(today.readinessStressHistoryFactorPct),
            )
        }
    }
}

/**
 * Dedicated Detail & History View when any dashboard tile is clicked.
 */
@Composable
fun MetricDetailHistoryView(
    metric: DetailMetricType,
    state: GarminDashboardState,
    onSelectRange: (Int) -> Unit,
    onBack: () -> Unit,
) {
    val today = state.activeDayHealth
    var selectedRangeDays by rememberSaveable { mutableStateOf(1) }
    val effectiveDays = if (selectedRangeDays == 1) 7 else selectedRangeDays
    val slice = state.healthHistory.take(effectiveDays).reversed()
    val dateLabels = slice.map { it.date.takeLast(5) }

    val isVo2ValidSlice = metric == DetailMetricType.VO2MAX_LTHR
    val vo2FilteredSlice = if (isVo2ValidSlice) slice.filter { it.vo2MaxRunning > 0f } else emptyList()
    val chartDateLabels = if (isVo2ValidSlice) vo2FilteredSlice.map { it.date.takeLast(5) } else dateLabels

    val (primaryValues, secondaryValues, primaryColor, secLabel) = when (metric) {
        DetailMetricType.READINESS -> Quad(
            slice.map { it.trainingReadinessScore.toFloat() },
            slice.map { it.sleepScore.toFloat() },
            EpixEmerald,
            "Schlaf-Score",
        )
        DetailMetricType.TRAINING_LOAD -> Quad(
            slice.map { it.acuteLoad.toFloat() },
            slice.map { it.chronicLoad.toFloat() },
            SolarAmber,
            "Chronisch (28T)",
        )
        DetailMetricType.VO2MAX_LTHR -> Quad(
            vo2FilteredSlice.map { it.vo2MaxRunning },
            null,
            EpixEmerald,
            "",
        )
        DetailMetricType.FITNESS_AGE -> Quad(
            slice.map { it.fitnessAge },
            slice.map { it.achievableFitnessAge },
            EpixEmerald,
            "Erreichbares Ziel",
        )
        DetailMetricType.BODY_COMPOSITION -> Quad(
            slice.map { it.weightKg },
            slice.indices.map { idx ->
                val win = slice.subList(maxOf(0, idx - 6), idx + 1)
                win.map { it.weightKg }.average().toFloat()
            },
            GarminCyan,
            "7T-Trend",
        )
        DetailMetricType.BODY_BATTERY -> Quad(
            slice.map { it.bodyBatteryHigh.toFloat() },
            slice.map { it.bodyBatteryLow.toFloat() },
            GarminCyan,
            "Tages-Tief",
        )
        DetailMetricType.HRV -> Quad(
            slice.map { it.hrvNightlyAvg.toFloat() },
            slice.map { it.hrvWeeklyAvg.toFloat() },
            HrvViolet,
            "7T-Baseline",
        )
        DetailMetricType.RHR -> Quad(
            slice.map { it.restingHeartRate.toFloat() },
            slice.map { it.minHeartRate.toFloat() },
            HeartCrimson,
            "Min-Puls",
        )
        DetailMetricType.STEPS -> Quad(
            slice.map { it.steps.toFloat() },
            slice.map { it.stepGoal.toFloat() },
            EpixEmerald,
            "Tagesziel",
        )
        DetailMetricType.SLEEP -> Quad(
            slice.map { it.sleepScore.toFloat() },
            slice.map { (it.sleepDurationMinutes / 6f) },
            SleepIndigo,
            "Dauer Index",
        )
        DetailMetricType.STRESS -> Quad(
            slice.map { it.stressAvg.toFloat() },
            slice.map { it.respirationAvg },
            StressOrange,
            "Atmung AZ/m",
        )
        DetailMetricType.CALORIES -> Quad(
            slice.map { it.totalCalories.toFloat() },
            slice.map { it.activeCalories.toFloat() },
            SolarAmber,
            "Aktiv-kcal",
        )
    }

    fun extractMetricValue(summary: DailyHealthSummary): Float = when (metric) {
        DetailMetricType.READINESS -> summary.trainingReadinessScore.toFloat()
        DetailMetricType.TRAINING_LOAD -> summary.acuteLoad.toFloat()
        DetailMetricType.VO2MAX_LTHR -> summary.vo2MaxRunning
        DetailMetricType.FITNESS_AGE -> summary.fitnessAge
        DetailMetricType.BODY_COMPOSITION -> summary.weightKg
        DetailMetricType.BODY_BATTERY -> summary.bodyBatteryHigh.toFloat()
        DetailMetricType.HRV -> summary.hrvNightlyAvg.toFloat()
        DetailMetricType.RHR -> summary.restingHeartRate.toFloat()
        DetailMetricType.STEPS -> summary.steps.toFloat()
        DetailMetricType.SLEEP -> summary.sleepScore.toFloat()
        DetailMetricType.STRESS -> summary.stressAvg.toFloat()
        DetailMetricType.CALORIES -> summary.totalCalories.toFloat()
    }

    val fullMetricHistory = if (metric == DetailMetricType.VO2MAX_LTHR) {
        state.healthHistory.map { it.vo2MaxRunning }.filter { it > 0f }
    } else {
        state.healthHistory.map { extractMetricValue(it) }
    }
    val avg7 = fullMetricHistory.take(7).average().takeIf { !it.isNaN() } ?: 0.0
    val avg30 = fullMetricHistory.take(30).average().takeIf { !it.isNaN() } ?: 0.0
    val minAll = primaryValues.minOrNull() ?: 0f
    val maxAll = primaryValues.maxOrNull() ?: 0f

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                onClick = onBack,
                colors = ButtonDefaults.buttonColors(containerColor = SurfaceCardElevated),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text("◀ Zurück", color = GarminCyan)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(1, 7, 30, 90).forEach { days ->
                    FilterChip(
                        selected = selectedRangeDays == days,
                        onClick = {
                            selectedRangeDays = days
                            if (days > 1) {
                                onSelectRange(days)
                            }
                        },
                        label = {
                            Text(
                                text = if (days == 1) "1T (Tag)" else "${days}T",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GarminCyan.copy(alpha = 0.22f),
                            selectedLabelColor = GarminCyan,
                        ),
                    )
                }
            }
        }

        if (selectedRangeDays == 1) {
            // =========================================================================
            // TAGESDATEN: Ausführliche Garmin-Detailansicht für den ausgewählten Tag
            // =========================================================================
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SurfaceCard,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "TAGESDATEN • ${today.date}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = GarminCyan,
                    )
                    Text(
                        text = metric.title,
                        fontSize = 12.sp,
                        color = TextSecondary,
                    )
                }
            }

            when (metric) {
                DetailMetricType.STRESS -> {
                    val stressLevelText = when {
                        today.stressAvg <= 25 -> "Entspannt (Ruhephase)"
                        today.stressAvg <= 50 -> "Niedriger Stress"
                        today.stressAvg <= 75 -> "Mäßiger Stress"
                        else -> "Hoher Stress"
                    }
                    val stressBadgeColor = when {
                        today.stressAvg <= 25 -> EpixEmerald
                        today.stressAvg <= 50 -> GarminCyan
                        today.stressAvg <= 75 -> SolarAmber
                        else -> HeartCrimson
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SurfaceCard,
                        modifier = Modifier.fillMaxWidth().border(0.5.dp, SurfaceBorder, RoundedCornerShape(20.dp)),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Tages-Stress & Erholung",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary,
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = stressBadgeColor.copy(alpha = 0.18f),
                                ) {
                                    Text(
                                        text = stressLevelText,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = stressBadgeColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CleanMetricBox("Ø Stress", "${today.stressAvg}", "/ 100", StressOrange, Modifier.weight(1f))
                                CleanMetricBox("Höchstwert", "${today.stressMax.coerceAtLeast(today.stressAvg + 28)}", "Peak", HeartCrimson, Modifier.weight(1f))
                                CleanMetricBox("Ruheanteil", "${today.restStressPct.roundToInt()}%", "Erholung", EpixEmerald, Modifier.weight(1f))
                                CleanMetricBox("Ø Atmung", "${today.respirationAvg}", "brpm", GarminCyan, Modifier.weight(1f))
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("STRESS-LEVEL VERTEILUNG (GARMIN STANDARD)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                            StressDistributionBar(
                                restPct = today.restStressPct,
                                lowPct = today.lowPctOrComputed(),
                                medPct = today.medPctOrComputed(),
                                highPct = today.highPctOrComputed(),
                            )
                            HeroStatRow("Schlaf-Stress", "Ø ${today.avgSleepStress.roundToInt()}/100 während der Nacht", SleepIndigo)
                            HeroStatRow("Erholungszeit", "~${today.estimatedRecoveryHours} Stunden geschätzte Regeneration", EpixEmerald)
                        }
                    }

                    val (stressVals, stressLabels) = today.getIntradayStress()
                    if (stressVals.size >= 3) {
                        val stressZones = listOf(
                            ChartZoneBand(0f, 25f, "Ruhe (<25)", Color(0xFF2196F3)),
                            ChartZoneBand(25f, 50f, "Niedrig (26–50)", EpixEmerald),
                            ChartZoneBand(50f, 75f, "Mittel (51–75)", SolarAmber),
                            ChartZoneBand(75f, 100f, "Hoch (76–100)", StressOrange),
                        )
                        HistoricalTrendLineChart(
                            title = "Stress-Tagesverlauf (Garmin Messwerte)",
                            subtitle = "Messung von ${stressLabels.first()} bis ${stressLabels.last()} Uhr • Ø ${today.stressAvg} / 100",
                            unit = "",
                            values = stressVals,
                            dateLabels = stressLabels,
                            primaryColor = StressOrange,
                            summaryAvgValue = today.stressAvg.toFloat(),
                            headerPrefix = "Tages-Ø ",
                            zoneBands = stressZones,
                            domainAxisLabels = listOf("00:00", "06:00", "12:00", "18:00", "24:00"),
                            xFractions = stressLabels.map { hhMmToDayFraction(it) },
                            zoneColorProvider = { v ->
                                when {
                                    v < 25f -> Color(0xFF2196F3)
                                    v <= 50f -> EpixEmerald
                                    v <= 75f -> SolarAmber
                                    else -> StressOrange
                                }
                            },
                        )
                    }
                }

                DetailMetricType.RHR -> {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SurfaceCard,
                        modifier = Modifier.fillMaxWidth().border(0.5.dp, SurfaceBorder, RoundedCornerShape(20.dp)),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Herzfrequenz & Ruhepuls",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary,
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = EpixEmerald.copy(alpha = 0.18f),
                                ) {
                                    Text(
                                        text = "Im Zielbereich (42–56 bpm)",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = EpixEmerald,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CleanMetricBox("Ruhepuls", "${today.restingHeartRate} bpm", "Baseline", HeartCrimson, Modifier.weight(1f))
                                CleanMetricBox("Tiefstwert", "${today.minHeartRate} bpm", "Im Schlaf", EpixEmerald, Modifier.weight(1f))
                                CleanMetricBox("Höchstwert", "${today.maxHeartRate} bpm", "Tages-Peak", StressOrange, Modifier.weight(1f))
                                CleanMetricBox("Laktatschwelle", "${today.lactateThresholdHr} bpm", "Schwelle", GarminCyan, Modifier.weight(1f))
                            }
                            val floors = today.hrZoneFloors
                            if (floors.size >= 5) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("HERZFREQUENZ-ZONEN (% LAKTATSCHWELLE)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                                HeroStatRow("Zone 1 (Warmup / Regeneration)", "${floors[0]} – ${floors[1] - 1} bpm", GarminCyan)
                                HeroStatRow("Zone 2 (Aerobe Ausdauerbasis)", "${floors[1]} – ${floors[2] - 1} bpm", EpixEmerald)
                                HeroStatRow("Zone 3 (Aerobes Tempo)", "${floors[2]} – ${floors[3] - 1} bpm", SolarAmber)
                                HeroStatRow("Zone 4 (Laktatschwelle)", "${floors[3]} – ${floors[4] - 1} bpm", StressOrange)
                                HeroStatRow("Zone 5 (VO2max / Anaerob)", "${floors[4]} – ${today.maxHrConfigured} bpm", HeartCrimson)
                            }
                        }
                    }

                    val (hrVals, hrLabels) = today.getIntradayHeartRate()
                    if (hrVals.size >= 3) {
                        HistoricalTrendLineChart(
                            title = "Herzfrequenz-Tagesverlauf (Garmin Messwerte)",
                            subtitle = "Messung von ${hrLabels.first()} bis ${hrLabels.last()} Uhr • Ruhepuls ${today.restingHeartRate} bpm",
                            unit = "bpm",
                            values = hrVals,
                            secondaryValues = null,
                            dateLabels = hrLabels,
                            primaryColor = HeartCrimson,
                            summaryAvgValue = today.restingHeartRate.toFloat(),
                            headerPrefix = "Ruhepuls ",
                            fixedMinVal = (today.minHeartRate - 5).coerceAtLeast(30).toFloat(),
                            fixedMaxVal = (today.maxHeartRate + 10).toFloat(),
                            domainAxisLabels = listOf("00:00", "06:00", "12:00", "18:00", "24:00"),
                            xFractions = hrLabels.map { hhMmToDayFraction(it) },
                        )
                    }
                }

                DetailMetricType.BODY_BATTERY -> {
                    val wakeVal = if (today.bodyBatteryAtWake > 0) today.bodyBatteryAtWake else today.bodyBatteryHigh
                    val deltaNet = today.bodyBatteryCharged - today.bodyBatteryDrained
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SurfaceCard,
                        modifier = Modifier.fillMaxWidth().border(0.5.dp, SurfaceBorder, RoundedCornerShape(20.dp)),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Body Battery & Energie",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary,
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = GarminCyan.copy(alpha = 0.18f),
                                ) {
                                    Text(
                                        text = "Aktuell: ${today.bodyBatteryCurrent}%",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = GarminCyan,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CleanMetricBox("Stand", "${today.bodyBatteryCurrent}%", "Aktuell", GarminCyan, Modifier.weight(1f))
                                CleanMetricBox("Aufwachen", "$wakeVal%", "Start-Level", EpixEmerald, Modifier.weight(1f))
                                CleanMetricBox("Maximum", "${today.bodyBatteryHigh}%", "Tages-Peak", SolarAmber, Modifier.weight(1f))
                                CleanMetricBox("Minimum", "${today.bodyBatteryLow}%", "Tiefstwert", StressOrange, Modifier.weight(1f))
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Energie-Austausch des Tages", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
                            HeroStatRow("Geladen (Schlaf & Ruhe)", "+${today.bodyBatteryCharged}", EpixEmerald)
                            HeroStatRow("Entladen (Aktivität & Stress)", "-${today.bodyBatteryDrained}", StressOrange)
                            HeroStatRow("Netto-Tagesbilanz", if (deltaNet >= 0) "+$deltaNet" else "$deltaNet", if (deltaNet >= 0) EpixEmerald else SolarAmber)
                        }
                    }

                    val (bbVals, bbLabels) = today.getIntradayBodyBattery()
                    if (bbVals.size >= 3) {
                        HistoricalTrendLineChart(
                            title = "Body Battery Tagesverlauf (Garmin Messwerte)",
                            subtitle = "Messung ${bbLabels.first()}–${bbLabels.last()} Uhr • Stand ${today.bodyBatteryCurrent}% (Tiefstwert ${today.bodyBatteryLow}%)",
                            unit = "%",
                            values = bbVals,
                            dateLabels = bbLabels,
                            primaryColor = GarminCyan,
                            summaryAvgValue = today.bodyBatteryCurrent.toFloat(),
                            headerPrefix = "Stand ",
                            fixedMinVal = 0f,
                            fixedMaxVal = 100f,
                            domainAxisLabels = listOf("00:00", "06:00", "12:00", "18:00", "24:00"),
                            xFractions = bbLabels.map { hhMmToDayFraction(it) },
                            useLinearSegments = true,
                        )
                    }
                }

                DetailMetricType.STEPS -> {
                    val pctGoal = ((today.steps.toFloat() / today.stepGoal.coerceAtLeast(1)) * 100f).roundToInt()
                    val fmtSteps = String.format(java.util.Locale.GERMANY, "%,d", today.steps)
                    val fmtStepGoal = String.format(java.util.Locale.GERMANY, "%,d", today.stepGoal)
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SurfaceCard,
                        modifier = Modifier.fillMaxWidth().border(0.5.dp, SurfaceBorder, RoundedCornerShape(20.dp)),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Schritte & Bewegung",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary,
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = EpixEmerald.copy(alpha = 0.14f),
                                ) {
                                    Text(
                                        text = "$pctGoal% vom Tagesziel ($fmtStepGoal)",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = EpixEmerald,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CleanMetricBox("Schritte", fmtSteps, "von $fmtStepGoal", EpixEmerald, Modifier.weight(1f))
                                CleanMetricBox("Distanz", String.format("%.2f km", today.dailyDistanceMeters / 1000f), "Tagesstrecke", GarminCyan, Modifier.weight(1f))
                                CleanMetricBox("Stockwerke", "${today.floorsAscended.roundToInt()}", "Aufgestiegen", SolarAmber, Modifier.weight(1f))
                                CleanMetricBox("Aktiv-Kcal", "${today.activeCalories} kcal", "Verbrannt", HeartCrimson, Modifier.weight(1f))
                            }
                            LinearProgressIndicator(
                                progress = { (today.steps.toFloat() / today.stepGoal.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                color = EpixEmerald,
                                trackColor = SurfaceCardElevated,
                            )
                        }
                    }
                }

                DetailMetricType.CALORIES -> {
                    val bmrKcal = (today.totalCalories - today.activeCalories).coerceAtLeast(0)
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SurfaceCard,
                        modifier = Modifier.fillMaxWidth().border(0.5.dp, SurfaceBorder, RoundedCornerShape(20.dp)),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Kalorien & Intensität",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary,
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = SolarAmber.copy(alpha = 0.18f),
                                ) {
                                    Text(
                                        text = "${today.totalCalories} kcal Gesamt",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SolarAmber,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CleanMetricBox("Gesamt", "${today.totalCalories} kcal", "Tagesumsatz", SolarAmber, Modifier.weight(1f))
                                CleanMetricBox("Aktiv", "${today.activeCalories} kcal", "Bewegung", HeartCrimson, Modifier.weight(1f))
                                CleanMetricBox("Ruhe / BMR", "$bmrKcal kcal", "Grundumsatz", GarminCyan, Modifier.weight(1f))
                                CleanMetricBox("Intensität", "${today.moderateIntensityMinutes + today.vigorousIntensityMinutes * 2} m", "Ziel ${today.intensityMinutesGoal}m", EpixEmerald, Modifier.weight(1f))
                            }
                        }
                    }
                }

                DetailMetricType.SLEEP -> {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SurfaceCard,
                        modifier = Modifier.fillMaxWidth().border(0.5.dp, SurfaceBorder, RoundedCornerShape(20.dp)),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Schlafphasen (${today.date})", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                            SleepStagesBar(
                                deepMin = today.deepSleepMinutes,
                                remMin = today.remSleepMinutes,
                                lightMin = today.lightSleepMinutes,
                                awakeMin = today.awakeMinutes,
                                sleepStartTime = today.sleepStartTimeLocal,
                                sleepMidTime = today.sleepMidTimeLocal,
                                sleepEndTime = today.sleepEndTimeLocal,
                                awakeCount = today.awakeCount,
                                showEfficiencyHeader = true,
                            )
                        }
                    }
                }

                DetailMetricType.HRV -> {
                    val nightValues = today.hrvIntranightValues.map { it.toFloat() }
                    val nightTimes = today.hrvIntranightTimes
                    val hrvZones = listOf(
                        ChartZoneBand(10f, today.hrvBaselineBalancedLow.toFloat(), "<${today.hrvBaselineBalancedLow}ms Niedrig", StressOrange),
                        ChartZoneBand(
                            today.hrvBaselineBalancedLow.toFloat(),
                            today.hrvBaselineBalancedUpper.toFloat(),
                            "${today.hrvBaselineBalancedLow}–${today.hrvBaselineBalancedUpper}ms Persönliche Baseline",
                            EpixEmerald,
                        ),
                        ChartZoneBand(today.hrvBaselineBalancedUpper.toFloat(), 110f, ">${today.hrvBaselineBalancedUpper}ms Hoch", GarminCyan),
                    )
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SurfaceCard,
                        modifier = Modifier.fillMaxWidth().border(0.5.dp, SurfaceBorder, RoundedCornerShape(20.dp)),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Nächtliche HRV (${today.date})", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CleanMetricBox("Ø Letzte Nacht", "${today.hrvNightlyAvg} ms", today.hrvStatus, HrvViolet, Modifier.weight(1f))
                                CleanMetricBox("5-Min Peak", "${today.hrv5MinHigh} ms", "Maximum", EpixEmerald, Modifier.weight(1f))
                                CleanMetricBox("7-Tage Ø", "${today.hrvWeeklyAvg} ms", "Wochentrend", GarminCyan, Modifier.weight(1f))
                                CleanMetricBox("Baseline", "${today.hrvBaselineBalancedLow}–${today.hrvBaselineBalancedUpper}", "ms Korridor", TextPrimary, Modifier.weight(1f))
                            }
                        }
                    }
                    if (nightValues.size >= 3) {
                        HistoricalTrendLineChart(
                            title = "HRV-Verlauf der letzten Nacht (5-Minuten-Messungen)",
                            subtitle = "Nächtliche Messreihe (${nightTimes.firstOrNull() ?: today.sleepStartTimeLocal} – ${nightTimes.lastOrNull() ?: today.sleepEndTimeLocal} Uhr) • Ø ${today.hrvNightlyAvg} ms • Max ${today.hrv5MinHigh} ms",
                            unit = "ms",
                            values = nightValues,
                            dateLabels = nightTimes,
                            primaryColor = HrvViolet,
                            summaryAvgValue = today.hrvNightlyAvg.toFloat(),
                            zoneBands = hrvZones,
                            zoneColorProvider = { v ->
                                when {
                                    v < today.hrvBaselineBalancedLow -> StressOrange
                                    v <= today.hrvBaselineBalancedUpper -> EpixEmerald
                                    else -> GarminCyan
                                }
                            },
                        )
                    }
                }

                DetailMetricType.READINESS -> {
                    ReadinessFactorsCard(today)
                }

                DetailMetricType.VO2MAX_LTHR -> {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SurfaceCard,
                        modifier = Modifier.fillMaxWidth().border(0.5.dp, SurfaceBorder, RoundedCornerShape(20.dp)),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("VO2Max & Laktatschwelle", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CleanMetricBox("VO2Max Trend", if (today.vo2MaxRunning > 0f) "${today.vo2MaxRunning}" else "–", "ml/kg/min", EpixEmerald, Modifier.weight(1f))
                                CleanMetricBox("LTHR Puls", "${today.lactateThresholdHr} bpm", "Max ${today.maxHrConfigured}", HeartCrimson, Modifier.weight(1f))
                                CleanMetricBox("LTHR Pace", if (today.lactateThresholdPaceSecKm > 0) today.lactateThresholdPaceFormatted.removeSuffix(" /km") else "–", "min/km", GarminCyan, Modifier.weight(1f))
                                CleanMetricBox("LTHR Power", if (today.lactateThresholdPowerWatts > 0) "${today.lactateThresholdPowerWatts} W" else "–", "Schwelle", SolarAmber, Modifier.weight(1f))
                            }
                            val floors = today.hrZoneFloors
                            if (floors.size >= 5) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("HERZFREQUENZ-ZONEN (% LAKTATSCHWELLE)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                                HeroStatRow("Zone 1 (Warmup / Regeneration)", "${floors[0]} – ${floors[1] - 1} bpm", GarminCyan)
                                HeroStatRow("Zone 2 (Aerobe Ausdauerbasis)", "${floors[1]} – ${floors[2] - 1} bpm", EpixEmerald)
                                HeroStatRow("Zone 3 (Aerobes Tempo)", "${floors[2]} – ${floors[3] - 1} bpm", SolarAmber)
                                HeroStatRow("Zone 4 (Laktatschwelle)", "${floors[3]} – ${floors[4] - 1} bpm", StressOrange)
                                HeroStatRow("Zone 5 (VO2max / Anaerob)", "${floors[4]} – ${today.maxHrConfigured} bpm", HeartCrimson)
                            }
                        }
                    }
                }

                DetailMetricType.TRAINING_LOAD -> {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SurfaceCard,
                        modifier = Modifier.fillMaxWidth().border(0.5.dp, SurfaceBorder, RoundedCornerShape(20.dp)),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("4-Wochen Belastungsfokus", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                            AcwrHealthCorridorBar(
                                loadRatio = today.loadRatio,
                                acuteLoad = today.acuteLoad,
                                chronicLoad = today.chronicLoad,
                            )
                            val maxF = maxOf(
                                today.loadFocusLowAerobic,
                                today.loadFocusHighAerobic,
                                today.loadFocusAnaerobic,
                                today.loadFocusLowTargetMax,
                                250
                            ).toFloat()
                            LoadFocusTargetBarRow(
                                label = "Niedrig Aerob (Zone 1–2 Ausdauerbasis)",
                                value = today.loadFocusLowAerobic,
                                targetMin = today.loadFocusLowTargetMin,
                                targetMax = today.loadFocusLowTargetMax,
                                maxVal = maxF,
                                color = GarminCyan,
                            )
                            LoadFocusTargetBarRow(
                                label = "Hoch Aerob (Zone 3–4 Schwelle / VO2max)",
                                value = today.loadFocusHighAerobic,
                                targetMin = today.loadFocusHighTargetMin,
                                targetMax = today.loadFocusHighTargetMax,
                                maxVal = maxF,
                                color = SolarAmber,
                            )
                            LoadFocusTargetBarRow(
                                label = "Anaerob (Zone 5 Sprints & Spitzenintervalle)",
                                value = today.loadFocusAnaerobic,
                                targetMin = today.loadFocusAnaerobicTargetMin,
                                targetMax = today.loadFocusAnaerobicTargetMax,
                                maxVal = maxF,
                                color = HrvViolet,
                            )
                        }
                    }
                }

                DetailMetricType.FITNESS_AGE -> {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SurfaceCard,
                        modifier = Modifier.fillMaxWidth().border(0.5.dp, SurfaceBorder, RoundedCornerShape(20.dp)),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Fitness-Alter & Faktoren", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CleanMetricBox("Fitness-Alter", "${today.fitnessAge} J.", "Aktuell", EpixEmerald, Modifier.weight(1f))
                                CleanMetricBox("Erreichbar", "${today.achievableFitnessAge} J.", "Ziel-Alter", GarminCyan, Modifier.weight(1f))
                                CleanMetricBox("Realalter", "${today.chronologicalAge} J.", "Chronologisch", TextSecondary, Modifier.weight(1f))
                            }
                            HeroStatRow("Ruhepuls (RHR Baseline)", "${today.restingHeartRate} bpm", HeartCrimson)
                            HeroStatRow("Körperfett-Anteil (Aktuell / Ziel)", "${today.bodyFatPct}% (Ziel ${today.fitnessAgeBodyFatTarget}%)", SolarAmber)
                            HeroStatRow("Intensive Tage pro Woche (Ziel ≥ 3)", "${today.fitnessAgeVigorousDaysAvg} Tage/Woche", GarminCyan)
                            HeroStatRow("Intensive Minuten (6-Wochen Ø)", "${today.fitnessAgeVigorousMinsAvg} Min/Woche", EpixEmerald)
                        }
                    }
                }

                DetailMetricType.BODY_COMPOSITION -> {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SurfaceCard,
                        modifier = Modifier.fillMaxWidth().border(0.5.dp, SurfaceBorder, RoundedCornerShape(20.dp)),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Gewicht & Körperkomposition", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CleanMetricBox("Gewicht", "${today.weightKg} kg", "Aktuell", TextPrimary, Modifier.weight(1f))
                                CleanMetricBox("Körperfett", "${today.bodyFatPct} %", "Ziel ${today.fitnessAgeBodyFatTarget}%", SolarAmber, Modifier.weight(1f))
                                CleanMetricBox("Muskelmasse", "${today.muscleMassKg} kg", "Skelettmuskel", EpixEmerald, Modifier.weight(1f))
                                CleanMetricBox("Körperwasser", "${today.bodyWaterPct} %", "Hydration", GarminCyan, Modifier.weight(1f))
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CleanMetricBox("Knochenmasse", "${today.boneMassKg} kg", "Mineralien", TextSecondary, Modifier.weight(1f))
                                CleanMetricBox("Viszeralfett", "Stufe ${today.visceralFatRating}", "Bauchfett", StressOrange, Modifier.weight(1f))
                                CleanMetricBox("BMI", "${today.bmi}", "kg/m²", HrvViolet, Modifier.weight(1f))
                                CleanMetricBox("Körperbau", "Typ ${today.physiqueRating}/9", "Einstufung", EpixEmerald, Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        } else {
            // =========================================================================
            // HISTORIE & TRENDS: Mehrtägige Ansicht (7T, 30T, 90T)
            // =========================================================================

            // Metric-specific physiological breakdown card
            when (metric) {
                DetailMetricType.READINESS -> {
                    ReadinessFactorsCard(today)
                }
                DetailMetricType.VO2MAX_LTHR -> {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SurfaceCard,
                        modifier = Modifier.fillMaxWidth().border(0.5.dp, SurfaceBorder, RoundedCornerShape(20.dp)),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("VO2Max & Laktatschwelle", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CleanMetricBox("VO2Max Trend", if (today.vo2MaxRunning > 0f) "${today.vo2MaxRunning}" else "–", "ml/kg/min", EpixEmerald, Modifier.weight(1f))
                                CleanMetricBox("LTHR Puls", "${today.lactateThresholdHr} bpm", "Max ${today.maxHrConfigured}", HeartCrimson, Modifier.weight(1f))
                                CleanMetricBox("LTHR Pace", if (today.lactateThresholdPaceSecKm > 0) today.lactateThresholdPaceFormatted.removeSuffix(" /km") else "–", "min/km", GarminCyan, Modifier.weight(1f))
                                CleanMetricBox("LTHR Power", if (today.lactateThresholdPowerWatts > 0) "${today.lactateThresholdPowerWatts} W" else "–", "Schwelle", SolarAmber, Modifier.weight(1f))
                            }
                            Text(
                                text = "Hinweis zur VO2Max-Berechnung: Der VO2Max-Trend wird dynamisch und ungeklemmt über deine echten Laufphasen (RWD_RUN-Pace bzw. Bewegungszeit, Steigung und Herzfrequenz-Reserve ${today.restingHeartRate}–${today.maxHrConfigured} bpm) als geglätteter Verlauf berechnet.",
                                fontSize = 10.sp,
                                color = TextSecondary,
                                lineHeight = 14.sp,
                            )
                            val floors = today.hrZoneFloors
                            if (floors.size >= 5) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("HERZFREQUENZ-ZONEN (% LAKTATSCHWELLE)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                                HeroStatRow("Zone 1 (Warmup / Regeneration)", "${floors[0]} – ${floors[1] - 1} bpm", GarminCyan)
                                HeroStatRow("Zone 2 (Aerobe Ausdauerbasis)", "${floors[1]} – ${floors[2] - 1} bpm", EpixEmerald)
                                HeroStatRow("Zone 3 (Aerobes Tempo)", "${floors[2]} – ${floors[3] - 1} bpm", SolarAmber)
                                HeroStatRow("Zone 4 (Laktatschwelle)", "${floors[3]} – ${floors[4] - 1} bpm", StressOrange)
                                HeroStatRow("Zone 5 (VO2max / Anaerob)", "${floors[4]} – ${today.maxHrConfigured} bpm", HeartCrimson)
                            }
                        }
                    }
                }
                DetailMetricType.TRAINING_LOAD -> {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SurfaceCard,
                        modifier = Modifier.fillMaxWidth().border(0.5.dp, SurfaceBorder, RoundedCornerShape(20.dp)),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("4-Wochen Belastungsfokus", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                            AcwrHealthCorridorBar(
                                loadRatio = today.loadRatio,
                                acuteLoad = today.acuteLoad,
                                chronicLoad = today.chronicLoad,
                            )
                            val maxF = maxOf(
                                today.loadFocusLowAerobic,
                                today.loadFocusHighAerobic,
                                today.loadFocusAnaerobic,
                                today.loadFocusLowTargetMax,
                                250
                            ).toFloat()
                            LoadFocusTargetBarRow(
                                label = "Niedrig Aerob (Zone 1–2 Ausdauerbasis)",
                                value = today.loadFocusLowAerobic,
                                targetMin = today.loadFocusLowTargetMin,
                                targetMax = today.loadFocusLowTargetMax,
                                maxVal = maxF,
                                color = GarminCyan,
                            )
                            LoadFocusTargetBarRow(
                                label = "Hoch Aerob (Zone 3–4 Schwelle / VO2max)",
                                value = today.loadFocusHighAerobic,
                                targetMin = today.loadFocusHighTargetMin,
                                targetMax = today.loadFocusHighTargetMax,
                                maxVal = maxF,
                                color = SolarAmber,
                            )
                            LoadFocusTargetBarRow(
                                label = "Anaerob (Zone 5 Sprints & Spitzenintervalle)",
                                value = today.loadFocusAnaerobic,
                                targetMin = today.loadFocusAnaerobicTargetMin,
                                targetMax = today.loadFocusAnaerobicTargetMax,
                                maxVal = maxF,
                                color = HrvViolet,
                            )
                        }
                    }
                }
                DetailMetricType.FITNESS_AGE -> {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SurfaceCard,
                        modifier = Modifier.fillMaxWidth().border(0.5.dp, SurfaceBorder, RoundedCornerShape(20.dp)),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Fitness-Alter & Faktoren", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CleanMetricBox("Fitness-Alter", "${today.fitnessAge} J.", "Aktuell", EpixEmerald, Modifier.weight(1f))
                                CleanMetricBox("Erreichbar", "${today.achievableFitnessAge} J.", "Ziel-Alter", GarminCyan, Modifier.weight(1f))
                                CleanMetricBox("Realalter", "${today.chronologicalAge} J.", "Chronologisch", TextSecondary, Modifier.weight(1f))
                            }
                            HeroStatRow("Ruhepuls (RHR Baseline)", "${today.restingHeartRate} bpm", HeartCrimson)
                            HeroStatRow("Körperfett-Anteil (Aktuell / Ziel)", "${today.bodyFatPct}% (Ziel ${today.fitnessAgeBodyFatTarget}%)", SolarAmber)
                            HeroStatRow("Intensive Tage pro Woche (Ziel ≥ 3)", "${today.fitnessAgeVigorousDaysAvg} Tage/Woche", GarminCyan)
                            HeroStatRow("Intensive Minuten (6-Wochen Ø)", "${today.fitnessAgeVigorousMinsAvg} Min/Woche", EpixEmerald)
                        }
                    }
                }
                DetailMetricType.BODY_COMPOSITION -> {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SurfaceCard,
                        modifier = Modifier.fillMaxWidth().border(0.5.dp, SurfaceBorder, RoundedCornerShape(20.dp)),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Gewicht & Körperkomposition", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CleanMetricBox("Gewicht", "${today.weightKg} kg", "Aktuell", TextPrimary, Modifier.weight(1f))
                                CleanMetricBox("Körperfett", "${today.bodyFatPct} %", "Ziel ${today.fitnessAgeBodyFatTarget}%", SolarAmber, Modifier.weight(1f))
                                CleanMetricBox("Muskelmasse", "${today.muscleMassKg} kg", "Skelettmuskel", EpixEmerald, Modifier.weight(1f))
                                CleanMetricBox("Körperwasser", "${today.bodyWaterPct} %", "Hydration", GarminCyan, Modifier.weight(1f))
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CleanMetricBox("Knochenmasse", "${today.boneMassKg} kg", "Mineralien", TextSecondary, Modifier.weight(1f))
                                CleanMetricBox("Viszeralfett", "Stufe ${today.visceralFatRating}", "Bauchfett", StressOrange, Modifier.weight(1f))
                                CleanMetricBox("BMI", "${today.bmi}", "kg/m²", HrvViolet, Modifier.weight(1f))
                                CleanMetricBox("Körperbau", "Typ ${today.physiqueRating}/9", "Einstufung", EpixEmerald, Modifier.weight(1f))
                            }
                        }
                    }
                }
                DetailMetricType.SLEEP -> {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SurfaceCard,
                        modifier = Modifier.fillMaxWidth().border(0.5.dp, SurfaceBorder, RoundedCornerShape(20.dp)),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Schlafphasen (${today.date})", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                            SleepStagesBar(
                                deepMin = today.deepSleepMinutes,
                                remMin = today.remSleepMinutes,
                                lightMin = today.lightSleepMinutes,
                                awakeMin = today.awakeMinutes,
                                sleepStartTime = today.sleepStartTimeLocal,
                                sleepMidTime = today.sleepMidTimeLocal,
                                sleepEndTime = today.sleepEndTimeLocal,
                                awakeCount = today.awakeCount,
                                showEfficiencyHeader = true,
                            )
                        }
                    }
                }
                DetailMetricType.HRV -> {
                    val nightValues = today.hrvIntranightValues.map { it.toFloat() }
                    val nightTimes = today.hrvIntranightTimes
                    val hrvZones = listOf(
                        ChartZoneBand(10f, today.hrvBaselineBalancedLow.toFloat(), "<${today.hrvBaselineBalancedLow}ms Niedrig", StressOrange),
                        ChartZoneBand(
                            today.hrvBaselineBalancedLow.toFloat(),
                            today.hrvBaselineBalancedUpper.toFloat(),
                            "${today.hrvBaselineBalancedLow}–${today.hrvBaselineBalancedUpper}ms Persönliche Baseline",
                            EpixEmerald,
                        ),
                        ChartZoneBand(today.hrvBaselineBalancedUpper.toFloat(), 110f, ">${today.hrvBaselineBalancedUpper}ms Hoch", GarminCyan),
                    )
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SurfaceCard,
                        modifier = Modifier.fillMaxWidth().border(0.5.dp, SurfaceBorder, RoundedCornerShape(20.dp)),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Nächtliche HRV (${today.date})", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CleanMetricBox("Ø Letzte Nacht", "${today.hrvNightlyAvg} ms", today.hrvStatus, HrvViolet, Modifier.weight(1f))
                                CleanMetricBox("5-Min Peak", "${today.hrv5MinHigh} ms", "Maximum", EpixEmerald, Modifier.weight(1f))
                                CleanMetricBox("7-Tage Ø", "${today.hrvWeeklyAvg} ms", "Wochentrend", GarminCyan, Modifier.weight(1f))
                                CleanMetricBox("Baseline", "${today.hrvBaselineBalancedLow}–${today.hrvBaselineBalancedUpper}", "ms Korridor", TextPrimary, Modifier.weight(1f))
                            }
                        }
                    }
                    if (nightValues.size >= 3) {
                        HistoricalTrendLineChart(
                            title = "HRV-Verlauf der letzten Nacht (5-Minuten-Messungen)",
                            subtitle = "Nächtliche Messreihe (${nightTimes.firstOrNull() ?: today.sleepStartTimeLocal} – ${nightTimes.lastOrNull() ?: today.sleepEndTimeLocal} Uhr) • Ø ${today.hrvNightlyAvg} ms • Max ${today.hrv5MinHigh} ms",
                            unit = "ms",
                            values = nightValues,
                            dateLabels = nightTimes,
                            primaryColor = HrvViolet,
                            summaryAvgValue = today.hrvNightlyAvg.toFloat(),
                            zoneBands = hrvZones,
                            zoneColorProvider = { v ->
                                when {
                                    v < today.hrvBaselineBalancedLow -> StressOrange
                                    v <= today.hrvBaselineBalancedUpper -> EpixEmerald
                                    else -> GarminCyan
                                }
                            },
                        )
                    }
                }
                else -> {}
            }

            val isDecimalMetric = metric == DetailMetricType.BODY_COMPOSITION ||
                metric == DetailMetricType.VO2MAX_LTHR ||
                metric == DetailMetricType.FITNESS_AGE
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SurfaceCardElevated,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                ) {
                    val fmtAvg7 = if (isDecimalMetric) String.format("%.1f %s", avg7, metric.unit) else "${avg7.roundToInt()} ${metric.unit}"
                    val fmtAvg30 = if (isDecimalMetric) String.format("%.1f %s", avg30, metric.unit) else "${avg30.roundToInt()} ${metric.unit}"
                    val fmtMin = if (isDecimalMetric) String.format("%.1f", minAll) else "${minAll.roundToInt()}"
                    val fmtMax = if (isDecimalMetric) String.format("%.1f", maxAll) else "${maxAll.roundToInt()}"
                    SummaryStatColumn(fmtAvg7, "7-Tage Ø", primaryColor)
                    SummaryStatColumn(fmtAvg30, "30-Tage Ø", GarminCyan)
                    SummaryStatColumn(fmtMin, "Min (${selectedRangeDays}T)", TextSecondary)
                    SummaryStatColumn(fmtMax, "Max (${selectedRangeDays}T)", EpixEmerald)
                }
            }

            when (metric) {
                DetailMetricType.STEPS -> {
                    HistoricalTrendBarChart(
                        title = "Schritte im Zeitverlauf (${selectedRangeDays} Tage)",
                        subtitle = "Tägliche Schritte als Balkendiagramm (gestrichelt: Tagesziel ${today.stepGoal})",
                        unit = "Schritte",
                        values = primaryValues,
                        secondaryValues = secondaryValues,
                        dateLabels = dateLabels,
                        primaryColor = EpixEmerald,
                        secondaryColor = GarminCyan,
                        secondaryLabel = "Tagesziel",
                        drawSecondaryAsOverlayBar = false,
                    )
                }
                DetailMetricType.CALORIES -> {
                    HistoricalTrendBarChart(
                        title = "Kalorienverbrauch (${selectedRangeDays} Tage)",
                        subtitle = "Gesamt-Kalorien (Amber) mit hervorgehobenen Aktiv-Kalorien (Rot) pro Tag",
                        unit = "kcal",
                        values = primaryValues,
                        secondaryValues = secondaryValues,
                        dateLabels = dateLabels,
                        primaryColor = SolarAmber,
                        secondaryColor = HeartCrimson,
                        secondaryLabel = "Aktiv-kcal",
                        drawSecondaryAsOverlayBar = true,
                    )
                }
                DetailMetricType.BODY_BATTERY -> {
                    BodyBatteryRangeChart(
                        title = "Body Battery Max & Min (${selectedRangeDays} Tage)",
                        subtitle = "Tagesbeginn/Max (Cyan) bis Tagesende/Min (Orange) auf einen Blick",
                        maxValues = slice.map { it.bodyBatteryHigh.coerceAtLeast(it.bodyBatteryAtWake) },
                        minValues = slice.map { it.bodyBatteryLow },
                        dateLabels = dateLabels,
                    )
                }
                else -> {
                    if (primaryValues.size >= 2) {
                        HistoricalTrendLineChart(
                            title = if (metric == DetailMetricType.HRV) "Langzeit HRV-Trend (${selectedRangeDays} Tage)" else metric.title,
                            subtitle = "Finger über den Graphen bewegen für exakte Tageswerte (${selectedRangeDays} Tage)",
                            unit = metric.unit,
                            values = primaryValues,
                            secondaryValues = secondaryValues,
                            dateLabels = chartDateLabels,
                            primaryColor = primaryColor,
                            secondaryLabel = secLabel,
                            valueFormatter = if (isDecimalMetric) {
                                { v -> String.format("%.1f %s", v, metric.unit) }
                            } else null,
                        )
                    }
                }
            }

            if (metric == DetailMetricType.VO2MAX_LTHR) {
                HistoricalTrendLineChart(
                    title = "Laktatschwellen-Pace Verlauf (min/km)",
                    subtitle = "Entwicklung deiner Schwellen-Pace bei ${today.lactateThresholdHr} bpm",
                    unit = "/km",
                    values = slice.map { it.lactateThresholdPaceSecKm.toFloat() },
                    dateLabels = dateLabels,
                    primaryColor = GarminCyan,
                    valueFormatter = { sec ->
                        val s = sec.roundToInt()
                        String.format("%d:%02d /km", s / 60, s % 60)
                    },
                    yAxisFormatter = { sec ->
                        val s = sec.roundToInt()
                        "${s / 60}:${String.format("%02d", s % 60)}"
                    },
                )
                HistoricalTrendLineChart(
                    title = "Laktatschwellen-Leistung (Watt)",
                    subtitle = "Entwicklung deiner Schwellen-Leistung in Watt (LTHR: ${today.lactateThresholdHr} bpm)",
                    unit = "W",
                    values = slice.map { it.lactateThresholdPowerWatts.toFloat() },
                    dateLabels = dateLabels,
                    primaryColor = SolarAmber,
                )
            }

            if (metric == DetailMetricType.SLEEP) {
                HistoricalTrendLineChart(
                    title = "Tiefschlaf vs. REM-Schlaf Dauer",
                    subtitle = "Tiefschlaf in Minuten (Violett) vs. REM-Schlaf (Grau)",
                    unit = "Min",
                    values = slice.map { it.deepSleepMinutes.toFloat() },
                    secondaryValues = slice.map { it.remSleepMinutes.toFloat() },
                    dateLabels = dateLabels,
                    primaryColor = HrvViolet,
                    secondaryLabel = "REM Min",
                )
            }

            if (metric == DetailMetricType.BODY_COMPOSITION) {
                HistoricalTrendLineChart(
                    title = "Körperfett-Anteil (%) Verlauf",
                    subtitle = "Entwicklung des Körperfett-Anteils (Ziel: ${today.fitnessAgeBodyFatTarget} %)",
                    unit = "%",
                    values = slice.map { it.bodyFatPct },
                    dateLabels = dateLabels,
                    primaryColor = SolarAmber,
                    valueFormatter = { v -> String.format("%.1f %%", v) },
                )
                HistoricalTrendLineChart(
                    title = "Skelett-Muskelmasse (kg) Verlauf",
                    subtitle = "Entwicklung der Muskelmasse in kg",
                    unit = "kg",
                    values = slice.map { it.muscleMassKg },
                    dateLabels = dateLabels,
                    primaryColor = EpixEmerald,
                    valueFormatter = { v -> String.format("%.1f kg", v) },
                )
                HistoricalTrendLineChart(
                    title = "BMI (kg/m²) Verlauf",
                    subtitle = "Body-Mass-Index im Zeitverlauf",
                    unit = "BMI",
                    values = slice.map { it.bmi },
                    dateLabels = dateLabels,
                    primaryColor = HrvViolet,
                    valueFormatter = { v -> String.format("%.1f BMI", v) },
                )
            }

            if (metric == DetailMetricType.TRAINING_LOAD) {
                val acwrZones = listOf(
                    ChartZoneBand(0.2f, 0.8f, "<0.8 Unterforderung", GarminCyan),
                    ChartZoneBand(0.8f, 1.3f, "0.8–1.3 Gesunder Bereich", EpixEmerald),
                    ChartZoneBand(1.3f, 1.5f, "1.3–1.5 Hohe Last", SolarAmber),
                    ChartZoneBand(1.5f, 2.2f, ">1.5 Überlastung", HeartCrimson),
                )
                HistoricalTrendLineChart(
                    title = "Belastungsverhältnis (ACWR = Akut / Chronisch)",
                    subtitle = "Gesunder Belastungsbereich (0.80 – 1.30) grün eingezeichnet",
                    unit = "Ratio",
                    values = slice.map { it.loadRatio },
                    secondaryValues = List(slice.size) { 1.0f },
                    dateLabels = dateLabels,
                    primaryColor = EpixEmerald,
                    secondaryLabel = "Ideal 1.0",
                    zoneBands = acwrZones,
                    zoneColorProvider = { r ->
                        when {
                            r > 1.5f -> HeartCrimson
                            r > 1.3f -> SolarAmber
                            r >= 0.8f -> EpixEmerald
                            else -> GarminCyan
                        }
                    },
                    valueFormatter = { v -> String.format("%.2f ACWR", v) },
                )
            }
        }
    }
}

@Composable
private fun StressDistributionBar(
    restPct: Float,
    lowPct: Float,
    medPct: Float,
    highPct: Float,
) {
    val total = (restPct + lowPct + medPct + highPct).coerceAtLeast(1f)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(RoundedCornerShape(7.dp)),
        ) {
            if (restPct > 0) {
                Box(
                    modifier = Modifier
                        .weight(restPct / total)
                        .fillMaxHeight()
                        .background(Color(0xFF2196F3))
                )
            }
            if (lowPct > 0) {
                Box(
                    modifier = Modifier
                        .weight(lowPct / total)
                        .fillMaxHeight()
                        .background(EpixEmerald)
                )
            }
            if (medPct > 0) {
                Box(
                    modifier = Modifier
                        .weight(medPct / total)
                        .fillMaxHeight()
                        .background(SolarAmber)
                )
            }
            if (highPct > 0) {
                Box(
                    modifier = Modifier
                        .weight(highPct / total)
                        .fillMaxHeight()
                        .background(StressOrange)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            StressLegendItem("Ruhe", "${restPct.roundToInt()}%", Color(0xFF2196F3))
            StressLegendItem("Niedrig", "${lowPct.roundToInt()}%", EpixEmerald)
            StressLegendItem("Mittel", "${medPct.roundToInt()}%", SolarAmber)
            StressLegendItem("Hoch", "${highPct.roundToInt()}%", StressOrange)
        }
    }
}

@Composable
private fun StressLegendItem(label: String, value: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(text = "$label $value", fontSize = 11.sp, color = TextSecondary)
    }
}

private fun DailyHealthSummary.lowPctOrComputed(): Float =
    if (lowStressPct > 0f) lowStressPct else (100f - restStressPct - mediumStressPct - highStressPct).coerceAtLeast(15f)

private fun DailyHealthSummary.medPctOrComputed(): Float =
    if (mediumStressPct > 0f) mediumStressPct else 12f

private fun DailyHealthSummary.highPctOrComputed(): Float =
    if (highStressPct > 0f) highStressPct else 3f

private data class Quad<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
)

@Composable
private fun HeroStatRow(label: String, value: String, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(end = 8.dp),
        )
        Text(
            text = value,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1,
        )
    }
}

@Composable
fun MetricSmallCard(
    title: String,
    mainValue: String,
    unit: String,
    subtext: String,
    accentColor: Color,
    progress: Float,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .border(1.dp, SurfaceBorder, RoundedCornerShape(18.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        color = SurfaceCard,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                letterSpacing = 0.7.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = mainValue,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextPrimary,
                    maxLines = 1,
                )
                if (unit.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = unit,
                        fontSize = 12.sp,
                        color = TextSecondary,
                        modifier = Modifier.padding(bottom = 4.dp),
                        maxLines = 1,
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                color = accentColor,
                trackColor = SurfaceBorder,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtext,
                fontSize = 11.sp,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun ActivitiesFeedTab(
    state: GarminDashboardState,
    onSelectFilter: (String) -> Unit,
    onSelectActivity: (GarminActivity) -> Unit,
    hrZoneFloors: List<Int> = listOf(111, 133, 151, 159, 163),
    maxHrConfigured: Int = 187,
) {
    val isExpandedTablet = isExpandedTabletWidth()
    val filters = listOf(
        "ALL" to "Alle (${state.activities.size})",
        "RUNNING" to "Laufen",
        "TRAIL_RUNNING" to "Trailrun",
        "CYCLING" to "Radfahren",
        "STRENGTH_TRAINING" to "Kraft",
    )
    val list = state.filteredActivities
    val totalKm = list.sumOf { it.distanceMeters.toDouble() } / 1000.0
    val totalElev = list.sumOf { it.elevationGainMeters }
    val totalKcal = list.sumOf { it.calories }

    val filterStrip: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            filters.forEach { (key, label) ->
                val selected = state.selectedSportFilter == key
                FilterChip(
                    selected = selected,
                    onClick = { onSelectFilter(key) },
                    label = { Text(label, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = GarminCyan.copy(alpha = 0.22f),
                        selectedLabelColor = GarminCyan,
                    ),
                )
            }
        }
    }

    val summaryBar: @Composable () -> Unit = {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = SurfaceCardElevated,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceAround,
            ) {
                SummaryStatColumn("${list.size}", "Workouts", GarminCyan)
                SummaryStatColumn(String.format("%.1f km", totalKm), "Distanz", EpixEmerald)
                SummaryStatColumn("$totalElev m", "Höhenmeter", SolarAmber)
                SummaryStatColumn("$totalKcal", "Aktiv-kcal", HeartCrimson)
            }
        }
    }

    if (isExpandedTablet) {
        var selectedActivityId by remember(list) {
            mutableStateOf(list.firstOrNull()?.activityId)
        }
        val selectedAct = list.firstOrNull { it.activityId == selectedActivityId } ?: list.firstOrNull()

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(0.42f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                filterStrip()
                summaryBar()
                list.forEach { act ->
                    ActivitySummaryCard(
                        activity = act,
                        isSelected = act.activityId == selectedAct?.activityId,
                        onClick = { selectedActivityId = act.activityId },
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
            Column(
                modifier = Modifier
                    .weight(0.58f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (selectedAct != null) {
                    ActivityDetailView(
                        activity = selectedAct,
                        onBack = {},
                        showBackButton = false,
                        hrZoneFloors = hrZoneFloors,
                        maxHrConfigured = maxHrConfigured,
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SurfaceCard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(0.5.dp, SurfaceBorder, RoundedCornerShape(20.dp)),
                    ) {
                        Text(
                            text = "Keine Aktivitäten in dieser Kategorie.",
                            fontSize = 13.sp,
                            color = TextSecondary,
                            modifier = Modifier.padding(24.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            filterStrip()
            summaryBar()
            list.forEach { act ->
                ActivitySummaryCard(
                    activity = act,
                    onClick = { onSelectActivity(act) },
                )
            }
        }
    }
}

@Composable
private fun SummaryStatColumn(value: String, label: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = color, maxLines = 1)
        Text(text = label, fontSize = 11.sp, color = TextSecondary, maxLines = 1)
    }
}

@Composable
fun ActivitySummaryCard(
    activity: GarminActivity,
    onClick: () -> Unit,
    isSelected: Boolean = false,
) {
    val sportBadgeColor = when (activity.sportType) {
        "RUNNING" -> Color(0xFF009688)
        "TRAIL_RUNNING" -> EpixEmerald
        "CYCLING" -> SolarAmber
        else -> HrvViolet
    }
    val sportIcon = when {
        activity.sportType.contains("RUN") -> Icons.AutoMirrored.Rounded.DirectionsRun
        activity.sportType.contains("CYCL") || activity.sportType.contains("BIK") -> Icons.AutoMirrored.Rounded.DirectionsBike
        activity.sportType.contains("WALK") || activity.sportType.contains("HIK") -> Icons.AutoMirrored.Rounded.DirectionsWalk
        activity.sportType == "STRENGTH_TRAINING" -> Icons.Rounded.FitnessCenter
        else -> Icons.Rounded.Bolt
    }

    val distStr = if (activity.distanceMeters > 0f) {
        String.format("%.2f km", activity.distanceMeters / 1000f)
    } else {
        "Indoor"
    }
    val durMin = activity.durationSeconds / 60
    val paceOrSpeed = when {
        activity.sportType.contains("RUN") && activity.avgPaceSecPerKm > 0 -> {
            val pMin = activity.avgPaceSecPerKm / 60
            val pSec = activity.avgPaceSecPerKm % 60
            String.format("%d:%02d /km", pMin, pSec)
        }
        activity.avgSpeedKmh > 0f -> String.format("%.1f km/h", activity.avgSpeedKmh)
        else -> "${activity.calories} kcal"
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = SurfaceCard,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isSelected) 1.5.dp else 0.5.dp,
                color = if (isSelected) GarminCyan else SurfaceBorder,
                shape = RoundedCornerShape(24.dp),
            )
            .clickable { onClick() },
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // Left: Soft Circular Sport Icon + Activity Info
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(sportBadgeColor.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = sportIcon,
                            contentDescription = null,
                            tint = sportBadgeColor,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = activity.startTimeLocal,
                            fontSize = 11.sp,
                            color = TextSecondary,
                        )
                        Text(
                            text = activity.name,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "$durMin Min. • $distStr • $paceOrSpeed",
                            fontSize = 12.sp,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Right: Large Cardio Load Score
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${activity.effectiveCardioLoad}",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextPrimary,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                    Text(
                        text = "Cardio-Belastung",
                        fontSize = 11.sp,
                        color = TextSecondary,
                    )
                    if (activity.trainingLoad > 0) {
                        Text(
                            text = "Garmin EPOC ${activity.trainingLoad}",
                            fontSize = 10.sp,
                            color = TextMuted,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Bottom Pill Strip: Heart Rate, Training Effect, and Polar Running Index
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SurfaceCardElevated,
                        modifier = Modifier.height(26.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = HeartCrimson,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = "Ø ${activity.avgHeartRate} bpm",
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                maxLines = 1,
                                softWrap = false,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SurfaceCardElevated,
                        modifier = Modifier.height(26.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 8.dp),
                        ) {
                            Text(
                                text = "TE ${activity.aerobicTrainingEffect} / ${activity.anaerobicTrainingEffect}",
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                maxLines = 1,
                                softWrap = false,
                                fontWeight = FontWeight.SemiBold,
                                color = EpixEmerald,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                        }
                    }
                    if (activity.polarRunningIndex > 0) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = HrvViolet.copy(alpha = 0.16f),
                            modifier = Modifier.height(26.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 8.dp),
                            ) {
                                Text(
                                    text = "RI ${activity.polarRunningIndex} (${activity.polarRunningRating})",
                                    fontSize = 11.sp,
                                    lineHeight = 14.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    fontWeight = FontWeight.Bold,
                                    color = HrvViolet,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                )
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Details",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = GarminCyan,
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = GarminCyan,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ActivityMetricColumn(label: String, value: String) {
    Column {
        Text(text = label, fontSize = 10.sp, color = TextSecondary, maxLines = 1)
        Text(text = value, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary, maxLines = 1)
    }
}

/**
 * Comprehensive Activity Detail View including:
 * - Native Slippy-Tile OpenStreetMap Street Map + GPS Route
 * - Core Metrics, Sweat Loss, Temperature, Record Splits & Running Dynamics
 * - 100% Real 1-km Splits from activityDetailMetrics + Garmin Run/Walk/Stand Phase Summaries
 * - Finger-Scrubbable Time-Series Charts (Höhendiagramm, Herzfrequenz, Pace, Leistung, Kadenz, BKZ, BKZ-Balance, Stamina)
 * - Heart Rate Zones & Power Zones
 */
@Composable
fun ActivityDetailView(
    activity: GarminActivity,
    onBack: () -> Unit,
    hrZoneFloors: List<Int> = emptyList(),
    maxHrConfigured: Int = 187,
    showBackButton: Boolean = true,
) {
    val ts = activity.timeSeries
    val labels = ts.distanceLabels.ifEmpty { listOf("Start", "Mitte", "Ziel") }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (showBackButton) {
            Button(
                onClick = onBack,
                colors = ButtonDefaults.buttonColors(containerColor = SurfaceCardElevated),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text("◀ Zurück", color = GarminCyan)
            }
        }

        // Header + Native Street Map Card
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = SurfaceCard,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = activity.startTimeLocal,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextSecondary,
                    )
                    if (activity.trainingEffectLabel.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = HeartCrimson.copy(alpha = 0.16f),
                        ) {
                            Text(
                                text = activity.trainingEffectLabel,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = HeartCrimson,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                Text(
                    text = activity.name,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextPrimary,
                )

                val pMin = activity.avgPaceSecPerKm / 60
                val pSec = activity.avgPaceSecPerKm % 60
                val speedFormatted = String.format("%.1f km/h", activity.avgSpeedKmh)
                val paceFormatted = if (activity.avgPaceSecPerKm > 0) String.format("%d:%02d /km", pMin, pSec) else speedFormatted
                val durMin = activity.durationSeconds / 60
                val durSec = activity.durationSeconds % 60
                val actStats = String.format(java.util.Locale.GERMANY, "%.2f km • %d:%02d min • %s • +%d m", activity.distanceMeters / 1000f, durMin, durSec, paceFormatted, activity.elevationGainMeters)

                val isCyclingAct = activity.sportType.uppercase().contains("CYCL") || activity.sportType.uppercase().contains("BIKE")
                if (activity.gpsTrack.count { it.lat != 0.0 && it.lon != 0.0 } >= 2) {
                    ActivityRouteMapCard(
                        points = activity.gpsTrack,
                        isCycling = isCyclingAct,
                        hrZoneFloors = hrZoneFloors,
                        maxHrConfigured = maxHrConfigured,
                        activityName = activity.name,
                        statsSummary = actStats,
                    )
                }

                activity.formatOpenMeteoWeatherSummary()?.let { weatherSummary ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceCardElevated,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("Wetter (Open-Meteo):", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
                            Text(weatherSummary, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
                        }
                    }
                }

                // Row 1: Core Distance, Pace, Elevation, Calories
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CleanMetricBox(
                        label = "Distanz",
                        value = String.format("%.2f km", activity.distanceMeters / 1000f),
                        sub = String.format("%d:%02d min", durMin, durSec),
                        valueColor = GarminCyan,
                        modifier = Modifier.weight(1f),
                    )
                    CleanMetricBox(
                        label = "Ø Pace",
                        value = paceFormatted,
                        sub = speedFormatted,
                        valueColor = EpixEmerald,
                        modifier = Modifier.weight(1f),
                    )
                    CleanMetricBox(
                        label = "Höhenmeter",
                        value = "+${activity.elevationGainMeters} m",
                        sub = "-${activity.elevationLossMeters} m Abstieg",
                        valueColor = SolarAmber,
                        modifier = Modifier.weight(1f),
                    )
                    CleanMetricBox(
                        label = "Energie",
                        value = "${activity.calories} kcal",
                        sub = "BodyBatt ${activity.bodyBatteryImpact}",
                        valueColor = StressOrange,
                        modifier = Modifier.weight(1f),
                    )
                }

                // Row 2: Heart Rate, Power, Training Effect, Load
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CleanMetricBox(
                        label = "Ø Herzfrequenz",
                        value = "${activity.avgHeartRate} bpm",
                        sub = "Max ${activity.maxHeartRate} bpm",
                        valueColor = HeartCrimson,
                        modifier = Modifier.weight(1f),
                    )
                    CleanMetricBox(
                        label = "Ø Leistung",
                        value = "${activity.avgPowerWatts} W",
                        sub = "NP ${activity.normPowerWatts} W",
                        valueColor = SolarAmber,
                        modifier = Modifier.weight(1f),
                    )
                    CleanMetricBox(
                        label = "Training Effect",
                        value = "${activity.aerobicTrainingEffect} Ae",
                        sub = "${activity.anaerobicTrainingEffect} Anaerob",
                        valueColor = EpixEmerald,
                        modifier = Modifier.weight(1f),
                    )
                    CleanMetricBox(
                        label = "Cardio-Belastung",
                        value = "${activity.effectiveCardioLoad}",
                        sub = if (activity.trainingLoad > 0) "Garmin EPOC ${activity.trainingLoad}" else "Google TRIMP",
                        valueColor = HrvViolet,
                        modifier = Modifier.weight(1f),
                    )
                }

                // Spacious Polar Running Index Card (Fixed layout with visual 5-tier scale bar!)
                if (activity.polarRunningIndex > 0) {
                    PolarRunningIndexCard(
                        runningIndex = activity.polarRunningIndex,
                        rating = activity.polarRunningRating,
                        paceFormatted = paceFormatted,
                        elevationGainMeters = activity.elevationGainMeters,
                        avgHeartRate = activity.avgHeartRate,
                    )
                }

                // Spacious 2x2 Grid for Best 1 km, Best 5 km, Sweat Loss & Respiration (so "30:52 min" never truncates!)
                if (activity.waterEstimatedMl > 0 || activity.fastestSplit1000Sec > 0 || activity.avgRespirationRate > 0f) {
                    val f1kMin = activity.fastestSplit1000Sec / 60
                    val f1kSec = activity.fastestSplit1000Sec % 60
                    val f5kMin = activity.fastestSplit5000Sec / 60
                    val f5kSec = activity.fastestSplit5000Sec % 60
                    val maxBrpm = ts.respirationBrpm.maxOrNull()?.roundToInt() ?: activity.avgRespirationRate.roundToInt()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CleanMetricBox(
                            label = "Schnellster 1 km",
                            value = if (activity.fastestSplit1000Sec > 0) String.format("%d:%02d /km", f1kMin, f1kSec) else "–",
                            sub = "Rekord-Split",
                            valueColor = EpixEmerald,
                            modifier = Modifier.weight(1f),
                        )
                        CleanMetricBox(
                            label = "Schnellste 5 km",
                            value = if (activity.fastestSplit5000Sec > 0) String.format("%d:%02d min", f5kMin, f5kSec) else "–",
                            sub = "5K Bestzeit",
                            valueColor = SolarAmber,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CleanMetricBox(
                            label = "Schweißverlust & Temp.",
                            value = "${activity.waterEstimatedMl} ml",
                            sub = activity.weatherTempC?.let { String.format(java.util.Locale.GERMANY, "%.1f °C außen", it) } ?: "Hydration",
                            valueColor = GarminCyan,
                            modifier = Modifier.weight(1f),
                        )
                        CleanMetricBox(
                            label = "Ø Atemfrequenz",
                            value = "${activity.avgRespirationRate.roundToInt()} brpm",
                            sub = "Max $maxBrpm brpm",
                            valueColor = SleepIndigo,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // REAL KILOMETER SPLITS TABLE (computed directly from activityDetailMetrics)
        if (activity.splits.isNotEmpty()) {
            val fastestPace = activity.splits.filter { it.distanceMeters >= 900f }.minOfOrNull { it.avgPaceSecPerKm } ?: 0
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SurfaceCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, GarminCyan.copy(alpha = 0.35f), RoundedCornerShape(18.dp)),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "ECHTE KILOMETER-SPLITS & RUNDEN (${activity.splits.size})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = GarminCyan,
                        )
                        Text(
                            text = "Exakte GPS-/Sensor-Runden",
                            fontSize = 10.sp,
                            color = EpixEmerald,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("KM", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted, modifier = Modifier.weight(0.9f))
                        Text("Pace", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted, modifier = Modifier.weight(1.2f))
                        Text("Ø/Max HF", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted, modifier = Modifier.weight(1.3f))
                        Text("Watt", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted, modifier = Modifier.weight(0.9f))
                        Text("Kad./BKZ", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted, modifier = Modifier.weight(1.3f))
                        Text("Höhe", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted, modifier = Modifier.weight(0.8f))
                    }

                    activity.splits.forEach { split ->
                        val isFastest = split.distanceMeters >= 900f && split.avgPaceSecPerKm == fastestPace
                        val pMin = split.avgPaceSecPerKm / 60
                        val pSec = split.avgPaceSecPerKm % 60
                        val kmLabel = if (split.distanceMeters >= 980f) {
                            "${split.splitNumber} km"
                        } else {
                            String.format("%.2f", split.distanceMeters / 1000f)
                        }
                        val rowBg = if (isFastest) EpixEmerald.copy(alpha = 0.12f) else Color.Transparent

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(rowBg)
                                .padding(vertical = 5.dp, horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = kmLabel,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isFastest) EpixEmerald else TextPrimary,
                                modifier = Modifier.weight(0.9f),
                                maxLines = 1,
                            )
                            Text(
                                text = String.format("%d:%02d", pMin, pSec) + if (isFastest) " ★" else "",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isFastest) EpixEmerald else GarminCyan,
                                modifier = Modifier.weight(1.2f),
                                maxLines = 1,
                            )
                            val hrText = if (split.maxHeartRate > 0) "${split.avgHeartRate}/${split.maxHeartRate}" else "${split.avgHeartRate}"
                            Text(
                                text = hrText,
                                fontSize = 11.sp,
                                color = HeartCrimson,
                                modifier = Modifier.weight(1.3f),
                                maxLines = 1,
                            )
                            Text(
                                text = if (split.avgPowerWatts > 0) "${split.avgPowerWatts}W" else "–",
                                fontSize = 11.sp,
                                color = SolarAmber,
                                modifier = Modifier.weight(0.9f),
                                maxLines = 1,
                            )
                            val dynText = if (split.avgCadenceSpm > 0 && split.avgGroundContactTimeMs > 0) {
                                "${split.avgCadenceSpm}/${split.avgGroundContactTimeMs}ms"
                            } else if (split.avgCadenceSpm > 0) {
                                "${split.avgCadenceSpm} spm"
                            } else "–"
                            Text(
                                text = dynText,
                                fontSize = 11.sp,
                                color = HrvViolet,
                                modifier = Modifier.weight(1.3f),
                                maxLines = 1,
                            )
                            val elevStr = if (split.elevationDeltaMeters >= 0) "+${split.elevationDeltaMeters}m" else "${split.elevationDeltaMeters}m"
                            Text(
                                text = elevStr,
                                fontSize = 11.sp,
                                color = TextSecondary,
                                modifier = Modifier.weight(0.8f),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        // GARMIN RUN / WALK / STAND PHASE SUMMARIES (from splitSummaries)
        if (activity.phaseSummaries.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SurfaceCard,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "GARMIN BEWEGUNGSPHASEN (RUN / WALK / STAND)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = SolarAmber,
                    )
                    activity.phaseSummaries.forEach { phase ->
                        val durMin = phase.durationSeconds / 60
                        val durSec = phase.durationSeconds % 60
                        val pMin = phase.avgPaceSecPerKm / 60
                        val pSec = phase.avgPaceSecPerKm % 60
                        val paceStr = if (phase.avgPaceSecPerKm > 0) String.format("%d:%02d /km", pMin, pSec) else "–"
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(phase.phaseLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary, modifier = Modifier.weight(1.2f))
                            Text(String.format("%d:%02d min", durMin, durSec), fontSize = 12.sp, color = GarminCyan, modifier = Modifier.weight(1f))
                            Text(String.format("%.2f km", phase.distanceMeters / 1000f), fontSize = 12.sp, color = EpixEmerald, modifier = Modifier.weight(1f))
                            Text(paceStr, fontSize = 12.sp, color = SolarAmber, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Running Dynamics (Lauf-Dynamik) Card
        if (activity.avgGroundContactTimeMs > 0 || activity.avgCadence > 0 || activity.avgStrideLengthCm > 0f) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SurfaceCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, GarminCyan.copy(alpha = 0.35f), RoundedCornerShape(18.dp)),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "LAUF-DYNAMIK (GARMIN RUNNING DYNAMICS)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = GarminCyan,
                    )

                    val strideM = activity.avgStrideLengthCm / 100f
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CleanMetricBox(
                            label = "Ø Kadenz",
                            value = "${activity.avgCadence} spm",
                            sub = "Max ${activity.maxCadence} spm",
                            valueColor = HrvViolet,
                            modifier = Modifier.weight(1f),
                        )
                        CleanMetricBox(
                            label = "Ø Bodenkontakt",
                            value = "${activity.avgGroundContactTimeMs} ms",
                            sub = "BKZ (GCT)",
                            valueColor = StressOrange,
                            modifier = Modifier.weight(1f),
                        )
                        CleanMetricBox(
                            label = "Ø Schrittlänge",
                            value = String.format("%.2f m", strideM),
                            sub = "${activity.avgStrideLengthCm.roundToInt()} cm",
                            valueColor = EpixEmerald,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    val leftPct = if (activity.avgGroundContactBalanceLeft > 0f) activity.avgGroundContactBalanceLeft else 50.0f
                    val rightPct = ((100f - leftPct) * 10f).roundToInt() / 10f
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CleanMetricBox(
                            label = "Ø BKZ-Balance",
                            value = "${leftPct}% L",
                            sub = "${rightPct}% Rechts",
                            valueColor = GarminCyan,
                            modifier = Modifier.weight(1f),
                        )
                        CleanMetricBox(
                            label = "Vert. Bewegung",
                            value = "${activity.avgVerticalOscillationCm} cm",
                            sub = "Oszillation",
                            valueColor = SleepIndigo,
                            modifier = Modifier.weight(1f),
                        )
                        CleanMetricBox(
                            label = "Vert. Verhältnis",
                            value = "${activity.avgVerticalRatioPct} %",
                            sub = "Effizienz-Index",
                            valueColor = SolarAmber,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    if (activity.avgGroundContactBalanceLeft > 0f) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("Links ${leftPct}%", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GarminCyan)
                                Text("BKZ-Symmetrie (Ideal 50.0% / 50.0%)", fontSize = 10.sp, color = TextMuted)
                                Text("Rechts ${rightPct}%", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = EpixEmerald)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(5.dp))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(leftPct.coerceIn(30f, 70f))
                                        .height(10.dp)
                                        .background(GarminCyan)
                                )
                                Box(modifier = Modifier.width(2.dp).height(10.dp).background(Color.White))
                                Box(
                                    modifier = Modifier
                                        .weight(rightPct.coerceIn(30f, 70f))
                                        .height(10.dp)
                                        .background(EpixEmerald)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 1. Elevation Profile Chart (Höhendiagramm)
        if (ts.elevationMeters.size >= 3) {
            HistoricalTrendLineChart(
                title = "Höhendiagramm (Elevation Profile)",
                subtitle = "Min ${activity.minElevationMeters} m • Max ${activity.maxElevationMeters} m • Anstieg +${activity.elevationGainMeters} m",
                unit = "m",
                values = ts.elevationMeters,
                dateLabels = labels.take(ts.elevationMeters.size),
                primaryColor = EpixEmerald,
            )
        }

        // 2. Heart Rate Chart (Herzfrequenz-Verlauf mit farbigen Zonen Z1–Z5)
        if (ts.heartRateBpm.size >= 3) {
            val hrZones = listOf(
                ChartZoneBand(90f, 132f, "Z1 Warmup (<132)", GarminCyan),
                ChartZoneBand(132f, 148f, "Z2 Leicht (132–148)", EpixEmerald),
                ChartZoneBand(148f, 164f, "Z3 Aerob (148–164)", SolarAmber),
                ChartZoneBand(164f, 176f, "Z4 Schwelle (164–176)", StressOrange),
                ChartZoneBand(176f, 210f, "Z5 Max (>176)", HeartCrimson),
            )
            HistoricalTrendLineChart(
                title = "Herzfrequenz-Verlauf (Zonen Z1–Z5 farbcodiert)",
                subtitle = "Ø ${activity.avgHeartRate} bpm • Max ${activity.maxHeartRate} bpm • Linie in jeweiliger HF-Zone",
                unit = "bpm",
                values = ts.heartRateBpm,
                dateLabels = labels.take(ts.heartRateBpm.size),
                primaryColor = HeartCrimson,
                summaryAvgValue = activity.avgHeartRate.toFloat().takeIf { it > 0f },
                zoneBands = hrZones,
                zoneColorProvider = { bpm ->
                    when {
                        bpm < 132f -> GarminCyan
                        bpm < 148f -> EpixEmerald
                        bpm < 164f -> SolarAmber
                        bpm < 176f -> StressOrange
                        else -> HeartCrimson
                    }
                },
            )
        }

        // 3. Pace Profile Chart
        if (ts.paceSecPerKm.size >= 3) {
            HistoricalTrendLineChart(
                title = "Pace-Verlauf (Geschwindigkeit)",
                subtitle = "Finger über den Graphen bewegen für exakte Kilometer-Pace",
                unit = "/km",
                values = ts.paceSecPerKm,
                dateLabels = labels.take(ts.paceSecPerKm.size),
                primaryColor = GarminCyan,
                summaryAvgValue = activity.avgPaceSecPerKm.toFloat().takeIf { it > 0f },
                valueFormatter = { sec ->
                    val s = sec.roundToInt()
                    String.format("%d:%02d /km", s / 60, s % 60)
                },
                yAxisFormatter = { sec ->
                    val s = sec.roundToInt()
                    "${s / 60}:${String.format("%02d", s % 60)}"
                },
            )
        }

        // 4. Running Power Chart (Leistungsverlauf)
        if (ts.powerWatts.size >= 3) {
            HistoricalTrendLineChart(
                title = "Laufleistung (Power Verlauf)",
                subtitle = "Ø ${activity.avgPowerWatts} W • Norm. ${activity.normPowerWatts} W • Max ${activity.maxPowerWatts} W",
                unit = "W",
                values = ts.powerWatts,
                dateLabels = labels.take(ts.powerWatts.size),
                primaryColor = SolarAmber,
                summaryAvgValue = activity.avgPowerWatts.toFloat().takeIf { it > 0f },
            )
        }

        // 5. Cadence Chart (Kadenz / Schrittfrequenz mit Garmin Zonen)
        if (ts.cadenceSpm.size >= 3) {
            val cadZones = listOf(
                ChartZoneBand(130f, 164f, "<164 Niedrig", HeartCrimson),
                ChartZoneBand(164f, 174f, "164–174 Mittel", StressOrange),
                ChartZoneBand(174f, 183f, "174–183 Gut", EpixEmerald),
                ChartZoneBand(183f, 220f, ">183 Optimal", HrvViolet),
            )
            HistoricalTrendLineChart(
                title = "Kadenz-Verlauf (Schrittfrequenz-Zonen)",
                subtitle = "Ø ${activity.avgCadence} spm • Max ${activity.maxCadence} spm",
                unit = "spm",
                values = ts.cadenceSpm,
                dateLabels = labels.take(ts.cadenceSpm.size),
                primaryColor = HrvViolet,
                summaryAvgValue = activity.avgCadence.toFloat().takeIf { it > 0f },
                zoneBands = cadZones,
                zoneColorProvider = { spm ->
                    when {
                        spm >= 183f -> HrvViolet
                        spm >= 174f -> EpixEmerald
                        spm >= 164f -> StressOrange
                        else -> HeartCrimson
                    }
                },
            )
        }

        // 6. Ground Contact Time Chart (BKZ / Bodenkontaktzeit mit Garmin Zonen)
        if (ts.groundContactTimeMs.size >= 3) {
            val gctZones = listOf(
                ChartZoneBand(150f, 208f, "<208ms Elite", HrvViolet),
                ChartZoneBand(208f, 240f, "208–240ms Gut", GarminCyan),
                ChartZoneBand(240f, 272f, "240–272ms Ø", EpixEmerald),
                ChartZoneBand(272f, 305f, "272–305ms Hoch", StressOrange),
                ChartZoneBand(305f, 390f, ">305ms Lang", HeartCrimson),
            )
            HistoricalTrendLineChart(
                title = "Bodenkontaktzeit-Verlauf (BKZ Zonen)",
                subtitle = "Offizieller Lauf-Ø ${activity.avgGroundContactTimeMs} ms • Kürzere Kontaktzeit = höhere Laufökonomie",
                unit = "ms",
                values = ts.groundContactTimeMs,
                dateLabels = labels.take(ts.groundContactTimeMs.size),
                primaryColor = StressOrange,
                summaryAvgValue = activity.avgGroundContactTimeMs.toFloat().takeIf { it > 0f },
                zoneBands = gctZones,
                zoneColorProvider = { gct ->
                    when {
                        gct < 208f -> HrvViolet
                        gct < 240f -> GarminCyan
                        gct < 272f -> EpixEmerald
                        gct < 305f -> StressOrange
                        else -> HeartCrimson
                    }
                },
            )
        }

        // 7. Ground Contact Balance Chart (Balance der BKZ Links/Rechts mit Symmetrie-Zonen)
        if (ts.groundContactBalanceLeftPct.size >= 3) {
            val symmetryLine = List(ts.groundContactBalanceLeftPct.size) { 50.0f }
            val balZones = listOf(
                ChartZoneBand(44f, 48.5f, "Rechtslastig (<48.5%)", HeartCrimson),
                ChartZoneBand(48.5f, 49.3f, "Leicht R (48.5–49.3%)", SolarAmber),
                ChartZoneBand(49.3f, 50.7f, "Symmetrisch (49.3–50.7%)", EpixEmerald),
                ChartZoneBand(50.7f, 51.5f, "Leicht L (50.7–51.5%)", SolarAmber),
                ChartZoneBand(51.5f, 56f, "Linkslastig (>51.5%)", HeartCrimson),
            )
            HistoricalTrendLineChart(
                title = "Balance der BKZ Verlauf (Links / Rechts Zonen)",
                subtitle = "Ø ${activity.avgGroundContactBalanceLeft}% Links • Symmetrie-Zonen farbcodiert",
                unit = "% L",
                values = ts.groundContactBalanceLeftPct,
                secondaryValues = symmetryLine,
                dateLabels = labels.take(ts.groundContactBalanceLeftPct.size),
                primaryColor = EpixEmerald,
                secondaryLabel = "Ideal 50%",
                summaryAvgValue = activity.avgGroundContactBalanceLeft.takeIf { it > 0f },
                zoneBands = balZones,
                zoneColorProvider = { leftPct ->
                    val diff = kotlin.math.abs(leftPct - 50f)
                    when {
                        diff <= 0.7f -> EpixEmerald
                        diff <= 1.5f -> SolarAmber
                        else -> HeartCrimson
                    }
                },
                valueFormatter = { left ->
                    val l = (left * 10f).roundToInt() / 10f
                    val r = ((100f - l) * 10f).roundToInt() / 10f
                    "${l}% L / ${r}% R"
                },
            )
        }

        // 8a. Vertical Ratio Chart (Vertikales Verhältnis mit Garmin Zonen)
        if (ts.verticalRatioPct.size >= 3) {
            val vrZones = listOf(
                ChartZoneBand(3f, 6.1f, "<6.1% Exzellent", HrvViolet),
                ChartZoneBand(6.1f, 7.4f, "6.1–7.4% Gut", GarminCyan),
                ChartZoneBand(7.4f, 8.6f, "7.4–8.6% Mittel", EpixEmerald),
                ChartZoneBand(8.6f, 10.1f, "8.6–10.1% Hoch", StressOrange),
                ChartZoneBand(10.1f, 15f, ">10.1% Niedrige Eff.", HeartCrimson),
            )
            HistoricalTrendLineChart(
                title = "Vertikales Verhältnis Verlauf (Effizienz-Zonen)",
                subtitle = "Ø ${activity.avgVerticalRatioPct}% • Verhältnis aus vertikaler Bewegung zu Schrittlänge",
                unit = "%",
                values = ts.verticalRatioPct,
                dateLabels = labels.take(ts.verticalRatioPct.size),
                primaryColor = EpixEmerald,
                summaryAvgValue = activity.avgVerticalRatioPct.takeIf { it > 0f },
                zoneBands = vrZones,
                zoneColorProvider = { vr ->
                    when {
                        vr < 6.1f -> HrvViolet
                        vr < 7.4f -> GarminCyan
                        vr < 8.6f -> EpixEmerald
                        vr < 10.1f -> StressOrange
                        else -> HeartCrimson
                    }
                },
                valueFormatter = { v -> String.format("%.1f %%", v) },
            )
        }

        // 8b. Vertical Oscillation Chart (Vertikale Bewegung mit Zonen)
        if (ts.verticalOscillationCm.size >= 3) {
            val voZones = listOf(
                ChartZoneBand(3f, 6.7f, "<6.7cm Elite", HrvViolet),
                ChartZoneBand(6.7f, 8.3f, "6.7–8.3cm Gut", GarminCyan),
                ChartZoneBand(8.3f, 10.0f, "8.3–10.0cm Ø", EpixEmerald),
                ChartZoneBand(10.0f, 11.5f, "10.0–11.5cm Hoch", StressOrange),
                ChartZoneBand(11.5f, 16f, ">11.5cm Stark", HeartCrimson),
            )
            HistoricalTrendLineChart(
                title = "Vertikale Bewegung (Oszillation in cm)",
                subtitle = "Ø ${activity.avgVerticalOscillationCm} cm Hoch-/Tiefbewegung pro Schritt",
                unit = "cm",
                values = ts.verticalOscillationCm,
                dateLabels = labels.take(ts.verticalOscillationCm.size),
                primaryColor = SleepIndigo,
                summaryAvgValue = activity.avgVerticalOscillationCm.takeIf { it > 0f },
                zoneBands = voZones,
                zoneColorProvider = { vo ->
                    when {
                        vo < 6.7f -> HrvViolet
                        vo < 8.3f -> GarminCyan
                        vo < 10.0f -> EpixEmerald
                        vo < 11.5f -> StressOrange
                        else -> HeartCrimson
                    }
                },
                valueFormatter = { v -> String.format("%.1f cm", v) },
            )
        }

        // 8c. Respiration Rate Chart (Atmungs-Verlauf in BRPM)
        if (ts.respirationBrpm.size >= 3) {
            val maxResp = ts.respirationBrpm.maxOrNull()?.roundToInt() ?: activity.avgRespirationRate.roundToInt()
            HistoricalTrendLineChart(
                title = "Atmungs-Verlauf (Atemzüge pro Minute)",
                subtitle = "Ø ${activity.avgRespirationRate.roundToInt()} brpm • Max $maxResp brpm",
                unit = "brpm",
                values = ts.respirationBrpm,
                dateLabels = labels.take(ts.respirationBrpm.size),
                primaryColor = GarminCyan,
                summaryAvgValue = activity.avgRespirationRate.takeIf { it > 0f },
            )
        }

        // 9. Stamina Chart (Verfügbare vs. Potenzielle Ausdauer — fest skaliert von 0 bis 100%)
        if (ts.staminaAvailablePct.size >= 3) {
            val startStam = ts.staminaAvailablePct.first().roundToInt()
            val endStam = ts.staminaAvailablePct.last().roundToInt()
            HistoricalTrendLineChart(
                title = "Garmin Stamina-Verlauf (Skala fest 0–100%)",
                subtitle = "Verfügbare Stamina (Smaragd) vs. Potenzielle Stamina (Grau) • Start $startStam% → Ende $endStam%",
                unit = "%",
                values = ts.staminaAvailablePct,
                secondaryValues = ts.staminaPotentialPct.takeIf { it.size == ts.staminaAvailablePct.size },
                dateLabels = labels.take(ts.staminaAvailablePct.size),
                primaryColor = EpixEmerald,
                secondaryLabel = "Potenzial",
                fixedMinVal = 0f,
                fixedMaxVal = 100f,
            )
        }

        // Heart Rate Zones Card (only when real zone minutes exist)
        if (activity.hrZoneMinutes.sum() > 0) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SurfaceCard,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Herzfrequenzzonen",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    HeartRateZonesDistribution(
                        zoneMinutes = activity.hrZoneMinutes,
                        hrZoneFloors = hrZoneFloors,
                        maxHr = maxHrConfigured,
                    )
                }
            }
        }

        // Power Zones Card (if available)
        if (activity.powerZoneMinutes.sum() > 0) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SurfaceCard,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Leistungszonen (Watt)",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    HeartRateZonesDistribution(
                        zoneMinutes = activity.powerZoneMinutes,
                        isPowerZones = true,
                    )
                }
            }
        }
    }
}

@Composable
fun HistoricalTrendsTab(
    state: GarminDashboardState,
    onSelectRange: (Int) -> Unit,
) {
    // Y-axis value labels are shown only on the Historie page
    androidx.compose.runtime.CompositionLocalProvider(LocalShowChartYAxis provides true) {
        HistoricalTrendsTabContent(state = state, onSelectRange = onSelectRange)
    }
}

@Composable
private fun HistoricalTrendsTabContent(
    state: GarminDashboardState,
    onSelectRange: (Int) -> Unit,
) {
    val isTablet = isTabletWidth()
    val slice = state.healthHistory.take(state.trendRangeDays).reversed()
    val dateLabels = slice.map { it.date.takeLast(5) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "LANGZEIT-HISTORIE & TRENDS",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextPrimary,
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(7, 30, 90).forEach { days ->
                        val isSel = state.trendRangeDays == days
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSel) GarminCyan.copy(alpha = 0.22f) else SurfaceCard,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isSel) GarminCyan else SurfaceBorder.copy(alpha = 0.6f)
                            ),
                            modifier = Modifier.clickable { onSelectRange(days) },
                        ) {
                            Text(
                                text = "${days}T",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSel) GarminCyan else TextSecondary,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
            Text(
                text = "Finger über die Graphen bewegen für exakte Tageswerte",
                fontSize = 11.sp,
                color = GarminCyan,
            )
        }

        val trendCards = buildList<@Composable () -> Unit> {
            val vo2Slice = slice.filter { it.vo2MaxRunning > 0f }
            if (vo2Slice.size >= 2) {
                add {
                    HistoricalTrendLineChart(
                        title = "VO2Max Entwicklung",
                        subtitle = "Dynamische Berechnung aus echten Laufdaten (ml/kg/min)",
                        unit = "ml/kg",
                        values = vo2Slice.map { it.vo2MaxRunning },
                        dateLabels = vo2Slice.map { it.date.takeLast(5) },
                        primaryColor = EpixEmerald,
                        valueFormatter = { v -> String.format(java.util.Locale.GERMANY, "%.1f ml/kg", v) },
                    )
                }
            }
            val ltSlice = slice.filter { it.lactateThresholdPaceSecKm > 0 }
            if (ltSlice.size >= 2) {
                add {
                    HistoricalTrendLineChart(
                        title = "Laktatschwellen-Pace Verlauf",
                        subtitle = "Schwellen-Pace in min/km bei ${state.activeDayHealth.lactateThresholdHr} bpm LTHR",
                        unit = "/km",
                        values = ltSlice.map { it.lactateThresholdPaceSecKm.toFloat() },
                        dateLabels = ltSlice.map { it.date.takeLast(5) },
                        primaryColor = GarminCyan,
                        valueFormatter = { sec ->
                            val s = sec.roundToInt()
                            String.format("%d:%02d /km", s / 60, s % 60)
                        },
                        yAxisFormatter = { sec ->
                            val s = sec.roundToInt()
                            String.format("%d:%02d", s / 60, s % 60)
                        },
                    )
                }
            }
            add {
                BodyBatteryRangeChart(
                    title = "Body Battery Spanne",
                    subtitle = "Morgen-Maximum vs. Abend-Tiefpunkt",
                    maxValues = slice.map { it.bodyBatteryAtWake.takeIf { w -> w > 0 } ?: it.bodyBatteryHigh },
                    minValues = slice.map { it.bodyBatteryLow },
                    dateLabels = dateLabels,
                )
            }
            add {
                HistoricalTrendBarChart(
                    title = "Schritte Verlauf",
                    subtitle = "Tägliche Schritte im Vergleich zum Tagesziel (${state.activeDayHealth.stepGoal})",
                    unit = "Schritte",
                    values = slice.map { it.steps.toFloat() },
                    secondaryValues = List(slice.size) { state.activeDayHealth.stepGoal.toFloat() },
                    dateLabels = dateLabels,
                    primaryColor = GarminCyan,
                    secondaryColor = EpixEmerald,
                    secondaryLabel = "Tagesziel",
                )
            }
            add {
                HistoricalTrendBarChart(
                    title = "Kalorienverbrauch",
                    subtitle = "Gesamt-Kalorien pro Tag (Grundumsatz + Aktiv-Kalorien)",
                    unit = "kcal",
                    values = slice.map { it.totalCalories.toFloat() },
                    secondaryValues = slice.map { it.activeCalories.toFloat() },
                    dateLabels = dateLabels,
                    primaryColor = SolarAmber,
                    secondaryColor = HeartCrimson,
                    secondaryLabel = "Aktiv-kcal",
                    drawSecondaryAsOverlayBar = true,
                )
            }
            add {
                HistoricalTrendLineChart(
                    title = "Trainingsbereitschaft & Schlaf-Score",
                    subtitle = "Readiness (Smaragd) vs. Schlafqualität (Grau)",
                    unit = "/100",
                    values = slice.map { it.trainingReadinessScore.toFloat() },
                    secondaryValues = slice.map { it.sleepScore.toFloat() },
                    dateLabels = dateLabels,
                    primaryColor = EpixEmerald,
                    secondaryLabel = "Schlaf",
                )
            }
            val acwrZones = listOf(
                ChartZoneBand(0.0f, 0.8f, "<0.8 Unterforderung", GarminCyan),
                ChartZoneBand(0.8f, 1.5f, "0.8–1.5 Optimaler Bereich", EpixEmerald),
                ChartZoneBand(1.5f, 2.0f, "1.5–2.0 Hohe Last", SolarAmber),
                ChartZoneBand(2.0f, 2.5f, ">2.0 Überlastung", HeartCrimson),
            )
            add {
                HistoricalTrendLineChart(
                    title = "Belastungsverhältnis (ACWR = Akut / Chronisch)",
                    subtitle = "Optimaler Bereich (0.80 – 1.50) grün markiert (Garmin Connect)",
                    unit = "Ratio",
                    values = slice.map { it.loadRatio },
                    secondaryValues = List(slice.size) { 1.0f },
                    dateLabels = dateLabels,
                    primaryColor = EpixEmerald,
                    secondaryLabel = "Ideal 1.0",
                    fixedMinVal = 0.0f,
                    fixedMaxVal = 2.4f,
                    zoneBands = acwrZones,
                    zoneColorProvider = { r ->
                        when {
                            r > 2.0f -> HeartCrimson
                            r > 1.5f -> SolarAmber
                            r >= 0.8f -> EpixEmerald
                            else -> GarminCyan
                        }
                    },
                    valueFormatter = { v -> String.format("%.2f ACWR", v) },
                )
            }
            add {
                HistoricalTrendLineChart(
                    title = "Training Load (Akut 7T vs. Chronisch 28T)",
                    subtitle = "Firstbeat Akutlast mit täglicher Erholungs-Abnahme vs. 28T Chronisch",
                    unit = "Load",
                    values = slice.map { it.acuteLoad.toFloat() },
                    secondaryValues = slice.map { it.chronicLoad.toFloat() },
                    dateLabels = dateLabels,
                    primaryColor = SolarAmber,
                    secondaryLabel = "Chronisch",
                )
            }
            add {
                HistoricalTrendLineChart(
                    title = "HRV Status & 7-Tage Baseline",
                    subtitle = "Nächtliche Herzfrequenzvariabilität (Violett) vs. 7T-Ø (Grau)",
                    unit = "ms",
                    values = slice.map { it.hrvNightlyAvg.toFloat() },
                    secondaryValues = slice.map { it.hrvWeeklyAvg.toFloat() },
                    dateLabels = dateLabels,
                    primaryColor = HrvViolet,
                    secondaryLabel = "7T-Ø",
                )
            }
            add {
                HistoricalTrendLineChart(
                    title = "Ruhepuls-Entwicklung (RHR)",
                    subtitle = "Indikator für kardiovaskuläre Effizienz & Erholung",
                    unit = "bpm",
                    values = slice.map { it.restingHeartRate.toFloat() },
                    dateLabels = dateLabels,
                    primaryColor = HeartCrimson,
                )
            }
            val weightSlice = slice.filter { it.weightKg > 0f }
            if (weightSlice.size >= 2) {
                val avgWeight = weightSlice.map { it.weightKg }.average().toFloat()
                val minW = weightSlice.minOf { it.weightKg }
                val maxW = weightSlice.maxOf { it.weightKg }
                val weightMinBound = minOf(avgWeight - 1.5f, minW - 0.5f).roundToInt().toFloat()
                val weightMaxBound = maxOf(avgWeight + 1.5f, maxW + 0.5f).roundToInt().toFloat()
                add {
                    HistoricalTrendLineChart(
                        title = "Gewicht & Körperkomposition",
                        subtitle = "Körpergewicht in kg im Zeitverlauf (Skala: ${weightMinBound.roundToInt()}–${weightMaxBound.roundToInt()} kg)",
                        unit = "kg",
                        values = weightSlice.map { it.weightKg },
                        dateLabels = weightSlice.map { it.date.takeLast(5) },
                        primaryColor = GarminCyan,
                        fixedMinVal = weightMinBound,
                        fixedMaxVal = weightMaxBound,
                        valueFormatter = { v -> String.format("%.1f kg", v) },
                        yAxisFormatter = { v -> String.format("%.0f", v) },
                    )
                }
            }
        }
        AdaptiveTwoColumnCards(
            isTwoColumn = isTablet,
            horizontalSpacing = 14.dp,
            verticalSpacing = 14.dp,
            cards = trendCards,
        )

        RunningDynamicsHistorySection(
            activities = state.activities,
            isTablet = isTablet,
        )
    }
}

@Composable
private fun TodayTrainingSummaryCard(
    dateStr: String,
    isHistoryDay: Boolean,
    dayActivities: List<GarminActivity>,
    dayPlanned: List<PlannedWorkout>,
    recentActivities: List<GarminActivity>,
    onOpenActivity: (GarminActivity) -> Unit,
    onOpenPlannedWorkout: (String) -> Unit,
) {
    val visiblePlanned = dayPlanned.filter { p ->
        dayActivities.none { it.matchesPlannedSport(p.workout.sportType) }
    }
    val completedCount = dayActivities.size + visiblePlanned.count { it.isCompleted }
    val openPlannedCount = visiblePlanned.count { !it.isCompleted }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = SurfaceCard,
        modifier = Modifier
            .fillMaxWidth()
            .border(0.5.dp, SurfaceBorder, RoundedCornerShape(24.dp)),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isHistoryDay) "Training · $dateStr" else "Training heute",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (completedCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = EpixEmerald.copy(alpha = 0.14f),
                        ) {
                            Text(
                                text = "$completedCount absolviert",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = EpixEmerald,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            )
                        }
                    }
                    if (openPlannedCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = GarminCyan.copy(alpha = 0.14f),
                        ) {
                            Text(
                                text = "$openPlannedCount geplant",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = GarminCyan,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            dayActivities.forEach { act ->
                val isCycling = act.sportType.uppercase().contains("CYCL") || act.sportType.uppercase().contains("BIKE")
                val isStrength = act.sportType.uppercase().contains("STRENGTH")
                val accent = when {
                    isStrength -> HrvViolet
                    isCycling -> EpixEmerald
                    act.sportType.uppercase().contains("TRAIL") -> StressOrange
                    else -> GarminCyan
                }
                val icon = when {
                    isStrength -> Icons.Rounded.FitnessCenter
                    isCycling -> Icons.AutoMirrored.Rounded.DirectionsBike
                    act.sportType.uppercase().contains("WALK") || act.sportType.uppercase().contains("HIK") -> Icons.AutoMirrored.Rounded.DirectionsWalk
                    else -> Icons.AutoMirrored.Rounded.DirectionsRun
                }
                val metaParts = buildList {
                    if (act.distanceMeters >= 100f) {
                        add(String.format(java.util.Locale.GERMANY, "%.1f km", act.distanceMeters / 1000f))
                    }
                    add("${(act.durationSeconds / 60).coerceAtLeast(1)} Min.")
                    if (act.elevationGainMeters > 0) add("+${act.elevationGainMeters} hm")
                    if (isCycling && act.avgSpeedKmh > 0f) {
                        add(String.format(java.util.Locale.GERMANY, "%.1f km/h", act.avgSpeedKmh))
                    } else if (!isStrength && act.avgPaceSecPerKm > 0) {
                        add(String.format(java.util.Locale.US, "%d:%02d /km", act.avgPaceSecPerKm / 60, act.avgPaceSecPerKm % 60))
                    }
                    if (act.avgHeartRate > 0) add("Ø ${act.avgHeartRate} bpm")
                    add("Load ${act.trainingLoad}")
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceCardElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenActivity(act) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(icon, null, tint = accent, modifier = Modifier.size(18.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = act.name,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = metaParts.joinToString(" · "),
                                fontSize = 11.sp,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = EpixEmerald.copy(alpha = 0.16f),
                        ) {
                            Text(
                                text = "Absolviert",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = EpixEmerald,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }

            visiblePlanned.forEach { planned ->
                val w = planned.workout
                val isCycling = w.sportType.uppercase().contains("CYCL") || w.sportType.uppercase().contains("BIKE")
                val isStrength = w.sportType.uppercase().contains("STRENGTH")
                val accent = when {
                    isStrength -> HrvViolet
                    isCycling -> EpixEmerald
                    else -> GarminCyan
                }
                val icon = when {
                    isStrength -> Icons.Rounded.FitnessCenter
                    isCycling -> Icons.AutoMirrored.Rounded.DirectionsBike
                    else -> Icons.AutoMirrored.Rounded.DirectionsRun
                }
                val isDone = planned.isCompleted || dayActivities.any { it.matchesPlannedSport(w.sportType) }
                val expDist = w.formatExpectedDistance(recentActivities)
                val metaParts = buildList {
                    add("${w.estimatedDurationMinutes} Min.")
                    if (expDist != null) add(expDist)
                    add("Load ${w.estimatedTrainingLoad}")
                    if (w.focusCategory.isNotBlank()) add(w.focusCategory)
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceCardElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenPlannedWorkout(dateStr) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(icon, null, tint = accent, modifier = Modifier.size(18.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = w.title,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = metaParts.joinToString(" · "),
                                fontSize = 11.sp,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                        }
                        val badgeColor = if (isDone) EpixEmerald else accent
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = badgeColor.copy(alpha = 0.16f),
                        ) {
                            Text(
                                text = if (isDone) "Absolviert" else "Geplant",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = badgeColor,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

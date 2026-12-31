package com.example.garminpulse.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Sportwissenschaftlicher Trainingsplan-Generator auf Basis etablierter Ausdauer-Literatur:
 * - Jack Daniels: 4-Phasen-Periodisierung (Basis → Aufbau → Wettkampfspezifisch → Taper)
 * - Pete Pfitzinger: 3:1 Mesozyklen (Belastung/Entlastung) & progressive Long-Run-Steigerung
 * - Stephen Seiler: 80/20 Polarisiertes/Pyramidales Intensitätsmodell (keine harten Folgetage)
 */
object TrainingPlanGenerator {

    data class GeneratedPlanResult(
        val plan: TrainingPlan,
        val plannedWorkouts: List<PlannedWorkout>,
    )

    data class PhaseAllocation(
        val baseWeeks: Int,
        val buildWeeks: Int,
        val peakWeeks: Int,
        val taperWeeks: Int,
    )

    fun calculatePhaseAllocation(totalWeeks: Int, goalDistance: PlanGoalDistance): PhaseAllocation {
        val safeTotal = totalWeeks.coerceAtLeast(4)
        val taperWeeks = if (safeTotal >= 8) goalDistance.taperWeeks else 1
        val buildUpWeeks = (safeTotal - taperWeeks).coerceAtLeast(1)
        var baseWeeks = (buildUpWeeks * 0.38).roundToInt().coerceAtLeast(if (buildUpWeeks >= 4) 2 else 1)
        val buildWeeks = (buildUpWeeks * 0.37).roundToInt().coerceAtLeast(if (buildUpWeeks >= 4) 1 else 0)
        var peakWeeks = (buildUpWeeks - baseWeeks - buildWeeks).coerceAtLeast(0)
        if (peakWeeks == 0 && buildUpWeeks >= 3 && baseWeeks >= 2) {
            baseWeeks -= 1
            peakWeeks = 1
        }
        return PhaseAllocation(
            baseWeeks = baseWeeks,
            buildWeeks = buildWeeks,
            peakWeeks = peakWeeks,
            taperWeeks = taperWeeks,
        )
    }

    fun defaultTrainingDays(sessionsPerWeek: Int): List<Int> = when (sessionsPerWeek.coerceIn(2, 6)) {
        2 -> listOf(3, 7)             // Mi, So
        3 -> listOf(2, 4, 7)          // Di, Do, So
        4 -> listOf(2, 4, 6, 7)       // Di, Do, Sa, So
        5 -> listOf(2, 3, 4, 6, 7)    // Di, Mi, Do, Sa, So
        else -> listOf(1, 2, 3, 4, 6, 7) // Mo, Di, Mi, Do, Sa, So
    }

    fun suggestCrossTrainingDays(
        runDays: List<Int>,
        count: Int,
        excludeDays: List<Int> = emptyList(),
    ): List<Int> {
        if (count <= 0) return emptyList()
        val preferredOrder = listOf(6, 5, 3, 1, 2, 4, 7) // Sa, Fr, Mi, Mo bevorzugt
        val blocked = (runDays + excludeDays).toSet()
        val chosen = mutableListOf<Int>()
        for (d in preferredOrder) {
            if (chosen.size >= count) break
            if (d !in blocked) chosen.add(d)
        }
        for (d in preferredOrder) {
            if (chosen.size >= count) break
            if (d !in chosen && d !in excludeDays) chosen.add(d)
        }
        for (d in preferredOrder) {
            if (chosen.size >= count) break
            if (d !in chosen) chosen.add(d)
        }
        return chosen.sorted()
    }

    fun estimateBaselineWeeklyMinutes(
        recentActivities: List<GarminActivity>,
        sessionsPerWeek: Int,
        referenceDate: LocalDate = LocalDate.now(),
    ): Int {
        val fallback = when (sessionsPerWeek.coerceIn(2, 6)) {
            2 -> 95
            3 -> 130
            4 -> 175
            5 -> 220
            else -> 260
        }
        val recentRuns = recentActivities.filter { act ->
            val sport = act.sportType.uppercase()
            val isRun = sport.contains("RUN") && !sport.contains("WALK") && !sport.contains("HIKE")
            if (!isRun) return@filter false
            val actDate = runCatching { LocalDate.parse(act.date) }.getOrNull() ?: return@filter false
            val daysAgo = ChronoUnit.DAYS.between(actDate, referenceDate)
            daysAgo in 0..28
        }
        if (recentRuns.isEmpty()) return fallback

        val totalMinutes = recentRuns.sumOf { (it.movingDurationSeconds.takeIf { s -> s > 60 } ?: it.durationSeconds) / 60.0 }
        val weeklyAvg = (totalMinutes / 4.0).roundToInt()
        val blended = if (weeklyAvg < 60) fallback else ((weeklyAvg * 0.7f) + (fallback * 0.3f)).roundToInt()
        return blended.coerceIn(100, 420)
    }

    fun estimateBaselineWeeklyCyclingMinutes(
        recentActivities: List<GarminActivity>,
        sessionsPerWeek: Int,
        referenceDate: LocalDate = LocalDate.now(),
    ): Int {
        val fallback = when (sessionsPerWeek.coerceIn(2, 6)) {
            2 -> 140
            3 -> 210
            4 -> 270
            5 -> 330
            else -> 390
        }
        val recentRides = recentActivities.filter { act ->
            val s = act.sportType.uppercase()
            val isBike = s.contains("CYCL") || s.contains("BIKE") || s.contains("RIDE")
            if (!isBike) return@filter false
            val actDate = runCatching { LocalDate.parse(act.date) }.getOrNull() ?: return@filter false
            ChronoUnit.DAYS.between(actDate, referenceDate) in 0..28
        }
        if (recentRides.isEmpty()) return fallback
        val totalMin = recentRides.sumOf { (it.movingDurationSeconds.takeIf { s -> s > 60 } ?: it.durationSeconds) / 60.0 }
        val weeklyAvg = (totalMin / 4.0).roundToInt()
        val blended = if (weeklyAvg < 90) fallback else ((weeklyAvg * 0.7f) + (fallback * 0.3f)).roundToInt()
        return blended.coerceIn(120, 720)
    }

    fun estimateDefaultCyclingFtp(
        recentActivities: List<GarminActivity>,
        fallback: Int = 220,
    ): Int {
        val bestPower = recentActivities
            .filter { act ->
                val s = act.sportType.uppercase()
                (s.contains("CYCL") || s.contains("BIKE") || s.contains("RIDE")) && act.durationSeconds >= 1200
            }
            .take(10)
            .mapNotNull { it.normPowerWatts.takeIf { p -> p >= 100 } ?: it.avgPowerWatts.takeIf { p -> p >= 100 } }
            .maxOrNull() ?: return fallback.coerceIn(100, 500)
        return (bestPower * 0.95f).roundToInt().coerceIn(120, 450)
    }

    fun estimateDefaultTargetTimeMinutes(
        goalDistance: PlanGoalDistance,
        paceZones: DynamicPaceZones,
    ): Int? {
        if (goalDistance.primarySport == PlanPrimarySport.CYCLING ||
            goalDistance == PlanGoalDistance.GENERAL_FITNESS ||
            goalDistance == PlanGoalDistance.SPEED_OPEN_END ||
            goalDistance.distanceKm <= 0f
        ) return null
        val mul = when (goalDistance) {
            PlanGoalDistance.FIVE_K -> 0.96f
            PlanGoalDistance.TEN_K -> 1.00f
            PlanGoalDistance.HALF_MARATHON -> 1.05f
            PlanGoalDistance.MARATHON -> 1.12f
            else -> 1.05f
        }
        val rawMin = (goalDistance.distanceKm * paceZones.thresholdPaceSecKm * mul) / 60f
        return (((rawMin + 2.5f) / 5f).toInt() * 5).coerceAtLeast(15)
    }

    fun formatDurationHoursMin(minutes: Int): String {
        val safe = minutes.coerceAtLeast(1)
        return if (safe >= 60) {
            "${safe / 60}:${String.format(Locale.US, "%02d", safe % 60)} Std."
        } else {
            "$safe Min."
        }
    }

    private fun estimateCurrentWeeklyRunKm(
        recentActivities: List<GarminActivity>,
        referenceDate: LocalDate = LocalDate.now(),
    ): Float {
        val km = recentActivities.filter { act ->
            val sport = act.sportType.uppercase()
            val isRun = sport.contains("RUN") && !sport.contains("WALK") && !sport.contains("HIKE")
            if (!isRun) return@filter false
            val actDate = runCatching { LocalDate.parse(act.date) }.getOrNull() ?: return@filter false
            ChronoUnit.DAYS.between(actDate, referenceDate) in 0..28
        }.sumOf { (it.distanceMeters / 1000f).toDouble() }.toFloat()
        return km / 4f
    }

    /**
     * Vickers & Vertosick (2016): volumenabhängiger Riegel-Exponent.
     * Bei geringerem Wochenumfang fällt die Leistungsfähigkeit über HM/Marathon steiler ab.
     */
    private fun vickersExponent(goalDistance: PlanGoalDistance, weeklyKm: Float): Float = when (goalDistance) {
        PlanGoalDistance.FIVE_K, PlanGoalDistance.TEN_K -> 1.06f
        PlanGoalDistance.HALF_MARATHON -> when {
            weeklyKm >= 45f -> 1.065f
            weeklyKm >= 30f -> 1.065f + ((45f - weeklyKm) / 15f) * 0.015f
            else -> (1.080f + ((30f - weeklyKm).coerceAtLeast(0f) / 30f) * 0.025f).coerceIn(1.065f, 1.105f)
        }
        PlanGoalDistance.MARATHON -> when {
            weeklyKm >= 70f -> 1.085f
            weeklyKm >= 45f -> 1.085f + ((70f - weeklyKm) / 25f) * 0.030f
            else -> (1.115f + ((45f - weeklyKm).coerceAtLeast(0f) / 45f) * 0.060f).coerceIn(1.085f, 1.175f)
        }
        else -> 1.07f
    }

    /**
     * Berechnet den aeroben Drift (Cardiac Drift / Decoupling in %) zwischen 1. und 2. Laufhälfte
     * aus realen Splits flacher Dauerläufe (>=40 Min., >=6 km, <=25 hm/km) der letzten 90 Tage.
     * Gibt null zurück, falls keine geeigneten Läufe vorliegen (keine synthetischen Schätzwerte).
     */
    private fun computeAerobicDecouplingPct(
        recentActivities: List<GarminActivity>,
        referenceDate: LocalDate = LocalDate.now(),
    ): Pair<Float, Int>? {
        val candidates = recentActivities.filter { act ->
            val sport = act.sportType.uppercase()
            val isRun = sport.contains("RUN") && !sport.contains("WALK") && !sport.contains("HIKE")
            if (!isRun || act.durationSeconds < 2400 || act.distanceMeters < 6000f || act.splits.size < 4) return@filter false
            val elevPerKm = act.elevationGainMeters.toFloat() / (act.distanceMeters / 1000f).coerceAtLeast(1f)
            if (elevPerKm > 25f) return@filter false
            val actDate = runCatching { LocalDate.parse(act.date) }.getOrNull() ?: return@filter false
            ChronoUnit.DAYS.between(actDate, referenceDate) in 0..90
        }.sortedByDescending { it.date }.take(5)

        val drifts = candidates.mapNotNull { act ->
            val half = act.splits.size / 2
            val firstHalf = act.splits.subList(0, half)
            val secondHalf = act.splits.subList(half, act.splits.size)

            fun halfEff(splits: List<ActivitySplit>): Float? {
                val totalDur = splits.sumOf { it.durationSeconds }.toFloat()
                val totalDist = splits.sumOf { it.distanceMeters.toDouble() }.toFloat()
                if (totalDur <= 0f || totalDist <= 0f) return null
                val hrWeighted = splits.sumOf { (it.avgHeartRate * it.durationSeconds).toDouble() }.toFloat() / totalDur
                if (hrWeighted < 115f) return null
                return (totalDist / totalDur) / hrWeighted
            }

            val eff1 = halfEff(firstHalf) ?: return@mapNotNull null
            val eff2 = halfEff(secondHalf) ?: return@mapNotNull null
            if (eff1 <= 0f) return@mapNotNull null
            (((eff1 - eff2) / eff1) * 100f).coerceIn(-5f, 20f)
        }

        if (drifts.isEmpty()) return null
        return drifts.average().toFloat() to drifts.size
    }

    private fun endSentence(text: String): String =
        if (text.endsWith(".") || text.endsWith("!") || text.endsWith("?")) text else "$text."

    /**
     * Wissenschaftlich fundierter Forecast (v2):
     * - Daniels / Swain: dynamische Schwellenpace (%HRR + GAP) & VO2max Diminishing Returns
     * - Vickers & Vertosick (2016): volumenabhängiger Riegel-Exponent für HM & Marathon
     * - Banister (1975): Volumen-Delta (Ist vs. geplanter Peak) als Anpassungsreiz
     * - Maunder / Jones (2021/2024): Cardiac Drift aus realen Long-Run-Splits
     */
    fun forecastPlanPerformance(
        goalDistance: PlanGoalDistance,
        totalWeeks: Int,
        sessionsPerWeek: Int,
        paceZones: DynamicPaceZones,
        cyclingSessionsPerWeek: Int = 0,
        strengthSessionsPerWeek: Int = 0,
        progressionStyle: PlanProgressionStyle = PlanProgressionStyle.PROGRESSIVE,
        difficultyLevel: PlanDifficultyLevel = PlanDifficultyLevel.BALANCED,
        focusPriority: PlanFocusPriority = PlanFocusPriority.BALANCED,
        constraintNote: String = "",
        targetTimeMinutes: Int? = null,
        isOpenEnd: Boolean = false,
        todayHealth: DailyHealthSummary? = null,
        recentActivities: List<GarminActivity> = emptyList(),
        cyclingDurationMinutes: Int = 75,
    ): PlanPerformanceForecast {
        val lt = paceZones.thresholdPaceSecKm.coerceIn(200, 420)
        val safeSessions = sessionsPerWeek.coerceIn(2, 6)
        val safeCycling = cyclingSessionsPerWeek.coerceIn(0, 2)
        val safeStrength = strengthSessionsPerWeek.coerceIn(0, 2)
        val injurySafe = isInjurySensitive(focusPriority, constraintNote)

        // Echtes Ist-Volumen vs. geplantes Peak-Volumen (konsistent mit generatePeriodizedPlan)
        val baselineWeeklyMin = estimateBaselineWeeklyMinutes(recentActivities, safeSessions)
        val basePeakCap = when (goalDistance) {
            PlanGoalDistance.FIVE_K -> (safeSessions * 52).coerceIn(140, 290)
            PlanGoalDistance.TEN_K -> (safeSessions * 58).coerceIn(160, 320)
            PlanGoalDistance.HALF_MARATHON -> (safeSessions * 65).coerceIn(180, 360)
            PlanGoalDistance.MARATHON -> (safeSessions * 78).coerceIn(240, 440)
            PlanGoalDistance.GENERAL_FITNESS -> (safeSessions * 55).coerceIn(150, 300)
            PlanGoalDistance.SPEED_OPEN_END -> (safeSessions * 60).coerceIn(170, 330)
            else -> (safeSessions * 60).coerceIn(170, 330)
        }
        val diffCapMul = when (difficultyLevel) {
            PlanDifficultyLevel.RELAXED -> 0.88f
            PlanDifficultyLevel.BALANCED -> 1.00f
            PlanDifficultyLevel.CHALLENGING -> 1.08f
        }
        val peakCap = (basePeakCap * diffCapMul * if (injurySafe) 0.90f else 1.0f).roundToInt()
        val baseGrowthMul = when (difficultyLevel) {
            PlanDifficultyLevel.RELAXED -> 1.25f
            PlanDifficultyLevel.BALANCED -> 1.42f
            PlanDifficultyLevel.CHALLENGING -> 1.55f
        }
        val growthMul = if (injurySafe) baseGrowthMul.coerceAtMost(1.30f) else baseGrowthMul
        val plannedPeakMin = if (progressionStyle == PlanProgressionStyle.LINEAR) {
            baselineWeeklyMin
        } else {
            (baselineWeeklyMin * growthMul).roundToInt()
                .coerceIn(baselineWeeklyMin + 20, peakCap.coerceAtLeast(baselineWeeklyMin + 20))
        }

        val realWeeklyKm = estimateCurrentWeeklyRunKm(recentActivities)
        val avgEasySecKm = (lt * 1.14f).coerceAtLeast(220f)
        val currentWeeklyKm = if (realWeeklyKm >= 5f) realWeeklyKm else (baselineWeeklyMin * 60f) / avgEasySecKm
        val runPeakKm = (plannedPeakMin * 60f) / avgEasySecKm
        val cyclingEqKm = 0.25f * safeCycling * (cyclingDurationMinutes.coerceIn(45, 180) / 60f) * 10f
        val plannedPeakKm = (runPeakKm + cyclingEqKm).coerceAtLeast(currentWeeklyKm)

        // Aktuelles Wettkampfniveau via Riegel/Vickers aus Schwellenpace + Ist-Umfang
        val curr10kFloat = (10f * lt * 0.995f) / 60f
        val curr5k = (curr10kFloat * (5.0 / 10.0).pow(1.06)).roundToInt().coerceAtLeast(15)
        val curr10k = curr10kFloat.roundToInt().coerceAtLeast(31)
        val currHm = (curr10kFloat * (21.1 / 10.0).pow(vickersExponent(PlanGoalDistance.HALF_MARATHON, currentWeeklyKm).toDouble())).roundToInt().coerceAtLeast(65)
        val currMara = (curr10kFloat * (42.2 / 10.0).pow(vickersExponent(PlanGoalDistance.MARATHON, currentWeeklyKm).toDouble())).roundToInt().coerceAtLeast(135)

        val currentDistanceMin = when (goalDistance) {
            PlanGoalDistance.FIVE_K -> curr5k
            PlanGoalDistance.TEN_K -> curr10k
            PlanGoalDistance.HALF_MARATHON -> currHm
            PlanGoalDistance.MARATHON -> currMara
            else -> null
        }

        // Physiologische Schwellen-Anpassung (VO2max Diminishing Returns + Banister Volumen-Delta)
        val baseWeeklyRate = when (safeSessions) {
            2 -> 0.22f
            3 -> 0.34f
            4 -> 0.44f
            5 -> 0.52f
            else -> 0.58f
        }
        val crossBonus = (0.05f * safeCycling) + (0.03f * safeStrength)
        val diffMul = when (difficultyLevel) {
            PlanDifficultyLevel.RELAXED -> 0.78f
            PlanDifficultyLevel.BALANCED -> 1.00f
            PlanDifficultyLevel.CHALLENGING -> 1.16f
        }
        val progMul = when (progressionStyle) {
            PlanProgressionStyle.PROGRESSIVE -> 1.00f
            PlanProgressionStyle.LINEAR -> 0.72f
        }
        val injuryMul = if (injurySafe) 0.82f else 1.0f

        val vo2 = todayHealth?.vo2MaxRunning ?: 0f
        val vo2Factor = if (vo2 in 30f..75f) (1.18f - (vo2 - 35f) * 0.011f).coerceIn(0.76f, 1.15f) else 1.0f
        val volRatio = (plannedPeakMin.toFloat() / baselineWeeklyMin.coerceAtLeast(60).toFloat()).coerceIn(0.75f, 1.80f)
        val volFactor = (0.85f + (volRatio - 0.80f) * 0.45f).coerceIn(0.82f, 1.15f)

        val weeklyRate = (baseWeeklyRate + crossBonus) * diffMul * progMul * injuryMul * vo2Factor * volFactor
        val w = if (isOpenEnd) 12 else totalWeeks.coerceIn(4, 24)
        val effWeeks = (w * 0.85f).coerceAtMost(18f) + (w - 18).coerceAtLeast(0) * 0.35f

        val midLtGainPct = (weeklyRate * effWeeks).coerceIn(1.0f, 10.5f)
        val projLt = (lt * (1f - midLtGainPct / 100f)).roundToInt().coerceIn(195, lt)

        // Aerobe Haltbarkeit / Cardiac Drift aus realen Splits (nur HM & Marathon)
        val driftInfo = computeAerobicDecouplingPct(recentActivities)
        val driftPct = driftInfo?.first
        val durabilityMul = if (
            driftPct != null &&
            (goalDistance == PlanGoalDistance.HALF_MARATHON || goalDistance == PlanGoalDistance.MARATHON)
        ) {
            when {
                driftPct < 4.0f -> 0.995f
                driftPct <= 7.5f -> 1.000f
                else -> 1f + ((driftPct - 7.5f) * 0.004f).coerceAtMost(0.025f)
            }
        } else {
            1.000f
        }

        val proj10kFloat = (10f * projLt * 0.995f) / 60f
        val proj5k = (proj10kFloat * (5.0 / 10.0).pow(1.06)).roundToInt().coerceAtLeast(14)
        val proj10k = proj10kFloat.roundToInt().coerceAtLeast(29)
        val projHmRaw = (proj10kFloat * (21.1 / 10.0).pow(vickersExponent(PlanGoalDistance.HALF_MARATHON, plannedPeakKm).toDouble())).toFloat()
        val projHm = (projHmRaw * (if (goalDistance == PlanGoalDistance.HALF_MARATHON) durabilityMul else 1f)).roundToInt().coerceAtLeast(62)

        // Projektion für Zieldistanz mit Anti-Double-Counting-Kappung
        val projMidRaw = currentDistanceMin?.let {
            val base = when (goalDistance) {
                PlanGoalDistance.FIVE_K -> proj5k.toFloat()
                PlanGoalDistance.TEN_K -> proj10k.toFloat()
                PlanGoalDistance.HALF_MARATHON -> projHmRaw * durabilityMul
                PlanGoalDistance.MARATHON -> (proj10kFloat * (42.2 / 10.0).pow(vickersExponent(PlanGoalDistance.MARATHON, plannedPeakKm).toDouble())).toFloat() * durabilityMul
                else -> it.toFloat()
            }
            base
        }
        val netGainPct = if (currentDistanceMin != null && projMidRaw != null) {
            (((currentDistanceMin - projMidRaw) / currentDistanceMin.toFloat()) * 100f).coerceIn(0.8f, 11.5f)
        } else {
            midLtGainPct
        }
        val lowGainPct = (netGainPct * 0.75f).coerceAtLeast(0.5f)
        val highGainPct = (netGainPct * 1.25f).coerceAtMost(13.5f)

        val projMid = currentDistanceMin?.let { (it * (1f - netGainPct / 100f)).roundToInt().coerceAtLeast(14) }
        val projFast = currentDistanceMin?.let { (it * (1f - highGainPct / 100f)).roundToInt().coerceAtLeast(14) }
        val projCons = currentDistanceMin?.let { (it * (1f - lowGainPct / 100f)).roundToInt().coerceAtLeast(14) }

        val modelFactors = buildList {
            val vo2Part = if (vo2 in 30f..75f) " · VO2max ${vo2.roundToInt()}" else ""
            add("Schwelle ${paceZones.formatPace(lt)} /km$vo2Part")
            add("Volumen ~${currentWeeklyKm.roundToInt()} → ~${plannedPeakKm.roundToInt()} km/Wo. (Vickers/Banister)")
            if (driftInfo != null) {
                add("Aerobe Haltbarkeit: ${String.format(Locale.GERMANY, "%.1f", driftInfo.first)} % Drift (${driftInfo.second} Läufe)")
            }
        }

        val hasTarget = !isOpenEnd && targetTimeMinutes != null && targetTimeMinutes > 0 &&
            currentDistanceMin != null && projFast != null && projCons != null && projMid != null
        val (tier, headline, detail) = if (hasTarget) {
            val tgt = targetTimeMinutes
            val requiredPct = (((currentDistanceMin - tgt).toFloat() / currentDistanceMin.toFloat()) * 100f).coerceAtLeast(0f)
            val rangeStr = "${formatDurationHoursMin(projFast)} – ${formatDurationHoursMin(projCons)}"
            val currStr = formatDurationHoursMin(currentDistanceMin)
            when {
                tgt >= projFast -> Triple(
                    GoalRealismTier.REALISTIC,
                    "Realistisch im grünen Bereich",
                    endSentence("Aktuelles Niveau ca. $currStr → realistischer Zielkorridor nach $w Wo.: $rangeStr"),
                )
                tgt >= (projFast * 0.96f).roundToInt() -> Triple(
                    GoalRealismTier.AMBITIOUS,
                    "Ambitioniert, aber machbar",
                    "Fordert ca. ${String.format(Locale.GERMANY, "%.1f", requiredPct)} % Steigerung. Realistische Prognose: $rangeStr — saubere Konstanz nötig.",
                )
                else -> Triple(
                    GoalRealismTier.UNREALISTIC,
                    "Aktuell unrealistisch (${formatDurationHoursMin(tgt)})",
                    "Das wären ca. ${String.format(Locale.GERMANY, "%.1f", requiredPct)} % Sprung in $w Wo. (zu hohes Überlastungsrisiko). Realistisch: ${endSentence(rangeStr)} Trainingspaces bleiben sicher an deinem echten Niveau verankert.",
                )
            }
        } else if (currentDistanceMin != null && projFast != null && projCons != null) {
            Triple(
                null,
                "Prognose nach $w Wochen",
                "Aktuell ca. ${formatDurationHoursMin(currentDistanceMin)} → Korridor ${formatDurationHoursMin(projFast)} – ${formatDurationHoursMin(projCons)} (+${String.format(Locale.GERMANY, "%.1f", lowGainPct)}–${String.format(Locale.GERMANY, "%.1f", highGainPct)} %).",
            )
        } else {
            Triple(
                null,
                "Prognose nach $w Wochen (Open-End)",
                endSentence("Schwellenpace ${paceZones.formatPace(lt)} → ca. ${paceZones.formatPace(projLt)} /km · 10 km ca. ${formatDurationHoursMin(proj10k)} · HM ca. ${formatDurationHoursMin(projHm)}"),
            )
        }

        return PlanPerformanceForecast(
            currentThresholdPaceSecKm = lt,
            projectedThresholdPaceSecKm = projLt,
            improvementPctLow = lowGainPct,
            improvementPctHigh = highGainPct,
            currentDistanceMinutes = currentDistanceMin,
            projectedFastMinutes = projFast,
            projectedConservativeMinutes = projCons,
            projectedMidMinutes = projMid,
            current5kMinutes = curr5k,
            projected5kMinutes = proj5k,
            current10kMinutes = curr10k,
            projected10kMinutes = proj10k,
            currentHmMinutes = currHm,
            projectedHmMinutes = projHm,
            realismTier = tier,
            realismHeadline = headline,
            realismDetail = detail,
            modelFactors = modelFactors,
            aerobicDriftPct = driftPct,
        )
    }

    private fun formatTargetPace(goalDistance: PlanGoalDistance, targetTimeMinutes: Int?): String? {
        if (targetTimeMinutes == null || targetTimeMinutes <= 0 || goalDistance.distanceKm <= 0f) return null
        val secPerKm = ((targetTimeMinutes * 60f) / goalDistance.distanceKm).roundToInt()
        return String.format(Locale.US, "%d:%02d /km", secPerKm / 60, secPerKm % 60)
    }

    private fun isInjurySensitive(focusPriority: PlanFocusPriority, constraintNote: String): Boolean {
        if (focusPriority == PlanFocusPriority.INJURY_SAFE) return true
        val lower = constraintNote.lowercase()
        return listOf("bandscheibe", "rücken", "knie", "verletz", "schmerz", "reha", "vorfall", "achilles", "sehne")
            .any { it in lower }
    }

    fun generatePeriodizedPlan(
        name: String,
        goalDistance: PlanGoalDistance,
        raceDate: LocalDate,
        totalWeeks: Int,
        sessionsPerWeek: Int,
        trainingDays: List<Int>,
        longRunDay: Int,
        todayHealth: DailyHealthSummary,
        recentActivities: List<GarminActivity>,
        thresholdOverrideSecKm: Int = 0,
        goalAmbition: PlanGoalAmbition = PlanGoalAmbition.FITNESS,
        targetTimeMinutes: Int? = null,
        terrainProfile: PlanTerrainProfile = PlanTerrainProfile.FLAT,
        focusPriority: PlanFocusPriority = PlanFocusPriority.BALANCED,
        constraintNote: String = "",
        cyclingSessionsPerWeek: Int = 0,
        cyclingDays: List<Int> = emptyList(),
        cyclingDurationMinutes: Int = 75,
        strengthSessionsPerWeek: Int = 0,
        strengthDays: List<Int> = emptyList(),
        isOpenEnd: Boolean = false,
        progressionStyle: PlanProgressionStyle = PlanProgressionStyle.PROGRESSIVE,
        difficultyLevel: PlanDifficultyLevel = PlanDifficultyLevel.BALANCED,
        primarySport: PlanPrimarySport = PlanPrimarySport.RUNNING,
        cyclingGuidanceMode: CyclingGuidanceMode = CyclingGuidanceMode.HEART_RATE,
        ftpWatts: Int = 220,
        crossRunSessionsPerWeek: Int = 0,
        crossRunDays: List<Int> = emptyList(),
        crossRunDurationMinutes: Int = 40,
    ): GeneratedPlanResult {
        val effectivePrimarySport = if (goalDistance.primarySport == PlanPrimarySport.CYCLING) {
            PlanPrimarySport.CYCLING
        } else {
            primarySport
        }
        if (effectivePrimarySport == PlanPrimarySport.CYCLING) {
            return generatePureCyclingPlan(
                name = name,
                goalDistance = goalDistance,
                raceDate = raceDate,
                totalWeeks = totalWeeks,
                sessionsPerWeek = sessionsPerWeek,
                trainingDays = trainingDays,
                longRideDay = longRunDay,
                todayHealth = todayHealth,
                recentActivities = recentActivities,
                thresholdOverrideSecKm = thresholdOverrideSecKm,
                goalAmbition = goalAmbition,
                terrainProfile = terrainProfile,
                focusPriority = focusPriority,
                constraintNote = constraintNote,
                strengthSessionsPerWeek = strengthSessionsPerWeek,
                strengthDays = strengthDays,
                isOpenEnd = isOpenEnd || goalDistance == PlanGoalDistance.BIKE_OPEN_END,
                progressionStyle = progressionStyle,
                difficultyLevel = difficultyLevel,
                cyclingGuidanceMode = cyclingGuidanceMode,
                ftpWatts = ftpWatts.coerceIn(100, 500),
                crossRunSessionsPerWeek = crossRunSessionsPerWeek,
                crossRunDays = crossRunDays,
                crossRunDurationMinutes = crossRunDurationMinutes,
            )
        }
        val today = LocalDate.now()
        val effectiveOpenEnd = isOpenEnd || goalDistance == PlanGoalDistance.SPEED_OPEN_END
        val safeWeeks = if (effectiveOpenEnd) 12 else totalWeeks.coerceIn(goalDistance.minWeeks, goalDistance.maxWeeks)
        val safeSessions = sessionsPerWeek.coerceIn(2, 6)
        val normalizedDays = normalizeTrainingDays(trainingDays, safeSessions, longRunDay)
        val effectiveLongRunDay = if (normalizedDays.contains(longRunDay)) longRunDay else normalizedDays.last()
        val safeCyclingCount = cyclingSessionsPerWeek.coerceIn(0, 2)
        val safeCyclingDuration = cyclingDurationMinutes.coerceIn(45, 180)
        val normalizedCyclingDays = if (safeCyclingCount > 0) {
            val valid = cyclingDays.filter { it in 1..7 }.distinct().sorted()
            if (valid.size == safeCyclingCount) valid
            else suggestCrossTrainingDays(normalizedDays, safeCyclingCount)
        } else emptyList()
        val safeStrengthCount = strengthSessionsPerWeek.coerceIn(0, 2)
        val normalizedStrengthDays = if (safeStrengthCount > 0) {
            val valid = strengthDays.filter { it in 1..7 }.distinct().sorted()
            if (valid.size == safeStrengthCount) valid
            else suggestCrossTrainingDays(normalizedDays, safeStrengthCount, excludeDays = normalizedCyclingDays)
        } else emptyList()

        val planId = "plan-${UUID.randomUUID().toString().take(8)}"
        val createdAtStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
        val floors = todayHealth.hrZoneFloors
        val maxHr = todayHealth.maxHrConfigured
        val paceZones = calculateDynamicPaceZones(
            todayHealth = todayHealth,
            recentActivities = recentActivities,
            thresholdOverrideSecKm = thresholdOverrideSecKm,
        )

        val planStartMonday = if (effectiveOpenEnd) {
            today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        } else {
            raceDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks((safeWeeks - 1).toLong())
        }
        val effectiveRaceDate = if (effectiveOpenEnd) {
            planStartMonday.plusWeeks((safeWeeks - 1).toLong()).plusDays(6)
        } else {
            raceDate
        }
        val allocation = calculatePhaseAllocation(safeWeeks, goalDistance)

        val injurySafe = isInjurySensitive(focusPriority, constraintNote)
        val isHillyOrTrail = terrainProfile == PlanTerrainProfile.HILLY || terrainProfile == PlanTerrainProfile.TRAIL
        val forecast = forecastPlanPerformance(
            goalDistance = goalDistance,
            totalWeeks = safeWeeks,
            sessionsPerWeek = safeSessions,
            paceZones = paceZones,
            cyclingSessionsPerWeek = safeCyclingCount,
            strengthSessionsPerWeek = safeStrengthCount,
            progressionStyle = progressionStyle,
            difficultyLevel = difficultyLevel,
            focusPriority = focusPriority,
            constraintNote = constraintNote,
            targetTimeMinutes = if (goalAmbition == PlanGoalAmbition.TARGET_TIME && !effectiveOpenEnd) targetTimeMinutes else null,
            isOpenEnd = effectiveOpenEnd,
            todayHealth = todayHealth,
            recentActivities = recentActivities,
            cyclingDurationMinutes = safeCyclingDuration,
        )
        // Sicherheitsnetz: Unrealistische Wunschzeiten (z.B. HM in 1:00 h) niemals als Trainingspace vorgeben!
        val safeTargetMinutesForPacing = if (forecast.realismTier == GoalRealismTier.UNREALISTIC) {
            forecast.projectedMidMinutes
        } else {
            targetTimeMinutes
        }
        val targetPaceText = if (goalAmbition == PlanGoalAmbition.TARGET_TIME && !effectiveOpenEnd) {
            formatTargetPace(goalDistance, safeTargetMinutesForPacing)
        } else null

        val baselineMinutes = estimateBaselineWeeklyMinutes(recentActivities, safeSessions, today)
        val basePeakCap = when (goalDistance) {
            PlanGoalDistance.FIVE_K -> (safeSessions * 52).coerceIn(140, 290)
            PlanGoalDistance.TEN_K -> (safeSessions * 58).coerceIn(160, 320)
            PlanGoalDistance.HALF_MARATHON -> (safeSessions * 65).coerceIn(180, 360)
            PlanGoalDistance.MARATHON -> (safeSessions * 78).coerceIn(240, 440)
            PlanGoalDistance.GENERAL_FITNESS -> (safeSessions * 55).coerceIn(150, 300)
            PlanGoalDistance.SPEED_OPEN_END -> (safeSessions * 60).coerceIn(170, 330)
            else -> (safeSessions * 60).coerceIn(170, 330)
        }
        val diffCapMul = when (difficultyLevel) {
            PlanDifficultyLevel.RELAXED -> 0.88f
            PlanDifficultyLevel.BALANCED -> 1.00f
            PlanDifficultyLevel.CHALLENGING -> 1.08f
        }
        val peakCap = (basePeakCap * diffCapMul * if (injurySafe) 0.90f else 1.0f).roundToInt()
        val baseGrowthMultiplier = when (difficultyLevel) {
            PlanDifficultyLevel.RELAXED -> 1.25f
            PlanDifficultyLevel.BALANCED -> 1.42f
            PlanDifficultyLevel.CHALLENGING -> 1.55f
        }
        val growthMultiplier = if (injurySafe) baseGrowthMultiplier.coerceAtMost(1.30f) else baseGrowthMultiplier
        val isLinear = progressionStyle == PlanProgressionStyle.LINEAR
        val peakTargetMinutes = if (isLinear) {
            baselineMinutes
        } else {
            (baselineMinutes * growthMultiplier).roundToInt()
                .coerceIn(baselineMinutes + 20, peakCap.coerceAtLeast(baselineMinutes + 20))
        }

        // Build per-week phase & deload flags first
        val weekPhases = if (effectiveOpenEnd) {
            // Fortlaufende 4-Wochen 3:1 Mesozyklen: Basis (W1–4) → Aufbau (W5–8) → Speed/Peak (W9–12), kein Taper
            (1..safeWeeks).map { w ->
                when (((w - 1) / 4) % 3) {
                    0 -> TrainingPhase.BASE
                    1 -> TrainingPhase.BUILD
                    else -> TrainingPhase.PEAK
                }
            }
        } else {
            (1..safeWeeks).map { w ->
                when {
                    w <= allocation.baseWeeks -> TrainingPhase.BASE
                    w <= allocation.baseWeeks + allocation.buildWeeks -> TrainingPhase.BUILD
                    w <= allocation.baseWeeks + allocation.buildWeeks + allocation.peakWeeks -> TrainingPhase.PEAK
                    else -> TrainingPhase.TAPER
                }
            }
        }
        val deloadFlags = (1..safeWeeks).map { w ->
            val phase = weekPhases[w - 1]
            val nextIsTaper = !effectiveOpenEnd && w < safeWeeks && weekPhases[w] == TrainingPhase.TAPER
            phase != TrainingPhase.TAPER && !nextIsTaper && (w % 4 == 0)
        }

        // Progressive or linear load curve (never >10% jump between load weeks)
        val loadWeekIndices = (1..safeWeeks).filter { weekPhases[it - 1] != TrainingPhase.TAPER && !deloadFlags[it - 1] }
        val weekTargetMinutes = IntArray(safeWeeks)
        var currentLoadMin = baselineMinutes.toFloat()
        val loadSteps = (loadWeekIndices.size - 1).coerceAtLeast(1)
        val baseMaxGrowthRate = when (difficultyLevel) {
            PlanDifficultyLevel.RELAXED -> 1.045f
            PlanDifficultyLevel.BALANCED -> 1.075f
            PlanDifficultyLevel.CHALLENGING -> 1.095f
        }
        val maxGrowthRate = if (injurySafe) baseMaxGrowthRate.coerceAtMost(1.05f) else baseMaxGrowthRate
        val growthFactor = if (isLinear) {
            1.0f
        } else {
            (peakTargetMinutes.toDouble() / baselineMinutes.toDouble()).coerceAtLeast(1.0)
                .pow(1.0 / loadSteps.toDouble())
                .toFloat().coerceIn(1.0f, maxGrowthRate)
        }

        for (w in 1..safeWeeks) {
            val idx = w - 1
            val phase = weekPhases[idx]
            val isDeload = deloadFlags[idx]
            val deloadMul = if (isLinear) 0.82f else 0.75f
            weekTargetMinutes[idx] = when {
                phase == TrainingPhase.TAPER -> {
                    val taperPos = w - (safeWeeks - allocation.taperWeeks) // 1..taperWeeks
                    val isRaceWeek = (w == safeWeeks)
                    when {
                        isRaceWeek -> (peakTargetMinutes * 0.45f).roundToInt().coerceAtLeast(70)
                        taperPos == 1 -> (peakTargetMinutes * 0.72f).roundToInt()
                        else -> (peakTargetMinutes * 0.58f).roundToInt()
                    }
                }
                isDeload -> (currentLoadMin * deloadMul).roundToInt().coerceAtLeast(90)
                else -> {
                    val valInt = currentLoadMin.roundToInt().coerceAtMost(peakTargetMinutes)
                    currentLoadMin = (currentLoadMin * growthFactor).coerceAtMost(peakTargetMinutes.toFloat())
                    valInt
                }
            }
        }

        val allPlannedWorkouts = mutableListOf<PlannedWorkout>()
        val weekSummaries = mutableListOf<TrainingPlanWeekSummary>()
        val phaseCounters = mutableMapOf<TrainingPhase, Int>()

        for (w in 1..safeWeeks) {
            val idx = w - 1
            val phase = weekPhases[idx]
            val isDeload = deloadFlags[idx]
            val phaseWeekIdx = phaseCounters.getOrDefault(phase, 0)
            if (!isDeload) {
                phaseCounters[phase] = phaseWeekIdx + 1
            }
            val isRaceWeek = !effectiveOpenEnd && (w == safeWeeks && goalDistance != PlanGoalDistance.GENERAL_FITNESS)
            val weekMonday = planStartMonday.plusWeeks(idx.toLong())
            val weekSunday = weekMonday.plusDays(6)
            val targetMin = weekTargetMinutes[idx]

            val runWeekWorkouts = buildWeekWorkouts(
                planId = planId,
                planName = name.ifBlank { goalDistance.label },
                goalDistance = goalDistance,
                weekNumber = w,
                phaseWeekIdx = phaseWeekIdx,
                totalWeeks = safeWeeks,
                weekMonday = weekMonday,
                raceDate = effectiveRaceDate,
                phase = phase,
                isDeload = isDeload,
                isRaceWeek = isRaceWeek,
                targetWeekMinutes = targetMin,
                trainingDays = normalizedDays,
                longRunDay = effectiveLongRunDay,
                paceZones = paceZones,
                floors = floors,
                maxHr = maxHr,
                createdAt = createdAtStr,
                today = today,
                goalAmbition = goalAmbition,
                targetPaceText = targetPaceText,
                isHillyOrTrail = isHillyOrTrail,
                injurySafe = injurySafe,
                focusPriority = focusPriority,
                difficultyLevel = difficultyLevel,
            )

            // Cross-Training: Rennrad-Ausfahrten (mit physiologischem -5 bpm Rad-HF-Offset)
            val cyclingWeekWorkouts = buildWeekCyclingWorkouts(
                planId = planId,
                weekNumber = w,
                weekMonday = weekMonday,
                raceDate = effectiveRaceDate,
                phase = phase,
                isDeload = isDeload,
                isRaceWeek = isRaceWeek,
                cyclingDays = normalizedCyclingDays,
                baseDurationMin = safeCyclingDuration,
                floors = floors,
                maxHr = maxHr,
                createdAt = createdAtStr,
                today = today,
                injurySafe = injurySafe,
                goalAmbition = goalAmbition,
            )

            // Läuferspezifische Kraft & Rumpfstabilität (in Wettkampfwoche pausiert)
            val strengthWeekWorkouts = if (isRaceWeek) emptyList() else buildWeekStrengthWorkouts(
                planId = planId,
                weekNumber = w,
                weekMonday = weekMonday,
                phase = phase,
                isDeload = isDeload,
                strengthDays = normalizedStrengthDays,
                floors = floors,
                maxHr = maxHr,
                createdAt = createdAtStr,
                today = today,
            )

            val weekWorkouts = (runWeekWorkouts + cyclingWeekWorkouts + strengthWeekWorkouts)
                .sortedWith(compareBy({ it.scheduledDate }, { it.workout.sportType }))

            allPlannedWorkouts.addAll(weekWorkouts)

            val computedMinutes = weekWorkouts.sumOf { it.workout.estimatedDurationMinutes }
            val computedRunDistanceKm = runWeekWorkouts.sumOf { estimateWorkoutDistanceKm(it.workout, paceZones).toDouble() }.toFloat()
            val computedCyclingMin = cyclingWeekWorkouts.sumOf { it.workout.estimatedDurationMinutes }
            val computedStrengthCount = strengthWeekWorkouts.size

            val focusNote = when {
                isRaceWeek -> "Wettkampfwoche: Spritzigkeit halten & frisch an die Startlinie"
                isDeload -> "Entlastungswoche (3:1): Umfang reduziert zur Superkompensation"
                effectiveOpenEnd && phase == TrainingPhase.BASE -> "Basis-Zyklus (Open-End): 80%+ locker aerob (Z1–Z2) & Laufökonomie"
                effectiveOpenEnd && phase == TrainingPhase.BUILD -> "Aufbau-Zyklus (Open-End): Laktatschwelle & progressive Dauerläufe"
                effectiveOpenEnd && phase == TrainingPhase.PEAK -> "Speed-Zyklus (Open-End): VO2max-Schärfung & Tempohärte"
                phase == TrainingPhase.BASE -> "Grundlagenaufbau: 80%+ locker aerob (Z1–Z2) & Laufökonomie"
                phase == TrainingPhase.BUILD -> "Schwellenaufbau: Laktattoleranz & progressive Long Runs"
                phase == TrainingPhase.PEAK -> "Wettkampfspezifisch: Renntempo-Blöcke & Spitzenumfang"
                else -> "Tapering: Umfang runter, kurze schnelle Reize erhalten"
            }

            weekSummaries.add(
                TrainingPlanWeekSummary(
                    weekNumber = w,
                    startDate = weekMonday.toString(),
                    endDate = weekSunday.toString(),
                    phase = phase,
                    isDeload = isDeload,
                    targetDurationMinutes = if (computedMinutes > 0) computedMinutes else targetMin,
                    targetDistanceKm = if (computedRunDistanceKm > 0f) computedRunDistanceKm else estimateWeeklyDistanceFromMinutes(targetMin, paceZones),
                    sessionCount = weekWorkouts.size,
                    focusNote = focusNote,
                    targetCyclingMinutes = computedCyclingMin,
                    strengthSessionCount = computedStrengthCount,
                )
            )
        }

        val effectiveStart = allPlannedWorkouts.minByOrNull { it.scheduledDate }?.scheduledDate ?: today.toString()
        val plan = TrainingPlan(
            id = planId,
            name = name.trim().ifBlank {
                when (goalDistance) {
                    PlanGoalDistance.GENERAL_FITNESS -> "Grundlagen-Aufbau"
                    PlanGoalDistance.SPEED_OPEN_END -> "Schneller werden (Open-End)"
                    else -> "${goalDistance.label} Trainingsplan"
                }
            },
            goalDistance = goalDistance,
            startDate = effectiveStart,
            raceDate = effectiveRaceDate.toString(),
            totalWeeks = safeWeeks,
            sessionsPerWeek = safeSessions,
            trainingDays = normalizedDays,
            longRunDay = effectiveLongRunDay,
            baselineWeeklyMinutes = baselineMinutes,
            createdAt = createdAtStr,
            weeks = weekSummaries,
            goalAmbition = goalAmbition,
            targetTimeMinutes = if (goalAmbition == PlanGoalAmbition.TARGET_TIME && !effectiveOpenEnd) targetTimeMinutes else null,
            terrainProfile = terrainProfile,
            focusPriority = focusPriority,
            constraintNote = constraintNote.trim(),
            cyclingSessionsPerWeek = safeCyclingCount,
            cyclingDays = normalizedCyclingDays,
            cyclingDurationMinutes = safeCyclingDuration,
            strengthSessionsPerWeek = safeStrengthCount,
            strengthDays = normalizedStrengthDays,
            isOpenEnd = effectiveOpenEnd,
            progressionStyle = progressionStyle,
            difficultyLevel = difficultyLevel,
        )

        return GeneratedPlanResult(
            plan = plan,
            plannedWorkouts = allPlannedWorkouts.sortedWith(compareBy({ it.scheduledDate }, { it.workout.sportType })),
        )
    }

    /**
     * Verlängert einen Open-End-Plan um einen weiteren 4-Wochen 3:1-Mesozyklus
     * (3 Aufbauwochen + 1 Entlastungswoche) mit rotierender Trainingsphase.
     */
    fun extendOpenEndPlanByMesocycle(
        existingPlan: TrainingPlan,
        existingWorkouts: List<PlannedWorkout>,
        todayHealth: DailyHealthSummary,
        recentActivities: List<GarminActivity>,
        thresholdOverrideSecKm: Int = 0,
    ): GeneratedPlanResult {
        val today = LocalDate.now()
        val lastEndDate = existingPlan.weeks.lastOrNull()?.endDate?.let {
            runCatching { LocalDate.parse(it) }.getOrNull()
        } ?: today
        val nextMonday = lastEndDate.plusDays(1).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            .let { if (!it.isAfter(lastEndDate)) it.plusWeeks(1) else it }

        val createdAtStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
        val floors = todayHealth.hrZoneFloors
        val maxHr = todayHealth.maxHrConfigured
        val paceZones = calculateDynamicPaceZones(
            todayHealth = todayHealth,
            recentActivities = recentActivities,
            thresholdOverrideSecKm = thresholdOverrideSecKm,
        )

        val safeSessions = existingPlan.sessionsPerWeek.coerceIn(2, 6)
        val normalizedDays = normalizeTrainingDays(existingPlan.trainingDays, safeSessions, existingPlan.longRunDay)
        val effectiveLongRunDay = if (normalizedDays.contains(existingPlan.longRunDay)) existingPlan.longRunDay else normalizedDays.last()
        val injurySafe = isInjurySensitive(existingPlan.focusPriority, existingPlan.constraintNote)
        val isHillyOrTrail = existingPlan.terrainProfile == PlanTerrainProfile.HILLY || existingPlan.terrainProfile == PlanTerrainProfile.TRAIL

        val existingWeekCount = existingPlan.weeks.size
        val nextPhase = when ((existingWeekCount / 4) % 3) {
            0 -> TrainingPhase.BASE
            1 -> TrainingPhase.BUILD
            else -> TrainingPhase.PEAK
        }

        val isCyclingPlan = existingPlan.primarySport == PlanPrimarySport.CYCLING
        val lastLoadMin = existingPlan.weeks
            .filter { !it.isDeload }
            .lastOrNull()
            ?.let { wk ->
                if (isCyclingPlan) {
                    wk.targetCyclingMinutes.takeIf { it >= 90 } ?: existingPlan.baselineWeeklyMinutes
                } else {
                    val nonCycle = wk.targetDurationMinutes - wk.targetCyclingMinutes - (wk.strengthSessionCount * 30)
                    if (nonCycle >= 80) nonCycle else existingPlan.baselineWeeklyMinutes
                }
            } ?: existingPlan.baselineWeeklyMinutes
        val isLinear = existingPlan.progressionStyle == PlanProgressionStyle.LINEAR
        val capMul = when (existingPlan.difficultyLevel) {
            PlanDifficultyLevel.RELAXED -> 0.88f
            PlanDifficultyLevel.BALANCED -> 1.00f
            PlanDifficultyLevel.CHALLENGING -> 1.08f
        }
        val capMin = if (isCyclingPlan) {
            ((if (injurySafe) safeSessions * 80 else safeSessions * 95) * capMul).roundToInt().coerceIn(220, 680)
        } else {
            ((if (injurySafe) safeSessions * 55 else safeSessions * 62) * capMul).roundToInt().coerceIn(150, 360)
        }
        val baseStartMin = lastLoadMin.coerceIn(if (isCyclingPlan) 120 else 100, capMin)
        val baseGrowth = when (existingPlan.difficultyLevel) {
            PlanDifficultyLevel.RELAXED -> 1.025f
            PlanDifficultyLevel.BALANCED -> 1.05f
            PlanDifficultyLevel.CHALLENGING -> 1.07f
        }
        val growthStep = if (isLinear) 1.0f else if (injurySafe) baseGrowth.coerceAtMost(1.03f) else baseGrowth

        val newTotalWeeks = existingWeekCount + 4
        val newWorkouts = mutableListOf<PlannedWorkout>()
        val newSummaries = mutableListOf<TrainingPlanWeekSummary>()
        var rollingMin = baseStartMin.toFloat()

        for (i in 0 until 4) {
            val wNum = existingWeekCount + i + 1
            val isDeload = (i == 3)
            val weekMonday = nextMonday.plusWeeks(i.toLong())
            val weekSunday = weekMonday.plusDays(6)
            val deloadMul = if (isLinear) 0.82f else 0.75f
            val targetMin = if (isDeload) {
                (rollingMin * deloadMul).roundToInt().coerceAtLeast(90)
            } else {
                val out = rollingMin.roundToInt().coerceAtMost(capMin)
                rollingMin = (rollingMin * growthStep).coerceAtMost(capMin.toFloat())
                out
            }

            val weekWorkouts: List<PlannedWorkout>
            val computedRunDistanceKm: Float
            val computedCyclingMin: Int
            if (isCyclingPlan) {
                val primaryRides = buildPrimaryCyclingWeekWorkouts(
                    planId = existingPlan.id,
                    planName = existingPlan.name,
                    goalDistance = existingPlan.goalDistance,
                    weekNumber = wNum,
                    phaseWeekIdx = i,
                    weekMonday = weekMonday,
                    eventDate = weekSunday,
                    phase = nextPhase,
                    isDeload = isDeload,
                    isEventWeek = false,
                    targetWeekMinutes = targetMin,
                    rideDays = normalizedDays,
                    longRideDay = effectiveLongRunDay,
                    floors = floors,
                    maxHr = maxHr,
                    ftpWatts = existingPlan.ftpWatts,
                    createdAt = createdAtStr,
                    today = today,
                    goalAmbition = existingPlan.goalAmbition,
                    injurySafe = injurySafe,
                    difficultyLevel = existingPlan.difficultyLevel,
                )
                val crossRuns = buildCrossRunWorkouts(
                    planId = existingPlan.id,
                    weekNumber = wNum,
                    weekMonday = weekMonday,
                    phase = nextPhase,
                    isDeload = isDeload,
                    crossRunDays = existingPlan.crossRunDays,
                    baseDurationMin = existingPlan.crossRunDurationMinutes,
                    paceZones = paceZones,
                    floors = floors,
                    maxHr = maxHr,
                    createdAt = createdAtStr,
                    today = today,
                )
                val strengthWeekWorkouts = buildWeekStrengthWorkouts(
                    planId = existingPlan.id,
                    weekNumber = wNum,
                    weekMonday = weekMonday,
                    phase = nextPhase,
                    isDeload = isDeload,
                    strengthDays = existingPlan.strengthDays,
                    floors = floors,
                    maxHr = maxHr,
                    createdAt = createdAtStr,
                    today = today,
                )
                weekWorkouts = (primaryRides + crossRuns + strengthWeekWorkouts)
                    .sortedWith(compareBy({ it.scheduledDate }, { it.workout.sportType }))
                computedCyclingMin = primaryRides.sumOf { it.workout.estimatedDurationMinutes }
                computedRunDistanceKm = (computedCyclingMin / 60f) * 27f
            } else {
                val runWeekWorkouts = buildWeekWorkouts(
                    planId = existingPlan.id,
                    planName = existingPlan.name,
                    goalDistance = existingPlan.goalDistance,
                    weekNumber = wNum,
                    phaseWeekIdx = i,
                    totalWeeks = newTotalWeeks,
                    weekMonday = weekMonday,
                    raceDate = weekSunday,
                    phase = nextPhase,
                    isDeload = isDeload,
                    isRaceWeek = false,
                    targetWeekMinutes = targetMin,
                    trainingDays = normalizedDays,
                    longRunDay = effectiveLongRunDay,
                    paceZones = paceZones,
                    floors = floors,
                    maxHr = maxHr,
                    createdAt = createdAtStr,
                    today = today,
                    goalAmbition = existingPlan.goalAmbition,
                    targetPaceText = null,
                    isHillyOrTrail = isHillyOrTrail,
                    injurySafe = injurySafe,
                    focusPriority = existingPlan.focusPriority,
                    difficultyLevel = existingPlan.difficultyLevel,
                )
                val cyclingWeekWorkouts = buildWeekCyclingWorkouts(
                    planId = existingPlan.id,
                    weekNumber = wNum,
                    weekMonday = weekMonday,
                    raceDate = weekSunday,
                    phase = nextPhase,
                    isDeload = isDeload,
                    isRaceWeek = false,
                    cyclingDays = existingPlan.cyclingDays,
                    baseDurationMin = existingPlan.cyclingDurationMinutes,
                    floors = floors,
                    maxHr = maxHr,
                    createdAt = createdAtStr,
                    today = today,
                    injurySafe = injurySafe,
                    goalAmbition = existingPlan.goalAmbition,
                )
                val strengthWeekWorkouts = buildWeekStrengthWorkouts(
                    planId = existingPlan.id,
                    weekNumber = wNum,
                    weekMonday = weekMonday,
                    phase = nextPhase,
                    isDeload = isDeload,
                    strengthDays = existingPlan.strengthDays,
                    floors = floors,
                    maxHr = maxHr,
                    createdAt = createdAtStr,
                    today = today,
                )
                weekWorkouts = (runWeekWorkouts + cyclingWeekWorkouts + strengthWeekWorkouts)
                    .sortedWith(compareBy({ it.scheduledDate }, { it.workout.sportType }))
                computedRunDistanceKm = runWeekWorkouts.sumOf { estimateWorkoutDistanceKm(it.workout, paceZones).toDouble() }.toFloat()
                computedCyclingMin = cyclingWeekWorkouts.sumOf { it.workout.estimatedDurationMinutes }
            }
            newWorkouts.addAll(weekWorkouts)

            val computedMinutes = weekWorkouts.sumOf { it.workout.estimatedDurationMinutes }
            val computedStrengthCount = weekWorkouts.count { it.workout.sportType.uppercase().contains("STRENGTH") }
            val focusNote = when {
                isDeload -> "Entlastungswoche (3:1): Umfang reduziert zur Superkompensation"
                isCyclingPlan && nextPhase == TrainingPhase.BASE -> "Basis-Zyklus (Rad Open-End): GA1, Kadenz & Kraftausdauer"
                isCyclingPlan && nextPhase == TrainingPhase.BUILD -> "Aufbau-Zyklus (Rad Open-End): Sweet-Spot & Over-Unders"
                isCyclingPlan -> "Speed-Zyklus (Rad Open-End): Schwelle & VO2max"
                nextPhase == TrainingPhase.BASE -> "Basis-Zyklus (Open-End): 80%+ locker aerob (Z1–Z2) & Laufökonomie"
                nextPhase == TrainingPhase.BUILD -> "Aufbau-Zyklus (Open-End): Laktatschwelle & progressive Dauerläufe"
                else -> "Speed-Zyklus (Open-End): VO2max-Schärfung & Tempohärte"
            }

            newSummaries.add(
                TrainingPlanWeekSummary(
                    weekNumber = wNum,
                    startDate = weekMonday.toString(),
                    endDate = weekSunday.toString(),
                    phase = nextPhase,
                    isDeload = isDeload,
                    targetDurationMinutes = if (computedMinutes > 0) computedMinutes else targetMin,
                    targetDistanceKm = if (computedRunDistanceKm > 0f) computedRunDistanceKm else estimateWeeklyDistanceFromMinutes(targetMin, paceZones),
                    sessionCount = weekWorkouts.size,
                    focusNote = focusNote,
                    targetCyclingMinutes = computedCyclingMin,
                    strengthSessionCount = computedStrengthCount,
                )
            )
        }

        val updatedPlan = existingPlan.copy(
            totalWeeks = newTotalWeeks,
            raceDate = newSummaries.last().endDate,
            weeks = existingPlan.weeks + newSummaries,
            isOpenEnd = true,
        )
        return GeneratedPlanResult(
            plan = updatedPlan,
            plannedWorkouts = (existingWorkouts + newWorkouts).sortedWith(compareBy({ it.scheduledDate }, { it.workout.sportType })),
        )
    }

    private fun normalizeTrainingDays(days: List<Int>, sessionsPerWeek: Int, longRunDay: Int): List<Int> {
        val valid = days.filter { it in 1..7 }.distinct().toMutableList()
        if (longRunDay in 1..7 && !valid.contains(longRunDay)) {
            valid.add(longRunDay)
        }
        val defaults = defaultTrainingDays(sessionsPerWeek)
        for (d in defaults) {
            if (valid.size >= sessionsPerWeek) break
            if (!valid.contains(d)) valid.add(d)
        }
        for (d in 1..7) {
            if (valid.size >= sessionsPerWeek) break
            if (!valid.contains(d)) valid.add(d)
        }
        return valid.sorted().take(sessionsPerWeek).let { list ->
            if (longRunDay in 1..7 && !list.contains(longRunDay)) {
                (list.dropLast(1) + longRunDay).sorted()
            } else list
        }
    }

    private fun circularDayDistance(dayA: Int, dayB: Int): Int {
        val diff = abs(dayA - dayB)
        return min(diff, 7 - diff)
    }

    private fun buildWeekWorkouts(
        planId: String,
        planName: String,
        goalDistance: PlanGoalDistance,
        weekNumber: Int,
        phaseWeekIdx: Int,
        totalWeeks: Int,
        weekMonday: LocalDate,
        raceDate: LocalDate,
        phase: TrainingPhase,
        isDeload: Boolean,
        isRaceWeek: Boolean,
        targetWeekMinutes: Int,
        trainingDays: List<Int>,
        longRunDay: Int,
        paceZones: DynamicPaceZones,
        floors: List<Int>,
        maxHr: Int,
        createdAt: String,
        today: LocalDate,
        goalAmbition: PlanGoalAmbition = PlanGoalAmbition.FITNESS,
        targetPaceText: String? = null,
        isHillyOrTrail: Boolean = false,
        injurySafe: Boolean = false,
        focusPriority: PlanFocusPriority = PlanFocusPriority.BALANCED,
        difficultyLevel: PlanDifficultyLevel = PlanDifficultyLevel.BALANCED,
    ): List<PlannedWorkout> {
        val result = mutableListOf<PlannedWorkout>()

        if (isRaceWeek) {
            val raceDayIso = raceDate.dayOfWeek.value
            val shakeoutDate = raceDate.minusDays(2)
            val preRaceDays = trainingDays.filter { dayVal ->
                val d = weekMonday.plusDays((dayVal - 1).toLong())
                d.isBefore(raceDate.minusDays(1)) && !d.isBefore(today)
            }

            // Short sharpening session early in race week (if >= 3 days before race)
            val sharpDay = preRaceDays.minByOrNull { abs(it - 2) }
            preRaceDays.forEach { dayVal ->
                val date = weekMonday.plusDays((dayVal - 1).toLong())
                val w = if (dayVal == sharpDay && ChronoUnit.DAYS.between(date, raceDate) >= 3) {
                    buildTaperSharpenWorkout(planId, weekNumber, date, goalDistance, paceZones, floors, maxHr, createdAt, isRaceWeek = true)
                } else {
                    buildEasyRunWorkout(planId, weekNumber, date, 25, phase, isDeload, paceZones, floors, maxHr, createdAt, withStrides = true, titleOverride = "Lockerer Taper-Lauf")
                }
                result.add(wrapPlanned(w, date, planId, weekNumber, phase, isDeload, isRaceDay = false))
            }

            // Shakeout 2 days before race if not already scheduled
            if (!shakeoutDate.isBefore(today) && result.none { it.scheduledDate == shakeoutDate.toString() } && shakeoutDate >= weekMonday) {
                val shakeout = buildEasyRunWorkout(
                    planId = planId,
                    weekNumber = weekNumber,
                    date = shakeoutDate,
                    durationMin = 20,
                    phase = TrainingPhase.TAPER,
                    isDeload = false,
                    paceZones = paceZones,
                    floors = floors,
                    maxHr = maxHr,
                    createdAt = createdAt,
                    withStrides = true,
                    titleOverride = "Shakeout vor Wettkampf",
                )
                result.add(wrapPlanned(shakeout, shakeoutDate, planId, weekNumber, phase, isDeload = false, isRaceDay = false))
            }

            // Race Day itself
            if (!raceDate.isBefore(today) && raceDate.dayOfWeek.value == raceDayIso) {
                val raceWorkout = buildRaceDayWorkout(planId, planName, weekNumber, raceDate, goalDistance, paceZones, floors, maxHr, createdAt, targetPaceText)
                result.add(wrapPlanned(raceWorkout, raceDate, planId, weekNumber, phase, isDeload = false, isRaceDay = true))
            }

            return result.sortedBy { it.scheduledDate }
        }

        // Standard week slot assignment (80/20: no back-to-back quality days)
        val effectiveLongRunDay = if (trainingDays.contains(longRunDay)) longRunDay else trainingDays.last()
        val nonLongDays = trainingDays.filter { it != effectiveLongRunDay }

        // Q1: day farthest from longRunDay
        val q1Day = nonLongDays.maxByOrNull { circularDayDistance(it, effectiveLongRunDay) }

        // Q2: governed by difficultyLevel (80/20 safety always respected)
        val allowSecondQuality = when (difficultyLevel) {
            PlanDifficultyLevel.RELAXED -> false
            PlanDifficultyLevel.BALANCED -> trainingDays.size >= 4 &&
                !isDeload &&
                phase != TrainingPhase.TAPER &&
                q1Day != null &&
                !(goalAmbition == PlanGoalAmbition.FINISH && phase != TrainingPhase.PEAK) &&
                !(focusPriority == PlanFocusPriority.ENDURANCE && phase == TrainingPhase.BASE) &&
                !injurySafe
            PlanDifficultyLevel.CHALLENGING -> trainingDays.size >= 4 &&
                !isDeload &&
                phase != TrainingPhase.TAPER &&
                q1Day != null &&
                goalAmbition != PlanGoalAmbition.FINISH &&
                !injurySafe
        }
        val q2Day = if (allowSecondQuality && q1Day != null) {
            nonLongDays
                .filter { it != q1Day }
                .filter { d -> circularDayDistance(d, q1Day) >= 2 && circularDayDistance(d, effectiveLongRunDay) >= 2 }
                .maxByOrNull { circularDayDistance(it, effectiveLongRunDay) }
        } else null

        // Allocate weekly minutes across slots
        val longRunShare = when (goalDistance) {
            PlanGoalDistance.MARATHON -> if (trainingDays.size == 3) 0.44f else 0.36f
            PlanGoalDistance.HALF_MARATHON -> if (trainingDays.size == 3) 0.42f else 0.34f
            else -> if (trainingDays.size == 3) 0.38f else 0.30f
        }
        val longRunMin = (targetWeekMinutes * longRunShare).roundToInt().coerceIn(40, when (goalDistance) {
            PlanGoalDistance.MARATHON -> 185
            PlanGoalDistance.HALF_MARATHON -> 130
            PlanGoalDistance.TEN_K -> 95
            PlanGoalDistance.FIVE_K -> 75
            PlanGoalDistance.GENERAL_FITNESS -> 95
            PlanGoalDistance.SPEED_OPEN_END -> 105
            else -> 120
        })

        val remainingMin = (targetWeekMinutes - longRunMin).coerceAtLeast(30 * nonLongDays.size)
        val avgOtherMin = (remainingMin.toFloat() / nonLongDays.size.coerceAtLeast(1)).roundToInt()

        trainingDays.forEach { dayVal ->
            val date = weekMonday.plusDays((dayVal - 1).toLong())
            if (date.isBefore(today)) return@forEach

            val workout = when (dayVal) {
                effectiveLongRunDay -> buildLongRunWorkout(
                    planId = planId,
                    weekNumber = weekNumber,
                    phaseWeekIdx = phaseWeekIdx,
                    totalWeeks = totalWeeks,
                    date = date,
                    durationMin = longRunMin,
                    goalDistance = goalDistance,
                    phase = phase,
                    isDeload = isDeload,
                    paceZones = paceZones,
                    floors = floors,
                    maxHr = maxHr,
                    createdAt = createdAt,
                    isHillyOrTrail = isHillyOrTrail,
                    injurySafe = injurySafe,
                    targetPaceText = targetPaceText,
                )
                q1Day -> {
                    val q1Dur = when (difficultyLevel) {
                        PlanDifficultyLevel.RELAXED -> (avgOtherMin * 0.88f).roundToInt().coerceIn(36, 62)
                        PlanDifficultyLevel.BALANCED -> avgOtherMin.coerceIn(38, 70)
                        PlanDifficultyLevel.CHALLENGING -> (avgOtherMin * 1.10f).roundToInt().coerceIn(40, 75)
                    }
                    buildPrimaryQualityWorkout(
                        planId = planId,
                        weekNumber = weekNumber,
                        phaseWeekIdx = phaseWeekIdx,
                        date = date,
                        targetMin = q1Dur,
                        goalDistance = goalDistance,
                        phase = phase,
                        isDeload = isDeload,
                        paceZones = paceZones,
                        floors = floors,
                        maxHr = maxHr,
                        createdAt = createdAt,
                        isHillyOrTrail = isHillyOrTrail,
                        injurySafe = injurySafe,
                        targetPaceText = targetPaceText,
                    )
                }
                q2Day -> buildSecondaryQualityWorkout(
                    planId = planId,
                    weekNumber = weekNumber,
                    phaseWeekIdx = phaseWeekIdx,
                    date = date,
                    targetMin = avgOtherMin.coerceIn(38, 65),
                    goalDistance = goalDistance,
                    phase = phase,
                    paceZones = paceZones,
                    floors = floors,
                    maxHr = maxHr,
                    createdAt = createdAt,
                    injurySafe = injurySafe,
                    isHillyOrTrail = isHillyOrTrail,
                )
                else -> {
                    val isRecovery = trainingDays.size >= 5 && circularDayDistance(dayVal, effectiveLongRunDay) == 1
                    val dur = if (isRecovery) (avgOtherMin * 0.8f).roundToInt().coerceIn(25, 40) else avgOtherMin.coerceIn(30, 55)
                    buildEasyRunWorkout(
                        planId = planId,
                        weekNumber = weekNumber,
                        date = date,
                        durationMin = dur,
                        phase = phase,
                        isDeload = isDeload,
                        paceZones = paceZones,
                        floors = floors,
                        maxHr = maxHr,
                        createdAt = createdAt,
                        isRecovery = isRecovery,
                        withStrides = !isRecovery && !isDeload && (weekNumber % 4 == 2),
                    )
                }
            }
            result.add(wrapPlanned(workout, date, planId, weekNumber, phase, isDeload, isRaceDay = false))
        }

        return result.sortedBy { it.scheduledDate }
    }

    private fun wrapPlanned(
        workout: StructuredWorkout,
        date: LocalDate,
        planId: String,
        weekNumber: Int,
        phase: TrainingPhase,
        isDeload: Boolean,
        isRaceDay: Boolean,
    ): PlannedWorkout = PlannedWorkout(
        id = workout.id,
        scheduledDate = date.toString(),
        workout = workout,
        isCompleted = false,
        planId = planId,
        planWeekNumber = weekNumber,
        planPhase = phase.name,
        isDeloadWeek = isDeload,
        isRaceDay = isRaceDay,
    )

    private fun buildEasyRunWorkout(
        planId: String,
        weekNumber: Int,
        date: LocalDate,
        durationMin: Int,
        phase: TrainingPhase,
        isDeload: Boolean,
        paceZones: DynamicPaceZones,
        floors: List<Int>,
        maxHr: Int,
        createdAt: String,
        isRecovery: Boolean = false,
        withStrides: Boolean = false,
        titleOverride: String? = null,
    ): StructuredWorkout {
        val warmMin = 5
        val coolMin = 5
        val mainZone = if (isRecovery) 1 else 2
        val stridesSec = if (withStrides) 240 else 0 // 4 min block (6x20s + 20s walk)
        val mainMin = (durationMin - warmMin - coolMin - (stridesSec / 60)).coerceAtLeast(15)

        val steps = mutableListOf<WorkoutStep>()
        var order = 1
        steps.add(step(order++, "WARMUP", "Einlaufen", warmMin * 60, 1, paceZones, floors, maxHr, "Locker anlaufen"))
        steps.add(
            step(
                order++,
                "MAIN",
                if (isRecovery) "Regenerationslauf" else "Aerobe Basis (GA1)",
                mainMin * 60,
                mainZone,
                paceZones,
                floors,
                maxHr,
                if (isRecovery) "Ganz entspannt, Durchblutung fördern" else "Gleichmäßig in Zone 2, Nasenatmung als Check",
            )
        )
        if (withStrides) {
            steps.add(
                step(
                    order++,
                    "INTERVAL",
                    "Steigerungen (4×20s)",
                    stridesSec,
                    4,
                    paceZones,
                    floors,
                    maxHr,
                    "4×20 Sek. flüssig steigern (kein Sprint), dazwischen 40 Sek. locker gehen",
                )
            )
        }
        steps.add(step(order, "COOLDOWN", "Auslaufen", coolMin * 60, 1, paceZones, floors, maxHr, "Puls beruhigen & lockern"))

        val totalMin = steps.sumOf { it.durationSeconds } / 60
        val isCadenceRun = !isRecovery && titleOverride == null && !isDeload && (weekNumber % 4 == 3)
        val isFeelGoodEasy = !isRecovery && titleOverride == null && (isDeload || weekNumber % 4 == 0)
        val title = titleOverride ?: when {
            isRecovery -> "Regenerationslauf (Z1)"
            isCadenceRun -> "Kadenz- & Techniklauf"
            withStrides -> "GA1 & 4×20s Steigerungen"
            isFeelGoodEasy -> if (isDeload) "Lockerer Entlastungslauf" else "Entspannter Wohlfühllauf"
            else -> "Aerobe Basis (GA1)"
        }
        val focus = when {
            isRecovery -> "Regeneration"
            isDeload -> "Entlastung"
            isCadenceRun -> "Kadenz & Technik"
            else -> "Grundlagenausdauer"
        }
        val reasoning = when {
            isRecovery -> "Lockerer Regenerationslauf im 80/20-System zur aktiven Erholung zwischen den Schlüsseleinheiten."
            isCadenceRun -> "Fokus auf leises Aufsetzen und leichte Schrittfrequenz (175–180 spm) – verbessert die Ökonomie bei niedrigem Puls."
            withStrides -> "Lockere aerobe Basis mit 4 kurzen Steigerungen am Ende für Spritzigkeit und gute Lauftechnik."
            else -> "Grundlagenausdauer in Zone 2 baut Mitochondrien und Kapillaren auf, ohne das Nervensystem zu überlasten."
        }
        val load = (totalMin * if (isRecovery) 0.9f else 1.25f).roundToInt()

        return StructuredWorkout(
            id = "$planId-w$weekNumber-${date}-easy",
            createdAt = createdAt,
            targetDate = date.toString(),
            title = title,
            sportType = "RUNNING",
            focusCategory = focus,
            readinessAssessment = "Woche $weekNumber • ${phase.label}${if (isDeload) " (Entlastung)" else ""}",
            coachReasoning = reasoning,
            estimatedTrainingLoad = load,
            estimatedDurationMinutes = totalMin,
            steps = steps,
        ).alignWithGarminHrZones(floors, maxHr)
    }

    private fun buildLongRunWorkout(
        planId: String,
        weekNumber: Int,
        phaseWeekIdx: Int,
        totalWeeks: Int,
        date: LocalDate,
        durationMin: Int,
        goalDistance: PlanGoalDistance,
        phase: TrainingPhase,
        isDeload: Boolean,
        paceZones: DynamicPaceZones,
        floors: List<Int>,
        maxHr: Int,
        createdAt: String,
        isHillyOrTrail: Boolean = false,
        injurySafe: Boolean = false,
        targetPaceText: String? = null,
    ): StructuredWorkout {
        val warmMin = 10
        val coolMin = 5
        val variant = when {
            isDeload -> "DELOAD"
            phase == TrainingPhase.BASE -> when {
                phaseWeekIdx % 3 == 1 && !injurySafe -> "PROGRESSIVE"
                (isHillyOrTrail || phaseWeekIdx % 3 == 2) -> "HILLY_TECH"
                else -> "EASY"
            }
            phase == TrainingPhase.BUILD -> when {
                injurySafe -> if (phaseWeekIdx % 2 == 1) "PROGRESSIVE" else "EASY"
                phaseWeekIdx % 3 == 1 -> "PROGRESSIVE"
                phaseWeekIdx % 3 == 2 && durationMin >= 60 -> "SANDWICH"
                else -> "EASY"
            }
            phase == TrainingPhase.PEAK -> when {
                injurySafe -> "PROGRESSIVE"
                phaseWeekIdx % 2 == 1 && durationMin >= 65 -> "SANDWICH"
                else -> "FAST_FINISH"
            }
            else -> "EASY"
        }

        val steps = mutableListOf<WorkoutStep>()
        var order = 1
        val targetInfo = targetPaceText?.let { " (Ziel ~$it)" } ?: ""
        val (title, focus, reasoning, loadMul) = when (variant) {
            "DELOAD" -> {
                val mainMin = (durationMin - warmMin - coolMin).coerceAtLeast(25)
                steps.add(step(order++, "WARMUP", "Locker einlaufen", warmMin * 60, 1, paceZones, floors, maxHr, "Ganz entspannt starten"))
                steps.add(step(order++, "MAIN", "Lockerer Long Run", mainMin * 60, 2, paceZones, floors, maxHr, "Ohne Zeitdruck im unteren Z2-Bereich"))
                steps.add(step(order, "COOLDOWN", "Auslaufen", coolMin * 60, 1, paceZones, floors, maxHr, "Locker austraben"))
                Quad("Wohlfühl-Long Run", "Long Run · Deload", "Entlastungswoche: kürzerer, entspannter Long Run zur aktiven Superkompensation.", 1.25f)
            }
            "PROGRESSIVE" -> {
                val finishMin = (if (phase == TrainingPhase.BASE) 12 else 15).coerceAtMost(durationMin / 3)
                val mainMin = (durationMin - warmMin - coolMin - finishMin).coerceAtLeast(25)
                steps.add(step(order++, "WARMUP", "Locker einlaufen", warmMin * 60, 1, paceZones, floors, maxHr, "Ruhig einrollen"))
                steps.add(step(order++, "MAIN", "Aerobe Basis (GA1)", mainMin * 60, 2, paceZones, floors, maxHr, "Gleichmäßig in Zone 2"))
                steps.add(step(order++, "INTERVAL", "Negative Split (Z3)", finishMin * 60, 3, paceZones, floors, maxHr, "Sauber steigern in Zone 3$targetInfo"))
                steps.add(step(order, "COOLDOWN", "Auslaufen", coolMin * 60, 1, paceZones, floors, maxHr, "Puls beruhigen"))
                Quad("Progressiver Long Run", "Long Run", "Startet kontrolliert in Z2 und endet mit einem sauberen Negative Split in Z3.", 1.50f)
            }
            "SANDWICH" -> {
                val repMin = if (phase == TrainingPhase.PEAK) 12 else 10
                val midEasyMin = 6
                val remaining = (durationMin - warmMin - coolMin - 2 * repMin - midEasyMin).coerceAtLeast(16)
                val leadMin = remaining / 2
                val trailMin = remaining - leadMin
                steps.add(step(order++, "WARMUP", "Locker einlaufen", warmMin * 60, 1, paceZones, floors, maxHr, "Entspannt einrollen"))
                steps.add(step(order++, "MAIN", "GA1 Einstieg", leadMin * 60, 2, paceZones, floors, maxHr, "Gleichmäßig in Z2"))
                steps.add(step(order++, "INTERVAL", "Renntempo 1/2", repMin * 60, 3, paceZones, floors, maxHr, "Zieltempo$targetInfo"))
                steps.add(step(order++, "RECOVERY", "Lockere GA1-Phase", midEasyMin * 60, 2, paceZones, floors, maxHr, "Puls kontrolliert senken"))
                steps.add(step(order++, "INTERVAL", "Renntempo 2/2", repMin * 60, 3, paceZones, floors, maxHr, "Zieltempo$targetInfo"))
                steps.add(step(order++, "MAIN", "Locker ausbauen", trailMin * 60, 2, paceZones, floors, maxHr, "Locker in Z2"))
                steps.add(step(order, "COOLDOWN", "Auslaufen", coolMin * 60, 1, paceZones, floors, maxHr, "Ruhig austraben"))
                Quad("Long Run „Race Sandwich“", "Long Run", "Runna-Klassiker: Zwei Renntempo-Blöcke eingebettet in lockeres Grundlagentempo.", 1.60f)
            }
            "FAST_FINISH" -> {
                val finishMin = if (goalDistance == PlanGoalDistance.MARATHON) 20 else 15
                val mainMin = (durationMin - warmMin - coolMin - finishMin).coerceAtLeast(25)
                steps.add(step(order++, "WARMUP", "Locker einlaufen", warmMin * 60, 1, paceZones, floors, maxHr, "Ruhig in den Rhythmus kommen"))
                steps.add(step(order++, "MAIN", "Langer Dauerlauf (GA1)", mainMin * 60, 2, paceZones, floors, maxHr, "Konstant in Zone 2"))
                steps.add(step(order++, "INTERVAL", "Endbeschleunigung (Ziel)", finishMin * 60, 3, paceZones, floors, maxHr, "Ermüdungsresistenz im Zieltempo$targetInfo"))
                steps.add(step(order, "COOLDOWN", "Auslaufen", coolMin * 60, 1, paceZones, floors, maxHr, "Locker austraben"))
                Quad("Long Run Fast Finish", "Peak Long Run", "Pfitzinger-Finish: schult das Halten der Zielpace auf müden Beinen.", 1.55f)
            }
            "HILLY_TECH" -> {
                val mainMin = (durationMin - warmMin - coolMin).coerceAtLeast(25)
                steps.add(step(order++, "WARMUP", "Locker einlaufen", warmMin * 60, 1, paceZones, floors, maxHr, "Ruhig starten"))
                steps.add(step(order++, "MAIN", "Welliger Dauerlauf (Z2)", mainMin * 60, 2, paceZones, floors, maxHr, "Bergauf nach HF, bergab weiche kurze Schritte"))
                steps.add(step(order, "COOLDOWN", "Auslaufen", coolMin * 60, 1, paceZones, floors, maxHr, "Locker austraben"))
                Quad("Kraft-Long Run (Hügel)", "Long Run", "Baut über leicht welliges Profil spielerisch Beinkraft und Laufökonomie auf (HF-gesteuert).", 1.40f)
            }
            else -> {
                val mainMin = (durationMin - warmMin - coolMin).coerceAtLeast(25)
                steps.add(step(order++, "WARMUP", "Locker einlaufen", warmMin * 60, 1, paceZones, floors, maxHr, "Ruhig in den Rhythmus kommen"))
                steps.add(step(order++, "MAIN", "Langer Dauerlauf (GA1)", mainMin * 60, 2, paceZones, floors, maxHr, if (isHillyOrTrail) "Nach HF in Zone 2 steuern" else "Konstant aerob in Zone 2"))
                steps.add(step(order, "COOLDOWN", "Auslaufen", coolMin * 60, 1, paceZones, floors, maxHr, "Locker austraben"))
                Quad("Langer Dauerlauf (GA1)", "Long Run", "Klassischer aerober Grundlagen-Long Run für Ausdauer, Fettstoffwechsel und Sehnenanpassung.", 1.35f)
            }
        }

        val totalMin = steps.sumOf { it.durationSeconds } / 60
        val extraHint = buildString {
            if (isHillyOrTrail) append(" Auf Hügeln nach Herzfrequenz steuern.")
            if (injurySafe) append(" Hohe Kadenz (175+ spm) und weiches Aufsetzen beachten.")
        }

        return StructuredWorkout(
            id = "$planId-w$weekNumber-${date}-long",
            createdAt = createdAt,
            targetDate = date.toString(),
            title = title,
            sportType = "RUNNING",
            focusCategory = focus,
            readinessAssessment = "Woche $weekNumber/$totalWeeks • ${phase.label}",
            coachReasoning = reasoning + extraHint,
            estimatedTrainingLoad = (totalMin * loadMul).roundToInt(),
            estimatedDurationMinutes = totalMin,
            steps = steps,
        ).alignWithGarminHrZones(floors, maxHr)
    }

    private fun buildPrimaryQualityWorkout(
        planId: String,
        weekNumber: Int,
        phaseWeekIdx: Int,
        date: LocalDate,
        targetMin: Int,
        goalDistance: PlanGoalDistance,
        phase: TrainingPhase,
        isDeload: Boolean,
        paceZones: DynamicPaceZones,
        floors: List<Int>,
        maxHr: Int,
        createdAt: String,
        isHillyOrTrail: Boolean = false,
        injurySafe: Boolean = false,
        targetPaceText: String? = null,
    ): StructuredWorkout {
        if (phase == TrainingPhase.TAPER) {
            return buildTaperSharpenWorkout(planId, weekNumber, date, goalDistance, paceZones, floors, maxHr, createdAt, isRaceWeek = false)
        }

        val warmMin = 10
        val coolMin = 8
        val steps = mutableListOf<WorkoutStep>()
        var order = 1
        val targetInfo = targetPaceText?.let { " (~$it)" } ?: ""

        val (title, focus, reasoning, loadMul) = when (phase) {
            TrainingPhase.BASE -> when {
                isDeload -> {
                    val mainDur = (targetMin - warmMin - coolMin - 4).coerceAtLeast(16)
                    steps.add(step(order++, "WARMUP", "Einlaufen & Mobilisation", warmMin * 60, 1, paceZones, floors, maxHr, "Locker einrollen"))
                    steps.add(step(order++, "MAIN", "GA1 Technik", mainDur * 60, 2, paceZones, floors, maxHr, "Saubere Armführung & Haltung"))
                    steps.add(step(order++, "INTERVAL", "4×20s Strides", 240, 3, paceZones, floors, maxHr, "Flüssig steigern, 40s gehen"))
                    steps.add(step(order, "COOLDOWN", "Auslaufen", coolMin * 60, 1, paceZones, floors, maxHr, "Locker ausrollen"))
                    Quad("Technik & 4×20s Strides", "Entlastung", "Deload-Woche: hält Spritzigkeit wach, ohne neue Ermüdung zu erzeugen.", 1.35f)
                }
                phaseWeekIdx % 4 == 0 -> {
                    val reps = 6
                    steps.add(step(order++, "WARMUP", "Einlaufen & Lauf-ABC", warmMin * 60, 1, paceZones, floors, maxHr, "10 Min locker"))
                    repeat(reps) { r ->
                        steps.add(step(order++, "INTERVAL", "Fahrtspiel ${r + 1}/$reps", 60, if (injurySafe) 3 else 4, paceZones, floors, maxHr, "1 Min flott nach Gefühl"))
                        if (r < reps - 1) steps.add(step(order++, "RECOVERY", "Locker traben", 120, 2, paceZones, floors, maxHr, "2 Min ruhig in Z2"))
                    }
                    steps.add(step(order, "COOLDOWN", "Auslaufen", coolMin * 60, 1, paceZones, floors, maxHr, "Puls senken"))
                    Quad("Fahrtspiel 6×1 Min.", "Fahrtspiel", "Spielerisches Fahrtspiel bringt Abwechslung in die Grundlagenphase und weckt die Tempofähigkeit.", 1.55f)
                }
                phaseWeekIdx % 4 == 1 -> {
                    val mainDur = (targetMin - warmMin - coolMin - 8).coerceAtLeast(18)
                    val reps = 8
                    val label = if (isHillyOrTrail) "Hügel-Sprints 8×20s" else "Steigerungen 8×20s"
                    steps.add(step(order++, "WARMUP", "Einlaufen & Lauf-ABC", warmMin * 60, 1, paceZones, floors, maxHr, "Locker einrollen"))
                    if (isHillyOrTrail) {
                        steps.add(step(order++, "MAIN", "Aerobe Basis bis Hügel", mainDur * 60, 2, paceZones, floors, maxHr, "Am Fuß des Hügels Back/Lap drücken", waitForLapPress = true))
                        repeat(reps) { r ->
                            steps.add(step(order++, "INTERVAL", "Hügel-Sprint ${r + 1}/$reps", 20, if (injurySafe) 3 else 4, paceZones, floors, maxHr, "20s kraftvoll bergauf"))
                            if (r < reps - 1) {
                                steps.add(step(order++, "RECOVERY", "Zurück zum Fuß des Hügels", 50, 1, paceZones, floors, maxHr, "Locker zurückgehen – unten Back/Lap drücken", waitForLapPress = true))
                            }
                        }
                    } else {
                        steps.add(step(order++, "MAIN", "Aerobe Basis (GA1)", mainDur * 60, 2, paceZones, floors, maxHr, "Saubere Lauftechnik"))
                        steps.add(step(order++, "INTERVAL", label, reps * 65, if (injurySafe) 3 else 4, paceZones, floors, maxHr, "8×20s flüssig steigern, 45s locker gehen"))
                    }
                    steps.add(step(order, "COOLDOWN", "Auslaufen", coolMin * 60, 1, paceZones, floors, maxHr, "Locker ausrollen"))
                    Quad(label, "Laufökonomie", if (isHillyOrTrail) "Brad-Hudson-Methode: kraftvolle Bergauf-Sprints für Abdruck & Kraft. Vor jedem Sprint Back/Lap drücken, sobald du am Fuß des Hügels stehst." else "Brad-Hudson-Methode: kurze kraftvolle Reize verbessern Schrittlänge und Abdruck ohne hohe Laktatlast.", 1.48f)
                }
                phaseWeekIdx % 4 == 2 -> {
                    steps.add(step(order++, "WARMUP", "Einlaufen", warmMin * 60, 1, paceZones, floors, maxHr, "10 Min locker"))
                    val pyramid = listOf(60, 120, 180, 120, 60)
                    pyramid.forEachIndexed { idx, dur ->
                        steps.add(step(order++, "INTERVAL", "Pyramide ${dur / 60} Min.", dur, if (injurySafe) 3 else 4, paceZones, floors, maxHr, "Flottes Tempo, kontrolliert atmen"))
                        if (idx < pyramid.lastIndex) steps.add(step(order++, "RECOVERY", "Trabpause", 90, 1, paceZones, floors, maxHr, "90 Sek. locker traben"))
                    }
                    steps.add(step(order, "COOLDOWN", "Auslaufen", coolMin * 60, 1, paceZones, floors, maxHr, "Locker auslaufen"))
                    Quad("Fahrtspiel-Pyramide", "Fahrtspiel", "Kurzweilige 1-2-3-2-1 Min. Pyramide – ideal, um spielerisch schneller zu werden.", 1.60f)
                }
                else -> {
                    val steadyMin = (targetMin - warmMin - coolMin - 14).coerceAtLeast(16)
                    steps.add(step(order++, "WARMUP", "Einlaufen", warmMin * 60, 1, paceZones, floors, maxHr, "Locker starten"))
                    steps.add(step(order++, "MAIN", "Ruhig einrollen (Z2)", steadyMin * 60, 2, paceZones, floors, maxHr, "Gleichmäßig aerob"))
                    steps.add(step(order++, "INTERVAL", "Progression (Z3)", 14 * 60, 3, paceZones, floors, maxHr, "Fließend schneller werden"))
                    steps.add(step(order, "COOLDOWN", "Auslaufen", coolMin * 60, 1, paceZones, floors, maxHr, "Entspannt austraben"))
                    Quad("Progressiver Lauf", "Progression", "Stufenlose Steigerung von Zone 2 in Zone 3 – schult perfektes Pacing-Gefühl.", 1.55f)
                }
            }
            TrainingPhase.BUILD -> when {
                isDeload -> {
                    steps.add(step(order++, "WARMUP", "Einlaufen", warmMin * 60, 1, paceZones, floors, maxHr, "Locker starten"))
                    repeat(2) { r ->
                        steps.add(step(order++, "INTERVAL", "Schwelle ${r + 1}/2", 6 * 60, if (injurySafe) 3 else 4, paceZones, floors, maxHr, "Kontrolliert"))
                        if (r == 0) steps.add(step(order++, "RECOVERY", "Trabpause", 120, 1, paceZones, floors, maxHr, "2 Min traben"))
                    }
                    steps.add(step(order, "COOLDOWN", "Auslaufen", coolMin * 60, 1, paceZones, floors, maxHr, "Ausrollen"))
                    Quad("Schwellen-Refresh 2×6m", "Entlastung", "Deload-Woche: kurzer Reiz ohne Überlastung.", 1.50f)
                }
                phaseWeekIdx % 4 == 0 -> {
                    val zone = if (injurySafe) 3 else 4
                    steps.add(step(order++, "WARMUP", "Einlaufen", warmMin * 60, 1, paceZones, floors, maxHr, "10 Min locker"))
                    repeat(4) { r ->
                        steps.add(step(order++, "INTERVAL", "Schwelle ${r + 1}/4", 6 * 60, zone, paceZones, floors, maxHr, if (injurySafe) "Kontrolliertes GA2-Tempo" else "Daniels T-Pace / Schwelle"))
                        if (r < 3) steps.add(step(order++, "RECOVERY", "Trabpause", 90, 1, paceZones, floors, maxHr, "90 Sek. locker traben"))
                    }
                    steps.add(step(order, "COOLDOWN", "Auslaufen", coolMin * 60, 1, paceZones, floors, maxHr, "Locker auslaufen"))
                    Quad("Cruise Intervals 4×6m", "Laktatschwelle", "Daniels-Klassiker: verschiebt deine Laktatschwelle mit kurzen Pausen gezielt nach oben.", if (injurySafe) 1.60f else 1.85f)
                }
                phaseWeekIdx % 4 == 1 -> {
                    steps.add(step(order++, "WARMUP", "Einlaufen", warmMin * 60, 1, paceZones, floors, maxHr, "10 Min locker"))
                    repeat(3) { r ->
                        steps.add(step(order++, "MAIN", "Under ${r + 1}/3 (Z3)", 4 * 60, 3, paceZones, floors, maxHr, "Knapp unter Schwelle"))
                        steps.add(step(order++, "INTERVAL", "Over ${r + 1}/3 (Schwelle)", 2 * 60, if (injurySafe) 3 else 4, paceZones, floors, maxHr, "Zügig an der Schwelle"))
                        if (r < 2) steps.add(step(order++, "RECOVERY", "Trabpause", 120, 1, paceZones, floors, maxHr, "2 Min locker traben"))
                    }
                    steps.add(step(order, "COOLDOWN", "Auslaufen", coolMin * 60, 1, paceZones, floors, maxHr, "Locker ausrollen"))
                    Quad("Over-Under 3×(4m+2m)", "Over-Under", "Abwechslungsreicher Laktat-Clearance-Lauf: trainiert das Erholen bei hohem Tempo.", 1.82f)
                }
                phaseWeekIdx % 4 == 2 -> {
                    val tempoMin = (targetMin - warmMin - coolMin).coerceIn(20, 28)
                    steps.add(step(order++, "WARMUP", "Einlaufen", warmMin * 60, 1, paceZones, floors, maxHr, "10 Min locker"))
                    steps.add(step(order++, "INTERVAL", "Rolling Tempo (Z3)", tempoMin * 60, 3, paceZones, floors, maxHr, "Konstanter, kraftvoller Rhythmus$targetInfo"))
                    steps.add(step(order, "COOLDOWN", "Auslaufen", coolMin * 60, 1, paceZones, floors, maxHr, "Auslaufen"))
                    Quad("Rolling Tempo (${tempoMin}m)", "Aerobes Tempo", "Mentale & aerobe Härte: ein flüssiger Tempo-Block ohne Unterbrechung.", 1.72f)
                }
                else -> {
                    steps.add(step(order++, "WARMUP", "Einlaufen", warmMin * 60, 1, paceZones, floors, maxHr, "10 Min locker"))
                    if (injurySafe) {
                        repeat(4) { r ->
                            steps.add(step(order++, "INTERVAL", "Tempowechsel ${r + 1}/4", 5 * 60, 3, paceZones, floors, maxHr, "Sauberes GA2-Tempo"))
                            if (r < 3) steps.add(step(order++, "RECOVERY", "Trabpause", 90, 1, paceZones, floors, maxHr, "90s traben"))
                        }
                        steps.add(step(order, "COOLDOWN", "Auslaufen", coolMin * 60, 1, paceZones, floors, maxHr, "Ausrollen"))
                        Quad("Tempowechsel 4×5m", "Aerobes Tempo", "Schonend gesteuert in Zone 3 mit fließendem Rhythmus.", 1.62f)
                    } else {
                        val pyramid = listOf(120, 180, 240, 180, 120)
                        pyramid.forEachIndexed { idx, dur ->
                            steps.add(step(order++, "INTERVAL", "Pyramide ${dur / 60} Min.", dur, if (dur <= 120) 5 else 4, paceZones, floors, maxHr, "Fokussiert & kontrolliert"))
                            if (idx < pyramid.lastIndex) steps.add(step(order++, "RECOVERY", "Trabpause", 120, 1, paceZones, floors, maxHr, "2 Min locker traben"))
                        }
                        steps.add(step(order, "COOLDOWN", "Auslaufen", coolMin * 60, 1, paceZones, floors, maxHr, "Auslaufen"))
                        Quad("Pyramide 2-3-4-3-2m", "Intervalle", "Abwechslungsreiche Intervall-Pyramide verbindet Schwelle und VO2max-Reiz.", 1.92f)
                    }
                }
            }
            TrainingPhase.PEAK -> when {
                isDeload -> {
                    steps.add(step(order++, "WARMUP", "Einlaufen", warmMin * 60, 1, paceZones, floors, maxHr, "Locker"))
                    repeat(2) { r ->
                        steps.add(step(order++, "INTERVAL", "Renntempo ${r + 1}/2", 8 * 60, 3, paceZones, floors, maxHr, "Zieltempo$targetInfo"))
                        if (r == 0) steps.add(step(order++, "RECOVERY", "Trabpause", 150, 1, paceZones, floors, maxHr, "2:30m traben"))
                    }
                    steps.add(step(order, "COOLDOWN", "Auslaufen", coolMin * 60, 1, paceZones, floors, maxHr, "Locker"))
                    Quad("Renntempo-Check 2×8m", "Wettkampftempo", "Kurzer Test in Zielpace innerhalb der Entlastungswoche.", 1.55f)
                }
                phaseWeekIdx % 4 == 0 -> {
                    val isShortRace = (goalDistance == PlanGoalDistance.FIVE_K || goalDistance == PlanGoalDistance.TEN_K) && !injurySafe
                    steps.add(step(order++, "WARMUP", "Einlaufen", warmMin * 60, 1, paceZones, floors, maxHr, "Locker + 2 Steigerungen"))
                    if (isShortRace) {
                        repeat(5) { r ->
                            steps.add(step(order++, "INTERVAL", "VO2max ${r + 1}/5", 180, 5, paceZones, floors, maxHr, "5k/VO2max-Tempo"))
                            if (r < 4) steps.add(step(order++, "RECOVERY", "Trabpause", 150, 1, paceZones, floors, maxHr, "2:30m traben"))
                        }
                        steps.add(step(order, "COOLDOWN", "Auslaufen", coolMin * 60, 1, paceZones, floors, maxHr, "Ausrollen"))
                        Quad("VO2max-Intervalle 5×3m", "VO2max", "Maximiert die aerobe Spitzenleistung vor kurzen Wettkämpfen.", 2.0f)
                    } else {
                        val repMin = if (goalDistance == PlanGoalDistance.MARATHON) 15 else 12
                        repeat(3) { r ->
                            steps.add(step(order++, "INTERVAL", "Renntempo ${r + 1}/3", repMin * 60, 3, paceZones, floors, maxHr, "Zieltempo$targetInfo"))
                            if (r < 2) steps.add(step(order++, "RECOVERY", "Trabpause", 180, 1, paceZones, floors, maxHr, "3m traben"))
                        }
                        steps.add(step(order, "COOLDOWN", "Auslaufen", coolMin * 60, 1, paceZones, floors, maxHr, "Auslaufen"))
                        Quad("Renntempo-Blöcke 3×${repMin}m", "Wettkampftempo", "Prägt Ökonomie und Tempogefühl exakt für den Wettkampftag ein.", 1.80f)
                    }
                }
                phaseWeekIdx % 4 == 1 -> {
                    steps.add(step(order++, "WARMUP", "Einlaufen", warmMin * 60, 1, paceZones, floors, maxHr, "10 Min locker"))
                    repeat(5) { r ->
                        steps.add(step(order++, "INTERVAL", "Float-Block ${r + 1}/5", 3 * 60, if (injurySafe) 3 else 4, paceZones, floors, maxHr, "Zügig im Ziel-/Schwellentempo$targetInfo"))
                        if (r < 4) steps.add(step(order++, "RECOVERY", "Aktiver Float (Z2)", 2 * 60, 2, paceZones, floors, maxHr, "Flott weiterrollen, nicht stehen bleiben"))
                    }
                    steps.add(step(order, "COOLDOWN", "Auslaufen", coolMin * 60, 1, paceZones, floors, maxHr, "Auslaufen"))
                    Quad("Wechseltempo „Float“ 5×3m", "Wechseltempo", "Runna-Spezialität: lehrt aktives Erholen knapp unter Wettkampftempo.", 1.88f)
                }
                phaseWeekIdx % 4 == 2 -> {
                    steps.add(step(order++, "WARMUP", "Einlaufen", warmMin * 60, 1, paceZones, floors, maxHr, "10 Min locker"))
                    if (injurySafe) {
                        repeat(4) { r ->
                            steps.add(step(order++, "INTERVAL", "Zieltempo ${r + 1}/4", 6 * 60, 3, paceZones, floors, maxHr, "Kontrolliert$targetInfo"))
                            if (r < 3) steps.add(step(order++, "RECOVERY", "Trabpause", 120, 1, paceZones, floors, maxHr, "2m traben"))
                        }
                        steps.add(step(order, "COOLDOWN", "Auslaufen", coolMin * 60, 1, paceZones, floors, maxHr, "Auslaufen"))
                        Quad("Zieltempo-Serie 4×6m", "Wettkampftempo", "Schonende Schärfung ohne maximale Laktatspitzen.", 1.65f)
                    } else {
                        repeat(6) { r ->
                            steps.add(step(order++, "INTERVAL", "VO2max ${r + 1}/6", 2 * 60, 5, paceZones, floors, maxHr, "Schnell & sauber"))
                            if (r < 5) steps.add(step(order++, "RECOVERY", "Trabpause", 120, 1, paceZones, floors, maxHr, "2m locker traben"))
                        }
                        steps.add(step(order, "COOLDOWN", "Auslaufen", coolMin * 60, 1, paceZones, floors, maxHr, "Auslaufen"))
                        Quad("VO2max-Schärfung 6×2m", "VO2max", "Kurze knackige Spitzen geben Leichtigkeit und Reserven für das Zieltempo.", 1.98f)
                    }
                }
                else -> {
                    steps.add(step(order++, "WARMUP", "Einlaufen", warmMin * 60, 1, paceZones, floors, maxHr, "10 Min locker"))
                    repeat(2) { r ->
                        steps.add(step(order++, "INTERVAL", "Generalprobe ${r + 1}/2", 16 * 60, 3, paceZones, floors, maxHr, "Zieltempo$targetInfo"))
                        if (r == 0) steps.add(step(order++, "RECOVERY", "Trabpause", 180, 1, paceZones, floors, maxHr, "3m locker"))
                    }
                    steps.add(step(order, "COOLDOWN", "Auslaufen", coolMin * 60, 1, paceZones, floors, maxHr, "Ausrollen"))
                    Quad("Renntempo-Probe 2×16m", "Wettkampftempo", "Die große Generalprobe vor dem Tapering für maximales Selbstvertrauen.", 1.82f)
                }
            }
            TrainingPhase.TAPER -> error("Handled above")
        }

        val totalMin = steps.sumOf { it.durationSeconds } / 60
        return StructuredWorkout(
            id = "$planId-w$weekNumber-${date}-q1",
            createdAt = createdAt,
            targetDate = date.toString(),
            title = title,
            sportType = "RUNNING",
            focusCategory = focus,
            readinessAssessment = "Woche $weekNumber • ${phase.label}${if (isDeload) " (Entlastung)" else ""}",
            coachReasoning = reasoning,
            estimatedTrainingLoad = (totalMin * loadMul).roundToInt(),
            estimatedDurationMinutes = totalMin,
            steps = steps,
        ).alignWithGarminHrZones(floors, maxHr)
    }

    private fun buildSecondaryQualityWorkout(
        planId: String,
        weekNumber: Int,
        phaseWeekIdx: Int,
        date: LocalDate,
        targetMin: Int,
        goalDistance: PlanGoalDistance,
        phase: TrainingPhase,
        paceZones: DynamicPaceZones,
        floors: List<Int>,
        maxHr: Int,
        createdAt: String,
        injurySafe: Boolean = false,
        isHillyOrTrail: Boolean = false,
    ): StructuredWorkout {
        if (phase == TrainingPhase.BASE || injurySafe) {
            return buildEasyRunWorkout(
                planId = planId,
                weekNumber = weekNumber,
                date = date,
                durationMin = targetMin,
                phase = phase,
                isDeload = false,
                paceZones = paceZones,
                floors = floors,
                maxHr = maxHr,
                createdAt = createdAt,
                withStrides = true,
                titleOverride = "GA1 mit Lauf-ABC & Strides",
            )
        }

        val warmMin = 10
        val coolMin = 8
        val steps = mutableListOf<WorkoutStep>()
        var order = 1
        val (title, focus, reasoning, loadMul) = when (phaseWeekIdx % 3) {
            1 -> {
                steps.add(step(order++, "WARMUP", "Einlaufen bis zum Hügel", warmMin * 60, 1, paceZones, floors, maxHr, "Am Fuß des Hügels Back/Lap drücken", waitForLapPress = true))
                repeat(6) { r ->
                    steps.add(step(order++, "INTERVAL", if (isHillyOrTrail) "Hügel ${r + 1}/6" else "Anstieg ${r + 1}/6", 60, 4, paceZones, floors, maxHr, "Kraftvoll bergauf, aufrechte Hüfte"))
                    if (r < 5) steps.add(step(order++, "RECOVERY", "Zurück zum Fuß des Hügels", 90, 1, paceZones, floors, maxHr, "Locker zurücktraben – am Fuß Back/Lap drücken", waitForLapPress = true))
                }
                steps.add(step(order, "COOLDOWN", "Auslaufen", coolMin * 60, 1, paceZones, floors, maxHr, "Ausrollen"))
                Quad("Hügel-Intervalle 6×60s", "Hügelkraft", "Kraftausdauer am Berg ohne die hohe Aufprallbelastung schneller Flach-Sprints. Vor jedem Anstieg am Fuß des Hügels Back/Lap drücken.", 1.72f)
            }
            2 -> {
                val block = ((targetMin - warmMin - coolMin) / 3).coerceIn(6, 9)
                steps.add(step(order++, "WARMUP", "Einlaufen", warmMin * 60, 1, paceZones, floors, maxHr, "Locker starten"))
                steps.add(step(order++, "MAIN", "Stufe 1 (Z2)", block * 60, 2, paceZones, floors, maxHr, "Locker aerob"))
                steps.add(step(order++, "INTERVAL", "Stufe 2 (Z3)", block * 60, 3, paceZones, floors, maxHr, "Tempodauerlauf"))
                steps.add(step(order++, "INTERVAL", "Stufe 3 (Z4)", (block - 1).coerceAtLeast(4) * 60, 4, paceZones, floors, maxHr, "Kontrolliert schnell"))
                steps.add(step(order, "COOLDOWN", "Auslaufen", coolMin * 60, 1, paceZones, floors, maxHr, "Ausrollen"))
                Quad("Stufen-Progression", "Progression", "Drei aufsteigende Stufen (Z2→Z3→Z4) für starkes Pacing und Tempogefühl.", 1.70f)
            }
            else -> {
                val tempoMin = (targetMin - warmMin - coolMin).coerceIn(18, 28)
                val isTempoZ3 = goalDistance == PlanGoalDistance.HALF_MARATHON || goalDistance == PlanGoalDistance.MARATHON || phase == TrainingPhase.BUILD
                val zone = if (isTempoZ3) 3 else 4
                steps.add(step(order++, "WARMUP", "Einlaufen", warmMin * 60, 1, paceZones, floors, maxHr, "Locker einlaufen"))
                steps.add(step(order++, "INTERVAL", "Aerobes Tempo (GA2)", tempoMin * 60, zone, paceZones, floors, maxHr, "Gleichmäßiger Rhythmus"))
                steps.add(step(order, "COOLDOWN", "Auslaufen", coolMin * 60, 1, paceZones, floors, maxHr, "Auslaufen"))
                Quad("GA2 Tempo (${tempoMin}m)", "Aerobes Tempo", "Zweite kompakte Qualitätseinheit der Woche für aerobe Effizienz.", 1.65f)
            }
        }

        val totalMin = steps.sumOf { it.durationSeconds } / 60
        return StructuredWorkout(
            id = "$planId-w$weekNumber-${date}-q2",
            createdAt = createdAt,
            targetDate = date.toString(),
            title = title,
            sportType = "RUNNING",
            focusCategory = focus,
            readinessAssessment = "Woche $weekNumber • ${phase.label}",
            coachReasoning = reasoning,
            estimatedTrainingLoad = (totalMin * loadMul).roundToInt(),
            estimatedDurationMinutes = totalMin,
            steps = steps,
        ).alignWithGarminHrZones(floors, maxHr)
    }

    private fun buildTaperSharpenWorkout(
        planId: String,
        weekNumber: Int,
        date: LocalDate,
        goalDistance: PlanGoalDistance,
        paceZones: DynamicPaceZones,
        floors: List<Int>,
        maxHr: Int,
        createdAt: String,
        isRaceWeek: Boolean,
    ): StructuredWorkout {
        val reps = if (isRaceWeek) 3 else 4
        val repMin = if (isRaceWeek) 3 else 4
        val steps = mutableListOf<WorkoutStep>()
        var order = 1
        steps.add(step(order++, "WARMUP", "Locker einlaufen", 600, 1, paceZones, floors, maxHr, "Entspannt einrollen"))
        repeat(reps) { r ->
            steps.add(step(order++, "INTERVAL", "Renntempo ${r + 1}/$reps", repMin * 60, 3, paceZones, floors, maxHr, "Spritzig, aber nicht erschöpfend (${goalDistance.label}-Tempo)"))
            if (r < reps - 1) {
                steps.add(step(order++, "RECOVERY", "Trabpause", 120, 1, paceZones, floors, maxHr, "2 Min locker traben"))
            }
        }
        steps.add(step(order, "COOLDOWN", "Auslaufen", 480, 1, paceZones, floors, maxHr, "Locker auslaufen"))

        val totalMin = steps.sumOf { it.durationSeconds } / 60
        return StructuredWorkout(
            id = "$planId-w$weekNumber-${date}-taper",
            createdAt = createdAt,
            targetDate = date.toString(),
            title = "Taper-Spritzigkeit ${reps}×${repMin}m",
            sportType = "RUNNING",
            focusCategory = "Tapering",
            readinessAssessment = "Woche $weekNumber • Tapering",
            coachReasoning = "Kurze Renntempo-Reize halten die Muskelspannung hoch, während der reduzierte Umfang Müdigkeit abbaut.",
            estimatedTrainingLoad = (totalMin * 1.4f).roundToInt(),
            estimatedDurationMinutes = totalMin,
            steps = steps,
        ).alignWithGarminHrZones(floors, maxHr)
    }

    private fun buildRaceDayWorkout(
        planId: String,
        planName: String,
        weekNumber: Int,
        date: LocalDate,
        goalDistance: PlanGoalDistance,
        paceZones: DynamicPaceZones,
        floors: List<Int>,
        maxHr: Int,
        createdAt: String,
        targetPaceText: String? = null,
    ): StructuredWorkout {
        val estMainSec = ((goalDistance.distanceKm.coerceAtLeast(5f) * paceZones.thresholdPaceSecKm * when (goalDistance) {
            PlanGoalDistance.FIVE_K -> 0.96f
            PlanGoalDistance.TEN_K -> 1.00f
            PlanGoalDistance.HALF_MARATHON -> 1.05f
            PlanGoalDistance.MARATHON -> 1.12f
            else -> 1.05f
        })).roundToInt()
        val mainZone = when (goalDistance) {
            PlanGoalDistance.FIVE_K -> 5
            PlanGoalDistance.TEN_K -> 4
            else -> 3
        }
        val mainNote = if (targetPaceText != null) {
            "Zielpace ~$targetPaceText – kontrolliert anlaufen und gleichmäßig halten"
        } else {
            "Kontrolliert starten, gleichmäßiges Pacing halten"
        }

        val steps = listOf(
            step(1, "WARMUP", "Wettkampf-Warmup", 600, 1, paceZones, floors, maxHr, "Locker einlaufen + 2–3 kurze Steigerungen"),
            step(2, "MAIN", "Wettkampf: ${goalDistance.label}", estMainSec, mainZone, paceZones, floors, maxHr, mainNote),
            step(3, "COOLDOWN", "Auslaufen & Erholung", 300, 1, paceZones, floors, maxHr, "Ruhig ausrollen & trinken"),
        )
        val totalMin = steps.sumOf { it.durationSeconds } / 60

        return StructuredWorkout(
            id = "$planId-w$weekNumber-${date}-race",
            createdAt = createdAt,
            targetDate = date.toString(),
            title = "Wettkampf: $planName",
            sportType = "RUNNING",
            focusCategory = "Wettkampf",
            readinessAssessment = "Zieltag • ${goalDistance.label}",
            coachReasoning = if (targetPaceText != null) {
                "Heute erntest du die Arbeit deines gesamten Trainingszyklus. Angepeilte Zielpace: $targetPaceText."
            } else {
                "Heute erntest du die Arbeit deines gesamten Trainingszyklus. Starte kontrolliert und vertraue deinem Training!"
            },
            estimatedTrainingLoad = (totalMin * 2.1f).roundToInt(),
            estimatedDurationMinutes = totalMin,
            steps = steps,
        ).alignWithGarminHrZones(floors, maxHr)
    }

    private fun step(
        order: Int,
        phase: String,
        title: String,
        durationSeconds: Int,
        zone: Int,
        paceZones: DynamicPaceZones,
        floors: List<Int>,
        maxHr: Int,
        notes: String,
        waitForLapPress: Boolean = false,
    ): WorkoutStep {
        val (zMin, zMax) = getGarminHrZoneRange(zone, floors, maxHr)
        return WorkoutStep(
            stepOrder = order,
            phase = phase,
            title = title,
            durationSeconds = durationSeconds,
            targetHrZone = zone,
            targetHrBpmMin = zMin,
            targetHrBpmMax = zMax,
            targetPaceOrPower = paceZones.rangeForZone(zone),
            notes = notes,
            waitForLapPress = waitForLapPress,
        )
    }

    private fun estimateWorkoutDistanceKm(workout: StructuredWorkout, paceZones: DynamicPaceZones): Float {
        val lt = paceZones.thresholdPaceSecKm.toFloat()
        var km = 0f
        workout.steps.forEach { s ->
            val zoneMul = when (s.targetHrZone) {
                1 -> 1.27f
                2 -> 1.17f
                3 -> 1.07f
                4 -> 1.00f
                else -> 0.92f
            }
            val secPerKm = (lt * zoneMul).coerceAtLeast(180f)
            km += s.durationSeconds.toFloat() / secPerKm
        }
        return (km * 10f).roundToInt() / 10f
    }

    private fun estimateWeeklyDistanceFromMinutes(minutes: Int, paceZones: DynamicPaceZones): Float {
        val avgSecPerKm = paceZones.thresholdPaceSecKm * 1.14f
        val km = (minutes * 60f) / avgSecPerKm
        return (km * 10f).roundToInt() / 10f
    }

    private fun cyclingHrRange(zone: Int, floors: List<Int>, maxHr: Int): Pair<Int, Int> {
        val (rMin, rMax) = getGarminHrZoneRange(zone, floors, maxHr)
        val offset = 5 // Physiologischer Rad-HF-Offset ggü. Laufen (-5 bpm)
        return (rMin - offset).coerceAtLeast(85) to (rMax - offset).coerceAtLeast(95)
    }

    private fun buildWeekCyclingWorkouts(
        planId: String,
        weekNumber: Int,
        weekMonday: LocalDate,
        raceDate: LocalDate,
        phase: TrainingPhase,
        isDeload: Boolean,
        isRaceWeek: Boolean,
        cyclingDays: List<Int>,
        baseDurationMin: Int,
        floors: List<Int>,
        maxHr: Int,
        createdAt: String,
        today: LocalDate,
        injurySafe: Boolean,
        goalAmbition: PlanGoalAmbition,
    ): List<PlannedWorkout> {
        if (cyclingDays.isEmpty()) return emptyList()
        val list = mutableListOf<PlannedWorkout>()

        cyclingDays.forEach { dayVal ->
            val date = weekMonday.plusDays((dayVal - 1).toLong())
            if (date.isBefore(today)) return@forEach
            if (isRaceWeek && ChronoUnit.DAYS.between(date, raceDate) < 3) return@forEach

            val durationMin = when {
                isRaceWeek -> 35
                phase == TrainingPhase.TAPER -> (baseDurationMin * 0.65f).roundToInt().coerceAtLeast(45)
                isDeload -> (baseDurationMin * 0.75f).roundToInt().coerceAtLeast(45)
                else -> baseDurationMin
            }
            val allowHardRide = !isRaceWeek && !isDeload && !injurySafe &&
                goalAmbition != PlanGoalAmbition.FINISH &&
                (phase == TrainingPhase.BUILD || phase == TrainingPhase.PEAK) &&
                durationMin >= 65

            val rideVariant = when {
                isRaceWeek -> "RACE_WEEK"
                isDeload -> "COFFEE_RIDE"
                allowHardRide && weekNumber % 4 == 3 -> "MUSCULAR_FORCE"
                allowHardRide && weekNumber % 4 == 0 -> "SWEET_SPOT"
                weekNumber % 4 == 2 -> "CADENCE_SPIN"
                weekNumber % 4 == 3 -> "PANORAMA_GA1"
                else -> "GA1"
            }

            val (z1Min, z1Max) = cyclingHrRange(1, floors, maxHr)
            val (z2Min, z2Max) = cyclingHrRange(2, floors, maxHr)
            val (z3Min, z3Max) = cyclingHrRange(3, floors, maxHr)

            val steps = mutableListOf<WorkoutStep>()
            var order = 1
            val warmMin = if (durationMin <= 40) 5 else 10
            val coolMin = if (durationMin <= 40) 5 else 10
            steps.add(WorkoutStep(order++, "WARMUP", "Locker einfahren", warmMin * 60, 1, z1Min, z1Max, "90–95 rpm locker", "Runder Tritt, Rad-HF inkl. −5 bpm Offset"))

            val (title, focus, reasoning, loadMul) = when (rideVariant) {
                "RACE_WEEK" -> {
                    val mainMin = (durationMin - warmMin - coolMin).coerceAtLeast(15)
                    steps.add(WorkoutStep(order++, "MAIN", "Beine locker drehen", mainMin * 60, 1, z1Min, z1Max, "90+ rpm sehr leicht", "Reine Durchblutung vor dem Wettkampf"))
                    Quad("Rennrad Beine lockern", "Rad · Tapering", "Sehr leichte Ausfahrt zur Durchblutung ohne Muskelermüdung vor dem Rennen.", 0.70f)
                }
                "COFFEE_RIDE" -> {
                    val mainMin = (durationMin - warmMin - coolMin).coerceAtLeast(25)
                    steps.add(WorkoutStep(order++, "MAIN", "Entspannte Ausfahrt", mainMin * 60, 1, z1Min, z1Max, "85–90 rpm locker", "Deload: Genussfahrt mit leichtem Puls"))
                    Quad("Rennrad Coffee Ride", "Rad · Erholung", "Entlastungswoche: entspanntes Pedalieren fördert die Regeneration der Laufmuskulatur.", 0.75f)
                }
                "CADENCE_SPIN" -> {
                    val blockMin = 16 // 4x(3m high cadence + 1m easy)
                    val baseMin = (durationMin - warmMin - coolMin - blockMin).coerceAtLeast(20)
                    steps.add(WorkoutStep(order++, "MAIN", "GA1 Einrollen", baseMin * 60, 2, z2Min, z2Max, "85–90 rpm GA1", "Grundlagenausdauer (Rad-HF −5 bpm)"))
                    repeat(4) { r ->
                        steps.add(WorkoutStep(order++, "INTERVAL", "Frequenz ${r + 1}/4", 3 * 60, 2, z2Min, z2Max, "98–105 rpm rund", "Hohe Trittfrequenz ohne Hüpfen im Sattel"))
                        if (r < 3) steps.add(WorkoutStep(order++, "RECOVERY", "Normal treten", 60, 1, z1Min, z1Max, "85 rpm locker", "Kurz durchatmen"))
                    }
                    Quad("Rennrad Kadenz-Spiel", "Rad · Kadenz", "4×3 Min. hohe Trittfrequenz lockert die Laufbeine und schult die neuromuskuläre Ansteuerung.", 0.90f)
                }
                "MUSCULAR_FORCE" -> {
                    val blockMin = 24 // 3x6m + 2x3m
                    val baseMin = (durationMin - warmMin - coolMin - blockMin).coerceAtLeast(18)
                    steps.add(WorkoutStep(order++, "MAIN", "GA1 Basis", baseMin * 60, 2, z2Min, z2Max, "85–95 rpm GA1", "Aerobes Fundament (Rad-HF −5 bpm)"))
                    repeat(3) { r ->
                        steps.add(WorkoutStep(order++, "INTERVAL", "Kraftausdauer ${r + 1}/3", 6 * 60, 3, z3Min, z3Max, "65–72 rpm (Berg/Gang)", "Gleichmäßig druckvoll im Sattel"))
                        if (r < 2) steps.add(WorkoutStep(order++, "RECOVERY", "Locker rollen", 3 * 60, 1, z1Min, z1Max, "90+ rpm locker", "Beine ausschütteln"))
                    }
                    Quad("Rad Kraftausdauer 3×6m", "Rad · Kraftausdauer", "Gelenkschonender Kraftaufbau für Hüfte und Oberschenkel – hilft auch bei Lauf-Anstiegen.", 1.05f)
                }
                "SWEET_SPOT" -> {
                    val blockMin = 25 // 2x10m + 5m
                    val baseMin = (durationMin - warmMin - coolMin - blockMin).coerceAtLeast(18)
                    steps.add(WorkoutStep(order++, "MAIN", "GA1 Basis", baseMin * 60, 2, z2Min, z2Max, "85–95 rpm GA1", "Aerob einrollen"))
                    repeat(2) { r ->
                        steps.add(WorkoutStep(order++, "INTERVAL", "Sweet-Spot ${r + 1}/2", 10 * 60, 3, z3Min, z3Max, "85–90 rpm zügig", "Oberes Z3/unteres Tempo (Rad-HF −5 bpm)"))
                        if (r == 0) steps.add(WorkoutStep(order++, "RECOVERY", "Locker rollen", 5 * 60, 1, z1Min, z1Max, "90 rpm locker", "Erholen"))
                    }
                    Quad("Rad Sweet-Spot 2×10m", "Rad · Sweet-Spot", "Sehr effektive aerobe Dauerbelastung ohne die Aufprallkräfte eines Tempolaufs.", 1.08f)
                }
                "PANORAMA_GA1" -> {
                    val mainMin = (durationMin - warmMin - coolMin).coerceAtLeast(25)
                    steps.add(WorkoutStep(order++, "MAIN", "Wellige GA1-Runde", mainMin * 60, 2, z2Min, z2Max, "80–95 rpm GA1", "Bergauf rechtzeitig schalten, HF in Z2 halten"))
                    Quad("Rennrad Panorama GA1", "Rad · Grundlagen", "Gleichmäßige, wellige Grundlagen-Ausfahrt (HF-Zonen physiologisch −5 bpm).", 0.88f)
                }
                else -> {
                    val mainMin = (durationMin - warmMin - coolMin).coerceAtLeast(25)
                    steps.add(WorkoutStep(order++, "MAIN", "Rennrad GA1 Ausfahrt", mainMin * 60, 2, z2Min, z2Max, "85–95 rpm GA1", "Gelenkschonendes Grundlagenvolumen (Rad-HF −5 bpm)"))
                    Quad("Rennrad GA1 Ausfahrt", "Rad · Grundlagen", "Rennrad-Cross-Training baut aerobe Kapazität ohne Stoßbelastung auf Gelenke und Rücken auf.", 0.85f)
                }
            }

            steps.add(WorkoutStep(order, "COOLDOWN", "Ausfahren", coolMin * 60, 1, z1Min, z1Max, "Locker rollen", "Puls senken & Beine lockern"))

            val totalMin = steps.sumOf { it.durationSeconds } / 60
            val workout = StructuredWorkout(
                id = "$planId-w$weekNumber-${date}-ride",
                createdAt = createdAt,
                targetDate = date.toString(),
                title = title,
                sportType = "CYCLING",
                focusCategory = focus,
                readinessAssessment = "Woche $weekNumber • ${phase.label}${if (isDeload) " (Entlastung)" else ""}",
                coachReasoning = reasoning,
                estimatedTrainingLoad = (totalMin * loadMul).roundToInt(),
                estimatedDurationMinutes = totalMin,
                steps = steps,
            )
            list.add(
                PlannedWorkout(
                    id = workout.id,
                    scheduledDate = date.toString(),
                    workout = workout,
                    planId = planId,
                    planWeekNumber = weekNumber,
                    planPhase = phase.name,
                    isDeloadWeek = isDeload,
                )
            )
        }
        return list
    }

    private fun buildWeekStrengthWorkouts(
        planId: String,
        weekNumber: Int,
        weekMonday: LocalDate,
        phase: TrainingPhase,
        isDeload: Boolean,
        strengthDays: List<Int>,
        floors: List<Int>,
        maxHr: Int,
        createdAt: String,
        today: LocalDate,
    ): List<PlannedWorkout> {
        if (strengthDays.isEmpty()) return emptyList()
        val list = mutableListOf<PlannedWorkout>()

        strengthDays.forEach { dayVal ->
            val date = weekMonday.plusDays((dayVal - 1).toLong())
            if (date.isBefore(today)) return@forEach

            val rounds = if (isDeload) 2 else 3
            val (template, title, focus, reasoning) = when (weekNumber % 3) {
                1 -> Quad(
                    ManualWorkoutTemplate.STRENGTH_CORE,
                    "Core & LWS-Stabilität",
                    "Kraft · Core",
                    "Stärkt die tiefe Rumpfmuskulatur, schützt die Lendenwirbelsäule und stabilisiert deinen Laufstil ($rounds Runden).",
                )
                2 -> Quad(
                    ManualWorkoutTemplate.STRENGTH_LEGS,
                    "Einbein-Kraft & Ökonomie",
                    "Kraft · Beine",
                    "Gleicht muskuläre Dysbalancen aus und verbessert den Abdruck sowie die Laufökonomie ($rounds Runden).",
                )
                else -> Quad(
                    ManualWorkoutTemplate.STRENGTH_MOBILITY,
                    "Hüft-Mobility & Stabi",
                    "Mobility & Stabi",
                    "Erhält geschmeidige Hüftbeuger und starke Fußgelenke für verletzungsfreies Steigern ($rounds Runden).",
                )
            }
            val steps = AiCoachEngine.buildDetailedStrengthSteps(template, rounds, floors, maxHr)
            val totalMin = (steps.sumOf { it.durationSeconds } / 60).coerceAtLeast(15)
            val workout = StructuredWorkout(
                id = "$planId-w$weekNumber-${date}-str",
                createdAt = createdAt,
                targetDate = date.toString(),
                title = title,
                sportType = "STRENGTH_TRAINING",
                focusCategory = focus,
                readinessAssessment = "Woche $weekNumber • ${phase.label}${if (isDeload) " (Entlastung)" else ""}",
                coachReasoning = reasoning,
                estimatedTrainingLoad = if (isDeload) 22 else 30,
                estimatedDurationMinutes = totalMin,
                steps = steps,
            )
            list.add(
                PlannedWorkout(
                    id = workout.id,
                    scheduledDate = date.toString(),
                    workout = workout,
                    planId = planId,
                    planWeekNumber = weekNumber,
                    planPhase = phase.name,
                    isDeloadWeek = isDeload,
                )
            )
        }
        return list
    }

    private fun generatePureCyclingPlan(
        name: String,
        goalDistance: PlanGoalDistance,
        raceDate: LocalDate,
        totalWeeks: Int,
        sessionsPerWeek: Int,
        trainingDays: List<Int>,
        longRideDay: Int,
        todayHealth: DailyHealthSummary,
        recentActivities: List<GarminActivity>,
        thresholdOverrideSecKm: Int,
        goalAmbition: PlanGoalAmbition,
        terrainProfile: PlanTerrainProfile,
        focusPriority: PlanFocusPriority,
        constraintNote: String,
        strengthSessionsPerWeek: Int,
        strengthDays: List<Int>,
        isOpenEnd: Boolean,
        progressionStyle: PlanProgressionStyle,
        difficultyLevel: PlanDifficultyLevel,
        cyclingGuidanceMode: CyclingGuidanceMode,
        ftpWatts: Int,
        crossRunSessionsPerWeek: Int,
        crossRunDays: List<Int>,
        crossRunDurationMinutes: Int,
    ): GeneratedPlanResult {
        val today = LocalDate.now()
        val safeWeeks = if (isOpenEnd) 12 else totalWeeks.coerceIn(goalDistance.minWeeks, goalDistance.maxWeeks)
        val safeSessions = sessionsPerWeek.coerceIn(2, 6)
        val normalizedDays = normalizeTrainingDays(trainingDays, safeSessions, longRideDay)
        val effectiveLongRideDay = if (normalizedDays.contains(longRideDay)) longRideDay else normalizedDays.last()

        val safeCrossRunCount = crossRunSessionsPerWeek.coerceIn(0, 2)
        val safeCrossRunDur = crossRunDurationMinutes.coerceIn(25, 75)
        val normalizedCrossRunDays = if (safeCrossRunCount > 0) {
            val valid = crossRunDays.filter { it in 1..7 }.distinct().sorted()
            if (valid.size == safeCrossRunCount) valid else suggestCrossTrainingDays(normalizedDays, safeCrossRunCount)
        } else emptyList()

        val safeStrengthCount = strengthSessionsPerWeek.coerceIn(0, 2)
        val normalizedStrengthDays = if (safeStrengthCount > 0) {
            val valid = strengthDays.filter { it in 1..7 }.distinct().sorted()
            if (valid.size == safeStrengthCount) valid
            else suggestCrossTrainingDays(normalizedDays, safeStrengthCount, excludeDays = normalizedCrossRunDays)
        } else emptyList()

        val planId = "plan-bike-${UUID.randomUUID().toString().take(8)}"
        val createdAtStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
        val floors = todayHealth.hrZoneFloors
        val maxHr = todayHealth.maxHrConfigured
        val paceZones = calculateDynamicPaceZones(todayHealth, recentActivities, thresholdOverrideSecKm = thresholdOverrideSecKm)

        val planStartMonday = if (isOpenEnd) {
            today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        } else {
            raceDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks((safeWeeks - 1).toLong())
        }
        val effectiveRaceDate = if (isOpenEnd) {
            planStartMonday.plusWeeks((safeWeeks - 1).toLong()).plusDays(6)
        } else raceDate

        val allocation = calculatePhaseAllocation(safeWeeks, goalDistance)
        val injurySafe = isInjurySensitive(focusPriority, constraintNote)
        val baselineMinutes = estimateBaselineWeeklyCyclingMinutes(recentActivities, safeSessions, today)
        val basePeakCap = when (goalDistance) {
            PlanGoalDistance.BIKE_MARATHON -> (safeSessions * 105).coerceIn(300, 680)
            PlanGoalDistance.BIKE_MOUNTAIN -> (safeSessions * 95).coerceIn(270, 580)
            PlanGoalDistance.BIKE_GRAN_FONDO -> (safeSessions * 90).coerceIn(250, 540)
            PlanGoalDistance.BIKE_BASE -> (safeSessions * 80).coerceIn(220, 480)
            else -> (safeSessions * 88).coerceIn(240, 520)
        }
        val diffCapMul = when (difficultyLevel) {
            PlanDifficultyLevel.RELAXED -> 0.88f
            PlanDifficultyLevel.BALANCED -> 1.00f
            PlanDifficultyLevel.CHALLENGING -> 1.10f
        }
        val peakCap = (basePeakCap * diffCapMul * if (injurySafe) 0.90f else 1.0f).roundToInt()
        val baseGrowthMul = when (difficultyLevel) {
            PlanDifficultyLevel.RELAXED -> 1.25f
            PlanDifficultyLevel.BALANCED -> 1.42f
            PlanDifficultyLevel.CHALLENGING -> 1.56f
        }
        val growthMul = if (injurySafe) baseGrowthMul.coerceAtMost(1.30f) else baseGrowthMul
        val isLinear = progressionStyle == PlanProgressionStyle.LINEAR
        val peakTargetMin = if (isLinear) baselineMinutes else (baselineMinutes * growthMul).roundToInt()
            .coerceIn(baselineMinutes + 30, peakCap.coerceAtLeast(baselineMinutes + 30))

        val weekPhases = if (isOpenEnd) {
            (1..safeWeeks).map { w ->
                when (((w - 1) / 4) % 3) {
                    0 -> TrainingPhase.BASE
                    1 -> TrainingPhase.BUILD
                    else -> TrainingPhase.PEAK
                }
            }
        } else {
            (1..safeWeeks).map { w ->
                when {
                    w <= allocation.baseWeeks -> TrainingPhase.BASE
                    w <= allocation.baseWeeks + allocation.buildWeeks -> TrainingPhase.BUILD
                    w <= allocation.baseWeeks + allocation.buildWeeks + allocation.peakWeeks -> TrainingPhase.PEAK
                    else -> TrainingPhase.TAPER
                }
            }
        }
        val deloadFlags = (1..safeWeeks).map { w ->
            val phase = weekPhases[w - 1]
            val nextIsTaper = !isOpenEnd && w < safeWeeks && weekPhases[w] == TrainingPhase.TAPER
            phase != TrainingPhase.TAPER && !nextIsTaper && (w % 4 == 0)
        }

        val loadIndices = (1..safeWeeks).filter { weekPhases[it - 1] != TrainingPhase.TAPER && !deloadFlags[it - 1] }
        val loadSteps = (loadIndices.size - 1).coerceAtLeast(1)
        val maxGrowthRate = if (injurySafe) 1.05f else when (difficultyLevel) {
            PlanDifficultyLevel.RELAXED -> 1.05f
            PlanDifficultyLevel.BALANCED -> 1.075f
            PlanDifficultyLevel.CHALLENGING -> 1.095f
        }
        val growthFactor = if (isLinear) 1.0f else (peakTargetMin.toDouble() / baselineMinutes.toDouble()).coerceAtLeast(1.0)
            .pow(1.0 / loadSteps.toDouble()).toFloat().coerceIn(1.0f, maxGrowthRate)

        val weekTargetMinutes = IntArray(safeWeeks)
        var rollingMin = baselineMinutes.toFloat()
        for (w in 1..safeWeeks) {
            val idx = w - 1
            val phase = weekPhases[idx]
            val isDeload = deloadFlags[idx]
            val deloadMul = if (isLinear) 0.82f else 0.75f
            weekTargetMinutes[idx] = when {
                phase == TrainingPhase.TAPER -> {
                    val isEventWeek = (w == safeWeeks)
                    when {
                        isEventWeek -> (peakTargetMin * 0.45f).roundToInt().coerceAtLeast(90)
                        w - (safeWeeks - allocation.taperWeeks) == 1 -> (peakTargetMin * 0.72f).roundToInt()
                        else -> (peakTargetMin * 0.58f).roundToInt()
                    }
                }
                isDeload -> (rollingMin * deloadMul).roundToInt().coerceAtLeast(100)
                else -> {
                    val v = rollingMin.roundToInt().coerceAtMost(peakTargetMin)
                    rollingMin = (rollingMin * growthFactor).coerceAtMost(peakTargetMin.toFloat())
                    v
                }
            }
        }

        val allPlannedWorkouts = mutableListOf<PlannedWorkout>()
        val weekSummaries = mutableListOf<TrainingPlanWeekSummary>()
        val phaseCounters = mutableMapOf<TrainingPhase, Int>()

        for (w in 1..safeWeeks) {
            val idx = w - 1
            val phase = weekPhases[idx]
            val isDeload = deloadFlags[idx]
            val phaseWeekIdx = phaseCounters.getOrDefault(phase, 0)
            if (!isDeload) phaseCounters[phase] = phaseWeekIdx + 1
            val isEventWeek = !isOpenEnd && w == safeWeeks && goalDistance != PlanGoalDistance.BIKE_BASE
            val weekMonday = planStartMonday.plusWeeks(idx.toLong())
            val weekSunday = weekMonday.plusDays(6)
            val targetMin = weekTargetMinutes[idx]

            val primaryRides = buildPrimaryCyclingWeekWorkouts(
                planId = planId,
                planName = name.ifBlank { goalDistance.label },
                goalDistance = goalDistance,
                weekNumber = w,
                phaseWeekIdx = phaseWeekIdx,
                weekMonday = weekMonday,
                eventDate = effectiveRaceDate,
                phase = phase,
                isDeload = isDeload,
                isEventWeek = isEventWeek,
                targetWeekMinutes = targetMin,
                rideDays = normalizedDays,
                longRideDay = effectiveLongRideDay,
                floors = floors,
                maxHr = maxHr,
                ftpWatts = ftpWatts,
                createdAt = createdAtStr,
                today = today,
                goalAmbition = goalAmbition,
                injurySafe = injurySafe,
                difficultyLevel = difficultyLevel,
            )

            val crossRuns = if (isEventWeek) emptyList() else buildCrossRunWorkouts(
                planId = planId,
                weekNumber = w,
                weekMonday = weekMonday,
                phase = phase,
                isDeload = isDeload,
                crossRunDays = normalizedCrossRunDays,
                baseDurationMin = safeCrossRunDur,
                paceZones = paceZones,
                floors = floors,
                maxHr = maxHr,
                createdAt = createdAtStr,
                today = today,
            )

            val strengthWorkouts = if (isEventWeek) emptyList() else buildWeekStrengthWorkouts(
                planId = planId,
                weekNumber = w,
                weekMonday = weekMonday,
                phase = phase,
                isDeload = isDeload,
                strengthDays = normalizedStrengthDays,
                floors = floors,
                maxHr = maxHr,
                createdAt = createdAtStr,
                today = today,
            )

            val weekWorkouts = (primaryRides + crossRuns + strengthWorkouts)
                .sortedWith(compareBy({ it.scheduledDate }, { it.workout.sportType }))
            allPlannedWorkouts.addAll(weekWorkouts)

            val computedTotalMin = weekWorkouts.sumOf { it.workout.estimatedDurationMinutes }
            val computedBikeMin = primaryRides.sumOf { it.workout.estimatedDurationMinutes }
            val estBikeKm = (computedBikeMin / 60f) * 27f
            val focusNote = when {
                isEventWeek -> "Event-Woche: Beine locker halten & frisch an den Start"
                isDeload -> "Entlastungswoche (3:1): Umfang reduziert zur Superkompensation"
                phase == TrainingPhase.BASE -> "Basisphase (Rad): GA1, Kadenz & Kraftausdauer"
                phase == TrainingPhase.BUILD -> "Aufbauphase (Rad): Sweet-Spot & Over-Unders"
                phase == TrainingPhase.PEAK -> "Peak-Phase (Rad): Schwelle, VO2max & Event-Simulation"
                else -> "Tapering: Umfang runter, kurze Openers erhalten"
            }

            weekSummaries.add(
                TrainingPlanWeekSummary(
                    weekNumber = w,
                    startDate = weekMonday.toString(),
                    endDate = weekSunday.toString(),
                    phase = phase,
                    isDeload = isDeload,
                    targetDurationMinutes = if (computedTotalMin > 0) computedTotalMin else targetMin,
                    targetDistanceKm = estBikeKm,
                    sessionCount = weekWorkouts.size,
                    focusNote = focusNote,
                    targetCyclingMinutes = computedBikeMin,
                    strengthSessionCount = strengthWorkouts.size,
                )
            )
        }

        val effectiveStart = allPlannedWorkouts.minByOrNull { it.scheduledDate }?.scheduledDate ?: today.toString()
        val plan = TrainingPlan(
            id = planId,
            name = name.trim().ifBlank {
                when (goalDistance) {
                    PlanGoalDistance.BIKE_BASE -> "Rennrad Grundlagen"
                    PlanGoalDistance.BIKE_OPEN_END -> "Rennrad Open-End"
                    else -> "${goalDistance.label} Plan"
                }
            },
            goalDistance = goalDistance,
            startDate = effectiveStart,
            raceDate = effectiveRaceDate.toString(),
            totalWeeks = safeWeeks,
            sessionsPerWeek = safeSessions,
            trainingDays = normalizedDays,
            longRunDay = effectiveLongRideDay,
            baselineWeeklyMinutes = baselineMinutes,
            createdAt = createdAtStr,
            weeks = weekSummaries,
            goalAmbition = goalAmbition,
            targetTimeMinutes = null,
            terrainProfile = terrainProfile,
            focusPriority = focusPriority,
            constraintNote = constraintNote.trim(),
            strengthSessionsPerWeek = safeStrengthCount,
            strengthDays = normalizedStrengthDays,
            isOpenEnd = isOpenEnd,
            progressionStyle = progressionStyle,
            difficultyLevel = difficultyLevel,
            primarySport = PlanPrimarySport.CYCLING,
            cyclingGuidanceMode = cyclingGuidanceMode,
            ftpWatts = ftpWatts,
            crossRunSessionsPerWeek = safeCrossRunCount,
            crossRunDays = normalizedCrossRunDays,
            crossRunDurationMinutes = safeCrossRunDur,
        )

        return GeneratedPlanResult(
            plan = plan,
            plannedWorkouts = allPlannedWorkouts.sortedWith(compareBy({ it.scheduledDate }, { it.workout.sportType })),
        )
    }

    private fun bikeStep(
        order: Int,
        phase: String,
        title: String,
        durationSeconds: Int,
        zone: Int,
        floors: List<Int>,
        maxHr: Int,
        ftpWatts: Int,
        notes: String,
    ): WorkoutStep {
        val (zMin, zMax) = cyclingHrRange(zone, floors, maxHr)
        return WorkoutStep(
            stepOrder = order,
            phase = phase,
            title = title,
            durationSeconds = durationSeconds,
            targetHrZone = zone,
            targetHrBpmMin = zMin,
            targetHrBpmMax = zMax,
            targetPaceOrPower = formatCyclingPowerZone(zone, ftpWatts),
            notes = notes,
        )
    }

    private fun buildPrimaryCyclingWeekWorkouts(
        planId: String,
        planName: String,
        goalDistance: PlanGoalDistance,
        weekNumber: Int,
        phaseWeekIdx: Int,
        weekMonday: LocalDate,
        eventDate: LocalDate,
        phase: TrainingPhase,
        isDeload: Boolean,
        isEventWeek: Boolean,
        targetWeekMinutes: Int,
        rideDays: List<Int>,
        longRideDay: Int,
        floors: List<Int>,
        maxHr: Int,
        ftpWatts: Int,
        createdAt: String,
        today: LocalDate,
        goalAmbition: PlanGoalAmbition,
        injurySafe: Boolean,
        difficultyLevel: PlanDifficultyLevel,
    ): List<PlannedWorkout> {
        val result = mutableListOf<PlannedWorkout>()

        if (isEventWeek) {
            rideDays.forEach { dayVal ->
                val date = weekMonday.plusDays((dayVal - 1).toLong())
                if (date.isBefore(today) || !date.isBefore(eventDate)) return@forEach
                val daysBefore = ChronoUnit.DAYS.between(date, eventDate)
                val isOpeners = daysBefore in 1..2
                val steps = if (isOpeners) {
                    listOf(
                        bikeStep(1, "WARMUP", "Locker einfahren", 10 * 60, 1, floors, maxHr, ftpWatts, "90+ rpm locker"),
                        bikeStep(2, "INTERVAL", "Opener 1/3", 60, 4, floors, maxHr, ftpWatts, "Kurz druckvoll wecken"),
                        bikeStep(3, "RECOVERY", "Locker rollen", 2 * 60, 1, floors, maxHr, ftpWatts, "Erholen"),
                        bikeStep(4, "INTERVAL", "Opener 2/3", 60, 4, floors, maxHr, ftpWatts, "Saubere Trittfrequenz"),
                        bikeStep(5, "RECOVERY", "Locker rollen", 2 * 60, 1, floors, maxHr, ftpWatts, "Erholen"),
                        bikeStep(6, "INTERVAL", "Opener 3/3", 60, 4, floors, maxHr, ftpWatts, "Frisch bleiben"),
                        bikeStep(7, "COOLDOWN", "Ausfahren", 10 * 60, 1, floors, maxHr, ftpWatts, "Locker ausrollen"),
                    )
                } else {
                    listOf(
                        bikeStep(1, "WARMUP", "Einfahren", 8 * 60, 1, floors, maxHr, ftpWatts, "Locker starten"),
                        bikeStep(2, "MAIN", "Lockeres Kurbeln (Z1–Z2)", 24 * 60, 1, floors, maxHr, ftpWatts, "Beine durchbluten"),
                        bikeStep(3, "COOLDOWN", "Ausfahren", 8 * 60, 1, floors, maxHr, ftpWatts, "Entspannt beenden"),
                    )
                }
                val dur = steps.sumOf { it.durationSeconds } / 60
                val w = StructuredWorkout(
                    id = "$planId-w$weekNumber-${date}-ride",
                    createdAt = createdAt,
                    targetDate = date.toString(),
                    title = if (isOpeners) "Taper-Openers 3×1m" else "Beine locker drehen",
                    sportType = "CYCLING",
                    focusCategory = "Rad · Tapering",
                    readinessAssessment = "Woche $weekNumber • Event-Woche",
                    coachReasoning = "Kurze Aktivierung ohne Ermüdung vor dem Event.",
                    estimatedTrainingLoad = (dur * 0.85f).roundToInt(),
                    estimatedDurationMinutes = dur,
                    steps = steps,
                )
                result.add(wrapPlanned(w, date, planId, weekNumber, phase, isDeload = false, isRaceDay = false))
            }

            if (!eventDate.isBefore(today)) {
                val mainMin = when (goalDistance) {
                    PlanGoalDistance.BIKE_MARATHON -> 300
                    PlanGoalDistance.BIKE_MOUNTAIN -> 240
                    else -> 210
                }
                val eventSteps = listOf(
                    bikeStep(1, "WARMUP", "Warm-up", 10 * 60, 1, floors, maxHr, ftpWatts, "Locker einrollen"),
                    bikeStep(2, "MAIN", "Event: ${goalDistance.label}", mainMin * 60, 2, floors, maxHr, ftpWatts, "Gleichmäßiges Pacing, rechtzeitig essen & trinken"),
                    bikeStep(3, "COOLDOWN", "Ausrollen", 10 * 60, 1, floors, maxHr, ftpWatts, "Locker beenden"),
                )
                val evW = StructuredWorkout(
                    id = "$planId-w$weekNumber-${eventDate}-event",
                    createdAt = createdAt,
                    targetDate = eventDate.toString(),
                    title = "Event: $planName",
                    sportType = "CYCLING",
                    focusCategory = "Rad · Wettkampf",
                    readinessAssessment = "Zieltag • ${goalDistance.label}",
                    coachReasoning = "Dein großer Tag auf dem Rad – kontrolliert starten, Verpflegung nach Plan und die Form genießen!",
                    estimatedTrainingLoad = (mainMin * 1.15f).roundToInt(),
                    estimatedDurationMinutes = mainMin + 20,
                    steps = eventSteps,
                )
                result.add(wrapPlanned(evW, eventDate, planId, weekNumber, phase, isDeload = false, isRaceDay = true))
            }
            return result.sortedBy { it.scheduledDate }
        }

        val effectiveLongDay = if (rideDays.contains(longRideDay)) longRideDay else rideDays.last()
        val nonLongDays = rideDays.filter { it != effectiveLongDay }
        val q1Day = nonLongDays.maxByOrNull { circularDayDistance(it, effectiveLongDay) }
        val allowQ2 = when (difficultyLevel) {
            PlanDifficultyLevel.RELAXED -> false
            PlanDifficultyLevel.BALANCED -> rideDays.size >= 4 && !isDeload && phase != TrainingPhase.TAPER && goalAmbition != PlanGoalAmbition.FINISH && !injurySafe
            PlanDifficultyLevel.CHALLENGING -> rideDays.size >= 4 && !isDeload && phase != TrainingPhase.TAPER && !injurySafe
        }
        val q2Day = if (allowQ2 && q1Day != null) {
            nonLongDays.filter { it != q1Day && circularDayDistance(it, q1Day) >= 2 && circularDayDistance(it, effectiveLongDay) >= 2 }
                .maxByOrNull { circularDayDistance(it, effectiveLongDay) }
        } else null

        val longShare = if (rideDays.size == 3) 0.44f else 0.37f
        val maxLongMin = when (goalDistance) {
            PlanGoalDistance.BIKE_MARATHON -> 240
            PlanGoalDistance.BIKE_MOUNTAIN -> 195
            PlanGoalDistance.BIKE_GRAN_FONDO -> 180
            else -> 150
        }
        val longMin = (targetWeekMinutes * longShare).roundToInt().coerceIn(60, maxLongMin)
        val remainingMin = (targetWeekMinutes - longMin).coerceAtLeast(40 * nonLongDays.size)
        val avgOtherMin = (remainingMin.toFloat() / nonLongDays.size.coerceAtLeast(1)).roundToInt()

        rideDays.forEach { dayVal ->
            val date = weekMonday.plusDays((dayVal - 1).toLong())
            if (date.isBefore(today)) return@forEach

            val steps = mutableListOf<WorkoutStep>()
            var order = 1
            val (title, focus, reasoning, loadMul) = when (dayVal) {
                effectiveLongDay -> {
                    val wMin = 10; val cMin = 10
                    val body = (longMin - wMin - cMin).coerceAtLeast(40)
                    steps.add(bikeStep(order++, "WARMUP", "Locker einfahren", wMin * 60, 1, floors, maxHr, ftpWatts, "90+ rpm locker"))
                    when {
                        isDeload -> {
                            steps.add(bikeStep(order++, "MAIN", "Lockere Ausfahrt (Z1–Z2)", body * 60, 1, floors, maxHr, ftpWatts, "Deload: entspannt rollen"))
                            Quad("Deload-Ausfahrt", "Rad · Erholung", "Reduzierte lange Fahrt zur Superkompensation.", 0.78f)
                        }
                        goalDistance == PlanGoalDistance.BIKE_MOUNTAIN && phaseWeekIdx % 2 == 1 -> {
                            steps.add(bikeStep(order++, "MAIN", "Berg- & Pass-GA1", body * 60, 2, floors, maxHr, ftpWatts, "Anstiege gleichmäßig, Trittfrequenz >70 rpm"))
                            Quad("Berg-Langfahrt", "Rad · Ausdauer", "Lange wellige Ausfahrt für Berg-Ökonomie und Fettstoffwechsel.", 0.96f)
                        }
                        phaseWeekIdx % 3 == 2 && !injurySafe -> {
                            val finish = (body * 0.25f).roundToInt().coerceIn(15, 30)
                            steps.add(bikeStep(order++, "MAIN", "GA1 Grundlagen", (body - finish) * 60, 2, floors, maxHr, ftpWatts, "Ruhig aerob"))
                            steps.add(bikeStep(order++, "INTERVAL", "Tempo-Finish (Z3)", finish * 60, 3, floors, maxHr, ftpWatts, "Gleichmäßig zügig nach Hause"))
                            Quad("Langfahrt mit Tempo-Finish", "Rad · Tempo", "Schult das Halten von Druck auf vorermüdeten Beinen.", 1.00f)
                        }
                        phaseWeekIdx % 3 == 1 -> {
                            steps.add(bikeStep(order++, "MAIN", "Panorama GA1-Runde", body * 60, 2, floors, maxHr, ftpWatts, "Gleichmäßig & flüssig fahren"))
                            Quad("Panorama-Langfahrt", "Rad · Grundlagen", "Abwechslungsreiche Grundlagen-Ausfahrt in Zone 2.", 0.88f)
                        }
                        else -> {
                            steps.add(bikeStep(order++, "MAIN", "GA1 Langfahrt", body * 60, 2, floors, maxHr, ftpWatts, "Verpflegung ab 75 Min. testen"))
                            Quad("GA1 Langfahrt", "Rad · Grundlagen", "Baut aerobe Ausdauer und Sitzfleisch für dein Radziel auf.", 0.88f)
                        }
                    }.also {
                        steps.add(bikeStep(order, "COOLDOWN", "Ausfahren", cMin * 60, 1, floors, maxHr, ftpWatts, "Locker rollen"))
                    }
                }
                q1Day -> {
                    val dur = avgOtherMin.coerceIn(50, 95)
                    val wMin = 10; val cMin = 10
                    val body = (dur - wMin - cMin).coerceAtLeast(30)
                    steps.add(bikeStep(order++, "WARMUP", "Einfahren", wMin * 60, 1, floors, maxHr, ftpWatts, "90–95 rpm locker"))
                    when {
                        isDeload -> {
                            steps.add(bikeStep(order++, "MAIN", "Coffee Ride (Z1)", body * 60, 1, floors, maxHr, ftpWatts, "Locker durchatmen"))
                            Quad("Rennrad Coffee Ride", "Rad · Erholung", "Entlastungseinheit mit leichtem Puls.", 0.72f)
                        }
                        phase == TrainingPhase.TAPER -> {
                            steps.add(bikeStep(order++, "MAIN", "GA1 Einrollen", (body - 12).coerceAtLeast(15) * 60, 2, floors, maxHr, ftpWatts, "Aerob locker"))
                            repeat(3) { r ->
                                steps.add(bikeStep(order++, "INTERVAL", "Opener ${r + 1}/3", 60, 4, floors, maxHr, ftpWatts, "Kurz druckvoll"))
                                if (r < 2) steps.add(bikeStep(order++, "RECOVERY", "Locker rollen", 2 * 60, 1, floors, maxHr, ftpWatts, "Erholen"))
                            }
                            Quad("Taper-Openers 3×1m", "Rad · Tapering", "Hält die Beine spritzig während der Umfang sinkt.", 0.88f)
                        }
                        phase == TrainingPhase.BASE -> when (phaseWeekIdx % 4) {
                            0 -> {
                                steps.add(bikeStep(order++, "MAIN", "GA1 Basis", (body - 16).coerceAtLeast(12) * 60, 2, floors, maxHr, ftpWatts, "Aerob einrollen"))
                                repeat(4) { r ->
                                    steps.add(bikeStep(order++, "INTERVAL", "Frequenz ${r + 1}/4", 3 * 60, 2, floors, maxHr, ftpWatts, "98–105 rpm rund"))
                                    if (r < 3) steps.add(bikeStep(order++, "RECOVERY", "Normal treten", 60, 1, floors, maxHr, ftpWatts, "Locker"))
                                }
                                Quad("Kadenz-Spiel 4×3m", "Rad · Kadenz", "Schult einen effizienten, runden Tritt.", 0.90f)
                            }
                            1 -> {
                                steps.add(bikeStep(order++, "MAIN", "GA1 Basis", (body - 24).coerceAtLeast(10) * 60, 2, floors, maxHr, ftpWatts, "Locker"))
                                repeat(3) { r ->
                                    steps.add(bikeStep(order++, "INTERVAL", "Kraftausdauer ${r + 1}/3", 6 * 60, 3, floors, maxHr, ftpWatts, "65–72 rpm am Berg/schwerer Gang"))
                                    if (r < 2) steps.add(bikeStep(order++, "RECOVERY", "Locker rollen", 3 * 60, 1, floors, maxHr, ftpWatts, "90+ rpm"))
                                }
                                Quad("Kraftausdauer 3×6m", "Rad · Kraftausdauer", "Baut spezifische Tretkraft für Anstiege und Gegenwind auf.", 1.04f)
                            }
                            2 -> {
                                val mid = (body * 0.6f).roundToInt().coerceAtLeast(15)
                                steps.add(bikeStep(order++, "MAIN", "GA1 Einstieg", mid * 60, 2, floors, maxHr, ftpWatts, "Locker aerob"))
                                steps.add(bikeStep(order++, "INTERVAL", "Progressives Tempo", (body - mid) * 60, 3, floors, maxHr, ftpWatts, "Stufenlos in Z3 steigern"))
                                Quad("Progressiver GA1-Ride", "Rad · Tempo", "Gleichmäßige Steigerung für starkes Tempogefühl.", 0.98f)
                            }
                            else -> {
                                steps.add(bikeStep(order++, "MAIN", "GA1 Basis", (body - 20).coerceAtLeast(12) * 60, 2, floors, maxHr, ftpWatts, "Aerob"))
                                repeat(2) { r ->
                                    steps.add(bikeStep(order++, "INTERVAL", "Sweet-Spot ${r + 1}/2", 8 * 60, 3, floors, maxHr, ftpWatts, "85–90 rpm zügig"))
                                    if (r == 0) steps.add(bikeStep(order++, "RECOVERY", "Locker rollen", 4 * 60, 1, floors, maxHr, ftpWatts, "Erholen"))
                                }
                                Quad("Sweet-Spot Einstieg 2×8m", "Rad · Sweet-Spot", "Sanfter Einstieg in effektive aerobe Druckblöcke.", 1.06f)
                            }
                        }
                        phase == TrainingPhase.BUILD -> when (phaseWeekIdx % 4) {
                            0 -> {
                                steps.add(bikeStep(order++, "MAIN", "GA1 Basis", (body - 29).coerceAtLeast(10) * 60, 2, floors, maxHr, ftpWatts, "Einrollen"))
                                repeat(2) { r ->
                                    steps.add(bikeStep(order++, "INTERVAL", "Sweet-Spot ${r + 1}/2", 12 * 60, 3, floors, maxHr, ftpWatts, "Kontrollierter Druck (oberes Z3)"))
                                    if (r == 0) steps.add(bikeStep(order++, "RECOVERY", "Locker rollen", 5 * 60, 1, floors, maxHr, ftpWatts, "Erholen"))
                                }
                                Quad("Sweet-Spot 2×12m", "Rad · Sweet-Spot", "Hohe aerobe Effizienz mit guter Erholbarkeit.", 1.12f)
                            }
                            1 -> {
                                steps.add(bikeStep(order++, "MAIN", "GA1 Basis", (body - 24).coerceAtLeast(10) * 60, 2, floors, maxHr, ftpWatts, "Einrollen"))
                                repeat(3) { r ->
                                    steps.add(bikeStep(order++, "INTERVAL", "Under ${r + 1}/3 (Z3)", 4 * 60, 3, floors, maxHr, ftpWatts, "Knapp unter Schwelle"))
                                    steps.add(bikeStep(order++, "INTERVAL", "Over ${r + 1}/3 (Z4)", 2 * 60, 4, floors, maxHr, ftpWatts, "Kurzer Druck über Schwelle"))
                                    if (r < 2) steps.add(bikeStep(order++, "RECOVERY", "Locker rollen", 3 * 60, 1, floors, maxHr, ftpWatts, "Laktat abbauen"))
                                }
                                Quad("Over-Unders 3×(4m+2m)", "Rad · Schwelle", "Trainiert das Abbauen von Laktat unter Tempobelastung.", 1.22f)
                            }
                            2 -> {
                                steps.add(bikeStep(order++, "MAIN", "GA1 Basis", (body - 33).coerceAtLeast(10) * 60, 2, floors, maxHr, ftpWatts, "Einrollen"))
                                repeat(4) { r ->
                                    steps.add(bikeStep(order++, "INTERVAL", "Kraftausdauer ${r + 1}/4", 6 * 60, 3, floors, maxHr, ftpWatts, "65–72 rpm druckvoll"))
                                    if (r < 3) steps.add(bikeStep(order++, "RECOVERY", "Locker rollen", 3 * 60, 1, floors, maxHr, ftpWatts, "90+ rpm"))
                                }
                                Quad("Kraftausdauer 4×6m", "Rad · Kraftausdauer", "Steigert das Drehmoment am Berg.", 1.14f)
                            }
                            else -> {
                                steps.add(bikeStep(order++, "MAIN", "GA1 Basis", (body - 35).coerceAtLeast(10) * 60, 2, floors, maxHr, ftpWatts, "Einrollen"))
                                repeat(2) { r ->
                                    steps.add(bikeStep(order++, "INTERVAL", "Tempo ${r + 1}/2", 15 * 60, 3, floors, maxHr, ftpWatts, "Konstanter Druck in Z3"))
                                    if (r == 0) steps.add(bikeStep(order++, "RECOVERY", "Locker rollen", 5 * 60, 1, floors, maxHr, ftpWatts, "Erholen"))
                                }
                                Quad("Tempo-Blöcke 2×15m", "Rad · Tempo", "Ausdauernde Druckresistenz für lange Abschnitte.", 1.10f)
                            }
                        }
                        else -> when (phaseWeekIdx % 4) {
                            0 -> {
                                steps.add(bikeStep(order++, "MAIN", "GA1 Basis", (body - 35).coerceAtLeast(10) * 60, 2, floors, maxHr, ftpWatts, "Einrollen"))
                                repeat(2) { r ->
                                    steps.add(bikeStep(order++, "INTERVAL", "Schwelle ${r + 1}/2", 15 * 60, 4, floors, maxHr, ftpWatts, "Konstant an der FTP/Laktatschwelle"))
                                    if (r == 0) steps.add(bikeStep(order++, "RECOVERY", "Locker rollen", 5 * 60, 1, floors, maxHr, ftpWatts, "Erholen"))
                                }
                                Quad("Schwellenintervalle 2×15m", "Rad · Schwelle", "Hebt die Dauerleistung (FTP) direkt vor dem Peak an.", 1.24f)
                            }
                            1 -> {
                                steps.add(bikeStep(order++, "MAIN", "GA1 Basis", (body - 25).coerceAtLeast(10) * 60, 2, floors, maxHr, ftpWatts, "Einrollen"))
                                repeat(4) { r ->
                                    steps.add(bikeStep(order++, "INTERVAL", "VO2max ${r + 1}/4", 4 * 60, 5, floors, maxHr, ftpWatts, "Hohe Trittfrequenz, voll kontrolliert"))
                                    if (r < 3) steps.add(bikeStep(order++, "RECOVERY", "Locker rollen", 3 * 60, 1, floors, maxHr, ftpWatts, "Tief durchatmen"))
                                }
                                Quad("VO2max 4×4m", "Rad · VO2max", "Maximiert die Sauerstoffaufnahme für steile Rampen & Attacken.", 1.32f)
                            }
                            2 -> {
                                steps.add(bikeStep(order++, "MAIN", "GA1 Basis", (body - 27).coerceAtLeast(10) * 60, 2, floors, maxHr, ftpWatts, "Einrollen"))
                                repeat(3) { r ->
                                    steps.add(bikeStep(order++, "INTERVAL", "Under ${r + 1}/3", 5 * 60, 3, floors, maxHr, ftpWatts, "Tempobereich"))
                                    steps.add(bikeStep(order++, "INTERVAL", "Over ${r + 1}/3", 2 * 60, 4, floors, maxHr, ftpWatts, "Druck über Schwelle"))
                                    if (r < 2) steps.add(bikeStep(order++, "RECOVERY", "Locker rollen", 3 * 60, 1, floors, maxHr, ftpWatts, "Erholen"))
                                }
                                Quad("Over-Unders 3×(5m+2m)", "Rad · Schwelle", "Rennspezifische Laktat-Toleranz für wellige Events.", 1.26f)
                            }
                            else -> {
                                val sim = (body * 0.65f).roundToInt().coerceIn(25, 45)
                                steps.add(bikeStep(order++, "MAIN", "GA1 Einrollen", (body - sim).coerceAtLeast(10) * 60, 2, floors, maxHr, ftpWatts, "Vorbelasten"))
                                steps.add(bikeStep(order++, "INTERVAL", "Event-Simulation (Z3)", sim * 60, 3, floors, maxHr, ftpWatts, "Ziel-Intensität & Verpflegung testen"))
                                Quad("Event-Simulation", "Rad · Tempo", "Generalprobe für dein Event-Tempo und deine Ernährung.", 1.15f)
                            }
                        }
                    }.also {
                        steps.add(bikeStep(order, "COOLDOWN", "Ausfahren", cMin * 60, 1, floors, maxHr, ftpWatts, "Puls senken"))
                    }
                }
                q2Day -> {
                    val dur = avgOtherMin.coerceIn(50, 80)
                    val wMin = 10; val cMin = 10
                    val body = (dur - wMin - cMin).coerceAtLeast(30)
                    steps.add(bikeStep(order++, "WARMUP", "Einfahren", wMin * 60, 1, floors, maxHr, ftpWatts, "90 rpm locker"))
                    when (phaseWeekIdx % 2) {
                        0 -> {
                            steps.add(bikeStep(order++, "MAIN", "GA1 Basis", (body - 24).coerceAtLeast(10) * 60, 2, floors, maxHr, ftpWatts, "Aerob"))
                            repeat(3) { r ->
                                steps.add(bikeStep(order++, "INTERVAL", "Kraftausdauer ${r + 1}/3", 6 * 60, 3, floors, maxHr, ftpWatts, "65–72 rpm"))
                                if (r < 2) steps.add(bikeStep(order++, "RECOVERY", "Locker rollen", 3 * 60, 1, floors, maxHr, ftpWatts, "90+ rpm"))
                            }
                            Quad("Kraftausdauer 3×6m", "Rad · Kraftausdauer", "Zweite Qualitäts-Ausfahrt für Beinkraft.", 1.04f)
                        }
                        else -> {
                            steps.add(bikeStep(order++, "MAIN", "GA1 Basis", (body - 25).coerceAtLeast(10) * 60, 2, floors, maxHr, ftpWatts, "Aerob"))
                            repeat(2) { r ->
                                steps.add(bikeStep(order++, "INTERVAL", "Sweet-Spot ${r + 1}/2", 10 * 60, 3, floors, maxHr, ftpWatts, "Gleichmäßig zügig"))
                                if (r == 0) steps.add(bikeStep(order++, "RECOVERY", "Locker rollen", 5 * 60, 1, floors, maxHr, ftpWatts, "Erholen"))
                            }
                            Quad("Sweet-Spot 2×10m", "Rad · Sweet-Spot", "Kompakter aerober Druckblock.", 1.08f)
                        }
                    }.also {
                        steps.add(bikeStep(order, "COOLDOWN", "Ausfahren", cMin * 60, 1, floors, maxHr, ftpWatts, "Ausrollen"))
                    }
                }
                else -> {
                    val dur = avgOtherMin.coerceIn(45, 85)
                    val wMin = 8; val cMin = 8
                    val body = (dur - wMin - cMin).coerceAtLeast(25)
                    val easyZone = if (isDeload) 1 else 2
                    steps.add(bikeStep(order++, "WARMUP", "Locker einfahren", wMin * 60, 1, floors, maxHr, ftpWatts, "90 rpm locker"))
                    steps.add(bikeStep(order++, "MAIN", if (isDeload) "Coffee Ride (Z1)" else "Rennrad GA1 Ausfahrt", body * 60, easyZone, floors, maxHr, ftpWatts, if (isDeload) "Ganz entspannt" else "Locker aerob, 85–95 rpm"))
                    steps.add(bikeStep(order, "COOLDOWN", "Ausfahren", cMin * 60, 1, floors, maxHr, ftpWatts, "Locker ausrollen"))
                    if (isDeload) {
                        Quad("Rennrad Coffee Ride", "Rad · Erholung", "Aktive Durchblutung in der Entlastungswoche.", 0.72f)
                    } else {
                        Quad("Rennrad GA1 Ausfahrt", "Rad · Grundlagen", "Ruhige aerobe Ausfahrt für dein Grundlagenfundament.", 0.86f)
                    }
                }
            }

            val totalMin = (steps.sumOf { it.durationSeconds } / 60).coerceAtLeast(30)
            val workout = StructuredWorkout(
                id = "$planId-w$weekNumber-${date}-ride",
                createdAt = createdAt,
                targetDate = date.toString(),
                title = title,
                sportType = "CYCLING",
                focusCategory = focus,
                readinessAssessment = "Woche $weekNumber • ${phase.label}${if (isDeload) " (Entlastung)" else ""}",
                coachReasoning = reasoning,
                estimatedTrainingLoad = (totalMin * loadMul).roundToInt(),
                estimatedDurationMinutes = totalMin,
                steps = steps,
            )
            result.add(wrapPlanned(workout, date, planId, weekNumber, phase, isDeload, isRaceDay = false))
        }
        return result.sortedBy { it.scheduledDate }
    }

    private fun buildCrossRunWorkouts(
        planId: String,
        weekNumber: Int,
        weekMonday: LocalDate,
        phase: TrainingPhase,
        isDeload: Boolean,
        crossRunDays: List<Int>,
        baseDurationMin: Int,
        paceZones: DynamicPaceZones,
        floors: List<Int>,
        maxHr: Int,
        createdAt: String,
        today: LocalDate,
    ): List<PlannedWorkout> {
        if (crossRunDays.isEmpty()) return emptyList()
        return crossRunDays.mapNotNull { dayVal ->
            val date = weekMonday.plusDays((dayVal - 1).toLong())
            if (date.isBefore(today)) return@mapNotNull null
            val dur = if (isDeload) (baseDurationMin * 0.8f).roundToInt().coerceAtLeast(25) else baseDurationMin
            val w = buildEasyRunWorkout(
                planId = planId,
                weekNumber = weekNumber,
                date = date,
                durationMin = dur,
                phase = phase,
                isDeload = isDeload,
                paceZones = paceZones,
                floors = floors,
                maxHr = maxHr,
                createdAt = createdAt,
                withStrides = false,
                titleOverride = "Ausgleichs-Lauf (GA1)",
            )
            wrapPlanned(w, date, planId, weekNumber, phase, isDeload, isRaceDay = false)
        }
    }

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
}

package com.example.garminpulse.data

import java.time.LocalDate
import java.time.LocalTime
import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

enum class DetailMetricType(val title: String, val unit: String) {
    READINESS("Training Readiness (6-Faktoren)", "/ 100"),
    TRAINING_LOAD("Training Load & Belastungsfokus", "Load"),
    VO2MAX_LTHR("VO2Max & Laktatschwelle", "ml/kg"),
    FITNESS_AGE("Fitness-Alter & Biometrie", "Jahre"),
    BODY_COMPOSITION("Gewicht & Körperkomposition", "kg"),
    BODY_BATTERY("Body Battery & Energie-Bilanz", "/ 100"),
    HRV("HRV Status & Baseline-Korridor", "ms"),
    RHR("Ruhepuls & Herzfrequenz-Zonen", "bpm"),
    STEPS("Schritte, Distanz & Stockwerke", "Schritte"),
    SLEEP("Schlaf-Analyse & Sleep Coach", "/ 100"),
    STRESS("Stress-Verteilung & Atmung", "/ 100"),
    CALORIES("Kalorien & Intensitätsminuten", "kcal"),
}

@Serializable
data class AiDailyBriefing(
    val date: String,
    val headline: String,
    val summary: String,
    val actionTip: String = "",
    val generatedAt: String = "",
    val dataFingerprint: String = "",
    val modelUsed: String = "",
)

@Serializable
data class DailyHealthSummary(
    val date: String, // YYYY-MM-DD
    val steps: Int,
    val stepGoal: Int = 10000,
    val dailyDistanceMeters: Float = 0f,
    val floorsAscended: Float = 0f,
    val floorsDescended: Float = 0f,
    val floorsGoal: Int = 10,
    val moderateIntensityMinutes: Int = 0,
    val vigorousIntensityMinutes: Int = 0,
    val intensityMinutesGoal: Int = 150,
    val restingHeartRate: Int,
    val minHeartRate: Int,
    val maxHeartRate: Int,
    val hrvNightlyAvg: Int,
    val hrvWeeklyAvg: Int,
    val hrv5MinHigh: Int = 0,
    val hrvBaselineBalancedLow: Int = 0,
    val hrvBaselineBalancedUpper: Int = 0,
    val hrvStatus: String, // BALANCED, HIGH, UNBALANCED, LOW
    val hrvFeedbackPhrase: String = "",
    val hrvIntranightValues: List<Int> = emptyList(),
    val hrvIntranightTimes: List<String> = emptyList(),
    val intradayHeartRateValues: List<Int> = emptyList(),
    val intradayHeartRateTimes: List<String> = emptyList(),
    val intradayBodyBatteryValues: List<Int> = emptyList(),
    val intradayBodyBatteryTimes: List<String> = emptyList(),
    val intradayStressValues: List<Int> = emptyList(),
    val intradayStressTimes: List<String> = emptyList(),
    val sleepScore: Int,
    val sleepDurationMinutes: Int,
    val deepSleepMinutes: Int,
    val lightSleepMinutes: Int,
    val remSleepMinutes: Int,
    val awakeMinutes: Int,
    val napMinutes: Int = 0,
    val awakeCount: Int = 0,
    val sleepStartTimeLocal: String = "",
    val sleepMidTimeLocal: String = "",
    val sleepEndTimeLocal: String = "",
    val sleepNeedMinutes: Int = 0,
    val nextSleepNeedMinutes: Int = 0,
    val sleepNeedTrainingFeedback: String = "",
    val sleepScoreFeedback: String = "",
    val avgSleepStress: Float = 0f,
    val bodyBatteryHigh: Int,
    val bodyBatteryLow: Int,
    val bodyBatteryCurrent: Int,
    val bodyBatteryCharged: Int = 0,
    val bodyBatteryDrained: Int = 0,
    val bodyBatteryAtWake: Int = 0,
    val stressAvg: Int,
    val stressMax: Int = 0,
    val stressQualifier: String = "",
    val restStressPct: Float = 0f,
    val lowStressPct: Float = 0f,
    val mediumStressPct: Float = 0f,
    val highStressPct: Float = 0f,
    val activeCalories: Int,
    val totalCalories: Int,
    val spo2Avg: Int = 0,
    val respirationAvg: Float = 0f,
    val hydrationMl: Int = 0,
    val vo2MaxRunning: Float = 0f,
    val singleRunVo2Max: Float = 0f,
    val fitnessAge: Float = 0f,
    val achievableFitnessAge: Float = 0f,
    val chronologicalAge: Int = 0,
    val fitnessAgeBodyFatTarget: Float = 0f,
    val fitnessAgeVigorousDaysAvg: Float = 0f,
    val fitnessAgeVigorousMinsAvg: Float = 0f,
    val lactateThresholdHr: Int = 0,
    val lactateThresholdPaceSecKm: Int = 0,
    val lactateThresholdPowerWatts: Int = 0,
    val maxHrConfigured: Int = 187,
    val hrZoneFloors: List<Int> = listOf(111, 133, 151, 159, 163),
    val bmi: Float = 0f,
    val weightKg: Float = 0f,
    val weightDeltaKg: Float = 0f,
    val bodyFatPct: Float = 0f,
    val bodyWaterPct: Float = 0f,
    val muscleMassKg: Float = 0f,
    val boneMassKg: Float = 0f,
    val visceralFatRating: Int = 0,
    val physiqueRating: Int = 0,
    val trainingReadinessScore: Int = 0,
    val readinessSleepFactorPct: Int = 0,
    val readinessRecoveryFactorPct: Int = 0,
    val readinessHrvFactorPct: Int = 0,
    val readinessAcuteLoadFactorPct: Int = 0,
    val readinessSleepHistoryFactorPct: Int = 0,
    val readinessStressHistoryFactorPct: Int = 0,
    val estimatedRecoveryHours: Int = 0,
    val acuteLoad: Int = 0,
    val chronicLoad: Int = 0,
    val loadFocusLowAerobic: Int = 0,
    val loadFocusHighAerobic: Int = 0,
    val loadFocusAnaerobic: Int = 0,
    val lastSyncTimestampGmt: String = "",
) {
    fun formatGarminSyncTime(): String {
        if (lastSyncTimestampGmt.isBlank()) return ""
        return runCatching {
            val clean = if (lastSyncTimestampGmt.endsWith("Z")) lastSyncTimestampGmt else lastSyncTimestampGmt + "Z"
            val instant = java.time.Instant.parse(clean)
            val localTime = instant.atZone(java.time.ZoneId.systemDefault()).toLocalTime()
            String.format(java.util.Locale.GERMANY, "%02d:%02d Uhr", localTime.hour, localTime.minute)
        }.getOrDefault("")
    }
    val loadRatio: Float
        get() = if (chronicLoad > 0) acuteLoad.toFloat() / chronicLoad.toFloat() else 1.0f

    val total4WeekLoad: Int
        get() = loadFocusLowAerobic + loadFocusHighAerobic + loadFocusAnaerobic

    val base4WeekLoad: Int
        get() = total4WeekLoad

    // Calibrated to official Garmin Firstbeat 4-Week Load Focus target corridors (cf. Garmin Connect Belastungsfokus)
    val loadFocusLowTargetMin: Int
        get() = (base4WeekLoad * 0.28f).toInt()
    val loadFocusLowTargetMax: Int
        get() = (base4WeekLoad * 0.55f).toInt()

    val loadFocusHighTargetMin: Int
        get() = (base4WeekLoad * 0.45f).toInt()
    val loadFocusHighTargetMax: Int
        get() = (base4WeekLoad * 0.76f).toInt()

    val loadFocusAnaerobicTargetMin: Int
        get() = (base4WeekLoad * 0.13f).toInt()
    val loadFocusAnaerobicTargetMax: Int
        get() = (base4WeekLoad * 0.28f).toInt()

    val loadFocusStatusHeadline: String
        get() = when {
            total4WeekLoad == 0 -> "Keine 4-Wochen-Daten"
            loadFocusAnaerobic < loadFocusAnaerobicTargetMin -> "Anaerob zu gering"
            loadFocusLowAerobic < loadFocusLowTargetMin -> "Leicht Aerob zu gering"
            loadFocusHighAerobic < loadFocusHighTargetMin -> "Hoch Aerob zu gering"
            loadFocusHighAerobic > loadFocusHighTargetMax -> "Hoch Aerob über Ziel"
            else -> "Ausgewogener Belastungsfokus"
        }

    val loadFocusStatusAdvice: String
        get() = when {
            total4WeekLoad == 0 ->
                "Sobald Aktivitäten der letzten 28 Tage vorliegen, wird dein Belastungsfokus hier berechnet."
            loadFocusAnaerobic < loadFocusAnaerobicTargetMin ->
                "Du benötigst für dein Training ein paar weitere anaerobe Aktivitäten mit sehr hoher Intensität. Diese verbessern langfristig die Geschwindigkeit und den anaeroben Bereich."
            loadFocusLowAerobic < loadFocusLowTargetMin ->
                "Ergänze dein Training um lockere Ausdauereinheiten in Zone 1–2, um deine aerobe Grundlagenausdauer und Kapillarisierung weiter zu stärken."
            loadFocusHighAerobic < loadFocusHighTargetMin ->
                "Baue gelegentliche Schwellen- oder Tempoläufe in Zone 3–4 ein, um deine aerobe Kapazität (VO2Max) gezielt anzuheben."
            else ->
                "Deine 4-Wochen-Trainingsbelastung ist optimal über alle drei Intensitätsbereiche verteilt."
        }

    val totalIntensityMinutes: Int
        get() = moderateIntensityMinutes + (vigorousIntensityMinutes * 2)

    val lactateThresholdPaceFormatted: String
        get() {
            if (lactateThresholdPaceSecKm <= 0) return "–"
            val m = lactateThresholdPaceSecKm / 60
            val s = lactateThresholdPaceSecKm % 60
            return String.format("%d:%02d /km", m, s)
        }

    val loadStatusLabel: String
        get() = when {
            loadRatio > 1.50f -> "Überlastung (ACWR > 1.5)"
            loadRatio in 1.25f..1.50f -> "Hoch / Formaufbau"
            loadRatio in 0.80f..1.25f -> "Optimaler Korridor (0.8–1.3)"
            else -> "Erhaltung / Unterforderung"
        }

    val readinessLabel: String
        get() = when {
            trainingReadinessScore >= 95 -> "Optimal bereit (Prime)"
            trainingReadinessScore >= 75 -> "Hoch – Bereit für Reize"
            trainingReadinessScore >= 50 -> "Moderat – Dosiertes Training"
            trainingReadinessScore >= 25 -> "Niedrig – Hör auf deinen Körper"
            else -> "Schlecht – Erholung zwingend!"
        }

    val formattedStressQualifier: String
        get() = formatGarminStressQualifier(stressQualifier, stressAvg)

    companion object {
        fun empty(date: String = LocalDate.now().toString()): DailyHealthSummary = DailyHealthSummary(
            date = date,
            steps = 0,
            restingHeartRate = 0,
            minHeartRate = 0,
            maxHeartRate = 0,
            hrvNightlyAvg = 0,
            hrvWeeklyAvg = 0,
            hrvStatus = "",
            sleepScore = 0,
            sleepDurationMinutes = 0,
            deepSleepMinutes = 0,
            lightSleepMinutes = 0,
            remSleepMinutes = 0,
            awakeMinutes = 0,
            sleepStartTimeLocal = "",
            sleepMidTimeLocal = "",
            sleepEndTimeLocal = "",
            bodyBatteryHigh = 0,
            bodyBatteryLow = 0,
            bodyBatteryCurrent = 0,
            stressAvg = 0,
            activeCalories = 0,
            totalCalories = 0,
            vo2MaxRunning = 0f,
            trainingReadinessScore = 0,
            acuteLoad = 0,
            chronicLoad = 0,
        )
    }
}

/**
 * Maps raw Garmin stress qualifiers (e.g. UNKNOWN, REST, LOW, MEDIUM, HIGH)
 * to human-readable German level names so that internal technical codes like "UNKNOWN"
 * are never shown to the user.
 */
fun formatGarminStressQualifier(qualifier: String, stressAvg: Int): String {
    val q = qualifier.trim().uppercase()
    return when {
        q == "REST" || q == "CALM" || q == "CALM_AWAKE" || q == "RESTFUL" -> "Entspannt"
        q == "VERY_LOW" -> "Sehr niedrig"
        q == "LOW" -> "Niedrig"
        q == "MEDIUM" || q == "MODERATE" -> "Mittel"
        q == "BALANCED" || q == "BALANCED_DAY" -> "Ausgeglichen"
        q == "STRESSFUL" || q == "STRESSFUL_DAY" || q == "HIGH" -> "Hoch"
        q == "VERY_STRESSFUL" || q == "VERY_STRESSFUL_DAY" || q == "VERY_HIGH" -> "Sehr hoch"
        stressAvg in 1..25 -> "Entspannt"
        stressAvg in 26..50 -> "Niedrig"
        stressAvg in 51..75 -> "Mäßig"
        stressAvg > 75 -> "Hoch"
        q.isNotBlank() && q != "UNKNOWN" && !q.contains("_") -> qualifier
        else -> "Normal"
    }
}

@Serializable
data class ActivitySplit(
    val splitNumber: Int,
    val distanceMeters: Float,
    val durationSeconds: Int,
    val avgHeartRate: Int,
    val maxHeartRate: Int = 0,
    val avgPaceSecPerKm: Int,
    val elevationDeltaMeters: Int,
    val elevationGainMeters: Int = 0,
    val elevationLossMeters: Int = 0,
    val avgPowerWatts: Int = 0,
    val avgCadenceSpm: Int = 0,
    val avgGroundContactTimeMs: Int = 0,
)

@Serializable
data class ActivityPhaseSummary(
    val phaseLabel: String, // Laufen, Gehen, Pause/Stehen
    val durationSeconds: Int,
    val distanceMeters: Float,
    val avgPaceSecPerKm: Int,
    val avgPowerWatts: Int = 0,
    val avgCadenceSpm: Int = 0,
    val avgGroundContactTimeMs: Int = 0,
)

@Serializable
data class GpsPoint(
    val x: Float,
    val y: Float,
    val lat: Double = 0.0,
    val lon: Double = 0.0,
    val paceSecKm: Float = 0f,
    val heartRate: Float = 0f,
    val elevation: Float = 0f,
    val respirationBrpm: Float = 0f,
    val gctMs: Float = 0f,
    val gctBalanceLeftPct: Float = 50f,
    val cadenceSpm: Float = 0f,
    val powerWatts: Float = 0f,
    val staminaPct: Float = 100f,
)

@Serializable
data class ActivityTimeSeries(
    val distanceLabels: List<String> = emptyList(),
    val elevationMeters: List<Float> = emptyList(),
    val heartRateBpm: List<Float> = emptyList(),
    val paceSecPerKm: List<Float> = emptyList(),
    val powerWatts: List<Float> = emptyList(),
    val cadenceSpm: List<Float> = emptyList(),
    val groundContactTimeMs: List<Float> = emptyList(),
    val groundContactBalanceLeftPct: List<Float> = emptyList(),
    val verticalOscillationCm: List<Float> = emptyList(),
    val verticalRatioPct: List<Float> = emptyList(),
    val strideLengthCm: List<Float> = emptyList(),
    val respirationBrpm: List<Float> = emptyList(),
    val staminaAvailablePct: List<Float> = emptyList(),
    val staminaPotentialPct: List<Float> = emptyList(),
)

@Serializable
data class GarminActivity(
    val activityId: Long,
    val name: String,
    val sportType: String, // RUNNING, TRAIL_RUNNING, CYCLING, STRENGTH_TRAINING, SWIMMING, HIIT
    val startTimeLocal: String, // YYYY-MM-DD HH:mm
    val date: String, // YYYY-MM-DD
    val durationSeconds: Int,
    val movingDurationSeconds: Int = 0,
    val elapsedDurationSeconds: Int = 0,
    val distanceMeters: Float,
    val elevationGainMeters: Int,
    val elevationLossMeters: Int = 0,
    val minElevationMeters: Int = 0,
    val maxElevationMeters: Int = 0,
    val avgHeartRate: Int,
    val maxHeartRate: Int,
    val calories: Int,
    val avgPaceSecPerKm: Int,
    val avgSpeedKmh: Float,
    val avgCadence: Int,
    val maxCadence: Int = 0,
    val avgPowerWatts: Int,
    val normPowerWatts: Int = 0,
    val maxPowerWatts: Int = 0,
    val avgGroundContactTimeMs: Int = 0,
    val avgGroundContactBalanceLeft: Float = 0f,
    val avgVerticalOscillationCm: Float = 0f,
    val avgVerticalRatioPct: Float = 0f,
    val avgStrideLengthCm: Float = 0f,
    val avgRespirationRate: Float = 0f,
    val bodyBatteryImpact: Int = 0,
    val waterEstimatedMl: Int = 0,
    val minTempC: Int = 0,
    val maxTempC: Int = 0,
    val fastestSplit1000Sec: Int = 0,
    val fastestSplit5000Sec: Int = 0,
    val moderateIntensityMinutes: Int = 0,
    val vigorousIntensityMinutes: Int = 0,
    val trainingEffectLabel: String = "",
    val aerobicEffectMessage: String = "",
    val anaerobicEffectMessage: String = "",
    val aerobicTrainingEffect: Float,
    val anaerobicTrainingEffect: Float,
    val trainingLoad: Int,
    val recoveryTimeMinutes: Int = 0,
    val cardioLoadGoogle: Int = 0,
    val vo2MaxValue: Float = 0f,
    val isStructuredWatchWorkout: Boolean = false,
    val workoutActiveDurationSec: Int = 0,
    val workoutActivePaceSecPerKm: Int = 0,
    val polarRunningIndex: Int = 0,
    val polarRunningRating: String = "",
    val deviceName: String = "",
    val hrZoneMinutes: List<Int> = listOf(5, 18, 22, 12, 3), // Z1..Z5
    val powerZoneMinutes: List<Int> = emptyList(), // Z1..Z5
    val splits: List<ActivitySplit> = emptyList(),
    val phaseSummaries: List<ActivityPhaseSummary> = emptyList(),
    val gpsTrack: List<GpsPoint> = emptyList(),
    val timeSeries: ActivityTimeSeries = ActivityTimeSeries(),
    val startLat: Double = 0.0,
    val startLon: Double = 0.0,
    val weatherTempC: Float? = null,
    val weatherApparentTempC: Float? = null,
    val weatherWindKmh: Float? = null,
    val weatherPrecipitationMm: Float? = null,
    val weatherCode: Int? = null,
) {
    val effectiveCardioLoad: Int
        get() = if (cardioLoadGoogle > 0) cardioLoadGoogle else computeGoogleCardioLoad(durationSeconds, avgHeartRate, sportType)
}

fun formatWmoWeatherCodeDe(code: Int?): String = when (code) {
    null -> ""
    0 -> "Klar"
    1 -> "Meist klar"
    2 -> "Leicht bewölkt"
    3 -> "Bedeckt"
    45, 48 -> "Nebel"
    51, 53, 55 -> "Nieselregen"
    56, 57 -> "Gefr. Nieselregen"
    61 -> "Leichter Regen"
    63 -> "Regen"
    65 -> "Starker Regen"
    66, 67 -> "Eisregen"
    71 -> "Leichter Schnee"
    73 -> "Schnee"
    75 -> "Starker Schnee"
    77 -> "Schneegriesel"
    80, 81, 82 -> "Regenschauer"
    85, 86 -> "Schneeschauer"
    95 -> "Gewitter"
    96, 99 -> "Gewitter mit Hagel"
    else -> ""
}

fun GarminActivity.formatOpenMeteoWeatherSummary(): String? {
    val temp = weatherTempC ?: return null
    val parts = mutableListOf<String>()
    val tStr = String.format(java.util.Locale.GERMANY, "%.1f °C", temp)
    val appStr = weatherApparentTempC?.let { app ->
        if (kotlin.math.abs(app - temp) >= 1.0f) {
            String.format(java.util.Locale.GERMANY, " (gefühlt %.1f °C)", app)
        } else ""
    }.orEmpty()
    parts.add("$tStr$appStr")
    weatherWindKmh?.takeIf { it >= 1f }?.let {
        parts.add(String.format(java.util.Locale.GERMANY, "Wind %.0f km/h", it))
    }
    weatherPrecipitationMm?.takeIf { it >= 0.2f }?.let {
        parts.add(String.format(java.util.Locale.GERMANY, "Niederschlag %.1f mm", it))
    }
    val cond = formatWmoWeatherCodeDe(weatherCode)
    if (cond.isNotBlank()) parts.add(cond)
    return parts.joinToString(" · ")
}

fun computeGoogleCardioLoad(
    durationSeconds: Int,
    avgHeartRate: Int,
    sportType: String = "RUNNING",
    restingHeartRate: Int = 45,
    maxHeartRate: Int = 187,
): Int {
    if (durationSeconds <= 0 || avgHeartRate <= restingHeartRate) return 0
    val durMin = durationSeconds / 60f
    val hrDiff = (avgHeartRate - restingHeartRate).toFloat()
    val hrRange = (maxHeartRate - restingHeartRate).toFloat().coerceAtLeast(40f)
    val fraction = (hrDiff / hrRange).coerceIn(0.05f, 1.0f)
    val trimp = durMin * fraction * 0.64f * kotlin.math.exp(1.92f * fraction)
    val sportMult = if (sportType.contains("CYCL")) 0.85f else 1.16f
    return (trimp * sportMult).roundToInt().coerceAtLeast(1)
}

@Serializable
enum class TargetGuidanceMode(val label: String, val shortLabel: String, val description: String) {
    HEART_RATE("Herzfrequenz (HF)", "HF", "Steuert nach Herzfrequenz-Zonen – ideal für hügeliges Terrain & Trail"),
    PACE("Pace (min/km)", "Pace", "Steuert nach Pace-Vorgabe – optimal für flache Strecken"),
}

@Serializable
enum class DailySuggestionSport(val label: String) {
    RUNNING("Laufen"),
    CYCLING("Rennrad"),
    STRENGTH("Kraft"),
}

@Serializable
enum class ManualWorkoutTemplate(
    val sportGroup: String,
    val label: String,
    val defaultMinutes: Int,
    val focusCategory: String,
    val primaryZone: Int,
) {
    RUN_RECOVERY("RUNNING", "Regeneration & Flush", 30, "Regeneration (Zone 1)", 1),
    RUN_EASY("RUNNING", "GA1 Grundlagenlauf", 45, "Aerobe Basis (Zone 2)", 2),
    RUN_TEMPO("RUNNING", "GA2 Tempolauf", 45, "Tempo (Zone 3)", 3),
    RUN_THRESHOLD("RUNNING", "Schwellenintervalle", 50, "Laktatschwelle (Zone 4)", 4),
    RUN_VO2MAX("RUNNING", "VO2max Intervalle", 45, "VO2max (Zone 5)", 5),
    RUN_LONG("RUNNING", "Langer Dauerlauf", 75, "Long Run (Zone 2)", 2),
    HILL_SPRINTS("HILLS", "Hügel-Sprints", 35, "Hügel-Sprints (Zone 4)", 4),
    HILL_INTERVALS("HILLS", "Bergintervalle", 42, "Hügelkraft (Zone 4)", 4),
    HILL_FARTLEK("HILLS", "Hügel-Fahrtspiel", 45, "Hügel-Training (Zone 3-4)", 4),
    BIKE_RECOVERY("CYCLING", "Coffee Ride (Z1)", 45, "Rad · Erholung (Zone 1)", 1),
    BIKE_GA1("CYCLING", "Rennrad GA1 Ausfahrt", 75, "Rad · Grundlagen (Zone 2)", 2),
    BIKE_CADENCE("CYCLING", "Kadenz-Spiel", 60, "Rad · Kadenz (Zone 2)", 2),
    BIKE_SWEETSPOT("CYCLING", "Sweet-Spot", 70, "Rad · Sweet-Spot (Zone 3)", 3),
    STRENGTH_CORE("STRENGTH_TRAINING", "Core & LWS-Stabilität", 30, "Kraft · Core", 2),
    STRENGTH_LEGS("STRENGTH_TRAINING", "Einbein-Kraft", 30, "Kraft · Beine", 2),
    STRENGTH_MOBILITY("STRENGTH_TRAINING", "Hüft-Mobility", 25, "Mobility & Stabi", 1),
}

data class ManualWorkoutRequest(
    val dateStr: String,
    val template: ManualWorkoutTemplate,
    val durationMinutes: Int,
    val customTitle: String = "",
    val customNotes: String = "",
    val hillReps: Int = 6,
    val hillSprintSeconds: Int = 60,
    val hillWaitForLapPress: Boolean = true,
)

@Serializable
enum class HeroMetricType(val id: String, val title: String, val icon: String) {
    STEPS("steps", "Schritte", "👟"),
    HEART_RATE("heart_rate", "Herzfrequenz", "💙"),
    BODY_BATTERY("body_battery", "Body Battery", "⚡"),
    SLEEP("sleep", "Hauptschlaf", "🌙"),
    CALORIES("calories", "Kalorien", "🔥"),
    FLOORS("floors", "Stockwerke", "🪜"),
    READINESS("readiness", "Trainingsbereitschaft", "🎯"),
    HRV("hrv", "HRV Status", "💜"),
    STRESS("stress", "Ø Tagesstress", "🧘"),
    INTENSITY_MINUTES("intensity_minutes", "Intensitätsminuten", "⏱️"),
    DISTANCE("distance", "Tagesdistanz", "🏃"),
}

@Serializable
data class HeroSectionConfig(
    val ringMetric: HeroMetricType = HeroMetricType.STEPS,
    val slot1Metric: HeroMetricType = HeroMetricType.HEART_RATE,
    val slot2Metric: HeroMetricType = HeroMetricType.BODY_BATTERY,
    val slot3Metric: HeroMetricType = HeroMetricType.SLEEP,
)

@Serializable
data class WorkoutStep(
    val stepOrder: Int,
    val phase: String, // WARMUP, INTERVAL, RECOVERY, MAIN, COOLDOWN
    val title: String,
    val durationSeconds: Int,
    val targetHrZone: Int, // 1..5
    val targetHrBpmMin: Int,
    val targetHrBpmMax: Int,
    val targetPaceOrPower: String,
    val notes: String,
    val waitForLapPress: Boolean = false,
)

sealed class WorkoutStepDisplayBlock {
    data class Single(
        val step: WorkoutStep,
        val originalIndex: Int,
    ) : WorkoutStepDisplayBlock()

    data class RepeatLoop(
        val repeatCount: Int,
        val patternSteps: List<WorkoutStep>,
        val originalIndices: List<Int>,
        val totalDurationSeconds: Int,
        val hasApproximateDuration: Boolean,
        val omitLastStepOnFinalRep: Boolean = false,
    ) : WorkoutStepDisplayBlock()
}

private val REPEAT_PAREN_RATIO_REGEX = Regex("""\s*\((\d+)/(\d+)\)""")
private val REPEAT_RATIO_REGEX = Regex("""\s*\b(\d+)/(\d+)\b""")
private val REPEAT_SUFFIX_REGEX = Regex(
    """\s*(?:#\d+|Nr\.?\s*\d+|Satz\s+\d+|Wdh\.?\s*\d+|Runde\s+\d+|Set\s+\d+|Rep\s+\d+)\s*$""",
    RegexOption.IGNORE_CASE,
)
private val REPEAT_TRAILING_COUNTER_REGEX = Regex("""^(.+?)\s+(?:\(\d{1,2}\)|\d{1,2}\.?)\s*$""")
private val REPEAT_PROTECTED_WORD_REGEX = Regex(
    """(?:^|[\s(])(?:zone|z|ga|typ|phase|stufe|level|rpe|grad|teil)$""",
    RegexOption.IGNORE_CASE,
)
private val REPEAT_TRAILING_OP_REGEX = Regex("""(?:[-–/×]|(?:^|\s)x)$""", RegexOption.IGNORE_CASE)
private val REPEAT_LETTER_REGEX = Regex("""[A-Za-zÄÖÜäöüß]""")
private val MULTI_SPACE_REGEX = Regex("""\s{2,}""")

fun normalizeRepeatStepTitle(title: String): String {
    var cleaned = title
        .replace(REPEAT_PAREN_RATIO_REGEX) { m ->
            val a = m.groupValues[1].toIntOrNull() ?: return@replace m.value
            val b = m.groupValues[2].toIntOrNull() ?: return@replace m.value
            if (a in 1..b && b <= 30) "" else m.value
        }
        .replace(REPEAT_RATIO_REGEX) { m ->
            val a = m.groupValues[1].toIntOrNull() ?: return@replace m.value
            val b = m.groupValues[2].toIntOrNull() ?: return@replace m.value
            if (a in 1..b && b <= 30) "" else m.value
        }
        .replace(REPEAT_SUFFIX_REGEX, "")
        .replace(MULTI_SPACE_REGEX, " ")
        .trim()
        .trimEnd('-', '·', ':')
        .trim()

    val trailingMatch = REPEAT_TRAILING_COUNTER_REGEX.matchEntire(cleaned)
    if (trailingMatch != null) {
        val prefix = trailingMatch.groupValues[1].trimEnd()
        val hasEnoughLetters = REPEAT_LETTER_REGEX.findAll(prefix).count() >= 2
        val endsProtected = REPEAT_PROTECTED_WORD_REGEX.containsMatchIn(prefix) ||
            REPEAT_TRAILING_OP_REGEX.containsMatchIn(prefix)
        if (hasEnoughLetters && !endsProtected) {
            cleaned = prefix.trimEnd('-', '·', ':').trim()
        }
    }

    return cleaned
        .replace(MULTI_SPACE_REGEX, " ")
        .trim()
        .trimEnd('-', '·', ':')
        .trim()
        .ifBlank { title.trim() }
}

private fun stepRepeatSignature(step: WorkoutStep): String = listOf(
    step.phase.uppercase(),
    normalizeRepeatStepTitle(step.title).lowercase(),
    step.durationSeconds.toString(),
    step.targetHrZone.toString(),
    step.targetHrBpmMin.toString(),
    step.targetHrBpmMax.toString(),
    step.targetPaceOrPower.trim(),
    step.waitForLapPress.toString(),
).joinToString("|")

/**
 * Groups consecutive structurally identical workout steps (or multi-step patterns
 * such as Sprint + Recovery) into compact [WorkoutStepDisplayBlock.RepeatLoop] blocks
 * for UI display without altering the flat step list used by FIT/Intervals.icu export.
 */
fun groupWorkoutStepsIntoBlocks(steps: List<WorkoutStep>): List<WorkoutStepDisplayBlock> {
    if (steps.isEmpty()) return emptyList()
    val sigs = steps.map(::stepRepeatSignature)
    val result = mutableListOf<WorkoutStepDisplayBlock>()
    var i = 0
    while (i < steps.size) {
        val phase = steps[i].phase.uppercase()
        if (phase == "WARMUP" || phase == "COOLDOWN") {
            result.add(WorkoutStepDisplayBlock.Single(steps[i], i))
            i++
            continue
        }

        var bestPatLen = 0
        var bestTotalReps = 0
        var bestConsumed = 0
        var bestOmitLast = false

        val maxPatLen = minOf(6, steps.size - i - 1)
        for (patLen in 1..maxPatLen) {
            if ((0 until patLen).any { steps[i + it].phase.uppercase() in setOf("WARMUP", "COOLDOWN") }) {
                continue
            }
            var fullReps = 1
            while (i + (fullReps + 1) * patLen <= steps.size) {
                var allMatch = true
                for (k in 0 until patLen) {
                    if (sigs[i + fullReps * patLen + k] != sigs[i + k]) {
                        allMatch = false
                        break
                    }
                }
                if (allMatch) fullReps++ else break
            }

            var totalReps = fullReps
            var consumed = fullReps * patLen
            var omitLast = false

            if (patLen >= 2 &&
                steps[i + patLen - 1].phase.uppercase() == "RECOVERY" &&
                i + fullReps * patLen + (patLen - 1) <= steps.size
            ) {
                var prefixMatches = true
                for (k in 0 until (patLen - 1)) {
                    if (sigs[i + fullReps * patLen + k] != sigs[i + k]) {
                        prefixMatches = false
                        break
                    }
                }
                if (prefixMatches) {
                    totalReps = fullReps + 1
                    consumed = fullReps * patLen + (patLen - 1)
                    omitLast = true
                }
            }

            if (totalReps >= 2 && (consumed > bestConsumed || (consumed == bestConsumed && patLen < bestPatLen))) {
                bestPatLen = patLen
                bestTotalReps = totalReps
                bestConsumed = consumed
                bestOmitLast = omitLast
            }
        }

        if (bestTotalReps >= 2 && bestConsumed > 0) {
            val patternSteps = steps.subList(i, i + bestPatLen).map {
                it.copy(title = normalizeRepeatStepTitle(it.title))
            }
            val indices = (i until i + bestConsumed).toList()
            val totalDur = indices.sumOf { steps[it].durationSeconds }
            val hasApprox = indices.any { steps[it].waitForLapPress }
            result.add(
                WorkoutStepDisplayBlock.RepeatLoop(
                    repeatCount = bestTotalReps,
                    patternSteps = patternSteps,
                    originalIndices = indices,
                    totalDurationSeconds = totalDur,
                    hasApproximateDuration = hasApprox,
                    omitLastStepOnFinalRep = bestOmitLast,
                )
            )
            i += bestConsumed
        } else {
            result.add(WorkoutStepDisplayBlock.Single(steps[i], i))
            i++
        }
    }
    return result
}

@Serializable
data class StructuredWorkout(
    val id: String,
    val createdAt: String,
    val targetDate: String,
    val title: String,
    val sportType: String, // RUNNING, CYCLING, STRENGTH_TRAINING, HIIT
    val focusCategory: String,
    val readinessAssessment: String,
    val coachReasoning: String,
    val estimatedTrainingLoad: Int,
    val estimatedDurationMinutes: Int,
    val targetWatchModel: String = "Garmin-Uhr",
    val steps: List<WorkoutStep>,
    val syncedToWatch: Boolean = false,
)

private val STEP_PACE_MMSS_REGEX = Regex("""(\d+):(\d{2})""")

fun GarminActivity.matchesPlannedSport(plannedSportType: String): Boolean {
    val act = sportType.uppercase()
    val plan = plannedSportType.uppercase()
    return when {
        plan.contains("CYCL") || plan.contains("BIKE") || plan.contains("RIDE") ->
            act.contains("CYCL") || act.contains("BIKE") || act.contains("BIKING") || act.contains("RIDE") || act.contains("GRAVEL")
        plan.contains("STRENGTH") || plan.contains("CORE") || plan.contains("MOBILITY") ->
            act.contains("STRENGTH") || act.contains("WEIGHT") || act.contains("YOGA") ||
                act.contains("PILATES") || act.contains("CORE") || act.contains("FITNESS_EQUIPMENT") ||
                act.contains("MOBILITY")
        plan.contains("RUN") ->
            act.contains("RUN") && !act.contains("WALK") && !act.contains("HIKE")
        plan.length >= 4 -> act.contains(plan.take(4))
        else -> act == plan
    }
}

private fun estimateRunStepPaceSecKm(
    paceText: String,
    zone: Int,
    paceZones: DynamicPaceZones? = null,
): Float {
    if (paceText.contains("Gehen", ignoreCase = true) || paceText.contains("Walk", ignoreCase = true)) {
        return 630f
    }
    val matches = STEP_PACE_MMSS_REGEX.findAll(paceText).toList()
    if (matches.isNotEmpty()) {
        val avg = matches.map { m ->
            val min = m.groupValues[1].toIntOrNull() ?: 5
            val sec = m.groupValues[2].toIntOrNull() ?: 30
            min * 60 + sec
        }.average().toFloat()
        return avg.coerceIn(180f, 900f)
    }
    if (paceZones != null) {
        val lt = paceZones.thresholdPaceSecKm.toFloat()
        val mul = when (zone.coerceIn(1, 5)) {
            1 -> 1.27f
            2 -> 1.17f
            3 -> 1.075f
            4 -> 1.00f
            else -> 0.92f
        }
        return (lt * mul).coerceIn(180f, 900f)
    }
    return when (zone.coerceIn(1, 5)) {
        1 -> 375f
        2 -> 345f
        3 -> 315f
        4 -> 295f
        else -> 270f
    }
}

private fun formatDistanceKmLabel(km: Float, isCycling: Boolean): String {
    return if (km < 1.0f) {
        val step = if (isCycling) 50 else 10
        val meters = ((km * 1000f) / step).roundToInt().coerceAtLeast(1) * step
        "~$meters m"
    } else if ((isCycling && km >= 10.0f) || km >= 25.0f) {
        "~${km.roundToInt()} km"
    } else {
        String.format(java.util.Locale.GERMANY, "~%.1f km", km)
    }
}

fun WorkoutStep.estimateExpectedDistanceKm(
    sportType: String,
    recentActivities: List<GarminActivity> = emptyList(),
    paceZones: DynamicPaceZones? = null,
): Float? {
    val sport = sportType.uppercase()
    if (sport.contains("STRENGTH") || durationSeconds <= 0) return null
    val isCycling = sport.contains("CYCL") || sport.contains("BIKE") || sport.contains("RIDE")
    return if (isCycling) {
        val baseKmh = estimateTypicalCyclingSpeedKmh(recentActivities)
        val zoneMul = when (targetHrZone) {
            1 -> 0.88
            2 -> 1.00
            3 -> 1.08
            4 -> 1.14
            else -> 1.18
        }
        ((durationSeconds / 3600.0) * baseKmh * zoneMul).toFloat().takeIf { it >= 0.03f }
    } else {
        val paceSec = estimateRunStepPaceSecKm(targetPaceOrPower, targetHrZone, paceZones)
        (durationSeconds / paceSec).takeIf { it >= 0.03f }
    }
}

fun WorkoutStep.formatExpectedDistance(
    sportType: String,
    recentActivities: List<GarminActivity> = emptyList(),
    paceZones: DynamicPaceZones? = null,
): String? {
    val km = estimateExpectedDistanceKm(sportType, recentActivities, paceZones) ?: return null
    val isCycling = sportType.uppercase().let { it.contains("CYCL") || it.contains("BIKE") || it.contains("RIDE") }
    return formatDistanceKmLabel(km, isCycling)
}

fun WorkoutStepDisplayBlock.RepeatLoop.formatExpectedDistance(
    sportType: String,
    allSteps: List<WorkoutStep>,
    recentActivities: List<GarminActivity> = emptyList(),
    paceZones: DynamicPaceZones? = null,
): String? {
    val sport = sportType.uppercase()
    if (sport.contains("STRENGTH")) return null
    val totalKm = originalIndices.sumOf { idx ->
        (allSteps.getOrNull(idx)?.estimateExpectedDistanceKm(sportType, recentActivities, paceZones) ?: 0f).toDouble()
    }.toFloat()
    if (totalKm < 0.05f) return null
    val isCycling = sport.contains("CYCL") || sport.contains("BIKE") || sport.contains("RIDE")
    return formatDistanceKmLabel(totalKm, isCycling)
}

fun estimateTypicalCyclingSpeedKmh(recentActivities: List<GarminActivity>): Float {
    val speeds = recentActivities
        .asSequence()
        .filter { act ->
            val st = act.sportType.uppercase()
            (st.contains("CYCL") || st.contains("BIKE") || st.contains("RIDE")) &&
                act.distanceMeters >= 5000f &&
                act.avgSpeedKmh in 14f..45f
        }
        .take(15)
        .map { it.avgSpeedKmh }
        .sorted()
        .toList()
    if (speeds.isEmpty()) return 27.0f
    val median = if (speeds.size % 2 == 1) {
        speeds[speeds.size / 2]
    } else {
        (speeds[speeds.size / 2 - 1] + speeds[speeds.size / 2]) / 2f
    }
    return median.coerceIn(18f, 38f)
}

fun StructuredWorkout.estimateExpectedDistanceKm(
    recentActivities: List<GarminActivity> = emptyList(),
    paceZones: DynamicPaceZones? = null,
): Float? {
    val sport = sportType.uppercase()
    if (sport.contains("STRENGTH")) return null
    val isCycling = sport.contains("CYCL") || sport.contains("BIKE") || sport.contains("RIDE")

    val totalKm = if (steps.isNotEmpty()) {
        steps.sumOf { stp ->
            (stp.estimateExpectedDistanceKm(sportType, recentActivities, paceZones) ?: 0f).toDouble()
        }.toFloat()
    } else if (isCycling) {
        (estimatedDurationMinutes / 60f) * estimateTypicalCyclingSpeedKmh(recentActivities)
    } else {
        (estimatedDurationMinutes * 60f) / 345f
    }
    return if (isCycling) totalKm.takeIf { it >= 0.5f } else totalKm.takeIf { it >= 0.3f }
}

fun StructuredWorkout.formatExpectedDistance(
    recentActivities: List<GarminActivity> = emptyList(),
    paceZones: DynamicPaceZones? = null,
): String? {
    val km = estimateExpectedDistanceKm(recentActivities, paceZones) ?: return null
    val sport = sportType.uppercase()
    val isCycling = sport.contains("CYCL") || sport.contains("BIKE") || sport.contains("RIDE")
    return if (isCycling || km >= 25f) {
        "~${km.roundToInt()} km"
    } else {
        String.format(java.util.Locale.GERMANY, "~%.1f km", km)
    }
}

data class ApiConnectionConfig(
    val personalApiKey: String = "",
    val bearerToken: String = "",
    val tokenExpiresAtMillis: Long = 0L,
    val geminiApiKey: String = "",
    val geminiModel: String = "gemini-3.5-flash-lite",
    val intervalsAthleteId: String = "",
    val intervalsApiKey: String = "",
    val syncServerUrl: String = "",
    val syncServerToken: String = "",
    val watchModel: String = "",
    val lastSyncTimestamp: Long = 0L,
)

@Serializable
data class PiSyncPayload(
    val activeTrainingPlan: TrainingPlan? = null,
    val plannedWorkouts: List<PlannedWorkout> = emptyList(),
    val restDays: List<String> = emptyList(),
    val cyclingGuidanceMode: String = "HEART_RATE",
    val cyclingFtpWatts: Int = 220,
    val healthSnapshot: DailyHealthSummary? = null,
    val healthHistory: List<DailyHealthSummary> = emptyList(),
    val dailyBriefings: Map<String, AiDailyBriefing> = emptyMap(),
    val recentActivities: List<GarminActivity> = emptyList(),
    val updatedAt: Long = 0L,
    val updatedBy: String = "android",
)

@Serializable
data class CoachChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val isFromUser: Boolean,
    val text: String,
    val timestampFormatted: String = java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm")),
    val structuredWorkout: StructuredWorkout? = null,
    val structuredWorkouts: List<StructuredWorkout> = emptyList(),
)

@Serializable
data class PlannedWorkout(
    val id: String = java.util.UUID.randomUUID().toString(),
    val scheduledDate: String, // "YYYY-MM-DD"
    val workout: StructuredWorkout,
    val isCompleted: Boolean = false,
    val planId: String? = null,
    val planWeekNumber: Int = 0,
    val planPhase: String = "",
    val isDeloadWeek: Boolean = false,
    val isRaceDay: Boolean = false,
)

@Serializable
enum class PlanPrimarySport(val label: String) {
    RUNNING("Laufen"),
    CYCLING("Rennrad"),
}

@Serializable
enum class CyclingGuidanceMode(val label: String, val shortLabel: String) {
    HEART_RATE("Herzfrequenz (HF)", "HF"),
    POWER("Wattmeter (FTP)", "Watt"),
}

@Serializable
enum class PlanGoalDistance(
    val label: String,
    val distanceKm: Float,
    val minWeeks: Int,
    val defaultWeeks: Int,
    val maxWeeks: Int,
    val taperWeeks: Int,
    val primarySport: PlanPrimarySport = PlanPrimarySport.RUNNING,
) {
    FIVE_K("5 km", 5f, 6, 8, 16, 1, PlanPrimarySport.RUNNING),
    TEN_K("10 km", 10f, 6, 10, 20, 1, PlanPrimarySport.RUNNING),
    HALF_MARATHON("Halbmarathon", 21.1f, 8, 12, 24, 2, PlanPrimarySport.RUNNING),
    MARATHON("Marathon", 42.2f, 12, 16, 24, 2, PlanPrimarySport.RUNNING),
    GENERAL_FITNESS("Grundlagen-Aufbau", 0f, 4, 8, 16, 1, PlanPrimarySport.RUNNING),
    SPEED_OPEN_END("Schneller werden (Open-End)", 0f, 4, 12, 24, 0, PlanPrimarySport.RUNNING),
    BIKE_GRAN_FONDO("Gran Fondo / 100 km", 100f, 6, 12, 20, 1, PlanPrimarySport.CYCLING),
    BIKE_MARATHON("Radmarathon / 160 km", 160f, 8, 16, 24, 2, PlanPrimarySport.CYCLING),
    BIKE_MOUNTAIN("Berg- & Pässe-Event", 120f, 8, 12, 20, 1, PlanPrimarySport.CYCLING),
    BIKE_BASE("Grundlagen-Aufbau", 0f, 4, 8, 16, 1, PlanPrimarySport.CYCLING),
    BIKE_OPEN_END("Schneller werden (Open-End)", 0f, 4, 12, 24, 0, PlanPrimarySport.CYCLING),
}

@Serializable
enum class TrainingPhase(
    val label: String,
    val shortLabel: String,
    val description: String,
) {
    BASE("Grundlagenphase", "Basis", "Aerobe Basis (Z1–Z2), Laufökonomie & schrittweiser Umfangsaufbau"),
    BUILD("Aufbauphase", "Aufbau", "Laktatschwelle (Z3–Z4), längere Dauerläufe & aerobe Kapazität"),
    PEAK("Wettkampfspezifisch", "Peak", "Renntempo-Blöcke, VO2max-Schärfung & Spitzenumfang"),
    TAPER("Tapering & Wettkampf", "Taper", "Umfangsreduktion bei erhaltener Spritzigkeit für maximale Frische"),
}

@Serializable
data class TrainingPlanWeekSummary(
    val weekNumber: Int,
    val startDate: String,
    val endDate: String,
    val phase: TrainingPhase,
    val isDeload: Boolean,
    val targetDurationMinutes: Int,
    val targetDistanceKm: Float,
    val sessionCount: Int,
    val focusNote: String,
    val targetCyclingMinutes: Int = 0,
    val strengthSessionCount: Int = 0,
)

@Serializable
enum class PlanGoalAmbition(val label: String, val subtitle: String) {
    FINISH("Ankommen & Genießen", "Sicher und verletzungsfrei ins Ziel"),
    TARGET_TIME("Bestzeit / Zielzeit", "Gezielte Tempohärte & Zieltempo"),
    FITNESS("Form & Ausdauer", "Nachhaltiger Leistungsaufbau"),
}

@Serializable
enum class PlanTerrainProfile(val label: String, val description: String) {
    FLAT("Flach / Straße", "Gleichmäßiges Profil, Pace & HF gut nutzbar"),
    HILLY("Hügelig / Gemischt", "HF-Steuerung empfohlen, Kraftausdauer-Anteile"),
    TRAIL("Trail / Berge", "HF-orientiert, Stabilität & längere Belastung"),
}

@Serializable
enum class PlanFocusPriority(val label: String) {
    BALANCED("Ausgewogen (80/20)"),
    ENDURANCE("Grundlagenausdauer"),
    THRESHOLD("Tempohärte / Schwelle"),
    INJURY_SAFE("Schonend / Prävention"),
}

@Serializable
enum class PlanProgressionStyle(val label: String, val subtitle: String) {
    PROGRESSIVE("Progressiv", "Umfang & Long Run steigen in 3:1-Zyklen Richtung Peak"),
    LINEAR("Linear (konstant)", "Stabiler Wochenumfang, abwechslungsreiche Trainingsreize"),
}

@Serializable
enum class PlanDifficultyLevel(val label: String, val subtitle: String) {
    RELAXED("Locker", "Sanfter Aufbau, 1 Qualitätseinheit/Woche, mehr Spielraum"),
    BALANCED("Ausgewogen", "Klassisches 80/20-Verhältnis mit spürbarem Fortschritt"),
    CHALLENGING("Fordernd", "Höhere Reizdichte, längere Blöcke & schnellerer Aufbau"),
}

enum class GoalRealismTier {
    REALISTIC,
    AMBITIOUS,
    UNREALISTIC,
}

data class PlanPerformanceForecast(
    val currentThresholdPaceSecKm: Int,
    val projectedThresholdPaceSecKm: Int,
    val improvementPctLow: Float,
    val improvementPctHigh: Float,
    val currentDistanceMinutes: Int?,
    val projectedFastMinutes: Int?,
    val projectedConservativeMinutes: Int?,
    val projectedMidMinutes: Int?,
    val current5kMinutes: Int,
    val projected5kMinutes: Int,
    val current10kMinutes: Int,
    val projected10kMinutes: Int,
    val currentHmMinutes: Int,
    val projectedHmMinutes: Int,
    val realismTier: GoalRealismTier?,
    val realismHeadline: String,
    val realismDetail: String,
    val modelFactors: List<String> = emptyList(),
    val aerobicDriftPct: Float? = null,
)

@Serializable
data class TrainingPlan(
    val id: String,
    val name: String,
    val goalDistance: PlanGoalDistance,
    val startDate: String,
    val raceDate: String,
    val totalWeeks: Int,
    val sessionsPerWeek: Int,
    val trainingDays: List<Int>, // DayOfWeek.value: 1=Mo .. 7=So
    val longRunDay: Int,         // DayOfWeek.value: 1=Mo .. 7=So
    val baselineWeeklyMinutes: Int,
    val createdAt: String,
    val weeks: List<TrainingPlanWeekSummary>,
    val goalAmbition: PlanGoalAmbition = PlanGoalAmbition.FITNESS,
    val targetTimeMinutes: Int? = null,
    val terrainProfile: PlanTerrainProfile = PlanTerrainProfile.FLAT,
    val focusPriority: PlanFocusPriority = PlanFocusPriority.BALANCED,
    val constraintNote: String = "",
    val cyclingSessionsPerWeek: Int = 0,
    val cyclingDays: List<Int> = emptyList(),
    val cyclingDurationMinutes: Int = 75,
    val strengthSessionsPerWeek: Int = 0,
    val strengthDays: List<Int> = emptyList(),
    val isOpenEnd: Boolean = false,
    val progressionStyle: PlanProgressionStyle = PlanProgressionStyle.PROGRESSIVE,
    val difficultyLevel: PlanDifficultyLevel = PlanDifficultyLevel.BALANCED,
    val primarySport: PlanPrimarySport = PlanPrimarySport.RUNNING,
    val cyclingGuidanceMode: CyclingGuidanceMode = CyclingGuidanceMode.HEART_RATE,
    val ftpWatts: Int = 220,
    val crossRunSessionsPerWeek: Int = 0,
    val crossRunDays: List<Int> = emptyList(),
    val crossRunDurationMinutes: Int = 40,
)

data class TrainingPlanRequest(
    val name: String,
    val goalDistance: PlanGoalDistance,
    val raceDate: java.time.LocalDate,
    val totalWeeks: Int,
    val sessionsPerWeek: Int,
    val trainingDays: List<Int>,
    val longRunDay: Int,
    val goalAmbition: PlanGoalAmbition = PlanGoalAmbition.FITNESS,
    val targetTimeMinutes: Int? = null,
    val terrainProfile: PlanTerrainProfile = PlanTerrainProfile.FLAT,
    val focusPriority: PlanFocusPriority = PlanFocusPriority.BALANCED,
    val constraintNote: String = "",
    val askCoachReview: Boolean = false,
    val cyclingSessionsPerWeek: Int = 0,
    val cyclingDays: List<Int> = emptyList(),
    val cyclingDurationMinutes: Int = 75,
    val strengthSessionsPerWeek: Int = 0,
    val strengthDays: List<Int> = emptyList(),
    val isOpenEnd: Boolean = false,
    val progressionStyle: PlanProgressionStyle = PlanProgressionStyle.PROGRESSIVE,
    val difficultyLevel: PlanDifficultyLevel = PlanDifficultyLevel.BALANCED,
    val primarySport: PlanPrimarySport = PlanPrimarySport.RUNNING,
    val cyclingGuidanceMode: CyclingGuidanceMode = CyclingGuidanceMode.HEART_RATE,
    val ftpWatts: Int = 220,
    val crossRunSessionsPerWeek: Int = 0,
    val crossRunDays: List<Int> = emptyList(),
    val crossRunDurationMinutes: Int = 40,
)

/**
 * Coggan 5-Zonen Leistungsmodell (FTP in Watt) für das Rennrad.
 */
fun getCyclingPowerZoneRange(zone: Int, ftpWatts: Int = 220): Pair<Int, Int> {
    val ftp = ftpWatts.coerceIn(100, 500).toFloat()
    return when (zone.coerceIn(1, 5)) {
        1 -> (ftp * 0.45f).roundToInt() to (ftp * 0.55f).roundToInt()
        2 -> (ftp * 0.56f).roundToInt() to (ftp * 0.75f).roundToInt()
        3 -> (ftp * 0.76f).roundToInt() to (ftp * 0.90f).roundToInt()
        4 -> (ftp * 0.91f).roundToInt() to (ftp * 1.05f).roundToInt()
        else -> (ftp * 1.06f).roundToInt() to (ftp * 1.20f).roundToInt()
    }
}

fun formatCyclingPowerZone(zone: Int, ftpWatts: Int = 220): String {
    val (lo, hi) = getCyclingPowerZoneRange(zone, ftpWatts)
    return "$lo–$hi W"
}

/**
 * Computes exact Garmin Heart Rate Zone boundaries (bpm) from the user's
 * configured Lactate Threshold or Max HR zone floors.
 */
fun getGarminHrZoneRange(
    zone: Int,
    floors: List<Int> = listOf(111, 133, 151, 159, 163),
    maxHr: Int = 187
): Pair<Int, Int> {
    val z = zone.coerceIn(1, 5)
    val f = if (floors.size >= 5) floors else listOf(111, 133, 151, 159, 163)
    val max = if (maxHr > 100) maxHr else 187
    return when (z) {
        1 -> Pair(f[0], (f[1] - 1).coerceAtLeast(f[0]))
        2 -> Pair(f[1], (f[2] - 1).coerceAtLeast(f[1]))
        3 -> Pair(f[2], (f[3] - 1).coerceAtLeast(f[2]))
        4 -> Pair(f[3], (f[4] - 1).coerceAtLeast(f[3]))
        5 -> Pair(f[4], max)
        else -> Pair(f[1], f[2] - 1)
    }
}

/**
 * Re-aligns all workout steps so that [targetHrBpmMin] and [targetHrBpmMax] 100% match
 * the user's official Garmin Heart Rate Zones.
 */
fun StructuredWorkout.alignWithGarminHrZones(
    floors: List<Int> = listOf(111, 133, 151, 159, 163),
    maxHr: Int = 187
): StructuredWorkout {
    val updatedSteps = steps.map { step ->
        val (garminMin, garminMax) = getGarminHrZoneRange(step.targetHrZone, floors, maxHr)
        step.copy(
            targetHrBpmMin = garminMin,
            targetHrBpmMax = garminMax,
        )
    }
    return this.copy(steps = updatedSteps)
}

data class DynamicPaceZones(
    val thresholdPaceSecKm: Int,
    val sampleRunCount: Int,
    val windowDays: Int,
) {
    private fun roundTo5Sec(sec: Int): Int = ((sec + 2) / 5) * 5

    fun formatPace(secPerKm: Int): String {
        val safe = secPerKm.coerceIn(180, 600)
        return String.format(java.util.Locale.US, "%d:%02d", safe / 60, safe % 60)
    }

    fun thresholdPaceFormatted(): String = "${formatPace(thresholdPaceSecKm)} /km"

    fun rangeForZone(zone: Int): String {
        val lt = thresholdPaceSecKm.toDouble()
        val (fastMul, slowMul) = when (zone.coerceIn(1, 5)) {
            1 -> 1.22 to 1.32
            2 -> 1.12 to 1.22
            3 -> 1.03 to 1.12
            4 -> 0.97 to 1.03
            5 -> 0.88 to 0.96
            else -> 1.12 to 1.22
        }
        val fast = roundTo5Sec((lt * fastMul).toInt())
        val slow = roundTo5Sec((lt * slowMul).toInt())
        return "${formatPace(fast)} - ${formatPace(slow)} /km"
    }
}

/**
 * Computes dynamic, grade- and HR-reserve-adjusted Pace Zones (1–5) from the athlete's real
 * qualifying running activities (prefers last 60 days, widens to 90 days if sparse, capped at 20 runs).
 */
fun calculateDynamicPaceZones(
    todayHealth: DailyHealthSummary,
    recentActivities: List<GarminActivity>,
    preferredWindowDays: Int = 60,
    thresholdOverrideSecKm: Int = 0,
): DynamicPaceZones {
    val todayDate = runCatching { LocalDate.parse(todayHealth.date) }.getOrDefault(LocalDate.now())

    fun selectRuns(windowDays: Int): List<Pair<Long, GarminActivity>> = recentActivities.mapNotNull { act ->
        val sport = act.sportType.uppercase()
        val isRun = sport.contains("RUN") && !sport.contains("WALK") && !sport.contains("HIKE")
        if (!isRun || act.distanceMeters < 3000f || act.avgHeartRate < 125) return@mapNotNull null
        val actDate = runCatching { LocalDate.parse(act.date) }.getOrNull() ?: return@mapNotNull null
        val daysAgo = java.time.temporal.ChronoUnit.DAYS.between(actDate, todayDate)
        if (daysAgo !in 0..windowDays.toLong()) return@mapNotNull null
        daysAgo to act
    }.sortedBy { it.first }.take(20)

    var usedWindow = preferredWindowDays
    var selected = selectRuns(preferredWindowDays)
    if (selected.size < 3) {
        usedWindow = 90
        selected = selectRuns(90)
    }
    if (selected.size < 2) {
        usedWindow = 365
        selected = selectRuns(365)
    }

    val rhr = todayHealth.restingHeartRate.coerceIn(38, 75)
    val maxHr = todayHealth.maxHrConfigured.coerceIn(150, 215)
    val lthr = todayHealth.lactateThresholdHr.coerceIn(130, maxHr - 5)
    val hrSpan = (maxHr - rhr).coerceAtLeast(50).toFloat()
    val hrrLt = ((lthr - rhr) / hrSpan).coerceIn(0.75f, 0.94f)

    val estimates = selected.mapNotNull { (daysAgo, run) ->
        val runPhasePace = run.phaseSummaries.find { it.phaseLabel.contains("Laufen", ignoreCase = true) }?.avgPaceSecPerKm ?: 0
        val effectiveSpeedMps = when {
            runPhasePace in 180..480 -> 1000f / runPhasePace.toFloat()
            run.movingDurationSeconds > 120 -> run.distanceMeters / run.movingDurationSeconds.toFloat()
            run.avgPaceSecPerKm in 180..480 -> 1000f / run.avgPaceSecPerKm.toFloat()
            else -> run.avgSpeedKmh / 3.6f
        }
        if (effectiveSpeedMps !in 1.8f..6.0f) return@mapNotNull null

        val avgGrade = (run.elevationGainMeters.toFloat() / run.distanceMeters.coerceAtLeast(1000f)).coerceIn(0f, 0.08f)
        val gapSpeedMps = effectiveSpeedMps * (1f + avgGrade * 3.3f)
        val hrrRun = ((run.avgHeartRate - rhr) / hrSpan).coerceIn(0.55f, 0.98f)
        val estLtSpeed = (gapSpeedMps * (hrrLt / hrrRun)).coerceIn(2.4f, 5.2f)
        val estLtPace = (1000f / estLtSpeed).toInt().coerceIn(200, 420)
        daysAgo to estLtPace
    }

    val trimmed = if (estimates.size >= 4) {
        estimates.sortedBy { it.second }.drop(1).dropLast(1)
    } else {
        estimates
    }

    val thresholdPace = if (trimmed.isNotEmpty()) {
        var weightedSum = 0.0
        var weightTotal = 0.0
        for ((daysAgo, paceSec) in trimmed) {
            val w = 1.0 / (1.0 + daysAgo / 30.0)
            weightedSum += paceSec * w
            weightTotal += w
        }
        (weightedSum / weightTotal).toInt().coerceIn(200, 420)
    } else {
        todayHealth.lactateThresholdPaceSecKm.takeIf { it in 200..420 } ?: 295
    }

    val finalThresholdPace = if (thresholdOverrideSecKm in 200..420) thresholdOverrideSecKm else thresholdPace
    val zones = DynamicPaceZones(
        thresholdPaceSecKm = finalThresholdPace,
        sampleRunCount = trimmed.size,
        windowDays = usedWindow,
    )
    runCatching {
        android.util.Log.d(
            "DynamicPace",
            "lt=${zones.thresholdPaceFormatted()} override=${if (thresholdOverrideSecKm in 200..420) "yes" else "no"} runs=${zones.sampleRunCount}/${estimates.size} window=${zones.windowDays}d Z1=${zones.rangeForZone(1)} Z2=${zones.rangeForZone(2)} Z3=${zones.rangeForZone(3)} Z4=${zones.rangeForZone(4)} Z5=${zones.rangeForZone(5)}"
        )
    }
    return zones
}

/**
 * Updates pace-based steps in a running workout to match [paceZones].
 * Preserves non-pace labels (e.g. "Gehen / Mobility", "Locker", cycling Watts).
 */
fun StructuredWorkout.applyPaceZones(paceZones: DynamicPaceZones): StructuredWorkout {
    if (!sportType.contains("RUN", ignoreCase = true)) return this
    val updatedSteps = steps.map { step ->
        val txt = step.targetPaceOrPower
        val isPaceLabel = txt.contains("/km", ignoreCase = true) || Regex("""\d:\d{2}""").containsMatchIn(txt)
        if (isPaceLabel) {
            step.copy(targetPaceOrPower = paceZones.rangeForZone(step.targetHrZone))
        } else {
            step
        }
    }
    return copy(steps = updatedSteps)
}

enum class PaceAdherenceVerdict {
    FASTER_ON_TARGET_HR,
    FASTER_OVER_HR,
    ON_TARGET,
    SLOWER_HIGH_EFFORT,
    SLOWER_EASY_EFFORT,
    SKIPPED_STEEP_TERRAIN,
}

data class WorkoutPaceComparison(
    val date: String,
    val plannedTitle: String,
    val activityName: String,
    val targetZone: Int,
    val plannedPaceSecKm: Int,
    val actualGapPaceSecKm: Int,
    val deltaSecPerKm: Int,
    val plannedHrMax: Int,
    val actualAvgHr: Int,
    val elevationPerKm: Float,
    val verdict: PaceAdherenceVerdict,
) {
    fun formatSecPace(sec: Int): String {
        val safe = sec.coerceIn(180, 600)
        return String.format(java.util.Locale.US, "%d:%02d /km", safe / 60, safe % 60)
    }
}

data class PaceAdaptationRecommendation(
    val key: String,
    val currentThresholdPaceSecKm: Int,
    val recommendedThresholdPaceSecKm: Int,
    val deltaSecPerKm: Int,
    val headline: String,
    val rationale: String,
    val matchedComparisons: List<WorkoutPaceComparison>,
    val affectedFutureWorkoutsCount: Int,
)

private fun parseTargetPaceMidpointSecKm(paceText: String): Int? {
    val matches = Regex("""(\d):(\d{2})""").findAll(paceText).map { m ->
        val min = m.groupValues[1].toIntOrNull() ?: return@map null
        val sec = m.groupValues[2].toIntOrNull() ?: return@map null
        min * 60 + sec
    }.filterNotNull().toList()
    return when {
        matches.size >= 2 -> ((matches[0] + matches[1]) / 2).coerceIn(200, 540)
        matches.size == 1 -> matches[0].coerceIn(200, 540)
        else -> null
    }
}

/**
 * STRICT watch-workout Soll-Ist pace adherence engine.
 * Only compares running activities that were explicitly executed as a structured workout on the
 * Garmin watch (or whose title strictly matches the planned workout name).
 * Steep trails (> 25 hm/km) and Zone-1 recovery sessions are excluded from pace upgrades.
 */
fun evaluateStrictPaceAdherence(
    plannedWorkouts: List<PlannedWorkout>,
    activities: List<GarminActivity>,
    todayHealth: DailyHealthSummary,
    currentPaceZones: DynamicPaceZones,
    lastOverrideAppliedDate: String = "",
    dismissedKey: String = "",
): Pair<List<WorkoutPaceComparison>, PaceAdaptationRecommendation?> {
    val candidates = plannedWorkouts
        .filter { it.workout.sportType.contains("RUN", ignoreCase = true) && it.scheduledDate <= todayHealth.date }
        .sortedByDescending { it.scheduledDate }

    val comparisons = mutableListOf<WorkoutPaceComparison>()

    for (planned in candidates) {
        val plannedTitle = planned.workout.title.trim()
        val matchingAct = activities.firstOrNull { act ->
            val sport = act.sportType.uppercase()
            val isRun = sport.contains("RUN") && !sport.contains("WALK") && !sport.contains("HIKE")
            val strictMatch = act.isStructuredWatchWorkout ||
                (plannedTitle.length >= 5 && act.name.contains(plannedTitle, ignoreCase = true))
            act.date == planned.scheduledDate &&
                isRun &&
                act.distanceMeters >= 2000f &&
                act.avgHeartRate >= 110 &&
                strictMatch
        } ?: continue

        val mainStep = planned.workout.steps
            .firstOrNull { it.phase.uppercase() in setOf("INTERVAL", "MAIN") && it.targetHrZone in 2..5 }
            ?: continue

        val plannedPace = parseTargetPaceMidpointSecKm(mainStep.targetPaceOrPower)
            ?: parseTargetPaceMidpointSecKm(currentPaceZones.rangeForZone(mainStep.targetHrZone))
            ?: currentPaceZones.thresholdPaceSecKm

        val rawPace = matchingAct.workoutActivePaceSecPerKm.takeIf { it in 180..480 }
            ?: matchingAct.phaseSummaries.find { it.phaseLabel.contains("Laufen", ignoreCase = true) }
                ?.avgPaceSecPerKm?.takeIf { it in 180..480 }
            ?: if (matchingAct.movingDurationSeconds > 120) {
                (matchingAct.movingDurationSeconds / (matchingAct.distanceMeters / 1000f)).roundToInt()
            } else {
                matchingAct.avgPaceSecPerKm
            }
        if (rawPace !in 180..540) continue

        val distKm = (matchingAct.distanceMeters / 1000f).coerceAtLeast(1f)
        val elevPerKm = matchingAct.elevationGainMeters.toFloat() / distKm
        val avgGrade = (matchingAct.elevationGainMeters.toFloat() / matchingAct.distanceMeters.coerceAtLeast(1000f)).coerceIn(0f, 0.08f)
        val gapSpeedMps = (1000f / rawPace.toFloat()) * (1f + avgGrade * 3.3f)
        val gapPace = (1000f / gapSpeedMps).roundToInt().coerceIn(180, 540)
        val deltaSec = gapPace - plannedPace // negative = faster than planned

        val verdict = when {
            elevPerKm > 25f -> PaceAdherenceVerdict.SKIPPED_STEEP_TERRAIN
            deltaSec <= -6 && matchingAct.avgHeartRate <= mainStep.targetHrBpmMax + 2 -> PaceAdherenceVerdict.FASTER_ON_TARGET_HR
            deltaSec <= -6 && matchingAct.avgHeartRate > mainStep.targetHrBpmMax + 2 -> PaceAdherenceVerdict.FASTER_OVER_HR
            deltaSec >= 8 && matchingAct.avgHeartRate >= mainStep.targetHrBpmMax - 3 -> PaceAdherenceVerdict.SLOWER_HIGH_EFFORT
            deltaSec >= 8 -> PaceAdherenceVerdict.SLOWER_EASY_EFFORT
            else -> PaceAdherenceVerdict.ON_TARGET
        }

        comparisons.add(
            WorkoutPaceComparison(
                date = planned.scheduledDate,
                plannedTitle = plannedTitle,
                activityName = matchingAct.name,
                targetZone = mainStep.targetHrZone,
                plannedPaceSecKm = plannedPace,
                actualGapPaceSecKm = gapPace,
                deltaSecPerKm = deltaSec,
                plannedHrMax = mainStep.targetHrBpmMax,
                actualAvgHr = matchingAct.avgHeartRate,
                elevationPerKm = elevPerKm,
                verdict = verdict,
            )
        )
    }

    val recentEligible = comparisons
        .filter {
            it.verdict != PaceAdherenceVerdict.SKIPPED_STEEP_TERRAIN &&
                (lastOverrideAppliedDate.isBlank() || it.date > lastOverrideAppliedDate)
        }
        .take(3)

    if (recentEligible.size < 2) return comparisons to null

    val fasterCount = recentEligible.count { it.verdict == PaceAdherenceVerdict.FASTER_ON_TARGET_HR }
    val slowerHighCount = recentEligible.count { it.verdict == PaceAdherenceVerdict.SLOWER_HIGH_EFFORT }
    val avgDelta = recentEligible.map { it.deltaSecPerKm }.average()
    val currentLt = currentPaceZones.thresholdPaceSecKm

    val shiftSec = when {
        fasterCount >= 2 && slowerHighCount == 0 -> (((avgDelta / 2.0).roundToInt() / 5) * 5).coerceIn(-10, -5)
        slowerHighCount >= 2 && fasterCount == 0 -> (((avgDelta / 2.0).roundToInt() / 5) * 5).coerceIn(5, 10)
        else -> 0
    }
    if (shiftSec == 0) return comparisons to null

    val newLt = (currentLt + shiftSec).coerceIn(200, 420)
    if (newLt == currentLt) return comparisons to null

    val recKey = "${recentEligible.first().date}_${currentLt}_${newLt}"
    if (recKey == dismissedKey) return comparisons to null

    val futureCount = plannedWorkouts.count {
        it.scheduledDate >= todayHealth.date && it.workout.sportType.contains("RUN", ignoreCase = true)
    }
    val curFmt = currentPaceZones.formatPace(currentLt)
    val newFmt = currentPaceZones.formatPace(newLt)

    val rec = if (shiftSec < 0) {
        PaceAdaptationRecommendation(
            key = recKey,
            currentThresholdPaceSecKm = currentLt,
            recommendedThresholdPaceSecKm = newLt,
            deltaSecPerKm = shiftSec,
            headline = "Schwellenpace anpassen: $curFmt → $newFmt /km",
            rationale = "In $fasterCount geplanten Uhr-Workouts warst du steigungsbereinigt (GAP) schneller als vorgegeben – bei Puls im Zielbereich.",
            matchedComparisons = recentEligible,
            affectedFutureWorkoutsCount = futureCount,
        )
    } else {
        PaceAdaptationRecommendation(
            key = recKey,
            currentThresholdPaceSecKm = currentLt,
            recommendedThresholdPaceSecKm = newLt,
            deltaSecPerKm = shiftSec,
            headline = "Zielpace etwas entschärfen: $curFmt → $newFmt /km",
            rationale = "In $slowerHighCount geplanten Uhr-Workouts lag die GAP-Pace bei hoher HF langsamer als geplant.",
            matchedComparisons = recentEligible,
            affectedFutureWorkoutsCount = futureCount,
        )
    }

    return comparisons to rec
}

data class IntradayTimeline(
    val values: List<Float>,
    val timeLabels: List<String>,
)

/**
 * Returns ONLY real measured intraday heart rate values from Garmin Connect.
 * Returns empty lists when no real time series is available (no synthetic curves).
 */
fun DailyHealthSummary.getIntradayHeartRate(): IntradayTimeline {
    val count = minOf(intradayHeartRateValues.size, intradayHeartRateTimes.size)
    if (count == 0) return IntradayTimeline(emptyList(), emptyList())
    return IntradayTimeline(
        intradayHeartRateValues.take(count).map { it.toFloat() },
        intradayHeartRateTimes.take(count),
    )
}

/**
 * Returns ONLY real measured intraday stress values from Garmin Connect.
 * Returns empty lists when no real time series is available (no synthetic curves).
 */
fun DailyHealthSummary.getIntradayStress(): IntradayTimeline {
    val count = minOf(intradayStressValues.size, intradayStressTimes.size)
    if (count == 0) return IntradayTimeline(emptyList(), emptyList())
    return IntradayTimeline(
        intradayStressValues.take(count).map { it.toFloat() },
        intradayStressTimes.take(count),
    )
}

/**
 * Smooths an intraday series of values (e.g. Body Battery, Heart Rate) using a Gaussian-weighted
 * moving window to remove discrete integer stepping and jagged quantization noise.
 */
fun smoothIntradaySeries(raw: List<Float>, windowRadius: Int = 3): List<Float> {
    if (raw.size <= 2 * windowRadius || windowRadius <= 0) return raw
    val sigma = (windowRadius.toFloat() / 2f).coerceAtLeast(1f)
    val twoSigmaSq = 2f * sigma * sigma
    return raw.indices.map { i ->
        val start = (i - windowRadius).coerceAtLeast(0)
        val end = (i + windowRadius).coerceAtMost(raw.lastIndex)
        var sum = 0f
        var weightSum = 0f
        for (j in start..end) {
            val dist = kotlin.math.abs(i - j).toFloat()
            val weight = kotlin.math.exp(-(dist * dist) / twoSigmaSq)
            sum += raw[j] * weight
            weightSum += weight
        }
        sum / weightSum
    }
}

/**
 * Returns ONLY real measured intraday Body Battery values from Garmin Connect.
 * Returns empty lists when no real time series is available (no synthetic curves).
 */
fun DailyHealthSummary.getIntradayBodyBattery(): IntradayTimeline {
    val count = minOf(intradayBodyBatteryValues.size, intradayBodyBatteryTimes.size)
    if (count == 0) return IntradayTimeline(emptyList(), emptyList())
    val vals = intradayBodyBatteryValues.take(count).map { it.toFloat() }
    val displayVals = if (vals.size > 20) smoothIntradaySeries(vals, windowRadius = 3) else vals
    return IntradayTimeline(displayVals, intradayBodyBatteryTimes.take(count))
}

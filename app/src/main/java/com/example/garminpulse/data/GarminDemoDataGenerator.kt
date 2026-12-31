package com.example.garminpulse.data

import java.time.LocalDate
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

object GarminDemoDataGenerator {

    fun generate90DaysHealthHistory(): List<DailyHealthSummary> {
        val today = LocalDate.now()
        val list = mutableListOf<DailyHealthSummary>()

        for (dayOffset in 0 until 90) {
            val date = today.minusDays(dayOffset.toLong())
            val t = (90 - dayOffset).toDouble()

            // Progressive fitness improvement over 90 days + weekly micro-cycles
            val wave7 = sin(t * 2.0 * Math.PI / 7.0)
            val wave14 = cos(t * 2.0 * Math.PI / 14.0)
            val fitnessTrend = (t / 90.0) // 0.0 -> 1.0 over 3 months

            val rhr = (52.5 - (fitnessTrend * 3.2) - (wave7 * 1.8)).roundToInt().coerceIn(45, 58)
            val hrvWeekly = (58.0 + (fitnessTrend * 9.0) + (wave14 * 2.5)).roundToInt().coerceIn(52, 74)
            val hrvNightly = (hrvWeekly + (wave7 * 5.0)).roundToInt().coerceIn(46, 82)
            val hrvStatus = when {
                hrvNightly >= hrvWeekly + 4 -> "HIGH"
                hrvNightly >= hrvWeekly - 4 -> "BALANCED"
                hrvNightly >= hrvWeekly - 8 -> "UNBALANCED"
                else -> "LOW"
            }

            val sleepScore = (79.0 + (fitnessTrend * 7.0) + (wave7 * 8.0)).roundToInt().coerceIn(61, 96)
            val sleepDurationMin = (435 + (wave7 * 32).roundToInt()).coerceIn(370, 510)
            val deepMin = (sleepDurationMin * 0.21f).roundToInt()
            val remMin = (sleepDurationMin * 0.24f).roundToInt()
            val awakeMin = (14 - (wave7 * 4).roundToInt()).coerceIn(6, 28)
            val lightMin = (sleepDurationMin - deepMin - remMin - awakeMin).coerceAtLeast(180)

            val bbHigh = (84.0 + (wave7 * 11.0)).roundToInt().coerceIn(62, 100)
            val bbLow = (22.0 + (wave14 * 7.0)).roundToInt().coerceIn(10, 42)
            val bbCurrent = if (dayOffset == 0) 76 else ((bbHigh + bbLow) / 2)

            val stress = (27.0 - (fitnessTrend * 3.0) - (wave7 * 5.0)).roundToInt().coerceIn(16, 44)
            val steps = (10400 + (wave7 * 3100).roundToInt() + ((dayOffset % 3) * 650)).coerceIn(5800, 18400)
            val activeKcal = (540 + ((steps - 6000) * 0.055f).roundToInt()).coerceIn(320, 1280)
            val totalKcal = 1920 + activeKcal

            val fitnessAge = (35.5f - (fitnessTrend.toFloat() * 1.0f * 2f).roundToInt() / 2f)
            val readiness = ((sleepScore * 0.38f) + (bbHigh * 0.32f) + ((100 - stress) * 0.30f))
                .roundToInt()
                .coerceIn(38, 96)

            val chronicLoad = if (dayOffset == 0) 285 else (280 + (fitnessTrend * 30).roundToInt())
            val acuteLoad = if (dayOffset == 0) 254 else (chronicLoad * (0.95 + wave14 * 0.10)).roundToInt()

            val (dayWeight, dayFat, dayMuscle, dayBmi) = when {
                dayOffset in 0..25 -> {
                    val t = dayOffset / 25f
                    val w = ((88.5f + t * (88.75f - 88.5f)) * 10f).roundToInt() / 10f
                    val bmi = ((w / 3.607f) * 10f).roundToInt() / 10f
                    listOf(w, 24.2f, 56.6f, bmi)
                }
                dayOffset <= 31 -> listOf(89.8f, 24.5f, 57.8f, 24.9f)
                dayOffset <= 38 -> listOf(88.7f, 24.1f, 56.6f, 24.6f)
                dayOffset <= 46 -> listOf(88.3f, 23.9f, 56.3f, 24.4f)
                dayOffset <= 50 -> listOf(88.8f, 24.2f, 56.7f, 24.6f)
                dayOffset <= 52 -> listOf(89.5f, 24.5f, 57.4f, 24.8f)
                dayOffset <= 58 -> listOf(88.9f, 24.1f, 56.9f, 24.6f)
                dayOffset <= 72 -> listOf(89.3f, 24.4f, 57.2f, 24.7f)
                else -> listOf(89.1f, 24.4f, 57.0f, 24.7f)
            }

            list.add(
                DailyHealthSummary(
                    date = date.toString(),
                    steps = steps,
                    stepGoal = 10000,
                    restingHeartRate = rhr,
                    minHeartRate = rhr - 3,
                    maxHeartRate = 148 + ((dayOffset % 4) * 9),
                    hrvNightlyAvg = hrvNightly,
                    hrvWeeklyAvg = hrvWeekly,
                    hrv5MinHigh = hrvNightly + 24,
                    hrvStatus = hrvStatus,
                    hrvIntranightValues = if (dayOffset <= 7) (0..48).map { idx ->
                        (hrvNightly - 8 + (sin(idx * 0.35) * 14.0).roundToInt() + ((idx % 5) * 2)).coerceIn(32, 105)
                    } else emptyList(),
                    hrvIntranightTimes = if (dayOffset <= 7) (0..48).map { idx ->
                        val totalMinutes = (23 * 60 + 30 + idx * 10) % (24 * 60)
                        String.format("%02d:%02d", totalMinutes / 60, totalMinutes % 60)
                    } else emptyList(),
                    sleepScore = sleepScore,
                    sleepDurationMinutes = sleepDurationMin,
                    deepSleepMinutes = deepMin,
                    lightSleepMinutes = lightMin,
                    remSleepMinutes = remMin,
                    awakeMinutes = awakeMin,
                    bodyBatteryHigh = bbHigh,
                    bodyBatteryLow = bbLow,
                    bodyBatteryCurrent = bbCurrent,
                    stressAvg = stress,
                    activeCalories = activeKcal,
                    totalCalories = totalKcal,
                    spo2Avg = if (dayOffset % 5 == 0) 98 else 97,
                    respirationAvg = 13.8f + ((dayOffset % 3) * 0.3f),
                    hydrationMl = 0,
                    fitnessAge = fitnessAge,
                    achievableFitnessAge = 32.6f,
                    chronologicalAge = 38,
                    vo2MaxRunning = when {
                        dayOffset <= 3 -> 47.3f
                        dayOffset <= 9 -> 47.6f
                        dayOffset <= 30 -> 48.0f
                        dayOffset <= 55 -> 47.4f
                        else -> 46.6f
                    },
                    lactateThresholdHr = 166,
                    maxHrConfigured = 187,
                    weightKg = dayWeight,
                    bodyFatPct = dayFat,
                    muscleMassKg = dayMuscle,
                    bmi = dayBmi,
                    trainingReadinessScore = readiness,
                    acuteLoad = acuteLoad,
                    chronicLoad = chronicLoad,
                )
            )
        }
        return list
    }

    fun generateDemoActivities(): List<GarminActivity> {
        val today = LocalDate.now()

        return listOf(
            createRunActivity(
                id = 1001L,
                name = "Morgen-Tempolauf (Schwelle)",
                sportType = "RUNNING",
                date = today.minusDays(1),
                time = "07:15",
                distanceKm = 10.4f,
                paceSecKm = 264, // 4:24 /km
                avgHr = 162,
                maxHr = 181,
                elevation = 94,
                cadence = 178,
                power = 312,
                aeroTe = 4.1f,
                anaeroTe = 2.1f,
                load = 156,
                zones = listOf(3, 9, 14, 16, 4),
                loopShape = 0,
            ),
            createCyclingActivity(
                id = 1002L,
                name = "Abendrunde Gravel & Aero",
                date = today.minusDays(2),
                time = "17:30",
                distanceKm = 42.8f,
                durationMin = 86,
                avgHr = 141,
                maxHr = 169,
                elevation = 410,
                cadence = 89,
                power = 238,
                aeroTe = 3.6f,
                anaeroTe = 1.1f,
                load = 124,
                zones = listOf(8, 42, 26, 9, 1),
            ),
            createRunActivity(
                id = 1003L,
                name = "Zone 2 Grundlagenlauf",
                sportType = "RUNNING",
                date = today.minusDays(4),
                time = "18:05",
                distanceKm = 12.2f,
                paceSecKm = 312, // 5:12 /km
                avgHr = 139,
                maxHr = 152,
                elevation = 115,
                cadence = 173,
                power = 258,
                aeroTe = 3.4f,
                anaeroTe = 0.3f,
                load = 98,
                zones = listOf(6, 48, 9, 0, 0),
                loopShape = 1,
            ),
            createStrengthActivity(
                id = 1004L,
                name = "Ganzkörper Kraft & Core Stability",
                date = today.minusDays(5),
                time = "19:00",
                durationMin = 52,
                avgHr = 118,
                maxHr = 154,
                kcal = 410,
                aeroTe = 2.1f,
                anaeroTe = 2.4f,
                load = 74,
            ),
            createRunActivity(
                id = 1005L,
                name = "Epix Pro Trailrun Höhenmeter",
                sportType = "TRAIL_RUNNING",
                date = today.minusDays(7),
                time = "09:20",
                distanceKm = 16.5f,
                paceSecKm = 328, // 5:28 /km
                avgHr = 154,
                maxHr = 187,
                elevation = 540,
                cadence = 169,
                power = 289,
                aeroTe = 4.4f,
                anaeroTe = 2.3f,
                load = 192,
                zones = listOf(5, 26, 36, 18, 5),
                loopShape = 2,
            ),
            createRunActivity(
                id = 1006L,
                name = "Track Intervals 6x800m VO2max",
                sportType = "RUNNING",
                date = today.minusDays(9),
                time = "17:45",
                distanceKm = 8.6f,
                paceSecKm = 252, // 4:12 /km
                avgHr = 166,
                maxHr = 189,
                elevation = 25,
                cadence = 184,
                power = 335,
                aeroTe = 3.9f,
                anaeroTe = 3.7f,
                load = 168,
                zones = listOf(4, 10, 8, 9, 11),
                loopShape = 0,
            ),
            createCyclingActivity(
                id = 1007L,
                name = "Sonntags-Ausfahrt Ausdauer",
                date = today.minusDays(11),
                time = "10:00",
                distanceKm = 68.4f,
                durationMin = 135,
                avgHr = 136,
                maxHr = 165,
                elevation = 680,
                cadence = 87,
                power = 224,
                aeroTe = 4.0f,
                anaeroTe = 0.8f,
                load = 152,
                zones = listOf(18, 78, 31, 8, 0),
            ),
            createRunActivity(
                id = 1008L,
                name = "Recovery Shakeout Run",
                sportType = "RUNNING",
                date = today.minusDays(13),
                time = "07:40",
                distanceKm = 6.2f,
                paceSecKm = 335, // 5:35 /km
                avgHr = 128,
                maxHr = 140,
                elevation = 42,
                cadence = 170,
                power = 232,
                aeroTe = 2.4f,
                anaeroTe = 0.0f,
                load = 52,
                zones = listOf(14, 21, 0, 0, 0),
                loopShape = 1,
            ),
            createRunActivity(
                id = 1009L,
                name = "Halbmarathon Progressionslauf",
                sportType = "RUNNING",
                date = today.minusDays(16),
                time = "08:30",
                distanceKm = 21.1f,
                paceSecKm = 285, // 4:45 /km
                avgHr = 158,
                maxHr = 182,
                elevation = 165,
                cadence = 177,
                power = 296,
                aeroTe = 4.8f,
                anaeroTe = 1.9f,
                load = 228,
                zones = listOf(4, 28, 42, 22, 4),
                loopShape = 2,
            ),
        )
    }

    private fun createRunActivity(
        id: Long,
        name: String,
        sportType: String,
        date: LocalDate,
        time: String,
        distanceKm: Float,
        paceSecKm: Int,
        avgHr: Int,
        maxHr: Int,
        elevation: Int,
        cadence: Int,
        power: Int,
        aeroTe: Float,
        anaeroTe: Float,
        load: Int,
        zones: List<Int>,
        loopShape: Int,
    ): GarminActivity {
        val durationSec = (distanceKm * paceSecKm).roundToInt()
        val fullKmCount = distanceKm.toInt().coerceAtLeast(1)
        val splits = (1..fullKmCount).map { km ->
            val variation = ((km % 3) - 1) * 5
            val splitPace = paceSecKm + variation - (if (km == fullKmCount) 7 else 0)
            val splitHr = (avgHr - 6 + (km * 1.4f).roundToInt()).coerceAtMost(maxHr - 2)
            ActivitySplit(
                splitNumber = km,
                distanceMeters = 1000f,
                durationSeconds = splitPace,
                avgHeartRate = splitHr,
                avgPaceSecPerKm = splitPace,
                elevationDeltaMeters = ((km * 7) % 19) - 6,
                avgPowerWatts = power + ((km % 4) - 2) * 8,
            )
        }
        return GarminActivity(
            activityId = id,
            name = name,
            sportType = sportType,
            startTimeLocal = "$date $time",
            date = date.toString(),
            durationSeconds = durationSec,
            distanceMeters = distanceKm * 1000f,
            elevationGainMeters = elevation,
            avgHeartRate = avgHr,
            maxHeartRate = maxHr,
            calories = (distanceKm * 66f).roundToInt(),
            avgPaceSecPerKm = paceSecKm,
            avgSpeedKmh = 3600f / paceSecKm.toFloat(),
            avgCadence = cadence,
            avgPowerWatts = power,
            aerobicTrainingEffect = aeroTe,
            anaerobicTrainingEffect = anaeroTe,
            trainingLoad = load,
            polarRunningIndex = (54 - ((paceSecKm - 260) / 10)).coerceIn(45, 62),
            polarRunningRating = when {
                (54 - ((paceSecKm - 260) / 10)) >= 59 -> "Ausgezeichnet"
                (54 - ((paceSecKm - 260) / 10)) >= 54 -> "Sehr gut"
                else -> "Gut"
            },
            deviceName = "Garmin epix Pro (Gen 2)",
            hrZoneMinutes = zones,
            splits = splits,
            gpsTrack = generateLoopTrack(loopShape),
        )
    }

    private fun createCyclingActivity(
        id: Long,
        name: String,
        date: LocalDate,
        time: String,
        distanceKm: Float,
        durationMin: Int,
        avgHr: Int,
        maxHr: Int,
        elevation: Int,
        cadence: Int,
        power: Int,
        aeroTe: Float,
        anaeroTe: Float,
        load: Int,
        zones: List<Int>,
    ): GarminActivity {
        val durationSec = durationMin * 60
        val speedKmh = distanceKm / (durationMin / 60f)
        val lapCount = (distanceKm / 10f).toInt().coerceAtLeast(3)
        val splits = (1..lapCount).map { lap ->
            ActivitySplit(
                splitNumber = lap,
                distanceMeters = 10000f,
                durationSeconds = (durationSec / lapCount),
                avgHeartRate = avgHr + ((lap % 3) - 1) * 4,
                avgPaceSecPerKm = (durationSec / distanceKm).roundToInt(),
                elevationDeltaMeters = elevation / lapCount,
                avgPowerWatts = power + ((lap % 3) - 1) * 14,
            )
        }
        return GarminActivity(
            activityId = id,
            name = name,
            sportType = "CYCLING",
            startTimeLocal = "$date $time",
            date = date.toString(),
            durationSeconds = durationSec,
            distanceMeters = distanceKm * 1000f,
            elevationGainMeters = elevation,
            avgHeartRate = avgHr,
            maxHeartRate = maxHr,
            calories = (durationMin * 10.5f).roundToInt(),
            avgPaceSecPerKm = (durationSec / distanceKm).roundToInt(),
            avgSpeedKmh = speedKmh,
            avgCadence = cadence,
            avgPowerWatts = power,
            aerobicTrainingEffect = aeroTe,
            anaerobicTrainingEffect = anaeroTe,
            trainingLoad = load,
            deviceName = "Garmin epix Pro (Gen 2)",
            hrZoneMinutes = zones,
            splits = splits,
            gpsTrack = generateLoopTrack(3),
        )
    }

    private fun createStrengthActivity(
        id: Long,
        name: String,
        date: LocalDate,
        time: String,
        durationMin: Int,
        avgHr: Int,
        maxHr: Int,
        kcal: Int,
        aeroTe: Float,
        anaeroTe: Float,
        load: Int,
    ): GarminActivity {
        return GarminActivity(
            activityId = id,
            name = name,
            sportType = "STRENGTH_TRAINING",
            startTimeLocal = "$date $time",
            date = date.toString(),
            durationSeconds = durationMin * 60,
            distanceMeters = 0f,
            elevationGainMeters = 0,
            avgHeartRate = avgHr,
            maxHeartRate = maxHr,
            calories = kcal,
            avgPaceSecPerKm = 0,
            avgSpeedKmh = 0f,
            avgCadence = 0,
            avgPowerWatts = 0,
            aerobicTrainingEffect = aeroTe,
            anaerobicTrainingEffect = anaeroTe,
            trainingLoad = load,
            deviceName = "Garmin epix Pro (Gen 2)",
            hrZoneMinutes = listOf(14, 22, 11, 5, 0),
            splits = emptyList(),
            gpsTrack = emptyList(),
        )
    }

    private fun generateLoopTrack(variant: Int): List<GpsPoint> {
        val points = mutableListOf<GpsPoint>()
        val steps = 48
        for (i in 0..steps) {
            val angle = (i.toDouble() / steps) * 2.0 * Math.PI
            val r = when (variant) {
                0 -> 0.36 + 0.08 * sin(angle * 3.0)
                1 -> 0.35 + 0.10 * cos(angle * 2.0)
                2 -> 0.34 + 0.11 * sin(angle * 4.0 + 0.6)
                else -> 0.38 + 0.07 * cos(angle * 3.0 - 0.4)
            }
            val x = (0.5 + r * cos(angle)).toFloat().coerceIn(0.08f, 0.92f)
            val y = (0.5 + r * sin(angle)).toFloat().coerceIn(0.08f, 0.92f)
            points.add(GpsPoint(x, y))
        }
        return points
    }
}

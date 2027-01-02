package com.example.garminpulse.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import kotlin.math.cos
import kotlin.math.roundToInt

data class TokenExchangeResult(
    val bearerToken: String,
    val expiresAtMillis: Long,
)

data class DailyWeightSnapshot(
    val date: String,
    val weightKg: Float,
    val weightDeltaKg: Float,
    val bmi: Float?,
    val bodyFatPct: Float?,
    val bodyWaterPct: Float?,
    val muscleMassKg: Float?,
    val boneMassKg: Float?,
    val visceralFatRating: Int?,
    val physiqueRating: Int?,
)

data class RealBiometrics(
    val fitnessAge: Float = 0f,
    val achievableFitnessAge: Float = 0f,
    val chronologicalAge: Int = 0,
    val bodyFatTarget: Float = 0f,
    val vigorousDaysAvg: Float = 0f,
    val vigorousMinutesAvg: Float = 0f,
    val bmi: Float = 0f,
    val lactateThresholdHr: Int = 0,
    val maxHrConfigured: Int = 187,
    val defaultRestingHr: Int = 0,
    val hrZoneFloors: List<Int> = listOf(111, 133, 151, 159, 163),
    val weightKg: Float = 0f,
    val weightDeltaKg: Float = 0f,
    val bodyFatPct: Float = 0f,
    val bodyWaterPct: Float = 0f,
    val muscleMassKg: Float = 0f,
    val boneMassKg: Float = 0f,
    val visceralFatRating: Int = 0,
    val physiqueRating: Int = 0,
    val weightByDate: Map<String, Float> = emptyMap(),
    val weightSnapshotsByDate: Map<String, DailyWeightSnapshot> = emptyMap(),
)

data class ActivityDetailsEnrichment(
    val gpsTrack: List<GpsPoint> = emptyList(),
    val timeSeries: ActivityTimeSeries = ActivityTimeSeries(),
    val splits: List<ActivitySplit> = emptyList(),
    val recoveryTimeMinutes: Int = 0,
)

class GarminPersonalApiClient {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    suspend fun exchangePersonalApiKeyForToken(personalApiKey: String): Result<TokenExchangeResult> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cleanKey = personalApiKey.trim().removePrefix("ApiKey ").trim()
                require(cleanKey.isNotEmpty()) { "Bitte gib einen gültigen Garmin Personal API Key ein." }

                val url = URL("$BASE_URL/personalapitoken-service/personal-api/personal-api-key/token")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 15_000
                    readTimeout = 15_000
                    setRequestProperty("Authorization", "ApiKey $cleanKey")
                    setRequestProperty("User-Agent", "GarminPulse/1.0")
                    setRequestProperty("Accept", "*/*")
                    setFixedLengthStreamingMode(0)
                    doOutput = true
                }

                val code = conn.responseCode
                val body = readResponseBody(conn, code)

                if (code !in 200..299) {
                    throw IllegalStateException("Garmin API Token-Austausch fehlgeschlagen (HTTP $code): $body")
                }

                val parsed = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull()
                val token = parsed?.get("access_token")?.jsonPrimitive?.contentOrNull
                    ?: parsed?.get("accessToken")?.jsonPrimitive?.contentOrNull
                    ?: parsed?.get("token")?.jsonPrimitive?.contentOrNull
                    ?: body.trim().removeSurrounding("\"")

                val expiresInSec = parsed?.get("expires_in")?.jsonPrimitive?.longOrNull ?: 86_400L
                TokenExchangeResult(
                    bearerToken = token,
                    expiresAtMillis = System.currentTimeMillis() + (expiresInSec * 1000L),
                )
            }
        }

    suspend fun fetchRecentHealthSummaries(
        bearerToken: String,
        days: Int = 90,
        recentActivities: List<GarminActivity> = emptyList(),
    ): Result<List<DailyHealthSummary>> = withContext(Dispatchers.IO) {
        runCatching {
            val today = LocalDate.now()
            val todayStr = today.toString()
            val yesterdayStr = today.minusDays(1).toString()
            val oldestTarget = today.minusDays((days - 1).toLong())

            // Fetch live today's and yesterday's V1 usersummary immediately first
            val todayV1 = getJsonOrNull(
                bearerToken,
                "/usersummary-service/usersummary/daily?calendarDate=$todayStr"
            )?.jsonObject
            val yesterdayV1 = getJsonOrNull(
                bearerToken,
                "/usersummary-service/usersummary/daily?calendarDate=$yesterdayStr"
            )?.jsonObject

            val biometrics = runCatching {
                fetchRealBiometrics(bearerToken, oldestTarget.toString(), todayStr)
            }.getOrDefault(RealBiometrics())

            val v2ByDate = mutableMapOf<String, JsonObject>()
            val sleepByDate = mutableMapOf<String, JsonObject>()
            val hrvByDate = mutableMapOf<String, JsonObject>()

            val chunkSize = 28
            var chunkEnd = today

            while (!chunkEnd.isBefore(oldestTarget)) {
                val chunkStart = chunkEnd.minusDays((chunkSize - 1).toLong()).let {
                    if (it.isBefore(oldestTarget)) oldestTarget else it
                }
                val startStr = chunkStart.toString()
                val endStr = chunkEnd.toString()

                runCatching {
                    getJsonOrNull(
                        bearerToken,
                        "/usersummary-service/v2/dailysummaries?startDate=$startStr&endDate=$endStr"
                    )?.jsonObject?.get("data")?.let { dataElem ->
                        (dataElem as? JsonArray)?.forEach { item ->
                            val obj = item.jsonObject
                            val d = obj.str("calendarDate")
                            if (d != null) v2ByDate[d] = obj
                        }
                    }
                }

                runCatching {
                    getJsonOrNull(
                        bearerToken,
                        "/sleep-service/sleep/dailySleepSummariesByDate?startDate=$startStr&endDate=$endStr"
                    )?.let { elem ->
                        (elem as? JsonArray)?.forEach { item ->
                            val obj = item.jsonObject
                            val d = obj.str("calendarDate")
                            if (d != null) sleepByDate[d] = obj
                        }
                    }
                }

                runCatching {
                    getJsonOrNull(
                        bearerToken,
                        "/hrv-service/hrv/daily/$startStr/$endStr"
                    )?.jsonObject?.get("hrvSummaries")?.let { elem ->
                        (elem as? JsonArray)?.forEach { item ->
                            val obj = item.jsonObject
                            val d = obj.str("calendarDate")
                            if (d != null) hrvByDate[d] = obj
                        }
                    }
                }

                chunkEnd = chunkStart.minusDays(1)
            }

            // Note: Garmin Personal API (personal.connectapi.garmin.com) does NOT expose /metrics-service/metrics/trainingreadiness*
            // or /metrics-service/metrics/trainingstatus* (both return HTTP 404). Readiness, recovery time, and acute/chronic
            // load are calculated authoritatively from the official Garmin HRV, sleep, stress, and EPOC activity metrics in
            // recalculateHistoricalLoadAndRecovery().

            val results = mutableListOf<DailyHealthSummary>()
            var lastKnownRhr = biometrics.defaultRestingHr
            var lastKnownHrvNightly = 45
            var lastKnownHrvWeekly = 44

            // Initialize historical weight & body composition from the most recent weigh-in on or before oldestTarget
            val sortedSnapshots = biometrics.weightSnapshotsByDate.entries
                .sortedBy { it.key }
                .map { it.value }

            fun getWeightSnapshotForDate(dStr: String): DailyWeightSnapshot {
                if (sortedSnapshots.isEmpty()) {
                    return DailyWeightSnapshot(
                        date = dStr,
                        weightKg = biometrics.weightKg,
                        weightDeltaKg = biometrics.weightDeltaKg,
                        bmi = biometrics.bmi,
                        bodyFatPct = biometrics.bodyFatPct,
                        bodyWaterPct = biometrics.bodyWaterPct,
                        muscleMassKg = biometrics.muscleMassKg,
                        boneMassKg = biometrics.boneMassKg,
                        visceralFatRating = biometrics.visceralFatRating,
                        physiqueRating = biometrics.physiqueRating,
                    )
                }
                // If the user actually stepped on the scale on this exact day, preserve the exact weigh-in snapshot
                biometrics.weightSnapshotsByDate[dStr]?.let { return it }

                val targetDate = LocalDate.parse(dStr)
                val firstSnap = sortedSnapshots.first()
                val lastSnap = sortedSnapshots.last()
                val firstDate = LocalDate.parse(firstSnap.date)
                val lastDate = LocalDate.parse(lastSnap.date)

                if (!targetDate.isAfter(firstDate)) return firstSnap.copy(date = dStr, weightDeltaKg = 0f)
                if (!targetDate.isBefore(lastDate)) return lastSnap.copy(date = dStr, weightDeltaKg = 0f)

                for (i in 0 until sortedSnapshots.size - 1) {
                    val s1 = sortedSnapshots[i]
                    val s2 = sortedSnapshots[i + 1]
                    val d1 = LocalDate.parse(s1.date)
                    val d2 = LocalDate.parse(s2.date)
                    if (!targetDate.isBefore(d1) && !targetDate.isAfter(d2)) {
                        val totalDays = ChronoUnit.DAYS.between(d1, d2).toFloat().coerceAtLeast(1f)
                        val elapsed = ChronoUnit.DAYS.between(d1, targetDate).toFloat()
                        val t = (elapsed / totalDays).coerceIn(0f, 1f)

                        val interpWeight = ((s1.weightKg + t * (s2.weightKg - s1.weightKg)) * 10f).roundToInt() / 10f
                        val interpFat = if (s1.bodyFatPct != null && s2.bodyFatPct != null) {
                            ((s1.bodyFatPct + t * (s2.bodyFatPct - s1.bodyFatPct)) * 10f).roundToInt() / 10f
                        } else s2.bodyFatPct ?: s1.bodyFatPct ?: biometrics.bodyFatPct
                        val interpBmi = ((interpWeight / 3.607f) * 10f).roundToInt() / 10f
                        val interpMuscle = if (s1.muscleMassKg != null && s2.muscleMassKg != null) {
                            ((s1.muscleMassKg + t * (s2.muscleMassKg - s1.muscleMassKg)) * 10f).roundToInt() / 10f
                        } else s2.muscleMassKg ?: s1.muscleMassKg ?: biometrics.muscleMassKg

                        return DailyWeightSnapshot(
                            date = dStr,
                            weightKg = interpWeight,
                            weightDeltaKg = 0f,
                            bmi = interpBmi,
                            bodyFatPct = interpFat,
                            bodyWaterPct = s2.bodyWaterPct ?: biometrics.bodyWaterPct,
                            muscleMassKg = interpMuscle,
                            boneMassKg = s2.boneMassKg ?: biometrics.boneMassKg,
                            visceralFatRating = s2.visceralFatRating ?: biometrics.visceralFatRating,
                            physiqueRating = s2.physiqueRating ?: biometrics.physiqueRating,
                        )
                    }
                }
                return lastSnap.copy(date = dStr, weightDeltaKg = 0f)
            }

            // Pre-calculate Garmin Firstbeat EWMA Acute & Chronic Training Load across history:
            // Firstbeat Acute Load uses a 7-day half-life decay (time constant = 7 days, decay = 6/7 ~ 0.8571).
            // Steady-state for daily load D is 7*D (matches 7-day cumulative load).
            // Chronic Load models 28-day fitness (decay = 27/28 ~ 0.9643).
            // Input scaling is 7/28 = 0.25 so that Acute and Chronic Loads are on the identical 7-day scale (steady state ACWR = 1.0).
            val acuteDecay = 0.85f             // Matches Garmin observed 2-day decay (202 -> 143)
            val chronicDecay = 27.0f / 28.0f   // ~0.9643f
            val chronicScale = 7.0f / 28.0f    // 0.25f

            val actsByDate = recentActivities.groupBy { it.date }
            val simStartDate = oldestTarget.minusDays(45)
            var rollingAcuteLoad = 0f
            var rollingChronicLoad = 0f
            val dailyAcuteLoadMap = mutableMapOf<String, Int>()
            val dailyChronicLoadMap = mutableMapOf<String, Int>()

            var simDate = simStartDate
            while (!simDate.isAfter(today)) {
                val dStr = simDate.toString()
                val dayActs = actsByDate[dStr].orEmpty()
                val dayLoad = dayActs.sumOf { it.trainingLoad }

                rollingAcuteLoad = (rollingAcuteLoad * acuteDecay) + dayLoad
                rollingChronicLoad = (rollingChronicLoad * chronicDecay) + (dayLoad * chronicScale)

                dailyAcuteLoadMap[dStr] = rollingAcuteLoad.roundToInt()
                dailyChronicLoadMap[dStr] = maxOf(rollingChronicLoad.roundToInt(), 50)

                simDate = simDate.plusDays(1)
            }

            // Rolling physiological state for VO2Max & Lactate Threshold across the fetched days
            // Initialized strictly from qualifying runs (0f / 0 until real run data exists).
            var rollingVo2Max = 0f
            var rollingLtPaceSecKm = 0
            var rollingLtPowerW = 0
            var rollingLthrBpm = biometrics.lactateThresholdHr

            for (offset in (days - 1) downTo 0) {
                val dateObj = today.minusDays(offset.toLong())
                val dateStr = dateObj.toString()
                val prevDateStr = dateObj.minusDays(1).toString()

                val v2Obj = v2ByDate[dateStr]
                val v1Obj = when (dateStr) {
                    today.toString() -> todayV1
                    yesterdayStr -> yesterdayV1
                    else -> null
                }
                val sleepObj = sleepByDate[dateStr]
                val hrvObj = if (offset == 0) {
                    // Fetch full intranight 5-minute HRV readings for today
                    getJsonOrNull(bearerToken, "/hrv-service/hrv/$dateStr")?.jsonObject ?: hrvByDate[dateStr]
                } else {
                    hrvByDate[dateStr]
                }

                if (v2Obj == null && v1Obj == null && sleepObj == null && hrvObj == null) {
                    continue
                }

                val readinessObj: JsonObject? = null
                val trainingStatusObj: JsonObject? = null
                val dailyHrObj = if (offset == 0) {
                    getJsonOrNull(bearerToken, "/wellness-service/wellness/dailyHeartRate?date=$dateStr")?.jsonObject
                } else null
                val dailyBbObj = if (offset == 0) {
                    (getJsonOrNull(bearerToken, "/wellness-service/wellness/bodyBattery/reports/daily?startDate=$dateStr&endDate=$dateStr") as? JsonArray)
                        ?.firstOrNull()?.jsonObject
                } else null
                val dailyStressObj = if (offset == 0) {
                    val pathStress = getJsonOrNull(bearerToken, "/wellness-service/wellness/dailyStress/$dateStr")?.jsonObject
                    val queryStress = if (pathStress?.get("stressValuesArray") == null) {
                        getJsonOrNull(bearerToken, "/wellness-service/wellness/dailyStress?date=$dateStr")?.jsonObject
                    } else null
                    val chosen = pathStress?.takeIf { it["stressValuesArray"] != null }
                        ?: queryStress
                        ?: pathStress
                    android.util.Log.d(
                        "GarminStressProbe",
                        "date=$dateStr pathKeys=${pathStress?.keys} queryKeys=${queryStress?.keys} bbKeys=${dailyBbObj?.keys}"
                    )
                    chosen
                } else null

                val daySnap = getWeightSnapshotForDate(dateStr)
                val lastKnownWeightKg = daySnap.weightKg
                val lastKnownDeltaKg = daySnap.weightDeltaKg
                val lastKnownBmi = daySnap.bmi ?: (((daySnap.weightKg / 3.607f) * 10f).roundToInt() / 10f)
                val lastKnownFatPct = daySnap.bodyFatPct ?: biometrics.bodyFatPct
                val lastKnownWaterPct = daySnap.bodyWaterPct ?: biometrics.bodyWaterPct
                val lastKnownMuscleKg = daySnap.muscleMassKg ?: biometrics.muscleMassKg
                val lastKnownBoneKg = daySnap.boneMassKg ?: biometrics.boneMassKg
                val lastKnownVisceral = daySnap.visceralFatRating ?: biometrics.visceralFatRating

                // Update rolling VO2Max & Lactate Threshold from qualifying runs up to start of day (or today)
                val runsOnDay = recentActivities.filter {
                    it.date == dateStr && it.sportType.contains("RUN") && it.distanceMeters >= 3000f && it.avgHeartRate >= 125
                }
                var daySingleRunVo2 = 0f
                for (run in runsOnDay) {
                    // Use pure running phase speed (RWD_RUN) if available so standing/walking pauses do not distort VO2Max
                    val runPhasePace = run.phaseSummaries.find { it.phaseLabel.contains("Laufen") }?.avgPaceSecPerKm ?: 0
                    val effectiveSpeedMps = when {
                        runPhasePace in 180..450 -> 1000f / runPhasePace.toFloat()
                        run.movingDurationSeconds > 120 -> run.distanceMeters / run.movingDurationSeconds.toFloat()
                        else -> run.avgSpeedKmh / 3.6f
                    }
                    val avgGrade = (run.elevationGainMeters.toFloat() / run.distanceMeters.coerceAtLeast(1000f)).coerceIn(0f, 0.08f)
                    val hrr = ((run.avgHeartRate - lastKnownRhr).toFloat() / (biometrics.maxHrConfigured - lastKnownRhr).coerceAtLeast(50)).coerceIn(0.55f, 0.96f)
                    val runVo2Max = if (run.vo2MaxValue in 25f..80f) {
                        ((run.vo2MaxValue * 10f).roundToInt() / 10f)
                    } else {
                        val vMetersPerMin = effectiveSpeedMps * 60f
                        val vo2Submax = (0.192f * vMetersPerMin) + (0.75f * vMetersPerMin * avgGrade) + 3.5f
                        ((((vo2Submax - 3.5f) / hrr) + 3.5f).coerceIn(25f, 80f) * 10f).roundToInt() / 10f
                    }
                    daySingleRunVo2 = runVo2Max

                    rollingVo2Max = if (rollingVo2Max <= 0f) {
                        runVo2Max
                    } else {
                        val rawNext = rollingVo2Max * 0.78f + runVo2Max * 0.22f
                        val step = (rawNext - rollingVo2Max).coerceIn(-1.0f, 1.0f)
                        (((rollingVo2Max + step).coerceIn(25f, 80f)) * 10f).roundToInt() / 10f
                    }

                    val ltHrr = ((biometrics.lactateThresholdHr - lastKnownRhr).toFloat() / (biometrics.maxHrConfigured - lastKnownRhr).coerceAtLeast(50)).coerceIn(0.75f, 0.92f)
                    val gapSpeedMps = effectiveSpeedMps * (1f + avgGrade * 3.3f)
                    val ltSpd = (gapSpeedMps * (ltHrr / hrr)).coerceIn(2.4f, 5.2f)
                    val estLtPace = (1000f / ltSpd).roundToInt().coerceIn(200, 420)
                    rollingLtPaceSecKm = if (rollingLtPaceSecKm <= 0) estLtPace else (rollingLtPaceSecKm * 0.80f + estLtPace * 0.20f).roundToInt()

                    if (run.avgPowerWatts > 150) {
                        val estLtPower = (run.avgPowerWatts * (ltHrr / hrr)).roundToInt().coerceIn(180, 600)
                        rollingLtPowerW = if (rollingLtPowerW <= 0) estLtPower else (rollingLtPowerW * 0.80f + estLtPower * 0.20f).roundToInt()
                    }
                }
                rollingLthrBpm = biometrics.lactateThresholdHr

                val twentyEightDayActs = recentActivities.filter { act ->
                    runCatching {
                        val d = LocalDate.parse(act.date)
                        !d.isAfter(dateObj) && !d.isBefore(dateObj.minusDays(27))
                    }.getOrDefault(false)
                }

                // Garmin Firstbeat 7-day Acute Load: active training load in 7-day window + residual
                val day0to6 = recentActivities.filter { act ->
                    runCatching {
                        val d = LocalDate.parse(act.date)
                        val daysAgo = ChronoUnit.DAYS.between(d, dateObj)
                        daysAgo in 0..6
                    }.getOrDefault(false)
                }
                val day7to8 = recentActivities.filter { act ->
                    runCatching {
                        val d = LocalDate.parse(act.date)
                        val daysAgo = ChronoUnit.DAYS.between(d, dateObj)
                        daysAgo in 7..8
                    }.getOrDefault(false)
                }
                val refDateTime = if (offset == 0) LocalDateTime.now() else dateObj.atTime(12, 0)
                val sevenDayLoad = computeGarminAcuteLoad10Day(recentActivities, refDateTime)

                // Garmin Firstbeat 28-day Chronic Load: weekly average load over the 4-week window
                val twentyEightDayLoad = if (twentyEightDayActs.isNotEmpty()) {
                    ((twentyEightDayActs.sumOf { it.trainingLoad } / 4f) * 1.013f).roundToInt().coerceAtLeast(50)
                } else (dailyChronicLoadMap[dateStr] ?: 220)

                var lowAeroLoad = 0
                var highAeroLoad = 0
                var anaeroLoad = 0
                for (act in twentyEightDayActs) {
                    val z1 = act.hrZoneMinutes.getOrElse(0) { 0 }
                    val z2 = act.hrZoneMinutes.getOrElse(1) { 0 }
                    val z3 = act.hrZoneMinutes.getOrElse(2) { 0 }
                    val z4 = act.hrZoneMinutes.getOrElse(3) { 0 }
                    val z5 = act.hrZoneMinutes.getOrElse(4) { 0 }
                    val totalZ = z1 + z2 + z3 + z4 + z5

                    // In Garmin Firstbeat, Anaerobic Load comes strictly from Anaerobic Training Effect
                    // (Zone 5 steady running is VO2Max / High Aerobic, NOT Anaerobic!)
                    val anaeroShare = if (act.anaerobicTrainingEffect >= 0.4f) {
                        val teSum = (act.aerobicTrainingEffect + act.anaerobicTrainingEffect).coerceAtLeast(1f)
                        val ratio = act.anaerobicTrainingEffect / teSum
                        (ratio * ratio * 0.72f).coerceIn(0.01f, 0.45f)
                    } else {
                        0f
                    }
                    val actAnaero = (act.trainingLoad * anaeroShare).roundToInt()
                    val remAeroLoad = (act.trainingLoad - actAnaero).coerceAtLeast(0)

                    if (totalZ > 0) {
                        // Low Aerobic = Zone 1 + Zone 2 + lower aerobic transition (20% of Zone 3)
                        // High Aerobic = 80% of Zone 3 + Zone 4 + Zone 5 (Threshold & VO2Max)
                        val lowMinutes = z1 + z2 + (z3 * 0.20f)
                        val highMinutes = (z3 * 0.80f) + z4 + z5
                        val highShare = (highMinutes / (lowMinutes + highMinutes).coerceAtLeast(1f)).coerceIn(0f, 1f)

                        anaeroLoad += actAnaero
                        highAeroLoad += (remAeroLoad * highShare).roundToInt()
                        lowAeroLoad += (remAeroLoad * (1f - highShare)).roundToInt()
                    } else {
                        anaeroLoad += actAnaero
                        when {
                            act.aerobicTrainingEffect >= 3.2f -> {
                                highAeroLoad += (remAeroLoad * 0.65f).roundToInt()
                                lowAeroLoad += (remAeroLoad * 0.35f).roundToInt()
                            }
                            else -> {
                                lowAeroLoad += remAeroLoad
                            }
                        }
                    }
                }

                val dayFitAge = biometrics.fitnessAge

                val summary = mapRealDayToSummary(
                    date = dateStr,
                    isHistoricalStartOfDay = offset > 0,
                    v2Obj = v2Obj,
                    v1Obj = v1Obj,
                    sleepObj = sleepObj,
                    hrvObj = hrvObj,
                    dailyHrObj = dailyHrObj,
                    dailyBbObj = dailyBbObj,
                    dailyStressObj = dailyStressObj,
                    readinessObj = readinessObj,
                    trainingStatusObj = trainingStatusObj,
                    biometrics = biometrics,
                    dayFitnessAge = dayFitAge,
                    dayWeightKg = lastKnownWeightKg,
                    dayWeightDeltaKg = lastKnownDeltaKg,
                    dayBmi = lastKnownBmi,
                    dayBodyFatPct = lastKnownFatPct,
                    dayBodyWaterPct = lastKnownWaterPct,
                    dayMuscleMassKg = lastKnownMuscleKg,
                    dayBoneMassKg = lastKnownBoneKg,
                    dayVisceralFat = lastKnownVisceral,
                    dayVo2Max = rollingVo2Max,
                    daySingleRunVo2Max = daySingleRunVo2,
                    dayLthrBpm = rollingLthrBpm,
                    dayLtPaceSecKm = rollingLtPaceSecKm,
                    dayLtPowerW = rollingLtPowerW,
                    recentActivities = recentActivities,
                    computedAcuteLoad = sevenDayLoad,
                    computedChronicLoad = twentyEightDayLoad,
                    loadFocusLowAerobic = lowAeroLoad,
                    loadFocusHighAerobic = highAeroLoad,
                    loadFocusAnaerobic = anaeroLoad,
                    fallbackRhr = lastKnownRhr,
                    fallbackHrvNightly = lastKnownHrvNightly,
                    fallbackHrvWeekly = lastKnownHrvWeekly,
                )
                lastKnownRhr = summary.restingHeartRate
                lastKnownHrvNightly = summary.hrvNightlyAvg
                lastKnownHrvWeekly = summary.hrvWeeklyAvg
                results.add(summary)
            }

            results.reversed()
        }
    }

    /**
     * Garmin / Firstbeat 10-day rolling Acute Load kernel:
     * Full weight (1.0) for the first 48 hours after an activity, then linear
     * decay to 0.0 at exactly 10 days elapsed.
     */
    private fun computeGarminAcuteLoad10Day(
        activities: List<GarminActivity>,
        refDateTime: LocalDateTime,
    ): Int {
        var total = 0.0
        for (act in activities) {
            if (act.trainingLoad <= 0) continue
            val actDt = runCatching {
                LocalDateTime.parse(act.startTimeLocal.replace(" ", "T"))
            }.getOrElse {
                runCatching { LocalDate.parse(act.date).atTime(12, 0) }.getOrNull() ?: continue
            }
            if (actDt.isAfter(refDateTime)) continue
            val ageDays = ChronoUnit.MINUTES.between(actDt, refDateTime) / (60.0 * 24.0)
            if (ageDays < 0.0 || ageDays >= 10.0) continue
            val weight = if (ageDays <= 2.0) {
                1.0
            } else {
                ((10.0 - ageDays) / 8.0).coerceIn(0.0, 1.0)
            }
            total += act.trainingLoad * weight
        }
        return total.roundToInt()
    }

    /**
     * Recalculates EWMA 7-day Acute Load, 28-day Chronic Load, ACWR, 4-Week Load Focus,
     * and Firstbeat Recovery Time / Training Readiness across the health history
     * using the full set of local activities.
     */
    fun recalculateHistoricalLoadAndRecovery(
        healthHistory: List<DailyHealthSummary>,
        allActivities: List<GarminActivity>,
    ): List<DailyHealthSummary> {
        if (healthHistory.isEmpty()) return emptyList()
        val actsByDate = allActivities.groupBy { it.date }
        val oldestTarget = runCatching { LocalDate.parse(healthHistory.last().date) }.getOrDefault(LocalDate.now().minusDays(90))
        val today = LocalDate.now()
        val simStartDate = oldestTarget.minusDays(45)

        var rollingAcuteLoad = 0f
        var rollingChronicLoad = 0f
        val dailyAcuteLoadMap = mutableMapOf<String, Int>()
        val dailyChronicLoadMap = mutableMapOf<String, Int>()

        val acuteDecay = 0.85f             // Matches Garmin observed 2-day decay (202 -> 143)
        val chronicDecay = 27.0f / 28.0f   // ~0.9643f
        val chronicScale = 7.0f / 28.0f    // 0.25f

        var simDate = simStartDate
        while (!simDate.isAfter(today)) {
            val dStr = simDate.toString()
            val dayActs = actsByDate[dStr].orEmpty()
            val dayLoad = dayActs.sumOf { it.trainingLoad }

            rollingAcuteLoad = (rollingAcuteLoad * acuteDecay) + dayLoad
            rollingChronicLoad = (rollingChronicLoad * chronicDecay) + (dayLoad * chronicScale)

            dailyAcuteLoadMap[dStr] = rollingAcuteLoad.roundToInt()
            dailyChronicLoadMap[dStr] = maxOf(rollingChronicLoad.roundToInt(), 50)
            simDate = simDate.plusDays(1)
        }

        val healthByDate = healthHistory.associateBy { it.date }
        val latestHealth = healthHistory.maxByOrNull { it.date }
        val latestRhr = latestHealth?.restingHeartRate?.takeIf { it in 32..95 } ?: 45
        val latestMaxHr = latestHealth?.maxHrConfigured?.takeIf { it in 140..220 } ?: 187
        val latestLthr = latestHealth?.lactateThresholdHr?.takeIf { it in 120..205 } ?: 166

        // Chronological VO2Max & Lactate Threshold calculation across ALL local activities
        val sortedActsByDate = allActivities.groupBy { it.date }
        val earliestActDate = allActivities.mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }.minOrNull()
        val earliestHealthDate = healthHistory.mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }.minOrNull()
        val vo2StartDate = listOfNotNull(earliestActDate, earliestHealthDate).minOrNull() ?: today

        var rollingVo2 = 0f
        var rollingLtPace = 0
        var rollingLtPower = 0
        val dailyVo2Map = mutableMapOf<String, Float>()
        val dailySingleRunVo2Map = mutableMapOf<String, Float>()
        val dailyLtPaceMap = mutableMapOf<String, Int>()
        val dailyLtPowerMap = mutableMapOf<String, Int>()

        var vDate = vo2StartDate
        while (!vDate.isAfter(today)) {
            val dStr = vDate.toString()
            val runsOnDay = sortedActsByDate[dStr].orEmpty().filter {
                it.sportType.contains("RUN") && it.distanceMeters >= 3000f && it.avgHeartRate >= 125
            }
            var daySingleRun = 0f
            val dayRhr = healthByDate[dStr]?.restingHeartRate?.takeIf { it in 32..95 } ?: latestRhr
            val dayMaxHr = healthByDate[dStr]?.maxHrConfigured?.takeIf { it in 140..220 } ?: latestMaxHr
            val dayLthr = healthByDate[dStr]?.lactateThresholdHr?.takeIf { it in 120..205 } ?: latestLthr
            val hrSpan = (dayMaxHr - dayRhr).coerceAtLeast(50).toFloat()
            val ltHrr = ((dayLthr - dayRhr) / hrSpan).coerceIn(0.75f, 0.92f)

            for (run in runsOnDay) {
                val runPhasePace = run.phaseSummaries.find { it.phaseLabel.contains("Laufen") }?.avgPaceSecPerKm ?: 0
                val effectiveSpeedMps = when {
                    runPhasePace in 180..450 -> 1000f / runPhasePace.toFloat()
                    run.movingDurationSeconds > 120 -> run.distanceMeters / run.movingDurationSeconds.toFloat()
                    else -> run.avgSpeedKmh / 3.6f
                }
                if (effectiveSpeedMps !in 1.8f..6.0f) continue
                val avgGrade = (run.elevationGainMeters.toFloat() / run.distanceMeters.coerceAtLeast(1000f)).coerceIn(0f, 0.08f)
                val hrr = ((run.avgHeartRate - dayRhr).toFloat() / hrSpan).coerceIn(0.55f, 0.96f)

                val runVo2Max = if (run.vo2MaxValue in 25f..80f) {
                    ((run.vo2MaxValue * 10f).roundToInt() / 10f)
                } else {
                    val vMetersPerMin = effectiveSpeedMps * 60f
                    val vo2Submax = (0.192f * vMetersPerMin) + (0.75f * vMetersPerMin * avgGrade) + 3.5f
                    ((((vo2Submax - 3.5f) / hrr) + 3.5f).coerceIn(25f, 80f) * 10f).roundToInt() / 10f
                }
                daySingleRun = runVo2Max

                rollingVo2 = if (rollingVo2 <= 0f) {
                    runVo2Max
                } else {
                    val rawNext = rollingVo2 * 0.78f + runVo2Max * 0.22f
                    val step = (rawNext - rollingVo2).coerceIn(-1.0f, 1.0f)
                    (((rollingVo2 + step).coerceIn(25f, 80f)) * 10f).roundToInt() / 10f
                }

                val gapSpeedMps = effectiveSpeedMps * (1f + avgGrade * 3.3f)
                val ltSpd = (gapSpeedMps * (ltHrr / hrr)).coerceIn(2.4f, 5.2f)
                val estLtPace = (1000f / ltSpd).roundToInt().coerceIn(200, 420)
                rollingLtPace = if (rollingLtPace <= 0) estLtPace else (rollingLtPace * 0.80f + estLtPace * 0.20f).roundToInt()

                if (run.avgPowerWatts > 150) {
                    val estLtPower = (run.avgPowerWatts * (ltHrr / hrr)).roundToInt().coerceIn(180, 600)
                    rollingLtPower = if (rollingLtPower <= 0) estLtPower else (rollingLtPower * 0.80f + estLtPower * 0.20f).roundToInt()
                }
            }
            dailyVo2Map[dStr] = rollingVo2
            dailySingleRunVo2Map[dStr] = daySingleRun
            dailyLtPaceMap[dStr] = rollingLtPace
            dailyLtPowerMap[dStr] = rollingLtPower
            vDate = vDate.plusDays(1)
        }

        return healthHistory.map { s ->
            val dateObj = runCatching { LocalDate.parse(s.date) }.getOrDefault(today)
            val isToday = (dateObj == today)

            val d28 = allActivities.filter { act ->
                runCatching {
                    val d = LocalDate.parse(act.date)
                    val daysAgo = ChronoUnit.DAYS.between(d, dateObj)
                    daysAgo in 0..27
                }.getOrDefault(false)
            }
            val d42 = allActivities.filter { act ->
                runCatching {
                    val d = LocalDate.parse(act.date)
                    val daysAgo = ChronoUnit.DAYS.between(d, dateObj)
                    daysAgo in 0..41
                }.getOrDefault(false)
            }

            var lowAero = 0
            var highAero = 0
            var anaero = 0
            for (act in d28) {
                val z1 = act.hrZoneMinutes.getOrElse(0) { 0 }
                val z2 = act.hrZoneMinutes.getOrElse(1) { 0 }
                val z3 = act.hrZoneMinutes.getOrElse(2) { 0 }
                val z4 = act.hrZoneMinutes.getOrElse(3) { 0 }
                val z5 = act.hrZoneMinutes.getOrElse(4) { 0 }
                val totalZ = z1 + z2 + z3 + z4 + z5

                val anaeroShare = if (act.anaerobicTrainingEffect >= 0.4f) {
                    val teSum = (act.aerobicTrainingEffect + act.anaerobicTrainingEffect).coerceAtLeast(1f)
                    val ratio = act.anaerobicTrainingEffect / teSum
                    (ratio * ratio * 0.72f).coerceIn(0.01f, 0.45f)
                } else 0f
                val actAnaero = (act.trainingLoad * anaeroShare).roundToInt()
                val remAeroLoad = (act.trainingLoad - actAnaero).coerceAtLeast(0)

                anaero += actAnaero
                if (totalZ > 0) {
                    val lowMinutes = z1 + z2 + (z3 * 0.20f)
                    val highMinutes = (z3 * 0.80f) + z4 + z5
                    val highShare = (highMinutes / (lowMinutes + highMinutes).coerceAtLeast(1f)).coerceIn(0f, 1f)
                    highAero += (remAeroLoad * highShare).roundToInt()
                    lowAero += (remAeroLoad * (1f - highShare)).roundToInt()
                } else {
                    if (act.aerobicTrainingEffect >= 3.2f) {
                        highAero += (remAeroLoad * 0.65f).roundToInt()
                        lowAero += (remAeroLoad * 0.35f).roundToInt()
                    } else {
                        lowAero += remAeroLoad
                    }
                }
            }

            // Real multi-day sleep & stress history from actual Garmin daily summaries
            val effSleep = if (s.sleepScore > 0) s.sleepScore else 75
            val priorSleepScores = (1..5).mapNotNull { delta ->
                healthByDate[dateObj.minusDays(delta.toLong()).toString()]?.sleepScore?.takeIf { it > 0 }
            }
            val sleepHistAvg = if (priorSleepScores.isNotEmpty()) priorSleepScores.average() else effSleep.toDouble()
            val sleepHistFactorPct = (sleepHistAvg * 0.70 + effSleep * 0.30).roundToInt().coerceIn(30, 98)

            val recentStressVals = (0..2).mapNotNull { delta ->
                healthByDate[dateObj.minusDays(delta.toLong()).toString()]?.stressAvg?.takeIf { it > 0 }
            }
            val avgRecentStress = if (recentStressVals.isNotEmpty()) recentStressVals.average() else s.stressAvg.toDouble()
            val avgStressInt = avgRecentStress.roundToInt().coerceIn(0, 100)
            val stressHistFactorPct = when {
                avgStressInt <= 25 -> (96 - ((avgStressInt - 12).coerceAtLeast(0) * 0.8f)).roundToInt().coerceIn(85, 96)
                avgStressInt <= 40 -> (84 - ((avgStressInt - 25) * 1.3f)).roundToInt().coerceIn(64, 84)
                avgStressInt <= 60 -> (63 - ((avgStressInt - 40) * 1.2f)).roundToInt().coerceIn(38, 63)
                else -> (37 - ((avgStressInt - 60) * 0.6f)).roundToInt().coerceIn(15, 37)
            }

            // Real 7-day HRV status & weekly average
            val hrvStatusUpper = s.hrvStatus.uppercase()
            val hrvRef = if (s.hrvWeeklyAvg > 0) s.hrvWeeklyAvg else s.hrvNightlyAvg
            val balLow = s.hrvBaselineBalancedLow
            val balUpper = s.hrvBaselineBalancedUpper
            val hrvFactorPct = when {
                hrvStatusUpper == "LOW" || hrvStatusUpper == "POOR" ->
                    (((hrvRef - (balLow - 12)).coerceIn(0, 12) * 1.5f) + 10f).roundToInt().coerceIn(10, 28)
                hrvStatusUpper == "UNBALANCED" ->
                    (44 - (balLow - hrvRef).coerceAtLeast(0) * 3).coerceIn(28, 46)
                hrvRef >= balLow ->
                    (72 + ((hrvRef - balLow).toFloat() / (balUpper - balLow).coerceAtLeast(1) * 26f).roundToInt()).coerceIn(72, 98)
                hrvRef > 0 -> {
                    val deficit = (balLow - hrvRef).coerceAtLeast(1)
                    (48 - (deficit * 3)).coerceIn(25, 48)
                }
                else -> 75
            }

            // Realistic Firstbeat Recovery Time with HRV/sleep/stress recovery-rate modulation
            var decayRate = when {
                hrvStatusUpper == "LOW" || hrvStatusUpper == "POOR" -> 0.85f
                hrvStatusUpper == "UNBALANCED" -> 0.95f
                else -> 1.0f
            }
            if (avgRecentStress >= 45.0) {
                decayRate *= 0.88f
            } else if (effSleep >= 80 && avgRecentStress <= 25.0) {
                decayRate *= 1.06f
            }
            if (sleepHistAvg in 1.0..60.0) {
                decayRate *= 0.92f
            }

            var maxRemainingRecovery = 0f
            for (act in allActivities) {
                val actDate = runCatching { LocalDate.parse(act.date) }.getOrNull() ?: continue
                if (actDate.isAfter(dateObj)) continue
                val daysAgo = ChronoUnit.DAYS.between(actDate, dateObj)
                if (daysAgo !in 0..5) continue

                val initialHours: Float = if (act.recoveryTimeMinutes > 0) {
                    act.recoveryTimeMinutes / 60f
                } else {
                    when {
                        act.aerobicTrainingEffect >= 5.0f || act.trainingLoad >= 250 -> 96f
                        act.aerobicTrainingEffect >= 4.5f || act.trainingLoad >= 200 -> 80f
                        act.aerobicTrainingEffect >= 4.0f || act.trainingLoad >= 145 -> 60f
                        act.aerobicTrainingEffect >= 3.0f || act.trainingLoad >= 100 -> 36f
                        act.aerobicTrainingEffect >= 2.0f || act.trainingLoad >= 50 -> 20f
                        else -> (act.trainingLoad * 0.18f).coerceAtMost(12f)
                    }
                }

                val actEndDateTime = runCatching {
                    LocalDateTime.parse(act.startTimeLocal.replace(" ", "T"))
                        .plusSeconds(act.durationSeconds.toLong().coerceAtLeast(0L))
                }.getOrNull()

                val elapsedHours = when {
                    actEndDateTime != null && isToday -> {
                        val hrs = ChronoUnit.MINUTES.between(actEndDateTime, LocalDateTime.now()) / 60f
                        hrs.coerceAtLeast(0f)
                    }
                    actEndDateTime != null -> {
                        val hrs = ChronoUnit.MINUTES.between(actEndDateTime, dateObj.atTime(12, 0)) / 60f
                        hrs.coerceAtLeast(0f)
                    }
                    daysAgo == 0L -> 4f
                    daysAgo == 1L -> 23f
                    daysAgo == 2L -> 47f
                    daysAgo == 3L -> 71f
                    daysAgo == 4L -> 95f
                    else -> 119f
                }

                val rem = (initialHours - (elapsedHours * decayRate)).coerceAtLeast(0f)
                if (rem > maxRemainingRecovery) maxRemainingRecovery = rem
            }

            val recoveryHours = maxRemainingRecovery.roundToInt().coerceIn(0, 96)
            val computedChronicLoad = dailyChronicLoadMap[s.date] ?: 160

            val recoveryFactorPct = when {
                recoveryHours >= 60 -> ((72 - recoveryHours).coerceAtLeast(0) * 0.4f).roundToInt().coerceIn(0, 5)
                recoveryHours >= 48 -> (5 + (60 - recoveryHours) * 0.8f).roundToInt().coerceIn(5, 15)
                recoveryHours >= 36 -> (16 + (48 - recoveryHours) * 1.5f).roundToInt().coerceIn(16, 35)
                recoveryHours >= 24 -> (36 + (36 - recoveryHours) * 1.8f).roundToInt().coerceIn(36, 58)
                recoveryHours >= 12 -> (59 + (24 - recoveryHours) * 2.0f).roundToInt().coerceIn(59, 83)
                recoveryHours > 0 -> (84 + (12 - recoveryHours) * 1.3f).roundToInt().coerceIn(84, 99)
                else -> 100
            }

            // Garmin / Firstbeat 10-day rolling acute load kernel (flat 2d, linear decay to 0 at 10d)
            val refDateTime = if (isToday) LocalDateTime.now() else dateObj.atTime(12, 0)
            val finalAcute = computeGarminAcuteLoad10Day(allActivities, refDateTime)

            val chronicWeeklyAvg = ((d42.sumOf { it.trainingLoad } / 6f) * 1.05f).roundToInt()
            val minChronicFloor = if (d42.isNotEmpty()) 160 else 80
            val finalChronic = maxOf(chronicWeeklyAvg, computedChronicLoad, minChronicFloor)

            val acwr = if (finalChronic > 0) finalAcute.toFloat() / finalChronic.toFloat() else 1.0f
            val acuteLoadFactorPct = when {
                acwr > 1.8f -> 25
                acwr > 1.5f -> 55
                acwr in 0.8f..1.5f -> 90
                else -> 80
            }

            // Calibrated Firstbeat-style Training Readiness Score with non-linear Recovery Time ceiling
            val finalReadiness = computeFirstbeatReadiness(
                recoveryHours = recoveryHours,
                recoveryFactorPct = recoveryFactorPct,
                hrvFactorPct = hrvFactorPct,
                effSleep = effSleep,
                acuteLoadFactorPct = acuteLoadFactorPct,
                sleepHistFactorPct = sleepHistFactorPct,
                stressHistFactorPct = stressHistFactorPct,
                hrvStatusUpper = hrvStatusUpper,
            )

            val finalVo2 = dailyVo2Map[s.date] ?: 0f
            val finalSingleRunVo2 = dailySingleRunVo2Map[s.date] ?: 0f
            val finalLtPace = dailyLtPaceMap[s.date] ?: 0
            val finalLtPower = dailyLtPowerMap[s.date] ?: 0

            val isLegacyFakeHrv = s.hrvIntranightValues.size == 32 &&
                s.hrvIntranightTimes.getOrNull(1)?.endsWith(":15") == true &&
                s.hrvIntranightTimes.getOrNull(2)?.endsWith(":30") == true &&
                s.hrvIntranightTimes.getOrNull(3)?.endsWith(":45") == true

            if (isToday) {
                android.util.Log.d(
                    "GarminReadiness",
                    "recalc date=${s.date} finalReadiness=$finalReadiness recoveryHours=$recoveryHours acute=$finalAcute chronic=$finalChronic acwr=${String.format(java.util.Locale.US, "%.2f", acwr)} hrvWeekly=${s.hrvWeeklyAvg} hrvStatus=${s.hrvStatus} sleepHist=$sleepHistFactorPct stressHist=$stressHistFactorPct"
                )
                android.util.Log.d(
                    "GarminVo2",
                    "todayVo2=$finalVo2 ltPace=$finalLtPace maxHr=${s.maxHrConfigured} rhr=${s.restingHeartRate}"
                )
            }

            s.copy(
                acuteLoad = finalAcute,
                chronicLoad = finalChronic,
                estimatedRecoveryHours = recoveryHours,
                loadFocusLowAerobic = lowAero,
                loadFocusHighAerobic = highAero,
                loadFocusAnaerobic = anaero,
                trainingReadinessScore = finalReadiness,
                readinessRecoveryFactorPct = recoveryFactorPct,
                readinessHrvFactorPct = hrvFactorPct,
                readinessAcuteLoadFactorPct = acuteLoadFactorPct,
                readinessSleepFactorPct = effSleep,
                readinessSleepHistoryFactorPct = sleepHistFactorPct,
                readinessStressHistoryFactorPct = stressHistFactorPct,
                vo2MaxRunning = finalVo2,
                singleRunVo2Max = finalSingleRunVo2,
                lactateThresholdPaceSecKm = finalLtPace,
                lactateThresholdPowerWatts = finalLtPower,
                hrvIntranightValues = if (isLegacyFakeHrv) emptyList() else s.hrvIntranightValues,
                hrvIntranightTimes = if (isLegacyFakeHrv) emptyList() else s.hrvIntranightTimes,
            )
        }
    }

    private fun fetchRealBiometrics(bearerToken: String, oldestStr: String, todayStr: String): RealBiometrics {
        val faObj = getJsonOrNull(bearerToken, "/fitnessage-service/fitnessage/v2/$todayStr")?.jsonObject
        val fitAge = ((faObj?.double("fitnessAge") ?: 0.0) * 10.0).roundToInt() / 10f
        val achAge = ((faObj?.double("achievableFitnessAge") ?: 0.0) * 10.0).roundToInt() / 10f
        val chronoAge = faObj?.int("chronologicalAge") ?: 0
        val compsObj = faObj?.get("components")?.jsonObject
        val bmiFromFa = ((compsObj?.get("bmi")?.jsonObject?.double("value") ?: 0.0) * 10.0).roundToInt() / 10f
        val fatFromFa = compsObj?.get("bodyFat")?.jsonObject?.double("value")
        val fatTargetFromFa = ((compsObj?.get("bodyFat")?.jsonObject?.double("targetValue") ?: 0.0) * 10.0).roundToInt() / 10f
        val vigDaysFromFa = ((compsObj?.get("vigorousDaysAvg")?.jsonObject?.double("value") ?: 0.0) * 10.0).roundToInt() / 10f
        val vigMinsFromFa = ((compsObj?.get("vigorousMinutesAvg")?.jsonObject?.double("value") ?: 0.0) * 10.0).roundToInt() / 10f
        val rhrFromFa = compsObj?.get("rhr")?.jsonObject?.int("value") ?: 0

        val hrzArr = getJsonOrNull(bearerToken, "/biometric-service/heartRateZones/v2") as? JsonArray
        hrzArr?.forEach { elem ->
            runCatching {
                val o = elem.jsonObject
                android.util.Log.d(
                    "GarminBiometrics",
                    "sport=${o.str("sport")} maxHr=${o.int("maxHeartRateUsed")} lthr=${o.int("lactateThresholdHeartRateUsed")} rhr=${o.int("restingHeartRateUsed")} zones=[${o.int("zone1Floor")},${o.int("zone2Floor")},${o.int("zone3Floor")},${o.int("zone4Floor")},${o.int("zone5Floor")}]"
                )
            }
        }
        val firstHrz = hrzArr?.firstOrNull {
            runCatching { it.jsonObject.str("sport")?.equals("RUNNING", ignoreCase = true) == true }.getOrDefault(false)
        }?.jsonObject ?: hrzArr?.firstOrNull()?.jsonObject
        val lthr = firstHrz?.int("lactateThresholdHeartRateUsed") ?: 0
        val maxHr = firstHrz?.int("maxHeartRateUsed") ?: 187
        val rhrUsed = firstHrz?.int("restingHeartRateUsed") ?: rhrFromFa
        val z1 = firstHrz?.int("zone1Floor") ?: 111
        val z2 = firstHrz?.int("zone2Floor") ?: 133
        val z3 = firstHrz?.int("zone3Floor") ?: 151
        val z4 = firstHrz?.int("zone4Floor") ?: 159
        val z5 = firstHrz?.int("zone5Floor") ?: 163

        // Fetch 60 extra days before oldestStr so we have the prior baseline weigh-in ready at the start of the 90-day window
        val extendedOldestStr = runCatching { LocalDate.parse(oldestStr).minusDays(60).toString() }.getOrDefault(oldestStr)
        val weightObj = getJsonOrNull(bearerToken, "/weight-service/weight/range/$extendedOldestStr/$todayStr")?.jsonObject
        val summaries = weightObj?.get("dailyWeightSummaries") as? JsonArray
        val weightMap = mutableMapOf<String, Float>()
        val snapshotMap = mutableMapOf<String, DailyWeightSnapshot>()
        var latestWeightG = 0.0
        var latestDeltaG = 0.0
        var latestBmi: Double? = null
        var latestFat: Double? = null
        var latestWater: Double? = null
        var latestMuscleG: Double? = null
        var latestBoneG: Double? = null
        var latestVisceral: Int? = null
        var latestPhysique: Int? = null

        summaries?.forEachIndexed { index, elem ->
            val wObj = elem.jsonObject
            val metricObj = wObj["latestWeight"]?.jsonObject ?: wObj["allWeightMetrics"]?.jsonArray?.firstOrNull()?.jsonObject
            // Note: Garmin's dailyWeightSummaries uses "summaryDate" on wObj and "calendarDate" inside latestWeight!
            val calDate = wObj.str("summaryDate") ?: metricObj?.str("calendarDate") ?: wObj.str("calendarDate")
            val wGrams = metricObj?.double("weight") ?: wObj.double("maxWeight")
            val deltaGrams = metricObj?.double("weightDelta") ?: wObj.double("weightDelta") ?: 0.0
            if (calDate != null && wGrams != null && wGrams > 10000.0) {
                val wKg = ((wGrams / 1000.0) * 10.0).roundToInt() / 10f
                val dKg = ((deltaGrams / 1000.0) * 10.0).roundToInt() / 10f
                weightMap[calDate] = wKg
                snapshotMap[calDate] = DailyWeightSnapshot(
                    date = calDate,
                    weightKg = wKg,
                    weightDeltaKg = dKg,
                    bmi = metricObj?.double("bmi")?.let { ((it * 10.0).roundToInt() / 10f) },
                    bodyFatPct = metricObj?.double("bodyFat")?.let { ((it * 10.0).roundToInt() / 10f) },
                    bodyWaterPct = metricObj?.double("bodyWater")?.let { ((it * 10.0).roundToInt() / 10f) },
                    muscleMassKg = metricObj?.double("muscleMass")?.let { (((it / 1000.0) * 10.0).roundToInt() / 10f) },
                    boneMassKg = metricObj?.double("boneMass")?.let { (((it / 1000.0) * 100.0).roundToInt() / 100f) },
                    visceralFatRating = metricObj?.int("visceralFat"),
                    physiqueRating = metricObj?.int("physiqueRating"),
                )
                if (index == 0) {
                    latestWeightG = wGrams
                    latestDeltaG = deltaGrams
                }
            }
            if (latestBmi == null) latestBmi = metricObj?.double("bmi")
            if (latestFat == null) latestFat = metricObj?.double("bodyFat")
            if (latestWater == null) latestWater = metricObj?.double("bodyWater")
            if (latestMuscleG == null) latestMuscleG = metricObj?.double("muscleMass")
            if (latestBoneG == null) latestBoneG = metricObj?.double("boneMass")
            if (latestVisceral == null) latestVisceral = metricObj?.int("visceralFat")
            if (latestPhysique == null) latestPhysique = metricObj?.int("physiqueRating")
        }

        val totalAvg = weightObj?.get("totalAverage")?.jsonObject
        val finalWeightKg = ((latestWeightG / 1000.0) * 10.0).roundToInt() / 10f
        val finalDeltaKg = ((latestDeltaG / 1000.0) * 10.0).roundToInt() / 10f
        val finalBmi = (((latestBmi ?: totalAvg?.double("bmi") ?: bmiFromFa.toDouble()) * 10.0).roundToInt() / 10f)
        val finalFat = (((latestFat ?: fatFromFa ?: totalAvg?.double("bodyFat") ?: 0.0) * 10.0).roundToInt() / 10f)
        val finalWater = (((latestWater ?: totalAvg?.double("bodyWater") ?: 0.0) * 10.0).roundToInt() / 10f)
        val finalMuscleKg = ((((latestMuscleG ?: totalAvg?.double("muscleMass") ?: 0.0) / 1000.0) * 10.0).roundToInt() / 10f)
        val finalBoneKg = ((((latestBoneG ?: totalAvg?.double("boneMass") ?: 0.0) / 1000.0) * 100.0).roundToInt() / 100f)
        val finalVisceral = latestVisceral ?: totalAvg?.int("visceralFat") ?: 0
        val finalPhysique = latestPhysique ?: totalAvg?.int("physiqueRating") ?: 0

        return RealBiometrics(
            fitnessAge = fitAge,
            achievableFitnessAge = achAge,
            chronologicalAge = chronoAge,
            bodyFatTarget = fatTargetFromFa,
            vigorousDaysAvg = vigDaysFromFa,
            vigorousMinutesAvg = vigMinsFromFa,
            bmi = finalBmi,
            lactateThresholdHr = lthr,
            maxHrConfigured = maxHr,
            defaultRestingHr = rhrUsed,
            hrZoneFloors = listOf(z1, z2, z3, z4, z5),
            weightKg = finalWeightKg,
            weightDeltaKg = finalDeltaKg,
            bodyFatPct = finalFat,
            bodyWaterPct = finalWater,
            muscleMassKg = finalMuscleKg,
            boneMassKg = finalBoneKg,
            visceralFatRating = finalVisceral,
            physiqueRating = finalPhysique,
            weightByDate = weightMap,
            weightSnapshotsByDate = snapshotMap,
        )
    }

    /**
     * Fetches recent activities and enriches them with full time-series metrics,
     * real 1-km splits from activityDetailMetrics, and GPS polylines.
     */
    suspend fun fetchRecentActivities(
        bearerToken: String,
        limit: Int = 60,
        restingHr: Int = 45,
        maxHr: Int = 187,
    ): Result<List<GarminActivity>> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = executeGet(
                bearerToken,
                "/activitylist-service/activities/search/activities?start=0&limit=$limit"
            )
            val array = json.parseToJsonElement(raw).jsonArray
            array.mapIndexedNotNull { idx, elem ->
                runCatching {
                    val obj = elem.jsonObject
                    val actId = obj.long("activityId") ?: 0L
                    val typeKey = obj["activityType"]?.jsonObject?.str("typeKey")?.uppercase() ?: ""
                    val isCycling = typeKey.contains("CYCL") || typeKey.contains("BIK")
                    val enrichment = if (idx < 10 && actId > 0L) {
                        fetchActivityDetailsAndTimeSeries(bearerToken, actId, isCycling = isCycling)
                    } else {
                        ActivityDetailsEnrichment()
                    }
                    mapToGarminActivity(obj, enrichment, restingHr = restingHr, maxHrConfigured = maxHr)
                }.getOrNull()
            }
        }
    }

    /**
     * Recomputes Polar Running Index and Google Cardio Load for stored activities
     * using live resting and maximum heart rate values.
     */
    fun recalculateActivityMetrics(
        activities: List<GarminActivity>,
        restingHr: Int,
        maxHr: Int,
    ): List<GarminActivity> {
        val safeRhr = restingHr.takeIf { it in 32..95 } ?: 45
        val safeMax = maxHr.takeIf { it in 140..220 } ?: 187
        val hrSpan = (safeMax - safeRhr).coerceAtLeast(50).toFloat()
        return activities.map { act ->
            val runPhasePace = act.phaseSummaries.find { it.phaseLabel.contains("Laufen") }?.avgPaceSecPerKm ?: 0
            val effRunSpeedMps = when {
                runPhasePace in 175..460 -> 1000f / runPhasePace.toFloat()
                act.movingDurationSeconds > 120 && act.distanceMeters > 1000f -> act.distanceMeters / act.movingDurationSeconds.toFloat()
                else -> act.avgSpeedKmh / 3.6f
            }
            val (polarRi, polarRating) = computePolarRunningIndex(
                sportType = act.sportType,
                durationSec = act.durationSeconds,
                effRunSpeedMps = effRunSpeedMps,
                avgHr = act.avgHeartRate,
                elevationGain = act.elevationGainMeters,
                distanceMeters = act.distanceMeters,
                restingHr = safeRhr,
                hrSpan = hrSpan,
            )
            act.copy(
                cardioLoadGoogle = computeGoogleCardioLoad(
                    durationSeconds = act.durationSeconds,
                    avgHeartRate = act.avgHeartRate,
                    sportType = act.sportType,
                    restingHeartRate = safeRhr,
                    maxHeartRate = safeMax,
                ),
                polarRunningIndex = polarRi,
                polarRunningRating = polarRating,
            )
        }
    }

    private fun computePolarRunningIndex(
        sportType: String,
        durationSec: Int,
        effRunSpeedMps: Float,
        avgHr: Int,
        elevationGain: Int,
        distanceMeters: Float,
        restingHr: Int,
        hrSpan: Float,
    ): Pair<Int, String> {
        return if (sportType.contains("RUN") && durationSec >= 600 && effRunSpeedMps >= 1.65f && avgHr >= 115) {
            val grade = (elevationGain.toFloat() / distanceMeters.coerceAtLeast(1000f)).coerceIn(0f, 0.08f)
            val vEffMetersMin = effRunSpeedMps * 60f * (1f + grade * 4.5f)
            val hrr = ((avgHr - restingHr).toFloat() / hrSpan).coerceIn(0.52f, 0.96f)
            val ri = (((0.198f * vEffMetersMin + 3.5f) / Math.pow(hrr.toDouble(), 0.93).toFloat()) + 1.8f)
                .roundToInt()
                .coerceIn(34, 78)
            val ratingLabel = when {
                ri >= 65 -> "Elite"
                ri >= 59 -> "Ausgezeichnet"
                ri >= 54 -> "Sehr gut"
                ri >= 49 -> "Gut"
                ri >= 44 -> "Befriedigend"
                ri >= 38 -> "Moderat"
                else -> "Niedrig"
            }
            ri to ratingLabel
        } else {
            0 to ""
        }
    }

    /**
     * Downloads the zipped .FIT file from /download-service/files/activity/{activityId}
     * (the Personal API returns HTTP 404 for /activity-service/activity/{id}/details)
     * and parses GPS track, real 1-km splits, and time-series sensor metrics.
     * Falls back to the legacy JSON /details endpoint if FIT download returns nothing.
     */
    suspend fun fetchActivityDetailsAndTimeSeries(
        bearerToken: String,
        activityId: Long,
        isCycling: Boolean = false,
    ): ActivityDetailsEnrichment = withContext(Dispatchers.IO) {
        val fitResult = runCatching {
            val bytes = executeGetBytes(bearerToken, "/download-service/files/activity/$activityId")
            FitActivityParser.parseFitOrZip(bytes, isCycling = isCycling)
        }.onFailure { err ->
            android.util.Log.w("GarminFitFetch", "FIT download failed for $activityId: ${err.message}")
        }.getOrNull()

        if (fitResult != null && (
                fitResult.gpsTrack.isNotEmpty() ||
                    fitResult.splits.isNotEmpty() ||
                    fitResult.timeSeries.heartRateBpm.isNotEmpty()
                )
        ) {
            android.util.Log.d(
                "GarminFitFetch",
                "Parsed FIT for $activityId: gps=${fitResult.gpsTrack.size} splits=${fitResult.splits.size} hr=${fitResult.timeSeries.heartRateBpm.size}"
            )
            return@withContext fitResult
        }

        runCatching {
            val detObj = getJsonOrNull(bearerToken, "/activity-service/activity/$activityId/details")?.jsonObject
                ?: return@runCatching ActivityDetailsEnrichment()

            val descriptors = detObj["metricDescriptors"] as? JsonArray
            val metricRows = detObj["activityDetailMetrics"] as? JsonArray

            val indexByKey = mutableMapOf<String, Int>()
            descriptors?.forEach { descElem ->
                val dObj = descElem.jsonObject
                val key = dObj.str("key")
                val idx = dObj.int("metricsIndex")
                if (key != null && idx != null) {
                    indexByKey[key] = idx
                }
            }

            if (metricRows == null || metricRows.isEmpty() || indexByKey.isEmpty()) {
                val fallbackGps = parseGpsPolyline(detObj)
                return@runCatching ActivityDetailsEnrichment(gpsTrack = fallbackGps)
            }

            val idxLat = indexByKey["directLatitude"]
            val idxLon = indexByKey["directLongitude"]
            val idxDist = indexByKey["sumDistance"]
            val idxDur = indexByKey["sumMovingDuration"] ?: indexByKey["sumDuration"]
            val idxElev = indexByKey["directElevation"]
            val idxHr = indexByKey["directHeartRate"]
            val idxSpeed = indexByKey["directSpeed"]
            val idxPower = indexByKey["directPower"]
            val idxAccPower = indexByKey["sumAccumulatedPower"]
            val idxCadence = indexByKey["directDoubleCadence"] ?: indexByKey["directRunCadence"] ?: indexByKey["directBikeCadence"]
            val idxGct = indexByKey["directGroundContactTime"]
            val idxGctBal = indexByKey["directGroundContactBalanceLeft"]
            val idxVertOsc = indexByKey["directVerticalOscillation"]
            val idxVertRatio = indexByKey["directVerticalRatio"]
            val idxStride = indexByKey["directStrideLength"]
            val idxResp = indexByKey["directRespirationRate"]
            val idxStamAvail = indexByKey["directAvailableStamina"]
            val idxStamPot = indexByKey["directPotentialStamina"]

            fun JsonArray.valAt(idx: Int?): Float? {
                if (idx == null || idx !in 0 until size) return null
                return this[idx].jsonPrimitive.floatOrNull
            }

            fun JsonArray.doubleAt(idx: Int?): Double? {
                if (idx == null || idx !in 0 until size) return null
                return this[idx].jsonPrimitive.doubleOrNull
            }

            // A) Compute 100% real 1-km splits across ALL rows
            val realSplits = mutableListOf<ActivitySplit>()
            var nextKmTarget = 1000f
            var prevSplitDur = 0f
            var prevSplitDist = 0f
            var prevSplitAccPow = 0f
            var prevSplitElev: Float? = null
            var prevRowElev: Float? = null
            var splitElevGain = 0f
            var splitElevLoss = 0f
            var lastDist = 0f
            var lastDur = 0f
            var lastAccPow = 0f
            var lastElev: Float? = null

            var hrSum = 0.0
            var hrCount = 0
            var hrMaxInSplit = 0
            var powSum = 0.0
            var powCount = 0
            var cadSum = 0.0
            var cadCount = 0
            var gctSum = 0.0
            var gctCount = 0
            var splitNum = 1

            for (rowIdx in metricRows.indices) {
                val arr = metricRows[rowIdx].jsonObject["metrics"] as? JsonArray ?: continue
                val dist = arr.valAt(idxDist)
                val dur = arr.valAt(idxDur)
                val elev = arr.valAt(idxElev)
                val hr = arr.valAt(idxHr)
                val spd = arr.valAt(idxSpeed) ?: 0f
                val pow = arr.valAt(idxPower)
                val accPow = arr.valAt(idxAccPower)
                val cadRaw = arr.valAt(idxCadence)
                val gct = arr.valAt(idxGct)

                if (prevSplitElev == null && elev != null) prevSplitElev = elev
                if (elev != null) {
                    val prevElev = prevRowElev
                    if (prevElev != null) {
                        val diff = elev - prevElev
                        if (diff > 0f) splitElevGain += diff else if (diff < 0f) splitElevLoss += -diff
                    }
                    prevRowElev = elev
                    lastElev = elev
                }
                if (dist != null) lastDist = dist
                if (dur != null) lastDur = dur
                if (accPow != null) lastAccPow = accPow

                if (hr != null && hr > 30f) {
                    hrSum += hr
                    hrCount++
                    if (hr.roundToInt() > hrMaxInSplit) hrMaxInSplit = hr.roundToInt()
                }
                if (pow != null && pow > 0f) {
                    powSum += pow
                    powCount++
                }
                if (spd >= 1.8f && cadRaw != null && cadRaw > 50f) {
                    val spm = if (idxCadence == indexByKey["directRunCadence"] && cadRaw < 115f) cadRaw * 2f else cadRaw
                    cadSum += spm
                    cadCount++
                }
                if (spd >= 1.8f && gct != null && gct in 150f..380f) {
                    gctSum += gct
                    gctCount++
                }

                if (dist != null && dur != null && dist >= nextKmTarget) {
                    val splitDist = (dist - prevSplitDist).coerceAtLeast(100f)
                    val splitDurSec = (dur - prevSplitDur).roundToInt().coerceAtLeast(1)
                    val paceSecKm = (splitDurSec / (splitDist / 1000f)).roundToInt()
                    val startElev = prevSplitElev
                    val elevDelta = if (elev != null && startElev != null) (elev - startElev).roundToInt() else 0

                    val avgPowFromAcc = if (accPow != null && accPow > prevSplitAccPow) {
                        ((accPow - prevSplitAccPow) / splitDurSec).roundToInt()
                    } else 0
                    val finalAvgPow = if (powCount > 0) (powSum / powCount).roundToInt() else avgPowFromAcc

                    realSplits.add(
                        ActivitySplit(
                            splitNumber = splitNum,
                            distanceMeters = 1000f,
                            durationSeconds = splitDurSec,
                            avgHeartRate = if (hrCount > 0) (hrSum / hrCount).roundToInt() else 0,
                            maxHeartRate = hrMaxInSplit,
                            avgPaceSecPerKm = paceSecKm,
                            elevationDeltaMeters = elevDelta,
                            elevationGainMeters = splitElevGain.roundToInt(),
                            elevationLossMeters = splitElevLoss.roundToInt(),
                            avgPowerWatts = finalAvgPow,
                            avgCadenceSpm = if (cadCount > 0) (cadSum / cadCount).roundToInt() else 0,
                            avgGroundContactTimeMs = if (gctCount > 0) (gctSum / gctCount).roundToInt() else 0,
                        )
                    )
                    nextKmTarget += 1000f
                    prevSplitDur = dur
                    prevSplitDist = dist
                    if (accPow != null) prevSplitAccPow = accPow
                    prevSplitElev = elev
                    splitElevGain = 0f
                    splitElevLoss = 0f
                    hrSum = 0.0; hrCount = 0; hrMaxInSplit = 0
                    powSum = 0.0; powCount = 0
                    cadSum = 0.0; cadCount = 0
                    gctSum = 0.0; gctCount = 0
                    splitNum++
                }
            }

            // Add final residual split if >= 120 meters
            val remDist = lastDist - prevSplitDist
            val remDur = (lastDur - prevSplitDur).roundToInt()
            if (remDist >= 120f && remDur >= 15) {
                val paceSecKm = (remDur / (remDist / 1000f)).roundToInt()
                val curLastElev = lastElev
                val startElev = prevSplitElev
                val elevDelta = if (curLastElev != null && startElev != null) (curLastElev - startElev).roundToInt() else 0
                val avgPowFromAcc = if (lastAccPow > prevSplitAccPow) {
                    ((lastAccPow - prevSplitAccPow) / remDur).roundToInt()
                } else 0
                val finalAvgPow = if (powCount > 0) (powSum / powCount).roundToInt() else avgPowFromAcc

                realSplits.add(
                    ActivitySplit(
                        splitNumber = splitNum,
                        distanceMeters = remDist,
                        durationSeconds = remDur,
                        avgHeartRate = if (hrCount > 0) (hrSum / hrCount).roundToInt() else 0,
                        maxHeartRate = hrMaxInSplit,
                        avgPaceSecPerKm = paceSecKm,
                        elevationDeltaMeters = elevDelta,
                        elevationGainMeters = splitElevGain.roundToInt(),
                        elevationLossMeters = splitElevLoss.roundToInt(),
                        avgPowerWatts = finalAvgPow,
                        avgCadenceSpm = if (cadCount > 0) (cadSum / cadCount).roundToInt() else 0,
                        avgGroundContactTimeMs = if (gctCount > 0) (gctSum / gctCount).roundToInt() else 0,
                    )
                )
            }

            // B) Build enriched GPS points with per-point sensor values + Downsampled Time Series
            val step = (metricRows.size / 110).coerceAtLeast(1)
            val distLabels = mutableListOf<String>()
            val elevations = mutableListOf<Float>()
            val heartRates = mutableListOf<Float>()
            val paces = mutableListOf<Float>()
            val powers = mutableListOf<Float>()
            val cadences = mutableListOf<Float>()
            val gctList = mutableListOf<Float>()
            val gctBalList = mutableListOf<Float>()
            val vertOscList = mutableListOf<Float>()
            val vertRatioList = mutableListOf<Float>()
            val strideList = mutableListOf<Float>()
            val respList = mutableListOf<Float>()
            val staminaAvailList = mutableListOf<Float>()
            val staminaPotList = mutableListOf<Float>()

            data class RawTrackSample(
                val lat: Double,
                val lon: Double,
                val paceSecKm: Float,
                val hr: Float,
                val elev: Float,
                val brpm: Float,
                val gct: Float,
                val gctBal: Float,
                val cad: Float,
                val pow: Float,
                val stam: Float,
            )
            val rawSamples = mutableListOf<RawTrackSample>()
            var lastValidHr = 145f
            var lastValidPace = 300f
            var lastValidElev = 220f
            var lastValidBrpm = 32f
            var lastValidGct = 284f
            var lastValidBal = 50.0f
            var lastValidCad = 164f
            var lastValidPow = 420f
            var lastValidStam = 80f

            for (rowIdx in metricRows.indices step step) {
                val arr = metricRows[rowIdx].jsonObject["metrics"] as? JsonArray ?: continue

                val distMeters = arr.valAt(idxDist)
                val durSec = arr.valAt(idxDur)
                val label = when {
                    distMeters != null && distMeters > 0f -> String.format("%.1f km", distMeters / 1000f)
                    durSec != null -> "${(durSec / 60f).roundToInt()}m"
                    else -> "#${rowIdx + 1}"
                }
                distLabels.add(label)

                val spd = arr.valAt(idxSpeed) ?: 0f
                val isRunning = spd >= 1.85f

                arr.valAt(idxElev)?.let {
                    elevations.add(it)
                    lastValidElev = it
                }
                arr.valAt(idxHr)?.takeIf { it > 30f }?.let {
                    heartRates.add(it)
                    lastValidHr = it
                }
                if (spd > 0.5f) {
                    val paceSecKm = (1000f / spd).coerceIn(160f, 900f)
                    paces.add(paceSecKm)
                    if (spd >= 0.8f) lastValidPace = paceSecKm
                }
                arr.valAt(idxPower)?.takeIf { it > 0f }?.let {
                    powers.add(it)
                    lastValidPow = it
                }
                arr.valAt(idxCadence)?.takeIf { it > 60f }?.let { cad ->
                    val spm = if (idxCadence == indexByKey["directRunCadence"] && cad < 115f) cad * 2f else cad
                    if (isRunning || spm >= 125f) {
                        cadences.add(spm)
                        lastValidCad = spm
                    }
                }
                arr.valAt(idxGct)?.takeIf { isRunning && it in 150f..380f }?.let {
                    gctList.add(it)
                    lastValidGct = it
                }
                arr.valAt(idxGctBal)?.takeIf { isRunning && it in 44f..56f }?.let {
                    gctBalList.add(it)
                    lastValidBal = it
                }
                arr.valAt(idxVertOsc)?.takeIf { isRunning && it in 4f..16f }?.let { vertOscList.add(it) }
                arr.valAt(idxVertRatio)?.takeIf { isRunning && it in 3f..15f }?.let { vertRatioList.add(it) }
                arr.valAt(idxStride)?.takeIf { isRunning && it in 55f..220f }?.let { strideList.add(it) }
                arr.valAt(idxResp)?.takeIf { it in 8f..65f }?.let {
                    respList.add(it)
                    lastValidBrpm = it
                }
                arr.valAt(idxStamAvail)?.takeIf { it in 0f..100f }?.let {
                    staminaAvailList.add(it)
                    lastValidStam = it
                }
                arr.valAt(idxStamPot)?.takeIf { it in 0f..100f }?.let { staminaPotList.add(it) }

                val lat = arr.doubleAt(idxLat)
                val lon = arr.doubleAt(idxLon)
                if (lat != null && lon != null && (lat != 0.0 || lon != 0.0)) {
                    rawSamples.add(
                        RawTrackSample(
                            lat = lat,
                            lon = lon,
                            paceSecKm = lastValidPace,
                            hr = lastValidHr,
                            elev = lastValidElev,
                            brpm = lastValidBrpm,
                            gct = lastValidGct,
                            gctBal = lastValidBal,
                            cad = lastValidCad,
                            pow = lastValidPow,
                            stam = lastValidStam,
                        )
                    )
                }
            }

            val gpsPoints = if (rawSamples.size >= 2) {
                val minLat = rawSamples.minOf { it.lat }
                val maxLat = rawSamples.maxOf { it.lat }
                val minLon = rawSamples.minOf { it.lon }
                val maxLon = rawSamples.maxOf { it.lon }
                val meanLatRad = Math.toRadians((minLat + maxLat) / 2.0)
                val cosLat = cos(meanLatRad).coerceAtLeast(0.2)
                val widthDeg = (maxLon - minLon) * cosLat
                val heightDeg = (maxLat - minLat)
                val maxSpan = maxOf(widthDeg, heightDeg, 0.0001)

                rawSamples.map { s ->
                    val dx = (s.lon - minLon) * cosLat
                    val dy = (s.lat - minLat)
                    val normX = (0.5 + ((dx - widthDeg / 2.0) / maxSpan) * 0.84).toFloat().coerceIn(0.05f, 0.95f)
                    val normY = (0.5 - ((dy - heightDeg / 2.0) / maxSpan) * 0.84).toFloat().coerceIn(0.05f, 0.95f)
                    GpsPoint(
                        x = normX,
                        y = normY,
                        lat = s.lat,
                        lon = s.lon,
                        paceSecKm = s.paceSecKm,
                        heartRate = s.hr,
                        elevation = s.elev,
                        respirationBrpm = s.brpm,
                        gctMs = s.gct,
                        gctBalanceLeftPct = s.gctBal,
                        cadenceSpm = s.cad,
                        powerWatts = s.pow,
                        staminaPct = s.stam,
                    )
                }
            } else {
                parseGpsPolyline(detObj)
            }

            ActivityDetailsEnrichment(
                gpsTrack = gpsPoints,
                splits = realSplits,
                timeSeries = ActivityTimeSeries(
                    distanceLabels = distLabels,
                    elevationMeters = elevations,
                    heartRateBpm = heartRates,
                    paceSecPerKm = paces,
                    powerWatts = powers,
                    cadenceSpm = cadences,
                    groundContactTimeMs = gctList,
                    groundContactBalanceLeftPct = gctBalList,
                    verticalOscillationCm = vertOscList,
                    verticalRatioPct = vertRatioList,
                    strideLengthCm = strideList,
                    respirationBrpm = respList,
                    staminaAvailablePct = staminaAvailList,
                    staminaPotentialPct = staminaPotList,
                ),
            )
        }.getOrDefault(ActivityDetailsEnrichment())
    }

    private fun parseGpsPolyline(detObj: JsonObject): List<GpsPoint> {
        val geoDto = detObj["geoPolylineDTO"]?.jsonObject ?: return emptyList()
        val polyArray = geoDto["polyline"] as? JsonArray ?: return emptyList()

        val rawLatLon = mutableListOf<Pair<Double, Double>>()
        for (ptElem in polyArray) {
            val pt = ptElem.jsonObject
            val valid = pt["valid"]?.jsonPrimitive?.contentOrNull?.toBooleanStrictOrNull() ?: true
            val lat = pt.double("lat")
            val lon = pt.double("lon")
            if (valid && lat != null && lon != null && (lat != 0.0 || lon != 0.0)) {
                rawLatLon.add(lat to lon)
            }
        }
        if (rawLatLon.size < 2) return emptyList()

        val step = (rawLatLon.size / 180).coerceAtLeast(1)
        val sampled = rawLatLon.filterIndexed { index, _ -> index % step == 0 || index == rawLatLon.lastIndex }

        val minLat = sampled.minOf { it.first }
        val maxLat = sampled.maxOf { it.first }
        val minLon = sampled.minOf { it.second }
        val maxLon = sampled.maxOf { it.second }

        val meanLatRad = Math.toRadians((minLat + maxLat) / 2.0)
        val cosLat = cos(meanLatRad).coerceAtLeast(0.2)

        val widthDeg = (maxLon - minLon) * cosLat
        val heightDeg = (maxLat - minLat)
        val maxSpan = maxOf(widthDeg, heightDeg, 0.0001)

        return sampled.map { (lat, lon) ->
            val dx = (lon - minLon) * cosLat
            val dy = (lat - minLat)
            val normX = (0.5 + ((dx - widthDeg / 2.0) / maxSpan) * 0.84).toFloat().coerceIn(0.05f, 0.95f)
            val normY = (0.5 - ((dy - heightDeg / 2.0) / maxSpan) * 0.84).toFloat().coerceIn(0.05f, 0.95f)
            GpsPoint(
                x = normX,
                y = normY,
                lat = lat,
                lon = lon,
            )
        }
    }

    private fun getJsonOrNull(bearerToken: String, path: String) = runCatching {
        val raw = executeGet(bearerToken, path)
        json.parseToJsonElement(raw)
    }.getOrNull()

    private fun executeGet(bearerToken: String, path: String): String {
        val url = URL("$BASE_URL$path")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 15_000
            setRequestProperty("Authorization", "Bearer ${bearerToken.trim()}")
            setRequestProperty("User-Agent", "GarminPulse/1.0")
            setRequestProperty("Accept", "application/json")
        }
        val code = conn.responseCode
        val body = readResponseBody(conn, code)
        if (code !in 200..299) {
            throw IllegalStateException("GET $path fehlgeschlagen (HTTP $code): $body")
        }
        return body
    }

    private fun executeGetBytes(bearerToken: String, path: String): ByteArray {
        val url = URL("$BASE_URL$path")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("Authorization", "Bearer ${bearerToken.trim()}")
            setRequestProperty("User-Agent", "GarminPulse/1.0")
            setRequestProperty("Accept", "*/*")
        }
        val code = conn.responseCode
        if (code !in 200..299) {
            val errBody = readResponseBody(conn, code)
            throw IllegalStateException("GET $path fehlgeschlagen (HTTP $code): $errBody")
        }
        return conn.inputStream.use { it.readBytes() }
    }

    private fun readResponseBody(conn: HttpURLConnection, code: Int): String {
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        if (stream == null) return ""
        return BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
    }

    private fun mapRealDayToSummary(
        date: String,
        isHistoricalStartOfDay: Boolean = false,
        v2Obj: JsonObject?,
        v1Obj: JsonObject?,
        sleepObj: JsonObject?,
        hrvObj: JsonObject?,
        dailyHrObj: JsonObject? = null,
        dailyBbObj: JsonObject? = null,
        dailyStressObj: JsonObject? = null,
        readinessObj: JsonObject? = null,
        trainingStatusObj: JsonObject? = null,
        biometrics: RealBiometrics,
        dayFitnessAge: Float,
        dayWeightKg: Float,
        dayWeightDeltaKg: Float,
        dayBmi: Float,
        dayBodyFatPct: Float,
        dayBodyWaterPct: Float,
        dayMuscleMassKg: Float,
        dayBoneMassKg: Float,
        dayVisceralFat: Int,
        dayVo2Max: Float,
        daySingleRunVo2Max: Float,
        dayLthrBpm: Int,
        dayLtPaceSecKm: Int,
        dayLtPowerW: Int,
        recentActivities: List<GarminActivity>,
        computedAcuteLoad: Int,
        computedChronicLoad: Int,
        loadFocusLowAerobic: Int,
        loadFocusHighAerobic: Int,
        loadFocusAnaerobic: Int,
        fallbackRhr: Int,
        fallbackHrvNightly: Int,
        fallbackHrvWeekly: Int,
    ): DailyHealthSummary {
        val moveObj = v2Obj?.get("movement")?.jsonObject
        val stepsObj = moveObj?.get("steps")?.jsonObject
        val floorsObj = moveObj?.get("floorsAscended")?.jsonObject

        val steps = v1Obj?.int("totalSteps")
            ?: stepsObj?.int("value")
            ?: 0
        val stepGoal = v1Obj?.int("dailyStepGoal")
            ?: stepsObj?.int("goal")
            ?: 10000
        val distMeters = v1Obj?.float("totalDistanceMeters")
            ?: stepsObj?.float("distanceInMeters")
            ?: (steps * 0.78f)
        val floorsAsc = v1Obj?.float("floorsAscended")
            ?: floorsObj?.float("value")
            ?: 0f
        val floorsDesc = v1Obj?.float("floorsDescended") ?: 0f
        val floorsGoal = v1Obj?.int("userFloorsAscendedGoal")
            ?: floorsObj?.int("goal")
            ?: 10

        val intMinObj = v2Obj?.get("intensityMinutes")?.jsonObject
        val modIntensity = v1Obj?.int("moderateIntensityMinutes")
            ?: intMinObj?.int("moderate")
            ?: 0
        val vigIntensity = v1Obj?.int("vigorousIntensityMinutes")
            ?: intMinObj?.int("vigorous")
            ?: 0
        val intGoal = v1Obj?.int("intensityMinutesGoal")
            ?: intMinObj?.int("goal")
            ?: 150

        val hrObj = v2Obj?.get("heartRate")?.jsonObject
        val rhr = dailyHrObj?.int("restingHeartRate")
            ?: v1Obj?.int("restingHeartRate")
            ?: hrObj?.int("restingValue")
            ?: v1Obj?.int("lastSevenDaysAvgRestingHeartRate")
            ?: fallbackRhr
        val minHr = dailyHrObj?.int("minHeartRate")
            ?: v1Obj?.int("minHeartRate")
            ?: hrObj?.int("minValue")
            ?: rhr
        val maxHr = dailyHrObj?.int("maxHeartRate")
            ?: v1Obj?.int("maxHeartRate")
            ?: hrObj?.int("maxValue")
            ?: rhr

        // Parse 100% real intraday heart rate readings from /wellness-service/wellness/dailyHeartRate
        // No synthetic padding or fallback fill.
        val rawHrValues = dailyHrObj?.get("heartRateValues") as? JsonArray
        val intradayHrValues = mutableListOf<Int>()
        val intradayHrTimes = mutableListOf<String>()
        if (rawHrValues != null && rawHrValues.isNotEmpty()) {
            val zoneId = runCatching { ZoneId.systemDefault() }.getOrDefault(ZoneOffset.ofHours(1))
            val realHrPoints = mutableListOf<Pair<Long, Int>>()
            rawHrValues.forEach { elem ->
                val pair = elem as? JsonArray ?: return@forEach
                val ts = pair.getOrNull(0)?.jsonPrimitive?.longOrNull ?: return@forEach
                val bpm = pair.getOrNull(1)?.jsonPrimitive?.intOrNull ?: return@forEach
                if (bpm > 0) {
                    realHrPoints.add(ts to bpm)
                }
            }
            realHrPoints.sortBy { it.first }
            realHrPoints.forEach { (ts, bpm) ->
                val ldt = Instant.ofEpochMilli(ts).atZone(zoneId).toLocalTime()
                intradayHrValues.add(bpm)
                intradayHrTimes.add(String.format(java.util.Locale.US, "%02d:%02d", ldt.hour, ldt.minute))
            }
        }

        val bbObj = v2Obj?.get("bodyBattery")?.jsonObject
        val bbHigh = v1Obj?.int("bodyBatteryHighestValue")
            ?: bbObj?.int("maxValue")
            ?: v1Obj?.int("bodyBatteryAtWakeTime")
            ?: 0
        val bbLow = v1Obj?.int("bodyBatteryLowestValue")
            ?: bbObj?.int("minValue")
            ?: 0
        val bbAtWake = v1Obj?.int("bodyBatteryAtWakeTime")
            ?: bbHigh
        val bbCharged = v1Obj?.int("bodyBatteryChargedValue")
            ?: bbObj?.int("chargedValue")
            ?: 0
        val bbDrained = v1Obj?.int("bodyBatteryDrainedValue")
            ?: bbObj?.int("drainedValue")
            ?: 0
        val bbLatest = v1Obj?.int("bodyBatteryMostRecentValue")
            ?: v1Obj?.int("bodyBatteryCurrentValue")
            ?: v1Obj?.int("bodyBatteryValue")
            ?: bbObj?.int("latestValue")
            ?: bbObj?.int("currentValue")
            ?: (if (bbHigh > 0 && bbDrained > 0) (bbHigh - bbDrained).coerceIn(bbLow, bbHigh) else bbHigh)
        // For historical days, display the Start-of-Day (Tagesbeginn / Wake-up) Body Battery!
        val bbCurrent = if (isHistoricalStartOfDay && bbAtWake > 0) bbAtWake else bbLatest

        // Parse 100% real Body Battery readings from /wellness-service/wellness/bodyBattery/reports/daily
        // No interpolation or extrapolation past the last real reading.
        val rawBbValues = dailyBbObj?.get("bodyBatteryValuesArray") as? JsonArray
        val intradayBbValues = mutableListOf<Int>()
        val intradayBbTimes = mutableListOf<String>()
        if (rawBbValues != null && rawBbValues.isNotEmpty()) {
            val zoneId = runCatching { ZoneId.systemDefault() }.getOrDefault(ZoneOffset.ofHours(1))
            val bbPoints = mutableListOf<Pair<Long, Int>>()
            rawBbValues.forEach { elem ->
                val pair = elem as? JsonArray ?: return@forEach
                val ts = pair.getOrNull(0)?.jsonPrimitive?.longOrNull ?: return@forEach
                val lvl = pair.getOrNull(1)?.jsonPrimitive?.intOrNull ?: return@forEach
                if (lvl in 1..100) {
                    bbPoints.add(ts to lvl)
                }
            }
            bbPoints.sortBy { it.first }
            bbPoints.forEach { (ts, lvl) ->
                val ldt = Instant.ofEpochMilli(ts).atZone(zoneId).toLocalTime()
                intradayBbValues.add(lvl)
                intradayBbTimes.add(String.format(java.util.Locale.US, "%02d:%02d", ldt.hour, ldt.minute))
            }
        }

        // Parse 100% real Stress readings from /wellness-service/wellness/dailyStress or embedded in dailyBbObj
        // Garmin uses -1 / -2 for off-wrist / activity / unmeasured; keep only valid 0..100 values.
        val rawStressValues = (dailyStressObj?.get("stressValuesArray") as? JsonArray)
            ?: (dailyBbObj?.get("stressValuesArray") as? JsonArray)
        val intradayStressValues = mutableListOf<Int>()
        val intradayStressTimes = mutableListOf<String>()
        if (rawStressValues != null && rawStressValues.isNotEmpty()) {
            val zoneId = runCatching { ZoneId.systemDefault() }.getOrDefault(ZoneOffset.ofHours(1))
            val stressPoints = mutableListOf<Pair<Long, Int>>()
            rawStressValues.forEach { elem ->
                val pair = elem as? JsonArray ?: return@forEach
                val ts = pair.getOrNull(0)?.jsonPrimitive?.longOrNull ?: return@forEach
                val lvl = pair.getOrNull(1)?.jsonPrimitive?.intOrNull ?: return@forEach
                if (lvl in 0..100) {
                    stressPoints.add(ts to lvl)
                }
            }
            stressPoints.sortBy { it.first }
            stressPoints.forEach { (ts, lvl) ->
                val ldt = Instant.ofEpochMilli(ts).atZone(zoneId).toLocalTime()
                intradayStressValues.add(lvl)
                intradayStressTimes.add(String.format(java.util.Locale.US, "%02d:%02d", ldt.hour, ldt.minute))
            }
        }

        val stressObj = v2Obj?.get("stress")?.jsonObject
        val stress = (v1Obj?.int("averageStressLevel") ?: stressObj?.int("avgLevel") ?: 0).coerceAtLeast(0)
        val stressMax = (v1Obj?.int("maxStressLevel") ?: stressObj?.int("maxLevel") ?: stress).coerceAtLeast(stress)
        val rawStressQual = v1Obj?.str("stressQualifier") ?: stressObj?.str("qualifier") ?: ""
        val stressQual = formatGarminStressQualifier(rawStressQual, stress)
        val restPct = v1Obj?.float("restStressPercentage") ?: stressObj?.float("restProportion") ?: 0f
        val lowStressPct = v1Obj?.float("lowStressPercentage") ?: stressObj?.float("lowStressProportion") ?: 0f
        val medStressPct = v1Obj?.float("mediumStressPercentage") ?: stressObj?.float("mediumStressProportion") ?: 0f
        val highStressPct = v1Obj?.float("highStressPercentage") ?: stressObj?.float("highStressProportion") ?: 0f

        val calObj = v2Obj?.get("calories")?.jsonObject
        val activeKcal = v1Obj?.int("activeKilocalories")
            ?: calObj?.int("burnedActive")
            ?: 0
        val totalKcal = v1Obj?.int("totalKilocalories")
            ?: calObj?.int("burnedTotal")
            ?: activeKcal

        val respObj = v2Obj?.get("respiration")?.jsonObject
        val resp = v1Obj?.float("avgWakingRespirationValue")
            ?: respObj?.float("avgValue")
            ?: 14.0f
        val spo2 = v1Obj?.int("averageSpo2") ?: 0

        val sleepDto = sleepObj?.get("dailySleepDTO")?.jsonObject ?: sleepObj
        val sleepScores = sleepDto?.get("sleepScores")?.jsonObject
        val sleepScore = sleepScores?.get("overall")?.jsonObject?.int("value")
            ?: sleepDto?.int("sleepScore")
            ?: 0
        val sleepSec = sleepDto?.int("sleepTimeSeconds") ?: 0
        val napSec = sleepDto?.int("napTimeSeconds") ?: 0
        val deepSec = sleepDto?.int("deepSleepSeconds") ?: 0
        val lightSec = sleepDto?.int("lightSleepSeconds") ?: 0
        val remSec = sleepDto?.int("remSleepSeconds") ?: 0
        val awakeSec = sleepDto?.int("awakeSleepSeconds") ?: 0
        val awakeCount = (sleepDto?.int("awakeCount") ?: 1).coerceAtLeast(0)
        val startLocalMs = sleepDto?.long("sleepStartTimestampLocal")
        val endLocalMs = sleepDto?.long("sleepEndTimestampLocal")

        fun formatEpochLocalMillisToHhMm(ms: Long): String {
            val ldt = Instant.ofEpochMilli(ms).atOffset(ZoneOffset.UTC).toLocalTime()
            return String.format("%02d:%02d", ldt.hour, ldt.minute)
        }
        val sleepStartStr = if (startLocalMs != null && startLocalMs > 0L) formatEpochLocalMillisToHhMm(startLocalMs) else "23:18"
        val sleepEndStr = if (endLocalMs != null && endLocalMs > 0L) formatEpochLocalMillisToHhMm(endLocalMs) else "07:06"
        val sleepMidStr = if (startLocalMs != null && endLocalMs != null && endLocalMs > startLocalMs) {
            formatEpochLocalMillisToHhMm((startLocalMs + endLocalMs) / 2L)
        } else "03:12"

        val avgSleepStress = sleepDto?.float("avgSleepStress") ?: 0f
        val sleepFeedback = sleepDto?.str("sleepScoreFeedback") ?: ""
        val sleepNeedMin = sleepDto?.get("sleepNeed")?.jsonObject?.int("actual") ?: 470
        val nextSleepNeedObj = sleepDto?.get("nextSleepNeed")?.jsonObject
        val nextSleepNeedMin = nextSleepNeedObj?.int("actual") ?: sleepNeedMin
        val sleepNeedTrainFb = nextSleepNeedObj?.str("trainingFeedback") ?: ""

        val hrvSummary = hrvObj?.get("hrvSummary")?.jsonObject ?: hrvObj
        val hrvNightly = hrvSummary?.int("lastNightAvg") ?: fallbackHrvNightly
        val hrvWeekly = hrvSummary?.int("weeklyAvg") ?: fallbackHrvWeekly
        val hrv5MinHigh = hrvSummary?.int("lastNight5MinHigh") ?: (hrvNightly + 18)
        val baselineObj = hrvSummary?.get("baseline")?.jsonObject
        val balLow = baselineObj?.int("balancedLow") ?: 37
        val balUpper = baselineObj?.int("balancedUpper") ?: 56
        val hrvStatus = hrvSummary?.str("status") ?: "BALANCED"
        val hrvPhrase = hrvSummary?.str("feedbackPhrase") ?: ""

        // Parse 100% real 5-minute nocturnal HRV readings from /hrv-service/hrv/{date} if present
        val rawHrvReadings = hrvObj?.get("hrvReadings") as? JsonArray
        val intranightValues = mutableListOf<Int>()
        val intranightTimes = mutableListOf<String>()
        rawHrvReadings?.forEach { elem ->
            val rObj = elem.jsonObject
            val v = rObj.int("hrvValue")
            val tLocal = rObj.str("readingTimeLocal")?.substringAfter("T")?.take(5)
            if (v != null && v > 0 && tLocal != null) {
                intranightValues.add(v)
                intranightTimes.add(tLocal)
            }
        }
        if (!isHistoricalStartOfDay) {
            android.util.Log.d(
                "GarminIntraday",
                "date=$date hrPts=${intradayHrValues.size} bbPts=${intradayBbValues.size} stressPts=${intradayStressValues.size} hrvNightPts=${intranightValues.size}"
            )
        }

        val dateObj = runCatching { LocalDate.parse(date) }.getOrDefault(LocalDate.now())
        val cutoffDate = if (isHistoricalStartOfDay) dateObj.minusDays(1) else dateObj

        val factorsObj = readinessObj?.get("factors")?.jsonObject
        val statusDeviceObj = trainingStatusObj
        val acuteDto = statusDeviceObj?.get("acuteTrainingLoadDTO")?.jsonObject

        // Extract official recovery hours from Garmin training readiness or training status:
        // In Garmin's /metrics-service/metrics/trainingreadiness JSON, `recoveryTime` is in MINUTES
        // (e.g. 2160 -> 36h, 1728 -> 29h, 60 -> 1h, 0 -> 0h).
        val readinessRecoveryMins = factorsObj?.get("recoveryTime")?.jsonObject?.int("valueMinutes")
            ?: readinessObj?.int("recoveryTimeMinutes")
            ?: readinessObj?.int("recoveryTime")
        val statusRecoveryMins = statusDeviceObj?.int("recoveryTimeMinutes")
            ?: trainingStatusObj?.int("recoveryTimeMinutes")
            ?: trainingStatusObj?.get("mostRecentTrainingStatus")?.jsonObject?.int("recoveryTimeMinutes")
        val statusRecoveryHours = statusDeviceObj?.int("recoveryTime")
            ?: trainingStatusObj?.int("recoveryTime")
            ?: trainingStatusObj?.get("mostRecentTrainingStatus")?.jsonObject?.int("recoveryTime")

        val officialRecoveryHours: Int? = when {
            readinessRecoveryMins != null && readinessRecoveryMins >= 0 -> (readinessRecoveryMins / 60f).roundToInt()
            statusRecoveryMins != null && statusRecoveryMins >= 0 -> (statusRecoveryMins / 60f).roundToInt()
            statusRecoveryHours != null && statusRecoveryHours >= 0 -> {
                if (statusRecoveryHours > 96) (statusRecoveryHours / 60f).roundToInt() else statusRecoveryHours
            }
            else -> null
        }

        // Calculate remaining recovery hours using Firstbeat cumulative load and countdown decay model
        var maxRemainingRecovery = 0f
        for (act in recentActivities) {
            val actDate = runCatching { LocalDate.parse(act.date) }.getOrNull() ?: continue
            if (actDate.isAfter(cutoffDate)) continue
            val daysAgo = ChronoUnit.DAYS.between(actDate, dateObj)
            if (daysAgo !in 0..4) continue // Recovery from any workout completes within 96 hours

            // Firstbeat initial recovery hours: prefer official watch recovery_time from FIT msg 140 field 9
            val initialHours: Float = if (act.recoveryTimeMinutes > 0) {
                act.recoveryTimeMinutes / 60f
            } else {
                when {
                    act.aerobicTrainingEffect >= 5.0f || act.trainingLoad >= 250 -> 96f
                    act.aerobicTrainingEffect >= 4.5f || act.trainingLoad >= 200 -> 80f
                    act.aerobicTrainingEffect >= 4.0f || act.trainingLoad >= 145 -> 60f
                    act.aerobicTrainingEffect >= 3.0f || act.trainingLoad >= 100 -> 36f
                    act.aerobicTrainingEffect >= 2.0f || act.trainingLoad >= 50 -> 20f
                    else -> (act.trainingLoad * 0.18f).coerceAtMost(12f)
                }
            }

            // Elapsed time from activity completion to evaluation time
            val actEndDateTime = runCatching {
                LocalDateTime.parse(act.startTimeLocal.replace(" ", "T"))
                    .plusSeconds(act.durationSeconds.toLong().coerceAtLeast(0L))
            }.getOrNull()

            val elapsedHours = when {
                actEndDateTime != null && !isHistoricalStartOfDay && dateObj == LocalDate.now() -> {
                    val hrs = ChronoUnit.MINUTES.between(actEndDateTime, LocalDateTime.now()) / 60f
                    hrs.coerceAtLeast(0f)
                }
                actEndDateTime != null -> {
                    val hrs = ChronoUnit.MINUTES.between(actEndDateTime, dateObj.atTime(12, 0)) / 60f
                    hrs.coerceAtLeast(0f)
                }
                daysAgo == 0L -> if (isHistoricalStartOfDay) 0f else 4f
                daysAgo == 1L -> if (isHistoricalStartOfDay) 14f else 23f
                daysAgo == 2L -> if (isHistoricalStartOfDay) 38f else 47f
                daysAgo == 3L -> if (isHistoricalStartOfDay) 62f else 71f
                else -> 90f
            }

            val decayRate = 1.0f

            val rem = (initialHours - (elapsedHours * decayRate)).coerceAtLeast(0f)
            if (rem > maxRemainingRecovery) {
                maxRemainingRecovery = rem
            }
        }
        val recoveryHours = officialRecoveryHours?.coerceIn(0, 96)
            ?: maxRemainingRecovery.roundToInt().coerceIn(0, 96)

        val effSleep = if (sleepScore > 0) sleepScore else 75
        val effBb = if (bbHigh > 0) bbHigh else 75

        // Factor 1: Recovery Time component (0-100)
        val recoveryFactorPct = when {
            recoveryHours >= 60 -> ((72 - recoveryHours).coerceAtLeast(0) * 0.4f).roundToInt().coerceIn(0, 5)
            recoveryHours >= 48 -> (5 + (60 - recoveryHours) * 0.8f).roundToInt().coerceIn(5, 15)
            recoveryHours >= 36 -> (16 + (48 - recoveryHours) * 1.5f).roundToInt().coerceIn(16, 35)
            recoveryHours >= 24 -> (36 + (36 - recoveryHours) * 1.8f).roundToInt().coerceIn(36, 58)
            recoveryHours >= 12 -> (59 + (24 - recoveryHours) * 2.0f).roundToInt().coerceIn(59, 83)
            recoveryHours > 0 -> (84 + (12 - recoveryHours) * 1.3f).roundToInt().coerceIn(84, 99)
            else -> 100
        }

        // Factor 2: HRV Status component (0-100) — uses Garmin 7-day HRV status & weekly average
        val hrvStatusUpper = hrvStatus.uppercase()
        val hrvRef = if (hrvWeekly > 0) hrvWeekly else hrvNightly
        val hrvFactorPct = when {
            hrvStatusUpper == "LOW" || hrvStatusUpper == "POOR" ->
                (((hrvRef - (balLow - 12)).coerceIn(0, 12) * 1.5f) + 10f).roundToInt().coerceIn(10, 28)
            hrvStatusUpper == "UNBALANCED" ->
                (44 - (balLow - hrvRef).coerceAtLeast(0) * 3).coerceIn(28, 46)
            hrvRef >= balLow ->
                (72 + ((hrvRef - balLow).toFloat() / (balUpper - balLow).coerceAtLeast(1) * 26f).roundToInt()).coerceIn(72, 98)
            hrvRef > 0 -> {
                val deficit = (balLow - hrvRef).coerceAtLeast(1)
                (48 - (deficit * 3)).coerceIn(25, 48)
            }
            else -> 75
        }

        // Official Garmin Acute & Chronic Load if returned by Garmin Connect API:
        val officialAcute = readinessObj?.int("acuteLoad")
            ?: acuteDto?.int("dailyTrainingLoadAcute")
            ?: factorsObj?.get("acuteLoad")?.jsonObject?.int("value")
            ?: factorsObj?.get("acuteLoad")?.jsonObject?.int("acuteLoad")
            ?: statusDeviceObj?.int("acuteTrainingLoad")
            ?: statusDeviceObj?.int("acuteLoad")
            ?: trainingStatusObj?.int("acuteTrainingLoad")
            ?: trainingStatusObj?.get("mostRecentTrainingStatus")?.jsonObject?.int("acuteTrainingLoad")

        val officialChronic = acuteDto?.int("dailyTrainingLoadChronic")
            ?: statusDeviceObj?.int("chronicTrainingLoad")
            ?: statusDeviceObj?.int("chronicLoad")
            ?: trainingStatusObj?.int("chronicTrainingLoad")
            ?: trainingStatusObj?.get("mostRecentTrainingStatus")?.jsonObject?.int("chronicTrainingLoad")

        val officialAcwr = acuteDto?.double("dailyAcuteChronicWorkloadRatio")?.toFloat()
            ?: statusDeviceObj?.double("acuteChronicWorkloadRatio")?.toFloat()
            ?: trainingStatusObj?.double("acuteChronicWorkloadRatio")?.toFloat()
            ?: trainingStatusObj?.get("mostRecentTrainingStatus")?.jsonObject?.double("acuteChronicWorkloadRatio")?.toFloat()
            ?: trainingStatusObj?.double("acwr")?.toFloat()

        val finalAcuteLoad = officialAcute ?: computedAcuteLoad
        val finalChronicLoad = officialChronic ?: when {
            officialAcwr != null && officialAcwr > 0f -> (finalAcuteLoad / officialAcwr).roundToInt()
            else -> computedChronicLoad
        }

        // Factor 3: Acute Load / ACWR component (0-100) — Garmin Connect optimal corridor 0.80–1.50
        val acwr = if (finalChronicLoad > 0) finalAcuteLoad.toFloat() / finalChronicLoad.toFloat() else 1.0f
        val acuteLoadFactorPct = acuteDto?.int("acwrPercent") ?: when {
            acwr > 1.8f -> 25
            acwr > 1.5f -> 55
            acwr in 0.8f..1.5f -> 90
            else -> 80
        }

        // Factor 4: Sleep History component (0-100)
        val sleepHistFactorPct = ((effSleep * 0.7f) + ((sleepSec / 60f / sleepNeedMin.coerceAtLeast(360)) * 30f)).roundToInt().coerceIn(35, 98)

        // Factor 5: Stress History component (0-100)
        val avgStressInt = stress.coerceIn(0, 100)
        val stressHistFactorPct = when {
            avgStressInt <= 25 -> (96 - ((avgStressInt - 12).coerceAtLeast(0) * 0.8f)).roundToInt().coerceIn(85, 96)
            avgStressInt <= 40 -> (84 - ((avgStressInt - 25) * 1.3f)).roundToInt().coerceIn(64, 84)
            avgStressInt <= 60 -> (63 - ((avgStressInt - 40) * 1.2f)).roundToInt().coerceIn(38, 63)
            else -> (37 - ((avgStressInt - 60) * 0.6f)).roundToInt().coerceIn(15, 37)
        }

        // Garmin Firstbeat Training Readiness computation with non-linear Recovery Time ceiling
        val computedReadiness = computeFirstbeatReadiness(
            recoveryHours = recoveryHours,
            recoveryFactorPct = recoveryFactorPct,
            hrvFactorPct = hrvFactorPct,
            effSleep = effSleep,
            acuteLoadFactorPct = acuteLoadFactorPct,
            sleepHistFactorPct = sleepHistFactorPct,
            stressHistFactorPct = stressHistFactorPct,
            hrvStatusUpper = hrvStatusUpper,
        )

        // Prefer official Garmin readiness if supplied by endpoint, otherwise use the Firstbeat computed value
        val officialReadiness = readinessObj?.int("score")
            ?: readinessObj?.int("trainingReadinessScore")
            ?: readinessObj?.int("readinessScore")
            ?: readinessObj?.get("trainingReadinessDTO")?.jsonObject?.int("score")
            ?: readinessObj?.int("value")

        val readiness = officialReadiness?.coerceIn(0, 100) ?: computedReadiness

        if (!isHistoricalStartOfDay) {
            android.util.Log.d(
                "GarminReadiness",
                "summary date=$date officialReadiness=$officialReadiness computedReadiness=$computedReadiness officialRecH=$officialRecoveryHours recH=$recoveryHours officialAcute=$officialAcute officialChronic=$officialChronic acute=$finalAcuteLoad chronic=$finalChronicLoad hrvWeekly=$hrvWeekly hrvStatus=$hrvStatus"
            )
        }

        fun factor(nestedKey: String, topKey: String, fallback: Int): Int {
            val nestedVal = factorsObj?.get(nestedKey)?.jsonObject?.int("factorPercent")
            val topVal = readinessObj?.int(topKey)
            return (nestedVal ?: topVal ?: fallback).coerceIn(0, 100)
        }

        return DailyHealthSummary(
            date = date,
            steps = steps,
            stepGoal = stepGoal,
            dailyDistanceMeters = distMeters,
            floorsAscended = floorsAsc,
            floorsDescended = floorsDesc,
            floorsGoal = floorsGoal,
            moderateIntensityMinutes = modIntensity,
            vigorousIntensityMinutes = vigIntensity,
            intensityMinutesGoal = intGoal,
            restingHeartRate = rhr,
            minHeartRate = minHr,
            maxHeartRate = maxHr,
            hrvNightlyAvg = hrvNightly,
            hrvWeeklyAvg = hrvWeekly,
            hrv5MinHigh = hrv5MinHigh,
            hrvBaselineBalancedLow = balLow,
            hrvBaselineBalancedUpper = balUpper,
            hrvStatus = hrvStatus,
            hrvFeedbackPhrase = hrvPhrase,
            hrvIntranightValues = intranightValues,
            hrvIntranightTimes = intranightTimes,
            intradayHeartRateValues = intradayHrValues,
            intradayHeartRateTimes = intradayHrTimes,
            intradayBodyBatteryValues = intradayBbValues,
            intradayBodyBatteryTimes = intradayBbTimes,
            intradayStressValues = intradayStressValues,
            intradayStressTimes = intradayStressTimes,
            sleepScore = sleepScore,
            sleepDurationMinutes = sleepSec / 60,
            deepSleepMinutes = deepSec / 60,
            lightSleepMinutes = lightSec / 60,
            remSleepMinutes = remSec / 60,
            awakeMinutes = awakeSec / 60,
            napMinutes = napSec / 60,
            awakeCount = awakeCount,
            sleepStartTimeLocal = sleepStartStr,
            sleepMidTimeLocal = sleepMidStr,
            sleepEndTimeLocal = sleepEndStr,
            sleepNeedMinutes = sleepNeedMin,
            nextSleepNeedMinutes = nextSleepNeedMin,
            sleepNeedTrainingFeedback = sleepNeedTrainFb,
            sleepScoreFeedback = sleepFeedback,
            avgSleepStress = avgSleepStress,
            bodyBatteryHigh = bbHigh,
            bodyBatteryLow = bbLow,
            bodyBatteryCurrent = bbCurrent,
            bodyBatteryCharged = bbCharged,
            bodyBatteryDrained = bbDrained,
            bodyBatteryAtWake = bbAtWake,
            stressAvg = stress,
            stressMax = stressMax,
            stressQualifier = stressQual,
            restStressPct = restPct,
            lowStressPct = lowStressPct,
            mediumStressPct = medStressPct,
            highStressPct = highStressPct,
            activeCalories = activeKcal,
            totalCalories = totalKcal,
            spo2Avg = spo2,
            respirationAvg = resp,
            hydrationMl = 0,
            vo2MaxRunning = dayVo2Max,
            singleRunVo2Max = daySingleRunVo2Max,
            fitnessAge = dayFitnessAge,
            achievableFitnessAge = biometrics.achievableFitnessAge,
            chronologicalAge = biometrics.chronologicalAge,
            fitnessAgeBodyFatTarget = biometrics.bodyFatTarget,
            fitnessAgeVigorousDaysAvg = biometrics.vigorousDaysAvg,
            fitnessAgeVigorousMinsAvg = biometrics.vigorousMinutesAvg,
            lactateThresholdHr = dayLthrBpm,
            lactateThresholdPaceSecKm = dayLtPaceSecKm,
            lactateThresholdPowerWatts = dayLtPowerW,
            maxHrConfigured = biometrics.maxHrConfigured,
            hrZoneFloors = biometrics.hrZoneFloors,
            bmi = dayBmi,
            weightKg = dayWeightKg,
            weightDeltaKg = dayWeightDeltaKg,
            bodyFatPct = dayBodyFatPct,
            bodyWaterPct = dayBodyWaterPct,
            muscleMassKg = dayMuscleMassKg,
            boneMassKg = dayBoneMassKg,
            visceralFatRating = dayVisceralFat,
            physiqueRating = biometrics.physiqueRating,
            trainingReadinessScore = readiness,
            readinessSleepFactorPct = factor("sleepScore", "sleepScoreFactorPercent", effSleep),
            readinessRecoveryFactorPct = factor("recoveryTime", "recoveryTimeFactorPercent", recoveryFactorPct),
            readinessHrvFactorPct = factor("hrvStatus", "hrvFactorPercent", hrvFactorPct),
            readinessAcuteLoadFactorPct = factor("acuteLoad", "acwrFactorPercent", acuteLoadFactorPct),
            readinessSleepHistoryFactorPct = factor("sleepHistory", "sleepHistoryFactorPercent", sleepHistFactorPct),
            readinessStressHistoryFactorPct = factor("stressHistory", "stressHistoryFactorPercent", stressHistFactorPct),
            estimatedRecoveryHours = recoveryHours,
            acuteLoad = finalAcuteLoad,
            chronicLoad = finalChronicLoad,
            loadFocusLowAerobic = loadFocusLowAerobic,
            loadFocusHighAerobic = loadFocusHighAerobic,
            loadFocusAnaerobic = loadFocusAnaerobic,
            lastSyncTimestampGmt = v1Obj?.str("lastSyncTimestampGMT") ?: "",
        )
    }

    private fun mapToGarminActivity(
        obj: JsonObject,
        enrichment: ActivityDetailsEnrichment,
        restingHr: Int = 45,
        maxHrConfigured: Int = 187,
    ): GarminActivity {
        val id = obj.long("activityId") ?: System.currentTimeMillis()
        val name = obj.str("activityName") ?: "Garmin Training"
        val typeKey = obj["activityType"]?.jsonObject?.str("typeKey")?.uppercase() ?: "RUNNING"
        val startLocal = obj.str("startTimeLocal") ?: "2026-10-24 08:00:00"
        val date = startLocal.take(10)
        val durationSec = (obj.double("duration") ?: 0.0).roundToInt()
        val movingSec = (obj.double("movingDuration") ?: durationSec.toDouble()).roundToInt()
        val elapsedSec = (obj.double("elapsedDuration") ?: durationSec.toDouble()).roundToInt()
        val distanceMeters = (obj.double("distance") ?: 0.0).toFloat()
        val elevationGain = (obj.double("elevationGain") ?: 0.0).roundToInt()
        val elevationLoss = (obj.double("elevationLoss") ?: 0.0).roundToInt()
        val minElev = (obj.double("minElevation") ?: 0.0).roundToInt()
        val maxElev = (obj.double("maxElevation") ?: 0.0).roundToInt()
        val avgHr = (obj.double("averageHR") ?: 0.0).roundToInt()
        val maxHr = (obj.double("maxHR") ?: 0.0).roundToInt()
        val actVo2Max = obj.float("vO2MaxValue") ?: obj.float("vo2MaxValue") ?: 0f
        val kcal = (obj.double("calories") ?: 0.0).roundToInt()
        val avgSpeedMps = (obj.double("averageSpeed") ?: 0.0).toFloat()
        val speedKmh = avgSpeedMps * 3.6f
        val paceSecKm = if (distanceMeters > 100f) {
            (durationSec / (distanceMeters / 1000f)).roundToInt()
        } else {
            0
        }
        val cadence = (obj.double("averageRunningCadenceInStepsPerMinute")
            ?: obj.double("averageBikingCadenceInRevPerMinute")
            ?: 0.0).roundToInt()
        val maxCadence = (obj.double("maxRunningCadenceInStepsPerMinute")
            ?: obj.double("maxDoubleCadence")
            ?: 0.0).roundToInt()
        val avgPower = (obj.double("avgPower") ?: 0.0).roundToInt()
        val normPower = (obj.double("normPower") ?: avgPower.toDouble()).roundToInt()
        val maxPower = (obj.double("maxPower") ?: 0.0).roundToInt()

        val avgGct = (obj.double("avgGroundContactTime") ?: 0.0).roundToInt()
        val avgGctBal = ((obj.double("avgGroundContactBalance") ?: 0.0) * 10.0).roundToInt() / 10f
        val avgVertOsc = ((obj.double("avgVerticalOscillation") ?: 0.0) * 10.0).roundToInt() / 10f
        val avgVertRatio = ((obj.double("avgVerticalRatio") ?: 0.0) * 10.0).roundToInt() / 10f
        val avgStrideCm = ((obj.double("avgStrideLength") ?: 0.0) * 10.0).roundToInt() / 10f
        val avgResp = ((obj.double("avgRespirationRate") ?: 0.0) * 10.0).roundToInt() / 10f
        val bbImpact = obj.int("differenceBodyBattery") ?: 0
        val waterEstMl = (obj.double("waterEstimated") ?: 0.0).roundToInt()
        val minTemp = (obj.double("minTemperature") ?: 0.0).roundToInt()
        val maxTemp = (obj.double("maxTemperature") ?: 0.0).roundToInt()
        val fastest1k = (obj.double("fastestSplit_1000") ?: 0.0).roundToInt()
        val fastest5k = (obj.double("fastestSplit_5000") ?: 0.0).roundToInt()
        val modMin = obj.int("moderateIntensityMinutes") ?: 0
        val vigMin = obj.int("vigorousIntensityMinutes") ?: 0

        val teLabel = obj.str("trainingEffectLabel") ?: ""
        val aeroMsg = obj.str("aerobicTrainingEffectMessage")?.substringBefore("_") ?: ""
        val anaeroMsg = obj.str("anaerobicTrainingEffectMessage")?.substringBefore("_") ?: ""

        val aeroTe = ((obj.double("aerobicTrainingEffect") ?: 0.0) * 10.0).roundToInt() / 10f
        val anaeroTe = ((obj.double("anaerobicTrainingEffect") ?: 0.0) * 10.0).roundToInt() / 10f
        val load = (obj.double("activityTrainingLoad") ?: 0.0).roundToInt()

        val z1Min = ((obj.double("hrTimeInZone_1") ?: 0.0) / 60.0).roundToInt()
        val z2Min = ((obj.double("hrTimeInZone_2") ?: 0.0) / 60.0).roundToInt()
        val z3Min = ((obj.double("hrTimeInZone_3") ?: 0.0) / 60.0).roundToInt()
        val z4Min = ((obj.double("hrTimeInZone_4") ?: 0.0) / 60.0).roundToInt()
        val z5Min = ((obj.double("hrTimeInZone_5") ?: 0.0) / 60.0).roundToInt()
        val zones = listOf(z1Min, z2Min, z3Min, z4Min, z5Min)

        val pz1Min = ((obj.double("powerTimeInZone_1") ?: 0.0) / 60.0).roundToInt()
        val pz2Min = ((obj.double("powerTimeInZone_2") ?: 0.0) / 60.0).roundToInt()
        val pz3Min = ((obj.double("powerTimeInZone_3") ?: 0.0) / 60.0).roundToInt()
        val pz4Min = ((obj.double("powerTimeInZone_4") ?: 0.0) / 60.0).roundToInt()
        val pz5Min = ((obj.double("powerTimeInZone_5") ?: 0.0) / 60.0).roundToInt()
        val powerZones = if (pz1Min + pz2Min + pz3Min + pz4Min + pz5Min > 0) {
            listOf(pz1Min, pz2Min, pz3Min, pz4Min, pz5Min)
        } else {
            emptyList()
        }

        // Parse Garmin Run/Walk/Stand splitSummaries + strict structured watch-workout flags
        val hasWorkoutId = (obj.long("workoutId") ?: 0L) > 0L ||
            (obj.long("associatedWorkoutId") ?: 0L) > 0L ||
            (obj["hasWorkout"]?.jsonPrimitive?.contentOrNull?.toBooleanStrictOrNull() == true)
        var hasIntervalSplits = false
        var activeIntervalDurSec = 0
        var activeIntervalPaceSecKm = 0

        val phaseSummaries = mutableListOf<ActivityPhaseSummary>()
        val splitSummariesArr = obj["splitSummaries"] as? JsonArray
        splitSummariesArr?.forEach { sElem ->
            val sObj = sElem.jsonObject
            val sType = sObj.str("splitType") ?: ""
            if (sType.startsWith("INTERVAL_")) {
                hasIntervalSplits = true
                if (sType == "INTERVAL_ACTIVE") {
                    val sDur = (sObj.double("duration") ?: 0.0).roundToInt()
                    val sDist = (sObj.double("distance") ?: 0.0).toFloat()
                    if (sDur > 0 && sDist > 100f) {
                        activeIntervalDurSec = sDur
                        activeIntervalPaceSecKm = (sDur / (sDist / 1000f)).roundToInt()
                    }
                }
            }
            if (sType in listOf("RWD_RUN", "RWD_WALK", "RWD_STAND")) {
                val label = when (sType) {
                    "RWD_RUN" -> "Laufen (Run)"
                    "RWD_WALK" -> "Gehen (Walk)"
                    else -> "Stehen / Pause"
                }
                val sDur = (sObj.double("duration") ?: 0.0).roundToInt()
                val sDist = (sObj.double("distance") ?: 0.0).toFloat()
                val sPace = if (sDist > 10f) (sDur / (sDist / 1000f)).roundToInt() else 0
                val sCad = (sObj.double("avgStepFrequency") ?: 0.0).roundToInt()
                val sGct = (sObj.double("avgGroundContactTime") ?: 0.0).roundToInt()
                if (sDur > 0) {
                    phaseSummaries.add(
                        ActivityPhaseSummary(
                            phaseLabel = label,
                            durationSeconds = sDur,
                            distanceMeters = sDist,
                            avgPaceSecPerKm = sPace,
                            avgPowerWatts = if (sType == "RWD_RUN") avgPower else 0,
                            avgCadenceSpm = sCad,
                            avgGroundContactTimeMs = sGct,
                        )
                    )
                }
            }
        }

        val finalSplits = enrichment.splits

        // Compute Polar Running Index (Running Rating) for qualifying runs (>= 10 min, speed >= 6 km/h)
        // Combines aerobic capacity (VO2max) and running economy (Pace vs. %HRR + elevation grade)
        val runPhasePace = phaseSummaries.find { it.phaseLabel.contains("Laufen") }?.avgPaceSecPerKm ?: 0
        val effRunSpeedMps = when {
            runPhasePace in 175..460 -> 1000f / runPhasePace.toFloat()
            movingSec > 120 && distanceMeters > 1000f -> distanceMeters / movingSec.toFloat()
            else -> avgSpeedMps
        }
        val safeRhr = restingHr.takeIf { it in 32..95 } ?: 45
        val safeMaxHr = maxHrConfigured.takeIf { it in 140..220 } ?: 187
        val hrSpan = (safeMaxHr - safeRhr).coerceAtLeast(50).toFloat()
        val (polarRi, polarRating) = computePolarRunningIndex(
            sportType = typeKey,
            durationSec = durationSec,
            effRunSpeedMps = effRunSpeedMps,
            avgHr = avgHr,
            elevationGain = elevationGain,
            distanceMeters = distanceMeters,
            restingHr = safeRhr,
            hrSpan = hrSpan,
        )

        // NOTE: Garmin's activity list sets INTERVAL_ACTIVE splitSummaries even on free runs!
        // Only treat workoutId/associatedWorkoutId/hasWorkout OR explicit workout title matching as a strict watch workout.
        val isStructuredWatchWorkout = hasWorkoutId
        if (isStructuredWatchWorkout || name.contains(" - ")) {
            android.util.Log.d(
                "GarminWorkoutMatch",
                "date=$date name='$name' hasWorkoutId=$hasWorkoutId hasIntervalSplits=$hasIntervalSplits activePace=$activeIntervalPaceSecKm"
            )
        }

        return GarminActivity(
            activityId = id,
            name = name,
            sportType = typeKey,
            startTimeLocal = startLocal.take(16),
            date = date,
            durationSeconds = durationSec,
            movingDurationSeconds = movingSec,
            elapsedDurationSeconds = elapsedSec,
            distanceMeters = distanceMeters,
            elevationGainMeters = elevationGain,
            elevationLossMeters = elevationLoss,
            minElevationMeters = minElev,
            maxElevationMeters = maxElev,
            avgHeartRate = avgHr,
            maxHeartRate = maxHr,
            calories = kcal,
            avgPaceSecPerKm = paceSecKm,
            avgSpeedKmh = speedKmh,
            avgCadence = cadence,
            maxCadence = maxCadence,
            avgPowerWatts = avgPower,
            normPowerWatts = normPower,
            maxPowerWatts = maxPower,
            avgGroundContactTimeMs = avgGct,
            avgGroundContactBalanceLeft = avgGctBal,
            avgVerticalOscillationCm = avgVertOsc,
            avgVerticalRatioPct = avgVertRatio,
            avgStrideLengthCm = avgStrideCm,
            avgRespirationRate = avgResp,
            bodyBatteryImpact = bbImpact,
            waterEstimatedMl = waterEstMl,
            minTempC = minTemp,
            maxTempC = maxTemp,
            fastestSplit1000Sec = fastest1k,
            fastestSplit5000Sec = fastest5k,
            moderateIntensityMinutes = modMin,
            vigorousIntensityMinutes = vigMin,
            trainingEffectLabel = teLabel,
            aerobicEffectMessage = aeroMsg,
            anaerobicEffectMessage = anaeroMsg,
            aerobicTrainingEffect = aeroTe,
            anaerobicTrainingEffect = anaeroTe,
            trainingLoad = load,
            recoveryTimeMinutes = enrichment.recoveryTimeMinutes,
            cardioLoadGoogle = computeGoogleCardioLoad(
                durationSeconds = durationSec,
                avgHeartRate = avgHr,
                sportType = typeKey,
                restingHeartRate = safeRhr,
                maxHeartRate = safeMaxHr,
            ),
            vo2MaxValue = actVo2Max,
            isStructuredWatchWorkout = isStructuredWatchWorkout,
            workoutActiveDurationSec = activeIntervalDurSec,
            workoutActivePaceSecPerKm = activeIntervalPaceSecKm,
            polarRunningIndex = polarRi,
            polarRunningRating = polarRating,
            deviceName = "",
            hrZoneMinutes = zones,
            powerZoneMinutes = powerZones,
            splits = finalSplits,
            phaseSummaries = phaseSummaries,
            gpsTrack = enrichment.gpsTrack,
            timeSeries = enrichment.timeSeries,
            startLat = (obj.double("startLatitude") ?: 0.0).takeIf { it != 0.0 }
                ?: enrichment.gpsTrack.firstOrNull { it.lat != 0.0 && it.lon != 0.0 }?.lat
                ?: 0.0,
            startLon = (obj.double("startLongitude") ?: 0.0).takeIf { it != 0.0 }
                ?: enrichment.gpsTrack.firstOrNull { it.lat != 0.0 && it.lon != 0.0 }?.lon
                ?: 0.0,
        )
    }

    private fun computeFirstbeatReadiness(
        recoveryHours: Int,
        recoveryFactorPct: Int,
        hrvFactorPct: Int,
        effSleep: Int,
        acuteLoadFactorPct: Int,
        sleepHistFactorPct: Int,
        stressHistFactorPct: Int,
        hrvStatusUpper: String,
    ): Int {
        val rawAdditive = (
            recoveryFactorPct * 0.34f +
                hrvFactorPct * 0.24f +
                effSleep * 0.18f +
                acuteLoadFactorPct * 0.10f +
                sleepHistFactorPct * 0.07f +
                stressHistFactorPct * 0.07f
            ).roundToInt()

        val h = recoveryHours.coerceAtLeast(0).toFloat()
        val recoveryCeiling = when {
            h <= 0f -> 100f
            h <= 12f -> 100f - (h / 12f) * 16f
            h <= 24f -> 84f - ((h - 12f) / 12f) * 22f
            h <= 36f -> 62f - ((h - 24f) / 12f) * 24f
            h <= 48f -> 38f - ((h - 36f) / 12f) * 16f
            h <= 60f -> 22f - ((h - 48f) / 12f) * 10f
            h <= 72f -> 12f - ((h - 60f) / 12f) * 7f
            else -> 5f
        }
        val otherScore = (
            hrvFactorPct * 0.36f +
                effSleep * 0.27f +
                acuteLoadFactorPct * 0.15f +
                sleepHistFactorPct * 0.11f +
                stressHistFactorPct * 0.11f
            ).coerceIn(0f, 100f)
        val recoveryGuided = (recoveryCeiling * (0.55f + 0.45f * (otherScore / 100f))).roundToInt()

        val combined = minOf(rawAdditive, recoveryGuided)
        return when {
            hrvStatusUpper == "LOW" || hrvStatusUpper == "POOR" -> combined.coerceAtMost(50)
            else -> combined
        }.coerceIn(1, 100)
    }

    private fun JsonObject.int(key: String): Int? =
        this[key]?.jsonPrimitive?.intOrNull ?: this[key]?.jsonPrimitive?.doubleOrNull?.roundToInt()
    private fun JsonObject.long(key: String): Long? = this[key]?.jsonPrimitive?.longOrNull
    private fun JsonObject.float(key: String): Float? = this[key]?.jsonPrimitive?.floatOrNull
    private fun JsonObject.double(key: String): Double? = this[key]?.jsonPrimitive?.doubleOrNull
    private fun JsonObject.str(key: String): String? = this[key]?.jsonPrimitive?.contentOrNull

    companion object {
        const val BASE_URL = "https://personal.connectapi.garmin.com"
    }
}

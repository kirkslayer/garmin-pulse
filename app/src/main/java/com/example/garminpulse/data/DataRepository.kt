package com.example.garminpulse.data

import android.content.Context
import android.content.Intent
import android.os.Environment
import androidx.core.content.FileProvider
import com.example.garminpulse.theme.AppThemeMode
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import java.io.File
import java.time.LocalDate

class GarminPulseRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("garmin_pulse_prefs", Context.MODE_PRIVATE)
    private val db = GarminLocalDatabase(context)
    private val apiClient = GarminPersonalApiClient()
    private val intervalsClient = IntervalsIcuClient()
    private val syncServerClient = SyncServerClient()
    private val weatherClient = OpenMeteoWeatherClient()

    private suspend fun enrichWeatherIfMissing(activity: GarminActivity): GarminActivity {
        if (activity.weatherTempC != null) return activity
        val firstGps = activity.gpsTrack.firstOrNull { it.lat != 0.0 && it.lon != 0.0 }
        val lat = activity.startLat.takeIf { it != 0.0 } ?: firstGps?.lat ?: 0.0
        val lon = activity.startLon.takeIf { it != 0.0 } ?: firstGps?.lon ?: 0.0
        if (lat == 0.0 && lon == 0.0) return activity
        val w = weatherClient.fetchActivityWeather(lat, lon, activity.startTimeLocal) ?: return activity
        return activity.copy(
            startLat = lat,
            startLon = lon,
            weatherTempC = w.tempC,
            weatherApparentTempC = w.apparentTempC,
            weatherWindKmh = w.windKmh,
            weatherPrecipitationMm = w.precipitationMm,
            weatherCode = w.weatherCode,
        )
    }

    fun getApiConfig(): ApiConnectionConfig {
        return ApiConnectionConfig(
            personalApiKey = prefs.getString("personal_api_key", "") ?: "",
            bearerToken = prefs.getString("bearer_token", "") ?: "",
            tokenExpiresAtMillis = prefs.getLong("token_expires_at", 0L),
            geminiApiKey = prefs.getString("gemini_api_key", "") ?: "",
            geminiModel = prefs.getString("gemini_model", "gemini-3.5-flash-lite") ?: "gemini-3.5-flash-lite",
            intervalsAthleteId = prefs.getString("intervals_athlete_id", "") ?: "",
            intervalsApiKey = prefs.getString("intervals_api_key", "") ?: "",
            syncServerUrl = prefs.getString("sync_server_url", "") ?: "",
            syncServerToken = prefs.getString("sync_server_token", "") ?: "",
            watchModel = "",
            lastSyncTimestamp = prefs.getLong("last_sync_ts", System.currentTimeMillis()),
        )
    }

    fun saveApiConfig(config: ApiConnectionConfig) {
        prefs.edit()
            .putString("personal_api_key", config.personalApiKey.trim())
            .putString("bearer_token", config.bearerToken.trim())
            .putLong("token_expires_at", config.tokenExpiresAtMillis)
            .putString("gemini_api_key", config.geminiApiKey.trim())
            .putString("gemini_model", config.geminiModel.trim())
            .putString("intervals_athlete_id", config.intervalsAthleteId.trim())
            .putString("intervals_api_key", config.intervalsApiKey.trim())
            .putString("sync_server_url", config.syncServerUrl.trim())
            .putString("sync_server_token", config.syncServerToken.trim())
            .remove("watch_model")
            .putLong("last_sync_ts", config.lastSyncTimestamp)
            .apply()
    }

    fun getPlanUpdatedAt(): Long = prefs.getLong("plan_updated_at", 0L)

    private fun bumpPlanUpdatedAt() {
        prefs.edit().putLong("plan_updated_at", System.currentTimeMillis()).apply()
    }

    fun getThemeMode(): AppThemeMode {
        val raw = prefs.getString("theme_mode", AppThemeMode.AUTO.name)
        return runCatching { AppThemeMode.valueOf(raw ?: AppThemeMode.AUTO.name) }
            .getOrDefault(AppThemeMode.AUTO)
    }

    fun setThemeMode(mode: AppThemeMode) {
        prefs.edit().putString("theme_mode", mode.name).apply()
    }

    fun getHeroSectionConfig(): HeroSectionConfig {
        val ring = prefs.getString("hero_ring_metric", HeroMetricType.STEPS.id) ?: HeroMetricType.STEPS.id
        val s1 = prefs.getString("hero_slot1_metric", HeroMetricType.HEART_RATE.id) ?: HeroMetricType.HEART_RATE.id
        val s2 = prefs.getString("hero_slot2_metric", HeroMetricType.BODY_BATTERY.id) ?: HeroMetricType.BODY_BATTERY.id
        val s3 = prefs.getString("hero_slot3_metric", HeroMetricType.SLEEP.id) ?: HeroMetricType.SLEEP.id
        return HeroSectionConfig(
            ringMetric = HeroMetricType.values().firstOrNull { it.id == ring } ?: HeroMetricType.STEPS,
            slot1Metric = HeroMetricType.values().firstOrNull { it.id == s1 } ?: HeroMetricType.HEART_RATE,
            slot2Metric = HeroMetricType.values().firstOrNull { it.id == s2 } ?: HeroMetricType.BODY_BATTERY,
            slot3Metric = HeroMetricType.values().firstOrNull { it.id == s3 } ?: HeroMetricType.SLEEP,
        )
    }

    fun saveHeroSectionConfig(config: HeroSectionConfig) {
        prefs.edit()
            .putString("hero_ring_metric", config.ringMetric.id)
            .putString("hero_slot1_metric", config.slot1Metric.id)
            .putString("hero_slot2_metric", config.slot2Metric.id)
            .putString("hero_slot3_metric", config.slot3Metric.id)
            .apply()
    }

    fun getDailyHealthHistory(): List<DailyHealthSummary> {
        val health = db.getAllDailyHealth()
        val activities = db.getAllActivities()
        val today = health.firstOrNull()
        if (today != null && (today.acuteLoad != 254 || today.trainingReadinessScore != 46) && activities.isNotEmpty()) {
            val updated = apiClient.recalculateHistoricalLoadAndRecovery(health, activities)
            db.upsertDailyHealthList(updated)
            return updated
        }
        return health
    }

    fun getActivities(): List<GarminActivity> = db.getAllActivities()

    suspend fun enrichActivityIfNeeded(activity: GarminActivity): GarminActivity {
        val needsDetails = activity.splits.isEmpty() ||
            activity.timeSeries.heartRateBpm.isEmpty() ||
            (activity.distanceMeters >= 200f && activity.gpsTrack.count { it.lat != 0.0 && it.lon != 0.0 } < 2)
        var updated = activity
        if (needsDetails) {
            val cfg = getApiConfig()
            val isCycling = activity.sportType.uppercase().let { it.contains("CYCL") || it.contains("BIK") }
            var token = cfg.bearerToken
            var tokenExpiresAt = cfg.tokenExpiresAtMillis
            val hasValidCached = token.isNotBlank() && tokenExpiresAt > (System.currentTimeMillis() + 60_000L)
            if (!hasValidCached && cfg.personalApiKey.isNotBlank()) {
                val refreshed = apiClient.exchangePersonalApiKeyForToken(cfg.personalApiKey).getOrNull()
                if (refreshed != null) {
                    token = refreshed.bearerToken
                    tokenExpiresAt = refreshed.expiresAtMillis
                    saveApiConfig(cfg.copy(bearerToken = token, tokenExpiresAtMillis = tokenExpiresAt))
                }
            }
            if (token.isNotBlank()) {
                var enrichment = apiClient.fetchActivityDetailsAndTimeSeries(token, activity.activityId, isCycling = isCycling)
                if (enrichment.gpsTrack.isEmpty() && enrichment.splits.isEmpty() && enrichment.timeSeries.heartRateBpm.isEmpty() && cfg.personalApiKey.isNotBlank()) {
                    val refreshed = apiClient.exchangePersonalApiKeyForToken(cfg.personalApiKey).getOrNull()
                    if (refreshed != null && refreshed.bearerToken != token) {
                        token = refreshed.bearerToken
                        tokenExpiresAt = refreshed.expiresAtMillis
                        saveApiConfig(cfg.copy(bearerToken = token, tokenExpiresAtMillis = tokenExpiresAt))
                        enrichment = apiClient.fetchActivityDetailsAndTimeSeries(token, activity.activityId, isCycling = isCycling)
                    }
                }
                if (enrichment.splits.isNotEmpty() || enrichment.gpsTrack.isNotEmpty() || enrichment.timeSeries.heartRateBpm.isNotEmpty() || enrichment.recoveryTimeMinutes > 0) {
                    val firstGps = enrichment.gpsTrack.firstOrNull { it.lat != 0.0 && it.lon != 0.0 }
                    updated = activity.copy(
                        gpsTrack = enrichment.gpsTrack.ifEmpty { activity.gpsTrack },
                        timeSeries = if (enrichment.timeSeries.heartRateBpm.isNotEmpty()) enrichment.timeSeries else activity.timeSeries,
                        splits = enrichment.splits.ifEmpty { activity.splits },
                        recoveryTimeMinutes = enrichment.recoveryTimeMinutes.takeIf { it > 0 } ?: activity.recoveryTimeMinutes,
                        startLat = activity.startLat.takeIf { it != 0.0 } ?: firstGps?.lat ?: 0.0,
                        startLon = activity.startLon.takeIf { it != 0.0 } ?: firstGps?.lon ?: 0.0,
                    )
                }
            }
        }
        updated = enrichWeatherIfMissing(updated)
        if (updated != activity) {
            db.upsertActivities(listOf(updated))
        }
        return updated
    }

    fun getWorkouts(): List<StructuredWorkout> = db.getAllWorkouts()

    fun getDatabaseStats(): Triple<Int, Int, Int> = db.getDatabaseStats()

    fun generateAndSaveCoachWorkout(
        focus: AiCoachEngine.TrainingFocus,
        customNote: String,
    ): StructuredWorkout {
        val health = db.getAllDailyHealth()
        val activities = db.getAllActivities()
        val today = health.firstOrNull() ?: DailyHealthSummary.empty()
        val workout = AiCoachEngine.generatePersonalizedWorkout(
            todayHealth = today,
            history = health,
            recentActivities = activities,
            focus = focus,
            customGoalNote = customNote,
            thresholdOverrideSecKm = getPaceThresholdOverrideSecKm(),
        ).alignWithGarminHrZones(today.hrZoneFloors, today.maxHrConfigured)
        db.upsertWorkout(workout)
        return workout
    }

    fun markWorkoutSynced(workout: StructuredWorkout): StructuredWorkout {
        val updated = workout.copy(syncedToWatch = true)
        db.upsertWorkout(updated)
        val currentPlanned = getPlannedWorkouts()
        var changed = false
        val updatedPlanned = currentPlanned.map { p ->
            val matches = p.workout.id == workout.id ||
                (p.scheduledDate == workout.targetDate && p.workout.title == workout.title)
            if (matches && !p.workout.syncedToWatch) {
                changed = true
                p.copy(workout = p.workout.copy(syncedToWatch = true))
            } else p
        }
        if (changed) {
            savePlannedWorkouts(updatedPlanned)
        }
        return updated
    }

    fun saveWorkout(workout: StructuredWorkout) {
        db.upsertWorkout(workout)
    }

    fun getCustomCoachPrompt(): String = prefs.getString("custom_coach_prompt", "") ?: ""

    fun saveCustomCoachPrompt(prompt: String) {
        prefs.edit().putString("custom_coach_prompt", prompt.trim()).apply()
    }

    fun getPaceThresholdOverrideSecKm(): Int = prefs.getInt("pace_threshold_override_sec_km", 0)

    fun getPaceOverrideAppliedDate(): String = prefs.getString("pace_override_applied_date", "") ?: ""

    fun getDismissedPaceRecKey(): String = prefs.getString("pace_rec_dismissed_key", "") ?: ""

    fun dismissPaceRecommendation(key: String) {
        prefs.edit().putString("pace_rec_dismissed_key", key).apply()
    }

    fun applyPaceThresholdOverride(newThresholdSecKm: Int, todayDateStr: String): Int {
        prefs.edit()
            .putInt("pace_threshold_override_sec_km", newThresholdSecKm)
            .putString("pace_override_applied_date", todayDateStr)
            .apply()
        val newZones = DynamicPaceZones(
            thresholdPaceSecKm = newThresholdSecKm,
            sampleRunCount = 0,
            windowDays = 60,
        )
        var updatedCount = 0
        val updatedPlanned = getPlannedWorkouts().map { planned ->
            if (planned.scheduledDate >= todayDateStr && planned.workout.sportType.contains("RUN", ignoreCase = true)) {
                updatedCount++
                planned.copy(workout = planned.workout.applyPaceZones(newZones))
            } else {
                planned
            }
        }
        if (updatedCount > 0) {
            savePlannedWorkouts(updatedPlanned)
        }
        return updatedCount
    }

    private val jsonSerializer = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun getCachedDailyBriefings(): Map<String, AiDailyBriefing> {
        val raw = prefs.getString("ai_daily_briefings_cache", null) ?: return emptyMap()
        return runCatching { jsonSerializer.decodeFromString<Map<String, AiDailyBriefing>>(raw) }.getOrDefault(emptyMap())
    }

    fun saveCachedDailyBriefing(briefing: AiDailyBriefing) {
        val updated = (getCachedDailyBriefings() + (briefing.date to briefing))
            .entries
            .sortedByDescending { it.key }
            .take(14)
            .associate { it.key to it.value }
        prefs.edit().putString("ai_daily_briefings_cache", jsonSerializer.encodeToString(updated)).apply()
    }

    fun getPlannedWorkouts(): List<PlannedWorkout> {
        val raw = prefs.getString("calendar_planned_workouts", null) ?: return emptyList()
        return runCatching { jsonSerializer.decodeFromString<List<PlannedWorkout>>(raw) }.getOrDefault(emptyList())
    }

    fun savePlannedWorkouts(workouts: List<PlannedWorkout>) {
        prefs.edit()
            .putString("calendar_planned_workouts", jsonSerializer.encodeToString(workouts))
            .putLong("plan_updated_at", System.currentTimeMillis())
            .apply()
    }

    fun getRestDays(): Set<String> {
        return prefs.getStringSet("calendar_rest_days", emptySet())?.toSet() ?: emptySet()
    }

    fun markDayAsRestDay(dateStr: String) {
        val current = getRestDays().toMutableSet()
        current.add(dateStr)
        prefs.edit()
            .putStringSet("calendar_rest_days", current)
            .putLong("plan_updated_at", System.currentTimeMillis())
            .apply()
    }

    fun removeDayFromRestDays(dateStr: String) {
        val current = getRestDays().toMutableSet()
        current.remove(dateStr)
        prefs.edit()
            .putStringSet("calendar_rest_days", current)
            .putLong("plan_updated_at", System.currentTimeMillis())
            .apply()
    }

    fun clearAllRestDays() {
        prefs.edit()
            .remove("calendar_rest_days")
            .putLong("plan_updated_at", System.currentTimeMillis())
            .apply()
    }

    fun getCyclingGuidanceMode(): CyclingGuidanceMode {
        val raw = prefs.getString("cycling_guidance_mode", CyclingGuidanceMode.HEART_RATE.name)
        return runCatching { CyclingGuidanceMode.valueOf(raw ?: "") }.getOrDefault(CyclingGuidanceMode.HEART_RATE)
    }

    fun saveCyclingGuidanceMode(mode: CyclingGuidanceMode) {
        prefs.edit().putString("cycling_guidance_mode", mode.name).apply()
        bumpPlanUpdatedAt()
    }

    fun getCyclingFtpWatts(): Int =
        prefs.getInt("cycling_ftp_watts", 220).coerceIn(100, 500)

    fun saveCyclingFtpWatts(ftp: Int) {
        prefs.edit().putInt("cycling_ftp_watts", ftp.coerceIn(100, 500)).apply()
        bumpPlanUpdatedAt()
    }

    fun getActiveTrainingPlan(): TrainingPlan? {
        val raw = prefs.getString("active_training_plan", null) ?: return null
        return runCatching { jsonSerializer.decodeFromString<TrainingPlan>(raw) }.getOrNull()
    }

    fun saveActiveTrainingPlan(plan: TrainingPlan?) {
        val ed = prefs.edit().putLong("plan_updated_at", System.currentTimeMillis())
        if (plan == null) {
            ed.remove("active_training_plan").apply()
        } else {
            ed.putString("active_training_plan", jsonSerializer.encodeToString(plan)).apply()
        }
    }

    fun addOrUpdatePlannedWorkout(workout: PlannedWorkout) {
        addOrUpdatePlannedWorkouts(listOf(workout))
    }

    fun addOrUpdatePlannedWorkouts(workouts: List<PlannedWorkout>) {
        if (workouts.isEmpty()) return
        val incomingIds = workouts.map { it.id }.toSet()
        val incomingDateSports = workouts.map { it.scheduledDate to it.workout.sportType.uppercase() }.toSet()
        val incomingDates = workouts.map { it.scheduledDate }.toSet()
        val restSet = getRestDays().toMutableSet()
        restSet.removeAll(incomingDates)
        prefs.edit().putStringSet("calendar_rest_days", restSet).apply()

        val remaining = getPlannedWorkouts().filterNot {
            it.id in incomingIds || (it.scheduledDate to it.workout.sportType.uppercase()) in incomingDateSports
        }
        val merged = (remaining + workouts).sortedWith(compareBy({ it.scheduledDate }, { it.workout.sportType }))
        savePlannedWorkouts(merged)
    }

    fun replaceTrainingPlan(plan: TrainingPlan, workouts: List<PlannedWorkout>) {
        saveActiveTrainingPlan(plan)
        val nonPlanWorkouts = getPlannedWorkouts().filter { it.planId == null }
        val newDateSports = workouts.map { it.scheduledDate to it.workout.sportType.uppercase() }.toSet()
        val newDates = workouts.map { it.scheduledDate }.toSet()
        val restSet = getRestDays().toMutableSet()
        restSet.removeAll(newDates)
        prefs.edit().putStringSet("calendar_rest_days", restSet).apply()

        val merged = (nonPlanWorkouts.filterNot { (it.scheduledDate to it.workout.sportType.uppercase()) in newDateSports } + workouts)
            .sortedWith(compareBy({ it.scheduledDate }, { it.workout.sportType }))
        savePlannedWorkouts(merged)
    }

    fun clearActiveTrainingPlan() {
        saveActiveTrainingPlan(null)
        val remaining = getPlannedWorkouts().filter { it.planId == null }
        savePlannedWorkouts(remaining)
    }

    data class MoveOrSwapResult(
        val movedWorkout: PlannedWorkout,
        val swappedWith: PlannedWorkout? = null,
    )

    data class CoachCalendarApplySummary(
        val movedCount: Int,
        val restDayCount: Int,
        val addedCount: Int,
    )

    /**
     * Applies AI Coach calendar rescheduling atomically in strict order:
     * 1) Move non-completed planned workouts (fromDate -> toDate)
     * 2) Clear non-completed planned workouts on restDays & mark them as Rest Days
     * 3) Upsert newly scheduled / return-to-training workouts
     */
    fun applyCoachCalendarActions(
        moves: List<CoachWorkoutMove>,
        restDaysToSet: List<String>,
        newWorkouts: List<PlannedWorkout>,
    ): CoachCalendarApplySummary {
        var current = getPlannedWorkouts().toMutableList()
        val restSet = getRestDays().toMutableSet()
        var movedCount = 0
        var restDayCount = 0

        // 1. Moves
        for (move in moves) {
            val idxList = current.indices.filter {
                current[it].scheduledDate == move.fromDate && !current[it].isCompleted
            }
            for (idx in idxList) {
                val src = current[idx]
                current[idx] = src.copy(
                    scheduledDate = move.toDate,
                    workout = src.workout.copy(targetDate = move.toDate),
                )
                movedCount++
            }
            if (idxList.isNotEmpty()) {
                restSet.remove(move.toDate)
            }
        }

        // 2. Rest days
        val distinctRest = restDaysToSet.distinct()
        for (d in distinctRest) {
            current.removeAll { it.scheduledDate == d && !it.isCompleted }
            restSet.add(d)
            restDayCount++
        }

        // 3. New / replacement workouts
        if (newWorkouts.isNotEmpty()) {
            val incomingIds = newWorkouts.map { it.id }.toSet()
            val incomingDateSports = newWorkouts.map { it.scheduledDate to it.workout.sportType.uppercase() }.toSet()
            val incomingDates = newWorkouts.map { it.scheduledDate }.toSet()
            restSet.removeAll(incomingDates)
            current = current.filterNot {
                it.id in incomingIds || (it.scheduledDate to it.workout.sportType.uppercase()) in incomingDateSports
            }.toMutableList()
            current.addAll(newWorkouts)
        }

        val sorted = current.sortedWith(compareBy({ it.scheduledDate }, { it.workout.sportType }))
        prefs.edit().putStringSet("calendar_rest_days", restSet).apply()
        savePlannedWorkouts(sorted)
        return CoachCalendarApplySummary(
            movedCount = movedCount,
            restDayCount = restDayCount,
            addedCount = newWorkouts.size,
        )
    }

    fun moveOrSwapPlannedWorkout(source: PlannedWorkout, targetDateStr: String): MoveOrSwapResult {
        val oldDate = source.scheduledDate
        if (oldDate == targetDateStr) return MoveOrSwapResult(source, null)

        val current = getPlannedWorkouts()
        val resolvedId = if (source.id == "daily-suggested-today") {
            "planned-${source.workout.id}"
        } else {
            source.id
        }
        val movedSource = source.copy(
            id = resolvedId,
            scheduledDate = targetDateStr,
            workout = source.workout.copy(targetDate = targetDateStr),
        )

        val existingOnTarget = current.firstOrNull {
            it.scheduledDate == targetDateStr &&
                it.id != source.id &&
                it.workout.sportType.equals(source.workout.sportType, ignoreCase = true)
        } ?: current.firstOrNull {
            it.scheduledDate == targetDateStr && it.id != source.id
        }

        val restSet = getRestDays().toMutableSet()
        restSet.remove(targetDateStr)

        return if (existingOnTarget != null) {
            val movedTarget = existingOnTarget.copy(
                scheduledDate = oldDate,
                workout = existingOnTarget.workout.copy(targetDate = oldDate),
            )
            restSet.remove(oldDate)
            prefs.edit().putStringSet("calendar_rest_days", restSet).apply()

            val updated = current
                .filterNot { it.id == source.id || it.id == existingOnTarget.id } +
                listOf(movedSource, movedTarget)
            savePlannedWorkouts(updated.sortedWith(compareBy({ it.scheduledDate }, { it.workout.sportType })))
            MoveOrSwapResult(movedSource, movedTarget)
        } else {
            val updated = current.filterNot { it.id == source.id } + movedSource
            savePlannedWorkouts(updated.sortedWith(compareBy({ it.scheduledDate }, { it.workout.sportType })))

            val todayStr = LocalDate.now().toString()
            val remainingOnOldDate = updated.any { it.scheduledDate == oldDate }
            if (oldDate == todayStr && getActiveTrainingPlan() == null && !remainingOnOldDate) {
                restSet.add(oldDate)
            }
            prefs.edit().putStringSet("calendar_rest_days", restSet).apply()
            MoveOrSwapResult(movedSource, null)
        }
    }

    fun reschedulePlannedWorkout(workoutId: String, newDate: String) {
        val target = getPlannedWorkouts().firstOrNull { it.id == workoutId } ?: return
        moveOrSwapPlannedWorkout(target, newDate)
    }

    fun deletePlannedWorkout(workoutId: String, dateStr: String? = null) {
        val current = getPlannedWorkouts()
        val target = current.firstOrNull { it.id == workoutId }
        val dateToMark = dateStr ?: target?.scheduledDate ?: if (workoutId == "daily-suggested-today") java.time.LocalDate.now().toString() else null

        val remaining = current.filterNot { it.id == workoutId }
        savePlannedWorkouts(remaining)

        if (dateToMark != null) {
            markDayAsRestDay(dateToMark)
        }
    }

    fun togglePlannedWorkoutCompleted(
        workoutId: String,
        fallbackItem: PlannedWorkout? = null,
    ): Pair<List<PlannedWorkout>, Boolean> {
        val current = getPlannedWorkouts()
        val exists = current.any { it.id == workoutId }
        if (!exists && fallbackItem != null) {
            val persisted = fallbackItem.copy(
                id = "planned-${fallbackItem.workout.id}",
                isCompleted = true,
            )
            removeDayFromRestDays(persisted.scheduledDate)
            val updated = current + persisted
            savePlannedWorkouts(updated)
            return updated to true
        }
        var nowCompleted = false
        val updated = current.map { item ->
            if (item.id == workoutId) {
                nowCompleted = !item.isCompleted
                item.copy(isCompleted = nowCompleted)
            } else {
                item
            }
        }
        savePlannedWorkouts(updated)
        return updated to nowCompleted
    }

    fun markPlannedWorkoutCompleted(plannedItem: PlannedWorkout): List<PlannedWorkout> {
        val current = getPlannedWorkouts()
        val targetId = if (plannedItem.id == "daily-suggested-today") {
            "planned-${plannedItem.workout.id}"
        } else {
            plannedItem.id
        }
        val exists = current.any { it.id == targetId || it.id == plannedItem.id }
        val updated = if (exists) {
            current.map { item ->
                if (item.id == targetId || item.id == plannedItem.id) item.copy(isCompleted = true) else item
            }
        } else {
            removeDayFromRestDays(plannedItem.scheduledDate)
            current + plannedItem.copy(id = targetId, isCompleted = true)
        }
        savePlannedWorkouts(updated)
        return updated
    }

    /**
     * Exchanges the Personal API Key for a 24-hour Bearer Token and syncs recent health & activity data
     * into the local SQLite database.
     */
    suspend fun syncWithGarminPersonalApi(personalApiKey: String): Result<String> {
        val currentConfig = getApiConfig()
        var bearerToken = currentConfig.bearerToken
        var tokenExpiresAt = currentConfig.tokenExpiresAtMillis

        val hasValidCachedToken = bearerToken.isNotBlank() &&
            tokenExpiresAt > (System.currentTimeMillis() + 60_000L) &&
            currentConfig.personalApiKey == personalApiKey

        if (!hasValidCachedToken) {
            val tokenRes = apiClient.exchangePersonalApiKeyForToken(personalApiKey)
            if (tokenRes.isFailure) {
                return Result.failure(
                    tokenRes.exceptionOrNull() ?: IllegalStateException("Token-Austausch fehlgeschlagen")
                )
            }
            val tokenData = tokenRes.getOrThrow()
            bearerToken = tokenData.bearerToken
            tokenExpiresAt = tokenData.expiresAtMillis
        }

        // 1. Fetch activities first (including real GPS polylines & Training Effect / Load) with 401 token refresh retry
        val cachedLatestHealth = db.getAllDailyHealth().firstOrNull()
        val initialRhr = cachedLatestHealth?.restingHeartRate?.takeIf { it in 32..95 } ?: 45
        val initialMaxHr = cachedLatestHealth?.maxHrConfigured?.takeIf { it in 140..220 } ?: 187

        var actRes = apiClient.fetchRecentActivities(bearerToken, limit = 60, restingHr = initialRhr, maxHr = initialMaxHr)
        if (actRes.isFailure && actRes.exceptionOrNull()?.message?.contains("401") == true) {
            val refresh = apiClient.exchangePersonalApiKeyForToken(personalApiKey)
            if (refresh.isSuccess) {
                val fresh = refresh.getOrThrow()
                bearerToken = fresh.bearerToken
                tokenExpiresAt = fresh.expiresAtMillis
                actRes = apiClient.fetchRecentActivities(bearerToken, limit = 60, restingHr = initialRhr, maxHr = initialMaxHr)
            }
        }
        val fetchedActivities = actRes.getOrNull().orEmpty()

        // Combine freshly fetched activities with existing local activities, preserving cached GPS/weather/splits
        val existingActivities = db.getAllActivities()
        val existingById = existingActivities.associateBy { it.activityId }
        var weatherBudget = 8
        val mergedActivities = fetchedActivities.map { fresh ->
            val ex = existingById[fresh.activityId]
            var merged = if (ex != null) {
                fresh.copy(
                    gpsTrack = fresh.gpsTrack.ifEmpty { ex.gpsTrack },
                    timeSeries = if (fresh.timeSeries.heartRateBpm.isNotEmpty()) fresh.timeSeries else ex.timeSeries,
                    splits = fresh.splits.ifEmpty { ex.splits },
                    recoveryTimeMinutes = fresh.recoveryTimeMinutes.takeIf { it > 0 } ?: ex.recoveryTimeMinutes,
                    startLat = fresh.startLat.takeIf { it != 0.0 } ?: ex.startLat,
                    startLon = fresh.startLon.takeIf { it != 0.0 } ?: ex.startLon,
                    weatherTempC = fresh.weatherTempC ?: ex.weatherTempC,
                    weatherApparentTempC = fresh.weatherApparentTempC ?: ex.weatherApparentTempC,
                    weatherWindKmh = fresh.weatherWindKmh ?: ex.weatherWindKmh,
                    weatherPrecipitationMm = fresh.weatherPrecipitationMm ?: ex.weatherPrecipitationMm,
                    weatherCode = fresh.weatherCode ?: ex.weatherCode,
                )
            } else fresh
            if (merged.weatherTempC == null && weatherBudget > 0 && (merged.startLat != 0.0 || merged.gpsTrack.any { it.lat != 0.0 })) {
                weatherBudget--
                merged = enrichWeatherIfMissing(merged)
            }
            merged
        }
        val allActivities = (mergedActivities + existingActivities)
            .distinctBy { it.activityId }
            .sortedByDescending { it.date }

        // 2. Fetch recent health summaries with 401 token refresh retry.
        // If history already exists in SQLite, a fast incremental 7-day sync is 10x faster (<1s) and avoids rate-limits.
        val hasExistingHistory = db.getAllDailyHealth().size > 14
        val syncDays = if (hasExistingHistory) 7 else 90

        var healthRes = apiClient.fetchRecentHealthSummaries(
            bearerToken = bearerToken,
            days = syncDays,
            recentActivities = allActivities,
        )
        if (healthRes.isFailure && healthRes.exceptionOrNull()?.message?.contains("401") == true) {
            val refresh = apiClient.exchangePersonalApiKeyForToken(personalApiKey)
            if (refresh.isSuccess) {
                val fresh = refresh.getOrThrow()
                bearerToken = fresh.bearerToken
                tokenExpiresAt = fresh.expiresAtMillis
                healthRes = apiClient.fetchRecentHealthSummaries(
                    bearerToken = bearerToken,
                    days = syncDays,
                    recentActivities = allActivities,
                )
            }
        }

        var syncedHealthCount = 0
        var syncedActCount = 0

        if (mergedActivities.isNotEmpty()) {
            db.upsertActivities(mergedActivities)
            syncedActCount = mergedActivities.size
        }

        healthRes.getOrNull()?.let { list ->
            if (list.isNotEmpty()) {
                val fullHealthByDate = db.getAllDailyHealth().associateBy { it.date }
                val mergedFresh = list.map { fresh ->
                    val existing = fullHealthByDate[fresh.date]
                    if (existing != null) {
                        fresh.copy(
                            intradayHeartRateValues = fresh.intradayHeartRateValues.ifEmpty { existing.intradayHeartRateValues },
                            intradayHeartRateTimes = fresh.intradayHeartRateTimes.ifEmpty { existing.intradayHeartRateTimes },
                            intradayBodyBatteryValues = fresh.intradayBodyBatteryValues.ifEmpty { existing.intradayBodyBatteryValues },
                            intradayBodyBatteryTimes = fresh.intradayBodyBatteryTimes.ifEmpty { existing.intradayBodyBatteryTimes },
                            intradayStressValues = fresh.intradayStressValues.ifEmpty { existing.intradayStressValues },
                            intradayStressTimes = fresh.intradayStressTimes.ifEmpty { existing.intradayStressTimes },
                            hrvIntranightValues = fresh.hrvIntranightValues.ifEmpty { existing.hrvIntranightValues },
                            hrvIntranightTimes = fresh.hrvIntranightTimes.ifEmpty { existing.hrvIntranightTimes },
                        )
                    } else {
                        fresh
                    }
                }
                val merged = (mergedFresh + fullHealthByDate.values)
                    .distinctBy { it.date }
                    .sortedByDescending { it.date }
                val latest = merged.firstOrNull()
                val updatedActivities = apiClient.recalculateActivityMetrics(
                    activities = allActivities,
                    restingHr = latest?.restingHeartRate?.takeIf { it in 32..95 } ?: initialRhr,
                    maxHr = latest?.maxHrConfigured?.takeIf { it in 140..220 } ?: initialMaxHr,
                )
                if (updatedActivities.isNotEmpty()) {
                    db.upsertActivities(updatedActivities)
                }
                val finalized = apiClient.recalculateHistoricalLoadAndRecovery(merged, updatedActivities)
                db.upsertDailyHealthList(finalized)
                syncedHealthCount = list.size
            }
        }

        if (syncedHealthCount > 0 || syncedActCount > 0) {
            generateAndSaveCoachWorkout(
                focus = AiCoachEngine.TrainingFocus.AUTO_READINESS,
                customNote = "",
            )
        }

        saveApiConfig(
            currentConfig.copy(
                personalApiKey = personalApiKey,
                bearerToken = bearerToken,
                tokenExpiresAtMillis = tokenExpiresAt,
                lastSyncTimestamp = System.currentTimeMillis(),
            )
        )

        if (syncedHealthCount == 0 && syncedActCount == 0) {
            val actErr = actRes.exceptionOrNull()?.message
            val healthErr = healthRes.exceptionOrNull()?.message
            val detail = listOfNotNull(actErr, healthErr).firstOrNull() ?: "Garmin Connect lieferte keine Datensätze."
            return Result.failure(IllegalStateException(detail))
        }

        val latestHealth = healthRes.getOrNull()?.firstOrNull()
        val syncTimeFormatted = latestHealth?.formatGarminSyncTime().orEmpty()
        val timeSuffix = if (syncTimeFormatted.isNotBlank()) " (Stand Uhr: $syncTimeFormatted)" else ""

        return Result.success(
            "Garmin Connect synchronisiert! • $syncedHealthCount Tage aktualisiert$timeSuffix."
        )
    }

    /**
     * Exports a [StructuredWorkout] as a binary Garmin .FIT Workout file and opens the Android share sheet
     * (or saves to app files) so it can be transferred to a Garmin watch (GARMIN/NewFiles) or Garmin Connect.
     */
    fun exportAndShareFitWorkoutFile(
        workout: StructuredWorkout,
        guidanceMode: TargetGuidanceMode = TargetGuidanceMode.HEART_RATE,
        cyclingGuidanceMode: CyclingGuidanceMode = CyclingGuidanceMode.HEART_RATE,
    ): Result<File> = runCatching {
        val fitBytes = FitWorkoutEncoder.encodeWorkoutToFitBytes(workout, guidanceMode, cyclingGuidanceMode)
        val dir = File(context.cacheDir, "workouts").apply { mkdirs() }
        val isCycling = workout.sportType.uppercase().contains("CYCL")
        val modeSuffix = when {
            isCycling && cyclingGuidanceMode == CyclingGuidanceMode.POWER -> "WATT"
            isCycling -> "RAD_HF"
            guidanceMode == TargetGuidanceMode.HEART_RATE -> "HF"
            else -> "PACE"
        }
        val safeTitle = workout.title
            .replace(Regex("[^a-zA-Z0-9_-]"), "_")
            .take(20)
        val fileName = "${safeTitle}_${workout.targetDate}_${modeSuffix}.fit"
        val file = File(dir, fileName)
        file.writeBytes(fitBytes)

        // Also save to public Downloads so the user can easily find it in the "Files" app or copy via USB to watch
        runCatching {
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            if (downloadsDir.exists() || downloadsDir.mkdirs()) {
                val publicFile = File(downloadsDir, fileName)
                publicFile.writeBytes(fitBytes)
            }
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        // Native Android Chooser: allows sending via Quick Share, Drive, Files, USB, etc.
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/octet-stream"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Garmin Training: ${workout.title} [${guidanceMode.shortLabel}]")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Workout übertragen (.FIT für Garmin-Uhr)").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(chooser)
        markWorkoutSynced(workout)
        file
    }

    /**
     * Tries direct API push first; if Personal API is read-only or no web token is set,
     * exports the .FIT workout file for the Garmin watch.
     */
    suspend fun sendWorkoutToEpixWatch(
        workout: StructuredWorkout,
        guidanceMode: TargetGuidanceMode = TargetGuidanceMode.HEART_RATE,
        cyclingGuidanceMode: CyclingGuidanceMode = getCyclingGuidanceMode(),
        ftpWatts: Int = getCyclingFtpWatts(),
    ): Result<String> {
        val config = getApiConfig()

        // 1. Intervals.icu Cloud-to-Cloud Garmin Push (Automatischer Over-The-Air Sync auf die Uhr)
        if (config.intervalsAthleteId.isNotBlank() && config.intervalsApiKey.isNotBlank()) {
            val targetDate = workout.targetDate.takeIf { it.isNotBlank() } ?: LocalDate.now().toString()
            val intervalsRes = intervalsClient.pushWorkoutToIntervals(
                athleteId = config.intervalsAthleteId,
                apiKey = config.intervalsApiKey,
                workout = workout,
                guidanceMode = guidanceMode,
                cyclingGuidanceMode = cyclingGuidanceMode,
                ftpWatts = ftpWatts,
                date = targetDate,
            )
            if (intervalsRes.isSuccess) {
                markWorkoutSynced(workout)
                return intervalsRes
            }
        }

        // 2. Fallback: .FIT Datei für USB / NewFiles Ordner
        val fitFileRes = exportAndShareFitWorkoutFile(workout, guidanceMode, cyclingGuidanceMode)
        return fitFileRes.map { file ->
            "✓ .FIT-Workout in Downloads gespeichert (${file.name})! Kopiere die Datei per USB in GARMIN/NewFiles auf deiner Garmin-Uhr."
        }
    }

    suspend fun syncWithPiServer(forcePush: Boolean = false): Result<String> {
        val cfg = getApiConfig()
        val url = cfg.syncServerUrl.trim()
        if (url.isBlank()) {
            return Result.failure(IllegalStateException("Keine Server-URL hinterlegt."))
        }
        val token = cfg.syncServerToken.trim()

        val remoteRes = syncServerClient.pullState(url, token)
        if (remoteRes.isFailure) {
            return Result.failure(
                remoteRes.exceptionOrNull() ?: IllegalStateException("Sync-Server nicht erreichbar")
            )
        }
        val remote = remoteRes.getOrThrow()
        val localUpdatedAt = getPlanUpdatedAt()

        val allHealth = db.getAllDailyHealth()
            .sortedByDescending { it.date }
            .take(90)
            .mapIndexed { idx, day ->
                if (idx < 7) {
                    day
                } else {
                    day.copy(
                        hrvIntranightValues = emptyList(),
                        hrvIntranightTimes = emptyList(),
                        intradayHeartRateValues = emptyList(),
                        intradayHeartRateTimes = emptyList(),
                        intradayBodyBatteryValues = emptyList(),
                        intradayBodyBatteryTimes = emptyList(),
                        intradayStressValues = emptyList(),
                        intradayStressTimes = emptyList(),
                    )
                }
            }
        var gpsBudget = 25
        val compactActivities = db.getAllActivities().take(60).map { act ->
            val validGps = act.gpsTrack.filter { it.lat != 0.0 && it.lon != 0.0 }
            val compactTrack = if (gpsBudget > 0 && validGps.size >= 2) {
                gpsBudget--
                val step = (validGps.size / 120).coerceAtLeast(1)
                validGps
                    .filterIndexed { i, _ -> i % step == 0 || i == validGps.lastIndex }
                    .map { pt ->
                        GpsPoint(
                            x = pt.x,
                            y = pt.y,
                            lat = pt.lat,
                            lon = pt.lon,
                            paceSecKm = pt.paceSecKm,
                            heartRate = pt.heartRate,
                            elevation = pt.elevation,
                            cadenceSpm = pt.cadenceSpm,
                        )
                    }
            } else {
                emptyList()
            }
            act.copy(gpsTrack = compactTrack, timeSeries = ActivityTimeSeries())
        }
        val briefings = getCachedDailyBriefings()

        val remoteHasPlan = remote.activeTrainingPlan != null || remote.plannedWorkouts.isNotEmpty()
        val remoteHasTelemetry = remote.healthHistory.isNotEmpty() || remote.recentActivities.isNotEmpty()
        val remoteHasData = remoteHasPlan || remoteHasTelemetry
        val localIsFresh = allHealth.isEmpty() && getPlannedWorkouts().isEmpty() && getActiveTrainingPlan() == null

        if (!forcePush && remoteHasData && (remote.updatedAt > localUpdatedAt || (localIsFresh && remoteHasTelemetry))) {
            val mode = runCatching { CyclingGuidanceMode.valueOf(remote.cyclingGuidanceMode) }
                .getOrDefault(CyclingGuidanceMode.HEART_RATE)
            prefs.edit().apply {
                if (remote.activeTrainingPlan != null) {
                    putString("active_training_plan", jsonSerializer.encodeToString(remote.activeTrainingPlan))
                } else {
                    remove("active_training_plan")
                }
                putString("calendar_planned_workouts", jsonSerializer.encodeToString(remote.plannedWorkouts))
                putStringSet("calendar_rest_days", remote.restDays.toSet())
                putString("cycling_guidance_mode", mode.name)
                putInt("cycling_ftp_watts", remote.cyclingFtpWatts.coerceIn(100, 500))
                putLong("plan_updated_at", remote.updatedAt)
            }.apply()

            val localLatestDate = allHealth.firstOrNull()?.date.orEmpty()
            val remoteLatestDate = remote.healthHistory.firstOrNull()?.date.orEmpty()
            var pulledTelemetry = false
            if (remote.healthHistory.isNotEmpty() && (allHealth.isEmpty() || cfg.personalApiKey.isBlank() || remoteLatestDate > localLatestDate)) {
                db.upsertDailyHealthList(remote.healthHistory)
                pulledTelemetry = true
            }
            if (remote.recentActivities.isNotEmpty() && (db.getAllActivities().isEmpty() || cfg.personalApiKey.isBlank())) {
                db.upsertActivities(remote.recentActivities)
                pulledTelemetry = true
            }
            if (remote.dailyBriefings.isNotEmpty()) {
                remote.dailyBriefings.values.forEach { saveCachedDailyBriefing(it) }
            }

            if (!pulledTelemetry && (allHealth.isNotEmpty() || compactActivities.isNotEmpty())) {
                val telemetryPayload = PiSyncPayload(
                    healthSnapshot = allHealth.firstOrNull(),
                    healthHistory = allHealth,
                    dailyBriefings = briefings,
                    recentActivities = compactActivities,
                    updatedAt = remote.updatedAt,
                    updatedBy = "android",
                )
                runCatching { syncServerClient.pushTelemetry(url, token, telemetryPayload) }
            }
            return Result.success(
                if (pulledTelemetry) {
                    "Vom Pi-Server geladen (${remote.plannedWorkouts.size} Einheiten, ${remote.healthHistory.size} Tage, ${remote.recentActivities.size} Aktivitäten)."
                } else {
                    "Trainingsplan vom Pi-Server übernommen (${remote.plannedWorkouts.size} Einheiten) & Garmin-Daten aktualisiert."
                }
            )
        }

        // Also pull telemetry even if plan timestamps match or local plan is newer when this device has no Garmin key
        if (!forcePush && remoteHasTelemetry && cfg.personalApiKey.isBlank() && allHealth.isEmpty()) {
            if (remote.healthHistory.isNotEmpty()) db.upsertDailyHealthList(remote.healthHistory)
            if (remote.recentActivities.isNotEmpty()) db.upsertActivities(remote.recentActivities)
            remote.dailyBriefings.values.forEach { saveCachedDailyBriefing(it) }
            return Result.success("Garmin-Daten vom Pi-Server geladen (${remote.healthHistory.size} Tage, ${remote.recentActivities.size} Aktivitäten).")
        }

        val payload = PiSyncPayload(
            activeTrainingPlan = getActiveTrainingPlan(),
            plannedWorkouts = getPlannedWorkouts(),
            restDays = getRestDays().toList().sorted(),
            cyclingGuidanceMode = getCyclingGuidanceMode().name,
            cyclingFtpWatts = getCyclingFtpWatts(),
            healthSnapshot = allHealth.firstOrNull(),
            healthHistory = allHealth,
            dailyBriefings = briefings,
            recentActivities = compactActivities,
            updatedAt = maxOf(localUpdatedAt, System.currentTimeMillis()),
            updatedBy = "android",
        )
        val pushRes = syncServerClient.pushState(url, token, payload)
        return pushRes.map { saved ->
            prefs.edit().putLong("plan_updated_at", saved.updatedAt).apply()
            "Mit Pi-Server synchronisiert (${saved.plannedWorkouts.size} Einheiten, ${allHealth.size} Tage, ${compactActivities.size} Aktivitäten)."
        }
    }
}

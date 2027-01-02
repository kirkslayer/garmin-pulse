package com.example.garminpulse.ui.main

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.garminpulse.data.AiCoachEngine
import com.example.garminpulse.data.AiDailyBriefing
import com.example.garminpulse.data.ApiConnectionConfig
import com.example.garminpulse.data.CoachChatMessage
import com.example.garminpulse.data.CyclingGuidanceMode
import com.example.garminpulse.data.DailyHealthSummary
import com.example.garminpulse.data.DailySuggestionSport
import com.example.garminpulse.data.DetailMetricType
import com.example.garminpulse.data.GarminActivity
import com.example.garminpulse.data.GarminPulseRepository
import com.example.garminpulse.data.GeminiCoachClient
import com.example.garminpulse.data.HeroSectionConfig
import com.example.garminpulse.data.ManualWorkoutRequest
import com.example.garminpulse.data.ManualWorkoutTemplate
import com.example.garminpulse.data.PaceAdaptationRecommendation
import com.example.garminpulse.data.PlanGoalDistance
import com.example.garminpulse.data.PlanPrimarySport
import com.example.garminpulse.data.PlanTerrainProfile
import com.example.garminpulse.data.PlannedWorkout
import com.example.garminpulse.data.StructuredWorkout
import com.example.garminpulse.data.TargetGuidanceMode
import com.example.garminpulse.data.TrainingPlan
import com.example.garminpulse.data.TrainingPlanGenerator
import com.example.garminpulse.data.TrainingPlanRequest
import com.example.garminpulse.data.WorkoutPaceComparison
import com.example.garminpulse.data.WorkoutStep
import com.example.garminpulse.data.alignWithGarminHrZones
import com.example.garminpulse.data.calculateDynamicPaceZones
import com.example.garminpulse.data.evaluateStrictPaceAdherence
import com.example.garminpulse.data.getGarminHrZoneRange
import com.example.garminpulse.theme.AppThemeMode
import com.example.garminpulse.theme.GarminThemeState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class DashboardTab(val label: String) {
    TODAY("Gesundheit"),
    PERFORMANCE("Leistung"),
    ACTIVITIES("Aktivitäten"),
    TRENDS("Historie"),
    AI_COACH("AI Coach"),
    API_SETTINGS("API & Uhr"),
}

data class GarminDashboardState(
    val selectedTab: DashboardTab = DashboardTab.TODAY,
    val healthHistory: List<DailyHealthSummary> = emptyList(),
    val selectedDayIndex: Int = 0,
    val selectedMetricDetail: DetailMetricType? = null,
    val activities: List<GarminActivity> = emptyList(),
    val selectedSportFilter: String = "ALL",
    val selectedActivityDetail: GarminActivity? = null,
    val trendRangeDays: Int = 30, // 7, 30, 90
    val workouts: List<StructuredWorkout> = emptyList(),
    val dailySuggestionSport: DailySuggestionSport = DailySuggestionSport.RUNNING,
    val runningDailySuggestions: List<StructuredWorkout> = emptyList(),
    val cyclingDailySuggestions: List<StructuredWorkout> = emptyList(),
    val strengthDailySuggestions: List<StructuredWorkout> = emptyList(),
    val selectedSuggestionIndex: Int = 0,
    val targetGuidanceMode: TargetGuidanceMode = TargetGuidanceMode.HEART_RATE,
    val cyclingGuidanceMode: CyclingGuidanceMode = CyclingGuidanceMode.HEART_RATE,
    val cyclingFtpWatts: Int = 220,
    val customCoachPrompt: String = "",
    val activePreviewStepIndex: Int = 0,
    val apiConfig: ApiConnectionConfig = ApiConnectionConfig(),
    val availableGeminiModels: List<Pair<String, String>> = emptyList(),
    val isLoadingGeminiModels: Boolean = false,
    val themeMode: AppThemeMode = AppThemeMode.AUTO,
    val heroConfig: HeroSectionConfig = HeroSectionConfig(),
    val showHeroConfigDialog: Boolean = false,
    val isSyncing: Boolean = false,
    val statusBannerMessage: String? = null,
    val dbStats: Triple<Int, Int, Int> = Triple(0, 0, 0),
    val coachChatMessages: List<CoachChatMessage> = emptyList(),
    val isCoachResponding: Boolean = false,
    val dailyBriefings: Map<String, AiDailyBriefing> = emptyMap(),
    val isBriefingLoading: Boolean = false,
    val briefingError: String? = null,
    val plannedWorkouts: List<PlannedWorkout> = emptyList(),
    val activeTrainingPlan: TrainingPlan? = null,
    val isSendingWeekToWatch: Boolean = false,
    val restDays: Set<String> = emptySet(),
    val selectedCalendarDate: String = LocalDate.now().toString(),
    val selectedPlannedWorkoutId: String? = null,
    val workoutToReschedule: PlannedWorkout? = null,
    val strictPaceComparisons: List<WorkoutPaceComparison> = emptyList(),
    val paceRecommendation: PaceAdaptationRecommendation? = null,
) {
    val activeDayHealth: DailyHealthSummary
        get() = healthHistory.getOrNull(selectedDayIndex)
            ?: healthHistory.firstOrNull()
            ?: DailyHealthSummary.empty()

    val todayHealth: DailyHealthSummary?
        get() = healthHistory.firstOrNull()

    val filteredActivities: List<GarminActivity>
        get() = if (selectedSportFilter == "ALL") {
            activities
        } else {
            activities.filter { it.sportType == selectedSportFilter }
        }

    val dailySuggestions: List<StructuredWorkout>
        get() = when (dailySuggestionSport) {
            DailySuggestionSport.CYCLING -> cyclingDailySuggestions
            DailySuggestionSport.STRENGTH -> strengthDailySuggestions
            DailySuggestionSport.RUNNING -> runningDailySuggestions
        }

    val activeWorkout: StructuredWorkout?
        get() = if (dailySuggestions.isNotEmpty()) {
            dailySuggestions.getOrNull(selectedSuggestionIndex) ?: dailySuggestions.firstOrNull()
        } else {
            workouts.firstOrNull()
        }

    /**
     * Resolves the workout to display for [selectedCalendarDate].
     * 1. If [selectedCalendarDate] is marked as a Rest Day (via restDays), return null.
     * 2. If a planned workout exists for [selectedCalendarDate], return it.
     * 3. If [selectedCalendarDate] is today and no planned workout exists, return [activeWorkout] (daily suggestion).
     * 4. Otherwise return null (Rest Day).
     */
    /**
     * All planned workouts for [selectedCalendarDate] (supports multi-sport days, e.g. Run + Strength).
     */
    val selectedDayPlannedWorkouts: List<PlannedWorkout>
        get() {
            if (restDays.contains(selectedCalendarDate)) return emptyList()
            val planned = plannedWorkouts.filter { it.scheduledDate == selectedCalendarDate }
            if (planned.isNotEmpty()) return planned
            val todayStr = LocalDate.now().toString()
            if (selectedCalendarDate == todayStr && activeWorkout != null && activeTrainingPlan == null) {
                return listOf(
                    PlannedWorkout(
                        id = "daily-suggested-today",
                        scheduledDate = todayStr,
                        workout = activeWorkout!!,
                    )
                )
            }
            return emptyList()
        }

    val selectedDayPlannedWorkout: PlannedWorkout?
        get() {
            val list = selectedDayPlannedWorkouts
            if (list.isEmpty()) return null
            return list.firstOrNull { it.id == selectedPlannedWorkoutId } ?: list.firstOrNull()
        }
}

class GarminPulseViewModel(context: Context) : ViewModel() {

    private val repository = GarminPulseRepository(context.applicationContext)
    private val _state = MutableStateFlow(GarminDashboardState())
    val state: StateFlow<GarminDashboardState> = _state.asStateFlow()
    private var briefingJob: Job? = null

    init {
        val initialTheme = repository.getThemeMode()
        GarminThemeState.themeMode = initialTheme
        val initialHero = repository.getHeroSectionConfig()
        _state.update { it.copy(heroConfig = initialHero, themeMode = initialTheme) }
        val storedCfg = repository.getApiConfig()
        if (storedCfg.geminiModel.isBlank()) {
            val updatedCfg = storedCfg.copy(geminiModel = "gemini-3.5-flash-lite")
            repository.saveApiConfig(updatedCfg)
        }
        reloadFromLocalDb()
        val cfg = repository.getApiConfig()
        if (cfg.geminiApiKey.isNotBlank()) {
            fetchAvailableGeminiModels(cfg.geminiApiKey)
        }
        if (cfg.personalApiKey.isNotBlank()) {
            syncWithGarminPersonalApi(cfg.personalApiKey)
        } else {
            refreshDailyBriefing(forceRefresh = false)
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        GarminThemeState.themeMode = mode
        repository.setThemeMode(mode)
        _state.update { it.copy(themeMode = mode) }
    }

    fun openHeroConfigDialog() {
        _state.update { it.copy(showHeroConfigDialog = true) }
    }

    fun closeHeroConfigDialog() {
        _state.update { it.copy(showHeroConfigDialog = false) }
    }

    fun updateHeroSectionConfig(config: HeroSectionConfig) {
        repository.saveHeroSectionConfig(config)
        _state.update { it.copy(heroConfig = config, showHeroConfigDialog = false) }
    }

    fun reloadFromLocalDb() {
        val health = repository.getDailyHealthHistory()
        val acts = repository.getActivities()
        val wkts = repository.getWorkouts()
        val cfg = repository.getApiConfig()
        val stats = repository.getDatabaseStats()
        val rawPlanned = repository.getPlannedWorkouts()
        val restDays = repository.getRestDays()
        val cachedBriefings = repository.getCachedDailyBriefings()
        val todayHealth = health.firstOrNull() ?: DailyHealthSummary.empty()
        var strengthMigrated = false
        val planned = rawPlanned.map { pw ->
            val isLegacyStrength = pw.workout.sportType.uppercase().contains("STRENGTH") && pw.workout.steps.size <= 3
            if (!isLegacyStrength) {
                pw
            } else {
                val hint = "${pw.workout.title} ${pw.workout.focusCategory}".lowercase()
                val template = when {
                    "bein" in hint || "rdl" in hint || "squat" in hint -> ManualWorkoutTemplate.STRENGTH_LEGS
                    "mobility" in hint || "hüft" in hint || "copenhagen" in hint -> ManualWorkoutTemplate.STRENGTH_MOBILITY
                    else -> ManualWorkoutTemplate.STRENGTH_CORE
                }
                val rounds = if (pw.isDeloadWeek || pw.workout.estimatedDurationMinutes <= 22) 2 else 3
                val detailedSteps = AiCoachEngine.buildDetailedStrengthSteps(
                    template = template,
                    rounds = rounds,
                    floors = todayHealth.hrZoneFloors,
                    maxHr = todayHealth.maxHrConfigured,
                )
                val actualMin = (detailedSteps.sumOf { it.durationSeconds } / 60).coerceAtLeast(15)
                strengthMigrated = true
                pw.copy(
                    workout = pw.workout.copy(
                        steps = detailedSteps,
                        estimatedDurationMinutes = actualMin,
                    )
                )
            }
        }
        if (strengthMigrated) {
            repository.savePlannedWorkouts(planned)
        }
        val paceOverride = repository.getPaceThresholdOverrideSecKm()
        val currentPaceZones = calculateDynamicPaceZones(todayHealth, acts, thresholdOverrideSecKm = paceOverride)
        val (comparisons, recommendation) = evaluateStrictPaceAdherence(
            plannedWorkouts = planned,
            activities = acts,
            todayHealth = todayHealth,
            currentPaceZones = currentPaceZones,
            lastOverrideAppliedDate = repository.getPaceOverrideAppliedDate(),
            dismissedKey = repository.getDismissedPaceRecKey(),
        )
        val runningSuggestions = AiCoachEngine.generateDailySuggestionsForSport(
            sport = DailySuggestionSport.RUNNING,
            todayHealth = todayHealth,
            history = health,
            recentActivities = acts,
            customGoalNote = repository.getCustomCoachPrompt(),
            thresholdOverrideSecKm = paceOverride,
        ).map {
            it.alignWithGarminHrZones(todayHealth.hrZoneFloors, todayHealth.maxHrConfigured)
        }
        // Rad-Vorschläge behalten den physiologischen -5 bpm Offset!
        val cyclingSuggestions = AiCoachEngine.generateDailySuggestionsForSport(
            sport = DailySuggestionSport.CYCLING,
            todayHealth = todayHealth,
            history = health,
            recentActivities = acts,
            customGoalNote = repository.getCustomCoachPrompt(),
            thresholdOverrideSecKm = paceOverride,
        )
        val strengthSuggestions = AiCoachEngine.generateDailySuggestionsForSport(
            sport = DailySuggestionSport.STRENGTH,
            todayHealth = todayHealth,
            history = health,
            recentActivities = acts,
            customGoalNote = repository.getCustomCoachPrompt(),
            thresholdOverrideSecKm = paceOverride,
        )
        val alignedWkts = wkts.map {
            it.alignWithGarminHrZones(todayHealth.hrZoneFloors, todayHealth.maxHrConfigured)
        }

        _state.update {
            it.copy(
                healthHistory = health,
                activities = acts,
                workouts = alignedWkts,
                runningDailySuggestions = runningSuggestions,
                cyclingDailySuggestions = cyclingSuggestions,
                strengthDailySuggestions = strengthSuggestions,
                apiConfig = cfg,
                dbStats = stats,
                customCoachPrompt = repository.getCustomCoachPrompt(),
                plannedWorkouts = planned,
                activeTrainingPlan = repository.getActiveTrainingPlan(),
                restDays = restDays,
                dailyBriefings = cachedBriefings,
                strictPaceComparisons = comparisons,
                paceRecommendation = recommendation,
                cyclingGuidanceMode = repository.getCyclingGuidanceMode(),
                cyclingFtpWatts = repository.getCyclingFtpWatts(),
            )
        }
    }

    fun applyPaceRecommendation() {
        val rec = _state.value.paceRecommendation ?: return
        val todayStr = _state.value.todayHealth?.date ?: LocalDate.now().toString()
        val updatedCount = repository.applyPaceThresholdOverride(rec.recommendedThresholdPaceSecKm, todayStr)
        reloadFromLocalDb()
        val newPaceFmt = String.format(
            java.util.Locale.US,
            "%d:%02d /km",
            rec.recommendedThresholdPaceSecKm / 60,
            rec.recommendedThresholdPaceSecKm % 60,
        )
        _state.update {
            it.copy(
                statusBannerMessage = if (updatedCount > 0) {
                    "Zielpace auf $newPaceFmt angepasst ($updatedCount geplante Einheiten aktualisiert)."
                } else {
                    "Zielpace auf $newPaceFmt angepasst."
                }
            )
        }
    }

    fun dismissPaceRecommendation() {
        val rec = _state.value.paceRecommendation ?: return
        repository.dismissPaceRecommendation(rec.key)
        _state.update { it.copy(paceRecommendation = null) }
    }

    fun selectTab(tab: DashboardTab) {
        _state.update {
            it.copy(
                selectedTab = tab,
                selectedActivityDetail = null,
                selectedMetricDetail = null,
            )
        }
    }

    fun openMetricDetail(metric: DetailMetricType?) {
        _state.update {
            val defaultRange = when (metric) {
                DetailMetricType.BODY_COMPOSITION,
                DetailMetricType.VO2MAX_LTHR,
                DetailMetricType.FITNESS_AGE -> 90
                else -> it.trendRangeDays
            }
            it.copy(
                selectedMetricDetail = metric,
                trendRangeDays = defaultRange,
            )
        }
    }

    fun selectDayIndex(index: Int) {
        val maxIdx = (_state.value.healthHistory.size - 1).coerceAtLeast(0)
        val coerced = index.coerceIn(0, maxIdx)
        _state.update { it.copy(selectedDayIndex = coerced) }
        refreshDailyBriefing(forceRefresh = false, targetDayIndex = coerced)
    }

    fun selectSportFilter(sport: String) {
        _state.update { it.copy(selectedSportFilter = sport) }
    }

    fun openActivityDetail(activity: GarminActivity?) {
        _state.update { it.copy(selectedActivityDetail = activity) }
        val needsEnrich = activity != null && (
            activity.splits.isEmpty() ||
                activity.timeSeries.heartRateBpm.isEmpty() ||
                (activity.distanceMeters >= 200f && activity.gpsTrack.count { it.lat != 0.0 && it.lon != 0.0 } < 2) ||
                (activity.weatherTempC == null && (activity.startLat != 0.0 || activity.gpsTrack.any { it.lat != 0.0 }))
            )
        if (needsEnrich && activity != null) {
            viewModelScope.launch {
                val enriched = repository.enrichActivityIfNeeded(activity)
                val updatedActs = repository.getActivities()
                _state.update {
                    it.copy(
                        activities = updatedActs,
                        selectedActivityDetail = if (it.selectedActivityDetail?.activityId == enriched.activityId) enriched else it.selectedActivityDetail,
                    )
                }
            }
        }
    }

    fun selectTrendRange(days: Int) {
        _state.update { it.copy(trendRangeDays = days) }
    }

    fun selectPreviewStep(stepIndex: Int) {
        val stepCount = _state.value.activeWorkout?.steps?.size ?: 1
        _state.update {
            it.copy(activePreviewStepIndex = stepIndex.coerceIn(0, (stepCount - 1).coerceAtLeast(0)))
        }
    }

    fun selectCalendarDate(date: String) {
        _state.update { it.copy(selectedCalendarDate = date, selectedPlannedWorkoutId = null) }
    }

    fun selectPlannedWorkout(workoutId: String, dateStr: String) {
        _state.update { it.copy(selectedCalendarDate = dateStr, selectedPlannedWorkoutId = workoutId) }
    }

    fun clearCoachChat() {
        _state.update { it.copy(coachChatMessages = emptyList()) }
    }

    fun openRescheduleDialog(workout: PlannedWorkout) {
        _state.update { it.copy(workoutToReschedule = workout) }
    }

    fun closeRescheduleDialog() {
        _state.update { it.copy(workoutToReschedule = null) }
    }

    fun rescheduleWorkoutToDate(workout: PlannedWorkout, newDate: String) {
        val todayStr = LocalDate.now().toString()
        if (newDate < todayStr || newDate == workout.scheduledDate) {
            _state.update { it.copy(workoutToReschedule = null) }
            return
        }
        val oldDate = workout.scheduledDate
        val result = repository.moveOrSwapPlannedWorkout(workout, newDate)
        reloadFromLocalDb()

        fun germanDay(dateStr: String): String = when (runCatching { LocalDate.parse(dateStr).dayOfWeek }.getOrNull()) {
            java.time.DayOfWeek.MONDAY -> "Mo"
            java.time.DayOfWeek.TUESDAY -> "Di"
            java.time.DayOfWeek.WEDNESDAY -> "Mi"
            java.time.DayOfWeek.THURSDAY -> "Do"
            java.time.DayOfWeek.FRIDAY -> "Fr"
            java.time.DayOfWeek.SATURDAY -> "Sa"
            java.time.DayOfWeek.SUNDAY -> "So"
            else -> dateStr
        }

        val banner = if (result.swappedWith != null) {
            "Getauscht: „${result.movedWorkout.workout.title}“ (${germanDay(newDate)}) ↔ „${result.swappedWith.workout.title}“ (${germanDay(oldDate)})."
        } else {
            "„${result.movedWorkout.workout.title}“ auf ${germanDay(newDate)} ($newDate) verschoben."
        }

        _state.update {
            it.copy(
                workoutToReschedule = null,
                selectedCalendarDate = newDate,
                selectedPlannedWorkoutId = result.movedWorkout.id,
                statusBannerMessage = banner,
            )
        }
    }

    fun deletePlannedWorkout(workoutId: String, dateStr: String? = null) {
        val todayStr = LocalDate.now().toString()
        val target = _state.value.plannedWorkouts.firstOrNull { it.id == workoutId }
        val resolvedDate = dateStr ?: target?.scheduledDate ?: if (workoutId == "daily-suggested-today") _state.value.selectedCalendarDate else todayStr
        val othersOnSameDay = _state.value.plannedWorkouts.count { it.scheduledDate == resolvedDate && it.id != workoutId }

        repository.deletePlannedWorkout(workoutId, if (othersOnSameDay == 0) resolvedDate else null)
        reloadFromLocalDb()
        _state.update {
            it.copy(
                workoutToReschedule = null,
                selectedPlannedWorkoutId = if (it.selectedPlannedWorkoutId == workoutId) null else it.selectedPlannedWorkoutId,
                statusBannerMessage = if (othersOnSameDay == 0) "Workout entfernt • Ruhetag eingetragen." else "Workout entfernt.",
            )
        }
    }

    fun togglePlannedWorkoutCompleted(workoutId: String) {
        val fallback = if (workoutId == "daily-suggested-today") _state.value.selectedDayPlannedWorkout else null
        val (updated, nowCompleted) = repository.togglePlannedWorkoutCompleted(workoutId, fallback)
        val persistedId = if (fallback != null && updated.none { it.id == workoutId }) {
            "planned-${fallback.workout.id}"
        } else {
            _state.value.selectedPlannedWorkoutId
        }
        _state.update {
            it.copy(
                plannedWorkouts = updated,
                restDays = repository.getRestDays(),
                selectedPlannedWorkoutId = persistedId,
                statusBannerMessage = if (nowCompleted) {
                    "Einheit als absolviert markiert."
                } else {
                    "Absolviert-Markierung entfernt."
                },
            )
        }
    }

    fun markPlannedWorkoutCompleted(plannedItem: PlannedWorkout) {
        val updated = repository.markPlannedWorkoutCompleted(plannedItem)
        val persistedId = if (plannedItem.id == "daily-suggested-today") {
            "planned-${plannedItem.workout.id}"
        } else {
            plannedItem.id
        }
        _state.update {
            it.copy(
                plannedWorkouts = updated,
                restDays = repository.getRestDays(),
                selectedPlannedWorkoutId = persistedId,
                statusBannerMessage = "Krafttraining abgeschlossen & als erledigt markiert.",
            )
        }
    }

    fun restoreDailyWorkout(dateStr: String) {
        repository.removeDayFromRestDays(dateStr)
        reloadFromLocalDb()
        _state.update {
            it.copy(
                statusBannerMessage = "Trainingsvorschlag reaktiviert.",
            )
        }
    }

    fun clearAllPlannedWorkouts() {
        repository.clearActiveTrainingPlan()
        repository.savePlannedWorkouts(emptyList())
        val todayStr = LocalDate.now().toString()
        repository.markDayAsRestDay(todayStr)
        reloadFromLocalDb()
        _state.update {
            it.copy(
                workoutToReschedule = null,
                statusBannerMessage = "Kalender geleert • Ruhetag für heute aktiv.",
            )
        }
    }

    fun createTrainingPlan(request: TrainingPlanRequest) {
        val current = _state.value
        val todayHealth = current.todayHealth ?: current.activeDayHealth
        if (request.constraintNote.isNotBlank()) {
            repository.saveCustomCoachPrompt(request.constraintNote.trim())
        }
        val result = TrainingPlanGenerator.generatePeriodizedPlan(
            name = request.name,
            goalDistance = request.goalDistance,
            raceDate = request.raceDate,
            totalWeeks = request.totalWeeks,
            sessionsPerWeek = request.sessionsPerWeek,
            trainingDays = request.trainingDays,
            longRunDay = request.longRunDay,
            todayHealth = todayHealth,
            recentActivities = current.activities,
            thresholdOverrideSecKm = repository.getPaceThresholdOverrideSecKm(),
            goalAmbition = request.goalAmbition,
            targetTimeMinutes = request.targetTimeMinutes,
            terrainProfile = request.terrainProfile,
            focusPriority = request.focusPriority,
            constraintNote = request.constraintNote,
            cyclingSessionsPerWeek = request.cyclingSessionsPerWeek,
            cyclingDays = request.cyclingDays,
            cyclingDurationMinutes = request.cyclingDurationMinutes,
            strengthSessionsPerWeek = request.strengthSessionsPerWeek,
            strengthDays = request.strengthDays,
            isOpenEnd = request.isOpenEnd || request.goalDistance == PlanGoalDistance.SPEED_OPEN_END || request.goalDistance == PlanGoalDistance.BIKE_OPEN_END,
            progressionStyle = request.progressionStyle,
            difficultyLevel = request.difficultyLevel,
            primarySport = request.primarySport,
            cyclingGuidanceMode = request.cyclingGuidanceMode,
            ftpWatts = request.ftpWatts,
            crossRunSessionsPerWeek = request.crossRunSessionsPerWeek,
            crossRunDays = request.crossRunDays,
            crossRunDurationMinutes = request.crossRunDurationMinutes,
        )
        if (request.primarySport == PlanPrimarySport.CYCLING || request.goalDistance.primarySport == PlanPrimarySport.CYCLING) {
            repository.saveCyclingGuidanceMode(request.cyclingGuidanceMode)
            repository.saveCyclingFtpWatts(request.ftpWatts)
        }
        repository.replaceTrainingPlan(result.plan, result.plannedWorkouts)
        reloadFromLocalDb()
        val nextWorkoutDate = result.plannedWorkouts.firstOrNull { it.scheduledDate >= LocalDate.now().toString() }?.scheduledDate
            ?: LocalDate.now().toString()
        val updatedGuidance = if (
            request.terrainProfile == PlanTerrainProfile.HILLY ||
            request.terrainProfile == PlanTerrainProfile.TRAIL
        ) TargetGuidanceMode.HEART_RATE else current.targetGuidanceMode
        _state.update {
            it.copy(
                selectedCalendarDate = nextWorkoutDate,
                targetGuidanceMode = updatedGuidance,
                statusBannerMessage = "Trainingsplan „${result.plan.name}“ (${result.plan.totalWeeks} Wochen, ${result.plannedWorkouts.size} Einheiten) erstellt.",
            )
        }
        if (request.askCoachReview && current.apiConfig.geminiApiKey.isNotBlank()) {
            sendCoachReviewForNewPlan(result.plan)
        }
    }

    fun extendOpenEndPlan() {
        val current = _state.value
        val plan = current.activeTrainingPlan ?: return
        if (!plan.isOpenEnd) return
        val todayHealth = current.todayHealth ?: current.activeDayHealth
        val result = TrainingPlanGenerator.extendOpenEndPlanByMesocycle(
            existingPlan = plan,
            existingWorkouts = current.plannedWorkouts,
            todayHealth = todayHealth,
            recentActivities = current.activities,
            thresholdOverrideSecKm = repository.getPaceThresholdOverrideSecKm(),
        )
        repository.replaceTrainingPlan(result.plan, result.plannedWorkouts)
        reloadFromLocalDb()
        val firstNewWeekDate = result.plan.weeks.takeLast(4).firstOrNull()?.startDate
        _state.update {
            it.copy(
                selectedCalendarDate = firstNewWeekDate ?: it.selectedCalendarDate,
                statusBannerMessage = "Open-End Plan um 4 Wochen verlängert (${result.plan.totalWeeks} Wo. Horizont).",
            )
        }
    }

    private fun sendCoachReviewForNewPlan(plan: TrainingPlan) {
        val current = _state.value
        val cfg = repository.getApiConfig()
        if (cfg.geminiApiKey.isBlank()) return
        val targetInfo = plan.targetTimeMinutes?.let {
            "Zielzeit ${it / 60}:${String.format(java.util.Locale.US, "%02d", it % 60)} Std."
        } ?: plan.goalAmbition.label
        val extraSportsInfo = buildString {
            if (plan.cyclingSessionsPerWeek > 0) append(", Rennrad ${plan.cyclingSessionsPerWeek}x/Woche à ${plan.cyclingDurationMinutes} Min.")
            if (plan.strengthSessionsPerWeek > 0) append(", Kraft/Rumpf ${plan.strengthSessionsPerWeek}x/Woche")
        }
        val horizonInfo = if (plan.isOpenEnd) {
            "Open-End mit fortlaufenden 3:1 Mesozyklen, Start-Horizont ${plan.totalWeeks} Wochen"
        } else {
            "${plan.totalWeeks} Wochen bis ${plan.raceDate}"
        }
        val paceZones = calculateDynamicPaceZones(
            todayHealth = current.activeDayHealth,
            recentActivities = current.activities,
            thresholdOverrideSecKm = repository.getPaceThresholdOverrideSecKm(),
        )
        val forecast = TrainingPlanGenerator.forecastPlanPerformance(
            goalDistance = plan.goalDistance,
            totalWeeks = plan.totalWeeks,
            sessionsPerWeek = plan.sessionsPerWeek,
            paceZones = paceZones,
            cyclingSessionsPerWeek = plan.cyclingSessionsPerWeek,
            strengthSessionsPerWeek = plan.strengthSessionsPerWeek,
            progressionStyle = plan.progressionStyle,
            difficultyLevel = plan.difficultyLevel,
            focusPriority = plan.focusPriority,
            constraintNote = plan.constraintNote,
            targetTimeMinutes = plan.targetTimeMinutes,
            isOpenEnd = plan.isOpenEnd,
            todayHealth = current.activeDayHealth,
            recentActivities = current.activities,
            cyclingDurationMinutes = plan.cyclingDurationMinutes,
        )
        val reviewPrompt = if (plan.primarySport == PlanPrimarySport.CYCLING) {
            val steer = if (plan.cyclingGuidanceMode == CyclingGuidanceMode.POWER) "Wattmeter (FTP ${plan.ftpWatts} W)" else "Herzfrequenz (−5 bpm Offset)"
            "Ich habe gerade meinen reinen Rennrad-Trainingsplan „${plan.name}“ (${plan.goalDistance.label}, $horizonInfo, ${plan.sessionsPerWeek}x Rad/Woche, Steuerung: $steer, Verlauf: ${plan.progressionStyle.label}, Anspruch: ${plan.difficultyLevel.label}) im Kalender angelegt. Gib mir eine lockere, ehrliche Einschätzung dazu (kein „Guten Tag“, max. 2 kurze Absätze + 2 konkrete Tipps für Woche 1). Gib bei dieser Antwort KEINEN JSON-Block aus."
        } else {
            "Ich habe gerade meinen neuen Trainingsplan „${plan.name}“ (${plan.goalDistance.label}, $horizonInfo, ${plan.sessionsPerWeek}x Laufen/Woche$extraSportsInfo, $targetInfo, Verlauf: ${plan.progressionStyle.label}, Anspruch: ${plan.difficultyLevel.label}, Terrain: ${plan.terrainProfile.label}, Fokus: ${plan.focusPriority.label}${if (plan.constraintNote.isNotBlank()) ", Hinweis: ${plan.constraintNote}" else ""}) im Kalender angelegt. Leistungsprognose: ${forecast.realismHeadline} – ${forecast.realismDetail}. Gib mir eine lockere, ehrliche Einschätzung dazu (kein „Guten Tag“, max. 2 kurze Absätze + 2 konkrete Tipps für Woche 1). Gib bei dieser Antwort KEINEN JSON-Block aus."
        }

        _state.update { it.copy(isCoachResponding = true) }
        viewModelScope.launch {
            val res = GeminiCoachClient.chatWithGemini(
                apiKey = cfg.geminiApiKey,
                model = cfg.geminiModel,
                userPrompt = reviewPrompt,
                userConstraintNote = plan.constraintNote.ifBlank { current.customCoachPrompt },
                todayHealth = current.activeDayHealth,
                history = current.healthHistory,
                activities = current.activities,
                activeWorkout = current.activeWorkout,
                conversationHistory = current.coachChatMessages,
                thresholdOverrideSecKm = repository.getPaceThresholdOverrideSecKm(),
                strictPaceComparisons = current.strictPaceComparisons,
                paceRecommendation = current.paceRecommendation,
                activePlan = plan,
                plannedWorkouts = current.plannedWorkouts,
            )
            val text = res.getOrNull()?.displayText?.trim()
            if (!text.isNullOrBlank()) {
                val botMsg = CoachChatMessage(
                    isFromUser = false,
                    text = text,
                )
                _state.update { st ->
                    st.copy(
                        coachChatMessages = st.coachChatMessages + botMsg,
                        isCoachResponding = false,
                    )
                }
            } else {
                _state.update { it.copy(isCoachResponding = false) }
            }
        }
    }

    fun clearTrainingPlan() {
        repository.clearActiveTrainingPlan()
        reloadFromLocalDb()
        _state.update {
            it.copy(
                statusBannerMessage = "Trainingsplan beendet • Day-to-Day Modus aktiv.",
            )
        }
    }

    fun addManualPlannedWorkout(request: ManualWorkoutRequest) {
        val current = _state.value
        val todayHealth = current.todayHealth ?: current.activeDayHealth
        val workout = AiCoachEngine.buildManualWorkout(
            template = request.template,
            scheduledDate = request.dateStr,
            durationMinutes = request.durationMinutes,
            customTitle = request.customTitle,
            customNotes = request.customNotes,
            todayHealth = todayHealth,
            recentActivities = current.activities,
            thresholdOverrideSecKm = repository.getPaceThresholdOverrideSecKm(),
            hillReps = request.hillReps,
            hillSprintSeconds = request.hillSprintSeconds,
            hillWaitForLapPress = request.hillWaitForLapPress,
        )
        val plannedId = "planned-${workout.id}"
        repository.saveWorkout(workout)
        repository.addOrUpdatePlannedWorkout(
            PlannedWorkout(
                id = plannedId,
                scheduledDate = request.dateStr,
                workout = workout,
                planId = null,
            )
        )
        reloadFromLocalDb()
        _state.update {
            it.copy(
                selectedCalendarDate = request.dateStr,
                selectedPlannedWorkoutId = plannedId,
                statusBannerMessage = "„${workout.title}“ am ${request.dateStr} eingetragen.",
            )
        }
    }

    fun sendWeekWorkoutsToEpixWatch(weekMondayDateStr: String) {
        val current = _state.value
        val monday = runCatching { LocalDate.parse(weekMondayDateStr) }.getOrNull() ?: return
        val sunday = monday.plusDays(6)
        val todayStr = LocalDate.now().toString()
        val completedDates = current.activities.map { it.date }.toSet()
        val targets = current.plannedWorkouts.filter { p ->
            p.scheduledDate >= monday.toString() &&
                p.scheduledDate <= sunday.toString() &&
                p.scheduledDate >= todayStr &&
                p.scheduledDate !in completedDates &&
                p.scheduledDate !in current.restDays
        }.sortedBy { it.scheduledDate }

        if (targets.isEmpty()) {
            _state.update { it.copy(statusBannerMessage = "Keine anstehenden Einheiten in dieser Woche.") }
            return
        }

        viewModelScope.launch {
            _state.update {
                it.copy(
                    isSendingWeekToWatch = true,
                    statusBannerMessage = "Sende ${targets.size} Einheiten dieser Woche an deine Garmin-Uhr...",
                )
            }
            var successCount = 0
            var lastError: String? = null
            targets.forEachIndexed { idx, planned ->
                val res = repository.sendWorkoutToEpixWatch(
                    workout = planned.workout,
                    guidanceMode = current.targetGuidanceMode,
                    cyclingGuidanceMode = current.cyclingGuidanceMode,
                    ftpWatts = current.cyclingFtpWatts,
                )
                if (res.isSuccess) {
                    successCount++
                } else {
                    lastError = res.exceptionOrNull()?.message
                }
                if (idx < targets.lastIndex) {
                    delay(250)
                }
            }
            reloadFromLocalDb()
            _state.update {
                it.copy(
                    isSendingWeekToWatch = false,
                    statusBannerMessage = if (lastError == null) {
                        "$successCount von ${targets.size} Einheiten an deine Uhr gesendet."
                    } else {
                        "$successCount von ${targets.size} gesendet • Fehler: $lastError"
                    },
                )
            }
        }
    }

    fun selectDailySuggestion(index: Int) {
        _state.update {
            it.copy(
                selectedSuggestionIndex = index.coerceIn(0, (it.dailySuggestions.size - 1).coerceAtLeast(0)),
                activePreviewStepIndex = 0,
            )
        }
    }

    fun selectDailySuggestionSport(sport: DailySuggestionSport) {
        _state.update {
            it.copy(
                dailySuggestionSport = sport,
                selectedSuggestionIndex = 0,
                activePreviewStepIndex = 0,
            )
        }
    }

    fun selectTargetGuidanceMode(mode: TargetGuidanceMode) {
        _state.update { it.copy(targetGuidanceMode = mode) }
    }

    fun selectCyclingGuidanceMode(mode: CyclingGuidanceMode) {
        repository.saveCyclingGuidanceMode(mode)
        _state.update { it.copy(cyclingGuidanceMode = mode) }
    }

    fun updateCyclingFtpWatts(ftp: Int) {
        val safe = ftp.coerceIn(100, 500)
        repository.saveCyclingFtpWatts(safe)
        _state.update { it.copy(cyclingFtpWatts = safe) }
    }

    fun sendWorkoutToEpixWatch(
        workout: StructuredWorkout,
        guidanceMode: TargetGuidanceMode = _state.value.targetGuidanceMode,
    ) {
        val current = _state.value
        viewModelScope.launch {
            _state.update {
                it.copy(
                    isSyncing = true,
                    statusBannerMessage = "Sende „${workout.title}“ an deine Garmin-Uhr...",
                )
            }
            val result = repository.sendWorkoutToEpixWatch(
                workout = workout,
                guidanceMode = guidanceMode,
                cyclingGuidanceMode = current.cyclingGuidanceMode,
                ftpWatts = current.cyclingFtpWatts,
            )
            reloadFromLocalDb()
            _state.update {
                it.copy(
                    isSyncing = false,
                    statusBannerMessage = result.getOrElse { err -> "Uhr-Sync: ${err.message}" },
                )
            }
        }
    }

    fun triggerGarminSync() {
        val cfg = _state.value.apiConfig
        if (cfg.personalApiKey.isNotBlank()) {
            syncWithGarminPersonalApi(cfg.personalApiKey)
        } else {
            reloadFromLocalDb()
            _state.update {
                it.copy(
                    statusBannerMessage = "⚠️ Kein Garmin Personal API-Key hinterlegt. Trage deinen Key unter 'API & Uhr' ein."
                )
            }
        }
    }

    fun syncWithGarminPersonalApi(personalApiKeyInput: String) {
        viewModelScope.launch {
            _state.update {
                it.copy(
                    isSyncing = true,
                    statusBannerMessage = "Verbinde mit personal.connectapi.garmin.com (Token-Austausch)...",
                )
            }
            val currentCfg = repository.getApiConfig()
            repository.saveApiConfig(
                currentCfg.copy(personalApiKey = personalApiKeyInput)
            )
            val res = repository.syncWithGarminPersonalApi(personalApiKeyInput)
            if (repository.getApiConfig().syncServerUrl.isNotBlank()) {
                repository.syncWithPiServer(forcePush = false)
            }
            reloadFromLocalDb()
            _state.update {
                it.copy(
                    isSyncing = false,
                    statusBannerMessage = res.fold(
                        onSuccess = { msg -> msg },
                        onFailure = { err -> "API-Hinweis: ${err.message}" }
                    )
                )
            }
            refreshDailyBriefing(forceRefresh = false)
        }
    }

    fun saveSyncServerConfig(url: String, token: String, forcePush: Boolean = false) {
        val cfg = repository.getApiConfig().copy(
            syncServerUrl = url.trim().trimEnd('/'),
            syncServerToken = token.trim(),
        )
        repository.saveApiConfig(cfg)
        _state.update { it.copy(apiConfig = cfg) }
        if (cfg.syncServerUrl.isBlank()) {
            _state.update { it.copy(statusBannerMessage = "Pi-Sync deaktiviert (Server-URL leer).") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isSyncing = true, statusBannerMessage = "Synchronisiere mit Pi-Server...") }
            val res = repository.syncWithPiServer(forcePush = forcePush)
            reloadFromLocalDb()
            _state.update {
                it.copy(
                    isSyncing = false,
                    statusBannerMessage = res.fold(
                        onSuccess = { msg -> msg },
                        onFailure = { err -> "Pi-Sync-Fehler: ${err.message}" },
                    ),
                )
            }
        }
    }

    fun saveGeminiConfig(apiKey: String, model: String) {
        val trimmedKey = apiKey.trim()
        val cfg = repository.getApiConfig().copy(geminiApiKey = trimmedKey, geminiModel = model)
        repository.saveApiConfig(cfg)
        val banner = if (trimmedKey.startsWith("gen-lang-client")) {
            "⚠️ Hinweis: 'gen-lang-client...' ist eine Google Cloud OAuth-ID. Ein Google AI Studio API-Key beginnt immer mit 'AIzaSy...'"
        } else {
            "Gemini-Konfiguration gespeichert ($model)"
        }
        _state.update { it.copy(apiConfig = cfg, statusBannerMessage = banner) }
        if (trimmedKey.isNotBlank()) {
            fetchAvailableGeminiModels(trimmedKey)
            refreshDailyBriefing(forceRefresh = true)
        }
    }

    fun fetchAvailableGeminiModels(apiKeyOverride: String? = null) {
        val key = (apiKeyOverride ?: _state.value.apiConfig.geminiApiKey).trim()
        if (key.isBlank()) return
        viewModelScope.launch {
            _state.update { it.copy(isLoadingGeminiModels = true) }
            val result = GeminiCoachClient.fetchAvailableModels(key)
            result.fold(
                onSuccess = { models ->
                    _state.update {
                        it.copy(
                            availableGeminiModels = models,
                            isLoadingGeminiModels = false,
                        )
                    }
                },
                onFailure = { err ->
                    _state.update {
                        it.copy(
                            isLoadingGeminiModels = false,
                            statusBannerMessage = "⚠️ Modelle konnten nicht geladen werden: ${err.message}",
                        )
                    }
                }
            )
        }
    }

    private fun computeBriefingFingerprint(
        day: DailyHealthSummary,
        activities: List<GarminActivity>,
        plannedWorkout: PlannedWorkout?,
        constraint: String,
    ): String {
        val latestActId = activities.firstOrNull { it.date <= day.date }?.activityId ?: 0L
        val actCount = activities.count { it.date <= day.date }
        return "${day.date}|${day.sleepScore}|${day.sleepDurationMinutes}|${day.hrvNightlyAvg}|${day.hrvWeeklyAvg}|${day.hrvStatus}|${day.restingHeartRate}|${day.trainingReadinessScore}|${day.estimatedRecoveryHours}|${day.acuteLoad}|${day.chronicLoad}|$latestActId|$actCount|${plannedWorkout?.id ?: ""}|${constraint.hashCode()}|v3"
    }

    fun refreshDailyBriefing(
        forceRefresh: Boolean = false,
        targetDayIndex: Int = _state.value.selectedDayIndex,
    ) {
        val current = _state.value
        val cfg = current.apiConfig
        val day = current.healthHistory.getOrNull(targetDayIndex) ?: current.activeDayHealth

        if (cfg.geminiApiKey.isBlank()) {
            _state.update { it.copy(isBriefingLoading = false, briefingError = null) }
            return
        }

        val plannedForDay = current.plannedWorkouts.firstOrNull { it.scheduledDate == day.date }
        val isHistoryDay = targetDayIndex > 0
        val fingerprint = computeBriefingFingerprint(
            day = day,
            activities = current.activities,
            plannedWorkout = plannedForDay,
            constraint = current.customCoachPrompt,
        )

        if (!forceRefresh) {
            val cached = current.dailyBriefings[day.date]
            if (cached != null && cached.dataFingerprint == fingerprint) {
                return
            }
        }

        briefingJob?.cancel()
        briefingJob = viewModelScope.launch {
            _state.update { it.copy(isBriefingLoading = true, briefingError = null) }
            val result = GeminiCoachClient.generateDailyBriefingWithGemini(
                apiKey = cfg.geminiApiKey,
                model = cfg.geminiModel,
                targetDay = day,
                isHistoryDay = isHistoryDay,
                history = current.healthHistory,
                activities = current.activities,
                plannedWorkoutForDay = plannedForDay,
                activeSuggestion = if (!isHistoryDay) current.activeWorkout else null,
                userConstraintNote = current.customCoachPrompt,
                thresholdOverrideSecKm = repository.getPaceThresholdOverrideSecKm(),
                strictPaceComparisons = current.strictPaceComparisons,
                paceRecommendation = current.paceRecommendation,
            )
            result.fold(
                onSuccess = { briefing ->
                    val finalBriefing = briefing.copy(dataFingerprint = fingerprint)
                    repository.saveCachedDailyBriefing(finalBriefing)
                    val refreshedMap = repository.getCachedDailyBriefings()
                    _state.update {
                        it.copy(
                            dailyBriefings = refreshedMap,
                            isBriefingLoading = false,
                            briefingError = null,
                        )
                    }
                },
                onFailure = { err ->
                    _state.update {
                        it.copy(
                            isBriefingLoading = false,
                            briefingError = err.message ?: "Briefing konnte nicht geladen werden.",
                        )
                    }
                }
            )
        }
    }

    fun saveIntervalsConfig(athleteId: String, apiKey: String) {
        val cleanAthleteId = athleteId.trim()
        val cleanKey = apiKey.trim()
        val cfg = repository.getApiConfig().copy(
            intervalsAthleteId = cleanAthleteId,
            intervalsApiKey = cleanKey,
        )
        repository.saveApiConfig(cfg)
        _state.update {
            it.copy(
                apiConfig = cfg,
                statusBannerMessage = if (cleanAthleteId.isNotBlank() && cleanKey.isNotBlank()) {
                    "Intervals.icu Cloud-Push verbunden ($cleanAthleteId)."
                } else {
                    "Intervals.icu Zugangsdaten geleert."
                },
            )
        }
    }

    data class LocalCoachResult(
        val displayText: String,
        val workout: StructuredWorkout? = null,
    )

    fun sendCoachChatMessage(userText: String) {
        if (userText.isBlank()) return
        val current = _state.value
        val userMsg = CoachChatMessage(isFromUser = true, text = userText.trim())
        val updatedHistory = current.coachChatMessages + userMsg
        _state.update { it.copy(coachChatMessages = updatedHistory, isCoachResponding = true) }

        viewModelScope.launch {
            val cfg = repository.getApiConfig()
            if (cfg.geminiApiKey.isBlank()) {
                // Lokale intelligente Antwort (Fallback ohne API-Key)
                val localRes = generateLocalCoachReply(userText, current.activeDayHealth, current.activeWorkout)
                val workout = localRes.workout?.alignWithGarminHrZones(
                    current.activeDayHealth.hrZoneFloors,
                    current.activeDayHealth.maxHrConfigured
                )
                if (workout != null) {
                    repository.saveWorkout(workout)
                    val targetDate = workout.targetDate.takeIf { it.isNotBlank() } ?: LocalDate.now().toString()
                    val isToday = targetDate == LocalDate.now().toString()
                    val planned = PlannedWorkout(
                        id = "planned-${workout.id}",
                        scheduledDate = targetDate,
                        workout = workout,
                    )
                    repository.addOrUpdatePlannedWorkout(planned)
                    _state.update { st ->
                        val stUpper = workout.sportType.uppercase()
                        val isCycling = stUpper.contains("CYCL") || stUpper.contains("BIKE") || stUpper.contains("RIDE")
                        val isStrength = stUpper.contains("STRENGTH")
                        val isRunning = !isCycling && !isStrength
                        st.copy(
                            runningDailySuggestions = if (isToday && isRunning) {
                                listOf(workout) + st.runningDailySuggestions.filterNot { it.id == workout.id }.take(2)
                            } else st.runningDailySuggestions,
                            cyclingDailySuggestions = if (isToday && isCycling) {
                                listOf(workout) + st.cyclingDailySuggestions.filterNot { it.id == workout.id }.take(2)
                            } else st.cyclingDailySuggestions,
                            strengthDailySuggestions = if (isToday && isStrength) {
                                listOf(workout) + st.strengthDailySuggestions.filterNot { it.id == workout.id }.take(2)
                            } else st.strengthDailySuggestions,
                            dailySuggestionSport = if (isToday) {
                                when {
                                    isCycling -> DailySuggestionSport.CYCLING
                                    isStrength -> DailySuggestionSport.STRENGTH
                                    else -> DailySuggestionSport.RUNNING
                                }
                            } else st.dailySuggestionSport,
                            selectedSuggestionIndex = 0,
                            plannedWorkouts = repository.getPlannedWorkouts(),
                        )
                    }
                }
                val botMsg = CoachChatMessage(
                    isFromUser = false,
                    text = localRes.displayText + "\n\n💡 *Tipp: Für vollwertige Antworten mit Gemini trage deinen API-Key in den Einstellungen ein.*",
                    structuredWorkout = workout,
                )
                _state.update { it.copy(coachChatMessages = it.coachChatMessages + botMsg, isCoachResponding = false) }
            } else {
                val result = GeminiCoachClient.chatWithGemini(
                    apiKey = cfg.geminiApiKey,
                    model = cfg.geminiModel,
                    userPrompt = userText,
                    userConstraintNote = current.customCoachPrompt,
                    todayHealth = current.activeDayHealth,
                    history = current.healthHistory,
                    activities = current.activities,
                    activeWorkout = current.activeWorkout,
                    conversationHistory = updatedHistory,
                    thresholdOverrideSecKm = repository.getPaceThresholdOverrideSecKm(),
                    strictPaceComparisons = current.strictPaceComparisons,
                    paceRecommendation = current.paceRecommendation,
                    activePlan = current.activeTrainingPlan,
                    plannedWorkouts = current.plannedWorkouts,
                )
                val chatRes = result.getOrNull()
                val alignedWorkouts = chatRes?.structuredWorkouts.orEmpty().map {
                    it.alignWithGarminHrZones(
                        current.activeDayHealth.hrZoneFloors,
                        current.activeDayHealth.maxHrConfigured,
                    )
                }
                val restDaysToSet = chatRes?.restDaysToSet.orEmpty()
                val workoutMoves = chatRes?.workoutMoves.orEmpty()
                val todayStr = LocalDate.now().toString()
                var calendarFooter = ""
                if (alignedWorkouts.isNotEmpty() || restDaysToSet.isNotEmpty() || workoutMoves.isNotEmpty()) {
                    alignedWorkouts.forEach { repository.saveWorkout(it) }
                    val activePlanId = current.activeTrainingPlan?.id
                    val plannedList = alignedWorkouts.map { w ->
                        val targetDate = w.targetDate.takeIf { it.isNotBlank() } ?: todayStr
                        PlannedWorkout(
                            id = "planned-${w.id}",
                            scheduledDate = targetDate,
                            workout = w.copy(targetDate = targetDate),
                            planId = activePlanId,
                        )
                    }
                    val summary = repository.applyCoachCalendarActions(
                        moves = workoutMoves,
                        restDaysToSet = restDaysToSet,
                        newWorkouts = plannedList,
                    )
                    val changeParts = buildList {
                        if (summary.restDayCount > 0) add("${summary.restDayCount} Ruhetag${if (summary.restDayCount == 1) "" else "e"}")
                        if (summary.movedCount > 0) add("${summary.movedCount} verschoben")
                        if (summary.addedCount > 0) add("${summary.addedCount} Einheit${if (summary.addedCount == 1) "" else "en"} geplant")
                    }
                    val summaryMsg = if (changeParts.isNotEmpty()) "Kalender angepasst: ${changeParts.joinToString(" · ")}" else ""
                    if (summary.restDayCount > 0 || summary.movedCount > 0) {
                        calendarFooter = "\n\n✓ *$summaryMsg*"
                    }
                    val todayWorkout = alignedWorkouts.firstOrNull { (it.targetDate.ifBlank { todayStr }) == todayStr }
                    val firstTargetDate = plannedList.firstOrNull()?.scheduledDate
                        ?: workoutMoves.firstOrNull()?.toDate
                        ?: restDaysToSet.firstOrNull()
                        ?: todayStr
                    _state.update { st ->
                        val todayUpper = todayWorkout?.sportType?.uppercase().orEmpty()
                        val isCyclingToday = todayUpper.contains("CYCL") || todayUpper.contains("BIKE") || todayUpper.contains("RIDE")
                        val isStrengthToday = todayUpper.contains("STRENGTH")
                        val isRunningToday = todayWorkout != null && !isCyclingToday && !isStrengthToday
                        st.copy(
                            runningDailySuggestions = if (isRunningToday) {
                                listOf(todayWorkout) + st.runningDailySuggestions.filterNot { it.id == todayWorkout.id }.take(2)
                            } else st.runningDailySuggestions,
                            cyclingDailySuggestions = if (todayWorkout != null && isCyclingToday) {
                                listOf(todayWorkout) + st.cyclingDailySuggestions.filterNot { it.id == todayWorkout.id }.take(2)
                            } else st.cyclingDailySuggestions,
                            strengthDailySuggestions = if (todayWorkout != null && isStrengthToday) {
                                listOf(todayWorkout) + st.strengthDailySuggestions.filterNot { it.id == todayWorkout.id }.take(2)
                            } else st.strengthDailySuggestions,
                            dailySuggestionSport = if (todayWorkout != null) {
                                when {
                                    isCyclingToday -> DailySuggestionSport.CYCLING
                                    isStrengthToday -> DailySuggestionSport.STRENGTH
                                    else -> DailySuggestionSport.RUNNING
                                }
                            } else st.dailySuggestionSport,
                            selectedSuggestionIndex = if (todayWorkout != null) 0 else st.selectedSuggestionIndex,
                            selectedCalendarDate = firstTargetDate,
                            plannedWorkouts = repository.getPlannedWorkouts(),
                            restDays = repository.getRestDays(),
                            statusBannerMessage = summaryMsg.ifBlank { st.statusBannerMessage },
                        )
                    }
                }
                val botMsg = CoachChatMessage(
                    isFromUser = false,
                    text = (chatRes?.displayText?.plus(calendarFooter)) ?: result.exceptionOrNull()?.let { err ->
                        "Gemini-Fehler: ${err.message}\nBitte überprüfe deinen API-Key in den Einstellungen."
                    } ?: "Keine Textantwort von Gemini erhalten.",
                    structuredWorkout = alignedWorkouts.firstOrNull(),
                    structuredWorkouts = alignedWorkouts,
                )
                _state.update { it.copy(coachChatMessages = it.coachChatMessages + botMsg, isCoachResponding = false) }
            }
        }
    }

    private fun generateLocalCoachReply(
        prompt: String,
        today: DailyHealthSummary,
        workout: StructuredWorkout?,
    ): LocalCoachResult {
        val lower = prompt.lowercase()
        return when {
            "intervall" in lower || "trotzdem" in lower || "hard" in lower || "tempo" in lower -> {
                val nowStr = java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
                val todayStr = java.time.LocalDate.now().toString()
                val paceZones = calculateDynamicPaceZones(
                    today,
                    _state.value.activities,
                    thresholdOverrideSecKm = repository.getPaceThresholdOverrideSecKm(),
                )
                val p1 = paceZones.rangeForZone(1)
                val p4 = paceZones.rangeForZone(4)
                val intervalWorkout = StructuredWorkout(
                    id = "local-interval-${System.currentTimeMillis() % 10000}",
                    createdAt = nowStr,
                    targetDate = todayStr,
                    title = "The Hard & Short (5x 400m)",
                    sportType = "RUNNING",
                    focusCategory = "Tempo / Intervalle",
                    readinessAssessment = "Erstellt auf Wunsch im AI Coach Chat",
                    coachReasoning = "5x 400m Intervalle mit Trabpausen für maximale VO2max-Reize bei kompakter Gesamtdauer.",
                    estimatedTrainingLoad = 62,
                    estimatedDurationMinutes = 32,
                    targetWatchModel = "Garmin-Uhr",
                    steps = listOf(
                        WorkoutStep(
                            stepOrder = 1,
                            phase = "WARMUP",
                            title = "Einlaufen & Drills",
                            durationSeconds = 600,
                            targetHrZone = 1,
                            targetHrBpmMin = 105,
                            targetHrBpmMax = 125,
                            targetPaceOrPower = p1,
                            notes = "Locker einrollen, Lauf-ABC"
                        ),
                        WorkoutStep(
                            stepOrder = 2,
                            phase = "INTERVAL",
                            title = "5x 400m Belastung",
                            durationSeconds = 600,
                            targetHrZone = 4,
                            targetHrBpmMin = 160,
                            targetHrBpmMax = 175,
                            targetPaceOrPower = p4,
                            notes = "5 Wiederholungen à 400m schnell"
                        ),
                        WorkoutStep(
                            stepOrder = 3,
                            phase = "RECOVERY",
                            title = "Trabpausen zwischen Intervallen",
                            durationSeconds = 300,
                            targetHrZone = 1,
                            targetHrBpmMin = 110,
                            targetHrBpmMax = 130,
                            targetPaceOrPower = "Gehen / Trab",
                            notes = "Puls aktiv senken"
                        ),
                        WorkoutStep(
                            stepOrder = 4,
                            phase = "COOLDOWN",
                            title = "Auslaufen & Cooldown",
                            durationSeconds = 420,
                            targetHrZone = 1,
                            targetHrBpmMin = 100,
                            targetHrBpmMax = 120,
                            targetPaceOrPower = p1,
                            notes = "Laktat abbauen"
                        ),
                    ),
                    syncedToWatch = false,
                ).alignWithGarminHrZones(today.hrZoneFloors, today.maxHrConfigured)
                LocalCoachResult(
                    displayText = "Alles klar, du willst es wissen! Hier ist deine Einheit 'The Hard & Short' (5x 400m Intervalle, 32 min). Ich habe das Training direkt für dich erstellt und unten angehängt – du kannst es mit einem Klick auf deine Uhr senden!",
                    workout = intervalWorkout,
                )
            }
            "bandscheibe" in lower || "rücken" in lower || "reha" in lower || "vorfall" in lower || "wirbelsäule" in lower -> {
                LocalCoachResult(
                    displayText = "Absolut, genau dafür ist der KI-Coach ideal geeignet! Nach einem Bandscheibenvorfall ist die Stoßdämpfung reduziert – stupides Kilometerfressen schadet.\n\n" +
                    "Mein Reha- & Formaufbau-Konzept für dich:\n" +
                    "1. **Galloway-Methode (Run/Walk)**: 3 Min locker traben / 1 Min forciertes Gehen. So ermüdet die tiefe Stützmuskulatur (M. multifidus) nicht.\n" +
                    "2. **Hohe Kadenz (175–182 spm)**: Kurze Schritte verringern die vertikale Oszillation (das Aufprallen) und halbieren die Stoßkräfte auf die LWS.\n" +
                    "3. **Garmin Running Dynamics nutzen**: Achte auf deine Bodenkontaktzeit-Symmetrie (GCT Balance Links/Rechts) – asymmetrische Werte zeigen unbewusstes Schonhinken!\n" +
                    "4. **Biomarker-Schutz**: Dein Ruhepuls (${today.restingHeartRate} bpm) und deine HRV (${today.hrvNightlyAvg} ms) zeigen uns sofort, wenn das vegetative Nervensystem Entzündungen oder Überlastung meldet.\n" +
                    "5. **Isometrische Rumpfstabilität**: Bird-Dog, Glute Bridges & Deadbugs zur Festigung des Beckens.\n\n" +
                    "Du kannst im Trainingsreiter direkt den Fokus „Bandscheibe & Reha: Geh-/Lauf-Intervalle“ auswählen!"
                )
            }
            "halbmarathon" in lower || "plan" in lower || "training" in lower -> {
                LocalCoachResult(
                    displayText = "Für dein Halbmarathon-Ziel analysiere ich deine Daten:\n" +
                    "• VO2Max: ${today.vo2MaxRunning} ml/kg/min (Top-Ausgangslage)\n" +
                    "• Bereitschaft: ${today.trainingReadinessScore}/100, Schlaf: ${today.sleepDurationMinutes / 60}h ${today.sleepDurationMinutes % 60}min\n" +
                    "• Empfehlung: Wir starten mit einer 12-wöchigen Periodisierung (4 Wochen Base Building, 5 Wochen Build & Schwellentempo, 2 Wochen Peak & 1 Woche Tapering). Heute: ${workout?.title ?: "Zone 2 Grundlageneinheit"}."
                )
            }
            "müde" in lower || "schlaf" in lower || "hrv" in lower || "pause" in lower -> {
                LocalCoachResult(
                    displayText = "Deine HRV liegt heute Nacht bei ${today.hrvNightlyAvg} ms (Baseline: ${today.hrvBaselineBalancedLow}-${today.hrvBaselineBalancedUpper} ms) und die Erholung bei ${today.trainingReadinessScore}/100. " +
                    if (today.trainingReadinessScore < 60) {
                        "Ich rate heute dringend zu aktiver Regeneration (20–30 min Spaziergang oder Mobility), um kein Übertraining zu riskieren."
                    } else {
                        "Trotz des Gefühls sind deine physiologischen Marker stabil. Ein lockerer Zone-2-Lauf ist heute unbedenklich!"
                    }
                )
            }
            else -> {
                LocalCoachResult(
                    displayText = "Basierend auf deinen heutigen Garmin-Daten (Bereitschaft ${today.trainingReadinessScore}/100, Ruhepuls ${today.restingHeartRate} bpm, Body Battery ${today.bodyBatteryCurrent}) empfehle ich dir: " +
                    "${workout?.title ?: "Einen lockeren Grundlagenlauf"}. Achte besonders auf eine saubere Schrittfrequenz (~168–172 spm) und lockere Schultern."
                )
            }
        }
    }

    fun dismissBanner() {
        _state.update { it.copy(statusBannerMessage = null) }
    }
}

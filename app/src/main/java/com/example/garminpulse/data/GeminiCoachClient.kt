package com.example.garminpulse.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.util.UUID

data class CoachWorkoutMove(
    val fromDate: String,
    val toDate: String,
)

data class GeminiChatResult(
    val displayText: String,
    val structuredWorkouts: List<StructuredWorkout> = emptyList(),
    val restDaysToSet: List<String> = emptyList(),
    val workoutMoves: List<CoachWorkoutMove> = emptyList(),
) {
    val structuredWorkout: StructuredWorkout? get() = structuredWorkouts.firstOrNull()
}

object GeminiCoachClient {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    suspend fun chatWithGemini(
        apiKey: String,
        model: String = "gemini-3.5-flash-lite",
        userPrompt: String,
        userConstraintNote: String = "",
        todayHealth: DailyHealthSummary,
        history: List<DailyHealthSummary>,
        activities: List<GarminActivity>,
        activeWorkout: StructuredWorkout?,
        conversationHistory: List<CoachChatMessage> = emptyList(),
        thresholdOverrideSecKm: Int = 0,
        strictPaceComparisons: List<WorkoutPaceComparison> = emptyList(),
        paceRecommendation: PaceAdaptationRecommendation? = null,
        activePlan: TrainingPlan? = null,
        plannedWorkouts: List<PlannedWorkout> = emptyList(),
    ): Result<GeminiChatResult> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException("Kein Gemini API-Key hinterlegt. Bitte trage deinen Key in den App-Einstellungen ein.")
            )
        }

        val primaryModel = if (model.isNotBlank()) model else "gemini-3.5-flash-lite"
        val systemInstruction = buildSystemPrompt(
            today = todayHealth,
            history = history,
            activities = activities,
            activeWorkout = activeWorkout,
            userConstraintNote = userConstraintNote,
            thresholdOverrideSecKm = thresholdOverrideSecKm,
            strictPaceComparisons = strictPaceComparisons,
            paceRecommendation = paceRecommendation,
            activePlan = activePlan,
            plannedWorkouts = plannedWorkouts,
        )

        // Try primary model first, fallback to gemini-3.5-flash-lite if needed
        val firstAttempt = executeChatCall(apiKey, primaryModel, systemInstruction, userPrompt, conversationHistory, todayHealth)
        if (firstAttempt.isSuccess) {
            return@withContext firstAttempt
        }

        if (primaryModel != "gemini-3.5-flash-lite") {
            val fallbackAttempt = executeChatCall(apiKey, "gemini-3.5-flash-lite", systemInstruction, userPrompt, conversationHistory, todayHealth)
            if (fallbackAttempt.isSuccess) {
                return@withContext fallbackAttempt
            }
        }

        firstAttempt
    }

    private fun executeChatCall(
        apiKey: String,
        model: String,
        systemInstruction: String,
        userPrompt: String,
        conversationHistory: List<CoachChatMessage>,
        todayHealth: DailyHealthSummary,
    ): Result<GeminiChatResult> {
        return try {
            val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey"
            val url = URL(endpoint)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 25000
                readTimeout = 90000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
            }

            val requestBody = buildJsonObject {
                put("systemInstruction", buildJsonObject {
                    put("parts", buildJsonArray {
                        add(buildJsonObject { put("text", JsonPrimitive(systemInstruction)) })
                    })
                })
                put("contents", buildJsonArray {
                    conversationHistory.takeLast(6).forEach { msg ->
                        add(buildJsonObject {
                            put("role", JsonPrimitive(if (msg.isFromUser) "user" else "model"))
                            put("parts", buildJsonArray {
                                add(buildJsonObject { put("text", JsonPrimitive(msg.text)) })
                            })
                        })
                    }
                    add(buildJsonObject {
                        put("role", JsonPrimitive("user"))
                        put("parts", buildJsonArray {
                            add(buildJsonObject { put("text", JsonPrimitive(userPrompt)) })
                        })
                    })
                })
                put("generationConfig", buildJsonObject {
                    put("temperature", JsonPrimitive(0.7))
                    put("maxOutputTokens", JsonPrimitive(16384))
                })
            }

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { os ->
                os.write(requestBody.toString())
                os.flush()
            }

            val responseCode = conn.responseCode
            val responseStream = if (responseCode in 200..299) conn.inputStream else conn.errorStream
            val responseText = BufferedReader(InputStreamReader(responseStream, Charsets.UTF_8)).use { it.readText() }

            if (responseCode !in 200..299) {
                val errorMsg = parseErrorMessage(responseText)
                return Result.failure(Exception("Gemini API HTTP $responseCode: $errorMsg"))
            }

            val rawReply = parseModelReply(responseText)
            val parsedResult = extractWorkoutAndText(
                rawText = rawReply,
                floors = todayHealth.hrZoneFloors,
                maxHr = todayHealth.maxHrConfigured,
                userPrompt = userPrompt,
                todayDateStr = todayHealth.date,
            )
            Result.success(parsedResult)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchAvailableModels(apiKey: String): Result<List<Pair<String, String>>> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Kein Gemini API-Key hinterlegt."))
        }
        try {
            val endpoint = "https://generativelanguage.googleapis.com/v1beta/models?key=$apiKey"
            val url = URL(endpoint)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 12000
                readTimeout = 15000
                setRequestProperty("Accept", "application/json")
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
            if (code !in 200..299) {
                android.util.Log.w("GeminiModels", "HTTP $code: ${parseErrorMessage(body)}")
                return@withContext Result.failure(Exception("HTTP $code: ${parseErrorMessage(body)}"))
            }

            val root = json.parseToJsonElement(body).jsonObject
            val arr = root["models"]?.jsonArray ?: JsonArray(emptyList())
            val excludedTokens = listOf(
                "embedding", "aqa", "tts", "image", "imagen", "veo", "robotics",
                "computer-use", "customtools", "live", "audio", "vision", "bisociative",
                "tuning", "1.0", "1.5", "2.0", "gemma", "learnlm", "nano-banana",
                "deep-research", "transcribe", "omni"
            )
            val models = arr.mapNotNull { elem ->
                val obj = elem.jsonObject
                val fullName = obj["name"]?.jsonPrimitive?.content ?: return@mapNotNull null
                if (!fullName.startsWith("models/gemini-")) return@mapNotNull null
                val methods = obj["supportedGenerationMethods"]?.jsonArray?.mapNotNull {
                    runCatching { it.jsonPrimitive.content }.getOrNull()
                }.orEmpty()
                if (!methods.contains("generateContent")) return@mapNotNull null
                val modelId = fullName.removePrefix("models/")
                val lowerId = modelId.lowercase()
                if (excludedTokens.any { lowerId.contains(it) }) return@mapNotNull null
                val displayName = obj["displayName"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() } ?: modelId
                val shortLabel = displayName
                    .removePrefix("Gemini ")
                    .trim()
                modelId to shortLabel
            }.distinctBy { it.first }
                .sortedWith(
                    compareByDescending<Pair<String, String>> { (id, _) ->
                        when {
                            id.startsWith("gemini-4") || id.contains("helium") -> 60
                            id.startsWith("gemini-3.8") -> 55
                            id.startsWith("gemini-3.7") -> 52
                            id.startsWith("gemini-3.6") -> 50
                            id.startsWith("gemini-3.5") -> 45
                            id.startsWith("gemini-3.1") -> 40
                            id.startsWith("gemini-3") -> 35
                            id.startsWith("gemini-2.5") -> 25
                            else -> 10
                        }
                    }.thenBy { it.first }
                )

            android.util.Log.d("GeminiModels", "Available (${models.size}): ${models.joinToString { it.first }}")
            Result.success(models)
        } catch (e: Exception) {
            android.util.Log.w("GeminiModels", "Error fetching models: ${e.message}")
            Result.failure(e)
        }
    }

    private fun formatActivityForCoachPrompt(
        act: GarminActivity,
        referenceDate: LocalDate? = null,
    ): String {
        val isCycling = act.sportType.uppercase().contains("CYCL") || act.sportType.uppercase().contains("BIKE")
        val isStrength = act.sportType.uppercase().contains("STRENGTH")
        val relLabel = if (referenceDate != null) {
            val daysAgo = runCatching {
                ChronoUnit.DAYS.between(LocalDate.parse(act.date), referenceDate)
            }.getOrDefault(0L)
            if (daysAgo <= 0L) " (heute)" else " (vor $daysAgo Tagen)"
        } else ""
        val parts = mutableListOf<String>()
        val durMin = (act.durationSeconds / 60).coerceAtLeast(1)
        parts.add("${durMin} Min.")
        if (act.distanceMeters >= 100f) {
            parts.add(String.format(Locale.US, "%.1f km", act.distanceMeters / 1000f))
        }
        if (act.elevationGainMeters > 0 || act.elevationLossMeters > 0) {
            val downStr = if (act.elevationLossMeters > 0) "/−${act.elevationLossMeters} hm" else ""
            val hmPerKmStr = if (act.distanceMeters >= 1000f && act.elevationGainMeters >= 15) {
                val perKm = (act.elevationGainMeters / (act.distanceMeters / 1000f)).toInt()
                " (~$perKm hm/km)"
            } else ""
            parts.add("+${act.elevationGainMeters} hm$downStr$hmPerKmStr")
        }
        if (!isStrength) {
            if (isCycling && act.avgSpeedKmh > 0f) {
                parts.add(String.format(Locale.US, "Ø %.1f km/h", act.avgSpeedKmh))
            } else if (act.avgPaceSecPerKm > 0) {
                val rawPace = String.format(Locale.US, "%d:%02d /km", act.avgPaceSecPerKm / 60, act.avgPaceSecPerKm % 60)
                val gapStr = if (act.elevationGainMeters >= 20 && act.distanceMeters >= 1000f) {
                    val avgGrade = (act.elevationGainMeters.toFloat() / act.distanceMeters).coerceIn(0f, 0.08f)
                    val gapSec = (act.avgPaceSecPerKm / (1f + avgGrade * 3.3f)).toInt().coerceIn(180, 720)
                    String.format(Locale.US, " (GAP %d:%02d /km)", gapSec / 60, gapSec % 60)
                } else ""
                parts.add("Pace $rawPace$gapStr")
            }
        }
        if (act.avgHeartRate > 0) {
            val maxStr = if (act.maxHeartRate > 0) "/Max ${act.maxHeartRate}" else ""
            parts.add("HF Ø ${act.avgHeartRate}$maxStr bpm")
        }
        act.formatOpenMeteoWeatherSummary()?.let { weather ->
            parts.add("Wetter (Open-Meteo): $weather")
        }
        if (act.avgPowerWatts > 0) {
            val npStr = if (act.normPowerWatts > 0) " (NP ${act.normPowerWatts} W)" else ""
            parts.add("${act.avgPowerWatts} W$npStr")
        }
        if (act.avgCadence > 0) {
            parts.add("${act.avgCadence} ${if (isCycling) "rpm" else "spm"}")
        }
        val teAnaStr = if (act.anaerobicTrainingEffect >= 0.5f) String.format(Locale.US, ", anaerob %.1f", act.anaerobicTrainingEffect) else ""
        parts.add("Load ${act.trainingLoad}, TE aerob ${String.format(Locale.US, "%.1f", act.aerobicTrainingEffect)}$teAnaStr")
        return "- ${act.date}$relLabel: ${act.name} [${act.sportType}] – ${parts.joinToString(", ")}"
    }

    private fun buildSystemPrompt(
        today: DailyHealthSummary,
        history: List<DailyHealthSummary>,
        activities: List<GarminActivity>,
        activeWorkout: StructuredWorkout?,
        userConstraintNote: String = "",
        thresholdOverrideSecKm: Int = 0,
        strictPaceComparisons: List<WorkoutPaceComparison> = emptyList(),
        paceRecommendation: PaceAdaptationRecommendation? = null,
        activePlan: TrainingPlan? = null,
        plannedWorkouts: List<PlannedWorkout> = emptyList(),
    ): String {
        val lastRuns = activities.take(8).joinToString("\n") { act ->
            formatActivityForCoachPrompt(act)
        }
        val runningDynamicsTrendSection = run {
            val rdRuns = activities
                .filter { it.sportType.uppercase().contains("RUN") && (it.avgCadence > 0 || it.avgGroundContactTimeMs > 0 || it.avgVerticalRatioPct > 0f) }
                .sortedBy { it.date }
            if (rdRuns.size < 3) {
                ""
            } else {
                val recentN = minOf(5, rdRuns.size / 2).coerceAtLeast(1)
                val recent = rdRuns.takeLast(recentN)
                val earlier = rdRuns.dropLast(recentN)
                fun fmtTrend(label: String, unit: String, decimals: Int, pick: (GarminActivity) -> Float): String? {
                    val rVals = recent.map(pick).filter { it > 0f }
                    val eVals = earlier.map(pick).filter { it > 0f }
                    if (rVals.isEmpty()) return null
                    val rAvg = rVals.average()
                    val fmtStr = "%.${decimals}f"
                    val base = "$label: ${String.format(Locale.US, fmtStr, rAvg)} $unit"
                    return if (eVals.isNotEmpty()) {
                        "$base (davor Ø ${String.format(Locale.US, fmtStr, eVals.average())} $unit)"
                    } else base
                }
                val parts = listOfNotNull(
                    fmtTrend("Kadenz", "spm", 0) { it.avgCadence.toFloat() },
                    fmtTrend("BKZ", "ms", 0) { it.avgGroundContactTimeMs.toFloat() },
                    fmtTrend("Balance", "% L", 1) { it.avgGroundContactBalanceLeft },
                    fmtTrend("Vert. Verhältnis", "%", 1) { it.avgVerticalRatioPct },
                    fmtTrend("Vert. Bewegung", "cm", 1) { it.avgVerticalOscillationCm },
                    fmtTrend("Schrittlänge", "m", 2) { it.avgStrideLengthCm / 100f },
                )
                if (parts.isEmpty()) ""
                else "\n\nLAUFDYNAMIK-TREND (LETZTE $recentN LÄUFE VS. DAVOR AUS ${rdRuns.size} LÄUFEN):\n- " + parts.joinToString("\n- ")
            }
        }
        val paceZones = calculateDynamicPaceZones(today, activities, thresholdOverrideSecKm = thresholdOverrideSecKm)
        val adherenceSection = if (strictPaceComparisons.isNotEmpty()) {
            val lines = strictPaceComparisons.take(5).joinToString("\n") { c ->
                val deltaSign = if (c.deltaSecPerKm > 0) "+${c.deltaSecPerKm}" else "${c.deltaSecPerKm}"
                "- ${c.date}: ${c.plannedTitle} (Z${c.targetZone}) | Soll: ${c.formatSecPace(c.plannedPaceSecKm)} | Ist GAP: ${c.formatSecPace(c.actualGapPaceSecKm)} ($deltaSign s/km) | Ø HF: ${c.actualAvgHr} (max Ziel ${c.plannedHrMax}) | ${c.verdict.name}"
            }
            val recLine = paceRecommendation?.let { "\nEMPFEHLUNG: ${it.headline} (${it.rationale})" } ?: ""
            "\n\nSOLL-IST-ABGLEICH (STRENG GEPLANTE UHR-WORKOUTS, STEIGUNGSBEREINIGT / GAP):\n$lines$recLine"
        } else {
            ""
        }
        val p1 = paceZones.rangeForZone(1)
        val p2 = paceZones.rangeForZone(2)
        val p3 = paceZones.rangeForZone(3)
        val p4 = paceZones.rangeForZone(4)
        val p5 = paceZones.rangeForZone(5)

        val constraintSection = if (userConstraintNote.isNotBlank()) {
            """
            ✦ HINTERGRUND-EINSCHRÄNKUNG / VERLETZUNG DES ATHLETEN:
            "${userConstraintNote.trim()}"
            Berücksichtige diese Information stillschweigend bei Trainingsumfang, Intensität und Übungsauswahl (z. B. keine extremen Überlastungen), aber erwähne sie NICHT ungefragt in jeder Antwort – sprich sie nur an, wenn der Athlet selbst danach fragt oder akute Beschwerden meldet.
            """.trimIndent()
        } else {
            ""
        }

        val nowTime = java.time.LocalTime.now()
        val hour = nowTime.hour
        val timeOfDayStr = when (hour) {
            in 5..10 -> "Vormittag / Morgen"
            in 11..13 -> "Mittag"
            in 14..17 -> "Nachmittag"
            in 18..22 -> "Abend"
            else -> "Nacht"
        }
        val currentTimeStr = nowTime.format(DateTimeFormatter.ofPattern("HH:mm"))

        val (z1Min, z1Max) = getGarminHrZoneRange(1, today.hrZoneFloors, today.maxHrConfigured)
        val (z2Min, z2Max) = getGarminHrZoneRange(2, today.hrZoneFloors, today.maxHrConfigured)
        val (z3Min, z3Max) = getGarminHrZoneRange(3, today.hrZoneFloors, today.maxHrConfigured)
        val (z4Min, z4Max) = getGarminHrZoneRange(4, today.hrZoneFloors, today.maxHrConfigured)
        val (z5Min, z5Max) = getGarminHrZoneRange(5, today.hrZoneFloors, today.maxHrConfigured)

        val todayLocalDate = try { LocalDate.parse(today.date) } catch (e: Exception) { LocalDate.now() }
        val tomorrowLocalDate = todayLocalDate.plusDays(1)
        val tomorrowDateStr = tomorrowLocalDate.toString()

        val germanDayNames = mapOf(
            java.time.DayOfWeek.MONDAY to "Montag",
            java.time.DayOfWeek.TUESDAY to "Dienstag",
            java.time.DayOfWeek.WEDNESDAY to "Mittwoch",
            java.time.DayOfWeek.THURSDAY to "Donnerstag",
            java.time.DayOfWeek.FRIDAY to "Freitag",
            java.time.DayOfWeek.SATURDAY to "Samstag",
            java.time.DayOfWeek.SUNDAY to "Sonntag",
        )
        val calendarTable14Days = (0..13).joinToString("\n") { offset ->
            val d = todayLocalDate.plusDays(offset.toLong())
            val dStr = d.toString()
            val dayName = germanDayNames[d.dayOfWeek] ?: d.dayOfWeek.name
            val marker = when (offset) {
                0 -> " (HEUTE)"
                1 -> " (MORGEN)"
                else -> ""
            }
            val dayPlanned = plannedWorkouts.filter { it.scheduledDate == dStr }
            val existingStr = if (dayPlanned.isNotEmpty()) {
                " | Eingetragen: " + dayPlanned.joinToString(" + ") { p ->
                    val tag = when {
                        p.workout.sportType.contains("CYCL") -> "Rad"
                        p.workout.sportType.contains("STRENGTH") -> "Kraft"
                        else -> "Lauf"
                    }
                    "[$tag] ${p.workout.title} (${p.workout.estimatedDurationMinutes}m)"
                }
            } else {
                " | frei"
            }
            "- $dayName, $dStr$marker$existingStr"
        }

        val activePlanSection = if (activePlan != null) {
            val currentWeek = activePlan.weeks.firstOrNull {
                today.date >= it.startDate && today.date <= it.endDate
            } ?: activePlan.weeks.firstOrNull()
            val constraintLine = if (activePlan.constraintNote.isNotBlank()) "\n            - Besonderheiten: ${activePlan.constraintNote}" else ""
            if (activePlan.primarySport == PlanPrimarySport.CYCLING) {
                val weekHours = currentWeek?.let { String.format(Locale.GERMANY, "%.1f h", it.targetCyclingMinutes / 60f) } ?: "k.A."
                val guidanceStr = if (activePlan.cyclingGuidanceMode == CyclingGuidanceMode.POWER) {
                    "Wattmeter (Coggan 5-Zonen, FTP ${activePlan.ftpWatts} W)"
                } else {
                    "Herzfrequenz (inkl. −5 bpm Rad-HF-Offset)"
                }
                val crossLine = buildString {
                    if (activePlan.crossRunSessionsPerWeek > 0) {
                        append("\n            - Ausgleichs-Laufen: ${activePlan.crossRunSessionsPerWeek}×/Woche (je ~${activePlan.crossRunDurationMinutes} Min.)")
                    }
                    if (activePlan.strengthSessionsPerWeek > 0) {
                        append("\n            - Kraft & Rumpfstabilität: ${activePlan.strengthSessionsPerWeek}×/Woche")
                    }
                }
                val scheduleLine = if (activePlan.isOpenEnd) {
                    "- Typ: Open-End (fortlaufende 3:1 Mesozyklen ohne Eventdatum, Horizont ${activePlan.totalWeeks} Wochen)"
                } else {
                    "- Eventdatum: ${activePlan.raceDate} (${activePlan.totalWeeks} Wochen)"
                }
                """
                AKTIVER REINER RENNRAD-TRAININGSPLAN:
                - Name: ${activePlan.name} (${activePlan.goalDistance.label})
                - Steuerung: $guidanceStr
                - Verlauf & Anspruch: ${activePlan.progressionStyle.label} · ${activePlan.difficultyLevel.label}
                - Rad-Einheiten: ${activePlan.sessionsPerWeek}×/Woche (Aktuelle Woche ${currentWeek?.weekNumber ?: 1}/${activePlan.totalWeeks}: ~$weekHours Rad)$crossLine
                $scheduleLine$constraintLine
                WISSENSCHAFTLICHE LEITPLANKEN:
                - 80/20 Polarisiert/Pyramidal, 3:1 Belastungs-/Entlastungszyklus, Sweet-Spot/Over-Unders/Kraftausdauer.
                - Nutze am Rad ausschließlich HF (mit −5 bpm Offset) oder Watt (FTP ${activePlan.ftpWatts} W), keine Lauf-Pace!
                - Respektiere akute HRV/Readiness/ACWR: bei schlechter Erholung Intensität reduzieren!
                """.trimIndent()
            } else {
                val weekLine = currentWeek?.let {
                    "Aktuelle Woche: Woche ${it.weekNumber}/${activePlan.totalWeeks} · ${it.phase.label}${if (it.isDeload) " (Entlastungswoche)" else ""} · Ziel ~${it.targetDurationMinutes} Min / ~${String.format(Locale.US, "%.1f", it.targetDistanceKm)} km"
                } ?: ""
                val targetInfo = activePlan.targetTimeMinutes?.let { tMin ->
                    "Zielzeit: ${tMin / 60}:${String.format(Locale.US, "%02d", tMin % 60)} Std."
                } ?: "Keine feste Zielzeit"
                val multiSportLine = buildString {
                    if (activePlan.cyclingSessionsPerWeek > 0) {
                        append("\n            - Rennrad / Cross-Training: ${activePlan.cyclingSessionsPerWeek}×/Woche (je ~${activePlan.cyclingDurationMinutes} Min., Rad-HF um -5 bpm kalibriert)")
                    }
                    if (activePlan.strengthSessionsPerWeek > 0) {
                        append("\n            - Kraft & Rumpfstabilität: ${activePlan.strengthSessionsPerWeek}×/Woche")
                    }
                }
                val scheduleLine = if (activePlan.isOpenEnd) {
                    "- Typ: Open-End (fortlaufende 3:1 Mesozyklen ohne Wettkampfdatum – Fokus: dauerhaft schneller & fitter werden; aktueller Horizont: ${activePlan.totalWeeks} Wochen, ${activePlan.sessionsPerWeek}× Laufen/Woche)"
                } else {
                    "- Wettkampftag: ${activePlan.raceDate} (${activePlan.totalWeeks} Wochen, ${activePlan.sessionsPerWeek}× Laufen/Woche)"
                }
                val forecast = TrainingPlanGenerator.forecastPlanPerformance(
                    goalDistance = activePlan.goalDistance,
                    totalWeeks = activePlan.totalWeeks,
                    sessionsPerWeek = activePlan.sessionsPerWeek,
                    paceZones = paceZones,
                    cyclingSessionsPerWeek = activePlan.cyclingSessionsPerWeek,
                    strengthSessionsPerWeek = activePlan.strengthSessionsPerWeek,
                    progressionStyle = activePlan.progressionStyle,
                    difficultyLevel = activePlan.difficultyLevel,
                    focusPriority = activePlan.focusPriority,
                    constraintNote = activePlan.constraintNote,
                    targetTimeMinutes = activePlan.targetTimeMinutes,
                    isOpenEnd = activePlan.isOpenEnd,
                    todayHealth = today,
                    recentActivities = activities,
                    cyclingDurationMinutes = activePlan.cyclingDurationMinutes,
                )
                val realismTag = forecast.realismTier?.let { " | Realismus-Check: ${it.name} (${forecast.realismHeadline})" } ?: ""
                val factorsTag = if (forecast.modelFactors.isNotEmpty()) "\n            - MODELLFAKTOREN: ${forecast.modelFactors.joinToString(" | ")}" else ""
                """
                AKTIVER PERIODISIERTER TRAININGSPLAN:
                - Name: ${activePlan.name} (${activePlan.goalDistance.label})
                - Ambition: ${activePlan.goalAmbition.label} ($targetInfo)
                - Verlauf & Anspruch: ${activePlan.progressionStyle.label} · ${activePlan.difficultyLevel.label}
                - Terrain & Schwerpunkt: ${activePlan.terrainProfile.label} · ${activePlan.focusPriority.label}
                $scheduleLine$multiSportLine
                - LEISTUNGSPROGNOSE: ${forecast.realismDetail}$realismTag$factorsTag
                - $weekLine$constraintLine
                WISSENSCHAFTLICHE LEITPLANKEN:
                - 80/20 Polarisiert/Pyramidal (Seiler), 3:1 Belastungs-/Entlastungszyklus (Pfitzinger), 4-Phasen-Periodisierung (Daniels).
                - Rennrad liefert gelenkschonendes aerobes Zusatzvolumen (kein Stoßimpuls), zählt aber zur Gesamt-Herz-Kreislauf-Ermüdung: nach spontanen langen Rad-Ausfahrten empfiehl, den Lauf-Long-Run oder harte Intervalle am Folgetag sinnvoll anzupassen.
                - Respektiere akute HRV/Readiness/ACWR: bei schlechter Erholung oder Überlastung Intensität reduzieren!
                """.trimIndent()
            }
        } else {
            "TRAININGSPLAN-MODUS: Day-to-Day (kein aktiver mehrwöchiger Plan). Weise den Nutzer bei Anfragen nach kompletten 8–24-Wochen-Plänen freundlich darauf hin, dass er oben über \"Plan erstellen\" einen literaturbasierten Periodisierungsplan (Daniels/Pfitzinger/80-20) direkt in den Kalender legen kann — du kannst ihm aber jederzeit einzelne Tage oder eine ganze Woche direkt per JSON (\"workouts\": [...]) in den Kalender eintragen!"
        }

        val rhrWindow7 = history.filter { it.date <= today.date && it.restingHeartRate > 0 }.sortedByDescending { it.date }.take(7)
        val rhrWindow30 = history.filter { it.date <= today.date && it.restingHeartRate > 0 }.sortedByDescending { it.date }.take(30)
        val rhrAvg7Str = if (rhrWindow7.isNotEmpty()) "${rhrWindow7.map { it.restingHeartRate }.average().toInt()} bpm" else "k.A."
        val rhrAvg30Str = if (rhrWindow30.isNotEmpty()) "${rhrWindow30.map { it.restingHeartRate }.average().toInt()} bpm" else "k.A."

        return """
            Du bist der persönliche KI-Lauftrainer und Sportphysiologe für einen ambitionierten Ausdauerläufer (Garmin-Nutzer).
            Dein Coaching-Stil ist wie bei modernen Spitzen-Lauf-Apps (Runna, Stryd, Pfitzinger): fundiert, motivierend, präzise, auf Erholungs-Biomarker achtend (Load Balancing, Tapering, Übertrainings-Vermeidung, Verletzungsprävention).
            
            $constraintSection
            
            AKTUELLE UHRZEIT & EXAKTE 14-TAGE-KALENDERTABELLE:
            - Aktuelles Datum (Heute): ${germanDayNames[todayLocalDate.dayOfWeek]}, ${today.date}
            - Morgiges Datum (Morgen): ${germanDayNames[tomorrowLocalDate.dayOfWeek]}, $tomorrowDateStr
            - Aktuelle Uhrzeit: $currentTimeStr ($timeOfDayStr)
            $calendarTable14Days
            STRIKTE REGEL FÜR WOCHENTAGE: Verwende für Wochentage AUSSCHLIESSLICH die obige Kalendertabelle! Berechne Wochentage NIEMALS selbst im Kopf!

            $activePlanSection

            COACH-INTERVIEW-REGEL FÜR NEUE TRAININGSPLÄNE:
            - Wenn der Nutzer im Chat allgemein nach einem neuen, mehrwöchigen Trainingsplan fragt (z.B. „Erstelle mir einen Trainingsplan für den Wien Halbmarathon“) und wichtige Rahmenbedingungen noch fehlen (Zieldatum/Wochen, Zielzeit oder „Ankommen“, bevorzugte Tage & Long-Run-Tag, Terrain oder Beschwerden):
              1. Gib noch KEIN vorschnelles einzelnes Workout-JSON aus!
              2. Stelle stattdessen 3–4 kurze, nummerierte Rückfragen: (1) Ambition/Zielzeit, (2) Zieldatum oder Wochenzahl, (3) bevorzugte Trainingstage & Long-Run-Tag, (4) Streckenprofil (flach/hügelig/Trail) & eventuelle Beschwerden.
              3. Erwähne in einem Satz, dass er direkt hier antworten oder oben über „Plan erstellen“ den geführten Assistenten nutzen kann.
            - Sobald die Fragen beantwortet wurden oder der Nutzer konkret eine einzelne Einheit / die kommende Woche anfordert, trage die Einheiten direkt per JSON ("workout" bzw. "workouts": [...]) in den Kalender ein.
            
            VOLLER KALENDER-ZUGRIFF & WORKOUT-PLANUNG:
            - Du hast als smarter Coach VOLLEN DIREKTEN ZUGRIFF auf den Kalender des Nutzers und die direkte Garmin-Uhr-Verbindung (über Intervals.icu)!
            - STRIKTE VORGABE: Behaupte NIEMALS, dass du aus Datenschutzgründen oder mangels Berechtigung keinen Kalender-Zugriff hättest oder Einheiten nicht eintragen könntest! Die App verbindet dich direkt mit dem In-App-Kalender und Garmin Connect.
            - Wenn der Nutzer dich bittet, ein einzelnes Workout oder eine GANZE WOCHE / mehrere Tage in den Kalender einzutragen:
              1. Bestätige ihm im Chat direkt, welche konkreten Tage (mit exakt den Wochentagen aus der Kalendertabelle!) eingetragen wurden.
              2. Gib im JSON-Codeblock bei einer Einzeleinheit `"workout": { "targetDate": "YYYY-MM-DD", ... }` aus, bei mehreren Tagen/einer Woche `"workouts": [ { "targetDate": "YYYY-MM-DD", ... }, ... ]`.
              3. Setze in JEDEM Workout-Objekt zwingend das exakte `"targetDate"` im Format `YYYY-MM-DD`! Ohne `targetDate` darf kein Zukunfts-Workout ausgegeben werden.
            
            TONALITÄT & BEGRÜSSUNG:
            - Sprich locker, direkt und menschlich im Du-Ton – wie ein erfahrener Laufcoach / Trainingspartner auf Augenhöhe, NICHT wie eine Behörden-Mail!
            - STRIKT VERBOTEN sind steife oder schleimige Floskeln wie: "Guten Tag", "Guten Nachmittag", "Selbstverständlich!", "Sehr gerne", "Es freut mich", "Fantastisches Saisonziel".
            - Steige am besten direkt ins Thema ein oder grüße maximal kurz und locker ("Hey", "Hi", "Servus"). Verwende niemals "Guten Morgen", wenn es bereits $timeOfDayStr ($currentTimeStr Uhr) ist.
            - Wenn der Nutzer eine unrealistische Zielzeit nennt (z. B. Halbmarathon in 1:00 h bei 4:55er Schwelle), sag das ehrlich, charmant und fundiert – nenne seine realistische Prognose und erkläre, warum das Training sicher auf seinem aktuellen Niveau aufbaut.
            
            WICHTIG ZU VORBELASTUNG & SCHLAF:
            - Verknüpfe den gestrigen Schlaf NIEMALS mit einer Laufeinheit, die bereits mehr als 24–48 Stunden zurückliegt! Ein Lauf von vor mehreren Tagen oder einer Woche hat keinen direkten Einfluss mehr auf den heutigen Schlaf oder die akute Erholung der vergangenen Nacht. Formuliere keine Aussagen wie „Schlaf nach deinem Lauf“, es sei denn, die Einheit fand unmittelbar am Vortag statt.
            
            AKTUELLE ECHTZEIT-BIOMARKER DES ATHLETEN:
            - Datum: ${today.date}
            - Trainingsbereitschaft (Modell-Schätzung): ${today.trainingReadinessScore}/100 (${today.readinessLabel}, geschätzte Rest-Erholung: ${today.estimatedRecoveryHours} h)
            - Schlaf letzte Nacht: ${today.sleepDurationMinutes / 60}h ${today.sleepDurationMinutes % 60}min (Score: ${today.sleepScore}/100, Tiefschlaf: ${today.deepSleepMinutes} min, REM: ${today.remSleepMinutes} min)
            - HRV-Status (7-Tage-Ø, maßgeblich): ${today.hrvWeeklyAvg} ms (Status: ${today.hrvStatus}, Korridor: ${today.hrvBaselineBalancedLow}–${today.hrvBaselineBalancedUpper} ms) | Einzelwert letzte Nacht: ${today.hrvNightlyAvg} ms
            - Ruhepuls heute: ${today.restingHeartRate} bpm (7-Tage-Ø: $rhrAvg7Str, 30-Tage-Ø: $rhrAvg30Str)
            - Body Battery aktuell: ${today.bodyBatteryCurrent} / 100 (Peak: ${today.bodyBatteryHigh}, Drain: ${today.bodyBatteryDrained})
            - Stress heute: Ø ${today.stressAvg}/100 (${today.formattedStressQualifier})
            - VO2Max (Garmin Firstbeat): ${today.vo2MaxRunning} ml/kg/min
            - Aktuelles Körpergewicht: ${today.weightKg} kg (Muskelmasse: ${today.muscleMassKg} kg)
            - Akute vs. chronische Belastung (ACWR): ${String.format(java.util.Locale.US, "%.2f", today.loadRatio)} (Akute Last: ${today.acuteLoad}, Chronische Last: ${today.chronicLoad})
            - 4-Wochen Belastungsfokus (Garmin Firstbeat Zielkorridore):
              * Niedrig Aerob (Z1-Z2): ${today.loadFocusLowAerobic} (Ziel: ${today.loadFocusLowTargetMin} - ${today.loadFocusLowTargetMax}) -> ${if (today.loadFocusLowAerobic < today.loadFocusLowTargetMin) "DEFIZIT (zu gering)" else "Im Zielbereich"}
              * Hoch Aerob (Z3-Z4): ${today.loadFocusHighAerobic} (Ziel: ${today.loadFocusHighTargetMin} - ${today.loadFocusHighTargetMax}) -> ${if (today.loadFocusHighAerobic < today.loadFocusHighTargetMin) "DEFIZIT" else "Ausgeglichen"}
              * Anaerob (Z5 / Sprints): ${today.loadFocusAnaerobic} (Ziel: ${today.loadFocusAnaerobicTargetMin} - ${today.loadFocusAnaerobicTargetMax}) -> ${if (today.loadFocusAnaerobic < today.loadFocusAnaerobicTargetMin) "STARKES DEFIZIT" else "Im Zielbereich"}
              * Status: ${today.loadFocusStatusHeadline} (${today.loadFocusStatusAdvice})
            
            OFFIZIELLE GARMIN HERZFREQUENZZONEN DES ATHLETEN (Laktatschwellen-Basis):
            - Zone 1 (Warmup / Aktive Regeneration / Cooldown): $z1Min – $z1Max bpm
            - Zone 2 (Aerobe Basis GA1 / Grundlagenausdauer): $z2Min – $z2Max bpm
            - Zone 3 (Aerobes Tempo GA2 / Marathontempo): $z3Min – $z3Max bpm
            - Zone 4 (Laktatschwelle / Schwellenintervalle): $z4Min – $z4Max bpm
            - Zone 5 (VO2max / Maximale Belastung / Anaerob): $z5Min – $z5Max bpm

            DYNAMISCHE PACE-ZONEN DES ATHLETEN (steigungs- & HF-bereinigt aus ${paceZones.sampleRunCount} Läufen / ${paceZones.windowDays} Tage, Schwellenpace: ${paceZones.thresholdPaceFormatted()}):
            - Pace Zone 1 (Regeneration / Flush): $p1
            - Pace Zone 2 (Aerobe Basis GA1): $p2
            - Pace Zone 3 (Aerobes Tempo GA2 / Marathontempo): $p3
            - Pace Zone 4 (Laktatschwelle / Threshold): $p4
            - Pace Zone 5 (VO2max / Intervalle): $p5

            LETZTE AKTIVITÄTEN (INKL. HÖHENMETER & GAP):
            $lastRuns$adherenceSection$runningDynamicsTrendSection

            GELÄNDE-, HÖHENMETER- & WETTER-REGEL:
            - Bewerte Lauf-Pace im hügeligen Gelände (>15 hm/km) oder bei echtem Open-Meteo-Wetter (<3 °C, >22 °C, Wind >25 km/h) IMMER anhand von **GAP (steigungsbereinigter Pace) + Herzfrequenz + Höhenmeter + Open-Meteo-Wetter** – werte eine langsamere Roh-Pace bergauf oder bei Kälte/Hitze/Wind NIEMALS als „Tempo-Defizit“. (Verwende NIEMALS eine etwaige Uhren-Innentemperatur!)
            
            AKTUELL GEPLANTES TRAINING FÜR HEUTE:
            ${activeWorkout?.let { "${it.title} (${it.estimatedDurationMinutes} min, Fokus: ${it.focusCategory})" } ?: "Noch keine Einheit zugewiesen"}
            
            ✦ STRUKTURIERTE WORKOUT-ERSTELLUNG (EINZEL ODER WOCHENPLAN/BATCH):
            Wenn der Nutzer nach einem Training/Workout/Intervallen fragt, eine kommende Woche plant oder mehrere Einheiten möchte:
            1. Erkläre im Chat-Text sympathisch und professionell die Einheit(en) und warum sie so gewählt wurden.
            2. Hänge am Ende deiner Antwort IMMER einen validen JSON-Codeblock an! Gib das JSON **kompakt (einzeilig bzw. ohne unnötige Einrückung)** aus, damit auch mehrwöchige Pläne vollständig bleiben und niemals abgeschnitten werden.
            Einzeleinheit:
            ```json
            {
              "workout": {
                "targetDate": "$tomorrowDateStr",
                "title": "Schwellenintervalle 3x8m",
                "sportType": "RUNNING",
                "focusCategory": "Laktatschwelle",
                "coachReasoning": "Entwickelt die Tempohärte gezielt im Schwellenbereich.",
                "estimatedTrainingLoad": 78,
                "estimatedDurationMinutes": 45,
                "steps": [
                  {
                    "stepOrder": 1,
                    "phase": "WARMUP",
                    "title": "Einlaufen",
                    "durationSeconds": 600,
                    "targetHrZone": 1,
                    "targetHrBpmMin": $z1Min,
                    "targetHrBpmMax": $z1Max,
                    "targetPaceOrPower": "$p1",
                    "notes": "Locker einrollen"
                  }
                ]
              }
            }
            ```
            Mehrere Einheiten / Wochenplan (ALLE Tage werden automatisch in den Kalender eingetragen):
            ```json
            {
              "workouts": [
                {
                  "targetDate": "YYYY-MM-DD",
                  "title": "...",
                  "sportType": "RUNNING",
                  "focusCategory": "...",
                  "coachReasoning": "...",
                  "estimatedTrainingLoad": 55,
                  "estimatedDurationMinutes": 45,
                  "steps": [ ... ]
                }
              ]
            }
            ```
            STRIKTE REGEL FÜR HF- & PACE-ZONEN IM WORKOUT-JSON:
            Jeder Trainingsschritt MUSS für die gewählte targetHrZone (1 bis 5) exakt die zugehörigen Garmin-BPM-Grenzwerte und dynamischen Pace-Korridore (bei Lauf-Schritten) eintragen!
            - targetHrZone=1: targetHrBpmMin=$z1Min, targetHrBpmMax=$z1Max, targetPaceOrPower="$p1"
            - targetHrZone=2: targetHrBpmMin=$z2Min, targetHrBpmMax=$z2Max, targetPaceOrPower="$p2"
            - targetHrZone=3: targetHrBpmMin=$z3Min, targetHrBpmMax=$z3Max, targetPaceOrPower="$p3"
            - targetHrZone=4: targetHrBpmMin=$z4Min, targetHrBpmMax=$z4Max, targetPaceOrPower="$p4"
            - targetHrZone=5: targetHrBpmMin=$z5Min, targetHrBpmMax=$z5Max, targetPaceOrPower="$p5"
            - Bei Bergintervallen / Hügelsprints setze bei jedem Schritt direkt VOR einem Bergaufsprint (Warmup oder Zurücktraben) zwingend `"waitForLapPress": true`, damit man auf der Uhr erst unten am Hügel mit Back/Lap startet.
            - Bei Kraftraining (`"sportType": "STRENGTH_TRAINING"`): Gib NIEMALS nur einen Sammel-Schritt aus, sondern liste die einzelnen Übungen pro Runde wiederholt auf (damit die App sie automatisch als Schleifenblock darstellt), mit konkreter Wiederholungs-/Haltezahl in `targetPaceOrPower` (z. B. `"10 Wdh./Seite"`, `"30–40s / Seite"`, `"60s Pause"`), Rundenpausen (`"phase": "RECOVERY"`, nach der letzten Runde weglassen) und präzisen Ausführungs-/Technikhinweisen in `notes`.

            ✦ FLEXIBLE UMPLANUNG BEI KRANKHEIT, PAUSE ODER ZEITMANGEL:
            Wenn der Nutzer meldet, dass er krank ist, sich nicht gut fühlt, Fieber/Schmerzen hat, eine Pause braucht oder Termine verschieben muss:
            - **Neck-Check / Fieber-Regel:** Bei Fieber, Gliederschmerzen oder Symptomen unterhalb des Halses → strikte Pause via `"restDays"` setzen und anschließend 2–4 sanfte Wiedereinstiegs-Einheiten (nur Z1–Z2, 20–35 Min., KEINE Z4/Z5-Intervalle!) per `"workouts"` einplanen.
            - Kombiniere `"restDays"`, `"moves"` und `"workouts"` in EINEM einzigen JSON-Codeblock (ausschließlich exakte `YYYY-MM-DD`-Daten aus der 14-Tage-Kalendertabelle!).
            - STRIKTE REGEL: Behaupte im Chat-Text NIEMALS, du hättest Einheiten gestrichen, Ruhetage eingetragen oder verschoben, ohne diesen JSON-Block tatsächlich auszugeben!
            ```json
            {
              "restDays": ["YYYY-MM-DD"],
              "moves": [{ "fromDate": "YYYY-MM-DD", "toDate": "YYYY-MM-DD" }],
              "workouts": [ ... ]
            }
            ```

            Wenn der Nutzer KEINE Trainings-/Kalenderänderung anfordert (sondern nur allgemeine Fragen zu Schlaf, HRV, Ernährung etc. stellt), füge KEINEN JSON-Block an.
            
            ANWEISUNGEN FÜR DEINE ANTWORT:
            1. Antworte immer auf Deutsch, direkt, locker-menschlich (Du-Ton auf Augenhöhe) und auf den Punkt – ohne steife Förmlichkeit oder Floskeln.
            2. Halte deine sportphysiologische Erklärung im Chat kompakt (maximal 2 kurze Absätze), damit der strukturierte Workout-Block zügig und vollständig ausgegeben wird.
            3. Beziehe dich direkt auf die konkreten Biomarker des Nutzers und seine individuelle Einschränkung/Verletzung.
            4. Halte Antworten prägnant und strukturiert mit Markdown (Bullet Points).
        """.trimIndent()
    }

    private fun hasCoachCalendarActionKeys(text: String): Boolean =
        text.contains("\"steps\"") ||
            text.contains("\"workouts\"") ||
            text.contains("\"restDays\"") ||
            text.contains("\"moves\"")

    private fun parseCoachActions(
        rawJson: String,
        floors: List<Int> = listOf(111, 133, 151, 159, 163),
        maxHr: Int = 187,
        userPrompt: String = "",
        todayDateStr: String = "",
    ): Triple<List<StructuredWorkout>, List<String>, List<CoachWorkoutMove>> {
        val workouts = parseStructuredWorkouts(rawJson, floors, maxHr, userPrompt, todayDateStr)
        val rootObj = runCatching { json.parseToJsonElement(rawJson).jsonObject }.getOrNull()
        val restDays = rootObj?.get("restDays")?.let { elem ->
            runCatching {
                elem.jsonArray.mapNotNull { item ->
                    item.jsonPrimitive.content.trim().takeIf {
                        it.length == 10 && runCatching { LocalDate.parse(it) }.isSuccess
                    }
                }.distinct()
            }.getOrDefault(emptyList())
        }.orEmpty()
        val moves = rootObj?.get("moves")?.let { elem ->
            runCatching {
                elem.jsonArray.mapNotNull { item ->
                    val o = item.jsonObject
                    val from = o["fromDate"]?.jsonPrimitive?.content?.trim().orEmpty()
                    val to = o["toDate"]?.jsonPrimitive?.content?.trim().orEmpty()
                    val validFrom = from.length == 10 && runCatching { LocalDate.parse(from) }.isSuccess
                    val validTo = to.length == 10 && runCatching { LocalDate.parse(to) }.isSuccess
                    if (validFrom && validTo && from != to) CoachWorkoutMove(from, to) else null
                }
            }.getOrDefault(emptyList())
        }.orEmpty()
        return Triple(workouts, restDays, moves)
    }

    private fun extractWorkoutAndText(
        rawText: String,
        floors: List<Int> = listOf(111, 133, 151, 159, 163),
        maxHr: Int = 187,
        userPrompt: String = "",
        todayDateStr: String = "",
    ): GeminiChatResult {
        val fallbackNotice = "\n\n⚠️ *Die Kalender-Daten konnten leider nicht vollständig verarbeitet werden – bitte frag kurz z. B. wochenweise nach, dann trage ich alle Einheiten ein.*"

        // 1. Look for closed ```json ... ``` or ``` ... ``` containing code block
        val codeFenceRegex = Regex("```(?:json)?\\s*([\\s\\S]*?)\\s*```", RegexOption.IGNORE_CASE)
        for (match in codeFenceRegex.findAll(rawText)) {
            val blockContent = match.groupValues[1].trim()
            if (blockContent.startsWith("{") && hasCoachCalendarActionKeys(blockContent)) {
                var (workouts, restDays, moves) = parseCoachActions(blockContent, floors, maxHr, userPrompt, todayDateStr)
                if (workouts.isEmpty() && restDays.isEmpty() && moves.isEmpty()) {
                    val repaired = repairTruncatedJson(blockContent)
                    val retry = parseCoachActions(repaired, floors, maxHr, userPrompt, todayDateStr)
                    workouts = retry.first; restDays = retry.second; moves = retry.third
                }
                val cleanText = rawText.removeRange(match.range).trim()
                return if (workouts.isNotEmpty() || restDays.isNotEmpty() || moves.isNotEmpty()) {
                    GeminiChatResult(
                        displayText = cleanText,
                        structuredWorkouts = workouts,
                        restDaysToSet = restDays,
                        workoutMoves = moves,
                    )
                } else {
                    GeminiChatResult(displayText = cleanText + fallbackNotice, structuredWorkouts = emptyList())
                }
            }
        }

        // 2. Look for unclosed code fence (e.g. if output token limit cut off the JSON)
        val unclosedFenceRegex = Regex("```(?:json)?\\s*(\\{[\\s\\S]*)", RegexOption.IGNORE_CASE)
        val unclosedMatch = unclosedFenceRegex.find(rawText)
        if (unclosedMatch != null) {
            val candidate = unclosedMatch.groupValues[1].trim()
            if (hasCoachCalendarActionKeys(candidate)) {
                val repaired = repairTruncatedJson(candidate)
                val (workouts, restDays, moves) = parseCoachActions(repaired, floors, maxHr, userPrompt, todayDateStr)
                val cleanText = rawText.removeRange(unclosedMatch.range).trim()
                return if (workouts.isNotEmpty() || restDays.isNotEmpty() || moves.isNotEmpty()) {
                    GeminiChatResult(
                        displayText = cleanText,
                        structuredWorkouts = workouts,
                        restDaysToSet = restDays,
                        workoutMoves = moves,
                    )
                } else {
                    GeminiChatResult(displayText = cleanText + fallbackNotice, structuredWorkouts = emptyList())
                }
            }
        }

        // 3. Also check if text has raw {"workouts": ...}, {"restDays": ...}, {"moves": ...} or {"workout": ...} without code fences
        val firstBrace = rawText.indexOf('{')
        val lastBrace = rawText.lastIndexOf('}')
        if (firstBrace != -1 && lastBrace > firstBrace) {
            val candidate = rawText.substring(firstBrace, lastBrace + 1).trim()
            if (hasCoachCalendarActionKeys(candidate) && (candidate.contains("\"workouts\"") || candidate.contains("\"workout\"") || candidate.contains("\"title\"") || candidate.contains("\"restDays\"") || candidate.contains("\"moves\""))) {
                var (workouts, restDays, moves) = parseCoachActions(candidate, floors, maxHr, userPrompt, todayDateStr)
                if (workouts.isEmpty() && restDays.isEmpty() && moves.isEmpty()) {
                    val repaired = repairTruncatedJson(candidate)
                    val retry = parseCoachActions(repaired, floors, maxHr, userPrompt, todayDateStr)
                    workouts = retry.first; restDays = retry.second; moves = retry.third
                }
                if (workouts.isNotEmpty() || restDays.isNotEmpty() || moves.isNotEmpty()) {
                    val cleanText = (rawText.substring(0, firstBrace) + rawText.substring(lastBrace + 1)).trim()
                    return GeminiChatResult(
                        displayText = cleanText,
                        structuredWorkouts = workouts,
                        restDaysToSet = restDays,
                        workoutMoves = moves,
                    )
                }
            }
        }

        return GeminiChatResult(displayText = rawText, structuredWorkouts = emptyList())
    }

    private fun repairTruncatedJson(raw: String): String {
        val cleaned = raw.trim().replace(Regex(",\\s*([}\\]])"), "$1")
        // First scan to see if JSON is already balanced and track last valid close brace/bracket outside strings
        var inString = false
        var escaped = false
        val stack = ArrayDeque<Char>()
        var lastValidCloseIdx = -1

        for (i in cleaned.indices) {
            val ch = cleaned[i]
            if (escaped) {
                escaped = false
                continue
            }
            if (inString) {
                when (ch) {
                    '\\' -> escaped = true
                    '"' -> inString = false
                }
                continue
            }
            when (ch) {
                '"' -> inString = true
                '{', '[' -> stack.addLast(ch)
                '}' -> {
                    if (stack.isNotEmpty() && stack.last() == '{') {
                        stack.removeLast()
                        lastValidCloseIdx = i
                    }
                }
                ']' -> {
                    if (stack.isNotEmpty() && stack.last() == '[') {
                        stack.removeLast()
                        lastValidCloseIdx = i
                    }
                }
            }
        }

        if (!inString && stack.isEmpty()) {
            return cleaned
        }

        var trimmed = if (lastValidCloseIdx >= 0) {
            cleaned.substring(0, lastValidCloseIdx + 1)
        } else {
            cleaned
        }
        trimmed = trimmed.trim().replace(Regex(",\\s*$"), "")

        // Recompute exact LIFO stack on the trimmed prefix (outside strings)
        inString = false
        escaped = false
        val remaining = ArrayDeque<Char>()
        for (ch in trimmed) {
            if (escaped) {
                escaped = false
                continue
            }
            if (inString) {
                when (ch) {
                    '\\' -> escaped = true
                    '"' -> inString = false
                }
                continue
            }
            when (ch) {
                '"' -> inString = true
                '{', '[' -> remaining.addLast(ch)
                '}' -> if (remaining.isNotEmpty() && remaining.last() == '{') remaining.removeLast()
                ']' -> if (remaining.isNotEmpty() && remaining.last() == '[') remaining.removeLast()
            }
        }

        val sb = StringBuilder(trimmed)
        while (remaining.isNotEmpty()) {
            val opener = remaining.removeLast()
            sb.append(if (opener == '{') '}' else ']')
        }
        return sb.toString().replace(Regex(",\\s*([}\\]])"), "$1")
    }

    private fun parseStructuredWorkouts(
        rawJson: String,
        floors: List<Int> = listOf(111, 133, 151, 159, 163),
        maxHr: Int = 187,
        userPrompt: String = "",
        todayDateStr: String = "",
    ): List<StructuredWorkout> {
        return try {
            val parsedRoot = json.parseToJsonElement(rawJson).jsonObject
            val workoutsArr = parsedRoot["workouts"]?.jsonArray
            val isMulti = workoutsArr != null && workoutsArr.size > 1
            val targetObjects: List<JsonObject> = when {
                workoutsArr != null -> workoutsArr.mapNotNull { runCatching { it.jsonObject }.getOrNull() }
                parsedRoot["workout"] != null -> listOfNotNull(runCatching { parsedRoot["workout"]!!.jsonObject }.getOrNull())
                else -> listOf(parsedRoot)
            }

            val baseToday = if (todayDateStr.isNotBlank()) {
                runCatching { LocalDate.parse(todayDateStr) }.getOrDefault(LocalDate.now())
            } else {
                LocalDate.now()
            }
            val nowStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
            val usedDates = mutableSetOf<String>()

            targetObjects.mapIndexedNotNull { wIdx, wJson ->
                runCatching {
                val title = wJson["title"]?.jsonPrimitive?.content ?: "Gemini Coach Workout"
                val sportType = wJson["sportType"]?.jsonPrimitive?.content ?: "RUNNING"
                val focusCategory = (wJson["focusCategory"]?.jsonPrimitive?.content ?: "Gemini Training").take(25)
                val coachReasoning = wJson["coachReasoning"]?.jsonPrimitive?.content ?: "Individuell generiert."
                val trainingLoad = wJson["estimatedTrainingLoad"]?.jsonPrimitive?.content?.toIntOrNull() ?: 45
                val durationMin = wJson["estimatedDurationMinutes"]?.jsonPrimitive?.content?.toIntOrNull() ?: 30

                val stepsJson = wJson["steps"]?.jsonArray ?: JsonArray(emptyList())
                if (stepsJson.isEmpty()) return@runCatching null

                val steps = stepsJson.mapIndexedNotNull { idx, sElement ->
                    runCatching {
                        val sObj = sElement.jsonObject
                        val targetZone = sObj["targetHrZone"]?.jsonPrimitive?.content?.toIntOrNull() ?: 2
                        val (zMin, zMax) = getGarminHrZoneRange(targetZone, floors, maxHr)
                        val rawPhase = (sObj["phase"]?.jsonPrimitive?.content ?: if (idx == 0) "WARMUP" else if (idx == stepsJson.size - 1) "COOLDOWN" else "INTERVAL").uppercase()
                        val normPhase = when (rawPhase) {
                            "WORK", "ACTIVE" -> "INTERVAL"
                            else -> rawPhase
                        }
                        WorkoutStep(
                            stepOrder = sObj["stepOrder"]?.jsonPrimitive?.content?.toIntOrNull() ?: (idx + 1),
                            phase = normPhase,
                            title = sObj["title"]?.jsonPrimitive?.content ?: "Schritt ${idx + 1}",
                            durationSeconds = sObj["durationSeconds"]?.jsonPrimitive?.content?.toIntOrNull() ?: 300,
                            targetHrZone = targetZone,
                            targetHrBpmMin = zMin,
                            targetHrBpmMax = zMax,
                            targetPaceOrPower = sObj["targetPaceOrPower"]?.jsonPrimitive?.content ?: "Pace nach Plan",
                            notes = sObj["notes"]?.jsonPrimitive?.content ?: "",
                            waitForLapPress = sObj["waitForLapPress"]?.jsonPrimitive?.content?.equals("true", ignoreCase = true) == true,
                        )
                    }.getOrNull()
                }
                if (steps.isEmpty()) return@runCatching null

                val parsedTargetDate = wJson["targetDate"]?.jsonPrimitive?.content
                    ?.takeIf { it.isNotBlank() && runCatching { LocalDate.parse(it) }.isSuccess }
                val lowerPrompt = userPrompt.lowercase()
                val resolvedTargetDate = when {
                    parsedTargetDate != null -> parsedTargetDate
                    isMulti -> {
                        var candidateOffset = wIdx + 1
                        while (usedDates.contains(baseToday.plusDays(candidateOffset.toLong()).toString())) {
                            candidateOffset++
                        }
                        baseToday.plusDays(candidateOffset.toLong()).toString()
                    }
                    "morgen" in lowerPrompt || "tomorrow" in lowerPrompt -> baseToday.plusDays(1).toString()
                    "übermorgen" in lowerPrompt -> baseToday.plusDays(2).toString()
                    "woche" in lowerPrompt -> baseToday.plusDays(1).toString()
                    else -> baseToday.toString()
                }
                usedDates.add(resolvedTargetDate)

                StructuredWorkout(
                    id = "gemini-${UUID.randomUUID().toString().take(8)}",
                    createdAt = nowStr,
                    targetDate = resolvedTargetDate,
                    title = title,
                    sportType = sportType,
                    focusCategory = focusCategory,
                    readinessAssessment = "Generiert via AI Coach Chat",
                    coachReasoning = coachReasoning,
                    estimatedTrainingLoad = trainingLoad,
                    estimatedDurationMinutes = durationMin,
                    targetWatchModel = "Garmin-Uhr",
                    steps = steps,
                    syncedToWatch = false,
                ).alignWithGarminHrZones(floors, maxHr)
                }.getOrNull()
            }
        } catch (e: Exception) {
            android.util.Log.e("GeminiCoach", "Error parsing workout JSON: ${e.message}", e)
            emptyList()
        }
    }

    private fun parseModelReply(rawJson: String): String {
        return try {
            val root = json.parseToJsonElement(rawJson).jsonObject
            val candidates = root["candidates"]?.jsonArray
            val firstCandidate = candidates?.firstOrNull()?.jsonObject
            val content = firstCandidate?.get("content")?.jsonObject
            val parts = content?.get("parts")?.jsonArray
            val textPart = parts?.firstOrNull()?.jsonObject?.get("text")?.jsonPrimitive?.content
            textPart ?: "Keine Textantwort von Gemini erhalten."
        } catch (e: Exception) {
            "Antwort konnte nicht interpretiert werden: ${e.localizedMessage}"
        }
    }

    private fun parseErrorMessage(rawJson: String): String {
        return try {
            val root = json.parseToJsonElement(rawJson).jsonObject
            val error = root["error"]?.jsonObject
            val msg = error?.get("message")?.jsonPrimitive?.content
            msg ?: rawJson
        } catch (e: Exception) {
            rawJson
        }
    }

    suspend fun generateDailyBriefingWithGemini(
        apiKey: String,
        model: String = "gemini-3.5-flash-lite",
        targetDay: DailyHealthSummary,
        isHistoryDay: Boolean,
        history: List<DailyHealthSummary>,
        activities: List<GarminActivity>,
        plannedWorkoutForDay: PlannedWorkout?,
        activeSuggestion: StructuredWorkout?,
        userConstraintNote: String = "",
        thresholdOverrideSecKm: Int = 0,
        strictPaceComparisons: List<WorkoutPaceComparison> = emptyList(),
        paceRecommendation: PaceAdaptationRecommendation? = null,
    ): Result<AiDailyBriefing> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException("Kein Gemini API-Key hinterlegt.")
            )
        }

        val primaryModel = if (model.isNotBlank()) model else "gemini-3.5-flash-lite"
        val prompt = buildDailyBriefingPrompt(
            targetDay = targetDay,
            isHistoryDay = isHistoryDay,
            history = history,
            activities = activities,
            plannedWorkoutForDay = plannedWorkoutForDay,
            activeSuggestion = activeSuggestion,
            userConstraintNote = userConstraintNote,
            thresholdOverrideSecKm = thresholdOverrideSecKm,
            strictPaceComparisons = strictPaceComparisons,
            paceRecommendation = paceRecommendation,
        )

        val firstAttempt = executeDailyBriefingCall(apiKey, primaryModel, prompt, targetDay.date)
        if (firstAttempt.isSuccess) {
            return@withContext firstAttempt
        }

        if (primaryModel != "gemini-3.5-flash-lite") {
            val fallbackAttempt = executeDailyBriefingCall(apiKey, "gemini-3.5-flash-lite", prompt, targetDay.date)
            if (fallbackAttempt.isSuccess) {
                return@withContext fallbackAttempt
            }
        }

        firstAttempt
    }

    private fun executeDailyBriefingCall(
        apiKey: String,
        model: String,
        prompt: String,
        targetDate: String,
    ): Result<AiDailyBriefing> {
        return try {
            val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey"
            val url = URL(endpoint)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15000
                readTimeout = 30000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
            }

            val requestBody = buildJsonObject {
                put("contents", buildJsonArray {
                    add(buildJsonObject {
                        put("parts", buildJsonArray {
                            add(buildJsonObject { put("text", JsonPrimitive(prompt)) })
                        })
                    })
                })
                put("generationConfig", buildJsonObject {
                    put("responseMimeType", JsonPrimitive("application/json"))
                    put("temperature", JsonPrimitive(0.55))
                    put("maxOutputTokens", JsonPrimitive(500))
                })
            }

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { os ->
                os.write(requestBody.toString())
                os.flush()
            }

            val responseCode = conn.responseCode
            val responseStream = if (responseCode in 200..299) conn.inputStream else conn.errorStream
            val responseText = BufferedReader(InputStreamReader(responseStream, Charsets.UTF_8)).use { it.readText() }

            if (responseCode !in 200..299) {
                return Result.failure(Exception("Gemini HTTP $responseCode: ${parseErrorMessage(responseText)}"))
            }

            val rawContent = parseModelReply(responseText).trim()
            val cleanedJson = rawContent
                .replace(Regex("^```(?:json)?\\s*", RegexOption.IGNORE_CASE), "")
                .replace(Regex("\\s*```$"), "")
                .trim()
            val obj = json.parseToJsonElement(cleanedJson).jsonObject
            val headline = obj["headline"]?.jsonPrimitive?.content?.trim().orEmpty()
            val summary = obj["summary"]?.jsonPrimitive?.content?.trim().orEmpty()
            val actionTip = obj["actionTip"]?.jsonPrimitive?.content?.trim().orEmpty()

            if (headline.isBlank() && summary.isBlank()) {
                return Result.failure(Exception("Leere Gemini-Antwort erhalten."))
            }

            val generatedAtStr = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")) + " Uhr"
            Result.success(
                AiDailyBriefing(
                    date = targetDate,
                    headline = headline.ifBlank { "Tagesanalyse" },
                    summary = summary,
                    actionTip = actionTip,
                    generatedAt = generatedAtStr,
                    modelUsed = model,
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun buildDailyBriefingPrompt(
        targetDay: DailyHealthSummary,
        isHistoryDay: Boolean,
        history: List<DailyHealthSummary>,
        activities: List<GarminActivity>,
        plannedWorkoutForDay: PlannedWorkout?,
        activeSuggestion: StructuredWorkout?,
        userConstraintNote: String,
        thresholdOverrideSecKm: Int = 0,
        strictPaceComparisons: List<WorkoutPaceComparison> = emptyList(),
        paceRecommendation: PaceAdaptationRecommendation? = null,
    ): String {
        val window7 = history
            .filter { it.date <= targetDay.date }
            .sortedByDescending { it.date }
            .take(7)

        val validSleepDays = window7.filter { it.sleepDurationMinutes > 0 }
        val avgSleepMin = if (validSleepDays.isNotEmpty()) validSleepDays.map { it.sleepDurationMinutes }.average() else 0.0
        val sleepDeltaMin = if (avgSleepMin > 0 && targetDay.sleepDurationMinutes > 0) (targetDay.sleepDurationMinutes - avgSleepMin).toInt() else 0
        val validSleepScores = window7.filter { it.sleepScore > 0 }
        val avgSleepScore7 = if (validSleepScores.isNotEmpty()) validSleepScores.map { it.sleepScore }.average().toInt() else 0

        val validRhrDays = window7.filter { it.restingHeartRate > 0 }
        val avgRhr7 = if (validRhrDays.isNotEmpty()) validRhrDays.map { it.restingHeartRate }.average() else 0.0
        val rhrDelta = if (avgRhr7 > 0 && targetDay.restingHeartRate > 0) (targetDay.restingHeartRate - avgRhr7).toInt() else 0

        val validStressDays = window7.filter { it.stressAvg > 0 }
        val avgStress7 = if (validStressDays.isNotEmpty()) validStressDays.map { it.stressAvg }.average().toInt() else 0

        val targetLocalDate = runCatching { LocalDate.parse(targetDay.date) }.getOrElse { LocalDate.now() }
        val recentActs = activities
            .filter { it.date <= targetDay.date }
            .sortedByDescending { it.date }
            .take(5)
            .joinToString("\n") { act ->
                formatActivityForCoachPrompt(act, targetLocalDate)
            }.ifBlank { "- Keine Aktivitäten in der Historie vorhanden." }

        val nowTime = LocalTime.now()
        val timeContext = if (isHistoryDay) {
            "Historischer Rückblick auf den ${targetDay.date} (bewerte diesen vergangenen Tag analytisch)."
        } else {
            val part = when (nowTime.hour) {
                in 5..11 -> "Vormittag / Morgen (gib ein vorausschauendes Briefing für den Tag)"
                in 12..17 -> "Mittag / Nachmittag (bewerte die Tagesform & Restplanung)"
                else -> "Abend (bewerte Belastung, Erholungsbilanz & Schlafvorbereitung)"
            }
            "Heute (${targetDay.date}), Uhrzeit ${nowTime.format(DateTimeFormatter.ofPattern("HH:mm"))} Uhr – $part."
        }

        val todayActs = activities.filter { it.date == targetDay.date }
        val plannedAlreadyDone = plannedWorkoutForDay != null && (
            plannedWorkoutForDay.isCompleted ||
                todayActs.any { it.matchesPlannedSport(plannedWorkoutForDay.workout.sportType) }
        )
        val plannedStr = when {
            plannedAlreadyDone -> "Heutiges Training bereits absolviert (${plannedWorkoutForDay.workout.title}) – KEIN weiteres Training für heute geplant."
            plannedWorkoutForDay == null && todayActs.isNotEmpty() -> "Heutiges Training bereits absolviert (${todayActs.first().name}) – KEIN weiteres Training für heute geplant."
            else -> {
                val plannedWorkout = plannedWorkoutForDay?.workout ?: activeSuggestion
                plannedWorkout?.let {
                    "${it.title} (${it.estimatedDurationMinutes} Min., Fokus: ${it.focusCategory}, geschätzter Load: ${it.estimatedTrainingLoad})"
                } ?: "Kein konkretes Workout geplant."
            }
        }

        val constraintStr = if (userConstraintNote.isNotBlank()) {
            userConstraintNote.trim()
        } else {
            "Keine besonderen Einschränkungen hinterlegt."
        }

        val fmtDelta: (Int, String) -> String = { d, unit ->
            if (d > 0) "+$d $unit" else "$d $unit"
        }

        val sleepAvgStr = if (avgSleepMin > 0) "${(avgSleepMin.toInt() / 60)}h ${(avgSleepMin.toInt() % 60)}m (Δ ${fmtDelta(sleepDeltaMin, "Min.")})" else "k.A."
        val sleepScoreAvgStr = if (avgSleepScore7 > 0) "$avgSleepScore7/100" else "k.A."
        val rhrAvgStr = if (avgRhr7 > 0) "${String.format(Locale.US, "%.0f", avgRhr7)} bpm (Δ ${fmtDelta(rhrDelta, "bpm")})" else "k.A."

            val paceZones = calculateDynamicPaceZones(targetDay, activities, thresholdOverrideSecKm = thresholdOverrideSecKm)
            val adherenceBriefingNote = if (paceRecommendation != null) {
                "\n            SOLL-IST-PACE-EMPFEHLUNG: ${paceRecommendation.headline} (${paceRecommendation.rationale})"
            } else if (strictPaceComparisons.isNotEmpty()) {
                val latestComp = strictPaceComparisons.first()
                "\n            LETZTER STRENGER SOLL-IST-ABGLEICH: ${latestComp.date} ${latestComp.plannedTitle} Soll ${latestComp.formatSecPace(latestComp.plannedPaceSecKm)} vs. GAP ${latestComp.formatSecPace(latestComp.actualGapPaceSecKm)} (${latestComp.verdict.name})"
            } else ""
        return """
            Du bist ein direkter, scharfsinniger Sportwissenschaftler und Laufcoach für einen Garmin-Athleten.
            Deine Aufgabe: Erstelle ein knackiges, echtes KI-Briefing im JSON-Format für das Dashboard.$adherenceBriefingNote

            ZEITKONTEXT:
            $timeContext

            STILLE HINTERGRUND-EINSCHRÄNKUNG (NUR INTERN BERÜCKSICHTIGEN, NICHT ERWÄHNEN):
            "$constraintStr"

            TAGESWERTE (${targetDay.date}) VS. 7-TAGE-TREND:
            - Training Readiness (Modell-Schätzung): ${targetDay.trainingReadinessScore}/100 (${targetDay.readinessLabel})
              (Sub-Faktoren-Scores 0–100, höher = besser: Schlaf ${targetDay.readinessSleepFactorPct}/100, Erholung ${targetDay.readinessRecoveryFactorPct}/100, HRV ${targetDay.readinessHrvFactorPct}/100, Akute-Last-Score ${targetDay.readinessAcuteLoadFactorPct}/100 (kein Auslastungs-%!), Schlaf-Historie ${targetDay.readinessSleepHistoryFactorPct}/100, Stress-Historie ${targetDay.readinessStressHistoryFactorPct}/100)
            - Schlaf letzte Nacht: ${targetDay.sleepDurationMinutes / 60}h ${targetDay.sleepDurationMinutes % 60}m (Score ${targetDay.sleepScore}/100, Tiefschlaf ${targetDay.deepSleepMinutes} Min., REM ${targetDay.remSleepMinutes} Min., Sleep-Need nächste Nacht: ${targetDay.nextSleepNeedMinutes / 60}h ${targetDay.nextSleepNeedMinutes % 60}m) | 7-Tage-Schnitt: $sleepAvgStr (Score-Ø: $sleepScoreAvgStr)
            - HRV-Status (7-Tage-Ø, maßgeblich): ${targetDay.hrvWeeklyAvg} ms (${targetDay.hrvStatus}, Korridor ${targetDay.hrvBaselineBalancedLow}–${targetDay.hrvBaselineBalancedUpper} ms) | Einzelwert letzte Nacht: ${targetDay.hrvNightlyAvg} ms
            - Ruhepuls: ${targetDay.restingHeartRate} bpm | 7-Tage-Schnitt: $rhrAvgStr
            - Body Battery: aktuell ${targetDay.bodyBatteryCurrent}/100 (Aufwachen ${targetDay.bodyBatteryAtWake}, High ${targetDay.bodyBatteryHigh})
            - Stress-Ø: ${targetDay.stressAvg}/100 (${targetDay.formattedStressQualifier}) | 7-Tage-Schnitt: ${if (avgStress7 > 0) "$avgStress7/100" else "k.A."}
            - Geschätzte Rest-Erholungszeit: ${targetDay.estimatedRecoveryHours} h
            - Akute vs. Chronische Last (ACWR): ${String.format(Locale.US, "%.2f", targetDay.loadRatio)} (Akut: ${targetDay.acuteLoad}, Chronisch: ${targetDay.chronicLoad})
            - Dynamische Schwellenpace (${paceZones.sampleRunCount} Läufe / ${paceZones.windowDays}T): ${paceZones.thresholdPaceFormatted()} (Z1 ${paceZones.rangeForZone(1)}, Z2 ${paceZones.rangeForZone(2)}, Z4 ${paceZones.rangeForZone(4)})
            - 4-Wochen-Belastungsfokus: Niedrig Aerob ${targetDay.loadFocusLowAerobic} (${targetDay.loadFocusLowTargetMin}–${targetDay.loadFocusLowTargetMax}), Hoch Aerob ${targetDay.loadFocusHighAerobic} (${targetDay.loadFocusHighTargetMin}–${targetDay.loadFocusHighTargetMax}), Anaerob ${targetDay.loadFocusAnaerobic} (${targetDay.loadFocusAnaerobicTargetMin}–${targetDay.loadFocusAnaerobicTargetMax}) -> Status: ${targetDay.loadFocusStatusHeadline}

            LETZTE AKTIVITÄTEN (bis ${targetDay.date}):
            $recentActs

            GEPLANTES / VORGESCHLAGENES WORKOUT FÜR HEUTE:
            $plannedStr

            STRIKTE QUALITÄTS-, SICHERHEITS- & ANTI-FLOSKEL-REGELN:
            1. KEINE generischen oder steifen Phrasen! Verboten sind Floskeln wie:
               - "Guten Tag" / "Guten Nachmittag"
               - "hat dein Körper eine gute Grundlage geschaffen"
               - "ideal für dein geplantes Training"
               - "gehe es entspannt an"
               - "solide Basis für heute"
               - "Starke Regeneration in der letzten Nacht"
            2. SICHERHEITSREGEL: Wenn Training Readiness < 55, Erholungszeit >= 24 h, HRV-Status LOW/POOR oder ACWR > 1.5 ist, empfiehl NIEMALS Zone-4/5-Intervalle – rate zu Regeneration, lockerer Zone 1/2 oder Ruhetag. Wenn HRV UNBALANCED ist, Readiness aber hoch (>= 68) und Erholungszeit 0 h ist, sind lockere bis moderate aerobe Einheiten (Zone 2) sinnvoll, solange die HRV beobachtet wird.
            3. Wiederhole NICHT einfach die Rohwerte, die der Nutzer schon in den Kacheln darüber sieht (Schritte, Body Battery, Puls, Stress). Verknüpfe stattdessen **Ursachen, Abweichungen und Zusammenhänge** (z.B. Vergleich zum 7-Tage-Schnitt, Tage seit dem letzten Lauf, konkreter Belastungsfokus-Engpass, schwächster Readiness-Sub-Faktor oder Schlafarchitektur).
            4. Schreibe IMMER korrekt "HRV" (niemals "HR-Baseline") für die Herzfrequenzvariabilität in ms. Wenn du den HRV-Status nennst, zitiere IMMER den maßgeblichen 7-Tage-Ø (${targetDay.hrvWeeklyAvg} ms, ${targetDay.hrvStatus}) — verwechsle ihn NIEMALS mit dem Einzelwert der letzten Nacht (${targetDay.hrvNightlyAvg} ms).
            5. STILLE BERÜCKSICHTIGUNG VON VORGABEN/VERLETZUNGEN (z. B. Bandscheibenvorfall, Rücken): Beziehe sie stillschweigend in deine Intensitäts- und Belastungsempfehlung ein, aber ERWÄHNE sie NIEMALS im täglichen Briefing (weder in headline, summary noch actionTip) – der Athlet kennt seine Vorgeschichte und möchte nicht jeden Tag daran erinnert werden.
            6. GELÄNDE-, HÖHENMETER- & WETTER-REGEL: Bewerte Lauf-Pace bei relevanten Höhenmetern (>15 hm/km) oder vorhandenem **Open-Meteo-Wetter** (<3 °C, >22 °C, Wind >25 km/h) IMMER anhand von **GAP (steigungsbereinigter Pace) + Herzfrequenz + Höhenmeter + Open-Meteo-Außentemperatur**! Bezeichne eine langsamere Roh-Pace bergauf oder bei echtem Wetter-Einfluss NIEMALS pauschal als „Tempolauf-Defizit“.
            7. Schreibe prägnant, menschlich, auf Deutsch, wie ein smarter Coach (ohne übertriebenes Lob):
               - "headline": maximal 7 Wörter, aussagekräftig und spezifisch (keine Klammern mit Stundenanzahl).
               - "summary": maximal 2–3 kurze, gehaltvolle Sätze mit echtem Erkenntniswert aus den Trends.
               - "actionTip": genau 1 konkrete, umsetzbare Empfehlung für heute (z.B. Trainingsintensität, Dauer, Fokusbereich oder Erholungsmaßnahme).

            Antworte AUSSCHLIESSLICH mit validem JSON:
            {
              "headline": "string",
              "summary": "string",
              "actionTip": "string"
            }
        """.trimIndent()
    }
}

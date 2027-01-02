package com.example.garminpulse.data

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class IntervalsIcuClient {

    suspend fun pushWorkoutToIntervals(
        athleteId: String,
        apiKey: String,
        workout: StructuredWorkout,
        guidanceMode: TargetGuidanceMode = TargetGuidanceMode.HEART_RATE,
        cyclingGuidanceMode: CyclingGuidanceMode = CyclingGuidanceMode.HEART_RATE,
        ftpWatts: Int = 220,
        date: String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE),
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanAthleteId = athleteId.trim()
            val cleanKey = apiKey.trim()
            require(cleanAthleteId.isNotEmpty() && cleanKey.isNotEmpty()) {
                "Bitte Intervals.icu Athleten-ID und API-Key in den Einstellungen eintragen."
            }
            val url = URL("https://intervals.icu/api/v1/athlete/$cleanAthleteId/events")

            val workoutDescription = buildIntervalsWorkoutDsl(workout, guidanceMode, cyclingGuidanceMode, ftpWatts)

            val jsonBody = JSONObject().apply {
                put("category", "WORKOUT")
                put("start_date_local", "${date}T08:00:00")
                put("type", when (workout.sportType) {
                    "CYCLING" -> "Ride"
                    "STRENGTH_TRAINING" -> "WeightTraining"
                    else -> "Run"
                })
                put("name", workout.title)
                put("description", workoutDescription)
                put("moving_time", workout.steps.sumOf { it.durationSeconds })
            }.toString()

            val authString = "API_KEY:$cleanKey"
            val basicAuth = "Basic " + Base64.encodeToString(authString.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)

            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 15_000
                setRequestProperty("Authorization", basicAuth)
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
                doOutput = true
            }

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(jsonBody) }

            val code = conn.responseCode
            val responseText = readResponseBody(conn, code)

            val isCyclingPower = workout.sportType.uppercase().let { it.contains("CYCL") || it.contains("BIKE") || it.contains("RIDE") } &&
                cyclingGuidanceMode == CyclingGuidanceMode.POWER
            if (code in 200..299) {
                if (isCyclingPower) {
                    "✅ Workout „${workout.title}“ an Intervals.icu gesendet! Garmin Connect & MyWhoosh synchronisieren es automatisch."
                } else {
                    "✅ Workout „${workout.title}“ an Intervals.icu gesendet! Garmin Connect & deine Uhr synchronisieren es automatisch."
                }
            } else {
                throw IllegalStateException("Intervals.icu HTTP $code: $responseText")
            }
        }
    }

    private fun cyclingFtpTargetDsl(step: WorkoutStep): String = when (step.phase.uppercase()) {
        "WARMUP" -> "ramp 50-65%"
        "COOLDOWN" -> "ramp 60-45%"
        "RECOVERY" -> "55%"
        else -> {
            if ("sweet" in "${step.title} ${step.notes}".lowercase()) {
                "88%"
            } else {
                when (step.targetHrZone.coerceIn(1, 5)) {
                    1 -> "55%"
                    2 -> "68%"
                    3 -> "82%"
                    4 -> "96%"
                    else -> "112%"
                }
            }
        }
    }

    private fun extractCadenceDsl(step: WorkoutStep): String? {
        val text = "${step.targetPaceOrPower} ${step.notes}"
        val match = Regex("""(\d{2,3})\s*(?:[-–]\s*(\d{2,3}))?\s*rpm""", RegexOption.IGNORE_CASE).find(text) ?: return null
        val lo = match.groupValues[1].toIntOrNull() ?: return null
        if (lo !in 50..130) return null
        val hiRaw = match.groupValues[2].toIntOrNull()
        return if (hiRaw != null && hiRaw in 50..130 && hiRaw != lo) {
            "${minOf(lo, hiRaw)}-${maxOf(lo, hiRaw)}rpm"
        } else {
            "${lo}rpm"
        }
    }

    private fun cleanCyclingHeader(step: WorkoutStep): String = when (step.phase.uppercase()) {
        "WARMUP" -> "Warmup"
        "COOLDOWN" -> "Cooldown"
        "RECOVERY" -> "Erholung"
        else -> step.title
            .replace(Regex("""\s*\d+\s*/\s*\d+"""), "")
            .replace(Regex("""\d+"""), "")
            .replace(Regex("""\s{2,}"""), " ")
            .trim()
            .ifBlank { "Intervall" }
    }

    private fun buildIntervalsWorkoutDsl(
        workout: StructuredWorkout,
        guidanceMode: TargetGuidanceMode,
        cyclingGuidanceMode: CyclingGuidanceMode,
        ftpWatts: Int,
    ): String {
        val sb = StringBuilder()
        if (workout.coachReasoning.isNotBlank()) {
            sb.append(workout.coachReasoning.trim()).append("\n\n")
        }

        val isStrength = workout.sportType.uppercase().contains("STRENGTH")
        val isRunning = workout.sportType.uppercase().contains("RUN")
        val isCycling = workout.sportType.uppercase().let { it.contains("CYCL") || it.contains("BIKE") || it.contains("RIDE") }

        for (step in workout.steps) {
            val durationStr = if (step.durationSeconds >= 60 && step.durationSeconds % 60 == 0) {
                "${step.durationSeconds / 60}m"
            } else if (step.durationSeconds >= 60) {
                "${step.durationSeconds / 60}m ${step.durationSeconds % 60}s"
            } else {
                "${step.durationSeconds}s"
            }

            if (isCycling && cyclingGuidanceMode == CyclingGuidanceMode.POWER) {
                sb.append(cleanCyclingHeader(step)).append("\n")
                val ftpTarget = cyclingFtpTargetDsl(step)
                val cadenceTag = extractCadenceDsl(step)?.let { " $it" }.orEmpty()
                sb.append("- $durationStr $ftpTarget$cadenceTag\n\n")
                continue
            }

            val stepName = when (step.phase) {
                "WARMUP" -> "Warmup"
                "COOLDOWN" -> "Cooldown"
                "INTERVAL" -> "Intervall"
                "RECOVERY" -> "Erholung / Trab"
                else -> step.title
            }
            sb.append(stepName).append("\n")

            if (isStrength) {
                val repInfo = if (step.targetPaceOrPower.isNotBlank()) " (${step.targetPaceOrPower})" else ""
                val noteStr = if (step.notes.isNotBlank()) " - ${step.notes}" else ""
                sb.append("- $durationStr ${step.title}$repInfo$noteStr\n\n")
                continue
            }

            val targetStr = when {
                isRunning && guidanceMode == TargetGuidanceMode.PACE && step.targetPaceOrPower.isNotBlank() -> {
                    val cleanPace = step.targetPaceOrPower.replace("/km", "").trim()
                    if (cleanPace.contains(":")) "$cleanPace/km" else "Z${step.targetHrZone} HR ${step.targetHrBpmMin}-${step.targetHrBpmMax}bpm"
                }
                else -> "Z${step.targetHrZone} HR ${step.targetHrBpmMin}-${step.targetHrBpmMax}bpm"
            }

            if (step.waitForLapPress) {
                val promptPrefix = step.title.replace("-", " ").trim()
                sb.append("- $promptPrefix $durationStr $targetStr press lap\n\n")
            } else {
                val noteStr = if (step.notes.isNotBlank()) " - ${step.notes}" else ""
                sb.append("- $durationStr $targetStr$noteStr\n\n")
            }
        }

        return sb.toString().trim()
    }

    private fun readResponseBody(conn: HttpURLConnection, code: Int): String {
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream ?: return ""
        return BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
    }
}

package com.example.garminpulse.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

data class OpenMeteoWeather(
    val tempC: Float,
    val apparentTempC: Float?,
    val windKmh: Float?,
    val precipitationMm: Float?,
    val weatherCode: Int?,
)

/**
 * Fetches real ambient outdoor weather via Open-Meteo (free, no API key required)
 * using the activity's start GPS coordinates and local start time.
 */
class OpenMeteoWeatherClient {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun fetchActivityWeather(
        lat: Double,
        lon: Double,
        startTimeLocal: String,
    ): OpenMeteoWeather? = withContext(Dispatchers.IO) {
        if (lat == 0.0 && lon == 0.0) return@withContext null
        if (lat !in -90.0..90.0 || lon !in -180.0..180.0) return@withContext null

        runCatching {
            val dateStr = startTimeLocal.take(10)
            val actDate = LocalDate.parse(dateStr)
            val hour = startTimeLocal
                .substringAfter(" ", "12:00")
                .substringBefore(":")
                .toIntOrNull()
                ?.coerceIn(0, 23) ?: 12

            val daysAgo = ChronoUnit.DAYS.between(actDate, LocalDate.now())
            if (daysAgo < 0) return@runCatching null

            val baseHost = if (daysAgo <= 5) {
                "https://api.open-meteo.com/v1/forecast"
            } else {
                "https://archive-api.open-meteo.com/v1/archive"
            }
            val latStr = String.format(Locale.US, "%.4f", lat)
            val lonStr = String.format(Locale.US, "%.4f", lon)
            val urlStr = "$baseHost?latitude=$latStr&longitude=$lonStr" +
                "&hourly=temperature_2m,apparent_temperature,precipitation,wind_speed_10m,weather_code" +
                "&start_date=$dateStr&end_date=$dateStr&timezone=auto"

            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "GarminPulse-Android/1.1")
            }
            if (conn.responseCode !in 200..299) return@runCatching null
            val body = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
            val hourly = json.parseToJsonElement(body).jsonObject["hourly"]?.jsonObject ?: return@runCatching null

            fun numAt(key: String): Float? {
                val arr = hourly[key]?.jsonArray ?: return null
                if (hour !in 0 until arr.size) return null
                return arr[hour].jsonPrimitive.doubleOrNull?.toFloat()
            }

            fun intAt(key: String): Int? {
                val arr = hourly[key]?.jsonArray ?: return null
                if (hour !in 0 until arr.size) return null
                return arr[hour].jsonPrimitive.intOrNull
                    ?: arr[hour].jsonPrimitive.doubleOrNull?.toInt()
            }

            val temp = numAt("temperature_2m") ?: return@runCatching null
            OpenMeteoWeather(
                tempC = temp,
                apparentTempC = numAt("apparent_temperature"),
                windKmh = numAt("wind_speed_10m"),
                precipitationMm = numAt("precipitation"),
                weatherCode = intAt("weather_code"),
            )
        }.getOrNull()
    }
}

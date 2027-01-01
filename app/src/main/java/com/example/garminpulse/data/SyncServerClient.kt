package com.example.garminpulse.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

class SyncServerClient {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private fun normalizeBaseUrl(rawUrl: String): String =
        rawUrl.trim().trimEnd('/')

    suspend fun pullState(baseUrl: String, token: String): Result<PiSyncPayload> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanUrl = normalizeBaseUrl(baseUrl)
            require(cleanUrl.startsWith("http://") || cleanUrl.startsWith("https://")) {
                "Server-URL muss mit https:// oder http:// beginnen."
            }
            val conn = (URL("$cleanUrl/api/state").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 20_000
                setRequestProperty("Accept", "application/json")
                if (token.isNotBlank()) {
                    setRequestProperty("X-Sync-Token", token.trim())
                }
            }
            val code = conn.responseCode
            val body = readBody(conn, code)
            if (code in 200..299) {
                json.decodeFromString<PiSyncPayload>(body)
            } else {
                throw IllegalStateException("Sync-Server HTTP $code: ${body.take(200)}")
            }
        }
    }

    suspend fun pushState(
        baseUrl: String,
        token: String,
        payload: PiSyncPayload,
    ): Result<PiSyncPayload> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanUrl = normalizeBaseUrl(baseUrl)
            require(cleanUrl.startsWith("http://") || cleanUrl.startsWith("https://")) {
                "Server-URL muss mit https:// oder http:// beginnen."
            }
            val conn = (URL("$cleanUrl/api/state").openConnection() as HttpURLConnection).apply {
                requestMethod = "PUT"
                connectTimeout = 10_000
                readTimeout = 20_000
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
                if (token.isNotBlank()) {
                    setRequestProperty("X-Sync-Token", token.trim())
                }
                doOutput = true
            }
            val serialized = json.encodeToString(payload)
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(serialized) }
            val code = conn.responseCode
            val body = readBody(conn, code)
            if (code in 200..299) {
                json.decodeFromString<PiSyncPayload>(body)
            } else {
                throw IllegalStateException("Sync-Server HTTP $code: ${body.take(200)}")
            }
        }
    }

    suspend fun pushTelemetry(
        baseUrl: String,
        token: String,
        payload: PiSyncPayload,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanUrl = normalizeBaseUrl(baseUrl)
            require(cleanUrl.startsWith("http://") || cleanUrl.startsWith("https://")) {
                "Server-URL muss mit https:// oder http:// beginnen."
            }
            val conn = (URL("$cleanUrl/api/telemetry").openConnection() as HttpURLConnection).apply {
                requestMethod = "PUT"
                connectTimeout = 10_000
                readTimeout = 20_000
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
                if (token.isNotBlank()) {
                    setRequestProperty("X-Sync-Token", token.trim())
                }
                doOutput = true
            }
            val serialized = json.encodeToString(payload)
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(serialized) }
            val code = conn.responseCode
            val body = readBody(conn, code)
            if (code !in 200..299) {
                throw IllegalStateException("Telemetrie-Sync HTTP $code: ${body.take(200)}")
            }
        }
    }

    private fun readBody(conn: HttpURLConnection, code: Int): String {
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream ?: return ""
        return BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
    }
}

package com.example.garminpulse.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class GarminLocalDatabase(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS daily_health (
                date TEXT PRIMARY KEY,
                payload_json TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS activities (
                activity_id INTEGER PRIMARY KEY,
                date TEXT NOT NULL,
                start_time TEXT NOT NULL,
                payload_json TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS workouts (
                id TEXT PRIMARY KEY,
                created_at TEXT NOT NULL,
                payload_json TEXT NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS daily_health")
        db.execSQL("DROP TABLE IF EXISTS activities")
        db.execSQL("DROP TABLE IF EXISTS workouts")
        onCreate(db)
    }

    fun upsertDailyHealthList(items: List<DailyHealthSummary>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            for (item in items) {
                val values = ContentValues().apply {
                    put("date", item.date)
                    put("payload_json", json.encodeToString(item))
                }
                db.insertWithOnConflict("daily_health", null, values, SQLiteDatabase.CONFLICT_REPLACE)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun getAllDailyHealth(): List<DailyHealthSummary> {
        val db = readableDatabase
        val result = mutableListOf<DailyHealthSummary>()
        val cursor = db.rawQuery("SELECT payload_json FROM daily_health ORDER BY date DESC", null)
        cursor.use {
            while (it.moveToNext()) {
                val raw = it.getString(0)
                runCatching { json.decodeFromString<DailyHealthSummary>(raw) }
                    .getOrNull()
                    ?.let { summary -> result.add(summary) }
            }
        }
        return result
    }

    fun upsertActivities(items: List<GarminActivity>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            for (item in items) {
                val values = ContentValues().apply {
                    put("activity_id", item.activityId)
                    put("date", item.date)
                    put("start_time", item.startTimeLocal)
                    put("payload_json", json.encodeToString(item))
                }
                db.insertWithOnConflict("activities", null, values, SQLiteDatabase.CONFLICT_REPLACE)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun getAllActivities(): List<GarminActivity> {
        val db = readableDatabase
        val result = mutableListOf<GarminActivity>()
        val cursor = db.rawQuery("SELECT payload_json FROM activities ORDER BY start_time DESC", null)
        cursor.use {
            while (it.moveToNext()) {
                val raw = it.getString(0)
                runCatching { json.decodeFromString<GarminActivity>(raw) }
                    .getOrNull()
                    ?.let { act -> result.add(act) }
            }
        }
        return result
    }

    fun upsertWorkout(workout: StructuredWorkout) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put("id", workout.id)
            put("created_at", workout.createdAt)
            put("payload_json", json.encodeToString(workout))
        }
        db.insertWithOnConflict("workouts", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun clearWorkoutsAndDemoActivities() {
        val db = writableDatabase
        db.execSQL("DELETE FROM daily_health")
        db.execSQL("DELETE FROM workouts")
        db.execSQL("DELETE FROM activities")
    }

    fun getAllWorkouts(): List<StructuredWorkout> {
        val db = readableDatabase
        val result = mutableListOf<StructuredWorkout>()
        val cursor = db.rawQuery("SELECT payload_json FROM workouts ORDER BY created_at DESC", null)
        cursor.use {
            while (it.moveToNext()) {
                val raw = it.getString(0)
                runCatching { json.decodeFromString<StructuredWorkout>(raw) }
                    .getOrNull()
                    ?.let { w -> result.add(w) }
            }
        }
        return result
    }

    fun getDatabaseStats(): Triple<Int, Int, Int> {
        val db = readableDatabase
        fun count(table: String): Int {
            val c = db.rawQuery("SELECT COUNT(*) FROM $table", null)
            c.use {
                return if (it.moveToFirst()) it.getInt(0) else 0
            }
        }
        return Triple(count("daily_health"), count("activities"), count("workouts"))
    }

    companion object {
        private const val DATABASE_NAME = "garmin_pulse_history.db"
        private const val DATABASE_VERSION = 12
    }
}

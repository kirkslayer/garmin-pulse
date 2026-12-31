package com.example.garminpulse.data

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Encodes a [StructuredWorkout] into a valid binary Garmin ANT+ .FIT Workout file
 * (FILE_TYPE = 5 / WORKOUT) compatible with the Garmin epix Pro (Gen 2) (GARMIN/NewFiles or GARMIN/Workouts).
 */
object FitWorkoutEncoder {

    private val crcTable = intArrayOf(
        0x0000, 0xCC01, 0xD801, 0x1400, 0xF001, 0x3C00, 0x2800, 0xE401,
        0xA001, 0x6C00, 0x7800, 0xB401, 0x5000, 0x9C01, 0x8801, 0x4400
    )

    fun encodeWorkoutToFitBytes(
        workout: StructuredWorkout,
        guidanceMode: TargetGuidanceMode = TargetGuidanceMode.HEART_RATE,
        cyclingGuidanceMode: CyclingGuidanceMode = CyclingGuidanceMode.HEART_RATE,
    ): ByteArray {
        val dataPayload = ByteArrayOutputStream()

        // 1. Definition & Data Message: file_id (Global Mesg Num = 0, Local = 0)
        // Fields: type (0, enum), manufacturer (1, uint16), product (2, uint16), time_created (4, uint32)
        dataPayload.write(
            byteArrayOf(
                0x40, // Definition header, local mesg 0
                0x00, // Reserved
                0x00, // Little Endian
                0x00, 0x00, // Global Mesg Num = 0 (file_id)
                0x04, // 4 fields
                0x00, 0x01, 0x00, // field 0: type (enum, 1 byte)
                0x01, 0x02, 0x84.toByte(), // field 1: manufacturer (uint16)
                0x02, 0x02, 0x84.toByte(), // field 2: product (uint16)
                0x04, 0x04, 0x86.toByte(), // field 4: time_created (uint32)
            )
        )
        val fileIdBuf = ByteBuffer.allocate(10).order(ByteOrder.LITTLE_ENDIAN)
        fileIdBuf.put(0x00) // Data header, local mesg 0
        fileIdBuf.put(5.toByte()) // file_type = 5 (WORKOUT)
        fileIdBuf.putShort(1.toShort()) // manufacturer = 1 (Garmin)
        fileIdBuf.putShort(4315.toShort()) // product = Garmin epix Pro (Gen 2)
        val fitTimestamp = ((System.currentTimeMillis() / 1000L) - 631065600L).toInt()
        fileIdBuf.putInt(fitTimestamp)
        dataPayload.write(fileIdBuf.array())

        // 2. Definition & Data Message: workout (Global Mesg Num = 26, Local = 1)
        // Fields: sport (4, enum), num_valid_steps (6, uint16), wkt_name (8, string 24 bytes)
        dataPayload.write(
            byteArrayOf(
                0x41, // Definition header, local mesg 1
                0x00,
                0x00,
                0x1A, 0x00, // Global Mesg Num = 26 (workout)
                0x03, // 3 fields
                0x04, 0x01, 0x00, // field 4: sport (enum)
                0x06, 0x02, 0x84.toByte(), // field 6: num_valid_steps (uint16)
                0x08, 0x18, 0x07, // field 8: wkt_name (string, 24 bytes)
            )
        )
        val sportEnum: Byte = when (workout.sportType) {
            "CYCLING" -> 2
            "STRENGTH_TRAINING" -> 10
            "SWIMMING" -> 5
            else -> 1 // RUNNING
        }
        val workoutBuf = ByteBuffer.allocate(1 + 1 + 2 + 24).order(ByteOrder.LITTLE_ENDIAN)
        workoutBuf.put(0x01) // Data header, local mesg 1
        workoutBuf.put(sportEnum)
        workoutBuf.putShort(workout.steps.size.toShort())
        workoutBuf.put(fixedAsciiBytes(workout.title, 24))
        dataPayload.write(workoutBuf.array())

        // 3. Definition Message: workout_step (Global Mesg Num = 27, Local = 2)
        // Fields:
        // 254: message_index (uint16)
        // 0: wkt_step_name (string, 16 bytes)
        // 1: duration_type (enum, 0 = time)
        // 2: duration_value (uint32, milliseconds)
        // 3: target_type (enum, 1 = heart_rate)
        // 4: target_value (uint32, HR zone 1..5)
        // 7: intensity (enum: 0=active, 1=rest, 2=warmup, 3=cooldown)
        dataPayload.write(
            byteArrayOf(
                0x42, // Definition header, local mesg 2
                0x00,
                0x00,
                0x1B, 0x00, // Global Mesg Num = 27 (workout_step)
                0x07, // 7 fields
                0xFE.toByte(), 0x02, 0x84.toByte(), // message_index (uint16)
                0x00, 0x10, 0x07, // wkt_step_name (string, 16 bytes)
                0x01, 0x01, 0x00, // duration_type (enum)
                0x02, 0x04, 0x86.toByte(), // duration_value (uint32)
                0x03, 0x01, 0x00, // target_type (enum)
                0x04, 0x04, 0x86.toByte(), // target_value (uint32)
                0x07, 0x01, 0x00, // intensity (enum)
            )
        )

        workout.steps.forEachIndexed { index, step ->
            val stepBuf = ByteBuffer.allocate(1 + 2 + 16 + 1 + 4 + 1 + 4 + 1).order(ByteOrder.LITTLE_ENDIAN)
            stepBuf.put(0x02) // Data header, local mesg 2
            stepBuf.putShort(index.toShort())
            stepBuf.put(fixedAsciiBytes(step.title, 16))
            if (step.waitForLapPress) {
                stepBuf.put(5.toByte()) // duration_type = 5 (OPEN / Back-Lap button press)
                stepBuf.putInt(0)
            } else {
                stepBuf.put(0.toByte()) // duration_type = 0 (time)
                stepBuf.putInt(step.durationSeconds.coerceAtLeast(1) * 1000) // duration in ms
            }

            // Guidance Target: Power zone (4) for Cycling+POWER, Pace (0, mm/s) for Running+PACE, else Heart Rate zone (1)
            val isCyclingWorkout = workout.sportType.uppercase().let { it.contains("CYCL") || it.contains("BIKE") || it.contains("RIDE") }
            val (targetType: Byte, targetValue: Int) = if (isCyclingWorkout && cyclingGuidanceMode == CyclingGuidanceMode.POWER) {
                Pair(4.toByte(), step.targetHrZone.coerceIn(1, 5))
            } else if (!isCyclingWorkout && guidanceMode == TargetGuidanceMode.PACE) {
                val speedMmPerSec = parsePaceMmPerSec(step.targetPaceOrPower)
                if (speedMmPerSec > 0) {
                    Pair(0.toByte(), speedMmPerSec)
                } else {
                    Pair(1.toByte(), step.targetHrZone.coerceIn(1, 5))
                }
            } else {
                Pair(1.toByte(), step.targetHrZone.coerceIn(1, 5))
            }
            stepBuf.put(targetType)
            stepBuf.putInt(targetValue)
            val intensity: Byte = when (step.phase) {
                "WARMUP" -> 2
                "COOLDOWN" -> 3
                "RECOVERY" -> 1
                else -> 0 // active
            }
            stepBuf.put(intensity)
            dataPayload.write(stepBuf.array())
        }

        val dataBytes = dataPayload.toByteArray()

        // Build 14-byte FIT Header
        val headerBuf = ByteBuffer.allocate(14).order(ByteOrder.LITTLE_ENDIAN)
        headerBuf.put(14.toByte()) // Header size
        headerBuf.put(0x20.toByte()) // Protocol version 2.0
        headerBuf.putShort(2113.toShort()) // Profile version 21.13
        headerBuf.putInt(dataBytes.size) // Data size
        headerBuf.put('.'.code.toByte())
        headerBuf.put('F'.code.toByte())
        headerBuf.put('I'.code.toByte())
        headerBuf.put('T'.code.toByte())
        val headerBytesWithoutCrc = headerBuf.array().copyOfRange(0, 12)
        val headerCrc = computeCrc(headerBytesWithoutCrc)
        headerBuf.putShort(12, headerCrc.toShort())

        val fullWithoutFileCrc = ByteArrayOutputStream()
        fullWithoutFileCrc.write(headerBuf.array())
        fullWithoutFileCrc.write(dataBytes)

        val fileCrc = computeCrc(fullWithoutFileCrc.toByteArray())
        val crcBytes = ByteBuffer.allocate(2).order(ByteOrder.LITTLE_ENDIAN).putShort(fileCrc.toShort()).array()
        fullWithoutFileCrc.write(crcBytes)

        return fullWithoutFileCrc.toByteArray()
    }

    private fun parsePaceMmPerSec(paceStr: String): Int {
        val regex = Regex("""(\d+):(\d+)""")
        val matches = regex.findAll(paceStr).toList()
        if (matches.isEmpty()) return 0
        val pacesSec = matches.map { m ->
            val min = m.groupValues[1].toIntOrNull() ?: 5
            val sec = m.groupValues[2].toIntOrNull() ?: 0
            min * 60 + sec
        }
        val avgSec = pacesSec.average()
        if (avgSec <= 0.0) return 0
        // 1 km = 1,000,000 mm. Speed in mm/s = 1,000,000 / avgSec
        return (1_000_000.0 / avgSec).toInt()
    }

    private fun fixedAsciiBytes(input: String, length: Int): ByteArray {
        val result = ByteArray(length)
        val ascii = input
            .replace("ä", "ae")
            .replace("ö", "oe")
            .replace("ü", "ue")
            .replace("Ä", "Ae")
            .replace("Ö", "Oe")
            .replace("Ü", "Ue")
            .replace("ß", "ss")
            .toByteArray(Charsets.US_ASCII)
        val copyLen = minOf(ascii.size, length - 1)
        System.arraycopy(ascii, 0, result, 0, copyLen)
        return result
    }

    private fun computeCrc(bytes: ByteArray): Int {
        var crc = 0
        for (b in bytes) {
            val byteVal = b.toInt() and 0xFF
            var tmp = crcTable[crc and 0x0F]
            crc = (crc ushr 4) and 0x0FFF
            crc = crc xor tmp xor crcTable[byteVal and 0x0F]

            tmp = crcTable[crc and 0x0F]
            crc = (crc ushr 4) and 0x0FFF
            crc = crc xor tmp xor crcTable[(byteVal shr 4) and 0x0F]
        }
        return crc and 0xFFFF
    }
}

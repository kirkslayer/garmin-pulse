package com.example.garminpulse.data

import java.io.ByteArrayInputStream
import java.util.Locale
import java.util.zip.ZipInputStream
import kotlin.math.cos
import kotlin.math.roundToInt

/**
 * Pure-Kotlin binary parser for Garmin .FIT activity files (raw or ZIP-wrapped)
 * returned by /download-service/files/activity/{activityId}.
 *
 * Extracts full-resolution GPS tracks, real 1-km splits, Running Dynamics,
 * respiration rate, power, cadence, heart rate, and stamina time series.
 */
object FitActivityParser {

    private const val SEMICIRCLES_TO_DEGREES = 180.0 / 2147483648.0
    private const val GLOBAL_MSG_RECORD = 20
    private const val GLOBAL_MSG_METRICS = 140

    private data class FitFieldDef(val num: Int, val size: Int, val baseType: Int)

    private data class FitMsgDef(
        val globalMsgNum: Int,
        val bigEndian: Boolean,
        val fields: List<FitFieldDef>,
        val dataBytes: Int,
        val devBytes: Int,
    )

    private data class FitRecordSample(
        val timestampSec: Long?,
        val lat: Double?,
        val lon: Double?,
        val elevationM: Float?,
        val heartRate: Float?,
        val cadenceSpm: Float?,
        val distanceM: Float?,
        val speedMps: Float?,
        val powerW: Float?,
        val accumulatedPower: Long?,
        val verticalOscCm: Float?,
        val gctMs: Float?,
        val verticalRatioPct: Float?,
        val gctBalanceLeftPct: Float?,
        val strideLengthCm: Float?,
        val respirationBrpm: Float?,
        val staminaPotentialPct: Float?,
        val staminaAvailablePct: Float?,
    )

    fun parseFitOrZip(rawBytes: ByteArray, isCycling: Boolean = false): ActivityDetailsEnrichment {
        if (rawBytes.size < 14) return ActivityDetailsEnrichment()
        val fitBytes = unwrapZipIfNeeded(rawBytes)
        if (fitBytes.size < 14) return ActivityDetailsEnrichment()
        val (records, recoveryTimeMinutes) = parseRecordMessages(fitBytes, isCycling)
        if (records.isEmpty() && recoveryTimeMinutes <= 0) return ActivityDetailsEnrichment()
        return if (records.isEmpty()) {
            ActivityDetailsEnrichment(recoveryTimeMinutes = recoveryTimeMinutes)
        } else {
            buildEnrichment(records, isCycling, recoveryTimeMinutes)
        }
    }

    private fun unwrapZipIfNeeded(rawBytes: ByteArray): ByteArray {
        val isZip = rawBytes.size >= 4 &&
            rawBytes[0] == 0x50.toByte() &&
            rawBytes[1] == 0x4B.toByte()
        if (!isZip) return rawBytes

        return runCatching {
            var fallback: ByteArray? = null
            ZipInputStream(ByteArrayInputStream(rawBytes)).use { zis ->
                while (true) {
                    val entry = zis.nextEntry ?: break
                    if (!entry.isDirectory) {
                        val content = zis.readBytes()
                        if (entry.name.lowercase(Locale.ROOT).endsWith(".fit")) {
                            return@runCatching content
                        }
                        if (fallback == null && content.size >= 14) {
                            fallback = content
                        }
                    }
                    zis.closeEntry()
                }
            }
            fallback ?: ByteArray(0)
        }.getOrDefault(ByteArray(0))
    }

    private fun parseRecordMessages(fit: ByteArray, isCycling: Boolean): Pair<List<FitRecordSample>, Int> {
        val records = ArrayList<FitRecordSample>(2048)
        var recoveryTimeMinutes = 0
        var offset = 0

        while (offset + 12 <= fit.size) {
            val hdrSize = fit[offset].toInt() and 0xFF
            if (hdrSize < 12 || offset + hdrSize > fit.size) break
            // Verify ".FIT" magic at header offset 8..11
            if (fit[offset + 8] != '.'.code.toByte() ||
                fit[offset + 9] != 'F'.code.toByte() ||
                fit[offset + 10] != 'I'.code.toByte() ||
                fit[offset + 11] != 'T'.code.toByte()
            ) {
                break
            }

            val dataSize = readUInt32LE(fit, offset + 4)
            if (dataSize <= 0L) break
            val dataEnd = minOf(offset + hdrSize + dataSize.toInt(), fit.size)
            var pos = offset + hdrSize

            val defs = arrayOfNulls<FitMsgDef>(16)
            var lastTimestamp = 0L

            while (pos < dataEnd) {
                val rh = fit[pos].toInt() and 0xFF
                pos++

                when {
                    (rh and 0x80) != 0 -> {
                        // Compressed timestamp data message
                        val lmt = (rh shr 5) and 0x03
                        val def = defs[lmt] ?: break
                        val timeOffset = (rh and 0x1F).toLong()
                        val ts = if (lastTimestamp > 0L) {
                            val base = lastTimestamp and 0x1FL.inv()
                            var candidate = base + timeOffset
                            if (timeOffset < (lastTimestamp and 0x1FL)) {
                                candidate += 0x20L
                            }
                            lastTimestamp = candidate
                            candidate
                        } else {
                            null
                        }
                        if (pos + def.dataBytes + def.devBytes > dataEnd) break
                        if (def.globalMsgNum == GLOBAL_MSG_RECORD) {
                            val sample = decodeRecord(fit, pos, def, isCycling, ts)
                            if (sample != null) {
                                if (sample.timestampSec != null) lastTimestamp = sample.timestampSec
                                records.add(sample)
                            }
                        }
                        pos += def.dataBytes + def.devBytes
                    }

                    (rh and 0x40) != 0 -> {
                        // Definition message
                        if (pos + 5 > dataEnd) {
                            pos = dataEnd
                            break
                        }
                        val hasDev = (rh and 0x20) != 0
                        val lmt = rh and 0x0F
                        pos++ // reserved byte
                        val arch = fit[pos].toInt() and 0xFF
                        val bigEndian = arch != 0
                        pos++
                        val gnum = readUInt16(fit, pos, bigEndian)
                        pos += 2
                        val nFields = fit[pos].toInt() and 0xFF
                        pos++
                        if (pos + nFields * 3 > dataEnd) {
                            pos = dataEnd
                            break
                        }
                        val fields = ArrayList<FitFieldDef>(nFields)
                        var dataBytes = 0
                        repeat(nFields) {
                            val fNum = fit[pos].toInt() and 0xFF
                            val fSize = fit[pos + 1].toInt() and 0xFF
                            val bType = fit[pos + 2].toInt() and 0xFF
                            pos += 3
                            fields.add(FitFieldDef(fNum, fSize, bType))
                            dataBytes += fSize
                        }
                        var devBytes = 0
                        if (hasDev) {
                            if (pos >= dataEnd) {
                                pos = dataEnd
                                break
                            }
                            val nDev = fit[pos].toInt() and 0xFF
                            pos++
                            if (pos + nDev * 3 > dataEnd) {
                                pos = dataEnd
                                break
                            }
                            repeat(nDev) {
                                devBytes += fit[pos + 1].toInt() and 0xFF
                                pos += 3
                            }
                        }
                        defs[lmt] = FitMsgDef(gnum, bigEndian, fields, dataBytes, devBytes)
                    }

                    else -> {
                        // Normal data message
                        val lmt = rh and 0x0F
                        val def = defs[lmt] ?: break
                        if (pos + def.dataBytes + def.devBytes > dataEnd) break
                        if (def.globalMsgNum == GLOBAL_MSG_RECORD) {
                            val sample = decodeRecord(fit, pos, def, isCycling, null)
                            if (sample != null) {
                                if (sample.timestampSec != null) lastTimestamp = sample.timestampSec
                                records.add(sample)
                            }
                        } else if (def.globalMsgNum == GLOBAL_MSG_METRICS) {
                            decodeRecoveryMinutes(fit, pos, def)?.let { recoveryTimeMinutes = it }
                        }
                        pos += def.dataBytes + def.devBytes
                    }
                }
            }

            // Advance past 2-byte FIT CRC to support chained FIT files
            offset = dataEnd + 2
        }

        return records to recoveryTimeMinutes
    }

    private fun decodeRecoveryMinutes(fit: ByteArray, startPos: Int, def: FitMsgDef): Int? {
        var pos = startPos
        for (field in def.fields) {
            if (field.num == 9 && field.size == 2) {
                val v = readUInt16(fit, pos, def.bigEndian)
                return if (v != 0xFFFF && v in 1..7200) v else null
            }
            pos += field.size
        }
        return null
    }

    private fun decodeRecord(
        fit: ByteArray,
        startPos: Int,
        def: FitMsgDef,
        isCycling: Boolean,
        compressedTs: Long?,
    ): FitRecordSample? {
        var pos = startPos
        val be = def.bigEndian

        var ts: Long? = compressedTs
        var lat: Double? = null
        var lon: Double? = null
        var altRaw: Long? = null
        var enhAltRaw: Long? = null
        var hr: Int? = null
        var cadRaw: Int? = null
        var fracCadRaw: Int? = null
        var distRaw: Long? = null
        var spdRaw: Int? = null
        var enhSpdRaw: Long? = null
        var power: Int? = null
        var accPower: Long? = null
        var vertOscRaw: Int? = null
        var gctRaw: Int? = null
        var vertRatioRaw: Int? = null
        var gctBalRaw: Int? = null
        var strideRaw: Int? = null
        var enhRespRaw: Int? = null
        var stamPot: Int? = null
        var stamAvail: Int? = null

        for (field in def.fields) {
            val sz = field.size
            when (field.num) {
                0 -> if (sz == 4) {
                    val v = readSInt32(fit, pos, be)
                    if (v != 0x7FFFFFFF) {
                        val deg = v * SEMICIRCLES_TO_DEGREES
                        if (deg in -90.0..90.0) lat = deg
                    }
                }
                1 -> if (sz == 4) {
                    val v = readSInt32(fit, pos, be)
                    if (v != 0x7FFFFFFF) {
                        val deg = v * SEMICIRCLES_TO_DEGREES
                        if (deg in -180.0..180.0) lon = deg
                    }
                }
                2 -> if (sz == 2) {
                    val v = readUInt16(fit, pos, be)
                    if (v != 0xFFFF) altRaw = v.toLong()
                }
                78 -> if (sz == 4) {
                    val v = readUInt32(fit, pos, be)
                    if (v != 0xFFFFFFFFL) enhAltRaw = v
                }
                3 -> if (sz == 1) {
                    val v = fit[pos].toInt() and 0xFF
                    if (v != 0xFF && v > 0) hr = v
                }
                4 -> if (sz == 1) {
                    val v = fit[pos].toInt() and 0xFF
                    if (v != 0xFF) cadRaw = v
                }
                53 -> if (sz == 1) {
                    val v = fit[pos].toInt() and 0xFF
                    if (v != 0xFF) fracCadRaw = v
                }
                5 -> if (sz == 4) {
                    val v = readUInt32(fit, pos, be)
                    if (v != 0xFFFFFFFFL) distRaw = v
                }
                6 -> if (sz == 2) {
                    val v = readUInt16(fit, pos, be)
                    if (v != 0xFFFF) spdRaw = v
                }
                73 -> if (sz == 4) {
                    val v = readUInt32(fit, pos, be)
                    if (v != 0xFFFFFFFFL) enhSpdRaw = v
                }
                7 -> if (sz == 2) {
                    val v = readUInt16(fit, pos, be)
                    if (v != 0xFFFF) power = v
                }
                29 -> if (sz == 4) {
                    val v = readUInt32(fit, pos, be)
                    if (v != 0xFFFFFFFFL) accPower = v
                }
                39 -> if (sz == 2) {
                    val v = readUInt16(fit, pos, be)
                    if (v != 0xFFFF) vertOscRaw = v
                }
                41 -> if (sz == 2) {
                    val v = readUInt16(fit, pos, be)
                    if (v != 0xFFFF) gctRaw = v
                }
                83 -> if (sz == 2) {
                    val v = readUInt16(fit, pos, be)
                    if (v != 0xFFFF) vertRatioRaw = v
                }
                84 -> if (sz == 2) {
                    val v = readUInt16(fit, pos, be)
                    if (v != 0xFFFF) gctBalRaw = v
                }
                85 -> if (sz == 2) {
                    val v = readUInt16(fit, pos, be)
                    if (v != 0xFFFF) strideRaw = v
                }
                108 -> if (sz == 2) {
                    val v = readUInt16(fit, pos, be)
                    if (v != 0xFFFF) enhRespRaw = v
                }
                137 -> if (sz == 1) {
                    val v = fit[pos].toInt() and 0xFF
                    if (v != 0xFF && v in 0..100) stamPot = v
                }
                138 -> if (sz == 1) {
                    val v = fit[pos].toInt() and 0xFF
                    if (v != 0xFF && v in 0..100) stamAvail = v
                }
                253 -> if (sz == 4) {
                    val v = readUInt32(fit, pos, be)
                    if (v != 0xFFFFFFFFL) ts = v
                }
            }
            pos += sz
        }

        val elevM = enhAltRaw?.let { it / 5.0f - 500.0f } ?: altRaw?.let { it / 5.0f - 500.0f }
        val speedMps = enhSpdRaw?.let { it / 1000.0f } ?: spdRaw?.let { it / 1000.0f }
        val cadenceSpm = cadRaw?.let { base ->
            val frac = (fracCadRaw ?: 0) / 128.0f
            val total = base + frac
            if (isCycling) total else total * 2.0f
        }

        return FitRecordSample(
            timestampSec = ts,
            lat = lat,
            lon = lon,
            elevationM = elevM,
            heartRate = hr?.toFloat(),
            cadenceSpm = cadenceSpm,
            distanceM = distRaw?.let { it / 100.0f },
            speedMps = speedMps,
            powerW = power?.toFloat(),
            accumulatedPower = accPower,
            verticalOscCm = vertOscRaw?.let { it / 10.0f }, // FIT stores mm -> cm (divide by 10)
            gctMs = gctRaw?.let { it / 10.0f },
            verticalRatioPct = vertRatioRaw?.let { it / 100.0f },
            gctBalanceLeftPct = gctBalRaw?.let { it / 100.0f },
            strideLengthCm = strideRaw?.let { it / 10.0f }, // FIT stores mm -> cm (divide by 10)
            respirationBrpm = enhRespRaw?.let { it / 100.0f },
            staminaPotentialPct = stamPot?.toFloat(),
            staminaAvailablePct = stamAvail?.toFloat(),
        )
    }

    private fun buildEnrichment(
        records: List<FitRecordSample>,
        isCycling: Boolean,
        recoveryTimeMinutes: Int,
    ): ActivityDetailsEnrichment {
        // 1. Real 1-km splits (+ residual >= 120m and >= 15s)
        val firstTs = records.firstNotNullOfOrNull { it.timestampSec }
        val realSplits = mutableListOf<ActivitySplit>()
        var nextKmTarget = 1000f
        var prevSplitDist = 0f
        var prevSplitDurSec = 0f
        var prevSplitAccPow = 0L
        var prevSplitElev: Float? = null
        var prevRowElev: Float? = null
        var splitElevGain = 0f
        var splitElevLoss = 0f
        var lastDist = 0f
        var lastDurSec = 0f
        var lastAccPow = 0L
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

        records.forEachIndexed { idx, rec ->
            val dist = rec.distanceM
            val durSec = when {
                firstTs != null && rec.timestampSec != null -> (rec.timestampSec - firstTs).coerceAtLeast(0L).toFloat()
                else -> idx.toFloat()
            }
            val elev = rec.elevationM
            val hr = rec.heartRate
            val spd = rec.speedMps ?: 0f
            val pow = rec.powerW
            val accPow = rec.accumulatedPower
            val cad = rec.cadenceSpm
            val gct = rec.gctMs

            if (prevSplitElev == null && elev != null) prevSplitElev = elev
            if (elev != null) {
                val prev = prevRowElev
                if (prev != null) {
                    val diff = elev - prev
                    if (diff > 0f) splitElevGain += diff else if (diff < 0f) splitElevLoss += -diff
                }
                prevRowElev = elev
                lastElev = elev
            }
            if (dist != null) lastDist = dist
            if (durSec >= lastDurSec) lastDurSec = durSec
            if (accPow != null) lastAccPow = accPow

            if (hr != null && hr > 30f) {
                hrSum += hr
                hrCount++
                val hrInt = hr.roundToInt()
                if (hrInt > hrMaxInSplit) hrMaxInSplit = hrInt
            }
            if (pow != null && pow > 0f) {
                powSum += pow
                powCount++
            }
            val minActiveSpd = if (isCycling) 1.0f else 1.6f
            if (spd >= minActiveSpd && cad != null && cad > 40f) {
                cadSum += cad
                cadCount++
            }
            if (!isCycling && spd >= 1.6f && gct != null && gct in 150f..400f) {
                gctSum += gct
                gctCount++
            }

            if (dist != null && dist >= nextKmTarget) {
                val splitDist = (dist - prevSplitDist).coerceAtLeast(100f)
                val splitDur = (durSec - prevSplitDurSec).roundToInt().coerceAtLeast(1)
                val paceSecKm = (splitDur / (splitDist / 1000f)).roundToInt()
                val startElev = prevSplitElev
                val elevDelta = if (elev != null && startElev != null) (elev - startElev).roundToInt() else 0
                val avgPowFromAcc = if (accPow != null && accPow > prevSplitAccPow) {
                    ((accPow - prevSplitAccPow) / splitDur).toInt()
                } else 0
                val finalAvgPow = if (powCount > 0) (powSum / powCount).roundToInt() else avgPowFromAcc

                realSplits.add(
                    ActivitySplit(
                        splitNumber = splitNum,
                        distanceMeters = 1000f,
                        durationSeconds = splitDur,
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
                prevSplitDist = dist
                prevSplitDurSec = durSec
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

        val remDist = lastDist - prevSplitDist
        val remDur = (lastDurSec - prevSplitDurSec).roundToInt()
        if (remDist >= 120f && remDur >= 15) {
            val paceSecKm = (remDur / (remDist / 1000f)).roundToInt()
            val curLastElev = lastElev
            val startElev = prevSplitElev
            val elevDelta = if (curLastElev != null && startElev != null) (curLastElev - startElev).roundToInt() else 0
            val avgPowFromAcc = if (lastAccPow > prevSplitAccPow) {
                ((lastAccPow - prevSplitAccPow) / remDur).toInt()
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

        // 2. Downsampled Time-Series (~110 points)
        val tsStep = (records.size / 110).coerceAtLeast(1)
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

        for (i in records.indices step tsStep) {
            val r = records[i]
            val durSec = if (firstTs != null && r.timestampSec != null) (r.timestampSec - firstTs).coerceAtLeast(0L) else i.toLong()
            val label = when {
                r.distanceM != null && r.distanceM > 0f -> String.format(Locale.US, "%.1f km", r.distanceM / 1000f)
                else -> "${(durSec / 60L)}m"
            }
            distLabels.add(label)

            val spd = r.speedMps ?: 0f
            val isMovingRun = !isCycling && spd >= 1.65f

            r.elevationM?.let { elevations.add(it) }
            r.heartRate?.takeIf { it > 30f }?.let { heartRates.add(it) }
            if (spd >= 0.5f) {
                paces.add((1000f / spd).coerceIn(160f, 900f))
            }
            r.powerW?.takeIf { it > 0f }?.let { powers.add(it) }
            r.cadenceSpm?.takeIf { it > 40f && (isCycling || spd >= 1.5f || it >= 120f) }?.let {
                cadences.add(it)
            }
            r.gctMs?.takeIf { isMovingRun && it in 150f..400f }?.let { gctList.add(it) }
            r.gctBalanceLeftPct?.takeIf { isMovingRun && it in 44f..56f }?.let { gctBalList.add(it) }
            r.verticalOscCm?.takeIf { isMovingRun && it in 3f..18f }?.let { vertOscList.add(it) }
            r.verticalRatioPct?.takeIf { isMovingRun && it in 3f..16f }?.let { vertRatioList.add(it) }
            r.strideLengthCm?.takeIf { isMovingRun && it in 40f..240f }?.let { strideList.add(it) }
            r.respirationBrpm?.takeIf { it in 6f..70f }?.let { respList.add(it) }
            r.staminaAvailablePct?.let { staminaAvailList.add(it) }
            r.staminaPotentialPct?.let { staminaPotList.add(it) }
        }

        // 3. Downsampled GPS Track (~200 points keeping first & last, carrying sensor metrics)
        data class RawGpsSample(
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

        var lastValidHr = 0f
        var lastValidPace = 0f
        var lastValidElev = 0f
        var lastValidBrpm = 0f
        var lastValidGct = 0f
        var lastValidBal = 50.0f
        var lastValidCad = 0f
        var lastValidPow = 0f
        var lastValidStam = 0f

        val allValidGps = ArrayList<RawGpsSample>(records.size)
        for (r in records) {
            r.heartRate?.takeIf { it > 30f }?.let { lastValidHr = it }
            val spd = r.speedMps ?: 0f
            if (spd >= 0.8f) {
                lastValidPace = (1000f / spd).coerceIn(160f, 900f)
            }
            r.elevationM?.let { lastValidElev = it }
            r.respirationBrpm?.takeIf { it in 6f..70f }?.let { lastValidBrpm = it }
            r.gctMs?.takeIf { it in 150f..400f }?.let { lastValidGct = it }
            r.gctBalanceLeftPct?.takeIf { it in 44f..56f }?.let { lastValidBal = it }
            r.cadenceSpm?.takeIf { it > 40f }?.let { lastValidCad = it }
            r.powerW?.takeIf { it > 0f }?.let { lastValidPow = it }
            r.staminaAvailablePct?.let { lastValidStam = it }

            val lat = r.lat
            val lon = r.lon
            if (lat != null && lon != null && (lat != 0.0 || lon != 0.0)) {
                allValidGps.add(
                    RawGpsSample(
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

        val gpsPoints = if (allValidGps.size >= 2) {
            val targetPts = 200
            val gpsStep = (allValidGps.size / targetPts).coerceAtLeast(1)
            val sampled = ArrayList<RawGpsSample>(targetPts + 2)
            for (i in allValidGps.indices step gpsStep) {
                sampled.add(allValidGps[i])
            }
            if (sampled.last() != allValidGps.last()) {
                sampled.add(allValidGps.last())
            }

            val minLat = sampled.minOf { it.lat }
            val maxLat = sampled.maxOf { it.lat }
            val minLon = sampled.minOf { it.lon }
            val maxLon = sampled.maxOf { it.lon }
            val meanLatRad = Math.toRadians((minLat + maxLat) / 2.0)
            val cosLat = cos(meanLatRad).coerceAtLeast(0.2)
            val widthDeg = (maxLon - minLon) * cosLat
            val heightDeg = maxLat - minLat
            val maxSpan = maxOf(widthDeg, heightDeg, 0.0001)

            sampled.map { s ->
                val dx = (s.lon - minLon) * cosLat
                val dy = s.lat - minLat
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
            emptyList()
        }

        return ActivityDetailsEnrichment(
            gpsTrack = gpsPoints,
            splits = realSplits,
            recoveryTimeMinutes = recoveryTimeMinutes,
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
    }

    private fun readUInt16(buf: ByteArray, offset: Int, bigEndian: Boolean): Int {
        val b0 = buf[offset].toInt() and 0xFF
        val b1 = buf[offset + 1].toInt() and 0xFF
        return if (bigEndian) (b0 shl 8) or b1 else b0 or (b1 shl 8)
    }

    private fun readUInt32LE(buf: ByteArray, offset: Int): Long {
        return (buf[offset].toLong() and 0xFF) or
            ((buf[offset + 1].toLong() and 0xFF) shl 8) or
            ((buf[offset + 2].toLong() and 0xFF) shl 16) or
            ((buf[offset + 3].toLong() and 0xFF) shl 24)
    }

    private fun readUInt32(buf: ByteArray, offset: Int, bigEndian: Boolean): Long {
        val b0 = buf[offset].toLong() and 0xFF
        val b1 = buf[offset + 1].toLong() and 0xFF
        val b2 = buf[offset + 2].toLong() and 0xFF
        val b3 = buf[offset + 3].toLong() and 0xFF
        return if (bigEndian) {
            (b0 shl 24) or (b1 shl 16) or (b2 shl 8) or b3
        } else {
            b0 or (b1 shl 8) or (b2 shl 16) or (b3 shl 24)
        }
    }

    private fun readSInt32(buf: ByteArray, offset: Int, bigEndian: Boolean): Int {
        return readUInt32(buf, offset, bigEndian).toInt()
    }
}

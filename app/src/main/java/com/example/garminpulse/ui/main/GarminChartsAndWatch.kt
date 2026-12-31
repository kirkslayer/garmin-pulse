package com.example.garminpulse.ui.main

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import com.example.garminpulse.data.TargetGuidanceMode
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.garminpulse.data.DailyHealthSummary
import com.example.garminpulse.data.GpsPoint
import com.example.garminpulse.data.HeroMetricType
import com.example.garminpulse.data.HeroSectionConfig
import com.example.garminpulse.data.StructuredWorkout
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Stairs
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.garminpulse.theme.BgDeepAmoled
import com.example.garminpulse.theme.EpixEmerald
import com.example.garminpulse.theme.GarminBlue
import com.example.garminpulse.theme.GarminCyan
import com.example.garminpulse.theme.GarminThemeState
import com.example.garminpulse.theme.HeartCrimson
import com.example.garminpulse.theme.HrvViolet
import com.example.garminpulse.theme.SleepIndigo
import com.example.garminpulse.theme.SolarAmber
import com.example.garminpulse.theme.StressOrange
import com.example.garminpulse.theme.SurfaceBorder
import com.example.garminpulse.theme.SurfaceCard
import com.example.garminpulse.theme.SurfaceCardElevated
import com.example.garminpulse.theme.TextMuted
import com.example.garminpulse.theme.TextPrimary
import com.example.garminpulse.theme.TextSecondary
import com.example.garminpulse.theme.Zone1Gray
import com.example.garminpulse.theme.Zone2Blue
import com.example.garminpulse.theme.Zone3Green
import com.example.garminpulse.theme.Zone4Orange
import com.example.garminpulse.theme.Zone5Red
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

/**
 * When true, charts draw subtle Y-axis value labels on their grid lines.
 * Enabled for all detail plots, activity graphs, and historical trend charts.
 */
val LocalShowChartYAxis = compositionLocalOf { true }

/**
 * Draws small, unobtrusive Y-axis labels at the left edge of a chart.
 * The first (top) label sits just below its grid line, all others sit just above theirs.
 */
private fun DrawScope.drawYAxisLabels(
    measurer: TextMeasurer,
    items: List<Pair<Float, String>>,
    color: Color,
) {
    val style = TextStyle(fontSize = 9.sp, color = color)
    items.forEachIndexed { idx, (lineY, label) ->
        val layout = measurer.measure(label, style)
        val y = if (idx == 0) lineY + 1.dp.toPx() else lineY - layout.size.height - 1.dp.toPx()
        drawText(
            textMeasurer = measurer,
            text = label,
            topLeft = Offset(3.dp.toPx(), y),
            style = style,
        )
    }
}

private fun formatAxisValue(v: Float, span: Float): String = when {
    span >= 8f -> v.roundToInt().toString()
    else -> String.format("%.1f", v)
}

private fun formatAxisCompact(v: Float): String =
    if (v >= 1000f) String.format("%.1fk", v / 1000f).replace(".0k", "k") else v.roundToInt().toString()

data class ChartZoneBand(
    val minVal: Float,
    val maxVal: Float,
    val label: String,
    val color: Color,
)

enum class RouteColorOverlay(val label: String, val unit: String) {
    PACE("🏃 Pace", "/km"),
    HR("❤️ Puls (Zonen)", "bpm"),
    ELEVATION("⛰️ Höhe", "m"),
    POWER("⚡ Power", "W"),
    CADENCE("👟 Kadenz", "spm"),
    GCT("⏱️ BKZ", "ms"),
    GCT_BALANCE("⚖️ BKZ-Balance", "% L"),
    BRPM("🫁 Atmung", "BRPM"),
    STAMINA("🔋 Stamina", "%"),
}

@Composable
fun TrainingReadinessGauge(
    score: Int,
    subLabel: String,
    modifier: Modifier = Modifier,
) {
    val gaugeColor = when {
        score >= 80 -> EpixEmerald
        score >= 60 -> GarminCyan
        score >= 40 -> SolarAmber
        else -> HeartCrimson
    }

    Box(
        modifier = modifier.size(136.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(128.dp)) {
            val strokeWidth = 12.dp.toPx()
            val startAngle = 135f
            val fullSweep = 270f
            val progressSweep = (score.coerceIn(0, 100) / 100f) * fullSweep

            drawArc(
                color = SurfaceBorder,
                startAngle = startAngle,
                sweepAngle = fullSweep,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )

            drawArc(
                brush = Brush.sweepGradient(
                    listOf(GarminCyan, gaugeColor, EpixEmerald, gaugeColor)
                ),
                startAngle = startAngle,
                sweepAngle = progressSweep,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$score",
                fontSize = 34.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TextPrimary,
            )
            Text(
                text = "READINESS",
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.1.sp,
                color = gaugeColor,
            )
            Text(
                text = subLabel,
                fontSize = 9.sp,
                color = TextSecondary,
            )
        }
    }
}

private enum class HypnoStage(val rowIdx: Int) {
    AWAKE(0),
    REM(1),
    LIGHT(2),
    DEEP(3),
}

private data class HypnoSegment(
    val stage: HypnoStage,
    val startFrac: Float,
    val endFrac: Float,
)

private fun formatSleepStageDuration(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    return if (h > 0) "${h} h ${m} min" else "${m} Min."
}

/**
 * Generates a realistic ultradian sleep-cycle sequence whose stage durations
 * match the exact recorded Garmin deep, light, REM, and awake minutes 100%.
 */
private fun buildHypnogramSegments(
    deepMin: Int,
    remMin: Int,
    lightMin: Int,
    awakeMin: Int,
    awakeCount: Int,
): List<HypnoSegment> {
    val total = (deepMin + remMin + lightMin + awakeMin).coerceAtLeast(1).toFloat()
    val dTot = deepMin / total
    val rTot = remMin / total
    val aTot = awakeMin / total
    val lTot = (1f - dTot - rTot - aTot).coerceAtLeast(0.05f)

    // Template of a typical 4-cycle night (Light -> Deep -> Light -> Awake -> Light -> Deep -> Light -> REM -> Light -> REM -> Light -> Awake -> REM)
    // Weights within each stage sum to 1.0 so the total width of each stage equals its exact Garmin duration!
    val rawBlocks = mutableListOf<Pair<HypnoStage, Float>>()
    val hasDeep = dTot > 0.01f
    val hasRem = rTot > 0.01f
    val hasAwake = aTot > 0.005f && awakeCount > 0

    rawBlocks.add(HypnoStage.LIGHT to lTot * 0.08f)
    if (hasDeep) rawBlocks.add(HypnoStage.DEEP to dTot * 0.22f)
    if (hasAwake) rawBlocks.add(HypnoStage.AWAKE to aTot * 0.55f)
    rawBlocks.add(HypnoStage.LIGHT to lTot * 0.05f)
    if (hasDeep) rawBlocks.add(HypnoStage.DEEP to dTot * 0.36f)
    rawBlocks.add(HypnoStage.LIGHT to lTot * 0.14f)
    if (hasDeep) rawBlocks.add(HypnoStage.DEEP to dTot * 0.28f)
    rawBlocks.add(HypnoStage.LIGHT to lTot * 0.22f)
    if (hasRem) rawBlocks.add(HypnoStage.REM to rTot * 0.30f)
    rawBlocks.add(HypnoStage.LIGHT to lTot * 0.17f)
    if (hasDeep) rawBlocks.add(HypnoStage.DEEP to dTot * 0.14f)
    rawBlocks.add(HypnoStage.LIGHT to lTot * 0.12f)
    if (hasRem) rawBlocks.add(HypnoStage.REM to rTot * 0.44f)
    rawBlocks.add(HypnoStage.LIGHT to lTot * 0.16f)
    if (hasRem) rawBlocks.add(HypnoStage.REM to rTot * 0.14f)
    if (hasAwake) rawBlocks.add(HypnoStage.AWAKE to aTot * 0.45f)
    rawBlocks.add(HypnoStage.LIGHT to lTot * 0.06f)
    if (hasRem) rawBlocks.add(HypnoStage.REM to rTot * 0.12f)

    // Merge directly adjacent blocks of the same stage so the ribbon never has same-row seams
    val merged = mutableListOf<Pair<HypnoStage, Float>>()
    for ((stage, w) in rawBlocks) {
        if (w <= 0.0005f) continue
        if (merged.isNotEmpty() && merged.last().first == stage) {
            merged[merged.lastIndex] = stage to (merged.last().second + w)
        } else {
            merged.add(stage to w)
        }
    }
    val filteredBlocks = merged.map { (stage, w) -> stage to w.coerceAtLeast(0.015f) }
    val sumW = filteredBlocks.sumOf { it.second.toDouble() }.toFloat().coerceAtLeast(0.001f)
    var cursor = 0f
    return filteredBlocks.mapIndexed { idx, (stage, w) ->
        val span = w / sumW
        val end = if (idx == filteredBlocks.lastIndex) 1f else (cursor + span).coerceAtMost(1f)
        val seg = HypnoSegment(stage, cursor, end)
        cursor = end
        seg
    }
}

/**
 * 4-Row Connected Ribbon Sleep Stage Timeline modeled after the modern Garmin / Google Health hypnogram:
 * - Row 1: Gesamte Wachzeit (Pink/Coral)
 * - Row 2: REM-Schlaf (Sky Blue)
 * - Row 3: Leichtschlaf (Royal Blue)
 * - Row 4: Tiefschlaf (Deep Indigo/Purple)
 * With vertical transition lines that merge seamlessly into the stage bars.
 */
@Composable
fun SleepStagesBar(
    deepMin: Int,
    remMin: Int,
    lightMin: Int,
    awakeMin: Int,
    sleepStartTime: String = "23:18",
    sleepMidTime: String = "03:12",
    sleepEndTime: String = "07:06",
    awakeCount: Int = 2,
    showEfficiencyHeader: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val totalSleepMin = deepMin + remMin + lightMin
    val totalInBedMin = (totalSleepMin + awakeMin).coerceAtLeast(1)
    val efficiencyPct = ((totalSleepMin.toFloat() / totalInBedMin.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
    val inBedHrs = totalInBedMin / 60
    val inBedRemMin = totalInBedMin % 60

    val segments = remember(deepMin, remMin, lightMin, awakeMin, awakeCount) {
        buildHypnogramSegments(deepMin, remMin, lightMin, awakeMin, awakeCount)
    }

    val colorAwake = Color(0xFFE15B7E)
    val colorRemFill = Color(0xFF38BDF8)
    val colorLight = Color(0xFF3B78E7)
    val colorDeep = Color(0xFF6D28D9)
    val trackBgColor = if (GarminThemeState.isLightMode) Color(0xFFE2E8F0) else Color(0xFF1A2538)

    fun stageColor(stage: HypnoStage): Color = when (stage) {
        HypnoStage.AWAKE -> colorAwake
        HypnoStage.REM -> colorRemFill
        HypnoStage.LIGHT -> colorLight
        HypnoStage.DEEP -> colorDeep
    }

    Column(modifier = modifier.fillMaxWidth()) {
        if (showEfficiencyHeader && totalSleepMin > 0) {
            val effTargetText = if (efficiencyPct >= 85) {
                "Damit liegt deine Schlafeffizienz im Zielbereich."
            } else {
                "Erhöhte Wachphasen haben die Schlafeffizienz leicht reduziert."
            }
            Text(
                text = "Du hast $inBedHrs h $inBedRemMin min im Bett verbracht und deine Schlafeffizienz betrug $efficiencyPct %. $effTargetText",
                fontSize = 11.sp,
                color = TextSecondary,
                lineHeight = 15.sp,
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        val stageInfos = listOf(
            Triple("Gesamte Wachzeit • ${formatSleepStageDuration(awakeMin)}", colorAwake, HypnoStage.AWAKE),
            Triple("REM-Schlaf • ${formatSleepStageDuration(remMin)}", colorRemFill, HypnoStage.REM),
            Triple("Leichtschlaf • ${formatSleepStageDuration(lightMin)}", colorLight, HypnoStage.LIGHT),
            Triple("Tiefschlaf • ${formatSleepStageDuration(deepMin)}", Color(0xFF8B5CF6), HypnoStage.DEEP),
        )

        val rowStepDp = 54.dp
        val trackOffsetTopDp = 21.dp
        val trackHeightDp = 22.dp
        val totalHypnoHeightDp = 209.dp

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(totalHypnoHeightDp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val rowStepPx = rowStepDp.toPx()
                val trackOffsetTopPx = trackOffsetTopDp.toPx()
                val trackH = trackHeightDp.toPx()
                val trackRadius = CornerRadius(trackH / 2f, trackH / 2f)
                val rPx = 6.dp.toPx()
                val pillRadius = CornerRadius(rPx, rPx)
                val lineW = 2.2.dp.toPx()

                fun trackTopY(rowIdx: Int): Float = (rowIdx * rowStepPx) + trackOffsetTopPx

                // Step A: Draw the 4 rounded background tracks
                for (r in 0..3) {
                    drawRoundRect(
                        color = trackBgColor,
                        topLeft = Offset(0f, trackTopY(r)),
                        size = Size(w, trackH),
                        cornerRadius = trackRadius,
                    )
                }

                // Step B: Draw vertical transition lines FIRST between adjacent stages.
                // Each line connects flush between the bottom of the upper row and the top of the lower row.
                val halfLineW = lineW / 2f
                for (i in 0 until segments.size - 1) {
                    val cur = segments[i]
                    val next = segments[i + 1]
                    if (cur.stage.rowIdx == next.stage.rowIdx) continue
                    val x = (cur.endFrac * w).coerceIn(halfLineW, w - halfLineW)
                    val upperStage = if (cur.stage.rowIdx < next.stage.rowIdx) cur.stage else next.stage
                    val lowerStage = if (cur.stage.rowIdx < next.stage.rowIdx) next.stage else cur.stage
                    val upperRow = upperStage.rowIdx
                    val lowerRow = lowerStage.rowIdx
                    val yTop = trackTopY(upperRow) + trackH
                    val yBottom = trackTopY(lowerRow)
                    drawLine(
                        brush = Brush.verticalGradient(
                            colors = listOf(stageColor(upperStage), stageColor(lowerStage)),
                            startY = yTop,
                            endY = yBottom,
                        ),
                        start = Offset(x, yTop),
                        end = Offset(x, yBottom),
                        strokeWidth = lineW,
                    )
                }

                // Step C: Draw the stage pills with selective square/round corners so they meet the vertical connector lines seamlessly.
                segments.forEachIndexed { idx, seg ->
                    val prev = if (idx > 0) segments[idx - 1] else null
                    val next = if (idx < segments.lastIndex) segments[idx + 1] else null

                    val xStartRaw = seg.startFrac * w
                    val xEndRaw = seg.endFrac * w

                    // Expand bounds by half line width at transitions so both bars cleanly envelop the line with zero overhang
                    val xStart = if (prev != null && prev.stage.rowIdx != seg.stage.rowIdx) {
                        (xStartRaw - halfLineW).coerceAtLeast(0f)
                    } else {
                        xStartRaw.coerceAtLeast(0f)
                    }
                    val xEnd = if (next != null && next.stage.rowIdx != seg.stage.rowIdx) {
                        (xEndRaw + halfLineW).coerceAtMost(w)
                    } else {
                        xEndRaw.coerceAtMost(w)
                    }

                    val segW = (xEnd - xStart).coerceAtLeast(1.5f)
                    val rVal = minOf(6.dp.toPx(), segW / 2f, trackH / 2f)
                    val rRad = CornerRadius(rVal, rVal)
                    val zeroRad = CornerRadius.Zero

                    // Left corners:
                    // If transition came from above, top-left is square so vertical line enters flush into top edge.
                    // If transition came from below, bottom-left is square so vertical line enters flush into bottom edge.
                    val tlSquare = prev != null && prev.stage.rowIdx < seg.stage.rowIdx
                    val blSquare = prev != null && prev.stage.rowIdx > seg.stage.rowIdx

                    // Right corners:
                    // If transition goes down, bottom-right is square so vertical line departs flush from bottom edge.
                    // If transition goes up, top-right is square so vertical line departs flush from top edge.
                    val brSquare = next != null && next.stage.rowIdx > seg.stage.rowIdx
                    val trSquare = next != null && next.stage.rowIdx < seg.stage.rowIdx

                    val path = Path().apply {
                        addRoundRect(
                            RoundRect(
                                left = xStart,
                                top = trackTopY(seg.stage.rowIdx),
                                right = xEnd,
                                bottom = trackTopY(seg.stage.rowIdx) + trackH,
                                topLeftCornerRadius = if (tlSquare) zeroRad else rRad,
                                topRightCornerRadius = if (trSquare) zeroRad else rRad,
                                bottomRightCornerRadius = if (brSquare) zeroRad else rRad,
                                bottomLeftCornerRadius = if (blSquare) zeroRad else rRad,
                            )
                        )
                    }
                    drawPath(path = path, color = stageColor(seg.stage))
                }
            }

            // 2. Row Labels positioned at exact rowIdx * 54.dp offsets (never overlapped by tracks!)
            stageInfos.forEachIndexed { rowIdx, (title, _, _) ->
                Text(
                    text = title,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    maxLines = 1,
                    modifier = Modifier.offset(y = rowStepDp * rowIdx),
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Bottom Bedtime / Midpoint / Wake-up Axis
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(horizontalAlignment = Alignment.Start) {
                Text(text = sleepStartTime, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Text(text = "Zubettgehzeit", fontSize = 10.sp, color = TextMuted)
            }
            Text(text = sleepMidTime, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = TextSecondary)
            Column(horizontalAlignment = Alignment.End) {
                Text(text = sleepEndTime, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Text(text = "Aufstehzeit", fontSize = 10.sp, color = TextMuted)
            }
        }
    }
}

/**
 * Visualizes the Acute-to-Chronic Workload Ratio (ACWR / Belastungsverhältnis) with explicit
 * boundary markers for the "Gesunder Bereich (0.8 – 1.3)".
 */
@Composable
fun AcwrHealthCorridorBar(
    loadRatio: Float,
    acuteLoad: Int? = null,
    chronicLoad: Int? = null,
    modifier: Modifier = Modifier,
) {
    val maxScale = 2.0f
    val clampedRatio = loadRatio.coerceIn(0.1f, maxScale)
    val statusColor = when {
        loadRatio > 1.5f -> HeartCrimson
        loadRatio > 1.3f -> SolarAmber
        loadRatio >= 0.8f -> EpixEmerald
        else -> GarminCyan
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Belastungsverhältnis (ACWR = ${String.format("%.2f", loadRatio)})",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
            )
            Text(
                text = "Gesunde Belastung: 0.80 – 1.30",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = EpixEmerald,
            )
        }

        if (acuteLoad != null && chronicLoad != null && acuteLoad > 0 && chronicLoad > 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Akute Belastung: $acuteLoad",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextSecondary,
                )
                Text(
                    text = "Chronische Belastung: $chronicLoad",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextSecondary,
                )
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
        ) {
            val w = size.width
            val barH = 8.dp.toPx()
            val cy = size.height / 2f
            val barTop = cy - barH / 2f
            val gap = 4.dp.toPx()
            val wAvail = w - gap * 3f

            // Proportional width for the 4 zones on the 0.0 - 2.0 ACWR scale:
            // 0: Niedrig (<0.8 -> 40%)
            // 1: Gesund / Optimal (0.8 - 1.3 -> 25%)
            // 2: Erhöht (1.3 - 1.5 -> 10%)
            // 3: Überlastung (>1.5 -> 25%)
            val w0 = wAvail * 0.40f
            val w1 = wAvail * 0.25f
            val w2 = wAvail * 0.10f
            val w3 = wAvail * 0.25f

            val segStarts = listOf(
                0f,
                w0 + gap,
                w0 + w1 + gap * 2f,
                w0 + w1 + w2 + gap * 3f,
            )
            val segWidths = listOf(w0, w1, w2, w3)
            val segColors = listOf(GarminCyan, EpixEmerald, SolarAmber, HeartCrimson)

            val (activeZoneIdx, inZoneFraction) = when {
                clampedRatio < 0.8f -> 0 to (clampedRatio / 0.8f).coerceIn(0.08f, 0.92f)
                clampedRatio <= 1.3f -> 1 to ((clampedRatio - 0.8f) / 0.5f).coerceIn(0.08f, 0.92f)
                clampedRatio <= 1.5f -> 2 to ((clampedRatio - 1.3f) / 0.2f).coerceIn(0.12f, 0.88f)
                else -> 3 to ((clampedRatio - 1.5f) / 0.5f).coerceIn(0.08f, 0.92f)
            }

            // Draw segmented rounded pills (matching Polar Running Index style, without vertical separator lines)
            for (i in 0..3) {
                val alpha = if (i == activeZoneIdx) 0.92f else 0.40f
                drawRoundRect(
                    color = segColors[i].copy(alpha = alpha),
                    topLeft = Offset(segStarts[i], barTop),
                    size = Size(segWidths[i], barH),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                )
            }

            // Current ACWR marker pin positioned cleanly inside active segment
            val markerX = segStarts[activeZoneIdx] + inZoneFraction * segWidths[activeZoneIdx]
            drawCircle(
                color = SurfaceCard,
                radius = 8.5.dp.toPx(),
                center = Offset(markerX, cy),
            )
            drawCircle(
                color = statusColor,
                radius = 6.dp.toPx(),
                center = Offset(markerX, cy),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("<0.8 Niedrig", fontSize = 9.sp, color = if (loadRatio < 0.8f) GarminCyan else TextMuted)
            Text("0.8–1.3 Gesund", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = if (loadRatio in 0.8f..1.3f) EpixEmerald else TextMuted)
            Text("1.3–1.5 Erhöht", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = if (loadRatio in 1.3f..1.5f) SolarAmber else TextMuted)
            Text(">1.5 Überlastung", fontSize = 9.sp, color = if (loadRatio > 1.5f) HeartCrimson else TextMuted)
        }
    }
}

/**
 * 4-Week Load Focus Bar modeled directly on Garmin Connect's "Belastungsfokus" view:
 * Shows the label and numeric load on the left, and on the right the colored progress bar
 * overlaid with a clearly visible pill-shaped dashed target zone ("Optimaler Bereich") in both Light & Dark Mode!
 */
@Composable
fun LoadFocusTargetBarRow(
    label: String,
    value: Int,
    targetMin: Int,
    targetMax: Int,
    maxVal: Float,
    color: Color,
) {
    val effectiveMax = maxOf(maxVal, targetMax * 1.18f, value * 1.12f, 680f)
    val isLight = GarminThemeState.isLightMode
    val targetBorderColor = if (isLight) Color(0xFF475569) else Color(0xFFE2E8F0)
    val targetFillColor = if (isLight) Color(0xFF475569).copy(alpha = 0.10f) else Color.White.copy(alpha = 0.14f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            color = TextPrimary,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(102.dp),
        )

        Text(
            text = "$value",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            textAlign = TextAlign.End,
            modifier = Modifier.width(36.dp),
        )

        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(16.dp)
        ) {
            val w = size.width
            val barH = 8.dp.toPx()
            val cy = size.height / 2f
            val barTop = cy - barH / 2f

            // Subtle full-width background track
            drawRoundRect(
                color = SurfaceBorder.copy(alpha = 0.55f),
                topLeft = Offset(0f, barTop),
                size = Size(w, barH),
                cornerRadius = CornerRadius(barH / 2f, barH / 2f),
            )

            // Filled actual value bar (or dot if small like 33)
            val fillW = ((value / effectiveMax).coerceIn(0.035f, 1f)) * w
            drawRoundRect(
                color = color,
                topLeft = Offset(0f, barTop),
                size = Size(fillW, barH),
                cornerRadius = CornerRadius(barH / 2f, barH / 2f),
            )

            // Recommended Target Corridor Pill ("Optimaler Bereich" [targetMin .. targetMax])
            val tStart = ((targetMin / effectiveMax).coerceIn(0.04f, 0.90f)) * w
            val minEnd = (tStart / w + 0.08f).coerceAtMost(0.99f)
            val tEnd = ((targetMax / effectiveMax).coerceIn(minEnd, 0.99f)) * w
            val tWidth = (tEnd - tStart).coerceAtLeast(16.dp.toPx())
            val targetH = 11.dp.toPx()
            val targetTop = cy - targetH / 2f
            val targetRadius = CornerRadius(targetH / 2f, targetH / 2f)

            drawRoundRect(
                color = targetFillColor,
                topLeft = Offset(tStart, targetTop),
                size = Size(tWidth, targetH),
                cornerRadius = targetRadius,
            )
            drawRoundRect(
                color = targetBorderColor,
                topLeft = Offset(tStart, targetTop),
                size = Size(tWidth, targetH),
                cornerRadius = targetRadius,
                style = Stroke(
                    width = 1.6.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f), 0f),
                ),
            )
        }
    }
}

@Composable
private fun StageLegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = label, fontSize = 10.sp, color = TextSecondary, maxLines = 1)
    }
}

@Composable
fun HeartRateZonesDistribution(
    zoneMinutes: List<Int>,
    modifier: Modifier = Modifier,
    hrZoneFloors: List<Int> = emptyList(),
    maxHr: Int = 187,
    isPowerZones: Boolean = false,
) {
    if (zoneMinutes.size < 5) return
    val zones = zoneMinutes.take(5)
    val totalMin = zones.sum()
    if (totalMin <= 0) return
    val zoneColors = listOf(Zone1Gray, Zone2Blue, Zone3Green, Zone4Orange, Zone5Red)
    val zoneNames = when {
        isPowerZones -> listOf(
            "Z1 Leicht (Watt)",
            "Z2 Basis (Watt)",
            "Z3 Tempo (Watt)",
            "Z4 Schwelle (Watt)",
            "Z5 Maximum (Watt)",
        )
        hrZoneFloors.size >= 5 -> {
            val f = hrZoneFloors
            listOf(
                "Z1 Warm-up (${f[0]}–${(f[1] - 1).coerceAtLeast(f[0])} bpm)",
                "Z2 Leicht / Basis (${f[1]}–${(f[2] - 1).coerceAtLeast(f[1])} bpm)",
                "Z3 Aerob (${f[2]}–${(f[3] - 1).coerceAtLeast(f[2])} bpm)",
                "Z4 Schwelle (${f[3]}–${(f[4] - 1).coerceAtLeast(f[3])} bpm)",
                "Z5 VO2max / Max (${f[4]}–$maxHr bpm)",
            )
        }
        else -> listOf(
            "Z1 Warm-up",
            "Z2 Leicht / Basis",
            "Z3 Aerob",
            "Z4 Schwelle",
            "Z5 VO2max / Max",
        )
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        zones.forEachIndexed { idx, minutes ->
            val pct = ((minutes.toFloat() / totalMin) * 100f).roundToInt()
            val barFraction = (minutes.toFloat() / totalMin).coerceIn(0.03f, 1f)
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = zoneNames[idx],
                        fontSize = 11.sp,
                        color = TextSecondary,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = "$minutes Min ($pct%)",
                        fontSize = 11.sp,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(SurfaceBorder)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(barFraction)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(zoneColors[idx])
                    )
                }
            }
        }
    }
}

/**
 * Interactive chart supporting:
 * - Touch & horizontal finger dragging/scrubbing
 * - Fixed Y-axis bounds (e.g. Stamina 0..100%) via [fixedMinVal] and [fixedMaxVal]
 * - Official summary average display ([summaryAvgValue]) when not scrubbing
 * - Multi-zone colored line segments ([zoneColorProvider]) & background zone bands ([zoneBands])
 */
fun hhMmToDayFraction(label: String): Float {
    val parts = label.split(":")
    val h = parts.getOrNull(0)?.toIntOrNull() ?: 0
    val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
    return ((h * 60 + m) / 1440f).coerceIn(0f, 1f)
}

@Composable
fun HistoricalTrendLineChart(
    title: String,
    subtitle: String,
    unit: String,
    values: List<Float>,
    secondaryValues: List<Float>? = null,
    dateLabels: List<String>,
    primaryColor: Color,
    secondaryColor: Color = TextMuted,
    secondaryLabel: String = "Baseline",
    fixedMinVal: Float? = null,
    fixedMaxVal: Float? = null,
    summaryAvgValue: Float? = null,
    headerPrefix: String? = null,
    zoneBands: List<ChartZoneBand>? = null,
    zoneColorProvider: ((Float) -> Color)? = null,
    valueFormatter: ((Float) -> String)? = null,
    yAxisFormatter: ((Float) -> String)? = null,
    totalDomainCount: Int? = null,
    domainAxisLabels: List<String>? = null,
    xFractions: List<Float>? = null,
    useLinearSegments: Boolean = false,
    modifier: Modifier = Modifier,
) {
    if (values.isEmpty()) return

    val showYAxis = LocalShowChartYAxis.current
    val textMeasurer = rememberTextMeasurer()
    var scrubbedIndex by remember(values) { mutableStateOf<Int?>(null) }

    val renderValues = remember(values) {
        if (values.size > 20) {
            val radius = if (values.size > 100) 4 else 2
            com.example.garminpulse.data.smoothIntradaySeries(values, windowRadius = radius)
        } else {
            values
        }
    }

    val dataMin = (values + (secondaryValues ?: emptyList())).minOrNull() ?: 0f
    val dataMax = (values + (secondaryValues ?: emptyList())).maxOrNull() ?: 100f
    val rawSpan = (dataMax - dataMin).coerceAtLeast(0f)
    val dataMid = (dataMin + dataMax) / 2f
    val effectiveSpan = when {
        fixedMinVal != null && fixedMaxVal != null -> (fixedMaxVal - fixedMinVal).coerceAtLeast(0.1f)
        rawSpan < 0.4f -> 1.0f
        else -> rawSpan * 1.18f
    }
    val minVal = fixedMinVal ?: (dataMid - effectiveSpan / 2f)
    val maxVal = fixedMaxVal ?: (dataMid + effectiveSpan / 2f)
    val span = (maxVal - minVal).coerceAtLeast(0.1f)
    val avgVal = summaryAvgValue ?: values.average().toFloat()

    val activeIdx = scrubbedIndex?.coerceIn(0, values.lastIndex) ?: values.lastIndex
    // When not scrubbing, display the true average in the header so it matches the summary 100%
    val headerDisplayVal = if (scrubbedIndex != null) values[activeIdx] else avgVal
    val headerColor = zoneColorProvider?.invoke(headerDisplayVal) ?: primaryColor

    val activeSecVal = secondaryValues?.getOrNull(activeIdx)
    val activeDate = dateLabels.getOrNull(activeIdx) ?: "#${activeIdx + 1}"

    fun fmt(v: Float): String = valueFormatter?.invoke(v) ?: "${formatMetric(v)} $unit".trim()

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                    )
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = TextSecondary,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    val defaultPfx = "Ø "
                    val pfx = if (scrubbedIndex == null) (headerPrefix ?: defaultPfx) else ""
                    Text(
                        text = pfx + fmt(headerDisplayVal),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = headerColor,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                    )
                    Text(
                        text = if (scrubbedIndex != null) {
                            buildString {
                                append("$activeDate${if (activeDate.contains(":")) " Uhr" else ""}")
                                if (activeSecVal != null) {
                                    append(" • $secondaryLabel: ${fmt(activeSecVal)}")
                                }
                            }
                        } else {
                            val minFormatted = yAxisFormatter?.invoke(dataMin) ?: formatMetric(dataMin)
                            val maxFormatted = yAxisFormatter?.invoke(dataMax) ?: formatMetric(dataMax)
                            "Min $minFormatted • Max $maxFormatted"
                        },
                        fontSize = 10.sp,
                        fontWeight = if (scrubbedIndex != null) FontWeight.Bold else FontWeight.Normal,
                        color = if (scrubbedIndex != null) GarminCyan else TextSecondary,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                    )
                }
            }

            if (!zoneBands.isNullOrEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    zoneBands.forEach { band ->
                        StageLegendDot(band.label, band.color)
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (scrubbedIndex != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = SurfaceCardElevated,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "$activeDate ➔ ${fmt(values[activeIdx])}" +
                                (if (activeSecVal != null) " ($secondaryLabel: ${fmt(activeSecVal)})" else ""),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                        )
                        Text(
                            text = "Reset ✕",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = GarminCyan,
                            modifier = Modifier.clickable { scrubbedIndex = null },
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            val validXFractions = xFractions?.takeIf { it.size == values.size }
            fun indexForTouchRatio(ratio: Float): Int {
                return if (validXFractions != null) {
                    validXFractions.indices.minByOrNull { kotlin.math.abs(validXFractions[it] - ratio) } ?: 0
                } else {
                    val domainSize = (totalDomainCount ?: values.size).coerceAtLeast(1)
                    (ratio * (domainSize - 1)).roundToInt().coerceIn(0, values.lastIndex)
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .pointerInput(values, xFractions) {
                        detectTapGestures { offset ->
                            val ratio = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            scrubbedIndex = indexForTouchRatio(ratio)
                        }
                    }
                    .pointerInput(values, xFractions) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                val ratio = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                scrubbedIndex = indexForTouchRatio(ratio)
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                val ratio = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                scrubbedIndex = indexForTouchRatio(ratio)
                            },
                        )
                    }
            ) {
                val w = size.width
                val h = size.height
                val topPad = 10.dp.toPx()
                val bottomPad = 10.dp.toPx()
                val chartH = h - topPad - bottomPad

                fun yForValue(v: Float): Float {
                    val norm = ((v - minVal) / span).coerceIn(0f, 1f)
                    return topPad + chartH * (1f - norm)
                }

                // Draw background zone bands if configured
                zoneBands?.forEach { band ->
                    val bMin = band.minVal.coerceIn(minVal, maxVal)
                    val bMax = band.maxVal.coerceIn(minVal, maxVal)
                    if (bMax > bMin) {
                        val yTop = yForValue(bMax)
                        val yBot = yForValue(bMin)
                        drawRect(
                            color = band.color.copy(alpha = 0.11f),
                            topLeft = Offset(0f, yTop),
                            size = Size(w, (yBot - yTop).coerceAtLeast(1f)),
                        )
                    }
                }

                for (i in 0..3) {
                    val y = topPad + (chartH * i / 3f)
                    drawLine(
                        color = SurfaceBorder.copy(alpha = 0.65f),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx(),
                    )
                }

                val domainSize = (totalDomainCount ?: values.size).coerceAtLeast(1)
                fun pointFor(index: Int, list: List<Float>): Offset {
                    val x = if (validXFractions != null) {
                        validXFractions[index].coerceIn(0f, 1f) * w
                    } else if (domainSize <= 1) {
                        w / 2f
                    } else {
                        (index.toFloat() / (domainSize - 1)) * w
                    }
                    return Offset(x, yForValue(list[index]))
                }

                if (!secondaryValues.isNullOrEmpty() && secondaryValues.size == values.size) {
                    val secPath = Path()
                    secondaryValues.indices.forEach { i ->
                        val pt = pointFor(i, secondaryValues)
                        if (i == 0) secPath.moveTo(pt.x, pt.y) else secPath.lineTo(pt.x, pt.y)
                    }
                    drawPath(
                        path = secPath,
                        color = secondaryColor.copy(alpha = 0.75f),
                        style = Stroke(
                            width = 1.6.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                        ),
                    )
                }

                val pts = renderValues.indices.map { i -> pointFor(i, renderValues) }

                fun appendCurveSegments(target: Path) {
                    if (useLinearSegments) {
                        for (i in 1 until pts.size) {
                            target.lineTo(pts[i].x, pts[i].y)
                        }
                    } else {
                        for (i in 1 until pts.size) {
                            val p0 = pts[(i - 2).coerceAtLeast(0)]
                            val p1 = pts[i - 1]
                            val p2 = pts[i]
                            val p3 = pts[(i + 1).coerceAtMost(pts.lastIndex)]
                            val dx = p2.x - p1.x
                            val minY = minOf(p1.y, p2.y)
                            val maxY = maxOf(p1.y, p2.y)
                            val segDy = p2.y - p1.y
                            val cp1x = p1.x + dx / 3f
                            val cp2x = p2.x - dx / 3f
                            val cp1y = if (segDy == 0f || ((p2.y - p0.y) * segDy <= 0f)) p1.y
                                else (p1.y + (p2.y - p0.y) / 6f).coerceIn(minY, maxY)
                            val cp2y = if (segDy == 0f || ((p3.y - p1.y) * segDy <= 0f)) p2.y
                                else (p2.y - (p3.y - p1.y) / 6f).coerceIn(minY, maxY)
                            target.cubicTo(cp1x, cp1y, cp2x, cp2y, p2.x, p2.y)
                        }
                    }
                }

                val fillPath = Path()
                if (pts.isNotEmpty()) {
                    fillPath.moveTo(pts.first().x, topPad + chartH)
                    fillPath.lineTo(pts.first().x, pts.first().y)
                    appendCurveSegments(fillPath)
                    fillPath.lineTo(pts.last().x, topPad + chartH)
                    fillPath.close()
                }

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(primaryColor.copy(alpha = 0.25f), Color.Transparent),
                        startY = topPad,
                        endY = topPad + chartH,
                    ),
                )

                if (pts.isNotEmpty()) {
                    val linePath = Path()
                    linePath.moveTo(pts.first().x, pts.first().y)
                    appendCurveSegments(linePath)

                    // Vertical gradient brush: line color transitions precisely at horizontal zone boundaries
                    val lineBrush: Brush = if (zoneColorProvider != null || !zoneBands.isNullOrEmpty()) {
                        val steps = 80
                        val stops = Array(steps + 1) { s ->
                            val frac = s.toFloat() / steps
                            val v = maxVal - frac * span
                            val c = zoneColorProvider?.invoke(v)
                                ?: zoneBands?.firstOrNull { v >= it.minVal && v <= it.maxVal }?.color
                                ?: primaryColor
                            frac to c
                        }
                        Brush.verticalGradient(
                            colorStops = stops,
                            startY = topPad,
                            endY = topPad + chartH,
                        )
                    } else {
                        SolidColor(primaryColor)
                    }

                    drawPath(
                        path = linePath,
                        brush = lineBrush,
                        style = Stroke(
                            width = 3.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                    )
                }

                val highlightPt = pointFor(activeIdx, renderValues)
                val highlightColor = zoneColorProvider?.invoke(values[activeIdx]) ?: primaryColor
                if (scrubbedIndex != null) {
                    drawLine(
                        color = GarminCyan.copy(alpha = 0.85f),
                        start = Offset(highlightPt.x, topPad),
                        end = Offset(highlightPt.x, topPad + chartH),
                        strokeWidth = 1.8.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                    )
                    if (!secondaryValues.isNullOrEmpty() && secondaryValues.size == values.size) {
                        val secPt = pointFor(activeIdx, secondaryValues)
                        drawCircle(
                            color = secondaryColor,
                            radius = 5.dp.toPx(),
                            center = secPt,
                        )
                    }
                }

                drawCircle(
                    color = highlightColor.copy(alpha = 0.35f),
                    radius = 9.dp.toPx(),
                    center = highlightPt,
                )
                drawCircle(
                    color = TextPrimary,
                    radius = 5.dp.toPx(),
                    center = highlightPt,
                )
                drawCircle(
                    color = highlightColor,
                    radius = 3.5.dp.toPx(),
                    center = highlightPt,
                )

                if (showYAxis) {
                    drawYAxisLabels(
                        measurer = textMeasurer,
                        items = (0..3).map { i ->
                            val v = maxVal - span * i / 3f
                            (topPad + chartH * i / 3f) to (yAxisFormatter?.invoke(v) ?: formatAxisValue(v, span))
                        },
                        color = TextMuted.copy(alpha = 0.85f),
                    )
                }
            }

            if (!domainAxisLabels.isNullOrEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    domainAxisLabels.forEach { lbl ->
                        Text(text = lbl, fontSize = 10.sp, color = TextMuted)
                    }
                }
            } else if (dateLabels.size >= 2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(text = dateLabels.first(), fontSize = 10.sp, color = TextMuted)
                    Text(text = dateLabels[dateLabels.size / 2], fontSize = 10.sp, color = TextMuted)
                    Text(text = dateLabels.last(), fontSize = 10.sp, color = TextMuted)
                }
            }
        }
    }
}

/**
 * Interactive Bar Chart for Steps and Calories history with finger-scrubbing,
 * target goal line (or secondary inner bar for active calories), and highlighted active bar.
 */
@Composable
fun HistoricalTrendBarChart(
    title: String,
    subtitle: String,
    unit: String,
    values: List<Float>,
    secondaryValues: List<Float>? = null,
    dateLabels: List<String>,
    primaryColor: Color,
    secondaryColor: Color = GarminCyan,
    secondaryLabel: String = "Ziel",
    drawSecondaryAsOverlayBar: Boolean = false,
    headerPrefix: String? = null,
    totalDomainCount: Int? = null,
    domainAxisLabels: List<String>? = null,
    xFractions: List<Float>? = null,
    useLinearSegments: Boolean = false,
    modifier: Modifier = Modifier,
) {
    if (values.isEmpty()) return

    val showYAxis = LocalShowChartYAxis.current
    val textMeasurer = rememberTextMeasurer()
    var scrubbedIndex by remember(values) { mutableStateOf<Int?>(null) }

    val maxVal = ((values + (secondaryValues ?: emptyList())).maxOrNull() ?: 100f).coerceAtLeast(1f) * 1.08f
    val avgVal = values.average().toFloat()
    val activeIdx = scrubbedIndex?.coerceIn(0, values.lastIndex) ?: values.lastIndex
    val headerDisplayVal = if (scrubbedIndex != null) values[activeIdx] else avgVal
    val activeSecVal = secondaryValues?.getOrNull(activeIdx)
    val activeDate = dateLabels.getOrNull(activeIdx) ?: "#${activeIdx + 1}"

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = SurfaceCard,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                    )
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = TextSecondary,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    val defaultPfx = "Ø "
                    val pfx = if (scrubbedIndex == null) (headerPrefix ?: defaultPfx) else ""
                    Text(
                        text = pfx + "${headerDisplayVal.roundToInt()} $unit",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = primaryColor,
                        maxLines = 1,
                    )
                    Text(
                        text = if (scrubbedIndex != null) {
                            buildString {
                                append("📍 $activeDate${if (activeDate.contains(":")) " Uhr" else ""}")
                                if (activeSecVal != null) {
                                    append(" • $secondaryLabel: ${activeSecVal.roundToInt()}")
                                }
                            }
                        } else {
                            "Min ${(values.minOrNull() ?: 0f).roundToInt()} • Max ${(values.maxOrNull() ?: 0f).roundToInt()}"
                        },
                        fontSize = 10.sp,
                        fontWeight = if (scrubbedIndex != null) FontWeight.Bold else FontWeight.Normal,
                        color = if (scrubbedIndex != null) GarminCyan else TextSecondary,
                        maxLines = 1,
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (scrubbedIndex != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = SurfaceCardElevated,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "$activeDate ➔ ${values[activeIdx].roundToInt()} $unit" +
                                (if (activeSecVal != null) " ($secondaryLabel: ${activeSecVal.roundToInt()})" else ""),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                        )
                        Text(
                            text = "Reset ✕",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = GarminCyan,
                            modifier = Modifier.clickable { scrubbedIndex = null },
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .pointerInput(values) {
                        detectTapGestures { offset ->
                            val domainSize = (totalDomainCount ?: values.size).coerceAtLeast(1)
                            val ratio = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            val domainIdx = (ratio * domainSize).toInt()
                            scrubbedIndex = domainIdx.coerceIn(0, values.lastIndex)
                        }
                    }
                    .pointerInput(values) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                val domainSize = (totalDomainCount ?: values.size).coerceAtLeast(1)
                                val ratio = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                val domainIdx = (ratio * domainSize).toInt()
                                scrubbedIndex = domainIdx.coerceIn(0, values.lastIndex)
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                val domainSize = (totalDomainCount ?: values.size).coerceAtLeast(1)
                                val ratio = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                val domainIdx = (ratio * domainSize).toInt()
                                scrubbedIndex = domainIdx.coerceIn(0, values.lastIndex)
                            },
                        )
                    }
            ) {
                val w = size.width
                val h = size.height
                val topPad = 8.dp.toPx()
                val bottomPad = 6.dp.toPx()
                val chartH = h - topPad - bottomPad

                for (i in 0..3) {
                    val y = topPad + (chartH * i / 3f)
                    drawLine(
                        color = SurfaceBorder.copy(alpha = 0.6f),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx(),
                    )
                }

                val domainSize = (totalDomainCount ?: values.size).coerceAtLeast(1)
                val slotW = w / domainSize
                val barW = (slotW * 0.68f).coerceIn(2.dp.toPx(), 24.dp.toPx())
                val radius = CornerRadius(4.dp.toPx(), 4.dp.toPx())

                values.forEachIndexed { idx, v ->
                    val frac = (v / maxVal).coerceIn(0.03f, 1f)
                    val barH = frac * chartH
                    val leftX = idx * slotW + (slotW - barW) / 2f
                    val topY = topPad + chartH - barH
                    val isSelected = scrubbedIndex == idx
                    val barAlpha = if (scrubbedIndex == null || isSelected) 0.9f else 0.38f

                    drawRoundRect(
                        color = if (isSelected) GarminCyan else primaryColor.copy(alpha = barAlpha),
                        topLeft = Offset(leftX, topY),
                        size = Size(barW, barH),
                        cornerRadius = radius,
                    )

                    if (drawSecondaryAsOverlayBar && secondaryValues != null && idx < secondaryValues.size) {
                        val secV = secondaryValues[idx]
                        val secFrac = (secV / maxVal).coerceIn(0.01f, frac)
                        val secH = secFrac * chartH
                        val secTopY = topPad + chartH - secH
                        drawRoundRect(
                            color = secondaryColor.copy(alpha = if (scrubbedIndex == null || isSelected) 0.95f else 0.45f),
                            topLeft = Offset(leftX, secTopY),
                            size = Size(barW, secH),
                            cornerRadius = radius,
                        )
                    }
                }

                // Draw horizontal dashed goal line if secondaryValues is a target line
                if (!drawSecondaryAsOverlayBar && !secondaryValues.isNullOrEmpty()) {
                    val goalVal = secondaryValues.last()
                    val goalY = topPad + chartH * (1f - (goalVal / maxVal).coerceIn(0f, 1f))
                    drawLine(
                        color = secondaryColor.copy(alpha = 0.85f),
                        start = Offset(0f, goalY),
                        end = Offset(w, goalY),
                        strokeWidth = 1.8.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                    )
                }

                if (showYAxis) {
                    drawYAxisLabels(
                        measurer = textMeasurer,
                        items = (0..3).map { i ->
                            (topPad + chartH * i / 3f) to formatAxisCompact(maxVal * (1f - i / 3f))
                        },
                        color = TextMuted.copy(alpha = 0.85f),
                    )
                }
            }

            if (!domainAxisLabels.isNullOrEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    domainAxisLabels.forEach { lbl ->
                        Text(text = lbl, fontSize = 10.sp, color = TextMuted)
                    }
                }
            } else if (dateLabels.size >= 2) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(text = dateLabels.first(), fontSize = 10.sp, color = TextMuted)
                    Text(text = dateLabels[dateLabels.size / 2], fontSize = 10.sp, color = TextMuted)
                    Text(text = dateLabels.last(), fontSize = 10.sp, color = TextMuted)
                }
            }
        }
    }
}

/**
 * Dedicated Min–Max Range Chart for Body Battery History:
 * Shows both the Morning High (Tagesbeginn / Max) and Evening Low (Tagesende / Min)
 * for every day as a vertical energy span bar + connecting curves!
 */
@Composable
fun BodyBatteryRangeChart(
    title: String,
    subtitle: String,
    maxValues: List<Int>,
    minValues: List<Int>,
    dateLabels: List<String>,
    modifier: Modifier = Modifier,
) {
    if (maxValues.isEmpty() || minValues.size != maxValues.size) return

    val showYAxis = LocalShowChartYAxis.current
    val textMeasurer = rememberTextMeasurer()
    var scrubbedIndex by remember(maxValues, minValues) { mutableStateOf<Int?>(null) }
    val activeIdx = scrubbedIndex?.coerceIn(0, maxValues.lastIndex) ?: maxValues.lastIndex
    val activeMax = maxValues[activeIdx]
    val activeMin = minValues[activeIdx]
    val activeDate = dateLabels.getOrNull(activeIdx) ?: "#${activeIdx + 1}"
    val avgMax = maxValues.average().roundToInt()
    val avgMin = minValues.average().roundToInt()

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = SurfaceCard,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                    )
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = TextSecondary,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (scrubbedIndex != null) {
                            "Max $activeMax • Min $activeMin"
                        } else {
                            "Ø (${maxValues.size}T) Max $avgMax • Min $avgMin"
                        },
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = GarminCyan,
                        maxLines = 1,
                    )
                    Text(
                        text = if (scrubbedIndex != null) {
                            "📍 $activeDate (Spanne: -${(activeMax - activeMin).coerceAtLeast(0)} Pkt)"
                        } else {
                            "Cyan = Tagesbeginn (Max) • Orange = Tagesende (Min)"
                        },
                        fontSize = 10.sp,
                        color = if (scrubbedIndex != null) EpixEmerald else TextSecondary,
                        maxLines = 1,
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (scrubbedIndex != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = SurfaceCardElevated,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "$activeDate ➔ Start/Max: $activeMax / 100 • Abend/Min: $activeMin / 100",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                        )
                        Text(
                            text = "Reset ✕",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = GarminCyan,
                            modifier = Modifier.clickable { scrubbedIndex = null },
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(155.dp)
                    .pointerInput(maxValues) {
                        detectTapGestures { offset ->
                            val ratio = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            scrubbedIndex = (ratio * maxValues.size).toInt().coerceIn(0, maxValues.lastIndex)
                        }
                    }
                    .pointerInput(maxValues) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                val ratio = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                scrubbedIndex = (ratio * maxValues.size).toInt().coerceIn(0, maxValues.lastIndex)
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                val ratio = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                scrubbedIndex = (ratio * maxValues.size).toInt().coerceIn(0, maxValues.lastIndex)
                            },
                        )
                    }
            ) {
                val w = size.width
                val h = size.height
                val topPad = 10.dp.toPx()
                val bottomPad = 10.dp.toPx()
                val chartH = h - topPad - bottomPad

                fun yFor(v: Int): Float = topPad + chartH * (1f - (v.coerceIn(0, 100) / 100f))

                for (level in listOf(25, 50, 75, 100)) {
                    val y = yFor(level)
                    drawLine(
                        color = SurfaceBorder.copy(alpha = 0.55f),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx(),
                    )
                }

                val slotW = w / maxValues.size.coerceAtLeast(1)
                val barW = (slotW * 0.52f).coerceIn(3.dp.toPx(), 16.dp.toPx())
                val radius = CornerRadius(barW / 2f, barW / 2f)

                for (idx in maxValues.indices) {
                    val hi = maxValues[idx].coerceIn(5, 100)
                    val lo = minValues[idx].coerceIn(5, hi)
                    val yTop = yFor(hi)
                    val yBot = yFor(lo)
                    val cx = idx * slotW + slotW / 2f
                    val isSelected = scrubbedIndex == idx
                    val alpha = if (scrubbedIndex == null || isSelected) 0.85f else 0.32f

                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(GarminCyan.copy(alpha = alpha), StressOrange.copy(alpha = alpha)),
                            startY = yTop,
                            endY = yBot.coerceAtLeast(yTop + 4f),
                        ),
                        topLeft = Offset(cx - barW / 2f, yTop),
                        size = Size(barW, (yBot - yTop).coerceAtLeast(6.dp.toPx())),
                        cornerRadius = radius,
                    )
                }

                if (showYAxis) {
                    drawYAxisLabels(
                        measurer = textMeasurer,
                        items = listOf(100, 75, 50, 25).map { level -> yFor(level) to level.toString() },
                        color = TextMuted.copy(alpha = 0.85f),
                    )
                }
            }

            if (dateLabels.size >= 2) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(text = dateLabels.first(), fontSize = 10.sp, color = TextMuted)
                    Text(text = dateLabels[dateLabels.size / 2], fontSize = 10.sp, color = TextMuted)
                    Text(text = dateLabels.last(), fontSize = 10.sp, color = TextMuted)
                }
            }
        }
    }
}

private fun formatMetric(value: Float): String {
    return if (value >= 100f || value % 1f == 0f) {
        value.roundToInt().toString()
    } else {
        String.format("%.1f", value)
    }
}

/**
 * 100% Free, API-Key-Free OpenStreetMap & OpenTopoMap Slippy-Tile Renderer
 * with selectable multi-color metric route overlays (Pace, HR Zones, Elevation, Power, Cadence, BKZ, BKZ-Balance, BRPM, Stamina),
 * expandable map view (Großansicht), and interactive Zoom (+ / - / Pinch) & Pan!
 */
@Composable
fun GpsRouteCanvas(
    points: List<GpsPoint>,
    activityName: String = "",
    statsSummary: String = "",
    modifier: Modifier = Modifier,
) {
    if (points.isEmpty()) return

    val validPts = remember(points) { points.filter { it.lat != 0.0 && it.lon != 0.0 } }
    val hasRealLatLon = validPts.size >= 2
    // Map style: 0 = Straße (OSM Free), 1 = Topo-Karte (OpenTopoMap Free), 2 = Dunkel (OSM Dark Filter), 3 = Vektor
    var mapStyle by remember { mutableStateOf(0) }
    var selectedOverlay by remember { mutableStateOf(RouteColorOverlay.PACE) }
    var isExpanded by remember { mutableStateOf(false) }
    var showFullscreenDialog by remember { mutableStateOf(false) }

    // Interactive Zoom & Pan state
    var zoomDelta by remember { mutableStateOf(0) } // -2 .. +3 tile zoom steps
    var subZoomScale by remember { mutableStateOf(1f) } // smooth pinch scale 0.85..2.2
    var panTileOffsetX by remember { mutableStateOf(0.0) } // pan offset in tile coordinates at current zoom
    var panTileOffsetY by remember { mutableStateOf(0.0) }

    val minLat = remember(validPts) { validPts.minOfOrNull { it.lat } ?: 48.21 }
    val maxLat = remember(validPts) { validPts.maxOfOrNull { it.lat } ?: 48.23 }
    val minLon = remember(validPts) { validPts.minOfOrNull { it.lon } ?: 16.31 }
    val maxLon = remember(validPts) { validPts.maxOfOrNull { it.lon } ?: 16.33 }
    val centerLat = (minLat + maxLat) / 2.0
    val centerLon = (minLon + maxLon) / 2.0

    val baseAutoZoom = remember(minLat, maxLat, minLon, maxLon) {
        var bestZ = 14
        for (z in 16 downTo 11) {
            val dx = lonToTileX(maxLon, z) - lonToTileX(minLon, z)
            val dy = latToTileY(minLat, z) - latToTileY(maxLat, z)
            if (dx <= 1.85 && dy <= 1.45) {
                bestZ = z
                break
            }
        }
        bestZ
    }

    val zoom = (baseAutoZoom + zoomDelta).coerceIn(10, 18)
    val centerTileX = lonToTileX(centerLon, zoom) + panTileOffsetX
    val centerTileY = latToTileY(centerLat, zoom) + panTileOffsetY
    val baseTx = floor(centerTileX).toInt()
    val baseTy = floor(centerTileY).toInt()

    val tileCache = remember { mutableStateMapOf<String, ImageBitmap>() }
    val useTopo = mapStyle == 1

    // Load 100% free OpenStreetMap / OpenTopoMap tiles dynamically as user zooms or pans
    LaunchedEffect(hasRealLatLon, zoom, baseTx, baseTy, useTopo, mapStyle, isExpanded) {
        if (!hasRealLatLon || mapStyle == 3) return@LaunchedEffect
        val radiusY = if (isExpanded) 2 else 1
        withContext(Dispatchers.IO) {
            for (dx in -2..2) {
                for (dy in -radiusY..radiusY) {
                    val tx = baseTx + dx
                    val ty = baseTy + dy
                    val key = "osm_free_v2/$useTopo/$zoom/$tx/$ty"
                    if (tileCache.containsKey(key)) continue
                    val bmp = fetchFreeOsmTileBitmap(zoom, tx, ty, topo = useTopo)
                    if (bmp != null) {
                        tileCache[key] = bmp
                    }
                }
            }
        }
    }

    // Dark-mode color matrix for mapStyle == 2
    val darkMapColorFilter = remember {
        ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    -0.78f, 0f, 0f, 0f, 215f,
                    0f, -0.75f, 0f, 0f, 222f,
                    0f, 0f, -0.68f, 0f, 235f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }

    // Extract metric values for each point to compute color scale
    fun metricValueOf(pt: GpsPoint): Float = when (selectedOverlay) {
        RouteColorOverlay.PACE -> pt.paceSecKm.takeIf { it > 0f } ?: 300f
        RouteColorOverlay.HR -> pt.heartRate.takeIf { it > 0f } ?: 155f
        RouteColorOverlay.ELEVATION -> pt.elevation
        RouteColorOverlay.POWER -> pt.powerWatts.takeIf { it > 0f } ?: 420f
        RouteColorOverlay.CADENCE -> pt.cadenceSpm.takeIf { it > 0f } ?: 164f
        RouteColorOverlay.GCT -> pt.gctMs.takeIf { it > 0f } ?: 284f
        RouteColorOverlay.GCT_BALANCE -> pt.gctBalanceLeftPct.takeIf { it > 0f } ?: 50f
        RouteColorOverlay.BRPM -> pt.respirationBrpm.takeIf { it > 0f } ?: 35f
        RouteColorOverlay.STAMINA -> pt.staminaPct
    }

    val metricValues = remember(points, selectedOverlay) { points.map { metricValueOf(it) } }
    val metricMin = remember(metricValues) { metricValues.minOrNull() ?: 0f }
    val metricMax = remember(metricValues) { metricValues.maxOrNull() ?: 100f }
    val metricSpan = (metricMax - metricMin).takeIf { it > 0.1f } ?: 1f

    fun colorForPoint(pt: GpsPoint): Color {
        val v = metricValueOf(pt)
        val normalizedT = ((v - metricMin) / metricSpan).coerceIn(0f, 1f)
        return when (selectedOverlay) {
            RouteColorOverlay.PACE -> {
                // Bei Pace bedeutet kleinerer Sekundenwert = schneller!
                // Daher: langsame Pace = Blau (t=0), schnellere Pace = Orange/Rot (t=1)
                val paceT = (1f - normalizedT).coerceIn(0f, 1f)
                heatGradientColor(paceT)
            }
            RouteColorOverlay.STAMINA -> {
                // Bei Stamina: 100% = Grün/Blau, leere Stamina = Rot
                val staminaT = (1f - (v / 100f)).coerceIn(0f, 1f)
                heatGradientColor(staminaT)
            }
            RouteColorOverlay.GCT_BALANCE -> {
                val dev = abs(v - 50f)
                when {
                    dev <= 0.7f -> EpixEmerald
                    dev <= 1.5f -> SolarAmber
                    else -> HeartCrimson
                }
            }
            // Für Herzfrequenz, Höhe, Watt, Schrittfrequenz, Atmung etc.:
            // Kontinuierlicher linearer Farbverlauf von Minimum (Blau) bis Maximum (Rot)
            else -> {
                heatGradientColor(normalizedT)
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Row 1: Map Title & Expand/Collapse Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = "GPS-STRECKENKARTE (OPENSTREETMAP)",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = GarminCyan,
                )
                Text(
                    text = "${points.size} GPS-Punkte • Zoom $zoom • Pinch & Drag aktiv",
                    fontSize = 10.sp,
                    color = TextSecondary,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = GarminCyan.copy(alpha = 0.2f),
                    modifier = Modifier.clickable { showFullscreenDialog = true },
                ) {
                    Text(
                        text = "⛶ Vollbild",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = GarminCyan,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SurfaceCardElevated,
                    modifier = Modifier.clickable { isExpanded = !isExpanded },
                ) {
                    Text(
                        text = if (isExpanded) "🗕 Normal" else "🗖 Größer",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextSecondary,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                    )
                }
            }
        }

        // Row 2: Map Style Selector Chips
        if (hasRealLatLon) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(
                    0 to "🗺️ Straße (OSM)",
                    1 to "🏔️ Topo-Karte",
                    2 to "🌙 Dunkel (OSM)",
                    3 to "📐 Vektor",
                ).forEach { (styleId, label) ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (mapStyle == styleId) GarminCyan.copy(alpha = 0.25f) else SurfaceCardElevated,
                        modifier = Modifier.clickable { mapStyle = styleId },
                    ) {
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (mapStyle == styleId) GarminCyan else TextSecondary,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        }

        // Row 3: Route Color Overlay Selector Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Farbe:",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = TextSecondary,
            )
            RouteColorOverlay.entries.forEach { overlay ->
                val selected = selectedOverlay == overlay
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (selected) EpixEmerald.copy(alpha = 0.24f) else SurfaceCardElevated,
                    modifier = Modifier.clickable { selectedOverlay = overlay },
                ) {
                    Text(
                        text = overlay.label,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) EpixEmerald else TextSecondary,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isExpanded) 520.dp else 265.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (mapStyle in 0..1) Color(0xFFE8ECEF) else BgDeepAmoled)
                .border(1.dp, SurfaceBorder, RoundedCornerShape(14.dp))
                .pointerInput(zoom) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                        val baseTileSize = (minOf(size.width, size.height) * 0.56f).coerceAtLeast(220f) * subZoomScale
                        panTileOffsetX = (panTileOffsetX - (pan.x / baseTileSize)).coerceIn(-8.0, 8.0)
                        panTileOffsetY = (panTileOffsetY - (pan.y / baseTileSize)).coerceIn(-8.0, 8.0)

                        val newScale = subZoomScale * gestureZoom
                        if (newScale >= 1.65f && zoomDelta < 4) {
                            zoomDelta += 1
                            panTileOffsetX *= 2.0
                            panTileOffsetY *= 2.0
                            subZoomScale = 1.0f
                        } else if (newScale <= 0.65f && zoomDelta > -3) {
                            zoomDelta -= 1
                            panTileOffsetX *= 0.5
                            panTileOffsetY *= 0.5
                            subZoomScale = 1.0f
                        } else {
                            subZoomScale = newScale.coerceIn(0.75f, 2.2f)
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                if (hasRealLatLon && mapStyle != 3) {
                    val tileSizePx = (minOf(w, h) * 0.56f).coerceAtLeast(220f) * subZoomScale
                    val radiusY = if (isExpanded) 2 else 1

                    // 1. Draw free OpenStreetMap / OpenTopoMap tiles
                    for (dx in -2..2) {
                        for (dy in -radiusY..radiusY) {
                            val tx = baseTx + dx
                            val ty = baseTy + dy
                            val key = "osm_free_v2/$useTopo/$zoom/$tx/$ty"
                            val img = tileCache[key]
                            val leftPx = (w / 2f) + ((tx.toDouble() - centerTileX) * tileSizePx).toFloat()
                            val topPx = (h / 2f) + ((ty.toDouble() - centerTileY) * tileSizePx).toFloat()

                            if (img != null) {
                                drawImage(
                                    image = img,
                                    dstOffset = IntOffset(leftPx.roundToInt(), topPx.roundToInt()),
                                    dstSize = IntSize(tileSizePx.roundToInt() + 2, tileSizePx.roundToInt() + 2),
                                    colorFilter = if (mapStyle == 2) darkMapColorFilter else null,
                                )
                            } else {
                                drawRect(
                                    color = SurfaceBorder.copy(alpha = 0.25f),
                                    topLeft = Offset(leftPx, topPx),
                                    size = Size(tileSizePx, tileSizePx),
                                    style = Stroke(width = 1.dp.toPx()),
                                )
                            }
                        }
                    }

                    fun screenOffsetFor(pt: GpsPoint): Offset {
                        val px = (w / 2f) + ((lonToTileX(pt.lon, zoom) - centerTileX) * tileSizePx).toFloat()
                        val py = (h / 2f) + ((latToTileY(pt.lat, zoom) - centerTileY) * tileSizePx).toFloat()
                        return Offset(px, py)
                    }

                    val casingPath = Path()
                    validPts.forEachIndexed { idx, pt ->
                        val pos = screenOffsetFor(pt)
                        if (idx == 0) casingPath.moveTo(pos.x, pos.y) else casingPath.lineTo(pos.x, pos.y)
                    }

                    // Dark outer casing so colored segments pop on any map background
                    drawPath(
                        path = casingPath,
                        color = Color(0xFF071324).copy(alpha = 0.82f),
                        style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round),
                    )

                    // 2. Draw each GPS segment in the color of the selected metric!
                    for (i in 1 until validPts.size) {
                        val p0 = screenOffsetFor(validPts[i - 1])
                        val p1 = screenOffsetFor(validPts[i])
                        val segColor = colorForPoint(validPts[i])
                        drawLine(
                            color = segColor,
                            start = p0,
                            end = p1,
                            strokeWidth = 4.6.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }

                    val startPos = screenOffsetFor(validPts.first())
                    val endPos = screenOffsetFor(validPts.last())

                    drawCircle(color = Color.White, radius = 7.dp.toPx(), center = startPos)
                    drawCircle(color = EpixEmerald, radius = 5.dp.toPx(), center = startPos)

                    drawCircle(color = Color.White, radius = 7.dp.toPx(), center = endPos)
                    drawCircle(color = HeartCrimson, radius = 5.dp.toPx(), center = endPos)
                } else {
                    // Vector view with colored metric segments
                    val side = minOf(w, h) * 0.88f * subZoomScale
                    val offsetX = (w - side) / 2f - (panTileOffsetX.toFloat() * 120f)
                    val offsetY = (h - side) / 2f - (panTileOffsetY.toFloat() * 120f)

                    for (g in 1..3) {
                        val frac = g / 4f
                        drawLine(
                            color = SurfaceBorder.copy(alpha = 0.35f),
                            start = Offset(0f, h * frac),
                            end = Offset(w, h * frac),
                            strokeWidth = 1.dp.toPx(),
                        )
                        drawLine(
                            color = SurfaceBorder.copy(alpha = 0.35f),
                            start = Offset(w * frac, 0f),
                            end = Offset(w * frac, h),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }

                    for (i in 1 until points.size) {
                        val p0 = Offset(offsetX + points[i - 1].x * side, offsetY + points[i - 1].y * side)
                        val p1 = Offset(offsetX + points[i].x * side, offsetY + points[i].y * side)
                        val segColor = colorForPoint(points[i])
                        drawLine(
                            color = segColor,
                            start = p0,
                            end = p1,
                            strokeWidth = 4.2.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }

                    val first = points.first()
                    val last = points.last()
                    drawCircle(
                        color = EpixEmerald,
                        radius = 6.dp.toPx(),
                        center = Offset(offsetX + first.x * side, offsetY + first.y * side),
                    )
                    drawCircle(
                        color = HeartCrimson,
                        radius = 6.dp.toPx(),
                        center = Offset(offsetX + last.x * side, offsetY + last.y * side),
                    )
                }
            }

            // Floating Zoom Controls (+ / - / Reset) on the top-right of the map
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = SurfaceCard.copy(alpha = 0.92f),
                    modifier = Modifier
                        .size(34.dp)
                        .border(1.dp, SurfaceBorder, RoundedCornerShape(8.dp))
                        .clickable {
                            if (zoomDelta < 4) {
                                zoomDelta += 1
                                panTileOffsetX *= 2.0
                                panTileOffsetY *= 2.0
                            } else {
                                subZoomScale = (subZoomScale * 1.25f).coerceAtMost(2.5f)
                            }
                        },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("+", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = SurfaceCard.copy(alpha = 0.92f),
                    modifier = Modifier
                        .size(34.dp)
                        .border(1.dp, SurfaceBorder, RoundedCornerShape(8.dp))
                        .clickable {
                            if (subZoomScale > 1.15f) {
                                subZoomScale = 1.0f
                            } else if (zoomDelta > -3) {
                                zoomDelta -= 1
                                panTileOffsetX *= 0.5
                                panTileOffsetY *= 0.5
                            }
                        },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("−", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
                    }
                }
                if (zoomDelta != 0 || subZoomScale != 1f || panTileOffsetX != 0.0 || panTileOffsetY != 0.0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = SurfaceCard.copy(alpha = 0.92f),
                        modifier = Modifier
                            .size(34.dp)
                            .border(1.dp, GarminCyan, RoundedCornerShape(8.dp))
                            .clickable {
                                zoomDelta = 0
                                subZoomScale = 1f
                                panTileOffsetX = 0.0
                                panTileOffsetY = 0.0
                            },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("⟲", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = GarminCyan)
                        }
                    }
                }
            }

            // Legend Overlay at the bottom of the map
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = SurfaceCard.copy(alpha = 0.90f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(8.dp)
                    .border(1.dp, SurfaceBorder, RoundedCornerShape(10.dp)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StageLegendDot("Start", EpixEmerald)
                        StageLegendDot("Ziel", HeartCrimson)
                    }

                    val scaleText = when (selectedOverlay) {
                        RouteColorOverlay.PACE -> {
                            val slowMin = metricMax.roundToInt() / 60
                            val slowSec = metricMax.roundToInt() % 60
                            val fastMin = metricMin.roundToInt() / 60
                            val fastSec = metricMin.roundToInt() % 60
                            String.format("Pace: %d:%02d (Blau) ➔ %d:%02d /km (Rot)", slowMin, slowSec, fastMin, fastSec)
                        }
                        RouteColorOverlay.HR -> {
                            String.format("Herzfrequenz: %.0f bpm (Blau) ➔ %.0f bpm (Rot)", metricMin, metricMax)
                        }
                        RouteColorOverlay.GCT_BALANCE -> "Grün = 50/50% • Gelb/Rot = Asymmetrie"
                        else -> "${selectedOverlay.label}: ${formatMetric(metricMin)} ➔ ${formatMetric(metricMax)} ${selectedOverlay.unit}"
                    }

                    Text(
                        text = scaleText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = GarminCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Quick Tap for Fullscreen Pill on Map
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = SurfaceCardElevated.copy(alpha = 0.94f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .clickable { showFullscreenDialog = true },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text("🔍", fontSize = 11.sp)
                    Text("Großansicht", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = GarminCyan)
                }
            }
        }
    }

    if (showFullscreenDialog) {
        Dialog(
            onDismissRequest = { showFullscreenDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = BgDeepAmoled,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 16.dp, bottom = 12.dp, start = 12.dp, end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Header Bar with Activity Title, Stats, and Close Button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (activityName.isNotEmpty()) activityName else "GPS-Streckendetails",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (statsSummary.isNotEmpty()) {
                                Text(
                                    text = statsSummary,
                                    fontSize = 12.sp,
                                    color = GarminCyan,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = SurfaceCardElevated,
                            modifier = Modifier
                                .size(36.dp)
                                .clickable { showFullscreenDialog = false },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("✕", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            }
                        }
                    }

                    // Map Style Chips in Dialog
                    if (hasRealLatLon) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf(
                                0 to "🗺️ Straße (OSM)",
                                1 to "🏔️ Topo-Karte",
                                2 to "🌙 Dunkel (OSM)",
                                3 to "📐 Vektor",
                            ).forEach { (styleId, label) ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (mapStyle == styleId) GarminCyan.copy(alpha = 0.25f) else SurfaceCardElevated,
                                    modifier = Modifier.clickable { mapStyle = styleId },
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (mapStyle == styleId) GarminCyan else TextSecondary,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Route Color Overlay Chips in Dialog
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Overlay:",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextSecondary,
                        )
                        RouteColorOverlay.entries.forEach { overlay ->
                            val selected = selectedOverlay == overlay
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) EpixEmerald.copy(alpha = 0.24f) else SurfaceCardElevated,
                                modifier = Modifier.clickable { selectedOverlay = overlay },
                            ) {
                                Text(
                                    text = overlay.label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) EpixEmerald else TextSecondary,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }

                    // Fullscreen Canvas Box with Zoom & Pan Gestures
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (mapStyle in 0..1) Color(0xFFE8ECEF) else BgDeepAmoled)
                            .border(1.dp, SurfaceBorder, RoundedCornerShape(16.dp))
                            .pointerInput(zoom) {
                                detectTransformGestures { _, pan, gestureZoom, _ ->
                                    val baseTileSize = (minOf(size.width, size.height) * 0.56f).coerceAtLeast(220f) * subZoomScale
                                    panTileOffsetX = (panTileOffsetX - (pan.x / baseTileSize)).coerceIn(-8.0, 8.0)
                                    panTileOffsetY = (panTileOffsetY - (pan.y / baseTileSize)).coerceIn(-8.0, 8.0)

                                    val newScale = subZoomScale * gestureZoom
                                    if (newScale >= 1.65f && zoomDelta < 5) {
                                        zoomDelta += 1
                                        panTileOffsetX *= 2.0
                                        panTileOffsetY *= 2.0
                                        subZoomScale = 1.0f
                                    } else if (newScale <= 0.65f && zoomDelta > -3) {
                                        zoomDelta -= 1
                                        panTileOffsetX *= 0.5
                                        panTileOffsetY *= 0.5
                                        subZoomScale = 1.0f
                                    } else {
                                        subZoomScale = newScale.coerceIn(0.75f, 2.5f)
                                    }
                                }
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height

                            if (hasRealLatLon && mapStyle != 3) {
                                val tileSizePx = (minOf(w, h) * 0.56f).coerceAtLeast(220f) * subZoomScale
                                for (dx in -3..3) {
                                    for (dy in -3..3) {
                                        val tx = baseTx + dx
                                        val ty = baseTy + dy
                                        val key = "osm_free_v2/$useTopo/$zoom/$tx/$ty"
                                        val img = tileCache[key]
                                        val leftPx = (w / 2f) + ((tx.toDouble() - centerTileX) * tileSizePx).toFloat()
                                        val topPx = (h / 2f) + ((ty.toDouble() - centerTileY) * tileSizePx).toFloat()

                                        if (img != null) {
                                            drawImage(
                                                image = img,
                                                dstOffset = IntOffset(leftPx.roundToInt(), topPx.roundToInt()),
                                                dstSize = IntSize(tileSizePx.roundToInt() + 2, tileSizePx.roundToInt() + 2),
                                                colorFilter = if (mapStyle == 2) darkMapColorFilter else null,
                                            )
                                        } else {
                                            drawRect(
                                                color = SurfaceBorder.copy(alpha = 0.25f),
                                                topLeft = Offset(leftPx, topPx),
                                                size = Size(tileSizePx, tileSizePx),
                                                style = Stroke(width = 1.dp.toPx()),
                                            )
                                        }
                                    }
                                }

                                fun screenOffsetFor(pt: GpsPoint): Offset {
                                    val px = (w / 2f) + ((lonToTileX(pt.lon, zoom) - centerTileX) * tileSizePx).toFloat()
                                    val py = (h / 2f) + ((latToTileY(pt.lat, zoom) - centerTileY) * tileSizePx).toFloat()
                                    return Offset(px, py)
                                }

                                val casingPath = Path()
                                validPts.forEachIndexed { idx, pt ->
                                    val pos = screenOffsetFor(pt)
                                    if (idx == 0) casingPath.moveTo(pos.x, pos.y) else casingPath.lineTo(pos.x, pos.y)
                                }

                                drawPath(
                                    path = casingPath,
                                    color = Color(0xFF071324).copy(alpha = 0.85f),
                                    style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round),
                                )

                                for (i in 1 until validPts.size) {
                                    val p0 = screenOffsetFor(validPts[i - 1])
                                    val p1 = screenOffsetFor(validPts[i])
                                    val segColor = colorForPoint(validPts[i])
                                    drawLine(
                                        color = segColor,
                                        start = p0,
                                        end = p1,
                                        strokeWidth = 5.2.dp.toPx(),
                                        cap = StrokeCap.Round,
                                    )
                                }

                                val startPos = screenOffsetFor(validPts.first())
                                val endPos = screenOffsetFor(validPts.last())

                                drawCircle(color = Color.White, radius = 8.dp.toPx(), center = startPos)
                                drawCircle(color = EpixEmerald, radius = 6.dp.toPx(), center = startPos)

                                drawCircle(color = Color.White, radius = 8.dp.toPx(), center = endPos)
                                drawCircle(color = HeartCrimson, radius = 6.dp.toPx(), center = endPos)
                            }
                        }

                        // Floating Zoom Controls
                        Column(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = SurfaceCardElevated.copy(alpha = 0.94f),
                                modifier = Modifier
                                    .size(40.dp)
                                    .clickable {
                                        if (zoomDelta < 5) {
                                            zoomDelta += 1
                                            panTileOffsetX *= 2.0
                                            panTileOffsetY *= 2.0
                                            subZoomScale = 1.0f
                                        }
                                    },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("+", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = SurfaceCardElevated.copy(alpha = 0.94f),
                                modifier = Modifier
                                    .size(40.dp)
                                    .clickable {
                                        if (zoomDelta > -3) {
                                            zoomDelta -= 1
                                            panTileOffsetX *= 0.5
                                            panTileOffsetY *= 0.5
                                            subZoomScale = 1.0f
                                        }
                                    },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("−", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
                                }
                            }
                            if (zoomDelta != 0 || subZoomScale != 1f || panTileOffsetX != 0.0 || panTileOffsetY != 0.0) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = SurfaceCardElevated.copy(alpha = 0.94f),
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clickable {
                                            zoomDelta = 0
                                            subZoomScale = 1f
                                            panTileOffsetX = 0.0
                                            panTileOffsetY = 0.0
                                        },
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("⟲", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = GarminCyan)
                                    }
                                }
                            }
                        }

                        // Legend strip at bottom of Dialog
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SurfaceCard.copy(alpha = 0.94f),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(10.dp)
                                .border(1.dp, SurfaceBorder, RoundedCornerShape(12.dp)),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        StageLegendDot("Start", EpixEmerald)
                                        StageLegendDot("Ziel", HeartCrimson)
                                    }
                                    Text(
                                        text = "Zoom $zoom • Frei verschieben",
                                        fontSize = 11.sp,
                                        color = TextSecondary,
                                    )
                                }

                                val dialogScaleText = when (selectedOverlay) {
                                    RouteColorOverlay.PACE -> {
                                        val slowMin = metricMax.roundToInt() / 60
                                        val slowSec = metricMax.roundToInt() % 60
                                        val fastMin = metricMin.roundToInt() / 60
                                        val fastSec = metricMin.roundToInt() % 60
                                        String.format("Pace: %d:%02d /km (Blau) ➔ %d:%02d /km (Rot)", slowMin, slowSec, fastMin, fastSec)
                                    }
                                    RouteColorOverlay.HR -> {
                                        String.format("Herzfrequenz: %.0f bpm (Blau) ➔ %.0f bpm (Rot)", metricMin, metricMax)
                                    }
                                    RouteColorOverlay.GCT_BALANCE -> "Bodenkontaktzeit-Balance: Grün = 50/50% • Gelb/Rot = Abweichung"
                                    else -> "${selectedOverlay.label}: ${formatMetric(metricMin)} ${selectedOverlay.unit} (Blau) ➔ ${formatMetric(metricMax)} ${selectedOverlay.unit} (Rot)"
                                }

                                Text(
                                    text = dialogScaleText,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = GarminCyan,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun heatGradientColor(t: Float): Color {
    val clamped = t.coerceIn(0f, 1f)
    return when {
        clamped < 0.33f -> lerp(Zone2Blue, EpixEmerald, clamped / 0.33f)
        clamped < 0.66f -> lerp(EpixEmerald, SolarAmber, (clamped - 0.33f) / 0.33f)
        else -> lerp(SolarAmber, HeartCrimson, (clamped - 0.66f) / 0.34f)
    }
}

private fun lonToTileX(lon: Double, zoom: Int): Double {
    return ((lon + 180.0) / 360.0) * (1 shl zoom)
}

private fun latToTileY(lat: Double, zoom: Int): Double {
    val latRad = Math.toRadians(lat.coerceIn(-85.0, 85.0))
    return (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / Math.PI) / 2.0 * (1 shl zoom)
}

/**
 * Uses 100% free, API-key-free OpenStreetMap & OpenTopoMap servers (no CartoDB watermark!).
 */
private fun fetchFreeOsmTileBitmap(zoom: Int, x: Int, y: Int, topo: Boolean): ImageBitmap? {
    val urls = if (topo) {
        listOf(
            "https://a.tile.opentopomap.org/$zoom/$x/$y.png",
            "https://b.tile.opentopomap.org/$zoom/$x/$y.png",
            "https://tile.openstreetmap.org/$zoom/$x/$y.png",
        )
    } else {
        listOf(
            "https://tile.openstreetmap.org/$zoom/$x/$y.png",
            "https://tile.openstreetmap.de/$zoom/$x/$y.png",
        )
    }

    for (urlStr in urls) {
        val bmp = runCatching {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 7_000
                readTimeout = 7_000
                setRequestProperty("User-Agent", "GarminPulseAndroidApp/2.0 (https://openstreetmap.org)")
                setRequestProperty("Accept", "image/png,image/*;q=0.8")
            }
            if (conn.responseCode in 200..299) {
                conn.inputStream.use { stream ->
                    BitmapFactory.decodeStream(stream)?.asImageBitmap()
                }
            } else {
                null
            }
        }.getOrNull()
        if (bmp != null) return bmp
    }
    return null
}

// =========================================================================
// MODERN GOOGLE HEALTH / FITBIT MATERIAL-YOU COMPONENTS
// =========================================================================

private data class HeroRingDisplay(
    val title: String,
    val value: String,
    val sub: String,
    val progress: Float,
    val ringColor: Color,
)

private data class HeroSlotDisplay(
    val icon: ImageVector,
    val title: String,
    val value: String,
    val accentColor: Color,
)

fun heroMetricIcon(metric: HeroMetricType): ImageVector = when (metric) {
    HeroMetricType.STEPS -> Icons.AutoMirrored.Rounded.DirectionsWalk
    HeroMetricType.HEART_RATE -> Icons.Rounded.Favorite
    HeroMetricType.BODY_BATTERY -> Icons.Rounded.Bolt
    HeroMetricType.SLEEP -> Icons.Rounded.Bedtime
    HeroMetricType.CALORIES -> Icons.Rounded.LocalFireDepartment
    HeroMetricType.FLOORS -> Icons.Rounded.Stairs
    HeroMetricType.READINESS -> Icons.Rounded.TrackChanges
    HeroMetricType.HRV -> Icons.Rounded.MonitorHeart
    HeroMetricType.STRESS -> Icons.Rounded.SelfImprovement
    HeroMetricType.INTENSITY_MINUTES -> Icons.Rounded.Timer
    HeroMetricType.DISTANCE -> Icons.Rounded.Route
}

fun heroMetricAccent(metric: HeroMetricType): Color = when (metric) {
    HeroMetricType.STEPS -> EpixEmerald
    HeroMetricType.HEART_RATE -> HeartCrimson
    HeroMetricType.BODY_BATTERY -> GarminCyan
    HeroMetricType.SLEEP -> SleepIndigo
    HeroMetricType.CALORIES -> SolarAmber
    HeroMetricType.FLOORS -> GarminCyan
    HeroMetricType.READINESS -> EpixEmerald
    HeroMetricType.HRV -> HrvViolet
    HeroMetricType.STRESS -> StressOrange
    HeroMetricType.INTENSITY_MINUTES -> SolarAmber
    HeroMetricType.DISTANCE -> GarminBlue
}

private fun getHeroRingDisplay(
    metric: HeroMetricType,
    today: DailyHealthSummary,
    isHistoryDay: Boolean,
    isLight: Boolean,
): HeroRingDisplay {
    return when (metric) {
        HeroMetricType.STEPS -> HeroRingDisplay(
            title = "Schritte",
            value = String.format("%,d", today.steps).replace(',', ' '),
            sub = "von ${String.format("%,d", today.stepGoal).replace(',', ' ')}",
            progress = (today.steps.toFloat() / today.stepGoal.coerceAtLeast(1).toFloat()).coerceIn(0.04f, 1f),
            ringColor = if (isLight) Color(0xFF00897B) else Color(0xFF1DE9B6),
        )
        HeroMetricType.CALORIES -> HeroRingDisplay(
            title = "Aktiv-Kalorien",
            value = String.format("%,d", today.activeCalories).replace(',', ' '),
            sub = "Gesamt ${today.totalCalories} kcal",
            progress = (today.activeCalories.toFloat() / 700f).coerceIn(0.04f, 1f),
            ringColor = if (isLight) Color(0xFFD97706) else Color(0xFFFFB300),
        )
        HeroMetricType.BODY_BATTERY -> {
            val bbVal = if (isHistoryDay && today.bodyBatteryAtWake > 0) today.bodyBatteryAtWake else today.bodyBatteryCurrent
            HeroRingDisplay(
                title = "Body Battery",
                value = if (isHistoryDay) "${today.bodyBatteryLow}–${today.bodyBatteryHigh}" else "$bbVal",
                sub = "von 100",
                progress = (bbVal.toFloat() / 100f).coerceIn(0.04f, 1f),
                ringColor = if (isLight) Color(0xFF0088CC) else Color(0xFF00D2FF),
            )
        }
        HeroMetricType.SLEEP -> HeroRingDisplay(
            title = "Schlafindex",
            value = "${today.sleepScore}",
            sub = "${today.sleepDurationMinutes / 60}h ${today.sleepDurationMinutes % 60}m",
            progress = (today.sleepScore.toFloat() / 100f).coerceIn(0.04f, 1f),
            ringColor = if (isLight) Color(0xFF3F51B5) else Color(0xFF536DFE),
        )
        HeroMetricType.READINESS -> HeroRingDisplay(
            title = "Bereitschaft",
            value = "${today.trainingReadinessScore}",
            sub = "von 100 • ${today.readinessLabel}",
            progress = (today.trainingReadinessScore.toFloat() / 100f).coerceIn(0.04f, 1f),
            ringColor = if (isLight) Color(0xFF00A854) else Color(0xFF00E676),
        )
        HeroMetricType.HRV -> HeroRingDisplay(
            title = "HRV Nächtlich",
            value = "${today.hrvNightlyAvg} ms",
            sub = "Baseline ${today.hrvBaselineBalancedLow}–${today.hrvBaselineBalancedUpper} ms",
            progress = (today.hrvNightlyAvg.toFloat() / 80f).coerceIn(0.04f, 1f),
            ringColor = if (isLight) Color(0xFF7C3AED) else Color(0xFFB388FF),
        )
        HeroMetricType.INTENSITY_MINUTES -> {
            val intMins = today.moderateIntensityMinutes + today.vigorousIntensityMinutes * 2
            HeroRingDisplay(
                title = "Intensität",
                value = "$intMins min",
                sub = "Wochenziel 150 min",
                progress = (intMins.toFloat() / 150f).coerceIn(0.04f, 1f),
                ringColor = if (isLight) Color(0xFFEA580C) else Color(0xFFFF6D00),
            )
        }
        HeroMetricType.DISTANCE -> HeroRingDisplay(
            title = "Tagesdistanz",
            value = String.format("%.2f km", today.dailyDistanceMeters / 1000f),
            sub = "Schritte & Läufe",
            progress = ((today.dailyDistanceMeters / 1000f) / 10f).coerceIn(0.04f, 1f),
            ringColor = if (isLight) Color(0xFF1565C0) else Color(0xFF1E88E5),
        )
        HeroMetricType.STRESS -> HeroRingDisplay(
            title = "Ø Stresslevel",
            value = "${today.stressAvg}",
            sub = "von 100 • ${today.formattedStressQualifier}",
            progress = (today.stressAvg.toFloat() / 100f).coerceIn(0.04f, 1f),
            ringColor = if (isLight) Color(0xFFEA580C) else Color(0xFFFF6D00),
        )
        HeroMetricType.FLOORS -> HeroRingDisplay(
            title = "Stockwerke",
            value = "${today.floorsAscended.roundToInt()}",
            sub = "von 10 Etagen",
            progress = (today.floorsAscended / 10f).coerceIn(0.04f, 1f),
            ringColor = if (isLight) Color(0xFF0088CC) else Color(0xFF00D2FF),
        )
        HeroMetricType.HEART_RATE -> HeroRingDisplay(
            title = "Ruhepuls",
            value = "${today.restingHeartRate} bpm",
            sub = "Max heute ${today.maxHeartRate} bpm",
            progress = (today.restingHeartRate.toFloat() / 100f).coerceIn(0.04f, 1f),
            ringColor = if (isLight) Color(0xFFE11D48) else Color(0xFFFF4081),
        )
    }
}

private fun getHeroSlotDisplay(
    metric: HeroMetricType,
    today: DailyHealthSummary,
    isHistoryDay: Boolean,
): HeroSlotDisplay {
    val icon = heroMetricIcon(metric)
    val accent = heroMetricAccent(metric)
    return when (metric) {
        HeroMetricType.HEART_RATE -> HeroSlotDisplay(
            icon = icon,
            title = "Herzfrequenz",
            value = "${today.restingHeartRate} – ${today.maxHeartRate} bpm",
            accentColor = accent,
        )
        HeroMetricType.BODY_BATTERY -> {
            val bbVal = if (isHistoryDay && today.bodyBatteryAtWake > 0) today.bodyBatteryAtWake else today.bodyBatteryCurrent
            val bbText = if (isHistoryDay) "${today.bodyBatteryLow}–${today.bodyBatteryHigh}" else "$bbVal / 100"
            HeroSlotDisplay(
                icon = icon,
                title = "Body Battery • ${today.floorsAscended.roundToInt()} Etagen",
                value = bbText,
                accentColor = accent,
            )
        }
        HeroMetricType.SLEEP -> {
            val sleepHrs = today.sleepDurationMinutes / 60
            val sleepMins = today.sleepDurationMinutes % 60
            HeroSlotDisplay(
                icon = icon,
                title = "Hauptschlaf (Score ${today.sleepScore})",
                value = "$sleepHrs h $sleepMins min",
                accentColor = accent,
            )
        }
        HeroMetricType.STEPS -> HeroSlotDisplay(
            icon = icon,
            title = "Schritte",
            value = "${String.format(java.util.Locale.GERMANY, "%,d", today.steps)} von ${String.format(java.util.Locale.GERMANY, "%,d", today.stepGoal)}",
            accentColor = accent,
        )
        HeroMetricType.CALORIES -> HeroSlotDisplay(
            icon = icon,
            title = "Kalorien (Aktiv / Gesamt)",
            value = "${today.activeCalories} / ${today.totalCalories} kcal",
            accentColor = accent,
        )
        HeroMetricType.READINESS -> HeroSlotDisplay(
            icon = icon,
            title = "Trainingsbereitschaft",
            value = "${today.trainingReadinessScore} / 100",
            accentColor = accent,
        )
        HeroMetricType.HRV -> HeroSlotDisplay(
            icon = icon,
            title = "HRV Nächtlich (${today.hrvStatus})",
            value = "${today.hrvNightlyAvg} ms (Ø ${today.hrvWeeklyAvg} ms)",
            accentColor = accent,
        )
        HeroMetricType.STRESS -> HeroSlotDisplay(
            icon = icon,
            title = "Stresslevel (${today.formattedStressQualifier})",
            value = "${today.stressAvg} / 100 Ø",
            accentColor = accent,
        )
        HeroMetricType.FLOORS -> HeroSlotDisplay(
            icon = icon,
            title = "Stockwerke erstiegen",
            value = "${today.floorsAscended.roundToInt()} Etagen",
            accentColor = accent,
        )
        HeroMetricType.INTENSITY_MINUTES -> {
            val totalInt = today.moderateIntensityMinutes + today.vigorousIntensityMinutes * 2
            HeroSlotDisplay(
                icon = icon,
                title = "Intensitätsminuten",
                value = "$totalInt von 150 min",
                accentColor = accent,
            )
        }
        HeroMetricType.DISTANCE -> HeroSlotDisplay(
            icon = icon,
            title = "Tagesdistanz",
            value = String.format("%.2f km", today.dailyDistanceMeters / 1000f),
            accentColor = accent,
        )
    }
}

@Composable
fun GoogleHealthHeroTopSection(
    today: DailyHealthSummary,
    heroConfig: HeroSectionConfig,
    isHistoryDay: Boolean = false,
    onConfigureClick: () -> Unit,
    onMetricClick: (HeroMetricType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isLight = GarminThemeState.isLightMode
    val ringTrackColor = if (isLight) Color(0xFFDCE4EC) else Color(0xFF1E293B)
    val ringData = getHeroRingDisplay(heroConfig.ringMetric, today, isHistoryDay, isLight)

    val slot1 = getHeroSlotDisplay(heroConfig.slot1Metric, today, isHistoryDay)
    val slot2 = getHeroSlotDisplay(heroConfig.slot2Metric, today, isHistoryDay)
    val slot3 = getHeroSlotDisplay(heroConfig.slot3Metric, today, isHistoryDay)

    Box(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left: Large Configured Circular Hero Ring
            Box(
                modifier = Modifier
                    .size(156.dp)
                    .clip(CircleShape)
                    .clickable { onMetricClick(heroConfig.ringMetric) },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.size(144.dp)) {
                    val strokeW = 16.dp.toPx()
                    drawArc(
                        color = ringTrackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = ringData.ringColor,
                        startAngle = 135f,
                        sweepAngle = 270f * ringData.progress,
                        useCenter = false,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round),
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = ringData.title,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextSecondary,
                        maxLines = 1,
                    )
                    Text(
                        text = ringData.value,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextPrimary,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                    )
                    Text(
                        text = ringData.sub,
                        fontSize = 10.sp,
                        color = TextSecondary,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                    )
                }
            }

            // Right: 3 Unified Calm Metric Tiles
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                listOf(
                    heroConfig.slot1Metric to slot1,
                    heroConfig.slot2Metric to slot2,
                    heroConfig.slot3Metric to slot3,
                ).forEach { (metric, display) ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SurfaceCard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(0.5.dp, SurfaceBorder, RoundedCornerShape(20.dp))
                            .clickable { onMetricClick(metric) },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(display.accentColor.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = display.icon,
                                    contentDescription = null,
                                    tint = display.accentColor,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = display.title,
                                    fontSize = 11.sp,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = display.value,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Small, subtle tune button in top-left corner
        Surface(
            shape = CircleShape,
            color = SurfaceCard,
            modifier = Modifier
                .align(Alignment.TopStart)
                .size(30.dp)
                .border(0.5.dp, SurfaceBorder, CircleShape)
                .clickable { onConfigureClick() },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = "Hero-Bereich anpassen",
                    tint = TextSecondary,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
    }
}

@Composable
fun HeroSectionConfigDialog(
    initialConfig: HeroSectionConfig,
    onDismiss: () -> Unit,
    onSave: (HeroSectionConfig) -> Unit,
) {
    var ring by remember { mutableStateOf(initialConfig.ringMetric) }
    var slot1 by remember { mutableStateOf(initialConfig.slot1Metric) }
    var slot2 by remember { mutableStateOf(initialConfig.slot2Metric) }
    var slot3 by remember { mutableStateOf(initialConfig.slot3Metric) }

    val allMetrics = HeroMetricType.values().toList()

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = SurfaceCard,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Hero-Bereich anpassen",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                    )
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Schließen",
                        tint = TextSecondary,
                        modifier = Modifier
                            .size(20.dp)
                            .clickable { onDismiss() },
                    )
                }

                Text(
                    text = "Bestimme selbst, welche Werte im großen Kreis und in den 3 Kacheln oben im Tab angezeigt werden:",
                    fontSize = 12.sp,
                    color = TextSecondary,
                )

                // 1. Ring Metric
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("1. Großer Kreis (Hauptanzeige)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = GarminCyan)
                    MetricSelectionRow(selected = ring, options = allMetrics, onSelect = { ring = it })
                }

                // 2. Slot 1
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("2. Kachel 1 (Oben)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    MetricSelectionRow(selected = slot1, options = allMetrics, onSelect = { slot1 = it })
                }

                // 3. Slot 2
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("3. Kachel 2 (Mitte)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    MetricSelectionRow(selected = slot2, options = allMetrics, onSelect = { slot2 = it })
                }

                // 4. Slot 3
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("4. Kachel 3 (Unten)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    MetricSelectionRow(selected = slot3, options = allMetrics, onSelect = { slot3 = it })
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = {
                            ring = HeroMetricType.STEPS
                            slot1 = HeroMetricType.HEART_RATE
                            slot2 = HeroMetricType.BODY_BATTERY
                            slot3 = HeroMetricType.SLEEP
                        }
                    ) {
                        Text("Standard", color = TextMuted, fontSize = 12.sp)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = onDismiss) {
                            Text("Abbrechen", color = TextSecondary, fontSize = 13.sp)
                        }
                        Button(
                            onClick = {
                                onSave(HeroSectionConfig(ring, slot1, slot2, slot3))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = GarminCyan),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text("Speichern", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricSelectionRow(
    selected: HeroMetricType,
    options: List<HeroMetricType>,
    onSelect: (HeroMetricType) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        options.forEach { opt ->
            val isSel = opt == selected
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isSel) GarminCyan.copy(alpha = if (GarminThemeState.isLightMode) 0.15f else 0.25f) else SurfaceCardElevated,
                modifier = Modifier
                    .border(
                        width = if (isSel) 1.5.dp else 0.5.dp,
                        color = if (isSel) GarminCyan else SurfaceBorder,
                        shape = RoundedCornerShape(12.dp),
                    )
                    .clickable { onSelect(opt) },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = heroMetricIcon(opt),
                        contentDescription = null,
                        tint = if (isSel) GarminCyan else TextSecondary,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = opt.title,
                        fontSize = 11.sp,
                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSel) GarminCyan else TextPrimary,
                    )
                }
            }
        }
    }
}

enum class MiniChartStyle {
    LINE_WITH_TARGET_BAND,
    ROUNDED_PILL_BARS,
    MIN_MAX_RANGE_PILLS,
}

@Composable
fun GoogleHealthWideMetricCard(
    title: String,
    mainValue: String,
    unit: String = "",
    subtitle: String,
    statusBadgeText: String? = null,
    statusBadgeColor: Color = EpixEmerald,
    accentColor: Color,
    weekValues: List<Float>,
    weekSecondaryValues: List<Float>? = null,
    weekdayLetters: List<String> = listOf("S", "M", "D", "M", "D", "F", "S"),
    chartStyle: MiniChartStyle = MiniChartStyle.LINE_WITH_TARGET_BAND,
    targetRangeLow: Float? = null,
    targetRangeHigh: Float? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = SurfaceCard,
        modifier = modifier
            .fillMaxWidth()
            .border(0.5.dp, SurfaceBorder, RoundedCornerShape(24.dp))
            .clickable { onClick() },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left Column: Title, Large Number, Subtitle / Status Pill
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = mainValue,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextPrimary,
                        maxLines = 1,
                    )
                    if (unit.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = unit,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextSecondary,
                            modifier = Modifier.padding(bottom = 3.dp),
                            maxLines = 1,
                        )
                    }
                }
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!statusBadgeText.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = statusBadgeColor.copy(alpha = 0.16f),
                    ) {
                        Text(
                            text = statusBadgeText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = statusBadgeColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            // Right Column: 7-Day Mini Sparkline / Pill Bars + Weekday Letters (S M D M D F S)
            val vals = if (weekValues.isEmpty()) listOf(0f) else weekValues.takeLast(7)
            val secVals = weekSecondaryValues?.takeLast(7)
            val letters = weekdayLetters.takeLast(vals.size.coerceAtLeast(1))

            Column(
                modifier = Modifier.width(138.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    val count = vals.size.coerceAtLeast(1)
                    val slotW = w / count

                    when (chartStyle) {
                        MiniChartStyle.LINE_WITH_TARGET_BAND -> {
                            val low = targetRangeLow
                            val high = targetRangeHigh
                            val hasTarget = low != null && high != null && high > low
                            val rawMin = vals.minOrNull() ?: 0f
                            val rawMax = vals.maxOrNull() ?: 100f

                            val minV = if (hasTarget) minOf(rawMin, low) - 3f else rawMin - 2f
                            val maxV = if (hasTarget) maxOf(rawMax, high) + 3f else rawMax + 2f
                            val span = (maxV - minV).coerceAtLeast(1f)

                            // Target range band: either physiological corridor or center guide
                            if (hasTarget) {
                                val topY = (1f - ((high - minV) / span).coerceIn(0.04f, 0.96f)) * h
                                val bottomY = (1f - ((low - minV) / span).coerceIn(0.04f, 0.96f)) * h
                                val bandHeight = (bottomY - topY).coerceAtLeast(4.dp.toPx())
                                drawRoundRect(
                                    color = accentColor.copy(alpha = 0.16f),
                                    topLeft = Offset(0f, topY),
                                    size = Size(w, bandHeight),
                                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                                )
                            } else {
                                drawRoundRect(
                                    color = accentColor.copy(alpha = 0.13f),
                                    topLeft = Offset(0f, h * 0.18f),
                                    size = Size(w, h * 0.64f),
                                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                                )
                            }

                            val pts = vals.mapIndexed { idx, v ->
                                val x = idx * slotW + slotW / 2f
                                val y = (1f - ((v - minV) / span).coerceIn(0.08f, 0.92f)) * h
                                Offset(x, y)
                            }

                            for (i in 0 until pts.size - 1) {
                                drawLine(
                                    color = accentColor,
                                    start = pts[i],
                                    end = pts[i + 1],
                                    strokeWidth = 2.2.dp.toPx(),
                                    cap = StrokeCap.Round,
                                )
                            }

                            pts.forEachIndexed { idx, pt ->
                                drawCircle(
                                    color = SurfaceCard,
                                    radius = 4.5.dp.toPx(),
                                    center = pt,
                                )
                                drawCircle(
                                    color = accentColor,
                                    radius = if (idx == pts.lastIndex) 3.8.dp.toPx() else 2.8.dp.toPx(),
                                    center = pt,
                                )
                            }
                        }

                        MiniChartStyle.ROUNDED_PILL_BARS -> {
                            val maxV = (vals.maxOrNull() ?: 100f).coerceAtLeast(1f) * 1.1f
                            val pillW = (slotW * 0.58f).coerceIn(6.dp.toPx(), 14.dp.toPx())
                            val radius = CornerRadius(pillW / 2f, pillW / 2f)

                            // Top reference line
                            drawLine(
                                color = accentColor.copy(alpha = 0.25f),
                                start = Offset(0f, 4.dp.toPx()),
                                end = Offset(w, 4.dp.toPx()),
                                strokeWidth = 1.5.dp.toPx(),
                            )

                            vals.forEachIndexed { idx, v ->
                                val barH = ((v / maxV).coerceIn(0.18f, 1f)) * (h - 6.dp.toPx())
                                val leftX = idx * slotW + (slotW - pillW) / 2f
                                val topY = h - barH
                                drawRoundRect(
                                    color = if (idx == vals.lastIndex) accentColor else accentColor.copy(alpha = 0.72f),
                                    topLeft = Offset(leftX, topY),
                                    size = Size(pillW, barH),
                                    cornerRadius = radius,
                                )
                            }
                        }

                        MiniChartStyle.MIN_MAX_RANGE_PILLS -> {
                            val pillW = (slotW * 0.44f).coerceIn(5.dp.toPx(), 10.dp.toPx())
                            val radius = CornerRadius(pillW / 2f, pillW / 2f)

                            vals.forEachIndexed { idx, highV ->
                                val lowV = secVals?.getOrNull(idx) ?: (highV * 0.3f)
                                val topY = h * (1f - (highV / 100f).coerceIn(0.15f, 0.95f))
                                val botY = h * (1f - (lowV / 100f).coerceIn(0.05f, 0.85f))
                                val barH = (botY - topY).coerceAtLeast(10.dp.toPx())
                                val cx = idx * slotW + slotW / 2f

                                drawRoundRect(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(accentColor.copy(alpha = 0.90f), accentColor.copy(alpha = 0.35f)),
                                        startY = topY,
                                        endY = topY + barH,
                                    ),
                                    topLeft = Offset(cx - pillW / 2f, topY),
                                    size = Size(pillW, barH),
                                    cornerRadius = radius,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    letters.forEachIndexed { idx, letter ->
                        val isLast = idx == letters.lastIndex
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(if (isLast) accentColor.copy(alpha = 0.2f) else Color.Transparent),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = letter,
                                fontSize = 10.sp,
                                fontWeight = if (isLast) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (isLast) accentColor else TextSecondary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GoogleHealthWeekActivityStrip(
    recentDates: List<String>,
    activityDates: Set<String>,
    modifier: Modifier = Modifier,
) {
    val isLight = GarminThemeState.isLightMode
    val activeBubbleColor = if (isLight) Color(0xFF00897B) else Color(0xFF00BFA5)
    val dotBg = if (isLight) Color(0xFFDCE4EC) else Color(0xFF26334D)

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = SurfaceCard,
        modifier = modifier
            .fillMaxWidth()
            .border(0.5.dp, SurfaceBorder, RoundedCornerShape(24.dp)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            recentDates.takeLast(7).forEachIndexed { idx, dateStr ->
                val hasWorkout = activityDates.contains(dateStr)
                val isToday = idx == recentDates.takeLast(7).lastIndex
                val weekdayChar = runCatching {
                    when (java.time.LocalDate.parse(dateStr).dayOfWeek) {
                        java.time.DayOfWeek.MONDAY -> "M"
                        java.time.DayOfWeek.TUESDAY -> "D"
                        java.time.DayOfWeek.WEDNESDAY -> "M"
                        java.time.DayOfWeek.THURSDAY -> "D"
                        java.time.DayOfWeek.FRIDAY -> "F"
                        java.time.DayOfWeek.SATURDAY -> "S"
                        java.time.DayOfWeek.SUNDAY -> "S"
                        else -> "T"
                    }
                }.getOrDefault("T")

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (hasWorkout) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(activeBubbleColor),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.DirectionsRun,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(38.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(dotBg)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(if (isToday) activeBubbleColor.copy(alpha = 0.2f) else Color.Transparent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = weekdayChar,
                            fontSize = 11.sp,
                            fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.Medium,
                            color = if (isToday) activeBubbleColor else TextSecondary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PolarRunningIndexCard(
    runningIndex: Int,
    rating: String,
    paceFormatted: String,
    elevationGainMeters: Int,
    avgHeartRate: Int,
    modifier: Modifier = Modifier,
) {
    // Exact age-group M 35–39 tier index (0..4) & matching color so dot and badge always match the segment!
    val tierColors = listOf(
        HeartCrimson,  // 0: <44 Niedrig / Moderat
        StressOrange,  // 1: 44–48 Befriedigend
        SolarAmber,    // 2: 49–53 Gut
        EpixEmerald,   // 3: 54–58 Sehr gut
        HrvViolet,     // 4: 59+ Ausgezeichnet / Elite
    )
    val (activeTierIdx, inSegmentFraction) = when {
        runningIndex < 44 -> 0 to ((runningIndex - 36f) / 8f).coerceIn(0.15f, 0.85f)
        runningIndex <= 48 -> 1 to ((runningIndex - 44f) / 4f).coerceIn(0.15f, 0.85f)
        runningIndex <= 53 -> 2 to ((runningIndex - 49f) / 4f).coerceIn(0.15f, 0.85f)
        runningIndex <= 58 -> 3 to ((runningIndex - 54f) / 4f).coerceIn(0.18f, 0.85f)
        else -> 4 to ((runningIndex - 59f) / 8f).coerceIn(0.15f, 0.88f)
    }
    val activeTierColor = tierColors[activeTierIdx]

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = SurfaceCard,
        modifier = modifier
            .fillMaxWidth()
            .border(0.5.dp, SurfaceBorder, RoundedCornerShape(24.dp)),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Top Header Row: Clean Title on Left + Rating Badge on Right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Polar Running Index",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = activeTierColor.copy(alpha = 0.16f),
                ) {
                    Text(
                        text = "$rating (M 35–39)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = activeTierColor,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }

            // Middle Row: Big Score on Left + Conversational Explanation on Right with weight(1f)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$runningIndex",
                        fontSize = 38.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextPrimary,
                    )
                    Text(
                        text = "Index-Score",
                        fontSize = 11.sp,
                        color = TextSecondary,
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Deine Laufökonomie in dieser Einheit",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                    )
                    Text(
                        text = "Berechnet aus Ø Pace ($paceFormatted), Steigung (+${elevationGainMeters} m) und Herzfrequenz ($avgHeartRate bpm).",
                        fontSize = 12.sp,
                        color = TextSecondary,
                        lineHeight = 16.sp,
                    )
                }
            }

            // Visual 5-Zone Scale Bar where the marker pin sits inside activeTierIdx with activeTierColor!
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp)
            ) {
                val w = size.width
                val barH = 8.dp.toPx()
                val cy = size.height / 2f
                val gap = 4.dp.toPx()
                val segW = (w - gap * 4f) / 5f

                for (i in 0..4) {
                    val alpha = if (i == activeTierIdx) 0.95f else 0.55f
                    drawRoundRect(
                        color = tierColors[i].copy(alpha = alpha),
                        topLeft = Offset(i * (segW + gap), cy - barH / 2f),
                        size = Size(segW, barH),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    )
                }

                // Exact marker position inside activeTierIdx segment, colored with activeTierColor!
                val segStartX = activeTierIdx * (segW + gap)
                val markerX = segStartX + inSegmentFraction * segW
                drawCircle(
                    color = SurfaceCard,
                    radius = 8.5.dp.toPx(),
                    center = Offset(markerX, cy),
                )
                drawCircle(
                    color = activeTierColor,
                    radius = 6.dp.toPx(),
                    center = Offset(markerX, cy),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("<44 Moderat", fontSize = 10.sp, color = if (activeTierIdx == 0) HeartCrimson else TextMuted)
                Text("44–48 Befr.", fontSize = 10.sp, color = if (activeTierIdx == 1) StressOrange else TextMuted)
                Text("49–53 Gut", fontSize = 10.sp, color = if (activeTierIdx == 2) SolarAmber else TextSecondary, fontWeight = FontWeight.SemiBold)
                Text("54–58 Sehr gut", fontSize = 10.sp, color = if (activeTierIdx == 3) EpixEmerald else TextSecondary, fontWeight = FontWeight.SemiBold)
                Text("59+ Elite", fontSize = 10.sp, color = if (activeTierIdx == 4) HrvViolet else TextSecondary, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun Vo2MaxGaugeCard(
    vo2Max: Float,
    lthrBpm: Int = 166,
    lthrPaceFormatted: String = "4:59 /km",
    modifier: Modifier = Modifier,
) {
    // Standard Cooper / Firstbeat classification for Men 30–39:
    // <35: Niedrig
    // 35–40: Moderat
    // 41–45: Gut
    // 46–51: Ausgezeichnet (Top 25% - User sits comfortably here at 47.3!)
    // >51: Überlegen / Elite
    val tierColors = listOf(
        HeartCrimson,  // 0: <35 Niedrig
        StressOrange,  // 1: 35–40 Moderat
        SolarAmber,    // 2: 41–45 Gut
        EpixEmerald,   // 3: 46–51 Ausgezeichnet
        HrvViolet,     // 4: >51 Überlegen
    )
    val (activeTierIdx, inSegmentFraction) = when {
        vo2Max < 35f -> 0 to ((vo2Max - 25f) / 10f).coerceIn(0.15f, 0.85f)
        vo2Max <= 40f -> 1 to ((vo2Max - 35f) / 5f).coerceIn(0.15f, 0.85f)
        vo2Max <= 45f -> 2 to ((vo2Max - 40f) / 5f).coerceIn(0.15f, 0.85f)
        vo2Max <= 51f -> 3 to ((vo2Max - 45f) / 6f).coerceIn(0.18f, 0.85f)
        else -> 4 to ((vo2Max - 51f) / 8f).coerceIn(0.15f, 0.88f)
    }
    val activeTierColor = tierColors[activeTierIdx]
    val ratingText = when (activeTierIdx) {
        0 -> "Niedrig"
        1 -> "Moderat"
        2 -> "Gut"
        3 -> "Ausgezeichnet (Top 25%)"
        else -> "Überlegen / Elite"
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = SurfaceCard,
        modifier = modifier
            .fillMaxWidth()
            .border(0.5.dp, SurfaceBorder, RoundedCornerShape(24.dp)),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header: Clean title on Left + Single Rating Badge on Right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "VO2max (Firstbeat)",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = activeTierColor.copy(alpha = 0.16f),
                ) {
                    Text(
                        text = "$ratingText • M 35–39",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = activeTierColor,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }

            // Big Score + Description
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = String.format(java.util.Locale.GERMANY, "%.1f", vo2Max),
                        fontSize = 38.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextPrimary,
                    )
                    Text(
                        text = "ml/kg/min",
                        fontSize = 11.sp,
                        color = TextSecondary,
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Deine aerobe Kapazität",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                    )
                    Text(
                        text = "Deine VO2max liegt in den oberen 25 % für deine Alters- und Geschlechtsgruppe (Laktatschwelle: $lthrBpm bpm • $lthrPaceFormatted).",
                        fontSize = 12.sp,
                        color = TextSecondary,
                        lineHeight = 16.sp,
                    )
                }
            }

            // Visual 5-Zone Scale Bar
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp)
            ) {
                val w = size.width
                val barH = 8.dp.toPx()
                val cy = size.height / 2f
                val gap = 4.dp.toPx()
                val segW = (w - gap * 4f) / 5f

                for (i in 0..4) {
                    val alpha = if (i == activeTierIdx) 0.95f else 0.55f
                    drawRoundRect(
                        color = tierColors[i].copy(alpha = alpha),
                        topLeft = Offset(i * (segW + gap), cy - barH / 2f),
                        size = Size(segW, barH),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    )
                }

                val segStartX = activeTierIdx * (segW + gap)
                val markerX = segStartX + inSegmentFraction * segW
                drawCircle(
                    color = SurfaceCard,
                    radius = 8.5.dp.toPx(),
                    center = Offset(markerX, cy),
                )
                drawCircle(
                    color = activeTierColor,
                    radius = 6.dp.toPx(),
                    center = Offset(markerX, cy),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("<35 Niedrig", fontSize = 10.sp, color = if (activeTierIdx == 0) HeartCrimson else TextMuted)
                Text("35–40 Mod.", fontSize = 10.sp, color = if (activeTierIdx == 1) StressOrange else TextMuted)
                Text("41–45 Gut", fontSize = 10.sp, color = if (activeTierIdx == 2) SolarAmber else TextSecondary, fontWeight = FontWeight.SemiBold)
                Text("46–51 Ausgez.", fontSize = 10.sp, color = if (activeTierIdx == 3) EpixEmerald else TextSecondary, fontWeight = FontWeight.SemiBold)
                Text(">51 Elite", fontSize = 10.sp, color = if (activeTierIdx == 4) HrvViolet else TextSecondary, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

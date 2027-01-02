package com.example.garminpulse.ui.main

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.garminpulse.data.GarminActivity
import com.example.garminpulse.theme.EpixEmerald
import com.example.garminpulse.theme.GarminCyan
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
import java.time.LocalDate
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

data class RdMetricEvaluation(
    val label: String,
    val formattedValue: String,
    val ratingLabel: String,
    val ratingColor: Color,
    val deltaText: String?,
    val deltaColor: Color,
)

data class RunningDynamicsSummary(
    val runCount: Int,
    val firstDateLabel: String,
    val lastDateLabel: String,
    val usedFallbackAll: Boolean,
    val runs: List<GarminActivity>,
    val cards: List<RdMetricEvaluation>,
    val evaluationInsight: String,
)

private fun fmtShortDateDe(iso: String): String {
    val d = runCatching { LocalDate.parse(iso.take(10)) }.getOrNull() ?: return iso.takeLast(5)
    return String.format(Locale.US, "%02d.%02d.", d.dayOfMonth, d.monthValue)
}

private fun avgOf(vals: List<Float>): Float? =
    if (vals.isEmpty()) null else vals.average().toFloat()

private fun recentVsEarlierDelta(vals: List<Float>): Float? {
    if (vals.size < 4) return null
    val recentCount = minOf(5, vals.size / 2)
    val recent = vals.takeLast(recentCount)
    val earlier = vals.dropLast(recentCount)
    if (earlier.isEmpty()) return null
    return (recent.average() - earlier.average()).toFloat()
}

private fun cadenceRating(spm: Float): Pair<String, Color> = when {
    spm >= 183f -> "Elite" to HrvViolet
    spm >= 174f -> "Gut" to EpixEmerald
    spm >= 164f -> "Mittel" to StressOrange
    else -> "Niedrig" to HeartCrimson
}

private fun gctRating(ms: Float): Pair<String, Color> = when {
    ms < 208f -> "Elite" to HrvViolet
    ms < 240f -> "Gut" to GarminCyan
    ms < 272f -> "Mittel" to EpixEmerald
    ms < 305f -> "Hoch" to StressOrange
    else -> "Lang" to HeartCrimson
}

private fun balanceRating(leftPct: Float): Pair<String, Color> {
    val diff = abs(leftPct - 50f)
    return when {
        diff <= 0.7f -> "Symmetrisch" to EpixEmerald
        diff <= 1.5f -> (if (leftPct > 50f) "Leicht L" else "Leicht R") to SolarAmber
        else -> "Asymmetrisch" to HeartCrimson
    }
}

private fun vertRatioRating(pct: Float): Pair<String, Color> = when {
    pct < 6.1f -> "Exzellent" to HrvViolet
    pct < 7.4f -> "Gut" to GarminCyan
    pct < 8.6f -> "Mittel" to EpixEmerald
    pct < 10.1f -> "Hoch" to StressOrange
    else -> "Niedr. Eff." to HeartCrimson
}

private fun vertOscRating(cm: Float): Pair<String, Color> = when {
    cm < 6.7f -> "Elite" to HrvViolet
    cm < 8.3f -> "Gut" to GarminCyan
    cm < 10.0f -> "Mittel" to EpixEmerald
    cm < 11.5f -> "Hoch" to StressOrange
    else -> "Stark" to HeartCrimson
}

fun computeRunningDynamicsSummary(
    activities: List<GarminActivity>,
    rangeDays: Int,
): RunningDynamicsSummary? {
    val allRuns = activities
        .filter { act ->
            act.sportType.uppercase().contains("RUN") &&
                (act.avgCadence > 0 || act.avgGroundContactTimeMs > 0 || act.avgVerticalRatioPct > 0f)
        }
        .sortedBy { it.date }
    if (allRuns.size < 2) return null

    var usedFallbackAll = false
    val filteredRuns = if (rangeDays > 0) {
        val latestDate = runCatching { LocalDate.parse(allRuns.last().date.take(10)) }.getOrNull()
        val cutoff = latestDate?.minusDays(rangeDays.toLong())
        val inRange = if (cutoff != null) {
            allRuns.filter { runCatching { !LocalDate.parse(it.date.take(10)).isBefore(cutoff) }.getOrDefault(true) }
        } else allRuns
        if (inRange.size >= 2) inRange else {
            usedFallbackAll = true
            allRuns
        }
    } else {
        allRuns
    }

    val cadVals = filteredRuns.mapNotNull { it.avgCadence.takeIf { v -> v > 0 }?.toFloat() }
    val gctVals = filteredRuns.mapNotNull { it.avgGroundContactTimeMs.takeIf { v -> v > 0 }?.toFloat() }
    val balVals = filteredRuns.mapNotNull { it.avgGroundContactBalanceLeft.takeIf { v -> v > 0f } }
    val vrVals = filteredRuns.mapNotNull { it.avgVerticalRatioPct.takeIf { v -> v > 0f } }
    val voVals = filteredRuns.mapNotNull { it.avgVerticalOscillationCm.takeIf { v -> v > 0f } }
    val strideVals = filteredRuns.mapNotNull { it.avgStrideLengthCm.takeIf { v -> v > 0f }?.div(100f) }

    val avgCad = avgOf(cadVals)
    val avgGct = avgOf(gctVals)
    val avgBal = avgOf(balVals)
    val avgVr = avgOf(vrVals)
    val avgVo = avgOf(voVals)
    val avgStride = avgOf(strideVals)

    val dCad = recentVsEarlierDelta(cadVals)
    val dGct = recentVsEarlierDelta(gctVals)
    val dBal = recentVsEarlierDelta(balVals)
    val dVr = recentVsEarlierDelta(vrVals)
    val dVo = recentVsEarlierDelta(voVals)
    val dStride = recentVsEarlierDelta(strideVals)

    val cards = buildList {
        avgCad?.let { v ->
            val (rating, rColor) = cadenceRating(v)
            val dTxt = dCad?.let { d ->
                when {
                    d >= 1f -> "+${d.roundToInt()} spm"
                    d <= -1f -> "−${abs(d).roundToInt()} spm"
                    else -> "stabil"
                }
            }
            val dCol = when {
                dCad == null || abs(dCad) < 1f -> TextMuted
                dCad > 0f -> EpixEmerald
                else -> SolarAmber
            }
            add(RdMetricEvaluation("Ø Kadenz", "${v.roundToInt()} spm", rating, rColor, dTxt, dCol))
        }
        avgGct?.let { v ->
            val (rating, rColor) = gctRating(v)
            val dTxt = dGct?.let { d ->
                when {
                    d <= -2f -> "−${abs(d).roundToInt()} ms"
                    d >= 2f -> "+${d.roundToInt()} ms"
                    else -> "stabil"
                }
            }
            val dCol = when {
                dGct == null || abs(dGct) < 2f -> TextMuted
                dGct < 0f -> EpixEmerald
                else -> SolarAmber
            }
            add(RdMetricEvaluation("Ø BKZ", "${v.roundToInt()} ms", rating, rColor, dTxt, dCol))
        }
        avgBal?.let { v ->
            val (rating, rColor) = balanceRating(v)
            val dTxt = dBal?.let { d ->
                val curDiff = abs(v - 50f)
                val recentSlice = balVals.takeLast(minOf(5, balVals.size / 2)).average().toFloat()
                val earlierSlice = balVals.dropLast(minOf(5, balVals.size / 2)).average().toFloat()
                val improvement = abs(earlierSlice - 50f) - abs(recentSlice - 50f)
                when {
                    abs(improvement) < 0.2f -> String.format(Locale.GERMANY, "Δ %.1f%%", curDiff)
                    improvement > 0f -> "symmetrischer"
                    else -> "unrunder"
                }
            }
            val dCol = when {
                dBal == null -> TextMuted
                dTxt == "symmetrischer" -> EpixEmerald
                dTxt == "unrunder" -> SolarAmber
                else -> TextMuted
            }
            add(
                RdMetricEvaluation(
                    "Ø Balance",
                    String.format(Locale.GERMANY, "%.1f%% L", v),
                    rating,
                    rColor,
                    dTxt,
                    dCol,
                )
            )
        }
        avgVr?.let { v ->
            val (rating, rColor) = vertRatioRating(v)
            val dTxt = dVr?.let { d ->
                when {
                    d <= -0.15f -> String.format(Locale.GERMANY, "−%.1f%%", abs(d))
                    d >= 0.15f -> String.format(Locale.GERMANY, "+%.1f%%", d)
                    else -> "stabil"
                }
            }
            val dCol = when {
                dVr == null || abs(dVr) < 0.15f -> TextMuted
                dVr < 0f -> EpixEmerald
                else -> SolarAmber
            }
            add(
                RdMetricEvaluation(
                    "Vert. Verhältnis",
                    String.format(Locale.GERMANY, "%.1f%%", v),
                    rating,
                    rColor,
                    dTxt,
                    dCol,
                )
            )
        }
        avgVo?.let { v ->
            val (rating, rColor) = vertOscRating(v)
            val dTxt = dVo?.let { d ->
                when {
                    d <= -0.15f -> String.format(Locale.GERMANY, "−%.1f cm", abs(d))
                    d >= 0.15f -> String.format(Locale.GERMANY, "+%.1f cm", d)
                    else -> "stabil"
                }
            }
            val dCol = when {
                dVo == null || abs(dVo) < 0.15f -> TextMuted
                dVo < 0f -> EpixEmerald
                else -> SolarAmber
            }
            add(
                RdMetricEvaluation(
                    "Vert. Bewegung",
                    String.format(Locale.GERMANY, "%.1f cm", v),
                    rating,
                    rColor,
                    dTxt,
                    dCol,
                )
            )
        }
        avgStride?.let { v ->
            val dTxt = dStride?.let { d ->
                when {
                    d >= 0.02f -> String.format(Locale.GERMANY, "+%.2f m", d)
                    d <= -0.02f -> String.format(Locale.GERMANY, "−%.2f m", abs(d))
                    else -> "stabil"
                }
            }
            val dCol = when {
                dStride == null || abs(dStride) < 0.02f -> TextMuted
                dStride > 0f -> GarminCyan
                else -> TextSecondary
            }
            add(
                RdMetricEvaluation(
                    "Schrittlänge",
                    String.format(Locale.GERMANY, "%.2f m", v),
                    "Ø Distanz",
                    GarminCyan,
                    dTxt,
                    dCol,
                )
            )
        }
    }

    // Build concise deterministic German insight (1-2 sentences)
    val strength = when {
        avgBal != null && abs(avgBal - 50f) <= 0.7f ->
            "Deine Links/Rechts-Symmetrie ist mit ${String.format(Locale.GERMANY, "%.1f%% L", avgBal)} sehr sauber ausbalanciert"
        avgVr != null && avgVr < 7.4f ->
            "Dein vertikales Verhältnis (${String.format(Locale.GERMANY, "%.1f%%", avgVr)}) zeigt eine starke Laufökonomie"
        avgCad != null && avgCad >= 174f ->
            "Deine Schrittfrequenz (${avgCad.roundToInt()} spm) liegt bereits im effizienten Bereich"
        avgGct != null && avgGct < 272f ->
            "Deine Bodenkontaktzeit (${avgGct.roundToInt()} ms) ist auf gutem Niveau"
        else -> null
    }
    val lever = when {
        avgCad != null && avgCad < 164f ->
            "größter Hebel ist die Kadenz (${avgCad.roundToInt()} spm) – leicht kürzere, schnellere Schritte reduzieren meist auch BKZ und vertikale Belastung"
        avgGct != null && avgGct >= 305f ->
            "größter Hebel ist die Bodenkontaktzeit (${avgGct.roundToInt()} ms) – mehr Fußgelenks-Steifigkeit und eine etwas höhere Kadenz sparen Energie"
        avgVr != null && avgVr >= 9.0f ->
            "das vertikale Verhältnis (${String.format(Locale.GERMANY, "%.1f%%", avgVr)}) hat noch Potenzial – weniger Auf- und Abbewegung bringt mehr Vortrieb"
        avgBal != null && abs(avgBal - 50f) > 1.5f ->
            "die Balance (${String.format(Locale.GERMANY, "%.1f%% L", avgBal)}) zeigt eine leichte Einseitigkeit – einbeinige Stabilität kann helfen"
        else ->
            "alle zentralen Laufdynamik-Werte bewegen sich in einem soliden Bereich"
    }
    val trendParts = buildList {
        if (dCad != null && abs(dCad) >= 2f) {
            add("Kadenz ${if (dCad > 0) "+" else "−"}${abs(dCad).roundToInt()} spm")
        }
        if (dGct != null && abs(dGct) >= 5f) {
            add("BKZ ${if (dGct > 0) "+" else "−"}${abs(dGct).roundToInt()} ms")
        }
        if (dVr != null && abs(dVr) >= 0.3f) {
            add("Vert. Verhältnis ${if (dVr > 0) "+" else "−"}${String.format(Locale.GERMANY, "%.1f%%", abs(dVr))}")
        }
    }
    val insight = buildString {
        if (strength != null) {
            append(strength).append("; ")
            append(lever).append(".")
        } else {
            append(lever.replaceFirstChar { it.uppercase() }).append(".")
        }
        if (trendParts.isNotEmpty()) {
            append(" Zuletzt vs. davor: ").append(trendParts.joinToString(" · ")).append(".")
        }
    }

    return RunningDynamicsSummary(
        runCount = filteredRuns.size,
        firstDateLabel = fmtShortDateDe(filteredRuns.first().date),
        lastDateLabel = fmtShortDateDe(filteredRuns.last().date),
        usedFallbackAll = usedFallbackAll,
        runs = filteredRuns,
        cards = cards,
        evaluationInsight = insight,
    )
}

@Composable
fun RunningDynamicsHistorySection(
    activities: List<GarminActivity>,
    isTablet: Boolean,
) {
    var rdRangeDays by remember { mutableIntStateOf(90) }
    val summary = remember(activities, rdRangeDays) {
        computeRunningDynamicsSummary(activities, rdRangeDays)
    } ?: return

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "LAUFDYNAMIK-AUSWERTUNG & VERLAUF",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${summary.runCount} Läufe · ${summary.firstDateLabel} – ${summary.lastDateLabel}" +
                        if (summary.usedFallbackAll) " (alle verfügbaren)" else "",
                    fontSize = 11.sp,
                    color = TextSecondary,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(30 to "30T", 90 to "90T", 0 to "Alle").forEach { (days, label) ->
                    val isSel = rdRangeDays == days
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSel) GarminCyan.copy(alpha = 0.22f) else SurfaceCard,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isSel) GarminCyan else SurfaceBorder.copy(alpha = 0.6f),
                        ),
                        modifier = Modifier.clickable { rdRangeDays = days },
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSel) GarminCyan else TextSecondary,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }

        // Evaluation summary KPI card + insight
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = SurfaceCard,
            modifier = Modifier
                .fillMaxWidth()
                .border(0.5.dp, SurfaceBorder, RoundedCornerShape(22.dp)),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val perRow = if (isTablet && summary.cards.size >= 6) 6 else 3
                summary.cards.chunked(perRow).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowItems.forEach { item ->
                            RdSummaryTile(item = item, modifier = Modifier.weight(1f))
                        }
                        repeat(perRow - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SurfaceCardElevated,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = summary.evaluationInsight,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }
            }
        }

        // 6 interactive zone-colored trend charts
        val chartCards = buildList<@Composable () -> Unit> {
            val cadRuns = summary.runs.filter { it.avgCadence > 0 }
            if (cadRuns.size >= 2) {
                val cadZones = listOf(
                    ChartZoneBand(125f, 164f, "<164 Niedrig", HeartCrimson),
                    ChartZoneBand(164f, 174f, "164–174 Mittel", StressOrange),
                    ChartZoneBand(174f, 183f, "174–183 Gut", EpixEmerald),
                    ChartZoneBand(183f, 210f, ">183 Elite", HrvViolet),
                )
                add {
                    HistoricalTrendLineChart(
                        title = "Kadenz-Verlauf (spm)",
                        subtitle = "Schrittfrequenz pro Lauf mit Garmin-Zonen",
                        unit = "spm",
                        values = cadRuns.map { it.avgCadence.toFloat() },
                        dateLabels = cadRuns.map { fmtShortDateDe(it.date) },
                        primaryColor = HrvViolet,
                        zoneBands = cadZones,
                        zoneColorProvider = { cadenceRating(it).second },
                    )
                }
            }

            val gctRuns = summary.runs.filter { it.avgGroundContactTimeMs > 0 }
            if (gctRuns.size >= 2) {
                val gctZones = listOf(
                    ChartZoneBand(160f, 208f, "<208ms Elite", HrvViolet),
                    ChartZoneBand(208f, 240f, "208–240ms Gut", GarminCyan),
                    ChartZoneBand(240f, 272f, "240–272ms Mittel", EpixEmerald),
                    ChartZoneBand(272f, 305f, "272–305ms Hoch", StressOrange),
                    ChartZoneBand(305f, 360f, ">305ms Lang", HeartCrimson),
                )
                add {
                    HistoricalTrendLineChart(
                        title = "Bodenkontaktzeit (BKZ, ms)",
                        subtitle = "Kürzer = reaktiver & effizienter",
                        unit = "ms",
                        values = gctRuns.map { it.avgGroundContactTimeMs.toFloat() },
                        dateLabels = gctRuns.map { fmtShortDateDe(it.date) },
                        primaryColor = StressOrange,
                        zoneBands = gctZones,
                        zoneColorProvider = { gctRating(it).second },
                    )
                }
            }

            val balRuns = summary.runs.filter { it.avgGroundContactBalanceLeft > 0f }
            if (balRuns.size >= 2) {
                val balZones = listOf(
                    ChartZoneBand(47.0f, 48.5f, "Rechtslastig", HeartCrimson),
                    ChartZoneBand(48.5f, 49.3f, "Leicht R", SolarAmber),
                    ChartZoneBand(49.3f, 50.7f, "Symmetrisch (49.3–50.7%)", EpixEmerald),
                    ChartZoneBand(50.7f, 51.5f, "Leicht L", SolarAmber),
                    ChartZoneBand(51.5f, 53.0f, "Linkslastig", HeartCrimson),
                )
                add {
                    HistoricalTrendLineChart(
                        title = "BKZ-Balance (% Links)",
                        subtitle = "Links/Rechts-Symmetrie (Ideal 50,0% / 50,0%)",
                        unit = "% L",
                        values = balRuns.map { it.avgGroundContactBalanceLeft },
                        secondaryValues = List(balRuns.size) { 50.0f },
                        dateLabels = balRuns.map { fmtShortDateDe(it.date) },
                        primaryColor = EpixEmerald,
                        secondaryLabel = "Ideal 50%",
                        zoneBands = balZones,
                        zoneColorProvider = { balanceRating(it).second },
                        valueFormatter = { left ->
                            val l = (left * 10f).roundToInt() / 10f
                            val r = ((100f - l) * 10f).roundToInt() / 10f
                            String.format(Locale.GERMANY, "%.1f%% L / %.1f%% R", l, r)
                        },
                    )
                }
            }

            val vrRuns = summary.runs.filter { it.avgVerticalRatioPct > 0f }
            if (vrRuns.size >= 2) {
                val vrZones = listOf(
                    ChartZoneBand(4.0f, 6.1f, "<6.1% Exzellent", HrvViolet),
                    ChartZoneBand(6.1f, 7.4f, "6.1–7.4% Gut", GarminCyan),
                    ChartZoneBand(7.4f, 8.6f, "7.4–8.6% Mittel", EpixEmerald),
                    ChartZoneBand(8.6f, 10.1f, "8.6–10.1% Hoch", StressOrange),
                    ChartZoneBand(10.1f, 13.5f, ">10.1% Niedr. Eff.", HeartCrimson),
                )
                add {
                    HistoricalTrendLineChart(
                        title = "Vertikales Verhältnis (%)",
                        subtitle = "Hub pro Schrittlänge – niedriger = effizienter",
                        unit = "%",
                        values = vrRuns.map { it.avgVerticalRatioPct },
                        dateLabels = vrRuns.map { fmtShortDateDe(it.date) },
                        primaryColor = EpixEmerald,
                        zoneBands = vrZones,
                        zoneColorProvider = { vertRatioRating(it).second },
                        valueFormatter = { String.format(Locale.GERMANY, "%.1f %%", it) },
                    )
                }
            }

            val voRuns = summary.runs.filter { it.avgVerticalOscillationCm > 0f }
            if (voRuns.size >= 2) {
                val voZones = listOf(
                    ChartZoneBand(5.0f, 6.7f, "<6.7cm Elite", HrvViolet),
                    ChartZoneBand(6.7f, 8.3f, "6.7–8.3cm Gut", GarminCyan),
                    ChartZoneBand(8.3f, 10.0f, "8.3–10.0cm Mittel", EpixEmerald),
                    ChartZoneBand(10.0f, 11.5f, "10.0–11.5cm Hoch", StressOrange),
                    ChartZoneBand(11.5f, 13.5f, ">11.5cm Stark", HeartCrimson),
                )
                add {
                    HistoricalTrendLineChart(
                        title = "Vertikale Bewegung (cm)",
                        subtitle = "Hoch-/Tiefbewegung des Körpers pro Schritt",
                        unit = "cm",
                        values = voRuns.map { it.avgVerticalOscillationCm },
                        dateLabels = voRuns.map { fmtShortDateDe(it.date) },
                        primaryColor = SleepIndigo,
                        zoneBands = voZones,
                        zoneColorProvider = { vertOscRating(it).second },
                        valueFormatter = { String.format(Locale.GERMANY, "%.1f cm", it) },
                    )
                }
            }

            val strideRuns = summary.runs.filter { it.avgStrideLengthCm > 0f }
            if (strideRuns.size >= 2) {
                add {
                    HistoricalTrendLineChart(
                        title = "Schrittlänge-Verlauf (m)",
                        subtitle = "Ø Schrittlänge pro Laufeinheit",
                        unit = "m",
                        values = strideRuns.map { it.avgStrideLengthCm / 100f },
                        dateLabels = strideRuns.map { fmtShortDateDe(it.date) },
                        primaryColor = GarminCyan,
                        valueFormatter = { String.format(Locale.GERMANY, "%.2f m", it) },
                    )
                }
            }
        }

        if (chartCards.isNotEmpty()) {
            AdaptiveTwoColumnCards(
                isTwoColumn = isTablet,
                horizontalSpacing = 14.dp,
                verticalSpacing = 14.dp,
                cards = chartCards,
            )
        }
    }
}

@Composable
private fun RdSummaryTile(
    item: RdMetricEvaluation,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceCardElevated,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = item.label,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = item.formattedValue,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TextPrimary,
                maxLines = 1,
                style = TextStyle(fontFeatureSettings = "tnum"),
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = item.ratingLabel,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = item.ratingColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (item.deltaText != null) {
                Text(
                    text = item.deltaText,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = item.deltaColor,
                    maxLines = 1,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
            }
        }
    }
}

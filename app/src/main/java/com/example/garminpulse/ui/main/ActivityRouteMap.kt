package com.example.garminpulse.ui.main

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.garminpulse.data.GpsPoint
import com.example.garminpulse.theme.GarminCyan
import com.example.garminpulse.theme.GarminThemeState
import com.example.garminpulse.theme.SurfaceBorder
import com.example.garminpulse.theme.SurfaceCard
import com.example.garminpulse.theme.SurfaceCardElevated
import com.example.garminpulse.theme.TextMuted
import com.example.garminpulse.theme.TextPrimary
import com.example.garminpulse.theme.TextSecondary
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import java.util.Locale
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private const val STYLE_OPENFREEMAP_LIGHT = "https://tiles.openfreemap.org/styles/liberty"
private const val STYLE_OPENFREEMAP_DARK = "https://tiles.openfreemap.org/styles/dark"

private const val SRC_ACT_CASING = "gp-act-route-casing-src"
private const val SRC_ACT_SEGMENTS = "gp-act-route-segments-src"
private const val SRC_ACT_ENDPOINTS = "gp-act-endpoints-src"
private const val LAYER_ACT_CASING = "gp-act-route-casing-layer"
private const val LAYER_ACT_SEGMENTS = "gp-act-route-segments-layer"
private const val LAYER_ACT_ENDPOINTS = "gp-act-endpoints-layer"
private const val ICON_ACT_START = "gp-act-icon-start"
private const val ICON_ACT_FINISH = "gp-act-icon-finish"

enum class RouteColorMetric(val label: String) {
    PACE("Pace"),
    GAP("GAP"),
    HR("HF"),
    CADENCE("Kadenz"),
}

private fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371000.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2).pow(2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
    return 2 * r * asin(minOf(1.0, sqrt(a)))
}

private fun computeCumulativeDistances(points: List<GpsPoint>): FloatArray {
    val cum = FloatArray(points.size)
    for (i in 1 until points.size) {
        cum[i] = cum[i - 1] + haversineMeters(
            points[i - 1].lat, points[i - 1].lon,
            points[i].lat, points[i].lon,
        ).toFloat()
    }
    return cum
}

private fun computeGapPaceSeries(points: List<GpsPoint>): List<Float> {
    if (points.size < 2) return emptyList()
    val cum = computeCumulativeDistances(points)
    return points.indices.map { i ->
        val rawPace = points[i].paceSecKm
        if (rawPace <= 0f) {
            0f
        } else {
            var lo = i
            while (lo > 0 && cum[i] - cum[lo] < 35f) lo--
            var hi = i
            while (hi < points.lastIndex && cum[hi] - cum[i] < 35f) hi++
            val dDist = (cum[hi] - cum[lo]).coerceAtLeast(1f)
            val dElev = points[hi].elevation - points[lo].elevation
            val grade = if (dDist >= 15f && (points[lo].elevation != 0f || points[hi].elevation != 0f)) {
                (dElev / dDist).coerceIn(-0.15f, 0.25f)
            } else {
                0f
            }
            val factor = (1f + max(grade, -0.05f) * 3.3f).coerceIn(0.84f, 1.85f)
            (rawPace / factor).coerceIn(160f, 900f)
        }
    }
}

private fun percentile(sorted: List<Float>, p: Float): Float {
    if (sorted.isEmpty()) return 0f
    val idx = ((sorted.size - 1) * p).roundToInt().coerceIn(0, sorted.lastIndex)
    return sorted[idx]
}

private fun lerpArgb(c1: Int, c2: Int, t: Float): Int {
    val f = t.coerceIn(0f, 1f)
    val a = (AndroidColor.alpha(c1) + (AndroidColor.alpha(c2) - AndroidColor.alpha(c1)) * f).roundToInt()
    val r = (AndroidColor.red(c1) + (AndroidColor.red(c2) - AndroidColor.red(c1)) * f).roundToInt()
    val g = (AndroidColor.green(c1) + (AndroidColor.green(c2) - AndroidColor.green(c1)) * f).roundToInt()
    val b = (AndroidColor.blue(c1) + (AndroidColor.blue(c2) - AndroidColor.blue(c1)) * f).roundToInt()
    return AndroidColor.argb(a, r, g, b)
}

private fun rampFastToSlow(norm: Float): Int {
    // norm 0 = best/fastest (cyan/emerald), 0.5 = amber, 1 = slowest (crimson)
    val f = norm.coerceIn(0f, 1f)
    val emerald = AndroidColor.parseColor("#00E676")
    val cyan = AndroidColor.parseColor("#00B0FF")
    val amber = AndroidColor.parseColor("#FFB300")
    val crimson = AndroidColor.parseColor("#EF5350")
    return when {
        f < 0.33f -> lerpArgb(cyan, emerald, f / 0.33f)
        f < 0.67f -> lerpArgb(emerald, amber, (f - 0.33f) / 0.34f)
        else -> lerpArgb(amber, crimson, (f - 0.67f) / 0.33f)
    }
}

private fun colorForHrZone(hr: Float, floors: List<Int>, maxHr: Int): Int {
    if (hr <= 0f) return AndroidColor.parseColor("#78909C")
    val f = if (floors.size >= 5) floors else listOf(111, 133, 151, 159, 163)
    return when {
        hr < f[1] -> AndroidColor.parseColor("#90A4AE") // Z1
        hr < f[2] -> AndroidColor.parseColor("#29B6F6") // Z2
        hr < f[3] -> AndroidColor.parseColor("#66BB6A") // Z3
        hr < f[4] -> AndroidColor.parseColor("#FFA726") // Z4
        else -> AndroidColor.parseColor("#EF5350")      // Z5 (up to maxHr)
    }
}

private fun argbToHex(color: Int): String =
    String.format(Locale.US, "#%02X%02X%02X", AndroidColor.red(color), AndroidColor.green(color), AndroidColor.blue(color))

private fun formatPaceSec(sec: Float): String {
    if (sec <= 0f || sec > 1200f) return "–"
    val s = sec.roundToInt()
    return String.format(Locale.US, "%d:%02d /km", s / 60, s % 60)
}

private fun createDotMarkerBitmap(density: Float, fillHex: String): Bitmap {
    val sizePx = (22f * density).roundToInt().coerceAtLeast(18)
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val cx = sizePx / 2f
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
        style = Paint.Style.FILL
    }
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor(fillHex)
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cx, sizePx * 0.44f, borderPaint)
    canvas.drawCircle(cx, cx, sizePx * 0.30f, fillPaint)
    return bmp
}

private data class RouteColorComputation(
    val segmentColors: List<String>,
    val minLabel: String,
    val midLabel: String,
    val maxLabel: String,
    val gradientColors: List<Color>,
)

private fun computeRouteColors(
    points: List<GpsPoint>,
    metric: RouteColorMetric,
    isCycling: Boolean,
    hrZoneFloors: List<Int>,
    maxHrConfigured: Int,
): RouteColorComputation {
    val segCount = (points.size - 1).coerceAtLeast(0)
    if (segCount == 0) {
        return RouteColorComputation(emptyList(), "–", "–", "–", listOf(GarminCyan, GarminCyan))
    }
    val defaultGrad = listOf(Color(0xFF00B0FF), Color(0xFF00E676), Color(0xFFFFB300), Color(0xFFEF5350))

    return when (metric) {
        RouteColorMetric.HR -> {
            val colors = (0 until segCount).map { i ->
                val hr = (points[i].heartRate + points[i + 1].heartRate) / 2f
                argbToHex(colorForHrZone(hr, hrZoneFloors, maxHrConfigured))
            }
            val validHr = points.map { it.heartRate }.filter { it > 40f }.sorted()
            RouteColorComputation(
                segmentColors = colors,
                minLabel = if (validHr.isNotEmpty()) "Z1 ${validHr.first().roundToInt()} bpm" else "Z1",
                midLabel = "Z3",
                maxLabel = if (validHr.isNotEmpty()) "Z5 ${validHr.last().roundToInt()} bpm" else "Z5",
                gradientColors = listOf(
                    Color(0xFF90A4AE),
                    Color(0xFF29B6F6),
                    Color(0xFF66BB6A),
                    Color(0xFFFFA726),
                    Color(0xFFEF5350),
                ),
            )
        }
        RouteColorMetric.PACE, RouteColorMetric.GAP -> {
            val series = if (metric == RouteColorMetric.GAP) {
                computeGapPaceSeries(points)
            } else {
                points.map { it.paceSecKm }
            }
            val valid = series.filter { it in 150f..900f }.sorted()
            if (valid.size < 2) {
                return RouteColorComputation(
                    List(segCount) { "#00B0FF" }, "–", "–", "–", defaultGrad
                )
            }
            val fast = percentile(valid, 0.08f)
            val slow = percentile(valid, 0.92f).coerceAtLeast(fast + 15f)
            val colors = (0 until segCount).map { i ->
                val p = when {
                    series[i] > 0f && series[i + 1] > 0f -> (series[i] + series[i + 1]) / 2f
                    series[i] > 0f -> series[i]
                    else -> series[i + 1]
                }
                if (p <= 0f) "#78909C"
                else argbToHex(rampFastToSlow((p - fast) / (slow - fast)))
            }
            val fmt: (Float) -> String = if (isCycling) {
                { sec -> String.format(Locale.GERMANY, "%.1f km/h", 3600f / sec) }
            } else {
                ::formatPaceSec
            }
            RouteColorComputation(
                segmentColors = colors,
                minLabel = fmt(fast),
                midLabel = fmt((fast + slow) / 2f),
                maxLabel = fmt(slow),
                gradientColors = defaultGrad,
            )
        }
        RouteColorMetric.CADENCE -> {
            val unit = if (isCycling) "rpm" else "spm"
            val valid = points.map { it.cadenceSpm }.filter { it > 40f }.sorted()
            if (valid.size < 2) {
                return RouteColorComputation(
                    List(segCount) { "#78909C" }, "Keine Kadenz", "–", "–",
                    listOf(Color(0xFFEF5350), Color(0xFFFFB300), Color(0xFF00E676), Color(0xFF00B0FF)),
                )
            }
            val lo = percentile(valid, 0.08f)
            val hi = percentile(valid, 0.92f).coerceAtLeast(lo + 5f)
            val colors = (0 until segCount).map { i ->
                val c = (points[i].cadenceSpm + points[i + 1].cadenceSpm) / 2f
                if (c <= 40f) "#78909C"
                else {
                    // higher cadence = better (invert ramp so low=crimson, high=cyan)
                    val norm = 1f - ((c - lo) / (hi - lo)).coerceIn(0f, 1f)
                    argbToHex(rampFastToSlow(norm))
                }
            }
            RouteColorComputation(
                segmentColors = colors,
                minLabel = "${lo.roundToInt()} $unit",
                midLabel = "${((lo + hi) / 2f).roundToInt()} $unit",
                maxLabel = "${hi.roundToInt()} $unit",
                gradientColors = listOf(Color(0xFFEF5350), Color(0xFFFFB300), Color(0xFF00E676), Color(0xFF00B0FF)),
            )
        }
    }
}

@Composable
fun ActivityRouteMapCard(
    points: List<GpsPoint>,
    isCycling: Boolean,
    hrZoneFloors: List<Int>,
    maxHrConfigured: Int,
    activityName: String = "",
    statsSummary: String = "",
    modifier: Modifier = Modifier,
) {
    val validPts = remember(points) { points.filter { it.lat != 0.0 && it.lon != 0.0 } }
    if (validPts.size < 2) return

    var selectedMetric by remember { mutableStateOf(RouteColorMetric.PACE) }
    var useLightMap by remember(GarminThemeState.isLightMode) { mutableStateOf(GarminThemeState.isLightMode) }
    var recenterTrigger by remember { mutableIntStateOf(0) }
    var showFullscreen by remember { mutableStateOf(false) }

    val colorData = remember(validPts, selectedMetric, isCycling, hrZoneFloors, maxHrConfigured) {
        computeRouteColors(validPts, selectedMetric, isCycling, hrZoneFloors, maxHrConfigured)
    }

    val availableMetrics = remember(validPts) {
        val hasHr = validPts.any { it.heartRate > 40f }
        val hasCad = validPts.any { it.cadenceSpm > 40f }
        val hasElev = validPts.any { it.elevation != 0f }
        RouteColorMetric.entries.filter {
            when (it) {
                RouteColorMetric.PACE -> true
                RouteColorMetric.GAP -> hasElev
                RouteColorMetric.HR -> hasHr
                RouteColorMetric.CADENCE -> hasCad
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SurfaceCardElevated,
        modifier = modifier
            .fillMaxWidth()
            .border(0.5.dp, SurfaceBorder, RoundedCornerShape(20.dp)),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Color-coding metric selector row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                availableMetrics.forEach { metric ->
                    val isSel = selectedMetric == metric
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = if (isSel) GarminCyan.copy(alpha = 0.18f) else SurfaceCard,
                        modifier = Modifier
                            .border(
                                width = if (isSel) 1.dp else 0.5.dp,
                                color = if (isSel) GarminCyan else SurfaceBorder,
                                shape = RoundedCornerShape(9.dp),
                            )
                            .clickable { selectedMetric = metric },
                    ) {
                        Text(
                            text = metric.label,
                            fontSize = 11.sp,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSel) GarminCyan else TextSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                IconButton(
                    onClick = { useLightMap = !useLightMap },
                    modifier = Modifier.size(30.dp),
                ) {
                    Icon(
                        imageVector = if (useLightMap) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                        contentDescription = "Kartenstil",
                        tint = TextSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                }
                IconButton(
                    onClick = { recenterTrigger++ },
                    modifier = Modifier.size(30.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = "Zentrieren",
                        tint = TextSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                }
                IconButton(
                    onClick = { showFullscreen = true },
                    modifier = Modifier.size(30.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInFull,
                        contentDescription = "Vollbild",
                        tint = TextSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            // Embedded MapLibre vector map
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(0.5.dp, SurfaceBorder, RoundedCornerShape(16.dp)),
            ) {
                MapLibreActivityMap(
                    points = validPts,
                    segmentColors = colorData.segmentColors,
                    useLightMap = useLightMap,
                    recenterTrigger = recenterTrigger,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // Gradient legend bar
            Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.padding(horizontal = 2.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Brush.horizontalGradient(colorData.gradientColors)),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(colorData.minLabel, fontSize = 10.sp, color = TextMuted, style = TextStyle(fontFeatureSettings = "tnum"))
                    Text(colorData.midLabel, fontSize = 10.sp, color = TextMuted, style = TextStyle(fontFeatureSettings = "tnum"))
                    Text(colorData.maxLabel, fontSize = 10.sp, color = TextMuted, style = TextStyle(fontFeatureSettings = "tnum"))
                }
            }
        }
    }

    if (showFullscreen) {
        Dialog(
            onDismissRequest = { showFullscreen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(color = SurfaceCard, modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(activityName.ifBlank { "Streckenkarte" }, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary, maxLines = 1)
                            if (statsSummary.isNotBlank()) {
                                Text(statsSummary, fontSize = 11.sp, color = TextSecondary, maxLines = 1)
                            }
                        }
                        IconButton(onClick = { showFullscreen = false }) {
                            Icon(Icons.Rounded.Close, "Schließen", tint = TextPrimary)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        availableMetrics.forEach { metric ->
                            val isSel = selectedMetric == metric
                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                color = if (isSel) GarminCyan.copy(alpha = 0.18f) else SurfaceCardElevated,
                                modifier = Modifier
                                    .border(if (isSel) 1.dp else 0.5.dp, if (isSel) GarminCyan else SurfaceBorder, RoundedCornerShape(9.dp))
                                    .clickable { selectedMetric = metric },
                            ) {
                                Text(
                                    text = metric.label,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSel) GarminCyan else TextSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        IconButton(onClick = { useLightMap = !useLightMap }) {
                            Icon(if (useLightMap) Icons.Rounded.DarkMode else Icons.Rounded.LightMode, "Kartenstil", tint = TextSecondary)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .border(0.5.dp, SurfaceBorder, RoundedCornerShape(18.dp)),
                    ) {
                        MapLibreActivityMap(
                            points = validPts,
                            segmentColors = colorData.segmentColors,
                            useLightMap = useLightMap,
                            recenterTrigger = recenterTrigger,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Brush.horizontalGradient(colorData.gradientColors)),
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(colorData.minLabel, fontSize = 11.sp, color = TextSecondary, style = TextStyle(fontFeatureSettings = "tnum"))
                        Text(colorData.midLabel, fontSize = 11.sp, color = TextSecondary, style = TextStyle(fontFeatureSettings = "tnum"))
                        Text(colorData.maxLabel, fontSize = 11.sp, color = TextSecondary, style = TextStyle(fontFeatureSettings = "tnum"))
                    }
                }
            }
        }
    }
}

@SuppressLint("ClickableViewAccessibility")
@Composable
private fun MapLibreActivityMap(
    points: List<GpsPoint>,
    segmentColors: List<String>,
    useLightMap: Boolean,
    recenterTrigger: Int,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    remember {
        MapLibre.getInstance(context.applicationContext)
        true
    }

    val mapView = remember {
        MapView(context).apply {
            onCreate(null)
            setOnTouchListener { v, _ ->
                v.parent?.requestDisallowInterceptTouchEvent(true)
                false
            }
        }
    }

    var mapLibreMap by remember { mutableStateOf<MapLibreMap?>(null) }
    var loadedStyle by remember { mutableStateOf<Style?>(null) }
    var lastFitKey by remember { mutableStateOf<String?>(null) }

    DisposableEffect(lifecycleOwner, mapView) {
        var isStarted = false
        var isResumed = false
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> if (!isStarted) { mapView.onStart(); isStarted = true }
                Lifecycle.Event.ON_RESUME -> {
                    if (!isStarted) { mapView.onStart(); isStarted = true }
                    if (!isResumed) { mapView.onResume(); isResumed = true }
                }
                Lifecycle.Event.ON_PAUSE -> if (isResumed) { mapView.onPause(); isResumed = false }
                Lifecycle.Event.ON_STOP -> {
                    if (isResumed) { mapView.onPause(); isResumed = false }
                    if (isStarted) { mapView.onStop(); isStarted = false }
                }
                else -> Unit
            }
        }
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            mapView.onStart(); isStarted = true
        }
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            mapView.onResume(); isResumed = true
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (isResumed) mapView.onPause()
            if (isStarted) mapView.onStop()
            mapView.onDestroy()
        }
    }

    LaunchedEffect(mapView) {
        mapView.getMapAsync { map ->
            map.uiSettings.apply {
                isCompassEnabled = false
                isLogoEnabled = false
                isAttributionEnabled = true
                isTiltGesturesEnabled = false
            }
            mapLibreMap = map
        }
    }

    LaunchedEffect(mapLibreMap, useLightMap) {
        val map = mapLibreMap ?: return@LaunchedEffect
        loadedStyle = null
        val styleUrl = if (useLightMap) STYLE_OPENFREEMAP_LIGHT else STYLE_OPENFREEMAP_DARK
        map.setStyle(styleUrl) { style ->
            val d = context.resources.displayMetrics.density
            style.addImage(ICON_ACT_START, createDotMarkerBitmap(d, "#00C853"))
            style.addImage(ICON_ACT_FINISH, createDotMarkerBitmap(d, "#EF5350"))

            val emptyFc = FeatureCollection.fromFeatures(emptyArray())
            listOf(SRC_ACT_CASING, SRC_ACT_SEGMENTS, SRC_ACT_ENDPOINTS).forEach {
                style.addSource(GeoJsonSource(it, emptyFc))
            }
            style.addLayer(
                LineLayer(LAYER_ACT_CASING, SRC_ACT_CASING).withProperties(
                    PropertyFactory.lineColor(if (useLightMap) AndroidColor.argb(180, 15, 23, 42) else AndroidColor.argb(110, 255, 255, 255)),
                    PropertyFactory.lineWidth(8.5f),
                    PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                    PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                )
            )
            style.addLayer(
                LineLayer(LAYER_ACT_SEGMENTS, SRC_ACT_SEGMENTS).withProperties(
                    PropertyFactory.lineColor(Expression.get("color")),
                    PropertyFactory.lineWidth(5.2f),
                    PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                    PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                )
            )
            style.addLayer(
                SymbolLayer(LAYER_ACT_ENDPOINTS, SRC_ACT_ENDPOINTS).withProperties(
                    PropertyFactory.iconImage(Expression.get("icon")),
                    PropertyFactory.iconAllowOverlap(true),
                    PropertyFactory.iconIgnorePlacement(true),
                )
            )
            loadedStyle = style
        }
    }

    LaunchedEffect(loadedStyle, points, segmentColors, recenterTrigger) {
        val style = loadedStyle ?: return@LaunchedEffect
        val map = mapLibreMap ?: return@LaunchedEffect
        if (points.size < 2) return@LaunchedEffect

        val fullLinePts = points.map { Point.fromLngLat(it.lon, it.lat) }
        (style.getSource(SRC_ACT_CASING) as? GeoJsonSource)?.setGeoJson(
            Feature.fromGeometry(LineString.fromLngLats(fullLinePts))
        )

        val segFeatures = (0 until (points.size - 1)).map { i ->
            val feat = Feature.fromGeometry(
                LineString.fromLngLats(listOf(fullLinePts[i], fullLinePts[i + 1]))
            )
            feat.addStringProperty("color", segmentColors.getOrElse(i) { "#00B0FF" })
            feat
        }
        (style.getSource(SRC_ACT_SEGMENTS) as? GeoJsonSource)?.setGeoJson(
            FeatureCollection.fromFeatures(segFeatures)
        )

        val startFeat = Feature.fromGeometry(fullLinePts.first()).apply {
            addStringProperty("icon", ICON_ACT_START)
        }
        val finishFeat = Feature.fromGeometry(fullLinePts.last()).apply {
            addStringProperty("icon", ICON_ACT_FINISH)
        }
        (style.getSource(SRC_ACT_ENDPOINTS) as? GeoJsonSource)?.setGeoJson(
            FeatureCollection.fromFeatures(listOf(startFeat, finishFeat))
        )

        val fitKey = "${points.first().lat}_${points.last().lon}_${points.size}_$recenterTrigger"
        if (fitKey != lastFitKey) {
            lastFitKey = fitKey
            val boundsBuilder = LatLngBounds.Builder()
            points.forEach { boundsBuilder.include(LatLng(it.lat, it.lon)) }
            val padPx = (36f * context.resources.displayMetrics.density).roundToInt()
            runCatching {
                map.animateCamera(CameraUpdateFactory.newLatLngBounds(boundsBuilder.build(), padPx), 450)
            }
        }
    }

    AndroidView(factory = { mapView }, modifier = modifier)
}

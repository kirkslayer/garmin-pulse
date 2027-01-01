package com.example.garminpulse.ui.main

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.garminpulse.data.PlannedWorkout
import com.example.garminpulse.data.StructuredWorkout
import com.example.garminpulse.data.WorkoutStep
import com.example.garminpulse.theme.BgDarkSlate
import com.example.garminpulse.theme.EpixEmerald
import com.example.garminpulse.theme.GarminThemeState
import com.example.garminpulse.theme.HrvViolet
import com.example.garminpulse.theme.SolarAmber
import com.example.garminpulse.theme.SurfaceBorder
import com.example.garminpulse.theme.SurfaceCard
import com.example.garminpulse.theme.SurfaceCardElevated
import com.example.garminpulse.theme.TextMuted
import com.example.garminpulse.theme.TextPrimary
import com.example.garminpulse.theme.TextSecondary
import com.example.garminpulse.theme.Zone2Blue
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun StrengthWorkoutTimerDialog(
    plannedItem: PlannedWorkout,
    workout: StructuredWorkout,
    onDismiss: () -> Unit,
    onFinishAndMarkCompleted: () -> Unit,
) {
    val steps = workout.steps
    if (steps.isEmpty()) {
        onDismiss()
        return
    }

    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val toneGenerator = remember {
        runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 70) }.getOrNull()
    }

    DisposableEffect(view) {
        val prev = view.keepScreenOn
        view.keepScreenOn = true
        onDispose {
            view.keepScreenOn = prev
        }
    }

    DisposableEffect(toneGenerator) {
        onDispose {
            runCatching { toneGenerator?.release() }
        }
    }

    var soundEnabled by remember { mutableStateOf(true) }
    var isReadyCountdown by remember { mutableStateOf(true) }
    var readyRemainingSec by remember { mutableIntStateOf(3) }
    var currentStepIndex by remember { mutableIntStateOf(0) }
    var stepTotalSec by remember { mutableIntStateOf(steps.first().durationSeconds.coerceAtLeast(5)) }
    var remainingSec by remember { mutableIntStateOf(steps.first().durationSeconds.coerceAtLeast(5)) }
    var isPaused by remember { mutableStateOf(false) }
    var isFinished by remember { mutableStateOf(false) }
    var totalElapsedSec by remember { mutableIntStateOf(0) }
    var showExitConfirm by remember { mutableStateOf(false) }

    fun playTone(tone: Int, durationMs: Int = 120) {
        if (soundEnabled) {
            runCatching { toneGenerator?.startTone(tone, durationMs) }
        }
    }

    fun jumpToStep(targetIndex: Int) {
        if (targetIndex >= steps.size) {
            isReadyCountdown = false
            isFinished = true
            isPaused = true
            playTone(ToneGenerator.TONE_PROP_ACK, 260)
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            return
        }
        val safeIdx = targetIndex.coerceIn(0, steps.lastIndex)
        val dur = steps[safeIdx].durationSeconds.coerceAtLeast(5)
        isReadyCountdown = false
        currentStepIndex = safeIdx
        stepTotalSec = dur
        remainingSec = dur
        playTone(ToneGenerator.TONE_PROP_ACK, 180)
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    val currentStep = steps[currentStepIndex]
    val nextStep = steps.getOrNull(currentStepIndex + 1)
    val totalRounds = remember(steps) {
        steps.count { it.phase.equals("RECOVERY", ignoreCase = true) }.let { if (it > 0) it + 1 else 1 }
    }
    val currentRound = remember(steps, currentStepIndex) {
        steps.take(currentStepIndex).count { it.phase.equals("RECOVERY", ignoreCase = true) } + 1
    }

    val isUnilateral = remember(currentStep) {
        val p = currentStep.targetPaceOrPower.lowercase(Locale.ROOT)
        currentStep.phase.equals("MAIN", ignoreCase = true) &&
            currentStep.durationSeconds >= 30 &&
            (p.contains("seite") || p.contains("bein"))
    }
    val halfwayPoint = stepTotalSec / 2
    val showSideSwitchBanner = !isReadyCountdown &&
        !isFinished &&
        isUnilateral &&
        remainingSec in (halfwayPoint - 3).coerceAtLeast(1)..halfwayPoint

    LaunchedEffect(isPaused, isFinished, isReadyCountdown, currentStepIndex, remainingSec, readyRemainingSec) {
        if (isPaused || isFinished) return@LaunchedEffect

        if (isReadyCountdown) {
            if (readyRemainingSec in 1..3) {
                playTone(ToneGenerator.TONE_PROP_BEEP, 100)
            }
            delay(1000L)
            if (readyRemainingSec > 1) {
                readyRemainingSec -= 1
            } else {
                isReadyCountdown = false
                playTone(ToneGenerator.TONE_PROP_ACK, 180)
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        } else {
            if (isUnilateral && remainingSec == halfwayPoint) {
                playTone(ToneGenerator.TONE_PROP_BEEP2, 180)
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            } else if (remainingSec in 1..3) {
                playTone(ToneGenerator.TONE_PROP_BEEP, 100)
            }
            delay(1000L)
            totalElapsedSec += 1
            if (remainingSec > 1) {
                remainingSec -= 1
            } else {
                jumpToStep(currentStepIndex + 1)
            }
        }
    }

    val phaseUpper = currentStep.phase.uppercase(Locale.ROOT)
    val phaseAccent = when {
        isReadyCountdown || showSideSwitchBanner -> SolarAmber
        phaseUpper == "RECOVERY" -> EpixEmerald
        phaseUpper == "WARMUP" || phaseUpper == "COOLDOWN" -> Zone2Blue
        else -> HrvViolet
    }
    val phaseLabel = when {
        isReadyCountdown -> "BEREIT MACHEN"
        phaseUpper == "WARMUP" -> "AUFWÄRMEN"
        phaseUpper == "COOLDOWN" -> "COOLDOWN"
        phaseUpper == "RECOVERY" -> "PAUSE"
        totalRounds > 1 -> "ÜBUNG · RUNDE $currentRound/$totalRounds"
        else -> "ÜBUNG"
    }

    val totalRemainingSec = remember(steps, currentStepIndex, remainingSec, isFinished) {
        if (isFinished) 0
        else remainingSec + steps.drop(currentStepIndex + 1).sumOf { it.durationSeconds.coerceAtLeast(5) }
    }

    val rawProgress = when {
        isFinished -> 1f
        isReadyCountdown -> readyRemainingSec.toFloat() / 3f
        stepTotalSec > 0 -> remainingSec.toFloat() / stepTotalSec.toFloat()
        else -> 0f
    }.coerceIn(0f, 1f)

    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(durationMillis = 800, easing = LinearEasing),
        label = "strength_timer_ring",
    )

    val isLight = GarminThemeState.isLightMode
    val primaryButtonFg = Color.White

    Dialog(
        onDismissRequest = {
            if (isFinished) onDismiss() else showExitConfirm = true
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = false,
        ),
    ) {
        Surface(
            color = BgDarkSlate,
            modifier = Modifier.fillMaxSize(),
        ) {
            if (isFinished) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    StrengthTimerCompletionView(
                        workout = workout,
                        plannedDate = plannedItem.scheduledDate,
                        totalElapsedSec = totalElapsedSec,
                        isAlreadyCompleted = plannedItem.isCompleted,
                        onMarkCompletedAndClose = onFinishAndMarkCompleted,
                        onCloseOnly = onDismiss,
                    )
                }
            } else {
                val isWideLayout = isTabletWidth()
                val ringSize = if (isWideLayout) 260.dp else 220.dp
                val digitSize = if (isWideLayout) {
                    if (isReadyCountdown) 72.sp else 56.sp
                } else {
                    if (isReadyCountdown) 64.sp else 48.sp
                }
                val trackColor = SurfaceBorder.copy(alpha = if (isLight) 0.55f else 0.45f)

                val timerRingContent: @Composable () -> Unit = {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(ringSize),
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokePx = (if (isWideLayout) 14.dp else 12.dp).toPx()
                            val inset = strokePx / 2f
                            val arcSize = Size(size.width - strokePx, size.height - strokePx)
                            drawArc(
                                color = trackColor,
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round),
                            )
                            drawArc(
                                color = phaseAccent,
                                startAngle = -90f,
                                sweepAngle = 360f * animatedProgress,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round),
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = if (isReadyCountdown) "$readyRemainingSec" else formatTimerMmSs(remainingSec),
                                fontSize = digitSize,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                            when {
                                isPaused -> Text(
                                    text = "PAUSIERT",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SolarAmber,
                                    letterSpacing = 0.8.sp,
                                )
                                showSideSwitchBanner -> Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = SolarAmber.copy(alpha = 0.18f),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    ) {
                                        Icon(Icons.Rounded.SwapHoriz, null, tint = SolarAmber, modifier = Modifier.size(13.dp))
                                        Text(
                                            text = "SEITENWECHSEL",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SolarAmber,
                                        )
                                    }
                                }
                                isReadyCountdown -> Text(
                                    text = "Gleich geht’s los",
                                    fontSize = 11.sp,
                                    color = TextSecondary,
                                )
                                else -> Text(
                                    text = buildString {
                                        append("von ${formatTimerMmSs(stepTotalSec)}")
                                        if (isUnilateral) append(" · 2 Seiten")
                                    },
                                    fontSize = 11.sp,
                                    color = TextSecondary,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                )
                            }
                        }
                    }
                }

                val controlsCardContent: @Composable () -> Unit = {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SurfaceCard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(0.5.dp, SurfaceBorder, RoundedCornerShape(20.dp)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = {
                                    if (!isReadyCountdown && (stepTotalSec - remainingSec) > 5) {
                                        remainingSec = stepTotalSec
                                    } else if (currentStepIndex > 0) {
                                        jumpToStep(currentStepIndex - 1)
                                    } else {
                                        remainingSec = stepTotalSec
                                        isReadyCountdown = false
                                    }
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(SurfaceCardElevated),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipPrevious,
                                    contentDescription = "Zurück",
                                    tint = TextPrimary,
                                    modifier = Modifier.size(26.dp),
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = SurfaceCardElevated,
                                modifier = Modifier
                                    .border(0.5.dp, SurfaceBorder, RoundedCornerShape(14.dp))
                                    .clickable {
                                        if (isReadyCountdown) {
                                            isReadyCountdown = false
                                        } else {
                                            remainingSec += 15
                                            stepTotalSec += 15
                                        }
                                    },
                            ) {
                                Text(
                                    text = "+15s",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                )
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(66.dp)
                                    .clip(CircleShape)
                                    .background(phaseAccent)
                                    .clickable {
                                        if (isReadyCountdown) {
                                            isReadyCountdown = false
                                            isPaused = false
                                            playTone(ToneGenerator.TONE_PROP_ACK, 150)
                                        } else {
                                            isPaused = !isPaused
                                        }
                                    },
                            ) {
                                Icon(
                                    imageVector = if (isPaused || isReadyCountdown) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                    contentDescription = if (isPaused) "Fortsetzen" else "Pause",
                                    tint = primaryButtonFg,
                                    modifier = Modifier.size(34.dp),
                                )
                            }

                            IconButton(
                                onClick = {
                                    if (isReadyCountdown) {
                                        isReadyCountdown = false
                                        playTone(ToneGenerator.TONE_PROP_ACK, 150)
                                    } else {
                                        jumpToStep(currentStepIndex + 1)
                                    }
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(SurfaceCardElevated),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipNext,
                                    contentDescription = "Nächster Schritt",
                                    tint = TextPrimary,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                        }
                    }
                }

                Box(
                    contentAlignment = Alignment.TopCenter,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 1120.dp)
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .padding(horizontal = if (isWideLayout) 28.dp else 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        // 1. Top Bar
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                IconButton(
                                    onClick = { showExitConfirm = true },
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(SurfaceCard),
                                ) {
                                    Icon(Icons.Rounded.Close, "Beenden", tint = TextPrimary, modifier = Modifier.size(20.dp))
                                }

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 8.dp),
                                ) {
                                    Text(
                                        text = workout.title,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = buildString {
                                            append("Schritt ${currentStepIndex + 1}/${steps.size}")
                                            if (phaseUpper == "MAIN" && totalRounds > 1) {
                                                append(" · Runde $currentRound/$totalRounds")
                                            }
                                        },
                                        fontSize = 11.sp,
                                        color = TextSecondary,
                                        style = TextStyle(fontFeatureSettings = "tnum"),
                                    )
                                }

                                IconButton(
                                    onClick = { soundEnabled = !soundEnabled },
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(SurfaceCard),
                                ) {
                                    Icon(
                                        imageVector = if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                        contentDescription = if (soundEnabled) "Ton ausschalten" else "Ton einschalten",
                                        tint = if (soundEnabled) HrvViolet else TextMuted,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }

                            // 2. Segmented step progress bar
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp),
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    steps.forEachIndexed { idx, stp ->
                                        val segColor = when {
                                            idx < currentStepIndex -> EpixEmerald
                                            idx == currentStepIndex -> phaseAccent
                                            stp.phase.equals("RECOVERY", ignoreCase = true) -> SurfaceBorder.copy(alpha = 0.45f)
                                            else -> SurfaceBorder.copy(alpha = 0.7f)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(5.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(segColor)
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = if (isReadyCountdown) "Startet gleich" else "Rest ~${formatTimerMmSs(totalRemainingSec)}",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = TextSecondary,
                                        style = TextStyle(fontFeatureSettings = "tnum"),
                                    )
                                    Text(
                                        text = "${formatTimerMmSs(totalElapsedSec)} vergangen",
                                        fontSize = 10.sp,
                                        color = TextMuted,
                                        style = TextStyle(fontFeatureSettings = "tnum"),
                                    )
                                }
                            }
                        }

                        if (isWideLayout) {
                            // Tablet / Landscape Split View: Big ring left, exercise cues & controls right
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(28.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(
                                    modifier = Modifier.weight(0.45f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(16.dp),
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = phaseAccent.copy(alpha = if (isLight) 0.14f else 0.22f),
                                    ) {
                                        Text(
                                            text = phaseLabel,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = phaseAccent,
                                            letterSpacing = 0.6.sp,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                        )
                                    }
                                    timerRingContent()
                                }

                                Column(
                                    modifier = Modifier
                                        .weight(0.55f)
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    Text(
                                        text = currentStep.title,
                                        fontSize = 26.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        lineHeight = 32.sp,
                                    )
                                    if (currentStep.targetPaceOrPower.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = SurfaceCardElevated,
                                            modifier = Modifier.border(0.5.dp, SurfaceBorder, RoundedCornerShape(10.dp)),
                                        ) {
                                            Text(
                                                text = currentStep.targetPaceOrPower,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (phaseUpper == "MAIN") HrvViolet else TextPrimary,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                            )
                                        }
                                    }
                                    if (currentStep.notes.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = SurfaceCard,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .border(0.5.dp, SurfaceBorder, RoundedCornerShape(16.dp)),
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                                verticalArrangement = Arrangement.spacedBy(5.dp),
                                            ) {
                                                Text(
                                                    text = "AUSFÜHRUNG",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = TextSecondary,
                                                    letterSpacing = 0.6.sp,
                                                )
                                                Text(
                                                    text = currentStep.notes,
                                                    fontSize = 14.sp,
                                                    color = TextPrimary,
                                                    lineHeight = 20.sp,
                                                )
                                            }
                                        }
                                    }
                                    NextStepPreviewStrip(nextStep = nextStep)
                                    controlsCardContent()
                                }
                            }
                        } else {
                            // Phone Portrait Layout (unchanged)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState()),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
                            ) {
                                Spacer(modifier = Modifier.height(6.dp))

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = phaseAccent.copy(alpha = if (isLight) 0.14f else 0.22f),
                                ) {
                                    Text(
                                        text = phaseLabel,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = phaseAccent,
                                        letterSpacing = 0.6.sp,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = currentStep.title,
                                        fontSize = 23.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        lineHeight = 28.sp,
                                    )
                                    if (currentStep.targetPaceOrPower.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = SurfaceCardElevated,
                                            modifier = Modifier.border(0.5.dp, SurfaceBorder, RoundedCornerShape(10.dp)),
                                        ) {
                                            Text(
                                                text = currentStep.targetPaceOrPower,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (phaseUpper == "MAIN") HrvViolet else TextPrimary,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                            )
                                        }
                                    }
                                }

                                timerRingContent()

                                if (currentStep.notes.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = SurfaceCard,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(0.5.dp, SurfaceBorder, RoundedCornerShape(16.dp)),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Text(
                                                text = "AUSFÜHRUNG",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = TextSecondary,
                                                letterSpacing = 0.6.sp,
                                            )
                                            Text(
                                                text = currentStep.notes,
                                                fontSize = 13.sp,
                                                color = TextPrimary,
                                                lineHeight = 19.sp,
                                            )
                                        }
                                    }
                                }

                                NextStepPreviewStrip(nextStep = nextStep)

                                Spacer(modifier = Modifier.height(4.dp))
                            }

                            controlsCardContent()
                        }
                    }
                }
            }
        }
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            title = { Text("Training abbrechen?", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "Du bist bei Schritt ${currentStepIndex + 1} von ${steps.size} (${formatTimerMmSs(totalElapsedSec)} trainiert). Wirklich beenden?",
                    color = TextSecondary,
                    fontSize = 13.sp,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showExitConfirm = false
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SurfaceCardElevated, contentColor = TextPrimary),
                ) {
                    Text("Beenden")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirm = false }) {
                    Text("Weitertrainieren", color = HrvViolet, fontWeight = FontWeight.SemiBold)
                }
            },
            containerColor = SurfaceCard,
        )
    }
}

@Composable
private fun NextStepPreviewStrip(nextStep: WorkoutStep?) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceCardElevated,
        modifier = Modifier
            .fillMaxWidth()
            .border(0.5.dp, SurfaceBorder.copy(alpha = 0.7f), RoundedCornerShape(14.dp)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (nextStep != null) "ALS NÄCHSTES" else "FINALE",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextMuted,
                    letterSpacing = 0.6.sp,
                )
                Text(
                    text = nextStep?.title ?: "Letzter Schritt — gleich geschafft!",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (nextStep != null) {
                Text(
                    text = nextStep.targetPaceOrPower.ifBlank { formatTimerMmSs(nextStep.durationSeconds) },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextSecondary,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun StrengthTimerCompletionView(
    workout: StructuredWorkout,
    plannedDate: String,
    totalElapsedSec: Int,
    isAlreadyCompleted: Boolean,
    onMarkCompletedAndClose: () -> Unit,
    onCloseOnly: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 560.dp)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(104.dp)
                .clip(CircleShape)
                .background(EpixEmerald.copy(alpha = 0.16f)),
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = EpixEmerald,
                modifier = Modifier.size(64.dp),
            )
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = "Workout abgeschlossen!",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = workout.title,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = HrvViolet,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = SurfaceCard,
            modifier = Modifier
                .fillMaxWidth()
                .border(0.5.dp, SurfaceBorder, RoundedCornerShape(16.dp)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${workout.steps.size}",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                    Text("Schritte", fontSize = 11.sp, color = TextSecondary)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = formatTimerMmSs(totalElapsedSec),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                    Text("Trainingszeit", fontSize = 11.sp, color = TextSecondary)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = plannedDate.takeLast(5),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                    Text("Datum", fontSize = 11.sp, color = TextSecondary)
                }
            }
        }
        Spacer(modifier = Modifier.height(28.dp))
        Button(
            onClick = onMarkCompletedAndClose,
            colors = ButtonDefaults.buttonColors(
                containerColor = EpixEmerald,
                contentColor = Color(0xFF00210E),
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
        ) {
            Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isAlreadyCompleted) "Schließen" else "Als erledigt markieren & schließen",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        if (!isAlreadyCompleted) {
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(onClick = onCloseOnly) {
                Text("Nur schließen", color = TextSecondary, fontSize = 13.sp)
            }
        }
    }
}

private fun formatTimerMmSs(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val m = safe / 60
    val s = safe % 60
    return String.format(Locale.US, "%d:%02d", m, s)
}

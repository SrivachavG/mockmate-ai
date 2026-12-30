package com.mockmate.ai.core.components

import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.mockmate.ai.core.theme.DarkCharcoal
import com.mockmate.ai.core.theme.LimePrimary
import com.mockmate.ai.core.theme.PastelBlue
import com.mockmate.ai.core.theme.PastelOrange
import com.mockmate.ai.core.theme.PastelPurple
import com.mockmate.ai.core.theme.SurfaceSubtle
import com.mockmate.ai.core.theme.SurfaceWhite
import com.mockmate.ai.core.theme.TextPrimary
import com.mockmate.ai.core.theme.TextSecondary
import com.mockmate.ai.domain.model.DailyActivityPoint
import com.mockmate.ai.domain.model.MonthlyProgressPoint
import com.mockmate.ai.domain.model.SkillPerformance

@Composable
fun CircularReadinessRing(
    percentage: Int,
    size: Dp = 88.dp,
    strokeWidth: Dp = 10.dp,
    ringColor: Color = DarkCharcoal,
    trackColor: Color = SurfaceWhite.copy(alpha = 0.55f),
    modifier: Modifier = Modifier
) {
    val animatedSweep by animateFloatAsState(
        targetValue = (percentage.coerceIn(0, 100) / 100f) * 360f,
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "readinessSweep"
    )

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            val topLeft = Offset(strokePx / 2f, strokePx / 2f)

            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = animatedSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Text(
            text = "$percentage%",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = ringColor
        )
    }
}

@Composable
fun WeeklyActivityBarChart(
    points: List<DailyActivityPoint>,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return
    var selectedIdx by remember { mutableIntStateOf(points.lastIndex) }
    val maxVal = (points.maxOfOrNull { it.minutesPracticed } ?: 60).coerceAtLeast(30)

    Column(modifier = modifier.fillMaxWidth()) {
        val selected = points.getOrNull(selectedIdx)
        if (selected != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${selected.dayLabel}: ${selected.minutesPracticed} min practiced",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
                Surface(color = LimePrimary, shape = RoundedCornerShape(10.dp)) {
                    Text(
                        text = "Avg ${selected.averageScore}%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = DarkCharcoal,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(128.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            points.forEachIndexed { idx, point ->
                val isSelected = idx == selectedIdx
                val fraction = (point.minutesPracticed.toFloat() / maxVal.toFloat()).coerceIn(0.12f, 1f)
                val barHeight by animateFloatAsState(
                    targetValue = fraction,
                    animationSpec = tween(650),
                    label = "barHeight"
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { selectedIdx = idx },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Box(
                        modifier = Modifier
                            .width(24.dp)
                            .height((96 * barHeight).dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) LimePrimary else SurfaceSubtle)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = point.dayLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) DarkCharcoal else TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun MonthlyProgressLineChart(
    points: List<MonthlyProgressPoint>,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            val minScore = 40f
            val maxScore = 100f
            val stepX = if (points.size > 1) size.width / (points.size - 1) else size.width

            val coords = points.mapIndexed { idx, pt ->
                val x = idx * stepX
                val normY = ((pt.score - minScore) / (maxScore - minScore)).coerceIn(0f, 1f)
                val y = size.height - (normY * size.height)
                Offset(x, y)
            }

            // Grid lines
            listOf(0.25f, 0.5f, 0.75f).forEach { g ->
                drawLine(
                    color = Color(0xFFE5E5DF),
                    start = Offset(0f, size.height * g),
                    end = Offset(size.width, size.height * g),
                    strokeWidth = 2f
                )
            }

            if (coords.size > 1) {
                val fillPath = Path().apply {
                    moveTo(coords.first().x, size.height)
                    coords.forEach { lineTo(it.x, it.y) }
                    lineTo(coords.last().x, size.height)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(LimePrimary.copy(alpha = 0.45f), Color.Transparent)
                    )
                )

                val linePath = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    for (i in 1 until coords.size) {
                        lineTo(coords[i].x, coords[i].y)
                    }
                }
                drawPath(
                    path = linePath,
                    color = DarkCharcoal,
                    style = Stroke(width = 6f, cap = StrokeCap.Round)
                )
            }

            coords.forEach { pt ->
                drawCircle(color = LimePrimary, radius = 12f, center = pt)
                drawCircle(color = DarkCharcoal, radius = 6f, center = pt)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEach { pt ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${pt.score}%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = pt.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun SkillPerformanceBars(
    skills: List<SkillPerformance>,
    modifier: Modifier = Modifier
) {
    val palette = listOf(PastelBlue, PastelPurple, PastelOrange, LimePrimary)
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        skills.forEachIndexed { idx, skill ->
            val color = palette[idx % palette.size]
            val fraction by animateFloatAsState(
                targetValue = (skill.score.coerceIn(0, 100) / 100f),
                animationSpec = tween(700),
                label = "skillBar"
            )
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = skill.skillName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                    Text(
                        text = "${skill.score}%",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                ) {
                    drawRoundRect(
                        color = SurfaceSubtle,
                        cornerRadius = CornerRadius(12f, 12f),
                        size = size
                    )
                    drawRoundRect(
                        color = color,
                        cornerRadius = CornerRadius(12f, 12f),
                        size = Size(size.width * fraction, size.height)
                    )
                }
            }
        }
    }
}

@Composable
fun AnimatedAiInterviewerOrb(
    isSpeaking: Boolean,
    isListening: Boolean,
    micLevel: Float,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "orbPulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isSpeaking) 550 else 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseFactor"
    )
    val effectiveScale = if (isListening) (1f + micLevel * 0.25f) else pulse

    Box(modifier = modifier.size(136.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val baseRadius = size.minDimension / 2.6f
            val accent = if (isListening) PastelBlue else LimePrimary
            drawCircle(
                color = accent.copy(alpha = if (isSpeaking || isListening) 0.16f else 0.08f),
                radius = baseRadius * 1.38f * effectiveScale
            )
            drawCircle(
                color = accent.copy(alpha = if (isSpeaking || isListening) 0.28f else 0.15f),
                radius = baseRadius * 1.16f * effectiveScale
            )
        }
        Box(
            modifier = Modifier
                .size(82.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = if (isListening) listOf(PastelBlue, PastelPurple)
                        else listOf(LimePrimary, Color(0xFF9DE62B))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = "AI Interviewer",
                tint = DarkCharcoal,
                modifier = Modifier.size(34.dp)
            )
        }
    }
}

@Composable
fun CameraPreviewSurface(
    useFrontCamera: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context) }

    DisposableEffect(lifecycleOwner, useFrontCamera) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        var provider: ProcessCameraProvider? = null

        providerFuture.addListener({
            runCatching {
                provider = providerFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val selector = if (useFrontCamera) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }
                provider?.unbindAll()
                provider?.bindToLifecycle(lifecycleOwner, selector, preview)
            }
        }, executor)

        onDispose {
            runCatching { provider?.unbindAll() }
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier
    )
}

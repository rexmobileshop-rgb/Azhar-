package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun AudioWaveform(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    barCount: Int = 36
) {
    val infiniteTransition = rememberInfiniteTransition(label = "waveform")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val barWidth = (width / barCount) * 0.6f
        val gap = (width / barCount) * 0.4f

        for (i in 0 until barCount) {
            val fraction = i.toFloat() / barCount
            val sinValue = kotlin.math.sin(fraction * Math.PI * 3.5 + phase).toFloat()
            val cosValue = kotlin.math.cos(fraction * Math.PI * 2.0 - phase).toFloat()

            val baseHeight = if (isPlaying) {
                // Energetic center-heavy waveform
                val centerFactor = 1f - kotlin.math.abs(fraction - 0.5f) * 1.8f
                val waveFactor = kotlin.math.abs(sinValue * 0.7f + cosValue * 0.3f)
                (0.15f + 0.85f * waveFactor) * centerFactor.coerceAtLeast(0.15f) * height
            } else {
                // Subtle breathing waveform
                val centerFactor = 1f - kotlin.math.abs(fraction - 0.5f) * 2f
                val slowBreathing = kotlin.math.sin(phase * 0.5 + fraction * Math.PI).toFloat()
                (0.08f + 0.08f * kotlin.math.abs(slowBreathing)) * centerFactor.coerceAtLeast(0.05f) * height
            }

            val barHeight = baseHeight.coerceIn(4.dp.toPx(), height)
            val x = i * (barWidth + gap) + gap / 2
            val y = (height - barHeight) / 2

            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF8A2BE2), // Neon Violet
                        Color(0xFF00FFFF), // Cyber Cyan
                        Color(0xFFFF1493)  // Neon Pink
                    )
                ),
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2, barWidth / 2)
            )
        }
    }
}

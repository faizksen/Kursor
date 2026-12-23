package dev.faizksen.kursor.designsystem.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import dev.faizksen.kursor.designsystem.KursorRadius
import dev.faizksen.kursor.designsystem.KursorTheme

private const val SweepMillis = 1200

@Composable
fun ShimmerBar(
    height: Dp,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(KursorRadius.deltaBadge),
) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(SweepMillis, easing = LinearEasing)),
        label = "shimmerSweep",
    )
    val base = KursorTheme.colorScheme.surfaceVariant
    val highlight = KursorTheme.colorScheme.outlineVariant

    Canvas(modifier = modifier.height(height).clip(shape)) {
        val width = size.width
        val start = -width + progress * width * SweepSpan

        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(base, highlight, base),
                start = Offset(start, 0f),
                end = Offset(start + width, 0f),
            ),
        )
    }
}

private const val SweepSpan = 2f

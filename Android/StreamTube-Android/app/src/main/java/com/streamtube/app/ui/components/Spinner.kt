package com.streamtube.app.ui.components

import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Material's spinner stands still when animations are off, which looks stuck: this one always turns. */
@Composable
fun CircularProgressIndicator(modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.primary, strokeWidth: Dp = 4.dp) {
    var angle by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) { while (true) withInfiniteAnimationFrameMillis { angle = (it % 1000L) * 0.36f } }
    Canvas(modifier.size(40.dp).graphicsLayer { rotationZ = angle }) {
        val stroke = strokeWidth.toPx()
        val side = size.minDimension - stroke
        drawArc(
            color, startAngle = 0f, sweepAngle = 270f, useCenter = false,
            topLeft = Offset((size.width - side) / 2f, (size.height - side) / 2f), size = Size(side, side),
            style = Stroke(stroke, cap = StrokeCap.Round),
        )
    }
}

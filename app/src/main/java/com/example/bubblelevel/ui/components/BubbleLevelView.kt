package com.example.bubblelevel.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.bubblelevel.LevelMode
import com.example.bubblelevel.ui.theme.*
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun BubbleLevelView(
    pitch: Float,
    roll: Float,
    wallAngle: Float,
    isLevel: Boolean,
    mode: LevelMode,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val animatedPitch by animateFloatAsState(
        targetValue = pitch,
        animationSpec = tween(durationMillis = 150),
        label = "pitch"
    )
    val animatedRoll by animateFloatAsState(
        targetValue = roll,
        animationSpec = tween(durationMillis = 150),
        label = "roll"
    )
    val animatedWallAngle by animateFloatAsState(
        targetValue = wallAngle,
        animationSpec = tween(durationMillis = 150),
        label = "wallAngle"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val center = Offset(size.width / 2, size.height / 2)
        
        if (mode == LevelMode.SURFACE) {
            drawSurfaceLevel(this, center, animatedPitch, animatedRoll, isLevel, isDark)
        } else {
            drawWallLevel(this, center, animatedWallAngle, isLevel, isDark)
        }
    }
}

private fun drawSurfaceLevel(
    drawScope: androidx.compose.ui.graphics.drawscope.DrawScope,
    center: Offset,
    pitch: Float,
    roll: Float,
    isLevel: Boolean,
    isDark: Boolean
) {
    with(drawScope) {
        val strokeWidth = 12.dp.toPx()
        val radius = (size.minDimension / 2.2f) - (strokeWidth / 2f)
        val primary = if (isDark) PrimaryNeon else PrimaryNeonLight
        val gridCol = if (isDark) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.05f)
        
        // 1. Background Gradient
        drawCircle(
            brush = Brush.verticalGradient(
                colors = listOf(
                    (if (isDark) Color.White else Color.Black).copy(alpha = 0.15f),
                    primary.copy(alpha = 0.25f),
                    (if (isDark) Color.Black else Color.White).copy(alpha = 0.2f)
                ),
                startY = center.y - radius,
                endY = center.y + radius
            ),
            radius = radius,
            center = center
        )

        // 2. Enhanced 3D Outer Border
        drawCircle(
            brush = Brush.verticalGradient(
                colors = listOf(
                    (if (isDark) Color.White else Color.Black).copy(alpha = 0.5f),
                    (if (isDark) Color.White else Color.Black).copy(alpha = 0.1f),
                    (if (isDark) Color.Black else Color.White).copy(alpha = 0.1f),
                    (if (isDark) Color.Black else Color.White).copy(alpha = 0.7f)
                ),
                startY = center.y - radius - strokeWidth,
                endY = center.y + radius + strokeWidth
            ),
            radius = radius + (strokeWidth / 2f),
            center = center,
            style = Stroke(width = strokeWidth)
        )

        // 3. Grid Lines
        val interval = radius / 5f
        repeat(3) { i ->
            drawCircle(
                color = gridCol,
                radius = interval * (i + 2f),
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
        }

        drawLine(color = gridCol, start = Offset(center.x - radius, center.y), end = Offset(center.x + radius, center.y), strokeWidth = 1.dp.toPx())
        drawLine(color = gridCol, start = Offset(center.x, center.y - radius), end = Offset(center.x, center.y + radius), strokeWidth = 1.dp.toPx())

        // 4. Dashed Target Circle
        val targetColor = if (isLevel) Color(0xFF8BC34A) else (if (isDark) Color.White.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.1f))
        drawCircle(
            color = targetColor,
            radius = interval,
            center = center,
            style = Stroke(width = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f))
        )

        // 5. Bubble Position
        val maxTilt = 20f
        val dx = (roll / maxTilt) * radius
        val dy = (pitch / maxTilt) * radius
        val distance = sqrt(dx * dx + dy * dy)
        val clampedDistance = distance.coerceAtMost(radius - 20.dp.toPx())
        val angle = atan2(dy, dx)
        val bubbleCenter = if (distance == 0f) center else Offset(x = center.x + cos(angle) * clampedDistance, y = center.y + sin(angle) * clampedDistance)

        drawBubble(this, bubbleCenter, isLevel, isDark)
    }
}

private fun drawWallLevel(
    drawScope: androidx.compose.ui.graphics.drawscope.DrawScope,
    center: Offset,
    wallAngle: Float,
    isLevel: Boolean,
    isDark: Boolean
) {
    with(drawScope) {
        val strokeWidth = 12.dp.toPx()
        val vialWidth = size.width - 24.dp.toPx() 
        val vialHeight = 48.dp.toPx()
        val vialRect = Size(vialWidth, vialHeight)
        val vialOffset = Offset(center.x - vialWidth / 2, center.y - vialHeight / 2)
        val primary = if (isDark) PrimaryNeon else PrimaryNeonLight
        
        // 1. Vial Background
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    (if (isDark) Color.White else Color.Black).copy(alpha = 0.15f),
                    primary.copy(alpha = 0.25f),
                    (if (isDark) Color.Black else Color.White).copy(alpha = 0.2f)
                ),
                startY = vialOffset.y,
                endY = vialOffset.y + vialHeight
            ),
            topLeft = vialOffset,
            size = vialRect,
            cornerRadius = CornerRadius(4.dp.toPx())
        )
        
        // 2. Outer Border
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    (if (isDark) Color.White else Color.Black).copy(alpha = 0.5f),
                    (if (isDark) Color.White else Color.Black).copy(alpha = 0.1f),
                    (if (isDark) Color.Black else Color.White).copy(alpha = 0.1f),
                    (if (isDark) Color.Black else Color.White).copy(alpha = 0.7f)
                ),
                startY = vialOffset.y - strokeWidth,
                endY = vialOffset.y + vialHeight + strokeWidth
            ),
            topLeft = Offset(vialOffset.x - (strokeWidth / 2f), vialOffset.y - (strokeWidth / 2f)),
            size = Size(vialWidth + strokeWidth, vialHeight + strokeWidth),
            cornerRadius = CornerRadius(4.dp.toPx() + (strokeWidth / 2f)),
            style = Stroke(width = strokeWidth)
        )
        
        // 3. Target Lines
        val targetColor = if (isLevel) Color(0xFF8BC34A) else (if (isDark) Color.White.copy(alpha = 0.2f) else Color.Black.copy(alpha = 0.2f))
        val lineGap = 6.dp.toPx()
        val centerWidth = 48.dp.toPx()
        val indicatorStroke = 2.dp.toPx()
        
        drawLine(color = targetColor, start = Offset(center.x - centerWidth / 2, vialOffset.y), end = Offset(center.x - centerWidth / 2, vialOffset.y + vialHeight), strokeWidth = indicatorStroke)
        drawLine(color = targetColor, start = Offset(center.x - centerWidth / 2 - lineGap, vialOffset.y), end = Offset(center.x - centerWidth / 2 - lineGap, vialOffset.y + vialHeight), strokeWidth = indicatorStroke)
        drawLine(color = targetColor, start = Offset(center.x + centerWidth / 2, vialOffset.y), end = Offset(center.x + centerWidth / 2, vialOffset.y + vialHeight), strokeWidth = indicatorStroke)
        drawLine(color = targetColor, start = Offset(center.x + centerWidth / 2 + lineGap, vialOffset.y), end = Offset(center.x + centerWidth / 2 + lineGap, vialOffset.y + vialHeight), strokeWidth = indicatorStroke)

        // 4. Bubble Position
        val maxTilt = 15f
        val movementRange = (vialWidth / 2) - 50.dp.toPx()
        val displacement = (wallAngle / maxTilt) * movementRange
        val bubbleCenter = Offset(x = (center.x + displacement).coerceIn(vialOffset.x + 40.dp.toPx(), vialOffset.x + vialWidth - 40.dp.toPx()), y = center.y)
        
        drawEllipticalBubble(this, bubbleCenter, isLevel, isDark)
    }
}

private fun drawBubble(
    drawScope: androidx.compose.ui.graphics.drawscope.DrawScope,
    bubbleCenter: Offset,
    isLevel: Boolean,
    isDark: Boolean
) {
    with(drawScope) {
        val bubbleRadius = 24.dp.toPx()
        val glowRadius = 42.dp.toPx()
        val primary = if (isDark) PrimaryNeon else PrimaryNeonLight
        val bubbleBaseColor = if (isLevel) Color(0xFF8BC34A) else primary
        val bubbleDeepColor = if (isLevel) Color(0xFF33691E) else Color(0xFF6B8E23)

        drawCircle(brush = Brush.radialGradient(colors = listOf(bubbleBaseColor.copy(alpha = 0.3f), Color.Transparent), center = bubbleCenter, radius = glowRadius), radius = glowRadius, center = bubbleCenter)
        drawCircle(brush = Brush.radialGradient(colors = listOf(bubbleBaseColor, bubbleDeepColor), center = bubbleCenter.copy(x = bubbleCenter.x - 6.dp.toPx(), y = bubbleCenter.y - 6.dp.toPx()), radius = bubbleRadius), radius = bubbleRadius, center = bubbleCenter)
        drawCircle(color = Color.White.copy(alpha = if (isLevel) 0.2f else 0.4f), radius = 7.dp.toPx(), center = Offset(bubbleCenter.x - 8.dp.toPx(), bubbleCenter.y - 8.dp.toPx()))
    }
}

private fun drawEllipticalBubble(
    drawScope: androidx.compose.ui.graphics.drawscope.DrawScope,
    bubbleCenter: Offset,
    isLevel: Boolean,
    isDark: Boolean
) {
    with(drawScope) {
        val bubbleWidth = 42.dp.toPx()
        val bubbleHeight = 32.dp.toPx()
        val primary = if (isDark) PrimaryNeon else PrimaryNeonLight
        val bubbleBaseColor = if (isLevel) Color(0xFF8BC34A) else primary
        val bubbleDeepColor = if (isLevel) Color(0xFF33691E) else Color(0xFF6B8E23)

        drawOval(brush = Brush.radialGradient(colors = listOf(bubbleBaseColor.copy(alpha = 0.25f), Color.Transparent), center = bubbleCenter, radius = bubbleWidth * 0.8f), topLeft = Offset(bubbleCenter.x - bubbleWidth * 0.8f, bubbleCenter.y - bubbleHeight * 0.8f), size = Size(bubbleWidth * 1.6f, bubbleHeight * 1.6f))
        drawOval(brush = Brush.radialGradient(colors = listOf(bubbleBaseColor, bubbleDeepColor), center = bubbleCenter.copy(x = bubbleCenter.x - 8.dp.toPx(), y = bubbleCenter.y - 4.dp.toPx()), radius = bubbleWidth / 2), topLeft = Offset(bubbleCenter.x - bubbleWidth / 2, bubbleCenter.y - bubbleHeight / 2), size = Size(bubbleWidth, bubbleHeight))
        drawOval(color = Color.White.copy(alpha = if (isLevel) 0.15f else 0.35f), topLeft = Offset(bubbleCenter.x - 12.dp.toPx(), bubbleCenter.y - 10.dp.toPx()), size = Size(14.dp.toPx(), 8.dp.toPx()))
    }
}

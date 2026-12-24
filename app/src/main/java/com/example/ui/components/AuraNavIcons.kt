package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Instagram-style Reels / short-video icon (rounded clapperboard frame + play triangle).
 */
fun auraReelsIcon(filled: Boolean): ImageVector = ImageVector.Builder(
    name = if (filled) "AuraReelsFilled" else "AuraReelsOutlined",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
).apply {
    val stroke = SolidColor(Color.White)
    if (filled) {
        // Outer rounded square with cut-out clapper lines & play triangle (even-odd fill)
        path(
            fill = stroke,
            pathFillType = PathFillType.EvenOdd,
        ) {
            // Outer rounded box: (2.5, 2.5) to (21.5, 21.5), r=5
            moveTo(7.5f, 2.5f)
            lineTo(16.5f, 2.5f)
            curveTo(19.26f, 2.5f, 21.5f, 4.74f, 21.5f, 7.5f)
            lineTo(21.5f, 16.5f)
            curveTo(21.5f, 19.26f, 19.26f, 21.5f, 16.5f, 21.5f)
            lineTo(7.5f, 21.5f)
            curveTo(4.74f, 21.5f, 2.5f, 19.26f, 2.5f, 16.5f)
            lineTo(2.5f, 7.5f)
            curveTo(2.5f, 4.74f, 4.74f, 2.5f, 7.5f, 2.5f)
            close()

            // Play triangle cutout in center-lower body
            moveTo(10.0f, 11.4f)
            lineTo(10.0f, 17.6f)
            curveTo(10.0f, 18.0f, 10.43f, 18.25f, 10.78f, 18.04f)
            lineTo(15.9f, 14.94f)
            curveTo(16.23f, 14.74f, 16.23f, 14.26f, 15.9f, 14.06f)
            lineTo(10.78f, 10.96f)
            curveTo(10.43f, 10.75f, 10.0f, 11.0f, 10.0f, 11.4f)
            close()
        }
        // Horizontal clapper bar carved in dark-neutral overlay via stroke-like cutout
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.6f,
            strokeLineCap = StrokeCap.Round,
        ) {
            moveTo(2.5f, 8.2f)
            lineTo(21.5f, 8.2f)
            moveTo(8.0f, 2.6f)
            lineTo(10.8f, 8.2f)
            moveTo(13.8f, 2.6f)
            lineTo(16.6f, 8.2f)
        }
    } else {
        // Outer rounded square outline
        path(
            fill = null,
            stroke = stroke,
            strokeLineWidth = 1.85f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(7.5f, 2.8f)
            lineTo(16.5f, 2.8f)
            curveTo(19.1f, 2.8f, 21.2f, 4.9f, 21.2f, 7.5f)
            lineTo(21.2f, 16.5f)
            curveTo(21.2f, 19.1f, 19.1f, 21.2f, 16.5f, 21.2f)
            lineTo(7.5f, 21.2f)
            curveTo(4.9f, 21.2f, 2.8f, 19.1f, 2.8f, 16.5f)
            lineTo(2.8f, 7.5f)
            curveTo(2.8f, 4.9f, 4.9f, 2.8f, 7.5f, 2.8f)
            close()

            // Clapper bar and two diagonal ticks
            moveTo(2.8f, 8.2f)
            lineTo(21.2f, 8.2f)
            moveTo(8.2f, 2.9f)
            lineTo(10.8f, 8.2f)
            moveTo(13.8f, 2.9f)
            lineTo(16.4f, 8.2f)
        }
        // Center play triangle
        path(
            fill = null,
            stroke = stroke,
            strokeLineWidth = 1.85f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(10.2f, 11.7f)
            lineTo(10.2f, 17.5f)
            lineTo(15.2f, 14.6f)
            close()
        }
    }
}.build()

/**
 * Instagram-style Direct Messages paper-plane icon.
 */
fun auraPaperPlaneIcon(filled: Boolean): ImageVector = ImageVector.Builder(
    name = if (filled) "AuraPaperPlaneFilled" else "AuraPaperPlaneOutlined",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
).apply {
    val paint = SolidColor(Color.White)
    if (filled) {
        path(
            fill = paint,
            stroke = paint,
            strokeLineWidth = 0.8f,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            // Outer sleek paper plane
            moveTo(21.4f, 3.2f)
            lineTo(2.6f, 9.6f)
            curveTo(2.0f, 9.8f, 2.0f, 10.65f, 2.6f, 10.88f)
            lineTo(9.35f, 13.45f)
            lineTo(11.95f, 20.6f)
            curveTo(12.18f, 21.22f, 13.06f, 21.24f, 13.3f, 20.62f)
            lineTo(21.8f, 3.9f)
            curveTo(22.0f, 3.45f, 21.82f, 3.05f, 21.4f, 3.2f)
            close()
        }
        // Subtle fold crease line inside filled plane
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.4f,
            strokeLineCap = StrokeCap.Round,
        ) {
            moveTo(21.0f, 3.8f)
            lineTo(9.6f, 13.6f)
        }
    } else {
        path(
            fill = null,
            stroke = paint,
            strokeLineWidth = 1.85f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(21.6f, 3.2f)
            lineTo(2.5f, 9.7f)
            lineTo(9.5f, 13.4f)
            lineTo(12.5f, 20.8f)
            close()

            moveTo(9.5f, 13.4f)
            lineTo(21.4f, 3.4f)
        }
    }
}.build()

package com.example.hazora.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DeepCharcoal

data class NfpaRating(
    val healthBlue: Int = 1,
    val flammabilityRed: Int = 0,
    val instabilityYellow: Int = 0,
    val specialWhite: String = ""
)

@Composable
fun NfpaDiamondCanvas(
    rating: NfpaRating,
    modifier: Modifier = Modifier,
    size: Dp = 80.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f

        val strokeColor = DeepCharcoal
        val strokeWidth = 2.dp.toPx()

        // 1. Top Quadrant: Flammability (Red)
        val topPath = Path().apply {
            moveTo(cx, 0f)
            lineTo(w * 0.75f, cy * 0.5f)
            lineTo(cx, cy)
            lineTo(w * 0.25f, cy * 0.5f)
            close()
        }
        drawPath(topPath, Color(0xFFDC2626)) // Safety Red
        drawPath(topPath, strokeColor, style = Stroke(width = strokeWidth))

        // 2. Left Quadrant: Health (Blue)
        val leftPath = Path().apply {
            moveTo(0f, cy)
            lineTo(w * 0.25f, cy * 0.5f)
            lineTo(cx, cy)
            lineTo(w * 0.25f, cy * 1.5f)
            close()
        }
        drawPath(leftPath, Color(0xFF2563EB)) // Royal Blue
        drawPath(leftPath, strokeColor, style = Stroke(width = strokeWidth))

        // 3. Right Quadrant: Instability / Reactivity (Yellow)
        val rightPath = Path().apply {
            moveTo(w, cy)
            lineTo(w * 0.75f, cy * 0.5f)
            lineTo(cx, cy)
            lineTo(w * 0.75f, cy * 1.5f)
            close()
        }
        drawPath(rightPath, Color(0xFFFACC15)) // Vivid Yellow
        drawPath(rightPath, strokeColor, style = Stroke(width = strokeWidth))

        // 4. Bottom Quadrant: Special Hazards (White)
        val bottomPath = Path().apply {
            moveTo(cx, h)
            lineTo(w * 0.75f, cy * 1.5f)
            lineTo(cx, cy)
            lineTo(w * 0.25f, cy * 1.5f)
            close()
        }
        drawPath(bottomPath, Color.White)
        drawPath(bottomPath, strokeColor, style = Stroke(width = strokeWidth))

        // Draw Rating Digits
        val paint = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = w * 0.18f
            textAlign = android.graphics.Paint.Align.CENTER
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            isAntiAlias = true
        }

        // Top number (Flammability)
        drawContext.canvas.nativeCanvas.drawText(
            rating.flammabilityRed.toString(),
            cx,
            cy * 0.44f,
            paint
        )

        // Left number (Health)
        drawContext.canvas.nativeCanvas.drawText(
            rating.healthBlue.toString(),
            w * 0.25f,
            cy * 1.08f,
            paint
        )

        // Right number (Instability) - dark text on yellow
        paint.color = android.graphics.Color.BLACK
        drawContext.canvas.nativeCanvas.drawText(
            rating.instabilityYellow.toString(),
            w * 0.75f,
            cy * 1.08f,
            paint
        )

        // Bottom text (Special Hazard)
        paint.textSize = if (rating.specialWhite.length > 2) w * 0.13f else w * 0.16f
        val specialText = if (rating.specialWhite.isBlank()) "—" else rating.specialWhite
        drawContext.canvas.nativeCanvas.drawText(
            specialText,
            cx,
            cy * 1.70f,
            paint
        )
    }
}

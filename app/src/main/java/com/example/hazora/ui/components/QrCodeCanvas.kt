package com.example.hazora.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DeepCharcoal
import com.example.ui.theme.PureWhite
import java.nio.charset.StandardCharsets

@Composable
fun QrCodeCanvas(
    content: String,
    modifier: Modifier = Modifier,
    size: Dp = 180.dp,
    qrColor: Color = DeepCharcoal,
    backgroundColor: Color = PureWhite
) {
    val matrixSize = 25
    val bitMatrix = remember(content) {
        generateQrBitMatrix(content, matrixSize)
    }

    Box(
        modifier = modifier
            .size(size)
            .background(backgroundColor, RoundedCornerShape(8.dp))
            .border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(8.dp))
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cellWidth = this.size.width / matrixSize
            val cellHeight = this.size.height / matrixSize

            for (row in 0 until matrixSize) {
                for (col in 0 until matrixSize) {
                    if (bitMatrix[row][col]) {
                        drawRect(
                            color = qrColor,
                            topLeft = Offset(col * cellWidth, row * cellHeight),
                            size = Size(cellWidth * 1.02f, cellHeight * 1.02f)
                        )
                    }
                }
            }
        }
    }
}

private fun generateQrBitMatrix(text: String, size: Int): Array<BooleanArray> {
    val matrix = Array(size) { BooleanArray(size) { false } }

    fun drawFinder(r0: Int, c0: Int) {
        for (r in 0 until 7) {
            for (c in 0 until 7) {
                val isOuter = r == 0 || r == 6 || c == 0 || c == 6
                val isInner = r in 2..4 && c in 2..4
                matrix[r0 + r][c0 + c] = isOuter || isInner
            }
        }
    }

    // Top-left, top-right, bottom-left finder patterns
    drawFinder(0, 0)
    drawFinder(0, size - 7)
    drawFinder(size - 7, 0)

    // Timing patterns
    for (i in 8 until size - 8) {
        matrix[6][i] = i % 2 == 0
        matrix[i][6] = i % 2 == 0
    }

    // Alignment pattern
    val alignR = size - 9
    val alignC = size - 9
    for (r in -2..2) {
        for (c in -2..2) {
            val isBorder = kotlin.math.abs(r) == 2 || kotlin.math.abs(c) == 2
            val isCenter = r == 0 && c == 0
            matrix[alignR + r][alignC + c] = isBorder || isCenter
        }
    }

    // Pseudo-random data bits based on input hash & characters
    val bytes = text.toByteArray(StandardCharsets.UTF_8)
    var bitIndex = 0
    val totalBits = bytes.size * 8

    for (row in 0 until size) {
        for (col in 0 until size) {
            // Skip finder zones
            val inTopLeft = row < 8 && col < 8
            val inTopRight = row < 8 && col >= size - 8
            val inBottomLeft = row >= size - 8 && col < 8
            val inAlignment = row in (alignR - 2)..(alignR + 2) && col in (alignC - 2)..(alignC + 2)
            val inTiming = row == 6 || col == 6

            if (!inTopLeft && !inTopRight && !inBottomLeft && !inAlignment && !inTiming) {
                val byteVal = if (bytes.isNotEmpty()) bytes[(bitIndex / 8) % bytes.size].toInt() else 42
                val bitVal = ((byteVal shr (bitIndex % 8)) and 1) == 1
                val mask = (row + col) % 3 == 0
                matrix[row][col] = bitVal xor mask
                bitIndex++
            }
        }
    }

    return matrix
}

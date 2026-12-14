/*
 * Copyright © 2017-2025 WireGuard LLC. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */
package com.wireguard.android.core.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wireguard.android.core.telemetry.Series

/**
 * Sparkline en vivo. [series] es una lambda: el valor se lee dentro de la fase de dibujo,
 * así cada tick solo invalida el Canvas (sin recomponer ni re-medir el árbol).
 */
@Composable
fun Sparkline(
    series: () -> Series,
    color: Color,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 2.5.dp,
    capacity: Int = Series.CAPACITY,
    grid: Color? = null,
) {
    Canvas(modifier) {
        if (grid != null) {
            val cols = 8; val rows = 3
            for (i in 1 until cols) drawLine(grid, Offset(size.width * i / cols, 0f), Offset(size.width * i / cols, size.height), 1f)
            for (j in 1 until rows) drawLine(grid, Offset(0f, size.height * j / rows), Offset(size.width, size.height * j / rows), 1f)
        }
        val v = series().values
        if (v.size < 2) return@Canvas
        val max = (v.maxOrNull() ?: 0f).coerceAtLeast(0.05f) * 1.15f
        val step = size.width / (capacity - 1)
        val x0 = size.width - step * (v.size - 1)
        val sw = strokeWidth.toPx()
        fun y(f: Float) = size.height - sw - (f / max) * (size.height - 2 * sw)
        val line = Path().apply {
            moveTo(x0, y(v[0]))
            for (i in 1 until v.size) {
                val px = x0 + step * (i - 1); val cx = x0 + step * i
                val mid = (px + cx) / 2
                cubicTo(mid, y(v[i - 1]), mid, y(v[i]), cx, y(v[i]))
            }
        }
        val fill = Path().apply {
            addPath(line)
            lineTo(size.width, size.height); lineTo(x0, size.height); close()
        }
        drawPath(fill, Brush.verticalGradient(listOf(color.copy(alpha = 0.32f), color.copy(alpha = 0f))))
        drawPath(line, color, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

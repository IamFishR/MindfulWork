package com.app.mindfulwork.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.unit.dp
import com.app.mindfulwork.data.HourlyUsage
import com.app.mindfulwork.ui.theme.LocalGeistColors

@Composable
fun UsageChart(
    points: List<HourlyUsage>,
    modifier: Modifier = Modifier
) {
    val colors = LocalGeistColors.current
    val line = colors.textPrimary
    val fill = colors.chartFill
    val axis = colors.textMuted.copy(alpha = 0.45f)

    Canvas(modifier = modifier.fillMaxSize()) {
        if (points.isEmpty()) return@Canvas
        val left = 36.dp.toPx()
        val right = size.width - 8.dp.toPx()
        val top = 12.dp.toPx()
        val bottom = size.height - 28.dp.toPx()
        val maxY = (points.maxOf { it.minutes }.coerceAtLeast(60f))
        val stepX = if (points.size == 1) 0f else (right - left) / (points.size - 1)

        val coords = points.mapIndexed { index, hour ->
            val x = left + index * stepX
            val y = bottom - (hour.minutes / maxY) * (bottom - top)
            Offset(x, y)
        }

        val fillPath = Path().apply {
            moveTo(coords.first().x, bottom)
            lineTo(coords.first().x, coords.first().y)
            for (i in 1 until coords.size) {
                val prev = coords[i - 1]
                val cur = coords[i]
                val cpx = (prev.x + cur.x) / 2f
                cubicTo(cpx, prev.y, cpx, cur.y, cur.x, cur.y)
            }
            lineTo(coords.last().x, bottom)
            close()
        }
        drawPath(fillPath, fill, style = Fill)

        val strokePath = Path().apply {
            moveTo(coords.first().x, coords.first().y)
            for (i in 1 until coords.size) {
                val prev = coords[i - 1]
                val cur = coords[i]
                val cpx = (prev.x + cur.x) / 2f
                cubicTo(cpx, prev.y, cpx, cur.y, cur.x, cur.y)
            }
        }
        drawPath(
            strokePath,
            line,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        coords.forEach { drawCircle(line, radius = 4.dp.toPx(), center = it) }

        drawLine(axis, Offset(left, bottom), Offset(right, bottom), strokeWidth = 1.dp.toPx())
        listOf(0f, 0.33f, 0.66f, 1f).forEach { t ->
            val y = bottom - t * (bottom - top)
            drawLine(
                axis,
                Offset(left, y),
                Offset(right, y),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 8f))
            )
        }
    }
}

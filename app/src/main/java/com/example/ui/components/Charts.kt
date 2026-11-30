package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.data.model.GrowthPoint
import com.example.ui.theme.CinemaRed
import com.example.ui.theme.DeepCrimson
import com.example.ui.theme.GlassHighlight
import com.example.ui.theme.MutedGray
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SubtleBorder

@Composable
fun GrowthLineChart(
    points: List<GrowthPoint>,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) {
        Text(
            text = "هێشتا داتای گەشە تۆمار نەکراوە",
            style = MaterialTheme.typography.bodySmall,
            color = MutedGray
        )
        return
    }

    val maxCount = (points.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
        ) {
            val w = size.width
            val h = size.height
            val padTop = 16f
            val padBottom = 18f
            val usableH = (h - padTop - padBottom).coerceAtLeast(20f)

            // Horizontal grid lines
            for (i in 0..3) {
                val y = padTop + usableH * (i / 3f)
                drawLine(
                    color = SubtleBorder.copy(alpha = 0.55f),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.5f
                )
            }

            val coords = points.mapIndexed { idx, pt ->
                val x = if (points.size == 1) w / 2f else (idx.toFloat() / (points.size - 1)) * (w - 32f) + 16f
                val y = padTop + usableH * (1f - (pt.count.toFloat() / maxCount.toFloat()))
                Offset(x, y)
            }

            if (coords.size >= 2) {
                val linePath = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    for (i in 1 until coords.size) {
                        val prev = coords[i - 1]
                        val curr = coords[i]
                        val midX = (prev.x + curr.x) / 2f
                        cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                    }
                }

                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(coords.last().x, h - padBottom)
                    lineTo(coords.first().x, h - padBottom)
                    close()
                }

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            CinemaRed.copy(alpha = 0.36f),
                            DeepCrimson.copy(alpha = 0.04f),
                            Color.Transparent
                        )
                    )
                )

                drawPath(
                    path = linePath,
                    color = CinemaRed,
                    style = Stroke(width = 5f, cap = StrokeCap.Round)
                )
            }

            coords.forEach { pt ->
                drawCircle(
                    color = CinemaRed.copy(alpha = 0.32f),
                    radius = 12f,
                    center = pt
                )
                drawCircle(
                    color = PureWhite,
                    radius = 5.5f,
                    center = pt
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEach { pt ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = pt.count.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = PureWhite
                    )
                    Text(
                        text = pt.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedGray
                    )
                }
            }
        }
    }
}

data class BreakdownSegment(
    val label: String,
    val count: Int,
    val color: Color
)

@Composable
fun DistributionBreakdownBar(
    segments: List<BreakdownSegment>,
    modifier: Modifier = Modifier
) {
    val total = segments.sumOf { it.count }.coerceAtLeast(1)
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(RoundedCornerShape(50))
                .background(GlassHighlight)
        ) {
            segments.filter { it.count > 0 }.forEach { seg ->
                Box(
                    modifier = Modifier
                        .weight(seg.count.toFloat() / total.toFloat())
                        .height(12.dp)
                        .background(seg.color)
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            segments.forEach { seg ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(seg.color)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${seg.label} (${seg.count})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedGray
                    )
                }
            }
        }
    }
}

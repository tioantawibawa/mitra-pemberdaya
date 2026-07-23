package id.bri.mitrapemberdaya.core.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import id.bri.mitrapemberdaya.core.ui.theme.OrangeAccent

/**
 * Grafik garis sederhana omzet vs biaya (docs/05 S3c). [series] oldest → newest.
 * Canvas ringan tanpa library chart (docs/02 §1).
 */
@Composable
fun RevenueChart(
    revenues: List<Long>,
    costs: List<Long>,
    modifier: Modifier = Modifier,
) {
    val revenueColor = MaterialTheme.colorScheme.primary
    val costColor = OrangeAccent
    val maxValue = (revenues + costs).maxOrNull()?.coerceAtLeast(1L) ?: 1L

    androidx.compose.foundation.layout.Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(12.dp),
        ) {
            Canvas(modifier = Modifier.fillMaxWidth().height(136.dp)) {
                drawSeries(revenues, maxValue, revenueColor)
                drawSeries(costs, maxValue, costColor)
            }
        }
        Row(
            modifier = Modifier.padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            LegendDot("Omzet", revenueColor)
            LegendDot("Biaya", costColor)
        }
    }
}

private fun DrawScope.drawSeries(values: List<Long>, maxValue: Long, color: Color) {
    if (values.isEmpty()) return
    val w = size.width
    val h = size.height
    val stepX = if (values.size > 1) w / (values.size - 1) else 0f
    fun pointAt(i: Int): Offset {
        val x = if (values.size > 1) stepX * i else w / 2f
        val y = h - (values[i].toFloat() / maxValue) * h
        return Offset(x, y)
    }
    if (values.size == 1) {
        drawCircle(color, radius = 6f, center = pointAt(0))
        return
    }
    val path = Path().apply {
        moveTo(pointAt(0).x, pointAt(0).y)
        for (i in 1 until values.size) lineTo(pointAt(i).x, pointAt(i).y)
    }
    drawPath(path, color, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 5f))
    values.indices.forEach { drawCircle(color, radius = 5f, center = pointAt(it)) }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(50))
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 6.dp),
        )
    }
}

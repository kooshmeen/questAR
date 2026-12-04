package ro.kooshmeen.questar.ui.screens.escaperoom

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

private val START_COLOR = Color(0xFF2E7D32)
private const val MIN_SPAN_M = 4.0
private const val MARGIN_M = 0.5
private const val MAX_GRID_LINES = 10

data class TrackPoint(val x: Double, val y: Double)

class PlotTrack(val points: List<TrackPoint>, val color: Color, val showPoints: Boolean)

/** Top-down view, up = the direction facing at start. */
@Composable
fun TrajectoryPlot(tracks: List<PlotTrack>, modifier: Modifier = Modifier) {
    val backgroundColor = MaterialTheme.colorScheme.surfaceVariant
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val axisColor = MaterialTheme.colorScheme.outline
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val endColor = MaterialTheme.colorScheme.error
    val textMeasurer = rememberTextMeasurer()

    Canvas(modifier.clip(RoundedCornerShape(12.dp)).background(backgroundColor)) {
        // origin always in view
        var minX = 0.0
        var maxX = 0.0
        var minY = 0.0
        var maxY = 0.0
        for (track in tracks) {
            for (point in track.points) {
                minX = min(minX, point.x)
                maxX = max(maxX, point.x)
                minY = min(minY, point.y)
                maxY = max(maxY, point.y)
            }
        }
        val centerX = (minX + maxX) / 2
        val centerY = (minY + maxY) / 2
        val spanX = max(maxX - minX + 2 * MARGIN_M, MIN_SPAN_M)
        val spanY = max(maxY - minY + 2 * MARGIN_M, MIN_SPAN_M)
        val pxPerMeter = min(size.width / spanX, size.height / spanY)

        fun toPx(x: Double, y: Double) = Offset(
            (size.width / 2 + (x - centerX) * pxPerMeter).toFloat(),
            (size.height / 2 - (y - centerY) * pxPerMeter).toFloat()
        )

        val halfWidthM = size.width / 2 / pxPerMeter
        val halfHeightM = size.height / 2 / pxPerMeter
        val gridM = gridStepMeters(2 * max(halfWidthM, halfHeightM))
        for (i in ceil((centerX - halfWidthM) / gridM).toInt()..floor((centerX + halfWidthM) / gridM).toInt()) {
            val gx = i * gridM.toDouble()
            drawLine(
                color = if (i == 0) axisColor else gridColor,
                start = toPx(gx, centerY - halfHeightM),
                end = toPx(gx, centerY + halfHeightM),
                strokeWidth = if (i == 0) 2f else 1f
            )
        }
        for (i in ceil((centerY - halfHeightM) / gridM).toInt()..floor((centerY + halfHeightM) / gridM).toInt()) {
            val gy = i * gridM.toDouble()
            drawLine(
                color = if (i == 0) axisColor else gridColor,
                start = toPx(centerX - halfWidthM, gy),
                end = toPx(centerX + halfWidthM, gy),
                strokeWidth = if (i == 0) 2f else 1f
            )
        }
        drawText(
            textMeasurer,
            "grid $gridM m",
            topLeft = Offset(8.dp.toPx(), 6.dp.toPx()),
            style = TextStyle(color = labelColor, fontSize = 12.sp)
        )

        for (track in tracks) {
            val path = Path()
            val origin = toPx(0.0, 0.0)
            path.moveTo(origin.x, origin.y)
            for (point in track.points) {
                val p = toPx(point.x, point.y)
                path.lineTo(p.x, p.y)
            }
            drawPath(path, track.color, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            if (track.showPoints) {
                for (point in track.points) {
                    drawCircle(track.color, radius = 3.dp.toPx(), center = toPx(point.x, point.y))
                }
            }
        }
        drawCircle(START_COLOR, radius = 7.dp.toPx(), center = toPx(0.0, 0.0))
        for (track in tracks) {
            val last = track.points.lastOrNull()
            if (last != null) drawCircle(endColor, radius = 6.dp.toPx(), center = toPx(last.x, last.y))
        }
    }
}

// 1-2-5 steps => at most MAX_GRID_LINES lines across however far a track wanders
private fun gridStepMeters(visibleSpanM: Double): Int {
    if (!visibleSpanM.isFinite()) return 1
    var magnitude = 1
    while (true) {
        for (m in intArrayOf(1, 2, 5)) {
            if (visibleSpanM / (m * magnitude) <= MAX_GRID_LINES) return m * magnitude
        }
        magnitude *= 10
    }
}

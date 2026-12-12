package app.prasna.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import app.prasna.core.Sign
import app.prasna.data.ChartStyle

data class ChartItem(val text: String, val color: Color, val bold: Boolean = false)

/**
 * A rasi-style chart in South Indian (default), North Indian or East Indian layout.
 * [items] maps each sign to the labels drawn inside it.
 */
@Composable
fun AstroChart(
    items: Map<Sign, List<ChartItem>>,
    lagna: Sign,
    style: ChartStyle,
    centreTitle: String,
    centreLines: List<String>,
    modifier: Modifier = Modifier,
    showTamil: Boolean = false,
) {
    val tm = rememberTextMeasurer()
    val line = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
    val onSurface = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val fill = MaterialTheme.colorScheme.surfaceContainerLowest
    val lagnaFill = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
    Canvas(modifier.fillMaxWidth().aspectRatio(1f)) {
        drawRect(fill)
        when (style) {
            ChartStyle.SOUTH -> south(tm, items, lagna, line, onSurface, muted, lagnaFill, centreTitle, centreLines, showTamil)
            ChartStyle.NORTH -> north(tm, items, lagna, line, onSurface, muted, centreTitle)
            ChartStyle.EAST -> east(tm, items, lagna, line, onSurface, muted, lagnaFill, centreTitle, centreLines)
        }
    }
}

private val SOUTH_CELLS = mapOf(
    Sign.PISCES to (0 to 0), Sign.ARIES to (1 to 0), Sign.TAURUS to (2 to 0), Sign.GEMINI to (3 to 0),
    Sign.CANCER to (3 to 1), Sign.LEO to (3 to 2), Sign.VIRGO to (3 to 3), Sign.LIBRA to (2 to 3),
    Sign.SCORPIO to (1 to 3), Sign.SAGITTARIUS to (0 to 3), Sign.CAPRICORN to (0 to 2), Sign.AQUARIUS to (0 to 1),
)

private fun DrawScope.drawItems(tm: TextMeasurer, list: List<ChartItem>, centre: Offset, boxW: Float, boxH: Float) {
    if (list.isEmpty()) return
    val n = list.size
    val cols = if (n > 4) 2 else 1
    val rows = (n + cols - 1) / cols
    val maxFont = (boxH / (rows + 0.6f)) / density / 1.25f
    val fontSp = minOf(13f, maxFont, (boxW / cols) / density / 4.2f).coerceAtLeast(7f)
    val lineH = fontSp * density * 1.25f
    val top = centre.y - rows * lineH / 2
    list.forEachIndexed { i, it ->
        val r = i / cols
        val c = i % cols
        val colW = boxW / cols
        val res = tm.measure(it.text, TextStyle(color = it.color, fontSize = fontSp.sp, fontWeight = if (it.bold) FontWeight.Bold else FontWeight.SemiBold, textAlign = TextAlign.Center))
        val cx = centre.x - boxW / 2 + colW * c + colW / 2
        drawText(res, topLeft = Offset(cx - res.size.width / 2f, top + r * lineH))
    }
}

private fun DrawScope.label(tm: TextMeasurer, text: String, at: Offset, color: Color, size: Float, bold: Boolean = false) {
    val res = tm.measure(text, TextStyle(color = color, fontSize = size.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal))
    drawText(res, topLeft = Offset(at.x - res.size.width / 2f, at.y - res.size.height / 2f))
}

private fun DrawScope.south(
    tm: TextMeasurer, items: Map<Sign, List<ChartItem>>, lagna: Sign, line: Color, text: Color, muted: Color, lagnaFill: Color,
    title: String, lines: List<String>, tamil: Boolean,
) {
    val cw = size.width / 4
    val ch = size.height / 4
    val stroke = 1.4f * density
    for ((sign, cell) in SOUTH_CELLS) {
        val tl = Offset(cell.first * cw, cell.second * ch)
        if (sign == lagna) {
            drawRect(lagnaFill, tl, Size(cw, ch))
            // Traditional slanted stroke marking the Lagna.
            drawLine(line, tl + Offset(0f, ch * 0.28f), tl + Offset(cw * 0.28f, 0f), stroke * 1.4f)
        }
        drawRect(line, tl, Size(cw, ch), style = Stroke(stroke))
        label(tm, if (tamil) sign.tamil else sign.short, tl + Offset(cw - 14f * density, ch - 8f * density), muted, 8.5f)
        drawItems(tm, items[sign].orEmpty(), tl + Offset(cw / 2, ch / 2 - 2 * density), cw - 6 * density, ch - 14 * density)
    }
    // Centre block.
    drawRect(line, Offset(cw, ch), Size(cw * 2, ch * 2), style = Stroke(stroke))
    label(tm, title, Offset(size.width / 2, ch + ch * 0.55f), text, 15f, bold = true)
    lines.take(5).forEachIndexed { i, s -> label(tm, s, Offset(size.width / 2, ch + ch * 0.95f + i * 15f * density), muted, 10.5f) }
}

private fun DrawScope.north(tm: TextMeasurer, items: Map<Sign, List<ChartItem>>, lagna: Sign, line: Color, text: Color, muted: Color, title: String) {
    val w = size.width
    val h = size.height
    val stroke = 1.4f * density
    drawRect(line, Offset.Zero, size, style = Stroke(stroke))
    drawLine(line, Offset(0f, 0f), Offset(w, h), stroke)
    drawLine(line, Offset(w, 0f), Offset(0f, h), stroke)
    val diamond = Path().apply { moveTo(w / 2, 0f); lineTo(w, h / 2); lineTo(w / 2, h); lineTo(0f, h / 2); close() }
    drawPath(diamond, line, style = Stroke(stroke))
    // House centres (house 1 = top centre diamond, counter-clockwise).
    val centres = listOf(
        0.5f to 0.25f, 0.25f to 0.1f, 0.1f to 0.25f, 0.25f to 0.5f, 0.1f to 0.75f, 0.25f to 0.9f,
        0.5f to 0.75f, 0.75f to 0.9f, 0.9f to 0.75f, 0.75f to 0.5f, 0.9f to 0.25f, 0.75f to 0.1f,
    )
    // Where the sign number sits (towards the centre of the chart).
    val numberAt = listOf(
        0.5f to 0.43f, 0.25f to 0.2f, 0.2f to 0.25f, 0.43f to 0.5f, 0.2f to 0.75f, 0.25f to 0.8f,
        0.5f to 0.57f, 0.75f to 0.8f, 0.8f to 0.75f, 0.57f to 0.5f, 0.8f to 0.25f, 0.75f to 0.2f,
    )
    for (hIdx in 0 until 12) {
        val sign = lagna.plus(hIdx)
        val (nx, ny) = numberAt[hIdx]
        label(tm, sign.number.toString(), Offset(nx * w, ny * h), if (hIdx == 0) line else muted, 9f, bold = hIdx == 0)
        val (cx, cy) = centres[hIdx]
        val big = hIdx in listOf(0, 3, 6, 9)
        val bw = if (big) w * 0.3f else w * 0.2f
        val bh = if (big) h * 0.22f else h * 0.12f
        val list = items[sign].orEmpty()
        drawItems(tm, list, Offset(cx * w, cy * h + (if (hIdx == 0) -h * 0.04f else 0f)), bw, bh)
    }
    label(tm, title, Offset(w / 2, h * 0.065f), text, 9f)
}

private fun DrawScope.east(
    tm: TextMeasurer, items: Map<Sign, List<ChartItem>>, lagna: Sign, line: Color, text: Color, muted: Color, lagnaFill: Color,
    title: String, lines: List<String>,
) {
    val w = size.width
    val h = size.height
    val t = w / 3
    val stroke = 1.4f * density
    drawRect(line, Offset.Zero, size, style = Stroke(stroke))
    drawLine(line, Offset(t, 0f), Offset(t, h), stroke)
    drawLine(line, Offset(2 * t, 0f), Offset(2 * t, h), stroke)
    drawLine(line, Offset(0f, t), Offset(w, t), stroke)
    drawLine(line, Offset(0f, 2 * t), Offset(w, 2 * t), stroke)
    // Corner diagonals.
    drawLine(line, Offset(0f, 0f), Offset(t, t), stroke)
    drawLine(line, Offset(w, 0f), Offset(2 * t, t), stroke)
    drawLine(line, Offset(0f, h), Offset(t, 2 * t), stroke)
    drawLine(line, Offset(w, h), Offset(2 * t, 2 * t), stroke)
    // Aries at top centre, signs run anticlockwise.
    val pos = mapOf(
        Sign.ARIES to Offset(1.5f * t, 0.5f * t),
        Sign.TAURUS to Offset(0.67f * t, 0.3f * t),
        Sign.GEMINI to Offset(0.3f * t, 0.67f * t),
        Sign.CANCER to Offset(0.5f * t, 1.5f * t),
        Sign.LEO to Offset(0.3f * t, 2.33f * t),
        Sign.VIRGO to Offset(0.67f * t, 2.7f * t),
        Sign.LIBRA to Offset(1.5f * t, 2.5f * t),
        Sign.SCORPIO to Offset(2.33f * t, 2.7f * t),
        Sign.SAGITTARIUS to Offset(2.7f * t, 2.33f * t),
        Sign.CAPRICORN to Offset(2.5f * t, 1.5f * t),
        Sign.AQUARIUS to Offset(2.7f * t, 0.67f * t),
        Sign.PISCES to Offset(2.33f * t, 0.3f * t),
    )
    for ((sign, c) in pos) {
        val full = sign in listOf(Sign.ARIES, Sign.CANCER, Sign.LIBRA, Sign.CAPRICORN)
        if (sign == lagna) drawCircle(lagnaFill, radius = t * (if (full) 0.42f else 0.25f), center = c)
        drawItems(tm, items[sign].orEmpty(), c, if (full) t * 0.9f else t * 0.5f, if (full) t * 0.8f else t * 0.45f)
        label(tm, sign.short, c + Offset(0f, if (full) t * 0.38f else t * 0.2f), muted, 8f)
    }
    label(tm, title, Offset(w / 2, h / 2 - 8 * density), text, 13f, bold = true)
    lines.take(2).forEachIndexed { i, s -> label(tm, s, Offset(w / 2, h / 2 + 8 * density + i * 13 * density), muted, 9f) }
}

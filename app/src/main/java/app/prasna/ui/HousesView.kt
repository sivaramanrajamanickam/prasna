package app.prasna.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.prasna.core.Category
import app.prasna.core.Citation
import app.prasna.core.HouseReading
import app.prasna.core.Houses
import app.prasna.core.PrasnaChart

/** Lagna, Mandi, navamsa, Atmakaraka, marakas: the points an astrologer looks at first. */
@Composable
fun KeyPointsSection(c: PrasnaChart, cat: Category, onCite: (Citation) -> Unit) {
    val pts = remember(c.utcMillis, c.lagna, cat) { Houses.keyPoints(c, cat) }
    SectionTitle("Key points for interpretation")
    pts.forEach { k ->
        InfoCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(k.title, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Pill(if (k.weight == 0) "info" else (if (k.weight > 0) "+" else "") + k.weight, weightColor(k.weight))
            }
            Text(k.detail, fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp))
            CitationChips(listOf(k.citation), onCite)
        }
    }
}

/** Twelve houses: occupants, lord placement, parvai and bindus. Tap a house to open it. */
@Composable
fun HouseByHouseSection(c: PrasnaChart, highlight: List<Int>, onCite: (Citation) -> Unit) {
    val hs = remember(c.utcMillis, c.lagna) { Houses.analyse(c) }
    SectionTitle("House by house")
    Text("Tap a house to see each planet in it, where its lord sits, every parvai (aspect) on it and its Ashtakavarga bindus. ★ marks the house of your question.",
        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    hs.forEach { h -> HouseCard(h, h.house in highlight, onCite) }
    Text("Method: " + Houses.METHOD.joinToString("; ") { it.sourceId + " " + it.location }, fontSize = 11.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
}

@Composable
private fun HouseCard(h: HouseReading, star: Boolean, onCite: (Citation) -> Unit) {
    var open by remember { mutableStateOf(star) }
    InfoCard(Modifier.clickable { open = !open }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text((if (star) "★ " else "") + "House ${h.house} · ${h.sign.english} · lord ${h.lord.english}", fontWeight = FontWeight.SemiBold)
                Text(h.meaning, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Pill("${h.label} ${if (h.score > 0) "+" else ""}${h.score}", weightColor(h.score))
        }
        if (open) h.lines.forEach { l ->
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.Top) {
                Text(if (l.weight > 0) "▲ " else if (l.weight < 0) "▼ " else "• ", color = weightColor(l.weight), fontSize = 14.sp)
                Column(Modifier.weight(1f)) {
                    Text(l.text, fontSize = 14.sp)
                    CitationChips(listOf(l.citation), onCite)
                }
            }
        }
    }
}

/** Full analysis of one area of life (e.g. Mother): every planet, parvai, lord, karaka and bindu acting on it. */
@Composable
fun AreaCard(sr: app.prasna.core.SigReading, onCite: (Citation) -> Unit) {
    InfoCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${sr.sig.name} (${sr.sig.house}${when (sr.sig.house) { 1 -> "st"; 2 -> "nd"; 3 -> "rd"; else -> "th" }} house)", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Pill("${sr.label} ${if (sr.score > 0) "+" else ""}${sr.score}", weightColor(sr.score))
        }
        sr.lines.forEach { l ->
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.Top) {
                Text(if (l.weight > 0) "▲ " else if (l.weight < 0) "▼ " else "• ", color = weightColor(l.weight), fontSize = 14.sp)
                Column(Modifier.weight(1f)) {
                    Text(l.text, fontSize = 14.sp)
                    CitationChips(listOf(l.citation), onCite)
                }
            }
        }
    }
}

/** The areas of life that answer this question, analysed in full. */
@Composable
fun QuestionAreasSection(c: PrasnaChart, cat: Category, onCite: (Citation) -> Unit) {
    val rs = remember(c.utcMillis, c.lagna, cat) { app.prasna.core.Significations.forCategory(cat).mapNotNull { app.prasna.core.Significations.byId(it) }.map { app.prasna.core.Significations.analyse(c, it) } }
    SectionTitle("Effects on your question's areas of life")
    rs.forEach { AreaCard(it, onCite) }
}

/** Houses tab: every house with its areas of life and a good/bad mark; tap an area to analyse it in full. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun HouseAreasTab(c: PrasnaChart, highlight: List<Int>, onCite: (Citation) -> Unit) {
    val summary = remember(c.utcMillis, c.lagna) { app.prasna.core.Significations.summary(c) }
    var open by remember { mutableStateOf<app.prasna.core.SigReading?>(null) }
    SectionTitle("Areas of life, house by house")
    Text("Each house rules several areas of life. Green is helped, red is harmed by the planets in or aspecting the house, its lord, its karaka and its bindus. Tap an area for the full analysis.",
        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    (1..12).forEach { h ->
        val sign = c.signOfHouse(h)
        InfoCard {
            Text((if (h in highlight) "★ " else "") + "House $h · ${sign.english} · lord ${sign.lord.english}", fontWeight = FontWeight.SemiBold)
            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
                summary[h].orEmpty().forEach { sr ->
                    Pill("${sr.sig.name} · ${sr.label}", weightColor(sr.score), Modifier.clickable { open = sr })
                }
            }
            summary[h].orEmpty().forEach { sr ->
                Text("${sr.sig.name}: ${sr.headline}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp).clickable { open = sr })
            }
        }
    }
    open?.let { sr ->
        androidx.compose.material3.AlertDialog(onDismissRequest = { open = null },
            confirmButton = { androidx.compose.material3.TextButton(onClick = { open = null }) { Text("Close") } },
            title = { Text(sr.sig.name) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) { AreaCard(sr) { c2 -> open = null; onCite(c2) } }
            })
    }
}

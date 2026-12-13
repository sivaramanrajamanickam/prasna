package app.prasna.ui

import androidx.compose.foundation.clickable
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

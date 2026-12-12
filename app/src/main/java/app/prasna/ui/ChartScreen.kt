package app.prasna.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.prasna.core.Citation
import app.prasna.core.Nakshatras
import app.prasna.core.Planet
import app.prasna.core.PrasnaChart
import app.prasna.core.Sign
import app.prasna.core.Varga
import app.prasna.core.dms
import app.prasna.core.vargaSign
import app.prasna.data.ChartStyle
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

fun zoneOf(c: PrasnaChart): ZoneId = runCatching { ZoneId.of(c.place.timeZoneId) }.getOrDefault(ZoneId.systemDefault())
fun fmtTime(c: PrasnaChart, millis: Long, pattern: String = "h:mm a"): String =
    DateTimeFormatter.ofPattern(pattern).format(Instant.ofEpochMilli(millis).atZone(zoneOf(c)))

fun pName(p: Planet, tamil: Boolean) = if (tamil) p.tamil else p.english

/** Items for each sign of a varga chart. */
fun chartItems(c: PrasnaChart, v: Varga, degrees: Boolean, includeOuter: Boolean = false): Map<Sign, List<ChartItem>> {
    val m = mutableMapOf<Sign, MutableList<ChartItem>>()
    fun add(s: Sign, i: ChartItem) { m.getOrPut(s) { mutableListOf() }.add(i) }
    add(vargaSign(c.lagna, v), ChartItem("Lg" + if (degrees && v == Varga.D1) " ${(c.lagna % 30).toInt()}°" else "", androidx.compose.ui.graphics.Color(0xFF8E2450), bold = true))
    c.planets.filter { it.planet.isClassical || includeOuter }.forEach { p ->
        val label = p.planet.short + (if (p.retrograde) "℞" else "") + (if (degrees && v == Varga.D1) " ${(p.longitude % 30).toInt()}°" else "")
        add(vargaSign(p.longitude, v), ChartItem(label, planetColor(p.planet), bold = p.combust))
    }
    if (v == Varga.D1) {
        add(Sign.of(c.gulika), ChartItem("Gk", androidx.compose.ui.graphics.Color(0xFF455A64)))
        c.arudha?.let { add(it, ChartItem("Ar", androidx.compose.ui.graphics.Color(0xFFB86E00), bold = true)) }
    }
    return m
}

/** Everything about a chart: varga charts, planets, houses, panchanga, KP, aspects, yogas, method notes. */
@Composable
fun ChartDetails(c: PrasnaChart, style: ChartStyle, tamil: Boolean, degrees: Boolean, onCite: (Citation) -> Unit, onVerify: (() -> Unit)?) {
    var varga by remember { mutableStateOf(Varga.D1) }
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Varga.entries.forEach { v -> FilterChip(selected = v == varga, onClick = { varga = v }, label = { Text(if (v == Varga.D1) "Rasi" else if (v == Varga.D9) "Navamsa" else v.code) }) }
    }
    val pc = c.panchanga
    AstroChart(
        chartItems(c, varga, degrees), vargaSign(c.lagna, varga), style,
        centreTitle = if (varga == Varga.D1) "Rasi" else varga.label,
        centreLines = listOf(
            fmtTime(c, c.utcMillis, "d MMM yyyy"), fmtTime(c, c.utcMillis, "h:mm:ss a"),
            c.place.name.substringBefore(","), "${pc.weekdayName.take(3)} · ${pc.nakshatraName}",
        ),
        modifier = Modifier.padding(vertical = 8.dp), showTamil = tamil,
    )
    Text("${varga.label}: ${varga.use}. Gk = Gulika, Ar = Arudha, ℞ = retrograde, bold = combust.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

    SectionTitle("Planets")
    InfoCard {
        Table(
            listOf("", "Sign", "Deg", "Nakshatra", "Star/Sub", "H", "Dignity"),
            listOf(listOf("Lagna", c.lagnaSign.short, dms(c.lagna), "${Nakshatras.NAMES[c.lagnaNakshatra]}", "${c.lagnaStarLord.short}/${c.lagnaSubLord.short}", "1", "")) +
                c.planets.map { p ->
                    listOf(pName(p.planet, tamil) + (if (p.retrograde) " ℞" else "") + (if (p.combust) " ☀" else ""), p.sign.short, p.degreeText,
                        "${p.nakshatraName}-${p.pada}", "${p.starLord.short}/${p.subLord.short}", p.house.toString(), p.dignity)
                },
            listOf(78.dp, 40.dp, 76.dp, 128.dp, 64.dp, 26.dp, 110.dp),
        )
    }

    SectionTitle("Houses and their lords")
    InfoCard {
        c.houses.forEach { h ->
            KeyValue("House ${h.house}", "${if (tamil) h.sign.tamil else h.sign.english} · lord ${pName(h.lord, tamil)} in ${h.lordHouse}" +
                (if (h.occupants.isNotEmpty()) " · has ${h.occupants.joinToString { pName(it, tamil) }}" else "") +
                (if (h.aspectedBy.isNotEmpty()) " · aspect ${h.aspectedBy.joinToString { it.short }}" else ""))
        }
    }

    SectionTitle("Panchanga of the moment")
    InfoCard {
        KeyValue("Day", "${pc.weekdayName} (lord ${pc.weekdayLord.english})")
        KeyValue("Hora", "${pc.horaLord.english} · hora ${pc.horaNumber}, ${fmtTime(c, pc.horaStartMillis)}–${fmtTime(c, pc.horaEndMillis)}")
        KeyValue("Tithi", "${pc.tithi}. ${pc.tithiName}, ${pc.paksha}")
        KeyValue("Nakshatra", "${pc.nakshatraName} (${Nakshatras.TAMIL[pc.nakshatra]}), lord ${Nakshatras.lord(pc.nakshatra).english}")
        KeyValue("Yoga", pc.yoga)
        KeyValue("Karana", pc.karana)
        pc.sunriseMillis?.let { KeyValue("Sunrise", fmtTime(c, it)) }
        pc.sunsetMillis?.let { KeyValue("Sunset", fmtTime(c, it)) }
        KeyValue("Ayanamsa", "${c.settings.ayanamsa.label} ${dms(c.ayanamsa, false)}")
    }

    SectionTitle("Special points")
    InfoCard {
        c.specialPoints.forEach { s -> KeyValue(s.name, "${Sign.of(s.longitude).english} ${dms(s.longitude)} · ${s.note}") }
        c.arudha?.let { KeyValue("Arudha", it.english) }
        HorizontalDivider(Modifier.padding(vertical = 6.dp))
        Text("Gulika/Mandi by each method", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        c.gulikaVariants.forEach { (m, lon) -> KeyValue(m.label.take(18), if (lon.isNaN()) "—" else "${Sign.of(lon).english} ${dms(lon)}") }
    }

    SectionTitle("Aspects")
    InfoCard {
        Text("Vedic (graha drishti, whole sign)", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        c.vedicAspects.filterKeys { !it.isNode }.forEach { (p, hs) -> KeyValue(pName(p, tamil), "houses ${hs.joinToString()}") }
        HorizontalDivider(Modifier.padding(vertical = 6.dp))
        Text("Tajika (degree aspects within orbs)", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        if (c.tajikaAspects.isEmpty()) Text("None within orbs.", fontSize = 13.sp)
        c.tajikaAspects.forEach { a ->
            KeyValue("${a.a.short}–${a.b.short}", "${a.name} ${"%.2f".format(a.distance)}° · ${a.yoga}" + (a.daysToExact?.let { " · exact in ${"%.1f".format(it)} d" } ?: ""), if (a.applying) Good else MaterialTheme.colorScheme.onSurface)
        }
    }

    if (c.yogas.isNotEmpty()) {
        SectionTitle("Yogas")
        InfoCard {
            c.yogas.forEach { y ->
                Text(y.name, fontWeight = FontWeight.SemiBold, color = if (y.favourable) Good else Bad)
                Text(y.description, fontSize = 13.sp)
                CitationChips(listOf(y.citation), onCite)
            }
        }
    }

    SectionTitle("KP (Krishnamurti Paddhati)")
    InfoCard {
        c.kpHoraryNumber?.let { KeyValue("Horary no.", it.toString()) }
        Table(
            listOf("Cusp", "Sign", "Degree", "Star", "Sub", "Sub-sub"),
            c.kpCusps.map { listOf(it.house.toString(), it.sign.short, dms(it.longitude), it.starLord.short, it.subLord.short, it.subSubLord.short) },
            listOf(40.dp, 40.dp, 80.dp, 44.dp, 44.dp, 54.dp),
        )
        HorizontalDivider(Modifier.padding(vertical = 6.dp))
        KeyValue("Ruling planets", c.rulingPlanets.all().joinToString { it.english })
        Text("Planet significations (houses)", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
        c.kpSignificators.byPlanet.forEach { (p, hs) -> KeyValue(pName(p, tamil), hs.sorted().joinToString()) }
    }

    SectionTitle("How this was calculated")
    InfoCard {
        c.notes.forEach { n ->
            Text(n.topic, fontWeight = FontWeight.SemiBold)
            Text(n.text, fontSize = 13.sp)
            CitationChips(listOf(n.citation), onCite)
            HorizontalDivider(Modifier.padding(vertical = 6.dp))
        }
        if (onVerify != null) OutlinedButton(onClick = onVerify, modifier = Modifier.fillMaxWidth()) { Text("Verify positions with NASA JPL Horizons") }
    }
}

@Composable
fun Table(header: List<String>, rows: List<List<String>>, widths: List<Dp>) {
    Column(Modifier.horizontalScroll(rememberScrollState())) {
        Row { header.forEachIndexed { i, h -> Text(h, Modifier.width(widths[i]).padding(vertical = 4.dp), fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary) } }
        rows.forEach { r ->
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Row { r.forEachIndexed { i, v -> Text(v, Modifier.width(widths[i]).padding(vertical = 5.dp), fontSize = 12.5.sp, fontFamily = if (i == 2) FontFamily.Monospace else FontFamily.Default) } }
        }
    }
}

@Composable
fun SpacerW(w: Dp) = androidx.compose.foundation.layout.Spacer(Modifier.width(w))

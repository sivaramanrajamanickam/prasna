package app.prasna.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.prasna.MainViewModel
import app.prasna.core.Breath
import app.prasna.core.Category
import app.prasna.core.Omens
import androidx.compose.material3.Checkbox
import app.prasna.core.Sign
import app.prasna.core.Varga
import app.prasna.core.dms
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AskScreen(vm: MainViewModel, nav: Nav) {
    val context = LocalContext.current
    var question by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf<Category?>(null) }
    var advanced by rememberSaveable { mutableStateOf(false) }
    var arudha by rememberSaveable { mutableStateOf<Sign?>(null) }
    var kpNumber by rememberSaveable { mutableStateOf("") }
    var jkNumber by rememberSaveable { mutableStateOf("") }
    var customTime by rememberSaveable { mutableStateOf<Long?>(null) }
    var querentId by rememberSaveable { mutableStateOf<String?>(null) }
    var partnerId by rememberSaveable { mutableStateOf<String?>(null) }
    var omensOpen by rememberSaveable { mutableStateOf(false) }
    var omens by rememberSaveable { mutableStateOf(listOf<String>()) }
    var breath by rememberSaveable { mutableStateOf<Breath?>(null) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); delay(1000) } }
    val zone = runCatching { ZoneId.of(vm.place.timeZoneId) }.getOrDefault(ZoneId.systemDefault())

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Prasna", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text("Ask, and the moment answers", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = { nav.push(Screen.Settings) }) { Icon(Icons.Filled.Settings, "Settings") }
        }
        androidx.compose.material3.FilledTonalButton(onClick = { nav.push(Screen.Invocation) }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("🪔  Invocation before reading (Ganesha to Saraswati)") }
        AssistChip(onClick = { nav.push(Screen.PlacePicker) }, label = { Text(vm.place.name, maxLines = 1) }, leadingIcon = { Icon(Icons.Filled.Place, null, Modifier.size(18.dp)) }, modifier = Modifier.padding(top = 6.dp))

        // Live chart of this moment.
        val c = vm.liveChart
        InfoCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(DateTimeFormatter.ofPattern("EEE d MMM · h:mm:ss a").format(Instant.ofEpochMilli(now).atZone(zone)), fontWeight = FontWeight.SemiBold)
                    if (c != null) {
                        val pc = c.panchanga
                        Text("Lagna ${c.lagnaSign.english} ${dms(c.lagna)} · Moon in ${pc.nakshatraName}", fontSize = 13.sp)
                        Text("Hora of ${pc.horaLord.english} until ${fmtTime(c, pc.horaEndMillis)} · ${pc.tithiName} ${pc.paksha.substringBefore(" ")}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else Text("Casting the chart…", fontSize = 13.sp)
                }
                IconButton(onClick = { vm.refreshLive() }) { Icon(Icons.Filled.Refresh, "Refresh") }
            }
            if (c != null) {
                Box(Modifier.fillMaxWidth().padding(top = 8.dp).clickable { nav.tab(Tab.CHART) }) {
                    AstroChart(chartItems(c, Varga.D1, vm.showDegrees), c.lagnaSign, vm.chartStyle, "Now", listOf(c.panchanga.weekdayName, "Tap for full chart"), showTamil = vm.showTamil)
                }
            }
        }

        Text("Your question", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 14.dp, bottom = 6.dp))
        OutlinedTextField(
            question, { question = it }, Modifier.fillMaxWidth().height(120.dp),
            placeholder = { Text("e.g. Will I get the job I interviewed for last week?\nYou can write in English, Tamil or Malay.") },
            shape = RoundedCornerShape(16.dp),
        )
        Text("Topic", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected = category == null, onClick = { category = null }, label = { Text(if (vm.hasApiKey) "Auto (Claude decides)" else "Auto from my words") })
            Category.entries.forEach { cat -> FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.label) }) }
        }
        if (category == Category.HIDDEN) Text("Leave the question empty. The app reads the Lagna, its lord, the planets on it, the Moon, the Arudha, the KP and Jamakkol numbers and, if you pick who is asking, their age and running dasa, then ranks what is most likely on their mind.",
            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))

        // Who is asking (saved birth profiles).
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 12.dp)) {
            Text("Who is asking", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            TextButton(onClick = { nav.push(Screen.Profiles) }) { Text(if (vm.profiles.isEmpty()) "Add birth profile" else "Manage profiles") }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected = querentId == null, onClick = { querentId = null }, label = { Text("No birth chart") })
            vm.profiles.forEach { p -> FilterChip(selected = querentId == p.id, onClick = { querentId = p.id; if (partnerId == p.id) partnerId = null }, label = { Text(p.name) }) }
        }
        val cat = category ?: Category.guess(question)
        if ((cat == Category.MARRIAGE || cat == Category.LOVE) && vm.profiles.size > 1 && querentId != null) {
            Text("Partner (for matching)", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp, bottom = 2.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = partnerId == null, onClick = { partnerId = null }, label = { Text("None") })
                vm.profiles.filter { it.id != querentId }.forEach { p -> FilterChip(selected = partnerId == p.id, onClick = { partnerId = p.id }, label = { Text(p.name) }) }
            }
        }

        // Omens and breath (optional, Prasna Marga).
        TextButton(onClick = { omensOpen = !omensOpen }, modifier = Modifier.padding(top = 4.dp)) {
            Text("Omens and breath" + if (omens.isNotEmpty() || breath != null) " (${omens.size + (if (breath != null) 1 else 0)} noted)" else " (optional)")
            Icon(if (omensOpen) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, null)
        }
        AnimatedVisibility(omensOpen) {
            Column {
                Text("Astrologer's breath at the moment of the question", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = breath == null, onClick = { breath = null }, label = { Text("Not noted") })
                    Breath.entries.forEach { b -> FilterChip(selected = breath == b, onClick = { breath = b }, label = { Text(b.label) }) }
                }
                Omens.forCategory(cat).groupBy { it.group }.forEach { (group, list) ->
                    Text(group, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
                    list.forEach { o ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable {
                            omens = if (o.id in omens) omens - o.id else omens + o.id
                        }) {
                            Checkbox(checked = o.id in omens, onCheckedChange = { omens = if (it) omens + o.id else omens - o.id })
                            Text(o.label, fontSize = 13.sp)
                        }
                    }
                }
                Text("Only tick what actually happened. Each tick adds its Prasna Marga rule to the reading.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        TextButton(onClick = { advanced = !advanced }, modifier = Modifier.padding(top = 4.dp)) {
            Text("Arudha, KP / Jamakkol number and time")
            Icon(if (advanced) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, null)
        }
        AnimatedVisibility(advanced) {
            Column {
                Text("Arudha: let the person asking touch a sign", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                SignGrid(arudha) { arudha = if (arudha == it) null else it }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { arudha = Sign.entries.random() }) { Text("Random sign") }
                    if (arudha != null) TextButton(onClick = { arudha = null }) { Text("Clear") }
                }
                OutlinedTextField(
                    kpNumber, { kpNumber = it.filter(Char::isDigit).take(3) }, Modifier.fillMaxWidth(),
                    label = { Text("KP horary number (1–249, optional)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    supportingText = { Text("Ask the person for a number from 1 to 249; it fixes the KP Lagna.") },
                )
                OutlinedTextField(
                    jkNumber, { jkNumber = it.filter(Char::isDigit).take(3) }, Modifier.fillMaxWidth(),
                    label = { Text("Jamakkol number (1–108, optional)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    supportingText = { Text("Fixes the Jamakkol Aarudam; left empty, the clock minute is used.") },
                )
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                    Text(customTime?.let { "Chart time: " + DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a").format(Instant.ofEpochMilli(it).atZone(zone)) } ?: "Chart time: the moment you tap Ask", Modifier.weight(1f), fontSize = 13.sp)
                    TextButton(onClick = {
                        val base = LocalDateTime.ofInstant(Instant.ofEpochMilli(customTime ?: System.currentTimeMillis()), zone)
                        DatePickerDialog(context, { _, y, m, d ->
                            TimePickerDialog(context, { _, hh, mm ->
                                customTime = LocalDateTime.of(y, m + 1, d, hh, mm).atZone(zone).toInstant().toEpochMilli()
                            }, base.hour, base.minute, false).show()
                        }, base.year, base.monthValue - 1, base.dayOfMonth).show()
                    }) { Text("Change") }
                    if (customTime != null) TextButton(onClick = { customTime = null }) { Text("Now") }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Button(
            onClick = {
                val validOmens = Omens.forCategory(category ?: Category.guess(question)).map { it.id }.toSet()
                vm.ask(question.trim(), category, arudha, kpNumber.toIntOrNull()?.takeIf { it in 1..249 }, customTime, jkNumber.toIntOrNull()?.takeIf { it in 1..108 },
                    querentId, partnerId, omens.filter { it in validOmens }, breath) { id -> nav.push(Screen.ReadingDetail(id)) }
            },
            enabled = !vm.asking, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(18.dp),
        ) {
            if (vm.asking) { CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp); Spacer(Modifier.size(10.dp)) }
            Text(if (vm.asking) (vm.aiWorking ?: "Casting the chart…") else "Ask now", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        }
        if (!vm.hasApiKey) Text(
            "Without an API key you get the built-in rulebook reading. Add a key in Settings for Claude's cited answer and web checks.",
            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp), textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun SignGrid(selected: Sign?, onPick: (Sign) -> Unit) {
    // South Indian order so it feels like touching the chart.
    val grid = listOf(
        listOf(Sign.PISCES, Sign.ARIES, Sign.TAURUS, Sign.GEMINI),
        listOf(Sign.AQUARIUS, null, null, Sign.CANCER),
        listOf(Sign.CAPRICORN, null, null, Sign.LEO),
        listOf(Sign.SAGITTARIUS, Sign.SCORPIO, Sign.LIBRA, Sign.VIRGO),
    )
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        grid.forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { s ->
                    Box(Modifier.weight(1f).aspectRatio(1.6f).padding(2.dp)) {
                        if (s != null) Surface(
                            onClick = { onPick(s) }, shape = RoundedCornerShape(10.dp),
                            color = if (s == selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = if (s == selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxSize(),
                        ) { Box(contentAlignment = Alignment.Center) { Text(s.english, fontSize = 12.sp, fontWeight = FontWeight.Medium) } }
                    }
                }
            }
        }
    }
}

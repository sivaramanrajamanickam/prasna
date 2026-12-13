package app.prasna.ui

import android.Manifest
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.prasna.BuildConfig
import app.prasna.CrashReporter
import app.prasna.MainViewModel
import app.prasna.ai.PrasnaAi
import app.prasna.core.AyanamsaType
import app.prasna.core.GulikaMethod
import app.prasna.core.HoraMethod
import app.prasna.core.JplHorizons
import app.prasna.core.NodeType
import app.prasna.core.Place
import app.prasna.core.dms
import app.prasna.data.ChartStyle
import app.prasna.data.ThemeMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
private fun <T> Choice(title: String, options: List<T>, selected: T, label: (T) -> String, onPick: (T) -> Unit) {
    Text(title, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 10.dp))
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { o -> FilterChip(o == selected, { onPick(o) }, { Text(label(o)) }) }
    }
}

@Composable
private fun SwitchRow(title: String, sub: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Medium)
            sub?.let { Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        Switch(checked, onChange)
    }
}

@Composable
fun SettingsScreen(vm: MainViewModel, nav: Nav) {
    val context = LocalContext.current
    var keyText by remember { mutableStateOf("") }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u ->
        if (u != null) { runCatching { context.contentResolver.takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION) }; vm.updateTempleImage(u.toString()) }
    }
    val pickChant = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u ->
        if (u != null) { runCatching { context.contentResolver.takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION) }; vm.updateChant(u.toString(), vm.displayName(u)) }
    }
    Column(Modifier.fillMaxSize()) {
        BackBar("Settings", nav.back)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            SectionTitle("People")
            InfoCard {
                Text("Birth profiles: ${vm.profiles.size} saved", fontWeight = FontWeight.SemiBold)
                Text("Name, birth date, time and place for each person, used for birth-star rules, transits and matching.", fontSize = 12.sp)
                OutlinedButton(onClick = { nav.push(Screen.Profiles) }, modifier = Modifier.padding(top = 6.dp)) { Text("Manage birth profiles") }
            }

            SectionTitle("Place")
            InfoCard {
                Text(vm.place.name, fontWeight = FontWeight.SemiBold)
                Text("%.4f, %.4f · %s".format(vm.place.latitude, vm.place.longitude, vm.place.timeZoneId), fontSize = 12.sp)
                OutlinedButton(onClick = { nav.push(Screen.PlacePicker) }, modifier = Modifier.padding(top = 6.dp)) { Text("Change place") }
            }

            SectionTitle("Calculation")
            InfoCard {
                val c = vm.calc
                Choice("Ayanamsa", AyanamsaType.entries, c.ayanamsa, { it.label }) { vm.updateCalc(c.copy(ayanamsa = it)) }
                Choice("Rahu / Ketu", NodeType.entries, c.node, { it.label }) { vm.updateCalc(c.copy(node = it)) }
                Choice("Gulika / Mandi", GulikaMethod.entries, c.gulika, { it.label }) { vm.updateCalc(c.copy(gulika = it)) }
                Choice("Hora", HoraMethod.entries, c.hora, { it.label }) { vm.updateCalc(c.copy(hora = it)) }
                SwitchRow("KP uses the KP ayanamsa", "Krishnamurti's own ayanamsa for KP cusps and sub-lords", c.kpUsesKpAyanamsa) { vm.updateCalc(c.copy(kpUsesKpAyanamsa = it)) }
                vm.liveChart?.let { Text("Current ayanamsa: ${dms(it.ayanamsa, false)}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }

            SectionTitle("Chart display")
            InfoCard {
                Choice("Chart style", ChartStyle.entries, vm.chartStyle, { it.label }) { vm.updateChartStyle(it) }
                Choice("Theme", ThemeMode.entries, vm.themeMode, { it.label }) { vm.updateTheme(it) }
                SwitchRow("Tamil names", "Show signs and planets in Tamil", vm.showTamil) { vm.updateShowTamil(it) }
                SwitchRow("Degrees in the Rasi chart", null, vm.showDegrees) { vm.updateShowDegrees(it) }
            }

            SectionTitle("Claude (optional)")
            InfoCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (vm.hasApiKey) Icons.Filled.CheckCircle else Icons.Filled.Warning, null, tint = if (vm.hasApiKey) Good else Neutral)
                    Text(if (vm.hasApiKey) "  API key saved (encrypted on this phone)" else "  No API key: built-in rulebook only", fontSize = 14.sp)
                }
                OutlinedTextField(keyText, { keyText = it }, Modifier.fillMaxWidth().padding(top = 8.dp), label = { Text("Anthropic API key (sk-ant-…)") }, singleLine = true, visualTransformation = PasswordVisualTransformation())
                Row {
                    TextButton(onClick = { vm.saveApiKey(keyText); keyText = "" }, enabled = keyText.startsWith("sk-")) { Text("Save key") }
                    if (vm.hasApiKey) TextButton(onClick = { vm.saveApiKey(null) }) { Text("Remove key") }
                    TextButton(onClick = { openUrl(context, "https://console.anthropic.com/settings/keys") }) { Text("Get a key") }
                }
                Choice("Model for answers", PrasnaAi.MODELS.map { it.first }, vm.aiModel, { id -> PrasnaAi.MODELS.first { it.first == id }.second }) { vm.updateAiModel(it) }
                Choice("Model for reading books", PrasnaAi.MODELS.map { it.first }, vm.pdfModel, { id -> PrasnaAi.MODELS.first { it.first == id }.second }) { vm.updatePdfModel(it) }
                SwitchRow("Web checks", "Let Claude search the web for extra yogas, aspects and combinations, with links", vm.allowWeb) { vm.updateAllowWeb(it) }
                Text("Your key is only sent to api.anthropic.com. Usage is billed to your Anthropic account.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            SectionTitle("Google Sheets")
            InfoCard {
                if (vm.googleEmail == null) {
                    Text("Keep your imported rules, the knowledge tables, the sources and a log of readings in your own Google Sheet.", fontSize = 14.sp)
                    Button(onClick = { vm.connectGoogle() }, modifier = Modifier.padding(top = 8.dp)) { Text("Connect Google account") }
                } else {
                    Text("Connected as ${vm.googleEmail}", fontWeight = FontWeight.Medium)
                    vm.sheetId?.let { id ->
                        TextButton(onClick = { openUrl(context, "https://docs.google.com/spreadsheets/d/$id") }) { Text("Open “Prasna Rules & Knowledge”") }
                    }
                    Row {
                        Button(onClick = { vm.sync() }, enabled = !vm.syncing) { Text(if (vm.syncing) "Syncing…" else "Sync now") }
                        TextButton(onClick = { vm.disconnectGoogle() }) { Text("Disconnect") }
                    }
                    SwitchRow("Log each reading to the sheet", null, vm.logReadings) { vm.updateLogReadings(it) }
                }
            }

            SectionTitle("Temple mode")
            InfoCard {
                SwitchRow("Temple background", "An animated gopuram with a deepam behind the app", vm.templeMode) { vm.updateTemple(it) }
                Row {
                    TextButton(onClick = { pickImage.launch(arrayOf("image/*")) }) { Text(if (vm.templeImage == null) "Use my own picture" else "Change picture") }
                    if (vm.templeImage != null) TextButton(onClick = { vm.updateTempleImage(null) }) { Text("Remove picture") }
                }
                HorizontalDivider(Modifier.padding(vertical = 6.dp))
                Text(vm.chantName?.let { "Chant: $it" } ?: "No chant chosen", fontSize = 14.sp)
                Row {
                    TextButton(onClick = { pickChant.launch(arrayOf("audio/*")) }) { Text(if (vm.chantUri == null) "Choose chant audio" else "Change chant") }
                    if (vm.chantUri != null) TextButton(onClick = { vm.updateChant(null, null); vm.updateChantOn(false) }) { Text("Remove") }
                }
                if (vm.chantUri != null) {
                    SwitchRow("Play chant", "Loops softly while the app is open", vm.chantOn) { vm.updateChantOn(it) }
                    Text("Volume", fontSize = 12.sp)
                    Slider(vm.chantVolume, { vm.updateChantVolume(it) }, valueRange = 0f..1f)
                }
                Text("Use a chant recording you have the right to use, for example one you downloaded or recorded.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton(onClick = { nav.push(Screen.Invocation) }, modifier = Modifier.padding(top = 6.dp)) { Text("Open the invocation chants (each 9 times, looping)") }
            }

            SectionTitle("Accuracy")
            InfoCard {
                Text("Compare this app's planet positions with NASA JPL Horizons for the current moment.", fontSize = 14.sp)
                OutlinedButton(onClick = { nav.push(Screen.Verify(null)) }, modifier = Modifier.padding(top = 6.dp)) { Text("Verify with NASA JPL") }
            }

            SectionTitle("About")
            InfoCard {
                Text("Prasna ${BuildConfig.VERSION_NAME}", fontWeight = FontWeight.Medium)
                Text("Positions: Astronomy Engine (MIT). Rules are paraphrased from the classical texts with their references; check the books for the exact wording.", fontSize = 12.sp)
                TextButton(onClick = { nav.push(Screen.Crashes) }) { Text("Crash and error reports (${CrashReporter.list(context).size})") }
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
fun PlacePickerScreen(vm: MainViewModel, nav: Nav) {
    var q by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Place>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var locating by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        if (res.values.any { it }) { locating = true; vm.useGps { ok -> locating = false; if (ok) nav.back() } }
        else vm.message = "Location permission is needed for “Use my location”."
    }
    LaunchedEffect(q) {
        if (q.trim().length < 2) { results = emptyList(); return@LaunchedEffect }
        delay(350)
        searching = true
        results = vm.searchCities(q)
        searching = false
    }
    Column(Modifier.fillMaxSize()) {
        BackBar("Choose place", nav.back)
        Column(Modifier.padding(horizontal = 16.dp)) {
            OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth(), placeholder = { Text("Type a city, e.g. Ipoh, Madurai, Jaffna") }, singleLine = true,
                trailingIcon = { if (searching) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) })
            OutlinedButton(onClick = { perm.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)) }, modifier = Modifier.padding(vertical = 8.dp), enabled = !locating) {
                Icon(Icons.Filled.LocationOn, null)
                Text(if (locating) "  Finding you…" else "  Use my location")
            }
        }
        val list = if (q.trim().length >= 2) results else (vm.recentPlaces() + app.prasna.data.Cities.BUILT_IN).distinctBy { it.name }
        if (q.trim().length < 2) Text(if (vm.recentPlaces().isEmpty()) "Cities" else "Recent and built-in cities", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp))
        LazyColumn {
            items(list, key = { it.name + it.latitude }) { p ->
                Column(Modifier.fillMaxWidth().clickable { vm.updatePlace(p); nav.back() }.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Text(p.name, fontWeight = FontWeight.Medium)
                    Text("%.4f, %.4f · %s".format(p.latitude, p.longitude, p.timeZoneId), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                HorizontalDivider()
            }
        }
    }
}

@Composable
fun VerifyScreen(vm: MainViewModel, nav: Nav, readingId: String?) {
    val chart = readingId?.let { vm.reading(it)?.chart } ?: vm.liveChart
    var result by remember { mutableStateOf<Result<List<JplHorizons.Comparison>>?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(chart?.utcMillis) { if (chart != null) result = vm.verifyWithJpl(chart) }
    Column(Modifier.fillMaxSize()) {
        BackBar("NASA JPL check", nav.back)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            if (chart == null) { Text("No chart yet."); return@Column }
            Text("Apparent geocentric (tropical) longitudes at ${fmtTime(chart, chart.utcMillis, "d MMM yyyy, h:mm:ss a")}, compared with NASA JPL Horizons. The sidereal positions are these minus the same ayanamsa, so any difference carries over one-to-one.", fontSize = 13.sp)
            when (val r = result) {
                null -> Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) { CircularProgressIndicator(Modifier.size(22.dp)); Text("  Asking JPL Horizons…") }
                else -> r.fold(
                    onSuccess = { list ->
                        InfoCard {
                            Table(listOf("Planet", "This app", "NASA JPL", "Diff", ""),
                                list.map { listOf(it.planet.english, "%.5f°".format(it.ours), "%.5f°".format(it.jpl), "%+.1f\"".format(it.diffArcsec), if (it.ok) "✓" else "✗") },
                                listOf(70.dp, 84.dp, 84.dp, 60.dp, 24.dp))
                            val worst = list.maxOf { kotlin.math.abs(it.diffArcsec) }
                            Text(if (list.all { it.ok }) "All within 1 arcminute (largest %.1f\"). Positions are accurate.".format(worst) else "Some differences exceed 1 arcminute (largest %.1f\").".format(worst),
                                color = if (list.all { it.ok }) Good else Bad, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
                            Text("Rahu/Ketu are not physical bodies, so JPL does not list them; the lunar node is computed from the Moon's own orbit (true) or Meeus' mean-node formula.", fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                        }
                    },
                    onFailure = { e ->
                        Text("Could not reach JPL Horizons: ${e.message}", color = Bad, modifier = Modifier.padding(top = 12.dp))
                        TextButton(onClick = { scope.launch { result = null; result = vm.verifyWithJpl(chart) } }) { Text("Try again") }
                    },
                )
            }
        }
    }
}

@Composable
fun HistoryScreen(vm: MainViewModel, nav: Nav) {
    Column(Modifier.fillMaxSize()) {
        Text("History", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 8.dp))
        if (vm.readings.isEmpty()) Text("Your readings will appear here.", Modifier.padding(16.dp))
        LazyColumn(Modifier.padding(horizontal = 16.dp)) {
            items(vm.readings, key = { it.id }) { r ->
                InfoCard(Modifier.clickable { nav.push(Screen.ReadingDetail(r.id)) }) {
                    Text(r.question, fontWeight = FontWeight.SemiBold, maxLines = 2)
                    Text("${fmtTime(r.chart, r.chart.utcMillis, "d MMM yyyy, h:mm a")} · ${r.category.label}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Pill(r.verdict.label, weightColor(r.verdict.score))
                        Pill("KP: " + r.kpVerdict.label, weightColor(r.kpVerdict.score))
                        if (r.aiAnswer != null) Pill("Claude", MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }
    }
}

@Composable
fun CrashesScreen(nav: Nav) {
    val context = LocalContext.current
    var list by remember { mutableStateOf(CrashReporter.list(context)) }
    Column(Modifier.fillMaxSize()) {
        BackBar("Error reports", nav.back) { TextButton(onClick = { CrashReporter.clear(context); list = emptyList() }) { Text("Clear") } }
        LazyColumn(Modifier.padding(horizontal = 16.dp)) {
            items(list, key = { it.file.name }) { r ->
                InfoCard(Modifier.clickable {
                    context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, r.text()), "Share report"))
                }) {
                    Text(r.title, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                    Text(r.file.name, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

package app.prasna.ui

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.prasna.MainViewModel
import app.prasna.core.Citation
import app.prasna.core.Finding
import app.prasna.core.Reading
import app.prasna.core.SystemTag
import app.prasna.core.Verdict

@Composable
fun ReadingScreen(vm: MainViewModel, nav: Nav, id: String) {
    val r = vm.reading(id)
    val context = LocalContext.current
    var cite by remember { mutableStateOf<Citation?>(null) }
    var tagInfo by remember { mutableStateOf<String?>(null) }
    var showChart by remember { mutableStateOf(false) }
    var showHouses by remember { mutableStateOf(false) }
    var tab by remember { mutableStateOf(0) }
    var confirmDelete by remember { mutableStateOf(false) }
    if (r == null) { BackBar("Reading", nav.back); Text("This reading was deleted.", Modifier.padding(16.dp)); return }

    Column(Modifier.fillMaxSize()) {
        BackBar("Reading", nav.back) {
            IconButton(onClick = {
                context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, shareText(r)), "Share reading"))
            }) { Icon(Icons.Filled.Share, "Share") }
            IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Filled.Delete, "Delete") }
        }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Text(r.question, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            if (r.querentName != null) Text("For ${r.querentName}" + (r.partnerName?.let { " with $it" } ?: "") + (if (r.omens.isNotEmpty() || r.breath != null) " · omens noted" else ""),
                fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
            Text("${r.category.label} · ${fmtTime(r.chart, r.chart.utcMillis, "d MMM yyyy, h:mm a")} · ${r.chart.place.name}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Lagna ${r.chart.lagnaSign.english} · Moon ${r.chart.panchanga.nakshatraName} · Hora ${r.chart.panchanga.horaLord.english}" + (r.chart.arudha?.let { " · Arudha ${it.english}" } ?: ""), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

            androidx.compose.material3.TabRow(selectedTabIndex = tab, modifier = Modifier.padding(top = 10.dp)) {
                listOf("Answer", "Hidden question", "Houses").forEachIndexed { i, t ->
                    androidx.compose.material3.Tab(selected = tab == i, onClick = { tab = i }, text = { Text(t, fontSize = 13.sp) })
                }
            }
            if (tab == 1) {
                val hq = r.findings.filter { it.id.startsWith("hq-") }.ifEmpty { app.prasna.core.HiddenQuestion.findings(r.chart, app.prasna.core.QueryContext()) }
                SectionTitle("What may be on the querent's mind")
                Text("Read for every question, even when nothing is written. Confirm with the querent before relying on it.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                hq.forEach { f -> FindingCard(f) { cite = it } }
            }
            if (tab == 2) {
                HouseAreasTab(r.chart, r.category.karya) { cite = it }
                HouseByHouseSection(r.chart, r.category.karya) { cite = it }
            }
            if (tab == 0) {
            VerdictCard("Classical Prasna (built-in rulebook)", r.verdict)
            VerdictCard("KP horary", r.kpVerdict)
            r.tamilVerdict?.let { VerdictCard("Tamil Jamakkol", it) }

            SectionTitle("Claude's cited answer")
            InfoCard {
                when {
                    vm.aiWorking != null && r.aiAnswer == null -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                        Text("  ${vm.aiWorking}", fontSize = 14.sp)
                    }
                    r.aiAnswer != null -> {
                        MarkdownAnswer(r.aiAnswer!!) { tag -> tagInfo = tag }
                        if (r.aiSources.isNotEmpty()) {
                            HorizontalDivider(Modifier.padding(vertical = 8.dp))
                            Text("Web sources", fontWeight = FontWeight.SemiBold)
                            r.aiSources.forEachIndexed { i, s ->
                                Text("${i + 1}. ${s.title}", color = MaterialTheme.colorScheme.secondary, fontSize = 13.sp, modifier = Modifier.padding(vertical = 3.dp).clickable { openUrl(context, s.url) })
                            }
                        }
                        Text("Model: ${r.aiModel}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
                        TextButton(onClick = { vm.askAi(r.id) }) { Text("Ask Claude again") }
                    }
                    vm.hasApiKey -> Button(onClick = { vm.askAi(r.id) }) { Text("Get Claude's cited answer") }
                    else -> {
                        Text("Add your Anthropic API key in Settings to get a full written answer that cites the rules and checks the web for further yogas and aspects.", fontSize = 14.sp)
                        OutlinedButton(onClick = { nav.push(Screen.Settings) }, modifier = Modifier.padding(top = 8.dp)) { Text("Open Settings") }
                    }
                }
            }

            r.findings.firstOrNull { it.id == "hq-summary" }?.let { f ->
                SectionTitle("Hidden question (in brief)")
                InfoCard(Modifier.clickable { tab = 1 }) { Text(f.detail, fontSize = 14.sp); Text("Open the Hidden question tab for every clue.", fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary) }
            }
            QuestionAreasSection(r.chart, r.category) { cite = it }
            KeyPointsSection(r.chart, r.category) { cite = it }

            SectionTitle("Why: every rule applied, with its source")
            SystemTag.entries.forEach { sys ->
                val fs = r.findings.filter { it.system == sys && !it.id.startsWith("hq-") }
                if (fs.isNotEmpty()) {
                    Text(sys.label, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(top = 8.dp))
                    fs.forEach { f -> FindingCard(f) { cite = it } }
                }
            }

            OutlinedButton(onClick = { showChart = !showChart }, modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) { Text(if (showChart) "Hide the chart" else "Show the full chart") }
            if (showChart) ChartDetails(r.chart, vm.chartStyle, vm.showTamil, vm.showDegrees, { cite = it }, houseByHouse = false) { nav.push(Screen.Verify(r.id)) }
            }
            Spacer(Modifier.height(32.dp))
        }
    }

    cite?.let { CitationDialog(it) { cite = null } }
    tagInfo?.let { tag ->
        val kind = tag.substringBefore(':')
        val key = tag.substringAfter(':')
        when (kind) {
            "W" -> { key.toIntOrNull()?.let { n -> r.aiSources.getOrNull(n - 1)?.let { openUrl(context, it.url) } }; tagInfo = null }
            "F" -> {
                val f = r.findings.firstOrNull { it.id == key } ?: app.prasna.core.Houses.asFindings(r.chart, r.category).firstOrNull { it.id == key }
                AlertDialog(onDismissRequest = { tagInfo = null }, confirmButton = { TextButton(onClick = { tagInfo = null }) { Text("Close") } },
                    title = { Text(f?.title ?: "Rule $key") },
                    text = { Column { Text(f?.detail ?: "Not found."); f?.let { CitationChips(it.citations) { c -> tagInfo = null; cite = c } } } })
            }
            "L" -> {
                val l = vm.library.firstOrNull { it.id == key }
                AlertDialog(onDismissRequest = { tagInfo = null }, confirmButton = { TextButton(onClick = { tagInfo = null }) { Text("Close") } },
                    title = { Text(l?.book ?: "Library rule") },
                    text = {
                        Column {
                            Text(l?.statement ?: "This rule is no longer in your library.")
                            l?.let {
                                Spacer(Modifier.height(8.dp))
                                KeyValue("Author", it.author.ifBlank { "—" })
                                KeyValue("Chapter", it.chapter.ifBlank { "—" })
                                KeyValue("Verse", it.verse.ifBlank { "—" })
                                KeyValue("Page", it.page?.toString() ?: "—")
                                KeyValue("File", it.sourceFile.ifBlank { "—" })
                            }
                        }
                    })
            }
            else -> tagInfo = null
        }
    }
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Delete this reading?") },
        confirmButton = { TextButton(onClick = { confirmDelete = false; vm.deleteReading(r.id); nav.back() }) { Text("Delete") } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Keep") } },
    )
}

@Composable
private fun VerdictCard(title: String, v: Verdict) {
    InfoCard {
        Text(title, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(v.label, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = weightColor(v.score), modifier = Modifier.weight(1f))
            Pill("score ${if (v.score > 0) "+" else ""}${v.score}", weightColor(v.score))
        }
        Text(v.summary, fontSize = 14.sp)
    }
}

@Composable
fun FindingCard(f: Finding, onCite: (Citation) -> Unit) {
    InfoCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(f.title, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Pill(if (f.weight == 0) "info" else (if (f.weight > 0) "+" else "") + f.weight, weightColor(f.weight))
        }
        Text(f.detail, fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp))
        CitationChips(f.citations, onCite)
    }
}

private fun shareText(r: Reading): String = buildString {
    appendLine("Prasna: ${r.question}")
    appendLine("${fmtTime(r.chart, r.chart.utcMillis, "d MMM yyyy, h:mm a")} · ${r.chart.place.name}")
    appendLine("Lagna ${r.chart.lagnaSign.english}, Moon in ${r.chart.panchanga.nakshatraName}, hora of ${r.chart.panchanga.horaLord.english}")
    appendLine("Classical: ${r.verdict.label} (${r.verdict.score}). KP: ${r.kpVerdict.label}." + (r.tamilVerdict?.let { " Jamakkol: ${it.label}." } ?: ""))
    r.aiAnswer?.let { appendLine(); appendLine(it.replace(Regex("\\[(F|L):[^\\]]+]"), "")) }
    appendLine()
    appendLine("Rules applied:")
    r.findings.forEach { appendLine("• ${it.title} (${if (it.weight > 0) "+" else ""}${it.weight})") }
}

package app.prasna.ui

import android.net.Uri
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.prasna.MainViewModel
import app.prasna.ai.LibraryRule
import app.prasna.core.Category
import app.prasna.core.Citation
import app.prasna.core.Knowledge
import app.prasna.core.Sources

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(vm: MainViewModel, nav: Nav) {
    var tab by rememberSaveable { mutableStateOf(0) }
    val tabs = listOf("My rules (${vm.library.size})", "Review (${vm.pending.size})", "Books", "Knowledge", "Sources")
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, top = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Library", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
            IconButton(onClick = { vm.sync() }, enabled = !vm.syncing) { Icon(Icons.Filled.Refresh, "Sync with Google Sheets") }
        }
        PrimaryScrollableTabRow(selectedTabIndex = tab, edgePadding = 8.dp, containerColor = androidx.compose.ui.graphics.Color.Transparent) {
            tabs.forEachIndexed { i, t -> Tab(selected = tab == i, onClick = { tab = i }, text = { Text(t) }) }
        }
        if (vm.syncing) LinearProgressIndicator(Modifier.fillMaxWidth())
        when (tab) {
            0 -> RulesTab(vm)
            1 -> ReviewTab(vm)
            2 -> BooksTab(vm, nav)
            3 -> KnowledgeTab()
            4 -> SourcesTab()
        }
    }
}

@Composable
private fun RulesTab(vm: MainViewModel) {
    var q by rememberSaveable { mutableStateOf("") }
    var cat by rememberSaveable { mutableStateOf<String?>(null) }
    val list = vm.library.filter { (cat == null || it.category == cat) && (q.isBlank() || (it.statement + it.book + it.chapter).contains(q, ignoreCase = true)) }
    Column(Modifier.padding(horizontal = 16.dp)) {
        OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(top = 8.dp), placeholder = { Text("Search rules") }, singleLine = true)
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(cat == null, { cat = null }, { Text("All") })
            Category.entries.forEach { c -> FilterChip(cat == c.name, { cat = c.name }, { Text(c.label) }) }
        }
        if (vm.library.isEmpty()) Text(
            "No imported rules yet. Import a Prasna book PDF in the Books tab: Claude reads each page and lists the rules with chapter, verse and page. " +
                "After you approve them they are saved to your Google Sheet, so they do not take space on the phone.",
            fontSize = 14.sp, modifier = Modifier.padding(top = 12.dp),
        )
        LazyColumn { items(list, key = { it.id }) { r -> RuleCard(r) } }
    }
}

@Composable
fun RuleCard(r: LibraryRule, trailing: @Composable () -> Unit = {}) {
    InfoCard {
        Row(verticalAlignment = Alignment.Top) {
            Text(r.statement, fontSize = 14.sp, modifier = Modifier.weight(1f))
            trailing()
        }
        Text(
            listOf(r.book, r.author, r.chapter.takeIf { it.isNotBlank() }?.let { "ch. $it" }, r.verse.takeIf { it.isNotBlank() }?.let { "v. $it" }, r.page?.let { "p. $it" })
                .filterNot { it.isNullOrBlank() }.joinToString(" · "),
            fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(top = 6.dp),
        )
        Text("${Category.entries.firstOrNull { it.name == r.category }?.label ?: r.category} · ${r.system.lowercase()}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ReviewTab(vm: MainViewModel) {
    var selected by remember { mutableStateOf(setOf<String>()) }
    var editing by remember { mutableStateOf<LibraryRule?>(null) }
    val list = vm.pending
    Column(Modifier.padding(horizontal = 16.dp)) {
        Text("Rules Claude found in your books. Check them against the page, fix anything, then approve. Approved rules go to your Google Sheet.", fontSize = 13.sp, modifier = Modifier.padding(vertical = 8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { selected = if (selected.size == list.size) emptySet() else list.map { it.id }.toSet() }) { Text(if (selected.size == list.size && list.isNotEmpty()) "Select none" else "Select all") }
            Button(onClick = { vm.approvePending(selected); selected = emptySet() }, enabled = selected.isNotEmpty()) { Text("Approve ${selected.size}") }
            TextButton(onClick = { vm.discardPending(selected); selected = emptySet() }, enabled = selected.isNotEmpty()) { Text("Discard") }
        }
        LazyColumn {
            items(list, key = { it.id }) { r ->
                RuleCard(r) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Checkbox(r.id in selected, { selected = if (it) selected + r.id else selected - r.id })
                        IconButton(onClick = { editing = r }) { Icon(Icons.Filled.Edit, "Edit") }
                    }
                }
            }
        }
    }
    editing?.let { r -> EditRuleDialog(r, onSave = { vm.editPending(it); editing = null }, onDismiss = { editing = null }) }
}

@Composable
private fun EditRuleDialog(r: LibraryRule, onSave: (LibraryRule) -> Unit, onDismiss: () -> Unit) {
    var statement by remember { mutableStateOf(r.statement) }
    var chapter by remember { mutableStateOf(r.chapter) }
    var verse by remember { mutableStateOf(r.verse) }
    var page by remember { mutableStateOf(r.page?.toString() ?: "") }
    var category by remember { mutableStateOf(r.category) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit rule") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(statement, { statement = it }, label = { Text("Rule") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(chapter, { chapter = it }, label = { Text("Chapter") }, singleLine = true)
                OutlinedTextField(verse, { verse = it }, label = { Text("Verse / sloka") }, singleLine = true)
                OutlinedTextField(page, { page = it.filter(Char::isDigit) }, label = { Text("Page") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                Text("Topic", fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Category.entries.forEach { c -> FilterChip(category == c.name, { category = c.name }, { Text(c.label, fontSize = 11.sp) }) }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(r.copy(statement = statement, chapter = chapter, verse = verse, page = page.toIntOrNull(), category = category)) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun BooksTab(vm: MainViewModel, nav: Nav) {
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        vm.importJob?.let { j ->
            InfoCard {
                Text("Reading “${j.title}”", fontWeight = FontWeight.SemiBold)
                val total = (j.to - j.from + 1).coerceAtLeast(1)
                LinearProgressIndicator(progress = { j.done.toFloat() / total }, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp))
                Text("${j.status} ${j.done}/$total pages · ${j.found} rules found", fontSize = 13.sp)
                j.error?.let { Text(it, color = Bad, fontSize = 13.sp) }
                Row {
                    if (j.running) TextButton(onClick = { vm.cancelImport() }) { Text("Pause") } else TextButton(onClick = { vm.clearImportJob() }) { Text("Dismiss") }
                }
            }
        }
        ExtendedFloatingActionButton(onClick = { nav.push(Screen.Import) }, icon = { Icon(Icons.Filled.Add, null) }, text = { Text("Import a book PDF") }, modifier = Modifier.padding(vertical = 8.dp))
        LazyColumn {
            items(vm.books, key = { it.id }) { b ->
                InfoCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(b.title, fontWeight = FontWeight.SemiBold)
                            Text(listOf(b.author, b.language).filter { it.isNotBlank() }.joinToString(" · "), fontSize = 12.sp)
                            Text("${b.pagesRead.size} of ${b.totalPages} pages read · ${b.rulesFound} rules", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { vm.deleteBook(b.id) }) { Icon(Icons.Filled.Delete, "Remove") }
                    }
                    TextButton(onClick = { nav.push(Screen.ImportBook(b.id)) }) { Text("Continue reading") }
                }
            }
        }
    }
}

@Composable
private fun KnowledgeTab() {
    var cite by remember { mutableStateOf<Citation?>(null) }
    val facts = remember { Knowledge.facts() }
    var topic by rememberSaveable { mutableStateOf<String?>(null) }
    val topics = facts.map { it.topic }.distinct()
    Column(Modifier.padding(horizontal = 16.dp)) {
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(topic == null, { topic = null }, { Text("All") })
            topics.forEach { t -> FilterChip(topic == t, { topic = t }, { Text(t) }) }
        }
        LazyColumn {
            items(facts.filter { topic == null || it.topic == topic }, key = { it.id }) { f ->
                InfoCard {
                    Text(f.statement, fontSize = 14.sp)
                    CitationChips(listOf(f.citation)) { cite = it }
                }
            }
        }
    }
    cite?.let { CitationDialog(it) { cite = null } }
}

@Composable
private fun SourcesTab() {
    val context = LocalContext.current
    LazyColumn(Modifier.padding(horizontal = 16.dp)) {
        item { SectionTitle("Books and references") }
        items(Sources.ALL, key = { it.id }) { s ->
            InfoCard {
                Text(s.title, fontWeight = FontWeight.SemiBold)
                Text(s.author + (if (s.translator.isNotBlank()) " · tr. ${s.translator}" else ""), fontSize = 13.sp)
                Text("${s.language} · ${s.system.label}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (s.note.isNotBlank()) Text(s.note, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
                if (s.link.isNotBlank()) TextButton(onClick = { openUrl(context, s.link) }) { Text("Find it") }
            }
        }
        item { SectionTitle("Online libraries") }
        items(Sources.LIBRARIES) { (name, url) ->
            Text(name, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.fillMaxWidth().clickable { openUrl(context, url) }.padding(vertical = 10.dp))
        }
        item {
            Text("A book being online does not make its modern translation free to copy. Prefer public-domain or authorised copies.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 12.dp))
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun ImportScreen(vm: MainViewModel, nav: Nav, bookId: String? = null, initialUri: Uri? = null) {
    val existing = vm.books.firstOrNull { it.id == bookId }
    var uri by remember { mutableStateOf(existing?.uri?.let(Uri::parse) ?: initialUri) }
    var pages by remember { mutableStateOf(existing?.totalPages ?: initialUri?.let { vm.pageCount(it) } ?: 0) }
    var title by remember { mutableStateOf(existing?.title ?: initialUri?.let { vm.displayName(it).removeSuffix(".pdf") } ?: "") }
    var author by remember { mutableStateOf(existing?.author ?: "") }
    var language by remember { mutableStateOf(existing?.language ?: "English") }
    val firstUnread = existing?.let { b -> (1..b.totalPages).firstOrNull { it !in b.pagesRead } } ?: 1
    var from by remember { mutableStateOf(firstUnread.toString()) }
    var to by remember { mutableStateOf(minOf(firstUnread + 29, pages.coerceAtLeast(1)).toString()) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u ->
        if (u != null) {
            uri = u
            pages = vm.pageCount(u)
            if (title.isBlank()) title = vm.displayName(u).removeSuffix(".pdf")
            to = minOf(30, pages).toString()
        }
    }
    Column(Modifier.fillMaxSize()) {
        BackBar("Import a book", nav.back)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Text("Claude reads the pages you choose (scanned pages and Tamil, Sanskrit or Hindi text work too) and lists each Prasna rule with its chapter, verse and page. You review them before they are saved.", fontSize = 14.sp)
            OutlinedButton(onClick = { pick.launch(arrayOf("application/pdf")) }, modifier = Modifier.padding(vertical = 10.dp)) {
                Text(if (uri == null) "Choose PDF" else "${vm.displayName(uri!!)} · $pages pages")
            }
            OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("Book title") }, singleLine = true)
            OutlinedTextField(author, { author = it }, Modifier.fillMaxWidth(), label = { Text("Author / translator") }, singleLine = true)
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("English", "Tamil", "Sanskrit", "Hindi", "Malayalam", "Telugu", "Kannada").forEach { l -> FilterChip(language == l, { language = l }, { Text(l) }) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(from, { from = it.filter(Char::isDigit) }, Modifier.weight(1f), label = { Text("From page") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(to, { to = it.filter(Char::isDigit) }, Modifier.weight(1f), label = { Text("To page") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            }
            val count = ((to.toIntOrNull() ?: 0) - (from.toIntOrNull() ?: 0) + 1).coerceAtLeast(0)
            Text("About $count pages. Each page costs roughly as much as a short question; reading in parts of 20–50 pages is easiest to review. Model: ${vm.pdfModel}.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
            Button(
                onClick = {
                    vm.startImport(uri!!, title.trim().ifBlank { "Untitled book" }, author.trim(), language, from.toIntOrNull() ?: 1, to.toIntOrNull() ?: 1)
                    nav.back()
                },
                enabled = uri != null && vm.hasApiKey && count > 0 && vm.importJob?.running != true,
                modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
            ) { Text("Start reading") }
            if (!vm.hasApiKey) Text("Add your Anthropic API key in Settings first.", color = Bad, fontSize = 13.sp)
        }
    }
}


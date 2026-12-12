package app.prasna.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.prasna.core.Citation
import app.prasna.core.Precision
import app.prasna.core.Sources

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackBar(title: String, onBack: () -> Unit, actions: @Composable () -> Unit = {}) {
    TopAppBar(
        title = { Text(title, maxLines = 1) },
        navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
        actions = { actions() },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
    )
}

@Composable
fun InfoCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Card(
        modifier.fillMaxWidth().padding(vertical = 6.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.92f)),
        elevation = CardDefaults.cardElevation(1.dp),
    ) { Column(Modifier.padding(16.dp)) { content() } }
}

@Composable
fun KeyValue(k: String, v: String, color: Color = MaterialTheme.colorScheme.onSurface) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.Top) {
        Text(k, Modifier.width(118.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
        Text(v, color = color, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

fun openUrl(context: android.content.Context, url: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

fun precisionColor(p: Precision) = when (p) {
    Precision.VERSE -> Good
    Precision.CHAPTER -> Color(0xFFB86E00)
    Precision.BOOK -> Neutral
}

/** Chips for each citation; tap one to see the book and where to find it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CitationChips(citations: List<Citation>, onOpen: (Citation) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
        citations.forEach { c ->
            val s = Sources.get(c.sourceId)
            Pill("📖 " + (s?.title ?: c.sourceId) + (if (c.location.isNotBlank()) " · ${c.location}" else ""), precisionColor(c.precision), Modifier.clickable { onOpen(c) })
        }
    }
}

@Composable
fun CitationDialog(c: Citation, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val s = Sources.get(c.sourceId)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s?.title ?: c.sourceId) },
        text = {
            Column {
                s?.let {
                    KeyValue("Author", it.author)
                    if (it.translator.isNotBlank()) KeyValue("Translation", it.translator)
                    KeyValue("Language", it.language)
                    KeyValue("System", it.system.label)
                }
                KeyValue("Where", c.location.ifBlank { "—" } + (c.page?.let { ", page $it" } ?: ""))
                KeyValue("Precision", c.precision.label, precisionColor(c.precision))
                s?.note?.takeIf { it.isNotBlank() }?.let { Text(it, Modifier.padding(top = 8.dp), fontSize = 13.sp) }
                if (c.precision != Precision.VERSE) Text(
                    "Import this book's PDF in Library to pin the exact verse and page.",
                    Modifier.padding(top = 10.dp), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            if (!s?.link.isNullOrBlank()) TextButton(onClick = { openUrl(context, s!!.link) }) { Text("Find the book") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

/**
 * Minimal Markdown for Claude's answer: ## headings, bullets, **bold**, and citation tags
 * [F:id] [L:id] [W:n] turned into tappable links.
 */
@Composable
fun MarkdownAnswer(md: String, onTag: (String) -> Unit) {
    val tagColor = MaterialTheme.colorScheme.secondary
    val lines = md.lines()
    Column {
        for (raw in lines) {
            val line = raw.trimEnd()
            when {
                line.isBlank() -> Spacer(Modifier.height(4.dp))
                line.startsWith("#") -> Text(line.trimStart('#').trim(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
                line.trimStart().startsWith("- ") || line.trimStart().startsWith("* ") ->
                    Row(Modifier.padding(start = 4.dp, top = 2.dp, bottom = 2.dp)) {
                        Text("•  ", fontWeight = FontWeight.Bold)
                        Text(inline(line.trimStart().drop(2), tagColor, onTag), fontSize = 15.sp, lineHeight = 21.sp)
                    }
                else -> Text(inline(line, tagColor, onTag), fontSize = 15.sp, lineHeight = 21.sp, modifier = Modifier.padding(vertical = 2.dp))
            }
        }
    }
}

private val TAG = Regex("\\[(F|L|W):([^\\]]+)]|\\*\\*([^*]+)\\*\\*")

private fun inline(text: String, tagColor: Color, onTag: (String) -> Unit): AnnotatedString = buildAnnotatedString {
    var last = 0
    for (m in TAG.findAll(text)) {
        append(text.substring(last, m.range.first))
        if (m.groups[3] != null) {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(m.groups[3]!!.value) }
        } else {
            val kind = m.groups[1]!!.value
            // A tag may hold several ids: [F:a, F:b] or [F:a; b].
            val ids = m.groups[2]!!.value.split(',', ';').map { it.trim().removePrefix("$kind:").removePrefix("F:").removePrefix("L:").removePrefix("W:") }
            ids.forEach { id ->
                val tag = "$kind:$id"
                withLink(LinkAnnotation.Clickable(tag, TextLinkStyles(SpanStyle(color = tagColor, fontWeight = FontWeight.SemiBold, fontSize = 12.sp))) { onTag(tag) }) {
                    append(" [${if (kind == "W") "web $id" else if (kind == "L") "book" else "rule"}]")
                }
            }
        }
        last = m.range.last + 1
    }
    append(text.substring(last))
}

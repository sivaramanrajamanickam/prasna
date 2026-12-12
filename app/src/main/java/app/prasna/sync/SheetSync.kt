package app.prasna.sync

import app.prasna.ai.LibraryRule
import app.prasna.core.Knowledge
import app.prasna.core.Reading
import app.prasna.core.Sources
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class ApiException(val code: Int, message: String) : IOException(message)

/**
 * Google Sheets store for the rule library. Tabs:
 * Rules (imported book rules, the master copy), Sources, Knowledge (built-in facts with sources), Readings (question log).
 */
class SheetSync(private val token: String) {
    private val base = "https://sheets.googleapis.com/v4/spreadsheets"

    companion object {
        const val TITLE = "Prasna Rules & Knowledge"
        val RULES_HEADER = listOf("ID", "Rule (paraphrased)", "Category", "System", "Book", "Author", "Chapter", "Verse", "Page", "Language", "Source file", "Notes")
        val SOURCES_HEADER = listOf("ID", "Title", "Author", "Translator", "Language", "System", "Where to find it", "Note")
        val KNOWLEDGE_HEADER = listOf("ID", "Topic", "Statement", "Source", "Author", "Location", "Precision")
        val READINGS_HEADER = listOf("Time", "Place", "Question", "Category", "Lagna", "Moon", "Hora lord", "Verdict", "Score", "KP verdict", "AI summary")
        private val TABS = listOf("Rules" to RULES_HEADER, "Sources" to SOURCES_HEADER, "Knowledge" to KNOWLEDGE_HEADER, "Readings" to READINGS_HEADER)
    }

    private fun call(method: String, url: String, body: JSONObject? = null): JSONObject {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = method
            conn.connectTimeout = 20_000
            conn.readTimeout = 60_000
            conn.setRequestProperty("Authorization", "Bearer $token")
            conn.setRequestProperty("Accept", "application/json")
            if (body != null) {
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val msg = runCatching { JSONObject(text).getJSONObject("error").getString("message") }.getOrDefault(text.take(300))
                throw ApiException(code, "Google Sheets error $code: $msg")
            }
            return if (text.isBlank()) JSONObject() else JSONObject(text)
        } finally {
            conn.disconnect()
        }
    }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8").replace("+", "%20")

    fun create(): String {
        val sheets = JSONArray()
        TABS.forEachIndexed { i, (name, _) ->
            sheets.put(JSONObject().put("properties", JSONObject().put("sheetId", i + 1).put("title", name)
                .put("gridProperties", JSONObject().put("frozenRowCount", 1))))
        }
        val body = JSONObject().put("properties", JSONObject().put("title", TITLE).put("locale", "en_GB")).put("sheets", sheets)
        val id = call("POST", base, body).getString("spreadsheetId")
        TABS.forEach { (name, header) -> write(id, "$name!A1", listOf(header)) }
        // Bold header rows.
        val req = JSONArray()
        TABS.indices.forEach { i ->
            req.put(JSONObject().put("repeatCell", JSONObject()
                .put("range", JSONObject().put("sheetId", i + 1).put("startRowIndex", 0).put("endRowIndex", 1))
                .put("cell", JSONObject().put("userEnteredFormat", JSONObject().put("textFormat", JSONObject().put("bold", true))))
                .put("fields", "userEnteredFormat.textFormat.bold")))
        }
        call("POST", "$base/$id:batchUpdate", JSONObject().put("requests", req))
        return id
    }

    /** True if the spreadsheet still exists and we can open it. */
    fun exists(id: String): Boolean = try {
        call("GET", "$base/$id?fields=spreadsheetId"); true
    } catch (e: ApiException) {
        if (e.code == 404 || e.code == 403) false else throw e
    }

    private fun write(id: String, range: String, rows: List<List<Any?>>) {
        val values = JSONArray()
        rows.forEach { r -> values.put(JSONArray().apply { r.forEach { put(it ?: "") } }) }
        call("PUT", "$base/$id/values/${enc(range)}?valueInputOption=RAW", JSONObject().put("values", values))
    }

    private fun append(id: String, range: String, rows: List<List<Any?>>) {
        if (rows.isEmpty()) return
        val values = JSONArray()
        rows.forEach { r -> values.put(JSONArray().apply { r.forEach { put(it ?: "") } }) }
        call("POST", "$base/$id/values/${enc(range)}:append?valueInputOption=RAW&insertDataOption=INSERT_ROWS", JSONObject().put("values", values))
    }

    private fun clear(id: String, range: String) {
        call("POST", "$base/$id/values/${enc(range)}:clear", JSONObject())
    }

    private fun read(id: String, range: String): List<List<String>> {
        val res = call("GET", "$base/$id/values/${enc(range)}")
        val arr = res.optJSONArray("values") ?: return emptyList()
        return (0 until arr.length()).map { i ->
            val row = arr.getJSONArray(i)
            (0 until row.length()).map { row.optString(it) }
        }
    }

    fun readRules(id: String): List<LibraryRule> = read(id, "Rules!A2:L").filter { it.size >= 2 && it[1].isNotBlank() }.map { r ->
        fun c(i: Int) = r.getOrNull(i).orEmpty()
        LibraryRule(c(0).ifBlank { "R-${c(1).hashCode()}" }, c(1), c(2).ifBlank { "GENERAL" }, c(3).ifBlank { "CLASSICAL" }, c(4), c(5), c(6), c(7), c(8).toIntOrNull(), c(9), c(10), c(11))
    }

    fun appendRules(id: String, rules: List<LibraryRule>) = append(id, "Rules!A1", rules.map {
        listOf(it.id, it.statement, it.category, it.system, it.book, it.author, it.chapter, it.verse, it.page?.toString() ?: "", it.language, it.sourceFile, it.notes)
    })

    /** Rewrites the Sources and Knowledge tabs from the app's built-in tables. */
    fun writeKnowledge(id: String) {
        clear(id, "Sources!A2:H")
        write(id, "Sources!A2", Sources.ALL.map { listOf(it.id, it.title, it.author, it.translator, it.language, it.system.label, it.link, it.note) })
        clear(id, "Knowledge!A2:G")
        write(id, "Knowledge!A2", Knowledge.facts().map { f ->
            val s = Sources.get(f.citation.sourceId)
            listOf(f.id, f.topic, f.statement, s?.title ?: f.citation.sourceId, s?.author ?: "", f.citation.location, f.citation.precision.label)
        })
    }

    fun appendReading(id: String, r: Reading) {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).apply { timeZone = runCatching { TimeZone.getTimeZone(r.chart.place.timeZoneId) }.getOrDefault(TimeZone.getDefault()) }
        val moon = r.chart.p(app.prasna.core.Planet.MOON)
        append(id, "Readings!A1", listOf(listOf(
            fmt.format(Date(r.chart.utcMillis)), r.chart.place.name, r.question, r.category.label,
            r.chart.lagnaSign.english, "${moon.sign.english} ${moon.nakshatraName}", r.chart.panchanga.horaLord.english,
            r.verdict.label, r.verdict.score, r.kpVerdict.label, r.aiAnswer?.substringAfter("## Answer", "")?.substringBefore("##")?.trim()?.take(400) ?: "",
        )))
    }
}

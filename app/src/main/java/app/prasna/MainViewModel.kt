package app.prasna

import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.prasna.ai.AiException
import app.prasna.ai.LibraryRule
import app.prasna.ai.PrasnaAi
import app.prasna.core.BirthProfile
import app.prasna.core.Breath
import app.prasna.core.CalcSettings
import app.prasna.core.NatalInfo
import app.prasna.core.QueryContext
import app.prasna.core.Category
import app.prasna.core.ChartBuilder
import app.prasna.core.JplHorizons
import app.prasna.core.Place
import app.prasna.core.PrasnaChart
import app.prasna.core.Reading
import app.prasna.core.RuleEngine
import app.prasna.core.Sign
import app.prasna.data.Book
import app.prasna.data.ChartStyle
import app.prasna.data.Cities
import app.prasna.data.Prefs
import app.prasna.data.Store
import app.prasna.data.ThemeMode
import app.prasna.pdf.PdfPages
import app.prasna.sync.GoogleAuth
import app.prasna.sync.SheetSync
import com.google.android.gms.auth.api.identity.AuthorizationResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.TimeZone
import java.util.UUID
import kotlin.coroutines.resume

data class ImportJob(
    val bookId: String,
    val title: String,
    val from: Int,
    val to: Int,
    val done: Int = 0,
    val found: Int = 0,
    val status: String = "Starting…",
    val running: Boolean = true,
    val error: String? = null,
)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val ctx: Context get() = getApplication()
    val prefs = Prefs(app)
    val store = Store(app)

    var calc by mutableStateOf(prefs.calc); private set
    var place by mutableStateOf(prefs.place); private set
    var chartStyle by mutableStateOf(prefs.chartStyle); private set
    var themeMode by mutableStateOf(prefs.themeMode); private set
    var showTamil by mutableStateOf(prefs.showTamil); private set
    var showDegrees by mutableStateOf(prefs.showDegrees); private set
    var hasApiKey by mutableStateOf(prefs.apiKey != null); private set
    var aiModel by mutableStateOf(prefs.aiModel); private set
    var pdfModel by mutableStateOf(prefs.pdfModel); private set
    var allowWeb by mutableStateOf(prefs.allowWeb); private set
    var googleEmail by mutableStateOf(prefs.googleEmail); private set
    var sheetId by mutableStateOf(prefs.sheetId); private set
    var logReadings by mutableStateOf(prefs.logReadingsToSheet); private set
    var templeMode by mutableStateOf(prefs.templeMode); private set
    var templeImage by mutableStateOf(prefs.templeImage); private set
    var chantUri by mutableStateOf(prefs.chantUri); private set
    var chantName by mutableStateOf(prefs.chantName); private set
    var chantOn by mutableStateOf(prefs.chantOn); private set
    var chantVolume by mutableStateOf(prefs.chantVolume); private set

    var liveChart by mutableStateOf<PrasnaChart?>(null); private set
    var readings by mutableStateOf(store.readings()); private set
    var library by mutableStateOf(store.library()); private set
    var pending by mutableStateOf(store.pending()); private set
    var books by mutableStateOf(store.books()); private set
    var profiles by mutableStateOf(store.profiles().sortedBy { it.name.lowercase() }); private set

    var asking by mutableStateOf(false); private set
    var aiWorking by mutableStateOf<String?>(null); private set
    var syncing by mutableStateOf(false); private set
    var message by mutableStateOf<String?>(null)
    var importJob by mutableStateOf<ImportJob?>(null); private set
    private var importCoroutine: Job? = null

    /** Set when a Google consent screen must be shown. */
    var googleResolution by mutableStateOf<AuthorizationResult?>(null)

    init {
        viewModelScope.launch {
            while (isActive) {
                refreshLive()
                delay(30_000)
            }
        }
    }

    fun refreshLive() {
        viewModelScope.launch(Dispatchers.Default) {
            val c = runCatching { ChartBuilder.build(System.currentTimeMillis(), place, calc) }.getOrNull()
            withContext(Dispatchers.Main) { liveChart = c }
        }
    }

    // ---- Settings -------------------------------------------------------------------------

    fun updateCalc(c: CalcSettings) { calc = c; prefs.calc = c; refreshLive() }
    fun updatePlace(p: Place) {
        place = p; prefs.place = p
        prefs.recentPlaces = (listOf(p) + prefs.recentPlaces.filter { it.name != p.name })
        refreshLive()
    }
    fun recentPlaces() = prefs.recentPlaces
    fun updateChartStyle(s: ChartStyle) { chartStyle = s; prefs.chartStyle = s }
    fun updateTheme(t: ThemeMode) { themeMode = t; prefs.themeMode = t }
    fun updateShowTamil(v: Boolean) { showTamil = v; prefs.showTamil = v }
    fun updateShowDegrees(v: Boolean) { showDegrees = v; prefs.showDegrees = v }
    fun updateAiModel(m: String) { aiModel = m; prefs.aiModel = m }
    fun updatePdfModel(m: String) { pdfModel = m; prefs.pdfModel = m }
    fun updateAllowWeb(v: Boolean) { allowWeb = v; prefs.allowWeb = v }
    fun updateLogReadings(v: Boolean) { logReadings = v; prefs.logReadingsToSheet = v }
    fun saveApiKey(k: String?) { prefs.apiKey = k; hasApiKey = prefs.apiKey != null; message = if (hasApiKey) "API key saved on this phone." else "API key removed." }
    fun updateTemple(on: Boolean) { templeMode = on; prefs.templeMode = on }
    fun updateTempleImage(uri: String?) { templeImage = uri; prefs.templeImage = uri }
    fun updateChant(uri: String?, name: String?) { chantUri = uri; chantName = name; prefs.chantUri = uri; prefs.chantName = name; if (uri != null) updateChantOn(true) }
    fun updateChantOn(v: Boolean) { chantOn = v; prefs.chantOn = v }
    fun updateChantVolume(v: Float) { chantVolume = v; prefs.chantVolume = v }

    fun displayName(uri: Uri): String = runCatching {
        ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull() ?: uri.lastPathSegment ?: "file"

    fun pageCount(uri: Uri): Int = runCatching { PdfPages(ctx, uri).use { it.count } }.getOrDefault(0)

    // ---- Location -------------------------------------------------------------------------

    @SuppressLint("MissingPermission")
    fun useGps(onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val loc: Location? = withTimeoutOrNull(15_000) {
                if (Build.VERSION.SDK_INT >= 30) {
                    val provider = when {
                        lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
                        lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
                        else -> null
                    }
                    if (provider == null) null else suspendCancellableCoroutine { cont ->
                        lm.getCurrentLocation(provider, null, ctx.mainExecutor) { cont.resume(it) }
                    }
                } else null
            } ?: listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
                .mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
                .maxByOrNull { it.time }
            if (loc == null) {
                message = "Couldn't get your location. Turn on Location, or type a city."
                onDone(false)
            } else {
                val name = "My location (%.3f, %.3f)".format(loc.latitude, loc.longitude)
                updatePlace(Place(name, loc.latitude, loc.longitude, TimeZone.getDefault().id))
                onDone(true)
            }
        }
    }

    suspend fun searchCities(q: String): List<Place> {
        val offline = Cities.searchOffline(q)
        val online = withContext(Dispatchers.IO) { runCatching { Cities.searchOnline(q) }.getOrDefault(emptyList()) }
        return (offline + online).distinctBy { "%.2f,%.2f".format(it.latitude, it.longitude) }
    }

    // ---- Asking ---------------------------------------------------------------------------

    /**
     * Cast the Prasna chart for [atMillis] (now by default), judge it with the rulebook, then ask
     * Claude if a key is set. [category] null = work it out from the text.
     */
    // ---- Birth profiles -------------------------------------------------------------------

    fun saveProfile(p: BirthProfile) {
        profiles = (profiles.filter { it.id != p.id } + p).sortedBy { it.name.lowercase() }
        store.saveProfiles(profiles)
    }
    fun deleteProfile(id: String) { profiles = profiles.filter { it.id != id }; store.saveProfiles(profiles) }
    fun profile(id: String?) = profiles.firstOrNull { it.id == id }
    fun natal(p: BirthProfile): NatalInfo? = runCatching { NatalInfo.of(p, calc) }.getOrNull()
    fun readingsFor(name: String) = readings.filter { it.querentName == name || it.partnerName == name }

    fun ask(
        question: String, category: Category?, arudha: Sign?, kpNumber: Int?, atMillis: Long?, jamakkolNumber: Int? = null,
        querentId: String? = null, partnerId: String? = null, omens: List<String> = emptyList(), breath: Breath? = null,
        onReady: (String) -> Unit,
    ) {
        if (asking) return
        asking = true
        viewModelScope.launch {
            try {
                val key = prefs.apiKey
                val cat = category ?: if (key != null && question.isNotBlank()) {
                    aiWorking = "Understanding your question…"
                    withContext(Dispatchers.IO) { runCatching { PrasnaAi(key, aiModel).classify(question) }.getOrElse { Category.guess(question) } }
                } else Category.guess(question)
                aiWorking = null
                val reading = withContext(Dispatchers.Default) {
                    val chart = ChartBuilder.build(atMillis ?: System.currentTimeMillis(), place, calc, arudha, kpNumber, jamakkolNumber)
                    val qp = profile(querentId); val pp = profile(partnerId)
                    val ctx = QueryContext(qp?.let { natal(it) }, pp?.let { natal(it) }, omens, breath)
                    val ev = RuleEngine.evaluate(chart, cat, ctx)
                    Reading(UUID.randomUUID().toString(), System.currentTimeMillis(), question.ifBlank { cat.label }, cat, chart, ev.findings, ev.verdict, ev.kpVerdict, ev.tamilVerdict,
                        querentName = qp?.name, partnerName = pp?.name, omens = omens, breath = breath)
                }
                saveReading(reading)
                asking = false
                onReady(reading.id)
                if (key != null) askAi(reading.id)
                else logToSheet(reading)
            } catch (e: Exception) {
                CrashReporter.write(ctx, Thread.currentThread(), e, fatal = false)
                message = "Could not cast the chart: ${e.message}"
            } finally {
                asking = false
                aiWorking = null
            }
        }
    }

    fun askAi(readingId: String) {
        val key = prefs.apiKey ?: run { message = "Add your Anthropic API key in Settings to get Claude's cited answer."; return }
        val r = readings.firstOrNull { it.id == readingId } ?: return
        viewModelScope.launch {
            aiWorking = if (allowWeb) "Claude is reading the chart and checking sources…" else "Claude is reading the chart…"
            try {
                val lib = library.filter { it.category == r.category.name || it.category == "GENERAL" } +
                    library.filter { it.category != r.category.name && it.category != "GENERAL" }.take(20)
                val ans = withContext(Dispatchers.IO) {
                    PrasnaAi(key, aiModel).answer(r.question, r.category, r.chart, r.findings + app.prasna.core.Houses.asFindings(r.chart, r.category), lib, allowWeb)
                }
                val updated = r.copy(aiAnswer = ans.markdown, aiSources = ans.sources, aiModel = ans.model)
                saveReading(updated)
                logToSheet(updated)
            } catch (e: AiException) {
                message = e.message
            } catch (e: Exception) {
                CrashReporter.write(ctx, Thread.currentThread(), e, fatal = false)
                message = "Claude answer failed: ${e.message}"
            } finally {
                aiWorking = null
            }
        }
    }

    private fun saveReading(r: Reading) {
        store.saveReading(r)
        readings = listOf(r) + readings.filter { it.id != r.id }
    }

    fun deleteReading(id: String) { store.deleteReading(id); readings = readings.filter { it.id != id } }
    fun reading(id: String) = readings.firstOrNull { it.id == id }

    // ---- NASA check -----------------------------------------------------------------------

    suspend fun verifyWithJpl(chart: PrasnaChart): Result<List<JplHorizons.Comparison>> =
        withContext(Dispatchers.IO) { runCatching { JplHorizons.compare(chart) } }

    // ---- Google Sheets --------------------------------------------------------------------

    fun onGoogleAuthorized(result: AuthorizationResult) {
        googleResolution = null
        val token = result.accessToken ?: run { message = "Google did not return access. Try again."; return }
        // The Authorization API often returns no email; still remember that Google is connected.
        val email = GoogleAuth.emailOf(result) ?: googleEmail ?: "your Google account"
        googleEmail = email; prefs.googleEmail = email
        viewModelScope.launch { syncWith(token, full = true) }
    }

    fun connectGoogle() {
        viewModelScope.launch {
            try {
                val res = GoogleAuth.authorize(ctx, googleEmail)
                if (res.hasResolution()) googleResolution = res else onGoogleAuthorized(res)
            } catch (e: Exception) {
                message = "Google sign-in failed: ${e.message}. Check the Google Cloud setup in the README."
            }
        }
    }

    fun disconnectGoogle() { googleEmail = null; prefs.googleEmail = null }

    fun forgetSheet() { sheetId = null; prefs.sheetId = null }

    private suspend fun token(): String? = try {
        val res = GoogleAuth.authorize(ctx, googleEmail)
        if (res.hasResolution()) { googleResolution = res; null } else res.accessToken
    } catch (e: Exception) {
        message = "Google sign-in failed: ${e.message}"; null
    }

    fun sync() {
        if (googleEmail == null) { connectGoogle(); return }
        viewModelScope.launch { token()?.let { syncWith(it, full = true) } }
    }

    private suspend fun syncWith(token: String, full: Boolean) {
        syncing = true
        try {
            withContext(Dispatchers.IO) {
                val api = SheetSync(token)
                var id = prefs.sheetId
                if (id == null || !api.exists(id)) {
                    id = api.create()
                    prefs.sheetId = id
                    api.writeKnowledge(id)
                } else if (full) api.writeKnowledge(id)
                val pend = store.pending()
                // Pending rules are only those the user approved; unapproved stay in review.
                val approved = pend.filter { it.notes.startsWith("✔") }.map { it.copy(notes = it.notes.removePrefix("✔").trim()) }
                if (approved.isNotEmpty()) {
                    api.appendRules(id, approved)
                    store.savePending(pend.filter { !it.notes.startsWith("✔") })
                }
                val rules = api.readRules(id)
                store.saveLibrary(rules)
                withContext(Dispatchers.Main) {
                    sheetId = id
                    library = rules
                    pending = store.pending()
                    prefs.lastSync = System.currentTimeMillis()
                }
            }
            message = "Synced with Google Sheets: ${library.size} rules in your library."
        } catch (e: Exception) {
            CrashReporter.write(ctx, Thread.currentThread(), e, fatal = false)
            message = "Sync failed: ${e.message}"
        } finally {
            syncing = false
        }
    }

    private fun logToSheet(r: Reading) {
        if (!logReadings || googleEmail == null || prefs.sheetId == null) return
        viewModelScope.launch {
            val t = token() ?: return@launch
            withContext(Dispatchers.IO) { runCatching { SheetSync(t).appendReading(prefs.sheetId!!, r) } }
        }
    }

    // ---- Library and PDF import -----------------------------------------------------------

    fun approvePending(ids: Set<String>) {
        val p = store.pending().map { if (it.id in ids && !it.notes.startsWith("✔")) it.copy(notes = "✔ " + it.notes) else it }
        store.savePending(p); pending = p
        if (googleEmail != null) sync() else {
            // Without Google, approved rules go straight into the local library.
            val approved = p.filter { it.notes.startsWith("✔") }.map { it.copy(notes = it.notes.removePrefix("✔").trim()) }
            val lib = library + approved
            store.saveLibrary(lib); library = lib
            val rest = p.filter { !it.notes.startsWith("✔") }
            store.savePending(rest); pending = rest
            message = "${approved.size} rules added to your library. Connect Google in Settings to keep them in your Sheet."
        }
    }

    fun discardPending(ids: Set<String>) {
        val p = store.pending().filter { it.id !in ids }
        store.savePending(p); pending = p
    }

    fun editPending(rule: LibraryRule) {
        val p = store.pending().map { if (it.id == rule.id) rule else it }
        store.savePending(p); pending = p
    }

    fun startImport(uri: Uri, title: String, author: String, language: String, from: Int, to: Int) {
        val key = prefs.apiKey ?: run { message = "Reading books needs your Anthropic API key (Settings)."; return }
        if (importJob?.running == true) return
        runCatching { ctx.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        val existing = books.firstOrNull { it.uri == uri.toString() }
        val book = existing ?: Book(UUID.randomUUID().toString(), title, author, language, displayName(uri), uri.toString(), pageCount(uri))
        val bookUpdated = book.copy(title = title, author = author, language = language)
        saveBook(bookUpdated)
        importJob = ImportJob(bookUpdated.id, title, from, to)
        importCoroutine = viewModelScope.launch {
            val ai = PrasnaAi(key, pdfModel)
            try {
                withContext(Dispatchers.IO) {
                    PdfPages(ctx, uri).use { pdf ->
                        val last = to.coerceAtMost(pdf.count)
                        var page = from.coerceAtLeast(1)
                        while (page <= last && isActive) {
                            val batch = (page..minOf(page + 2, last)).filter { it !in (books.firstOrNull { b -> b.id == bookUpdated.id }?.pagesRead ?: emptyList()) }
                            if (batch.isNotEmpty()) {
                                withContext(Dispatchers.Main) { importJob = importJob?.copy(status = "Reading pages ${batch.first()}–${batch.last()}…") }
                                val images = batch.map { pdf.jpeg(it) }
                                val rules = ai.extractRules(images, batch, title, author, language, bookUpdated.fileName)
                                withContext(Dispatchers.Main) {
                                    val p = store.pending() + rules
                                    store.savePending(p); pending = p
                                    val b = books.first { it.id == bookUpdated.id }
                                    saveBook(b.copy(pagesRead = (b.pagesRead + batch).distinct().sorted(), rulesFound = b.rulesFound + rules.size))
                                    importJob = importJob?.copy(done = (importJob?.done ?: 0) + batch.size, found = (importJob?.found ?: 0) + rules.size)
                                }
                            } else withContext(Dispatchers.Main) { importJob = importJob?.copy(done = (importJob?.done ?: 0) + (minOf(page + 2, last) - page + 1)) }
                            page += 3
                        }
                    }
                }
                importJob = importJob?.copy(running = false, status = "Finished. Review the new rules below.")
            } catch (e: AiException) {
                importJob = importJob?.copy(running = false, error = e.message, status = "Stopped")
            } catch (e: Exception) {
                CrashReporter.write(ctx, Thread.currentThread(), e, fatal = false)
                importJob = importJob?.copy(running = false, error = e.message ?: e.javaClass.simpleName, status = "Stopped")
            }
        }
    }

    fun cancelImport() { importCoroutine?.cancel(); importJob = importJob?.copy(running = false, status = "Paused. Start again to continue where you left off.") }
    fun clearImportJob() { if (importJob?.running != true) importJob = null }

    private fun saveBook(b: Book) {
        val list = books.filter { it.id != b.id } + b
        store.saveBooks(list); books = list
    }

    fun deleteBook(id: String) { val l = books.filter { it.id != id }; store.saveBooks(l); books = l }
}

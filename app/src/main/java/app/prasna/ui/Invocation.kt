package app.prasna.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

data class Mantra(
    val deity: String,
    val purpose: String,
    /** Starts with a drawn-out Om. */
    val om: Boolean,
    /** Text after the Om, in Devanagari, for the phone's Hindi/Sanskrit voice. */
    val devanagari: String,
    val tamil: String,
    val roman: String,
    val meaning: String,
)

/** Practitioner's invocation before reading a chart (the order Siva gave). */
val INVOCATIONS = listOf(
    Mantra("Lord Ganesha", "Removes obstacles and errors in calculation", true, "गं गणपतये नमः",
        "ஓம் கம் கணபதயே நமஹ", "Om Gam Ganapataye Namah", "Salutations to Ganapati."),
    Mantra("Guru Vandana", "Guru parampara: protection from carrying the client's karma", false,
        "गुरुर्ब्रह्मा गुरुर्विष्णुः गुरुर्देवो महेश्वरः। गुरुः साक्षात् परब्रह्म तस्मै श्री गुरवे नमः॥",
        "குருர் ப்ரஹ்மா குருர் விஷ்ணு: குருர் தேவோ மஹேஸ்வர: | குரு: ஸாக்ஷாத் பரப்ரஹ்ம தஸ்மை ஸ்ரீ குரவே நம: ||",
        "Gurur Brahma Gurur Vishnuh, Gurur Devo Maheshwarah | Gurur Saakshaat Param Brahma, Tasmai Sri Gurave Namah ||",
        "The Guru is Brahma, Vishnu and Maheshwara; the Guru is the Supreme Brahman itself. Salutations to that Guru."),
    Mantra("Sage Agastya", "Rishi of Vaitheeswaran Koil Nadi astrology", true, "श्री अगस्त्य महर्षये नमः",
        "ஓம் ஸ்ரீ அகஸ்திய மஹரிஷயே நமஹ", "Om Sri Agastya Maharishaye Namah", "Salutations to the great sage Agastya."),
    Mantra("Sage Parashara", "Father of Vedic Jyotish", true, "श्री पराशर महर्षये नमः",
        "ஓம் ஸ்ரீ பராசர மஹரிஷயே நமஹ", "Om Sri Parashara Maharishaye Namah", "Salutations to the great sage Parashara."),
    Mantra("Lord Dakshinamurthy", "Sharp intellect and intuition for interpretation", true,
        "नमो भगवते दक्षिणामूर्तये मह्यं मेधां प्रज्ञां प्रयच्छ स्वाहा",
        "ஓம் நமோ பகவதே தக்ஷிணாமூர்த்தயே மஹ்யம் மேதாம் ப்ரஜ்ஞாம் ப்ரயச்ச ஸ்வாஹா",
        "Om Namo Bhagavate Dakshinamurtaye Mahyam Medham Pragnyam Prayaccha Swaha",
        "Salutations to Lord Dakshinamurthy; please bestow on me sharp intellect and intuitive wisdom."),
    Mantra("Lord Vaidyanathar (Vaitheeswaran)", "To see the karmic block in a chart and the right remedy", true, "श्री वैद्यनाथ स्वामिने नमः",
        "ஓம் ஸ்ரீ வைத்யநாத ஸ்வாமினே நமஹ", "Om Sri Vaidyanatha Swamine Namah", "Salutations to Lord Vaidyanatha, the divine healer."),
    Mantra("Goddess Saraswati", "Vak Siddhi: that the words spoken come true", true, "ऐं सरस्वत्यै नमः",
        "ஓம் ஐம் ஸரஸ்வத்யை நமஹ", "Om Aim Saraswatyai Namah", "Salutations to Goddess Saraswati."),
)

/**
 * Synthesises a long, drawn-out "Om" (A-U-M) with additive synthesis: a low voiced tone whose
 * formants glide from "aa" through "oo" into a closed-mouth hum, with a soft swell and fade.
 */
object OmSynth {
    const val RATE = 22050

    fun generate(seconds: Double = 4.8, f0: Double = 118.0): ShortArray {
        val n = (seconds * RATE).toInt()
        val out = FloatArray(n)
        val harmonics = (1..40).filter { it * f0 < 4500 }
        val phases = DoubleArray(harmonics.size)
        val block = 128
        var amps = DoubleArray(harmonics.size)
        var i = 0
        while (i < n) {
            val t = i.toDouble() / n
            // Formants: A (730/1090/2440) -> U (300/870/2240) -> M (nasal hum: 250, highs damped).
            val (f1, f2, f3, nasal) = when {
                t < 0.18 -> Quad(730.0, 1090.0, 2440.0, 0.0)
                t < 0.40 -> { val k = (t - 0.18) / 0.22; Quad(lerp(730.0, 300.0, k), lerp(1090.0, 870.0, k), lerp(2440.0, 2240.0, k), 0.0) }
                t < 0.52 -> { val k = (t - 0.40) / 0.12; Quad(lerp(300.0, 250.0, k), lerp(870.0, 900.0, k), 2240.0, k) }
                else -> Quad(250.0, 900.0, 2200.0, 1.0)
            }
            amps = DoubleArray(harmonics.size) { h ->
                val f = harmonics[h] * f0
                val g = res(f, f1, 90.0) + 0.6 * res(f, f2, 110.0) + 0.25 * res(f, f3, 160.0)
                val tilt = 1.0 / harmonics[h]
                val hum = exp(-f / 380.0) * 1.6
                (g * tilt) * (1 - nasal) + hum * tilt * nasal
            }
            val end = minOf(n, i + block)
            for (s in i until end) {
                val time = s.toDouble() / RATE
                val vib = 1.0 + 0.004 * sin(2 * PI * 4.8 * time)
                var v = 0.0
                for (h in harmonics.indices) {
                    phases[h] += 2 * PI * harmonics[h] * f0 * vib / RATE
                    v += amps[h] * sin(phases[h])
                }
                val x = s.toDouble() / n
                val env = minOf(1.0, time / 0.35) * minOf(1.0, (1 - x) / 0.22) * (0.85 + 0.15 * sin(PI * x))
                out[s] = (v * env).toFloat()
            }
            i = end
        }
        val peak = out.maxOf { kotlin.math.abs(it) }.coerceAtLeast(1e-6f)
        return ShortArray(n) { (out[it] / peak * 0.85f * Short.MAX_VALUE).toInt().toShort() }
    }

    private data class Quad(val a: Double, val b: Double, val c: Double, val d: Double)
    private fun lerp(a: Double, b: Double, k: Double) = a + (b - a) * k
    private fun res(f: Double, centre: Double, bw: Double) = 1.0 / (1.0 + ((f - centre) / bw) * ((f - centre) / bw))
}

/** Plays the invocation sequence: each mantra 9 times, then loops. */
class InvocationPlayer(private val context: Context) {
    var playing by mutableStateOf(false); private set
    var mantraIndex by mutableIntStateOf(0); private set
    var count by mutableIntStateOf(0); private set
    var cycle by mutableIntStateOf(1); private set
    var status by mutableStateOf<String?>(null); private set
    var repeats by mutableIntStateOf(9)
    var volume by mutableStateOf(0.8f)
    private val sp = context.getSharedPreferences("prasna", Context.MODE_PRIVATE)
    /** "sa" = Sanskrit voice, "hi" = Hindi voice (both read the Devanagari), "ta" = Tamil voice reading the Tamil script. */
    var voice by mutableStateOf(sp.getString("invVoice", "hi") ?: "hi"); private set

    /** Text-to-speech engine package (e.g. a Sanskrit TTS app); null = the phone's default engine. */
    var engine by mutableStateOf(sp.getString("invEngine", null)); private set
    var engines by mutableStateOf<List<Pair<String, String>>>(emptyList()); private set

    fun chooseEngine(pkg: String?) {
        if (pkg == engine) return
        engine = pkg
        sp.edit().putString("invEngine", pkg).apply()
        val wasPlaying = playing
        pause(); tts?.shutdown(); tts = null; ttsReady = false
        ensureTts { if (wasPlaying) start() }
    }

    fun chooseVoice(v: String) {
        if (v == voice) return
        voice = v
        sp.edit().putString("invVoice", v).apply()
        tts?.let { applyLanguage(it) }
    }

    private fun applyLanguage(t: TextToSpeech) {
        val name = when (voice) { "ta" -> "Tamil"; "sa" -> "Sanskrit"; else -> "Hindi" }
        var r = t.setLanguage(when (voice) { "ta" -> Locale("ta", "IN"); "sa" -> Locale("sa", "IN"); else -> Locale("hi", "IN") })
        if (voice == "sa" && (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED)) {
            // Some Sanskrit engines register as "san" or without a country.
            r = t.setLanguage(Locale("san"))
            if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) r = t.setLanguage(Locale("sa"))
        }
        status = if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED)
            "$name voice not found in " + (engines.firstOrNull { it.first == (engine ?: t.defaultEngine) }?.second ?: "this engine") +
                ". Pick the engine that has it below, or install it in Settings › Text-to-speech. Using the engine's default voice."
        else null
    }

    /** Lists installed speech engines without starting playback. */
    fun loadEngines() { if (engines.isEmpty()) ensureTts { } }

    private fun spokenText(m: Mantra): String =
        if (voice == "ta") (if (m.om) m.tamil.removePrefix("ஓம்").trim() else m.tamil) else m.devanagari

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var job: Job? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private val waiting = ConcurrentHashMap<String, () -> Unit>()
    private val om: ShortArray by lazy { OmSynth.generate() }
    private var track: AudioTrack? = null
    private var skip = false

    private fun ensureTts(onReady: () -> Unit) {
        if (tts != null && ttsReady) { onReady(); return }
        status = "Preparing voice…"
        tts = TextToSpeech(context.applicationContext, { code ->
            if (code == TextToSpeech.SUCCESS) {
                val t = tts!!
                status = null
                engines = runCatching { t.engines.map { it.name to it.label } }.getOrDefault(engines)
                applyLanguage(t)
                t.setSpeechRate(0.62f)
                t.setPitch(0.78f)
                t.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(id: String?) {}
                    override fun onDone(id: String?) { id?.let { waiting.remove(it)?.invoke() } }
                    @Deprecated("Deprecated in Java") override fun onError(id: String?) { id?.let { waiting.remove(it)?.invoke() } }
                })
                ttsReady = true
                onReady()
            } else status = "Text-to-speech is not available on this phone."
        }, engine)
        engines = runCatching { tts!!.engines.map { it.name to it.label } }.getOrDefault(emptyList())
    }

    fun start() {
        if (playing) return
        ensureTts {
            playing = true
            job = scope.launch {
                while (isActive) {
                    val m = INVOCATIONS[mantraIndex]
                    while (count < repeats && isActive) {
                        if (skip) break
                        if (m.om) playOm()
                        if (!isActive || skip) break
                        speak(spokenText(m))
                        count++
                        delay(700)
                    }
                    skip = false
                    count = 0
                    mantraIndex = (mantraIndex + 1) % INVOCATIONS.size
                    if (mantraIndex == 0) cycle++
                    delay(1200)
                }
            }
        }
    }

    fun pause() {
        job?.cancel(); job = null
        playing = false
        runCatching { track?.stop() }
        tts?.stop()
        waiting.values.toList().forEach { it() }
        waiting.clear()
    }

    fun next() { skip = true; runCatching { track?.stop() }; tts?.stop(); waiting.values.toList().forEach { it() }; waiting.clear() }

    fun restart() { pause(); mantraIndex = 0; count = 0; cycle = 1 }

    fun jumpTo(i: Int) { val was = playing; pause(); mantraIndex = i; count = 0; if (was) start() }

    private suspend fun playOm() {
        val samples = kotlinx.coroutines.withContext(Dispatchers.Default) { om }
        val t = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(OmSynth.RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setBufferSizeInBytes(samples.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track = t
        try {
            t.write(samples, 0, samples.size)
            t.setVolume(volume)
            t.play()
            delay((samples.size * 1000L) / OmSynth.RATE + 150)
        } finally {
            runCatching { t.stop() }
            t.release()
            if (track === t) track = null
        }
    }

    private suspend fun speak(text: String) {
        val t = tts ?: return
        val id = "m" + System.nanoTime()
        suspendCancellableCoroutine { cont ->
            waiting[id] = { if (cont.isActive) cont.resume(Unit) }
            val params = android.os.Bundle().apply { putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume) }
            if (t.speak(text, TextToSpeech.QUEUE_FLUSH, params, id) != TextToSpeech.SUCCESS) waiting.remove(id)?.invoke()
            cont.invokeOnCancellation { waiting.remove(id); t.stop() }
        }
    }

    fun release() { pause(); tts?.shutdown(); tts = null; ttsReady = false }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun InvocationScreen(player: InvocationPlayer, nav: Nav) {
    val m = INVOCATIONS[player.mantraIndex]
    Column(Modifier.fillMaxSize()) {
        BackBar("Invocation before reading", nav.back)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            InfoCard {
                Text(m.deity, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                Text(m.purpose, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                Text((if (m.om) "ॐ " else "") + m.devanagari, fontSize = 22.sp, lineHeight = 32.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                Text(m.tamil, fontSize = 17.sp, lineHeight = 26.sp, modifier = Modifier.fillMaxWidth().padding(top = 8.dp), textAlign = TextAlign.Center)
                Text(m.roman, fontSize = 15.sp, modifier = Modifier.fillMaxWidth().padding(top = 8.dp), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.secondary)
                Text(m.meaning, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().padding(top = 8.dp), textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                Text("${player.count} of ${player.repeats}  ·  mantra ${player.mantraIndex + 1} of ${INVOCATIONS.size}  ·  round ${player.cycle}", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center, fontWeight = FontWeight.Medium)
                LinearProgressIndicator(progress = { player.count / player.repeats.toFloat() }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            }
            player.status?.let { Text(it, fontSize = 13.sp, color = Bad, modifier = Modifier.padding(vertical = 6.dp)) }
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { if (player.playing) player.pause() else player.start() }, modifier = Modifier.weight(1f)) { Text(if (player.playing) "Pause" else "Begin chanting") }
                OutlinedButton(onClick = { player.next() }, enabled = player.playing) { Text("Next") }
                OutlinedButton(onClick = { player.restart() }) { Text("Restart") }
            }
            Text("Voice", fontSize = 12.sp)
            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                androidx.compose.material3.FilterChip(selected = player.voice == "sa", onClick = { player.chooseVoice("sa") }, label = { Text("Sanskrit voice") })
                androidx.compose.material3.FilterChip(selected = player.voice == "hi", onClick = { player.chooseVoice("hi") }, label = { Text("Hindi voice (Sanskrit text)") })
                androidx.compose.material3.FilterChip(selected = player.voice == "ta", onClick = { player.chooseVoice("ta") }, label = { Text("Tamil voice") })
            }
            LaunchedEffect(Unit) { player.loadEngines() }
            if (player.engines.size > 1) {
                Text("Speech engine", fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    androidx.compose.material3.FilterChip(selected = player.engine == null, onClick = { player.chooseEngine(null) }, label = { Text("Phone default") })
                    player.engines.forEach { (pkg, label) ->
                        androidx.compose.material3.FilterChip(selected = player.engine == pkg, onClick = { player.chooseEngine(pkg) }, label = { Text(label) })
                    }
                }
            }
            Text("Volume", fontSize = 12.sp)
            Slider(player.volume, { player.volume = it }, valueRange = 0.1f..1f)
            SectionTitle("Sequence (each ${player.repeats} times, then repeats)")
            INVOCATIONS.forEachIndexed { i, x ->
                OutlinedButton(onClick = { player.jumpTo(i) }, modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                    Text("${i + 1}. ${x.deity}" + if (i == player.mantraIndex) "  ●" else "", fontWeight = if (i == player.mantraIndex) FontWeight.Bold else FontWeight.Normal)
                }
            }
            Text(
                "The Om is generated by the app as a long A-U-M. The rest is spoken by your phone's voice: a Sanskrit or Hindi voice reads the Devanagari, a Tamil voice reads the Tamil script. If your Sanskrit voice is a separate app, pick it under Speech engine. Install the voice in Settings › Text-to-speech › Google for the best sound. Before a session: wash hands and feet, apply vibhuti, light a lamp facing East or North.",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 12.dp),
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

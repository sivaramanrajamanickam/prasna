package app.prasna.ai

import app.prasna.core.Category
import app.prasna.core.Citation
import app.prasna.core.Finding
import app.prasna.core.PrasnaChart
import app.prasna.core.Sources
import app.prasna.core.WebSource
import app.prasna.core.dms
import com.anthropic.client.AnthropicClient
import com.anthropic.client.okhttp.AnthropicOkHttpClient
import com.anthropic.errors.AnthropicServiceException
import com.anthropic.errors.UnauthorizedException
import com.anthropic.errors.PaymentRequiredException
import com.anthropic.errors.RateLimitException
import com.anthropic.models.beta.AnthropicBeta
import com.anthropic.models.beta.messages.BetaBase64ImageSource
import com.anthropic.models.beta.messages.BetaContentBlockParam
import com.anthropic.models.beta.messages.BetaImageBlockParam
import com.anthropic.models.beta.messages.BetaMessage
import com.anthropic.models.beta.messages.BetaOutputConfig
import com.anthropic.models.beta.messages.BetaStopReason
import com.anthropic.models.beta.messages.BetaThinkingConfigAdaptive
import com.anthropic.models.beta.messages.BetaWebSearchTool20260318
import com.anthropic.models.beta.messages.MessageCreateParams
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Base64

/** A rule the user imported from a book (stored in the Google Sheet "Rules" tab). */
@Serializable
data class LibraryRule(
    val id: String,
    val statement: String,
    val category: String = "GENERAL",
    val system: String = "CLASSICAL",
    val book: String = "",
    val author: String = "",
    val chapter: String = "",
    val verse: String = "",
    val page: Int? = null,
    val language: String = "",
    val sourceFile: String = "",
    val notes: String = "",
)

data class AiAnswer(val markdown: String, val sources: List<WebSource>, val model: String)

class AiException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * Claude calls. The API key belongs to the user and never leaves the phone except to
 * api.anthropic.com. Uses the beta Messages endpoint so server-side refusal fallbacks can be on.
 */
class PrasnaAi(apiKey: String, private val model: String = DEFAULT_MODEL) {

    companion object {
        const val DEFAULT_MODEL = "claude-opus-5-5"
        val MODELS = listOf(
            "claude-opus-5-5" to "Claude Opus 5.5 (best reasoning)",
            "claude-sonnet-5-5" to "Claude Sonnet 5.5 (faster, cheaper)",
            "claude-haiku-5-5" to "Claude Haiku 5.5 (cheapest, for bulk PDF reading)",
        )
        private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    }

    private val client: AnthropicClient = AnthropicOkHttpClient.builder()
        .apiKey(apiKey)
        .timeout(Duration.ofMinutes(5))
        .build()

    private fun base(maxTokens: Long, effort: BetaOutputConfig.Effort): MessageCreateParams.Builder {
        val b = MessageCreateParams.builder()
            .model(model)
            .maxTokens(maxTokens)
            .thinking(BetaThinkingConfigAdaptive.builder().build())
            .outputConfig(BetaOutputConfig.builder().effort(effort).build())
        // Server-side refusal fallback, routed by category (Opus 5.5 / Sonnet 5.5).
        if (model == "claude-opus-5-5" || model == "claude-sonnet-5-5") {
            b.fallbacksDefault().addBeta(AnthropicBeta.SERVER_SIDE_FALLBACK_2026_07_01)
        }
        return b
    }

    private fun send(params: MessageCreateParams): BetaMessage = try {
        client.beta().messages().create(params)
    } catch (e: UnauthorizedException) {
        throw AiException("Your Anthropic API key was rejected. Check it in Settings.", e)
    } catch (e: PaymentRequiredException) {
        throw AiException("Your Anthropic account has no credit left. Add credit at console.anthropic.com.", e)
    } catch (e: RateLimitException) {
        throw AiException("Anthropic rate limit reached. Wait a minute and try again.", e)
    } catch (e: AnthropicServiceException) {
        throw AiException("Claude API error (${e.statusCode()}): ${e.message}", e)
    } catch (e: Exception) {
        throw AiException("Could not reach Claude: ${e.message}", e)
    }

    private fun textOf(m: BetaMessage): String =
        m.content().mapNotNull { it.text().orElse(null)?.text() }.joinToString("")

    private fun checkRefusal(m: BetaMessage) {
        if (m.stopReason().orElse(null) == BetaStopReason.REFUSAL) {
            throw AiException("Claude declined this request. Try rephrasing the question.")
        }
    }

    /** Pick the category of a free-text question. */
    fun classify(question: String): Category {
        val names = Category.entries.joinToString("\n") { "${it.name}: ${it.label}" }
        val p = base(2000, BetaOutputConfig.Effort.LOW)
            .system("You sort horary (Prasna) astrology questions into categories. Reply with the category NAME only, nothing else.\n$names")
            .addUserMessage(question)
            .build()
        val m = send(p)
        checkRefusal(m)
        val t = textOf(m).trim().uppercase()
        return Category.entries.firstOrNull { t.contains(it.name) } ?: Category.guess(question)
    }

    /** Full cited answer. [findings] come from the built-in rule engine; [library] from the user's imported books. */
    fun answer(
        question: String,
        category: Category,
        chart: PrasnaChart,
        findings: List<Finding>,
        library: List<LibraryRule>,
        allowWeb: Boolean,
    ): AiAnswer {
        val system = """
You are a careful Prasna (horary) astrologer and a scholar of the classical texts. You answer a question using ONLY:
(1) the chart data given (already computed; do not recompute positions),
(2) the numbered FINDINGS from the app's rulebook, each with its source,
(3) the LIBRARY rules the user extracted from their own books, each with book/chapter/verse/page,
(4) web pages you find with the web search tool (only if available), cited by their URL.

Rules:
- Every interpretive sentence must end with its support in square brackets: [F:id] for a finding, [L:id] for a library rule, or [W:n] for the n-th web source you used. Calculations you state must match the chart data.
- Never invent a book, chapter, verse or quotation. If a principle you know is not in the findings or library, either find it on the web and cite the URL, or label it "(general principle, source not pinned)".
- Keep Kerala/classical, Tajika, KP and Tamil methods clearly labelled; do not mix their rules silently. When they disagree, say so.
- Use the web search tool, when available, to check for further yogas, special aspects or planetary combinations relevant to this exact chart, and only cite reputable pages (texts, scholars, established astrology publishers).
- Be honest that astrology gives indications, not certainties. For health, legal or money questions, add one short line suggesting the person also consult a qualified professional.
- Write in clear, warm English. Structure:
  ## Answer  (2-4 sentences, the verdict and its strength)
  ## Why  (bullets, each with citations)
  ## Timing  (only if the chart supports it, with citations)
  ## Cautions and remedies  (optional, with citations)
""".trimIndent()

        val user = buildString {
            appendLine("QUESTION: $question")
            appendLine("CATEGORY: ${category.label} (karya bhava ${category.karya.joinToString()})")
            appendLine()
            appendLine(chartText(chart))
            appendLine()
            appendLine("FINDINGS (built-in rulebook):")
            findings.forEach { f ->
                appendLine("- [F:${f.id}] (${f.system.label}, weight ${f.weight}) ${f.title}: ${f.detail} SOURCES: ${f.citations.joinToString("; ") { citeText(it) }}")
            }
            if (library.isNotEmpty()) {
                appendLine()
                appendLine("LIBRARY (user's imported books):")
                library.take(80).forEach { r ->
                    appendLine("- [L:${r.id}] ${r.statement} SOURCE: ${r.book}${if (r.author.isNotBlank()) " by ${r.author}" else ""}" +
                        listOfNotNull(r.chapter.takeIf { it.isNotBlank() }?.let { "ch. $it" }, r.verse.takeIf { it.isNotBlank() }?.let { "v. $it" }, r.page?.let { "p. $it" }).joinToString(", ", " (", ")"))
                }
            }
        }

        var builder = base(16000, BetaOutputConfig.Effort.HIGH).system(system).addUserMessage(user)
        if (allowWeb) builder = builder.addTool(BetaWebSearchTool20260318.builder().maxUses(5L).build())
        var msg = send(builder.build())
        checkRefusal(msg)
        val parts = mutableListOf(msg)
        // Server tools can pause a long turn; continue it a few times.
        var guard = 0
        while (msg.stopReason().orElse(null) == BetaStopReason.PAUSE_TURN && guard++ < 3) {
            builder = builder.addMessage(msg)
            msg = send(builder.build())
            checkRefusal(msg)
            parts += msg
        }
        val sources = linkedMapOf<String, WebSource>()
        val text = StringBuilder()
        for (m in parts) for (block in m.content()) {
            block.text().ifPresent { tb ->
                text.append(tb.text())
                tb.citations().ifPresent { cs ->
                    cs.forEach { c -> c.webSearchResultLocation().ifPresent { w -> sources.putIfAbsent(w.url(), WebSource(w.title().orElse(w.url()), w.url())) } }
                }
            }
            block.webSearchToolResult().ifPresent { r ->
                r.content().resultBlocks().ifPresent { list -> list.forEach { w -> sources.putIfAbsent(w.url(), WebSource(w.title(), w.url())) } }
            }
        }
        return AiAnswer(text.toString().trim(), sources.values.toList(), model)
    }

    /**
     * Read book pages (JPEG images) and pull out Prasna rules with exact locations.
     * Each rule is paraphrased; only a short verse reference is kept, never long passages.
     */
    fun extractRules(
        pagesJpeg: List<ByteArray>,
        pageNumbers: List<Int>,
        book: String,
        author: String,
        language: String,
        sourceFile: String,
    ): List<LibraryRule> {
        val cats = Category.entries.joinToString { it.name }
        val system = """
You extract horary (Prasna) astrology rules from scanned book pages so they can be cited later.
Return ONLY a JSON array (no prose, no code fence). Each item:
{"statement": "...", "category": "<one of $cats>", "system": "<CLASSICAL|KERALA|TAJIKA|KP|TAMIL|PARASHARI>", "chapter": "...", "verse": "...", "page": <printed or PDF page number>, "notes": "..."}
- "statement": the rule in your own words in clear English (translate from Sanskrit/Tamil/Hindi if needed), one rule per item, including its condition and result.
- "chapter"/"verse": exactly as printed (chapter number or name, sloka number). Use "" if not visible. Never guess.
- "page": use the printed page number if visible, otherwise the PDF page number given for that image.
- Skip prefaces, indexes, examples without a rule, and anything that is not a rule.
- If the pages contain no rules, return [].
""".trimIndent()
        val blocks = mutableListOf<BetaContentBlockParam>()
        pagesJpeg.forEachIndexed { i, bytes ->
            blocks += BetaContentBlockParam.ofText("PDF page ${pageNumbers[i]}:")
            blocks += BetaContentBlockParam.ofImage(
                BetaImageBlockParam.builder().source(
                    BetaBase64ImageSource.builder()
                        .mediaType(BetaBase64ImageSource.MediaType.IMAGE_JPEG)
                        .data(Base64.getEncoder().encodeToString(bytes))
                        .build(),
                ).build(),
            )
        }
        blocks += BetaContentBlockParam.ofText("Book: $book${if (author.isNotBlank()) " by $author" else ""}. Language: $language. Extract the rules.")
        val p = base(16000, BetaOutputConfig.Effort.MEDIUM).system(system).addUserMessageOfContentBlockParams(blocks).build()
        val m = send(p)
        checkRefusal(m)
        val raw = textOf(m).trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        val start = raw.indexOf('[')
        val end = raw.lastIndexOf(']')
        if (start < 0 || end <= start) return emptyList()
        val parsed = runCatching { json.decodeFromString<List<LibraryRule>>(raw.substring(start, end + 1).let { fixIds(it) }) }.getOrElse { emptyList() }
        val stamp = System.currentTimeMillis().toString(36)
        return parsed.mapIndexed { i, r ->
            r.copy(
                id = "${book.take(3).uppercase().filter { it.isLetter() }.ifBlank { "BK" }}-$stamp-$i",
                book = book, author = author, language = language, sourceFile = sourceFile,
                category = Category.entries.firstOrNull { it.name == r.category.uppercase() }?.name ?: "GENERAL",
            )
        }
    }

    /** The model's items have no "id"; add an empty one so decoding succeeds. */
    private fun fixIds(arr: String): String = arr.replace(Regex("\\{\\s*\""), "{\"id\":\"\",\"")

    private fun citeText(c: Citation): String {
        val s = Sources.get(c.sourceId)
        return (s?.let { "${it.title} (${it.author})" } ?: c.sourceId) +
            (if (c.location.isNotBlank()) ", ${c.location}" else "") + " [${c.precision.label}]"
    }

    fun chartText(c: PrasnaChart): String = buildString {
        val zone = runCatching { ZoneId.of(c.place.timeZoneId) }.getOrDefault(ZoneId.of("UTC"))
        val fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z")
        appendLine("CHART: ${fmt.format(Instant.ofEpochMilli(c.utcMillis).atZone(zone))} at ${c.place.name} (${"%.4f".format(c.place.latitude)}, ${"%.4f".format(c.place.longitude)})")
        appendLine("Ayanamsa ${c.settings.ayanamsa.label} ${dms(c.ayanamsa, false)}; nodes ${c.settings.node.label}; Gulika method ${c.settings.gulika.label}")
        appendLine("Lagna: ${c.lagnaSign.english} ${dms(c.lagna)} (lord ${c.lagnaSign.lord.english}, ${c.lagnaSign.modality.name.lowercase()}, ${c.lagnaSign.rising.name.lowercase()})")
        c.arudha?.let { appendLine("Arudha (sign touched by querent): ${it.english}") }
        c.tamil?.let { t ->
            t.jamakkol?.let { j -> appendLine("JAMAKKOL (Tamil): Udhayam ${j.udhayam.english}, Aarudam ${j.aarudam.english}" + (j.aarudamNumber?.let { n -> " (number $n)" } ?: " (clock minute)") + ", Surya veedhi ${j.veedhi.english}, Kavippu ${j.kavippu.english}, ${if (j.isDay) "day" else "night"} jamam ${j.jamam}; jama grahas: " + j.jamaGrahas.joinToString { g -> "${if (g.planet == app.prasna.core.Planet.RAHU) "Snake" else g.planet.english} ${g.sign.english} (${"%.1f".format(g.longitude)}°)" }) }
            appendLine("PRASNA MARGA: Vithi ${t.chatra.vithi.english}" + (t.chatra.chatra?.let { ch -> ", Chatra ${ch.english}" } ?: ", Chatra not computed (no Arudha)"))
            t.panchaPakshi?.let { pp -> appendLine("PANCHA PAKSHI: ${if (pp.isDay) "day" else "night"} yama ${pp.yama} part ${pp.subPeriod}; " + (if (pp.birds.isEmpty()) "waning-half tables not loaded" else pp.birds.joinToString { b -> "${b.bird.english} ${b.main.english}/${b.sub.english}" })) }
        }
        appendLine("PLANETS (sidereal):")
        c.planets.filter { it.planet.isClassical }.forEach {
            appendLine("- ${it.planet.english}: ${it.sign.english} ${it.degreeText}, house ${it.house}, ${it.nakshatraName} pada ${it.pada}, star lord ${it.starLord.english}, sub ${it.subLord.english}, ${it.dignity}${if (it.retrograde) ", retrograde" else ""}${if (it.combust) ", combust" else ""}, navamsa ${it.navamsa.english}, speed ${"%.3f".format(it.speed)}°/day")
        }
        appendLine("HOUSES (whole sign): " + c.houses.joinToString("; ") { "${it.house}=${it.sign.english}, lord ${it.lord.english} in ${it.lordHouse}" + (if (it.occupants.isNotEmpty()) ", has ${it.occupants.joinToString { p -> p.english }}" else "") })
        val pc = c.panchanga
        appendLine("PANCHANGA: ${pc.weekdayName} (day lord ${pc.weekdayLord.english}), tithi ${pc.tithi} ${pc.tithiName} ${pc.paksha}, nakshatra ${pc.nakshatraName}, yoga ${pc.yoga}, karana ${pc.karana}, hora lord ${pc.horaLord.english} (hora ${pc.horaNumber}), ${if (pc.isDaytime) "day" else "night"} birth of question")
        appendLine("SPECIAL POINTS: " + c.specialPoints.joinToString("; ") { "${it.name} ${dms(it.longitude, false)} (${app.prasna.core.Sign.of(it.longitude).english} ${dms(it.longitude)})" })
        appendLine("VEDIC ASPECTS (houses aspected): " + c.vedicAspects.entries.joinToString("; ") { "${it.key.english}->${it.value.joinToString()}" })
        appendLine("TAJIKA ASPECTS: " + c.tajikaAspects.joinToString("; ") { "${it.a.english}-${it.b.english} ${it.name} ${"%.2f".format(it.distance)}° ${it.yoga}" }.ifBlank { "none" })
        appendLine("YOGAS: " + c.yogas.joinToString { it.name }.ifBlank { "none" })
        appendLine("KP (KP ayanamsa ${dms(c.kpAyanamsa, false)}${c.kpHoraryNumber?.let { ", horary number $it" } ?: ""}): " +
            c.kpCusps.joinToString("; ") { "cusp ${it.house} ${it.sign.english} ${dms(it.longitude)} star ${it.starLord.english} sub ${it.subLord.english}" })
        appendLine("KP planet significations: " + c.kpSignificators.byPlanet.entries.joinToString("; ") { "${it.key.english}: ${it.value.sorted().joinToString()}" })
        appendLine("KP ruling planets: " + c.rulingPlanets.all().joinToString { it.english })
    }
}

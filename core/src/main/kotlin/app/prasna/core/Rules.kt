package app.prasna.core

import kotlinx.serialization.Serializable
import kotlin.math.abs

@Serializable
enum class Category(
    val label: String,
    /** Karya bhava: the house of the matter (first is primary). */
    val karya: List<Int>,
    /** KP houses that must be signified for a "yes". */
    val kpYes: List<Int>,
    /** KP negating houses; empty = the 12th from each "yes" house. */
    val kpNoExplicit: List<Int> = emptyList(),
    val keywords: List<String>,
) {
    GENERAL("General wish / will it happen?", listOf(11), listOf(1, 11), emptyList(),
        listOf("wish", "happen", "succeed", "success", "hajat", "நடக்குமா")),
    MARRIAGE("Marriage", listOf(7), listOf(2, 7, 11), emptyList(),
        listOf("marry", "marriage", "wedding", "spouse", "husband", "wife", "kahwin", "jodoh", "திருமண", "கல்யாண")),
    LOVE("Love / relationship", listOf(5, 7), listOf(5, 7, 11), emptyList(),
        listOf("love", "girlfriend", "boyfriend", "relationship", "partner", "crush", "cinta", "காதல்")),
    JOB("Getting a job", listOf(10, 6), listOf(2, 6, 10, 11), emptyList(),
        listOf("job", "interview", "employment", "hired", "vacancy", "kerja", "வேலை")),
    CAREER("Promotion / career change", listOf(10), listOf(2, 6, 10, 11), emptyList(),
        listOf("promotion", "career", "transfer", "boss", "office", "naik pangkat", "பதவி")),
    BUSINESS("Business / deal", listOf(7, 10), listOf(7, 10, 11), emptyList(),
        listOf("business", "deal", "contract", "client", "shop", "profit", "perniagaan", "வியாபார")),
    MONEY("Money / gains", listOf(11, 2), listOf(2, 6, 11), emptyList(),
        listOf("money", "gain", "payment", "salary", "income", "wang", "duit", "பணம்")),
    LOAN("Loan / debt", listOf(6), listOf(2, 6, 11), emptyList(),
        listOf("loan", "debt", "borrow", "lend", "pinjaman", "hutang", "கடன்")),
    PROPERTY("Land / house / property", listOf(4), listOf(4, 11, 12), emptyList(),
        listOf("house", "land", "property", "flat", "rumah", "tanah", "வீடு", "நிலம்")),
    VEHICLE("Vehicle", listOf(4), listOf(4, 11), emptyList(),
        listOf("car", "vehicle", "bike", "motor", "kereta", "வாகன")),
    EDUCATION("Education / exam", listOf(4, 5, 9), listOf(4, 9, 11), emptyList(),
        listOf("exam", "study", "result", "school", "university", "degree", "peperiksaan", "தேர்வு", "படிப்பு")),
    CHILDREN("Children / pregnancy", listOf(5), listOf(2, 5, 11), emptyList(),
        listOf("child", "baby", "pregnan", "conceive", "son", "daughter", "anak", "hamil", "குழந்தை")),
    HEALTH("Health / recovery", listOf(1, 6), listOf(1, 5, 11), listOf(6, 8, 12),
        listOf("health", "sick", "ill", "disease", "recover", "surgery", "hospital", "sakit", "உடல்", "நோய்")),
    TRAVEL("Travel / foreign", listOf(9, 12, 3), listOf(3, 9, 12), emptyList(),
        listOf("travel", "trip", "journey", "abroad", "foreign", "visa", "flight", "melancong", "பயண", "வெளிநாடு")),
    LITIGATION("Court case / dispute", listOf(6, 7), listOf(1, 6, 11), listOf(5, 7, 12),
        listOf("court", "case", "lawsuit", "dispute", "police", "mahkamah", "வழக்கு")),
    LOST("Lost or stolen item", listOf(2, 4, 7), listOf(2, 6, 11), listOf(5, 8, 12),
        listOf("lost", "stolen", "theft", "missing", "find", "hilang", "curi", "காணாமல்", "திருட்")),
    HIDDEN("Hidden question (what is on my mind?)", listOf(1), listOf(1, 11), emptyList(),
        listOf("hidden", "mooka", "unspoken", "guess my", "on my mind", "மனதில்", "மூக")),
    ;

    val kpNo: List<Int>
        get() = kpNoExplicit.ifEmpty { kpYes.map { (it - 2).mod(12) + 1 }.filter { it !in kpYes }.distinct() }

    companion object {
        /** Offline keyword guess for free text; [GENERAL] if nothing matches. */
        fun guess(text: String): Category {
            val t = text.lowercase()
            return entries.filter { it != GENERAL }.maxByOrNull { c -> c.keywords.count { t.contains(it.lowercase()) } }
                ?.takeIf { c -> c.keywords.any { t.contains(it.lowercase()) } } ?: GENERAL
        }
    }
}

@Serializable
data class Finding(
    val id: String,
    val title: String,
    val detail: String,
    /** Positive supports a "yes", negative a "no", zero is information only. */
    val weight: Int,
    val system: SystemTag,
    val citations: List<Citation>,
)

@Serializable
data class Verdict(val score: Int, val label: String, val summary: String)

@Serializable
data class Reading(
    val id: String,
    val createdMillis: Long,
    val question: String,
    val category: Category,
    val chart: PrasnaChart,
    val findings: List<Finding>,
    val verdict: Verdict,
    val kpVerdict: Verdict,
    /** Tamil Prasannam (Jamakkol) verdict; null for readings saved before it existed. */
    val tamilVerdict: Verdict? = null,
    /** Claude's answer (Markdown), when an API key is set. */
    val aiAnswer: String? = null,
    val aiSources: List<WebSource> = emptyList(),
    val aiModel: String? = null,
    /** Birth profile names, omens and breath used for this reading. */
    val querentName: String? = null,
    val partnerName: String? = null,
    val omens: List<String> = emptyList(),
    val breath: Breath? = null,
)

data class Evaluation(val findings: List<Finding>, val verdict: Verdict, val kpVerdict: Verdict, val tamilVerdict: Verdict)

@Serializable
data class WebSource(val title: String, val url: String)

/** Built-in rule engine. Every rule paraphrases a classical principle and carries its source. */
object RuleEngine {

    private val UPACHAYA = setOf(3, 6, 10, 11)
    private val KENDRA = setOf(1, 4, 7, 10)
    private val DUSTHANA = setOf(6, 8, 12)

    fun evaluate(c: PrasnaChart, cat: Category, ctx: QueryContext = QueryContext()): Evaluation {
        val f = mutableListOf<Finding>()
        val k = cat.karya.first()
        val kSign = c.signOfHouse(k)
        val ll = c.lagnaSign.lord
        val kl = kSign.lord
        val waxing = c.panchanga.moonWaxing
        val mercAfflicted = c.planets.any { it.sign == c.p(Planet.MERCURY).sign && it.planet in listOf(Planet.SUN, Planet.MARS, Planet.SATURN, Planet.RAHU, Planet.KETU) }
        fun benefic(p: Planet) = Knowledge.isNaturalBenefic(p, waxing, mercAfflicted)
        val classical = c.planets.filter { it.planet in Planet.NINE }

        // Lords of Lagna and karya.
        f += strength("lagna-lord", "Lagna lord ${ll.english}", c.p(ll), "the querent's own strength")
        if (kl != ll) f += strength("karya-lord", "Karya lord ${kl.english} (lord of house $k)", c.p(kl), "the strength of the matter asked about")
        else f += Finding("same-lord", "Lagna lord also rules house $k", "${ll.english} rules both the Lagna and the karya bhava, so the querent and the matter are already linked.", 1, SystemTag.CLASSICAL, listOf(cite("PT")))

        // Tajika: Ithasala / Easarapha between the two lords, and the Moon.
        if (kl != ll) {
            val asp = c.tajikaAspects.firstOrNull { setOf(it.a, it.b) == setOf(ll, kl) }
            f += if (asp == null) Finding("tajika-none", "No Tajika aspect between ${ll.english} and ${kl.english}",
                "The two significators are not within the mean of their orbs (${"%.1f".format((Knowledge.deeptamsa(ll) + Knowledge.deeptamsa(kl)) / 2)}°) of any aspect. Look for a third planet transferring light (Nakta/Yamaya).",
                -1, SystemTag.TAJIKA, listOf(cite("PT"), cite("TN")))
            else if (asp.applying) Finding("tajika-ithasala", "Ithasala: ${ll.english} and ${kl.english} applying (${asp.name})",
                "They are ${"%.2f".format(asp.distance)}° from an exact ${asp.name.lowercase()}" + (asp.daysToExact?.let { " (about ${"%.1f".format(it)} days at current speeds)" } ?: "") +
                    ". An applying aspect between the lords of the Lagna and the matter shows that the matter will come about" + (if (asp.friendly) ", easily (friendly aspect)." else ", but with effort or friction (inimical aspect)."),
                if (asp.friendly) 3 else 2, SystemTag.TAJIKA, listOf(cite("PT"), cite("TN")))
            else Finding("tajika-easarapha", "Easarapha: ${ll.english} and ${kl.english} separating (${asp.name})",
                "The aspect has already perfected and is separating by ${"%.2f".format(asp.distance)}°. Classical texts read this as the matter having passed, or slipping away.",
                -2, SystemTag.TAJIKA, listOf(cite("PT"), cite("TN")))
        }
        c.tajikaAspects.firstOrNull { it.applying && setOf(it.a, it.b) == setOf(Planet.MOON, kl) && kl != Planet.MOON }?.let {
            f += Finding("moon-ithasala", "Moon applying to ${kl.english}", "The Moon, co-significator of every question, applies to the karya lord (${it.name}, ${"%.2f".format(it.distance)}° away).",
                2, SystemTag.TAJIKA, listOf(cite("PT"), cite("TN")))
        }

        // Exchange of places between Lagna lord and karya.
        val llHouse = c.p(ll).house
        val klHouse = c.p(kl).house
        if (kl != ll && llHouse == k) f += Finding("ll-in-karya", "Lagna lord in house $k", "The querent's significator has gone to the house of the matter: strong desire and likely success.", 2, SystemTag.CLASSICAL, listOf(cite("PT")))
        if (kl != ll && klHouse == 1) f += Finding("kl-in-lagna", "Karya lord in the Lagna", "The matter comes to the querent: favourable.", 2, SystemTag.CLASSICAL, listOf(cite("PT")))
        if (klHouse in DUSTHANA && k !in DUSTHANA) f += Finding("kl-dusthana", "Karya lord in house $klHouse", "The lord of the matter sits in a dusthana (6, 8, 12): obstacles, delay or loss.", -2, SystemTag.CLASSICAL, listOf(cite("PT"), cite("PHD")))

        // Moon.
        val moon = c.p(Planet.MOON)
        if (moon.house in DUSTHANA) f += Finding("moon-dusthana", "Moon in house ${moon.house}", "The Moon in the 6th, 8th or 12th from the Prasna Lagna is adverse for the question.", -2, SystemTag.KERALA, listOf(cite("PM"), cite("PT")))
        else if (moon.house in KENDRA || moon.house in listOf(5, 9, 11)) f += Finding("moon-good", "Moon in house ${moon.house}", "A Moon in a kendra, trikona or the 11th supports the question" + (if (waxing) ", more so as it is waxing." else ", though it is waning."), if (waxing) 2 else 1, SystemTag.KERALA, listOf(cite("PM"), cite("PT")))
        if (!waxing) f += Finding("moon-waning", "Waning Moon", "The Moon is in the dark half (${c.panchanga.tithiName}); natural benefic strength is reduced.", -1, SystemTag.CLASSICAL, listOf(cite("BPHS")))

        // Rising nature of the Lagna.
        val lagnaHasBenefic = classical.any { it.house == 1 && benefic(it.planet) }
        when (c.lagnaSign.rising) {
            Rising.SHIRSHODAYA -> f += Finding("shirshodaya", "Shirshodaya Lagna (${c.lagnaSign.english})",
                "A sign that rises head first" + (if (lagnaHasBenefic) ", occupied by a benefic, promises success." else " indicates success when benefics support it."), if (lagnaHasBenefic) 2 else 1, SystemTag.CLASSICAL, listOf(cite("SP"), cite("BJ", "Chapter 1")))
            Rising.PRISHTODAYA -> f += Finding("prishtodaya", "Prishtodaya Lagna (${c.lagnaSign.english})", "A sign that rises hind part first indicates failure or delay unless strongly supported.", -1, SystemTag.CLASSICAL, listOf(cite("SP"), cite("BJ", "Chapter 1")))
            Rising.UBHAYODAYA -> f += Finding("ubhayodaya", "Ubhayodaya Lagna (Pisces)", "Rises both ways: mixed results.", 0, SystemTag.CLASSICAL, listOf(cite("SP"), cite("BJ", "Chapter 1")))
        }

        // Benefics and malefics in kendras and the karya bhava.
        val bInKendra = classical.filter { it.house in KENDRA && benefic(it.planet) }
        val mInLagna7 = classical.filter { (it.house == 1 || it.house == 7) && !benefic(it.planet) }
        if (bInKendra.isNotEmpty()) f += Finding("benefic-kendra", "Benefics in kendras", bInKendra.joinToString { "${it.planet.english} (house ${it.house})" } + ": kendras held by benefics favour the question.", minOf(2, bInKendra.size), SystemTag.CLASSICAL, listOf(cite("SP"), cite("PT")))
        if (mInLagna7.isNotEmpty()) f += Finding("malefic-1-7", "Malefics in Lagna/7th", mInLagna7.joinToString { "${it.planet.english} (house ${it.house})" } + ": trouble, opposition or anxiety.", -minOf(2, mInLagna7.size), SystemTag.CLASSICAL, listOf(cite("SP"), cite("PT")))
        val inK = classical.filter { it.house == k }
        inK.forEach {
            val good = benefic(it.planet) || k in UPACHAYA
            f += Finding("in-karya-${it.planet.name}", "${it.planet.english} in house $k",
                if (benefic(it.planet)) "A benefic in the house of the matter nourishes it." else if (k in UPACHAYA) "A malefic in an upachaya (3, 6, 10, 11) house of the matter helps it." else "A malefic in the house of the matter harms it.",
                if (good) 1 else -1, SystemTag.CLASSICAL, listOf(cite("PHD"), cite("PT")))
        }
        val maleficsUpachaya = classical.filter { !benefic(it.planet) && it.house in setOf(3, 6, 11) }
        if (maleficsUpachaya.isNotEmpty()) f += Finding("malefic-upachaya", "Malefics in 3, 6, 11", maleficsUpachaya.joinToString { "${it.planet.english} (house ${it.house})" } + ": malefics do well in these houses.", 1, SystemTag.CLASSICAL, listOf(cite("PHD")))

        // Jupiter's aspect.
        val jupAspects = c.vedicAspects[Planet.JUPITER].orEmpty() + c.p(Planet.JUPITER).house
        if (k in jupAspects || 1 in jupAspects) f += Finding("jupiter-aspect", "Jupiter protects", "Jupiter occupies or aspects " + listOfNotNull(if (1 in jupAspects) "the Lagna" else null, if (k in jupAspects) "house $k" else null).joinToString(" and ") + ".", 1, SystemTag.CLASSICAL, listOf(cite("BPHS"), cite("PHD")))

        // Yogas.
        c.yogas.filter { it.name.startsWith("Papakartari") || it.name.startsWith("Subhakartari") || it.name == "Kemadruma" }.forEach {
            f += Finding("yoga-${it.name}", it.name, it.description, if (it.favourable) 1 else -1, SystemTag.CLASSICAL, listOf(it.citation))
        }

        // Category-specific.
        when (cat) {
            Category.LOST -> {
                val mod = c.lagnaSign.modality
                f += Finding("lost-place", "Where is it? (${mod.name.lowercase()} Lagna)", when (mod) {
                    Modality.FIXED -> "Fixed Lagna: the article is still within the premises / nearby and has not been carried away."
                    Modality.MOVABLE -> "Movable Lagna: the article has moved or been taken some distance away."
                    Modality.DUAL -> "Dual Lagna: it is just outside or near the premises."
                }, 0, SystemTag.CLASSICAL, listOf(cite("PT"), cite("SP")))
                f += Finding("lost-direction", "Direction", "The Lagna ${c.lagnaSign.english} points ${c.lagnaSign.direction}; the 7th sign ${c.signOfHouse(7).english} (the thief) points ${c.signOfHouse(7).direction}.", 0, SystemTag.CLASSICAL, listOf(cite("BJ", "Chapter 1"), cite("PT")))
                val thiefP = classical.filter { it.house == 7 }
                if (thiefP.isNotEmpty()) f += Finding("lost-thief", "Planets in the 7th (taker)", thiefP.joinToString { it.planet.english } + " describe the person who took it.", 0, SystemTag.CLASSICAL, listOf(cite("PT"), cite("PJ")))
            }
            Category.TRAVEL -> f += Finding("travel-lagna", "${c.lagnaSign.modality.name.lowercase().replaceFirstChar { it.uppercase() }} Lagna for travel",
                when (c.lagnaSign.modality) {
                    Modality.MOVABLE -> "A movable Lagna favours the journey taking place soon."
                    Modality.FIXED -> "A fixed Lagna holds the person back: the journey may not happen or is delayed."
                    Modality.DUAL -> "A dual Lagna: the journey happens after some to-and-fro."
                }, when (c.lagnaSign.modality) { Modality.MOVABLE -> 1; Modality.FIXED -> -1; Modality.DUAL -> 0 }, SystemTag.CLASSICAL, listOf(cite("SP"), cite("PT")))
            Category.HEALTH -> {
                val m8 = classical.filter { it.house == 8 && !benefic(it.planet) }
                if (m8.isNotEmpty()) f += Finding("health-8", "Malefic in the 8th", m8.joinToString { it.planet.english } + " in the 8th: the illness needs care.", -2, SystemTag.CLASSICAL, listOf(cite("PT"), cite("PM")))
                val l8 = c.lordOfHouse(8)
                if (c.p(l8).house == 1) f += Finding("health-8lord", "8th lord in the Lagna", "${l8.english} brings 8th-house matters to the querent.", -1, SystemTag.CLASSICAL, listOf(cite("PT")))
                f += pmHealth(c, benefic = ::benefic)
            }
            else -> Unit
        }

        // Prasna Marga Part II: question-specific rules.
        f += PmPart2.findings(c, cat, ::benefic)

        // Sarvashtakavarga of the Prasna chart: strength of the house of the matter (PM Part II, Ch. 32, st. 57-68).
        run {
            val sav = Ashtakavarga.of(c).sav
            fun hs(h: Int) = sav[c.signOfHouse(h).ordinal]
            val min = listOf(25, 22, 29, 24, 25, 34, 19, 24, 29, 36, 54, 16)
            val kv = hs(k)
            val strong = kv > min[k - 1]
            val gain = hs(11) > hs(12)
            f += Finding("av-sav", "Sarvashtakavarga: house $k has $kv bindus", "Prasna Marga's benchmark for house $k is ${min[k - 1]}; " +
                (if (strong) "above it, so the house of the matter is strong. " else "not above it, so the house of the matter is weak. ") +
                "11th ${hs(11)} vs 12th ${hs(12)}: " + (if (gain) "gains exceed losses." else "losses weigh more than gains.") +
                " Signs above 30 bindus are best, 25-30 middling, below 25 weak.",
                (if (strong) 1 else -1) + (if (gain) 0 else -1), SystemTag.KERALA,
                listOf(Citation("PM", "PM2-32-0005, Part II, Ch. 32, st. 57-68, p.402", Precision.VERSE), cite("BPHS", "Ch. 66-67")))
        }

        // Birth profile, partner, omens and breath (when given).
        f += ContextRules.findings(c, cat, ctx)
        // The hidden (unspoken) question is read for every query; weight 0, so it never moves the verdict.
        f += HiddenQuestion.findings(c, ctx)

        // Prasna Marga: Five Sutras and the one-year Trisphuta dasa.
        f += sutras(c)
        Timing.trisphutaDasa(c)?.let { f += it }

        // Hora lord (information).
        val hl = c.panchanga.horaLord
        f += Finding("hora", "Hora of ${hl.english}", "Question asked in the hora of ${hl.english} (${Knowledge.KARAKAS[hl] ?: ""}). " +
            (if (hl == kl || hl == ll) "The hora lord is itself a significator of the question." else "Relation of ${hl.english} to the karya lord: ${Knowledge.relation(hl, kl).name.lowercase()}."),
            if (hl == kl || hl == ll) 1 else 0, SystemTag.CLASSICAL, listOf(cite("SS"), cite("PM")))

        val score = f.sumOf { it.weight }
        val verdict = Verdict(score, label(score), summary(score, cat))

        // KP: cuspal sub-lord of the primary house.
        val kpF = kpFindings(c, cat)
        f += kpF
        val kpScore = kpF.sumOf { it.weight }
        val kpVerdict = Verdict(kpScore, label(kpScore * 2), when {
            kpScore >= 2 -> "KP: the cuspal sub-lord promises the matter."
            kpScore <= -2 -> "KP: the cuspal sub-lord denies or blocks the matter."
            else -> "KP: mixed signification; judge with the ruling planets and dasa/transit timing."
        })
        // Tamil Prasannam: separate verdict, never mixed into the classical score.
        val tf = tamilFindings(c, cat)
        f += tf
        val tScore = tf.sumOf { it.weight }
        val tamilVerdict = Verdict(tScore, label(tScore), when {
            tf.any { it.id == "jk-kavippu-udhayam" } -> "Jamakkol: Kavippu covers the Udhayam, which denies the matter."
            tScore >= 2 -> "Jamakkol: Udhayam, Aarudam and Kavippu support the matter."
            tScore <= -2 -> "Jamakkol: the matter is obstructed (see Kavippu and Aarudam)."
            else -> "Jamakkol: mixed; read the jama grahas and the inner planets together."
        })
        return Evaluation(f, verdict, kpVerdict, tamilVerdict)
    }

    fun tamilFindings(c: PrasnaChart, cat: Category): List<Finding> {
        val out = mutableListOf<Finding>()
        val t = c.tamil ?: return out
        val jk = t.jamakkol
        val T = SystemTag.TAMIL
        if (jk != null) {
            val ud = jk.udhayam
            val ul = ud.lord
            val kHouse = houseFrom(ud, jk.kavippu)
            val aHouse = houseFrom(ud, jk.aarudam)
            val src = listOf(cite("JKG"), cite("JKB"), cite("RVL"))
            out += Finding("jk-setup", "Jamakkol: Udhayam ${ud.english}, Aarudam ${jk.aarudam.english}, Kavippu ${jk.kavippu.english}",
                "Udhayam ${ud.english} (${ud.tamil}) rises in this period; Aarudam ${jk.aarudam.english}" + (jk.aarudamNumber?.let { " from your number $it" } ?: " from the clock minute") +
                    "; the Sun's path is ${jk.veedhi.english} veedhi, so counting the same ${houseFrom(jk.aarudam, jk.veedhi)} signs from Udhayam puts Kavippu in ${jk.kavippu.english}. Udhayam stands for the matter asked and its future; Aarudam for the querent's intention and its past.",
                0, T, src)
            when {
                jk.kavippu == ud -> out += Finding("jk-kavippu-udhayam", "Kavippu falls on the Udhayam",
                    "Kavippu \"carries the weight of ten Rahus\". On the Udhayam itself it is the strongest denial: the matter does not come about.", -5, T, src)
                kHouse in cat.karya -> out += Finding("jk-kavippu-karya", "Kavippu in house $kHouse from Udhayam (the house of the question)",
                    "Kavippu covering the house that owns the question denies that matter.", -3, T, src)
                c.p(ul).sign == jk.kavippu -> out += Finding("jk-kavippu-lord", "Kavippu with the Udhayam lord ${ul.english}",
                    "The Udhayam lord sits under Kavippu: the matter is damaged through its own lord.", -2, T, src)
                else -> out += Finding("jk-kavippu-free", "Kavippu in house $kHouse, away from the question",
                    "Kavippu in an unrelated house is not a denial.", 1, T, src)
            }
            if (aHouse in setOf(6, 8, 12)) out += Finding("jk-aarudam-dusthana", "Aarudam in the $aHouse${ordSuffix(aHouse)} from Udhayam",
                "Aarudam in the 6th, 8th or 12th from Udhayam is read as unfavourable: the intention and the outcome are at odds.", -2, T, src)
            else out += Finding("jk-aarudam", "Aarudam in house $aHouse from Udhayam", "Not in the 6th, 8th or 12th, so no obstruction from the Aarudam.", 1, T, src)
            val lp = c.p(ul)
            when {
                lp.dignityScore >= 3 -> out += Finding("jk-lord-strong", "Udhayam lord ${ul.english} is ${lp.dignity.lowercase()}", "A strong Udhayam lord supports a favourable answer.", 2, T, src)
                lp.dignityScore <= -4 -> out += Finding("jk-lord-weak", "Udhayam lord ${ul.english} is debilitated", "A debilitated Udhayam lord makes a 'yes' hard to obtain.", -2, T, src)
                else -> Unit
            }
            val lordHouse = houseFrom(ud, lp.sign)
            val l10 = ud.plus(9).lord; val l11 = ud.plus(10).lord
            if (lordHouse in setOf(10, 11) || lp.sign == c.p(l10).sign || lp.sign == c.p(l11).sign)
                out += Finding("jk-lord-10-11", "Udhayam lord linked to the 10th/11th from Udhayam",
                    "${ul.english} is in house $lordHouse from Udhayam" + (if (lp.sign == c.p(l10).sign || lp.sign == c.p(l11).sign) ", together with the lord of the 10th or 11th" else "") + ". Connection to the 10th or 11th supports success.", 2, T, src)
            out += Finding("jk-lord-mind", "Udhayam lord ${ul.english} in house $lordHouse from Udhayam",
                "The house of the Udhayam lord shows what is on the querent's mind: ${Knowledge.HOUSE_MEANINGS.getOrNull(lordHouse - 1) ?: ""}.", 0, T, src)
            val inner = c.planets.filter { it.planet in Planet.NINE && it.sign == ud }.map { it.planet.english }
            val outer = jk.jamaGrahas.filter { it.sign == ud }.map { if (it.planet == Planet.RAHU) "Snake" else it.planet.english }
            if (inner.isNotEmpty() || outer.isNotEmpty()) out += Finding("jk-in-udhayam", "In the Udhayam: " + (inner + outer.map { "$it (jama)" }).joinToString(),
                "Planets in the Udhayam colour the answer directly: benefics help, malefics obstruct.", 0, T, src)
        }
        // Prasna Marga Chatra / Vithi.
        val ch = t.chatra
        if (ch.chatra != null) {
            val inCh = c.planets.filter { it.planet in Planet.NINE && it.sign == ch.chatra }.map { it.planet.english }
            out += Finding("pm-chatra", "Chatra rasi ${ch.chatra.english} (Vithi ${ch.vithi.english})",
                "As far as the Udaya lagna is from the Arudha, so far is the Chatra from the Vithi rasi of the Sun. " +
                    (if (inCh.isEmpty()) "No planet occupies the Chatra." else "In the Chatra: ${inCh.joinToString()}.") +
                    " Prasna Marga reads Udaya, Arudha and Chatra together; malefics in the Chatra spoil the matter.",
                0, SystemTag.KERALA, listOf(cite("PM", "Part I, Ch. 9, st. 34, p.120")))
        }
        // Pancha Pakshi (information only).
        t.panchaPakshi?.let { pp ->
            out += Finding("pp-now", "Pancha Pakshi: ${if (pp.isDay) "day" else "night"} yama ${pp.yama}, part ${pp.subPeriod}",
                if (pp.birds.isEmpty()) pp.note else pp.birds.joinToString("; ") { "${it.bird.english} ${it.main.english.lowercase()} (sub: ${it.sub.english.lowercase()})" } +
                    ". Act when your own bird is ruling or eating.", 0, T, listOf(cite("PPK")))
        }
        return out
    }

    /** Prasna Marga's sphuta checks for questions on illness (Part I, Ch. 6). Information-weighted; never a death verdict. */
    private fun pmHealth(c: PrasnaChart, benefic: (Planet) -> Boolean): List<Finding> {
        val out = mutableListOf<Finding>()
        val K = SystemTag.KERALA
        fun sp(n: String) = c.specialPoints.firstOrNull { it.name == n }?.longitude
        val tri = sp("Trisphuta") ?: return out
        val triSign = Sign.of(tri)
        val triNav = vargaSign(tri, Varga.D9)
        when (triSign) {
            Sign.CANCER, Sign.SCORPIO, Sign.PISCES -> out += Finding("pm-trisphuta-watery", "Trisphuta in ${triSign.english}",
                "Trisphuta (Lagna + Moon + Gulika) at ${triSign.english} ${dms(tri)}. Prasna Marga says Trisphuta in Cancer, Scorpio or Pisces brings intense trouble (worst in Pisces, least in Cancer); the illness needs serious care.",
                -2, K, listOf(cite("PM", "Part I, Ch. 6, st. 28-29, p.89")))
            else -> Unit
        }
        if (triNav in listOf(Sign.ARIES, Sign.LEO, Sign.SAGITTARIUS)) out += Finding("pm-trisphuta-nav", "Trisphuta navamsa in ${triNav.english}",
            "Trisphuta falls in the ${triNav.english} navamsa. Prasna Marga reads a Trisphuta in the Aries, Leo or Sagittarius navamsa as long life.",
            2, K, listOf(cite("PM", "Part I, Ch. 6, st. 32-33, p.90")))
        val inTri = c.planets.filter { it.planet in Planet.NINE && it.sign == triSign }
        val mal = inTri.filter { !benefic(it.planet) }
        if (mal.isNotEmpty() || Sign.of(c.gulika) == triSign) out += Finding("pm-trisphuta-malefic", "Malefics in the Trisphuta sign",
            (mal.map { it.planet.english } + (if (Sign.of(c.gulika) == triSign) listOf("Gulika") else emptyList())).joinToString() +
                " in ${triSign.english}, the Trisphuta sign: Prasna Marga reads this as evil for the patient.", -1, K, listOf(cite("PM", "Part I, Ch. 6, st. 34, p.90")))
        else if (inTri.isNotEmpty()) out += Finding("pm-trisphuta-benefic", "Benefics in the Trisphuta sign",
            inTri.joinToString { it.planet.english } + " in ${triSign.english}: benefics with Trisphuta give health and long life.", 1, K, listOf(cite("PM", "Part I, Ch. 6, st. 34, p.90")))
        val pr = sp("Pranasphuta"); val de = sp("Dehasphuta"); val mr = sp("Mrityusphuta")
        if (pr != null && de != null && mr != null) {
            val ps = Sign.of(pr); val ds = Sign.of(de); val ms = Sign.of(mr)
            val pdTogether = ps == ds || houseFrom(ps, ds) == 7
            val (w, text) = when {
                pdTogether && ms != ps && ms != ds -> 2 to "Prana (${ps.english}) and Deha (${ds.english}) are together or opposite, free of Mrityu (${ms.english}): long life."
                ms == ds && ms != ps -> -1 to "Deha (${ds.english}) is joined by Mrityu: a long illness."
                ms == ps -> -2 to "Prana (${ps.english}) is joined by Mrityu: fits or loss of consciousness are possible."
                else -> 0 to "Prana ${ps.english}, Deha ${ds.english}, Mrityu ${ms.english}: no decisive combination."
            }
            out += Finding("pm-prana-deha-mrityu", "Prana, Deha and Mrityu sphutas", text, w, K, listOf(cite("PM", "Part I, Ch. 6, st. 44-46, p.92")))
        }
        return out
    }

    private enum class Sutra(val label: String, val w: Int) { JEEVA("Jeeva", 1), ROGA("Roga", 0), MRITYU("Mrityu", -1) }

    /** Modality pair rule shared by the Samanya and Amsaka sutras (PM Part I, Ch. 6, st. 5-9). */
    private fun modalitySutra(a: Sign, b: Sign): Sutra {
        val set = setOf(a.modality, b.modality)
        return when {
            a.modality == b.modality -> when (a.modality) { Modality.MOVABLE -> Sutra.JEEVA; Modality.DUAL -> Sutra.ROGA; Modality.FIXED -> Sutra.MRITYU }
            set == setOf(Modality.FIXED, Modality.DUAL) -> Sutra.JEEVA
            set == setOf(Modality.MOVABLE, Modality.FIXED) -> Sutra.ROGA
            else -> Sutra.MRITYU // dual with movable
        }
    }

    /** Solar signs Leo to Capricorn, lunar signs Aquarius to Cancer. */
    private fun isSolar(s: Sign) = s.ordinal in Sign.LEO.ordinal..Sign.CAPRICORN.ordinal

    /** Prasna Marga's Five Sutras (four computable without the querent's birth star). */
    private fun sutras(c: PrasnaChart): List<Finding> {
        val ar = c.arudha ?: return emptyList()
        val lg = c.lagnaSign
        val lgNav = vargaSign(c.lagna, Varga.D9)
        val samanya = modalitySutra(ar, lg)
        val amsaka = modalitySutra(ar, lgNav)
        val la = ar.lord; val ll = lg.lord
        val r1 = Knowledge.relation(la, ll); val r2 = Knowledge.relation(ll, la)
        val adhipati = when {
            la == ll || (r1 == Relation.FRIEND && r2 == Relation.FRIEND) -> Sutra.JEEVA
            r1 == Relation.ENEMY || r2 == Relation.ENEMY -> Sutra.MRITYU
            else -> Sutra.ROGA
        }
        val tenth = ar.plus(9)
        val maha = when {
            !isSolar(ar) && !isSolar(tenth) -> Sutra.JEEVA
            isSolar(ar) && isSolar(tenth) -> Sutra.MRITYU
            else -> Sutra.ROGA
        }
        val all = listOf(samanya, amsaka, adhipati, maha)
        val w = all.sumOf { it.w }.coerceIn(-2, 2)
        val meaning = mapOf(
            Sutra.JEEVA to "long life, recovery, success, wealth",
            Sutra.ROGA to "illness, money loss, worry",
            Sutra.MRITYU to "fear, failure, a worsening illness or trouble to a relative",
        )
        val detail = "Samanya (Arudha ${ar.english} with Lagna ${lg.english}, by movable/fixed/dual): ${samanya.label} (past). " +
            "Amsaka (Arudha with the Lagna navamsa ${lgNav.english}): ${amsaka.label} (future). " +
            "Adhipati (lords ${la.english} and ${ll.english}): ${adhipati.label} (present). " +
            "Maha (Arudha and the 10th from it, ${tenth.english}; solar signs Leo to Capricorn, lunar Aquarius to Cancer): ${maha.label} (future). " +
            "The Nakshatra Sutra needs the querent's birth star: pick a birth profile to add it. " +
            all.distinct().joinToString(" ") { "${it.label} shows ${meaning[it]}." }
        return listOf(Finding("pm-sutras", "Five Sutras: " + all.joinToString(", ") { it.label }, detail, w, SystemTag.KERALA,
            listOf(cite("PM", "Part I, Ch. 6, st. 1-18, p.86-87"), cite("PM", "Part I, Ch. 6, st. 23-24, p.88"))))
    }

    private fun ordSuffix(n: Int) = when (n) { 1 -> "st"; 2 -> "nd"; 3 -> "rd"; else -> "th" }

    private fun strength(id: String, title: String, p: PlanetInfo, role: String): Finding {
        var w = 0
        val bits = mutableListOf<String>()
        bits += "${p.planet.english} is in ${p.sign.english} ${p.degreeText}, house ${p.house}, ${p.dignity.lowercase()}"
        when {
            p.dignityScore >= 3 -> { w += 2 }
            p.dignityScore == 1 -> { w += 1 }
            p.dignityScore <= -4 -> { w -= 2 }
            p.dignityScore < 0 -> { w -= 1 }
        }
        if (p.combust) { w -= 2; bits += "combust (too close to the Sun)" }
        if (p.retrograde) bits += "retrograde (delays, reconsideration)"
        if (p.house in DUSTHANA) { w -= 1; bits += "in a dusthana" }
        if (p.house in KENDRA || p.house in listOf(5, 9)) { w += 1; bits += "in a kendra/trikona" }
        return Finding(id, title, bits.joinToString("; ") + ". This shows $role.", w.coerceIn(-3, 3), SystemTag.CLASSICAL, listOf(cite("PT"), cite("BPHS", "Chapter 3"), cite("SS", "Chapter 9")))
    }

    private fun kpFindings(c: PrasnaChart, cat: Category): List<Finding> = KpRules.findings(c, cat)

    private fun label(score: Int) = when {
        score >= 6 -> "Strongly favourable"
        score >= 2 -> "Favourable"
        score >= -1 -> "Mixed / uncertain"
        score >= -5 -> "Unfavourable"
        else -> "Strongly unfavourable"
    }

    private fun summary(score: Int, cat: Category) = when {
        score >= 6 -> "The classical indications strongly support a positive outcome for this ${cat.label.lowercase()} question."
        score >= 2 -> "More indications support the matter than oppose it."
        score >= -1 -> "The indications are balanced; the outcome depends on effort and timing."
        else -> "More indications point to obstacles, delay or denial."
    }

    @Suppress("unused")
    private fun near(a: Double, b: Double) = abs(angDiff(a, b)) < 1.0
}

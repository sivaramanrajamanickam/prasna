package app.prasna.core

import kotlinx.serialization.Serializable

/** A saved person: name and birth data, kept on the phone so the same person can be read again. */
@Serializable
data class BirthProfile(
    val id: String,
    val name: String,
    val birthMillis: Long,
    val place: Place,
    /** "M", "F" or "" when not given. Needed only for marriage matching direction. */
    val gender: String = "",
    val note: String = "",
)

/** The parts of a birth chart the Prasna rules use. */
@Serializable
data class NatalInfo(
    val name: String,
    val gender: String,
    val moonSign: Sign,
    val moonNakshatra: Int,
    val lagnaSign: Sign,
    val waxing: Boolean = true,
    val av: AshtakavargaChart? = null,
    val birthMillis: Long = 0L,
    /** Sidereal Moon longitude at birth (for Vimshottari dasa); NaN when unknown. */
    val moonLon: Double = Double.NaN,
    /** House (from the birth Lagna) of each planet at birth. */
    val houses: Map<Planet, Int> = emptyMap(),
) {
    val starName get() = Nakshatras.NAMES[moonNakshatra]

    companion object {
        fun of(p: BirthProfile, calc: CalcSettings): NatalInfo {
            val c = ChartBuilder.build(p.birthMillis, p.place, calc)
            val m = c.p(Planet.MOON)
            return NatalInfo(p.name, p.gender, m.sign, m.nakshatra, c.lagnaSign, c.panchanga.moonWaxing, Ashtakavarga.of(c),
                p.birthMillis, m.longitude, c.planets.filter { it.planet in Planet.NINE }.associate { it.planet to it.house })
        }
    }
}

enum class Breath(val label: String) { LEFT("Left nostril"), RIGHT("Right nostril"), BOTH("Both") }

/** Everything about the query beyond the chart: who asks, about whom, omens and breath. */
@Serializable
data class QueryContext(
    val querent: NatalInfo? = null,
    val partner: NatalInfo? = null,
    val omens: List<String> = emptyList(),
    val breath: Breath? = null,
)

/** An omen or gesture the user can tick; [cats] empty = shown for every question. */
data class Omen(val id: String, val group: String, val label: String, val weight: Int, val meaning: String, val cats: Set<Category>, val citation: Citation)

object Omens {
    private fun pm1(id: String, ch: Int, st: String, p: Int) = Citation("PM", "$id, Part I, Ch. $ch, st. $st, p.$p", Precision.VERSE)
    private fun pm2(id: String, ch: Int, st: String, p: Int) = Citation("PM", "$id, Part II, Ch. $ch, st. $st, p.$p", Precision.VERSE)
    private val ALL_C = emptySet<Category>()
    private val MONEYISH = setOf(Category.BUSINESS, Category.MONEY, Category.JOB, Category.CAREER, Category.LOAN, Category.PROPERTY)

    val ALL: List<Omen> = listOf(
        // Place and moment.
        Omen("place-good", "Place and moment", "Asked in a clean, pleasant place (flowers, fruit trees, a happy home)", 1, "the wish will be fulfilled", ALL_C, pm1("PM1-2-0011", 2, "22-25", 39)),
        Omen("place-bad", "Place and moment", "Asked in a gloomy place (cremation ground, deserted or sick house, dead trees)", -1, "the wish will fail", ALL_C, pm1("PM1-2-0012", 2, "26-27", 39)),
        Omen("topic-heard", "Place and moment", "Someone mentioned the topic, or something linked to it was seen, as you asked", 1, "the wish will succeed", ALL_C, pm1("PM1-2-0008", 2, "14-15", 35)),
        Omen("lamp-first", "Place and moment", "A lighted lamp was the first thing brought", 1, "welfare and divine blessing", ALL_C, pm1("PM1-4-0062", 4, "4", 64)),
        Omen("ash-first", "Place and moment", "Sacred ash was the first thing brought", -1, "evil", ALL_C, pm1("PM1-4-0062", 4, "4", 64)),
        Omen("lamp-bright", "Place and moment", "Lamp flame bright, steady, golden, burning straight", 1, "prosperity and success", ALL_C, pm1("PM1-4-0063", 4, "6-7", 64)),
        Omen("lamp-bad", "Place and moment", "Lamp flame dim, sparking, flickering without wind, or went out", -1, "evil", ALL_C, pm1("PM1-4-0063", 4, "6-7", 64)),
        Omen("sounds-bad", "Place and moment", "Cries of grief, a pot falling, a lizard's cry on the left, sneezing", -1, "an evil omen for the matter", ALL_C, pm1("PM1-2-0053", 2, "151-156", 56)),
        Omen("gold-fruit", "Place and moment", "Gold or fruit seen", 1, "financial gain", MONEYISH, pm1("PM1-2-0049", 2, "143", 56)),
        // The person asking.
        Omen("touch-chest", "The person asking", "Touched the chest or an auspicious object while asking", 1, "a good result", ALL_C, pm1("PM1-2-0028", 2, "65", 44)),
        Omen("touch-bad", "The person asking", "Touched navel, nose, mouth, hair, nails, teeth, neck, stomach, palm or soles", -1, "evil", ALL_C, pm1("PM1-2-0029", 2, "66-67", 45)),
        Omen("mood-good", "The person asking", "Cheerful, calm and modest, steady posture, pleasant clear words", 1, "success", ALL_C, pm1("PM1-2-0045", 2, "125-131", 54)),
        Omen("mood-bad", "The person asking", "Angry, weeping or worried, wringing hands, forgot the question, harsh words", -1, "failure", ALL_C, pm1("PM1-2-0043", 2, "120-124", 53)),
        // Marriage.
        Omen("m-touch-good", "Marriage", "While asking, touched arm, chest or head", 1, "the marriage happens", setOf(Category.MARRIAGE, Category.LOVE), pm2("PM2-17-0005", 17, "16", 9)),
        Omen("m-touch-feet", "Marriage", "Touched feet or knees", -1, "the marriage is delayed", setOf(Category.MARRIAGE, Category.LOVE), pm2("PM2-17-0005", 17, "16", 9)),
        Omen("m-touch-back", "Marriage", "Touched left arm, back or hind waist", -2, "the marriage does not happen", setOf(Category.MARRIAGE, Category.LOVE), pm2("PM2-17-0005", 17, "16", 9)),
        Omen("m-new-clothes", "Marriage", "New clothes seen", 1, "a happy marriage", setOf(Category.MARRIAGE, Category.LOVE), pm1("PM1-2-0046", 2, "134-135", 55)),
        Omen("m-early", "Marriage", "A married couple, mating animals, a mirror or silver, a singer, sandal paste seen", 1, "an early marriage", setOf(Category.MARRIAGE, Category.LOVE), pm2("PM2-17-0010", 17, "23-26", 14)),
        Omen("m-parting", "Marriage", "Two people parting, clasped hands separating, quarrel words, a corpse", -2, "the marriage breaks", setOf(Category.MARRIAGE, Category.LOVE), pm2("PM2-17-0009", 17, "20-22", 14)),
        // Children.
        Omen("c-good", "Children", "A book or pen, small bell, children's ornaments, a pregnant woman or smiling children seen", 1, "children will come", setOf(Category.CHILDREN), pm1("PM1-2-0047", 2, "136-138", 55)),
        Omen("c-preg", "Children", "Thunder, birds pecking each other, or touched legs, hands or nose", 1, "a sign of pregnancy", setOf(Category.CHILDREN), pm2("PM2-18-0046", 18, "76-77", 57)),
        Omen("c-bad", "Children", "Someone cleaning himself or going away, or a bright fire nearby", -2, "risk of miscarriage", setOf(Category.CHILDREN), pm1("PM1-2-0047", 2, "136-138", 55)),
        // Health.
        Omen("h-cure", "Illness", "A living being, or someone on a horse or elephant, seen", 2, "a quick cure", setOf(Category.HEALTH), pm1("PM1-2-0050", 2, "144-147", 56)),
        Omen("h-bad", "Illness", "Funeral flowers, sesame, embers, unwashed clothes or curd seen", -2, "grave danger to the patient", setOf(Category.HEALTH), pm1("PM1-2-0050", 2, "144-147", 56)),
        Omen("h-steady", "Illness", "After asking, the querent stood still and steady", 1, "the patient will not die", setOf(Category.HEALTH), pm1("PM1-2-0022", 2, "49", 43)),
        Omen("h-house-good", "Illness", "Entering the patient's house: chanting, cows lowing, a fragrant breeze", 1, "recovery", setOf(Category.HEALTH), pm1("PM1-3-0061", 3, "31-37", 62)),
        Omen("h-house-bad", "Illness", "Entering: someone leaving by the same gate, something falling or breaking", -2, "the illness is grave", setOf(Category.HEALTH), pm1("PM1-3-0061", 3, "31-37", 62)),
        // Disputes.
        Omen("l-win", "Dispute", "Someone on his right leg, brandishing weapons, a bright fire, a calm dignified person", 1, "victory", setOf(Category.LITIGATION), pm1("PM1-2-0048", 2, "139-142", 55)),
        Omen("l-lose", "Dispute", "Someone on his left leg, weeping, faltering, dirty, or sheathing a sword", -1, "defeat", setOf(Category.LITIGATION), pm1("PM1-2-0048", 2, "139-142", 55)),
        Omen("l-peace", "Dispute", "Two people with clasped hands, or a stranger walking towards you", 1, "the dispute ends in compromise", setOf(Category.LITIGATION, Category.BUSINESS), pm1("PM1-2-0052", 2, "150", 56)),
        // Travel.
        Omen("t-soon", "Travel", "The person got up or walked off at once after asking", 1, "the trip happens soon", setOf(Category.TRAVEL), pm1("PM1-2-0051", 2, "148-149", 56)),
        Omen("t-sat", "Travel", "The person sat or lay down after asking", -1, "obstacles to the trip", setOf(Category.TRAVEL), pm1("PM1-2-0051", 2, "148-149", 56)),
        Omen("t-one-leg", "Travel", "The person stood on one leg", -1, "the trip is delayed", setOf(Category.TRAVEL), pm1("PM1-2-0051", 2, "148-149", 56)),
    )

    fun forCategory(cat: Category) = ALL.filter { it.cats.isEmpty() || cat in it.cats }
    fun byId(id: String) = ALL.firstOrNull { it.id == id }
}

/** Rules that need the querent's (or partner's) birth data, the omens or the breath. */
object ContextRules {
    private val K = SystemTag.KERALA
    private fun pm1(id: String, ch: Int, st: String, p: Int) = Citation("PM", "$id, Part I, Ch. $ch, st. $st, p.$p", Precision.VERSE)
    private fun pm2(id: String, ch: Int, st: String, p: Int) = Citation("PM", "$id, Part II, Ch. $ch, st. $st, p.$p", Precision.VERSE)

    /** Tara: the star counted from [from] to [to] (1-27) folded into 1-9. */
    fun count(from: Int, to: Int) = Math.floorMod(to - from, 27) + 1
    fun tara(from: Int, to: Int) = (count(from, to) - 1) % 9 + 1

    fun findings(c: PrasnaChart, cat: Category, ctx: QueryContext): List<Finding> {
        val out = mutableListOf<Finding>()
        val q = ctx.querent
        if (q != null) out += querent(c, cat, q)
        if (cat == Category.MARRIAGE || cat == Category.LOVE) {
            val a = q; val b = ctx.partner
            if (a != null && b != null) out += matching(a, b)
        }
        // Omens.
        ctx.omens.mapNotNull { Omens.byId(it) }.forEach { o ->
            out += Finding("omen-${o.id}", "Omen: ${o.label}", "Prasna Marga reads this as ${o.meaning}.", o.weight, K, listOf(o.citation))
        }
        // Astrologer's breath (PM Part I, Ch. 2, st. 29-31).
        ctx.breath?.let { br ->
            val wd = c.panchanga.weekdayLord
            val leftDays = setOf(Planet.MOON, Planet.MERCURY, Planet.JUPITER, Planet.VENUS)
            if (br == Breath.BOTH) {
                if (cat == Category.CHILDREN) out += Finding("breath-both", "Breath in both nostrils", "Asked while the breath flows through both nostrils: twins are indicated.", 0, K, listOf(pm1("PM1-2-0025", 2, "57-58", 44)))
            } else {
                val good = (br == Breath.LEFT && wd in leftDays) || (br == Breath.RIGHT && wd !in leftDays)
                val effect = mapOf(Planet.SUN to "body pain", Planet.MOON to "a quarrel", Planet.MARS to "danger to self or relatives", Planet.MERCURY to "distant travel",
                    Planet.JUPITER to "calamity", Planet.VENUS to "failure", Planet.SATURN to "money loss or land disputes")
                out += Finding("breath", "Astrologer's breath: ${br.label.lowercase()} on ${c.panchanga.weekdayName}",
                    if (good) "Left breath on Monday, Wednesday, Thursday or Friday, or right breath on Sunday, Tuesday or Saturday, is favourable."
                    else "This breath is adverse for the weekday; on ${c.panchanga.weekdayName} it warns of ${effect[wd]}.",
                    if (good) 1 else -1, K, listOf(pm1("PM1-2-0013", 2, "29", 40), pm1("PM1-2-0014", 2, "31", 40)))
            }
        }
        return out
    }

    private fun querent(c: PrasnaChart, cat: Category, q: NatalInfo): List<Finding> {
        val out = mutableListOf<Finding>()
        val who = q.name
        // Moment against the birth star (PM Part I, Ch. 2, st. 16-20).
        val bad = mutableListOf<String>()
        val moonStar = c.p(Planet.MOON).nakshatra
        val t = tara(q.moonNakshatra, moonStar)
        if (t in listOf(3, 5, 7)) bad += "the Moon is in ${Nakshatras.NAMES[moonStar]}, the ${t}${ord(t)} tara from $who's birth star ${q.starName}"
        if (houseFrom(q.lagnaSign, c.lagnaSign) == 8) bad += "the Prasna Lagna ${c.lagnaSign.english} is 8th from the birth Lagna"
        if (houseFrom(q.moonSign, c.p(Planet.MOON).sign) == 8) bad += "the Moon is 8th from the natal Moon"
        out += if (bad.isEmpty()) Finding("natal-moment", "Moment fits $who's birth star", "The query is not on the 3rd, 5th or 7th star from ${q.starName}, nor 8th from the birth Lagna or natal Moon.",
            1, K, listOf(pm1("PM1-2-0009", 2, "16-20", 35)))
        else Finding("natal-moment", "Unfavourable moment for $who", "The question is unfavourable because " + bad.joinToString("; ") + ".", -bad.size.coerceAtMost(2), K, listOf(pm1("PM1-2-0009", 2, "16-20", 35)))

        // Nakshatra Sutra (PM Part I, Ch. 6, st. 10-12).
        val n = count(c.lagnaNakshatra, q.moonNakshatra) % 3
        val (lab, w) = when (n) { 1 -> "Jeeva" to 1; 2 -> "Roga" to 0; else -> "Mrityu" to -1 }
        out += Finding("pm-sutra-nakshatra", "Nakshatra Sutra: $lab", "Counting from the Lagna's star ${Nakshatras.NAMES[c.lagnaNakshatra]} to $who's birth star ${q.starName} gives ${count(c.lagnaNakshatra, q.moonNakshatra)}; remainder by 3 is $n, which is $lab (the present).",
            w, K, listOf(pm1("PM1-6-0083", 6, "10-12", 86)))

        // Trisphuta against the birth star / sign, for illness.
        if (cat == Category.HEALTH) c.specialPoints.firstOrNull { it.name == "Trisphuta" }?.let { sp ->
            val ts = Sign.of(sp.longitude); val tn = vargaSign(sp.longitude, Varga.D9)
            if (ts == q.moonSign || tn == q.moonSign) out += Finding("pm-trisphuta-birth", "Trisphuta on $who's birth sign",
                "Trisphuta's sign or navamsa is the natal Moon sign ${q.moonSign.english}: Prasna Marga treats this as grave danger.", -2, K, listOf(pm1("PM1-6-0091", 6, "32-33", 90)))
            val tStar = (sp.longitude / Nakshatras.SPAN).toInt().coerceIn(0, 26)
            val tt = tara(q.moonNakshatra, tStar)
            if (tt in listOf(3, 5, 7)) out += Finding("pm-trisphuta-tara", "Trisphuta in the ${tt}${ord(tt)} tara from the birth star",
                "Trisphuta is in ${Nakshatras.NAMES[tStar]}, the ${tt}${ord(tt)} tara from ${q.starName}: adverse for the patient.", -1, K, listOf(pm1("PM1-6-0103", 6, "49-50", 93)))
        }

        // Transits from the natal Moon (PM Part II, Ch. 22, st. 34-44).
        val good = mapOf(
            Planet.SUN to setOf(3, 6, 10, 11), Planet.MOON to setOf(1, 3, 6, 7, 10, 11), Planet.MARS to setOf(3, 6, 11),
            Planet.MERCURY to setOf(2, 4, 6, 8, 10, 11), Planet.JUPITER to setOf(2, 5, 7, 9, 11), Planet.VENUS to (1..12).toSet() - setOf(6, 7, 10),
            Planet.SATURN to setOf(3, 6, 11),
        )
        val g = mutableListOf<String>(); val b = mutableListOf<String>()
        Planet.SEVEN.forEach { p ->
            val h = houseFrom(q.moonSign, c.p(p).sign)
            (if (h in good[p]!!) g else b) += "${p.english} ${h}${ord(h)}"
        }
        val weightT = when { g.size - b.size >= 3 -> 1; b.size - g.size >= 3 -> -1; else -> 0 }
        out += Finding("natal-transits", "Transits from $who's Moon (${q.moonSign.english}): ${g.size} good, ${b.size} difficult",
            "Good: ${g.joinToString().ifEmpty { "none" }}. Difficult: ${b.joinToString().ifEmpty { "none" }}. (Vedha obstruction is not applied.)",
            weightT, K, listOf(pm2("PM2-22-0122", 22, "34-44", 186)))
        // Transits through the natal Ashtakavarga (PM Part II, Ch. 32, st. 15-22 and 27-55).
        q.av?.let { av ->
            val lines = mutableListOf<String>()
            var w = 0
            val kl = c.signOfHouse(cat.karya.first()).lord
            for (p in listOf(Planet.MOON, kl, Planet.JUPITER, Planet.SATURN).distinct()) {
                val pi = c.p(p)
                val b = av.bindus(p, pi.sign)
                val k = Ashtakavarga.KAKSHYA[Ashtakavarga.kakshyaIndex(pi.longitude)]
                val kOk = av.gave(p, pi.sign, k)
                val tone = when { b >= 8 -> "brilliant"; b >= 5 -> "good"; b == 4 -> "mixed"; b >= 1 -> "troublesome"; else -> "only evil" }
                lines += "${p.english} in ${pi.sign.english} has $b bindus in $who's own ${p.english} table ($tone); its kakshya lord ${Ashtakavarga.CONTRIBUTORS[k]} " + (if (kOk) "gave a bindu" else "gave none")
                if (p == Planet.MOON || p == kl) w += when { b >= 5 && kOk -> 1; b <= 3 -> -1; else -> 0 }
            }
            out += Finding("av-transits", "Ashtakavarga transits for $who", lines.joinToString("; ") + ". A transit is good with 5 or more bindus and a bindu in the kakshya being crossed.",
                w.coerceIn(-2, 2), K, listOf(pm2("PM2-32-0002", 32, "15-22", 388), pm2("PM2-32-0003", 32, "27-55", 394), cite("BPHS", "Ch. 66-67")))
        }
        return out
    }

    private val GANA_DEVA = setOf(26, 0, 16, 21, 14, 6, 4, 12, 7)
    private val GANA_MANUSHYA = setOf(1, 10, 19, 24, 5, 11, 20, 25, 3)
    private fun gana(s: Int) = when (s) { in GANA_DEVA -> "Deva"; in GANA_MANUSHYA -> "Manushya"; else -> "Rakshasa" }
    private val VEDHA = listOf(0 to 17, 1 to 16, 2 to 15, 3 to 14, 5 to 21, 6 to 20, 7 to 19, 8 to 18, 9 to 26, 10 to 25, 11 to 24, 12 to 23, 4 to 13, 4 to 22, 13 to 22)
    private fun element(s: Int) = when (s) { in 0..4 -> "earth"; in 5..10 -> "water"; in 11..15 -> "fire"; in 16..21 -> "air"; else -> "ether" }

    private fun web(id: String, what: String) = Citation(id, what, Precision.CHAPTER)

    /** Yoni animal and sex for each star from Ashwini (web table WYON; Prasna Marga's own list differs in places). */
    private val YONI = listOf(
        "Horse" to "M", "Elephant" to "M", "Sheep" to "F", "Serpent" to "M", "Serpent" to "F", "Dog" to "F", "Cat" to "F", "Sheep" to "M", "Cat" to "M",
        "Rat" to "M", "Rat" to "F", "Cow" to "M", "Buffalo" to "F", "Tiger" to "F", "Buffalo" to "M", "Tiger" to "M", "Hare" to "F", "Hare" to "M",
        "Dog" to "M", "Monkey" to "M", "Mongoose" to "M", "Monkey" to "F", "Lion" to "F", "Horse" to "F", "Lion" to "M", "Cow" to "F", "Elephant" to "F",
    )
    private val YONI_ENEMY = listOf(setOf("Horse", "Buffalo"), setOf("Elephant", "Lion"), setOf("Sheep", "Monkey"), setOf("Serpent", "Mongoose"), setOf("Dog", "Hare"), setOf("Cat", "Rat"), setOf("Cow", "Tiger"))

    /** Prasna Marga's Vasya table (girl's sign vasya to the man's). */
    private val VASYA = mapOf(
        Sign.ARIES to setOf(Sign.LEO, Sign.SCORPIO), Sign.TAURUS to setOf(Sign.CANCER, Sign.LIBRA), Sign.GEMINI to setOf(Sign.VIRGO),
        Sign.CANCER to setOf(Sign.SCORPIO, Sign.SAGITTARIUS), Sign.LEO to setOf(Sign.LIBRA), Sign.VIRGO to setOf(Sign.GEMINI, Sign.PISCES),
        Sign.LIBRA to setOf(Sign.VIRGO, Sign.CAPRICORN), Sign.SCORPIO to setOf(Sign.CANCER), Sign.SAGITTARIUS to setOf(Sign.PISCES),
        Sign.CAPRICORN to setOf(Sign.ARIES, Sign.AQUARIUS), Sign.AQUARIUS to setOf(Sign.CAPRICORN), Sign.PISCES to setOf(Sign.CAPRICORN),
    )

    private fun gotra(s: Int): String {
        // 28-star scheme with Abhijit between Uttarashadha and Shravana.
        val idx28 = if (s <= 20) s else s + 1
        return listOf("Marichi", "Vasishta", "Angiras", "Atri", "Pulastya", "Pulaha", "Kratu (Gutha)")[idx28 / 4]
    }
    private fun bird(s: Int, waxing: Boolean): Bird {
        val g = when (s) { in 0..4 -> 0; in 5..10 -> 1; in 11..15 -> 2; in 16..20 -> 3; else -> 4 }
        val shukla = listOf(Bird.VULTURE, Bird.OWL, Bird.CROW, Bird.COCK, Bird.PEACOCK)
        val krishna = listOf(Bird.PEACOCK, Bird.COCK, Bird.CROW, Bird.OWL, Bird.VULTURE)
        return (if (waxing) shukla else krishna)[g]
    }
    private fun varna(s: Sign): Pair<Int, String> = when (s) {
        Sign.CANCER, Sign.SCORPIO, Sign.PISCES -> 4 to "Brahmin"
        Sign.ARIES, Sign.LEO, Sign.SAGITTARIUS -> 3 to "Kshatriya"
        Sign.TAURUS, Sign.VIRGO, Sign.CAPRICORN -> 2 to "Vaishya"
        else -> 1 to "Shudra"
    }

    /** The five Rajju groups (web references WRAJ / WPOR). */
    private val RAJJU = listOf(
        Triple("Siro (head)", setOf(4, 13, 22), "danger to the husband"),
        Triple("Kantha (neck)", setOf(3, 5, 12, 14, 21, 23), "danger to the wife"),
        Triple("Nabhi (navel)", setOf(2, 6, 11, 15, 20, 24), "loss of children"),
        Triple("Kati / Ooru (waist)", setOf(1, 7, 10, 16, 19, 25), "loss of property"),
        Triple("Pada (feet)", setOf(0, 8, 9, 17, 18, 26), "wandering, living abroad"),
    )
    private fun rajju(s: Int) = RAJJU.first { s in it.second }

    /** Marriage agreement from the two birth stars and Moon signs (PM Part II, Ch. 21, plus web tables where the text is unclear). */
    private fun matching(a: NatalInfo, b: NatalInfo): List<Finding> {
        val out = mutableListOf<Finding>()
        val (girl, boy) = when {
            a.gender == "F" || b.gender == "M" -> a to b
            a.gender == "M" || b.gender == "F" -> b to a
            else -> null to null
        }
        val sa = a.moonNakshatra; val sb = b.moonNakshatra
        val tally = mutableListOf<Pair<String, Boolean?>>() // porutham name to agrees (null = not judged)
        fun add(id: String, name: String, agree: Boolean?, title: String, detail: String, w: Int, cites: List<Citation>) {
            tally += name to agree
            out += Finding(id, "$name: " + when (agree) { true -> "agrees"; false -> "does not agree"; null -> "not judged" } + " ($title)", detail, w, K, cites)
        }
        // Vedha (overrides everything).
        val vedha = VEDHA.any { (x, y) -> (x == sa && y == sb) || (x == sb && y == sa) }
        add("match-vedha", "Vedha", !vedha, "${a.starName} and ${b.starName}",
            if (vedha) "A vedha pair: Prasna Marga says avoid the match; vedha overrides other agreements." else "Not a vedha pair.",
            if (vedha) -3 else 1, listOf(pm2("PM2-21-0109", 21, "43-46", 168), web("WPOR", "Vedhai pairs")))
        // Rajju.
        val ra = rajju(sa); val rb = rajju(sb)
        add("match-rajju", "Rajju", ra != rb, "${ra.first} and ${rb.first}",
            if (ra == rb) "Both stars are in ${ra.first} rajju: do not marry; the danger is ${ra.third}." else "The stars are in different rajjus, which is required.",
            if (ra == rb) -3 else 1, listOf(pm2("PM2-21-0110", 21, "47-50", 169), web("WRAJ", "Rajju groups"), web("WPOR", "Rajju")))
        // Gana.
        val ga = gana(sa); val gb = gana(sb)
        val (ganaW, ganaT) = when {
            ga == gb -> 1 to "same gana: best"
            setOf(ga, gb) == setOf("Deva", "Rakshasa") -> -2 to "Deva with Rakshasa: quarrels"
            girl != null && boy != null -> when (gana(boy.moonNakshatra) to gana(girl.moonNakshatra)) {
                "Deva" to "Manushya" -> 0 to "boy Deva, girl Manushya: fair"
                "Rakshasa" to "Manushya" -> 0 to "boy Rakshasa, girl Manushya: ordinary"
                "Manushya" to "Deva" -> -1 to "boy Manushya, girl Deva: bad"
                "Manushya" to "Rakshasa" -> -2 to "boy Manushya, girl Rakshasa: reject unless other factors agree"
                else -> 0 to "mixed"
            }
            else -> 0 to "different ganas (set each person's sex to judge the direction)"
        }
        add("match-gana", "Gana", if (ganaW > 0) true else if (ganaW < 0) false else null, "${a.name} $ga, ${b.name} $gb", ganaT.replaceFirstChar { it.uppercase() } + ".", ganaW, listOf(pm2("PM2-21-0106", 21, "32-34", 163)))
        // Yoni.
        val ya = YONI[sa]; val yb = YONI[sb]
        val yEnemy = YONI_ENEMY.any { it == setOf(ya.first, yb.first) }
        add("match-yoni", "Yoni", !yEnemy, "${ya.first} and ${yb.first}",
            when { ya.first == yb.first -> "The same animal: harmony."; yEnemy -> "Enemy animals: quarrels and separation."; else -> "Not enemies: acceptable." },
            when { ya.first == yb.first -> 1; yEnemy -> -2; else -> 0 }, listOf(pm2("PM2-21-0107", 21, "38-42", 166), web("WYON", "Yoni table")))
        // Element (Bhuta).
        val ea = element(sa); val eb = element(sb)
        val bw = when { ea == eb -> 1; setOf(ea, eb) == setOf("air", "fire") -> 1; setOf(ea, eb) == setOf("fire", "water") -> -1; else -> 0 }
        add("match-bhuta", "Bhuta", if (bw > 0) true else if (bw < 0) false else null, "$ea and $eb", when (bw) { 1 -> "A good combination."; -1 -> "Fire with water: not good."; else -> "Neutral." }, bw, listOf(pm2("PM2-21-0110", 21, "47-50", 169)))
        // Rasi adhipathi (Moon-sign lords).
        val la = a.moonSign.lord; val lb = b.moonSign.lord
        val rel = if (la == lb) Relation.FRIEND else if (Knowledge.relation(la, lb) == Relation.ENEMY || Knowledge.relation(lb, la) == Relation.ENEMY) Relation.ENEMY
            else if (Knowledge.relation(la, lb) == Relation.FRIEND && Knowledge.relation(lb, la) == Relation.FRIEND) Relation.FRIEND else Relation.NEUTRAL
        add("match-lords", "Rasi lords", when (rel) { Relation.FRIEND -> true; Relation.ENEMY -> false; else -> null }, "${la.english} and ${lb.english}",
            when (rel) { Relation.FRIEND -> "The Moon-sign lords are the same or friends: acceptable."; Relation.ENEMY -> "The Moon-sign lords are enemies."; else -> "The lords are neutral." },
            when (rel) { Relation.FRIEND -> 1; Relation.ENEMY -> -1; else -> 0 }, listOf(pm2("PM2-21-0103", 21, "17-20", 157)))
        if (sa == sb) out += Finding("match-same-star", "Same birth star", "Both are born in ${a.starName}: the text says avoid (with stated exceptions).", -1, K, listOf(pm2("PM2-21-0102", 21, "4-16", 153)))

        if (girl != null && boy != null) {
            // Rasi agreement: boy's Moon sign from the girl's.
            val h = houseFrom(girl.moonSign, boy.moonSign)
            val lordsOk = rel == Relation.FRIEND
            val (rw, rt) = when (h) {
                1 -> 1 to "same Moon sign (different stars is good)"
                7 -> 2 to "7th: very good"
                2 -> -1 to "2nd: loss of money"
                3 -> -1 to "3rd: sorrow"
                4 -> -1 to "4th: quarrels"
                5 -> -1 to "5th: loss of children"
                6, 8 -> (if (lordsOk) 0 else -2) to "${h}${ord(h)}: disease or separation" + if (lordsOk) ", but acceptable as the sign lords are the same or friends" else ""
                12 -> -1 to "12th: poverty"
                else -> 1 to "${h}${ord(h)}: no fault"
            }
            add("match-rasi", "Rasi", rw > 0 || (rw == 0 && lordsOk), "${boy.name}'s Moon ${h}${ord(h)} from ${girl.name}'s", rt.replaceFirstChar { it.uppercase() } + ".", rw, listOf(pm2("PM2-21-0102", 21, "4-16", 153)))
            // Vasya: girl's sign vasya to the man's.
            val vas = girl.moonSign in VASYA[boy.moonSign].orEmpty() || boy.moonSign in VASYA[girl.moonSign].orEmpty()
            add("match-vasya", "Vasya", vas, "${girl.moonSign.english} and ${boy.moonSign.english}",
                if (vas) "One Moon sign is vasya (attracted) to the other: a loving union." else "Neither sign is vasya to the other.", if (vas) 1 else 0,
                listOf(pm2("PM2-21-0103", 21, "17-20", 157)))
            // Dina, Mahendra, Stree Deergha: boy's star counted from the girl's.
            val n = count(girl.moonNakshatra, boy.moonNakshatra)
            val tr = (n - 1) % 9 + 1
            val dinaOk = tr !in listOf(3, 5, 7)
            add("match-dina", "Dina", dinaOk, "star $n from the girl's",
                if (dinaOk) "${boy.starName} is star $n from ${girl.starName} (tara $tr): agrees." else "${boy.starName} is the ${tr}${ord(tr)} tara from ${girl.starName}: Prasna Marga says avoid the 3rd, 5th and 7th.",
                if (dinaOk) 1 else -1, listOf(pm2("PM2-21-0104", 21, "21-26", 160)))
            val mah = n in listOf(4, 7, 10, 13, 16, 19, 22, 25)
            add("match-mahendra", "Mahendra", mah, "count $n", if (mah) "Count $n is Mahendra: wealth and children." else "Count $n is not a Mahendra count (4, 7, 10 ... 25).",
                if (mah) 1 else 0, listOf(pm2("PM2-21-0104", 21, "21-26", 160), web("WPOR", "Mahendram counts")))
            val sd = n > 15
            add("match-streedeergha", "Stree Deergha", sd, "count $n", if (sd) "More than 15 stars from the girl to the boy: very good, long life for the husband." else "Within 15 stars: no Stree Deergha.",
                if (sd) 1 else 0, listOf(pm2("PM2-21-0104", 21, "21-26", 160)))
            // Star sex (PM2-21-0105).
            val gs = YONI[girl.moonNakshatra].second; val bs = YONI[boy.moonNakshatra].second
            val (sw, st) = when {
                gs == "F" && bs == "M" -> 1 to "girl's star female, boy's male: happy"
                gs == "F" && bs == "F" -> -1 to "both stars female: loss of wealth"
                gs == "M" && bs == "M" -> -2 to "both stars male: reject"
                else -> 0 to "girl's star male, boy's female: not stated in the text"
            }
            add("match-star-sex", "Star sex", if (sw > 0) true else if (sw < 0) false else null, "girl $gs, boy $bs", st.replaceFirstChar { it.uppercase() } + ".", sw,
                listOf(pm2("PM2-21-0105", 21, "27-31", 161), web("WYON", "Star sex from the yoni table")))
        } else out += Finding("match-sex-needed", "Set each person's sex for the full match",
            "Rasi, Vasya, Dina, Mahendra, Stree Deergha and star-sex are counted from the girl to the boy, so they need the sex in each profile.", 0, K, listOf(pm2("PM2-21-0104", 21, "21-26", 160)))

        // Ashtakavarga agreement (PM2-21-0111): each Moon sign in the other's Moon table.
        if (a.av != null && b.av != null) {
            val ab = b.av.bindus(Planet.MOON, a.moonSign); val ba = a.av.bindus(Planet.MOON, b.moonSign)
            val ok = ab >= 4 && ba >= 4
            add("match-av", "Ashtakavarga", if (ok) true else if (ab <= 3 && ba <= 3) false else null, "$ab and $ba bindus",
                "${a.name}'s Moon sign has $ab bindus in ${b.name}'s Moon Ashtakavarga, and ${b.name}'s has $ba in ${a.name}'s. Many bindus each way are good.",
                if (ok) 1 else if (ab <= 3 && ba <= 3) -1 else 0, listOf(pm2("PM2-21-0111", 21, "51-55", 171)))
        }
        // Gotra by star: same rishi group is to be avoided (PM2-21-0108; groups from WGOT).
        val goa = gotra(sa); val gob = gotra(sb)
        add("match-gotra", "Gotra (star)", goa != gob, "$goa and $gob", if (goa == gob) "Both stars belong to the $goa group: Prasna Marga calls the same gotra disastrous." else "Different rishi groups.",
            if (goa == gob) -2 else 0, listOf(pm2("PM2-21-0108", 21, "35-37", 165), web("WGOT", "Star gotras")))
        // Pakshi: same birth bird is auspicious.
        val pa = bird(sa, a.waxing); val pb = bird(sb, b.waxing)
        add("match-pakshi", "Pakshi", if (pa == pb) true else null, "${pa.english} and ${pb.english}", if (pa == pb) "The same birth bird: auspicious." else "Different birds: no special agreement.",
            if (pa == pb) 1 else 0, listOf(pm2("PM2-21-0108", 21, "35-37", 165), web("WPAK", "Birth birds")))
        if (girl != null && boy != null) {
            val vg = varna(girl.moonSign); val vb = varna(boy.moonSign)
            val ok = vb.first >= vg.first
            add("match-varna", "Varna", ok, "girl ${vg.second}, boy ${vb.second}", if (ok) "The man's varna is equal or higher: acceptable." else "The woman's varna is higher: Prasna Marga says reject.",
                if (ok) 1 else -1, listOf(pm2("PM2-21-0105", 21, "27-31", 161), web("WVAR", "Varna by Moon sign")))
        }

        val agree = tally.count { it.second == true }; val judged = tally.count { it.second != null }
        val critical = listOfNotNull(if (vedha) "Vedha" else null, if (ra == rb) "Rajju" else null)
        out += Finding("match-summary", "Matching: $agree of $judged agree" + if (critical.isNotEmpty()) " (${critical.joinToString(" and ")} fails)" else "",
            tally.joinToString("; ") { "${it.first} " + when (it.second) { true -> "✓"; false -> "✗"; null -> "–" } } +
                ". Prasna Marga asks at least for Vasya, Mahendra, Yoni, Janma Rasi and its lord; Rajju and Vedha failing override the count. Sincere mutual love outweighs other disagreements.",
            0, K, listOf(pm2("PM2-21-0113", 21, "69", 176), pm2("PM2-21-0111", 21, "51-55", 171)))
        return out
    }

    private fun ord(n: Int) = when { n % 100 in 11..13 -> "th"; n % 10 == 1 -> "st"; n % 10 == 2 -> "nd"; n % 10 == 3 -> "rd"; else -> "th" }
}

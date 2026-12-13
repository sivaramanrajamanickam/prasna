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
) {
    val starName get() = Nakshatras.NAMES[moonNakshatra]

    companion object {
        fun of(p: BirthProfile, calc: CalcSettings): NatalInfo {
            val c = ChartBuilder.build(p.birthMillis, p.place, calc)
            val m = c.p(Planet.MOON)
            return NatalInfo(p.name, p.gender, m.sign, m.nakshatra, c.lagnaSign)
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
        return out
    }

    private val GANA_DEVA = setOf(26, 0, 16, 21, 14, 6, 4, 12, 7)
    private val GANA_MANUSHYA = setOf(1, 10, 19, 24, 5, 11, 20, 25, 3)
    private fun gana(s: Int) = when (s) { in GANA_DEVA -> "Deva"; in GANA_MANUSHYA -> "Manushya"; else -> "Rakshasa" }
    private val VEDHA = listOf(0 to 17, 1 to 16, 2 to 15, 3 to 14, 5 to 21, 6 to 20, 7 to 19, 8 to 18, 9 to 26, 10 to 25, 11 to 24, 12 to 23, 4 to 13, 4 to 22, 13 to 22)
    private fun element(s: Int) = when (s) { in 0..4 -> "earth"; in 5..10 -> "water"; in 11..15 -> "fire"; in 16..21 -> "air"; else -> "ether" }

    /** Marriage agreement from the two birth stars (PM Part II, Ch. 21). */
    private fun matching(a: NatalInfo, b: NatalInfo): List<Finding> {
        val out = mutableListOf<Finding>()
        val (girl, boy) = when {
            a.gender == "F" || b.gender == "M" -> a to b
            a.gender == "M" || b.gender == "F" -> b to a
            else -> null to null
        }
        val sa = a.moonNakshatra; val sb = b.moonNakshatra
        // Vedha overrides everything.
        if (VEDHA.any { (x, y) -> (x == sa && y == sb) || (x == sb && y == sa) }) out += Finding("match-vedha", "Vedha between the stars",
            "${a.starName} and ${b.starName} are a vedha pair: Prasna Marga says avoid the match; vedha overrides other agreements.", -3, K, listOf(pm2("PM2-21-0109", 21, "43-46", 168)))
        if (sa == sb) out += Finding("match-same-star", "Same birth star", "Both are born in ${a.starName}: the text says avoid (with stated exceptions).", -1, K, listOf(pm2("PM2-21-0102", 21, "4-16", 153)))
        // Gana.
        val ga = gana(sa); val gb = gana(sb)
        val ganaW: Int; val ganaT: String
        if (ga == gb) { ganaW = 1; ganaT = "same gana: best" }
        else if (setOf(ga, gb) == setOf("Deva", "Rakshasa")) { ganaW = -2; ganaT = "Deva with Rakshasa: quarrels" }
        else if (girl != null && boy != null) {
            val gg = gana(girl.moonNakshatra); val bg = gana(boy.moonNakshatra)
            val r = when (bg to gg) {
                "Deva" to "Manushya" -> 0 to "boy Deva, girl Manushya: fair"
                "Rakshasa" to "Manushya" -> 0 to "boy Rakshasa, girl Manushya: ordinary"
                "Manushya" to "Deva" -> -1 to "boy Manushya, girl Deva: bad"
                "Manushya" to "Rakshasa" -> -2 to "boy Manushya, girl Rakshasa: reject unless other factors agree"
                else -> 0 to "mixed"
            }
            ganaW = r.first; ganaT = r.second
        } else { ganaW = 0; ganaT = "different ganas (set each person's sex in the profile to judge the direction)" }
        out += Finding("match-gana", "Gana: ${a.name} $ga, ${b.name} $gb", ganaT.replaceFirstChar { it.uppercase() } + ".", ganaW, K, listOf(pm2("PM2-21-0106", 21, "32-34", 163)))
        // Bhuta.
        val ea = element(sa); val eb = element(sb)
        val bw = when { ea == eb -> 1; setOf(ea, eb) == setOf("air", "fire") -> 1; setOf(ea, eb) == setOf("fire", "water") -> -1; else -> 0 }
        out += Finding("match-bhuta", "Element of the stars: $ea and $eb", when (bw) { 1 -> "A good combination."; -1 -> "Fire with water: not good."; else -> "Neutral." }, bw, K, listOf(pm2("PM2-21-0110", 21, "47-50", 169)))
        if (girl != null && boy != null) {
            // Rasi agreement: boy's Moon sign from the girl's.
            val h = houseFrom(girl.moonSign, boy.moonSign)
            val lordsOk = girl.moonSign.lord == boy.moonSign.lord || Knowledge.relation(girl.moonSign.lord, boy.moonSign.lord) == Relation.FRIEND
            val (rw, rt) = when (h) {
                1 -> 1 to "same Moon sign (different stars is good)"
                7 -> 2 to "7th: very good"
                2 -> -1 to "2nd: loss of money"
                3 -> -1 to "3rd: sorrow"
                4 -> -1 to "4th: quarrels"
                5 -> -1 to "5th: loss of children"
                6, 8 -> (if (lordsOk) 0 else -2) to "${h}${ord(h)}: disease or separation" + if (lordsOk) ", but acceptable as the sign lords are the same or friends" else ""
                12 -> -1 to "12th: poverty"
                else -> 0 to "${h}${ord(h)}: neutral"
            }
            out += Finding("match-rasi", "Rasi: ${boy.name}'s Moon ${boy.moonSign.english} is ${h}${ord(h)} from ${girl.name}'s ${girl.moonSign.english}", rt.replaceFirstChar { it.uppercase() } + ".", rw, K, listOf(pm2("PM2-21-0102", 21, "4-16", 153)))
            // Dina: boy's star counted from the girl's.
            val n = count(girl.moonNakshatra, boy.moonNakshatra)
            val notes = mutableListOf<String>()
            var dw = 0
            if (n in listOf(3, 5)) { dw -= 1; notes += "the ${n}${ord(n)} star: avoid" }
            if (n == 7) notes += "the 7th star: listed both to avoid and as Upendra (children)"
            if (n in listOf(4, 10)) { dw += 1; notes += if (n == 4) "4th: Mahendra (wealth)" else "10th: good" }
            if (n > 15) { dw += 1; notes += "more than 15 stars: Streedeergha (long life for the husband)" }
            out += Finding("match-dina", "Dina: ${boy.starName} is star $n from ${girl.starName}", (notes.ifEmpty { listOf("no special agreement") }).joinToString("; ").replaceFirstChar { it.uppercase() } + ".", dw, K, listOf(pm2("PM2-21-0104", 21, "21-26", 160)))
        }
        out += Finding("match-note", "Matching: what is not checked", "Vasya, Yoni, Rajju, Varna, Gotra and Ashtakavarga agreement are not computed; Prasna Marga asks for at least Vasya, Mahendra, Yoni, Janma Rasi and its lord.",
            0, K, listOf(pm2("PM2-21-0113", 21, "69", 176)))
        return out
    }

    private fun ord(n: Int) = when { n % 100 in 11..13 -> "th"; n % 10 == 1 -> "st"; n % 10 == 2 -> "nd"; n % 10 == 3 -> "rd"; else -> "th" }
}

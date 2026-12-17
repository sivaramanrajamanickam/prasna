package app.prasna.core

/** One line in a house reading: what it says, which way it pushes, and where it comes from. */
data class HouseLine(val text: String, val weight: Int, val citation: Citation)

data class HouseReading(
    val house: Int,
    val sign: Sign,
    val lord: Planet,
    val meaning: String,
    val score: Int,
    val label: String,
    val lines: List<HouseLine>,
)

/**
 * House-by-house reading (bhava analysis): planets in the house, where its lord sits, parvai (aspects)
 * on the house and on its lord, and Ashtakavarga bindus. Paraphrased from Phaladeepika Ch. 8 (planets
 * in houses), BPHS Ch. 11-24 (bhavas and bhavesha phala) and Saravali; Prasna Tantra for question use.
 */
object Houses {
    private val PHD8 = cite("PHD", "Ch. 8 (results of planets in houses)")
    private val BPHS24 = cite("BPHS", "Ch. 24 (lords of houses in houses)")
    private val BPHS11 = cite("BPHS", "Ch. 11-12 (judging a bhava)")
    private val PHD15 = cite("PHD", "Ch. 15 (bhava strength)")
    private val ASP = cite("BPHS", "Ch. 26 (aspects)")
    private val AV = cite("BPHS", "Ch. 66-67 (Ashtakavarga)")

    /** Planet in house (whole sign from the Lagna), paraphrased from Phaladeepika Ch. 8 and Saravali. */
    val PLANET_IN_HOUSE: Map<Planet, List<String>> = mapOf(
        Planet.SUN to listOf(
            "Self-respect and authority, but a warm temper and some health strain (head, eyes).",
            "Wealth through government or authority, but family friction and harsh speech.",
            "Courage, success over rivals; younger siblings may suffer.",
            "Unease at home, strain with the mother or property, restless mind.",
            "Sharp intellect but few children or worry over them; quick temper.",
            "Victory over enemies and disease, good for service and litigation.",
            "Friction with spouse or partners; partner proud or unwell.",
            "Hidden worries, eye or heat troubles, loss through authority.",
            "Religious but strained relations with father or teachers.",
            "Excellent for career, status and dealings with government.",
            "Gains through authority and influential people; desires fulfilled.",
            "Expenses, weak eyesight, loss through government; interest in foreign lands.",
        ),
        Planet.MOON to listOf(
            "Pleasant, sensitive, popular; strong body if the Moon is bright.",
            "Sweet speech, family comforts and wealth (more when waxing).",
            "Helpful siblings, travels, a mind that changes often.",
            "Happiness at home, vehicles, closeness to mother.",
            "Gentle, intelligent children; a creative mind.",
            "Weak digestion or mind, enemies, debts; worse when waning.",
            "Attractive, caring spouse; good for partnerships and the public.",
            "Fluctuating health, worry, hidden fears.",
            "Fortunate, religious, journeys; blessed by elders.",
            "Public work, success in fluid or changing careers.",
            "Gains from the public and women; friends and income.",
            "Expenditure, poor sleep, foreign residence or seclusion.",
        ),
        Planet.MARS to listOf(
            "Bold, energetic body; prone to cuts, fever and anger.",
            "Harsh speech, family quarrels, money spent hastily.",
            "Courageous, wins over rivals; good for siblings' strength (strain with them).",
            "Disputes over land or home, unrest with mother.",
            "Few or troubled children, sharp mind, speculative losses.",
            "Defeats enemies and disease; strong in competition and litigation.",
            "Friction or separation in marriage (Kuja dosha); bold partner.",
            "Accidents, surgery, sudden events; short-tempered.",
            "Quarrels with father or teachers; firm in beliefs.",
            "Drive and success in technical, police or land work.",
            "Gains through land, courage and effort; ambitions fulfilled.",
            "Expenses, injury in sleep or travel, losses through enemies.",
        ),
        Planet.MERCURY to listOf(
            "Clever, youthful, good speech and humour.",
            "Wealth through speech, trade and learning; eloquent.",
            "Skilled in writing and communication; helpful siblings.",
            "Learned, comfortable home, good education.",
            "Intelligent children, good at exams and mantras.",
            "Wins arguments and disputes; nervous digestion.",
            "Clever, youthful spouse; business partnerships prosper.",
            "Long life, research, hidden knowledge; some nervous strain.",
            "Learned in scriptures, fortunate through knowledge.",
            "Success in trade, accounts, writing, communication.",
            "Gains through intellect, trade and friends.",
            "Expenses on learning; scattered mind; secret dealings.",
        ),
        Planet.JUPITER to listOf(
            "Wise, respected, healthy, long-lived; protects the whole chart.",
            "Wealth, good speech, a happy family.",
            "Restricts courage; fewer siblings, but wise counsel.",
            "Happiness, vehicles, home, good mother and learning.",
            "Good children, wisdom, past merit; strong for exams.",
            "Victory over enemies, but debts or digestive trouble.",
            "Good spouse and partners; respected in dealings.",
            "Long life, inheritance, peaceful end; slow gains.",
            "Very fortunate, religious, blessed by father and guru.",
            "Honourable career, good deeds, respect.",
            "Large gains and fulfilment of desires.",
            "Expenses on good causes; spiritual inclination, foreign travel.",
        ),
        Planet.VENUS to listOf(
            "Attractive, artistic, comfortable life.",
            "Wealth, sweet speech, good food, family joy.",
            "Artistic siblings, pleasant short journeys; some lack of courage.",
            "Vehicles, beautiful home, happiness, good mother.",
            "Charming children, romance, artistic mind.",
            "Trouble through women or pleasures; enemies; health in the kidneys.",
            "Passionate marriage; a beautiful spouse (strong for marriage questions).",
            "Long life, gains through spouse or inheritance.",
            "Fortunate, devoted, comforts through dharma.",
            "Career in arts, beauty, luxury or women's goods.",
            "Gains through women, art and comforts.",
            "Pleasures of the bed, expenses on luxuries; good sleep.",
        ),
        Planet.SATURN to listOf(
            "Delays, fatigue, thin body; patient and serious.",
            "Harsh speech, delay in wealth, distance from family.",
            "Courage and long effort rewarded; good against rivals.",
            "Unhappiness at home, old or troubled property, strain with mother.",
            "Delay or worry over children; deep but slow mind.",
            "Defeats enemies and disease; good for service.",
            "Delay in marriage or an older or serious spouse.",
            "Long life but chronic trouble, obstacles, hardship.",
            "Strain with father, unorthodox beliefs.",
            "Hard-earned, steady career; rise after delays.",
            "Steady gains from labour, land and elders.",
            "Losses, isolation, expenses; good for detachment.",
        ),
        Planet.RAHU to listOf(
            "Unusual, ambitious; health confusion, anxieties.",
            "Unusual speech or food habits; family disputes over money.",
            "Bold and successful; good against rivals.",
            "Unrest at home; foreign or unusual property.",
            "Worry about children; clever but unorthodox mind.",
            "Destroys enemies; success in competition.",
            "Unusual or foreign spouse; deception in partnership.",
            "Sudden events, hidden dangers, occult interest.",
            "Unorthodox beliefs; strain with father.",
            "Sudden rise in career; dealings with foreigners.",
            "Big, sudden gains; ambitions fulfilled.",
            "Foreign travel or residence; hidden expenses.",
        ),
        Planet.KETU to listOf(
            "Detached, spiritual, unusual health issues.",
            "Harsh or blunt speech; family detachment.",
            "Courageous, wins over rivals.",
            "Unrest at home or change of residence.",
            "Worry over children; intuitive mind.",
            "Defeats enemies; good for healing work.",
            "Detachment or separation in partnership.",
            "Sudden events, occult insight.",
            "Spiritual, unorthodox dharma.",
            "Changes in career; interest in spiritual work.",
            "Gains, often sudden; fulfilment.",
            "Liberation, spiritual expenses; seclusion.",
        ),
    )

    /** Natural significator(s) of each house (Phaladeepika Ch. 11; BPHS Ch. 32). */
    val BHAVA_KARAKA: List<List<Planet>> = listOf(
        listOf(Planet.SUN), listOf(Planet.JUPITER), listOf(Planet.MARS), listOf(Planet.MOON, Planet.MERCURY),
        listOf(Planet.JUPITER), listOf(Planet.SATURN, Planet.MARS), listOf(Planet.VENUS), listOf(Planet.SATURN),
        listOf(Planet.JUPITER, Planet.SUN), listOf(Planet.SUN, Planet.MERCURY, Planet.JUPITER, Planet.SATURN),
        listOf(Planet.JUPITER), listOf(Planet.SATURN),
    )
    private val PHD11 = cite("PHD", "Ch. 11 (bhava karakas)")

    /** Where a planet stands and who touches it: house, dignity, conjunctions and parvai, weighed. */
    data class PlanetState(val text: String, val weight: Int)

    fun planetState(c: PrasnaChart, p: Planet): PlanetState {
        val waxing = c.panchanga.moonWaxing
        val mercAfflicted = c.planets.any { it.sign == c.p(Planet.MERCURY).sign && it.planet in listOf(Planet.SUN, Planet.MARS, Planet.SATURN, Planet.RAHU, Planet.KETU) }
        fun ben(x: Planet) = Knowledge.isNaturalBenefic(x, waxing, mercAfflicted)
        val pi = c.p(p)
        val nine = c.planets.filter { it.planet in Planet.NINE && it.planet != p }
        val with = nine.filter { it.sign == pi.sign }.map { it.planet }
        val asp = nine.filter { pi.house in c.vedicAspects[it.planet].orEmpty() && it.sign != pi.sign }.map { it.planet }
        var w = 0
        if (pi.house in DUSTHANA) w--; if (pi.house in KENDRA || pi.house in TRIKONA || pi.house == 11) w++
        if (pi.dignityScore >= 3) w++; if (pi.dignityScore <= -4) w--; if (pi.combust) w--
        if (pi.navamsa == pi.sign) w++
        val touch = with + asp
        w += touch.sumOf { if (ben(it)) 1 else -1 }.coerceIn(-2, 2)
        fun grp(l: List<Planet>) = listOfNotNull(
            l.filter { ben(it) }.takeIf { it.isNotEmpty() }?.let { "benefic " + it.joinToString { x -> x.english } },
            l.filter { !ben(it) }.takeIf { it.isNotEmpty() }?.let { "malefic " + it.joinToString { x -> x.english } }).joinToString(" and ").ifEmpty { "none" }
        val txt = "${p.english} is in house ${pi.house} (${pi.sign.english}, ${pi.dignity.lowercase()}${if (pi.combust) ", combust" else ""}${if (pi.retrograde) ", retrograde" else ""}${if (pi.navamsa == pi.sign) ", vargottama" else ""}); " +
            "with it: ${grp(with)}; parvai on it: ${grp(asp)}. " +
            when { w >= 2 -> "Strong and well supported."; w <= -2 -> "Weak or afflicted."; else -> "Of middling strength." }
        return PlanetState(txt, w.coerceIn(-2, 2))
    }

    private val KENDRA = setOf(1, 4, 7, 10)
    private val TRIKONA = setOf(1, 5, 9)
    private val DUSTHANA = setOf(6, 8, 12)

    private fun ord(n: Int) = when (n) { 1 -> "1st"; 2 -> "2nd"; 3 -> "3rd"; else -> "${n}th" }

    /** General principle for the lord of [h] placed in house [p] (BPHS Ch. 24; Viparita yoga from Phaladeepika Ch. 6). */
    private fun lordPlacement(h: Int, p: Int): Pair<String, Int> {
        val mh = Knowledge.HOUSE_MEANINGS[h - 1].substringBefore(",").lowercase()
        val mp = Knowledge.HOUSE_MEANINGS[p - 1].substringBefore(",").lowercase()
        return when {
            h == p -> "The lord sits in its own house: its matters ($mh) are well protected and grow." to 2
            h in DUSTHANA && p in DUSTHANA -> "Lord of a dusthana in a dusthana (Viparita yoga): troubles of the ${ord(h)} destroy themselves; gain after difficulty." to 1
            p in DUSTHANA -> "The ${ord(h)} lord goes to the ${ord(p)} (a dusthana): $mh suffers through ${mp}; loss, delay or illness in these matters." to -2
            h in DUSTHANA -> "The ${ord(h)} lord (a dusthana lord) enters the ${ord(p)}: ${mp} is touched by ${mh}-type trouble." to -1
            p in TRIKONA || p in KENDRA -> "The ${ord(h)} lord in the ${ord(p)} (${if (p in TRIKONA) "trikona" else "kendra"}): $mh prospers and is linked with ${mp}." to 2
            p == 11 -> "The ${ord(h)} lord in the 11th: gains and fulfilment through $mh." to 1
            p == 2 -> "The ${ord(h)} lord in the 2nd: $mh brings wealth and family support." to 1
            p == 3 -> "The ${ord(h)} lord in the 3rd: $mh comes through effort, courage and siblings." to 0
            else -> "The ${ord(h)} lord in the ${ord(p)}: $mh is linked with $mp." to 0
        }
    }

    fun analyse(c: PrasnaChart): List<HouseReading> {
        val waxing = c.panchanga.moonWaxing
        val mercAfflicted = c.planets.any { it.sign == c.p(Planet.MERCURY).sign && it.planet in listOf(Planet.SUN, Planet.MARS, Planet.SATURN, Planet.RAHU, Planet.KETU) }
        fun benefic(p: Planet) = Knowledge.isNaturalBenefic(p, waxing, mercAfflicted)
        val nine = c.planets.filter { it.planet in Planet.NINE }
        val sav = Ashtakavarga.of(c).sav
        return (1..12).map { h ->
            val sign = c.signOfHouse(h)
            val lord = sign.lord
            val lp = c.p(lord)
            val lines = mutableListOf<HouseLine>()
            // Occupants.
            nine.filter { it.house == h }.forEach { pi ->
                val good = benefic(pi.planet) || (h in setOf(3, 6, 10, 11) && !benefic(pi.planet))
                val bad = !benefic(pi.planet) && h !in setOf(3, 6, 10, 11)
                val dig = if (pi.dignityScore >= 3) ", ${pi.dignity.lowercase()} (stronger results)" else if (pi.dignityScore <= -4) ", debilitated (weaker results)" else ""
                lines += HouseLine("${pi.planet.english} here$dig: " + PLANET_IN_HOUSE[pi.planet]!![h - 1] + " By area: " + Significations.effectsOf(h, pi.planet, benefic(pi.planet)) + ".", if (good) 1 else if (bad) -1 else 0, PHD8)
            }
            // Lord placement.
            val (lt, lw) = lordPlacement(h, lp.house)
            val ldig = when {
                lp.dignityScore >= 3 -> 1 to " The lord is ${lp.dignity.lowercase()}, which strengthens this."
                lp.dignityScore <= -4 -> -1 to " The lord is debilitated, which weakens this."
                lp.combust -> -1 to " The lord is combust, which weakens this."
                else -> 0 to ""
            }
            lines += HouseLine("Lord ${lord.english} in house ${lp.house} (${lp.sign.english}). $lt${ldig.second}", lw + ldig.first, BPHS24)
            // Parvai on the house.
            val asp = nine.filter { h in c.vedicAspects[it.planet].orEmpty() }
            asp.forEach { a ->
                val txt: String; val w: Int
                when {
                    a.planet == lord -> { txt = "${a.planet.english}, the house's own lord, aspects it: protects and strengthens the house."; w = 2 }
                    benefic(a.planet) -> { txt = "Benefic ${a.planet.english} aspects the house: improves and protects its matters."; w = 1 }
                    Knowledge.relation(a.planet, lord) == Relation.FRIEND -> { txt = "Malefic ${a.planet.english} aspects, but is a friend of the lord ${lord.english}: mixed, some effort needed."; w = 0 }
                    else -> { txt = "Malefic ${a.planet.english} aspects the house: obstacles, delay or harm to its matters."; w = -1 }
                }
                lines += HouseLine(txt + " By area: " + Significations.effectsOf(h, a.planet, benefic(a.planet)) + ".", w, ASP)
            }
            // Parvai on the lord.
            val onLord = nine.filter { it.planet != lord && lp.house in c.vedicAspects[it.planet].orEmpty() }
            if (onLord.isNotEmpty()) {
                val b = onLord.filter { benefic(it.planet) }.map { it.planet.english }
                val m = onLord.filter { !benefic(it.planet) }.map { it.planet.english }
                lines += HouseLine("The lord ${lord.english} is aspected by " + listOfNotNull(b.takeIf { it.isNotEmpty() }?.let { "benefic ${it.joinToString()}" }, m.takeIf { it.isNotEmpty() }?.let { "malefic ${it.joinToString()}" }).joinToString(" and ") + ".",
                    (b.size - m.size).coerceIn(-1, 1), ASP)
            }
            // Natural karaka of the house: where it sits, how it is touched; karako bhava nashaya.
            BHAVA_KARAKA[h - 1].forEach { k ->
                val st = planetState(c, k)
                val kh = c.p(k).house
                val rel = houseFrom(sign, c.p(k).sign)
                val extra = when {
                    kh == h && k != Planet.SATURN -> " The karaka sits in its own house (karako bhava nashaya): it can spoil what it signifies here unless strong."
                    kh == h -> " Saturn in the 8th as its own karaka gives long life."
                    rel in setOf(6, 8, 12) -> " It is ${ord(rel)} from this house, which weakens the house."
                    rel in setOf(1, 5, 9, 4, 7, 10) -> " It is in a kendra or trine from this house, which helps it."
                    else -> ""
                }
                val w = st.weight.coerceIn(-1, 1) + if (kh == h && k != Planet.SATURN) -1 else if (rel in setOf(6, 8, 12)) -1 else 0
                lines += HouseLine("Karaka ${k.english} (${Knowledge.KARAKAS[k]!!.substringBefore(",").lowercase()}): " + st.text + extra, w.coerceIn(-2, 1), PHD11)
            }
            // Bindus.
            val bindus = sav[sign.ordinal]
            lines += HouseLine("Sarvashtakavarga: $bindus bindus (" + when { bindus > 30 -> "strong"; bindus >= 25 -> "middling"; else -> "weak" } + ").",
                when { bindus > 30 -> 1; bindus < 25 -> -1; else -> 0 }, AV)
            val score = lines.sumOf { it.weight }
            HouseReading(h, sign, lord, Knowledge.HOUSE_MEANINGS[h - 1], score,
                when { score >= 4 -> "Strong"; score >= 1 -> "Good"; score >= -1 -> "Mixed"; else -> "Weak" }, lines)
        }
    }

    /** Citations used for the method as a whole (shown once under the house list). */
    val METHOD = listOf(BPHS11, PHD15, PHD8, BPHS24, ASP, AV)

    // ---------------- Key points ----------------

    data class KeyPoint(val title: String, val detail: String, val weight: Int, val citation: Citation)

    /** Gulika / Mandi in each house from the Lagna (paraphrased, Phaladeepika Ch. 25). */
    val GULIKA_IN_HOUSE = listOf(
        "Mandi in the Lagna: dullness, illness or a troubled querent; the question is clouded.",
        "In the 2nd: harsh speech, quarrels in the family, loss of money.",
        "In the 3rd: courage and success over rivals; one of Mandi's good places.",
        "In the 4th: unhappiness at home, trouble over property or vehicles.",
        "In the 5th: worry over children, a confused mind.",
        "In the 6th: victory over enemies and disease; a good place for Mandi.",
        "In the 7th: quarrels with spouse or partners; strain in marriage.",
        "In the 8th: danger, illness, obstacles; watch health questions closely.",
        "In the 9th: obstacles from father, teachers or luck.",
        "In the 10th: obstacles in work, but steady effort; mixed.",
        "In the 11th: gains and fulfilment; a good place for Mandi.",
        "In the 12th: losses, expenses, poor sleep.",
    )

    private val GULIKA = cite("PHD", "Ch. 25 (Gulika in houses)")
    private val KARAKA = cite("BPHS", "Ch. 32 (Chara karakas)")
    private val MARAKA = cite("BPHS", "Ch. 44 (Maraka planets)")
    private val VARGA = cite("BPHS", "Ch. 6-7 (Navamsa and vargottama)")
    private val LAGNA = cite("PM", "Part I, Ch. 4-5 (Lagna stands for the querent)")
    private val BADHAKA = cite("PM", "Part I, Ch. 15 (Badhaka)")
    private val ARUDHA = cite("PM", "Part I, Ch. 3 (Arudha)")

    private val CHARA_NAMES = listOf("Atmakaraka (self, the soul of the question)", "Amatyakaraka (career, advisers)", "Bhratrikaraka (siblings, effort)",
        "Matrikaraka (mother, home)", "Putrakaraka (children, intelligence)", "Gnatikaraka (rivals, disease, debts)", "Darakaraka (spouse, partner)")

    private fun karakaFor(cat: Category): Int? = when (cat) {
        Category.MARRIAGE, Category.LOVE, Category.BUSINESS -> 6
        Category.JOB, Category.CAREER -> 1
        Category.CHILDREN, Category.EDUCATION -> 4
        Category.HEALTH, Category.LITIGATION, Category.LOAN -> 5
        Category.PROPERTY, Category.VEHICLE -> 3
        else -> null
    }

    private fun navDignity(p: Planet, s: Sign): String? {
        if (p.isNode) return null
        return when (Knowledge.dignity(p, s.ordinal * 30.0 + 15.0)) {
            Dignity.EXALTED -> "exalted"; Dignity.DEBILITATED -> "debilitated"
            Dignity.OWN, Dignity.MOOLATRIKONA -> "own sign"; else -> null
        }
    }

    fun keyPoints(c: PrasnaChart, cat: Category): List<KeyPoint> {
        val out = mutableListOf<KeyPoint>()
        val waxing = c.panchanga.moonWaxing
        val mercAfflicted = c.planets.any { it.sign == c.p(Planet.MERCURY).sign && it.planet in listOf(Planet.SUN, Planet.MARS, Planet.SATURN, Planet.RAHU, Planet.KETU) }
        fun benefic(p: Planet) = Knowledge.isNaturalBenefic(p, waxing, mercAfflicted)
        val nine = c.planets.filter { it.planet in Planet.NINE }

        // Lagna and its lord.
        val ll = c.p(c.lagnaSign.lord)
        val lagNav = vargaSign(c.lagna, Varga.D9)
        val inLag = nine.filter { it.house == 1 }.map { it.planet }
        val aspLag = nine.filter { 1 in c.vedicAspects[it.planet].orEmpty() }.map { it.planet }
        var lw = 0
        if (ll.house in setOf(1, 4, 5, 7, 9, 10, 11)) lw++
        if (ll.house in setOf(6, 8, 12)) lw--
        if (ll.dignityScore >= 3) lw++; if (ll.dignityScore <= -4 || ll.combust) lw--
        lw += (inLag + aspLag).distinct().sumOf { if (benefic(it)) 1 else -1 }.coerceIn(-2, 2)
        out += KeyPoint("Lagna ${c.lagnaSign.english} ${dms(c.lagna)}, ${Nakshatras.NAMES[c.lagnaNakshatra]}; navamsa ${lagNav.english}" + if (lagNav == c.lagnaSign) " (vargottama)" else "",
            "The Lagna is the querent. Its lord ${ll.planet.english} is in house ${ll.house} (${ll.sign.english}, ${ll.dignity.lowercase()}${if (ll.combust) ", combust" else ""}${if (ll.retrograde) ", retrograde" else ""}). " +
                "In the Lagna: ${inLag.joinToString { it.english }.ifEmpty { "none" }}. Aspecting it: ${aspLag.joinToString { it.english }.ifEmpty { "none" }}. " +
                when { lw >= 2 -> "A strong Lagna: the querent is able to bring the matter about."; lw <= -2 -> "A weak or afflicted Lagna: the querent struggles or is anxious."; else -> "Lagna of middling strength." },
            lw.coerceIn(-2, 2), LAGNA)

        // Lagna lord to karya bhava.
        val karya = cat.karya.first()
        val kl = c.p(c.signOfHouse(karya).lord)
        val dist = houseFrom(ll.sign, kl.sign)
        val linked = ll.planet == kl.planet || ll.sign == kl.sign || dist == 7 || ll.house == karya || kl.house == 1
        out += KeyPoint("Lagna lord and ${ord(karya)} lord (the matter)",
            "Lagna lord ${ll.planet.english} in ${ord(ll.house)}, ${ord(karya)} lord ${kl.planet.english} in ${ord(kl.house)}; they are ${dist}/${houseFrom(kl.sign, ll.sign)} from each other. " +
                if (linked) "They are linked (same planet, together, opposite, or one in the other's house): the querent and the matter meet." else "No direct link between querent and matter: it needs more effort or help.",
            if (linked) 1 else 0, cite("PT", "Ch. 2 (Lagna lord and karya lord)"))

        // Arudha.
        c.arudha?.let { a ->
            val ah = houseFrom(c.lagnaSign, a)
            out += KeyPoint("Arudha ${a.english} (${ord(ah)} from Lagna)",
                "The Arudha shows how the question arises. " + when (ah) {
                    1, 5, 9 -> "In a trine to the Lagna: favourable."
                    4, 7, 10 -> "In a kendra to the Lagna: steady, good."
                    6, 8, 12 -> "In a dusthana from the Lagna: obstacles or hidden trouble."
                    else -> "Neutral position."
                }, when (ah) { 1, 4, 5, 7, 9, 10 -> 1; 6, 8, 12 -> -1; else -> 0 }, ARUDHA)
        }

        // Mandi.
        val gs = Sign.of(c.gulika)
        val gh = houseFrom(c.lagnaSign, gs)
        val withG = nine.filter { it.sign == gs }.map { it.planet.english }
        out += KeyPoint("Mandi (Gulika) in house $gh, ${gs.english} ${dms(c.gulika)}; navamsa ${vargaSign(c.gulika, Varga.D9).english}",
            GULIKA_IN_HOUSE[gh - 1] + (if (withG.isNotEmpty()) " With Mandi: ${withG.joinToString()} (spoiled by it)." else "") +
                (if (gh in cat.karya) " Mandi sits in the house of your question, which spoils it." else "") +
                " Mandi's sign lord ${gs.lord.english} is in house ${c.p(gs.lord).house}.",
            when { gh in setOf(3, 6, 11) -> 1; gh in cat.karya || gh in setOf(1, 8) -> -2; else -> -1 }, GULIKA)

        // Navamsa.
        val navLines = nine.map { pi ->
            val tags = listOfNotNull(if (pi.navamsa == pi.sign) "vargottama" else null, navDignity(pi.planet, pi.navamsa))
            "${pi.planet.english} ${pi.navamsa.english}" + if (tags.isNotEmpty()) " (${tags.joinToString()})" else ""
        }
        val strong = nine.filter { it.navamsa == it.sign || navDignity(it.planet, it.navamsa) in setOf("exalted", "own sign") }.map { it.planet.english }
        val weak = nine.filter { navDignity(it.planet, it.navamsa) == "debilitated" }.map { it.planet.english }
        out += KeyPoint("Navamsa (amsa) positions",
            navLines.joinToString("; ") + ". Strong in amsa: ${strong.joinToString().ifEmpty { "none" }}. Weak in amsa: ${weak.joinToString().ifEmpty { "none" }}. " +
                "A planet strong in the navamsa gives its rasi results fully; a debilitated amsa spoils them.",
            (strong.size - weak.size).coerceIn(-1, 1), VARGA)

        // Chara karakas.
        val seven = c.planets.filter { it.planet in Planet.SEVEN }.sortedByDescending { norm360(it.longitude) % 30.0 }
        val ak = seven.first()
        val karakamsa = ak.navamsa
        out += KeyPoint("Atmakaraka ${ak.planet.english} (${"%.1f".format(norm360(ak.longitude) % 30.0)}° in sign), in house ${ak.house}",
            planetState(c, ak.planet).text + " Karakamsa (Atmakaraka's navamsa): ${karakamsa.english}. The Atmakaraka " +
                if (ak.house in setOf(6, 8, 12) || ak.dignityScore <= -4) "is badly placed: the querent's own will is under strain." else "is well placed: the querent has inner strength for this.",
            if (ak.house in setOf(6, 8, 12) || ak.dignityScore <= -4) -1 else 1, KARAKA)
        val focus = karakaFor(cat)
        seven.forEachIndexed { i, kp ->
            if (i == 0) return@forEachIndexed
            val st = planetState(c, kp.planet)
            val fromAk = houseFrom(ak.sign, kp.sign)
            val note = if (fromAk in setOf(1, 5, 7, 9)) " Linked to the Atmakaraka (${ord(fromAk)} from it), so it works with the querent." else if (fromAk in setOf(6, 8, 12)) " ${ord(fromAk)} from the Atmakaraka: friction with the querent's aims." else ""
            out += KeyPoint((if (i == focus) "★ " else "") + "${CHARA_NAMES[i].substringBefore(" (")}: ${kp.planet.english}",
                "Signifies ${CHARA_NAMES[i].substringAfter("(").removeSuffix(")")}. " + st.text + " It sits in house ${kp.house}, which colours ${Knowledge.HOUSE_MEANINGS[kp.house - 1].substringBefore(",").lowercase()} with these matters." + note +
                    if (i == focus) " This karaka is the key one for your question." else "",
                if (i == focus) st.weight else 0, KARAKA)
        }
        // Marakas.
        val m2 = c.signOfHouse(2).lord; val m7 = c.signOfHouse(7).lord
        val inMaraka = nine.filter { it.house == 2 || it.house == 7 }.map { it.planet.english }
        val badhaka = when (c.lagnaSign.modality) { Modality.MOVABLE -> 11; Modality.FIXED -> 9; Modality.DUAL -> 7 }
        val bl = c.signOfHouse(badhaka).lord
        out += KeyPoint("Marakas: ${m2.english} (2nd lord), ${m7.english} (7th lord); badhaka ${ord(badhaka)} lord ${bl.english}",
            "Maraka lords and planets in the 2nd/7th (${inMaraka.joinToString().ifEmpty { "none" }}) matter for health and longevity questions; " +
                "the badhaka lord (${bl.english}, in house ${c.p(bl).house}) shows obstruction. " +
                (if (cat == Category.HEALTH) "For this health question: " + (if (c.p(m2).house == 8 || c.p(m7).house == 8 || c.p(bl).house in setOf(1, 8)) "a maraka or badhaka lord touches the Lagna or 8th; be careful." else "maraka and badhaka lords are away from the Lagna and 8th.") else "For non-health questions this is background."),
            if (cat == Category.HEALTH && (c.p(m2).house == 8 || c.p(m7).house == 8 || c.p(bl).house in setOf(1, 8))) -1 else 0, MARAKA)
        out += KeyPoint("Badhaka sthana", "For a ${c.lagnaSign.modality.name.lowercase()} Lagna the ${ord(badhaka)} is the badhaka house (obstruction, often unseen or divine causes). Planets there: " +
            nine.filter { it.house == badhaka }.joinToString { it.planet.english }.ifEmpty { "none" } + ".", 0, BADHAKA)
        return out
    }

    /** Key points and house strengths as information-only findings (weight 0), for Claude's answer. */
    fun asFindings(c: PrasnaChart, cat: Category): List<Finding> =
        keyPoints(c, cat).mapIndexed { i, k -> Finding("key-$i", k.title, k.detail, 0, SystemTag.CLASSICAL, listOf(k.citation)) } +
            analyse(c).map { h ->
                Finding("house-${h.house}", "House ${h.house} (${h.sign.english}): ${h.label}, score ${h.score}",
                    h.lines.joinToString(" ") { it.text }, 0, SystemTag.CLASSICAL, h.lines.map { it.citation }.distinct())
            }
}

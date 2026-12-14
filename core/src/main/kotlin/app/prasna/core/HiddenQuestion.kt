package app.prasna.core

/**
 * Hidden (Mooka / Chinta) question: what is the querent thinking about? Each pointer votes for houses;
 * the top houses become the most likely topics. Every pointer is listed with its source.
 */
object HiddenQuestion {
    val TOPIC = listOf(
        "self, health or personal worry", "money, family or food", "siblings, courage, short trips, messages",
        "home, property, vehicle, mother or studies", "children, romance, studies or past merit", "illness, debt, enemies or a job (service)",
        "marriage, partner, business or a dispute", "danger, longevity, hidden matters or inheritance", "father, fortune, a long journey, religion or a teacher",
        "career, status or work", "gains, income or a wish coming true", "loss, expenses, foreign lands or sleep",
    )

    private fun pm2(id: String, st: String, page: Int) = Citation("PM", "$id, Part II, Ch. 29, st. $st, p.$page", Precision.VERSE)
    private val PM1_15 = Citation("PM", "PM1-15-0231, Part I, Ch. 15, st. 20-26, p.201", Precision.VERSE)
    private val ARUDHA = cite("PM", "Part I, Ch. 3 (Arudha shows the nature of the question)")
    private val GEN = cite("GEN")
    private val MOON = cite("WMOON")
    private val DV = cite("WDV", "Ch. 10, st. 1-4")
    private fun ord(n: Int) = when (n) { 1 -> "1st"; 2 -> "2nd"; 3 -> "3rd"; else -> "${n}th" }

    data class Result(val ranked: List<Pair<Int, Int>>, val kind: String, val findings: List<Finding>)

    fun analyse(c: PrasnaChart, ctx: QueryContext = QueryContext()): Result {
        val votes = IntArray(13)
        val f = mutableListOf<Finding>()
        val waxing = c.panchanga.moonWaxing
        val mercAfflicted = c.planets.any { it.sign == c.p(Planet.MERCURY).sign && it.planet in listOf(Planet.SUN, Planet.MARS, Planet.SATURN, Planet.RAHU, Planet.KETU) }
        fun ben(p: Planet) = Knowledge.isNaturalBenefic(p, waxing, mercAfflicted)
        val nine = c.planets.filter { it.planet in Planet.NINE }
        fun owns(p: Planet) = (1..12).filter { c.signOfHouse(it).lord == p }
        fun add(id: String, title: String, detail: String, houses: List<Int>, w: Int, cit: Citation) {
            houses.forEach { votes[it] += w }
            f += Finding("hq-$id", title, detail, 0, SystemTag.CLASSICAL, listOf(cit))
        }

        // 1. Lagna lord: where the querent's attention has gone.
        val ll = c.p(c.lagnaSign.lord)
        add("lagna-lord", "Lagna lord ${ll.planet.english} in the ${ord(ll.house)}",
            "The Lagna lord stands for the querent; the house it occupies is where the mind has gone: ${TOPIC[ll.house - 1]}.", listOf(ll.house), 3, GEN)

        // 2. Planets in or aspecting the Lagna; the strongest names the topic through the houses it owns.
        val onLagna = nine.filter { it.house == 1 || 1 in c.vedicAspects[it.planet].orEmpty() }
        val strongest = onLagna.maxByOrNull { it.dignityScore * 2 + (if (it.house == 1) 3 else 0) + (if (it.combust) -3 else 0) }
        if (strongest != null) {
            val oh = owns(strongest.planet).filter { it != 1 }
            add("lagna-planet", "${strongest.planet.english} ${if (strongest.house == 1) "in" else "aspects"} the Lagna (strongest there)",
                "It colours the question with its own matters (${Knowledge.KARAKAS[strongest.planet]!!.lowercase()})" +
                    (if (oh.isNotEmpty()) " and those of the house(s) it rules: " + oh.joinToString("; ") { "${ord(it)} - ${TOPIC[it - 1]}" } else "") + ".",
                oh, 2, GEN)
        }

        // 3. The Moon: the mind.
        val moon = c.p(Planet.MOON)
        val withMoon = nine.filter { it.planet != Planet.MOON && it.sign == moon.sign }.map { it.planet.english }
        add("moon", "Moon in the ${ord(moon.house)}",
            "The Moon is the mind; its house shows what the querent keeps thinking about: ${TOPIC[moon.house - 1]}." +
                (if (withMoon.isNotEmpty()) " With it: ${withMoon.joinToString()}, which colours the worry." else ""), listOf(moon.house), 3, MOON)

        // 4. Arudha.
        c.arudha?.let { a ->
            val ah = houseFrom(c.lagnaSign, a)
            add("arudha", "Arudha ${a.english}, the ${ord(ah)} from the Lagna", "The Arudha shows how the question arises: ${TOPIC[ah - 1]}.", listOf(ah), 2, ARUDHA)
        }

        // 5. Prasna Marga's two mooka rules.
        val arH = c.arudha?.let { houseFrom(c.lagnaSign, it) }
        if (listOf(Planet.JUPITER, Planet.MOON).any { c.p(it).house == 1 || (arH != null && c.p(it).house == arH) })
            add("pm-longevity", "Jupiter or the Moon in the Lagna or Arudha", "Prasna Marga: the unstated question is about longevity or health.", listOf(1, 8), 3, pm2("PM2-29-0001", "1-4", 335))
        val refs = listOfNotNull(c.lagnaSign, c.arudha, moon.sign)
        val watery = setOf(Sign.CANCER, Sign.SCORPIO, Sign.PISCES)
        val theft = refs.any { r -> nine.any { p -> houseFrom(r, p.sign) in setOf(1, 4, 6, 7, 10) && p.navamsa in watery } } ||
            refs.any { r -> nine.any { p -> houseFrom(r, p.sign) == 10 && !ben(p.planet) } }
        if (theft) add("pm-theft", "Theft pointer (Chora Prasna)", "Prasna Marga: a planet in 1, 4, 6, 7 or 10 from the Lagna, Arudha or Moon in a watery navamsa, or a malefic in the 10th from them: the unstated question may be about something stolen or lost.",
            listOf(2, 6), 1, pm2("PM2-29-0001", "1-4", 335))

        // 6. KP: the Lagna cusp sub lord's houses.
        val sub = c.kpCusps.first().subLord
        val sh = c.kpSignificators.byPlanet[sub].orEmpty().filter { it != 1 }.take(3)
        if (sh.isNotEmpty()) f += Finding("hq-kp", "KP: Lagna cusp sub lord ${sub.english}" + (c.kpHoraryNumber?.let { " (number $it)" } ?: ""),
            "The sub lord of the 1st cusp signifies houses ${sh.joinToString()}: " + sh.joinToString("; ") { TOPIC[it - 1] } + ".", 0, SystemTag.KP, listOf(GEN))
                .also { sh.forEach { votes[it] += 2 } }

        // 7. Tamil Jamakkol: Aarudam from Udhayam.
        c.tamil?.jamakkol?.let { t ->
            val h = houseFrom(t.udhayam, t.aarudam)
            f += Finding("hq-jamakkol", "Jamakkol: Aarudam ${t.aarudam.english}, ${ord(h)} from Udhayam" + (t.aarudamNumber?.let { " (number $it)" } ?: ""),
                "The house of the Aarudam from the Udhayam names the matter: ${TOPIC[h - 1]}.", 0, SystemTag.TAMIL, listOf(cite("JAM")))
            votes[h] += 2
        }

        // 8. The asker's birth chart.
        ctx.querent?.let { n ->
            val fromMoon = houseFrom(n.moonSign, moon.sign)
            val sat = houseFrom(n.moonSign, c.p(Planet.SATURN).sign)
            val jup = houseFrom(n.moonSign, c.p(Planet.JUPITER).sign)
            val hs = mutableListOf<Int>()
            val notes = mutableListOf<String>()
            if (sat in setOf(12, 1, 2)) { hs += 1; notes += "Saturn is in the ${ord(sat)} from ${n.name}'s birth Moon (Sade Sati): personal strain and worry" }
            if (sat == 8) { hs += 8; notes += "Saturn is 8th from the birth Moon (Ashtama Sani): health or obstacles" }
            if (sat == 4) { hs += 4; notes += "Saturn is 4th from the birth Moon: home or mother" }
            if (jup in setOf(2, 5, 7, 9, 11)) { hs += jup; notes += "Jupiter is ${ord(jup)} from the birth Moon: hope in ${TOPIC[jup - 1]}" }
            if (fromMoon == 8) { hs += 8; notes += "today's Moon is 8th from the birth Moon (Chandrashtama): anxiety" }
            notes += "today's Moon is ${ord(fromMoon)} from the birth Moon"
            hs += fromMoon
            hs.forEach { votes[it] += 1 }
            // Age and life stage.
            if (n.birthMillis != 0L) {
                val age = ((c.utcMillis - n.birthMillis) / Vimshottari.YEAR_MS).toInt()
                val (stage, sh) = when {
                    age < 18 -> "school years: studies, parents, friends" to listOf(4, 5, 3)
                    age < 30 -> "early adulthood: studies, a job, love or marriage" to listOf(10, 6, 7, 5)
                    age < 45 -> "family and career years: work, money, home, children" to listOf(10, 2, 4, 5)
                    age < 60 -> "middle age: children's future, health, property, status" to listOf(5, 1, 4, 10)
                    else -> "elder years: health, children, spiritual matters" to listOf(1, 5, 9, 12)
                }
                sh.forEach { votes[it] += 1 }
                notes += "age $age, $stage"
                val spouseKaraka = when (n.gender) { "F" -> Planet.JUPITER; "M" -> Planet.VENUS; else -> null }
                if (spouseKaraka != null && age in 18..45) {
                    val k = c.p(spouseKaraka)
                    if (k.house == 1 || k.sign == moon.sign || k.house == 7) {
                        votes[7] += 2
                        notes += "for a ${if (n.gender == "F") "woman" else "man"} the spouse karaka is ${spouseKaraka.english}, and it touches the Lagna, Moon or 7th now: a partner or marriage is likely on the mind"
                    }
                }
            }
            // Running dasa and bhukti.
            if (!n.moonLon.isNaN() && n.birthMillis != 0L && n.houses.isNotEmpty()) {
                Vimshottari.antaras(n.moonLon, n.birthMillis, c.utcMillis, c.utcMillis + 1).firstOrNull()?.let { d ->
                    fun natalHouses(p: Planet) = ((1..12).filter { n.lagnaSign.plus(it - 1).lord == p } + listOfNotNull(n.houses[p])).distinct()
                    val dh = natalHouses(d.dasa); val bh = natalHouses(d.bhukti)
                    dh.forEach { votes[it] += 1 }; bh.forEach { votes[it] += 2 }
                    f += Finding("hq-dasa", "${n.name}'s running period: ${d.dasa.english} dasa, ${d.bhukti.english} bhukti, ${d.antara.english} antara",
                        "In the birth chart the dasa lord rules or occupies houses ${dh.joinToString()} and the bhukti lord ${bh.joinToString()}. " +
                            "The bhukti lord's houses are what life is pressing on now: " + bh.joinToString("; ") { TOPIC[it - 1] } + ".",
                        0, SystemTag.CLASSICAL, listOf(cite("BPHS", "Vimshottari dasa effects"), GEN))
                }
            }
            f += Finding("hq-natal", "From ${n.name}'s birth chart", notes.joinToString("; ") + ".", 0, SystemTag.KERALA,
                listOf(Citation("PM", "PM2-22-0122, Part II, Ch. 22, st. 34-44, p.186", Precision.VERSE)))
        }

        // Dhatu / Moola / Jeeva.
        fun kindOf(m: Modality) = when (m) { Modality.MOVABLE -> "Dhatu"; Modality.FIXED -> "Moola"; Modality.DUAL -> "Jeeva" }
        fun kindOf(p: Planet) = when (p) { Planet.MOON, Planet.MARS, Planet.SATURN, Planet.RAHU, Planet.KETU -> "Dhatu"; Planet.SUN, Planet.VENUS -> "Moola"; else -> "Jeeva" }
        val tally = mutableMapOf("Dhatu" to 0, "Moola" to 0, "Jeeva" to 0)
        tally.merge(kindOf(c.lagnaSign.modality), 2, Int::plus)
        tally.merge(kindOf(vargaSign(c.lagna, Varga.D9).modality), 1, Int::plus)
        nine.filter { it.house == 1 }.forEach { tally.merge(kindOf(it.planet), 2, Int::plus) }
        strongest?.let { tally.merge(kindOf(it.planet), 1, Int::plus) }
        val best = tally.values.max()
        val kind = tally.filter { it.value == best }.keys.joinToString(" or ")
        val kindText = mapOf("Dhatu" to "money, metal, jewellery or objects", "Moola" to "land, plants, crops, cloth or property", "Jeeva" to "a living being: a person, family, health or animals")
        f += Finding("hq-kind", "Kind of thought: $kind (" + kind.split(" or ").joinToString("; ") { kindText[it]!! } + ")",
            "Lagna ${c.lagnaSign.english} is ${c.lagnaSign.modality.name.lowercase()} (${kindOf(c.lagnaSign.modality)}); tally " + tally.entries.joinToString { "${it.key} ${it.value}" } +
                ". Moon, Mars, Saturn, Rahu point to Dhatu; Sun, Venus to Moola; Mercury, Jupiter to Jeeva.", 0, SystemTag.KERALA,
            listOf(pm2("PM2-29-0005", "22-36", 343), PM1_15))

        // Person in mind (Daivajna Vallabha Ch. 10).
        val person = mutableListOf<String>()
        val whoByHouse = mapOf(3 to "a brother or sibling", 4 to "the mother", 5 to "a child", 7 to "the spouse or partner", 12 to "an enemy or rival")
        whoByHouse.forEach { (h, who) -> if (nine.any { it.house == h && it.planet in Planet.SEVEN }) person += who }
        if (c.p(Planet.JUPITER).house == 10) person += "an elder or teacher"
        val inLagna = nine.filter { it.house == 1 && it.planet in Planet.SEVEN }.map { it.planet }
        inLagna.firstOrNull()?.let { p ->
            person += when (p) {
                Planet.MOON, Planet.MERCURY -> "a young unmarried person"
                Planet.SATURN -> "an old person"
                Planet.SUN, Planet.JUPITER -> "a mature person who is a parent"
                else -> "a young adult"
            } + " (from ${p.english} in the Lagna)"
        }
        if (person.isNotEmpty()) f += Finding("hq-person", "If the thought is about a person", "Likely " + person.distinct().joinToString(", or ") + ".", 0, SystemTag.CLASSICAL, listOf(DV))

        val ranked = (1..12).map { it to votes[it] }.filter { it.second > 0 }.sortedByDescending { it.second }
        val top = ranked.take(3)
        val total = top.sumOf { it.second }.coerceAtLeast(1)
        f.add(0, Finding("hq-summary", "Most likely on the querent's mind",
            top.mapIndexed { i, (h, v) -> "${i + 1}. ${TOPIC[h - 1].replaceFirstChar { it.uppercase() }} (${ord(h)} house, ${v * 100 / total}% of the top votes)" }.joinToString("\n") +
                "\nKind of thought: $kind. Each pointer below shows its vote and source; confirm with the querent before answering.",
            0, SystemTag.CLASSICAL, listOf(pm2("PM2-29-0001", "1-4", 335), GEN)))
        return Result(ranked, kind, f)
    }

    fun findings(c: PrasnaChart, ctx: QueryContext): List<Finding> = analyse(c, ctx).findings
}

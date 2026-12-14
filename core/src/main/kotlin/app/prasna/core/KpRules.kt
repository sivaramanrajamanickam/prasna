package app.prasna.core

/**
 * KP (Krishnamurti Padhdhati) horary rulebook.
 *
 * Every check here is a paraphrase of a rule extracted into the rules sheet, and cites it by
 * sheet ID (KPH-..., KPT-...) with the chapter / page so the reader can open the book and check.
 * KPH = K.S. Krishnamurti, "Horary Astrology - KP Advanced Stellar System" (PDF page numbers).
 * KPT = Dr. Arastu Prabhaker, "The Times Horary Astrology" (book page numbers).
 */
object KpRules {

    private fun kph(rule: String, where: String) = Citation("KPH", "$rule, $where", Precision.VERSE)
    private fun kpt(rule: String, where: String) = Citation("KPT", "$rule, $where", Precision.VERSE)

    private val RETRO = kph("KPH-5-0005", "Strength of planets / retrograde, PDF p.87-88")
    private val HOUSE_GROUPS = kph("KPH-7-0008", "House groups, PDF p.151-153")

    /** One category: which cusp's sub lord decides, which houses say yes and no, and where the rule is. */
    private data class Test(
        val cusp: Int,
        val yes: List<Int>,
        val no: List<Int>,
        val what: String,
        val cites: List<Citation>,
    )

    private fun testFor(cat: Category): Test = when (cat) {
        Category.GENERAL, Category.HIDDEN -> Test(11, listOf(1, 11), listOf(5, 8, 12), "fulfilment of the wish",
            listOf(kpt("KPT-10-0003", "Ch. 10, p.76-77"), cite("KP6")))
        Category.MARRIAGE -> Test(7, listOf(2, 7, 11), listOf(1, 6, 10), "marriage",
            listOf(kph("KPH-7-0001", "When is the marriage?, PDF p.136-138")))
        Category.LOVE -> Test(5, listOf(7, 11), listOf(6, 12), "the love affair turning into marriage",
            listOf(kph("KPH-6-0001", "Will my love affairs materialise?, PDF p.110"), kpt("KPT-B-0013", "Part B, cases 17-19, p.119-123")))
        Category.JOB -> Test(6, listOf(2, 6, 10), listOf(1, 5, 9, 12), "getting a job / service",
            listOf(kph("KPH-8-0004", "Press / Spiritual life / Service, PDF p.168"), kph("KPH-7-0009", "Job / Will I earn at all?, PDF p.152-155")))
        Category.CAREER -> Test(11, listOf(2, 6, 10, 11), listOf(5, 8, 12), "promotion",
            listOf(kph("KPH-7-0010", "When will I be promoted?, PDF p.158-160")))
        Category.BUSINESS -> Test(7, listOf(7, 11), listOf(6, 12), "the partnership / deal continuing",
            listOf(kph("KPH-7-0003", "Partnership: will it continue or break?, PDF p.140-142")))
        Category.MONEY -> Test(11, listOf(2, 6, 11), listOf(5, 8, 12), "gain",
            listOf(kph("KPH-6-0006", "Can I gain in lottery? When?, PDF p.121-124")))
        Category.LITIGATION -> Test(11, listOf(2, 6, 11), listOf(5, 8, 12), "winning the case",
            listOf(kph("KPH-6-0006", "Can I gain in lottery? When?, PDF p.121-124"), kpt("KPT-B-0016", "Part B, case 21, p.126-127")))
        Category.LOAN -> Test(6, listOf(2, 6, 11), listOf(5, 8, 12), "getting the loan",
            listOf(kph("KPH-6-0007", "Will I be able to borrow?, PDF p.125-126"), kpt("KPT-B-0017", "Part B, case 22, p.128-129")))
        Category.PROPERTY -> Test(4, listOf(4, 11, 12), listOf(3, 5, 10), "building or buying the property",
            listOf(kph("KPH-5-0013", "Will my 3rd son construct a building?, PDF p.102-103")))
        Category.VEHICLE -> Test(4, listOf(4, 11, 12), listOf(3, 5, 10), "getting the vehicle",
            listOf(kph("KPH-5-0015", "When can I have a vehicle?, PDF p.105-109")))
        Category.EDUCATION -> Test(4, listOf(4, 9, 11), listOf(3, 8, 10), "success in the examination / study",
            listOf(kph("KPH-5-0016", "Will I sit for competitive examination?, PDF p.109-110")))
        Category.CHILDREN -> Test(5, listOf(2, 5, 11), listOf(1, 4, 10), "children",
            listOf(kph("KPH-6-0003", "Any child for me? Who is sterile?, PDF p.111-115")))
        Category.HEALTH -> Test(1, listOf(1, 5, 11), listOf(6, 8, 12), "recovery",
            listOf(kph("KPH-5-0007", "Ailment / Cure when?, PDF p.92-94")))
        Category.TRAVEL -> Test(12, listOf(3, 9, 12), listOf(2, 8, 11), "going abroad / the journey",
            listOf(kph("KPH-7-0007", "Overseas - when?, PDF p.145-151")))
        Category.LOST -> Test(11, listOf(2, 6, 11), listOf(5, 8, 12), "recovering the article",
            listOf(kph("KPH-6-0011", "Theft and recovery, PDF p.132-133")))
    }

    fun findings(c: PrasnaChart, cat: Category): List<Finding> {
        val out = mutableListOf<Finding>()
        val t = testFor(cat)
        out += cuspTest(c, "kp-csl", t.cusp, t.yes, t.no, t.what, t.cites, main = true)

        // Second opinion from the spouse's side for children (11th = 5th from the 7th).
        if (cat == Category.CHILDREN) {
            out += cuspTest(c, "kp-csl-11-children", 11, t.yes, t.no, "children through the spouse (11th = 5th from the 7th)", t.cites, main = false)
        }
        out += Timing.kpTiming(c, t.yes, out.first().weight <= -2)
        categoryExtras(c, cat, out)
        out += prabhakerIndicators(c)
        moonConjunctions(c)?.let { out += it }
        badhaka(c)?.let { out += it }

        val rp = c.rulingPlanets.all()
        val csl = c.kpCusps[t.cusp - 1].subLord
        if (csl in rp || c.p(csl).starLord in rp) {
            val mainW = out.first().weight
            out += Finding("kp-rp", "KP: ruling planets agree",
                "${csl.english} or its star lord is among the ruling planets (${rp.joinToString { it.english }}). What the sub lord shows is confirmed, and the event comes in the period of significators that are also ruling planets.",
                if (mainW >= 0) 1 else -1, SystemTag.KP, listOf(kph("KPH-4-0005", "Ruling planets, PDF p.76-77"), cite("KP6")))
        }
        return out
    }

    private fun isRetro(c: PrasnaChart, p: Planet) = !p.isNode && c.p(p).retrograde
    private fun sig(c: PrasnaChart, p: Planet) = c.kpSignificators.byPlanet[p].orEmpty()

    /** The core KP test: cusp sub lord retrograde / in a retrograde star / signifying yes or no houses. */
    private fun cuspTest(c: PrasnaChart, id: String, h: Int, yes: List<Int>, no: List<Int>, what: String, cites: List<Citation>, main: Boolean): Finding {
        val cusp = c.kpCusps[h - 1]
        val csl = cusp.subLord
        val star = c.p(csl).starLord
        val s = sig(c, csl)
        val yesHit = s.filter { it in yes }.distinct().sorted()
        val noHit = s.filter { it in no }.distinct().sorted()
        val big = if (main) 3 else 1
        var w = when {
            yesHit.isNotEmpty() && noHit.isEmpty() -> big
            yesHit.size > noHit.size -> 1
            yesHit.isEmpty() && noHit.isNotEmpty() -> -big
            noHit.size > yesHit.size -> -1
            else -> 0
        }
        val notes = mutableListOf<String>()
        val allCites = cites.toMutableList()
        if (isRetro(c, star)) {
            w = -big
            notes += "Its star lord ${star.english} is retrograde, and a sub lord in a retrograde star denies the matter."
            allCites += RETRO
        } else if (isRetro(c, csl)) {
            w = minOf(w, 1)
            notes += "${csl.english} is itself retrograde (in a direct star): success only after delay, once it turns direct."
            allCites += RETRO
        }
        val verdict = when {
            w >= 2 -> "promised"
            w == 1 -> "promised with delay or partly"
            w <= -2 -> "denied"
            w == -1 -> "doubtful"
            else -> "not clearly shown"
        }
        return Finding(id, "KP: cusp $h sub lord ${csl.english}: $what $verdict",
            "Cusp $h is at ${cusp.sign.english} ${dms(cusp.longitude)} (star lord ${cusp.starLord.english}, sub lord ${csl.english}). " +
                "${csl.english} is in the star of ${star.english} and signifies houses ${s.distinct().sorted().joinToString().ifEmpty { "none" }}. " +
                "For $what the sub lord must signify ${yes.joinToString()}; ${no.joinToString()} work against it. " +
                "Supporting: ${yesHit.joinToString().ifEmpty { "none" }}; opposing: ${noHit.joinToString().ifEmpty { "none" }}." +
                (if (notes.isEmpty()) "" else " " + notes.joinToString(" ")),
            w, SystemTag.KP, allCites + HOUSE_GROUPS)
    }

    private fun categoryExtras(c: PrasnaChart, cat: Category, out: MutableList<Finding>) {
        val K = SystemTag.KP
        when (cat) {
            Category.MARRIAGE -> {
                val csl = c.kpCusps[6].subLord
                val p = c.p(csl)
                val dual = p.sign.modality == Modality.DUAL || c.p(p.starLord).sign.modality == Modality.DUAL
                val s = sig(c, csl)
                if (dual && (2 in s || 11 in s)) out += Finding("kp-second-marriage", "KP: second marriage indicated",
                    "The 7th sub lord ${csl.english} is in a dual sign or in the star of a planet in a dual sign, and signifies the 2nd or 11th. Krishnamurti reads this as more than one marriage.",
                    0, K, listOf(kph("KPH-5-0010", "Is there second marriage for me?, PDF p.97-98")))
            }
            Category.HEALTH -> {
                val csl = c.kpCusps[0].subLord
                val ss = sig(c, c.p(csl).starLord)
                val bits = mutableListOf<String>()
                var w = 0
                if (6 in ss) { bits += "6th: illness, but not fatal"; w -= 1 }
                if (8 in ss) { bits += "8th: danger or accident"; w -= 1 }
                if (12 in ss) { bits += "12th: long confinement or hospital"; w -= 1 }
                if (bits.isNotEmpty()) out += Finding("kp-health-nature", "KP: nature of the illness",
                    "The 1st cusp sub lord ${csl.english} is in the star of ${c.p(csl).starLord.english}, a significator of the " + bits.joinToString("; ") + ".",
                    w.coerceAtLeast(-2), K, listOf(kph("KPH-5-0007", "Ailment / Cure when?, PDF p.92-94")))
                val c11 = c.kpCusps[10].subLord
                if (6 in sig(c, c.p(c11).starLord)) out += Finding("kp-health-cure", "KP: 11th sub lord tied to the 6th",
                    "The 11th cusp sub lord ${c11.english} is in the star of a 6th-house significator: cure is not promised yet, the ailment continues. Cure comes in the period of 5th and 11th significators.",
                    -1, K, listOf(kph("KPH-8-0005", "Cure - any?, PDF p.169")))
            }
            Category.LOAN -> {
                val c6 = c.kpCusps[5].subLord
                if (c6 == Planet.SATURN) out += Finding("kp-loan-saturn", "KP: Saturn is the 6th sub lord",
                    "Saturn as 6th cusp sub lord brings delay and obstacles, and a smaller sum after stress.", -1, K,
                    listOf(kph("KPH-6-0007", "Will I be able to borrow?, PDF p.125-126"), kpt("KPT-B-0017", "Part B, case 22, p.128-129")))
                val c12 = c.kpCusps[11].subLord
                val repay = !isRetro(c, c12) && !isRetro(c, c.p(c12).starLord)
                out += Finding("kp-loan-repay", "KP: repaying (12th cusp sub lord ${c12.english})",
                    (if (repay) "Direct, in a direct star: the loan will be repaid. " else "Retrograde or in a retrograde star: repaying will be hard. ") +
                        "Manner by the sub lord: " + manner(c12) + ".",
                    0, K, listOf(kph("KPH-6-0008", "Will I be able to clear off loans?, PDF p.126-127")))
            }
            Category.VEHICLE -> {
                val csl = c.kpCusps[3].subLord
                val kind = when (csl) {
                    Planet.VENUS -> "a car or comfortable vehicle"
                    Planet.MARS -> "a motorcycle or machine-like vehicle"
                    Planet.MOON -> "a light vehicle, or one connected with water"
                    Planet.JUPITER, Planet.MERCURY -> "a smaller vehicle"
                    Planet.SATURN -> "an old, second-hand or heavy vehicle"
                    else -> "a vehicle of the kind shown by its star lord ${c.p(csl).starLord.english}"
                }
                out += Finding("kp-vehicle-type", "KP: kind of vehicle", "The 4th cusp sub lord is ${csl.english}: $kind.", 0, K,
                    listOf(kph("KPH-5-0015", "When can I have a vehicle?, PDF p.105-109")))
            }
            Category.LOST -> {
                val c7 = c.kpCusps[6].subLord
                val s = sig(c, c7)
                val who = mapOf(1 to "a household member", 2 to "family", 3 to "a neighbour or younger sibling", 4 to "someone who often visits the house",
                    5 to "someone from the children's circle or an entertainer", 6 to "a servant or open enemy", 8 to "a stranger", 9 to "an outsider",
                    10 to "someone above suspicion or an official", 11 to "a friend or elder brother", 12 to "a professional thief")
                val names = s.distinct().sorted().mapNotNull { who[it] }
                out += Finding("kp-lost-thief", "KP: who took it (7th sub lord ${c7.english})",
                    "${c7.english} signifies houses ${s.distinct().sorted().joinToString()}: " + (names.ifEmpty { listOf("no clear pointer") }).joinToString(", ") + ".",
                    0, K, listOf(kph("KPH-6-0010", "Theft and recovery / Where is the thief?, PDF p.128-129")))
            }
            Category.LITIGATION -> {
                val c12 = c.kpCusps[11].subLord
                val rahu = c.p(Planet.RAHU)
                val jail = c12 == Planet.RAHU && !isRetro(c, rahu.starLord) && sig(c, Planet.RAHU).any { it in listOf(2, 3, 8) }
                out += Finding("kp-jail", if (jail) "KP: imprisonment indicated" else "KP: no imprisonment",
                    if (jail) "The 12th cusp sub lord is Rahu, Rahu is not in a retrograde star, and it signifies 2, 3 or 8: all three conditions for jail are met."
                    else "Jail needs the 12th cusp sub lord to be Rahu, in a direct star, signifying 2, 3 or 8. Here the 12th sub lord is ${c12.english}, so the conditions are not met.",
                    if (jail) -2 else 0, K, listOf(kph("KPH-8-0006", "Is there any imprisonment for me?, PDF p.170-172")))
            }
            else -> Unit
        }
    }

    private fun manner(p: Planet) = when (p) {
        Planet.MARS -> "after pressure or threats from the lender"
        Planet.MOON -> "very quickly"
        Planet.VENUS -> "by compromise and pleasant talk"
        Planet.SUN -> "through government or authority"
        Planet.JUPITER -> "through legal means or elders"
        Planet.MERCURY -> "in instalments"
        Planet.SATURN -> "slowly, and maybe not in full"
        else -> "as shown by its star lord"
    }

    /** Prabhaker's quick yes / no indicators (KPT-10-0003 and KPT-10-0004). */
    private fun prabhakerIndicators(c: PrasnaChart): List<Finding> {
        val out = mutableListOf<Finding>()
        val yesCite = listOf(kpt("KPT-10-0003", "Ch. 10, p.76-77"))
        val noCite = listOf(kpt("KPT-10-0004", "Ch. 10, p.77-78"))
        val c1 = c.kpCusps[0].subLord
        val p1 = c.p(c1)
        val ll = c.lagnaSign.lord
        val pl = c.p(ll)
        val yes = mutableListOf<String>()
        val no = mutableListOf<String>()
        if (p1.kpHouse == 11 && !isRetro(c, c1)) yes += "1st cusp sub lord ${c1.english} is direct in the 11th"
        if (p1.kpHouse == 5) yes += "1st cusp sub lord ${c1.english} is in the 5th"
        if (pl.kpHouse == 11) yes += "Lagna lord ${ll.english} is in the 11th"
        if (pl.kpHouse == 5 && ll != c1) yes += "Lagna lord ${ll.english} is in the 5th"
        val jup = c.vedicAspects[Planet.JUPITER].orEmpty() + c.p(Planet.JUPITER).house
        if (1 in jup) yes += "Jupiter occupies or aspects the Lagna"
        if (c1 in c.rulingPlanets.all()) yes += "1st cusp sub lord ${c1.english} is a ruling planet"

        if (isRetro(c, ll)) no += "Lagna lord ${ll.english} is retrograde"
        if (pl.dignityScore <= -4 && pl.kpHouse != 11) no += "Lagna lord ${ll.english} is debilitated and not in the 11th"
        if (isRetro(c, c1) && p1.kpHouse !in listOf(5, 11)) no += "1st cusp sub lord ${c1.english} is retrograde and not in the 5th or 11th"
        if (pl.kpHouse in listOf(8, 12)) no += "Lagna lord ${ll.english} is in the ${pl.kpHouse}th"
        if (p1.kpHouse in listOf(8, 12) && c1 != ll) no += "1st cusp sub lord ${c1.english} is in the ${p1.kpHouse}th"
        val nodesIn1 = listOf(Planet.RAHU, Planet.KETU).filter { c.p(it).house == 1 }
        if (nodesIn1.isNotEmpty()) no += nodesIn1.joinToString(" and ") { it.english } + " in the Lagna"
        val sat = c.vedicAspects[Planet.SATURN].orEmpty() + c.p(Planet.SATURN).house
        if (1 in sat) no += "Saturn occupies or aspects the Lagna"
        val retroRp = c.rulingPlanets.all().distinct().filter { isRetro(c, it) }
        if (retroRp.size >= 2) no += "several ruling planets are retrograde (${retroRp.joinToString { it.english }})"
        val beneficOnLagna = listOf(Planet.JUPITER, Planet.VENUS, Planet.MERCURY, Planet.MOON).any { p -> 1 in (c.vedicAspects[p].orEmpty() + c.p(p).house) }
        if (!beneficOnLagna) no += "no aspect of Jupiter, Venus, Mercury or the Moon on the Lagna"

        if (yes.isNotEmpty()) out += Finding("kpt-yes", "KP quick check: ${yes.size} yes indicator${if (yes.size > 1) "s" else ""}",
            yes.joinToString("; ") + ".", minOf(2, yes.size), SystemTag.KP, yesCite)
        if (no.isNotEmpty()) out += Finding("kpt-no", "KP quick check: ${no.size} no indicator${if (no.size > 1) "s" else ""}",
            no.joinToString("; ") + ".", -minOf(2, no.size), SystemTag.KP, noCite)
        return out
    }

    private fun moonConjunctions(c: PrasnaChart): Finding? {
        val m = c.p(Planet.MOON).sign
        val withSat = c.p(Planet.SATURN).sign == m
        val withRahu = c.p(Planet.RAHU).sign == m
        if (!withSat && !withRahu) return null
        val bits = mutableListOf<String>()
        val cites = mutableListOf<Citation>()
        if (withSat) { bits += "Moon with Saturn: the matter is long delayed"; cites += kpt("KPT-B-0003", "Part B, case 4, p.91-92") }
        if (withRahu) { bits += "Moon with Rahu: the question may be confused or not sincere"; cites += kpt("KPT-B-0016", "Part B, case 21, p.126-127") }
        return Finding("kpt-moon", "KP: Moon with " + listOfNotNull(if (withSat) "Saturn" else null, if (withRahu) "Rahu" else null).joinToString(" and "),
            bits.joinToString(". ") + ".", if (withSat) -1 else 0, SystemTag.KP, cites)
    }

    /** Badhaka house by the Lagna's modality (information; used for longevity and relatives' questions). */
    private fun badhaka(c: PrasnaChart): Finding? {
        val b = when (c.lagnaSign.modality) { Modality.MOVABLE -> 11; Modality.FIXED -> 9; Modality.DUAL -> 7 }
        val sl = c.kpSignificators.byHouse[b].orEmpty().flatten().distinct()
        return Finding("kp-badhaka", "Badhaka house: ${b}th (${c.lagnaSign.modality.name.lowercase()} Lagna)",
            "For a ${c.lagnaSign.modality.name.lowercase()} Lagna the ${b}th is the badhaka (obstructing) house. Its significators: ${sl.joinToString { it.english }.ifEmpty { "none" }}. With the 2nd and 7th (maraka) they matter in questions on life and on absent relatives.",
            0, SystemTag.KP, listOf(kph("KPH-5-0006", "How long will one live?, PDF p.92-93")))
    }
}

package app.prasna.core

/**
 * Chart-checkable rules from Prasna Marga Part II (Harihara, tr. B.V. Raman), paraphrased.
 * Each finding cites the chapter, stanza and page of Part II (sheet IDs PM2-ch-n).
 * Rules needing the querent's own birth chart, omens or gestures are left to the reader.
 */
object PmPart2 {
    private val K = SystemTag.KERALA
    private fun pm2(id: String, ch: Int, st: String, page: Int) = Citation("PM", "$id, Part II, Ch. $ch, st. $st, p.$page", Precision.VERSE)

    fun findings(c: PrasnaChart, cat: Category, benefic: (Planet) -> Boolean): List<Finding> {
        val out = mutableListOf<Finding>()
        val nine = c.planets.filter { it.planet in Planet.NINE }
        fun inHouse(h: Int) = nine.filter { it.house == h }
        fun aspectsHouse(p: Planet, h: Int) = h in c.vedicAspects[p].orEmpty()
        fun touches(p: Planet, h: Int) = c.p(p).house == h || aspectsHouse(p, h)
        fun malefic(p: Planet) = !benefic(p)
        fun lordOf(h: Int) = c.signOfHouse(h).lord
        fun sameSign(a: Planet, b: Planet) = c.p(a).sign == c.p(b).sign
        val moon = c.p(Planet.MOON)
        val moonAfflicted = nine.any { it.planet != Planet.MOON && it.sign == moon.sign && malefic(it.planet) }

        when (cat) {
            Category.MARRIAGE -> {
                // Ch. 17 st. 15: afflicted Moon in an even house, waning; Moon in the 8th.
                if (moon.house % 2 == 0 && !c.panchanga.moonWaxing && moonAfflicted) out += Finding("pm2-marriage-moon", "Afflicted waning Moon in house ${moon.house}",
                    "The Moon is waning, joined by a malefic and in an even house from the Lagna: Prasna Marga says the marriage will not take place.", -2, K, listOf(pm2("PM2-17-0004", 17, "15", 9)))
                if (moon.house == 8) out += Finding("pm2-marriage-moon8", "Moon in the 8th", "The Moon in the 8th brings obstacles to the marriage.", -1, K, listOf(pm2("PM2-17-0004", 17, "15", 9)))
                // Ch. 17 st. 16: Lagna and 7th lords linked.
                val l1 = lordOf(1); val l7 = lordOf(7)
                val exchange = c.p(l1).sign.lord == l7 && c.p(l7).sign.lord == l1
                val mutualAsp = aspectsHouse(l1, c.p(l7).house) && aspectsHouse(l7, c.p(l1).house)
                val friends = Knowledge.relation(l1, l7) == Relation.FRIEND && Knowledge.relation(l7, l1) == Relation.FRIEND
                val exalted = c.p(l1).dignityScore == Dignity.EXALTED.score || c.p(l7).dignityScore == Dignity.EXALTED.score
                val why = listOfNotNull(if (exchange) "exchange signs" else null, if (mutualAsp) "aspect each other" else null,
                    if (friends) "are mutual friends" else null, if (exalted) "one is exalted" else null)
                if (l1 != l7 && why.isNotEmpty()) out += Finding("pm2-marriage-lords", "Lagna lord ${l1.english} and 7th lord ${l7.english} linked",
                    "They " + why.joinToString(", ") + ": the marriage will take place.", 2, K, listOf(pm2("PM2-17-0005", 17, "16", 9)))
                // Ch. 17 st. 17: afflicted malefics in the 8th; malefics in the 6th.
                val bad8 = inHouse(8).filter { malefic(it.planet) && it.dignityScore < 0 }
                if (bad8.isNotEmpty()) out += Finding("pm2-marriage-8", "Weak malefic in the 8th", bad8.joinToString { it.planet.english } +
                    " in the 8th in a debilitated or enemy sign: the marriage may fall through.", -2, K, listOf(pm2("PM2-17-0006", 17, "17", 10)))
                val m6 = inHouse(6).filter { malefic(it.planet) }
                if (m6.isNotEmpty()) out += Finding("pm2-marriage-6", "Malefics in the 6th", m6.joinToString { it.planet.english } +
                    " in the 6th: the match may fail through illness or quarrels among relatives.", -1, K, listOf(pm2("PM2-17-0006", 17, "17", 10)))
                // Ch. 17 st. 27: Venus and 7th lord in upachayas.
                if (c.p(Planet.VENUS).house in UPACHAYA && c.p(l7).house in UPACHAYA) out += Finding("pm2-marriage-upachaya", "Venus and the 7th lord in upachayas",
                    "Both in 3, 6, 10 or 11: a happy married life with children.", 1, K, listOf(pm2("PM2-17-0011", 17, "27", 16)))
                // Ch. 17 st. 28-31: Mercury, Venus, Jupiter in kendras.
                val bk = listOf(Planet.MERCURY, Planet.VENUS, Planet.JUPITER).filter { c.p(it).house in KENDRA }
                if (bk.size >= 2) out += Finding("pm2-marriage-early", "Benefics in kendras", bk.joinToString { it.english } + " in kendras: an early marriage.", 1, K, listOf(pm2("PM2-17-0012", 17, "28-31", 16)))
                // Ch. 17 st. 40-41: timing by the Moon's transit.
                val minutes = norm360(moon.longitude) * 60.0
                val a = minutes % 800.0
                val cb = Sign.entries[(a * 3 / 200).toInt().coerceIn(0, 11)]
                val d12 = vargaSign(moon.longitude, Varga.D12)
                val nav7 = c.p(l7).navamsa
                out += Finding("pm2-marriage-timing", "When: Moon's transit",
                    "The marriage comes when the Moon transits the Chandrabhilasha sign ${cb.english}, the Moon's dwadasamsa sign ${d12.english} or its trines (${d12.plus(4).english}, ${d12.plus(8).english}), or the navamsa sign of the 7th lord, ${nav7.english}.",
                    0, K, listOf(pm2("PM2-17-0019", 17, "40-41", 22)))
            }
            Category.CHILDREN -> {
                val l5 = lordOf(5)
                val p5 = c.p(l5)
                val m5 = inHouse(5).filter { malefic(it.planet) }
                val beneficOn5 = nine.any { benefic(it.planet) && touches(it.planet, 5) }
                if (m5.isNotEmpty() && !beneficOn5) out += Finding("pm2-child-anapatya", "Malefics in the 5th without benefic aspect",
                    m5.joinToString { it.planet.english } + " in the 5th and no benefic joins or aspects it: a yoga against children (remedies advised).", -2, K, listOf(pm2("PM2-18-0022", 18, "8-10", 27)))
                val goods = mutableListOf<String>()
                if (p5.dignityScore >= 1 && p5.house !in DUSTHANA && nine.any { benefic(it.planet) && it.planet != l5 && (sameSign(it.planet, l5) || aspectsHouse(it.planet, p5.house)) }) goods += "a strong 5th lord ${l5.english} outside 6/8/12 with benefic contact"
                if (p5.house in listOf(1, 5, 7) && nine.none { malefic(it.planet) && it.planet != l5 && sameSign(it.planet, l5) }) goods += "the 5th lord in house ${p5.house} free of malefics"
                val jup = c.p(Planet.JUPITER)
                if (jup.house in listOf(1, 5, 7) && jup.dignityScore >= 0 && nine.none { malefic(it.planet) && aspectsHouse(it.planet, jup.house) }) goods += "Jupiter in house ${jup.house}, unafflicted"
                if (goods.isNotEmpty()) out += Finding("pm2-child-yes", "Children will come", goods.joinToString("; ") + ".", 2, K, listOf(pm2("PM2-18-0025", 18, "17-23", 30)))
                val l1 = lordOf(1)
                val ind = mutableListOf<String>()
                if (p5.house in listOf(1, 5, 7)) ind += "5th lord in house ${p5.house}"
                if (l1 != l5 && (sameSign(l1, l5) || (aspectsHouse(l1, p5.house) && aspectsHouse(l5, c.p(l1).house)) || (c.p(l1).sign.lord == l5 && p5.sign.lord == l1))) ind += "Lagna and 5th lords joined, in mutual aspect or exchange"
                if (jup.house == 1) ind += "Jupiter in the Lagna"
                if (ind.isNotEmpty()) out += Finding("pm2-child-ind", "Children indicated", ind.joinToString("; ") + ".", 1, K, listOf(pm2("PM2-18-0027", 18, "28-30", 32)))
                // Pregnancy (Ch. 18 st. 71-75).
                val preg = mutableListOf<String>()
                val rahu = c.p(Planet.RAHU)
                if (rahu.house == 1 || rahu.sign == c.arudha || rahu.sign == c.tamil?.chatra?.chatra) preg += "Rahu in the Lagna, Arudha or Chatra"
                val fromMoon = listOf(5, 7, 9).map { houseFromLagna(c, moon.sign.plus(it - 1)) }
                if (listOf(5, 7, 9).any { touches(Planet.JUPITER, it) } || fromMoon.any { touches(Planet.JUPITER, it) }) preg += "Jupiter in or aspecting the 5th, 7th or 9th from the Lagna or Moon"
                if (nine.any { it.planet != Planet.MOON && it.sign == moon.sign && benefic(it.planet) }) preg += "the Moon with benefics"
                if (preg.isNotEmpty()) out += Finding("pm2-child-pregnant", "Pregnancy signs", preg.joinToString("; ") + ". If the question is whether she is pregnant, these say yes.", 1, K, listOf(pm2("PM2-18-0045", 18, "71-75", 56)))
                // Sex of the child (Ch. 18 st. 82-98): tally of chart indications.
                var boy = 0; var girl = 0
                if (moon.sign.isOdd) boy++ else girl++
                if (c.lagnaSign.isOdd && c.p(Planet.SUN).sign.isOdd && jup.sign.isOdd && moon.sign.isOdd) boy++
                if (!c.lagnaSign.isOdd && !c.p(Planet.SUN).sign.isOdd && !jup.sign.isOdd && !moon.sign.isOdd) girl++
                if (c.p(Planet.SUN).house in listOf(3, 9, 11) || c.p(Planet.SATURN).house in listOf(3, 9, 11)) boy++
                if (c.p(Planet.SATURN).sign.isOdd && c.p(Planet.SATURN).house != 1) boy++
                if (jup.house in listOf(1, 4, 5, 7, 9, 10)) boy++
                listOf(Planet.SUN, Planet.MARS, Planet.JUPITER).forEach { if (c.p(it).house in listOf(1, 7)) boy++ }
                listOf(Planet.MOON, Planet.MERCURY, Planet.VENUS).forEach { if (c.p(it).house in listOf(1, 7)) girl++ }
                out += Finding("pm2-child-sex", "Boy or girl: $boy male, $girl female indications",
                    "Counting the chart indications Prasna Marga lists (Moon's sign, odd/even signs of Lagna, Sun, Jupiter and Moon, Sun/Saturn in 3/9/11, Saturn in an odd sign, Jupiter in a kendra or trine, planets in the 1st/7th): " +
                        (if (boy > girl) "more point to a boy." else if (girl > boy) "more point to a girl." else "they are even."), 0, K, listOf(pm2("PM2-18-0049", 18, "82-98", 59)))
            }
            Category.TRAVEL -> {
                val ll = lordOf(1); val pl = c.p(ll)
                val yes = mutableListOf<String>()
                if (c.arudha?.modality == Modality.MOVABLE && listOf(4, 8).all { h -> inHouse(h).any { benefic(it.planet) } }) yes += "movable Arudha with benefics in the 4th and 8th"
                val l10 = lordOf(10)
                if (c.p(l10).retrograde && c.p(l10).house == 9) yes += "retrograde 10th lord in the 9th"
                if (pl.dignityScore >= Dignity.MOOLATRIKONA.score) yes += "Lagna lord exalted or in moolatrikona"
                if (inHouse(7).any { it.retrograde && !it.planet.isNode }) yes += "a retrograde planet in the 7th"
                if (pl.retrograde && c.p(Planet.JUPITER).house in KENDRA) yes += "retrograde Lagna lord with Jupiter in a kendra"
                if (moon.house == 8 && nine.none { malefic(it.planet) && it.house in KENDRA }) yes += "Moon in the 8th with kendras free of malefics"
                val no = mutableListOf<String>()
                if (pl.house in listOf(11, 12, 1, 2, 3)) no += "Lagna lord in house ${pl.house}"
                if (nine.any { malefic(it.planet) && it.house in KENDRA }) no += "malefics in kendras"
                val still = pl.house == 6
                out += Finding("pm2-traveller", "If asking about someone away: will they return?",
                    (if (yes.isNotEmpty()) "Return indicated: " + yes.joinToString("; ") + ". " else "") +
                        (if (still) "Lagna lord in the 6th: still on the way. " else "") +
                        (if (no.isNotEmpty()) "Not returning yet: " + no.joinToString("; ") + "." else ""),
                    0, K, listOf(pm2("PM2-27-0004", 27, "39-42", 320)))
            }
            Category.LOST -> {
                val ar = c.arudha
                if (ar != null) out += Finding("pm2-lost-where", "Where it is (Arudha ${ar.english})",
                    "Look ${ar.direction}. Arudha ${ar.modality.name.lowercase()}: " + when (ar.modality) { Modality.MOVABLE -> "far away"; Modality.FIXED -> "near"; Modality.DUAL -> "at middle distance" } +
                        ". Place type: " + (PLACE[ar] ?: "—") + ". Lagna ${c.lagnaSign.modality.name.lowercase()}: " +
                        when (c.lagnaSign.modality) { Modality.MOVABLE -> "it is passing from hand to hand"; Modality.FIXED -> "it is lying in one place"; Modality.DUAL -> "it is next door" } + ".",
                    0, K, listOf(pm2("PM2-29-0003", 29, "10-15", 337)))
                val hide = inHouse(1).mapNotNull { HIDE[it.planet]?.let { s -> "${it.planet.english}: $s" } }
                val mAsp = listOf(Planet.SUN, Planet.MARS, Planet.MERCURY, Planet.JUPITER, Planet.VENUS, Planet.SATURN).filter { aspectsHouse(it, moon.house) }
                val how = mAsp.mapNotNull { MOON_ASP[it] }.distinct()
                if (hide.isNotEmpty() || how.isNotEmpty()) out += Finding("pm2-lost-hide", "Hiding place",
                    (if (hide.isNotEmpty()) "Planet in the Lagna: " + hide.joinToString("; ") + ". " else "") + (if (how.isNotEmpty()) "Moon aspected so the thing is " + how.joinToString(" or ") + "." else ""),
                    0, K, listOf(pm2("PM2-29-0004", 29, "16-21", 339)))
                val lagnaMal = malefic(c.lagnaSign.lord) || inHouse(1).any { malefic(it.planet) } || nine.any { malefic(it.planet) && aspectsHouse(it.planet, 1) }
                val lagnaBen = nine.any { benefic(it.planet) && touches(it.planet, 1) }
                val (w, t) = when {
                    !lagnaMal -> 2 to "The Lagna is wholly benefic: full recovery."
                    lagnaBen -> 0 to "Malefics influence the Lagna but a benefic also aspects it: part recovered, or all much later, or replaced."
                    else -> -2 to "The Lagna is owned, occupied or aspected by malefics with no benefic help: not recovered."
                }
                val soon = (moon.house == 1 && c.panchanga.moonWaxing && (aspectsHouse(Planet.JUPITER, 1) || aspectsHouse(Planet.VENUS, 1))) || inHouse(11).any { benefic(it.planet) }
                out += Finding("pm2-lost-recovery", "Recovery (Prasna Marga)", t + if (soon) " A benefic in the 11th (or a full Moon in the Lagna aspected by Jupiter/Venus): recovered soon." else "",
                    w + if (soon) 1 else 0, K, listOf(pm2("PM2-29-0007", 29, "50-53", 354)))
            }
            Category.LITIGATION -> {
                val merc = c.p(Planet.MERCURY)
                val benOnLagna = nine.any { benefic(it.planet) && aspectsHouse(it.planet, 1) }
                if (merc.house in listOf(3, 6, 9, 12) && benOnLagna) out += Finding("pm2-peace", "Settlement likely",
                    "Mercury in house ${merc.house} with a benefic aspect on the Lagna: the dispute ends in peace or settlement.", 1, K, listOf(pm2("PM2-24-0137", 24, "75-81", 226)))
                val heavy = listOf(Planet.RAHU, Planet.KETU).filter { c.p(it).house == 1 } + listOf(Planet.MARS, Planet.SUN).filter { c.p(it).house == 1 && c.p(it).dignityScore >= 3 }
                if (heavy.isNotEmpty() || Sign.of(c.gulika) == c.lagnaSign) out += Finding("pm2-losses", "Heavy losses indicated",
                    (heavy.map { it.english } + if (Sign.of(c.gulika) == c.lagnaSign) listOf("Gulika") else emptyList()).joinToString() + " on the Lagna: the conflict brings heavy losses.",
                    -1, K, listOf(pm2("PM2-24-0137", 24, "75-81", 226)))
            }
            Category.GENERAL -> {
                val hints = mutableListOf<String>()
                if (listOf(Planet.JUPITER, Planet.MOON).any { c.p(it).house == 1 || c.p(it).sign == c.arudha }) hints += "Jupiter or the Moon in the Lagna or Arudha: the unstated question is about longevity or health"
                if (inHouse(10).any { malefic(it.planet) }) hints += "a malefic in the 10th: the unstated question may be about a theft"
                if (hints.isNotEmpty()) out += Finding("pm2-mooka", "Unspoken question (Mooka Prasna)", hints.joinToString("; ") + ".", 0, K, listOf(pm2("PM2-29-0001", 29, "1-4", 335)))
            }
            else -> Unit
        }
        return out
    }

    private fun houseFromLagna(c: PrasnaChart, s: Sign) = houseFrom(c.lagnaSign, s)

    private val UPACHAYA = setOf(3, 6, 10, 11)
    private val KENDRA = setOf(1, 4, 7, 10)
    private val DUSTHANA = setOf(6, 8, 12)

    private val PLACE = mapOf(
        Sign.ARIES to "pasture", Sign.TAURUS to "cattle shed", Sign.GEMINI to "bedroom", Sign.CANCER to "crevices",
        Sign.LEO to "forest or hills", Sign.SCORPIO to "holes or burial ground", Sign.SAGITTARIUS to "a large house or palace",
        Sign.CAPRICORN to "riverbank", Sign.AQUARIUS to "kitchen or potter's place", Sign.PISCES to "temple",
    )
    private val HIDE = mapOf(
        Planet.JUPITER to "cowshed, teacher's house or temple", Planet.VENUS to "bedroom, garden or water tank",
        Planet.MARS to "kitchen or a carpenter's place", Planet.MOON to "near water", Planet.MERCURY to "a young woman's house",
        Planet.SATURN to "an old woman's house or rubbish",
    )
    private val MOON_ASP = mapOf(
        Planet.SUN to "buried", Planet.MARS to "buried", Planet.MERCURY to "buried",
        Planet.JUPITER to "hung up high", Planet.VENUS to "under water", Planet.SATURN to "lying in the open",
    )
}

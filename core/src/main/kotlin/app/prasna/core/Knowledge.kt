package app.prasna.core

import kotlinx.serialization.Serializable

enum class Dignity(val label: String, val score: Int) {
    EXALTED("Exalted", 5),
    MOOLATRIKONA("Moolatrikona", 4),
    OWN("Own sign", 3),
    FRIEND("Friend's sign", 1),
    NEUTRAL("Neutral sign", 0),
    ENEMY("Enemy's sign", -1),
    DEBILITATED("Debilitated", -4),
    NONE("—", 0),
}

enum class Relation { FRIEND, NEUTRAL, ENEMY }

/** General astrological knowledge with its source. Shown in the app and written to the "Knowledge" sheet tab. */
object Knowledge {

    /** Exaltation sign and deepest degree (BPHS ch. 3). */
    val EXALTATION: Map<Planet, Pair<Sign, Double>> = mapOf(
        Planet.SUN to (Sign.ARIES to 10.0),
        Planet.MOON to (Sign.TAURUS to 3.0),
        Planet.MARS to (Sign.CAPRICORN to 28.0),
        Planet.MERCURY to (Sign.VIRGO to 15.0),
        Planet.JUPITER to (Sign.CANCER to 5.0),
        Planet.VENUS to (Sign.PISCES to 27.0),
        Planet.SATURN to (Sign.LIBRA to 20.0),
    )

    /** Moolatrikona sign and degree range (BPHS ch. 3). */
    val MOOLATRIKONA: Map<Planet, Triple<Sign, Double, Double>> = mapOf(
        Planet.SUN to Triple(Sign.LEO, 0.0, 20.0),
        Planet.MOON to Triple(Sign.TAURUS, 3.0, 30.0),
        Planet.MARS to Triple(Sign.ARIES, 0.0, 12.0),
        Planet.MERCURY to Triple(Sign.VIRGO, 15.0, 20.0),
        Planet.JUPITER to Triple(Sign.SAGITTARIUS, 0.0, 10.0),
        Planet.VENUS to Triple(Sign.LIBRA, 0.0, 15.0),
        Planet.SATURN to Triple(Sign.AQUARIUS, 0.0, 20.0),
    )

    /** Natural (naisargika) friendship, BPHS ch. 3. */
    private val FRIENDS = mapOf(
        Planet.SUN to setOf(Planet.MOON, Planet.MARS, Planet.JUPITER),
        Planet.MOON to setOf(Planet.SUN, Planet.MERCURY),
        Planet.MARS to setOf(Planet.SUN, Planet.MOON, Planet.JUPITER),
        Planet.MERCURY to setOf(Planet.SUN, Planet.VENUS),
        Planet.JUPITER to setOf(Planet.SUN, Planet.MOON, Planet.MARS),
        Planet.VENUS to setOf(Planet.MERCURY, Planet.SATURN),
        Planet.SATURN to setOf(Planet.MERCURY, Planet.VENUS),
    )
    private val ENEMIES = mapOf(
        Planet.SUN to setOf(Planet.VENUS, Planet.SATURN),
        Planet.MOON to emptySet(),
        Planet.MARS to setOf(Planet.MERCURY),
        Planet.MERCURY to setOf(Planet.MOON),
        Planet.JUPITER to setOf(Planet.MERCURY, Planet.VENUS),
        Planet.VENUS to setOf(Planet.SUN, Planet.MOON),
        Planet.SATURN to setOf(Planet.SUN, Planet.MOON, Planet.MARS),
    )

    fun relation(of: Planet, to: Planet): Relation = when {
        FRIENDS[of]?.contains(to) == true -> Relation.FRIEND
        ENEMIES[of]?.contains(to) == true -> Relation.ENEMY
        else -> Relation.NEUTRAL
    }

    fun ownSigns(p: Planet): List<Sign> = Sign.entries.filter { it.lord == p }

    fun dignity(p: Planet, lon: Double): Dignity {
        if (!p.isClassical || p.isNode) return Dignity.NONE
        val s = Sign.of(lon)
        val d = norm360(lon) % 30.0
        val ex = EXALTATION[p]!!
        if (s == ex.first) return Dignity.EXALTED
        if (s == ex.first.plus(6)) return Dignity.DEBILITATED
        val mt = MOOLATRIKONA[p]!!
        if (s == mt.first && d >= mt.second && d < mt.third) return Dignity.MOOLATRIKONA
        if (s.lord == p) return Dignity.OWN
        return when (relation(p, s.lord)) {
            Relation.FRIEND -> Dignity.FRIEND
            Relation.NEUTRAL -> Dignity.NEUTRAL
            Relation.ENEMY -> Dignity.ENEMY
        }
    }

    /** Combustion distance from the Sun in degrees (Surya Siddhanta 9.6-9.9 as usually quoted). */
    fun combustOrb(p: Planet, retro: Boolean): Double? = when (p) {
        Planet.MOON -> 12.0
        Planet.MARS -> 17.0
        Planet.MERCURY -> if (retro) 12.0 else 14.0
        Planet.JUPITER -> 11.0
        Planet.VENUS -> if (retro) 8.0 else 10.0
        Planet.SATURN -> 15.0
        else -> null
    }

    /** Tajika orbs (deeptamsa), Tajika Neelakanthi. */
    fun deeptamsa(p: Planet): Double = when (p) {
        Planet.SUN -> 15.0
        Planet.MOON -> 12.0
        Planet.MARS -> 8.0
        Planet.MERCURY -> 7.0
        Planet.JUPITER -> 9.0
        Planet.VENUS -> 7.0
        Planet.SATURN -> 9.0
        else -> 0.0
    }

    /** Extra full aspects (graha drishti) counted in houses from the planet: all planets aspect the 7th. */
    fun specialAspects(p: Planet): List<Int> = when (p) {
        Planet.MARS -> listOf(4, 7, 8)
        Planet.JUPITER -> listOf(5, 7, 9)
        Planet.SATURN -> listOf(3, 7, 10)
        else -> listOf(7)
    }

    val HOUSE_MEANINGS = listOf(
        "Self, body, health, the querent and the question itself",
        "Wealth, family, speech, food, the right eye, movable property",
        "Siblings, courage, short journeys, messages, neighbours",
        "Mother, home, land, vehicles, education, happiness",
        "Children, intelligence, romance, past merit, mantras, exams",
        "Enemies, disease, debts, litigation, service, theft",
        "Spouse, partner, business, the other party, the thief, travel",
        "Longevity, obstacles, sudden events, death, hidden matters",
        "Father, fortune, dharma, teachers, long journeys",
        "Career, status, authority, actions, government",
        "Gains, income, fulfilment of desires, elder siblings, friends",
        "Losses, expenses, foreign lands, hospitals, sleep, liberation",
    )

    val KARAKAS: Map<Planet, String> = mapOf(
        Planet.SUN to "Soul, father, authority, government, health, the right eye",
        Planet.MOON to "Mind, mother, emotions, fluids, the public, travel by water",
        Planet.MARS to "Courage, siblings, land, energy, injury, police, surgery",
        Planet.MERCURY to "Speech, intellect, trade, writing, friends, maternal uncle",
        Planet.JUPITER to "Wisdom, children, wealth, teacher, husband (for a woman), dharma",
        Planet.VENUS to "Marriage, wife (for a man), comforts, vehicles, art, love",
        Planet.SATURN to "Longevity, servants, delay, sorrow, labour, old age",
        Planet.RAHU to "Foreign matters, deception, sudden events, poison",
        Planet.KETU to "Detachment, spirituality, loss, mysterious matters",
    )

    /**
     * Natural benefic/malefic. Mercury is benefic unless joined by malefics; the Moon is benefic
     * when waxing (bright half). BPHS ch. 3, Phaladeepika.
     */
    fun isNaturalBenefic(p: Planet, moonWaxing: Boolean, mercuryAfflicted: Boolean): Boolean = when (p) {
        Planet.JUPITER, Planet.VENUS -> true
        Planet.MERCURY -> !mercuryAfflicted
        Planet.MOON -> moonWaxing
        else -> false
    }

    /** Facts listed in the app and written to the Google Sheet "Knowledge" tab. */
    fun facts(): List<KnowledgeFact> {
        val out = mutableListOf<KnowledgeFact>()
        for (s in Sign.entries) out += KnowledgeFact(
            "sign-${s.number}", "Signs", "${s.english} (${s.sanskrit}, ${s.tamil}) is ruled by ${s.lord.english}; " +
                "${s.element.name.lowercase()}, ${s.modality.name.lowercase()}, ${s.rising.name.lowercase()} rising, direction ${s.direction}.",
            cite("BJ", "Chapter 1"),
        )
        for ((p, e) in EXALTATION) out += KnowledgeFact(
            "exalt-${p.name}", "Dignity", "${p.english} is exalted in ${e.first.english} (deepest at ${e.second.toInt()}°) and debilitated in ${e.first.plus(6).english}.",
            cite("BPHS", "Chapter 3"),
        )
        for ((p, m) in MOOLATRIKONA) out += KnowledgeFact(
            "mt-${p.name}", "Dignity", "${p.english}'s moolatrikona is ${m.first.english} ${m.second.toInt()}°-${m.third.toInt()}°.",
            cite("BPHS", "Chapter 3"),
        )
        for (p in Planet.SEVEN) {
            val f = FRIENDS[p]!!.joinToString { it.english }
            val e = ENEMIES[p]!!.joinToString { it.english }.ifBlank { "none" }
            val n = Planet.SEVEN.filter { it != p && it !in FRIENDS[p]!! && it !in ENEMIES[p]!! }.joinToString { it.english }
            out += KnowledgeFact("friend-${p.name}", "Friendship", "${p.english}: friends $f; neutral $n; enemies $e.", cite("BPHS", "Chapter 3"))
        }
        for (p in Planet.SEVEN.drop(1)) {
            val o = combustOrb(p, false)!!
            val r = combustOrb(p, true)!!
            out += KnowledgeFact("combust-${p.name}", "Combustion",
                "${p.english} is combust within ${o.toInt()}° of the Sun" + (if (r != o) " (${r.toInt()}° when retrograde)." else "."),
                cite("SS", "Chapter 9"))
        }
        for (p in Planet.SEVEN) out += KnowledgeFact("deeptamsa-${p.name}", "Tajika",
            "${p.english}'s Tajika orb (deeptamsa) is ${deeptamsa(p).toInt()}°.", cite("TN"))
        out += KnowledgeFact("aspect-all", "Aspects", "Every planet fully aspects the 7th house from itself.", cite("BPHS"))
        out += KnowledgeFact("aspect-mars", "Aspects", "Mars also fully aspects the 4th and 8th houses from itself.", cite("BPHS"))
        out += KnowledgeFact("aspect-jup", "Aspects", "Jupiter also fully aspects the 5th and 9th houses from itself.", cite("BPHS"))
        out += KnowledgeFact("aspect-sat", "Aspects", "Saturn also fully aspects the 3rd and 10th houses from itself.", cite("BPHS"))
        out += KnowledgeFact("aspect-tajika", "Tajika",
            "Tajika aspects: conjunction, sextile (3/11) and trine (5/9) are friendly; square (4/10) and opposition (7) are inimical. " +
                "An applying aspect within the mean of both orbs is Ithasala (the matter will happen); a separating one is Easarapha (it has passed).",
            cite("TN"))
        HOUSE_MEANINGS.forEachIndexed { i, m -> out += KnowledgeFact("house-${i + 1}", "Houses", "House ${i + 1}: $m.", cite("PHD")) }
        for ((p, k) in KARAKAS) out += KnowledgeFact("karaka-${p.name}", "Karakas", "${p.english} signifies: $k.", cite("PHD"))
        Nakshatras.NAMES.forEachIndexed { i, n ->
            out += KnowledgeFact("nak-${i + 1}", "Nakshatras",
                "$n (${Nakshatras.TAMIL[i]}), ${dms(i * Nakshatras.SPAN, false)} to ${dms((i + 1) * Nakshatras.SPAN, false)}, lord ${Nakshatras.lord(i).english}.",
                cite("BPHS"))
        }
        out += KnowledgeFact("hora-order", "Hora",
            "Each hora is ruled in the order Saturn, Jupiter, Mars, Sun, Venus, Mercury, Moon; the first hora after sunrise belongs to the day lord.",
            cite("SS"))
        out += KnowledgeFact("gulika", "Gulika",
            "Divide day (or night) into 8 parts; the lords follow the weekday order from the day lord (at night from the 5th lord). Saturn's part gives Gulika/Mandi; the 8th part has no lord.",
            cite("PHD"))
        out += KnowledgeFact("sphuta", "Prasna",
            "Trisphuta = Lagna + Moon + Gulika; Chatusphuta = Trisphuta + Sun; Panchasphuta = Chatusphuta + Rahu (longitudes added, expunging 360°).",
            cite("PM"))
        out += KnowledgeFact("kp-sub", "KP",
            "Each nakshatra (13°20') is divided into 9 subs in proportion to Vimshottari years (out of 120), starting from the star lord. With sign boundaries this gives 249 horary divisions.",
            cite("KP6"))
        out += KnowledgeFact("jk-udhayam", "Jamakkol",
            "Udhayam: the day (sunrise to sunset) and the night are each divided into 12 equal parts. At sunrise the Sun's own sign is rising, shortened by the Sun's progress through it (about 2 minutes per Tamil date); at sunset the count starts from the 7th sign.",
            cite("JKB"))
        out += KnowledgeFact("jk-aarudam", "Jamakkol",
            "Aarudam: every 5 minutes of the clock is one sign, starting from Mesha at minute 0 (12 signs an hour). With a number 1-108, each sign holds 9 numbers (padas).",
            cite("JKB"))
        out += KnowledgeFact("jk-veedhi", "Jamakkol",
            "Surya veedhi: Sun in Rishabha to Simha = Mesha veedhi; Sun in Kanni, Thula, Meena, Mesha = Rishabha veedhi; Sun in Vrischika to Kumbha = Mithuna veedhi.",
            cite("JKB"))
        out += KnowledgeFact("jk-kavippu", "Jamakkol",
            "Kavippu: count from Aarudam to the veedhi sign; the same count from Udhayam gives Kavippu. Kavippu on Udhayam is the strongest denial; in the house of the question it denies that matter.",
            cite("JKG"))
        out += KnowledgeFact("jk-jama", "Jamakkol",
            "Jama grahas, in fixed order: Sun, Mars, Jupiter, Mercury, Venus, Saturn, Moon, Snake. Each stands 45° from the next and the ring moves backward one 45° step every 1½-hour jamam.",
            cite("RVL"))
        out += KnowledgeFact("pm-chatra", "Prasna",
            "Vithi rasi follows the Sun as in the Surya veedhi table. Chatra: as far as the Udaya lagna is from the Arudha, so far is the Chatra from the Vithi rasi.",
            cite("PM"))
        out += KnowledgeFact("pp-yama", "Pancha Pakshi",
            "The day and the night each have 5 yamas (about 2 h 24 min). In each yama a bird is Ruling, Eating, Walking, Sleeping or Dying; each yama has 5 sub-periods, the first matching the main activity, the rest following Ruling, Eating, Walking, Sleeping, Dying.",
            cite("PPK"))
        return out
    }
}

@Serializable
data class KnowledgeFact(val id: String, val topic: String, val statement: String, val citation: Citation)

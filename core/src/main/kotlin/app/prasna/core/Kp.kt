package app.prasna.core

import kotlinx.serialization.Serializable

/** Krishnamurti Paddhati star/sub/sub-sub lords and the 249 horary divisions (KP Reader VI). */
object Kp {

    /** Lords at each level: [star, sub, subSub]. */
    fun lords(lon: Double): List<Planet> {
        val l = norm360(lon)
        val nak = Nakshatras.index(l)
        val star = Nakshatras.lord(nak)
        var pos = l - nak * Nakshatras.SPAN
        val sub = divide(star, Nakshatras.SPAN, pos)
        pos = sub.second
        val subSub = divide(sub.first, sub.third, pos)
        return listOf(star, sub.first, subSub.first)
    }

    /** Split [span] degrees starting at [startLord] in Vimshottari proportion; returns (lord, offsetInPart, partSpan). */
    private fun divide(startLord: Planet, span: Double, offset: Double): Triple<Planet, Double, Double> {
        val start = Planet.VIMSHOTTARI.indexOf(startLord)
        var acc = 0.0
        for (i in 0 until 9) {
            val p = Planet.VIMSHOTTARI[(start + i) % 9]
            val w = span * p.vimshottariYears / 120.0
            if (offset < acc + w || i == 8) return Triple(p, offset - acc, w)
            acc += w
        }
        error("unreachable")
    }

    @Serializable
    data class HoraryDivision(val number: Int, val start: Double, val end: Double, val signLord: Planet, val starLord: Planet, val subLord: Planet)

    /** The 249 divisions: 243 subs, with the 6 that straddle a sign boundary split in two. */
    val DIVISIONS: List<HoraryDivision> by lazy {
        val out = mutableListOf<HoraryDivision>()
        var n = 1
        for (nak in 0 until 27) {
            val star = Nakshatras.lord(nak)
            val startIdx = Planet.VIMSHOTTARI.indexOf(star)
            var a = nak * Nakshatras.SPAN
            for (i in 0 until 9) {
                val p = Planet.VIMSHOTTARI[(startIdx + i) % 9]
                val b = a + Nakshatras.SPAN * p.vimshottariYears / 120.0
                val boundary = (Math.floor(a / 30.0) + 1) * 30.0
                if (b > boundary + 1e-9 && a < boundary - 1e-9) {
                    out += HoraryDivision(n++, a, boundary, Sign.of(a).lord, star, p)
                    out += HoraryDivision(n++, boundary, b, Sign.of(boundary).lord, star, p)
                } else {
                    out += HoraryDivision(n++, a, b, Sign.of(a).lord, star, p)
                }
                a = b
            }
        }
        out
    }
}

@Serializable
data class KpCusp(val house: Int, val longitude: Double, val sign: Sign, val starLord: Planet, val subLord: Planet, val subSubLord: Planet)

@Serializable
data class KpSignificators(
    /** House -> planets, strongest level first: in star of occupants, occupants, in star of owner, owner. */
    val byHouse: Map<Int, List<List<Planet>>>,
    /** Planet -> houses it signifies (through its star lord first, then itself). */
    val byPlanet: Map<Planet, List<Int>>,
)

@Serializable
data class RulingPlanets(
    val dayLord: Planet,
    val moonStarLord: Planet,
    val moonSignLord: Planet,
    val lagnaStarLord: Planet,
    val lagnaSignLord: Planet,
    val moonSubLord: Planet,
    val lagnaSubLord: Planet,
) {
    fun all(): List<Planet> = listOf(lagnaSubLord, lagnaStarLord, lagnaSignLord, moonSubLord, moonStarLord, moonSignLord, dayLord).distinct()
}

object KpAnalysis {
    /** House (1-12) a longitude falls in, given 12 cusp longitudes. */
    fun houseOf(lon: Double, cusps: List<Double>): Int {
        for (i in 0 until 12) {
            val a = cusps[i]
            val b = cusps[(i + 1) % 12]
            val span = norm360(b - a)
            if (norm360(lon - a) < span) return i + 1
        }
        return 1
    }

    fun significators(planetLons: Map<Planet, Double>, cusps: List<Double>): KpSignificators {
        val occupied = planetLons.mapValues { houseOf(it.value, cusps) }
        val owned: Map<Planet, List<Int>> = Planet.SEVEN.associateWith { p ->
            (1..12).filter { h -> Sign.of(cusps[h - 1]).lord == p }
        }
        val starLord = planetLons.mapValues { Kp.lords(it.value)[0] }
        val byHouse = (1..12).associateWith { h ->
            val occupants = occupied.filter { it.value == h }.keys.toList()
            val owner = Sign.of(cusps[h - 1]).lord
            val inStarOfOcc = starLord.filter { it.value in occupants }.keys.toList()
            val inStarOfOwner = starLord.filter { it.value == owner }.keys.toList()
            listOf(inStarOfOcc, occupants, inStarOfOwner, listOf(owner))
        }
        // Nodes act as agents of the lord of the sign they occupy (KP Reader I).
        fun basic(p: Planet): List<Int> {
            val own = listOfNotNull(occupied[p]) + (owned[p] ?: emptyList())
            if (!p.isNode) return own
            val lord = Sign.of(planetLons[p] ?: return own).lord
            return own + listOfNotNull(occupied[lord]) + (owned[lord] ?: emptyList())
        }
        val byPlanet = planetLons.keys.associateWith { p ->
            (basic(starLord[p]!!) + basic(p)).distinct()
        }
        return KpSignificators(byHouse, byPlanet)
    }
}

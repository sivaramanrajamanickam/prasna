package app.prasna.core

import kotlinx.serialization.Serializable

/**
 * Ashtakavarga (BPHS Ch. 66; Prasna Marga Part II, Ch. 32). For each of the seven planets, the
 * eight contributors (Sun..Saturn and the Lagna) give a bindu to fixed houses counted from themselves.
 * Totals: Sun 48, Moon 49, Mars 39, Mercury 54, Jupiter 56, Venus 52, Saturn 39; Sarvashtakavarga 337.
 */
@Serializable
data class AshtakavargaChart(
    /** Planet -> 12 bitmasks (Aries..Pisces); bit i set when contributor [Ashtakavarga.CONTRIBUTORS][i] gave a bindu. */
    val masks: Map<Planet, List<Int>>,
) {
    fun bindus(p: Planet, s: Sign): Int = Integer.bitCount(masks[p]!![s.ordinal])
    fun bav(p: Planet): List<Int> = masks[p]!!.map { Integer.bitCount(it) }
    val sav: List<Int> get() = (0 until 12).map { i -> Planet.SEVEN.sumOf { Integer.bitCount(masks[it]!![i]) } }
    fun gave(p: Planet, s: Sign, contributorIndex: Int) = (masks[p]!![s.ordinal] shr contributorIndex) and 1 == 1
}

object Ashtakavarga {
    /** Contributor order; index 7 is the Lagna. Also the kakshya order is different, see [KAKSHYA]. */
    val CONTRIBUTORS = listOf("Sun", "Moon", "Mars", "Mercury", "Jupiter", "Venus", "Saturn", "Lagna")

    /** Benefic houses from each contributor (Sun, Moon, Mars, Mercury, Jupiter, Venus, Saturn, Lagna). */
    val TABLES: Map<Planet, List<List<Int>>> = mapOf(
        Planet.SUN to listOf(
            listOf(1, 2, 4, 7, 8, 9, 10, 11), listOf(3, 6, 10, 11), listOf(1, 2, 4, 7, 8, 9, 10, 11), listOf(3, 5, 6, 9, 10, 11, 12),
            listOf(5, 6, 9, 11), listOf(6, 7, 12), listOf(1, 2, 4, 7, 8, 9, 10, 11), listOf(3, 4, 6, 10, 11, 12)),
        Planet.MOON to listOf(
            listOf(3, 6, 7, 8, 10, 11), listOf(1, 3, 6, 7, 10, 11), listOf(2, 3, 5, 6, 9, 10, 11), listOf(1, 3, 4, 5, 7, 8, 10, 11),
            listOf(1, 4, 7, 8, 10, 11, 12), listOf(3, 4, 5, 7, 9, 10, 11), listOf(3, 5, 6, 11), listOf(3, 6, 10, 11)),
        Planet.MARS to listOf(
            listOf(3, 5, 6, 10, 11), listOf(3, 6, 11), listOf(1, 2, 4, 7, 8, 10, 11), listOf(3, 5, 6, 11),
            listOf(6, 10, 11, 12), listOf(6, 8, 11, 12), listOf(1, 4, 7, 8, 9, 10, 11), listOf(1, 3, 6, 10, 11)),
        Planet.MERCURY to listOf(
            listOf(5, 6, 9, 11, 12), listOf(2, 4, 6, 8, 10, 11), listOf(1, 2, 4, 7, 8, 9, 10, 11), listOf(1, 3, 5, 6, 9, 10, 11, 12),
            listOf(6, 8, 11, 12), listOf(1, 2, 3, 4, 5, 8, 9, 11), listOf(1, 2, 4, 7, 8, 9, 10, 11), listOf(1, 2, 4, 6, 8, 10, 11)),
        Planet.JUPITER to listOf(
            listOf(1, 2, 3, 4, 7, 8, 9, 10, 11), listOf(2, 5, 7, 9, 11), listOf(1, 2, 4, 7, 8, 10, 11), listOf(1, 2, 4, 5, 6, 9, 10, 11),
            listOf(1, 2, 3, 4, 7, 8, 10, 11), listOf(2, 5, 6, 9, 10, 11), listOf(3, 5, 6, 12), listOf(1, 2, 4, 5, 6, 7, 9, 10, 11)),
        Planet.VENUS to listOf(
            listOf(8, 11, 12), listOf(1, 2, 3, 4, 5, 8, 9, 11, 12), listOf(3, 5, 6, 9, 11, 12), listOf(3, 5, 6, 9, 11),
            listOf(5, 8, 9, 10, 11), listOf(1, 2, 3, 4, 5, 8, 9, 10, 11), listOf(3, 4, 5, 8, 9, 10, 11), listOf(1, 2, 3, 4, 5, 8, 9, 11)),
        Planet.SATURN to listOf(
            listOf(1, 2, 4, 7, 8, 10, 11), listOf(3, 6, 11), listOf(3, 5, 6, 10, 11, 12), listOf(6, 8, 9, 10, 11, 12),
            listOf(5, 6, 11, 12), listOf(6, 11, 12), listOf(3, 5, 6, 11), listOf(1, 3, 4, 6, 10, 11)),
    )
    val TOTALS = mapOf(Planet.SUN to 48, Planet.MOON to 49, Planet.MARS to 39, Planet.MERCURY to 54, Planet.JUPITER to 56, Planet.VENUS to 52, Planet.SATURN to 39)

    /** Kakshya lords of the eight 3°45' parts of a sign, as contributor indices: Saturn, Jupiter, Mars, Sun, Venus, Mercury, Moon, Lagna. */
    val KAKSHYA = listOf(6, 4, 2, 0, 5, 3, 1, 7)

    /** [signs]: sign of Sun..Saturn (7) then the Lagna. */
    fun compute(signs: List<Sign>): AshtakavargaChart {
        require(signs.size == 8)
        val masks = Planet.SEVEN.associateWith { p ->
            val m = IntArray(12)
            TABLES[p]!!.forEachIndexed { ci, houses -> houses.forEach { h -> m[signs[ci].plus(h - 1).ordinal] = m[signs[ci].plus(h - 1).ordinal] or (1 shl ci) } }
            m.toList()
        }
        return AshtakavargaChart(masks)
    }

    fun of(c: PrasnaChart): AshtakavargaChart = compute(Planet.SEVEN.map { c.p(it).sign } + c.lagnaSign)

    fun kakshyaIndex(lon: Double): Int = ((norm360(lon) % 30.0) / 3.75).toInt().coerceIn(0, 7)
}

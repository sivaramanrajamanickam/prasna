package app.prasna.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HousesTest {
    private val kl = Place("Kuala Lumpur", 3.139, 101.6869, "Asia/Kuala_Lumpur")

    @Test fun twelveHousesAllCited() {
        for (t in listOf(1765562400000L, 1781000000000L, 1800000000000L)) {
            val c = ChartBuilder.build(t, kl, CalcSettings())
            val hs = Houses.analyse(c)
            assertEquals(12, hs.size)
            hs.forEach { h ->
                assertTrue(h.lines.any { it.text.startsWith("Lord ") })
                assertTrue(h.lines.any { it.text.startsWith("Sarvashtakavarga") })
                h.lines.forEach { assertTrue(it.citation.sourceId.isNotEmpty()) }
            }
            // Every one of the nine planets appears as an occupant exactly once.
            assertEquals(9, hs.sumOf { h -> h.lines.count { Regex("^[A-Z][a-z]+ here").containsMatchIn(it.text) } })
            for (cat in Category.entries) {
                val k = Houses.keyPoints(c, cat)
                assertTrue(k.any { it.title.startsWith("Lagna ") })
                assertTrue(k.any { it.title.startsWith("Mandi") })
                assertTrue(k.any { it.title.startsWith("Atmakaraka") })
                assertTrue(k.any { it.title.startsWith("Marakas") })
            }
        }
    }
}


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


class HiddenQuestionTest {
    @Test fun ranksTopics() {
        val kl = Place("Kuala Lumpur", 3.139, 101.6869, "Asia/Kuala_Lumpur")
        for (t in listOf(1765562400000L, 1781000000000L, 1800000000000L)) {
            val c = ChartBuilder.build(t, kl, CalcSettings())
            val r = HiddenQuestion.analyse(c)
            assertTrue(r.ranked.isNotEmpty())
            assertTrue(r.findings.first().id == "hq-summary")
            r.findings.forEach { assertTrue(it.citations.isNotEmpty()) }
            val ev = RuleEngine.evaluate(c, Category.HIDDEN)
            assertTrue(ev.findings.any { it.id == "hq-kind" })
            val me = NatalInfo.of(BirthProfile("p1", "Siva", 450000000000L, kl, "M", ""), CalcSettings())
            val r2 = HiddenQuestion.analyse(c, QueryContext(querent = me))
            assertTrue(r2.findings.any { it.id == "hq-dasa" })
        }
    }
}

class SignificationsTest {
    @Test fun everyAreaAnalysed() {
        val kl = Place("Kuala Lumpur", 3.139, 101.6869, "Asia/Kuala_Lumpur")
        val c = ChartBuilder.build(1765562400000L, kl, CalcSettings())
        val m = Significations.summary(c)
        assertEquals(12, m.size)
        (1..12).forEach { assertTrue("house $it has areas", m[it]!!.isNotEmpty()) }
        Significations.ALL.forEach { s ->
            listOf(s.fire, s.saturn, s.nodes, s.good).forEach { assertTrue("${s.id} sign", it.startsWith("+") || it.startsWith("-")) }
        }
        for (cat in Category.entries) Significations.forCategory(cat).forEach { assertTrue("$cat $it", Significations.byId(it) != null) }
        val mother = Significations.analyse(c, Significations.byId("mother")!!)
        assertTrue(mother.lines.any { it.citation.location.contains("st. 22-25") })
        assertTrue(RuleEngine.evaluate(c, Category.JOB).findings.any { it.id == "hq-summary" })
    }
}

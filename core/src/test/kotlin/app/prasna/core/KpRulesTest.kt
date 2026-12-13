package app.prasna.core

import org.junit.Assert.assertTrue
import org.junit.Test

class KpRulesTest {
    private val kl = Place("Kuala Lumpur", 3.139, 101.6869, "Asia/Kuala_Lumpur")

    /** Every category yields a KP cusp test, and every KP / Kerala finding names a page-level source. */
    @Test fun everyCategoryCitesItsRule() {
        val times = listOf(1765562400000L, 1781000000000L, 1790000000000L, 1800000000000L)
        for (t in times) {
            val c = ChartBuilder.build(t, kl, CalcSettings())
            for (cat in Category.entries) {
                val ev = RuleEngine.evaluate(c, cat)
                val kp = ev.findings.filter { it.system == SystemTag.KP }
                assertTrue("$cat has kp-csl", kp.any { it.id == "kp-csl" })
                assertTrue("$cat badhaka", kp.any { it.id == "kp-badhaka" })
                kp.forEach { f -> assertTrue("${f.id} cites", f.citations.isNotEmpty()) }
                kp.filter { it.id.startsWith("kpt-") || it.id == "kp-csl" }.forEach { f ->
                    assertTrue("${f.id} cites KPH/KPT page", f.citations.any { (it.sourceId == "KPH" || it.sourceId == "KPT") && it.location.contains("p.") })
                }
                if (cat == Category.HEALTH) assertTrue(ev.findings.any { it.id == "pm-prana-deha-mrityu" })
                if (cat == Category.LITIGATION) assertTrue(kp.any { it.id == "kp-jail" })
                if (cat == Category.LOAN) assertTrue(kp.any { it.id == "kp-loan-repay" })
            }
        }
        assertTrue(Sources.get("KPH") != null && Sources.get("KPT") != null)
    }

    @Test fun printSample() {
        val c = ChartBuilder.build(1765562400000L, kl, CalcSettings())
        val ev = RuleEngine.evaluate(c, Category.HEALTH)
        ev.findings.filter { it.system == SystemTag.KP || it.id.startsWith("pm-") }
            .forEach { println("[${it.weight}] ${it.title}: ${it.detail}  <- ${it.citations.joinToString { c2 -> c2.sourceId + " " + c2.location }}") }
        println(ev.kpVerdict)
    }
}

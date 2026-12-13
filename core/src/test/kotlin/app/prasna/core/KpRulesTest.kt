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
                ev.findings.filter { it.id.startsWith("pm2-") || it.id.startsWith("pm-") }.forEach { f ->
                    assertTrue("${f.id} cites PM page", f.citations.any { it.sourceId == "PM" && it.location.contains("p.") })
                }
                if (cat == Category.MARRIAGE) assertTrue(ev.findings.any { it.id == "pm2-marriage-timing" })
                if (cat == Category.LOST) assertTrue(ev.findings.any { it.id == "pm2-lost-recovery" })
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

class TimingTest {
    @Test fun vimshottariSumsTo120Years() {
        val spans = Vimshottari.dasas(0.0, 0L, 120 * Vimshottari.YEAR_MS, 9)
        assertTrue(spans.first().dasa == Planet.KETU)
        val total = (spans.last().endMillis - spans.first().startMillis) / Vimshottari.YEAR_MS
        assertTrue(kotlin.math.abs(total - 120.0) < 1e-6)
        val ant = Vimshottari.antaras(0.0, 0L, 0L, (7 * Vimshottari.YEAR_MS).toLong())
        assertTrue(ant.size == 81) // Ketu dasa: 9 bhuktis x 9 antaras
        assertTrue(ant.zipWithNext().all { (a, b) -> kotlin.math.abs(a.endMillis - b.startMillis) <= 1 })
    }

    @Test fun timingAndSutrasAppear() {
        val kl = Place("Kuala Lumpur", 3.139, 101.6869, "Asia/Kuala_Lumpur")
        val c = ChartBuilder.build(1765562400000L, kl, CalcSettings())
        val ev = RuleEngine.evaluate(c, Category.JOB)
        listOf("kp-timing", "pm-trisphuta-dasa").forEach { id -> assertTrue(id, ev.findings.any { it.id == id }) }
        (ev.findings + RuleEngine.evaluate(c, Category.MARRIAGE).findings + RuleEngine.evaluate(c, Category.CHILDREN).findings + RuleEngine.evaluate(c, Category.LOST).findings).filter { it.id.startsWith("pm2") || it.id in setOf("kp-timing", "pm-trisphuta-dasa", "pm-sutras") }.forEach { println("${it.title}: ${it.detail}") }
    }
}

class ContextRulesTest {
    @Test fun profilesOmensAndMatching() {
        val kl = Place("Kuala Lumpur", 3.139, 101.6869, "Asia/Kuala_Lumpur")
        val a = NatalInfo.of(BirthProfile("1", "Siva", 315000000000L, kl, "M"), CalcSettings())
        val b = NatalInfo.of(BirthProfile("2", "Partner", 400000000000L, kl, "F"), CalcSettings())
        val c = ChartBuilder.build(1765562400000L, kl, CalcSettings())
        val ctx = QueryContext(a, b, listOf("m-touch-good", "place-good"), Breath.LEFT)
        val ev = RuleEngine.evaluate(c, Category.MARRIAGE, ctx)
        listOf("natal-moment", "pm-sutra-nakshatra", "natal-transits", "match-gana", "match-rasi", "match-dina", "match-rajju", "match-yoni", "match-vasya", "match-summary", "match-av", "match-gotra", "match-pakshi", "match-varna", "av-transits", "av-sav", "omen-m-touch-good", "breath").forEach { id ->
            assertTrue(id, ev.findings.any { it.id == id })
        }
        ev.findings.filter { it.id.startsWith("match") || it.id.startsWith("natal") || it.id.startsWith("omen") || it.id == "breath" || it.id == "pm-sutra-nakshatra" }
            .forEach { println("[${it.weight}] ${it.title}: ${it.detail}") }
        assertTrue(Omens.ALL.map { it.id }.toSet().size == Omens.ALL.size)
    }
}

class AshtakavargaTest {
    @Test fun totalsAndSav() {
        Ashtakavarga.TABLES.forEach { (p, t) -> org.junit.Assert.assertEquals(p.name, Ashtakavarga.TOTALS[p], t.sumOf { it.size }) }
        val kl = Place("Kuala Lumpur", 3.139, 101.6869, "Asia/Kuala_Lumpur")
        val c = ChartBuilder.build(1765562400000L, kl, CalcSettings())
        val av = Ashtakavarga.of(c)
        org.junit.Assert.assertEquals(337, av.sav.sum())
        Planet.SEVEN.forEach { org.junit.Assert.assertEquals(Ashtakavarga.TOTALS[it], av.bav(it).sum()) }
        println("SAV " + av.sav)
    }
}

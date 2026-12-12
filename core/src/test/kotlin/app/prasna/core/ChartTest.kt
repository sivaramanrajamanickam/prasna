package app.prasna.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChartTest {
    private val kl = Place("Kuala Lumpur", 3.139, 101.6869, "Asia/Kuala_Lumpur")

    @Test fun kpDivisionsAre249() {
        assertEquals(249, Kp.DIVISIONS.size)
        assertEquals(0.0, Kp.DIVISIONS.first().start, 1e-9)
        assertEquals(360.0, Kp.DIVISIONS.last().end, 1e-6)
    }

    @Test fun navamsaBasics() {
        assertEquals(Sign.ARIES, vargaSign(1.0, Varga.D9))
        assertEquals(Sign.CAPRICORN, vargaSign(31.0, Varga.D9)) // Taurus 1° -> Capricorn
        assertEquals(Sign.LIBRA, vargaSign(61.0, Varga.D9)) // Gemini 1° -> Libra
        assertEquals(Sign.SAGITTARIUS, vargaSign(29.9, Varga.D9)) // Aries last navamsa
    }

    @Test fun buildChart() {
        val c = ChartBuilder.build(1765562400000L, kl, CalcSettings()) // 2025-12-12 18:00 UTC
        println("Lagna ${c.lagnaSign} ${dms(c.lagna)}  ayan ${dms(c.ayanamsa, false)}")
        c.planets.forEach { println("${it.planet} ${it.sign} ${it.degreeText} h${it.house} ${it.nakshatraName}-${it.pada} ${it.starLord}/${it.subLord} ${it.dignity} R=${it.retrograde} C=${it.combust}") }
        println(c.panchanga)
        println("Gulika variants: " + c.gulikaVariants.mapValues { dms(it.value, false) })
        c.kpCusps.forEach { println("cusp ${it.house} ${it.sign} ${dms(it.longitude)} ${it.starLord}/${it.subLord}") }
        println("RP " + c.rulingPlanets)
        c.tajikaAspects.forEach { println(it) }
        c.yogas.forEach { println(it.name) }
        val (f, v, kv) = RuleEngine.evaluate(c, Category.MARRIAGE)
        f.forEach { println("[${it.weight}] ${it.title}: ${it.detail}") }
        println(v); println(kv)
        assertTrue(c.planets.size == 12)
        val withNo = ChartBuilder.build(1765562400000L, kl, CalcSettings(), kpNumber = 1)
        assertEquals(0.0, withNo.kpCusps[0].longitude, 0.01)
    }

    @Test fun guessCategory() {
        assertEquals(Category.MARRIAGE, Category.guess("Will I marry her this year?"))
        assertEquals(Category.LOST, Category.guess("I lost my ring"))
    }
}

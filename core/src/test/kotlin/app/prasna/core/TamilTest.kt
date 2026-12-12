package app.prasna.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class TamilTest {
    @Test fun kavippuMatchesWorkedExamples() {
        // jamakkolarudam.blogspot.com, three worked examples.
        assertEquals(Sign.SCORPIO, Tamil.kavippu(Sign.CANCER, Sign.CAPRICORN, Tamil.vithi(Sign.LIBRA)))
        assertEquals(Sign.ARIES, Tamil.kavippu(Sign.VIRGO, Sign.SCORPIO, Tamil.vithi(Sign.CAPRICORN)))
        assertEquals(Sign.GEMINI, Tamil.kavippu(Sign.GEMINI, Sign.ARIES, Tamil.vithi(Sign.TAURUS)))
    }

    @Test fun aarudamByMinuteAndNumber() {
        assertEquals(Sign.LEO, Tamil.aarudam(23, null))   // 7:23
        assertEquals(Sign.CANCER, Tamil.aarudam(19, null)) // 3:19
        assertEquals(Sign.PISCES, Tamil.aarudam(57, null)) // 5:57
        assertEquals(Sign.ARIES, Tamil.aarudam(0, 9))
        assertEquals(Sign.TAURUS, Tamil.aarudam(0, 10))
        assertEquals(Sign.PISCES, Tamil.aarudam(0, 108))
    }

    @Test fun udhayamMatchesBlogExample() {
        // Aavani 5: sunrise 06:16, sunset 18:35, Sun ~4.8° into Leo (10-minute correction); 14:43 -> Mesha.
        val z = ZoneId.of("Asia/Kolkata")
        fun ms(h: Int, m: Int) = LocalDateTime.of(2026, 8, 21, h, m).atZone(z).toInstant().toEpochMilli()
        val sun = Tamil.SunTimesLite(ms(6, 16), ms(18, 35), ms(6, 16) + 86_400_000L)
        val sunSid = 120.0 + 4.8
        assertEquals(Sign.ARIES, Tamil.udhayam(ms(14, 43), sun, sunSid).first)
        assertEquals(Sign.LEO, Tamil.udhayam(ms(7, 0), sun, sunSid).first)
        assertEquals(Sign.VIRGO, Tamil.udhayam(ms(7, 15), sun, sunSid).first)
    }

    @Test fun chatraMatchesExample() {
        // Arudha 11 signs from the Ascendant (counting from Arudha), Sun in Taurus -> Aries vithi -> Aquarius.
        val arudha = Sign.CANCER
        val udaya = arudha.plus(10)
        assertEquals(Sign.AQUARIUS, Tamil.chatra(udaya, arudha, Tamil.vithi(Sign.TAURUS)))
    }

    @Test fun shuklaTablesAreLatinSquares() {
        for (wd in 0..6) for (day in listOf(true, false)) {
            val t = Tamil.shuklaTable(wd, day)
            t.forEach { assertEquals(5, it.toSet().size) }
            for (y in 0..4) assertEquals("wd=$wd day=$day yama=$y", 5, t.map { it[y] }.toSet().size)
        }
    }

    @Test fun jamaGrahasRing() {
        val z = "Asia/Kuala_Lumpur"
        val t = LocalDateTime.of(2026, 12, 13, 6, 0).atZone(ZoneId.of(z)).toInstant().toEpochMilli() // Sunday
        val g = Tamil.jamaGrahas(t, z)
        assertEquals(Planet.SUN, g[0].planet)
        assertEquals(0.0, g[0].longitude, 1e-6)
        assertEquals(Planet.MARS, g[1].planet)
        assertEquals(315.0, g[1].longitude, 1e-6)
        val later = Tamil.jamaGrahas(t + 90 * 60_000L, z)
        assertEquals(315.0, later[0].longitude, 1e-6)
    }

    @Test fun chartHasTamil() {
        val c = ChartBuilder.build(1_765_562_400_000L, Place("Kuala Lumpur", 3.139, 101.687, "Asia/Kuala_Lumpur"), CalcSettings(), Sign.ARIES, null, 42)
        val t = assertNotNull(c.tamil); val jk = c.tamil!!.jamakkol!!
        assertEquals(Sign.LEO, jk.aarudam)
        assertNotNull(c.tamil.chatra.chatra)
        val e = RuleEngine.evaluate(c, Category.MARRIAGE)
        println(e.findings.filter { it.system == SystemTag.TAMIL || it.id.startsWith("pm-") }.joinToString("\n") { "${it.weight} ${it.title} :: ${it.detail}" })
        println(e.tamilVerdict)
    }
}

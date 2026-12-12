package app.prasna.core

import org.junit.Assert.assertEquals
import org.junit.Test

class EphemerisTest {
    @Test fun lahiriAyanamsa2026() {
        // 1 Jan 2026 00:00 UT. Published Lahiri (true) value is about 24°13'.
        val t = Ephemeris.time(1767225600000L)
        val a = Ephemeris.ayanamsa(AyanamsaType.LAHIRI, t)
        println("Lahiri 2026-01-01 = ${dms(a, false)}")
        assertEquals(24.22, a, 0.02)
    }

    @Test fun printPositions() {
        val t = Ephemeris.time(1767225600000L)
        for (b in Ephemeris.bodies(t, NodeType.TRUE)) println("${b.planet} ${"%.4f".format(b.tropical)} speed ${"%.4f".format(b.speed)}")
        println("mean node ${Ephemeris.meanNodeTropicalMean(t)}")
    }
}

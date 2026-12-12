package app.prasna.core

import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/** Compares our positions with NASA JPL Horizons. Runs in CI (HORIZONS_CHECK=1). */
class HorizonsTest {
    @Test fun positionsMatchJpl() {
        assumeTrue(System.getenv("HORIZONS_CHECK") == "1")
        val place = Place("Kuala Lumpur", 3.139, 101.6869, "Asia/Kuala_Lumpur")
        val moments = listOf(946728000000L, 1765562400000L, 1800000000000L) // J2000, Dec 2025, Jan 2027
        var worst = 0.0
        for (m in moments) {
            val chart = ChartBuilder.build(m, place, CalcSettings())
            for (c in JplHorizons.compare(chart)) {
                println("%-8s ours %.5f  JPL %.5f  diff %+.1f\"".format(c.planet, c.ours, c.jpl, c.diffArcsec))
                worst = maxOf(worst, kotlin.math.abs(c.diffArcsec))
            }
        }
        println("Worst difference: %.1f arcseconds".format(worst))
        assertTrue("Largest difference ${worst}\" exceeds 60\"", worst <= 60.0)
    }
}

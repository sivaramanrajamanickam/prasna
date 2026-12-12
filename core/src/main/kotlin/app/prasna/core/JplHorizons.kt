package app.prasna.core

import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.abs

/**
 * Cross-check against NASA JPL Horizons (https://ssd.jpl.nasa.gov/horizons/).
 * Quantity 31 = observer-centred ecliptic longitude/latitude of date (apparent), geocentre 500@399.
 */
object JplHorizons {

    private val IDS = mapOf(
        Planet.SUN to "10", Planet.MOON to "301", Planet.MERCURY to "199", Planet.VENUS to "299",
        Planet.MARS to "499", Planet.JUPITER to "599", Planet.SATURN to "699",
        Planet.URANUS to "799", Planet.NEPTUNE to "899", Planet.PLUTO to "999",
    )
    val PLANETS: List<Planet> = IDS.keys.toList()

    @kotlinx.serialization.Serializable
    data class Comparison(val planet: Planet, val ours: Double, val jpl: Double, val diffArcsec: Double) {
        val ok get() = abs(diffArcsec) <= 60.0
    }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    /** Returns JPL's apparent tropical ecliptic longitude (degrees) at [utcMillis]. */
    fun longitude(planet: Planet, utcMillis: Long): Double {
        val jd = utcMillis / 86_400_000.0 + 2440587.5
        val q = linkedMapOf(
            "format" to "text", "COMMAND" to "'${IDS[planet]}'", "OBJ_DATA" to "'NO'", "MAKE_EPHEM" to "'YES'",
            "EPHEM_TYPE" to "'OBSERVER'", "CENTER" to "'500@399'", "TLIST" to "'${"%.8f".format(java.util.Locale.ROOT, jd)}'",
            "TLIST_TYPE" to "'JD'", "TIME_TYPE" to "'UT'", "QUANTITIES" to "'31'", "CSV_FORMAT" to "'YES'", "ANG_FORMAT" to "'DEG'",
        )
        val url = "https://ssd.jpl.nasa.gov/api/horizons.api?" + q.entries.joinToString("&") { "${it.key}=${enc(it.value)}" }
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 15000
        conn.readTimeout = 30000
        val text = conn.inputStream.bufferedReader().use { it.readText() }
        val body = text.substringAfter("\$\$SOE", "").substringBefore("\$\$EOE", "").trim()
        require(body.isNotEmpty()) { "Unexpected reply from JPL Horizons" }
        val nums = body.lines().first().split(',').map { it.trim() }.drop(1).mapNotNull { it.toDoubleOrNull() }
        require(nums.size >= 2) { "Could not read longitude from JPL Horizons" }
        return nums[nums.size - 2]
    }

    fun compare(chart: PrasnaChart): List<Comparison> = PLANETS.map { p ->
        val ours = chart.tropical[p] ?: error("missing $p")
        val jpl = longitude(p, chart.utcMillis)
        Comparison(p, ours, jpl, angDiff(ours, jpl) * 3600.0)
    }
}

package app.prasna.core

import io.github.cosinekitty.astronomy.Aberration
import io.github.cosinekitty.astronomy.Body
import io.github.cosinekitty.astronomy.Direction
import io.github.cosinekitty.astronomy.Observer
import io.github.cosinekitty.astronomy.Time
import io.github.cosinekitty.astronomy.equatorialToEcliptic
import io.github.cosinekitty.astronomy.geoMoonState
import io.github.cosinekitty.astronomy.geoVector
import io.github.cosinekitty.astronomy.prasnaEarthTilt
import io.github.cosinekitty.astronomy.rotationEqjEct
import io.github.cosinekitty.astronomy.searchRiseSet
import io.github.cosinekitty.astronomy.siderealTime
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

private const val D2R = Math.PI / 180.0
private const val R2D = 180.0 / Math.PI

/**
 * Astronomical layer. Planet positions come from Astronomy Engine (Don Cross, MIT licence),
 * which uses VSOP87 for the planets and a truncated ELP/Chapront series for the Moon and is
 * tested against NASA JPL Horizons and the US Naval Observatory's NOVAS. Everything here is
 * geocentric and apparent (light-time, aberration and nutation applied), like a printed
 * panchanga.
 */
object Ephemeris {

    fun time(utcMillis: Long): Time = Time.fromMillisecondsSince1970(utcMillis)

    fun julianDayUt(t: Time): Double = t.ut + 2451545.0

    private fun body(p: Planet): Body = when (p) {
        Planet.SUN -> Body.Sun
        Planet.MOON -> Body.Moon
        Planet.MARS -> Body.Mars
        Planet.MERCURY -> Body.Mercury
        Planet.JUPITER -> Body.Jupiter
        Planet.VENUS -> Body.Venus
        Planet.SATURN -> Body.Saturn
        Planet.URANUS -> Body.Uranus
        Planet.NEPTUNE -> Body.Neptune
        Planet.PLUTO -> Body.Pluto
        else -> error("$p is not a physical body")
    }

    /** Tropical apparent longitude and latitude, true ecliptic and equinox of date. */
    fun tropical(p: Planet, t: Time): Pair<Double, Double> {
        val ecl = equatorialToEcliptic(geoVector(body(p), t, Aberration.Corrected))
        return norm360(ecl.elon) to ecl.elat
    }

    /** Nutation in longitude (degrees), mean and true obliquity (degrees). */
    fun tilt(t: Time): Triple<Double, Double, Double> {
        val a = prasnaEarthTilt(t)
        return Triple(a[0] / 3600.0, a[1], a[2])
    }

    /** General precession in longitude since J2000 (IAU 2006, Capitaine et al. 2003), arcseconds. */
    private fun precessionArcsec(jdTt: Double): Double {
        val tc = (jdTt - 2451545.0) / 36525.0
        return 5028.796195 * tc + 1.1054348 * tc * tc + 0.00007964 * tc * tc * tc -
            0.000023857 * tc * tc * tc * tc - 0.0000000383 * tc * tc * tc * tc * tc
    }

    /**
     * Mean ayanamsa in degrees: the value at the system's reference epoch carried forward by
     * general precession. Epoch values are those used by the Swiss Ephemeris
     * (Lahiri: 23°15'00.658" at 21 March 1956, the Indian Calendar Reform Committee definition).
     */
    fun meanAyanamsa(type: AyanamsaType, t: Time): Double {
        val (jd0, a0) = when (type) {
            AyanamsaType.LAHIRI -> 2435553.5 to (23.250182778 - 0.004658035)
            AyanamsaType.KRISHNAMURTI -> 2415020.0 to (22.363889 - 0.004658035)
            AyanamsaType.RAMAN -> 2415020.0 to (21.014444 - 0.004658035)
        }
        val jdTt = t.tt + 2451545.0
        return a0 + (precessionArcsec(jdTt) - precessionArcsec(jd0)) / 3600.0
    }

    /** "True" ayanamsa = mean ayanamsa + nutation in longitude; subtract from apparent longitudes. */
    fun ayanamsa(type: AyanamsaType, t: Time): Double = meanAyanamsa(type, t) + tilt(t).first

    /** Mean lunar ascending node, mean equinox of date (Meeus, Astronomical Algorithms, 47.7). */
    fun meanNodeTropicalMean(t: Time): Double {
        val tc = t.tt / 36525.0
        return norm360(
            125.0445479 - 1934.1362891 * tc + 0.0020754 * tc * tc +
                tc * tc * tc / 467441.0 - tc * tc * tc * tc / 60616000.0,
        )
    }

    /**
     * True (osculating) lunar ascending node, true ecliptic of date: the node of the plane
     * through the Earth's centre containing the Moon's instantaneous position and velocity.
     */
    fun trueNodeTropical(t: Time): Double {
        val st = geoMoonState(t)
        val rot = rotationEqjEct(t)
        val r = rot.rotate(st.position())
        val v = rot.rotate(st.velocity())
        val hx = r.y * v.z - r.z * v.y
        val hy = r.z * v.x - r.x * v.z
        return norm360(atan2(hx, -hy) * R2D)
    }

    /** Daily motion in degrees/day from a symmetric difference of [f]. */
    private fun speed(t: Time, f: (Time) -> Double): Double {
        val h = 1.0 / 24.0
        return angDiff(f(t.addDays(h)), f(t.addDays(-h))) / (2 * h)
    }

    data class BodyPos(val planet: Planet, val tropical: Double, val latitude: Double, val speed: Double)

    fun bodies(t: Time, node: NodeType): List<BodyPos> {
        val out = mutableListOf<BodyPos>()
        for (p in Planet.entries) {
            when {
                p.isNode -> Unit
                else -> {
                    val (lon, lat) = tropical(p, t)
                    out += BodyPos(p, lon, lat, speed(t) { tropical(p, it).first })
                }
            }
        }
        val rahuF: (Time) -> Double = when (node) {
            // Mean node is on the mean equinox; add nutation so it can share the true ayanamsa.
            NodeType.MEAN -> { tt -> norm360(meanNodeTropicalMean(tt) + tilt(tt).first) }
            NodeType.TRUE -> { tt -> trueNodeTropical(tt) }
        }
        val rahu = rahuF(t)
        val rs = speed(t, rahuF)
        out += BodyPos(Planet.RAHU, rahu, 0.0, rs)
        out += BodyPos(Planet.KETU, norm360(rahu + 180.0), 0.0, rs)
        return out.sortedBy { it.planet.ordinal }
    }

    /** Local apparent sidereal time as an angle (RAMC), degrees. */
    fun ramc(t: Time, longitudeEast: Double): Double = norm360(siderealTime(t) * 15.0 + longitudeEast)

    /** Tropical ascendant for a RAMC, latitude and obliquity. */
    fun ascendantFromRamc(ramc: Double, lat: Double, eps: Double): Double {
        val th = ramc * D2R
        val e = eps * D2R
        val f = lat * D2R
        return norm360(atan2(cos(th), -(sin(th) * cos(e) + tan(f) * sin(e))) * R2D)
    }

    fun mcFromRamc(ramc: Double, eps: Double): Double {
        val th = ramc * D2R
        return norm360(atan2(sin(th), cos(th) * cos(eps * D2R)) * R2D)
    }

    /** Ecliptic longitude of the ecliptic point with right ascension [ra]. */
    private fun lonFromRa(ra: Double, eps: Double): Double =
        norm360(atan2(sin(ra * D2R), cos(ra * D2R) * cos(eps * D2R)) * R2D)

    /**
     * Placidus house cusps (tropical), index 0 = cusp 1. Iterates the semi-arc trisection.
     * Above the polar circles Placidus is undefined; we fall back to Porphyry there.
     */
    fun placidus(ramc: Double, lat: Double, eps: Double): DoubleArray {
        val asc = ascendantFromRamc(ramc, lat, eps)
        val mc = mcFromRamc(ramc, eps)
        val c = DoubleArray(12)
        c[0] = asc; c[9] = mc
        val polar = kotlin.math.abs(lat) >= 90.0 - eps
        if (polar) {
            val q1 = norm360(asc - mc)
            c[10] = norm360(mc + q1 / 3); c[11] = norm360(mc + 2 * q1 / 3)
            val q2 = 180.0 - q1
            c[1] = norm360(asc + q2 / 3); c[2] = norm360(asc + 2 * q2 / 3)
        } else {
            fun cusp(fraction: Double, below: Boolean): Double {
                var ra = ramc + (if (below) 180.0 - 90.0 * fraction else 90.0 * fraction)
                repeat(30) {
                    val lon = lonFromRa(ra, eps)
                    val decl = asin(sin(eps * D2R) * sin(lon * D2R))
                    val x = (tan(lat * D2R) * tan(decl)).coerceIn(-1.0, 1.0)
                    val ad = asin(x) * R2D // ascensional difference
                    ra = if (below) ramc + 180.0 - fraction * (90.0 - ad) else ramc + fraction * (90.0 + ad)
                }
                return lonFromRa(ra, eps)
            }
            c[10] = cusp(1.0 / 3.0, false)
            c[11] = cusp(2.0 / 3.0, false)
            c[1] = cusp(2.0 / 3.0, true)
            c[2] = cusp(1.0 / 3.0, true)
        }
        c[3] = norm360(c[9] + 180); c[4] = norm360(c[10] + 180); c[5] = norm360(c[11] + 180)
        c[6] = norm360(c[0] + 180); c[7] = norm360(c[1] + 180); c[8] = norm360(c[2] + 180)
        return c
    }

    /** RAMC at which the tropical ascendant equals [targetAsc] (used for KP horary numbers). */
    fun ramcForAscendant(targetAsc: Double, lat: Double, eps: Double): Double {
        // Ascendant increases monotonically with RAMC; bisection on the wrapped difference.
        var best = 0.0
        var bestErr = 999.0
        var r = 0.0
        while (r < 360.0) {
            val e = kotlin.math.abs(angDiff(ascendantFromRamc(r, lat, eps), targetAsc))
            if (e < bestErr) { bestErr = e; best = r }
            r += 1.0
        }
        var lo = best - 1.0
        var hi = best + 1.0
        repeat(60) {
            val mid = (lo + hi) / 2
            if (angDiff(ascendantFromRamc(mid, lat, eps), targetAsc) < 0) lo = mid else hi = mid
        }
        return norm360((lo + hi) / 2)
    }

    data class SunTimes(val sunriseMillis: Long, val sunsetMillis: Long, val nextSunriseMillis: Long)

    /**
     * The Vedic day containing [utcMillis]: from the sunrise at or before it to the next sunrise.
     * Sunrise is the moment the Sun's upper limb appears, with standard refraction.
     */
    fun vedicDay(utcMillis: Long, lat: Double, lon: Double): SunTimes? {
        val obs = Observer(lat, lon, 0.0)
        val t = time(utcMillis)
        val prevRise = searchRiseSet(Body.Sun, obs, Direction.Rise, t.addDays(-1.2), 1.2) ?: return null
        var rise = prevRise
        // Make sure we have the latest sunrise not after t.
        val again = searchRiseSet(Body.Sun, obs, Direction.Rise, prevRise.addDays(0.01), 1.1)
        if (again != null && again.ut <= t.ut) rise = again
        val set = searchRiseSet(Body.Sun, obs, Direction.Set, rise, 1.0) ?: return null
        val next = searchRiseSet(Body.Sun, obs, Direction.Rise, rise.addDays(0.01), 1.1) ?: return null
        return SunTimes(rise.toMillisecondsSince1970(), set.toMillisecondsSince1970(), next.toMillisecondsSince1970())
    }

    /** Sidereal ascendant at an arbitrary moment (used for Gulika/Mandi). */
    fun siderealAscendant(utcMillis: Long, lat: Double, lon: Double, ayan: AyanamsaType): Double {
        val t = time(utcMillis)
        val eps = tilt(t).third
        return norm360(ascendantFromRamc(ramc(t, lon), lat, eps) - ayanamsa(ayan, t))
    }

    @Suppress("unused")
    private fun unusedAtan(x: Double) = atan(x)
}

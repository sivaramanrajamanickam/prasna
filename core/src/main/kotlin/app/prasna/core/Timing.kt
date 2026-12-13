package app.prasna.core

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.floor

/** One Vimshottari dasa / bhukti / antara span. */
data class DasaSpan(val dasa: Planet, val bhukti: Planet, val antara: Planet, val startMillis: Long, val endMillis: Long)

/** Vimshottari periods from a longitude (the Moon for KP, Trisphuta for Prasna Marga's one-year dasa). */
object Vimshottari {
    const val YEAR_MS = 365.25 * 86_400_000.0

    /** Star lord at [lon] and the fraction of its star already passed. */
    fun start(lon: Double): Pair<Planet, Double> {
        val l = norm360(lon)
        val n = floor(l / Nakshatras.SPAN).toInt().coerceIn(0, 26)
        return Planet.VIMSHOTTARI[n % 9] to (l - n * Nakshatras.SPAN) / Nakshatras.SPAN
    }

    private fun seq(from: Planet): List<Planet> {
        val i = Planet.VIMSHOTTARI.indexOf(from)
        return List(9) { Planet.VIMSHOTTARI[(i + it) % 9] }
    }

    /** Main periods only, from the one running at [atMillis]; [cycleMs] is the length of the full 120-unit cycle. */
    fun dasas(lon: Double, atMillis: Long, cycleMs: Double, count: Int = 9): List<DasaSpan> {
        val (lord, done) = start(lon)
        val unit = cycleMs / 120.0
        var t = atMillis - done * lord.vimshottariYears * unit
        val out = mutableListOf<DasaSpan>()
        var i = 0
        while (out.size < count) {
            val d = seq(lord)[i % 9]
            val len = d.vimshottariYears * unit
            out += DasaSpan(d, d, d, t.toLong(), (t + len).toLong())
            t += len; i++
        }
        return out
    }

    /** Dasa-bhukti-antara spans overlapping [fromMs, toMs]. */
    fun antaras(lon: Double, atMillis: Long, fromMs: Long, toMs: Long, cycleMs: Double = 120 * YEAR_MS): List<DasaSpan> {
        val (lord, done) = start(lon)
        val unit = cycleMs / 120.0
        var t = atMillis - done * lord.vimshottariYears * unit
        val out = mutableListOf<DasaSpan>()
        var i = 0
        while (t < toMs && i < 30) {
            val d = seq(lord)[i % 9]
            val dLen = d.vimshottariYears * unit
            if (t + dLen > fromMs) {
                var tb = t
                for (b in seq(d)) {
                    val bLen = dLen * b.vimshottariYears / 120.0
                    if (tb + bLen > fromMs && tb < toMs) {
                        var ta = tb
                        for (a in seq(b)) {
                            val aLen = bLen * a.vimshottariYears / 120.0
                            if (ta + aLen > fromMs && ta < toMs) out += DasaSpan(d, b, a, ta.toLong(), (ta + aLen).toLong())
                            ta += aLen
                        }
                    }
                    tb += bLen
                }
            }
            t += dLen; i++
        }
        return out
    }
}

/** KP event timing and Prasna Marga's one-year Trisphuta dasa. */
object Timing {
    private fun kph(rule: String, where: String) = Citation("KPH", "$rule, $where", Precision.VERSE)
    private fun kpt(rule: String, where: String) = Citation("KPT", "$rule, $where", Precision.VERSE)

    private fun fmt(ms: Long, zone: String): String =
        DateTimeFormatter.ofPattern("d MMM yyyy").withZone(runCatching { ZoneId.of(zone) }.getOrDefault(ZoneId.of("UTC"))).format(Instant.ofEpochMilli(ms))

    private fun isRetro(c: PrasnaChart, p: Planet) = !p.isNode && c.p(p).retrograde

    /**
     * Ruling planets, with a node counted when it sits in an RP's sign (KPH-4-0005),
     * minus any in the star of a retrograde planet.
     */
    fun effectiveRps(c: PrasnaChart): List<Planet> {
        val rp = c.rulingPlanets.all().toMutableList()
        for (n in listOf(Planet.RAHU, Planet.KETU)) if (n !in rp && c.p(n).sign.lord in rp) rp += n
        return rp.filter { !isRetro(c, c.p(it).starLord) }.distinct()
    }

    /** Significators of [houses] (all four KP levels) that are also usable ruling planets. */
    fun fruitful(c: PrasnaChart, houses: List<Int>): Pair<List<Planet>, Boolean> {
        // A planet counts when, through its star lord and itself, it signifies at least two of the houses
        // (all of them when only one is asked); planets in a retrograde star are rejected (KPH-5-0001).
        val need = minOf(2, houses.size)
        fun hits(p: Planet) = c.kpSignificators.byPlanet[p].orEmpty().count { it in houses }
        val direct = Planet.NINE.filter { !isRetro(c, c.p(it).starLord) }
        val strong = direct.filter { hits(it) >= need }
        val sigs = strong.ifEmpty { direct.filter { hits(it) >= 1 } }.sortedByDescending { hits(it) }
        val rps = effectiveRps(c)
        val both = sigs.filter { it in rps }
        return if (both.isNotEmpty()) both to true else sigs to false
    }

    fun kpTiming(c: PrasnaChart, yes: List<Int>, denied: Boolean): Finding {
        val cites = listOf(
            kpt("KPT-B-0011", "Part B, case 14 comment, p.114"),
            kph("KPH-7-0001", "When is the marriage?, PDF p.136-138"),
            kph("KPH-4-0005", "Ruling planets, PDF p.76-77"),
            kph("KPH-6-0004", "Child birth / When can I deliver?, PDF p.113-119"),
        )
        if (denied) return Finding("kp-timing", "KP timing: not timed",
            "The cusp sub lord does not promise the matter, so Prabhaker's method stops here: an event that is not promised is not timed.",
            0, SystemTag.KP, cites)
        val (s, withRp) = fruitful(c, yes)
        val moonKp = norm360(c.tropical[Planet.MOON]!! - c.kpAyanamsa)
        val now = c.utcMillis
        val horizon = now + (12 * Vimshottari.YEAR_MS).toLong()
        val spans = Vimshottari.antaras(moonKp, now, now, horizon)
        val running = spans.first()
        val zone = c.place.timeZoneId
        val full = spans.filter { it.endMillis > now && it.dasa in s && it.bhukti in s && it.antara in s }
        val partial = spans.filter { it.endMillis > now && it.bhukti in s && it.antara in s }
        val soon = now + (2 * Vimshottari.YEAR_MS).toLong()
        val partialSoon = partial.filter { it.startMillis < soon }
        val antaraOnly = spans.filter { it.endMillis > now && it.startMillis < soon && it.antara in s }
        val tier = when {
            full.isNotEmpty() && (partialSoon.isEmpty() || full.first().startMillis <= partialSoon.first().startMillis) -> 0
            partialSoon.isNotEmpty() -> 1
            antaraOnly.isNotEmpty() -> 2
            partial.isNotEmpty() -> 1
            else -> 3
        }
        val pick = when (tier) { 0 -> full; 1 -> partial; 2 -> antaraOnly; else -> emptyList() }.take(3)
        val sb = StringBuilder()
        sb.append("Houses ${yes.joinToString()}. Fruitful significators")
        sb.append(if (withRp) " (significators that are also ruling planets, none in a retrograde star): " else " (no ruling planet is a significator, so all direct-star significators are used and the timing is less sure): ")
        sb.append(s.joinToString { it.english + if (isRetro(c, it)) " (retrograde: only after it turns direct)" else "" }).append(". ")
        sb.append("Running now from the Moon: ${running.dasa.english} dasa, ${running.bhukti.english} bhukti, ${running.antara.english} antara (to ${fmt(running.endMillis, zone)}). ")
        if (pick.isEmpty()) sb.append("No period in the next 12 years is run jointly by these planets: the matter is not likely soon.")
        else {
            sb.append(when (tier) { 0 -> "Dasa, bhukti and antara all fruitful: "; 1 -> "Bhukti and antara fruitful: "; else -> "Only the antara is fruitful (a weaker indication): " })
            sb.append(pick.joinToString("; ") { "${it.dasa.short}-${it.bhukti.short}-${it.antara.short} ${fmt(maxOf(it.startMillis, now), zone)} to ${fmt(it.endMillis, zone)}" }).append(". ")
            sunDay(c, s, maxOf(pick.first().startMillis, now), pick.first().endMillis)?.let {
                sb.append("Within the first window the Sun enters a sign and star ruled by fruitful planets on about ${fmt(it, zone)}; that is the likely date.")
            } ?: sb.append("The date inside the window is when the Sun or Moon transits a sign-star-sub of these planets.")
        }
        return Finding("kp-timing", if (pick.isEmpty()) "KP timing: not within 12 years" else "KP timing: from ${fmt(maxOf(pick.first().startMillis, now), zone)}",
            sb.toString(), 0, SystemTag.KP, cites)
    }

    /** First day in [from, to] when the Sun (KP sidereal) is in a sign and a star both owned by fruitful planets. */
    private fun sunDay(c: PrasnaChart, s: List<Planet>, from: Long, to: Long): Long? {
        var t = from
        var n = 0
        while (t <= to && n < 400) {
            val sun = norm360(Ephemeris.tropical(Planet.SUN, Ephemeris.time(t)).first - c.kpAyanamsa)
            val l = Kp.lords(sun)
            if (Sign.of(sun).lord in s && l[0] in s) return t
            t += 86_400_000L; n++
        }
        return null
    }

    /** Prasna Marga: dasas from the balance of the Trisphuta star, the 120 years scaled to one year. */
    fun trisphutaDasa(c: PrasnaChart): Finding? {
        val tri = c.specialPoints.firstOrNull { it.name == "Trisphuta" }?.longitude ?: return null
        val list = Vimshottari.dasas(tri, c.utcMillis, Vimshottari.YEAR_MS, 10).filter { it.endMillis > c.utcMillis }.take(9)
        val triStar = floor(norm360(tri) / Nakshatras.SPAN).toInt()
        val zone = c.place.timeZoneId
        val arudha = c.arudha
        fun adverse(p: Planet): String? {
            val pi = c.p(p)
            val count = Math.floorMod(pi.nakshatra - triStar, 27) + 1
            return when {
                count in listOf(3, 5, 7) -> "in the ${count}th star from Trisphuta"
                pi.house in listOf(6, 8, 12) -> "in house ${pi.house}"
                arudha != null && pi.sign == arudha -> "in the Arudha"
                else -> null
            }
        }
        val text = list.joinToString("; ") { d ->
            val bad = adverse(d.dasa)
            "${d.dasa.english} ${fmt(maxOf(d.startMillis, c.utcMillis), zone)} to ${fmt(d.endMillis, zone)}" + (bad?.let { " (difficult: $it)" } ?: "")
        }
        return Finding("pm-trisphuta-dasa", "Prasna dasa for the coming year (from Trisphuta)",
            "Trisphuta is in ${Nakshatras.NAMES[triStar]}. Its dasas, scaled to one year: $text.",
            0, SystemTag.KERALA, listOf(cite("PM", "Part I, Ch. 6, st. 39, p.91"), cite("PM", "Part I, Ch. 6, st. 66-67, p.95")))
    }
}

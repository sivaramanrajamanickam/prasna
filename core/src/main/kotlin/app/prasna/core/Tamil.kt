package app.prasna.core

import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

/** One of the eight outer-ring (jama) planets of Jamakkol. [planet] RAHU stands for the "Snake" (Pambu). */
@Serializable
data class JamaGraha(
    val planet: Planet,
    val longitude: Double,
    /** Sign the longitude falls in. */
    val rawSign: Sign,
    /** Sign used for reading: a jama graha in a fixed sign is read in the nearer neighbouring sign. */
    val sign: Sign,
)

@Serializable
data class Jamakkol(
    val udhayam: Sign,
    val udhayamStartMillis: Long,
    val udhayamEndMillis: Long,
    val aarudam: Sign,
    /** The querent's number 1-108 when one was given, otherwise null (clock minute used). */
    val aarudamNumber: Int?,
    val veedhi: Sign,
    val kavippu: Sign,
    val jamaGrahas: List<JamaGraha>,
    /** 1-8 within the day or the night half. */
    val jamam: Int,
    val isDay: Boolean,
    val jamaLord: Planet,
)

@Serializable
enum class Bird(val english: String, val tamil: String) {
    VULTURE("Vulture", "வல்லூறு"), OWL("Owl", "ஆந்தை"), CROW("Crow", "காகம்"), COCK("Cock", "கோழி"), PEACOCK("Peacock", "மயில்")
}

@Serializable
enum class BirdActivity(val english: String, val tamil: String, val strength: Int) {
    RULING("Ruling", "அரசு", 5), EATING("Eating", "ஊண்", 4), WALKING("Walking", "நடை", 3), SLEEPING("Sleeping", "துயில்", 2), DYING("Dying", "சாவு", 1)
}

@Serializable
data class BirdNow(val bird: Bird, val main: BirdActivity, val sub: BirdActivity)

@Serializable
data class PanchaPakshi(
    val waxing: Boolean,
    val isDay: Boolean,
    /** 1-5 within the day or the night. */
    val yama: Int,
    /** 1-5 within the yama. */
    val subPeriod: Int,
    val yamaStartMillis: Long,
    val yamaEndMillis: Long,
    /** Empty when no verified table is loaded for this half of the month. */
    val birds: List<BirdNow>,
    val note: String,
)

@Serializable
data class ChatraVithi(
    val vithi: Sign,
    /** Needs the Arudha; null when none was given. */
    val chatra: Sign?,
)

@Serializable
data class TamilCalc(
    val jamakkol: Jamakkol?,
    val panchaPakshi: PanchaPakshi?,
    val chatra: ChatraVithi,
)

object Tamil {

    /** Fixed order of the jama grahas; it "never changes" (jamakkolarudam.blogspot.com lesson). */
    val JAMA_ORDER = listOf(Planet.SUN, Planet.MARS, Planet.JUPITER, Planet.MERCURY, Planet.VENUS, Planet.SATURN, Planet.MOON, Planet.RAHU)

    /**
     * Surya Veedhi / Vithi rasi from the Sun's sign. Mesha vithi: Sun in Taurus to Leo; Rishabha vithi: Sun in
     * Virgo, Libra, Pisces, Aries; Mithuna vithi: Sun in Scorpio to Aquarius.
     */
    fun vithi(sunSign: Sign): Sign = when (sunSign) {
        Sign.TAURUS, Sign.GEMINI, Sign.CANCER, Sign.LEO -> Sign.ARIES
        Sign.VIRGO, Sign.LIBRA, Sign.PISCES, Sign.ARIES -> Sign.TAURUS
        else -> Sign.GEMINI
    }

    /** Kavippu: as far as the Veedhi is from the Aarudam, so far is Kavippu from the Udhayam. */
    fun kavippu(udhayam: Sign, aarudam: Sign, veedhi: Sign): Sign = udhayam.plus(houseFrom(aarudam, veedhi) - 1)

    /** Prasna Marga Chatra: as far as the Udaya lagna is from the Arudha, so far is the Chatra from the Vithi. */
    fun chatra(udaya: Sign, arudha: Sign, vithi: Sign): Sign = vithi.plus(houseFrom(arudha, udaya) - 1)

    /** Aarudam from the clock minute (5 minutes per sign from Mesha) or from a number 1-108 (9 padas per sign). */
    fun aarudam(localMinute: Int, number: Int?): Sign =
        if (number != null && number in 1..108) Sign.entries[(number - 1) / 9] else Sign.entries[(localMinute % 60) / 5]

    /**
     * Udhayam: at sunrise the Sun's sign is rising, already advanced by the Sun's progress through it (the
     * "2 minutes per Tamil date" correction); each sign lasts one twelfth of the day. At night the count starts
     * from the 7th sign at sunset and each sign lasts one twelfth of the night.
     * Returns the sign plus the start and end of its period.
     */
    fun udhayam(utc: Long, sun: SunTimesLite, sunSid: Double): Triple<Sign, Long, Long> {
        val day = utc < sun.sunset
        val start = if (day) sun.sunrise else sun.sunset
        val end = if (day) sun.sunset else sun.nextSunrise
        val slot = (end - start) / 12.0
        val first = Sign.of(sunSid).plus(if (day) 0 else 6)
        val offset = slot * ((norm360(sunSid) % 30.0) / 30.0)
        val k = ((utc - start + offset) / slot).toInt().coerceIn(0, 12)
        val s = (start + k * slot - offset).toLong().coerceAtLeast(start)
        val e = (start + (k + 1) * slot - offset).toLong().coerceAtMost(end)
        return Triple(first.plus(k), s, e)
    }

    data class SunTimesLite(val sunrise: Long, val sunset: Long, val nextSunrise: Long)

    /**
     * Jama grahas on the clock-ring convention: at 06:00 local time the weekday lord stands at the Pisces/Aries
     * boundary and every jama graha moves backward 0.5° a minute (45° per 1½-hour jamam). The next graha in
     * [JAMA_ORDER] stands 45° behind the one before it. Before 06:00 the previous day's lord is used.
     */
    fun jamaGrahas(utc: Long, zoneId: String): List<JamaGraha> {
        val zone = runCatching { ZoneId.of(zoneId) }.getOrDefault(ZoneOffset.UTC)
        val local = Instant.ofEpochMilli(utc).atZone(zone)
        var minutes = local.hour * 60 + local.minute + local.second / 60.0 - 360.0
        var dow = local.dayOfWeek.value % 7 // Sunday = 0
        if (minutes < 0) { minutes += 1440; dow = (dow + 6) % 7 }
        val lordLon = norm360(360.0 - 0.5 * minutes)
        val k0 = JAMA_ORDER.indexOf(Planet.ofWeekday(dow))
        return (0 until 8).map { j ->
            val p = JAMA_ORDER[(k0 + j) % 8]
            val lon = norm360(lordLon - 45.0 * j)
            JamaGraha(p, lon, Sign.of(lon), readSign(lon))
        }
    }

    private fun readSign(lon: Double): Sign {
        val s = Sign.of(lon)
        if (s.modality != Modality.FIXED) return s
        return if (lon % 30.0 < 15.0) s.plus(-1) else s.plus(1)
    }

    fun jamakkol(utc: Long, place: Place, sun: SunTimesLite?, sunSid: Double, number: Int?): Jamakkol? {
        if (sun == null) return null
        val zone = runCatching { ZoneId.of(place.timeZoneId) }.getOrDefault(ZoneOffset.UTC)
        val minute = Instant.ofEpochMilli(utc).atZone(zone).minute
        val (ud, s, e) = udhayam(utc, sun, sunSid)
        val ar = aarudam(minute, number)
        val vee = vithi(Sign.of(sunSid))
        val day = utc < sun.sunset
        val start = if (day) sun.sunrise else sun.sunset
        val end = if (day) sun.sunset else sun.nextSunrise
        val jamam = (((utc - start).toDouble() / ((end - start) / 8.0)).toInt() + 1).coerceIn(1, 8)
        val grahas = jamaGrahas(utc, place.timeZoneId)
        return Jamakkol(ud, s, e, ar, number?.takeIf { it in 1..108 }, vee, kavippu(ud, ar, vee), grahas, jamam, day, grahas.first().planet)
    }

    // ---- Pancha Pakshi ----

    private fun row(s: String) = s.map { c -> when (c) { 'R' -> BirdActivity.RULING; 'E' -> BirdActivity.EATING; 'W' -> BirdActivity.WALKING; 'S' -> BirdActivity.SLEEPING; else -> BirdActivity.DYING } }

    /**
     * Shukla paksha main activities, birds in the order Vulture, Owl, Crow, Cock, Peacock; day yamas 1-5 then
     * night yamas 1-5. Tables as given for U.S. Pulippani, "Biorhythms of Natal Moon (Mysteries of Pancha Pakshi)",
     * via VedAstro's Pancha Pakshi series, Part 5. Weekday groups: Sun & Tue; Mon, Wed & Sat; Thu; Fri.
     */
    private val SHUKLA: Map<Int, List<Pair<String, String>>> = run {
        val a = listOf("EWRSD" to "DRSEW", "RDEWS" to "SEWDR", "WSDRE" to "EWRSD", "DRSEW" to "WSDRE", "SEWDR" to "RDEWS")
        val b = listOf("DRSEW" to "WSDRE", "EWRSD" to "DRSEW", "SEWDR" to "RDEWS", "WSDRE" to "EWRSD", "RDEWS" to "SEWDR")
        val c = listOf("SEWDR" to "RDEWS", "WSDRE" to "EWRSD", "EWRSD" to "DRSEW", "RDEWS" to "SEWDR", "DRSEW" to "WSDRE")
        val d = listOf("WSDRE" to "EWRSD", "DRSEW" to "WSDRE", "RDEWS" to "SEWDR", "EWRSD" to "DRSEW", "SEWDR" to "RDEWS")
        mapOf(0 to a, 2 to a, 1 to b, 3 to b, 6 to b, 4 to c, 5 to d)
    }

    /** Main activity table for checking (weekday, day?) -> per bird list of 5. */
    fun shuklaTable(weekday: Int, day: Boolean): List<List<BirdActivity>> =
        SHUKLA.getValue(weekday).map { row(if (day) it.first else it.second) }

    private val CYCLE = listOf(BirdActivity.RULING, BirdActivity.EATING, BirdActivity.WALKING, BirdActivity.SLEEPING, BirdActivity.DYING)

    /** Sub-activities: the first matches the main activity, the rest follow Ruling, Eating, Walking, Sleeping, Dying. */
    fun subActivity(main: BirdActivity, sub: Int): BirdActivity = CYCLE[(CYCLE.indexOf(main) + sub - 1) % 5]

    fun panchaPakshi(utc: Long, sun: SunTimesLite?, weekday: Int, waxing: Boolean): PanchaPakshi? {
        if (sun == null) return null
        val day = utc < sun.sunset
        val start = if (day) sun.sunrise else sun.sunset
        val end = if (day) sun.sunset else sun.nextSunrise
        val len = (end - start) / 5.0
        val yama = ((utc - start) / len).toInt().coerceIn(0, 4)
        val sub = (((utc - start) - yama * len) / (len / 5)).toInt().coerceIn(0, 4)
        val ys = (start + yama * len).toLong()
        if (!waxing) return PanchaPakshi(false, day, yama + 1, sub + 1, ys, (ys + len).toLong(), emptyList(),
            "Krishna paksha (waning) tables are not built in yet: the copies found online disagree with each other, so the app does not guess. Import your Pancha Pakshi book in the Library to add them.")
        val table = shuklaTable(weekday, day)
        val birds = Bird.entries.mapIndexed { i, b -> val m = table[i][yama]; BirdNow(b, m, subActivity(m, sub + 1)) }
        return PanchaPakshi(true, day, yama + 1, sub + 1, ys, (ys + len).toLong(), birds,
            "Shukla paksha table, equal sub-periods. Find your bird from your birth star and the half of the month you were born in.")
    }
}

package app.prasna.core

import kotlinx.serialization.Serializable
import kotlin.math.floor

/** Normalise an angle to 0 <= a < 360. */
fun norm360(a: Double): Double {
    var x = a % 360.0
    if (x < 0) x += 360.0
    if (x >= 360.0) x -= 360.0
    return x
}

/** Signed smallest difference a - b in (-180, 180]. */
fun angDiff(a: Double, b: Double): Double {
    var d = norm360(a - b)
    if (d > 180.0) d -= 360.0
    return d
}

/** 123.4567 -> "3°27'24\"" inside its sign (or absolute if [inSign] is false). */
fun dms(lon: Double, inSign: Boolean = true): String {
    val v = if (inSign) norm360(lon) % 30.0 else lon
    var d = floor(v).toInt()
    var mTotal = (v - d) * 60.0
    var m = floor(mTotal).toInt()
    var s = Math.round((mTotal - m) * 60.0).toInt()
    if (s == 60) { s = 0; m += 1 }
    if (m == 60) { m = 0; d += 1 }
    return "%d°%02d'%02d\"".format(d, m, s)
}

enum class Element { FIRE, EARTH, AIR, WATER }
enum class Modality { MOVABLE, FIXED, DUAL }
enum class Rising { SHIRSHODAYA, PRISHTODAYA, UBHAYODAYA }

enum class Sign(
    val english: String,
    val sanskrit: String,
    val tamil: String,
    val short: String,
    val element: Element,
    val modality: Modality,
    /** Brihat Jataka 1.10: signs rising with head / back / both. */
    val rising: Rising,
    /** Direction of the sign (Brihat Jataka 1.11): used for lost-article questions. */
    val direction: String,
) {
    ARIES("Aries", "Mesha", "மேஷம்", "Ar", Element.FIRE, Modality.MOVABLE, Rising.PRISHTODAYA, "East"),
    TAURUS("Taurus", "Vrishabha", "ரிஷபம்", "Ta", Element.EARTH, Modality.FIXED, Rising.PRISHTODAYA, "South"),
    GEMINI("Gemini", "Mithuna", "மிதுனம்", "Ge", Element.AIR, Modality.DUAL, Rising.SHIRSHODAYA, "West"),
    CANCER("Cancer", "Karka", "கடகம்", "Cn", Element.WATER, Modality.MOVABLE, Rising.PRISHTODAYA, "North"),
    LEO("Leo", "Simha", "சிம்மம்", "Le", Element.FIRE, Modality.FIXED, Rising.SHIRSHODAYA, "East"),
    VIRGO("Virgo", "Kanya", "கன்னி", "Vi", Element.EARTH, Modality.DUAL, Rising.SHIRSHODAYA, "South"),
    LIBRA("Libra", "Tula", "துலாம்", "Li", Element.AIR, Modality.MOVABLE, Rising.SHIRSHODAYA, "West"),
    SCORPIO("Scorpio", "Vrischika", "விருச்சிகம்", "Sc", Element.WATER, Modality.FIXED, Rising.SHIRSHODAYA, "North"),
    SAGITTARIUS("Sagittarius", "Dhanu", "தனுசு", "Sg", Element.FIRE, Modality.DUAL, Rising.PRISHTODAYA, "East"),
    CAPRICORN("Capricorn", "Makara", "மகரம்", "Cp", Element.EARTH, Modality.MOVABLE, Rising.PRISHTODAYA, "South"),
    AQUARIUS("Aquarius", "Kumbha", "கும்பம்", "Aq", Element.AIR, Modality.FIXED, Rising.SHIRSHODAYA, "West"),
    PISCES("Pisces", "Meena", "மீனம்", "Pi", Element.WATER, Modality.DUAL, Rising.UBHAYODAYA, "North");

    val number get() = ordinal + 1
    val isOdd get() = ordinal % 2 == 0
    fun plus(n: Int): Sign = entries[Math.floorMod(ordinal + n, 12)]

    /** Lord of the sign (classical, Rahu/Ketu not lords). */
    val lord: Planet
        get() = when (this) {
            ARIES, SCORPIO -> Planet.MARS
            TAURUS, LIBRA -> Planet.VENUS
            GEMINI, VIRGO -> Planet.MERCURY
            CANCER -> Planet.MOON
            LEO -> Planet.SUN
            SAGITTARIUS, PISCES -> Planet.JUPITER
            CAPRICORN, AQUARIUS -> Planet.SATURN
        }

    companion object {
        fun of(lon: Double): Sign = entries[(norm360(lon) / 30.0).toInt().coerceIn(0, 11)]
    }
}

/** 1-based house count from [from] to [to] (same sign = 1). */
fun houseFrom(from: Sign, to: Sign): Int = Math.floorMod(to.ordinal - from.ordinal, 12) + 1

enum class Planet(
    val english: String,
    val sanskrit: String,
    val tamil: String,
    val short: String,
    val vimshottariYears: Int,
) {
    SUN("Sun", "Surya", "சூரியன்", "Su", 6),
    MOON("Moon", "Chandra", "சந்திரன்", "Mo", 10),
    MARS("Mars", "Kuja", "செவ்வாய்", "Ma", 7),
    MERCURY("Mercury", "Budha", "புதன்", "Me", 17),
    JUPITER("Jupiter", "Guru", "குரு", "Ju", 16),
    VENUS("Venus", "Shukra", "சுக்கிரன்", "Ve", 20),
    SATURN("Saturn", "Shani", "சனி", "Sa", 19),
    RAHU("Rahu", "Rahu", "ராகு", "Ra", 18),
    KETU("Ketu", "Ketu", "கேது", "Ke", 7),
    URANUS("Uranus", "Uranus", "யுரேனஸ்", "Ur", 0),
    NEPTUNE("Neptune", "Neptune", "நெப்டியூன்", "Ne", 0),
    PLUTO("Pluto", "Pluto", "புளூட்டோ", "Pl", 0);

    val isClassical get() = ordinal <= KETU.ordinal
    val isOuter get() = ordinal >= URANUS.ordinal
    val isNode get() = this == RAHU || this == KETU

    /** Weekday index (Sunday = 0) of the seven day lords; -1 for others. */
    val weekday get() = if (ordinal <= SATURN.ordinal) ordinal else -1

    companion object {
        val SEVEN = listOf(SUN, MOON, MARS, MERCURY, JUPITER, VENUS, SATURN)
        val NINE = SEVEN + listOf(RAHU, KETU)
        /** Vimshottari order, starting from Ketu (Ashwini). */
        val VIMSHOTTARI = listOf(KETU, VENUS, SUN, MOON, MARS, RAHU, JUPITER, SATURN, MERCURY)
        fun ofWeekday(i: Int): Planet = SEVEN[Math.floorMod(i, 7)]
    }
}

object Nakshatras {
    val NAMES = listOf(
        "Ashwini", "Bharani", "Krittika", "Rohini", "Mrigashira", "Ardra", "Punarvasu", "Pushya", "Ashlesha",
        "Magha", "Purva Phalguni", "Uttara Phalguni", "Hasta", "Chitra", "Swati", "Vishakha", "Anuradha", "Jyeshtha",
        "Mula", "Purva Ashadha", "Uttara Ashadha", "Shravana", "Dhanishta", "Shatabhisha", "Purva Bhadrapada",
        "Uttara Bhadrapada", "Revati",
    )
    val TAMIL = listOf(
        "அசுவினி", "பரணி", "கார்த்திகை", "ரோகிணி", "மிருகசீரிடம்", "திருவாதிரை", "புனர்பூசம்", "பூசம்", "ஆயில்யம்",
        "மகம்", "பூரம்", "உத்திரம்", "அஸ்தம்", "சித்திரை", "சுவாதி", "விசாகம்", "அனுஷம்", "கேட்டை",
        "மூலம்", "பூராடம்", "உத்திராடம்", "திருவோணம்", "அவிட்டம்", "சதயம்", "பூரட்டாதி", "உத்திரட்டாதி", "ரேவதி",
    )
    const val SPAN = 360.0 / 27.0
    fun index(lon: Double): Int = (norm360(lon) / SPAN).toInt().coerceIn(0, 26)
    fun pada(lon: Double): Int = ((norm360(lon) % SPAN) / (SPAN / 4.0)).toInt().coerceIn(0, 3) + 1
    fun lord(index: Int): Planet = Planet.VIMSHOTTARI[index % 9]
}

@Serializable
enum class AyanamsaType(val label: String) {
    LAHIRI("Lahiri (Chitrapaksha)"),
    KRISHNAMURTI("KP (Krishnamurti)"),
    RAMAN("B.V. Raman"),
}

@Serializable
enum class NodeType(val label: String) { TRUE("True node"), MEAN("Mean node") }

/** How the Gulika / Mandi point is timed. */
@Serializable
enum class GulikaMethod(val label: String) {
    SATURN_START("Start of Saturn's portion"),
    SATURN_MIDDLE("Middle of Saturn's portion"),
    SATURN_END("End of Saturn's portion"),
    KERALA_GHATIKA("Kerala ghatika table (Mandi)"),
}

@Serializable
enum class HouseSystem(val label: String) {
    WHOLE_SIGN("Whole sign (rasi = bhava)"),
    EQUAL_FROM_LAGNA("Equal, lagna as bhava madhya"),
    PLACIDUS("Placidus (KP cusps)"),
}

@Serializable
enum class HoraMethod(val label: String) {
    UNEQUAL("Day and night each split into 12"),
    EQUAL_HOUR("60-minute horas from sunrise"),
}

@Serializable
data class CalcSettings(
    val ayanamsa: AyanamsaType = AyanamsaType.LAHIRI,
    val node: NodeType = NodeType.TRUE,
    val gulika: GulikaMethod = GulikaMethod.SATURN_START,
    val houses: HouseSystem = HouseSystem.WHOLE_SIGN,
    val hora: HoraMethod = HoraMethod.UNEQUAL,
    /** KP work always uses the KP ayanamsa and Placidus, whatever the main ayanamsa. */
    val kpUsesKpAyanamsa: Boolean = true,
)

@Serializable
data class Place(val name: String, val latitude: Double, val longitude: Double, val timeZoneId: String)

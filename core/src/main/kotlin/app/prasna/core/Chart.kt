package app.prasna.core

import kotlinx.serialization.Serializable
import kotlin.math.abs

@Serializable
data class PlanetInfo(
    val planet: Planet,
    val longitude: Double,
    val latitude: Double,
    val speed: Double,
    val retrograde: Boolean,
    val sign: Sign,
    val house: Int,
    val nakshatra: Int,
    val pada: Int,
    val starLord: Planet,
    val subLord: Planet,
    val subSubLord: Planet,
    val dignity: String,
    val dignityScore: Int,
    val combust: Boolean,
    val navamsa: Sign,
    val kpHouse: Int,
) {
    val degreeText get() = dms(longitude)
    val nakshatraName get() = Nakshatras.NAMES[nakshatra]
}

@Serializable
data class HouseInfo(val house: Int, val sign: Sign, val lord: Planet, val lordHouse: Int, val occupants: List<Planet>, val aspectedBy: List<Planet>)

@Serializable
data class Panchanga(
    val weekdayLord: Planet,
    val weekdayName: String,
    val tithi: Int,
    val tithiName: String,
    val paksha: String,
    val nakshatra: Int,
    val nakshatraName: String,
    val yoga: String,
    val karana: String,
    val horaLord: Planet,
    val horaNumber: Int,
    val horaStartMillis: Long,
    val horaEndMillis: Long,
    val sunriseMillis: Long?,
    val sunsetMillis: Long?,
    val isDaytime: Boolean,
    val moonWaxing: Boolean,
)

@Serializable
data class TajikaAspect(
    val a: Planet,
    val b: Planet,
    val angle: Int,
    val name: String,
    val friendly: Boolean,
    val orbUsed: Double,
    val distance: Double,
    val applying: Boolean,
    /** Days until exact, when applying; null otherwise. */
    val daysToExact: Double?,
) {
    val yoga get() = if (applying) "Ithasala" else "Easarapha"
}

@Serializable
data class Yoga(val name: String, val description: String, val favourable: Boolean, val citation: Citation)

@Serializable
data class SpecialPoint(val name: String, val longitude: Double, val note: String, val citation: Citation)

@Serializable
data class CalcNote(val topic: String, val text: String, val citation: Citation)

@Serializable
data class PrasnaChart(
    val utcMillis: Long,
    val place: Place,
    val settings: CalcSettings,
    val julianDayUt: Double,
    val ayanamsa: Double,
    val lagna: Double,
    val lagnaSign: Sign,
    val lagnaNakshatra: Int,
    val lagnaStarLord: Planet,
    val lagnaSubLord: Planet,
    val mc: Double,
    val planets: List<PlanetInfo>,
    val houses: List<HouseInfo>,
    val panchanga: Panchanga,
    val gulika: Double,
    val gulikaVariants: Map<GulikaMethod, Double>,
    val specialPoints: List<SpecialPoint>,
    val arudha: Sign?,
    val kpAyanamsa: Double,
    val kpCusps: List<KpCusp>,
    val kpHoraryNumber: Int?,
    val kpSignificators: KpSignificators,
    val rulingPlanets: RulingPlanets,
    val vedicAspects: Map<Planet, List<Int>>,
    val tajikaAspects: List<TajikaAspect>,
    val yogas: List<Yoga>,
    val notes: List<CalcNote>,
    /** Tropical apparent longitudes, kept for the NASA JPL comparison. */
    val tropical: Map<Planet, Double>,
    /** Tamil Prasannam (Jamakkol, Pancha Pakshi) and Prasna Marga Chatra/Vithi. */
    val tamil: TamilCalc? = null,
) {
    fun p(planet: Planet): PlanetInfo = planets.first { it.planet == planet }
    fun house(n: Int): HouseInfo = houses[(n - 1).mod(12)]
    fun signOfHouse(n: Int): Sign = lagnaSign.plus(n - 1)
    fun lordOfHouse(n: Int): Planet = signOfHouse(n).lord
    fun planetsInSign(s: Sign) = planets.filter { it.sign == s && it.planet.isClassical }
    fun varga(planet: Planet, v: Varga): Sign = vargaSign(p(planet).longitude, v)
    fun lagnaVarga(v: Varga): Sign = vargaSign(lagna, v)
}

object ChartBuilder {

    private val WEEKDAYS = listOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")
    private val TITHIS = listOf(
        "Prathama", "Dwitiya", "Tritiya", "Chaturthi", "Panchami", "Shashthi", "Saptami", "Ashtami",
        "Navami", "Dashami", "Ekadashi", "Dwadashi", "Trayodashi", "Chaturdashi",
    )
    private val YOGAS = listOf(
        "Vishkambha", "Priti", "Ayushman", "Saubhagya", "Shobhana", "Atiganda", "Sukarma", "Dhriti", "Shula",
        "Ganda", "Vriddhi", "Dhruva", "Vyaghata", "Harshana", "Vajra", "Siddhi", "Vyatipata", "Variyan",
        "Parigha", "Shiva", "Siddha", "Sadhya", "Shubha", "Shukla", "Brahma", "Indra", "Vaidhriti",
    )
    private val KARANAS = listOf("Bava", "Balava", "Kaulava", "Taitila", "Garaja", "Vanija", "Vishti")
    /** Hora sequence (descending orbital speed order): Saturn, Jupiter, Mars, Sun, Venus, Mercury, Moon. */
    private val HORA_ORDER = listOf(Planet.SATURN, Planet.JUPITER, Planet.MARS, Planet.SUN, Planet.VENUS, Planet.MERCURY, Planet.MOON)

    /** Kerala table: ghatikas after sunrise (day) / sunset (night) when Mandi rises, Sunday first. */
    private val MANDI_DAY = listOf(26, 22, 18, 14, 10, 6, 2)
    private val MANDI_NIGHT = listOf(10, 6, 2, 26, 22, 18, 14)

    fun build(
        utcMillis: Long,
        place: Place,
        settings: CalcSettings,
        arudha: Sign? = null,
        kpNumber: Int? = null,
        jamakkolNumber: Int? = null,
    ): PrasnaChart {
        val t = Ephemeris.time(utcMillis)
        val (_, _, eps) = Ephemeris.tilt(t)
        val ayan = Ephemeris.ayanamsa(settings.ayanamsa, t)
        val kpAyan = if (settings.kpUsesKpAyanamsa) Ephemeris.ayanamsa(AyanamsaType.KRISHNAMURTI, t) else ayan
        val ramc = Ephemeris.ramc(t, place.longitude)
        val ascTrop = Ephemeris.ascendantFromRamc(ramc, place.latitude, eps)
        val lagna = norm360(ascTrop - ayan)
        val lagnaSign = Sign.of(lagna)
        val mc = norm360(Ephemeris.mcFromRamc(ramc, eps) - ayan)

        // KP cusps: Placidus with the KP ayanamsa; a horary number fixes the ascendant instead.
        val kpRamc = if (kpNumber != null && kpNumber in 1..249) {
            val div = Kp.DIVISIONS[kpNumber - 1]
            Ephemeris.ramcForAscendant(norm360(div.start + kpAyan + 1e-6), place.latitude, eps)
        } else ramc
        val kpCuspLons = Ephemeris.placidus(kpRamc, place.latitude, eps).map { norm360(it - kpAyan) }
        val kpCusps = kpCuspLons.mapIndexed { i, l ->
            val lords = Kp.lords(l)
            KpCusp(i + 1, l, Sign.of(l), lords[0], lords[1], lords[2])
        }

        val bodies = Ephemeris.bodies(t, settings.node)
        val sun = bodies.first { it.planet == Planet.SUN }
        val sunSid = norm360(sun.tropical - ayan)
        val moonSid = norm360(bodies.first { it.planet == Planet.MOON }.tropical - ayan)
        val elong = norm360(moonSid - sunSid)

        val planets = bodies.map { b ->
            val sid = norm360(b.tropical - ayan)
            val retro = b.speed < 0 && !b.planet.isNode
            val lordsKp = Kp.lords(norm360(b.tropical - kpAyan))
            val dig = Knowledge.dignity(b.planet, sid)
            val orb = Knowledge.combustOrb(b.planet, retro)
            val combust = orb != null && abs(angDiff(sid, sunSid)) < orb
            PlanetInfo(
                b.planet, sid, b.latitude, b.speed, retro,
                Sign.of(sid), houseFrom(lagnaSign, Sign.of(sid)),
                Nakshatras.index(sid), Nakshatras.pada(sid),
                lordsKp[0], lordsKp[1], lordsKp[2],
                dig.label, dig.score, combust, vargaSign(sid, Varga.D9),
                KpAnalysis.houseOf(norm360(b.tropical - kpAyan), kpCuspLons),
            )
        }
        val pmap = planets.associateBy { it.planet }

        // Vedic aspects by whole sign.
        val vedicAspects = Planet.NINE.associateWith { p ->
            val from = pmap[p]!!.house
            Knowledge.specialAspects(p).map { (from + it - 2).mod(12) + 1 }
        }

        val houses = (1..12).map { h ->
            val s = lagnaSign.plus(h - 1)
            HouseInfo(
                h, s, s.lord, pmap[s.lord]!!.house,
                planets.filter { it.house == h && it.planet.isClassical }.map { it.planet },
                vedicAspects.filter { (p, hs) -> h in hs && !p.isNode }.keys.toList(),
            )
        }

        // Panchanga, hora, Gulika.
        val day = Ephemeris.vedicDay(utcMillis, place.latitude, place.longitude)
        val weekday = if (day != null) weekdayOf(day.sunriseMillis, place) else weekdayOf(utcMillis, place)
        val dayLord = Planet.ofWeekday(weekday)
        val isDay = day == null || utcMillis < day.sunsetMillis
        val (horaLord, horaNo, horaStart, horaEnd) = hora(utcMillis, day, dayLord, settings.hora)
        val tithiIdx = (elong / 12.0).toInt().coerceIn(0, 29)
        val paksha = if (tithiIdx < 15) "Shukla (waxing)" else "Krishna (waning)"
        val tithiName = when (tithiIdx) {
            14 -> "Purnima"
            29 -> "Amavasya"
            else -> TITHIS[tithiIdx % 15]
        }
        val karanaIdx = (elong / 6.0).toInt().coerceIn(0, 59)
        val karana = when (karanaIdx) {
            0 -> "Kimstughna"
            57 -> "Shakuni"
            58 -> "Chatushpada"
            59 -> "Naga"
            else -> KARANAS[(karanaIdx - 1) % 7]
        }
        val yogaIdx = (norm360(sunSid + moonSid) / Nakshatras.SPAN).toInt().coerceIn(0, 26)
        val panchanga = Panchanga(
            dayLord, WEEKDAYS[weekday], tithiIdx + 1, tithiName, paksha, Nakshatras.index(moonSid),
            Nakshatras.NAMES[Nakshatras.index(moonSid)], YOGAS[yogaIdx], karana,
            horaLord, horaNo, horaStart, horaEnd, day?.sunriseMillis, day?.sunsetMillis, isDay, tithiIdx < 15,
        )

        val gulikaVariants = GulikaMethod.entries.associateWith { m ->
            gulikaTime(m, day, weekday, isDay)?.let { Ephemeris.siderealAscendant(it, place.latitude, place.longitude, settings.ayanamsa) } ?: Double.NaN
        }
        val gulika = gulikaVariants[settings.gulika]!!.let { if (it.isNaN()) lagna else it }

        val rahu = pmap[Planet.RAHU]!!.longitude
        val tri = norm360(lagna + moonSid + gulika)
        val chatu = norm360(tri + sunSid)
        val pancha = norm360(chatu + rahu)
        val special = listOf(
            SpecialPoint("Gulika / Mandi", gulika, settings.gulika.label, cite("PHD")),
            SpecialPoint("Trisphuta", tri, "Lagna + Moon + Gulika", cite("PM", "Part I, Ch. 5, st. 17-18, p.78")),
            SpecialPoint("Chatusphuta", chatu, "Trisphuta + Sun", cite("PM", "Part I, Ch. 5, st. 17-18, p.78")),
            SpecialPoint("Panchasphuta", pancha, "Chatusphuta + Rahu", cite("PM", "Part I, Ch. 5, st. 17-18, p.78")),
            SpecialPoint("Pranasphuta", norm360(lagna * 5 + gulika), "Lagna x 5 + Gulika", cite("PM", "Part I, Ch. 5, st. 19, p.79")),
            SpecialPoint("Dehasphuta", norm360(moonSid * 8 + gulika), "Moon x 8 + Gulika", cite("PM", "Part I, Ch. 5, st. 19, p.79")),
            SpecialPoint("Mrityusphuta", norm360(gulika * 7 + sunSid), "Gulika x 7 + Sun", cite("PM", "Part I, Ch. 5, st. 19, p.79")),
            SpecialPoint("Midheaven (MC)", mc, "Meridian degree", cite("MEEUS")),
        )

        val lagnaLords = Kp.lords(norm360(lagna - ayan + kpAyan))
        val moonKp = Kp.lords(norm360(moonSid - ayan + kpAyan))
        val kpLagna = kpCuspLons[0]
        val kpLagnaLords = Kp.lords(kpLagna)
        val ruling = RulingPlanets(
            dayLord, moonKp[0], Sign.of(norm360(moonSid - ayan + kpAyan)).lord,
            kpLagnaLords[0], Sign.of(kpLagna).lord, moonKp[1], kpLagnaLords[1],
        )
        val kpLons = planets.filter { it.planet.isClassical }.associate { it.planet to norm360(bodies.first { b -> b.planet == it.planet }.tropical - kpAyan) }
        val significators = KpAnalysis.significators(kpLons, kpCuspLons)

        val tajika = tajikaAspects(planets)
        val yogas = yogas(planets, lagnaSign, pmap, panchanga.moonWaxing)

        val notes = listOf(
            CalcNote("Planet positions", "Geocentric apparent positions from Astronomy Engine (VSOP87 planets, Chapront lunar theory), cross-checkable against NASA JPL Horizons in Settings.", cite("AE")),
            CalcNote("Ayanamsa", "${settings.ayanamsa.label} = ${dms(ayan, false)} (mean value carried by IAU 2006 general precession, plus nutation).", cite(if (settings.ayanamsa == AyanamsaType.LAHIRI) "ICRC" else "CAP")),
            CalcNote("Ascendant", "Lagna from local apparent sidereal time, true obliquity ${"%.4f".format(eps)}° and latitude ${"%.4f".format(place.latitude)}°.", cite("MEEUS")),
            CalcNote("Rahu/Ketu", "${settings.node.label}. Ketu is exactly opposite Rahu.", cite("MEEUS")),
            CalcNote("Sunrise", "Upper limb of the Sun on the horizon with standard refraction. The Vedic day runs sunrise to sunrise.", cite("AE")),
            CalcNote("Hora", "${settings.hora.label}; first hora of the day belongs to the weekday lord.", cite("SS")),
            CalcNote("Gulika/Mandi", settings.gulika.label, cite(if (settings.gulika == GulikaMethod.KERALA_GHATIKA) "PM" else "PHD")),
            CalcNote("KP cusps", "Placidus cusps with the KP ayanamsa (${dms(kpAyan, false)})" + (kpNumber?.let { "; ascendant fixed by horary number $it" } ?: "") + ".", cite("KP6")),
        )

        return PrasnaChart(
            utcMillis, place, settings, Ephemeris.julianDayUt(t), ayan, lagna, lagnaSign,
            Nakshatras.index(lagna), lagnaLords[0], lagnaLords[1], mc,
            planets, houses, panchanga, gulika, gulikaVariants, special, arudha,
            kpAyan, kpCusps, kpNumber, significators, ruling, vedicAspects, tajika, yogas, notes,
            bodies.associate { it.planet to it.tropical },
            tamil(utcMillis, place, day, weekday, panchanga.moonWaxing, sunSid, lagnaSign, arudha, jamakkolNumber),
        )
    }

    private fun tamil(utc: Long, place: Place, day: Ephemeris.SunTimes?, weekday: Int, waxing: Boolean, sunSid: Double, lagnaSign: Sign, arudha: Sign?, number: Int?): TamilCalc {
        val sun = day?.let { Tamil.SunTimesLite(it.sunriseMillis, it.sunsetMillis, it.nextSunriseMillis) }
        val vithi = Tamil.vithi(Sign.of(sunSid))
        return TamilCalc(
            runCatching { Tamil.jamakkol(utc, place, sun, sunSid, number) }.getOrNull(),
            runCatching { Tamil.panchaPakshi(utc, sun, weekday, waxing) }.getOrNull(),
            ChatraVithi(vithi, arudha?.let { Tamil.chatra(lagnaSign, it, vithi) }),
        )
    }

    private fun weekdayOf(utcMillis: Long, place: Place): Int {
        val zone = runCatching { java.time.ZoneId.of(place.timeZoneId) }.getOrDefault(java.time.ZoneOffset.UTC)
        val dow = java.time.Instant.ofEpochMilli(utcMillis).atZone(zone).dayOfWeek.value // Mon=1..Sun=7
        return dow % 7 // Sunday = 0
    }

    private data class Hora(val lord: Planet, val number: Int, val start: Long, val end: Long)

    private fun hora(utc: Long, day: Ephemeris.SunTimes?, dayLord: Planet, method: HoraMethod): Hora {
        if (day == null) return Hora(dayLord, 1, utc, utc)
        val startIdx = HORA_ORDER.indexOf(dayLord)
        val (n, s, e) = when (method) {
            HoraMethod.EQUAL_HOUR -> {
                val n = ((utc - day.sunriseMillis) / 3_600_000L).toInt().coerceIn(0, 23)
                Triple(n, day.sunriseMillis + n * 3_600_000L, day.sunriseMillis + (n + 1) * 3_600_000L)
            }
            HoraMethod.UNEQUAL -> if (utc < day.sunsetMillis) {
                val len = (day.sunsetMillis - day.sunriseMillis) / 12.0
                val n = ((utc - day.sunriseMillis) / len).toInt().coerceIn(0, 11)
                Triple(n, (day.sunriseMillis + n * len).toLong(), (day.sunriseMillis + (n + 1) * len).toLong())
            } else {
                val len = (day.nextSunriseMillis - day.sunsetMillis) / 12.0
                val k = ((utc - day.sunsetMillis) / len).toInt().coerceIn(0, 11)
                Triple(12 + k, (day.sunsetMillis + k * len).toLong(), (day.sunsetMillis + (k + 1) * len).toLong())
            }
        }
        return Hora(HORA_ORDER[(startIdx + n) % 7], n + 1, s, e)
    }

    /** Moment whose ascendant gives Gulika/Mandi. */
    private fun gulikaTime(m: GulikaMethod, day: Ephemeris.SunTimes?, weekday: Int, isDay: Boolean): Long? {
        day ?: return null
        val start = if (isDay) day.sunriseMillis else day.sunsetMillis
        val end = if (isDay) day.sunsetMillis else day.nextSunriseMillis
        val len = (end - start).toDouble()
        if (m == GulikaMethod.KERALA_GHATIKA) {
            val gh = if (isDay) MANDI_DAY[weekday] else MANDI_NIGHT[weekday]
            return (start + len * gh / 30.0).toLong()
        }
        // Parts' lords run in weekday order from the day lord (by day) or from the 5th lord (by night).
        val first = if (isDay) weekday else (weekday + 4) % 7
        val satPart = (6 - first).mod(7)
        val part = len / 8.0
        val frac = when (m) {
            GulikaMethod.SATURN_START -> 0.0
            GulikaMethod.SATURN_MIDDLE -> 0.5
            else -> 1.0
        }
        return (start + part * (satPart + frac)).toLong()
    }

    private val TAJIKA_ANGLES = listOf(0 to "Conjunction", 60 to "Sextile", 90 to "Square", 120 to "Trine", 180 to "Opposition")

    fun tajikaAspects(planets: List<PlanetInfo>): List<TajikaAspect> {
        val seven = planets.filter { it.planet in Planet.SEVEN }
        val out = mutableListOf<TajikaAspect>()
        for (i in seven.indices) for (j in i + 1 until seven.size) {
            val a = seven[i]
            val b = seven[j]
            val d = angDiff(b.longitude, a.longitude) // b - a
            val sep = abs(d)
            val rate = (b.speed - a.speed) * (if (d >= 0) 1 else -1) // d(sep)/dt
            val orb = (Knowledge.deeptamsa(a.planet) + Knowledge.deeptamsa(b.planet)) / 2.0
            for ((ang, name) in TAJIKA_ANGLES) {
                val dist = sep - ang
                if (abs(dist) <= orb) {
                    val applying = dist * rate < 0
                    val days = if (applying && abs(rate) > 1e-6) abs(dist / rate) else null
                    out += TajikaAspect(a.planet, b.planet, ang, name, ang == 60 || ang == 120, orb, abs(dist), applying, days)
                }
            }
        }
        return out.sortedBy { it.distance }
    }

    private fun yogas(planets: List<PlanetInfo>, lagna: Sign, pm: Map<Planet, PlanetInfo>, waxing: Boolean): List<Yoga> {
        val out = mutableListOf<Yoga>()
        val moon = pm[Planet.MOON]!!
        fun fromMoon(p: Planet) = houseFrom(moon.sign, pm[p]!!.sign)
        val jFromMoon = fromMoon(Planet.JUPITER)
        if (jFromMoon in listOf(1, 4, 7, 10)) out += Yoga("Gajakesari", "Jupiter in a kendra from the Moon.", true, cite("BPHS"))
        if (pm[Planet.SUN]!!.sign == pm[Planet.MERCURY]!!.sign) out += Yoga("Budha-Aditya", "Sun and Mercury in the same sign.", true, cite("PHD"))
        if (moon.sign == pm[Planet.MARS]!!.sign) out += Yoga("Chandra-Mangala", "Moon and Mars together.", true, cite("PHD"))
        val around = Planet.SEVEN.filter { it != Planet.SUN && it != Planet.MOON }
        val in2 = around.any { fromMoon(it) == 2 }
        val in12 = around.any { fromMoon(it) == 12 }
        when {
            in2 && in12 -> out += Yoga("Durudhura", "Planets (other than the Sun) on both sides of the Moon.", true, cite("BJ", "Chapter 13"))
            in2 -> out += Yoga("Sunapha", "A planet (other than the Sun) in the 2nd from the Moon.", true, cite("BJ", "Chapter 13"))
            in12 -> out += Yoga("Anapha", "A planet (other than the Sun) in the 12th from the Moon.", true, cite("BJ", "Chapter 13"))
            else -> out += Yoga("Kemadruma", "No planet (other than the Sun) on either side of the Moon. Weakens the Moon.", false, cite("BJ", "Chapter 13"))
        }
        val mahapurusha = mapOf(Planet.MARS to "Ruchaka", Planet.MERCURY to "Bhadra", Planet.JUPITER to "Hamsa", Planet.VENUS to "Malavya", Planet.SATURN to "Sasa")
        for ((p, n) in mahapurusha) {
            val pi = pm[p]!!
            if (pi.house in listOf(1, 4, 7, 10) && (pi.dignityScore >= 3)) out += Yoga("$n (Mahapurusha)", "${p.english} in own sign or exalted in a kendra.", true, cite("PHD", "Chapter 6"))
        }
        val malefics = listOf(Planet.SUN, Planet.MARS, Planet.SATURN, Planet.RAHU, Planet.KETU) + (if (!waxing) listOf(Planet.MOON) else emptyList())
        val benefics = listOf(Planet.JUPITER, Planet.VENUS, Planet.MERCURY) + (if (waxing) listOf(Planet.MOON) else emptyList())
        val h2 = planets.filter { it.house == 2 }.map { it.planet }
        val h12 = planets.filter { it.house == 12 }.map { it.planet }
        if (h2.any { it in malefics } && h12.any { it in malefics }) out += Yoga("Papakartari on Lagna", "Malefics in the 2nd and 12th hem in the Lagna: obstacles to the querent.", false, cite("PHD"))
        if (h2.any { it in benefics } && h12.any { it in benefics }) out += Yoga("Subhakartari on Lagna", "Benefics in the 2nd and 12th protect the Lagna.", true, cite("PHD"))
        return out
    }
}

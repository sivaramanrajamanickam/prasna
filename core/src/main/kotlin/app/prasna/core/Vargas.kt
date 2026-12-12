package app.prasna.core

/** Divisional charts (vargas) as defined in Brihat Parashara Hora Shastra, chapter on the sixteen vargas. */
enum class Varga(val division: Int, val code: String, val label: String, val use: String) {
    D1(1, "D1", "Rasi", "Body, overall chart"),
    D2(2, "D2", "Hora", "Wealth"),
    D3(3, "D3", "Drekkana", "Siblings, courage; also disease and thieves in Prasna"),
    D4(4, "D4", "Chaturthamsa", "Property, fortune"),
    D7(7, "D7", "Saptamsa", "Children"),
    D9(9, "D9", "Navamsa", "Marriage, strength of planets"),
    D10(10, "D10", "Dasamsa", "Career"),
    D12(12, "D12", "Dwadasamsa", "Parents"),
    D16(16, "D16", "Shodasamsa", "Vehicles, comforts"),
    D20(20, "D20", "Vimsamsa", "Spiritual pursuits"),
    D24(24, "D24", "Chaturvimsamsa", "Education"),
    D27(27, "D27", "Bhamsa", "Strength and weakness"),
    D30(30, "D30", "Trimsamsa", "Misfortune, illness"),
    D40(40, "D40", "Khavedamsa", "Auspicious and inauspicious effects"),
    D45(45, "D45", "Akshavedamsa", "General indications"),
    D60(60, "D60", "Shashtiamsa", "General indications, past karma");

    fun signOf(siderealLon: Double): Sign = vargaSign(siderealLon, this)
}

fun vargaSign(lon: Double, v: Varga): Sign {
    val l = norm360(lon)
    val s = Sign.of(l)
    val d = l % 30.0
    val part = (d / (30.0 / v.division)).toInt().coerceIn(0, v.division - 1)
    return when (v) {
        Varga.D1 -> s
        // Odd sign: first half Sun (Leo), second Moon (Cancer); even sign reversed.
        Varga.D2 -> if (s.isOdd) (if (part == 0) Sign.LEO else Sign.CANCER) else (if (part == 0) Sign.CANCER else Sign.LEO)
        // 1st, 5th and 9th from the sign.
        Varga.D3 -> s.plus(part * 4)
        // 1st, 4th, 7th, 10th from the sign.
        Varga.D4 -> s.plus(part * 3)
        // Odd: from the sign; even: from the 7th.
        Varga.D7 -> (if (s.isOdd) s else s.plus(6)).plus(part)
        // Movable from itself, fixed from 9th, dual from 5th (same as fire->Aries, earth->Capricorn, air->Libra, water->Cancer).
        Varga.D9 -> when (s.modality) {
            Modality.MOVABLE -> s
            Modality.FIXED -> s.plus(8)
            Modality.DUAL -> s.plus(4)
        }.plus(part)
        // Odd: from the sign; even: from the 9th.
        Varga.D10 -> (if (s.isOdd) s else s.plus(8)).plus(part)
        Varga.D12 -> s.plus(part)
        // Movable from Aries, fixed from Leo, dual from Sagittarius.
        Varga.D16 -> when (s.modality) {
            Modality.MOVABLE -> Sign.ARIES
            Modality.FIXED -> Sign.LEO
            Modality.DUAL -> Sign.SAGITTARIUS
        }.plus(part)
        // Movable from Aries, fixed from Sagittarius, dual from Leo.
        Varga.D20 -> when (s.modality) {
            Modality.MOVABLE -> Sign.ARIES
            Modality.FIXED -> Sign.SAGITTARIUS
            Modality.DUAL -> Sign.LEO
        }.plus(part)
        // Odd from Leo, even from Cancer.
        Varga.D24 -> (if (s.isOdd) Sign.LEO else Sign.CANCER).plus(part)
        // Fire from Aries, earth from Cancer, air from Libra, water from Capricorn.
        Varga.D27 -> when (s.element) {
            Element.FIRE -> Sign.ARIES
            Element.EARTH -> Sign.CANCER
            Element.AIR -> Sign.LIBRA
            Element.WATER -> Sign.CAPRICORN
        }.plus(part)
        Varga.D30 -> trimsamsa(s, d)
        // Odd from Aries, even from Libra.
        Varga.D40 -> (if (s.isOdd) Sign.ARIES else Sign.LIBRA).plus(part)
        // Movable from Aries, fixed from Leo, dual from Sagittarius.
        Varga.D45 -> when (s.modality) {
            Modality.MOVABLE -> Sign.ARIES
            Modality.FIXED -> Sign.LEO
            Modality.DUAL -> Sign.SAGITTARIUS
        }.plus(part)
        Varga.D60 -> s.plus(part)
    }
}

/** Unequal trimsamsa: odd signs Mars 5, Saturn 5, Jupiter 8, Mercury 7, Venus 5; even reversed. */
private fun trimsamsa(s: Sign, d: Double): Sign = if (s.isOdd) when {
    d < 5 -> Sign.ARIES
    d < 10 -> Sign.AQUARIUS
    d < 18 -> Sign.SAGITTARIUS
    d < 25 -> Sign.GEMINI
    else -> Sign.LIBRA
} else when {
    d < 5 -> Sign.TAURUS
    d < 12 -> Sign.VIRGO
    d < 20 -> Sign.PISCES
    d < 25 -> Sign.CAPRICORN
    else -> Sign.SCORPIO
}

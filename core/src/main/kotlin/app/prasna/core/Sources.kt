package app.prasna.core

import kotlinx.serialization.Serializable

/** How exactly a citation has been located in the book. */
@Serializable
enum class Precision(val label: String) {
    VERSE("Verse/page pinned"),
    CHAPTER("Chapter located, verse not pinned"),
    BOOK("Book-level reference, chapter and verse not yet pinned"),
}

@Serializable
enum class SystemTag(val label: String) {
    CLASSICAL("Classical Prasna"),
    KERALA("Kerala Prasna"),
    TAJIKA("Tajika"),
    KP("Krishnamurti Paddhati"),
    TAMIL("Tamil Prasannam"),
    PARASHARI("Parashari (supporting)"),
    ASTRONOMY("Astronomy / calculation"),
}

@Serializable
data class Source(
    val id: String,
    val title: String,
    val author: String,
    val translator: String = "",
    val language: String = "Sanskrit",
    val system: SystemTag = SystemTag.CLASSICAL,
    /** Where the reader can look the book up. Never a pirated copy. */
    val link: String = "",
    val note: String = "",
)

@Serializable
data class Citation(
    val sourceId: String,
    val location: String = "",
    val precision: Precision = Precision.BOOK,
    /** Page number in an imported PDF, when the rule came from one. */
    val page: Int? = null,
)

private fun archive(q: String) = "https://archive.org/search?query=" + q.replace(' ', '+')

object Sources {
    val ALL: List<Source> = listOf(
        Source("PM", "Prasna Marga", "Harihara (Kerala, 1649 CE)", "B.V. Raman (Parts I and II)", "Sanskrit / English",
            SystemTag.KERALA, archive("prasna marga"), "The main Kerala Prasna text: Arudha, sphutas, Ashtamangala, omens."),
        Source("PT", "Prasna Tantra", "Neelakantha (16th century)", "B.V. Raman", "Sanskrit / English",
            SystemTag.CLASSICAL, archive("prasna tantra"), "Horary rules using Tajika yogas (Ithasala, Easarapha) for each kind of question."),
        Source("SP", "Shatpanchasika", "Prithuyasas, son of Varahamihira", "", "Sanskrit / English",
            SystemTag.CLASSICAL, archive("shatpanchasika"), "56 verses on horary: travel, victory, lost articles, illness."),
        Source("DV", "Daivajna Vallabha", "attributed to Varahamihira", "", "Sanskrit",
            SystemTag.CLASSICAL, archive("daivajna vallabha")),
        Source("PJ", "Prasna Jnana", "Bhattotpala", "S.S. Sareen", "Sanskrit / English",
            SystemTag.CLASSICAL, archive("prasna jnana bhattotpala")),
        Source("BD", "Bhuvana Deepika", "Padmaprabha Suri", "", "Sanskrit / English",
            SystemTag.CLASSICAL, archive("bhuvana deepika"), "36 question categories, including theft, travel and disease."),
        Source("CH", "Chappanna (Prasna Shastra)", "traditional", "B. Suryanarain Rao", "Sanskrit / English",
            SystemTag.CLASSICAL, archive("chappanna")),
        Source("BJ", "Brihat Jataka", "Varahamihira (6th century)", "", "Sanskrit / English",
            SystemTag.PARASHARI, archive("brihat jataka")),
        Source("BPHS", "Brihat Parashara Hora Shastra", "attributed to Maharishi Parashara", "R. Santhanam / G.C. Sharma",
            "Sanskrit / English", SystemTag.PARASHARI, archive("brihat parasara hora sastra")),
        Source("PHD", "Phaladeepika", "Mantreswara", "", "Sanskrit / English",
            SystemTag.PARASHARI, archive("phaladeepika")),
        Source("SAR", "Saravali", "Kalyana Varma", "", "Sanskrit / English",
            SystemTag.PARASHARI, archive("saravali")),
        Source("UK", "Uttara Kalamrita", "Kalidasa", "", "Sanskrit / English",
            SystemTag.PARASHARI, archive("uttara kalamrita")),
        Source("TN", "Tajika Neelakanthi", "Neelakantha", "", "Sanskrit / English",
            SystemTag.TAJIKA, archive("tajika neelakanthi"), "Tajika aspects, orbs (deeptamsa) and the 16 yogas."),
        Source("MC", "Muhurta Chintamani", "Rama Daivajna", "", "Sanskrit / English",
            SystemTag.PARASHARI, archive("muhurta chintamani")),
        Source("SS", "Surya Siddhanta", "traditional", "Ebenezer Burgess (1860)", "Sanskrit / English",
            SystemTag.ASTRONOMY, archive("surya siddhanta burgess"), "Combustion distances; the 1860 Burgess translation is public domain."),
        Source("KP1", "KP Reader I-III (Fundamentals, Stellar Astrology, Predictive)", "K.S. Krishnamurti", "", "English",
            SystemTag.KP, archive("krishnamurti padhdhati reader")),
        Source("KP6", "KP Reader VI: Horary Astrology", "K.S. Krishnamurti", "", "English",
            SystemTag.KP, archive("krishnamurti horary astrology"), "Horary numbers 1-249, cuspal sub-lord, ruling planets."),
        Source("KPH", "Horary Astrology - Krishnamurti Padhdhati Advanced Stellar System", "K.S. Krishnamurti", "", "English",
            SystemTag.KP, archive("krishnamurti horary astrology"), "Mahabala Publishers. Page numbers are PDF pages of the scanned edition. Rules paraphrased, not quoted."),
        Source("KPT", "The Times Horary Astrology", "Dr. Arastu Prabhaker", "", "English",
            SystemTag.KP, "", "KP horary with 50 worked cases. Rules paraphrased, not quoted."),
        Source("WPOR", "Porutham Explained: the 10 Poruthams of South Indian marriage matching", "HinduTone (web)", "", "English",
            SystemTag.CLASSICAL, "https://hindutone.com/astrology/porutham-10-poruthams-south-indian-marriage-matching/", "Web reference used for the Rajju groups and Mahendra counts."),
        Source("WRAJ", "Rajju in marriage (Rajju porutham)", "Hindu Blog (web)", "", "English",
            SystemTag.CLASSICAL, "https://www.hindu-blog.com/2018/05/rajju-in-marriage-rajju-porutham-for.html", "Web reference for the five Rajju groups and their effects."),
        Source("WYON", "Yoni (species) of the nakshatras", "selfrealisation.net (web)", "", "English",
            SystemTag.CLASSICAL, "https://selfrealisation.net/UK/VedicAstrology/species.htm", "Web table of the yoni animal and sex of each nakshatra."),
        Source("WVAR", "Varna Kuta (Ashta Kuta matching)", "Drik Panchang (web)", "", "English",
            SystemTag.CLASSICAL, "https://www.drikpanchang.com/tutorials/jyotisha/kundali-match/ashta-kuta/varna-kuta.html", "Varna of each Moon sign; boy's varna equal or higher agrees."),
        Source("WGOT", "Nakshatra gotras", "selfrealisation.net (web, after Kalaprakashika)", "", "English",
            SystemTag.CLASSICAL, "https://selfrealisation.net/UK/VedicAstrology/gotra.htm", "Seven rishi groups of four stars each (Abhijit counted)."),
        Source("WPAK", "Pancha Pakshi birth birds", "Hindu Blog (web)", "", "English",
            SystemTag.TAMIL, "https://www.hindu-blog.com/2018/10/pacha-pakshi-shastra-hindu-astrology-birth-bird-astrology.html", "Birth bird by star, waxing and waning Moon."),
        Source("WMOON", "Moon in Prashna: why it indicates the querent's mind", "AstroSight (web)", "", "English",
            SystemTag.CLASSICAL, "https://astrosight.ai/prashna/moon-in-prashna-why-it-indicates-the-querents-mind", "The Moon's house shows what the querent's mind is on; the Moon is the querent's second representative with the Lagna lord."),
        Source("WDV", "Daivajna Vallabha, Ch. 10 Manomushti-chinta (Sanskrit text)", "sanskritdocuments.org (web)", "", "Sanskrit",
            SystemTag.CLASSICAL, "https://sanskritdocuments.org/doc_z_misc_sociology_astrology/daivaGYavallabha.html", "Online Sanskrit text of Daivajna Vallabha; Ch. 10 st. 1-4 read for the person in the querent's mind (paraphrased from a machine-assisted reading; check against the verse)."),
        Source("GEN", "General horary practice (no verse pinned)", "widely taught; not tied to one book", "", "English",
            SystemTag.CLASSICAL, "", "A working principle used by Prasna and KP astrologers. The app shows it so you can weigh it, but it is not pinned to a verse."),
        Source("KHU", "Horary Astrology & Cuspal Interlinks", "S.P. Khullar", "", "English", SystemTag.KP, ""),
        Source("JAM", "Jamakkol (Samakkol) Arudam", "Tamil tradition", "", "Tamil", SystemTag.TAMIL,
            archive("jamakkol prasannam"), "Udhayam, Aarudam, Kavippu and the eight jama grahas."),
        Source("JKG", "Jamakkol Prasannam", "Tirupur S. Gopalakrishnan", "", "Tamil", SystemTag.TAMIL,
            archive("jamakkol prasannam gopalakrishnan"), "Standard Tamil text on Jamakkol. Steps in the app follow the worked lessons at jamakkolarudam.blogspot.com and the Rajvidya Library Jamakol articles, which cite this book; chapters not yet pinned."),
        Source("JKB", "Jamakkol lessons (Tamil, with worked examples)", "jamakkolarudam.blogspot.com", "", "Tamil", SystemTag.TAMIL,
            "https://jamakkolarudam.blogspot.com/", "Udhayam timing from sunrise/sunset, Aarudam by 5-minute steps, Surya Veedhi and Kavippu with three worked examples."),
        Source("RVL", "Jamakol Prashnam articles", "Rajvidya Library (Dr. Ravindra Magar)", "", "English", SystemTag.TAMIL,
            "https://rajvidya.com/wiki/article/udhayam-aarudam-kavippu-three-pillars-of-jamakol/", "Interpretation of Udhayam, Aarudam, Kavippu; jama graha ring convention."),
        Source("PPK", "Biorhythms of Natal Moon (Mysteries of Pancha Pakshi)", "U.S. Pulippani", "", "English", SystemTag.TAMIL,
            archive("pancha pakshi pulippani"), "Pancha Pakshi activity tables; Shukla paksha tables in the app taken as reproduced in VedAstro's Pancha Pakshi series, Part 5."),
        Source("ICRC", "Report of the Calendar Reform Committee (Lahiri ayanamsa)", "Govt. of India, 1955", "", "English",
            SystemTag.ASTRONOMY, archive("calendar reform committee report 1955")),
        Source("MEEUS", "Astronomical Algorithms (2nd ed.)", "Jean Meeus", "", "English", SystemTag.ASTRONOMY, ""),
        Source("AE", "Astronomy Engine", "Don Cross (MIT licence)", "", "Software", SystemTag.ASTRONOMY,
            "https://github.com/cosinekitty/astronomy", "VSOP87 planets, Chapront lunar theory, IAU 2000B nutation; tested against JPL Horizons."),
        Source("JPL", "JPL Horizons ephemeris service", "NASA Jet Propulsion Laboratory", "", "Online", SystemTag.ASTRONOMY,
            "https://ssd.jpl.nasa.gov/horizons/"),
        Source("CAP", "Expressions for IAU 2000 precession quantities", "Capitaine, Wallace & Chapront (2003)", "", "English",
            SystemTag.ASTRONOMY, ""),
    )

    private val byId = ALL.associateBy { it.id }
    fun get(id: String): Source? = byId[id]

    /** Large libraries Siva bookmarked, shown in the Library screen. */
    val LIBRARIES = listOf(
        "Internet Archive: Prasna astrology" to "https://archive.org/search?query=prasna+astrology",
        "Vedic Pupil classical library" to "https://vedicpupil.in/library",
        "Dekho Panchang Jyotish library" to "https://dekhopanchang.com/en/learn/library",
        "Shyamasundara Dasa: recommended books" to "https://www.shyamasundaradasa.com/jyotish/study/books.html",
        "Internet Archive: Tamil Prasannam" to "https://archive.org/search?query=prasannam",
    )
}

fun cite(id: String, location: String = "", precision: Precision = if (location.isBlank()) Precision.BOOK else Precision.CHAPTER) =
    Citation(id, location, precision)

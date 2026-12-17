package app.prasna.core

/**
 * Areas of life (significations) of each house and how planets touching the house act on each one.
 * Significations after BPHS Ch. 11 and Phaladeepika Ch. 1 & 15; planet natures after BPHS Ch. 3 and
 * Phaladeepika Ch. 2. Effects are paraphrased, grouped by the kind of planet that touches the house:
 * fiery malefics (Sun, Mars), Saturn, the nodes (Rahu, Ketu) and benefics (Jupiter, Venus, bright Moon,
 * unafflicted Mercury). A "+" effect helps the area, "-" harms it.
 */
data class Signification(
    val id: String,
    val house: Int,
    val name: String,
    val karakas: List<Planet>,
    val fire: String,
    val saturn: String,
    val nodes: String,
    val good: String,
    /** A relative: judged also from the karaka as that person's own Lagna (Phaladeepika Ch. 15 st. 22-25). */
    val relative: Boolean = false,
)

data class SigLine(val text: String, val weight: Int, val citation: Citation)
data class SigReading(val sig: Signification, val score: Int, val label: String, val lines: List<SigLine>) {
    val headline get() = lines.filter { it.weight != 0 }.maxByOrNull { kotlin.math.abs(it.weight) }?.text ?: "No strong influence either way."
}

object Significations {
    private val S = Planet.SUN; private val MO = Planet.MOON; private val MA = Planet.MARS; private val ME = Planet.MERCURY
    private val J = Planet.JUPITER; private val V = Planet.VENUS; private val SA = Planet.SATURN; private val K = Planet.KETU

    val ALL: List<Signification> = listOf(
        // 1st
        Signification("body", 1, "Body and health", listOf(S),
            "-fevers, inflammation, cuts, headaches, high blood pressure", "-fatigue, chronic weakness, joint or nerve pain, slow recovery",
            "-unclear illness, poisoning, allergies, anxiety about health", "+good vitality, quick recovery, a healthy glow"),
        Signification("self", 1, "Personality and confidence", listOf(S),
            "-anger, ego clashes, rash decisions", "-low confidence, pessimism, a heavy heart", "-confusion about direction, restlessness",
            "+confidence, good judgement, likeable nature"),
        Signification("fame", 1, "Reputation and standing", listOf(S, J),
            "-harsh image, conflicts with authority", "-reputation slow to grow, being overlooked", "-scandal or misunderstanding",
            "+respect and good name"),
        // 2nd
        Signification("wealth", 2, "Wealth and savings", listOf(J),
            "-money spent hastily, losses through quarrels or government", "-slow accumulation, savings drained by duty", "-money lost through deception or sudden expense",
            "+savings grow, steady money"),
        Signification("family", 2, "Family life", listOf(J),
            "-quarrels at home, harsh words in the family", "-coldness or separation in the family, burdens of duty", "-misunderstandings, a split in the family",
            "+family harmony and support"),
        Signification("speech", 2, "Speech", listOf(ME),
            "-harsh or hurtful speech", "-few words, slow or sad speech", "-misleading talk, lies, gossip",
            "+sweet, persuasive speech"),
        Signification("food", 2, "Food and eating", listOf(MO),
            "-spicy food, acidity, irregular meals", "-poor or stale food, a dull appetite", "-bad eating habits, food poisoning",
            "+good food and enjoyment of meals"),
        // 3rd
        Signification("siblings", 3, "Younger siblings", listOf(MA),
            "+bold siblings, though with some friction", "-delay or distance with siblings, few siblings", "-unusual siblings or estrangement",
            "+helpful, prospering siblings", relative = true),
        Signification("courage", 3, "Courage and effort", listOf(MA),
            "+courage, drive, success through effort", "+persistent effort that pays off slowly", "+daring, risk-taking success",
            "+cooperation, gentle persuasion; less fighting spirit"),
        Signification("shorttrip", 3, "Short trips and messages", listOf(ME),
            "-hurried trips, accidents on the road", "-tiring, delayed trips", "-confusing messages, misplaced documents",
            "+pleasant trips and good news"),
        Signification("writing", 3, "Writing, media and skills", listOf(ME),
            "+sharp, forceful communication", "-slow output, writer's block", "+unusual, viral or technical skills",
            "+fine writing, arts and skills"),
        // 4th
        Signification("mother", 4, "Mother", listOf(MO),
            "-quarrels with the mother or heat-related illness for her", "-the mother's health strained, emotional distance, burdens", "-worry about the mother, unclear illness, separation",
            "+the mother is well and supportive", relative = true),
        Signification("home", 4, "Home, land and property", listOf(MA),
            "-disputes over property, fire or damage risk", "-old or troubled property, delays in buying", "-legal tangles or unusual property, frequent moves",
            "+a comfortable home, property gains"),
        Signification("vehicle", 4, "Vehicles", listOf(V),
            "-accidents or engine trouble", "-old vehicles, breakdowns, delay in buying", "-sudden vehicle problems or unusual vehicles",
            "+good vehicles and comfort in travel"),
        Signification("education", 4, "Basic education", listOf(ME),
            "-interruptions or quarrels at school", "-slow progress in studies", "-distraction, a change of course",
            "+good learning and results"),
        Signification("peace", 4, "Peace of mind and happiness", listOf(MO),
            "-irritation, restlessness at home", "-gloom, worry, loneliness", "-anxiety, disturbed sleep, fears",
            "+contentment and peace"),
        // 5th
        Signification("children", 5, "Children", listOf(J),
            "-health worries over children, few children, difficult birth", "-delay in children or worry over them", "-problems in conception, unusual circumstances with children",
            "+children are blessed and happy", relative = true),
        Signification("intellect", 5, "Intelligence and studies", listOf(J, ME),
            "+a sharp but impatient mind", "-slow, deep but heavy thinking; exam delays", "-confused or unorthodox thinking",
            "+wisdom, good memory and exam success"),
        Signification("romance", 5, "Love and romance", listOf(V),
            "-quarrels in love, passionate but short affairs", "-delay or sadness in love", "-secret or unusual affairs, deception in love",
            "+happy romance"),
        Signification("merit", 5, "Past merit, mantra and devotion", listOf(J),
            "-hasty worship, conflicts with priests", "-merit tested, discipline needed", "-unorthodox practices",
            "+divine grace and success of mantras"),
        Signification("speculation", 5, "Speculation and investments", listOf(J),
            "-rash bets and losses", "-locked-in or slow returns", "-sudden swings, scams",
            "+wise investments that pay"),
        // 6th
        Signification("illness", 6, "Illness and recovery", listOf(SA, MA),
            "+disease is overcome; acute illness clears", "+chronic illness is kept under control", "+mysterious troubles fade",
            "-digestive or sugar-related illness; benefics in the 6th weaken resistance"),
        Signification("enemies", 6, "Enemies and competition", listOf(MA),
            "+enemies are defeated, competition won", "+rivals are worn down over time", "+hidden enemies are exposed",
            "-friends become rivals; too soft with opponents"),
        Signification("debt", 6, "Debts and loans", listOf(SA),
            "+debts are cleared with effort", "-long-running debt, slow repayment", "-sudden debts or loan fraud",
            "-borrowing for comforts, easy loans that grow"),
        Signification("service", 6, "Service job and employees", listOf(SA),
            "+hard work wins in service, firm with staff", "+steady but tiring service", "+success in unusual or foreign service",
            "-easy job but little drive"),
        Signification("uncle", 6, "Maternal relatives", listOf(ME),
            "-quarrels with maternal relatives", "-distance or hardship for maternal uncles", "-estrangement from the mother's side",
            "+helpful maternal relatives", relative = true),
        // 7th
        Signification("spouse", 7, "Spouse and marriage", listOf(V),
            "-quarrels, ego clashes, Kuja dosha; the spouse may be unwell", "-delay in marriage, an older or serious spouse, coldness", "-an unusual or foreign spouse, misunderstanding, separation risk",
            "+a loving, attractive and supportive spouse", relative = true),
        Signification("partners", 7, "Business partners and deals", listOf(ME),
            "-disputes with partners", "-slow deals, demanding partners", "-deception in partnership, broken contracts",
            "+fair partners and good deals"),
        Signification("public", 7, "Dealing with the public and clients", listOf(V),
            "-arguments with clients", "-a cool response from the public", "-public confusion or a bad reputation",
            "+popular with the public"),
        // 8th
        Signification("longevity", 8, "Longevity", listOf(SA),
            "-risk of accident, surgery or fever", "+long life, though with chronic trouble", "-sudden health scares, poisoning, hidden illness",
            "+protection and a long, peaceful life"),
        Signification("sudden", 8, "Sudden events and obstacles", listOf(SA),
            "-accidents, sudden quarrels, cuts or burns", "-long obstacles and setbacks", "-unexpected upheavals, fear",
            "+obstacles are removed by grace"),
        Signification("inheritance", 8, "Inheritance and hidden money", listOf(SA),
            "-disputes over inheritance or insurance", "-delayed or small inheritance", "-unexpected windfall or sudden loss",
            "+gains from inheritance, insurance or the spouse's money"),
        Signification("occult", 8, "Research, occult and secrets", listOf(K),
            "+bold research, surgery skills", "+deep, patient research", "+strong intuition and occult insight",
            "+spiritual knowledge"),
        // 9th
        Signification("father", 9, "Father", listOf(S),
            "-quarrels with the father, his health strained by heat or blood pressure", "-the father's health or fortune burdened, distance from him", "-misunderstanding with the father, his unclear illness",
            "+the father is well and supportive", relative = true),
        Signification("fortune", 9, "Luck and fortune", listOf(J),
            "-luck comes with struggle", "-luck delayed until later life", "-luck comes from unusual or foreign sources",
            "+good fortune and protection"),
        Signification("guru", 9, "Teacher, religion and dharma", listOf(J),
            "-conflict with teachers or religious people", "-strict or traditional views, a hard teacher", "-unorthodox beliefs, doubt in faith",
            "+a good teacher and faith"),
        Signification("longtrip", 9, "Long journeys and pilgrimage", listOf(J),
            "-hurried or risky long trips", "-delayed or tiring journeys", "-journeys abroad, sometimes troubled",
            "+fruitful journeys and pilgrimages"),
        Signification("higher", 9, "Higher studies", listOf(J),
            "-interrupted higher studies", "-slow but serious higher study", "-study abroad or in unusual fields",
            "+success in higher studies"),
        // 10th
        Signification("career", 10, "Career and job", listOf(S, ME, J, SA),
            "+authority, leadership and success at work", "+steady rise through hard work", "+sudden rise or work with foreigners or technology",
            "+respectable, well-paid work"),
        Signification("status", 10, "Status and authority", listOf(S),
            "+power and recognition", "-status earned late", "-sudden rise and fall in status",
            "+honour and good standing"),
        Signification("deeds", 10, "Actions and duties", listOf(SA),
            "+decisive action", "+disciplined, responsible work", "-unconventional actions, risk of scandal",
            "+good deeds and right conduct"),
        // 11th
        Signification("gains", 11, "Gains and income", listOf(J),
            "+gains through effort and authority", "+steady, lasting gains", "+big or sudden gains",
            "+abundant gains"),
        Signification("elder", 11, "Elder siblings", listOf(J),
            "-friction with elder siblings", "-distance from elder siblings or burdens through them", "-unusual relations with elder siblings",
            "+helpful elder siblings", relative = true),
        Signification("friends", 11, "Friends and networks", listOf(J),
            "-fights with friends", "-few but loyal friends", "-unreliable or foreign friends",
            "+good, helpful friends"),
        Signification("wishes", 11, "Wishes coming true", listOf(J),
            "+wishes fulfilled through effort", "+wishes fulfilled after delay", "+wishes fulfilled suddenly",
            "+wishes fulfilled easily"),
        // 12th
        Signification("expenses", 12, "Expenses and losses", listOf(SA),
            "-losses through fire, theft, fines or anger", "-steady drain, losses through debt", "-hidden expenses, fraud",
            "+money spent on good causes"),
        Signification("foreign", 12, "Foreign lands and living away", listOf(K),
            "-troubled stays abroad", "-hard work or isolation abroad", "+settling abroad",
            "+comfortable life abroad"),
        Signification("sleep", 12, "Sleep and bed pleasures", listOf(V),
            "-poor sleep, night-time anger", "-insomnia, worry at night", "-disturbing dreams, fears at night",
            "+restful sleep and comforts"),
        Signification("moksha", 12, "Spirituality and liberation", listOf(K),
            "-spiritual impatience", "+renunciation and detachment", "+strong spiritual pull",
            "+liberation and charity"),
        Signification("hospital", 12, "Hospitals and confinement", listOf(SA),
            "-hospital stay for surgery or fever", "-long confinement, chronic illness", "-hidden enemies or confinement",
            "+safe from confinement"),
    )

    fun byId(id: String) = ALL.firstOrNull { it.id == id }
    fun forHouse(h: Int) = ALL.filter { it.house == h }

    /** Areas of life that answer each question type, first is primary. */
    fun forCategory(cat: Category): List<String> = when (cat) {
        Category.GENERAL, Category.HIDDEN -> listOf("wishes", "self", "fortune")
        Category.MARRIAGE -> listOf("spouse", "family", "romance")
        Category.LOVE -> listOf("romance", "spouse")
        Category.JOB -> listOf("career", "service", "gains")
        Category.CAREER -> listOf("career", "status", "gains")
        Category.BUSINESS -> listOf("partners", "career", "gains")
        Category.MONEY -> listOf("gains", "wealth", "expenses")
        Category.LOAN -> listOf("debt", "wealth", "gains")
        Category.PROPERTY -> listOf("home", "gains", "expenses")
        Category.VEHICLE -> listOf("vehicle", "gains")
        Category.EDUCATION -> listOf("education", "intellect", "higher")
        Category.CHILDREN -> listOf("children", "family")
        Category.HEALTH -> listOf("body", "illness", "longevity")
        Category.TRAVEL -> listOf("shorttrip", "longtrip", "foreign")
        Category.LITIGATION -> listOf("enemies", "partners", "gains")
        Category.LOST -> listOf("wealth", "gains", "expenses")
    }

    private val SIG = cite("BPHS", "Ch. 11 (significations of the bhavas)")
    private val NATURE = cite("PHD", "Ch. 2 (nature and significations of planets)")
    private val LORD = cite("BPHS", "Ch. 24 (lords of houses in houses)")
    private val KARAKA = cite("PHD", "Ch. 11 & 15 (karakas; judging a bhava)")
    private val REL = Citation("PHD", "Ch. 15, st. 22-25 (relatives judged from their karaka)", Precision.VERSE)
    private val AV = cite("BPHS", "Ch. 66-67 (Ashtakavarga)")

    private fun ord(n: Int) = when (n) { 1 -> "1st"; 2 -> "2nd"; 3 -> "3rd"; else -> "${n}th" }
    private val DUST = setOf(6, 8, 12)
    private val GOODH = setOf(1, 4, 5, 7, 9, 10, 11)

    fun effect(sig: Signification, p: Planet, benefic: Boolean): Pair<String, Int> {
        val raw = when {
            p == Planet.SUN || p == Planet.MARS -> sig.fire
            p == Planet.SATURN -> sig.saturn
            p == Planet.RAHU || p == Planet.KETU -> sig.nodes
            benefic -> sig.good
            p == Planet.MOON -> sig.saturn   // waning Moon: weak, worried
            else -> sig.nodes               // afflicted Mercury: mixed, misleading
        }
        return raw.drop(1) to if (raw.startsWith("+")) 1 else -1
    }

    fun analyse(c: PrasnaChart, sig: Signification): SigReading {
        val waxing = c.panchanga.moonWaxing
        val mercAfflicted = c.planets.any { it.sign == c.p(Planet.MERCURY).sign && it.planet in listOf(Planet.SUN, Planet.MARS, Planet.SATURN, Planet.RAHU, Planet.KETU) }
        fun ben(p: Planet) = Knowledge.isNaturalBenefic(p, waxing, mercAfflicted)
        val nine = c.planets.filter { it.planet in Planet.NINE }
        val h = sig.house
        val lines = mutableListOf<SigLine>()
        val area = sig.name.lowercase()

        // Planets in the house.
        nine.filter { it.house == h }.forEach { pi ->
            val (t, w) = effect(sig, pi.planet, ben(pi.planet))
            val strong = if (pi.dignityScore >= 3) " (strong: ${pi.dignity.lowercase()})" else if (pi.dignityScore <= -4) " (weak: debilitated)" else ""
            lines += SigLine("${pi.planet.english} in the ${ord(h)}$strong: for $area, $t.", w, NATURE)
        }
        // Parvai on the house.
        nine.filter { h in c.vedicAspects[it.planet].orEmpty() && it.house != h }.forEach { pi ->
            val (t, w) = effect(sig, pi.planet, ben(pi.planet))
            lines += SigLine("${pi.planet.english}'s parvai on the ${ord(h)} (from the ${ord(pi.house)}): for $area, $t.", w, NATURE)
        }
        // House lord.
        val lord = c.signOfHouse(h).lord
        val lp = c.p(lord)
        val lw = when { lp.house == h -> 2; lp.house in DUST && h in DUST -> 1; lp.house in DUST -> -2; lp.house in GOODH -> 1; else -> 0 } +
            (if (lp.dignityScore >= 3) 1 else 0) - (if (lp.dignityScore <= -4 || lp.combust) 1 else 0)
        lines += SigLine("The ${ord(h)} lord ${lord.english} is in the ${ord(lp.house)} (${lp.sign.english}${if (lp.combust) ", combust" else ""}, ${lp.dignity.lowercase()}): " +
            when {
                lw >= 2 -> "$area is well protected and grows"
                lw >= 1 -> "$area is supported"
                lw <= -2 -> "$area suffers (loss, illness, delay or distance), linked with the ${ord(lp.house)} house's troubles"
                lw < 0 -> "$area is somewhat weakened"
                else -> "$area is average"
            } + ".", lw.coerceIn(-2, 2), LORD)
        // Karakas.
        sig.karakas.take(2).forEach { k ->
            val st = Houses.planetState(c, k)
            val rel = houseFrom(c.signOfHouse(h), c.p(k).sign)
            val nash = c.p(k).house == h && k != Planet.SATURN && sig.relative
            val w = st.weight.coerceIn(-1, 1) + (if (rel in DUST) -1 else 0) + (if (nash) -1 else 0)
            lines += SigLine("Karaka ${k.english} for $area: ${st.text}" + (if (rel in DUST) " It is ${ord(rel)} from the ${ord(h)}, which hurts $area." else "") +
                (if (nash) " The karaka sits in its own house (karako bhava nashaya): harm to $area." else ""), w.coerceIn(-2, 2), KARAKA)
        }
        // Relatives: the karaka as that person's own Lagna.
        if (sig.relative) {
            val k = sig.karakas.first()
            val ks = c.p(k).sign
            val mal1 = nine.filter { it.planet != k && it.sign == ks && !ben(it.planet) }.map { it.planet.english }
            val mal8 = nine.filter { houseFrom(ks, it.sign) == 8 && !ben(it.planet) }.map { it.planet.english }
            val benK = nine.filter { it.planet != k && houseFrom(ks, it.sign) in setOf(1, 4, 5, 7, 9, 10) && ben(it.planet) }.map { it.planet.english }
            val w = (if (benK.isNotEmpty()) 1 else 0) - (if (mal1.isNotEmpty()) 1 else 0) - (if (mal8.isNotEmpty()) 1 else 0)
            lines += SigLine("Taking ${k.english}'s sign ${ks.english} as the $area's own Lagna: " + listOfNotNull(
                mal1.takeIf { it.isNotEmpty() }?.let { "malefic ${it.joinToString()} with it (strain on their health or mood)" },
                mal8.takeIf { it.isNotEmpty() }?.let { "malefic ${it.joinToString()} in the 8th from it (danger or chronic trouble)" },
                benK.takeIf { it.isNotEmpty() }?.let { "benefic ${it.joinToString()} in kendras or trines from it (well-being and support)" },
            ).joinToString("; ").ifEmpty { "nothing strong either way" } + ".", w, REL)
        }
        // Bindus.
        val b = Ashtakavarga.of(c).sav[c.signOfHouse(h).ordinal]
        lines += SigLine("Sarvashtakavarga of the ${ord(h)}: $b bindus (" + when { b > 30 -> "strong support for $area"; b >= 25 -> "average"; else -> "weak: $area needs care" } + ").",
            when { b > 30 -> 1; b < 25 -> -1; else -> 0 }, AV)
        lines.add(0, SigLine("The ${ord(h)} house signifies ${sig.name.lowercase()}.", 0, SIG))
        val score = lines.sumOf { it.weight }
        return SigReading(sig, score, when { score >= 3 -> "Good"; score >= 1 -> "Fair"; score >= -1 -> "Mixed"; else -> "Afflicted" }, lines)
    }

    /** One line per area of the house: how planet [p] acts on each. */
    fun effectsOf(h: Int, p: Planet, benefic: Boolean): String =
        forHouse(h).joinToString("; ") { s -> s.name + ": " + effect(s, p, benefic).first }

    fun summary(c: PrasnaChart): Map<Int, List<SigReading>> = (1..12).associateWith { h -> forHouse(h).map { analyse(c, it) } }
}

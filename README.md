# Prasna

A Prasna (horary astrology) app for Android. Ask a question, and the app casts the chart of that moment, applies classical rules and shows **where every rule comes from** (book, author, chapter/verse, and how precisely it has been located).

## What it does

- **Chart of the moment** (or any time/place): sidereal planets (Lahiri, KP or Raman ayanamsa), Lagna, Rahu/Ketu (true or mean node), 16 vargas, nakshatra, pada, KP star/sub/sub-sub lords, Placidus KP cusps, KP horary numbers 1–249, ruling planets and significators.
- **Charts** in South Indian (default), North Indian or East Indian style; Tamil names optional.
- **Panchanga of the moment**: weekday lord, hora lord (unequal or 60-minute), tithi, nakshatra, yoga, karana, sunrise/sunset.
- **Prasna points**: Gulika/Mandi (start/middle/end of Saturn's portion, or the Kerala ghatika table), Trisphuta, Chatusphuta, Panchasphuta, Arudha (sign touched by the querent).
- **Aspects**: Vedic graha drishti (Mars 4/8, Jupiter 5/9, Saturn 3/10) and Tajika degree aspects with orbs, Ithasala/Easarapha and days to perfection. Yogas (Gajakesari, Mahapurusha, Kemadruma, Papakartari…).
- **Built-in rulebook**: classical Prasna (Prasna Tantra, Shatpanchasika, Prasna Marga), Tajika and KP rules, each with its source. Every reading lists every rule applied with its weight and citation.
- **Claude (optional)**: with your own Anthropic API key (Settings, stored encrypted on the phone) the app understands free-text questions in any language and writes a cited answer: every sentence points to a rule `[rule]`, your book `[book]` or a web page `[web n]`. Web search can check further yogas and combinations.
- **Import your books**: pick a Prasna PDF (scanned or text, any language); Claude reads the pages and extracts rules with chapter, verse and page. You review them, then they are stored in your Google Sheet.
- **Google Sheets**: one spreadsheet “Prasna Rules & Knowledge” with tabs Rules, Sources, Knowledge (sign lords, exaltation, friendships, karakas, combustion, nakshatras, hora order…) and Readings.
- **NASA JPL check**: Settings → Accuracy compares the app's positions with NASA JPL Horizons. CI also runs this check on every push (job `nasa-jpl-check`).
- **Tamil Prasannam**: Jamakkol with Udhayam, Aarudam (clock minute or a number 1–108), Surya veedhi, Kavippu and the eight jama grahas on an outer ring, shown on its own South Indian chart, with its own verdict. Prasna Marga Vithi and Chatra rasi. Pancha Pakshi activities of the five birds (waxing-half tables; waning-half tables still to be verified).
- **Invocation**: Ganesha, Guru vandana, Agastya, Parashara, Dakshinamurthy, Vaidyanathar and Saraswati mantras, each 9 times, looping; the Om is synthesised in the app, the rest uses the phone's Hindi voice.
- **Temple mode** (optional): animated gopuram and deepam background, or your own picture, plus your own chant audio file looping softly.

## Accuracy

Planet positions come from [Astronomy Engine](https://github.com/cosinekitty/astronomy) (MIT, VSOP87 + Chapront lunar theory), vendored in `core/`. Ayanamsa = epoch value (as in Swiss Ephemeris) carried by IAU 2006 precession, plus nutation. The CI job compares Sun–Pluto with JPL Horizons for three dates and fails if any differs by more than 1 arcminute.

## About the sources

Rules are paraphrased, not copied: modern translations (e.g. B.V. Raman's Prasna Marga, the KP Readers) are under copyright. Each built-in citation shows its precision:
*verse/page pinned*, *chapter located*, or *book-level*. Import the book's PDF to pin exact verses.

## Setup

1. Download the APK from the latest **Build APK** run (artifact `prasna-apk`) and install it.
2. Optional: Settings → Claude → paste an Anthropic API key (console.anthropic.com → API keys).
3. Optional Google Sheets: in the same Google Cloud project used for PBD Recorder, add an **Android OAuth client**:
   - Package name: `app.prasna`
   - SHA-1: `5F:80:DC:6B:2E:7F:D6:E3:A9:88:AF:2A:83:C3:C4:13:EA:97:09:A6`
   The Google Sheets API and your test user are already set up there. Then Settings → Google Sheets → Connect.

The APK is signed with the fixed key in `app/prasna-keystore.jks`, so new builds install over old ones.

## Build

`./gradlew assembleDebug` (needs the Android SDK). The pure-Kotlin modules can be tested without it: `JVM_ONLY=1 ./gradlew :core:test`.

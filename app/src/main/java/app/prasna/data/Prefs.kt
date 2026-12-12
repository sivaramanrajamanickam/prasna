package app.prasna.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import app.prasna.ai.PrasnaAi
import app.prasna.core.CalcSettings
import app.prasna.core.Place
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

enum class ChartStyle(val label: String) { SOUTH("South Indian"), NORTH("North Indian"), EAST("East Indian") }
enum class ThemeMode(val label: String) { AUTO("Follow phone"), DAY("Day"), NIGHT("Night") }

val appJson = Json { ignoreUnknownKeys = true; encodeDefaults = true; allowSpecialFloatingPointValues = true }

/** Settings. The Anthropic API key is encrypted with a key held in the Android Keystore. */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("prasna", Context.MODE_PRIVATE)

    var calc: CalcSettings
        get() = sp.getString("calc", null)?.let { runCatching { appJson.decodeFromString<CalcSettings>(it) }.getOrNull() } ?: CalcSettings()
        set(v) = sp.edit().putString("calc", appJson.encodeToString(v)).apply()

    var place: Place
        get() = sp.getString("place", null)?.let { runCatching { appJson.decodeFromString<Place>(it) }.getOrNull() } ?: Cities.DEFAULT
        set(v) = sp.edit().putString("place", appJson.encodeToString(v)).apply()

    var recentPlaces: List<Place>
        get() = sp.getString("recentPlaces", null)?.let { runCatching { appJson.decodeFromString<List<Place>>(it) }.getOrNull() } ?: emptyList()
        set(v) = sp.edit().putString("recentPlaces", appJson.encodeToString(v.take(8))).apply()

    var chartStyle: ChartStyle
        get() = runCatching { ChartStyle.valueOf(sp.getString("chartStyle", "SOUTH")!!) }.getOrDefault(ChartStyle.SOUTH)
        set(v) = sp.edit().putString("chartStyle", v.name).apply()

    var themeMode: ThemeMode
        get() = runCatching { ThemeMode.valueOf(sp.getString("themeMode", "AUTO")!!) }.getOrDefault(ThemeMode.AUTO)
        set(v) = sp.edit().putString("themeMode", v.name).apply()

    var showTamil: Boolean
        get() = sp.getBoolean("showTamil", false)
        set(v) = sp.edit().putBoolean("showTamil", v).apply()

    var showDegrees: Boolean
        get() = sp.getBoolean("showDegrees", true)
        set(v) = sp.edit().putBoolean("showDegrees", v).apply()

    var aiModel: String
        get() = sp.getString("aiModel", PrasnaAi.DEFAULT_MODEL)!!
        set(v) = sp.edit().putString("aiModel", v).apply()

    var pdfModel: String
        get() = sp.getString("pdfModel", PrasnaAi.DEFAULT_MODEL)!!
        set(v) = sp.edit().putString("pdfModel", v).apply()

    var allowWeb: Boolean
        get() = sp.getBoolean("allowWeb", true)
        set(v) = sp.edit().putBoolean("allowWeb", v).apply()

    var logReadingsToSheet: Boolean
        get() = sp.getBoolean("logReadings", true)
        set(v) = sp.edit().putBoolean("logReadings", v).apply()

    var googleEmail: String?
        get() = sp.getString("googleEmail", null)
        set(v) = sp.edit().putString("googleEmail", v).apply()

    var sheetId: String?
        get() = sp.getString("sheetId", null)
        set(v) = sp.edit().putString("sheetId", v).apply()

    var lastSync: Long
        get() = sp.getLong("lastSync", 0L)
        set(v) = sp.edit().putLong("lastSync", v).apply()

    // Temple mode (optional special effects).
    var templeMode: Boolean
        get() = sp.getBoolean("templeMode", false)
        set(v) = sp.edit().putBoolean("templeMode", v).apply()

    var templeImage: String?
        get() = sp.getString("templeImage", null)
        set(v) = sp.edit().putString("templeImage", v).apply()

    var chantUri: String?
        get() = sp.getString("chantUri", null)
        set(v) = sp.edit().putString("chantUri", v).apply()

    var chantName: String?
        get() = sp.getString("chantName", null)
        set(v) = sp.edit().putString("chantName", v).apply()

    var chantOn: Boolean
        get() = sp.getBoolean("chantOn", false)
        set(v) = sp.edit().putBoolean("chantOn", v).apply()

    var chantVolume: Float
        get() = sp.getFloat("chantVolume", 0.35f)
        set(v) = sp.edit().putFloat("chantVolume", v).apply()

    var apiKey: String?
        get() = sp.getString("apiKeyEnc", null)?.let { runCatching { decrypt(it) }.getOrNull() }
        set(v) {
            if (v.isNullOrBlank()) sp.edit().remove("apiKeyEnc").apply()
            else sp.edit().putString("apiKeyEnc", encrypt(v.trim())).apply()
        }

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build(),
        )
        return gen.generateKey()
    }

    private fun encrypt(plain: String): String {
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, key())
        val out = c.iv + c.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(out, Base64.NO_WRAP)
    }

    private fun decrypt(enc: String): String {
        val all = Base64.decode(enc, Base64.NO_WRAP)
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, all.copyOfRange(0, 12)))
        return String(c.doFinal(all.copyOfRange(12, all.size)), Charsets.UTF_8)
    }

    private companion object { const val ALIAS = "prasna_api_key" }
}

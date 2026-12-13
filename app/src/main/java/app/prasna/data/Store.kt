package app.prasna.data

import android.content.Context
import app.prasna.ai.LibraryRule
import app.prasna.core.BirthProfile
import app.prasna.core.Reading
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import java.io.File

@Serializable
data class Book(
    val id: String,
    val title: String,
    val author: String = "",
    val language: String = "English",
    val fileName: String = "",
    val uri: String = "",
    val totalPages: Int = 0,
    val pagesRead: List<Int> = emptyList(),
    val rulesFound: Int = 0,
    val addedMillis: Long = System.currentTimeMillis(),
)

/** Small JSON files in app storage. Rules are mirrored to Google Sheets, which is the master copy. */
class Store(context: Context) {
    private val dir = context.filesDir
    private val readingsDir = File(dir, "readings").apply { mkdirs() }

    fun saveReading(r: Reading) = File(readingsDir, "${r.id}.json").writeText(appJson.encodeToString(r))

    fun readings(): List<Reading> = readingsDir.listFiles().orEmpty()
        .sortedByDescending { it.lastModified() }
        .mapNotNull { f -> runCatching { appJson.decodeFromString<Reading>(f.readText()) }.getOrNull() }
        .sortedByDescending { it.createdMillis }

    fun deleteReading(id: String) = File(readingsDir, "$id.json").delete()

    private val libFile = File(dir, "library.json")
    fun library(): List<LibraryRule> = runCatching { appJson.decodeFromString<List<LibraryRule>>(libFile.readText()) }.getOrDefault(emptyList())
    fun saveLibrary(rules: List<LibraryRule>) = libFile.writeText(appJson.encodeToString(rules))

    /** Rules extracted but not yet written to the sheet. */
    private val pendingFile = File(dir, "pending_rules.json")
    fun pending(): List<LibraryRule> = runCatching { appJson.decodeFromString<List<LibraryRule>>(pendingFile.readText()) }.getOrDefault(emptyList())
    fun savePending(rules: List<LibraryRule>) = pendingFile.writeText(appJson.encodeToString(rules))

    private val booksFile = File(dir, "books.json")
    fun books(): List<Book> = runCatching { appJson.decodeFromString<List<Book>>(booksFile.readText()) }.getOrDefault(emptyList())
    fun saveBooks(b: List<Book>) = booksFile.writeText(appJson.encodeToString(b))

    private val profilesFile = File(dir, "profiles.json")
    fun profiles(): List<BirthProfile> = runCatching { appJson.decodeFromString<List<BirthProfile>>(profilesFile.readText()) }.getOrDefault(emptyList())
    fun saveProfiles(p: List<BirthProfile>) = profilesFile.writeText(appJson.encodeToString(p))
}

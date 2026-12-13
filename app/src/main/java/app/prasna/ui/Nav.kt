package app.prasna.ui

sealed interface Screen {
    data object Home : Screen
    data class ReadingDetail(val id: String) : Screen
    data object Settings : Screen
    data object PlacePicker : Screen
    data object Import : Screen
    data class ImportBook(val bookId: String) : Screen
    data class ImportUri(val uri: String) : Screen
    data class Verify(val readingId: String?) : Screen
    data object Crashes : Screen
    data object Invocation : Screen
    data object Profiles : Screen
    data class ProfileEdit(val id: String?) : Screen
}

enum class Tab(val label: String) { ASK("Ask"), CHART("Chart"), LIBRARY("Library"), HISTORY("History") }

class Nav(val push: (Screen) -> Unit, val back: () -> Unit, val tab: (Tab) -> Unit)

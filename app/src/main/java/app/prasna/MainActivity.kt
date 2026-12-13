package app.prasna

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.prasna.core.Citation
import app.prasna.ui.AskScreen
import app.prasna.ui.ChantPlayer
import app.prasna.ui.InvocationPlayer
import app.prasna.ui.InvocationScreen
import app.prasna.ui.ChartDetails
import app.prasna.ui.CitationDialog
import app.prasna.ui.CrashesScreen
import app.prasna.ui.HistoryScreen
import app.prasna.ui.ImportScreen
import app.prasna.ui.LibraryScreen
import app.prasna.ui.Nav
import app.prasna.ui.PlacePickerScreen
import app.prasna.ui.PrasnaTheme
import app.prasna.ui.ReadingScreen
import app.prasna.ui.Screen
import app.prasna.ui.SettingsScreen
import app.prasna.ui.Tab
import app.prasna.ui.TempleBackground
import app.prasna.ui.VerifyScreen
import app.prasna.ui.fmtTime
import app.prasna.sync.GoogleAuth

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()
    private var sharedPdf by mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        sharedPdf = pdfFrom(intent)
        val pendingCrash = CrashReporter.takePending(this)
        setContent {
            PrasnaTheme(vm.themeMode) {
                val stack = remember { mutableStateListOf<Screen>(Screen.Home) }
                var tab by remember { mutableStateOf(Tab.ASK) }
                var forward by remember { mutableStateOf(true) }
                var crash by remember { mutableStateOf(pendingCrash) }
                val snack = remember { SnackbarHostState() }
                val nav = remember {
                    Nav(
                        push = { forward = true; stack.add(it) },
                        back = { if (stack.size > 1) { forward = false; stack.removeAt(stack.lastIndex) } },
                        tab = { t -> while (stack.size > 1) stack.removeAt(stack.lastIndex); tab = t },
                    )
                }
                BackHandler(enabled = stack.size > 1 || tab != Tab.ASK) { if (stack.size > 1) nav.back() else tab = Tab.ASK }

                LaunchedEffect(sharedPdf) { sharedPdf?.let { nav.push(Screen.ImportUri(it.toString())); sharedPdf = null } }
                LaunchedEffect(vm.message) { vm.message?.let { snack.showSnackbar(it); vm.message = null } }

                val google = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { res ->
                    runCatching { GoogleAuth.resultFromIntent(this, res.data) }
                        .onSuccess { vm.onGoogleAuthorized(it) }
                        .onFailure { vm.googleResolution = null; vm.message = "Google sign-in was cancelled." }
                }
                LaunchedEffect(vm.googleResolution) {
                    vm.googleResolution?.pendingIntent?.let { google.launch(IntentSenderRequest.Builder(it.intentSender).build()) }
                }

                val invocation = remember { InvocationPlayer(applicationContext) }
                androidx.compose.runtime.DisposableEffect(Unit) { onDispose { invocation.release() } }
                ChantPlayer(vm.chantUri, vm.templeMode && vm.chantOn && !invocation.playing, vm.chantVolume)
                Box(Modifier.fillMaxSize()) {
                    if (vm.templeMode) TempleBackground(vm.templeImage)
                    Scaffold(
                        containerColor = Color.Transparent,
                        snackbarHost = { SnackbarHost(snack) },
                        bottomBar = {
                            if (stack.size == 1) NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.96f)) {
                                Tab.entries.forEach { t ->
                                    NavigationBarItem(
                                        selected = tab == t, onClick = { tab = t },
                                        icon = {
                                            Icon(when (t) {
                                                Tab.ASK -> Icons.Filled.Home
                                                Tab.CHART -> Icons.Filled.Star
                                                Tab.LIBRARY -> Icons.AutoMirrored.Filled.List
                                                Tab.HISTORY -> Icons.Filled.DateRange
                                            }, t.label)
                                        },
                                        label = { Text(t.label) },
                                        colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.primaryContainer),
                                    )
                                }
                            }
                        },
                    ) { pad ->
                        Box(Modifier.padding(pad)) {
                            AnimatedContent(
                                targetState = stack.last(),
                                transitionSpec = {
                                    if (forward) (slideInHorizontally { it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 6 } + fadeOut())
                                    else (slideInHorizontally { -it / 6 } + fadeIn()) togetherWith (slideOutHorizontally { it / 3 } + fadeOut())
                                },
                                label = "nav",
                            ) { screen ->
                                Box(Modifier.fillMaxSize()) {
                                    when (screen) {
                                        Screen.Home -> when (tab) {
                                            Tab.ASK -> AskScreen(vm, nav)
                                            Tab.CHART -> LiveChartTab(vm, nav)
                                            Tab.LIBRARY -> LibraryScreen(vm, nav)
                                            Tab.HISTORY -> HistoryScreen(vm, nav)
                                        }
                                        is Screen.ReadingDetail -> ReadingScreen(vm, nav, screen.id)
                                        Screen.Settings -> SettingsScreen(vm, nav)
                                        Screen.PlacePicker -> PlacePickerScreen(vm, nav)
                                        Screen.Import -> ImportScreen(vm, nav)
                                        is Screen.ImportBook -> ImportScreen(vm, nav, bookId = screen.bookId)
                                        is Screen.ImportUri -> ImportScreen(vm, nav, initialUri = Uri.parse(screen.uri))
                                        is Screen.Verify -> VerifyScreen(vm, nav, screen.readingId)
                                        Screen.Crashes -> CrashesScreen(nav)
                                        Screen.Invocation -> InvocationScreen(invocation, nav)
                                        Screen.Profiles -> app.prasna.ui.ProfilesScreen(vm, nav)
                                        is Screen.ProfileEdit -> app.prasna.ui.ProfileEditScreen(vm, nav, screen.id)
                                    }
                                }
                            }
                        }
                    }
                }

                crash?.let { report ->
                    AlertDialog(
                        onDismissRequest = { crash = null },
                        title = { Text("Prasna closed unexpectedly last time") },
                        text = { Text("A report was saved. You can share it from Settings > About > Error reports.\n\n${report.title}") },
                        confirmButton = { TextButton(onClick = { crash = null; nav.push(Screen.Crashes) }) { Text("View") } },
                        dismissButton = { TextButton(onClick = { crash = null }) { Text("OK") } },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        pdfFrom(intent)?.let { sharedPdf = it }
    }

    private fun pdfFrom(i: Intent?): Uri? = when (i?.action) {
        Intent.ACTION_VIEW -> i.data
        Intent.ACTION_SEND -> @Suppress("DEPRECATION") (i.getParcelableExtra(Intent.EXTRA_STREAM) as? Uri)
        else -> null
    }
}

@Composable
private fun LiveChartTab(vm: MainViewModel, nav: Nav) {
    var cite by remember { mutableStateOf<Citation?>(null) }
    val c = vm.liveChart
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 12.dp)) {
            Column(Modifier.weight(1f)) {
                Text("Chart of this moment", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                c?.let { Text("${fmtTime(it, it.utcMillis, "EEE d MMM, h:mm a")} · ${it.place.name}", style = MaterialTheme.typography.bodySmall) }
            }
            IconButton(onClick = { vm.refreshLive() }) { Icon(Icons.Filled.Refresh, "Refresh") }
        }
        if (c == null) Text("Casting…") else ChartDetails(c, vm.chartStyle, vm.showTamil, vm.showDegrees, { cite = it }) { nav.push(Screen.Verify(null)) }
    }
    cite?.let { CitationDialog(it) { cite = null } }
}

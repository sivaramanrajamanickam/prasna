package app.prasna.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.prasna.MainViewModel
import app.prasna.core.BirthProfile
import app.prasna.core.Place
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID

fun birthText(p: BirthProfile): String {
    val z = runCatching { ZoneId.of(p.place.timeZoneId) }.getOrDefault(ZoneId.systemDefault())
    return DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a").format(Instant.ofEpochMilli(p.birthMillis).atZone(z)) + " · " + p.place.name
}

@Composable
fun ProfilesScreen(vm: MainViewModel, nav: Nav) {
    Column(Modifier.fillMaxSize()) {
        BackBar("Birth profiles", nav.back)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Text("Save each person once with their birth date, time and place. Pick them on the Ask screen and the rules that need a birth chart (birth star, natal Moon, matching) are added to the reading.",
                fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (vm.profiles.isEmpty()) Text("No profiles yet.", Modifier.padding(vertical = 24.dp))
            vm.profiles.forEach { p ->
                val natal = remember(p, vm.calc) { vm.natal(p) }
                val count = vm.readingsFor(p.name).size
                InfoCard(Modifier.clickable { nav.push(Screen.ProfileEdit(p.id)) }) {
                    Text(p.name + when (p.gender) { "M" -> "  ♂"; "F" -> "  ♀"; else -> "" }, fontWeight = FontWeight.SemiBold)
                    Text(birthText(p), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    natal?.let { Text("Moon ${it.moonSign.english} · star ${it.starName} · Lagna ${it.lagnaSign.english}", fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp)) }
                    if (count > 0) Text("$count reading${if (count > 1) "s" else ""} in History", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                    if (p.note.isNotBlank()) Text(p.note, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(90.dp))
        }
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.End) {
            ExtendedFloatingActionButton(onClick = { nav.push(Screen.ProfileEdit(null)) }, icon = { Icon(Icons.Filled.Add, null) }, text = { Text("Add person") })
        }
    }
}

@Composable
fun ProfileEditScreen(vm: MainViewModel, nav: Nav, id: String?) {
    val context = LocalContext.current
    val existing = vm.profile(id)
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var gender by remember { mutableStateOf(existing?.gender ?: "") }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var place by remember { mutableStateOf<Place?>(existing?.place) }
    // Birth time held as local wall-clock values, converted with the birth place's time zone on save.
    val initial = existing?.let { LocalDateTime.ofInstant(Instant.ofEpochMilli(it.birthMillis), runCatching { ZoneId.of(it.place.timeZoneId) }.getOrDefault(ZoneId.systemDefault())) }
    var local by remember { mutableStateOf<LocalDateTime?>(initial) }
    var q by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Place>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    LaunchedEffect(q) {
        if (q.trim().length < 2) { results = emptyList(); return@LaunchedEffect }
        delay(350); searching = true; results = vm.searchCities(q); searching = false
    }
    Column(Modifier.fillMaxSize()) {
        BackBar(if (existing == null) "Add person" else "Edit ${existing.name}", nav.back) {
            if (existing != null) TextButton(onClick = { confirmDelete = true }) { Text("Delete") }
        }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Name (label)") }, singleLine = true)
            Text("Sex (used only for marriage matching)", fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("M" to "Male", "F" to "Female", "" to "Not given").forEach { (k, l) -> FilterChip(selected = gender == k, onClick = { gender = k }, label = { Text(l) }) }
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 10.dp)) {
                Text(local?.let { "Born " + DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a").format(it) } ?: "Birth date and time not set", Modifier.weight(1f), fontWeight = FontWeight.Medium)
                OutlinedButton(onClick = {
                    val b = local ?: LocalDateTime.of(1990, 1, 1, 6, 0)
                    DatePickerDialog(context, { _, y, m, d ->
                        TimePickerDialog(context, { _, hh, mm -> local = LocalDateTime.of(y, m + 1, d, hh, mm) }, b.hour, b.minute, false).show()
                    }, b.year, b.monthValue - 1, b.dayOfMonth).show()
                }) { Text(if (local == null) "Set" else "Change") }
            }
            Text("Place of birth", fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp))
            place?.let { Text("${it.name}  (%.3f, %.3f · ${it.timeZoneId})".format(it.latitude, it.longitude), fontWeight = FontWeight.Medium) }
            OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth(), placeholder = { Text("Search a town, e.g. Klang, Madurai") }, singleLine = true,
                trailingIcon = { if (searching) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) })
            results.take(8).forEach { p ->
                Column(Modifier.fillMaxWidth().clickable { place = p; q = ""; results = emptyList() }.padding(vertical = 8.dp)) {
                    Text(p.name); Text("%.3f, %.3f · %s".format(p.latitude, p.longitude, p.timeZoneId), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                HorizontalDivider()
            }
            OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth().padding(top = 10.dp), label = { Text("Note (optional)") })
            Text("Birth time is taken in the birth place's time zone. Kept only on this phone.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
            val ok = name.isNotBlank() && local != null && place != null
            Button(onClick = {
                val pl = place!!
                val z = runCatching { ZoneId.of(pl.timeZoneId) }.getOrDefault(ZoneId.systemDefault())
                vm.saveProfile(BirthProfile(existing?.id ?: UUID.randomUUID().toString(), name.trim(), local!!.atZone(z).toInstant().toEpochMilli(), pl, gender, note.trim()))
                nav.back()
            }, enabled = ok, modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp)) { Text("Save") }
        }
    }
    if (confirmDelete && existing != null) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Delete ${existing.name}?") },
        text = { Text("Past readings stay in History.") },
        confirmButton = { TextButton(onClick = { vm.deleteProfile(existing.id); confirmDelete = false; nav.back() }) { Text("Delete") } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
    )
}

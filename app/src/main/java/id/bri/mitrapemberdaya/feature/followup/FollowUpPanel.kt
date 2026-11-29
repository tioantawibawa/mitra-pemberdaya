package id.bri.mitrapemberdaya.feature.followup

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.bri.mitrapemberdaya.core.ui.formatTanggal

@Composable
fun FollowUpPanel(viewModel: FollowUpViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var action by rememberSaveable { mutableStateOf("Kunjungan pendampingan usaha") }
    var outcome by rememberSaveable { mutableStateOf("") }
    var days by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(state.item?.updatedAt) {
        state.item?.let { action = it.action; outcome = it.outcome; days = 0 }
    }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Tindak lanjut", style = MaterialTheme.typography.titleMedium)
            Text("Penanggung jawab: mitra pembina yang ditugaskan", style = MaterialTheme.typography.bodySmall)
            state.item?.let {
                Text(if (it.completedAt != null) "Selesai · ${formatTanggal(it.completedAt)}" else "Tenggat: ${formatTanggal(it.dueAt)}")
            }
            OutlinedTextField(value = action, onValueChange = { action = it.take(500) },
                label = { Text("Tindakan") }, modifier = Modifier.fillMaxWidth())
            Text("Tenggat rencana", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1 to "Besok", 3 to "3 hari", 7 to "7 hari").forEach { (value, title) ->
                    FilterChip(selected = days == value, onClick = { days = value }, label = { Text(title) })
                }
            }
            OutlinedTextField(value = outcome, onValueChange = { outcome = it.take(1000) },
                label = { Text("Hasil tindakan (wajib saat selesai)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            OutlinedButton(onClick = { viewModel.save(action, days, outcome, false) }, enabled = !state.busy,
                modifier = Modifier.fillMaxWidth()) { Text(if (state.item?.completedAt != null) "Buka rencana baru" else "Simpan rencana") }
            Button(onClick = { viewModel.save(action, days, outcome, true) }, enabled = !state.busy && outcome.trim().length >= 3,
                modifier = Modifier.fillMaxWidth()) { Text(if (state.busy) "Menyimpan…" else "Simpan hasil dan selesaikan") }
            Text("Tersimpan di perangkat; dikirim saat koneksi tersedia.", style = MaterialTheme.typography.bodySmall)
        }
    }
}

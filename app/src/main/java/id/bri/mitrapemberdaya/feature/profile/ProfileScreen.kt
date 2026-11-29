package id.bri.mitrapemberdaya.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.bri.mitrapemberdaya.core.ui.component.AvatarInitial
import id.bri.mitrapemberdaya.core.ui.component.InfoRow
import id.bri.mitrapemberdaya.core.ui.component.LoadingState
import id.bri.mitrapemberdaya.core.ui.formatTanggal
import id.bri.mitrapemberdaya.core.ui.label
import id.bri.mitrapemberdaya.core.ui.theme.SuccessGreen

/**
 * Tab Profil (docs/05 §2). Kartu mitra, tombol Sinkronkan (F11, simulasi), entri Leaderboard.
 */
@Composable
fun ProfileScreen(
    onOpenLeaderboard: () -> Unit,
    showMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    if (state.loading) {
        LoadingState(modifier = modifier.fillMaxSize())
        return
    }
    val partner = state.partner

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Kartu profil mitra
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AvatarInitial(text = partner?.name ?: "Mitra", size = 52)
                    Column(modifier = Modifier.padding(start = 12.dp)) {
                        Text(
                            text = partner?.name ?: "Mitra",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = partner?.type?.label() ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                }
                if (partner != null) {
                    Column(modifier = Modifier.padding(top = 12.dp)) {
                        InfoRow("Wilayah", partner.region)
                        InfoRow("Telepon", partner.phone)
                        partner.certifiedAt?.let { InfoRow("Tersertifikasi", formatTanggal(it)) }
                    }
                }
            }
        }

        // Sinkronisasi (F11, simulasi)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (state.pendingSync > 0) Icons.Filled.CloudUpload else Icons.Filled.CloudDone,
                        contentDescription = null,
                        tint = if (state.pendingSync > 0) MaterialTheme.colorScheme.primary else SuccessGreen,
                    )
                    Text(
                        text = if (state.pendingSync > 0) {
                            "${state.pendingSync} catatan tersimpan di perangkat"
                        } else {
                            "Tidak ada catatan aktivitas menunggu kirim"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(start = 10.dp),
                    )
                }
                Button(
                    onClick = {
                        viewModel.sync { summary ->
                            showMessage(
                                "Tersinkron: ${summary.kunjungan} kunjungan, " +
                                    "${summary.updateUsaha} update usaha, ${summary.progresModul} progres modul",
                            )
                        }
                    },
                    enabled = !state.syncing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                ) {
                    Text(if (state.syncing) "Mengirim…" else "Perbarui dan kirim catatan")
                }
            }
        }

        if (state.suspendedPending > 0) Text(
            "${state.suspendedPending} binaan telah dialihkan dan memiliki catatan belum terkirim. Catatan tetap disimpan; hubungi supervisor untuk pemulihan penugasan.",
            color = MaterialTheme.colorScheme.error)
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

        if (id.bri.mitrapemberdaya.BuildConfig.PILOT_API_URL.isBlank()) OutlinedButton(onClick = onOpenLeaderboard, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Leaderboard, contentDescription = null)
            Text("  Leaderboard Mitra (Supervisor)")
        }

        Text(
            text = if (id.bri.mitrapemberdaya.BuildConfig.PILOT_API_URL.isBlank()) "Mode demo — catatan belum dikirim ke server." else "Data dibatasi sesuai penugasan lembaga Anda.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
        )
    }
}

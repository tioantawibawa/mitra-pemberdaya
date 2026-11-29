package id.bri.mitrapemberdaya.feature.visit

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.bri.mitrapemberdaya.core.ui.component.ScreenScaffold
import id.bri.mitrapemberdaya.core.ui.formatTanggalWaktu
import id.bri.mitrapemberdaya.core.ui.theme.SuccessGreen
import id.bri.mitrapemberdaya.core.util.PhotoFiles

/**
 * S4 Check-in Kunjungan (docs/05). GPS otomatis (izin runtime), foto opsional, catatan.
 * Simpan → refresh status debitur → kembali + snackbar.
 */
@Composable
fun VisitCheckInScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: VisitCheckInViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val nowLabel = remember { formatTanggalWaktu(System.currentTimeMillis()) }
    var pendingPhotoPath by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) viewModel.fetchLocation() else viewModel.onLocationDenied()
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture(),
    ) { success ->
        val path = pendingPhotoPath
        if (success && path != null) viewModel.onPhotoCaptured(path)
    }

    LaunchedEffect(Unit) {
        if (viewModel.hasLocationPermission()) viewModel.fetchLocation()
        else permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
    }

    ScreenScaffold(title = "Check-in Kunjungan", onBack = onBack) { modifier ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = state.debtorName.ifBlank { "Debitur" },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = "Waktu: $nowLabel",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            GpsStatusCard(
                status = state.gpsStatus,
                latLng = state.geoPoint?.let { "%.5f, %.5f".format(it.lat, it.lng) },
                onRetry = {
                    if (viewModel.hasLocationPermission()) viewModel.fetchLocation()
                    else permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                },
            )

            // Foto opsional
            OutlinedButton(
                onClick = {
                    val (file, uri) = PhotoFiles.createPhoto(context)
                    pendingPhotoPath = file.absolutePath
                    cameraLauncher.launch(uri)
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Filled.PhotoCamera, contentDescription = null)
                Text(if (state.photoPath == null) "  Ambil Foto (opsional)" else "  Ganti Foto")
            }
            if (state.photoPath != null) {
                Text(
                    text = "Foto tersimpan ✔",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SuccessGreen,
                )
            }

            OutlinedTextField(
                value = state.note,
                onValueChange = viewModel::onNoteChange,
                label = { Text("Catatan (opsional)") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
            )

            Button(
                onClick = { viewModel.save(onSaved) },
                enabled = !state.saving,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (state.saving) "Menyimpan…" else "Simpan dan catat perkembangan")
            }
        }
    }
}

@Composable
private fun GpsStatusCard(
    status: GpsStatus,
    latLng: String?,
    onRetry: () -> Unit,
) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (status) {
                GpsStatus.FETCHING -> CircularProgressIndicator(modifier = Modifier.size(22.dp))
                GpsStatus.OBTAINED -> Icon(Icons.Filled.CheckCircle, null, tint = SuccessGreen)
                GpsStatus.UNAVAILABLE -> Icon(Icons.Filled.LocationOff, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                GpsStatus.IDLE -> Icon(Icons.Filled.LocationOn, null, tint = MaterialTheme.colorScheme.primary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when (status) {
                        GpsStatus.IDLE -> "Menyiapkan lokasi…"
                        GpsStatus.FETCHING -> "Mengambil lokasi…"
                        GpsStatus.OBTAINED -> "Lokasi didapat"
                        GpsStatus.UNAVAILABLE -> "Tanpa lokasi"
                    },
                    style = MaterialTheme.typography.titleMedium,
                )
                if (status == GpsStatus.OBTAINED && latLng != null) {
                    Text(
                        text = latLng,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (status == GpsStatus.UNAVAILABLE) {
                    Text(
                        text = "Kunjungan tetap bisa disimpan.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (status == GpsStatus.UNAVAILABLE) {
                TextButton(onClick = onRetry) { Text("Coba lagi") }
            }
        }
    }
}

package id.bri.mitrapemberdaya.feature.incentive

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.bri.mitrapemberdaya.core.ui.component.LoadingState
import id.bri.mitrapemberdaya.core.ui.formatRupiah
import id.bri.mitrapemberdaya.core.ui.theme.DangerRed

/**
 * S7 Dashboard Insentif (docs/05). Total kuartal + breakdown per tipe + kartu formula transparan.
 * Angka dihitung live dari data kohort (PRD §5) — "transparansi = fitur".
 */
@Composable
fun IncentiveDashboardScreen(
    modifier: Modifier = Modifier,
    viewModel: IncentiveViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val s = state.summary

    if (state.loading) {
        LoadingState(modifier = modifier.fillMaxSize())
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = "Insentif Mitra",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )

        // Total besar
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Total kuartal berjalan (${state.quarterLabel})",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                )
                Text(
                    text = formatRupiah(s.total),
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }

        // Breakdown per tipe
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Rincian",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
                MoneyRow(
                    label = "Fee Kunjungan",
                    sub = "${state.verifiedVisitBasis} kunjungan disetujui supervisor",
                    amount = s.feeKunjungan,
                )
                MoneyRow(
                    label = "Success — Graduasi",
                    sub = "${state.graduatedCount} graduasi terkonfirmasi",
                    amount = s.successGraduasi,
                )
                MoneyRow(
                    label = "Success — Tetap Lancar",
                    sub = "${state.lancarCount} dikonfirmasi lembaga",
                    amount = s.successLancar,
                )
                if (s.penalti > 0) {
                    MoneyRow(
                        label = "Penalti",
                        sub = ">10% kohort SINYAL tanpa tindak lanjut",
                        amount = -s.penalti,
                        negative = true,
                    )
                }
            }
        }

        // Kartu formula
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Bagaimana insentif dihitung",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "• Fee dasar: Rp25.000 × kunjungan disetujui supervisor (maks 2/debitur/bulan)\n" +
                        "• Success fee: Rp100.000 × debitur graduasi + Rp50.000 × debitur tetap lancar\n" +
                        "• Penalti: success fee dipotong 50% bila >10% kohort SINYAL tanpa tindak lanjut",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
                Text(
                    text = "Estimasi insentif; pembayaran mengikuti persetujuan lembaga.",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun MoneyRow(
    label: String,
    sub: String,
    amount: Long,
    negative: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(
                text = sub,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = formatRupiah(amount),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (negative) DangerRed else MaterialTheme.colorScheme.onSurface,
        )
    }
}

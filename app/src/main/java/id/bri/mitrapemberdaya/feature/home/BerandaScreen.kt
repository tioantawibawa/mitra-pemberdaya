package id.bri.mitrapemberdaya.feature.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.bri.mitrapemberdaya.core.database.entity.DebtorEntity
import id.bri.mitrapemberdaya.core.ui.component.AvatarInitial
import id.bri.mitrapemberdaya.core.ui.component.EmptyState
import id.bri.mitrapemberdaya.core.ui.component.LoadingState
import id.bri.mitrapemberdaya.core.ui.component.ScoreBar
import id.bri.mitrapemberdaya.core.ui.component.StatCard
import id.bri.mitrapemberdaya.core.ui.component.StatusBadge
import id.bri.mitrapemberdaya.core.ui.formatRupiahSingkat
import id.bri.mitrapemberdaya.core.ui.formatTerakhirDikunjungi

/**
 * S2 Beranda (docs/05). Sapaan mitra, 3 StatCard, daftar debitur (urut SINYAL→PERHATIAN→SEHAT).
 */
@Composable
fun BerandaScreen(
    onOpenDebtor: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BerandaViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    if (state.loading) {
        LoadingState(modifier = modifier.fillMaxSize())
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column {
                Text(
                    text = "Halo, ${state.partnerName.ifBlank { "Mitra" }}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (state.region.isNotBlank()) {
                    Text(
                        text = state.region,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(
                    title = "Debitur Binaan",
                    value = state.jumlahBinaan.toString(),
                    icon = Icons.Filled.Groups,
                    modifier = Modifier.weight(1f),
                )
                StatCard(
                    title = "Kunjungan Bulan Ini",
                    value = state.kunjunganBulanIni.toString(),
                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                    modifier = Modifier.weight(1f),
                )
                StatCard(
                    title = "Proyeksi Insentif",
                    value = formatRupiahSingkat(state.proyeksiInsentif),
                    icon = Icons.Filled.Payments,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        if (state.debtors.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Filled.Groups,
                    text = "Belum ada debitur binaan.",
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else {
            items(state.debtors, key = { it.id }) { debtor ->
                DebtorListItem(
                    debtor = debtor,
                    lastVisitAt = state.lastVisitByDebtor[debtor.id],
                    onClick = { onOpenDebtor(debtor.id) },
                )
            }
        }
    }
}

@Composable
private fun DebtorListItem(
    debtor: DebtorEntity,
    lastVisitAt: Long?,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AvatarInitial(text = debtor.businessName)
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = debtor.businessName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    StatusBadge(status = debtor.status)
                }
                Text(
                    text = debtor.name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ScoreBar(score = debtor.graduationScore, modifier = Modifier.weight(1f))
                    Text(
                        text = "${debtor.graduationScore}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Text(
                    text = formatTerakhirDikunjungi(lastVisitAt),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}

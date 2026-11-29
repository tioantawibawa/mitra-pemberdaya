package id.bri.mitrapemberdaya.feature.signal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.bri.mitrapemberdaya.core.domain.EarlySignals
import id.bri.mitrapemberdaya.core.ui.component.EmptyState
import id.bri.mitrapemberdaya.core.ui.component.LoadingState
import id.bri.mitrapemberdaya.core.ui.theme.DangerRed

/**
 * S6 Sinyal Dini (docs/05). Kartu debitur pemicu rule F8 + tombol Tindak Lanjuti.
 * Empty state positif jika kohort sehat.
 */
@Composable
fun SignalListScreen(
    onOpenDebtor: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SignalViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    if (state.loading) {
        LoadingState(modifier = modifier.fillMaxSize())
        return
    }

    if (state.items.isEmpty()) {
        EmptyState(
            icon = Icons.Filled.Warning,
            text = "Tidak ada sinyal usaha yang perlu ditindaklanjuti saat ini.",
            modifier = modifier.fillMaxSize(),
        )
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = "Perlu didatangi hari ini",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = DangerRed,
            )
        }
        items(state.items, key = { it.debtor.id }) { item ->
            SignalCard(
                businessName = item.debtor.businessName,
                ownerName = item.debtor.name,
                reasons = signalReasons(item.signals),
                onFollowUp = { onOpenDebtor(item.debtor.id) },
            )
        }
    }
}

private fun signalReasons(signals: EarlySignals): List<String> = buildList {
    if (signals.neverVisited) add("Belum pernah dikunjungi")
    signals.revenueDropPercent?.let { add("Omzet turun $it%") }
    signals.daysWithoutVisit?.let { add("$it hari tanpa kunjungan") }
    if (signals.decliningTwice) add("Kondisi usaha menurun 2x berturut")
    if (isEmpty()) add("Perlu perhatian tindak lanjut")
}

@Composable
private fun SignalCard(
    businessName: String,
    ownerName: String,
    reasons: List<String>,
    onFollowUp: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DangerRed.copy(alpha = 0.08f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Warning, contentDescription = null, tint = DangerRed)
                Column(modifier = Modifier.padding(start = 10.dp)) {
                    Text(
                        text = businessName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = ownerName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Column(modifier = Modifier.padding(top = 8.dp)) {
                reasons.forEach { reason ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Dot(DangerRed)
                        Text(
                            text = reason,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
            }
            OutlinedButton(
                onClick = onFollowUp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
            ) {
                Text("Tindak Lanjuti")
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(start = 6.dp)
                        .size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun Dot(color: Color) {
    Box(
        modifier = Modifier
            .size(6.dp)
            .clip(RoundedCornerShape(50))
            .background(color),
    )
}

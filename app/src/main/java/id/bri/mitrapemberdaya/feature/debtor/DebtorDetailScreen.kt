package id.bri.mitrapemberdaya.feature.debtor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.bri.mitrapemberdaya.core.database.entity.BusinessUpdateEntity
import id.bri.mitrapemberdaya.core.database.entity.DebtorEntity
import id.bri.mitrapemberdaya.core.database.entity.VisitEntity
import id.bri.mitrapemberdaya.core.domain.DomainRules
import id.bri.mitrapemberdaya.core.model.BusinessCondition
import id.bri.mitrapemberdaya.core.ui.component.EmptyState
import id.bri.mitrapemberdaya.core.ui.component.InfoRow
import id.bri.mitrapemberdaya.core.ui.component.LoadingState
import id.bri.mitrapemberdaya.core.ui.component.RevenueChart
import id.bri.mitrapemberdaya.core.ui.component.ScoreBar
import id.bri.mitrapemberdaya.core.ui.component.ScreenScaffold
import id.bri.mitrapemberdaya.core.ui.component.StatusBadge
import id.bri.mitrapemberdaya.core.ui.formatPeriode
import id.bri.mitrapemberdaya.core.ui.formatRupiah
import id.bri.mitrapemberdaya.core.ui.formatTanggal
import id.bri.mitrapemberdaya.core.ui.formatTanggalWaktu
import id.bri.mitrapemberdaya.core.ui.label
import id.bri.mitrapemberdaya.core.ui.theme.DangerRed
import id.bri.mitrapemberdaya.core.ui.theme.SuccessGreen

/**
 * S3 Detail Debitur (docs/05). Tab: Ringkasan · Kunjungan · Modul · Usaha.
 * Fase 1: Ringkasan/Kunjungan/Usaha aktif; Modul placeholder (diisi Fase 2).
 */
@Composable
fun DebtorDetailScreen(
    onBack: () -> Unit,
    onCheckIn: () -> Unit,
    onUpdateBusiness: () -> Unit,
    onOpenModules: () -> Unit,
    showMessage: (String) -> Unit,
    viewModel: DebtorDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val debtor = state.debtor
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = remember { listOf("Ringkasan", "Kunjungan", "Modul", "Usaha") }

    ScreenScaffold(title = debtor?.businessName ?: "Detail Debitur", onBack = onBack) { modifier ->
        Column(modifier = modifier.fillMaxSize()) {
            TabRow(selectedTabIndex = tab) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = tab == index,
                        onClick = { tab = index },
                        text = { Text(title) },
                    )
                }
            }
            if (state.loading) {
                LoadingState(modifier = Modifier.fillMaxSize())
            } else if (debtor == null) {
                EmptyState(
                    icon = Icons.Filled.Inbox,
                    text = "Debitur tidak ditemukan.",
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                when (tab) {
                    0 -> RingkasanTab(
                        debtor = debtor,
                        breakdown = state.breakdown,
                        onCheckIn = onCheckIn,
                        onUpdateBusiness = onUpdateBusiness,
                        onOpenModules = onOpenModules,
                        onRecommend = {
                            viewModel.recommend(showMessage)
                        },
                    )
                    1 -> KunjunganTab(state.visits)
                    2 -> ModulTab()
                    else -> UsahaTab(state.updates)
                }
            }
        }
    }
}

@Composable
private fun RingkasanTab(
    debtor: DebtorEntity,
    breakdown: id.bri.mitrapemberdaya.core.domain.ScoreBreakdown?,
    onCheckIn: () -> Unit,
    onUpdateBusiness: () -> Unit,
    onOpenModules: () -> Unit,
    onRecommend: () -> Unit,
) {
    var showRecommendDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Kartu profil
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = debtor.businessName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    StatusBadge(status = debtor.status)
                }
                InfoRow("Pemilik", debtor.name)
                InfoRow("Jenis Usaha", debtor.businessType.label())
                InfoRow("Produk", debtor.loanProduct)
                InfoRow("Plafon", formatRupiah(debtor.plafon))
                InfoRow("Tanggal Cair", formatTanggal(debtor.disbursedAt))
                InfoRow("Alamat", debtor.address)
            }
        }

        id.bri.mitrapemberdaya.feature.followup.FollowUpPanel()

        InfoRow("Tahap graduasi", when (debtor.graduationStage) {
            "RECOMMENDED" -> "Direkomendasikan"
            "REVIEWED" -> "Sudah ditinjau"
            "APPROVED" -> "Disetujui"
            "GRADUATED" -> "Graduasi terkonfirmasi"
            else -> "Belum direkomendasikan"
        })

        // Kartu skor graduasi
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Skor Kesiapan Graduasi",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(top = 8.dp)) {
                    Text(
                        text = "${debtor.graduationScore}",
                        fontSize = 44.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "/100",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
                    )
                }
                Text(
                    text = DomainRules.graduationLabel(debtor.graduationScore).display,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.tertiary,
                )
                ScoreBar(
                    score = debtor.graduationScore,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 12.dp),
                )
                if (breakdown != null) {
                    Text(
                        text = "Rincian komponen",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                    ComponentBar("Progres Modul", breakdown.moduleRatio, breakdown.modulePoints, 40)
                    ComponentBar("Tren Usaha", breakdown.trendRatio, breakdown.trendPoints, 30)
                    ComponentBar("Kunjungan", breakdown.visitRatio, breakdown.visitPoints, 20)
                    ComponentBar("Kelengkapan Data", breakdown.dataRatio, breakdown.dataPoints, 10)
                }
            }
        }

        // Aksi inti
        Button(onClick = onCheckIn, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.LocationOn, contentDescription = null)
            Text("  Check-in Kunjungan")
        }
        Button(onClick = onUpdateBusiness, modifier = Modifier.fillMaxWidth()) {
            Text("Catat Perkembangan Usaha")
        }
        OutlinedButton(onClick = onOpenModules, modifier = Modifier.fillMaxWidth()) {
            Text("Modul Pembinaan")
        }

        // F7: jembatan graduasi
        when {
            debtor.recommendedAt != null -> RecommendedBanner()
            DomainRules.isReadyForRecommendation(debtor.graduationScore) -> {
                Button(
                    onClick = { showRecommendDialog = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiary,
                        contentColor = MaterialTheme.colorScheme.onTertiary,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.MilitaryTech, contentDescription = null)
                    Text("  Rekomendasikan Pre-Assessment Naik Kelas")
                }
            }
        }
    }

    if (showRecommendDialog) {
        AlertDialog(
            onDismissRequest = { showRecommendDialog = false },
            title = { Text("Rekomendasikan Naik Kelas?") },
            text = {
                Text(
                    "Debitur \"${debtor.businessName}\" akan diusulkan untuk pre-assessment " +
                        "suplesi/naik kelas. Tindakan ini disimulasikan pada MVP.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showRecommendDialog = false
                    onRecommend()
                }) { Text("Rekomendasikan") }
            },
            dismissButton = {
                TextButton(onClick = { showRecommendDialog = false }) { Text("Batal") }
            },
        )
    }
}

@Composable
private fun RecommendedBanner() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SuccessGreen.copy(alpha = 0.14f))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = SuccessGreen)
        Text(
            text = "Sudah direkomendasikan untuk pre-assessment naik kelas.",
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = SuccessGreen,
        )
    }
}

@Composable
private fun ComponentBar(label: String, ratio: Double, points: Int, maxPoints: Int) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = "$points/$maxPoints",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        LinearProgressIndicator(
            progress = { ratio.toFloat().coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp)
                .clip(RoundedCornerShape(50)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
    }
}

@Composable
private fun KunjunganTab(visits: List<VisitEntity>) {
    if (visits.isEmpty()) {
        EmptyState(
            icon = Icons.Filled.Inbox,
            text = "Belum ada kunjungan tercatat.",
            modifier = Modifier.fillMaxSize(),
        )
        return
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        visits.forEach { visit ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val verified = visit.verified && visit.lat != null
                    Icon(
                        imageVector = if (verified) Icons.Filled.CheckCircle else Icons.Filled.LocationOff,
                        contentDescription = null,
                        tint = if (verified) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = formatTanggalWaktu(visit.visitedAt),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = if (verified) "Kunjungan disetujui supervisor" else if (visit.lat != null) "GPS tercatat · menunggu pemeriksaan" else "Tanpa lokasi · menunggu pemeriksaan",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (!visit.note.isNullOrBlank()) {
                            Text(
                                text = visit.note,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                    }
                    visit.photoPath?.let { VisitPhotoThumbnail(path = it) }
                }
            }
        }
    }
}

@Composable
private fun ModulTab(
    moduleViewModel: id.bri.mitrapemberdaya.feature.module.ModuleChecklistViewModel = hiltViewModel(),
) {
    val moduleState by moduleViewModel.uiState.collectAsStateWithLifecycle()
    if (moduleState.modules.isEmpty()) {
        EmptyState(
            icon = Icons.Filled.Inbox,
            text = "Belum ada modul pembinaan.",
            modifier = Modifier.fillMaxSize(),
        )
    } else {
        id.bri.mitrapemberdaya.feature.module.ModuleChecklistContent(
            modules = moduleState.modules,
            onToggle = moduleViewModel::toggleStep,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun UsahaTab(updates: List<BusinessUpdateEntity>) {
    if (updates.isEmpty()) {
        EmptyState(
            icon = Icons.Filled.Inbox,
            text = "Belum ada catatan perkembangan usaha.",
            modifier = Modifier.fillMaxSize(),
        )
        return
    }
    val oldestFirst = updates.asReversed()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        RevenueChart(
            revenues = oldestFirst.map { it.revenue },
            costs = oldestFirst.map { it.cost },
            modifier = Modifier.fillMaxWidth(),
        )
        updates.forEach { update ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = formatPeriode(update.periodMonth),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        ConditionChip(update.condition)
                    }
                    InfoRow("Omzet", formatRupiah(update.revenue))
                    InfoRow("Biaya", formatRupiah(update.cost))
                    InfoRow("Karyawan", update.employees.toString())
                    if (!update.note.isNullOrBlank()) {
                        Text(
                            text = update.note,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ConditionChip(condition: BusinessCondition) {
    val color = when (condition) {
        BusinessCondition.NAIK -> SuccessGreen
        BusinessCondition.STABIL -> MaterialTheme.colorScheme.onSurfaceVariant
        BusinessCondition.TURUN -> DangerRed
    }
    Text(
        text = condition.label(),
        color = color,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

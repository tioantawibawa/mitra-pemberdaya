package id.bri.mitrapemberdaya.feature.business

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.bri.mitrapemberdaya.core.model.BusinessCondition
import id.bri.mitrapemberdaya.core.ui.component.ScreenScaffold
import id.bri.mitrapemberdaya.core.ui.formatPeriode
import id.bri.mitrapemberdaya.core.ui.label

/**
 * S5 Form Update Usaha (docs/05). "Neraca sederhana": omzet, biaya, karyawan, kondisi, catatan.
 * Validasi omzet & biaya > 0. Simpan → refresh skor/status → kembali + snackbar.
 */
@Composable
fun BusinessUpdateScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: BusinessUpdateViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    ScreenScaffold(title = "Catat Perkembangan Usaha", onBack = onBack) { modifier ->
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
                text = "Periode: ${formatPeriode(state.periodMonth)}",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Text(if (state.restored) "Draf dipulihkan. Periksa kembali sebelum menyimpan." else "Draf disimpan otomatis di perangkat.", style = MaterialTheme.typography.bodySmall)
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            OutlinedTextField(
                value = state.revenue,
                onValueChange = viewModel::onRevenueChange,
                label = { Text("Omzet bulanan (Rp)") },
                isError = state.revenue.isNotEmpty() && !state.revenueValid,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = state.cost,
                onValueChange = viewModel::onCostChange,
                label = { Text("Biaya / HPP (Rp)") },
                isError = state.cost.isNotEmpty() && !state.costValid,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = state.employees,
                onValueChange = viewModel::onEmployeesChange,
                label = { Text("Jumlah karyawan") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Text("Kondisi usaha", style = MaterialTheme.typography.titleMedium)
            val conditions = BusinessCondition.entries
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                conditions.forEachIndexed { index, condition ->
                    SegmentedButton(
                        selected = state.condition == condition,
                        onClick = { viewModel.onConditionChange(condition) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = conditions.size),
                    ) {
                        Text(condition.label())
                    }
                }
            }

            OutlinedTextField(
                value = state.note,
                onValueChange = viewModel::onNoteChange,
                label = { Text("Catatan (opsional)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )

            Button(
                onClick = { viewModel.save(onSaved) },
                enabled = state.canSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
            ) {
                Text(if (state.saving) "Menyimpan…" else "Simpan")
            }
        }
    }
}

package id.bri.mitrapemberdaya.feature.login

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * S1 Login (mock) — docs/05. Dropdown pilih mitra dari seed + tombol Masuk.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit,
    viewModel: LoginViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var expanded by remember { mutableStateOf(false) }
    val selectedPartner = state.partners.firstOrNull { it.id == state.selectedPartnerId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "Mitra Pemberdaya",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = "Pendamping usaha debitur mikro",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 32.dp),
        )

        if (state.serverConfigured) {
            OutlinedTextField(value = state.remote.email, onValueChange = viewModel::email,
                label = { Text("Email lembaga") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Email))
            OutlinedTextField(value = state.remote.password, onValueChange = viewModel::password,
                label = { Text("Password") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation())
            state.remote.error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp)) }
        } else ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = it },
            modifier = Modifier.fillMaxWidth(),
        ) {
            OutlinedTextField(
                value = selectedPartner?.name ?: "Pilih mitra",
                onValueChange = {},
                readOnly = true,
                label = { Text("Masuk sebagai") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                modifier = Modifier
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth(),
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
            ) {
                state.partners.forEach { partner ->
                    DropdownMenuItem(
                        text = { Text(partner.name) },
                        onClick = {
                            viewModel.selectPartner(partner.id)
                            expanded = false
                        },
                    )
                }
            }
        }

        Button(
            onClick = { viewModel.login(onLoginSuccess) },
            enabled = !state.remote.busy && (if (state.serverConfigured) state.remote.email.isNotBlank() && state.remote.password.isNotBlank() else state.selectedPartnerId != null),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 20.dp),
        ) {
            Text(if (state.remote.busy) "Memeriksa akun…" else "Masuk")
        }

        if (state.serverConfigured && state.canWorkOffline) {
            androidx.compose.material3.TextButton(onClick = { viewModel.offline(onLoginSuccess) }) { Text("Lanjutkan pekerjaan tersimpan") }
        }
        Text(
            text = if (state.serverConfigured) "Catatan tetap dapat dikerjakan tanpa internet setelah masuk pertama kali." else "Mode demo — seluruh data adalah simulasi.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 40.dp),
        )
    }
}

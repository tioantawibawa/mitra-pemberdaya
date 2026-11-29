package id.bri.mitrapemberdaya.feature.login

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun LoginScreen(onLoginSuccess: () -> Unit, viewModel: LoginViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showPassword by rememberSaveable { mutableStateOf(false) }
    MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFF174F70)), typography = MaterialTheme.typography) {
    Box(Modifier.fillMaxSize().background(Color.White).safeDrawingPadding().imePadding(), contentAlignment = Alignment.Center) {
        Column(Modifier.widthIn(max = 440.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Mitra Pemberdaya", style = MaterialTheme.typography.headlineMedium, color = Color(0xFF172B3A))
            Text("Pendampingan usaha, dalam satu tempat.", style = MaterialTheme.typography.bodyLarge, color = Color(0xFF52616B))
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (state.registering) {
                    OutlinedButton(onClick = { viewModel.mode(false) }, enabled = !state.busy, modifier = Modifier.weight(1f)) { Text("Masuk") }
                    Button(onClick = {}, modifier = Modifier.weight(1f)) { Text("Daftar") }
                } else {
                    Button(onClick = {}, modifier = Modifier.weight(1f)) { Text("Masuk") }
                    OutlinedButton(onClick = { viewModel.mode(true) }, enabled = !state.busy, modifier = Modifier.weight(1f)) { Text("Daftar") }
                }
            }
            Text(if (state.registering) "Buat akun mitra" else "Selamat datang kembali", style = MaterialTheme.typography.titleLarge, color = Color(0xFF172B3A))
            if (state.registering) OutlinedTextField(value = state.name, onValueChange = viewModel::name,
                label = { Text("Nama lengkap") }, singleLine = true, enabled = !state.busy, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = state.email, onValueChange = viewModel::email, label = { Text("Email") },
                singleLine = true, enabled = !state.busy, modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
            OutlinedTextField(value = state.password, onValueChange = viewModel::password, label = { Text("Password") },
                singleLine = true, enabled = !state.busy, modifier = Modifier.fillMaxWidth(),
                supportingText = if (state.registering) ({ Text("Gunakan minimal 12 karakter.") }) else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = { TextButton(onClick = { showPassword = !showPassword }) { Text(if (showPassword) "Sembunyikan" else "Lihat") } })
            if (state.registering) OutlinedTextField(value = state.confirmation, onValueChange = viewModel::confirmation,
                label = { Text("Ulangi password") }, singleLine = true, enabled = !state.busy, modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation())
            state.message?.let { Text(it, color = Color(0xFF176545), style = MaterialTheme.typography.bodyMedium) }
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
            if (!state.serverConfigured) Text("Layanan akun belum terhubung. Pendaftaran dan login akan tersedia setelah server diaktifkan.",
                color = Color(0xFF52616B), style = MaterialTheme.typography.bodyMedium)
            Button(onClick = { viewModel.submit(onLoginSuccess) }, enabled = state.serverConfigured && !state.busy,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                if (state.busy) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    Spacer(Modifier.width(12.dp))
                }
                Text(if (state.busy) "Mohon tunggu…" else if (state.registering) "Buat akun" else "Masuk")
            }
            if (state.canWorkOffline) TextButton(onClick = { viewModel.offline(onLoginSuccess) }, enabled = !state.busy,
                modifier = Modifier.fillMaxWidth()) { Text("Lanjutkan pekerjaan tersimpan") }
            Text(if (state.registering) "Setelah mendaftar, daftar binaan akan muncul saat pengelola menugaskannya kepada Anda."
                else "Gunakan email dan password yang telah Anda daftarkan.", color = Color(0xFF52616B), style = MaterialTheme.typography.bodySmall)
        }
    }
    }
}

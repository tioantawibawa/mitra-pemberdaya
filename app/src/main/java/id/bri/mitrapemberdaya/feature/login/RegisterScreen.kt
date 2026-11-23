package id.bri.mitrapemberdaya.feature.login

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** Daftar akun mitra via email. Data disimpan di PostgreSQL (VPS) + disalin ke Room. */
@Composable
fun RegisterScreen(
    onRegistered: () -> Unit,
    onBack: () -> Unit,
    viewModel: RegisterViewModel = hiltViewModel(),
) {
    val s by viewModel.uiState.collectAsStateWithLifecycle()
    val field = Modifier.fillMaxWidth().padding(top = 12.dp)

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
    ) {
        Text("Daftar Mitra", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
        Text(
            "Buat akun untuk mulai membina debitur.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
        )
        OutlinedTextField(s.name, { v -> viewModel.update { copy(name = v) } }, field,
            label = { Text("Nama lengkap") }, singleLine = true)
        OutlinedTextField(s.email, { v -> viewModel.update { copy(email = v) } }, field,
            label = { Text("Email") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
        OutlinedTextField(s.phone, { v -> viewModel.update { copy(phone = v) } }, field,
            label = { Text("Nomor telepon (opsional)") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone))
        OutlinedTextField(s.region, { v -> viewModel.update { copy(region = v) } }, field,
            label = { Text("Wilayah binaan (opsional)") }, singleLine = true)
        OutlinedTextField(s.password, { v -> viewModel.update { copy(password = v) } }, field,
            label = { Text("Kata sandi (min. 8 karakter)") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
        OutlinedTextField(s.confirmPassword, { v -> viewModel.update { copy(confirmPassword = v) } }, field,
            label = { Text("Ulangi kata sandi") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))

        s.error?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 12.dp))
        }

        Button(
            onClick = { viewModel.register(onRegistered) },
            enabled = !s.loading,
            modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
        ) {
            if (s.loading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) else Text("Daftar")
        }
        TextButton(onClick = onBack, enabled = !s.loading) { Text("Sudah punya akun? Masuk") }
    }
}

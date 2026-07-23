package id.bri.mitrapemberdaya.feature.module

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.bri.mitrapemberdaya.core.ui.component.EmptyState
import id.bri.mitrapemberdaya.core.ui.component.ScreenScaffold

/**
 * Layar Modul Pembinaan standalone (docs/05 S3b). Reuse [ModuleChecklistContent].
 */
@Composable
fun ModuleChecklistScreen(
    debtorId: Long,
    onBack: () -> Unit,
    viewModel: ModuleChecklistViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    ScreenScaffold(title = "Modul Pembinaan", onBack = onBack) { modifier ->
        if (state.modules.isEmpty()) {
            EmptyState(
                icon = Icons.Filled.Inbox,
                text = "Belum ada modul pembinaan.",
                modifier = modifier.fillMaxSize(),
            )
        } else {
            ModuleChecklistContent(
                modules = state.modules,
                onToggle = viewModel::toggleStep,
                modifier = modifier,
            )
        }
    }
}

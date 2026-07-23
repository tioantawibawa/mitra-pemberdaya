package id.bri.mitrapemberdaya.feature.module

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.bri.mitrapemberdaya.core.domain.RefreshDebtorStatusUseCase
import id.bri.mitrapemberdaya.core.repository.MitraRepository
import id.bri.mitrapemberdaya.navigation.Screen
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class StepUi(
    val id: Long,
    val title: String,
    val orderIndex: Int,
    val completedAt: Long?,
) {
    val done: Boolean get() = completedAt != null
}

data class ModuleUi(
    val id: Long,
    val title: String,
    val orderIndex: Int,
    val steps: List<StepUi>,
) {
    val completedCount: Int get() = steps.count { it.done }
    val totalCount: Int get() = steps.size
    val progress: Float get() = if (totalCount > 0) completedCount.toFloat() / totalCount else 0f
}

data class ModuleChecklistUiState(
    val modules: List<ModuleUi> = emptyList(),
    val loading: Boolean = true,
)

@HiltViewModel
class ModuleChecklistViewModel @Inject constructor(
    private val repository: MitraRepository,
    private val refreshDebtorStatus: RefreshDebtorStatusUseCase,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val debtorId: Long = savedStateHandle.get<Long>(Screen.ARG_DEBTOR_ID) ?: 0L

    val uiState: StateFlow<ModuleChecklistUiState> = combine(
        repository.observeModules(),
        repository.observeSteps(),
        repository.observeProgress(debtorId),
    ) { modules, steps, progress ->
        val completedAtByStep = progress.associate { it.stepId to it.completedAt }
        val modulesUi = modules
            .sortedBy { it.orderIndex }
            .map { module ->
                ModuleUi(
                    id = module.id,
                    title = module.title,
                    orderIndex = module.orderIndex,
                    steps = steps
                        .filter { it.moduleId == module.id }
                        .sortedBy { it.orderIndex }
                        .map { step ->
                            StepUi(
                                id = step.id,
                                title = step.title,
                                orderIndex = step.orderIndex,
                                completedAt = completedAtByStep[step.id],
                            )
                        },
                )
            }
        ModuleChecklistUiState(modules = modulesUi, loading = false)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ModuleChecklistUiState())

    fun toggleStep(stepId: Long, completed: Boolean) {
        viewModelScope.launch {
            repository.setStepCompleted(debtorId, stepId, completed)
            refreshDebtorStatus(debtorId)
        }
    }
}

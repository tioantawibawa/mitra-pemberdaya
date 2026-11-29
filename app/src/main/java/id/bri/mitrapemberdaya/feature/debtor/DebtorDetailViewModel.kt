package id.bri.mitrapemberdaya.feature.debtor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.bri.mitrapemberdaya.core.database.entity.BusinessUpdateEntity
import id.bri.mitrapemberdaya.core.database.entity.DebtorEntity
import id.bri.mitrapemberdaya.core.database.entity.VisitEntity
import id.bri.mitrapemberdaya.core.domain.DomainRules
import id.bri.mitrapemberdaya.core.domain.ScoreBreakdown
import id.bri.mitrapemberdaya.core.repository.MitraRepository
import id.bri.mitrapemberdaya.navigation.Screen
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DebtorDetailUiState(
    val debtor: DebtorEntity? = null,
    val visits: List<VisitEntity> = emptyList(),
    val updates: List<BusinessUpdateEntity> = emptyList(), // periodMonth DESC (terbaru dulu)
    val breakdown: ScoreBreakdown? = null,
    val loading: Boolean = true,
)

@HiltViewModel
class DebtorDetailViewModel @Inject constructor(
    private val repository: MitraRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val debtorId: Long = savedStateHandle.get<Long>(Screen.ARG_DEBTOR_ID) ?: 0L

    val uiState: StateFlow<DebtorDetailUiState> = combine(
        repository.observeDebtor(debtorId),
        repository.observeVisits(debtorId),
        repository.observeBusinessUpdates(debtorId),
        repository.observeSteps(),
        repository.observeProgress(debtorId),
    ) { debtor, visits, updates, steps, progress ->
        val now = System.currentTimeMillis()
        val visits90 = visits.count { it.visitedAt <= now && now - it.visitedAt <= 90 * DomainRules.DAY_MS }
        val breakdown = DomainRules.scoreBreakdown(
            completedSteps = progress.count { it.completedAt != null },
            totalSteps = steps.size,
            recentConditions = updates.map { it.condition }, // terbaru dulu
            visitsLast90Days = visits90,
            businessUpdateCount = updates.size,
        )
        DebtorDetailUiState(
            debtor = debtor,
            visits = visits,
            updates = updates,
            breakdown = breakdown,
            loading = false,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DebtorDetailUiState())

    /** F7: rekomendasikan pre-assessment graduasi (simulasi kirim). */
    fun recommend(onDone: (String) -> Unit) {
        viewModelScope.launch {
            try {
                repository.recommendDebtor(debtorId)
                onDone("Rekomendasi tersimpan; menunggu pengiriman dan peninjauan supervisor")
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                onDone("Rekomendasi belum tersimpan. Periksa kembali skor dan tahap graduasi.")
            }
        }
    }
}

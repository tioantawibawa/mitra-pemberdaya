package id.bri.mitrapemberdaya.feature.signal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.bri.mitrapemberdaya.core.data.AppPreferences
import id.bri.mitrapemberdaya.core.database.entity.DebtorEntity
import id.bri.mitrapemberdaya.core.domain.DomainRules
import id.bri.mitrapemberdaya.core.domain.EarlySignals
import id.bri.mitrapemberdaya.core.model.StatusDebitur
import id.bri.mitrapemberdaya.core.repository.MitraRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class SignalItem(
    val debtor: DebtorEntity,
    val signals: EarlySignals,
)

data class SignalUiState(
    val items: List<SignalItem> = emptyList(),
    val loading: Boolean = true,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SignalViewModel @Inject constructor(
    private val repository: MitraRepository,
    prefs: AppPreferences,
) : ViewModel() {

    private val partnerIdFlow = prefs.loggedInPartnerIdFlow.map { it ?: 1L }

    val uiState: StateFlow<SignalUiState> = partnerIdFlow.flatMapLatest { partnerId ->
        combine(
            repository.observeDebtors(partnerId),
            repository.observeLastVisitPerDebtor(),
        ) { debtors, lastVisits ->
            debtors to lastVisits.associate { it.debtorId to it.lastVisitAt }
        }
    }.mapLatest { (debtors, lastVisitByDebtor) ->
        val now = System.currentTimeMillis()
        val items = debtors
            .filter { it.status == StatusDebitur.SINYAL }
            .map { debtor ->
                val updates = repository.getBusinessUpdates(debtor.id) // terbaru dulu
                val signals = DomainRules.evaluateSignals(
                    revenuesNewestFirst = updates.map { it.revenue },
                    conditionsNewestFirst = updates.map { it.condition },
                    daysSinceLastVisit = DomainRules.daysSince(lastVisitByDebtor[debtor.id], now),
                )
                SignalItem(debtor = debtor, signals = signals)
            }
        SignalUiState(items = items, loading = false)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SignalUiState())
}

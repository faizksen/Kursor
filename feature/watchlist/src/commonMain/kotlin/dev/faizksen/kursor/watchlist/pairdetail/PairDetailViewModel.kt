package dev.faizksen.kursor.watchlist.pairdetail

import androidx.lifecycle.viewModelScope
import dev.faizksen.kursor.domain.DeletePairUseCase
import dev.faizksen.kursor.domain.FlipPairUseCase
import dev.faizksen.kursor.domain.ObservePairDetailUseCase
import dev.faizksen.kursor.domain.ObservePairHistoryUseCase
import dev.faizksen.kursor.domain.RequestHistoryBackfillUseCase
import dev.faizksen.kursor.model.HistoryPeriod
import dev.faizksen.kursor.model.PairHistory
import dev.faizksen.kursor.model.ProviderKey
import dev.faizksen.kursor.model.WatchedPairDetail
import dev.faizksen.kursor.ui.BaseMviViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

class PairDetailViewModel(
    private val pairId: Long,
    observePairDetail: ObservePairDetailUseCase,
    observePairHistory: ObservePairHistoryUseCase,
    private val requestHistoryBackfill: RequestHistoryBackfillUseCase,
    private val deletePair: DeletePairUseCase,
    private val flipPair: FlipPairUseCase,
): BaseMviViewModel<PairDetailUiState, PairDetailUiAction, PairDetailUiEffect>(
    PairDetailUiState.Loading
) {
    private val period = MutableStateFlow(DefaultPeriod)
    private var askedFor: ProviderKey? = null

    @OptIn(ExperimentalCoroutinesApi::class)
    private val detailWithHistory = combine(
        observePairDetail(pairId),
        period,
    ) { detail, period -> detail to period }
        .flatMapLatest { (detail, period) ->
            val provider = detail?.watched?.watchedPair?.provider

            if (detail == null || provider == null) {
                flowOf(Triple(detail, period, null))
            } else {
                observePairHistory(
                    pair = detail.watched.watchedPair.pair,
                    provider = provider,
                    period = period,
                    inverted = detail.watched.watchedPair.inverted,
                ).map { history -> Triple(detail, period, history) }
            }
        }

    init {
        detailWithHistory
            .onEach { (detail, period, history) ->
                detail?.askForHistory()

                updateState {
                    if (detail == null) {
                        PairDetailUiState.Gone
                    } else {
                        PairDetailUiState.Watching(
                            watched = detail.watched,
                            provider = detail.provider,
                            period = period,
                            history = history,
                        )
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    override fun handleActions(action: PairDetailUiAction) {
        when (action) {
            PairDetailUiAction.FlipClicked -> viewModelScope.launch { flipPair(pairId) }
            PairDetailUiAction.DeleteClicked -> delete()
            is PairDetailUiAction.PeriodPicked -> period.value = action.period
        }
    }

    private fun WatchedPairDetail.askForHistory() {
        val provider = watched.watchedPair.provider ?: return

        if (askedFor == provider) return

        askedFor = provider
        requestHistoryBackfill(watched.watchedPair.pair, provider)
    }

    private fun delete() {
        viewModelScope.launch {
            deletePair(pairId)
            sendEffect(PairDetailUiEffect.Deleted)
        }
    }
}

internal val DefaultPeriod = HistoryPeriod.MONTH

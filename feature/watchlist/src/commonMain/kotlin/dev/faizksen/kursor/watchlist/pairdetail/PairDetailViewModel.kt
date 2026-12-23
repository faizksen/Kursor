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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.shareIn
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
    private val history = MutableStateFlow<PairHistory?>(null)
    private var askedFor: ProviderKey? = null

    private val detail = observePairDetail(pairId)
        .onEach { detail -> detail?.askForHistory() }
        .shareIn(viewModelScope, SharingStarted.Eagerly, replay = 1)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val watchedHistory = detail
        .filterNotNull()
        .map { detail -> detail.watched.watchedPair }
        .distinctUntilChanged { older, newer ->
            older.pair == newer.pair &&
                older.provider == newer.provider &&
                older.inverted == newer.inverted
        }
        .combine(period) { watchedPair, period -> watchedPair to period }
        .flatMapLatest { (watchedPair, period) ->
            val provider = watchedPair.provider

            flow {
                emit(null)

                if (provider != null) {
                    emitAll(
                        observePairHistory(
                            pair = watchedPair.pair,
                            provider = provider,
                            period = period,
                            inverted = watchedPair.inverted,
                        )
                    )
                }
            }
        }

    init {
        combine(detail, period, history) { detail, period, history ->
            Triple(detail, period, history)
        }
            .onEach { (detail, period, history) ->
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

        watchedHistory
            .onEach { loaded -> history.value = loaded }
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

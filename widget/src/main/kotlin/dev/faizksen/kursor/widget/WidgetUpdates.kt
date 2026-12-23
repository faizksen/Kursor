package dev.faizksen.kursor.widget

import dev.faizksen.kursor.data.RatesRepository
import dev.faizksen.kursor.domain.WidgetRefresher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlin.time.Duration.Companion.milliseconds

class WidgetUpdates(
    private val ratesRepository: RatesRepository,
    private val widgets: WidgetRefresher,
) {

    @OptIn(FlowPreview::class)
    fun watch(scope: CoroutineScope) {
        ratesRepository
            .observeWatchlist()
            .map { watched ->
                watched.map { pair ->
                    listOf(
                        pair.watchedPair.id,
                        pair.watchedPair.pair,
                        pair.watchedPair.provider,
                        pair.watchedPair.inverted,
                        pair.rate?.value,
                    )
                }
            }
            .distinctUntilChanged()
            .drop(1)
            .debounce(SettleFor)
            .onEach { widgets.refresh() }
            .launchIn(scope)
    }
}

private val SettleFor = 300.milliseconds

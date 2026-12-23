package dev.faizksen.kursor.pairdetail.di

import androidx.lifecycle.SavedStateHandle
import androidx.navigation.toRoute
import dev.faizksen.kursor.pairdetail.PairDetailViewModel
import dev.faizksen.kursor.pairdetail.navigation.PairDetailRoute
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val pairDetailModule = module {
    viewModel { (handle: SavedStateHandle) ->
        PairDetailViewModel(
            pairId = handle.toRoute<PairDetailRoute>().pairId,
            observePairDetail = get(),
            observePairHistory = get(),
            requestHistoryBackfill = get(),
            deletePair = get(),
            flipPair = get(),
        )
    }
}

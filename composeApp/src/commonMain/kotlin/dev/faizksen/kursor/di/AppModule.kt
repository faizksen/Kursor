package dev.faizksen.kursor.di

import dev.faizksen.kursor.alerts.di.alertsModule
import dev.faizksen.kursor.converter.di.converterModule
import dev.faizksen.kursor.domain.di.domainModule
import dev.faizksen.kursor.pairdetail.di.pairDetailModule
import dev.faizksen.kursor.settings.di.settingsModule
import dev.faizksen.kursor.ui.MainViewModel
import dev.faizksen.kursor.watchlist.di.watchlistModule
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val appModule = module {
    includes(
        domainModule,
        watchlistModule,
        pairDetailModule,
        converterModule,
        alertsModule,
        settingsModule,
    )

    viewModelOf(::MainViewModel)
}

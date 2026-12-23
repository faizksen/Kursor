package dev.faizksen.kursor.alerts.di

import dev.faizksen.kursor.alerts.AlertsViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val alertsModule = module {
    viewModelOf(::AlertsViewModel)
}

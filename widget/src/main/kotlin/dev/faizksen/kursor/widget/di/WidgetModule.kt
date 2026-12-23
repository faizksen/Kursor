package dev.faizksen.kursor.widget.di

import dev.faizksen.kursor.domain.WidgetRefresher
import dev.faizksen.kursor.widget.WidgetRefresherImpl
import dev.faizksen.kursor.widget.WidgetUpdates
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

val widgetModule = module {
    single { WidgetRefresherImpl(androidContext()) } bind WidgetRefresher::class
    singleOf(::WidgetUpdates)
}

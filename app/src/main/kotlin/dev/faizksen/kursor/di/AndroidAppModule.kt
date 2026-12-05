package dev.faizksen.kursor.di

import dev.faizksen.kursor.sync.di.syncModule
import org.koin.dsl.module

val androidAppModule = module {
    includes(appModule, syncModule)
}

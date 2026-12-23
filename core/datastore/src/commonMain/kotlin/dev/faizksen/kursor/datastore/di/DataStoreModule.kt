package dev.faizksen.kursor.datastore.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import dev.faizksen.kursor.datastore.DataStoreSettingsStore
import dev.faizksen.kursor.datastore.SettingsStore
import okio.Path.Companion.toPath
import org.koin.core.module.Module
import org.koin.dsl.module

expect val platformDataStoreModule: Module

val dataStoreModule = module {
    includes(platformDataStoreModule)

    single<SettingsStore> { DataStoreSettingsStore(get()) }
}

internal fun kursorPreferences(
    path: String,
    dispatcher: CoroutineDispatcher,
): DataStore<Preferences> = PreferenceDataStoreFactory.createWithPath(
    scope = CoroutineScope(dispatcher + SupervisorJob()),
    produceFile = { path.toPath() },
)

internal const val PREFERENCES_NAME = "kursor.preferences_pb"

package dev.faizksen.kursor.datastore.di

import android.content.Context
import dev.faizksen.kursor.common.di.IoDispatcher
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformDataStoreModule: Module = module {
    single {
        val context = get<Context>()

        kursorPreferences(
            path = context.filesDir.resolve(PREFERENCES_NAME).absolutePath,
            dispatcher = get<IoDispatcher>().dispatcher,
        )
    }
}

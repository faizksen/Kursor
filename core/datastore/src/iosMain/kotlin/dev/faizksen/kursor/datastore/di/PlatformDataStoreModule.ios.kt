package dev.faizksen.kursor.datastore.di

import dev.faizksen.kursor.common.di.IoDispatcher
import kotlinx.cinterop.ExperimentalForeignApi
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

actual val platformDataStoreModule: Module = module {
    single {
        kursorPreferences(
            path = preferencesPath(),
            dispatcher = get<IoDispatcher>().dispatcher,
        )
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun preferencesPath(): String {
    val documents = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = false,
        error = null,
    )

    return requireNotNull(documents?.path) + "/$PREFERENCES_NAME"
}

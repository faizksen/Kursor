package dev.faizksen.kursor

import android.app.Application
import androidx.work.Configuration
import dev.faizksen.kursor.di.androidAppModule
import dev.faizksen.kursor.widget.WidgetUpdates
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.android.ext.android.inject
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.workmanager.factory.KoinWorkerFactory
import org.koin.core.context.startKoin

class KursorApplication : Application(), Configuration.Provider {

    private val widgetUpdates: WidgetUpdates by inject()

    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@KursorApplication)
            modules(androidAppModule)
        }
        widgetUpdates.watch(CoroutineScope(SupervisorJob() + Dispatchers.Default))
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(KoinWorkerFactory())
            .build()
}

package dev.faizksen.kursor.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import dev.faizksen.kursor.domain.RequestManualSyncUseCase
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class RefreshAction : ActionCallback, KoinComponent {

    private val requestManualSync: RequestManualSyncUseCase by inject()

    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        requestManualSync()
    }
}

package dev.faizksen.kursor.sync

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import dev.faizksen.kursor.domain.SetAlertEnabledUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class AlertSwitchOnReceiver : BroadcastReceiver(), KoinComponent {

    private val setAlertEnabled: SetAlertEnabledUseCase by inject()

    override fun onReceive(context: Context, intent: Intent) {
        val ruleId = intent.getLongExtra(RuleId, 0)

        if (ruleId <= 0) return

        val finished = goAsync()

        NotificationManagerCompat.from(context).cancel(notificationId(ruleId))

        CoroutineScope(Dispatchers.Default).launch {
            try {
                setAlertEnabled(id = ruleId, enabled = true)
            } finally {
                finished.finish()
            }
        }
    }

    companion object {
        const val RuleId = "ruleId"
    }
}

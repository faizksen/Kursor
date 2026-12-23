package dev.faizksen.kursor.sync

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import android.content.Intent
import dev.faizksen.kursor.domain.FiredAlert
import dev.faizksen.kursor.model.AlertDirection
import dev.faizksen.kursor.model.AlertFire
import dev.faizksen.kursor.model.Rate
import java.math.BigDecimal
import java.text.NumberFormat

private const val ChannelId = "rate_alerts"
private const val GroupKey = "dev.faizksen.kursor.ALERTS"
private const val SummaryId = 1
private const val MinimumFractionDigits = 2
private const val MaximumFractionDigits = 5

class AlertNotifier(private val context: Context) {

    fun show(fired: List<FiredAlert>) {
        if (fired.isEmpty() || !allowed()) return

        createChannel()

        val manager = NotificationManagerCompat.from(context)

        fired.forEach { alert ->
            manager.notify(
                notificationId(alert.fire.ruleId),
                notification(fire = alert.fire, switchedOff = alert.switchedOff),
            )
        }

        if (fired.size > 1) manager.notify(SummaryId, summary(fired.size))
    }

    private fun allowed(): Boolean = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
    ) == PackageManager.PERMISSION_GRANTED

    private fun createChannel() {
        val channel = NotificationChannel(
            ChannelId,
            context.getString(R.string.alert_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.alert_channel_description)
        }

        NotificationManagerCompat.from(context).createNotificationChannel(channel)
    }

    private fun notification(fire: AlertFire, switchedOff: Boolean) = NotificationCompat
        .Builder(context, ChannelId)
        .setSmallIcon(android.R.drawable.stat_notify_sync)
        .setContentTitle(
            context.getString(
                when (fire.direction) {
                    AlertDirection.ABOVE -> R.string.alert_above
                    AlertDirection.BELOW -> R.string.alert_below
                },
                fire.pair.base.code,
                fire.pair.quote.code,
                fire.threshold.readable(),
            )
        )
        .setContentText(context.getString(R.string.alert_now, fire.value.readable()))
        .setGroup(GroupKey)
        .setAutoCancel(true)
        .setContentIntent(openApp())
        .apply {
            if (switchedOff) {
                addAction(
                    android.R.drawable.ic_menu_revert,
                    context.getString(R.string.alert_switch_on),
                    switchOn(fire.ruleId),
                )
            }
        }
        .build()

    private fun summary(count: Int) = NotificationCompat.Builder(context, ChannelId)
        .setSmallIcon(android.R.drawable.stat_notify_sync)
        .setContentTitle(context.getString(R.string.alert_group_summary))
        .setContentText(count.toString())
        .setGroup(GroupKey)
        .setGroupSummary(true)
        .setAutoCancel(true)
        .setContentIntent(openApp())
        .build()

    private fun switchOn(ruleId: Long): PendingIntent = PendingIntent.getBroadcast(
        context,
        notificationId(ruleId),
        Intent(context, AlertSwitchOnReceiver::class.java)
            .setPackage(context.packageName)
            .putExtra(AlertSwitchOnReceiver.RuleId, ruleId),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun openApp(): PendingIntent? {
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: return null

        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

internal fun notificationId(ruleId: Long): Int = ruleId.toInt() + SummaryId + 1

private fun Rate.readable(): String = NumberFormat.getNumberInstance().apply {
    minimumFractionDigits = MinimumFractionDigits
    maximumFractionDigits = MaximumFractionDigits
}.format(BigDecimal(toPlainString()))

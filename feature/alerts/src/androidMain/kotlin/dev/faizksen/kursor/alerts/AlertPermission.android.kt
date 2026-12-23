package dev.faizksen.kursor.alerts

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect

@Composable
actual fun rememberNotifyAccess(needed: Boolean, ask: Boolean): NotifyAccess {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(context.notificationsEnabled()) }
    var asked by remember { mutableStateOf(false) }
    var asking by remember { mutableStateOf(false) }

    LifecycleResumeEffect(context) {
        enabled = context.notificationsEnabled()
        onPauseOrDispose { }
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            enabled = granted && context.notificationsEnabled()

            if (!granted && !context.canAskAgain()) asking = true
        },
    )

    LaunchedEffect(ask, enabled) {
        if (!ask || enabled || asked) return@LaunchedEffect

        asked = true

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            asking = true
            return@LaunchedEffect
        }

        launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    return NotifyAccess(
        blocked = needed && !enabled && !context.canAskAgain(),
        asking = asking && !enabled,
        dismissAsk = { asking = false },
        openSettings = {
            asking = false
            context.openNotificationSettings()
        },
    )
}

private fun Context.notificationsEnabled(): Boolean =
    NotificationManagerCompat.from(this).areNotificationsEnabled()

private fun Context.canAskAgain(): Boolean {
    val activity = activity() ?: return false

    return ActivityCompat.shouldShowRequestPermissionRationale(
        activity,
        Manifest.permission.POST_NOTIFICATIONS,
    )
}

private fun Context.openNotificationSettings() {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    startActivity(intent)
}

private fun Context.activity(): Activity? {
    var context: Context? = this

    while (context is ContextWrapper) {
        if (context is Activity) return context

        context = context.baseContext
    }

    return null
}

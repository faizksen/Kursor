package dev.faizksen.kursor.alerts

import androidx.compose.runtime.Composable

@Composable
actual fun rememberNotifyAccess(ask: Boolean): NotifyAccess =
    NotifyAccess(
        asking = false,
        dismissAsk = { },
        openSettings = { },
    )

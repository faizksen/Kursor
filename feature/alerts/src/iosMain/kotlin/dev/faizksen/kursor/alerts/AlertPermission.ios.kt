package dev.faizksen.kursor.alerts

import androidx.compose.runtime.Composable

@Composable
actual fun rememberNotifyAccess(needed: Boolean, ask: Boolean): NotifyAccess =
    NotifyAccess(
        blocked = false,
        asking = false,
        dismissAsk = { },
        openSettings = { },
    )

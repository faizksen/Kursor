package dev.faizksen.kursor.alerts

import androidx.compose.runtime.Composable

data class NotifyAccess(
    val asking: Boolean,
    val dismissAsk: () -> Unit,
    val openSettings: () -> Unit,
)

@Composable
expect fun rememberNotifyAccess(ask: Boolean): NotifyAccess

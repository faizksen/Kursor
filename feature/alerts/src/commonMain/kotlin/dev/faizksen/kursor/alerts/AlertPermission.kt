package dev.faizksen.kursor.alerts

import androidx.compose.runtime.Composable

data class NotifyAccess(
    val blocked: Boolean,
    val asking: Boolean,
    val dismissAsk: () -> Unit,
    val openSettings: () -> Unit,
)

@Composable
expect fun rememberNotifyAccess(needed: Boolean, ask: Boolean): NotifyAccess

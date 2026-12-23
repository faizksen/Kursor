package dev.faizksen.kursor.alerts

import androidx.compose.runtime.Composable

data class NotifyAccess(
    val blocked: Boolean,
    val openSettings: () -> Unit,
)

@Composable
expect fun rememberNotifyAccess(needed: Boolean, ask: Boolean): NotifyAccess

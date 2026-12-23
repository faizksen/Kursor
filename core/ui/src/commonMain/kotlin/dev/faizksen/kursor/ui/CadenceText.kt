package dev.faizksen.kursor.ui

import androidx.compose.runtime.Composable
import dev.faizksen.kursor.model.PublishCadence
import dev.faizksen.kursor.ui.resources.Res
import dev.faizksen.kursor.ui.resources.cadence_daily
import dev.faizksen.kursor.ui.resources.cadence_monthly
import dev.faizksen.kursor.ui.resources.cadence_quarterly
import dev.faizksen.kursor.ui.resources.cadence_unknown
import dev.faizksen.kursor.ui.resources.cadence_weekly
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun cadenceText(cadence: PublishCadence): String = stringResource(cadence.labelRes)

private val PublishCadence.labelRes: StringResource
    get() = when (this) {
        PublishCadence.DAILY -> Res.string.cadence_daily
        PublishCadence.WEEKLY -> Res.string.cadence_weekly
        PublishCadence.MONTHLY -> Res.string.cadence_monthly
        PublishCadence.QUARTERLY -> Res.string.cadence_quarterly
        PublishCadence.UNKNOWN -> Res.string.cadence_unknown
    }

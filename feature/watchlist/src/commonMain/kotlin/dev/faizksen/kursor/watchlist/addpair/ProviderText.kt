package dev.faizksen.kursor.watchlist.addpair

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import dev.faizksen.kursor.model.PublishCadence
import dev.faizksen.kursor.watchlist.resources.Res
import dev.faizksen.kursor.watchlist.resources.add_pair_cadence_daily
import dev.faizksen.kursor.watchlist.resources.add_pair_cadence_monthly
import dev.faizksen.kursor.watchlist.resources.add_pair_cadence_quarterly
import dev.faizksen.kursor.watchlist.resources.add_pair_cadence_unknown
import dev.faizksen.kursor.watchlist.resources.add_pair_cadence_weekly

@Composable
internal fun cadenceText(cadence: PublishCadence): String = stringResource(cadence.labelRes)

private val PublishCadence.labelRes: StringResource
    get() = when (this) {
        PublishCadence.DAILY -> Res.string.add_pair_cadence_daily
        PublishCadence.WEEKLY -> Res.string.add_pair_cadence_weekly
        PublishCadence.MONTHLY -> Res.string.add_pair_cadence_monthly
        PublishCadence.QUARTERLY -> Res.string.add_pair_cadence_quarterly
        PublishCadence.UNKNOWN -> Res.string.add_pair_cadence_unknown
    }

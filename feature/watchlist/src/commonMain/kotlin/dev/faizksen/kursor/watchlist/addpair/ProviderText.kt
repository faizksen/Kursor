package dev.faizksen.kursor.watchlist.addpair

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import dev.faizksen.kursor.model.ProviderMerit
import dev.faizksen.kursor.model.PublishCadence
import dev.faizksen.kursor.watchlist.resources.Res
import dev.faizksen.kursor.watchlist.resources.add_pair_cadence_daily
import dev.faizksen.kursor.watchlist.resources.add_pair_cadence_monthly
import dev.faizksen.kursor.watchlist.resources.add_pair_cadence_quarterly
import dev.faizksen.kursor.watchlist.resources.add_pair_cadence_unknown
import dev.faizksen.kursor.watchlist.resources.add_pair_cadence_weekly
import dev.faizksen.kursor.watchlist.resources.add_pair_cadence_with_merit
import dev.faizksen.kursor.watchlist.resources.add_pair_merit_issuer
import dev.faizksen.kursor.watchlist.resources.add_pair_merit_official

@Composable
internal fun cadenceText(cadence: PublishCadence): String = stringResource(cadence.labelRes)

@Composable
internal fun standingText(cadence: PublishCadence, merit: ProviderMerit?): String {
    val published = cadenceText(cadence)

    if (merit == null) return published

    return stringResource(Res.string.add_pair_cadence_with_merit, published, merit.text())
}

@Composable
private fun ProviderMerit.text(): String = when (this) {
    is ProviderMerit.Issuer -> stringResource(Res.string.add_pair_merit_issuer, code.code)
    ProviderMerit.Official -> stringResource(Res.string.add_pair_merit_official)
}

private val PublishCadence.labelRes: StringResource
    get() = when (this) {
        PublishCadence.DAILY -> Res.string.add_pair_cadence_daily
        PublishCadence.WEEKLY -> Res.string.add_pair_cadence_weekly
        PublishCadence.MONTHLY -> Res.string.add_pair_cadence_monthly
        PublishCadence.QUARTERLY -> Res.string.add_pair_cadence_quarterly
        PublishCadence.UNKNOWN -> Res.string.add_pair_cadence_unknown
    }

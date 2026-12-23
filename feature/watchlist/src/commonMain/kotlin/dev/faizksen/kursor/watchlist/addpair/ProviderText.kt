package dev.faizksen.kursor.watchlist.addpair

import androidx.compose.runtime.Composable
import dev.faizksen.kursor.model.ProviderMerit
import dev.faizksen.kursor.model.PublishCadence
import dev.faizksen.kursor.ui.cadenceText
import dev.faizksen.kursor.watchlist.resources.Res
import dev.faizksen.kursor.watchlist.resources.add_pair_cadence_with_merit
import dev.faizksen.kursor.watchlist.resources.add_pair_merit_issuer
import dev.faizksen.kursor.watchlist.resources.add_pair_merit_official
import org.jetbrains.compose.resources.stringResource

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

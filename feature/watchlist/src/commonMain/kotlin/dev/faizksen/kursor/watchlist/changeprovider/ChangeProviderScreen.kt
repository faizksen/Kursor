package dev.faizksen.kursor.watchlist.changeprovider

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.faizksen.kursor.designsystem.KursorDimens
import dev.faizksen.kursor.designsystem.KursorTheme
import dev.faizksen.kursor.designsystem.components.KursorButton
import dev.faizksen.kursor.designsystem.components.ScreenTopBar
import dev.faizksen.kursor.watchlist.resources.Res
import dev.faizksen.kursor.watchlist.resources.change_provider_confirm
import dev.faizksen.kursor.watchlist.resources.change_provider_current_gone
import dev.faizksen.kursor.watchlist.resources.change_provider_gone
import dev.faizksen.kursor.watchlist.resources.change_provider_subtitle
import dev.faizksen.kursor.watchlist.resources.change_provider_subtitle_named
import dev.faizksen.kursor.watchlist.resources.change_provider_title
import dev.faizksen.kursor.watchlist.addpair.ProviderList
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ChangeProviderScreen(
    onClose: () -> Unit,
    viewModel: ChangeProviderViewModel = koinViewModel(),
) {
    val state by viewModel.screenState.collectAsStateWithLifecycle()

    ChangeProviderEffects(effects = viewModel.effect, onClose = onClose)

    ChangeProviderContent(state = state, onAction = viewModel::obtainAction, onClose = onClose)
}

@Composable
internal fun ChangeProviderContent(
    state: ChangeProviderUiState,
    onAction: (ChangeProviderUiAction) -> Unit,
    onClose: () -> Unit,
) {
    Scaffold(
        containerColor = KursorTheme.colorScheme.background,
        topBar = {
            ScreenTopBar(
                onNavButtonClick = onClose,
                title = stringResource(Res.string.change_provider_title),
            )
        },
        bottomBar = {
            if (state is ChangeProviderUiState.Picking) {
                Surface(color = KursorTheme.colorScheme.surfaceVariant) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(
                                WindowInsets.systemBars
                                    .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
                            )
                            .padding(
                                horizontal = KursorDimens.screenHorizontalPadding,
                                vertical = KursorDimens.cardPaddingVertical,
                            ),
                    ) {
                        KursorButton(
                            text = stringResource(Res.string.change_provider_confirm),
                            onClick = { onAction(ChangeProviderUiAction.ConfirmClicked) },
                            enabled = state.selected != null && state.selected != state.current,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        },
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            when (state) {
                ChangeProviderUiState.Loading -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }

                ChangeProviderUiState.Gone -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = KursorDimens.screenHorizontalPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(Res.string.change_provider_gone),
                        style = KursorTheme.typography.bodyMedium,
                        color = KursorTheme.colorScheme.onSurfaceVariant,
                    )
                }

                is ChangeProviderUiState.Picking -> Column(modifier = Modifier.fillMaxSize()) {
                    val orphaned = state.current?.takeIf { !state.currentIsOffered }

                    Text(
                        text = if (orphaned != null) {
                            stringResource(
                                Res.string.change_provider_subtitle_named,
                                state.pair.base.code,
                                state.pair.quote.code,
                                orphaned.key,
                            )
                        } else {
                            stringResource(
                                Res.string.change_provider_subtitle,
                                state.pair.base.code,
                                state.pair.quote.code,
                            )
                        },
                        style = KursorTheme.typography.titleMedium,
                        modifier = Modifier.padding(
                            start = KursorDimens.screenHorizontalPadding,
                            end = KursorDimens.screenHorizontalPadding,
                            bottom = KursorDimens.sectionSpacing,
                        ),
                    )

                    if (orphaned != null) {
                        Text(
                            text = stringResource(Res.string.change_provider_current_gone),
                            style = KursorTheme.typography.bodyMedium,
                            color = KursorTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(
                                start = KursorDimens.screenHorizontalPadding,
                                end = KursorDimens.screenHorizontalPadding,
                                bottom = KursorDimens.sectionSpacing,
                            ),
                        )
                    }

                    ProviderList(
                        providers = state.providers,
                        selected = state.selected,
                        recommended = state.recommended,
                        everyProviderCount = state.everyProviderCount,
                        showingEveryProvider = state.showingEveryProvider,
                        merits = state.merits,
                        query = state.query,
                        onQueryChanged = { changed ->
                            onAction(ChangeProviderUiAction.QueryChanged(changed))
                        },
                        onPick = { key -> onAction(ChangeProviderUiAction.ProviderPicked(key)) },
                        onShowEvery = {
                            onAction(ChangeProviderUiAction.ShowEveryProviderClicked)
                        },
                    )
                }
            }
        }
    }
}

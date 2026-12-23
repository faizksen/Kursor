package dev.faizksen.kursor.settings.main

import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.faizksen.kursor.designsystem.KursorDimens
import dev.faizksen.kursor.designsystem.KursorRadius
import dev.faizksen.kursor.designsystem.KursorTheme
import dev.faizksen.kursor.designsystem.components.KursorSmallButton
import dev.faizksen.kursor.designsystem.components.RootTopBar
import dev.faizksen.kursor.model.AppSettings
import dev.faizksen.kursor.model.HistoryPeriod
import dev.faizksen.kursor.model.SyncInterval
import dev.faizksen.kursor.model.ThemeChoice
import dev.faizksen.kursor.settings.resources.Res
import dev.faizksen.kursor.settings.resources.settings_base_currency
import dev.faizksen.kursor.settings.resources.settings_days
import dev.faizksen.kursor.settings.resources.settings_base_currency_hint
import dev.faizksen.kursor.settings.resources.settings_forget
import dev.faizksen.kursor.settings.resources.settings_forget_action
import dev.faizksen.kursor.settings.resources.settings_forget_hint
import dev.faizksen.kursor.settings.resources.settings_history_depth
import dev.faizksen.kursor.settings.resources.settings_interval
import dev.faizksen.kursor.settings.resources.settings_interval_hint
import dev.faizksen.kursor.settings.resources.settings_interval_hours
import dev.faizksen.kursor.settings.resources.settings_section_currency
import dev.faizksen.kursor.settings.resources.settings_section_data
import dev.faizksen.kursor.settings.resources.settings_section_sync
import dev.faizksen.kursor.settings.resources.settings_spares_battery
import dev.faizksen.kursor.settings.resources.settings_theme
import dev.faizksen.kursor.settings.resources.settings_title
import dev.faizksen.kursor.settings.resources.settings_theme_dark
import dev.faizksen.kursor.settings.resources.settings_theme_light
import dev.faizksen.kursor.settings.resources.settings_theme_system
import dev.faizksen.kursor.settings.resources.settings_wifi_only
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SettingsScreen(viewModel: SettingsViewModel = koinViewModel()) {
    val state by viewModel.screenState.collectAsStateWithLifecycle()

    SettingsContent(state = state, onAction = viewModel::obtainAction)
}

@Composable
internal fun SettingsContent(
    state: SettingsUiState,
    onAction: (SettingsUiAction) -> Unit,
) {
    val listState = rememberLazyListState()

    Scaffold(
        containerColor = KursorTheme.colorScheme.background,
        topBar = {
            RootTopBar(
                title = stringResource(Res.string.settings_title),
                lifted = listState.canScrollBackward,
            )
        },
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .padding(padding)
                .windowInsetsPadding(
                    androidx.compose.foundation.layout.WindowInsets.safeDrawing
                        .only(WindowInsetsSides.Horizontal)
                ),
            contentPadding = PaddingValues(
                start = KursorDimens.screenHorizontalPadding,
                end = KursorDimens.screenHorizontalPadding,
                bottom = KursorDimens.sectionSpacing,
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item {
                Section(title = stringResource(Res.string.settings_section_currency)) {
                    SettingsRow(
                        title = stringResource(Res.string.settings_base_currency),
                        hint = stringResource(Res.string.settings_base_currency_hint),
                        onClick = {
                            onAction(SettingsUiAction.SheetOpened(SettingsSheet.BASE_CURRENCY))
                        },
                    ) {
                        Value(text = state.settings.baseCurrency.code)
                    }
                }
            }

            item {
                Section(title = stringResource(Res.string.settings_section_sync)) {
                    SettingsRow(
                        title = stringResource(Res.string.settings_interval),
                        hint = stringResource(Res.string.settings_interval_hint),
                    )
                    IntervalChips(
                        chosen = state.settings.syncInterval,
                        onPick = { interval ->
                            onAction(SettingsUiAction.SyncIntervalPicked(interval))
                        },
                    )
                    RowDivider()
                    SettingsRow(title = stringResource(Res.string.settings_wifi_only)) {
                        Switch(
                            checked = state.settings.wifiOnly,
                            onCheckedChange = { only ->
                                onAction(SettingsUiAction.WifiOnlyToggled(only))
                            },
                        )
                    }
                    RowDivider()
                    SettingsRow(title = stringResource(Res.string.settings_spares_battery)) {
                        Switch(
                            checked = state.settings.sparesBattery,
                            onCheckedChange = { spares ->
                                onAction(SettingsUiAction.SparesBatteryToggled(spares))
                            },
                        )
                    }
                }
            }

            item {
                Section(title = stringResource(Res.string.settings_section_data)) {
                    SettingsRow(
                        title = stringResource(Res.string.settings_history_depth),
                        onClick = {
                            onAction(SettingsUiAction.SheetOpened(SettingsSheet.HISTORY_DEPTH))
                        },
                    ) {
                        Value(text = depthText(state.settings.historyDepth))
                    }
                    RowDivider()
                    SettingsRow(
                        title = stringResource(Res.string.settings_theme),
                        onClick = { onAction(SettingsUiAction.SheetOpened(SettingsSheet.THEME)) },
                    ) {
                        Value(text = stringResource(themeLabel(state.settings.theme)))
                    }
                    RowDivider()
                    SettingsRow(
                        title = stringResource(Res.string.settings_forget),
                        hint = stringResource(Res.string.settings_forget_hint),
                    ) {
                        KursorSmallButton(
                            text = stringResource(Res.string.settings_forget_action),
                            onClick = {
                                onAction(SettingsUiAction.SheetOpened(SettingsSheet.FORGET_RATES))
                            },
                            enabled = !state.forgetting,
                            containerColor = KursorTheme.colorScheme.errorContainer,
                            contentColor = KursorTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }

    SettingsSheets(state = state, onAction = onAction)
}

@Composable
private fun Section(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(modifier = Modifier.widthIn(max = SectionMaxWidth).fillMaxWidth()) {
        Text(
            text = title.uppercase(),
            style = KursorTheme.typography.labelSmall,
            color = KursorTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(
                start = SectionTitlePadding,
                top = KursorDimens.sectionHeaderPaddingTop,
                bottom = KursorDimens.sectionHeaderPaddingBottom,
            ),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    color = KursorTheme.colorScheme.surface,
                    shape = RoundedCornerShape(KursorRadius.card),
                )
                .border(
                    width = HairlineWidth,
                    color = KursorTheme.colorScheme.outlineVariant,
                    shape = RoundedCornerShape(KursorRadius.card),
                )
                .padding(horizontal = KursorDimens.cardPaddingHorizontal),
            content = { content() },
        )
    }
}

@Composable
private fun SettingsRow(
    title: String,
    hint: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick == null) Modifier else Modifier.clickable(onClick = onClick))
            .heightIn(min = KursorDimens.settingsRowHeight)
            .padding(vertical = RowPaddingVertical),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RowGap),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = KursorTheme.typography.bodyLarge)
            if (hint != null) {
                Text(
                    text = hint,
                    style = KursorTheme.typography.labelSmall,
                    color = KursorTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        trailing?.invoke()
    }
}

@Composable
private fun Value(text: String) {
    Text(
        text = text,
        style = KursorTheme.typography.titleMedium,
        color = KursorTheme.colorScheme.primary,
        textAlign = TextAlign.End,
    )
}

@Composable
private fun RowDivider() {
    HorizontalDivider(color = KursorTheme.colorScheme.outlineVariant)
}

@Composable
private fun IntervalChips(
    chosen: SyncInterval,
    onPick: (SyncInterval) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = ChipsPaddingBottom),
        horizontalArrangement = Arrangement.spacedBy(ChipGap),
    ) {
        SyncInterval.entries.forEach { interval ->
            val picked = interval == chosen

            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = ChipHeight)
                    .background(
                        color = if (picked) {
                            KursorTheme.colorScheme.primaryContainer
                        } else {
                            KursorTheme.colorScheme.surface
                        },
                        shape = RoundedCornerShape(KursorRadius.periodChip),
                    )
                    .border(
                        width = HairlineWidth,
                        color = if (picked) {
                            KursorTheme.colorScheme.primary
                        } else {
                            KursorTheme.colorScheme.outlineVariant
                        },
                        shape = RoundedCornerShape(KursorRadius.periodChip),
                    )
                    .clickable { onPick(interval) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(Res.string.settings_interval_hours, interval.hours),
                    style = KursorTheme.typography.labelLarge,
                    color = if (picked) {
                        KursorTheme.colorScheme.onPrimaryContainer
                    } else {
                        KursorTheme.colorScheme.onSurface
                    },
                )
            }
        }
    }
}

@Composable
internal fun depthText(depth: HistoryPeriod): String =
    pluralStringResource(Res.plurals.settings_days, depth.days, depth.days)

internal fun themeLabel(theme: ThemeChoice) = when (theme) {
    ThemeChoice.SYSTEM -> Res.string.settings_theme_system
    ThemeChoice.LIGHT -> Res.string.settings_theme_light
    ThemeChoice.DARK -> Res.string.settings_theme_dark
}

private val SectionMaxWidth = 840.dp
private val SectionTitlePadding = 4.dp
private val RowPaddingVertical = 10.dp
private val RowGap = 12.dp
private val ChipGap = 8.dp
private val ChipHeight = 40.dp
private val ChipsPaddingBottom = 12.dp
private val HairlineWidth = 1.dp

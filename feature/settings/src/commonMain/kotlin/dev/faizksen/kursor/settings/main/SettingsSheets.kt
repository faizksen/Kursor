package dev.faizksen.kursor.settings.main

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.faizksen.kursor.designsystem.KursorDimens
import dev.faizksen.kursor.designsystem.KursorRadius
import dev.faizksen.kursor.designsystem.KursorTheme
import dev.faizksen.kursor.model.Currency
import dev.faizksen.kursor.model.HistoryPeriod
import dev.faizksen.kursor.model.ThemeChoice
import dev.faizksen.kursor.settings.resources.Res
import dev.faizksen.kursor.settings.resources.settings_base_currency
import dev.faizksen.kursor.settings.resources.settings_cancel
import dev.faizksen.kursor.settings.resources.settings_forget_action
import dev.faizksen.kursor.settings.resources.settings_forget_explained
import dev.faizksen.kursor.settings.resources.settings_forget_question
import dev.faizksen.kursor.settings.resources.settings_history_depth
import dev.faizksen.kursor.settings.resources.settings_nothing_found
import dev.faizksen.kursor.settings.resources.settings_theme
import dev.faizksen.kursor.ui.SearchField
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsSheets(
    state: SettingsUiState,
    onAction: (SettingsUiAction) -> Unit,
) {
    val sheet = state.sheet ?: return

    if (sheet == SettingsSheet.FORGET_RATES) {
        ForgetDialog(onAction = onAction)
        return
    }

    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )

    ModalBottomSheet(
        onDismissRequest = { onAction(SettingsUiAction.SheetDismissed) },
        modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars),
        sheetState = sheetState,
        containerColor = KursorTheme.colorScheme.surface,
        shape = RoundedCornerShape(
            topStart = KursorRadius.bottomSheetTop,
            topEnd = KursorRadius.bottomSheetTop,
        ),
    ) {
        when (sheet) {
            SettingsSheet.BASE_CURRENCY -> CurrencySheet(state = state, onAction = onAction)
            SettingsSheet.HISTORY_DEPTH -> DepthSheet(state = state, onAction = onAction)
            SettingsSheet.THEME -> ThemeSheet(state = state, onAction = onAction)
            SettingsSheet.FORGET_RATES -> Unit
        }
    }
}

@Composable
private fun CurrencySheet(
    state: SettingsUiState,
    onAction: (SettingsUiAction) -> Unit,
) {
    val shown = state.currencies.matching(state.query)

    Column(modifier = Modifier.fillMaxWidth()) {
        SheetTitle(text = stringResource(Res.string.settings_base_currency))
        SearchField(
            query = state.query,
            onQueryChanged = { query -> onAction(SettingsUiAction.QueryChanged(query)) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = KursorDimens.bottomSheetPaddingHorizontal),
        )
        if (shown.isEmpty()) {
            Text(
                text = stringResource(Res.string.settings_nothing_found),
                style = KursorTheme.typography.bodyMedium,
                color = KursorTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(
                    horizontal = KursorDimens.bottomSheetPaddingHorizontal,
                    vertical = KursorDimens.sectionSpacing,
                ),
            )
            return@Column
        }
        LazyColumn(
            contentPadding = PaddingValues(
                top = KursorDimens.listItemSpacing,
                bottom = KursorDimens.bottomSheetPaddingVertical,
            ),
        ) {
            items(shown, key = { currency -> currency.code.code }) { currency ->
                ChoiceRow(
                    title = currency.code.code,
                    hint = currency.name,
                    picked = currency.code == state.settings.baseCurrency,
                    onClick = {
                        onAction(SettingsUiAction.BaseCurrencyPicked(currency.code))
                    },
                )
            }
        }
    }
}

@Composable
private fun DepthSheet(
    state: SettingsUiState,
    onAction: (SettingsUiAction) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(bottom = KursorDimens.bottomSheetPaddingVertical),
    ) {
        SheetTitle(text = stringResource(Res.string.settings_history_depth))
        HistoryPeriod.entries.forEach { depth ->
            ChoiceRow(
                title = depthText(depth),
                picked = depth == state.settings.historyDepth,
                onClick = { onAction(SettingsUiAction.HistoryDepthPicked(depth)) },
            )
        }
    }
}

@Composable
private fun ThemeSheet(
    state: SettingsUiState,
    onAction: (SettingsUiAction) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(bottom = KursorDimens.bottomSheetPaddingVertical),
    ) {
        SheetTitle(text = stringResource(Res.string.settings_theme))
        ThemeChoice.entries.forEach { theme ->
            ChoiceRow(
                title = stringResource(themeLabel(theme)),
                picked = theme == state.settings.theme,
                onClick = { onAction(SettingsUiAction.ThemePicked(theme)) },
            )
        }
    }
}

@Composable
private fun ForgetDialog(onAction: (SettingsUiAction) -> Unit) {
    AlertDialog(
        onDismissRequest = { onAction(SettingsUiAction.SheetDismissed) },
        title = { Text(text = stringResource(Res.string.settings_forget_question)) },
        text = { Text(text = stringResource(Res.string.settings_forget_explained)) },
        confirmButton = {
            TextButton(onClick = { onAction(SettingsUiAction.ForgetConfirmed) }) {
                Text(
                    text = stringResource(Res.string.settings_forget_action),
                    color = KursorTheme.colorScheme.error,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = { onAction(SettingsUiAction.SheetDismissed) }) {
                Text(text = stringResource(Res.string.settings_cancel))
            }
        },
    )
}

@Composable
private fun SheetTitle(text: String) {
    Text(
        text = text,
        style = KursorTheme.typography.titleLarge,
        modifier = Modifier.padding(
            start = KursorDimens.bottomSheetPaddingHorizontal,
            end = KursorDimens.bottomSheetPaddingHorizontal,
            bottom = KursorDimens.listItemSpacing,
        ),
    )
}

@Composable
private fun ChoiceRow(
    title: String,
    picked: Boolean,
    onClick: () -> Unit,
    hint: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = KursorDimens.settingsRowHeight)
            .padding(horizontal = KursorDimens.bottomSheetPaddingHorizontal),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ChoiceGap),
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
        if (picked) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = KursorTheme.colorScheme.primary,
            )
        }
    }
}

private fun List<Currency>.matching(query: String): List<Currency> {
    val trimmed = query.trim()

    if (trimmed.isEmpty()) return this

    return filter { currency ->
        currency.code.code.contains(trimmed, ignoreCase = true) ||
            currency.name.contains(trimmed, ignoreCase = true)
    }
}

private val ChoiceGap = 12.dp

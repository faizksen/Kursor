package dev.faizksen.kursor.converter

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.SheetValue
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.WindowAdaptiveInfo
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import dev.faizksen.kursor.converter.resources.Res
import dev.faizksen.kursor.converter.resources.converter_currency_sheet_given
import dev.faizksen.kursor.converter.resources.converter_currency_sheet_taken
import dev.faizksen.kursor.converter.resources.converter_issuer_collapse
import dev.faizksen.kursor.converter.resources.converter_issuer_none
import dev.faizksen.kursor.converter.resources.converter_issuer_recommended
import dev.faizksen.kursor.converter.resources.converter_issuer_sheet_note
import dev.faizksen.kursor.converter.resources.converter_issuer_sheet_title
import dev.faizksen.kursor.converter.resources.converter_issuer_sheet_title_all
import dev.faizksen.kursor.converter.resources.converter_issuer_show_all
import dev.faizksen.kursor.converter.resources.converter_nothing_found
import dev.faizksen.kursor.designsystem.KursorDimens
import dev.faizksen.kursor.designsystem.KursorRadius
import dev.faizksen.kursor.designsystem.KursorTheme
import dev.faizksen.kursor.model.Currency
import dev.faizksen.kursor.model.CurrencyCode
import dev.faizksen.kursor.model.Provider
import androidx.compose.ui.unit.dp
import dev.faizksen.kursor.ui.SearchField
import dev.faizksen.kursor.ui.isShortOnHeight
import dev.faizksen.kursor.ui.matching
import dev.faizksen.kursor.ui.rememberCurrencyNamer
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3AdaptiveApi::class)
@Composable
internal fun ConverterSheets(
    state: ConverterUiState,
    onAction: (ConverterUiAction) -> Unit,
    windowAdaptiveInfo: WindowAdaptiveInfo = currentWindowAdaptiveInfoV2(),
) {
    val converting = state as? ConverterUiState.Converting ?: return
    val sheet = converting.sheet ?: return
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )

    ModalBottomSheet(
        onDismissRequest = { onAction(ConverterUiAction.SheetDismissed) },
        modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars),
        sheetState = sheetState,
        containerColor = KursorTheme.colorScheme.surface,
        shape = RoundedCornerShape(
            topStart = KursorRadius.bottomSheetTop,
            topEnd = KursorRadius.bottomSheetTop,
        ),
    ) {
        when (sheet) {
            ConverterSheet.Issuer -> IssuerSheet(
                state = converting,
                onAction = onAction,
                searchBeside = windowAdaptiveInfo.isShortOnHeight(),
            )

            is ConverterSheet.Currencies -> CurrencySheet(
                state = converting,
                field = sheet.field,
                onAction = onAction,
                searchBeside = windowAdaptiveInfo.isShortOnHeight(),
            )
        }
    }
}

@Composable
private fun IssuerSheet(
    state: ConverterUiState.Converting,
    onAction: (ConverterUiAction) -> Unit,
    searchBeside: Boolean,
) {
    val matches = remember(state.issuers, state.issuerQuery) {
        state.issuers.matching(state.issuerQuery)
    }

    SheetScaffold(
        title = if (state.showingEveryIssuer) {
            stringResource(Res.string.converter_issuer_sheet_title_all, state.everyIssuerCount)
        } else {
            stringResource(Res.string.converter_issuer_sheet_title)
        },
        note = stringResource(
            Res.string.converter_issuer_sheet_note,
            state.given.code,
            state.taken.code,
        ),
        query = state.issuerQuery.takeIf { state.showingEveryIssuer },
        onQueryChanged = { query -> onAction(ConverterUiAction.IssuerQueryChanged(query)) },
        searchBeside = searchBeside,
    ) {
        if (state.issuers.isEmpty()) {
            item { SheetNote(text = stringResource(Res.string.converter_issuer_none)) }
            return@SheetScaffold
        }

        if (matches.isEmpty()) {
            item {
                SheetNote(
                    text = stringResource(
                        Res.string.converter_nothing_found,
                        state.issuerQuery.trim(),
                    ),
                )
            }
            return@SheetScaffold
        }

        items(items = matches, key = { provider -> provider.key.key }) { provider ->
            if (provider != matches.first()) {
                HorizontalDivider(
                    color = KursorTheme.colorScheme.outlineVariant,
                    modifier = Modifier.sheetSides(),
                )
            }
            IssuerRow(
                provider = provider,
                recommended = provider.key == state.recommended,
                selected = provider.key == state.chosen,
                onClick = { onAction(ConverterUiAction.IssuerPicked(provider.key)) },
            )
        }

        if (!state.showingEveryIssuer && matches.size < state.everyIssuerCount) {
            item {
                SheetLink(
                    text = stringResource(
                        Res.string.converter_issuer_show_all,
                        state.everyIssuerCount,
                    ),
                    onClick = { onAction(ConverterUiAction.ShowEveryIssuerClicked) },
                )
            }
        }

        if (state.showingEveryIssuer) {
            item {
                SheetLink(
                    text = stringResource(Res.string.converter_issuer_collapse),
                    onClick = { onAction(ConverterUiAction.ChangeIssuerClicked) },
                )
            }
        }
    }
}

@Composable
private fun CurrencySheet(
    state: ConverterUiState.Converting,
    field: ConverterField,
    onAction: (ConverterUiAction) -> Unit,
    searchBeside: Boolean,
) {
    val nameOf = rememberCurrencyNamer()
    val excluded = when (field) {
        ConverterField.GIVEN -> state.taken
        ConverterField.TAKEN -> state.given
    }
    val matches = remember(state.currencies, state.currencyQuery, excluded) {
        state.currencies.matching(
            query = state.currencyQuery,
            excluding = excluded,
            nameOf = nameOf,
        )
    }
    val picked = when (field) {
        ConverterField.GIVEN -> state.given
        ConverterField.TAKEN -> state.taken
    }

    SheetScaffold(
        title = when (field) {
            ConverterField.GIVEN -> stringResource(Res.string.converter_currency_sheet_given)
            ConverterField.TAKEN -> stringResource(Res.string.converter_currency_sheet_taken)
        },
        note = null,
        query = state.currencyQuery,
        onQueryChanged = { query -> onAction(ConverterUiAction.CurrencyQueryChanged(query)) },
        searchBeside = searchBeside,
    ) {
        if (matches.isEmpty()) {
            item {
                SheetNote(
                    text = stringResource(
                        Res.string.converter_nothing_found,
                        state.currencyQuery.trim(),
                    ),
                )
            }
            return@SheetScaffold
        }

        items(items = matches, key = { currency -> currency.code.code }) { currency ->
            if (currency != matches.first()) {
                HorizontalDivider(
                    color = KursorTheme.colorScheme.outlineVariant,
                    modifier = Modifier.sheetSides(),
                )
            }
            CurrencyRow(
                currency = currency,
                name = nameOf(currency),
                selected = currency.code == picked,
                onClick = { onAction(ConverterUiAction.CurrencyPicked(currency.code)) },
            )
        }
    }
}

@Composable
private fun SheetScaffold(
    title: String,
    note: String?,
    query: String?,
    onQueryChanged: (String) -> Unit,
    searchBeside: Boolean,
    rows: LazyListScope.() -> Unit,
) {
    val listState = rememberLazyListState()
    val scrolled by remember { derivedStateOf { listState.canScrollBackward } }
    val beside = searchBeside && query != null

    LazyColumn(state = listState) {
        if (!beside) {
            item { Heading(title = title, note = note) }
        }

        if (query != null) {
            stickyHeader {
                PinnedTop(scrolled = scrolled) {
                    if (beside) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(
                                KursorDimens.metaRowSpacing,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = title,
                                style = KursorTheme.typography.titleLarge,
                                color = KursorTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            SearchField(
                                query = query,
                                onQueryChanged = onQueryChanged,
                                modifier = Modifier.width(SearchFieldWidth),
                            )
                        }
                    } else {
                        SearchField(
                            query = query,
                            onQueryChanged = onQueryChanged,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        if (beside && note != null) {
            item {
                Text(
                    text = note,
                    style = KursorTheme.typography.bodyMedium,
                    color = KursorTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .sheetSides()
                        .padding(bottom = KursorDimens.listItemSpacing),
                )
            }
        }

        rows()

        item {
            Spacer(modifier = Modifier.height(KursorDimens.bottomSheetPaddingVertical))
        }
    }
}

@Composable
private fun PinnedTop(scrolled: Boolean, content: @Composable () -> Unit) {
    Surface(color = KursorTheme.colorScheme.surface) {
        Column(modifier = Modifier.padding(bottom = KursorDimens.listItemSpacing)) {
            Box(modifier = Modifier.sheetSides()) { content() }
            HorizontalDivider(
                color = if (scrolled) {
                    KursorTheme.colorScheme.outlineVariant
                } else {
                    Color.Transparent
                },
                modifier = Modifier.padding(top = KursorDimens.listItemSpacing),
            )
        }
    }
}

@Composable
private fun Heading(title: String, note: String?) {
    Column(
        verticalArrangement = Arrangement.spacedBy(KursorDimens.listItemSpacing),
        modifier = Modifier
            .sheetSides()
            .padding(bottom = KursorDimens.listItemSpacing),
    ) {
        Text(
            text = title,
            style = KursorTheme.typography.titleLarge,
            color = KursorTheme.colorScheme.onSurface,
        )
        if (note != null) {
            Text(
                text = note,
                style = KursorTheme.typography.bodyMedium,
                color = KursorTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun IssuerRow(
    provider: Provider,
    recommended: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
) {
    SheetRow(
        title = provider.key.key,
        badge = if (recommended) stringResource(Res.string.converter_issuer_recommended) else null,
        subtitle = provider.name,
        selected = selected,
        onClick = onClick,
    )
}

@Composable
private fun CurrencyRow(
    currency: Currency,
    name: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    SheetRow(
        title = currency.code.code,
        badge = null,
        subtitle = name,
        selected = selected,
        onClick = onClick,
    )
}

@Composable
private fun SheetRow(
    title: String,
    badge: String?,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KursorDimens.metaRowSpacing),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .sheetSides()
            .padding(vertical = KursorDimens.sheetRowPaddingVertical),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(KursorDimens.extremeCardSpacing),
            modifier = Modifier.weight(1f),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(KursorDimens.listItemSpacing),
            ) {
                Text(
                    text = title,
                    style = KursorTheme.typography.titleMedium,
                    color = KursorTheme.colorScheme.onSurface,
                )
                if (badge != null) {
                    Text(
                        text = badge,
                        style = KursorTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = KursorTheme.colorScheme.primary,
                    )
                }
            }
            Text(
                text = subtitle,
                style = KursorTheme.typography.bodyMedium,
                color = KursorTheme.colorScheme.onSurfaceVariant,
            )
        }
        Radio(selected = selected)
    }
}

@Composable
private fun Radio(selected: Boolean) {
    Surface(
        color = Color.Transparent,
        shape = RoundedCornerShape(KursorDimens.radioSize / 2),
        border = BorderStroke(
            width = KursorDimens.fieldBorderWidth,
            color = if (selected) {
                KursorTheme.colorScheme.primary
            } else {
                KursorTheme.colorScheme.outline
            },
        ),
        modifier = Modifier.size(KursorDimens.radioSize),
    ) {
        if (selected) {
            Box(contentAlignment = Alignment.Center) {
                Surface(
                    color = KursorTheme.colorScheme.primary,
                    shape = RoundedCornerShape(KursorDimens.radioDotSize / 2),
                    modifier = Modifier.size(KursorDimens.radioDotSize),
                ) {}
            }
        }
    }
}

@Composable
private fun SheetNote(text: String) {
    Text(
        text = text,
        style = KursorTheme.typography.bodyMedium,
        color = KursorTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .sheetSides()
            .padding(vertical = KursorDimens.bottomSheetPaddingVertical),
    )
}

@Composable
private fun SheetLink(text: String, onClick: () -> Unit) {
    Text(
        text = text,
        style = KursorTheme.typography.bodyMedium,
        color = KursorTheme.colorScheme.primary,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .sheetSides()
            .padding(vertical = KursorDimens.sheetRowPaddingVertical),
    )
}

private val SearchFieldWidth = 280.dp

private fun Modifier.sheetSides(): Modifier =
    padding(horizontal = KursorDimens.bottomSheetPaddingHorizontal)

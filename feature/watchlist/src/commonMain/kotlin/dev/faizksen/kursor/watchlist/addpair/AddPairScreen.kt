package dev.faizksen.kursor.watchlist.addpair

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.WindowAdaptiveInfo
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.core.layout.WindowSizeClass
import dev.faizksen.kursor.designsystem.KursorDimens
import dev.faizksen.kursor.designsystem.KursorRadius
import dev.faizksen.kursor.designsystem.KursorTheme
import dev.faizksen.kursor.designsystem.components.KursorButton
import dev.faizksen.kursor.designsystem.components.KursorSmallButton
import dev.faizksen.kursor.model.Currency
import dev.faizksen.kursor.model.CurrencyCode
import dev.faizksen.kursor.watchlist.resources.Res
import dev.faizksen.kursor.watchlist.resources.add_pair_close
import dev.faizksen.kursor.watchlist.resources.add_pair_confirm
import dev.faizksen.kursor.watchlist.resources.add_pair_currencies_header
import dev.faizksen.kursor.watchlist.resources.add_pair_matches
import dev.faizksen.kursor.watchlist.resources.add_pair_nothing_found
import dev.faizksen.kursor.watchlist.resources.add_pair_providers_header
import dev.faizksen.kursor.watchlist.resources.add_pair_quote_header
import dev.faizksen.kursor.watchlist.resources.add_pair_search_hint
import dev.faizksen.kursor.watchlist.resources.add_pair_search_note
import dev.faizksen.kursor.watchlist.resources.add_pair_step_base
import dev.faizksen.kursor.watchlist.resources.add_pair_step_change
import dev.faizksen.kursor.watchlist.resources.add_pair_step_current
import dev.faizksen.kursor.watchlist.resources.add_pair_step_numbered
import dev.faizksen.kursor.watchlist.resources.add_pair_step_provider
import dev.faizksen.kursor.watchlist.resources.add_pair_step_quote
import dev.faizksen.kursor.watchlist.resources.add_pair_title
import dev.faizksen.kursor.watchlist.resources.add_pair_too_old
import dev.faizksen.kursor.watchlist.rememberScrollingUp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private const val HeaderItems = 1
private val CrumbTapHeight = 48.dp
private val CrumbHeight = 40.dp
private val CrumbSpacing = 6.dp
private val CrumbContentSpacing = 6.dp
private val CrumbPaddingStart = 10.dp
private val CrumbPaddingHorizontal = 12.dp
private val CrumbPaddingPlain = 4.dp
private val CrumbCheckSize = 14.dp
private val CrumbRowPaddingBottom = 8.dp
private const val CrumbNumberAlpha = 0.8f
private val ChevronSize = 14.dp
private val PickedMarkSize = 22.dp
private val PickedMarkCheckSize = 14.dp
private val PickedBorderWidth = 1.5.dp
private val RowTitleSpacing = 2.dp
private val CardBorderWidth = 1.dp
private val NotePaddingTop = 6.dp
private val NoteInset = 4.dp
private val NothingFoundPaddingVertical = 40.dp
private val SectionLetterSpacing = 1.sp
private val CurrencyColumnMinWidth = 320.dp
private val ContentMaxWidth = 840.dp
private val BarSearchFieldMinWidth = 240.dp
private val BarSearchFieldMaxWidth = 480.dp

@OptIn(ExperimentalMaterial3AdaptiveApi::class, ExperimentalComposeUiApi::class)
@Composable
fun AddPairScreen(
    onDismiss: () -> Unit,
    onAdded: () -> Unit,
    viewModel: AddPairViewModel = koinViewModel(),
    windowAdaptiveInfo: WindowAdaptiveInfo = currentWindowAdaptiveInfoV2(),
) {
    val state by viewModel.screenState.collectAsStateWithLifecycle()
    val picking = state as? AddPairUiState.Picking

    AddPairEffects(effects = viewModel.effect, onDismiss = onDismiss, onAdded = onAdded)

    BackHandler(enabled = picking != null && picking.step != AddPairStep.BASE) {
        viewModel.obtainAction(AddPairUiAction.BackClicked)
    }

    AddPairContent(
        state = state,
        onAction = viewModel::obtainAction,
        shortOnHeight = windowAdaptiveInfo.isShortOnHeight(),
    )
}

@Composable
internal fun AddPairContent(
    state: AddPairUiState,
    onAction: (AddPairUiAction) -> Unit,
    shortOnHeight: Boolean,
) {
    val title = stringResource(Res.string.add_pair_title)

    Scaffold(
        modifier = Modifier.semantics { paneTitle = title },
        containerColor = KursorTheme.colorScheme.background,
        topBar = {
            AddPairTopBar(
                state = state,
                onAction = onAction,
                title = title,
                inBar = shortOnHeight,
            )
        },
        bottomBar = {
            if (!shortOnHeight && state is AddPairUiState.Picking) {
                AddPairBottomBar(state = state, onAction = onAction)
            }
        },
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            when (state) {
                AddPairUiState.Loading -> Loading()
                AddPairUiState.CatalogueTooOld -> CatalogueTooOld()
                is AddPairUiState.Picking -> Picking(
                    state = state,
                    onAction = onAction,
                    inBar = shortOnHeight,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddPairTopBar(
    state: AddPairUiState,
    onAction: (AddPairUiAction) -> Unit,
    title: String,
    inBar: Boolean,
) {
    val picking = state as? AddPairUiState.Picking

    TopAppBar(
        navigationIcon = {
            IconButton(onClick = { onAction(AddPairUiAction.CloseClicked) }) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(Res.string.add_pair_close),
                )
            }
        },
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(KursorDimens.cardContentSpacing),
            ) {
                if (inBar && picking != null) {
                    StepCrumbs(
                        state = picking,
                        onAction = onAction,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                } else {
                    Text(
                        text = title,
                        style = KursorTheme.typography.titleLarge,
                        modifier = Modifier.semantics { heading() },
                    )
                }
                if (inBar && picking?.step?.picksCurrency == true) {
                    SearchField(
                        query = picking.query,
                        onAction = onAction,
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(min = BarSearchFieldMinWidth, max = BarSearchFieldMaxWidth),
                    )
                }
            }
        },
        actions = {
            if (inBar && picking?.step == AddPairStep.PROVIDER) {
                KursorSmallButton(
                    text = stringResource(
                        Res.string.add_pair_confirm,
                        picking.base?.code.orEmpty(),
                        picking.quote?.code.orEmpty(),
                    ),
                    onClick = { onAction(AddPairUiAction.ConfirmClicked) },
                    enabled = picking.provider != null,
                    modifier = Modifier.padding(end = KursorDimens.screenHorizontalPadding),
                )
            }
        },
    )
}

@Composable
private fun StepCrumbs(
    state: AddPairUiState.Picking,
    onAction: (AddPairUiAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CrumbSpacing),
        modifier = modifier
            .selectableGroup()
            .horizontalScroll(rememberScrollState()),
    ) {
        AddPairStep.entries.forEach { entry ->
            if (entry.number > 1) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = KursorTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(ChevronSize),
                )
            }

            val name = stringResource(entry.labelRes)
            val picked = state.valueFor(entry)

            when {
                entry == state.step -> CurrentCrumb(
                    number = entry.number,
                    label = picked ?: name,
                    description = picked?.let {
                        stringResource(Res.string.add_pair_step_current, entry.number, name, it)
                    },
                )

                picked != null && state.canJumpTo(entry) -> DoneCrumb(
                    value = picked,
                    description = stringResource(
                        Res.string.add_pair_step_change,
                        entry.number,
                        name,
                        picked,
                    ),
                    onClick = { onAction(AddPairUiAction.StepClicked(entry)) },
                )

                else -> FutureCrumb(
                    text = stringResource(Res.string.add_pair_step_numbered, entry.number, name),
                )
            }
        }
    }
}

@Composable
private fun CurrentCrumb(number: Int, label: String, description: String?) {
    CrumbSlot(
        modifier = Modifier.semantics(mergeDescendants = true) {
            selected = true
            if (description != null) contentDescription = description
        },
    ) {
        Surface(
            color = KursorTheme.colorScheme.primary,
            contentColor = KursorTheme.colorScheme.onPrimary,
            shape = RoundedCornerShape(KursorRadius.smallButton),
            modifier = Modifier.height(CrumbHeight),
        ) {
            CrumbRow(paddingStart = CrumbPaddingHorizontal) {
                Text(
                    text = number.toString(),
                    style = KursorTheme.typography.labelSmall,
                    color = LocalContentColor.current.copy(alpha = CrumbNumberAlpha),
                )
                CrumbLabel(text = label)
            }
        }
    }
}

@Composable
private fun DoneCrumb(value: String, description: String, onClick: () -> Unit) {
    CrumbSlot(
        modifier = Modifier
            .clip(RoundedCornerShape(KursorRadius.smallButton))
            .selectable(selected = false, role = Role.Tab, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = description },
    ) {
        Surface(
            color = KursorTheme.colorScheme.primaryContainer,
            contentColor = KursorTheme.colorScheme.onPrimaryContainer,
            shape = RoundedCornerShape(KursorRadius.smallButton),
            border = BorderStroke(CardBorderWidth, KursorTheme.colorScheme.primary),
            modifier = Modifier.height(CrumbHeight),
        ) {
            CrumbRow(paddingStart = CrumbPaddingStart) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    modifier = Modifier.size(CrumbCheckSize),
                )
                CrumbLabel(text = value)
            }
        }
    }
}

@Composable
private fun FutureCrumb(text: String) {
    CrumbSlot {
        Text(
            text = text,
            style = KursorTheme.typography.labelLarge,
            color = KursorTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = CrumbPaddingPlain),
        )
    }
}

@Composable
private fun CrumbSlot(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.height(CrumbTapHeight),
    ) {
        content()
    }
}

@Composable
private fun CrumbRow(paddingStart: Dp, content: @Composable RowScope.() -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CrumbContentSpacing),
        modifier = Modifier.padding(start = paddingStart, end = CrumbPaddingHorizontal),
        content = content,
    )
}

@Composable
private fun CrumbLabel(text: String) {
    Text(
        text = text,
        style = KursorTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
private fun Loading() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
private fun CatalogueTooOld() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = KursorDimens.screenHorizontalPadding),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = KursorTheme.colors.staleContainer,
            shape = RoundedCornerShape(KursorRadius.cardCompact),
        ) {
            Text(
                text = stringResource(Res.string.add_pair_too_old),
                style = KursorTheme.typography.bodyMedium,
                color = KursorTheme.colors.stale,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(
                    horizontal = KursorDimens.cardCompactPaddingHorizontal,
                    vertical = KursorDimens.cardCompactPaddingVertical,
                ),
            )
        }
    }
}

@Composable
private fun Picking(
    state: AddPairUiState.Picking,
    onAction: (AddPairUiAction) -> Unit,
    inBar: Boolean,
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(modifier = Modifier.widthIn(max = ContentMaxWidth)) {
            if (!inBar) {
                StepCrumbs(
                    state = state,
                    onAction = onAction,
                    modifier = Modifier.padding(
                        start = KursorDimens.screenHorizontalPadding,
                        end = KursorDimens.screenHorizontalPadding,
                        bottom = CrumbRowPaddingBottom,
                    ),
                )
            }

            when (state.step) {
                AddPairStep.BASE, AddPairStep.QUOTE -> CurrencyPicker(
                    state = state,
                    onAction = onAction,
                    searchInBar = inBar,
                )
                AddPairStep.PROVIDER -> {
                    ProviderList(
                        providers = state.providers,
                        selected = state.provider,
                        everyProviderCount = state.everyProviderCount,
                        showingEveryProvider = state.showingEveryProvider,
                        onPick = { key -> onAction(AddPairUiAction.ProviderPicked(key)) },
                        onShowEvery = { onAction(AddPairUiAction.ShowEveryProviderClicked) },
                        header = {
                            SectionHeader(
                                text = stringResource(Res.string.add_pair_providers_header),
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchField(
    query: String,
    onAction: (AddPairUiAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = query,
        onValueChange = { changed -> onAction(AddPairUiAction.QueryChanged(changed)) },
        singleLine = true,
        shape = RoundedCornerShape(KursorRadius.card),
        placeholder = { Text(text = stringResource(Res.string.add_pair_search_hint)) },
        leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null) },
        modifier = modifier,
    )
}

@Composable
private fun CurrencyPicker(
    state: AddPairUiState.Picking,
    onAction: (AddPairUiAction) -> Unit,
    searchInBar: Boolean,
) {
    val nameOf = rememberCurrencyNamer()
    val matches = remember(state.currencies, state.query, state.base, state.step, nameOf) {
        state.currencies.matching(
            query = state.query,
            excluding = state.base.takeIf { state.step == AddPairStep.QUOTE },
            nameOf = nameOf,
        )
    }

    val pickedGap = with(LocalDensity.current) { KursorDimens.listItemSpacing.roundToPx() }
    val gridState = rememberSaveable(state.step, saver = LazyGridState.Saver) {
        val picked = matches.indexOfPicked(state)

        LazyGridState(
            firstVisibleItemIndex = picked,
            firstVisibleItemScrollOffset = if (picked > 0) -pickedGap else 0,
        )
    }

    if (!searchInBar) {
        AnimatedVisibility(visible = rememberScrollingUp(gridState)) {
            SearchField(
                query = state.query,
                onAction = onAction,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = KursorDimens.screenHorizontalPadding),
            )
        }
    }

    if (matches.isEmpty()) {
        NothingFound(query = state.query.trim())
        return
    }

    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Adaptive(minSize = CurrencyColumnMinWidth),
        contentPadding = PaddingValues(
            start = KursorDimens.screenHorizontalPadding,
            end = KursorDimens.screenHorizontalPadding,
            bottom = KursorDimens.sectionSpacing,
        ),
        verticalArrangement = Arrangement.spacedBy(KursorDimens.listItemSpacing),
        horizontalArrangement = Arrangement.spacedBy(KursorDimens.listItemSpacing),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            SectionHeader(text = currencyHeaderText(state, matches.size))
        }

        items(items = matches, key = { currency -> currency.code.code }) { currency ->
            val picked = state.isPicked(currency.code)

            RowCard(
                picked = picked,
                onClick = { onAction(AddPairUiAction.CurrencyPicked(currency.code)) },
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = currency.code.code,
                        style = KursorTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = nameOf(currency),
                        style = KursorTheme.typography.labelMedium,
                        color = KursorTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = RowTitleSpacing),
                    )
                }
                if (picked) {
                    PickedMark()
                }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Note(text = stringResource(Res.string.add_pair_search_note))
        }
    }
}

@Composable
private fun currencyHeaderText(state: AddPairUiState.Picking, matches: Int): String {
    val base = state.base

    return when {
        state.query.isNotBlank() -> stringResource(Res.string.add_pair_matches, matches)
        state.step == AddPairStep.QUOTE && base != null ->
            stringResource(Res.string.add_pair_quote_header, base.code)
        else -> stringResource(Res.string.add_pair_currencies_header)
    }
}

@Composable
private fun PickedMark() {
    Surface(
        color = KursorTheme.colorScheme.primary,
        contentColor = KursorTheme.colorScheme.onPrimary,
        shape = RoundedCornerShape(PickedMarkSize / 2),
        modifier = Modifier.size(PickedMarkSize),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                modifier = Modifier.size(PickedMarkCheckSize),
            )
        }
    }
}

@Composable
private fun RowCard(
    picked: Boolean,
    onClick: () -> Unit,
    content: @Composable RowScope.() -> Unit,
) {
    Surface(
        color = KursorTheme.colorScheme.surface,
        shape = RoundedCornerShape(KursorRadius.card),
        border = BorderStroke(
            width = if (picked) PickedBorderWidth else CardBorderWidth,
            color = if (picked) {
                KursorTheme.colorScheme.primary
            } else {
                KursorTheme.colorScheme.outlineVariant
            },
        ),
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = picked, role = Role.RadioButton, onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(KursorDimens.cardContentSpacing),
            modifier = Modifier.padding(
                horizontal = KursorDimens.cardPaddingHorizontal,
                vertical = KursorDimens.cardPaddingVertical,
            ),
            content = content,
        )
    }
}

@Composable
private fun NothingFound(query: String) {
    Text(
        text = stringResource(Res.string.add_pair_nothing_found, query),
        style = KursorTheme.typography.titleMedium,
        color = KursorTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = KursorDimens.screenHorizontalPadding,
                vertical = NothingFoundPaddingVertical,
            ),
    )
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text.uppercase(),
        style = KursorTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = SectionLetterSpacing,
        color = KursorTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(
            start = KursorDimens.screenHorizontalPadding + NoteInset,
            end = KursorDimens.screenHorizontalPadding,
            top = KursorDimens.sectionHeaderPaddingTop,
            bottom = KursorDimens.sectionHeaderPaddingBottom,
        ),
    )
}

@Composable
internal fun Note(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = KursorTheme.colorScheme.onSurfaceVariant,
) {
    Text(
        text = text,
        style = KursorTheme.typography.labelLarge,
        color = color,
        modifier = modifier.padding(
            start = KursorDimens.screenHorizontalPadding + NoteInset,
            end = KursorDimens.screenHorizontalPadding,
            top = NotePaddingTop,
        ),
    )
}

@Composable
private fun AddPairBottomBar(
    state: AddPairUiState.Picking,
    onAction: (AddPairUiAction) -> Unit,
) {
    if (state.step != AddPairStep.PROVIDER) return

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
                text = stringResource(
                    Res.string.add_pair_confirm,
                    state.base?.code.orEmpty(),
                    state.quote?.code.orEmpty(),
                ),
                onClick = { onAction(AddPairUiAction.ConfirmClicked) },
                enabled = state.provider != null,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
internal fun WindowAdaptiveInfo.isShortOnHeight(): Boolean = !windowSizeClass
    .isHeightAtLeastBreakpoint(WindowSizeClass.HEIGHT_DP_MEDIUM_LOWER_BOUND)

private fun List<Currency>.indexOfPicked(state: AddPairUiState.Picking): Int {
    val index = indexOfFirst { currency -> state.isPicked(currency.code) }

    return if (index < 0) 0 else index + HeaderItems
}

private fun AddPairUiState.Picking.isPicked(code: CurrencyCode): Boolean = when (step) {
    AddPairStep.BASE -> base == code
    AddPairStep.QUOTE -> quote == code
    AddPairStep.PROVIDER -> false
}

private val AddPairStep.picksCurrency: Boolean
    get() = this == AddPairStep.BASE || this == AddPairStep.QUOTE

private val AddPairStep.number: Int
    get() = ordinal + 1

private val AddPairStep.labelRes: StringResource
    get() = when (this) {
        AddPairStep.BASE -> Res.string.add_pair_step_base
        AddPairStep.QUOTE -> Res.string.add_pair_step_quote
        AddPairStep.PROVIDER -> Res.string.add_pair_step_provider
    }

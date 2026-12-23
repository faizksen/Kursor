package dev.faizksen.kursor.watchlist.pairdetail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.WindowAdaptiveInfo
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.window.core.layout.WindowSizeClass
import dev.faizksen.kursor.designsystem.KursorAlpha
import dev.faizksen.kursor.format.numberFormats
import dev.faizksen.kursor.model.HistoryPeriod
import dev.faizksen.kursor.model.PairHistory
import dev.faizksen.kursor.model.RateChange
import dev.faizksen.kursor.watchlist.rememberShortDateText
import dev.faizksen.kursor.watchlist.resources.pair_detail_chart_change
import dev.faizksen.kursor.watchlist.resources.pair_detail_chart_description
import dev.faizksen.kursor.watchlist.resources.pair_detail_chart_loading
import dev.faizksen.kursor.watchlist.resources.pair_detail_chart_maximum
import dev.faizksen.kursor.watchlist.resources.pair_detail_chart_minimum
import dev.faizksen.kursor.watchlist.resources.pair_detail_chart_one_point
import dev.faizksen.kursor.watchlist.resources.pair_detail_chart_one_publication
import dev.faizksen.kursor.watchlist.resources.pair_detail_chart_over
import dev.faizksen.kursor.watchlist.resources.pair_detail_chart_since
import dev.faizksen.kursor.watchlist.resources.pair_detail_period_month
import dev.faizksen.kursor.watchlist.resources.pair_detail_period_quarter
import dev.faizksen.kursor.watchlist.resources.pair_detail_period_year
import kotlinx.coroutines.delay
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.faizksen.kursor.designsystem.KursorDimens
import dev.faizksen.kursor.designsystem.KursorRadius
import dev.faizksen.kursor.designsystem.KursorTheme
import dev.faizksen.kursor.designsystem.components.ScreenTopBar
import dev.faizksen.kursor.designsystem.components.TopAppBarButton
import dev.faizksen.kursor.model.CurrencyCode
import dev.faizksen.kursor.model.CurrencyPair
import dev.faizksen.kursor.model.Provider
import dev.faizksen.kursor.model.ProviderKey
import dev.faizksen.kursor.model.PublishCadence
import dev.faizksen.kursor.model.Rate
import dev.faizksen.kursor.model.RatePoint
import dev.faizksen.kursor.model.SourceId
import dev.faizksen.kursor.model.WatchedPair
import dev.faizksen.kursor.model.WatchedPairWithRate
import dev.faizksen.kursor.watchlist.resources.Res
import dev.faizksen.kursor.watchlist.resources.pair_detail_change_provider
import dev.faizksen.kursor.watchlist.resources.pair_detail_delete
import dev.faizksen.kursor.watchlist.resources.pair_detail_flip
import dev.faizksen.kursor.watchlist.resources.pair_detail_gone
import dev.faizksen.kursor.watchlist.resources.pair_detail_menu
import dev.faizksen.kursor.watchlist.resources.pair_detail_meta_added
import dev.faizksen.kursor.watchlist.resources.pair_detail_meta_cadence
import dev.faizksen.kursor.watchlist.resources.pair_detail_meta_issuer
import dev.faizksen.kursor.watchlist.resources.pair_detail_meta_issuer_value
import dev.faizksen.kursor.watchlist.resources.pair_detail_meta_observed
import dev.faizksen.kursor.watchlist.resources.pair_detail_no_rate
import dev.faizksen.kursor.watchlist.resources.pair_detail_quiet
import dev.faizksen.kursor.watchlist.resources.pair_detail_source_unknown
import dev.faizksen.kursor.watchlist.resources.watchlist_pair
import dev.faizksen.kursor.watchlist.addpair.cadenceText
import dev.faizksen.kursor.watchlist.displayedPair
import dev.faizksen.kursor.watchlist.displayedValue
import dev.faizksen.kursor.watchlist.rememberLongDateText
import dev.faizksen.kursor.watchlist.rememberRateValueText
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun PairDetailScreen(
    onBackClick: () -> Unit,
    onChangeProviderClick: () -> Unit,
    onDeleted: () -> Unit,
    viewModel: PairDetailViewModel = koinViewModel(),
) {
    val state by viewModel.screenState.collectAsStateWithLifecycle()

    PairDetailEffects(effects = viewModel.effect, onDeleted = onDeleted)

    PairDetailContent(
        state = state,
        onBackClick = onBackClick,
        onChangeProviderClick = onChangeProviderClick,
        onAction = viewModel::obtainAction,
    )
}

@Composable
internal fun PairDetailContent(
    state: PairDetailUiState,
    onBackClick: () -> Unit,
    onChangeProviderClick: () -> Unit,
    onAction: (PairDetailUiAction) -> Unit,
) {
    Scaffold(
        containerColor = KursorTheme.colorScheme.background,
        topBar = {
            ScreenTopBar(
                onNavButtonClick = onBackClick,
                title = state.titleText(),
                actions = {
                    if (state is PairDetailUiState.Watching) {
                        PairMenu(
                            onChangeProviderClick = onChangeProviderClick,
                            onFlipClick = { onAction(PairDetailUiAction.FlipClicked) },
                            onDeleteClick = { onAction(PairDetailUiAction.DeleteClicked) },
                        )
                    }
                },
            )
        },
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            when (state) {
                PairDetailUiState.Loading -> Centred { PatientSpinner() }

                PairDetailUiState.Gone -> Centred {
                    Message(text = stringResource(Res.string.pair_detail_gone))
                }

                is PairDetailUiState.Watching -> Watching(
                    state = state,
                    onChangeProviderClick = onChangeProviderClick,
                    onAction = onAction,
                )
            }
        }
    }
}

@Composable
private fun Watching(
    state: PairDetailUiState.Watching,
    onChangeProviderClick: () -> Unit,
    onAction: (PairDetailUiAction) -> Unit,
) {
    val rate = state.watched.rate
    val value = state.watched.displayedValue()
    val issuer = state.issuerName()
    var selected by remember(state.watched.watchedPair.id, state.period) {
        mutableStateOf<RatePoint?>(null)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .pointerInput(Unit) {
                detectTapGestures { selected = null }
            }
            .padding(
                start = KursorDimens.screenHorizontalPadding,
                end = KursorDimens.screenHorizontalPadding,
                top = KursorDimens.sectionSpacing,
            ),
        verticalArrangement = Arrangement.spacedBy(KursorDimens.sectionSpacing),
    ) {
        if (value == null) {
            Text(
                text = stringResource(Res.string.pair_detail_no_rate),
                style = KursorTheme.typography.bodyLarge,
                color = KursorTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Text(
                text = rememberRateValueText(value),
                style = KursorTheme.typography.displaySmall,
                color = KursorTheme.colorScheme.onBackground,
            )
        }

        if (state.watched.quiet && issuer != null && rate != null) {
            QuietNote(
                issuer = issuer,
                observedOn = rate.date,
                onClick = onChangeProviderClick,
            )
        }

        if (state.watched.watchedPair.provider != null) {
            HistorySection(
                state = state,
                selected = selected,
                onSelectedChange = { point -> selected = point },
                onAction = onAction,
            )
        }

        MetaCard(state = state, issuer = issuer, rate = rate)
    }
}

@Composable
private fun QuietNote(issuer: String, observedOn: LocalDate, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = KursorTheme.colors.staleContainer,
        shape = RoundedCornerShape(KursorRadius.cardCompact),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = stringResource(
                Res.string.pair_detail_quiet,
                issuer,
                rememberLongDateText(observedOn),
            ),
            style = KursorTheme.typography.bodyMedium,
            color = KursorTheme.colors.stale,
            modifier = Modifier.padding(
                horizontal = KursorDimens.cardCompactPaddingHorizontal,
                vertical = KursorDimens.cardCompactPaddingVertical,
            ),
        )
    }
}

@Composable
private fun PairMenu(
    onChangeProviderClick: () -> Unit,
    onFlipClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    TopAppBarButton(
        icon = Icons.Default.MoreVert,
        contentDescription = stringResource(Res.string.pair_detail_menu),
        onClick = { expanded = true },
    )

    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
        DropdownMenuItem(
            text = { Text(text = stringResource(Res.string.pair_detail_change_provider)) },
            onClick = {
                expanded = false
                onChangeProviderClick()
            },
        )
        DropdownMenuItem(
            text = { Text(text = stringResource(Res.string.pair_detail_flip)) },
            onClick = {
                expanded = false
                onFlipClick()
            },
        )
        DropdownMenuItem(
            text = {
                Text(
                    text = stringResource(Res.string.pair_detail_delete),
                    color = KursorTheme.colorScheme.error,
                )
            },
            onClick = {
                expanded = false
                onDeleteClick()
            },
        )
    }
}

@Composable
private fun Message(text: String) {
    Text(
        text = text,
        style = KursorTheme.typography.bodyMedium,
        color = KursorTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = KursorDimens.screenHorizontalPadding),
    )
}

@Composable
private fun MetaCard(
    state: PairDetailUiState.Watching,
    issuer: String?,
    rate: RatePoint?,
) {
    Surface(
        color = KursorTheme.colorScheme.surface,
        shape = RoundedCornerShape(KursorRadius.card),
        border = BorderStroke(
            width = KursorDimens.hairline,
            color = KursorTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = KursorDimens.cardPaddingHorizontal,
                vertical = KursorDimens.metaCardPaddingVertical,
            ),
        ) {
            MetaRow(
                label = stringResource(Res.string.pair_detail_meta_issuer),
                value = issuerText(state = state, issuer = issuer),
                first = true,
            )

            rate?.let { point ->
                MetaRow(
                    label = stringResource(Res.string.pair_detail_meta_observed),
                    value = rememberLongDateText(point.date),
                )
            }

            state.provider?.let { provider ->
                MetaRow(
                    label = stringResource(Res.string.pair_detail_meta_cadence),
                    value = cadenceText(provider.cadence),
                )
            }

            MetaRow(
                label = stringResource(Res.string.pair_detail_meta_added),
                value = rememberLongDateText(state.watched.watchedPair.addedOn()),
            )
        }
    }
}

@Composable
private fun MetaRow(label: String, value: String, first: Boolean = false) {
    Column {
        if (!first) {
            HorizontalDivider(
                thickness = KursorDimens.hairline,
                color = KursorTheme.colorScheme.outlineVariant,
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(KursorDimens.metaRowSpacing),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = KursorDimens.metaRowPaddingVertical),
        ) {
            Text(
                text = label,
                style = KursorTheme.typography.bodyMedium,
                color = KursorTheme.colorScheme.onSurfaceVariant,
            )

            Text(
                text = value,
                style = KursorTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = KursorTheme.colorScheme.onSurface,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun issuerText(state: PairDetailUiState.Watching, issuer: String?): String = when {
    issuer == null -> stringResource(Res.string.pair_detail_source_unknown)

    state.provider == null -> issuer

    else -> stringResource(
        Res.string.pair_detail_meta_issuer_value,
        state.provider.key.key,
        issuer,
    )
}

@Composable
private fun HistorySection(
    state: PairDetailUiState.Watching,
    selected: RatePoint?,
    onSelectedChange: (RatePoint?) -> Unit,
    onAction: (PairDetailUiAction) -> Unit,
    windowAdaptiveInfo: WindowAdaptiveInfo = currentWindowAdaptiveInfoV2(),
) {
    val history = state.history
    val scrubbed = selected?.takeIf { point -> history != null && point in history.points }

    Column(verticalArrangement = Arrangement.spacedBy(KursorDimens.listItemSpacing)) {
        PeriodChips(
            period = state.period,
            onPick = { period -> onAction(PairDetailUiAction.PeriodPicked(period)) },
        )

        ChartStatusRow(history = history, scrubbed = scrubbed)

        when {
            history == null || history.points.isEmpty() -> ChartPlaceholder(
                text = stringResource(Res.string.pair_detail_chart_loading),
                height = chartHeightFor(windowAdaptiveInfo),
            )

            !history.hasLine -> SinglePointChart(
                text = stringResource(Res.string.pair_detail_chart_one_point),
                height = chartHeightFor(windowAdaptiveInfo),
            )

            else -> RateChart(
                history = history,
                cadence = state.provider?.cadence ?: PublishCadence.UNKNOWN,
                quiet = state.watched.quiet,
                today = today(),
                height = chartHeightFor(windowAdaptiveInfo),
                description = chartDescription(state = state, history = history),
                scrubbed = scrubbed,
                onScrubChange = onSelectedChange,
            )
        }

        TimeAxis(history = history, period = state.period, today = today())

        MinMaxCards(history = history)
    }
}

@Composable
private fun PeriodChips(period: HistoryPeriod, onPick: (HistoryPeriod) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(KursorDimens.listItemSpacing)) {
        HistoryPeriod.entries.forEach { entry ->
            val picked = entry == period

            Surface(
                onClick = { onPick(entry) },
                shape = RoundedCornerShape(KursorRadius.periodChip),
                color = if (picked) {
                    KursorTheme.colorScheme.secondaryContainer
                } else {
                    KursorTheme.colorScheme.surfaceVariant
                },
            ) {
                Text(
                    text = periodText(entry),
                    style = KursorTheme.typography.labelLarge,
                    color = if (picked) {
                        KursorTheme.colorScheme.onSecondaryContainer
                    } else {
                        KursorTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(
                        horizontal = KursorDimens.cardCompactPaddingHorizontal,
                        vertical = KursorDimens.chipPaddingVertical,
                    ),
                )
            }
        }
    }
}

@Composable
private fun ChartStatusRow(history: PairHistory?, scrubbed: RatePoint?) {
    val left: String
    val right: String

    when {
        scrubbed != null -> {
            left = rememberLongDateText(scrubbed.date)
            right = rememberRateValueText(scrubbed.value)
        }

        history == null || history.points.isEmpty() -> {
            left = ""
            right = ""
        }

        !history.hasLine -> {
            left = stringResource(Res.string.pair_detail_chart_one_publication)
            right = rememberLongDateText(history.points.first().date)
        }

        else -> {
            left = if (history.shortened) {
                stringResource(
                    Res.string.pair_detail_chart_since,
                    rememberLongDateText(history.points.first().date),
                )
            } else {
                stringResource(Res.string.pair_detail_chart_over, periodText(history.period))
            }
            right = history.overPeriod?.let { change -> rememberChangeText(change) }.orEmpty()
        }
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(KursorDimens.listItemSpacing),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .height(KursorDimens.chartStatusRowHeight)
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Text(
            text = left,
            style = KursorTheme.typography.bodySmall,
            color = KursorTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )

        Text(
            text = right,
            style = KursorTheme.typography.labelLarge,
            color = KursorTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

@Composable
private fun TimeAxis(history: PairHistory?, period: HistoryPeriod, today: LocalDate) {
    val left = history?.points?.firstOrNull()?.date
        ?.takeIf { first -> history.shortened }
        ?: today.minus(DatePeriod(days = period.days))
    val middle = LocalDate.fromEpochDays((left.toEpochDays() + today.toEpochDays()) / 2)

    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
    ) {
        listOf(left, middle, today).forEach { date ->
            Text(
                text = rememberShortDateText(date),
                style = KursorTheme.typography.labelSmall,
                color = KursorTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MinMaxCards(history: PairHistory?) {
    val minimum = history?.minimum?.takeIf { history.hasLine }
    val maximum = history?.maximum?.takeIf { history.hasLine }

    Row(horizontalArrangement = Arrangement.spacedBy(KursorDimens.listItemSpacing)) {
        ExtremeCard(
            label = minimum?.let { point ->
                stringResource(
                    Res.string.pair_detail_chart_minimum,
                    rememberShortDateText(point.date),
                )
            },
            value = minimum?.let { point -> rememberRateValueText(point.value) },
            modifier = Modifier.weight(1f),
        )

        ExtremeCard(
            label = maximum?.let { point ->
                stringResource(
                    Res.string.pair_detail_chart_maximum,
                    rememberShortDateText(point.date),
                )
            },
            value = maximum?.let { point -> rememberRateValueText(point.value) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ExtremeCard(label: String?, value: String?, modifier: Modifier = Modifier) {
    Surface(
        color = KursorTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(KursorRadius.cardCompact),
        modifier = modifier,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(KursorDimens.extremeCardSpacing),
            modifier = Modifier.padding(
                horizontal = KursorDimens.cardCompactPaddingHorizontal,
                vertical = KursorDimens.cardCompactPaddingVertical,
            ),
        ) {
            Text(
                text = label.orEmpty(),
                style = KursorTheme.typography.labelMedium,
                color = KursorTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )

            Text(
                text = value.orEmpty(),
                style = KursorTheme.typography.titleMedium,
                color = KursorTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ChartPlaceholder(text: String, height: Dp) {
    val color = KursorTheme.colorScheme.outlineVariant
    val stroke = KursorDimens.chartPlaceholderStroke
    val radius = KursorRadius.card

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .drawBehind {
                drawRoundRect(
                    color = color,
                    cornerRadius = CornerRadius(radius.toPx()),
                    style = Stroke(
                        width = stroke.toPx(),
                        pathEffect = PathEffect.dashPathEffect(
                            floatArrayOf(
                                KursorDimens.chartGapDashOn.toPx(),
                                KursorDimens.chartGapDashOff.toPx(),
                            ),
                        ),
                    ),
                )
            },
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(KursorDimens.listItemSpacing),
            modifier = Modifier.padding(horizontal = KursorDimens.screenHorizontalPadding),
        ) {
            CircularProgressIndicator(modifier = Modifier.size(KursorDimens.chartPlaceholderIcon))

            Text(
                text = text,
                style = KursorTheme.typography.bodyMedium,
                color = KursorTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun SinglePointChart(text: String, height: Dp) {
    val baseline = KursorTheme.colorScheme.outlineVariant
    val marker = KursorTheme.colorScheme.primary
    val markerStroke = KursorTheme.colorScheme.background

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(KursorDimens.listItemSpacing),
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(height)) {
            drawLine(
                color = baseline,
                start = Offset(0f, size.height),
                end = Offset(size.width, size.height),
                strokeWidth = KursorDimens.chartGridLineWidth.toPx(),
            )
            val ring = KursorDimens.chartMarkerStroke.toPx()

            drawCircle(
                color = marker,
                radius = KursorDimens.chartPointMarkerRadius.toPx(),
                center = Offset(size.width / 2, size.height / 2),
            )
            drawCircle(
                color = markerStroke,
                radius = KursorDimens.chartPointMarkerRadius.toPx() + ring / 2,
                center = Offset(size.width / 2, size.height / 2),
                style = Stroke(width = ring),
            )
        }

        Text(
            text = text,
            style = KursorTheme.typography.bodyMedium,
            color = KursorTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun periodText(period: HistoryPeriod): String = stringResource(
    when (period) {
        HistoryPeriod.MONTH -> Res.string.pair_detail_period_month
        HistoryPeriod.QUARTER -> Res.string.pair_detail_period_quarter
        HistoryPeriod.YEAR -> Res.string.pair_detail_period_year
    }
)

@Composable
private fun rememberChangeText(change: RateChange): String {
    val languageTag = LocalLocale.current.toLanguageTag()
    val absolute = rememberRateValueText(change.absolute)
    val percent = remember(change, languageTag) {
        numberFormats.decimal(
            value = change.percent,
            languageTag = languageTag,
            fractionDigits = PercentFractionDigits,
        )
    }
    val sign = if (change.absolute.units > 0) PlusSign else ""

    return stringResource(
        Res.string.pair_detail_chart_change,
        sign + absolute,
        sign + percent,
    )
}

@Composable
private fun chartDescription(
    state: PairDetailUiState.Watching,
    history: PairHistory,
): String {
    val languageTag = LocalLocale.current.toLanguageTag()
    val percent = remember(history, languageTag) {
        numberFormats.decimal(
            value = history.overPeriod?.percent ?: 0.0,
            languageTag = languageTag,
            fractionDigits = PercentFractionDigits,
        )
    }

    return stringResource(
        Res.string.pair_detail_chart_description,
        state.watched.watchedPair.displayedPair().let { shown ->
            stringResource(Res.string.watchlist_pair, shown.base.code, shown.quote.code)
        },
        periodText(history.period),
        rememberRateValueText(history.points.first().value),
        rememberRateValueText(history.points.last().value),
        percent,
        history.minimum?.let { point -> rememberRateValueText(point.value) }.orEmpty(),
        history.minimum?.let { point -> rememberLongDateText(point.date) }.orEmpty(),
        history.maximum?.let { point -> rememberRateValueText(point.value) }.orEmpty(),
        history.maximum?.let { point -> rememberLongDateText(point.date) }.orEmpty(),
    )
}

@Composable
private fun today(): LocalDate = remember { Clock.System.todayIn(TimeZone.currentSystemDefault()) }

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
private fun chartHeightFor(windowAdaptiveInfo: WindowAdaptiveInfo): Dp =
    if (windowAdaptiveInfo.windowSizeClass
            .isHeightAtLeastBreakpoint(WindowSizeClass.HEIGHT_DP_EXPANDED_LOWER_BOUND)
    ) {
        KursorDimens.chartHeightTall
    } else {
        KursorDimens.chartHeight
    }

private const val PercentFractionDigits = 2
private const val PlusSign = "+"

@Composable
private fun PatientSpinner() {
    var shown by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(SpinnerDelay)
        shown = true
    }

    if (shown) {
        CircularProgressIndicator()
    }
}

@Composable
private fun Centred(content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
}

@Composable
private fun PairDetailUiState.titleText(): String = if (this is PairDetailUiState.Watching) {
    watched.watchedPair.displayedPair().let { shown ->
        stringResource(Res.string.watchlist_pair, shown.base.code, shown.quote.code)
    }
} else {
    ""
}

private fun PairDetailUiState.Watching.issuerName(): String? =
    provider?.name ?: watched.watchedPair.provider?.key

private fun WatchedPair.addedOn(): LocalDate =
    addedAt.toLocalDateTime(TimeZone.currentSystemDefault()).date

@PreviewLightDark
@Composable
private fun PairDetailPreview() {
    KursorTheme {
        PairDetailContent(
            state = PairDetailUiState.Watching(
                watched = previewPair(),
                provider = previewProvider(),
                period = HistoryPeriod.MONTH,
                history = previewHistory(),
            ),
            onBackClick = {},
            onChangeProviderClick = {},
            onAction = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun PairDetailQuietPreview() {
    KursorTheme {
        PairDetailContent(
            state = PairDetailUiState.Watching(
                watched = previewPair().copy(quiet = true),
                provider = previewProvider(),
                period = HistoryPeriod.MONTH,
                history = previewHistory(),
            ),
            onBackClick = {},
            onChangeProviderClick = {},
            onAction = {},
        )
    }
}

private fun previewProvider() = Provider(
    key = ProviderKey("NBP"),
    name = "Narodowy Bank Polski",
    rateType = "official",
    pivotCurrency = CurrencyCode("PLN"),
    cadence = PublishCadence.DAILY,
    latestDate = LocalDate.parse("2026-11-17"),
    dataUrl = null,
)

private fun previewPair() = WatchedPairWithRate(
    watchedPair = WatchedPair(
        id = 1,
        pair = CurrencyPair(CurrencyCode("EUR"), CurrencyCode("PLN")),
        provider = ProviderKey("NBP"),
        position = 0,
        addedAt = Instant.parse("2026-11-01T09:00:00Z"),
    ),
    rate = RatePoint(
        date = LocalDate.parse("2026-11-17"),
        value = Rate.parse("4.4032")!!,
        sourceId = SourceId.FRANKFURTER,
        provider = ProviderKey("NBP"),
    ),
)

private fun previewHistory(): PairHistory {
    val points = listOf("4.3902", "4.3988", "4.4120", "4.4032").mapIndexed { index, value ->
        RatePoint(
            date = LocalDate.parse("2026-11-09").plus(DatePeriod(days = index * 3)),
            value = Rate.parse(value)!!,
            sourceId = SourceId.FRANKFURTER,
            provider = ProviderKey("NBP"),
        )
    }

    return PairHistory(
        period = HistoryPeriod.MONTH,
        points = points,
        shortened = false,
        overPeriod = RateChange(from = points.first(), to = points.last()),
        sincePreviousPublication = RateChange(from = points[2], to = points.last()),
        minimum = points.first(),
        maximum = points[2],
    )
}

private val SpinnerDelay = 400.milliseconds

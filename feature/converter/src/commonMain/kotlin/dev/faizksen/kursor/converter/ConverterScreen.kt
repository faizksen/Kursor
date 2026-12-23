package dev.faizksen.kursor.converter

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.WindowAdaptiveInfo
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.faizksen.kursor.converter.resources.Res
import dev.faizksen.kursor.converter.resources.converter_catalogue_too_old
import dev.faizksen.kursor.converter.resources.converter_change_issuer
import dev.faizksen.kursor.converter.resources.converter_cross_note
import dev.faizksen.kursor.converter.resources.converter_cross_title
import dev.faizksen.kursor.converter.resources.converter_given
import dev.faizksen.kursor.converter.resources.converter_issuers_pair
import dev.faizksen.kursor.converter.resources.converter_rate
import dev.faizksen.kursor.converter.resources.converter_rate_cross
import dev.faizksen.kursor.converter.resources.converter_rate_date
import dev.faizksen.kursor.converter.resources.converter_rate_missing
import dev.faizksen.kursor.converter.resources.converter_rate_missing_note
import dev.faizksen.kursor.converter.resources.converter_rate_source
import dev.faizksen.kursor.converter.resources.converter_swap
import dev.faizksen.kursor.converter.resources.converter_taken
import dev.faizksen.kursor.converter.resources.converter_title
import dev.faizksen.kursor.converter.resources.converter_track
import dev.faizksen.kursor.converter.resources.converter_tracked
import dev.faizksen.kursor.converter.resources.converter_tracked_open
import dev.faizksen.kursor.designsystem.KursorDimens
import dev.faizksen.kursor.designsystem.KursorRadius
import dev.faizksen.kursor.designsystem.KursorTextStyles
import dev.faizksen.kursor.designsystem.KursorTheme
import dev.faizksen.kursor.designsystem.components.RootTopBar
import dev.faizksen.kursor.designsystem.components.ShimmerBar
import dev.faizksen.kursor.domain.ConversionRate
import dev.faizksen.kursor.model.Amount
import dev.faizksen.kursor.model.CurrencyCode
import dev.faizksen.kursor.ui.isShortOnHeight
import dev.faizksen.kursor.ui.rememberAmountText
import dev.faizksen.kursor.ui.rememberDayMonthText
import dev.faizksen.kursor.ui.rememberRateValueText
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ConverterScreen(
    onPairClick: (Long) -> Unit,
    viewModel: ConverterViewModel = koinViewModel(),
) {
    val state by viewModel.screenState.collectAsStateWithLifecycle()

    ConverterEffects(effects = viewModel.effect, onPairClick = onPairClick)

    ConverterContent(state = state, onAction = viewModel::obtainAction)
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
internal fun ConverterContent(
    state: ConverterUiState,
    onAction: (ConverterUiAction) -> Unit,
    windowAdaptiveInfo: WindowAdaptiveInfo = currentWindowAdaptiveInfoV2(),
) {
    Scaffold(
        containerColor = KursorTheme.colorScheme.background,
        topBar = { RootTopBar(title = stringResource(Res.string.converter_title)) },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (state) {
                ConverterUiState.Loading -> Spinner()

                ConverterUiState.CatalogueTooOld -> Note(
                    text = stringResource(Res.string.converter_catalogue_too_old),
                )

                is ConverterUiState.Converting -> Converting(
                    state = state,
                    onAction = onAction,
                    sideBySide = windowAdaptiveInfo.isShortOnHeight(),
                )
            }
        }
    }

    ConverterSheets(state = state, onAction = onAction)
}

@Composable
private fun Converting(
    state: ConverterUiState.Converting,
    onAction: (ConverterUiAction) -> Unit,
    sideBySide: Boolean,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(KursorDimens.sectionSpacing),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = KursorDimens.screenHorizontalPadding,
                end = KursorDimens.screenHorizontalPadding,
                bottom = KursorDimens.sectionSpacing,
            ),
    ) {
        Fields(state = state, onAction = onAction, sideBySide = sideBySide)

        if (state.rate != null || state.searching) {
            RateCard(state = state, onAction = onAction)
        }

        val pivot = state.rate?.pivot

        if (pivot != null) {
            Explanation(
                title = stringResource(Res.string.converter_cross_title),
                note = stringResource(Res.string.converter_cross_note, pivot.code),
            )
        }

        if (state.rateMissing) {
            Explanation(
                title = stringResource(Res.string.converter_rate_missing),
                note = stringResource(Res.string.converter_rate_missing_note),
            )
        }

        QuickAmounts(onAction = onAction, sideBySide = sideBySide, state = state)

        if (!sideBySide) {
            TrackAction(state = state, onAction = onAction)
        }
    }
}

@Composable
private fun Fields(
    state: ConverterUiState.Converting,
    onAction: (ConverterUiAction) -> Unit,
    sideBySide: Boolean,
) {
    val given: @Composable () -> Unit = {
        AmountField(
            label = stringResource(Res.string.converter_given),
            code = state.given,
            text = state.textOf(ConverterField.GIVEN),
            active = state.editing == ConverterField.GIVEN,
            waiting = state.waitingIn(ConverterField.GIVEN),
            onFocused = { onAction(ConverterUiAction.FieldFocused(ConverterField.GIVEN)) },
            onTyped = { typed ->
                onAction(ConverterUiAction.AmountTyped(ConverterField.GIVEN, typed))
            },
            onCurrencyClick = {
                onAction(ConverterUiAction.CurrencyFieldClicked(ConverterField.GIVEN))
            },
        )
    }
    val taken: @Composable () -> Unit = {
        AmountField(
            label = stringResource(Res.string.converter_taken),
            code = state.taken,
            text = state.textOf(ConverterField.TAKEN),
            active = state.editing == ConverterField.TAKEN,
            waiting = state.waitingIn(ConverterField.TAKEN),
            onFocused = { onAction(ConverterUiAction.FieldFocused(ConverterField.TAKEN)) },
            onTyped = { typed ->
                onAction(ConverterUiAction.AmountTyped(ConverterField.TAKEN, typed))
            },
            onCurrencyClick = {
                onAction(ConverterUiAction.CurrencyFieldClicked(ConverterField.TAKEN))
            },
        )
    }

    if (sideBySide) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(KursorDimens.fieldValueSpacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.weight(1f)) { given() }
            SwapButton(onClick = { onAction(ConverterUiAction.SwapClicked) })
            Box(modifier = Modifier.weight(1f)) { taken() }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(KursorDimens.listItemSpacing)) {
            given()
            Box(modifier = Modifier.align(Alignment.CenterHorizontally)) {
                SwapButton(onClick = { onAction(ConverterUiAction.SwapClicked) })
            }
            taken()
        }
    }
}

@Composable
private fun AmountField(
    label: String,
    code: CurrencyCode,
    text: String,
    active: Boolean,
    waiting: Boolean,
    onFocused: () -> Unit,
    onTyped: (String) -> Unit,
    onCurrencyClick: () -> Unit,
) {
    Surface(
        color = KursorTheme.colorScheme.surface,
        shape = RoundedCornerShape(KursorRadius.card),
        border = BorderStroke(
            width = if (active) KursorDimens.fieldBorderWidth else KursorDimens.hairline,
            color = if (active) {
                KursorTheme.colorScheme.primary
            } else {
                KursorTheme.colorScheme.outline
            },
        ),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onFocused),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(KursorDimens.fieldLabelSpacing),
            modifier = Modifier.padding(
                horizontal = KursorDimens.fieldPaddingHorizontal,
                vertical = KursorDimens.fieldPaddingVertical,
            ),
        ) {
            Text(
                text = label,
                style = KursorTheme.typography.labelMedium,
                color = if (active) {
                    KursorTheme.colorScheme.primary
                } else {
                    KursorTheme.colorScheme.onSurfaceVariant
                },
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(KursorDimens.fieldValueSpacing),
            ) {
                if (waiting) {
                    ShimmerBar(
                        height = KursorTextStyles.amountField.lineAsDp(),
                        modifier = Modifier.weight(ShimmerWidthShare),
                    )
                    Spacer(modifier = Modifier.weight(1f - ShimmerWidthShare))
                    CurrencyChip(code = code, onClick = onCurrencyClick)
                    return@Row
                }

                val fieldState = rememberTextFieldState(text)
                val shown by rememberUpdatedState(text)

                LaunchedEffect(fieldState) {
                    snapshotFlow { fieldState.text.toString() }
                        .collect { typed -> if (typed != shown) onTyped(typed) }
                }

                LaunchedEffect(text) {
                    if (text != fieldState.text.toString()) {
                        fieldState.setTextAndPlaceCursorAtEnd(text)
                    }
                }

                BasicTextField(
                    state = fieldState,
                    readOnly = !active,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    textStyle = KursorTextStyles.amountField.copy(
                        color = KursorTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(KursorTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f).clickable(onClick = onFocused),
                )
                CurrencyChip(code = code, onClick = onCurrencyClick)
            }
        }
    }
}

@Composable
private fun CurrencyChip(code: CurrencyCode, onClick: () -> Unit) {
    Surface(
        color = KursorTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(KursorRadius.smallButton),
        modifier = Modifier
            .heightIn(min = KursorDimens.currencyChipMinHeight)
            .clickable(onClick = onClick),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(
                horizontal = KursorDimens.cardCompactPaddingHorizontal,
                vertical = KursorDimens.quickAmountPaddingVertical,
            ),
        ) {
            Text(
                text = code.code,
                style = KursorTheme.typography.titleMedium,
                color = KursorTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun SwapButton(onClick: () -> Unit) {
    Surface(
        color = KursorTheme.colorScheme.surface,
        shape = CircleShape,
        border = BorderStroke(KursorDimens.hairline, KursorTheme.colorScheme.outlineVariant),
        modifier = Modifier.size(KursorDimens.swapButtonSize).clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            SwapGlyph(description = stringResource(Res.string.converter_swap))
        }
    }
}

@Composable
private fun SwapGlyph(description: String) {
    val color = KursorTheme.colorScheme.onSurface

    Canvas(
        modifier = Modifier
            .size(KursorDimens.iconSize)
            .semantics { contentDescription = description },
    ) {
        val unit = size.minDimension / GlyphGrid
        val stroke = unit * GlyphStroke

        fun line(fromX: Float, fromY: Float, toX: Float, toY: Float) = drawLine(
            color = color,
            start = Offset(fromX * unit, fromY * unit),
            end = Offset(toX * unit, toY * unit),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )

        line(7f, 4f, 7f, 18f)
        line(7f, 18f, 4f, 15f)
        line(7f, 18f, 10f, 15f)
        line(17f, 20f, 17f, 6f)
        line(17f, 6f, 14f, 9f)
        line(17f, 6f, 20f, 9f)
    }
}

@Composable
private fun RateCard(
    state: ConverterUiState.Converting,
    onAction: (ConverterUiAction) -> Unit,
) {
    Surface(
        color = KursorTheme.colorScheme.surface,
        shape = RoundedCornerShape(KursorRadius.card),
        border = BorderStroke(KursorDimens.hairline, KursorTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(KursorDimens.fieldValueSpacing),
            modifier = Modifier.padding(
                start = KursorDimens.fieldPaddingHorizontal,
                end = KursorDimens.cardCompactPaddingHorizontal,
                top = KursorDimens.fieldPaddingVertical,
                bottom = KursorDimens.fieldPaddingVertical,
            ),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(KursorDimens.extremeCardSpacing),
                modifier = Modifier.weight(1f),
            ) {
                RateLine(
                    text = state.headline(),
                    waiting = state.searching,
                    style = KursorTheme.typography.titleMedium,
                    color = KursorTheme.colorScheme.onSurface,
                    share = HeadlineWidthShare,
                )
                RateLine(
                    text = state.standing(),
                    waiting = state.searching,
                    style = KursorTheme.typography.labelMedium,
                    color = KursorTheme.colorScheme.onSurfaceVariant,
                    share = SourceWidthShare,
                )
                RateLine(
                    text = state.standingDate(),
                    waiting = state.searching,
                    style = KursorTheme.typography.labelMedium,
                    color = KursorTheme.colorScheme.onSurfaceVariant,
                    share = DateWidthShare,
                )
            }
            ChangeIssuerButton(
                enabled = state.issuers.isNotEmpty(),
                onClick = { onAction(ConverterUiAction.ChangeIssuerClicked) },
            )
        }
    }
}

@Composable
private fun TextStyle.lineAsDp(): Dp = with(LocalDensity.current) {
    if (lineHeight.isSpecified) lineHeight.toDp() else fontSize.toDp() * LineHeightShare
}

@Composable
private fun RateLine(text: String, waiting: Boolean, style: TextStyle, color: Color, share: Float) {
    val line = style.lineAsDp()

    if (waiting) {
        Row(modifier = Modifier.fillMaxWidth()) {
            ShimmerBar(height = line, modifier = Modifier.weight(share))
            Spacer(modifier = Modifier.weight(1f - share))
        }
        return
    }

    Text(
        text = text,
        style = style,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.heightIn(min = line),
    )
}

@Composable
private fun ChangeIssuerButton(enabled: Boolean, onClick: () -> Unit) {
    Surface(
        color = Color.Transparent,
        shape = RoundedCornerShape(KursorRadius.smallButton),
        border = BorderStroke(KursorDimens.hairline, KursorTheme.colorScheme.outline),
        modifier = Modifier
            .heightIn(min = KursorDimens.currencyChipMinHeight)
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = KursorDimens.quickAmountPaddingHorizontal),
        ) {
            Text(
                text = stringResource(Res.string.converter_change_issuer),
                style = KursorTextStyles.buttonSmall,
                color = KursorTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun Explanation(title: String, note: String) {
    Surface(
        color = KursorTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(KursorRadius.card),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(KursorDimens.extremeCardSpacing),
            modifier = Modifier.padding(
                horizontal = KursorDimens.fieldPaddingHorizontal,
                vertical = KursorDimens.fieldPaddingVertical,
            ),
        ) {
            Text(
                text = title,
                style = KursorTheme.typography.bodyMedium,
                color = KursorTheme.colorScheme.onSurface,
            )
            Text(
                text = note,
                style = KursorTheme.typography.labelMedium,
                color = KursorTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun QuickAmounts(
    state: ConverterUiState.Converting,
    onAction: (ConverterUiAction) -> Unit,
    sideBySide: Boolean,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KursorDimens.listItemSpacing),
        modifier = Modifier.fillMaxWidth(),
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(KursorDimens.listItemSpacing),
            verticalArrangement = Arrangement.spacedBy(KursorDimens.listItemSpacing),
            modifier = Modifier.weight(1f),
        ) {
            QuickAmounts.forEach { whole ->
                QuickAmountChip(
                    whole = whole,
                    onClick = { onAction(ConverterUiAction.QuickAmountPicked(whole)) },
                )
            }
        }

        if (sideBySide) {
            Box(modifier = Modifier.weight(1f)) {
                TrackAction(state = state, onAction = onAction)
            }
        }
    }
}

@Composable
private fun QuickAmountChip(whole: Long, onClick: () -> Unit) {
    Surface(
        color = KursorTheme.colorScheme.surface,
        shape = RoundedCornerShape(KursorRadius.periodChip),
        border = BorderStroke(KursorDimens.hairline, KursorTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .heightIn(min = KursorDimens.currencyChipMinHeight)
            .clickable(onClick = onClick),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(
                horizontal = KursorDimens.quickAmountPaddingHorizontal,
                vertical = KursorDimens.quickAmountPaddingVertical,
            ),
        ) {
            Text(
                text = rememberAmountText(Amount(whole * Amount.UNITS_PER_WHOLE)).dropCents(),
                style = KursorTheme.typography.labelLarge,
                color = KursorTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun TrackAction(
    state: ConverterUiState.Converting,
    onAction: (ConverterUiAction) -> Unit,
) {
    val tracked = state.trackedId != null

    Surface(
        color = if (tracked) {
            KursorTheme.colorScheme.surface
        } else {
            KursorTheme.colorScheme.primaryContainer
        },
        shape = RoundedCornerShape(KursorRadius.button),
        border = if (tracked) {
            BorderStroke(KursorDimens.hairline, KursorTheme.colorScheme.outlineVariant)
        } else {
            null
        },
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = KursorDimens.actionButtonHeight)
            .clickable(enabled = tracked || state.rate != null) {
                if (tracked) {
                    onAction(ConverterUiAction.OpenTrackedClicked)
                } else {
                    onAction(ConverterUiAction.TrackClicked)
                }
            },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(
                space = KursorDimens.listItemSpacing,
                alignment = Alignment.CenterHorizontally,
            ),
            modifier = Modifier.padding(
                horizontal = KursorDimens.containerPaddingHorizontal,
                vertical = KursorDimens.fieldLabelSpacing,
            ),
        ) {
            if (tracked) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = KursorTheme.colorScheme.primary,
                    modifier = Modifier.size(KursorDimens.actionMarkIcon),
                )
                Text(
                    text = buildAnnotatedString {
                        append(
                            stringResource(
                                Res.string.converter_tracked,
                                state.given.code,
                                state.taken.code,
                            ),
                        )
                        append(" ")
                        withStyle(SpanStyle(color = KursorTheme.colorScheme.primary)) {
                            append(stringResource(Res.string.converter_tracked_open))
                        }
                    },
                    style = KursorTextStyles.button,
                    color = KursorTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(weight = 1f, fill = false),
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    tint = KursorTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(KursorDimens.actionButtonIcon),
                )
                Text(
                    text = stringResource(
                        Res.string.converter_track,
                        state.given.code,
                        state.taken.code,
                    ),
                    style = KursorTextStyles.button,
                    color = KursorTheme.colorScheme.onPrimaryContainer,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(weight = 1f, fill = false),
                )
            }
        }
    }
}

@Composable
private fun Spinner() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = KursorTheme.colorScheme.primary)
    }
}

@Composable
private fun Note(text: String) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = KursorDimens.containerPaddingHorizontal),
    ) {
        Text(
            text = text,
            style = KursorTheme.typography.bodyLarge,
            color = KursorTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ConverterUiState.Converting.headline(): String {
    val value = rate?.value ?: return ""

    return stringResource(
        Res.string.converter_rate,
        given.code,
        rememberRateValueText(value),
        taken.code,
    )
}

@Composable
private fun ConverterUiState.Converting.standing(): String {
    val found = rate ?: return ""
    val names = found.issuerNames()
    val pivot = found.pivot

    return if (pivot == null) {
        stringResource(
            Res.string.converter_rate_source,
            found.issuers.firstOrNull()?.key?.key.orEmpty(),
            names,
        )
    } else {
        stringResource(Res.string.converter_rate_cross, pivot.code, names)
    }
}

@Composable
private fun ConverterUiState.Converting.standingDate(): String {
    val found = rate ?: return ""

    return stringResource(Res.string.converter_rate_date, rememberDayMonthText(found.date))
}

@Composable
private fun ConversionRate.issuerNames(): String = when (issuers.size) {
    0 -> ""
    1 -> issuers.first().name
    else -> stringResource(
        Res.string.converter_issuers_pair,
        issuers[0].name,
        issuers[1].name,
    )
}

private fun ConverterUiState.Converting.waitingIn(field: ConverterField): Boolean =
    searching && field != editing

@Composable
private fun ConverterUiState.Converting.textOf(field: ConverterField): String =
    if (field == editing) {
        typed
    } else {
        counterpart?.let { amount -> rememberAmountText(amount) }.orEmpty()
    }

private fun String.dropCents(): String = substringBeforeLast(',').substringBeforeLast('.')

private val QuickAmounts = listOf(100L, 500L, 1_000L, 5_000L)

private const val LineHeightShare = 1.4f

private const val ShimmerWidthShare = 0.55f
private const val HeadlineWidthShare = 0.6f
private const val SourceWidthShare = 0.8f
private const val DateWidthShare = 0.45f

private const val GlyphGrid = 24f
private const val GlyphStroke = 2f

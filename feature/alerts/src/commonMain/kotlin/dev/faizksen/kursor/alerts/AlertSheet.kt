package dev.faizksen.kursor.alerts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.faizksen.kursor.alerts.resources.Res
import dev.faizksen.kursor.alerts.resources.alerts_above
import dev.faizksen.kursor.alerts.resources.alerts_below
import dev.faizksen.kursor.alerts.resources.alerts_delete
import dev.faizksen.kursor.alerts.resources.alerts_edit_rule
import dev.faizksen.kursor.alerts.resources.alerts_enabled
import dev.faizksen.kursor.alerts.resources.alerts_mode
import dev.faizksen.kursor.alerts.resources.alerts_mode_once
import dev.faizksen.kursor.alerts.resources.alerts_mode_once_note
import dev.faizksen.kursor.alerts.resources.alerts_mode_pause
import dev.faizksen.kursor.alerts.resources.alerts_mode_pause_note
import dev.faizksen.kursor.alerts.resources.alerts_mode_repeat
import dev.faizksen.kursor.alerts.resources.alerts_mode_repeat_note
import dev.faizksen.kursor.alerts.resources.alerts_new_rule
import dev.faizksen.kursor.alerts.resources.alerts_no_issuer
import dev.faizksen.kursor.alerts.resources.alerts_now
import dev.faizksen.kursor.alerts.resources.alerts_pair
import dev.faizksen.kursor.alerts.resources.alerts_save
import dev.faizksen.kursor.alerts.resources.alerts_save_short
import dev.faizksen.kursor.alerts.resources.alerts_threshold
import dev.faizksen.kursor.alerts.resources.alerts_when
import dev.faizksen.kursor.designsystem.KursorDimens
import dev.faizksen.kursor.designsystem.KursorRadius
import dev.faizksen.kursor.designsystem.KursorTextStyles
import dev.faizksen.kursor.designsystem.KursorTheme
import dev.faizksen.kursor.designsystem.components.KursorButton
import dev.faizksen.kursor.model.AlertDirection
import dev.faizksen.kursor.model.AlertMode
import dev.faizksen.kursor.ui.isShortOnHeight
import dev.faizksen.kursor.ui.rememberRateValueText
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AlertSheet(state: AlertsUiState, onAction: (AlertsUiAction) -> Unit) {
    val listing = state as? AlertsUiState.Listing ?: return
    val draft = listing.draft ?: return
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val wide = currentWindowAdaptiveInfoV2().isShortOnHeight()

    ModalBottomSheet(
        onDismissRequest = { onAction(AlertsUiAction.SheetDismissed) },
        modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars),
        sheetState = sheetState,
        sheetMaxWidth = if (wide) WideSheetWidth else BottomSheetDefaults.SheetMaxWidth,
        containerColor = KursorTheme.colorScheme.surface,
        shape = RoundedCornerShape(
            topStart = KursorRadius.bottomSheetTop,
            topEnd = KursorRadius.bottomSheetTop,
        ),
    ) {
        if (draft.pickingPair) {
            PairPicker(choices = listing.choices, onAction = onAction)
        } else if (wide) {
            WideDraft(draft = draft, onAction = onAction)
        } else {
            Draft(draft = draft, onAction = onAction)
        }
    }
}

@Composable
private fun Draft(draft: AlertDraft, onAction: (AlertsUiAction) -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(KursorDimens.sectionSpacing),
        modifier = Modifier.padding(
            start = KursorDimens.bottomSheetPaddingHorizontal,
            end = KursorDimens.bottomSheetPaddingHorizontal,
            bottom = KursorDimens.bottomSheetPaddingVertical,
        ),
    ) {
        Header(draft = draft, onAction = onAction, saving = false)

        PairRow(draft = draft, onAction = onAction)

        DirectionBlock(draft = draft, onAction = onAction)

        ThresholdField(draft = draft, onAction = onAction)

        ModeBlock(draft = draft, onAction = onAction)

        KursorButton(
            text = stringResource(Res.string.alerts_save),
            onClick = { onAction(AlertsUiAction.SaveClicked) },
            enabled = draft.savable,
            modifier = Modifier.fillMaxWidth(),
        )

        DeleteRow(draft = draft, onAction = onAction)
    }
}

@Composable
private fun WideDraft(draft: AlertDraft, onAction: (AlertsUiAction) -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(KursorDimens.listItemSpacing),
        modifier = Modifier.padding(
            start = KursorDimens.bottomSheetPaddingHorizontal,
            end = KursorDimens.bottomSheetPaddingHorizontal,
            bottom = KursorDimens.listItemSpacing,
        ),
    ) {
        Header(draft = draft, onAction = onAction, saving = true)

        Row(
            horizontalArrangement = Arrangement.spacedBy(KursorDimens.bottomSheetPaddingHorizontal),
            modifier = Modifier.verticalScroll(rememberScrollState()),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(KursorDimens.listItemSpacing),
                modifier = Modifier.weight(1f),
            ) {
                PairRow(draft = draft, onAction = onAction)
                DirectionBlock(draft = draft, onAction = onAction)
                ThresholdField(draft = draft, onAction = onAction)
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(KursorDimens.listItemSpacing),
                modifier = Modifier.weight(1f),
            ) {
                ModeBlock(draft = draft, onAction = onAction)
                DeleteRow(draft = draft, onAction = onAction)
            }
        }
    }
}

@Composable
private fun Header(draft: AlertDraft, onAction: (AlertsUiAction) -> Unit, saving: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KursorDimens.metaRowSpacing),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = if (draft.ruleId == null) {
                stringResource(Res.string.alerts_new_rule)
            } else {
                stringResource(Res.string.alerts_edit_rule)
            },
            style = KursorTheme.typography.titleLarge,
            color = KursorTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = stringResource(Res.string.alerts_enabled),
            style = KursorTheme.typography.bodyMedium,
            color = KursorTheme.colorScheme.onSurfaceVariant,
        )
        Switch(
            checked = draft.enabled,
            onCheckedChange = { enabled -> onAction(AlertsUiAction.EnabledToggled(enabled)) },
            colors = SwitchDefaults.colors(
                checkedThumbColor = KursorTheme.colorScheme.onPrimary,
                checkedTrackColor = KursorTheme.colorScheme.primary,
            ),
        )

        if (saving) {
            KursorButton(
                text = stringResource(Res.string.alerts_save_short),
                onClick = { onAction(AlertsUiAction.SaveClicked) },
                enabled = draft.savable,
            )
        }
    }
}

@Composable
private fun DirectionBlock(draft: AlertDraft, onAction: (AlertsUiAction) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(KursorDimens.listItemSpacing)) {
        Text(
            text = stringResource(Res.string.alerts_when),
            style = KursorTheme.typography.labelMedium,
            color = KursorTheme.colorScheme.onSurfaceVariant,
        )
        Segments {
            Segment(
                text = stringResource(Res.string.alerts_above),
                picked = draft.direction == AlertDirection.ABOVE,
                onClick = { onAction(AlertsUiAction.DirectionPicked(AlertDirection.ABOVE)) },
                modifier = Modifier.weight(1f),
            )
            Segment(
                text = stringResource(Res.string.alerts_below),
                picked = draft.direction == AlertDirection.BELOW,
                onClick = { onAction(AlertsUiAction.DirectionPicked(AlertDirection.BELOW)) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ModeBlock(draft: AlertDraft, onAction: (AlertsUiAction) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(KursorDimens.listItemSpacing)) {
        Text(
            text = stringResource(Res.string.alerts_mode),
            style = KursorTheme.typography.labelMedium,
            color = KursorTheme.colorScheme.onSurfaceVariant,
        )
        Segments {
            AlertMode.entries.forEach { mode ->
                Segment(
                    text = stringResource(mode.label()),
                    picked = draft.mode == mode,
                    onClick = { onAction(AlertsUiAction.ModePicked(mode)) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Text(
            text = stringResource(draft.mode.note()),
            style = KursorTheme.typography.bodyMedium,
            color = KursorTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun DeleteRow(draft: AlertDraft, onAction: (AlertsUiAction) -> Unit) {
    if (draft.ruleId == null) return

    Text(
        text = stringResource(Res.string.alerts_delete),
        style = KursorTextStyles.button,
        color = KursorTheme.colorScheme.error,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onAction(AlertsUiAction.DeleteClicked) }
            .padding(vertical = KursorDimens.sheetRowPaddingVertical),
    )
}

@Composable
private fun PairRow(draft: AlertDraft, onAction: (AlertsUiAction) -> Unit) {
    Surface(
        color = KursorTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(KursorRadius.cardCompact),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onAction(AlertsUiAction.PairRowClicked) },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(
                horizontal = KursorDimens.fieldPaddingHorizontal,
                vertical = KursorDimens.fieldPaddingVertical,
            ),
        ) {
            Text(
                text = stringResource(Res.string.alerts_pair),
                style = KursorTheme.typography.bodyMedium,
                color = KursorTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = draft.pairLine(),
                style = KursorTheme.typography.titleMedium,
                color = KursorTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun Segments(content: @Composable () -> Unit) {
    Surface(
        color = KursorTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(KursorRadius.cardCompact),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(KursorDimens.extremeCardSpacing),
            modifier = Modifier.padding(KursorDimens.extremeCardSpacing * 2),
        ) {
            content()
        }
    }
}

@Composable
private fun Segment(
    text: String,
    picked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = if (picked) KursorTheme.colorScheme.primary else Color.Transparent,
        shape = RoundedCornerShape(KursorRadius.periodChip),
        modifier = modifier
            .heightIn(min = KursorDimens.currencyChipMinHeight)
            .clickable(onClick = onClick),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = KursorDimens.quickAmountPaddingVertical),
        ) {
            Text(
                text = text,
                style = KursorTextStyles.buttonSmall,
                color = if (picked) {
                    KursorTheme.colorScheme.onPrimary
                } else {
                    KursorTheme.colorScheme.onSurface
                },
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun ThresholdField(draft: AlertDraft, onAction: (AlertsUiAction) -> Unit) {
    val fieldState = rememberTextFieldState(draft.threshold)
    val shown by rememberUpdatedState(draft.threshold)

    LaunchedEffect(fieldState) {
        snapshotFlow { fieldState.text.toString() }
            .collect { typed ->
                if (typed != shown) onAction(AlertsUiAction.ThresholdTyped(typed))
            }
    }

    LaunchedEffect(draft.ruleId, draft.watchedPairId) {
        if (draft.threshold != fieldState.text.toString()) {
            fieldState.setTextAndPlaceCursorAtEnd(draft.threshold)
        }
    }

    Surface(
        color = Color.Transparent,
        shape = RoundedCornerShape(KursorRadius.card),
        border = BorderStroke(KursorDimens.fieldBorderWidth, KursorTheme.colorScheme.primary),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(KursorDimens.fieldLabelSpacing / 2),
            modifier = Modifier.padding(
                horizontal = KursorDimens.fieldPaddingHorizontal,
                vertical = KursorDimens.cardCompactPaddingVertical,
            ),
        ) {
            Text(
                text = stringResource(Res.string.alerts_threshold),
                style = KursorTheme.typography.labelMedium,
                color = KursorTheme.colorScheme.primary,
            )
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(KursorDimens.metaRowSpacing),
            ) {
                BasicTextField(
                    state = fieldState,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    textStyle = KursorTheme.typography.titleLarge.copy(
                        color = KursorTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(KursorTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
                val rate = draft.currentRate

                if (rate != null) {
                    Text(
                        text = stringResource(Res.string.alerts_now, rememberRateValueText(rate)),
                        style = KursorTheme.typography.labelMedium,
                        color = KursorTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun PairPicker(choices: List<WatchedChoice>, onAction: (AlertsUiAction) -> Unit) {
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(
                start = KursorDimens.bottomSheetPaddingHorizontal,
                end = KursorDimens.bottomSheetPaddingHorizontal,
                bottom = KursorDimens.bottomSheetPaddingVertical,
            ),
    ) {
        Text(
            text = stringResource(Res.string.alerts_pair),
            style = KursorTheme.typography.titleLarge,
            color = KursorTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = KursorDimens.listItemSpacing),
        )
        choices.forEach { choice ->
            if (choice != choices.first()) {
                HorizontalDivider(color = KursorTheme.colorScheme.outlineVariant)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onAction(AlertsUiAction.PairPicked(choice.id)) }
                    .padding(vertical = KursorDimens.sheetRowPaddingVertical),
            ) {
                Text(
                    text = choice.pair.label(),
                    style = KursorTheme.typography.titleMedium,
                    color = KursorTheme.colorScheme.onSurface,
                )
                Text(
                    text = choice.provider?.key ?: stringResource(Res.string.alerts_no_issuer),
                    style = KursorTheme.typography.bodyMedium,
                    color = KursorTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun AlertDraft.pairLine(): String {
    val issuer = provider?.key ?: stringResource(Res.string.alerts_no_issuer)

    return "${pair.label()} · $issuer"
}

private fun AlertMode.label() = when (this) {
    AlertMode.ONCE -> Res.string.alerts_mode_once
    AlertMode.PAUSE -> Res.string.alerts_mode_pause
    AlertMode.REPEAT -> Res.string.alerts_mode_repeat
}

private fun AlertMode.note() = when (this) {
    AlertMode.ONCE -> Res.string.alerts_mode_once_note
    AlertMode.PAUSE -> Res.string.alerts_mode_pause_note
    AlertMode.REPEAT -> Res.string.alerts_mode_repeat_note
}

private val WideSheetWidth = 640.dp

package dev.faizksen.kursor.alerts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.faizksen.kursor.alerts.resources.Res
import dev.faizksen.kursor.alerts.resources.alerts_ask_later
import dev.faizksen.kursor.alerts.resources.alerts_ask_settings
import dev.faizksen.kursor.alerts.resources.alerts_ask_text
import dev.faizksen.kursor.alerts.resources.alerts_ask_title
import dev.faizksen.kursor.alerts.resources.alerts_badge_fired
import dev.faizksen.kursor.alerts.resources.alerts_badge_fired_once
import dev.faizksen.kursor.alerts.resources.alerts_badge_fired_pause
import dev.faizksen.kursor.alerts.resources.alerts_badge_off
import dev.faizksen.kursor.alerts.resources.alerts_badge_waiting
import dev.faizksen.kursor.alerts.resources.alerts_blocked
import dev.faizksen.kursor.alerts.resources.alerts_blocked_action
import dev.faizksen.kursor.alerts.resources.alerts_fire_above
import dev.faizksen.kursor.alerts.resources.alerts_fire_below
import dev.faizksen.kursor.alerts.resources.alerts_history_header
import dev.faizksen.kursor.alerts.resources.alerts_new_rule
import dev.faizksen.kursor.alerts.resources.alerts_no_fires
import dev.faizksen.kursor.alerts.resources.alerts_no_issuer
import dev.faizksen.kursor.alerts.resources.alerts_no_rules
import dev.faizksen.kursor.alerts.resources.alerts_nothing_watched
import dev.faizksen.kursor.alerts.resources.alerts_pair_label
import dev.faizksen.kursor.alerts.resources.alerts_row_once
import dev.faizksen.kursor.alerts.resources.alerts_row_pause
import dev.faizksen.kursor.alerts.resources.alerts_row_repeat
import dev.faizksen.kursor.alerts.resources.alerts_rule_above
import dev.faizksen.kursor.alerts.resources.alerts_rule_below
import dev.faizksen.kursor.alerts.resources.alerts_rules_header
import dev.faizksen.kursor.alerts.resources.alerts_title
import dev.faizksen.kursor.designsystem.KursorDimens
import dev.faizksen.kursor.designsystem.KursorRadius
import dev.faizksen.kursor.designsystem.KursorTextStyles
import dev.faizksen.kursor.designsystem.KursorTheme
import dev.faizksen.kursor.designsystem.components.RootTopBar
import dev.faizksen.kursor.model.AlertDirection
import dev.faizksen.kursor.model.AlertMode
import dev.faizksen.kursor.model.CurrencyPair
import dev.faizksen.kursor.ui.rememberRateValueText
import dev.faizksen.kursor.ui.rememberShortDateText
import dev.faizksen.kursor.ui.rememberShortDateTimeText
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AlertsScreen(viewModel: AlertsViewModel = koinViewModel()) {
    val state by viewModel.screenState.collectAsStateWithLifecycle()

    val listing = state as? AlertsUiState.Listing

    var armed by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.effect.collect { effect ->
            if (effect is AlertsUiEffect.RuleArmed) armed = true
        }
    }

    val access = rememberNotifyAccess(
        needed = listing?.rules?.any { rule -> rule.enabled } == true,
        ask = armed,
    )

    AlertsContent(state = state, access = access, onAction = viewModel::obtainAction)

    if (access.asking) {
        NotifyDialog(onSettings = access.openSettings, onDismiss = access.dismissAsk)
    }
}

@Composable
internal fun AlertsContent(
    state: AlertsUiState,
    access: NotifyAccess,
    onAction: (AlertsUiAction) -> Unit,
) {
    Scaffold(
        containerColor = KursorTheme.colorScheme.background,
        topBar = { RootTopBar(title = stringResource(Res.string.alerts_title)) },
        floatingActionButton = {
            if (state is AlertsUiState.Listing) {
                FloatingActionButton(
                    onClick = { onAction(AlertsUiAction.NewRuleClicked) },
                    shape = RoundedCornerShape(KursorRadius.fab),
                    containerColor = KursorTheme.colorScheme.primary,
                    contentColor = KursorTheme.colorScheme.onPrimary,
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = stringResource(Res.string.alerts_new_rule),
                    )
                }
            }
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (state) {
                AlertsUiState.Loading -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = KursorTheme.colorScheme.primary)
                }

                AlertsUiState.NothingWatched -> Note(
                    text = stringResource(Res.string.alerts_nothing_watched),
                )

                is AlertsUiState.Listing -> Listing(
                    state = state,
                    access = access,
                    onAction = onAction,
                )
            }
        }
    }

    AlertSheet(state = state, onAction = onAction)
}

@Composable
private fun Listing(
    state: AlertsUiState.Listing,
    access: NotifyAccess,
    onAction: (AlertsUiAction) -> Unit,
) {
    LazyColumn(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = KursorDimens.screenHorizontalPadding,
            end = KursorDimens.screenHorizontalPadding,
            bottom = KursorDimens.fabHeight + KursorDimens.sectionSpacing,
        ),
        modifier = Modifier.fillMaxSize(),
    ) {
        if (access.blocked) {
            item { BlockedNote(onClick = access.openSettings) }
        }

        item { SectionHeader(text = stringResource(Res.string.alerts_rules_header)) }

        item {
            if (state.rules.isEmpty()) {
                Card { EmptyRow(text = stringResource(Res.string.alerts_no_rules)) }
            } else {
                Card {
                    state.rules.forEach { rule ->
                        if (rule != state.rules.first()) {
                            HorizontalDivider(color = KursorTheme.colorScheme.outlineVariant)
                        }
                        RuleRow(rule = rule, onAction = onAction)
                    }
                }
            }
        }

        item { SectionHeader(text = stringResource(Res.string.alerts_history_header)) }

        item {
            if (state.fires.isEmpty()) {
                Card { EmptyRow(text = stringResource(Res.string.alerts_no_fires)) }
            }
        }

        if (state.fires.isNotEmpty()) {
            item {
                Card {
                    state.fires.forEach { fire ->
                        if (fire != state.fires.first()) {
                            HorizontalDivider(color = KursorTheme.colorScheme.outlineVariant)
                        }
                        FiredRow(fire = fire)
                    }
                }
            }
        }
    }
}

@Composable
private fun NotifyDialog(onSettings: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = KursorTheme.colorScheme.surface,
        shape = RoundedCornerShape(KursorRadius.card),
        title = {
            Text(
                text = stringResource(Res.string.alerts_ask_title),
                style = KursorTheme.typography.titleLarge,
                color = KursorTheme.colorScheme.onSurface,
            )
        },
        text = {
            Text(
                text = stringResource(Res.string.alerts_ask_text),
                style = KursorTheme.typography.bodyMedium,
                color = KursorTheme.colorScheme.onSurfaceVariant,
            )
        },
        confirmButton = {
            Text(
                text = stringResource(Res.string.alerts_ask_settings),
                style = KursorTextStyles.buttonSmall,
                color = KursorTheme.colorScheme.primary,
                modifier = Modifier
                    .clickable(onClick = onSettings)
                    .padding(
                        horizontal = KursorDimens.quickAmountPaddingHorizontal,
                        vertical = KursorDimens.quickAmountPaddingVertical,
                    ),
            )
        },
        dismissButton = {
            Text(
                text = stringResource(Res.string.alerts_ask_later),
                style = KursorTextStyles.buttonSmall,
                color = KursorTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clickable(onClick = onDismiss)
                    .padding(
                        horizontal = KursorDimens.quickAmountPaddingHorizontal,
                        vertical = KursorDimens.quickAmountPaddingVertical,
                    ),
            )
        },
    )
}

@Composable
private fun BlockedNote(onClick: () -> Unit) {
    Surface(
        color = KursorTheme.colors.staleContainer,
        shape = RoundedCornerShape(KursorRadius.card),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = KursorDimens.sectionHeaderPaddingTop),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(KursorDimens.metaRowSpacing),
            modifier = Modifier.padding(
                horizontal = KursorDimens.cardPaddingHorizontal,
                vertical = KursorDimens.cardPaddingVertical,
            ),
        ) {
            Text(
                text = stringResource(Res.string.alerts_blocked),
                style = KursorTheme.typography.bodyMedium,
                color = KursorTheme.colors.stale,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(Res.string.alerts_blocked_action),
                style = KursorTextStyles.buttonSmall,
                color = KursorTheme.colors.stale,
                modifier = Modifier
                    .clickable(onClick = onClick)
                    .padding(
                        horizontal = KursorDimens.quickAmountPaddingHorizontal,
                        vertical = KursorDimens.quickAmountPaddingVertical,
                    ),
            )
        }
    }
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    Surface(
        color = KursorTheme.colorScheme.surface,
        shape = RoundedCornerShape(KursorRadius.card),
        border = BorderStroke(KursorDimens.hairline, KursorTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = KursorDimens.cardPaddingHorizontal,
                vertical = KursorDimens.metaCardPaddingVertical,
            ),
        ) {
            content()
        }
    }
}

@Composable
private fun RuleRow(rule: AlertRow, onAction: (AlertsUiAction) -> Unit) {
    val faded = if (rule.enabled) 1f else DimmedAlpha

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KursorDimens.metaRowSpacing),
        modifier = Modifier.fillMaxWidth().padding(vertical = KursorDimens.sheetRowPaddingVertical),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(KursorDimens.extremeCardSpacing),
            modifier = Modifier
                .weight(1f)
                .clickable { onAction(AlertsUiAction.RuleClicked(rule.id)) },
        ) {
            Text(
                text = rule.pair.label(),
                style = KursorTheme.typography.titleMedium,
                color = KursorTheme.colorScheme.onSurface.copy(alpha = faded),
            )
            Text(
                text = rule.standing(),
                style = KursorTheme.typography.bodyMedium,
                color = KursorTheme.colorScheme.onSurfaceVariant.copy(alpha = faded),
            )
            Text(
                text = rule.cadence(),
                style = KursorTheme.typography.labelSmall,
                color = KursorTheme.colorScheme.onSurfaceVariant.copy(alpha = faded),
            )

            val badge = rule.badge()

            if (badge != null) {
                Badge(
                    text = badge,
                    waiting = rule.waiting && rule.enabled && rule.lastFiredAt == null,
                    modifier = Modifier.padding(top = KursorDimens.extremeCardSpacing),
                )
            }
        }
        Switch(
            checked = rule.enabled,
            onCheckedChange = { enabled ->
                onAction(AlertsUiAction.RuleToggled(id = rule.id, enabled = enabled))
            },
            colors = SwitchDefaults.colors(
                checkedThumbColor = KursorTheme.colorScheme.onPrimary,
                checkedTrackColor = KursorTheme.colorScheme.primary,
            ),
        )
    }
}

@Composable
private fun Badge(text: String, waiting: Boolean, modifier: Modifier = Modifier) {
    Surface(
        color = if (waiting) {
            KursorTheme.colors.staleContainer
        } else {
            KursorTheme.colorScheme.surfaceVariant
        },
        shape = RoundedCornerShape(KursorRadius.deltaBadge),
        modifier = modifier,
    ) {
        Text(
            text = text,
            style = KursorTheme.typography.labelMedium,
            color = if (waiting) {
                KursorTheme.colors.stale
            } else {
                KursorTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(
                horizontal = BadgePaddingHorizontal,
                vertical = BadgePaddingVertical,
            ),
        )
    }
}

@Composable
private fun FiredRow(fire: FireRow) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KursorDimens.metaRowSpacing),
        modifier = Modifier.fillMaxWidth().padding(vertical = KursorDimens.sheetRowPaddingVertical),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(KursorDimens.extremeCardSpacing),
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = stringResource(
                    when (fire.direction) {
                        AlertDirection.ABOVE -> Res.string.alerts_fire_above
                        AlertDirection.BELOW -> Res.string.alerts_fire_below
                    },
                    fire.pair.label(),
                    rememberRateValueText(fire.threshold),
                ),
                style = KursorTheme.typography.bodyLarge,
                color = KursorTheme.colorScheme.onSurface,
            )
            Text(
                text = rememberShortDateTimeText(fire.firedAt),
                style = KursorTheme.typography.labelSmall,
                color = KursorTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = rememberRateValueText(fire.value),
            style = KursorTheme.typography.titleMedium,
            color = KursorTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun EmptyRow(text: String) {
    Text(
        text = text,
        style = KursorTheme.typography.bodyMedium,
        color = KursorTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = KursorDimens.sheetRowPaddingVertical),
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
            start = KursorDimens.sectionHeaderPaddingBottom,
            top = KursorDimens.sectionHeaderPaddingTop,
            bottom = KursorDimens.sectionHeaderPaddingBottom,
        ),
    )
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
internal fun CurrencyPair.label(): String =
    stringResource(Res.string.alerts_pair_label, base.code, quote.code)

@Composable
private fun AlertRow.standing(): String = stringResource(
    when (direction) {
        AlertDirection.ABOVE -> Res.string.alerts_rule_above
        AlertDirection.BELOW -> Res.string.alerts_rule_below
    },
    rememberRateValueText(threshold),
    provider.key.ifEmpty { stringResource(Res.string.alerts_no_issuer) },
)

@Composable
private fun AlertRow.cadence(): String = stringResource(
    when (mode) {
        AlertMode.ONCE -> Res.string.alerts_row_once
        AlertMode.PAUSE -> Res.string.alerts_row_pause
        AlertMode.REPEAT -> Res.string.alerts_row_repeat
    }
)

@Composable
private fun AlertRow.badge(): String? {
    val fired = lastFiredAt

    if (fired != null) {
        val day = rememberShortDateText(
            fired.toLocalDateTime(TimeZone.currentSystemDefault()).date,
        )

        return stringResource(
            when (mode) {
                AlertMode.ONCE -> Res.string.alerts_badge_fired_once
                AlertMode.PAUSE -> Res.string.alerts_badge_fired_pause
                AlertMode.REPEAT -> Res.string.alerts_badge_fired
            },
            day,
        )
    }

    if (!enabled) return stringResource(Res.string.alerts_badge_off)

    if (waiting) return stringResource(Res.string.alerts_badge_waiting)

    return null
}

private val SectionLetterSpacing = 0.08.sp
private val BadgePaddingHorizontal = 8.dp
private val BadgePaddingVertical = 3.dp
private const val DimmedAlpha = 0.6f

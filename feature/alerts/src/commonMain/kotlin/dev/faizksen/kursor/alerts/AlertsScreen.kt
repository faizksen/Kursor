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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.faizksen.kursor.alerts.resources.Res
import dev.faizksen.kursor.alerts.resources.alerts_fire_above
import dev.faizksen.kursor.alerts.resources.alerts_fire_below
import dev.faizksen.kursor.alerts.resources.alerts_history_header
import dev.faizksen.kursor.alerts.resources.alerts_new_rule
import dev.faizksen.kursor.alerts.resources.alerts_no_fires
import dev.faizksen.kursor.alerts.resources.alerts_no_issuer
import dev.faizksen.kursor.alerts.resources.alerts_no_rules
import dev.faizksen.kursor.alerts.resources.alerts_nothing_watched
import dev.faizksen.kursor.alerts.resources.alerts_pair_label
import dev.faizksen.kursor.alerts.resources.alerts_rule_above
import dev.faizksen.kursor.alerts.resources.alerts_rule_below
import dev.faizksen.kursor.alerts.resources.alerts_rules_header
import dev.faizksen.kursor.alerts.resources.alerts_title
import dev.faizksen.kursor.designsystem.KursorDimens
import dev.faizksen.kursor.designsystem.KursorRadius
import dev.faizksen.kursor.designsystem.KursorTheme
import dev.faizksen.kursor.designsystem.components.RootTopBar
import dev.faizksen.kursor.model.AlertDirection
import dev.faizksen.kursor.model.AlertFire
import dev.faizksen.kursor.model.AlertRule
import dev.faizksen.kursor.model.CurrencyPair
import dev.faizksen.kursor.ui.rememberRateValueText
import dev.faizksen.kursor.ui.rememberShortDateTimeText
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AlertsScreen(viewModel: AlertsViewModel = koinViewModel()) {
    val state by viewModel.screenState.collectAsStateWithLifecycle()

    val listing = state as? AlertsUiState.Listing

    AskToNotify(needed = listing?.rules?.any { rule -> rule.enabled } == true)

    AlertsContent(state = state, onAction = viewModel::obtainAction)
}

@Composable
internal fun AlertsContent(state: AlertsUiState, onAction: (AlertsUiAction) -> Unit) {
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

                is AlertsUiState.Listing -> Listing(state = state, onAction = onAction)
            }
        }
    }

    AlertSheet(state = state, onAction = onAction)
}

@Composable
private fun Listing(state: AlertsUiState.Listing, onAction: (AlertsUiAction) -> Unit) {
    LazyColumn(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = KursorDimens.screenHorizontalPadding,
            end = KursorDimens.screenHorizontalPadding,
            bottom = KursorDimens.fabHeight + KursorDimens.sectionSpacing,
        ),
        modifier = Modifier.fillMaxSize(),
    ) {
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
                        FireRow(fire = fire)
                    }
                }
            }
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
private fun RuleRow(rule: AlertRule, onAction: (AlertsUiAction) -> Unit) {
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
                color = if (rule.enabled) {
                    KursorTheme.colorScheme.onSurface
                } else {
                    KursorTheme.colorScheme.onSurfaceVariant
                },
            )
            Text(
                text = rule.standing(),
                style = KursorTheme.typography.bodyMedium,
                color = KursorTheme.colorScheme.onSurfaceVariant,
            )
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
private fun FireRow(fire: AlertFire) {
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
private fun AlertRule.standing(): String = stringResource(
    when (direction) {
        AlertDirection.ABOVE -> Res.string.alerts_rule_above
        AlertDirection.BELOW -> Res.string.alerts_rule_below
    },
    rememberRateValueText(threshold),
    provider.key.ifEmpty { stringResource(Res.string.alerts_no_issuer) },
)

private val SectionLetterSpacing = 0.08.sp

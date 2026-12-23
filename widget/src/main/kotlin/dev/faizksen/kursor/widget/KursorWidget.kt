package dev.faizksen.kursor.widget

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.fillMaxSize
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import dev.faizksen.kursor.data.RatesRepository
import dev.faizksen.kursor.model.WidgetRate
import dev.faizksen.kursor.model.WidgetSnapshot
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class KursorWidget : GlanceAppWidget(), KoinComponent {

    private val ratesRepository: RatesRepository by inject()

    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = ratesRepository.widgetSnapshot(limit = MaxRows)

        provideContent {
            GlanceTheme {
                if (LocalSize.current.height < WideFrom) {
                    Compact(snapshot = snapshot)
                } else {
                    Wide(snapshot = snapshot)
                }
            }
        }
    }
}

@Composable
private fun Compact(snapshot: WidgetSnapshot) {
    val rate = snapshot.rates.firstOrNull()

    Card {
        if (rate == null) {
            Text(
                text = LocalContext.current.getString(R.string.widget_empty),
                style = TextStyle(fontSize = MetaSize, color = onSurfaceVariant()),
            )

            return@Card
        }

        Row(
            modifier = GlanceModifier.fillMaxWidth().clickable(openPair(rate.watchedPairId)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = rate.pair.label(),
                    style = TextStyle(
                        fontSize = MetaSize,
                        fontWeight = FontWeight.Medium,
                        color = onSurfaceVariant(),
                    ),
                )
                Text(
                    text = rateText(rate.value),
                    style = TextStyle(
                        fontSize = HeadlineSize,
                        fontWeight = FontWeight.Medium,
                        color = GlanceTheme.colors.onSurface,
                    ),
                )
                UpdatedAt(updatedAt = snapshot.updatedAt)
            }
            rate.deltaPercent?.let { percent -> Delta(percent = percent) }
        }
    }
}

@Composable
private fun Wide(snapshot: WidgetSnapshot) {
    Card {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = LocalContext.current.getString(R.string.widget_title),
                    style = TextStyle(
                        fontSize = TitleSize,
                        fontWeight = FontWeight.Bold,
                        color = GlanceTheme.colors.onSurface,
                    ),
                )
                UpdatedAt(updatedAt = snapshot.updatedAt)
            }
            RefreshButton()
        }

        Spacer(modifier = GlanceModifier.size(HeaderGap))

        if (snapshot.rates.isEmpty()) {
            Spacer(modifier = GlanceModifier.size(RowSpacing))
            Text(
                text = LocalContext.current.getString(R.string.widget_empty),
                style = TextStyle(fontSize = MetaSize, color = onSurfaceVariant()),
            )
        }

        LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
            items(snapshot.rates, itemId = { rate -> rate.watchedPairId }) { rate ->
                Column {
                    Spacer(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .height(HairlineHeight)
                            .background(GlanceTheme.colors.outline),
                    )
                    PairRow(rate = rate)
                }
            }
        }
    }
}

@Composable
private fun PairRow(rate: WidgetRate) {
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .padding(vertical = RowSpacing)
            .clickable(openPair(rate.watchedPairId)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = rate.pair.label(),
            style = TextStyle(
                fontSize = TitleSize,
                fontWeight = FontWeight.Bold,
                color = GlanceTheme.colors.onSurface,
            ),
            modifier = GlanceModifier.defaultWeight(),
        )
        Text(
            text = rateText(rate.value),
            style = TextStyle(
                fontSize = ValueSize,
                fontWeight = FontWeight.Medium,
                color = GlanceTheme.colors.onSurface,
            ),
        )
        Spacer(modifier = GlanceModifier.size(DeltaGap))
        rate.deltaPercent?.let { percent -> Delta(percent = percent) }
    }
}

@Composable
private fun RefreshButton() {
    Image(
        provider = ImageProvider(R.drawable.ic_widget_refresh),
        contentDescription = LocalContext.current.getString(R.string.widget_refresh),
        colorFilter = androidx.glance.ColorFilter.tint(onSurfaceVariant()),
        modifier = GlanceModifier
            .size(RefreshSize)
            .cornerRadius(RefreshSize / 2)
            .background(GlanceTheme.colors.surfaceVariant)
            .padding(RefreshPadding)
            .clickable(actionRunCallback<RefreshAction>()),
    )
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(WidgetRadius)
            .background(GlanceTheme.colors.surface)
            .padding(horizontal = CardPaddingHorizontal, vertical = CardPaddingVertical),
    ) {
        content()
    }
}

private fun openPair(watchedPairId: Long) = actionStartActivity(
    Intent(Intent.ACTION_VIEW, Uri.parse("$PairUri$watchedPairId"))
)

internal const val PairUri = "kursor://pair/"
private const val MaxRows = 16
private val WideFrom = 140.dp
private val WidgetRadius = 22.dp
private val CardPaddingHorizontal = 18.dp
private val CardPaddingVertical = 14.dp
private val RowSpacing = 10.dp
private val HairlineHeight = 1.dp
private val RefreshSize = 40.dp
private val RefreshPadding = 9.dp
private val DeltaGap = 8.dp
private val HeaderGap = 10.dp


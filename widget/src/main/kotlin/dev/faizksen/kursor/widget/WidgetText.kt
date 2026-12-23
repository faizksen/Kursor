package dev.faizksen.kursor.widget

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceTheme
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import dev.faizksen.kursor.designsystem.KursorColors
import dev.faizksen.kursor.designsystem.kursorColors
import dev.faizksen.kursor.format.dateTimeFormats
import dev.faizksen.kursor.format.numberFormats
import dev.faizksen.kursor.model.CurrencyPair
import dev.faizksen.kursor.model.Rate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.abs
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

@Composable
internal fun UpdatedAt(updatedAt: Instant?) {
    val context = LocalContext.current

    if (updatedAt == null) {
        Text(
            text = context.getString(R.string.widget_never),
            style = TextStyle(fontSize = MetaSize, color = stale()),
        )

        return
    }

    val stale = Clock.System.now() - updatedAt > StaleAfter

    Text(
        text = context.getString(
            R.string.widget_updated,
            dateTimeFormats.shortTime(
                dateTime = updatedAt.toLocalDateTime(TimeZone.currentSystemDefault()),
                languageTag = context.languageTag(),
            ),
        ),
        style = TextStyle(
            fontSize = MetaSize,
            color = if (stale) stale() else onSurfaceVariant(),
        ),
    )
}

@Composable
internal fun Delta(percent: Double?) {
    val context = LocalContext.current
    val shown = percent ?: 0.0
    val flat = abs(shown) < FlatBelow
    val palette = palette()

    Text(
        text = context.getString(
            when {
                flat -> R.string.widget_delta_flat
                shown > 0 -> R.string.widget_delta_up
                else -> R.string.widget_delta_down
            },
            numberFormats.decimal(
                value = abs(shown),
                languageTag = context.languageTag(),
                fractionDigits = DeltaDigits,
            ),
        ),
        style = TextStyle(
            fontSize = MetaSize,
            fontWeight = FontWeight.Medium,
            color = when {
                flat -> onSurfaceVariant()
                shown > 0 -> ColorProvider(palette.rateUp)
                else -> ColorProvider(palette.rateDown)
            },
        ),
        modifier = GlanceModifier
            .cornerRadius(DeltaRadius)
            .background(
                when {
                    flat -> GlanceTheme.colors.surfaceVariant
                    shown > 0 -> ColorProvider(palette.rateUpContainer)
                    else -> ColorProvider(palette.rateDownContainer)
                }
            )
            .padding(horizontal = DeltaPaddingHorizontal, vertical = DeltaPaddingVertical),
    )
}

@Composable
internal fun rateText(value: Rate): String = numberFormats.rate(
    value = value,
    languageTag = LocalContext.current.languageTag(),
    minimumFractionDigits = MinimumFractionDigits,
    maximumFractionDigits = MaximumFractionDigits,
)

@Composable
internal fun CurrencyPair.label(): String = "${base.code} / ${quote.code}"

@Composable
internal fun onSurfaceVariant() = GlanceTheme.colors.onSurfaceVariant

@Composable
internal fun palette(): KursorColors = kursorColors(dark = LocalContext.current.isDark())

internal fun Context.isDark(): Boolean =
    resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
        Configuration.UI_MODE_NIGHT_YES

internal fun Context.languageTag(): String =
    resources.configuration.locales[0].toLanguageTag()

@Composable
internal fun stale() = ColorProvider(palette().stale)

internal val MetaSize: TextUnit = 11.5.sp
internal val TitleSize: TextUnit = 16.sp
internal val ValueSize: TextUnit = 17.sp
internal val HeadlineSize: TextUnit = 28.sp

private val StaleAfter = 24.hours
private const val FlatBelow = 0.005
private const val DeltaDigits = 2
private const val MinimumFractionDigits = 2
private const val MaximumFractionDigits = 5
private val DeltaRadius = 6.dp
private val DeltaPaddingHorizontal = 8.dp
private val DeltaPaddingVertical = 3.dp

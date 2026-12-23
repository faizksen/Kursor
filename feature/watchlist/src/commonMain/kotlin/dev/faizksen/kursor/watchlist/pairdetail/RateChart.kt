package dev.faizksen.kursor.watchlist.pairdetail

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import dev.faizksen.kursor.designsystem.KursorAlpha
import dev.faizksen.kursor.designsystem.KursorDimens
import dev.faizksen.kursor.designsystem.KursorTheme
import dev.faizksen.kursor.format.numberFormats
import dev.faizksen.kursor.model.PairHistory
import dev.faizksen.kursor.model.PublishCadence
import dev.faizksen.kursor.model.RatePoint
import dev.faizksen.kursor.watchlist.resources.Res
import dev.faizksen.kursor.watchlist.resources.pair_detail_chart_no_data
import kotlinx.datetime.LocalDate
import kotlin.math.abs
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun RateChart(
    history: PairHistory,
    cadence: PublishCadence,
    quiet: Boolean,
    today: LocalDate,
    height: Dp,
    description: String,
    scrubbed: RatePoint?,
    onScrubChange: (RatePoint?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = remember(history, cadence, quiet, today) {
        chartShapeOf(history = history, cadence = cadence, today = today, quiet = quiet)
    } ?: return

    val lineColor = KursorTheme.colorScheme.primary
    val gridColor = KursorTheme.colorScheme.outlineVariant
    val tailColor = KursorTheme.colorScheme.outline
    val markerStrokeColor = KursorTheme.colorScheme.background
    val scrubColor = KursorTheme.colorScheme.onSurface

    Row(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(height)
                .semantics { contentDescription = description }
                .pointerInput(shape) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)

                        onScrubChange(shape.pointNearest(down.position.x, size.width))
                        down.consume()

                        var pressed = true

                        while (pressed) {
                            val event = awaitPointerEvent()

                            event.changes.forEach { change ->
                                if (change.pressed) {
                                    onScrubChange(
                                        shape.pointNearest(change.position.x, size.width),
                                    )
                                    change.consume()
                                }
                            }

                            pressed = event.changes.any { change -> change.pressed }
                        }

                        onScrubChange(null)
                    }
                },
        ) {
            val noDataText = stringResource(Res.string.pair_detail_chart_no_data)

            Canvas(modifier = Modifier.fillMaxWidth().height(height)) {
                shape.gridLines.forEach { line ->
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, line.y * size.height),
                        end = Offset(size.width, line.y * size.height),
                        strokeWidth = KursorDimens.chartGridLineWidth.toPx(),
                    )
                }

                shape.tailStart?.let { tailStart ->
                    drawTail(tailStart = tailStart, color = tailColor)
                }

                drawArea(shape = shape, color = lineColor)
                drawSeries(shape = shape, color = lineColor)

                val placed = scrubbed?.let { point ->
                    shape.points.firstOrNull { candidate -> candidate.point == point }
                }

                if (placed == null) {
                    val last = shape.points.last()

                    drawMarker(
                        center = Offset(last.x * size.width, last.y * size.height),
                        radius = KursorDimens.chartEndMarkerRadius.toPx(),
                        color = lineColor,
                        ringColor = markerStrokeColor,
                    )
                } else {
                    drawLine(
                        color = scrubColor,
                        start = Offset(placed.x * size.width, 0f),
                        end = Offset(placed.x * size.width, size.height),
                        strokeWidth = KursorDimens.chartScrubWidth.toPx(),
                    )
                    drawMarker(
                        center = Offset(placed.x * size.width, placed.y * size.height),
                        radius = KursorDimens.chartPointMarkerRadius.toPx(),
                        color = lineColor,
                        ringColor = markerStrokeColor,
                    )
                }
            }

            if (shape.tailStart != null) {
                Text(
                    text = noDataText,
                    style = KursorTheme.typography.labelSmall,
                    color = KursorTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.BottomEnd),
                )
            }
        }

        Spacer(modifier = Modifier.width(KursorDimens.chartLabelGutterPadding))

        GridLabels(lines = shape.gridLines, height = height)
    }
}

@Composable
private fun GridLabels(lines: List<ChartGridLine>, height: Dp) {
    val languageTag = LocalLocale.current.toLanguageTag()
    val density = LocalDensity.current
    var labelHeight by remember { mutableStateOf(0) }

    Box(modifier = Modifier.height(height)) {
        lines.forEach { line ->
            Text(
                text = remember(line, languageTag) {
                    numberFormats.decimal(
                        value = line.value,
                        languageTag = languageTag,
                        fractionDigits = line.fractionDigits,
                    )
                },
                style = KursorTheme.typography.labelSmall,
                color = KursorTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset {
                        IntOffset(
                            x = 0,
                            y = with(density) {
                                (height.toPx() * line.y - labelHeight / 2).roundToInt()
                            },
                        )
                    }
                    .onSizeChanged { size -> labelHeight = size.height },
            )
        }
    }
}

private fun DrawScope.drawMarker(
    center: Offset,
    radius: Float,
    color: Color,
    ringColor: Color,
) {
    val ring = KursorDimens.chartMarkerStroke.toPx()

    drawCircle(color = color, radius = radius, center = center)
    drawCircle(
        color = ringColor,
        radius = radius + ring / 2,
        center = center,
        style = Stroke(width = ring),
    )
}

private fun DrawScope.drawArea(shape: ChartShape, color: Color) {
    val path = Path()
    val first = shape.points.first()
    val last = shape.points.last()

    path.moveTo(first.x * size.width, first.y * size.height)
    shape.points.drop(1).forEach { placed ->
        path.lineTo(placed.x * size.width, placed.y * size.height)
    }
    path.lineTo(last.x * size.width, size.height)
    path.lineTo(first.x * size.width, size.height)
    path.close()

    drawPath(path = path, color = color, alpha = KursorAlpha.chartArea)
}

private fun DrawScope.drawSeries(shape: ChartShape, color: Color) {
    val solid = Path()
    val dashed = Path()

    shape.points.forEachIndexed { index, placed ->
        val x = placed.x * size.width
        val y = placed.y * size.height

        if (index == 0) {
            solid.moveTo(x, y)
            return@forEachIndexed
        }

        val previous = shape.points[index - 1]

        if (placed.afterGap) {
            dashed.moveTo(previous.x * size.width, previous.y * size.height)
            dashed.lineTo(x, y)
            solid.moveTo(x, y)
        } else {
            solid.lineTo(x, y)
        }
    }

    drawPath(
        path = solid,
        color = color,
        style = Stroke(width = KursorDimens.chartLineWidth.toPx(), cap = StrokeCap.Round),
    )
    drawPath(
        path = dashed,
        color = color,
        alpha = KursorAlpha.chartGap,
        style = Stroke(
            width = KursorDimens.chartLineWidth.toPx(),
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(
                floatArrayOf(
                    KursorDimens.chartGapDashOn.toPx(),
                    KursorDimens.chartGapDashOff.toPx(),
                ),
            ),
        ),
    )
}

private fun DrawScope.drawTail(tailStart: Float, color: Color) {
    val left = tailStart * size.width
    if (left >= size.width) return

    drawLine(
        color = color,
        start = Offset(left, 0f),
        end = Offset(left, size.height),
        strokeWidth = KursorDimens.chartGridLineWidth.toPx(),
        pathEffect = PathEffect.dashPathEffect(
            floatArrayOf(
                KursorDimens.chartGapDashOn.toPx(),
                KursorDimens.chartGapDashOff.toPx(),
            ),
        ),
    )

    clipRect(left = left, top = 0f, right = size.width, bottom = size.height) {
        var offset = left - size.height
        val stroke = KursorDimens.chartGridLineWidth.toPx()

        while (offset < size.width) {
            drawLine(
                color = color,
                start = Offset(offset, size.height),
                end = Offset(offset + size.height, 0f),
                strokeWidth = stroke,
                alpha = KursorAlpha.chartTailHatch,
            )
            offset += HatchSpacing
        }
    }
}

private fun ChartShape.pointNearest(x: Float, width: Int): RatePoint? {
    if (width <= 0) return null

    val fraction = (x / width).coerceIn(0f, 1f)

    return points.minByOrNull { placed -> abs(placed.x - fraction) }?.point
}

private const val HatchSpacing = 18f

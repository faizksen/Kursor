package dev.faizksen.kursor.model

enum class HistoryPeriod(val days: Int) {
    MONTH(30),
    QUARTER(90),
    YEAR(365),
}

data class RateChange(
    val from: RatePoint,
    val to: RatePoint,
) {
    val absolute: Rate
        get() = Rate(to.value.units - from.value.units)

    val percent: Double
        get() = if (from.value.units == 0L) {
            0.0
        } else {
            (to.value.units - from.value.units).toDouble() / from.value.units * 100
        }
}

data class PairHistory(
    val period: HistoryPeriod,
    val points: List<RatePoint>,
    val shortened: Boolean,
    val overPeriod: RateChange?,
    val sincePreviousPublication: RateChange?,
    val minimum: RatePoint?,
    val maximum: RatePoint?,
) {
    val hasLine: Boolean get() = points.size > 1
}

package dev.faizksen.kursor.model

enum class SyncInterval(val hours: Int) {
    H3(3),
    H6(6),
    H12(12),
    H24(24),
}

enum class ThemeChoice {
    SYSTEM,
    LIGHT,
    DARK,
}

data class AppSettings(
    val baseCurrency: CurrencyCode,
    val syncInterval: SyncInterval,
    val wifiOnly: Boolean,
    val sparesBattery: Boolean,
    val historyDepth: HistoryPeriod,
    val theme: ThemeChoice,
) {
    companion object {
        val Default = AppSettings(
            baseCurrency = CurrencyCode("EUR"),
            syncInterval = SyncInterval.H6,
            wifiOnly = false,
            sparesBattery = true,
            historyDepth = HistoryPeriod.YEAR,
            theme = ThemeChoice.SYSTEM,
        )
    }
}

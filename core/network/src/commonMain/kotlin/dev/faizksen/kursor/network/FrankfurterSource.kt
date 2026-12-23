package dev.faizksen.kursor.network

import dev.faizksen.kursor.model.CurrencyCode
import dev.faizksen.kursor.model.CurrencyPair
import dev.faizksen.kursor.model.ProviderKey
import dev.faizksen.kursor.model.Rate
import dev.faizksen.kursor.model.SourceId
import dev.faizksen.kursor.network.dto.FrankfurterRateDto
import dev.faizksen.kursor.network.model.RemoteRate
import dev.faizksen.kursor.network.model.RemoteSourceException
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import kotlinx.datetime.LocalDate

internal class FrankfurterSource(
    private val httpClient: HttpClient,
): RatesRemoteSource {
    override val id: SourceId
        get() = SourceId.FRANKFURTER

    override suspend fun latest(
        provider: ProviderKey?,
        pairs: List<CurrencyPair>,
    ): List<RemoteRate> = fetch(provider, pairs) {}

    override suspend fun range(
        provider: ProviderKey?,
        pairs: List<CurrencyPair>,
        from: LocalDate,
        to: LocalDate,
    ): List<RemoteRate> = fetch(provider, pairs) {
        parameter(FROM_PARAM, from.toString())
        parameter(TO_PARAM, to.toString())
    }

    private suspend fun fetch(
        provider: ProviderKey?,
        pairs: List<CurrencyPair>,
        window: HttpRequestBuilder.() -> Unit,
    ): List<RemoteRate> = pairs.groupBy(
        keySelector = { it.base },
        valueTransform = { it.quote }
    ).flatMap { (base, quotes) ->
        remoteCall {
            httpClient.get(ratesPath(provider)) {
                parameter(BASE_PARAM, base.code)
                parameter(QUOTES_PARAM, quotes.toQueryParam())
                window()
            }
                .body<List<FrankfurterRateDto>>()
                .map(FrankfurterRateDto::toRemoteRate)
        }
    }
}

internal fun Collection<CurrencyCode>.toQueryParam(): String = joinToString(",") { it.code }

internal fun FrankfurterRateDto.toRemoteRate(): RemoteRate = try {
    RemoteRate(
        base = CurrencyCode(base),
        quote = CurrencyCode(quote),
        date = LocalDate.parse(date),
        value = Rate.ofDouble(rate),
    )
} catch (e: IllegalArgumentException) {
    throw RemoteSourceException.Malformed(e)
}

internal fun ratesPath(provider: ProviderKey?): String =
    if (provider == null) RATES_PATH else "$PROVIDERS_PATH/${provider.key}/$RATES_PATH"

private const val RATES_PATH = "rates"
private const val PROVIDERS_PATH = "providers"
private const val BASE_PARAM = "base"
private const val QUOTES_PARAM = "quotes"
private const val FROM_PARAM = "from"
private const val TO_PARAM = "to"

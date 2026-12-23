package dev.faizksen.kursor.network

import dev.faizksen.kursor.model.CurrencyCode
import dev.faizksen.kursor.model.CurrencyPair
import dev.faizksen.kursor.model.Rate
import dev.faizksen.kursor.network.model.RemoteSourceException
import dev.faizksen.kursor.network.util.JsonCreator
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.url
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds

class FrankfurterSourceTest {

    private val queued = mutableListOf<Pair<HttpStatusCode, String>>()

    private val engine = MockEngine {
        val (status, body) = queued.removeAt(0)
        respond(
            content = body,
            status = status,
            headers = headersOf(
                HttpHeaders.ContentType to listOf(ContentType.Application.Json.toString()),
                HttpHeaders.RetryAfter to listOfNotNull(retryAfter),
            ),
        )
    }

    private var retryAfter: String? = null

    private val source = FrankfurterSource(
        HttpClient(engine) {
            expectSuccess = true
            defaultRequest { url(BASE_URL) }
            install(ContentNegotiation) { json(JsonCreator.create()) }
        }
    )

    private fun enqueue(code: Int, body: String) {
        queued += HttpStatusCode.fromValue(code) to body
    }

    @Test
    fun mapsResponseToRemoteRates() = runTest {
        enqueue(200, EUR_RESPONSE)

        val result = source.latest(provider = null, pairs = listOf(EUR_PLN))

        assertEquals(1, result.size)
        assertEquals(CurrencyCode("EUR"), result[0].base)
        assertEquals(CurrencyCode("PLN"), result[0].quote)
        assertEquals(LocalDate(2026, 9, 5), result[0].date)
        assertEquals(Rate.parse("4.3244"), result[0].value)
    }

    @Test
    fun sendsTheWindowOfADatedRequest() = runTest {
        enqueue(200, RANGE_RESPONSE)

        source.range(
            provider = null,
            pairs = listOf(EUR_PLN),
            from = LocalDate(2026, 11, 30),
            to = LocalDate(2026, 12, 4),
        )

        val parameters = engine.requestHistory.single().url.parameters
        assertEquals("EUR", parameters["base"])
        assertEquals("PLN", parameters["quotes"])
        assertEquals("2026-11-30", parameters["from"])
        assertEquals("2026-12-04", parameters["to"])
    }

    @Test
    fun keepsADatedRateThatPrecedesTheRequestedWindow() = runTest {
        enqueue(200, RANGE_RESPONSE)

        val result = source.range(
            provider = null,
            pairs = listOf(EUR_PLN),
            from = LocalDate(2026, 11, 30),
            to = LocalDate(2026, 12, 4),
        )

        assertEquals(
            listOf(LocalDate(2026, 11, 27), LocalDate(2026, 12, 1), LocalDate(2026, 12, 4)),
            result.map { rate -> rate.date },
        )
        assertEquals(Rate.parse("4.2718"), result.last().value)
    }

    @Test
    fun sendsNoWindowForTheLatestRates() = runTest {
        enqueue(200, EUR_RESPONSE)

        source.latest(provider = null, pairs = listOf(EUR_PLN))

        val parameters = engine.requestHistory.single().url.parameters
        assertNull(parameters["from"])
        assertNull(parameters["to"])
    }

    @Test
    fun sendsBaseAndCommaSeparatedQuotes() = runTest {
        enqueue(200, EUR_RESPONSE)

        source.latest(provider = null, pairs = listOf(EUR_PLN, EUR_USD))

        val parameters = engine.requestHistory.single().url.parameters
        assertEquals("EUR", parameters["base"])
        assertEquals("PLN,USD", parameters["quotes"])
    }

    @Test
    fun groupsPairsByBaseIntoSeparateRequests() = runTest {
        enqueue(200, EUR_RESPONSE)
        enqueue(200, USD_RESPONSE)

        val result = source.latest(provider = null, pairs = listOf(EUR_PLN, USD_EUR))

        assertEquals(2, engine.requestHistory.size)
        assertEquals("EUR", engine.requestHistory[0].url.parameters["base"])
        assertEquals("USD", engine.requestHistory[1].url.parameters["base"])
        assertEquals(2, result.size)
    }

    @Test
    fun reportsTooManyRequestsAsRateLimitedWithRetryAfter() = runTest {
        enqueue(429, "")
        retryAfter = "3600"

        val failure = assertFailsWith<RemoteSourceException.RateLimited> {
            source.latest(provider = null, pairs = listOf(EUR_PLN))
        }

        assertEquals(3600.seconds, failure.retryAfter)
    }

    @Test
    fun reportsTooManyRequestsWithoutRetryAfter() = runTest {
        enqueue(429, "")

        val failure = assertFailsWith<RemoteSourceException.RateLimited> {
            source.latest(provider = null, pairs = listOf(EUR_PLN))
        }

        assertNull(failure.retryAfter)
    }

    @Test
    fun reportsServerErrorWithItsStatus() = runTest {
        enqueue(500, "")

        val failure = assertFailsWith<RemoteSourceException.ServerError> {
            source.latest(provider = null, pairs = listOf(EUR_PLN))
        }

        assertEquals(500, failure.status)
    }

    @Test
    fun reportsOtherStatusesAsRejected() = runTest {
        enqueue(404, "")

        val failure = assertFailsWith<RemoteSourceException.Rejected> {
            source.latest(provider = null, pairs = listOf(EUR_PLN))
        }

        assertEquals(404, failure.status)
    }

    @Test
    fun reportsUnreadableBodyAsMalformed() = runTest {
        enqueue(200, "{\"not\":\"an array\"}")

        assertFailsWith<RemoteSourceException.Malformed> { source.latest(provider = null, pairs = listOf(EUR_PLN)) }
    }

    companion object {
        private const val BASE_URL = "https://api.frankfurter.dev/v2/"

        private val EUR_PLN = CurrencyPair(CurrencyCode("EUR"), CurrencyCode("PLN"))
        private val EUR_USD = CurrencyPair(CurrencyCode("EUR"), CurrencyCode("USD"))
        private val USD_EUR = CurrencyPair(CurrencyCode("USD"), CurrencyCode("EUR"))

        private const val EUR_RESPONSE = """
            [{"date":"2026-09-05","base":"EUR","quote":"PLN","rate":4.3244}]
        """
        private const val RANGE_RESPONSE = """
            [{"date":"2026-11-27","base":"EUR","quote":"PLN","rate":4.3008},
             {"date":"2026-12-01","base":"EUR","quote":"PLN","rate":4.2896},
             {"date":"2026-12-04","base":"EUR","quote":"PLN","rate":4.2718}]
        """
        private const val USD_RESPONSE = """
            [{"date":"2026-09-07","base":"USD","quote":"EUR","rate":0.8603}]
        """
    }
}

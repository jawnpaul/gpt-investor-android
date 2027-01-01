package com.thejawnpaul.gptinvestor.features.practice.data

import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.features.practice.data.remote.CheckInAnswerRequest
import com.thejawnpaul.gptinvestor.features.practice.data.remote.PracticeApiService
import com.thejawnpaul.gptinvestor.features.practice.data.remote.RealMoneyShownRequest
import com.thejawnpaul.gptinvestor.features.practice.data.remote.SaveReasonRequest
import com.thejawnpaul.gptinvestor.features.practice.data.remote.toRemote
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderRequest
import com.thejawnpaul.gptinvestor.features.practice.domain.model.RealMoneyAnswer
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Test

class PracticeApiServiceTest {
    private val sent = mutableListOf<String>()
    private var status = HttpStatusCode.InternalServerError
    private var reply = "{}"
    private val api = PracticeApiService(
        HttpClient(
            MockEngine { request ->
                sent += Json.parseToJsonElement(request.body.toByteArray().decodeToString()).toString()
                respond(reply, status, headersOf(HttpHeaders.ContentType, "application/json"))
            }
        ) {
            expectSuccess = false
            install(ContentNegotiation) {
                json(
                    Json {
                        ignoreUnknownKeys = true
                        prettyPrint = true
                        isLenient = true
                        encodeDefaults = true
                    }
                )
            }
            defaultRequest { contentType(ContentType.Application.Json) }
        }
    )

    @Test
    fun `should send a buy as an amount and a sell as shares, with only the reason that was picked`() = runTest {
        val orders = listOf(
            OrderRequest.Buy("AAPL", 2500, reasonId = "dividends"),
            OrderRequest.Buy("AAPL", 2500),
            OrderRequest.Sell("AAPL", "0.1")
        ).map { it.toRemote() }
        val expected = listOf(
            """{"ticker":"AAPL","side":"buy","amount":2500,"reason":"dividends"}""",
            """{"ticker":"AAPL","side":"buy","amount":2500}""",
            """{"ticker":"AAPL","side":"sell","shares":"0.1"}"""
        )

        orders.forEach { api.preview(it) }
        orders.forEach { api.placeOrder(it, "key") }

        assertThat(sent).containsExactlyElementsIn(expected + expected).inOrder()
    }

    @Test
    fun `should send null to clear a reason`() = runTest {
        api.saveReason("AAPL", SaveReasonRequest("dividends"))
        api.saveReason("AAPL", SaveReasonRequest(null))

        assertThat(sent).containsExactly("""{"reason":"dividends"}""", """{"reason":null}""").inOrder()
    }

    @Test
    fun `should send a check-in reason only when there is one`() = runTest {
        api.answerCheckIn("JNJ", CheckInAnswerRequest("still_true"))
        api.answerCheckIn("JNJ", CheckInAnswerRequest("changed", "growth"))

        assertThat(sent).containsExactly(
            """{"answer":"still_true"}""",
            """{"answer":"changed","reason":"growth"}"""
        ).inOrder()
    }

    @Test
    fun `should send only what was answered`() = runTest {
        listOf(
            RealMoneyAnswer(wouldTrade = false),
            RealMoneyAnswer(wouldTrade = true, amount = "0-100"),
            RealMoneyAnswer(market = "other", country = "UA"),
            RealMoneyAnswer(notify = true)
        ).forEach { api.saveRealMoneyAnswer(it.toRemote()) }

        assertThat(sent).containsExactly(
            """{"answer":"no"}""",
            """{"answer":"yes","amount":"0-100"}""",
            """{"market":"other","country":"UA"}""",
            """{"notify":true}"""
        ).inOrder()
    }

    @Test
    fun `should accept any reply when nothing in it is used`() = runTest {
        status = HttpStatusCode.OK
        listOf("""{"answer": "yes", "market": null}""", "{}", "").forEach { body ->
            reply = body

            val shown = api.markRealMoneyShown(RealMoneyShownRequest("o3"))
            val answered = api.saveRealMoneyAnswer(RealMoneyAnswer(notify = true).toRemote())

            assertThat(shown.isSuccessful).isTrue()
            assertThat(shown.body).isEqualTo(Unit)
            assertThat(answered.body).isEqualTo(Unit)
        }
        assertThat(sent.first()).isEqualTo("""{"order_id":"o3"}""")
    }
}

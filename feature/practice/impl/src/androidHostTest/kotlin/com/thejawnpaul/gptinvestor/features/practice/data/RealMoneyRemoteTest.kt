package com.thejawnpaul.gptinvestor.features.practice.data

import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.core.api.KtorResponse
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.core.preferences.AppPreferences
import com.thejawnpaul.gptinvestor.features.practice.data.remote.OrderResponse
import com.thejawnpaul.gptinvestor.features.practice.data.remote.PracticeApiService
import com.thejawnpaul.gptinvestor.features.practice.data.remote.SupportedCountriesResponse
import com.thejawnpaul.gptinvestor.features.practice.data.remote.toBody
import com.thejawnpaul.gptinvestor.features.practice.data.remote.toDomain
import com.thejawnpaul.gptinvestor.features.practice.data.repository.PracticeRepository
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderRequest
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PlacedOrder
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeFailure
import com.thejawnpaul.gptinvestor.features.practice.domain.model.RealMoneyAmount
import com.thejawnpaul.gptinvestor.features.practice.domain.model.RealMoneyAnswer
import com.thejawnpaul.gptinvestor.features.practice.domain.model.RealMoneyAsk
import com.thejawnpaul.gptinvestor.features.practice.domain.model.RealMoneyCountry
import com.thejawnpaul.gptinvestor.features.practice.domain.model.RealMoneyMarket
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Test

class RealMoneyRemoteTest {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }
    private val api = mockk<PracticeApiService>()
    private val preferences = mockk<AppPreferences> { every { userId } returns flowOf("user-1") }
    private val repository = PracticeRepository(api, preferences)

    private suspend fun place(askField: String): PlacedOrder {
        val body = json.decodeFromString<OrderResponse>(
            """{"order": {"id": "o3", "ticker": "JNJ", "market": "US", "side": "buy", "status": "filled"}$askField}"""
        )
        coEvery { api.placeOrder(any(), "k") } returns ok(body)
        return (repository.placeOrder(OrderRequest.Buy("JNJ", 50_000), "k").first() as Either.Right).b
    }

    private fun <T> ok(body: T) = KtorResponse(isSuccessful = true, body = body, errorBody = null, code = 200)

    @Test
    fun `should read the markets and amounts when the order response asks`() = runTest {
        val placed = place(
            """, "real_money_ask": {"markets": [
              {"id": "PK", "name": "Pakistan · PSX", "place": "Pakistan", "currency": "PKR", "symbol": "Rs",
               "amounts": [{"id": "0-25000", "label": "Under Rs 25,000"}, {"id": "not_sure", "label": "Not sure yet"}]},
              {"id": "other", "name": "Somewhere else", "currency": null, "symbol": null, "amounts": []}
            ]}"""
        )

        assertThat(placed.realMoneyAsk).isEqualTo(
            RealMoneyAsk(
                listOf(
                    RealMoneyMarket(
                        id = "PK",
                        name = "Pakistan · PSX",
                        amounts = listOf(
                            RealMoneyAmount("0-25000", "Under Rs 25,000"),
                            RealMoneyAmount("not_sure", "Not sure yet")
                        ),
                        place = "Pakistan"
                    ),
                    RealMoneyMarket(id = "other", name = "Somewhere else", amounts = emptyList())
                )
            )
        )
    }

    @Test
    fun `should not ask when the field is missing or null`() = runTest {
        assertThat(place("").realMoneyAsk).isNull()
        assertThat(place(""", "real_money_ask": null""").realMoneyAsk).isNull()
    }

    @Test
    fun `should still place the order when the ask can't be read`() = runTest {
        val placed = place(""", "real_money_ask": {"markets": "soon"}""")

        assertThat(placed.order.id).isEqualTo("o3")
        assertThat(placed.realMoneyAsk).isNull()
    }

    @Test
    fun `should give each country the amounts of its currency, in the server's order`() {
        val countries = json.decodeFromString<SupportedCountriesResponse>(
            """
            {"countries": [
              {"code": "UA", "name": "Ukraine", "place": "Ukraine", "currency": "UAH", "symbol": "₴"},
              {"code": "AX", "name": "Åland Islands", "currency": "EUR", "symbol": "€"},
              {"code": "XX", "name": "Nowhere", "currency": "XXX", "symbol": "¤"}
             ],
             "currencies": [
              {"code": "EUR", "symbol": "€", "amounts": [{"id": "0-100", "label": "Under €100"}]},
              {"code": "UAH", "symbol": "₴", "amounts": [{"id": "0-4000", "label": "Under ₴4,000"}]}
             ]}
            """.trimIndent()
        ).toDomain()

        assertThat(countries).containsExactly(
            RealMoneyCountry("UA", "Ukraine", listOf(RealMoneyAmount("0-4000", "Under ₴4,000")), "Ukraine"),
            RealMoneyCountry("AX", "Åland Islands", listOf(RealMoneyAmount("0-100", "Under €100")))
        ).inOrder()
    }

    @Test
    fun `should send only what was answered`() {
        assertThat(RealMoneyAnswer(wouldTrade = false).toBody().toString()).isEqualTo("""{"answer":"no"}""")
        assertThat(RealMoneyAnswer(market = "other", country = "UA").toBody().toString())
            .isEqualTo("""{"market":"other","country":"UA"}""")
        assertThat(RealMoneyAnswer(notify = true).toBody().toString()).isEqualTo("""{"notify":true}""")
    }

    @Test
    fun `should send the order id when the question is shown`() = runTest {
        coEvery { api.markRealMoneyShown(any()) } returns ok(json.decodeFromString("{}"))

        assertThat(repository.markRealMoneyAskShown("o3")).isEqualTo(Either.Right(Unit))
        coVerify { api.markRealMoneyShown(match { it.toString() == """{"order_id":"o3"}""" }) }
    }

    @Test
    fun `should map a rejected answer and a lost connection`() = runTest {
        coEvery { api.saveRealMoneyAnswer(any()) } returns KtorResponse(
            isSuccessful = false,
            body = null,
            errorBody = """{"error": "invalid_answer", "message": "Bad value."}""",
            code = 400
        )
        assertThat(repository.saveRealMoneyAnswer(RealMoneyAnswer(market = "PK")))
            .isEqualTo(Either.Left(PracticeFailure.InvalidAnswer))

        coEvery { api.saveRealMoneyAnswer(any()) } throws IOException()
        assertThat(repository.saveRealMoneyAnswer(RealMoneyAnswer(market = "PK")))
            .isEqualTo(Either.Left(Failure.NetworkConnection))
    }
}

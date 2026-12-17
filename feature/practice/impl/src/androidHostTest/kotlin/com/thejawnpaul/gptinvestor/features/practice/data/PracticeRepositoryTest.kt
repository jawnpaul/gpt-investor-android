package com.thejawnpaul.gptinvestor.features.practice.data

import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.core.api.KtorResponse
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.core.preferences.AppPreferences
import com.thejawnpaul.gptinvestor.features.practice.data.remote.AccountRemote
import com.thejawnpaul.gptinvestor.features.practice.data.remote.AccountResponse
import com.thejawnpaul.gptinvestor.features.practice.data.remote.MoneyRemote
import com.thejawnpaul.gptinvestor.features.practice.data.remote.OrderRemote
import com.thejawnpaul.gptinvestor.features.practice.data.remote.OrderResponse
import com.thejawnpaul.gptinvestor.features.practice.data.remote.PracticeApiService
import com.thejawnpaul.gptinvestor.features.practice.data.remote.ValuationRemote
import com.thejawnpaul.gptinvestor.features.practice.data.repository.PracticeRepository
import com.thejawnpaul.gptinvestor.features.practice.domain.model.Money
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderRequest
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PlacedOrder
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeFailure
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test

class PracticeRepositoryTest {
    private val userId = MutableStateFlow<String?>("user-1")
    private val api = mockk<PracticeApiService>()
    private val preferences = mockk<AppPreferences> {
        every { this@mockk.userId } returns this@PracticeRepositoryTest.userId
    }
    private val repository = PracticeRepository(api, preferences)
    private val buy = OrderRequest.Buy("AAPL", 2500)

    private fun usd(amount: Long) = MoneyRemote(amount, "USD")

    private fun account(cash: Long) = AccountRemote(
        startingCash = usd(1_000_000),
        cash = usd(cash),
        heldCash = usd(0),
        valuation = ValuationRemote(total = usd(cash), gain = usd(0))
    )

    private fun order(id: String) =
        OrderRemote(id = id, ticker = "AAPL", market = "US", side = "buy", status = "filled")

    private fun <T> ok(body: T) = KtorResponse(isSuccessful = true, body = body, errorBody = null, code = 200)

    private fun <T> error(code: Int, body: String) =
        KtorResponse<T>(isSuccessful = false, body = null, errorBody = body, code = code)

    @Test
    fun `should map insufficient cash with what is available`() = runTest {
        coEvery { api.placeOrder(any(), "k") } returns error(
            400,
            """{"error": "insufficient_cash", "message": "Not enough.", "available": {"amount": 982500, "currency": "USD"}}"""
        )

        val result = repository.placeOrder(buy, "k").first()

        assertThat(result).isEqualTo(Either.Left(PracticeFailure.InsufficientCash(Money(982500, "USD"))))
    }

    @Test
    fun `should map insufficient shares with the shares held`() = runTest {
        coEvery { api.placeOrder(any(), "k") } returns error(
            400,
            """{"error": "insufficient_shares", "message": "Not enough.", "available": 0.307512}"""
        )

        val result = repository.placeOrder(OrderRequest.Sell("AAPL", "1"), "k").first()

        assertThat(result).isEqualTo(Either.Left(PracticeFailure.InsufficientShares("0.307512")))
    }

    @Test
    fun `should map a guest to sign up required`() = runTest {
        coEvery { api.getAccount() } returns error(403, """{"error": "sign_up_required", "message": "Sign up."}""")

        assertThat(repository.refreshAccount().first()).isEqualTo(Either.Left(PracticeFailure.SignUpRequired))
    }

    @Test
    fun `should map an unknown error code to a server error`() = runTest {
        coEvery { api.getAccount() } returns error(500, "<html>oops</html>")

        assertThat(repository.refreshAccount().first()).isEqualTo(Either.Left(Failure.ServerError))
    }

    @Test
    fun `should map a thrown exception to a network failure`() = runTest {
        coEvery { api.getAccount() } throws IOException()

        assertThat(repository.refreshAccount().first()).isEqualTo(Either.Left(Failure.NetworkConnection))
    }

    @Test
    fun `should show the account the order response returns`() = runTest {
        coEvery { api.placeOrder(any(), "k") } returns ok(OrderResponse(order("o1"), account(997_500)))

        repository.placeOrder(buy, "k").first()

        assertThat(repository.account.first()?.cash).isEqualTo(Money(997_500, "USD"))
        coVerify(exactly = 0) { api.getAccount() }
    }

    @Test
    fun `should return the original order and reload the account on a duplicate`() = runTest {
        coEvery { api.placeOrder(any(), "k") } returns error(
            409,
            """{"error": "duplicate_order", "message": "Already placed.",
               "order": {"id": "o1", "ticker": "AAPL", "market": "US", "side": "buy", "status": "queued"}}"""
        )
        coEvery { api.getAccount() } returns ok(AccountResponse(account(997_500)))

        val result = repository.placeOrder(buy, "k").first()

        val placed = (result as Either.Right<PlacedOrder>).b
        assertThat(placed.order.id).isEqualTo("o1")
        assertThat(placed.account?.cash).isEqualTo(Money(997_500, "USD"))
    }

    @Test
    fun `should retry a busy write once with the same key`() = runTest {
        coEvery { api.placeOrder(any(), "k") } returnsMany listOf(
            error(409, """{"error": "busy", "message": "Try again."}"""),
            ok(OrderResponse(order("o1"), account(997_500)))
        )

        val result = repository.placeOrder(buy, "k").first()

        assertThat(result).isInstanceOf(Either.Right::class.java)
        coVerify(exactly = 2) { api.placeOrder(any(), "k") }
    }

    @Test
    fun `should give up after a second busy`() = runTest {
        coEvery { api.placeOrder(any(), "k") } returns error(409, """{"error": "busy", "message": "Try again."}""")

        val result = repository.placeOrder(buy, "k").first()

        assertThat(result).isEqualTo(Either.Left(PracticeFailure.Busy))
        coVerify(exactly = 2) { api.placeOrder(any(), "k") }
    }

    @Test
    fun `should not show another user's account`() = runTest {
        coEvery { api.getAccount() } returns ok(AccountResponse(account(997_500)))
        repository.refreshAccount().first()

        userId.value = "user-2"

        assertThat(repository.account.first()).isNull()
    }

    @Test
    fun `should hide practice markets until they load`() = runTest {
        assertThat(repository.markets.first()).isEmpty()
    }
}

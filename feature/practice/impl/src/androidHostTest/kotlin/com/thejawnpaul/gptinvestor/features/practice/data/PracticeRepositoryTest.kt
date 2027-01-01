package com.thejawnpaul.gptinvestor.features.practice.data

import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.core.api.KtorResponse
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.core.preferences.AppPreferences
import com.thejawnpaul.gptinvestor.features.practice.data.remote.AccountRemote
import com.thejawnpaul.gptinvestor.features.practice.data.remote.AccountResponse
import com.thejawnpaul.gptinvestor.features.practice.data.remote.CheckInAnswerRequest
import com.thejawnpaul.gptinvestor.features.practice.data.remote.CheckInReminderRemote
import com.thejawnpaul.gptinvestor.features.practice.data.remote.CheckInRemote
import com.thejawnpaul.gptinvestor.features.practice.data.remote.CheckInResponse
import com.thejawnpaul.gptinvestor.features.practice.data.remote.CirclesInterestRequest
import com.thejawnpaul.gptinvestor.features.practice.data.remote.CirclesInterestResponse
import com.thejawnpaul.gptinvestor.features.practice.data.remote.CirclesOptionRemote
import com.thejawnpaul.gptinvestor.features.practice.data.remote.CirclesQuestionRemote
import com.thejawnpaul.gptinvestor.features.practice.data.remote.HoldingRemote
import com.thejawnpaul.gptinvestor.features.practice.data.remote.MoneyRemote
import com.thejawnpaul.gptinvestor.features.practice.data.remote.OrderRemote
import com.thejawnpaul.gptinvestor.features.practice.data.remote.OrderResponse
import com.thejawnpaul.gptinvestor.features.practice.data.remote.PickStartingCashRequest
import com.thejawnpaul.gptinvestor.features.practice.data.remote.PracticeApiService
import com.thejawnpaul.gptinvestor.features.practice.data.remote.ReasonRemote
import com.thejawnpaul.gptinvestor.features.practice.data.remote.SaveReasonRequest
import com.thejawnpaul.gptinvestor.features.practice.data.remote.ValuationRemote
import com.thejawnpaul.gptinvestor.features.practice.data.repository.PracticeRepository
import com.thejawnpaul.gptinvestor.features.practice.domain.model.CheckInAnswer
import com.thejawnpaul.gptinvestor.features.practice.domain.model.CheckInReminder
import com.thejawnpaul.gptinvestor.features.practice.domain.model.CheckInStatus
import com.thejawnpaul.gptinvestor.features.practice.domain.model.Money
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderRequest
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PlacedOrder
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeAccess
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeFailure
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerializationException
import org.junit.Test

class PracticeRepositoryTest {
    private val userId = MutableStateFlow<String?>("user-1")
    private val api = mockk<PracticeApiService>()
    private val preferences = mockk<AppPreferences> {
        every { this@mockk.userId } returns this@PracticeRepositoryTest.userId
    }
    private val repository = PracticeRepository(api, preferences)
    private val buy = OrderRequest.Buy("AAPL", 2500)

    @Test
    fun `should show the account that comes back after saving or clearing a reason`() = runTest {
        val bodies = mutableListOf<SaveReasonRequest>()
        coEvery { api.saveReason("AAPL", capture(bodies)) } returns ok(AccountResponse(account(900)))

        assertThat(repository.saveReason("AAPL", "dividends")).isEqualTo(Either.Right(Unit))
        repository.saveReason("AAPL", null)

        assertThat(bodies).containsExactly(SaveReasonRequest("dividends"), SaveReasonRequest(null)).inOrder()
        assertThat(repository.account.first()?.cash?.amount).isEqualTo(900)
    }

    @Test
    fun `should show the account that comes back after picking the starting amount`() = runTest {
        coEvery { api.pickStartingCash(PickStartingCashRequest(230_000)) } returns
            ok(AccountResponse(account(230_000)))

        assertThat(repository.pickStartingCash(Money(230_000, "USD"))).isEqualTo(Either.Right(Unit))

        assertThat(repository.account.first()?.cash?.amount).isEqualTo(230_000)
    }

    @Test
    fun `should drop the circles question only once the answer is saved`() = runTest {
        val asked = account(900).copy(
            circlesQuestion = CirclesQuestionRemote(listOf(CirclesOptionRemote("friends", "Friends")))
        )
        coEvery { api.getAccount() } returns ok(AccountResponse(asked))
        coEvery { api.saveCirclesInterest(CirclesInterestRequest("friends")) } returns error(500, "")
        repository.refreshAccount().first()

        assertThat(repository.saveCirclesInterest("friends")).isInstanceOf(Either.Left::class.java)
        assertThat(repository.account.first()?.circlesQuestion).isNotNull()

        coEvery { api.saveCirclesInterest(CirclesInterestRequest("friends")) } returns
            ok(CirclesInterestResponse("friends"))
        assertThat(repository.saveCirclesInterest("friends")).isEqualTo(Either.Right(Unit))

        assertThat(repository.account.first()?.circlesQuestion).isNull()
        assertThat(repository.account.first()?.cash?.amount).isEqualTo(900)
    }

    @Test
    fun `should drop the answered check-in from the account and keep the new reason`() = runTest {
        coEvery { api.getAccount() } returns ok(AccountResponse(accountWithCheckIn()))
        coEvery { api.answerCheckIn("AAPL", CheckInAnswerRequest("changed", "growth")) } returns
            ok(CheckInResponse(checkIn(status = "answered", reason = ReasonRemote("growth", "Long-term growth"))))
        repository.refreshAccount().first()
        assertThat(repository.account.first()?.checkIn).isEqualTo(CheckInReminder("AAPL", "Apple"))

        val result = repository.answerCheckIn("AAPL", CheckInAnswer.Changed, "growth")

        assertThat((result as Either.Right).b.status).isEqualTo(CheckInStatus.Answered)
        val account = repository.account.first()
        assertThat(account?.checkIn).isNull()
        assertThat(account?.holdings?.single()?.reason?.id).isEqualTo("growth")
    }

    @Test
    fun `should keep the check-in waiting when the answer isn't saved`() = runTest {
        coEvery { api.getAccount() } returns ok(AccountResponse(accountWithCheckIn()))
        coEvery { api.answerCheckIn(any(), any()) } returns error(409, """{"error": "not_due"}""")
        repository.refreshAccount().first()

        assertThat(repository.answerCheckIn("AAPL", CheckInAnswer.StillTrue))
            .isEqualTo(Either.Left(PracticeFailure.NotDue))
        assertThat(repository.account.first()?.checkIn).isNotNull()
    }

    @Test
    fun `should load the account again when a check-in is answered before it arrives`() = runTest {
        val slowAccount = CompletableDeferred<KtorResponse<AccountResponse>>()
        coEvery { api.getAccount() } coAnswers { slowAccount.await() } andThen ok(AccountResponse(account(900)))
        coEvery { api.answerCheckIn(any(), any()) } returns ok(CheckInResponse(checkIn(status = "answered")))

        val refresh = async { repository.refreshAccount().first() }
        runCurrent()
        repository.answerCheckIn("AAPL", CheckInAnswer.StillTrue)
        slowAccount.complete(ok(AccountResponse(accountWithCheckIn())))
        refresh.await()

        assertThat(repository.account.first()?.cash?.amount).isEqualTo(900)
        assertThat(repository.account.first()?.checkIn).isNull()
    }

    @Test
    fun `should read a check-in with no comparison and no reason`() = runTest {
        coEvery { api.getCheckIn("AAPL") } returns ok(CheckInResponse(checkIn(status = "due")))

        val checkIn = (repository.getCheckIn("AAPL") as Either.Right).b

        assertThat(checkIn.status).isEqualTo(CheckInStatus.Due)
        assertThat(checkIn.benchmark).isNull()
        assertThat(checkIn.reason).isNull()
    }

    private fun checkIn(status: String, reason: ReasonRemote? = null) =
        CheckInRemote(ticker = "AAPL", market = "US", status = status, value = usd(500), reason = reason)

    private fun accountWithCheckIn() = account(900).copy(
        checkIn = CheckInReminderRemote("AAPL", "Apple"),
        holdings = listOf(
            HoldingRemote(
                ticker = "AAPL",
                name = "Apple",
                market = "US",
                shares = "1",
                price = usd(500),
                value = usd(500),
                cost = usd(400),
                gain = usd(100)
            )
        )
    )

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
    fun `should keep practice off until it loads`() = runTest {
        assertThat(repository.access.first()).isEqualTo(PracticeAccess.Off)
    }

    @Test
    fun `should not return a cached account when the reload after a duplicate fails`() = runTest {
        coEvery { api.getAccount() } returns ok(AccountResponse(account(1_000_000)))
        repository.refreshAccount().first()
        userId.value = "user-2"
        coEvery { api.placeOrder(any(), "k") } returns error(
            409,
            """{"error": "duplicate_order", "message": "Already placed.",
               "order": {"id": "o1", "ticker": "AAPL", "market": "US", "side": "buy", "status": "queued"}}"""
        )
        coEvery { api.getAccount() } throws IOException()

        val placed = (repository.placeOrder(buy, "k").first() as Either.Right<PlacedOrder>).b

        assertThat(placed.account).isNull()
    }

    @Test
    fun `should keep the account from an accepted order it can't read`() = runTest {
        coEvery { api.placeOrder(any(), "k") } returns ok(
            OrderResponse(order("o1").copy(status = "pending"), account(997_500))
        )

        val result = repository.placeOrder(buy, "k").first()

        assertThat(result).isEqualTo(Either.Left(Failure.DataError))
        assertThat(repository.account.first()?.cash).isEqualTo(Money(997_500, "USD"))
    }

    @Test
    fun `should keep the error code when a duplicate's order can't be read`() = runTest {
        coEvery { api.cancelOrder("o1") } returns error(
            409,
            """{"error": "order_not_cancellable", "message": "Too late.", "order": {"id": "o1"}}"""
        )

        val result = repository.cancelOrder("o1").first()

        assertThat(result).isEqualTo(Either.Left(PracticeFailure.NotCancellable(null)))
    }

    @Test
    fun `should not let a refresh from before an order overwrite the account after it`() = runTest {
        val slowAccount = CompletableDeferred<KtorResponse<AccountResponse>>()
        coEvery { api.getAccount() } coAnswers { slowAccount.await() }
        coEvery { api.placeOrder(any(), "k") } returns ok(OrderResponse(order("o1"), account(997_500)))

        val refresh = async { repository.refreshAccount().first() }
        runCurrent()
        repository.placeOrder(buy, "k").first()
        slowAccount.complete(ok(AccountResponse(account(1_000_000))))
        refresh.await()

        assertThat(repository.account.first()?.cash).isEqualTo(Money(997_500, "USD"))
    }

    @Test
    fun `should report a body it can't read as a data error, not a connection problem`() = runTest {
        coEvery { api.getAccount() } throws IllegalStateException("bad", SerializationException("missing field"))

        assertThat(repository.refreshAccount().first()).isEqualTo(Either.Left(Failure.DataError))
    }
}

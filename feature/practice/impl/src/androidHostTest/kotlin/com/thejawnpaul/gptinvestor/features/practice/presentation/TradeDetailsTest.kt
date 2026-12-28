package com.thejawnpaul.gptinvestor.features.practice.presentation

import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.features.practice.domain.model.DetailsRequest
import com.thejawnpaul.gptinvestor.features.practice.domain.model.Money
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderRequest
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeOrder
import com.thejawnpaul.gptinvestor.features.practice.domain.model.ShareCard
import com.thejawnpaul.gptinvestor.features.practice.presentation.FakePracticeRepository.Companion.account
import com.thejawnpaul.gptinvestor.features.practice.presentation.FakePracticeRepository.Companion.filled
import com.thejawnpaul.gptinvestor.features.practice.presentation.FakePracticeRepository.Companion.holding
import com.thejawnpaul.gptinvestor.features.practice.presentation.FakePracticeRepository.Companion.usd
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.toDetails
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.toSaleDetails
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.TradeDetailsViewModel
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TradeDetailsTest {

    private val testDispatcher = StandardTestDispatcher()
    private val repository = FakePracticeRepository()
    private val analyticsLogger: AnalyticsLogger = mockk(relaxed = true)

    @Before
    fun setUp() = Dispatchers.setMain(testDispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun naira(amount: Long) = Money(amount, "NGN")

    private fun sale(total: Money = usd(57_930), gain: Money? = usd(7_930), price: Money = usd(28_965)): PracticeOrder {
        val order = filled(OrderRequest.Sell("TSLA", "2")).order
        return order.copy(fill = order.fill?.copy(shares = "2", total = total, gain = gain, price = price))
    }

    @Test
    fun `should work out what a holding cost per share`() {
        assertThat(holding("JNJ", "2").toDetails().boughtPrice).isEqualTo(usd(22_500))
    }

    @Test
    fun `should show naira share prices for a Nigerian holding, and none when the naira cost is missing`() {
        val mtn = holding("MTNN", "200").copy(price = naira(26_000), costLocal = naira(5_000_000))

        assertThat(mtn.toDetails().boughtPrice).isEqualTo(naira(25_000))
        assertThat(mtn.copy(costLocal = null).toDetails().boughtPrice).isNull()
    }

    @Test
    fun `should say the return is in dollars only when prices aren't`() {
        val mtn = holding("MTNN", "200").copy(price = naira(26_000), costLocal = naira(5_000_000))

        assertThat(mtn.toDetails().pricedOutsideDollars).isTrue()
        assertThat(holding("JNJ", "2").toDetails().pricedOutsideDollars).isFalse()
    }

    @Test
    fun `should work out the return and buying price of a sale`() {
        val details = checkNotNull(sale().toSaleDetails())

        assertThat(details.returnPct).isWithin(0.001).of(15.86)
        assertThat(details.boughtPrice).isEqualTo(usd(25_000))
    }

    @Test
    fun `should have no details for a buy or a sale without a gain`() {
        assertThat(sale(gain = null).toSaleDetails()).isNull()
        assertThat(filled(OrderRequest.Buy("TSLA", 50_000)).order.toSaleDetails()).isNull()
    }

    @Test
    fun `should close a holding's sheet once the shares are gone`() = runTest(testDispatcher) {
        repository.account.value = account(holdings = listOf(holding("JNJ", "2")))
        val vm = TradeDetailsViewModel(repository, analyticsLogger)
        backgroundScope.launch { vm.state.collect { } }

        vm.open(DetailsRequest.Holding("jnj", "company"))
        advanceUntilIdle()
        assertThat(vm.state.value?.trade?.ticker).isEqualTo("JNJ")

        repository.account.value = account()
        advanceUntilIdle()
        assertThat(vm.state.value).isNull()

        repository.account.value = account(holdings = listOf(holding("JNJ", "2")))
        advanceUntilIdle()
        assertThat(vm.state.value).isNull()
    }

    @Test
    fun `should forget a holding the account doesn't have`() = runTest(testDispatcher) {
        repository.account.value = account()
        val vm = TradeDetailsViewModel(repository, analyticsLogger)
        backgroundScope.launch { vm.state.collect { } }

        vm.open(DetailsRequest.Holding("JNJ", "leaderboard"))
        advanceUntilIdle()
        repository.account.value = account(holdings = listOf(holding("JNJ", "2")))
        advanceUntilIdle()

        assertThat(vm.state.value).isNull()
    }

    @Test
    fun `should offer sharing only once the server can draw the image`() = runTest(testDispatcher) {
        repository.account.value = account(holdings = listOf(holding("JNJ", "2")))
        val vm = TradeDetailsViewModel(repository, analyticsLogger)
        backgroundScope.launch { vm.state.collect { } }
        vm.open(DetailsRequest.Holding("JNJ", "company"))
        advanceUntilIdle()
        assertThat(vm.state.value?.canShare).isFalse()

        repository.access.update { it.copy(shareCards = true) }
        advanceUntilIdle()
        assertThat(vm.state.value?.canShare).isTrue()
    }

    @Test
    fun `should share a sale by its order`() {
        val order = sale()

        assertThat(order.toSaleDetails()?.shareCard).isEqualTo(ShareCard.Sale(order.id, "TSLA"))
        assertThat(holding("JNJ", "2").toDetails().shareCard).isEqualTo(ShareCard.Holding("JNJ"))
    }
}

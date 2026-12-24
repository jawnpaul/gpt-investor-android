package com.thejawnpaul.gptinvestor.features.sections.presentation

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.preferences.AppPreferences
import com.thejawnpaul.gptinvestor.core.session.CapabilityProvider
import com.thejawnpaul.gptinvestor.core.session.LockedAction
import com.thejawnpaul.gptinvestor.core.session.LockedActionHandler
import com.thejawnpaul.gptinvestor.core.session.UserCapabilities
import com.thejawnpaul.gptinvestor.features.company.data.remote.model.CompanyDetailRemoteResponse
import com.thejawnpaul.gptinvestor.features.conversation.domain.model.Conversation
import com.thejawnpaul.gptinvestor.features.conversation.domain.model.GenAiEntityMessage
import com.thejawnpaul.gptinvestor.features.conversation.domain.model.GenAiTextMessage
import com.thejawnpaul.gptinvestor.features.conversation.domain.model.StructuredConversation
import com.thejawnpaul.gptinvestor.features.practice.EVENT_PRACTICE_ENTRY_TAPPED
import com.thejawnpaul.gptinvestor.features.practice.EVENT_PRACTICE_OFFER_SHOWN
import com.thejawnpaul.gptinvestor.features.practice.EVENT_PRACTICE_SIGNUP_PROMPTED
import com.thejawnpaul.gptinvestor.features.practice.domain.HeldShares
import com.thejawnpaul.gptinvestor.features.practice.domain.PracticeStock
import com.thejawnpaul.gptinvestor.features.practice.domain.PracticeTrading
import com.thejawnpaul.gptinvestor.features.practice.domain.TradeRequest
import com.thejawnpaul.gptinvestor.features.practice.domain.WaitingOrder
import com.thejawnpaul.gptinvestor.features.practice.domain.model.Money
import com.thejawnpaul.gptinvestor.features.sections.domain.model.Section
import com.thejawnpaul.gptinvestor.features.sections.domain.model.SectionAction
import com.thejawnpaul.gptinvestor.features.sections.domain.model.SectionButton
import com.thejawnpaul.gptinvestor.features.sections.domain.model.StockItem
import com.thejawnpaul.gptinvestor.features.sections.presentation.state.SectionCardsEvent
import com.thejawnpaul.gptinvestor.features.sections.presentation.state.SectionStockLine
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test

class SectionCardsControllerTest {

    private val ready = PracticeStock(
        canTrade = true,
        holding = null,
        waitingOrder = null,
        isNewPractiser = false,
        startingCash = CASH
    )
    private val position = MutableStateFlow(ready)
    private val capabilities = MutableStateFlow(UserCapabilities(canTradePractice = true))
    private val introSeen = MutableStateFlow<Boolean?>(true)
    private val practiceTrading: PracticeTrading = mockk(relaxed = true) {
        every { stock("NVDA", "US") } returns position
    }
    private val appPreferences: AppPreferences = mockk(relaxed = true) {
        every { hasPracticeIntroSeen } returns introSeen
    }
    private val capabilityProvider: CapabilityProvider = mockk {
        every { capabilities } returns this@SectionCardsControllerTest.capabilities
    }
    private val lockedActionHandler: LockedActionHandler = mockk(relaxed = true)
    private val analyticsLogger: AnalyticsLogger = mockk(relaxed = true)
    private val controller = SectionCardsController(
        practiceTrading,
        appPreferences,
        capabilityProvider,
        lockedActionHandler,
        analyticsLogger
    )

    private fun stock(link: String? = LINK) = StockItem(
        ticker = "NVDA",
        name = "NVIDIA",
        logoUrl = "",
        button = SectionButton("Practice buy", SectionAction.PracticeTrade("NVDA", "US", link))
    )

    private fun conversation(price: Float? = 187.4f) = StructuredConversation(
        id = 1,
        title = "",
        messageList = mutableListOf(
            GenAiEntityMessage(id = 2, entity = CompanyDetailRemoteResponse(ticker = "NVDA", price = price)),
            GenAiTextMessage(
                id = ANSWER,
                query = "Nvidia?",
                feedbackStatus = 0,
                response = "Up.",
                sections = listOf(Section.StockList(id = "practice", title = "", items = listOf(stock())))
            )
        )
    )

    private fun TestScope.bind(conversation: Conversation = conversation(), page: Flow<String?> = flowOf(null)) {
        controller.bind(backgroundScope, flowOf(conversation), page)
        runCurrent()
    }

    private fun TestScope.tap(stock: StockItem = stock()) {
        controller.handleEvent(SectionCardsEvent.ButtonTapped(stock))
        runCurrent()
    }

    private fun line() = controller.state.value.stocksByAnswer.getValue(ANSWER).single().line

    @Test
    fun `should show the price from the conversation then the holding then the waiting order`() = runTest {
        bind()
        assertThat(line()).isEqualTo(SectionStockLine.Listed("\$187.40"))

        position.value = ready.copy(holding = HeldShares("0.53", 1.0))
        runCurrent()
        assertThat(line()).isEqualTo(SectionStockLine.Holding("0.53"))

        position.value = ready.copy(waitingOrder = WaitingOrder.Buy(CASH, null))
        runCurrent()
        assertThat(line()).isEqualTo(SectionStockLine.BuyWaiting)
    }

    @Test
    fun `should show no price when the conversation has none`() = runTest {
        bind(conversation(price = null))

        assertThat(line()).isEqualTo(SectionStockLine.Listed(null))
    }

    @Test
    fun `should leave out the stock whose page this is`() = runTest {
        bind(page = flowOf("nvda"))

        assertThat(controller.state.value.stocksByAnswer).isEmpty()
        coVerify(exactly = 0) { practiceTrading.refresh() }
    }

    @Test
    fun `should open the buy sheet from chat`() = runTest {
        bind()

        tap()

        verify { practiceTrading.openTrade(TradeRequest("NVDA", "US", "chat")) }
        verify { analyticsLogger.logEvent(EVENT_PRACTICE_ENTRY_TAPPED, match { it["ticker"] == "NVDA" }) }
    }

    @Test
    fun `should ask guests to sign up`() = runTest {
        capabilities.value = UserCapabilities(canTradePractice = false)
        bind()

        tap()

        coVerify { lockedActionHandler.onLockedAction(LockedAction.TradePractice("NVDA", "chat")) }
        verify { analyticsLogger.logEvent(EVENT_PRACTICE_SIGNUP_PROMPTED, any()) }
        verify(exactly = 0) { practiceTrading.openTrade(any()) }
    }

    @Test
    fun `should load the account first and introduce practice to someone new`() = runTest {
        position.value = PracticeStock.None
        introSeen.value = null
        coEvery { practiceTrading.refresh() } answers { position.value = ready.copy(isNewPractiser = true) }
        bind(conversation = StructuredConversation(id = 1, title = ""))

        tap()

        assertThat(controller.state.value.intro?.startingCash).isEqualTo(CASH)
        verify(exactly = 0) { practiceTrading.openTrade(any()) }

        controller.handleEvent(SectionCardsEvent.StartPractising)
        runCurrent()

        assertThat(controller.state.value.intro).isNull()
        coVerify { appPreferences.setHasPracticeIntroSeen(true) }
        verify(exactly = 1) { practiceTrading.openTrade(TradeRequest("NVDA", "US", "chat")) }
    }

    @Test
    fun `should open the link when the stock cannot be practised`() = runTest {
        position.value = PracticeStock.None
        bind()

        controller.links.test {
            tap()

            assertThat(awaitItem()).isEqualTo(LINK)
        }
        verify(exactly = 0) { practiceTrading.openTrade(any()) }
    }

    @Test
    fun `should open the company page when the account does not load and there is no link`() = runTest {
        position.value = PracticeStock.None.copy(canTrade = true)
        bind()

        controller.links.test {
            tap(stock(link = null))

            assertThat(awaitItem()).isEqualTo(LINK)
        }
        verify(exactly = 0) { practiceTrading.openTrade(any()) }
    }

    @Test
    fun `should ignore more taps while the account loads`() = runTest {
        val loading = CompletableDeferred<Unit>()
        position.value = PracticeStock.None
        coEvery { practiceTrading.refresh() } coAnswers {
            loading.await()
            position.value = ready
        }
        bind(conversation = StructuredConversation(id = 1, title = ""))

        repeat(3) { tap() }
        loading.complete(Unit)
        runCurrent()

        verify(exactly = 1) { practiceTrading.openTrade(any()) }
        verify(exactly = 1) { analyticsLogger.logEvent(EVENT_PRACTICE_ENTRY_TAPPED, any()) }
    }

    @Test
    fun `should log each card as shown once`() = runTest {
        bind()

        repeat(2) { controller.handleEvent(SectionCardsEvent.StockShown(ANSWER, stock())) }

        verify(exactly = 1) { analyticsLogger.logEvent(EVENT_PRACTICE_OFFER_SHOWN, any()) }
    }

    private companion object {
        const val ANSWER = 3L
        const val LINK = "app://gpt-investor/company_detail_screen/NVDA"
        val CASH = Money(1_000_000, "USD")
    }
}

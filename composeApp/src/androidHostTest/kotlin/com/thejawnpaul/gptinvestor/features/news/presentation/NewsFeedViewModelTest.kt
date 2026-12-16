package com.thejawnpaul.gptinvestor.features.news.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.paging.LoadState
import androidx.paging.PagingData
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.preferences.AppPreferences
import com.thejawnpaul.gptinvestor.core.session.CapabilityProvider
import com.thejawnpaul.gptinvestor.core.session.UserCapabilities
import com.thejawnpaul.gptinvestor.features.news.domain.NewsRepository
import com.thejawnpaul.gptinvestor.features.news.domain.model.NewsFeedMeta
import com.thejawnpaul.gptinvestor.features.news.domain.model.NewsTopic
import com.thejawnpaul.gptinvestor.features.watchlist.domain.WatchlistRepository
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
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
class NewsFeedViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val repository: NewsRepository = mockk()
    private val appPreferences: AppPreferences = mockk(relaxed = true)
    private val analyticsLogger: AnalyticsLogger = mockk(relaxed = true)
    private val watchlistRepository: WatchlistRepository = mockk()
    private val watchlistChanges = MutableSharedFlow<Unit>()
    private val lastSeen = MutableStateFlow<Long?>(null)
    private val capabilities = MutableStateFlow(UserCapabilities())
    private val capabilityProvider: CapabilityProvider = mockk {
        every { capabilities } returns
            this@NewsFeedViewModelTest.capabilities
    }
    private val energy = NewsTopic(id = "energy", label = "Energy")
    private val meta = NewsFeedMeta(topics = listOf(energy), latestPublishedAt = 500L, personalised = true)

    private val loading = LoadState.Loading
    private val loaded = LoadState.NotLoading(endOfPaginationReached = false)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { appPreferences.newsLastSeenAt } returns lastSeen
        every { watchlistRepository.changes } returns watchlistChanges
        every { repository.getFeedPaged(any(), any()) } answers {
            secondArg<(NewsFeedMeta) -> Unit>().invoke(meta)
            flowOf(PagingData.from(listOf(testStory("s1"))))
        }
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(saved: SavedStateHandle = SavedStateHandle()) =
        NewsFeedViewModel(saved, repository, appPreferences, capabilityProvider, watchlistRepository, analyticsLogger)

    @Test
    fun `should take topics and the new-stories time from the first page`() = runTest(testDispatcher) {
        val vm = viewModel()
        vm.state.test {
            vm.stories.first()
            advanceUntilIdle()
            val state = expectMostRecentItem()
            assertThat(state.filters)
                .containsExactly(NewsFilter.All, NewsFilter.ForYou, NewsFilter.Topic(energy))
                .inOrder()
            assertThat(state.hasNewStories).isTrue()
        }
        verify { repository.getFeedPaged("all", any()) }
    }

    @Test
    fun `should page the selected filter from the backend`() = runTest(testDispatcher) {
        val vm = viewModel()
        vm.handleEvent(NewsFeedEvent.SelectFilter(NewsFilter.Topic(energy)))
        vm.stories.first()

        verify { repository.getFeedPaged("energy", any()) }
    }

    @Test
    fun `should hide for you without a personalized feed`() = runTest(testDispatcher) {
        capabilities.value = UserCapabilities(hasPersonalizedFeed = false)
        val vm = viewModel()
        vm.state.test {
            vm.stories.first()
            advanceUntilIdle()
            assertThat(expectMostRecentItem().filters)
                .containsExactly(NewsFilter.All, NewsFilter.Topic(energy))
                .inOrder()
        }
    }

    @Test
    fun `should mark the newest story as seen`() = runTest(testDispatcher) {
        val vm = viewModel()
        vm.state.test {
            vm.stories.first()
            advanceUntilIdle()
            vm.handleEvent(NewsFeedEvent.MarkSeen)
            advanceUntilIdle()
            cancelAndIgnoreRemainingEvents()
        }

        coVerify { appPreferences.setNewsLastSeenAt(500L) }
    }

    @Test
    fun `should reload for you when a stock is added during the cold start`() = runTest(testDispatcher) {
        every { repository.getFeedPaged("for_you", any()) } answers {
            secondArg<(NewsFeedMeta) -> Unit>().invoke(meta.copy(personalised = false))
            flowOf(PagingData.from(listOf(testStory("s1"))))
        }
        val vm = viewModel()
        vm.handleEvent(NewsFeedEvent.SelectFilter(NewsFilter.ForYou))
        backgroundScope.launch { vm.stories.collect {} }
        advanceUntilIdle()
        watchlistChanges.emit(Unit)
        advanceUntilIdle()

        verify(exactly = 2) { repository.getFeedPaged("for_you", any()) }
    }

    @Test
    fun `should not reload a personalised for you when the watchlist changes`() = runTest(testDispatcher) {
        val vm = viewModel()
        vm.handleEvent(NewsFeedEvent.SelectFilter(NewsFilter.ForYou))
        backgroundScope.launch { vm.stories.collect {} }
        advanceUntilIdle()
        watchlistChanges.emit(Unit)
        advanceUntilIdle()

        verify(exactly = 1) { repository.getFeedPaged("for_you", any()) }
    }

    @Test
    fun `should log whether a story was opened from discover or the full feed`() = runTest(testDispatcher) {
        viewModel().handleEvent(NewsFeedEvent.OpenStory("s1"))
        viewModel(SavedStateHandle(mapOf("source" to "news_feed"))).handleEvent(NewsFeedEvent.OpenStory("s2"))
        advanceUntilIdle()

        val fromDiscover = mapOf("story_id" to "s1", "source" to "discover", "filter" to "all")
        val fromFeed = mapOf("story_id" to "s2", "source" to "news_feed", "filter" to "all")
        verify { analyticsLogger.logEvent("story-opened", fromDiscover) }
        verify { analyticsLogger.logEvent("story-opened", fromFeed) }
    }

    @Test
    fun `should log where browse stocks was opened from`() = runTest(testDispatcher) {
        val vm = viewModel()
        vm.handleEvent(NewsFeedEvent.AddStocks)
        advanceUntilIdle()

        verify { analyticsLogger.logEvent("browse-stocks-opened", mapOf("source" to "news_for_you")) }
    }

    @Test
    fun `should pick the feed content from the load state`() {
        val all = NewsFeedState()
        val topic = NewsFeedState(filter = NewsFilter.Topic(energy))
        val forYou = NewsFeedState(filter = NewsFilter.ForYou)

        assertThat(all.content(loading, storyCount = 0)).isEqualTo(NewsFeedContent.Loading)
        assertThat(all.content(LoadState.Error(Exception()), storyCount = 0)).isEqualTo(NewsFeedContent.Error)
        assertThat(all.content(loaded, storyCount = 0)).isEqualTo(NewsFeedContent.Empty)
        assertThat(topic.content(loaded, storyCount = 0)).isEqualTo(NewsFeedContent.FilterEmpty)
        assertThat(all.content(loading, storyCount = 3)).isEqualTo(NewsFeedContent.Loading)
        assertThat(all.content(loaded, storyCount = 3)).isEqualTo(NewsFeedContent.Stories(showForYouStrip = false))
        assertThat(forYou.content(loaded, storyCount = 3)).isEqualTo(NewsFeedContent.Stories(showForYouStrip = true))
        assertThat(forYou.copy(personalised = false).content(loaded, storyCount = 2))
            .isEqualTo(NewsFeedContent.ColdStart(showPopularHeader = true))
    }

    @Test
    fun `should build card text and why tags only for for you`() {
        val story = testStory(
            id = "s2",
            moved = listOf(testStock("DAL"), testStock("XOM"), testStock("CVX"), testStock("UPS"))
        ).copy(watchedTickers = listOf("DAL", "XOM", "CVX"), movedCount = 5, connectedCount = 9)

        val forYou = story.toCard(now = 1_000L, showWhy = true)
        val all = story.toCard(now = 1_000L, showWhy = false)

        assertThat(forYou.movers.map { it.ticker }).containsExactly("DAL", "XOM", "CVX").inOrder()
        assertThat(forYou.watchedTickers).containsExactly("DAL", "XOM").inOrder()
        assertThat(forYou.topic?.label).isEqualTo("Energy")
        assertThat(all.hasWhyTags).isFalse()
    }

    @Test
    fun `should open on the filter chosen on Discover`() = runTest(testDispatcher) {
        val vm = viewModel(SavedStateHandle(mapOf("filter" to "ai", "topic" to "AI")))

        assertThat(vm.state.value.filter).isEqualTo(NewsFilter.Topic(NewsTopic(id = "ai", label = "AI")))
    }

    @Test
    fun `should map filter ids back to filters`() {
        assertThat(newsFilterOf(null, null)).isEqualTo(NewsFilter.All)
        assertThat(newsFilterOf("for_you", null)).isEqualTo(NewsFilter.ForYou)
        assertThat(newsFilterOf("ai", null)).isEqualTo(NewsFilter.Topic(NewsTopic(id = "ai", label = "ai")))
    }
}

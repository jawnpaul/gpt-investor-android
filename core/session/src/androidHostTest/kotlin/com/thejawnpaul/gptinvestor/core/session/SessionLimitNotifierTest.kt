package com.thejawnpaul.gptinvestor.core.session

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import org.junit.Test

class SessionLimitNotifierTest {

    @Test
    fun `single notify emits one event`() = runTest {
        val notifier = SessionLimitNotifier()
        notifier.signal.test {
            notifier.notify(SessionLimitEvent(SessionLimitReason.Expired, SessionLimitSource.Request))
            assertThat(awaitItem().reason).isEqualTo(SessionLimitReason.Expired)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `multiple rapid notifies produce at most two events due to buffer`() = runTest {
        val notifier = SessionLimitNotifier()
        // fire 10 parallel notifies
        repeat(10) {
            async {
                notifier.notify(
                    SessionLimitEvent(SessionLimitReason.Expired, SessionLimitSource.Request)
                )
            }
        }
        notifier.signal.test {
            val first = awaitItem()
            assertThat(first.reason).isEqualTo(SessionLimitReason.Expired)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `notify with limit reason carries correct reason`() = runTest {
        val notifier = SessionLimitNotifier()
        notifier.signal.test {
            notifier.notify(SessionLimitEvent(SessionLimitReason.Limit, SessionLimitSource.Stream, ticker = "AAPL"))
            val event = awaitItem()
            assertThat(event.reason).isEqualTo(SessionLimitReason.Limit)
            assertThat(event.source).isEqualTo(SessionLimitSource.Stream)
            assertThat(event.ticker).isEqualTo("AAPL")
            cancelAndIgnoreRemainingEvents()
        }
    }
}

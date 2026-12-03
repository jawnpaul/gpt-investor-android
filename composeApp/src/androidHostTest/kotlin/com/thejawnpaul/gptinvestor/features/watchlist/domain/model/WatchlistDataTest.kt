package com.thejawnpaul.gptinvestor.features.watchlist.domain.model

import com.google.common.truth.Truth.assertThat
import io.mockk.mockk
import org.junit.Test

class WatchlistDataTest {

    private fun watchlist(count: Int, cap: Int?, total: Int? = null) = WatchlistData(
        items = List(count) {
            mockk<WatchlistItem>()
        },
        recommendations = emptyList(),
        cap = cap,
        totalItems = total
    )

    @Test
    fun `should have room below the cap and none at it`() {
        assertThat(watchlist(count = 4, cap = 5).hasRoom).isTrue()
        assertThat(watchlist(count = 5, cap = 5).hasRoom).isFalse()
    }

    @Test
    fun `should always have room without a cap`() {
        assertThat(watchlist(count = 40, cap = null).hasRoom).isTrue()
    }

    @Test
    fun `should count every watched stock, not just the loaded page`() {
        assertThat(watchlist(count = 2, cap = 5, total = 5).hasRoom).isFalse()
    }
}

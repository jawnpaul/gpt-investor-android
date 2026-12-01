package com.thejawnpaul.gptinvestor.features.notification.presentation.model

import com.google.common.truth.Truth.assertThat
import kotlin.time.Instant
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import org.junit.Test

class InboxTimeTest {
    private val lagos = TimeZone.of("Africa/Lagos")

    private val now = Instant.parse("2026-11-05T14:00:00Z")

    private fun at(iso: String) = inboxTimeOf(Instant.parse(iso), now, lagos)

    @Test
    fun `recent messages show minutes and hours`() {
        assertThat(at("2026-11-05T13:59:30Z")).isEqualTo(InboxTime.Now)
        assertThat(at("2026-11-05T13:35:00Z")).isEqualTo(InboxTime.Minutes(25))
        assertThat(at("2026-11-05T09:00:00Z")).isEqualTo(InboxTime.Hours(5))
    }

    @Test
    fun `older messages show yesterday, the weekday, then the date`() {
        assertThat(at("2026-11-04T20:00:00Z")).isEqualTo(InboxTime.Yesterday)
        assertThat(at("2026-11-02T08:00:00Z")).isEqualTo(InboxTime.Weekday(DayOfWeek.MONDAY))
        assertThat(at("2026-10-28T08:00:00Z")).isEqualTo(InboxTime.Date(28, Month.OCTOBER))
    }

    @Test
    fun `missing time shows nothing`() {
        assertThat(inboxTimeOf(null, now, lagos)).isNull()
    }
}

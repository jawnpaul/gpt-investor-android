package com.thejawnpaul.gptinvestor.core.preferences

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DataStoreAppPreferencesTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private lateinit var preferences: DataStoreAppPreferences

    @Before
    fun setUp() {
        val dataStore = PreferenceDataStoreFactory.create(scope = scope) {
            tempFolder.newFile("test.preferences_pb").also { it.delete() }
        }
        preferences = DataStoreAppPreferences(dataStore)
    }

    @After
    fun tearDown() {
        scope.cancel()
    }

    @Test
    fun `should forget the practice intro and the last my stocks side`() = runBlocking {
        preferences.setHasPracticeIntroSeen(true)
        preferences.setWatchlistPracticeView(true)

        preferences.clearHasPracticeIntroSeen()
        preferences.clearWatchlistPracticeView()

        assertThat(preferences.hasPracticeIntroSeen.first()).isNull()
        assertThat(preferences.watchlistPracticeView.first()).isNull()
    }
}

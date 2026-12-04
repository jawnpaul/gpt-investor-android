package com.thejawnpaul.gptinvestor.features.attribution.data.repository

import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.platform.InstallReferrerReader
import io.mockk.coEvery
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test

class InstallSourceRepositoryTest {

    private val installReferrerReader: InstallReferrerReader = mockk()
    private val analyticsLogger: AnalyticsLogger = mockk(relaxed = true)
    private val repository = InstallSourceRepository(installReferrerReader, analyticsLogger)

    @Test
    fun `should set source, medium and campaign once from a tagged referrer`() = runTest {
        coEvery { installReferrerReader.read() } returns "utm_source=newsletter&utm_medium=email&utm_campaign=dec"

        val result = repository.trackInstallSource().first()

        assertThat(result).isEqualTo(Either.Right(Unit))
        verify(exactly = 1) {
            analyticsLogger.setUserPropertiesOnce(
                mapOf(
                    "install_source" to "newsletter",
                    "install_medium" to "email",
                    "install_campaign" to "dec"
                )
            )
        }
    }

    @Test
    fun `should set the Play organic referrer as it is`() = runTest {
        coEvery { installReferrerReader.read() } returns "utm_source=google-play&utm_medium=organic"

        repository.trackInstallSource().first()

        verify(exactly = 1) {
            analyticsLogger.setUserPropertiesOnce(
                mapOf("install_source" to "google-play", "install_medium" to "organic")
            )
        }
    }

    @Test
    fun `should decode encoded values`() = runTest {
        coEvery { installReferrerReader.read() } returns "utm_source=x%20social&utm_campaign=launch%2Fdec"

        repository.trackInstallSource().first()

        verify(exactly = 1) {
            analyticsLogger.setUserPropertiesOnce(
                mapOf("install_source" to "x social", "install_campaign" to "launch/dec")
            )
        }
    }

    @Test
    fun `should set nothing when the referrer has no source`() = runTest {
        coEvery { installReferrerReader.read() } returns "utm_medium=email"

        repository.trackInstallSource().first()

        verify(exactly = 0) { analyticsLogger.setUserPropertiesOnce(any()) }
    }

    @Test
    fun `should set nothing when Play reports the source as not set`() = runTest {
        coEvery { installReferrerReader.read() } returns "utm_source=(not%20set)&utm_medium=(not%20set)"

        repository.trackInstallSource().first()

        verify(exactly = 0) { analyticsLogger.setUserPropertiesOnce(any()) }
    }

    @Test
    fun `should leave out a medium or campaign that Play reports as not set`() = runTest {
        coEvery { installReferrerReader.read() } returns "utm_source=newsletter&utm_medium=(not%20set)&utm_campaign=dec"

        repository.trackInstallSource().first()

        verify(exactly = 1) {
            analyticsLogger.setUserPropertiesOnce(mapOf("install_source" to "newsletter", "install_campaign" to "dec"))
        }
    }

    @Test
    fun `should set nothing when the referrer is empty`() = runTest {
        coEvery { installReferrerReader.read() } returns ""

        repository.trackInstallSource().first()

        verify(exactly = 0) { analyticsLogger.setUserPropertiesOnce(any()) }
    }

    @Test
    fun `should set nothing when the referrer cannot be read`() = runTest {
        coEvery { installReferrerReader.read() } returns null

        val result = repository.trackInstallSource().first()

        assertThat(result).isEqualTo(Either.Right(Unit))
        verify(exactly = 0) { analyticsLogger.setUserPropertiesOnce(any()) }
    }
}

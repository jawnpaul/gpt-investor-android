package com.thejawnpaul.gptinvestor.features.attribution.data.repository

import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.core.platform.InstallReferrerReader
import com.thejawnpaul.gptinvestor.features.attribution.domain.model.InstallSource
import com.thejawnpaul.gptinvestor.features.attribution.domain.repository.IInstallSourceRepository
import io.ktor.http.parseQueryString
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton

private const val PROPERTY_INSTALL_SOURCE = "install_source"
private const val PROPERTY_INSTALL_MEDIUM = "install_medium"
private const val PROPERTY_INSTALL_CAMPAIGN = "install_campaign"
private const val PLAY_UNSET_VALUE = "(not set)"

@Singleton(binds = [IInstallSourceRepository::class])
class InstallSourceRepository(
    private val installReferrerReader: InstallReferrerReader,
    @Provided private val analyticsLogger: AnalyticsLogger
) : IInstallSourceRepository {

    override suspend fun trackInstallSource(): Flow<Either<Failure, Unit>> = flow {
        val installSource = installReferrerReader.read()?.let(::parseInstallSource)
        if (installSource != null) {
            analyticsLogger.setUserPropertiesOnce(installSource.toProperties())
        }
        emit(Either.Right(Unit))
    }

    private fun parseInstallSource(referrer: String): InstallSource? {
        val parameters = parseQueryString(referrer)
        val source = parameters["utm_source"].orNullIfUnset() ?: return null
        return InstallSource(
            source = source,
            medium = parameters["utm_medium"].orNullIfUnset(),
            campaign = parameters["utm_campaign"].orNullIfUnset()
        )
    }

    private fun String?.orNullIfUnset(): String? = this?.takeIf { it.isNotBlank() && it != PLAY_UNSET_VALUE }

    private fun InstallSource.toProperties(): Map<String, String> = buildMap {
        put(PROPERTY_INSTALL_SOURCE, source)
        medium?.let { put(PROPERTY_INSTALL_MEDIUM, it) }
        campaign?.let { put(PROPERTY_INSTALL_CAMPAIGN, it) }
    }
}

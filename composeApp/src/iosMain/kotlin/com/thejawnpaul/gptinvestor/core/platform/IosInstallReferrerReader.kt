package com.thejawnpaul.gptinvestor.core.platform

import org.koin.core.annotation.Singleton

@Singleton(binds = [InstallReferrerReader::class])
class IosInstallReferrerReader : InstallReferrerReader {
    override suspend fun read(): String? = null
}

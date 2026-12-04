package com.thejawnpaul.gptinvestor.core.platform

interface InstallReferrerReader {
    suspend fun read(): String?
}

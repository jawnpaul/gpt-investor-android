package com.thejawnpaul.gptinvestor.features.authentication

interface GuestSessionStarter {
    suspend fun start(): Result<String>
}

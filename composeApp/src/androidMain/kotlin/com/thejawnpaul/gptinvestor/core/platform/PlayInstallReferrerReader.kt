package com.thejawnpaul.gptinvestor.core.platform

import android.content.Context
import com.android.installreferrer.api.InstallReferrerClient
import com.android.installreferrer.api.InstallReferrerStateListener
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.core.annotation.Singleton

private const val READ_TIMEOUT_MILLIS = 10_000L

@Singleton(binds = [InstallReferrerReader::class])
class PlayInstallReferrerReader(private val context: Context) : InstallReferrerReader {

    override suspend fun read(): String? = withTimeoutOrNull(READ_TIMEOUT_MILLIS) { readReferrer() }

    private suspend fun readReferrer(): String? = suspendCancellableCoroutine { continuation ->
        val client = InstallReferrerClient.newBuilder(context).build()
        continuation.invokeOnCancellation { client.endConnection() }
        try {
            client.startConnection(object : InstallReferrerStateListener {
                override fun onInstallReferrerSetupFinished(responseCode: Int) {
                    val referrer = if (responseCode == InstallReferrerClient.InstallReferrerResponse.OK) {
                        runCatching { client.installReferrer.installReferrer }.getOrNull()
                    } else {
                        null
                    }
                    client.endConnection()
                    if (continuation.isActive) continuation.resume(referrer)
                }

                override fun onInstallReferrerServiceDisconnected() {
                    client.endConnection()
                    if (continuation.isActive) continuation.resume(null)
                }
            })
        } catch (e: Exception) {
            client.endConnection()
            if (continuation.isActive) continuation.resume(null)
        }
    }
}

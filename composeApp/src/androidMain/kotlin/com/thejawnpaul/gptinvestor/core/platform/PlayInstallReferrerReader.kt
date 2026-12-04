package com.thejawnpaul.gptinvestor.core.platform

import android.content.Context
import com.android.installreferrer.api.InstallReferrerClient
import com.android.installreferrer.api.InstallReferrerStateListener
import com.thejawnpaul.gptinvestor.core.di.IoDispatcher
import kotlin.coroutines.cancellation.CancellationException
import kotlin.coroutines.resume
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton

@Singleton(binds = [InstallReferrerReader::class])
class PlayInstallReferrerReader(
    private val context: Context,
    @Provided @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : InstallReferrerReader {

    override suspend fun read(): String? {
        val client = InstallReferrerClient.newBuilder(context).build()
        return try {
            if (connect(client)) {
                withContext(ioDispatcher) { client.installReferrer.installReferrer }
            } else {
                null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        } finally {
            client.endConnection()
        }
    }

    private suspend fun connect(client: InstallReferrerClient): Boolean = suspendCancellableCoroutine { continuation ->
        client.startConnection(object : InstallReferrerStateListener {
            override fun onInstallReferrerSetupFinished(responseCode: Int) {
                if (continuation.isActive) {
                    continuation.resume(responseCode == InstallReferrerClient.InstallReferrerResponse.OK)
                }
            }

            override fun onInstallReferrerServiceDisconnected() {
                if (continuation.isActive) continuation.resume(false)
            }
        })
    }
}

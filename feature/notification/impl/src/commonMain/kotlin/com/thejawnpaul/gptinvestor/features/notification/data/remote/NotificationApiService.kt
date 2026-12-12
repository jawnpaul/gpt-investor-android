package com.thejawnpaul.gptinvestor.features.notification.data.remote

import com.thejawnpaul.gptinvestor.core.api.KtorResponse
import com.thejawnpaul.gptinvestor.core.api.toKtorResponse
import com.thejawnpaul.gptinvestor.features.notification.data.RegisterTokenRequest
import com.thejawnpaul.gptinvestor.features.notification.data.RegisterTokenResponse
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton

@Singleton
internal class NotificationApiService(@Provided private val client: HttpClient) {
    suspend fun registerToken(request: RegisterTokenRequest): KtorResponse<RegisterTokenResponse> =
        client.post("v1/notifications/register-token") {
            setBody(request)
        }.toKtorResponse()

    suspend fun getInbox(page: Int, pageSize: Int): KtorResponse<InboxResponse> = client.get("v1/notifications/inbox") {
        parameter("page", page)
        parameter("page_size", pageSize)
    }.toKtorResponse()

    suspend fun markInboxMessageRead(id: String): KtorResponse<InboxAckResponse> =
        client.post("v1/notifications/inbox/$id/read").toKtorResponse()

    suspend fun markAllInboxMessagesRead(): KtorResponse<InboxReadAllResponse> =
        client.post("v1/notifications/inbox/read-all").toKtorResponse()

    suspend fun deleteInboxMessage(id: String): KtorResponse<InboxAckResponse> =
        client.delete("v1/notifications/inbox/$id").toKtorResponse()
}

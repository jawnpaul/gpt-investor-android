package com.thejawnpaul.gptinvestor.features.practice.data.remote

import com.thejawnpaul.gptinvestor.core.api.KtorResponse
import com.thejawnpaul.gptinvestor.core.api.toKtorResponse
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import kotlinx.serialization.json.JsonObject
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton

@Singleton
internal class PracticeApiService(@Provided private val client: HttpClient) {
    suspend fun getMarkets(): KtorResponse<MarketsResponse> = client.get("v1/practice").toKtorResponse()

    suspend fun getAccount(): KtorResponse<AccountResponse> = client.get("v1/practice/account").toKtorResponse()

    suspend fun getRates(): KtorResponse<RatesResponse> = client.get("v1/practice/rates").toKtorResponse()

    suspend fun preview(body: JsonObject): KtorResponse<PreviewResponse> = client.post("v1/practice/orders/preview") {
        setBody(body)
    }.toKtorResponse()

    suspend fun placeOrder(body: JsonObject, idempotencyKey: String): KtorResponse<OrderResponse> =
        client.post("v1/practice/orders") {
            header(IDEMPOTENCY_KEY, idempotencyKey)
            setBody(body)
        }.toKtorResponse()

    suspend fun cancelOrder(id: String): KtorResponse<OrderResponse> =
        client.delete("v1/practice/orders/$id").toKtorResponse()

    suspend fun getTrades(side: String?, cursor: String?, limit: Int): KtorResponse<TradesResponse> =
        client.get("v1/practice/trades") {
            parameter("limit", limit)
            side?.let { parameter("side", it) }
            cursor?.let { parameter("cursor", it) }
        }.toKtorResponse()

    suspend fun getLeaderboard(period: String, page: Int, pageSize: Int): KtorResponse<LeaderboardResponse> =
        client.get("v1/practice/leaderboard") {
            parameter("period", period)
            parameter("page", page)
            parameter("page_size", pageSize)
        }.toKtorResponse()

    suspend fun getStanding(period: String): KtorResponse<StandingResponse> = client.get("v1/practice/leaderboard/me") {
        parameter("period", period)
    }.toKtorResponse()

    suspend fun getSuggestions(limit: Int): KtorResponse<SuggestionsResponse> = client.get("v1/practice/suggestions") {
        parameter("limit", limit)
    }.toKtorResponse()

    private companion object {
        const val IDEMPOTENCY_KEY = "Idempotency-Key"
    }
}

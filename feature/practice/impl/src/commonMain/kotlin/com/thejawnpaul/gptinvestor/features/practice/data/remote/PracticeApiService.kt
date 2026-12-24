package com.thejawnpaul.gptinvestor.features.practice.data.remote

import com.thejawnpaul.gptinvestor.core.api.KtorResponse
import com.thejawnpaul.gptinvestor.core.api.toKtorResponse
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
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

    suspend fun saveReason(ticker: String, body: JsonObject): KtorResponse<AccountResponse> =
        client.put("v1/practice/holdings/$ticker/reason") {
            setBody(body)
        }.toKtorResponse()

    suspend fun getTrades(side: String?, cursor: String?): KtorResponse<TradesResponse> =
        client.get("v1/practice/trades") {
            side?.let { parameter("side", it) }
            cursor?.let { parameter("cursor", it) }
        }.toKtorResponse()

    suspend fun getLeaderboard(period: String, page: Int): KtorResponse<LeaderboardResponse> =
        client.get("v1/practice/leaderboard") {
            parameter("period", period)
            parameter("page", page)
        }.toKtorResponse()

    suspend fun getStanding(period: String): KtorResponse<StandingResponse> = client.get("v1/practice/leaderboard/me") {
        parameter("period", period)
    }.toKtorResponse()

    suspend fun getSuggestions(): KtorResponse<SuggestionsResponse> =
        client.get("v1/practice/suggestions").toKtorResponse()

    suspend fun search(query: String): KtorResponse<SearchResponse> = client.get("v1/practice/search") {
        parameter("q", query)
    }.toKtorResponse()

    suspend fun markRealMoneyShown(body: JsonObject): KtorResponse<JsonObject> =
        client.post("v1/practice/real-money/shown") {
            setBody(body)
        }.toKtorResponse()

    suspend fun saveRealMoneyAnswer(body: JsonObject): KtorResponse<JsonObject> =
        client.post("v1/practice/real-money") {
            setBody(body)
        }.toKtorResponse()

    suspend fun saveCirclesInterest(request: CirclesInterestRequest): KtorResponse<CirclesInterestResponse> =
        client.post("v1/practice/circles-interest") {
            setBody(request)
        }.toKtorResponse()

    suspend fun getSupportedCountries(): KtorResponse<SupportedCountriesResponse> =
        client.get("v1/practice/supported-countries").toKtorResponse()

    private companion object {
        const val IDEMPOTENCY_KEY = "Idempotency-Key"
    }
}

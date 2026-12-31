package com.thejawnpaul.gptinvestor.features.practice.data

import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.features.practice.data.remote.PracticeApiService
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.fullPath
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import org.junit.Test

class PracticeShareCardApiTest {

    private val png = byteArrayOf(-119, 80, 78, 71)
    private val paths = mutableListOf<String>()
    private val api = PracticeApiService(
        HttpClient(
            MockEngine { request ->
                paths += request.url.fullPath
                respond(png, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "image/png"))
            }
        ) {
            install(ContentNegotiation) { json() }
        }
    )

    @Test
    fun `should download each kind of share card as the bytes the server sent`() = runTest {
        val images = listOf(
            api.getHoldingShareCard("ZENITHBANK.NG"),
            api.getSaleShareCard("order1"),
            api.getResultsShareCard("week")
        )

        images.forEach { assertThat(it.body).isEqualTo(png) }
        assertThat(paths).containsExactly(
            "/v1/practice/holdings/ZENITHBANK.NG/share-card",
            "/v1/practice/trades/order1/share-card",
            "/v1/practice/share-card?period=week"
        ).inOrder()
    }
}

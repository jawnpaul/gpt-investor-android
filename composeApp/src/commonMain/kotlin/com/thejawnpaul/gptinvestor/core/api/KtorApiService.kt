package com.thejawnpaul.gptinvestor.core.api

import com.thejawnpaul.gptinvestor.features.authentication.data.remote.FirebaseLoginRequest
import com.thejawnpaul.gptinvestor.features.authentication.data.remote.ForgotPasswordRequest
import com.thejawnpaul.gptinvestor.features.authentication.data.remote.ForgotPasswordResponse
import com.thejawnpaul.gptinvestor.features.authentication.data.remote.LoginRequest
import com.thejawnpaul.gptinvestor.features.authentication.data.remote.LoginResponse
import com.thejawnpaul.gptinvestor.features.authentication.data.remote.ResendVerificationResponse
import com.thejawnpaul.gptinvestor.features.authentication.data.remote.SignUpRequest
import com.thejawnpaul.gptinvestor.features.authentication.data.remote.SignUpResponse
import com.thejawnpaul.gptinvestor.features.billing.data.remote.AppleVerifyRequest
import com.thejawnpaul.gptinvestor.features.billing.data.remote.VerifyPurchaseRequest
import com.thejawnpaul.gptinvestor.features.billing.data.remote.VerifyPurchaseResponse
import com.thejawnpaul.gptinvestor.features.breakdown.data.remote.BreakdownJoinRequest
import com.thejawnpaul.gptinvestor.features.breakdown.data.remote.BreakdownStatusResponse
import com.thejawnpaul.gptinvestor.features.company.data.remote.model.CompanyBriefRemote
import com.thejawnpaul.gptinvestor.features.company.data.remote.model.CompanyDetailRemoteRequest
import com.thejawnpaul.gptinvestor.features.company.data.remote.model.CompanyDetailRemoteResponse
import com.thejawnpaul.gptinvestor.features.company.data.remote.model.CompanyFinancialsRemote
import com.thejawnpaul.gptinvestor.features.company.data.remote.model.CompanyFinancialsRequest
import com.thejawnpaul.gptinvestor.features.company.data.remote.model.CompanyLogoRemote
import com.thejawnpaul.gptinvestor.features.company.data.remote.model.CompanyLogosRequest
import com.thejawnpaul.gptinvestor.features.company.data.remote.model.CompanyPriceRequest
import com.thejawnpaul.gptinvestor.features.company.data.remote.model.CompanyPriceResponse
import com.thejawnpaul.gptinvestor.features.company.data.remote.model.CompanyRemote
import com.thejawnpaul.gptinvestor.features.company.data.remote.model.MarketsResponse
import com.thejawnpaul.gptinvestor.features.company.data.remote.model.TrendingRemote
import com.thejawnpaul.gptinvestor.features.conversation.data.remote.AddToWaitlistRequest
import com.thejawnpaul.gptinvestor.features.conversation.data.remote.AddToWaitlistResponse
import com.thejawnpaul.gptinvestor.features.conversation.data.remote.AiChatRequest
import com.thejawnpaul.gptinvestor.features.conversation.data.remote.DefaultPromptRemote
import com.thejawnpaul.gptinvestor.features.conversation.data.remote.GetEntityRequest
import com.thejawnpaul.gptinvestor.features.conversation.data.remote.GetEntityResponse
import com.thejawnpaul.gptinvestor.features.digest.data.remote.model.DigestResponse
import com.thejawnpaul.gptinvestor.features.guest.data.remote.GuestLoginRequest
import com.thejawnpaul.gptinvestor.features.news.data.remote.ExplainerRemote
import com.thejawnpaul.gptinvestor.features.news.data.remote.NewsFeedRemote
import com.thejawnpaul.gptinvestor.features.news.data.remote.StoryRemote
import com.thejawnpaul.gptinvestor.features.news.data.remote.TopStoryRemote
import com.thejawnpaul.gptinvestor.features.notification.data.RegisterTokenRequest
import com.thejawnpaul.gptinvestor.features.notification.data.RegisterTokenResponse
import com.thejawnpaul.gptinvestor.features.notification.data.remote.InboxAckResponse
import com.thejawnpaul.gptinvestor.features.notification.data.remote.InboxReadAllResponse
import com.thejawnpaul.gptinvestor.features.notification.data.remote.InboxResponse
import com.thejawnpaul.gptinvestor.features.onboarding.data.remote.MarkQuestionAskedRequest
import com.thejawnpaul.gptinvestor.features.onboarding.data.remote.OnboardingSuggestionsRemote
import com.thejawnpaul.gptinvestor.features.onboarding.data.remote.OnboardingSyncResponse
import com.thejawnpaul.gptinvestor.features.onboarding.data.remote.PickedStockRequest
import com.thejawnpaul.gptinvestor.features.onboarding.data.remote.SaveOnboardingAnswersResponse
import com.thejawnpaul.gptinvestor.features.review.data.remote.ReviewPromptResponse
import com.thejawnpaul.gptinvestor.features.review.data.remote.ReviewPromptShownResponse
import com.thejawnpaul.gptinvestor.features.search.data.remote.ClearHistoryResponse
import com.thejawnpaul.gptinvestor.features.search.data.remote.SearchResponse
import com.thejawnpaul.gptinvestor.features.settings.data.remote.model.UpdateUserSettingsRequest
import com.thejawnpaul.gptinvestor.features.settings.data.remote.model.UserSettingsResponse
import com.thejawnpaul.gptinvestor.features.tidbit.data.remote.AllTidbitResponse
import com.thejawnpaul.gptinvestor.features.tidbit.data.remote.TidbitBookmarkRequest
import com.thejawnpaul.gptinvestor.features.tidbit.data.remote.TidbitBookmarkResponse
import com.thejawnpaul.gptinvestor.features.tidbit.data.remote.TidbitLikeRequest
import com.thejawnpaul.gptinvestor.features.tidbit.data.remote.TidbitLikeResponse
import com.thejawnpaul.gptinvestor.features.tidbit.data.remote.TidbitRemote
import com.thejawnpaul.gptinvestor.features.toppick.data.remote.TopPickRemote
import com.thejawnpaul.gptinvestor.features.trial.data.remote.model.StartTrialResponse
import com.thejawnpaul.gptinvestor.features.watchlist.data.remote.model.AddWatchlistBatchResponse
import com.thejawnpaul.gptinvestor.features.watchlist.data.remote.model.AddWatchlistRequest
import com.thejawnpaul.gptinvestor.features.watchlist.data.remote.model.AddWatchlistResponse
import com.thejawnpaul.gptinvestor.features.watchlist.data.remote.model.RemoveWatchlistBatchResponse
import com.thejawnpaul.gptinvestor.features.watchlist.data.remote.model.RemoveWatchlistResponse
import com.thejawnpaul.gptinvestor.features.watchlist.data.remote.model.WatchlistBatchRequest
import com.thejawnpaul.gptinvestor.features.watchlist.data.remote.model.WatchlistResponse
import com.thejawnpaul.gptinvestor.remote.TokenResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.auth.AuthCircuitBreaker
import io.ktor.client.request.accept
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.preparePost
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.encodeURLPathPart
import io.ktor.http.isSuccess
import kotlinx.serialization.json.JsonObject
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton

@Singleton
class KtorApiService(@Provided private val client: HttpClient) {
    suspend fun getCompanies(): KtorResponse<List<CompanyRemote>> = client.get("v1/companies").toKtorResponse()

    suspend fun getCompanyFinancials(request: CompanyFinancialsRequest): KtorResponse<CompanyFinancialsRemote> =
        client.post("v1/company") {
            setBody(request)
        }.toKtorResponse()

    suspend fun getOnboardingSuggestions(): KtorResponse<OnboardingSuggestionsRemote> =
        client.get("v1.1/onboarding/suggestions").toKtorResponse()

    suspend fun getTrendingTickers(): KtorResponse<List<TrendingRemote>> =
        client.get("v1.1/trending-tickers").toKtorResponse()

    suspend fun getDefaultPrompts(): KtorResponse<List<DefaultPromptRemote>> =
        client.get("v1/default-prompts").toKtorResponse()

    suspend fun getEntity(request: GetEntityRequest): KtorResponse<GetEntityResponse> = client.post("v1/get-entity") {
        setBody(request)
    }.toKtorResponse()

    suspend fun getCompanyInfo(request: CompanyDetailRemoteRequest): KtorResponse<CompanyDetailRemoteResponse> =
        client.get("v1.1/company-info") {
            parameter("ticker", request.ticker)
        }.toKtorResponse()

    suspend fun getCompanyPrice(request: CompanyPriceRequest): KtorResponse<List<CompanyPriceResponse>> =
        client.post("v1/company-price") {
            setBody(request)
        }.toKtorResponse()

    suspend fun getTopPicks(date: String): KtorResponse<List<TopPickRemote>> = client.get("v1.1/top-picks") {
        parameter("date", date)
    }.toKtorResponse()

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

    suspend fun getBreakdownStatus(): KtorResponse<BreakdownStatusResponse> =
        client.get("v1/breakdown/status").toKtorResponse()

    suspend fun joinBreakdown(request: BreakdownJoinRequest): KtorResponse<BreakdownStatusResponse> =
        client.post("v1/breakdown/join") {
            setBody(request)
        }.toKtorResponse()

    suspend fun addUserToWaitlist(request: AddToWaitlistRequest): KtorResponse<AddToWaitlistResponse> =
        client.post("v1/add-to-waitlist") {
            setBody(request)
        }.toKtorResponse()

    suspend fun getAllTidbit(page: Int = 1, pageSize: Int = 10): KtorResponse<AllTidbitResponse> =
        client.get("v1/tidbit/all-tidbit") {
            parameter("page", page)
            parameter("page_size", pageSize)
        }.toKtorResponse()

    suspend fun getLatestTidbits(page: Int = 1, pageSize: Int = 10): KtorResponse<AllTidbitResponse> =
        client.get("v1/tidbit/latest-tidbits") {
            parameter("page", page)
            parameter("page_size", pageSize)
        }.toKtorResponse()

    suspend fun getTrendingTidbit(page: Int = 1, pageSize: Int = 10): KtorResponse<AllTidbitResponse> =
        client.get("v1/tidbit/trending-tidbits") {
            parameter("page", page)
            parameter("page_size", pageSize)
        }.toKtorResponse()

    suspend fun getSavedTidbits(page: Int = 1, pageSize: Int = 10): KtorResponse<AllTidbitResponse> =
        client.get("v1/tidbit/bookmarked-tidbits") {
            parameter("page", page)
            parameter("page_size", pageSize)
        }.toKtorResponse()

    suspend fun getTodayTidbit(): KtorResponse<TidbitRemote> = client.get("v1/tidbit/today-tidbit").toKtorResponse()

    suspend fun getSingleTidbit(id: String): KtorResponse<TidbitRemote> = client.get("v1/tidbit/single-tidbit") {
        parameter("id", id)
    }.toKtorResponse()

    suspend fun likeTidbit(request: TidbitLikeRequest): KtorResponse<TidbitLikeResponse> =
        client.post("v1/tidbit/like-tidbit") {
            setBody(request)
        }.toKtorResponse()

    suspend fun unlikeTidbit(request: TidbitLikeRequest): KtorResponse<TidbitLikeResponse> =
        client.post("v1/tidbit/unlike-tidbit") {
            setBody(request)
        }.toKtorResponse()

    suspend fun bookmarkTidbit(request: TidbitBookmarkRequest): KtorResponse<TidbitBookmarkResponse> =
        client.post("v1/tidbit/bookmark-tidbit") {
            setBody(request)
        }.toKtorResponse()

    suspend fun removeBookmark(request: TidbitBookmarkRequest): KtorResponse<TidbitBookmarkResponse> =
        client.post("v1/tidbit/unbookmark-tidbit") {
            setBody(request)
        }.toKtorResponse()

    suspend fun chatAiResponse(request: AiChatRequest, block: suspend (HttpResponse) -> Unit) =
        client.preparePost("v1/ai/chat") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.execute(block)

    suspend fun loginWithEmailAndPassword(request: LoginRequest): KtorResponse<LoginResponse> =
        client.post("v1.1/login") {
            setBody(request)
        }.toKtorResponse()

    suspend fun resendVerificationEmail(request: LoginRequest): KtorResponse<ResendVerificationResponse> =
        client.post("v1.1/resend-verification") {
            setBody(request)
        }.toKtorResponse()

    suspend fun loginWithFirebase(request: FirebaseLoginRequest): KtorResponse<LoginResponse> =
        client.post("v1.1/firebase-login") {
            setBody(request)
        }.toKtorResponse()

    suspend fun signUpWithEmailAndPassword(request: SignUpRequest): KtorResponse<SignUpResponse> =
        client.post("v1.1/register") {
            setBody(request)
        }.toKtorResponse()

    suspend fun requestPasswordReset(request: ForgotPasswordRequest): KtorResponse<ForgotPasswordResponse> =
        client.post("v1.1/forgot-password") {
            setBody(request)
        }.toKtorResponse()

    suspend fun verifyPlayPurchase(request: VerifyPurchaseRequest): KtorResponse<VerifyPurchaseResponse> =
        client.post("v1/google-play/verify") {
            setBody(request)
        }.toKtorResponse()

    suspend fun refreshAccessToken(refreshToken: String): KtorResponse<TokenResponse> = client.post("v1.1/refresh") {
        header("Authorization", "Bearer $refreshToken")
    }.toKtorResponse()
    suspend fun getPagedCompanies(
        query: String? = null,
        page: Int = 1,
        sector: String? = null,
        pageSize: Int = 20,
        market: String? = null
    ): KtorResponse<com.thejawnpaul.gptinvestor.features.company.data.remote.model.AllCompanyResponse> =
        client.get("v1.1/companies") {
            if (!query.isNullOrBlank()) parameter("query", query)
            parameter("page", page)
            if (!sector.isNullOrBlank()) parameter("sector", sector)
            if (!market.isNullOrBlank()) parameter("market", market)
            parameter("page_size", pageSize)
        }.toKtorResponse()

    suspend fun getMarkets(sector: String? = null): KtorResponse<MarketsResponse> = client.get("v1.1/markets") {
        if (!sector.isNullOrBlank()) parameter("sector", sector)
    }.toKtorResponse()

    suspend fun guestLogin(request: GuestLoginRequest): KtorResponse<LoginResponse> = client.post("v1/guest-login") {
        setBody(request)
    }.toKtorResponse()

    suspend fun getReviewPrompt(): KtorResponse<ReviewPromptResponse> = client.get("v1/review-prompt").toKtorResponse()

    suspend fun markReviewPromptShown(): KtorResponse<ReviewPromptShownResponse> =
        client.post("v1/review-prompt/shown").toKtorResponse()

    suspend fun getCompanyBrief(ticker: String): KtorResponse<CompanyBriefRemote> = client.get("v1.1/brief") {
        parameter("ticker", ticker)
    }.toKtorResponse()

    suspend fun getCompanyLogos(request: CompanyLogosRequest): KtorResponse<List<CompanyLogoRemote>> =
        client.post("v1/company-logos") {
            setBody(request)
        }.toKtorResponse()

    suspend fun getSearchResults(query: String? = null): KtorResponse<SearchResponse> = client.get("v1.1/search") {
        if (!query.isNullOrBlank()) parameter("q", query)
    }.toKtorResponse()

    suspend fun clearSearchHistory(): KtorResponse<ClearHistoryResponse> =
        client.delete("v1.1/search/history").toKtorResponse()

    suspend fun syncOnboarding(installationId: String): KtorResponse<OnboardingSyncResponse> =
        client.post("v1/user/onboarding/sync") {
            header(INSTALLATION_ID_HEADER, installationId)
        }.toKtorResponse()

    suspend fun saveOnboardingAnswers(
        installationId: String,
        answers: JsonObject
    ): KtorResponse<SaveOnboardingAnswersResponse> = client.post("v1/user/onboarding") {
        header(INSTALLATION_ID_HEADER, installationId)
        setBody(answers)
    }.toKtorResponse()

    suspend fun markOnboardingQuestionAsked(
        installationId: String,
        request: MarkQuestionAskedRequest
    ): KtorResponse<JsonObject> = client.post("v1/user/onboarding/asked") {
        header(INSTALLATION_ID_HEADER, installationId)
        setBody(request)
    }.toKtorResponse()

    suspend fun savePickedStock(installationId: String, request: PickedStockRequest): KtorResponse<JsonObject> =
        client.post("v1/onboarding/picked-stock") {
            header(INSTALLATION_ID_HEADER, installationId)
            setBody(request)
        }.toKtorResponse()

    suspend fun getWatchlist(page: Int = 1, pageSize: Int = 20): KtorResponse<WatchlistResponse> =
        client.get("v1/watchlist") {
            parameter("page", page)
            parameter("page_size", pageSize)
        }.toKtorResponse()

    suspend fun addToWatchlist(request: AddWatchlistRequest): KtorResponse<AddWatchlistResponse> =
        client.post("v1/watchlist") {
            setBody(request)
        }.toKtorResponse()

    suspend fun removeFromWatchlist(ticker: String): KtorResponse<RemoveWatchlistResponse> =
        client.delete("v1/watchlist/$ticker").toKtorResponse()

    suspend fun addToWatchlistBatch(request: WatchlistBatchRequest): KtorResponse<AddWatchlistBatchResponse> =
        client.post("v1/watchlist/batch") {
            setBody(request)
        }.toKtorResponse()

    suspend fun removeFromWatchlistBatch(request: WatchlistBatchRequest): KtorResponse<RemoveWatchlistBatchResponse> =
        client.post("v1/watchlist/batch/remove") {
            setBody(request)
        }.toKtorResponse()

    suspend fun getDailyDigest(): KtorResponse<DigestResponse> = client.get("v1/digest").toKtorResponse()

    suspend fun getNewsFeed(filter: String, page: Int, pageSize: Int, asOf: Long?): KtorResponse<NewsFeedRemote> =
        client.get("v1/news") {
            parameter("filter", filter)
            parameter("page", page)
            parameter("page_size", pageSize)
            if (asOf != null) parameter("as_of", asOf)
        }.toKtorResponse()

    suspend fun getStory(id: String): KtorResponse<StoryRemote> =
        client.get("v1/news/${id.encodeURLPathPart()}").toKtorResponse()

    suspend fun getTopStory(): KtorResponse<TopStoryRemote> = client.get("v1/news/top-story").toKtorResponse()

    suspend fun getExplainer(storyId: String): KtorResponse<ExplainerRemote> =
        client.get("v1/news/${storyId.encodeURLPathPart()}/explainer").toKtorResponse()

    suspend fun getShareImage(url: String): KtorResponse<ByteArray> = client.get(url) {
        attributes.put(AuthCircuitBreaker, Unit)
        accept(ContentType.Image.PNG)
    }.toKtorResponse()

    suspend fun startFreeTrial(): KtorResponse<StartTrialResponse> = client.post("v1/trial/start").toKtorResponse()

    suspend fun getUserSettings(): KtorResponse<UserSettingsResponse> = client.get("v1/user/settings").toKtorResponse()

    suspend fun updateUserSettings(request: UpdateUserSettingsRequest): KtorResponse<UserSettingsResponse> =
        client.put("v1/user/settings") {
            setBody(request)
        }.toKtorResponse()

    suspend fun verifyApplePurchase(request: AppleVerifyRequest): KtorResponse<VerifyPurchaseResponse> =
        client.post("v1/apple/verify") {
            setBody(request)
        }.toKtorResponse()
}

private const val INSTALLATION_ID_HEADER = "X-Installation-Id"

class KtorResponse<T>(val isSuccessful: Boolean, val body: T?, val errorBody: String?, val code: Int)

suspend inline fun <reified T> HttpResponse.toKtorResponse(): KtorResponse<T> {
    val isSuccess = status.isSuccess()
    return KtorResponse(
        isSuccessful = isSuccess,
        body = if (isSuccess) body<T>() else null,
        errorBody = if (!isSuccess) bodyAsText() else null,
        code = status.value
    )
}

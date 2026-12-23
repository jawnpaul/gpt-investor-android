package com.thejawnpaul.gptinvestor.features.company.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import co.touchlab.kermit.Logger
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.api.KtorApiService
import com.thejawnpaul.gptinvestor.core.api.parseApiError
import com.thejawnpaul.gptinvestor.core.api.sessionFailure
import com.thejawnpaul.gptinvestor.core.api.toRateLimitExceeded
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.core.preferences.AppPreferences
import com.thejawnpaul.gptinvestor.core.session.SESSION_LIMIT_EVENT
import com.thejawnpaul.gptinvestor.core.session.SessionKind
import com.thejawnpaul.gptinvestor.core.session.SessionKindProvider
import com.thejawnpaul.gptinvestor.core.session.userTypeWithOnboarding
import com.thejawnpaul.gptinvestor.core.utility.toHttpsUrl
import com.thejawnpaul.gptinvestor.features.company.data.local.dao.CompanyDao
import com.thejawnpaul.gptinvestor.features.company.data.local.model.PriceChange
import com.thejawnpaul.gptinvestor.features.company.data.paging.CompanyPagingSource
import com.thejawnpaul.gptinvestor.features.company.data.remote.model.CompanyDetailRemoteRequest
import com.thejawnpaul.gptinvestor.features.company.data.remote.model.CompanyDetailRemoteResponse
import com.thejawnpaul.gptinvestor.features.company.data.remote.model.CompanyFinancialsRequest
import com.thejawnpaul.gptinvestor.features.company.data.remote.model.CompanyLogosRequest
import com.thejawnpaul.gptinvestor.features.company.domain.model.Company
import com.thejawnpaul.gptinvestor.features.company.domain.model.CompanyBrief
import com.thejawnpaul.gptinvestor.features.company.domain.model.CompanyFinancials
import com.thejawnpaul.gptinvestor.features.company.domain.model.Market
import com.thejawnpaul.gptinvestor.features.company.domain.model.SearchCompanyQuery
import com.thejawnpaul.gptinvestor.features.company.domain.model.SectorInput
import com.thejawnpaul.gptinvestor.features.company.domain.model.TrendingCompany
import com.thejawnpaul.gptinvestor.features.company.domain.model.toBrief
import com.thejawnpaul.gptinvestor.features.company.domain.repository.ICompanyRepository
import io.ktor.client.call.NoTransformationFoundException
import io.ktor.serialization.ContentConvertException
import kotlin.time.Clock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.SerializationException
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton

@Singleton(binds = [ICompanyRepository::class])
class CompanyRepository(
    private val apiService: KtorApiService,
    private val companyDao: CompanyDao,
    @Provided private val analyticsLogger: AnalyticsLogger,
    private val appPreferences: AppPreferences,
    private val sessionKindProvider: SessionKindProvider
) : ICompanyRepository {

    override suspend fun getAllSector(): Flow<Either<Failure, List<SectorInput>>> = flow {
        val list = listOf(SectorInput.AllSector)
        val companyList = companyDao.getAllCompanies()
        val default = listOf(
            SectorInput.CustomSector("Technology", sectorKey = "technology"),
            SectorInput.CustomSector("Healthcare", sectorKey = "healthcare"),
            SectorInput.CustomSector("Energy", sectorKey = "energy"),
            SectorInput.CustomSector("Financial Services", sectorKey = "financial-services"),
            SectorInput.CustomSector("Real Estate", sectorKey = "real-estate")
        )

        if (companyList.isEmpty()) {
            emit(Either.Right(list + default))
        } else {
            val sectors =
                companyList.map { it.toSector() }.filterNot { it.sectorName.lowercase() == "n/a" }
                    .toSet()

            emit(Either.Right(list + sectors))
        }
    }

    override suspend fun getCompany(ticker: String): Flow<Either<Failure, CompanyDetailRemoteResponse>> = flow {
        try {
            val response =
                apiService.getCompanyInfo(request = CompanyDetailRemoteRequest(ticker = ticker))
            if (response.isSuccessful) {
                response.body?.let {
                    emit(Either.Right(it))
                    analyticsLogger.logEvent(
                        eventName = "company-selected",
                        params = mapOf(
                            "company_ticker" to ticker,
                            "company_name" to it.name.toString()
                        )
                    )
                }
            }
        } catch (e: Exception) {
            Logger.e(e.stackTraceToString())
            emit(Either.Left(Failure.ServerError))
        }
    }

    override suspend fun getCompanyFinancials(ticker: String): Flow<Either<Failure, CompanyFinancials>> = flow {
        try {
            val request = CompanyFinancialsRequest(ticker = ticker, years = 1)
            val response = apiService.getCompanyFinancials(request)
            if (response.isSuccessful) {
                response.body?.let {
                    val domainObject = it.toDomainObject()
                    emit(Either.Right(domainObject))
                }
            }
        } catch (e: Exception) {
            Logger.e(e.stackTraceToString())
            emit(Either.Left(Failure.ServerError))
        }
    }

    override suspend fun getCompaniesInSector(sector: String?): Flow<Either<Failure, List<Company>>> = flow {
        if (sector == null) {
            val companies = companyDao.getAllCompanies().map { it.toDomainObject() }
            emit(Either.Right(companies))
        } else {
            val companies = companyDao.getCompaniesInSector(sector).map { it.toDomainObject() }
            emit(Either.Right(companies))
            analyticsLogger.logEvent(
                eventName = "industry-category-selected",
                params = mapOf("industry_name" to sector)
            )
        }
    }

    override suspend fun getTrendingCompanies(): Flow<Either<Failure, List<TrendingCompany>>> = flow {
        try {
            val response = apiService.getTrendingTickers()
            if (response.isSuccessful) {
                response.body?.let { trendingRemoteList ->
                    val trendingCompanies = trendingRemoteList.map { remote ->
                        with(remote) {
                            TrendingCompany(
                                tickerSymbol = tickerSymbol,
                                companyName = name,
                                percentageChange = percentageChange,
                                imageUrl = logo.toHttpsUrl()
                            )
                        }
                    }.sortedByDescending { it.change }.take(20)

                    emit(Either.Right(trendingCompanies))
                }
            } else {
                emit(Either.Left(if (response.code == 429) Failure.RateLimitExceeded() else Failure.ServerError))
            }
        } catch (e: Exception) {
            Logger.e(e.stackTraceToString())
            emit(Either.Left(Failure.ServerError))
        }
    }

    override suspend fun getCompanyBrief(ticker: String): Flow<Either<Failure, CompanyBrief>> = flow {
        val sessionKind = sessionKindProvider.sessionKind.first()
        val userType = sessionKind.userTypeWithOnboarding

        analyticsLogger.logEvent(
            eventName = "brief-started",
            params = mapOf("ticker" to ticker, "user_type" to userType)
        )

        val startMs = Clock.System.now().toEpochMilliseconds()
        try {
            val response = apiService.getCompanyBrief(ticker)
            if (response.isSuccessful) {
                response.body?.let {
                    analyticsLogger.logEvent(
                        eventName = "brief-completed",
                        params = buildMap {
                            put("ticker", ticker)
                            put("duration_ms", Clock.System.now().toEpochMilliseconds() - startMs)
                            put("user_type", userType)
                            it.market?.let { market -> put("market", market) }
                        }
                    )
                    emit(Either.Right(it.toBrief()))
                }
            } else {
                val failure =
                    mapBriefError(
                        response.code,
                        response.errorBody,
                        sessionKind != SessionKind.Registered,
                        ticker,
                        userType
                    )
                emit(Either.Left(failure))
            }
        } catch (e: Exception) {
            Logger.e(e.stackTraceToString())
            analyticsLogger.logEvent(
                eventName = "brief-failed",
                params = mapOf(
                    "ticker" to ticker,
                    "error_type" to e.message.toString(),
                    "user_type" to userType
                )
            )
            emit(Either.Left(e.toBriefFailure()))
        }
    }

    override suspend fun getSharedBriefTicker(briefId: String): Flow<Either<Failure, String>> = flow {
        val result = try {
            val response = apiService.getSharedBrief(briefId)
            val ticker = response.body?.ticker
            when {
                !response.isSuccessful -> Either.Left(Failure.ServerError)
                ticker.isNullOrBlank() -> Either.Left(Failure.DataError)
                else -> Either.Right(ticker)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Logger.e(e.stackTraceToString())
            Either.Left(e.toBriefFailure())
        }
        emit(result)
    }

    private fun Exception.toBriefFailure(): Failure {
        val isUnreadable =
            this is ContentConvertException ||
                this is SerializationException ||
                this is NoTransformationFoundException
        return if (isUnreadable) Failure.DataError else Failure.NetworkConnection
    }

    private fun mapBriefError(
        code: Int,
        errorBody: String?,
        hasLimitedToken: Boolean,
        ticker: String,
        userType: String
    ): Failure {
        val apiError = parseApiError(errorBody)
        val errorCode = apiError.code
        val sessionFailure = apiError.sessionFailure()

        return when {
            sessionFailure != null -> {
                logSessionLimit(sessionFailure, ticker, userType)
                sessionFailure
            }

            errorCode == "rate_limited" || code == 429 -> {
                analyticsLogger.logEvent(
                    eventName = "rate-limit-hit",
                    params = mapOf(
                        "ticker" to ticker,
                        "source" to "brief",
                        "user_type" to userType,
                        "error_code" to (errorCode ?: "none"),
                        "upgrade" to (apiError.upgrade ?: true)
                    )
                )
                analyticsLogger.logEvent(
                    eventName = "brief-failed",
                    params = mapOf(
                        "ticker" to ticker,
                        "error_type" to code,
                        "error_code" to (errorCode ?: "none"),
                        "user_type" to userType
                    )
                )
                apiError.toRateLimitExceeded()
            }

            code == 401 && hasLimitedToken -> {
                logSessionLimit(Failure.SessionExpired, ticker, userType)
                Failure.SessionExpired
            }

            else -> {
                analyticsLogger.logEvent(
                    eventName = "brief-failed",
                    params = mapOf(
                        "ticker" to ticker,
                        "error_type" to code,
                        "error_code" to (errorCode ?: "none"),
                        "user_type" to userType
                    )
                )
                Failure.ServerError
            }
        }
    }

    private fun logSessionLimit(failure: Failure, ticker: String, userType: String) {
        analyticsLogger.logEvent(
            eventName = SESSION_LIMIT_EVENT,
            params = mapOf(
                "reason" to if (failure == Failure.SessionQuotaReached) "limit" else "expired",
                "source" to "request",
                "ticker" to ticker,
                "user_type" to userType
            )
        )
    }

    override fun searchCompaniesPaged(
        query: SearchCompanyQuery,
        onTotalCount: (Int?) -> Unit
    ): Flow<PagingData<Company>> = Pager(
        config = PagingConfig(
            pageSize = CompanyPagingSource.PAGE_SIZE,
            enablePlaceholders = false,
            initialLoadSize = CompanyPagingSource.PAGE_SIZE
        ),
        pagingSourceFactory = {
            CompanyPagingSource(
                apiService = apiService,
                query = query.query.ifBlank { null },
                sector = query.sector,
                market = query.market,
                onTotalCount = onTotalCount
            )
        }
    ).flow

    override suspend fun getMarkets(sector: String?): Either<Failure, List<Market>> = try {
        val response = apiService.getMarkets(sector = sector)
        val body = response.body
        if (response.isSuccessful && body != null) {
            Either.Right(
                body.markets.map {
                    Market(
                        key = it.key,
                        name = it.name,
                        count = it.count,
                        countryFlag = it.countryFlag?.takeIf(String::isNotBlank)?.toHttpsUrl()
                    )
                }
            )
        } else {
            Either.Left(Failure.ServerError)
        }
    } catch (e: Exception) {
        Logger.e(e.stackTraceToString())
        Either.Left(Failure.NetworkConnection)
    }

    override val browseMarket: Flow<String?> get() = appPreferences.browseMarket

    override suspend fun setBrowseMarket(market: String?) {
        appPreferences.setBrowseMarket(market)
    }

    override suspend fun searchCompany(query: SearchCompanyQuery): Flow<Either<Failure, List<Company>>> = flow {
        try {
            if (query.sector == null) {
                val companies =
                    companyDao.searchAllCompanies(query = query.query)
                        .map { it.toDomainObject() }
                emit(Either.Right(companies))
            } else {
                val companies =
                    companyDao.searchCompaniesInSector(
                        query = query.query.trim(),
                        sectorKey = query.sector
                    )
                        .map { it.toDomainObject() }
                emit(Either.Right(companies))
            }
        } catch (e: Exception) {
            Logger.e(e.stackTraceToString())
            emit(Either.Left(Failure.DataError))
        }
    }

    override suspend fun searchCompaniesFromNetwork(query: String): Flow<Either<Failure, List<Company>>> = flow {
        val response = apiService.getPagedCompanies(query = query, page = 1, pageSize = 1)
        if (response.isSuccessful) {
            val companies = response.body?.data?.map { remote ->
                Company(
                    ticker = remote.ticker,
                    summary = remote.summary.orEmpty(),
                    name = remote.name,
                    logo = remote.logoUrl.orEmpty().toHttpsUrl(),
                    change = PriceChange(change = 0f, date = 1L)
                )
            } ?: emptyList()
            emit(Either.Right(companies))
        } else {
            emit(Either.Left(if (response.code == 429) Failure.RateLimitExceeded() else Failure.ServerError))
        }
    }

    override suspend fun getCompanyLogos(tickers: List<String>): Either<Failure, Map<String, String>> = try {
        val response = apiService.getCompanyLogos(CompanyLogosRequest(tickers))
        if (response.isSuccessful) {
            Either.Right(response.body?.associate { it.ticker to (it.logoUrl?.toHttpsUrl() ?: "") } ?: emptyMap())
        } else {
            Either.Left(if (response.code == 429) Failure.RateLimitExceeded() else Failure.ServerError)
        }
    } catch (e: Exception) {
        Either.Left(Failure.NetworkConnection)
    }
}

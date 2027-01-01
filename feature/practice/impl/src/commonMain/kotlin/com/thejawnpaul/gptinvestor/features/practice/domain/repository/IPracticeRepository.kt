package com.thejawnpaul.gptinvestor.features.practice.domain.repository

import androidx.paging.PagingData
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.features.practice.domain.PracticeAvailability
import com.thejawnpaul.gptinvestor.features.practice.domain.model.CheckIn
import com.thejawnpaul.gptinvestor.features.practice.domain.model.CheckInAnswer
import com.thejawnpaul.gptinvestor.features.practice.domain.model.ExchangeRates
import com.thejawnpaul.gptinvestor.features.practice.domain.model.InvestorHolding
import com.thejawnpaul.gptinvestor.features.practice.domain.model.LeaderboardEntry
import com.thejawnpaul.gptinvestor.features.practice.domain.model.LeaderboardPage
import com.thejawnpaul.gptinvestor.features.practice.domain.model.LeaderboardPeriod
import com.thejawnpaul.gptinvestor.features.practice.domain.model.LeaderboardStanding
import com.thejawnpaul.gptinvestor.features.practice.domain.model.Money
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderPreview
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderRequest
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderSide
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PlacedOrder
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeAccount
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeOrder
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeSuggestion
import com.thejawnpaul.gptinvestor.features.practice.domain.model.RealMoneyAnswer
import com.thejawnpaul.gptinvestor.features.practice.domain.model.RealMoneyCountry
import com.thejawnpaul.gptinvestor.features.practice.domain.model.ShareCard
import com.thejawnpaul.gptinvestor.features.practice.domain.model.StockSearchSection
import com.thejawnpaul.gptinvestor.features.practice.domain.model.TradesPage
import com.thejawnpaul.gptinvestor.features.practice.domain.model.TradesSummary
import kotlinx.coroutines.flow.Flow

interface IPracticeRepository : PracticeAvailability {

    val account: Flow<PracticeAccount?>

    suspend fun refreshAccount(): Flow<Either<Failure, PracticeAccount>>

    suspend fun getRates(): Flow<Either<Failure, ExchangeRates>>

    suspend fun preview(request: OrderRequest): Flow<Either<Failure, OrderPreview>>

    suspend fun placeOrder(request: OrderRequest, idempotencyKey: String): Flow<Either<Failure, PlacedOrder>>

    suspend fun cancelOrder(id: String): Flow<Either<Failure, PlacedOrder>>

    suspend fun pickStartingCash(amount: Money): Either<Failure, Unit>

    suspend fun saveReason(ticker: String, reasonId: String?): Either<Failure, Unit>

    suspend fun getCheckIn(ticker: String): Either<Failure, CheckIn>

    suspend fun answerCheckIn(ticker: String, answer: CheckInAnswer, reasonId: String? = null): Either<Failure, CheckIn>

    suspend fun getTrades(side: OrderSide?, cursor: String?): Either<Failure, TradesPage>

    fun tradesPaged(side: OrderSide?, onSummary: (TradesSummary) -> Unit): Flow<PagingData<PracticeOrder>>

    suspend fun getLeaderboard(period: LeaderboardPeriod, page: Int): Either<Failure, LeaderboardPage>

    fun leaderboardPaged(period: LeaderboardPeriod): Flow<PagingData<LeaderboardEntry>>

    suspend fun getStanding(period: LeaderboardPeriod): Flow<Either<Failure, LeaderboardStanding>>

    suspend fun getInvestorHoldings(investorNumber: Long): Either<Failure, List<InvestorHolding>>

    suspend fun getShareCard(card: ShareCard): Either<Failure, ByteArray>

    suspend fun getSuggestions(): Flow<Either<Failure, List<PracticeSuggestion>>>

    suspend fun search(query: String): Either<Failure, List<StockSearchSection>>

    suspend fun markRealMoneyAskShown(orderId: String): Either<Failure, Unit>

    suspend fun saveCirclesInterest(optionId: String): Either<Failure, Unit>

    suspend fun getRealMoneyCountries(): Either<Failure, List<RealMoneyCountry>>

    suspend fun saveRealMoneyAnswer(answer: RealMoneyAnswer): Either<Failure, Unit>
}

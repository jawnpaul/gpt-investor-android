package com.thejawnpaul.gptinvestor.features.practice.domain.repository

import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.features.practice.domain.PracticeAvailability
import com.thejawnpaul.gptinvestor.features.practice.domain.model.ExchangeRates
import com.thejawnpaul.gptinvestor.features.practice.domain.model.LeaderboardPage
import com.thejawnpaul.gptinvestor.features.practice.domain.model.LeaderboardPeriod
import com.thejawnpaul.gptinvestor.features.practice.domain.model.LeaderboardStanding
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderPreview
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderRequest
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderSide
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PlacedOrder
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeAccount
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeSuggestion
import com.thejawnpaul.gptinvestor.features.practice.domain.model.StockSearchSection
import com.thejawnpaul.gptinvestor.features.practice.domain.model.TradesPage
import kotlinx.coroutines.flow.Flow

interface IPracticeRepository : PracticeAvailability {

    val account: Flow<PracticeAccount?>

    suspend fun refreshAccount(): Flow<Either<Failure, PracticeAccount>>

    suspend fun getRates(): Flow<Either<Failure, ExchangeRates>>

    suspend fun preview(request: OrderRequest): Flow<Either<Failure, OrderPreview>>

    suspend fun placeOrder(request: OrderRequest, idempotencyKey: String): Flow<Either<Failure, PlacedOrder>>

    suspend fun cancelOrder(id: String): Flow<Either<Failure, PlacedOrder>>

    suspend fun getTrades(side: OrderSide?, cursor: String?): Either<Failure, TradesPage>

    suspend fun getLeaderboard(period: LeaderboardPeriod, page: Int): Either<Failure, LeaderboardPage>

    suspend fun getStanding(period: LeaderboardPeriod): Flow<Either<Failure, LeaderboardStanding>>

    suspend fun getSuggestions(): Flow<Either<Failure, List<PracticeSuggestion>>>

    suspend fun search(query: String): Either<Failure, List<StockSearchSection>>
}

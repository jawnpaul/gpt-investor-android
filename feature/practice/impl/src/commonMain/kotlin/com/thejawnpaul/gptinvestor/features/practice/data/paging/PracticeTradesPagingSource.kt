package com.thejawnpaul.gptinvestor.features.practice.data.paging

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeOrder
import com.thejawnpaul.gptinvestor.features.practice.domain.model.TradesPage
import com.thejawnpaul.gptinvestor.features.practice.domain.model.TradesSummary

internal class PracticeTradesPagingSource(
    private val loadPage: suspend (cursor: String?) -> Either<Failure, TradesPage>,
    private val onSummary: (TradesSummary) -> Unit
) : PagingSource<String, PracticeOrder>() {

    override fun getRefreshKey(state: PagingState<String, PracticeOrder>): String? = null

    override suspend fun load(params: LoadParams<String>): LoadResult<String, PracticeOrder> =
        when (val result = loadPage(params.key)) {
            is Either.Right -> {
                val page = result.b
                if (params.key == null) page.summary?.let(onSummary)
                LoadResult.Page(data = page.trades, prevKey = null, nextKey = page.nextCursor)
            }
            is Either.Left -> LoadResult.Error(TradesLoadException(result.a))
        }

    companion object {
        const val PAGE_SIZE = 20
    }
}

internal class TradesLoadException(val failure: Failure) : Exception(failure.toString())

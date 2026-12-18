package com.thejawnpaul.gptinvestor.features.practice.data.paging

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.features.practice.domain.model.LeaderboardEntry
import com.thejawnpaul.gptinvestor.features.practice.domain.model.LeaderboardPage

internal class PracticeLeaderboardPagingSource(
    private val loadPage: suspend (page: Int) -> Either<Failure, LeaderboardPage>
) : PagingSource<Int, LeaderboardEntry>() {

    private val seen = mutableSetOf<Long>()

    override fun getRefreshKey(state: PagingState<Int, LeaderboardEntry>): Int? = null

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, LeaderboardEntry> {
        val page = params.key ?: FIRST_PAGE
        return when (val result = loadPage(page)) {
            is Either.Right -> LoadResult.Page(
                data = result.b.entries.filter { seen.add(it.investorNumber) },
                prevKey = null,
                nextKey = if (result.b.hasMore) page + 1 else null
            )
            is Either.Left -> LoadResult.Error(LeaderboardLoadException(result.a))
        }
    }

    companion object {
        const val FIRST_PAGE = 1
        const val PAGE_SIZE = 20
    }
}

internal class LeaderboardLoadException(val failure: Failure) : Exception(failure.toString())

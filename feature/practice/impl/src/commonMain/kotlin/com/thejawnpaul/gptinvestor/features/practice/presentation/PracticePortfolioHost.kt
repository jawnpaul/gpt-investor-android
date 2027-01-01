package com.thejawnpaul.gptinvestor.features.practice.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import com.thejawnpaul.gptinvestor.features.practice.domain.PracticeTradingService
import com.thejawnpaul.gptinvestor.features.practice.domain.model.LeaderboardPeriod
import com.thejawnpaul.gptinvestor.features.practice.domain.model.ShareCard
import com.thejawnpaul.gptinvestor.features.practice.domain.model.ShareRequest
import com.thejawnpaul.gptinvestor.features.practice.presentation.ui.CirclesQuestionSheet
import com.thejawnpaul.gptinvestor.features.practice.presentation.ui.PracticeCancelSheet
import com.thejawnpaul.gptinvestor.features.practice.presentation.ui.PracticePortfolioScreen
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.CirclesQuestionEvent
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.CirclesQuestionViewModel
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticePortfolioAction
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticePortfolioEvent
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticePortfolioViewModel
import com.thejawnpaul.gptinvestor.practice.Res
import com.thejawnpaul.gptinvestor.practice.practice_cancel_failed
import com.thejawnpaul.gptinvestor.practice.practice_cancel_too_late
import com.thejawnpaul.gptinvestor.practice.practice_cancelled
import com.thejawnpaul.gptinvestor.theme.components.GiHaptics
import org.jetbrains.compose.resources.getString
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.Single

@Single(binds = [PracticePortfolio::class])
internal class PracticePortfolioHost(private val trading: PracticeTradingService) : PracticePortfolio {

    @Composable
    override fun Content(
        onOpenCompany: (ticker: String) -> Unit,
        onFindStock: () -> Unit,
        onOpenHistory: () -> Unit,
        onOpenLeaderboard: () -> Unit,
        onOpenCheckIn: (ticker: String) -> Unit,
        onMessage: (String) -> Unit,
        modifier: Modifier
    ) {
        val viewModel = koinViewModel<PracticePortfolioViewModel>()
        val state by viewModel.state.collectAsState()
        val circlesViewModel = koinViewModel<CirclesQuestionViewModel>()
        val circles by circlesViewModel.state.collectAsState()
        val haptics = LocalHapticFeedback.current
        val showMessage by rememberUpdatedState(onMessage)

        LaunchedEffect(viewModel) { viewModel.handleEvent(PracticePortfolioEvent.Refresh) }

        LaunchedEffect(viewModel) {
            viewModel.actions.collect { action ->
                when (action) {
                    PracticePortfolioAction.Cancelled -> {
                        haptics.performHapticFeedback(GiHaptics.Confirm)
                        showMessage(getString(Res.string.practice_cancelled))
                    }
                    PracticePortfolioAction.AlreadyFilled -> showMessage(getString(Res.string.practice_cancel_too_late))
                    PracticePortfolioAction.CancelFailed -> {
                        haptics.performHapticFeedback(GiHaptics.Reject)
                        showMessage(getString(Res.string.practice_cancel_failed))
                    }
                }
            }
        }

        PracticePortfolioScreen(
            state = state,
            onEvent = viewModel::handleEvent,
            onOpenHolding = { trading.openHolding(it, SOURCE_PORTFOLIO) },
            onOpenCompany = onOpenCompany,
            onFindStock = onFindStock,
            onOpenHistory = onOpenHistory,
            onOpenLeaderboard = onOpenLeaderboard,
            onOpenCheckIn = onOpenCheckIn,
            showCirclesCard = circles.showCard,
            onShowCirclesCard = { circlesViewModel.handleEvent(CirclesQuestionEvent.CardShown) },
            onOpenCircles = { circlesViewModel.handleEvent(CirclesQuestionEvent.Open) },
            onShare = { trading.share(ShareRequest(ShareCard.Results(LeaderboardPeriod.All), SOURCE_PORTFOLIO)) },
            modifier = modifier
        )

        circles.sheet?.let { sheet ->
            CirclesQuestionSheet(
                sheet = sheet,
                onChoose = { circlesViewModel.handleEvent(CirclesQuestionEvent.Choose(it)) },
                onDismiss = { circlesViewModel.handleEvent(CirclesQuestionEvent.Dismiss) }
            )
        }

        state.cancelSheet?.let { sheet ->
            PracticeCancelSheet(
                sheet = sheet,
                onConfirm = { viewModel.handleEvent(PracticePortfolioEvent.ConfirmCancel) },
                onDismiss = { viewModel.handleEvent(PracticePortfolioEvent.DismissCancel) }
            )
        }
    }
}

private const val SOURCE_PORTFOLIO = "portfolio"

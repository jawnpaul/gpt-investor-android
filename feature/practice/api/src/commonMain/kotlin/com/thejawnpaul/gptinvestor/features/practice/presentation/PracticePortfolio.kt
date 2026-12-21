package com.thejawnpaul.gptinvestor.features.practice.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

interface PracticePortfolio {
    @Composable
    fun Content(
        onOpenCompany: (ticker: String) -> Unit,
        onFindStock: () -> Unit,
        onOpenHistory: () -> Unit,
        onOpenLeaderboard: () -> Unit,
        onMessage: (String) -> Unit,
        modifier: Modifier
    )
}

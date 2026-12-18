package com.thejawnpaul.gptinvestor.features.practice.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.thejawnpaul.gptinvestor.core.navigation.CompanyRoutes
import com.thejawnpaul.gptinvestor.core.navigation.Navigator
import com.thejawnpaul.gptinvestor.core.navigation.Page
import com.thejawnpaul.gptinvestor.core.navigation.PageProvider
import com.thejawnpaul.gptinvestor.features.practice.PracticeRoutes
import com.thejawnpaul.gptinvestor.features.practice.presentation.ui.PracticeFindStockScreen
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeFindStockAction
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeFindStockViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.Single

@Single(binds = [PageProvider::class])
internal class PracticePages : PageProvider {
    override val pages = listOf(
        Page(route = PracticeRoutes.FIND_STOCK) { FindStockPage(navigator) }
    )
}

@Composable
private fun FindStockPage(navigator: Navigator) {
    val viewModel = koinViewModel<PracticeFindStockViewModel>()
    val state by viewModel.state.collectAsState()
    LaunchedEffect(viewModel) {
        viewModel.actions.collect { action ->
            when (action) {
                is PracticeFindStockAction.OpenCompany -> navigator.navigate(CompanyRoutes.detail(action.ticker))
                PracticeFindStockAction.GoBack -> navigator.popBackStack()
            }
        }
    }
    PracticeFindStockScreen(state = state, onEvent = viewModel::handleEvent)
}

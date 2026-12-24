package com.thejawnpaul.gptinvestor.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.thejawnpaul.gptinvestor.features.practice.domain.PracticeTrading
import com.thejawnpaul.gptinvestor.theme.components.GiIcons
import com.thejawnpaul.gptinvestor.theme.components.GiToastState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

@Composable
internal fun SectionLinkEffect(links: Flow<String>, navigator: Navigator) {
    LaunchedEffect(links, navigator) {
        links.collect(navigator::openLink)
    }
}

@Composable
internal fun PracticeResultEffect(toastState: GiToastState) {
    val practiceTrading = koinInject<PracticeTrading>()
    LaunchedEffect(practiceTrading) {
        practiceTrading.results.collect { result ->
            launch {
                toastState.show(
                    message = result.text,
                    icon = if (result.isQueued) GiIcons.clock else GiIcons.checkCircle
                )
            }
        }
    }
}

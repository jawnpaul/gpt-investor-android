package com.thejawnpaul.gptinvestor.features.splash

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.thejawnpaul.gptinvestor.theme.GiEasing
import com.thejawnpaul.gptinvestor.theme.GiMotion
import kotlinx.coroutines.delay

private const val START_SCREEN_HOLD_MS = 800L

@Stable
internal class StartScreenState(opensOnHome: MutableState<Boolean?>, isDone: MutableState<Boolean>) {
    var opensOnHome by opensOnHome
    var isDone by isDone
    var coinsShown by mutableStateOf(false)
    val visibility = MutableTransitionState(!this.isDone)

    val isOnTop: Boolean
        get() = opensOnHome == null || (opensOnHome == true && (visibility.currentState || !visibility.isIdle))
}

@Composable
internal fun rememberStartScreenState(hasSession: Boolean?): StartScreenState {
    val opensOnHome = rememberSaveable { mutableStateOf<Boolean?>(null) }
    val isDone = rememberSaveable { mutableStateOf(false) }
    val state = remember { StartScreenState(opensOnHome, isDone) }
    state.visibility.targetState = !state.isDone

    SideEffect {
        if (state.opensOnHome == null && hasSession != null) state.opensOnHome = hasSession
    }

    LaunchedEffect(state.coinsShown) {
        if (state.coinsShown) {
            delay(START_SCREEN_HOLD_MS)
            state.isDone = true
        }
    }
    return state
}

@Composable
internal fun StartScreenHost(
    state: StartScreenState,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable (opensOnHome: Boolean) -> Unit
) {
    Box(modifier = modifier.fillMaxSize()) {
        val opensOnHome = state.opensOnHome
        if (opensOnHome == null) {
            BlankStartScreen(isDark = isDark)
        } else if (!opensOnHome || state.isDone) {
            content(opensOnHome)
        }

        if (opensOnHome == true) {
            AnimatedVisibility(
                visibleState = state.visibility,
                enter = EnterTransition.None,
                exit = fadeOut(tween(GiMotion.SLOW, easing = GiEasing.standard))
            ) {
                CoinStartScreen(
                    isDark = isDark,
                    leaving = transition.targetState != EnterExitState.Visible,
                    onCoinsAppear = { state.coinsShown = true }
                )
            }
        }
    }
}

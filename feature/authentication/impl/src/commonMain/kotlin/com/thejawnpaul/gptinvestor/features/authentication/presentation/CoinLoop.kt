package com.thejawnpaul.gptinvestor.features.authentication.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
internal expect fun CoinLoopVideo(uri: String, onFirstFrame: () -> Unit, modifier: Modifier = Modifier)

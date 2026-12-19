package com.thejawnpaul.gptinvestor.features.splash

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
internal expect fun LoopingVideo(uri: String, leaving: Boolean, onFirstFrame: () -> Unit, modifier: Modifier = Modifier)

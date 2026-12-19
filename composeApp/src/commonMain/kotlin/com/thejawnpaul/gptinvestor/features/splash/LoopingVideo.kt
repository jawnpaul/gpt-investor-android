package com.thejawnpaul.gptinvestor.features.splash

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * A short, silent clip from the app's own files that plays on repeat with no controls (the start screen's coins).
 * [onFirstFrame] runs once the first frame is on screen, or if the clip can't play, so callers never wait forever.
 */
@Composable
internal expect fun LoopingVideo(uri: String, onFirstFrame: () -> Unit, modifier: Modifier = Modifier)

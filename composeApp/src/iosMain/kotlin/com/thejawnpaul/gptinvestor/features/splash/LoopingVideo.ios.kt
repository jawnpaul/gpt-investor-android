package com.thejawnpaul.gptinvestor.features.splash

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitViewController
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.delay
import platform.AVFoundation.AVLayerVideoGravityResizeAspect
import platform.AVFoundation.AVPlayer
import platform.AVFoundation.AVPlayerItem
import platform.AVFoundation.AVPlayerItemDidPlayToEndTimeNotification
import platform.AVFoundation.AVPlayerItemStatusFailed
import platform.AVFoundation.pause
import platform.AVFoundation.play
import platform.AVFoundation.seekToTime
import platform.AVFoundation.setMuted
import platform.AVFoundation.setPreventsDisplaySleepDuringVideoPlayback
import platform.AVKit.AVPlayerViewController
import platform.CoreMedia.CMTimeMake
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSURL
import platform.UIKit.UIColor

private const val FIRST_FRAME_POLL_MS = 16L

@OptIn(ExperimentalForeignApi::class)
@Composable
internal actual fun LoopingVideo(uri: String, leaving: Boolean, onFirstFrame: () -> Unit, modifier: Modifier) {
    val firstFrame by rememberUpdatedState(onFirstFrame)
    val url = remember(uri) { NSURL.URLWithString(uri) }
    if (url == null) {
        LaunchedEffect(Unit) { firstFrame() }
        return
    }
    val item = remember(url) { AVPlayerItem(uRL = url) }
    val player = remember(item) {
        AVPlayer(playerItem = item).apply {
            setMuted(true)
            setPreventsDisplaySleepDuringVideoPlayback(false)
        }
    }
    val controller = remember(player) {
        AVPlayerViewController().apply {
            this.player = player
            showsPlaybackControls = false
            videoGravity = AVLayerVideoGravityResizeAspect
            view.backgroundColor = UIColor.clearColor
        }
    }
    DisposableEffect(player) {
        player.play()
        val loop = NSNotificationCenter.defaultCenter.addObserverForName(
            name = AVPlayerItemDidPlayToEndTimeNotification,
            `object` = item,
            queue = NSOperationQueue.mainQueue,
            usingBlock = {
                player.seekToTime(CMTimeMake(value = 0, timescale = 1))
                player.play()
            }
        )
        onDispose {
            player.pause()
            NSNotificationCenter.defaultCenter.removeObserver(loop)
        }
    }
    LaunchedEffect(controller) {
        while (!controller.readyForDisplay && item.status != AVPlayerItemStatusFailed) delay(FIRST_FRAME_POLL_MS)
        firstFrame()
    }
    if (!leaving) UIKitViewController(factory = { controller }, modifier = modifier)
}

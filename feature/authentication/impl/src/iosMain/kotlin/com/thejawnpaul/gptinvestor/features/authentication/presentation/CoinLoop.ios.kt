package com.thejawnpaul.gptinvestor.features.authentication.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitInteropProperties
import androidx.compose.ui.viewinterop.UIKitView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.readValue
import platform.AVFoundation.AVLayerVideoGravityResizeAspectFill
import platform.AVFoundation.AVPlayerItem
import platform.AVFoundation.AVPlayerLayer
import platform.AVFoundation.AVPlayerLooper
import platform.AVFoundation.AVQueuePlayer
import platform.AVFoundation.muted
import platform.AVFoundation.pause
import platform.AVFoundation.play
import platform.AVFoundation.preventsDisplaySleepDuringVideoPlayback
import platform.CoreGraphics.CGRectZero
import platform.Foundation.NSURL
import platform.UIKit.UIColor
import platform.UIKit.UIView

@OptIn(ExperimentalForeignApi::class)
@Composable
internal actual fun CoinLoopVideo(uri: String, onFirstFrame: () -> Unit, modifier: Modifier) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val loop = remember(uri) { CoinLoopPlayer(uri) }
    DisposableEffect(loop, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> loop.player.pause()
                Lifecycle.Event.ON_RESUME -> loop.player.play()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            loop.release()
        }
    }
    UIKitView(
        factory = { PlayerLayerView(loop.player) },
        modifier = modifier,
        properties = UIKitInteropProperties(isInteractive = false, isNativeAccessibilityEnabled = false)
    )
}

@OptIn(ExperimentalForeignApi::class)
private class CoinLoopPlayer(uri: String) {
    val player = AVQueuePlayer()
    private val looper: AVPlayerLooper

    init {
        val item = AVPlayerItem(uRL = NSURL(string = uri))
        player.muted = true
        player.preventsDisplaySleepDuringVideoPlayback = false
        looper = AVPlayerLooper.playerLooperWithPlayer(player = player, templateItem = item)
        player.play()
    }

    fun release() {
        looper.disableLooping()
        player.pause()
        player.removeAllItems()
    }
}

@OptIn(ExperimentalForeignApi::class)
private class PlayerLayerView(player: AVQueuePlayer) : UIView(frame = CGRectZero.readValue()) {
    private val playerLayer = AVPlayerLayer.playerLayerWithPlayer(player).apply {
        videoGravity = AVLayerVideoGravityResizeAspectFill
    }

    init {
        backgroundColor = UIColor.blackColor
        layer.addSublayer(playerLayer)
    }

    override fun layoutSubviews() {
        super.layoutSubviews()
        playerLayer.frame = bounds
    }
}

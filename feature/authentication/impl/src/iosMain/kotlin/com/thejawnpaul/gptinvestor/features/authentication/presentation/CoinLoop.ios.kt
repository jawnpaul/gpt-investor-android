package com.thejawnpaul.gptinvestor.features.authentication.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitInteropProperties
import androidx.compose.ui.viewinterop.UIKitView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.thejawnpaul.gptinvestor.authentication.Res
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.readValue
import kotlinx.cinterop.usePinned
import org.jetbrains.compose.resources.ExperimentalResourceApi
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
import platform.Foundation.NSData
import platform.Foundation.NSURL
import platform.Foundation.create
import platform.UIKit.UIColor
import platform.UIKit.UIImage
import platform.UIKit.UIImageView
import platform.UIKit.UIView
import platform.UIKit.UIViewContentMode

@OptIn(ExperimentalForeignApi::class, ExperimentalResourceApi::class)
@Composable
internal actual fun CoinLoopVideo(uri: String, onFirstFrame: () -> Unit, modifier: Modifier) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val poster = produceState<UIImage?>(null) {
        value = UIImage.imageWithData(Res.readBytes(POSTER_PATH).toNSData())
    }.value ?: return
    var loop by remember { mutableStateOf<CoinLoopPlayer?>(null) }
    DisposableEffect(uri, lifecycleOwner) {
        val player = CoinLoopPlayer(uri)
        loop = player
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> player.player.pause()
                Lifecycle.Event.ON_RESUME -> player.player.play()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            loop = null
            player.release()
        }
    }
    val current = loop ?: return
    key(current) {
        UIKitView(
            factory = { PlayerLayerView(current.player, poster) },
            modifier = modifier,
            properties = UIKitInteropProperties(isInteractive = false, isNativeAccessibilityEnabled = false)
        )
    }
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
private class PlayerLayerView(player: AVQueuePlayer, poster: UIImage) : UIView(frame = CGRectZero.readValue()) {
    private val posterView = UIImageView(image = poster).apply {
        contentMode = UIViewContentMode.UIViewContentModeScaleToFill
    }
    private val playerLayer = AVPlayerLayer.playerLayerWithPlayer(player).apply {
        videoGravity = AVLayerVideoGravityResizeAspectFill
    }

    init {
        backgroundColor = UIColor.clearColor
        addSubview(posterView)
        layer.addSublayer(playerLayer)
    }

    override fun layoutSubviews() {
        super.layoutSubviews()
        posterView.setFrame(bounds)
        playerLayer.frame = bounds
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun ByteArray.toNSData(): NSData = usePinned {
    NSData.create(bytes = it.addressOf(0), length = size.toULong())
}

private const val POSTER_PATH = "drawable/splash_coins_poster.webp"

package com.thejawnpaul.gptinvestor.core.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.uikit.LocalUIViewController
import platform.UIKit.UIUserInterfaceStyle

@Composable
actual fun ProvideAppNightMode(isDark: Boolean?, content: @Composable () -> Unit) {
    val viewController = LocalUIViewController.current
    SideEffect {
        viewController.overrideUserInterfaceStyle = when (isDark) {
            true -> UIUserInterfaceStyle.UIUserInterfaceStyleDark
            false -> UIUserInterfaceStyle.UIUserInterfaceStyleLight
            null -> UIUserInterfaceStyle.UIUserInterfaceStyleUnspecified
        }
    }
    content()
}

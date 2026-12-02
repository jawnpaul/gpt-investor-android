package com.thejawnpaul.gptinvestor.core.platform

import androidx.compose.runtime.Composable

@Composable
expect fun ProvideAppNightMode(isDark: Boolean?, content: @Composable () -> Unit)

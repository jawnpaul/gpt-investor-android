package com.thejawnpaul.gptinvestor.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

val LocalGPTInvestorColors = staticCompositionLocalOf { gptInvestorColorsDark }

@Composable
fun GPTInvestorTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    userThemePreference: String? = null,
    systemBarsDark: Boolean? = null,
    content: @Composable () -> Unit,
) {

    val useDarkTheme = when (userThemePreference) {
        "Light" -> false
        "Dark" -> true
        "System" -> darkTheme
        else -> darkTheme
    }

    val giColors = if (useDarkTheme) giDarkColors else giLightColors
    val giType = rememberGiType()

    val gptInvestorColors = if (useDarkTheme) gptInvestorColorsDark else gptInvestorColorsLight

    SetPlatformColors(
        statusBarColor = Color.Transparent,
        navigationBarColor = Color.Transparent,
        useDarkTheme = useDarkTheme,
        darkSystemBars = systemBarsDark ?: useDarkTheme
    )

    val correctedDensity = Density(
        density = LocalDensity.current.density,
        fontScale = platformFontScale()
    )

    CompositionLocalProvider(
        LocalDensity provides correctedDensity,
        LocalGPTInvestorColors provides gptInvestorColors,
        LocalGiColors provides giColors,
        LocalGiType provides giType
    ) {
        MaterialTheme(
            colorScheme = remember(giColors) { giColors.toColorScheme() },
            typography = remember(giType) { giType.toTypography() },
            content = content
        )
    }

}

val giAuthColors = giDarkColors.copy(
    bg = Color(0xFF020203),
    raised = Color(0xFF0E0D14),
    tile = Color(0xFF0E0D14),
    muted = Color(0xFFA9A4B8),
    line = Color(0xFF3A3654),
    tileEdge = Color(0xFF3A3654),
    control = Color(0xFF3A3654),
    violet = Color(0xFFF8F7FA),
    focus = Color(0xFFF8F7FA)
)

private val giAuthColorScheme = giAuthColors.toColorScheme()

@Composable
fun GiAuthTheme(content: @Composable () -> Unit) {
    val giType = LocalGiType.current
    CompositionLocalProvider(LocalGiColors provides giAuthColors) {
        MaterialTheme(
            colorScheme = giAuthColorScheme,
            typography = remember(giType) { giType.toTypography() },
            content = content
        )
    }
}

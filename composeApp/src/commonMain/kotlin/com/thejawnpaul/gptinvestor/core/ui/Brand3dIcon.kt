package com.thejawnpaul.gptinvestor.core.ui

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import com.thejawnpaul.gptinvestor.Res
import com.thejawnpaul.gptinvestor.illustration_bell
import com.thejawnpaul.gptinvestor.illustration_diamond
import com.thejawnpaul.gptinvestor.illustration_globe
import com.thejawnpaul.gptinvestor.illustration_report
import com.thejawnpaul.gptinvestor.illustration_research_metal
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

enum class Brand3dIcon(val drawable: DrawableResource) {
    Globe(Res.drawable.illustration_globe),
    Report(Res.drawable.illustration_report),
    Bell(Res.drawable.illustration_bell),
    Diamond(Res.drawable.illustration_diamond),
    ResearchMetal(Res.drawable.illustration_research_metal)
}

@Composable
fun Brand3dImage(icon: Brand3dIcon, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(icon.drawable),
        contentDescription = null,
        modifier = modifier,
        contentScale = ContentScale.Fit
    )
}

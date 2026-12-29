package com.thejawnpaul.gptinvestor.features.settings.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.thejawnpaul.gptinvestor.Res
import com.thejawnpaul.gptinvestor.core.platform.AppLanguage
import com.thejawnpaul.gptinvestor.language
import com.thejawnpaul.gptinvestor.language_english
import com.thejawnpaul.gptinvestor.language_german
import com.thejawnpaul.gptinvestor.language_ukrainian
import com.thejawnpaul.gptinvestor.language_urdu
import com.thejawnpaul.gptinvestor.theme.GPTInvestorTheme
import com.thejawnpaul.gptinvestor.theme.GiIconSize
import com.thejawnpaul.gptinvestor.theme.GiMotion
import com.thejawnpaul.gptinvestor.theme.GiSpace
import com.thejawnpaul.gptinvestor.theme.GiTheme
import com.thejawnpaul.gptinvestor.theme.Res as GiRes
import com.thejawnpaul.gptinvestor.theme.back
import com.thejawnpaul.gptinvestor.theme.components.GiDivider
import com.thejawnpaul.gptinvestor.theme.components.GiIcons
import com.thejawnpaul.gptinvestor.theme.components.GiListGroup
import com.thejawnpaul.gptinvestor.theme.components.GiText
import com.thejawnpaul.gptinvestor.theme.components.GiTextStyle
import com.thejawnpaul.gptinvestor.theme.components.GiTopBar
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun LanguageScreen(
    selected: AppLanguage,
    onPick: (AppLanguage) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize().background(GiTheme.colors.bg)) {
        GiTopBar(
            title = stringResource(Res.string.language),
            onBack = onBack,
            backContentDescription = stringResource(GiRes.string.back)
        )
        GiListGroup(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = GiSpace.gutter, end = GiSpace.gutter, top = GiSpace.x3, bottom = GiSpace.sectionGap)
                .selectableGroup()
        ) {
            AppLanguage.entries.forEachIndexed { index, language ->
                if (index > 0) GiDivider()
                LanguageRow(language = language, selected = language == selected, onClick = { onPick(language) })
            }
        }
    }
}

@Composable
private fun LanguageRow(language: AppLanguage, selected: Boolean, onClick: () -> Unit) {
    val colors = GiTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val name = stringResource(language.nameHere)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = null,
                role = Role.RadioButton,
                onClick = onClick
            )
            .background(if (isPressed) colors.ink.copy(alpha = GiMotion.PRESSED_ALPHA) else Color.Transparent)
            .heightIn(min = GiSpace.settingsRow)
            .padding(horizontal = GiSpace.x4, vertical = GiSpace.x2),
        horizontalArrangement = Arrangement.spacedBy(GiSpace.x3),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GiText(
            text = language.ownName,
            modifier = Modifier.weight(1f),
            style = GiTextStyle.LabelRegular,
            color = if (selected) colors.violet else colors.ink
        )
        if (selected) {
            Icon(
                imageVector = GiIcons.check,
                contentDescription = null,
                modifier = Modifier.size(GiIconSize.md),
                tint = colors.violet
            )
        } else if (name != language.ownName) {
            GiText(text = name, style = GiTextStyle.MetaRelaxed, color = colors.muted, maxLines = 1)
        }
    }
}

private val AppLanguage.nameHere: StringResource
    get() = when (this) {
        AppLanguage.English -> Res.string.language_english
        AppLanguage.German -> Res.string.language_german
        AppLanguage.Ukrainian -> Res.string.language_ukrainian
        AppLanguage.Urdu -> Res.string.language_urdu
    }

@PreviewLightDark
@Composable
private fun LanguageScreenPreview() {
    GPTInvestorTheme {
        LanguageScreen(selected = AppLanguage.English, onPick = {}, onBack = {})
    }
}

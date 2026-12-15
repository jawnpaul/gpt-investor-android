package com.thejawnpaul.gptinvestor.features.authentication.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thejawnpaul.gptinvestor.authentication.Res
import com.thejawnpaul.gptinvestor.authentication.auth_legal
import com.thejawnpaul.gptinvestor.authentication.privacy_policy
import com.thejawnpaul.gptinvestor.authentication.terms
import com.thejawnpaul.gptinvestor.theme.GiEasing
import com.thejawnpaul.gptinvestor.theme.GiIconSize
import com.thejawnpaul.gptinvestor.theme.GiMotion
import com.thejawnpaul.gptinvestor.theme.GiRadius
import com.thejawnpaul.gptinvestor.theme.GiSpace
import com.thejawnpaul.gptinvestor.theme.GiTheme
import com.thejawnpaul.gptinvestor.theme.components.GiIcons
import com.thejawnpaul.gptinvestor.theme.components.GiLink
import com.thejawnpaul.gptinvestor.theme.components.GiLinkText
import com.thejawnpaul.gptinvestor.theme.components.GiLinkTextTone
import com.thejawnpaul.gptinvestor.theme.components.GiSpinner
import com.thejawnpaul.gptinvestor.theme.components.GiText
import com.thejawnpaul.gptinvestor.theme.components.GiTextStyle
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun AuthBackButton(onClick: () -> Unit, contentDescription: String, modifier: Modifier = Modifier) {
    val colors = GiTheme.colors
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) GiMotion.PRESSED_SCALE else 1f, GiMotion.snappy())
    Box(
        modifier = modifier
            .size(GiSpace.touchTarget)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(GiRadius.full)
            .border(1.dp, colors.line, GiRadius.full)
            .background(if (pressed) colors.ink.copy(alpha = GiMotion.PRESSED_ALPHA) else Color.Transparent)
            .clickable(
                interactionSource = source,
                indication = null,
                role = Role.Button,
                onClickLabel = contentDescription,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = GiIcons.caretLeft,
            contentDescription = contentDescription,
            tint = colors.ink,
            modifier = Modifier.size(GiIconSize.md)
        )
    }
}

@Composable
internal fun AuthFooterLink(prefix: String, action: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = GiTheme.colors
    val type = GiTheme.type
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val text = remember(prefix, action, colors, type, pressed) {
        buildAnnotatedString {
            withStyle(type.labelRegular.toSpanStyle().copy(color = colors.muted)) { append(prefix) }
            append(" ")
            val actionStyle = type.label.toSpanStyle().copy(
                color = colors.ink,
                background = if (pressed) colors.ink.copy(alpha = GiMotion.PRESSED_ALPHA) else Color.Unspecified
            )
            withStyle(actionStyle) { append(action.replace(' ', '\u00A0')) }
        }
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = GiSpace.touchTarget)
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, style = type.labelRegular, textAlign = TextAlign.Center)
    }
}

@Composable
internal fun AuthLegal(onTerms: () -> Unit, onPrivacy: () -> Unit, modifier: Modifier = Modifier) {
    val terms = stringResource(Res.string.terms)
    val privacy = stringResource(Res.string.privacy_policy)
    GiLinkText(
        text = stringResource(Res.string.auth_legal, terms, privacy),
        links = listOf(GiLink(terms, onTerms), GiLink(privacy, onPrivacy)),
        modifier = modifier.fillMaxWidth(),
        tone = GiLinkTextTone.Legal
    )
}

@Composable
internal fun AuthScreenTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier
            .fillMaxWidth()
            .semantics { heading() },
        style = GiTheme.type.statNumber.copy(
            fontWeight = FontWeight.Medium,
            lineHeight = 28.sp,
            textAlign = TextAlign.Center,
            lineBreak = LineBreak.Heading
        ),
        color = GiTheme.colors.ink
    )
}

@Composable
internal fun AuthProviderButton(
    text: String,
    icon: Painter,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    tintIcon: Boolean = false,
    enabled: Boolean = true,
    loading: Boolean = false
) {
    val colors = GiTheme.colors
    val content = if (filled) colors.onPrimary else colors.ink
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) GiMotion.PRESSED_SCALE else 1f, GiMotion.snappy())
    val enabledAlpha by animateFloatAsState(
        targetValue = if (enabled || loading) 1f else GiMotion.DISABLED_ALPHA,
        animationSpec = tween(GiMotion.FAST, easing = GiEasing.emphasised)
    )
    val contentAlpha by animateFloatAsState(
        targetValue = if (loading) 0f else 1f,
        animationSpec = tween(GiMotion.FAST, easing = GiEasing.emphasised)
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = ProviderButtonHeight)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = enabledAlpha
            }
            .clip(GiRadius.full)
            .then(
                if (filled) {
                    Modifier.background(colors.primary)
                } else {
                    Modifier.border(1.dp, colors.line, GiRadius.full)
                }
            )
            .background(if (pressed) content.copy(alpha = GiMotion.PRESSED_ALPHA) else Color.Transparent)
            .clickable(
                interactionSource = source,
                indication = null,
                enabled = enabled && !loading,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = ProviderButtonTextInset),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = icon,
            contentDescription = null,
            colorFilter = if (tintIcon) ColorFilter.tint(content) else null,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = ProviderIconStart - ProviderButtonTextInset)
                .size(ProviderIconSize)
                .graphicsLayer { alpha = contentAlpha }
        )
        GiText(
            text = text,
            style = GiTextStyle.Button,
            color = content,
            textAlign = TextAlign.Center,
            maxLines = 2,
            modifier = Modifier.graphicsLayer { alpha = contentAlpha }
        )
        AnimatedVisibility(
            visible = loading,
            enter = fadeIn(tween(GiMotion.FAST)) + scaleIn(GiMotion.snappy(), initialScale = 0.8f),
            exit = fadeOut(tween(GiMotion.INSTANT))
        ) {
            GiSpinner(color = content)
        }
    }
}

private val ProviderButtonHeight = 56.dp
private val ProviderButtonTextInset = 56.dp
private val ProviderIconStart = 23.dp
private val ProviderIconSize = 20.dp

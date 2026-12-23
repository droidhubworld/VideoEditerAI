package com.jugnuclip.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Text fields ke rang: peela kinara jab chuna ho, halka jab nahi; gol kone `FieldShape` se. */
val FieldShape = RoundedCornerShape(16.dp)

@Composable
fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Brand.Accent, unfocusedBorderColor = Brand.Line, focusedLabelColor = Brand.Accent, unfocusedLabelColor = Brand.Muted,
    cursorColor = Brand.Accent, focusedContainerColor = Brand.Field, unfocusedContainerColor = Brand.Field,
    focusedTextColor = Brand.Ink, unfocusedTextColor = Brand.Ink, errorBorderColor = Brand.Bad,
)

/** Goli button: `filled` = gradient (mukhya kaam), warna gehri goli + kinara (dusra kaam). Hover par rang gehra. */
@Composable
fun PillButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, filled: Boolean = false, danger: Boolean = false, enabled: Boolean = true) {
    val src = remember { MutableInteractionSource() }
    val hovered by src.collectIsHoveredAsState(); val pressed by src.collectIsPressedAsState()
    val shape = RoundedCornerShape(99.dp)
    // Click effect: dabane par chhota hokar dab jata hai, chhodne par wapas ubharta hai
    val scale by androidx.compose.animation.core.animateFloatAsState(if (pressed && enabled) 0.92f else 1f,
        androidx.compose.animation.core.spring(0.5f, androidx.compose.animation.core.Spring.StiffnessMedium), label = "pillScale")
    val face = when { !enabled -> SolidColor(Brand.Off); danger -> SolidColor(Brand.Bad); filled -> Brand.Main; else -> SolidColor(if (hovered) Brand.Line else Brand.Field) }
    Box(
        modifier.height(48.dp).graphicsLayer { scaleX = scale; scaleY = scale; alpha = if (pressed && enabled) 0.85f else 1f }.background(face, shape)
            .then(if (filled || danger || !enabled) Modifier else Modifier.border(BorderStroke(1.dp, if (hovered) Brand.Accent else Brand.Line), shape))
            .hoverable(src).clickable(interactionSource = src, indication = null, enabled = enabled, onClick = onClick).padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = if (!enabled) Brand.Muted else if (filled || danger) Brand.OnAccent else Brand.Ink, fontWeight = FontWeight.Bold, maxLines = 1, textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
}

enum class BtnTone { Primary, Accent, Light, Danger }

/** Chhota button: Primary / Accent = peela, Light = gehra, Danger = lal. `small` = tang (card ke andar ke kaam). */
@Composable
fun Btn3D(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, tone: BtnTone = BtnTone.Primary, enabled: Boolean = true, small: Boolean = false) {
    val src = remember { MutableInteractionSource() }
    val hovered by src.collectIsHoveredAsState()
    val shape = RoundedCornerShape(if (small) 10.dp else 12.dp)
    val light = tone == BtnTone.Light
    val face = when { !enabled -> SolidColor(Brand.Off); tone == BtnTone.Danger -> SolidColor(Brand.Bad); light -> SolidColor(if (hovered) Brand.Line else Brand.Field); else -> Brand.Main }
    Box(
        modifier.height(if (small) 38.dp else 48.dp).background(face, shape).then(if (light && enabled) Modifier.border(BorderStroke(1.dp, if (hovered) Brand.Accent else Brand.Line), shape) else Modifier)
            .hoverable(src).clickable(interactionSource = src, indication = null, enabled = enabled, onClick = onClick).padding(horizontal = if (small) 12.dp else 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (!enabled) Brand.Muted else if (light) Brand.Ink else Brand.OnAccent, fontWeight = FontWeight.Bold, maxLines = 1,
            style = if (small) androidx.compose.material3.MaterialTheme.typography.labelLarge else androidx.compose.material3.MaterialTheme.typography.titleSmall)
    }
}

/** Screen ka sabse bada peela button (login, Start): kaam chalte waqt chakra, band ho to sleti. */
@Composable
fun Button3D(enabled: Boolean, busy: Boolean, onClick: () -> Unit, compact: Boolean = false, content: @Composable () -> Unit) {
    val live = enabled && !busy
    Box(Modifier.fillMaxWidth().height(if (compact) 44.dp else 54.dp).clip(RoundedCornerShape(14.dp)).background(if (enabled || busy) Brand.Main else SolidColor(Brand.Off)).clickable(enabled = live, onClick = onClick), contentAlignment = Alignment.Center) {
        if (busy) androidx.compose.material3.CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp, color = Brand.OnAccent)
        else CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides if (enabled) Brand.OnAccent else Brand.Muted) { content() }
    }
}

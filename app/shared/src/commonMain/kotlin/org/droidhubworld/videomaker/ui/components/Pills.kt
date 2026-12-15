package org.droidhubworld.videomaker.ui.components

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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Text fields ke rang: gehra baingani kinara jab chuna ho, halka jab nahi; gol kone `FieldShape` se. */
val FieldShape = RoundedCornerShape(16.dp)

@Composable
fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Brand.Violet, unfocusedBorderColor = Color(0xFFD9D0F7), focusedLabelColor = Brand.Violet, unfocusedLabelColor = Brand.Muted,
    cursorColor = Brand.Violet, focusedContainerColor = Color.White, unfocusedContainerColor = Color(0xFFFCFBFF),
    focusedTextColor = Brand.Ink, unfocusedTextColor = Brand.Ink, errorBorderColor = Color(0xFFE5384F),
)

/** Goli button: `filled` = gradient (mukhya kaam), warna safed goli + baingani kinara (dusra kaam). Hover par rang gehra. */
@Composable
fun PillButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, filled: Boolean = false, danger: Boolean = false, enabled: Boolean = true) {
    val src = remember { MutableInteractionSource() }
    val hovered by src.collectIsHoveredAsState(); val pressed by src.collectIsPressedAsState()
    val shape = RoundedCornerShape(99.dp)
    // Click effect: dabane par chhota hokar dab jata hai, chhodne par wapas ubharta hai
    val scale by androidx.compose.animation.core.animateFloatAsState(if (pressed && enabled) 0.92f else 1f,
        androidx.compose.animation.core.spring(0.5f, androidx.compose.animation.core.Spring.StiffnessMedium), label = "pillScale")
    val bg: Brush = when {
        !enabled -> Brush.horizontalGradient(listOf(Color(0xFFC9C4E6), Color(0xFFD9D4EE)))
        danger -> Brush.linearGradient(listOf(Color(0xFFE5384F), Brand.Orange))
        filled -> Brand.Main
        hovered -> Brush.horizontalGradient(listOf(Color(0xFFF1EBFF), Color(0xFFF1EBFF)))
        else -> Brush.horizontalGradient(listOf(Color.White, Color.White))
    }
    Box(
        modifier.height(48.dp).graphicsLayer { scaleX = scale; scaleY = scale; alpha = if (pressed && enabled) 0.85f else 1f }.background(bg, shape).then(if (filled || danger || !enabled) Modifier else Modifier.border(BorderStroke(1.5.dp, if (hovered) Brand.Violet else Color(0xFFD9D0F7)), shape))
            .hoverable(src).clickable(interactionSource = src, indication = null, enabled = enabled, onClick = onClick).padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = if (filled || danger || !enabled) Color.White else Brand.Violet, fontWeight = FontWeight.Bold, maxLines = 1, textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
}

enum class BtnTone { Primary, Accent, Light, Danger }

/**
 * Chhota 3D button: neeche 4dp ki gehri patti, upar rangeen chehra. Hover par ubharta hai, dabane par patti par baith jata hai.
 * Light = safed chehra + baingani likhawat (dusre kaam), Danger = lal (hatane ke kaam). `small` = tang (card ke andar ke kaam).
 */
@Composable
fun Btn3D(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, tone: BtnTone = BtnTone.Primary, enabled: Boolean = true, small: Boolean = false) {
    val src = remember { MutableInteractionSource() }
    val hovered by src.collectIsHoveredAsState(); val pressed by src.collectIsPressedAsState()
    val slab = 4.dp
    val h = if (small) 36.dp else 46.dp
    val shape = RoundedCornerShape(if (small) 12.dp else 16.dp)
    val face: Brush = when {
        !enabled -> Brush.horizontalGradient(listOf(Color(0xFFD9D4EE), Color(0xFFE4E0F4)))
        tone == BtnTone.Primary -> Brush.horizontalGradient(listOf(Brand.Violet, Brand.Magenta))
        tone == BtnTone.Accent -> Brush.horizontalGradient(listOf(Brand.Magenta, Brand.Orange))
        tone == BtnTone.Danger -> Brush.horizontalGradient(listOf(Color(0xFFE5384F), Color(0xFFFF6A3D)))
        else -> Brush.horizontalGradient(listOf(Color.White, if (hovered) Color(0xFFF1EBFF) else Color.White))
    }
    val edge = when {
        !enabled -> Color(0xFFB9B3D6)
        tone == BtnTone.Primary -> Brand.Indigo
        tone == BtnTone.Accent -> Color(0xFF8E1F6B)
        tone == BtnTone.Danger -> Color(0xFF9B1C2C)
        else -> Color(0xFFC9BDF6)
    }
    val dy by androidx.compose.animation.core.animateDpAsState(
        if (pressed && enabled) slab else if (hovered && enabled) (-2).dp else 0.dp,
        androidx.compose.animation.core.spring(0.6f, androidx.compose.animation.core.Spring.StiffnessMedium), label = "btnY",
    )
    Box(modifier.height(h + slab).width(IntrinsicSize.Max)) { // Row me ho to text jitni chaudai; fillMaxWidth dene par poori
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(h).background(edge, shape))
        Box(
            Modifier.fillMaxWidth().height(h).offset(y = dy).background(face, shape)
                .then(if (tone == BtnTone.Light && enabled) Modifier.border(BorderStroke(1.5.dp, if (hovered) Brand.Violet else Color(0xFFD9D0F7)), shape) else Modifier)
                .hoverable(src).clickable(interactionSource = src, indication = null, enabled = enabled, onClick = onClick).padding(horizontal = if (small) 12.dp else 18.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text, color = if (!enabled) Color.White else if (tone == BtnTone.Light) Brand.Violet else Color.White, fontWeight = FontWeight.Bold, maxLines = 1,
                style = if (small) androidx.compose.material3.MaterialTheme.typography.labelLarge else androidx.compose.material3.MaterialTheme.typography.titleSmall)
        }
    }
}

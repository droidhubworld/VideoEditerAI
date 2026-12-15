package org.droidhubworld.videomaker.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * FilterChip ki jagah: chuna hua = rangeen gradient goli + safed likhawat; na chuna = safed goli, halka kinara.
 * Hover par halka ubharta hai (purana dhundhla bhura dabba nahi). Signature FilterChip jaisi hi: (selected, onClick, label).
 */
@Composable
fun Chip3D(selected: Boolean, onClick: () -> Unit, label: @Composable () -> Unit, modifier: Modifier = Modifier) {
    val src = remember { MutableInteractionSource() }
    val hovered by src.collectIsHoveredAsState(); val pressed by src.collectIsPressedAsState()
    val lift by animateFloatAsState(if (pressed) 0.96f else if (hovered) 1.05f else 1f, spring(0.6f, Spring.StiffnessMedium), label = "chip")
    val border by animateColorAsState(if (hovered) Brand.Violet else Color(0xFFD9D0F7), label = "chipBorder")
    val shape = RoundedCornerShape(99.dp)
    Box(
        modifier.graphicsLayer { scaleX = lift; scaleY = lift }
            .shadow(if (selected) 8.dp else if (hovered) 5.dp else 1.dp, shape, ambientColor = Brand.Magenta, spotColor = Brand.Violet)
            .then(if (selected) Modifier.background(Brand.Main, shape) else Modifier.background(Color.White, shape))
            .then(if (selected) Modifier else Modifier.background(Color.Transparent, shape))
            .hoverable(src).clickable(interactionSource = src, indication = null, onClick = onClick),
    ) {
        Surface(color = Color.Transparent, border = if (selected) null else BorderStroke(1.5.dp, border), shape = shape) {
            Box(Modifier.padding(horizontal = 18.dp, vertical = 9.dp)) {
                CompositionLocalProvider(LocalContentColor provides if (selected) Color.White else Brand.Ink) {
                    ProvideTextStyle(MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)) { label() }
                }
            }
        }
    }
}

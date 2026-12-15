package org.droidhubworld.videomaker.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/**
 * 3D slider: dhansi hui (andar ki taraf dabi) moti patri, uspar rangeen bhari hui gradient patti jisme upar chamak,
 * aur ubhra kaanch jaisa golaa "thumb" jo pakadne par bada hota hai aur uski parchhai gehri.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun Slider3D(value: Float, onValueChange: (Float) -> Unit, valueRange: ClosedFloatingPointRange<Float>, modifier: Modifier = Modifier) {
    val src = remember { MutableInteractionSource() }
    val dragged by src.collectIsDraggedAsState(); val hovered by src.collectIsHoveredAsState()
    val grow by animateFloatAsState(if (dragged) 1.18f else if (hovered) 1.08f else 1f, spring(0.6f, Spring.StiffnessMedium), label = "thumb")
    val state = remember(valueRange.start, valueRange.endInclusive) { SliderState(value, 0, valueRange) }
    if (state.value != value) state.value = value // bahar se badla (jaise load ke baad) to patti bhi badle
    Slider(
        state = state, onValueChange = { v -> state.value = v; onValueChange(v) }, modifier = modifier.hoverable(src), interactionSource = src,
        colors = SliderDefaults.colors(thumbColor = Color.Transparent, activeTrackColor = Color.Transparent, inactiveTrackColor = Color.Transparent),
        thumb = {
            Box(
                Modifier.size(30.dp).graphicsLayer { scaleX = grow; scaleY = grow }
                    .shadow(if (dragged) 4.dp else 9.dp, CircleShape, ambientColor = Brand.Violet, spotColor = Brand.Magenta)
                    .background(Brush.linearGradient(listOf(Color.White, Color(0xFFE6DEFF))), CircleShape)
                    .border(BorderStroke(3.dp, Brush.linearGradient(listOf(Brand.Violet, Brand.Magenta))), CircleShape),
                contentAlignment = Alignment.Center,
            ) { Box(Modifier.size(10.dp).background(Brand.Main, CircleShape)) }
        },
        track = { st ->
            val frac = ((st.value - valueRange.start) / (valueRange.endInclusive - valueRange.start)).coerceIn(0f, 1f)
            BoxWithConstraints(Modifier.fillMaxWidth().height(14.dp)) {
                val shape = RoundedCornerShape(99.dp)
                // dhansi hui patri
                Box(Modifier.matchParentSize().background(Color(0xFFE4DDFB), shape).border(BorderStroke(1.dp, Color(0xFFC9BDF6)), shape))
                // bhari hui patti + upar chamak
                Box(Modifier.fillMaxHeight().width(maxWidth * frac).shadow(3.dp, shape, ambientColor = Brand.Magenta, spotColor = Brand.Magenta).background(Brand.Main, shape)) {
                    Box(Modifier.align(Alignment.TopCenter).padding(horizontal = 4.dp, vertical = 2.dp).fillMaxWidth().height(4.dp).background(Color.White.copy(alpha = 0.35f), shape))
                }
            }
        },
    )
}

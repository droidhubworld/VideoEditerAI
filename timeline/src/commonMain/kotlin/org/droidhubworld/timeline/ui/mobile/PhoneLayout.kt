package org.droidhubworld.timeline.ui.mobile

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

/** Animation ki sheet + chhoti timeline + chalane ki patti (dp). */
private const val TALL = 440f
/** Chhota popup (Mask, Arrange layers): neeche bas itna, uske upar asli timeline khuli aur khisakti hui. */
private const val SMALL = 182f

/**
 * Phone ka dhancha: upar preview (beech ki patti khinch kar bada-chhota), chalane ki patti, timeline, tools.
 * `cap`: koi sheet khuli ho to preview ko isse zyada jagah nahi. `sheets`: poore parde ke upar chadhne wali cheezein.
 */
@Composable
internal fun BoxWithConstraintsScope.PhoneLayout(
    full: Boolean, voice: Boolean, recording: Boolean, cap: Float,
    stage: @Composable BoxScope.() -> Unit, quickBar: @Composable () -> Unit, tracks: @Composable (Modifier) -> Unit,
    tools: @Composable () -> Unit, panels: @Composable () -> Unit, tool: Int, toolSheet: @Composable (Int) -> Unit,
    /** Popup ke upar ki chhoti timeline; null = is waqt nahi. `inTracks`: popup neeche ki patti ki jagah khula hai (Animation). */
    mini: (@Composable () -> Unit)?, inTracks: Boolean,
    /** Popup poori timeline nahi dhakta, sirf neeche ki patti ki jagah leta hai. */
    small: Boolean,
    sheets: @Composable BoxWithConstraintsScope.() -> Unit,
) {
    var share by remember { mutableStateOf(0.56f) }   // preview ko kitni jagah
    val height = maxHeight
    Column(Modifier.fillMaxSize()) {
        // chhoti timeline ki jagah preview se: popup ke control utne hi rahein
        val top = when {
            small -> minOf(share, maxOf(.34f, 1 - (SMALL + 222f) / height.value))   // baaki me chalane ki patti aur ~155 dp timeline
            mini == null -> minOf(share, cap)
            inTracks -> minOf(share, cap, maxOf(.2f, 1 - TALL / height.value))   // chhote phone par bhi patti Animation ki sheet ke neeche na dabe
            else -> maxOf(.2f, minOf(share, cap) - MINI / height.value)
        }
        Box(Modifier.fillMaxWidth().weight(if (full) 1f else top)) { stage() }
        if (full && !voice) return@Column
        val density = LocalDensity.current.density
        Box(Modifier.fillMaxWidth().height(16.dp).pointerInput(height) {
            detectVerticalDragGestures { change, dy -> change.consume(); share = (share + dy / density / height.value).coerceIn(0.35f, 0.66f) }
        }, contentAlignment = Alignment.Center) { Box(Modifier.width(48.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Mo.Dim)) }

        Box(Modifier.fillMaxWidth().weight(1f - top)) {
            var bar by remember { mutableStateOf(0) }   // chalane wali patti ki unchai (pixel)
            var shown by remember { mutableStateOf(0) }   // band hote waqt bhi wahi sheet dikhe
            if (tool != 0 && !small) shown = tool
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxWidth().weight(1f)) {
                    Column(Modifier.fillMaxSize()) {
                        Box(Modifier.onSizeChanged { bar = it.height }) { quickBar() }
                        if (mini != null && inTracks) Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { mini() }
                        else tracks(Modifier.fillMaxWidth().weight(1f))
                    }
                    if (recording) Box(Modifier.matchParentSize().pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() } } })
                }
                if (small) Box(Modifier.fillMaxWidth().height(SMALL.dp).background(Mo.Bg)) { toolSheet(tool) } else tools()
            }
            panels()
            // clip ke tool ki sheet: chalane wali patti ke neeche sab kuchh dhak leti hai
            androidx.compose.animation.AnimatedVisibility(tool != 0 && !small, Modifier.fillMaxSize().padding(top = (bar / density).dp),
                enter = slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(180)),
                exit = slideOutVertically(tween(220, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(180))) {
                Column(Modifier.fillMaxSize()) {
                    if (mini != null) mini()
                    // chhoti sheet (Volume) ke neeche se timeline aur menu na jhaanken, na dabein
                    Box(Modifier.fillMaxWidth().weight(1f).background(Mo.Bg).pointerInput(Unit) { }) { if (shown != 0) toolSheet(shown) }
                }
            }
        }
    }
    sheets()
}

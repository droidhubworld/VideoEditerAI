package org.droidhubworld.timeline.ui.mobile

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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

/**
 * Phone ka dhancha: upar preview (beech ki patti khinch kar bada-chhota), chalane ki patti, timeline, tools.
 * `cap`: koi sheet khuli ho to preview ko isse zyada jagah nahi. `sheets`: poore parde ke upar chadhne wali cheezein.
 */
@Composable
internal fun BoxWithConstraintsScope.PhoneLayout(
    full: Boolean, voice: Boolean, recording: Boolean, cap: Float,
    stage: @Composable BoxScope.() -> Unit, quickBar: @Composable () -> Unit, tracks: @Composable (Modifier) -> Unit,
    tools: @Composable () -> Unit, panels: @Composable () -> Unit, sheets: @Composable BoxWithConstraintsScope.() -> Unit,
) {
    var share by remember { mutableStateOf(0.6f) }   // preview ko kitni jagah
    val height = maxHeight
    Column(Modifier.fillMaxSize()) {
        val top = minOf(share, cap)
        Box(Modifier.fillMaxWidth().weight(if (full) 1f else top)) { stage() }
        if (full && !voice) return@Column
        val density = LocalDensity.current.density
        Box(Modifier.fillMaxWidth().height(16.dp).pointerInput(height) {
            detectVerticalDragGestures { change, dy -> change.consume(); share = (share + dy / density / height.value).coerceIn(0.35f, 0.66f) }
        }, contentAlignment = Alignment.Center) { Box(Modifier.width(48.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Mo.Dim)) }

        Box(Modifier.fillMaxWidth().weight(1f - top)) {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxWidth().weight(1f)) {
                    Column(Modifier.fillMaxSize()) {
                        quickBar()
                        tracks(Modifier.fillMaxWidth().weight(1f))
                    }
                    if (recording) Box(Modifier.matchParentSize().pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() } } })
                }
                tools()
            }
            panels()
        }
    }
    sheets()
}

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

/** Popup ki unchai (dp). Uske upar asli timeline khuli aur khisakti hui; lamba popup apne andar upar-neeche khiskta hai. `tool` = `toolNow()`, 0 = koi nahi. */
internal fun popupHeight(tool: Int) = when (tool) { 0 -> 0f; 6, 7, 8, 9, 26, 30, 32 -> 182f; 1, 2, 3, 4, 5, 31 -> 206f; 10 -> 236f; 12 -> 206f; 17, 18 -> 296f; 29 -> 300f; else -> 264f }

/**
 * Phone ka dhancha: upar preview (beech ki patti khinch kar bada-chhota), chalane ki patti, timeline, tools.
 * `cap`: popup ke bina bhi preview ko isse zyada jagah nahi (record, export). `sheets`: poore parde ke upar chadhne wali cheezein.
 */
@Composable
internal fun BoxWithConstraintsScope.PhoneLayout(
    full: Boolean, voice: Boolean, recording: Boolean, cap: Float,
    stage: @Composable BoxScope.() -> Unit, quickBar: @Composable () -> Unit, tracks: @Composable (Modifier) -> Unit,
    tools: @Composable () -> Unit, panels: @Composable () -> Unit, tool: Int, toolSheet: @Composable (Int) -> Unit,
    /** Popup poori timeline nahi dhakta, sirf neeche ki patti ki jagah, itna uncha (0 = koi popup nahi). */
    popup: Float,
    sheets: @Composable BoxWithConstraintsScope.() -> Unit,
) {
    var share by remember { mutableStateOf(0.56f) }   // preview ko kitni jagah
    val height = maxHeight
    @Suppress("NAME_SHADOWING") val popup = minOf(popup, height.value * .41f)   // chhote phone par bhi timeline ki kam se kam do patti bachein
    Column(Modifier.fillMaxSize()) {
        val top = if (popup > 0f) minOf(share, maxOf(.34f, 1 - (popup + 222f) / height.value)) else minOf(share, cap)   // popup ho to baaki me chalane ki patti aur ~155 dp timeline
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
                if (popup > 0f) Box(Modifier.fillMaxWidth().height(popup.dp).background(Mo.Bg)) { toolSheet(tool) } else tools()
            }
            panels()
        }
    }
    sheets()
}

package org.droidhubworld.timeline.ui.mobile

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

/**
 * Popup teen tarah ke (user ka faisla, 28 disambar):
 * chuni cheez ko badalne wale = itne dp, chuni patti upar dikhti rahe; chunne / jodne wale = `OVER`, poori timeline ke upar; lambi soochi (Sound, Sticker) = `TALL`, poora parda.
 * `tool` = `toolNow()`, 0 = koi nahi; `adding` = kuchh naya chun rahe hain (chuni cheez ko badal nahi rahe).
 * Android ke akshar computer ke test se unche bante hain (har qataar ~4 dp): emulator par dekh kar hi kam karo.
 */
internal fun popupHeight(tool: Int, adding: Boolean = true) = when (tool) {
    0 -> 0f
    20 -> TALL
    22 -> if (adding) TALL else 264f
    1, 2, 3, 4, 5, 31, 32 -> OVER   // Filters, Transitions, Effects, Animation: hamesha poori timeline ke upar, chunne ke baad bhi (user, 29 disambar)
    17, 19, 23, 24, 25, 27, 28, 29, 35, 37 -> OVER
    21 -> if (adding) OVER else 264f
    6 -> if (adding) OVER else 256f   // icon, slider aur "sab par" teeno
    12 -> 238f
    34 -> if (adding) OVER else 182f   // Collage ke template poori timeline ke upar, preview khula
    8, 26 -> if (adding) OVER else 182f   // Graphs me apni curve khul gayi
    30 -> 226f   // Arrange layers: tasveerein, naam aur button poore
    7, 9, 36 -> 182f
    10 -> if (adding) OVER else 258f   // Curve ka graph bada chahiye
    else -> 264f
}

/** Lambi soochi wala popup: lagbhag poore parde par, preview ke upar. */
internal const val TALL = -1f
/** Chalane ki patti ke theek neeche se: poori timeline ke upar. */
internal const val OVER = -2f
/** Khula popup timeline ka neeche se itna (dp) hissa dhakta hai. */
internal val LocalCover = compositionLocalOf { 0f }
private const val BAR = 44f           // chalane ki patti
private const val TRACK_LEAST = 80f   // popup ke upar kam se kam itni timeline: samay ki patti aur ek track
private const val POPUP_LEAST = 200f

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
    popup: Float, onOutside: () -> Unit = {},
    sheets: @Composable BoxWithConstraintsScope.() -> Unit,
) {
    var share by remember { mutableStateOf(0.56f) }   // preview ko kitni jagah
    val height = maxHeight
    Column(Modifier.fillMaxSize()) {
        // popup khulne par preview aur chalane ki patti apni jagah aur naap me hi rahte hain: popup sirf timeline ke neeche ke hisse par chadhta hai.
        // Jagah kam ho to popup chhota (uska saaman khiskta hai); bahut chhote phone par hi preview thoda ghatta hai.
        val room = height.value - 16f
        fun spare(share: Float) = room * (1 - share) - BAR - TRACK_LEAST
        val low = popup > 0f || popup == OVER   // timeline ke hisse me khulne wala
        val tall = if (popup == OVER) maxOf(POPUP_LEAST, room * (1 - share) - BAR) else if (popup > 0f) minOf(popup, maxOf(POPUP_LEAST, spare(share))) else 0f
        val top = if (popup == OVER) share - maxOf(0f, tall + BAR - room * (1 - share)) / room else if (popup > 0f) share - maxOf(0f, tall - spare(share)) / room else minOf(share, cap)
        Box(Modifier.fillMaxWidth().weight(if (full) 1f else top)) { stage() }
        if (full && !voice) return@Column
        val density = LocalDensity.current.density
        Box(Modifier.fillMaxWidth().height(16.dp).pointerInput(height) {
            detectVerticalDragGestures { change, dy -> change.consume(); share = (share + dy / density / height.value).coerceIn(0.35f, 0.66f) }
        }, contentAlignment = Alignment.Center) { Box(Modifier.width(48.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Mo.Dim)) }

        Box(Modifier.fillMaxWidth().weight(1f - top)) {
            var foot by remember { mutableStateOf(0f) }   // tools ki patti ki unchai: popup khulne par bhi utni jagah chhooti rahe, warna timeline hil jati
            CompositionLocalProvider(LocalCover provides (tall - foot).coerceAtLeast(0f)) { Column(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxWidth().weight(1f)) {
                    Column(Modifier.fillMaxSize()) {
                        quickBar()
                        tracks(Modifier.fillMaxWidth().weight(1f))
                    }
                    if (recording) Box(Modifier.matchParentSize().pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() } } })
                }
                if (low) Spacer(Modifier.height(foot.dp)) else Box(Modifier.fillMaxWidth().onSizeChanged { foot = it.height / density }) { tools() }
            } }
            if (low) {
                val rise = remember { Animatable(1f) }
                LaunchedEffect(Unit) { rise.animateTo(0f, tween(180)) }   // neeche se chadhta hua
                Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(tall.dp).graphicsLayer { translationY = rise.value * size.height }) { CompositionLocalProvider(LocalFixedSheet provides true, LocalBarOnTop provides true) { toolSheet(tool) } }
            }
            panels()
        }
    }
    if (popup == TALL) {
        val rise = remember { Animatable(1f) }
        LaunchedEffect(Unit) { rise.animateTo(0f, tween(220)) }
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = 1f - rise.value }.background(Color.Black.copy(alpha = .5f)).pointerInput(Unit) { detectTapGestures { onOutside() } })
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(.94f).graphicsLayer { translationY = rise.value * size.height }) { CompositionLocalProvider(LocalFixedSheet provides true, LocalBarOnTop provides false) { toolSheet(tool) } }
    }
    sheets()
}

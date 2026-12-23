package org.droidhubworld.timeline.ui.desktop

import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import org.droidhubworld.timeline.model.Timeline
import org.droidhubworld.timeline.model.TimelineModel

/** Library ka card kahan girta hai: kisi samay par, kisi clip par, ya do clip ke jod par. */
internal enum class Aim { TIME, CLIP, CUT }

/** Khinchi ja rahi library ki cheez (media ke alawa). `wide` = lambi patti (awaaz); `drop` ko second milta hai. */
internal class DragCard(val name: String, val aim: Aim, val wide: Boolean = false, val picture: (@Composable BoxScope.() -> Unit)? = null, val drop: (Double) -> Unit)

/** Baayen panel se khinch kar laayi ja rahi cheez; `area` aur `second` timeline bharti hai. */
internal class MediaDrag {
    var item by mutableStateOf<MediaItem?>(null)
    var card by mutableStateOf<DragCard?>(null)
    var at by mutableStateOf(Offset.Zero)
    var area = Rect.Zero
    var second: (Float) -> Double = { 0.0 }
    val busy get() = item != null || card != null
    val over get() = busy && area.contains(at)

    /** Card is pal kis clip par (`CLIP`) ya kis clip se pehle wale jod par (`CUT`) girega; -1 = kahin nahi. */
    fun target(t: Timeline): Int {
        val card = card?.takeIf { over } ?: return -1
        return when (card.aim) { Aim.TIME -> -1; Aim.CLIP -> clipAt(t, second(at.x)); Aim.CUT -> nearestCut(t, second(at.x)) }
    }
}

/** `second` par kaun si clip; khali timeline par -1. */
internal fun clipAt(t: Timeline, second: Double) = if (t.clips.isEmpty()) -1 else TimelineModel.sceneAt(t, second).coerceIn(0, t.clips.lastIndex)

/** `second` ke sabse paas wala jod: us clip ka number jisse pehle jod hai. Ek hi clip ho to -1. */
internal fun nearestCut(t: Timeline, second: Double): Int {
    val starts = TimelineModel.starts(t)
    return (1..t.clips.lastIndex).minByOrNull { kotlin.math.abs(starts[it] - second) } ?: -1
}

/** Sirf mouse se khinchna: ungli se list scroll hoti rahe (tablet). */
internal fun Modifier.mouseDrag(key: Any, onStart: (Offset) -> Unit, onMove: (Offset) -> Unit, onEnd: (Boolean) -> Unit) = pointerInput(key) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        // ungli se: soochi sarakti rahe, isliye der tak dabane ke baad hi uthta hai
        val first = if (down.type != PointerType.Mouse) awaitLongPressOrCancellation(down.id) ?: return@awaitEachGesture else awaitTouchSlopOrCancellation(down.id) { change, _ -> change.consume() } ?: return@awaitEachGesture
        onStart(first.position)
        onEnd(drag(first.id) { onMove(it.position); it.consume() })
    }
}

/** Library ka card timeline tak khinchna. */
@Composable
internal fun Modifier.cardDrag(drag: MediaDrag, card: DragCard): Modifier {
    var origin by remember { mutableStateOf(Offset.Zero) }
    val now by rememberUpdatedState(card)
    return onGloballyPositioned { origin = it.positionInRoot() }.pointerHoverIcon(PointerIcon.Hand).mouseDrag(drag, { drag.at = origin + it; drag.card = now }, { drag.at = origin + it }) { kept ->
        if (kept && drag.over) now.drop(drag.second(drag.at.x))
        drag.card = null
    }
}

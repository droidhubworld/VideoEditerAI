package org.droidhubworld.timeline.ui.mobile.track

import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.foundation.gestures.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.droidhubworld.timeline.model.TimelineModel
import org.droidhubworld.timeline.ui.mobile.PhoneFeel

/** Tez swipe ke baad ki chaal. */
internal class Fling(private val scope: CoroutineScope) {
    private var job: Job? = null
    fun stop() { job?.cancel() }
    fun throwBy(desk: TrackDesk, vx: Float) {
        job = scope.launch {
            var at = desk.clock()
            var gone = 0f
            AnimationState(0f, vx).animateDecay(exponentialDecay()) {
                // kisi aur ne samay badla (Prev / Next) to chaal chhod do
                if (abs(desk.clock() - at) > 0.05) { cancelAnimation(); return@animateDecay }
                val next = (at - (value - gone) / desk.density / desk.zoom).coerceIn(0.0, desk.timeline.totalSeconds)
                gone = value
                if (next == at) cancelAnimation() else { at = next; desk.calls.seek(next) }
            }
        }
    }
}

/** Khali jagah dabao: chunav hatao. Ek ungli: aade = samay, khade = pattiyan; do ungli = zoom. Video patti dabakar rakho: kram badlo. */
internal fun Modifier.trackTouch(desk: TrackDesk, fling: Fling) = this
    .pointerInput(Unit) { detectTapGestures { desk.calls.select(-1); desk.calls.pickOverlay(-1) } }
    .pointerInput(Unit) {
        val density = desk.density
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            fling.stop()   // ungli lagte hi chaal ruke
            val speed = VelocityTracker().apply { addPointerInputChange(down) }
            var fingers = 1
            var released = false
            var axis = 0   // pehle jis disha me chale wahi: 1 = aade, 2 = khade
            var far = Offset.Zero
            while (true) {
                val event = awaitPointerEvent()
                fingers = maxOf(fingers, event.changes.count { it.pressed })
                event.changes.firstOrNull { it.id == down.id }?.let { speed.addPointerInputChange(it) }
                if (event.changes.any { it.isConsumed }) break
                if (event.changes.none { it.pressed }) { released = true; break }
                val z = event.calculateZoom()
                // lambi video poori screen me aa sake
                if (z != 1f) desk.calls.zoom((desk.zoom * z).coerceIn((size.width / density * .9f / desk.timeline.totalSeconds.toFloat().coerceAtLeast(1f)).coerceIn(2f, 20f), MAX_ZOOM))
                var pan = event.calculatePan()
                if (axis == 0) {
                    far += pan
                    if (far.getDistance() <= viewConfiguration.touchSlop) continue
                    axis = if (abs(far.x) >= abs(far.y)) 1 else 2
                    pan = far
                }
                if (axis == 1) desk.calls.seek(desk.clock() - pan.x / density / desk.zoom) else desk.vscroll = (desk.vscroll + pan.y / density).coerceIn(0f, desk.vmax)
                event.changes.forEach { it.consume() }
            }
            // tez chhoda: timeline apni raftaar se aage sarakti rahe aur dheere ruke
            val vx = if (released && axis == 1 && fingers == 1) speed.calculateVelocity().x else 0f
            if (abs(vx) > 300f * density) fling.throwBy(desk, vx)
        }
    }
    // (baad me likha hai, isliye khinchte waqt timeline nahi sarakti)
    .pointerInput(Unit) {
        val density = desk.density
        detectDragGesturesAfterLongPress(
            onDragStart = { at ->
                val x = at.x / density
                val t = desk.clock() + (x - size.width / density / 2) / desk.zoom
                if (at.y / density in desk.videoY - 8f..desk.videoY + VIDEO + 8f && at.x > HEADS * density && t >= 0 && t < desk.timeline.totalSeconds) { PhoneFeel.buzz(desk.host); desk.held = Held(TimelineModel.sceneAt(desk.timeline, t), x) }
            },
            onDragEnd = desk::drop, onDragCancel = { desk.held = null },
        ) { change, amount -> if (desk.held != null) { change.consume(); desk.held = desk.held?.let { it.copy(dx = it.dx + amount.x / density) } } }
    }

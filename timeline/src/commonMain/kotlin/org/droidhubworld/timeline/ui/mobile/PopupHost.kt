package org.droidhubworld.timeline.ui.mobile

import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier

/**
 * Neeche wale popup (sheet): niche se smooth chadhkar aate hain aur band hone par wapas niche utarte hain.
 * `id` = abhi kaun sa (har branch ka apna ank); `base` = tool-patti (ye khud nahi sarakti, sirf sheet ke neeche rehti hai).
 * Band hote waqt purani sheet ka aakhri roop animation poora hone tak dikhta hai.
 */
@Composable
internal fun PopupHost(id: Int, base: Boolean, content: @Composable () -> Unit) {
    val last = remember { HashMap<Int, @Composable () -> Unit>() }
    last[id] = content
    val bases = remember { HashSet<Int>() }
    val scrolls = remember { HashMap<Int, androidx.compose.foundation.ScrollState>() }
    if (base) bases += id
    AnimatedContent(
        targetState = id,
        modifier = Modifier.fillMaxWidth(),
        transitionSpec = {
            val opening = targetState !in bases
            val closing = targetState in bases && initialState !in bases
            when {
                opening -> (slideInVertically(tween(280, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(200)) togetherWith
                    (if (initialState in bases) ExitTransition.None else slideOutVertically(tween(220)) { it / 3 } + fadeOut(tween(160)))).apply { targetContentZIndex = 1f }
                closing -> (EnterTransition.None togetherWith (slideOutVertically(tween(240, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(200)))).apply { targetContentZIndex = -1f }
                else -> EnterTransition.None togetherWith ExitTransition.None
            }.using(SizeTransform(clip = false) { _, _ -> snap() })
        },
        label = "popup",
    ) { shown ->
        // sheet ke upar ke dono kone gol
        Box(if (shown in bases) Modifier else Modifier.clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))) {
            androidx.compose.runtime.CompositionLocalProvider(LocalToolbarScroll provides scrolls.getOrPut(shown) { androidx.compose.foundation.ScrollState(0) }) { if (shown == id) content() else last[shown]?.invoke() }
        }
    }
}

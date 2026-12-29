package org.droidhubworld.timeline.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import org.droidhubworld.timeline.model.Fx
import org.droidhubworld.timeline.model.FxPass
import org.droidhubworld.timeline.model.FxTrack
import org.droidhubworld.timeline.preview.passEffect

/**
 * Effects ki patti wale effect `content` ke upar, ek ke upar ek; `first` = transition ka asar, sabse neeche. Parat hamesha `FxTrack.DEPTH` + 1 hi rehti hain (khali wali kuchh nahi karti):
 * ginti badalne se andar ka native video player naya ban jata.
 */
@Composable
internal fun FxStack(list: List<Fx>, time: Double, first: FxPass? = null, playing: Boolean = true, content: @Composable BoxScope.() -> Unit) = Layer(listOfNotNull(first) + list.filter { playing || time - it.start > .001 || !org.droidhubworld.timeline.model.Pro.opens(it.id) }.mapNotNull { FxPass.of(it, (time * 30).toInt() / 30.0) }, FxTrack.DEPTH, content)

@Composable
private fun Layer(passes: List<FxPass>, at: Int, content: @Composable BoxScope.() -> Unit) {
    val pass = passes.getOrNull(at)
    Box(Modifier.fillMaxSize().graphicsLayer { renderEffect = pass?.let { passEffect(it, size.width, size.height) } }, contentAlignment = Alignment.Center) {
        if (at == 0) content() else Layer(passes, at - 1, content)
    }
}

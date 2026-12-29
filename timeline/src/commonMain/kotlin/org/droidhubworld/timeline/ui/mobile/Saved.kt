package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import org.droidhubworld.timeline.host.TimelineHost

/** Pasandida (🔖): dabbe ko der tak dabao = rakho / hatao. Saare project ke liye ek hi soochi, is phone par. */
internal object Saved {
    const val FILTER = "filter"; const val EFFECT = "effect"; const val ANIM = "anim"; const val JOIN = "join"
    private const val KEY = "saved.looks"
    private var host: TimelineHost? = null
    private var list by mutableStateOf(emptyList<String>())   // "anim:fade", naya sabse aage
    fun load(from: TimelineHost) { host = from; list = from.recall(KEY)?.split('\n')?.filter { ':' in it }.orEmpty() }
    fun of(kind: String) = list.filter { it.startsWith("$kind:") }.map { it.substringAfter(':') }
    fun has(kind: String, id: String) = "$kind:$id" in list
    fun toggle(kind: String, id: String) { val one = "$kind:$id"; list = if (one in list) list - one else listOf(one) + list; host?.keep(KEY, list.joinToString("\n")) }
}

@Composable
internal fun BookMark(on: Boolean, tint: Color, modifier: Modifier) = Canvas(modifier) {
    val w = size.width; val h = size.height
    val p = Path().apply { moveTo(w * .22f, h * .1f); lineTo(w * .78f, h * .1f); lineTo(w * .78f, h * .9f); lineTo(w * .5f, h * .66f); lineTo(w * .22f, h * .9f); close() }
    if (on) drawPath(p, tint) else drawPath(p, tint, style = Stroke(1.6.dp.toPx(), join = StrokeJoin.Round))
}

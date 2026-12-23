package org.droidhubworld.timeline.ui.mobile.track

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.LocalEditorLabels
import org.droidhubworld.timeline.host.Prop
import org.droidhubworld.timeline.host.prop
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.mobile.Mo

/** Clip ke text aur captions ki pattiyan; text na ho to "Add text" ki jagah. */
@Composable
internal fun WordTracks(geo: TrackGeo, rows: TrackRows, starts: List<Double>, selected: Int, calls: TrackCalls) {
    val shown = rows.shown
    if (rows.wordRow && !rows.words) AddRow(geo, rows, rows.textTop(0), shown.totalSeconds, Icon.Letter, LocalEditorLabels.current.prop(Prop.PHONE_ADD_TEXT)) { calls.text(maxOf(0, selected)) }
    shown.clips.forEachIndexed { i, c ->
        val left = geo.x(starts[i])
        val w = geo.wide(c.duration)
        if (!geo.away(left, w) && c.texts.isNotEmpty()) WordBlock(geo, rows, left, w, rows.textTop(0), Icon.Letter, Color.White, c.texts.joinToString(" · ") { it.text }) { calls.text(i) }
    }
    if (rows.said) shown.captions.forEachIndexed { i, c ->
        val left = geo.x(c.start)
        val w = geo.wide(c.end - c.start)
        if (!geo.away(left, w)) WordBlock(geo, rows, left, w, rows.textTop(if (rows.wordRow) 1 else 0), Icon.Captions, Mo.Pick, c.text) { calls.caption(i) }
    }
}

@Composable
private fun WordBlock(geo: TrackGeo, rows: TrackRows, left: Float, w: Float, top: Float, icon: Icon, tint: Color, text: String, onClick: () -> Unit) {
    val part = geo.strip(left, w)
    TrackBlock(Modifier.offset(part.x.dp, rows.yOf(top).dp).wide(part.w.dp).height(AUDIO.dp).padding(end = 1.dp).clickable(onClick = onClick), Mo.TextFill, Mo.TextLine) {
        EdIcon(icon, 13.dp, tint)
        Text(text, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Khali patti: "Add text", "Add overlay", "Add audio" (`lit` = music lagi hai). */
@Composable
internal fun AddRow(geo: TrackGeo, rows: TrackRows, top: Float, total: Double, icon: Icon, text: String, fill: Color = Mo.Surface, line: Color = Color.Transparent, ink: Color = Mo.Dim, onClick: () -> Unit) {
    val whole = geo.strip(geo.x(0.0), maxOf(150f, geo.wide(total)))
    TrackBlock(Modifier.offset(whole.x.dp, rows.yOf(top).dp).wide(whole.w.dp).height(AUDIO.dp).clickable(onClick = onClick), fill, line) {
        EdIcon(icon, 13.dp, ink)
        Text(text, color = ink, fontSize = 11.sp, maxLines = 1)
    }
}

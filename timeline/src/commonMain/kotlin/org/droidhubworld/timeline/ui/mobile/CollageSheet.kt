package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*

/** Collage dobara banao: hamesha shuru wali timeline (`onto`) par. */
internal fun ProLink.collage(desk: ProDesk) {
    val base = desk.onto ?: return
    val (next, index) = Collage.put(base, desk.pieces, desk.plan, desk.shape, desk.gap, desk.from) ?: return
    commit(desk, next)
    val start = TimelineModel.starts(next)[index]
    if (time < start || time >= start + next.clips[index].duration) onSeek(start + .01)
}

/** Phone ka Collage: khaancha, grid ka aakar, beech ki jagah, kram. */
@Composable
internal fun PhoneCollageSheet(desk: ProDesk, link: ProLink) {
    val s = LocalEditorLabels.current
    val names = s.prop(Prop.COLLAGE_NAMES).split(',')
    val now by rememberUpdatedState(link)
    fun set(change: () -> Unit) { change(); now.collage(desk) }
    ToolSheet(names[0], { now.cancel(desk) }, { desk.close() }) {
        Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.Center) {
            when (desk.tab) {
                0 -> Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val n = desk.pieces.size
                    repeat(Collage.plans(n)) { k -> Card(k == desk.plan, { set { desk.plan = k } }) { ink -> Canvas(Modifier.size(38.dp, 54.dp)) {
                        val g = 1.5.dp.toPx()
                        Collage.cells(n, k).forEach { r -> drawRoundRect(ink, Offset((r.x * size.width).toFloat() + g, (r.y * size.height).toFloat() + g), Size((r.w * size.width).toFloat() - 2 * g, (r.h * size.height).toFloat() - 2 * g), CornerRadius(2.dp.toPx())) }
                    } } }
                }
                1 -> Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Collage.SHAPES.forEach { one -> Column(Modifier.clickable { set { desk.shape = one } }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Card(one == desk.shape, { set { desk.shape = one } }) { ink ->
                            val (a, b) = one.ifEmpty { now.history.present.format }.split(':').map { it.toFloat() }; val k = 34f / maxOf(a, b)
                            Canvas(Modifier.size((a * k).dp, (b * k).dp)) { drawRoundRect(ink, style = Stroke(1.5.dp.toPx()), cornerRadius = CornerRadius(3.dp.toPx())) }
                        }
                        Text(one.ifEmpty { names[4] }, Modifier.padding(top = 3.dp), color = if (one == desk.shape) Mo.Pick else Mo.Sub, fontSize = 11.sp, lineHeight = 13.sp, maxLines = 1, textAlign = TextAlign.Center)
                    } }
                }
                else -> SheetAmount(names[3], "${(desk.gap / Collage.GAP * 100 + .5).toInt()}%", (desk.gap / Collage.GAP).toFloat(), { x -> set { desk.gap = x * Collage.GAP } })
            }
        }
        PopupTabs(names.subList(1, 4), desk.tab, { desk.tab = it }, null, {}) { SheetPill("⇄ " + names[5], { set { desk.pieces = desk.pieces.drop(1) + desk.pieces.take(1) } }) }
    }
}

@Composable
private fun Card(on: Boolean, onClick: () -> Unit, art: @Composable (Color) -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Box(Modifier.size(58.dp, 70.dp).clip(shape).background(PaneFill).border(if (on) 2.dp else 1.dp, if (on) Mo.Pick else PaneEdge, shape).clickable(onClick = onClick), contentAlignment = Alignment.Center) { art(if (on) Mo.Pick else Mo.Sub) }
}

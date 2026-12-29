package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import kotlin.math.roundToInt

/** Arrange layers: saari layer ek khisakti kataar me (sabse aage wali pehle); chuni hui ko aage / peeche karo. */
@Composable
internal fun PhoneArrangeSheet(desk: ProDesk, link: ProLink) {
    val s = LocalEditorLabels.current
    val now by rememberUpdatedState(link)
    val t = link.history.present
    val picked = link.aim?.takeIf { it.first == 1 }?.second ?: -1
    val list = remember(t.overlays) { Layers.all(t) }   // saari, sirf is pal wali nahi: warna chunte hi ginti badalti thi
    ToolSheet(s.prop(Prop.ARRANGE), { now.cancel(desk) }, { desk.close() }, Modifier.fillMaxHeight()) {
        val names = s.prop(Prop.ARRANGE_WAYS).split(','); val place = list.indexOf(picked)
        val scroll = rememberScrollState(); val step = with(LocalDensity.current) { 74.dp.toPx() }
        fun go(way: Layers.Way) { if (picked >= 0) Layers.arrange(t, picked, way).let { if (it != t) now.step(desk, it) } }
        fun can(way: Layers.Way) = picked >= 0 && Layers.arrange(t, picked, way) != t
        // chuni hui hamesha saamne; aage / peeche karte hi qataar wahin pahunche
        LaunchedEffect(place) { if (place >= 0) scroll.animateScrollTo(((place - 1) * step).roundToInt().coerceAtLeast(0)) }
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        if (list.size > 1) ArrangeEnd("⇤", names[0], can(Layers.Way.FRONT)) { go(Layers.Way.FRONT) }
        Row(Modifier.weight(1f).horizontalScroll(scroll).padding(horizontal = 6.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            list.forEachIndexed { n, i -> key(i) {
                val o = t.overlays[i]; val on = i == picked; val shape = RoundedCornerShape(10.dp)
                val picture = faced(rememberOverlayPicture(link.host, t, o.source, o.from), o)
                Column(Modifier.width(64.dp).alpha(if (o.hidden) .45f else 1f).clickable(interactionSource = null, indication = null) { now.onOverlay(i) }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(64.dp).clip(shape).background(Color.Black).border(if (on) 2.dp else 1.dp, if (on) Mo.Pick else Mo.Dash, shape), contentAlignment = Alignment.Center) {
                        if (picture != null) { if (Stickers.isSticker(o.source)) StickerImage(picture, 0, Modifier.fillMaxSize()) else Image(picture, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                        Text("${n + 1}", Modifier.align(Alignment.TopStart).padding(3.dp).clip(RoundedCornerShape(5.dp)).background(Color.Black.copy(alpha = .6f)).padding(horizontal = 5.dp), color = Color.White, fontSize = 10.sp)
                    }
                    Text(if (Stickers.isSticker(o.source)) s.sticker else fileName(o.source), Modifier.padding(top = 3.dp), color = if (on) Mo.Pick else Mo.Sub, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                }
            } }
        }
        if (list.size > 1) ArrangeEnd("⇥", names[3], can(Layers.Way.BACK)) { go(Layers.Way.BACK) }
        }
        if (list.size < 2) PaneMessage(s.prop(Prop.ARRANGE_ONE))
        else Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(Layers.Way.FORWARD, Layers.Way.BACKWARD).forEach { way -> PaneChip(names[way.ordinal], false, Modifier.weight(1f).then(if (can(way)) Modifier else Modifier.alpha(.4f))) { go(way) } }
        }
    }
}

/** Qataar ke sire par tika button: sabse aage / sabse peeche. */
@Composable
private fun ArrangeEnd(mark: String, name: String, on: Boolean, onClick: () -> Unit) =
    Column(Modifier.width(56.dp).clip(RoundedCornerShape(10.dp)).clickable(enabled = on, onClick = onClick).alpha(if (on) 1f else .35f).padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(mark, color = Mo.Text, fontSize = 20.sp, lineHeight = 24.sp)
        Text(name, Modifier.padding(top = 3.dp), color = Mo.Text, fontSize = 10.sp, lineHeight = 12.sp, maxLines = 2, textAlign = TextAlign.Center)
    }

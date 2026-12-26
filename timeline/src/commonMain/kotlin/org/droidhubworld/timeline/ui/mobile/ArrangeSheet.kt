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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*

/** Arrange layers: is pal ki saari layer ek kataar me (sabse aage wali pehle); chuni hui ko aage / peeche karo. */
@Composable
internal fun PhoneArrangeSheet(desk: ProDesk, link: ProLink) {
    val s = LocalEditorLabels.current
    val now by rememberUpdatedState(link)
    val t = link.history.present
    val picked = link.aim?.takeIf { it.first == 1 }?.second ?: -1
    val list = Layers.shown(t, link.time).let { if (picked in t.overlays.indices && picked !in it) it + picked else it }
    ToolSheet(s.prop(Prop.ARRANGE), { now.cancel(desk) }, { desk.close() }, Modifier.fillMaxHeight()) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            list.forEachIndexed { n, i -> key(i) {
                val o = t.overlays[i]; val on = i == picked; val shape = RoundedCornerShape(10.dp)
                val picture = rememberOverlayPicture(link.host, t, o.source, o.from)
                Column(Modifier.width(64.dp).clickable(interactionSource = null, indication = null) { now.onOverlay(i) }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(64.dp).clip(shape).background(Color.Black).border(if (on) 2.dp else 1.dp, if (on) Mo.Pick else Mo.Dash, shape), contentAlignment = Alignment.Center) {
                        if (picture != null) { if (Stickers.isSticker(o.source)) StickerImage(picture, 0, Modifier.fillMaxSize()) else Image(picture, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                        Text("${n + 1}", Modifier.align(Alignment.TopStart).padding(3.dp).clip(RoundedCornerShape(5.dp)).background(Color.Black.copy(alpha = .6f)).padding(horizontal = 5.dp), color = Color.White, fontSize = 10.sp)
                    }
                    Text(if (Stickers.isSticker(o.source)) s.sticker else fileName(o.source), Modifier.padding(top = 3.dp), color = if (on) Mo.Pick else Mo.Sub, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                }
            } }
        }
        if (list.size < 2) PaneMessage(s.prop(Prop.ARRANGE_ONE))
        else Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val names = s.prop(Prop.ARRANGE_WAYS).split(',')
            Layers.Way.entries.forEachIndexed { k, way ->
                val next = if (picked < 0) t else Layers.arrange(t, picked, way)
                PaneChip(names.getOrElse(k) { "" }, false, Modifier.weight(1f).then(if (next == t) Modifier.alpha(.4f) else Modifier)) { if (next != t) now.step(desk, next) }
            }
        }
    }
}

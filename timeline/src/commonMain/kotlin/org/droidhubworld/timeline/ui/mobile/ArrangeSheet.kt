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
import org.droidhubworld.timeline.ui.desktop.inspector.effectName
import kotlin.math.roundToInt

/** Arrange layers: overlay, effect aur text ek khisakti kataar me (sabse aage wali pehle, `Layers.stack`); chuni hui ko aage / peeche karo. */
@Composable
internal fun PhoneArrangeSheet(desk: ProDesk, link: ProLink) {
    val s = LocalEditorLabels.current
    val now by rememberUpdatedState(link)
    val t = link.history.present
    val list = remember(t.overlays, t.fx, t.words) { Layers.stack(t) }   // saari, sirf is pal wali nahi: warna chunte hi ginti badalti thi
    val rank = remember(t.overlays) { Layers.all(t) }   // overlay par wahi number jo timeline ki patti par
    val picked = desk.spot ?: link.aim?.takeIf { it.first == 1 }?.let { Layers.Spot(Layers.Kind.OVERLAY, it.second) }
    ToolSheet(s.prop(Prop.ARRANGE), { now.cancel(desk) }, { desk.close() }, Modifier.fillMaxHeight()) {
        val names = s.prop(Prop.ARRANGE_WAYS).split(','); val place = list.indexOf(picked)
        val scroll = rememberScrollState(); val step = with(LocalDensity.current) { 74.dp.toPx() }
        fun go(way: Layers.Way) { if (picked != null) Layers.arrange(t, picked, way).let { if (it != t) now.step(desk, it) } }
        fun can(way: Layers.Way) = picked != null && Layers.arrange(t, picked, way) != t
        // chuni hui hamesha saamne; aage / peeche karte hi qataar wahin pahunche
        LaunchedEffect(place) { if (place >= 0) scroll.animateScrollTo(((place - 1) * step).roundToInt().coerceAtLeast(0)) }
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        if (list.size > 1) ArrangeEnd("⇤", names[0], can(Layers.Way.FRONT)) { go(Layers.Way.FRONT) }
        Row(Modifier.weight(1f).horizontalScroll(scroll).padding(horizontal = 6.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            list.forEach { spot -> key(spot) {
                val on = spot == picked; val shape = RoundedCornerShape(10.dp); val i = spot.index
                val o = if (spot.kind == Layers.Kind.OVERLAY) t.overlays[i] else null; val f = if (spot.kind == Layers.Kind.FX) t.fx[i] else null
                val picture = o?.let { faced(rememberOverlayPicture(link.host, t, it.source, it.from), it) }
                val name = when { o != null -> if (Stickers.isSticker(o.source)) s.sticker else fileName(o.source)
                    f != null -> if (!f.isLook) s.effectName(f.id) else if (f.filter.isEmpty()) s.adjust else filterTitle(s, f.filter)
                    else -> t.words[i].item.text.replace('\n', ' ') }
                Column(Modifier.width(64.dp).alpha(if (o?.hidden == true) .45f else 1f).clickable(interactionSource = null, indication = null) { desk.spot = spot.takeIf { o == null }; if (o != null) now.onOverlay(i) }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(64.dp).clip(shape).background(if (f != null) Color(if (f.isLook) 0xFF1F5E63 else 0xFF5B3FA8) else if (o == null) Color(0xFFB4532A) else Color.Black).border(if (on) 2.dp else 1.dp, if (on) Mo.Pick else Mo.Dash, shape), contentAlignment = Alignment.Center) {
                        if (o == null) EdIcon(if (f == null) Icon.Letter else if (f.isLook) Icon.Filters else Icon.Sparkle, 24.dp, Color.White)
                        else if (picture != null) { if (Stickers.isSticker(o.source)) StickerImage(picture, 0, Modifier.fillMaxSize()) else Image(picture, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                        if (o != null) Text("${rank.indexOf(i) + 1}", Modifier.align(Alignment.TopStart).padding(3.dp).clip(RoundedCornerShape(5.dp)).background(Color.Black.copy(alpha = .6f)).padding(horizontal = 5.dp), color = Color.White, fontSize = 10.sp)
                    }
                    Text(name, Modifier.padding(top = 3.dp), color = if (on) Mo.Pick else Mo.Sub, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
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

package org.droidhubworld.timeline.ui.mobile

import org.droidhubworld.timeline.ui.desktop.inspector.hsvOf
import org.droidhubworld.timeline.ui.desktop.inspector.hexOf
import org.droidhubworld.timeline.ui.desktop.inspector.Rail
import org.droidhubworld.timeline.ui.desktop.inspector.HUE_RAIL
import org.droidhubworld.timeline.ui.desktop.inspector.ColorSquare
import org.droidhubworld.timeline.ui.inkOf
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.DialogButtons
import org.droidhubworld.timeline.preview.PanelBackHandler
import org.droidhubworld.timeline.ui.rememberFrame

/**
 * Phone: photo / video chunne ka hamara apna parda. System ka picker na project ki cheezein dikhata hai, na pehle se chuni hui, na ginti ki had;
 * isliye har picker pehle yahan aata hai (`choose`) aur "Phone se" dabane par hi system wala khulta hai.
 */
internal object MediaAsk {
    /** `most` = zyada se zyada; `chosen` = pehle se chune; `swap` = had bhari ho to nayi cheez iski jagah. */
    class Ask(val timeline: Timeline, val most: Int, val chosen: List<String>, val extra: List<String>, val swap: String?, val answer: CompletableDeferred<List<Clip>?>,
        /** Project media ka apna parda: jodo, hatao, chaho to timeline par bhejo. */ val manage: Boolean = false)
    /** Phone ka editor khula hai (desktop par seedha system ka picker). */
    var on = false
    var open by mutableStateOf<Ask?>(null)
    /** Project me rakhi media (timeline par ho ya na ho), nayi sabse aage. Undo / popup ke ✕ se nahi mitti: `merged` har badlav me wapas jodta hai. */
    var mine by mutableStateOf(emptyList<String>())
    /** Soochi badli: project file me likho (editor lagata hai). */
    var save: (() -> Unit)? = null
    fun keep(sources: List<String>) { val add = sources.filter { it.isNotEmpty() && it !in mine }; if (add.isNotEmpty()) { mine = add + mine; save?.invoke() } }
    fun drop(source: String) { if (source in mine) { mine = mine - source; save?.invoke() } }
    fun merged(t: Timeline): Timeline = if (!on || shelved(t) == mine) t else t.copy(shelf = t.shelf.filterValues { it != SHELF } + mine.associateWith { SHELF })
    /** `Timeline.shelf` me photo / video ka nishaan (baaki tag aawaz ke hain). */
    private const val SHELF = "media"
    fun shelved(t: Timeline) = t.shelf.filterValues { it == SHELF }.keys.toList()
}

/** Project ki saari media: rakhi hui aur timeline par lagi. */
internal fun projectMedia(t: Timeline) = (MediaAsk.shelved(t) + usedMedia(t)).distinct()

/** Project me lagi photo aur video, jis kram me aati hain; sticker, drawing, khali ant aur rang wali clip nahi. */
internal fun usedMedia(t: Timeline): List<String> = (t.clips.map { it.source } + t.overlays.map { it.source })
    .filter { it.isNotEmpty() && !Stickers.isSticker(it) && !Drawing.isDrawing(it) && !Ending.isBlank(it) && !ColorClip.isColor(it) }.distinct()

/** Project me lage rang wali clips ke rang. */
private fun usedColors(t: Timeline) = (t.clips.map { it.source } + t.overlays.map { it.source }).mapNotNull(ColorClip::hex).distinct()

/**
 * Photo / video (ya ek rang ki clip) chuno. Project me abhi kuchh na ho to seedha phone ka picker. Khali list = kuchh nahi chuna; null = ye host picker nahi de sakta (`Picker` dikhao).
 * Lautane ka kram: jis kram me chuna.
 */
internal suspend fun TimelineHost.choose(t: Timeline, most: Int = Int.MAX_VALUE, chosen: List<String> = emptyList(), extra: List<String> = emptyList(), swap: String? = null): List<Clip>? {
    if (!MediaAsk.on || (projectMedia(t) + usedColors(t) + extra).isEmpty()) return pickClips(t)?.also { got -> if (MediaAsk.on) MediaAsk.keep(got.map { it.source }) }?.take(most)
    MediaAsk.open?.answer?.complete(emptyList())
    val ask = MediaAsk.Ask(t, most, chosen.distinct(), extra, swap, CompletableDeferred()); MediaAsk.open = ask
    return try { ask.answer.await() } finally { if (MediaAsk.open === ask) MediaAsk.open = null }
}

/** ⋮ se: project media jodo / hatao; lautta hai jo timeline par bhejni ho. */
internal suspend fun TimelineHost.manageMedia(t: Timeline): List<Clip> {
    if (MediaAsk.open != null) return emptyList()
    val ask = MediaAsk.Ask(t, Int.MAX_VALUE, emptyList(), emptyList(), null, CompletableDeferred(), manage = true); MediaAsk.open = ask
    return try { ask.answer.await().orEmpty() } finally { if (MediaAsk.open === ask) MediaAsk.open = null }
}

@Composable
internal fun MediaChooser(host: TimelineHost) { MediaAsk.open?.let { ask -> key(ask) { ChooserScreen(host, ask) } } }

@Composable
private fun ChooserScreen(host: TimelineHost, ask: MediaAsk.Ask) {
    val s = LocalEditorLabels.current; val names = s.prop(Prop.CHOOSE_NAMES).split(',')
    val scope = rememberCoroutineScope()
    val fresh = remember { mutableStateListOf<Clip>() }   // abhi phone se aayi
    val more = s.prop(Prop.MEDIA_NAMES).split(','); val used = remember { usedMedia(ask.timeline) }
    val known = (ask.extra + MediaAsk.mine + used).distinct()
    val picked = remember { mutableStateListOf<String>().apply { addAll(ask.chosen) } }
    var busy by remember { mutableStateOf(false) }
    val one = ask.most == 1
    fun cancel() { ask.answer.complete(emptyList()) }
    fun finish(list: List<String>) { if (busy) return; busy = true
        scope.launch { val old = list.filter { x -> fresh.none { it.source == x } }; val made = if (old.isEmpty()) emptyList() else host.clipsOf(ask.timeline, old)
            ask.answer.complete(list.mapNotNull { x -> fresh.firstOrNull { it.source == x } ?: made.firstOrNull { it.source == x } }) } }
    /** Bhara ho to `swap` wali ki jagah, warna batao. */
    fun add(source: String): Boolean = when {
        source in picked -> true
        picked.size < ask.most -> picked.add(source)
        ask.swap != null && ask.swap in picked -> { picked[picked.indexOf(ask.swap)] = source; true }
        else -> { host.message(names[3]); false }
    }
    fun tap(source: String) { if (one) finish(listOf(source)) else if (source in picked) picked.remove(source) else add(source) }
    fun browse() { if (busy) return; busy = true
        scope.launch {
            val got = try { host.pickClips(ask.timeline) } finally { busy = false }
            if (got == null) { ask.answer.complete(null); return@launch }
            fresh.addAll(0, got); MediaAsk.keep(got.map { it.source })
            // sirf rakhna hai, ya ek chahiye par kai laye: soochi me aa gayin, ab chuno
            if (ask.manage || one && got.size > 1) return@launch
            if (one) got.firstOrNull()?.let { ask.answer.complete(listOf(it)) } else for (c in got) if (!add(c.source)) break
        } }
    // rang wali clip: kaala, safed, project me lage rang, aur apna
    val paints = remember { mutableStateListOf<String>().apply { addAll((listOf("#000000", "#FFFFFF") + usedColors(ask.timeline) + ask.chosen.mapNotNull(ColorClip::hex)).distinct()) } }
    val canPaint = remember { host.colorPicture("#000000", ask.timeline.format) != null }
    var mixing by remember { mutableStateOf<Triple<Float, Float, Float>?>(null) }   // apna rang chun rahe hain
    fun tapColor(hex: String) { host.colorPicture(hex, ask.timeline.format)?.let(::tap) }
    PanelBackHandler(true) { if (mixing != null) mixing = null else cancel() }
    // Dialog nahi: usme Android par upar ki (samay wali) patti me peechhe ka editor jhalakta hai
    Box(Modifier.fillMaxSize().zIndex(60f).background(Color(0xFF0E0F11)).pointerInput(Unit) { detectTapGestures { } }) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 12.dp)) {
            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(if (ask.manage) more[0] else names[0], Modifier.weight(1f), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (!one && (!ask.manage || picked.isNotEmpty())) Text(if (ask.most == Int.MAX_VALUE) "${picked.size}" else "${picked.size} / ${ask.most}", color = Mo.Pick, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            mixing?.let { hsv ->
                val hex = hexOf(Color.hsv(hsv.first, hsv.second, hsv.third))
                Text(names[10], Modifier.padding(bottom = 8.dp), color = Mo.Sub, fontSize = 13.sp)
                ColorSquare(hsv, Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(12.dp)), {}) { a, v -> mixing = Triple(hsv.first, a, v) }
                Rail(hsv.first / 360, Modifier.fillMaxWidth().padding(vertical = 14.dp), rail = HUE_RAIL, onBegin = {}) { mixing = Triple(it * 359.9f, hsv.second, hsv.third) }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PaneHex(hex) { mixing = hsvOf(it) }
                }
                Box(Modifier.padding(vertical = 8.dp)) { DialogButtons(s.cancel to { mixing = null }, names[11] to { mixing = null; if (hex !in paints) paints += hex; tapColor(hex) }) }
                return@Column
            }
            PaneYellow("＋  " + if (ask.manage) more[1] else names[2]) { browse() }
            if (canPaint && !ask.manage) {
                Text(names[7], Modifier.padding(top = 14.dp, bottom = 8.dp), color = Mo.Sub, fontSize = 13.sp)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    paints.forEach { hex -> ColorTile(when (hex) { "#000000" -> names[8]; "#FFFFFF" -> names[9]; else -> hex }, SolidColor(inkOf(hex)), picked.indexOfFirst { ColorClip.hex(it) == hex }, one) { tapColor(hex) } }
                    ColorTile("＋ " + names[10], Brush.sweepGradient(HUE_RAIL), -1, true) { mixing = Triple(210f, .7f, .9f) }
                }
            }
            Text(if (ask.manage) more[2] else names[1], Modifier.padding(top = 14.dp, bottom = 8.dp), color = Mo.Sub, fontSize = 13.sp)
            val all = (fresh.map { it.source }.filter { !ask.manage || it in MediaAsk.mine } + known).distinct()
            LazyVerticalGrid(GridCells.Adaptive(104.dp), Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(bottom = 8.dp)) {
                items(all, key = { it }) { source -> ChooserTile(host, ask.timeline, source, picked.indexOf(source), one, drop = if (ask.manage && source !in used) ({ picked.remove(source); MediaAsk.drop(source) }) else null) { tap(source) } }
            }
            // poora parda: button neeche, naam ke saath
            Box(Modifier.padding(vertical = 8.dp)) { if (ask.manage) { if (picked.isEmpty()) DialogButtons(s.done to ::cancel) else DialogButtons(s.done to ::cancel, more[3] to { finish(picked.toList()) }) } else if (one) DialogButtons(s.cancel to ::cancel, main = false) else DialogButtons(s.cancel to ::cancel, s.done to { finish(picked.toList()) }) }
        }
    }
}

/** Ek rang ka dabba, naam neeche; chuna ho to number. */
@Composable
private fun ColorTile(name: String, fill: Brush, at: Int, one: Boolean, onClick: () -> Unit) = Column(Modifier.width(88.dp).clickable(interactionSource = null, indication = null, onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
    val shape = RoundedCornerShape(10.dp); val on = at >= 0
    Box(Modifier.fillMaxWidth().height(56.dp).clip(shape).background(fill).border(if (on) 2.dp else 1.dp, if (on) Mo.Pick else Color(0x55FFFFFF), shape)) {
        if (!one && on) Box(Modifier.align(Alignment.TopEnd).padding(5.dp).size(22.dp).background(Mo.Pick, CircleShape), contentAlignment = Alignment.Center) { Text("${at + 1}", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
    }
    Text(name, Modifier.padding(top = 4.dp), color = if (on) Mo.Pick else Mo.Text, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun ChooserTile(host: TimelineHost, t: Timeline, source: String, at: Int, one: Boolean, /** Timeline par nahi lagi: soochi se hatao. */ drop: (() -> Unit)? = null, onClick: () -> Unit) {
    val shape = RoundedCornerShape(10.dp); val on = at >= 0
    Box(Modifier.aspectRatio(1f).clip(shape).background(PaneFill).border(if (on) 2.5.dp else 0.dp, if (on) Mo.Pick else Color.Transparent, shape).clickable(onClick = onClick)) {
        rememberFrame(host, host.resolve(t, source), 0.0)?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
        if (!Cutout.isPhoto(source)) Text("▶", Modifier.align(Alignment.BottomStart).padding(5.dp).background(Color(0x99000000), RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 2.dp), color = Color.White, fontSize = 11.sp)
        if (drop != null) Box(Modifier.align(Alignment.TopStart).padding(3.dp).size(28.dp).background(Color(0x99000000), CircleShape).clickable(onClick = drop), contentAlignment = Alignment.Center) { Text("✕", color = Color.White, fontSize = 12.sp) }
        if (!one) Box(Modifier.align(Alignment.TopEnd).padding(5.dp).size(24.dp).background(if (on) Mo.Pick else Color(0x66000000), CircleShape).border(1.5.dp, if (on) Mo.Pick else Color.White, CircleShape), contentAlignment = Alignment.Center) {
            if (on) Text("${at + 1}", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

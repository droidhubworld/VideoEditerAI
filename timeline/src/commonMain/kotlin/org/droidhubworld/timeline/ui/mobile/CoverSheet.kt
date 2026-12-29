package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import kotlin.math.roundToInt

private const val PARTS = 8

/** Cover: Video frame / Photo / Text. Popup khula ho to preview par cover hi dikhta hai (`Covers.dress`); ✕ par sab wapas, Done par tasveer banti hai. */
@Composable
internal fun PhoneCoverSheet(desk: ProDesk, link: ProLink) {
    val s = LocalEditorLabels.current; val names = s.prop(Prop.COVER_NAMES).split(','); val scope = rememberCoroutineScope()
    val now by rememberUpdatedState(link); val base = desk.base?.present ?: return
    var shape by remember { mutableStateOf(1f) }; val was = remember { link.time }   // band hote hi playhead wahin jahan tha
    fun put(c: Cover) { desk.cover = c; now.commit(desk, Covers.dress(base, c, shape)) }
    LaunchedEffect(Unit) {
        val c = base.cover ?: Cover(at = now.time)
        if (c.photo.isNotEmpty()) shape = base.let { now.host.resolve(it, c.photo) }?.let { frameShape(now.host, it, 0.0) } ?: 1f
        now.onSeek(c.at); put(c)
    }
    val c = desk.cover ?: return
    SideEffect { desk.onCover = ::put }
    DisposableEffect(Unit) { onDispose { desk.onCover = null } }
    fun make() {
        if (base.cover != null && c == base.cover) { now.cancel(desk); return now.onSeek(was) }
        now.jobs?.cover(Covers.dress(base, c, shape), c.at) { image -> now.commit(desk, base.copy(cover = c.copy(image = image))); desk.close(); now.onSeek(was) }
    }
    ToolSheet(names[0], { now.cancel(desk); now.onSeek(was) }, ::make, Modifier.fillMaxHeight(), toggle = names[4], on = c.show, onToggle = { put(c.copy(show = it)) }) {
        Column(Modifier.fillMaxWidth().weight(1f)) {
            when (desk.tab) {
                1 -> Column(Modifier.fillMaxWidth().weight(1f).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    if (c.photo.isNotEmpty()) rememberPicture(link.host, link.host.resolve(base, c.photo))?.let { Image(it, null, Modifier.size(84.dp).clip(RoundedCornerShape(10.dp)), contentScale = ContentScale.Crop) }
                    SheetPill("＋  " + names[6], { scope.launch { val one = now.host.choose(base, 1)?.firstOrNull() ?: return@launch
                        val path = now.host.resolve(base, one.source); shape = path?.let { frameShape(now.host, it, one.start) } ?: 1f
                        // video chuna to uska wahi pal tasveer ban jata hai
                        val still = if (Cutout.isPhoto(one.source)) one.source else path?.let { now.host.still(it, one.start) } ?: return@launch
                        put((desk.cover ?: c).copy(photo = still)) } })
                    if (c.photo.isNotEmpty()) SheetPill("✕  " + names[8], { put(c.copy(photo = "")) })
                }
                2 -> CoverText(c, base.format, names, ::put, Modifier.weight(1f))
                else -> Column(Modifier.fillMaxWidth().weight(1f).padding(vertical = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    CoverStrip(link.host, base, c.at) { at -> now.onSeek(at); put((desk.cover ?: c).copy(at = at, photo = "")) }
                    Text(Chapters.clock(c.at) + "." + ((c.at * 10).toInt() % 10), Modifier.padding(top = 12.dp), color = Mo.Text, fontSize = 14.sp)
                    Text(names[7], Modifier.padding(horizontal = 24.dp, vertical = 8.dp), color = Mo.Dim, fontSize = 11.sp, lineHeight = 15.sp, textAlign = TextAlign.Center)
                }
            }
        }
        PopupTabs(names.subList(1, 4), desk.tab, { desk.tab = it }, null, {}) { if (base.cover != null) SheetPill(names[5], { now.commit(desk, base.copy(cover = null)); desk.close(); now.onSeek(was) }) }
    }
}

/** Poori timeline ki patti: khincho = wo pal preview me. */
@Composable
private fun CoverStrip(host: TimelineHost, t: Timeline, at: Double, onAt: (Double) -> Unit) {
    val total = maxOf(.1, t.totalSeconds); val starts = TimelineModel.starts(t); val change by rememberUpdatedState(onAt)
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(60.dp)) {
        val wide = maxWidth
        Row(Modifier.fillMaxSize().padding(vertical = 4.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF26262E))) {
            for (k in 0 until PARTS) { val time = (k + .5) / PARTS * total; val i = TimelineModel.sceneAt(t, time); val c = t.clips[i]
                Box(Modifier.weight(1f).fillMaxHeight()) { faced(rememberFrame(host, host.resolve(t, c.source), TimelineModel.sourceTime(c, time - starts[i])), c)?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) } } }
        }
        Box(Modifier.offset(x = wide * (at / total).toFloat().coerceIn(0f, 1f) - 2.dp).width(4.dp).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(Mo.Pick))
        fun time(x: Float, w: Int) = ((x / w).coerceIn(0f, 1f) * total).coerceAtMost(total - .04)
        Box(Modifier.matchParentSize().pointerInput(total) { detectTapGestures { change(time(it.x, size.width)) } }.pointerInput(total) { detectHorizontalDragGestures { move, _ -> move.consume(); change(time(move.position.x, size.width)) } })
    }
}

/** Cover ka text: likho (har line template ki ek pankti), roop chuno, naap; jagah preview par khinch kar. */
@Composable
private fun CoverText(c: Cover, format: String, names: List<String>, onCover: (Cover) -> Unit, modifier: Modifier) {
    val groups = LocalEditorLabels.current.prop(Prop.TEMPLATE_NAMES).split(','); var group by remember { mutableStateOf(0) }
    var typed by remember { mutableStateOf(c.words.joinToString("\n") { it.text }) }; var size by remember { mutableStateOf(100) }
    val worn = remember(c.words) { TextTemplates.worn(c.words) }; val clock = liveClock()
    val plain = remember { TextItem("", size = 150) }
    fun lines() = typed.split('\n')
    /** `tpl` ke roop me abhi ka likha; jo pankti na likhi ho wahan template ka apna namuna. */
    fun wear(tpl: TextTemplate?) { val rows = tpl?.items(format) ?: listOf(plain.styled { it.copy(x = .5, y = .5) }); size = 100
        val made = rows.mapIndexed { k, w -> w.copy(text = lines().getOrNull(k)?.takeIf { it.isNotBlank() } ?: w.text.ifEmpty { names[9] }) }; typed = made.joinToString("\n") { it.text }; onCover(c.copy(words = made)) }
    Column(modifier.fillMaxWidth()) {
        BasicTextField(typed, { v -> typed = v; if (v.isBlank()) onCover(c.copy(words = emptyList())) else if (c.words.isEmpty()) wear(null) else if (c.words.size == 1) onCover(c.copy(words = listOf(c.words[0].copy(text = v)))) else onCover(c.copy(words = c.words.mapIndexed { k, w -> w.copy(text = v.split('\n').getOrElse(k) { "" }) })) },
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp).clip(RoundedCornerShape(10.dp)).background(PaneFill).padding(horizontal = 12.dp, vertical = 9.dp), textStyle = TextStyle(Mo.Text, 14.sp), cursorBrush = SolidColor(Mo.Pick), maxLines = 3,
            decorationBox = { field -> Box { if (typed.isEmpty()) Text(names[9], color = Mo.Dim, fontSize = 14.sp); field() } })
        if (c.words.isNotEmpty()) RulerPick(listOf(RulerValue(names[10], size, 40, 250) { v -> val k = v.toDouble() / size; size = v; onCover(c.copy(words = scaled(c.words, k))) }))
        SheetChips(groups, group) { group = it }
        LookGrid(group, TextTemplates.of(group).size + 1) { k ->
            val one = TextTemplates.of(group).getOrNull(k - 1)
            LookTile(if (one == null) c.words.isNotEmpty() && worn == null else one === worn, one != null, { wear(one) }, one?.name.orEmpty()) {
                if (one == null) Text("Aa", color = Mo.Text, fontSize = 18.sp) else LiveText(one.lines, clock, one.ready.toFloat(), Modifier.fillMaxSize())
            }
        }
    }
}

/** Sab panktiyan apne beech se `k` guna. */
internal fun scaled(words: List<TextItem>, k: Double): List<TextItem> { val x = words.map { it.style.x ?: .5 }.average(); val y = words.map { it.style.y ?: .5 }.average()
    return words.map { w -> w.copy(size = (w.size * k).roundToInt().coerceIn(12, 900)).styled { it.copy(x = x + ((it.x ?: .5) - x) * k, y = y + ((it.y ?: .5) - y) * k) } } }

/** Popup khula ho to preview par ungli sirf cover ka text khiskati hai. */
@Composable
internal fun BoxScope.CoverStage(desk: ProDesk, format: String) {
    val put by rememberUpdatedState(desk.onCover)
    Box(Modifier.matchParentSize().pointerInput(format) { detectDragGestures { move, by -> move.consume(); val c = desk.cover ?: return@detectDragGestures; if (c.words.isEmpty()) return@detectDragGestures
        val f = fitted(Size(size.width.toFloat(), size.height.toFloat()), if (format == "16:9") 16f / 9f else 9f / 16f); val dx = by.x / f.width; val dy = by.y / f.height
        put?.invoke(c.copy(words = c.words.map { w -> w.styled { it.copy(x = ((it.x ?: .5) + dx).coerceIn(-.2, 1.2), y = ((it.y ?: .5) + dy).coerceIn(-.2, 1.2)) } })) } })
}

/** Timeline ke shuru me, pehli clip ke baayen: cover ka dabba. */
@Composable
internal fun CoverTile(host: TimelineHost, t: Timeline, modifier: Modifier, onClick: () -> Unit) {
    val c = t.cover; val shape = RoundedCornerShape(7.dp); val picture = c?.let { rememberPicture(host, host.resolve(t, it.image)) }
    Box(modifier.clip(shape).background(Mo.Surface).border(1.dp, Mo.Dash, shape).clickable(onClick = onClick), contentAlignment = Alignment.BottomCenter) {
        if (picture != null) Image(picture, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else Box(Modifier.fillMaxSize().padding(bottom = 12.dp), contentAlignment = Alignment.Center) { EdIcon(Icon.Picture, 17.dp, Mo.Sub) }
        Text(LocalEditorLabels.current.prop(Prop.COVER_NAMES).substringBefore(','), Modifier.fillMaxWidth().background(Color(0x99000000)), color = Color.White, fontSize = 9.sp, lineHeight = 13.sp, maxLines = 1, textAlign = TextAlign.Center)
    }
}

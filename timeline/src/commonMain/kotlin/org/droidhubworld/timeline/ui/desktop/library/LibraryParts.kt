package org.droidhubworld.timeline.ui.desktop.library

import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.desktop.*

/** Baayen panel ke har tab me ek jaise tukde: tabs, khoj, chips, card, hint. */

/** Header ke daayen: neeche peeli lakeer wale naam. */
@Composable
internal fun UnderTabs(names: List<String>, on: Int, modifier: Modifier = Modifier, onPick: (Int) -> Unit) =
    Row(modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.Bottom) {
        names.forEachIndexed { i, name ->
            Column(Modifier.width(IntrinsicSize.Max).clip(RoundedCornerShape(4.dp)).clickable { onPick(i) }, horizontalAlignment = Alignment.CenterHorizontally) {
                Text(name, Modifier.padding(horizontal = 2.dp).padding(top = 11.dp, bottom = 9.dp), color = if (i == on) Ed.Accent else Ed.Dim, fontSize = 11.sp, lineHeight = 16.sp, maxLines = 1)
                Box(Modifier.fillMaxWidth().height(2.dp).background(if (i == on) Ed.Accent else Color.Transparent))
            }
        }
    }

/** Header ke daayen: ek dabbe me jude naam, chuna hua bhara hua. */
@Composable
internal fun SegmentTabs(names: List<String>, on: Int, modifier: Modifier = Modifier, strong: Boolean = true, onPick: (Int) -> Unit) =
    Row(modifier.clip(RoundedCornerShape(7.dp)).background(Ed.Deep).horizontalScroll(rememberScrollState()).padding(2.dp)) {
        names.forEachIndexed { i, name ->
            val back = if (i != on) Color.Transparent else if (strong) Ed.Accent else Ed.Field
            Text(name, Modifier.clip(RoundedCornerShape(5.dp)).background(back).clickable { onPick(i) }.padding(horizontal = 8.dp, vertical = 4.dp),
                color = if (i != on) Ed.Dim else if (strong) Ed.Deep else Ed.Text, fontSize = 11.sp, lineHeight = 14.sp, maxLines = 1)
        }
    }

/** Kram badalne wala menu (kaun sa chuna hai, chunne par). */
internal class Sorting(val names: List<String>, val on: Int, val pick: (Int) -> Unit)

/** Khoj ka khana: baayen kaanch, patla ghera. */
@Composable
internal fun SearchBox(query: String, onQuery: (String) -> Unit, hint: String, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(6.dp)
    Row(modifier.clip(shape).background(Ed.Field).border(1.dp, Color(0xFF3A3A46), shape).padding(horizontal = 9.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        EdIcon(Icon.Search, 14.dp, Ed.Dim)
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) Text(hint, color = Ed.Dim, fontSize = 12.sp, lineHeight = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            BasicTextField(query, onQuery, Modifier.fillMaxWidth(), singleLine = true, textStyle = TextStyle(Ed.Text, 12.sp, lineHeight = 16.sp), cursorBrush = SolidColor(Ed.Accent))
        }
        if (query.isNotEmpty()) Text("✕", Modifier.clip(CircleShape).clickable { onQuery("") }.padding(horizontal = 3.dp), color = Ed.Dim, fontSize = 11.sp, lineHeight = 14.sp)
    }
}

/** Khoj aur (ho to) kram ka button. */
@Composable
internal fun SearchRow(query: String, onQuery: (String) -> Unit, hint: String, sort: Sorting? = null) =
    Row(Modifier.fillMaxWidth().padding(start = 9.dp, end = if (sort == null) 9.dp else 4.dp, top = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        SearchBox(query, onQuery, hint, Modifier.weight(1f))
        if (sort != null) Box {
            var open by remember { mutableStateOf(false) }
            IconBtn(Icon.Tune, { open = true }, size = 17.dp, tint = if (sort.on > 0) Ed.Accent else Ed.Text)
            if (open) DropMenu(sort.names.mapIndexed { k, name -> MenuEntry(name, checked = sort.on == k) { sort.pick(k) } }) { open = false }
        }
    }

/** Card wale tabs ka kram: jaisa hai, ya naam se. */
@Composable
internal fun cardSorting(on: Int, pick: (Int) -> Unit) = Sorting(LocalEditorLabels.current.shelf(Shelf.USUAL, 2), on, pick)

/** Gol chips ki patti; jagah kam ho to khisakti hai. */
@Composable
internal fun PillChips(names: List<String>, on: Int, onPick: (Int) -> Unit) =
    Row(Modifier.fillMaxWidth().padding(top = 8.dp).horizontalScroll(rememberScrollState()).padding(horizontal = 9.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        names.forEachIndexed { i, name ->
            val shape = RoundedCornerShape(12.dp)
            Text(name, Modifier.clip(shape).background(if (i == on) Color(0xFF45454F) else Color.Transparent).border(1.dp, if (i == on) Color(0xFF45454F) else Color(0xFF3A3A46), shape).clickable { onPick(i) }.padding(horizontal = 10.dp, vertical = 3.dp),
                color = Ed.Text, fontSize = 11.sp, lineHeight = 15.sp, maxLines = 1)
        }
    }

/** Do khane chaude card. */
@Composable
internal fun ColumnScope.CardGrid(content: LazyGridScope.() -> Unit) = LazyVerticalGrid(GridCells.Adaptive(104.dp), Modifier.fillMaxWidth().weight(1f).padding(horizontal = 9.dp), contentPadding = PaddingValues(vertical = 9.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)

/** Poori chaudai ka khana (button, note). */
internal fun LazyGridScope.wideItem(content: @Composable () -> Unit) = item(span = { GridItemSpan(maxLineSpan) }) { content() }

/**
 * Library ka ek card: tasveer, beech me naam, kone me +. `ready = false` = design me hai par abhi bana nahi.
 * `star` null = pasand ka nishan nahi. `below` = naam tasveer ke neeche. `art` ko pata chalta hai ki mouse upar hai (tabhi hile).
 */
@Composable
internal fun ArtCard(
    name: String, ratio: Float = 2f, on: Boolean = false, ready: Boolean = true, plus: Boolean = true, star: Boolean? = null, onStar: () -> Unit = {},
    label: Boolean = true, below: Boolean = false, modifier: Modifier = Modifier, onClick: () -> Unit, art: @Composable BoxScope.(Boolean) -> Unit = {},
) {
    val shape = RoundedCornerShape(8.dp)
    val hover = remember { MutableInteractionSource() }
    val over by hover.collectIsHoveredAsState()
    Box(modifier.hoverable(hover).fillMaxWidth().aspectRatio(ratio).clip(shape).background(Ed.Field).border(if (on) 2.dp else 1.dp, if (on) Ed.Accent else if (over) Ed.Dim else Ed.Line, shape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        if (below) Column(Modifier.padding(bottom = if (ready) 0.dp else 12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Box(Modifier.alpha(if (ready) 1f else 0.55f), contentAlignment = Alignment.Center) { art(over) }
            Text(name, Modifier.padding(horizontal = 6.dp), color = if (ready) Ed.Text else Ed.Dim, fontSize = 11.sp, lineHeight = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        } else Box(Modifier.matchParentSize().alpha(if (ready) 1f else 0.55f), contentAlignment = Alignment.Center) { art(over) }
        if (label && !below) Text(name, Modifier.padding(horizontal = 16.dp, vertical = 4.dp), color = if (ready) Color.White else Ed.Dim, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
            style = TextStyle(fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold, shadow = Shadow(Color.Black, Offset(0f, 1f), 5f)))
        if (star != null) Text(if (star) "★" else "☆", Modifier.align(Alignment.TopStart).clickable(onClick = onStar).padding(horizontal = 5.dp, vertical = 2.dp), color = if (star) Ed.Accent else Ed.Dim, fontSize = 14.sp, lineHeight = 16.sp)
        if (!ready) Text(LocalEditorLabels.current.comingSoon, Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color(0x99000000)).padding(vertical = 1.dp), color = Ed.Dim, fontSize = 9.sp, lineHeight = 12.sp, textAlign = TextAlign.Center, maxLines = 1)
        else if (plus) PlusBox(over, Modifier.align(Alignment.TopEnd).padding(4.dp), onClick = onClick)
    }
}

/** Kone ka chhota +. */
@Composable
internal fun PlusBox(bright: Boolean, modifier: Modifier = Modifier, back: Color = Color(0x80101014), onClick: () -> Unit) =
    Box(modifier.size(19.dp).clip(RoundedCornerShape(4.dp)).background(if (bright) Ed.Accent else back).clickable(onClick = onClick), contentAlignment = Alignment.Center) { PlusMark(10.dp, if (bright) Ed.Deep else Color.White) }

@Composable
internal fun PlusMark(size: Dp, color: Color) = Canvas(Modifier.size(size)) {
    val w = 1.4.dp.toPx(); val c = this.size.width / 2
    drawLine(color, Offset(0f, c), Offset(this.size.width, c), w, StrokeCap.Round); drawLine(color, Offset(c, 0f), Offset(c, this.size.width), w, StrokeCap.Round)
}

/** Peele (ya diye rang ke) ghere wala chauda button. */
@Composable
internal fun OutlineButton(text: String, modifier: Modifier = Modifier, icon: Icon? = null, brush: Brush = Brush.horizontalGradient(listOf(Ed.Accent, Ed.Accent)), color: Color = Ed.Text, iconColor: Color = color, onClick: () -> Unit) {
    val shape = RoundedCornerShape(8.dp)
    Row(modifier.fillMaxWidth().clip(shape).background(Ed.Field).border(1.5.dp, brush, shape).clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally)) {
        if (icon == Icon.Plus) PlusMark(11.dp, color) else if (icon != null) EdIcon(icon, 15.dp, iconColor)
        Text(text, color = color, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Tooti lakeer wala "+ laao". */
@Composable
internal fun DashedButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) =
    Text("＋  $text", modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).drawBehind {
        drawRoundRect(Ed.Dim.copy(alpha = 0.6f), cornerRadius = CornerRadius(8.dp.toPx()), style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))))
    }.clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 9.dp), color = Ed.Text, fontSize = 12.sp, lineHeight = 16.sp, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)

/** Panel bahut chhota: salah aur doosri jagah bhi milne wale button chhupao, saaman ko jagah do. */
internal val LocalShort = staticCompositionLocalOf { false }

/** Panel ke sabse neeche ki salah: ghere me, peele balb ke saath. */
@Composable
internal fun HintBar(text: String) {
    if (LocalShort.current) return
    val shape = RoundedCornerShape(7.dp)
    Row(Modifier.fillMaxWidth().padding(horizontal = 9.dp).padding(bottom = 8.dp).clip(shape).background(Ed.Field).border(1.dp, Color(0xFF3A3A46), shape).padding(horizontal = 9.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        EdIcon(Icon.Bulb, 14.dp, Ed.Accent)
        Text(text, color = Ed.Dim, fontSize = 11.sp, lineHeight = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun PaneNote(text: String, modifier: Modifier = Modifier) = Text(text, modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), color = Ed.Dim, fontSize = 12.sp, lineHeight = 16.sp, textAlign = TextAlign.Center)

/** Naam aur daayen chalu / band. */
@Composable
internal fun SwitchRow(name: String, on: Boolean, modifier: Modifier = Modifier, icon: Icon? = null, onChange: (Boolean) -> Unit) =
    Row(modifier.clip(RoundedCornerShape(8.dp)).clickable { onChange(!on) }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (icon != null) EdIcon(icon, 15.dp, if (on) Ed.Accent else Ed.Dim)
        Text(name, Modifier.weight(1f), color = Ed.Text, fontSize = 12.sp, lineHeight = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Box(Modifier.size(30.dp, 16.dp).clip(RoundedCornerShape(8.dp)).background(if (on) Ed.Accent else Ed.Line), contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart) {
            Box(Modifier.padding(2.dp).size(12.dp).clip(RoundedCornerShape(6.dp)).background(if (on) Ed.Deep else Ed.Dim))
        }
    }

/** Chaukor sahi-nishan wali line. */
@Composable
internal fun CheckRow(name: String, on: Boolean, color: Color = Ed.Head, modifier: Modifier = Modifier, onChange: (Boolean) -> Unit) =
    Row(modifier.clip(RoundedCornerShape(5.dp)).clickable { onChange(!on) }.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val shape = RoundedCornerShape(3.dp)
        Box(Modifier.size(14.dp).clip(shape).background(if (on) color else Color.Transparent).border(1.dp, if (on) color else Ed.Dim, shape), contentAlignment = Alignment.Center) {
            if (on) Text("✓", color = Ed.Deep, fontSize = 10.sp, lineHeight = 12.sp, fontWeight = FontWeight.Bold)
        }
        Text(name, color = Ed.Text, fontSize = 12.sp, lineHeight = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }

/** Chuna hua naam aur ▾; dabane par soochi. */
@Composable
internal fun PickBox(value: String, items: List<MenuEntry>, modifier: Modifier = Modifier) = Box(modifier) {
    var open by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(6.dp)
    Row(Modifier.fillMaxWidth().clip(shape).background(Ed.Field).border(1.dp, Ed.Line, shape).clickable { open = true }.padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(value, Modifier.weight(1f), color = Ed.Text, fontSize = 12.sp, lineHeight = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("▾", color = Ed.Dim, fontSize = 11.sp, lineHeight = 15.sp)
    }
    if (open) DropMenu(items) { open = false }
}

/** Pasand (★): app yaad rakhti hai, project nahi. */
internal class Favourites(private val host: TimelineHost, private val key: String) {
    private var all by mutableStateOf(host.recall(key).orEmpty().split('\n').filter { it.isNotEmpty() }.toSet())
    operator fun contains(id: String) = id in all
    fun toggle(id: String) { all = if (id in all) all - id else all + id; host.keep(key, all.joinToString("\n")) }
}

/** Card ke peeche ka shaant rang (tasveer na ho to). */
internal fun Modifier.calm(top: Color, bottom: Color) = drawWithContent { drawRect(Brush.linearGradient(listOf(top, bottom))); drawContent() }

/** 1:09 / 1:02:09; ek second se chhota ho to 0.45s. */
internal fun lengthText(seconds: Double): String {
    if (seconds > 0 && seconds < 1) return "${(seconds * 100 + 0.5).toInt() / 100.0}s"
    val t = (seconds + 0.5).toInt()
    fun two(n: Int) = n.toString().padStart(2, '0')
    return if (t >= 3600) "${t / 3600}:${two(t / 60 % 60)}:${two(t % 60)}" else "${t / 60}:${two(t % 60)}"
}

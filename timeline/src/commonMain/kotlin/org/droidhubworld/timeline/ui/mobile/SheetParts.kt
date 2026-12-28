package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.ui.*

/* Phone ki tab wali sheets (Overlay, Sticker, Captions, Background, Pro) ke saanjhe tukde. */

internal val PaneFill = Color(0xFF26262E)
internal val PaneEdge = Color(0xFF3A3A44)
internal val PaneRed = Color(0xFFEA3323)

/** Khisakne wala panna aur neeche tab ki patti; saari tab wali sheets isi par. */
@Composable
internal fun PaneSheet(title: String, icons: List<Icon>, names: List<String>, tab: Int, onTab: (Int) -> Unit, onCancel: () -> Unit, onDone: () -> Unit, content: @Composable ColumnScope.() -> Unit) =
    ToolSheet(listOfNotNull(title, names.getOrNull(tab)).joinToString(" · "), onCancel, onDone) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 4.dp), content = content)
        if (names.isNotEmpty()) PaneStrip(icons, names, tab, onTab)
    }

@Composable
internal fun PaneCard(content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 5.dp).clip(RoundedCornerShape(12.dp)).background(PaneFill).padding(horizontal = 10.dp, vertical = 8.dp), content = content)

@Composable
internal fun PaneHead(text: String) = Text(text, Modifier.padding(horizontal = 14.dp, vertical = 6.dp), color = Mo.Sub, fontSize = 12.sp)

@Composable
internal fun PaneYellow(text: String, onClick: () -> Unit) =
    Text(text, Modifier.clip(RoundedCornerShape(18.dp)).background(Mo.Pick).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp),
        color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)

@Composable
internal fun PaneChip(name: String, on: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Text(name, modifier.clip(shape).background(if (on) Mo.Pick.copy(alpha = .16f) else Color.Transparent).border(1.dp, if (on) Mo.Pick else PaneEdge, shape)
        .clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 7.dp), color = if (on) Mo.Pick else Mo.Text, fontSize = 12.sp, maxLines = 1, textAlign = TextAlign.Center,
        overflow = TextOverflow.Ellipsis)
}

@Composable
internal fun PaneRound(mark: String, onClick: () -> Unit) =
    Box(Modifier.size(30.dp).clip(CircleShape).background(PaneFill).clickable(onClick = onClick), contentAlignment = Alignment.Center) { Text(mark, color = Mo.Text, fontSize = 16.sp) }

@Composable
internal fun PaneIcon(icon: Icon, onClick: () -> Unit) =
    Box(Modifier.size(36.dp).clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) { EdIcon(icon, 18.dp, Mo.Text) }

/** Sheet ke neeche ki patti: nishaan aur naam. */
@Composable
internal fun PaneStrip(icons: List<Icon>, names: List<String>, on: Int, onPick: (Int) -> Unit) {
    Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = .07f)))
    Row(Modifier.fillMaxWidth().height(46.dp)) {
        icons.forEachIndexed { i, icon ->
            Column(Modifier.weight(1f).fillMaxHeight().clickable { onPick(i) }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                EdIcon(icon, 18.dp, if (i == on) Mo.Pick else Mo.Text)
                Text(names.getOrElse(i) { "" }, color = if (i == on) Mo.Pick else Mo.Sub, fontSize = 10.sp, lineHeight = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center)
            }
        }
    }
}

/** Card: naam, chhoti baat, daayen switch ("Apply to all clips"). */
@Composable
internal fun PaneToggle(title: String, sub: String, on: Boolean, onClick: () -> Unit) = PaneCard {
    Row(Modifier.fillMaxWidth().clickable(interactionSource = null, indication = null, onClick = onClick), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Mo.Text, fontSize = 13.sp, fontWeight = FontWeight.Bold, lineHeight = 16.sp, maxLines = 2)
            if (sub.isNotEmpty()) Text(sub, color = Mo.Sub, fontSize = 11.sp, lineHeight = 14.sp, maxLines = 2)
        }
        SheetSwitch(on)
    }
}

/** Beech me likhi baat aur neeche button (khali haalat, "hata diya"). */
@Composable
internal fun PaneMessage(title: String, sub: String = "", icon: Icon? = null, buttons: @Composable RowScope.() -> Unit = {}) = PaneCard {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (icon != null) EdIcon(icon, 30.dp, PaneRed)
        Text(title, color = Mo.Text, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        if (sub.isNotEmpty()) Text(sub, color = Mo.Sub, fontSize = 12.sp, lineHeight = 16.sp, textAlign = TextAlign.Center)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically, content = buttons)
    }
}

/** "Hata diya" wala panna: Undo (kuch ho to) aur dobara jodne ka button. */
@Composable
internal fun PaneDeleted(title: String, sub: String, undo: (() -> Unit)?, again: String, onAgain: () -> Unit) {
    val s = LocalEditorLabels.current
    PaneMessage(title, sub, Icon.Trash) {
        if (undo != null) SheetPill("↺  " + s.prop(Prop.AU_UNDO), undo)
        PaneYellow("＋  $again", onAgain)
    }
}

/** Dhoondhne ka khana. */
@Composable
internal fun PaneSearch(query: String, hint: String, onChange: (String) -> Unit) =
    BasicTextField(query, onChange, Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp).clip(RoundedCornerShape(20.dp)).background(PaneFill).padding(horizontal = 16.dp, vertical = 10.dp),
        singleLine = true, textStyle = TextStyle(Mo.Text, 13.sp), cursorBrush = SolidColor(Mo.Pick),
        decorationBox = { field -> Box { if (query.isEmpty()) Text(hint, color = Mo.Dim, fontSize = 13.sp); field() } })

/** Do-teen me se ek (Fit / Fill): chuna hua peela. */
@Composable
internal fun PaneSegments(names: List<String>, on: Int, modifier: Modifier = Modifier, onPick: (Int) -> Unit) =
    Row(modifier.fillMaxWidth().padding(horizontal = 14.dp).clip(RoundedCornerShape(18.dp)).background(PaneFill).padding(3.dp)) {
        names.forEachIndexed { i, name ->
            Text(name, Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(if (i == on) Mo.Pick else Color.Transparent).clickable { onPick(i) }.padding(horizontal = 4.dp, vertical = 8.dp),
                color = if (i == on) Color.Black else Mo.Text, fontSize = 12.sp, fontWeight = if (i == on) FontWeight.Bold else FontWeight.Normal, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }

/* ---- rang, tab, tiles ---- */

@Composable
internal fun PaneSwatch(color: Color, on: Boolean, onClick: () -> Unit) =
    Box(Modifier.size(30.dp).clip(CircleShape).border(if (on) 2.dp else 1.dp, if (on) Mo.Pick else PaneEdge, CircleShape).clickable(onClick = onClick).padding(3.dp).clip(CircleShape).background(color))

@Composable
internal fun PaneSwatches(colors: List<String>, now: String, onPick: (String) -> Unit) =
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        colors.forEach { c -> PaneSwatch(inkOf(c), c.equals(now, true)) { onPick(c) } }
    }

/** Neeche lakeer wale tab. */
@Composable
internal fun PaneTabs(names: List<String>, picked: Int, spread: Boolean, onPick: (Int) -> Unit) =
    Row(Modifier.fillMaxWidth().then(if (spread) Modifier else Modifier.horizontalScroll(rememberScrollState())).padding(horizontal = 6.dp)) {
        names.forEachIndexed { i, name ->
            Column((if (spread) Modifier.weight(1f) else Modifier).clickable { onPick(i) }.padding(horizontal = 9.dp).padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(name, color = if (i == picked) Mo.Text else Mo.Sub, fontSize = 13.sp, fontWeight = if (i == picked) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
                Box(Modifier.padding(top = 6.dp).size(30.dp, 2.dp).background(if (i == picked) Mo.Pick else Color.Transparent))
            }
        }
    }

/** Naam wala chhota card, upar uska namuna. */
@Composable
internal fun PaneTile(name: String, on: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, dim: Boolean = false, height: Dp = 66.dp, art: @Composable BoxScope.() -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Column(modifier.height(height).clip(shape).background(PaneFill).border(if (on) 2.dp else 1.dp, if (on) Mo.Pick else PaneEdge, shape).clickable(onClick = onClick).padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center, content = art)
        Text(name, color = if (on) Mo.Pick else if (dim) Mo.Dim else Mo.Sub, fontSize = if (name.length > 13) 9.sp else 10.sp, letterSpacing = 0.sp, lineHeight = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** `columns`-`columns` ke card (poora tab ek saath khisakta hai, isliye apni scroll nahi). */
@Composable
internal fun PaneTiles(count: Int, columns: Int, cell: @Composable (Int, Modifier) -> Unit) =
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        (0 until count).chunked(columns).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { cell(it, Modifier.weight(1f)) }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }

/** "#RRGGBB" ka khana aur uske paas rang; poora likhte hi lagta hai. */
@Composable
internal fun PaneHex(value: String, onSet: (String) -> Unit) {
    var hex by remember(value) { mutableStateOf(value) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(28.dp).clip(RoundedCornerShape(6.dp)).background(inkOf(value)).border(1.dp, PaneEdge, RoundedCornerShape(6.dp)))
        BasicTextField(hex, { typed ->
            hex = "#" + typed.removePrefix("#").filter { it.isDigit() || it.lowercaseChar() in 'a'..'f' }.take(6).uppercase()
            if (hex.length == 7) onSet(hex)
        }, Modifier.width(92.dp).clip(RoundedCornerShape(8.dp)).background(PaneFill).padding(horizontal = 10.dp, vertical = 8.dp), singleLine = true, textStyle = TextStyle(Mo.Text, 13.sp), cursorBrush = SolidColor(Mo.Pick))
    }
}

/** Slider `range` me; maan aakhir me. */
@Composable
internal fun PaneAmount(name: String, value: Double, range: ClosedFloatingPointRange<Double>, shown: String, onChange: (Double) -> Unit) =
    SheetAmount(name.replace('\n', ' '), shown, ((value - range.start) / (range.endInclusive - range.start)).toFloat(), { onChange(range.start + (range.endInclusive - range.start) * it) })

package org.droidhubworld.timeline.ui.desktop.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.desktop.*

private val COLORS = mapOf("gold" to Color(0xFFFFD60A), "red" to Color(0xFFFF4D4D), "white" to Color.White)

/** Titles ya templates (`templates`): card dabao ya clip par khincho; jude text ka Inspector turant khulta hai. */
@Composable
internal fun ColumnScope.TextLibrary(host: TimelineHost, state: DeskState, run: DeskCommands, drag: MediaDrag, templates: Boolean) {
    val s = LocalEditorLabels.current
    var query by remember(templates) { mutableStateOf("") }
    var chip by remember { mutableStateOf(0) }
    var sort by remember { mutableStateOf(0) }
    val styles = if (templates) TitleStyles.TEMPLATES else TitleStyles.TITLES
    val names = s.shelf(if (templates) Shelf.M_NEON else Shelf.T_BOLD, styles.size)
    // kai line wale namune ka apna matn; ek line wale ka uska naam hi
    val lines = mapOf("pair" to Shelf.L_PAIR, "chapter" to Shelf.L_CHAPTER, "outro" to Shelf.L_OUTRO, "myvlog" to Shelf.L_VLOG, "offer" to Shelf.L_OFFER)
    fun words(i: Int) = lines[styles[i].id]?.let { s.shelf(it).split('/') } ?: listOf(names[i])
    fun add(lines: List<TextItem>, at: Double) {
        val now = run.now()
        val i = clipAt(now, at)
        if (i < 0) return host.message(s.emptyHint)
        run.edit(TimelineModel.update(now, i, now.clips[i].copy(texts = now.clips[i].texts + lines)))
        DeskLayout.textTab = 0; run.pick(Picked(Part.TEXT, i, line = now.clips[i].texts.size))
    }
    fun add(i: Int, at: Double) {
        val style = styles[i]
        if (!style.ready) return host.message(s.comingSoon)
        val sticker = Stickers.all.firstOrNull { it.id == style.sticker }
        if (sticker != null) addSticker(host, run, sticker, at, s.emptyHint)
        else add(style.lines.zip(words(i)) { line, text -> line.copy(text = text) }, at)
    }
    SearchRow(query, { query = it }, s.shelf(if (templates) Shelf.FIND_TEMPLATES else Shelf.FIND_TITLES), cardSorting(sort) { sort = it })
    if (templates) PillChips(listOf(s.allStyles) + s.shelf(Shelf.INTRO, 5), chip) { chip = it }
    else OutlineButton(s.shelf(Shelf.DEFAULT_TEXT), Modifier.padding(horizontal = 9.dp).padding(top = 9.dp), Icon.Plus, color = Ed.Accent) { add(listOf(TextItem(s.shelf(Shelf.YOUR_TEXT))), state.time) }
    val shown = styles.indices.filter { i -> (!templates || chip == 0 || TitleStyles.GROUPS[chip - 1] in styles[i].groups) && (query.isBlank() || names[i].contains(query.trim(), ignoreCase = true)) }.let { if (sort == 1) it.sortedBy { i -> names[i].lowercase() } else it }
    if (shown.isEmpty()) PaneNote(s.deskNotes.split('|')[10])
    CardGrid {
        items(shown, key = { styles[it].id }) { i ->
            val style = styles[i]
            val art: @Composable BoxScope.() -> Unit = { StyleArt(host, style, words(i)) }
            val card = DragCard(names[i], if (style.sticker.isEmpty()) Aim.CLIP else Aim.TIME, picture = art) { add(i, it) }
            ArtCard(names[i], ratio = if (templates) 1.7f else 1.9f, ready = style.ready, label = false, modifier = if (style.ready) Modifier.cardDrag(drag, card) else Modifier, onClick = { add(i, state.time) }) { art() }
        }
    }
    HintBar(s.shelf(if (templates) Shelf.HINT_TEMPLATE else Shelf.HINT_TITLE))
}

/** Card par text usi rang aur anupaat me jaisa video par lagega; jo abhi bane nahi unka bhi andaza dikhta hai. */
@Composable
private fun BoxScope.StyleArt(host: TimelineHost, style: TitleStyle, words: List<String>) {
    Box(Modifier.matchParentSize().calm(Color(0xFF2B2B34), Color(0xFF1A1A20)))
    if (style.sticker.isNotEmpty()) {
        Stickers.all.firstOrNull { it.id == style.sticker }?.let { rememberPicture(host, it.source) }?.let { StickerImage(it, 12, Modifier.fillMaxSize().padding(8.dp)) }
        return
    }
    if (style.id in TitleStyles.SKETCHED) return Sketch(style.id, words.first())
    Column(Modifier.padding(horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        val many = style.lines.size > 1
        style.lines.zip(words).forEach { (line, text) ->
            var size = (line.size / 150f * 17f).coerceIn(9f, 17f) * if (style.lines.size > 2) .85f else 1f
            if (many) size = minOf(size, 170f / text.length.coerceAtLeast(1))   // lambi line card me poori aaye
            Text(text, color = COLORS[line.color] ?: Color.White, textAlign = TextAlign.Center, maxLines = if (many) 1 else 2, overflow = TextOverflow.Ellipsis,
                style = TextStyle(fontSize = size.sp, lineHeight = (size * 1.15f).sp, fontWeight = if (line.size > 80) FontWeight.Black else FontWeight.SemiBold, shadow = Shadow(Color.Black, Offset(1f, 2f), 3f)))
        }
    }
}

/** Neon, naam patti, typewriter, retro: card par unka chhota chitra. */
@Composable
private fun Sketch(id: String, name: String) {
    @Composable fun line(text: String, style: TextStyle, modifier: Modifier = Modifier) = Text(text, modifier, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis, style = style)
    val base = TextStyle(Color.White, 13.sp, FontWeight.Bold, lineHeight = 15.sp)
    val glow = base.copy(color = Ed.Head, shadow = Shadow(Ed.Head, blurRadius = 14f))
    Box(Modifier.padding(start = 8.dp, end = 8.dp, bottom = 10.dp)) {
        when (id) {
            "neon" -> line(name, glow.copy(fontSize = 15.sp))
            "neonvlog" -> line(name, glow, Modifier.border(1.5.dp, Color(0xFFFF4DB8), RoundedCornerShape(5.dp)).padding(horizontal = 8.dp, vertical = 2.dp))
            "lower" -> Column(horizontalAlignment = Alignment.Start) { line(name, base.copy(fontWeight = FontWeight.Normal)); Box(Modifier.padding(top = 2.dp).size(54.dp, 1.5.dp).background(Ed.Accent)) }
            "lowerthird" -> Row(Modifier.height(IntrinsicSize.Min)) { Box(Modifier.width(3.dp).fillMaxHeight().background(Ed.Head)); line(name, base.copy(color = Color.Black, fontSize = 12.sp), Modifier.background(Color.White).padding(horizontal = 8.dp, vertical = 2.dp)) }
            "quote" -> line("$name|", base.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Normal))
            else -> line(name, base.copy(brush = Brush.verticalGradient(listOf(Color(0xFF6FD3FF), Color(0xFFFF6FA5), Color(0xFFFFB45E))), fontSize = 15.sp, lineHeight = 17.sp, fontWeight = FontWeight.Black))
        }
    }
}

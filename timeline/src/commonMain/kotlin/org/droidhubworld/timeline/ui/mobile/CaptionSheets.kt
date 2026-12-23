package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import kotlin.math.roundToInt

/** Quick style ke chaar, aur `CP_GROUPS` ke hisaab se baaki. */
private val QUICK = listOf("plain", "yellow", "punch", "pill")
private val GROUPS = listOf(null, listOf("yellow", "punch", "pill", "pink"), listOf("plain", "outline", "box", "mono", "paper"),
    listOf("violet", "pink", "comic"), listOf("pill", "yellow", "box", "violet", "cream"), listOf("punch", "pink", "comic", "violet"))

/** Phone ke Captions (design M50–M61): Auto, Style, Animation, Edit text, Bilingual, Delete. */
@Composable
internal fun PhoneCaptionSheet(desk: ProDesk, link: ProLink) {
    val s = LocalEditorLabels.current
    val now by rememberUpdatedState(link)
    val names = s.prop(Prop.CP_TABS).split(',')
    val maker = rememberCaptionMaker(link.host)
    CaptionProgress(maker)
    // namune dheere badalte hain; sunte waqt bilkul band, taaki phone ka poora zor sunne ko mile
    var clock by remember { mutableStateOf(0.0) }
    LaunchedEffect(maker.progress == null, desk.tab) { while (maker.progress == null && desk.tab <= 2) { delay(150); clock += 0.15 } }
    /** Khali line na bache (likhte waqt khali rehne dete hain). */
    fun finish() {
        val t = now.history.present
        val kept = t.captions.filter { it.text.isNotBlank() }
        if (kept.size != t.captions.size) now.commit(desk, t.copy(captions = kept))
        desk.close()
    }
    PaneSheet(s.captions, listOf(Icon.Captions, Icon.Letter, Icon.Motion, Icon.Pencil, Icon.Rearrange, Icon.Trash), names, desk.tab, { i ->
        // Delete: dabate hi hatta hai; "Undo" se wapas
        if (i == 5 && desk.tab != 5) {
            val t = now.history.present
            if (t.captions.isNotEmpty()) now.step(desk, t.copy(captions = emptyList(), captionStyle = ""))
        }
        desk.tab = i
    }, { now.cancel(desk) }, ::finish) {
        when (desk.tab) {
            0 -> AutoPane(desk, link, maker, clock)
            1 -> StylePane(desk, link, clock)
            2 -> AnimationPane(desk, link, clock)
            CP_EDIT_TAB -> EditPane(desk, link)
            4 -> BilingualPane(link)
            else -> CaptionsGone(desk, link)
        }
    }
}

/** Naya roop: captions hon to turant, na hon to banne par. */
private fun ProLink.look(desk: ProDesk, style: String) {
    desk.style = style
    val t = history.present
    if (t.captions.isNotEmpty()) commit(desk, t.copy(captionStyle = style))
}

/** Playhead par nayi line, aur use likhne wala panna. */
private fun ProLink.write(desk: ProDesk, s: EditorLabels) {
    val t = history.present
    val here = t.captions.indexOfFirst { time >= it.start && time < it.end }
    if (here >= 0) { desk.line = here; desk.tab = CP_EDIT_TAB; return }
    val next = CaptionLines.add(t.captions, time, t.totalSeconds, s.captions) ?: return host.message(s.prop(Prop.CAP_NO_ROOM))
    step(desk, t.copy(captions = next, captionStyle = t.captionStyle.ifEmpty { desk.style }))
    desk.line = next.indexOfFirst { time >= it.start && time < it.end }
    desk.tab = CP_EDIT_TAB
}

/* ------------------------------------------------------------------------------------------------- Auto */

@Composable
private fun AutoPane(desk: ProDesk, link: ProLink, maker: CaptionMaker, clock: Double) {
    val s = LocalEditorLabels.current
    val now by rememberUpdatedState(link)
    val scope = rememberCoroutineScope()
    var language by remember { mutableStateOf(0) }     // 0 = auto, warna CAPTION_LANGUAGES[i-1]
    var spoken by remember { mutableStateOf(false) }   // voiceover (nahi to video)
    var english by remember { mutableStateOf(false) }
    var choosing by remember { mutableStateOf(-1) }    // 0 bhasha, 1 aawaz, 2 anuvaad
    PaneCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            EdIcon(Icon.Sparkle, 22.dp, Mo.Pick)
            Column(Modifier.weight(1f)) {
                Text(s.prop(Prop.CP_AUTO), color = Mo.Text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(s.prop(Prop.CP_AUTO_SUB), color = Mo.Sub, fontSize = 11.sp, lineHeight = 14.sp)
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(Prop.CP_LANGUAGE to if (language == 0) s.autoDetect else CAPTION_LANGUAGES[language - 1].second,
                Prop.CP_SOURCE to if (spoken) s.voiceover else s.videoSource, Prop.CP_TRANSLATE to if (english) "English" else s.noTranslation).forEachIndexed { i, (name, value) ->
                val shape = RoundedCornerShape(10.dp)
                Column(Modifier.weight(1f).clip(shape).background(Mo.Surface).border(1.dp, if (choosing == i) Mo.Pick else PaneEdge, shape).clickable { choosing = if (choosing == i) -1 else i }.padding(horizontal = 8.dp, vertical = 5.dp)) {
                    Text(s.prop(name), color = Mo.Sub, fontSize = 10.sp, lineHeight = 12.sp, maxLines = 1)
                    Row {
                        Text(value, Modifier.weight(1f, false), color = Mo.Text, fontSize = 12.sp, lineHeight = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(" ⌄", color = Mo.Text, fontSize = 12.sp, lineHeight = 15.sp)
                    }
                }
            }
        }
        if (choosing >= 0) FlowRow(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            @Composable fun option(name: String, on: Boolean, pick: () -> Unit) = PaneChip(name, on, Modifier.widthIn(min = 64.dp)) { pick(); choosing = -1 }
            when (choosing) {
                0 -> { option(s.autoDetect, language == 0) { language = 0 }; CAPTION_LANGUAGES.forEachIndexed { i, l -> option(l.second, language == i + 1) { language = i + 1 } } }
                1 -> { option(s.videoSource, !spoken) { spoken = false }; option(s.voiceover, spoken) { if (now.history.present.voices.isEmpty()) now.host.message(s.recordFirst) else spoken = true } }
                // abhi anuvaad sirf English me banta hai
                else -> { option(s.noTranslation, !english) { english = false }; option("English", english) { english = true }; option("Hindi", false) { now.soon() } }
            }
        }
        Text("✦  " + s.prop(Prop.CP_GENERATE), Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Mo.Pick).clickable {
            maker.start({ now.history.present }, language, spoken, english, desk.style, s) { now.step(desk, it); desk.line = 0; desk.tab = CP_EDIT_TAB }
        }.padding(vertical = 11.dp), color = Color.Black, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }
    fun upload() {
        scope.launch {
            val file = (now.host.pickFiles(Subtitles.TYPES) ?: return@launch now.soon()).firstOrNull() ?: return@launch
            val t = now.history.present
            val lines = Subtitles.parse(now.host.readText(file).orEmpty()).filter { it.start < t.totalSeconds }.map { it.copy(end = minOf(it.end, t.totalSeconds)) }
            if (lines.isEmpty()) return@launch now.host.message(s.shelf(Shelf.BAD_SUBS))
            now.step(desk, t.copy(captions = lines, captionStyle = desk.style)); desk.line = 0; desk.tab = CP_EDIT_TAB
        }
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(Triple(Icon.Pencil, Prop.CP_MANUAL, s.prop(Prop.CP_MANUAL_SUB)), Triple(Icon.Upload, Prop.CP_UPLOAD, ".SRT / .VTT")).forEachIndexed { i, (icon, name, sub) ->
            Row(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(PaneFill).clickable { if (i == 0) now.write(desk, s) else upload() }.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EdIcon(icon, 18.dp, Mo.Text)
                Column(Modifier.weight(1f)) {
                    Text(s.prop(name), color = Mo.Text, fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.Bold, maxLines = 2)
                    Text(sub, color = Mo.Sub, fontSize = 10.sp, lineHeight = 13.sp, maxLines = 1)
                }
            }
        }
    }
    Row(Modifier.fillMaxWidth().padding(end = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        PaneHead(s.prop(Prop.CP_QUICK))
        Spacer(Modifier.weight(1f))
        Text(s.prop(Prop.CP_SEE_ALL), Modifier.clip(RoundedCornerShape(8.dp)).clickable { desk.tab = 1 }.padding(4.dp), color = Mo.Pick, fontSize = 12.sp, maxLines = 1)
    }
    Looks(desk, link, QUICK, 4, clock)
}

/* ------------------------------------------------------------------------------------------------- Style */

@Composable
private fun StylePane(desk: ProDesk, link: ProLink, clock: Double) {
    val s = LocalEditorLabels.current
    var group by remember { mutableStateOf(0) }
    // aakhir me nahi: "Apna roop" pehla chip, taaki dhoondhna na pade
    SheetChips(listOf(s.prop(Prop.CP_OWN)) + s.prop(Prop.CP_GROUPS).split(','), group + 1) { group = it - 1 }
    if (group < 0) OwnLook(desk, link) else Looks(desk, link, GROUPS[group] ?: Captions.styles.map { it.id }, 3, clock)
}

/** Apna font, size aur rang; chune hue style ke upar. */
@Composable
private fun OwnLook(desk: ProDesk, link: ProLink) {
    val s = LocalEditorLabels.current
    val now by rememberUpdatedState(link)
    val style = link.history.present.captionStyle.ifEmpty { desk.style }
    val own = Captions.own(style); val look = Captions.style(style)
    fun set(change: (CaptionOwn) -> CaptionOwn) { val t = now.history.present; desk.style = Captions.withOwn(t.captionStyle.ifEmpty { desk.style }, change); if (t.captions.isNotEmpty()) now.commit(desk, t.copy(captionStyle = desk.style)) }
    var part by remember { mutableStateOf(0) }
    SheetChips(s.fontNames(CaptionOwn.FONTS), CaptionOwn.FONTS.indexOf(look.font)) { i -> set { it.copy(font = CaptionOwn.FONTS[i]) } }
    PaneAmount(s.prop(Prop.SIZE), look.size * 100, CaptionOwn.SMALL * 100..CaptionOwn.BIG * 100, "${(look.size * 100).roundToInt()}%") { v -> set { it.copy(size = v.roundToInt() / 100.0) } }
    SheetChips(listOf(Prop.TEXT_COLOR, Prop.CAP_HIGHLIGHT, Prop.CAP_OUTLINE, Prop.PLATE).map { s.prop(it) }, part) { part = it }
    fun ink(c: Long?) = c?.let { "#" + (it and 0xFFFFFF).toString(16).padStart(6, '0').uppercase() }.orEmpty()
    fun put(c: String) = set { when (part) { 0 -> it.copy(color = c); 1 -> it.copy(active = c); 2 -> it.copy(outline = c); else -> it.copy(bg = c) } }
    PaneSwatches(FEW, ink(when (part) { 0 -> look.color; 1 -> look.activeBg ?: look.active; 2 -> look.outline; else -> look.bg }), ::put)
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (part > 0) PaneChip(s.prop(Prop.L_NONE), (if (part == 1) look.activeBg ?: look.active else if (part == 2) look.outline else look.bg) == null) { put(CaptionOwn.NONE) }
        PaneChip(s.prop(Prop.CAP_SHADOW), look.shadow) { set { it.copy(shadow = !it.shadow) } }
        if (own != CaptionOwn()) PaneChip("↺ " + s.reset, false) { set { CaptionOwn() } }
    }
}

/** Roop ki tiles: chalti jhalak aur naam. */
@Composable
private fun Looks(desk: ProDesk, link: ProLink, ids: List<String>, columns: Int, clock: Double) {
    val s = LocalEditorLabels.current
    val names = s.prop(Prop.CP_STYLES).split(',')
    val style = link.history.present.captionStyle.ifEmpty { desk.style }
    val picked = Captions.base(style)
    PaneTiles(ids.size, columns) { i, m ->
        val id = ids[i]
        PaneTile(names.getOrElse(Captions.styles.indexOfFirst { it.id == id }) { id }, id == picked, { link.look(desk, Captions.keepMode(id, style)) }, m) { CaptionSample(Captions.style(id), clock) }
    }
}

@Composable
private fun CaptionSample(look: CaptionStyle, clock: Double) {
    val size = with(LocalDensity.current) { 13.dp.toPx() }
    CaptionLayer(Captions.frame(listOf(Caption(0.0, 1.8, "Aa चलो")), look, clock % 2.0 * 0.9), look, Modifier.fillMaxSize(), size = size, center = 0.54f)
}

/* ------------------------------------------------------------------------------------------------- Animation */

@Composable
private fun AnimationPane(desk: ProDesk, link: ProLink, clock: Double) {
    val s = LocalEditorLabels.current
    var part by remember { mutableStateOf(0) }   // In, Out, Loop
    val style = link.history.present.captionStyle.ifEmpty { desk.style }
    SheetChips(s.prop(Prop.LY_ANIM_TABS).split(','), part) { part = it }
    val names = s.prop(listOf(Prop.CP_ANIMS, Prop.CP_OUTS, Prop.CP_LOOPS)[part]).split(',')
    // In me pehle teen "shabd kaise dikhein" hain (apni jagah rehte hain), baaki aane ki chaal; Out / Loop me pehla "koi nahi"
    val slot = listOf(Captions.IN, Captions.OUT, Captions.LOOP)[part]
    val ids = listOf(CaptionAnim.IN, CaptionAnim.OUT, CaptionAnim.LOOP)[part]
    val modes = if (part == 0) Captions.MODES.size else 0
    val first = if (part == 0) modes else 1
    val picked = ids.indexOf(Captions.anim(style, slot))
    fun made(i: Int) = if (i < modes) Captions.withAnim(Captions.withMode(style, Captions.MODES[i]), slot, "") else Captions.withAnim(style, slot, ids.getOrElse(i - first) { "" })
    PaneTiles(names.size, 4) { i, m ->
        PaneTile(names[i], if (picked >= 0) i == picked + first else if (part == 0) Captions.MODES[minOf(i, 2)] == Captions.mode(style) && i < modes else i == 0, { link.look(desk, made(i)) }, m) {
            if (part > 0 && i == 0) EdIcon(Icon.Minus, 20.dp, Mo.Text) else CaptionSample(Captions.style(made(i)), clock)
        }
    }
    PaneHead(s.prop(Prop.CP_ANIM_NOTE))
}

/* ------------------------------------------------------------------------------------------------- Edit text */

@Composable
private fun EditPane(desk: ProDesk, link: ProLink) {
    val s = LocalEditorLabels.current
    val now by rememberUpdatedState(link)
    val list = link.history.present.captions
    if (list.isEmpty()) return PaneMessage(s.prop(Prop.CP_EMPTY), s.prop(Prop.CP_EMPTY_SUB)) {
        SheetPill(s.prop(Prop.CP_MANUAL), { now.write(desk, s) })
        PaneYellow("✦  " + s.prop(Prop.CP_AUTO)) { desk.tab = 0 }
    }
    // playhead jis line par jaye wahi chuni
    LaunchedEffect(link.time) { list.indexOfFirst { now.time >= it.start && now.time < it.end }.takeIf { it >= 0 }?.let { desk.line = it } }
    fun edit(change: (List<Caption>) -> List<Caption>) { val t = now.history.present; now.step(desk, t.copy(captions = change(t.captions))) }
    var timing by remember { mutableStateOf(false) }
    val tools = s.prop(Prop.CP_LINE_TOOLS).split(',')
    list.forEachIndexed { i, line ->
        val on = i == desk.line
        val shape = RoundedCornerShape(12.dp)
        val near = remember { BringIntoViewRequester() }
        LaunchedEffect(on) { if (on) { delay(60); near.bringIntoView() } }
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp).bringIntoViewRequester(near).clip(shape).background(PaneFill).border(if (on) 1.5.dp else 0.dp, if (on) Mo.Pick else Color.Transparent, shape)
            .clickable(enabled = !on) { desk.line = i; now.onSeek(line.start + .01) }.padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${tenths(line.start)} – ${tenths(line.end)}", Modifier.clip(RoundedCornerShape(10.dp)).background(if (on) Mo.Pick else Mo.Surface).padding(horizontal = 8.dp, vertical = 2.dp),
                    color = if (on) Color.Black else Mo.Sub, fontSize = 11.sp, lineHeight = 14.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
                if (on) Text(s.prop(Prop.CP_ACTIVE), color = Mo.Sub, fontSize = 11.sp, maxLines = 1)
                Spacer(Modifier.weight(1f))
                Box(Modifier.clip(RoundedCornerShape(8.dp)).clickable { edit { l -> l.filterIndexed { k, _ -> k != i } }; desk.line = -1 }.padding(5.dp)) { EdIcon(Icon.Trash, 16.dp, Mo.Sub) }
            }
            if (!on) Text(line.text, color = Mo.Text, fontSize = 13.sp, lineHeight = 17.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            else {
                // likhte waqt apna text; line hi badal jaye (split, merge, undo) to naya
                var text by remember(line.start, line.end) { mutableStateOf(line.text) }
                BasicTextField(text, { v ->
                    text = v.replace('\n', ' ')
                    val t = now.history.present
                    now.commit(desk, t.copy(captions = t.captions.mapIndexed { k, c -> if (k == i) c.copy(text = text) else c }))
                }, Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Mo.Surface).border(1.dp, PaneEdge, RoundedCornerShape(8.dp)).padding(10.dp),
                    textStyle = TextStyle(color = Mo.Text, fontSize = 14.sp, lineHeight = 18.sp), cursorBrush = SolidColor(Mo.Playhead))
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SheetPill(tools[0], { edit { CaptionLines.split(it, i) } })
                    SheetPill(tools[1], { edit { CaptionLines.join(it, i) } }, if (i < list.lastIndex) Modifier else Modifier.alpha(.4f))
                    SheetPill(tools[2], { timing = !timing }, on = timing)
                }
                if (timing) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(true, false).forEach { start ->
                        if (!start) Spacer(Modifier.weight(1f))
                        PaneRound("−") { edit { CaptionLines.nudge(it, i, start, -0.1, now.history.present.totalSeconds) } }
                        Text(tenths(if (start) line.start else line.end), color = Mo.Text, fontSize = 13.sp, maxLines = 1)
                        PaneRound("+") { edit { CaptionLines.nudge(it, i, start, 0.1, now.history.present.totalSeconds) } }
                    }
                }
            }
        }
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SheetPill("＋ " + s.prop(Prop.CP_ADD_LINE), { now.write(desk, s) })
        if (desk.steps.isNotEmpty()) SheetPill("↺ " + s.prop(Prop.AU_UNDO), { now.back(desk) })
    }
}

/* ------------------------------------------------------------------------------------------------- Bilingual, Delete */

/** Do bhasha: poora roop dikhta hai, kaam abhi nahi. */
@Composable
private fun BilingualPane(link: ProLink) {
    val s = LocalEditorLabels.current
    val soon = link.soon
    Text(s.comingSoon, Modifier.padding(horizontal = 14.dp, vertical = 4.dp).clip(RoundedCornerShape(10.dp)).background(Mo.Pick.copy(alpha = .16f)).padding(horizontal = 10.dp, vertical = 4.dp), color = Mo.Pick, fontSize = 11.sp)
    PaneToggle(s.prop(Prop.CP_BI), s.prop(Prop.CP_BI_SUB), false, soon)
    @Composable fun part(name: Prop, items: List<String>) {
        PaneHead(s.prop(name))
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { items.forEach { PaneChip(it, false, Modifier.weight(1f).alpha(.6f), soon) } }
    }
    part(Prop.CP_BI_PAIR, listOf("हिन्दी", "English"))
    part(Prop.CP_BI_METHOD, s.prop(Prop.CP_BI_METHODS).split(','))
    part(Prop.CP_BI_LAYOUT, s.prop(Prop.CP_BI_LAYOUTS).split(','))
}

@Composable
private fun CaptionsGone(desk: ProDesk, link: ProLink) {
    val s = LocalEditorLabels.current
    val gone = desk.steps.isNotEmpty() && link.history.present.captions.isEmpty()
    PaneDeleted(s.prop(if (gone) Prop.CP_DELETED else Prop.CP_EMPTY), s.prop(if (gone) Prop.CP_DELETED_SUB else Prop.CP_EMPTY_SUB),
        if (gone) ({ if (link.back(desk)) desk.tab = CP_EDIT_TAB }) else null, s.prop(Prop.CP_AUTO)) { desk.tab = 0 }
}

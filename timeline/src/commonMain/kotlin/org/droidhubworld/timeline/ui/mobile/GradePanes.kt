package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.EdIcon
import org.droidhubworld.timeline.ui.Icon
import org.droidhubworld.timeline.ui.desktop.inspector.DotPad
import org.droidhubworld.timeline.ui.desktop.inspector.Rail
import org.droidhubworld.timeline.ui.desktop.inspector.pad
import org.droidhubworld.timeline.ui.desktop.inspector.trace
import kotlin.math.abs
import kotlin.math.roundToInt

private val LINES = listOf(Color.White, Color(0xFFFF4B33), Color(0xFF3FBF3F), Color(0xFF3B82F6))

/** Graphs: chaar gole (sab, laal, hara, neela), rekha khincho; khali jagah dabao = naya bindu; bindu chhuo to chuna, phir 🗑 (ya do baar dabao) = hatao. Kone me (andar, bahar) 0..255. */
@Composable
internal fun CurvePane(grade: Grade, onGrade: (Grade) -> Unit, modifier: Modifier, /** Rangon wali qataar ke shuru me ("Apply to all"). */ lead: @Composable () -> Unit = {}) {
    var line by remember { mutableStateOf(0) }
    var picked by remember(line) { mutableStateOf(-1) }
    val now by rememberUpdatedState(grade); val change by rememberUpdatedState(onGrade); val at by rememberUpdatedState(line)
    fun dots() = now.curves[at].ifEmpty { Grade.ENDS }
    fun put(list: List<Dot>) = change(now.withCurve(at, if (list == Grade.ENDS) emptyList() else list))
    Column(modifier.fillMaxWidth().padding(horizontal = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        val mine = grade.curves[line].ifEmpty { Grade.ENDS }; val removable = picked in 1 until mine.lastIndex   // dono sire nahi hatte
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { lead() }
            Row(Modifier.padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                LINES.forEachIndexed { i, c ->
                    Column(Modifier.clickable(interactionSource = null, indication = null) { line = i }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(26.dp).border(2.dp, if (i == line) c else Color.Transparent, CircleShape).padding(5.dp).background(c, CircleShape))
                        Box(Modifier.padding(top = 2.dp).size(4.dp).background(if (grade.curves[i].isNotEmpty()) Mo.Pick else Color.Transparent, CircleShape))
                    }
                }
            }
            val drop = LocalEditorLabels.current.removePoint
            Box(Modifier.padding(start = 6.dp).size(38.dp).clip(CircleShape).background(if (removable) PaneFill else Color.Transparent).semantics { contentDescription = drop }.clickable(enabled = removable) { val k = picked; picked = -1; put(dots().filterIndexed { n, _ -> n != k }) }, contentAlignment = Alignment.Center) { EdIcon(Icon.Trash, 19.dp, if (removable) Mo.Text else Mo.Text.copy(alpha = .3f)) }
        }
        // rekha sire par bhi pakad me aaye: chaaron taraf thodi jagah
        Box(Modifier.fillMaxWidth().weight(1f).padding(top = 2.dp, bottom = 8.dp)) {
        DotPad(mine.map { d -> Offset(d.x.toFloat(), 1 - d.y.toFloat()) }, Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)).background(Color(0xFF1B1B20)), inset = 12.dp, reach = 26.dp, onBegin = {}, onHold = { picked = it },
            onAdd = { p ->
                val list = dots(); val k = list.indexOfFirst { d -> d.x > p.x }.let { if (it < 0) list.size else it }
                if (list.size >= Grade.MAX_DOTS || list.any { abs(it.x - p.x) < .03 }) -1
                else { put(list.toMutableList().also { l -> l.add(k, Dot(p.x.toDouble(), 1.0 - p.y)) }); picked = k; k }
            },
            onMove = { k, p ->
                val list = dots()
                if (k in list.indices) {
                    picked = k; val low = if (k == 0) 0.0 else list[k - 1].x + .02; val high = if (k == list.lastIndex) 1.0 else list[k + 1].x - .02
                    put(list.toMutableList().also { l -> l[k] = Dot(p.x.toDouble().coerceIn(low, maxOf(low, high)), 1.0 - p.y) })
                }
            },
            onRemove = { k -> val list = dots(); if (k in 1 until list.lastIndex) { put(list.filterIndexed { j, _ -> j != k }); picked = -1 } },
        ) { _ ->
            // `DotPad` kinare ki jagah khud chhod chuka hai: yahan phir ghatao to bindu chhune ki jagah se hat kar dikhta hai
            val wide = size.width; val tall = size.height
            fun on(x: Double, y: Double) = Offset(wide * x.toFloat(), tall * (1 - y.toFloat()))
            drawRect(Brush.linearGradient(listOf(Color(0xFF26262C), LINES[line].copy(alpha = .28f)), on(0.0, 0.0), on(1.0, 1.0)), on(0.0, 1.0), Size(wide, tall))
            for (i in 0..4) { val v = i / 4.0; drawLine(Color(0x22FFFFFF), on(v, 0.0), on(v, 1.0), 1f); drawLine(Color(0x22FFFFFF), on(0.0, v), on(1.0, v), 1f) }
            grade.curves.forEachIndexed { k, c -> if (k != line && c.isNotEmpty()) trace(Grade.Line(c), LINES[k].copy(alpha = .4f)) }
            trace(Grade.Line(mine), LINES[line])
            mine.forEachIndexed { k, d -> val p = on(d.x, d.y); drawCircle(LINES[line], 6.dp.toPx(), p); if (k == picked) drawCircle(Color.Black, 2.5.dp.toPx(), p); drawCircle(Color(0x88000000), 6.dp.toPx(), p, style = Stroke(1f)) }
        }
        // daayan-neeche ka kona aksar khali: ank wahin, graph ki unchai na ghate
        mine.getOrNull(picked)?.let { d -> Text("${(d.x * 255).roundToInt()}, ${(d.y * 255).roundToInt()}", Modifier.align(Alignment.BottomEnd).padding(end = 18.dp, bottom = 14.dp), color = Mo.Sub, fontSize = 11.sp) }
        }
        val d = mine.getOrNull(picked)
    }
}

/** Color wheel: gehre, beech ke aur ujle hisse, har ek ka pahiya aur ujaas. Do baar dabao = beech. */
@Composable
internal fun WheelPane(grade: Grade, onGrade: (Grade) -> Unit, names: List<String>, modifier: Modifier) {
    val now by rememberUpdatedState(grade); val change by rememberUpdatedState(onGrade)
    Row(modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        grade.wheels.forEachIndexed { k, w ->
            fun still(a: Float) = (a * 2.0 - 1).let { if (abs(it) < .04) 0.0 else it }
            fun turn(p: Offset) = change(now.withWheel(k, now.wheels[k].copy(x = still(p.x), y = still(p.y))))
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(names[k], color = Mo.Text, fontSize = 12.sp, maxLines = 1, textAlign = TextAlign.Center)
                BoxWithConstraints(Modifier.weight(1f, fill = false), contentAlignment = Alignment.Center) {
                    DotPad(listOf(Offset(.5f + w.x.toFloat() / 2, .5f + w.y.toFloat() / 2)), Modifier.size(minOf(maxWidth, maxHeight)), inset = 7.dp, onBegin = {}, onAdd = { p -> turn(p); 0 }, onMove = { _, p -> turn(p) },
                        onRemove = { change(now.withWheel(k, now.wheels[k].copy(x = 0.0, y = 0.0))) }) { _ -> pad(w) }
                }
                Rail((w.lum.toFloat() + 1) / 2, Modifier.fillMaxWidth(), .5f, listOf(Color(0xFF101014), Color(0xFF8A8A92), Color(0xFFF4F4F8)), onBegin = {}) { v -> change(now.withWheel(k, now.wheels[k].copy(lum = (v * 2.0 - 1).let { if (abs(it) < .04) 0.0 else it }))) }
                Text("${(w.lum * 100).roundToInt()}", color = Mo.Sub, fontSize = 11.sp)
            }
        }
    }
}

/** Smart: Auto adjust, Color correction, Color match. `names` = teen naam. */
@Composable
internal fun SmartPane(names: List<String>, onPick: (Int) -> Unit, modifier: Modifier) =
    Row(modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(Icon.Sparkle, Icon.Tune, Icon.Palette).forEachIndexed { i, icon ->
            Column(Modifier.weight(1f).height(84.dp).clip(RoundedCornerShape(12.dp)).background(PaneFill).clickable { onPick(i) }.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                EdIcon(icon, 24.dp, Mo.Pick)
                Text(names[i], Modifier.padding(top = 7.dp), color = Mo.Text, fontSize = 12.sp, lineHeight = 14.sp, maxLines = 2, textAlign = TextAlign.Center)
            }
        }
    }

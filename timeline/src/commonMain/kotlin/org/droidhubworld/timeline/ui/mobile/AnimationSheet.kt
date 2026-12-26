package org.droidhubworld.timeline.ui.mobile

import org.droidhubworld.timeline.ui.CloseCircle
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.EditorLabels
import org.droidhubworld.timeline.host.LocalEditorLabels
import org.droidhubworld.timeline.host.Prop
import org.droidhubworld.timeline.host.prop
import org.droidhubworld.timeline.model.ClipAnim

private const val COLUMNS = 5

/** Animation: In / Out / Combo, chalti hui tiles. ✕ = sab wapas, ✓ = rakho. */
@Composable
internal fun AnimationSheet(
    picture: ImageBitmap?, animIn: String, animOut: String, all: Boolean, onAll: (Boolean) -> Unit,
    onPick: (animIn: String, animOut: String) -> Unit, onSoon: () -> Unit, onCancel: () -> Unit, onDone: () -> Unit,
) {
    val s = LocalEditorLabels.current
    var tab by remember { mutableStateOf(if (animIn.startsWith("c_")) 2 else if (animIn.isEmpty() && animOut.isNotEmpty()) 1 else 0) }
    val seconds = rememberInfiniteTransition().animateFloat(0f, 2f, infiniteRepeatable(tween(2000, easing = LinearEasing)))
    val picked = when (tab) { 0 -> animIn.takeUnless { it.startsWith("c_") }.orEmpty(); 1 -> animOut; else -> animIn.takeIf { it.startsWith("c_") }.orEmpty() }
    fun choose(id: String) = when (tab) {
        // In / Out chuno to Combo hatta hai, Combo chuno to In / Out
        0 -> onPick(id, if (animIn.startsWith("c_")) "" else animOut)
        1 -> onPick(if (animIn.startsWith("c_")) "" else animIn, id)
        else -> onPick(id, "")
    }
    Column(Modifier.fillMaxWidth().background(Color(0xFF14181A)).padding(horizontal = 12.dp)) {
        Box(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
            RegisterDismiss(onCancel)
            CloseCircle(onCancel, Modifier.align(Alignment.CenterStart).padding(2.dp))
            Text(s.animation.replace('\n', ' '), Modifier.align(Alignment.Center), color = Color.White, fontSize = 15.sp)
            Mark(false, Modifier.align(Alignment.CenterEnd), onDone)
        }
        Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            listOf(s.tabIn, s.tabOut, s.tabCombo).forEachIndexed { i, name ->
                Column(Modifier.clickable(interactionSource = null, indication = null) { tab = i }.padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(name, color = if (tab == i) Color.White else Mo.Dim, fontSize = 13.sp, fontWeight = if (tab == i) FontWeight.Bold else FontWeight.Normal)
                    Box(Modifier.padding(top = 3.dp).size(14.dp, 2.dp).background(if (tab == i) Color.White else Color.Transparent))
                }
            }
            Spacer(Modifier.weight(1f))
            Row(Modifier.clickable(interactionSource = null, indication = null) { onAll(!all) }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Canvas(Modifier.size(16.dp)) {
                    drawCircle(Color.White, size.width / 2 - 1.dp.toPx(), style = Stroke(1.5.dp.toPx()))
                    if (all) drawCircle(Color.White, size.width / 4)
                }
                Text(s.applyAll, color = Color.White, fontSize = 12.sp, maxLines = 1)
            }
        }
        val built = listOf("") + if (tab == 2) ClipAnim.COMBO else ClipAnim.IN_OUT
        val soonCount = when (tab) { 0 -> ClipAnim.SOON_IN; 1 -> ClipAnim.SOON_OUT; else -> ClipAnim.SOON_COMBO }
        key(tab) {
            // lazy: sirf dikhne wali tiles chalti hain
            LazyVerticalGrid(GridCells.Fixed(COLUMNS), Modifier.fillMaxWidth().height(230.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 8.dp)) {
                items(built.size + soonCount) { i ->
                    val id = built.getOrNull(i)
                    val shape = RoundedCornerShape(10.dp)
                    Box(Modifier.aspectRatio(1f).then(if (id == picked) Modifier.border(2.dp, Color.White, shape) else Modifier).padding(2.dp)
                        .clip(shape).background(Color(0xFF23282C)).clickable(interactionSource = null, indication = null) { if (id == null) onSoon() else choose(id) },
                        contentAlignment = Alignment.Center) {
                        when {
                            id == null -> {
                                if (picture != null) SoonThumb(picture, i - built.size, tab, seconds)
                                Text(s.soonShort, Modifier.align(Alignment.TopEnd).padding(3.dp).clip(RoundedCornerShape(5.dp)).background(Color(0xFFC6F24E)).padding(horizontal = 4.dp),
                                    color = Color.Black, fontSize = 8.sp, lineHeight = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            id.isEmpty() -> Canvas(Modifier.size(18.dp)) {
                                drawCircle(Mo.Dim, size.width / 2 - 1.dp.toPx(), style = Stroke(2.dp.toPx()))
                                drawLine(Mo.Dim, Offset(size.width * .22f, size.height * .22f), Offset(size.width * .78f, size.height * .78f), 2.dp.toPx())
                            }
                            picture != null -> AnimThumb(picture, id, tab, seconds)
                        }
                    }
                }
            }
        }
    }
}

/** `Prop.ANIM_NAMES` ka kram: `ClipAnim.IN_OUT`, phir `COMBO` (test ginti dekhta hai). */
internal fun animationName(s: EditorLabels, id: String) = if (id.isEmpty()) s.keyNone else s.prop(Prop.ANIM_NAMES).split(',').getOrElse((ClipAnim.IN_OUT + ClipAnim.COMBO).indexOf(id)) { id }

/** Phone: wahi chalti tiles ek khisakti qataar me, timeline upar khuli; In / Out / Combo sabse neeche. */
@Composable
internal fun PhoneAnimationSheet(
    picture: ImageBitmap?, animIn: String, animOut: String, all: Boolean, onAll: (Boolean) -> Unit,
    onPick: (animIn: String, animOut: String) -> Unit, onCancel: () -> Unit, onDone: () -> Unit,
) {
    val s = LocalEditorLabels.current
    val combo = animIn.startsWith("c_")
    var tab by remember { mutableStateOf(if (combo) 2 else if (animIn.isEmpty() && animOut.isNotEmpty()) 1 else 0) }
    val seconds = rememberInfiniteTransition().animateFloat(0f, 2f, infiniteRepeatable(tween(2000, easing = LinearEasing)))
    ToolSheet(s.animation.replace('\n', ' '), onCancel, onDone, Modifier.fillMaxHeight(), toggle = s.applyAll, on = all, onToggle = onAll) {
        Box(Modifier.fillMaxWidth().weight(1f).padding(top = 8.dp)) {
            TileRow(listOf("") + if (tab == 2) ClipAnim.COMBO else ClipAnim.IN_OUT, when (tab) { 0 -> if (combo) "" else animIn; 1 -> animOut; else -> if (combo) animIn else "" }, tab, { animationName(s, it) },
                // In / Out chuno to Combo hatta hai, Combo chuno to In / Out
                onPick = { id -> when (tab) { 0 -> onPick(id, if (combo) "" else animOut); 1 -> onPick(if (combo) "" else animIn, id); else -> onPick(id, "") } }) { id ->
                if (id.isEmpty()) NoneMark() else if (picture != null) AnimThumb(picture, id, tab, seconds)
            }
        }
        PopupTabs(listOf(s.tabIn, s.tabOut, s.tabCombo), tab, { tab = it }, s.reset.takeIf { animIn.isNotEmpty() || animOut.isNotEmpty() }, { onPick("", "") })
    }
}

@Composable
internal fun AnimThumb(picture: ImageBitmap, id: String, tab: Int, seconds: State<Float>) {
    // In: aadhe loop me aata hai phir thahra; Out: thahra phir jata hai; Combo: chalta rahta hai
    Image(picture, null, Modifier.fillMaxSize().clipToBounds().graphicsLayer {
        val t = seconds.value
        val p = when (tab) {
            0 -> ClipAnim.pose(id, "", t * .5, 10.0)
            1 -> ClipAnim.pose("", id, 9.0 + t * .5, 10.0)
            else -> ClipAnim.pose(id, "", t.toDouble(), 2.0)
        }
        alpha = p.alpha; scaleX = p.scale; scaleY = p.scale; rotationZ = p.turn
        translationX = p.dx * size.width; translationY = p.dy * size.height
    }, contentScale = ContentScale.Crop)
}

@Composable
private fun Mark(cross: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier.size(36.dp).clickable(interactionSource = null, indication = null, onClick = onClick), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(14.dp)) {
            val w = size.width; val line = 2.dp.toPx()
            fun l(a: Float, b: Float, c: Float, d: Float) = drawLine(Color.White, Offset(a * w, b * w), Offset(c * w, d * w), line, StrokeCap.Round)
            if (cross) { l(.1f, .1f, .9f, .9f); l(.9f, .1f, .1f, .9f) } else { l(.05f, .55f, .38f, .85f); l(.38f, .85f, .95f, .2f) }
        }
    }
}

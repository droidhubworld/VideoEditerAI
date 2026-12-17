package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.LocalEditorLabels
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import kotlin.math.roundToInt

/** Transitions ki sheet: paanch-paanch dabbe, neeche samay (0.2 - 2 s), Cancel / Reset / Done. */
@Composable
internal fun TransitionSheet(
    clip: Clip, first: Boolean, onPick: (String) -> Unit, onSeconds: (Double) -> Unit,
    onApplyAll: () -> Unit, onSoon: () -> Unit, onCancel: () -> Unit, onReset: () -> Unit, onDone: () -> Unit, modifier: Modifier,
) {
    val s = LocalEditorLabels.current
    Column(modifier.clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)).background(Mo.Surface)) {
        Box(Modifier.align(Alignment.CenterHorizontally).padding(top = 6.dp).width(44.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Mo.Dim))
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(s.transitions, color = Mo.Text, fontSize = 17.sp)
            Spacer(Modifier.weight(1f))
            if (!first) Text(s.applyAll, Modifier.clickable(onClick = onApplyAll).padding(4.dp), color = Mo.Dim, fontSize = 13.sp)
        }
        if (first) Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { Text(s.firstClipNote, color = Mo.Dim, fontSize = 13.sp) }
        else LazyVerticalGrid(GridCells.Fixed(5), Modifier.fillMaxWidth().weight(1f).padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            itemsIndexed(Transitions.IDS) { i, id -> TransitionTile(id, s.transitionNames.getOrElse(i) { id }, clip.transition == id) { onPick(id) } }
            itemsIndexed(PLANNED) { i, name -> PlannedTile(i, name, onSoon) }
        }
        if (!first && clip.transition.isNotEmpty()) {
            Text("${clip.transitionSeconds} s", Modifier.fillMaxWidth().padding(top = 4.dp), color = Mo.Text, fontSize = 14.sp, textAlign = TextAlign.Center)
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("${Transitions.MIN_SECONDS} s", color = Mo.Text, fontSize = 12.sp)
                ThinSlider(clip.transitionSeconds.toFloat(), { onSeconds((it * 10).roundToInt() / 10.0) },
                    Transitions.MIN_SECONDS.toFloat()..Transitions.MAX_SECONDS.toFloat(), Modifier.weight(1f), color = Mo.Text)
                Text("${Transitions.MAX_SECONDS} s", color = Mo.Text, fontSize = 12.sp)
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Pill(s.cancel, Mo.Bg, Mo.Text, onCancel)
            Spacer(Modifier.weight(1f))
            Text(s.reset, Modifier.clickable(onClick = onReset).padding(horizontal = 14.dp, vertical = 9.dp), color = Mo.Text, fontSize = 14.sp)
            Spacer(Modifier.weight(1f))
            Pill(s.done, Mo.Text, Mo.Bg, onDone)
        }
    }
}

/** Abhi nahi bane (claude_work.md me bhi yahi soochi); naam effect ke apne hain, isliye anuvaad nahi. */
private val PLANNED = listOf(
    "Wipe down", "Wipe right", "Wipe corner 2", "Wipe radial 2", "Rubber wipe", "Eraser", "Venetian",
    "Slide right", "Slide down", "Slide fade", "Slide fade R", "Slide fade L", "Sliding", "Smooth",
    "Whip pan up", "Whip pan", "Whip pan left", "Tunnel zoom", "Snap cut", "Dynamic", "Dynamic 2", "Camera", "Camera 2", "After image",
    "Split vertical", "Split panel", "Grid", "Diamond", "Double", "Hip shapes", "Collage", "Cinematic", "Tear", "Cel flame",
    "Light burst", "Film burn", "Exposure", "Exposure 2", "Exposure 3", "Ambient", "Crossfade", "Crossfade 2",
    "TV glitch", "TV glitch 2", "Pixels", "Pixel sorter", "Pixel sorter 2", "OS 95",
)

/** Dhundhla dabba: dabane par "jald aayega". */
@Composable
private fun PlannedTile(index: Int, label: String, onClick: () -> Unit) {
    Column(Modifier.clickable(onClick = onClick).alpha(0.45f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        val colors = listOf(Color(0xFFFBE25A), Color(0xFFF59A4A), Color(0xFFF08C9A), Color(0xFF4A7BF7), Color(0xFF55C7A5))
        val turned = List(3) { colors[(index + it * 2) % colors.size] }
        Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(8.dp)).background(Brush.linearGradient(turned)))
        Text(label, color = Mo.Dim, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private val Incoming = Brush.linearGradient(listOf(Color(0xFF55C7A5), Color(0xFF4A7BF7), Color(0xFFB9C8F5)))
private val Outgoing = Brush.linearGradient(listOf(Color(0xFFFBE25A), Color(0xFFF59A4A), Color(0xFFF08C9A)))

/** Dabbe ki tasveer usi ganit se banti hai jo video par chalta hai (aadhe raaste ka pal). */
@Composable
private fun TransitionTile(id: String, label: String, on: Boolean, onClick: () -> Unit) {
    Column(Modifier.clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        val shape = RoundedCornerShape(10.dp)
        Box(Modifier.fillMaxWidth().aspectRatio(1f).border(if (on) 2.dp else 0.dp, if (on) Mo.Text else Color.Transparent, shape)
            .padding(if (on) 3.dp else 0.dp).clip(RoundedCornerShape(8.dp)).background(Mo.Bg), contentAlignment = Alignment.Center) {
            if (id.isEmpty()) Canvas(Modifier.size(28.dp)) {
                val w = 2.dp.toPx()
                drawCircle(Mo.Text, size.width / 2 - w, style = androidx.compose.ui.graphics.drawscope.Stroke(w))
                drawLine(Mo.Text, Offset(size.width * .22f, size.height * .22f), Offset(size.width * .78f, size.height * .78f), w)
            } else {
                // circle shuru me chhota, zoom ubharne se pehle: har ek ka pehchanne layak pal
                val pose = Transitions.pose(id, when (id) { "fade", "fadewhite" -> .3f; "zoom" -> .25f; "slide", "slideup" -> .4f; "radial" -> .35f; else -> .5f })
                Box(Modifier.fillMaxSize().background(Incoming))
                Box(Modifier.fillMaxSize().oldFrame(pose).background(Outgoing))
                if (pose.cover > 0f) Box(Modifier.fillMaxSize().background((if (pose.white) Color.White else Color.Black).copy(alpha = pose.cover)))
            }
        }
        Text(label, color = if (on) Mo.Text else Mo.Dim, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

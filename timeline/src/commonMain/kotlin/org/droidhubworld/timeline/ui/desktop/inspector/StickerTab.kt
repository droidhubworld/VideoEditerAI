package org.droidhubworld.timeline.ui.desktop.inspector

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.desktop.*
import org.droidhubworld.timeline.ui.desktop.library.*
import kotlin.math.round

/** Sticker ka Basic tab: jagah wahi `Subject` ke hisaab se, naap 100% = us kism ka aam naap. */
@Composable
internal fun ColumnScope.StickerTab(it: Subject, picture: ImageBitmap?, edits: Edits, run: DeskCommands) {
    val s = LocalEditorLabels.current
    val n = s.deskItems.split(',')
    val usual = Stickers.all.firstOrNull { k -> k.source == it.source }?.kind?.width ?: .35
    val mark = KeyMark(it.onKey, it.inside) { edits.once(it.toggleKey()) }
    Shade(it.off) {
        Box(Modifier.align(Alignment.CenterHorizontally).size(110.dp, 72.dp).clip(BOX).background(Ed.Field).border(1.dp, EDGE, BOX).padding(8.dp), contentAlignment = Alignment.Center) {
            if (picture != null) StickerImage(picture, 12, Modifier.fillMaxSize())
        }
        Rule()
        if (it.moving && !it.inside) Note(s.prop(Prop.KEY_AWAY))
        SlideRow(n[21], it.scale / usual * 100, 0.0..200.0, edits, "%", rest = 100.0, key = mark, enabled = it.ready, box = 0.0..it.scales.endInclusive / usual * 100) { v -> it.scale(v / 100 * usual) }
        SlideRow(s.opacity.replace('\n', ' '), it.opacity * 100, 0.0..100.0, edits, "%", rest = 100.0, key = mark, enabled = it.ready) { v -> it.opacity(v / 100) }
        Row(Modifier.fillMaxWidth().heightIn(min = 26.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Name(s.prop(Prop.POSITION)) { edits.once(it.move(0.0, 0.0)) }
            Row(Modifier.weight(0.66f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Spot("X", it.x, it.pixels.first, it.ready, edits) { v -> it.move(v, null) }
                Spacer(Modifier.weight(0.05f))
                Spot("Y", it.y, it.pixels.second, it.ready, edits) { v -> it.move(null, v) }
            }
            KeyButton(mark)
        }
        SlideRow(n[24], it.turn, -180.0..180.0, edits, "°", 1, rest = 0.0, key = mark, enabled = it.ready, box = -3600.0..3600.0) { v -> it.turn(v) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Name(s.prop(Prop.FLIP))
            Row(Modifier.weight(0.66f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Glyph(s.prop(Prop.FLIP_X), it.place.flipX, onClick = { edits.once(it.flip(true)) }) { c -> arrows(c, true) }
                Glyph(s.prop(Prop.FLIP_Y), it.place.flipY, onClick = { edits.once(it.flip(false)) }) { c -> arrows(c, false) }
            }
        }
        SoonRow(s.prop(Prop.BLEND), run.soon, s.prop(Prop.NORMAL))
        SoonRow(s.prop(Prop.ANCHOR), run.soon)
    }
}

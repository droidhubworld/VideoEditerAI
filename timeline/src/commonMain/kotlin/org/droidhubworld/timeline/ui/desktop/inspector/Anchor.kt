package org.droidhubworld.timeline.ui.desktop.inspector

import androidx.compose.ui.draw.clip
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.ui.*
import kotlin.math.*

/** Naap / ghumav badalte waqt tasveer ka kaun sa bindu apni jagah rahe: -1..1 (0,0 = beech). Sirf Inspector ka haal, project me nahi likha jata. */
internal object Anchor { var x by mutableStateOf(0); var y by mutableStateOf(0) }

/**
 * Kendra ki nayi jagah taaki anchor na hile. `w`,`h` = anchor wali aadhi chaudai/unchai (frame ke pixel) 1x par; `s`/`turn` pehle aur baad ka naap, ghumav (degree).
 * Wapas: kendra kitna khiske (pixel).
 */
internal fun anchorShift(w: Double, h: Double, s0: Double, turn0: Double, s1: Double, turn1: Double): Pair<Double, Double> {
    fun at(s: Double, turn: Double): Pair<Double, Double> { val a = turn * PI / 180; return s * (w * cos(a) - h * sin(a)) to s * (w * sin(a) + h * cos(a)) }
    val (x0, y0) = at(s0, turn0); val (x1, y1) = at(s1, turn1)
    return x0 - x1 to y0 - y1
}

/** 3x3 bindu: jo chuna wahi sthir rahega. */
@Composable
internal fun AnchorRow() {
    val s = LocalEditorLabels.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Name(s.prop(Prop.ANCHOR)) { Anchor.x = 0; Anchor.y = 0 }
        Box(Modifier.weight(0.66f)) {
            Column(Modifier.clip(BOX).background(Ed.Field).padding(3.dp)) {
                for (y in -1..1) Row { for (x in -1..1) {
                    val on = Anchor.x == x && Anchor.y == y
                    Box(Modifier.size(20.dp, 16.dp).clickable { Anchor.x = x; Anchor.y = y }, contentAlignment = Alignment.Center) {
                        Box(Modifier.size(if (on) 9.dp else 5.dp).background(if (on) Ed.Accent else Ed.Dim))
                    }
                } }
            }
        }
    }
}

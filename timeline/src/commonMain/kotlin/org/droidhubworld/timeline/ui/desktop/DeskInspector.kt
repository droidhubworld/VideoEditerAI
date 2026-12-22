package org.droidhubworld.timeline.ui.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.model.CanvasBack
import org.droidhubworld.timeline.ui.*

internal class DeskTab(val label: String, val on: Boolean, val onClick: () -> Unit)

/** Sar (band karne ka nishan, naam, reset), tabs, neeche andar ka hissa. */
@Composable
internal fun DeskInspector(title: String, onClose: (() -> Unit)?, onReset: (() -> Unit)?, tabs: List<DeskTab>, end: (@Composable () -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().heightIn(min = 40.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (onClose != null) Text("✕", Modifier.clip(RoundedCornerShape(6.dp)).clickable(onClick = onClose).padding(horizontal = 6.dp, vertical = 3.dp), color = Ed.Text, fontSize = 13.sp)
            Text(title, Modifier.weight(1f).padding(start = 4.dp), color = Ed.Text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (onReset != null) IconBtn(Icon.Undo, onReset, size = 16.dp, tint = Ed.Dim)
            end?.invoke()
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Ed.Line))
        if (tabs.isNotEmpty()) {
            Row(Modifier.fillMaxWidth()) {
                tabs.forEach { tab ->
                    Column(Modifier.weight(1f).clickable(onClick = tab.onClick).padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(tab.label, color = if (tab.on) Ed.Accent else Ed.Dim, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Box(Modifier.padding(top = 6.dp).width(48.dp).height(2.dp).background(if (tab.on) Ed.Accent else Color.Transparent))
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Ed.Line))
        }
        content()
    }
}

/** Scroll hone wala andar ka hissa. */
@Composable
internal fun ColumnScope.DeskBody(content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)

@Composable
internal fun DeskHeading(text: String) = Text(text, color = Ed.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)

/** "Koi clip chuni nahi" wala card. */
@Composable
internal fun DeskEmptyCard(title: String, note: String) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Ed.Field).border(1.dp, Ed.Line, RoundedCornerShape(10.dp)).padding(horizontal = 14.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        EdIcon(Icon.Titles, 24.dp, Ed.Dim)
        Text(title, color = Ed.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        Text(note, color = Ed.Dim, fontSize = 12.sp, textAlign = TextAlign.Center)
    }
}

@Composable
internal fun DeskRow(label: String, value: String, onClick: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.width(130.dp), color = Ed.Dim, fontSize = 12.sp, maxLines = 1)
        if (onClick != null) Chip("$value  ▾", border = true, onClick = onClick)
        else Text(value, color = Ed.Text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** `onBegin` ungli / mouse lagte hi: poora khinchna ek hi Undo bane. */
@Composable
internal fun DeskSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, shown: String, onBegin: () -> Unit, onChange: (Float) -> Unit) {
    val begin by rememberUpdatedState(onBegin)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, Modifier.width(78.dp), color = Ed.Dim, fontSize = 12.sp, maxLines = 1)
        ThinSlider(value, onChange, range, Modifier.weight(1f).pointerInput(Unit) {
            awaitPointerEventScope { while (true) if (awaitPointerEvent(PointerEventPass.Initial).type == PointerEventType.Press) begin() }
        }, color = Ed.Text)
        Text(shown, Modifier.width(46.dp), color = Ed.Text, fontSize = 12.sp, maxLines = 1)
    }
}


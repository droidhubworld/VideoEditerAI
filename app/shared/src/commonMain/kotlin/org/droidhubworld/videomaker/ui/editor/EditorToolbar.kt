package org.droidhubworld.videomaker.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

internal class ToolAction(val icon: Icon, val enabled: Boolean = false, val onClick: () -> Unit = {})

/** Timeline ke upar ki patti: baayen kaam, daayen render / zoom. Jo bana nahi wo dhundhla. */
@Composable
internal fun EditorToolbar(left: List<ToolAction>, render: ToolAction, onFit: () -> Unit, zoom: Float, onZoom: (Float) -> Unit) {
    Row(Modifier.fillMaxWidth().background(Ed.Bg).padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            left.forEach { IconBtn(it.icon, it.onClick, it.enabled) }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            IconBtn(render.icon, render.onClick, render.enabled)
            listOf(Icon.Marker, Icon.Mic, Icon.Mixer).forEach { IconBtn(it, enabled = false) }
            IconBtn(Icon.Fit, onFit)
            IconBtn(Icon.Minus, { onZoom((zoom - 15f).coerceAtLeast(20f)) })
            ThinSlider(zoom, onZoom, 20f..200f, Modifier.width(120.dp))
            IconBtn(Icon.Plus, { onZoom((zoom + 15f).coerceAtMost(200f)) })
        }
    }
}

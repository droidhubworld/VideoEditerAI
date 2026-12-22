package org.droidhubworld.timeline.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Har popup / sheet ke baayen kone ka ek jaisa gol ✕ (gehre aur halke dono par dikhta hai). Popup band karne ka yahi ek button. */
@Composable
fun CloseCircle(onClose: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Box(modifier.size(32.dp).alpha(if (enabled) 1f else .4f).clip(CircleShape).background(Color(0xFF5C5C68)).clickable(enabled = enabled, onClick = onClose)
        .semantics { contentDescription = "Close" }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(12.dp)) {
            drawLine(Color.White, Offset.Zero, Offset(size.width, size.height), 2.dp.toPx(), StrokeCap.Round)
            drawLine(Color.White, Offset(size.width, 0f), Offset(0f, size.height), 2.dp.toPx(), StrokeCap.Round)
        }
    }
}

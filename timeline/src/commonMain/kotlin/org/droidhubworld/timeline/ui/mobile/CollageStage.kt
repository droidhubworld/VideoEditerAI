package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.model.*

/** Preview ke upar chuna hua grid: khali block par ＋, bhare block par sirf kinara; kisi ko bhi dabao to chooser. `outer` = export ka aakar. */
@Composable
internal fun BoxScope.CollageStage(desk: ProDesk, format: String, outer: Float, onBlock: (Int) -> Unit) {
    val cells = desk.cells; if (cells.isEmpty()) return
    val none = cells.indices.none { desk.pieces.getOrNull(it) != null }
    Box(Modifier.matchParentSize(), contentAlignment = Alignment.Center) { Box(Modifier.aspectRatio(outer), contentAlignment = Alignment.Center) {
        BoxWithConstraints(Modifier.aspectRatio(if (format == "16:9") 16f / 9 else 9f / 16).background(if (none) Color.Black else Color.Transparent)) {
            Collage.boxes(format, cells, desk.shape, desk.gap).forEachIndexed { k, r ->
                val full = desk.pieces.getOrNull(k) != null; val shape = RoundedCornerShape(4.dp)
                Box(Modifier.offset(maxWidth * r.x.toFloat(), maxHeight * r.y.toFloat()).size(maxWidth * r.w.toFloat(), maxHeight * r.h.toFloat()).clip(shape)
                    .background(if (full) Color.Transparent else Color(0xFF2A2D33)).border(1.dp, if (full) Color(0x55FFFFFF) else Color(0xFF6B7278), shape).clickable { onBlock(k) }, contentAlignment = Alignment.Center) {
                    if (!full) Box(Modifier.size(30.dp).background(Mo.Pick, CircleShape), contentAlignment = Alignment.Center) { Text("＋", color = Color.Black, fontSize = 18.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }
    } }
}

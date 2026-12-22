package org.droidhubworld.timeline.ui.desktop.inspector

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import org.droidhubworld.timeline.model.Framing
import org.droidhubworld.timeline.model.Key
import org.droidhubworld.timeline.model.Keys
import org.droidhubworld.timeline.ui.Ed

/** Preview ke upar: keyframes ke beech tasveer ka beech kis raste chalta hai (cyan tooti rekha), har keyframe par ◆. `spot` = us keyframe par tasveer kahan. */
@Composable
internal fun MotionPath(keys: String, duration: Double, ratio: Float, spot: (Float, Float, Key) -> Framing.Spot, modifier: Modifier = Modifier, ink: Color = Ed.Head) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.aspectRatio(ratio).clipToBounds()) {
            val list = Keys.parse(keys)
            fun at(k: Key) = spot(size.width, size.height, k).let { Offset(it.cx, it.cy) }
            val path = Path()
            for (i in 0..80) { val p = at(Keys.value(list, duration * i / 80)); if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y) }
            drawPath(path, ink, style = Stroke(1.8.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))))
            list.forEach { diamond(at(it), 6.dp.toPx(), true, Ed.Accent) }
        }
    }
}

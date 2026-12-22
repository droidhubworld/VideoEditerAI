package org.droidhubworld.timeline.ui.desktop

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.droidhubworld.timeline.host.TimelineHost
import org.droidhubworld.timeline.ui.WaveCache
import kotlin.math.floor
import kotlin.math.sqrt

private const val GAP = 3f   // do lakeeron ke beech (dp)
private val LINE = Color(0xFF8D93A8)

/**
 * Awaaz ki lehar. `skip` = baayen se kitna dp chhoda, `wide` = dikhne wali chaudai (dono dp), `source` = patti ka second -> file ka second.
 * Host lehar na de to pehle jaisi sajawati lakeerein.
 */
@Composable
internal fun Waveform(host: TimelineHost, path: String?, skip: Float, wide: Float, pps: Float, seconds: Double, loud: Float, source: (Double) -> Double) {
    fun at(dp: Float) = source((dp / pps).toDouble().coerceIn(0.0, seconds))
    if (path != null) {
        val first = (at(skip) / 60).toInt()
        val last = (at(skip + wide) / 60).toInt()
        LaunchedEffect(path, first, last) { WaveCache.load(host, path, first * 60.0, last * 60.0) }
    }
    val plain = path == null || WaveCache.missing(path)
    Canvas(Modifier.fillMaxSize()) {
        val read = if (plain) null else WaveCache.reader(path!!)
        var k = floor(skip / GAP).toInt()
        while (true) {
            val x = (2f + k * GAP - skip).dp.toPx()
            if (x >= size.width) break
            val tall = if (read == null) (2 + (k * 7 + k * k * 3) % 8).dp.toPx()
                else (sqrt(read(at(k * GAP), at((k + 1) * GAP)) * loud.coerceIn(0f, 1f)) * size.height * 0.82f).coerceAtLeast(1.dp.toPx())
            if (x >= 0) drawLine(LINE, Offset(x, size.height / 2 - tall / 2), Offset(x, size.height / 2 + tall / 2), 1.5.dp.toPx())
            k++
        }
    }
}

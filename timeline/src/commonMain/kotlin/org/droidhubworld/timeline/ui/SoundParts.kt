package org.droidhubworld.timeline.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import kotlin.math.log10

/** Patti ke upar volume ke bindu aur unke beech ki rekha (upar = tez). Bindu na ho to kuch nahi. */
@Composable
internal fun BoxScope.VolumeLine(sound: String, dpPerSec: Float, seconds: Double, cut: Float = 0f, color: Color = Color.White) {
    val tune = remember(sound) { SoundTune.parse(sound) }
    if (tune.points.isEmpty()) return
    Canvas(Modifier.matchParentSize()) {
        val pad = 4.dp.toPx()
        fun at(t: Double, v: Double) = Offset(((t * dpPerSec).toFloat() - cut).dp.toPx(), size.height - pad - (v / Loudness.MAX).toFloat() * (size.height - 2 * pad))
        val inside = tune.points.filter { it.first in 0.0..seconds }
        val line = listOf(at(0.0, tune.level(0.0))) + inside.map { at(it.first, it.second) } + at(seconds, tune.level(seconds))
        line.zipWithNext().forEach { (a, b) -> drawLine(Color.Black.copy(alpha = .5f), a, b, 3.dp.toPx()); drawLine(color, a, b, 1.5.dp.toPx()) }
        inside.forEach { p -> at(p.first, p.second).let { drawCircle(Color.Black.copy(alpha = .5f), 4.5.dp.toPx(), it); drawCircle(color, 3.dp.toPx(), it) } }
    }
}

private const val FLOOR = -48.0
private fun Double.height() = if (this <= 0.0) 0f else ((20 * log10(this) - FLOOR) / -FLOOR).toFloat().coerceIn(0f, 1f)

/**
 * Playhead par har patti kitni tez (baayan aur daayan): file ki asli lehar × volume, fade, bindu aur balance.
 * Aakhri rekha = sab milakar; laal = bahut tez.
 */
@Composable
internal fun SoundMeters(host: TimelineHost, timeline: Timeline, time: Double, names: List<String>, all: String, ink: Color, dim: Color) {
    val rows = Mix.Track.entries.filter { Mix.used(timeline, it) }.map { track -> names[track.ordinal] to Mix.playing(timeline, track, time).mapNotNull { p -> host.resolve(timeline, p.source)?.let { it to p } } }
    val files = rows.flatMap { (_, l) -> l.map { it.first to (it.second.at / 60).toInt() } }.distinct()
    LaunchedEffect(files) { files.forEach { (path, minute) -> WaveCache.load(host, path, minute * 60.0, minute * 60.0 + 1) } }
    val levels = rows.map { (name, l) ->
        var left = 0.0; var right = 0.0
        l.forEach { (path, p) -> val v = WaveCache.reader(path)(p.at - .02, p.at + .06).toDouble(); left += v * p.left; right += v * p.right }
        Triple(name, left, right)
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        (levels + Triple(all, levels.sumOf { it.second }, levels.sumOf { it.third })).forEach { (name, left, right) ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(name, Modifier.width(92.dp), color = if (name == all) ink else dim, fontSize = 11.sp, maxLines = 1)
                Canvas(Modifier.weight(1f).height(13.dp)) {
                    val h = 5.dp.toPx()
                    listOf(left, right).forEachIndexed { k, v ->
                        val y = k * (h + 3.dp.toPx())
                        drawRoundRect(dim.copy(alpha = .2f), Offset(0f, y), Size(size.width, h), CornerRadius(h / 2))
                        val full = v.height()
                        // hara -12 dB tak, peela -3 tak, phir laal
                        listOf(0f to Color(0xFF32D74B), .75f to Color(0xFFFFD60A), .9375f to Color(0xFFFF453A)).forEachIndexed { i, (from, color) ->
                            val to = minOf(full, listOf(.75f, .9375f, 1f)[i])
                            if (to > from) drawRect(color, Offset(size.width * from, y), Size(size.width * (to - from), h))
                        }
                    }
                }
            }
        }
    }
}

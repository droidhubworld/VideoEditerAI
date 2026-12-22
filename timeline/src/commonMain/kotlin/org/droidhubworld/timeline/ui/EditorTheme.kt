package org.droidhubworld.timeline.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.ui.desktop.DeskLayout

/** Editor ke gehre rang (sirf is screen ke). */
internal object Ed {
    val Bg = Color(0xFF1C1C22); val Deep = Color(0xFF0F0F12); val Line = Color(0xFF2A2A33); val Field = Color(0xFF14141A)
    val Text = Color(0xFFE4E4EA); val Dim = Color(0xFF8E8E99); val Accent = Color(0xFFFFD60A); val Head = Color(0xFF00E5FF)
    val Clip = Color(0xFF22486A); val Wave = Color(0xFF1C3D5C)
}

internal enum class Icon { Folder, Music, Titles, Transition, Effects, Elements, Split, Undo, Redo, Trash, Cut, Crop, Speed, Color, Screen, Sliders,
    Prev, Next, Play, Pause, Stop, Camera, Volume, Full, Monitor, Render, Marker, Mic, Mixer, Fit, Minus, Plus, Lock, Eye, AddTrack, Link, NewFolder, Search, Back, Copy, Save, Home, Upload, More, Down, Filters, Bowtie, Sticker, Captions, Opacity, Keyframe,
    Scissors, Sparkle, Tune, NoBackground, Join, Speaker, Mute, Cleanup, VoiceFx, Extract, Gauge, Reverse, Rotate, Replace, Rearrange, Motion, EyeOff, Grip, Letter, Note, Pip, Backdrop, Mask, Curve, KeyframeOff, Chained,
    Arrow, Loop, Gear, Keyboard, User, Film, Unlock, Magnet, Wave, Flag, Sort, Download, Clapper, Palette, Shuffle, Bulb, Pin, Pencil, Pattern, Picture }

/** Apne line-icons (Canvas); koi icon library nahi. 24x24 ke khaane me bane hain. */
@Composable
internal fun EdIcon(icon: Icon, size: Dp = 20.dp, tint: Color = Ed.Text) = Canvas(Modifier.size(size)) { glyph(icon, tint) }

private fun DrawScope.glyph(i: Icon, c: Color) {
    val u = size.width / 24f
    val w = Stroke(1.7f * u, cap = StrokeCap.Round)
    fun p(x: Float, y: Float) = Offset(x * u, y * u)
    fun l(x1: Float, y1: Float, x2: Float, y2: Float) = drawLine(c, p(x1, y1), p(x2, y2), w.width, StrokeCap.Round)
    fun box(x: Float, y: Float, bw: Float, bh: Float) = drawRoundRect(c, p(x, y), Size(bw * u, bh * u), CornerRadius(1.5f * u), style = w)
    fun dot(x: Float, y: Float, r: Float, fill: Boolean = false) = if (fill) drawCircle(c, r * u, p(x, y)) else drawCircle(c, r * u, p(x, y), style = w)
    fun path(vararg xy: Float, close: Boolean = false, fill: Boolean = false) {
        val path = Path().apply { moveTo(xy[0] * u, xy[1] * u); var k = 2; while (k < xy.size) { lineTo(xy[k] * u, xy[k + 1] * u); k += 2 }; if (close) close() }
        if (fill) drawPath(path, c) else drawPath(path, c, style = w)
    }
    when (i) {
        Icon.Pattern -> { box(3f, 3f, 18f, 18f); for (x in 0..2) for (y in 0..2) if ((x + y) % 2 == 0) drawRect(c, p(5f + x * 5f, 5f + y * 5f), Size(4f * u, 4f * u)) }
        Icon.Picture -> { box(3f, 4f, 18f, 16f); dot(8.5f, 9f, 1.6f); path(3.5f, 17f, 9f, 12.5f, 13f, 16f, 16.5f, 12.5f, 20.5f, 16f) }
        Icon.Film -> { box(3f, 4f, 18f, 16f); l(7.5f, 4f, 7.5f, 20f); l(16.5f, 4f, 16.5f, 20f); l(7.5f, 12f, 16.5f, 12f); for (y in listOf(9.3f, 14.7f)) { l(3f, y, 7.5f, y); l(16.5f, y, 21f, y) } }
        Icon.Unlock -> { box(5f, 11f, 14f, 10f); drawArc(c, 180f, 170f, false, p(8f, 3f), Size(8f * u, 10f * u), style = w); l(8f, 8f, 8f, 11f) }
        Icon.Magnet -> { path(5f, 20f, 5f, 11f); path(9f, 20f, 9f, 11f); path(15f, 20f, 15f, 11f); path(19f, 20f, 19f, 11f); drawArc(c, 180f, 180f, false, p(5f, 4f), Size(14f * u, 14f * u), style = w); drawArc(c, 180f, 180f, false, p(9f, 8f), Size(6f * u, 6f * u), style = w); l(5f, 20f, 9f, 20f); l(15f, 20f, 19f, 20f); l(5f, 16f, 9f, 16f); l(15f, 16f, 19f, 16f) }
        Icon.Wave -> { l(3f, 11f, 3f, 13f); l(6f, 8f, 6f, 16f); l(9f, 10f, 9f, 14f); l(12f, 4f, 12f, 20f); l(15f, 9f, 15f, 15f); l(18f, 7f, 18f, 17f); l(21f, 11f, 21f, 13f) }
        Icon.Flag -> { l(5f, 3f, 5f, 21f); path(5f, 4f, 19f, 4f, 15.5f, 9f, 19f, 14f, 5f, 14f) }
        Icon.Sort -> { l(4f, 6f, 20f, 6f); l(4f, 12f, 13f, 12f); l(4f, 18f, 10f, 18f); l(18f, 11f, 18f, 20f); path(15f, 17f, 18f, 20f, 21f, 17f) }
        Icon.Download -> { l(12f, 4f, 12f, 15f); path(7f, 10f, 12f, 15f, 17f, 10f); path(4f, 16f, 4f, 20f, 20f, 20f, 20f, 16f) }
        Icon.Pin -> { l(9f, 3.5f, 15f, 3.5f); l(10f, 3.5f, 10f, 10f); l(14f, 3.5f, 14f, 10f); l(10f, 10f, 7f, 14f); l(14f, 10f, 17f, 14f); l(7f, 14f, 17f, 14f); l(12f, 14f, 12f, 20.5f) }
        Icon.Pencil -> { l(5f, 19f, 6f, 15f); l(6f, 15f, 16f, 5f); l(16f, 5f, 19f, 8f); l(19f, 8f, 9f, 18f); l(9f, 18f, 5f, 19f); l(13.5f, 7.5f, 16.5f, 10.5f) }
        Icon.Bulb -> { drawCircle(c, 5.5f * u, p(12f, 9f), style = w); l(10f, 14f, 10f, 17f); l(14f, 14f, 14f, 17f); l(10f, 17f, 14f, 17f); l(11f, 20.5f, 13f, 20.5f); l(3f, 9f, 4f, 9f); l(20f, 9f, 21f, 9f); l(5.5f, 2.8f, 6.2f, 3.5f); l(18.5f, 2.8f, 17.8f, 3.5f) }
        Icon.Clapper -> { box(3f, 10f, 18f, 11f); path(3f, 10f, 3f, 5.5f, 20f, 2.5f, 21f, 6.5f, close = true); l(8f, 4.7f, 10.5f, 8.6f); l(13.5f, 3.7f, 16f, 7.6f); path(10.5f, 13f, 15f, 15.5f, 10.5f, 18f, close = true, fill = true) }
        Icon.Palette -> { drawArc(c, 60f, 300f, false, p(3f, 3f), Size(18f * u, 18f * u), style = w); path(16.5f, 19.8f, 14.5f, 16.5f, 17f, 14f, 21f, 12f); dot(8f, 9f, 1.2f, true); dot(13f, 7f, 1.2f, true); dot(7f, 14f, 1.2f, true) }
        Icon.Shuffle -> { path(3f, 7f, 7f, 7f, 16f, 17f, 21f, 17f); path(3f, 17f, 7f, 17f, 16f, 7f, 21f, 7f); path(18f, 4f, 21f, 7f, 18f, 10f); path(18f, 14f, 21f, 17f, 18f, 20f) }
        Icon.Letter -> { path(5f, 20f, 12f, 4f, 19f, 20f); l(8f, 14f, 16f, 14f) }
        Icon.Note -> { dot(9f, 17.5f, 3f); path(12f, 17.5f, 12f, 4f, 18f, 7f) }
        Icon.Pip -> { box(3f, 5f, 18f, 14f); drawRect(c, p(12f, 12f), Size(6.5f * u, 4.5f * u)) }
        Icon.Backdrop -> { path(3f, 9f, 3f, 3f, 9f, 3f); path(15f, 21f, 21f, 21f, 21f, 15f); box(7f, 7f, 10f, 10f); dot(10f, 10f, 1f, true); path(8f, 17f, 12f, 13f, 17f, 16f) }
        Icon.Folder -> path(3f, 19f, 3f, 5f, 9f, 5f, 11f, 8f, 21f, 8f, 21f, 19f, close = true)
        Icon.NewFolder -> { path(3f, 19f, 3f, 5f, 9f, 5f, 11f, 8f, 21f, 8f, 21f, 19f, close = true); l(9f, 13.5f, 15f, 13.5f); l(12f, 10.5f, 12f, 16.5f) }
        Icon.Music -> { dot(7f, 18f, 2.6f); dot(17f, 16f, 2.6f); path(9.6f, 18f, 9.6f, 6f, 19.6f, 4f, 19.6f, 16f) }
        Icon.Titles -> { l(4f, 5f, 17f, 5f); l(10.5f, 5f, 10.5f, 20f); l(20f, 4f, 20f, 20f) }
        Icon.Transition -> { path(5f, 18f, 17f, 6f); path(10f, 6f, 17f, 6f, 17f, 13f); l(4f, 11f, 9f, 16f) }
        Icon.Effects -> path(12f, 3f, 14.5f, 9f, 21f, 9.5f, 16f, 13.5f, 18f, 20f, 12f, 16.5f, 6f, 20f, 8f, 13.5f, 3f, 9.5f, 9.5f, 9f, close = true)
        Icon.Elements -> { box(3f, 5f, 18f, 14f); dot(8f, 10f, 1.5f); path(5f, 17f, 11f, 12f, 14f, 15f, 16f, 13f, 19f, 17f) }
        Icon.Split -> { box(3f, 4f, 18f, 16f); l(3f, 10f, 21f, 10f); l(12f, 10f, 12f, 20f) }
        Icon.Undo -> { path(9f, 6f, 4f, 11f, 9f, 16f); path(4f, 11f, 15f, 11f, 19f, 13f, 20f, 18f) }
        Icon.Redo -> { path(15f, 6f, 20f, 11f, 15f, 16f); path(20f, 11f, 9f, 11f, 5f, 13f, 4f, 18f) }
        Icon.Trash -> { l(4f, 7f, 20f, 7f); path(6f, 7f, 7f, 20f, 17f, 20f, 18f, 7f); path(9f, 7f, 9f, 4f, 15f, 4f, 15f, 7f); l(10f, 11f, 10f, 16f); l(14f, 11f, 14f, 16f) }
        Icon.Cut -> { dot(6f, 18f, 2.6f); dot(18f, 18f, 2.6f); l(8f, 16f, 18f, 4f); l(16f, 16f, 6f, 4f) }
        Icon.Crop -> { path(7f, 2f, 7f, 17f, 22f, 17f); path(2f, 7f, 17f, 7f, 17f, 22f) }
        Icon.Speed -> { drawArc(c, 160f, 220f, false, p(3f, 4f), Size(18f * u, 18f * u), style = w); l(12f, 13f, 16f, 9f) }
        Icon.Color -> { dot(12f, 12f, 9f); dot(9f, 9f, 1.2f, true); dot(15f, 9f, 1.2f, true); dot(8f, 14f, 1.2f, true); l(13f, 16f, 19f, 10f) }
        Icon.Screen -> { box(3f, 4f, 18f, 13f); dot(12f, 9f, 2f); path(8f, 17f, 9f, 13f, 15f, 13f, 16f, 17f); l(9f, 21f, 15f, 21f) }
        Icon.Sliders -> { l(4f, 6f, 20f, 6f); l(4f, 12f, 20f, 12f); l(4f, 18f, 20f, 18f); dot(9f, 6f, 2f, true); dot(15f, 12f, 2f, true); dot(8f, 18f, 2f, true) }
        Icon.Prev -> { path(17f, 5f, 8f, 12f, 17f, 19f, close = true, fill = true); l(6f, 5f, 6f, 19f) }
        Icon.Next -> { path(9f, 5f, 18f, 12f, 9f, 19f, close = true, fill = true); l(6f, 5f, 6f, 19f) }
        Icon.Play -> path(7f, 4f, 20f, 12f, 7f, 20f, close = true, fill = true)
        Icon.Pause -> { drawRect(c, p(6f, 5f), Size(4f * u, 14f * u)); drawRect(c, p(14f, 5f), Size(4f * u, 14f * u)) }
        Icon.Stop -> drawRect(c, p(5f, 5f), Size(14f * u, 14f * u))
        Icon.Camera -> { box(3f, 7f, 18f, 13f); path(8f, 7f, 10f, 4f, 14f, 4f, 16f, 7f); dot(12f, 13.5f, 3.5f) }
        Icon.Volume -> { path(4f, 9f, 8f, 9f, 13f, 5f, 13f, 19f, 8f, 15f, 4f, 15f, close = true, fill = true); drawArc(c, -50f, 100f, false, p(9f, 6f), Size(12f * u, 12f * u), style = w) }
        Icon.Full -> { path(4f, 9f, 4f, 4f, 9f, 4f); path(15f, 4f, 20f, 4f, 20f, 9f); path(20f, 15f, 20f, 20f, 15f, 20f); path(9f, 20f, 4f, 20f, 4f, 15f) }
        Icon.Monitor -> { box(3f, 4f, 18f, 13f); l(8f, 21f, 16f, 21f); dot(17f, 15f, 3f) }
        Icon.Render -> { drawArc(c, 0f, 300f, false, p(3f, 3f), Size(18f * u, 18f * u), style = w); path(10f, 8f, 16f, 12f, 10f, 16f, close = true, fill = true) }
        Icon.Marker -> path(6f, 4f, 18f, 4f, 18f, 15f, 12f, 21f, 6f, 15f, close = true)
        Icon.Mic -> { box(9f, 3f, 6f, 11f); drawArc(c, 0f, 180f, false, p(5f, 6f), Size(14f * u, 12f * u), style = w); l(12f, 18f, 12f, 21f) }
        Icon.Mixer -> { l(4f, 6f, 13f, 6f); l(4f, 11f, 13f, 11f); l(4f, 16f, 10f, 16f); dot(15f, 17f, 2.4f); path(17.4f, 17f, 17.4f, 6f, 21f, 8f) }
        Icon.Fit -> { box(3f, 5f, 18f, 14f); l(7f, 12f, 17f, 12f); path(10f, 9f, 7f, 12f, 10f, 15f); path(14f, 9f, 17f, 12f, 14f, 15f) }
        Icon.Minus -> { dot(12f, 12f, 9f); l(8f, 12f, 16f, 12f) }
        Icon.Plus -> { dot(12f, 12f, 9f); l(8f, 12f, 16f, 12f); l(12f, 8f, 12f, 16f) }
        Icon.Lock -> { box(5f, 11f, 14f, 10f); drawArc(c, 180f, 180f, false, p(8f, 4f), Size(8f * u, 10f * u), style = w); l(8f, 9f, 8f, 11f) }
        Icon.Eye -> { path(2f, 12f, 7f, 7f, 12f, 6f, 17f, 7f, 22f, 12f, 17f, 17f, 12f, 18f, 7f, 17f, close = true); dot(12f, 12f, 3f) }
        Icon.AddTrack -> { box(3f, 7f, 14f, 13f); path(7f, 7f, 7f, 4f, 21f, 4f, 21f, 16f, 17f, 16f); l(7f, 13.5f, 13f, 13.5f); l(10f, 10.5f, 10f, 16.5f) }
        Icon.Link -> { path(9f, 7f, 6f, 8f, 4f, 12f, 6f, 16f, 10f, 16f); path(15f, 7f, 18f, 8f, 20f, 12f, 18f, 16f, 14f, 16f); l(4f, 4f, 20f, 20f) }
        Icon.Chained -> { path(9f, 7f, 6f, 8f, 4f, 12f, 6f, 16f, 10f, 16f); path(15f, 7f, 18f, 8f, 20f, 12f, 18f, 16f, 14f, 16f); l(9f, 12f, 15f, 12f) }
        Icon.Search -> { dot(10f, 10f, 6f); l(15f, 15f, 20f, 20f) }
        Icon.Back -> path(15f, 5f, 8f, 12f, 15f, 19f)
        Icon.Home -> { path(3f, 11f, 12f, 3.5f, 21f, 11f); path(5.5f, 9.5f, 5.5f, 20f, 18.5f, 20f, 18.5f, 9.5f); path(10f, 20f, 10f, 14f, 14f, 14f, 14f, 20f) }
        Icon.Upload -> { l(12f, 16f, 12f, 4f); path(7f, 9f, 12f, 4f, 17f, 9f); l(5f, 20f, 19f, 20f) }
        Icon.More -> { dot(12f, 5f, 1.8f, true); dot(12f, 12f, 1.8f, true); dot(12f, 19f, 1.8f, true) }
        Icon.Down -> path(6f, 9f, 12f, 15f, 18f, 9f)
        Icon.Sticker -> { path(4f, 4f, 20f, 4f, 20f, 13f, 13f, 20f, 4f, 20f, close = true); path(13f, 20f, 13f, 13f, 20f, 13f); dot(9f, 9f, 1f, true); dot(14f, 9f, 1f, true) }
        Icon.Captions -> { box(3f, 5f, 18f, 14f); l(7f, 12f, 11f, 12f); l(14f, 12f, 17f, 12f); l(7f, 15.5f, 17f, 15.5f) }
        Icon.Opacity -> { path(12f, 3f, 18f, 11f, 18.5f, 15f, 16f, 19f, 12f, 21f, 8f, 19f, 5.5f, 15f, 6f, 11f, close = true); l(8f, 15f, 16f, 15f) }
        Icon.Scissors -> { dot(7f, 17.5f, 2.6f); dot(17f, 17.5f, 2.6f); l(8.8f, 15.6f, 16f, 7f); l(15.2f, 15.6f, 8f, 7f); l(12f, 2f, 12f, 4f); l(12f, 6.5f, 12f, 8f) }
        Icon.Sparkle -> { path(10f, 4f, 12f, 11f, 19f, 13f, 12f, 15f, 10f, 22f, 8f, 15f, 1f, 13f, 8f, 11f, close = true); l(18f, 2f, 18f, 8f); l(15f, 5f, 21f, 5f) }
        Icon.Tune -> { l(3f, 8f, 8f, 8f); dot(11f, 8f, 2.6f); l(14f, 8f, 21f, 8f); l(3f, 16f, 11f, 16f); dot(14f, 16f, 2.6f); l(17f, 16f, 21f, 16f) }
        Icon.NoBackground -> { path(3f, 8f, 3f, 3f, 8f, 3f); path(16f, 3f, 21f, 3f, 21f, 8f); path(21f, 16f, 21f, 21f, 16f, 21f); path(8f, 21f, 3f, 21f, 3f, 16f); dot(12f, 9f, 3f); drawArc(c, 180f, 180f, false, p(6.5f, 14f), Size(11f * u, 8f * u), style = w) }
        Icon.Join -> { path(3f, 6f, 12f, 12f, 3f, 18f, close = true); path(21f, 6f, 12f, 12f, 21f, 18f, close = true) }
        Icon.Mute -> { path(3f, 9f, 7f, 9f, 12f, 4f, 12f, 20f, 7f, 15f, 3f, 15f, close = true); l(15f, 9f, 21f, 15f); l(21f, 9f, 15f, 15f) }
        Icon.Speaker -> { path(3f, 9f, 7f, 9f, 12f, 4f, 12f, 20f, 7f, 15f, 3f, 15f, close = true); drawArc(c, -50f, 100f, false, p(10f, 8f), Size(7f * u, 8f * u), style = w); drawArc(c, -55f, 110f, false, p(9f, 4f), Size(12f * u, 16f * u), style = w) }
        Icon.Cleanup -> { path(12f, 3f, 4f, 3f, 4f, 17f, 8f, 17f, 11f, 21f, 14f, 17f, 20f, 17f, 20f, 11f); path(17f, 1.5f, 18.3f, 5.2f, 22f, 6.5f, 18.3f, 7.8f, 17f, 11.5f, 15.7f, 7.8f, 12f, 6.5f, 15.7f, 5.2f, close = true); l(8f, 9f, 8f, 12f); l(11f, 8f, 11f, 13f) }
        Icon.VoiceFx -> { dot(9f, 8f, 3.5f); drawArc(c, 180f, 180f, false, p(3f, 15f), Size(12f * u, 11f * u), style = w); l(16f, 7f, 16f, 11f); l(19f, 4f, 19f, 14f); l(22f, 7f, 22f, 11f) }
        Icon.Extract -> { path(21f, 11f, 21f, 4f, 3f, 4f, 3f, 20f, 12f, 20f); path(7f, 8f, 13f, 11.5f, 7f, 15f, close = true, fill = true); l(15f, 17f, 15f, 21f); l(18f, 14f, 18f, 21f); l(21f, 17f, 21f, 21f) }
        Icon.Gauge -> { drawArc(c, 130f, 280f, false, p(3f, 3f), Size(18f * u, 18f * u), style = w); l(12f, 12f, 16f, 8f); dot(12f, 12f, 1.5f, true); l(7f, 19.5f, 9f, 19.8f); l(15f, 19.8f, 17f, 19.5f) }
        Icon.Reverse -> { box(3f, 5f, 18f, 14f); path(12f, 8.5f, 7f, 12f, 12f, 15.5f, close = true, fill = true); path(17.5f, 8.5f, 12.5f, 12f, 17.5f, 15.5f, close = true, fill = true) }
        Icon.Rotate -> { drawArc(c, -90f, 130f, false, p(3f, 4f), Size(17f * u, 17f * u), style = w); path(14f, 1.5f, 11.5f, 4f, 14f, 6.5f); for (k in 0..4) drawArc(c, 60f + k * 34f, 14f, false, p(3f, 4f), Size(17f * u, 17f * u), style = w) }
        Icon.Replace -> { drawArc(c, 180f, 150f, false, p(4f, 4f), Size(16f * u, 16f * u), style = w); path(19.5f, 3f, 19.5f, 8.5f, 14f, 8.5f); drawArc(c, 0f, 150f, false, p(4f, 4f), Size(16f * u, 16f * u), style = w); path(4.5f, 21f, 4.5f, 15.5f, 10f, 15.5f) }
        Icon.Rearrange -> { l(4f, 8f, 20f, 8f); path(16f, 4f, 20f, 8f, 16f, 12f); l(4f, 16f, 20f, 16f); path(8f, 12f, 4f, 16f, 8f, 20f) }
        Icon.EyeOff -> {
            l(2f, 12f, 7f, 7f); l(7f, 7f, 12f, 5.5f); l(12f, 5.5f, 17f, 7f); l(17f, 7f, 22f, 12f)
            l(2f, 12f, 7f, 17f); l(7f, 17f, 12f, 18.5f); l(12f, 18.5f, 17f, 17f); l(17f, 17f, 22f, 12f)
            dot(12f, 12f, 3f); l(4f, 21f, 20f, 3f)
        }
        Icon.Arrow -> path(6f, 3f, 19f, 13f, 12.5f, 13.5f, 9f, 20f, close = true)
        Icon.Loop -> { path(17f, 3f, 21f, 7f, 17f, 11f); path(21f, 7f, 4f, 7f, 4f, 12f); path(7f, 13f, 3f, 17f, 7f, 21f); path(3f, 17f, 20f, 17f, 20f, 12f) }
        Icon.Gear -> { dot(12f, 12f, 3f); dot(12f, 12f, 7f); for (k in 0..7) { val a = k * 0.785398f; l(12f + 7f * kotlin.math.cos(a), 12f + 7f * kotlin.math.sin(a), 12f + 10f * kotlin.math.cos(a), 12f + 10f * kotlin.math.sin(a)) } }
        Icon.Keyboard -> { box(2f, 6f, 20f, 12f); for (x in listOf(6f, 10f, 14f, 18f)) dot(x, 10f, 0.7f, true); l(8f, 14.5f, 16f, 14.5f) }
        Icon.User -> { dot(12f, 8f, 4f); drawArc(c, 180f, 180f, false, p(4f, 14f), Size(16f * u, 14f * u), style = w) }
        Icon.Grip -> { l(5f, 9f, 19f, 9f); l(5f, 15f, 19f, 15f) }
        Icon.Motion -> { dot(15.5f, 12f, 6f); l(2f, 8f, 7f, 8f); l(2f, 12f, 6f, 12f); l(2f, 16f, 7f, 16f) }
        Icon.KeyframeOff -> { path(12f, 2f, 21f, 12f, 12f, 22f, 3f, 12f, close = true); l(8.5f, 12f, 15.5f, 12f) }
        Icon.Keyframe -> { path(12f, 2f, 21f, 12f, 12f, 22f, 3f, 12f, close = true); l(8.5f, 12f, 15.5f, 12f); l(12f, 8.5f, 12f, 15.5f) }
        Icon.Mask -> { path(3f, 3f, 21f, 3f, 21f, 21f, 3f, 21f, close = true); dot(12f, 12f, 5f) }
        Icon.Curve -> { l(4f, 4f, 4f, 20f); l(4f, 20f, 20f, 20f); path(7f, 17f, 12f, 16f, 16f, 12f, 19f, 5f) }
        Icon.Filters -> { dot(12f, 8.5f, 5f); dot(8f, 15f, 5f); dot(16f, 15f, 5f) }
        Icon.Bowtie -> { path(4f, 6f, 12f, 12f, 4f, 18f, close = true, fill = true); path(20f, 6f, 12f, 12f, 20f, 18f, close = true, fill = true) }
        Icon.Copy -> { box(4f, 8f, 12f, 12f); path(8f, 8f, 8f, 4f, 20f, 4f, 20f, 16f, 16f, 16f) }
        Icon.Save -> { path(4f, 4f, 16f, 4f, 20f, 8f, 20f, 20f, 4f, 20f, close = true); box(8f, 13f, 8f, 7f); l(8f, 4f, 8f, 8f) }
    }
}

/** `enabled = false`: dikhta hai par dhundhla (kaam abhi bana nahi / abhi ho nahi sakta). */
@Composable
internal fun IconBtn(icon: Icon, onClick: () -> Unit = {}, enabled: Boolean = true, size: Dp = 20.dp, tint: Color = Ed.Text) =
    Box(Modifier.clip(RoundedCornerShape(6.dp)).clickable(enabled = enabled, onClick = onClick).padding(6.dp).alpha(if (enabled) 1f else 0.35f)) { EdIcon(icon, size, tint) }

@Composable
internal fun DarkButton(text: String, onClick: () -> Unit, filled: Boolean = false, enabled: Boolean = true) =
    Box(Modifier.alpha(if (enabled) 1f else 0.4f).clip(RoundedCornerShape(5.dp)).background(if (filled) Ed.Accent else Ed.Field)
        .clickable(enabled = enabled, onClick = onClick).padding(horizontal = 14.dp, vertical = 7.dp)) {
        Text(text, color = if (filled) Ed.Deep else Ed.Text, fontSize = 13.sp, maxLines = 1)
    }

/** Patli patti + gol nishaan (seek / zoom / scroll / settings). */
@Composable
internal fun ThinSlider(value: Float, onChange: (Float) -> Unit, range: ClosedFloatingPointRange<Float>, modifier: Modifier = Modifier, color: Color = Ed.Accent) {
    val span = (range.endInclusive - range.start).takeIf { it > 0f } ?: 1f
    val latest by rememberUpdatedState(onChange)
    Canvas(modifier.height(16.dp)
        .pointerInput(range) { detectTapGestures { latest(range.start + (it.x / size.width).coerceIn(0f, 1f) * span) } }
        .pointerInput(range) { detectDragGestures { ch, _ -> ch.consume(); latest(range.start + (ch.position.x / size.width).coerceIn(0f, 1f) * span) } }) {
        val y = size.height / 2
        val x = ((value - range.start) / span).coerceIn(0f, 1f) * size.width
        drawLine(Ed.Dim.copy(alpha = 0.4f), Offset(0f, y), Offset(size.width, y), 3.dp.toPx(), StrokeCap.Round)
        drawLine(color, Offset(0f, y), Offset(x, y), 3.dp.toPx(), StrokeCap.Round)
        drawCircle(color, 6.dp.toPx(), Offset(x, y))
    }
}

/** 00:01:19:24 (ghante:minute:second:frame, 30 fps); desktop ke View menu se frame hataye ja sakte hain. */
internal fun timecode(t: Double, frames: Boolean = DeskLayout.frames): String {
    val f = (t * 30 + 0.5).toInt()
    fun two(n: Int) = n.toString().padStart(2, '0')
    return "${two(f / 108000)}:${two(f / 1800 % 60)}:${two(f / 30 % 60)}" + if (frames) ":${two(f % 30)}" else ""
}

package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale

/** Voice effect tile ke chitr (apne banaye hue); 100x100 ke naap par. `id` khali = "None". */
@Composable
internal fun VoiceFxArt(id: String, modifier: Modifier) = Canvas(modifier) { scale(size.width / 100f, size.height / 100f, Offset.Zero) { art(id) } }

private val Ink = Color(0xFF1B1B1F)

private fun DrawScope.back(c: Long) = drawRect(Color(c), size = Size(100f, 100f))
private fun DrawScope.dot(c: Color, r: Float, x: Float, y: Float) = drawCircle(c, r, Offset(x, y))
private fun DrawScope.blob(c: Color, x: Float, y: Float, w: Float, h: Float) = drawOval(c, Offset(x, y), Size(w, h))
private fun DrawScope.box(c: Color, x: Float, y: Float, w: Float, h: Float, r: Float) = drawRoundRect(c, Offset(x, y), Size(w, h), CornerRadius(r))
private fun DrawScope.line(c: Color, x1: Float, y1: Float, x2: Float, y2: Float, w: Float = 3f) = drawLine(c, Offset(x1, y1), Offset(x2, y2), w, StrokeCap.Round)
private fun DrawScope.shape(c: Color, build: Path.() -> Unit) = drawPath(Path().apply(build), c)
private fun DrawScope.arc(c: Color, x: Float, y: Float, r: Float, from: Float, sweep: Float, w: Float = 4f) =
    drawArc(c, from, sweep, false, Offset(x - r, y - r), Size(r * 2, r * 2), style = Stroke(w, cap = StrokeCap.Round))

/** Bolne ki teen lakeerein. */
private fun DrawScope.talk(x: Float = 78f, y: Float = 24f) {
    line(Color.White, x, y - 4f, x + 6f, y - 12f); line(Color.White, x + 4f, y + 2f, x + 14f, y - 3f); line(Color.White, x + 5f, y + 10f, x + 15f, y + 10f)
}

private fun DrawScope.art(id: String) {
    val green = Color(0xFF7CF06A)
    when (id) {
        "" -> { back(0xFF3A3A3C); arc(Color.White, 50f, 50f, 13f, 0f, 360f); line(Color.White, 41f, 59f, 59f, 41f, 4f) }
        "alien" -> {
            back(0xFF4A78F0); box(green, 39f, 66f, 22f, 26f, 8f); blob(green, 20f, 82f, 60f, 34f)
            blob(green, 18f, 14f, 64f, 58f); blob(Ink, 27f, 36f, 18f, 24f); blob(Ink, 55f, 36f, 18f, 24f)
            dot(Color.White, 3f, 34f, 43f); dot(Color.White, 3f, 62f, 43f); arc(Ink, 50f, 58f, 7f, 30f, 120f, 2.5f); talk()
        }
        "high" -> {
            back(0xFF43A338); val fur = Color(0xFFE9702B); val dark = Color(0xFF6B3A17)
            blob(fur, 20f, 14f, 18f, 24f); blob(fur, 56f, 14f, 18f, 24f); blob(dark, 25f, 19f, 8f, 13f); blob(dark, 61f, 19f, 8f, 13f)
            blob(fur, 15f, 24f, 66f, 62f); blob(Color(0xFFFFE9D2), 26f, 52f, 44f, 34f); line(dark, 48f, 26f, 48f, 38f, 6f)
            dot(Ink, 5f, 35f, 45f); dot(Ink, 5f, 61f, 45f); dot(Color.White, 1.6f, 37f, 43f); dot(Color.White, 1.6f, 63f, 43f)
            blob(dark, 43f, 57f, 10f, 7f); box(Color.White, 43f, 70f, 5f, 9f, 1f); box(Color.White, 49f, 70f, 5f, 9f, 1f); talk()
        }
        "ghost" -> {
            back(0xFFE5343D)
            shape(Color.White) { moveTo(22f, 86f); lineTo(22f, 46f); cubicTo(22f, 8f, 76f, 8f, 76f, 46f); lineTo(76f, 86f); lineTo(67f, 76f); lineTo(58f, 86f); lineTo(49f, 76f); lineTo(40f, 86f); lineTo(31f, 76f); close() }
            blob(Ink, 36f, 34f, 9f, 14f); blob(Ink, 53f, 34f, 9f, 14f); blob(Ink, 43f, 55f, 12f, 12f); talk()
        }
        "helium" -> {
            back(0xFFEE7FF2)
            line(Ink, 34f, 56f, 48f, 92f, 1.5f); line(Ink, 64f, 50f, 48f, 92f, 1.5f); line(Ink, 50f, 74f, 48f, 92f, 1.5f)
            blob(Color(0xFF4A78F0), 32f, 10f, 32f, 38f); blob(Color(0xFFFFD83D), 50f, 24f, 32f, 38f); blob(Color(0xFFE5343D), 18f, 34f, 32f, 38f)
            blob(Color.White.copy(alpha = 0.55f), 25f, 41f, 8f, 11f); talk(82f, 20f)
        }
        "monster" -> {
            back(0xFF3F9C86); val skin = Color(0xFFFFD84A); val horn = Color(0xFFC79BF2)
            shape(horn) { moveTo(24f, 36f); lineTo(20f, 10f); lineTo(42f, 28f); close() }
            shape(horn) { moveTo(76f, 36f); lineTo(80f, 10f); lineTo(58f, 28f); close() }
            box(skin, 16f, 24f, 68f, 90f, 34f); dot(Color.White, 9f, 50f, 40f); dot(Ink, 4.5f, 50f, 41f)
            blob(Ink, 30f, 56f, 40f, 24f); shape(Color.White) { moveTo(36f, 58f); lineTo(42f, 68f); lineTo(46f, 57f); close() }
            shape(Color.White) { moveTo(55f, 57f); lineTo(59f, 68f); lineTo(65f, 58f); close() }; blob(Color(0xFFF08A8A), 42f, 70f, 18f, 9f)
            dot(Color(0xFFE9702B), 3f, 25f, 66f); dot(Color(0xFFE9702B), 2.5f, 74f, 84f); talk(86f, 42f)
        }
        "robot" -> {
            back(0xFF2F7D32); val body = Color(0xFFF5D547); val pink = Color(0xFFF28B82)
            line(body, 36f, 26f, 36f, 14f, 4f); line(body, 62f, 26f, 62f, 14f, 4f); dot(pink, 5f, 36f, 12f); dot(pink, 5f, 62f, 12f)
            box(body, 20f, 26f, 58f, 42f, 9f); box(Ink, 27f, 33f, 44f, 28f, 6f)
            arc(Color.White, 39f, 47f, 4f, 180f, 180f, 2.5f); arc(Color.White, 59f, 47f, 4f, 180f, 180f, 2.5f); arc(Color.White, 49f, 50f, 6f, 20f, 140f, 2.5f)
            box(pink, 34f, 72f, 30f, 22f, 4f); dot(Ink, 2.5f, 43f, 83f); dot(Ink, 2.5f, 55f, 83f); talk(84f, 22f)
        }
        "deep" -> {
            back(0xFF7B4DD6); box(Color.White, 18f, 38f, 16f, 24f, 4f)
            shape(Color.White) { moveTo(30f, 40f); lineTo(50f, 22f); lineTo(50f, 78f); lineTo(30f, 60f); close() }
            arc(Color.White, 50f, 50f, 14f, -50f, 100f, 6f); arc(Color.White, 50f, 50f, 28f, -50f, 100f, 6f)
        }
        "echo" -> {
            back(0xFF2E9BC9); dot(Color.White, 9f, 26f, 50f)
            listOf(20f, 36f, 52f).forEachIndexed { i, r -> arc(Color.White.copy(alpha = 1f - i * 0.28f), 26f, 50f, r, -48f, 96f, 6f) }
        }
        "phone" -> {
            back(0xFFF08C2B); box(Ink, 30f, 14f, 40f, 72f, 10f); box(Color(0xFFDDEBFF), 35f, 22f, 30f, 50f, 4f); dot(Color.White, 3f, 50f, 79f)
            listOf(10f, 22f, 16f, 26f, 8f).forEachIndexed { i, h -> line(Color(0xFF4A78F0), 40f + i * 5f, 47f - h / 2, 40f + i * 5f, 47f + h / 2, 3f) }
        }
        "megaphone" -> {
            back(0xFFF08A24); val red = Color(0xFFE5343D)
            shape(Color.White) { moveTo(26f, 42f); lineTo(66f, 20f); lineTo(66f, 76f); lineTo(26f, 58f); close() }
            box(red, 16f, 40f, 14f, 20f, 5f); box(red, 63f, 16f, 7f, 64f, 3f); box(Ink, 32f, 58f, 11f, 24f, 4f); talk(80f, 46f)
        }
        else -> {   // cave
            back(0xFF6B5B4E)
            shape(Color(0xFF9C8A78)) { moveTo(6f, 86f); lineTo(24f, 42f); lineTo(40f, 50f); lineTo(56f, 18f); lineTo(78f, 48f); lineTo(94f, 86f); close() }
            shape(Ink) { moveTo(34f, 86f); cubicTo(34f, 48f, 68f, 48f, 68f, 86f); close() }
            arc(Color.White, 51f, 74f, 8f, 200f, 140f, 3f); arc(Color.White, 51f, 74f, 15f, 215f, 110f, 3f)
        }
    }
}

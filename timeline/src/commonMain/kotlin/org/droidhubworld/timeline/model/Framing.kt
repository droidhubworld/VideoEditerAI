package org.droidhubworld.timeline.model

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Frame me tasveer ka naap aur kitna khisak sakti hai. Preview, crop screen aur phone ka export yahi use karte hain. */
object Framing {
    /** [shape] (chaudai / unchai) wali tasveer frame ko bharne ke liye kitni badi (0° par). */
    fun media(width: Float, height: Float, shape: Float) = if (shape > width / height) height * shape to height else width to width / shape

    fun spare(width: Float, height: Float, mediaWidth: Float, mediaHeight: Float, degrees: Int, zoom: Float) = spare(width, height, mediaWidth, mediaHeight, degrees.toDouble(), zoom)

    /** Ghumane aur zoom ke baad frame se bahar kitna bacha (x, y): pan 0..1 isi ke andar chalta hai. */
    fun spare(width: Float, height: Float, mediaWidth: Float, mediaHeight: Float, degrees: Double, zoom: Float): Pair<Float, Float> {
        val rad = degrees * PI / 180
        val c = abs(cos(rad)).toFloat(); val s = abs(sin(rad)).toFloat()
        return max(0f, (mediaWidth * c + mediaHeight * s) * zoom - width) to max(0f, (mediaWidth * s + mediaHeight * c) * zoom - height)
    }

    /**
     * `w` x `h` ki (`turn` degree ghumi) cheez ka beech frame me kahan tak ja sakta hai (frame ke hisse, x aur y): charon taraf
     * itna ki wo poori bahar ho jaye (slide-in / slide-out), usse aage nahi.
     */
    fun reach(w: Float, h: Float, turn: Double, width: Float, height: Float): Pair<ClosedFloatingPointRange<Double>, ClosedFloatingPointRange<Double>> {
        val rad = turn * PI / 180; val c = abs(cos(rad)); val s = abs(sin(rad))
        val x = (w * c + h * s) / 2 / width + .01; val y = (w * s + h * c) / 2 / height + .01
        return (-x..1 + x) to (-y..1 + y)
    }

    /** [part] (chaudai / unchai) wala kata hissa [degrees] ghumne ke baad bhi poora frame me baithe: uski apni (chaudai, unchai). */
    fun fit(width: Float, height: Float, part: Float, degrees: Double): Pair<Float, Float> {
        val rad = degrees * PI / 180
        val c = abs(cos(rad)).toFloat(); val s = abs(sin(rad)).toFloat()
        val h = min(width / (part * c + s), height / (part * s + c))
        return h * part to h
    }

    /** Poori tasveer (kate hisse ke bahar wali bhi) frame par kahan aur kaise baithi hai; `cx`,`cy` beech, `turn` ghadi ki disha (palat pehle). */
    class Spot(val cx: Float, val cy: Float, val w: Float, val h: Float, val turn: Float = 0f, val flipX: Boolean = false, val flipY: Boolean = false) {
        /** Tasveer ka bindu (0..1) -> frame ka bindu. */
        fun point(u: Double, v: Double): Pair<Float, Float> {
            val x = ((u - .5) * w).toFloat() * (if (flipX) -1 else 1); val y = ((v - .5) * h).toFloat() * (if (flipY) -1 else 1)
            val a = turn * PI / 180; val c = cos(a).toFloat(); val s = sin(a).toFloat()
            return cx + x * c - y * s to cy + x * s + y * c
        }
        /** `point` ka ulta. */
        fun inverse(px: Float, py: Float): Pair<Double, Double> {
            val a = -turn * PI / 180; val c = cos(a).toFloat(); val s = sin(a).toFloat()
            val x = (px - cx) * c - (py - cy) * s; val y = (px - cx) * s + (py - cy) * c
            return (if (flipX) -x else x) / w + .5 to (if (flipY) -y else y) / h + .5
        }
    }

    /** `spot` ka sirf dikhne wala (kata) hissa: chaukhata aur chipakna isi par. */
    fun box(at: Spot, cut: CropRect?): Spot = if (cut == null) at else at.point(cut.x + cut.w / 2, cut.y + cut.h / 2).let { (x, y) -> Spot(x, y, (at.w * cut.w).toFloat(), (at.h * cut.h).toFloat(), at.turn, at.flipX, at.flipY) }

    /** Mukhya clip (`shape` = asli chaudai / unchai) `width` x `height` ke frame me; `key` = is pal ka keyframe. Preview ke `Framed` wala hi hisaab. */
    fun spot(c: Clip, shape: Float, width: Float, height: Float, key: Key = Key(0.0)): Spot {
        val p = Place.parse(c.place)
        val (mw, mh) = media(width, height, shape)
        val (spareX, spareY) = spare(width, height, mw, mh, c.rotate + p.turn, c.zoom.toFloat())
        val turn = p.spin(c.rotate).toFloat()
        var x = (.5 - c.panX).toFloat() * spareX + (p.x * width).toFloat(); var y = (.5 - c.panY).toFloat() * spareY + (p.y * height).toFloat()
        var w = mw; var h = mh
        c.crop?.let { cut ->
            val (cw, ch) = fit(width, height, (shape * cut.w / cut.h).toFloat(), c.rotate.toDouble())
            w = (cw / cut.w).toFloat(); h = (ch / cut.h).toFloat()
            // kata hissa beech me: poori tasveer ka beech usse hata hua
            val (dx, dy) = Spot(0f, 0f, w, h, turn, p.flipX, p.flipY).point(1 - cut.x - cut.w / 2, 1 - cut.y - cut.h / 2)
            x += dx * c.zoom.toFloat(); y += dy * c.zoom.toFloat()
        }
        val a = key.turn * PI / 180; val k = key.scale.toFloat(); val co = cos(a).toFloat(); val si = sin(a).toFloat()
        return Spot(width / 2 + (x * co - y * si) * k + (key.x * width).toFloat(), height / 2 + (x * si + y * co) * k + (key.y * height).toFloat(),
            w * c.zoom.toFloat() * k, h * c.zoom.toFloat() * k, turn + key.turn.toFloat(), p.flipX, p.flipY)
    }

    /**
     * Mukhya clip frame ke kis hisse me dikhti hai (0..1), jaise collage ka khaana. null = poore frame me, ya ghumi hui (tab animation poore frame par).
     */
    fun box(c: Clip, shape: Float?, width: Float, height: Float, key: Key = Key(0.0)): CropRect? {
        if (shape == null || c.rotate % 360 != 0 || Place.parse(c.place).turn != 0.0 || key.turn != 0.0 || c.crop == null && c.place.isEmpty() && c.zoom >= 1) return null
        val at = spot(c, shape, width, height, key); val cut = c.crop ?: CropRect()
        val (ax, ay) = at.point(cut.x, cut.y); val (bx, by) = at.point(cut.x + cut.w, cut.y + cut.h)
        val x0 = (min(ax, bx) / width).coerceIn(0f, 1f); val x1 = (max(ax, bx) / width).coerceIn(0f, 1f); val y0 = (min(ay, by) / height).coerceIn(0f, 1f); val y1 = (max(ay, by) / height).coerceIn(0f, 1f)
        return if (x1 - x0 < .02f || y1 - y0 < .02f || x1 - x0 > .995f && y1 - y0 > .995f) null else CropRect(x0.toDouble(), y0.toDouble(), (x1 - x0).toDouble(), (y1 - y0).toDouble())
    }

    fun spot(o: Overlay, shape: Float, width: Float, height: Float, key: Key = Key(0.0)): Spot {
        val p = Place.parse(o.place)
        val cut = o.crop ?: CropRect()
        val w = (o.width * width * key.scale / cut.w).toFloat(); val h = w / shape
        val turn = (p.turn + key.turn).toFloat()
        val (dx, dy) = Spot(0f, 0f, w, h, turn, p.flipX, p.flipY).point(1 - cut.x - cut.w / 2, 1 - cut.y - cut.h / 2)
        return Spot(((o.x + key.x) * width).toFloat() + dx, ((o.y + key.y) * height).toFloat() + dy, w, h, turn, p.flipX, p.flipY)
    }

    /** `Clip.panX` / `panY` se kitna khiska hua hai, frame ke hisse me. */
    fun pan(c: Clip, shape: Float, width: Float, height: Float): Pair<Double, Double> {
        if (c.panX == 0.5 && c.panY == 0.5) return 0.0 to 0.0
        val (mw, mh) = media(width, height, shape)
        val (sx, sy) = spare(width, height, mw, mh, c.rotate + Place.parse(c.place).turn, c.zoom.toFloat())
        return (.5 - c.panX) * sx / width to (.5 - c.panY) * sy / height
    }
}

/** Main clip `i`: `whole` = poori tasveer frame ke andar (khali jagah background), nahi to frame bhare. `shape` = tasveer ki chaudai / unchai. */
fun fitted(t: Timeline, i: Int, whole: Boolean, shape: Float?): Timeline {
    val c = t.clips.getOrNull(i) ?: return t
    if (whole && shape == null) return t
    val frame = if (t.format == "16:9") 16.0 / 9 else 9.0 / 16
    val zoom = if (whole) minOf(shape!! / frame, frame / shape).coerceIn(0.3, 1.0) else 1.0
    return TimelineModel.update(t, i, c.copy(zoom = zoom, panX = 0.5, panY = 0.5, place = "", follow = if (whole) "" else c.follow))
}

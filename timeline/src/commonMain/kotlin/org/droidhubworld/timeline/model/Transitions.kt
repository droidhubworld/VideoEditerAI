package org.droidhubworld.timeline.model

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.truncate
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** Pichhle frame ka kaunsa hissa abhi dikhe. */
enum class TransitionMask { NONE, LEFT, TOP, CIRCLE, DIAGONAL, RADIAL, RIGHT, BOTTOM, DIAMOND, DIAG_TR, DIAG_BL, DIAG_BR,
    VENETIAN, GRID, SPLIT_V, SPLIT_H, DOUBLE, RUBBER, ERASER, RADIAL2, TEAR, FLAME, TVGLITCH, TVGLITCH2, PIXELS, OS95, SORT, SORT2, HIPS, COLLAGE, CUTS }

/** Pichhli clip ka aakhri frame is pal kaise dikhe. Khiskav chaudai / unchai ke hisse me. */
data class TransitionPose(
    val alpha: Float = 1f, val shiftX: Float = 0f, val shiftY: Float = 0f, val scale: Float = 1f,
    val mask: TransitionMask = TransitionMask.NONE,
    /** Mask kitna aage badha (0..1). */
    val cut: Float = 0f,
    /** Upar rang ka parda (kala, ya `white` ho to safed). */
    val cover: Float = 0f, val white: Boolean = false,
    /** `CUTS` ka kaunsa kataav (`Transitions.MORE` ki id). */
    val kind: String = "",
    /** Naye transitions (`JoinPro`): jaati clip ki parat par ye shader. */
    val veil: FxPass? = null,
)

/**
 * Transition kataav ke beech chalta hai: aadha pichhli clip ke aakhir me (nayi clip ka pehla frame neeche), aadha nayi clip
 * ke shuru me (pichhli ka aakhri frame upar se hatta hai).
 * Isliye kul lambai, text aur aawaz ka samay nahi badalta. Desktop render ffmpeg `xfade` se,
 * preview aur Android render isi ganit se.
 */
object Transitions {
    val IDS = listOf("", "dissolve", "fade", "fadewhite", "wipeup", "wipe", "diagonal", "circle", "radial", "slide", "slideup", "zoom",
        "wipedown", "wiperight", "slideright", "slidedown", "diamond", "diagtr", "diagbl", "diagbr",
        "wiperadial2", "rubber", "eraser", "venetian", "slidefade", "slidefader", "slidefadel", "sliding", "smooth", "whippanup", "whippan", "whippanleft", "tunnelzoom", "snapcut", "dynamic", "dynamic2", "camera", "camera2", "afterimage", "splitv", "splitpanel", "grid", "double", "hips", "collage", "cinematic", "tear", "celflame", "lightburst", "filmburn", "exposure", "exposure2", "exposure3", "ambient", "crossfade", "crossfade2", "tvglitch", "tvglitch2", "pixels", "pixelsorter", "pixelsorter2", "os95")
    /** Phone ke naye (desktop ki grid me abhi nahi): tukdon me kataav, phir chamak / jhatka. */
    val SLICE = listOf("slicezoom", "threeslices", "triplet", "sliceby", "slantsplit", "beam", "splitflow", "sliceflash", "flashslice", "photo")
    val FLASH = listOf("strobe", "shakeflash", "jitter", "vibration", "snapback", "dazzle", "pulldown", "clap", "glass", "twistflash", "pinwheel")
    /** Do clip ke beech poori tasveer dhundhli / rang ki lahar: kataav seedha ghulna, asar `FxExtra.kt` ke shader se (`fx`). */
    val BLUR = listOf("shot", "heatwave", "blurshock", "dazzleblur", "blurfocus", "mattesnap")
    val MORE = SLICE + FLASH + BLUR
    /** `p` (0..1) par poori main tasveer par lagne wala asar; null = is transition me nahi. */
    fun fx(id: String, p: Float, ease: String = ""): FxPass? = if (id.startsWith("j_")) JoinPro.fx(id, if (ease.isEmpty()) p else Ease.at(ease, p.coerceIn(0f, 1f).toDouble()).toFloat()) else BLUR.indexOf(id).takeIf { it >= 0 && p > 0f && p < 1f }
        ?.let { FxPass(org.droidhubworld.timeline.preview.JOIN_FIRST + it, if (ease.isEmpty()) p else Ease.at(ease, p.toDouble()).toFloat(), 1f) }
    val ALL by lazy { IDS + MORE + JoinPro.IDS }
    private val KNOWN by lazy { ALL.toHashSet() }
    const val SECONDS = 0.5
    const val MIN_SECONDS = 0.1
    const val MAX_SECONDS = 3.0
    /** Phone aur library ki chhoti patti ki seema (Inspector poori deta hai). */
    val SHORT = 0.2..2.0
    /** Chaal: ek jaisi, dheere shuru, dheere khatm, dono. */
    val EASES = listOf("", "cubein", "cubeout", "cubeinout")

    /** Clip `i` aur usse pehli ke beech transition kul kitni der (aadha-aadha dono taraf); 0 = nahi. */
    fun seconds(clips: List<Clip>, i: Int): Double {
        val c = clips.getOrNull(i) ?: return 0.0; val before = clips.getOrNull(i - 1) ?: return 0.0
        return seconds(c.transition, c.transitionSeconds, minOf(c.duration, before.duration), c.transitionAt)
    }
    /** Kataav ke pehle aur baad me kitna (jod = `seconds`). */
    fun sides(at: String, seconds: Double) = when (at) { "start" -> 0.0 to seconds; "end" -> seconds to 0.0; else -> seconds / 2 to seconds / 2 }
    fun sides(clips: List<Clip>, i: Int) = sides(clips.getOrNull(i)?.transitionAt.orEmpty(), seconds(clips, i))
    /** `shortest` = dono me se chhoti clip: har taraf uska aadha hi ja sakta hai (doosre kinare par bhi transition ho sakta hai). */
    fun seconds(id: String, wanted: Double, shortest: Double, at: String = "") =
        if (id.isNotEmpty() && id in KNOWN) minOf(wanted.coerceIn(MIN_SECONDS, MAX_SECONDS), if (at.isEmpty()) shortest else shortest / 2) else 0.0

    /** Dikhane ke liye chalane ka hissa: transition aur dono taraf thoda. */
    fun window(t: Timeline, i: Int, around: Double = 0.0): Pair<Double, Double> {
        val cut = TimelineModel.starts(t)[i]; val (before, after) = sides(t.clips, i)
        return maxOf(0.0, cut - before - around) to minOf(t.totalSeconds, cut + after + around)
    }

    /** Clip ki apni chaal ke saath. */
    fun pose(id: String, p: Float, ease: String) = pose(id, if (ease.isEmpty()) p else Ease.at(ease, p.coerceIn(0f, 1f).toDouble()).toFloat())

    /** `p` = 0 (shuru) .. 1 (khatam). */
    fun pose(id: String, p: Float): TransitionPose = JoinPro.pose(id, p) ?: old(id, p)
    private fun old(id: String, p: Float): TransitionPose = when (id) {
        "dissolve" -> TransitionPose(alpha = 1 - p)
        "fade", "fadewhite" -> (id == "fadewhite").let { white ->
            if (p < .5f) TransitionPose(cover = 2 * p, white = white) else TransitionPose(alpha = 0f, cover = 2 - 2 * p, white = white)
        }
        "wipe" -> TransitionPose(mask = TransitionMask.LEFT, cut = p)
        "wipeup" -> TransitionPose(mask = TransitionMask.TOP, cut = p)
        "circle" -> TransitionPose(mask = TransitionMask.CIRCLE, cut = p)
        "diagonal" -> TransitionPose(mask = TransitionMask.DIAGONAL, cut = p)
        "radial" -> TransitionPose(mask = TransitionMask.RADIAL, cut = p)
        "wipedown" -> TransitionPose(mask = TransitionMask.BOTTOM, cut = p)
        "wiperight" -> TransitionPose(mask = TransitionMask.RIGHT, cut = p)
        "diamond" -> TransitionPose(mask = TransitionMask.DIAMOND, cut = p)
        "diagtr" -> TransitionPose(mask = TransitionMask.DIAG_TR, cut = p)
        "diagbl" -> TransitionPose(mask = TransitionMask.DIAG_BL, cut = p)
        "diagbr" -> TransitionPose(mask = TransitionMask.DIAG_BR, cut = p)
        "slideright" -> TransitionPose(shiftX = p)
        "slidedown" -> TransitionPose(shiftY = p)
        "slide" -> TransitionPose(shiftX = -p)
        "slideup" -> TransitionPose(shiftY = -p)
        // xfade `zoomin` jaisa: pehle aadhe me bas zoom, phir nayi clip ubharti hai
        "zoom" -> TransitionPose(alpha = ((1 - p) / .47f).coerceIn(0f, 1f), scale = 1 + 3 * p)
        "wiperadial2" -> TransitionPose(mask = TransitionMask.RADIAL2, cut = p)
        "rubber" -> TransitionPose(mask = TransitionMask.RUBBER, cut = p)
        "eraser" -> TransitionPose(mask = TransitionMask.ERASER, cut = p)
        "venetian" -> TransitionPose(mask = TransitionMask.VENETIAN, cut = p)
        "splitv" -> TransitionPose(mask = TransitionMask.SPLIT_V, cut = p)
        "splitpanel" -> TransitionPose(mask = TransitionMask.SPLIT_H, cut = p)
        "grid" -> TransitionPose(mask = TransitionMask.GRID, cut = p)
        "double" -> TransitionPose(mask = TransitionMask.DOUBLE, cut = p)
        "hips" -> TransitionPose(mask = TransitionMask.HIPS, cut = p)
        "collage" -> TransitionPose(mask = TransitionMask.COLLAGE, cut = p)
        "tear" -> TransitionPose(mask = TransitionMask.TEAR, cut = p)
        "celflame" -> TransitionPose(mask = TransitionMask.FLAME, cut = p)
        "tvglitch" -> TransitionPose(mask = TransitionMask.TVGLITCH, cut = p)
        "tvglitch2" -> TransitionPose(mask = TransitionMask.TVGLITCH2, cut = p)
        "pixels" -> TransitionPose(mask = TransitionMask.PIXELS, cut = p)
        "os95" -> TransitionPose(mask = TransitionMask.OS95, cut = p)
        "pixelsorter" -> TransitionPose(mask = TransitionMask.SORT, cut = p)
        "pixelsorter2" -> TransitionPose(mask = TransitionMask.SORT2, cut = p)
        // bina mask wale: sirf khiskav / zoom / dhundhlapan / safed chamak
        "slidefade" -> TransitionPose(alpha = 1 - p, shiftY = -.3f * p)
        "slidefader" -> TransitionPose(alpha = 1 - p, shiftX = .3f * p)
        "slidefadel" -> TransitionPose(alpha = 1 - p, shiftX = -.3f * p)
        "sliding" -> TransitionPose(shiftX = -smooth(p))
        "smooth" -> TransitionPose(alpha = 1 - smooth(p))
        "whippanup" -> TransitionPose(shiftY = -p * p * p)
        "whippan" -> TransitionPose(shiftX = -p * p * p)
        "whippanleft" -> TransitionPose(shiftX = p * p * p)
        "tunnelzoom" -> TransitionPose(alpha = 1 - p, scale = 1 + 4 * p * p)
        "snapcut" -> TransitionPose(alpha = if (p < .5f) 1f else 0f)
        "dynamic" -> TransitionPose(alpha = 1 - p, scale = 1 + .6f * p, shiftX = -.5f * p)
        "dynamic2" -> TransitionPose(alpha = 1 - p, scale = 1 - .4f * p, shiftY = .5f * p)
        "camera" -> TransitionPose(shiftX = -p, scale = 1 + .25f * sin(PI * p).toFloat())
        "camera2" -> TransitionPose(shiftY = p, scale = 1 - .2f * sin(PI * p).toFloat())
        "afterimage" -> TransitionPose(alpha = (1 - p) * (1 - p), scale = 1 + .06f * p)
        "cinematic" -> TransitionPose(alpha = 1 - smooth(p), scale = 1 + .15f * p)
        "ambient" -> TransitionPose(alpha = 1 - p, scale = 1 + .04f * p)
        "crossfade" -> TransitionPose(alpha = 1 - p)
        "crossfade2" -> TransitionPose(alpha = 1 - p * p)
        "lightburst" -> flash(p, .35f)
        "filmburn" -> if (p < .6f) TransitionPose(alpha = 1 - p / .6f * .5f, cover = .9f * p / .6f, white = true) else TransitionPose(alpha = 0f, cover = .9f * (1 - p) / .4f, white = true)
        "exposure" -> flash(p, .25f)
        "exposure2" -> TransitionPose(alpha = 1 - p, cover = 4 * p * (1 - p), white = true)
        "exposure3" -> flash(p, .7f)
        "sliceflash" -> TransitionPose(mask = TransitionMask.CUTS, cut = p, kind = id, cover = .75f * 4 * p * (1 - p), white = true)
        "flashslice" -> TransitionPose(mask = TransitionMask.CUTS, cut = p, kind = id, cover = .8f * if (p < .2f) p / .2f else (1 - p) / .8f, white = true)
        "twistflash" -> TransitionPose(mask = TransitionMask.RADIAL, cut = p, cover = .8f * 4 * p * (1 - p), white = true)
        "slicezoom", "threeslices", "triplet", "sliceby", "slantsplit", "beam", "splitflow", "photo", "clap", "glass", "pinwheel" -> TransitionPose(mask = TransitionMask.CUTS, cut = p, kind = id)
        in BLUR -> TransitionPose(alpha = ((.65f - p) / .3f).coerceIn(0f, 1f))
        "strobe" -> TransitionPose(alpha = if (p < .5f) 1f else 0f, cover = if ((p * 8).toInt() % 2 == 1) .9f else 0f, white = true)
        "shakeflash" -> TransitionPose(alpha = if (p < .5f) 1f else 0f, shiftX = .07f * sin(p * 60) * minOf(1f, p * 6), scale = 1 + .16f * minOf(1f, p * 6), cover = 1 - abs(2 * p - 1), white = true)
        "jitter" -> (p * 14).toInt().let { n -> val on = minOf(1f, p * 8); TransitionPose(alpha = 1 - smooth(p), shiftX = .06f * (hash(n * 12.9898) - .5f) * on, shiftY = .06f * (hash(n * 78.233 + 1) - .5f) * on, scale = 1 + .08f * on) }
        "vibration" -> sin(PI * p).toFloat().let { k -> TransitionPose(alpha = 1 - p * p, shiftY = .05f * sin(p * 90) * k, scale = 1 + .12f * k) }
        "snapback" -> TransitionPose(shiftX = if (p >= 1) -1f else if (p < .35f) .14f * sin(p / .35f * PI / 2).toFloat() else ((p - .35f) / .65f).let { .14f - 1.14f * it * it })
        "dazzle" -> TransitionPose(alpha = if (p < .5f) 1f else 0f, cover = if (p >= 1) 0f else .85f * abs(sin(3 * PI * p)).toFloat(), white = true)
        "pulldown" -> TransitionPose(shiftY = if (p >= 1) 1f else if (p < .3f) -.08f * sin(p / .3f * PI / 2).toFloat() else ((p - .3f) / .7f).let { -.08f + 1.08f * it * it })
        else -> TransitionPose(alpha = 0f)
    }

    private fun smooth(p: Float) = p * p * (3 - 2 * p)

    /** Safed chamak `peak` par sabse tez; uske baad pichhla frame gaayab, chamak utarti hai. */
    private fun flash(p: Float, peak: Float) =
        if (p < peak) TransitionPose(cover = p / peak, white = true) else TransitionPose(alpha = 0f, cover = (1 - p) / (1 - peak), white = true)

    private fun hash(a: Double): Float { val v = sin(a) * 43758.5453; return abs(v - truncate(v)).toFloat() }
    private fun rect(x0: Float, y0: Float, x1: Float, y1: Float) = floatArrayOf(x0, y0, x1, y0, x1, y1, x0, y1)

    /** Ek se zyada tukdon wale masks (blinds, grid, pixels...): pichhle frame ke bache hue hisse. */
    private fun many(pose: TransitionPose, w: Float, h: Float): List<FloatArray>? {
        val p = pose.cut.coerceIn(0f, 1f)
        val out = mutableListOf<FloatArray>()
        // lahrati dhaar: x = edge(y), bacha hissa uske baayen; ya (flame) neeche se upar
        fun edgeX(amp: Float, freq: Float, tri: Boolean) {
            val k = sin(PI * p).toFloat()
            val poly = mutableListOf(0f, 0f)
            for (i in 0..EDGE) {
                val y = h * i / EDGE; val t = y / h * freq
                val wave = if (tri) abs((t % 2f) - 1f) else sin(t.toDouble()).toFloat()
                poly.add((1.2f * w * (1 - p) + amp * w * wave * k).coerceIn(0f, w)); poly.add(y)
            }
            poly.add(0f); poly.add(h)
            out.add(poly.toFloatArray())
        }
        when (pose.mask) {
            TransitionMask.VENETIAN -> for (k in 0 until 8) { val top = k * h / 8; out.add(rect(0f, top + p * h / 8, w, top + h / 8)) }
            TransitionMask.GRID -> { val cs = w / 6; var j = 0; while (j * cs < h) { for (i in 0 until 6) { val half = (1 - p) * cs / 2; val cx = (i + .5f) * cs; val cy = (j + .5f) * cs; out.add(rect(cx - half, cy - half, cx + half, cy + half)) }; j++ } }
            TransitionMask.SPLIT_V -> { out.add(rect(0f, 0f, w / 2 * (1 - p), h)); out.add(rect(w / 2 * (1 + p), 0f, w, h)) }
            TransitionMask.SPLIT_H -> { out.add(rect(0f, 0f, w, h / 2 * (1 - p))); out.add(rect(0f, h / 2 * (1 + p), w, h)) }
            TransitionMask.DOUBLE -> { out.add(rect(w * p, 0f, w, h / 2)); out.add(rect(0f, h / 2, w * (1 - p), h)) }
            TransitionMask.RUBBER -> edgeX(.08f, 14f, false)
            TransitionMask.ERASER -> edgeX(.05f, 40f, false)
            TransitionMask.TEAR -> edgeX(.06f, 10f, true)
            TransitionMask.RADIAL2 -> return Transitions.regions(pose.copy(mask = TransitionMask.RADIAL), w, h)?.map { xy -> xy.copyOf().also { for (i in it.indices step 2) it[i] = w - it[i] } }
            TransitionMask.FLAME -> {
                val k = sin(PI * p).toFloat(); val poly = mutableListOf(0f, 0f, w, 0f)
                for (i in EDGE downTo 0) { val x = w * i / EDGE; poly.add(x); poly.add((1.2f * h * (1 - p) + .07f * h * sin(x / w * 22.0 + p * 8.0).toFloat() * k).coerceIn(0f, h)) }
                out.add(poly.toFloatArray())
            }
            TransitionMask.TVGLITCH, TransitionMask.TVGLITCH2 -> { val n = if (pose.mask == TransitionMask.TVGLITCH) 24 else 40; val m = if (n == 24) 12.9898 else 7.31
                for (k in 0 until n) if (hash(k * m + if (n == 24) 0.0 else 2.0) >= p) out.add(rect(0f, k * h / n, w, (k + 1) * h / n)) }
            TransitionMask.PIXELS, TransitionMask.OS95 -> { val cols = if (pose.mask == TransitionMask.PIXELS) 10 else 24; val cs = w / cols; var j = 0
                while (j * cs < h) { for (i in 0 until cols) if (hash(i * 12.9898 + j * 78.233) >= p) out.add(rect(i * cs, j * cs, (i + 1) * cs, (j + 1) * cs)); j++ } }
            TransitionMask.SORT -> for (r in 0 until 30) { val x0 = w * minOf(1f, p * (1 + hash(r * 12.9898))); if (x0 < w) out.add(rect(x0, r * h / 30, w, (r + 1) * h / 30)) }
            TransitionMask.SORT2 -> for (c in 0 until 20) { val y0 = h * minOf(1f, p * (1 + hash(c * 12.9898))); if (y0 < h) out.add(rect(c * w / 20, y0, (c + 1) * w / 20, h)) }
            TransitionMask.HIPS -> { val c = w / 4; var j = 0; while (j * c < h + c) { for (i in 0 until 4) { val cx = (i + .5f) * c; val cy = (j + .5f) * c; val half = c * (1 - p)
                if (half > .01f) out.add(floatArrayOf(cx, cy - half, cx + half, cy, cx, cy + half, cx - half, cy)) }; j++ } }
            TransitionMask.COLLAGE -> { val cs = w / 5; var j = 0; while (j * cs < h) { for (i in 0 until 5) {
                val q = ((p - .5f * hash(i * 12.9898 + j * 78.233)) / .5f).coerceIn(0f, 1f); val half = (1 - q) * cs / 2; val cx = (i + .5f) * cs; val cy = (j + .5f) * cs
                if (half > .01f) out.add(rect(cx - half, cy - half, cx + half, cy + half)) }; j++ } }
            TransitionMask.CUTS -> cuts(pose.kind, p, w, h, out)
            else -> return null
        }
        return out
    }

    /** `MORE` ke kataav: `out` me pichhle frame ke bache hisse. makereel.py ka `CUTS` yahi sutra maanta hai. */
    private fun cuts(kind: String, p: Float, w: Float, h: Float, out: MutableList<FloatArray>) {
        // `k`-wa tukda (0..n-1) apni baari par, har ek `long` hisse me
        fun turn(k: Int, n: Int, long: Float) = ((p - k.toFloat() / (n - 1) * (1 - long)) / long).coerceIn(0f, 1f)
        fun columns(n: Int, long: Float) { for (k in 0 until n) { val q = turn(k, n, long); if (q < 1) out.add(if (k % 2 == 0) rect(k * w / n, q * h, (k + 1) * w / n, h) else rect(k * w / n, 0f, (k + 1) * w / n, (1 - q) * h)) } }
        fun rows(n: Int, long: Float) { for (k in 0 until n) { val q = turn(k, n, long); if (q < 1) out.add(if (k % 2 == 0) rect(q * w, k * h / n, w, (k + 1) * h / n) else rect(0f, k * h / n, (1 - q) * w, (k + 1) * h / n)) } }
        // do tedhi lakeeron (x = a(v), x = b(v), v = 0..1) ke beech
        fun between(a: (Float) -> Float, b: (Float) -> Float) {
            val poly = ArrayList<Float>(); for (i in 0..EDGE) { val v = i / EDGE.toFloat(); poly.add(w * a(v).coerceIn(0f, 1f)); poly.add(h * v) }
            for (i in EDGE downTo 0) { val v = i / EDGE.toFloat(); poly.add(w * b(v).coerceIn(0f, 1f)); poly.add(h * v) }
            out.add(poly.toFloatArray())
        }
        if (p >= 1) return
        when (kind) {
            "threeslices" -> columns(3, .6f); "splitflow" -> columns(2, 1f); "sliceflash" -> columns(5, .7f)
            "triplet" -> rows(3, .6f); "flashslice" -> rows(5, .7f)
            "sliceby" -> for (k in 0 until 8) { val q = turn(k, 8, .35f); if (q < 1) out.add(rect((k + q) * w / 8, 0f, (k + 1) * w / 8, h)) }
            "slicezoom" -> for (k in 0 until 9) { val half = (1 - turn(abs(k - 4), 5, .5f)) / 2; if (half > 0) out.add(rect((k + .5f - half) * w / 9, 0f, (k + .5f + half) * w / 9, h)) }
            "photo" -> { val x = w * (1 - p) / 2; val y = h * (1 - p) / 2; out.add(rect(0f, 0f, w, y)); out.add(rect(0f, h - y, w, h)); out.add(rect(0f, y, x, h - y)); out.add(rect(w - x, y, w, h - y)) }
            "slantsplit" -> { val a = .675f * p; between({ 0f }, { v -> .5f - .35f * (v - .5f) - a }); between({ v -> .5f - .35f * (v - .5f) + a }, { 1f }) }
            "beam" -> for (k in 0 until 6) between({ v -> 1.35f * (k + p) / 6 - .35f * v }, { v -> 1.35f * (k + 1) / 6 - .35f * v })
            "clap" -> out.add(rect(w * p / 2, 0f, w * (1 - p / 2), h))
            "pinwheel" -> for (k in 0 until 6) { val poly = mutableListOf(w / 2, h / 2); for (i in 0..12) { val a = (k + p + (1 - p) * i / 12) / 6 * 2 * PI; poly.add(w / 2 + (w + h) * sin(a).toFloat()); poly.add(h / 2 - (w + h) * cos(a).toFloat()) }; out.add(poly.toFloatArray()) }
            "glass" -> for (j in 0 until 8) for (i in 0 until 5) { val x = i * w / 5; val y = j * h / 8; val x1 = x + w / 5; val y1 = y + h / 8
                if (hash(i * 12.9898 + j * 78.233) >= p) out.add(floatArrayOf(x, y, x1, y, x, y1))
                if (hash(i * 12.9898 + j * 78.233 + 37.719) >= p) out.add(floatArrayOf(x1, y, x1, y1, x, y1)) }
        }
    }

    /** Pichhle frame ke dikhne wale hisse (ek ya kai bahubhuj); null = poora. */
    fun regions(pose: TransitionPose, w: Float, h: Float): List<FloatArray>? = many(pose, w, h) ?: region(pose, w, h)?.let { listOf(it) }

    /** Pichhle frame ka dikhne wala hissa: bahubhuj [x0,y0,x1,y1,...]; null = poora. */
    fun region(pose: TransitionPose, w: Float, h: Float): FloatArray? {
        val p = pose.cut.coerceIn(0f, 1f)
        val cx = w / 2; val cy = h / 2
        val far = w + h
        fun around(radius: Float, from: Float, to: Float, out: MutableList<Float>) {
            for (i in 0..STEPS) {
                val a = (from + (to - from) * i / STEPS) * 2 * PI
                out.add(cx + radius * sin(a).toFloat()); out.add(cy - radius * cos(a).toFloat())   // 12 baje se ghadi ki disha
            }
        }
        return when (pose.mask) {
            TransitionMask.NONE -> null
            TransitionMask.LEFT -> floatArrayOf(0f, 0f, w * (1 - p), 0f, w * (1 - p), h, 0f, h)
            TransitionMask.TOP -> floatArrayOf(0f, 0f, w, 0f, w, h * (1 - p), 0f, h * (1 - p))
            // nayi clip upar-baayen kone se: x/w + y/h < 2p
            TransitionMask.DIAGONAL -> diagonal(p, w, h)
            TransitionMask.DIAG_TR -> diagonal(p, w, h).also { for (i in it.indices step 2) it[i] = w - it[i] }
            TransitionMask.DIAG_BL -> diagonal(p, w, h).also { for (i in 1 until it.size step 2) it[i] = h - it[i] }
            TransitionMask.DIAG_BR -> diagonal(p, w, h).also { for (i in it.indices step 2) { it[i] = w - it[i]; it[i + 1] = h - it[i + 1] } }
            TransitionMask.RIGHT -> floatArrayOf(w * p, 0f, w, 0f, w, h, w * p, h)
            TransitionMask.BOTTOM -> floatArrayOf(0f, h * p, w, h * p, w, h, 0f, h)
            // beech se badhta heera: bahar ka bada heera seedha, andar ka ulta (circle jaisa)
            TransitionMask.DIAMOND -> (2 * p).let { k ->
                floatArrayOf(cx, cy - far, cx + far, cy, cx, cy + far, cx - far, cy, cx, cy - far,
                    cx, cy - k * cy, cx - k * cx, cy, cx, cy + k * cy, cx + k * cx, cy, cx, cy - k * cy)
            }
            // beech se badhta gol chhed: bahar ka ghera seedha, andar ka ulta
            TransitionMask.CIRCLE -> mutableListOf<Float>().also { around(far, 0f, 1f, it); around(p * hypot(cx, cy), 1f, 0f, it) }.toFloatArray()
            TransitionMask.RADIAL -> mutableListOf(cx, cy).also { around(far, p, 1f, it) }.toFloatArray()
            else -> null
        }
    }

    /** Nayi clip upar-baayen kone se: x/w + y/h < 2p; pichhla frame bacha hissa. */
    private fun diagonal(p: Float, w: Float, h: Float) = if (p <= .5f) floatArrayOf(2 * p * w, 0f, w, 0f, w, h, 0f, h, 0f, 2 * p * h)
        else (2 * p - 1).let { q -> floatArrayOf(w, q * h, w, h, q * w, h) }

    private const val STEPS = 64
    private const val EDGE = 40
}

package org.droidhubworld.timeline.model

import kotlin.math.*

/**
 * Demo video wale taiyar roop (phone ke Home se): user ki tasveerein / video is roop me saj kar khulti hain.
 * Sab aam cheezon se banta hai (overlay, mask, keyframe, effect, text), isliye baad me sab kuchh badla ja sakta hai aur teeno render apne aap ek jaise.
 * Zyada tar ek hi chaal: agli tasveer ke tukde (`Mask` lage poore frame ke overlay) maujooda tasveer par aate hain, phir wahi agli clip ban jaati hai.
 */
object Looks {
    /** Kram = gallery ka kram; `least` = kam se kam kitni cheezein. */
    /** `person` = background apne aap hatta hai: insaan / cheez alag hokar aati hai. */
    class Look(val id: String, val icon: String, val least: Int = 2, val person: Boolean = false)
    val ALL = listOf(Look("shards", "◢"), Look("split", "⟋"), Look("bars", "▬"), Look("strips", "▥"), Look("bands", "☰"), Look("blocks", "▚"),
        Look("double", "◎"), Look("bride", "✦"), Look("beatflash", "⚡", 1), Look("velocity", "»", 1), Look("golden", "☀", 1), Look("blackbars", "◧", 1),
        Look("drop", "▤"), Look("write", "✎", 1),
        Look("behind", "❖", 2, true), Look("hero", "★", 1, true), Look("lyrics", "♪", 2, true), Look("pop", "◉", 1, true), Look("twice", "◫", 1, true),
        Look("wall", "▦", 2, true), Look("ribbon", "▬", 2, true), Look("wordbehind", "T", 1, true), Look("cutin", "✂", 2, true), Look("object", "◆", 1, true))
    /** Ye apna shabd `/` se baant kar har tasveer par alag dikhate hain. */
    private fun word(title: String, k: Int) = title.split('/').map { it.trim() }.filter { it.isNotEmpty() }.let { if (it.isEmpty()) "" else it[k % it.size] }

    /** Photo itni der; agli tasveer ke tukde itni der pehle se aate hain. */
    private const val PHOTO = 2.6; private const val ENTER = 1.2; private const val VIDEO = 4.0
    /** Video ke ek saath itne hi tukde: har tukda alag decoder hai. */
    private const val VIDEO_PARTS = 3

    private fun r(v: Double) = round(v * 1000) / 1000
    private fun mask(shape: String, x: Double = .5, y: Double = .5, w: Double = 1.0, h: Double = 1.0, turn: Double = 0.0, feather: Double = 0.0) = Mask(shape, x, y, w, h, turn, feather).write()

    /** Agli tasveer ka ek tukda: cut se kitna pehle (`before`), kaisa mask, kaise aaye. `white` = usi aakar ka thoda bada safed kinara peeche. */
    private class Part(val before: Double, val mask: String, val anim: String = "", val seconds: Double = .3, val edge: String = "")

    private fun parts(id: String, turn: Int, high: Double): List<Part> = when (id) {
        // tirchhe tukde: har baar alag kon
        "shards" -> { val s = if (turn % 2 == 0) 1 else -1
            listOf(Part(1.2, mask("mirror", .5, .22, h = .34, turn = 38.0 * s), "leftfade"), Part(1.0, mask("mirror", .5, .8, h = .4, turn = -32.0 * s), "rightfade"),
                Part(.8, mask("line", .78, .5, turn = 74.0 * s), "fade"), Part(.6, mask("mirror", .5, .5, h = .5, turn = 12.0 * s), "zoomfade"), Part(.35, mask("line", .3, .5, turn = -70.0 * s), "fade")) }
        // safed lakeer ke saath bantwara; doosra tukda poora hone se pehle
        "split" -> { val s = if (turn % 2 == 0) 1 else -1
            listOf(Part(1.2, mask("line", .5, .3, turn = 28.0 * s), "up", .4, mask("line", .5, .311, turn = 28.0 * s)), Part(.6, mask("line", .5, .7, turn = 180 - 24.0 * s), "down", .3, mask("line", .5, .689, turn = 180 - 24.0 * s))) }
        // paanch khadi pattiyan, safed chamak ke saath, agal-bagal se nahi: bikhre kram me
        "strips" -> { val order = listOf(0, 2, 4, 1, 3)
            order.mapIndexed { k, col -> Part(1.2 - k * .18, mask("rectangle", (col + .5) / 5, .5, .2 - .024, high * .86), "flashout", .3) } }
        // upar se neeche teen aadi pattiyan
        "bands" -> List(3) { k -> Part(1.2 - k * .35, mask("rectangle", .5, (k + .5) / 3, 1.0, high / 3 + .002), if (k % 2 == 0) "left" else "right", .3) }
        // chaukor tukde, bikhre hue
        "blocks" -> listOf(0 to 0, 1 to 2, 0 to 3, 1 to 1, 0 to 2, 1 to 0).mapIndexed { k, (c, row) -> Part(1.2 - k * .16, mask("rectangle", (c + .5) / 2, (row + .5) / 4, .5, high / 4), "zoomup", .2) }
        // bride: do patti, phir beech ka hissa chamak ke saath
        "bride" -> listOf(Part(1.0, mask("rectangle", .17, .5, .34, high), "down", .3), Part(.75, mask("rectangle", .83, .5, .34, high), "up", .3), Part(.45, mask("rectangle", .5, .5, .34, high), "flashout", .3))
        // imaarat: neeche se upar, har hissa upar se girkar judta hai
        "drop" -> listOf(2, 1, 0).mapIndexed { k, row -> Part(1.2 - k * .35, mask("rectangle", .5, (row + .5) / 3, 1.0, high / 3 + .002), "down", .3) }
        else -> emptyList()
    }

    private fun photo(p: Collage.Piece) = Cutout.isPhoto(p.clip.source)

    /** Tasveer frame bhare: aakar ke hisaab se beech ka hissa. */
    private fun cover(shape: Double, frame: Double) = if (shape > frame) CropRect((1 - frame / shape) / 2, 0.0, frame / shape, 1.0) else CropRect(0.0, (1 - shape / frame) / 2, 1.0, shape / frame)

    /** Frame ke hisaab se bana mask -> poori asli tasveer par (mask crop se pehle lagta hai): warna chaudi tasveer me tukde galat jagah baithte hain. */
    private fun onPicture(mask: String, shape: Double, frame: Double): String {
        val c = cover(shape, frame); val k = min(c.w * shape, c.h) / min(shape, 1.0)
        fun fit(m: Mask) = m.copy(x = c.x + m.x * c.w, y = c.y + m.y * c.h, w = m.w * k, h = m.h * k, feather = (m.feather * k).coerceAtMost(1.0))
        val base = Mask.parse(mask) ?: return mask
        return MaskKeys.parse(mask).fold(fit(base).write()) { all, at -> MaskKeys.add(all, at.t, fit(at.mask), at.ease) }
    }

    /** `title` = roop ka apna shuruaati shabd (khali = koi likhawat nahi). */
    fun build(id: String, pieces: List<Collage.Piece>, title: String = "", format: String = "9:16"): Timeline {
        val base = Timeline(format = format)
        if (pieces.isEmpty() || ALL.none { it.id == id }) return base.copy(clips = pieces.map { it.clip })
        val frame = if (format == "16:9") 16.0 / 9 else 9.0 / 16
        if (ALL.first { it.id == id }.person && id != "cutin") return people(id, pieces, title, base, frame)
        val high = max(1.0, 1 / frame)   // mask ki `h` chhoti bhuja ke hisse me: khade frame me 1.78 = poori unchai
        val entering = parts(id, 0, high).isNotEmpty() || id == "bars" || id == "double" || id == "cutin"
        // video ka aage wala hissa tukdon me chal chuka hota hai: main clip wahin se aage
        val clips = pieces.mapIndexed { k, p ->
            val c = p.clip.copy(motion = "none", texts = emptyList(), animIn = "", animOut = "", transition = "")
            if (photo(p)) c.copy(duration = PHOTO + if (k == 0) 0.0 else .4)
            else { val lead = if (k > 0 && entering && c.duration > ENTER + 1.5) ENTER else 0.0
                c.copy(start = r(c.start + lead * c.speed), duration = TimelineModel.round1(min(VIDEO, c.duration - lead)).coerceAtLeast(TimelineModel.MIN)) }
        }
        var t = base.copy(clips = clips)
        val starts = TimelineModel.starts(t)

        /** Cheez `k` poore frame par, `from` se cut `k` tak. */
        fun layer(k: Int, before: Double, lane: Int): Overlay {
            val c = clips[k]; val d = min(before, clips[k - 1].duration)
            return Overlay(c.source, r(starts[k] - d), r(d), .5, .5, 1.0, crop = cover(pieces[k].shape.toDouble(), frame), lane = lane, from = if (photo(pieces[k])) 0.0 else r(max(0.0, c.start - d * c.speed)), speed = c.speed, volume = 0.0)
        }
        fun Overlay.masked(k: Int, m: String) = copy(mask = onPicture(m, pieces[k].shape.toDouble(), frame))
        val over = ArrayList<Overlay>(); val fx = ArrayList<Fx>()
        for (k in 1 until clips.size) {
            var lane = 0
            var list = parts(id, k, high)
            if (!photo(pieces[k]) && list.size > VIDEO_PARTS) list = list.takeLast(VIDEO_PARTS)
            for (p in list) {
                if (p.edge.isNotEmpty()) over += layer(k, p.before, lane++).masked(k, p.edge).copy(filter = Filters.WHITE, animIn = p.anim, animSeconds = p.seconds)
                over += layer(k, p.before, lane++).masked(k, p.mask).copy(animIn = p.anim, animSeconds = p.seconds)
            }
            if (id == "bars") over += layer(k, ENTER, 0).let { it.masked(k, opening(0.0, it.duration, 0.0, high)) }
            // agli tasveer ki cheez pehle aati hai, phir uska poora drishya
            if (id == "cutin") { over += layer(k, .9, 0).copy(chroma = Cutout.stroked(Cutout.MODE, EDGE), animIn = "bigzoom", animSeconds = .4); fx += Fx("zoombeat", starts[k], Velocity.HIT, .8, all = true) }
            if (id == "drop") for (p in list) fx += Fx("quake", r(starts[k] - p.before + p.seconds), .24, .5, all = true)
            if (id == "strips" || id == "bride") fx += Fx("whiteflash", r(starts[k] - .1), Velocity.HIT, .8, all = true)
            if (id == "blocks") fx += Fx("zoombeat", r(starts[k] - .1), Velocity.HIT, .7, all = true)
        }
        t = t.copy(overlays = over, fx = fx)

        t = when (id) {
            "double" -> {
                val soft = (1 until clips.size).map { k ->
                    val long = min(clips[k - 1].duration, PHOTO); val o = layer(k, long, 0)
                    // dheere-dheere ubharti hai aur thodi khiskti hai; cut par poori hai, isliye jod dikhta nahi
                    o.copy(blend = "screen", keys = Keys.write(listOf(Key(0.0, x = if (k % 2 == 0) .06 else -.06, scale = 1.12, alpha = 0.0, ease = "sineinout"), Key(long * .6, scale = 1.03, alpha = .8, ease = "sineinout"), Key(long, alpha = 1.0))))
                }
                t.copy(overlays = soft, clips = clips.mapIndexed { k, c -> if (k == 0) c else c.copy(transition = "dissolve", transitionSeconds = .4) })
            }
            "beatflash" -> {
                val beat = .5; val kinds = listOf("whiteflash", "zoombeat", "chromatic", "zoombeat"); val n = (t.totalSeconds / beat).toInt()
                t.copy(fx = (1 until n).map { Fx(kinds[it % kinds.size], r(it * beat), Velocity.HIT, .9, all = true) },
                    clips = clips.mapIndexed { k, c -> c.copy(motion = if (k % 2 == 0) "in" else "out", adjust = mapOf("contrast" to .2, "saturation" to .15), transition = if (k == 0) "" else listOf("shakeflash", "strobe", "jitter")[k % 3], transitionSeconds = .4) })
            }
            "velocity" -> {
                val kinds = Velocity.KINDS
                val made = clips.mapIndexed { k, c -> val kind = kinds[k % kinds.size]
                    (if (photo(pieces[k])) c.copy(motion = "in") else TimelineModel.withCurve(c, kind.curve)).copy(transition = if (k == 0) "" else "blurshock", transitionSeconds = .4) }
                val at = TimelineModel.starts(base.copy(clips = made))
                t.copy(clips = made, fx = made.flatMapIndexed { k, c -> if (photo(pieces[k])) listOf(Fx("zoombeat", r(at[k] + .8), Velocity.HIT, all = true)) else Velocity.hits(c, at[k]) })
            }
            "golden" -> t.copy(clips = clips.mapIndexed { k, c -> c.copy(motion = if (k % 2 == 0) "in" else "out", adjust = mapOf("warmth" to .35, "glow" to .3, "contrast" to .08, "shadows" to .15), transition = if (k == 0) "" else "dazzleblur", transitionSeconds = .6) },
                fx = listOf(Fx("sunflare", 0.0, r(t.totalSeconds), .55, all = true)))
            "blackbars" -> t.copy(clips = clips.mapIndexed { k, c -> c.copy(mask = onPicture(opening(0.0, min(1.0, c.duration / 2), if (k % 2 == 0) 0.0 else 90.0, if (k % 2 == 0) high else 1.0), pieces[k].shape.toDouble(), frame)) })
            else -> t
        }
        // cinematic: pattiyon ke beech bada shabd (jagah pakki: bina jagah wala text overlay ke neeche jata hai)
        if (title.isNotBlank()) t = t.copy(words = listOf(TextBlock(TextItem(title, "white", "zin", 130, look = TextLook(font = "teko", case = 1, x = .5, y = .5).write()), 0.0, r(min(4.0, t.totalSeconds)))))
        return t
    }

    /** Kate insaan ke chaaron taraf safed lakeer. */
    private val EDGE = CutStroke("solid", 0xFFFFFF, 12, 100)

    /** Jinme insaan / cheez apne background se alag dikhti hai. Kata hua overlay main tasveer ke theek upar baithta hai (`cover` dono me ek). */
    private fun people(id: String, pieces: List<Collage.Piece>, title: String, base: Timeline, frame: Double): Timeline {
        val high = max(1.0, 1 / frame)
        fun ready(p: Collage.Piece, seconds: Double) = p.clip.copy(motion = "none", texts = emptyList(), animIn = "", animOut = "", transition = "",
            duration = if (photo(p)) seconds else TimelineModel.round1(min(seconds, p.clip.duration)).coerceAtLeast(TimelineModel.MIN))
        fun whole(p: Collage.Piece, start: Double, seconds: Double, lane: Int) = Overlay(p.clip.source, r(start), r(if (photo(p)) seconds else min(seconds, p.clip.duration)), crop = cover(p.shape.toDouble(), frame), width = 1.0,
            from = if (photo(p)) 0.0 else p.clip.start, speed = p.clip.speed, volume = 0.0, lane = lane)
        fun cut(p: Collage.Piece, start: Double, seconds: Double, lane: Int, stroke: CutStroke? = null) = whole(p, start, seconds, lane).copy(chroma = Cutout.stroked(Cutout.MODE, stroke))
        fun Overlay.at(x: Double, y: Double, width: Double) = copy(x = x, y = y, width = width)
        fun say(text: String, start: Double, seconds: Double, size: Int, x: Double, y: Double, anim: String = "zin", color: String = "white", under: Boolean = false): TextBlock? {
            if (text.isEmpty()) return null
            // user ka shabd kitna bhi lamba ho frame ke andar rahe: pehle jagah khiske, phir akshar chhote hon
            val wide = text.length * size * .44 / (if (base.format == "16:9") 1920 else 1080); val fit = min(1.0, .92 / wide); val half = wide * fit / 2 + .03
            return TextBlock(TextItem(text, color, anim, (size * fit).toInt(), look = TextLook(font = "teko", case = 1, x = x.coerceIn(half, 1 - half), y = y, under = under).write()), r(start), r(seconds))
        }
        /** Main tasveer ka mask `keys` (samay, kitna khula 0..1, chaal) se khulta / band hota hai. */
        fun opens(p: Collage.Piece, turn: Double, vararg keys: Triple<Double, Double, String>): String { val m = Mask("mirror", h = keys[0].second * high * 1.4, w = .6, turn = turn)
            return onPicture(keys.fold(m.write()) { all, (t, h, ease) -> MaskKeys.add(all, t, m.copy(h = h * high * 1.4), ease) }, p.shape.toDouble(), frame) }

        val me = pieces[0]; val rest = pieces.drop(1).ifEmpty { pieces }
        val over = ArrayList<Overlay>(); val words = ArrayList<TextBlock?>(); var fx = emptyList<Fx>(); val clips: List<Clip>
        fun starts(list: List<Clip>) = TimelineModel.starts(base.copy(clips = list))
        when (id) {
            // aage tum, peechhe dheere-dheere uthta doosra insaan; drishya black & white
            "behind" -> {
                val each = 2.6; clips = listOf(ready(me, each * rest.size).copy(filter = "bw", adjust = mapOf("vignette" to .4))); val total = clips[0].duration
                rest.forEachIndexed { k, p -> val from = k * each; if (from < total - .5) {
                    over += cut(p, from, min(each, total - from), 0, EDGE).at(.5, .4, 1.25).let { o -> o.copy(keys = Keys.write(listOf(Key(0.0, y = .3, alpha = 0.0, ease = "cubeout"), Key(.7), Key(o.duration, y = -.02, scale = 1.04)))) }
                    words += say(word(title, k), from + .3, min(each, total - from) - .3, 150, .2, .14, "fade", "#E5202B") } }
                over += cut(me, 0.0, total, 1, EDGE)
            }
            // andhere me insaan, tirchhi patti khulti hai, naam uske peechhe
            "hero" -> {
                clips = pieces.map { p -> ready(p, 3.2).let { c -> c.copy(mask = opens(p, -14.0, Triple(0.0, 0.0, ""), Triple(.5, 0.0, "cubeout"), Triple(.9, .2, ""), Triple(1.5, .24, "cubein"), Triple(2.0, 1.0, ""))) } }
                val at = starts(clips); pieces.forEachIndexed { k, p -> over += cut(p, at[k], clips[k].duration, k % 2, EDGE).copy(animIn = "zoomfade", animSeconds = .4)
                    words += say(word(title, k), at[k] + .5, clips[k].duration - .5, 330, .5, .3, "zin", under = true) }
            }
            // kone me kata insaan, peechhe badalti tasveerein, har ek par ek bol
            "lyrics" -> {
                clips = rest.mapIndexed { k, p -> ready(p, 2.2).copy(motion = if (k % 2 == 0) "in" else "out", transition = if (k == 0) "" else "blurfocus", transitionSeconds = .4) }
                val at = starts(clips); over += cut(me, 0.0, clips.sumOf { it.duration }, 0, EDGE).at(.29, .72, .6)
                clips.forEachIndexed { k, c -> words += say(word(title, k), at[k] + .15, c.duration - .15, 170, .7, .64, listOf("zin", "fl", "fr")[k % 3], if (k % 2 == 0) "white" else "#35E6FF") }
            }
            // kaale par sirf insaan, phir poora drishya khulta hai
            "pop" -> {
                clips = pieces.mapIndexed { k, p -> ready(p, 2.8).copy(mask = opens(p, if (k % 2 == 0) 0.0 else 90.0, Triple(0.0, 0.0, ""), Triple(.7, 0.0, "cubein"), Triple(1.1, 1.0, ""))) }
                val at = starts(clips); pieces.forEachIndexed { k, p -> over += cut(p, at[k], min(1.4, clips[k].duration), k % 2).copy(animIn = "rise", animSeconds = .45) }
                fx = at.map { Fx("zoombeat", r(it + .75), Velocity.HIT, .7, all = true) }
            }
            // wahi insaan do baar: peechhe bada aur halka, aage asli
            "twice" -> {
                clips = pieces.mapIndexed { k, p -> ready(p, 3.0).copy(transition = if (k == 0) "" else "dissolve", transitionSeconds = .4) }
                val at = starts(clips); pieces.forEachIndexed { k, p -> val d = clips[k].duration
                    over += cut(p, at[k], d, 2 * (k % 2)).at(.5, .36, 1.45).let { o -> o.copy(opacity = .6, keys = Keys.write(listOf(Key(0.0, y = .22, scale = .75, alpha = 0.0, ease = "cubeout"), Key(min(.8, d / 2)), Key(o.duration, scale = 1.05)))) }
                    over += cut(p, at[k], d, 2 * (k % 2) + 1) }
            }
            // 3D deewar par chalti tasveerein, neeche paani me parchhai, aage insaan
            "wall" -> {
                clips = rest.mapIndexed { k, p -> ready(p, 2.2).copy(transition = if (k == 0) "" else "slide", transitionSeconds = .6) }; val total = clips.sumOf { it.duration }
                fx = listOf(Fx("wall3d", 0.0, r(total)), Fx("waterfloor", 0.0, r(total)))
                over += cut(me, 0.0, total, 0, EDGE).at(.26, .7, .62).copy(animIn = "leftfade", animSeconds = .5)
            }
            // laal patti par chhoti tasveerein, aage insaan
            "ribbon" -> {
                clips = listOf(ready(me, max(4.5, 1.6 + rest.size * .35 + 1.5))); val total = clips[0].duration
                over += whole(me, .5, total - .5, 0).let { it.copy(filter = Filters.RIBBON, mask = onPicture(mask("rectangle", .5, .5, 1.0, high * .24), me.shape.toDouble(), frame), animIn = "wiperight", animSeconds = .4) }
                val spots = listOf(.14, .86, .38, .62); val box = .22 / (.2 * high)   // chhoti tasveer: patti se thodi chhoti
                rest.take(spots.size).forEachIndexed { k, p -> val from = min(.95 + k * .35, total - 1); over += whole(p, from, total - from, 1 + k).at(spots[k], .5, .22)
                    .copy(crop = cover(p.shape.toDouble(), box), filter = "crimson", animIn = "zoomup", animSeconds = .25) }
                over += cut(me, 0.0, total, 6, EDGE)
            }
            // har tasveer par ek bada shabd, insaan ke peechhe
            "wordbehind" -> {
                clips = pieces.mapIndexed { k, p -> ready(p, 2.2).copy(transition = if (k == 0) "" else "blurshock", transitionSeconds = .3) }
                val at = starts(clips); pieces.forEachIndexed { k, p -> over += cut(p, at[k], clips[k].duration, k % 2)
                    words += say(word(title, k), at[k] + .2, clips[k].duration - .2, 380, .5, .34, listOf("zin", "fl", "zout", "fr")[k % 4], under = true) }
            }
            // drishya band hokar sirf cheez bachti hai, phir wapas khulta hai
            else -> {
                clips = pieces.map { p -> ready(p, 3.6).let { c -> val d = c.duration; c.copy(mask = opens(p, 0.0, Triple(0.0, 1.0, ""), Triple(d * .15, 1.0, "cubein"), Triple(d * .32, 0.0, ""), Triple(d * .7, 0.0, "cubeout"), Triple(d * .88, 1.0, ""))) } }
                val at = starts(clips); pieces.forEachIndexed { k, p -> over += cut(p, at[k], clips[k].duration, k % 2) }
            }
        }
        return base.copy(clips = clips, overlays = over, words = words.filterNotNull(), fx = fx)
    }

    /** Beech se khulti patti: `from` unchai se poore frame tak, `seconds` me. `full` = poora frame dhakne wali unchai. */
    private fun opening(from: Double, seconds: Double, turn: Double, full: Double): String {
        val shut = Mask("mirror", h = from, w = .6, turn = turn); val part = full * .35
        return listOf(Triple(0.0, from, "cubeout"), Triple(seconds * .35, part, ""), Triple(seconds * .55, part * 1.12, "cubein"), Triple(seconds, full * 1.02, ""))
            .fold(shut.write()) { all, (t, h, ease) -> MaskKeys.add(all, t, shut.copy(h = h), ease) }
    }
}

package org.droidhubworld.timeline.model

/**
 * Video ka cover: `at` wale pal ki poori tasveer (overlay, text, effect samet) ya `photo`, upar chaho to `words`.
 * `image` = bani hui tasveer (yahi timeline ke dabbe me, gallery me, aur `show` ho to video ke pehle `Covers.SECONDS` me); khali = cover nahi.
 */
data class Cover(val image: String = "", val at: Double = 0.0, val photo: String = "", val words: List<TextItem> = emptyList(), val show: Boolean = true)

object Covers {
    /** Export me itni der sabse upar: baaki video aur aawaz apni jagah se nahi khiskti. */
    const val SECONDS = .1
    private const val BEFORE = 2.0; private const val AFTER = 1.1
    /** Text pehle se aa chuka aur ja nahi raha dikhe. */
    private const val LONG = 10.0

    /** Timeline ke upar cover ki photo aur text (`shape` = photo ki chaudai / unchai): preview aur banana dono isi se. */
    fun dress(t: Timeline, c: Cover, shape: Float): Timeline {
        val frame = if (t.format == "16:9") 16.0 / 9 else 9.0 / 16; val total = t.totalSeconds
        val photo = if (c.photo.isEmpty()) null else Overlay(c.photo, -LONG, total + 2 * LONG, x = .5, y = .5, width = maxOf(1.0, shape / frame), lane = (TimelineModel.overlayLanes(t.overlays).maxOrNull() ?: -1) + 1)
        val under = if (photo == null) t else t.copy(overlays = t.overlays.zip(TimelineModel.overlayLanes(t.overlays)) { o, l -> o.copy(lane = l) } + photo, words = emptyList(), captions = emptyList(), fx = emptyList(), clips = t.clips.map { it.copy(texts = emptyList()) })
        val group = if (c.words.size > 1) "cover" else ""
        return under.copy(words = under.words + c.words.map { TextBlock(it.styled { l -> l.copy(loop = "", under = false) }, -LONG, total + 2 * LONG, 99, group) })
    }

    /** Sirf us pal ke aas-paas ka hissa (jaldi bane), aur us me wo pal kahan. Harkat apne asli waqt par rahe, isliye cheezon ka shuru 0 se pehle bhi ho sakta hai. */
    fun part(t: Timeline, at: Double): Pair<Timeline, Double> {
        val spot = at.coerceIn(0.0, maxOf(0.0, t.totalSeconds - .04))
        var now = TimelineModel.split(t, TimelineModel.round1(spot + AFTER)); if (spot - BEFORE > TimelineModel.MIN) now = TimelineModel.split(now, TimelineModel.round1(spot - BEFORE))
        val starts = TimelineModel.starts(now)
        val first = starts.indexOfLast { it <= maxOf(0.0, spot - BEFORE) + .051 }.coerceAtLeast(0); val last = starts.indexOfLast { it < spot + AFTER - .051 }.coerceAtLeast(first)
        val from = starts[first]; val to = starts[last] + now.clips[last].duration
        fun inside(start: Double, length: Double) = start < to && start + length > from
        val s = ExportSettings.parse(t.export)
        return now.copy(clips = now.clips.subList(first, last + 1).mapIndexed { i, c -> if (i == 0) c.copy(transition = "") else c },
            overlays = now.overlays.filter { inside(it.start, it.duration) }.map { it.copy(start = it.start - from) }, words = now.words.filter { inside(it.start, it.duration) }.map { it.copy(start = it.start - from) },
            fx = now.fx.filter { inside(it.start, it.duration) }.map { it.copy(start = it.start - from) }, captions = now.captions.filter { inside(it.start, it.end - it.start) }.map { it.copy(start = it.start - from, end = it.end - from) },
            voices = emptyList(), music = null, markers = emptyList(), markerNames = emptyMap(), limiter = false, cover = null,
            export = s.copy(watermark = false, kind = "mp4", codec = "h264", audio = true, gpu = false, fps = 30, bitrate = maxOf(24, s.bitrate)).encode()) to spot - from
    }
}

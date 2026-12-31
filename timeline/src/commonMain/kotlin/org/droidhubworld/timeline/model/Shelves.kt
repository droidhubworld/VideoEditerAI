package org.droidhubworld.timeline.model

/** Library ke chips: kaun si cheez kis khane me. Pehla chip "All" yahan nahi. */
object Shelves {
    /** Trending, Cinematic, Glitch, Blur, Light, Retro. */
    val EFFECTS: List<Set<String>> = listOf(
        setOf("in", "shake", "flash", "vhs", "prism", "leak", "ghost", "retrotv"),
        setOf("in", "out", "left", "right", "up", "down", "teal", "nostalgia", "flare", "leak", "oldfilm"),
        setOf("vhs", "retrotv", "glasses3d", "prism", "torn", "shake", "xray"),
        setOf("blur", "edgeblur", "aura", "glass", "ghost", "stretch"),
        setOf("flash", "leak", "flare", "aura", "night", "infrared", "vivid"),
        setOf("oldfilm", "filmcut", "nostalgia", "vhs", "retrotv", "crumpled", "torn"),
    )

    private val FADE = listOf("dissolve", "fade", "smooth", "afterimage", "cinematic", "ambient", "crossfade", "lightburst", "filmburn", "exposure", "celflame")
    private val SLIDE = listOf("wipe", "slide", "slidefade", "sliding", "whippan", "diag", "circle", "radial", "diamond", "venetian", "rubber", "eraser", "split", "collage", "grid", "double", "hips")
    private val ZOOM = listOf("zoom", "tunnelzoom", "dynamic", "camera", "cinematic", "ambient")
    private val GLITCH = listOf("tvglitch", "pixels", "os95", "tear", "snapcut")

    /** 0 fade, 1 slide, 2 zoom, 3 glitch. Kai khanon me ho sakta hai; kahin nahi to sirf "All" me. */
    fun transition(id: String, group: Int): Boolean {
        // "slidefade" saath-saath dono: rang me bhi badalta hai aur khisakta bhi
        if (group == 0 && id.startsWith("slidefade")) return true
        return listOf(FADE, SLIDE, ZOOM, GLITCH)[group].any(id::startsWith)
    }

    /** Vlog, Arrows, Emojis, Bells/Sub, Shapes, Cute. */
    val STICKERS: List<Set<String>> = listOf(
        setOf("subscribe", "like", "share", "bell", "namaste", "wow", "thanks", "morning", "clap"),
        setOf("arrow", "share"),
        Stickers.all.filter { it.kind == StickerKind.EMOJI }.map { it.id }.toSet(),
        setOf("subscribe", "bell", "like"),
        setOf("star_big", "sparkles", "heartbeat", "crown"),
        setOf("heartbeat", "sparkles", "crown", "love", "smile", "party", "birthday", "confetti"),
    )

    /** Kaun se chip me is kism ka kuchh hai (khali chip mat dikhao). */
    fun stickerGroups(kind: StickerKind) = STICKERS.indices.filter { g -> Stickers.all.any { it.kind == kind && it.id in STICKERS[g] } }

    /** Voice Change, Acoustic, Sci-Fi. */
    val VOICES: List<Set<String>> = listOf(setOf("high", "helium", "monster", "deep", "ghost"), setOf("echo", "cave", "phone", "megaphone"), setOf("alien", "robot"))

    /** App ke sound effect: Whoosh, Click, Transition, Pop, Impact. */
    val SOUNDS = listOf("whoosh", "click", "transition", "pop", "impact")
    /** Sirf phone par: naye samooh (`Prop.SOUND_KINDS` ke kram me), `scripts/sounds_more.py`, `sounds_more2.py`. Computer ki soochi waisi hi. */
    val SOUNDS_MORE = listOf("jugnu", "funny", "desi", "love", "beat", "action", "scary", "animal", "city", "alert", "nature")
}

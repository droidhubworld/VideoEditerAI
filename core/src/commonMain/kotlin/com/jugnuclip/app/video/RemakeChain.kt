package com.jugnuclip.app.video

/** Editor ke `Remake.how` -> ffmpeg. Server aur phone dono yahi lete hain ("reverse" ka apna raasta hai: tukdon me). */
object RemakeChain {
    /** Tasveer ka filter; null = ye kaam tasveer ka nahi. `quick` (phone): Stabilize ki mota-moti khoj, 8 guna tez, kampan lagbhag utna hi ghatta hai. */
    fun filter(how: String, quick: Boolean = false): String? = when (how.substringBefore(':')) {
        // kinare ka hilta hissa 6% kaat kar chhupa
        "steady" -> "deshake=rx=32:ry=32${if (quick) ":search=less:blocksize=32" else ""}:edge=mirror,crop=trunc(iw*0.94/2)*2:trunc(ih*0.94/2)*2"
        // "smooth:90" = har cheez ki chaal dekh kar beech ke frame; "smooth:90:fast" = do frame ka mel, kai guna jaldi
        "smooth" -> how.split(':').let { p -> "minterpolate=fps=${(p.getOrNull(1)?.toIntOrNull() ?: 60).coerceIn(30, 240)}:" + if (p.getOrNull(2) == "fast") "mi_mode=blend" else "mi_mode=mci:mc_mode=aobmc:me_mode=bidir:vsbmc=1" }
        else -> null
    }

    /** Sirf aawaz: (file ka ant, codec ke option); null = anjaan. */
    fun sound(how: String): Pair<String, List<String>>? = when (how) {
        "audio:aac" -> "m4a" to listOf("-c:a", "aac", "-b:a", "192k", "-f", "mp4")
        "audio:mp3" -> "mp3" to listOf("-c:a", "libmp3lame", "-b:a", "256k", "-f", "mp3")
        "audio:wav" -> "wav" to listOf("-c:a", "pcm_s16le", "-f", "wav")
        else -> null
    }

    /** Is kaam ke liye ffmpeg me kya hona chahiye (phone ka ffmpeg chhota hai). */
    fun needs(how: String): String = when (how) { "audio:mp3" -> "libmp3lame"; "audio:wav" -> "pcm_s16le"; "audio:aac" -> "aac"; else -> filter(how)?.substringBefore('=').orEmpty() }
}

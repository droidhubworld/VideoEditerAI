package org.droidhubworld.timeline.model

/**
 * Clip / voiceover ki aawaz par kya laga hai, comma se: "clean:40,deep,eq:2:0:4:5:3,tempo:1.5".
 * Asli file `original` me rehti hai; har badlav usi se naye sire se banta hai. (ffmpeg chain: core ka `AudioChain`.)
 */
object AudioFx {
    const val CLEAN = "clean"
    const val STRENGTH = 65   // noise reduction ka aam star ("clean")
    val VOICES = listOf("alien", "high", "ghost", "helium", "monster", "robot", "deep", "echo", "phone", "cave", "megaphone")

    data class Fx(
        val clean: Int? = null,   // null = band, warna 0..100
        val voice: String = "",
        val pitch: Int = 0,       // -12..12 semitone
        val mix: Int = 100,       // voice / pitch kitna
        val dehum: Boolean = false, val enhance: Boolean = false, val lowcut: Boolean = false,
        val eq: List<Int> = FLAT, // 60, 250, 1k, 4k, 16k Hz, dB
        val tempo: Double = 1.0,
        val highpass: Int = HIGHPASS,   // safai ke saath itne Hz se neeche ka shor kate (40..200)
        val dereverb: Boolean = false,   // goonj kam
        val tape: Boolean = false,       // raftaar ke saath sur bhi badle
        val isolate: Boolean = false,    // sirf beech ki bolne wali aawaz
        val formant: Int = 0,            // -6..6: gala chhota / bada, sur wahi
        val tune: Boolean = false,       // sur sabse paas ke swar par
    ) {
        fun write() = listOfNotNull(
            clean?.let { if (it == STRENGTH) CLEAN else "$CLEAN:$it" }, voice.takeIf { it in VOICES },
            "pitch:$pitch".takeIf { pitch != 0 }, "mix:$mix".takeIf { mix < 100 && (voice in VOICES || pitch != 0) },
            "dehum".takeIf { dehum }, "enhance".takeIf { enhance }, "lowcut".takeIf { lowcut }, "dereverb".takeIf { dereverb }, "isolate".takeIf { isolate }, "formant:$formant".takeIf { formant != 0 }, "tune".takeIf { tune }, "tape".takeIf { tape && tempo != 1.0 },
            ("eq:" + eq.joinToString(":")).takeIf { eq != FLAT }, "tempo:$tempo".takeIf { tempo != 1.0 },
            "hp:$highpass".takeIf { clean != null && highpass != HIGHPASS },
        ).joinToString(",")
    }

    const val HIGHPASS = 80
    val FLAT = listOf(0, 0, 0, 0, 0)
    /** Flat, Podcast, Bass, Treble, Warm. */
    val EQ_PRESETS = listOf(FLAT, listOf(-2, -1, 3, 4, 1), listOf(6, 3, 0, 0, 0), listOf(0, 0, 1, 4, 5), listOf(3, 2, 0, -2, -3))

    /** Purane data me `original` bhara aur `effects` khali = sirf cleanup. */
    fun parts(original: String, effects: String) = if (original.isNotEmpty() && effects.isEmpty()) listOf(CLEAN) else effects.split(',').filter { it.isNotEmpty() }

    fun parse(original: String, effects: String): Fx {
        val tokens = parts(original, effects)
        fun arg(name: String) = tokens.firstOrNull { it == name || it.startsWith("$name:") }?.substringAfter(':', "")
        return Fx(
            clean = arg(CLEAN)?.let { it.toIntOrNull()?.coerceIn(0, 100) ?: STRENGTH }, voice = tokens.firstOrNull { it in VOICES }.orEmpty(),
            pitch = arg("pitch")?.toIntOrNull()?.coerceIn(-12, 12) ?: 0, mix = arg("mix")?.toIntOrNull()?.coerceIn(0, 100) ?: 100,
            dehum = arg("dehum") != null, enhance = arg("enhance") != null, lowcut = arg("lowcut") != null, dereverb = arg("dereverb") != null, isolate = arg("isolate") != null, formant = arg("formant")?.toIntOrNull()?.coerceIn(-6, 6) ?: 0, tune = arg("tune") != null, tape = arg("tape") != null,
            eq = arg("eq")?.split(':')?.mapNotNull { it.toIntOrNull()?.coerceIn(-12, 12) }?.takeIf { it.size == FLAT.size } ?: FLAT,
            tempo = arg("tempo")?.toDoubleOrNull()?.coerceIn(0.5, 2.0) ?: 1.0,
            highpass = arg("hp")?.toIntOrNull()?.coerceIn(40, 200) ?: HIGHPASS,
        )
    }

    fun clean(original: String, effects: String) = parse(original, effects).clean != null
    fun voice(original: String, effects: String) = parse(original, effects).voice
}

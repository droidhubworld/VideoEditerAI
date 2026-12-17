package org.droidhubworld.timeline.model

/**
 * Clip / voiceover ki aawaz par kya laga hai: "clean" (shor kam) aur/ya ek voice effect, comma se: "clean,deep".
 * Asli file `original` me rehti hai; har badlav usi se naye sire se banta hai.
 */
object AudioFx {
    const val CLEAN = "clean"
    val VOICES = listOf("alien", "high", "ghost", "helium", "monster", "robot", "deep", "echo", "phone", "cave")

    /** Purane data me `original` bhara aur `effects` khali = sirf cleanup. */
    fun parts(original: String, effects: String) = if (original.isNotEmpty() && effects.isEmpty()) listOf(CLEAN) else effects.split(',').filter { it.isNotEmpty() }
    fun clean(original: String, effects: String) = CLEAN in parts(original, effects)
    fun voice(original: String, effects: String) = parts(original, effects).firstOrNull { it in VOICES }.orEmpty()
    fun join(clean: Boolean, voice: String) = listOfNotNull(CLEAN.takeIf { clean }, voice.takeIf { it in VOICES }).joinToString(",")
}

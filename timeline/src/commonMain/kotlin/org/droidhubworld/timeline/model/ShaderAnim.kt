package org.droidhubworld.timeline.model

/**
 * Mudkar khulna (Unfold) aur roshni / glitch wali animation: pixel shader se (`AnimExtra.kt`), main video aur overlay dono par. `FxPass.kind` = `kind(id)`,
 * `mix` = kitna khula (0..1). makereel.py ka code isi se banta hai.
 */
object ShaderAnim {
    val UNFOLD = listOf("unfold", "unfoldv", "corner", "hankie", "prism", "cube", "floppy", "paper")
    val LIGHT = listOf("flashshake", "electric", "blurflicker", "retrofade", "radiantflash", "sunsetflare", "lensfocus", "fragment")
    /** `AnimExtra.kt` ke, `ANIM_FIRST` se isi kram me. Naye ant me; phir `scripts/fx_to_python.py`. */
    val MORE = listOf("zoomflip", "darknessfall", "darkfuzz", "flashout", "eyeout", "dazzleflash", "fold", "lightsdim", "turbulence", "denial", "paleout",
        "jammedshutter", "quakingflash", "dimension", "slidingshaft", "curselifted", "smokedevelop", "smokediffuse", "heartpetals", "bouncyunfold", "sakura")
    /** `MORE` popup ke kis samooh me (baaki roshni / glitch me). */
    val FOLDS = listOf("zoomflip", "fold", "dimension", "bouncyunfold"); val MASKS = listOf("jammedshutter", "slidingshaft", "heartpetals"); val SMOKES = listOf("curselifted", "smokedevelop", "smokediffuse", "sakura")
    /** Naam ki soochi (`Prop.ANIM_NAMES`) inhi ki; `AnimPro` apne naam khud rakhta hai. */
    val NAMED = UNFOLD + LIGHT + MORE
    val IDS = NAMED + AnimPro.IDS
    /** Shader me kram: `MORE`, phir purane (unke naam pehle se bane the). */
    fun kind(id: String) = if (AnimPro.has(id)) org.droidhubworld.timeline.preview.ANIM_PRO_FIRST + AnimPro.index(id) else org.droidhubworld.timeline.preview.ANIM_FIRST + (MORE + UNFOLD + LIGHT).indexOf(id)

    /** null = is pal poora khula hai. */
    fun at(animIn: String, animOut: String, t: Double, duration: Double, animSeconds: Double = ClipAnim.SECONDS): FxPass? {
        if (animIn !in IDS && animOut !in IDS) return null
        val long = ClipAnim.seconds(duration, animSeconds).coerceAtLeast(.01)
        fun pass(id: String, x: Double) = FxPass(kind(id), t.toFloat(), (x / long).coerceIn(0.0, 1.0).toFloat())
        return if (animIn in IDS && t < long) pass(animIn, t) else if (animOut in IDS && duration - t < long) pass(animOut, duration - t) else null
    }
}

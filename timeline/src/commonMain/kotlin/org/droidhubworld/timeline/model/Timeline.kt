package org.droidhubworld.timeline.model

/**
 * Editor ka apna model. Clips ek ke baad ek chalte hain (shuru = pehle walon ki duration ka jod).
 * `extra` host ka apna data hai: library use padhti nahi, bas edit ke saath saath rakhti hai.
 */
data class TextItem(
    val text: String = "", val color: String = "white", val anim: String = "zin", val size: Int = 110,
    val extra: Any? = null,
    val look: String = "",   // `TextLook`: Text Inspector (font, rekha, jagah, harkat); khali = purana seedha roop
)

data class Clip(
    /** Video/photo ka naam ya path; asli path host batata hai. */
    val source: String = "", val start: Double = 0.0, val speed: Double = 1.0,
    /** Effect. Nayi clip par kuchh nahi; Text to Reel jaise tool apna khud dete hain. */
    val motion: String = "none", val duration: Double = 3.0, val texts: List<TextItem> = emptyList(),
    val extra: Any? = null,
    /** Clip ki apni aawaz 0..1. */
    val volume: Double = 1.0,
    /** `Filters.IDS` me se; khali = koi nahi. */
    val filter: String = "",
    /** Pichhli clip se is clip me aane ka tareeka (`Transitions.IDS`); khali = seedha cut. */
    val transition: String = "", val transitionSeconds: Double = 0.5,
    /** Ghadi ki disha me 0/90/180/270; ghumane ke baad frame bharta hai. */
    val rotate: Int = 0,
    /** 0..1; kaale parde par. */
    val opacity: Double = 1.0,
    /** Crop: kitna bada karke (1 = poora) aur kaunsa hissa (0..1, 0.5 = beech). */
    val zoom: Double = 1.0, val panX: Double = 0.5, val panY: Double = 0.5,
    /** Rang sudhaar: `Adjust.IDS` -> -1..1 (sharpen, vignette 0..1); jo nahi hai wo 0. */
    val adjust: Map<String, Double> = emptyMap(),
    /** Clip ke shuru / ant ki harkat (`ClipAnim.IDS`). */
    val animIn: String = "", val animOut: String = "",
    /** Audio cleanup laga ho to asli file (`source` saaf wali hai); khali = nahi laga. */
    val original: String = "",
    /** `AudioFx`: aawaz par kya laga hai. */
    val effects: String = "",
    /** Crop screen ka dabba; laga ho to kata hissa frame me poora baithta hai (kinare kaale). */
    val crop: CropRect? = null,
    /** `ChromaKey` ("00b140:81"); khali = background waisa hi. */
    val chroma: String = "",
    val fadeIn: Double = 0.0, val fadeOut: Double = 0.0,   // `Loudness`
    /** `SpeedCurve`; khali = ek hi speed. */
    val curve: String = "",
    val mask: String = "",   // `Mask`
    val keys: String = "",   // `Keys` (keyframe)
    /** Mute karne se pehle ki awaaz (unmute par wahi lautti hai); 0 = koi nahi. */
    val preMute: Double = 0.0,
    val place: String = "",   // `Place`: azaad jagah, ghumav, palat
    val grade: String = "",   // `Grade`: curves aur rang ke pahiye
    val off: Boolean = false,   // `shown`: Inspector OFF
    val strength: Double = 1.0,   // effect (`motion`) kitna, 0..1
    val ease: String = "",   // transition ki chaal (`Ease`)
    val preset: String = "",   // `PresetMark`: kaunsa preset laga hai, kitna
    /** Sirf ek cheez band (yaad rehti hai): `Rest`. */
    val rest: String = "",
    val sound: String = "",   // `SoundTune`
    val animSeconds: Double = ClipAnim.SECONDS,   // aane / jaane ki animation kitni lambi
    val transitionAt: String = "",   // kataav ke kis taraf: "" dono, "start" baad me, "end" pehle
    val lut: String = "",   // `Lut`: .cube file ka path
    val remade: String = "",   // `Remake`: is clip se bani nayi file (sthir, narm slow motion) aur wapas jaane ka raasta
    val follow: String = "",   // `Follow`: frame chehre ke saath chale
    val under: String = "",   // `PresetMark`: preset lagne se pehle ki apni setting
)

/**
 * Video ke upar rakhi tasveer. Samay timeline ka (clips se bandha nahi). Jagah frame ke hisse me:
 * `x`, `y` beech ka bindu, `width` chaudai; unchai tasveer ke anupaat se.
 */
data class Overlay(
    val source: String, val start: Double = 0.0, val duration: Double = 3.0,
    val x: Double = 0.5, val y: Double = 0.5, val width: Double = 0.5,
    val extra: Any? = null,
    val lane: Int = 0,   // timeline par patti (0 = neeche); upar wali patti video par bhi upar
    val hidden: Boolean = false,   // patti ki aankh band: preview aur final video dono me nahi
    val opacity: Double = 1.0,
    val filter: String = "",
    val adjust: Map<String, Double> = emptyMap(),   // `Adjust.DETAIL` wale tasveer par nahi lagte
    val animIn: String = "", val animOut: String = "",
    /** Crop: dabba wahi rehta hai, andar tasveer ka `1 / zoom` hissa; `panX`/`panY` kaunsa. */
    val zoom: Double = 1.0, val panX: Double = 0.5, val panY: Double = 0.5,
    /** Effects: "" / in / out / left / right. */
    val motion: String = "",
    // ---- sirf video overlay ----
    val from: Double = 0.0,   // file me kahan se
    val total: Double = 0.0,  // file kitni lambi hai; 0 = pata nahi
    val speed: Double = 1.0, val volume: Double = 1.0,
    val original: String = "", val effects: String = "",   // aawaz: `Clip` jaisa hi
    val crop: CropRect? = null,
    val chroma: String = "",   // `Clip.chroma` jaisa
    val fadeIn: Double = 0.0, val fadeOut: Double = 0.0,   // `Loudness`
    val curve: String = "",   // `SpeedCurve` (Voice me sirf export: video overlay ki aawaz)
    val mask: String = "",   // `Mask`
    val keys: String = "",   // `Keys` (keyframe)
    val preMute: Double = 0.0,   // `Clip.preMute` jaisa
    val locked: Boolean = false,   // `Locks`
    val place: String = "",   // `Place`: sirf ghumav aur palat (jagah `x`, `y`)
    val off: Boolean = false,   // `shown`: Inspector OFF
    val strength: Double = 1.0, val preset: String = "", val rest: String = "",   // `Clip` jaise hi
    val blend: String = "",   // `Blend`: neeche ki tasveer se kaise mile
    val sound: String = "",   // `SoundTune`
    val animSeconds: Double = ClipAnim.SECONDS,   // `Clip` jaisa
    val remade: String = "",
    val under: String = "",   // `Clip.under` jaisa
    val grade: String = "",   // `Grade`: Graphs aur rang ke pahiye
) {
    fun shows(t: Double) = t >= start - 1e-6 && t < start + duration - 1e-6
}

/** Timeline ke upar record ki hui aawaz; samay timeline ka (clips se bandha nahi). */
data class Voice(
    val source: String, val start: Double = 0.0, val duration: Double = 1.0, val volume: Double = 1.0,
    val from: Double = 0.0,    // recording ke andar kahan se (split / baayan kinara chhota karne par
    val total: Double = 0.0,   // recording kitni lambi hai; 0 = abhi kaati nahi gayi
    val original: String = "",   // Audio cleanup laga ho to asli file
    val effects: String = "",    // `AudioFx`
    val speed: Double = 1.0,     // sirf export: video overlay ki aawaz
    val lane: Int = 0,           // voiceover ki patti (0 = video ke sabse paas)
    val fadeIn: Double = 0.0, val fadeOut: Double = 0.0,
    val fade: Int = 0,        // fade ki chaal: `Loudness.CURVES`
    val curve: String = "",   // `SpeedCurve` (Voice me sirf export: video overlay ki aawaz)
    val muted: Boolean = false,   // patti band: na preview me, na export me (volume jaisa ka taisa)
    val locked: Boolean = false,   // `Locks`
    val sound: String = "",   // `SoundTune` (`tape` sirf export: video overlay ki aawaz)
    val beats: String = "",   // `HandBeats`: haath se jode / hataye beat
) {
    val length get() = maxOf(total, from + duration)
    /** Jo file user ne jodi thi (`source` cleanup / effect wali copy ho sakti hai). */
    val file get() = original.ifEmpty { source }
}

data class Timeline(
    val format: String = "9:16", val music: String? = null, val clips: List<Clip> = emptyList(),
    val extra: Any? = null,
    val overlays: List<Overlay> = emptyList(),
    val captions: List<Caption> = emptyList(),
    val captionStyle: String = "",
    val voices: List<Voice> = emptyList(),
    val canvas: String = "",   // `CanvasBack`: "" kaala, "#RRGGBB", "blur:N"
    val export: String = "",   // `ExportSettings.encode()`; khali = default
    /** true = text / sticker / awaaz main track ke saath khiskte aur hatte hain; false = apni jagah rehte hain. */
    val linked: Boolean = true,
    /** Timeline par lagaye nishaan (second); desktop par "M". */
    val markers: List<Double> = emptyList(),
    /** Nishaan (chapter) ke naam: `Chapters.key(samay)` -> naam. */
    val markerNames: Map<String, String> = emptyMap(),
    val videoLocked: Boolean = false,   // `Locks`: mukhya video patti par tala (sirf desktop maanta hai)
    /** Media ke user ke diye naam (`source` -> naam); file ka naam nahi badalta. */
    val names: Map<String, String> = emptyMap(),
    /** Library me rakhi awaazein jo timeline par ho ya na ho: `source` -> "audio" / "music" / "sfx" (kis tab me). */
    val shelf: Map<String, String> = emptyMap(),
    /** Poore mix me achanak tez awaaz dabao. */
    val limiter: Boolean = false,
    /** Kis tool se bani: "beat" = gaane par reel (`BeatReel`), uske Replace me di hui video ke aur pal milte hain. Khali = aam project. */
    val made: String = "",
    /** Kaun si pattiyan chhupi hain (`Rows`): preview aur final video dono me nahi. */
    val hiddenRows: String = "",
    /** `Multicam`: camere ki file -> pehli se kitne second aage. */
    val cams: Map<String, Double> = emptyMap(),
    val fx: List<Fx> = emptyList(),   // Effects ki apni patti
    val words: List<TextBlock> = emptyList(),   // text apni patti par (`Words`)
    val cover: Cover? = null,
) {
    val totalSeconds get() = clips.sumOf { it.duration }
}

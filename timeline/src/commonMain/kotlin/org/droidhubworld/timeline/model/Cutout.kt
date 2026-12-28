package org.droidhubworld.timeline.model

import kotlin.math.roundToInt

/**
 * Cut out (AI se background hatana). `Clip.chroma` / `Overlay.chroma` = "cut". Mask ek hi baar bante hain aur video ke
 * paas `.cutout8/<file ka naam>/00012.png` me rahte hain (alpha = aadmi), `FPS` mask ek second me; tasveer ka bas 00000.
 * Android (`CutoutMaker`) aur desktop (`Tools/cutout.py`) yahi jagah aur ginti maante hain.
 */
object Cutout {
    const val MODE = "cut"
    const val FPS = 8   // 15 se kam: mask kam banne se export lagbhag aadha samay; beech ke frame ko paas ka mask
    private val PHOTOS = setOf("jpg", "jpeg", "png", "webp", "bmp", "gif", "heic")

    /**
     * Brush se chuni cheez ke mask: `chroma` = "cut:<nishaan>", folder `.cutout8/<file ka naam>@<nishaan>`. Mask wale har kaam ko `source` ka
     * raasta do (asli file nahi): baaki sab (`folder`, `index`, `file`) usi se sahi jagah pahunchta hai.
     */
    private const val CUSTOM = "cut:"
    private val MARK = Regex("@c[0-9a-f]{8}$")
    fun custom(mark: String) = CUSTOM + mark
    fun isCustom(chroma: String) = chroma.startsWith(CUSTOM)
    fun on(chroma: String?) = chroma != null && (base(chroma) == MODE || isCustom(chroma))
    fun source(path: String, chroma: String?) = if (chroma == null || !on(chroma)) path
        else path + (if (isCustom(chroma)) "@" + base(chroma).removePrefix(CUSTOM) else "") + stroke(chroma)?.let { STROKE + it.write() }.orEmpty()
    fun newMark() = "c" + kotlin.random.Random.nextInt().toUInt().toString(16).padStart(8, '0')

    /**
     * Lakeer (`CutStroke`) `chroma` ke peechhe "#st:..." me. `source` ke raaste me bhi jati hai, taaki lakeer wale mask yaad me alag rahein;
     * file ke naam me nahi (`plain`).
     */
    private const val STROKE = "#st:"
    fun base(chroma: String) = chroma.substringBefore(STROKE)
    fun stroke(chromaOrSource: String?): CutStroke? = chromaOrSource?.substringAfter(STROKE, "")?.let(CutStroke::parse)
    fun stroked(chroma: String, stroke: CutStroke?) = base(chroma) + if (stroke == null || !on(chroma)) "" else STROKE + stroke.write()
    fun plain(source: String) = source.substringBefore(STROKE)

    fun isPhoto(path: String) = plain(path).replace(MARK, "").substringAfterLast('.').lowercase() in PHOTOS
    fun folder(path: String) = plain(path).substringBeforeLast('/') + "/.cutout8/" + plain(path).substringAfterLast('/')
    fun index(path: String, seconds: Double) = if (isPhoto(path)) 0 else maxOf(0, (seconds * FPS).roundToInt())
    fun name(index: Int) = index.toString().padStart(5, '0') + ".png"
    fun file(path: String, seconds: Double) = folder(path) + "/" + name(index(path, seconds))
}

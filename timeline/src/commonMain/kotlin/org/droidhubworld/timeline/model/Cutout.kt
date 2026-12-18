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

    fun isPhoto(path: String) = path.substringAfterLast('.').lowercase() in PHOTOS
    fun folder(path: String) = path.substringBeforeLast('/') + "/.cutout8/" + path.substringAfterLast('/')
    fun index(path: String, seconds: Double) = if (isPhoto(path)) 0 else maxOf(0, (seconds * FPS).roundToInt())
    fun name(index: Int) = index.toString().padStart(5, '0') + ".png"
    fun file(path: String, seconds: Double) = folder(path) + "/" + name(index(path, seconds))
}

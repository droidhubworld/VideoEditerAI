package org.droidhubworld.timeline.model

import org.droidhubworld.timeline.resources.Res
import org.jetbrains.compose.resources.ExperimentalResourceApi
import kotlin.math.floor

enum class StickerKind(val width: Double) { STICKER(0.45), GIF(0.6), EMOJI(0.25) }

data class Sticker(val id: String, val kind: StickerKind, val words: String) {
    val source get() = Stickers.PREFIX + id
}

/**
 * Editor ke apne animated sticker (scripts/make_stickers.py). Overlay ka `source` = "sticker:<id>".
 * Har ek 4x4 sprite sheet; frame overlay ke shuru se ginte hain — preview, phone export aur makereel.py me ek hi hisaab.
 */
object Stickers {
    const val PREFIX = "sticker:"
    const val COLUMNS = 4
    const val FRAMES = 16
    const val FPS = 12.0

    val all: List<Sticker> = listOf(
        "subscribe" to "subscribe button", "like" to "like thumb", "share" to "share arrow", "bell" to "bell notification", "sparkles" to "sparkle star shine",
        "fire" to "fire hot flame", "star_big" to "star gold rating", "arrow" to "arrow right pointer", "crown" to "crown king queen gold", "heartbeat" to "heart love beat",
    ).map { Sticker(it.first, StickerKind.STICKER, it.second) } + listOf(
        "namaste" to "namaste hello sunrise", "wow" to "wow amazing", "thanks" to "thank you heart", "confetti" to "congrats celebration party", "morning" to "good morning sun",
        "diwali" to "diwali festival diya lights", "clap" to "clap applause well done", "newyear" to "happy new year celebration", "loading" to "loading wait spinner", "rain" to "rain cloud monsoon weather", "birthday" to "birthday cake happy",
    ).map { Sticker(it.first, StickerKind.GIF, it.second) } + listOf(
        "smile" to "smile happy", "laugh" to "laugh cry joy lol", "love" to "love heart eyes", "cool" to "cool sunglasses", "cry" to "cry sad",
        "party" to "party celebrate hat", "angry" to "angry mad", "sleep" to "sleep tired zzz", "think" to "think hmm doubt", "surprised" to "surprised shock omg",
    ).map { Sticker(it.first, StickerKind.EMOJI, it.second) }

    fun isSticker(source: String) = source.startsWith(PREFIX)
    /** Overlay shuru hone ke `seconds` baad kaunsa frame. */
    fun frameAt(seconds: Double) = floor(seconds.coerceAtLeast(0.0) * FPS + 1e-6).toInt() % FRAMES

    @OptIn(ExperimentalResourceApi::class)
    suspend fun bytes(source: String): ByteArray = Res.readBytes("files/stickers/${source.removePrefix(PREFIX)}.png")
}

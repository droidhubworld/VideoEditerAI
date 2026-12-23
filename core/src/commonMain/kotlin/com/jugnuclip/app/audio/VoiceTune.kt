package com.jugnuclip.app.audio

import kotlin.math.*

/**
 * Bolne / gaane wali aawaz ka sur aur gala alag-alag badalna (PSOLA): har kampan ka chhota tukda utha kar nayi doori par rakho.
 * `formant` = gale ka naap (semitone; sur wahi), `tune` = sur sabse paas ke swar par. Ek waqt me ek hi aawaz (gaane ke baaje par nahi).
 */
object VoiceTune {
    private const val LOW = 70.0; private const val HIGH = 520.0

    fun formant(effects: String) = effects.split(',').firstOrNull { it.startsWith("formant:") }?.substringAfter(':')?.toIntOrNull()?.coerceIn(-6, 6) ?: 0
    fun tune(effects: String) = effects.split(',').any { it == "tune" }
    fun wanted(effects: String) = formant(effects) != 0 || tune(effects)

    /** Interleaved 16 bit -> wahi lambai. */
    fun run(sound: ShortArray, channels: Int, rate: Int, effects: String, progress: (Int) -> Unit = {}): ShortArray {
        val frames = sound.size / channels
        if (frames < rate / 10) return sound
        val mono = FloatArray(frames) { i -> var s = 0f; for (c in 0 until channels) s += sound[i * channels + c]; s / channels / 32768f }
        val hop = rate / 100
        val pitch = pitches(mono, rate, hop) { progress(it / 2) }
        val stretch = 2.0.pow(formant(effects) / 12.0); val tune = tune(effects)
        val sum = FloatArray(sound.size); val weight = FloatArray(frames)

        fun voiced(at: Int) = pitch[min(pitch.lastIndex, at / hop)]
        /** Is jagah ke paas sabse oonchi choti: har kampan ka ek hi bindu. */
        fun peak(at: Int, reach: Int): Int { var b = at.coerceIn(0, frames - 1); for (i in max(0, at - reach)..min(frames - 1, at + reach)) if (mono[i] > mono[b]) b = i; return b }
        var mark = 0          // asli aawaz ka bindu
        var next = 0
        var place = 0.0       // nayi aawaz me jagah
        var said = 0
        while (place < frames) {
            // asli me us jagah ke sabse paas ka bindu
            while (next <= place && next < frames) { mark = next; val f = voiced(mark); val p = if (f > 0) (rate / f).toInt() else hop; next = if (f > 0) max(mark + p / 2, peak(mark + p, p / 5)) else mark + p }
            val f = voiced(mark)
            val period = if (f > 0) rate / f else hop.toDouble()
            val from = if (next < frames && next - place < place - mark) next else mark
            val half = period.toInt()
            for (k in -half..half) {
                val to = (place + k).roundToInt(); if (to !in 0 until frames) continue
                val at = from + k * (if (f > 0) stretch else 1.0); val i = floor(at).toInt(); if (i < 0 || i + 1 >= frames) continue
                val u = (at - i).toFloat(); val w = (.5 + .5 * cos(PI * k / (half + 1))).toFloat()
                for (c in 0 until channels) sum[to * channels + c] += (sound[i * channels + c] * (1 - u) + sound[(i + 1) * channels + c] * u) * w
                weight[to] += w
            }
            place += if (f > 0 && tune) rate / nearest(f) else period
            val done = 50 + (place * 50 / frames).toInt(); if (done != said) { said = done; progress(min(99, done)) }
        }
        return ShortArray(sound.size) { i -> (sum[i] / max(.35f, weight[i / channels])).roundToInt().coerceIn(-32768, 32767).toShort() }
    }

    internal fun nearest(f: Double) = 440 * 2.0.pow((12 * log2(f / 440)).roundToInt() / 12.0)

    /** Har `hop` par sur (Hz); 0 = bina sur (s, sh, khamoshi). */
    internal fun pitches(x: FloatArray, rate: Int, hop: Int, progress: (Int) -> Unit = {}): DoubleArray {
        val cut = max(1, rate / 11025); val r = rate.toDouble() / cut
        val s = FloatArray(x.size / cut) { i -> var a = 0f; for (k in 0 until cut) a += x[i * cut + k]; a / cut }
        val least = (r / HIGH).toInt(); val most = (r / LOW).toInt(); val size = most * 2
        val out = DoubleArray(x.size / hop + 1)
        for (n in out.indices) {
            val at = n * hop / cut - size / 2
            if (at < 0 || at + size + most >= s.size) continue
            if (n % 200 == 0) progress(n * 100 / out.size)
            var power = 0.0; for (i in 0 until size) power += s[at + i] * s[at + i]
            if (power / size < 1e-5) continue
            val fit = DoubleArray(most + 1)
            var tail = 0.0; for (i in 0 until size) tail += s[at + least - 1 + i] * s[at + least - 1 + i]
            for (lag in least..most) {
                tail += s[at + lag + size - 1].let { it * it } - s[at + lag - 1].let { it * it }
                var a = 0.0; for (i in 0 until size) a += s[at + i] * s[at + lag + i]
                fit[lag] = 2 * a / (power + tail + 1e-9)
            }
            val top = fit.max(); if (top < .6) continue
            // sabse pehli achchhi choti: warna aadha sur pakad leta hai
            val lag = (least + 1 until most).firstOrNull { fit[it] >= top * .9 && fit[it] >= fit[it - 1] && fit[it] >= fit[it + 1] } ?: continue
            val a = fit[lag - 1]; val b = fit[lag]; val c = fit[lag + 1]; val d = a - 2 * b + c
            out[n] = r / (lag + if (abs(d) > 1e-9) (.5 * (a - c) / d).coerceIn(-.5, .5) else 0.0)
        }
        // akela uchhla hua sur hatao
        for (i in 1 until out.lastIndex) if (out[i] > 0 && out[i - 1] > 0 && out[i + 1] > 0 && abs(out[i] / out[i - 1] - 1) > .3 && abs(out[i] / out[i + 1] - 1) > .3) out[i] = (out[i - 1] + out[i + 1]) / 2
        return out
    }
}

/** Kachchi 16 bit aawaz ke aage lagne wala MOV ka sira (phone ka ffmpeg WAV nahi padhta, MOV padhta hai). Iske baad seedhe samples. */
fun pcmMovHead(frames: Int, channels: Int, rate: Int): ByteArray {
    fun int(v: Int, n: Int = 4) = ByteArray(n) { (v ushr (8 * (n - 1 - it))).toByte() }
    fun box(name: String, vararg parts: ByteArray): ByteArray { val body = parts.fold(ByteArray(0)) { a, b -> a + b }; return int(body.size + 8) + name.encodeToByteArray() + body }
    val none = ByteArray(0); val zero = int(0)
    val matrix = listOf(0x10000, 0, 0, 0, 0x10000, 0, 0, 0, 0x40000000).fold(none) { a, v -> a + int(v) }
    val bytes = frames * channels * 2
    val ftyp = box("ftyp", "qt  ".encodeToByteArray(), int(0x200), "qt  ".encodeToByteArray())
    fun moov(at: Int) = box("moov",
        box("mvhd", zero, zero, zero, int(rate), int(frames), int(0x10000), int(0x100, 2), ByteArray(10), matrix, ByteArray(24), int(2)),
        box("trak", box("tkhd", int(7), zero, zero, int(1), zero, int(frames), ByteArray(8), ByteArray(4), int(0x100, 2), ByteArray(2), matrix, zero, zero),
            box("mdia", box("mdhd", zero, zero, zero, int(rate), int(frames), ByteArray(4)), box("hdlr", zero, "mhlrsoun".encodeToByteArray(), ByteArray(12), byteArrayOf(0)),
                box("minf", box("smhd", ByteArray(8)), box("dinf", box("dref", zero, int(1), box("url ", int(1)))),
                    box("stbl", box("stsd", zero, int(1), box("sowt", ByteArray(6), int(1, 2), ByteArray(8), int(channels, 2), int(16, 2), ByteArray(4), int(rate shl 16))),
                        box("stts", zero, int(1), int(frames), int(1)), box("stsc", zero, int(1), int(1), int(frames), int(1)),
                        box("stsz", zero, int(channels * 2), int(frames)), box("stco", zero, int(1), int(at)))))))
    val size = ftyp.size + moov(0).size + 8
    return ftyp + moov(size) + int(bytes + 8) + "mdat".encodeToByteArray()
}

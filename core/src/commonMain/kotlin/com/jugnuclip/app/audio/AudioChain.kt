package com.jugnuclip.app.audio

import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * `AudioFx` ki likhawat ("clean:65,dehum,robot,eq:2:0:4:5:3,tempo:1.5") se ffmpeg ki `-af` chain.
 * Desktop server aur phone dono isi se banate hain. Sirf jaane hue naam aur seema me ank: bahar ka koi filter andar nahi jaata.
 */
object AudioChain {
    private val VOICE = mapOf(
        "alien" to "aresample=44100,asetrate=57330,aresample=44100,atempo=0.769231,aecho=0.8:0.9:6|13:0.7|0.5,aecho=0.8:0.8:35:0.35",
        "ghost" to "aresample=44100,afftfilt=real='hypot(re,im)*cos(random(0)*6.283)':imag='hypot(re,im)*sin(random(1)*6.283)':win_size=256:overlap=0.8,aecho=0.8:0.9:120|260:0.5|0.3,volume=2.5",
        "helium" to "aresample=44100,asetrate=70560,aresample=44100,atempo=0.625,highpass=f=250",
        "monster" to "aresample=44100,asetrate=28665,aresample=44100,atempo=1.538462,aecho=0.8:0.8:45:0.35,lowpass=f=3200,volume=1.4",
        "deep" to "aresample=44100,asetrate=35280,aresample=44100,atempo=1.25",
        "high" to "aresample=44100,asetrate=59535,aresample=44100,atempo=0.740741",
        "echo" to "aecho=0.8:0.85:180|360:0.45|0.25",
        "robot" to "aresample=44100,afftfilt=real='hypot(re,im)*cos(0)':imag='hypot(re,im)*sin(0)':win_size=512:overlap=0.75,volume=3.5",
        "phone" to "highpass=f=400,lowpass=f=3000,volume=1.6",
        // tez karke 16-bit me kaatna = bhonpu ki kharkharahat (phone ke ffmpeg me distortion ka filter nahi)
        "megaphone" to "highpass=f=600,lowpass=f=3400,volume=6,aresample=44100:osf=s16,aecho=0.8:0.7:18:0.3,volume=0.6",
        "cave" to "aecho=0.8:0.9:500|900:0.45|0.25",
    )
    /** Goonj kam: jo sur haal ki sabse tez awaaz ke 30% se dheema ho use utna hi aur dabao (dheemi recording par bhi barabar). */
    private const val DRY = "clip(hypot(re,im)/max(0.0001,st(0,max(ld(0)*0.999998,hypot(re,im)))*0.3),0.08,1)"
    /** Bolne wali aawaz aam taur par beech me (dono taraf ek jaisi) hoti hai: jo sur dono me ek jaisa nahi (gaana, bheed) use dabao, dono taraf beech wali do. */
    private const val SAME = "pow(clip(2*(real(b,0)*real(b,1)+imag(b,0)*imag(b,1))/(1e-9+real(b,0)*real(b,0)+imag(b,0)*imag(b,0)+real(b,1)*real(b,1)+imag(b,1)*imag(b,1)),0,1),4)"
    private const val ISOLATE = "aresample=44100,aformat=channel_layouts=stereo,afftfilt=real='(real(b,0)+real(b,1))/2*$SAME':imag='(imag(b,0)+imag(b,1))/2*$SAME':win_size=2048:overlap=0.75,highpass=f=110,lowpass=f=9000,afftdn=nr=18:nf=-32,volume=1.3"
    private val BANDS = listOf(60, 250, 1000, 4000, 16000)

    /** `tempo:x` (0.5..2); na ho to 1. */
    fun tempo(effects: String) = effects.split(',').firstOrNull { it.startsWith("tempo:") }?.substringAfter(':')?.toDoubleOrNull()?.coerceIn(0.5, 2.0) ?: 1.0

    private fun number(n: Double) = ((n * 1000).roundToInt() / 1000.0).toString()

    fun filter(effects: String): String {
        val tokens = effects.split(',').filter { it.isNotEmpty() }
        fun arg(name: String) = tokens.firstOrNull { it == name || it.startsWith("$name:") }?.let { it.substringAfter(':', "") }
        val out = mutableListOf<String>()
        if (arg("isolate") != null) out += ISOLATE
        if (arg("dehum") != null) out += listOf(50, 100, 150).map { "bandreject=f=$it:width_type=q:w=6" }
        arg("clean")?.let { s ->
            val nr = ((s.toIntOrNull()?.coerceIn(0, 100) ?: 65) * 20.0 / 65).coerceIn(1.0, 40.0)
            out += "highpass=f=${arg("hp")?.toIntOrNull()?.coerceIn(40, 200) ?: 80}"; out += "afftdn=nr=${number(nr)}:nf=-30"
        }
        // har sur ki dheemi poonchh (kamre ki goonj) dabao, bolne ka tez hissa waisa hi
        if (arg("dereverb") != null) out += "aresample=44100,afftfilt=real='re*$DRY':imag='im*$DRY':win_size=1024:overlap=0.75,volume=1.15"
        if (arg("lowcut") != null) out += "highpass=f=100"
        val voice = tokens.firstOrNull { it in VOICE }
        val pitch = arg("pitch")?.toIntOrNull()?.coerceIn(-12, 12) ?: 0
        val wet = listOfNotNull(voice?.let { VOICE[it] }, if (pitch == 0) null else 2.0.pow(pitch / 12.0).let { k ->
            "aresample=44100,asetrate=${(44100 * k).roundToInt()},aresample=44100,atempo=${number(1 / k)}"
        }).joinToString(",")
        if (wet.isNotEmpty()) {
            val mix = (arg("mix")?.toIntOrNull()?.coerceIn(0, 100) ?: 100) / 100.0
            out += if (mix >= 1.0) wet else "asplit[d][w];[w]$wet[x];[d]volume=${number(1 - mix)}[dd];[x]volume=${number(mix)}[xx];[dd][xx]amix=inputs=2:duration=first:normalize=0"
        }
        arg("eq")?.split(':')?.mapNotNull { it.toIntOrNull()?.coerceIn(-12, 12) }?.takeIf { it.size == BANDS.size }
            ?.forEachIndexed { i, g -> if (g != 0) out += "equalizer=f=${BANDS[i]}:width_type=o:w=1.5:g=$g" }
        if (arg("enhance") != null) out += listOf("highpass=f=90", "equalizer=f=3000:width_type=o:w=1.5:g=4", "acompressor=threshold=0.125:ratio=3:attack=10:release=200:makeup=2")
        val speed = tempo(effects)
        if (speed != 1.0) out += if (arg("tape") != null) "aresample=44100,asetrate=${(44100 * speed).roundToInt()},aresample=44100" else "atempo=${number(speed)}"
        return out.joinToString(",")
    }
}

package com.jugnuclip.app

import com.jugnuclip.app.config.Config
import com.jugnuclip.app.routes.*
import java.io.File
import java.nio.file.Files
import kotlin.math.abs
import kotlin.test.*

/** Preview ki awaaz me volume ke bindu, baayan-daayan, sur aur limiter sach me lagte hain. */
class PreviewTuneTest {
    private val dir = Files.createTempDirectory("tune").toFile()
    @AfterTest fun saaf() { dir.deleteRecursively() }

    private fun make(name: String, source: String) = File(dir, name).also {
        ProcessBuilder(Config.ffmpegCmd(), "-v", "error", "-y", "-f", "lavfi", "-i", source, it.path).inheritIO().start().waitFor()
    }
    private fun play(cmd: List<String>): ShortArray {
        val p = ProcessBuilder(cmd).redirectError(ProcessBuilder.Redirect.INHERIT).start()
        val b = p.inputStream.readBytes(); assertEquals(0, p.waitFor())
        return ShortArray(b.size / 2) { ((b[it * 2 + 1].toInt() shl 8) or (b[it * 2].toInt() and 255)).toShort() }
    }
    private fun loud(a: ShortArray, t: Double, side: Int): Int { val i = (t * 44100).toInt() * 2 + side; return (i until i + 4410 step 2).maxOf { abs(a[it].toInt()) } }
    private fun waves(a: ShortArray, from: Double) = (((from * 44100).toInt() + 1)..((from + 1) * 44100).toInt()).count { a[it * 2 - 2] < 0 && a[it * 2] >= 0 }

    @Test fun binduAurTaraf() {
        val f = make("a.wav", "sine=f=300:d=8")
        fun mix(tune: Tune, at: Double = 0.0) = play(previewAudioCommand(listOf(AudioPart(null, 0.0, 1.0, 8.0)), null, at, listOf(VoicePart(f, 0.0, 8.0, tune = tune))))
        val a = mix(Tune(listOf(2.0 to 1.0, 4.0 to 0.1), left = 1.0, right = 0.25))
        assertTrue(loud(a, 5.0, 0) < loud(a, 1.5, 0) * .4, "bindu ke baad dheema")
        assertEquals(.25, loud(a, 1.5, 1).toDouble() / loud(a, 1.5, 0), .05)
    }

    @Test fun beechSeChaloToBinduApniJagah() {
        val t = Tune(listOf(0.0 to 0.0, 10.0 to 1.0)).later(4.0)
        assertEquals(listOf(-4.0 to 0.0, 6.0 to 1.0), t.points)
        assertTrue("volume=" in t.filters())
        val cut = dropBefore(listOf(AudioPart(File("x"), 0.0, 1.0, 20.0, tune = Tune(listOf(5.0 to .5)))), 4.0).single()
        assertEquals(1.0, cut.tune.points.single().first, 1e-9)
    }

    @Test fun surSpeedKeSaath() {
        val f = make("v.wav", "sine=f=300:d=12"); val movie = File(dir, "v.mp4")
        ProcessBuilder(Config.ffmpegCmd(), "-v", "error", "-y", "-f", "lavfi", "-i", "color=s=64x64:d=12", "-i", f.path, "-shortest", movie.path).inheritIO().start().waitFor()
        fun mix(tape: Boolean) = play(previewAudioCommand(listOf(AudioPart(movie, 0.0, 2.0, 5.0, tune = Tune(tape = tape))), null, 0.0))
        assertEquals(300, waves(mix(false), 2.0), "sur wahi"); assertEquals(600, waves(mix(true), 2.0), "sur double")
    }
    private fun assertEquals(want: Int, got: Int, why: String) = assertTrue(abs(want - got) < 12, "$why: $got")

    @Test fun limiter() {
        val f = make("l.wav", "sine=f=300:d=8,volume='if(lt(mod(t,2),.2),8,0.4)':eval=frame")
        fun ratio(on: Boolean) = play(previewAudioCommand(listOf(AudioPart(null, 0.0, 1.0, 8.0)), null, 0.0, listOf(VoicePart(f, 0.0, 8.0)), on)).let { loud(it, 4.05, 0).toDouble() / loud(it, 5.0, 0) }
        assertTrue(ratio(true) < ratio(false) * .7, "${ratio(true)} / ${ratio(false)}")
    }
}

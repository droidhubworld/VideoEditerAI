package com.jugnuclip.app

import com.jugnuclip.app.audio.AudioChain
import com.jugnuclip.app.config.Config
import com.jugnuclip.app.jobs.AudioProcess
import com.jugnuclip.app.routes.durationSeconds
import java.nio.file.Files
import java.io.File
import kotlin.test.*

/** `AudioFx` ki har likhawat ffmpeg par sach me chalti hai. */
class AudioChainTest {
    private fun sound(dir: File) = File(dir, "in.wav").also {
        ProcessBuilder(Config.ffmpegCmd(), "-v", "error", "-y", "-f", "lavfi", "-i", "sine=f=300:d=3", it.path).inheritIO().start().waitFor()
    }

    @Test fun harChain() {
        val dir = Files.createTempDirectory("chain").toFile()
        try {
            val f = sound(dir)
            val voices = listOf("alien", "high", "ghost", "helium", "monster", "robot", "deep", "echo", "phone", "cave", "megaphone")
            val all = listOf("clean", "clean:0", "clean:100", "dehum", "enhance", "lowcut", "pitch:12", "pitch:-12", "eq:12:-12:5:0:3", "tempo:0.5", "tempo:2.0", "dereverb", "tape,tempo:1.5", "clean:40,dereverb,tape,tempo:0.8",
                "robot,mix:40", "pitch:4,deep,mix:75", "clean:65,dehum,lowcut,echo,mix:50,eq:1:2:3:4:5,enhance,tempo:1.5") + voices
            all.forEach { spec ->
                val made = AudioProcess.run(f, spec, File(dir, "out")) {}
                assertNotNull(made, spec)
                val want = 3.0 / AudioChain.tempo(spec)
                val got = durationSeconds(made)!!
                if (voices.none { it in spec.split(',') }) assertTrue(kotlin.math.abs(got - want) < .15, "$spec: $got")
            }
        } finally { dir.deleteRecursively() }
    }

    @Test fun bahariFilterNahiJaata() {
        assertEquals("", AudioChain.filter("amovie=/etc/passwd,volume=9,eq:1:2,tempo:x"))
        assertEquals("atempo=2.0", AudioChain.filter("amovie=x,tempo:99"))
        assertEquals("", AudioChain.filter("tempo:99;amovie=x"))
        assertTrue("amovie" !in AudioChain.filter("clean:1;amovie=x,pitch:3:amovie"))
    }
}

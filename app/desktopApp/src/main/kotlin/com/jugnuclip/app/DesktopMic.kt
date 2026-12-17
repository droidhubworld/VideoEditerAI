package com.jugnuclip.app

import com.jugnuclip.app.timeline.VoiceCapture
import java.io.File
import javax.sound.sampled.AudioFileFormat
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioInputStream
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.TargetDataLine
import kotlin.concurrent.thread

/** Computer ka mic -> WAV (44.1k mono). macOS pehli baar khud ijazat poochta hai. */
object DesktopMic : VoiceCapture.Mic {
    private var line: TargetDataLine? = null
    private var writer: Thread? = null
    private var file: File? = null

    override suspend fun start(folder: String): Boolean = runCatching {
        stop()
        val format = AudioFormat(44100f, 16, 1, true, false)
        val mic = AudioSystem.getTargetDataLine(format)
        mic.open(format); mic.start()
        val out = File(folder).apply { mkdirs() }.resolve("voice-${System.currentTimeMillis()}.wav")
        line = mic; file = out
        writer = thread { AudioSystem.write(AudioInputStream(mic), AudioFileFormat.Type.WAVE, out) }
    }.isSuccess

    override fun stop(): String? {
        val mic = line ?: return null
        line = null
        mic.stop(); mic.close()
        writer?.join(3000)
        return file?.takeIf { it.length() > 44 }?.path
    }
}

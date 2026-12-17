package com.jugnuclip.app.voice

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.os.Build
import com.jugnuclip.app.timeline.VoiceCapture
import java.io.File

/** Phone ka mic -> AAC (.m4a). `ask` = ijazat maangne wala dialog (MainActivity deta hai). */
class PhoneMic(private val context: Context, private val ask: suspend (String) -> Boolean) : VoiceCapture.Mic {
    private var recorder: MediaRecorder? = null
    private var file: File? = null

    override suspend fun start(folder: String): Boolean {
        if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED && !ask(Manifest.permission.RECORD_AUDIO)) return false
        stop()
        val out = File(folder).apply { mkdirs() }.resolve("voice-${System.currentTimeMillis()}.m4a")
        @Suppress("DEPRECATION")
        val r = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(context) else MediaRecorder()
        return runCatching {
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioSamplingRate(44100); r.setAudioChannels(1); r.setAudioEncodingBitRate(128_000)
            r.setOutputFile(out.path)
            r.prepare(); r.start()
            recorder = r; file = out
        }.onFailure { r.release() }.isSuccess
    }

    override fun stop(): String? {
        val r = recorder ?: return null
        recorder = null
        val ok = runCatching { r.stop() }.isSuccess   // turant rokne par stop() galti deta hai
        r.release()
        return file?.takeIf { ok && it.length() > 0 }?.path
    }
}

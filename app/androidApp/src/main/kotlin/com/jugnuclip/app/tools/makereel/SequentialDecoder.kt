package com.jugnuclip.app.tools.makereel

import android.graphics.Bitmap
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.media.Image
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import java.io.File

/**
 * Ek hi video decoder, aage ki taraf: export ke har frame par naya decoder nahi banta (kam RAM wale phone par
 * wahi C2_NO_MEMORY aur dheemapan deta tha). Peeche ya bahut aage jana ho tabhi seek.
 */
internal class SequentialDecoder private constructor(
    private val extractor: MediaExtractor, private val codec: MediaCodec, private val rotation: Int, private val side: Int, private val wide: Int,
    private var bt709: Boolean, private var full: Boolean,
) {
    private val info = MediaCodec.BufferInfo()
    private var inputDone = false
    private var outputDone = false
    private var shownUs = Long.MIN_VALUE   // `picture` kis pal ka hai
    private var askedUs = Long.MIN_VALUE
    private var picture: Bitmap? = null
    private var pixels = IntArray(0)
    private var planes = arrayOf(ByteArray(0), ByteArray(0), ByteArray(0))

    /** `us` par (ya uske turant baad) ka frame. Decoder fail ho to exception. */
    fun at(us: Long): Bitmap? {
        if (us < askedUs - SLACK_US || (askedUs != Long.MIN_VALUE && us > maxOf(askedUs, shownUs) + FAR_US) || (askedUs == Long.MIN_VALUE && us > FAR_US)) seek(us)
        askedUs = us
        if (picture != null && shownUs >= us - SLACK_US) return picture
        var quiet = 0
        while (!outputDone) {
            feed()
            val index = codec.dequeueOutputBuffer(info, WAIT_US)
            if (index < 0) {
                if (index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) colours(codec.outputFormat)
                else if (++quiet > MAX_QUIET) throw IllegalStateException("decoder ruk gaya")
                continue
            }
            quiet = 0
            val end = info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
            // sirf wahi frame badlo jo chahiye; beech ke frame bina badle chhod do
            val wanted = info.size > 0 && (info.presentationTimeUs >= us - SLACK_US || end)
            if (wanted) {
                codec.getOutputImage(index)?.use { keep(it) }
                shownUs = info.presentationTimeUs
            }
            codec.releaseOutputBuffer(index, false)
            if (end) outputDone = true
            if (wanted) break
        }
        return picture
    }

    private fun seek(us: Long) {
        extractor.seekTo(maxOf(0L, us), MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
        codec.flush()
        inputDone = false; outputDone = false; picture = null; shownUs = Long.MIN_VALUE
    }

    private fun feed() {
        while (!inputDone) {
            val index = codec.dequeueInputBuffer(0)
            if (index < 0) return
            val size = extractor.readSampleData(codec.getInputBuffer(index)!!, 0)
            if (size < 0) {
                codec.queueInputBuffer(index, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                inputDone = true
            } else {
                codec.queueInputBuffer(index, 0, size, extractor.sampleTime, 0)
                extractor.advance()
            }
        }
    }

    private fun colours(format: MediaFormat) {
        if (format.containsKey(MediaFormat.KEY_COLOR_STANDARD)) bt709 = format.getInteger(MediaFormat.KEY_COLOR_STANDARD) == MediaFormat.COLOR_STANDARD_BT709
        if (format.containsKey(MediaFormat.KEY_COLOR_RANGE)) full = format.getInteger(MediaFormat.KEY_COLOR_RANGE) == MediaFormat.COLOR_RANGE_FULL
    }

    private fun keep(image: Image) {
        check(image.format == ImageFormat.YUV_420_888) { "frame format ${image.format}" }   // 10 bit: retriever par lauto
        val crop = image.cropRect
        val shown = if (rotation % 180 != 0) crop.height() else crop.width()
        val scale = minOf(1f, side.toFloat() / maxOf(crop.width(), crop.height()), wide.toFloat() / shown)
        val w = maxOf(1, Math.round(crop.width() * scale)); val h = maxOf(1, Math.round(crop.height() * scale))
        if (pixels.size != w * h) pixels = IntArray(w * h)
        val (y, u, v) = image.planes.mapIndexed { i, p ->
            val buffer = p.buffer
            if (planes[i].size < buffer.remaining()) planes[i] = ByteArray(buffer.remaining())
            buffer.get(planes[i], 0, buffer.remaining())
            YuvPixels.Plane(planes[i], p.rowStride, p.pixelStride)
        }
        YuvPixels.toArgb(y, u, v, crop.left, crop.top, crop.width(), crop.height(), pixels, w, h, bt709, full)
        val flat = Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
        picture = if (rotation == 0) flat else Bitmap.createBitmap(flat, 0, 0, w, h, Matrix().apply { postRotate(rotation.toFloat()) }, true)
    }

    fun close() {
        runCatching { codec.stop() }
        runCatching { codec.release() }
        runCatching { extractor.release() }
    }

    companion object {
        private const val SLACK_US = 16_000L        // aadha frame (30 fps)
        private const val FAR_US = 2_000_000L       // itna aage ho to decode karte jane se seek sasta
        private const val WAIT_US = 10_000L
        private const val MAX_QUIET = 300           // ~3 s tak kuch na nikle to haar maano

        /** `soft` = phone ke chip ki jagah Android ka software decoder (chip wala atke to). */
        fun open(file: File, side: Int, wide: Int, soft: Boolean = false): SequentialDecoder? {
            val extractor = MediaExtractor()
            var codec: MediaCodec? = null
            return try {
                extractor.setDataSource(file.path)
                val track = (0 until extractor.trackCount).first { extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)!!.startsWith("video/") }
                val format = extractor.getTrackFormat(track)
                extractor.selectTrack(track)
                val rotation = if (format.containsKey("rotation-degrees")) format.getInteger("rotation-degrees") else 0
                // rotation khud lagate hain (bina surface ke decoder nahi ghumata)
                format.setInteger("rotation-degrees", 0)
                format.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
                val mime = format.getString(MediaFormat.KEY_MIME)!!
                codec = if (!soft) MediaCodec.createDecoderByType(mime) else MediaCodec.createByCodecName(android.media.MediaCodecList(android.media.MediaCodecList.REGULAR_CODECS).codecInfos
                    .first { !it.isEncoder && it.supportedTypes.any { t -> t.equals(mime, true) } && (if (android.os.Build.VERSION.SDK_INT >= 29) it.isSoftwareOnly else it.name.startsWith("OMX.google.")) }.name)
                codec.configure(format, null, null, 0)
                codec.start()
                val hd = format.getInteger(MediaFormat.KEY_HEIGHT) >= 720 || format.getInteger(MediaFormat.KEY_WIDTH) >= 1280
                SequentialDecoder(extractor, codec, rotation, side, wide, hd, false).also { it.colours(format) }
            } catch (e: Exception) {
                android.util.Log.w("VideoFrames", "decoder khula nahi", e)
                runCatching { codec?.release() }
                extractor.release()
                null
            }
        }
    }
}

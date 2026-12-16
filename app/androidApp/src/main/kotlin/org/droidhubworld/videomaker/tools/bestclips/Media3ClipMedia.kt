package org.droidhubworld.videomaker.tools.bestclips

import android.content.Context
import android.graphics.*
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.effect.Presentation
import androidx.media3.transformer.*
import org.droidhubworld.videomaker.tools.makereel.exportComposition
import java.io.File
import java.io.FileOutputStream

class Media3ClipMedia(private val context: Context) : ClipMedia {
    override fun isWide(file: File): Boolean = meta(file) { r ->
        fun i(k: Int) = r.extractMetadata(k)?.toIntOrNull() ?: 0
        val w = i(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH); val h = i(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
        val turned = i(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION) % 180 != 0
        (if (turned) h else w) > (if (turned) w else h)
    }

    override suspend fun join(parts: List<Part>, width: Int, height: Int, out: File, progress: (Float) -> Unit) {
        out.delete()
        val items = parts.map { p ->
            val clip = MediaItem.ClippingConfiguration.Builder().setStartPositionMs((p.start * 1000).toLong()).setEndPositionMs(((p.start + p.length) * 1000).toLong()).build()
            EditedMediaItem.Builder(MediaItem.Builder().setUri(Uri.fromFile(p.file)).setClippingConfiguration(clip).build())
                .setEffects(Effects(emptyList(), listOf(Presentation.createForWidthAndHeight(width, height, Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP)))).build()
        }
        val seq = EditedMediaItemSequence.Builder(setOf(C.TRACK_TYPE_AUDIO, C.TRACK_TYPE_VIDEO)).addItems(items).build()
        exportComposition(context, Composition.Builder(listOf(seq)).build(), out, progress)
    }

    override fun contactSheet(parts: List<Part>, labels: List<String>, out: File) {
        val cellW = 270; val cellH = 480; val cols = minOf(4, parts.size); val rows = (parts.size + cols - 1) / cols
        val sheet = Bitmap.createBitmap(cols * cellW, rows * cellH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(sheet); canvas.drawColor(Color.BLACK)
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 18f; setShadowLayer(4f, 0f, 1f, Color.BLACK) }
        parts.forEachIndexed { i, p ->
            val frame = meta(p.file) { it.getFrameAtTime(((p.start + p.length / 2) * 1_000_000).toLong(), MediaMetadataRetriever.OPTION_CLOSEST) } ?: return@forEachIndexed
            val x = (i % cols) * cellW; val y = (i / cols) * cellH
            val s = minOf(cellW.toFloat() / frame.width, cellH.toFloat() / frame.height)
            val dw = frame.width * s; val dh = frame.height * s
            canvas.drawBitmap(frame, null, RectF(x + (cellW - dw) / 2, y + (cellH - dh) / 2, x + (cellW + dw) / 2, y + (cellH + dh) / 2), Paint(Paint.FILTER_BITMAP_FLAG))
            canvas.drawText(labels.getOrElse(i) { "" }.take(26), x + 8f, y + cellH - 12f, text)
            frame.recycle()
        }
        FileOutputStream(out).use { sheet.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        sheet.recycle()
    }

    private fun <T> meta(f: File, block: (MediaMetadataRetriever) -> T): T {
        val r = MediaMetadataRetriever()
        return try { r.setDataSource(f.path); block(r) } finally { r.release() }
    }
}

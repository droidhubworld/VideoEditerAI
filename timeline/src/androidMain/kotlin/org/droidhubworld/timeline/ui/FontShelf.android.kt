package org.droidhubworld.timeline.ui

import android.graphics.Typeface
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import kotlinx.coroutines.runBlocking
import org.droidhubworld.timeline.model.AppFont
import org.droidhubworld.timeline.model.Fonts
import java.io.File
import java.util.concurrent.ConcurrentHashMap

private val files = ConcurrentHashMap<String, File>()

/** Android font sirf file se leta hai: app ke cache me ek nakal. */
private fun file(font: AppFont, bold: Boolean): File = files.getOrPut("${font.id}-$bold") {
    File.createTempFile("font-${font.id}", ".ttf").apply { deleteOnExit(); writeBytes(runBlocking { Fonts.bytes(font, bold) }) }
}

internal actual fun loadFamily(font: AppFont): FontFamily = FontFamily(
    (if (font.bold) listOf(false, true) else listOf(false)).map { b -> Font(file(font, b), if (b) FontWeight.Bold else FontWeight.Normal) },
)

/** Android export (text card, caption) ka font. */
fun typefaceOf(font: String, bold: Boolean, italic: Boolean): Typeface {
    val own = Fonts.of(font)
    val base = when {
        own != null -> Typeface.createFromFile(file(own, bold))
        font == "serif" -> Typeface.SERIF; font == "mono" -> Typeface.MONOSPACE; font == "script" -> Typeface.create("cursive", Typeface.NORMAL)
        else -> Typeface.DEFAULT
    }
    return Typeface.create(base, (if (bold) Typeface.BOLD else 0) or (if (italic) Typeface.ITALIC else 0))
}

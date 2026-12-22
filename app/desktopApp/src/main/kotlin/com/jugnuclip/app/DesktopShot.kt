package com.jugnuclip.app

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.input.pointer.PointerIcon
import org.droidhubworld.timeline.ui.desktop.DeskShot
import java.awt.Cursor
import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.Transferable
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.imageio.ImageIO

/** Preview ka snapshot "Pictures/JugnuClip" me, copy clipboard me, aur panel ki lakeer ka cursor. */
fun installDeskShot() {
    DeskShot.save = { picture: ImageBitmap ->
        runCatching {
            val folder = File(System.getProperty("user.home"), "Pictures/JugnuClip").apply { mkdirs() }
            val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS"))
            val file = File(folder, "JugnuClip-$stamp.png")
            file.takeIf { ImageIO.write(picture.toAwtImage(), "png", it) }?.path
        }.getOrNull()
    }
    DeskShot.copy = { picture: ImageBitmap ->
        runCatching {
            val image = picture.toAwtImage()
            Toolkit.getDefaultToolkit().systemClipboard.setContents(object : Transferable {
                override fun getTransferDataFlavors() = arrayOf(DataFlavor.imageFlavor)
                override fun isDataFlavorSupported(flavor: DataFlavor) = flavor == DataFlavor.imageFlavor
                override fun getTransferData(flavor: DataFlavor): Any = image
            }, null)
        }.isSuccess
    }
    DeskShot.freeSpace = { path -> File(path).usableSpace.takeIf { it > 0 } }
    DeskShot.resize = { across -> PointerIcon(Cursor.getPredefinedCursor(if (across) Cursor.N_RESIZE_CURSOR else Cursor.E_RESIZE_CURSOR)) }
}

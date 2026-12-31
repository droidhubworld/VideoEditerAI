package org.droidhubworld.timeline.model

import org.droidhubworld.timeline.resources.Res

/** App ke saath aane wale font (`files/fonts`, OFL). Naam brand hai, isliye har bhasha me wahi. makereel ke paas inki nakal `Tools/textanim/fonts` me. */
data class AppFont(val id: String, val name: String, val bold: Boolean = false)

object Fonts {
    val EXTRA = listOf(
        AppFont("hind", "Hind", true), AppFont("rozha", "Rozha One"), AppFont("teko", "Teko", true), AppFont("khand", "Khand", true), AppFont("yatra", "Yatra One"),
        AppFont("inter", "Inter", true), AppFont("bebas", "Bebas Neue"), AppFont("montserrat", "Montserrat", true), AppFont("playfair", "Playfair Display"),
        AppFont("rubik", "Rubik", true),
    )
    val IDS = EXTRA.map { it.id }
    fun of(id: String) = EXTRA.firstOrNull { it.id == id }
    suspend fun bytes(font: AppFont, bold: Boolean): ByteArray = Res.readBytes("files/fonts/${font.id}${if (bold && font.bold) "-bold" else ""}.ttf")
}

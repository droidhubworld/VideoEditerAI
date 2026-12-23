package org.droidhubworld.timeline.ui

import androidx.compose.ui.text.font.FontFamily
import org.droidhubworld.timeline.host.EditorLabels
import org.droidhubworld.timeline.host.Prop
import org.droidhubworld.timeline.host.prop
import org.droidhubworld.timeline.model.AppFont
import org.droidhubworld.timeline.model.Fonts

/** App wale font ka `FontFamily`; ek baar padh kar yaad rehta hai. */
internal expect fun loadFamily(font: AppFont): FontFamily

private val families = mutableMapOf<String, FontFamily>()

/** `TextLook.font` / `CaptionOwn.font` -> font. Text, caption aur font ki soochi teeno yahi lete hain. */
internal fun textFamily(font: String): FontFamily = when (font) {
    "serif" -> FontFamily.Serif; "mono" -> FontFamily.Monospace; "script" -> FontFamily.Cursive
    else -> Fonts.of(font)?.let { f -> families.getOrPut(f.id) { loadFamily(f) } } ?: FontFamily.SansSerif
}

/** Font ka naam; `ids` ke pehle wale (Sans, Serif...) ka naam bhasha se. */
internal fun EditorLabels.fontNames(ids: List<String>): List<String> { val own = prop(Prop.FONT_SANS, 4); return ids.mapIndexed { i, id -> Fonts.of(id)?.name ?: own[i] } }

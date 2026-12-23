package com.jugnuclip.app.ui.screens

import com.jugnuclip.app.i18n.tr
import com.jugnuclip.app.templates.TEMPLATES
import org.droidhubworld.timeline.model.PresetMark
import org.droidhubworld.timeline.model.Presets
import org.droidhubworld.timeline.model.Timeline
import org.droidhubworld.timeline.ui.StartPanel

/** Home ke template (desktop aur phone dono): video chuno, aur project is roop ke saath editor me `panel` par khulta hai. */
internal class HomeTemplate(val icon: String, val title: String, val hint: String, val panel: String, val shape: (Timeline) -> Timeline)

/** Is `panel` wala card editor nahi, poori gallery kholta hai. */
internal const val GALLERY = "gallery"

internal fun homeTemplates() = listOf(
    HomeTemplate("✨", tr("Short with auto captions", "ऑटो-कैप्शन वाला शॉर्ट", "Auto caption wala Short"),
        tr("Pick videos: 9:16, caption style ready", "वीडियो चुनें: 9:16, कैप्शन का स्टाइल तैयार", "Video chunein: 9:16, caption style taiyar"), StartPanel.CAPTIONS) {
        it.copy(format = "9:16", captionStyle = "yellow")
    },
    HomeTemplate("🎨", tr("Cinematic colour grade", "सिनेमैटिक रंग", "Cinematic rang"),
        tr("Pick videos: they open with the preset on", "वीडियो चुनें: रंग का प्रीसेट लगा हुआ खुलेगा", "Video chunein: rang ka preset laga hua khulega"), StartPanel.PRESETS) { t ->
        val cinematic = Presets.COLOR.first { it.id == "cinematic" }
        t.copy(clips = t.clips.map { PresetMark.put(it, cinematic, cinematic.key) })
    },
    HomeTemplate("🧩", "${tr("All templates", "सभी टेम्पलेट", "Saare templates")} (${TEMPLATES.size})",
        tr("Festivals, birthday, shop, YouTube…", "त्योहार, जन्मदिन, दुकान, YouTube…", "Tyohar, birthday, dukaan, YouTube…"), GALLERY) { it },
)

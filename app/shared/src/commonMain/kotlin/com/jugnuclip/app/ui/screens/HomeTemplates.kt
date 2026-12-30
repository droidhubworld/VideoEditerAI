package com.jugnuclip.app.ui.screens

import com.jugnuclip.app.i18n.tr
import com.jugnuclip.app.templates.TEMPLATES
import org.droidhubworld.timeline.model.PresetMark
import org.droidhubworld.timeline.model.Presets
import org.droidhubworld.timeline.model.Timeline
import org.droidhubworld.timeline.ui.StartPanel

/** Home ke template (desktop aur phone dono): video chuno, aur project is roop ke saath editor me `panel` par khulta hai. */
internal class HomeTemplate(val icon: String, val title: String, val hint: String, val panel: String, val phone: Boolean = false, val shape: (Timeline) -> Timeline)   // `phone` = sirf phone ke Home par

/** Is `panel` wala card editor nahi, poori gallery kholta hai. */
internal const val GALLERY = "gallery"
/** Phone: demo video wale roop (`Looks`). */
internal const val TRENDING = "trending"
/** Phone: user ke apne banaye template. */
internal const val MINE = "mine"
/** Phone: reference video dekhkar waisa hi. */
internal const val LIKE = "like"
internal fun likeCard() = HomeTemplate("🪄", tr("Make one like this", "Video देखकर वैसा बनाओ", "Video dekhkar waisa banao"),
    tr("Pick any reel; see what to shoot, then it builds itself", "कोई भी reel चुनें; क्या शूट करना है देखें, बाक़ी app बनाएगा", "Koi bhi reel chunein; kya shoot karna hai dekhein, baaki app banayega"), LIKE, phone = true) { it }

internal fun myTemplatesCard(count: Int) = HomeTemplate("⭐", "${tr("My templates", "मेरे टेम्पलेट", "Mere templates")} ($count)",
    tr("Your own edits, ready for new photos", "आपके अपने एडिट, नई फ़ोटो के लिए तैयार", "Aapke apne edit, nayi photo ke liye taiyar"), MINE, phone = true) { it }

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
    // demo video "step by step": tasveer khadi pattiyon me ek-ek karke khulti hai
    HomeTemplate("▥", tr("Step by step reveal", "एक-एक पट्टी में खुलना", "Step by step khulna"),
        tr("Pick photos or videos: each opens strip by strip", "फ़ोटो या वीडियो चुनें: हर एक पट्टी-पट्टी खुलेगा", "Photo ya video chunein: har ek patti-patti khulega"), "", phone = true, shape = ::stepByStep),
    HomeTemplate("▦", tr("Collage", "Collage", "Collage"),
        tr("Pick 2 to 9 videos or photos: all play together", "2 से 9 वीडियो या फ़ोटो चुनें: सब एक साथ चलेंगे", "2 se 9 video ya photo chunein: sab ek saath chalenge"), StartPanel.COLLAGE, phone = true) { it },
    HomeTemplate("🔥", "${tr("Trending edits", "ट्रेंडिंग एडिट", "Trending edits")} (${org.droidhubworld.timeline.model.Looks.ALL.size})",
        tr("Shards, strips, velocity, beat flash…", "टुकड़े, पट्टियाँ, तेज़-धीमा, बीट फ़्लैश…", "Tukde, pattiyan, velocity, beat flash…"), TRENDING, phone = true) { it },
    HomeTemplate("🧩", "${tr("All templates", "सभी टेम्पलेट", "Saare templates")} (${TEMPLATES.size})",
        tr("Festivals, birthday, shop, YouTube…", "त्योहार, जन्मदिन, दुकान, YouTube…", "Tyohar, birthday, dukaan, YouTube…"), GALLERY) { it },
)

/** Har tasveer 5 second; aadhe samay me pattiyan khulti hain. Baari-baari teen chaal, taaki kai tasveer ek jaisi na lagein. */
internal fun stepByStep(t: Timeline): Timeline {
    val ways = listOf("stepstrip", "wavestrip", "dropstrip")
    return t.copy(clips = t.clips.mapIndexed { i, c ->
        val long = if (org.droidhubworld.timeline.model.Cutout.isPhoto(c.source)) maxOf(5.0, c.duration) else c.duration
        c.copy(duration = long, motion = "none", animIn = ways[i % ways.size], animSeconds = minOf(3.0, long / 2))
    })
}

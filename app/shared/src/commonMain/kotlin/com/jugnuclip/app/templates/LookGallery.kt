package com.jugnuclip.app.templates

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jugnuclip.app.i18n.tr
import com.jugnuclip.app.ui.components.*
import com.jugnuclip.app.ui.screens.BackPill
import org.droidhubworld.timeline.model.Looks
import org.droidhubworld.timeline.ui.LookArt

/** Naam aur ek line ki baat. `title` = project me pehle se likha shabd (baad me badla ja sakta hai). */
internal class LookName(val name: String, val hint: String, val title: String = "")

internal fun lookName(id: String): LookName = when (id) {
    "shards" -> LookName(tr("Shards", "टुकड़े", "Tukde"), tr("Next photo arrives in slanted pieces", "अगली तस्वीर तिरछे टुकड़ों में आती है", "Agli tasveer tirchhe tukdon me aati hai"))
    "split" -> LookName(tr("Diagonal split", "तिरछा बँटवारा", "Tirchha bantwara"), tr("White slanted line between two photos", "दो तस्वीरों के बीच सफ़ेद तिरछी लकीर", "Do tasveeron ke beech safed tirchhi lakeer"))
    "bars" -> LookName(tr("Cinematic bars", "सिनेमैटिक पट्टी", "Cinematic patti"), tr("Photos open from a middle band, with a title", "बीच की पट्टी से तस्वीर खुलती है, साथ में शीर्षक", "Beech ki patti se tasveer khulti hai, saath me title"), tr("Cinematic", "सिनेमैटिक", "Cinematic"))
    "strips" -> LookName(tr("Photo strips", "खड़ी पट्टियाँ", "Khadi pattiyan"), tr("Five strips light up one by one", "पाँच पट्टियाँ एक-एक करके चमकती हैं", "Paanch pattiyan ek-ek karke chamakti hain"))
    "bands" -> LookName(tr("Sky bands", "आड़ी पट्टियाँ", "Aadi pattiyan"), tr("Three bands slide in from top to bottom", "ऊपर से नीचे तीन पट्टियाँ आती हैं", "Upar se neeche teen pattiyan aati hain"))
    "blocks" -> LookName(tr("Blocks", "चौकोर टुकड़े", "Chaukor tukde"), tr("Photo changes block by block", "तस्वीर चौकोर टुकड़ों में बदलती है", "Tasveer chaukor tukdon me badalti hai"))
    "double" -> LookName(tr("Double exposure", "दोहरी तस्वीर", "Dohri tasveer"), tr("Two photos glow through each other", "दो तस्वीरें एक-दूसरे में दिखती हैं", "Do tasveerein ek-doosre me dikhti hain"))
    "bride" -> LookName(tr("Bride beat", "दुल्हन", "Dulhan"), tr("Three panels close in with a flash", "तीन हिस्से चमक के साथ जुड़ते हैं", "Teen hisse chamak ke saath judte hain"))
    "beatflash" -> LookName(tr("Beat flash", "बीट फ़्लैश", "Beat flash"), tr("Flash and zoom on every beat", "हर बीट पर चमक और zoom", "Har beat par chamak aur zoom"))
    "velocity" -> LookName(tr("Velocity", "तेज़-धीमा", "Velocity"), tr("Fast and slow speed; best with videos", "तेज़-धीमी speed; video के साथ सबसे अच्छा", "Tez-dheemi speed; video ke saath sabse accha"))
    "golden" -> LookName(tr("Golden glow", "सुनहरी रोशनी", "Sunehri roshni"), tr("Warm sunlight and soft changes", "सुनहरी धूप और कोमल बदलाव", "Sunehri dhoop aur komal badlav"))
    "drop" -> LookName(tr("Building drop", "गिरकर जुड़ना", "Girkar judna"), tr("Second photo falls in, part by part", "दूसरी तस्वीर हिस्सों में गिरकर जुड़ती है", "Doosri tasveer hisson me girkar judti hai"))
    "write" -> LookName(tr("Write your name", "अपना नाम लिखें", "Apna naam likhein"), tr("Write with a finger; video plays inside it", "उँगली से लिखें, video उसी के अंदर चलेगा", "Ungli se likhein, video usi ke andar chalega"))
    "behind" -> LookName(tr("Someone behind", "पीछे कोई और", "Peechhe koi aur"), tr("1st photo: you. The rest rise behind you", "पहली फ़ोटो आपकी, बाक़ी पीछे से उठती हैं", "Pehli photo aapki, baaki peechhe se uthti hain"), tr("Always/You/Forever", "हमेशा/तुम/साथ", "Hamesha/Tum/Saath"))
    "hero" -> LookName(tr("Hero title", "हीरो वाला नाम", "Hero wala naam"), tr("Name behind you, scene opens on a slant", "नाम आपके पीछे, दृश्य तिरछा खुलता है", "Naam aapke peechhe, drishya tirchha khulta hai"), tr("Hero", "हीरो", "Hero"))
    "lyrics" -> LookName(tr("Song words", "गाने के बोल", "Gaane ke bol"), tr("1st photo stays in the corner, the rest change", "पहली फ़ोटो कोने में, बाक़ी पीछे बदलती हैं", "Pehli photo kone me, baaki peechhe badalti hain"), tr("Every/Little/Thing", "तेरी/मेरी/बातें", "Teri/Meri/Baatein"))
    "pop" -> LookName(tr("Cutout pop", "पहले आप, फिर दृश्य", "Pehle aap, phir drishya"), tr("You appear on black, then the full photo", "पहले सिर्फ़ आप, फिर पूरी तस्वीर", "Pehle sirf aap, phir poori tasveer"))
    "twice" -> LookName(tr("Double me", "दो-दो आप", "Do-do aap"), tr("A big soft copy of you behind you", "आपके पीछे आपकी ही बड़ी हल्की छवि", "Aapke peechhe aapki hi badi halki chhavi"))
    "wall" -> LookName(tr("Photo wall", "फ़ोटो की दीवार", "Photo ki deewar"), tr("1st photo in front, the rest on a 3D wall", "पहली फ़ोटो आगे, बाक़ी 3D दीवार पर", "Pehli photo aage, baaki 3D deewar par"))
    "ribbon" -> LookName(tr("Red ribbon", "लाल पट्टी", "Laal patti"), tr("1st photo in front, 1 to 4 small ones on red", "पहली फ़ोटो आगे, 1 से 4 छोटी लाल पट्टी पर", "Pehli photo aage, 1 se 4 chhoti laal patti par"))
    "wordbehind" -> LookName(tr("Text behind you", "आपके पीछे लिखाई", "Aapke peechhe likhai"), tr("One big word behind you on each photo", "हर तस्वीर पर आपके पीछे एक बड़ा शब्द", "Har tasveer par aapke peechhe ek bada shabd"), tr("Love/Life/Smile", "प्यार/मस्ती/यादें", "Pyaar/Masti/Yaadein"))
    "cutin" -> LookName(tr("Cut-out transition", "पहले चीज़, फिर दृश्य", "Pehle cheez, phir drishya"), tr("The next person jumps in before the scene", "अगला इंसान पहले आता है, दृश्य बाद में", "Agla insaan pehle aata hai, drishya baad me"))
    "object" -> LookName(tr("Only you", "सिर्फ़ आप", "Sirf aap"), tr("The scene closes, only you stay, then opens", "दृश्य बंद, सिर्फ़ आप बचते हैं, फिर खुलता है", "Drishya band, sirf aap bachte hain, phir khulta hai"))
    else -> LookName(tr("Black bars", "काली पट्टियाँ", "Kaali pattiyan"), tr("Each photo opens out of black", "हर तस्वीर काले में से खुलती है", "Har tasveer kaale me se khulti hai"))
}

/** Phone: demo video wale roop, chalti hui chhoti tasveeron ke saath. Dabao, tasveerein chuno, project taiyar. */
@Composable
internal fun LookGallery(onBack: () -> Unit, onPick: (Looks.Look) -> Unit) {
    var person by remember { mutableStateOf<Boolean?>(null) }   // null = sab
    com.jugnuclip.app.SystemBackHandler(enabled = true, onBack = onBack)
    Column(Modifier.fillMaxSize().background(Brand.Back).windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 16.dp).padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BackPill(tr("Back", "वापस", "Wapas"), onBack)
            Text("${tr("Trending edits", "ट्रेंडिंग एडिट", "Trending edits")} (${Looks.ALL.count { person == null || it.person == person }})", color = Brand.Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Text(tr("Tap one, pick your photos or videos, and it opens ready. Everything can be changed.", "एक चुनें, अपनी फ़ोटो या वीडियो चुनें, तैयार होकर खुलेगा। सब कुछ बदला जा सकता है।", "Ek chunein, apni photo ya video chunein, taiyar hokar khulega. Sab kuchh badla ja sakta hai."), color = Brand.Muted, fontSize = 13.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PillButton(tr("All", "सब", "Sab"), { person = null }, filled = person == null)
            PillButton(tr("Photos", "तस्वीरें", "Tasveerein"), { person = false }, filled = person == false)
            PillButton(tr("Person cut out", "इंसान अलग", "Insaan alag"), { person = true }, filled = person == true)
        }
        if (person == true) Text(tr("The background is removed by itself. Pick photos where the person is clear.", "Background अपने आप हटेगा। ऐसी फ़ोटो चुनें जिसमें इंसान साफ़ दिखे।", "Background apne aap hatega. Aisi photo chunein jisme insaan saaf dikhe."), color = Brand.Muted, fontSize = 12.sp)
        LazyVerticalGrid(GridCells.Fixed(2), Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
            items(Looks.ALL.filter { person == null || it.person == person }, key = { it.id }) { look ->
                val name = lookName(look.id)
                Column(Modifier.clickable { onPick(look) }, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    LookArt(look.id, name.title, Modifier.fillMaxWidth().aspectRatio(4f / 5).clip(FieldShape))
                    Text(name.name, color = Brand.Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(name.hint, color = Brand.Muted, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

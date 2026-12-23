package com.jugnuclip.app.ui.components

import com.jugnuclip.app.i18n.tr

/**
 * Desktop ke Tools apne kaam ka naam Hinglish me bhejte hain ("Sab jod raha hu ..."); user ko uski chuni bhasha me dikhao.
 * Anjaan line (phone ke kaam pehle se sahi bhasha me aate hain) jaisi hai waisi.
 */
internal fun stepText(text: String): String = when {
    text.startsWith("Background: kaatna") -> tr("Preparing clips (cut, speed, zoom, colour)", "क्लिप तैयार हो रही हैं (काट, रफ़्तार, ज़ूम, रंग)", "Clips taiyaar ho rahi hain (cut, speed, zoom, rang)")
    text.startsWith("Text cards") -> tr("Making the text", "टेक्स्ट बन रहा है", "Text ban raha hai")
    text.startsWith("Text ko video par") -> tr("Placing the text on the video", "टेक्स्ट वीडियो पर रखा जा रहा है", "Text video par rakha ja raha hai")
    text.startsWith("Sab jod raha hu") -> tr("Joining everything, with music and sound", "संगीत और आवाज़ के साथ सब जोड़ा जा रहा है", "Music aur awaaz ke saath sab joda ja raha hai")
    text.startsWith("check_sheet.jpg") -> tr("Making the preview picture", "झलक वाली तस्वीर बन रही है", "Jhalak wali tasveer ban rahi hai")
    text.startsWith("Transcript") -> tr("Listening to the audio", "आवाज़ पहचानी जा रही है", "Awaaz pehchani ja rahi hai")
    text.startsWith("Cut list") -> tr("Making the cut list", "कट की सूची बन रही है", "Cut list ban rahi hai")
    text.startsWith("Kaat kar jod") -> tr("Cutting and joining", "काटकर जोड़ा जा रहा है", "Kaat kar joda ja raha hai")
    text.contains("me best pal dhoondh") -> tr("Looking for good moments", "अच्छे पल ढूँढे जा रहे हैं", "Achhe pal dhoondhe ja rahe hain")
    text.contains("clips kaat raha hu") -> tr("Cutting the clips", "क्लिप काटी जा रही हैं", "Clips kaati ja rahi hain")
    text.startsWith("Raw footage se") -> tr("Choosing a clip for every card", "हर कार्ड के लिए क्लिप चुनी जा रही है", "Har card ke liye clip chuni ja rahi hai")
    text.startsWith("Server se list") -> tr("Getting the list", "सूची ली जा रही है", "List li ja rahi hai")
    text.startsWith("Tools utar") -> tr("Downloading the tools", "टूल्स डाउनलोड हो रहे हैं", "Tools download ho rahe hain")
    text.startsWith("Poora karta") -> tr("Finishing", "पूरा किया जा रहा है", "Poora kiya ja raha hai")
    else -> text
}

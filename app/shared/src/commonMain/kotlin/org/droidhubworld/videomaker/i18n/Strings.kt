package org.droidhubworld.videomaker.i18n

/** App ki bhashayen. Naya text jodte waqt dono `Strings` instance me likhna zaroori hai (compile hi nahi hoga warna). */
enum class Lang(val tag: String, val label: String) {
    HI("hi", "हिंदी"),
    EN("en", "English");

    companion object {
        fun fromTag(tag: String?) = entries.firstOrNull { tag?.lowercase()?.startsWith(it.tag) == true } ?: HI
    }
}

data class Strings(
    val appName: String,
    // navigation
    val navHome: String, val navCheck: String, val navText2Reel: String, val navBestClips: String,
    val navRender: String, val navAutocut: String, val navSettings: String,
    // common
    val start: String, val stop: String, val retry: String, val recheck: String, val openFolder: String,
    val copyCommand: String, val chooseFolder: String, val chooseFile: String, val save: String, val cancel: String,
    // job status
    val statusRunning: String, val statusDone: String, val statusFailed: String, val statusStopped: String,
    val stepOf: (Int, Int) -> String,
    val timeLeft: (String) -> String,
    // system check
    val checkTitle: String, val checkAllGood: String, val checkMissing: String, val checkRequired: String,
    val checkOptional: String, val checkHowToFix: String, val checkNoAutoInstall: String,
    // home
    val homeTitle: String, val homeRecent: String, val homeTextToReel: String, val homeBestClips: String,
    val homeMakeReel: String, val homeAutocut: String,
    // settings
    val settingsTitle: String, val settingsLanguage: String, val settingsRawFolder: String,
    val settingsOutputFolder: String, val settingsServer: String,
    // errors
    val errServerDown: String, val errGeneric: String,
)

val StringsHi = Strings(
    appName = "वीडियो मेकर",
    navHome = "होम", navCheck = "सिस्टम जाँच", navText2Reel = "टेक्स्ट से रील", navBestClips = "बेस्ट क्लिप्स",
    navRender = "रील बनाओ", navAutocut = "ऑटोकट", navSettings = "सेटिंग्स",
    start = "शुरू करो", stop = "रोको", retry = "दोबारा कोशिश करो", recheck = "दोबारा जाँचो", openFolder = "फ़ोल्डर खोलो",
    copyCommand = "कमांड कॉपी करो", chooseFolder = "फ़ोल्डर चुनो", chooseFile = "फ़ाइल चुनो", save = "सहेजो", cancel = "रद्द करो",
    statusRunning = "चल रहा है", statusDone = "पूरा हुआ", statusFailed = "असफल रहा", statusStopped = "रोका गया",
    stepOf = { i, n -> "चरण $i / $n" },
    timeLeft = { t -> "$t बाकी" },
    checkTitle = "सिस्टम की जाँच", checkAllGood = "सब कुछ तैयार है", checkMissing = "कुछ चीज़ें कम हैं",
    checkRequired = "ज़रूरी", checkOptional = "वैकल्पिक", checkHowToFix = "कैसे ठीक करें",
    checkNoAutoInstall = "ऐप खुद कुछ इंस्टॉल नहीं करता। कमांड कॉपी करके आप खुद चलाइए।",
    homeTitle = "आज क्या बनाना है?", homeRecent = "हाल के प्रोजेक्ट", homeTextToReel = "टेक्स्ट से रील",
    homeBestClips = "बेस्ट क्लिप्स", homeMakeReel = "रील बनाओ", homeAutocut = "ऑटोकट",
    settingsTitle = "सेटिंग्स", settingsLanguage = "भाषा", settingsRawFolder = "रॉ फ़ुटेज फ़ोल्डर",
    settingsOutputFolder = "आउटपुट फ़ोल्डर", settingsServer = "सर्वर का पता",
    errServerDown = "सर्वर से जुड़ नहीं पाया। Mac पर सर्वर चालू है?", errGeneric = "कुछ गड़बड़ हो गई",
)

val StringsEn = Strings(
    appName = "Video Maker",
    navHome = "Home", navCheck = "System check", navText2Reel = "Text to Reel", navBestClips = "Best Clips",
    navRender = "Make Reel", navAutocut = "Autocut", navSettings = "Settings",
    start = "Start", stop = "Stop", retry = "Try again", recheck = "Check again", openFolder = "Open folder",
    copyCommand = "Copy command", chooseFolder = "Choose folder", chooseFile = "Choose file", save = "Save", cancel = "Cancel",
    statusRunning = "Running", statusDone = "Done", statusFailed = "Failed", statusStopped = "Stopped",
    stepOf = { i, n -> "Step $i of $n" },
    timeLeft = { t -> "$t left" },
    checkTitle = "System check", checkAllGood = "Everything is ready", checkMissing = "Some things are missing",
    checkRequired = "Required", checkOptional = "Optional", checkHowToFix = "How to fix",
    checkNoAutoInstall = "The app never installs anything itself. Copy the command and run it yourself.",
    homeTitle = "What do you want to make today?", homeRecent = "Recent projects", homeTextToReel = "Text to Reel",
    homeBestClips = "Best Clips", homeMakeReel = "Make Reel", homeAutocut = "Autocut",
    settingsTitle = "Settings", settingsLanguage = "Language", settingsRawFolder = "Raw footage folder",
    settingsOutputFolder = "Output folder", settingsServer = "Server address",
    errServerDown = "Could not reach the server. Is it running on the Mac?", errGeneric = "Something went wrong",
)

fun stringsFor(lang: Lang) = if (lang == Lang.HI) StringsHi else StringsEn

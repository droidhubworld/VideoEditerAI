package org.droidhubworld.videomaker.i18n

/** App ki bhashayen. Naya text jodte waqt dono `Strings` instance me likhna zaroori hai (compile hi nahi hoga warna). */
enum class Lang(val tag: String, val label: String) {
    HI("hi", "हिंदी"),
    EN("en", "English"),
    HINGLISH("hinglish", "Hinglish");

    companion object {
        /** Poora tag pehle ("hinglish" "hi" se bhi shuru hota hai), phir "hi-IN" jaisa. */
        fun fromTag(tag: String?) = tag?.lowercase()?.let { t -> entries.firstOrNull { it.tag == t } ?: entries.firstOrNull { t.startsWith(it.tag) && t.getOrNull(it.tag.length)?.isLetter() == false } } ?: EN
    }
}

// NIYAM: `Strings` me seedha naya field MAT jodo - Java me constructor ki seema 255 parameter hai (ClassFormatError).
// Naya text kisi chhote samooh (neeche jaisa) me jodo ya naya samooh banao.
data class JobStrings(val viewProgress: String, val stopAskTitle: String, val stopAskText: String, val ok: String, val close: String, val resume: String)
data class PickerStrings(val acLang: String, val acLangAuto: String, val oneVideoTitle: String, val changeVideo: String)

data class TimelineStrings(val title: String, val desc: String, val split: String, val undo: String, val redo: String, val duplicate: String,
                           val text: String, val video: String, val audio: String, val music: String, val zoom: String, val tip: String,
                           val media: String, val titles: String, val transition: String, val effects: String, val elements: String, val splitScreen: String,
                           val export: String, val importMedia: String, val search: String, val projectMedia: String, val inUse: String, val soon: String,
                           val newShort: String, val newTitle: String, val addMedia: String, val filesChosen: String, val create: String, val folderHasReel: String,
                           val moveBack: String, val moveForward: String)

data class Strings(
    val appName: String,
    // navigation
    val navHome: String, val navCheck: String, val navText2Reel: String, val navBestClips: String,
    val navRender: String, val navAutocut: String, val navSettings: String,
    // common
    val start: String, val stop: String, val retry: String, val recheck: String, val openFolder: String, val play: String, val clearVideos: String, val preparingVideos: String, val videosTitle: String, val videosCount: String, val videosHint: String, val totalVideo: String, val tl: TimelineStrings, val ac: PickerStrings, val job: JobStrings,
    val copyCommand: String, val chooseFolder: String, val chooseFile: String, val save: String, val cancel: String,
    // job status
    val setupResume: String, val errRestart: String, val errConnect: String, val elapsedLabel: String, val stalledWarn: String, val projCleanup: String, val projCleanupWill: String, val projCleanupNone: String, val projKeeps: String, val projKeepsNone: String, val projPathLabel: String, val projPathHint: String, val projPathEmpty: String, val projPathTaken: String, val rawLabelProject: String, val projOutFixed: String, val workFolder: String, val workFolderHint: String, val statusRunning: String, val statusDone: String, val statusFailed: String, val statusStopped: String,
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
    // forms and results
    val fieldTextFile: String, val fieldPasteText: String, val fieldRawFolder: String, val fieldOutFolder: String,
    val fieldAuto: String, val fieldFormat: String, val fieldClipLen: String, val fieldClipCount: String,
    val fieldSourceFolder: String, val fieldVideo: String, val fieldProject: String, val fieldSilence: String, val fieldTight: String,
    val optional: String, val noProjects: String, val up: String, val selectThis: String, val logTitle: String,
    val tabFile: String, val tabPaste: String, val needField: String, val resultReady: String, val connecting: String,
    val descText2Reel: String, val descBestClips: String, val descMakeReel: String, val descAutocut: String,
    val hasFinal: String,
    // scene editor
    val navEditor: String, val editorTitle: String, val editScenes: String, val sceneN: (Int) -> String,
    val addScene: String, val addLine: String, val moveUp: String, val moveDown: String, val remove: String,
    val lineText: String, val colorLabel: String, val animLabel: String, val sizeLabel: String,
    val speedLabel: String, val motionLabel: String, val durationLabel: String, val startLabel: String,
    val changeClip: String, val noClip: String, val musicLabel: String, val noMusic: String,
    val saveAndRender: String, val saved: String, val unsaved: String, val load: String,
    val totalLen: (String) -> String, val fitsReel: String, val tooLong: String, val sceneCount: (Int) -> String,
    val colorName: (String) -> String, val animName: (String) -> String, val motionName: (String) -> String,
    val loadFailed: String,
    // setup and keywords
    val navKeywords: String, val setupTitle: String, val setupIntro: String, val setupServerUrl: String, val setupApiKey: String,
    val setupShare: String, val setupClip: String, val setupStart: String, val setupPhaseDownload: String, val setupPhaseInstall: String,
    val setupDone: String, val setupContinue: String, val setupNeedServer: String,
    val keywordsTitle: String, val keywordsIntro: String, val keywordsMine: String, val keywordsNone: String,
    val keywordsAddTitle: String, val keywordsWords: String, val keywordsBg: String, val keywordsEn: String,
    val keywordsAdd: String, val keywordsSync: String, val keywordsUpdated: String, val keywordsUpToDate: String,
    val keywordsSharedYes: String, val keywordsSharedNo: String, val settingsCloud: String, val settingsShare: String,
    val settingsApiKeySet: String, val settingsUsage: String, val noticeClose: String,
    val loginTitle: String, val loginEmail: String, val loginPassword: String, val loginGet: String, val loginReplaceAsk: String, val loginReplace: String,
    val loggedIn: String, val logoutBtn: String, val loginRevoked: String, val loginFirst: String, val loginSignup: String, val loginForgot: String,
    val loginTagline: String, val loginHeadline: String, val loginSub: String, val loginShow: String, val loginHide: String,
    val homeHello: String, val homePunches: List<String>, val homeNew: String, val homeNewHint: String, val homeYour: String, val homeEmpty: String, val projNameTitle: String, val projNameLabel: String, val projCreate: String, val projNameEmpty: String, val projNameTaken: String, val projNameLong: String, val projFail: String, val projUpdated: String, val projDelTitle: String, val projDelText: String, val projDelete: String,
    val projStep1: String, val projBack: String, val projLabel: String, val projNext: String,
    val projStepWord: String, val descEditor: String,
    val navSetup: String, val homeSetupWarn: String, val homeSetupBtn: String, val setupLocked: String,
    val setupIntroPhone: String, val setupStartPhone: String, val projOutPhone: String, val setupReadyPhone: String, val rawVideosLabel: String, val rawVideosChoose: String, val rawVideosMore: String, val rawVideosCount: String, val rawVideosHint: String, val backAgain: String, val chooseTextFile: String, val needReelFirst: String, val moreStandalone: String, val moreOthers: String, val clipsTitle: String, val clipsDesc: String, val clipsHint: String, val clipsFind: String, val clipsFirst: String, val navMenu: String, val navMore: String, val setupLocation: String, val setupLocationDefault: String, val setupFreeGb: String, val setupLocationHint: String, val setupLocationReset: String,
    val loginNew: String, val loginCreate: String, val loginForgotLink: String, val loginServer: String,
    val loginBad: String, val loginTooMany: String, val loginDone: String, val loginNeedServer: String,
    // errors
    val errServerDown: String, val errGeneric: String,
)

val StringsHi = Strings(
    appName = "वीडियो मेकर",
    navHome = "होम", navCheck = "सिस्टम जाँच", navText2Reel = "टेक्स्ट से रील", navBestClips = "बेस्ट क्लिप्स",
    navRender = "रील बनाओ", navAutocut = "ऑटोकट", navSettings = "सेटिंग्स",
    start = "शुरू करो", stop = "रोको", retry = "दोबारा कोशिश करो", recheck = "दोबारा जाँचो", openFolder = "फ़ोल्डर खोलो", play = "▶ चलाओ", clearVideos = "वीडियो हटाओ", preparingVideos = "वीडियो तैयार हो रहे हैं…", videosTitle = "आपके वीडियो", videosCount = "%s वीडियो चुने गए", videosHint = "आपकी असली फ़ाइलें नहीं बदलतीं।", totalVideo = "कुल वीडियो: लगभग %s", tl = TimelineStrings("टाइमलाइन संपादक", "दृश्य टाइमलाइन पर बदलो", "काटो", "पीछे", "आगे", "नक़ल", "टेक्स्ट", "वीडियो", "आवाज़", "संगीत", "ज़ूम", "क्रम बदलने को क्लिप खींचो; छोटा-बड़ा करने को किनारे खींचो।", "मीडिया", "शीर्षक", "बदलाव", "प्रभाव", "तत्व", "बँटी स्क्रीन", "एक्सपोर्ट", "जोड़ो", "खोजो", "प्रोजेक्ट मीडिया", "इस्तेमाल में", "जल्द आएगा", "नया", "नया वीडियो", "वीडियो / फ़ोटो जोड़ो", "%s फ़ाइलें चुनी गईं", "बनाओ", "इस फ़ोल्डर में reel.json पहले से है। उसे खोलो।", "पीछे करो", "आगे करो"), ac = PickerStrings(acLang = "वीडियो में बोली गई भाषा", acLangAuto = "अपने आप", oneVideoTitle = "आपका वीडियो", changeVideo = "वीडियो बदलो"), job = JobStrings(viewProgress = "प्रगति देखो", stopAskTitle = "काम रोकें?", stopAskText = "काम अभी चल रहा है। रोकने के लिए ठीक है दबाओ।", ok = "ठीक है", close = "बंद करो", resume = "▶ फिर चलाओ"),
    copyCommand = "कमांड कॉपी करो", chooseFolder = "फ़ोल्डर चुनो", chooseFile = "फ़ाइल चुनो", save = "सहेजो", cancel = "रद्द करो",
    setupResume = "▶ आगे जारी रखो (Resume)", errRestart = "ऐप का कुछ हिस्सा बीच में बदल गया है। ऐप को बंद करके दोबारा खोलो।", errConnect = "ऐप का अंदरूनी सर्वर नहीं मिल रहा। ऐप बंद करके दोबारा खोलो।", elapsedLabel = "बीता समय", stalledWarn = "⚠️ %s सेकंड से कोई नई प्रगति नहीं दिखी। बहुत देर लगे तो Stop दबाकर दोबारा चलाओ।", projCleanup = "अनचाही (बीच की) फ़ाइलें भी हटाओ", projCleanupWill = "हटेंगी", projCleanupNone = "हटाने लायक अनचाही फ़ाइलें नहीं हैं", projKeeps = "ये रहेंगी (final आउटपुट)", projKeepsNone = "कोई final वीडियो नहीं मिला", projPathLabel = "प्रोजेक्ट का फ़ोल्डर (path)", projPathHint = "इस प्रोजेक्ट की सारी फ़ाइलें (रील, वीडियो, क्लिप) इसी फ़ोल्डर में बनेंगी। बाद में बदला नहीं जाएगा।", projPathEmpty = "प्रोजेक्ट का फ़ोल्डर चुनो", projPathTaken = "इस फ़ोल्डर में पहले से एक प्रोजेक्ट है", rawLabelProject = "कच्चे वीडियो का फ़ोल्डर (इस प्रोजेक्ट के लिए याद रहेगा)", projOutFixed = "आउटपुट", workFolder= "कामकाजी फ़ोल्डर (Rew, Output, Export)", workFolderHint= "वीडियो और आउटपुट यहीं बनते हैं। बाहरी ड्राइव चुनो ताकि Mac की जगह न भरे। पुरानी फ़ाइलें अपने आप नहीं हिलतीं।", statusRunning = "चल रहा है", statusDone = "पूरा हुआ", statusFailed = "असफल रहा", statusStopped = "रोका गया",
    stepOf = { i, n -> "चरण $i / $n" },
    timeLeft = { t -> "$t बाकी" },
    checkTitle = "सिस्टम की जाँच", checkAllGood = "सब कुछ तैयार है", checkMissing = "कुछ चीज़ें कम हैं",
    checkRequired = "ज़रूरी", checkOptional = "वैकल्पिक", checkHowToFix = "कैसे ठीक करें",
    checkNoAutoInstall = "ऐप खुद कुछ इंस्टॉल नहीं करता। कमांड कॉपी करके आप खुद चलाइए।",
    homeTitle = "आज क्या बनाना है?", homeRecent = "हाल के प्रोजेक्ट", homeTextToReel = "टेक्स्ट से रील",
    homeBestClips = "बेस्ट क्लिप्स", homeMakeReel = "रील बनाओ", homeAutocut = "ऑटोकट",
    settingsTitle = "सेटिंग्स", settingsLanguage = "भाषा", settingsRawFolder = "रॉ फ़ुटेज फ़ोल्डर",
    settingsOutputFolder = "आउटपुट फ़ोल्डर", settingsServer = "सर्वर का पता",
    fieldTextFile = "टेक्स्ट फ़ाइल", fieldPasteText = "यहाँ टेक्स्ट पेस्ट करो", fieldRawFolder = "रॉ वीडियो फ़ोल्डर",
    fieldOutFolder = "आउटपुट फ़ोल्डर", fieldAuto = "अपने आप", fieldFormat = "फ़ॉर्मैट", fieldClipLen = "हर क्लिप की लंबाई (सेकंड)",
    fieldClipCount = "कितने क्लिप चाहिए", fieldSourceFolder = "वीडियो फ़ोल्डर", fieldVideo = "वीडियो फ़ाइल", fieldProject = "प्रोजेक्ट",
    fieldSilence = "कितनी लंबी चुप्पी काटनी है (सेकंड)", fieldTight = "चुप्पी लगभग पूरी हटाओ (हर चुप्पी के दोनों तरफ़ सिर्फ़ 0.1 सेकंड का ठहराव छोड़ो)", optional = "वैकल्पिक", noProjects = "अभी कोई प्रोजेक्ट नहीं है",
    up = "ऊपर", selectThis = "यही चुनो", logTitle = "विवरण", tabFile = "फ़ाइल से", tabPaste = "पेस्ट करो",
    needField = "यह जानकारी ज़रूरी है", resultReady = "तैयार है", connecting = "जुड़ रहा है…",
    descText2Reel = "लिखा हुआ टेक्स्ट देकर रील का प्लान बनाओ", descBestClips = "कच्चे वीडियो से सबसे अच्छे पल अपने आप चुनो",
    descMakeReel = "तैयार प्लान से पूरा वीडियो बनाओ", descAutocut = "बोलने वाले वीडियो से चुप्पी और रुकावट काटो",
    hasFinal = "वीडियो तैयार",
    navEditor = "दृश्य संपादक", editorTitle = "दृश्य संपादक", editScenes = "दृश्य बदलो", sceneN = { "दृश्य $it" },
    addScene = "दृश्य जोड़ो", addLine = "लाइन जोड़ो", moveUp = "ऊपर", moveDown = "नीचे", remove = "हटाओ",
    lineText = "लिखा हुआ टेक्स्ट", colorLabel = "रंग", animLabel = "एनिमेशन", sizeLabel = "आकार",
    speedLabel = "रफ़्तार", motionLabel = "ज़ूम की दिशा", durationLabel = "समय (सेकंड)", startLabel = "क्लिप में शुरू (सेकंड)",
    changeClip = "क्लिप बदलो", noClip = "क्लिप नहीं चुनी", musicLabel = "संगीत", noMusic = "कोई संगीत नहीं",
    saveAndRender = "सहेजो और रील बनाओ", saved = "सहेजा गया", unsaved = "बिना सहेजे बदलाव", load = "खोलो",
    totalLen = { "कुल $it सेकंड" }, fitsReel = "रील में फ़िट", tooLong = "60 सेकंड से लंबा", sceneCount = { "$it दृश्य" },
    colorName = { when (it) { "gold" -> "सुनहरा"; "white" -> "सफ़ेद"; "red" -> "लाल"; else -> it } },
    animName = { when (it) { "zin" -> "ज़ूम इन"; "zout" -> "ज़ूम आउट"; "fl" -> "बाएँ से"; "fr" -> "दाएँ से"; else -> it } },
    motionName = { when (it) { "in" -> "अंदर"; "out" -> "बाहर"; "left" -> "बाएँ"; "right" -> "दाएँ"; else -> it } },
    loadFailed = "प्रोजेक्ट नहीं खुल पाया",
    navKeywords = "कीवर्ड", setupTitle = "पहली बार का सेटअप",
    setupIntro = "ऐप को चलाने के लिए ज़रूरी औज़ार आपके सर्वर से उतरेंगे और ऐप के अपने निजी फ़ोल्डर में रहेंगे। फिर Python पैकेज और Whisper मॉडल लगेंगे (कई GB, इंटरनेट चाहिए)। इसमें कुछ मिनट लग सकते हैं।",
    setupServerUrl = "सर्वर का पता", setupApiKey = "लाइसेंस / API कुंजी",
    setupShare = "मेरे जोड़े कीवर्ड सर्वर को भेजो, ताकि क्लिप चुनना बेहतर हो (सिर्फ़ कीवर्ड जाते हैं, वीडियो या टेक्स्ट कभी नहीं)",
    setupClip = "CLIP मॉडल भी उतारो (लगभग 1.4 GB, वैकल्पिक: क्लिप को टेक्स्ट से बेहतर मिलाता है)",
    setupStart = "डाउनलोड करो और लगाओ", setupPhaseDownload = "औज़ार उतर रहे हैं", setupPhaseInstall = "पैकेज और मॉडल लग रहे हैं",
    setupDone = "सेटअप पूरा हुआ", setupContinue = "आगे बढ़ो", setupNeedServer = "पहले सर्वर का पता डालो",
    keywordsTitle = "कीवर्ड", keywordsIntro = "यहाँ जोड़े शब्द रील के बैकग्राउंड क्लिप चुनने में सबसे पहले देखे जाते हैं।",
    keywordsMine = "मेरे कीवर्ड", keywordsNone = "अभी कोई कीवर्ड नहीं जोड़ा", keywordsAddTitle = "नया कीवर्ड जोड़ो",
    keywordsWords = "शब्द (कॉमा से अलग)", keywordsBg = "बैकग्राउंड का सुझाव (हिंदी)", keywordsEn = "क्लिप मिलाने के लिए English विवरण",
    keywordsAdd = "जोड़ो", keywordsSync = "सर्वर से नया लाओ", keywordsUpdated = "नई सूची आ गई", keywordsUpToDate = "सूची पहले से नई है",
    keywordsSharedYes = "सर्वर को भेजा गया", keywordsSharedNo = "सिर्फ़ आपके पास", settingsCloud = "क्लाउड सर्वर",
    settingsShare = "मेरे कीवर्ड सर्वर को भेजो", settingsApiKeySet = "कुंजी सहेजी हुई है",
    settingsUsage = "उपयोग की गिनती भेजो (सिर्फ़ कितने काम चले; वीडियो, टेक्स्ट या फ़ाइल कभी नहीं)", noticeClose = "ठीक है",
    loginTitle = "खाते से लॉगिन करो", loginEmail = "ईमेल", loginPassword = "पासवर्ड (कहीं सहेजा नहीं जाता)", loginGet = "लॉगिन करो",
    loginReplaceAsk = "इस खाते की कुंजी पहले से बनी है। नई कुंजी बनाने पर पुरानी तुरंत बंद हो जाएगी (दूसरे डिवाइस पर भी)।", loginReplace = "हाँ, नई कुंजी बनाओ",
    loggedIn = "लॉगिन है ✓", logoutBtn = "लॉगआउट", loginRevoked = "यह खाता बंद है, सहायता से संपर्क करो", loginFirst = "पहले लॉगिन करो", loginSignup = "खाता नहीं है? वेबसाइट पर साइन अप करो:", loginForgot = "पासवर्ड भूल गए? वेबसाइट के Login पेज पर Forgot password दबाओ", loginTagline = "टेक्स्ट से पूरी रील, आपके अपने कंप्यूटर पर।", loginHeadline = "स्वागत है", loginSub = "अपने खाते में लॉगिन करो और रील बनाना शुरू करो।", loginShow = "दिखाओ", loginHide = "छिपाओ", homeHello = "नमस्ते", homePunches = listOf("आज कौन-सी कहानी रील बनेगी?", "एक आइडिया, एक रील — शुरू करें?", "कहानी आपकी, जादू हमारा ✨", "कैमरा, लाइट्स… और आपका टेक्स्ट!", "हर बड़ी रील एक छोटे आइडिया से शुरू होती है।", "आज कुछ ऐसा बनाओ जो सब शेयर करें।", "शब्द लिखो, रील पाओ — बस इतना सा काम।", "बिहार की कहानी, दुनिया की स्क्रीन पर 🎬", "आज का दिन रील बनाने का दिन है!", "आपके पास कहानी है, बाकी हम सँभाल लेंगे।", "छोटी रील, बड़ा असर।", "चलो, आज कुछ नया रचते हैं।", "अच्छी कहानी + अच्छी रील = धमाल 🔥", "स्क्रिप्ट तैयार? तो एक्शन!"), homeNew = "नया प्रोजेक्ट", homeNewHint = "यहाँ से शुरू करो", homeYour = "आपके प्रोजेक्ट", homeEmpty = "अभी कोई प्रोजेक्ट नहीं। ऊपर वाले कार्ड से पहला बनाओ।", projNameTitle = "नए प्रोजेक्ट का नाम", projNameLabel = "प्रोजेक्ट का नाम", projCreate = "बनाओ", projNameEmpty = "प्रोजेक्ट का नाम लिखो", projNameTaken = "इस नाम का प्रोजेक्ट पहले से है", projNameLong = "नाम 60 अक्षर से छोटा रखो", projFail = "प्रोजेक्ट नहीं बना", projUpdated = "बदला", projDelTitle = "यह प्रोजेक्ट हटाना है?", projDelText = "इसका फ़ोल्डर भी हट जाएगा।", projDelete = "हटाओ",
    projStep1 = "पहला कदम", projBack = "वापस", projLabel = "प्रोजेक्ट", projNext = "आगे के कदम जल्द आएँगे",
    projStepWord = "कदम", descEditor = "सीन, टेक्स्ट और मोशन अपने हिसाब से बदलो",
    navSetup = "Tools सेटअप", homeSetupWarn = "Tools अभी पूरे नहीं उतरे। बिना इनके रील नहीं बनेगी।", homeSetupBtn = "सेटअप जारी रखो", setupLocked = "सेटअप पूरा होने तक दूसरी स्क्रीन बंद है",
    setupIntroPhone = "ऐप को Whisper मॉडल चाहिए (लगभग 190 MB)। वह पहले अपने असली स्रोत से उतरेगा, वहाँ से न हो सके तो आपके सर्वर से, और ऐप के निजी फ़ोल्डर में रहेगा। Wi-Fi पर रखो; बीच में रुके तो वहीं से आगे बढ़ेगा।", setupStartPhone = "मॉडल डाउनलोड करो", projOutPhone = "तैयार वीडियो गैलरी के Movies/VideoMaker फ़ोल्डर में रखी जाएगी; बाकी सारा डेटा ऐप के अंदर ही रहेगा।", setupReadyPhone = "Whisper मॉडल ऐप में तैयार है। अब आप सीधे काम शुरू कर सकते हो।", rawVideosLabel = "रॉ वीडियो (वैकल्पिक)", rawVideosChoose = "वीडियो चुनो", rawVideosMore = "और वीडियो जोड़ो", rawVideosCount = "इस प्रोजेक्ट में %s वीडियो हैं", rawVideosHint = "चुने हुए वीडियो ऐप के अंदर प्रोजेक्ट के फ़ोल्डर में कॉपी होते हैं; आपकी असली फ़ाइलें नहीं बदलतीं।", backAgain = "बाहर निकलने के लिए एक बार और Back दबाओ", chooseTextFile = "टेक्स्ट फ़ाइल चुनो", needReelFirst = "पहले Text to Reel चलाओ: उससे reel.json बनती है", moreStandalone = "अलग औज़ार (प्रोजेक्ट की ज़रूरत नहीं)", moreOthers = "बाकी", clipsTitle = "टेक्स्ट के लिए क्लिप", clipsDesc = "वीडियो चुनो; ऐप टेक्स्ट से सबसे सही क्लिप निकालेगा", clipsHint = "आपके प्रोजेक्ट का टेक्स्ट पहले से तैयार है, पर किसी scene में वीडियो नहीं है। यहाँ कुछ वीडियो चुनो। ऐप टेक्स्ट के हिसाब से हर scene के लिए सबसे अच्छा क्लिप चुनकर भर देगा।", clipsFind = "टेक्स्ट से बेस्ट क्लिप निकालो", clipsFirst = "पहले क्लिप निकालो", navMenu = "मेन्यू", navMore = "और",
    setupLocation = "Tools कहाँ लगें", setupLocationDefault = "इस Mac पर (डिफ़ॉल्ट)", setupFreeGb = "GB खाली", setupLocationHint = "बाहरी ड्राइव चुनोगे तो Mac की जगह नहीं भरेगी (करीब 6 GB चाहिए)। ड्राइव जुड़ी रहनी चाहिए।", setupLocationReset = "डिफ़ॉल्ट",
    loginNew = "नए हो?", loginCreate = "खाता बनाओ", loginForgotLink = "पासवर्ड भूल गए?", loginServer = "सर्वर का पता",
    loginBad = "ईमेल या पासवर्ड गलत है", loginTooMany = "बहुत कोशिशें हुईं, थोड़ी देर बाद", loginDone = "कुंजी सहेज ली गई", loginNeedServer = "पहले सर्वर का पता भरो",
    errServerDown = "सर्वर से जुड़ नहीं पाया। Mac पर सर्वर चालू है?", errGeneric = "कुछ गड़बड़ हो गई",
)

val StringsEn = Strings(
    appName = "Video Maker",
    navHome = "Home", navCheck = "System check", navText2Reel = "Text to Reel", navBestClips = "Best Clips",
    navRender = "Make Reel", navAutocut = "Autocut", navSettings = "Settings",
    start = "Start", stop = "Stop", retry = "Try again", recheck = "Check again", openFolder = "Open folder", play = "▶ Play", clearVideos = "Remove videos", preparingVideos = "Preparing your videos…", videosTitle = "Your videos", videosCount = "%s videos selected", videosHint = "Your original files are not changed.", totalVideo = "Total video: about %s", tl = TimelineStrings("Timeline editor", "Edit scenes on a timeline", "Split", "Undo", "Redo", "Duplicate", "Text", "Video", "Sound", "Music", "Zoom", "Drag a clip to reorder; drag its edges to trim.", "Media", "Titles", "Transition", "Effects", "Elements", "Split screen", "EXPORT", "Import", "Search", "Project media", "In use", "Coming soon", "New", "New video", "Add videos / photos", "%s files chosen", "Create", "This folder already has a reel.json. Open it instead.", "Move left", "Move right"), ac = PickerStrings(acLang = "Language spoken in the video", acLangAuto = "Auto", oneVideoTitle = "Your video", changeVideo = "Change video"), job = JobStrings(viewProgress = "View progress", stopAskTitle = "Stop this work?", stopAskText = "Work is still in progress. Press OK to stop it.", ok = "OK", close = "Close", resume = "▶ Resume"),
    copyCommand = "Copy command", chooseFolder = "Choose folder", chooseFile = "Choose file", save = "Save", cancel = "Cancel",
    setupResume = "▶ Resume", errRestart = "Part of the app changed while it was running. Close the app and open it again.", errConnect = "Cannot reach the app's internal server. Close the app and open it again.", elapsedLabel = "Elapsed", stalledWarn = "⚠️ No new progress for %s seconds. If it takes too long, press Stop and run again.", projCleanup = "Also delete unused (intermediate) files", projCleanupWill = "will be deleted", projCleanupNone = "No unused files to delete", projKeeps = "These stay (final output)", projKeepsNone = "No final video found", projPathLabel = "Project folder (path)", projPathHint = "All of this project's files (reel, videos, clips) will be made in this folder. It cannot be changed later.", projPathEmpty = "Choose the project folder", projPathTaken = "This folder already has a project", rawLabelProject = "Raw video folder (remembered for this project)", projOutFixed = "Output", workFolder= "Work folder (Rew, Output, Export)", workFolderHint= "Videos and outputs are made here. Pick an external drive so the Mac does not fill up. Existing files are not moved.", statusRunning = "Running", statusDone = "Done", statusFailed = "Failed", statusStopped = "Stopped",
    stepOf = { i, n -> "Step $i of $n" },
    timeLeft = { t -> "$t left" },
    checkTitle = "System check", checkAllGood = "Everything is ready", checkMissing = "Some things are missing",
    checkRequired = "Required", checkOptional = "Optional", checkHowToFix = "How to fix",
    checkNoAutoInstall = "The app never installs anything itself. Copy the command and run it yourself.",
    homeTitle = "What do you want to make today?", homeRecent = "Recent projects", homeTextToReel = "Text to Reel",
    homeBestClips = "Best Clips", homeMakeReel = "Make Reel", homeAutocut = "Autocut",
    settingsTitle = "Settings", settingsLanguage = "Language", settingsRawFolder = "Raw footage folder",
    settingsOutputFolder = "Output folder", settingsServer = "Server address",
    fieldTextFile = "Text file", fieldPasteText = "Paste your text here", fieldRawFolder = "Raw video folder",
    fieldOutFolder = "Output folder", fieldAuto = "Automatic", fieldFormat = "Format", fieldClipLen = "Length of each clip (seconds)",
    fieldClipCount = "How many clips", fieldSourceFolder = "Video folder", fieldVideo = "Video file", fieldProject = "Project",
    fieldSilence = "Shortest silence to cut (seconds)", fieldTight = "Remove silences almost completely (leave only a 0.1 s pause on each side)", optional = "optional", noProjects = "No projects yet",
    up = "Up", selectThis = "Select this", logTitle = "Details", tabFile = "From file", tabPaste = "Paste",
    needField = "This is required", resultReady = "Ready", connecting = "Connecting…",
    descText2Reel = "Turn your written text into a reel plan", descBestClips = "Pick the best moments from raw footage automatically",
    descMakeReel = "Render the full video from a ready plan", descAutocut = "Cut silences and pauses from a talking video",
    hasFinal = "Video ready",
    navEditor = "Scene editor", editorTitle = "Scene editor", editScenes = "Edit scenes", sceneN = { "Scene $it" },
    addScene = "Add scene", addLine = "Add line", moveUp = "Up", moveDown = "Down", remove = "Remove",
    lineText = "On-screen text", colorLabel = "Color", animLabel = "Animation", sizeLabel = "Size",
    speedLabel = "Speed", motionLabel = "Zoom direction", durationLabel = "Duration (seconds)", startLabel = "Start in clip (seconds)",
    changeClip = "Change clip", noClip = "No clip chosen", musicLabel = "Music", noMusic = "No music",
    saveAndRender = "Save and render", saved = "Saved", unsaved = "Unsaved changes", load = "Open",
    totalLen = { "$it seconds total" }, fitsReel = "Fits a reel", tooLong = "Longer than 60 seconds", sceneCount = { "$it scenes" },
    colorName = { when (it) { "gold" -> "Gold"; "white" -> "White"; "red" -> "Red"; else -> it } },
    animName = { when (it) { "zin" -> "Zoom in"; "zout" -> "Zoom out"; "fl" -> "From left"; "fr" -> "From right"; else -> it } },
    motionName = { when (it) { "in" -> "In"; "out" -> "Out"; "left" -> "Left"; "right" -> "Right"; else -> it } },
    loadFailed = "Could not open the project",
    navKeywords = "Keywords", setupTitle = "First-time setup",
    setupIntro = "The tools the app needs will be downloaded from your server and kept in the app's own private folder. Then Python packages and the Whisper model are installed (several GB, internet needed). This can take a few minutes.",
    setupServerUrl = "Server address", setupApiKey = "License / API key",
    setupShare = "Send the keywords I add to the server so clip matching improves (only keywords are sent, never your videos or text)",
    setupClip = "Also download the CLIP model (about 1.4 GB, optional: matches clips to text better)",
    setupStart = "Download and install", setupPhaseDownload = "Downloading tools", setupPhaseInstall = "Installing packages and models",
    setupDone = "Setup complete", setupContinue = "Continue", setupNeedServer = "Enter the server address first",
    keywordsTitle = "Keywords", keywordsIntro = "Words you add here are checked first when picking background clips for a reel.",
    keywordsMine = "My keywords", keywordsNone = "No keywords added yet", keywordsAddTitle = "Add a keyword",
    keywordsWords = "Words (comma separated)", keywordsBg = "Background hint (Hindi)", keywordsEn = "English description for clip matching",
    keywordsAdd = "Add", keywordsSync = "Get latest from server", keywordsUpdated = "Got a newer list", keywordsUpToDate = "List is already up to date",
    keywordsSharedYes = "Sent to the server", keywordsSharedNo = "Only on this computer", settingsCloud = "Cloud server",
    settingsShare = "Send my keywords to the server", settingsApiKeySet = "Key is saved",
    settingsUsage = "Share usage counts (only how many jobs ran; never videos, text or files)", noticeClose = "OK",
    loginTitle = "Log in to your account", loginEmail = "Email", loginPassword = "Password (never stored)", loginGet = "Log in",
    loginReplaceAsk = "This account already has a key. Creating a new one stops the old one at once (on other devices too).", loginReplace = "Yes, create a new key",
    loggedIn = "Logged in ✓", logoutBtn = "Log out", loginRevoked = "This account is blocked, contact support", loginFirst = "Log in first", loginSignup = "No account? Sign up on the website:", loginForgot = "Forgot your password? Use Forgot password on the website login page", loginTagline = "Turn a script into a finished reel, on your own device.", loginHeadline = "Welcome back", loginSub = "Log in to your account and start making reels.", loginShow = "Show", loginHide = "Hide", homeHello = "Hello", homePunches = listOf("Which story becomes a reel today?", "One idea, one reel — shall we start?", "Your story, our magic ✨", "Camera, lights… and your text!", "Every big reel starts with a small idea.", "Make something today that everyone will share.", "Write the words, get the reel — that simple.", "Stories from Bihar, on the world's screen 🎬", "Today is a reel-making day!", "You bring the story, we handle the rest.", "Short reel, big impact.", "Let's create something new today.", "Good story + good reel = a hit 🔥", "Script ready? Then, action!"), homeNew = "New project", homeNewHint = "Start here", homeYour = "Your projects", homeEmpty = "No projects yet. Make your first with the card above.", projNameTitle = "Name your new project", projNameLabel = "Project name", projCreate = "Create", projNameEmpty = "Write a project name", projNameTaken = "A project with this name already exists", projNameLong = "Keep the name under 60 characters", projFail = "Could not create the project", projUpdated = "Updated", projDelTitle = "Delete this project?", projDelText = "Its folder will be deleted too.", projDelete = "Delete",
    projStep1 = "Step 1", projBack = "Back", projLabel = "Project", projNext = "More steps are coming soon",
    projStepWord = "Step", descEditor = "Edit scenes, text and motion your way",
    navSetup = "Tools setup", homeSetupWarn = "The tools are not fully downloaded yet. Reels cannot be made without them.", homeSetupBtn = "Continue setup", setupLocked = "Other screens are locked until setup finishes",
    setupIntroPhone = "The app needs the Whisper model (about 190 MB). It is downloaded from its original source first, from your server if that fails, and kept in the app's private folder. Stay on Wi-Fi; if it stops it continues where it left off.", setupStartPhone = "Download the model", projOutPhone = "The finished video is saved in the gallery under Movies/VideoMaker; all other data stays inside the app.", setupReadyPhone = "The Whisper model is ready in the app. You can start working right away.", rawVideosLabel = "Raw videos (optional)", rawVideosChoose = "Choose videos", rawVideosMore = "Add more videos", rawVideosCount = "%s videos in this project", rawVideosHint = "Chosen videos are copied into the project folder inside the app; your original files are not changed.", backAgain = "Press back again to exit", chooseTextFile = "Choose text file", needReelFirst = "Run Text to Reel first: it creates reel.json", moreStandalone = "Standalone tools (no project needed)", moreOthers = "Others", clipsTitle = "Clips for your text", clipsDesc = "Pick videos; the app finds the best clip for your text", clipsHint = "Your project's text is ready but no scene has a video yet. Choose some videos here. The app picks the best clip for each scene from the text and fills it in.", clipsFind = "Find best clips from text", clipsFirst = "Find clips first", navMenu = "Menu", navMore = "More",
    setupLocation = "Where to install the tools", setupLocationDefault = "This Mac (default)", setupFreeGb = "GB free", setupLocationHint = "Choose an external drive to keep the Mac's space free (about 6 GB needed). The drive must stay connected.", setupLocationReset = "Default",
    loginNew = "New here?", loginCreate = "Create an account", loginForgotLink = "Forgot password?", loginServer = "Server address",
    loginBad = "Wrong email or password", loginTooMany = "Too many attempts, try again later", loginDone = "Key saved", loginNeedServer = "Enter the server address first",
    errServerDown = "Could not reach the server. Is it running on the Mac?", errGeneric = "Something went wrong",
)

fun stringsFor(lang: Lang) = when (lang) { Lang.HI -> StringsHi; Lang.HINGLISH -> StringsHinglish; Lang.EN -> StringsEn }

/** Composable ke bahar (tools ke sandesh) ke liye chuni hui bhasha. `ProvideStrings` ise set karta hai. */
object AppLang { var current = Lang.EN }

/** `mix` = Hinglish (na do to Hindi wala hi). UI me dikhne wala har text jo `Strings` me nahi, isi se guzre. */
fun tr(en: String, hi: String, mix: String = hi): String = when (AppLang.current) { Lang.EN -> en; Lang.HI -> hi; Lang.HINGLISH -> mix }

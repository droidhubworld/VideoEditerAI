# claude_work.md — VideoMaker का काम-रिकॉर्ड (Android + Desktop)

यह फ़ाइल हमेशा अपडेट रखो। कभी भी इसे पढ़कर काम वहीं से आगे बढ़ाया जा सकता है।
आख़िरी अपडेट: 2026-12-22. चलाने-बनाने के कमांड `docs/RUN.md` में हैं।

**Chat की भाषा:** यूज़र से chat में हमेशा हिंदी में, देवनागरी लिपि में बात करो (यूज़र English या Hinglish में लिखे तब भी)। Code, command और file के नाम जैसे हैं वैसे ही रहें।

**जाँच की doc (पक्का नियम, user 26 दिसंबर 2026):** हर fix या नए option के बाद [docs/test-steps.md](docs/test-steps.md) में उसके जाँचने के क़दम जोड़ना या बदलना ज़रूरी है, उसी बार में, काम पूरा बताने से पहले। हर काम का ढाँचा एक जैसा रखो (फ़ाइल में ऊपर लिखा है), ताकि बाद में उसी से theme वाला page बन सके। User ने phone पर जाँच लिया हो, install हुआ हो या गड़बड़ मिली हो तो `हाल` भी बदलो।

**अभी का काम (26 दिसंबर 2026): सिर्फ़ mobile।** योजना [docs/mobile-fix-plan-v11.md](docs/mobile-fix-plan-v11.md): V11 के 14 बिंदु, popup में timeline, 29 demo video के option और हर video से एक template। एक-एक बिंदु, आपकी जाँच के बाद अगला। Desktop का UI अभी नहीं बदलना है।

**Desktop UI पर काम करना है? पहले [docs/desktop-ui-guide.md](docs/desktop-ui-guide.md) पढ़ो** (क्या बना, क्या बाक़ी, image से मिलाने का तरीका, जाँच)।

---

## 1. प्रोजेक्ट एक नज़र में

- **क्या है:** ऑफ़लाइन Python वीडियो स्क्रिप्ट्स (`/Volumes/MyExternalDrive/VideoEditor/Tools/*.py`) के ऊपर UI। Desktop `.dmg` + Android।
- **Stack:** Kotlin 2.5.0, Compose Multiplatform 1.13.0, Ktor 3.6.2, AGP 9.3.1, JDK 21, Gradle (config cache चालू)।
- **मॉड्यूल:** `:server` (Desktop का स्थानीय सर्वर), `:cloud` (Ktor + Postgres, पोर्ट 8090, React web-app `cloud/web-app`), `:app:shared` (साझा UI), `:app:desktopApp`, `:app:androidApp`, `:core`, webApp।
- **UI की भाषा:** हिंदी (देवनागरी) + English दोनों। हर नया `Strings` field `StringsHi` और `StringsEn` दोनों में जोड़ो।
- **फ़ाइलें folders में रखो:** root में सिर्फ़ entry point।

## 2. बनाने और जाँचने का तरीका (ज़रूरी नियम)

- **सबसे आसान:** `bash scripts/check.sh` अलग copy में सब बनाता और जाँचता है (app चलता हो तब भी सुरक्षित)। नीचे वाला लंबा command `:cloud:test` के लिए है।
- **Desktop ऐप यूज़र खुद चलाता है।** मैं desktop ऐप launch नहीं करता। चलाने का कमांड:
  `cd /Volumes/MyExternalDrive/projects/VideoMaker && ./gradlew :app:desktopApp:run`
- **यूज़र का ऐप चलते समय असली प्रोजेक्ट में rebuild मत करो** (NoClassDefFoundError आता है)। compile/test **scratch copy** में:
  ```
  S=/private/tmp/claude-501/s/120220170917/scratchpad/vmcopy
  rsync -a --delete --exclude build --exclude .gradle --exclude node_modules --exclude cloud-data --exclude .git /Volumes/MyExternalDrive/projects/VideoMaker/ $S/
  cd $S && ./gradlew :app:androidApp:testDebugUnitTest :app:androidApp:assembleDebug :server:test :cloud:test :app:desktopApp:compileKotlin :app:shared:compileKotlinJs :app:shared:compileKotlinWasmJs :app:shared:jvmTest --console=plain 2>&1 | grep -E "^e: |FAILED|BUILD|tests completed"
  ```
  सर्वर tests के लिए `export VIDEOMAKER_HOME=<scratchpad>/th4`। नतीजा हमेशा `build/test-results/*.xml` से गिनो (सिर्फ़ grep पर भरोसा मत करो)।
- **फ़ोन में install:** `adb -s <serial> reverse tcp:8090 tcp:8090` फिर `adb install -r app/androidApp/build/outputs/apk/debug/androidApp-debug.apk`। फ़ोन: `3dd988fd` (CPH2467, Android 15, ~7.5 GB RAM)। डाउनलोड चलते समय install मत करो (ऐप बंद होता है)।
- `assembleRelease` offline नहीं चलता (lint tool डाउनलोड चाहिए); release guard `:app:androidApp:preReleaseBuild` से जाँचा।
- **सुरक्षा:** pip/npm/मॉडल/लाइब्रेरी डाउनलोड से पहले यूज़र की अनुमति। secrets (admin password/token/DB password `cloud/.env` में) कभी chat में नहीं। यूज़र के चलते 8090 cloud / 5173 Vite / desktop ऐप को मैं बंद नहीं करता।

## 2क. Android UI नियम (हमेशा मानो)

- **हर जानकारी वाला संदेश Android पर Toast में दिखे** (जैसे "फिर से Back दबाओ", "सेव हो गया"); अपना अलग banner/डिब्बा स्क्रीन पर नहीं। इसके लिए एक ही common तरीका: `showToast(message, long=false)` (`app/shared/.../SystemBack.kt`, Android में `Toast`)। नया संदेश लिखते समय सीधे यही बुलाओ।
- ग़लती/चेतावनी जो यूज़र को ठीक करनी है, वह स्क्रीन पर ही रहे (text के रूप में)।
- फ़ोन पर edit field का label ऊपर (`AppTextField.kt`); path/folder चुनने वाले खाने नहीं; विज्ञापन की जगह `AdSlot`।

## 3. आर्किटेक्चर

### Desktop
- DMG में ऐप + स्थानीय `:server`। Tools (Python स्क्रिप्ट्स) cloud से उतरकर private फ़ोल्डर में रहते हैं; इस Mac के किसी path पर निर्भर नहीं।
- मॉडल: पहले मूल source, फिर हमारे server का backup; सिर्फ़ **एक** CLIP मॉडल।
- cloud login data PostgreSQL में।

### Android (सब कुछ फ़ोन पर, कोई स्थानीय server नहीं)
- `LocalEngine : Engine` (androidApp) + **MVI** (`MviStore<S,I>` + pure `reduce`)। `JobHost` `ToolRegistry` के `AndroidTool` चलाता है।
- **डेटा:** सब ऐप के निजी `filesDir` में — `config/`, `projects/<id>/`, `models/`, `work/`, `inputs/`। **हर प्रोजेक्ट का अलग फ़ोल्डर** (डेटा मिक्स नहीं); प्रोजेक्ट delete = filesDir से भी delete। `AppPaths.safe()` sandbox।
- **Gallery/Movies में सिर्फ़ तैयार (final) वीडियो:** `Movies/VideoMaker/` (`GalleryExporter`, Android 10+/API 29+ पर बिना permission)। autocut के बाद अपने आप कॉपी होती है।
- **Cloud URL:** `local.properties` की keys `cloud.url.debug` / `cloud.url.release` → `BuildConfig.CLOUD_URL`। release में `https://` अनिवार्य (config-time check)। debug में cleartext सिर्फ़ `src/debug` network_security_config से। नमूना: `local.properties.example` (commit है; असली `local.properties` gitignored — `sdk.dir=/Users/anand/Library/Android/sdk`, `cloud.url.debug=http://localhost:8090`)।
- **न्यूनतम फ़ोन:** 4 GB RAM (≥3.4 GB रिपोर्ट), ≥3 GB खाली जगह, arm64-v8a। minSdk 24।
- **वीडियो काटना:** Media3 1.11.1 (transformer/effect/common), हर टुकड़ा re-encode + जोड़ना, कटों पर 0.05 s fade (`SegmentFade`)। जो Media3 से न हो उसके लिए FFmpegKitNext (अभी ज़रूरत नहीं पड़ी)।
- **Whisper:** whisper.cpp v1.9.6 (MIT) vendored, CPU-only (`app/androidApp/src/main/cpp/`, अपना `CMakeLists.txt` + `whisper_jni.c`); NDK 29.0.14206865, cmake 3.22.1, सिर्फ़ arm64-v8a। मॉडल `ggml-small-q5_1.bin` (190,085,487 bytes, sha256 `ae85e4a9…0411bb`); स्रोत HuggingFace `ggerganov/whisper.cpp`, fallback हमारा cloud `/v1/tools/models/android/`। resume + sha जाँच वाला `ModelDownloader`; चाबी सिर्फ़ अपने server को जाती है।

## 4. Cloud (दोनों प्लैटफ़ॉर्म)

- **Crash रिपोर्ट:** server `CrashLog` → `logs/crash-*.log`; `CrashUpload` हर 5 मिनट (≤5 फ़ाइल/बार) cloud `/v1/crash` पर भेजता है; **cloud स्वीकार करे तो device से फ़ाइल delete**। NoClassDefFoundError/ClassNotFoundException वाली फ़ाइलें भेजे बिना delete। यूज़र के लिए कोई स्विच नहीं (हमेशा भेजना)।
- cloud में `crash_reports` (signature से group) + `settings` tables; **retention डिफ़ॉल्ट 7 दिन** (1–365, admin बदल सकता है)। Admin API: `/api/admin/crashes`, `/crashes/{id}`, DELETE, `/crash-settings`। Admin web screen `AdminBugs.jsx` (🐞 बटन)।
- **Plan:** हर यूज़र का `plan` ("free" डिफ़ॉल्ट)। ऐप के लिए `GET /v1/plan` (X-Api-Key से)। **सिर्फ़ "free" plan पर Android में विज्ञापन**; खरीदा हुआ plan = विज्ञापन/जगह दोनों नहीं।
- मॉडल catalog: `cloud-data/models.json` में Android Whisper entry; `Catalog` में group `android` (Desktop download से बाहर)।
- cloud में नए routes/migrations लेने के लिए **यूज़र को cloud (8090) दोबारा चलाना होगा**।

## 5. अब तक क्या हो चुका है

### Cloud / Desktop-server
- [x] Crash रिपोर्ट cloud पर + admin स्क्रीन + retention (7 दिन) + upload के बाद local delete।
- [x] `GET /v1/plan` + test; Android मॉडल की catalog entry।
- [x] Desktop: Setup स्क्रीन पर keywords स्विच अब डिफ़ॉल्ट **चालू**; सब तैयार हो तो Setup सीधे "पूरा" दिखाता है।

### Android
- [x] ऐप बना, MVI ढाँचा, filesDir प्रति-प्रोजेक्ट, DeviceDoctor (4 GB जाँच), cloud login/notices।
- [x] **Autocut** (पूरा): AudioDecoder/Resampler → SpeechGate → `DeadAir` योजना (Python deadair जैसा नतीजा) → Media3 cut + fade; `--tight` toggle (2–3 s चुप्पी भी काटना, pad 0.1 s); `--lang hi|en|auto` (डिफ़ॉल्ट hi, UI में अभी चुनने का विकल्प नहीं)।
- [x] **Whisper** on-device (JNI) + मॉडल डाउनलोड; असली फ़ोन पर मॉडल उतर चुका ("Done" देखा)।
- [x] तैयार वीडियो गैलरी `Movies/VideoMaker` में (autocut के बाद)। *असली फ़ोन पर Gallery में अभी जाँची नहीं।*
- [x] **फ़ोन UI:** status bar के नीचे से शुरू (safeDrawing insets); नीचे **Bottom navigation** (Home, Best Clips, Make Reel, Autocut, More); More स्क्रीन (बाकी स्क्रीनें + Log out); ऊपर का toolbar और side drawer अभी **छिपे** हैं (कोड हटा, ज़रूरत हो तो दोबारा जोड़ना); Setup में Mac/Python/CLIP/server-address हटे; Logout सिर्फ़ More में; keywords स्विच सिर्फ़ Settings में (डिफ़ॉल्ट चालू); नया डाउनलोड card (बड़ा %, speed/ETA गोलियाँ, log नहीं); dialog 95% चौड़ाई; card के किनारे का gap कम; Home का New-project card छोटा (180 dp); New project dialog में path नहीं (नाम से ही); tool स्क्रीनों में path की जगह "वीडियो गैलरी में जाएगी" वाली लाइन; सब तैयार हो तो Setup सीधे "Setup complete" + Continue।
- [x] **फ़ोन (नवीनतम):** Project स्क्रीन का Back बाईं ओर (बाकी स्क्रीनों जैसा); Screen3D का ऊपर वाला बड़ा icon फ़ोन पर हटा; raw video folder की जगह **कई वीडियो चुनना** (`RawVideosField` + `ManyPicker`) — चुने वीडियो प्रोजेक्ट के `raw/` फ़ोल्डर (filesDir) में कॉपी होते हैं, असली फ़ाइलें नहीं बदलतीं; Text to Reel में Start बटन Format वाली ही लाइन में दाईं ओर (`startInRow`)। *फ़ोन पर चलाकर जाँचना बाक़ी।*
- [x] **System Back (फ़ोन):** `SystemBackHandler` (expect/actual, Android में `BackHandler`)। नियम: More खुला हो → बंद; tool स्क्रीन (प्रोजेक्ट के साथ) → Project; Project/बाकी → Home; **Home पर पहली Back = "फिर से Back दबाओ" संदेश, 2 सेकंड में दूसरी = ऐप बंद** (फ़ोन पर Home→दो Back से launcher पर जाना जाँचा)। नई स्क्रीन जोड़ो तो `App.kt` के back-नियम में भी जोड़ो।
- [x] **Project स्क्रीन:** `reel.json` न बनी हो तो Scene editor और Make Reel बटन धुँधले/बंद ("पहले Text to Reel चलाओ"); Text to Reel चलने के बाद अपने आप खुलते हैं। प्रोजेक्ट के भीतर से खोलने पर Scene editor/Make Reel में folder चुनने और path दिखाने वाले खाने नहीं (प्रोजेक्ट का folder अपने आप)। फ़ोन पर सभी edit field का label ऊपर (`AppTextField.kt`); Text to Reel में "टेक्स्ट फ़ाइल चुनो" बटन tabs की लाइन में; Back बटन ऊपर टिका। *(यूज़र की पुष्टि बाक़ी)*
- [x] **Autocut और Best Clips अब Project से अलग (standalone) हैं:** Project स्क्रीन में सिर्फ़ Text to Reel → Scene editor → Make Reel। फ़ोन पर नीचे की पट्टी = सिर्फ़ Home + More; More के ऊपर "अलग औज़ार" में Autocut और Best Clips, फिर बाकी। Desktop में बगल की पट्टी वैसी ही। दोनों बिना project के चलते हैं (output `Output/<stamp>` में / फ़ोन पर Autocut की वीडियो Gallery में)। Best Clips का `reel.json` ढाँचा आगे Text to Reel से जोड़ने का विकल्प खुला है (अभी नहीं जुड़ा)। फ़ोन पर Best Clips tool अभी बना नहीं।
- [x] **नया चरण "टेक्स्ट के लिए क्लिप" (Screen.Clips, 🎯):** Project स्क्रीन पर सिर्फ़ तब दिखता है जब `reel.json` बनी हो और किसी scene में `video` न हो (`needClips`, `App.kt` में जाँच)। स्क्रीन पर वीडियो चुनो (फ़ोन: `RawVideosField`, desktop: raw folder) → "टेक्स्ट से बेस्ट क्लिप निकालो" reel.json के cards का text जोड़कर `text2reel <text> --out <project> --format <f> --raw <raw> --yes` चलाता है (वही `--raw` मिलान, बाद में)। पूरा होने पर raw project में सेव, `needClips` बंद, चरण गायब। जब तक क्लिप न हों Make Reel बंद ("पहले क्लिप निकालो")। *फ़ोन पर text2reel tool अभी नहीं है, इसलिए यह desktop पर चलेगा; फ़ोन पर बाद में। यूज़र की पुष्टि बाक़ी। Scene editor का UI बाद में बदलेगा।*
- [x] **Desktop makereel की गलती ठीक (`VideoEditor/Tools/makereel.py`):** चुना हुआ start वीडियो के अंत के पास या speed >1 हो तो scene छोटा बनता था और आख़िरी step (check_sheet) पर पूरा Make Reel fail होता था। अब start पीछे खिसकता है और वीडियो फिर भी छोटा हो तो आख़िरी frame रुकता है; cache hash में `v:2`। **Tools cloud पर दोबारा publish करने पड़ेंगे।** अलग test server (port 8799) पर text → `input/text.txt` → text2reel `--raw` → makereel पूरा चलाकर जाँचा (7s video+audio)। DMG (`packageDmg`) बनता है, पर खोलकर नहीं देखा।
- [x] **Scene editor का फ़ोन layout:** scene card ऊपर-नीचे (नाम + ⬆⬇🗑, फिर छोटी तस्वीर + clip नाम + बदलो, फिर पूरी चौड़ाई के control); chips लिपटते हैं (`ChoiceRow`), slider नाम के नीचे। Desktop वैसा ही। फ़ोन पर user जाँचेगा।
- [x] **चलता काम रोकने से पहले पूछो:** `ui/state/RunGuard.kt` + `StopConfirmDialogHost()`; Stop, ✕, Back, नीचे/बगल की patti सब `RunGuard.leave` से। **नया navigation रास्ता भी इसी से।** Stop के बाद **Resume** (`JobRunner.resume`, वही args दोबारा)।
- [x] **Timeline preview में असली playback** (desktop): server `GET /preview-frames` (ffmpeg MJPEG, 24 fps, speed सहित) → `JpegSplitter` → `PreviewPlayer.playReel` (अगला scene पहले से)। आवाज़: `POST /preview-audio` (makereel वाला mix, PCM) → `PreviewSound` (desktop `DesktopAudioOut`, javax.sound)। अभी नहीं: text animation, motion zoom; Android पर आवाज़।
- [ ] **Timeline चरण 5, transitions (बना; फ़ोन पर आपकी जाँच बाक़ी):** फ़ेड, घुलना, सरकना, पोंछना, ज़ूम; 0.5 s, नई clip के शुरू पर पिछली का आख़िरी frame हटता है, इसलिए कुल लंबाई/text/आवाज़ का समय नहीं बदलता। reel.json में `transition`। गणित `timeline/.../model/Transitions.kt` (preview + Android), desktop `makereel.py` में ffmpeg `xfade`। desktop render जाँचा; `makereel.py` का एक पुराना टकराव (एक जैसे scenes) भी ठीक। Tools cloud पर दोबारा publish करने होंगे।
- [ ] **Phone editor नया UI (आपके screenshots जैसा; फ़ोन पर जाँच बाक़ी):** `timeline/.../ui/mobile/`। काला theme; ऊपर घर/export/⋮; बीच की पट्टी से preview बड़ा-छोटा, fullscreen; time वाला pill; text/आवाज़/video पट्टियाँ; clips के बीच transition का गोल बटन; चुनी clip पीली; clip दबाकर खींचने से क्रम; हर tool की sheet में Cancel / Apply to all / Done। Overlay, Sticker, Captions, Voiceover, Opacity, keyframe नहीं रखे (अभी बने नहीं)।
- [ ] Cut पर timeline का झटका (ठीक किया, फ़ोन पर जाँच बाक़ी): player अगली clip पर जाते ही उसका position 0 पिछली clip का मान लिया जाता था, तो playhead पल भर पीछे कूदता था।
- [x] **Cut पर तेज़ भागना, असली कारण (फ़ोन पर log से नापकर ठीक):** कई clips में आवाज़ video से 0.5–0.9 सेकंड देर से शुरू होती है; player आवाज़ की घड़ी पर cut पर आगे कूदता और video के शुरू के frames छोड़ता था (30 frame तक)। preview file में अब `aresample=async=1:first_pts=0` से ख़ामोशी भरती है; output पर `-t` से फ़ालतू frame भी नहीं बनता। दोबारा नाप: तीनों cut पर छलांग नहीं।
- [ ] Cut के बाद 1–2 frame तेज़ चाल (ठीक किया, फ़ोन पर जाँच बाक़ी): playhead अब frame-clock से बराबर चलता है, player के समय से फ़र्क़ धीरे-धीरे मिटता है, और लगातार video clips में गिनती दोबारा शुरू नहीं होती।
- [ ] Play के समय झपकना (ठीक किया, फ़ोन पर जाँच बाक़ी): clip के screen से बाहर जाने पर बाक़ी thumbnails दोबारा load होते थे; अब thumbnails छोटे करके cache, पहले से तैयार, और preview का रंग हर frame पर दोबारा नहीं लगता।
- [ ] Preview में text card का animation (बन गया, फ़ोन पर जाँच बाक़ी): गणित `timeline/.../model/TextAnim.kt` में, export (`CardAnim`) भी वही लेता है। रुके preview में पूरा text टिका दिखता है, Play पर animation।
- [ ] Clip की हरकत (Effects: zoom/pan) preview में नहीं दिखती, सिर्फ़ final video में — ठीक करना है।
- [ ] **Transitions sheet (reference जैसी; फ़ोन पर जाँच बाक़ी):** `ui/mobile/TransitionSheet.kt`; समय 0.2–2.0 s (`transitionSeconds`, clip की आधी लंबाई से ज़्यादा नहीं); चुनते ही उतने समय का preview; sheet की seek bar और play सिर्फ़ उतने ही हिस्से के; Cancel / Reset / Done + Apply to all। ज्यामिति `model/Transitions.kt` (preview + Android export), desktop `makereel.py` xfade।
  - बन गए (11): Dissolve, Fade black, Fade white, Wipe up, Wipe left, Wipe corner, Wipe circle, Wipe radial, Slide left, Slide up, Zoom
- [ ] **बाक़ी transitions (sheet में धुँधले डिब्बे हैं, दबाने पर toast "जल्द आएगा"; एक-एक करके; preview और final video दोनों में चलें तभी चालू करो):**
  - Wipe: Wipe vertical (नीचे), Wipe radial 2, Wipe (दाएँ), Wipe (दूसरा तिरछा), Rubber wipe, Eraser effect, Venetian
  - Slide: Slide right, Slide down, Slide fade, Slide fade R, Slide fade L, Sliding, Smooth
  - Whip/zoom: Whip pan up, Whip pan, Whip pan left, Tunnel zoom, Snap cut, Dynamic (2), Camera (2), After image
  - Split/आकार: Split vertical, Split panel, Grid, Diamond, Double, Hip shapes, Collage, Cinematic, Tear, Cel flame
  - रोशनी: Light burst, Film burn, Exposure (3), Ambient, Crossfade (2)
  - Glitch/pixel: TV glitch, TV glitch 2, Pixels, Pixel sorter (2), OS 95
- [ ] **चुनी clip का toolbar (reference के क्रम/icons में; जो नहीं बने उन पर toast "जल्द आएगा") — एक-एक करके बनाने हैं:**
  - चालू: Split, Delete, Filters, Effects (अभी zoom/pan), Transitions, Volume, Speed, Duplicate, Titles; Rearrange = clip दबाकर खींचने का संकेत
  - [x] 1. Replace (clip की file बदलो) (phone पर जाँच बाक़ी)
  - [x] 2. Rotate (phone पर जाँच बाक़ी)
  - [x] 3. Reverse (phone पर जाँच बाक़ी)
  - [x] 4. Adjust (brightness, contrast, saturation) (phone पर जाँच बाक़ी)
  - [x] 5. Opacity (phone पर जाँच बाक़ी)
  - [x] 6. Extract audio (phone पर जाँच बाक़ी)
  - [x] 7. Audio cleanup (शोर हटाना) (app में जाँच बाक़ी)
  - [x] 8. Voice effects (phone पर जाँच बाक़ी)
  - [x] 9. Remove background — Chroma key + Cut out (phone पर जाँच बाक़ी)
  - तस्वीर वाली clip का toolbar अलग: Split, Delete, Filters, Effects, Adjust, Opacity, Animation, Remove background | Crop, Replace, Duplicate (Overlay बनने पर उसका भी यही)
  - [x] 10. Animation (तस्वीर के आने/जाने की हरकत) (phone पर जाँच बाक़ी)
  - [x] 11. Crop (phone पर जाँच बाक़ी)
- [ ] **Editor के बाक़ी tools — एक-एक करके बनाने हैं** (अभी बटन हैं, दबाने पर toast "जल्द आएगा"; हर एक preview **और** final video दोनों में चलना चाहिए, तभी चालू करो):
  - [x] 1. Overlay: तस्वीर बन गई (phone पर जाँच बाक़ी); video overlay बाक़ी
  - [x] 2. Sticker (phone पर जाँच बाक़ी)
  - [x] 3. Captions (phone पर जाँच बाक़ी) (आवाज़ से अपने-आप)
  - [x] 4. Voiceover (phone पर जाँच बाक़ी) (mic से record)
  - [x] 5. Adjust (brightness, contrast, saturation) (phone पर जाँच बाक़ी)
  - [x] 6. Opacity (phone पर जाँच बाक़ी)
  - [x] 7. Keyframe + Mask (phone पर जाँच बाक़ी)
  - [ ] 8. ज़्यादा video effects (blur, glitch, 3D आदि; अभी Effects में सिर्फ़ zoom/pan)
- [x] Phone editor: preview 60% / timeline वाला हिस्सा 40%; clip सिर्फ़ tap से चुनी जाती है (दोबारा tap या खाली जगह पर tap से हटती है)।
- [ ] **Timeline चरण 4 (बना; editor में आपकी जाँच बाक़ी):** हर clip की speed 0.3–4x, आवाज़ 0–100%, 7 filters (गर्म, ठंडा, श्वेत-श्याम, सीपिया, चटक, उजला, गहरा)। filter की तालिका `timeline/.../model/Filters.kt` और `Tools/makereel.py` में एक जैसी रखनी है। reel.json में `volume`, `filter` (default हो तो नहीं लिखते)। desktop render जाँचा; फ़ोन का export और रंग का मिलान जाँचना बाक़ी। Tools cloud पर दोबारा publish करने होंगे।
- [ ] **फ़ोन पर ffmpeg (preview files के लिए):** FFmpeg 8.1.4 (ffmpeg.org source, LGPL, arm64, 4.8 MB) → `app/androidApp/src/main/jniLibs/arm64-v8a/libffmpeg.so`; दोबारा बनाना: `scripts/build-ffmpeg-android.sh`। preview files 720p, बराबर 30 fps (न चले तो Media3)। Export पहले जैसा। फ़ोन पर नाप: play के बीच 70 ms से लंबे अटकाव सिर्फ़ दो (83 ms); पहले दर्जन भर (73–121 ms)। player का dropped-frame गिनती (6/28/15) नहीं घटी, वजह अभी पता नहीं। रिलीज़ से पहले: ऐप में LGPL notice और FFmpeg source का link देना है।
- [ ] **Phone editor सुधार (फ़ोन पर जाँच बाक़ी):** zoom पर clips के बीच का gap ठीक; cut के झटके के लिए ExoPlayer का video prewarming चालू और speed cut के पल पर। झटका रहा, इसलिए हर clip की 720p preview file भी पहले से बनती है (`PreviewProxies.kt`, app के cache में; export असली file से)। नाप (CPH2467): cut 73–121 ms; गिरे frames preview files से नहीं घटे। दूसरी clip (1000059274) के frames की timing असली file में ही बेतरतीब है (17–136 ms)। desktop preview 24 fps पर बराबर कर देता है, इसलिए वहाँ नहीं दिखता।
- [ ] **Timeline चरण 3, mobile (बना; फ़ोन पर जाँच बाक़ी):** 600dp से तंग screen पर `MobileEditor` + `MobileTimeline` (बीच वाला playhead, pinch zoom, किनारे से trim, क्रम बटन से); Android player `timeline/androidMain/.../NativePlayer.android.kt` (एक ExoPlayer, music `MediaPlayer`); Import videos+photos project के `input/raw` में copy; Scene editor card अब फ़ोन पर भी। cut की रुकावट: `adb logcat -s TimelinePlayer`।
- [x] **Timeline चरण 2, fresh project (desktop):** header में "＋ New" → `NewTimelineDialog` (नाम, folder, 9:16/16:9, कई videos/photos) → project + `reel.json`; Import अब कई clips आख़िर में जोड़ता है; files copy नहीं होतीं (पूरा path); लंबाई `GET /duration` से। अगला: चरण 3 mobile।
- [x] **Timeline library चरण 1:** editor अब module `:timeline` में (model, ops, UI, preview; `timeline/README.md`)। App की तरफ़: `videomaker/timeline/` (`ReelAdapter`, `AppTimelineHost`, `EditorStrings`)। अगला: चरण 2 fresh project।
- [ ] **Timeline library `:timeline` + professional editing** (effects, transitions, speed): `docs/TIMELINE_LIBRARY_PLAN.md`। एक ही player; VideoPro का player code नहीं।
- [ ] **Mobile video editor:** plan `docs/MOBILE_EDITOR_PLAN.md` (5 चरण); यूज़र की हाँ के बाद चरण 1 से।
- [x] **Scene editor में "Timeline editor" card** (desktop): उसी reel.json की timeline सीधे खुलती है; Back से वापस Scene editor।
- [x] **Timeline editor का layout (गहरा theme, desktop):** ऊपर library tabs + EXPORT, preview + `PlayerBar`, `EditorToolbar`, tracks; अपने Canvas icons (`EditorTheme.kt`); इस screen पर बगल की पट्टी नहीं। धुंधले बटन = अभी नहीं बने (crop, speed, color, lock, eye, mic…); Transition/Elements/Split "जल्द आएगा"; Play बिना आवाज़। जाँच तस्वीर: `docs/timeline-editor-preview.png`। अगला: components सुधारना (यूज़र बताएगा)।
- [x] **Timeline editor (desktop, चरण 1–3):** `ui/editor/` (`TimelineModel`, `TimelineView`, `PreviewPane`, `SceneInspector`, `FrameImage`) + `ui/screens/TimelineScreen.kt`; सब commonMain में (तंग स्क्रीन का layout तैयार, फ़ोन पर अभी entry नहीं)। पुरानी screens नहीं बदलीं; entry सिर्फ़ desktop पट्टी के नीचे। reel.json ही data; draft/undo ऐप बंद होने तक। बाक़ी: waveform, चलता preview, फ़ोन पर चालू करना।
- [x] **Android crash रिपोर्ट → cloud:** `logging/` (`CrashStore`, `CrashUpload`, `CrashReporter`): uncaught crash, job की असली नाकामी (exit 1 / exception), Android 11+ पर native crash / ANR / memory kill। Login हो तब हर 5 मिनट (desktop जैसा); file के नाम, path, token छिपे; job का log (बोला हुआ text) नहीं जाता। अभी बाक़ी: usage telemetry + keywords sync।
- [x] **अलग progress स्क्रीन अब सब में (फ़ोन):** Text to Reel, Scene editor, Make Reel भी (`RunSection`)। Scene editor में चुने वीडियो/संगीत save पर `project/inputs` में जाते हैं (`ProjectScope.adoptText`), वरना 2 दिन बाद prune होकर "video not found" आता।
- [!] **"No video found" (Autocut दूसरी बार):** default output `projects/Output/…` को `ProjectScope` project मानकर चुनी वीडियो वहाँ खिसका देता था; अब "Output" project नहीं माना जाता, और गुम file का नाम picker से हट जाता है (2026-12-16)।
- [!] **Whisper धीमा / 0% पर अटका दिखे:** debug build में `ggml` -O0 पर बनता था; `cpp/CMakeLists.txt` में `-O3 -DNDEBUG` सब targets पर (2026-12-16)। armv8.2 dotprod/fp16 flags **नहीं** लगाए (पुराने फ़ोन crash करेंगे)।
- [!] **`Strings` में सीधा नया field मत जोड़ो** (255 parameter सीमा, ClassFormatError) — `JobStrings` / `PickerStrings` जैसे समूह में।
- [x] **Best Clips की अलग progress स्क्रीन (फ़ोन):** `ui/components/ProcessScreen.kt` (RunPanel + `AdSlot(Medium)`), `ToolForm(processScreen = true)`; बंद करने पर काम चलता रहता है, "प्रगति देखो" से वापस। बाक़ी tools पर लगाना हो तो यही flag।
- [x] **फ़ोन पर Autocut का UI:** `OneVideoPicker` (system picker), चुप्पी `− / +` (0.10–2.00, 0.05 के कदम), बोली गई भाषा हिंदी / English / Auto (`--lang`, सिर्फ़ Android); transcript cache अब भाषा के नाम से (`<video>.<lang>.transcript.json`)।
- [x] **तीन भाषाएँ (English default, हिंदी, Hinglish):** `Lang.HINGLISH` + `i18n/StringsHinglish.kt`; चुनी भाषा याद रहती है (`app.lang`, FormMemory)। `Strings` से बाहर के संदेश (Android tools) `tr(en, hi, hinglish)` से — **नया संदेश हमेशा `tr` या `Strings` से, सीधा हिंदी literal नहीं।** नया `Strings` field तीनों instance में। Desktop के Python tools के संदेश अभी नहीं बदले।
- [x] **वीडियो चुनने पर loader + विज्ञापन:** `ui/components/ImportLoader.kt` (कई वीडियो और एक वीडियो, दोनों)। Free user: विज्ञापन load होने पर काम शुरू (4s तक न आए तो भी), loader कम से कम `adWaitSec` (default 5, admin 0–30); paid: सिर्फ़ copy तक, विज्ञापन नहीं। Cloud: `GET /v1/plan` → `plan, ads, adWaitSec`; admin पैनल **/admin/ads** (`/api/admin/ad-settings`, settings table: `ads_enabled`, `ad_wait_seconds`)। अभी कोई ad SDK नहीं — असली SDK के load-callback से `AdSlot(onLoaded)` बुलाना। **cloud (8090) दोबारा चलाना होगा।**
- [x] **Best Clips का फ़ोन layout साफ़:** वीडियो का dabba (गिनती + चुनो/हटाओ), लंबाई और गिनती `− / +` से।
- [x] **फ़ोन पर Best Clips (चरण A, बिना मॉडल):** `tools/bestclips/` — `ClipScorer.kt` (bestclips.py का score/चुनाव, `BestClipsTest` Python की golden से मिलाता है), `VideoAnalyser.kt` (MediaCodec से 5 frame/s), `BestClipsTool.kt` (clips/, highlight.mp4, contact_sheet.jpg, report.txt, draft reel.json, Gallery), `Media3ClipMedia.kt`। Text to Reel भी अब इसी से clip चुनता है। More → Best Clips में बिना project के कई वीडियो चुनो/हटाओ (`Engine.inputFolder`)। फ़ोन पर probe से जाँचा: desktop जैसे ही पल (0.2s के अंदर); 14s के 2 वीडियो, 4 clips = 28s। **चरण B (CLIP, मतलब से मिलान) बाक़ी** — ONNX Runtime download से पहले अनुमति लेनी है।
- [x] **user ने फ़ोन पर जाँचा (2026-12-16):** Make Reel और Scene editor से वीडियो बनाकर ▶ Play ठीक चलता है।
- [x] **फ़ोन पर Play:** वीडियो बनने पर (Make Reel, Scene editor, Autocut) "Open folder" की जगह **▶ Play** → पूरी स्क्रीन का player (`ui/components/VideoPlayer.kt`, Android में `VideoView`, नई library नहीं)। फ़ोन पर file path नहीं दिखता।
- [x] **फ़ोन पर Make Reel:** `tools/makereel/` — `ReelSpec.kt` (reel.json + animation/zoom गणित, card.html और makereel.py वाला), `CardRenderer.kt` (Canvas पर text card), `Media3ReelRenderer.kt` (crop+zoom+रंग+text overlay+music, एक ही export), `MakeReelTool.kt` (final.mp4 → Gallery `Movies/VideoMaker/<project>.mp4`)। Tests पास (Android 42/0)। फ़ोन (CPH2467) पर अस्थायी probe से render पास (UI से अभी user जाँचेगा)। desktop से कम: -14 LUFS आवाज़ level, check_sheet.jpg, scene-wise cache।
- [x] फ़ोन पर Text to Reel में वीडियो चुने हों तो वे cards में **क्रम से बाँटे** जाते हैं (`ClipSpreader`) — content देखकर चुनना (bestclips/CLIP) अभी बाक़ी।
- [x] **फ़ोन पर Text to Reel (planner):** `tools/text2reel/ReelPlanner.kt` (cards, समय, style, background सुझाव — Python text2reel.py के वही नियम) + `Text2ReelTool.kt` (reel.json + plan.txt) + `assets/bg_keywords.json` (desktop वाली फ़ाइल की कॉपी; Tools में बदले तो असेट भी बदलो) + user के अपने rules (`config/keywords.json`)। `Text2ReelTest` Python की golden फ़ाइल से 28 cards मिलाता है (Tools बदलें तो golden दोबारा बनाओ)। **बाक़ी:** वीडियो के content से क्लिप चुनना (bestclips/CLIP)।
- [x] **Project का `input/` फ़ोल्डर:** यूज़र ने जो दिया वह एक जगह — `<project>/input/text.txt` (हर Start पर वही एक फ़ाइल बदलती है, नई-नई text फ़ाइलें नहीं बनतीं; Engine `saveText(content, projectPath)`, server `/text` में `project`) और `<project>/input/raw/` (फ़ोन पर चुने वीडियो की कॉपी)। Desktop पर raw folder यूज़र के अपने folder का संदर्भ ही रहता है (भारी वीडियो कॉपी नहीं होते)। क्लिप निकालने वाली स्क्रीन भी वही `input/text.txt` इस्तेमाल करती है। पुराने प्रोजेक्ट का `raw/` वहीं रहता है (migrate नहीं किया)। server test जोड़ा (43/43)।
- [x] **विज्ञापन की जगह (placeholder, कोई SDK नहीं):** नीचे की पट्टी के ऊपर 50 dp banner; Setup में 250 dp बड़ा खाना। `ui/components/AdSlot.kt`, `AdSize`; `SessionState.adsOn` plan से तय।
- [x] tests: Android 36/36 पास, cloud 40/40, server 42/42 (आख़िरी पूरी run)।

## 6. जो अभी जाँचना बाक़ी है (यूज़र खुद UI देखकर बताएगा)

- हाल के फ़ोन-UI बदलाव (More का रंगीन background, Setup का "तैयार" text) देखकर पुष्टि।
- असली फ़ोन पर **autocut की पूरी run**: Whisper से cuts, Media3 आउटपुट, 0.05 s fade, `--tight`, गति; वीडियो का Gallery में दिखना।
- फ़ोन पर वीडियो चुनने (picker) का flow।

**नोट (यूज़र का तरीका):** फ़ोन/Desktop पर जाँच यूज़र खुद करेगा और नतीजा बताएगा — इसलिए ऊपर की जाँच-सूची "यूज़र की पुष्टि बाक़ी" मानो। यूज़र जो बताए उसके हिसाब से ठीक करो; बिना कहे अपनी तरफ़ से फ़ोन पर परीक्षण की माँग मत करो। ख़ास तौर पर बाक़ी: raw वीडियो चुनना (कॉपी होना, गिनती), Text to Reel में Start बटन की जगह, System Back का Tool→Project→Home क्रम, More का नया रंगीन background, autocut की पूरी run।

## 7. आगे का काम (क्रम से)

**Android**
1. फ़ोन पर autocut की पूरी run की पुष्टि (speed, cuts, Gallery) और नए तीनों progress screens।
2. CLIP (ONNX Runtime Mobile; सिर्फ़ **एक** CLIP मॉडल, मूल source से; download से पहले यूज़र की अनुमति)।
3. ~~Android से usage telemetry + keywords sync~~ — बन गया (नीचे "Telemetry और keywords sync (Android)")।
4. Whisper और तेज़ — dotprod/fp16 पहले हो चुके; अब fallback `best_of=1`। छोटा/fast model बाक़ी (download की अनुमति चाहिए)।
5. असली विज्ञापन SDK — **पहले यूज़र की अनुमति**, फिर `AdSlot` के अंदर।
6. खरीदे हुए plan का तरीका (cloud में plan बदलने का रास्ता अभी नहीं है)।
7. Play release के लिए signing keystore; पुराने Android (API <29) के लिए Gallery export।
(हो चुके: भाषा विकल्प, Best Clips, Text to Reel, Make Reel, Scene editor फ़ोन पर।)

**Desktop**
1. यूज़र की चलती ऐप में नए बदलाव (Setup का सीधा "पूरा", keywords डिफ़ॉल्ट चालू) देखना।
2. cloud (8090) दोबारा चलाना ताकि नए routes/migrations लें और Android मॉडल की mirror डाउनलोड हो (190 MB)।
3. Tools को cloud पर दोबारा publish करना (ज़रूरत हो तो); DMG बनाना; Card rendering तेज़ करना (वैकल्पिक)।
4. iOS compile (वैकल्पिक, बाद में)।

## 8. हाल की ग़लतियों से सीख (दोबारा न दोहराओ)

- **Android का regex (ICU) Java जैसा नहीं:** `(?U)` flag से फ़ोन पर `ExceptionInInitializerError` आया (JVM unit test पास थे)। Unicode space के लिए `[\s\p{Z}]`, और `]` को escape करो। Android पर चलने वाला नया कोड फ़ोन पर भी चलाकर जाँचो (`app_process` probe से बिना UI के हो सकता है; फ़ोन पर Make Reel render इसी तरह पास हुआ: 7s reel ~10s में)।
- build के बाद नतीजा-फ़ाइलें (XML) ज़रूर गिनो; grep खाली = पास नहीं।
- `local.properties` पर `cp local.properties.example local.properties` से `sdk.dir` का नमूना रह जाता है — असली path भरना ज़रूरी।
- Release-guard `doFirst` में न रखो (config cache टूटता है); config-time पर `gradle.startParameter.taskNames` से जाँचो।
- Compose में `windowInsetsPadding(safeDrawing)` स्क्रॉल के अंदर लगाओ; ऊपर की patti हो तो नीचे `consumeWindowInsets`।

### Timeline editor: Overlay (तस्वीर) — बन गया
- जोड़ना: phone में main toolbar → Overlay (या "Add overlay" पट्टी); desktop में Elements tab। अभी सिर्फ़ तस्वीर (PNG की पारदर्शिता बनी रहती है)।
- preview पर दबाकर चुनो, उंगली से खिसकाओ, दो उंगली से छोटा-बड़ा; पट्टी पर खिसकाना और पीले handles से समय घटाना-बढ़ाना।
- चुनने पर: Split, Delete, Replace, Duplicate चलते हैं; Filters, Effects, Adjust, Opacity, Animation, Remove background, Crop अभी toast।
- reel.json: `overlays: [{image,start,duration,x,y,width}]`; `model/Timeline.kt` (Overlay), `ui/OverlayLayer.kt`, phone export `Media3ReelRenderer.pictureOverlay`, desktop `Tools/makereel.py` (Tools दोबारा publish करने होंगे)।
- जाँचा: build + tests, desktop render के frames, editor की desktop तस्वीर। phone पर जाँच बाक़ी।
- [ ] बाद में: video overlay (picture-in-picture)।
- सुधार (आपकी जाँच के बाद): समय में टकराने वाली हर overlay की अलग पंक्ति (`TimelineModel.overlayLanes`); चुनी हुई पट्टी सीधे खिसकती है, बाक़ी दबाकर रखकर; handles video clip जैसे। desktop पर drag करके जाँचा, phone पर बाक़ी।
- पंक्तियाँ आपकी मर्ज़ी की: पट्टी ऊपर-नीचे खींचकर किसी भी पंक्ति में (टकराए तो ऊपर की खाली पंक्ति); reel.json में `lane`; ऊपर की पंक्ति video पर भी ऊपर। खींचते समय किनारे/playhead पर चिपकती है (हरी लकीर); पट्टी में तस्वीर की filmstrip।
- Overlay वाला हिस्सा (video पट्टी नीचे स्थिर): ऊपर-नीचे scroll; हर पंक्ति के आगे (timeline के शुरू में) ≡ से पंक्ति का क्रम और 👁 से छुपाना (`hidden`, preview + दोनों export); खींचते समय हरी लकीर हमेशा; उठाई पट्टी उंगली के साथ, छोड़ने पर animation; किनारे के पास auto-scroll।
- [ ] बाद में: आवाज़ पंक्ति पर 🔊 mute (reference में है)।
- पंक्ति बदलने पर अदला-बदली: दूसरी पंक्ति में टकराने वाली पट्टी आपकी पुरानी पंक्ति में आती है, न टकराए तो दोनों एक पंक्ति में। आँख और ≡ screen के बाएँ किनारे पर।
- ≡ से पंक्ति खींचना: उठाई पंक्ति सबसे ऊपर बनती है, उंगली के साथ लगातार चलती है, बाक़ी सरककर जगह देती हैं; किनारे पर auto-scroll (खिसकाव दो बार जुड़ने वाली खामी ठीक)।

### Timeline editor: Sticker — बन गया
- Sheet: खोज, Stickers / GIFs / Emoji; हर एक में 5 अपने animated (16 frame, 12 fps)। phone: Sticker बटन; desktop: Elements tab।
- overlay जैसा ही चलता है (`image: "sticker:<id>"`); toolbar में Replace से दूसरा sticker। overlay/sticker अब text के ऊपर बनते हैं।
- चित्र `scripts/make_stickers.py` से बनते हैं (हमारे अपने; कोई बाहरी art नहीं): `timeline/.../composeResources/files/stickers` और `Tools/stickers`। `publish-tools.sh` अब stickers भी भेजता है — Tools दोबारा publish करो।
- [ ] बाद में: और stickers, असली GIF / अपनी sticker file import, पूरा emoji set।

### Timeline editor: Captions — बन गया
- Sheet (reference जैसी): Audio source, बोली की भाषा, अनुवाद, 14 styles (All / Word by word / Line by line), Cancel / Apply style / Generate।
- आवाज़ से text: phone पर `whisper/CaptionsTool.kt` (whisper.cpp; model Setup से), desktop पर `Tools/captions.py`; दोनों job `captions`।
- दिखना: preview `ui/CaptionLayer.kt`, phone export `CaptionPainter.kt`, desktop `textanim/rendercaptions.js` + `makereel.py`। हिसाब `model/Captions.kt` (makereel.py में वही सूत्र)।
- timeline पर नीली पंक्ति; line दबाकर text सुधारो या हटाओ। reel.json: `captions: {style, look, lines}`।
- सीमाएँ: शब्द का समय अंदाज़े से (लंबाई के अनुपात में); अनुवाद सिर्फ़ English; Voiceover source बाद में; clips बदलने के बाद captions अपने-आप नहीं खिसकते (दोबारा Generate)।
- Tools दोबारा publish करो (captions.py, rendercaptions.js, makereel.py)।

#### Captions की रफ़्तार (फ़ोन CPH2467 पर नापा, 26s आवाज़)
- पहले ~340s (और पूरी video सुनता था, यानी उससे भी ज़्यादा) → अब भाषा चुनी हो तो ~50s।
- सिर्फ़ timeline वाले हिस्से, जोड़कर एक बार (`--part from length file`; वापस बाँटना `Captions.unjoin`)।
- ggml के CPU backend अलग-अलग .so (`GGML_CPU_ALL_VARIANTS`); dotprod/fp16 अपने-आप (Autocut का Whisper भी तेज़ हुआ)।
- सिर्फ़ तेज़ cores (`WhisperEngine.threads()`), `temperature_inc = 0.4`।
- Auto-detect धीमा है (~90s); भाषा चुनना तेज़। शोर/गाने पर text बेमतलब आता है।
- ठीक किया: सुनते समय style के नमूनों का animation बंद (वह डेढ़ core खाता था); Cancel अब Whisper को तुरंत रोकता है; % के साथ बीता समय।
- प्रगति का % अब बीच में अंदाज़े से बढ़ता है (95% तक), क्योंकि Whisper सिर्फ़ 30s का हिस्सा पूरा होने पर बताता है।
- ठीक किया: Whisper का आधा कटा अक्षर app को crash कराता था (NewStringUTF); अब text bytes में आता है। Cancel फ़ोन पर जाँचा: Whisper तुरंत रुकता है।
- Generate दबने पर sheet हटकर प्रगति dialog में (% , समय, Cancel); dialog सिर्फ़ Cancel से बंद होता है।

### Timeline editor: Voiceover — बन गया
- toolbar में Voiceover → लाल button: video बिना आवाज़ के चलती है, mic record होता है; दोबारा दबाओ या video ख़त्म हो तो रुकता है।
- timeline पर गुलाबी पंक्ति: दबाकर आवाज़ कम-ज़्यादा / playhead पर ले जाना / हटाना; देर तक दबाकर खिसकाना। नया record पुराने की जगह लेता है।
- फ़ाइल: project के `input/voice/` में; reel.json: `voices: [{audio,start,duration,volume}]`।
- Mic: phone `voice/PhoneMic.kt` (m4a, RECORD_AUDIO इजाज़त), desktop `DesktopMic.kt` (wav)।
- आवाज़: preview (Android MediaPlayer, desktop server `preview-audio`), phone export Media3, desktop `makereel.py`। voiceover हो तो music 35%।
- Captions का Audio source "Voiceover" भी चालू।
- जाँचा: desktop final video, editor तस्वीरें (नक़ली mic)। **बाक़ी:** असली mic (phone/desktop) और phone export। Tools दोबारा publish करो।

- 17 दिसंबर: package `com.jugnuclip.app` (छोटे अक्षर)। फ़ोन पर install करके पुराने app का data (41 फ़ाइलें, ~912 MB) copy किया और paths सुधारे; पुराना app अभी लगा है। ध्यान: system check 3 GB खाली जगह माँगता है, models पहले से हों तब भी।
- App icon: logo 05 (कैंची + film वाले पंख), स्रोत `docs/logo/jugnu-05.png`। `scripts/make_icon.py apply . 05` से सब platforms के लिए बनता है। स्रोत सिर्फ़ 375px है; साफ़ बड़े आकार के लिए 1024px+ फ़ाइल चाहिए।
- Web-app pages `/privacy`, `/terms`, `/delete-account` (मतलब `web-app/src/i18n/legal.js`, संपर्क `support@eduversam.in`, mailbox Hostinger में बनाना बाक़ी)। `POST /api/auth/delete` से खाता और जुड़ा data मिटता है; app के Settings में तीनों link। बाक़ी: cloud को public HTTPS पर चलाना, ईमेल inbox, Play Console का Data safety form।
- Ads: privacy policy में Google AdMob (Android) लिख दिया है; SDK जुड़ चुका है। बाक़ी: AdMob app ID + banner/medium ad unit ID, `play-services-ads` + consent (UMP), `app-ads.txt`, Play Console में Contains ads / Advertising ID / Data safety।
- AdMob (Android): app ID `ca-app-pub-6961806150629393~9079607494`; `jugnu_bottom_banner` `ca-app-pub-6961806150629393/1723861652`; `jugnu_loader_medium` (300×250) `ca-app-pub-6961806150629393/7525843516`। debug build में सिर्फ़ Google की test IDs। `cloud/web-app/public/app-ads.txt` बना दी है। SDK जुड़ा है (`androidApp/.../ads/AdMobAds.kt`, ads 25.6.0, UMP 4.0.0)।

### Voiceover record screen, teleprompter, voiceover row — बन गया (17 Dec 2026, फ़ोन पर जाँच बाक़ी)
- सिर्फ़ phone layout (desktop पर पुरानी नीचे वाली patti)। `ui/mobile/Teleprompter.kt`; record का logic `rememberVoiceSession` (`ui/VoicePanel.kt`) में, दोनों जगह एक।
- Voiceover दबाने पर: preview + play/split/undo/redo + timeline + "Voiceover / Tap or hold to record" + script बटन, लाल record बटन, ✓। Tap = चालू/बंद; दबाए रखो = छोड़ते ही बंद।
- Teleprompter card: सिर्फ़ preview के अंदर खिसकता है (✥), नीचे की पट्टी से ऊँचाई, ⚙ से Speed और Text size, text दबाने पर पूरी editor sheet + Done। record के समय script अपने-आप ऊपर चलती है। script save नहीं होती (editor खुला रहने तक)।
- Timeline: हरी Voiceover row (music के ठीक ऊपर; लहरें सजावटी, असली waveform नहीं)। दबाओ = चुनो: पीले किनारों से trim, नीचे menu — Split, Delete, Volume, Duplicate चालू; Fade, Audio cleanup, Voice effects पर "जल्द आएगा"। देर तक दबाकर खिसकाना पहले जैसा।
- `reel.json` के voices में नए optional field `from`, `total` (split/trim)। preview (Android, desktop server), phone export, `Tools/makereel.py` — सब `from` मानते हैं। **Tools cloud पर दोबारा publish करना बाक़ी।**
- जाँचना बाक़ी (फ़ोन): असली mic record, hold-to-record, keyboard के ऊपर Done, card खिसकाना, split/trim के बाद preview और export की आवाज़।

### 17 Dec 2026: फ़ोन पर जाँच पूरी, main menu
- यूज़र ने फ़ोन पर जाँच लिया: voiceover (record, hold, teleprompter, Done), voiceover row (trim/split/export आवाज़), captions/overlay/sticker/transitions export, "Test Ad"। ऊपर के हिस्सों में लिखा "फ़ोन पर जाँच बाक़ी" इन चीज़ों के लिए अब पूरा माना जाए।
- Phone का main menu (कोई clip/पट्टी न चुनी हो): Text, Sound, Overlay, Sticker, Captions, Voiceover | Canvas, Aspect ratio। Aspect ratio = पहले वाला format sheet; **Canvas (पीछे का background) अब बना है** (नीचे "Canvas background")। Filters/Effects अब clip चुनने पर; media जोड़ना timeline के + से।
- अगला: clip tools — Replace, Rotate, Opacity, Crop; फिर Reverse, Extract audio, Animation, Adjust।

### 17 Dec 2026: clip tools — Replace, Rotate, Opacity, Crop (फ़ोन पर जाँच बाक़ी)
- Video और photo दोनों clip के menu में। Replace = नई file, बाकी सब (text/filter/crop) वही, लंबाई नई video से ज़्यादा नहीं। Rotate = हर tap पर 90° (घुमाने के बाद frame भरता है)। Opacity = काले पर्दे पर हल्का, "Apply to all" के साथ। Crop = Zoom (1–3x) + दाएँ-बाएँ / ऊपर-नीचे; free rectangle वाला crop नहीं।
- `reel.json` scene में optional `rotate, opacity, zoom, panX, panY`। preview (`PreviewPane.Framed`), phone export (Media3), desktop `makereel.py` तीनों। **Tools cloud पर दोबारा publish करना बाक़ी।**
- जाँचा: build/tests; desktop export के filters test video पर; preview screenshot में rotate + opacity। **नहीं जाँचा:** फ़ोन पर video (TextureView) का घुमाव/crop, Media3 export, Replace का picker।
- बाक़ी tools: Reverse, Extract audio, Animation, Adjust, Audio cleanup, Voice effects, Remove background (model चाहिए), Fade, Canvas।

### 17 Dec 2026: clip tools — Extract audio, Animation, Adjust (फ़ोन पर जाँच बाक़ी)
- **Extract audio:** clip की आवाज़ voiceover पट्टी पर ("Sound" नाम), clip चुप। कोई नई file नहीं (`Voice.source` = वही video)। सिर्फ़ 1x speed वाली clip, और पट्टी पर उस जगह कुछ न हो।
- **Animation:** In/Out — Fade, Zoom, Left, Right, Bottom, Top (0.5s)। `model/ClipAnim.kt`; preview, Media3, `makereel.py`।
- **Adjust:** Brightness, Contrast, Saturation, Warmth; "Apply to all"। `Filters.look`; reel.json में `brightness…` और desktop के लिए तैयार `look`।
- जाँचा: build/tests; desktop export के animation filters test video पर। **नहीं जाँचा:** नई sheets का UI, फ़ोन preview, Media3 export। **Tools cloud पर दोबारा publish करना बाक़ी।**
- **Reverse बाक़ी:** फ़ोन के `libffmpeg.so` में `reverse, areverse` filter नहीं हैं। `scripts/build-ffmpeg-android.sh` में जोड़कर दोबारा बनाना होगा; उसके लिए ffmpeg-8.1.4 source download करना पड़ेगा (यूज़र की अनुमति बाक़ी)।

### 17 Dec 2026: Reverse (सिर्फ़ phone)
- `scripts/build-ffmpeg-android.sh` में `reverse, areverse` filter और `concat` demuxer जोड़े; source `ffmpeg-8.1.4.tar.xz` (ffmpeg.org, sha256 `8155bdaf6640bfcec206d543a152832d1737a225eb64edf7d9e4f912f0f04bac`)। `libffmpeg.so` दोबारा बना।
- `engine/ClipReverser.kt`: 1-1 सेकंड के टुकड़े उलटकर जोड़ता है (memory कम), आवाज़ अलग से उलटी; नई file project के `input/raw` में, clip उसी को दिखाती है (Undo से असली वापस)। progress dialog में Cancel। 1080 से बड़ी video 1080 पर।
- जाँचा: यही ffmpeg commands फ़ोन पर test video से (frames उलटे, आवाज़ साथ, bt709 tag)। **नहीं जाँचा:** app के अंदर बटन, असली camera video। HDR video के रंग फीके/बदले दिख सकते हैं।
- Release से पहले LGPL notice में इसी source का link देना है।

### 17 Dec 2026: Opacity — overlay पर भी, नई sheet (फ़ोन पर जाँच बाक़ी)
- `ui/mobile/OpacitySheet.kt`: toolbar की जगह card (Apply to all का गोला, ✓, 50% पर निशान); preview और timeline दिखते रहते हैं। clip और overlay दोनों; पूरा बदलाव एक Undo।
- `Overlay.opacity` → reel.json `overlays[].opacity`; preview, Media3, `makereel.py`। **Tools cloud पर दोबारा publish करना बाक़ी।**
- जाँच PDF: `/Volumes/MyExternalDrive/VideoEditor/docs/JugnuClip-clip-tools-test.pdf`

### 17 Dec 2026: Adjust — पूरी sheet, 13 options (फ़ोन पर जाँच बाक़ी)
- `ui/mobile/AdjustSheet.kt`: icons की पट्टी, ruler (−100..100), Warmth/Tint/Blue tone के रंगीन slider, Sharpen/Vignette 0..100, Apply to all, ✓। एक Undo।
- `Clip.adjust: Map` (`model/Adjust.kt`); reel.json scene `adjust` + desktop के लिए `look`। रंग वाले 9 color matrix से; Highlights/Shadows/Sharpen/Vignette: Android preview `DetailEffect` (API 33+), export `DetailShader` (GL), desktop `makereel.py`।
- सीमाएँ: Skin tone और Blue tone सीधे matrix वाले अंदाज़े हैं; desktop export का Vignette preview से थोड़ा अलग दिखेगा।
- जाँचा: build/tests, sheet का screenshot, desktop filters test frame पर। **नहीं जाँचा:** फ़ोन का shader (preview और export दोनों)। **Tools cloud पर दोबारा publish करना बाक़ी।**
- Adjust की पट्टी: बीच वाला अपने-आप चुना जाता है (snap), tap करने पर वही बीच में आता है, किनारे धुंधले, click का ripple नहीं (card के गोले और ✓ पर भी)। फ़ोन पर उँगली से scroll की जाँच बाक़ी।

### 17 Dec 2026: Rotate — पूरी screen (फ़ोन पर जाँच बाक़ी)
- `ui/mobile/RotateScreen.kt`: toolbar का Rotate अब पूरी screen खोलता है: preview पर pinch (zoom 1..4, घुमाना, खिसकाना), grid और बाहर grey घेरा, play + clip का seek bar, −180..180 slider, 90° उल्टी घड़ी बटन, Cancel / Reset / Done। पूरा बदलाव एक Undo।
- `rotate` अब कोई भी पूरा degree; frame हमेशा भरा रहता है। Preview `PreviewPane.Framed`, export `tools/makereel/TurnedFill.kt`, desktop `makereel.py` `turned_fit`।
- जाँचा: build/tests, screen के screenshot, desktop filter test frame पर। **नहीं जाँचा:** फ़ोन पर उँगलियों का gesture, video player का तिरछा घूमना, Media3 export। **Tools cloud पर दोबारा publish करना बाक़ी।**
- **बदलाव:** घुमाने पर अपने-आप zoom नहीं होता; तस्वीर 0° वाले नाप में घूमती है, खाली जगह काली, बाहर का हिस्सा grey और सफ़ेद किनारा। grid सिर्फ़ preview पर उँगली लगने पर। zoom सिर्फ़ pinch से। slider −180 पर टिकता है (`rotate` अब −180..180)। `TurnedFill` का नाम `Turned`।

### 17 Dec 2026: Crop — पूरी screen (फ़ोन पर जाँच बाक़ी)
- toolbar का Crop अब `RotateScreen(cropping = true)`: "Pinch to crop and move your media", pinch zoom, उँगली से चारों तरफ़, grid, seek bar, Cancel/Reset/Done। पुरानी Crop sheet (`Panel.CROP`) हटाई।
- खिसकाव का नया हिसाब `model/Framing.kt` (test `FramingTest`): frame से जितना बाहर बचा उतना खिसकता है, इसलिए चौड़ा video बिना zoom के भी दाएँ-बाएँ होता है। export: `Turned` (Media3), `placed_fit` (makereel.py)।

### 17 Dec 2026: Main video clip का menu reference के क्रम में
- Split, Delete, Filters, Effects, Adjust, Opacity, Remove background, Transitions | Volume, Audio cleanup, Voice effects, Extract audio | Speed, Reverse, Rotate, Replace, Rearrange, Duplicate (18) | हमारे extra: Animation, Crop, Titles।
- "Filter" का English नाम "Filters"। photo clip का menu वैसा ही है।
- Extract किए audio की पट्टी पर अब "♪ Extracted audio" (पहले "Sound")।
- Reverse का dialog अब पूरी screen: title, चेतावनी, लाल गोल progress, नीचे ad (`LocalAdSlot`, plan वालों को नहीं), सबसे नीचे Cancel; back से बंद नहीं होता। फ़ोन पर जाँच बाक़ी।

### 17 Dec 2026: Audio cleanup (app में जाँच बाक़ी)
- clip और voiceover के menu से: card में Off / Reduce noise, Apply to all, ✓। `AudioCleaner.kt` ffmpeg से नई file बनाता है (video copy, आवाज़ `highpass=f=80,afftdn=nr=20:nf=-30`); `Clip.original` / `Voice.original` में पुरानी file, Off करने पर वही लौटती है। preview और export में अलग से कुछ नहीं करना पड़ता।
- जाँचा (Mac के ffmpeg से): शोर क़रीब 20 dB घटा, बोली वैसी ही। desktop पर यह button काम नहीं करता (सिर्फ़ Android)।
- FFmpeg 8.1.4 दोबारा download (sha256 पहले वाले से मिला) और `highpass,afftdn` के साथ बनाया। फ़ोन पर command line से जाँचा: शोर घटा, बोली वैसी, video copy। `BusyDialog.kt` = पहले का ReverseDialog।
- **बदलाव:** popup (card) हटाया; button दबाते ही progress, दोबारा दबाने पर असली आवाज़ (toast)। Apply to all अब नहीं। Cancel का test `AudioCleanerTest` (process रुकता है, .part हटती है); फ़ोन पर Cancel की जाँच बाक़ी।
- फ़ोन पर Cancel जाँचा (17 Dec): रद्द run के बाद कोई ffmpeg process, .part या अधूरी file नहीं बची। **ठीक किया:** हर source की एक ही साफ़ file (`<नाम>_clean_<size>`), दोबारा लगाने पर वही तुरंत लगती है। पहले बनी `_clean_<समय>` copies फ़ोन पर पड़ी रहेंगी।
- फ़ोन पर Cancel खुद दबाकर जाँचा (17 Dec 22:10, नया build): 32% पर Cancel, FFmpeg 0.7 सेकंड के अंदर बंद, कोई नई या .part file नहीं, clip पहले जैसी। progress के नीचे Test Ad भी दिखा।

## Voice effects (17 Dec)
- clip और voiceover दोनों पर: None, Deep, Chipmunk, Echo, Robot, Phone, Cave। progress और Cancel वाली screen वही; Audio cleanup के साथ भी लग सकता है (हर बार असली file से बनता है, `AudioFx`)।
- सिर्फ़ Android (desktop पर processing नहीं)।
- बाक़ी: libffmpeg.so को नए filters (lowpass, volume, asetrate, atempo, aecho, afftfilt) के साथ दोबारा बनाना — ffmpeg-8.1.4 source download की अनुमति चाहिए। तब तक फ़ोन पर effect नहीं लगेगा।
- libffmpeg.so नए filters के साथ दोबारा बनाया (17 Dec 22:15); फ़ोन पर command से सब effects चले। app के अंदर से जाँच install के बाद।
- 17 Dec: tasveer wali grid (4 column, apni drawings) aur nayi awaazein Alien, Ghost, Helium, Monster (kul 11); chunte hi us clip ka hissa play hota hai, dobara dabane par fir.

## Timeline scroll aur LeakCanary (17 Dec)
- Naap (phone, debug build, pehle): 344 frame me 28% janky, 90th percentile 65ms.
- Sudhar: scroll ke har kadam par poori timeline dobara nahi banti (`MobileTimeline` samay lambda se, 96dp ke `anchor` par cheezein, beech me sirf khiskana). Install ke baad dobara naapna baaki.
- LeakCanary 2.14 sirf debug build me (memory leak; scroll ki atkan isse nahi pakadti).
- Tez swipe par momentum (fling) joda: pehle ungli uthte hi timeline ruk jati thi (ek swipe ≈ 5-6 sec).
- Timeline ke thumbnail frame aadhe: paas ke 6 khaanon me ek hi frame (`SHARE = 6`, lagbhag 16%).

## Overlay ke tools (17 Dec)
- Menu reference jaisa: Split, Delete, Filters, Effects, Adjust, Opacity, Animation, Remove background | Volume, Audio cleanup, Voice effects, Extract audio | Speed, Reverse, Crop, Replace, Duplicate.
- Bane: Filters, Adjust (highlights / shadows / sharpen / vignette chhod kar), Animation, Crop (zoom + pan sliders); preview, Android export aur makereel.py teeno me (desktop export test clip par jancha).
- Aawaz / raftaar wale 6 button "sirf video clip par" toast dikhate hain (overlay abhi sirf tasveer / sticker). Effects aur Remove background: jald.

## Video overlay (17 Dec)
- Overlay me ab video bhi: Volume, Audio cleanup, Voice effects, Extract audio, Speed, Reverse; Effects (zoom in/out, left/right) tasveer aur video dono par.
- Preview: Android me apna chhota ExoPlayer (`preview/OverlayVideo`), baaki platform par frame. Export: Android `VideoFrames` (MediaMetadataRetriever; dheema ho sakta hai), makereel.py; aawaz voiceover ki tarah milti hai.
- Jaanch: desktop export test clip par (samay, speed, aawaz, crop + effect). Phone par preview aur export abhi nahi jaanche.
- Baaki: Remove background (model download, anumati chahiye).

## Crop screen (17 Dec)
- Poori screen (`ui/mobile/CropScreen.kt`): 3x3 jaali, kone/kinare khincho, andar se khiskao, do ungli se chhota-bada, Original/Free/1:1/4:5/16:9/9:16/5:4, Reset. Clip aur overlay dono.
- reel.json: `crop: [x,y,w,h]`. Kata hissa frame me poora baithta hai (kinare kaale). Android (Media3 Crop) aur makereel.py dono me.
- Jaanch: desktop export aur screen ka screenshot. Phone par abhi nahi.
- Crop: डब्बा हमेशा screen की चौड़ाई पर fit; छोड़ते ही video zoom होकर fit। दो उँगली से zoom और move, एक उँगली से अंदर खींचकर move। image clip और image overlay पर भी यही (sticker पर नहीं)।

## Auto save (17 Dec)
- Timeline editor: बदलाव के 1.2s बाद reel.json अपने-आप save। डिफ़ॉल्ट चालू; phone में ⋮ menu और desktop header में "Auto save" switch (याद रहता है, key `editor.autosave`)।
- चालू हो तो phone पर Save button सिर्फ़ save fail होने पर। Phone/desktop पर अभी जाँचा नहीं।
- Video overlay crop: preview में TextureView को डब्बे में काटा (`clipToBounds`)।

## Export "Codec exception" (17 Dec)
- वजह: phone (SM6375) पर C2_NO_MEMORY; editor के preview player decoder पकड़े रहते थे और resource manager ने export के codec छीन लिए।
- Fix: export के दौरान TimelineEditor compose से हटता है; output H.264 (पहले input जैसा HEVC)।
- बाक़ी: video overlay के frame MediaMetadataRetriever से हर बार नया decoder लेते हैं (धीमा, memory भारी)। phone पर export दोबारा जाँचना है।

## Effects grid (17 Dec)
- Clip और overlay दोनों पर 4 column grid, Apply to all, ✓ (`ui/mobile/EffectsSheet.kt`, `model/Effects.kt`)। एक समय में एक effect (`motion` field)।
- **बने (14):** Slow zoom in/out, Slow pan L/R/U/D, Camera shake, Night vision, X-ray, Vivid, Teal & orange, Nostalgia, Infrared film, Flashes। (पहले 4 थे, 10 नए।)
- **बाक़ी (grid में हैं, दबाने पर "जल्द आएगा"):** Blurred, Aura, Edge blur, Fisheye, Glass, Prism, Mirror, Ghost image, Light leak, Lens flare, Old film, Film cuts, Torn paper, Crumpled paper, Tiles, Magnify, Spin, Stretch blur, Thermal, Retro TV, 1994, 3D glasses।
- Preview में clip की harkat अब दिखती है (पहले सिर्फ़ export में थी)।
- जाँच: desktop export में सब effects सही; grid का screenshot। फ़ोन पर preview और export अभी नहीं।

## Animation screen (reference video जैसा) — 2026-12-18

**माँग:** reference screen-recording जैसी Animation screen; अभी 10 नई animations, बाक़ी पर "जल्द आएगा"। Effects screen में कोई बदलाव नहीं।

### Process (आगे भी इसी तरह)
1. Video से 1 fps की contact sheet: `ffmpeg -i video.mp4 -vf "fps=1,scale=220:-1,tile=6x3" sheet%02d.png` — पता चला कि screen "Animation" की है, tabs In / Out / Combo।
2. हर tile को काटकर 8 fps की पट्टी (`crop=96:96:x:y,fps=8,tile=16x1`) — इससे हर animation की चाल दिखती है।
3. चाल को गणित में लिखा: `timeline/.../model/ClipAnim.kt` (preview और Android render यही चलाते हैं), उसकी नकल `VideoEditor/Tools/makereel.py` (`anim_parts`, `combo_parts`)।
4. Build + test, फिर desktop export से frames निकालकर और screen का screenshot लेकर जाँच।

### क्या बना
- `ui/mobile/AnimationSheet.kt`: ✕ (सब वापस), ✓ (रखो), In / Out / Combo, Apply to all, 5 column की चलती tiles। clip और overlay दोनों पर।
- पुरानी 6: fade, zoom, left, right, up, down।
- नई In/Out 6: zoomup, spin, swing, spinfly, rise, bounce।
- नई Combo 4 (पूरी clip पर): c_sway, c_pulse, c_float, c_rock। Combo `animIn` में `c_` से रखा जाता है; Combo चुनने से In/Out हट जाते हैं।
- `AnimPose` में `turn` (घुमाव) जुड़ा: preview, overlay, Android export, desktop export।
- पुराना Animation panel और overlay sheet का animation हिस्सा हटाया।

### बाक़ी ("Soon" toast) और tiles की गिनती
Video में scroll करके गिनी गई rows (5 column, "None" के अलावा): **In 56, Out 41, Combo 22**। grid में अब ठीक इतनी tiles हैं।
- बनी हुई: In 12, Out 12, Combo 4। बाक़ी Soon: In 44, Out 29, Combo 18 (`ClipAnim.SOON_IN / SOON_OUT / SOON_COMBO`)।
- Soon tile भी चलती है (`ui/mobile/SoonThumb.kt`: 16 तरह की झलक, दिशा बदलकर) और ऊपर दाएँ "Soon" निशान है। यह झलक सिर्फ़ tile की है, video पर अभी कुछ नहीं लगता।
- grid lazy है: सिर्फ़ दिखने वाली tiles चलती हैं।
- नई animation बनाते समय: `ClipAnim` + `makereel.py` में जोड़ो; Soon की गिनती अपने-आप घटेगी।

### जाँच
- हुआ: build + tests; desktop export में नई animations; screen का screenshot।
- बाक़ी: फ़ोन पर install करके tiles की चाल, replay, और export।
- reference में tiles पर sample photos हैं; हमारे app में उसी clip का frame दिखता है (दूसरों की तस्वीरें copy नहीं कीं)।

## Remove background (Chroma key) — 2026-12-18

**माँग:** reference जैसी screen: Cut out / Chroma key / None, pin से रंग चुनना, Intensity, seek और play, Cancel / Done। Android 10 और ऊपर हर version पर चले।

### क्या बना
- `ui/mobile/KeyScreen.kt`: पूरी screen। clip, photo clip और overlay पर (sticker पर नहीं)।
- `model/ChromaKey.kt`: reel.json में `"chroma": "00c000:50"` (रंग : intensity 0..100)। सूत्र ffmpeg के `chromakey` (रंगीन) और `colorkey` (काला / सफ़ेद) जैसा।
- कटा हिस्सा: clip पर काला; overlay पर नीचे का video दिखता है।

### कहाँ कैसे लगता है
- Video preview (Android, हर version): `preview/KeyTextureView.kt` — player OpenGL से होकर बनता है।
- रुकी तस्वीर: Android 13+ और desktop पर shader, पुराने Android पर CPU से कटी नकल।
- Android export: clip पर `ChromaEffect` (GL), overlay पर pixel से।
- Desktop export: `makereel.py` का `chroma_filter`।

### जाँच
- हुआ: build + tests; desktop export (green screen और काला background); screen का screenshot (desktop)।
- बाक़ी: फ़ोन पर live preview (खासकर `KeyTextureView`), pin से रंग चुनना, फ़ोन का export।

### बाक़ी काम
- iOS / web पर live preview नहीं।

## Cut out (AI से background हटाना) — 2026-12-18

### Model कैसे चुना (तीनों आपकी अनुमति से download, एक ही frame पर परखे)
- MODNet quantized (6.6 MB): **बेकार**, बच्चे का ज़्यादातर हिस्सा कट गया।
- MediaPipe selfie (0.46 MB): तेज़, पर नीचे के हिस्से में चूक।
- **MODNet पूरा (25.9 MB, Apache 2.0): चुना।** 512 (लंबी भुजा) पर सबसे अच्छा; 896 पर उल्टा ख़राब। Mac पर ~0.1 s / frame।
- Library: onnxruntime-android 1.32.0 (MIT)। APK ~49 MB हो गया।

### ढाँचा
- Mask **एक बार** बनता है: `<video का folder>/.cutout/<file>/00012.png` (alpha), 15 प्रति second; photo का एक। preview और export वही पढ़ते हैं (`model/Cutout.kt`)।
- reel.json: `"chroma": "cut"`।
- फ़ोन: `cutout/CutoutMaker.kt` (model पहली बार Hugging Face से, sha256 पक्का; बीच में रोक सकते हैं)। Export से पहले छूटे mask अपने-आप बनते हैं।
- Preview: `KeyTextureView` में mask texture; रुकी तस्वीर पर `ui/Matte.kt`।
- Export: फ़ोन पर `MatteEffect` (clip) और pixel (overlay); desktop पर `Tools/cutout.py` + `makereel.py`।
- साथ में ठीक हुआ: अजीब अनुपात वाली video में `setsar=1` न होने से desktop export टूटता था।

### जाँच
- हुआ: build + tests; desktop export (clip, video overlay, photo overlay)।
- बाक़ी: **फ़ोन पर सब कुछ** — model download, mask की रफ़्तार, preview, export।

### ध्यान रखें / बाक़ी
- इस Mac के `Tools/venv` में onnxruntime नहीं है (`setup_tools.py` में जोड़ दिया); बिना उसके desktop export बिना काटे बनता है और ⚠ लिखता है।
- Desktop app के preview में Cut out नहीं दिखता, सिर्फ़ export में।
- `Tools/cutout.py`, `makereel.py`, `setup_tools.py` cloud पर दोबारा publish करने हैं; model की backup `v1/tools/models/android/modnet.onnx` पर रखनी है।
- Play Store / LGPL notice के साथ onnxruntime (MIT) और MODNet (Apache 2.0) का notice जोड़ना है।
- MODNet इंसानों के लिए है; सामान / जानवर पर भरोसेमंद नहीं।

## Volume screen (reference image जैसी) — 2026-12-18
- एक ही screen clip, video overlay और voiceover तीनों के लिए: scale 0–200%, Fade In / Fade Out (0–5 s), Apply to all, Mute; ✕ वापस, ✓ रखो (`ui/mobile/VolumeSheet.kt`)।
- Voiceover का "Fade" button भी यही screen खोलता है (पहले "Coming soon" था)। पुराने Volume panel / dialog हटाए।
- गणित एक जगह: `model/Loudness.kt`। reel.json: `volume` अब 0–2, नए `fadeIn`, `fadeOut` (scene, overlay, voice)। Split पर fade सिर्फ़ बाहरी किनारों पर रहता है।
- Export: फ़ोन `GainProcessor.kt`; desktop `makereel.py` (`fades`)। Preview: फ़ोन पर 100% से ऊपर `Booster.kt` (LoudnessEnhancer); desktop preview server में `afade`।
- "Removing background" के text से "model" शब्द हटाया।
- साथ में ठीक हुआ: एक ही scene वाली reel का desktop export check sheet पर टूटता था।
- जाँच: build + tests; desktop export में 150% और fade नापे; screen की तस्वीर। **फ़ोन पर बाक़ी**: आवाज़, fade, 100% से ऊपर, export।


## कई voiceover track — 2026-12-18
- Extract audio पर अब "no room on the voiceover track" नहीं आता: जगह भरी हो तो नई track बनती है (`Voice.lane`, reel.json `"lane"`)। Duplicate और एक के ऊपर दूसरी खिसकाने पर भी यही।
- खाली track अपने-आप हट जाती है। नया record पहली track पर होता है और बाक़ी tracks को नहीं छेड़ता।
- गणित `model/Voices.kt` (test `VoiceLaneTest.kt`)। Export / preview सब tracks को मिलाकर बजाते हैं।
- जाँच: build + tests, screen की तस्वीर (दो tracks)। फ़ोन पर बाक़ी।

## Speed: Normal और Curve (reference images जैसा) — 2026-12-18
- **Normal:** 0.1x–5x scale। speed बदलने पर video का हिस्सा वही रहता है, लंबाई बदलती है ("Duration: पहले → अब")।
- **Curve:** None, Customize (5 बिंदु ऊपर-नीचे), Highlight, Montage, Jump cut, Flash in, Flash out, और extra: **Hero, Bullet, Pulse, Slow end**। Apply to all, ✕ / ✓।
- Main video clip और **video overlay** दोनों पर (photo पर toast)। Overlay की लंबाई बदलने पर track में जगह न हो तो वह दूसरी track पर जाता है; उसकी आवाज़ भी curve पर चलती है।
- गणित `model/SpeedCurve.kt` (32 बराबर टुकड़े); `Clip.curve`, `Clip.speed` = औसत। reel.json: `curve`, `speeds` (`makereel.py` के लिए)। Split पर curve के दो हिस्से (`id@a-b`)।
- Export: फ़ोन `SpeedProvider` (Media3), desktop `curve_filters`। Preview: फ़ोन पर player की speed चलते-चलते बदलती है; desktop app पर 8 टुकड़े।
- जाँच: build + tests (`SpeedCurveTest`); desktop export में bullet curve के 10/50/90% पर सही frame नपा; screen की तस्वीरें।
- बाक़ी: **फ़ोन पर** preview (speed बदलते समय आवाज़ अटकती है या नहीं) और export। Curve वाली clip / overlay पर Extract audio नहीं होता। Overlay curve: desktop export में तीन जगह frame नापे; फ़ोन पर बाक़ी।

## Speed → Customize screen — 2026-12-18
- Customize दबाने पर सारे curve cards छिप जाते हैं, पूरा हिस्सा editor का; ✕ के पास **← back** (phone का back भी) cards वापस लाता है।
- **Point जोड़ना:** "+ Add point" (सबसे चौड़े खाली हिस्से के बीच) या graph की खाली जगह दबाकर; अधिकतम 12। **हटाना:** point चुनकर "− Remove" (सिरे के दो नहीं हटते)।
- Point अब ऊपर-नीचे के साथ दाएँ-बाएँ भी खिसकता है। `curve` = `"c:जगह:speed,..."`।
- जाँच: build + tests, screen की तस्वीरें (जोड़ना, चुनना)। उँगली से खींचना **फ़ोन पर बाक़ी**।

## Mask और Keyframe — 2026-12-18
**Mask** (toolbar में "Mask": video clip, photo, overlay)
- None, Liner, Mirror, Circle, Rectangle, Rounded, Heart, Star + extra: Diamond, Triangle, Hexagon, Cross, Flower; **Reversal**।
- Preview पर: खींचो = खिसकाओ, दो उँगली = नाप/घुमाव, नीचे वाला गोल button = नरम किनारा।
- Code: `model/Mask.kt`, `ui/mobile/MaskSheet.kt`; `mask` = `"shape:x,y,w,h,turn,feather,reverse"`। Cut out के साथ भी चलता है।

**Keyframe**
- ◆ button: playhead पर keyframe जोड़ो/हटाओ। Keyframe हों तो preview पर खींचना/चुटकी और Opacity उसी पल के keyframe में जाते हैं (खिसकाव, नाप, घुमाव, पारदर्शिता)।
- दो keyframe के बीच curve button → **Keyframe Curves** (None + quad/cube/back/overshoot/elastic/bounce + extra: sine in/out/in-out, expo in/out), चलते बिंदु के साथ।
- काटना, बायाँ trim और speed बदलना keyframe को साथ रखते हैं।
- Code: `model/Motion.kt`, `ui/mobile/KeySheet.kt`।

**Export:** फ़ोन `Media3ReelRenderer` (`ShapeEffect`, `Keys.pose`); desktop `makereel.py` (`shape_mask`, `track_expr`; reel.json में `maskShape`, `keyTrack`)। पुरानी प्रति: scratchpad `makereel.before28.py`।

**जाँच:** build + tests (`MotionMaskTest`), desktop export के frames (गोला/सितारा mask, खिसकना-बढ़ना-घूमना-धुंधलाना), screens की तस्वीरें।
**बाक़ी / सीमा:** फ़ोन पर सब कुछ (preview, उँगली से खींचना, export); mask पर keyframe नहीं; sticker पर mask नहीं; घुमाई/crop की हुई clip पर mask की रेखा थोड़ी अलग जगह दिख सकती है; editor के ये button सिर्फ़ phone layout में। Cloud पर Tools दोबारा publish करने हैं।
- Mask के cards अब 4 column की scroll वाली grid में (पहले एक पट्टी थी)। — 2026-12-18

## Editor सुधार (फ़ोन की जाँच से) — 2026-12-18
1. Main clip चुनते ही playhead उस clip के शुरू पर।
2. Overlay की सबसे ऊपर की पंक्ति और समय वाले pill के बीच 14dp जगह (`TOP_GAP`); चुनी पंक्ति भी उतनी नीचे रुकती है।
3. ◆ button: playhead keyframe पर हो तो icon "−" वाला (हटाने जैसा), रंग वही। Clip पर heere **सिर्फ़ चुनी clip/overlay पर**, 4dp आगे, और playhead जिस पर हो वह peela।
4. Overlay main track के end से आगे नहीं: खिसकाने, किनारा खींचने और `placeOverlay` तीनों में सीमा।
5. End पर trim के बाद lane कूदना: कारण पक्का नहीं मिला (नमूने में lane नहीं बदला); सीमा लगने से overlay के end से आगे जाने वाली स्थिति हट गई। फ़ोन पर दोबारा देखना बाक़ी।

## Export error "Empty list doesn't contain element at index -1" — 2026-12-18
- कारण: Customize का curve-रूप बदला ("c:1.0,3.0,0.4" → "c:जगह:speed,...") और पुराना रूप पढ़ा नहीं जाता था; speed की सूची खाली → export में `speeds[-1]`। (फ़ोन की project reel.json में scene 3 पर पुराना रूप मिला।)
- ठीक: `SpeedCurve.parse` पुराना रूप भी पढ़ता है; export में `SpeedCurve.exists` से जाँच। टेस्ट `oldCustomCurveStillWorks`।
- सीख: string का रूप बदलो तो पुराना रूप पढ़ना ज़रूर बनाए रखो।
- Keyframe के heere 15dp; playhead उस पर हो तो 5% और बड़े (15.75dp) और peele।

## Timeline zoom frame तक — 2026-12-18
- Zoom अधिकतम 200 → 480 dp/second (1 frame ≈ 16dp); 120 से ऊपर ruler frame में: हर frame की छोटी रेखा, कुछ frames पर "18 f" (italic), पूरे second पर समय।
- समय वाले pill में भी frame: "0:00 20 f / 1:09 07 f" (frame छोटे italic में)। 30 fps माना है।
- सीमा: clip की लंबाई अब भी 0.1 s की इकाई में कटती/trim होती है; frame-सटीक trim बाक़ी। फ़ोन पर जाँच बाक़ी।
- समय वाला pill छोटा (ऊँचाई घटी), bold; ruler के नीचे halki रेखा, pill और ruler उसके ऊपर ही। — 2026-12-18


## Telemetry और keywords sync (Android), Whisper, CLIP — 2026-12-18
- **Usage telemetry:** `usage/UsageTelemetry.kt` — सिर्फ़ ginti (`job:<script>`), platform, version, बेनाम install id; file/text/folder का नाम कभी नहीं (script का नाम `[a-z0-9_]{1,30}` न हो तो गिना ही नहीं जाता)। `JobHost.start` हर job गिनता है। Settings का `shareUsage` बंद हो तो कुछ नहीं जाता (गिनती भी रुकती है)। cloud `/v1/usage` पर 201 न मिले तो ginti लौट आती है।
- **Keywords sync:** `usage/KeywordSync.kt` — cloud `/v1/keywords` (ETag; 304 = कुछ नहीं) → `config/bg_keywords.json`; Text to Reel पहले यही पढ़ता है, वरना ऐप के साथ आई asset। ग़लत file से पुरानी अच्छी file नहीं बिगड़ती। Settings का sync बटन भी यही चलाता है (login चाहिए)। **Android पर signature जाँच नहीं** (Ed25519 API 33 से पहले नहीं); release में https अनिवार्य और file सिर्फ़ शब्द-नियम हैं।
- **Keyword सुझाव:** नया rule जोड़ने पर `shareKeywords == true` और login हो तो `/v1/keywords/suggest` को जाता है (desktop जैसा)।
- `usage/BackgroundSync.kt`: login हो तो हर 10 मिनट usage, हर घंटे keywords (`MainActivity` में शुरू)।
- Tests: `UsageSyncTest` (ginti/retry/बंद स्विच/ETag/ख़राब file) पास।
- **Whisper:** `whisper_jni.c` में `greedy.best_of = 1` (fallback पर 5 decoder चलते थे)। फ़ोन पर नापा नहीं। Flash-attention CPU पर बंद रहता है (whisper.cpp ख़ुद), इसलिए बेकार। बाक़ी: छोटा model (tiny/base) विकल्प — नया download, अनुमति चाहिए।
- **CLIP (फ़ोन) — अभी नहीं बना:** desktop का मॉडल `xlm-roberta-base-ViT-B-32` (1.4 GB, Mac पर `Tools/models/clip` में है, यानी नया download नहीं) को ONNX में बदलना है। Mac के venv में `onnx`/`onnxruntime` नहीं हैं → pip install की अनुमति चाहिए। फिर int8 quantize, cloud पर backup, Kotlin में XLM-R tokenizer + image preprocess + `ClipMatcher`। अनुमति मिलने तक रुका।

## Cut out तेज़ (export 15 s पर ~7 मिनट से) — 2026-12-18
- तीन बदलाव: (1) mask दर 15 → **8 प्रति second** (`Cutout.FPS`), (2) model input लंबी भुजा 512 → **384**, (3) frames अब **एक ffmpeg चलाकर** (`fps=8,scale`) temp PNG में, हर frame अलग `MediaMetadataRetriever` से नहीं (ffmpeg न चले तो पुराना तरीक़ा)।
- Cache folder `.cutout` → **`.cutout8`** (पुराने 15 fps mask ग़लत index पर पढ़े जाते); Android और desktop `Tools/cutout.py` दोनों में बदला, पुराने mask दोबारा बनेंगे। Tools cloud पर दोबारा publish करना है (cutout.py बदली)।
- असर फ़ोन पर नापा नहीं; किनारे थोड़े कम साफ़ और तेज़ हरकत पर हल्का झटका संभव। अगर बुरा लगे तो `SIDE` (CutoutMaker) और `FPS` (Cutout.kt + cutout.py) वापस बढ़ाओ।

## ऐप में "model / Whisper / CLIP" शब्द हटाए — 2026-12-18
- नियम: user को दिखने वाले text में ये शब्द नहीं (न हिंदी/English/Hinglish में)। इनकी जगह: "आवाज़ वाले औज़ार / voice tools", "स्मार्ट क्लिप-मिलान / smart clip matching", progress label "आवाज़ समझ रहा हूँ / Understanding speech"।
- बदले: Setup की स्ट्रिंग्स (3 भाषाएँ), `ModelDownloadTool`, `AndroidWhisperTranscriber`, `CaptionsTool`, `WhisperEngine`, `DeviceDoctor` (नाम "Voice and smart-match tools"), cloud website का Auto-cut वाक्य; desktop `autocut.py`, `captions.py`, `cutout.py`, `setup_tools.py`, `doctor.py` के संदेश। **नया text लिखते समय यही नियम**। Tools cloud पर दोबारा publish करने हैं।
- जो नहीं बदला (user को नहीं दिखता): कोड के नाम, फ़ाइल नाम (`ggml-…bin`, `modnet.onnx`), download के URL, THIRD_PARTY notices (लाइसेंस के लिए नाम चाहिए)।

## आवाज़ की पंक्ति पर Mute — 2026-12-18 (फ़ोन पर जाँच बाक़ी)
- `Voice.muted` (आख़िरी field); चुनी आवाज़-पट्टी के menu में **Mute / Unmute** (icon `Icon.Mute` = सिर्फ़ speaker पर ✕)। म्यूट पट्टी पर 🎙 की जगह mute का निशान और पट्टी का रंग हल्का।
- म्यूट पट्टी preview में नहीं बजती (`PreviewPlayer`), export में भी नहीं (Media3 `ReelSpec`, desktop `makereel.py`), और volume वही रहता है (unmute पर लौट आता है)। reel.json में `"mute": true`।
- Test: `mutedVoiceSurvivesRoundTrip`। सीमा: video overlay की अपनी आवाज़ का mute अलग (उसका Volume 0 करना है)।
- Tools (makereel.py) cloud पर दोबारा publish करना है।

## Canvas background — 2026-12-18 (फ़ोन पर जाँच बाक़ी)
- **क्या:** clip जहाँ पूरी screen नहीं भरती (Crop का Original/Free, घुमाव, खिसकाव) वहाँ पीछे **रंग** (12 रंग) या **धुंधला** (3 स्तर, उसी clip का) दिखे; "None" = पुराना काला। पूरे project का एक; main menu → Canvas।
- **मॉडल:** `Timeline.canvas` ("" / "#RRGGBB" / "blur:N"), `model/CanvasBack.kt`; reel.json में top-level `canvas` (ख़ाली हो तो key ही नहीं)। UI `ui/mobile/CanvasSheet.kt`; ✕ पर पुरानी हालत लौटती है।
- **Preview:** `PreviewPane` — पीछे का रंग / `Modifier.blur` वाली उसी clip की तस्वीर (clip की शुरुआत वाला frame, चलते समय बदलता नहीं)। Android 12 से पहले blur की जगह बिना धुंधली तस्वीर दिख सकती है।
- **Android export:** `CanvasFrame` (DetailShader.kt) — `Turned` (नया `fit` विकल्प) का matrix उलटकर हर pixel तय; बाहर के pixel पर रंग या उसी frame का ring-blur। सिर्फ़ तब लगता है जब Canvas चुना हो (वरना पुराना रास्ता, इसलिए पुराने export पर असर नहीं)। **फ़ोन पर चलाकर देखा नहीं।**
- **Desktop export:** `makereel.py` `canvas_spec` — रंग: rotate/pad का रंग बदला; blur: split → boxblur पीछे + पारदर्शी किनारों वाली clip `overlay` (असली frames से जाँचा: काला / हरा / धुंधला तीनों ठीक)।
- **सीमाएँ:** blur स्तर preview और Android/desktop में थोड़ा अलग दिखेगा (preview असली Gaussian, Android 24-tap ring, desktop boxblur); photo-background (तस्वीर) और overlay/transition पर Canvas बाक़ी; Tools (makereel.py) cloud पर दोबारा publish करना है।

## Chroma Key का अलग parda (reference जैसा) — 2026-12-18 (फ़ोन पर जाँच बाक़ी)
- **फ़्लो:** Remove background parde पर "Chroma key" दबाओ → अलग **Chroma Key** parda: ऊपर dropper (preview पर pin से रंग चुनो), 5 patti — **Intensity, Sensitivity, Remove Background Reflection, Edge Blur, Edge Thickness (−10..10)**। **✕** = बदलाव छोड़कर वापस Remove background popup; **✓** = लगाओ और बंद। (पहले की Intensity patti popup से हट गई, अब parda में है।)
- **Encoding:** `ChromaKey(rgb, intensity, sensitivity=30, reflection=0, edgeBlur=0, thickness=0)`; "rrggbb:tezi" (पुरानी जैसी) या "rrggbb:tezi:sens:jhalak:naram:moota"। पुरानी files और 30/0/0/0 पर वही नतीजा (test)।
- **मतलब:** Sensitivity + Edge Blur = कटे/बचे हिस्से के बीच का ढाल (`blend`), Edge Thickness = threshold खिसकाना (+ मोटा/कम कटे, − पतला), Reflection = despill (कुंजी-रंग के सबसे तेज़ channel को बाक़ी दो के औसत तक घटाना, matra से)।
- **कहाँ लगा:** preview (AGSL/SkSL `KEY_SHADER`, Android native video GLSL `KeyTextureView`), Android export (`CHROMA` shader), तस्वीर की नक़ल (`ChromaKey.apply`), desktop `makereel.py` `chroma_filter` (ffmpeg `chromakey` + आंशिक `despill`; नमूना clip पर जाँचा)।
- **सीमा:** Edge Blur **असली spatial blur नहीं** — रंग-दूरी के ढाल को चौड़ा करता है (हर platform पर एक जैसा रखने के लिए); desktop पर Reflection सिर्फ़ हरे/नीले कुंजी रंग पर; Tools (makereel.py) cloud पर दोबारा publish करना है।

## Export Settings sheet (reference जैसी) — 2026-12-18 (फ़ोन पर जाँच बाक़ी)
- **फ़्लो (फ़ोन editor):** ऊपर Export दबाओ → नीचे **Select Export Settings** sheet (`ExportSheet.kt`): Remove watermark toggle, Resolution (480P/720P/1080P, + 4K अगर फ़ोन का encoder सँभाले; 8K सिर्फ़ desktop host पर), Frame rate (24/25/30/50/60), Bitrate (1–100 Mbps, resolution के हिसाब से "Recommend": 2/5/8/35/100), Aspect Ratio (None/1:1/4:5/16:9/9:16/5:4), Video Format (H.265/H.264), "Export Video" बटन + अनुमानित file size। ✕ = बिना export बंद।
- **सेव:** `Timeline.export` (आख़िरी field) = "1080:30:8:h264:9_16:1" (ratio में ":" की जगह "_"); खाली = default। reel.json में top-level `"export"` (खाली हो तो key नहीं)। `ExportSettings` model: `timeline/.../model/ExportSettings.kt`।
- **फ़ोन की सीमा जाँच:** `TimelineHost.maxExportHeight()` → `Engine.maxExportHeight()`; Android `LocalEngine` H.264 encoder से पूछता है (4K सँभाले तो 2160, वरना 1080; 8K फ़ोन पर नहीं)। 4K चुनने पर "इस फ़ोन पर धीमा हो सकता है" चेतावनी।
- **Android export (`ExportFinish.kt`, `exportComposition(settings)`):** bitrate + H.265/H.264 (`DefaultEncoderFactory`, fallback चालू), अंतिम `Presentation` से आकार/aspect (काली पट्टी, LAYOUT_SCALE_TO_FIT), `FrameDropEffect` (सिर्फ़ 30 से कम fps), कोने में "JugnuClip" watermark (`BitmapOverlay`)।
- **Desktop `makereel.py`:** `export_settings/export_size/watermark_png`; अंतिम ffmpeg में scale+pad+fps+watermark (PNG, Pillow) और `-b:v`/libx265 (`hvc1`); **"export" key न हो तो पहले जैसा** (crf 18, H.264, कोई watermark नहीं) ताकि पुराने desktop projects न बदलें। नमूने पर जाँचा: 720p/24fps/H.265 ✓, 1:1 480p + watermark + काली पट्टी ✓।
- **सीमाएँ:** (1) 4K/8K असली गुणवत्ता नहीं बढ़ाते — compose 1080-आधार पर होता है, अंत में बड़ा किया जाता है; (2) 50/60 fps स्रोत से ज़्यादा frame नहीं बनाते (30 से ऊपर बस नाम का); (3) Watermark toggle अभी बिना शर्त खुलता है — ads/premium की शर्त बाद में (rewarded ad API अभी app में नहीं); (4) Live Photo / GIF टैब नहीं; (5) Aspect ratio बदलने पर काली पट्टी (Canvas रंग/blur अभी इस अंतिम चरण पर नहीं); (6) desktop editor में अभी sheet नहीं (Export सीधे; सेटिंग reel.json के "export" से); (7) फ़ोन और tools cloud पर `makereel.py` दोबारा publish करना है।

### Export sheet — सुधार (2026-12-18)
- सेटिंग चुनते ही **तुरंत लगती है** (`Timeline.export` बदलता है, undo में नहीं); ✕ से बंद करने पर भी बनी रहती है। "Export Video" सीधे export शुरू करता है।
- **Preview का aspect ratio** अब इसी sheet से: बाहरी frame = चुना ratio, अंदर पूरा timeline frame बिना खिंचे (काली पट्टी) दिखता है। watermark चालू हो तो preview में भी कोने में "JugnuClip"। 9:16 / 16:9 चुनने पर `Timeline.format` भी वही हो जाता है (पूरा timeline उसी रूप में); 1:1 / 4:5 / 5:4 में सिर्फ़ output फ़्रेम बदलता है, video खिंचता नहीं।
- **3-dot menu** से Aspect ratio हटाया (और आवाज़ वाली पट्टी का ⋮ भी, जो सिर्फ़ यही खोलता था); नीचे toolbar के "Aspect ratio" बटन से अब यही export sheet खुलती है।
- Ratio क्रम: None, 16:9, 9:16, 1:1, 4:5, 5:4; हर tile अपने ratio के आकार का, अंदर छोटा निशान।
- Watermark: डिफ़ॉल्ट चालू (free plan); शर्त (ads/premium) बाद में।
- **खिंचाव सुधार (Android preview):** ratio बदलने पर player का dabba बदलता था पर cover-fit transform पुराने नाप का रहता था → video खिंचता था। अब `NativePlayer.android.kt` में layout बदलते ही transform दोबारा लगता है (OnLayoutChangeListener)। फ़ोन पर जाँच बाक़ी।
- **Bitrate अपने-आप:** Resolution या Frame rate बदलते ही bitrate "सुझाए" मान पर लौट आता है (खिंचकर बदला हो तब भी)। सुझाव: 480P→2, 720P→5, 1080P→8, 4K→35, 8K→100 Mbps; 50/60 fps पर ~1.5 गुना।

## Timeline: track के बायें volume आइकन + keyframe बंद (2026-12-18, फ़ोन पर जाँच बाक़ी)
- **Keyframe ◆ बटन** (ऊपर की patti) अब तब तक धुँधला/बंद जब तक कोई clip/overlay चुना न हो (`aim != null`)।
- **Header patti का रंग playhead तक**: बायीं patti (grip/आँख) की चौड़ाई `width/2` (पहले `−HANDLE` का खाली अंतर था)।
- **हर track के बायें mute/unmute (🔊/🔇):** (1) overlay lane — जिस पर आवाज़ वाला video overlay हो (उन सबका volume 0 ↔ 1); (2) आवाज़ (voiceover) की हर पंक्ति — `Voice.muted`; (3) मुख्य video पट्टी — सभी clips का volume 0 ↔ 1 (सिर्फ़ photos हों तो नहीं)।
- **सीमा:** Music ("Add audio") पट्टी पर अभी mute नहीं (model में music volume/mute नहीं); unmute पर volume 1.0 पर लौटता है (पहले का अलग-अलग volume याद नहीं रहता)।
- **Placeholder पट्टियाँ:** timeline की "Add audio" और "Add overlay" पट्टियों पर click हटाया — अब सिर्फ़ दिखावटी (placeholder)। जोड़ना नीचे के toolbar से।

## Mute/Unmute सुधार + नई Animations / Transitions / Effects (2026-12-18, फ़ोन पर जाँच बाक़ी)
- **Unmute अब पुराना volume लौटाता है:** `Clip.preMute` / `Overlay.preMute` (आख़िरी field; reel.json में scene/picture के `"preMute"`, extra से बाहर)। Track के बायें 🔊 से उस track की *सभी* clips एक साथ mute (volume 0, पुराना volume preMute में) / unmute (हर clip अपना पुराना volume)। Photos छोड़ी जाती हैं। Test: `preMuteVolumeSurvivesRoundTripOutsideExtra`।
- **Animations पूरी:** In/Out 12 → 56 (44 नई), Combo 4 → 22 (18 नई); अब "Soon" tile नहीं। सब `ClipAnim.one/combo` के गणित में (preview + Android एक जैसा) और `makereel.py` `anim_parts/combo_parts` में वही सूत्र (छोटा scale ≥0.5 रखा, `ClipAnimPoseTest` बीच में जगह पर होना जाँचता है)। desktop पर 3 नमूने render हुए ✓।
- **Transitions +8** (11 → 19): wipedown, wiperight, slideright, slidedown, diamond (heera), diagtr/diagbl/diagbr (तीन और कोनों से तिरछा)। preview + Android `Transitions.pose/region`; desktop xfade (`wipedown/wiperight/revealright/revealdown` + `custom` सूत्र); 3 भाषाओं में नाम; PLANNED से हटे। 9 transitions वाला नमूना desktop पर render ✓। **बाक़ी ~40 (नाम PLANNED में):** जिन्हें छोटा-बड़ा/धुँधला/बहु-हिस्सा चाहिए (Venetian, Grid, Whip pan, TV glitch, Pixel sorter...) — अलग shader काम।
- **Effects +3** (10 → 13, रंग वाले): Light leak, Lens flare, Old film (सिर्फ़ रंग/सेपिया, grain/खरोंच नहीं) — `Effects.matrix` + `makereel.py EFFECT_COLOR`। **बाक़ी 19** (blur, aura, edge blur, fisheye, glass, prism, mirror, ghost, film cut, torn, crumpled, tiles, magnify, spin, stretch, thermal, retro TV, VHS, 3D glasses) — इनके लिए preview (AGSL/SkSL), Android GL और desktop ffmpeg तीनों में अलग shader चाहिए; अभी नहीं।
- **Stickers / असली GIF / अपनी sticker file:** अभी नहीं बना (नई sticker कला script `scripts/make_stickers.py` से; GIF को import पर ffmpeg से video में बदलना होगा; तस्वीर वाली अपनी file overlay में पहले से चुन सकते हैं)।

## Pixel Effects (shader) — 19 बाक़ी effects बने (2026-12-18, फ़ोन पर जाँच बाक़ी)
- **अब 32 effects, कोई "Soon" नहीं:** Blur, Aura, Edge blur, Fisheye, Glass, Prism, Mirror, Ghost, Film cut, Torn, Crumpled, Tiles, Magnify, Spin, Stretch, Thermal, Retro TV, VHS, 3D glasses (`Effects.SPATIAL`, kind 1..19, `Effects.kind(id)`)।
- **एक ही shader:** `timeline/.../preview/FxShader.kt` (`FX_CORE`, GLSL-जैसा; `fxSksl()` preview के लिए, `fxGlsl()` Android export के लिए)। (1) **Preview:** `fxEffect()` — Android 13+ (AGSL `RuntimeShader`) और desktop (Skia); पुराने Android / iOS / Web पर preview में नहीं दिखता (export में लगता है); effect चुना हो तो उसी clip पर Adjust के highlights/shadows/sharpen preview में नहीं लगते। Effects grid की हर tile पर उसी तस्वीर पर live effect। (2) **Android export:** `PixelEffect` (`FxExport.kt`, Media3 `GlEffect`), `Media3ReelRenderer` में detail के बाद। (3) **Desktop:** `makereel.py` `fx_filter()` — ffmpeg (`gblur`, `geq`, `rgbashift`, `lutrgb`, `tmix`, `drawgrid`...); नमूने पर 19 के 19 render हुए ✓।
- **जाँचें:** `FxShaderTest` — SkSL हर kind के लिए compile होता है ✓ (GLSL फ़ोन पर चलाकर ही पक्का होगा — अभी तक न चलाया)।
- **सीमाएँ / अंतर:** (a) desktop की नक़ल गणित में वही पर 100% पिक्सल-बराबर नहीं (Ghost = समय वाला echo, Retro TV में मोड़ नहीं, Film cut में सिर्फ़ पट्टियाँ + झिलमिल); (b) `geq` वाले (Fisheye, Glass, Spin, Stretch, Magnify, Torn, Crumpled, VHS) desktop export में धीमे; (c) Aura/Edge blur के लिए Android पर 12-नमूने का blur (महँगा, 4K पर धीमा); (d) overlay/sticker पर ये effects नहीं, सिर्फ़ मुख्य clips पर।

## Background (पहले Canvas) — 2026-12-18, फ़ोन पर जाँच बाक़ी
- मेन्यू/शीर्षक का नाम **Background** (हिंदी "बैकग्राउंड"); sheet reference जैसी: **Blur** पंक्ति (None, 10/30/50/70/100 %, हर tile पर धुंधली झलक) और **Color** पंक्ति (रंगीन चक्र = apni पसंद की रंग-पट्टी, फिर सफ़ेद→काले ग्रे और रंग)। रंग चुनो तो सिर्फ़ रंग (blur हटता है)। "Style" (अपनी तस्वीर) और eyedropper अभी नहीं।
- `Timeline.canvas` = `"blur:P"` (P 1..100 %); पुराना `blur:1..3` अब भी पढ़ता है (20/40/70 %)। preview 0.3dp×%, Android export `uBlur = %×0.0006`, desktop `boxblur = %×0.32`।
- **Preview में पीछे का blur अब चलता video:** `OverlayVideo(..., blur=)` (Android 12+ पर View का RenderEffect), फ़ोटो/पुराने Android/desktop पर एक frame। export पहले से चलता video देता था।

## Popup animation + eyedropper (2026-12-18, फ़ोन पर जाँच बाक़ी)
- **सारे नीचे वाले popup नीचे से smooth चढ़ते हैं और बंद होने पर नीचे उतरते हैं:** `PopupHost.kt` (AnimatedContent, हर sheet-branch का अपना id; tool-patti नहीं सरकती) — Adjust, Opacity, Speed, Volume, Animation, Effects, Export, Background, Mask आदि; बड़ा पर्दा (`MobilePanel`: Transition/Text/Sound/Filters) और Captions/Stickers sheet `AnimatedVisibility` से। panel खुलने पर timeline अब composed रहती है (scroll/state बचा रहता है)।
- **Background में eyedropper:** रंग पंक्ति की पहली गोली; तस्वीर पर दबाकर वहीं का रंग। "Style" (अपनी तस्वीर background) अभी बाक़ी — export में दूसरी texture चाहिए।

## Background: Style (अपनी तस्वीर) — 2026-12-18, फ़ोन पर जाँच बाक़ी
- Background sheet में **Style** पंक्ति: गोली दबाकर तस्वीर चुनो (`host.pickImages`), चुनी हुई की झलक दिखती है; `Timeline.canvas = "img:<source>"` (`CanvasBack.image`)। रंग/blur चुनने पर तस्वीर हट जाती है (एक ही मान)।
- preview: क्लिप के पीछे तस्वीर (cover); Android export: `CanvasFrame` में दूसरी texture (`uBg`, 2048px तक छोटी की हुई, `MakeReelTool` में नाम→पूरा path); desktop: `makereel.py` `movie=` filter से (नमूना ✓)।
- अब तक की सीमा: तस्वीर सिर्फ़ वहीं दिखती है जहाँ क्लिप स्क्रीन नहीं भरती (rotate/pan/crop), blur जैसी ही।

## Popup: गोल कोने, X, बाहर दबाकर बंद (2026-12-18, फ़ोन पर जाँच बाक़ी)
- सब popup के ऊपर के दोनों कोने गोल (22dp): `PopupHost`, बड़ा पर्दा (`MobilePanel` overlay), Captions, Stickers।
- **X:** `SheetCard` (Opacity, Effects, Adjust, Overlay, Voice effects) में X जुड़ा (= ✓ जैसा बंद; बदलाव लाइव लगते हैं)। बाक़ी में X/Cancel पहले से था (Background, Export, Speed, Volume, Mask, Key, Animation); Transition/Text/Sound/Filters का पर्दा, Captions, Stickers में Cancel बटन है, अलग X नहीं।
- **बाहर दबाने पर बंद:** `PopupDismiss.kt` — हर popup अपना "बंद करो" `RegisterDismiss` से खुलने के क्रम में दर्ज करता है; बाहर (preview पर, या Captions/Stickers के ऊपर की पट्टी) दबाने से सबसे ऊपर वाला ही बंद, उसके नीचे वाला खुला रहता है (जैसे Chroma Key का पर्दा पहले, फिर Remove background)। जिन्हें preview चाहिए (Mask, Remove background/dropper) उनमें बाहर दबाना बंद (`BlockOutsideDismiss`)।
- सीमा: popup खुले हों तो preview पर दबाना/खींचना बंद रहता है (दबाने से popup बंद होगा)।

## Background: रंग player पर चुनना (2026-12-18, फ़ोन पर जाँच बाक़ी)
- Eyedropper गोली दबाने पर player की जगह उसी पल का असली frame खुलता है (`PreviewDropper.kt`): एक ऊँगली से छुओ/खींचो → छल्ला उस जगह का रंग दिखाता है और वही Background का रंग बन जाता है; दो ऊँगली से pinch करके 8x तक बड़ा (और खिसका) कर सकते हो; ऊपर "Pinch to zoom video" पट्टी। गोली फिर दबाओ या sheet बंद करो तो बंद।
- रंग frame से पढ़ा जाता है (rotate/zoom/crop लगी क्लिप में preview से थोड़ा अलग निकल सकता है)। पहले वाला sheet के अंदर का छोटा dropper हटा दिया।
- (सुधार) Dropper का छल्ला अब ऊँगली की जगह नहीं कूदता: जहाँ है वहीं रहता है, ऊँगली खींचने पर वहीं से सरकता है; शुरू में बीच में। छल्ले की अंदर और बाहर दोनों तरफ़ सफ़ेद seema; बीच का बिंदु बड़ा, चुने रंग का, सफ़ेद seema वाला, और खींचते समय रंग के साथ बदलता है।
- (सुधार) main menu का **Aspect ratio** अब सिर्फ़ ratio चुनने वाली छोटी sheet खोलता है (`ExportSheet(ratioOnly = true)`: शीर्षक "Aspect Ratio", Resolution/Frame rate/Bitrate/Format/Watermark/Export बटन नहीं)। पूरी Export Settings ऊपर के Export बटन से।
- (सुधार) main menu / tool-patti को scroll करके कोई popup खोलो-बंद करो तो patti अब शुरू से नहीं, उसी जगह रहती है (`LocalToolbarScroll`, हर patti का अपना scroll `PopupHost` में)।
- (सुधार) Background dropper से pinch-zoom और "Pinch to zoom video" पट्टी हटा दी; अब सिर्फ़ ऊँगली से छल्ला सरकता है।

## CLIP फ़ैसले (2026-12-18)
- **फ़ोन का CLIP: कई भाषाओं वाला** (वही `xlm-roberta-base-ViT-B-32`, int8 में ~400 MB अंदाज़न) — चुना गया। बनाना अभी रुका: ONNX बदलने के लिए pip से onnx/onnxscript/onnxruntime की अनुमति बाक़ी।
- **Desktop CLIP fp16: लगा दिया** (`Tools/clipmatch.py`): GPU (Apple MPS / CUDA) पर `model.half()`, CPU पर fp32। असली मॉडल पर नमूना चला: हरा clip "green screen" से सही मिला, 12.3 s (मॉडल लोड समेत)। Tools cloud पर दोबारा publish करना है (clipmatch.py बदली)।

## बाक़ी 42 transitions + 16 नए stickers + अपनी file/GIF (2026-12-18, फ़ोन पर जाँच बाक़ी)
- **Transitions अब 62 (कोई "Soon" नहीं):** नए 42 — Wipe radial 2, Rubber wipe, Eraser, Venetian, Slide fade (3), Sliding, Smooth, Whip pan (3), Tunnel zoom, Snap cut, Dynamic (2), Camera (2), After image, Split vertical, Split panel, Grid, Double, Hip shapes, Collage, Cinematic, Tear, Cel flame, Light burst, Film burn, Exposure (3), Ambient, Crossfade (2), TV glitch (2), Pixels, Pixel sorter (2), OS 95। नाम सब भाषाओं में वही अंग्रेज़ी।
- **नई तकनीक:** `Transitions.regions()` — कई टुकड़ों वाले mask (blinds, grid, pixels, bands) ; preview (`oldFrame`) और Android export (`Media3ReelRenderer`) दोनों कई टुकड़े काटते हैं। बिना mask वाले (slide fade, whip pan, camera, exposure, crossfade…) सिर्फ़ खिसकाव/ज़ूम/धुंधलापन/सफ़ेद चमक। hash (`hash()` = `abs(fmod(sin(a)*43758.5453,1))`) Kotlin और ffmpeg दोनों में एक जैसा।
- **Desktop (`makereel.py` XFADE):** mask वाले सब अपने सूत्र से (34 नमूने चले ✓ और झलक देखी); बिना mask वाले सबसे पास के xfade से (जैसे whip pan = slide, camera = slide, dynamic = squeeze) — इसलिए desktop पर ये app के preview से थोड़े अलग दिखेंगे। Tools cloud पर दोबारा publish (makereel.py, stickers बदले)।
- **Tests:** `TransitionsTest` — 62 अनोखे id, हर एक शुरू में पूरा पुराना frame, अंत में ग़ायब।
- **Stickers 31 (पहले 15):** हर श्रेणी में 5 और — Stickers: fire, star, arrow, crown, heartbeat; GIFs: diwali, clap, newyear, loading, rain, birthday; Emoji: party, angry, sleep, think, surprised (`scripts/make_stickers.py`, हमारी अपनी art)।
- **अपनी file:** Sticker sheet में पहली गोली "+": gallery से photo / video / **GIF** चुनो → overlay बनता है (desktop पर photo)।
- **GIF import (फ़ोन):** चुना GIF `GifConverter` से mp4 बनकर chalta overlay बनता है (frames Android `Movie` से PNG, फिर ffmpeg `h264_mediacodec`; 10 s / 15 fps / 480 px तक; पारदर्शी हिस्सा काला)। bundled ffmpeg में GIF decoder नहीं है इसलिए यह रास्ता। Desktop पर GIF अभी तस्वीर की तरह।
- अब भी बाक़ी: पूरा emoji set, GIF की पारदर्शिता, desktop पर GIF→video।
- (सुधार) Transitions sheet का scroll: tile के कटे हिस्से (pixels/grid में सैकड़ों टुकड़े) अब हर बार नहीं बनते, एक बार बनकर याद रहते हैं; grid items को key/contentType दिया। फ़ोन पर जाँच बाक़ी।
- (सुधार 2) Transition tiles अब हर एक एक बार छोटी तस्वीर (bitmap) में बनकर cache होती है; scroll में सिर्फ़ तस्वीर चिपकती है (पहले हर tile पर gradient+clipPath+layers थे)। ध्यान: debug APK release से धीमा होता है।
- (सुधार 3) Panel (Transitions/Filters/Text/Sound) का scroll बीच में रुकता था: MobileEditor में panel का Box हर touch (drag समेत) consume कर देता था। अब सिर्फ़ पीछे touch जाने से रोकता है, drag consume नहीं करता। फ़ोन पर उँगली से जाँच बाक़ी।

## फ़ोन के लिए CLIP model तैयार (2026-12-18) — Kotlin हिस्सा बाक़ी
- user ने pip (onnx, onnxscript, onnxruntime, ml_dtypes, onnx_ir, protobuf — ~130 MB) की इजाज़त दी; पैकेज **scratch folder** में (`--target`), Tools/venv में कुछ नहीं जुड़ा।
- desktop वाला वही model (`xlm-roberta-base-ViT-B-32`, laion5b) दो ONNX में बाँटा: image (ViT, input 1×3×224×224, mean/std CLIP की, output 512 normalized) और text (XLM-R, input_ids int64 [n,77], output 512 normalized)। int8 dynamic quantization:
  - `cloud-data/models/android/clip-image.onnx` 96 MB (सिर्फ़ MatMul quant, per-channel — Conv quant करने पर सटीकता 0.94 थी, अब 0.97–0.999)
  - `clip-text.onnx` 279 MB (असली से cosine 0.998)
  - `clip-tokenizer.model` (XLM-R SentencePiece, ~5 MB)
  - कुल ≈ 380 MB। sha256: image `de2e42a2…`, text `13f1eb1b…`।
- जाँच: असली torch बनाम int8 के similarity में क्रम वही; Hindi/English दोनों टेक्स्ट।
- **बाक़ी (Android):** XLM-R SentencePiece (unigram) tokenizer Kotlin में, image preprocess (bicubic resize 224 + center crop + normalize), `ClipMatcher` (onnxruntime-android पहले से है), model download की इजाज़त वाली स्क्रीन, फिर clip-match tool को desktop `clipmatch.py` जैसा जोड़ना। cloud पर `/v1/tools/models/android/` से ये फ़ाइलें देनी हैं।

### फ़ोन पर smart clip-matching (Kotlin हिस्सा बना, फ़ोन पर चलाकर जाँचना बाक़ी)
- `app/androidApp/.../tools/clip/`: `ClipTokenizer` (XLM-R SentencePiece unigram, `clip-tokenizer.model` सीधे पढ़ता है; python के open_clip के ids से 8 वाक्यों पर बिल्कुल मेल — `ClipMatchTest`), `ClipMatcher` (onnxruntime-android: पहले text model, फिर बंद करके image model — कम RAM वाले फ़ोन के लिए; हर पल की बीच की frame → 224 px preprocess), `ClipAssign` (clipmatch.py का चुनाव जैसा का तैसा: sim + 0.03×quality, लालची, एक पल दो बार नहीं, हर video कम से कम एक बार), `ClipModels` (3 फ़ाइलें, पक्के sha256; tokenizer का असली source HuggingFace, बाक़ी हमारा server `/v1/tools/models/android/`)।
- `Text2ReelTool(clip = ClipMatcher)`: model उतरा हो तो हर card के `search` text (+ topic 30%) से video में दिखती चीज़ देखकर clip चुनता है; वरना/गड़बड़ी पर पहले जैसा (best clips / baari-baari)।
- Setup स्क्रीन (फ़ोन, सब तैयार होने पर) में वैकल्पिक "स्मार्ट क्लिप-मिलान उतारो (~380 MB)"; `@download --clip-only` तीनों फ़ाइलें एक progress में उतारता है, रुककर आगे से चल सकता है। UI में "model / CLIP / ONNX" शब्द नहीं।
- ध्यान: `Strings` की constructor 255 parameter की सीमा पर है — नई स्ट्रिंग सिर्फ़ `TimelineStrings` (`s.tl`) में जोड़ें (पहले `Strings` में जोड़ने पर `ClassFormatError` आया)।
- बाक़ी: cloud को `cloud-data/models/android/clip-*.onnx` और `clip-tokenizer.model` परोसना (फ़ाइलें वहीं रखी हैं), फ़ोन पर 380 MB उतारकर असली text→reel से जाँच।

### फ़ोन पर smart clip-matching की जाँच (2026-12-18, OPPO CPH2467) ✓
- Cloud (`http://192.168.1.12:8090`, बिना key के 401 = ठीक) से Setup स्क्रीन के बटन द्वारा तीनों फ़ाइलें ~30 सेकंड में उतरीं (sha256 जाँच पास, `.ok` निशान बने)।
- Text to Reel: 3 असली raw videos (पीली शर्ट, हरा स्वेटर, पर्दे के पास नाचता बच्चा) + 3 English cards → तीनों card को सही video/पल मिला (frames निकालकर आँख से जाँचा); log: "Matched the cards … (smart clip matching)"।
- समय: पूरा काम ~1:45 मिनट (ज़्यादातर 3 बड़े videos का विश्लेषण; CLIP की 9 frames बहुत छोटा हिस्सा); RAM ~570 MB PSS।
- ध्यान: फ़ोन की जगह 98% भरी (~2.7 GB खाली); System check "कम से कम 3 GB" माँगता है।
- adb `input text` इस फ़ोन के keyboard पर अक्षर गिरा देता है — परीक्षण में key events से टाइप किया।
- हिंदी cards से अलग परीक्षण बाक़ी (model बहुभाषी है, tokenizer हिंदी पर python से मिला)।
- **हिंदी जाँच ✓ (फ़ोन):** cards जान-बूझकर उल्टे क्रम में (पर्दे → पीली शर्ट → हरा स्वेटर), सब देवनागरी हिंदी में; हर card को सही video मिला (1000150139 / 1000148975 / 1000149775)। क्रम उल्टा होने से साफ़ है कि यह file-क्रम का संयोग नहीं, सच में तस्वीर-text मिलान है (पहली English जाँच में card और video का क्रम एक जैसा था, इसलिए वह अकेली पक्की नहीं थी)।

### Editor की ऊपरी patti हटी, पूरी screen (2026-12-18)
- अलग top bar और **Home बटन हटाए** (वापसी सिस्टम Back से)। Export और ⋮ मेन्यू preview के ऊपर दाएँ कोने में तैरते गोल बटन (हल्की काली काँच-सी पृष्ठभूमि); Save (अगर बाक़ी) उनके साथ। वही शर्तें: पैनल/full-screen में छिपे।
- फ़ोन पर editor खुलते ही **notification (status) bar छिपती है** (`SystemBars.hideStatus` हुक, `MainActivity` में; किनारे से swipe पर थोड़ी देर दिखती है); video बनते समय/editor बंद होने पर वापस। Editor के insets में सिर्फ़ नीचे की navigation bar और keyboard, नॉच नहीं — preview सबसे ऊपर तक।
- **Titles (Text) पैनल अब Sticker जैसी बड़ी sheet (92% ऊँचाई, नीचे से चढ़ती, ऊपर गोल कोने, बाहर दबाने पर बंद)।** इसमें seek patti/play नहीं (preview ढका रहता है)। `MobileEditor` में `panelBody` निकाला गया; बाक़ी पैनल (Filters, Sound, Transition) पहले जैसे नीचे के हिस्से में।

### फ़ोन का Home नया डिज़ाइन (2026-12-18)
- Reference (YouTube Create जैसा ढाँचा, अपनी कला/रंग): ऊपर बड़ा **hero कार्ड** (New project), **Your projects** की पंक्ति, **Create with** के 4 टाइल (Text to Reel, Video editor, Best Clips, Autocut), नीचे nav में **बीच का बड़ा "+"**।
- **"+" दबाने पर popup:** "Text to Reel" (नाम वाला नया-project dialog) या "Video editor" (video चुनो → project अपने आप बने → सीधे editor; कुछ न चुनो तो वह खाली project हट जाता है)। `quickEdit()` HomeScreen.kt में; Home के Video editor टाइल में भी वही।
- Desktop का Home पहले जैसा। नए शब्द `TimelineStrings` में (`homeQuick`, `homeQuickHint`, `homeCreateWith`), तीनों भाषाओं में।
- "+" popup सुंदर किया: सादे dialog की जगह गोल सफ़ेद कार्ड, भीतर दो रंगीन चौड़े विकल्प (गोल सफ़ेद icon, नाम, एक पंक्ति, तीर) — Text to Reel (बैंगनी→गुलाबी) और Video editor (cyan→बैंगनी); नीचे Cancel। नया शब्द `homePlusText` तीनों भाषाओं में।

### Google Cloud (Linux VM) पर cloud चलाने की guide (2026-12-18)
- नया doc `docs/DEPLOY_GCP.md`: बिना Docker, Ubuntu VM पर Java 21 + PostgreSQL + systemd + Nginx + certbot (HTTPS); क्रम से सारे commands (VM, static IP, firewall, DNS, `.env.production`, `installDist` से package, `rsync` से cloud-data, नया संस्करण चढ़ाना, backup, सुरक्षा सूची, अटकने की तालिका)।
- **जाँचा नहीं:** यह असली VM पर चलाकर नहीं देखा; `installDist` की सही-सलामती और Ubuntu पर Java 21 का package नाम पहली बार चलाते समय पक्का करना।
- PDF भी बनी: `docs/DEPLOY_GCP.pdf` (7 पन्ने, A4; Markdown → HTML → Chrome headless; पन्ना 1 देखा, हिंदी और code ठीक)। Markdown बदलो तो दोबारा बनानी होगी।

### Debug build: Editor REC-log (2026-12-18)
- **सिर्फ़ debug build** (release में `EditorLog.available=false`, कुछ नहीं चलता)। editor में ऊपर दाएँ Export के बाईं ओर **REC बटन**। दबाओ → रिकॉर्डिंग शुरू (बटन लाल, "REC 0:12 ■"); दोबारा दबाओ → फ़ाइल बन जाती है और Toast में path।
- फ़ाइल: `/sdcard/Android/data/com.jugnuclip.app/files/editor-logs/editor-log-<तारीख-समय>.txt` (`adb pull` से)। हिस्से: **1. REC से पहले** की आख़िरी ~400 घटनाएँ (हमेशा memory में रहती हैं, इसलिए "पहले क्या हुआ" भी मिलता है) · **2. REC दबाते समय की पूरी timeline** (हर clip/overlay/voice के हर field) · **3. क्या हुआ** (हर tap, play/pause, seek, clip चुनना, panel खुलना/बंद, हर बदलाव का `पुराना → नया` diff, undo/redo) · **4. रोकते समय की timeline** · **5. सार** (अपने-आप मिली गड़बड़ियाँ)।
- **"क्या होना चाहिए था":** (क) नियम-जाँच: clip की लंबाई कम से कम 0.5s, speed 0.3–4, volume/opacity 0–1, zoom ≥1, pan 0–1, transition पड़ोसी clip से लंबी न हो, overlay/voice वीडियो के अंत के बाद न जाए, आदि — हर बदलाव पर "**WARN should not happen**"; (ख) Split/Delete/Duplicate: "**EXPECTED after Split: एक टुकड़ा ज़्यादा, कुल लंबाई वही। ACTUAL: …**" और tap के बाद बदलाव ही न आए तो वह भी WARN।
- कोड: `timeline/.../debug/EditorLog.kt` (hooks: `TimelineEditor` का onHistory, `MobileTool` tap, `MobileTopBar` REC, `MobileEditor` panel; फ़ाइल लिखना `MainActivity`)। नया field जोड़ो तो `EditorLog` की `cf/of/vf/tf` सूची में भी जोड़ो। Test: `EditorLogTest` (2) पास।
- **फ़ोन पर नहीं जाँचा:** फ़ोन जुड़ा नहीं मिला (adb में कोई device नहीं)। REC बटन की जगह/रूप और फ़ाइल का path फ़ोन पर देखना बाक़ी।
- **फ़ोन पर जाँचा ✓ (OnePlus CPH2467):** REC बटन दिखा; REC से पहले का play/pause log में आया; REC में clip चुनना, play/pause, Split, Undo, Delete सब समय-सहित और `पुराना → नया` diff के साथ आए; रोकने पर Toast + फ़ाइल बनी। जाँच में मिली एक ग़लती ठीक: Undo के बाद नया बदलाव "REDO" लिखा जाता था — अब सिर्फ़ तब जब सच में redo हो। इस जाँच में कोई WARN नहीं आया (वह सही है: Split/Delete ठीक चले)।

### REC-log में आवाज़ + विश्लेषण script (2026-12-18)
- **नई log (`editor-log-20261218-210737`) का विश्लेषण:** 90 s की रिकॉर्डिंग; दो trim: (1) +66 s पर आख़िरी clip का **अंत** 0.7 s कटा (3.5→2.8 s); (2) +79.7 s पर clip #1 का **शुरू** 1.6 s कटा (source 1.2→2.8 s, 4.5→2.9 s)। कुल 13.8 → 11.5 s (=5.8+2.9+2.8, सही)। कोई नियम नहीं टूटा। दो संदिग्ध बातें: (क) दूसरे edit की log में "पहले" वाली हालत पुरानी (13.8 s) थी, जबकि पहले edit के बाद 13.1 s होना चाहिए था — यह **log की अपनी ग़लती** थी (gesture पुराना closure पकड़े था; असली timeline सही निकली) → ठीक: `rememberUpdatedState`; (ख) trim के बाद playhead ख़ुद 5.8→4.2 s पर कूदा (शायद डिज़ाइन से — बताओ कि तुम्हें क्या ग़लत लगा)।
- **log में सुधार:** ungli से scrub के सैकड़ों SEEK अब एक पंक्ति "SCRUB … finger drag, n moves"; seek का मान 0..कुल लंबाई में कसकर।
- **आवाज़:** REC दबाते ही mic से `editor-log-<समय>.m4a` (मोनो, 16 kHz AAC) उसी फ़ोल्डर में; log के header में `Audio: …`। mic की इजाज़त न हो तो माँगता है (उस बार बिना आवाज़)। आवाज़ पहले शुरू होती है, इसलिए log के 0 s और आवाज़ के 0 s लगभग बराबर।
- **Script:** `scripts/analyze_editor_log.py` — `python3 scripts/analyze_editor_log.py --pull` (फ़ोन से नवीनतम log + आवाज़ खींचकर जाँचे; फ़ाइलें `debug-logs/`, git में नहीं)। देता है: timeline पहले/बाद, क्रम से क्या किया (trim को "START/END trimmed by x s" जैसी भाषा में), अपनी जाँच (log की WARN, **LOST UPDATE** = एक बदलाव ने दूसरे को मिटाया, playhead का ख़ुद कूदना, ऋणात्मक seek, कुल लंबाई ≠ clips का जोड़), आवाज़ → Whisper (Tools का venv, offline) से लिखकर, और "गलत/समस्या/अटक/problem/bug…" जैसे शब्द मिलें तो उस पल की घटनाएँ और जाँचें साथ दिखाता है (`--window` सेकंड)। आवाज़ न हो तो `--note "…"`। रिपोर्ट `<log>.report.md` में भी।
- **जाँचा:** असली log पर script; नक़ली हिंदी आवाज़ (macOS `say`) जोड़कर पूरी Whisper-मिलान श्रृंखला (बोला हुआ "गलत है, समस्या है" ठीक +79.6 s पर, यानी दूसरे edit के पल पर मिला) और unit tests। **नहीं जाँचा:** फ़ोन पर असली mic रिकॉर्डिंग — परीक्षण के समय फ़ोन lock था (PIN मैं नहीं डालता)।

## Editor REC log → cloud → admin web-app (2026-12-18)
- **Cloud:** `platform/EditorLogStore.kt` (फ़ाइल-आधारित `CLOUD_DATA/editor-logs/<id>.txt|.m4a|.json`, अधिकतम 300 logs), `POST /v1/editor-log` (X-Api-Key, 12 MB, 30/घंटा), admin: `GET /api/admin/editor-logs[/{id}[/audio]]`, `PUT` (status open/fixing/fixed/wontfix + टिप्पणी, CSRF), `DELETE`. Test: `AdminTest.editorLogsUploadedAndShownToAdminOnly`.
- **Android (debug):** REC रोकते ही log + आवाज़ अपने-आप cloud पर जाती है (`MainActivity` `onSaved`, `CloudApi.postEditorLog`); Toast में नतीजा।
- **Web-app:** `/admin/editor-logs` (`pages/AdminEditorLogs.jsx`, `lib/editorLog.js` = script के checks का JS रूप): ठीक करने की सूची, सारणी, आवाज़ player, अपने-आप मिली गड़बड़ियाँ, timeline पहले/बाद, क्रम से क्या हुआ (scrub एक पंक्ति में), स्थिति + टिप्पणी, पूरी log, हटाना। Dashboard पर "Editor logs" बटन।
- **लागू करने के लिए:** cloud (8090) restart करना होगा। Whisper से आवाज़ का text cloud पर नहीं; आवाज़ वहीं सुनो, text के लिए local script।
- **जाँचा:** `:cloud:test` हरा, Android build हरा, web build हरा; अलग test cloud (पोर्ट 8099) पर असली log + आवाज़ अपलोड करके admin पेज देखा।
- **(बाद में)** log में अब `Memory at REC start/stop:` पंक्तियाँ (RAM free/total, LOW MEMORY, app heap, native, storage)। cloud पर 201 मिलते ही फ़ोन से log + `.m4a` हट जाती हैं। Web-app की हर पंक्ति में "ठीक करना है / ठीक नहीं करना / 🗑 हटाओ" बटन; हटाने पर server से txt+m4a+json तीनों जाते हैं (`EditorLogStore.delete`, test में जाँचा)।

## Share: ऐप और models (2026-12-18)
- **More मेनू (phone)** में "Share" वर्ग: ऐप साझा करो (installed APK → system share menu, `FileProvider`), दूसरे फ़ोन को औज़ार भेजो, दूसरे फ़ोन से औज़ार लो।
- **Models का transfer (सिर्फ़ हमारे ऐप ↔ हमारा ऐप):** भेजने वाला Wi-Fi पर छोटा server चलाता है और पता (IP:port) + 6 अंकों का कोड दिखाता है; लेने वाला वही भरता है। कोड के बिना/5 ग़लत कोड के बाद कुछ नहीं मिलता; सिर्फ़ manifest की फ़ाइलें (`.ok` निशान वाली, `.part` नहीं) जाती हैं; पाने वाला हर फ़ाइल का sha256 जाँचता है (हमारे जाने-पहचाने models का hash ऐप में पक्का), रास्ता `models/` से बाहर नहीं जा सकता, और `.ok` निशान ख़ुद लगाता है। आम/internet पर कुछ नहीं जाता।
- **Code:** `app/shared/.../share/AppShare.kt` (interface), `ui/screens/ShareDialogs.kt`, `app/androidApp/.../share/{ModelShare,AndroidShareHost}.kt`, manifest provider + `res/xml/share_paths.xml`। Test: `ModelShareTest` (2, हरे)।
- **सीमा:** Play Store के bundle वाले install से निकला base APK अकेला install नहीं हो सकता; सीधे APK वाले install पर ठीक। पाने वाले को "अज्ञात स्रोत से install" की अनुमति देनी पड़ेगी।
- **Admin "Test docs" (web-app):** Dashboard पर "📋 Test docs" बटन → `/admin/test-docs` (कार्ड सूची) → कार्ड दबाने पर guide: "App share: user guide + test flow" (3 भाग: ऐप साझा, औज़ार भेजना/लेना, जो fail होना चाहिए), हर कदम पर "दिखना चाहिए", tick browser में याद रहते हैं। नई guide जोड़ना: `cloud/web-app/src/lib/testGuides.js`। Cloud restart ज़रूरी नहीं, सिर्फ़ web build (हो चुका); cloud के नए build में जाएगा।

## Admin के notes वाली दो logs का विश्लेषण और सुधार (2026-12-18)
- **log 1 (`mxt7vuvvvmi`, 37 s, कोई edit नहीं):** note — clip बदलते समय preview अटकता है, सिर्फ़ जब Background (blur) लगा हो; keyframe + background बंद करने पर नहीं। **वजह:** `PreviewPane` चलते समय पीछे के blur के लिए हर clip पर नया ExoPlayer (दूसरा video decoder) बनाता/छोड़ता था। **सुधार:** चलते समय blur वाला स्थिर frame; ठहरे हुए (paused) में पहले जैसा चलता हुआ blur। Export पर असर नहीं।
- **log 2 (`mxt8wvlahz7`, 51 s):** note — main track में photo जोड़ने पर timeline चलती है पर preview में नहीं दिखता, clip बदलते समय रुकती है। **वजह:** photo का frame हर 0.1 s के नए समय-कुंजी पर दोबारा decode (बड़ा PNG) हो रहा था और हर बार रद्द होता था → चलते समय कभी दिखता नहीं, CPU भी भारी। **सुधार:** photo clip का frame एक ही बार (समय 0) लोड होता है।
- Memory पंक्तियाँ ठीक आईं: RAM ~2.4 GB खाली, heap 30–60 MB → memory वजह नहीं थी।
- **परखना बाक़ी:** फ़ोन पर दोनों केस (blur background के साथ clip बदलना; वीडियो के बाद photo)। लॉग बताता है कि पहले log में tap/edit कुछ नहीं था, इसलिए automatic जाँच कुछ नहीं पकड़ती; ऐसी performance दिक़्क़तों के लिए log का "frame drop" भी जोड़ना अच्छा रहेगा।

## Trim में playhead + debug में जगह की शर्त (2026-12-18)
- **Trim:** clip का बायाँ/दायाँ किनारा पकड़ते ही playhead उसी किनारे पर (बायाँ → clip का शुरू, दायाँ → clip का अंत), और छाँटने के बाद भी नए किनारे पर। पुराना "left trim के बाद नज़ारा वही रहे (playhead पीछे खिसकाना)" नियम हटाया (`MobileTimeline.kt`)। फ़ोन पर जाँचा: बायाँ handle खींचने पर playhead 0:00 (clip शुरू) पर गया; दायाँ handle खींचने पर playhead clip के नए अंत पर।
- **Debug build:** `DeviceDoctor.MIN_FREE_BYTES` debug में 300 MB, release में 3 GB (फ़ोन में 1.6 GB बचे थे, ऐप System check पर अटका था)। `AndroidCoreTest.lowStorageFails` 100 MB पर।
- **Play परीक्षण (नया APK, फ़ोन):** blur background वाला test project और 1:25 वाला Video 1: clip बदलते समय freeze सिर्फ़ 85–110 ms (पहले 1200 ms तक)। बाक़ी: play शुरू होने पर पहली clip में लगभग 0.8–1 s का स्थायी विलंब (हर project में) — अलग जाँच बाक़ी।
- मेरे परीक्षण के trim Undo से वापस किए (Video 1 फिर 1:25)।
- **सुधार (user की शिकायत: left handle बिगड़ गया):** drag _शुरू_ होते ही playhead हिलाने से timeline खिसकती थी और handle उँगली के नीचे से हट जाता था → अब playhead सिर्फ़ drag _ख़त्म_ होने पर किनारे पर जाता है (बायाँ → clip का शुरू, दायाँ → clip का अंत)। फ़ोन पर बायाँ handle जाँचा (3.6 s → 3.2 s, playhead clip के शुरू पर); जाँच के बाद Undo।
- **Play-शुरू विलंब की जाँच:** `tick` लॉग से पता चला कि play दबने के बाद पहली clip ~0.9× गति (≈9–10% धीमी) से चलती है, अगली clip पर ट्रांज़िशन के बाद 1.0× पर। Prewarming बंद करके भी यही रहा (और cut पर freeze बढ़ा, इसलिए वापस चालू)। फ़ोन का ऑडियो आउटपुट इस समय `bt_a2dp` (Bluetooth) दिखा: संदेह वही; बिना Bluetooth दोबारा जाँच बाक़ी।
- **Play-शुरू विलंब (Bluetooth बंद करके भी):** आउटपुट `speaker` था, फिर भी पहली clip ~6–12% धीमी (3.6 s की clip ≈ 4.05 s में, अगली clip ठीक 1.0×)। यानी Bluetooth वजह नहीं; Prewarming भी नहीं। `audio=true`, स्रोत 48 kHz, 30 fps, dropped=0। वजह अभी अज्ञात; अगला क़दम ExoPlayer के clock (audio sink) को अलग से माप कर देखना। प्रयोग वाले tick लॉग हटा दिए।
- **Timeline zoom-out:** मोबाइल timeline की न्यूनतम zoom 20 → 2 dp/s (`MIN_ZOOM` in `MobileTimeline.kt`); दो उँगली pinch से अब 1:25 का project पूरा एक स्क्रीन में आ सकता है। (pinch adb से नहीं भेजा जा सकता, इसलिए सिर्फ़ build + install जाँचा; user फ़ोन पर आज़माएँ।)
- **Photo के आसपास cut का अटकना:** (1) video clip का अंत अब timeline की घड़ी पूरी होते ही छूटता है, जब अगली clip video नहीं (photo/अंत) — पहले player के रुकने का इंतज़ार होता था (player ~10% धीमा) और playhead अटका रहता था। (2) photo के दौरान अगली video का frame पहले से तैयार (seek) ताकि photo→video cut पर decoder शुरू न करना पड़े (`NativePlayer.android.kt`)। फ़ोन पर photo वाला project नहीं बना सका: user जाँचे।
- **Editor log में clip का ब्योरा:** `EditorLog.clipShown` — preview में clip बदलते ही (चलते/रुके) `clip[i] … shown at Xs (playing|paused): filter, transition, animIn/animOut, effects, motion, keys, crop, mask…` (सिर्फ़ जो डिफ़ॉल्ट से अलग है) लिखता है। `PreviewPane.kt` में `LaunchedEffect(i, playing, sc)`।
- **Preview पर pinch/drag (चुनी main clip):** `MobileEditor.kt` में `KeyDrag` का दूसरा उपयोग (keyframe न हों तब): दो उँगली = zoom 0.3×–4× (1× पर चिपकता है), एक उँगली = खिसकाना (बीच पर चिपकता है); cyan चौखटा + किनारों पर बीच के निशान, चिपकने पर पूरी रेखा। Export (`Tools/makereel.py`) में zoom<1 अब `placed_fit` से (kali जगह)। Overlay पर pinch/drag पहले से `OverlayLayer` में है। **Tools cloud पर republish करना बाक़ी।**
- **Link आइकन (CapCut जैसा):** `Timeline.linked` (डिफ़ॉल्ट true; reel.json में `unlinked`), आइकन तभी दिखता है जब कोई clip या overlay चुना हो (keyframe के बग़ल में), दबाने पर toast "Linked/Unlinked…" (3 भाषाएँ)। linked में delete/trim/move/duplicate पर overlay और आवाज़ उसी clip के साथ खिसकती हैं (clip हटे तो उसके ऊपर वाली भी हटती है) — `TimelineModel.follow`, `LinkedTrackTest`।
- **दायाँ trim:** playhead clip के अंत से 0.05 की जगह 0.01 s पहले।
- **कई audio track + एक track पर कई sound + trim:** Sound पैनल में "Choose file" अब नई आवाज़ को `Voice` बनाकर playhead पर जोड़ता है (`AudioTab` in `LibraryPanel.kt`; लंबाई `TimelineHost.audioLength` → `engine.mediaDuration`)। `Voices` की मौजूदा lane/trim/split/duplicate/move/mute सब चलते हैं: जगह खाली हो तो उसी पट्टी में, टकराए तो नई पट्टी; चुनने पर किनारे खींचकर trim। पुरानी अकेली `music` पहली बार नई आवाज़ जोड़ते ही आम पट्टी बन जाती है (उसकी दोहराने वाली लूप तब नहीं रहती)। पट्टी का नाम: `voice-…` = Voiceover, वीडियो = निकली आवाज़, बाक़ी = "♪ फ़ाइल का नाम"। "Add audio" खाली पट्टी पहले से दबने योग्य नहीं (जोड़ना Sound टूल से)। फ़ोन पर दो sound (दो पट्टी) जोड़कर दिखे; trim/एक पट्टी में कई आवाज़ें उसी पुराने voiceover कोड पर।
- **Rotate पर Home पर चले जाना:** `MainActivity` में `android:configChanges` (orientation, screenSize, …) — अब फ़ोन घुमाने पर activity दोबारा नहीं बनती, editor/कोई भी screen वहीं रहती है। फ़ोन पर editor में landscape/portrait घुमाकर जाँचा: Home पर नहीं गया। (जाँच के बाद फ़ोन की auto-rotate सेटिंग पहले जैसी की।)
- **क्रैश सुधार:** voice पट्टी चुनकर Delete दबाने पर `MobileEditor.kt` में `voices[-1]` से ऐप बंद हो जाता था → `getOrNull`।
- **Scene editor loader:** project का data आने तक चक्र + "Loading…" (3 भाषाएँ) (`SceneEditor.kt`)।
- **Mute न होना (track का mute आइकन):** Android पर `PreviewPane.kt` muted आवाज़ें भी player को दे रहा था (सिर्फ़ desktop में छनती थीं) → अब `filter { !it.muted }`; और mute/trim से बदली सूची में पुराने `MediaPlayer` को छूने पर क्रैश न हो, इसके लिए `NativePlayer.android.kt` में `runCatching`।
- **Volume popup में ✓ दबाने पर क्रैश (NPE):** `MobileEditor.kt` का popup lambda `loud!!` पढ़ता था जबकि ✓ से `loud = null` हो चुका था → `?: return@…`; ऐसे ही `pace!!`, `sheet!!`, `curving!!` भी हटाए। फ़ोन पर वही क्रम (play, volume बदलना, Apply to all, ✓) दोहराया: क्रैश नहीं।

## Export: video overlay के frame एक ही decoder से (2026-12-20)
- **पहले:** `VideoFrames` हर frame पर `MediaMetadataRetriever.getFrameAtTime` (हर बार अंदर नया decoder: धीमा, `C2_NO_MEMORY` का ख़तरा)।
- **अब:** `tools/makereel/SequentialDecoder.kt` — एक `MediaCodec`, क्रम से आगे; पीछे या 2 s से ज़्यादा आगे हो तभी seek; rotation ख़ुद; YUV→RGB `YuvPixels.kt` (JVM test `YuvPixelsTest`)। decoder न खुले / 10-bit / अटके तो पुराना retriever वाला रास्ता। ffmpeg वाला रास्ता नहीं लिया (हमारे build में JPEG encoder नहीं)।
- Log: `adb logcat -s VideoFrames` → `overlay frames=N avg=X ms sequential|retriever`।
- **बाक़ी:** build + unit tests हरे; **फ़ोन पर overlay export जाँचा नहीं** (फ़ोन जुड़ा नहीं था)। जाँचना: overlay का रंग, सीधा/उल्टा (portrait video), समय, और log की avg ms।

## बिंदु 3–6 + export की REC log (2026-12-20)
- **REC log:** अब `EXPORT tapped` (settings, clip/overlay गिनती) और हर job की `started / step / error / done (समय)` पंक्तियाँ, memory के साथ (`JobLog` → `EditorLog`, सिर्फ़ debug build)। REC दबाने से पहले की भी ring में रहती हैं; ऐप क्रैश होने पर memory वाली log चली जाती है।
- **Export जाँच (CPH2467, 30 s + portrait video overlay, 1080p):** सफल, overlay सीधा और रंग ठीक। frame औसत 106 → 75–80 ms (YUV बदलाव सब core पर), कुल 89 → 68–74 s। **आगे:** decoder के frame को overlay के असली आकार तक ही छोटा करें (अभी 1920 तक)।
- **Play की धीमी शुरुआत (वजह पक्की):** player की audio घड़ी पहले ~2 s लगभग 0.9× चलती है। प्रयोग में audio track बंद करते ही शुरू से 1.00× (एक माप)। code में सिर्फ़ यह जोड़ा कि player की जगह हिलने तक playhead न चले; **0.9× वाली शुरुआत अभी ठीक नहीं हुई**।
- **Storage cleanup:** Settings → Storage (सिर्फ़ Android)। `storage/StorageCleaner.kt` + test: temp files, और ऐप की बनाई reverse / साफ़ audio / gif / mask फ़ाइलें जिनका नाम किसी json में नहीं। job चलते समय मना।
- **Licenses:** Settings → Open source licenses। **बाक़ी:** LGPL / Apache का पूरा पाठ साथ में जोड़ना।
- **पुराना Android (API 24–28):** Gallery export + `WRITE_EXTERNAL_STORAGE` (maxSdk 28)। ऐसे फ़ोन पर जाँचा नहीं।
- **Signing:** root में `keystore.properties` (storeFile, storePassword, keyAlias, keyPassword) रखो तो release sign होगा; git से बाहर। keystore और 1024 px+ icon यूज़र देगा।
- **Desktop preview:** Highlights/Shadows/Sharpen जुड़े; Cut out के लिए server `POST /cutout` (Tools/cutout.py)। चलाकर नहीं देखा; `Tools/venv` में `onnxruntime` नहीं है।
- **(बाद का प्रयोग, 2026-12-20)** audio buffer छोटा (40–80 ms) करके देखा: शुरू के 1 s की चाल 0.9× ही रही (3-3 माप, `vxx`)। वजह Media3 `AudioTrackPositionTracker` की 10% smoothing है; ऐप से बदलने का सुरक्षित रास्ता नहीं मिला। कोई code नहीं जोड़ा; इसे खुला छोड़ा।
- **Overlay frame छोटा पढ़ना (2026-12-20):** `Media3ReelRenderer.widest()` overlay की सबसे बड़ी दिखने वाली चौड़ाई निकालता है, `SequentialDecoder` उतना ही बड़ा frame बनाता है (ज़्यादा छोटा करते समय 4 नमूनों का औसत)। CPH2467 पर वही test: 75–80 → **41 ms/frame** (540×960)। Output का overlay सीधा और साफ़।

## Timeline की audio पट्टी (2026-12-20)
- "Add audio" placeholder अब तभी दिखता है जब कोई audio न हो (या पुरानी एक-music हो)।
- Sound panel में अब timeline की सारी audio की सूची (नाम, समय, delete); चुनी हुई सबसे ऊपर, घेरे में। चुनी audio के toolbar में Sound बटन जोड़ा।
- Audio पट्टी की ऊँचाई 26 → 36 dp। File के नाम के आगे वाला 13 अंकों का समय अब नहीं दिखता।
- CPH2467 पर जाँचा: पट्टी, placeholder और चुनी audio वाला panel। Tests पास।

## Audio पट्टी पर beat dots (2026-12-20)
- `model/Beats.kt` (bass के अचानक उछाल), `ui/BeatCache.kt`; Android में `LocalEngine.beats()`। Voiceover (`voice-…`) पर dots नहीं।
- Split: playhead किसी beat से 0.12 s के अंदर हो तो cut ठीक beat पर (audio, video, overlay)।
- CPH2467 पर dots दिखे; `BeatsTest` (3) और बाकी tests पास। Phone पर beat-snap वाला cut हाथ से नहीं जाँचा।
- Desktop पर अभी dots नहीं (`Engine.beats` खाली)।

- Trim (audio, video, overlay) का handle beat dot के पास पहुँचे तो वहीं टिकता है और phone हल्का vibrate करता है (2026-12-20)। Tests पास; phone पर हाथ से जाँचना बाकी।

- Preview में zoom / खिसकाते समय हल्का vibration (2026-12-20): main clip 1x या बीच की रेखा पर; overlay बीच / पूरी चौड़ाई पर टिके या किनारा frame से बाहर जाए। Tests पास; phone पर हाथ से जाँचना बाकी।

## Vibration सीधा motor से (2026-12-20)
- अब `TimelineHost.buzz()` → `LocalEngine.buzz()` (20 ms, `VIBRATE` permission, usage MEDIA), ताकि phone की touch-vibration setting बंद होने पर भी चले। पहले वाला `performHapticFeedback` हटा दिया।
- CPH2467 पर audio trim खिसकाकर जाँचा: system log में app के vibrations दर्ज हुए (touch setting बंद रहते हुए)। Preview zoom वाला vibration हाथ से जाँचना बाकी।

## REC log की जाँच का command
```bash
cd /Volumes/MyExternalDrive/projects/VideoMaker && python3 scripts/analyze_editor_log.py --pull
```
- बिना `--pull`: `debug-logs/` की सबसे नई log। विकल्प: `--note "क्या गड़बड़ हुई"`, `--no-audio`, `--lang hi|en|auto`। Report `<log>.report.md` में।

## Timeline पर चुनाव करने पर क्या होता है (mobile editor, 2026-12-21)
Code: `MobileEditor.kt` (नीचे के menu), `MobileTimeline.kt` (पट्टियाँ, handle)। Menu बाएँ-दाएँ scroll होता है; चुनाव होने पर सबसे बाएँ ⌄ बटन चुनाव हटाता है। खाली जगह दबाने से भी चुनाव हटता है।

### 1. कुछ भी चुना न हो — main menu
Text · Sound · Overlay · Sticker · Captions · Voiceover | Canvas · Aspect ratio
(video न हो तो Text, Overlay, Sticker, Captions, Voiceover धुंधले)

### ऊपर की पंक्ति (हर हालत में)
Play/Pause · ✂ Split (playhead पर main clip) · ◇ Keyframe (clip/overlay चुना हो तब चालू) · 🔗 Link (clip/overlay चुनने पर; पीला = text/sticker/audio main clip के साथ चलेंगे) · ⌒ Keyframe curve (दो keyframe के बीच) · Undo · Redo

### 2. Main video clip
**क्या होता है:** पीला घेरा, दोनों तरफ़ trim handle, बीच में समय (speed बदली हो तो वह भी), keyframe के निशान। दूसरी clip चुनने पर playhead उसकी शुरुआत पर जाता है। वही clip दोबारा दबाने पर चुनाव हटता है। Preview पर cyan चौखट: pinch = zoom, खींचना = खिसकाना (1x और बीच पर टिकता है, vibrate)।
**Menu:** Split · Delete (कम से कम 2 clip हों) · Filters · Effects · Adjust · Opacity · Remove background · Transitions (पहली clip पर बंद) | Volume · Audio cleanup · Voice effects · Extract audio | Speed · Reverse · Rotate · Replace · Rearrange · Duplicate | Animation · Crop · Mask · Titles
**दबाकर रखें:** clip को खींचकर क्रम बदलें।

### 3. Main track की photo clip
**Menu:** Split · Delete · Filters · Effects · Adjust · Opacity · Animation · Remove background | Crop · Mask · Rotate · Replace · Duplicate
(आवाज़, speed, reverse नहीं। Transition दो clip के बीच के गोल बटन से।)

### 4. Overlay (video / photo / sticker)
**क्या होता है:** पट्टी पर handle, playhead उसकी शुरुआत पर, preview पर पीला घेरा। Preview में खींचें / pinch करें (बीच और पूरी चौड़ाई पर टिकता है)। Timeline पर खींचकर समय और पट्टी बदलें (बिना चुने हो तो पहले दबाकर रखें)।
**Menu:** Split · Delete · Filters · Effects · Adjust · Opacity · Animation · Remove background · Mask | Volume · Audio cleanup · Voice effects · Extract audio | Speed · Reverse · Crop · Replace · Duplicate
(Volume, cleanup, effects, extract, speed, reverse सिर्फ़ video overlay पर; photo पर संदेश आता है। Sticker पर Crop "coming soon"।)
**पट्टी के बाएँ (शुरू में):** ≡ पूरी पट्टी ऊपर-नीचे · आँख = छिपाना · speaker = आवाज़ बंद

### 5. Audio पट्टी (गाना / voiceover / निकाली हुई audio)
**क्या होता है:** पीला घेरा और दोनों तरफ़ handle। दोबारा दबाने पर चुनाव हटता है। दबाकर रखें = खिसकाना। पीले dots = beat (voiceover पर नहीं); trim और Split beat के पास वहीं टिकते हैं (trim पर vibrate)।
**Menu:** Sound · Split · Delete · Volume · Mute/Unmute · Fade · Audio cleanup · Voice effects | Duplicate
**पट्टी के बाएँ:** speaker = उस पूरी पट्टी की आवाज़ बंद

### 6. बाकी पट्टियाँ (चुनी नहीं जातीं, सीधे खुलती हैं)
- **Text पट्टी:** Titles sheet
- **Captions पट्टी:** उस line का editor
- **दो clip के बीच गोल बटन:** Transition sheet
- **＋ बटन:** नई clip जोड़ना

## नए editor UI की योजना (22 दिसंबर 2026)
- EduVersam के mobile/desktop design और app की तुलना, कमियाँ और phase: `docs/editor-ui-plan.md`
- तय नियम (user): mobile और desktop में options एक जैसे; app में जो feature है पर design में नहीं, वह रहेगा, सिर्फ़ रूप बदलेगा।
- अभी सिर्फ़ योजना है, code नहीं बदला।

## नया editor UI — पहला हिस्सा (22 दिसंबर 2026)
- **Menu** (File, Edit, View, Tools, Window, Help) Mac के अपने menu bar में (user का फ़ैसला): `host/NativeMenu.kt` पुल, `desktopApp/main.kt` में `MenuBar`।
- **Desktop layout** (चौड़ाई ≥900dp, ऊँचाई ≥500dp): ऊपर "JugnuClip Pro" + Export, बायीं dock वाला library panel, बीच में preview, दायें Inspector, नीचे toolbar और पूरी चौड़ाई की timeline (फ़ोन वाली: overlay, voiceover, captions पंक्तियाँ)।
- **एक ही code:** desktop और फ़ोन दोनों `MobileEditor` के वही tools और sheets लगाते हैं (`wide = true`); जगह `ui/desktop/DesktopFrame.kt` तय करता है। नया tool जोड़ने पर दोनों में आएगा।
- **Coming soon:** design के जो option बने नहीं, वे धुँधले + "Soon"; नाम `EditorLabels` की `soon*` सूचियों में, अनुवाद `EditorStrings.kt` में। Sheets में `ui/mobile/SoonRow.kt`।
- Desktop पर reverse, audio cleanup, voice effects अभी नहीं (`TimelineHost.canMakeFiles`), दबाने पर "Coming soon"। Beat dots भी नहीं।
- फ़ोन: नए रंग (#0F0F12, #1C1C22, #FFD60A), "JugnuClip" और Export pill, ratio badge, खाली project का card।
- 600–900dp (tablet) और कम ऊँचाई वाली screen पर पुराना layout ही है।
- **अभी बाक़ी:** right-click menu, keyboard shortcuts, design वाले export/settings dialogs, inspector के tabs, V16 वाली sheet शैली, track headers।
- जाँच: सारे tests पास; UI की तस्वीरें offscreen बनाकर देखीं (नक़ली host, बिना असली video)। असली फ़ोन और desktop app पर जाँच बाक़ी।

## Desktop UI design जैसा + phone / desktop का code अलग (22 दिसंबर 2026)

**अब code कहाँ है (`timeline/.../ui/`):**
- `editor/EditorCore.kt` — सांझा दिमाग: चुनाव, sheets, काटना / हटाना / बदलना। दोनों यही इस्तेमाल करते हैं, इसलिए option एक से रहते हैं।
- `mobile/` — phone का ढाँचा (`PhoneLayout.kt`), phone की timeline (`MobileTimeline.kt`), phone के tools और sheets।
- `desktop/` — desktop का अपना UI: `DesktopEditor.kt` (menu, toolbar, Inspector), `DesktopFrame.kt` (header + panel), `DeskTimeline.kt` (अलग timeline), `DesktopBars.kt`, `DeskInspector.kt`।
- Inspector के अंदर की tool-sheets (Filters, Adjust, Speed, Mask ...) अभी दोनों में सांझी हैं।

**Desktop में नया:** design जैसा header और गोल panel; बाईं तरफ़ नाम वाली dock; preview के ऊपर ratio / आकार और नीचे चलाने की पट्टी; Inspector (बिना चुनाव: project विवरण और Canvas; चुनने पर Basic / Adjust / Speed / Mask)।
**Desktop timeline:** बाईं तरफ़ track के नाम टिके रहते हैं; mouse से clip, overlay, आवाज़ खींचना और किनारे से छोटा करना; ruler खींचो = playhead; trackpad आड़ा scroll = आगे-पीछे; Cmd + wheel = zoom।

**अभी "Coming soon":** Editing menu, Shortcuts, Settings, account, Fit, loop, volume, snapshot, marker, track lock, video track की आँख।
**जाँच:** offscreen तस्वीरें और mouse से खींचने की जाँच (overlay, आवाज़, trim, क्रम बदलना) पास। असली desktop app पर आँखों से जाँच बाकी।


## Desktop: phase योजना, और timeline के thumbnail / ruler (22 दिसंबर 2026)

- **योजना:** 61 desktop images को 11 phase में बाँटा: `docs/desktop-ui-phases.md` (हर phase में क्या बना है, क्या बाक़ी, और image की file)।
- **ठीक किया (`ui/desktop/DeskTimeline.kt`):** timeline window से लंबी होते ही पूरी पट्टी बीच में align होकर बाईं ओर खिसक जाती थी, इसलिए thumbnail, ruler, clip का नाम और बायाँ handle नहीं दिखते थे। अब बाईं ओर से शुरू होती है।
- Thumbnail की चौड़ाई video के आकार से (खड़ी video = पतले); नया frame आने तक पहला frame दिखता है।
- Ruler की लकीरें साफ़, बाईं ओर चालू समय। Clip / audio / overlay का नाम scroll करने पर भी दिखता है।
- **Fit** अब लंबी timeline भी पूरी दिखाता है (पहले zoom 20 पर रुकता था); zoom की slider और बटन गुणा के हिसाब से।
- **Clip पर click:** playhead वहीं आता है जहाँ click किया (पहले clip के शुरू में कूदता था)। सिर्फ़ desktop पर।
- **पता चला, बदला नहीं:** एक clip की सीमा 60 second है (`TimelineModel.MAX`, `ImportClips.kt`, phone का `ReelSpec.kt`, server का preview audio)।
- जाँच: 208 tests में 0 fail (1 skip); offscreen: 1:42 और 2 घंटे (120 clips) की timeline पर thumbnail, ruler, scroll, trim, Fit। असली desktop app में restart के बाद देखना बाक़ी।


## Desktop Phase 1: मुख्य ढाँचा और timeline (22 दिसंबर 2026)

विवरण और बची चीज़ें: `docs/desktop-ui-phases.md`, Phase 1।

**नई files (`timeline/.../`):**
- `ui/desktop/DeskLibrary.kt` (बायाँ panel), `DeskMedia.kt` (media की सूची, जोड़ना), `DeskKeys.kt` (shortcuts), `Waveform.kt`; `ui/WaveCache.kt` (एक-एक मिनट के टुकड़े)
- `model/Locks.kt`: ताला (`Timeline.videoLocked`, `Overlay.locked`, `Voice.locked`) और निशान (`Timeline.markers`)। `ReelAdapter` इन्हें reel.json में रखता है: `videoLock`, `lock`, `markers`।
- `app/desktopApp/DesktopFileDrop.kt`: Finder से फ़ाइल; पुल `host/DesktopProject.kt` का `FileDrop`।
- Server: `GET /pcm` (mono, 8000 Hz) waveform और beat के लिए; `/duration` अब audio भी नापता है।

**याद रखने लायक:**
- ताला एक ही जगह लागू होता है: `TimelineEditor.onHistory` (सिर्फ़ desktop)। Undo / redo और track के बटन `onForce` से जाते हैं। Phone ताला नहीं मानता, क्योंकि वहाँ खोलने का बटन नहीं है।
- लिखते समय shortcut बंद रहते हैं (`InterceptPlatformTextInput`), इसलिए नए text खाने में अलग से कुछ नहीं करना।
- `LibraryPanel.kt` अब सिर्फ़ tablet (600–900dp) का है; desktop उसके Audio / Text / Effects / Transition वाले हिस्से Phase 3 तक इस्तेमाल करता है।
- नई clip पर पहले से "Slow zoom out" लगा होता है (`Clip.motion = "out"`), इसलिए Effects पट्टी में वही दिखता है।
- लंबा project खुलते ही timeline एक बार अपने-आप Fit होती है।

**जाँच:** 219 tests, 0 fail, 1 skip; offscreen mouse और keyboard: ताला, निशान, snap, खींचकर जोड़ना, लिखते समय shortcut बंद, 2 घंटे की timeline। `/pcm` असली ffmpeg से जाँचा। **बाक़ी:** असली desktop app में, ख़ासकर Finder से फ़ाइल डालना और असली video की waveform।


## Desktop Phase 2: menu bar, right-click, shortcuts (22 दिसंबर 2026)

पूरी सूची (क्या चलता है, क्या Coming soon): `docs/desktop-ui-phases.md`, Phase 2।

- **Shortcuts एक जगह:** `ui/desktop/DeskKeys.kt` का `DeskKey`; type `host/Shortcut.kt` (`cmd` = Mac पर ⌘, बाकी पर Ctrl)। System `DeskSystem.os` से, जिसे desktop `main.kt` भरता है। Menu, right-click, tooltip और keyboard सब यही पढ़ते हैं, इसलिए लिखी key और चलने वाली key कभी अलग नहीं होती।
- **Menu की सूची:** `ui/desktop/DeskMenus.kt`; दिखाना `MenuPopup.kt` (`MenuRow`, `ContextMenu`, `rightClick`)। Mac पर `NativeMenu` → `main.kt` का `MenuBar`। ⌘ / ⌥ के बिना वाली keys (F, ⌫, ⇧Z) Mac के menu में सिर्फ़ नाम के साथ लिखी हैं: असली accelerator बनाते तो खाने में लिखते समय भी पकड़ लेतीं।
- **Cut / Copy / Paste:** `model/Pieces.kt` (tests: `PiecesTest`), याद `DeskClipboard` में; दूसरे project में भी paste होता है (तब file का पूरा path जाता है)।
- **Select all** के बाद Delete: कोई एक पट्टी भी locked हो तो कुछ नहीं हटता, message आता है।
- **Media का नाम:** `Timeline.names` (reel.json में `names`)। File का असली नाम नहीं बदलता। खाली नाम = panel से हटाया हुआ। Delete कभी disk की file नहीं मिटाता।
- **Show in folder:** server का नया `/reveal` (सिर्फ़ काम के folder की files; Finder / Explorer / xdg-open)।
- **Open / Recent / Save as:** `TimelineScreen.openProject` पहले `reel.json` जाँचता है; न मिले तो message और Recent से हटाना। Save as सिर्फ़ `reel.json` नए project में लिखता है, videos जहाँ हैं वहीं रहते हैं।
- **बंद करना:** File → Quit, window का X और Mac का ⌘Q सब `ui/state/QuitGuard` से। Auto save चालू: पहले save, फिर बंद। बंद हो: Save / Quit without saving / Cancel। Save न हो पाए तो app खुला रहता है।
- **Desktop toast:** पहले desktop पर `showToast` खाली था, यानी "Coming soon" और "locked" वाले message दिखते ही नहीं थे। अब `DesktopToast` (jvmMain) नीचे बीच में दिखाता है।
- **नए शब्द:** `EditorLabels.deskMenu` ("|" से अलग, क्रम `host/Word.kt`)। `EditorStringsTest` तीनों भाषाओं की सूचियों की लंबाई मिलाता है।
- **जाँच:** 244 tests, 0 fail (1 skip); Windows / Mac / Ubuntu की keys, right-click, panels और quit को बनाई हुई screen पर चलाकर देखा। Mac की असली ऊपर वाली पट्टी और Finder खुलना असली app में user को देखना है।

## Desktop Phase 3: बायाँ panel, और handoff doc (22 दिसंबर 2026)

क्या चलता है और क्या Coming soon: `docs/desktop-ui-phases.md`, Phase 3। शुरू करने वाली doc: `docs/desktop-ui-guide.md`।

- **Code:** `ui/desktop/library/` (हर tab की file), `ui/desktop/MediaDrag.kt` (`DragCard`, `Aim`: समय / clip / जोड़ पर गिराना), `DeskLayout.open(dock, tab)`। पुरानी `ui/desktop/DeskLibrary.kt` इसी folder में बँट गई।
- **Model:** `Subtitles.kt` (SRT / VTT), `Preset.kt`, `TitleStyle.kt`, `Shelves.kt` (chips किसमें क्या), `Captions.tidy`, `Timeline.shelf` (लाई गई audio किस tab की है; `reel.json` में `shelf`)।
- **Host के नए काम:** `pickFiles`, `readText`, `recordings`, `sounds`, `recall` / `keep`; mic में `inputs`, `input`, `level`, `discard`।
- **अपने sound effects:** `scripts/make_sounds.py` → `server/src/main/resources/sounds/` (15 WAV)। Server इन्हें app के private folder में खोलता है; `GET /sounds`।
- **Voiceover:** desktop पर `rememberVoiceSession(apart = true)`: सिर्फ़ पुराना take बदलता है, music बचता है। Phone पर पुराना नियम ही है।
- **ठीक हुआ:** Rename box में cursor / Enter / Esc; popup बंद होने पर shortcuts; खुलते ही Fit की चौड़ाई।
- **Screen के tests अब project में:** `timeline/src/jvmTest/.../desk/`, `app/shared/src/jvmTest/.../desk/`, `app/desktopApp/src/test/`। `scripts/check.sh` (सब जाँचो), `scripts/design_compare.py` (design और हमारा रूप साथ)।
- **जाँच:** 262 tests, 0 fail, 1 skip (इनमें हर tab के click, drag, undo, record और हिंदी / Hinglish रूप); Android build साफ़। **बाक़ी:** असली app में mic, level, sound effects सुनना, असली project पर captions।


## Desktop Phase 4: Video clip का Inspector (22 दिसंबर 2026)

क्या चलता है और क्या Coming soon: `docs/desktop-ui-phases.md`, Phase 4।

- **UI:** `ui/desktop/inspector/` (Basic, Animation, Adjust, Speed, Mask)। Desktop पर phone वाली sheet नहीं खुलती; `DeskLayout.open(Inspect.X)`। Phone का UI वैसा ही है।
- **Project में नए field** (default पर `reel.json` में कुछ नहीं): clip / overlay का `place` (खिसकाव, घुमाव, flip), clip का `grade` (curves + wheels), `off`; keyframe में अपनी चाल `b:x1,y1,x2,y2`। पुराने project वैसे ही खुलते हैं।
- **Model:** `Place.kt`, `Grade.kt`, `Shown.kt`, `Framing.spot`, `Adjust.auto`।
- **Export:** `Tools/makereel.py` (`grade_filter`, `read_place`, `free_fit`) और Android `Media3ReelRenderer.kt` / `Turned.kt` / `ReelSpec.kt`। Preview में रंग `preview/GradeEffect.kt` से (desktop, Android 13+)।
- **Reverse desktop पर:** `POST /reverse` (`server/.../jobs/ClipReverse.kt`), असली नाप और fps में; नई file project के `input/raw` में, मूल file वैसी ही। `TimelineHost.canReverse`।
- **Windows का Redo:** menu और shortcut की सूची में अब Ctrl+Shift+Z दिखता है (user के कहने पर); Ctrl+Y भी पहले जैसा चलता है।
- **ठीक हुआ:** preview पर clip को धीरे खींचने पर वह बीच की रेखा से चिपककर निकलती नहीं थी।
- **जाँच:** 282 tests, 0 fail, 1 skip; Android build साफ़; `makereel.py` से 10 scene का नमूना export देखकर। **नहीं जाँचा:** असली app और असली video, phone पर नया export, iOS / web targets का compile (उनकी libraries यहाँ नहीं हैं)।
- **ध्यान:** `makereel.py` के बदलाव cloud पर publish नहीं हुए; दूसरे users को Tools फिर से publish करने पर मिलेंगे।


## Desktop Phase 5: Text, Sticker, Transition, Effect, Preset का Inspector (22 दिसंबर 2026)

क्या चलता है और क्या Coming soon: `docs/desktop-ui-phases.md`, Phase 5।

- **UI:** `ui/desktop/inspector/` में `TextInspector.kt`, `ColorField.kt`, `StickerTab.kt`, `LookInspectors.kt`, `TextStage.kt`; चुनाव `ui/desktop/Picked.kt` (`DeskLayout.part`)। Phone का UI वैसा ही है।
- **Project में नए field** (default पर `reel.json` में कुछ नहीं): text का `look`; clip का `strength`, `ease`, `preset`, `rest`; overlay का `strength`, `preset`, `rest`। `rest` = effect / transition / preset में से क्या बंद है। पुराने text बिल्कुल पहले जैसे बनते हैं।
- **Export:** `Tools/makereel.py`, नई `Tools/textanim/rich.js` (`card.html`, `rendercard.js` इसे मानते हैं), Android `CardRenderer.kt`, `FxExport.kt`, `ReelSpec.kt`।
- **जाँच:** 303 tests, 0 fail, 1 skip; Android build साफ़; text की चाल Kotlin और `rich.js` में 4474 जगह मिलाई, सब बराबर; सारे transition (हर चाल के साथ) और effect (पूरे और 40%) ffmpeg से; 4 scene का असली export देखकर; हिंदी, Hinglish और 1280×720 की तस्वीरें। **नहीं जाँचा:** असली app और असली video, phone पर नया export, iOS / web targets का compile।
- **ध्यान:** Tools cloud पर publish नहीं हुए। App अपनी install की हुई copy चलाता है (user के Mac पर `/Volumes/MyExternalDrive/VideoEditerDesktop/VideoMaker-Tools`, 16 दिसंबर की), इसलिए publish और update होने तक desktop **export** में Phase 4 और 5 के नए रूप नहीं आते (preview में आते हैं)।

## Desktop Phase 6: Audio Inspector (22 दिसंबर 2026)

क्या चलता है और क्या Coming soon: `docs/desktop-ui-phases.md`, Phase 6।

- Desktop पर cleanup, आवाज़ के effect और speed अब चलते हैं: नया server route `/process-audio`, साझा filter `core/.../audio/AudioChain.kt` (Android का `AudioCleaner` भी यही लेता है)।
- Preview की गड़बड़ी ठीक: server `/preview-audio` fade और 100% से ऊपर की आवाज़ छोड़ देता था।
- Phone का UI नहीं बदला।
- **जाँच:** पूरा `scripts/check.sh` 314 tests, 0 fail, 1 skip; Android, desktop, server compile; हर filter असली ffmpeg पर; हिंदी / Hinglish की तस्वीरें। **नहीं जाँचा:** असली app, कान से सुनकर, असली export, phone पर।

## Desktop Phase 7: Background (22 दिसंबर 2026)

- विवरण: `docs/desktop-ui-phases.md`, Phase 7। Rang, gradient, texture, अपनी तस्वीर, blur, eyedropper।
- `Tools/makereel.py`: `bake_canvas` और "रंग*गहराई"; साथ में पुरानी गड़बड़ी ठीक: 3 second से छोटे project का export audio पर fail होता था (loudnorm)। **Tools cloud पर publish बाक़ी।**
- **जाँच:** 7 तरह के background का असली desktop export देखा। **नहीं जाँचा:** phone पर export।

## Desktop Phase 9: Dialog, Settings, Project Hub (22 दिसंबर 2026)

विवरण: `docs/desktop-ui-phases.md`, Phase 9. नई files: `DeskExport.kt`, `DesktopHub.kt`, `DeskExportDialogs.kt`, `DeskAppSettings.kt`, `timeline/MissingMedia.kt`।

## Desktop Phase 10: Captions editor (22 दिसंबर 2026)

विवरण: `docs/desktop-ui-phases.md`, Phase 10. नई files: `model/CaptionEdit.kt`, `inspector/CaptionInspector.kt`।

## Desktop Phase 11: Pro tools (22 दिसंबर 2026)

विवरण: `docs/desktop-ui-phases.md`, Phase 11. नई files: `model/ProTools.kt`, `inspector/ProInspector.kt`। `Timeline.markerNames` reel.json में `markerNames` नाम से सेव होता है।

## Web-app: नया design cloud में (22 दिसंबर 2026)

- `~/Desktop/web-app` वाला नया code (Home slider, Features, Platforms, FAQ, नया legal रूप) `cloud/web-app` में डाला और `npm run build` किया; तैयार site `cloud/src/main/resources/web` (6.6 MB) में है। **लागू करने के लिए cloud (8090) restart और server पर deploy बाक़ी।**
- **Fonts अपने पास:** `src/assets/fonts/` (woff2, OFL licence साथ में) + `src/styles/fonts.css`। Google Fonts का link मत जोड़ना: `CloudApp.kt` की CSP उसे रोकती है।
- **Download:** `/download` पेज, और Platforms व Account पर बटन। Link सिर्फ़ `src/config/downloads.js` में (`android`, `mac`); ख़ाली हो तो "जल्द आ रहा है" दिखता है। **दोनों link अभी ख़ाली हैं।**
- **Wireframes सिर्फ़ admin में:** `/admin/wireframes` (`pages/AdminWireframes.jsx`, Dashboard पर बटन)। Admin के सारे पेज अलग JS टुकड़ों में। तस्वीरें (1.1 GB) git/build में नहीं, सिर्फ़ `~/Desktop/web-app/wireframe-assets/` में; dev server उन्हें web-app के अपने `wireframe-assets/` से दिखाता है, न मिलें तो schematic दिखता है।
- **Website पर वही feature लिखो जो app में है:** `EditorStrings.kt` की `soon*` सूची वाली चीज़ें (Video scopes, Auto reframe, Motion tracking, Multi-cam, Auto ducking, Batch export, Bilingual captions...) बनने से पहले मत लिखना। Before/After का text `src/i18n/beforeAfter.js`।
- **Router:** `navigate("/x?y=1")` अब सही पेज खोलता है (`path` में सिर्फ़ pathname)।
- **`vite.config.js`:** `/api`, `/v1` proxy (8090) वापस; dev port अब 3000। Build cloud के अंदर हो तो `resources/web` में, बाहर हो तो `dist` में।
- **जाँच:** `:cloud:test` 42 tests, 0 fail, 7 skip; अलग test cloud (8099) पर fonts, सारे पेज, dev proxy से signup, और बिना login `/admin/wireframes` → login। **नहीं जाँचा:** असली admin login के साथ admin पेज।
- **UI/details भी हो गए (22 दिसंबर 2026):** नीचे "Web-app: UI और details" देखो।


## 60 second की clip सीमा हटाई (22 दिसंबर 2026)

User ने मंज़ूर किया। अब पूरी video एक clip में आती है, phone और desktop दोनों पर (`TimelineModel.MAX` = 24 घंटे, सिर्फ़ ग़लत संख्या से बचाव)।

**लंबी clip के लिए साथ में बदला:**
- **Desktop preview की आवाज़ टुकड़ों में:** पहले पूरी आवाज़ बनकर memory में आती थी (1 घंटा ≈ 635 MB)। अब `previewAudio(..., onSound)` → `AudioOut.feed()`, 2 second ही memory में। बीच से चलाने पर server playhead से 10 second पहले से ही पढ़ता है (`dropBefore`)।
- **`HttpEngine`:** preview के दोनों stream पर 3 मिनट वाला request timeout नहीं लगता।
- **Phone timeline:** 262142 px से चौड़ी चीज़ पर Compose crash करता है, इसलिए बहुत लंबी पट्टी का सिर्फ़ screen के पास वाला हिस्सा बनता है (`strip()`)। लंबे project में pinch से और ज़्यादा zoom out होता है।
- **Phone preview की हल्की file (`PreviewProxies`):** 3 मिनट से लंबी clip के लिए नहीं बनती, असली file चलती है।
- **`Tools/makereel.py`, `rendercard.js`, `card.html`:** text का ठहरा हिस्सा एक ही तस्वीर (`hold.txt`), पहले हर second 30 PNG। 60 second से लंबे project में progress second में, और बीच की files तेज़ preset से। Text के पीछे का अँधेरा लंबी clip में भी 10 second वाली clip जितनी देर में आता-जाता है (`TextAnim.scrim` भी)।
- Desktop पर video को उसकी असली लंबाई से आगे नहीं खींच सकते (जब लंबाई पता हो)।
- **पुरानी गड़बड़ी ठीक की:** phone timeline को frame तक zoom करने पर ऊपर का समय ग़लत दिखता था।

**जाँच:** 227 tests, 0 fail, 1 skip; 1 घंटे की अकेली clip offscreen (phone, desktop); 62 second का असली export (1080p, 62.0s, text सही)। नए और पुराने text के frames (नमूने) pixel तक एक जैसे। **बाक़ी:** असली app और phone पर लंबी video, कई मिनट का export।
**ध्यान:** Tools के ये बदलाव cloud पर नहीं डाले; दूसरे users को Tools फिर से publish करने पर मिलेंगे।


## Web-app: UI और details (22 दिसंबर 2026)

- **Hero (`components/Hero.jsx`):** 4 slides की जगह एक संदेश, "ऐप डाउनलोड करें" बटन और चलता हुआ असली app। Desktop पर `desktop-play.mp4`, फ़ोन पर सिर्फ़ `phone-play.mp4` उतरता है। `AppVideo.jsx` में रोकने का बटन है; reduced motion में अपने-आप नहीं चलता।
- **असली app की तस्वीरें:** `src/assets/app/` (desktop editor, phone editor, captions, export, logo)। असली `TimelineEditor` को offscreen (`ImageComposeScene`) मुंडेश्वरी के अपने footage के साथ render करके बनीं। **App का UI बदले तो इन्हें दोबारा बनाना होगा।**
- **तस्वीरें:** सब WebP, नीचे वाली lazy। मुंडेश्वरी की असली तस्वीर (`Rew/मुंडेश्वरी मंदिर` से, बिना लोगों के)। पुरानी JPG `~/Desktop/web-app/wireframe-assets/site-originals/` में।
- **Header:** app का logo (`docs/logo/jugnu-05.png` से) और भाषा बटन (`LangToggle.jsx`)।
- **"तीन कदम" (`Steps.jsx`):** Home और Download दोनों पर। **404:** `pages/NotFound.jsx` (server अब भी 200 भेजता है)। Tab शीर्षक: `App.jsx` का `TITLES`।
- **दावे सही किए:** 5 अनुपात, export 4K (Android पर सिर्फ़ जिन फ़ोन में हो), watermark का सवाल FAQ में ("शुरू में चालू, export settings से हटता है")। **Watermark हटाना कभी paid किया तो FAQ बदलना।**
- **Desktop वाले repo में:** `.gitignore` जोड़ा, `node_modules` git की सूची से हटाया (फ़ाइलें वहीं हैं)। Commit नहीं किया।
- **जाँच:** अलग test cloud पर सारे पेज, video (Range 206), कोई टूटी तस्वीर नहीं; 375 और 320 चौड़ाई, हिंदी/English; `:cloud:test` 42 tests, 0 fail, 7 skip। **नहीं जाँचा:** असली iPhone / Safari।

### Fix (22 Dec 2026): "Missing media" ki jhoothi chetavni
- App ke apne sound effect (private `sounds` folder) wale project kholne par Phase 9 ka dialog unhe "nahi mila" batata tha, jabki file thi. Wajah: us folder ki listing server nahi deta. `timeline/MissingMedia.kt` ab `engine.sounds()` wali files ko chhodta hai.
- Test: `app/shared/src/jvmTest/.../desk/MissingMediaTest.kt`. App dobara chalane par lagu hoga.

### Desktop app chalana (22 Dec 2026)
- `./gradlew :app:desktopApp:run` kaafi hai. Tools ka folder `local.properties` ki `videomaker.tools` se aata hai; `VIDEOMAKER_TOOLS` env diya ho to wahi chalta hai.

### Phone UI की योजना (22 Dec 2026)
- Design की 163 images के 10 phase (M1–M10): `docs/mobile-ui-phases.md`। अभी code नहीं बदला।

### Phone Phase M1 (22 Dec 2026)
- Phone ki pehli screen design (M7, M9) jaisi: upar ki goliyan, ⋮ me Home, khali screen, chalane wali patti, neeche 8 tool. Desktop nahi badla. Phone par jaanch baaki. Vivaran: `docs/mobile-ui-phases.md`।

### Phone Phase M2 (22 Dec 2026)
- Timeline design M98/M99 jaisi: paanch pattiyan, sthir baayan khana, rang, lehar, "+ Add", peela chaukhata. Test `jvmTest/.../phone/PhoneTimelineTest.kt`।
- **Sabak:** `AnimatedContent` (PopupHost) ke andar `BoxWithConstraints` mat lagao: "LayoutNode not found in RectList" crash. M1 wale install me ye tha, ab theek.

### Phone Phase M3 (22 Dec 2026)
- Clip के tool design जैसे: Filters, Effects, Adjust, Opacity, Transitions, Mask, Crop, Rotate, Remove BG। साझा ढाँचा `ui/mobile/ToolSheet.kt`। Desktop का रूप नहीं बदला। Phone पर install हुआ (21:32), user की जाँच बाक़ी; विवरण `docs/mobile-ui-phases.md`।
- जाँच: पूरी जाँच 369 tests, 0 fail, 1 skip; Android debug APK बन गया।
- **सबक:** `scripts/check.sh` से `--parallel` हटाया। सब module साथ चलने पर desktop के 9 screen test (PartInspectorTest) बोझ में दो बार fail हुए; अकेले और बिना `--parallel` के पास।

### Phone Phase M4 (22 Dec 2026)
- Volume, Audio cleanup, Voice effects, Extract audio, Speed (Normal / Curve), Reverse, Replace, Rearrange — phone पर design जैसी sheet (`ui/mobile/SoundSheets.kt`, `TimeSheets.kt`)। Desktop का रूप नहीं बदला। विवरण और "Coming soon" की सूची: `docs/mobile-ui-phases.md`।
- Phone export अब तेज़ / धीमी clip की आवाज़ का सुर नहीं बदलता (`SpeedParameters(…, true)`)।
- जाँच: पूरी जाँच 377 tests, 0 fail, 1 skip; Android debug APK बन गया। Phone पर install और user की जाँच बाक़ी।

### Phone Phase M5 (22 Dec 2026)
- "Add Text" (सात tab) और "Titles" sheet, preview पर text का डिब्बा (खींचो / आकार / घुमाओ) — `ui/mobile/TextSheets.kt`। Desktop का रूप नहीं बदला। "Coming soon" और फ़र्क़ की सूची: `docs/mobile-ui-phases.md`।
- जाँच: 382 tests, 0 fail, 1 skip; Android debug APK बन गया। Phone पर install (M4 और M5 साथ) और user की जाँच बाक़ी।
- **ध्यान:** एक पूरी जाँच में desktop के 2 test (CardLibraryTest, LongTest) "LayoutNode not found in RectList" से गिरे; अकेले 3 बार और अगली पूरी जाँच में पास। यह Compose की वही गड़बड़ है जो M2 में `AnimatedContent` के साथ दिखी थी। फिर दिखे तो desktop पर इसकी जड़ खोजनी होगी।

- 22 Dec 22:08: M4 + M5 वाला debug app phone पर install हुआ, app खुला, crash log ख़ाली। User की जाँच बाक़ी।

## 22 Dec: phone पर editor खुलते ही crash (VerifyError) — ठीक हुआ
- **क्या हुआ:** M4+M5 वाले debug app में editor खोलते ही `java.lang.VerifyError ... EditorCoreKt ... [0x210] register v5 has type Double`।
- **वजह:** `EditorCore` बहुत बड़ा है (31 parameters, 262 registers)। Android के compiler (D8) ने parameters की तुलना वाले हिस्से में गलत code बनाया। Desktop/JVM पर सब ठीक चलता है, इसलिए computer के tests से पकड़ में नहीं आया।
- **Fix:** सारे parameters एक `EditorArgs` class में (`ui/editor/EditorCore.kt`, `ui/TimelineEditor.kt`)। **इन्हें वापस अलग parameters न बनाएँ।**
- **आगे के लिए:** `scripts/verify_apk.sh` (नया) फ़ोन के ART verifier से APK जाँचता है, install नहीं करता। `scripts/check.sh` के आख़िर में फ़ोन जुड़ा हो तो अपने-आप चलता है। पुरानी APK पर FAIL और नई पर theek — दोनों देखकर पक्का किया।
- **जाँच:** 382 tests, 0 fail, 1 skip; verifier ठीक। पहली बार desktop का `InspectorTest.small` "LayoutNode not found in RectList" से गिरा था (M5 में भी दिखा था, वजह अभी नहीं खोजी); दोबारा पास।
- **Install:** 22 Dec 22:27 को ठीक वाला debug app फ़ोन पर install होकर शुरू हुआ (crash log खाली); editor खोलकर user की जाँच बाक़ी।
- **बाकी:** `EditorCore` अब भी बहुत बड़ा है; आगे टुकड़ों में बाँटना अच्छा रहेगा।

## 22 Dec: Phase M6 (Sound और Voiceover) बना
- ब्योरा: `docs/mobile-ui-phases.md` का "Phase M6"। नया code `ui/mobile/AudioSheets.kt`; `EditorCore` में सिर्फ़ एक नया state (`SoundDesk`) रखा, क्योंकि वह function पहले ही बहुत बड़ा है।
- Sound effects `server/src/main/resources/sounds` से `assets/sounds` में गए; `scripts/make_sounds.py` अब वहीं लिखता है। Android में `LocalEngine.sounds()` जुड़ा।
- जाँच: 390 tests, 0 fail, 1 skip; phone verifier पर APK ठीक। **22 Dec रात को debug app phone पर install हुआ;** phone पर mic, sound सुनना, effects और export की जाँच बाक़ी।
- ध्यान दें: `LayoutNode ... not found in RectList` (Compose की गड़बड़) अब भी कभी-कभी tests गिराती है; हिंदी/Hinglish screenshot test में 5 में से 2 बार आई। Phone पर यह असली crash बन सकती है या नहीं, अभी पता नहीं।

## 22 Dec: Phase M7 (Overlay और Sticker) बना
- ब्योरा: `docs/mobile-ui-phases.md` का "Phase M7"। नया code `ui/mobile/LayerSheets.kt`; desktop का रूप नहीं बदला।
- जाँच: 397 tests, 0 fail, 1 skip; phone verifier पर APK ठीक। **22 Dec 23:03 को debug app phone पर install हुआ** (app खुला, crash log खाली); editor के अंदर user की जाँच बाक़ी।

## 22 Dec: M8 से पहले के bug और popup का एक रूप
- **पहले clip के अंत पर play रुकना:** clip 1 में crop था, clip 2 में नहीं; `PreviewPane.kt` के `Framed` का ढाँचा बदलता था, इसलिए Android का player बीच में नया बनता और उसकी clip-सूची ख़ाली रहती। अब ढाँचा हमेशा एक सा है, और `NativePlayer.android.kt` ख़ाली सूची हो तो चलते समय भी भर लेता है। **`Framed` में crop के हिसाब से अलग-अलग ढाँचा वापस न बनाएँ।**
- **Notification पट्टी से screen हिलना:** editor की पूरी screen अब status bar की जगह नहीं गिनती (`TimelineScreen.kt`), सिर्फ़ navigation bar और keyboard।
- **Project delete:** desktop पर `ProjectCaches.kt` उस project के `thumbs`, cut out mask और `.frames` हटाता है (user के video नहीं; साझे folder के mask नहीं)। Thumb के नाम में अब file की पहचान आगे है; पुराने बिना पहचान वाले thumbs पहली delete पर हट जाते हैं (दोबारा बन जाते हैं)। Android पर project के folder के साथ `timeline-preview` की files भी हटती हैं (`PreviewProxies.forget`)।
- **Crop का zoom 1.3x पर अटका दिखना:** slider 3x तक जाता था पर रुका हुआ video दोबारा नहीं बनता था। `OverlayVideo.android.kt`: `setTransform` के बाद **`invalidate()` ज़रूरी है**। कोना बाहर खींचने पर अब डब्बा नहीं उछलता, पीछे का video छोटा होता है (`CropRect.drag(slide = true)`, सिर्फ़ phone)।
- **Preview की चुटकी 1x पर चिपकना:** हर छोटा कदम वापस 1.0 हो जाता था; अब असली zoom अलग याद रहता है (`looseZoom`, `EditorCore.kt`)।
- **Cutout:** "AI Cutout" का नाम "Cutout" हुआ। "26 MB download" वाली बात अब सिर्फ़ तब दिखती है जब सचमुच download बाक़ी हो (`cutoutDownload()`); file पहले भी एक ही बार download होती थी।
- **Popup / sheet:** हर जगह बाएँ एक जैसा गोल ✕ (`ui/CloseCircle.kt`), Cancel button हटे। **नया popup बनाएँ तो यही लगाएँ, Cancel न रखें।** Desktop के voiceover popup में ✕ चलती recording फेंक देता है (पहले Cancel का काम); रखने के लिए ✓ Done या Stop। "Preparing videos" loader में ✕ नहीं है, क्योंकि उसे रोका नहीं जा सकता।
- Tests: `ProjectCachesTest`, `CropDragTest`, `PhonePopupTest`, `PopupCloseTest`।

## 23 Dec: Phase M8, M9, M10 (Captions, Background + Ratio, Pro) बने
- ब्योरा, "Coming soon" और साझे हिस्सों की सूची: `docs/mobile-ui-phases.md`।
- **दोहरे functions हटे:** sheets के हिस्से `ui/mobile/SheetParts.kt` और `SheetDesk.kt` में, नाम / समय `ui/Names.kt` में, file size `sizeText()` में। पुराने `KeySheet.kt` और `CanvasSheet.kt` हटे (जगह नई sheets ने ली)।
- **Ratio 4:3 और 21:9:** desktop के Aspect ratio menu में भी आ गए। `Tools/makereel.py` की ratio सूची में भी जोड़े; **cloud वाली Tools copy (`cloud-data/tools-arm64/makereel.py`) अभी नहीं बदली, publish करना बाक़ी।**
- Caption style की id में animation जुड़ सकती है (`yellow+word`); तुलना हमेशा `Captions.base(id)` से करें।
- **`LayoutNode not found in RectList` की वजह मिली:** test का अपना thread और AWT का UI thread एक साथ layout छू रहे थे। App में दोनों एक ही thread हैं, इसलिए यह test की गड़बड़ी थी। अब सारे screen tests `timeline/src/testKit/.../TestScene.kt` के `onUi { }` में चलते हैं (`:app:shared` के tests भी यही लेते हैं)। नया screen test भी इसी से बनाएँ।
- जाँच: 421 tests, 0 fail, 1 skip; phone verifier पर APK ठीक। M8 से पहले के bug और M8–M10, दोनों **23 Dec 00:23 को phone पर install हुए** (app खुला); user की जाँच बाक़ी।

## 23 Dec: Freeze, Copy/Paste, Blend, caption animation, एक जैसा dropper, testing guide
- **Freeze frame:** `model/Freeze.kt`; तस्वीर `TimelineHost.still()` से (desktop: server का `POST /still`, Android: `LocalEngine.still`)। 3 सेकंड, एक Undo।
- **Copy / Paste** phone पर भी: `ui/editor/EditClipboard.kt` (desktop वाला ही), बटन `ClipboardTools`।
- **Blend:** `model/Blend.kt`, `Overlay.blend`, reel.json में `blend`। Preview `FrameImage.kt` / `OverlayVideo.*`; export: desktop `Tools/makereel.py` (`BLENDS`, lut2), Android `BlendEffect.kt`। Desktop export के छह तरीक़ों के रंग नापकर मिलाए, सही निकले। **Android पर video वाले overlay का blend सिर्फ़ असली phone पर दिखेगा, जाँच बाक़ी।**
- **Caption animation:** `model/CaptionAnim.kt`; style की id जैसे `yellow+word+in.pop+out.fade+loop.pulse`। Export को वही चाल table के रूप में जाती है, इसलिए नई चाल सिर्फ़ `CaptionAnim.kt` में जोड़ें।
- **Voiceover** अब music नहीं हटाता; **Chroma + Mask** साथ चलते हैं।
- **Dropper:** तीन अलग रूप हटाकर एक `ui/Dropper.kt` (`Dropper`, `dropperMark`, `dropperIcon`)। User ने कहा: कोने में icon नहीं, रंग का code नहीं, अंदर पारदर्शी; घेरा, लकीरें और बिंदु चुने हुए रंग के।
- **Testing guide:** `docs/testing/index.html` (124 point: mobile 69, desktop 55; English / हिंदी / Hinglish)। **🗺️ Screen का नक्शा** (पहला tab): mobile की 52 और desktop की 41 screen, हर icon/हिस्से पर नंबर, नाम, काम और तरीका, wireframe वाला रूप, और उसी के test point का link; स्रोत `source/map-mobile.txt` और `source/map-desktop.txt` (UI बदले तो डिब्बे की जगह यहीं बदलें)। `index.html` हाथ से न बदलें: `docs/testing/source/` बदलें और `python3 docs/testing/build.py` चलाएँ। नया feature बने तो उसका point यहाँ जोड़ें; UI बदले तो `scripts/check.sh` के बाद build फिर चलाएँ, तस्वीरें ताज़ा हो जाती हैं (cutout के अंक `at=` में हैं, जगह बदले तो देखें)। नया हिंदी शब्द आए तो build बताता है, उसे `source/hinglish.txt` में जोड़ें।
- **बाक़ी:** `makereel.py` और `textanim/rendercaptions.js` cloud पर publish नहीं हुए (बिना उसके दूसरे computers पर Blend और caption animation export में नहीं आएँगे)।
- जाँच: 440 tests, 0 fail, 1 skip; phone verifier पर APK ठीक। 23 Dec को phone पर install हुआ; user की जाँच बाक़ी।

## 23 Dec: "Coming soon" का पहला बड़ा हिस्सा पूरा
User: "ab baki coming soon wala work complete kro"। क्या बना और क्या बचा: `docs/desktop-ui-phases.md` और `docs/mobile-ui-phases.md` का आख़िरी भाग।
- **`TextLook`** में नई कुंजियाँ: `x=…:kind` (डिब्बे का आकार), `k` = मुड़ाव, `h=1` = glitch। गणित एक जगह (`TextRich.bend`, `PlateShape`), तीन चित्रकार: `ui/TextPaint.kt`, `Tools/textanim/rich.js`, Android `CardRenderer`। कुछ बदलो तो **तीनों** में।
- **Caption का अपना रूप** style की string में ही: `yellow+word+my.s=1.2,c=#FF0000` (`CaptionOwn`)। नया style चुनते ही हटता है। `size` और `shadow` के लिए तीनों चित्रकार बदले: `CaptionLayer`, `rendercaptions.js`, `CaptionPainter`।
- **Fade की चाल:** `Voice.fade` 0/1/2 = ffmpeg `tri/hsin/qsin`; app में `Loudness.bend` वही सूत्र।
- **Solo** बाक़ी track mute करता है; दोबारा दबाने पर **सब** unmute होते हैं (जो पहले से mute था वह भी)।
- मिलाने का तरीक़ा: `PhoneTextTest.newLooks` से `build/shots/card-looks.txt` बनती है, उसी से `rendercard.js` चलाकर तस्वीरें मिलाईं।
- **ध्यान:** `Tools/` (makereel.py, rich.js, rendercaptions.js) की नई copy cloud पर अभी नहीं भेजी; जिनके पास पुराने Tools हैं उनके desktop export में नया रूप नहीं दिखेगा।

## आवाज़ वाला group + phone की गलतियाँ (2026-12-23)

- **आवाज़ (desktop + phone):** वॉल्यूम के बिंदु, Left / right balance, Limiter, Level meters, Keep pitch बंद, Echo reduction। `model/SoundTune.kt` (`sound` field: clip, overlay, voice), `ui/SoundParts.kt`, `desktop/inspector/TuneRows.kt`, `mobile/TunePane.kt`; Android `preview/GainProcessor.kt` (player और export दोनों), `LocalEngine.pcm`; server `PreviewAudio.kt`, core `AudioChain.kt`, `Tools/makereel.py`।
- **Preview पर उँगली:** `ui/editor/StageTouch.kt` (`KeyHold`, `StageGuide`, `Snap`) + `KeyDrag` (पूरा preview सुनता है; 6° के बाद ही घुमाव)। Overlay का घुमाव `OverlayLayer.kt` में।
- **Mask घुमाना:** `MaskGuide` में ↻ button + दो उँगली (पूरे preview से), phone की दोनों sheet में `MaskTurn` slider और ↻ 90°। Preview और export पहले से `Mask.turn` मानते हैं।
- **Transition cut के बीच:** आधा पिछली clip के आख़िर में, आधा अगली के शुरू में; कुल लंबाई वही। `Transitions.seconds(clips, i)` / `window`, `PreviewPane.kt`, Android `JoinEffect.kt` + `transitionOverlay`, `makereel.py` का `join` / `edge`। पुराने project में भी यही चाल।
- **Keyboard की सफ़ेद पट्टी:** manifest में `adjustResize`।
- **जाँच:** makereel से असली video (2s wipe: cut के दोनों तरफ़ 1-1s, कुल 8.0s); `PhoneProTest` (pinch, घुमाव, keyframe), `PartInspectorTest.acrossTheCut`, `TransitionsTest`, `SoundTuneTest`।
- **बाक़ी:** फ़ोन पर install और असली जाँच (export में transition और आवाज़, keyboard); Tools को cloud पर डालना (पहले पूछना); overlay पर pinch अभी तस्वीर वाले डिब्बे के अंदर ही।

## Desktop, phone और tablet की पूरी जाँच + report (2026-12-23)

- **Report:** `docs/test-report/index.html` (नतीजे, ठीक हुई गड़बड़ियाँ, UI और रफ़्तार के सुझाव, जो नहीं जाँचा)। Upload के लिए developer account के steps: `docs/social-upload/index.html`।
- **Tablet = desktop UI:** `ui/components/Device.kt` (`deskUi`, `isPhone`)। खड़ी screen पर दो पट्टियाँ आती थीं: `TimelineEditor.kt` का `headerFits` अब 600 dp से (नीचे के `desktop` वाली ही शर्त; दोनों साथ बदलें)।
- **Project का नाम:** tablet / phone में folder का नाम id होता है; `TimelineScreen.nameOf()` असली नाम देता है।
- **Back (Android):** `PanelBackHandler` menu (`MenuPopup.kt`), Pro tools / Background / Captions panel और चुने हिस्से (`DesktopEditor.kt`), फिर clip का चुनाव (`EditorCore.kt`)। नया panel जोड़ें तो यहाँ भी जोड़ें।
- **ख़ाली project:** `timeline/BlankProject.kt` (`startBlank`), ताकि "＋ New project" → Video editor बिना Text to Reel के खुले।
- **`TimelineModel.addOverlay`** शुरू का समय अब playhead से आगे round नहीं करता।
- **Emulator:** AVD `jugnu_phone`, `jugnu_tablet` (`ANDROID_AVD_HOME=/Volumes/MyExternalDrive/qa-android/avd`); test का सामान और desktop test project `/Volumes/MyExternalDrive/qa-android` में।
- **जाँच:** 482 tests, 0 fail, 1 skip; APK verifier ठीक। Desktop, phone और tablet emulator पर export की file ffprobe से देखी।
- **बाक़ी:** असली phone पर install (पूछना है), Tools को cloud पर भेजना (पूछना है), असली account से upload, और report के UI सुझाव।

## UI के पाँच बदलाव + पाँच बचे हुए feature (2026-12-23)
User: UI के पाँच बदलाव, phone की timeline का code बाँटना, "Coming soon" के पाँच हिस्से, ffmpeg 8.1.4 और LAME का download।

- **एक नाम:** "Video editor"। **बाईं पट्टी:** 4 चीज़ें। **बिना login / download editing:** `session.need { }` और `needTools` / `toolsGate` सिर्फ़ उसी काम पर पूछते हैं जिसे ज़रूरत है।
- **रूप:** `Brand.kt` (app) और `Mo` (phone editor) ही रंग के मालिक हैं। चुनी चीज़ हमेशा पीली।
- **Phone की पट्टी:** `ui/mobile/PhoneToolbars.kt` में पाँच समूह (`ToolGroup`)। Test में `Desk.tool(group, name)`।
- **Phone timeline:** `ui/mobile/track/*`। Android 10,000 dex units से बड़े method को तेज़ नहीं बनाता, इसलिए छोटे हिस्से।
- **ffmpeg (Android):** `scripts/build-ffmpeg-android.sh` → `jniLibs/arm64-v8a/libffmpeg.so` (8.1.4, LAME; Stabilize = `deshake`, slow motion = `minterpolate`)। Stabilize, Smooth slow motion, MP3 इसी से (`RemakeChain.kt`)। LAME का license app की सूची में।
- **Phone का video encoder:** ffmpeg हमेशा `engine/PhoneFfmpeg.kt` से चलाओ (`ffmpegRun`, `ffmpegTo`, `PhoneEncoder.make`)। कुछ encoder "सफल" कहकर 262 byte की खाली file देते हैं (emulator पर मिला: Stabilize, Reverse, GIF तीनों); तब `-ndk_async 1` से दोबारा, और फिर भी तस्वीर न हो तो गलती।
- **Status bar:** app हमेशा गहरा है: `Theme.JugnuClip` + `SystemBarStyle.dark`।
- **Body effects:** `Effects.BODY`; preview `preview/BodyShader.kt`, Android export `DetailShader.kt` का `MatteEffect`, desktop export `makereel.py` का `body_graph()`। इन्हें व्यक्ति का mask चाहिए (Cutout वाला ही, 8 fps): `ProJobs.masks()`।
- **Follow the face:** `model/Follow.kt`, `Clip.follow`; mask से सिर का रास्ता। हाथ से pan करने पर हट जाता है।
- **Filler शब्द:** `model/Fillers.kt`। Captions में लिखे "um / उम्म" जैसे शब्द ही मिलते हैं; captions ने शब्द छोड़ दिया तो नहीं मिलेगा।
- **हल्की copies (desktop):** `server/projects/LightCopies.kt`, 540p, 8 GB तक, सिर्फ़ preview के लिए; setting `lightCopies` (शुरू में बंद)। Project हटाने पर उसकी copies भी हटती हैं।
- **Cloud projects:** cloud `projects/ProjectVault.kt` (4 MB के टुकड़े, sha256, हर user 1 GB `CLOUD_PROJECT_BYTES`), app `cloud/CloudProjects.kt` + `ui/screens/CloudProjectsDialog.kt`। Video भी जाते हैं; टूटा upload वहीं से चलता है; दूसरे device का बदलाव बिना पूछे नहीं मिटता। असली cloud पर **deploy नहीं हुआ**।
- **Sheet अपने-आप बंद होती थी (ठीक):** app हर recomposition पर `EditorLabels` नया बनाता था और `EditorCore` के `remember(host, s)` उसी से बँधे थे। नतीजा: phone पर Extract audio, Audio cleanup, Voice effects की sheet खुलते ही मिट जाती थी और चलता काम का % भी। अब `remember(host)` + `labelsNow`, app में `remember(s) { editorLabels(s) }`, और test का `Desk` भी हर बदलाव पर नए labels देता है। **`remember` को कभी labels से मत बाँधो।**
- **Phone की Speed sheet में Smooth slow motion:** `smoothPace()`; पूरी sheet का एक ही Undo; pitch या रफ़्तार बदलने पर smooth बना रहता है (`paced`)। "पहले धीमा करो" वाली रोक अब `Remaker.toggle` में (desktop भी वही)।
- **Android पर app अब सीधे "System check" पर नहीं जाता:** कम RAM वाले tablet / phone पर खुलते ही वह screen आती थी। अब यह छलाँग सिर्फ़ computer पर है; जाँच Settings में है।
- **आख़िरी जाँच:** `scripts/check.sh` = 569 tests, 0 fail, 8 skip (7 को असली Postgres चाहिए, 1 को Keychain); Android build साफ़; site का bundle (`cloud/src/main/resources/web`) नया। Tablet emulator पर Home, editor और Cloud projects देखे।
- **निकाली आवाज़ का नाम:** MP3 / WAV भी "Extracted audio" कहलाती है (`Locks.PULLED`), नाम का एक ही function `voiceName`।
- **Emulator पर देखा (नया install, बिना login):** project बनाना, Stabilize, Smooth slow motion (120 में से 117 frame अलग), Reverse, MP3, Audio cleanup, 720p export जिसमें Follow the face और Outline Glow दोनों दिखे। Emulator की drawing परत दो बार अटकी (`EGL_emulation` / `dequeueBuffer`), app का code नहीं था। असली phone पर अभी नहीं जाँचा।
- **`scripts/check.sh`** अब `:core` और `:cloud` के tests भी चलाता है।

## आख़िरी पाँच "Coming soon" (2026-12-23)
User: Color space / Keep skin tone, Sensitivity, Justify, Preview quality, Home के caption templates व colour preset। (design का असली नाम "Keep original clip tone" है, skin tone नहीं।)

- **Sensitivity:** engine अब beat नहीं, bass level देता है (`TimelineHost.beatLevels`, `Engine.beatLevels`); beat `Beats.find(levels, sensitivity)` editor में निकालता है, `BeatCache.tune` से तुरंत बदलते हैं।
- **Justify:** `TextLook.align == 2`; गणित `TextRich.lines / stretch / side`। तीन renderer साथ बदलो: `ui/TextPaint.kt`, `Tools/textanim/rich.js` (`wordSpacing`), `CardRenderer.kt` (शब्द-शब्द)। पुराने Tools में a=2 वाली line खिसकी दिखेगी, इसलिए Tools publish करना ज़रूरी।
- **Preview quality:** `ui/PreviewQuality.kt`; `TimelineHost.previewWidth / previewFrame` → server `/preview-frames?width=`, `/thumb?w=`। 540 से ऊपर हल्की copy नहीं, असली file।
- **Color space:** `adjust["colorSpace"]` (0, .5, 1) → `Filters.grade` में सबसे पहले। makereel.py को कुछ नहीं बदलना पड़ता (उसे तैयार matrix मिलती है)। preset बदलने / हटाने पर बना रहता है।
- **Keep original clip tone:** `Clip.under` / `Overlay.under` (reel.json में `under`) = preset से पहले की setting; सारा हिसाब `PresetMark.put / keep / strip`। पहले से चालू, यानी preset अब पुरानी setting मिटाता नहीं, उस पर जुड़ता है।
- **Home templates:** `ui/screens/HomeTemplates.kt` (desktop + phone), `quickEdit(engine, open, shape)`, `ui/StartPanel.kt`। Caption style अब बिना lines के भी reel.json में रहता है।

- **जाँच:** `scripts/check.sh` = 579 tests, 0 fail, 8 skip। Template card का click (`HubTest.template`) और खुलने वाला panel (`StartPanelTest`) भी test में। phone Home के card का screenshot नहीं देखा; असली app / phone पर जाँच बाक़ी।

## 1800 templates (2026-12-23)
User: "1k–2k templates बनाओ ताकि market में बना जाए"।

- **क्या है:** 45 मौक़े × 40 design (8 लिखावट के ढाँचे × 5 रंग-मिज़ाज) = 1800। हाथ से बने 1800 अलग design नहीं हैं; फ़र्क़ मौक़े के शब्द, ढाँचे और रंग का है।
- **कहाँ:** `app/shared/.../templates/` (`Occasions.kt` शब्द तीनों भाषाओं में, `Templates.kt` ढाँचे + `apply`, `TemplateGallery.kt` screen)। Card का चित्र `timeline/.../ui/TemplateArt.kt`, उसी text renderer से जो preview में चलता है। Home → Templates → "All templates"।
- **नया मौक़ा जोड़ना:** `Occasions.kt` में एक line = 40 नए templates। Sticker के अंदर लिखा अंग्रेज़ी शब्द देखकर चुनो (जैसे `confetti` पर "CONGRATS", `morning` पर "GOOD MORNING")।
- **अभी नहीं:** template के साथ गाना / आवाज़, photo वाले असली preview (card पर सिर्फ़ रंग), cloud से नए templates।
- **Export का पुराना bug ठीक:** `Tools/makereel.py` (`/Volumes/MyExternalDrive/VideoEditor/Tools`) में animated sticker वाली clip पर desktop export रुक जाता था (`at` नाम progress callback और frame expression दोनों का था)। अब frame वाला `frame` है। cloud पर Tools भेजना बाक़ी।
- **जाँच:** `scripts/check.sh` = 585 tests, 0 fail। 8 ढाँचों की नमूना reel desktop export से बनाकर frame देखे (`TemplateGalleryTest.sampleReel` → `build/shots/tpl-reel.json`)। Android export और असली phone पर template नहीं जाँचा।
- **ज़रूरी (23 दिसंबर को पता चला):** cloud पर publish हुई `Tools` पुरानी है (version `0cf8fb62ca15`, 16 दिसंबर; `VideoEditerDesktop/VideoMaker-Tools`)। उससे export करने पर template की लिखावट काली आती है, design और sticker गायब। `./gradlew :app:desktopApp:run` सही है क्योंकि `local.properties` का `videomaker.tools` नई Tools देता है। **बाक़ी users के लिए Tools दोबारा publish करना है** (user की इजाज़त से)।
- **खुला bug:** `makereel.py` में दो बिल्कुल एक जैसी scene (जैसे duplicate clip) एक ही temp file पर साथ लिखती हैं; export `FileNotFoundError ... .tmp.mp4` से रुक सकता है।

## V11 बिंदु 7 और 5 (2026-12-26, mobile)

- **बिंदु 7:** `enter(time, start, length)` (`model/Motion.kt`) तय करता है कि sheet खुलने पर playhead कहाँ जाए; ठीक अंत पर 0.02 s पीछे, शुरुआत पर नहीं। नई sheet में यही लगाओ, अपनी शर्त मत लिखो।
- **बिंदु 5:** phone पर चुनने से playhead नहीं हिलता। **इसलिए यह मत मानो कि चुनी clip playhead के नीचे है** (Freeze और Split इसी से दूसरी clip पर चल जाते)। Preview पर pinch भी तभी जब चुनी clip दिख रही हो।
- **Trim handle:** `PullEdge` (`track/TrackParts.kt`): दिखता उतना ही, पकड़ 14 dp ज़्यादा, छूते ही सफ़ेद, 4 dp खींचने पर ही trim। Main, overlay, आवाज़ तीनों पर।
- **जाँच:** 595 tests, 0 fail, 8 skip; Android build और phone का verifier ठीक। Test: `PhoneKeyEndTest`, `PhoneSelectTest`। 26 दिसंबर को CPH2467 पर install किया; user की जाँच बाक़ी।
- **दिखी हुई कमी:** clip का दायाँ handle screen के दाएँ किनारे पर हो तो "Add" बटन उसे ढक लेता है।

## V11 बिंदु 11 (2026-12-26, mobile)

- नीचे की पट्टी का खुला समूह (`ToolShelf`) अब हर चुनी चीज़ का अपना है: `remember(overlay, selected, voicePick)`। दूसरी clip / overlay / आवाज़ चुनते ही मुख्य tools। उसी clip पर काम करते हुए समूह खुला रहता है।
- **जाँच:** 598 tests, 0 fail, 8 skip; Android build और verifier ठीक। Test: `PhoneShelfTest`। Phone पर install नहीं किया।

## V11 बिंदु 9, 10, 12, 13, 14 (2026-12-26, mobile)

- **9 Split:** सिर्फ़ player bar का ✂ (`splitNow`), चुनी चीज़ पर; वह playhead के नीचे न हो तो बंद।
- **10 खिसकाना:** `Modifier.holdMove` (`track/TrackParts.kt`): चुनी हो या न हो, दबाकर रखो → vibration + सफ़ेद किनारा → खींचो। बिना रुके खींचो तो timeline सरकती है। **उँगली के साथ चलती चीज़ पर `positionChange()` मत जोड़ो**: Compose वे move भेजता ही नहीं, पट्टी आधी चलती है। दूरी `Finger` (परदे के हिसाब से) से नापो।
- **12 बाहर ले जाना:** सीमा `Framing.reach()` असली नाप और घुमाव से देता है (overlay, keyframe, main clip)। Model सिर्फ़ ±4 पर रोकता है। Transform में X / Y slider।
- **13 Mini timeline:** `ui/mobile/MiniTrack.kt`, 56 dp, `PhoneLayout` में एक ही जगह; किस चीज़ की पट्टी यह `workingOn()` बताता है। जगह preview से ली है, popup के control वहीं हैं। Opacity popup खुला रखकर कई ◆ बदल सकते हैं।
- **14 Loop:** `LoopPlay` + `loopPart()`; popup में ▶ = चुना हिस्सा, Transitions में cut से 0.5 s पहले-बाद। `onSeek` / `onPlay` loop को अपने आप रोकते हैं।
- **जाँच:** 622 tests, 0 fail, 8 skip; Android build ठीक। **Phone का verifier नहीं चला** (USB जुड़ा नहीं था): install से पहले `scripts/verify_apk.sh` चलाओ। नए test: `PhoneShelfTest`, `PhoneSplitTest`, `PhoneHoldTest`, `PhoneOffScreenTest`, `PhoneMiniTest`।

## V11 बिंदु 3, 8, 1, 6, 4, 2 (2026-12-26, mobile)

- **3 अपने आप effect:** `Clip.motion` अब `"none"` से शुरू (`model/Timeline.kt`)। `Scene` (reel.json) का default वही `"out"` है, इसलिए पुराने project नहीं बदलते।
- **8 Video scopes:** Pro समूह में; "More tools" की आम सूची में तभी दिखता है जब Pro से खोला हो।
- **1 Layer का क्रम:** नया overlay / sticker उस समय की सबसे ऊपर वाली पट्टी के भी ऊपर (`addOverlay`)। Preview (`OverlayLayer.kt`) हर चीज़ पट्टी के क्रम में बनाता है; पहले native video हमेशा तस्वीरों के नीचे थे। **Test सिर्फ़ बिना native player के चलते हैं: phone पर video + image का क्रम देखना ज़रूरी।**
- **6 काली पट्टी:** opacity और renderEffect की परत अपने नाप पर कटती है, इसलिए `Framed` में वे बाहर वाली, न हिलने वाली परत पर हैं। Android export में camera, zoom और keyframe एक ही matrix (`Moved`), क्योंकि Media3 हर matrix के बाद काटता है। `makereel.py` में `moved_fit`। Background (रंग, blur, तस्वीर) अपनी जगह रुका रहता है और clip उसके ऊपर चलती है, दोनों export में। Desktop पर पूरे `final.mp4` के हर frame में जाँचा; Android का असली export नहीं जाँचा। Opacity घटाने पर export में background भी गहरा होता है (preview में नहीं)।
- **4 Filmstrip:** नाप 0 तक (`Mask.alphas`), feather नाप के साथ घटता है; phone पर Size / Width slider (`ui/mobile/MaskAmounts.kt`)।
- **2 Corner radius:** `Mask.round` 0–1, `CORNERS` वाले आकारों पर; string में आठवाँ मान, सिर्फ़ बदला हो तो। Desktop के Mask panel में slider नहीं जोड़ा।
- **`makereel.py` बदला** (पुरानी प्रति scratchpad `makereel.before-v11.py`): cloud पर Tools दोबारा publish करना बाक़ी।
- **14 का सुधार:** loop शुरू पर लौटते पल ▶ दबाने पर रुकता नहीं था; अब `playPart()` में `loop.on && !playing` = रोको। Test: `PhoneMiniTest.clipLoopStopsAtTheSeam`।
- **duplicate clip वाला पुराना खुला bug:** दो बिल्कुल एक जैसी scene वाला desktop export अब बनता है (26 दिसंबर को चलाकर देखा)।

## खुली पट्टी, योजना 4A.1 (2026-12-26, mobile)

- Edit / Look / Sound / Motion / Pro के समूह हटे। `PhoneToolbars.kt`: `ClipToolbar`, `OverlayToolbar`, `VoiceToolbar` = एक खिसकने वाली पट्टी, सबसे ज़्यादा काम वाले पहले, Pro वाले "Pro" के निशान के बाद। एक नज़र में 5.5 tool (`SHOWN`): आधा कटा tool बताता है कि आगे और हैं।
- पट्टी का scroll हर चुनी चीज़ का अपना (`bar` in `EditorCore`): दूसरी चीज़ चुनते ही शुरू से, popup से लौटकर वहीं। `ToolShelf` / `ToolGroup` नहीं रहे (V11 बिंदु 11 का काम अब इसी से)।
- नया tool जोड़ना: सीधे इन तीन function में, अपनी जगह पर। Test में `tool("Mask")`; popup खुला हो तब भी पट्टी पीछे बनी रहती है, इसलिए `shows()` उसके नाम भी देखता है।
- Testing guide (`docs/testing`) अभी पुरानी पट्टी दिखाता है: योजना 4A.5।
- **Loop (बिंदु 14) का दूसरा सुधार:** frame देर से आए तो अगली clip पल भर दिखती थी। अब `EditorArgs.onFence` घड़ी को loop के अंत पर रोकता है। Test: `PhoneMiniTest.slowFramesStayInside`।

## Demo video के options जोड़ना, योजना 4A.3 (26 दिसंबर 2026 से)

- **सूची:** [docs/demo-options-list.md](docs/demo-options-list.md) (29 video, हर आधे सेकंड का frame पढ़कर); किस सेकंड पर क्या: `docs/demo-options-raw.txt`। User: app में option / style / effect / animation आए; सेकंड सिर्फ़ template के लिए।
- **User (26 दिसंबर):** सूची के क्रम में एक-एक करके जोड़ते जाओ।
- **1. Graphs (बना):** `Ease.MORE` = Circular, Rebound in / out, Flow 1–4 (`model/Motion.kt`)। Phone के Keyframe popup में नाम की जगह चित्र (`EaseTiles`, `KeySheets.kt`)। Desktop की grid में नई चालें नहीं डालीं, पर project खोलने पर चलती हैं। Export अपने आप: `Keys.track` और `Keys.pose` यही `Ease.at` बुलाते हैं।
- **2. Mask पर ◆ (बना):** `model/MaskKeys.kt`। Keyframe उसी `mask` string में `|` के बाद रहते हैं, इसलिए copy, undo और project में अपने आप साथ चलते हैं; बिना keyframe के string पुरानी जैसी। **`mask` को सीधे `Mask.parse` से मत दिखाओ**: वह सिर्फ़ मूल रूप देता है, इस पल का रूप `MaskKeys.at / now`, बदलाव `MaskKeys.put`। नया आकार और Invert पूरे mask पर लगते हैं, बाक़ी मान इसी पल के ◆ में।
  - Popup में ऊपर की पट्टी का ◆ mask का है (जगह वाला नहीं); दो ◆ के बीच Graphs।
  - Export: Android `ShapeEffect` हर बदले frame पर नई texture; desktop `makereel.py` `maskTrack` से हर frame की mask तस्वीर (`moving_mask`), धीमी clip में ज़्यादा fps। नापा: 1x, 4x, 0.25x, curve, photo, overlay, दो scene वाला overlay।
- **कभी-कभी fail:** `CardLibraryTest.cards` ("nearest cut") एक बार पूरी जाँच में fail हुआ, अकेले 3/3 पास; वजह नहीं मिली।
- **3. Overlay ⇄ Main और Arrange layers (बना):** `model/Layers.kt` (`toOverlay`, `toMain`, `arrange`), बटन `PhoneToolbars.kt`, popup `ArrangeSheet.kt` (`PRO_LAYERS`)। दिखने की जगह `Framing.spot` से मिलाई जाती है, इसलिए बदलने पर तस्वीर अपनी जगह से नहीं हिलती। Main track पर कम से कम एक clip रहती है; overlay पर curves / LUT / body effect नहीं चलते, वे हटते हैं और message आता है। नया `PRO_*` popup जोड़ो तो `EditorCore` में `in 23..30` भी बढ़ाओ, वरना popup ख़ाली खुलता है।
- **सीख:** `takeIf` से पहले वाला हिसाब हमेशा चलता है; `MaskKeys.track` ख़ाली mask पर रुकता था और हर project का save टूटता। Model में नई चीज़ reel.json में जाए तो `:app:shared:jvmTest` भी साथ चलाओ।
- **4. Effects की अपनी पट्टी (बना):** `Timeline.fx: List<Fx>` (`model/FxTrack.kt`), reel.json में `fx`। हर effect का एक पल `FxPass` बनता है और एक ही shader (`FX_CORE`, kind 20 = रंग, 21 = camera) उसे बनाता है: preview (`ui/FxStack.kt`) और Android export (`PixelEffect.track`) दोनों। Desktop: `makereel.py` `fx_pass` (सिर्फ़ अपने समय का टुकड़ा काटकर)। `all` = overlay और titles पर भी; captions पर कभी नहीं।
  - Preview की परतें हमेशा `FxTrack.DEPTH` (6) रहती हैं: गिनती बदली तो native player नया बन जाता है। Android 12 और पुराने पर preview में पट्टी का असर नहीं दिखता, export में लगता है।
  - UI: `track/FxTracks.kt`, `FxSheet.kt` (`FxDesk`), `FxToolbar`; `toolNow()` 31, पट्टी का popup 23। किसी एक overlay पर effect लगाना अभी नहीं (सिर्फ़ Main या All)।
  - **जाँच और install (26 दिसंबर, 22:59):** 662 tests; मुख्य पट्टी में "Effects" जुड़ने से जगह से दबाने वाले 12 पुराने test अटके, उन्हें नाम से दबाने वाला बनाया, फिर पास। Verifier ठीक, CPH2467 पर install।
- **ReelBox:** अलग app, branch `claude/relaxed-thompson-p7wwyk` (main में नहीं मिलाया)। 26 दिसंबर को पहली बार Gradle से बना (14 tests पास) और phone पर install हुआ; असली link पर जाँच बाक़ी।
- **5a. Flash और beat (बना):** `Effects.MORE` / `BEAT` (12), shader kind 22 से `FX_CORE` में। **नया effect जोड़ना:** `Effects.MORE` के अंत में id, `FX_CORE` में शाखा (रंग बदलने वाले `bends` से पहले), `Prop.FX_NAMES` तीनों भाषाओं में, `makereel.py` के `FX` और `fx_filter` में वही सूत्र। हिलने वाले effect `_move` (perspective) से, geq से नहीं: geq 1 सेकंड की video पर 10–20 s लेता था। perspective का `on` 1 से गिनता है।
  - **मिलान:** `FxShaderTest` preview के frame `build/shots/fxcmp/` में लिखता है; `makereel.effect_filter` के frame से औसत फ़र्क़ ~3 (रंग-format का) या कम।
- **User के दो video वाले बग (26 दिसंबर रात):**
  - **Cutout पीछे छूटना:** `rememberMatte` हर नए mask पर पिछला पढ़ना रद्द करता था। अब एक ही पढ़ने वाला, 1.5 s आगे तक (`MatteStore`)। Overlay player में हर frame अपना mask खुद चुनता है (`exact`, `VideoFrameMetadataListener`)।
  - **Border में छोटी तस्वीर:** `KeyTextureView`: नाप बदलने के बाद पहला frame पुराने buffer पर बनता है; अब viewport buffer के नाप से और एक frame दोबारा।
  - **चौकोर खाने:** `KeyScreen` में `behind` = बाक़ी project उसी जगह से (`PictureScreens.kt` `Behind`)।
- **छोटा popup (user, 26 दिसंबर रात):** Mask और Arrange layers `PhoneLayout` के `small` रूप में: popup 212 dp, ऊपर असली timeline खुली (छोटी पट्टी नहीं)। Mask में tab: Shape · Adjust (`MaskRulers`, एक बार में एक मान, `VolumeSheet` वाला `Ruler`) · Graphs (दो ◆ के बीच)। Overlay का Mask भी यही popup (`run.mask`)। ◆ player की पट्टी पर; `LocalMaskMarks` से timeline पर mask के ◆। **और popup को `small` करना:** `EditorCore` में `val small`, और उसके बदलाव `current.present` पर लिखो, `base.present` पर नहीं (वरना खुले popup में हुआ trim मिट जाता है)। बाक़ी जिन्हें बाँटना है: Transform, Keyframe, Opacity, Text।
- **जाँच चलाते समय:** `full.sh` और `check.sh` एक ही copy (`~/.cache/videomaker-check`) इस्तेमाल करते हैं; साथ मत चलाओ।
- **हर popup का नियम (user, 26 दिसंबर रात):** `docs/mobile-fix-plan-v11.md` का "हर popup का एक नियम"। नया popup इसी से बनाओ: timeline खुली, tab नीचे, ruler, पतला ऊपरी हिस्सा। ऊपरी हिस्सा सब जगह `ToolSheet` से आता है; ruler `SheetSlider` (लकीरें) और `Ruler` (खिसकने वाला)।
- **छोटे popup के हिस्से:** ऊँचाई `popupHeight(tool)` (`PhoneLayout.kt`; अब हर popup छोटा है, पुरानी `MiniTrack` पट्टी हटा दी), मान `RulerPick` + `RulerValue`, नीचे की क़तार `PopupTabs`। Popup खुला रहते timeline बदल सकती है, इसलिए मान हमेशा `current.present` पर लिखो (`List.live`, Speed के लिए `PaceBook`), `base.present` पर नहीं। Test में ruler: `Desk.ruler(by)`।
- **तस्वीरों वाला छोटा popup:** `TileRow` (एक खिसकती क़तार), ऊपर `SheetChips`, नीचे `PopupTabs`। Animation अब `toolNow()` = 32 है; `AnimationSheet` सिर्फ़ desktop का। नाम `Prop.ANIM_NAMES`: नई animation जोड़ो तो तीनों भाषा में नाम भी। Test में `Desk.tile(name)`।
- **पूरे परदे वाले tool:** Crop, Rotate, Remove background में timeline की जगह `ClipStrip`। Loop वाला code (`LoopPlay`, `miniSpan`) अब `PopupLoop.kt` में है।
- **Popup और timeline साथ:** timeline का Add / overlay / text / sound दबे तो पहले `finishTool()`। Reverse, Replace, Rearrange, Extract शुरू वाली हालत पर लिखते हैं, इसलिए timeline बदलते ही `freeWork()` उन्हें सहेजकर बंद करता है।
- **Test:** `Desk.near(...)` popup के अंदर छुपी चीज़ तक खुद खिसकता है।
- **पूरी जाँच:** `bash scripts/check_all.sh` (तीन copy एक साथ, Android app भी बनता है)। `check.sh` के साथ मत चलाओ। Mac restart होने पर scratchpad साफ़ हो जाता है, इसलिए काम की script `scripts/` में ही रखो।
- **नया effect:** `Effects.FILM` / `MONO` जैसी सूची में id, `FxShader.kt` के `film()` / `mono()` में सूत्र, `makereel.py` के `film_filter` में वही, नाम तीनों भाषा में। फिर `check.sh FxShaderTest` और `scripts/fx_compare.py`: फ़र्क़ 6 से नीचे रहे। पूरे नाप का `geq` धीमा है: छोटी परत (160 / 640 क़तार), `lut`, `blend` और एक बार बनी `loop` बनावट से काम चलाओ।
- **makereel.py git में नहीं है:** बदलने से पहले `~/.cache/makereel-backup/` में copy रखो।
- **Emulator पर जाँच:** AVD `jugnu_phone` (`ANDROID_AVD_HOME=/Volumes/MyExternalDrive/qa-android/avd`), `-read-only` से खोलो। App बनाकर डालना: `scripts/android_app.sh`। नाम से दबाना और तस्वीर: `scripts/emulator/emu.py`। Project सीधे `run-as` से `files/projects/<id>/reel.json` में रखो और `config/projects.json` में जोड़ो। AI cutout emulator पर गिरता है (M4 का SME)।
- **Editor की पुरानी हालत:** popup का ✕ और ✓ खुलते समय वाली `History` से बनता है; `TimelineScreen` उसे `after(history)` से file की असली हालत देता है। इसे मत हटाओ।
- **Export का रंग-सुधार हटाया (user का फ़ैसला, 27 दिसंबर):** export वैसा ही बने जैसा preview में है। `Contrast` / saturation या makereel का `GRADE` वापस मत जोड़ो।
- **Animation की तीन क़िस्में (27 दिसंबर):** `ClipAnim` (हिलना), `Reveal` (हिस्सों में खुलना; main और overlay), `ShaderAnim` (Unfold / रोशनी; सिर्फ़ main video)। नई जोड़ो तो सूत्र तीन जगह: `Reveal.kt` या `FxShader.kt` का `opening`, और makereel.py। नाम `Prop.ANIM_NAMES` में उसी क्रम में। मिलान: `scripts/fx_compare.py opening`।
- **Custom background remover:** `ObjectCut.kt` (पकड़ना और पीछे चलना), `BrushCut.kt` (screen)। `chroma = "cut:<निशान>"`, mask `.cutout8/<file>@<निशान>/`; mask का रास्ता हमेशा `Cutout.source(path, chroma)` से लो।
- **Android export में परत:** Media3 का `OverlayEffect` मत लगाओ, `BlendEffect(overlay, "")` लगाओ। Media3 वाला Android की bitmap का alpha दो बार घटाता है, इसलिए हर आधी-पारदर्शी चीज़ गहरी बनती थी।
- **App के अंदर का ffmpeg छोटा है:** `split`, `rawvideo`, PNG लिखना इसमें नहीं है (`scripts/build-ffmpeg-android.sh`)। Video से frame चाहिए तो `SequentialDecoder` (पहले phone का chip, अटके तो `soft = true`)।
- **नए transitions:** `Transitions.MORE` (सिर्फ़ phone पर दिखते हैं); सूत्र `Transitions.cuts` / `pose` और makereel.py का `_joins`। मिलान: `scripts/fx_compare.py joins`।
- **Stroke (कटी चीज़ की outline):** `CutStroke.kt`; `chroma` के पीछे `#st:solid,ffffff,35,100` जुड़ता है। इसलिए `chroma == "cut"` से मत जाँचो, `Cutout.on` / `Cutout.base` लो। Mask में alpha = चीज़ या लकीर, सफ़ेदी = सिर्फ़ चीज़ (`strokedMatte`); यही रूप preview, `matteBitmap` और makereel.py के `stroke_masks` में है। मिलान: `scripts/fx_compare.py stroke`।
- **Quick brush (28 दिसंबर):** `ObjectCut.tighten`: मोटा रंगो, चुनाव किनारे पर बैठे। User के दो नियम साथ चलें: रंगे हिस्से से बाहर न फैले, और बाहर निकला रंग हटे। इंसान पर AI Cutout का उसी पल का mask मदद करता है, सिर्फ़ तब जब model phone में हो। पूरी चीज़ एक लकीर से चाहिए तो **Object** (`grow`)।
- **नए filters और Adjust (28 दिसंबर):** `Filters.MORE`, `Adjust.MORE`, `Hsl` सिर्फ़ phone पर दिखते हैं। Filter में अब जोड़ भी है: `grade` के साथ हमेशा `shift` लगाओ (या सीधे `look`)। Brilliance अपने आप कुछ नहीं करता, `Adjust.lit` उसे बाक़ी sliders में बदलता है। Desktop को सब `reel.json` के `look` से मिलता है। मिलान: `scripts/fx_compare.py color`।
- **Text और overlay का क्रम (28 दिसंबर):** `TextRich.onTop`: अपनी जगह वाला text overlay के ऊपर, `under` (`z=1`) हो तो नीचे; कतार वाला पुराना text नीचे। Preview, Android export और makereel.py तीनों में यही नियम।
- **Text चुनना:** `TextDesk.writing` में `tab = TEXT_PICKED` = सिर्फ़ चुना हुआ (popup नहीं), तब नीचे `TextToolbar`। Text पर काम करते समय main clip नहीं चुनी जाती। Popup की जाँच `writing != null` से नहीं, `writing?.popup` से करो।
- **Beats:** `Voice.beats` = `HandBeats` ("off,s0.8,+1.25,-3.4", file के second)। किसी गाने के beat चाहिए तो `BeatCache.of(path, voice)` लो, `of(path)` नहीं।
- **Motion blur:** `MotionBlurGl.kt` preview (`KeyTextureView`) और Android export दोनों चलाता है; chroma और mask से पहले लगता है। Desktop export में `tmix` का मिलता-जुलता रूप।
- **Collage:** `Collage.kt`: पहली चीज़ main clip, बाक़ी overlay। Popup का अंक 34 है (`PRO_COLLAGE = 12`; 31 से 33 दूसरे popup के हैं)।
- **Emulator का video decoder:** अगली clip का decoder पहले से तैयार रखने पर `KeyTextureView` अटकता है, इसलिए `NativePlayer` में सिर्फ़ emulator पर वह बंद है और software decoder चलता है।
- **Popup तीन तरह के (user का फ़ैसला, 28 दिसंबर):** `popupHeight`: चुनी चीज़ बदलने वाले छोटे; चुनने या जोड़ने वाले `OVER` (पूरी timeline के ऊपर); Sound और Sticker `TALL` (पूरी screen)। Preview और ▶ की पट्टी popup से कभी न हिलें। Tracks ऊपर से शुरू होती हैं; दबी हुई चुनी track ही ज़रूरत भर उठती है (`LocalCover`, `lift`)। ✕ और Done की जगह: आख़िर वाला "पक्का नियम"।
- **Test में जगह:** main video की पट्टी के लिए `mainY`, popup का ऊपरी किनारा `popupTop()`; पक्का अंक मत लिखो।
- **Draw tool:** `Drawing.kt` (नियम), `DrawArt.kt` (brush), `DrawSheet.kt` (popup और preview)। Drawing एक आम overlay है; `draw-x.map.png` बताता है कौन सा pixel कब बना, "Draw on" उसी से preview, Android और makereel.py (`draw_video`) में चलता है।
- **Phone के गाने:** `PhoneSongs.kt`; अनुमति `READ_MEDIA_AUDIO`। चुना गाना `input/music` में copy होता है।
- **Text अपनी पट्टी पर (28 दिसंबर):** `Timeline.words` = `TextBlock` की सूची (`Words.kt`)। Phone पर नया text यहीं बनता है; `Clip.texts` सिर्फ़ पुराने project और desktop के लिए है, phone पर दबाते ही `Words.free` उसे यहाँ लाता है। Reel में `words`; दोनों export इसे पूरे video के समय से चलाते हैं।
- **अंत से आगे:** `Ending.fit` पीछे `blank-end.png` वाली clip जोड़ता या हटाता है (सिर्फ़ phone, `EditorCore.edit` में)।
- **ShapeEffect** का shader `MATTE_BACK` है, cutout का `MATTE`: एक में नया uniform जोड़ो तो दूसरे को मत छेड़ो, Media3 छूटे हुए sampler पर export रोक देता है।
- **Export error की असली वजह:** `adb logcat -s JugnuExport` (`Media3ReelRenderer.onError` लिखता है)। App में सिर्फ़ "Video frame processing error" दिखता है।
- **Shader का हर sampler हर frame में भरो**, तस्वीर न हो तब भी। 28 दिसंबर तक `CanvasFrame` का `uBg` ख़ाली छूटता था, इसलिए रंग या blur वाले background पर phone export रुक जाता था।
- **Gradle बंद करना हो तो सिर्फ़ अपना PID**, `pkill -f gradle` कभी नहीं: user के दूसरे project भी Gradle से चलते हैं। दो build साथ चलाने पर cache का lock अटक सकता है ("Timeout waiting to lock"), तब test चला ही नहीं होता।
- **Velocity (28 दिसंबर):** `model/Velocity.kt`। अलग render code नहीं: `Clip.curve` + Effects की पट्टी के `HIT` (0.48s) वाले टुकड़े। Speed बदले तो `Velocity.carry` पुराने झटके हटाकर नए रखता है। Reference videos में Velocity का button दिखता है पर कोई खोलता नहीं, इसलिए रूप हमारे अपने हैं।
- **Popup में खोज:** `TileFind`, `FindChips`, `Finder` (`ui/mobile/TileFind.kt`)। नया समूह वाला popup बने तो यही लगाओ। नाम तीन तरह से मिलते हैं: अपनी भाषा, English, समूह।
- **Keyboard वाली हर चीज़ emulator पर देखो:** computer के test में keyboard जगह नहीं घेरता। Emulator में `show_ime_with_hard_keyboard 1` और `stylus_handwriting_enabled 0` चाहिए।
- **Speed का Curve popup** user की तस्वीर जैसा है (`PaceGraph.kt`), इसलिए `OVER` ऊँचाई लेता है; बाक़ी tab छोटे रहते हैं।

## पक्का नियम: popup और dialog के बटन (user, 28 दिसंबर 2026, पूरे app के लिए locked)
1. **Timeline पर खुलने वाला popup:** ✕ ऊपर बाएँ, ✓ Done ऊपर दाएँ। नीचे कभी नहीं।
2. **पूरे परदे पर खुलने वाला** (Sound, Sticker, Crop, Remove background, Login, चलते काम की screen, player): यही बटन नीचे।
3. **Dialog:** ✕ का icon नहीं। बटन नीचे दाएँ, नाम के साथ (Cancel, Done...), मुख्य बटन सबसे दाएँ।
- Popup हमेशा `ToolSheet` से बनाओ; ऊपर या नीचे `LocalBarOnTop` (`PhoneLayout`) तय करता है, sheet ख़ुद नहीं। App के dialog में `DialogX` + `DialogCancel`, editor के dialog में `DialogButtons`।
- Test जो इसे पकड़ते हैं: `PhoneMiniTest.closeAndDoneStayPut`, `DialogRuleTest`। नया popup बने तो पहले वाले की सूची में जोड़ो।
- Desktop का UI अभी नहीं बदला (`isPhone` / `LocalPhoneLook`)।
- **नए effects का सूत्र एक ही जगह (28 दिसंबर):** `preview/FxExtra.kt` (`Effects.EXTRA`, `uKind` 120 से)। उसे बदलो तो **`python3 scripts/fx_to_python.py`** चलाओ: makereel.py का numba code उसी से बनता है, हाथ से मत लिखो। फिर `check.sh FxShaderTest` और `scripts/fx_extra_compare.py` से मिलान। नया effect: सूची के अंत में id, FX_EXTRA में शाखा, `FX_NAMES` में तीनों भाषा का नाम, `FX_TABS` में समूह।
- **PixelEffect का group:** 0 = पुराना shader, 1 = `FX_EXTRA`। Clip के अपने effect का समय clip के शुरू से गिनो (28 दिसंबर तक phone export पूरे video से गिनता था, इसलिए दूसरी clip पर चाल अलग दिखती थी)।
- **ffmpeg का `fps` filter बार-बार लगे तो हर बार एक frame खाता है:** बीच की file `trim=end_frame` से गिनकर बनाओ।
- **नई animations और blur transitions (28 दिसंबर):** `AnimExtra.kt` (`ShaderAnim.MORE`, uKind 200 से, shader group 2) और `FxExtra.kt` के 160 से 165 (`Transitions.BLUR`, `Transitions.fx`)। दोनों भी `scripts/fx_to_python.py` से makereel.py में जाते हैं।
- **Shader की लंबी `else if` कड़ी मत बनाओ:** Skia "exceeded max parse depth" देता है। `flat()` उसे अपने आप खोलता है।
- **commonMain में Regex लिखते समय `}` और `{` को हमेशा escape करो:** Android का regex computer वाले से अलग है, computer के test पास होकर भी phone पर गिरता है। Shader या regex बदलो तो emulator पर एक export ज़रूर लो।
- **numba के engine सिर्फ़ `one_by_one` से:** scenes कई धागों में बनते हैं; ताला न हो तो desktop export गिर जाता है।
- **Desktop export के रंग (28 दिसंबर, ठीक हुआ):** हर ffmpeg command `run()` → `true_colours()` से गुज़रता है: बिना tag का HD video 709 माना जाता है, YUV में लौटते समय साफ़ BT.709 tv, सटीक गोलाई (`accurate_rnd`, वरना हर बार तस्वीर 2 स्तर गहरी), और नई file पर tag। सीधे `Popen` लिखो तो भी `true_colours([...])` में लपेटो। रंग या ffmpeg graph छुओ तो **`<Tools>/venv/bin/python scripts/colour_check.py`** चलाओ (लगभग 1.5 मिनट, असली export नापता है)।
- **सारी shader animations (37) एक जगह (28 दिसंबर):** `AnimExtra.kt`; पुराना `FxShader.opening` और makereel.py का `opening_frame` हट गए। Overlay पर भी चलती हैं: preview `OverlayLayer.shaded`, phone export `AnimBaker` (Bitmap → GL → Bitmap, पारदर्शिता के साथ), desktop `layer_anim`। नई शाखा में जगह हिले तो `ax ay` भी दो, वरना कटी तस्वीर का किनारा वहीं रह जाता है।
- **Main clip की animation के पीछे** project का background: phone `PixelEffect(back = ...)`, desktop `canvas_back`।
- **`BlendEffect` में overlay की texture `program.use()` से पहले लो:** overlay बनते समय अपना shader चल सकता है।
- **Test में कुछ लगाने के बाद playhead पर भरोसा मत करो:** app उसे चलाकर दिखाता है और घड़ी असली है; पहले `press(Key.MoveHome)`।
- **Trending edits (`model/Looks.kt`):** demo video वाले रूप; `Looks.build` सिर्फ़ आम चीज़ें (overlay, mask, keyframe, effect, text) रखता है, अलग render कुछ नहीं। Home → `StartPanel.LOOK` → editor का `makeLook`, क्योंकि तस्वीर का आकार वहीं पता चलता है। नया रूप: `ALL`, `parts` या `when`, और `LookGallery.lookName`।
- **Mask पूरी मूल तस्वीर पर गिना जाता है, crop से पहले।** Frame के हिसाब से mask बनाना हो तो `Looks.onPicture` जैसा बदलो।
- **बिना जगह (`x`, `y`) वाला text overlay के नीचे जाता है;** ऊपर चाहिए तो जगह दो।
- **makereel.py:** scene जोड़ने से पहले हर एक की आवाज़ तस्वीर जितनी काटी जाती है (AAC 1–18 ms लंबी होती है, देरी जुड़ती जाती थी)।
- **पूरी जाँच और emulator साथ मत चलाओ:** emulator अटक जाता है।
- **Preview में अगली फ़ोटो पहले से पढ़ी जाती है** (`PreviewPane` → `preloadFrame(full = true)`): पहले हर फ़ोटो के कट पर एक झलक काली आती थी। Computer के test इसे नहीं दिखाते थे; emulator पर `screenrecord` लेकर काले frame गिनने से दिखा।
- **इंसान वाले templates:** `Looks.people`; background `ProJobs.look` हटाता है, न हट पाए तो सादी clips रहती हैं। सफ़ेद और लाल पट्टी छुपे filter `Filters.WHITE` / `RIBBON` से।
- **Phone का हर picker `TimelineHost.choose` से जाए** (`ui/mobile/MediaChooser.kt`), `pickClips` सीधे नहीं: पहले project की media, "Phone से" पर system का picker। Desktop पर सीधे system वाला।
- **Collage:** `Collage.GRIDS` (30), `boxes` से preview के block और असली जगह दोनों, `settle` से chooser का जवाब block में।
- **Keyframe वाली चीज़ की opacity:** `Keys.opacity` / `withOpacity` से ही बदलो (base 1 हो जाती है)। `alpha / base` लिखने से 1.2% पर अटक गई थी।
- **makereel.py:** `colorchannelmixer` हमेशा `scale` (eval=frame) से पहले, वरना बदलता आकार पहले frame पर जम जाता है। जाँच: `scripts/key_size_check.py`।
- **Phone का editor log:** REC से बनता है, `/sdcard/Android/data/com.jugnuclip.app/files/editor-logs/`; नक़ल `debug-logs/` में।
- **Emulator पर background हटाना crash करता है** (onnxruntime, SIGILL): असली phone पर नहीं। Emulator में मास्क `.cutout8/<file>/00000.png` पहले से रखो।
- **Scratchpad restart पर मिट जाता है:** जाँच के औज़ार `~/.cache/videomaker-work` में।
- **जाँच के बीच disk भर जाए** (15 GB के आसपास ख़ाली हो तो होता है): `bash scripts/check_all.sh calm`। "Illegal Capacity" आए तो उस नक़ल का `timeline/build/test-results` मिटाकर वही हिस्सा दोबारा चलाओ।
- **Desktop transitions (28 दिसंबर):** हर transition का सूत्र app वाला (`EASED`); ffmpeg के तैयार सिर्फ़ `SAME` वाले। खिसकने / zoom / चमक वाले `posed_join` (numba) से, क्योंकि वही सूत्र ffmpeg में 20–34 second लेता था। नया transition: `Transitions.kt` और `EASED` दोनों में, फिर `check.sh JoinFramesTest` और `scripts/join_compare.py`।
- **Animation का fade** desktop पर `anim_alpha` से (app की चाल), ffmpeg के `fade` से नहीं: `scripts/fade_check.py`।
- **makereel.py बदलो तो cache का अंक भी** (`_o` में "v3", transition में 3, bg में "ease"): वरना पुराने project पुरानी बनी files ही दिखाते हैं।
- **Shader animation का box:** `FxPass.box` (`Framing.box`, desktop पर `anim_box`): collage का पहला box main clip होता है, इसलिए animation तस्वीर के हिस्से में ही चले। Android पर RenderEffect parat के बाहर भी रंग भरता है (computer के test में नहीं दिखता): shader में `uAt`/`uSize` के बाहर `content.eval(p)`, और overlay पर `clipRect`।
- **Body effects overlay पर:** preview `OverlayLayer.bodied`, phone `AnimBaker.body`, desktop `body_engine` (numba, `BODY_CORE` की नक़ल)। `BODY_CORE` बदलो तो `body_engine` भी, और main clip का `body_graph`।
- **Premium effects:** एक पंक्ति = एक effect (`model/Pro.kt`): हरकत + रूप + परत, हिस्से `preview/FxPro.kt` में। हर जोड़ का अपना shader, सिर्फ़ लगने पर बनता है। नया effect: पंक्ति लिखो (अंत में video की सूची का नंबर, जैसे `T12`) → `python3 scripts/fx_to_python.py` → `check.sh ProShaderTest` → `scripts/pro_compare.py 0 4` .. `3 4` (चार हिस्से साथ) → `python3 scripts/premium_list.py`। बाक़ी समूह `docs/premium-effects.md` में ☐।
- **Premium का ताला:** `Pro.locked(id)` अभी हमेशा false; plan या ad से खोलना यहीं जुड़ेगा। ताज `Crown` (ToolSheet.kt)।
- **`pk( .. pk( .. ) )` मत लिखो:** Skia preview में ग़लत हिसाब देता है (तस्वीर ग़ायब); अलग पंक्ति में लो।
- **Pen mask:** बिंदु `Mask.shape` के नाम में ही ("pen~ux_v.."), इसलिए keyframe, copy, undo और export अपने आप। `Mask.SHAPES` में नहीं है (desktop की सूची न बदले)। बिंदु रखते समय `Pen.shown` mask हटाकर पूरी तस्वीर दिखाता है।
- **Desktop export:** `Effects.EXTRA` और premium clip पर लगे हों तो 1.1 का zoom नहीं लगना चाहिए (29 दिसंबर को ठीक; पहले EXTRA पर लग रहा था)।
- **Pixel effect overlay पर (29 दिसंबर):** पहले सिर्फ़ main और effects की पट्टी पर थे। अब `FxPass.on(.., clear = true)`: preview `OverlayLayer.lit`, phone `AnimBaker` (`pixels`), desktop `layer_anim(effect=)`। `clear` = ख़ाली जगह काली नहीं, पारदर्शी। Main clip collage में हो तो effect `Framing.box` के अंदर।
- **GLSL uniform:** shader में जो नाम काम न आए उसे कुछ phone का GPU हटा देता है और Media3 रुक जाता है; इसलिए `GlProgram.put` / `rows` से ही भेजो।
- **Effects मोड (user का फ़ैसला, 29 दिसंबर):** main menu नहीं बदलता। Effects → `fxs.mode` (timeline में सिर्फ़ main और effects, `fxOnly`) → Add → popup (`OVER`, tiles खड़ी grid)। Popup खुला हो तो undo, redo, जोड़ और पूरा परदा छिपते हैं, पर ◆ अपनी जगह से नहीं हिलता। Popup बंद होते ही playhead वहीं लौटता है जहाँ से खोला था (`FxDesk.close`)।
- **"Premium" नाम का tab नहीं** (user ने हटवाया): नए effects अपने-अपने समूह में, सिर्फ़ ताज दिखता है।
- **Text का मोड और एक popup (29 दिसंबर):** Text → `TextDesk.mode` (timeline में सिर्फ़ main और text, `ONLY_TEXT`) → Add → `PhoneTextPopup` (tool 17, `OVER`): ऊपर लिखने का खाना (`ToolSheet(head=)`), 5 tab (`TAB_*`)। पुराने "Add Text" और "Titles" popup हट गए; Titles अब सीधे Template tab। Done के बाद text शुरू से एक बार चलता है (`show`; -1 = शुरू होने वाला भी रोको)। नाम सब `Prop.TEXT_NAMES` में, क्रम `TextPopup.kt` के `N_*` से।
- **Text का रूप:** `TextLook` में नए: `case`, `gap` / `row` (`q=`), `TextStroke.alpha`, `TextPlate.tall`। तीनों जगह एक ही हिसाब: `TextPaint.kt`, `CardRenderer.kt`, `Tools/textanim/rich.js`। दूरी या मोड़ हो तो अक्षर `TextRich.pieces` से टुकड़ों में बनते हैं (मात्रा साथ)। 25 तैयार रूप: `model/TextReady.kt`। मिलान: `LooksFileTest` का `words.json` (Hind font में, क्योंकि phone और computer का सादा font अलग है)।
- **makereel.py:** अपनी पट्टी वाले text के card अब चार-चार साथ बनते हैं (`word_card`): 37 text पर 138 की जगह 44 second।
- **Chrome से बनने वाले text (29 दिसंबर):** कई Chrome साथ खुलें तो हर एक अपनी नक़ल (`code_sign_clone`) बनाता है और एक दूसरे की नक़ल बीच में हटा देता था: Chrome crash, Mac पर "quit unexpectedly" का डब्बा, और desktop export रुकना। इलाज: `--disable-features=MacAppCodeSignClone` (rendercard.js, rendercaptions.js)। साथ में `makereel.chrome()` तीन बार तक कोशिश करता है और Chrome को 90 second तक समय देता है।
- **Phone का Back (29 दिसंबर):** `ToolSheet` ख़ुद `PanelBackHandler(true, onCancel)` लगाता है, इसलिए हर नया popup अपने आप पकड़ता है। ToolSheet के बाहर कोई popup बनाओ तो अलग से लगाओ। Test के लिए JVM पर `pressBack()`; नया tool जोड़ो तो नाम `PhoneBackTest` में। Popup ख़ुद कोई चीज़ चुने तो `lent` में लिखो, बंद होने पर वह छूट जाए।
- **Art (29 दिसंबर):** `TextLook.art` (`A=`) में पूरी recipe, `TextArts` में सिर्फ़ सूची; इसलिए सूची बदलने पर पुराने project नहीं बदलते। इंजन तीन जगह: `TextPaint.drawArt`, `CardRenderer.art`, `rich.js` का `saja`; `TextArt` के आकार (`grain`, `tile`, `plate`) rich.js में भी हैं। रंग, किनारा या छाया हाथ से बदलने पर Art हटता है (`TextReady.paint`)।
- **29 दिसंबर दोपहर की 9 recordings:** सूची, दोहराव और process [docs/video-plan-29dec.md](docs/video-plan-29dec.md) में।
- **Text template (29 दिसंबर):** सूची `model/TextTemplates.kt`; नया template = एक `t(id, नाम, समूह, पंक्तियाँ…)`। सजावट की भाषा `model/TextDeco.kt` के ऊपर (पट्टी, brush, रेखा, icon…); वह text के डब्बे से नापी जाती है, इसलिए लंबे शब्द पर ख़ुद बढ़ती है। समूहों के नाम `Prop.TEMPLATE_NAMES`, नई चालों के `Prop.MOVE_NAMES`। "कौन सा लगा है" `TextTemplate.mark` से (हर mark अलग होना चाहिए, test है)।
- **जुड़ी पंक्तियाँ:** `TextBlock.group` एक जैसा = एक ही पट्टी। हर बदलाव `Words` से करो (`mates`, `leads`, `copy`, `remove`…), `t.words[i]` पर सीधे नहीं, वरना पंक्तियाँ बिछड़ जाती हैं।
- **अक्षर-अक्षर चाल:** `TextRich.move` → `Spell.at`; `INS_OLD` / `OUTS_OLD` / `LOOPS_OLD` desktop की पुरानी सूची है (desktop UI न बदले)। इंजन तीन जगह: `TextPaint.kt`, `CardRenderer.kt`, `rich.js` (`forms`, `spellAt`)। तेज़ जाँच: `~/.cache/videomaker-work/art/tpl.js <reel.json> <out.jpg> <second>` (2 second में सब), पूरा मिलान `lk.py … tpls`।
- **चलती झलक:** `LiveText` + `liveClock` (25 बार हर second; सूची खिसकते समय रुकती है, और जो tile आ चुकी वह दोबारा नहीं बनती)।
- **नए transitions (29 दिसंबर):** सूची `model/JoinPro.kt` (एक पंक्ति = एक transition), सूत्र `preview/FxJoin.kt`। दो क़दम: परदा (जाती clip की परत पर, `JOIN_FIELDS` + `JOIN_EDGE`) और चाल (पूरी तस्वीर पर, `JOIN_MOVES` या `FxPro.kt` के हिस्से)। Phone export `VeilEffect.kt` + `joinFx`; desktop का code `scripts/fx_to_python.py` से (`JOIN_PRO`), हाथ से नहीं; `JOIN_TOOLS` की नक़ल उसी script में है, बदलो तो दोनों। जाँच: `JoinShaderTest`, `scripts/joinpro_compare.py <हिस्सा> <कुल>`, `lk.py … jpro`।
- **नए filters:** `model/FilterPro.kt`, एक पंक्ति = एक filter (रंग, contrast, रोशनी, काला किस रंग का, सफ़ेद किस रंग का)। सब 3x3 + 3 में बदलते हैं, इसलिए export में अलग से कुछ नहीं करना।
- **Filters, Presets, Adjust एक popup:** `LocalLookHead`, `lookTab`, `lookOut` (`EditorCore.kt`); कितने भी tab बदलो, एक ही Undo। Compare = `Compare.on` (`LookSheets.kt`), `PreviewPane` पढ़ता है।
- **Preview पर text:** `TextHandles` में ✕ / ✎ / ⤡; ⤡ बड़ा भी करता है और घुमाता भी। उँगली से बड़ा किया text `TextLook.free` (`Z=1`): frame से बाहर जा सकता है; बिना इसके लंबा text अपने आप छोटा होता है। तीनों renderer यही मानते हैं।
- **Dropper (text, Draw):** `clear = true`: preview के ऊपर पारदर्शी, रंग `Framing.spot(...).inverse` से clip के सही बिंदु का और filter के बाद वाला। Chroma key वाला पहले जैसा (कच्चा frame), क्योंकि key असली रंग पर लगती है।
- **गिनती:** `CountTest` → `build/shots/ginti.txt`; doc [docs/looks-count.md](docs/looks-count.md)।
- **Filter / Adjust की पट्टी (29 दिसंबर):** `Fx` ही है, `id` = "look:" + filter, `adjust` में सुधार (`FxTrack.TUNES`: सिर्फ़ वे जो एक रंग-matrix में आते हैं; blur, sharpen, vignette, HSL नहीं)। Prefix इसलिए कि कुछ नाम ("sunset") effect और filter दोनों में हैं। `FxTrack.known(id)` से पूछो, `id in IDS` से नहीं। Main menu नहीं बदला: रास्ता Effects के मोड की toolbar। Desktop को `look` (matrix, add…) reel.json में मिलता है।
- **Preview में चिपकना (29 दिसंबर):** एक ही हिसाब `Snap.box` (`StageTouch.kt`): बीच और frame के चारों किनारे; main clip, keyframe, overlay और text सब यही बुलाते हैं, रेखाएँ `snapGuides`। Phone पर main clip अब `pan` से नहीं, `place` से खिसकती है (जैसे desktop)। Desktop का बर्ताव वैसा ही (सिर्फ़ बीच)। मोटाई: preview `PICK_LINE`, timeline `PICK_EDGE`।
- **✕ / Done:** `LocalBarOnTop` अब अपने आप ऊपर; नीचे सिर्फ़ पूरे परदे की सूची में (`PhoneLayout` TALL)।
- **ऊपर की पट्टी:** कोई भी popup (`dismiss.outsideCloses`) खुला हो तो `TopSlide` उसे छिपाता है।
- **हर clip पर हर option (user का नियम, 29 दिसंबर):** नया option बने तो देखो कि main clip, overlay, sticker, drawing, text सब पर है या नहीं। Text पर keyframe, mask और sticker पर mask, blend हो गए (29 दिसंबर)। Text पर blend और track भी। Overlay video पर motion blur और curves भी हो गए (29 दिसंबर)।
- **Text के keyframe / mask (29 दिसंबर):** `TextBlock.keys` / `mask`, निशाना `AIM_WORD`; धुरी और mask का बीच `Words.pivot` (पूरे समूह का)। क्रम हर जगह: पहले mask, फिर naap / घुमाव / खिसकाव / हल्कापन: preview `WordPose`, phone `Canvas.written`, desktop `posed_card`। Preview के गोले `Words.posed` से बदली जगह पर।
- **नई animations:** `AnimPro.RECIPES` (नाम, समूह) + `FxAnim.kt` (`== shader`)। हर एक का अपना छोटा shader (`ANIM_PRO_FIRST` 5000…), इसलिए In और Out अलग shader हो सकते हैं: phone export हर shader का अलग क़दम लगाता है, desktop `anim_run(name, …)`। बदलो तो `python3 scripts/fx_to_python.py`।
- **रंग वाली clip (29 दिसंबर):** `ColorClip.file(hex, format)` = `input/draw/color-RRGGBB-916.png`, host का `colorPicture` बनाता है (Android `MultiPick.paint`); बाक़ी हर जगह आम photo। `usedMedia` में नहीं आती।
- **किनारे की सीमा:** video और आवाज़ `MediaLength` (file की असली लंबाई) पर रुकते हैं: `TimelineModel.longest`, `Voices.trimEnd(whole)`। लंबाई `MobileTimeline` पहले से पूछ लेता है; पता न हो तो पुराना बर्ताव। Photo / रंग वाली clip पर सीमा नहीं।
- **Text का Blend और Track (29 दिसंबर):** `TextBlock.blend`; Style popup का हिस्सा `PART_BLEND`। Preview में सबसे बाहर `saveLayer(blendMode)`; phone export में हर अलग blend की अपनी `BlendEffect` परत; desktop `put_words` में `lut2`। Track: `ProJobs.trackWord`, overlay वाला ही `pursue`, नतीजा text के keyframe। Desktop की mask तस्वीर `save_whole` से लिखी जाती है (कई धागे एक साथ माँगते हैं)।
- **Adjust के नए हिस्से (29 दिसंबर, 21.19.52 वाला video):** phone के popup (`PhoneAdjustSheet`) की tabs: Adjust, Smart, HSL, Graphs, Wheels (`GradePanes.kt`)। Graphs / Wheels वही `Grade` string हैं जो desktop UI लिखता है; अब `Overlay.grade` भी। क्रम हर जगह: रंग का matrix → Graphs → effect / mask। Hue और Fade matrix में ही जुड़ते हैं (`Filters.tone`), अलग shader नहीं। Phone export में overlay के Graphs CPU पर (`Toner.kt`)। Phone पर "Blacks" का चिह्न उल्टा दिखता है (`Adjust.FLIPPED`), project में मान वही पुराना।
- **Overlay video का Motion blur:** preview `KeyTextureView`, phone export `AnimBaker.smear` (सबसे पहले, chroma और mask से पहले), desktop `trail_filter`। Desktop की लकीर phone से थोड़ी अलग है (main clip में भी)।
- **पसंदीदा:** `Saved` (`Saved.kt`), host की याद में `saved.looks`, project में नहीं। नई tile-grid में `Tiles(save = …)` दें।
- **अपना graph:** `EaseTiles` का Custom / Edit; `b:x1:y1:x2:y2`, keyframe और mask दोनों पर। खुला हो तो `AdjustAt.tall` popup को बड़ा करता है।
- **किनारा चिपकने का क्रम (29 दिसंबर, user का log):** `TrackDesk.stick`: पहले main clips का जोड़ (`joint`), फिर beat / निशान / दूसरी पट्टियों में जो सबसे पास। Overlay और text `TimelineModel.OVER_MIN` (0.1) तक छोटे; main clip की सीमा `MIN` (0.5) वही। `placeOverlay` जोड़ के समय को दसवें हिस्से पर नहीं काटता।
- **छोटी तस्वीरें:** clip या overlay की झलक दिखानी हो तो `faced(picture, clip / overlay)` (`Faced.kt`) से गुज़ारें, वरना घुमी हुई चीज़ उल्टी दिखती है।
- **Arrange layers:** `Layers.all` (सारी layers), `Layers.shown` सिर्फ़ उस पल की; `arrange` पूरी सूची के क्रम पर चलता है।
- **Adjust की पंक्ति (user का फ़ैसला, 29 दिसंबर):** `IconSlides` में चुना हुआ icon हमेशा बीच में; मान बदलने की पट्टी **ruler ही** रहे, slider नहीं।
- **Full screen:** `FullBar` (play, समय, वापस); preview छूने से पट्टी छिपती / आती है, clip नहीं हिलती।
- **Desktop export का आख़िरी frame:** shader वाली overlay की file में `tpad` से 3 frame ज़्यादा, वरना जोड़ से ठीक पहले वह एक frame गायब रहती थी। नमूना: `lk.py … bands`।
- **Cover (29 दिसंबर):** `Timeline.cover` (`Cover`); popup `CoverSheet.kt` (`PRO_COVER`) preview के लिए `Covers.dress` वाली अस्थायी timeline दिखाता है। तस्वीर `ProJobs.cover` से: `Covers.part` (उस पल के आसपास का छोटा हिस्सा) → `host.fold` (असली export) → `host.still`। Export में पहले `Covers.SECONDS` तक सबसे ऊपर (`ExportFinish`, desktop `makereel.py`), इसलिए timing नहीं बदलती।
- **Vibrance और HSL (30 दिसंबर):** एक ही रंग-table (`Hsl.lut`, desktop `hsl_filter`)। Overlay पर भी: preview `lutEffect`, phone export `Toner`, project-file में `look.hsl` / `look.vibrance` (`colourFields`)। Overlay पर क्या-क्या मिलता है: `Adjust.OVER`।
- **Project media (30 दिसंबर):** `Timeline.shelf` में tag "media"; `MediaAsk.mine` उसकी चालू सूची, `MediaAsk.merged` उसे हर बदलाव में जोड़ता है, इसलिए Undo या popup के ✕ से नहीं मिटती। Media की सूची चाहिए हो तो `projectMedia(t)`।

## मुख्य doc और गाइड की योजना (30 दिसंबर 2026)

- **मिलान का एक ही doc:** [docs/app-options.md](docs/app-options.md)। नया video आए तो इसी से मिलाओ, user से बात, हाँ के बाद काम, फिर doc बदलो।
- **नामों की सूची:** `bash scripts/check.sh CountTest && python3 scripts/app_options.py` → `docs/app-options-names.md`; `python3 scripts/app_options.py <शब्द>` से नाम खोजो।
- **गाइड, Template, Video से सीखें:** [docs/guide-plan.md](docs/guide-plan.md)।
- Videos का "Splice" = हमारा Blend।

## Layers का क्रम (30 दिसंबर 2026)

- `Fx.level` = effect overlay की कितनी नीचे वाली पट्टियों पर भी लगे (`lane < level`); 0 = सिर्फ़ main, `all` = सब पर। क्रम का एक ही नियम: `Layers.stack` / `Layers.arrange(t, Spot, way)`।
- तीनों जगह: `OverlayLayer.Pile` (preview), `Media3ReelRenderer.pictureEffects`, makereel `between`। पट्टियाँ सिमटें तो `level` भी सिमटता है (`placeOverlay`)।
- नमूना: `lk.py … stack`।

## अपना template (30 दिसंबर 2026)

- Model `model/Molds.kt` (`media`, `strip`, `rename`, `fill`, `people`): बदलने वाली चीज़ का नाम `slot:<n>.<jpg|mp4>`। Phone पर `storage/TemplateStore.kt` → `files/templates/<id>/`; रुकने वाली files की copy, बदलने वाली की सिर्फ़ छोटी झलक।
- Screens: `ui/mobile/TemplateMaker.kt` (editor), `templates/MyTemplates.kt` (Home)। खुलते ही background हटाना: `StartPanel.PEOPLE` → `ProJobs.people`।
- `FxStack` के अंदर कुछ रखो तो `Box(fillMaxSize)` में: उसकी परत बीच से जमाती है, native video overlay खिसक जाता है (jvm test इसे नहीं पकड़ता, emulator पर देखो)।

## App गाइड और tutorial video (30 दिसंबर 2026)

- पूरी बात: [docs/guide-plan.md](docs/guide-plan.md)। नया option = `scripts/guide_content.py` में लिखाई + `GuideShots` में screen और निशान, फिर `bash scripts/guide_shots.sh`; `GuideTest` हर निशान और तीनों भाषाएँ जाँचता है।
- Tutorial बनाने वाला `GuideVideo.kt` (jvmTest, env से चलता है); `Desk(big=, photo=)`, `finger`, `tick`।
- नापपट्टी: उँगली **बाईं** ओर = संख्या बढ़ती है। लिखते समय उलटा मत लिखना।
- User का नियम: tutorial में उनके दिए video/photo ही लगें; screen recording उनसे नहीं माँगनी।

## Device की पहचान और owner के page (30 दिसंबर 2026)

- App `deviceId` भेजता है: Android में `usage/DeviceId.kt` (ANDROID_ID का SHA-256), desktop में `Telemetry.deviceId`। असली ID कभी बाहर नहीं। Server: `devices` की key `(device_id, owner)`; `device_id = install_id` वाली पंक्ति = पुराना app, device पता नहीं (`DeviceRow.known`)।
- Owner menu: `components/AdminNav.jsx`; Users: `/admin/users`, `/admin/user?id=`; चित्र `components/DashArt.jsx`।
- **Release से पहले:** Privacy Policy में device code लिख दिया है; Play Console के Data safety में "Device or other IDs" भरना होगा (user करेगा)।
- Phone का login: `ui/screens/PhoneLogin.kt` (काम `LoginScreen` का); Settings/Setup में `LoginForKey` phone पर सिर्फ़ card है। Desktop का form जैसा था वैसा। User का नाम: `users.name`, हमेशा optional।
- गाइड की Overlay screens: `GuideLayers.kt`, तस्वीरें `scripts/guide_art.py`; लिखाई `guide_content.py` में `LAY`। नया हिस्सा भी इसी तरह।
- **गाइड की तस्वीरें (30 दिसंबर):** user का परिवार app का brand ambassador है; photo/video `VideoEditerDesktop/ImageVideo` से (`scripts/guide_media.sh`, सिर्फ़ पढ़ता है)। अनजान चेहरे और गाड़ी का नंबर नहीं। Repo **public** है, इसलिए `guide/shots` और `tutorials/` gitignore में; deploy इसी Mac से बने build से करना होगा।
- Guide test में हर scene की file का अलग नाम रखो: editor तस्वीर को नाम से याद रखता है।

## Video देखकर वैसा बनाओ, Reel log, Scripts page (30 दिसंबर 2026)

- पहचान `model/Blueprint.kt`, चुनाव और beat `model/Casting.kt`, phone के frame `tools/blueprint/Looker.kt`, screens `templates/LikeThis.kt`। दूसरी apps के नाम `Ideas.SAME` में।
- Log: app `POST /v1/look`, server `platform/LookLog.kt`, table `look_logs`; switch = setting `look_log`, app को `/v1/plan` से पता चलता है। एक बार चलाने पर एक ही log (`report`, Back पर `leftMidway`)। Privacy Policy में "Reel notes" लिखा है; Play Console के Data safety में भी भरना है (user करेगा)।
- `scripts/scripts_page.py` → `guide/scripts.json`; `guide_content.py` → `guide/names.json`। दोनों git में जाते हैं।
- Emulator script के लिए: media push से पहले storage तैयार होने दो, वरना files चुपचाप छूटती हैं।
- 30 दिसंबर: server बंद था (17:30-20:33) तो user की तीन reel के log खो गए। अब `usage/LookOutbox.kt` में रुकते हैं और `plan()` सफल होते ही जाते हैं; समय `when` से।
- Tutorial की पहचान: `Blueprint.screen` / `lesson` (नीचे सपाट गहरी पट्टी; शुरू या आख़िर का साफ़ हिस्सा = बना हुआ video)। आवाज़: `tools/blueprint/SoundCut.kt`।
- "Make one like this" server तय करता है: settings `like_who`, `like_users` → `/v1/plan` का `likeThis` → `SessionState.canLook`।
- **Test server हमेशा `~/.cache/videomaker-work/srv.sh` से** (`CLOUD_ENV_FILE=/dev/null`)। 30 दिसंबर को copy वाली `cloud/.env` से user के असली database में एक test user (`meena.test`) बन गया था; मिटाने की इजाज़त बाक़ी।
- **Dialog का नियम (user ने 30 दिसंबर को दोहराया):** phone के हर dialog में बंद करने का बटन लिखे हुए शब्द के साथ, नीचे दाईं ओर ("Close" / "बंद करें")। ऊपर बाईं ओर ✕ कभी नहीं, चाहे dialog सिर्फ़ चुनने या दिखाने वाला हो। `DarkWindow` यह ख़ुद लगाता है; `DialogRuleTest` रोकता है।
- Tutorial के option: `model/TutorialSteps.kt` (नियम; toolbar के शब्द सबूत नहीं), शब्द `tools/blueprint/ScreenReader.kt` (Google Play वाला ML Kit, user ने छोटा वाला चुना), नाम मिलाना `sameOption`। Release से पहले Data safety में ML Kit देखना है।
- Website: अलग टुकड़े वाले page `PageGuard.jsx` के `page()` से; नए build के बाद पुराना tab ख़ुद ताज़ा होता है। `/assets/*.js|css` न मिले तो 404।
- **Tutorial → video:** `model/Recipes.kt` (पहचाने क़दम → रूप), phone में `StartPanel.LOOK + "recipe:<KIND>|शब्द|second"` → `makeLook`; Mac पर `scripts/like_tutorial.sh` → `LikeFileTest`। नया रूप जोड़ो तो `Kind`, `of`, `build`, `kindTips` चारों में।
- चलता text `TextRoll` (`l_roll`, `l_tape`): `TextPaint.kt`, `CardRenderer.kt`, `Tools/textanim/rich.js` (`rollAt`)। rich.js git में नहीं; पुरानी copy `~/.cache/videomaker-work/tools-backup/rich-30dec.js`।
- `VideoFrames.at` में `+ .1` मत हटाना: overlay एक frame पीछे रह जाता है।
- User का नियम: tutorial के sample उनके परिवार की photo/video से; अनजान चेहरे और गाड़ी का number नहीं।
- **Preview में दो इंसान (31 दिसंबर):** same clip, same पल वाला कटा overlay (`twinStart`) अपना player नहीं चलाता, `TwinVideo` main player का frame काटता है। `getBitmap` के बाद `setPixel` ज़रूरी (वरना तस्वीर जम जाती है); player का समय हल्की file में clip के शुरू से होता है (`fileTime`)।
- Mask के बीच का किनारा `MatteFlow`: `TwinVideo`, `Media3ReelRenderer.between`, makereel `smooth_masks`। Mask अब भी 8 प्रति second (user के phone पर एक 0.37 s)।

- **Mask का किनारा `MatteEdge`** (31 दिसंबर 2026): frame 768 पर decode, ML 384 पर, फिर रंग वाला guided filter, mask दुगने नाप का। `Tools/cutout.py` का `refine` वही गणित है: एक बदले तो दूसरा भी। Folder में `edge2` नाम की file न हो तो पुराने अपने-आप बने mask मिटकर नए बनते हैं (brush वाले `@` folder कभी नहीं)। `MatteStore` KEEP 36।
- हर frame पर AI, और brush का चुनाव आगे ले जाना, दोनों परखे: घूँघट नहीं बचता (brush ~1 s बाद फ़र्श पर फैलता है)। Script: `~/.cache/videomaker-work/brush1.py`, `brush2.py`।
- **Tutorial की screen के दो इलाक़े** (31 दिसंबर 2026): `TutorialSteps.stage` (OCR: Export और समय की पट्टी) → `Blueprint.player` (player का डिब्बा) → `Blueprint.opening` (शुरू में चला बना हुआ video) → `Blueprint.inside` (उतना ही हिस्सा)। नया रूप `Recipes.Kind.FRAME`।
- `twinStart` अब बिना कटे overlay पर भी (वही file, वही पल, mask/आवाज़ नहीं): preview में main player का frame, अलग player नहीं। आकार `LocalTwinShape` से।
- **makereel:** `rotate` पहले frame का नाप पकड़े रहता है; नाप और घुमाव साथ बदलें तो पहले `pad … eval=frame` (वरना पुराने frame के टुकड़े)। Scene cache key v6।
- **Effect की पट्टी** (31 दिसंबर 2026): `FxTune` (slider, `Fx.adjust` में fxSpeed/fxGlow/fxTurn/fxSize), `FxKeys` (`Fx.keys` = "समय,कितना;…"), makereel में `fx_tune`/`fx_keys`/`fx_pass`। Shader में `uRow0` = (glow, turn, size)।
- `h3` (sin वाला hash) बड़े मान पर हर GPU में अलग: नए shader में `h1*h2` वाला गुणा लें।
- Overlay की बारीकी: `Adjust.OVER_DETAIL`, preview `LocalOverDetail`, export `AnimBaker.detail`, Mac में `look` + `_wide`।
- नए नाम: `~/.cache/videomaker-work/names.py` तीनों भाषा में साथ जोड़ता है। Font जोड़ो तो `Tools/textanim/fonts.js` **और** `rich.js` दोनों की सूची।
- `like_tutorial.sh` अब `cloud-data` की copy नहीं बनाता (3.1 GB फ़ालतू जाती थी)।
- **गाने पर reel** (B133): दिमाग़ `model/BeatReel.kt` (beat का ज़ोर, हिस्से, style की सूची `kit`), screen `templates/BeatReelScreen.kt`, रास्ता Best Clips से। योजना [docs/auto-reel-plan.md](docs/auto-reel-plan.md)।
- **Popup के नंबर** (`EditorCore.popupNow`): `22 + PRO_*` भी इसी गिनती में हैं (Cover = 37); नया popup 57 से ऊपर।

## Test docs: editor की जाँच (31 दिसंबर 2026)
- सूची: `scripts/editor_tests.py` → `cloud/src/main/resources/guide/tests.json`। गाइड के option के क़दम गाइड से आते हैं, "क्या दिखना चाहिए" `EXPECT` में; बाक़ी option `MORE` में, उनकी screens `GuideMore.kt` (`q-…`)। **नया editor option बने तो यहाँ उसका test भी जोड़ें**; गाइड का कोई option छूटे तो script रुक जाती है।
- नतीजे: `<CLOUD_DATA>/editor-tests/<test>.json` (status `bad` = गड़बड़, `change` = UI बदलाव, note) और `<test>.<अंक>.jpg|png|webp`। ठीक करने के बाद status `retest` रखें, तब page पर "दोबारा जाँचें" में आता है।
- Page: `AdminTestDocs.jsx`, `tests.css` (सब नाप `em` में, `--fs` से A− / A+); पुराने flow `FlowDocs.jsx`।
- Bug और सुझाव: उसी folder में `my-<अंक>.json` (`kind` bug / idea, status open / doing / retest / ok / no)। "test docs देखो" पर ये भी पढ़ें।

## Roadmap: आगे का काम (31 दिसंबर 2026)
- सूची `cloud/src/main/resources/guide/roadmap.json` (V13 को code से मिलाकर बनी)। **हर काम शुरू या पूरा होने पर उसका `status` यहीं बदलें:** `doing`, बनने पर `check`, user के "ठीक है" पर `done`। नया काम तय हो तो यहीं जोड़ें।
- User के बदलाव `<CLOUD_DATA>/roadmap.json` में (`marks`, `own`)। File का status बदलते ही user का पुराना चुना हाल हट जाता है, note रहता है। काम चुनने से पहले user की ज़रूरत और note देखें।
- Page `AdminRoadmap.jsx`, `roadmap.css`; server `RoadmapStore.kt`।

## पढ़कर सुनाना (31 दिसंबर 2026)
- `lib/speakText.js` (निशान → शब्द, लंबी बात के टुकड़े; नया निशान लिखाई में आए तो `SAY` में जोड़ें), `lib/useReader.js` (browser की आवाज़, device वाली पहले), `components/Listen.jsx` (बटन और player)। App के अंदर का test (Roadmap `app-tests`) इसी सूची `tests.json` से बनेगा।
- **App के अंदर test:** `ui/mobile/TestCard.kt` (सूची, card), `model/EditorTest.kt` (`Spoken` = `speakText.js` का जोड़ीदार; नया निशान दोनों में), `engine/Talker.kt`, `GET/PUT /v1/tests` (सिर्फ़ `LookRules.chosen` खाते, `forAll` से नहीं खुलता)।
- **पहले phone, फिर server:** `usage/LogOutbox.kt`, `usage/TestBook.kt`, `DebugSync` (रुका हुआ हो तो हर 30 s)। Log तभी हटता है जब server 201 दे।
- **User के नतीजे:** `<CLOUD_DATA>/editor-tests/users/<user id>.json`; owner के अपने नतीजे `<test>.json` में। सबका मिला हाल `lib/testMerge.js`: owner का फ़ैसला उससे पहले वालों को ढकता है। ठीक करने के बाद owner वाली file में `retest` और नया `at` लिखें।

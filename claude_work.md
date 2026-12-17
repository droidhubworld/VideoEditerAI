# claude_work.md — VideoMaker का काम-रिकॉर्ड (Android + Desktop)

यह फ़ाइल हमेशा अपडेट रखो। कभी भी इसे पढ़कर काम वहीं से आगे बढ़ाया जा सकता है।
आख़िरी अपडेट: 2026-12-16. चलाने-बनाने के कमांड `docs/RUN.md` में हैं।

---

## 1. प्रोजेक्ट एक नज़र में

- **क्या है:** ऑफ़लाइन Python वीडियो स्क्रिप्ट्स (`/Volumes/MyExternalDrive/VideoEditor/Tools/*.py`) के ऊपर UI। Desktop `.dmg` + Android।
- **Stack:** Kotlin 2.5.0, Compose Multiplatform 1.13.0, Ktor 3.6.2, AGP 9.3.1, JDK 21, Gradle (config cache चालू)।
- **मॉड्यूल:** `:server` (Desktop का स्थानीय सर्वर), `:cloud` (Ktor + Postgres, पोर्ट 8090, React web-app `cloud/web-app`), `:app:shared` (साझा UI), `:app:desktopApp`, `:app:androidApp`, `:core`, webApp।
- **UI की भाषा:** हिंदी (देवनागरी) + English दोनों। हर नया `Strings` field `StringsHi` और `StringsEn` दोनों में जोड़ो।
- **फ़ाइलें folders में रखो:** root में सिर्फ़ entry point।

## 2. बनाने और जाँचने का तरीका (ज़रूरी नियम)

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
  - [ ] 1. Replace (clip की file बदलो)
  - [ ] 2. Rotate
  - [ ] 3. Reverse
  - [ ] 4. Adjust (brightness, contrast, saturation)
  - [ ] 5. Opacity
  - [ ] 6. Extract audio
  - [ ] 7. Audio cleanup (शोर हटाना)
  - [ ] 8. Voice effects
  - [ ] 9. Remove background (model चाहिए; download से पहले इजाज़त)
  - तस्वीर वाली clip का toolbar अलग: Split, Delete, Filters, Effects, Adjust, Opacity, Animation, Remove background | Crop, Replace, Duplicate (Overlay बनने पर उसका भी यही)
  - [ ] 10. Animation (तस्वीर के आने/जाने की हरकत)
  - [ ] 11. Crop
- [ ] **Editor के बाक़ी tools — एक-एक करके बनाने हैं** (अभी बटन हैं, दबाने पर toast "जल्द आएगा"; हर एक preview **और** final video दोनों में चलना चाहिए, तभी चालू करो):
  - [x] 1. Overlay: तस्वीर बन गई (phone पर जाँच बाक़ी); video overlay बाक़ी
  - [x] 2. Sticker (phone पर जाँच बाक़ी)
  - [x] 3. Captions (phone पर जाँच बाक़ी) (आवाज़ से अपने-आप)
  - [x] 4. Voiceover (phone पर जाँच बाक़ी) (mic से record)
  - [ ] 5. Adjust (brightness, contrast, saturation)
  - [ ] 6. Opacity
  - [ ] 7. Keyframe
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
3. Android से usage telemetry + keywords sync (crash रिपोर्ट जुड़ चुकी)।
4. Whisper और तेज़ (fp16/dotprod); ज़रूरत हो तो छोटा model।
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
- Phone का main menu (कोई clip/पट्टी न चुनी हो): Text, Sound, Overlay, Sticker, Captions, Voiceover | Canvas, Aspect ratio। Aspect ratio = पहले वाला format sheet; **Canvas (पीछे का background) अभी नहीं बना** ("जल्द आएगा")। Filters/Effects अब clip चुनने पर; media जोड़ना timeline के + से।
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

# JugnuClip: phone पर जाँच के क़दम

हर fix और नए option को हाथ से जाँचने का तरीका। **हर काम का ढाँचा एक जैसा है**, ताकि बाद में इसी फ़ाइल से page या theme बनाना आसान रहे।

**ढाँचा (नया काम जोड़ते समय यही रखें):** `## नंबर · नाम`, फिर इसी क्रम में `समूह`, `कहाँ`, `पहले`, `क़दम` (1, 2, 3…), `दिखना चाहिए`, `Export`, `हाल`, `Test`। जो लागू न हो वहाँ `नहीं`।

**`हाल` के मान:** `जाँच बाक़ी` (app में है, phone पर देखना है) · `install बाक़ी` (बन गया, phone के app में नहीं) · `ठीक` (user ने phone पर देख लिया) · `गड़बड़` (नीचे वजह)।

**Phone पर अभी:** 31 दिसंबर 2026, 22:19 पर install किया JugnuClip (app के अंदर बोलने वाले test, B151; offline log और नतीजे, B152; 223 sound effects, B145; हर आकार में Fill, B146; 4K look, White Line transition, Listen तुरंत, B137, B138, B140; B128 से B136: नए effect और font, keyframe और slider, Text to audio, गाने पर reel और clip बदलना, audio save, Graphs; frame वाली photo का tutorial और reader का progress, B127; background हटाने पर साफ़ किनारा, B126; preview में एक ही इंसान, smooth किनारा, B125; tutorial से पूरा बना video, चलता text, export में दोहरी छवि ठीक, B124; tutorial में क्या लगा उसकी सूची, B122; dialog में लिखा हुआ Close, B123; tutorial की पहचान, आसान "What to shoot", video से आवाज़, B118; menu सिर्फ़ चुने खातों को, B121; server बंद हो तो reel log रुककर बाद में जाए, B119; Video देखकर वैसा बनाओ, B118; Reel log भेजना, B119; पहले से: login की अलग screen, B115; login के तुरंत बाद device की पहचान, B111; पहले से: अपना template, Layers में video overlay की जगह ठीक, Arrange layers में effects और text, Save frame as photo; पूरी जाँच पास; पहले से: Project media, Vibrance, overlay पर HSL, Preset सहेजने का बटन ऊपर, दो ◆ के बीच graph का निशान, Background Fit; पूरी जाँच पास, Cover, full screen में play, Arrange layers में सारी layers, पट्टी पर layer का नंबर, किनारा clip के जोड़ पर, 0.1 second तक की पट्टी, घुमी clip की सीधी झलक, Adjust का चुना icon बीच में, Adjust के Smart / Graphs / Wheels / Hue / Fade, overlay video का Motion blur, अपना keyframe graph, पसंदीदा, 26 और animations, Voice isolation, उसी जगह Duplicate, text पर Blend और Track, काली / सफ़ेद / अपने रंग की clip, video और आवाज़ अपनी असली लंबाई पर रुकना, text पर Keyframe और Mask, sticker पर Mask और Blend, 46 नई animations और उनका बड़ा popup, preview में चिपकने वाले सुझाव, पतला border, Crop / Rotate / Remove background के बटन ऊपर, filter की चलती झलक, popup पर छिपती ऊपर की पट्टी, Filters / Adjust की अपनी पट्टी, 442 नए transitions, 301 नए filters, Filters / Presets / Adjust एक popup, preview पर text का नया तरीक़ा, dropper में text दिखना, Text के 226 template, अक्षर-अक्षर वाली animations, Art के 524 रूप, हर popup पर Back, Fade बटन, Text का मोड और एक popup, Style के सारे option, Effects का नया मोड, effect overlay और Collage के block पर, 478 Premium effects, Pen mask, और उससे पहले का सब कुछ: animation Collage के box के अंदर, body effects overlay पर, Trending edits के 24 रूप, Collage के 30 templates)।

---

## A1 · Layer का सही क्रम
- **समूह:** V11 बिंदु 1
- **कहाँ:** मुख्य पट्टी → Overlay
- **पहले:** एक clip वाला project
- **क़दम:**
  1. Overlay में एक तस्वीर जोड़ें।
  2. उसी जगह, उसी समय पर एक video overlay जोड़ें।
  3. ▶ चलाएँ।
- **दिखना चाहिए:** Video तस्वीर के ऊपर, पीछे नहीं।
- **Export:** बनाकर देखें, क्रम वही रहे।
- **हाल:** emulator पर ठीक (27 दिसंबर 2026: export में क्रम सही); phone पर जाँच बाक़ी
- **Test:** `PhonePictureTest.laneOrder`, `OverlayTest.newOneGoesOnTop`

## A2 · Mask में Corner radius
- **समूह:** V11 बिंदु 2
- **कहाँ:** Clip या overlay → Mask → Adjust
- **पहले:** कोई clip चुनी हो
- **क़दम:**
  1. Shape में Rectangle चुनें, फिर Adjust → Corner radius।
  2. Ruler को 0% से 100% तक खिसकाएँ।
  3. Shape में Circle चुनें और Adjust देखें।
  4. Overlay पर भी यही करें, फिर Reset और Undo दबाएँ।
- **दिखना चाहिए:** कोने धीरे-धीरे गोल हों, 100% पर पूरा गोल सिरा। Circle पर Corner radius न दिखे।
- **Export:** एक बार देखें।
- **हाल:** जाँच बाक़ी
- **Test:** `MotionMaskTest`, `PhonePictureTest.maskAmounts`

## A3 · नई clip पर अपने आप effect न लगे
- **समूह:** V11 बिंदु 3
- **कहाँ:** + Add
- **पहले:** कोई भी project
- **क़दम:**
  1. नई video जोड़ें।
  2. उसे चुनकर Effects खोलें।
- **दिखना चाहिए:** "None" चुना हो। Video अपने आप zoom न हो।
- **Export:** नहीं
- **हाल:** emulator पर ठीक (27 दिसंबर 2026: नई clip पर कोई effect नहीं); phone पर जाँच बाक़ी
- **Test:** `OverlayTest.newClipHasNoEffect`

## A4 · Filmstrip पूरा बंद हो
- **समूह:** V11 बिंदु 4
- **कहाँ:** Clip → Mask → Filmstrip
- **पहले:** कोई clip चुनी हो
- **क़दम:**
  1. Adjust → Size के ruler को 0% पर लाएँ।
  2. Invert चालू करें।
- **दिखना चाहिए:** 0% पर पूरा काला, बीच में कोई पट्टी नहीं। Invert में पूरा video।
- **Export:** एक बार देखें।
- **हाल:** emulator पर ठीक (27 दिसंबर 2026: Size 0% पर पूरा बंद); phone पर जाँच बाक़ी
- **Test:** `PhonePictureTest.stripShuts`

## A5 · चुनने पर playhead न हिले, trim handle आसान
- **समूह:** V11 बिंदु 5
- **कहाँ:** Timeline
- **पहले:** दो clip और एक overlay
- **क़दम:**
  1. Playhead पहली clip पर रखें, दूसरी clip दबाएँ।
  2. चुनी clip का किनारा थोड़ा बाहर से पकड़कर खींचें।
  3. किनारे को सिर्फ़ छूकर छोड़ें।
- **दिखना चाहिए:** Timeline न हिले। छूते ही handle सफ़ेद हो और खींचने पर trim चले। सिर्फ़ छूने से लंबाई न बदले।
- **Export:** नहीं
- **हाल:** emulator पर ठीक (27 दिसंबर 2026: clip और overlay दोनों चुनने पर); phone पर जाँच बाक़ी
- **Test:** `PhoneSelectTest`

## A6 · Zoom, slide और opacity पर काली पट्टी न आए
- **समूह:** V11 बिंदु 6
- **कहाँ:** Clip → Keyframe, Opacity
- **पहले:** एक clip
- **क़दम:**
  1. Clip को 140% zoom करें।
  2. पहले ◆ पर बाएँ और आख़िरी ◆ पर दाएँ खिसकाएँ।
  3. दोनों ◆ पर Opacity 90% करें और चलाएँ।
  4. BG में blur लगाकर दोबारा देखें।
- **दिखना चाहिए:** किनारे पर काली पट्टी नहीं। Background अपनी जगह रुका रहे।
- **Export:** ज़रूर देखें, दोनों बार।
- **हाल:** emulator पर ठीक (27 दिसंबर 2026: export नापा: पूरा frame एक जैसा); phone पर जाँच बाक़ी
- **Test:** `PhonePictureTest.noStripWhenFaded`

## A7 · आख़िरी ◆ पर Opacity
- **समूह:** V11 बिंदु 7
- **कहाँ:** Clip → Opacity
- **पहले:** Clip के शुरू और अंत में ◆
- **क़दम:**
  1. Playhead आख़िरी ◆ पर रखें।
  2. Opacity खोलकर बदलें।
- **दिखना चाहिए:** Playhead वहीं रहे, सिर्फ़ आख़िरी ◆ बदले।
- **Export:** नहीं
- **हाल:** जाँच बाक़ी
- **Test:** `PhoneKeyEndTest`

## A8 · Video scopes, Pro में
- **समूह:** V11 बिंदु 8
- **कहाँ:** Clip की पट्टी के अंत में, "Pro" के बाद
- **पहले:** कोई clip चुनी हो
- **क़दम:**
  1. पट्टी को अंत तक खिसकाकर Video scopes दबाएँ।
  2. मुख्य पट्टी से More tools खोलें।
- **दिखना चाहिए:** पहले में Histogram और बाक़ी graph। More tools की सूची में Video scopes न हो।
- **Export:** नहीं
- **हाल:** emulator पर ठीक (27 दिसंबर 2026: Pro में दिखता है); phone पर जाँच बाक़ी
- **Test:** `PhoneMoreTest.scopesInPro`

## A9 · ✂ चुनी हुई चीज़ को काटे
- **समूह:** V11 बिंदु 9
- **कहाँ:** Player bar का ✂
- **पहले:** एक clip, एक overlay, एक आवाज़
- **क़दम:**
  1. Overlay चुनें, playhead उसके बीच रखें, ✂ दबाएँ।
  2. यही आवाज़ और clip पर करें।
- **दिखना चाहिए:** वही चीज़ कटे जो चुनी है।
- **Export:** नहीं
- **हाल:** emulator पर ठीक (27 दिसंबर 2026: overlay और main दोनों, Undo भी); phone पर जाँच बाक़ी
- **Test:** `PhoneSplitTest`

## A10 · दबाकर पट्टी खिसकाना
- **समूह:** V11 बिंदु 10
- **कहाँ:** Timeline
- **पहले:** एक overlay
- **क़दम:**
  1. चुनी हुई पट्टी को दबाकर रखें, फिर खींचें।
  2. बिना चुनी पट्टी पर भी यही करें।
- **दिखना चाहिए:** हल्का vibration और सफ़ेद किनारा, फिर पट्टी उँगली के साथ चले।
- **Export:** नहीं
- **हाल:** जाँच बाक़ी
- **Test:** `PhoneHoldTest`

## A11 · दूसरी चीज़ चुनते ही पट्टी शुरू से
- **समूह:** V11 बिंदु 11
- **कहाँ:** नीचे की पट्टी
- **पहले:** दो clip
- **क़दम:**
  1. एक clip चुनकर पट्टी आगे खिसकाएँ।
  2. दूसरी clip चुनें।
- **दिखना चाहिए:** पट्टी फिर Delete, Speed से शुरू हो।
- **Export:** नहीं
- **हाल:** जाँच बाक़ी
- **Test:** `PhoneShelfTest`

## A12 · Overlay चारों तरफ़ पूरा बाहर जाए
- **समूह:** V11 बिंदु 12
- **कहाँ:** Preview, या Overlay → Transform
- **पहले:** एक overlay, चाहें तो ◆ के साथ
- **क़दम:**
  1. Overlay को ऊपर, नीचे, बाएँ और दाएँ खींचें।
- **दिखना चाहिए:** हर तरफ़ पूरा frame के बाहर चला जाए।
- **Export:** एक slide-in बनाकर देखें।
- **हाल:** जाँच बाक़ी
- **Test:** `PhoneOffScreenTest`

## A13 · Popup में छोटी timeline
- **समूह:** V11 बिंदु 13
- **कहाँ:** Clip या overlay का कोई भी popup
- **पहले:** ◆ वाली clip
- **क़दम:**
  1. Opacity खोलें।
  2. ऊपर की पट्टी पर खींचें, ◆ पर दबाएँ, + ◆ दबाएँ।
- **दिखना चाहिए:** Clip की तस्वीरें, playhead और ◆ दिखें; ◆ जुड़े और हटे।
- **Export:** नहीं
- **हाल:** emulator पर ठीक (27 दिसंबर 2026: सब popup); phone पर जाँच बाक़ी
- **Test:** `PhoneMiniTest`

## A14 · Popup में सिर्फ़ चुनी clip loop हो
- **समूह:** V11 बिंदु 14
- **कहाँ:** कोई भी popup → ▶
- **पहले:** दो clip
- **क़दम:**
  1. पहली clip पर Opacity खोलकर ▶ दबाएँ।
  2. चलते हुए ⏸ दबाएँ।
  3. Transitions खोलकर ▶ दबाएँ।
- **दिखना चाहिए:** "Clip loop" लिखा आए, अगली clip की झलक न दिखे, ⏸ से तुरंत रुके। Transitions में सिर्फ़ cut के आसपास चले।
- **Export:** नहीं
- **हाल:** emulator पर ठीक (27 दिसंबर 2026: Opacity popup में); phone पर जाँच बाक़ी
- **Test:** `PhoneMiniTest`

## A15 · Remove background में पीछे का असली दृश्य
- **समूह:** User के video वाले बग (26 दिसंबर, 22:52)
- **कहाँ:** Clip या overlay → Remove background
- **पहले:** मुख्य clip और उसके ऊपर व्यक्ति वाला video overlay
- **क़दम:**
  1. Overlay चुनकर Remove background → Cutout दबाएँ।
  2. ▶ चलाएँ।
  3. Chroma key पर भी देखें।
  4. यही मुख्य clip पर करें।
- **दिखना चाहिए:** कटी जगह में चौकोर खाने नहीं, पीछे की असली clip दिखे। मुख्य clip के पीछे project का background (न हो तो काला)।
- **Export:** नहीं
- **हाल:** emulator पर ठीक (27 दिसंबर 2026: Chroma key में; Cutout emulator पर नहीं चलता); phone पर जाँच बाक़ी
- **Test:** `PhonePersonTest.seesWhatIsBehind`

## A16 · Cutout चलते समय शरीर के बगल में कुछ न दिखे
- **समूह:** User के video वाले बग (26 दिसंबर, 22:52)
- **कहाँ:** Remove background → Cutout → ▶, और editor में भी ▶
- **पहले:** हिलते हुए व्यक्ति वाला video
- **क़दम:**
  1. Cutout लगाकर ▶ चलाएँ, दो-तीन बार।
  2. Done करके editor में भी चलाएँ।
- **दिखना चाहिए:** कटाई व्यक्ति के साथ चले; बगल में दीवार या ज़मीन के बड़े टुकड़े न दिखें। बहुत तेज़ हिलने पर किनारे पर हल्की झलक आ सकती है (mask एक सेकंड में 8 बनते हैं)।
- **Export:** एक बार देखें।
- **हाल:** जाँच बाक़ी (26 दिसंबर 2026, 23:56 को install)। Emulator पर नहीं जाँच सकते: AI वाली library वहाँ नहीं चलती
- **Test:** `PhonePersonTest.matteKeepsUpWhilePlaying`

## A17 · Popup खुलने पर overlay अपने border में पूरा रहे
- **समूह:** User के video वाले बग (26 दिसंबर, 23:03, log `editor-log-20261226-230212`)
- **कहाँ:** Video overlay → Mask (shape "None")
- **पहले:** एक video overlay जिस पर पहले कभी mask या cutout लगाया हो
- **क़दम:**
  1. Overlay चुनकर Mask खोलें, None ही रहने दें।
  2. Rectangle चुनें, फिर None।
  3. Popup बंद करें और दोबारा खोलें; overlay को खिसकाएँ।
- **दिखना चाहिए:** Video हर बार पीले border को पूरा भरे, छोटा होकर कोने में न सिमटे।
- **Export:** नहीं
- **हाल:** emulator पर ठीक (27 दिसंबर 2026: Chroma key वाले overlay पर भी); phone पर जाँच बाक़ी
- **Test:** नहीं (Android का GL हिस्सा, सिर्फ़ phone पर दिखता है)

## A18 · Home का "Video editor" बटन दूसरी बार भी चले
- **समूह:** Emulator की जाँच में मिला (27 दिसंबर)
- **कहाँ:** Home → Video editor (पीला बटन), और templates
- **पहले:** "Video 1" नाम का project पहले से हो
- **क़दम:**
  1. Home पर Video editor दबाएँ।
  2. दो video चुनें और Select दबाएँ।
- **दिखना चाहिए:** Video चुनने की screen खुले, फिर "Video 2" नाम से नया project editor में खुले। पहले बटन चुपचाप कुछ नहीं करता था।
- **Export:** नहीं
- **हाल:** emulator पर ठीक (27 दिसंबर 2026); phone पर जाँच बाक़ी (20:56 को install, 27 दिसंबर 2026)
- **Test:** `LocalProjectStoreTest.saysWhyTheNameWasRefused`

## A19 · ✕ से रद्द किया बदलाव वापस न आए
- **समूह:** Emulator की जाँच में मिला (27 दिसंबर)
- **कहाँ:** कोई भी popup, जैसे Mask
- **पहले:** Auto save चालू
- **क़दम:**
  1. Mask खोलकर Heart चुनें और 3 सेकंड रुकें।
  2. ✕ दबाएँ और 3 सेकंड रुकें।
  3. App बंद करें, फिर वही project खोलें।
- **दिखना चाहिए:** Mask न लगा हो। पहले रद्द किया हुआ mask वापस आ जाता था।
- **Export:** नहीं
- **हाल:** emulator पर ठीक (27 दिसंबर 2026); phone पर जाँच बाक़ी (20:56 को install, 27 दिसंबर 2026)
- **Test:** `TimelineModelTest.cancelAfterAutosaveIsDirty`

## A20 · Video overlay काला न दिखे
- **समूह:** Emulator की जाँच में मिला (27 दिसंबर)
- **कहाँ:** Video overlay वाला project खोलना; Remove background से लौटना
- **पहले:** एक clip और एक video overlay
- **क़दम:**
  1. Project खोलें, बाहर जाएँ, फिर खोलें। चार-पाँच बार करें।
  2. Overlay पर Chroma key लगाकर Done दबाएँ, फिर Mask खोलें और बंद करें।
- **दिखना चाहिए:** Overlay हर बार दिखे। Emulator पर 6 में से 4 बार काला आता था, अब 6 में से 6 बार सही।
- **Export:** नहीं
- **हाल:** emulator पर ठीक (27 दिसंबर 2026); phone पर जाँच बाक़ी (20:56 को install, 27 दिसंबर 2026)
- **Test:** नहीं (Android का video हिस्सा)

## A21 · Export के रंग preview जैसे
- **समूह:** User का फ़ैसला (27 दिसंबर): export वैसा ही बने जैसा preview में है
- **कहाँ:** Export
- **पहले:** चेहरे वाली एक clip, बिना किसी filter के
- **क़दम:**
  1. Clip को export करें।
  2. बना हुआ video और preview साथ-साथ देखें।
  3. Clip पर Opacity 90% करके फिर export करें।
- **दिखना चाहिए:** Export के रंग preview जितने ही हों, ज़्यादा गहरे या चटक नहीं। Desktop export में किनारे गहरे न हों और दाने न दिखें।
- **Export:** हाँ
- **हाल:** phone पर जाँच बाक़ी (20:56 को install, 27 दिसंबर 2026)
- **Test:** नहीं (export नापकर देखा)

---

## A22 · Overlay वाला video नीचे के video के साथ चले
- **समूह:** User की शिकायत (27 दिसंबर): overlay अटक-अटक कर चलता है
- **कहाँ:** Editor का preview
- **पहले:** Main video, और उसी video का Cutout वाला overlay ठीक ऊपर
- **क़दम:**
  1. ▶ दबाकर 10 सेकंड चलाएँ।
  2. रोकें, playhead बीच में ले जाएँ और फिर चलाएँ।
  3. Overlay की speed 0.5x करके चलाएँ।
- **दिखना चाहिए:** आदमी एक ही दिखे, दो-दो नहीं। शुरू में ज़्यादा से ज़्यादा पल भर का फ़र्क़ हो, फिर दोनों साथ चलें।
- **Export:** नहीं (सिर्फ़ preview की गड़बड़ थी)
- **हाल:** phone पर जाँच बाक़ी (21:45 को install, 27 दिसंबर 2026)
- **Test:** `TogetherTest`; emulator पर गिनती वाले video से नापा

---

## A23 · Export में आधी-पारदर्शी परतें गहरी न हों
- **समूह:** 27 दिसंबर को मिला बग (export preview से अलग)
- **कहाँ:** Export
- **पहले:** Main video पर एक सफ़ेद या हल्के रंग का overlay
- **क़दम:**
  1. Overlay की Opacity 50% करें।
  2. दूसरी clip पर Dissolve या Fade white transition लगाएँ।
  3. एक Cutout वाला overlay भी जोड़ें।
  4. Export करके preview से मिलाएँ।
- **दिखना चाहिए:** Overlay उतना ही हल्का जितना preview में, गहरा नहीं। Transition के बीच में अँधेरा न आए, सफ़ेद चमक सफ़ेद रहे। Cutout के किनारे पर काली लकीर न हो।
- **Export:** हाँ
- **हाल:** emulator पर ठीक (27 दिसंबर 2026: transition की चमक नापी); phone पर जाँच बाक़ी (23:15 को install, 27 दिसंबर 2026)
- **Test:** नहीं (export नापकर देखा)

## A24 · पूरे frame के overlay पर भी text दिखे
- **समूह:** आपकी तस्वीर, 28 दिसंबर
- **कहाँ:** मुख्य पट्टी → Text
- **पहले:** ऐसा project जिसमें overlay पूरे frame को ढकता हो
- **क़दम:**
  1. Text → Add दबाएँ, "Your text" जुड़ेगा।
  2. ✓ Done करें, ▶ चलाएँ।
  3. नीचे की पट्टी में **Put behind (पीछे करें)** दबाएँ, फिर **Bring to front (ऊपर लाएँ)**।
- **दिखना चाहिए:** Text overlay के ऊपर। "पीछे करें" पर वह overlay के नीचे चला जाए (कटे हुए इंसान के पीछे लिखने के लिए), "ऊपर लाएँ" पर वापस।
- **Export:** तीनों हालत में preview जैसा।
- **हाल:** phone पर जाँच बाक़ी; emulator export और desktop export में ठीक
- **Test:** `PhoneTextTest.textOverOverlay`, `PhoneTextTest.splitText`

## A25 · जिस पर काम हो वही track सामने
- **समूह:** आपकी बात, 28 दिसंबर
- **कहाँ:** Timeline
- **पहले:** 3 overlay, एक गाना और एक text वाला project
- **क़दम:**
  1. Timeline को नीचे खिसकाकर Text जोड़ें।
  2. Captions खोलें, फिर Sound खोलें।
  3. कोई overlay चुनकर उसका popup खोलें।
- **दिखना चाहिए:** हर बार timeline ख़ुद ऊपर-नीचे खिसके और उसी चीज़ की पट्टी दिखे। Main video की पट्टी हमेशा नीचे रहे।
- **Export:** असर नहीं
- **हाल:** phone पर जाँच बाक़ी
- **Test:** `PhoneTextTest.textOverOverlay` (तस्वीर `v11-text-over`)

## A26 · Popup खुलने पर preview और timeline न हिलें
- **समूह:** Video "WhatsApp 10.29.37" और आपकी बात, 28 दिसंबर
- **कहाँ:** Editor के सारे popup
- **पहले:** 2 clips, एक overlay, एक text और एक गाने वाला project
- **क़दम:**
  1. Clip चुनकर Speed, Filters, Mask, Animation खोलें।
  2. Preview के नीचे वाली छोटी लाइन ऊपर खींचकर timeline को जगह दें, फिर वही popup खोलें।
  3. कुछ न चुना हो तब Overlay, Effects, Captions, Voiceover, BG, Ratio, Beats और More खोलें।
  4. Sticker खोलकर कोई sticker दबाएँ।
- **दिखना चाहिए:** Preview और ▶ की पट्टी ज़रा न हिलें। क़दम 1 में चुनी हुई track popup के ऊपर दिखे। क़दम 2 में timeline बिल्कुल न हिले। क़दम 3 में popup पूरी timeline के ऊपर आए। Stickers पूरी screen पर खुलें और दबाते ही sticker preview में चुना हुआ दिखे। हर popup में ✕, नाम और ✓ Done सबसे नीचे।
- **Export:** असर नहीं
- **हाल:** phone पर है (28 दिसंबर 14:24), आपकी जाँच बाक़ी
- **Test:** `PhoneMiniTest.popupLeavesTheTimelineAlone`, `PhoneMiniTest.choosersCoverTheTimeline`, `PhoneLayerTest.stickerWorks`

---

## B1 · खुली पट्टी
- **समूह:** आसान menu
- **कहाँ:** नीचे की पट्टी
- **पहले:** Video, photo, overlay, sticker और आवाज़ वाला project
- **क़दम:**
  1. हर चीज़ को बारी-बारी चुनें और पट्टी अंत तक खिसकाएँ।
  2. कोई popup खोलकर बंद करें।
- **दिखना चाहिए:** Edit, Look, Motion जैसे समूह नहीं, सारे tools सीधे। Popup के बाद पट्टी वहीं रहे।
- **Export:** नहीं
- **हाल:** जाँच बाक़ी
- **Test:** `PhoneShelfTest`, `PhoneMoreTest.clipBar`

## B2 · Graphs की नई चालें
- **समूह:** Demo video के options
- **कहाँ:** Clip → Keyframe, दो ◆ के बीच
- **पहले:** दो ◆ जिनके बीच जगह या नाप बदलता हो
- **क़दम:**
  1. Playhead दोनों ◆ के बीच रखें।
  2. Circular, Rebound in, Rebound out और Flow 1 से 4 बारी-बारी चुनकर चलाएँ।
- **दिखना चाहिए:** हर चाल का चित्र दिखे और हिलना उसी जैसा हो। Rebound थोड़ा आगे या पीछे जाकर लौटे।
- **Export:** एक चाल लगाकर देखें।
- **हाल:** जाँच बाक़ी
- **Test:** `MotionMaskTest.newGraphsHaveTheirShape`, `PhoneProTest.keyWorks`

## B3 · Mask पर ◆ keyframe
- **समूह:** Demo video के options
- **कहाँ:** Clip या overlay → Mask
- **पहले:** कोई clip चुनी हो
- **क़दम:**
  1. Filmstrip चुनें, Adjust → Size 0% करें और ऊपर player की पट्टी का पीला ◆ दबाएँ।
  2. Popup खुला रखकर timeline को आगे खिसकाएँ, Size 200% करें।
  3. दोनों ◆ के बीच जाएँ, Graphs tab में एक चाल चुनें और चलाएँ।
  4. Project save करके दोबारा खोलें।
- **दिखना चाहिए:** Clip की पट्टी पर ◆ दिखें और mask धीरे-धीरे खुले। दोबारा खोलने पर ◆ बने रहें।
- **Export:** ज़रूर देखें; Android पर यह अभी नहीं देखा गया।
- **हाल:** emulator पर ठीक (27 दिसंबर 2026: export नापा: mask तय चाल से खुला); phone पर जाँच बाक़ी
- **Test:** `MaskKeysTest`, `PhonePictureTest.maskOpens`

## B4 · Overlay ⇄ Main
- **समूह:** Demo video के options
- **कहाँ:** Clip → To overlay; Overlay → To main track
- **पहले:** कम से कम दो clip
- **क़दम:**
  1. एक clip पर To overlay दबाएँ।
  2. उसी overlay पर To main track दबाएँ।
  3. Undo दबाएँ।
  4. अकेली clip वाले project में To overlay दबाएँ।
- **दिखना चाहिए:** तस्वीर अपनी जगह से न हिले। एक Undo में एक क़दम वापस। अकेली clip पर message आए।
- **Export:** एक बार देखें।
- **हाल:** emulator पर ठीक (27 दिसंबर 2026: आना-जाना दोनों); phone पर जाँच बाक़ी
- **Test:** `LayersTest`, `PhoneLayersTest`

## B5 · Arrange layers
- **समूह:** Demo video के options
- **कहाँ:** Overlay या sticker → Arrange layers
- **पहले:** एक ही समय पर दो या ज़्यादा overlay
- **क़दम:**
  1. एक layer चुनें।
  2. To front, Forward, Backward और To back दबाएँ।
- **दिखना चाहिए:** Preview में क्रम तुरंत बदले, किसी का समय न बदले।
- **Export:** एक बार देखें।
- **हाल:** जाँच बाक़ी
- **Test:** `LayersTest.arrangeOrder`, `PhoneLayersTest.arrange`

## B6 · Effects की अपनी पट्टी
- **समूह:** Demo video के options
- **कहाँ:** कुछ चुना न हो → मुख्य पट्टी → Effects
- **पहले:** एक clip और उसके ऊपर एक overlay
- **क़दम:**
  1. Effects दबाकर कोई effect चुनें और Done दबाएँ।
  2. Timeline पर बैंगनी पट्टी को खिसकाएँ और किनारे से लंबा करें।
  3. नीचे "Applies to: Main" दबाकर All करें।
  4. उसी समय पर दूसरा effect जोड़ें।
  5. ✂ से effect की पट्टी काटें, फिर Undo करें।
- **दिखना चाहिए:** Effect सिर्फ़ अपनी पट्टी के समय पर लगे। Main में overlay न बदले, All में दोनों बदलें। दो effect साथ चलें।
- **Export:** ज़रूर देखें। Preview में पट्टी का असर Android 13 या नए पर ही दिखता है, export में सब पर।
- **हाल:** emulator पर ठीक (27 दिसंबर 2026: 34 effects का export); phone पर जाँच बाक़ी
- **Test:** `FxTrackTest`, `PhoneFxTest`

## B7 · Flash और beat वाले effects
- **समूह:** Demo video के options
- **कहाँ:** मुख्य पट्टी → Effects → "Flash & beat"; clip चुनकर Effects में भी
- **पहले:** एक clip
- **क़दम:**
  1. बारी-बारी चलाएँ: Black flash, White flash, Flash beat, Darken pulse, Strobe, Jitter, Earthquake, Ripple, Wiggle flicker, Zoom beat, Chromatic, Gentle sway।
  2. Speed / Intensity को 50% करके देखें।
- **दिखना चाहिए:** हर effect अपने नाम जैसा; किनारों पर काली पट्टी नहीं; 50% पर हल्का।
- **Export:** दो-तीन effects का देखें।
- **हाल:** emulator पर ठीक (27 दिसंबर 2026: 12 effects का export); phone पर जाँच बाक़ी
- **Test:** `FxShaderTest`, `PhoneFxTest.beatEffects`
- **ध्यान:** Strobe और Flash beat तेज़ चमकते हैं; रोशनी से परेशानी वाले लोगों को सावधान करें।

## B8 · Mask का छोटा popup
- **समूह:** आसान menu (user, 26 दिसंबर रात)
- **कहाँ:** Clip या overlay → Mask; Arrange layers भी
- **पहले:** एक clip और एक overlay
- **क़दम:**
  1. Mask खोलें। Shape और Adjust के बीच आएँ-जाएँ।
  2. Adjust में Size, Width, Feather, Corner radius, Rotation, X और Y बारी-बारी चुनकर ruler खिसकाएँ।
  3. Popup खुला रखकर timeline को बाएँ-दाएँ खिसकाएँ।
  4. Popup खुला रखकर clip का किनारा थोड़ा काटें, फिर mask बदलें।
- **दिखना चाहिए:** Preview बड़ा रहे, असली timeline popup के ऊपर दिखती और खिसकती रहे। काटा हुआ किनारा mask बदलने पर वापस न आए।
- **Export:** नहीं
- **हाल:** emulator पर ठीक (27 दिसंबर 2026); phone पर जाँच बाक़ी
- **Test:** `PhoneSheetTest.mask`, `PhonePictureTest.maskAmounts`

---

## B9 · Opacity, Volume, Speed, Adjust और Keyframe के छोटे popup
- **समूह:** आसान menu (user, 26 दिसंबर रात)
- **कहाँ:** Clip या overlay चुनें → Opacity / Volume / Speed / Adjust / Keyframe
- **पहले:** आवाज़ वाली दो video clip
- **क़दम:**
  1. पाँचों popup बारी-बारी खोलें। हर एक खुला रखकर timeline को बाएँ-दाएँ खिसकाएँ।
  2. Volume में Fade In चुनकर ruler खिसकाएँ, फिर Mute और Reset दबाएँ।
  3. Adjust में Contrast बदलें। उसके नाम के आगे "•" आना चाहिए। Apply to all चालू करें, फिर बंद करें।
  4. Speed में Normal, Preset और Curve तीनों चलाएँ।
  5. Keyframe में ＋ ◇ दबाएँ, timeline आगे खिसकाएँ, Scale बदलें, फिर Graphs में चाल चुनें। ◀ ▶ से ◆ के बीच जाएँ।
  6. Keyframe → Volume में timeline के अलग-अलग पल पर आवाज़ बदलें।
  7. Opacity या Volume खुला रखकर clip का किनारा काटें, फिर मान बदलें।
- **दिखना चाहिए:** Timeline कभी न ढके। Tab और Reset सबसे नीचे रहें। Volume tab में timeline पर आवाज़ के ◆ दिखें। काटा हुआ किनारा मान बदलने पर वापस न आए। ✕ से सब पहले जैसा।
- **Export:** हाँ, क़दम 5 और 6 के बाद
- **हाल:** emulator पर ठीक (27 दिसंबर 2026); phone पर जाँच बाक़ी
- **Test:** `PhoneSoundTest.trimWhileOpen`, `PhoneSoundTest.volume`, `PhoneSoundTest.speed`, `PhoneSheetTest.adjustAndOpacity`, `PhoneProTest.keyWorks`, `PhoneMiniTest`

---

## B10 · Filters, Effects, Animation और Transitions के छोटे popup
- **समूह:** आसान menu (user, 26 दिसंबर रात)
- **कहाँ:** Clip या overlay चुनें → Filters / Effects / Animation / Transitions; कुछ चुना न हो तो मुख्य पट्टी का Effects भी
- **पहले:** दो video clip
- **क़दम:**
  1. चारों popup बारी-बारी खोलें। तस्वीरों की क़तार बाएँ-दाएँ खिसकाएँ, फिर timeline भी खिसकाएँ।
  2. Filters में Warm चुनें, नीचे Intensity दबाकर ruler खिसकाएँ, फिर Reset दबाएँ।
  3. Effects में "Flash & beat" की क़तार आख़िर तक खिसकाकर Earthquake चुनें। फिर Speed / Intensity बदलें।
  4. Animation में In और Out अलग-अलग चुनें, फिर Combo चुनें।
  5. दूसरी clip पर Transitions में Dissolve चुनें, फिर Duration बदलें।
  6. Filters खुला रखकर timeline पर दूसरी clip दबाएँ।
  7. Animation खुला रखकर clip का किनारा काटें, फिर दूसरी animation चुनें।
- **दिखना चाहिए:** Timeline न ढके। हर animation का नाम दिखे। Intensity और Duration का tab कुछ चुनने पर ही आए। क़दम 6 में popup बंद हो और पहली clip का filter बना रहे। क़दम 7 में कटा किनारा वापस न आए।
- **Export:** नहीं (रूप वही, सिर्फ़ popup बदला)
- **हाल:** emulator पर ठीक (27 दिसंबर 2026: नाम कट रहे थे, ठीक किए); phone पर जाँच बाक़ी; नया app (20:56 को install, 27 दिसंबर 2026)
- **Test:** `PhoneSheetTest.filters`, `effects`, `animation`, `transitions`, `switchClipWhileOpen`; `PhoneFxTest`

---

## B11 · बाक़ी सब popup में timeline खुली
- **समूह:** आसान menu (user, 26 दिसंबर रात)
- **कहाँ:** मुख्य पट्टी के Text, Sound, Overlay, Sticker, Captions, Voiceover, BG, Ratio, Beats, More tools; clip के Titles, Reverse, Replace, Rearrange, Audio cleanup, Voice effects, Extract audio, Presets
- **पहले:** दो video clip, एक overlay, एक voiceover
- **क़दम:**
  1. हर popup बारी-बारी खोलें। हर एक खुला रखकर timeline को बाएँ-दाएँ खिसकाएँ।
  2. Overlay → Transform में Size, Rotation, Left / right और Up / down बदलें, फिर Mirror दबाएँ।
  3. Overlay → Mask में Circle चुनें और Feather बदलें।
  4. Voiceover खोलें। Record का गोल button बिना खिसकाए दिखना चाहिए। एक record करें।
  5. Text में लिखते समय (keyboard खुला) देखें कि text और preview दोनों दिखते हैं।
  6. Overlay खुला रखकर timeline पर main clip दबाएँ।
  7. Reverse खुला रखकर clip का किनारा काटें।
  8. कोई भी popup खुला रखकर timeline का Add दबाएँ और clip जोड़ें।
- **दिखना चाहिए:** Timeline हर popup के ऊपर दिखे। लंबा popup अपने अंदर ऊपर-नीचे खिसके। क़दम 6, 7 और 8 में popup का काम बचा रहे और popup बंद हो; काटा किनारा और नई clip बनी रहे।
- **Export:** नहीं
- **हाल:** emulator पर ठीक (27 दिसंबर 2026: keyboard खुला रहते भी); phone पर जाँच बाक़ी
- **Test:** `PhoneMiniTest.timelineStaysOpen`, `PhoneLayerTest`, `PhoneAudioTest`, `PhoneTextTest`, `PhoneProTest`

---

## B12 · Crop, Rotate और Remove background में clip की पट्टी
- **समूह:** आसान menu (user, 26 दिसंबर रात)
- **कहाँ:** Clip चुनें → Crop / Rotate / Remove background
- **पहले:** एक video clip
- **क़दम:**
  1. तीनों खोलें। तस्वीरों की पट्टी पर उँगली खिसकाएँ, फिर ▶ दबाएँ।
  2. Crop में 1:1 चुनें और ruler से zoom बदलें।
  3. Rotate में ruler से कोण 10° करें, फिर Auto-Level और Reset।
  4. Remove background → Chroma key में Intensity, Sensitivity और बाक़ी मान बारी-बारी बदलें।
- **दिखना चाहिए:** पट्टी के साथ preview चले। Popup छोटा रहे और तस्वीर बड़ी। Reset सबसे नीचे।
- **Export:** हाँ, Crop और Rotate के बाद एक बार
- **हाल:** emulator पर ठीक (27 दिसंबर 2026); phone पर जाँच बाक़ी
- **Test:** `PhoneSheetTest.crop`, `rotate`, `background`

---

## B13 · Film और noise के 12 effects
- **समूह:** नए effects (demo video सूची 5.1, 5.2)
- **कहाँ:** मुख्य पट्टी → Effects → Film & noise; या clip चुनकर Effects
- **पहले:** एक video clip जिसमें चेहरा और रोशनी साफ़ हो
- **क़दम:**
  1. बारी-बारी चुनें: Old footage, Fuzzy memory, Retro flicker, Vintage film, Noir noise, BW noise pulse, VHS noise, Video noise, Retro noise, Noise leak, Black noise, Jumpy film। हर एक पर ▶ चलाएँ।
  2. किसी एक पर Speed / Intensity 50% करें।
  3. एक effect clip के बीच में रखें और export करें।
- **दिखना चाहिए:** दाने और खरोंच चलते रहें, एक जगह जमे न रहें। VHS में पट्टी ऊपर से नीचे जाए। Jumpy film में तस्वीर ऊपर-नीचे कूदे। Export preview जैसा हो और effect सिर्फ़ अपने समय पर लगे।
- **Export:** हाँ
- **हाल:** emulator पर ठीक (27 दिसंबर 2026: 12 effects का export); phone पर जाँच बाक़ी; नया app (20:56 को install, 27 दिसंबर 2026)
- **Test:** `PhoneFxTest.filmEffects`, `FxShaderTest`, `scripts/fx_compare.py`

---

## B14 · Black & white के 10 effects
- **समूह:** नए effects (demo video सूची 5.3)
- **कहाँ:** मुख्य पट्टी → Effects → B&W; या clip चुनकर Effects
- **पहले:** B13 वाली clip
- **क़दम:**
  1. बारी-बारी चुनें: B&W classic, comic, sketch, electric, flash, VHS, error, brush, Trippy shadow, Retro cinema। हर एक पर ▶ चलाएँ।
  2. B&W error और Trippy shadow में तस्वीर के किनारे देखें।
  3. कोई एक लगाकर export करें।
- **दिखना चाहिए:** Comic में बिंदु, sketch में रेखाएँ, electric में काले पर चमकती रेखाएँ। किनारे पर काले टुकड़े न आएँ।
- **Export:** हाँ
- **हाल:** emulator पर ठीक (27 दिसंबर 2026: 10 effects का export); phone पर जाँच बाक़ी; नया app (20:56 को install, 27 दिसंबर 2026)
- **Test:** `PhoneFxTest.monoEffects`, `FxShaderTest`, `scripts/fx_compare.py`

---

## B15 · Blur के 7 नए effects
- **समूह:** नए effects (demo video सूची 5.4)
- **कहाँ:** मुख्य पट्टी → Effects → Blur; या clip चुनकर Effects
- **पहले:** चेहरे वाली एक clip
- **क़दम:**
  1. बारी-बारी चुनें: Chrome blur, Halo blur, Radial blur, Motion blur, Galaxy blur, Dynamic blur, Smoky focus। हर एक पर ▶ चलाएँ।
  2. कोई एक लगाकर export करें।
- **दिखना चाहिए:** Halo और Smoky focus में बीच साफ़, किनारे धुंधले। Dynamic blur हर आधे सेकंड पर धड़के। Preview अटके नहीं।
- **Export:** हाँ
- **हाल:** phone पर जाँच बाक़ी (20:56 को install, 27 दिसंबर 2026)
- **Test:** `PhoneFxTest.softAndLightEffects`, `FxShaderTest`, `scripts/fx_compare.py`

---

## B16 · रोशनी और धुंध के 14 नए effects
- **समूह:** नए effects (demo video सूची 5.7, 5.8)
- **कहाँ:** मुख्य पट्टी → Effects → Light; या clip चुनकर Effects
- **पहले:** B15 वाली clip
- **क़दम:**
  1. बारी-बारी चुनें: Orange leak, God rays, Delicate rays, Passing light, Light swipe, Light pulse, Backlight, Sun flare, Dreamy light, Light bokeh, Edge glow, Hazy noir, Dreamy clouds, Whiteout। हर एक पर ▶ चलाएँ।
  2. किसी एक पर Speed / Intensity 50% करें।
  3. कोई एक लगाकर export करें।
- **दिखना चाहिए:** किरणें और रोशनी धीरे-धीरे हिलें। Passing light और Light swipe बाएँ से दाएँ जाएँ। रोशनी में धारियाँ या खाने न दिखें।
- **Export:** हाँ
- **हाल:** phone पर जाँच बाक़ी (20:56 को install, 27 दिसंबर 2026)
- **Test:** `PhoneFxTest.softAndLightEffects`, `FxShaderTest`, `scripts/fx_compare.py`

---

## B17 · Custom: brush से background हटाना
- **समूह:** नया demo video (train); सूची 9; user की 27 दिसंबर की शिकायतें
- **कहाँ:** Clip या overlay चुनें → Remove background → Custom
- **पहले:** बच्चे वाली clip, और गाड़ी या train वाली एक clip
- **क़दम:**
  1. **Quick brush** से पूरे बच्चे पर मोटा-मोटा रंगें, किनारे से थोड़ा बाहर भी निकलने दें।
  2. उँगली तस्वीर के ऊपरी आधे में रखें, फिर निचले आधे में।
  3. **Object** चुनकर गाड़ी पर एक बार brush फेरें।
  4. **Quick erase** और **Erase** से थोड़ा हटाएँ, **Size** बदलें, ↶ दबाएँ।
  5. **🔍** से 2× और 4× करें, या दो उँगलियों से; किनारे पर बारीक brush करें।
  6. Brush रोककर 5 सेकंड रुकें, फिर **Done** दबाएँ और गिनें कितनी देर लगी।
  7. दोबारा खोलकर ▶ से पूरी clip देखें, फिर export।
- **दिखना चाहिए:** Quick brush में उँगली उठाते ही बाहर निकला रंग हट जाए और चुनाव चीज़ के असली किनारे पर बैठे; जो रंगा नहीं वह न चुने। इंसान के हाथ-पैर भी आएँ (AI Cutout एक बार चल चुका हो तो)। Object पूरी चीज़ ले। बड़ा preview हमेशा बाएँ: उँगली ऊपर हो तो नीचे, उँगली नीचे हो तो ऊपर; उसमें रंगा हिस्सा दिखे। Done पर कुछ ही सेकंड लगें।
- **Export:** हाँ
- **हाल:** phone पर जाँच बाक़ी (00:13 को install, 28 दिसंबर 2026) (28 दिसंबर: Quick brush नया)
- **Test:** `ObjectCutTest`, `PhoneBrushTest`

---

## B18 · खुलने वाली 16 animations और समय का ruler
- **समूह:** नए animations (नया demo video "step by step", सूची 6.4)
- **कहाँ:** Clip या overlay चुनें → Animation
- **पहले:** कोई भी clip
- **क़दम:**
  1. In में पहली छह (Fade, Zoom, चार दिशाएँ) के बाद की 16 चुनकर देखें: Step by step, Typing, Wave in, Zip strips, Rise strips, From the middle, Mixed strips, Blinds, Cross open, Eye open, Beam open, Soft circle, Triple wipe, Scrub, Diamond open, Door open।
  2. नीचे **Duration** दबाकर समय 3 सेकंड करें।
  3. Out में भी एक चुनें।
  4. Overlay पर भी यही करें, फिर export।
- **दिखना चाहिए:** तस्वीर हिले नहीं, हिस्सों में खुले। पहली बार चुनने पर समय 1.5 सेकंड हो।
- **Export:** हाँ
- **हाल:** phone पर जाँच बाक़ी (21:45 को install, 27 दिसंबर 2026)
- **Test:** `PhoneRevealTest`

---

## B19 · Template: Step by step reveal
- **समूह:** नया demo video "step by step"
- **कहाँ:** Home → Step by step reveal
- **पहले:** 2–3 फ़ोटो
- **क़दम:**
  1. Home पर template दबाएँ और फ़ोटो चुनें।
  2. Editor खुलने पर ▶ दबाएँ।
- **दिखना चाहिए:** हर फ़ोटो 5 सेकंड की हो और पट्टियों में खुले; तीन फ़ोटो पर तीन अलग चाल।
- **Export:** हाँ
- **हाल:** phone पर जाँच बाक़ी (21:45 को install, 27 दिसंबर 2026)
- **Test:** `ReelAdapterTest.stepByStepSurvivesRoundTrip`

---

## B20 · धुआँ, Unfold और रोशनी वाली 21 animations
- **समूह:** नए animations (सूची 6.3, 6.5, 6.6)
- **कहाँ:** Clip चुनें → Animation → In या Out
- **पहले:** कोई भी clip
- **क़दम:**
  1. धुआँ: Smoke, Inky smoke, Ink drop, Mist spread, Through clouds।
  2. Unfold: Unfold, Unfold down, Corner peel, Hankie, Prism, Cube open, Floppy, Paper।
  3. रोशनी: Flash shake, Electric sweep, Blurry flicker, Retro fade, Radiant flash, Sunset flare, Lens focus, Fragment।
  4. Duration बदलें और एक export करें।
  5. Overlay चुनकर Animation खोलें।
- **दिखना चाहिए:** हर एक अंत में असली तस्वीर पर रुके। Overlay पर धुआँ वाली 5 मिलें; Unfold और रोशनी वाली 16 सिर्फ़ main video पर।
- **Export:** हाँ
- **हाल:** phone पर जाँच बाक़ी (22:16 को install, 27 दिसंबर 2026)
- **Test:** `PhoneRevealTest`, `FxShaderTest.openingEndsAtThePlainPicture`, `scripts/fx_compare.py opening`

---

## B21 · Slice और Flash के 21 transitions
- **समूह:** नए transitions (सूची 7.2, 7.3)
- **कहाँ:** दूसरी clip चुनें → Transitions → Slice या Flash
- **पहले:** दो clip, रंग अलग-अलग
- **क़दम:**
  1. **Slice** tab: Slice zoom, Three slices, Triplet, Slice by slice, Slanted split, Beam, Split flow, Slice flash, Flash slice, Photo frame।
  2. **Flash** tab: White strobe, Shake & flash, Jitter, Vibration, Snap back, Quick dazzle, Pull down, Clap, Glass cutting, Twist & flash, Pinwheel।
  3. Duration 1 सेकंड करके दो-तीन दोबारा देखें, फिर export।
- **दिखना चाहिए:** पहली clip शुरू में पूरी हो और अंत में पूरी तरह हट जाए।
- **Export:** हाँ
- **हाल:** phone पर जाँच बाक़ी (23:15 को install, 27 दिसंबर 2026)
- **Test:** `TransitionsTest`, `PhoneRevealTest.joinFrames`, `scripts/fx_compare.py joins`

---

## B22 · AI Cutout पहले से तेज़
- **समूह:** रफ़्तार
- **कहाँ:** Clip चुनें → Remove background → Cutout
- **पहले:** 10 सेकंड की clip जिस पर पहले Cutout न लगाया हो
- **क़दम:**
  1. Cutout दबाएँ और पूरा होने तक का समय देखें।
- **दिखना चाहिए:** इंसान पहले जैसा कटे; समय पहले से कम लगे।
- **Export:** नहीं
- **हाल:** phone पर जाँच बाक़ी (23:15 को install, 27 दिसंबर 2026)
- **Test:** नहीं (AI Cutout emulator पर नहीं चलता)

---

## B23 · Stroke: कटी चीज़ के चारों ओर outline
- **समूह:** नया option (सूची 9.2)
- **कहाँ:** Clip या overlay चुनें → Remove background → Cutout; या Custom → नीचे **Stroke**
- **पहले:** इंसान वाली एक clip, और Custom के लिए कोई चीज़
- **क़दम:**
  1. Cutout लगाएँ। नीचे Straight, Solid, Offset, Dotted बारी-बारी चुनें।
  2. रंग बदलें; रंगों की क़तार के अंत में #hex भी लिखकर देखें।
  3. **Size** और **Opacity** के ruler खिसकाएँ।
  4. ▶ दबाकर देखें, फिर Done और export।
  5. Custom में brush करके **Stroke** दबाएँ और यही दोहराएँ।
  6. दोबारा खोलकर Stroke में None चुनें।
- **दिखना चाहिए:** लकीर चीज़ के साथ चले। Solid और Straight सटकर, Offset थोड़ी दूर, Dotted बिंदुओं में। तस्वीर के कटे किनारे पर लकीर न बने। None पर सिर्फ़ outline हटे, cutout रहे।
- **Export:** हाँ
- **हाल:** phone पर जाँच बाक़ी (23:55 को install, 27 दिसंबर 2026)
- **Test:** `PhoneStrokeTest`, `scripts/fx_compare.py stroke`

---

## B24 · 16 नए filters
- **समूह:** नए filters (सूची 8.3)
- **कहाँ:** Clip या overlay चुनें → Filters
- **पहले:** चेहरे वाली एक clip
- **क़दम:**
  1. All, Red, Warm, Cool, B&W, Vintage, Vivid, Cinematic tab देखें।
  2. नए लगाएँ: Red, Dark crimson, Cyan red, Red lips, Golden, Sunset, Backlight, Film, Retro print, Matte, Soft olive, Lavender, Teal orange, Moonlight, Noir, Candy।
  3. Intensity 50% करें।
  4. Overlay पर भी एक लगाएँ और export करें।
- **दिखना चाहिए:** हर filter का रंग अलग हो, चेहरा पहचान में रहे। Intensity 0% पर असली तस्वीर दिखे।
- **Export:** हाँ
- **हाल:** phone पर जाँच बाक़ी (09:27 को install, 28 दिसंबर 2026)
- **Test:** `PhoneColorTest`, `scripts/fx_compare.py color`

---

## B25 · Adjust में Brilliance, Clarity और HSL
- **समूह:** नए options (सूची 8.2)
- **कहाँ:** Clip चुनें → Adjust
- **पहले:** रंग-बिरंगी एक clip
- **क़दम:**
  1. **Brilliance** और **Clarity** को 50 और -50 करके देखें।
  2. नीचे **HSL** दबाएँ। लाल चुनकर Hue, Saturation और Lightness बदलें।
  3. नीला चुनकर Saturation -100 करें।
  4. **Reset** दबाएँ, फिर Adjust tab पर लौटें।
  5. कुछ बदलाव रखकर export करें।
- **दिखना चाहिए:** HSL में सिर्फ़ चुना रंग बदले, सफ़ेद-काला-slaty वैसे ही रहें। बदले हुए रंग के नीचे बिंदु दिखे। HSL का Reset Clarity को न छुए। ruler पूरा दिखे।
- **Export:** हाँ
- **हाल:** phone पर जाँच बाक़ी (09:27 को install, 28 दिसंबर 2026)
- **Test:** `PhoneColorTest`, `scripts/fx_compare.py color`

## B26 · हाथ से beat जोड़ना और हटाना
- **समूह:** Demo video 4, 6, 16, 24, 29
- **कहाँ:** मुख्य पट्टी → Beats, या गाने की पट्टी चुनकर → Beats
- **पहले:** एक गाना जुड़ा हो
- **क़दम:**
  1. ▶ चलाकर ताल पर **＋ Add beat** दबाते जाएँ।
  2. Playhead किसी पीले बिंदु पर लाएँ: बटन **− Delete beat** बने, दबाएँ।
  3. **Auto-generate** बंद-चालू करें, Light → Intense का ruler खिसकाएँ।
  4. ↺ दबाएँ।
  5. ✓ करके गाने को खिसकाएँ और बीच से काटें (✂)।
- **दिखना चाहिए:** जोड़े beat बिंदु बनकर दिखें। Auto बंद हो तो सिर्फ़ हाथ वाले बचें। गाना खिसकाने और काटने पर beat साथ चलें। ↺ से सब पहले जैसा। Project बंद करके खोलने पर भी वही रहें।
- **Export:** असर नहीं (beat सिर्फ़ काटने में मदद करते हैं)
- **हाल:** phone पर जाँच बाक़ी
- **Test:** `HandBeatsTest`, `PhoneProTest.handBeats`

## B27 · Motion blur: Blend, Direction, Times
- **समूह:** Demo video 21
- **कहाँ:** Clip चुनें → Motion blur
- **पहले:** ऐसा video जिसमें कुछ तेज़ चल रहा हो; दो clips हों
- **क़दम:**
  1. Blur 50 करें और ▶ चलाएँ (रुके video पर असर अक्सर नहीं दिखता)।
  2. Blend बढ़ाएँ।
  3. **More** में Direction: Both, Forward, Back और Times: 1×, 2×, 4×, 6× बदलकर देखें।
  4. दोनों clips पर अलग मान रखकर पूरा project चलाएँ।
- **दिखना चाहिए:** हिलती चीज़ अपनी चाल की दिशा में लहराए, पीछे की रुकी चीज़ साफ़ रहे। Blend से असली तस्वीर मिले। Clip बदलने पर screen काली न हो और video न अटके।
- **Export:** preview जैसा
- **हाल:** phone पर जाँच बाक़ी; emulator पर preview और export ठीक। **Phone पर clip बदलते समय ज़रूर देखें** (emulator पर वहाँ उसके अपने decoder की दिक़्क़त थी)
- **Test:** `PhoneColorTest.motionBlur`

## B28 · Text के सारे option नीचे की bar में
- **समूह:** आपकी बात, 28 दिसंबर
- **कहाँ:** Timeline पर text की पट्टी दबाएँ
- **पहले:** कोई text जुड़ा हो
- **क़दम:**
  1. Text की पट्टी दबाएँ।
  2. Style, Font, Template, Art, Animation एक-एक करके खोलें और Done करें (पूरी जाँच: B62 से B64)।
  3. Preview पर text को खींचें, कोने से बड़ा करें।
  4. Playhead बीच में लाकर ऊपर वाला ✂ दबाएँ।
  5. तैरती छोटी पट्टी से copy, फिर हटाएँ दबाएँ।
- **दिखना चाहिए:** Popup अपने आप न खुले और main clip select न हो; text पर पीला border आए। हर बटन एक ही popup को अपने tab पर खोले। ✂ से text दो टुकड़ों में बँटे। एक clip में कई text हों तो पट्टी दोबारा दबाने पर अगला चुना जाए।
- **Export:** बदला रूप वही
- **हाल:** phone पर जाँच बाक़ी
- **Test:** `PhoneTextTest.textOverOverlay`, `PhoneTextTest.splitText`

## B29 · Collage
- **समूह:** Demo video 15
- **कहाँ:** Home → Collage, या मुख्य पट्टी → Collage
- **पहले:** gallery में 4 video या photo
- **क़दम:**
  1. Collage दबाकर 4 चीज़ें चुनें।
  2. Layout में हर खाँचा देखें।
  3. Shape में 1:1 और 16:9 चुनें।
  4. Spacing घटाएँ-बढ़ाएँ, **⇄ Swap** दबाएँ।
  5. ✓ करके ▶ चलाएँ।
- **दिखना चाहिए:** सब चीज़ें एक साथ चलें और अपने खाँचे में रहें। सब उतनी देर चलें जितनी सबसे छोटी है। आवाज़ सिर्फ़ पहली की आए। Grid के बाहर की जगह का रंग BG से बदले। ✕ पर project पहले जैसा।
- **Export:** preview जैसा
- **हाल:** phone पर जाँच बाक़ी; emulator पर preview और export ठीक
- **Test:** `PhoneCollageTest`

## B30 · Sound: phone के अपने गाने
- **समूह:** आपकी भेजी तस्वीर, 28 दिसंबर
- **कहाँ:** मुख्य पट्टी → Sound
- **पहले:** phone में कुछ गाने हों
- **क़दम:**
  1. Sound खोलें, **मेरे गाने दिखाएँ** दबाकर अनुमति दें।
  2. खोज में किसी गाने का नाम लिखें।
  3. गाने पर दबाएँ (सुनें), फिर **Add** दबाएँ।
  4. Sound effects, Video से और Record tab देखें।
- **दिखना चाहिए:** लगभग पूरी screen की सूची: ऊपर खोज, फिर tabs, फिर हर गाना अपने समय के साथ, नए सबसे ऊपर। Add करते ही popup बंद हो और गाना timeline पर चुना हुआ मिले। अनुमति न दें तो "Files और Downloads" से चुनना चलता रहे।
- **Export:** गाना सुनाई दे
- **हाल:** phone पर है (28 दिसंबर 14:24), आपकी जाँच बाक़ी; emulator पर अनुमति, सूची, सुनना और जोड़ना ठीक
- **Test:** `PhoneAudioTest.yourMusic`, `PhoneAudioTest.addEffect`

## B31 · Draw: हाथ से बनाना
- **समूह:** Video "WhatsApp 10.29.37"
- **कहाँ:** मुख्य पट्टी → Draw
- **पहले:** कोई भी project
- **क़दम:**
  1. Draw खोलकर preview पर उँगली से अपना नाम लिखें।
  2. हर brush, Pattern और Shapes आज़माएँ; रंग, dropper, color wheel, Size, Opacity बदलें।
  3. Eraser, ↶, ↷ और 🗑 दबाएँ।
  4. ✓ Done करके ▶ चलाएँ।
  5. Drawing चुनकर Animation में Draw on, Draw back, Wipe, Blur wipe, Combo में Draw loop और Duration बदलें।
  6. **Edit drawing** से कुछ और जोड़ें। Drawing को खिसकाएँ, बड़ा करें, ✂ से काटें, Duplicate करें।
- **दिखना चाहिए:** उँगली के पास बड़ा दिखाने वाला चौकोर आए और उँगली से दूर रहे। Done के बाद लिखाई उसी क्रम में बनती हुई चले जिसमें लिखी थी। Edit के बाद drawing अपनी जगह और size पर रहे।
- **Export:** preview जैसा
- **हाल:** phone पर है (28 दिसंबर 14:24), आपकी जाँच बाक़ी; emulator पर बनाना ठीक, phone और desktop export एक जैसे
- **Test:** `PhoneDrawTest`

## B32 · Draw: लिखाई के अंदर से video
- **समूह:** Video "WhatsApp 10.29.37"
- **कहाँ:** Draw → Video inside
- **पहले:** कोई भी project
- **क़दम:**
  1. Draw में मोटा brush लेकर कुछ लिखें और पूरा frame रंग दें।
  2. **Video inside** दबाएँ, ✓ करके ▶ चलाएँ।
- **दिखना चाहिए:** Screen काली हो और सिर्फ़ लिखाई के अंदर video दिखे। लिखाई बनती जाए, video खुलता जाए, आख़िर में पूरा video आ जाए।
- **Export:** preview जैसा
- **हाल:** phone पर है (28 दिसंबर 14:24), आपकी जाँच बाक़ी; phone और desktop export एक जैसे
- **Test:** `PhoneDrawTest.insideAndCancel`

## B33 · Text अपनी पट्टी पर
- **समूह:** Demo video 8, 15, 17, 19
- **कहाँ:** Timeline की text वाली पट्टी
- **पहले:** दो clips वाला project
- **क़दम:**
  1. Text जोड़ें, ✓ करें।
  2. Text का टुकड़ा दबाकर रखें और दूसरी clip तक खिसकाएँ।
  3. उसके दाएँ और बाएँ किनारे खींचकर लंबाई बदलें।
  4. Playhead बीच में लाकर ✂ दबाएँ।
  5. उसी समय पर एक और text जोड़ें, फिर एक को ऊपर या नीचे वाली पट्टी पर खींचें।
  6. कोई पुराना project खोलें और उसके text पर दबाएँ।
- **दिखना चाहिए:** Text दो clips के जोड़ पर टूटे बिना चले। एक साथ दो text हों तो अलग-अलग पट्टी पर दिखें। पुराने project के text दबाते ही अलग टुकड़े बनें, दिखना और समय वही रहे।
- **Export:** preview जैसा
- **हाल:** phone पर है (28 दिसंबर 14:24), आपकी जाँच बाक़ी
- **Test:** `PhoneTextTest.ownTrack`, `PhoneTextTest.oldTextMoves`, `PhoneTextTest.wordsAndEnding`

## B34 · Overlay और text का video के अंत से आगे जाना
- **समूह:** Demo video 7, 14, 17
- **कहाँ:** Timeline पर overlay या text का दायाँ किनारा
- **पहले:** main video 5 सेकंड का, एक overlay उससे लंबा
- **क़दम:**
  1. Overlay का दायाँ किनारा main video के अंत से आगे तक खींचें।
  2. ▶ चलाकर अंत तक देखें।
  3. Overlay को वापस छोटा करें।
- **दिखना चाहिए:** Main video के पीछे अपने आप काला हिस्सा जुड़े और पूरा video उतना लंबा हो। छोटा करते ही वह हिस्सा हट जाए।
- **Export:** अंत तक वही
- **हाल:** phone पर है (28 दिसंबर 14:24), आपकी जाँच बाक़ी
- **Test:** `PhoneTextTest.overlayPastTheEnd`, `PhoneTextTest.wordsAndEnding`, `ReelAdapterTest.wordsSurviveTheFile`

## B35 · खुलने वाली animation के पीछे background
- **समूह:** दोबारा जाँच, 28 दिसंबर
- **कहाँ:** BG, फिर Clip → Animation
- **पहले:** एक clip
- **क़दम:**
  1. BG में कोई रंग चुनें।
  2. Clip पर Animation में Step by step या Wipe right लगाएँ।
  3. Export करें। फिर BG में blur और तस्वीर के साथ दोहराएँ।
- **दिखना चाहिए:** जहाँ clip अभी नहीं खुली वहाँ चुना हुआ background, काला नहीं।
- **Export:** preview जैसा।
- **हाल:** phone पर है (28 दिसंबर 14:24), आपकी जाँच बाक़ी
- **Test:** emulator और desktop export का मिलान

## B36 · रंग या blur वाले background पर export का रुकना
- **समूह:** दोबारा जाँच, 28 दिसंबर
- **कहाँ:** BG, फिर Export
- **पहले:** एक clip
- **क़दम:**
  1. BG में कोई रंग चुनें।
  2. Clip को Transform से छोटा करके एक तरफ़ खिसकाएँ (या Crop करें)।
  3. Export करें।
  4. BG में blur चुनकर दोहराएँ।
- **दिखना चाहिए:** Export पूरा हो, "Video frame processing error" न आए।
- **Export:** clip के चारों ओर चुना हुआ रंग या blur, preview जैसा
- **हाल:** phone पर है (28 दिसंबर 14:24), आपकी जाँच बाक़ी
- **Test:** emulator और desktop export का मिलान

## B37 · Effects, Animation और Transitions में खोज
- **समूह:** Demo video 11, 14, 19, 23, 25, 27, 29
- **कहाँ:** तीनों popup में सबसे बाएँ 🔍
- **पहले:** दो clips वाला project
- **क़दम:**
  1. Clip चुनें, Effects खोलें, 🔍 दबाएँ और `quake` लिखें।
  2. नतीजे पर दबाएँ।
  3. ✕ से खोज बंद करें।
  4. Animation में `smoke` और clips के जोड़ पर Transitions में `flash` लिखकर यही दोहराएँ।
  5. कुछ ऐसा लिखें जो है ही नहीं, जैसे `zzz`।
- **दिखना चाहिए:** Keyboard खुला रहने पर भी नतीजों की तस्वीर और नाम दिखें। चुनते ही keyboard बंद हो और असर दिखे। अपनी भाषा, English नाम और समूह के नाम, तीनों से मिले। न मिले तो "Nothing found"।
- **Export:** चुना हुआ असर, preview जैसा
- **हाल:** phone पर है (28 दिसंबर 15:12), आपकी जाँच बाक़ी
- **Test:** `PhoneFindTest.findEffect`, `findAnimation`, `findTransition`, `matching`

## B38 · Animation के समूह
- **समूह:** Demo video 11, 23, 29
- **कहाँ:** Clip → Animation
- **पहले:** एक clip
- **क़दम:**
  1. ऊपर की पट्टी में Trending, Basic, Spin & shake, Strips, Mask, Smoke, Unfold, Light & glitch पर बारी-बारी दबाएँ।
  2. किसी एक को लगाकर ✓ करें और Animation दोबारा खोलें।
  3. यही overlay पर करें।
- **दिखना चाहिए:** हर समूह में उसी तरह की animations हों, और दोबारा खोलने पर चुनी हुई सामने रहे। Overlay पर भी सारे समूह हों।
- **Export:** चुनी हुई animation
- **हाल:** phone पर है (28 दिसंबर 15:12), आपकी जाँच बाक़ी
- **Test:** `PhoneFindTest.animationGroups`

## B39 · Velocity
- **समूह:** Demo video 3, 4, 21
- **कहाँ:** Clip → Speed → Velocity
- **पहले:** 3 सेकंड से लंबी video clip
- **क़दम:**
  1. Flash hit दबाएँ और ▶ चलाएँ।
  2. दूसरे रूप भी दबाकर देखें।
  3. ✓ करें और timeline पर बैंगनी टुकड़े देखें।
  4. एक टुकड़े को खिसकाएँ या हटाएँ।
  5. Speed दोबारा खोलकर Reset दबाएँ।
- **दिखना चाहिए:** Video तेज़ होकर अचानक धीमा हो, और उसी पल चमक या zoom का झटका आए। Popup में पीली रेखाएँ झटकों की जगह दिखाएँ। Reset पर speed और झटके दोनों हटें; जो टुकड़ा आपने ख़ुद खिसकाया वह रहे।
- **Export:** preview जैसा
- **हाल:** phone पर है (28 दिसंबर 15:12), आपकी जाँच बाक़ी
- **Test:** `PhoneFindTest.velocityModel`, `velocityPopup`; emulator और desktop export का मिलान

## B40 · Speed का बड़ा Curve ग्राफ़
- **समूह:** आपकी 28 दिसंबर की तस्वीर, demo video 4
- **कहाँ:** Clip → Speed → Curve
- **पहले:** एक video clip
- **क़दम:**
  1. कोई बिंदु पकड़कर ऊपर और नीचे खींचें।
  2. बीच की ख़ाली जगह दबाएँ।
  3. बीच का बिंदु चुनकर Remove दबाएँ।
  4. ＋ Add point दबाएँ।
  5. Normal पर लौटें।
- **दिखना चाहिए:** ग्राफ़ पर 10x, 1x, 0.1x की रेखाएँ, पकड़े बिंदु की खड़ी सफ़ेद रेखा, ऊपर उसकी speed और "पहले → अब" की लंबाई। Add point नीली रेखा (playhead) पर बिंदु जोड़े। Normal पर popup फिर छोटा हो।
- **Export:** वही speed
- **हाल:** phone पर है (28 दिसंबर 15:12), आपकी जाँच बाक़ी
- **Test:** `PhoneFindTest.curveGraph`

## B41 · Smooth: Off / Faster / Better quality
- **समूह:** आपकी 28 दिसंबर की तस्वीर, demo video 4, 21
- **कहाँ:** Clip → Speed
- **पहले:** चलती चीज़ वाली video clip
- **क़दम:**
  1. Speed 0.5x करें।
  2. Faster दबाएँ, बनने दें और चलाकर देखें।
  3. Better quality दबाएँ और फ़र्क़ देखें।
  4. Off दबाएँ।
- **दिखना चाहिए:** Faster जल्दी बने, पर तेज़ हरकत पर हल्की परछाईं आ सकती है। Better quality में ज़्यादा समय लगे और हरकत साफ़ रहे। Off पर असली clip लौटे। 1x या उससे तेज़ clip पर पहले धीमी करने का संदेश आए।
- **Export:** चुनी हुई quality
- **हाल:** phone पर है (28 दिसंबर 15:12), आपकी जाँच बाक़ी
- **Test:** `PhoneSoundTest.speed`; emulator पर दोनों से file बनाकर देखी

## B42 · ✕ और Done की पक्की जगह
- **समूह:** पूरे app का नियम, 28 दिसंबर
- **कहाँ:** हर popup, पूरा परदा और dialog
- **पहले:** दो clips, एक overlay, एक text
- **क़दम:**
  1. Timeline से Speed, Filters, Effects, Animation, Text, Captions, BG, Beats जैसे popup खोलें।
  2. Sound, Sticker, Crop और Remove background खोलें।
  3. Project हटाने, नाम बदलने या "बदलाव सहेजें?" वाला dialog खोलें।
  4. Reverse या Smooth लगाकर चलते काम की screen देखें।
- **दिखना चाहिए:** क़दम 1: ✕ ऊपर बाएँ, Done ऊपर दाएँ। क़दम 2: दोनों सबसे नीचे। क़दम 3 और 4: ✕ का icon नहीं, नाम वाले बटन (Cancel आदि) नीचे दाएँ।
- **Export:** असर नहीं
- **हाल:** phone पर है (28 दिसंबर 16:13), आपकी जाँच बाक़ी
- **Test:** `PhoneMiniTest.closeAndDoneStayPut`, `DialogRuleTest`

## B43 · 35 नए effects
- **समूह:** Demo video 5, 8, 14, 19, 25, 29
- **कहाँ:** Effects → Cut & zoom, Decor, Frames & 3D
- **पहले:** एक video clip
- **क़दम:**
  1. नीचे की पट्टी से Effects खोलें और तीनों नए समूह देखें।
  2. Butterflies लगाएँ और ▶ चलाएँ। फिर popup में दूसरे effects दबाकर देखें।
  3. Music player, CD playback, 3D wall और Water reflection देखें।
  4. Cinematic में Heat imprint, Astral, Technicolor, Sunset; Light में Reflected light, Figure glare; Film & noise में Silent film; B&W में Chalky sketch देखें।
  5. Speed / Intensity कम करके देखें।
  6. दो effects एक साथ लगाकर export करें।
- **दिखना चाहिए:** बड़े popup में tiles grid में दिखें। चुनते ही popup छोटा हो और timeline पर बैंगनी टुकड़ा बने। हर effect चलता हुआ दिखे।
- **Export:** preview जैसा
- **हाल:** phone पर है (28 दिसंबर 16:13), आपकी जाँच बाक़ी
- **Test:** `PhoneFxTest.extraShelves`, `FxShaderTest`, `scripts/fx_extra_compare.py`

## B44 · 21 नई animations
- **समूह:** Demo video 11, 19, 21, 23, 29
- **कहाँ:** Clip → Animation → Mask, Smoke, Unfold, Light & glitch
- **पहले:** एक clip
- **क़दम:**
  1. In में Heart petals लगाएँ और ▶ चलाएँ।
  2. Smoke में Curse lifted, Smoke develop, Smoke diffuse, Sakura memory देखें।
  3. Unfold में Zoom flip, Fold, Dimension, Bouncy unfold देखें।
  4. Out में Light & glitch से Pale out या Lights dim लगाएँ, In वाली भी रहने दें।
  5. Duration बदलें और export करें।
- **दिखना चाहिए:** हर animation अंत में बिल्कुल असली तस्वीर पर रुके। In और Out दोनों साथ चलें।
- **Export:** preview जैसा
- **हाल:** phone पर है (28 दिसंबर 17:08), आपकी जाँच बाक़ी
- **Test:** `PhoneFindTest.newLooks`, `FxShaderTest.openingEndsAtThePlainPicture`, `scripts/fx_extra_compare.py`

## B45 · 6 नए transitions
- **समूह:** Demo video 27
- **कहाँ:** दो clips के बीच का निशान → Transitions → Slice, Flash
- **पहले:** दो clips
- **क़दम:**
  1. Slice में Shot लगाएँ और चलाएँ।
  2. Flash में Heatwave flash, Blurry shock, Dazzle blur, Blur focus, Matte snapshot देखें।
  3. Duration बदलें और export करें।
- **दिखना चाहिए:** कट से पहले और बाद में असर एक ही लहर की तरह चले, बीच में झटका न लगे।
- **Export:** preview जैसा
- **हाल:** phone पर है (28 दिसंबर 17:08), आपकी जाँच बाक़ी
- **Test:** `FxShaderTest.blurJoins`, `PhoneFindTest.newLooks`

## B46 · 9 नए filters और Filters में खोज
- **समूह:** Demo video 25
- **कहाँ:** Clip → Filters
- **पहले:** एक clip
- **क़दम:**
  1. 🔍 दबाकर `ren` लिखें और Renoir लगाएँ।
  2. Warm में Golden night, Cool में Blue sky और Night light, Vintage में Burnt coffee, Vivid में Neon fire, Glam, Light boost देखें।
  3. Intensity कम करके देखें और export करें।
- **दिखना चाहिए:** नाम से filter मिले और तुरंत लगे।
- **Export:** phone और desktop दोनों preview जैसे
- **हाल:** phone पर है (28 दिसंबर 17:08), आपकी जाँच बाक़ी
- **Test:** `PhoneColorTest`, `PhoneFindTest.newLooks`

## B47 · Desktop export के सही रंग
- **समूह:** दोबारा जाँच, 28 दिसंबर
- **कहाँ:** Desktop app का export
- **पहले:** एक JPEG photo और एक phone से बना video, दोनों project में
- **क़दम:**
  1. बिना कुछ बदले export करें और असली photo से मिलाएँ।
  2. गाढ़ा filter (Neon fire या Crimson) लगाकर export करें और preview से मिलाएँ।
  3. BG में तस्वीर लगाकर export करें और किसी दूसरे player में खोलें।
- **दिखना चाहिए:** Export न गहरा हो, न रंग खिसके। Background में तस्वीर हो तब भी हर player में रंग सही रहें।
- **Export:** preview जैसा
- **हाल:** तैयार (phone पर install की ज़रूरत नहीं)
- **Test:** `scripts/colour_check.py`

## B48 · Overlay पर सारी animations और पीछे background
- **समूह:** Templates की तैयारी, 28 दिसंबर
- **कहाँ:** Overlay → Animation; BG
- **पहले:** एक clip, उस पर photo, video और sticker के overlay
- **क़दम:**
  1. Photo overlay पर Unfold → Fold, video overlay पर Mask → Heart petals, sticker पर Unfold → Floppy लगाएँ।
  2. किसी एक की Background remove करके भी animation देखें।
  3. BG में रंग चुनें और main clip पर Unfold → Cube open लगाएँ।
  4. ▶ चलाएँ, फिर export करें।
- **दिखना चाहिए:** Animation overlay के अपने आकार में चले, आसपास ख़ाली जगह साफ़ रहे। Main clip के पीछे चुना हुआ रंग दिखे, काला नहीं।
- **Export:** preview जैसा
- **हाल:** phone में है, जाँच बाक़ी
- **Test:** `PhoneFindTest.overlayAnimations`, `FxShaderTest.openingEndsAtThePlainPicture`, `scripts/fx_extra_compare.py`

## B49 · Trending edits (12 तैयार रूप)
- **समूह:** Templates, 28 दिसंबर
- **कहाँ:** Home → 🔥 Trending edits
- **पहले:** Phone में 3–4 फ़ोटो (एक चौड़ी, बाक़ी खड़ी) और 2 वीडियो
- **क़दम:**
  1. Trending edits खोलें। हर card चलता हुआ दिखे।
  2. Shards दबाएँ, 3 फ़ोटो चुनें। Editor खुलने दें, ▶ चलाएँ।
  3. यही Diagonal split, Cinematic bars, Photo strips, Sky bands, Blocks, Double exposure और Bride beat पर करें।
  4. Beat flash, Velocity, Golden glow और Black bars में एक वीडियो भी चुनें।
  5. Editor में Undo दबाएँ, फिर Redo।
  6. Cinematic bars में लिखे शब्द को दबाकर अपना नाम लिखें। एक टुकड़े (overlay) को चुनकर हटाएँ।
  7. दो रूप export करें।
  8. एक साधारण project में सिर्फ़ फ़ोटो डालकर ▶ चलाएँ।
- **दिखना चाहिए:** अगली तस्वीर टुकड़ों में आए और कट पर ज़रा भी न कूदे, चौड़ी फ़ोटो में भी। Undo पर सादी तस्वीरें, Redo पर सजा रूप। शब्द टुकड़ों के ऊपर दिखे। फ़ोटो बदलते पल काली झलक या 🎬 न आए।
- **Export:** preview जैसा
- **हाल:** phone में है, जाँच बाक़ी
- **Test:** `PhoneLooksTest`, `ReelAdapterTest.looksSurviveRoundTrip`

## B50 · Desktop export में समय न खिसके
- **समूह:** Export, 28 दिसंबर
- **कहाँ:** Desktop app → Export
- **पहले:** 15 या ज़्यादा छोटी clips, साथ में गाना या voiceover
- **क़दम:**
  1. Export करें।
  2. Video के आख़िरी हिस्से में कट, effect और आवाज़ का मेल देखें।
  3. Overlay पर Mask और Animation → Unfold साथ लगाकर भी export करें।
- **दिखना चाहिए:** आख़िर तक कट और आवाज़ उसी पल पर हों जहाँ preview में हैं। Mask + animation वाला export बिना रुके बने।
- **Export:** यही जाँच है
- **हाल:** चालू है (desktop का exporter सीधे बदला है)
- **Test:** हाथ से: phone और desktop export के 52 पल मिलाए

## B51 · Trending edits: इंसान वाले 10, नाम लिखना, Building drop
- **समूह:** Templates, 28 दिसंबर
- **कहाँ:** Home → 🔥 Trending edits → Person cut out
- **पहले:** 3 फ़ोटो जिनमें इंसान साफ़ दिखे, और एक ऐसा video
- **क़दम:**
  1. Someone behind चुनें, 3 फ़ोटो लें (पहली आपकी)। Background हटने का इंतज़ार करें, फिर ▶।
  2. यही Hero title, Song words, Cutout pop, Double me, Photo wall, Red ribbon, Text behind you, Cut-out transition, Only you पर करें।
  3. Text behind you में एक video चुनें।
  4. किसी लिखे शब्द को दबाकर अपना लंबा शब्द लिखें।
  5. Photos → Write your name चुनें, उँगली से नाम लिखें, Done, ▶।
  6. Photos → Building drop चुनें: पहली फ़ोटो ख़ाली जगह की, दूसरी इमारत की।
  7. दो रूप export करें।
- **दिखना चाहिए:** इंसान अपने आप अलग हो, चारों ओर सफ़ेद लकीर। शब्द frame से बाहर न जाए। नाम के अंदर video चले, फिर पूरा खुले। इमारत नीचे से ऊपर जुड़े।
- **Export:** preview जैसा
- **हाल:** phone में है, जाँच बाक़ी
- **Test:** `PhoneLooksTest`, `LooksFileTest` से बना नमूना दोनों export में मिलाया

## B52 · Collage: templates और blocks
- **समूह:** Collage, 28 दिसंबर
- **कहाँ:** नीचे की पट्टी → Collage
- **पहले:** Project में 2–3 फ़ोटो; एक बार ख़ाली project से भी
- **क़दम:**
  1. Collage दबाएँ। 5 वाला चिप, फिर कोई template चुनें।
  2. Preview का कोई block दबाएँ, 2 चीज़ें चुनें, Done।
  3. तीसरा block दबाएँ: पहली 2 चुनी दिखें। 3 और चुनें, Done।
  4. भरा हुआ block दबाएँ और दूसरी चीज़ चुनें।
  5. Shape, Spacing और Swap बदलें। छोटा template चुनें, फिर बड़ा।
  6. Done, फिर Undo। ख़ाली project में भी यही करें।
- **दिखना चाहिए:** Template चुनते ही वही ख़ाली grid। चुनी चीज़ें अपने block में। भरा block बदलने पर बाक़ी न हिलें। Undo एक ही बार में सब वापस।
- **Export:** preview जैसा; ख़ाली छोड़ा block काला
- **हाल:** phone में है, जाँच बाक़ी
- **Test:** `PhoneCollageTest`

## B53 · हर picker में "इस project की media"
- **समूह:** Media, 28 दिसंबर
- **कहाँ:** Timeline का + Add, Overlay → Add, Replace, Collage का block
- **पहले:** Project में 2–3 फ़ोटो या video
- **क़दम:**
  1. + Add दबाएँ, project की 2 चीज़ें चुनें, Done।
  2. फिर + Add → Phone से चुनें, नई फ़ोटो लें।
  3. Clip चुनकर Replace दबाएँ, project की कोई चीज़ चुनें।
  4. Overlay जोड़ें। हर जगह एक बार Cancel और Back भी दबाएँ।
- **दिखना चाहिए:** पूरे screen पर project की सारी फ़ोटो/video, चुनने पर नंबर। नया project ख़ाली हो तो सीधे phone का picker खुले।
- **Export:** लागू नहीं
- **हाल:** phone में है, जाँच बाक़ी
- **Test:** `PhoneCollageTest.projectMediaInEveryPicker`

## B54 · Opacity popup और keyframe
- **समूह:** Editor log से, 28 दिसंबर
- **कहाँ:** Main clip → Opacity; Overlay → Opacity
- **पहले:** एक clip और एक overlay
- **क़दम:**
  1. दोनों का Opacity popup खोलकर मिलाएँ।
  2. Main clip पर 0%, 50%, 100% वाले बटन दबाएँ।
  3. ◆ लगाकर शुरू में 0% और बीच में 100% करें, ▶ चलाएँ। Overlay पर भी यही।
  4. Overlay को video के अंत से थोड़ा आगे ले जाकर export करें।
- **दिखना चाहिए:** दोनों popup एक जैसे, ◆ दोनों में। Keyframe पर opacity हमेशा 100% तक जाए। Export की लंबाई timeline जितनी।
- **Export:** fade और बदलता आकार साथ हों तो desktop export में भी आकार बदले
- **हाल:** phone में है, जाँच बाक़ी
- **Test:** `PhoneOpacityTest`, `ReelSpecTest`, `scripts/key_size_check.py`

## B55 · Desktop export: सारे transitions और fade
- **समूह:** Export, 28 दिसंबर
- **कहाँ:** Desktop app → Export
- **पहले:** 5–6 clips, हर कट पर अलग transition: Whip pan, Light burst, Tunnel zoom, Camera, Film burn, Pixels
- **क़दम:**
  1. वही project phone और desktop दोनों से export करें।
  2. हर कट को धीरे चलाकर मिलाएँ, ख़ासकर कट से ठीक पहले वाला पल।
  3. किसी clip और overlay पर Animation → Fade लगाकर भी मिलाएँ।
- **दिखना चाहिए:** दोनों में हर transition एक जैसा, कट पर कोई झटका या सादा frame नहीं।
- **Export:** यही जाँच है
- **हाल:** चालू है (desktop का exporter सीधे बदला है)
- **Test:** `JoinFramesTest` + `scripts/join_compare.py`, `scripts/fade_check.py`

## B56 · Collage के box में animation बाहर न फैले
- **समूह:** Collage, 28 दिसंबर
- **कहाँ:** Collage का कोई box → Animation
- **पहले:** 5 box वाला collage
- **क़दम:**
  1. किसी box पर Flash shake लगाएँ, ▶ चलाएँ। फिर Lens focus।
  2. यही पहले box (सबसे नीचे वाली main पट्टी) पर करें।
  3. Unfold → Fold और Mask → Heart petals भी देखें।
  4. Export करें।
- **दिखना चाहिए:** Animation उसी box के अंदर चले। बाक़ी box और काली जगह जैसी की तैसी, किनारे के रंग न खिंचें।
- **Export:** preview जैसा
- **हाल:** phone पर है (29 दिसंबर 00:13), आपकी जाँच बाक़ी
- **Test:** `PhoneCollageTest.animationStaysInTheBlock`

## B57 · Body effects overlay पर भी
- **समूह:** Effects, 28 दिसंबर
- **कहाँ:** Overlay चुनें → Effects → Body Effects
- **पहले:** एक clip, उस पर इंसान वाली फ़ोटो और इंसान वाला video, दोनों overlay
- **क़दम:**
  1. फ़ोटो overlay पर Body Outline Glow लगाएँ। पहली बार इंसान ढूँढने का इंतज़ार करें।
  2. बाक़ी पाँचों body effects बदलकर देखें।
  3. किसी की Background हटाकर भी यही करें।
  4. Video overlay पर लगाएँ, ▶ चलाएँ।
  5. Body effect वाली main clip को To overlay करें।
  6. Sticker पर लगाकर देखें। Export करें।
- **दिखना चाहिए:** Effect इंसान के चारों ओर, overlay के अपने box में। "सिर्फ़ main track पर" वाला संदेश न आए। Sticker पर इंसान वाली फ़ोटो चुनने का संदेश आए।
- **Export:** preview जैसा
- **हाल:** phone पर है (29 दिसंबर 00:13), आपकी जाँच बाक़ी
- **Test:** `PhoneFxTest.bodyOnOverlay`

## B58 · Premium effects
- **समूह:** Effects, 29 दिसंबर
- **कहाँ:** Effects → Add → Open & close, Zoom, Shake, Energy, Sparkles, Glitch, Light, Blur, Retro, Cinematic, Flash & beat, Frames & 3D (अलग "Premium" tab नहीं है)
- **पहले:** इंसान वाली एक फ़ोटो या video, 4 second
- **क़दम:**
  1. Open & close खोलें। नए effects की tile के कोने में सुनहरा ताज दिखे, और tile चलती रहे।
  2. हर समूह से 3–4 effect लगाएँ, ▶ चलाएँ। Adjust से असर घटाएँ-बढ़ाएँ।
  3. Open & close: "Circle Open" शुरू में खुले, "Circle Close" clip या effect की पट्टी के अंत में बंद हो।
  4. खोज में "heart" या "fire" लिखें।
  5. एक साथ दो effect की पट्टी लगाएँ। Export करें।
- **दिखना चाहिए:** Effect तुरंत लगे, कोई ताला या भुगतान न माँगे (अभी सब खुले हैं)। पुराने effects पर ताज न हो।
- **Export:** preview जैसा
- **हाल:** phone पर है (29 दिसंबर 09:20), आपकी जाँच बाक़ी
- **Test:** `ProShaderTest` (हर effect), `PhoneFxTest.premium`, `scripts/pro_compare.py`
- **पूरी सूची:** [premium-effects.md](premium-effects.md)

## B59 · Pen mask: बिंदु रखकर अपना आकार
- **समूह:** Mask, 29 दिसंबर
- **कहाँ:** Clip या overlay चुनें → Mask → Pen
- **पहले:** एक फ़ोटो जिसमें इमारत या कोई साफ़ चीज़ हो
- **क़दम:**
  1. चीज़ के किनारे पर एक-एक करके बिंदु दबाएँ। बिंदु रखते समय पूरी तस्वीर दिखती रहे।
  2. पहले बिंदु पर दबाएँ (या "Close shape")। आकार बंद हो और बाहर का हिस्सा हट जाए।
  3. बिंदु खींचें। रेखा पर दबाकर नया बिंदु जोड़ें। बिंदु चुनकर "Delete point"।
  4. Adjust में Feather, Corner radius, Rotation। ऊपर Invert।
  5. Player की पट्टी का ◆ दबाएँ, timeline आगे खिसकाएँ, mask खिसकाएँ, ▶ चलाएँ।
  6. यही overlay पर। Export करें।
- **दिखना चाहिए:** आकार वहीं रहे जहाँ बिंदु रखे थे। 3 से कम बिंदु पर Done दबाएँ तो mask न लगे।
- **Export:** preview जैसा
- **हाल:** phone पर है (29 दिसंबर 09:20), आपकी जाँच बाक़ी
- **Test:** `PhonePictureTest.penMask`, `MotionMaskTest.penMask`

## B60 · Effect overlay और Collage के block पर
- **समूह:** Effects, 29 दिसंबर
- **कहाँ:** Collage का कोई block या overlay चुनें → Effects
- **पहले:** 5 block वाला collage: फ़ोटो, video, और एक फ़ोटो जिसकी background हटी हो
- **क़दम:**
  1. एक-एक block पर अलग effect लगाएँ: Corner Zoom, Heat Map, Neon Hearts, Circle Open, VHS।
  2. ▶ चलाएँ। फिर पहले block (main) पर भी लगाएँ।
  3. Export करें।
- **दिखना चाहिए:** हर effect play में दिखे और अपने block के अंदर ही रहे। खुलने वाले effect में block के पीछे की चीज़ दिखे।
- **Export:** preview जैसा
- **हाल:** phone पर है (29 दिसंबर 11:45), आपकी जाँच बाक़ी
- **Test:** `PhoneFxTest.effectOnOverlay`

## B61 · Effects का मोड
- **समूह:** Effects, 29 दिसंबर (user की recording जैसी चाल)
- **कहाँ:** कुछ चुना न हो → नीचे के main menu में Effects
- **पहले:** एक video, एक overlay, एक text
- **क़दम:**
  1. Effects दबाएँ। Timeline में सिर्फ़ main video रहे; नीचे ⌄, Add, Replace, Applies to, Adjust।
  2. Add दबाएँ। Popup पूरी timeline के ऊपर चढ़े, preview और ▶ न हिलें। Tiles ऊपर-नीचे खिसकें।
  3. कोई effect दबाएँ: अपने आप चलकर दिखे। Done: पट्टी main के नीचे चुनी हुई, playhead वहीं जहाँ से शुरू किया था।
  4. छोटी पट्टी से बायाँ काटना, दो टुकड़े, दायाँ काटना, copy और हटाना।
  5. Applies to: छोटा popup, timeline दिखती रहे; All चुनें।
  6. ⌄ दबाएँ या back करें: पूरी timeline वापस।
- **दिखना चाहिए:** Main menu पहले जैसा। Popup खुला हो तो ऊपर सिर्फ़ ▶ (और जहाँ काम का हो वहाँ ◆)।
- **हाल:** phone पर है (29 दिसंबर 11:45), आपकी जाँच बाक़ी
- **Test:** `PhoneFxTest.effectsMode`

## B62 · Text का मोड और एक popup
- **समूह:** Text, 29 दिसंबर (user की 12 recordings जैसी चाल)
- **कहाँ:** कुछ चुना न हो → नीचे के main menu में Text
- **पहले:** एक video (6 second से लंबा)
- **क़दम:**
  1. Text दबाएँ। Timeline में सिर्फ़ main video और text की पट्टियाँ रहें; नीचे ⌄, Add, Captions।
  2. Add दबाएँ। Popup और keyboard खुले, "Your text" चुना हुआ हो; सीधे लिखें, वही बदले।
  3. ऊपर के tab दबाएँ: Style, Font, Template, Art, Animation। Keyboard बंद हो, लिखने का खाना हर tab में ऊपर रहे।
  4. Template में "Title + Line" दबाएँ: चलकर दिखे, दो text बनें। लिखने के खाने के पास ⇅ दबाएँ: दूसरी पंक्ति लिखने को मिले।
  5. Done दबाएँ: popup बंद, text शुरू से एक बार चले, अंत पर रुके और दिखता रहे; पट्टी चुनी रहे।
  6. छोटी तैरती पट्टी से क्रम, बायाँ काटना, दो टुकड़े, दायाँ काटना, copy, हटाना।
  7. नीचे Edit text, Style, Font, Template, Art, Animation एक-एक दबाएँ: हर बार popup उसी tab पर खुले।
  8. ✕ दबाएँ: popup खुलने से पहले का हाल वापस। Back दो बार: पहले चुनाव हटे, फिर पूरी timeline वापस।
- **दिखना चाहिए:** Popup में ऊपर ✕ बाएँ, Done दाएँ। पूरे popup का काम एक ही Undo से वापस हो।
- **Export:** preview जैसा
- **हाल:** phone पर है (29 दिसंबर 13:10), आपकी जाँच बाक़ी
- **Test:** `PhoneTextTest.flow`, `tabs`, `lines`, `cancel`, `manyRows`

## B63 · Text का Style: तैयार रूप, रंग, किनारा, background, छाया
- **समूह:** Text → Style
- **कहाँ:** चुना हुआ text → Style
- **पहले:** एक text
- **क़दम:**
  1. ऊपर की "A" वाली क़तार से 25 रूप एक-एक लगाएँ; सबसे पहला सादा करता है।
  2. Text: रंग, दो रंग वाली पट्टियाँ, Uppercase / Lowercase / Title Case, B, I, U, Font size, Opacity।
  3. Dropper दबाएँ, preview पर उँगली खिसकाएँ: text वही रंग ले। Dropper दोबारा दबाएँ: बंद।
  4. रंगीन गोला दबाएँ: रंग का चौकोर खुले। रंग चुनें, "Save color" दबाएँ, Done। वह रंग क़तार में सबसे आगे दिखे, app बंद करके खोलने पर भी। ✕ से पुराना रंग लौटे।
  5. Border: रंग, Thickness, Opacity; ⊘ से हटे। Opacity आधी करने पर किनारा हर जगह एक जैसा हल्का हो।
  6. Background: रंग, 5 आकार, Radius, Opacity, Width और Height अलग-अलग।
  7. Shadow: रंग, Distance, Blur, Angle, Opacity। Glow: रंग, Strength।
  8. "Apply to all text" चालू करें: सब text का रूप एक जैसा, जगह और शब्द अपने-अपने।
- **Export:** preview जैसा (रंग, किनारा और छाया मिलाएँ)
- **हाल:** phone पर है (29 दिसंबर 13:10), आपकी जाँच बाक़ी
- **Test:** `PhoneTextTest.style`, `colours`, `TextLookTest.taiyarRoop`

## B64 · Text की दूरी, मोड़ और 10 जगह
- **समूह:** Text → Style → Align, Position
- **पहले:** दो पंक्ति वाला text, एक हिन्दी और एक English
- **क़दम:**
  1. Align: बाएँ, बीच, दाएँ, justify।
  2. Letter gap बढ़ाएँ और घटाएँ: अक्षर दूर / पास हों, मात्रा अपने अक्षर के साथ रहे।
  3. Line gap बदलें: पंक्तियाँ दूर / पास हों, background भी साथ बढ़े।
  4. Curve बदलें, फिर Letter gap: मुड़े हुए text में भी दूरी लगे।
  5. Position: नौ जगह दबाएँ; text किनारे से थोड़ा अंदर रहे। Free से अपनी पुरानी जगह लौटे।
- **Export:** दूरी और मोड़ preview जैसे
- **हाल:** phone पर है (29 दिसंबर 13:10), आपकी जाँच बाक़ी
- **Test:** `PhoneTextTest.style`, `TextLookTest.nayeHisse`

## B65 · Back दबाने पर पहले popup बंद हो
- **समूह:** आपकी बात, 29 दिसंबर (Sound और Sticker पर गड़बड़)
- **कहाँ:** Editor का कोई भी popup
- **पहले:** एक project जिसमें video, overlay और एक गाना हो
- **क़दम:**
  1. Sound खोलें, phone का Back दबाएँ। Popup बंद हो, editor वहीं रहे।
  2. यही Sticker, Overlay, Collage, Draw, Captions, Voiceover, BG, Ratio, Tracks, Beats, More tools पर करें।
  3. Clip चुनकर Speed, Filters, Mask, Keyframe जैसे popup पर; overlay और गाना चुनकर भी।
  4. Text → Add → लिखें → Back: पहले keyboard बंद हो, फिर popup, फिर text का मोड।
  5. कुछ न खुला हो तब Back: पिछली screen पर जाए।
- **दिखना चाहिए:** Back = ✕, यानी popup का बदलाव वापस। Tracks, More tools और Overlay बंद होने पर main menu लौटे (पहले अपने आप एक clip चुनी रह जाती थी)।
- **हाल:** जाँच बाक़ी (29 दिसंबर 2026, 15:15 पर install)
- **Test:** `PhoneBackTest` (54 popup), emulator पर main menu के 12

## B66 · Text का Art: सजे हुए अक्षर
- **समूह:** Text, 29 दिसंबर
- **कहाँ:** Text → Add → Art
- **पहले:** एक text, एक हिन्दी और एक English
- **क़दम:**
  1. Art खोलें। 14 समूह दिखें, हर डब्बे में आपका अपना शब्द और ताज।
  2. Trending, India, Neon, Horror से दो-दो लगाएँ; ऊपर-नीचे खिसकाएँ।
  3. Font बदलें: Art बना रहे। Style में रंग बदलें: Art हट जाए और सादा रंग लगे।
  4. ⊘ दबाएँ: सादा text।
  5. Style → Align में Letter gap और Curve बदलें: Art के साथ भी चलें।
  6. Animation में Typewriter लगाकर चलाएँ।
- **दिखना चाहिए:** ताज वाले सब रूप अभी खुले हैं।
- **Export:** preview जैसा
- **हाल:** जाँच बाक़ी (29 दिसंबर 2026, 15:15 पर install)
- **Test:** `TextLookTest.artSoochi`, `PhoneTextTest.tabs`, `LooksFileTest` का `arts.json` (phone और desktop export में फ़र्क़ 2.7 तक)

## B67 · आवाज़ का Fade बटन
- **समूह:** दोहराव हटाना, 29 दिसंबर
- **कहाँ:** गाना चुनें → Fade
- **क़दम:** Volume दबाएँ, बंद करें, फिर Fade दबाएँ।
- **दिखना चाहिए:** Volume सीधे Volume पर खुले, Fade सीधे Fade In पर (पहले दोनों Volume पर खुलते थे)।
- **हाल:** जाँच बाक़ी (29 दिसंबर 2026, 15:15 पर install)
- **Test:** `PhoneBackTest.fadeOpensOnFade`

## B68 · Text के Template
- **समूह:** Text, 29 दिसंबर
- **कहाँ:** Text → Add → Template (या More tools → Titles)
- **पहले:** एक clip वाला project
- **क़दम:**
  1. Template खोलें। 32 समूह दिखें (Trending, Basic, Title, Subtitle, Lower thirds, Social media, India, Festival…), हर डब्बे में template चलता हुआ।
  2. Trending में "TODAY'S / HEADLINES" चुनें: preview पर दोनों पंक्तियाँ और पट्टियाँ आएँ, एक बार चलकर text दिखते हुए रुके।
  3. ऊपर लिखें; ⇅ दबाकर दूसरी पंक्ति पर जाएँ (या preview पर वह पंक्ति दबाएँ) और उसे भी बदलें। लंबा नाम लिखने पर पट्टी ख़ुद लंबी हो।
  4. दूसरा template चुनें: आपके लिखे शब्द बने रहें।
  5. India, Festival, Lower thirds, Neon से एक-एक लगाएँ।
  6. 🔍 दबाकर "diwali" लिखें।
  7. ⊘ दबाएँ: सादा text। ✕ दबाएँ: सब पहले जैसा।
- **दिखना चाहिए:** ताज वाले सब templates अभी खुले हैं। सूची उँगली से हल्की खिसके।
- **Export:** preview जैसा, पट्टी और अक्षरों की चाल समेत
- **हाल:** जाँच बाक़ी (29 दिसंबर 2026, 15:15 पर install)
- **Test:** `TextTemplateTest`, `PhoneTextTest.lines`, `PhoneTextTest.search`, `TemplateSheetTest` (सबकी तस्वीर), `LooksFileTest` का `tpls.json` (226 templates, phone और desktop export में फ़र्क़ 2.0 तक)

## B69 · Template की सारी पंक्तियाँ साथ
- **समूह:** Text, 29 दिसंबर
- **कहाँ:** Timeline और preview, template लगा हुआ text
- **पहले:** दो पंक्ति वाला template, Done दबा हुआ
- **क़दम:**
  1. Timeline देखें: दो पंक्तियों की एक ही पट्टी, नाम "पहली · दूसरी"।
  2. Preview पर खींचें, कोने से बड़ा करें, गोले से घुमाएँ।
  3. पट्टी खिसकाएँ, किनारे से छोटी करें।
  4. तैरती पट्टी से बीच में काटें, नक़ल बनाएँ, हटाएँ।
  5. "Put behind" दबाएँ (एक overlay भी हो)।
  6. Undo दबाएँ; project बंद करके दोबारा खोलें।
- **दिखना चाहिए:** हर काम सारी पंक्तियों पर साथ हो, उनके बीच की दूरी न बिगड़े। दोबारा खोलने पर भी एक ही पट्टी।
- **Export:** preview जैसा
- **हाल:** जाँच बाक़ी (29 दिसंबर 2026, 15:15 पर install)
- **Test:** `TextTemplateTest.saath`, `PhoneTextTest.lines`

## B70 · Text की नई animations (अक्षर-अक्षर)
- **समूह:** Text, 29 दिसंबर
- **कहाँ:** Text → Animation → In / Out / Loop
- **पहले:** एक text
- **क़दम:**
  1. In खोलें: 32 चाल, हर डब्बे में असली चाल चलती हुई।
  2. Letters drop, Letters flip, Shuffle, Words up, Wipe लगाएँ।
  3. Out में Letters spin, Loop में Letter wave और Heartbeat लगाएँ।
  4. नीचे Duration बदलें।
  5. हिन्दी text पर भी लगाएँ।
- **दिखना चाहिए:** हिन्दी की मात्रा और जुड़े अक्षर साथ चलें, अलग न हों।
- **Export:** preview जैसा
- **हाल:** जाँच बाक़ी (29 दिसंबर 2026, 15:15 पर install)
- **Test:** `TextTemplateTest.harAksharApniJagah`, `TextLookTest.samay`

## B71 · 442 नए Transitions
- **समूह:** Transitions, 29 दिसंबर
- **कहाँ:** Timeline पर दो clip के बीच का जोड़ → Transitions
- **पहले:** दो clip वाला project
- **क़दम:**
  1. जोड़ दबाएँ: popup पूरी timeline के ऊपर खुले, डब्बों में आपकी ही दोनों clip पर transition चलता दिखे।
  2. 29 समूह देखें (Trending, Basic, Slice … India, Christmas, Horror)। पुराने सब अपने समूह में सबसे पहले हों, नए पर ताज।
  3. Warp Zoom In, Paper Tear, Heart Layers, Tricolour Wipe, Fire Devour, Cube Right लगाएँ और चलाएँ।
  4. 🔍 में "diwali" और "paper" लिखें।
  5. Duration बदलें; "Apply to all" चालू करें।
- **दिखना चाहिए:** शुरू में पूरी पहली clip, अंत में पूरी दूसरी; बीच में झटका या काला frame नहीं।
- **Export:** preview जैसा
- **हाल:** जाँच बाक़ी (29 दिसंबर 2026, 16:23 पर install)
- **Test:** `JoinShaderTest` (हर एक), `PhoneSheetTest.transitions`, `scripts/joinpro_compare.py` (preview और desktop), `lk.py … jpro` (phone और desktop export)

## B72 · 301 नए Filters और एक popup
- **समूह:** Filters, 29 दिसंबर
- **कहाँ:** Clip या overlay → Filters (या Adjust)
- **पहले:** दो clip वाला project
- **क़दम:**
  1. Filters खोलें: ऊपर Filters, Presets, Adjust तीन tab; 26 समूह; पुराने filter अपने समूह में, नए पर ताज।
  2. Warm में "Golden" चुनें; नीचे Intensity सीधे वहीं से कम करें।
  3. Adjust tab पर जाएँ, Contrast बढ़ाएँ; Presets tab देखें; वापस Filters पर आएँ: सब बना रहे।
  4. Preview पर "Compare" दबाए रखें: पहले जैसी clip दिखे; छोड़ें तो नई।
  5. Done, फिर Undo एक बार: सारा बदलाव एक साथ हटे।
  6. फिर से खोलकर कुछ बदलें और ✕ दबाएँ: सब पहले जैसा।
  7. "Apply to all" से सारी clip पर लगाएँ।
- **दिखना चाहिए:** popup पूरी timeline के ऊपर, चुना हुआ समूह ख़ुद खुले।
- **Export:** preview जैसा
- **हाल:** जाँच बाक़ी (29 दिसंबर 2026, 16:23 पर install)
- **Test:** `PhoneSheetTest.lookTabs`, `filters`, `newFilters`

## B73 · Preview पर text: खुलकर बड़ा, एक गोला, चिपकना
- **समूह:** Text, 29 दिसंबर (आपका 3:23 वाला video)
- **कहाँ:** Text चुनकर preview पर
- **क़दम:**
  1. दो उँगली से text बड़ा करते जाएँ: frame से बाहर तक जाए, रुके नहीं।
  2. दाएँ-नीचे का गोला (⤡) खींचें: साथ में बड़ा भी हो और घूमे भी।
  3. धीरे से बीच में लाएँ: बीच की पतली रेखा दिखे और text चिपके; किनारे पर भी।
  4. थोड़ा तिरछा करके सीधा करें: सीधे कोण पर चिपके।
  5. ✕ दबाएँ: text हटे; Undo से लौटे। Popup बंद हो तो ✎ दिखे, दबाने पर लिखना खुले।
- **Export:** बड़ा किया text export में भी उतना ही बड़ा
- **हाल:** जाँच बाक़ी (29 दिसंबर 2026, 16:23 पर install)
- **Test:** `PhoneTextTest.stage`, `handles`

## B74 · रंग का dropper: text छिपे नहीं
- **समूह:** Text और Draw, 29 दिसंबर (आपका 3:27 वाला video)
- **कहाँ:** Text → Style → रंग की पंक्ति में dropper; Draw → dropper
- **क़दम:**
  1. Text पर कोई filter लगी clip हो। Dropper दबाएँ: text वैसा ही दिखता रहे, रंग न बदले।
  2. Preview पर उँगली रखकर खिसकाएँ: गोला उँगली के साथ चले और text का रंग उसी समय बदले।
  3. Done दबाएँ।
  4. यही Draw में करें: बना हुआ चित्र दिखता रहे।
- **दिखना चाहिए:** रंग वही उठे जो परदे पर दिखता है (filter के बाद वाला)।
- **हाल:** जाँच बाक़ी (29 दिसंबर 2026, 16:23 पर install)
- **Test:** `PhoneTextTest.dropper`

## B75 · Filters और Adjust की अपनी पट्टी
- **समूह:** Filters, 29 दिसंबर
- **कहाँ:** नीचे Effects → toolbar में Filters या Adjust
- **पहले:** दो-तीन clip और एक overlay वाला project
- **क़दम:**
  1. Effects दबाएँ। कुछ न चुना हो तो toolbar में Add, Filters, Adjust दिखें।
  2. Filters दबाकर कोई filter चुनें: playhead से उस clip के अंत तक हरे-नीले रंग की पट्टी बने (कम से कम 3 second)।
  3. उसी popup में Adjust tab से Contrast बढ़ाएँ: नई पट्टी न बने, नाम में "+ Adjust" जुड़े। Done, फिर एक Undo में सब हटे।
  4. पट्टी को दबाकर खिसकाएँ, किनारे से लंबी करें ताकि दो clip के ऊपर से गुज़रे।
  5. तैरती पट्टी से काटें, नक़ल बनाएँ, हटाएँ।
  6. "Applies to" से All चुनें: overlay और text का रंग भी बदले; Main पर सिर्फ़ main video का।
  7. Effect की पट्टी भी जोड़ें: वह अलग (बैंगनी) पंक्ति में रहे।
  8. Popup खोलकर कुछ न चुनें और Done दबाएँ: ख़ाली पट्टी न बने।
  9. Project बंद करके दोबारा खोलें: पट्टी वैसी ही रहे।
- **दिखना चाहिए:** रंग सिर्फ़ पट्टी के समय तक बदले; clip पर अलग से लगाया filter बना रहे।
- **Export:** preview जैसा
- **हाल:** phone पर है (29 दिसंबर, 16:56)
- **Test:** `PhoneFxTest.lookStrip`, `lookShows`, `FxTrackTest.rangWaliPatti`, `ReelAdapterTest.rangKiPattiBachtiHai`, `lk.py … strip` (phone और desktop export में फ़र्क़ 1.8 तक)

## B76 · Preview में खिसकाने के सुझाव
- **समूह:** Preview, 29 दिसंबर
- **कहाँ:** Preview पर चुनी हुई चीज़ को उँगली से खींचना
- **पहले:** एक clip, एक overlay, एक sticker और एक text
- **क़दम:**
  1. Main clip चुनकर दो उँगली से छोटी करें, फिर एक उँगली से खिसकाएँ: वह कहीं भी जाए, पतला चौखटा साथ चले।
  2. Clip को बीच के पास लाएँ: चिपके, हल्का कंपन हो, और frame के ऊपर-नीचे (या दाएँ-बाएँ) छोटे आसमानी निशान आएँ।
  3. Clip का किनारा frame के किनारे के पास लाएँ: चिपके और उस पूरे किनारे पर आसमानी रेखा आए। चारों तरफ़ करें।
  4. खींचते रहें: वह आसानी से छूट भी जाए।
  5. यही overlay, sticker, drawing, text और keyframe वाली clip पर करें।
  6. कोई popup खोलें: चौखटा clip पर ही रहे।
- **दिखना चाहिए:** चुनी चीज़ का चौखटा हर जगह एक जैसा पतला; एक बार खींचना = एक Undo।
- **Export:** preview जैसी जगह
- **हाल:** phone पर है (29 दिसंबर, 17:38)
- **Test:** `PhoneProTest.dragSnapsToEdges`, `pinchKeyed`; `lk.py … moved` (phone और desktop export में फ़र्क़ 1.8 तक)

## B77 · चुनी clip का पतला border
- **समूह:** Timeline, 29 दिसंबर
- **कहाँ:** Timeline की हर पट्टी
- **पहले:** हर तरह की clip
- **क़दम:**
  1. Main clip, overlay, sticker, text, effect, filter, audio को एक-एक करके चुनें।
- **दिखना चाहिए:** सब पर एक जैसा पतला पीला border।
- **Export:** असर नहीं
- **हाल:** phone पर है (29 दिसंबर, 17:38)
- **Test:** तस्वीर: `m2-picked`

## B78 · Crop, Rotate, Remove background के बटन ऊपर
- **समूह:** Popup, 29 दिसंबर
- **कहाँ:** Clip चुनकर Crop / Rotate / Remove background
- **पहले:** एक video clip
- **क़दम:**
  1. तीनों popup एक-एक करके खोलें।
  2. ✕ से बंद करें, फिर Done से।
- **दिखना चाहिए:** ✕ popup में ऊपर बाईं ओर, Done ऊपर दाईं ओर। सिर्फ़ पूरे परदे वाली सूची (Sound, Sticker) में नीचे।
- **Export:** असर नहीं
- **हाल:** phone पर है (29 दिसंबर, 17:38)
- **Test:** `PhoneMiniTest.closeAndDoneStayPut`

## B79 · Filter के डब्बे में पहले/बाद की चलती झलक
- **समूह:** Filters, 29 दिसंबर
- **कहाँ:** Clip → Filters, और Effects → Filters
- **पहले:** एक clip
- **क़दम:**
  1. Filters खोलें और डब्बे देखें।
  2. ऊपर-नीचे सरकाकर बाक़ी डब्बे देखें।
- **दिखना चाहिए:** सफ़ेद रेखा बाएँ से दाएँ चले (बीच में धीमी); रेखा के बाईं ओर filter, दाईं ओर असली तस्वीर; हर डब्बा अपने समय पर।
- **Export:** असर नहीं
- **हाल:** phone पर है (29 दिसंबर, 17:38)
- **Test:** `PhoneSheetTest.sweepTile`

## B80 · Popup खुलते ही ऊपर की पट्टी छिपना
- **समूह:** Popup, 29 दिसंबर
- **कहाँ:** कोई भी popup
- **पहले:** कोई project
- **क़दम:**
  1. Effects → Add, Ratio, Sticker, Filters, Crop एक-एक करके खोलें।
  2. Done दबाएँ।
- **दिखना चाहिए:** JugnuClip, REC, Export और ⋮ नरमी से ऊपर सरककर छिपें; popup बंद होते ही लौटें।
- **Export:** असर नहीं
- **हाल:** phone पर है (29 दिसंबर, 17:38)
- **Test:** `PhoneMiniTest.topBarHides`

## B81 · Text पर Keyframe
- **समूह:** Text, 29 दिसंबर
- **कहाँ:** Text चुनकर नीचे toolbar में Keyframe
- **पहले:** एक text, और एक दो पंक्ति वाला template
- **क़दम:**
  1. Text चुनें, Keyframe दबाएँ। Left / right, Up / down, Scale, Rotation, Opacity और Graphs दिखें (Volume नहीं)।
  2. Playhead text के शुरू पर रखकर Scale 50% करें; आगे जाकर Scale 150% और Rotation 30° करें।
  3. Popup खुला रखकर text को preview पर उँगली से खिसकाएँ: उसी पल का keyframe बदले।
  4. Done दबाएँ: timeline पर text की पट्टी पर ◆ दिखें। चलाकर देखें।
  5. Text को बीच से काटें और बाईं ओर से छोटा करें: चाल वैसी ही रहे।
  6. Template पर भी करें: सारी पंक्तियाँ साथ चलें।
- **दिखना चाहिए:** Text की अपनी animation के साथ keyframe भी चले; ✕ से सब वापस; एक Done = एक Undo।
- **Export:** preview जैसा
- **हाल:** phone पर है (29 दिसंबर, 20:11)
- **Test:** `PhoneWordKeysTest`, `lk.py … wkeys` (phone और desktop export में फ़र्क़ 2.1 तक)

## B82 · Text और sticker पर Mask, sticker पर Blend
- **समूह:** Text, Sticker, 29 दिसंबर
- **कहाँ:** Text या sticker चुनकर toolbar में Mask; sticker पर Blend
- **पहले:** एक text और एक sticker
- **क़दम:**
  1. Text चुनें → Mask → Circle: text का सिर्फ़ गोल हिस्सा दिखे। गोल को खींचें, बड़ा-छोटा करें।
  2. Invert चालू करें: उल्टा हिस्सा दिखे।
  3. Playhead आगे ले जाकर ◆ दबाएँ और mask बदलें: mask चलता दिखे।
  4. Text को खिसकाएँ: mask उसके साथ रहे।
  5. Sticker पर Mask लगाएँ।
  6. Sticker → Blend → Multiply, Screen चुनें।
- **दिखना चाहिए:** Mask सिर्फ़ चुनी चीज़ पर लगे; clip वैसी ही रहे।
- **Export:** preview जैसा
- **हाल:** phone पर है (29 दिसंबर, 20:11)
- **Test:** `PhoneWordKeysTest.mask`, `sticker`; `lk.py … stk` (फ़र्क़ 1.7 तक)

## B83 · 46 नई animations
- **समूह:** Animation, 29 दिसंबर
- **कहाँ:** Clip या overlay चुनकर Animation
- **पहले:** एक clip और एक overlay
- **क़दम:**
  1. Animation खोलें: popup पूरी timeline के ऊपर खुले और डब्बे ऊपर-नीचे सरकें।
  2. Cards, Sparkle, Blur & motion समूह खोलें; Mask, Smoke, Unfold, Light & glitch में भी crown वाली नई देखें।
  3. In में Photo wall और Out में Torn halves लगाएँ, चलाएँ।
  4. Overlay पर Origami लगाएँ।
  5. खोज में "swirl" लिखें।
- **दिखना चाहिए:** Crown सिर्फ़ निशान है, सब अभी चलती हैं। पहले वाली 142 animations भी हों।
- **Export:** preview जैसा
- **हाल:** phone पर है (29 दिसंबर, 20:11)
- **Test:** `FxShaderTest.openingEndsAtThePlainPicture`, `PhoneFindTest`, `scripts/fx_extra_compare.py`, `lk.py … anims`

## B84 · काली, सफ़ेद या अपने रंग की clip
- **समूह:** Main track, 29 दिसंबर
- **कहाँ:** Main track के अंत में ＋ Add
- **पहले:** कम से कम एक clip वाला project (ख़ाली project में ＋ सीधे phone की gallery खोलता है)
- **क़दम:**
  1. ＋ Add दबाएँ: "Colour clip" में Black, White और ＋ Your colour दिखें।
  2. Black दबाएँ (1 दिखे), फिर ＋ Your colour से रंग चुनकर Add।
  3. Done दबाएँ: दोनों clip 3-3 second की, उसी क्रम में जुड़ें।
  4. काली clip को खींचकर लंबी करें, दबाकर दूसरी जगह रखें, उस पर text, effect और transition लगाएँ।
  5. दोबारा ＋ Add खोलें: project में लगा अपना रंग सूची में दिखे।
- **दिखना चाहिए:** Timeline पर काली clip के चारों ओर पतली रेखा, ताकि ख़ाली जगह न लगे।
- **Export:** वही रंग, phone और desktop दोनों में
- **हाल:** phone पर है (29 दिसंबर, 21:02)
- **Test:** `PhoneCollageTest.colorClips`

## B85 · Video और आवाज़ अपनी असली लंबाई से आगे नहीं
- **समूह:** Timeline, 29 दिसंबर
- **कहाँ:** Clip चुनकर दाएँ किनारे का handle
- **पहले:** 10 second का video, एक photo, और एक छोटा गाना
- **क़दम:**
  1. Video को बीच से छोटा करें, फिर handle से जितना हो सके खींचें: 10 second पर रुके।
  2. Speed 2x करके खींचें: 5 second पर रुके। 0.5x पर 20 second तक जाए।
  3. बाईं ओर से 3 second काटकर दाईं ओर खींचें: 7 second पर रुके।
  4. Photo या रंग वाली clip खींचें: वह लंबी होती रहे।
  5. Overlay video और गाने पर भी करें: अपनी file के अंत पर रुकें।
- **दिखना चाहिए:** पहले से ज़्यादा लंबी हो चुकी clip का किनारा खींचते ही वह सही लंबाई पर आ जाए।
- **Export:** रुकी हुई आख़िरी तस्वीर वाला फ़ालतू हिस्सा न आए
- **हाल:** phone पर है (29 दिसंबर, 21:02)
- **Test:** `PhoneProTest.clipStopsAtTheEndOfItsFile`, `VoicesTest`

## B86 · Text पर Blend
- **समूह:** Text, 29 दिसंबर
- **कहाँ:** Text चुनकर toolbar में Blend mode (या Style → Blend)
- **पहले:** रंगीन video पर बड़ा text
- **क़दम:**
  1. Blend mode दबाएँ: Text popup Style के Blend हिस्से पर खुले; ऊपर की पंक्ति में Blend नाम दिखे।
  2. Overlay, Screen, Multiply, Lighten, Darken एक-एक करके चुनें।
  3. Video चलाकर देखें।
  4. Normal चुनें: text सीधा दिखे।
  5. Template पर लगाएँ: सारी पंक्तियों पर लगे।
  6. "Put behind" वाले text पर भी लगाएँ।
- **दिखना चाहिए:** Text के रंग नीचे के video से मिलें; एक Done = एक Undo।
- **Export:** preview जैसा
- **हाल:** जाँच बाक़ी (29 दिसंबर 2026, 21:45 को install)
- **Test:** `PhoneWordKeysTest.blend`; `lk.py … wblend` (phone और desktop export में फ़र्क़ 2.0 तक)

## B87 · Text किसी चीज़ के साथ चले (Track)
- **समूह:** Text, 29 दिसंबर
- **कहाँ:** Text चुनकर toolbar में Motion tracking
- **पहले:** चलते इंसान या चीज़ वाला video
- **क़दम:**
  1. Text को उस चीज़ (जैसे चेहरा) के ठीक ऊपर रखें, playhead उसी जगह।
  2. Motion tracking दबाएँ और पूरा होने दें (4 second के video पर क़रीब 12 second)।
  3. चलाकर देखें: text उस चीज़ के साथ चले, पास-दूर होने पर बड़ा-छोटा हो।
  4. Text की पट्टी पर ◆ दिखें; किसी ◆ पर जाकर text को खिसकाएँ, सिर्फ़ वही पल बदले।
  5. Undo दबाएँ: text पहले जैसा।
  6. सादी दीवार पर रखकर करें: संदेश आए कि यहाँ पकड़ने लायक कुछ नहीं।
- **दिखना चाहिए:** एक clip के अंदर ही चले; अगली clip के लिए दोबारा करें। चीज़ ओझल हो जाए तो वहीं तक।
- **Export:** preview जैसा
- **हाल:** जाँच बाक़ी (29 दिसंबर 2026, 21:45 को install)
- **Test:** `PhoneWordKeysTest.track`; emulator पर असली video से

## B88 · Adjust: Smart, Graphs, Wheels, Hue, Fade
- **समूह:** रंग, 29 दिसंबर
- **कहाँ:** Clip या overlay चुनकर Adjust; नीचे की पट्टी में Adjust, Smart, HSL, Graphs, Wheels
- **पहले:** एक रंगीन video और उस पर एक photo या video overlay
- **क़दम:**
  1. Adjust में ऊपर की पंक्ति देखें: Brightness, Contrast, Saturation, Brilliance, Sharpen, Clarity, Highlights, Shadows, Whites, Blacks, Temp, Hue, Fade।
  2. Hue और Fade खिसकाएँ: Hue से सारे रंग घूमें, Fade से काला हल्का और सफ़ेद धुँधला हो।
  3. Graphs: सफ़ेद गोला चुनकर रेखा के बीच में दबाएँ और खींचें; नीचे (अंदर, बाहर) के अंक दिखें। लाल, हरा, नीला गोला भी आज़माएँ। बिंदु दो बार दबाएँ: हट जाए।
  4. Wheels: Shadows, Midtones, Highlights के पहिये में बिंदु खिसकाएँ, नीचे की पट्टी से रोशनी।
  5. Smart: Auto adjust, Color correction, और Color match (दूसरी photo या video चुनें, रंग उसके जैसे हों)।
  6. यही सब overlay पर भी करें।
  7. ↺ से सिर्फ़ खुली हुई tab का काम हटे। Done के बाद एक Undo से सब वापस।
  8. दो clip हों तो Apply to all दबाएँ: Adjust, Graphs और Wheels तीनों दूसरी clip पर भी लगें; बंद करते ही दूसरी clip पहले जैसी।
- **दिखना चाहिए:** बदलाव तुरंत preview में; जिस tab में कुछ लगा हो उसके नाम के आगे बिंदु।
- **Export:** preview जैसा
- **हाल:** जाँच बाक़ी (29 दिसंबर 2026, 23:11 को install)
- **Test:** `PhoneGradeTest`, `ReelAdapterTest.overlayGrade`; `lk.py … tune` (photo और main clip में phone और desktop का फ़र्क़ 2.2 तक)

## B89 · Overlay video पर Motion blur
- **समूह:** Overlay, 29 दिसंबर
- **कहाँ:** Overlay video चुनकर toolbar में Motion blur
- **पहले:** ऐसा overlay video जिसमें कुछ तेज़ चल रहा हो
- **क़दम:**
  1. Motion blur दबाएँ और Blur 60 करें।
  2. चलाकर देखें; फिर Blend और More के मान बदलें।
  3. Export करके देखें।
- **दिखना चाहिए:** चलती चीज़ के पीछे धुँधली लकीर, रुकी चीज़ साफ़। Photo overlay पर यह बटन न दिखे।
- **Export:** phone पर preview जैसा; desktop पर लकीर थोड़ी अलग (main clip में भी ऐसा ही है)
- **हाल:** जाँच बाक़ी (29 दिसंबर 2026, 23:11 को install)
- **Test:** `PhoneGradeTest.order`

## B90 · Keyframe का अपना graph
- **समूह:** Keyframe, 29 दिसंबर
- **कहाँ:** Clip चुनकर Keyframe → Graphs
- **पहले:** clip पर दो keyframe (जैसे Size 100 से 200)
- **क़दम:**
  1. पहले और दूसरे ◆ के बीच जाकर Graphs खोलें।
  2. Custom दबाएँ: popup बड़ा हो और curve खुले; दोनों गोले खींचें।
  3. चलाकर देखें: चाल curve जैसी हो।
  4. चुने हुए डब्बे पर Edit दोबारा दबाएँ: curve बंद हो।
  5. Ease in चुनकर Edit दबाएँ: वही curve बदलने को खुले।
- **दिखना चाहिए:** Bounce, Elastic जैसे graph पर Edit नहीं (वे दो गोलों से नहीं बनते)। Mask के keyframe पर भी यही।
- **Export:** preview जैसा
- **हाल:** जाँच बाक़ी (29 दिसंबर 2026, 23:11 को install)
- **Test:** `PhoneSavedTest.graph`

## B91 · पसंदीदा (🔖)
- **समूह:** Filters, Effects, Animation, Transitions, 29 दिसंबर
- **कहाँ:** इन चारों popup में खोज के पास 🔖
- **क़दम:**
  1. Animation में Fade को देर तक दबाएँ: डब्बे के कोने पर 🔖 आए, animation लगे नहीं।
  2. ऊपर 🔖 दबाएँ: सिर्फ़ रखी हुई दिखें; वहीं से चुनें।
  3. दोबारा देर तक दबाएँ: सूची से हटे।
  4. App बंद करके दूसरा project खोलें: सूची वही रहे।
- **दिखना चाहिए:** ख़ाली सूची में लिखा हो कि कैसे रखें।
- **हाल:** जाँच बाक़ी (29 दिसंबर 2026, 23:11 को install)
- **Test:** `PhoneSavedTest.saved`

## B92 · 26 और animations
- **समूह:** Animation, 29 दिसंबर
- **कहाँ:** Clip या overlay चुनकर Animation → In / Out; खोज में नाम लिखें
- **क़दम:**
  1. एक-एक करके चुनें: Cross shake, Windy drop, Dust settle, Rotary open, Turning slit, Chalk rub, Window lights, Splice, Rectangle open, Scene cuts, Soot reveal, Back light, Negative flash, Film burn, Band slide, Slice by slice, White split, Noise wipe, Black hole, Zigzag slices, Mystery print, Patchwork, Ghost layers, White fade, Black and white scrub, Speed slide।
  2. कुछ Out में और कुछ overlay पर भी लगाएँ।
- **दिखना चाहिए:** अंत में असली तस्वीर साफ़; डब्बे में चलती झलक और ताज का निशान।
- **Export:** preview जैसा
- **हाल:** जाँच बाक़ी (29 दिसंबर 2026, 23:11 को install)
- **Test:** `FxShaderTest.openingEndsAtThePlainPicture`, `scripts/fx_extra_compare.py`

## B93 · Duplicate उसी जगह
- **समूह:** Overlay और Text, 29 दिसंबर
- **कहाँ:** Overlay, sticker या text चुनकर Duplicate
- **क़दम:**
  1. Overlay को किसी कोने में रखें, छोटा करें, थोड़ा घुमाएँ।
  2. Duplicate दबाएँ: नई clip ठीक उसी जगह, उसी नाप में, timeline पर ऊपर की पट्टी में बने और चुनी रहे।
  3. नई clip को खिसकाएँ: पुरानी अपनी जगह दिखे।
  4. Sticker, text और template पर भी करें।
- **दिखना चाहिए:** Duplicate के तुरंत बाद preview में कुछ न हिले।
- **हाल:** जाँच बाक़ी (29 दिसंबर 2026, 23:11 को install)
- **Test:** `OverlayTest.splitDuplicateDelete`

## B94 · Voice isolation phone पर
- **समूह:** आवाज़, 29 दिसंबर
- **कहाँ:** Clip या overlay → Audio cleanup, नीचे Voice isolation; गाना / voiceover → Sound popup का Enhance
- **पहले:** ऐसा video जिसमें बोलने के पीछे गाना हो
- **क़दम:**
  1. Voice isolation चालू करें, बनने दें, सुनें।
  2. Compare से असली आवाज़ से मिलाएँ।
  3. ↺ दबाएँ: असली आवाज़ वापस।
- **दिखना चाहिए:** बोलने की आवाज़ साफ़, पीछे की stereo आवाज़ दबी हुई। Mono recording पर फ़र्क़ कम होगा, क्योंकि यह बीच की आवाज़ पहचानकर काम करता है।
- **Export:** वही आवाज़
- **हाल:** जाँच बाक़ी (29 दिसंबर 2026, 23:11 को install)
- **Test:** `PhoneSoundTest.cleanup`; app के audio engine पर नाप: बीच की आवाज़ वैसी, किनारे की 39 dB कम

## B95 · Arrange layers video जैसा
- **समूह:** Overlay, 29 दिसंबर
- **कहाँ:** Overlay चुनकर toolbar में Arrange layers
- **पहले:** 5 से ज़्यादा overlay, जो अलग-अलग समय पर शुरू हों
- **क़दम:**
  1. पहली layer चुनकर popup खोलें, फिर चौथी चुनकर: दोनों बार **सारी** layers दिखें, सिर्फ़ उस पल वाली नहीं।
  2. पंक्ति को बाएँ-दाएँ swipe करें; To front और To back दोनों सिरों पर टिके रहें।
  3. सबसे पीछे वाली चुनकर To front दबाएँ: वह preview में सबसे ऊपर आए और पंक्ति में पहली बने।
  4. Forward / Backward से एक-एक क़दम करें; दोनों बटनों के नाम पूरे दिखें।
  5. पंक्ति में किसी और तस्वीर को छूकर वही चुनें।
  6. Timeline में हर overlay पट्टी पर तस्वीर के बगल में नंबर देखें: 1 = सबसे आगे, popup वाला ही नंबर।
  7. **काली परछाईं (video जैसा):** नीचे वाली layer चुनकर Adjust → Graphs में सफ़ेद रेखा का दायाँ सिरा सबसे नीचे करें, फिर To front: वह काली होकर सबसे ऊपर दिखे।
- **दिखना चाहिए:** चुनी हुई layer हमेशा सामने; छिपी हुई layer फीकी; समय किसी का न बदले।
- **हाल:** जाँच बाक़ी (30 दिसंबर 2026, 00:03 को install)
- **Test:** `PhoneLayersTest.arrange`, `PhoneLayersTest.arrangeShowsAll`, `PhoneLayersTest.frontShowsInPreview`, `LayersTest.arrangeOrder`

## B96 · पट्टी का किनारा clip के जोड़ पर
- **समूह:** Timeline, 29 दिसंबर (log 22:19 से)
- **कहाँ:** Overlay, text, effect या गाने की पट्टी का किनारा
- **पहले:** दो clip, गाना लगा हो (beat के बिंदु दिखें), और photo की कई पट्टियाँ
- **क़दम:**
  1. Overlay का दायाँ किनारा दो clips के जोड़ के पास खींचें: ठीक जोड़ पर रुके, पास की beat या दूसरी पट्टी पर नहीं।
  2. सारी पट्टियाँ जोड़ तक करें और जोड़ के आसपास धीरे-धीरे चलाएँ: बीच में काला न दिखे।
  3. किनारा जोड़ से दूर ले जाएँ: beat और दूसरी पट्टियों पर अब भी चिपके।
  4. Overlay को छोटा करते जाएँ: 0.5 के बजाय 0.1 second तक जाए। Text पर भी।
- **Export:** preview जैसा; 0.1 second वाली पट्टी भी दिखे
- **हाल:** जाँच बाक़ी (30 दिसंबर 2026, 00:03 को install)
- **Test:** `PhoneEdgeTest.jointFirst`, `PhoneEdgeTest.shortStrip`; `lk.py … bands` (आपके project जैसा नमूना, 150 frame में phone और desktop का फ़र्क़ 1.6 तक)

## B97 · घुमी हुई clip की झलक सीधी
- **समूह:** Timeline, 29 दिसंबर (log 22:19 से)
- **कहाँ:** Timeline, Arrange layers, और Filters / Effects / Animation के डब्बे
- **क़दम:**
  1. Video को Rotate से 180° घुमाएँ: timeline की झलक भी साथ घूमे।
  2. Overlay को Transform से 180° घुमाएँ या पलटें: उसकी पट्टी की तस्वीर भी वैसी हो।
  3. 90° पर भी देखें।
- **दिखना चाहिए:** झलक preview जैसी। छोटा तिरछापन (जैसे 10°) झलक में नहीं दिखता।
- **हाल:** जाँच बाक़ी (30 दिसंबर 2026, 00:03 को install)
- **Test:** `PhoneEdgeTest.upright`, `PhoneEdgeTest.look`

## B98 · Full screen में play
- **समूह:** Preview, 29 दिसंबर
- **कहाँ:** Preview के नीचे की पट्टी में full screen का निशान
- **क़दम:**
  1. Full screen खोलें: नीचे play, समय की पट्टी, और छोटा करने का निशान दिखे।
  2. Play दबाएँ: क़रीब 2.5 second बाद पट्टी अपने आप छिपे।
  3. Preview को छुएँ: पट्टी वापस आए; pause दबाएँ: पट्टी दिखती रहे।
  4. समय की पट्टी खींचकर आगे-पीछे जाएँ।
  5. Back या छोटा करने का निशान दबाएँ: editor वापस।
- **दिखना चाहिए:** Full screen में छूने से कोई clip या overlay न हिले, न चुना जाए।
- **हाल:** जाँच बाक़ी (30 दिसंबर 2026, 00:03 को install)
- **Test:** `PhoneFullTest.playInFullScreen`

## B99 · Adjust: चुना हुआ icon बीच में
- **समूह:** रंग, 29 दिसंबर
- **कहाँ:** Clip, overlay या Adjust की पट्टी चुनकर Adjust
- **क़दम:**
  1. Adjust खोलें: गोल icon की पंक्ति में पहला (Brightness) बीच में हो।
  2. Contrast छुएँ: वह बीच में आए और Brightness बाईं ओर जाए।
  3. पंक्ति को उँगली से खिसकाकर छोड़ें: जो बीच के सबसे पास हो वह ठीक बीच में रुके और वही चुना जाए।
  4. नीचे की ruler वाली पट्टी खिसकाएँ: चुने हुए का मान बदले।
  5. आख़िरी icon तक जाएँ: वह भी बीच तक आए।
- **दिखना चाहिए:** जिसमें कुछ लगा हो उस icon के नीचे बिंदु। HSL पहले जैसा।
- **हाल:** जाँच बाक़ी (30 दिसंबर 2026, 00:03 को install)
- **Test:** `PhoneSheetTest.adjustAndOpacity`, `PhoneColorTest.sheets`

## B100 · Cover
- **समूह:** Timeline और Export, 29 दिसंबर
- **कहाँ:** Timeline की शुरुआत में पहली clip के बाईं ओर Cover का डब्बा
- **पहले:** 2-3 clip, एक overlay और एक text वाला project
- **क़दम:**
  1. Playhead शुरू पर लाएँ और Cover दबाएँ।
  2. Video frame में पट्टी खींचें: preview में वह पल overlay, text और effect समेत दिखे।
  3. Photo में gallery से photo चुनें: वह पूरे frame में दिखे। Remove photo से हटे।
  4. Text में शीर्षक लिखें, template चुनें, Size बदलें, और preview पर उँगली से खिसकाएँ।
  5. Done दबाएँ: "Making the cover" के बाद डब्बे में बनी तस्वीर आए।
  6. Project बंद करके दोबारा खोलें: cover वहीं रहे; फिर खोलने पर वही पल और text मिलें।
  7. Remove cover दबाएँ: डब्बा ख़ाली हो।
- **दिखना चाहिए:** ✕ दबाने पर कुछ न बदले। Cover लगाने से clips और आवाज़ का समय न बदले।
- **Export:** "Show at start" चालू हो तो video के पहले 0.1 second में cover दिखे; gallery में "<नाम> cover.jpg" अलग से आए। यह शुरुआती 0.1 second app के preview में नहीं दिखता।
- **हाल:** जाँच बाक़ी (30 दिसंबर 2026, 00:03 को install)
- **Test:** `PhoneCoverTest`, `ReelAdapterTest.coverStays`; `lk.py … cover`

## B101 · Vibrance, और overlay पर HSL
- **समूह:** रंग, 30 दिसंबर
- **कहाँ:** Clip या overlay → Adjust → Vibrance (Fade के बाद); overlay में HSL tab
- **क़दम:**
  1. फीके रंग वाली clip पर Vibrance बढ़ाएँ: फीके रंग ज़्यादा उठें, पहले से गहरे रंग और त्वचा कम बदलें।
  2. Saturation से मिलाकर देखें: वह सब रंग बराबर बढ़ाता है।
  3. Vibrance घटाएँ: फीके रंग लगभग स्लेटी हों।
  4. Overlay चुनकर यही करें, और HSL में एक रंग बदलें।
- **Export:** preview जैसा
- **हाल:** जाँच बाक़ी (30 दिसंबर 2026, 11:31 को install)
- **Test:** `PhoneFourTest.vibranceMaths`, `overlayColours`; `lk.py … four` (phone और desktop का फ़र्क़ 2.2 तक)

## B102 · Preset सहेजने का बटन ऊपर
- **समूह:** रंग, 30 दिसंबर
- **कहाँ:** Filters → Presets
- **क़दम:**
  1. Clip पर कुछ Adjust करें, Presets खोलें: ऊपर "Save current as preset" बिना खिसकाए दिखे।
  2. नाम देकर सहेजें, दूसरी clip पर लगाएँ।
  3. Overlay पर Graphs लगाकर preset सहेजें और दूसरे overlay पर लगाएँ: Graphs भी साथ आए।
- **हाल:** जाँच बाक़ी (30 दिसंबर 2026, 11:31 को install)
- **Test:** `PhoneFourTest.saveOnTop`, `overlayPresetKeepsGraphs`

## B103 · दो ◆ के बीच graph का निशान
- **समूह:** Keyframe, 30 दिसंबर
- **कहाँ:** Timeline पर चुनी हुई clip, overlay या text की पट्टी
- **क़दम:**
  1. दो keyframe लगाएँ और Graphs में Bounce चुनें।
  2. Done के बाद पट्टी पर दोनों ◆ के बीच छोटा graph और "Bounce" नाम दिखे।
  3. उसे दबाएँ: Keyframe popup सीधे Graphs पर खुले।
- **दिखना चाहिए:** Linear पर निशान नहीं; जगह कम हो तो सिर्फ़ चित्र।
- **हाल:** जाँच बाक़ी (30 दिसंबर 2026, 11:31 को install)
- **Test:** `PhoneFourTest.graphMark`

## B104 · Background Fit effect
- **समूह:** Effects → Frame, 30 दिसंबर
- **क़दम:** Effects में "Background Fit" खोजकर clip पर लगाएँ।
- **दिखना चाहिए:** तस्वीर छोटी होकर बीच में, गोल कोने, पीछे उसी की धुँधली तस्वीर। (Demo video में इसका असली रूप नहीं दिखा था, यह नाम के हिसाब से बना है।)
- **Export:** preview जैसा
- **हाल:** जाँच बाक़ी (30 दिसंबर 2026, 11:31 को install)
- **Test:** `PhoneFourTest.fit`, `FxShaderTest`

## B105 · Project media
- **समूह:** Media, 30 दिसंबर
- **कहाँ:** Editor में ऊपर ⋮ → Project media
- **क़दम:**
  1. "Add photos and videos" दबाएँ। Phone के picker में एक को देर तक दबाकर 5-7 चुनें, फिर Select।
  2. सब सूची में आएँ, timeline न बदले।
  3. Done करें, Add (＋) या Overlay दबाएँ: वही media "Used in this project" में मिले।
  4. किसी clip पर Replace दबाएँ: नीचे की पंक्ति में वही media हो; "Browse gallery" में भी।
  5. Project media में किसी को चुनकर "Add to timeline" दबाएँ।
  6. ✕ से एक हटाएँ (timeline पर लगी हुई पर ✕ नहीं)।
  7. Undo करें, project बंद करके खोलें: सूची वही रहे।
- **दिखना चाहिए:** किसी भी picker से phone से लाई चीज़ अपने आप इसी सूची में रहे।
- **हाल:** जाँच बाक़ी (30 दिसंबर 2026, 11:31 को install)
- **Test:** `PhoneMediaTest`

---

## C1 · ReelBox (अलग app)
- **समूह:** ReelBox, branch `claude/relaxed-thompson-p7wwyk` (main में नहीं मिला है)
- **कहाँ:** Phone पर "ReelBox" app
- **पहले:** Internet चालू; किसी public Instagram reel का link
- **क़दम:**
  1. Reel का link copy करके ReelBox में paste करें, झलक देखकर सहेजें।
  2. Instagram में किसी public post पर Share → ReelBox चुनें।
  3. सहेजी हुई चीज़ दबाकर app के अंदर चलाएँ।
  4. "सिर्फ़ आवाज़" वाला विकल्प चलाएँ।
  5. एक Facebook का public video आज़माएँ।
  6. वही link दोबारा डालें।
- **दिखना चाहिए:** Video Download folder में आए, सूची में तस्वीर, account और लंबाई दिखे, आवाज़ .m4a बने, वही post दोबारा न उतरे। Private post पर साफ़ message आए।
- **Export:** नहीं
- **हाल:** जाँच बाक़ी (26 दिसंबर 2026, 22:57 को install; असली Instagram / Facebook page पर पहली बार)। ❌ Instagram: 26 दिसंबर को असली reel पर "Could not read this post"; Instagram बिना login के error page भेजता है. Login C2 में जोड़ा
- **Test:** `PostFinderTest`, `FacebookTest` (14 पास, नक़ली page पर)

---

## C2 · ReelBox में Instagram login
- **समूह:** ReelBox, branch `reelbox-login` (folder `../VideoMaker-reelbox`; commit बाक़ी)
- **कहाँ:** ReelBox → ऊपर "लॉगिन", या post न खुलने पर संदेश के नीचे वाला "लॉगिन"
- **पहले:** दूसरा Instagram account (मुख्य account नहीं); वह reel का link जो पहले नहीं उतरा
- **क़दम:**
  1. बिना login के link paste करें।
  2. "लॉगिन" → "आगे बढ़ें" दबाएँ। खुले page के ऊपर `www.instagram.com` लिखा देखें, फिर वहीं login करें।
  3. Page अपने आप बंद होने पर वही link फिर से पढ़ा जाए। Download दबाएँ।
  4. App बंद करके फिर खोलें और दूसरा link डालें।
  5. "लॉगआउट" दबाएँ और link फिर डालें।
- **दिखना चाहिए:** क़दम 1 में "बिना लॉगिन के नहीं दिखा रहा" और लॉगिन का button, "update" वाला संदेश नहीं। क़दम 3 में झलक और video। क़दम 4 में login बना रहे। क़दम 5 में फिर login माँगे।
- **Export:** नहीं
- **हाल:** जाँच बाक़ी (27 दिसंबर 2026, 00:09 को install); असली login से कभी नहीं चला
- **Test:** `PostFinderTest.errorPageMeansLogin`, `signedInPage`, `loginGoesOnlyToInstagram`

## B106 · Frame को photo बनाकर save करना

- **समूह:** Export
- **कहाँ:** Editor → ⋮ → Save frame as photo
- **पहले:** video के एक पल को gallery में रखने का रास्ता नहीं था, screenshot लेना पड़ता था।
- **क़दम:**
  1. Project खोलें और playhead को चाहे हुए पल पर रखें।
  2. ऊपर ⋮ दबाएँ, फिर **Save frame as photo**।
  3. Gallery में Pictures → JugnuClip खोलें।
  4. किसी overlay को चुनें, playhead उसी पर रखें और दोबारा यही करें।
- **दिखना चाहिए:** "Photo saved to your gallery" लिखा आए। Photo असली video के नाप की और उसी पल की हो। उसमें effect, text और watermark नहीं होंगे। चौथे क़दम में overlay की photo आए। Timeline में कुछ न बदले।
- **Export:** फ़र्क़ नहीं पड़ता।
- **हाल:** जाँच बाक़ी (30 दिसंबर 2026, 12:30 को install)
- **Test:** `PhoneFrameTest`; emulator पर 1080×1920 video से (30 दिसंबर 2026)

## B107 · Arrange layers में effects और text

- **समूह:** Overlay और Effects
- **कहाँ:** Effect की पट्टी चुनें → Arrange layers। Overlay चुनकर भी वही popup खुलता है।
- **पहले:** सूची में सिर्फ़ overlay आते थे। Effect या तो सिर्फ़ main video पर लगता था या सब पर।
- **क़दम:**
  1. Main video पर दो overlay रखें: पीछे एक photo, आगे background हटाया हुआ इंसान।
  2. Effects से **3D wall** जोड़ें और उसकी पट्टी चुनें।
  3. **Arrange layers** दबाएँ, फिर **Forward** एक बार।
  4. एक बार और Forward, फिर Backward।
  5. सूची में इंसान वाली photo चुनकर Backward, फिर Forward दबाएँ।
  6. कोई text जोड़ें और सूची में उसे चुनकर To back, फिर To front दबाएँ।
  7. Play करें और export करें।
- **दिखना चाहिए:** तीसरे क़दम पर effect main video और पीछे की photo पर लगे, इंसान पर नहीं। पट्टी पर "Layers" लिखा आए। चौथे क़दम में पहले सब पर लगे, फिर वापस। Text या तो सब overlay के ऊपर जाता है या सबके नीचे, बीच में नहीं। Done के बाद एक Undo से सब वापस।
- **Export:** video में वही क्रम हो जो preview में है।
- **ध्यान:** 13:02 वाले build में, पट्टी पर "Layers" होने पर video overlay preview में खिसक जाता था। 13:50 वाले build में ठीक है।
- **हाल:** जाँच बाक़ी (30 दिसंबर 2026, 13:50 को install, video overlay वाले सुधार के साथ)
- **Test:** `StackTest`, `PhoneStackTest`; नमूना `stack` के दोनों export (30 दिसंबर 2026)

## B108 · अपना template बनाना और इस्तेमाल करना

- **समूह:** Template
- **कहाँ:** Editor → ⋮ → Make template; Home → My templates
- **पहले:** अपने बनाए edit को दूसरी photo/video के साथ दोबारा इस्तेमाल करने का रास्ता नहीं था।
- **क़दम:**
  1. एक project बनाएँ: 2-3 photo/video, एक background हटाई हुई photo, effect, text और गाना।
  2. ⋮ → **Make template** दबाएँ और नाम लिखें।
  3. Logo जैसी जो चीज़ वही रहनी है, उसे छूकर **Stays** करें। बाक़ी **Changes** रहें।
  4. **Save template** दबाएँ, फिर Home पर जाएँ और **My templates** खोलें।
  5. Template चुनें, **Choose photos / videos** दबाएँ और अपनी चीज़ें चुनें।
  6. किसी एक डब्बे को छूकर उसकी photo बदलें।
  7. **Open in editor** दबाएँ, play करें और export करें।
  8. पुराना असली project हटाकर template दोबारा इस्तेमाल करें।
  9. एक बार 1 second का छोटा video भी डालकर देखें।
- **दिखना चाहिए:** समय, जगह, effects, animation, text और गाना वही रहें, सिर्फ़ चुनी photo/video बदले। Background हटाई हुई photo की जगह नई photo का background अपने आप हटे। छोटा video धीमा होकर पूरा समय भरे। कम चीज़ें चुनें तो वही दोहराई जाएँ। असली project न बदले, और उसके हटने पर भी template चले।
- **Export:** preview जैसा।
- **हाल:** जाँच बाक़ी (30 दिसंबर 2026, 13:50 को install)
- **Test:** `MoldsTest`, `PhoneTemplateTest`, `TemplateStoreTest`; emulator पर पूरा रास्ता और दोनों export (30 दिसंबर 2026)

## B109 · Website का App गाइड और tutorial video

- **समूह:** Website, सिर्फ़ owner
- **कहाँ:** Owner login → Admin → **App guide**
- **पहले:** cloud server को नए code से दोबारा चलाएँ।
- **क़दम:**
  1. Adjust खोलें, फिर HSL। क़दमों पर बारी-बारी जाएँ।
  2. ऊपर से हिन्दी, Hinglish, English बदलें।
  3. खोज में "rang", "रंग", "color", "kaali parchhai", "chehra" लिखें।
  4. "पहले / बाद में" की रेखा खींचें।
  5. "कच्चा video / photo" में किसी एक पर अपना सादा video डालें (30 MB तक)।
  6. Terminal में `bash scripts/tutorial_video.sh page hi` चलाएँ, फिर page दोबारा खोलें।
  7. Log out करके वही पता खोलें।
- **दिखना चाहिए:** हर क़दम पर app की screen में वही जगह चमके। Video में app चलती दिखे और क़दम चुनी भाषा में लिखे हों। Log out के बाद login page आए।
- **हाल:** जाँच बाक़ी
- **Test:** `GuideTest`; page browser में देखा, tutorial 8 options पर बनाकर देखा (30 दिसंबर 2026)

## B110 · Owner dashboard का नया रूप और user की जानकारी

- **समूह:** Website, सिर्फ़ owner
- **कहाँ:** Owner login → Admin
- **पहले:** cloud server को नए code से दोबारा चलाएँ।
- **क़दम:**
  1. ऊपर का दृश्य देखें: जितने user पिछले 7 दिन में सक्रिय, उतने जुगनू (ज़्यादा से ज़्यादा 60)।
  2. "नए users" के chart पर mouse ले जाएँ, फिर "तालिका में देखें" खोलें।
  3. ऊपर के menu से, और चित्र वाले डब्बों से, सारे page खोलें।
  4. ऊपर के menu से **Users** खोलें और किसी user पर दबाएँ।
  5. भाषा बदलें और phone पर भी खोलें।
  6. Notification में शीर्षक लिखें और बगल में झलक देखें। भेजें नहीं।
- **दिखना चाहिए:** user की जानकारी में हर install, किस तरह के कितने काम (export अलग), रोज़ का download, cloud की जगह और crash दिखें।
- **हाल:** जाँच बाक़ी
- **Test:** `AdminTest`, `PgTest` (असली Postgres पर 51 test पास, 30 दिसंबर 2026)

## B111 · एक phone एक ही बार, और एक phone पर कई users

- **समूह:** Website, सिर्फ़ owner; Android app
- **कहाँ:** Admin → Users → "साझा device"; user का अपना page
- **पहले:** app हटाकर दोबारा लगाने पर वही phone नया गिना जाता था। दूसरे user के login करते ही phone पहले user से हट जाता था।
- **क़दम:**
  1. नया build phone पर लगाएँ, login करें, 20 second रुकें। Users में अपने नाम पर दबाकर device की गिनती देखें।
  2. App हटाएँ (पहले ज़रूरी projects cloud में सेव कर लें, हटाने पर phone वाले मिट जाते हैं), दोबारा लगाएँ और उसी user से login करें।
  3. Logout करके दूसरे user से login करें, 20 second रुकें।
  4. Users में "साझा device" चुनें, फिर दोनों users के page खोलें।
- **दिखना चाहिए:** दूसरे क़दम के बाद भी device 1 ही रहे। तीसरे के बाद दोनों user अलग गिने जाएँ और दोनों पर "इसी device पर 1 और" लिखा हो।
- **सीमाएँ:** phone पूरा reset हो तो नया गिना जाएगा। Settings में गिनती भेजना बंद हो तो पता नहीं चलेगा। Debug और Play Store वाला app एक ही phone पर अलग गिने जा सकते हैं। पुराने install "device पता नहीं" लिखे दिखते हैं, गिनती में नहीं जुड़ते।
- **हाल:** emulator पर तीन बार install और दो users से जाँचा: phone एक ही गिना गया, users अलग। Phone पर install हुआ (30 दिसंबर, 15:25), आपकी जाँच बाक़ी; cloud server भी नए code से चलाना है
- **Test:** `PgTest.oneDeviceManyInstallsAndUsers`, `AdminTest`, `UsageSyncTest.phoneMarkIsSteadyAndOneWay`

## B112 · Dashboard: पूरी चौड़ाई और 3D रूप

- **समूह:** Website, सिर्फ़ owner
- **कहाँ:** `/admin`
- **क़दम:**
  1. Dashboard खोलें, ऊपर के दृश्य पर mouse घुमाएँ।
  2. नीचे जाएँ: रंगीन डब्बे, "नए users" का 3D graph, "ऐप कहाँ चलता है", "जुड़ने से लगातार इस्तेमाल तक"।
  3. Graph के किसी खंभे पर mouse रखें।
  4. Phone के browser में भी खोलें और graph को दाएँ-बाएँ खिसकाएँ।
- **दिखना चाहिए:** दृश्य किनारे से किनारे तक; पहाड़ अलग-अलग चाल से हिलें; हर खंभे पर उसका अंक; आज का खंभा सुनहरा; खंभे पर mouse रखने से नीचे तारीख़। Page दाएँ-बाएँ न खिसके।
- **हाल:** browser में 1 और 46 नमूने के users के साथ, बड़ी screen और mobile पर देखा

## B113 · Dashboard के जुगनू: हर एक असली user

- **समूह:** Website, सिर्फ़ owner
- **कहाँ:** `/admin`, सबसे ऊपर का दृश्य
- **क़दम:**
  1. जुगनुओं को कुछ देर देखें। Cursor किसी एक पर ले जाएँ, फिर हटाएँ।
  2. किसी जुगनू पर दबाएँ, फिर card के बाहर दबाएँ या Esc।
  3. Card में "पूरा page खोलें" दबाएँ।
- **दिखना चाहिए:** हर जुगनू पूरे दृश्य में अपनी राह घूमे; cursor आते ही वही रुके और नाम दिखे; दबाने पर उस user का card खुले। पिछले 7 दिन के ज़्यादा से ज़्यादा 60 users।
- **हाल:** browser में नमूने के 30 users के साथ जाँचा

## B114 · खाता बनाते समय नाम (ज़रूरी नहीं)

- **समूह:** Website
- **कहाँ:** `/signup`
- **क़दम:**
  1. नाम भरकर खाता बनाएँ। दूसरा खाता नाम ख़ाली छोड़कर बनाएँ।
  2. Owner login से Users खोलें, और ऊपर नाम से खोजें।
- **दिखना चाहिए:** दोनों खाते बनें। नाम वाला user नाम और छोटे ईमेल के साथ दिखे, दूसरा सिर्फ़ ईमेल से। पुराने users का नाम ख़ाली रहेगा।
- **हाल:** test और नमूने के खातों से जाँचा; cloud server नए code से चलाना है
- **Test:** `AccountTest.nameIsOptional`, `PgTest.usersSignupLoginAndUniqueEmail`

## B115 · App में login की अलग screen

- **समूह:** Android app
- **कहाँ:** Settings → आपका खाता → लॉगिन करो
- **क़दम:**
  1. Settings खोलें: वहाँ ईमेल और पासवर्ड के खाने नहीं, सिर्फ़ खाते की पट्टी दिखे। "लॉगिन करो" दबाएँ।
  2. ख़ाली छोड़कर "लॉगिन करो" दबाएँ। फिर ग़लत ईमेल लिखकर, फिर ग़लत पासवर्ड से।
  3. आँख वाले बटन से पासवर्ड देखें और छिपाएँ। सही पासवर्ड से login करें।
  4. Settings में "लॉगआउट" दबाएँ।
- **दिखना चाहिए:** ग़लती उसी खाने के नीचे लिखी आए; keyboard खुला हो तब भी दोनों खाने और बटन दिखें; login के बाद "लॉगिन है ✓"; लॉगआउट पहले पूछे।
- **हाल:** emulator पर नमूने के खाते से जाँचा; phone पर install हुआ (30 दिसंबर, 15:25), आपकी जाँच बाक़ी

## B116 · गाइड: Overlay और Layers

- **समूह:** Website, सिर्फ़ owner
- **कहाँ:** App guide → Overlay और Layers
- **क़दम:**
  1. बारहों options खोलें: Add overlay, To overlay, Transform, Arrange layers, Opacity, Mask, Blend mode, Remove background, Chroma key, Crop, Replace, Motion tracking।
  2. हर क़दम पर दबाएँ, और नीचे "पहले / बाद में" की रेखा खिसकाएँ।
  3. खोजें: "background hatana", "हरा पर्दा", "gol photo"।
- **दिखना चाहिए:** हर क़दम पर screen में सही बटन के चारों ओर पीला घेरा। खोज में क्रम से Remove background, Chroma key, Mask सबसे ऊपर।
- **हाल:** browser में जाँचा। इन options के tutorial video वाली script अभी नहीं बनी (अभी सिर्फ़ Adjust के)।
- **Test:** `GuideTest`; screens: `GUIDE=1 bash scripts/check.sh GuideLayers`

## B117 · गाइड: Text, और असली photo / video

- **समूह:** Website, सिर्फ़ owner
- **कहाँ:** App guide → Text; साथ में Adjust और Overlay भी
- **क़दम:**
  1. Text के पंद्रहों options खोलें: Add text, Text template, Style, रंग, किनारा, background, छाया, चमक, सीध और गोलाई, जगह, Font, Art, Animation, Text behind person, Auto captions।
  2. हर क़दम दबाएँ, और नीचे "पहले / बाद में" की रेखा खिसकाएँ।
  3. खोजें: "naam likhna", "गोल text", "typewriter", "बोली हुई बात"।
  4. Adjust के Brightness, Skin tone, Clarity और Overlay का Motion tracking खोलें।
- **दिखना चाहिए:** screens में आपका मंदिर वाला video और परिवार की photo; हर क़दम पर सही बटन के चारों ओर पीला घेरा। Motion tracking में नींद वाला sticker कुत्ते के साथ चले।
- **ध्यान:** ये screens git में नहीं जातीं (repo public है)। दूसरे computer पर `bash scripts/guide_media.sh`, फिर `bash scripts/guide_shots.sh` से बनेंगी।
- **हाल:** browser में जाँचा
- **Test:** `GuideTest`

## B118 · Video देखकर वैसा बनाओ

- **समूह:** Phone; अभी सिर्फ़ owner के चुने हुए खाते (B121)
- **कहाँ:** Home → "Make one like this"
- **क़दम:**
  1. Choose the reel से reel या CapCut का tutorial चुनें, फिर See what it needs।
  2. "What to shoot" पर सबसे ऊपर गिनती देखें, जैसे "You need 1 video"। हर card पर एक तस्वीर और दो-तीन बातें हों।
  3. More options खोलें: रोशनी की सलाह, Video / Photo बदलना, और ＋ Effect or animation। वहाँ "player 3" लिखें: 3D wall मिलेगा।
  4. Choose my … → माँगे गए video / photo चुनें।
  5. Add a song or sound: **Use the sound of this reel**, **Take the sound from another video**, और phone का गाना, तीनों आज़माएँ।
  6. Open in editor।
- **दिखना चाहिए:** tutorial हो तो app की screens छूट जाएँ और "This is a tutorial" के साथ बना हुआ हिस्सा लिखा आए। वही दृश्य कई बार हो तो एक ही card। बना हुआ video न मिले तो ऊपर पीली सूचना आए, और पट्टी खिसकाए बिना आगे न बढ़े। Reel की आवाज़ के लिए music की इजाज़त न माँगे।
- **सीमा:** text, sticker और effect ख़ुद नहीं आते। Tutorial के क़दमों की सूची: B122।
- **हाल:** user के अपने tutorial से emulator पर जाँचा; phone पर install है, आपकी जाँच बाक़ी
- **Test:** `BlueprintTest`

## B119 · Reel log (owner)

- **समूह:** Website, सिर्फ़ owner; phone से log
- **कहाँ:** Owner menu → Reel log
- **क़दम:**
  1. Phone पर login करके B118 चलाएँ, फिर यह page खोलें।
  2. तीन सूचियाँ देखें: "App पहचान नहीं पाया", "App में नहीं है", "है, पर दूसरे नाम से"।
  3. किसी नाम का हाल "बन रहा है" करें और नोट लिखकर सेव करें; page दोबारा खोलें।
  4. ऊपर का switch बंद करें, phone पर app दोबारा खोलकर B118 फिर चलाएँ।
- **दिखना चाहिए:** एक बार चलाने पर एक ही log (बनी या बीच में छोड़ी); बंद रहने पर नया कुछ न आए। Video, photo या file का नाम कभी न आए।
- **ध्यान:** user का login और Settings में usage sharing चालू हो, तभी log जाता है। Switch का असर app के अगली बार खुलने पर।
- **Server बंद हो तो:** reel चलाएँ, फिर `./gradlew :cloud:run` चलाकर app दोबारा खोलें (या 10 मिनट रुकें)। Log ख़ुद आ जाए, एक ही बार, और reel चलाने के असली समय के साथ। Phone में 20 तक रुकते हैं; logout या switch बंद होने पर मिट जाते हैं।
- **हाल:** emulator, test server और browser में जाँचा। Phone पर 20:52 वाला build है; आपकी जाँच बाक़ी
- **Test:** `AdminTest`, `PgTest`, `UsageSyncTest`

## B120 · Scripts page (owner)

- **समूह:** Website, सिर्फ़ owner
- **कहाँ:** Owner menu → Scripts
- **क़दम:** 1. "tutorial" खोजें। 2. Copy दबाकर Terminal में चिपकाएँ। 3. EN दबाकर अंग्रेज़ी देखें।
- **दिखना चाहिए:** 37 entries, 7 रंगीन समूह; हर एक में कब, नतीजा, समय और चलाने की line। Login के बिना न खुले।
- **ध्यान:** नई script बने तो `scripts/scripts_page.py` में जोड़ें; छूटने पर वह रुककर नाम बताती है।
- **हाल:** browser में जाँचा
- **Test:** `GuideTest`

## B121 · "Make one like this" किसे दिखे (owner)

- **समूह:** Website, owner; phone
- **कहाँ:** Owner menu → Reel log → "Make one like this" किसे दिखे
- **क़दम:**
  1. जिस email से phone पर login है, वही खाता चुनें; phone पर app दोबारा खोलें।
  2. Logout करें, और किसी दूसरे खाते से login करें।
  3. "सब users को" चुनें (पक्का करने को पूछेगा), फिर वापस "सिर्फ़ चुने हुए खातों को"।
- **दिखना चाहिए:** menu सिर्फ़ चुने हुए खाते पर दिखे; logout या दूसरे खाते पर न दिखे। शुरू में कोई चुना नहीं होता, इसलिए किसी को नहीं दिखता।
- **ध्यान:** website का owner email और app का खाता अलग हो सकते हैं; email की पुष्टि नहीं होती, इसलिए email से अपने आप owner नहीं माना जाता। असर app खोलने पर या 10 मिनट में।
- **हाल:** emulator और browser में जाँचा; phone पर install है, आपकी जाँच बाक़ी
- **Test:** `AdminTest`, `DevicesAndResetTest`

## B122 · Tutorial में क्या लगा, और हमारे app में है या नहीं

- **समूह:** Phone (चुने हुए खाते), owner का Reel log
- **कहाँ:** Make one like this → tutorial चुनें → See what it needs → नीचे "What was used to edit it"
- **क़दम:**
  1. "WATER HEALS ME" वाला tutorial चलाएँ।
  2. सूची देखें: Overlay, Remove background, Text, Text animation, Arrange layers पर ✅; 3D Scroller पर ❌।
  3. Back करके website के Reel log में वही reel खोलें।
  4. पट्टी से सिर्फ़ बना हुआ हिस्सा (0 से 4.5 s) चुनकर दोबारा चलाएँ: सूची फिर भी पूरी आए।
- **दिखना चाहिए:** हर option के नीचे हमारे app में उसकी जगह, और दाईं ओर tutorial का समय। ❌ वाले नाम log की "App में नहीं है" सूची में ख़ुद आएँ।
- **ध्यान:** पहली बार internet चाहिए: Google Play छोटा text reader लाता है। न मिले तो app कहता है कि कुछ मिनट बाद करें। पढ़ाई phone पर ही होती है। सिर्फ़ अंग्रेज़ी वाली CapCut जैसी screen; DaVinci जैसी desktop app नहीं।
- **Emulator:** M4 Mac पर Google का reader SME की वजह से गिरता है; emulator को `-qemu -append "arm64.nosme"` के साथ चलाएँ।
- **हाल:** सात असली tutorials के शब्दों पर test, एक पूरा emulator पर; phone पर install है, आपकी जाँच बाक़ी
- **Test:** `BlueprintTest`, `AdminTest`

## B123 · Logout पर blank page, और dialog का Close बटन

- **समूह:** Website; Phone
- **क़दम:**
  1. Website पर owner login करें, server को नए build के साथ दोबारा चलाएँ, page ताज़ा किए बिना Logout दबाएँ।
  2. Phone पर Make one like this → More options → ＋ Effect or animation खोलें।
- **दिखना चाहिए:** (1) login page अपने आप खुले, blank नहीं। (2) ऊपर ✕ न हो, नीचे दाईं ओर लिखा हुआ "Close" हो; app के बाक़ी dialog में भी यही।
- **हाल:** (1) browser में पुरानी file हटाकर दोहराया और ठीक पाया; (2) emulator पर जाँचा; phone पर install है, आपकी जाँच बाक़ी
- **Test:** `GuideTest`, `DialogRuleTest`

## B124 · Tutorial से पूरा बना video (script और phone)

- **समूह:** Phone (चुने हुए खाते), Mac की script
- **कहाँ:** Make one like this; `scripts/like_tutorial.sh`; Text → Animation → Loop → Scroll 3D / Scroll
- **क़दम:**
  1. Phone पर "WATER HEALS ME" वाला tutorial चुनें → See what it needs। ऊपर "Text behind the person" में अपना text लिखें।
  2. एक इंसान वाला video दें → Open in editor → play → Export।
  3. "Player 3" वाला tutorial (skhan) चुनें, चार या ज़्यादा photo दें।
  4. किसी भी text पर Loop → Scroll 3D और Scroll लगाएँ; export करके देखें।
  5. Mac पर: `bash scripts/like_tutorial.sh tutorial.mp4 meri.mp4`।
  6. पट्टी से सिर्फ़ बना हुआ हिस्सा चुनें; दायाँ सिरा खींचने पर Back न चले, और सूची पूरी आए।
- **दिखना चाहिए:** (2) text इंसान के पीछे लगातार चले, अलग-अलग पट्टी में हो और बदला जा सके; export में इंसान दोहरा न दिखे। (3) सबसे बड़े चेहरे वाली photo आगे कटी हुई, पीछे 3D दीवार और पानी। (4) preview और export एक जैसे।
- **हाल:** पाँच tutorials script से, दो emulator पर; पूरा हिसाब [tutorial-report.md](tutorial-report.md)। Phone पर install है, आपकी जाँच बाक़ी
- **Test:** `BlueprintTest`, `TextTemplateTest`, `EditorStringsTest`, `LikeFileTest` (script से)

## B125 · Preview में दो इंसान, और कटे इंसान का smooth किनारा

- **समूह:** Phone; Mac का export
- **कहाँ:** इंसान के पीछे text वाला कोई भी project (जैसे "Like this")
- **क़दम:**
  1. Project खोलकर play करें; बीच से, और cut की शुरुआत वाली clip से भी।
  2. रोककर पट्टी को आगे-पीछे खिसकाएँ।
  3. Export करके वही जगहें देखें, ख़ासकर हाथ और सिर के किनारे।
- **दिखना चाहिए:** एक ही इंसान, text ठीक पीछे; किनारा video के साथ चले, पुराना टुकड़ा पीछे न छूटे।
- **कारण:** preview में दो player चलते थे; अब कटा इंसान main player के ही frame से बनता है। कटाई एक second में 8 बार ही होती है; बीच का किनारा अब हिलने की दिशा से बनता है।
- **सीमा:** बहुत तेज़ झटके में एक-दो frame में हल्की झलक रह सकती है। किनारी (Stroke) वाली कटाई, और अलग जगह या अलग समय वाले overlay पुराने तरीक़े से चलते हैं।
- **हाल:** user की अपनी video पर emulator में, और Mac के export में जाँचा; phone पर install है, आपकी जाँच बाक़ी
- **Test:** `BlueprintTest`


## B126 · Background हटाने पर साफ़ किनारा

- **समूह:** Phone; Mac का export
- **कहाँ:** इंसान का background हटाया हुआ कोई भी overlay (Remove BG, या "Make one like this" से बना project)
- **क़दम:**
  1. पुराना project खोलें और background दोबारा हटवाएँ (Remove BG फिर चलाएँ या Export करें); पहली बार mask नए बनते हैं, इसलिए थोड़ा समय लगेगा।
  2. कटे हुए overlay को थोड़ा खिसकाएँ, या पीछे कोई चटख रंग रखें।
  3. बाँह, बाल, कंधे और कपड़े के किनारे पास से देखें; फिर export में वही जगहें देखें।
- **दिखना चाहिए:** बाँह और कपड़े के पास सफ़ेद या धुंधली लकीर बहुत कम; गोटा, चूड़ी और बाल बचे रहें।
- **कारण:** mask छोटा (224×384) और किनारे पर धुंधला था। अब वह असली तस्वीर की रेखाओं से कसा जाता है और दुगने नाप का है (`MatteEdge`)।
- **सीमा:** पारदर्शी घूँघट अब भी कई frame में कट जाता है, और हाथ की टोकरी या साथ का बच्चा कभी आधा आता है: यह AI model की पहचान है, किनारे की नहीं। Quick brush से घूँघट चुनकर हर frame पर चलाया: क़रीब एक second तक बचा, फिर चुनाव फ़र्श पर फैल गया।
- **हाल:** user की video पर Mac और emulator में mask जाँचे; export अभी नहीं देखा; phone पर install है, आपकी जाँच बाक़ी
- **Test:** `BlueprintTest`

## B127 · पूरी तरह editing app की screen वाला tutorial (frame वाली photo), और text reader का progress

- **समूह:** Phone (चुने हुए खाते); Mac की script
- **कहाँ:** Make one like this; `scripts/like_tutorial.sh`
- **क़दम:**
  1. "withbunny0" वाला tutorial (Diary frame, Blur, Camera click) चुनें → See what it needs।
  2. एक इंसान वाला video दें → Open in editor → play → Export।
  3. जिस phone पर text reader पहले कभी न उतरा हो, वहाँ क़दम 1 करते समय screen देखें; फिर internet बंद करके भी।
- **दिखना चाहिए:** (1) सिर्फ़ "1 video" माँगे; card में पूरी phone screen नहीं, सिर्फ़ player वाली तस्वीर हो। (2) पहले black & white video, बीच की पट्टी रंगीन, कोने में ● REC; फिर flash और camera की आवाज़; फिर धुँधली video पर सफ़ेद frame वाली वही video, जो छोटी होकर तिरछी हो। Frame और photo flash के साथ ही आएँ, देर से नहीं। (3) "Text reader उतर रहा है (सिर्फ़ एक बार)" और उसका %; न उतरे तो "दोबारा करें" बटन।
- **कैसे पहचानता है:** ऊपर Export और नीचे समय वाली पट्टी के बीच player है। वहाँ के शब्द क़दम नहीं माने जाते; शुरू में player में चला हिस्सा ही बना हुआ video माना जाता है।
- **सीमा:** Rectangle Out (transition) और Camcorder (effect) app में नहीं हैं; REC सिर्फ़ text है। समय वाली पट्टी न दिखे तो player नहीं मिलता और हिस्सा ख़ुद चुनना पड़ता है।
- **हाल:** छह tutorials पर पहचान जाँची; इस tutorial का preview और export emulator पर, export Mac पर भी। Reader का असली download नहीं देखा (emulator में पहले से है); phone पर install है, आपकी जाँच बाक़ी
- **Test:** `BlueprintTest`, `LikeFileTest` (script से)

## B128 · Tutorials से छूटी चीज़ें: Rectangle out, Camcorder, Sparkle grain, Drum roll, Rubik

- **समूह:** Phone; Mac का export
- **कहाँ:** Clip / Overlay → Animation → Cards (Rectangle out, Drum roll); Effects → Frames & 3D (Camcorder), Decor (Sparkle grain); Text → Font (Rubik)
- **क़दम:**
  1. Clip पर Rectangle out लगाएँ, लंबाई 1.5 second करें, play करें। फिर Drum roll।
  2. Effects में Camcorder जोड़ें, फिर Sparkle grain।
  3. Text का font Rubik करें। Export करके सब दोबारा देखें।
- **दिखना चाहिए:** Rectangle out में black & white video बाएँ से, रंगीन पट्टी दाएँ से आकर जुड़े, फिर flash के साथ पूरा रंग। Drum roll में video घूमते ड्रम की पट्टियों से खुले। Camcorder में REC की लाल बत्ती, चलता समय, battery, HD। Export preview जैसा।
- **साथ में:** "Diary frame" वाले tutorial का रूप (B127) अब असली Camcorder effect लगाता है।
- **हाल:** emulator का preview और export, और Mac का export आपस में मिलाए; phone पर 31 दिसंबर 14:57 को install हुआ, आपकी जाँच बाक़ी
- **Test:** `FxShaderTest`, `PhoneFxTest`, `BlueprintTest`

## B129 · Effect के slider, और Effect / Filter / Adjust पर keyframe

- **समूह:** Phone; Mac का export
- **कहाँ:** Effects → पट्टी चुनें → Adjust (slider) या Keyframe
- **क़दम:**
  1. 3D wall जोड़ें → पट्टी चुनें → Adjust: Intensity, Speed, Glow, Rotate, Size चलाएँ। Reset दबाएँ।
  2. Filter या Adjust की पट्टी जोड़ें → Keyframe → शुरू में मान 0% करें, playhead आगे ले जाकर 100% करें, play करें।
  3. ‹ और › से ◆ पर जाएँ, Remove करें; पट्टी को बीच से काटें; project बंद करके दोबारा खोलें; export करें।
- **दिखना चाहिए:** मान धीरे-धीरे बदले, पट्टी पर ◆ दिखें, काटने पर चाल न टूटे, दोबारा खोलने पर सब वैसा ही रहे।
- **सीमा:** Speed हर चलने वाले effect पर; Glow और Rotate सिर्फ़ 3D wall पर; Size 3D wall, Camcorder और Sparkle grain पर। Keyframe **पट्टी** पर है; सीधे clip पर लगे Filter / Adjust पर नहीं।
- **हाल:** emulator का preview और export, और Mac का export मिलाए; phone पर 31 दिसंबर 14:57 को install हुआ, आपकी जाँच बाक़ी
- **Test:** `FxTuneTest`, `FxSavedTest`

## B130 · Hard light, चमक वाला Stroke, overlay पर Sharpen / Clarity

- **समूह:** Phone; Mac का export
- **कहाँ:** Overlay → Blend mode → Hard light; Remove BG → Stroke → Glow; Overlay → Adjust
- **क़दम:** (1) photo overlay पर Hard light। (2) इंसान का background हटाकर Stroke → Glow, रंग और Size बदलें। (3) Overlay पर Brilliance, Sharpen, Clarity, Highlights, Shadows चलाएँ। Export करें।
- **दिखना चाहिए:** Glow इंसान के चारों ओर चमके और बाहर को घुले। Overlay पर पाँचों slider असर करें।
- **सीमा:** Sharpen पूरा (100) करने पर phone में Mac के export से थोड़ा तेज़ दिखता है।
- **हाल:** emulator और Mac पर मिलाए; phone पर 31 दिसंबर 14:57 को install हुआ, आपकी जाँच बाक़ी
- **Test:** `FxTuneTest`, `FxSavedTest`

## B131 · लिखे से आवाज़ (Text to audio)

- **समूह:** Phone
- **कहाँ:** Text चुनें → Text to audio
- **क़दम:** आवाज़ चुनें → Speed → Listen → Done → play → Export।
- **दिखना चाहिए:** Hindi text पर Hindi की आवाज़ें पहले आएँ, अंग्रेज़ी पर English। Done पर आवाज़ text की जगह से timeline में लगे। ☁ वाली आवाज़ को internet चाहिए।
- **कैसे:** phone के अपने बोलने वाले engine से; app ख़ुद कुछ बाहर नहीं भेजता।
- **हाल:** emulator पर English में बनी और timeline में लगी; Hindi और असली phone बाक़ी; phone पर 31 दिसंबर 14:57 को install हुआ, आपकी जाँच बाक़ी
- **Test:** नहीं (engine phone का है)

## B132 · Preview की हल्की file वाला ffmpeg crash

- **समूह:** Phone
- **कारण:** काम पूरा होने के बाद phone का encoder बंद होते समय process गिरा देता था, और app बनी हुई ठीक file भी फेंक देता था।
- **दिखना चाहिए:** लंबी video जोड़ने पर preview की तैयारी एक ही बार हो।
- **हाल:** test से जाँचा; crash के असली पल पर phone में देखना बाक़ी; phone पर 31 दिसंबर 14:57 को install हुआ, आपकी जाँच बाक़ी
- **Test:** `FfmpegDoneTest`

## B133 · गाने पर reel (raw video + गाना)

- **समूह:** Phone
- **कहाँ:** Smart tools → Best Clips → Reel on a song
- **क़दम:**
  1. ＋ से कुछ raw video और photo जोड़ें।
  2. गाना चुनें (phone से, या किसी video की आवाज़)। चुनते ही चुना हुआ हिस्सा बजे।
  3. दोनों पीले सिरे खींचें, बीच से पकड़कर पूरा हिस्सा खिसकाएँ, ‹ › से एक-एक beat खिसकाएँ, 15 / 30 / 60 s दबाएँ।
  4. Style चुनें → Make my reel → play → Export।
  5. वापस इसी screen पर आएँ → Make another mix।
- **दिखना चाहिए:** गाने की **एक ही** पट्टी; उँगली छोड़ते ही नया हिस्सा बजे। Reel उतनी ही लंबी जितना हिस्सा; कटाव beat पर; ज़ोर वाली beat पर transition या effect; एक ही photo लगातार दो बार न आए। दूसरा मेल अलग सजावट के साथ।
- **सीमा:** धीमे या बिना ताल वाले गाने में बराबर लंबाई के हिस्से बनते हैं और app यह बताता है। बहुत लंबी video के 12 हिस्से ही देखे जाते हैं। "Make another mix" पिछले मेल में किए बदलाव हटा देता है; app बंद होने पर चुनी चीज़ें याद नहीं रहतीं।
- **हाल:** emulator पर तेज़ और शादी style बनाकर export किए; phone पर 31 दिसंबर 14:57 को install हुआ, आपकी जाँच बाक़ी
- **Test:** `BeatReelTest`

## B134 · गाने पर reel: clip बदलना या उसी video से दूसरा पल

- **समूह:** Phone
- **कहाँ:** गाने पर reel से बना project → timeline पर clip चुनें → Replace
- **क़दम:**
  1. "गाने पर reel" से reel बनाएँ, timeline पर कोई clip छुएँ, नीचे की पट्टी में Replace दबाएँ।
  2. **अच्छे पल** में कोई झलक छुएँ: उसी video का दूसरा पल लगे और clip चलकर दिखे।
  3. नीचे वाली पट्टी पर पीला डिब्बा उँगली से खिसकाएँ: video का कोई भी हिस्सा चुनें।
  4. ऊपर की क़तार से दूसरी दी हुई video या photo छुएँ; ＋ Gallery से नई file लें।
  5. Done दबाएँ। फिर से Replace खोलकर कुछ बदलें और ✕ दबाएँ।
  6. Project बंद करके दोबारा खोलें, फिर Replace।
  7. कोई आम project (गाने पर reel से न बना) खोलकर Replace दबाएँ।
- **दिखना चाहिए:** Clip की लंबाई, transition, filter और effect वही रहें, इसलिए कटाव beat पर ही रहे और reel की कुल लंबाई न बदले। अच्छे पलों में reel में लगे हिस्से न आएँ। जो video / photo reel में नहीं लगी वह भी क़तार में दिखे। ✕ से पहले जैसा। दोबारा खोलने पर भी option मिले। आम project में पुराना Replace ही खुले।
- **सीमा:** Clip से छोटी video धीमी चलकर जगह भरती है (सबसे कम 0.25x)। App बंद होकर खुली हो तो अच्छे पल पहली बार ढूँढने में थोड़ा समय लगता है। इससे पहले बनी reel में यह popup नहीं आता, पुराना Replace आता है।
- **हाल:** emulator पर सारे क़दम जाँचे (Gallery, दोबारा खोलना और आम project भी); phone पर 31 दिसंबर 14:57 को install हुआ, आपकी जाँच बाक़ी
- **Test:** `BeatReelTest` (swapKeepsTheBeat, goodMomentsDoNotRepeat), `FxSavedTest` (beatReelIsRemembered)

## B135 · Video से audio निकालकर phone में save करना

- **समूह:** Phone
- **कहाँ:** Smart tools → Save audio from video; और editor में clip → Extract audio → Save to phone
- **क़दम:**
  1. Smart tools → Save audio from video → Choose a video।
  2. ▶ Listen दबाएँ। चाहें तो पीले सिरे खींचकर सिर्फ़ एक हिस्सा चुनें।
  3. File का नाम बदलें, MP3 / AAC / WAV चुनें → Save audio।
  4. Phone की Files या music app में Music / JugnuClip खोलकर बजाएँ।
  5. बिना आवाज़ वाली video और photo चुनकर देखें।
  6. Editor में 1x वाली clip चुनें → Extract audio → format चुनें → Save to phone।
- **दिखना चाहिए:** "Saved in Music / JugnuClip"; file उतनी ही लंबी जितना हिस्सा चुना। बिना आवाज़ वाली video या photo पर साफ़ संदेश। Extract audio पहले की तरह आवाज़ को अलग track पर भी रखता है।
- **सीमा:** चुनी हुई video की copy app में बनती है और screen से निकलते ही हटती है, इसलिए लंबी video के लिए phone में उतनी जगह चाहिए। Editor वाला save clip की असली आवाज़ रखता है, उस पर लगे voice effect नहीं। धीमी / तेज़ की हुई clip पर Extract audio पहले 1x करने को कहता है।
- **हाल:** emulator पर तीनों रूप, हिस्सा चुनना, सुनना और editor वाला save जाँचे; phone पर 31 दिसंबर 14:57 को install हुआ, आपकी जाँच बाक़ी
- **Test:** `SaveAudioTest`

## B136 · Graphs: point हटाना और आसानी से पकड़ना

- **समूह:** Phone
- **कहाँ:** Adjust → Graphs
- **क़दम:**
  1. Graph पर ख़ाली जगह छूकर दो-तीन point बनाएँ।
  2. किसी point को बस छुएँ (थोड़ा चूककर भी)।
  3. रंगों वाली क़तार में 🗑 दबाएँ।
  4. किनारे वाला point छुएँ और 🗑 देखें।
  5. Apply to all अब रंगों की क़तार में बाईं तरफ़ है, उसे चालू-बंद करें।
  6. Keyframe → अपनी curve के दोनों हैंडल पकड़कर खींचें।
- **दिखना चाहिए:** Point ठीक उँगली के नीचे बने; छूते ही चुना जाए (बीच में काला) और उँगली की ओर न कूदे। 🗑 चुना हुआ point हटाए; दोनों सिरे नहीं हटते, उन पर 🗑 हल्का रहे। Graph पहले से बड़ा।
- **वजह:** Point छूने की जगह से 12dp तक हटकर बनता था, पकड़ का घेरा छोटा था, और सिर्फ़ छूने से point चुना नहीं जाता था।
- **हाल:** emulator पर जाँचा; phone पर 31 दिसंबर 14:57 को install हुआ, आपकी जाँच बाक़ी। गाइड की Graphs वाली तस्वीर अभी पुराने रूप की है
- **Test:** `PhoneGradeTest` (graphDots)

## B137 · "4K" look और filter (dipp.14 की video से)

- **समूह:** Phone
- **कहाँ:** clip → Filters → Presets → 4K; सिर्फ़ रंग वाला filter: Filters → Trending → 4K
- **क़दम:**
  1. Clip चुनें → Filters → Presets → **4K** दबाएँ।
  2. Compare दबाए रखें, फिर छोड़ें।
  3. Intensity 50% करें, फिर 100%।
  4. Export करके देखें।
  5. अपना रंग बनाकर ＋ Save current as preset दबाएँ।
- **दिखना चाहिए:** किनारे तेज़, काला गहरा, रंग खिले हुए, preview और export में एक जैसा। Preset का नाम पूछने वाले dialog में ऊपर ✕ नहीं, नीचे दाईं ओर Cancel और Done।
- **मान:** video वाले ही: Brightness 11, Contrast 12, Saturation 30, Brilliance 29, Sharpen 100, Clarity 30, Warmth -8, साथ में नापकर बना 4K filter।
- **सीमा:** Resolution नहीं बढ़ता। चेहरे पर 100% पर त्वचा खुरदुरी लग सकती है, तब Intensity घटाएँ।
- **हाल:** computer पर असली editor की screen में जाँचा; phone पर 31 दिसंबर 15:47 को install हुआ, आपकी जाँच बाक़ी
- **Test:** `LibraryModelTest`

## B138 · White Line transition (dipp.14 की video से)

- **समूह:** Phone
- **कहाँ:** दो clips के बीच का निशान → Transitions → Trending / Basic → White Line, White Line Right
- **क़दम:**
  1. एक ही clip को दो बार लगाएँ, दूसरी पर 4K look लगाएँ।
  2. बीच में White Line लगाएँ, समय 0.4 s रखें, चलाएँ।
  3. White Line Right भी देखें, फिर export करें।
- **दिखना चाहिए:** पतली सफ़ेद खड़ी लकीर दाएँ से बाएँ (Right में बाएँ से दाएँ) जाए और उसके पीछे नई clip खुले। पहले / बाद दिखाने के लिए ठीक video जैसा।
- **हाल:** app के preview और Mac के export के frame मिलाए, एक जैसे; phone पर 31 दिसंबर 15:47 को install हुआ, आपकी जाँच बाक़ी
- **Test:** `JoinShaderTest`, `scripts/joinpro_compare.py`

## B139 · गाइड: Effects और Filters

- **समूह:** Website
- **कहाँ:** owner login → App guide → Effects और Filters
- **क़दम:**
  1. हिस्सा खोलें, दसों options एक-एक करके देखें।
  2. तीनों भाषाएँ बदलकर देखें; खोज में "4k", "पट्टी", "keyframe" लिखें।
  3. Adjust → Graphs खोलें।
- **दिखना चाहिए:** हर क़दम पर असली screen और सही जगह चमकता निशान। Graphs की तस्वीर नए रूप की (🗑, ऊपर Apply to all)।
- **हाल:** test server पर browser में जाँचा; आपके server को दोबारा चालू करने पर दिखेगा

## B140 · Listen दबाते ही गाना बजे

- **समूह:** Phone
- **कहाँ:** Smart tools → Best Clips → Reel on a song; और Save audio from video
- **क़दम:**
  1. लंबा गाना चुनें (3-4 मिनट, MP3 भी)।
  2. हिस्सा गाने के बीच या अंत में ले जाएँ, फिर Listen दबाएँ।
  3. जल्दी-जल्दी Listen / Stop दबाएँ।
  4. चुने हुए हिस्से के अंत तक सुनें।
  5. Save audio from video में भी यही करें।
- **दिखना चाहिए:** दबाते ही आवाज़, चुनी हुई जगह से; अंत पर अपने आप रुके।
- **वजह:** पहले हर बार चुना हुआ हिस्सा काटकर नई file बनती थी, तब बजता था। अब सीधे असली file बजती है। Reel भी असली गाने से बनती है; Save audio में नई file सिर्फ़ Save दबाने पर बनती है।
- **हाल:** emulator पर 0.03 सेकंड में शुरू हुआ (0:58 से भी); phone पर 31 दिसंबर 15:47 को install हुआ; MP3 गाने पर आपकी जाँच बाक़ी

## B141 · गाइड: Animation

- **समूह:** Website
- **कहाँ:** owner login → App guide → Animation
- **क़दम:**
  1. हिस्सा खोलें, आठों options देखें: In, Out, Combo, duration, Strips, Overlay animation, Transition, Transition duration।
  2. Transition खोलें, "पहले / बाद में" वाली रेखा खींचें।
  3. तीनों भाषाएँ बदलें; खोज में "जोड़", "smoke", "पट्टी" लिखें। Phone के browser में भी देखें।
- **दिखना चाहिए:** चलती animation के बीच की असली तस्वीर, हर क़दम पर सही जगह निशान। "ध्यान दें" में मोटे शब्द मोटे दिखें, `**` नहीं।
- **हाल:** test server पर computer और phone के नाप में जाँचा; आपके server को दोबारा चालू करने पर दिखेगा

## B142 · गाइड: Keyframe और Graphs

- **समूह:** Website
- **कहाँ:** owner login → App guide → Keyframe और Graphs
- **क़दम:**
  1. हिस्सा खोलें, नौ options देखें: Keyframe, Slow zoom, Move along a path, Fade with opacity, Graphs, Custom graph, Volume keyframe, Edit or remove keyframes, Speed curve।
  2. Slow zoom, Move और Fade में "पहले / बाद में" वाली रेखा खींचें।
  3. तीनों भाषाएँ बदलें; खोज में "ज़ूम", "slow motion", "रास्ता" लिखें।
  4. इन्हीं क़दमों से phone के app में एक slow zoom बनाकर देखें।
- **दिखना चाहिए:** हर क़दम पर असली screen और सही जगह निशान; लिखे हुए क़दम app से मेल खाएँ।
- **हाल:** test server पर browser में जाँचा; आपके server को दोबारा चालू करने पर दिखेगा

## B143 · गाइड: Sound

- **समूह:** Website
- **कहाँ:** owner login → App guide → Sound
- **क़दम:**
  1. हिस्सा खोलें, बारह options देखें: Add music, Sound effects, Sound from a video, Voiceover, Text to audio, Volume and mute, Fade, Audio cleanup, Voice effects, Extract audio, Beats, Auto ducking।
  2. तीनों भाषाएँ बदलें; खोज में "शोर", "गाना", "बीट" लिखें।
  3. इन्हीं क़दमों से phone के app में एक voiceover और Auto ducking लगाकर देखें।
- **दिखना चाहिए:** हर क़दम पर असली screen और सही जगह निशान। आवाज़ वाले options में "पहले / बाद में" की तस्वीर नहीं (एक जैसी होती); अपनी photo डालने पर वह दिखे।
- **हाल:** test server पर browser में जाँचा; आपके server को दोबारा चालू करने पर दिखेगा

## B144 · गाइड: Timeline

- **समूह:** Website
- **कहाँ:** owner login → App guide → Timeline
- **क़दम:**
  1. हिस्सा खोलें, पंद्रह options देखें: Play, Split, Trim, Delete, Duplicate / Copy, Rearrange, Speed, Freeze frame, Reverse, Replace, Crop, Rotate, Aspect ratio, Background, Collage।
  2. Crop, Rotate, Background और Collage में "पहले / बाद में" वाली रेखा खींचें।
  3. तीनों भाषाएँ बदलें; खोज में "काटना", "काली पट्टी", "slow motion" लिखें।
- **दिखना चाहिए:** हर क़दम पर असली screen और सही जगह निशान। जिन कामों में तस्वीर नहीं बदलती (Split, Trim…) वहाँ "पहले / बाद में" नहीं।
- **मिली हुई कमी:** Ratio में 1:1 और 4:5 पर Fill नहीं भरता था; ठीक हुआ, B146।
- **हाल:** test server पर browser में जाँचा; आपके server को दोबारा चालू करने पर दिखेगा

## B145 · 208 नई sound effects (कुल 223)

- **समूह:** Phone
- **कहाँ:** Sound → Sound effects; clip बिना चुने
- **क़दम:**
  1. ऊपर के समूह देखें: Jugnu special, Funny, Desi, Romantic, Beat, Action, Scary, Animals, City, Game & app, Nature; फिर पुराने पाँच।
  2. हर समूह में से दो-तीन आवाज़ें नाम दबाकर सुनें।
  3. खोज में "horn", "tabla", "funny" लिखें।
  4. एक आवाज़ Add ＋ से लगाएँ, timeline पर खिसकाएँ, export करके सुनें।
- **दिखना चाहिए:** 223 आवाज़ें (15 पुरानी वैसी ही)। कोई आवाज़ बाक़ी से बहुत तेज़ न हो, अंत में "टक" न हो। Export में भी सुनाई दे।
- **सुनने के लिए:** `tutorials/sounds/nayi-awaazein.mp4` (1 से 68) और `nayi-awaazein-2.mp4` (69 से 208), नाम और नंबर के साथ।
- **सीमा:** सब गणित से बनी हैं, record की हुई नहीं; जानवर, शहनाई और शंख जैसी आवाज़ें असली से थोड़ी अलग लग सकती हैं। Computer वाले app में ये नहीं दिखतीं। App क़रीब 6 MB बड़ा हुआ।
- **हाल:** emulator पर बजाई, लगाई और export में सुनाई दी; phone पर 31 दिसंबर 17:01 को install हुआ, आपकी जाँच बाक़ी
- **Test:** `SoundPackTest`; बनाना: `scripts/make_sounds.py` (+ `sounds_more.py`, `sounds_more2.py`)

## B146 · 1:1, 4:5, 5:4, 4:3 और 21:9 में Fill

- **समूह:** Phone
- **कहाँ:** clip बिना चुने → Ratio; और Export → Aspect Ratio
- **क़दम:**
  1. खड़ा video लगाएँ, Ratio → 1:1 चुनें।
  2. Fit दबाएँ, फिर Fill।
  3. 4:5, 5:4, 4:3, 21:9 भी देखें, फिर Original।
  4. Text, overlay और sticker लगाकर export करें।
  5. पुराना project खोलें जिसमें 1:1 था: खुलने पर वैसा ही रहे, Fill दबाने पर भरे।
  6. Smart tools → Best Clips → Reel on a song में 1:1 चुनकर reel बनाएँ।
- **दिखना चाहिए:** Fill में तस्वीर चारों किनारे तक, कोई पट्टी नहीं; Fit में पूरा video। Original पहले video के आकार पर लौटे। Export preview जैसा।
- **वजह:** पहले timeline सिर्फ़ 9:16 या 16:9 होती थी और 1:1 उसके बाहर का डिब्बा था, इसलिए पट्टी रहती थी। "Reel on a song" की 1:1 reel भी 9:16 बनती थी।
- **सीमा:** आकार बदलने पर लगे हुए text और overlay अपनी जगह के हिसाब से थोड़े खिसक सकते हैं।
- **हाल:** emulator और Mac के 1:1 और 4:5 export मिलाए, एक जैसे; phone पर 31 दिसंबर 17:01 को install हुआ, आपकी जाँच बाक़ी
- **Test:** `FrameSizeTest`, `PhoneProTest` (ratioWorks)

## B147 · Test docs: editor के हर option की जाँच

- **समूह:** Website (owner)
- **कहाँ:** Admin → Test docs
- **पहले:** website का server दोबारा चालू करें।
- **क़दम:**
  1. **जाँच शुरू करें** दबाएँ। App में लिखे क़दम चलाएँ; क़दम दबाने पर उसकी screen दिखती है।
  2. नीचे **ठीक है**, **गड़बड़ है** या **UI बदलना है** दबाएँ।
  3. गड़बड़ या बदलाव हो तो लिखें और **तस्वीर जोड़ें** से screenshot लगाएँ (चुनकर, खींचकर या paste करके; एक test में 12 तक)।
  4. **अगला test** दबाएँ। **A+** से अक्षर बड़े करें।
  5. **सारे test** पर लौटकर **गड़बड़ है** चुनें, फिर **सारी दिक़्क़तें copy करें**।
  6. Page बंद करके दोबारा खोलें।
- **दिखना चाहिए:** 146 test, 14 हिस्सों में। लिखा हुआ अपने आप सहेजा जाए, ऊपर "सहेज लिया" दिखे। दोबारा खोलने पर नतीजा, लिखाई, तस्वीर और अक्षरों का आकार वही मिले।
- **सीमा:** एक test का एक ही नतीजा रहता है; दो लोग वही test बदलें तो आख़िरी वाला रहेगा। HEIC तस्वीर नहीं चलती।
- **हाल:** test server पर computer और mobile आकार में जाँचा; आपके server को दोबारा चालू करने पर दिखेगा
- **Test:** `EditorTestsTest`

## B148 · Test docs: bug या सुझाव जोड़ना

- **समूह:** Website (owner)
- **कहाँ:** Admin → Test docs → Bug और सुझाव
- **क़दम:**
  1. **Bug या सुझाव जोड़ें** दबाएँ, Bug या सुझाव चुनें।
  2. एक पंक्ति में नाम, पूरी बात और editor का हिस्सा भरें, तस्वीर लगाएँ, **जोड़ें** दबाएँ।
  3. खुले page पर हाल बदलें: नया, चल रहा है, दोबारा जाँचें, हो गया, नहीं करना।
  4. सारे test पर लौटें, फिर **सारी दिक़्क़तें copy करें**।
- **दिखना चाहिए:** जोड़ने से पहले तस्वीर की झलक दिखे; जुड़ने पर सूची में सबसे ऊपर आए; "हो गया" वाले छिप जाएँ और **सब** दबाने पर दिखें; copy में भी आए।
- **हाल:** test server पर computer और mobile आकार में जाँचा; आपके server को दोबारा चालू करने पर दिखेगा
- **Test:** `EditorTestsTest`

## B149 · Roadmap: आगे का काम

- **समूह:** Website (owner)
- **कहाँ:** Admin → Roadmap
- **क़दम:**
  1. हाल के बटन और हिस्से से सूची छाँटें, कोई काम खोजें।
  2. किसी काम का **हाल** और **ज़रूरत** बदलें।
  3. **अपनी बात लिखें** में कुछ लिखें और तुरंत हाल भी बदलें।
  4. **नया काम जोड़ें** से अपना काम जोड़ें, फिर उसे हटाएँ।
  5. Page बंद करके दोबारा खोलें।
- **दिखना चाहिए:** 42 काम, हर एक का छोटा विवरण; हाल बदलते ही काम सही समूह में जाए; लिखा हुआ और हाल दोनों बने रहें। सूची वाला काम हटता नहीं, सिर्फ़ "नहीं करना" हो सकता है।
- **हाल:** test server पर computer और mobile आकार में जाँचा; आपके server को दोबारा चालू करने पर दिखेगा
- **Test:** `RoadmapTest`

## B150 · Test docs और Roadmap पढ़कर सुनाना

- **समूह:** Website (owner)
- **कहाँ:** Admin → Test docs → कोई test → सुनें; Admin → Roadmap → सब सुनें, या किसी काम पर सुनें
- **क़दम:**
  1. Test में **सुनें** दबाएँ।
  2. नीचे के player से रोकें, चलाएँ, अगला और पिछला हिस्सा सुनें, रफ़्तार 0.75x से 1.5x बदलें।
  3. बीच में **अगला test** दबाएँ।
  4. Roadmap में एक हिस्सा चुनकर **सब सुनें** दबाएँ, फिर किसी एक काम का **सुनें**।
  5. भाषा English करके फिर सुनें।
- **दिखना चाहिए:** जो क़दम या काम बोला जाए वही चमके और उसकी screen दिखे; page बदलते ही आवाज़ बंद हो; रफ़्तार याद रहे। निशान (→, ＋, ✂) शब्दों में बोले जाएँ।
- **सीमा:** आवाज़ browser और device की अपनी है, इसलिए हर जगह थोड़ी अलग। Hindi आवाज़ न हो तो page बताता है। सिर्फ़ internet वाली आवाज़ मिले तो player पर लिखा आता है कि लिखाई बाहर जाती है। रोककर चलाने पर वही वाक्य शुरू से बोलता है।
- **मिली हुई कमी:** "सब सुनें" पहले काम के बाद रुक जाता था (user, 31 दिसंबर)। अब player ख़ुद देखता है कि आवाज़ रुकी या अटकी, और अगले पर जाता है; एक वाक्य न बोले तो एक बार फिर कोशिश करके आगे बढ़ता है।
- **हाल:** Mac के असली Chrome में English और Hindi आवाज़ से 3 काम तक अपने आप चला, "पूरा हुआ" का इशारा गुम करके भी; जिस browser में रुका था उसमें आपकी जाँच बाक़ी; server दोबारा चालू करने पर दिखेगा
- **Test:** `RoadmapTest`, `EditorTestsTest` (page की सामग्री)

## B151 · App में editor के test: बोलकर सुनाए

- **समूह:** Phone (debug build)
- **कहाँ:** Editor → ऊपर REC
- **पहले:** Website पर Admin → Reel log में अपना खाता चुना हो ("Make one like this" वाला), और app में उसी खाते से login हो। Website का server नया हो।
- **क़दम:**
  1. **REC** दबाएँ। Test की सूची से एक test चुनें।
  2. Card का क़दम सुनें। **फिर से सुनें** दबाएँ, फिर ⏭ से अगला क़दम।
  3. ⊖ से card छोटा करें, क़दम चलाएँ, card दबाकर वापस खोलें।
  4. **ठीक है** दबाएँ। दूसरे test में **गड़बड़ है** दबाकर बोलें कि क्या हुआ, फिर REC रोकें।
  5. **बिना test के record करें** भी आज़माएँ।
- **दिखना चाहिए:** हर क़दम बोला जाए; "फिर से सुनें" पर वही आवाज़ दोबारा चले। "ठीक है" पर record रुके और सूची लौटे; "गड़बड़ है" पर record चलता रहे। Log में test का नाम, हर क़दम और नतीजा हो। दूसरे खातों में REC पहले जैसा सीधा शुरू हो।
- **सीमा:** आवाज़ phone की Text to speech की है; भाषा उतरी न हो तो internet चाहिए। App सिर्फ़ नतीजा भेजता है, लिखाई और तस्वीर website पर।
- **हाल:** emulator पर English में बोलना, Hindi सूची, नतीजा और log जाँचे; phone पर 31 दिसंबर 22:19 को install हुआ, Hindi आवाज़ और बाक़ी आपकी जाँच बाक़ी
- **Test:** `PhoneTestCardTest`, `EditorTestsParseTest`, `AdminTest`

## B152 · Offline में log और test

- **समूह:** Phone (debug build)
- **पहले:** internet के साथ एक बार test की सूची खोल लें।
- **क़दम:**
  1. Airplane mode चालू करें, REC → test चुनें → नतीजा दें।
  2. App पूरी तरह बंद करके खोलें।
  3. Internet चालू करें और एक मिनट रुकें।
- **दिखना चाहिए:** Offline में सूची खुले और नतीजा गिनती में आए; "Log phone में save है" लिखा आए। Internet आने पर log और नतीजा अपने आप website पर पहुँचें, उसी समय के साथ जब record हुआ था। Phone से log तभी हटे जब server ले ले।
- **हाल:** emulator पर ठीक: internet आने के 29 सेकंड में सब पहुँचा; phone पर 31 दिसंबर 22:19 को install हुआ, जाँच बाक़ी
- **Test:** `LogOutboxTest`

## B153 · User के हिसाब से test की report

- **समूह:** Website (owner)
- **कहाँ:** Admin → Test docs → User के हिसाब से
- **क़दम:**
  1. दो अलग खातों से app में कुछ test करें। Page खुला रखें।
  2. किसी नाम को दबाएँ, फिर **Report copy करें**।
  3. कोई test खोलकर **किसने क्या पाया** देखें, फिर **दोबारा जाँचने को कहें** दबाएँ।
- **दिखना चाहिए:** Page अपने आप 10 सेकंड में ताज़ा हो। हर user की अपनी progress, phone और समय। "दोबारा" के बाद वह test सबके app में फिर "बाक़ी" में आए। सब मिलाकर वाली गिनती में सबसे गंभीर नतीजा दिखे।
- **हाल:** test server पर computer और mobile आकार में जाँचा; आपके server को दोबारा चालू करने पर दिखेगा
- **Test:** `AdminTest`

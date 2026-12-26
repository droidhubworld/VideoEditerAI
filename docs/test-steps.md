# JugnuClip: phone पर जाँच के क़दम

हर fix और नए option को हाथ से जाँचने का तरीका। **हर काम का ढाँचा एक जैसा है**, ताकि बाद में इसी फ़ाइल से page या theme बनाना आसान रहे।

**ढाँचा (नया काम जोड़ते समय यही रखें):** `## नंबर · नाम`, फिर इसी क्रम में `समूह`, `कहाँ`, `पहले`, `क़दम` (1, 2, 3…), `दिखना चाहिए`, `Export`, `हाल`, `Test`। जो लागू न हो वहाँ `नहीं`।

**`हाल` के मान:** `जाँच बाक़ी` (app में है, phone पर देखना है) · `जाँच बाक़ी (26 दिसंबर 2026, 23:56 को install)` (बन गया, phone के app में नहीं) · `ठीक` (user ने phone पर देख लिया) · `गड़बड़` (नीचे वजह)।

**Phone पर अभी:** 26 दिसंबर 2026, 22:59 वाला JugnuClip (Effects की पट्टी समेत) और ReelBox (CPH2467)।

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
- **हाल:** जाँच बाक़ी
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
- **हाल:** जाँच बाक़ी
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
- **हाल:** जाँच बाक़ी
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
- **हाल:** जाँच बाक़ी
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
- **हाल:** जाँच बाक़ी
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
- **हाल:** जाँच बाक़ी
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
- **हाल:** जाँच बाक़ी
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
- **हाल:** जाँच बाक़ी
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
- **हाल:** जाँच बाक़ी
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
- **हाल:** जाँच बाक़ी (26 दिसंबर 2026, 23:56 को install)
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
- **हाल:** जाँच बाक़ी (26 दिसंबर 2026, 23:56 को install)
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
- **हाल:** जाँच बाक़ी (26 दिसंबर 2026, 23:56 को install)
- **Test:** नहीं (Android का GL हिस्सा, सिर्फ़ phone पर दिखता है)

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
- **हाल:** जाँच बाक़ी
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
- **हाल:** जाँच बाक़ी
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
- **हाल:** जाँच बाक़ी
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
- **हाल:** जाँच बाक़ी (26 दिसंबर 2026, 23:56 को install)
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
- **हाल:** जाँच बाक़ी (26 दिसंबर 2026, 23:56 को install)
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
- **हाल:** जाँच बाक़ी (27 दिसंबर 2026, 00:10 को install)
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
- **हाल:** जाँच बाक़ी (27 दिसंबर 2026, 00:22 को install)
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
- **हाल:** जाँच बाक़ी (27 दिसंबर 2026, 00:50 को install)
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
- **हाल:** जाँच बाक़ी (27 दिसंबर 2026, 00:50 को install)
- **Test:** `PhoneSheetTest.crop`, `rotate`, `background`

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

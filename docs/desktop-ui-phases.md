# Desktop UI: design की 61 images, group और phase (22 दिसंबर 2026)

**पहले पढ़ें:** [desktop-ui-guide.md](desktop-ui-guide.md) (हाल, नियम, image से मिलाने का तरीका, code का नक़्शा, जाँच)।

IMAGE_FOLDER: `/Volumes/MyExternalDrive/JugnuClip/Editer UI/DESKTOP IMAGE/`

(ऊपर की line `scripts/design_compare.py` भी पढ़ती है; folder बदले तो यहीं बदलें।) नंबर D1–D61 इसी file की आख़िरी सूची से मिलते हैं।
App की तरफ़ की बातें चलते desktop app को देखकर (22 दिसंबर) और code से लिखी हैं। Phase 11 की images सिर्फ़ छोटे आकार में देखी हैं।

**निशान**
- ✅ बना है
- 🎨 काम करता है, बस रूप design जैसा नहीं
- 🔧 पीछे का काम भी बनाना होगा (सिर्फ़ UI से नहीं चलेगा)
- ⚪ बटन है पर "Coming soon"
- ❌ app में दिखता ही नहीं

**हर phase का नियम:** एक phase = UI पूरा + जो हिस्सा चल सकता है वह चलता हुआ + बाक़ी पर "Coming soon"। फिर build, tests, user की जाँच, तब अगला phase। Phone का UI नहीं छूना।

| Phase | Group | Images | गिनती | हाल |
|---|---|---|---|---|
| 1 | मुख्य ढाँचा और timeline | D1, D2, D3, D4, D37, D38 | 6 | ✅ बना, user की जाँच बाक़ी |
| 2 | Menu bar और right-click | D5, D6, D7, D47 | 4 | ✅ बना, user की जाँच बाक़ी |
| 3 | बायाँ panel (libraries) | D8–D12, D16–D19, D22, D24 | 11 | ✅ बना, user की जाँच बाक़ी |
| 4 | Video clip का Inspector | D26, D27, D28, D45, D46 | 5 | ✅ बना, user की जाँच बाक़ी |
| 5 | Text, sticker, transition, effect, preset का Inspector | D13, D14, D15, D20, D21, D23, D25 | 7 | ✅ बना, user की जाँच बाक़ी |
| 6 | Audio का Inspector | D29, D30, D31 | 3 | ✅ बना, user की जाँच बाक़ी |
| 7 | Background | D34, D35, D36 | 3 | ✅ बना, user की जाँच बाक़ी |
| 8 | Preview पर काम और panel की सुविधा | D40, D48 | 2 | ✅ बना, user की जाँच बाक़ी |
| 9 | Dialog और Project Hub | D32, D33, D39, D41, D43, D49 | 6 | ✅ बना, user की जाँच बाक़ी |
| 10 | Captions | D42, D44 | 2 | ✅ बना, user की जाँच बाक़ी |
| 11 | Pro tools | D50–D61 | 12 | ✅ सात बने, पाँच बाक़ी; user की जाँच बाक़ी |

---

## Phase 1 — मुख्य ढाँचा और timeline (✅ code तैयार, 22 दिसंबर; असली app में user की जाँच बाक़ी)

| चीज़ | अब |
|---|---|
| Thumbnail, ruler | ✅ |
| Media panel | ✅ All / Import / Overlay, खोज, +, क्रम (जोड़ने का / नाम / लंबाई), tile पर समय, आख़िर में import खाना। Tile पर click: timeline पर हो तो वहाँ ले जाता है, नहीं तो जोड़ता है। Tile को mouse से timeline पर खींच सकते हैं |
| Dock | ✅ 8 नाम। Elements के काम Overlay chip और Tools menu में; Split screen Tools menu में (Coming soon) |
| Track | ✅ Effects, B-Roll, Video 1, Audio 1 (video की अपनी आवाज़), Voiceover, Music 1 हमेशा; Text और Captions तभी जब उनमें कुछ हो |
| Track के बटन | ✅ आवाज़, ताला, overlay की आँख; ⚪ Video 1 की आँख (preview और export दोनों का काम चाहिए) |
| Toolbar बाएँ | ✅ Undo, Redo, Select, Split, Crop, Delete, Marker, Mic; mouse रोकने पर नाम और key |
| Toolbar दाएँ | ✅ Snap, Beat / waveform, zoom, Fit |
| ख़ाली project | ✅ तीनों संदेश; Finder से फ़ाइल खींचकर डालना |
| Waveform और beat | ✅ असली आवाज़ से |
| Header | ✅ "Export"; ⚪ Editing, Shortcuts, Settings (Phase 9) |

**Design से फ़र्क़:** B-Roll / Overlay पट्टी Video 1 के ऊपर है (असल में वह video के ऊपर ही दिखती है); audio पट्टियों पर आँख नहीं है (आवाज़ वाला बटन वही काम करता है)।

**Keyboard:** V चुनना, C काटना, Delete, M निशान, R voiceover, S snap, Shift+Z fit, Space चलाना, ⌘Z / ⇧⌘Z, ← → एक frame (Shift के साथ 1 second), Home, End, Esc।

## Phase 2 — Menu bar और right-click ✅ (22 दिसंबर 2026; user की जाँच बाकी)

Mac पर menu screen के ऊपर वाली पट्टी में; Windows / Ubuntu पर window के अंदर गहरे रंग की पट्टी में।

| Menu | चलता है | Coming soon |
|---|---|---|
| File | New, Open, Recent ▸, Save, Save as, Import, Export, Project details, Quit | XML export |
| Edit | Undo, Redo, Cut, Copy, Paste, Split, Delete, Duplicate, Select all, New blank scene | — |
| View | Zoom in/out, Fit, Full screen, Safe zone और grid, Beat dots, Timecode में frame, Preview quality | — |
| Tools | Text, Sound, Sticker, Overlay, Captions, Voiceover, Canvas, Aspect ratio ▸, Autocut, Best Clips | Original / 4:3 / 21:9 / Fit-Fill, Pro tools ▸ |
| Window | Project media, Preview, Inspector, Timeline (दिखाना / छिपाना), Reset layout | Workspace |
| Help | Keyboard shortcuts, About | User guide, Tutorials, Report a problem, Updates |

- Media पर right-click: Add, Add as overlay, Rename, Show in folder, Delete ✅
- Timeline की clip / overlay / आवाज़ पर right-click ✅; Freeze frame और Compound clip 🔧 Coming soon
- खाली जगह पर right-click: Paste, Select all, Import, New blank scene (design में नहीं, अपना)

**Shortcuts system के हिसाब से** (keys भी, लिखावट भी): Mac ⌘ ⌥ ⇧; Windows / Ubuntu Ctrl, Alt, Shift।

| काम | Mac | Windows | Ubuntu |
|---|---|---|---|
| Redo | ⇧⌘Z | Ctrl+Shift+Z | Ctrl+Shift+Z |
| Quit | ⌘Q | Alt+F4 | Ctrl+Q |
| Delete | ⌫ | Del | Del |

Design से जानबूझकर अलग: Replace = Shift+R (R पर voiceover है), Freeze frame = Shift+F (F पर full screen है)।

## Phase 3 — बायाँ panel (libraries) ✅ (22 दिसंबर 2026; user की जाँच बाक़ी)

Code: `ui/desktop/library/` (हर tab की अपनी file)। हर tab में खोज, क्रम का बटन, और + या timeline पर खींचकर जोड़ना।

| Tab | Images | चलता है | Coming soon |
|---|---|---|---|
| Audio | D8, D9, D10 | My audio / Music / Sound FX; ▶ से सुनना (timeline में डाले बिना), + playhead पर, खींचकर किसी भी समय पर; right-click: Add to timeline, Add to track ▸, Rename, Show in folder, Delete; Import; 15 अपने sound effects 5 chips में | Online music library |
| Voiceover | D11 | पुराने takes, ⭐ पसंद, + ; Record का popup: mic चुनना, 3-2-1, level, Start / Stop, Cancel (take फेंक दो), Done; खिसकने वाला teleprompter: रफ़्तार, अक्षर, दर्पण, pin, आकार; Beat sync का switch | — |
| Text > Titles | D19 | Default text; 4 title सीधे clip पर | Neon Glow, Minimal Lower Third, Typewriter Quote, Retro |
| Text > Captions | D16 | Auto captions (भाषा, अनुवाद, चुप्पी हटाना, विराम चिह्न), SRT / VTT import, style, सूची (click = वहाँ जाओ, पेंसिल = बदलो) | — |
| Text > Templates | D18 | Subscribe, Travel chapter, Outro जैसे तैयार नमूने | Neon Vlog Intro, Lower Third, Retro Title Pack |
| Stickers | D17 | Stickers / GIFs / Emoji, chips, अपनी file import | — |
| Effects | D12, D14 | Video effects: clip पर click या खींचकर, chips से | Body effects (Audio effects Phase 6 में चालू हो गए) |
| Transitions | D22 | All / Fade / Slide / Zoom / Glitch; दो clip के जोड़ पर खींचो या click; समय की slider, Apply to all | — |
| Presets | D24 | मेरे presets (हर project में मिलते हैं), Color, Filters, Bundles; सेव, नाम, हटाना, ⭐ | `.cube` LUT, audio preset |

**कार्ड कहाँ लगता है:** click = चुना हुआ overlay, नहीं तो चुनी clip, नहीं तो playhead वाली clip। खींचकर छोड़ना = उस जगह की मुख्य video clip (overlay पर छोड़ना अभी नहीं)।

**Design से जानबूझकर अलग:**
- नाम एक ही भाषा में (design में "टेक्स्ट (Text)" दोनों साथ हैं; app में भाषा user चुनता है)।
- Transitions में design जैसे ऊपर tab और नीचे chip दोनों हैं; दोनों एक ही चीज़ चुनते हैं।
- Captions में कम बदलने वाले विकल्प (आवाज़ कहाँ से, अनुवाद) ऊपर के slider-icon में हैं, ताकि सूची को जगह मिले।
- Sound FX के नाम और आवाज़ें हमारी अपनी हैं, design वाली नहीं।
- बहुत छोटी खिड़की में नीचे की सलाह वाली पट्टी छिप जाती है।

**साथ में ठीक हुआ:** Rename / Save as के box में cursor अपने-आप जाता है और Enter / Esc चलते हैं; record का popup बंद होने पर shortcuts चलते रहते हैं; voiceover रिकॉर्ड करने से music नहीं हटता; project खुलते ही Fit सही चौड़ाई से।

**असली app में देखना बाक़ी:** mic का नाम और level, sound effects सुनने में कैसे हैं, अपने असली project पर auto captions।

## Phase 4 — Video clip का Inspector ✅ (22 दिसंबर 2026; user की जाँच बाक़ी)

Code: `ui/desktop/inspector/` (हर tab की अपनी file)। मुख्य clip और overlay (photo / video) दोनों पर यही Inspector; photo में Speed tab नहीं।
Desktop पर अब phone वाली sheet नहीं खुलती: toolbar या menu से Adjust / Speed / Mask दबाओ तो यही tab खुलता है।

| जगह | चलता है | Coming soon |
|---|---|---|
| ऊपर | ON / OFF (बंद = clip वैसी दिखे जैसी जोड़ी थी; बदलाव बचे रहते हैं, export भी वही मानता है), ↶ और नीचे Reset (पूरी clip), Delete clip | — |
| Basic (D26) | Scale, Position X / Y (px), Rotation (हर degree), 90°, Flip दोनों ओर, Opacity, Keyframe जोड़ो / हटाओ, Volume (200% तक), Fade in / out, और बाक़ी औज़ार (Crop, Remove background, Replace, Effects, Transitions, Extract audio) | Anchor point, Stabilize, Face retouch |
| Animation (D45, D46) | पाँचों चीज़ों के keyframe (पिछला / अगला), graph editor: चाल के बटन, cyan handle से अपनी curve, preview पर motion path; clip animation In / Out / Combo | Motion blur |
| Adjust (D27, D28) | Auto color enhance, Filter, 11 रंग-रोशनी की slider, Sharpen, Vignette; **Curves** (RGB, लाल, हरा, नीला; खींचो = नया बिंदु, दो click = हटाओ); **Wheels** (Shadows, Midtones, Highlights + Brightness), Apply to all | Color LUT (`.cube`) |
| Speed (D27, D28, D45) | 0.1x–5x, नतीजे की लंबाई लिखकर, Reverse, ramp के 9 नमूने और अपना graph | Smooth slow motion, pitch बदलना (अभी हमेशा असली pitch) |
| Mask (D27) | 12 आकार, Size, Width (गोला → oval), Feather, Rotation, X / Y, Invert; preview पर रेखा खींचकर | — |

हर slider: एक खींचना = एक Undo; नंबर वाले खाने में लिखो + Enter, ↑ ↓ से थोड़ा-थोड़ा (Shift = 10 गुना); नाम पर दो click = असली मान।

**Design से जानबूझकर अलग:**
- नाम एक ही भाषा में। ON / OFF पूरी clip का है, tab-tab का नहीं।
- Speed 100x की जगह 5x तक (preview और phone export की सीमा)।
- Volume और fade भी Basic में हैं (design में नहीं, app में पहले से थे)।
- "Remove background", "Crop" जैसी जो चीज़ें app में हैं पर design में नहीं, वे Basic के नीचे "More tools" में।
- Curves, Wheels, घुमाव और ON / OFF phone के बटन में नहीं हैं, पर desktop से बना project phone पर वैसा ही export होता है।

**Preview और export एक रहें:** जगह `model/Framing.kt` (`spot`), रंग `model/Grade.kt` (`table`), OFF `model/Shown.kt`। इन्हें `Tools/makereel.py` (`free_fit`, `grade_filter`) और Android का `tools/makereel/` भी मानते हैं। एक जगह हिसाब बदलो तो **तीनों** में बदलो।

**असली app में देखना बाक़ी:** असली video पर रंग और curve की रफ़्तार, reverse, एक पूरा export; Android 13 से पुराने phone पर curves / wheels preview में नहीं दिखते (export में दिखते हैं)।

## Phase 5 — बाक़ी चीज़ों का Inspector ✅ (22 दिसंबर 2026; user की जाँच बाक़ी)

बाएँ panel से कुछ भी जोड़ो (title, sticker, effect, transition, preset) या timeline पर उस पर click करो: दाईं ओर उसका अपना Inspector खुलता है। Desktop पर phone वाला text / transition panel अब नहीं खुलता।

| Inspector | चलता है | Coming soon |
|---|---|---|
| Text: Basic (D15) | कई line का खाना, 4 font, size, B / I / U / TT, align (दो line हों तब), रंग (5 + अपना + hex), opacity, outline, shadow, box, जगह, घुमाव, कब से कब तक | Justify |
| Text: Style (D14) | 6 तैयार रूप, एक रंग / gradient, outline, shadow, box और glow की अपनी slider | Curved text |
| Text: Animation (D20) | In 9, Out और Loop (चलते नमूने), समय 0.1–3s | — |
| Sticker (D21) | Scale 0–200%, opacity, जगह, घुमाव, flip, keyframe, animation | Anchor point |
| Transition (D23) | समय 0.1–3s, 4 चाल, सब cut पर लगाओ, ON / OFF, चलाकर देखो; ख़ाली cut पर click = बाएँ से चुनो | Center / End at cut |
| Effect (D13) | कितना (0–100%), warmth, vignette, color tint, ON / OFF | Softness, Glow radius, Film grain |
| Preset (D25) | कितना (0–100%), exposure, contrast, saturation, Color wheels खोलो, ON / OFF | Color space, मूल रंग बचाना |

**Preview पर text:** click = चुनो, खींचो = खिसकाओ (बीच में चिपकता है), कोने = size, नीचे का गोला = घुमाओ, दो click = लिखो। **Timeline पर:** हर text की अपनी पट्टी; चुनो तो पीली, किनारे खींचकर उसका समय। Delete सिर्फ़ चुनी चीज़ हटाता है, clip नहीं; Ctrl / ⌘ + D text की नक़ल।

**Design से जानबूझकर अलग:**
- Transition हमेशा cut से शुरू होता है (preview और export दोनों यही जानते हैं), इसलिए "Start at cut" चुना रहता है।
- Font system के हैं (Sans, Serif, Mono, Script); design वाला Poppins app में नहीं है। इसलिए Android और desktop पर अक्षर थोड़े अलग दिख सकते हैं।
- एक clip पर एक ही effect (पहले जैसा)।
- Warmth, vignette और tint clip के अपने रंग हैं, effect OFF करने पर भी रहते हैं।

**Preview और export एक रहें:** text का रूप और चाल `model/TextLook.kt` + `ui/TextPaint.kt` में है; वही हिसाब `Tools/textanim/rich.js` और Android `CardRenderer.kt` में। Effect की मात्रा, transition की चाल: `model/Effects.kt`, `Transitions.kt`, `FxShader` ↔ `makereel.py`। एक जगह बदलो तो **तीनों** में।

**असली app में देखना बाक़ी:** असली video पर text खींचना, एक पूरा export, phone पर export।

## Phase 6 — Audio का Inspector ✅ (22 दिसंबर 2026; user की जाँच बाक़ी)

Timeline पर गाना, voiceover या निकाली हुई audio चुनो: दाईं ओर **Audio Inspector** खुलता है।

| Tab | चलता है | Coming soon |
|---|---|---|
| ऊपर | ON / OFF (बंद = आवाज़ mute), Reset (खुले tab का), Delete clip | — |
| Basic (D31) | Volume 0–200% (dB भी), Fade in / out, Noise reduction + तीव्रता, beat बिंदु दिखाना, Speed 0.5x–2x | Voice isolation |
| Beat Sync (D29) | कितनी beat मिलीं + BPM, Find beats, मुख्य (हर चौथी) / सभी beat, बिंदु का रंग, दिखाना, चिपकाना, "इन beat पर video काटें" | Sensitivity |
| Cleanup & EQ (D30) | Noise reduction, Hum removal, Enhance voice, 5 EQ प्रीसेट, 5 band ±12 dB, Low cut, Echo reduction | — |
| Voice (D30) | Original + 10 आवाज़ें, Pitch ±12, Mix | Formant, Auto-tune |

**Timeline पर:** चुनी आवाज़ के ऊपरी कोनों के गोले खींचकर fade in / out; fade तिकोन से दिखता है। बाएँ Effects > Audio effects के card भी अब लगते हैं (चुनी आवाज़, नहीं तो overlay / clip पर)।

**कैसे काम करता है:** Speed, cleanup, EQ और आवाज़ के effect से आवाज़ की **नई file** बनती है (server `POST /process-audio` → `jobs/AudioProcess.kt`; filter `core/.../audio/AudioChain.kt`)। असली file `Voice.original` में रहती है, हर बदलाव उसी से बनता है। इसलिए preview और export अपने-आप एक जैसे हैं। Slider छोड़ने पर लगती है। Preview अब fade और 200% तक की आवाज़ भी सुनाता है (पहले server इन्हें छोड़ देता था)।

**Design से अलग:** "Vintage radio" और "Megaphone" आवाज़ें नहीं जोड़ीं (app की अपनी 10 हैं); timeline के ऊपर अलग "Beat-Sync" बटन नहीं (beat वाला बटन पहले से है); beat tab के नीचे वही Reset / Delete clip हैं।

**असली app में देखना बाक़ी:** असली गाने पर beat, सुनकर cleanup / EQ / आवाज़ें, speed के बाद export।

## Phase 7 — Background ✅ (22 दिसंबर 2026; user की जाँच बाक़ी)

खुलता है: Tools menu > Background, या कुछ न चुना हो तो दाएँ panel का बटन। पूरे project पर लगता है।

| Tab | चलता है |
|---|---|
| ऊपर | ON / OFF (चुनाव याद रहता है), Reset, Remove |
| Blur (D35) | None, 10–100% के बटन और slider |
| Color (D34, D36) | 15 रंग, eyedropper (preview पर बड़ा करके दिखाने वाला गोला), hex, हाल के 7 रंग, गहराई |
| Gradient (D34) | 6 तैयार, अपने दो रंग, कोण, सीधा / गोलाकार |
| Image (D34) | अपनी तस्वीर, 6 texture (अपने बनाए: `scripts/make_backgrounds.py`), Fill / Fit, धुंधलापन, चमक |

**लिखावट:** `model/CanvasBack.kt`. Export: gradient / texture / बदली हुई तस्वीर पहले एक PNG बनती है (`makereel.py` `bake_canvas`, Android `BackgroundImage.kt`)।

**Design से अलग:** "Apply to all clips" switch नहीं (background हमेशा पूरे project का है); eyedropper सिर्फ़ preview से, पूरी screen से नहीं।

## Phase 8 — Preview और panel ✅ (22 दिसंबर 2026; user की जाँच बाक़ी)

| जगह | चलता है |
|---|---|
| Panel | बीच की लकीरें खींचकर बाएँ / दाएँ panel की चौड़ाई और timeline की ऊँचाई; app याद रखता है |
| Preview के ऊपर | Zoom 25–200% / Fit, Guides (safe zone) |
| Preview पर | घुमाने का गोला (0/90/180/270 पर चिपकता है), right-click: Copy frame, Snapshot, Fit, Fill, Reset, Split |
| नीचे | Seek पट्टी पर hover = छोटी तस्वीर + समय; I / O निशान; Loop (निशानों के बीच); Mute; Snapshot (`Pictures/JugnuClip`) |

**Coming soon / नहीं बना:** preview अलग window में (undock), 8 resize handle (कोने से zoom पहले जैसा), brand watermark preset, निशान वाले हिस्से का ही export।
**ध्यान:** snapshot / copy preview के screen वाले नाप में है, export resolution में नहीं।

## Phase 9 — Dialog, Settings, Project Hub ✅ (22 दिसंबर 2026; user की जाँच बाक़ी)

| हिस्सा | चलता है |
|---|---|
| Export dialog | Resolution, frame rate, aspect ratio, codec (H.264 / H.265), quality, watermark, अंदाज़न साइज़, फ़ाइल की जगह, कम disk की चेतावनी |
| Progress dialog | %, बीता और बचा समय, रोकना, फिर शुरू, folder खोलना; "Details" से log वाला पुराना panel |
| Settings | Auto save, भाषा, जगह साफ़ करना, shortcuts |
| Missing media | खोई फ़ाइल ढूँढना; उसी folder की बाक़ी फ़ाइलें अपने आप जुड़ती हैं |
| Project Hub (Home) | नया project, 16:9 / 9:16 / 1:1 preset, खोज, project cards (खोलें, editor, हटाएँ) |

Unsaved changes वाला dialog पहले से था। **Coming soon:** MOV / GIF, ProRes, बिना आवाज़ export, hardware acceleration, YouTube / Instagram upload, जगह बदलना, proxy, caption template, colour preset, cloud project।
**ध्यान:** progress dialog compile हुआ है, असली export के साथ देखा नहीं गया।

## Phase 10 — Captions editor ✅ (22 दिसंबर 2026; user की जाँच बाक़ी)

खुलता है: Text → Captions → "सारे कैप्शन बदलें"। दाएँ panel में तीन tab:

| Tab | चलता है |
|---|---|
| Lines | हर line का text, शुरू / आख़िर 0.1s से, बाँटना, जोड़ना, हटाना, playhead पर नई line, ढूँढो-बदलो, SRT निकालना (project folder में `captions.srt`) |
| Style | बने हुए 14 style |
| Animation | पूरी line / एक-एक शब्द / typing वाले style; आना, जाना और लगातार की चाल (23 दिसंबर) |

पहले से था: auto captions, SRT / VTT import (Phase 3)।
**Coming soon:** अपना font, size, रंग, outline, shadow (इनके लिए preview और export दोनों का renderer बदलना होगा)।

## Phase 11 — Pro tools ✅ सात बने, पाँच बाक़ी (22 दिसंबर 2026; user की जाँच बाक़ी)

खुलता है: Inspector (कुछ न चुना हो) → "Pro tools", या Tools menu → "Pro tools"।

| Tool | चलता है | Coming soon |
|---|---|---|
| Markers और chapters (D59) | playhead / ताल पर निशान, नाम, `chapters.txt` निकालना | रंग, खोज |
| Auto ducking (D60) | voiceover या caption के समय `music` वाली आवाज़ धीमी; हटाना | हमला / छोड़ने का समय |
| Scene cut (D57) | चुनी video में shot बदलना ढूँढना (हर 0.5s), काटना | dissolve पहचान |
| Audio mixer (D50) | Video / Voiceover / Music / SFX / Overlay की आवाज़ | — (Solo, balance, limiter, meters बन गए) |
| Video scopes (D52) | histogram, RGB waveform | vectorscope |
| Text से editing (D55) | caption line काटो = video का वही हिस्सा हटे | filler शब्द |
| Reframe (D54) | 9:16 / 1:1 / 4:5 / 16:9 | चेहरे के साथ चलना |

**पूरे Coming soon:** export queue (D61), proxy (D51), nested sequence (D58), motion tracking (D53), multi-cam (D56)।
**ध्यान:** ducking timeline के "music" वाले clips पर लगती है; scene cut और ducking को असली video / export के साथ user को देखना है।

---

## आपके फ़ैसले चाहिए (Phase 1 इनसे नहीं रुकता)

1. ✅ **60 second की सीमा:** हटा दी (22 दिसंबर); अब clip की कोई सीमा नहीं, phone और desktop दोनों पर।
2. **Music library:** गाने कहाँ से आएँगे और licence क्या होगा। Sound FX के लिए 15 आवाज़ें हमने ख़ुद बनाईं (`scripts/make_sounds.py`), licence की ज़रूरत नहीं।
3. **नाम:** "Canvas" या "Background"। Design में "Background" है। (Phase 7)
4. **YouTube / Instagram upload:** उनके developer account और मंज़ूरी चाहिए। (Phase 9)

## Images की सूची

| नंबर | किसकी है | File |
|---|---|---|
| D1 | ख़ाली project | `watermarked_img_6591297246540368986.png` |
| D2 | मुख्य screen | `watermarked_img_411987897467879564.png` |
| D3 | मुख्य screen का नक़्शा | `watermarked_img_11911034036723075134.png` |
| D4 | Media chips और खोज | `watermarked_img_14824848791743315884.png` |
| D5 | File menu | `watermarked_img_6855760261924017298.png` |
| D6 | सारे 6 menu | `watermarked_img_15805811633745098971.png` |
| D7 | Media पर right-click | `watermarked_img_5811868413313682280.png` |
| D8 | SFX सूची | `watermarked_img_8767544995881173317.png` |
| D9 | My Audio, timeline पर खींचना | `watermarked_img_7772086244346699936.png` |
| D10 | Music सूची | `watermarked_img_13765901731820690265.png` |
| D11 | Voiceover, record popup, teleprompter | `watermarked_img_12990561900051407471.png` |
| D12 | Effects library | `watermarked_img_1050047201307328193.png` |
| D13 | चुना हुआ effect | `watermarked_img_817224294014689230.png` |
| D14 | Audio और Body effects | `watermarked_img_10717330233478595880.png` |
| D15 | चुना हुआ text | `watermarked_img_6211124818538822088.png` |
| D16 | Text > Captions | `watermarked_img_7015815622356595303.png` |
| D17 | Stickers library | `watermarked_img_7075778640703988366.png` |
| D18 | Text > Templates | `watermarked_img_2900300494678222929.png` |
| D19 | Text > Titles | `watermarked_img_12554047439021894126.png` |
| D20 | Text Style और Animation | `watermarked_img_6781589872318236877.png` |
| D21 | चुना हुआ sticker | `watermarked_img_315352199795704935.png` |
| D22 | Transitions library | `watermarked_img_2208158272540270733.png` |
| D23 | चुना हुआ transition | `watermarked_img_17514729204350708283.png` |
| D24 | Presets library | `watermarked_img_8573820766135190423.png` |
| D25 | चुना हुआ preset | `watermarked_img_1552406462795988975.png` |
| D26 | चुनी हुई video clip | `watermarked_img_14822839603670359103.png` |
| D27 | Adjust, Speed, Mask | `watermarked_img_4055972114877333978.png` |
| D28 | Curves, Color wheels, Curve speed | `watermarked_img_5885492771467782206.png` |
| D29 | Beat Sync | `watermarked_img_10359454481617713662.png` |
| D30 | Cleanup, EQ, Voice changer | `watermarked_img_12637661783853241716.png` |
| D31 | चुनी हुई audio clip | `watermarked_img_12854425660903549051.png` |
| D32 | Export dialog | `watermarked_img_2236824062770148980.png` |
| D33 | Keyboard shortcuts | `watermarked_img_15443063910428387311.png` |
| D34 | Background: Color, Gradient, Image | `watermarked_img_8244693846330962329.png` |
| D35 | Background blur | `watermarked_img_4902621225270908937.png` |
| D36 | Eyedropper | `watermarked_img_8734136608345658429.png` |
| D37 | Timeline toolbar (विस्तार) | `watermarked_img_9110992565179225081.png` |
| D38 | Toolbar और track headers | `watermarked_img_15323435226720809130.png` |
| D39 | Workspace और Settings | `watermarked_img_7787490297787039645.png` |
| D40 | Preview पर काम | `watermarked_img_4738132912482132231.png` |
| D41 | Export progress | `watermarked_img_3472704168759815021.png` |
| D42 | Captions तक पहुँचने के रास्ते | `watermarked_img_2697317431888047592.png` |
| D43 | Project Hub | `watermarked_img_18366682465909450340.png` |
| D44 | Caption editor | `watermarked_img_7198979955160961910.png` |
| D45 | Video Inspector के 4 tab | `watermarked_img_5204852310173025505.png` |
| D46 | Keyframe graph | `watermarked_img_15879027497315671018.png` |
| D47 | Clip पर right-click | `watermarked_img_5522421470101966153.png` |
| D48 | Panel resize, undock, toast | `watermarked_img_4281426873145540063.png` |
| D49 | Error dialogs | `watermarked_img_17136690214171936555.png` |
| D50 | Audio mixer | `watermarked_img_1400057008703263817.png` |
| D51 | Proxy और background render | `watermarked_img_10733839590474672219.png` |
| D52 | Video scopes | `watermarked_img_9976550223512000432.png` |
| D53 | Motion tracking | `watermarked_img_8213243221911516485.png` |
| D54 | Auto reframe | `watermarked_img_14324987185277593962.png` |
| D55 | Text से editing | `watermarked_img_11083773491467288717.png` |
| D56 | Multi-cam | `watermarked_img_12704626650211062705.png` |
| D57 | Scene cut | `watermarked_img_6953087718149485747.png` |
| D58 | Nested sequence | `watermarked_img_15648366761094943642.png` |
| D59 | Beat और chapter markers | `watermarked_img_4086669115210961947.png` |
| D60 | Auto ducking | `watermarked_img_16966816860223404484.png` |
| D61 | Export queue | `watermarked_img_13877974867289661112.png` |

## 23 दिसंबर — phase 11 के बाद जुड़ा (✅ code तैयार, user की जाँच बाक़ी)
- **Freeze frame** (Shift+F, clip पर right-click)। Compound clip अभी Coming soon।
- **Blend mode** overlay और sticker के Basic में (मुख्य clip के नीचे मिलाने को कुछ नहीं, इसलिए वहाँ नहीं)।
- **Caption animation** In / Out / Loop: Caption editor > Animation।
- **Dropper** का एक ही रूप (पीला गोला, अंदर से पारदर्शी; घेरा, लकीरें और बिंदु चुने हुए रंग के): `ui/Dropper.kt`।
- जाँचने की guide: [testing/index.html](testing/index.html)।

## 23 दिसंबर — "Coming soon" का पहला बड़ा हिस्सा
- **Text Inspector → Style:** Curved text, Glitch RGB, Background box के चार आकार; Animation में Blur In।
- **Caption editor → Style → Your own look:** font, size, रंग, highlight, outline, background box, shadow (preview, desktop export, Android export तीनों में)।
- **Video scopes:** Vectorscope। **Audio mixer:** Solo। **Audio Basic:** fade Linear / Smooth / Fast। **Voice:** Megaphone।
- **View → Aspect ratio → Original:** पहले video के सबसे पास वाला ratio।
- **अब भी Coming soon** (ऊपर की तालिकाओं की जगह यही सूची मानें):
  - बड़ा काम: Stabilize, Face retouch, Motion blur, Motion tracking, Smooth slow motion, compound clip, nested sequence, multi-cam, proxy, export queue, XML।
  - ध्वनि: Voice isolation, Formant, Auto-tune।
  - दृश्य: .cube LUT, Film grain, Softness, Glow radius, Anchor point, transition Start / End at cut (अभी हमेशा बीच में), Color space।
  - Export: MOV, GIF, ProRes, hardware acceleration, YouTube / Instagram।
  - download या फ़ैसला चाहिए: और fonts, online music, हिंदी अनुवाद / Bilingual, filler words।

## 23 दिसंबर — बड़े "Coming soon" भी बने (ऊपर की सूची की जगह यही मानें)
- **बने:** Motion tracking, Sequences inside sequences / compound clip, Multi-camera, Export queue, .fcpxml export, Stabilize, Smooth slow motion, Motion blur, Face retouch, Voice isolation, Formant, Auto-tune, .cube LUT, Film grain, Softness, Glow, Anchor point, Transition Start / End at cut, MOV / GIF / ProRes, बिना आवाज़ export, hardware acceleration, YouTube / Instagram / Facebook upload, Workspace, Account, guide, Report a problem, Check for updates, और fonts।
- **Android tablet पर यही desktop UI** (`deskUi`, sw ≥ 600 dp): आड़ा और खड़ा दोनों। Tablet पर Export queue नहीं है, इसलिए वह औज़ार वहाँ छिपा है। Back पहले menu / panel / चुनाव बंद करता है।
- **अब भी Coming soon:** नीचे के भाग की सूची मानें।
- जाँच की report: [test-report/index.html](test-report/index.html)।

## 23 दिसंबर — पाँच बड़े हिस्से, एक नाम, चार चीज़ों वाली पट्टी
- **बने:** Body effects (Effects → Body effects), Follow the face (Pro tools → Reframe), Remove filler words (Pro tools → Edit by text), Smooth playback copies (Settings → Performance; शुरू में बंद), Cloud projects (Home पर बटन, project के ⋮ में "Save to cloud")।
- **नाम:** हर जगह "Video editor"; "Timeline editor" नाम हटा।
- **बाईं पट्टी:** 11 की जगह 4 चीज़ें। बाक़ी औज़ार Tools में।
- **Login और tools का download** अब editing से पहले नहीं माँगे जाते; जिस काम को चाहिए वही माँगता है।
- **रूप:** पूरे app में गहरा और पीला (`Brand.kt`)।
- **अब भी Coming soon:** Preview quality, Color space / Keep skin tone, Sensitivity, Justify, Caption templates / Colour presets (Home), online music, हिंदी अनुवाद / Bilingual।

## 23 दिसंबर — आख़िरी पाँच (Color space, Sensitivity, Justify, Preview quality, Home templates)
- **View → Preview quality:** तेज़ (240) / सामान्य (360) / साफ़ (720)। रुका frame और चलता preview दोनों; export पर असर नहीं। phone / tablet पर यह menu नहीं दिखता (वहाँ अपना player पूरी सफ़ाई से चलाता है)।
- **Audio → Beat Sync → Sensitivity:** 0–100% (50 = पहले जैसा); नाम पर दो बार click = 50। phone पर "Timeline and beats" sheet में।
- **Text → Justify:** कई line हों तब; बीच की खाली जगह फैलती है, अक्षर नहीं। एक शब्द वाली line बीच में; घुमावदार text पर असर नहीं। preview, desktop export, Android export तीनों में।
- **Preset (D25) → Color space:** Rec. 709 / Display P3 / Rec. 2020 (clip किस रंग-दायरे में बनी है; matrix से अंदाज़ा, HDR का tone map नहीं)।
- **Preset (D25) → Keep original clip tone:** पहले से चालू। preset clip की अपनी setting के ऊपर लगता है; preset हटाने पर वही लौटती है।
- **Home → Templates (D43):** "ऑटो-कैप्शन वाला शॉर्ट" (वीडियो चुनो → 9:16, पीला caption style, Captions panel खुला) और "सिनेमैटिक रंग" (वीडियो चुनो → preset लगा हुआ)। phone Home पर भी। D43 का तीसरा card (background blur guide) नहीं बना।
- **अब भी Coming soon** (ऊपर की सूचियों की जगह यही मानें): online music, हिंदी अनुवाद / Bilingual, background blur guide।

## 23 दिसंबर — Template gallery
- **Home → Templates → All templates:** 1800 templates (45 मौक़े × 40 design), search और 7 समूह। दबाओ → video/photo चुनो → editor में लगा हुआ खुलता है। phone पर भी। गाना template के साथ नहीं लगता।

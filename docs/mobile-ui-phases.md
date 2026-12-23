# Phone UI: design की 163 images, बदलने का तरीक़ा और phase (22 दिसंबर 2026)

स्रोत: `/Volumes/MyExternalDrive/EduVersam` की mobile images (M1–M163) और "Jugnu app mobile … menu spec" फ़ाइलें, साथ में Master Tools spec V16।
Desktop वाला हिसाब [desktop-ui-phases.md](desktop-ui-phases.md) में है। **M1 से M6 तक बन गए हैं; बाक़ी phase का code नहीं बदला।**

## बदलने का तरीक़ा (हर phase में यही)

1. उस group की images और spec पढ़ना, और app में अभी जो है उससे मिलान।
2. UI image जैसा बनाना। Code `timeline/.../ui/mobile/` में; साझा फ़ाइल (`EditorCore.kt`) में बदलाव सिर्फ़ phone वाले रास्ते में।
3. जो काम सच में हो सकता है वह चले; बाक़ी पर "Coming soon"।
4. App में जो feature है पर image में नहीं, वह हटेगा नहीं; नए रूप में रहेगा।
5. हर नया text तीनों भाषा में (English, हिंदी, Hinglish)। User को दिखने वाले text में "model" जैसे शब्द नहीं।
6. जाँच: compile (desktop + Android), पुराने test, और phone के नाप पर नए screenshot test।
7. Phone पर install **पूछकर**, फिर user की जाँच; अगला phase उसके बाद।
8. `claude_work.md` और यह file update।

## Phase

| Phase | Group | Images | गिनती | App में अभी | हाल |
|---|---|---|---|---|---|
| M1 | रंग-रूप, ऊपर के बटन, ⋮ menu, ख़ाली screen, icon | M7, M9, M90, M91, M102 | 5 | ढाँचा है, रूप अलग | ✅ बना, user की जाँच बाक़ी |
| M2 | Timeline, track, चुनी हुई clip, नीचे की पट्टी | M98–M100, M104, M105 | 5 | बीच वाले playhead की timeline है | ✅ बना, user की जाँच बाक़ी |
| M3 | साझा sheet + clip का रूप: Filters, Effects, Opacity, Remove BG, Transitions, Crop, Rotate, Mask | M101, M103, M106–M113, M137, M138, M144–M150 | 19 | सब tool चलते हैं | ✅ बना, user की जाँच बाक़ी |
| M4 | Clip की आवाज़ और समय: Volume, Cleanup, Voice effects, Extract, Speed, Reverse, Replace, Rearrange | M114–M136, M139–M143 | 28 | ज़्यादातर चलते हैं; Rearrange सिर्फ़ संदेश | ✅ बना, install हुआ, user की जाँच बाक़ी |
| M5 | Text और Titles | M1–M6, M8, M10–M16, M151–M157 | 21 | Titles हैं; Font, Style, Shadow, Bubble "Coming soon" | ✅ बना, install हुआ, user की जाँच बाक़ी |
| M6 | Sound और Voiceover | M17–M22, M62–M75 | 20 | Sound के 5 tab और Voiceover के 6 tab बन गए; online music library बाक़ी | ✅ बना, phone की जाँच बाक़ी |
| M7 | Overlay और Sticker | M23–M49 | 27 | Overlay के 6 और Sticker के 6 tool, Blend के छह तरीक़े बन गए | ✅ बना, phone की जाँच बाक़ी |
| M8 | Captions | M50–M61 | 12 | Captions के छह tab और सारी animation बन गईं; Bilingual "Coming soon" | ✅ बना, install हुआ, user की जाँच बाक़ी |
| M9 | Background और Ratio | M76–M89, M92–M97 | 20 | Background के पाँच tab और Ratio की अपनी sheet बन गई | ✅ बना, install हुआ, user की जाँच बाक़ी |
| M10 | Pro: Keyframe, Multi-track, Timeline & Beats | M158–M163 | 6 | Keyframe, Multi-track और Timeline & Beats तीनों sheet बन गईं | ✅ बना, install हुआ, user की जाँच बाक़ी |

कुल: 163 images। "App में अभी" वाला column code की tool सूची से है; हर phase की शुरुआत में बारीक़ मिलान होगा।

## हर phase में मुख्य काम

- **M1:** काला-पीला रंग; "JugnuClip" और "Export" की गोलियाँ; ⋮ menu; "यहाँ वीडियो या फ़ोटो जोड़ें" वाला खाना; play / undo / redo / keyframe / link / fullscreen और समय वाली पट्टी। सबसे पहले, क्योंकि बाक़ी सब इसी पर टिकेंगे।
- **M2:** Text, Overlay, Music, Voiceover, Video की पाँच पंक्तियाँ, आँख और speaker के बटन, बीच का transition बटन, पीले trim handle, preview पर zoom और सीध की रेखाएँ।
- **M3:** एक ही sheet ढाँचा (✕, नाम, Apply to All, Done) बनेगा जिसे आगे सब phase इस्तेमाल करेंगे। **Adjust की image नहीं है**: वह रहेगा, इसी ढाँचे में।
- **M4:** Speed के Normal / Curve tab, Rearrange की खींचने वाली पट्टी।
- **M5:** सात tab (Font, Style, Color, Animation, Bubble, Effects, Shadow)। नए font download करने से पहले अनुमति ली जाएगी।
- **M6:** Android पर app के sound effects की सूची जुड़ गई। Online music library का स्रोत और licence तय होना बाक़ी है।
- **M7:** Overlay की नीचे वाली पट्टी (Chroma, Blend, Mask, Opacity, Replace, Transform); sticker के Animation, Opacity, Transform, Duplicate, Delete।
- **M8:** छह हिस्से (Auto, Style, Animation, Edit, Bilingual, Delete)। Line बाँटने-जोड़ने का तर्क desktop से बना हुआ है।
- **M9:** Color, Blur, Pattern, Image, Reset; सात ratio और Fit / Fill। Background का तर्क desktop से बना हुआ है।
- **M10:** Keyframe का graph; multi-track और beat वाली sheet।

## Image / spec में आपस का फ़र्क़ (मेरा सुझाया हल)

| फ़र्क़ | सुझाव |
|---|---|
| M1–M97 में sheet के ऊपर गोल ✕ ✓; M101–M163 में "✕ नाम … Apply to All, Done" | Clip के tool में दूसरा रूप; नीचे के 8 menu की sheet में पहला (images जैसा) |
| नीचे के 8 menu में कहीं "BG", कहीं "Canvas" | "Canvas" (app में यही नाम है) |
| M9 में तीन पंक्तियाँ, M98 में पाँच | ख़ाली project में कम; सामान जुड़ने पर पंक्ति बढ़े |

## ध्यान रखने की बातें

- Phone और desktop की कुछ फ़ाइलें साझा हैं; हर phase में desktop के test भी चलेंगे।
- Install करने से app बंद होता है और बिना save बदलाव जाते हैं, इसलिए हर बार पूछा जाएगा।
- शुरू करने से पहले git में commit कर लेना अच्छा है, ताकि कुछ बिगड़े तो लौट सकें (desktop के 11 phase अभी commit नहीं हैं)।

## Phase M1 — क्या बदला (✅ code तैयार, 22 दिसंबर; phone पर user की जाँच बाक़ी)

| चीज़ | अब |
|---|---|
| ऊपर | पीली कैंची वाली "JugnuClip" गोली; "Export" और ⋮ काँच जैसी गोलियाँ |
| ⋮ menu | Auto save, **Home (नया)**, New |
| ख़ाली screen | टूटी लकीर वाला खाना + timeline पर बड़ा पीला "+ Add media" |
| चलाने की पट्टी | बाएँ Play, Undo, Redo, Split; दाएँ Keyframe, Link, Curve, Full screen, समय |
| नीचे | Text, Sound, Overlay, Sticker, Captions, Voiceover, Canvas, Ratio एक साथ (बहुत तंग phone पर खिसकती है) |

- M2 में: पंक्तियों के बाएँ icon (आँख, आवाज़), पाँच track, और "Add overlay / Add audio" पट्टियों का नया रूप।
- Image से अलग रखा: Split का बटन और कोने के "शुरू / आख़िर" बटन (app में पहले से थे)।
- Code: `ui/mobile/PhoneHome.kt` (नया), `MobileBars.kt`, `MobileTimeline.kt`, `EditorCore.kt`; test `jvmTest/.../phone/PhoneHomeTest.kt`।

## Phase M2 — क्या बदला (✅ code तैयार, 22 दिसंबर; phone पर user की जाँच बाक़ी)

| चीज़ | अब |
|---|---|
| पंक्तियाँ | ऊपर से Text (और Captions), Overlay, Sound, Voiceover, Video |
| बायाँ खाना | अपनी जगह पर रहता है: पंक्ति का निशान, आँख, आवाज़। दो से ज़्यादा overlay पंक्ति हों तो निशान पकड़कर क्रम बदलें |
| रंग | Text सुनहरा, Overlay बैंगनी, Sound हरा, Voiceover नीला; आवाज़ में असली लहर और beat के पीले बिंदु |
| Video | "+ Add" खाना video के अंत पर, चुनी clip के किनारे ‹ › |
| Playhead | आसमानी, ऊपर हत्था; समय के बीच बिंदु |
| Preview | चुनी clip पर पीला चौखटा; ज़ूम करते समय "Zoom: %" और बीच में चिपकने पर संदेश; एक बार का pinch वाला सुझाव |

- ⚪ Coming soon: Text, Captions और Video पंक्ति की आँख।
- Overlay पर अब पूरी तस्वीर-पट्टी की जगह एक छोटी तस्वीर और नाम है।
- **Crash ठीक किया:** M1 में नीचे की पट्टी की चौड़ाई निकालने का तरीक़ा पट्टी बदलते समय app गिरा सकता था ("LayoutNode not found")। Test: `PhoneTimelineTest.switching`।

## Phase M3 — क्या बदला (✅ code तैयार, 22 दिसंबर; phone पर install हुआ, user की जाँच बाक़ी)

एक साझा ढाँचा `ToolSheet`: गोल ✕ (`CloseCircle`, हर popup में यही; Cancel button नहीं), नाम, बटन (Apply to all या Invert), पीला ✓ Done। **आगे के phase इसी को इस्तेमाल करें।**

| Sheet | अब |
|---|---|
| Filters | All, Warm, Cool… chips, Intensity slider, tile का grid |
| Effects | Trending, Video, Body… chips, Speed / Intensity slider |
| Adjust | पुराने controls, नए ढाँचे में (इसकी design image नहीं है) |
| Opacity | चौखाने वाली पट्टी, ruler (50% पर चिपकता है), Reset |
| Transitions | Basic, Slide, Zoom, Glitch, Wipe, Light; लंबाई का slider; चुनते ही चलकर दिखता है |
| Mask | आकार की पंक्ति, Invert, Feather; preview पर पीले बिंदु खींचकर आकार बदलें |
| Crop | अनुपात, Zoom 1–3x, Fill Frame, Apply to all |
| Rotate | 90° बाएँ/दाएँ, आड़ा/खड़ा पलटें, −45° से 45° का dial |
| Remove BG | None, AI Cutout, Chroma key और उनके slider |

**Sheet का बर्ताव**
- ✕ और Android का back: खोलने से पहले जैसा। ✓ Done: रख लेता है। एक sheet = एक Undo।
- Sheet खुली हो तो ऊपर Export और ⋮ चलते हैं (दबाने पर पहले sheet का बदलाव रख लिया जाता है)। Keyframe (Opacity को छोड़कर) और Link बंद रहते हैं और दबाने पर वजह बताते हैं।
- Apply to all: मुख्य clip के tool में सब मुख्य clip, overlay के tool में सब overlay।
- Crop में कुछ न बदलो तो ✓ से zoom भी वैसा ही रहता है।

**⚪ Coming soon:** Effects का "Body Effects" tab, कुछ धुँधले दिखने वाले effect, Rotate का Auto-Level, AI Cutout का Apply to all।

**आगे तय करने को (पहले से ऐसा है):** Hinglish दो ढंग की है (पुराने वाक्य देवनागरी + अंग्रेज़ी शब्द, editor के नए शब्द Roman में); Hindi में "Adjust", "Transitions", "Reset" अंग्रेज़ी में ही हैं।

- Code: `ui/mobile/ToolSheet.kt`, `LookSheets.kt`, `JoinMaskSheets.kt` (तीनों नए); `CropScreen.kt`, `RotateScreen.kt`, `KeyScreen.kt`, `MaskSheet.kt`, `PhoneLayout.kt`, `EditorCore.kt` (सिर्फ़ phone वाला रास्ता)।
- Test: `timeline/.../phone/PhoneSheetTest.kt`; Hindi और Hinglish की tasveer `app/shared/.../desk/PhoneLanguageLookTest.kt`।

## Phase M4 — क्या बदला (✅ code तैयार, 22 दिसंबर; phone पर install हुआ, user की जाँच बाक़ी)

Clip, overlay वीडियो और voiceover के आवाज़ / समय वाले tool अब design जैसी sheet में खुलते हैं। Desktop का रूप नहीं बदला।

- **Volume:** 0–200%, Fade In / Out (0–5s), Mute, Reset, Apply to All।
- **Audio cleanup:** खुलते ही शोर हटता है; Strength, भारी शोर की कटौती (40–200 Hz), साफ़ बोली, Compare (असली बनाम साफ़), Reset।
- **Voice effects:** पाँच tab, तस्वीर वाले खाने, सुर −12 से +12।
- **Extract audio:** आवाज़ अलग पट्टी पर; वीडियो की आवाज़ चालू / बंद; Undo extract।
- **Speed:** Normal (ruler, तैयार बटन) और Curve (खींचने वाले बिंदु, तैयार curve)। धीमी clip के लिए "Smooth slow motion" का switch दोनों tab में।
- **Reverse:** खुलते ही उल्टी file; असली क्रम, आवाज़ बंद, Apply to All (सिर्फ़ clip)।
- **Replace:** project के वीडियो / फ़ोटो की पंक्ति और Gallery; effects रखें, पुरानी आवाज़ रखें। (Overlay का Replace पहले जैसा।)
- **Rearrange:** दबाकर खींचो, नंबर, नाम से लगाओ, पहले वाला क्रम। (पहले सिर्फ़ संदेश था।)
- हर tool का सारा बदलाव **एक ही Undo** में; ✕ खुलने से पहले वाली हालत लौटाता है।

**अभी "Coming soon":** 5x से तेज़ रफ़्तार, "सुर वही रखें" को बंद करना, MP3 / WAV, भोंपू (Megaphone) आवाज़, उल्टे clip की आवाज़ अलग से सीधी रखना, overlay में Reverse का "सब पर लगाओ"।

**साथ में ठीक हुई कमी:** phone का export तेज़ या धीमी clip का सुर बदल देता था (preview में नहीं बदलता था)। अब export भी वही सुर रखता है — `Media3ReelRenderer.kt`। असली phone पर export सुनकर जाँचना बाक़ी।

Code: `ui/mobile/SoundSheets.kt`, `ui/mobile/TimeSheets.kt`, wiring `ui/editor/EditorCore.kt`। Test: `jvmTest/.../phone/PhoneSoundTest.kt`।

## Phase M5 — क्या बदला (✅ code तैयार, 22 दिसंबर; phone पर install हुआ, user की जाँच बाक़ी)

Phone पर text के दो रास्ते, design जैसे। Desktop का रूप नहीं बदला।

- **Add Text** (नीचे का "Text", या timeline पर text पट्टी दबाने पर): लिखने का खाना और सात tab — Font, Style, Color, Animation, Bubble, Effects, Shadow।
- **Titles** (चुनी clip की पट्टी में): Templates, Fonts, Style, Animation; Apply to All, "+ Add Text", Reset।
- **Preview पर:** text के चारों ओर नीला डिब्बा — खींचकर जगह, कोने से आकार, गोले से घुमाना, दो उँगली से दोनों।
- खुलने से बंद होने तक का सारा बदलाव **एक Undo**; ✕ पहले वाली हालत लौटाता है; सारा matn मिटाने पर वह line हट जाती है।

**अभी "Coming soon" (हल्के दिखते हैं):** download वाले font (Hind, Teko, Bebas Neue आदि), Speech / Comic / Banner / Neon डिब्बे, Glitch RGB, घुमावदार text, Blur In।

**Design से फ़र्क़:** font अभी चार ही (Sans, Serif, Mono, Script); eyedropper, font का ★ और Spin In नहीं हैं; Wave "Loop" में है। App के अपने preset (Viral, Box), Slide from left / right और Loop की हरकतें रखी गई हैं।

Code: `ui/mobile/TextSheets.kt`, wiring `ui/editor/EditorCore.kt`। Test: `jvmTest/.../phone/PhoneTextTest.kt`।


## Phase M6 — क्या बदला (✅ code तैयार, 22 दिसंबर; phone की जाँच बाक़ी)
- **Sound sheet** (toolbar का Sound): Music (phone से गाना), Sound effects (app के 15, खोज, किस्म, सुनना, जोड़ना), Video से आवाज़, मेरी files, Record। नीचे Volume, Fade, Beat sync, आवाज़ बदलें।
- **Voiceover sheet** (toolbar का Voiceover): Record (उलटी गिनती, वापस, video चुप, script reader), निखार, आवाज़ (0–200%, बोलते समय संगीत धीमा), रफ़्तार, Fade, हटाएँ।
- ✕ = sheet खुलने से पहले जैसा; ✓ के बाद सब एक ही Undo।
- Sound effects अब root के `assets/sounds/` में हैं (desktop server और Android दोनों वहीं से लेते हैं)।
- Code: `ui/mobile/AudioSheets.kt`; test `phone/PhoneAudioTest.kt`; तस्वीरें `m6-*.png`।
- **"Coming soon":** online music library; Downloads / Favorites / Import folder; fade का Smooth और Fast।
- **Design से फ़र्क:** waveform में सिर्फ़ mic का level; Mic gain slider नहीं; "AI" शब्द नहीं लिखा; सुर (pitch) हमेशा वैसा ही रहता है, बंद करने का विकल्प नहीं; "Auto-duck" वीडियो की आवाज़ नहीं, जोड़ा हुआ संगीत धीमा करता है।

## Phase M7 — क्या बदला (✅ code तैयार, 22 दिसंबर; phone की जाँच बाक़ी)
- **Overlay** (toolbar का Overlay): पहले sheet खुलती है — video/photo जोड़ें, timeline पर लगे overlay (चुप / हटाएँ / बदलें), project के video-photo। नीचे Chroma key, Blend, Mask, पारदर्शिता, बदलें, Transform।
- **Sticker** (toolbar का Sticker): खोज और किस्म के साथ जोड़ना; नीचे Animation (आना / जाना / लगातार), पारदर्शिता, Transform, Copy, हटाएँ।
- चुनी हुई overlay / sticker की पट्टी में ये tool सबसे आगे हैं; पहले के बाक़ी tool (split, filters, effects, adjust, आवाज़, रफ़्तार, crop...) वैसे ही हैं।
- Sheet खुली हो तो preview पर overlay खींच / चुटकी से बदल सकते हैं। ✕ = पहले जैसा; ✓ के बाद एक ही Undo।
- Code: `ui/mobile/LayerSheets.kt`; `EditorCore` में एक नया state (`LayerDesk`)। Test `phone/PhoneLayerTest.kt`; तस्वीरें `m7-*.png`।
- **"Coming soon":** animation की लंबाई बदलना (अभी 0.5s तय)। (Blend के छह तरीक़े 23 दिसंबर को बन गए।)
- **Design से फ़र्क:** phone की gallery के "Recent" की जगह इस project के video-photo और "Phone से चुनें"; sticker की किस्में app वाली (Stickers / GIF / Emoji); chroma का eyedropper पुरानी पूरी screen खोलता है; preview का डिब्बा पीला ही है (cyan और "Overlay 1" label नहीं); Mask के नाम app वाले और आकार ज़्यादा।
- Photo overlay पर Chroma key और Mask अब साथ चलते हैं (23 दिसंबर)।

## Phase M8 — क्या बदला (✅ code तैयार, 23 दिसंबर; phone की जाँच बाक़ी)
- **Captions** (toolbar का Captions, या timeline पर caption दबाना): छह tab — Auto (भाषा, आवाज़, अनुवाद, अपने-आप captions; खुद लिखना; .srt / .vtt), Style (किस्म के साथ), Animation (पूरी line / एक-एक शब्द / टाइपराइटर), Edit text (लिखना, तोड़ना, जोड़ना, समय, नई line), Bilingual, Delete (Undo के साथ)।
- चुनी हुई animation नया style लगाने पर भी वही रहती है (`Captions.keepMode`)। Style की id में animation जुड़ती है, जैसे `yellow+word`।
- Fade / Pop / Slide / Bounce / Zoom, Out और Loop 23 दिसंबर को बन गए। **"Coming soon":** पूरा Bilingual; हिंदी में अनुवाद; "सब पर लगाओ" बंद करना।

## Phase M9 — क्या बदला (✅ code तैयार, 23 दिसंबर; phone की जाँच बाक़ी)
- **Background:** Color (रंग, gradient, अपना रंग, dropper, opacity), Blur, Pattern, Image, Reset ("पिछला वापस लाएँ" के साथ)। Video पूरा frame ढक रहा हो तो "Video Fit करें" का button दिखता है, वरना background दिखता ही नहीं।
- **Ratio:** अपनी sheet; 4:3 और 21:9 नए। Fit / Fill। खड़े से लेटे frame में जाने पर Fit वाली clips नए frame में फिर से बैठती हैं।
- **"Coming soon":** हर clip का अलग background।

## Phase M10 — क्या बदला (✅ code तैयार, 23 दिसंबर; phone की जाँच बाक़ी)
- **Keyframe** (clip / overlay की पट्टी, या curve का button): Position, Scale, Rotation, Opacity; graph, चाल, पिछला / अगला ◆, Reset।
- **Multi-track & PiP** (toolbar का Tracks): हर layer की पंक्ति, चुनना, opacity, नई layer।
- **Timeline & Beats** (toolbar का Beats): निशान, "Auto beat sync", Auto-snap और Haptics (दोनों की पसंद याद रहती है)। निशान मुख्य timeline के ruler पर पीले ◆ दिखते हैं।
- **"Coming soon":** Volume के keyframe।

**तीनों में:** ✕ = sheet खुलने से पहले जैसा; Done के बाद सब एक ही Undo। Code: `ui/mobile/CaptionSheets.kt`, `BackSheets.kt`, `KeySheets.kt`, `TrackSheets.kt`, `ProDesk.kt`। Test: `phone/PhoneProTest.kt`; तस्वीरें `m8-*`, `m9-*`, `m10-*`, और हिंदी / Hinglish `PhoneLanguageLookTest.kt`।

## साझे हिस्से (नई sheet बनाते समय यही लें, नक़ल न करें)
- `ui/mobile/SheetParts.kt`: `PaneSheet`, `PaneCard`, `PaneChip`, `PaneTile(s)`, `PaneTabs`, `PaneToggle`, `PaneSegments`, `PaneAmount`, `PaneSwatches`, `PaneHex`, `PaneMessage`, `PaneDeleted` आदि।
- `ui/mobile/SheetDesk.kt`: खुली sheet की हालत, ✕ से वापसी, Done पर एक Undo।
- `ui/Names.kt` (file का नाम, समय), `ui/mobile/PhoneFeel.kt` (snap और कंपन), app में `sizeText()` (file का size)।

## 23 दिसंबर — M10 के बाद जुड़ा (✅ code तैयार, phone की जाँच बाक़ी)
- **Freeze frame, Copy, Paste:** चुनी चीज़ की पट्टी के अंत में। Freeze = 3 सेकंड की रुकी तस्वीर playhead पर।
- **Blend:** Normal, Overlay, Screen, Multiply, Lighten, Darken; सिर्फ़ overlay / sticker पर। Preview और export दोनों में।
- **Caption animation:** आना (Fade, Pop, Slide, Bounce, Zoom), जाना, लगातार (Pulse, Shake, Wave, Glow)।
- **Voiceover** अब music नहीं हटाता, सिर्फ़ उस जगह का पुराना voiceover।
- **Dropper:** पूरे app में एक ही रूप (पीला गोला, अंदर से पारदर्शी; घेरा, लकीरें और बिंदु चुने हुए रंग के): `ui/Dropper.kt`। नया dropper चाहिए तो यही लें।
- जाँचने की guide: [testing/index.html](testing/index.html)।

## 23 दिसंबर — "Coming soon" का पहला बड़ा हिस्सा (code तैयार, फ़ोन की जाँच बाक़ी)
- **More tools** (main menu का आख़िरी बटन, clip / overlay की पट्टी में भी): Presets, Curves, Color wheels, Markers, Auto ducking, Scene cuts, Audio mixer, Video scopes, Edit by text। `ui/mobile/MoreSheet.kt`; अंदर desktop वाले ही pane (`ProBody`, `CurveEditor`, `Wheels`)।
- **Text:** Speech, Comic, Banner, Neon डिब्बे; Glitch RGB; मुड़ा text (−180° से 180°); Blur In।
- **Captions → Your own look:** font, size, रंग, highlight, outline, background box, shadow।
- **आवाज़:** Megaphone; fade की चाल Linear / Smooth / Fast; mixer में Solo।
- हटाया: "Apply to all" के नकली बटन (background और captions पूरे project पर ही लगते हैं)।

## 23 दिसंबर — आवाज़ वाला group और phone की गलतियाँ (code तैयार, फ़ोन की जाँच बाक़ी)
- **आवाज़:** Volume के बिंदु, Left / right balance, Keep pitch बंद, Echo reduction, Limiter और Level meters (More tools → Audio mixer)। Limiter सिर्फ़ export में सुनाई देता है।
- **Preview पर उँगली** (`ui/editor/StageTouch.kt`, `KeyDrag`): keyframe वाली clip पर भी पीला border, बीच की रेखा और कंपन; दो उँगली से घुमाव; एक उँगली तस्वीर के बाहर हो तब भी zoom।
- **Transition** अब cut के दोनों तरफ़ आधा-आधा (`Transitions.seconds(clips, i)`, `window`)। Preview, phone export (`JoinEffect.kt`) और `Tools/makereel.py` (`join`) तीनों में।
- **Keyboard:** `adjustResize`, ताकि Android window न सरकाए (ऊपर सफ़ेद पट्टी आती थी)।
- **Mask घुमाना** (clip और overlay): preview पर ↻ button, दो उँगली, Rotation slider (`MaskTurn`), ↻ 90°। सीधे कोण पर चिपकता है और कंपन। `ui/mobile/MaskSheet.kt`; desktop पर भी ↻ button।

## 23 दिसंबर — बड़े "Coming soon" और emulator की जाँच
- **More tools में:** Motion tracking, Sequences inside sequences, Multi-camera, Reframe। **Clip:** Motion blur, Face retouch, 10x, Auto-Level, WAV, और fonts। **Export:** MP4 / MOV / GIF, बिना आवाज़, upload।
- **Phone पर अब भी नहीं:** Stabilize, Smooth slow motion (बड़ा ffmpeg चाहिए), MP3 (LAME चाहिए), Body Effects, filler words, online music, अनुवाद / Bilingual।
- **ठीक हुआ:** clip चुनी हो तब भी ऊपर के Export / REC / ⋮ दबते हैं (`PhoneHomeTest.exportWhilePicked`); Back पहले चुनाव हटाता है; नया sticker / overlay playhead पर तुरंत दिखता है (`OverlayTest.addedOneShowsAtThePlayhead`)।
- असली phone पर यह build install नहीं हुआ। Report: [test-report/index.html](test-report/index.html)।

## 23 दिसंबर — पाँच समूह, बचे हुए औज़ार और गहरा-पीला रूप
- **चुनी clip की पट्टी:** बाहर सिर्फ़ Split और Delete, फिर पाँच समूह: Edit, Look, Sound, Motion, Pro। ‹ से वापस। `ui/mobile/PhoneToolbars.kt`। नया औज़ार हमेशा किसी समूह में जाए।
- **बने:** Stabilize, Smooth slow motion, MP3 (नया ffmpeg 8.1.4 + LAME, `scripts/build-ffmpeg-android.sh`), Body Effects, Follow the face, Remove filler words, Cloud projects।
- **रफ़्तार:** phone की timeline का बड़ा code `ui/mobile/track/` की छोटी files में। कोई method 10,000 dex units से ऊपर न जाए (ऊपर गया तो phone उसे तेज़ नहीं बनाता)।
- **हल्की playback copies** phone पर पहले से हमेशा चालू हैं।
- **अब भी नहीं:** online music, अनुवाद / Bilingual, Color space / Keep skin tone, Sensitivity।

## 23 दिसंबर — Color space, Sensitivity, Justify, Home templates (फ़ोन की जाँच बाक़ी)
- **Presets sheet:** "Keep original clip tone" switch और Color space (दबाने पर अगला: Rec. 709 → Display P3 → Rec. 2020)।
- **Timeline and beats sheet:** Sensitivity slider। **Text → Style:** चौथा kinara button, Justify।
- **Home:** दो template card (auto captions वाला short, सिनेमैटिक रंग)।
- **अब भी नहीं:** online music, अनुवाद / Bilingual।


## 23 दिसंबर — Template gallery
- Home → **All templates (1800)**: वही gallery जो desktop पर है। दबाओ → video/photo चुनो → editor में template लगा हुआ खुलता है। असली phone पर अभी नहीं जाँचा; template के साथ गाना नहीं लगता।

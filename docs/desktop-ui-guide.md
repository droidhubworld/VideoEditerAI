# Desktop UI: यहाँ से शुरू करें

कोई भी (इंसान या AI) यह file पढ़कर desktop UI का काम वहीं से आगे बढ़ा सकता है जहाँ रुका है।
आख़िरी अपडेट: 22 दिसंबर 2026।

| Doc | किसलिए |
|---|---|
| **यह file** | हाल, नियम, image से मिलाने का तरीका, code का नक़्शा, जाँच |
| [desktop-ui-phases.md](desktop-ui-phases.md) | हर phase में क्या बना, क्या बाक़ी, और 61 images की सूची (D1–D61 → file) |
| [../claude_work.md](../claude_work.md) | पूरे project का रिकॉर्ड (phone, server, cloud, export) |
| [testing/index.html](testing/index.html) | हर option कैसे जाँचें (mobile + desktop), bug का note और तस्वीर |
| [RUN.md](RUN.md) | app, server, phone चलाने के command |
| [editor-ui-plan.md](editor-ui-plan.md) | phone और desktop design की शुरुआती तुलना |

---

## 1. अभी कहाँ हैं

| Phase | क्या | Images | हाल |
|---|---|---|---|
| 1 | मुख्य ढाँचा और timeline | D1–D4, D37, D38 | ✅ बना, tests पास। User की जाँच बाक़ी |
| 2 | Menu bar और right-click | D5–D7, D47 | ✅ बना, tests पास। User की जाँच बाक़ी |
| 3 | बायाँ panel (libraries) | D8–D12, D16–D19, D22, D24 | ✅ बना, tests पास। User की जाँच बाक़ी |
| 4 | Video clip का Inspector | D26–D28, D45, D46 | ✅ बना, tests पास। User की जाँच बाक़ी |
| 5 | Text, sticker, effect, transition, preset का Inspector | D13–D15, D20, D21, D23, D25 | ✅ बना, tests पास। User की जाँच बाक़ी |
| 6 | Audio का Inspector | D29–D31 | ✅ बना, tests पास। User की जाँच बाक़ी |
| 7 | Background | D34–D36 | ✅ बना, tests पास। User की जाँच बाक़ी |
| 8 | Preview पर काम, panel की चौड़ाई | D40, D48 | ✅ बना, tests पास। User की जाँच बाक़ी |
| 9 | Dialog, Settings, Project Hub | D32, D33, D39, D41, D43, D49 | ✅ बना, tests पास। User की जाँच बाक़ी |
| 10 | Captions editor | D42, D44 | ✅ बना, tests पास। User की जाँच बाक़ी |
| 11 | Pro tools | D50–D61 | ✅ सात tool बने, पाँच Coming soon |

हर phase के अंदर की बारीक सूची [desktop-ui-phases.md](desktop-ui-phases.md) में है।

**Git:** 22 दिसंबर तक का यह काम commit नहीं हुआ है। Commit तभी जब user कहे।

## 2. नियम (इन्हें मत तोड़ना)

1. **एक phase = पूरा UI + जो चल सकता है वह सच में चले + बाक़ी पर "Coming soon"।** फिर build, tests, user की जाँच, तब अगला phase।
2. **Phone का UI नहीं छूना।** `ui/mobile/` की कोई चीज़ desktop को चाहिए तो उसे `internal` करके इस्तेमाल करो, रूप मत बदलो। Desktop का नया व्यवहार parameter से दो (जैसे `rememberVoiceSession(apart = wide)`)।
3. **बनी हुई चीज़ टूटनी नहीं चाहिए।** App में जो option है पर design में नहीं, वह भी रहेगा, बस नए रूप में।
4. **तीन भाषाएँ:** हर नया शब्द English, हिंदी और Hinglish तीनों में। "model", "Whisper", "CLIP", "ONNX" जैसे शब्द user को कभी नहीं दिखने चाहिए।
5. **Shortcut system के हिसाब से** (Mac ⌘, Windows / Ubuntu Ctrl) और सिर्फ़ `DeskKeys.kt` के `DeskKey` में।
6. **झूठा बटन नहीं:** जो काम नहीं करता उस पर "Coming soon" लिखा हो और click पर संदेश आए। Export में न दिखने वाली चीज़ preview में भी मत दिखाओ।
7. **दूसरों का काम copy नहीं:** design की images में दिखे brand, logo, गाने या तस्वीरें app में नहीं डालनी। Icon अपने (`EditorTheme.kt`), sticker अपने (`scripts/make_stickers.py`), आवाज़ें अपनी (`scripts/make_sounds.py`)।
8. **Desktop app user ख़ुद चलाता है।** App चलते समय असली project में build मत करो (चलता app टूटता है)। `scripts/check.sh` अलग copy में काम करता है।
9. File विषय के folder में; package की जड़ में सिर्फ़ entry point।

## 3. UI को image से मिलाने का तरीका

**क. Image खोलो।** Phase की D-संख्या लो, उसकी file [phases doc की आख़िरी table](desktop-ui-phases.md#images-की-सूची) में है। Folder: `/Volumes/MyExternalDrive/JugnuClip/Editer UI/DESKTOP IMAGE/`। Images 2720×1530 हैं; app की खिड़की उनमें लगभग 2490×1300 में है (बाक़ी किनारा ख़ाली)।

**ख. चीज़ों की सूची बनाओ:** हर बटन, tab, खाना, संदेश। हर एक के आगे लिखो: ✅ पीछे का काम है / 🔧 बनाना होगा / ⚪ Coming soon। Phone में वही काम हो चुका हो सकता है, पहले `ui/mobile/` और `EditorCore.kt` देखो।

**ग. नाप और रंग:** image का 1 px ≈ app का 0.52 dp (1280 dp चौड़ी खिड़की पर)। रंग `EditorTheme.kt` के `Ed` से लो, नए रंग मत बनाओ:

| `Ed` | रंग | कहाँ |
|---|---|---|
| `Bg` `#1C1C22` | panel | हर panel और dialog |
| `Deep` `#0F0F12` | सबसे गहरा | खिड़की, tab की पट्टी, पीले पर लिखा text |
| `Field` `#14141A` | खाना | खोज, chip, सूची का डिब्बा |
| `Line` `#2A2A33` / `#3A3A46` | घेरा | panel के बीच / खाने का घेरा |
| `Text` `#E4E4EA`, `Dim` `#8E8E99` | लिखावट | मुख्य / हल्की |
| `Accent` `#FFD60A` | पीला | चुना हुआ, मुख्य बटन |
| `Head` `#00E5FF` | cyan | playhead, checkbox, AI वाला रंग |

लिखावट: शीर्षक 14 sp, आम 12 sp, छोटी 10–11 sp। कोने: panel 12, card और बटन 8, chip गोल।

**घ. बने हुए टुकड़े इस्तेमाल करो** (`ui/desktop/library/LibraryParts.kt`): `SegmentTabs`, `UnderTabs`, `SearchRow`, `PillChips`, `CardGrid`, `ArtCard`, `OutlineButton`, `DashedButton`, `HintBar`, `SwitchRow`, `CheckRow`, `PickBox`। Dialog के लिए `DeskDialog`, menu के लिए `DropMenu` / `ContextMenu`, नाम पूछने के लिए `RenameDialog`।

**ङ. तस्वीर लो और बग़ल में रखकर देखो** (app खोले बिना):

```bash
bash scripts/check.sh LibraryLookTest
```
```bash
python3 scripts/design_compare.py D19=p3-text0 D24=p3-presets0 --left
```

`timeline/build/shots/compare.png` में बाईं ओर design, दाईं ओर हमारा रूप। `--left` = सिर्फ़ बायाँ panel, बड़ा। अपनी नई screen के लिए test में `save("p4-basic")` लिखो और वही नाम यहाँ दो।

**च. इनमें अक्सर ग़लती होती है:** tab का नाम कटना, हिंदी में शब्द लंबा होना, 900×520 की छोटी खिड़की, सूची का ख़ाली रूप, चुना हुआ / mouse ऊपर / बंद वाला रूप। `LanguageLookTest` हिंदी और Hinglish की, `LibraryLookTest.small` छोटी खिड़की की तस्वीर बनाता है।

**छ. जो जानबूझकर design से अलग है** उसे phases doc में लिखो, वरना अगला व्यक्ति उसे "गड़बड़ी" समझकर बदल देगा।

## 4. जाँच

सब कुछ (timeline, shared, server, desktop, Android), अलग copy में; पहली बार कई मिनट, बाद में लगभग आधे से डेढ़ मिनट:

```bash
bash scripts/check.sh
```

सिर्फ़ कुछ tests:

```bash
bash scripts/check.sh CardLibraryTest SoundLibraryTest
```

App चलाना (user):

```bash
cd /Volumes/MyExternalDrive/projects/VideoMaker && ./gradlew :app:desktopApp:run
```

**Editor को बिना खिड़की चलाने का साँचा:** `timeline/src/jvmTest/kotlin/org/droidhubworld/timeline/desk/Desk.kt`। असली editor, नकली files।

```kotlin
@Test fun crop() = desk(REEL) {
    click(376f, 620f)                     // नाप dp = तस्वीर का pixel
    press(Key.Delete)
    check("clip hati", now.clips.size == 2, now.clips.size)
    save("p4-crop")                       // timeline/build/shots/p4-crop.png
}
```

| Test | क्या देखता है |
|---|---|
| `TimelineDeskTest` | Phase 1: shortcut, ताले, snap, खींचना, trim |
| `MenuDeskTest` | Phase 2: menu, तीनों system की keys, right-click |
| `SoundLibraryTest`, `CardLibraryTest` | Phase 3: हर tab का काम |
| `InspectorTest` | Phase 4: हर tab की slider, keyframe, curve, wheel, ramp, mask, ON / OFF, reverse, ताला |
| `PartInspectorTest`, `TextLookTest` | Phase 5: पाँचों Inspector, preview पर text खींचना / घुमाना, text का समय, preset की मात्रा |
| `PlaceGradeTest`, `FramingTest` | जगह, रंग और OFF का हिसाब (commonTest) |
| `LibraryLookTest`, `ScreensTest` | तस्वीरें (desktop, छोटी खिड़की, phone, tablet) |
| `LongTest`, `LongClipTest` | लंबी timeline और 1 घंटे की clip |
| `LibraryModelTest` | SRT/VTT, preset, नमूने (commonTest) |
| `FileMenuTest`, `LanguageLookTest` (app/shared) | Save, Recent, Quit; हिंदी और Hinglish रूप |
| `EditorStringsTest` | तीनों भाषाओं की सूची बराबर लंबी |

Coordinate तस्वीर से पढ़ो: test चलाओ, PNG खोलो, जगह का pixel लिखो। Layout बदले तो पुराने tests के coordinate भी बदलने पड़ सकते हैं।

**जो इन tests से पता नहीं चलता** और असली app में देखना होता है: Mac की ऊपर वाली menu पट्टी, Finder (खोलना, खींचकर डालना), mic, speaker की आवाज़, असली video की रफ़्तार।

## 5. Code का नक़्शा

`timeline/src/commonMain/kotlin/org/droidhubworld/timeline/`

| कहाँ | क्या |
|---|---|
| `ui/TimelineEditor.kt` | शुरुआत। चौड़ाई ≥ 900 dp और ऊँचाई ≥ 500 dp = desktop (`wide`); उससे कम = tablet / phone |
| `ui/editor/EditorCore.kt` | सांझा दिमाग: चुनाव, sheets, काटना, हटाना। `DeskState` (जो दिखाना है) और `DeskCommands` (जो करना है) यहीं भरते हैं |
| `ui/desktop/DesktopEditor.kt` | desktop का ढाँचा, toolbar, Inspector |
| `ui/desktop/DesktopFrame.kt`, `DeskLayout.kt` | header और panel; कौन सा panel / tab खुला है (`DeskLayout.open(Dock.TEXT, 1)`) |
| `ui/desktop/DeskTimeline.kt`, `Waveform.kt` | timeline |
| `ui/desktop/inspector/` | clip / overlay का Inspector: `ClipInspector.kt` (ढाँचा), हर tab की file, `InspectorParts.kt` (slider, खाना, graph), `Subject.kt` (चुनी चीज़ पढ़ना-बदलना) ; text `TextInspector.kt`, effect / transition / preset `LookInspectors.kt`, sticker `StickerTab.kt`, आवाज़ `AudioInspector.kt`, preview पर text `TextStage.kt` |
| `model/AudioFx.kt`, `core/.../audio/AudioChain.kt` | आवाज़ पर क्या लगा है (`Voice.effects` की लिखावट) और उसके ffmpeg filter (desktop server और Android दोनों यही) |
| `ui/desktop/Picked.kt` | चुना हुआ text / effect / transition / preset (`DeskLayout.part`)। Clip, overlay या आवाज़ चुनते ही यह ख़ाली हो जाता है |
| `ui/TextPaint.kt`, `model/TextLook.kt` | text का नया रूप: बनाना और हिसाब |
| `ui/desktop/DeskInspector.kt` | Inspector का ख़ाली रूप और पुराने टुकड़े |
| `ui/desktop/DeskMenus.kt`, `MenuPopup.kt`, `DeskDialogs.kt` | menu, right-click, dialog |
| `ui/desktop/DeskKeys.kt` | सारे shortcut |
| `ui/desktop/MediaDrag.kt` | बाएँ panel से timeline पर खींचना |
| `ui/desktop/library/` | बायाँ panel, हर tab की अपनी file |
| `ui/mobile/` | phone (मत छूना) |
| `model/` | data और हिसाब, UI के बिना (यहीं unit test लिखो) |
| `host/TimelineHost.kt` | app से माँगी जाने वाली चीज़ें: file, mic, याद रखना, export |
| `host/EditorLabels.kt` | शब्दों की English सूची |

App की ओर: `app/shared/.../timeline/AppTimelineHost.kt` (host का असली काम), `EditorStrings.kt` (तीनों भाषाएँ), `ReelAdapter.kt` (Timeline ↔ `reel.json`)। Desktop: `app/desktopApp/.../main.kt`, `DesktopMic.kt`, `DesktopAudioOut.kt`। Server: `server/.../routes/`।

### अक्सर के काम

- **नया शब्द:** `host/Shelf.kt` (बायाँ panel), `host/Prop.kt` (Inspector) या `host/Word.kt` (menu) के **अंत में** नाम जोड़ो, फिर `EditorLabels.kt` और `EditorStrings.kt` की "|" वाली सूची के अंत में तीनों भाषाओं में। इस्तेमाल: `s.shelf(Shelf.X)`, `s.prop(Prop.X)`, `s.word(Word.X)`।
- **नया menu या shortcut:** `DeskMenus.kt` में `MenuEntry`; key `DeskKey` से। Menu, tooltip और keyboard तीनों अपने-आप एक रहते हैं।
- **Coming soon:** `MenuEntry(soon = true)`, `ArtCard(ready = false)`, या `host.message(s.comingSoon)`।
- **Timeline बदलना:** हमेशा `run.edit(नई timeline)`। Undo और ताला अपने-आप लगते हैं। ताज़ा timeline `run.now()` से लो, `state.timeline` से नहीं (वह पुरानी हो सकती है)।
- **Inspector की slider:** `SlideRow(नाम, मान, सीमा, edits) { v -> it.बदलो(v) }`। `Edits` पूरे खींचने को एक Undo बनाता है और हमेशा ताज़ा timeline लेता है।
- **किसी चीज़ का Inspector खोलना:** `run.pick(Picked(Part.TEXT, clip, line = n))`। Text का नया रूप-field: `TextLook` (लिखना-पढ़ना दोनों), फिर `TextPaint.kt`, `rich.js` और `CardRenderer.kt`।
- **दिखने वाला नया बदलाव** (रंग, जगह, आकार): preview, `Tools/makereel.py` और Android के `tools/makereel/` **तीनों** में, और `model/Shown.kt` में (OFF पर हटे)।
- **Project में नया field:** `model/Timeline.kt` + `ReelAdapter.kt` (दोनों दिशा) + `ReelAdapterTest`। Default मान पर `reel.json` में कुछ मत लिखो, ताकि पुराने project वैसे ही रहें।
- **App में याद रखना** (project में नहीं): `host.recall(key)` / `host.keep(key, value)`।

### जिनमें फँस चुके हैं

- Dialog के **अंदर** ही `requestFocus()` करो। बाहर वाले `LaunchedEffect` के समय खाना बना ही नहीं होता, इसलिए Enter / Esc नहीं चलते थे।
- `LaunchedEffect` में composition के `val` और `var` state को मत मिलाओ: state नया और `val` पुराना हो सकता है (Fit इसी से कभी ग़लत चौड़ाई लेता था)।
- लिखते समय shortcut अपने-आप बंद रहते हैं (`DeskKeys`)। हटे हुए बटन से keyboard भी अपने-आप editor के पास लौटता है।
- `org.droidhubworld.timeline.model.Key` और compose का `Key` एक नाम के हैं: `androidx.compose.ui.input.key.Key` अलग से import करो।
- `inspector/` की files में चुनी चीज़ का नाम `it` है: अंदर के lambda में parameter का नाम लिखो (`{ v -> }`), वरना `it` ढक जाता है।
- Phone timeline पर 262142 px से चौड़ी चीज़ crash करती है (`strip()` देखो)।

## 6. User के फ़ैसले बाक़ी

1. **Music library:** गाने कहाँ से आएँगे, licence क्या होगा। तब तक Music tab में अपने गाने लाए जाते हैं। Sound FX की 15 आवाज़ें हमारी अपनी बनाई हैं।
2. **नाम:** "Canvas" रखें या design वाला "Background" (Phase 7)।
3. **YouTube / Instagram upload:** उनके developer account और मंज़ूरी चाहिए (Phase 9)।

## 7. पता है, अभी ठीक नहीं किया

- Android वाले ffmpeg में `equalizer`, `bandreject`, `acompressor`, `amix` filter नहीं हैं: EQ, Hum removal, Enhance voice और Mix सिर्फ़ desktop पर। Desktop पर बनी आवाज़ की file project के साथ जाती है, पर phone पर उसी आवाज़ पर दोबारा cleanup / effect लगाना fail होगा।
- Project का पुराना `music` field (पट्टी वाली आवाज़ नहीं) चुनकर Inspector में नहीं खुलता।
- `LayoutNode not found in RectList` (tests का कभी-कभी गिरना) ठीक हुआ: screen tests अब AWT के UI thread पर चलते हैं (`timeline/src/testKit/.../TestScene.kt`, `onUi { }`)। नया screen test भी इसी के अंदर लिखें।
- Phone पर voiceover रिकॉर्ड करने से पहली audio पट्टी पर उसी जगह शुरू हुआ music हट जाता है (undo से वापस)। Desktop पर ठीक है; phone में भी `apart = true` से हो सकता है, user से पूछकर।
- Hinglish में कुछ पुराने शब्द देवनागरी में हैं ("सभी", "जल्द आएगा", "ऊपर wipe"); ये phone से सांझे हैं।
- `Tools/makereel.py` और `Tools/textanim/` (नई file `rich.js`) के बदलाव cloud पर publish नहीं हुए।

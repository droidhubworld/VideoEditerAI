# Mobile editor: V11 के 14 बिंदु, popup की timeline, और 29 demo video (26 दिसंबर 2026)

- **दायरा:** सिर्फ़ mobile का UI। Desktop का UI नहीं बदलेगा।
- **स्रोत:** V11 बग रिपोर्ट (25 दिसंबर) और `/Volumes/MyExternalDrive/JugnuClip/DEMO VIDEO` के 29 video (ज़्यादातर CapCut की screen recording)।
- **हाल:** चरण 1 चल रहा है। बिंदु 5, 7, 9, 10, 11, 12, 13, 14 बन गए, phone पर जाँच बाक़ी। बचे: 1, 2, 3, 4, 6, 8।
- **जाँच कैसे हुई:** हर video से बराबर दूरी के 13–16 frame देखे, पूरा video चलाकर नहीं देखा और आवाज़ नहीं सुनी। बग की वजह code पढ़कर निकाली है, phone पर दोहराकर नहीं।

## एक बिंदु पर काम का तरीक़ा

1. बग दिखाने वाला test लिखना (पहले fail हो)। 2. ठीक करना। 3. `bash scripts/check.sh`।
4. Phone पर install **पूछकर**, फिर आपकी जाँच। 5. नीचे "हाल" भरना, तब अगला बिंदु।

**साझा code:** कुछ हिसाब desktop भी इस्तेमाल करता है। वहाँ UI वही रहेगा, पर नतीजा सुधरेगा। ऐसे बिंदुओं पर 🔗 है। जहाँ `makereel.py` भी बदलेगा वहाँ Tools दोबारा publish करना होगा (आपकी अनुमति से)।

---

## चरण 1: timeline और menu के बग (छोटे, पहले यही)

| क्रम | बिंदु | वजह (code में मिली) | सुधार | हाल |
|---|---|---|---|---|
| 1.1 | **7** आख़िरी keyframe पर Opacity | `openOpacity()` में `time >= अंत` को "clip के बाहर" माना जाता है, इसलिए playhead शुरुआत पर जाता है | अंत भी clip के अंदर गिना जाए। यही शर्त Adjust, Volume, Speed, Effects, Animation, Filters, Transition, Rotate खोलने में भी है: सबके लिए एक ही function | 🟡 बना, test पास (26 दिसंबर); phone पर install हुआ, आपकी जाँच बाक़ी |
| 1.2 | **5** चुनने पर playhead कूदना | `trackCalls()` में `select` और `pickOverlay` दोनों चुनते ही `onSeek(शुरुआत)` करते हैं; `TimelineEditor.select()` भी | चुनने पर सिर्फ़ चुनाव। Trim handle 18 dp का है: दिखने में वही, छूने की जगह दोनों ओर 12–16 dp ज़्यादा; छूते ही रंग बदले | 🟡 बना, test पास (26 दिसंबर); phone पर install हुआ, आपकी जाँच बाक़ी |
| 1.3 | **11** दूसरी clip पर bottom bar | `shelf.reset()` तभी चलता है जब चीज़ की *क़िस्म* बदले (clip → overlay), clip → clip पर नहीं | चुनी चीज़ का नंबर बदलते ही reset | 🟡 बना, test पास (26 दिसंबर); install और आपकी जाँच बाक़ी |
| 1.4 | **9** Split | Player bar का ✂ सीधे `TimelineModel.split` (हमेशा main clip) बुलाता है; सही function `splitNow()` पहले से है | ✂ सिर्फ़ player bar में, `splitNow()` से। नीचे की पट्टियों से Split हटे। Text अभी clip से बँधा है, इसलिए text का split 4.4 के साथ | 🟡 बना, test पास (26 दिसंबर); install और आपकी जाँच बाक़ी |
| 1.5 | **3** अपने आप effect 🔗 | नई `Clip` का `motion` पहले से `"out"` है: हर नई clip पर "Zoom out" और शुरू में झटका | नई जोड़ी clip `"none"` से शुरू हो। Text to Reel और Best Clips का अपना motion वही रहे; पुराने project अपने आप न बदलें | 🟡 बना (26 दिसंबर); install और आपकी जाँच बाक़ी |
| 1.6 | **12** Overlay पूरा बाहर न जाना 🔗 | तीन सीमाएँ: overlay का `x`,`y` 0–1 (`placeOverlay`, `OverlayLayer`), keyframe खिसकाव ±0.9 (`KeyHold`), slider ±100% | सीमा overlay के नाप से निकले (आधा frame + आधा overlay), चारों ओर। पूरा बाहर हो तो timeline से चुनकर वापस ला सकें | 🟡 बना, test पास (26 दिसंबर); install और आपकी जाँच बाक़ी |
| 1.7 | **10** दबाकर खिसकाना | (क) Timeline का अपना long-press चुनी हुई पट्टी का इशारा खा लेता था। (ख) पट्टी उँगली से आधी दूरी चलती थी: Compose साथ चलती चीज़ को move नहीं भेजता | पहले phone जैसा test बनाकर दोहराना, फिर दोनों का एक ही इशारा: दबाओ → हल्का vibration और उठी हुई पट्टी → खींचो | 🟡 बना, test पास (26 दिसंबर); install और आपकी जाँच बाक़ी |

> बिंदु 10 में "Playhead" का मतलब **clip / overlay की पट्टी** है (user ने पक्का किया, 26 दिसंबर)।

## चरण 2: तस्वीर के बग

| क्रम | बिंदु | वजह | सुधार | हाल |
|---|---|---|---|---|
| 2.1 | **1** नया video image के पीछे | (क) Preview में सारे video overlay पहले, फिर सारी तस्वीरें बनती हैं, क्रम कुछ भी हो (`OverlayLayer`)। (ख) नया overlay नीचे की पहली ख़ाली पट्टी में जाता है, इसलिए export में भी पीछे जा सकता है 🔗 | Preview पट्टी के क्रम में ही बनाए; नया overlay उस समय की सबसे ऊपर वाली पट्टी के ऊपर | 🟡 बना (26 दिसंबर); install और आपकी जाँच बाक़ी |
| 2.2 | **6** Opacity पर काली पट्टी 🔗 | Opacity 100% से कम होते ही preview की परत frame के नाप पर कट जाती है; zoom से बाहर वाला हिस्सा खो जाता है। Android export में zoom के बाद frame पहले कटता है, फिर खिसकता है: वहाँ पट्टी बिना opacity के भी आ सकती है | Zoom और keyframe का खिसकाव एक साथ लगे, काटना आख़िर में। Preview, Android export और `makereel.py` तीनों मिलाना | 🟡 बना (26 दिसंबर); install और आपकी जाँच बाक़ी |
| 2.3 | **4** Filmstrip पूरा बंद न होना 🔗 | कम से कम नाप 0.05 तय है, और नरम किनारा 0 पर भी हल्की पट्टी छोड़ता है | नाप 0 तक जाए; 0 पर mask पूरा बंद (Invert में पूरा खुला)। नाप छोटा हो तो feather भी उसी हिसाब से घटे | 🟡 बना (26 दिसंबर); install और आपकी जाँच बाक़ी |
| 2.4 | **2** Corner Radius 🔗 | "rounded" shape का कोना 35% पर तय है | Mask में नया मान `round` 0–100%; पुराने project वैसे ही खुलें। Main और overlay दोनों की sheet में | 🟡 बना (26 दिसंबर); install और आपकी जाँच बाक़ी |

## चरण 3: हर popup में timeline दिखे (बिंदु 13, 14, 8)

**अभी:** `PhoneLayout` में popup, player bar के नीचे का सब कुछ ढक लेता है। इसलिए सुधार एक ही जगह होगा और सब popup पर लगेगा।

Video में दो तरह के popup हैं:
- **छोटे** (Mask, Opacity, Position / Zoom / Rotate, Graphs, Speed curve की सूची): ऊपर main पट्टी और चुनी हुई पट्टी, playhead और ◆ सहित दिखती रहती है।
- **बड़े** (Effects, Animation, Transitions की grid, Beats, Custom speed का graph): timeline छिप जाती है।

हम दोनों में timeline दिखाएँगे (बिंदु 13 यही माँगता है):

```
┌ Preview ───────────────────────────┐
├ ▶  ↶ ↷   ◀◇  +◆/−◆  ◇▶   0:02 / 0:13 ┤  player bar
├ mini timeline 56 dp: चुनी clip की    ┤  filmstrip, ◆ / ◇, playhead
│ पट्टी; खींचो = समय, ◆ दबाओ = वहीं जाओ │
├ ✕  नाम          Invert / Apply  ✓ ┤
│ सिर्फ़ इस tool के controls            │
└────────────────────────────────────┘
```

| क्रम | काम | हाल |
|---|---|---|
| 3.1 | Mini timeline का एक हिस्सा, `PhoneLayout` में; पहले Mask और Opacity पर | 🟡 बना, test पास (26 दिसंबर); install और आपकी जाँच बाक़ी |
| 3.2 | बाक़ी clip वाले popup: Filters, Adjust, Effects, Animation, Transitions, Speed, Volume, Crop / Rotate, Chroma, Blend, Transform | 🟡 बना, सिवाय Crop, Rotate और Chroma के पूरे परदे के: वहाँ अपनी समय की पट्टी है, ◆ नहीं |
| 3.3 | Text, Sound, Voiceover, Captions, Sticker, Background, Beats: वही पट्टी, उस चीज़ के समय के साथ। Keyboard खुला हो तो छिपे | 🟡 बना, test पास (26 दिसंबर); install और आपकी जाँच बाक़ी |
| 3.4 | Keyframe के बटन popup में चालू (अभी Opacity और Keyframe के अलावा ताला है)। जिस tool में keyframe नहीं चलता वहाँ ◆ धुँधला | 🟡 ◆ के निशान और आगे-पीछे के बटन हर clip / overlay popup में; ◆ जोड़ना Opacity और Keyframe में। Mask में 4.1 के साथ |
| 3.5 | **बिंदु 14:** popup में ▶ = सिर्फ़ चुनी clip loop में, "Clip loop" के निशान के साथ। Transitions में cut से 0.5 s पहले से 0.5 s बाद तक। ✓ / ✕ पर पूरा project | 🟡 बना, test पास (26 दिसंबर); install और आपकी जाँच बाक़ी |
| 3.6 | **बिंदु 8:** Video scopes mobile पर भी रहेंगे, पर **Pro** समूह में; आम More tools की सूची से हटेंगे | 🟡 बना (26 दिसंबर); install और आपकी जाँच बाक़ी |
| 3.7 | हर popup में नाप की जाँच: छोटे phone (360×640) पर भी preview, पट्टी और controls तीनों दिखें, कुछ कटे नहीं | 🟡 360×640 पर Speed, Filters, Adjust, Effects, Transitions, Mask, Volume, Animation देखे; बाक़ी popup बाक़ी |

### Menu साफ़ कैसे होंगे

- **Mask:** shape की पट्टी; चुने shape को दोबारा दबाओ = "Adjust", जिसमें tab **Position (X, Y) · Size (W, H) · Rotate · Feather · Corners** और Reset। नीचे Invert · नाम · ✓।
- **Transform** (clip और overlay): **Position · Zoom · Rotate**, हर एक का ruler और अंक।
- **Opacity:** एक slider और अंक, बस।
- **Graphs:** curve के छोटे चित्र; चुने हुए को दबाओ = बड़ा graph।
- **Speed:** Normal | Curve; Curve में तैयार आकार, चुने हुए को दबाओ = graph।
- **Effects:** ऊपर खोज और श्रेणी, नीचे grid; चुने हुए को दबाओ = Adjust (Intensity आदि)।
- नियम: एक popup में एक काम, अंक हमेशा दिखे, ✕ = वापस, ✓ = रखो, Reset हर जगह उसी कोने में।

## चरण 4: video के वे option जो हमारे app में नहीं या अधूरे हैं

**पहले से हैं** (सिर्फ़ रूप और phone पर जाँच): Split, Duplicate, Replace, Freeze, Reverse, Crop, Volume, Fade, Extract audio, Beats, Speed curve, Smooth slow-mo, Auto background हटाना, Chroma key, Opacity, Blend (6), Animation In / Out / Combo, Transitions + Apply to all, Filters, Adjust, Color curves, keyframe और उनकी चाल, Captions, Ratio, Background।

| क्रम | कमी | किन video में (नीचे का नंबर) | काम | हाल |
|---|---|---|---|---|
| 4.1 | **Mask पर keyframe** (अभी keyframe में सिर्फ़ जगह, नाप, घुमाव, opacity) 🔗 | 3, 9, 12 | Mask की जगह / नाप / घुमाव / feather keyframe में; preview और दोनों export | 🟡 बना (26 दिसंबर); install और आपकी जाँच बाक़ी |
| 4.2 | **Main ⇄ Overlay** बदलना ("Overlay" / "Main track" बटन) | 1, 9, 11, 13, 14, 18, 20, 28 | एक दबाव में clip नीचे या ऊपर, सब setting साथ | 🟡 बना (26 दिसंबर); install और आपकी जाँच बाक़ी |
| 4.3 | **Effects की अपनी पट्टी:** समय और लंबाई अपनी, एक साथ कई, और किस पर लगे (main / overlay)। अभी एक clip पर एक ही effect 🔗 | 1, 5, 10, 14, 19, 25, 29 | नया track; सबसे बड़ा काम | ☐ |
| 4.4 | **Text अपनी पट्टी पर:** clip से आज़ाद, split, trim, keyframe 🔗 | 8, 15, 17, 19 | Text का अपना समय | ☐ |
| 4.5 | **Filter / Adjust की पट्टी** पूरे project या हिस्से पर 🔗 | 4, 6, 15, 21, 25 | 4.3 के track पर ही | ☐ |
| 4.6 | Overlay का video के अंत से आगे जाना (अभी main की लंबाई तक सीमित) 🔗 | 7, 14, 17 | Project की लंबाई = सबसे आख़िरी चीज़ | ☐ |
| 4.7 | **Arrange layers** popup (आगे / पीछे) | 1, 12, 26 | पट्टी खींचना पहले से है; अलग popup जोड़ना | 🟡 बना (26 दिसंबर); install और आपकी जाँच बाक़ी |
| 4.8 | Background हटाने में **brush / erase** और **Stroke** (रंग, मोटाई, opacity) 🔗 | 26, 28 | Mask को हाथ से सुधारना; किनारे की रेखा | ☐ |
| 4.9 | Graph के और आकार (Flow, Rebound) और बीच में कई बिंदु | 5, 6, 11, 19 | अभी 16 चाल और दो handle वाली अपनी curve है | 🟡 7 नई चालें बनीं; बीच में कई बिंदु बाक़ी |
| 4.10 | Beats में अपने हाथ से beat जोड़ना / हटाना | 4, 6, 16, 24 | अभी अपने markers हैं; उन्हें Beats popup से मिलाना | ☐ |
| 4.11 | Motion blur में Blend, Direction, Times (अभी एक ही मात्रा) 🔗 | 21 | | ☐ |
| 4.12 | Collage: कई clip चुनकर सीधा grid | 15 | तैयार ढाँचे 2, 3, 4 खाने | ☐ |
| 4.13 | Effects, Animation और Transitions में खोज और श्रेणी | 8, 11, 14, 19, 23, 25, 27 | Transitions में श्रेणी पहले से है | ☐ |

**इस योजना में नहीं:** AI image, AI video, AI avatar, AI remove, lip sync, और video 9 व 18 में ChatGPT / Gemini से बनाई तस्वीर। ये बाहरी सेवा और ख़र्च के काम हैं।

## 14 बिंदुओं के बाद: video जैसे सारे option और आसान menu (user, 26 दिसंबर)

सारे 14 बिंदु पूरे होने पर, चरण 4 के साथ और चरण 5 से पहले। लक्ष्य: app user-friendly हो।

| क्रम | काम | हाल |
|---|---|---|
| 4A.1 | **Menu खुला हुआ:** Edit / Look / Sound / Motion / Pro के अंदर छिपे tools बाहर, एक ही खिसकने वाली पट्टी में, जैसा video में है। Clip, photo, overlay, sticker, आवाज़ सबके लिए; सबसे ज़्यादा काम वाले पहले | 🟡 बना (26 दिसंबर); install और आपकी जाँच बाक़ी |
| 4A.2 | **पूरी सूची:** 29 video शुरू से अंत तक देखकर हर effect, animation, keyframe, curve, transition और UI option लिखना (किस video में, किस सेकंड पर), और app से मिलान | ✅ [demo-options-list.md](demo-options-list.md) (26 दिसंबर) |
| 4A.3 | **जो नहीं है वह बनाना:** ऊपर की चरण 4 वाली सूची + 4A.2 में मिली नई चीज़ें; एक-एक करके, preview और export दोनों में चले तभी पूरा | 🟡 चल रहा है; क्रम और हाल सूची में |
| 4A.4 | **आसान है या नहीं:** हर video का काम app में शुरू से करके देखना, कहाँ अटके वह ठीक करना | ☐ |
| 4A.5 | **Testing guide दोबारा:** `docs/testing` (12 Word फ़ाइलें, `source/map-mobile.txt`, `mobile.txt`) अब भी Edit / Look / Sound / Motion / Pro वाली पुरानी पट्टी दिखाता है। 4A.3 के बाद एक साथ नया करना; नई पट्टी के डिब्बे `PhoneMoreTest.clipBar` की `BOX` lines देती हैं | ☐ |

ध्यान: 4A.1 के बाद बिंदु 11 वाला समूह (`ToolShelf`) नहीं रहेगा; पट्टी तब भी दूसरी चीज़ चुनते ही शुरू से दिखे। AI वाले option (AI image, AI video, lip sync) पर user से अलग से पूछना है।

## हर popup का एक नियम (user, 26 दिसंबर 2026 रात)

Editor में timeline के ऊपर आने वाले **हर** popup पर:

1. **Timeline न ढके:** popup के ऊपर असली timeline साफ़ दिखे और popup खुला रहते बाएँ-दाएँ खिसके। Preview जितना हो सके बड़ा।
2. **बाँटना:** लंबा popup tab में बँटे, एक बार में एक काम।
3. **Tab और Reset सबसे नीचे।** नीचे के किनारे पर खींचने वाली कोई चीज़ नहीं: Android में वहाँ बाएँ-दाएँ खींचने से app बदल जाता है।
4. **Slider की जगह ruler,** और ruler कम ऊँचा।
5. **ऊपर का हिस्सा पतला:** पकड़ने की लकीर अलग जगह न ले, Done button कम ऊँचा।
6. **कटी जगह में असली पीछे वाला दृश्य,** चौकोर खाने नहीं।

| क्रम | Popup | हाल |
|---|---|---|
| P1 | Mask, Arrange layers | 🟡 install 26 दिसंबर 23:56; user की जाँच बाक़ी |
| P2 | सब popup: पतला ऊपरी हिस्सा, ruler वाला रूप | 🟡 install 26 दिसंबर 23:56; user की जाँच बाक़ी |
| P3 | एक-दो मान वाले: Opacity, Volume, Speed, Adjust, Keyframe | 🟡 install 27 दिसंबर 00:10; user की जाँच बाक़ी |
| P4 | Grid वाले: Filters, Effects, Animation, Transitions | 🟡 install 27 दिसंबर 00:22; user की जाँच बाक़ी |
| P5 | बाक़ी: Overlay (Transform इसी में), Sticker, Text, Titles, Sound, Voiceover, Captions, Background, Ratio, Beats, Multi-track, More tools, Reverse, Replace, Rearrange, Cleanup, Voice effects, Extract | 🟡 बना (27 दिसंबर); install 27 दिसंबर 00:50, user की जाँच बाक़ी |
| P6 | पूरे परदे वाले: Crop, Rotate, Remove background | 🟡 बना (27 दिसंबर), clip की अपनी पट्टी; install 27 दिसंबर 00:50, user की जाँच बाक़ी |

## चरण 5: हर video से एक template (29)

**पहले ढाँचा (5.0):** आज के 1800 template सिर्फ़ लिखावट, रंग और एक transition हैं। इन 29 के लिए ऐसा template चाहिए जिसमें ख़ाली खाने हों (video / photo, कम से कम लंबाई), और उनके साथ overlay, mask, keyframe, speed curve, effect व transition पहले से लगे हों। User सिर्फ़ अपनी clip चुने।

**नियम:** तरीक़ा और timing हमारी अपनी बनेगी। Video की तस्वीरें, गाने, logo या creator के नाम app में नहीं जाएँगे; नमूने के लिए अपनी या free-licence की media।

हर template बनाने से पहले वह video पूरा देखा जाएगा, आवाज़ सहित। "चाहिए" = चरण 4 का कौन-सा काम पहले हो।

| # | Video | उसमें क्या है | Template (काम का नाम) | चाहिए | हाल |
|---|---|---|---|---|---|
| 1 | `VID_…075324_072` | पीछे बड़ी B&W छाया, आगे कटा हुआ व्यक्ति, खड़ी लिखावट | Shadow Portrait | 4.2, 4.3 | ☐ |
| 2 | `VID_…075723_958` | आड़ी-खड़ी पट्टियों से अगली photo खुलना | Cross Strips | चरण 2 | ☐ |
| 3 | `VID_…080107_006` | तिरछी Filmstrip mask का खुलना | Slash Reveal | 4.1 | ☐ |
| 4 | `VID_…080501_207` | Beat पर cut, custom speed curve, slow-mo | Velocity Ride | 4.5 | ☐ |
| 5 | `VID_…080858_437` | Beat पर keyframe zoom और graph | Beat Zoom | 4.3, 4.9 | ☐ |
| 6 | `VID_…081044_970` | Beat cut, zoom, graph, transitions, ऊपर filter | Smooth Beat | 4.5, 4.9 | ☐ |
| 7 | `VID_…081321_055` | गोल mask से मुड़ा cinema frame, photo की क़तार | Curved Slider | 4.6 | ☐ |
| 8 | `VID_…081457_077` | आगे कटा व्यक्ति, lyrics, flash और fade | Lyric Flash | 4.4 | ☐ |
| 9 | `VID_…081802_761` | तिरछी mask से logo का धीरे खुलना | Logo Wipe | 4.1, 4.2 | ☐ |
| 10 | `VID_…082121_948` | शादी की photo, पट्टी / X / हीरे जैसे खाने (तरीक़ा नहीं दिखाया) | Wedding Panels | 4.3 | ☐ |
| 11 | `VID_…082359_806` | काले परदे पर व्यक्ति का नीचे से उठना | Cutout Rise | 4.2, 4.9 | ☐ |
| 12 | `VID_…094712_392` | शहर की photo, बीच में सफ़ेद रेखा वाला बँटवारा | White Line Split | 4.1, 4.7 | ☐ |
| 13 | `VID_…094836_805` | आसमान में उसी व्यक्ति की हल्की बड़ी छवि | Sky Ghost | 4.2 | ☐ |
| 14 | `VID_…094950_656` | दीवार पर चलती photo, 3D झुकाव, पानी की परछाईं | 3D Wall | 4.2, 4.3, 4.6 + नया 3D effect | ☐ |
| 15 | `VID_…095142_626` | 4 खानों का grid, बीच में गोल photo और नाम | Summer Grid | 4.4, 4.5, 4.12 | ☐ |
| 16 | `VID_…095852_203` ⚠️ | व्यक्ति के पीछे रंगीन पट्टी में photo | Band Behind | चरण 2 | ☐ |
| 17 | `editb_yadii_25ad…` | 0.1 s की तेज़ clip, बीच की पट्टी में शीर्षक | Cinematic Band | 4.4, 4.6 | ☐ |
| 18 | `editb_yadii_b9a5…` | इमारत का टुकड़ों में गिरकर जुड़ना, धुआँ | Building Drop | 4.2 | ☐ |
| 19 | `mujju.studio_3309…` | B&W पृष्ठभूमि, रंगीन व्यक्ति का नीचे से आना | Colour Walk | 4.3, 4.4, 4.9 | ☐ |
| 20 | `mujju.studio_5188…` | एक-एक कर खुलते खड़े खाने, सफ़ेद flash | Panel Stagger | 4.2 | ☐ |
| 21 | `mujju.studio_55c8…` | Bullet curve, slow-mo, motion blur | Bike Blur | 4.5, 4.11 | ☐ |
| 22 | `mujju.studio_6957…` | चेहरे पर फूलों का video, लगभग 57% opacity | Double Exposure | कुछ नहीं | ☐ |
| 23 | `mujju.studio_702b…` | आसमान की आड़ी पट्टियाँ, नीचे से व्यक्ति | Sky Shutter | चरण 2 | ☐ |
| 24 | `mujju.studio_8f20…` | चाँद और चेहरा, beat पर अदला-बदली | Moon Beat | 4.10 | ☐ |
| 25 | `mujju.studio_a2e2…` | सुनहरी मुलायम रोशनी वाला effect और filter | Dreamy Light | 4.3, 4.5 | ☐ |
| 26 | `mujju.studio_a91d…` | किनारे की रेखा वाला कटा व्यक्ति, blend से lyrics | Outline Lyrics | 4.7, 4.8 | ☐ |
| 27 | `mujju.studio_b265…` | हर cut पर Slice transition और glitch आवाज़ | Slice Cuts | कुछ नहीं | ☐ |
| 28 | `mxtuts126_4648…` | Freeze, brush से जूता काटकर उड़ाना | Object Fly-out | 4.2, 4.8 | ☐ |
| 29 | `virexon.visuals_f079…` | चेहरे के पीछे mask से कटे टुकड़े, धुंध | Layer Slices | 4.3 | ☐ |

⚠️ Video 16 की file थोड़ी टूटी हुई है (decode की गलतियाँ आईं), पर ज़्यादातर frame दिखे।

**क्रम:** पहले जिनमें कुछ नया नहीं चाहिए (22, 27), फिर चरण 2 वाले (2, 16, 23), फिर चरण 4 के हर काम के पूरा होते ही उसके template।

## User के फ़ैसले (26 दिसंबर 2026)

1. **Video scopes (बिंदु 8):** mobile पर भी रहें, Pro में।
2. **चरण 4 का क्रम:** पहले 4.1 (mask पर keyframe), 4.2 (Main ⇄ Overlay), 4.3 (Effects की पट्टी); फिर बाक़ी।
3. **बिंदु 10:** "Playhead" = clip / overlay की पट्टी।

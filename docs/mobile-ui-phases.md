# Phone UI: design की 163 images, बदलने का तरीक़ा और phase (22 दिसंबर 2026)

स्रोत: `/Volumes/MyExternalDrive/EduVersam` की mobile images (M1–M163) और "Jugnu app mobile … menu spec" फ़ाइलें, साथ में Master Tools spec V16।
Desktop वाला हिसाब [desktop-ui-phases.md](desktop-ui-phases.md) में है। **अभी phone का कोई code नहीं बदला गया।**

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
| M1 | रंग-रूप, ऊपर के बटन, ⋮ menu, ख़ाली screen, icon | M7, M9, M90, M91, M102 | 5 | ढाँचा है, रूप अलग | बाक़ी |
| M2 | Timeline, track, चुनी हुई clip, नीचे की पट्टी | M98–M100, M104, M105 | 5 | बीच वाले playhead की timeline है | बाक़ी |
| M3 | साझा sheet + clip का रूप: Filters, Effects, Opacity, Remove BG, Transitions, Crop, Rotate, Mask | M101, M103, M106–M113, M137, M138, M144–M150 | 19 | सब tool चलते हैं | बाक़ी |
| M4 | Clip की आवाज़ और समय: Volume, Cleanup, Voice effects, Extract, Speed, Reverse, Replace, Rearrange | M114–M136, M139–M143 | 28 | ज़्यादातर चलते हैं; Rearrange सिर्फ़ संदेश | बाक़ी |
| M5 | Text और Titles | M1–M6, M8, M10–M16, M151–M157 | 21 | Titles हैं; Font, Style, Shadow, Bubble "Coming soon" | बाक़ी |
| M6 | Sound और Voiceover | M17–M22, M62–M75 | 20 | Music और recording है; SFX, My files, Extract tab नहीं | बाक़ी |
| M7 | Overlay और Sticker | M23–M49 | 27 | दोनों जुड़ते हैं; sticker के अलग tool अधूरे | बाक़ी |
| M8 | Captions | M50–M61 | 12 | Auto captions और line बदलना है; Bilingual sheet, animation की जाँच बाक़ी | बाक़ी |
| M9 | Background और Ratio | M76–M89, M92–M97 | 20 | BG sheet है; Ratio export sheet से खुलता है | बाक़ी |
| M10 | Pro: Keyframe, Multi-track, Timeline & Beats | M158–M163 | 6 | Keyframe है; बाक़ी दो sheet नहीं | बाक़ी |

कुल: 163 images। "App में अभी" वाला column code की tool सूची से है; हर phase की शुरुआत में बारीक़ मिलान होगा।

## हर phase में मुख्य काम

- **M1:** काला-पीला रंग; "JugnuClip" और "Export" की गोलियाँ; ⋮ menu; "यहाँ वीडियो या फ़ोटो जोड़ें" वाला खाना; play / undo / redo / keyframe / link / fullscreen और समय वाली पट्टी। सबसे पहले, क्योंकि बाक़ी सब इसी पर टिकेंगे।
- **M2:** Text, Overlay, Music, Voiceover, Video की पाँच पंक्तियाँ, आँख और speaker के बटन, बीच का transition बटन, पीले trim handle, preview पर zoom और सीध की रेखाएँ।
- **M3:** एक ही sheet ढाँचा (✕, नाम, Apply to All, Done) बनेगा जिसे आगे सब phase इस्तेमाल करेंगे। **Adjust की image नहीं है**: वह रहेगा, इसी ढाँचे में।
- **M4:** Speed के Normal / Curve tab, Rearrange की खींचने वाली पट्टी।
- **M5:** सात tab (Font, Style, Color, Animation, Bubble, Effects, Shadow)। नए font download करने से पहले अनुमति ली जाएगी।
- **M6:** Android पर अभी app के अपने sound effects की सूची नहीं आती; वह जोड़नी होगी। Online music library का स्रोत और licence तय होना बाक़ी है।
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

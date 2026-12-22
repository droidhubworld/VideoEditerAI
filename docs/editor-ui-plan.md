# Video editor: नए UI की योजना और कमियाँ (22 दिसंबर 2026)

स्रोत: `/Volumes/MyExternalDrive/EduVersam/Editer UI/` — mobile app doc (PDF + images), DESKTOP IMAGE (61 images + V30 PDF)।
App की तरफ़ की बातें code पढ़कर लिखी हैं, app चलाकर नहीं जाँचीं। अभी कोई code नहीं बदला।

## 1. App में कैसे बनेगा

**नियम: हर option एक ही जगह लिखा जाएगा, दोनों UI वहीं से पढ़ेंगे।**

- **एक साझा tool सूची** (`timeline/.../ui/tools/`): हर tool का id, नाम (English / हिंदी / Hinglish), icon, किस चुनाव पर दिखे (कुछ नहीं / video / photo / overlay / audio / text), और कौन सा panel खुले।
- **एक ही panel, दो जगह:** आज के `ui/mobile/*Sheet.kt` के अंदर का हिस्सा `ui/panels/` में जाएगा।
  - Mobile: नीचे की tool पट्टी + bottom sheet (✕ / ✓)।
  - Desktop: बायीं dock (जोड़ने वाली चीज़ें), दायाँ Inspector (चुनी clip के options), ऊपर menu, right-click menu और keyboard shortcut।
- **नतीजा:** नया option जोड़ने पर वह अपने-आप mobile और desktop दोनों में आएगा।
- **जाँचना बाक़ी:** desktop का preview और export engine इन सारे effects को दिखाता/बनाता है या नहीं, यह अभी नहीं जाँचा। Phase 1 का पहला काम यही होगा।

| काम | Mobile (design) | Desktop (design) |
|---|---|---|
| कुछ न चुना हो | Text, Sound, Overlay, Sticker, Captions, Voiceover, BG, Ratio | dock: Media, Audio, Voiceover, Text, Stickers, Effects, Transitions, Presets; Inspector: project + background |
| Clip चुनी हो | tool पट्टी (Split, Delete, Filters … Titles) | Inspector tabs (Basic, Adjust, Speed, Animation, Mask) + right-click |
| Project काम | ऊपर Export और ⋮ | File / Edit / View / Tools / Window / Help menu |

## 2. Option की तुलना (आज का app)

✅ है · 🟡 आधा · ❌ नहीं

| Option | Mobile app | Desktop app | Design में क्या ज़्यादा माँगा है |
|---|---|---|---|
| Split, Delete, Duplicate, Undo, Redo | ✅ | ✅ | copy/paste, ripple delete, freeze frame (desktop) |
| Media import, overlay जोड़ना | ✅ | ✅ | — |
| Overlay track timeline पर | ✅ | ❌ (सिर्फ़ Elements tab में सूची) | lock, eye, mute हर track पर |
| Audio / voiceover track timeline पर | ✅ | 🟡 (सिर्फ़ पुरानी music पट्टी) | — |
| Beat dots + beat snap | ✅ | ❌ | marker, auto cut to beat, BPM, sensitivity |
| Text / Titles | 🟡 | 🟡 | 40+ fonts, style, stroke, shadow, bubble, template, In/Out/Loop animation (app में अभी 3 रंग, 4 animation, size) |
| Sound | 🟡 (अपनी audio file) | 🟡 | Music/SFX library, video से निकालना, record tab |
| Stickers / GIF / अपनी file | ✅ | ✅ | opacity, rotate, blend inspector; emoji खोज |
| Captions (auto, translation, style, edit) | ✅ | ✅ | manual, SRT/VTT import-export, animation, bilingual, skip silences |
| Voiceover + teleprompter | ✅ | 🟡 (record है, teleprompter नहीं दिखा) | enhance, speed, fade, ducking, input mic |
| Background (BG / Canvas) | ✅ | ❌ | gradient, pattern (जहाँ अभी नहीं) |
| Aspect ratio | ✅ (16:9, 9:16, 1:1, 4:5, 5:4) | ❌ | Original, 4:3, 21:9, Fit/Fill |
| Filters | ✅ (7) | ✅ (chips) | category, intensity |
| Effects | ✅ (कुछ "जल्द") | 🟡 (सिर्फ़ motion) | Video/Body effect tabs |
| Adjust (रंग) | ✅ (13 slider) | ❌ | curves, color wheels (desktop) |
| Opacity, Remove background, Chroma | ✅ | ❌ | spill suppression, sensitivity |
| Transitions | ✅ | 🟡 (chips + समय) | tabs, apply all, easing |
| Volume, Fade, Cleanup, Voice effects, Extract audio | ✅ | 🟡 (सिर्फ़ volume) | 0–200%, EQ, pitch, AAC/MP3/WAV |
| Speed + curve | ✅ (curve 0.1–5x) | 🟡 (सिर्फ़ 0.25–4x slider) | 100x तक, keep pitch, optical flow |
| Reverse, Rotate, Replace, Rearrange | ✅ | ❌ | angle dial, auto-level |
| Animation, Crop, Mask | ✅ | ❌ | crop में 4:3, zoom, fill frame |
| Keyframe + curve | ✅ | ❌ | Position/Scale/Opacity/Volume tabs |
| Export settings | ✅ (480p–8K, 24/25/30/50/60) | ❌ (सीधे export) | MOV/GIF, codec, quality, upload |
| Split screen | ❌ | ❌ (tab पर "जल्द") | design में भी नहीं दिखा |

Desktop toolbar के Crop, Speed, Color, Screen, Sliders बटन आज बंद पड़े हैं (सिर्फ़ icon)।

## 3. App में है पर design में नहीं — हटेगा नहीं, नए UI में रखा जाएगा

| Feature | नए UI में जगह |
|---|---|
| Ratio 5:4 | Ratio sheet में एक और card |
| Export 8K, 25 और 50 fps | Export dialog |
| Mask के extra shapes (rounded, diamond, triangle, hexagon, cross, flower) | Mask grid |
| Voice effects alien, high, ghost, monster, phone, cave | Voice effects grid |
| Adjust के extra slider (white/black point, tint, skin tone, blue tone) | Adjust panel |
| Caption का word-by-word / line-by-line, आवाज़ का स्रोत चुनना | Captions sheet |
| Voiceover को playhead पर लाना, delay | Voiceover panel |
| Auto save, New project | ⋮ menu / File menu |
| Debug REC log | ⋮ menu / Help menu (सिर्फ़ debug build) |
| App share, Settings, Login, Storage | Home और ⋮ / Help menu |
| Scene editor, Make reel, Text to reel, Autocut, Best Clips | Home + Tools menu |
| Hinglish भाषा | language की पसंद में तीसरा option |

## 4. Mobile और desktop design का आपसी फ़र्क़

दोनों को बराबर करने के लिए, जो एक में है वह दूसरे में जोड़ना होगा:

- **सिर्फ़ desktop design में:** copy/paste, ripple delete, freeze frame, compound clip, stabilization, face retouch, motion blur, curves/color wheels, EQ, de-hum, de-reverb, audio mixer, LUT preset save, I/O range, snapshot, safe zone, preview quality, proxy, Autocut और Best Clips menu, project hub, settings।
- **सिर्फ़ mobile design में (desktop images में नहीं दिखा):** Rearrange, Remove background / Chroma key, Bilingual captions, Text bubble, rotate angle dial।
- **आवाज़ के effects अलग-अलग:** desktop में 6, mobile में अलग सूची। एक ही सूची रखनी होगी।

**सुझाव:** रोज़ के सारे options दोनों में एक जैसे हों। ये भारी pro काम सिर्फ़ desktop पर रहें (फ़ोन पर RAM और जगह की वजह से): video scopes, motion tracking, multi-cam, nested sequence, proxy, batch export, XML export।

## 5. Docs/designs की कमियाँ

1. Desktop की V30 PDF सिर्फ़ version log है। बटन दबाने पर क्या होगा, यह कहीं लिखा नहीं; सिर्फ़ images हैं।
2. Sound menu की mobile spec PDF नहीं है (सिर्फ़ images)।
3. Adjust (Tool #5) की कोई mobile wireframe या spec नहीं मिली। V16 में #18 भी नहीं है।
4. Mobile में sheet की दो शैलियाँ हैं: menu वाली (✕ ✓ + नीचे पट्टी) और V16 वाली (✕ नाम, Apply to All, Done)।
5. "एक ही tab पट्टी" वाला नियम Text (7 ऊपरी tabs) और Sound के ऊपरी tabs से टकराता है।
6. एक ही बटन के दो नाम: कहीं **BG**, कहीं **Canvas**।
7. Timeline की पंक्तियाँ अलग हैं: empty screen spec में 3 (Overlay, Audio, Video), बाक़ी images में 5 (Text, Overlay, Music, Voice, Video)।
8. Mockups में "FFmpeg", "Whisper Pro", "AI model" लिखा है। App में ये शब्द नहीं दिखाने हैं।
9. Music/SFX library के गाने कहाँ से आएँगे और उनका licence क्या होगा, तय नहीं है।
10. YouTube / TikTok / Instagram upload के लिए उन platforms पर developer app और मंज़ूरी चाहिए। यह design में नहीं लिखा।
11. Font download कहाँ से होगा और किन fonts का licence है, तय नहीं।
12. Mobile design में project सूची, settings, login और download/tools वाली screens नहीं हैं।
13. दोनों में ये नहीं दिखा: लंबे काम का progress/cancel (mobile), permission मना होने पर क्या हो, offline होने पर क्या हो।

## 6. क्रम (Phase)

1. **बराबरी:** साझा tool सूची और panels; desktop में 3-column layout, और mobile app के आज के सारे tools; desktop timeline पर overlay, audio, voiceover, beat dots।
2. **नया रूप:** दोनों पर Dark Pro theme (#0F0F12, #1C1C22, #FFD60A, #00E5FF), mobile का नया editor, empty screen, एक sheet शैली; desktop menu, shortcuts, export dialog।
3. **Design के नए features:** Text/fonts, captions (SRT/VTT, bilingual), voiceover (enhance, speed, fade, ducking), sound library, ratio और crop के नए option।
4. **Desktop pro:** section 4 के भारी काम, एक-एक करके।

## 7. आपके फ़ैसले

1. Sheet की शैली: मेरा सुझाव — V16 का header (✕, नाम, Apply to All, Done) और नीचे एक ही पट्टी।
2. भारी pro tools सिर्फ़ desktop पर रहें? (मेरा सुझाव: हाँ)
3. BG या Canvas? (मेरा सुझाव: "Background", छोटी जगह पर "BG")

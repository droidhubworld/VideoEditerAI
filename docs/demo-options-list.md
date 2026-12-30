# 29 demo video के options: पूरी सूची (26 दिसंबर 2026)

**क्या है:** हर video शुरू से अंत तक, हर आधे सेकंड का frame पढ़कर। किस सेकंड पर क्या दिखा, इसका कच्चा रूप [demo-options-raw.txt](demo-options-raw.txt) में है (template बनाते समय काम आएगा; पढ़ने वाला औज़ार कहीं-कहीं अक्षर ग़लत पढ़ता है)।
**App के लिए:** option, उसका style, effect और animation। नाम जहाँ किसी brand के हों वहाँ हमारा अपना नाम; रूप हमारे अपने code से बनेगा, किसी app की फ़ाइल नहीं।
**हाल:** ✅ app में है · 🟠 अधूरा · ☐ नहीं है। "देखा" = video नंबर @ सेकंड।

## 1. Keyframe और Graphs

| # | Option | रूप | देखा | App में |
|---|---|---|---|---|
| 1.1 | Linear, Ease In/Out/Ease, Quad In/Out, Cubic In/Out | चाल की रेखा का चित्र और नाम | 5@38, 6@32, 28@62 | ✅ |
| 1.2 | Quad Ease, Cubic Ease, **Circular** | बीच में तेज़ | 11@32, 28@63 | ✅ जोड़ा (26 दिसंबर) |
| 1.3 | **Rebound In / Out** | पहले उल्टी ओर जाकर, या आगे निकलकर लौटना | 5@40, 11@32, 23@71 | ✅ जोड़ा (26 दिसंबर) |
| 1.4 | **Flow 1, 2, 3, 4** | लहर जैसी: तेज़, धीमी, फिर तेज़ | 5@40, 11@32, 19@60, 23@71 | ✅ जोड़ा (26 दिसंबर) |
| 1.5 | Timeline पर दो ◆ के बीच graph का निशान; दबाओ तो Graphs | छोटा चित्र और नाम | 5@40, 6@32 | ✅ (B103) |

## 2. Mask

| # | Option | रूप | देखा | App में |
|---|---|---|---|---|
| 2.1 | Horizontal, Mirror (Filmstrip), Circle, Rectangle, Heart, Stars, Invert | पट्टी में चित्र | 3@45, 9@31, 29@53 | ✅ |
| 2.2 | चुने shape पर Adjust: Position, Size, Rotate, Feather, Round corners | tab, ruler, Reset | 9@43, 20@37, 23@31 | 🟠 सब मान हैं, Position के अंक और tab नहीं |
| 2.3 | **Mask पर ◆ keyframe** | mask का धीरे खुलना | 3@48–55, 9@43, 12@27 | 🟡 बना (26 दिसंबर); phone पर export जाँचना बाक़ी |

## 3. Layer और timeline

| # | Option | देखा | App में |
|---|---|---|---|
| 3.1 | **Overlay ⇄ Main track** एक दबाव में | 1@26, 7@5, 9@20, 13@17, 14@37, 18@61, 20@31, 28@30, 29@21 | 🟡 बना (26 दिसंबर) |
| 3.2 | **Arrange layers:** सारी layer क़तार में, To front / To back | 1@49, 12@49, 26@27, 29@65 | 🟡 बना (26 दिसंबर) |
| 3.3 | Overlay का video के अंत से आगे जाना | 7, 14@30, 17@92 | 🟡 बना (28 दिसंबर): पीछे काला हिस्सा अपने आप; phone पर जाँच बाक़ी |
| 3.4 | **Collage:** कई clip चुनकर grid, अनुपात (9:16, 1:1, 16:9, 4:3, 3:4) | 15@11–20 | 🟡 बना (28 दिसंबर): 2 से 9 चीज़ें, 31 खाँचे, 6 आकार; phone पर जाँच बाक़ी |
| 3.5 | Text अपनी पट्टी पर, आज़ाद समय | 8, 15, 17@81–99, 19 | 🟡 बना (28 दिसंबर): अपनी पट्टी, समय, ✂; phone पर जाँच बाक़ी |
| 3.6 | Freeze, Reverse, Duplicate, Replace, Crop, Split | कई | ✅ |

## 4. Speed

| # | Option | देखा | App में |
|---|---|---|---|
| 4.1 | Curve: Custom, Montage, Hero, Bullet, Jump Cut, Flash In/Out | 4@22, 21@17 | ✅ |
| 4.2 | Custom graph 0.1x–10x, बिंदु जोड़ना / हटाना, Reset, लंबाई "4.5s → 0.9s" | 4@24, 21@19 | ✅ 28 दिसंबर को code में देखा: 0.1x से 10x, 12 बिंदु तक |
| 4.3 | Smooth slow-mo: Faster process / Better quality | 4@41, 21@23 | ✅ 28 दिसंबर: Off / Faster / Better quality |
| 4.4 | **Velocity effects** (तैयार speed + zoom + चमक) | 3@41, 4@53, 21@25 (tab दिखा, खोला नहीं) | 🟡 28 दिसंबर: Speed में Velocity, 8 रूप; phone पर जाँच बाक़ी |

## 5. Effects (Video effects)

**रूप:** ऊपर खोज; Trending, Classic, New, Hits जैसी श्रेणियाँ; चुने effect पर "Adjust" (Intensity, Speed, Rotate, Texture, जगह)। Effect की **अपनी बैंगनी पट्टी**: समय, लंबाई, एक साथ कई, और **Object** = किस पर लगे (All videos, Main video, कोई overlay)।

| # | समूह | Effects | देखा | App में |
|---|---|---|---|---|
| 5.0 | ढाँचा | अपनी पट्टी, Object, खोज, श्रेणी, Adjust | 14@54, 19@39, 25@23, 29@28–36 | 🟡 पट्टी, Main / All, श्रेणी और खोज बनी; किसी एक overlay पर लगाना बाक़ी |
| 5.1 | पुरानी film | Old Footage, Old Film, Vintage Film 2, Fuzzy Memory, Retro Flicker, Jumpy Film, Silent | 1@34, 8@12, 14@51 | ✅ बने (27 और 28 दिसंबर) |
| 5.2 | Noise | Noise 1/2, Vintage, Retro, Black, VHS, Video Noise, Noise Leak, Noir Noise, BW Noise Pulse | 1@34–39 | ✅ Noir, BW pulse, VHS, Video, Retro, Leak, Black noise बने (27 दिसंबर) |
| 5.3 | Black & white | BW Settings, B&W Comic 2, Grain, VHS, Electric, Brush, Flash, Sketch, Error, Film, Retro Cinema, Trippy Shadow | 19@31 | ✅ Classic, Comic, Sketch, Electric, Flash, VHS, Error, Brush, Trippy shadow, Retro cinema बने (27 दिसंबर) |
| 5.4 | Blur | Blur, Chrome Blur, Halo Blur, Radial Blur 2, Motion Blur, Galaxy Blur, Dynamic Blur, Smoky Focus | 17@49, 8@24 | ✅ Chrome, Halo, Radial, Motion, Galaxy, Dynamic, Smoky focus बने (27 दिसंबर) |
| 5.5 | Flash | Black Flash 2, White Flash 1/2, Flash Beats, Darken Flash, Plank, Hyperfocus, BW Flash, Flash Segments, Flashing Shards, Flashy Motion | 5@56, 29@32 | ✅ 28 दिसंबर: Flashing shards, Flash segments, Hyperfocus, Plank, Flashy motion, Figure glare भी बने |
| 5.6 | हिलना / beat | Shake, Jitter Beat, Earthquake Echo, Ripple(s), Wiggle Flicker, Slightly Shaky, Gentle Sway, Distort | 5@56, 8@18, 25@24, 29@27 | ✅ 28 दिसंबर: Distort भी बना |
| 5.7 | रोशनी | Leak 1/2, God Rays, Delicate Rays, Passing Light, Light Swipe, Light Pulse, Backlight, Sunflare, Reflected Light, Dreamy Light, Light Bokeh, Sunset 2, Glow 2, Edge Glow | 8@12–24, 19@28, 25@24–31 | ✅ 28 दिसंबर: Reflected light, Sunset भी बने |
| 5.8 | धुंध | Hazy Noir, Dreamy Clouds, Complete Whiteout | 29@27 | ✅ Hazy noir, Dreamy clouds, Whiteout बने (27 दिसंबर) |
| 5.9 | कटाव / zoom | Slash Reveal, Slanted Slice, Scene Cut, Diamond Zoom, Light-up Zoom, Ghost Blast | 8@18, 19@38 | ✅ 28 दिसंबर: छहों बने |
| 5.10 | रंग | Chromatic, Heat Imprint, Astral, Technicolor | 8@24, 19@38, 25@24 | ✅ 28 दिसंबर: Heat imprint, Astral, Technicolor भी बने |
| 5.11 | सजावट | Butterflies, Love Paint, Light Hearts, Twinkle 2, Stellar, Kirakira, Dotted Snow, Cut & Paste Stickers, Explosion | 8@24, 14@51, 25@30 | ✅ 28 दिसंबर: नौ बने |
| 5.12 | Player के फ़्रेम | Player 1/2/3, Video Player, Music Player, CD Playback | 14@51–57 | 🟡 28 दिसंबर: Video player, Music player, CD playback बने; Player 2 / 3 और Parts Assembled, Players Enter बाक़ी |
| 5.13 | 3D | दीवार जैसा झुकाव, नीचे पानी की परछाईं | 14@10 | ✅ 28 दिसंबर: 3D wall, Water reflection |

## 6. Animation (In / Out / Combo)

**रूप:** खोज, और श्रेणियाँ Trending, Basic, Light, Glitch, Mask, 3D, Vibration; नीचे समय का slider।

| # | समूह | Animations | देखा | App में |
|---|---|---|---|---|
| 6.1 | खोज और श्रेणी | | 11@35, 23@89, 29@39 | 🟡 28 दिसंबर: खोज और 8 समूह; phone पर जाँच बाक़ी |
| 6.2 | Basic | Fade In/Out, Zoom 1, Zoom In/Out, Slide, Swing (4 कोने), Rock Horizontally / Vertically, Drop down, Side Slide, Paddling, Jelly | 23@89, 29@39 | ✅ मिलते-जुलते 56 |
| 6.3 | **Unfold परिवार** | Unfold, Unfold In, Unfold & Fill, Bouncy, Hankie, Paper, Corner, Prism, Floppy, Cube Open, Heart Petals | 11@37, 19@65, 23@38 | ✅ 27 दिसंबर: 8 बनीं (main video पर); Heart Petals, Bouncy बाक़ी |
| 6.4 | **Mask से खुलना** | Cross Open, Eye Opens, Beam Open, Smooth Open, Triple Wipe, Message Scrub | 21@42, 29@40 | ✅ 27 दिसंबर: Cross, Eye, Beam, Soft circle, Triple wipe, Scrub, Diamond, Door open |
| 6.4a | **पट्टियों में खुलना** | Step by Step, Typewriter, Wave In, Slide Down, समय का slider | 31@0–15 | ✅ 27 दिसंबर: 8 चाल और Duration ruler |
| 6.5 | **Light / Glitch** | Flash Shake, Electric Sweep, Blurry Flicker, Retro Fade-in, Radiant Flash, Sunset Flare, Lens Focus, Fragment | 11@35, 29@39–69 | ✅ 27 दिसंबर: 8 बनीं (main video पर) |
| 6.6 | **धुआँ** | Smoke, Inky Smoke, Ink Drop-In, Mist Spread-In, Through Clouds | 23@90, 29@40 | ✅ 27 दिसंबर: 5 बनीं |

## 7. Transitions

| # | Transitions | देखा | App में |
|---|---|---|---|
| 7.1 | खोज, Apply to all, समय 0.1 से | 27@18–24 | 🟡 28 दिसंबर: खोज भी बनी; phone पर जाँच बाक़ी |
| 7.2 | **Slice परिवार:** Slice Zoom, Triplet, Photo, Slice Flash, Flash Slice, Beam, Slanted Split, Shot, Slice by Slice, Three Slices, Split Flow | 27@22 | ✅ 28 दिसंबर: Shot भी बना |
| 7.3 | **Flash / shake:** Heatwave Flash, Shake & Flash, White Strobe, Slight Jitter, Vibration Amped, Snap Back, Blurry Shock, Quick Dazzle, Dazzle Blur, Blur Focus, Pull Down, Clap & Pull, Glass-cutting, Twist & Flash, Pinwheel Wipe | 27@18 | ✅ 28 दिसंबर: बाक़ी 5 भी बने |

## 8. रंग

| # | Option | देखा | App में |
|---|---|---|---|
| 8.1 | Adjust: Brightness, Contrast, Saturation, Sharpen, Highlights, Shadows, White | 20@72, 23@82 | ✅ |
| 8.2 | **Brilliance, Clarity, HSL, Graphs** (एक ही Adjust पट्टी में) | 20@73–77 | ✅ 28 दिसंबर: Brilliance, Clarity, HSL (8 रंग); Curves अलग है. सिर्फ़ main clip पर |
| 8.3 | **और filters:** लाल (Red, Dark Crimson, Cyan Red, Red Lips), Film, Retro Print, Lavender, Soft Olive, Golden, Backlight, Vivid, Sunset | 16@26, 25@13 | ✅ 28 दिसंबर: 16 नए (कुल 23) |
| 8.4 | Filter / Adjust की पट्टी पूरे project पर, Apply to all | 6, 15, 21@64 | ✅ (B75) |

## 9. कटा हुआ व्यक्ति (Remove BG)

| # | Option | देखा | App में |
|---|---|---|---|
| 9.1 | Auto removal, Chroma key | कई | ✅ |
| 9.2 | **Stroke:** Straight, Solid, Offset, Dotted; रंग, Size, Opacity | 26@17 | ✅ 27 दिसंबर: चारों रूप, रंग और #hex, Size, Opacity; Cutout और Custom दोनों पर |
| 9.3 | **Custom:** Brush, Quick brush, Erase, Brush size, Restore | 28@22–45 | ✅ 27 दिसंबर: Quick brush, Brush, Object, Quick erase, Erase, Size, zoom |

## 10. बाक़ी

| # | Option | देखा | App में |
|---|---|---|---|
| 10.1 | Beats: Auto-generate, Light ↔ Intense, **+ Add beat / − Delete beat** | 4@16, 6@12, 16@15, 24@25, 29@12 | 🟡 बना (28 दिसंबर); phone पर जाँच बाक़ी |
| 10.2 | **Motion blur:** Blur, Blend, Direction (Both…), Times (1, 2, 4, 6) | 21@47 | 🟡 बना (28 दिसंबर): main video पर, preview और export दोनों में; phone पर जाँच बाक़ी। Photo और overlay पर नहीं; desktop export में Direction नहीं |
| 10.3 | Blend: Normal, Filter (Screen), Darken, Overlay, Lighten, Slide | 18@98, 26@24 | ✅ |
| 10.4 | Text: Templates, Fonts, Styles, Effects, Animations | 17@81 | ✅ |
| 10.5 | **Draw** (हाथ से बनाना) | 17@91, 32 (पूरा) | 🟡 बना (28 दिसंबर); extra: Shapes, Rainbow, Video inside, Edit drawing, Draw loop |
| 10.6 | Sound FX में खोज (glitch, click, whoosh) | 27@33 | ✅ 28 दिसंबर: Sound में खोज ऊपर ही, sound effects पर भी चलती है |
| 10.7 | Canvas का रंग, blur, तस्वीर, Apply to all | 15@33 | ✅ |

**इस सूची में नहीं:** AI image / video / avatar / remove / expand, Relight, Eye contact, Lip sync, Mimic motion। ये बाहरी सेवा और ख़र्च के काम हैं; user से अलग से पूछना है।

## जोड़ने का क्रम

हर काम तभी पूरा जब preview, Android export और desktop export तीनों में चले।

1. ~~**Graphs** (1.2, 1.3, 1.4)~~ बना
2. ~~**Mask पर keyframe** (2.3)~~ बना; Position के अंक (2.2) बाक़ी, अभी उँगली से खिसकता है
3. ~~**Overlay ⇄ Main** (3.1) और **Arrange layers** (3.2)~~ बना
4. ~~**Effects की अपनी पट्टी** और Object (5.0)~~ बना; उसी पर Filter / Adjust (8.4) बाक़ी
5. नए effects (~~Flash और beat~~ बने): Noise / पुरानी film, B&W, Blur, रोशनी, हिलना, कटाव (5.1–5.10)
6. Animation: Unfold, Mask, Light / Glitch, धुआँ (6.3–6.6), खोज और श्रेणी (6.1)
7. Transitions: Slice, Flash / shake, खोज (7)
8. Stroke और Brush (9.2, 9.3)
9. Filters, HSL, Clarity, Brilliance (8.2, 8.3)
10. ~~Beats हाथ से, Motion blur के option, Collage (10.1, 10.2, 3.4)~~ बने
11. **Draw tool** (10.5, D1–D9): user ने 28 दिसंबर को माँगा
12. ~~Text की पट्टी, अंत से आगे overlay (3.5, 3.3)~~ बने
13. सजावट, Player, 3D, Velocity (5.11–5.13, 4.4)


## 27 दिसंबर को जुड़े दो video

| # | Video | क्या है | App में |
|---|---|---|---|
| 30 | steven_edit192 (train) | Remove BG → Custom removal: Quick brush, Brush, Quick erase, Erase, Size, Reset; Mirror mask पर keyframe; Sound FX | ✅ Custom remover बना। Mask keyframe पहले से। Stroke ✅ |
| 31 | ufieditz (step by step) | तस्वीर का पट्टियों में खुलना | ✅ animation और Home का template |

Background में रंग, blur या तस्वीर हो तो खुलने वाली (Mask, Wipe, धुआँ, पट्टी) animations के पीछे अब दोनों export में वही दिखता है (28 दिसंबर)। Unfold / Light वाली में भी ✅ (28 दिसंबर)।

## Draw tool (user ने 28 दिसंबर को जोड़ने को कहा)

Video 32: `WhatsApp Video 2026-12-28 at 10.29.37.mp4` (73 second)। इसमें video के ऊपर उँगली से "TRAVEL" लिखा जाता है, वह लिखाई बनती हुई चलती है, फिर उसी लिखाई के अंदर से असली video खुलता है।

| # | Option | क्या करना है | हाल |
|---|---|---|---|
| D1 | Draw का बटन | मुख्य पट्टी में; बनी drawing timeline पर अपनी पट्टी, अपना समय | 🟡 बना (28 दिसंबर); phone पर जाँच बाक़ी |
| D2 | Basic brush | बिंदी, कलम, पतली, marker, चमक, brush | 🟡 बना (28 दिसंबर); phone पर जाँच बाक़ी |
| D3 | Pattern brush | तारे, दिल जैसे दोहराते चित्र | 🟡 बना (28 दिसंबर); phone पर जाँच बाक़ी |
| D4 | रंग, Size, Opacity | रंग की पट्टी, color wheel, preview से रंग उठाना, ruler | 🟡 बना (28 दिसंबर); phone पर जाँच बाक़ी |
| D5 | कलम और रबर | उँगली की जगह बड़ी दिखाने वाला चौकोर, Undo / Redo | 🟡 बना (28 दिसंबर); phone पर जाँच बाक़ी |
| D6 | चुनी drawing | खिसकाना, छोटा-बड़ा, घुमाना; Split, Duplicate, Mirror, Delete, keyframe | 🟡 बना (28 दिसंबर); phone पर जाँच बाक़ी |
| D7 | **लिखती हुई animation** | Order In (जिस क्रम में बनाया), Reverse Order In, Blur Wipe, Wipe; Out और Loop; समय का ruler | 🟡 बना (28 दिसंबर); phone पर जाँच बाक़ी |
| D8 | **लिखाई के अंदर video** | Video में: सफ़ेद drawing को काले पर export करके Darken से मिलाते हैं। हमारे app में एक ही बटन से, बिना दोबारा export के | 🟡 बना (28 दिसंबर); phone पर जाँच बाक़ी |
| D9 | Template | हाथ से लिखे नाम से video खुलना | 🟡 बना (28 दिसंबर): Trending edits → Write your name |

### Popup इसी video की तरह खुले (user, 28 दिसंबर)

| # | क्या | Video में | हमारे app में अभी | हाल |
|---|---|---|---|---|
| D10 | Preview की जगह | Popup खुलने पर preview और play की पट्टी ज़रा भी नहीं हिलतीं | Preview छोटा हो जाता है | 🟡 बना (28 दिसंबर); phone पर जाँच बाक़ी |
| D11 | Popup कहाँ | Timeline के निचले हिस्से और tools की पट्टी के ऊपर चढ़ता है; समय की पट्टी, playhead और चुनी track दिखती रहती है | Timeline की ऊँचाई घटती है | 🟡 बना (28 दिसंबर); phone पर जाँच बाक़ी |
| D12 | नाम और ✓ | सबसे नीचे की एक पतली लाइन में: बीच में नाम, दाएँ ✓ | सबसे ऊपर: ✕, नाम, ✓ Done | 🟡 बना (28 दिसंबर); phone पर जाँच बाक़ी |
| D13 | Popup की ऊँचाई | जितना सामान उतनी: Splice और Graphs बहुत छोटे, Draw सबसे ऊँचा | कुछ तय ऊँचाइयाँ | 🟡 बना (28 दिसंबर); phone पर जाँच बाक़ी |
| D14 | Animation popup | In / Out / Loop, चलती हुई छोटी तस्वीरें, एक ruler; In और Out साथ लग सकते हैं | In / Out / Combo है, Loop नहीं | 🟡 बना (28 दिसंबर); phone पर जाँच बाक़ी |

एक ही जगह (`ToolSheet`, `PhoneLayout`) बदलने से सारे popup बदलेंगे।

Video के आख़िर वाले हिस्से (Darken blend, Opacity का keyframe, Graph में Cubic In) app में पहले से हैं। Preview, Android export और desktop export तीनों में एक जैसा बने।

## 28 दिसंबर की दोबारा जाँच: बचा हुआ सब कुछ

User ने पूछा कि video में क्या है जो app में नहीं। Code और video के frame दोबारा मिलाए। **नीचे के नाम पहले सूची में छूट गए थे:**

| # | क्या | नाम | देखा | हाल |
|---|---|---|---|---|
| N1 | Out animations | Zoom Flip, Darkness Fall, Dark Fuzz-Out, Flash Out, System Eye-Out, Dazzle Flash, Fold, Lights Dim, Turbulence, Ominous Denial, Pale Out | 29@68–70 | ✅ 28 दिसंबर: सब बने |
| N2 | Mask animations | Jammed Shutter, Quaking Flash, Dimension, Sliding Shaft | 21@42 | ✅ 28 दिसंबर: सब बने |
| N3 | धुएँ वाली animations | Curse Lifted, Smoke Develop, Smoke Diffuse | 23@90 | ✅ 28 दिसंबर: सब बने |
| N4 | बाक़ी animations | Heart Petals, Bouncy Unfold, Sakura Memory | 11@35–37, 19@65 | ✅ 28 दिसंबर: सब बने |
| N5 | Effects | Chalky Sketch, Seamless Page-flip, Background Fit | 29@27–32 | ✅ Chalky sketch, Page flip (28 दिसंबर), Background Fit (30 दिसंबर, नाम के हिसाब से) |
| N6 | Body effects | Electric Eyes, Streamer Stroke, Big Head | 14@51 | ☐ |
| N7 | Player effects | Parts Assembled, Players Enter (5.12 के साथ) | 14@51 | ☐ |
| N8 | Filters | Blue Sky, Golden Night, Moody Fall, Night Light, Light Boost, Burnt Coffee, Neon Fire, Glam Highlight, Renoir | 25@13–15 | ✅ 28 दिसंबर: सब बने |

**बने हुए option की सीमाएँ:** Unfold / Light animations, HSL, Clarity, Brilliance और Motion blur सिर्फ़ main video पर हैं, overlay पर नहीं। Desktop export में Motion blur की Direction नहीं।

## Templates: हर video का एक (क्रम, 28 दिसंबर)

बने हुए: **Step by step** (31) और **Collage** (15)। Video के नंबर `DEMO VIDEO` folder के क्रम से हैं। Video 09 (dewdash) AI image से बनता है, इसलिए वह बाहरी सेवा वाले फ़ैसले के बाद।

| # | Template | क्या दिखता है | किस video से | पहले क्या चाहिए | हाल |
|---|---|---|---|---|---|
| T1 | Shards | तिरछे टुकड़ों में अगली तस्वीर | 02 (editor_tutun) | कोई नहीं | 🟡 बना (28 दिसंबर); phone पर जाँच बाक़ी |
| T2 | Diagonal split | सफ़ेद तिरछी लकीर के साथ बँटी तस्वीरें | 12 (rasooliarts) | कोई नहीं | 🟡 बना (28 दिसंबर); phone पर जाँच बाक़ी |
| T3 | Cinematic bars | बीच की पट्टी से खुलती तस्वीर, बीच में शीर्षक | 18 (editb_yadii) | कोई नहीं | 🟡 बना (28 दिसंबर); phone पर जाँच बाक़ी |
| T4 | Photo strips | पाँच खड़ी पट्टियाँ, सफ़ेद चमक के साथ | 21 (mujju.studio) | कोई नहीं | 🟡 बना (28 दिसंबर); phone पर जाँच बाक़ी |
| T5 | Sky bands | ऊपर से नीचे तीन आड़ी पट्टियाँ, फिर अगला दृश्य | 24 (mujju.studio) | कोई नहीं | 🟡 बना (28 दिसंबर); phone पर जाँच बाक़ी |
| T6 | Blocks | चौकोर टुकड़ों में बदलती तस्वीर | 32 (virexon) | कोई नहीं | 🟡 बना (28 दिसंबर); phone पर जाँच बाक़ी |
| T7 | Bride beat | पट्टी, फटा काग़ज़ और चमक, beat पर | 10 (tasveeriyat) | कोई नहीं | 🟡 बना (28 दिसंबर); phone पर जाँच बाक़ी |
| T8 | Double exposure | दो तस्वीरें Screen से मिली हुई | 23 (mujju.studio) | कोई नहीं | 🟡 बना (28 दिसंबर); phone पर जाँच बाक़ी |
| T9 | Beat flash | हर beat पर flash और रंग | 05, 06 (amilvisuals) | कोई नहीं | 🟡 बना (28 दिसंबर); phone पर जाँच बाक़ी |
| T10 | Velocity | तेज़-धीमी speed, bike / गाड़ी | 04 (mxtuts126), 22 (mujju.studio) | कोई नहीं | 🟡 बना (28 दिसंबर); phone पर जाँच बाक़ी |
| T11 | Golden glow | सुनहरी रोशनी और कोमल बदलाव | 26, 28 (mujju.studio) | कोई नहीं | 🟡 बना (28 दिसंबर); phone पर जाँच बाक़ी |
| T12 | Black bars | काली पट्टियाँ हटकर तस्वीर खुलना | 07 (withbunny0) | कोई नहीं | 🟡 बना (28 दिसंबर); phone पर जाँच बाक़ी |
| T13 | Handwritten name | लिखे हुए नाम के अंदर से video | 17 (Draw वाला) | कोई नहीं | 🟡 बना (28 दिसंबर); phone पर जाँच बाक़ी |
| T14 | Person over photo | कटा हुआ इंसान आगे, पीछे B&W तस्वीर और लिखाई | 01 (editb_yadii) | background हटाना | 🟡 बना (28 दिसंबर); phone पर जाँच बाक़ी |
| T15 | Hero title | नाम के आगे कटा हुआ इंसान, लकीर से खुलना | 03 (editb_yadii) | background हटाना | 🟡 बना (28 दिसंबर); phone पर जाँच बाक़ी |
| T16 | Song lyrics | कोने में कटा हुआ इंसान, पीछे बदलती तस्वीरें और बोल | 08 (editb_yadii) | background हटाना | 🟡 बना (28 दिसंबर); phone पर जाँच बाक़ी |
| T17 | Cutout pop | कटा हुआ इंसान पहले, फिर पूरी तस्वीर | 11 (editbyraj), 25 (mujju.studio) | background हटाना | 🟡 बना (28 दिसंबर); phone पर जाँच बाक़ी |
| T18 | Double me | वही इंसान दो बार, छोटा और बड़ा | 13 (rajxedits), 20 (mujju.studio) | background हटाना | 🟡 बना (28 दिसंबर); phone पर जाँच बाक़ी |
| T19 | Photo wall | 3D दीवार, पानी में परछाईं, आगे इंसान | 14 (withbunny0) | background हटाना | 🟡 बना (28 दिसंबर); phone पर जाँच बाक़ी |
| T20 | Red ribbon | लाल पट्टी पर छोटी तस्वीरें, आगे इंसान | 16 (mxtuts126) | background हटाना | 🟡 बना (28 दिसंबर); phone पर जाँच बाक़ी |
| T21 | Text behind | लिखाई इंसान के पीछे | 27 (mujju.studio) | background हटाना | 🟡 बना (28 दिसंबर); phone पर जाँच बाक़ी |
| T22 | Cut-out transition | चीज़ पहले आए, फिर उसका दृश्य | 29 (mxtuts126) | background हटाना | 🟡 बना (28 दिसंबर); phone पर जाँच बाक़ी |
| T23 | Object only | चलती चीज़ (जैसे train) काले पर, फिर असली दृश्य | 30 (steven_edit192) | background हटाना | 🟡 बना (28 दिसंबर); phone पर जाँच बाक़ी |
| T24 | Building drop | इमारत के हिस्से गिरकर जुड़ना | 19 (editb_yadii) | कोई नहीं (तस्वीर के हिस्से) | 🟡 बना (28 दिसंबर); phone पर जाँच बाक़ी |

Home (phone) → 🔥 Trending edits में मिलते हैं; code: `model/Looks.kt`।

**पुराने transitions ✅ (28 दिसंबर):** 88 में से 27 desktop export में अलग दिखते थे; अब सब preview और phone export जैसे हैं (`scripts/join_compare.py`)।

पहले वे जिनमें background हटाना नहीं पड़ता (T1–T13, T24), फिर बाक़ी। सबका एक ही ढाँचा: user तस्वीरें या video चुने, project इस रूप में तैयार खुले, हर चीज़ बाद में बदली जा सके।

## Collage के grid templates और "Project की media" (user, 28 दिसंबर)

| # | क्या | हाल |
|---|---|---|
| G1 | Collage खुलते ही 20–30 grid templates; चुनते ही preview में वही ख़ाली grid | 🟡 बना (28 दिसंबर); phone पर जाँच बाक़ी |
| G2 | किसी भी block पर दबाओ तो chooser; जितने block उतनी फ़ोटो/video एक साथ | 🟡 बना (28 दिसंबर); phone पर जाँच बाक़ी |
| G3 | पहले से भरे block चुने हुए दिखें; बाक़ी और चुनो, या पहले वाली बदलो | 🟡 बना (28 दिसंबर); phone पर जाँच बाक़ी |
| G4 | हर picker में "इस project की media": project की सारी फ़ोटो/video full screen popup में, वहीं से चुनो | 🟡 बना (28 दिसंबर); phone पर जाँच बाक़ी |

## Video 33: इमारत का मंज़िल-मंज़िल बनना (Polygon node; user, 28 दिसंबर)

`WhatsApp Video 2026-12-28 at 22.43.10.mp4` (23 second), DaVinci Resolve में बना। क़दम: एक frame की तस्वीर → AI से उसमें से इमारत मिटाई (ख़ाली जगह) → असली तस्वीर पर **Polygon से एक मंज़िल का mask** → उस टुकड़े को नीचे से ऊपर खिसकाया → यही 9 मंज़िलों पर, थोड़ा-थोड़ा बाद में → curves को कोमल किया → आख़िर में असली video।

| # | क्या चाहिए | App में अभी | हाल |
|---|---|---|---|
| P1 | **Pen / Polygon mask:** तस्वीर पर बिंदु रखकर अपना आकार; बिंदु खिसकाना, जोड़ना, हटाना, गोल मोड़; feather, reverse, keyframe | ✅ Mask → Pen | ✅ |
| P2 | ख़ाली जगह की तस्वीर (इमारत हटाकर) | नहीं। Phone पर ही भरना आसमान जैसी सादी जगह पर ठीक, भीड़ वाली जगह पर AI सेवा चाहिए | ☐ |
| P3 | टुकड़े को नीचे से ऊपर लाना, कोमल curve | ✅ keyframe और Graphs | ✅ |
| P4 | **Building grow template:** एक तस्वीर, इमारत के चारों ओर बिंदु, मंज़िलों की गिनती; बाक़ी (काटना, क्रम, चाल) अपने आप | Building drop है, पर वह पूरी चौड़ाई की पट्टियाँ गिराता है | ☐ |

क्रम: P1 → P2 (पहले phone पर ही, सादी जगह के लिए) → P4। P1 तीनों render में चले।

## Premium effects (29 दिसंबर)

छह recording की पूरी गिनी हुई सूची और हर effect का हाल: [premium-effects.md](premium-effects.md) (script से बनती है)।

## Text (29 दिसंबर की 12 recordings)

रास्ता, option का मिलान, template के समूह और गिनती: [text-plan.md](text-plan.md)।

## Filters, आवाज़, Overlay (29 दिसंबर दोपहर की 9 recordings)

Option, दोहराव और process: [video-plan-29dec.md](video-plan-29dec.md)।

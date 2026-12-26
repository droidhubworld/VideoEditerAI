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
| 1.5 | Timeline पर दो ◆ के बीच graph का निशान; दबाओ तो Graphs | छोटा चित्र और नाम | 5@40, 6@32 | ☐ |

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
| 3.3 | Overlay का video के अंत से आगे जाना | 7, 14@30, 17@92 | ☐ |
| 3.4 | **Collage:** कई clip चुनकर grid, अनुपात (9:16, 1:1, 16:9, 4:3, 3:4) | 15@11–20 | ☐ |
| 3.5 | Text अपनी पट्टी पर, आज़ाद समय | 8, 15, 17@81–99, 19 | ☐ |
| 3.6 | Freeze, Reverse, Duplicate, Replace, Crop, Split | कई | ✅ |

## 4. Speed

| # | Option | देखा | App में |
|---|---|---|---|
| 4.1 | Curve: Custom, Montage, Hero, Bullet, Jump Cut, Flash In/Out | 4@22, 21@17 | ✅ |
| 4.2 | Custom graph 0.1x–10x, बिंदु जोड़ना / हटाना, Reset, लंबाई "4.5s → 0.9s" | 4@24, 21@19 | 🟠 जाँचना: 10x की सीमा |
| 4.3 | Smooth slow-mo: Faster process / Better quality | 4@41, 21@23 | ✅ (एक quality) |
| 4.4 | **Velocity effects** (तैयार speed + zoom + चमक) | 3@41, 4@53, 21@25 (tab दिखा, खोला नहीं) | ☐ |

## 5. Effects (Video effects)

**रूप:** ऊपर खोज; Trending, Classic, New, Hits जैसी श्रेणियाँ; चुने effect पर "Adjust" (Intensity, Speed, Rotate, Texture, जगह)। Effect की **अपनी बैंगनी पट्टी**: समय, लंबाई, एक साथ कई, और **Object** = किस पर लगे (All videos, Main video, कोई overlay)।

| # | समूह | Effects | देखा | App में |
|---|---|---|---|---|
| 5.0 | ढाँचा | अपनी पट्टी, Object, खोज, श्रेणी, Adjust | 14@54, 19@39, 25@23, 29@28–36 | 🟡 पट्टी, Main / All और श्रेणी बनी; खोज और किसी एक overlay पर लगाना बाक़ी |
| 5.1 | पुरानी film | Old Footage, Old Film, Vintage Film 2, Fuzzy Memory, Retro Flicker, Jumpy Film, Silent | 1@34, 8@12, 14@51 | 🟠 Old film |
| 5.2 | Noise | Noise 1/2, Vintage, Retro, Black, VHS, Video Noise, Noise Leak, Noir Noise, BW Noise Pulse | 1@34–39 | ☐ |
| 5.3 | Black & white | BW Settings, B&W Comic 2, Grain, VHS, Electric, Brush, Flash, Sketch, Error, Film, Retro Cinema, Trippy Shadow | 19@31 | ☐ |
| 5.4 | Blur | Blur, Chrome Blur, Halo Blur, Radial Blur 2, Motion Blur, Galaxy Blur, Dynamic Blur, Smoky Focus | 17@49, 8@24 | 🟠 Blurred, Edge blur, Stretch blur |
| 5.5 | Flash | Black Flash 2, White Flash 1/2, Flash Beats, Darken Flash, Plank, Hyperfocus, BW Flash, Flash Segments, Flashing Shards, Flashy Motion | 5@56, 29@32 | 🟠 Black / White flash, Flash beat, Darken pulse, Strobe बने; Shards और Segments बाक़ी |
| 5.6 | हिलना / beat | Shake, Jitter Beat, Earthquake Echo, Ripple(s), Wiggle Flicker, Slightly Shaky, Gentle Sway, Distort | 5@56, 8@18, 25@24, 29@27 | 🟡 Jitter, Earthquake, Ripple, Wiggle flicker, Gentle sway बने; Distort बाक़ी |
| 5.7 | रोशनी | Leak 1/2, God Rays, Delicate Rays, Passing Light, Light Swipe, Light Pulse, Backlight, Sunflare, Reflected Light, Dreamy Light, Light Bokeh, Sunset 2, Glow 2, Edge Glow | 8@12–24, 19@28, 25@24–31 | 🟠 Light leak, Lens flare, Aura |
| 5.8 | धुंध | Hazy Noir, Dreamy Clouds, Complete Whiteout | 29@27 | ☐ |
| 5.9 | कटाव / zoom | Slash Reveal, Slanted Slice, Scene Cut, Diamond Zoom, Light-up Zoom, Ghost Blast | 8@18, 19@38 | ☐ |
| 5.10 | रंग | Chromatic, Heat Imprint, Astral, Technicolor | 8@24, 19@38, 25@24 | 🟠 Thermal, 3D glasses, Chromatic; Heat Imprint, Astral, Technicolor बाक़ी |
| 5.11 | सजावट | Butterflies, Love Paint, Light Hearts, Twinkle 2, Stellar, Kirakira, Dotted Snow, Cut & Paste Stickers, Explosion | 8@24, 14@51, 25@30 | ☐ |
| 5.12 | Player के फ़्रेम | Player 1/2/3, Video Player, Music Player, CD Playback | 14@51–57 | ☐ |
| 5.13 | 3D | दीवार जैसा झुकाव, नीचे पानी की परछाईं | 14@10 | ☐ |

## 6. Animation (In / Out / Combo)

**रूप:** खोज, और श्रेणियाँ Trending, Basic, Light, Glitch, Mask, 3D, Vibration; नीचे समय का slider।

| # | समूह | Animations | देखा | App में |
|---|---|---|---|---|
| 6.1 | खोज और श्रेणी | | 11@35, 23@89, 29@39 | ☐ |
| 6.2 | Basic | Fade In/Out, Zoom 1, Zoom In/Out, Slide, Swing (4 कोने), Rock Horizontally / Vertically, Drop down, Side Slide, Paddling, Jelly | 23@89, 29@39 | ✅ मिलते-जुलते 56 |
| 6.3 | **Unfold परिवार** | Unfold, Unfold In, Unfold & Fill, Bouncy, Hankie, Paper, Corner, Prism, Floppy, Cube Open, Heart Petals | 11@37, 19@65, 23@38 | ☐ |
| 6.4 | **Mask से खुलना** | Cross Open, Eye Opens, Beam Open, Smooth Open, Triple Wipe, Message Scrub | 21@42, 29@40 | ☐ |
| 6.5 | **Light / Glitch** | Flash Shake, Electric Sweep, Blurry Flicker, Retro Fade-in, Radiant Flash, Sunset Flare, Lens Focus, Fragment | 11@35, 29@39–69 | ☐ |
| 6.6 | **धुआँ** | Smoke, Inky Smoke, Ink Drop-In, Mist Spread-In, Through Clouds | 23@90, 29@40 | ☐ |

## 7. Transitions

| # | Transitions | देखा | App में |
|---|---|---|---|
| 7.1 | खोज, Apply to all, समय 0.1 से | 27@18–24 | 🟠 खोज नहीं |
| 7.2 | **Slice परिवार:** Slice Zoom, Triplet, Photo, Slice Flash, Flash Slice, Beam, Slanted Split, Shot, Slice by Slice, Three Slices, Split Flow | 27@22 | ☐ (Split V, Split panel, Venetian हैं) |
| 7.3 | **Flash / shake:** Heatwave Flash, Shake & Flash, White Strobe, Slight Jitter, Vibration Amped, Snap Back, Blurry Shock, Quick Dazzle, Dazzle Blur, Blur Focus, Pull Down, Clap & Pull, Glass-cutting, Twist & Flash, Pinwheel Wipe | 27@18 | ☐ |

## 8. रंग

| # | Option | देखा | App में |
|---|---|---|---|
| 8.1 | Adjust: Brightness, Contrast, Saturation, Sharpen, Highlights, Shadows, White | 20@72, 23@82 | ✅ |
| 8.2 | **Brilliance, Clarity, HSL, Graphs** (एक ही Adjust पट्टी में) | 20@73–77 | 🟠 Curves अलग है; Brilliance, Clarity, HSL नहीं |
| 8.3 | **और filters:** लाल (Red, Dark Crimson, Cyan Red, Red Lips), Film, Retro Print, Lavender, Soft Olive, Golden, Backlight, Vivid, Sunset | 16@26, 25@13 | 🟠 7 filter |
| 8.4 | Filter / Adjust की पट्टी पूरे project पर, Apply to all | 6, 15, 21@64 | ☐ |

## 9. कटा हुआ व्यक्ति (Remove BG)

| # | Option | देखा | App में |
|---|---|---|---|
| 9.1 | Auto removal, Chroma key | कई | ✅ |
| 9.2 | **Stroke:** Straight, Solid, Offset, Dotted; रंग, Size, Opacity | 26@17 | ☐ |
| 9.3 | **Custom:** Brush, Quick brush, Erase, Brush size, Restore | 28@22–45 | ☐ |

## 10. बाक़ी

| # | Option | देखा | App में |
|---|---|---|---|
| 10.1 | Beats: Auto-generate, Light ↔ Intense, **+ Add beat / − Delete beat** | 4@16, 6@12, 16@15, 24@25, 29@12 | 🟠 हाथ से जोड़ना नहीं |
| 10.2 | **Motion blur:** Blur, Blend, Direction (Both…), Times (1, 2, 4, 6) | 21@47 | 🟠 एक मात्रा |
| 10.3 | Blend: Normal, Filter (Screen), Darken, Overlay, Lighten, Slide | 18@98, 26@24 | ✅ |
| 10.4 | Text: Templates, Fonts, Styles, Effects, Animations | 17@81 | ✅ |
| 10.5 | Text पर **Draw** | 17@91 | ☐ |
| 10.6 | Sound FX में खोज (glitch, click, whoosh) | 27@33 | 🟠 खोज जाँचनी है |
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
10. Beats हाथ से, Motion blur के option, Collage (10.1, 10.2, 3.4)
11. Text की पट्टी, अंत से आगे overlay (3.5, 3.3)
12. सजावट, Player, 3D, Velocity, Draw (5.11–5.13, 4.4, 10.5)

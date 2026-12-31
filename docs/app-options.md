# App के सारे options (मुख्य doc)

किसी भी video से मिलान इसी doc से होगा। बना: 30 दिसंबर 2026।

**नियम:** नया video आए तो (1) उसे शुरू से अंत तक देखो, (2) हर चीज़ यहाँ ढूँढो, (3) जो कम है उसकी सूची user को दो, (4) **पहले बात, user की हाँ के बाद ही काम**, (5) काम के बाद यह doc बदलो।

**निशान:** ⭐ हमारा बेहतर · ✅ बराबर · 🟠 है पर कमज़ोर · ❌ नहीं है · 🔒 बाहर की AI चाहिए · ❓ देखकर पक्का करना है

"दूसरे नाम" = videos में दिखे नाम; गाइड की खोज और video वाली script भी इन्हीं से चलेंगी।
Effects, animations, transitions और filters के सारे नाम: [app-options-names.md](app-options-names.md)। गिनती: [looks-count.md](looks-count.md)। जाँच के क़दम: [test-steps.md](test-steps.md)।

## Adjust

| Option | कहाँ है | किस पर | दूसरे नाम | हाल |
|---|---|---|---|---|
| Brightness, Contrast, Saturation, White / Black point | Adjust | clip, overlay, filter की पट्टी | Whites, Blacks | ✅ |
| Brilliance, Sharpen, Clarity, Highlights, Shadows | Adjust | clip, overlay | वही | ✅ |
| Warmth, Hue, Fade, Vibrance | Adjust | clip, overlay | Temp, Tint | ✅ |
| HSL | Adjust → HSL | clip, overlay | वही | ✅ |
| Graphs | Adjust → Graphs | clip, overlay | Curves | ✅ |
| Wheels | Adjust → Wheels | clip, overlay | Color wheels | ✅ |
| Smart | Adjust → Smart | clip, overlay | Auto adjust | ✅ |
| Filter / Adjust की कई पट्टियाँ एक के ऊपर एक | Filters → नई पट्टी | पूरे video पर | Filter layers | ✅ |
| Video quality (4K, साफ़ करना) | नहीं | | Video quality, AI UHD | 🔒 |

## Effects

| Option | कहाँ है | किस पर | दूसरे नाम | हाल |
|---|---|---|---|---|
| 611 effects, खोज, पसंदीदा | Effects | clip, overlay, timeline की पट्टी | Video effects | ✅ |
| Body effects | Effects → Body | clip, overlay | Body effects | 🟠 सिर्फ़ 6 |
| Effect किस पर लगे | पट्टी → Applies to / Arrange layers; एक overlay पर: overlay → Effects | main, बीच की layers, सब, एक overlay | Object | ✅ |
| Effect को overlay के नीचे रखना | पट्टी → Arrange layers | effect की पट्टी | Arrange layers में Effect | ✅ |
| Effect के अपने slider (Glow, Speed, Rotate, Size) | Effects → पट्टी → Adjust | पट्टी | Effect → Adjust | 🟠 Speed सब पर; बाक़ी 3D wall पर, Size Camcorder और Sparkle grain पर भी |
| तस्वीरों की तिरछी दीवार | Effects → 3D wall | clip, overlay, पट्टी | Player 3 | ✅ Glow, Rotate, Size, Speed |
| पानी में परछाईं | Effects → Water reflection | clip, overlay, पट्टी | Wave Reflection | ✅ |
| चमकते कण | Golden Glitter, Fairy Sparkles, Fine Grain | clip, overlay, पट्टी | Sparkle Grain | ❓ |
| Photo effects, AI effects | नहीं | | वही | 🔒 |

## Animations और Text

| Option | कहाँ है | किस पर | दूसरे नाम | हाल |
|---|---|---|---|---|
| 214 animations, In / Out / Combo, समय | Animation | clip, overlay | Animations | ✅ |
| तस्वीर पट्टियों में खुलना | Step by step, Typing, Wave in, Zip strips, Rise strips | clip, overlay | text \|\|\|\|\|\| + Blend वाली चाल | ⭐ एक ही tap में |
| पट्टियाँ गोल ड्रम पर घूमकर जुड़ना | Animation → Drum roll | clip, overlay | Annular Rolling | ✅ |
| Text: Style, Font, Template, Art, Animation | Text | text | वही | ✅ |
| Text की 57 animations | Text → Animation | text | Fade In, Typewriter, Slide Up | 🟠 videos में कहीं ज़्यादा |
| Letter gap, Line gap, Case, Curve | Text → Style | text | Spacing | ✅ |
| Text पर Mask, Keyframe, Blend, Track | Text toolbar | text | वही | ✅ |
| AI writer | नहीं | | AI writer | 🔒 |

## Overlay, Mask, Background

| Option | कहाँ है | किस पर | दूसरे नाम | हाल |
|---|---|---|---|---|
| Blend: Overlay, Screen, Multiply, Lighten, Darken, Hard light | Blend mode | overlay, sticker, text | **Splice**, Filter (= Screen), Slide (= Multiply) | ✅ |
| Arrange layers | overlay या effect की toolbar | overlay, effect, text | Layers | ✅ text सिर्फ़ सबसे आगे या सबसे पीछे |
| Mask: 12 आकार और Pen | Mask | clip, overlay, text | Polygon node | ✅ |
| Background हटाना | Remove BG | clip, overlay | Auto removal | ✅ |
| Brush से चुनना | Remove BG → brush | clip, overlay | Customized cutout, Quick brush | ✅ |
| कटे हुए इंसान का किनारा | Remove BG → Stroke | clip, overlay | Stroke, Luminescence (= Glow) | ✅ |
| Chroma key | Chroma key | overlay | वही | ✅ |
| Main से overlay और वापस | To overlay / To main | clip, overlay | Overlay, Maintrack | ✅ |
| Motion tracking | Track | overlay, text | वही | ✅ |
| Building या इंसान मिटाकर background भरना | नहीं | | AI remove | 🔒 |

## Keyframe

| Option | कहाँ है | किस पर | दूसरे नाम | हाल |
|---|---|---|---|---|
| जगह, नाप, घुमाव, दिखना | Keyframe | clip, overlay, sticker, text | ◆ | ✅ |
| चाल: 23 तैयार और अपनी curve | Keyframe → Graphs | वही | Smooth the curves | ✅ |
| Adjust, Filter या Effect की value बदलना | पट्टी → Keyframe | पट्टी | | ✅ (सीधे clip पर लगे पर नहीं) |

## Timeline, Sound, Export

| Option | कहाँ है | किस पर | दूसरे नाम | हाल |
|---|---|---|---|---|
| Split, Trim, Copy, Duplicate, Replace, Reverse, Freeze | toolbar | clip, overlay | Freeze | ✅ |
| Replace में "अच्छे पल" और हिस्सा खिसकाना | clip → Replace | सिर्फ़ "गाने पर reel" से बने project | | ✅ |
| Speed और उसकी curve | Speed | clip, video overlay | वही | ✅ |
| 532 transitions | Transitions | main clip | वही | ✅ |
| Frame को photo बनाकर gallery में save करना | ⋮ → Save frame as photo | clip, overlay | Current frame as still, Take a screenshot | ✅ |
| अपना template: बनाना, नई photo/video डालकर खोलना | ⋮ → Make template; Home → My templates | project | Template | ✅ अभी उसी phone पर |
| Compound clip, Multi-cam, Scene cuts, Markers | More tools | clip | | ✅ |
| Project media | ⋮ → Project media | project | Media | ✅ |
| Volume, Fade, आवाज़ साफ़ करना, Voice effects, Beats | Sound | clip, sound | Extract, Beats | ✅ |
| Video से audio phone में save (MP3, AAC, WAV) | Smart tools → Save audio from video; clip → Extract audio | video, clip | Extract audio, Video to MP3 | ✅ |
| 223 sound effects: Jugnu special, Funny, Desi, Romantic, Beat, Action, Scary, Animals, City, Game & app, Nature, Whoosh… | Sound → Sound effects | timeline | Sound effects | ✅ |
| Text to audio | Text → Text to audio | text | वही | ✅ phone की अपनी आवाज़ |
| Cover | Timeline → Cover | project | Cover | ✅ |
| Export: 480p से 8K, 24-60 fps, MP4 / MOV / GIF | Export | project | 720P, AI UHD | ✅ |

# Videos से मिलान

## 30 दिसंबर 2026: पाँच videos

हर आधे या एक second का frame पढ़ा गया। हाल code और तस्वीरों से मिलाया गया है; app में पूरा edit दोहराकर नहीं देखा।

| Video | क्या बनाता है | हमारे app में |
|---|---|---|
| ufieditz (64 s) | Text \|\|\|\|\|\| से सफ़ेद डब्बा, उस पर photo, Blend; text की animation से photo खुलती है | ⭐ Animation → Step by step, Wave in |
| editionbykaush (55 s) | वही चाल, रूप: Annular Rolling, Flip and jump | ❌ गोल ड्रम वाली पट्टियाँ |
| _ronny.09 (40 s) | फीके video को cinematic करना: Adjust, HSL, फिर 4 filter की पट्टियाँ | ✅ रास्ता वही; ❓ filters के रंग मिलाने हैं |
| skhan.editz (114 s) | Photos की चलती दीवार, आगे कटा हुआ इंसान, चमक, पानी की परछाईं | ✅ effect इंसान के नीचे (30 दिसंबर को बना); 🟠 किनारे की चमक |
| Karthikeyan (23 s) | Building मंज़िल-मंज़िल उठती है (DaVinci Resolve) | ✅ Freeze, Pen mask, Keyframe; 🔒 building मिटाना |

### क्या जोड़ें: सुझाव (user का फ़ैसला बाक़ी)

| नंबर | काम | सलाह | क्यों |
|---|---|---|---|
| 1 | Effects और text भी Arrange layers में; effect किसी overlay के नीचे या सिर्फ़ उसी पर | **बन गया (30 दिसंबर)** | skhan वाला पूरा रूप इसी पर टिका है |
| 2 | Annular Rolling और Flip and jump जैसी 2 animations | जोड़ें | एक video पूरा इसी पर है |
| 3 | कटे इंसान के किनारे पर चमक (Luminescence); 3D wall में किनारों की चमक, और effect के अपने slider | जोड़ें | रूप मौजूद हैं, बस कमज़ोर हैं |
| 4 | Blend में Hard light | जोड़ें | छोटा काम |
| 5 | 4K, Clear II, Badbunny, Colorful Universe, Tumblr Mood जैसे रंग | पहले रंग मिलाकर देखें | मिलता filter हो तो सिर्फ़ खोज में नाम जुड़ेगा |
| 6 | Brilliance, Sharpen, Clarity, Highlights, Shadows overlay पर भी | जोड़ें | हर option हर clip पर वाला नियम |
| 7 | Adjust / Effect पर keyframe | बाद में | इन videos में नहीं दिखा |
| 8 | Building मिटाना, photo साफ़ करना, AI वाले रूप | app में नहीं; गाइड में तैयार prompt | user बाहर की AI से बनाकर वापस लगाएगा ([guide-plan.md](guide-plan.md)) |

Users के लिखे नए नाम owner के **Reel log** page पर आते हैं (B119)। जो तय हो उसे यहाँ जोड़ें, फिर `bash scripts/guide_shots.sh samagri`।

## Video 6: editforfounders, "WATER HEALS ME" (30 दिसंबर 2026)

| क़दम | वहाँ का नाम | हमारे app में | हाल |
|---|---|---|---|
| वही video दो बार | Duplicate, Overlay | Duplicate, Overlay | ✅ |
| इंसान को काटना | Remove BG → Auto removal | Remove BG | ✅ |
| Text लिखना | Add text | Text → Add text | ✅ |
| मोटा font | Rubik | Rubik | ✅ |
| सफ़ेद अक्षर, काला फैला किनारा | Styles / Effects | Border, Shadow, Glow | ✅ |
| Text का लगातार घूमकर चलना | Animation → 3D Scroller | Text → Animation → Loop → Scroll 3D | ✅ बन गया (30 दिसंबर) |
| Text इंसान के पीछे | Arrange layers | Put behind / Arrange layers | ✅ |

## dipp.14 (42 s): "4K जैसा" रंग, 31 दिसंबर 2026

| समय | वहाँ | मान | अपने app में |
|---|---|---|---|
| 0-10 s | नतीजा: पहले / बाद, सफ़ेद लकीर वाला wipe | | Transition → White Line ✅ बन गया (31 दिसंबर) |
| 13 s | Adjust → Brightness | +11 | Adjust → Brightness |
| 16 s | Contrast | +12 | Contrast |
| 18 s | Saturation | +30 | Saturation |
| 21 s | Brilliance | +29 | Brilliance |
| 24 s | Sharpen | 100 | Sharpen |
| 26 s | Clarity | 30 | Clarity |
| 29 s | Temp | -8 | Warmth -8 |
| 32 s | Filters → "4K" | 100 | Filters → 4K, और सारे मान एक साथ: Presets → 4K ✅ बन गया (31 दिसंबर) |
| ऊपर | AI Ultra HD | | 🔒 बाहर की AI |
| 40 s | Sticker और "COMMENT" text | | Stickers, Text |

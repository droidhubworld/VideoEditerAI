# App गाइड, Template और "Video से सीखें": योजना

30 दिसंबर 2026 को user से तय। नमूने: `docs/app-guide-sample/`।

**क्रम:** (1) मुख्य doc [app-options.md](app-options.md) बना, (2) "Template बनाओ" बना (30 दिसंबर; user के phone पर परख बाक़ी, उसके बाद ही website), (3) गाइड page, खोज और Adjust बना (30 दिसंबर), (4) video वाली script।

- **गाइड:** website पर owner login (`/admin`) के बाद। पहले सिर्फ़ owner को, बाद में जो हिस्से ठीक लगें वही सबके लिए। सामग्री login के पीछे से आए, खुली web फ़ाइलों में नहीं। खोज और पढ़ना हिन्दी, Hinglish, English में।
- **Video से सीखें:** owner tutorial video देता है; समय के साथ क़दम, हर क़दम पर ✅ 🟠 ❌ ❓, video की screen और अपने app की screen साथ-साथ। ❌ पर तीन बटन: जोड़ो, बाद में, नहीं चाहिए।
- **Template बनाओ:** script कच्चा project देती है, owner सुधारकर बताता है कौन सी photo/video user बदलेगा। User अपनी चीज़ें देता है और सब editor में लगा हुआ खुलता है। Video का गाना template में नहीं जाता (copyright)।
- **कहाँ चलेगा:** script पहले Mac पर (Mac का अपना text reader, video बाहर नहीं जाता, बिना बाहर की AI)।
- **Phone / desktop app में owner:** app में owner की पहचान अभी नहीं है, owner login सिर्फ़ website पर है। जोड़ना हो तो app से वही login, और option सिर्फ़ server के हाँ कहने पर दिखे; password app में न सहेजा जाए। Phone पर पढ़ने का काम phone के text reader से, जो अलग से बनाना होगा।
- **प्रयोग (skhan.editz, 114 s):** शब्द पढ़ने में करीब 28 s। ◆ निशान, चुना हुआ डब्बा और slider की value शब्दों से नहीं मिलते; अलग पहचान चाहिए।
- **बाहर की AI वाले क़दम (user का सुझाव, 30 दिसंबर):** app में AI नहीं जोड़ते। ऐसे क़दम पर 🔒 के साथ कार्ड: (1) कौन सा frame या clip निकालना है, (2) तैयार prompt और Copy बटन, (3) किस तरह की AI में डालना है, (4) नतीजा वापस कहाँ लगाना है। Prompt में हमेशा: बाक़ी तस्वीर, कैमरा, रोशनी और नाप वही रहें। चेतावनी: photo उस AI को जाती है, निजी photo न डालें।
- **Template users तक:** अभी template सिर्फ़ उसी phone पर रहता है। Website वाले काम में owner का template publish करना जोड़ना होगा; गाने का copyright पहले देखना है।

## बना हुआ (30 दिसंबर 2026)

- **Page:** `/admin/guide` (owner login के बाद; Admin page पर "App guide")। 10 हिस्से, अभी Adjust के 27 Overlay / Layers के 12, Text के 15 Effects / Filters के 10, Animation के 8, Keyframe / Graphs के 9, Sound के 12 और Timeline के 15 options पूरे; बाक़ी पर "जल्द आ रहा है"। हर option: असली screen, चमकते निशान वाले क़दम, video, पहले / बाद। तीन भाषाएँ, तीनों में खोज। Wireframes का link भी side menu में।
- **सामग्री login के पीछे:** लिखाई `scripts/guide_content.py`, screens `GuideShots` → `bash scripts/guide_shots.sh`। नतीजा `cloud/src/main/resources/guide/` में, खुली web files में नहीं।
- **Tutorial video:** user सिर्फ़ कच्चा video / photo देता है, script असली app चलाकर video बनाती है (सिर्फ़ इस Mac पर, कुछ बाहर नहीं जाता):
  - `bash scripts/tutorial_video.sh <file> <option> [hi|hl|en]`: एक या कई option
  - `bash scripts/tutorial_video.sh page`: गाइड के "कच्चा video / photo" पर डाली सारी files से
  - `bash scripts/tutorial_video.sh list`: options के नाम
- **बाक़ी:** शुरुआत और Cover / Template / Export: ये 2 हिस्से, Adjust के अलावा बाक़ी हिस्सों के tutorial video, "Video से सीखें" वाली script, tutorial में आवाज़ (चाहिए तो)। Online website पर tutorial दिखाने के लिए video वहाँ page से डालने होंगे।

## Video देखकर वैसा ही बनाओ (user की नई सोच, 30 दिसंबर 2026; चरण 1 बन गया, B118; चरण 2 बाक़ी)

- **User का flow:** app में reference video दो → app ख़ुद बताए क्या-क्या चाहिए → एक screen पर सूची और शूट करने के tips → "Create video" → ठीक उतनी ही चीज़ें (जैसे 2 video, 5 photo, 1 गाना) चुनने पर ही → timeline बनी हुई, editor खुला। Template users तक पहुँचाने वाला काम इसके लिए रोका गया।
- **दो तरह के video:** (क) तैयार reel: shots, लंबाई, beat, इंसान कितना बड़ा, कैमरे की चाल, रंग निकलते हैं। (ख) tutorial (CapCut की screen recording): 3 नमूनों में scene बदलना गिनती नहीं बताता (`_ronny.09` में 3 बदलाव, `ufieditz` में 2), क्योंकि ज़्यादातर समय app की screen दिखती है; वहाँ लिखे शब्द पढ़ने होंगे।
- **पहले से मौजूद:** scene cuts, `Beats`, MODNet, `Molds.fill` (डब्बे भरना), `StartPanel.PEOPLE`।
- **प्रस्तावित क्रम:** चरण 1 तैयार reel; चरण 2 tutorial recording (text reader चाहिए)।
- Reference का गाना और तस्वीरें project में नहीं जातीं (copyright)।

## आवाज़ के बाद वाले काम (user, 31 दिसंबर 2026)

- **Voice over (funny, romantic):** अपनी लिखी नई lines, Text to audio या परिवार की record की हुई आवाज़, ऊपर से effect और धुन। मशहूर voice over या फ़िल्मी dialogue की नक़ल नहीं (copyright)।
- **गाने app के अंदर:** SoundCloud से उतारना नहीं (उनके नियम और copyright)। रास्ता: खुले license (CC0) वाले या अपने गाने अपने server पर, user वहीं से उतारे।


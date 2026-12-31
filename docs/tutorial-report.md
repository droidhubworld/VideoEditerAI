# Tutorial देखकर वैसा video: जाँच की report (30 दिसंबर 2026)

हर tutorial को script और phone app के एक ही दिमाग़ से चलाया गया: देखना → शब्द पढ़ना → option पहचानना → आपकी photo/video पर वही रूप बनाना। Sample: `tutorials/like/<नाम>/compare.mp4` (बाएँ tutorial, दाएँ हमारा) और `final.mp4`।

| Tutorial | पहचाना रूप | आपकी कौन सी चीज़ | नतीजा | क्या अलग है |
|---|---|---|---|---|
| editforfounders "WATER HEALS ME" (59 s) | इंसान के पीछे चलता text | बेटे का सीढ़ी वाला video | ✅ बहुत पास | Rubik font नहीं; काला घेरा पतला |
| skhan.editz (115 s) | 3D दीवार, आगे कटा इंसान | पाँच photo | ✅ पास | Sparkle Grain नहीं; दीवार खड़े frame में, tutorial में चौड़े |
| _ronny.09 (40 s) | सादा → cinematic रंग | मंदिर वाला video | ✅ रूप वही | उनके चारों filter हमारे पास नहीं, अपना teal-orange लगा |
| WhatsApp 21.19.52 (113 s) | Beat पर पट्टियाँ, काली परछाईं, फिर रंग | हरी साड़ी वाली photo | ✅ पास | हर आधे second पर बदलता है, गाने की असली beat पर नहीं |
| ufieditz (64 s) | तस्वीर पट्टियों में खुलना | मंदिर और portrait | ✅ वही | |
| editionbykaush (55 s) | पट्टियों में खुलना | (sample नहीं बनाया) | 🟠 | गोल drum पर घूमने वाली animation हमारे पास नहीं |
| Karthikeyan (23 s) | नहीं पहचाना | | ❌ | DaVinci (computer app) की screen; app सिर्फ़ CapCut जैसी phone screen पढ़ता है |

## इस दौरान पकड़ी और ठीक की गई कमियाँ

- Phone export में ऊपर रखी video एक frame पीछे रह जाती थी, इससे कटा इंसान दोहरा दिखता था। पुराने "text पीछे" वाले रूपों पर भी असर था। ठीक।
- लगातार चलता text (Scroll 3D और Scroll) app में नहीं था। बनाया: preview, phone export और Mac export, तीनों में।
- पट्टी का सिरा खींचने पर phone का Back चल जाता था। ठीक।

## अभी बाक़ी

- Mac के Tools में background हटाने वाला पुर्ज़ा (onnxruntime) नहीं है: desktop app का export background हटाए बिना video बना देता है। Script दूसरे Python से काम चला लेती है। Tools का Setup दोबारा चलाने से लगना चाहिए (download होगा)।
- तेज़ हिलते video में कटे इंसान के किनारे पर हल्की झलक रहती है (एक second में 8 बार ही कटाई होती है)।
- Sparkle Grain, गोल drum वाली animation, Rubik जैसा font, उनके filters।
- लंबा tutorial (2 min) पढ़ने में emulator पर क़रीब 2 min लगे; असली phone पर समय नापना है।

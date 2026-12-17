# Timeline editor library + professional editing: plan (अभी बना नहीं)

## तय बातें
- Timeline का सारा code अलग Gradle module `:timeline` (KMP + Compose) में; दूसरी app में भी लग सके।
- Desktop का मौजूदा player वैसा ही रहेगा (एक player)। VideoPro का player code नहीं लेना; Android का player नया लिखना, वह भी एक ही।

## ज़रूरी शर्तें
1. **Desktop और mobile दोनों:** code एक; चौड़ी screen पर मौजूदा layout, तंग screen पर mobile layout। Player का interface एक: desktop पर मौजूदा, Android पर नया।
2. **`reel.json` से काम:** वही खुले, वही save हो; अनजान fields बचे रहें; नए fields वैकल्पिक, ताकि पुरानी files और पुराने tools चलते रहें।
3. **Fresh project:** खाली timeline से शुरू → videos/photos जोड़ो → text, music → export। अभी यह भी `reel.json` ही बनाए, ताकि मौजूदा Make reel दोनों platform पर render कर दे।

`reel.json` की सीमा: clips एक के बाद एक, text अपनी clip के साथ बँधा, एक music। text को कहीं भी रखना या कई video layers के लिए बाद में नया format।

## Library की सीमा
Library को `Engine`, `Strings`, `reel.json` कुछ नहीं पता। उसमें: model, operations, undo/redo, timeline UI, toolbar, settings panel, preview playback का logic।
App (host) देती है:
- `MediaProvider`: thumbnail, preview frames, preview audio
- `AudioOut`: आवाज़ बजाना
- `EditorLabels` (तीनों भाषाएँ) और theme के रंग
- अपने data का adapter (हमारे यहाँ reel.json ↔ library model)
- export/render

## चरण
1. ✅ **Module अलग करना (हो गया):** desktop पर कोई बदलाव न दिखे; tests पास।
2. ✅ **Fresh project (desktop, हो गया):** "नया timeline", media import (कई एक साथ), format चुनना, पहली `reel.json` बनाना।
3. ✅ **Mobile (बना, फ़ोन पर जाँच बाक़ी):** तंग screen का layout, फ़ोन पर media/thumbnail, नया Android player (एक ExoPlayer)। cut पर रुकावट नापना।
4. ✅ (speed, आवाज़, filters; फ़ोन पर जाँच बाक़ी) **Model बढ़ाना + speed, volume, filters/effects:** हर एक = UI + desktop preview/render + Android preview/render।
5. ✅ (बना; फ़ोन पर जाँच बाक़ी) **Transitions:** fade, dissolve, slide, wipe, zoom (दोनों platform); कुल लंबाई और text/आवाज़ का समय ठीक करना।

## नियम
कोई feature तभी चालू दिखे जब preview और final video दोनों में काम करे; वरना धुंधला।

## बाद में
keyframes, speed ramp, कई video/text layers (PIP), stickers, अलग repo + Maven publish।

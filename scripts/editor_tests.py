#!/usr/bin/env python3
"""Editor ke har option ka test (owner -> Test docs) -> cloud/src/main/resources/guide/tests.json. Kadam aur screens guide se (`guide_content.py`), "kya dikhna chahiye" yahan.
    python3 scripts/editor_tests.py       (`bash scripts/guide_shots.sh samagri` ise khud chalata hai)
Naya option bane to: guide me ho to EXPECT me ek pankti, warna MORE me ek test. Dono me se kuchh chhoota ho to script ruk jati hai."""
import json, os
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../cloud/src/main/resources/guide/")
T = lambda hi, en: dict(hi=hi, en=en)

# guide ka id | kya dikhna chahiye (Hindi) | English
EXPECT = """
tl-move|Video चले और रुके; timeline खिसकाने पर ऊपर वही पल दिखे; दो उँगलियों से timeline बड़ी-छोटी हो; ↶ ↷ काम करें।|Video plays and pauses; the preview follows the timeline; pinching zooms it; ↶ ↷ work.
tl-split|Clip ठीक नीली रेखा पर दो हिस्सों में कटे, चलाने पर बीच में झटका या काला frame न आए।|The clip splits exactly at the blue line and plays across the cut without a jump or black frame.
tl-trim|किनारा उँगली के साथ चले, लंबाई का अंक बदले, बाहर खींचने पर कटा हिस्सा वापस आए।|The edge follows your finger, the length updates, and dragging out brings the cut part back.
tl-delete|Clip हटे, अगली clip आगे आए, ख़ाली जगह न बचे; ↶ से वही clip सारे बदलाव के साथ लौटे।|The clip goes, the next one moves up with no gap, and ↶ restores it with all its changes.
tl-copy|Copy ठीक बग़ल में लगे, filter और effect भी साथ आएँ; Paste वहीं लगे जहाँ timeline रुकी है।|The copy lands beside it with its filter and effects; Paste lands where the timeline rests.
tl-order|दबाकर खींचने पर clip नई जगह जाए, नंबर बदलें, preview में भी वही क्रम हो।|Press-and-drag moves the clip, the numbers change, and the preview follows the new order.
tl-speed|2x पर clip आधी लंबी और चाल दोगुनी; 0.5x पर उलटा; Keep pitch चालू हो तो आवाज़ पतली न हो।|2x halves the length and doubles the pace, 0.5x the reverse; with Keep pitch on, voices stay natural.
tl-freeze|उसी पल की रुकी हुई तस्वीर बीच में लगे, उसके बाद video वहीं से चले।|A still of that moment is inserted and the video carries on from there.
tl-reverse|Clip उलटी चले, progress दिखे, और Original order से वापस सीधी हो।|The clip plays backwards, progress is shown, and Original order puts it back.
tl-replace|नई file लगे, clip की लंबाई, filter और effect वही रहें।|The new file appears while the clip keeps its length, filter and effects.
tl-crop|सिर्फ़ चुना हुआ हिस्सा दिखे, तस्वीर खिंची या चपटी न लगे।|Only the chosen part shows, with no stretching.
tl-rotate|90° से घूमे, Flip से दर्पण जैसी पलटे, Auto-Level टेढ़ी तस्वीर सीधी करे।|90° turns it, Flip mirrors it, and Auto-Level straightens a tilted picture.
tl-ratio|चुना आकार preview में दिखे; Fill में चारों किनारे भरें, Fit में पूरा video दिखे।|The preview takes the chosen shape; Fill reaches every edge and Fit shows the whole video.
tl-back|ख़ाली जगह में चुना रंग, धुंधला video या तस्वीर दिखे, काली पट्टी न रहे।|The empty area shows the colour, blur or image, with no black bars.
tl-collage|सारे डब्बे भरें, सब साथ चलें, Spacing से दूरी बदले।|Every block fills, all play together, and Spacing changes the gaps.
overlay-add|Photo या video ऊपर दिखे, timeline पर अपनी पट्टी बने, उँगली से खिसके और बड़ा-छोटा हो।|It appears on top with its own strip, and can be dragged and resized.
overlay-swap|To overlay से clip ऊपर की पट्टी पर जाए, To main track से वापस मुख्य पट्टी पर।|To overlay lifts the clip to its own strip and To main track returns it.
overlay-transform|जगह, आकार और घुमाव ठीक उतना ही बदले जितना अंक दिखाए।|Position, size and rotation match the numbers shown.
arrange-layers|जो परत ऊपर रखें वही preview में सबसे ऊपर दिखे।|The layer you move to the top is on top in the preview.
overlay-opacity|0% पर ग़ायब, 50% पर आधा पारदर्शी, 100% पर पूरा।|Invisible at 0%, half see-through at 50%, solid at 100%.
overlay-mask|सिर्फ़ चुने आकार का हिस्सा दिखे, Feather से किनारा नरम हो, Invert से उलटा।|Only the chosen shape shows, Feather softens the edge, Invert flips it.
blend-mode|हर mode पर नीचे वाले video से मिलने का ढंग बदले; None पर पहले जैसा।|Each mode mixes differently with the video below; None restores it.
remove-background|इंसान साफ़ कटे, बाल और दुपट्टा न कटें, किनारे पर पुराना background न दिखे।|The person is cleanly cut out, hair and scarf intact, with no leftover background at the edges.
chroma-key|चुना रंग ग़ायब हो, इंसान पर हरा रंग न बचे।|The chosen colour disappears with no green left on the person.
overlay-crop|Overlay का सिर्फ़ चुना हिस्सा दिखे, बाक़ी जगह वही रहे।|Only the chosen part of the overlay shows and its place does not change.
overlay-replace|नई तस्वीर उसी जगह, उसी आकार और animation के साथ लगे।|The new picture keeps the same place, size and animation.
motion-tracking|Overlay चुनी हुई चीज़ के साथ-साथ चले, झटके न खाए।|The overlay follows the chosen object without jumping.
text-add|लिखा हुआ तुरंत preview में दिखे, हिंदी के अक्षर न टूटें, खिसके और बड़ा हो।|The text appears at once, Hindi letters are intact, and it can be moved and resized.
text-template|Design चाल के साथ लगे, अपने शब्द डालने पर बनावट न बिगड़े।|The design animates and keeps its layout with your own words.
text-style|चुना हुआ रूप तुरंत लगे।|The chosen look is applied at once.
text-color|रंग और gradient वही दिखे जो चुना।|The colour or gradient matches your choice.
text-border|अक्षरों के चारों ओर चुने रंग और मोटाई का किनारा बने।|A border of the chosen colour and thickness surrounds the letters.
text-background|Text के पीछे डब्बा बने, गोलाई और पारदर्शिता बदले।|A box sits behind the text; roundness and transparency change.
text-shadow|परछाईं दूरी, धुंध और कोण के हिसाब से बदले।|The shadow follows distance, blur and angle.
text-glow|अक्षरों के आसपास चमक दिखे, Strength से घटे-बढ़े।|Letters glow and Strength changes how much.
text-align|बाएँ, बीच, दाएँ सही हो; अक्षरों की दूरी और Curve काम करे।|Left, centre and right work, as do letter gap and Curve.
text-position|ऊपर, बीच, नीचे दबाने पर text वहीं जाए, screen से बाहर न निकले।|Top, middle and bottom place it correctly, never off screen.
text-font|Font बदले, download वाला font उतरकर लगे, हिंदी font में मात्राएँ सही हों।|The font changes, downloadable fonts arrive, and Hindi marks are correct.
text-art|चुनी हुई बनावट अक्षरों पर दिखे।|The chosen art style shows on the letters.
text-animation|In, Out और Loop तीनों चलें, timeline पर सही समय पर।|In, Out and Loop all play at the right time.
text-behind|Text इंसान के पीछे जाए, किनारे साफ़ रहें।|The text goes behind the person with clean edges.
text-captions|बोली के हिसाब से captions बनें, समय मिले, और बदले जा सकें।|Captions match the speech and timing, and can be edited.
smart|एक दबाव में रोशनी और रंग सुधरें, तस्वीर बनावटी न लगे।|One tap improves light and colour without looking fake.
brightness|दाएँ-बाएँ से पूरी तस्वीर उजली या गहरी हो, 0 पर पहले जैसी।|The whole picture gets lighter or darker; 0 restores it.
contrast|उजले और गहरे का फ़र्क़ बढ़े या घटे।|The gap between light and dark grows or shrinks.
saturation|रंग गाढ़े या फीके हों, सबसे कम पर काला-सफ़ेद।|Colours get richer or paler, black and white at the lowest.
brilliance|छाया वाले हिस्से खुलें, आसमान सफ़ेद न हो।|Shadows open up without the sky turning white.
sharpen|किनारे तेज़ हों, सफ़ेद लकीरें न बनें।|Edges get crisper without white outlines.
clarity|बनावट उभरे, चेहरा खुरदुरा न लगे।|Texture stands out without making faces rough.
highlights|सिर्फ़ उजले हिस्से बदलें, गहरे वही रहें।|Only bright areas change.
shadows|सिर्फ़ गहरे हिस्से बदलें, उजले वही रहें।|Only dark areas change.
whites|सबसे उजला हिस्सा बदले।|The brightest areas change.
blacks|सबसे गहरा हिस्सा बदले।|The darkest areas change.
temp|एक ओर पीला-गर्म, दूसरी ओर नीला-ठंडा।|One way is warm yellow, the other cool blue.
tint|एक ओर हरा, दूसरी ओर गुलाबी।|One way is green, the other pink.
hue|सारे रंग एक साथ घूमें।|All colours shift together.
fade|काला हिस्सा धूसर और नरम हो।|Blacks turn soft and grey.
vibrance|फीके रंग खिलें, चेहरे का रंग न बिगड़े।|Dull colours lift without spoiling skin.
skin-tone|सिर्फ़ चेहरे का रंग बदले।|Only skin colour changes.
blue-tone|नीले हिस्से, जैसे आसमान, बदलें।|Blue areas such as the sky change.
vignette|किनारे गहरे हों, बीच वही रहे।|The edges darken and the centre stays.
softness|तस्वीर हल्की नरम हो, पूरी धुंधली नहीं।|The picture softens without blurring completely.
glow|उजली चीज़ों के आसपास चमक आए।|Bright things gain a glow.
film-grain|हल्के दाने दिखें और चलने पर बदलते रहें।|Light grain appears and moves during playback.
retouch|त्वचा चिकनी हो, आँखें और बाल साफ़ रहें।|Skin smooths while eyes and hair stay sharp.
hsl|सिर्फ़ चुना हुआ रंग बदले, बाक़ी वही रहें।|Only the chosen colour changes.
graphs|Point छूते ही चुना जाए, उँगली के नीचे रहे, 🗑 से हटे; रेखा के साथ तस्वीर बदले।|A point is picked on touch, stays under your finger, and 🗑 removes it; the picture follows the line.
wheels|गहरे, बीच के और उजले हिस्से अलग-अलग रंगे जाएँ।|Dark, middle and bright areas are tinted separately.
apply-all|सारी clips पर वही रंग लगे; बंद करने पर बाक़ी पहले जैसी हों।|Every clip gets the look; turning it off restores the others.
fx-filter|पूरी clip का रंग बदले, Intensity से घटे, Compare से पहले वाली दिखे।|The clip's colour changes, Intensity reduces it, and Compare shows the original.
fx-look|तस्वीर साफ़ और खिली लगे, चेहरा खुरदुरा न लगे (तब Intensity घटाएँ)।|The picture is crisp and rich; faces are not rough (lower the Intensity if so).
fx-mine|नाम देकर रखा रूप सूची में आए और दूसरे project में भी मिले।|The saved look appears in the list and in other projects.
fx-find|लिखते ही मिलते-जुलते filter आएँ; पसंद वाला 🔖 में मिले।|Matches appear as you type and bookmarks are kept under 🔖.
fx-effect|Effect तुरंत चले, अटके नहीं, export में भी वैसा ही हो।|The effect plays at once without lag, and exports the same.
fx-strip|Effect सिर्फ़ उतनी देर चले जितनी उसकी पट्टी है।|The effect lasts exactly as long as its strip.
fx-tune|हर slider से effect में साफ़ फ़र्क़ आए, Reset से पहले जैसा।|Each slider visibly changes the effect and Reset restores it.
fx-keys|दो ◆ के बीच effect धीरे-धीरे बढ़े या घटे।|The effect grows or fades smoothly between two ◆.
fx-object|Main पर सिर्फ़ मुख्य video बदले, All पर सब कुछ।|Main changes only the main video and All changes everything.
fx-colour|पट्टी जहाँ तक है वहीं तक रंग बदले, कई clips पर भी।|Colour changes only under the strip, even across clips.
anim-in|Clip चुने हुए ढंग से आए, चुनते ही चलकर दिखे।|The clip arrives in the chosen way and plays as soon as you pick it.
anim-out|Clip चुने हुए ढंग से जाए।|The clip leaves in the chosen way.
anim-combo|Clip पूरे समय हल्की चलती रहे, किनारे पर काली पट्टी न दिखे।|The clip keeps moving with no black edges.
anim-time|समय बढ़ाने पर animation धीमी, घटाने पर तेज़ हो।|Longer time slows the animation and shorter speeds it up.
anim-strips|तस्वीर पट्टियों में खुले, अंत में पूरी जुड़ी दिखे।|The picture opens in strips and ends up whole.
anim-over|Overlay का आना-जाना चले, नीचे का video वही रहे।|The overlay animates while the video below is unaffected.
anim-trans|दोनों clips का जोड़ चले, बीच में काला frame न आए।|The joint plays with no black frame.
anim-ttime|जोड़ का समय बदले, video की कुल लंबाई न बिगड़े।|The transition length changes without upsetting the total length.
key-add|दो ◆ के बीच चाल अपने आप बने; ◆ clip पर दिखे।|Movement fills in between two ◆, and the ◆ show on the clip.
key-zoom|तस्वीर धीरे-धीरे पास आए, झटका न लगे।|The picture moves closer smoothly.
key-move|Overlay पीली रेखा वाले रास्ते पर चले।|The overlay follows the yellow path.
key-fade|चीज़ धीरे-धीरे दिखे या ग़ायब हो।|It fades in or out gradually.
key-graph|हर चाल में फ़र्क़ दिखे: धीमी शुरुआत, धीमा अंत, उछाल।|Each curve feels different: slow start, slow end, bounce.
key-own|दोनों गोले उँगली से पकड़ में आएँ और रेखा के हिसाब से चाल बदले।|Both handles are easy to grab and the motion follows the line.
key-volume|आवाज़ रेखा के हिसाब से घटे-बढ़े।|The sound follows the line.
key-jump|◀ ▶ ठीक ◆ पर ले जाएँ, − ◆ हटाए, Reset सब हटाए।|◀ ▶ land exactly on each ◆, − ◆ removes it, Reset clears all.
key-speed|एक ही clip कहीं तेज़, कहीं धीमी चले; नई लंबाई सही दिखे।|One clip speeds up and slows down, with the new length shown.
snd-music|Phone के गाने दिखें, दबाने पर बजें, Add पर playhead से लगें।|Songs on the phone are listed, play on tap, and are added at the playhead.
snd-sfx|सारे समूह दिखें, हर आवाज़ तुरंत बजे, export में सुनाई दे।|Every group is shown, sounds play at once, and are heard in the export.
snd-from|चुने video की सिर्फ़ आवाज़ timeline पर लगे।|Only the sound of the chosen video is added.
snd-record|गिनती के बाद record हो, आवाज़ साफ़ और सही जगह पर लगे।|Recording starts after the count and lands clearly in the right place.
snd-speak|चुनी आवाज़ में सही उच्चारण हो, रफ़्तार बदले, Done पर timeline में लगे।|The chosen voice speaks correctly, speed works, and Done adds it.
snd-volume|आवाज़ घटे-बढ़े, Mute पर पूरी बंद हो।|The level changes and Mute silences it.
snd-fade|आवाज़ धीरे से शुरू और धीरे से ख़त्म हो।|The sound starts and ends gently.
snd-clean|शोर घटे, बोली साफ़ रहे, Compare में फ़र्क़ सुनाई दे।|Noise drops, speech stays clear, and Compare lets you hear the difference.
snd-voice|आवाज़ चुने हुए अंदाज़ में बदले, None पर असली।|The voice takes the chosen style and None restores it.
snd-extract|आवाज़ अलग पट्टी पर आए; Save to phone से file Music / JugnuClip में मिले।|The sound moves to its own track; Save to phone puts a file in Music / JugnuClip.
snd-beats|Beat गाने की ताल पर हों, clip के किनारे उन पर चिपकें।|Beats match the song and clip edges snap to them.
snd-duck|बोलते समय गाना धीमा हो, बाद में वापस तेज़।|The music drops while you speak and comes back afterwards.
"""

S = lambda hi, en, shot=None: dict(text=T(hi, en), **({"shot": shot} if shot else {}))
# naam aur jagah ki English
EN = {"पहला video": "First video",
      "बंद करके दोबारा खोलना": "Close and reopen",
      "Back बटन": "Back button",
      "✕ और Done": "✕ and Done",
      "लंबा project": "Long project",
      "भाषा": "Language",
      "बीच में फ़ोन आना": "A call in the middle",
      "Clip जोड़ना": "Add a clip",
      "Sticker जोड़ना": "Add a sticker",
      "Sticker के tool": "Sticker tools",
      "Clip पर title": "Title on a clip",
      "Clip पर Mask": "Mask on a clip",
      "Clip की Opacity": "Clip opacity",
      "Clip का background हटाना": "Remove a clip's background", "Resolution और Format": "Resolution and format",
      "Export रोकना": "Stop an export",
      "कोई भी popup": "Any panel",
      "Sticker चुनें": "Pick a sticker"}
two = lambda x: T(x, EN.get(x, x))
C = lambda id, name, where, steps, hi, en, shot=None: dict(id=id, name=two(name), where=two(where), steps=steps, expect=T(hi, en), shot=shot)
MAIN = lambda t: S(f"कुछ चुने बिना नीचे **{t}** दबाएँ।", f"With nothing selected, tap **{t}** below.")
CLIP = lambda t: S(f"Clip चुनें और नीचे **{t}** दबाएँ।", f"Pick a clip and tap **{t}** below.")
TOOL = lambda t, sh: S(f"नीचे **More tools** दबाएँ और ऊपर **{t}** चुनें।", f"Tap **More tools** below and choose **{t}** at the top.", sh)
MORE = [
 ("flow", T("पूरे रास्ते", "Whole journeys"), [
  C("flow-first", "पहला video", "Home → Export", [S("Home पर **＋** दबाएँ और video चुनें।", "Tap **＋** on Home and pick videos."), S("एक clip काटें, एक text और एक गाना जोड़ें।", "Cut a clip, add a text and a song."), S("▶ से शुरू से अंत तक देखें।", "Play it from start to end with ▶."), S("**Export** करें और gallery में बना video चलाएँ।", "**Export** and play the result in the gallery.", "q-export")], "कहीं अटके नहीं, हर बटन समझ में आए, और बना video ठीक preview जैसा हो।", "Nothing gets stuck, every button makes sense, and the result matches the preview."),
  C("flow-reopen", "बंद करके दोबारा खोलना", "Editor → Home → Project", [S("कुछ बदलाव करें, Save न दबाएँ।", "Make some changes without tapping Save."), S("App को पूरी तरह बंद करें (हाल की सूची से हटाकर)।", "Close the app completely from the recents list."), S("App खोलें और वही project खोलें।", "Open the app and the same project again.")], "सारे बदलाव वैसे ही मिलें, कोई clip काली या ग़ायब न हो।", "Every change is still there and no clip is black or missing."),
  C("flow-back", "Back बटन", "Editor", [S("कोई popup खोलकर phone का Back दबाएँ।", "Open a panel and press the phone's Back."), S("Clip चुनकर Back दबाएँ।", "Pick a clip and press Back."), S("कुछ खुला न हो तब Back दबाएँ।", "Press Back with nothing open.")], "पहले popup बंद हो, फिर चुनाव हटे, फिर editor से बाहर; काम न खोए।", "First the panel closes, then the selection clears, then the editor exits; no work is lost."),
  C("flow-cancel", "✕ और Done", "कोई भी popup", [S("Filters खोलकर कोई filter लगाएँ, फिर **✕** दबाएँ।", "Open Filters, apply one, then tap **✕**."), S("फिर से लगाकर **Done** दबाएँ।", "Apply it again and tap **Done**."), S("**↶** एक बार दबाएँ।", "Tap **↶** once.")], "✕ से सब पहले जैसा, Done से बदलाव रहे, एक ही ↶ से पूरा वापस आए।", "✕ restores everything, Done keeps it, and a single ↶ undoes it all.", "f-filter"),
  C("flow-long", "लंबा project", "Editor", [S("10 या ज़्यादा clips, 3 overlay और 5 text जोड़ें।", "Add ten or more clips, three overlays and five texts."), S("Timeline को तेज़ी से खिसकाएँ और चलाएँ।", "Scroll the timeline quickly and play.")], "Timeline अटके नहीं, preview साथ चले, app बंद न हो।", "The timeline stays smooth, the preview keeps up, and the app does not close."),
  C("flow-lang", "भाषा", "Settings → Language", [S("Settings में भाषा हिंदी करें, फिर editor खोलें।", "Set the language to Hindi, then open the editor."), S("Text, Sound और Effects के popup देखें।", "Look through the Text, Sound and Effects panels.")], "लिखाई हिंदी में हो, कहीं कटी या बटन से बाहर न हो।", "Labels are in Hindi and none are cut off or overflow a button."),
  C("flow-call", "बीच में फ़ोन आना", "Editor", [S("Video चलते समय दूसरे app पर जाएँ या फ़ोन उठाएँ।", "While playing, switch apps or answer a call."), S("वापस app में आएँ।", "Come back to the app.")], "Video रुके, लौटने पर वहीं मिले जहाँ छोड़ा था।", "The video pauses and is where you left it when you return."),
 ]),
 ("media", T("Media और project", "Media and project"), [
  C("m-add", "Clip जोड़ना", "Timeline → Add", [S("Timeline के आख़िर में **Add** दबाएँ।", "Tap **Add** at the end of the timeline."), S("**From phone** से photo और video चुनें, फिर **Done**।", "Choose photos and videos with **From phone**, then **Done**.", "q-add")], "चुनने के क्रम में timeline के अंत में लगें; photo 3 सेकंड की हो।", "They are added at the end in the order picked; photos last 3 seconds.", "q-add"),
  C("m-colour", "Colour clip", "Add → Colour clip", [S("**Add** दबाकर Black, White या अपना रंग चुनें।", "Tap **Add** and choose Black, White or your own colour.", "q-add"), S("**Done** दबाएँ।", "Tap **Done**.")], "एक रंग की clip लगे, उस पर text साफ़ दिखे।", "A plain colour clip is added and text shows clearly on it.", "q-add"),
  C("m-menu", "⋮ Menu", "Editor → ⋮", [S("ऊपर दाएँ **⋮** दबाएँ।", "Tap **⋮** at the top right."), S("Auto save, Project media, Home और New एक-एक करके देखें।", "Try Auto save, Project media, Home and New.", "q-menu")], "हर चीज़ खुले और अपना काम करे; Home पर जाने से पहले काम सहेजा जाए।", "Each item opens and works, and your work is saved before going Home.", "q-menu"),
  C("m-frame", "Save frame as photo", "⋮ → Save frame as photo", [S("Timeline को किसी पल पर रोकें।", "Rest the timeline on a moment."), S("**⋮ → Save frame as photo** दबाएँ, फिर gallery देखें।", "Tap **⋮ → Save frame as photo**, then check the gallery.", "q-menu")], "ठीक उसी पल की साफ़ तस्वीर gallery में मिले।", "A clear picture of exactly that moment is in the gallery.", "q-menu"),
  C("m-template", "Make template", "⋮ → Make template", [S("**⋮ → Make template** दबाएँ, नाम दें।", "Tap **⋮ → Make template** and name it.", "q-menu"), S("Home के Templates से उसे खोलें और अपनी photo डालें।", "Open it from Templates on Home and add your photos.")], "वही बनावट नई photo के साथ बने, पुरानी photo न रहे।", "The same design is made with the new photos and none of the old ones.", "q-menu"),
 ]),
 ("extra", T("Sticker, Draw, Captions", "Stickers, drawing, captions"), [
  C("e-sticker", "Sticker जोड़ना", "Sticker", [MAIN("Sticker"), S("Stickers, GIFs और Emoji तीनों देखें और एक-एक जोड़ें।", "Look at Stickers, GIFs and Emoji and add one from each.", "q-sticker")], "Sticker preview में आए, GIF चलता रहे, उँगली से खिसके और घूमे।", "Stickers appear, GIFs keep moving, and they can be dragged and turned.", "q-sticker"),
  C("e-sticker-tools", "Sticker के tool", "Sticker चुनें", [S("Preview में sticker छुएँ।", "Tap a sticker in the preview."), S("Transform, Animation, Opacity, Replace और Duplicate आज़माएँ।", "Try Transform, Animation, Opacity, Replace and Duplicate.", "q-sticker-tools")], "हर tool sticker पर काम करे, video पर नहीं।", "Each tool affects the sticker and not the video.", "q-sticker-tools"),
  C("e-draw", "Draw", "Draw", [MAIN("Draw"), S("उँगली से बनाएँ, रंग और Size बदलें, Eraser से मिटाएँ।", "Draw with a finger, change colour and Size, and use the Eraser.", "q-draw"), S("Shapes और Pattern भी देखें, फिर **Done**।", "Try Shapes and Pattern too, then **Done**.")], "रेखा ठीक उँगली के नीचे बने, Done के बाद timeline पर अलग पट्टी दिखे।", "The line is drawn right under your finger and gets its own strip after Done.", "q-draw"),
  C("e-captions", "Auto captions", "Captions → Auto", [MAIN("Captions"), S("भाषा चुनें और **Generate captions** दबाएँ।", "Choose a language and tap **Generate captions**.", "q-captions"), S("एक पंक्ति बदलें और Quick style लगाएँ।", "Edit one line and apply a Quick style.")], "शब्द और समय बोली से मिलें, बदली पंक्ति वैसी ही रहे।", "Words and timing match the speech and your edit is kept.", "q-captions"),
  C("e-srt", "Subtitle file", "Captions → Upload subtitles", [MAIN("Captions"), S("**Upload subtitles** से .SRT या .VTT file चुनें।", "Choose a .SRT or .VTT file with **Upload subtitles**.", "q-captions")], "File की सारी पंक्तियाँ सही समय पर लगें।", "Every line of the file lands at the right time.", "q-captions"),
  C("e-titles", "Clip पर title", "Clip → Titles", [CLIP("Titles"), S("कोई title design चुनें और अपने शब्द लिखें।", "Pick a title design and type your words.", "q-titles")], "Title उसी clip जितनी देर दिखे।", "The title lasts as long as that clip.", "q-titles"),
 ]),
 ("cliptools", T("Clip के बाक़ी tool", "More clip tools"), [
  C("k-mask", "Clip पर Mask", "Clip → Mask", [CLIP("Mask"), S("Circle, Heart और Split चुनें, फिर **Invert**।", "Choose Circle, Heart and Split, then **Invert**.", "q-clip-mask"), S("**Pen** से अपना आकार बनाएँ।", "Draw your own shape with **Pen**.")], "Video सिर्फ़ उस आकार में दिखे, बाहर background।", "The video shows only inside the shape, with the background outside.", "q-clip-mask"),
  C("k-opacity", "Clip की Opacity", "Clip → Opacity", [CLIP("Opacity"), S("50% करें।", "Set it to 50%.", "q-clip-opacity")], "Clip आधी पारदर्शी हो, पीछे background दिखे।", "The clip is half see-through with the background behind it.", "q-clip-opacity"),
  C("k-cutout", "Clip का background हटाना", "Clip → Remove background", [CLIP("Remove background"), S("**Cutout** दबाएँ और इंतज़ार करें।", "Tap **Cutout** and wait.", "q-clip-cutout"), S("**Custom** में brush से कोई हिस्सा जोड़ें या हटाएँ।", "In **Custom**, add or remove a part with the brush.")], "Progress दिखे, इंसान साफ़ कटे, brush का बदलाव लगे।", "Progress is shown, the person is cut out cleanly, and brush edits apply.", "q-clip-cutout"),
  C("k-motionblur", "Motion blur", "Clip → Motion blur", [CLIP("Motion blur"), S("Blur बढ़ाएँ और video चलाएँ।", "Raise Blur and play the video.", "q-motionblur")], "चलती चीज़ें हल्की फैली दिखें, रुकी हुई साफ़ रहें।", "Moving things smear slightly while still things stay sharp.", "q-motionblur"),
  C("k-steady", "Stabilize", "Clip → Stabilize", [CLIP("Stabilize"), S("काम पूरा होने पर हिलता हुआ video चलाएँ।", "When it finishes, play the shaky video.")], "Video कम हिले, किनारे थोड़े कटें पर काली पट्टी न आए।", "The video shakes less; the edges are trimmed slightly with no black bars.", "q-steady"),
  C("k-reframe", "Follow the face", "Clip → Reframe", [CLIP("Reframe"), S("16:9 video पर 9:16 चुनें और **Follow the face** चालू करें।", "On a 16:9 video choose 9:16 and turn on **Follow the face**.", "q-reframe")], "इंसान चलने पर भी frame के बीच में रहे।", "The person stays in frame as they move.", "q-reframe"),
 ]),
 ("moretools", T("More tools", "More tools"), [
  C("t-tracks", "Tracks", "Tracks", [MAIN("Tracks"), S("**＋ Add layer** से एक video जोड़ें, उसकी Opacity बदलें।", "Add a video with **＋ Add layer** and change its Opacity.", "q-tracks")], "हर परत अपनी पट्टी में दिखे और साथ चले।", "Each layer has its own row and they play together.", "q-tracks"),
  C("t-curves", "Curves", "More tools → Curves", [TOOL("Curves", "q-more-curves"), S("RGB रेखा खींचें, फिर Red, Green, Blue।", "Drag the RGB line, then Red, Green and Blue.")], "रेखा के साथ रंग बदलें, Reset curve से वापस हो।", "Colours follow the line and Reset curve restores them.", "q-more-curves"),
  C("t-wheels", "Color wheels", "More tools → Color wheels", [TOOL("Color wheels", "q-more-color-wheels"), S("Shadows, Midtones और Highlights के पहिये घुमाएँ।", "Move the Shadows, Midtones and Highlights wheels.")], "हर पहिया सिर्फ़ अपने हिस्से का रंग बदले।", "Each wheel tints only its own range.", "q-more-color-wheels"),
  C("t-markers", "Markers", "More tools → Markers", [TOOL("Markers", "q-more-markers"), S("**Marker at playhead** से निशान लगाएँ, नाम दें।", "Add one with **Marker at playhead** and name it.")], "निशान timeline पर ठीक उसी पल दिखे।", "The marker shows on the timeline at that exact moment.", "q-more-markers"),
  C("t-scenes", "Scene cuts", "More tools → Scene cuts", [TOOL("Scene cuts", "q-more-scene-cuts"), S("कई दृश्यों वाला video चुनकर **Find scene cuts** दबाएँ।", "Pick a video with several scenes and tap **Find scene cuts**.")], "जहाँ दृश्य बदलता है वहीं कटाव मिलें।", "Cuts are found where the scene changes.", "q-more-scene-cuts"),
  C("t-mixer", "Audio mixer", "More tools → Audio mixer", [TOOL("Audio mixer", "q-more-audio-mixer"), S("हर आवाज़ का स्तर और Solo बदलें, video चलाएँ।", "Change each level and Solo, then play the video.")], "Meter आवाज़ के साथ चलें; Solo पर सिर्फ़ वही सुनाई दे।", "Meters move with the sound and Solo plays only that track.", "q-more-audio-mixer"),
  C("t-edittext", "Edit by text", "More tools → Edit by text", [S("पहले Captions बनाएँ।", "Make captions first."), TOOL("Edit by text", "q-more-edit-by-text"), S("कोई शब्द हटाएँ और **Remove filler words** आज़माएँ।", "Delete a word and try **Remove filler words**.")], "शब्द के साथ video का वह हिस्सा भी कटे।", "The matching part of the video is cut with the word.", "q-more-edit-by-text"),
  C("t-compound", "Compound clip", "More tools → Compound clip", [TOOL("Compound clip", "q-more-compound-clip"), S("**Make compound clip** दबाएँ, फिर उसे दोबारा खोलें।", "Tap **Make compound clip**, then open it again.")], "कई clips एक बनें, खोलने पर सब अलग मिलें।", "Several clips become one and are all there when reopened.", "q-more-compound-clip"),
  C("t-multicam", "Multi-cam", "More tools → Multi-cam", [S("एक ही मौक़े के 2 से 4 video जोड़ें।", "Add two to four videos of the same event."), TOOL("Multi-cam", "q-more-multi-cam"), S("**Match by sound** दबाएँ।", "Tap **Match by sound**.")], "सारे video एक ही पल पर मिलें, angle बदलने पर आवाज़ न कटे।", "All videos line up in time and the sound does not break when switching.", "q-more-multi-cam"),
  C("t-scopes", "Video scopes", "Clip → Video scopes", [CLIP("Video scopes"), S("Histogram, RGB waveform और Vectorscope देखें।", "Look at the Histogram, RGB waveform and Vectorscope.", "q-scopes")], "चित्र video के साथ बदलें।", "The graphs change with the video.", "q-scopes"),
 ]),
 ("finish", T("Cover और Export", "Cover and export"), [
  C("x-cover", "Cover", "Timeline → Cover", [S("Timeline के शुरू में **Cover** दबाएँ।", "Tap **Cover** at the start of the timeline."), S("पट्टी से पल चुनें, या **Photo** से तस्वीर; **Text** भी जोड़ें।", "Pick a moment on the strip or a picture with **Photo**, and add **Text**.", "q-cover")], "चुनी तस्वीर cover बने, gallery में video की झलक वही दिखे।", "The chosen picture becomes the cover and the gallery thumbnail.", "q-cover"),
  C("x-export", "Export", "Export", [S("ऊपर **Export** दबाएँ, 1080P और 30 रखें।", "Tap **Export** at the top and keep 1080P and 30.", "q-export"), S("**Export Video** दबाएँ, पूरा होने दें।", "Tap **Export Video** and let it finish."), S("Gallery में video चलाएँ।", "Play it in the gallery.")], "Progress चले, video gallery में मिले और ठीक preview जैसा हो: रंग, text, आवाज़ सब।", "Progress runs, the video is in the gallery and matches the preview in colour, text and sound.", "q-export"),
  C("x-quality", "Resolution और Format", "Export", [S("720P, 4K और 60 frame rate अलग-अलग आज़माएँ।", "Try 720P, 4K and a frame rate of 60.", "q-export"), S("Format में GIF और MOV भी देखें।", "Try GIF and MOV under Format too.")], "File का आकार अनुमान के आसपास हो, हर format चले।", "File size is close to the estimate and every format plays.", "q-export"),
  C("x-stop", "Export रोकना", "Export → Cancel", [S("Export शुरू करके बीच में रोकें।", "Start an export and stop it midway."), S("फिर से Export करें।", "Export again.")], "तुरंत रुके, अधूरी file न बचे, दोबारा ठीक बने।", "It stops at once, leaves no partial file, and works the second time.", "q-export"),
 ]),
]


def main():
    g = json.load(open(ROOT + "guide.json", encoding="utf-8"))
    want = {r[0]: T(r[1], r[2]) for r in (l.split("|") for l in EXPECT.strip().split("\n"))}
    have = [i["id"] for s in g["sections"] for i in s["items"]]
    assert sorted(want) == sorted(have), f"chhoote: {set(have) - set(want)}  faaltu: {set(want) - set(have)}"
    groups = []
    for s in g["sections"]:
        if not s["items"]: continue
        groups.append(dict(id=s["id"], title=T(s["title"]["hi"], s["title"]["en"]), cases=[dict(id=i["id"], name=two(i["name"]), where=two(i["where"]), shot=i["shot"], expect=want[i["id"]], steps=[dict(text=T(x["text"]["hi"], x["text"]["en"]), shot=x.get("shot") or i["shot"], **({"mark": x["mark"]} if x.get("mark") else {})) for x in i["steps"]]) for i in s["items"]]))
    groups = [dict(id=i, title=t, cases=c) for i, t, c in MORE[:2]] + groups + [dict(id=i, title=t, cases=c) for i, t, c in MORE[2:]]
    hindi = [c["id"] for x in groups for c in x["cases"] if any("\u0900" <= ch <= "\u097f" for ch in c["name"]["en"] + c["where"]["en"])]; assert not hindi, f"English me Hindi: {hindi}"
    ids = [c["id"] for x in groups for c in x["cases"]]; assert len(ids) == len(set(ids))
    shots = {f[:-5] for f in os.listdir(ROOT + "shots")}; lost = {n for x in groups for c in x["cases"] for n in [c["shot"]] + [s.get("shot") for s in c["steps"]] if n and n not in shots}
    assert not lost, f"screen nahi: {lost}"
    used = {s["shot"] for x in groups for c in x["cases"] for s in c["steps"] if s.get("mark")}
    json.dump(dict(groups=groups, marks={k: v for k, v in g["marks"].items() if k in used}), open(ROOT + "tests.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    print(len(ids), "test,", len(groups), "hisse")


if __name__ == "__main__": main()

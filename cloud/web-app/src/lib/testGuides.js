// Admin test docs. Har guide: kya chahiye, kadam (karo + kya dikhna chahiye), do bhasha (en / hi).
const b = (en, hi) => ({ en, hi });
const step = (d, e) => ({ do: d, expect: e });

export const GUIDES = [
  {
    id: "app-share", icon: "📲",
    title: b("App share: user guide + test flow", "App share: user guide + test flow"),
    about: b("Share the app (APK) and the voice / smart-clip tools from one phone to another, only between JugnuClip apps. Follow the steps and tick each one.",
             "ऐप (APK) और आवाज़ / smart clip के औज़ार एक फ़ोन से दूसरे फ़ोन को भेजना, सिर्फ़ JugnuClip ऐप के बीच। हर कदम करो और tick लगाओ।"),
    need: b(["Two Android phones (call them A = sender, B = receiver).", "On A: the new app installed, voice tools and smart clip tools already downloaded (Setup shows them ready).", "Both phones on the same Wi-Fi, or A's hotspot turned on and B connected to it.", "B has at least 600 MB free space."],
            ["दो Android फ़ोन (A = भेजने वाला, B = लेने वाला)।", "A में: नया ऐप, और आवाज़ वाले व smart clip के औज़ार पहले से डाउनलोड (Setup में तैयार दिखें)।", "दोनों फ़ोन एक ही Wi-Fi पर, या A का hotspot चालू और B उससे जुड़ा।", "B में कम से कम 600 MB खाली जगह।"]),
    sections: [
      { title: b("Part 1 — Share the app", "भाग 1 — ऐप साझा करना"), steps: [
        step(b("On A open the app → More (⋯) → Share → “Share app”.", "A में ऐप खोलो → और (⋯) → Share → “ऐप साझा करो”।"), b("The phone's share menu opens with a file JugnuClip.apk.", "फ़ोन का share menu खुलता है, उसमें JugnuClip.apk फ़ाइल है।")),
        step(b("Send it to B (Nearby Share, Bluetooth or WhatsApp).", "B को भेजो (Nearby Share, Bluetooth या WhatsApp)।"), b("B receives JugnuClip.apk.", "B को JugnuClip.apk मिलती है।")),
        step(b("On B open the file and install. If asked, allow installs from that source.", "B में फ़ाइल खोलकर install करो। पूछे तो उस स्रोत से install की अनुमति दो।"), b("The app installs and opens. The Setup screen asks to download tools (B has none yet).", "ऐप install होकर खुलता है। Setup औज़ार डाउनलोड करने को कहता है (B में अभी कोई नहीं)।")),
      ] },
      { title: b("Part 2 — Send the tools (A → B)", "भाग 2 — औज़ार भेजना (A → B)"), steps: [
        step(b("On A: More → Share → “Send tools to another phone”.", "A में: और → Share → “दूसरे फ़ोन को औज़ार भेजो”।"), b("A short “Preparing…” and then an address like 192.168.1.5:40123, a 6-digit code, and “N files · X MB”.", "थोड़ी देर “तैयार हो रहा है…”, फिर 192.168.1.5:40123 जैसा पता, 6 अंकों का कोड और “N फ़ाइलें · X MB”।")),
        step(b("Keep A's screen open. On B: More → Share → “Receive tools from another phone”.", "A की स्क्रीन खुली रखो। B में: और → Share → “दूसरे फ़ोन से औज़ार लो”।"), b("A form with Address and 6-digit code fields; the Receive button stays disabled until both are filled.", "पता और 6 अंकों के कोड वाला फ़ॉर्म; दोनों भरने तक Receive बटन बंद रहता है।")),
        step(b("On B type A's address and code, tap Receive.", "B में A का पता और कोड भरकर Receive दबाओ।"), b("A progress bar with the file name and MB done / total.", "प्रगति पट्टी, फ़ाइल का नाम और MB पूरा / कुल दिखता है।")),
        step(b("Wait for it to finish.", "पूरा होने तक रुको।"), b("A message “Tools received (N files). Ready to use.” and the dialog closes.", "संदेश “औज़ार मिल गए (N फ़ाइलें)। इस्तेमाल को तैयार।” और dialog बंद।")),
        step(b("On B open Setup.", "B में Setup खोलो।"), b("Voice tools and smart clip tools show as ready, with no download needed.", "आवाज़ वाले और smart clip के औज़ार तैयार दिखते हैं, डाउनलोड की ज़रूरत नहीं।")),
        step(b("On B make captions on a short video, and run a Hindi-cards smart clip match.", "B में छोटे वीडियो पर captions बनाओ, और Hindi cards का smart clip match चलाओ।"), b("Both work like on A (proves the files arrived intact).", "दोनों A जैसे चलते हैं (सबूत कि फ़ाइलें सही पहुँचीं)।")),
        step(b("Send again from A to B right away.", "तुरंत A से B को दोबारा भेजो।"), b("It finishes quickly: files B already has are skipped.", "जल्दी पूरा होता है: जो फ़ाइलें B के पास हैं वे छोड़ दी जाती हैं।")),
      ] },
      { title: b("Part 3 — Things that should fail safely", "भाग 3 — जो सुरक्षित तरीक़े से fail होना चाहिए"), steps: [
        step(b("On B enter A's address with a wrong code.", "B में A का पता सही पर कोड ग़लत भरो।"), b("“Wrong code.” and nothing is copied.", "“कोड ग़लत है।” और कुछ कॉपी नहीं होता।")),
        step(b("Enter a wrong address (or A's screen closed).", "ग़लत पता भरो (या A की स्क्रीन बंद हो)।"), b("“Could not reach the other phone. Same Wi-Fi? Is its Send screen open?”", "“दूसरे फ़ोन तक नहीं पहुँचा। एक ही Wi-Fi? उसकी Send स्क्रीन खुली है?”")),
        step(b("Enter the wrong code 5 times, then the right one.", "5 बार ग़लत कोड भरो, फिर सही कोड।"), b("Even the right code is refused: A locks itself. Close and open A's Send screen to get a new code.", "सही कोड भी नहीं चलता: A ख़ुद को लॉक कर लेता है। A की Send स्क्रीन बंद करके फिर खोलो, नया कोड मिलेगा।")),
        step(b("Start a transfer, then close A's Send screen halfway.", "ट्रांसफ़र शुरू करो, बीच में A की Send स्क्रीन बंद कर दो।"), b("B shows “The connection broke. Try again.” A retry works from a fresh code.", "B पर “कनेक्शन टूट गया। फिर कोशिश करो।”। नए कोड से दोबारा कोशिश चलती है।")),
        step(b("On a phone with no tools downloaded open “Send tools”.", "जिस फ़ोन में औज़ार डाउनलोड नहीं हैं, वहाँ “औज़ार भेजो” खोलो।"), b("“Nothing to send yet: download the voice tools and smart clip tools first.”", "“भेजने को कुछ नहीं: पहले आवाज़ वाले और smart clip के औज़ार डाउनलोड करो।”")),
        step(b("Turn Wi-Fi off on A and open “Send tools”.", "A में Wi-Fi बंद करके “औज़ार भेजो” खोलो।"), b("“No Wi-Fi found. Connect to Wi-Fi (or turn on a hotspot) on both phones.”", "“Wi-Fi नहीं मिला। दोनों फ़ोन Wi-Fi से जोड़ो (या एक में hotspot चालू करो)।”")),
        step(b("Try to receive on a phone with very little free space.", "बहुत कम खाली जगह वाले फ़ोन पर receive करके देखो।"), b("“Not enough space on this phone: N MB needed.” and nothing half-written is left.", "“इस फ़ोन में जगह कम है: N MB चाहिए।” और कोई अधूरी फ़ाइल नहीं बचती।")),
      ] },
    ],
    note: b("If any step does not match, note the step and what you saw. Editor problems can be recorded with the REC button (debug build) and show up under Editor logs.",
            "कोई कदम मेल न खाए तो कदम और जो दिखा वह लिख लो। Editor की दिक़्क़त REC बटन (debug build) से रिकॉर्ड करो, वह Editor logs में दिखेगी।"),
  },
];

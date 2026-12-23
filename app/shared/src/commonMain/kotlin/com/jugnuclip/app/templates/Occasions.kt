package com.jugnuclip.app.templates

import com.jugnuclip.app.i18n.tr

/** "English|हिंदी|Hinglish" ek string me. */
internal class Words(private val all: String) {
    private val parts get() = all.split('|')
    fun get() = parts.let { tr(it[0], it[1], it[2]) }
    fun has(query: String) = all.contains(query, ignoreCase = true)
}

internal enum class TemplateGroup(val title: Words) {
    FEST(Words("Festivals|त्योहार|Tyohar")), FAMILY(Words("Family & joy|परिवार व खुशी|Parivaar aur khushi")),
    SHOP(Words("Shop & business|दुकान व व्यापार|Dukaan aur business")), SOCIAL(Words("YouTube & reels|YouTube व reel|YouTube aur reel")),
    TRAVEL(Words("Travel & vlog|घूमना व vlog|Ghoomna aur vlog")), WISH(Words("Wishes & status|शुभकामना व status|Shubhkamna aur status")),
    LEARN(Words("Study & health|पढ़ाई व सेहत|Padhai aur sehat")),
}

/** Ek mauka: heading, neeche ki line, aakhri clip ki line aur us par jachne wala sticker. */
internal class Occasion(val id: String, val group: TemplateGroup, val icon: String, val sticker: String, val head: Words, val sub: Words, val end: Words)

private fun o(group: TemplateGroup, id: String, icon: String, sticker: String, head: String, sub: String, end: String) =
    Occasion(id, group, icon, sticker, Words(head), Words(sub), Words(end))

internal val OCCASIONS: List<Occasion> = with(TemplateGroup.FEST) { listOf(
    o(this, "diwali", "🪔", "diwali", "Happy Diwali|शुभ दीपावली|Shubh Deepawali", "Light, joy and sweets|रोशनी, खुशी और मिठास|Roshni, khushi aur mithaas", "Warm wishes to you|आपको ढेरों शुभकामनाएँ|Aapko dheron shubhkamnayein"),
    o(this, "holi", "🎨", "party", "Happy Holi|होली है!|Holi hai!", "Colours of joy|खुशियों के रंग|Khushiyon ke rang", "Stay colourful|रंगों में रंगे रहो|Rangon mein range raho"),
    o(this, "chhath", "🌅", "sparkles", "Chhath Puja|छठ महापर्व|Chhath Mahaparv", "Offering to the rising sun|उगते सूरज को अर्घ्य|Ugte sooraj ko arghya", "Jai Chhathi Maiya|जय छठी मइया|Jai Chhathi Maiya"),
    o(this, "dussehra", "🏹", "fire", "Happy Dussehra|शुभ दशहरा|Shubh Dussehra", "Good wins over evil|बुराई पर अच्छाई की जीत|Burai par achchhai ki jeet", "Jai Shri Ram|जय श्री राम|Jai Shri Ram"),
    o(this, "navratri", "🔱", "sparkles", "Happy Navratri|शुभ नवरात्रि|Shubh Navratri", "Nine nights of devotion|भक्ति की नौ रातें|Bhakti ki nau raatein", "Jai Mata Di|जय माता दी|Jai Mata Di"),
    o(this, "ganesh", "🐘", "namaste", "Ganesh Chaturthi|गणेश चतुर्थी|Ganesh Chaturthi", "Welcome Bappa home|घर पधारे बप्पा|Ghar padhare Bappa", "Ganpati Bappa Morya|गणपति बप्पा मोरया|Ganpati Bappa Morya"),
    o(this, "janmashtami", "🦚", "sparkles", "Happy Janmashtami|जन्माष्टमी की बधाई|Janmashtami ki badhai", "Little Krishna arrives|नंद के घर आनंद|Nand ke ghar anand", "Jai Shri Krishna|जय श्री कृष्ण|Jai Shri Krishna"),
    o(this, "rakhi", "🎀", "heartbeat", "Happy Raksha Bandhan|रक्षाबंधन की बधाई|Raksha Bandhan ki badhai", "A thread of love|प्यार का धागा|Pyaar ka dhaaga", "Forever together|हमेशा साथ|Hamesha saath"),
    o(this, "eid", "🌙", "sparkles", "Eid Mubarak|ईद मुबारक|Eid Mubarak", "Joy and sweet sewai|खुशियाँ और सेवइयाँ|Khushiyan aur sewaiyan", "Stay blessed|सलामत रहो|Salamat raho"),
    o(this, "christmas", "🎄", "star_big", "Merry Christmas|क्रिसमस की बधाई|Merry Christmas", "Gifts and happiness|तोहफ़े और खुशियाँ|Tohfe aur khushiyan", "Season of joy|खुशियों का मौसम|Khushiyon ka mausam"),
    o(this, "newyear", "🎆", "newyear", "Happy New Year|नया साल मुबारक|Naya saal mubarak", "New dreams, new start|नए सपने, नई शुरुआत|Naye sapne, nayi shuruaat", "Have a great year|साल शानदार रहे|Saal shaandaar rahe"),
    o(this, "sankranti", "🪁", "sparkles", "Makar Sankranti|मकर संक्रांति|Makar Sankranti", "Kites in the sky|आसमान में पतंगें|Aasmaan mein patangein", "Til, gud and joy|तिल-गुड़ और मिठास|Til-gud aur mithaas"),
    o(this, "independence", "🇮🇳", "star_big", "Independence Day|स्वतंत्रता दिवस|Swatantrata Diwas", "Proud of our flag|तिरंगा हमारी शान|Tiranga hamari shaan", "Jai Hind|जय हिंद|Jai Hind"),
    o(this, "republic", "🇮🇳", "star_big", "Republic Day|गणतंत्र दिवस|Gantantra Diwas", "One nation, one pride|एक देश, एक शान|Ek desh, ek shaan", "Jai Bharat|जय भारत|Jai Bharat"),
) } + with(TemplateGroup.FAMILY) { listOf(
    o(this, "birthday", "🎂", "birthday", "Happy Birthday|जन्मदिन मुबारक|Janamdin mubarak", "Today is your day|आज का दिन आपका|Aaj ka din aapka", "Stay happy always|सदा खुश रहो|Sada khush raho"),
    o(this, "wedding", "💍", "heartbeat", "Wedding Day|शुभ विवाह|Shubh Vivah", "Two hearts, one journey|दो दिल, एक सफ़र|Do dil, ek safar", "Blessings to the couple|जोड़ी सलामत रहे|Jodi salamat rahe"),
    o(this, "engagement", "💞", "love", "We are engaged|हमारी सगाई|Hamari sagai", "A promise for life|उम्र भर का वादा|Umar bhar ka vaada", "Save the date|तारीख याद रखें|Tareekh yaad rakhein"),
    o(this, "anniversary", "💐", "heartbeat", "Happy Anniversary|सालगिरह मुबारक|Saalgirah mubarak", "Years of togetherness|साथ के खूबसूरत साल|Saath ke khoobsurat saal", "Stay this way forever|यूँ ही साथ रहें|Yun hi saath rahein"),
    o(this, "newhome", "🏠", "namaste", "Griha Pravesh|गृह प्रवेश|Griha Pravesh", "Our new home|हमारा नया घर|Hamara naya ghar", "Do visit us|ज़रूर पधारें|Zaroor padhaarein"),
    o(this, "newbaby", "👶", "love", "Welcome, little one|नन्हा मेहमान आया|Nanha mehmaan aaya", "Our family grew|घर में खुशियाँ आईं|Ghar mein khushiyan aayin", "Send your blessings|आशीर्वाद दीजिए|Aashirwaad dijiye"),
    o(this, "mother", "🤱", "love", "Happy Mother's Day|माँ, आपको प्रणाम|Maa, aapko pranaam", "Home is where Mum is|माँ है तो घर है|Maa hai to ghar hai", "Love you, Mum|सबसे प्यारी माँ|Sabse pyaari Maa"),
    o(this, "friends", "🤝", "party", "Friendship Goals|यारी ज़िंदाबाद|Yaari zindabad", "Same gang, same fun|वही यार, वही मस्ती|Wahi yaar, wahi masti", "Send to your friend|अपने दोस्त को भेजो|Apne dost ko bhejo"),
) } + with(TemplateGroup.SHOP) { listOf(
    o(this, "sale", "🏷", "fire", "Big Sale|महा सेल|Maha Sale", "Best prices this week|इस हफ़्ते सबसे सस्ता|Is hafte sabse sasta", "Visit today|आज ही आइए|Aaj hi aaiye"),
    o(this, "opening", "🎊", "party", "Grand Opening|भव्य शुभारंभ|Bhavya shubharambh", "Our new shop is open|नई दुकान खुल गई|Nayi dukaan khul gayi", "Come with family|परिवार के साथ आइए|Parivaar ke saath aaiye"),
    o(this, "arrival", "🛍", "sparkles", "New Arrivals|नया स्टॉक आ गया|Naya stock aa gaya", "Fresh designs inside|नए डिज़ाइन देखें|Naye design dekhein", "Order now|अभी ऑर्डर करें|Abhi order karein"),
    o(this, "menu", "🍛", "fire", "Today's Special|आज का खास|Aaj ka khaas", "Hot and fresh|गरमा-गरम और ताज़ा|Garma-garam aur taaza", "Taste it once|एक बार चखिए|Ek baar chakhiye"),
    o(this, "offer", "🎁", "star_big", "Festival Offer|त्योहार ऑफ़र|Tyohar offer", "Limited time only|सीमित समय के लिए|Seemit samay ke liye", "Hurry up|जल्दी कीजिए|Jaldi kijiye"),
    o(this, "booking", "📅", "bell", "Booking Open|बुकिंग चालू है|Booking chalu hai", "Reserve your date|अपनी तारीख पक्की करें|Apni tareekh pakki karein", "Message us|हमें संदेश भेजें|Humein message karein"),
) } + with(TemplateGroup.SOCIAL) { listOf(
    o(this, "intro", "▶", "wow", "Welcome to my channel|मेरे चैनल में स्वागत है|Mere channel mein swagat hai", "New video every week|हर हफ़्ते नया वीडियो|Har hafte naya video", "Let's begin|चलिए शुरू करते हैं|Chaliye shuru karte hain"),
    o(this, "outro", "🔔", "subscribe", "Thanks for watching|देखने के लिए धन्यवाद|Dekhne ke liye dhanyavaad", "Like, share, subscribe|लाइक, शेयर, सब्सक्राइब|Like, share, subscribe", "See you next time|अगले वीडियो में मिलते हैं|Agle video mein milte hain"),
    o(this, "hook", "🪝", "surprised", "Wait till the end|आख़िर तक देखना|Aakhir tak dekhna", "You won't believe this|यक़ीन नहीं होगा|Yakeen nahi hoga", "Did you see that?|देखा आपने?|Dekha aapne?"),
    o(this, "bts", "🎬", "cool", "Behind the Scenes|पर्दे के पीछे|Parde ke peeche", "How we made it|कैसे बना ये|Kaise bana ye", "Full team effort|पूरी टीम की मेहनत|Poori team ki mehnat"),
    o(this, "howto", "💡", "think", "How to do it|ऐसे करें|Aise karein", "Easy step by step|आसान तरीका|Aasaan tareeka", "Save for later|बाद के लिए सेव करें|Baad ke liye save karein"),
) } + with(TemplateGroup.TRAVEL) { listOf(
    o(this, "travel", "✈", "sparkles", "Travel Diary|सफ़र की डायरी|Safar ki diary", "New places, new stories|नई जगह, नई कहानी|Nayi jagah, nayi kahani", "Next stop soon|अगला पड़ाव जल्द|Agla padaav jald"),
    o(this, "village", "🌾", "sparkles", "Village Life|गाँव की ज़िंदगी|Gaon ki zindagi", "Simple and beautiful|सादी और सुंदर|Saadi aur sundar", "Our soil, our home|अपनी मिट्टी, अपना घर|Apni mitti, apna ghar"),
    o(this, "foodvlog", "🥟", "wow", "Street Food Trail|देसी स्वाद का सफ़र|Desi swaad ka safar", "Full taste, low price|कम दाम, पूरा स्वाद|Kam daam, poora swaad", "Which is your favourite?|आपको क्या पसंद है?|Aapko kya pasand hai?"),
    o(this, "dayvlog", "📹", "smile", "A Day With Me|मेरा एक दिन|Mera ek din", "Morning to night|सुबह से रात तक|Subah se raat tak", "That was my day|बस ऐसा रहा दिन|Bas aisa raha din"),
) } + with(TemplateGroup.WISH) { listOf(
    o(this, "morning", "☀", "morning", "Good Morning|सुप्रभात|Suprabhat", "Have a lovely day|आपका दिन शुभ हो|Aapka din shubh ho", "Keep smiling|मुस्कुराते रहिए|Muskurate rahiye"),
    o(this, "night", "🌜", "sleep", "Good Night|शुभ रात्रि|Shubh ratri", "Sweet dreams|मीठे सपने|Meethe sapne", "See you tomorrow|कल मिलते हैं|Kal milte hain"),
    o(this, "motivation", "🔥", "fire", "Never Give Up|हार मत मानो|Haar mat maano", "Hard work pays off|मेहनत रंग लाती है|Mehnat rang laati hai", "Start today|आज से शुरू करो|Aaj se shuru karo"),
    o(this, "thanks", "🙏", "thanks", "Thank You|दिल से धन्यवाद|Dil se dhanyavaad", "You made it special|आपने खास बना दिया|Aapne khaas bana diya", "Stay connected|जुड़े रहिए|Jude rahiye"),
    o(this, "congrats", "👏", "confetti", "Congratulations|बहुत-बहुत बधाई|Bahut bahut badhai", "Well deserved|आपने कमाल कर दिया|Aapne kamaal kar diya", "Keep shining|यूँ ही चमकते रहो|Yun hi chamakte raho"),
) } + with(TemplateGroup.LEARN) { listOf(
    o(this, "result", "🏆", "crown", "Top Result|शानदार नतीजा|Shaandaar natija", "Hard work won|मेहनत सफल हुई|Mehnat safal hui", "Proud moment|गर्व का पल|Garv ka pal"),
    o(this, "fitness", "💪", "fire", "Fitness Journey|फ़िटनेस का सफ़र|Fitness ka safar", "One more try|एक और कोशिश|Ek aur koshish", "Stay fit|स्वस्थ रहो|Swasth raho"),
    o(this, "school", "🎒", "clap", "Annual Function|वार्षिक उत्सव|Vaarshik utsav", "Our little stars|हमारे नन्हे सितारे|Hamare nanhe sitare", "Memories to keep|हमेशा की यादें|Hamesha ki yaadein"),
) }

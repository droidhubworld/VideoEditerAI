package org.droidhubworld.timeline.model

/** Text template: kai panktiyan, unki sajavat aur harkat. `y` = beech kahan (frame ka hissa). `main` = wo pankti jisme user pehle likhta hai. */
class TextTemplate(val id: String, val name: String, val groups: List<String>, val y: Double, val lines: List<Row>) {
    /** `dx`, `dy` = template ke beech se doori (render px). */
    class Row(val item: TextItem, val dx: Double, val dy: Double)
    val main = lines.indices.maxByOrNull { lines[it].item.size } ?: 0
    /** Kaunsa template hai, shabd / jagah / naap badalne par bhi. */
    val mark = mark(lines.map { it.item })
    /** Timeline ke liye panktiyan, apni jagah par. */
    fun items(format: String): List<TextItem> { val w = TextRich.wide(format); val h = TextRich.high(format); val mid = if (FrameSize.ratio(format) > 1 && y > .7) .82 else y
        return lines.map { r -> r.item.styled { it.copy(x = r4(.5 + r.dx / w), y = r4(mid + r.dy / h)) } } }
    companion object { fun mark(items: List<TextItem>) = items.joinToString("/") { t -> t.style.let { l -> listOf(t.anim, l.font, l.art, l.deco, l.loop, l.wait, l.hold, l.gap, l.second).joinToString(";") } } }
    private fun r4(v: Double) = kotlin.math.round(v * 10000) / 10000
    /** Sab kuch aa chukne ka samay. */
    val ready get() = lines.maxOf { r -> r.item.style.let { l -> maxOf(l.wait + (l.inSeconds.takeIf { it > 0 } ?: TextRich.inSeconds(r.item.anim)), TextDeco.ready(l.deco).toDouble()) } }
}

/**
 * Template tab ki soochi (user ki 29 disambar wali recordings ke samooh). Naya template = ek `t(...)`; sajavat ki bhasha `TextDeco`, akshar `TextArt`.
 * Kisi brand, film ya game ka naam / nishaan nahi: milta-julta apna roop.
 */
object TextTemplates {
    /** Kram `Prop.TEMPLATE_NAMES` jaisa. */
    val GROUPS = listOf("Tr", "Ba", "Ti", "Su", "Lo", "So", "In", "Fe", "Xm", "Lv", "Vl", "Ta", "Nw", "Pr", "Sp", "Ne", "Co", "Ci", "Re", "Gl", "Te", "Mu", "Ga", "Ho", "Bi", "Aw", "Ca", "Me", "Fo", "Bu", "Ed", "Qu")
    private fun a(id: Int) = ARTS.getValue(id)
    private val ARTS by lazy { TextArts.ALL.associate { it.id to it.art } }

    private fun l(text: String, size: Int, y: Int = 0, x: Int = 0, hold: Int = 0, font: String = "montserrat", color: String = "#FFFFFF", art: String = "", deco: String = "", anim: String = "fade", secs: Double = 0.0, wait: Double = 0.0, out: String = "fade", loop: String = "",
        case: Int = 0, gap: Double = 0.0, turn: Double = 0.0, arc: Double = 0.0, bold: Boolean = true, italic: Boolean = false, shade: Boolean = false, second: String = "", row: Double = 0.0) =
        TextTemplate.Row(TextItem(text, color, anim, size, look = TextLook(font, bold, italic, align = hold, case = case, second = second, shade = if (shade) TextShade() else null, turn = turn, inSeconds = secs, out = out, loop = loop, arc = arc, gap = gap, row = row, art = art, deco = deco, wait = wait, hold = hold).write()), x.toDouble(), y.toDouble())
    private fun t(id: String, name: String, groups: String, vararg lines: TextTemplate.Row, y: Double = .5) = TextTemplate(id, name, groups.split(' '), y, lines.toList())
    private const val LOW = .8

    val ALL: List<TextTemplate> by lazy { trending + subtitles + lower + social + india + festive + love + life + news + sale + play + light + film + work }
    fun of(group: Int) = GROUPS[group].let { g -> ALL.filter { g in it.groups } }
    private val STOCK by lazy { ALL.flatMap { it.lines.map { r -> r.item.text } }.toSet() }
    /** In panktiyon par kaunsa template laga hai. */
    fun worn(items: List<TextItem>): TextTemplate? = if (items.isEmpty()) null else TextTemplate.mark(items).let { m -> ALL.firstOrNull { it.mark == m } }
    /** Template ka apna namuna shabd (user ka likha nahi). */
    fun stock(text: String) = text in STOCK

    private val trending get() = listOf(
        t("weekly", "Weekly Vlog", "Tr Vl Ti", l("Weekly Vlog", 124, font = "yatra", color = "#111111", deco = "b,FFFFFF,1,0,260,160,260,160", anim = "wipe", wait = .25)),
        t("headline", "Today's Headline", "Tr Nw Ti", l("TODAY'S", 104, -66, font = "bebas", color = "#D81E2C", deco = "r,FFFFFF,1,0,240,140,240,120", anim = "rise", wait = .25), l("HEADLINES", 104, 66, font = "bebas", deco = "r,D81E2C,2,.15,240,140,240,120", anim = "rise", wait = .4)),
        t("corners", "Corner Frame", "Tr Ti Ba", l("YOUR TITLE", 96, deco = "c,3A7AFF,5,0,320,300,320,300,45,420", anim = "l_track", wait = .2)),
        t("loveword", "Love The Words", "Tr Ti Qu", l("LOVE", 190, -190, -330, -1, anim = "rise"), l("THE", 190, 0, -330, -1, anim = "rise", wait = .2), l("WORDS.", 190, 190, -330, -1, color = "#F4F01E", anim = "rise", wait = .4)),
        t("enjoy", "Enjoy Today", "Tr Ti", l("ENJOY OUTSIDE", 76, -112, anim = "l_down"), l("TODAY", 210, 30, font = "rozha", color = "#FFE01E", anim = "l_drop", wait = .25)),
        t("inktitle", "Ink Title", "Tr Ti", l("INK TITLE", 130, color = "#111111", italic = true, deco = "b,FFFFFF,3,0,420,190,420,190", anim = "zin", wait = .3)),
        t("watercolor", "Watercolor", "Tr Ti Fo", l("Watercolor", 128, font = "yatra", color = "#2A1200", deco = "b,FF8A2A-FFB45A,1,0,260,170,260,170", anim = "wipe", wait = .3)),
        t("aqua", "Aqua Ink", "Ti Ta", l("Aesthetic Ink", 112, font = "yatra", deco = "b,2EA86A-6AD09A,2,0,260,170,260,170", anim = "wiper", wait = .3)),
        t("thanks", "Thanks Banner", "Tr Vl Ti", l("THANKS", 150, -66, font = "bebas", color = "#111111", turn = -5.0, deco = "s,FFFFFF,1,0,260,120,260,90,160", anim = "rise", wait = .2), l("FOR WATCHING", 66, 58, font = "montserrat", turn = -5.0, anim = "l_left", wait = .5)),
        t("goodthings", "Good Things", "Tr Ti Ba", l("GOOD", 170, -92, anim = "l_up"), l("THINGS", 170, 78, anim = "l_down", wait = .15), l("are coming", 58, 188, font = "yatra", color = "#FFD60A", anim = "wipe", wait = .7)),
        t("theend", "The End", "Tr Vl Ci", l("THE END", 200, font = "bebas", color = "#FF1ED8", anim = "slam"), l("by your name", 64, 128, font = "yatra", turn = -4.0, anim = "wipe", wait = .5)),
        t("carnival", "Carnival Night", "Tr Pr", l("CARNIVAL", 150, -72, font = "montserrat", color = "#FFD21E", italic = true, turn = -4.0, anim = "l_pop"), l("NIGHT", 150, 78, color = "#FFD21E", italic = true, turn = -4.0, anim = "l_pop", wait = .3)),
        t("dailyvlog", "Daily Vlog", "Tr Vl", l("DAILY", 190, -98, font = "yatra", turn = -3.0, anim = "l_drop"), l("VLOG", 190, 88, font = "yatra", turn = 3.0, anim = "l_drop", wait = .25), l("@yourname", 50, 214, anim = "fade", wait = .9)),
        t("dailylife", "Daily Life", "Vl Ti", l("DAILY", 180, -106, -300, -1, anim = "rise"), l("LIFE", 180, 52, -300, -1, anim = "rise", wait = .2), l("MY NEW LIFE IS COMING", 40, 176, -300, -1, color = "#111111", deco = "r,FFE01E,1,.35,200,240,200,200", anim = "fade", wait = .6)),
        t("simple", "Simple", "Ba Ti", l("Simple", 170, -20, font = "playfair", italic = true, anim = "l_fade"), l("Make things simple and beautiful", 42, 98, bold = false, anim = "up", wait = .5)),
        t("moment", "Moment", "Ba Ti", l("MOMENT", 160, font = "playfair", gap = .06, anim = "l_track"), l("THE LITTLE THINGS", 38, 112, bold = false, gap = .3, anim = "fade", wait = .6)),
        t("linesides", "Two Lines", "Ba Ti", l("YOUR TITLE", 96, deco = "v,FFFFFF,3,0,260,24,160,160/u,FFFFFF,3,0,260,24,160,160", anim = "rise", wait = .3)),
        t("frametitle", "Frame Title", "Ba Ti", l("FRAME OPENER", 72, gap = .1, deco = "f,FFFFFF,3,0,420,420,420,420,55", anim = "l_track", wait = .3)),
        t("bluebox", "Blue Box", "Ba Ti", l("YOUR", 170, -88, deco = "", anim = "rise", wait = .25), l("TITLE", 170, 78, deco = "r,1E3ACF,4,0,300,1240,300,330", anim = "rise", wait = .4)).let(::under),
        t("pillwhite", "White Pill", "Ba Ti Ca", l("YOUR TITLE", 96, color = "#111111", deco = "r,FFFFFF,3,0,520,330,520,330,900", anim = "zout", wait = .25)),
        t("underline", "Underline", "Ba Ti", l("Underline", 120, deco = "u,FFD60A,1,.3,180,90,60,60", anim = "l_up")),
        t("quotebox", "Quote Title", "Ba Qu", l("QUOTE\nTITLE", 130, anim = "rise", wait = .3, deco = "f,FFFFFF,6,0,360,300,360,300,34/k,FFFFFF,5,.3,13,0,520,-330,-560")),
        t("teal", "Ending Bar", "Ba Ti", l("ENDING\nTITLE", 130, deco = "r,12A09A,1,0,900,200,900,200", anim = "l_left", wait = .2)),
        t("weeklylife", "Weekly Life", "Ti Vl", l("WEEKLY", 140, 0, 120, 1, anim = "l_left"), l("life", 180, 6, 130, -1, font = "yatra", color = "#F03AC0", anim = "wipe", wait = .5)),
        t("newlife", "New Records", "Ti", l("NEW LIFE", 140, -70, font = "playfair", italic = true, color = "#E8F27A", anim = "l_fade"), l("RECORDS", 150, 74, font = "playfair", anim = "l_track", wait = .3)),
        t("bigvlog", "#Vlog", "Vl So", l("#VLOG", 230, anim = "slam")),
        t("slidein", "Slide In", "Ba", l("Slide In", 150, anim = "fl")), t("dropin", "Drop", "Ba", l("DROP", 180, anim = "l_drop")), t("popin", "Pop", "Ba", l("POP", 190, anim = "l_pop")),
        t("zoomin", "Zoom", "Ba", l("ZOOM", 180, anim = "zin")), t("flipin", "Flip", "Ba", l("FLIP", 180, font = "playfair", anim = "l_flip")), t("spinin", "Spin In", "Ba", l("Spin In", 160, anim = "l_spin")),
        t("wavy", "Wavy", "Ba Mu", l("Wavy Text", 150, anim = "l_fade", loop = "l_wave")), t("jumping", "Jumping", "Ba Co", l("JUMPING", 150, anim = "l_up", loop = "l_jump")), t("heartbeat", "Heart Beat", "Ba Lv", l("Heart Beat", 140, anim = "fade", loop = "heart")),
        t("shaky", "Shake It Up", "Ba Mu", l("SHAKE IT UP", 130, font = "bebas", anim = "slam", loop = "jitter")), t("blurdrop", "Blur Drop", "Ba", l("Blur Drop", 150, anim = "blur")), t("stretchy", "Stretch", "Ba", l("STRETCH", 160, anim = "stretch", out = "stretch")),
        t("typing", "Typing Title", "Ba Ti", l("Typing Title.", 120, anim = "type")), t("typingbox", "Typing Box", "Ba Ti", l("TYPING TITLE", 96, color = "#111111", deco = "r,FFFFFF,1,0,240,220,240,220", anim = "type", wait = .2)), t("swinging", "Swing", "Ba", l("Swing", 180, font = "yatra", anim = "l_swing")),
    )

    /** Pankti 2 ka dabba pankti 1 ke bhi peechhe: sajavat wali pankti pehle bane. */
    private fun under(t: TextTemplate) = TextTemplate(t.id, t.name, t.groups, t.y, t.lines.sortedByDescending { it.item.style.deco.length })

    private val subtitles get() = listOf(
        t("sub1", "Subtitle Plain", "Su", l("This is a subtitle line,\nwrite your words here", 56, bold = false, font = "hind", shade = true), y = LOW),
        t("sub2", "Subtitle Bar", "Su", l("This is a subtitle line,\nwrite your words here", 52, font = "hind", deco = "r,000000,6,0,300,200,300,200"), y = LOW),
        t("sub3", "Subtitle Yellow", "Su", l("This is a subtitle line,\nwrite your words here", 56, font = "hind", color = "#FFE81E", shade = true, anim = "w_fade"), y = LOW),
        t("sub4", "Subtitle Outline", "Su", l("Write your words here", 72, font = "montserrat", art = "s70,000000/f0,FFFFFF", anim = "w_pop"), y = LOW),
        t("sub5", "Subtitle Yellow Pop", "Su Tr", l("WRITE YOUR WORDS", 84, font = "montserrat", art = "s80,000000/f0,FFE01E", anim = "w_pop"), y = LOW),
        t("sub6", "Subtitle White Box", "Su", l("Write your words here", 58, color = "#111111", font = "hind", deco = "r,FFFFFF,1,0,320,240,320,240,200", anim = "w_fade", wait = .2), y = LOW),
        t("sub7", "Karaoke Line", "Su Mu", l("Sing along with me", 72, font = "hind", art = "s60,1A0A3A/f0,FF6AD0-FFD23A", anim = "wipe", secs = 1.6), y = LOW),
        t("sub8", "Word By Word", "Su", l("One word at a time", 84, anim = "w_up", secs = 1.4, shade = true), y = LOW),
        t("sub9", "Subtitle Green", "Su", l("WRITE YOUR WORDS", 80, art = "s76,0A2A0E/f0,5AF06A", anim = "l_pop"), y = LOW),
        t("sub10", "Two Tone", "Su", l("your small line", 48, -62, bold = false, shade = true), l("YOUR BIG WORDS", 92, 20, art = "s56,000000/f0,FFFFFF-FFC21E", anim = "w_pop", wait = .2), y = LOW),
    )

    private val lower get() = listOf(
        t("low1", "Lower Bar", "Lo Bu", l("YOUR NAME", 76, 0, -430, -1, font = "montserrat", deco = "r,1E3ACF,1,0,300,300,420,300/w,FFD21E,4,.1,300,90,300,300", anim = "rise", wait = .3), l("What you do", 46, 92, -430, -1, bold = false, color = "#111111", deco = "r,FFFFFF,1,.2,490,240,420,240", anim = "fade", wait = .5), y = LOW),
        t("low2", "Side Line", "Lo Ba", l("YOUR TITLE HERE", 72, 0, -400, -1, deco = "w,FFD60A,4,0,280,90,160,1100", anim = "l_left", wait = .2), l("Write a small line about it", 44, 80, -400, -1, bold = false, anim = "up", wait = .5), y = LOW),
        t("low3", "Slant Bar", "Lo Sp Ga", l("LOWER THIRD", 78, 0, -400, -1, font = "teko", italic = true, deco = "s,2A3AE8-6A1EE8,1,0,460,260,520,220,320", anim = "l_left", wait = .25), l("your text here", 46, 84, -360, -1, font = "teko", color = "#111111", deco = "s,FFFFFF,1,.18,360,240,460,200,280", anim = "fade", wait = .5), y = LOW),
        t("low4", "Brush Name", "Lo Vl", l("Your Name", 92, 0, font = "yatra", deco = "b,E8283C,1,0,360,200,360,200", anim = "wipe", wait = .3), y = LOW),
        t("low5", "Clean White", "Lo Bu", l("Your Name", 70, -40, -420, -1, color = "#111111", deco = "r,FFFFFF,1,0,340,340,380,1100", anim = "rise", wait = .3), l("Job title / place", 42, 36, -420, -1, bold = false, color = "#4A4A4A", anim = "rise", wait = .5), y = LOW),
        t("low6", "Double Line", "Lo Ba", l("YOUR TITLE", 80, deco = "v,FF5A3A,3,0,220,60,0,0/u,FF5A3A,3,0,220,60,0,0", anim = "l_track", wait = .25), l("subtitle goes here", 42, 104, bold = false, anim = "fade", wait = .6), y = LOW),
        t("low7", "Glass Bar", "Lo Te", l("YOUR TITLE HERE", 68, gap = .04, deco = "r,1A2A3A,3,0,420,340,420,340,180/f,5AE0F0,6,.3,420,340,420,340,26,180", anim = "l_shuffle", wait = .3), y = LOW),
        t("low8", "Ribbon", "Lo Fe", l("Your Name Here", 74, font = "rozha", deco = "z,B81E3A,3,0,260,260,260,260", anim = "zout", wait = .3), y = LOW),
        t("low9", "Pink Pill", "Lo Lv", l("Hello Name", 70, deco = "r,hFF5A9A-FF9A5A,3,0,1100,320,500,320,900/k,FFFFFF,5,.4,1,0,620,-580,0", anim = "l_pop", wait = .3), y = LOW),
        t("low10", "Corner Name", "Lo", l("FIRST LAST", 82, 0, -420, -1, font = "bebas", gap = .04, anim = "rise"), l("CREATOR", 46, 74, -420, -1, font = "bebas", color = "#FFD21E", gap = .2, anim = "l_fade", wait = .35, deco = "u,FFD21E,1,.3,200,70,0,0"), y = LOW),
        t("low11", "Green Tag", "Lo Fo", l("Fresh and Tasty", 70, font = "yatra", deco = "r,2E8A3A,5,0,1050,320,460,320,900/k,C8F07A,5,.35,12,0,640,-560,-40", anim = "l_up", wait = .3), y = LOW),
        t("low12", "Two Blocks", "Lo Nw", l("LIVE", 64, 0, -400, -1, deco = "r,E8202E,1,0,260,300,240,300", anim = "fade", wait = .15, loop = "blink"), l("YOUR TITLE HERE", 64, 0, -170, -1, color = "#111111", deco = "r,FFFFFF,1,.15,240,300,320,300", anim = "rise", wait = .4), y = LOW),
    )

    private val social get() = listOf(
        t("sosub", "Subscribe", "So Tr", l("SUBSCRIBE", 86, deco = "r,E8202E,5,0,420,360,1150,360,220/k,FFFFFF,5,.35,15,1,640,620,0", anim = "l_pop", wait = .25), y = LOW),
        t("solike", "Like", "So", l("LIKE", 90, 90, anim = "l_up", wait = .3, deco = "k,F02A4A,5,0,1,2,1500,0,-900"), y = .5),
        t("sofollow", "Follow Me", "So Lv", l("Follow Me", 88, deco = "r,hF02A8A-FF8A2A,3,0,460,360,460,360,900", anim = "rise", wait = .25), l("@yourname", 48, 110, anim = "fade", wait = .6), y = LOW),
        t("soname", "Channel Name", "So Lo", l("@yourname", 74, 0, 40, color = "#111111", font = "hind", deco = "r,FFFFFF,1,0,1250,360,460,360,900/k,E8202E,5,.25,3,0,760,-680,0", anim = "wipe", wait = .4), y = LOW),
        t("sobell", "Ring The Bell", "So", l("Hit the bell", 80, deco = "r,2A2A32,3,0,1250,360,480,360,900/k,FFC21E,5,.3,15,0,740,-660,0", anim = "l_fade", wait = .3), y = LOW),
        t("soshare", "Share Comment", "So", l("LIKE", 64, -110, deco = "r,E8202E,1,0,500,280,500,280,100", anim = "fade", wait = .2), l("SHARE", 64, 0, deco = "r,E8202E,2,.15,430,280,430,280,100", anim = "fade", wait = .35), l("COMMENT", 64, 110, deco = "r,E8202E,1,.3,200,280,200,280,100", anim = "fade", wait = .5)),
        t("sothanks", "Thanks For Watching", "So Vl", l("THANKS", 170, -60, art = a(119), anim = "l_drop"), l("FOR WATCHING", 74, 78, gap = .1, anim = "l_track", wait = .5)),
        t("soneon", "Neon Subscribe", "So Ne", l("SUBSCRIBE", 90, art = "s20,FF2AD0,0,0,110/f0,FFFFFF", deco = "f,FF2AD0,3,0,420,360,420,360,45,600", anim = "flipx", wait = .3, loop = "flicker")),
        t("sonext", "Watch Next", "So", l("WATCH NEXT", 96, font = "bebas", deco = "k,FFD21E,1,.4,5,1,900,620,0", anim = "l_left")),
        t("sowelcome", "Welcome To My Channel", "So Vl Tr", l("welcome to my", 76, -84, font = "yatra", anim = "wipe"), l("CHANNEL", 170, 40, art = a(6), anim = "l_pop", wait = .4)),
    )

    private val india get() = listOf(
        t("inswagat", "Swagat", "In Tr", l("स्वागत है", 170, font = "rozha", art = "s60,FFFFFF/s36,8A1EE8/f0,FF5AC0-8A3AF0", anim = "l_pop", deco = "k,FFD21E,5,.6,0,1,420,260,-420/k,FFD21E,5,.75,0,0,300,-240,360")),
        t("innaya", "Naya Adhyay", "In", l("नया\nअध्याय", 150, font = "rozha", deco = "b,kF2B01E-1E8AC0,4,0,300,200,300,200", anim = "rise", wait = .3)),
        t("inaagaz", "Aagaz", "In Tr", l("आगाज़", 190, font = "rozha", deco = "b,D81E2C,1,0,240,60,240,60", anim = "slam", wait = .3), l("नई शुरुआत", 60, -150, font = "hind", color = "#111111", deco = "r,E8E8E8,3,.4,200,160,200,160", anim = "fade", wait = .6)),
        t("incover", "Kavar", "In", l("कवर", 170, -88, font = "rozha", anim = "l_up"), l("शीर्षक", 170, 88, font = "rozha", color = "#E8283C", anim = "l_up", wait = .25)),
        t("incricket", "Cricket Fever", "In Sp", l("क्रिकेट", 170, -40, font = "rozha", art = a(20), anim = "slam", loop = "jitter"), l("फ़ीवर", 80, 92, font = "hind", deco = "r,1E6AD8,1,.3,300,160,300,160", anim = "rise", wait = .5)),
        t("intiranga", "Tiranga", "In Fe", l("जय हिन्द", 180, font = "rozha", art = a(69), deco = "u,FF8A2A,1,.2,160,40,0,0/u,FFFFFF,1,.3,220,40,0,0/u,1E9A4A,1,.4,280,40,0,0", anim = "l_drop")),
        t("inbharat", "Mera Bharat", "In Fe", l("मेरा", 90, -118, font = "hind", anim = "l_down"), l("भारत महान", 160, 20, font = "rozha", art = a(169), anim = "l_pop", wait = .25)),
        t("innamaste", "Namaste", "In Vl", l("नमस्ते", 190, font = "yatra", color = "#FFC21E", anim = "l_swing", deco = "k,FF5A8A,5,.5,8,1,480,360,-300/k,FF5A8A,5,.65,8,0,380,-300,260")),
        t("inkhabar", "Taza Khabar", "In Nw", l("ताज़ा ख़बर", 96, -52, font = "hind", deco = "r,D81E2C,1,0,320,200,320,200", anim = "rise", wait = .25), l("आज की सबसे बड़ी बात", 54, 58, font = "hind", color = "#111111", deco = "r,FFFFFF,1,.2,320,240,320,240", anim = "wipe", wait = .45), y = LOW),
        t("indesi", "Desi Swad", "In Fo", l("देसी स्वाद", 160, font = "yatra", art = a(162), deco = "k,2E9A4A,5,.4,12,1,520,380,-260", anim = "l_up")),
        t("inshaadi", "Shubh Vivah", "In Lv Fe", l("शुभ विवाह", 160, -20, font = "rozha", art = a(241), anim = "l_fade", deco = "v,E8B84A,3,.3,260,20,0,0/u,E8B84A,3,.3,160,20,0,0/k,E8B84A,5,.5,8,2,360,0,-480"), l("राहुल और प्रिया", 70, 140, font = "yatra", anim = "fade", wait = .8)),
        t("inmasti", "Josh Masti", "In Co", l("जोश\nमस्ती", 150, font = "rozha", color = "#FFE01E", turn = -5.0, deco = "s,6A3AF0,5,0,300,200,300,200,200", anim = "l_drop", wait = .25)),
        t("inkahani", "Kahani", "In Ci", l("एक कहानी", 150, font = "rozha", art = a(65), anim = "l_track", secs = 1.6), l("जो आपने नहीं सुनी", 52, 120, font = "hind", bold = false, gap = .02, anim = "fade", wait = 1.0)),
        t("inshort", "Tez Raftar", "In Lo", l("तेज़ गति", 72, font = "hind", deco = "s,E8283C,1,0,360,240,360,240,260", anim = "l_left", wait = .2), y = LOW),
    )

    private val festive get() = listOf(
        t("fediwali", "Happy Diwali", "Fe In", l("शुभ", 80, -130, font = "yatra", color = "#FFE9B0", anim = "l_down"), l("दीपावली", 180, 10, font = "rozha", art = a(241), anim = "l_pop", wait = .2, deco = "k,FF9A1E,5,.6,10,0,420,-300,60/k,FF9A1E,5,.7,10,1,420,300,60"), l("Festival of Lights", 50, 152, font = "yatra", anim = "wipe", wait = .9)),
        t("feholi", "Happy Holi", "Fe In", l("Happy", 90, -120, font = "yatra", anim = "l_drop"), l("HOLI", 220, 24, art = "s50,FFFFFF/f0,cF02A8A-FFC21E-2EB05A-2A8AF0", anim = "l_drop", wait = .25, loop = "l_wave")),
        t("ferakhi", "Raksha Bandhan", "Fe In Lv", l("Raksha", 150, -60, font = "yatra", art = a(162), anim = "l_swing"), l("BANDHAN", 70, 66, gap = .24, color = "#FFD9A0", anim = "l_track", wait = .5)),
        t("fenavratri", "Navratri", "Fe In", l("शुभ नवरात्रि", 150, font = "rozha", color = "#FFF0C8", deco = "r,A81428,3,0,360,300,360,300,120/f,F2B01E,6,.3,280,220,280,220,20,90", anim = "l_fade", wait = .35)),
        t("feeid", "Eid Mubarak", "Fe", l("Eid Mubarak", 140, font = "yatra", art = a(271), anim = "l_fade", deco = "k,FFE9A0,5,.6,0,1,300,260,-340/k,FFE9A0,5,.8,0,0,240,-240,-260")),
        t("fexmas", "Merry Christmas", "Xm Fe", l("Merry", 130, -84, font = "yatra", color = "#FFFFFF", anim = "l_swing"), l("CHRISTMAS", 140, 60, art = a(45), anim = "l_drop", wait = .3, deco = "k,FFFFFF,5,.8,9,1,360,300,-260/k,FFFFFF,5,.95,9,0,280,-280,200")),
        t("xmgold", "Golden Christmas", "Xm", l("Merry Christmas", 120, font = "yatra", art = a(241), anim = "wipe", secs = 1.2, deco = "k,FFE9A0,5,.8,0,1,300,220,-300")),
        t("xmred", "Christmas Ribbon", "Xm", l("Merry Christmas", 88, font = "rozha", deco = "z,C81E2C,3,0,760,280,760,280/k,FFFFFF,5,.4,9,0,460,-400,0/k,FFFFFF,5,.5,9,1,460,400,0", anim = "zout", wait = .3)),
        t("xmsnow", "Let It Snow", "Xm", l("LET IT SNOW", 140, art = a(187), anim = "l_down", loop = "l_wave", deco = "k,FFFFFF,5,.6,9,2,300,-900,-300/k,FFFFFF,5,.75,9,3,240,900,260")),
        t("fenewyear", "Happy New Year", "Fe", l("HAPPY NEW YEAR", 86, -110, gap = .06, anim = "l_track"), l("2027", 270, 60, art = a(241), anim = "l_drop", wait = .35)),
        t("bibirthday", "Happy Birthday", "Bi Fe", l("Happy", 130, -90, font = "yatra", color = "#FFFFFF", anim = "l_swing"), l("Birthday", 180, 62, font = "yatra", art = "s50,FFFFFF/f0,cFF5A8A-FFB01E-3AC0A0-5A8AF0", anim = "l_drop", wait = .3, loop = "l_jump")),
        t("biname", "Birthday Boy", "Bi", l("HAPPY BIRTHDAY", 78, -96, gap = .05, color = "#FFD21E", anim = "l_pop"), l("Your Name", 160, 40, font = "yatra", anim = "wipe", wait = .5, deco = "k,FF5A8A,5,.9,1,1,260,220,-300")),
        t("bigold", "Golden Birthday", "Bi", l("Happy Birthday", 124, font = "yatra", art = a(271), anim = "l_fade", deco = "u,E8B84A,3,.5,180,20,-100,-100")),
        t("bijanam", "Janamdin", "Bi In", l("जन्मदिन", 170, -60, font = "rozha", art = a(318), anim = "l_drop"), l("मुबारक हो", 96, 92, font = "yatra", color = "#FFE01E", anim = "l_up", wait = .4)),
        t("awwinner", "Winner", "Aw Sp", l("WINNER", 170, art = a(241), anim = "zin", deco = "k,FFD21E,5,.4,11,2,620,0,-460")),
        t("awgolden", "Golden Award", "Aw", l("GOLDEN", 150, -72, font = "playfair", art = a(287), anim = "l_track"), l("AWARDS 2026", 72, 72, font = "playfair", gap = .2, color = "#F0D9A0", anim = "fade", wait = .6, deco = "u,E8B84A,3,.6,300,24,0,0")),
        t("awtop", "Top 1", "Aw", l("TOP 1", 200, font = "bebas", art = a(20), anim = "slam", deco = "k,FFD21E,5,.35,2,0,420,-360,0/k,FFD21E,5,.5,2,1,420,360,0")),
        t("awceremony", "Award Ceremony", "Aw Ci", l("AWARD CEREMONY", 100, font = "playfair", art = a(271), anim = "l_track", secs = 1.6, deco = "v,E8B84A,3,.3,300,16,0,0/u,E8B84A,3,.3,240,16,0,0")),
    )

    private val love get() = listOf(
        t("lvstory", "Love Story", "Lv Tr", l("Love Story", 160, font = "yatra", art = a(123), anim = "l_pop")),
        t("lvheart", "In My Heart", "Lv", l("Love", 110, font = "yatra", color = "#FFFFFF", deco = "h,F0386A,5,0,1100,1500,1100,1300", anim = "fade", wait = .3, loop = "heart")),
        t("lvvalentine", "Valentine's Day", "Lv Fe", l("Happy", 80, -112, font = "yatra", color = "#FFC0D8", anim = "wipe"), l("Valentine's Day", 124, 10, font = "yatra", art = a(109), anim = "l_up", wait = .3, deco = "k,F0386A,5,.8,1,1,300,180,-280")),
        t("lvforever", "Forever", "Lv", l("Forever", 170, font = "playfair", italic = true, anim = "l_fade", deco = "u,FF8AB0,1,.6,160,24,0,0/k,F0386A,5,.9,1,3,220,0,360")),
        t("lvnames", "Two Names", "Lv In", l("Rahul", 140, -120, font = "yatra", anim = "l_left"), l("and", 70, 0, font = "playfair", italic = true, color = "#FFB0C8", anim = "zout", wait = .4), l("Priya", 140, 118, font = "yatra", anim = "l_right", wait = .2)),
        t("lvpuff", "Puff Love", "Lv", l("PUFF", 170, -84, anim = "l_drop"), l("LOVE", 170, 84, art = a(708), anim = "l_drop", wait = .25, loop = "heart")),
        t("lvwedding", "Wedding Card", "Lv Fe", l("SAVE THE DATE", 54, -130, font = "playfair", gap = .2, anim = "l_track"), l("Aman & Neha", 140, 0, font = "yatra", art = a(271), anim = "wipe", secs = 1.2, wait = .3), l("12 . 02 . 2027", 56, 124, font = "playfair", gap = .1, anim = "fade", wait = 1.1)),
        t("lvmom", "Best Mom", "Lv Fe", l("Best Mom", 150, -20, font = "yatra", color = "#FFFFFF", deco = "b,F07AA0,1,0,300,160,300,160", anim = "wipe", wait = .3), l("in the world", 60, 122, font = "yatra", anim = "fade", wait = .8)),
        t("lvmiss", "Miss You", "Lv Me", l("miss you", 100, font = "yatra", color = "#C81E4A", deco = "m,FFFFFF,5,0,320,300,320,300,260", anim = "type", wait = .35)),
        t("lvletters", "Sweet Hearts", "Lv", l("SWEET", 160, art = a(704), gap = .12, anim = "l_pop")),
    )

    private val life get() = listOf(
        t("tatravel", "Travel Vlog", "Ta Vl Tr", l("Travel", 170, -74, font = "yatra", art = a(98), turn = -5.0, anim = "l_swing"), l("vlog!", 170, 84, font = "yatra", art = a(98), turn = -5.0, anim = "l_swing", wait = .25)),
        t("taplace", "Place Name", "Ta Lo Tr", l("Paris", 90, 0, 50, font = "playfair", deco = "k,E8283C,5,0,6,0,1300,-700,-60", anim = "l_left", wait = .25), l("France", 44, 74, 50, bold = false, anim = "fade", wait = .6), y = LOW),
        t("tahere", "You Are Here", "Ta Ca", l("YOU ARE HERE", 72, color = "#111111", deco = "r,FFFFFF,3,0,360,320,360,320,900/k,E8283C,5,.3,6,1,1500,320,-560", anim = "fade", wait = .3)),
        t("tasummer", "Summer", "Ta", l("SUMMER", 170, art = a(51), anim = "l_drop", deco = "k,FFC21E,5,.4,14,1,560,320,-380", loop = "l_wave")),
        t("tahello", "Hello Spring", "Ta", l("Hello", 130, -76, font = "yatra", anim = "wipe"), l("Spring", 160, 72, font = "yatra", color = "#A8E06A", anim = "wipe", wait = .35, deco = "k,FF9AC0,5,.8,8,1,300,240,-200")),
        t("taadventure", "Adventure", "Ta Ci", l("ADVENTURE", 150, font = "bebas", gap = .1, anim = "l_up", deco = "v,FFFFFF,3,.4,200,18,0,0/u,FFFFFF,3,.4,120,18,0,0"), l("starts here", 60, 128, font = "yatra", color = "#FFC21E", anim = "wipe", wait = .7)),
        t("tadestination", "Destination", "Ta Pr", l("DESTINATION", 78, color = "#5A3A1A", gap = .08, deco = "r,E8C89A,1,0,420,360,420,360,80/f,8A6A3A,6,.3,340,280,340,280,16", anim = "l_track", wait = .3)),
        t("vlday", "A Day In My Life", "Vl Tr", l("a day", 90, -140, font = "yatra", color = "#FFB0D0", anim = "l_fade"), l("IN MY LIFE", 150, 0, art = a(692), anim = "l_pop", wait = .3)),
        t("vlmini", "Mini Vlog", "Vl Ba", l("MINI VLOG", 140, font = "playfair", anim = "l_track"), l("EPISODE 01", 44, 104, bold = false, gap = .3, anim = "fade", wait = .6)),
        t("vlrelax", "Just Relax", "Vl", l("Just Relax", 150, font = "yatra", anim = "l_fade", loop = "l_wave", deco = "u,FFFFFF,1,.5,160,30,0,0")),
        t("vlmood", "Weekend Mood", "Vl", l("WEEKEND", 140, -72, font = "bebas", color = "#FFE01E", anim = "rise"), l("mood", 180, 60, font = "yatra", anim = "wipe", wait = .35)),
        t("vlplay", "Playful Letters", "Vl Co", l("Good Times", 150, font = "yatra", art = "s60,1A1A1A/f0,cFF8AC0-FFD23A-5AD0C0-8AA0FF/j6,40", anim = "l_drop", loop = "l_jump")),
        t("vlmemory", "Memory", "Vl Lv Qu", l("Memory", 170, font = "yatra", art = "o18,FFFFFF", anim = "wipe", secs = 1.4)),
        t("vlspring", "Today's Diary", "Vl Ed", l("today's diary", 100, font = "yatra", color = "#2A2A2A", turn = -2.0, deco = "t,F6F0DC,5,0,360,300,360,300/w,E86A6A,4,.3,180,20,300,300", anim = "type", wait = .35)),
        t("fofresh", "Fresh Cup", "Fo", l("Fresh", 170, -70, font = "yatra", art = a(73), anim = "l_pop", deco = "k,5AC03A,5,.5,12,1,420,240,-300"), l("CUP", 110, 82, color = "#FFB01E", gap = .2, anim = "l_track", wait = .4)),
        t("foyum", "Yummy", "Fo Co", l("Yummy!", 180, font = "yatra", art = a(98), turn = -6.0, anim = "slam", loop = "tilt")),
        t("fospicy", "Spicy", "Fo", l("SPICY", 180, art = a(51), anim = "l_up", loop = "l_wave", deco = "k,FF5A1E,5,.4,16,1,620,360,-120")),
        t("fomenu", "Today's Menu", "Fo", l("Today's", 76, -156, font = "yatra", color = "#FFC21E", anim = "wipe"), l("MENU", 180, 20, font = "rozha", anim = "l_track", wait = .3, deco = "v,FFC21E,3,.5,150,16,0,0/u,FFC21E,3,.5,170,16,0,0")),
        t("forecipe", "Easy Recipe", "Fo Lo", l("Easy Recipe", 84, font = "yatra", color = "#FFFFFF", deco = "r,E86A1E,1,0,340,280,340,280,900", anim = "l_up", wait = .25), l("ready in 10 minutes", 44, 104, bold = false, anim = "fade", wait = .6), y = LOW),
    )

    private val news get() = listOf(
        t("nwbreaking", "Breaking News", "Nw Tr", l("BREAKING NEWS", 84, -50, font = "bebas", deco = "r,D81E2C,1,0,400,260,400,220", anim = "rise", wait = .25), l("Write your headline here", 52, 58, font = "hind", color = "#111111", deco = "r,FFFFFF,1,.2,400,240,400,240", anim = "wipe", wait = .45, secs = .8), y = LOW),
        t("nwlive", "Live News", "Nw Lo", l("LIVE", 60, -74, -430, -1, deco = "r,E8202E,5,0,260,240,260,240,80", anim = "fade", loop = "blink"), l("YOUR HEADLINE HERE", 78, 20, -430, -1, font = "bebas", deco = "r,12285A,1,.15,260,260,420,260/u,FFC21E,1,.35,260,60,260,420", anim = "rise", wait = .45), y = LOW),
        t("nwbig", "Big News", "Nw", l("BIG NEWS", 180, font = "bebas", color = "#D81E2C", deco = "r,FFFFFF,3,0,240,120,240,90", anim = "slam", wait = .3), l("SHOCKED THE WORLD", 62, 128, font = "bebas", gap = .06, deco = "r,D81E2C,3,.4,220,160,220,140", anim = "fade", wait = .7)),
        t("nwsports", "Sports News", "Nw Sp", l("SPORTS NEWS", 86, font = "teko", italic = true, deco = "s,h1E8AD8-3AE0D0,1,0,1000,260,420,200,300/k,FFFFFF,5,.4,3,0,460,-460,30", anim = "l_left", wait = .3), y = LOW),
        t("nwupdate", "Daily Update", "Nw Bu", l("DAILY", 64, -58, -300, -1, color = "#FFC21E", gap = .2, anim = "l_fade"), l("UPDATE", 130, 28, -300, -1, font = "bebas", deco = "w,FFC21E,4,0,160,60,700,40", anim = "rise", wait = .25)),
        t("nwweather", "Weather", "Nw", l("26°", 190, -20, font = "montserrat", anim = "zout", deco = "k,FFC21E,5,.2,14,0,620,-420,0"), l("Sunny day", 56, 118, bold = false, anim = "fade", wait = .5)),
        t("nwtime", "Time Card", "Nw Ci", l("3 DAYS LATER", 130, font = "yatra", color = "#FFE81E", art = "s60,1A3AA0/f0,FFE81E", anim = "l_pop")),
        t("nwfact", "Did You Know", "Nw Ed", l("DID YOU KNOW?", 84, color = "#111111", deco = "r,FFE01E,3,0,360,300,360,300,120", anim = "l_pop", wait = .25), l("Write the fact here", 54, 116, font = "hind", anim = "w_fade", wait = .6), y = LOW),
    )

    private val sale get() = listOf(
        t("prsale", "Super Sale", "Pr Tr", l("SUPER", 170, -86, art = a(20), anim = "l_drop"), l("SALE", 230, 96, art = a(20), anim = "slam", wait = .35)),
        t("prhalf", "50% Off", "Pr", l("50%", 190, -30, font = "bebas", deco = "e,111111,5,0,500,900,500,1300", anim = "zout", wait = .25), l("OFF", 90, 108, font = "bebas", color = "#FFD21E", gap = .2, anim = "l_pop", wait = .5)),
        t("prblack", "Black Friday", "Pr", l("BLACK", 170, -72, anim = "l_left"), l("Friday", 170, 72, font = "yatra", art = a(309), anim = "wipe", wait = .35)),
        t("prdiscount", "Discount", "Pr Tr", l("DISCOUNT", 140, color = "#C8FF1E", anim = "l_pop"), l("Sale", 140, 96, 160, font = "yatra", anim = "wipe", wait = .5)),
        t("prprice", "Price Tag", "Pr", l("$199", 170, art = a(5), anim = "l_drop", deco = "r,E8283C,1,0,300,200,300,200,120")),
        t("prburst", "Big Sale Burst", "Pr Co", l("BIG\nSALE", 150, font = "bebas", color = "#FFFFFF", turn = -6.0, deco = "g,E8202E,5,0,560,420,560,420,18,820", anim = "slam", wait = .3)),
        t("proffer", "Special Offer", "Pr", l("Special", 110, -86, font = "yatra", color = "#FFD21E", anim = "wipe"), l("OFFER", 190, 48, font = "bebas", deco = "r,D81E2C,3,0,320,100,320,60", anim = "rise", wait = .35)),
        t("prnew", "New Arrival", "Pr Bu", l("NEW", 210, -50, font = "bebas", gap = .06, anim = "l_up"), l("ARRIVAL", 74, 96, gap = .34, color = "#FFC21E", anim = "l_track", wait = .4)),
        t("prbuy", "Buy Now", "Pr Ca", l("BUY NOW", 86, deco = "r,hF08A1E-E8283C,3,0,500,380,1250,380,900/k,FFFFFF,5,.4,5,1,620,680,0", anim = "l_fade", wait = .3, loop = "pulse")),
        t("prfashion", "Fashion", "Pr", l("Fashion", 170, font = "playfair", anim = "l_fade", deco = "f,FFFFFF,6,.2,360,520,360,520,18"), l("NEW COLLECTION", 42, 124, gap = .3, bold = false, anim = "fade", wait = .7)),
        t("prbiz", "Company Name", "Bu", l("COMPANY", 130, -30, anim = "l_track", deco = "u,3A8AF0,3,.4,200,50,-300,-300"), l("Your business line", 50, 92, bold = false, anim = "fade", wait = .7)),
        t("prstat", "Big Number", "Bu", l("100K+", 210, -30, art = a(343), anim = "l_up"), l("HAPPY CUSTOMERS", 56, 118, gap = .12, anim = "l_fade", wait = .5)),
        t("prteam", "Meet The Team", "Bu Lo", l("Meet", 80, -70, -300, -1, bold = false, anim = "l_left"), l("THE TEAM", 130, 26, -300, -1, anim = "l_left", wait = .2, deco = "w,3AC0A0,4,0,180,70,560,40")),
        t("calike", "Click Here", "Ca", l("CLICK HERE", 80, color = "#111111", deco = "r,FFFFFF,3,0,500,360,1250,360,900/k,E8283C,5,.35,5,1,620,680,0", anim = "fade", wait = .25, loop = "pulse")),
        t("caleft", "Pointer", "Ca", l("Look at this", 84, font = "yatra", deco = "k,FFE01E,2,.4,5,1,900,620,0/u,FFE01E,1,.6,140,40,0,0", anim = "wipe")),
        t("canote", "Sticky Note", "Ca Ed", l("Do not\nforget!", 96, font = "yatra", color = "#2A2A2A", turn = -4.0, deco = "r,FFE86A,5,0,360,360,360,360,20", anim = "l_fade", wait = .3)),
        t("cabubble", "Speech", "Ca Me Co", l("Hello!", 130, font = "yatra", color = "#111111", deco = "m,FFFFFF,5,0,360,300,360,300,300", anim = "l_pop", wait = .3)),
        t("cayellow", "Yellow Callout", "Ca", l("CALL OUT", 80, color = "#111111", deco = "s,FFE01E,1,0,380,300,380,300,220/u,111111,1,.3,330,30,-100,-100", anim = "l_left", wait = .25)),
        t("cacheck", "To Do", "Ca Ed", l("First thing", 74, -96, -260, -1, font = "hind", deco = "k,2EB05A,5,.0,4,0,900,-620,0", anim = "wipe", wait = .2), l("Second thing", 74, 0, -260, -1, font = "hind", deco = "k,2EB05A,5,.35,4,0,900,-620,0", anim = "wipe", wait = .55), l("Third thing", 74, 96, -260, -1, font = "hind", deco = "k,2EB05A,5,.7,4,0,900,-620,0", anim = "wipe", wait = .9)),
        t("mechat1", "Chat Left", "Me", l("Hey, how are you?", 62, 0, -400, -1, font = "hind", color = "#111111", bold = false, deco = "m,FFFFFF,5,0,360,320,360,320,300", anim = "fade", wait = .25)),
        t("mechat2", "Chat Reply", "Me", l("I am good!", 62, 0, 400, 1, font = "hind", bold = false, deco = "r,2A8AF0,5,0,380,340,380,340,420", anim = "fade", wait = .25)),
        t("mechat3", "Chat Two", "Me", l("Where are you?", 60, -80, -400, -1, font = "hind", color = "#111111", bold = false, deco = "r,FFFFFF,5,0,360,320,360,320,420", anim = "fade", wait = .2), l("On the way!", 60, 80, 400, 1, font = "hind", bold = false, deco = "r,2EB05A,5,.8,360,320,360,320,420", anim = "fade", wait = 1.0)),
        t("metyping", "Typing", "Me", l("typing", 70, 0, font = "hind", color = "#5A5A5A", bold = false, deco = "r,FFFFFF,5,0,420,340,1500,340,420/k,8A8A8A,6,.3,17,1,900,800,40", anim = "fade")),
        t("mescribble", "Cloud Talk", "Me Co", l("AMAZING!", 110, font = "bebas", color = "#111111", deco = "g,FFFFFF,5,0,460,520,460,520,11,860", anim = "l_pop", wait = .3)),
    )

    private val play get() = listOf(
        t("spgoal", "Goal", "Sp Tr", l("GOAL!", 240, font = "bebas", italic = true, art = a(20), anim = "slam", loop = "jitter")),
        t("spversus", "Versus", "Sp Ga", l("TEAM A", 120, -140, font = "teko", italic = true, deco = "s,E8283C,1,0,360,160,360,100,260", anim = "l_left", wait = .2), l("VS", 110, 0, font = "bebas", color = "#FFD21E", anim = "slam", wait = .6), l("TEAM B", 120, 140, font = "teko", italic = true, deco = "s,1E5AD8,2,0,360,160,360,100,260", anim = "l_right", wait = .2)),
        t("spextreme", "Extreme Sports", "Sp", l("EXTREME", 140, -66, font = "bebas", color = "#111111", deco = "b,C8C8C8,1,0,260,120,260,90", anim = "rise", wait = .25), l("SPORTS", 150, 66, font = "bebas", deco = "b,111111,2,.15,260,120,260,90", anim = "rise", wait = .4)),
        t("spchampion", "Champion", "Sp Aw", l("CHAMPION", 150, font = "teko", art = a(60), anim = "l_zoom", deco = "k,FFC21E,5,.6,11,2,420,0,-360")),
        t("spmatch", "Match Day", "Sp", l("MATCH", 170, -78, font = "teko", italic = true, anim = "fl"), l("DAY", 200, 82, font = "teko", italic = true, color = "#3AE06A", anim = "fr", wait = .15)),
        t("gaover", "Game Over", "Ga Re", l("GAME", 180, -92, font = "bebas", art = a(765), anim = "l_shuffle"), l("OVER", 180, 92, font = "bebas", art = a(765), anim = "l_shuffle", wait = .3, loop = "flicker")),
        t("galevel", "Level Up", "Ga", l("LEVEL UP!", 140, art = a(768), anim = "l_up", loop = "l_jump", deco = "k,FFE01E,5,.6,2,1,300,280,-260")),
        t("gastart", "Press Start", "Ga Re", l("PRESS START", 110, font = "bebas", gap = .1, color = "#3AF0C0", anim = "type", loop = "blink")),
        t("gaplayer", "Player Card", "Ga Lo", l("PLAYER ONE", 80, 0, font = "teko", italic = true, deco = "s,h6A1EE8-F02A8A,1,0,460,240,460,180,320/f,FFFFFF,6,.4,560,340,560,280,20", anim = "l_left", wait = .3), y = LOW),
        t("cowow", "Wow Burst", "Co Tr", l("WOW!", 190, font = "bebas", art = "s70,111111/f0,FFE01E", turn = -7.0, deco = "g,E8202E,5,0,640,560,640,560,13,700", anim = "slam", wait = .25)),
        t("copow", "Pow", "Co", l("POW!", 190, font = "bebas", art = "s80,FFFFFF/s50,111111/f0,F02A3A", turn = 6.0, deco = "g,FFD21E,5,0,700,600,700,600,16,720", anim = "slam", wait = .2)),
        t("cocomic", "Retro Comic", "Co Re", l("Retro Comic", 140, font = "rozha", art = a(17), anim = "l_pop")),
        t("cocartoon", "Cartoon", "Co", l("Cartoon", 160, font = "yatra", art = a(436), anim = "l_drop", loop = "l_wave")),
        t("cooops", "Oops", "Co", l("Ooops!", 180, font = "yatra", art = a(98), anim = "l_swing", loop = "tilt")),
        t("re1980", "Back To 80s", "Re Ne", l("BACK TO", 80, -120, font = "bebas", gap = .3, color = "#3AE0F0", anim = "l_track"), l("1980", 240, 40, font = "bebas", italic = true, art = a(792), anim = "zin", wait = .3)),
        t("resunset", "Retro Sunset", "Re", l("SUNSET", 170, art = "f0,FFFFFF-FFE9B0", deco = "e,FF8A3A-F02A8A,4,0,-200,1200,-200,1200", anim = "rise", wait = .4)),
        t("revintage", "Vintage", "Re", l("VINTAGE", 150, font = "rozha", color = "#F0DDB0", gap = .06, deco = "f,F0DDB0,6,.2,340,340,340,340,28/f,F0DDB0,6,.35,270,270,270,270,12", anim = "l_track")),
        t("refilm", "Film Strip", "Re Ci", l("OLD FILM", 130, font = "bebas", art = a(593), anim = "wipe", loop = "jitter")),
        t("respace", "Chrome", "Re", l("CHROME", 170, font = "bebas", art = a(792), anim = "l_zoom", deco = "u,F02AC0,3,.4,160,24,200,200")),
        t("muparty", "Music Party", "Mu", l("MUSIC", 180, -86, art = a(816), anim = "l_pop", loop = "l_jump", deco = "k,F02AC0,5,.5,7,1,420,340,-260"), l("PARTY", 130, 76, font = "bebas", gap = .16, anim = "l_track", wait = .4)),
        t("mudj", "DJ Night", "Mu Ne", l("DJ NIGHT", 160, font = "bebas", art = "s20,3AE0F0,0,0,110/o24,D0FFFF", anim = "flipx", loop = "flicker")),
        t("musong", "Now Playing", "Mu Lo", l("now playing", 42, -62, -380, -1, bold = false, color = "#B0F0C0", anim = "fade", wait = .3), l("Song Name", 82, 18, -380, -1, anim = "wipe", wait = .4, deco = "k,2EB05A,5,0,7,0,1200,-820,-200"), y = LOW),
        t("mubeat", "Feel The Beat", "Mu", l("FEEL THE", 80, -108, gap = .1, anim = "l_fade"), l("BEAT", 230, 40, font = "bebas", art = a(703), anim = "slam", wait = .3, loop = "heart")),
        t("holloween", "Halloween", "Ho Fe", l("HALLOWEEN", 140, font = "rozha", art = a(842), anim = "l_shuffle", loop = "l_wave")),
        t("hoscary", "Do Not Look", "Ho", l("DO NOT LOOK", 120, font = "bebas", art = a(838), gap = .06, anim = "l_shuffle", secs = 1.8, loop = "flicker")),
        t("hoboo", "Boo", "Ho", l("BOO!", 240, font = "yatra", art = a(839), anim = "slam", loop = "jitter")),
        t("hodarr", "Darr", "Ho In", l("डर", 230, font = "rozha", art = a(832), anim = "l_shuffle", secs = 1.6, loop = "flicker")),
    )

    private val light get() = listOf(
        t("neglow", "Neon Light", "Ne Tr", l("NEON LIGHT", 130, font = "bebas", gap = .06, art = "s20,FF2AD0,0,0,120/f0,FFE8FA", anim = "l_shuffle", loop = "flicker")),
        t("neblue", "Blue Neon", "Ne", l("Blue Glow", 140, font = "yatra", art = a(780), anim = "wipe", secs = 1.2)),
        t("netube", "Neon Tube", "Ne", l("OPEN", 210, font = "bebas", art = "s20,FF3A5A,0,0,110/o30,FFB0BC", deco = "f,3AD0FF,3,0,360,200,360,140,36,400", anim = "flipx", wait = .3, loop = "flicker")),
        t("negreen", "Neon Green", "Ne Te", l("NIGHT CITY", 140, font = "bebas", art = a(798), anim = "l_fade")),
        t("nethanks", "Neon Thanks", "Ne Vl", l("Thank You", 150, font = "yatra", art = a(781), anim = "l_fade", loop = "flicker")),
        t("neheart", "Neon Love", "Ne Lv", l("love", 200, font = "yatra", art = "s20,FF2A6A,0,0,120/f0,FFE0EA", deco = "k,FF2A6A,5,.4,1,1,300,260,-200", anim = "wipe", loop = "heart")),
        t("glglitch", "Glitch Title", "Gl Te", l("GLITCH", 190, font = "bebas", art = "x0,00F0FF,-34,0,1/x0,FF2D55,34,0,1/f0,FFFFFF", anim = "l_shuffle", loop = "jitter")),
        t("glerror", "Error", "Gl Te", l("ERROR 404", 150, font = "bebas", color = "#3AF05A", anim = "type", loop = "flicker")),
        t("gldistort", "Distort", "Gl", l("DISTORT", 170, art = a(364), anim = "stretch", loop = "jitter")),
        t("glbadtv", "Bad TV", "Gl Re", l("BAD TV", 180, art = a(791), anim = "l_shuffle", loop = "flicker")),
        t("tehud", "Hi Tech", "Te", l("TECHNOLOGY", 100, font = "teko", gap = .2, color = "#8AF0FF", deco = "c,3AD0F0,5,0,420,420,420,420,26,380/r,0A2A3A,6,.1,420,420,420,420", anim = "l_shuffle", wait = .3)),
        t("tecyber", "Cyberpunk", "Te Ga", l("CYBERPUNK", 130, font = "teko", italic = true, color = "#111111", deco = "s,F4F01E,1,0,320,120,320,60,220", anim = "l_left", wait = .25)),
        t("teloading", "Loading", "Te Ga", l("LOADING", 90, font = "teko", gap = .3, anim = "l_fade", loop = "l_wave", deco = "f,3AF0A0,0,0,100,-900,100,520,18/r,3AF0A0,1,.2,60,-1000,60,480")),
        t("tewelcome", "Welcome", "Te", l("WELCOME", 150, art = a(505), anim = "l_flip", deco = "k,FFFFFF,5,.7,0,1,300,220,-260/k,FFFFFF,5,.85,0,0,240,-220,220")),
    )

    private val film get() = listOf(
        t("citrailer", "Movie Trailer", "Ci Tr", l("MOVIE TRAILER", 110, font = "playfair", art = a(65), anim = "l_track", secs = 2.0), l("COMING SOON", 46, 104, gap = .4, bold = false, anim = "fade", wait = 1.2)),
        t("ciepic", "Epic Gold", "Ci Aw", l("EPIC", 230, font = "playfair", art = a(287), gap = .1, anim = "l_track", secs = 1.8)),
        t("cidirected", "Directed By", "Ci Vl", l("directed by", 60, -100, -40, bold = false, anim = "fade"), l("Your Name", 170, 20, font = "yatra", anim = "wipe", wait = .4, secs = 1.0)),
        t("cicredits", "Credits", "Ci", l("Cast", 60, -170, font = "playfair", anim = "fade"), l("Actor One     Name One\nActor Two     Name Two\nActor Three   Name Three", 50, 30, font = "hind", bold = false, row = .35, anim = "up", wait = .3)),
        t("cidark", "Dark Promo", "Ci", l("DARK", 200, -120, font = "bebas", anim = "rise"), l("MOVIE", 160, 40, font = "bebas", color = "#D81E2C", anim = "rise", wait = .25), l("PROMO", 130, 170, font = "bebas", gap = .1, anim = "rise", wait = .5)),
        t("cichapter", "Chapter One", "Ci Ed", l("CHAPTER", 60, -106, font = "playfair", gap = .5, anim = "l_track"), l("One", 200, 16, font = "playfair", italic = true, anim = "blur", wait = .3, deco = "u,FFFFFF,3,.8,200,12,60,60")),
        t("cilongago", "Long Time Ago", "Ci Qu", l("Long time ago...", 100, font = "playfair", italic = true, anim = "l_fade", secs = 1.8)),
        t("cifire", "Fire Title", "Ci Sp", l("ON FIRE", 180, font = "bebas", art = a(430), anim = "slam", loop = "flicker")),
        t("cisilver", "Silver", "Ci", l("SILVER", 180, font = "playfair", art = a(421), anim = "l_zoom")),
        t("cispace", "Universe", "Ci", l("UNIVERSE", 140, font = "montserrat", gap = .24, art = a(506), anim = "l_track", secs = 2.0, deco = "k,FFFFFF,5,1.0,0,1,260,120,-320")),
    )

    private val work get() = listOf(
        t("edschool", "School", "Ed", l("SCHOOL", 170, art = a(505), anim = "l_drop", deco = "u,FFC21E,1,.6,220,50,0,0")),
        t("edclass", "Class Time", "Ed", l("CLASS", 160, -80, color = "#FF5A6A", font = "bebas", gap = .06, anim = "l_pop"), l("TIME", 160, 80, color = "#3AC0F0", font = "bebas", gap = .06, anim = "l_pop", wait = .3)),
        t("edchalk", "Chalk Board", "Ed", l("Lesson One", 120, font = "yatra", color = "#FFFFFF", deco = "r,1E4A3A,3,0,420,360,420,360,40/f,C89A5A,6,.25,480,420,480,420,60,40", anim = "wipe", wait = .4, secs = 1.0)),
        t("edtip", "Tip Of The Day", "Ed Bu", l("TIP", 100, -20, -330, -1, font = "bebas", color = "#111111", deco = "e,FFD21E,5,0,520,700,520,700", anim = "zout", wait = .2), l("of the day", 90, -20, -90, -1, font = "yatra", anim = "wipe", wait = .45)),
        t("ququote", "Big Quote", "Qu Tr", l("Be yourself,\neveryone else\nis taken", 100, font = "playfair", italic = true, anim = "w_fade", secs = 1.8, deco = "k,FFD21E,5,0,13,2,900,0,-820"), l("- Unknown", 48, 250, bold = false, anim = "fade", wait = 1.4)),
        t("quline", "Side Quote", "Qu Lv", l("Small steps\nevery day", 110, 0, -330, -1, anim = "rise", wait = .25, deco = "w,FF5A8A,4,0,200,60,120,120")),
        t("qublock", "Block Quote", "Qu", l("Dream big", 120, font = "yatra", color = "#111111", deco = "r,FFFFFF,3,0,420,380,420,380,120/k,E8283C,5,.35,13,0,620,-380,-560", anim = "l_fade", wait = .35)),
        t("quhindi", "Suvichar", "Qu In", l("मेहनत इतनी\nख़ामोशी से करो", 104, font = "rozha", anim = "w_up", secs = 1.6, deco = "v,FFC21E,3,0,260,24,-200,-200/u,FFC21E,3,.2,160,24,-200,-200")),
        t("quthink", "Think Different", "Qu Pr", l("THINK", 170, -84, color = "#111111", deco = "r,FFF01E,1,0,260,120,260,100", anim = "rise", wait = .25), l("DIFFERENT.", 130, 82, anim = "l_left", wait = .5)),
    )
}

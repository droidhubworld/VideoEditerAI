package org.droidhubworld.timeline.model

import org.droidhubworld.timeline.preview.PRO_FIRST

/**
 * Premium effects: har ek `RECIPES` ki ek pankti. Naam | samooh | harkat a1..a4 | roop b1..b4 | parat c1..c4 | video ki soochi me number.
 * id = "p_" + naam (chhote akshar, `_`); project file me yahi jata hai, isliye naam badalna ho to id wahi rakho. Sutra: `FxPro.kt`; badlo to `python3 scripts/fx_to_python.py`.
 * Abhi sab khule hain; aage plan ya ad se kholna ho to sirf `locked` badalna hai.
 */
object Pro {
    /** Phone ke popup ke naye samooh (kram `Prop.PRO_TABS` ka). */
    val GROUPS = listOf("open", "zoom", "shake", "flash", "energy", "bits", "glitch", "light", "frame", "blur", "retro", "tone")
    class Recipe(val id: String, val name: String, val group: String, val move: String, val look: String, val over: String, val values: FloatArray, val refs: String)

    val LIST: List<Recipe> by lazy {
        RECIPES.trim().lines().filter { it.isNotBlank() && !it.startsWith("#") }.map { line ->
            val c = line.split('|').map { it.trim() }
            val v = FloatArray(12)
            fun part(i: Int, at: Int) = c[i].split(' ').filter { it.isNotEmpty() }.let { p -> p.drop(1).forEachIndexed { k, n -> v[at + k] = n.toFloat() }; p.firstOrNull() ?: "none" }
            Recipe(id(c[0]), c[0], c[1], part(2, 0), part(3, 4), part(4, 8), v, c.getOrElse(5) { "" })
        }
    }
    val IDS: List<String> by lazy { LIST.map { it.id } }
    private val at by lazy { IDS.withIndex().associate { it.value to it.index } }
    fun id(name: String) = "p_" + name.lowercase().map { if (it.isLetterOrDigit()) it else '_' }.joinToString("")
    fun has(id: String) = id.startsWith("p_") && id in at
    fun kind(id: String) = if (id.startsWith("p_")) at[id]?.plus(PRO_FIRST) ?: 0 else 0
    fun of(kind: Int) = LIST.getOrNull(kind - PRO_FIRST)
    fun name(id: String) = at[id]?.let { LIST[it].name }
    /** Plan ya ad se kholna ho to yahan. */
    @Suppress("UNUSED_PARAMETER") fun locked(id: String) = false
    /** `left` = effect khatam hone me kitne second (band hone wale effect isi se). */
    /** Shuru me poori tasveer chhupi hoti hai. */
    fun opens(id: String) = of(kind(id))?.let { it.move == "open" && it.values[2] < .5f } == true
    fun pass(id: String, seconds: Double, left: Double, strength: Double, clear: Boolean = false) = kind(id).takeIf { it > 0 }?.let { FxPass(it, seconds.toFloat(), strength.toFloat(), LIST[it - PRO_FIRST].values, left = left.toFloat(), clear = clear) }
}

private const val RECIPES = """
# --- Trending
No Signal|glitch|glitch 14 .12 8 .35|rgb .006 8 0 2|bars 22 .12 8 -1|T1
Stripe Signal|glitch|none|rgb .004 6 0 2|bars 26 .14 7 .15|T2
Blackout Pulse|flash|none|flash 1.1 1 -1 -1|none|T3
Fire Explosion|energy|zoom .12 1.6 2 0|none|burst 1.6 .08 1.5 .7|T4
Golden Glitter|bits|none|glow .6 .6 0 .12|gleam 7 3 .16 .12|T5
Burning Film|retro|none|film 0 0 .2 .55|leak .07 .55 1.6 .1|T6
Shatter Out|open|shatter 14 2.2 0 0|none|none|T7
Interleave Open|open|open 5 1 0 0|none|none|T8
Love Sparks|bits|none|none|dots 4 -.25 .09 .9|T9
Rising Smoke|bits|none|none|smoke .55 .7 .35 -1|T10
Slow Pull Out|zoom|zoom -.35 3 1 0|none|none|T11
Evening Glitter|bits|none|none|gleam 6 2.5 .16 -1|T12
Prism Blast|energy|none|none|flare .75 1.8 1.3 1|T13
Black Hole In|open|open 12 1.3 0 0|none|none|T14
Golden Beam|light|none|none|rays .11 .45 0 .6|T15
Torn Signal|glitch|tear .55 9 0 0|bw 1.3 .2 .1 0|none|T16
Shockwave Energy|energy|ring .03 1.7 .2 0|none|burst 1.7 .56 1.2 .8|T17
Flying Embers|energy|none|tone 1.05 .9 .03 -.03|dots 5 -.9 .08 .04|T18
Colour Tremble|shake|shake .02 9 .02 1|rgb .02 9 .6 2|none|T19
Vibration Flash|shake|shake .02 14 .01 1|flash .9 1.8 .6 -1|none|T20
Mini Zoom|zoom|zoom .18 1.2 3 0|none|none|T21
Colour Slices|glitch|strips 4 .5 2 1.35|bw 1.1 0 0 0|none|T22
Side Doors Open|open|open 0 1 0 0|none|none|T23,T138
Haunted Run|shake|path .9 .7 4 .5|dir .06 .8 .7 .2|dark 0 .8 0 0|T24
Fire Beam Border|light|none|none|neon .03 .11 .02 3|T25
Blue Light Leak|light|none|none|leak .6 .9 .9 .53|T26
Ground Quake|shake|shake .03 11 .02 1|none|none|T27
Spin Bar Open|open|open 2 1.1 0 0|none|none|T28,T161
White Edge Beat|light|none|edge 1.1 .8 -1 0|none|T29
Echo Frames|frame|echo .13 .5 2.8 0|none|none|T30
Film Slip|retro|slide 0 .14 1.1 2|film 0 .7 .3 .2|none|T31
Anime Hit|energy|zoom .3 .9 2 0|none|curtain 44 .9 10 .58|T32
Stage Beat|flash|none|flash .5 1.2 .55 .13|dark 0 .75 0 0|T33
Negative Flicker|flash|none|neg 1.2 .18 -1 0|none|T34
Two Colour Beam|light|none|none|neon .03 .58 .02 3|T35
Spin Pop In|open|open 11 .9 0 0|radial .5 .9 0 1|none|T36
Yellow Bulge|retro|fish .5 0 0 0|tone 1.05 .85 .06 .02|dark 0 .9 0 0|T37
Wave Flip In|frame|flip 0 2.2 .8 1|none|none|T38
Pulse Shake|shake|shake .035 9 .03 2|none|none|T39
Up Down Rush|shake|slide 0 .8 1.3 2.2|dir .22 1.5708 1.3 0|none|T40
Circle Open|open|open 1 1 0 0|none|none|T41
Red Data Glitch|glitch|glitch 10 .15 9 .3|flash 1.6 1.5 .8 0|bars 16 .3 9 .15|T42
Negative Mist|tone|none|neg 2.4 .5 .55 .1|smoke 1.2 .35 .2 .55|T43
Stripe Focus|open|open 4 1.1 0 0|none|none|T44
Wild Drift|shake|shake .05 5 .05 0|dir .03 .4 0 0|none|T45
White Streak Flash|flash|none|dir .3 1.5708 1.3 .9|none|T46
Photo Card Sway|frame|frame .78 1 .07 3|none|none|T47
Speed Wraith|energy|zoom .16 1.2 2 0|none|burst 1.2 .78 1 1|T48
Dance Beat|zoom|zoom .09 .5 2 0|none|none|T49
Electric Outline|light|shake .008 12 0 1|edge 1.6 .5 .58 0|none|T50
Wild Swing|shake|swing .16 1.4 .25 0|none|none|T51
Side Ghost|blur|none|ghost .035 0 1.4 0|none|T52
Starlight Burst|energy|none|glow .5 .5 1.8 .14|burst 1.8 .14 1.2 .3|T53
Throw In|shake|slide 1 0 1.7 1.8|dir .3 0 1.7 0|none|T54
Flicker Film|retro|none|film .35 .5 .7 .15|none|T55
Fireflies|bits|none|none|dots 3.4 -.08 .06 .16|T56
Pan Drift|zoom|path .35 2 1.2 0|none|none|T57
Arc Gallery|frame|arc .5 .3 .5 0|none|none|T58,T188
Corner Zoom|zoom|path .8 1.3 3 .4|none|none|T59
Red Night|tone|none|tone 1.1 .45 -.01 -.3|leak 0 .3 .8 .02|T60
Tilted Bar Open|open|open 2 .9 0 .9|none|none|T61
Flood Zoom|zoom|zoom 1.2 2 2 0|radial .5 2 .3 0|none|T62
Cross Split|glitch|strips 2 .5 1.7 .785|none|none|T63
Sideways Rush|shake|slide .7 0 1.4 2|dir .2 0 1.4 0|none|T64
Forest Dream|tone|none|tone .95 .8 -.02 .02|smoke .9 .45 .15 .4|T65
Bevel Cut Open|open|open 0 1 0 1|none|none|T66
Pull Away|zoom|zoom -.6 2.4 1 0|none|none|T67
Purple Ray Scan|light|none|none|scan .83 .8 1.6 .05|T68
Outline Card|frame|frame .8 5 .05 2.4|none|none|T69
Pink Flash|flash|none|flash 1 1 .8 .95|none|T70
Heartbeat Shake|zoom|zoom .15 .8 2 0|ghost 0 0 .8 .05|none|T71
Red Terror|tone|none|duo 0 0 1 1.7|dark 0 .8 0 .9|T72
Tilt Slam|shake|swing .5 1.6 .3 1|dir .25 .5 1.6 0|none|T73
Soul Jitter|blur|none|ghost 0 0 .9 .12|none|T74
Glow Ink Open|open|open 8 1.5 0 0|none|none|T75
Step Zoom Up|zoom|path .6 1 5 .8|none|none|T76
Flicker Tremble|flash|shake .008 14 0 1|flash .25 .9 .4 .1|none|T77
Acid Wave|glitch|wave .035 22 9 1|duo .22 1.5 .7 1.3|none|T78
Circle Close|open|open 1 1 1 0|none|none|T79,T143
Gold Dust Trail|bits|none|none|dots 9 .3 .11 .12|T80
Sparkle Heart|bits|none|none|heartdust -1 .19 1.6 0|T81
Spin Bar Close|open|open 2 1.1 1 0|none|none|T82
Slash Shock|glitch|strips 9 .2 .9 1|none|none|T83
Quick Circle|open|open 1 .5 0 0|flash 9 16 .8 -1|none|T84
Side Flash|flash|none|dir .4 0 1.1 .45|none|T85
Flash Wipe In|open|open 7 .7 0 3.1416|dir .5 1.5708 .8 .8|none|T86
Extreme Rush|zoom|zoom .5 .8 1 0|radial .25 .8 0 0|none|T87
Rotating Panels|open|open 14 1.3 0 0|none|none|T88
Pink Petals|bits|none|none|petals 4 .95 .6 .16|T89
Gold Dust Ring|bits|none|none|halo .13 .16 .5 1.2|T90
Cinema Scratches|retro|none|film .25 .8 .25 .12|dark .06 .4 0 0|T91
Soft Snow|bits|none|none|dots 5 .5 .08 -1|T92
Gold Corners|bits|none|none|halo .15 .5 .5 .5|T93
Dancing Fireflies|bits|none|none|dots 2.4 .12 .07 .15|T95
Small Block Glitch|glitch|glitch 24 .08 10 .4|rgb .008 10 0 2|none|T96
Picture Cluster|frame|grid 3 2.6 .16 .05|none|none|T97
Weak Signal|glitch|tear .09 10 0 0|rgb .024 5 0 2|none|T98
Neon Hearts|bits|none|none|hearts 4 .93 .5 1|T99
Yellow Pink Beam|light|none|none|neon .15 .94 .022 2.4|T100
Heart Zoom|zoom|zoom .28 1.4 2 0|none|hearts 3.6 .95 .8 .4|T101
Lightning Echo|energy|none|ghost .04 0 0 .01|bolt .6 9 1.2 0|T102
Panic Handheld|shake|shake .05 6 .06 0|none|dark 0 .6 0 .6|T103
Downward Shift|zoom|slide 0 -.3 2.2 1.6|none|none|T104
Ice Edge Glow|light|none|edge 1.2 1 .55 0|none|T105
Cyber Burn|glitch|glitch 9 .1 9 .3|flash 1.4 1.6 1.5 .13|none|T106
Rounded Slide|frame|frame .86 4 0 0|none|none|T107
Exposure Streaks|blur|none|dir .5 1.5708 1.4 .5|none|T108
Sword Strikes|energy|none|none|swords .6 1.6 1.5 .15|T109
Scroll To Zoom|zoom|zoom .9 3 1 0|none|none|T110
Autumn Leak|light|none|none|leak .07 .6 .7 .26|T111
Parallax Sway|zoom|tilt .16 .08 1.2 3|none|none|T112,T164
Punch Beat|zoom|zoom .35 .9 2 0|none|none|T113
Edge Scale|blur|none|ghost 0 0 0 .035|none|T114
Wide Reel|frame|arc .16 .22 .92 0|none|none|T115
Breathing Zoom|zoom|zoom .4 3.2 0 .1|none|none|T116
Dark Slide Tilt|frame|frame .66 3 -.1 4|none|none|T117
Pyro Charge|energy|shake .015 12 .01 1|none|burst 1.1 .05 1.5 1.1|T118
Chaos Shake|shake|shake .06 13 .08 1|none|none|T119
Red Rose Petals|bits|none|none|petals 3 .99 .7 .24|T120
Magenta Dream|tone|none|duo .9 0 .6 1.2|none|T121
Local Camera|zoom|path 1.6 .8 3 .6|radial .3 .8 0 0|none|T122
High Contrast DV|retro|none|bw 2.4 .12 0 0|none|T123
Jump In|shake|slide 0 .5 1.3 2.4|dir .16 1.5708 1.3 0|none|T124
Spotlight Ending|open|open 13 1.4 1 0|none|none|T125
Paper Photobook|frame|frame .72 2 .1 3.4|none|none|T126
Colour Compare|tone|none|compare 3 1.8 0 0|none|T127
Teal Pink Pop|tone|shake .006 8 0 1|tone 1.25 1.15 .03 -.02|leak .5 .35 1 .93|T128
Violet Strobe|flash|none|glow .3 1 .4 .72|none|T129
Echo Slide|blur|none|ghost -.12 0 1.6 0|none|T130
Flash Zoom Lens|zoom|path 1.2 .9 3 .5|flash .9 1.8 1.2 -1|none|T131
Card Spin|frame|flip 0 2.4 .92 0|none|none|T132
Frame Tunnel|frame|echo .16 0 2 0|none|none|T133
Lightning Flash|energy|none|flash 1.1 2.4 .6 .72|bolt .7 5 1.3 0|T134
Green Fireflies|bits|none|none|dots 3.6 -.12 .07 .28|T135
Warm Bokeh|bits|none|none|dots 2 -.08 .16 .08|T136
Fine Grain|retro|none|sharp .25 .3 0 0|none|T137
Rotation Twist|shake|swirl 1.3 .55 2.2 0|none|none|T139
Gold Stars|bits|none|none|gleam 5 2 .24 .11|T140
Ember Storm|energy|none|tone 1.05 1 .05 -.03|dots 4 -1.4 .09 .06|T141
Exposure Zoom|zoom|zoom .3 1.6 0 0|radial .25 0 .3 0|none|T142
Handheld Filming|shake|shake .02 3 .02 0|none|none|T144
Crash Into|zoom|zoom .6 1.3 2 0|flash 1.3 1.9 .8 -1|none|T145
Red X-ray Flash|flash|none|neg 1.7 .16 .52 0|none|T146
Night Fireworks|energy|none|none|fireworks 1.8 .1 1 0|T147
Sunburn Flicker|flash|none|flash .55 1.3 .9 .08|none|T148
Green Hit|flash|shake .012 9 0 1|flash .95 1.5 .8 .33|none|T149
Dark Flicker|flash|shake .008 9 0 1|flash .3 1 -.45 -1|none|T150
Clean Soft|tone|none|soft 1 .03 0 0|none|T151
Card Flip Up|frame|flip 1 2.6 .82 0|none|none|T152
Old TV Border|retro|frame .94 4 0 0|vhs .002 .5 .15 .12|dark 0 .9 0 0|T153
Dark Slide Sway|frame|frame .72 3 .06 3|none|none|T154
Haunted Negative|glitch|tear .2 8 0 0|neg 1.6 .22 -1 0|none|T155
Gold Ring Glow|bits|none|none|halo .15 .24 .5 2|T156
Faded Noise|retro|none|bw .75 .3 0 .1|none|T157
Video Camera|frame|path 1.2 1.1 3 .5|none|finder 0 0 0 0|T159
Low Mist|bits|none|none|smoke .5 .55 .15 -1|T160
Slow Blackout|flash|none|flash 1.8 .8 -1 -1|none|T162
Mild Float|shake|shake .008 2.5 .008 0|none|none|T163
Sideways Swing|shake|slide -.5 0 1.1 1.8|dir .14 0 1.1 0|none|T165
Camera Move In|zoom|zoom .5 2 1 0|none|none|T166
Double Frame|frame|frame .7 5 -.06 2|none|none|T167
Photo Card Tilt|frame|frame .8 1 -.08 0|none|none|T168
Dark Blur Beat|flash|none|dir .25 1.5708 1.2 0|dark 0 .3 0 .85|T169
Glitter Dissolve|open|open 10 1.2 0 0|none|gleam 9 6 .14 -1|T170
Thin Slices|glitch|strips 16 .05 .6 1.5708|none|none|T171
Trance Blast|energy|none|none|lines 90 .85 .1 1|T172
Shockwave Scan|energy|ring .05 1.5 .1 0|flash 1.5 2 .7 -1|none|T173
Flip Flash|frame|flip 0 1.6 .7 1|flash 1.6 1.5 1 -1|none|T174
Neon Flash Burst|flash|none|flash 1.3 1 1.6 .52|none|T175
Rainbow Border|light|none|none|neon .3 .85 .035 1.6|T176
Starlight Dust|bits|none|none|gleam 8 3 .1 -1|T177
Window Blinds|open|open 4 1.2 0 1.5708|none|none|T178
Burning Border|energy|none|none|neon .0 .06 .05 5|T179
Pop Colour Cycle|tone|none|duo .1 1.6 1 1.3|none|T180
Spin Rebound|shake|swing 1.2 1.7 .35 1|none|none|T181
Shock Wave|shake|ring .06 1.3 .14 0|none|none|T182
Battle Ash|energy|none|none|dots 7 -.5 .06 .08|T183
Ultra Blur|blur|none|blur .09 0 0 0|none|T184
Glitch Dispersion|glitch|glitch 18 .04 7 .2|rgb .012 7 0 1|none|T185
Retro Photo Frame|frame|frame .8 2 .02 0|film .5 0 .1 0|none|T186
Explosion Flash|flash|zoom .15 1.6 2 0|flash 1.6 1.5 1 -1|none|T187
Loose Signal|glitch|tear .05 7 0 0|rgb .018 7 0 2|none|T189
Motion Blur Clear|blur|none|dir .28 .8 2.2 0|none|T190
Dark Negative|tone|none|neg 2.2 .75 -1 .9|none|T191
Blink Block|glitch|glitch 6 .3 5 .3|none|none|T192
Coal Grain|retro|none|sharp .5 .22 0 0|dark 0 .55 0 0|T193
Hard Glitch|glitch|glitch 7 .6 9 .5|duo .85 2 .65 1.3|bars 9 .3 9 -1|T194
Tilt Down View|zoom|path .5 1.6 1.6 .2|none|none|T195
RGB Edge Shake|shake|shake .02 12 0 1|rgb .02 12 .3 1|none|T196
Dim Stars|bits|none|tone 1 .9 -.02 -.08|gleam 7 1.6 .12 .17|T197
Pulse Diamond In|open|open 6 .9 0 0|flash 9 14 1.1 -1|none|T198
Eye Shuttle|zoom|path 2.2 1 2.4 .2|none|none|T199
Star Confetti|bits|none|none|gleam 10 4 .2 .13|T200
Rim Blur|blur|none|blur .05 0 0 1|none|T201
Mint Outline Beat|light|none|edge 1 1.2 .4 0|none|T202
Pink Outline Beat|light|none|edge 1 1.2 .93 0|none|T203
Violet Outline Beat|light|none|edge 1 1.2 .72 0|none|T204
Quick Shrink|zoom|zoom -.7 .9 1 0|none|none|T205
Surface Blur|blur|none|soft 1 0 0 0|none|T206
Basic Blur|blur|none|blur .035 0 0 0|none|T207
Slow Zoom|zoom|zoom .6 5 0 0|none|none|T208
Blur To Clear|blur|none|blur .045 3 0 0|none|T209
Rounded Mask|frame|frame .92 4 0 0|none|none|T210
Red Bokeh|bits|none|none|dots 2.4 -.1 .13 .99|T211
Thick Fog|bits|none|none|smoke 1.2 .85 .12 -1|T212
Blue Bokeh|bits|none|none|dots 2.2 .08 .14 .6|T213
Luma Sharp|tone|none|sharp .7 0 0 0|none|T214
Lime Leak|light|none|tone .92 .8 .01 .03|leak .17 .32 .6 .24|T215
Picture Drop In|open|open 15 1.1 0 0|none|none|T216
Zoom Lens|zoom|zoom 1 1.9 3 0|radial .2 1.9 0 0|none|T217
White Bokeh|bits|none|none|dots 1.8 -.05 .15 -1|T218
Winter Snow|bits|none|tone 1 .9 -.03 .02|dots 4 .35 .1 -1|T219
Zoom Smear|blur|none|radial .35 0 0 0|none|T220
Fast Zoom|zoom|zoom .3 .7 1 0|none|none|T221
Rose Retro|retro|none|duo .9 0 .3 1|none|T222
Red Double Vision|blur|none|ghost .03 .02 0 0|dark 0 .5 .06 0|T223
Grainy Blur|blur|none|blur .03 0 .25 0|none|T224
Fine Snow|bits|none|none|dots 9 .9 .05 -1|T225
Corner Pin|frame|tilt 1.1 0 .8 0|none|none|T226
Soft Light Pulse|light|none|glow .5 .5 3 -1|none|T227
Red Hot|tone|none|tone 1.3 1.6 .03 -.03|neon .14 .02 .02 2|T228
Motion Parallax|zoom|tilt .28 .16 1.4 4|none|none|T229
Skin Smooth|tone|none|soft .8 .05 0 0|none|T230
Red Blue Beam|light|none|none|neon .0 .62 .02 2|T231
Highlight Glow|light|none|glow .55 1.1 0 -1|none|T232
Rainbow Bokeh|bits|none|none|dots 2.4 -.3 .18 2|T233
Soft White Flash|flash|none|flash 1.6 1 .5 -1|none|T234
Bending Lens|zoom|fish -.32 2 0 0|none|none|T235
Neon Blue Border|light|none|none|neon .6 .55 .045 .6|T236
Soft Vignette|tone|none|tone 1.05 .95 .01 0|dark 0 .5 0 0|T237
Cool Lens Leak|light|none|tone .9 .7 -.03 .02|leak .6 .3 .5 -1|T238
Lilac Fringe|blur|none|rgb .01 0 .8 0|none|T239
Aqua Glow|light|none|glow .4 .7 0 .5|none|T240
Curly Tape|retro|none|vhs .005 .6 .12 .06|none|T241
Red Film|retro|zoom .1 1.5 2 0|film .1 .5 .4 0|dark 0 .5 .08 0|T242
Dispersion Blur|blur|none|rgb .022 1.2 0 1|none|T243
Snow Filter|bits|none|none|dots 6 .3 .05 -1|T244
Top Bottom Open|open|open 0 1 0 1.5708|none|none|T245
Cinematic Bars|frame|none|tone 1.08 .9 0 0|dark .11 .25 0 0|T246
Mini Shake|shake|shake .01 9 0 1|none|none|T247
Party Shake|bits|shake .018 5 .02 0|none|dots 5 -.6 .08 .93|T248
# --- Zoom, Opening & Closing, Shake, Flash
Scale Up|zoom|zoom .35 1.6 1 0|none|none|Z1
Low Pull Back|zoom|zoom -.3 2 0 .2|none|none|Z3,SH4,SH45
Flash Step Zoom|zoom|zoom .8 1.2 2 0|flash 1.2 2.2 .7 -1|none|Z6
Focus Pull Zoom|zoom|zoom .25 2 0 0|blur .03 2 0 0|none|Z7
Neon Square Leap|open|open 9 .8 0 0|flash 9 12 .8 .72|neon .72 .9 .03 4|Z8
Tilt Fringe|frame|tilt .3 0 1.3 2.6|rgb .008 0 0 0|none|Z9
Bright Rock|zoom|swing .12 2.4 .3 0|tone 1.4 1.1 0 .1|none|Z10
Flip Turn Zoom|zoom|swing .5 1.4 .5 1|blur .02 1.4 0 0|none|Z11,SH29
Grey Step Zoom|zoom|zoom .6 1.6 3 0|bw 1.2 0 0 0|none|Z12,SH30
Bulge Flash Zoom|zoom|fish .9 1.3 0 0|flash 1.3 1.6 .6 -1|none|Z14
Whiteout Rush|zoom|zoom .3 2 2 0|flash 2 .9 .5 -1|none|Z15,SH32
Zoom Bounce|zoom|zoom .25 .7 0 0|none|none|Z17,SH37
Diagonal Parallax|zoom|tilt .2 .2 1.3 2.2|none|none|Z27,SH71
Chaos Camera|zoom|path 1.3 .6 3 .7|rgb .03 6 .5 2|none|Z29
Tiny Window|frame|frame .42 4 0 0|none|none|Z30,SH52
Curve Camera|zoom|wave .05 3 2 0|flash 2 2.2 .5 -1|none|Z32
Slider Zoom|zoom|path .5 1.1 2 0|none|none|Z33
Focus Ring Zoom|zoom|zoom .3 2.4 1 0|blur .03 0 0 1|none|Z34
Channel Zoom|zoom|zoom .2 .8 2 0|swap 3 .01 0 0|none|Z35
Vertical Parallax|zoom|tilt .1 .3 1.4 3|none|none|Z37
High Breath Zoom|zoom|zoom .5 2.6 0 -.1|none|none|Z38
Throb Flash|flash|zoom .3 .8 2 0|flash .8 1.2 .6 .12|none|Z39
Green Zoom|tone|zoom .4 2 1 0|duo .33 0 .85 1.2|none|Z40
Slow Low Drift|zoom|zoom .22 4 0 .15|none|none|Z42,SH97
Low Beat|zoom|zoom .5 .7 2 .15|none|none|Z43
Whip Negative|zoom|zoom .35 1 2 0|neg 1 .15 -1 0|none|Z45,SH106
Wobble Zoom|zoom|swing .08 .8 .2 0|none|none|Z46,SH107
Wobble Camera|shake|path .9 .8 3 .3|blur .02 .8 0 0|none|Z47
Rotary Zoom|zoom|swing .35 3 .5 0|none|none|Z48,SH122
Whip Tour|zoom|path 1.8 .7 3 .4|dir .15 .3 .7 0|none|Z49,SH125
Motion Fast Zoom|zoom|zoom .9 1.1 2 0|radial .4 1.1 .2 0|none|Z50,OC95
Playback Glitch|glitch|tear .04 12 0 0|vhs .004 .8 .1 0|none|Z53
Freeze Zoom|zoom|zoom .6 2.2 3 .1|none|none|Z54,SH136
Green Freeze|tone|zoom .7 1.2 3 0|duo .36 0 .8 1.3|none|Z55,SH137
Unlock Focus|open|zoom .12 2.4 2 0|blur .05 2.4 0 0|none|OC1,OC26,OC58,OC93
Blot Close|open|open 16 1.2 1 0|none|none|OC2,OC82
Blot Open|open|open 16 1.2 0 0|none|none|OC18,OC53
TV Switch On|open|open 19 .9 0 0|vhs .003 .5 .2 0|none|OC3,OC104
TV Switch Off|open|open 19 .9 1 0|vhs .003 .5 .2 0|none|OC70
Night TV Noise|retro|tear .03 9 0 0|vhs .006 1.4 .3 .1|dark 0 .7 0 0|OC112
Blur Drop In|open|open 15 1 0 0|blur .03 3 0 0|none|OC4
Blur Bars End|open|open 0 1.2 1 1.5708|blur .03 0 0 0|none|OC7
Slices Left|glitch|strips 6 .3 1.2 1.5708|none|none|OC8
Slices Down|glitch|strips 6 .3 1.2 0|none|none|OC9
Slices Right|glitch|strips 8 -.4 1.5 1.5708|rgb .006 0 0 0|none|OC63
Slices Up|glitch|strips 8 -.4 1.5 0|rgb .006 0 1.5708 0|none|OC76
Spotlight Opening|open|open 13 1.2 0 0|none|none|OC10
Stretch Zoom|zoom|zoom 1.6 1.5 2 0|dir .2 1.5708 1.5 0|none|OC11
Side Doors Close|open|open 0 .9 1 0|none|none|OC12,OC39,OC40
Gold Sand Close|open|open 8 1.4 1 0|none|dots 9 .5 .07 .12|OC13
Flip Up Opening|open|flip 1 2.2 1 0|none|none|OC14
Pixel Dissolve|open|open 10 .9 0 0|none|none|OC15
Heart Opening|open|open 3 1.2 0 0|none|none|OC16,OC96
Heart Closing|open|open 3 1.2 1 0|none|none|OC41
Heart Shrink|open|open 3 2 1 0|glow .5 .5 0 .95|none|OC31
Oblique Close|open|open 0 1 1 .8|none|none|OC19
Oblique Open|open|open 0 .9 0 2.3|none|none|OC94
Colour Return|tone|none|compare 2 2.4 0 0|none|OC20
Diagonal Exposure|blur|none|dir .6 .6 1.2 .5|none|OC24
Dark Streak Screen|flash|none|dir .45 1.5708 .9 0|dark 0 .4 0 .8|OC25
Old Circle End|open|open 1 1.3 1 0|bw 1.2 .1 0 0|none|OC27
Soft Beam In|open|open 7 1.2 0 0|glow .4 .6 0 -1|none|OC28
Spin Circle In|open|open 1 1.2 0 0|radial .4 1.2 0 1|none|OC29
Splash Screen|open|open 11 .7 0 0|flash 1.4 2 1 -1|none|OC30
Flip Card Glow|frame|flip 0 3 1 0|flash 3 2.4 .9 -1|none|OC32
Flip Card Dark|frame|flip 1 1.8 .9 0|flash 1.8 1.2 -.8 -1|none|OC89
Smoke Closing|open|open 8 1.4 1 0|none|smoke 1.2 .8 .4 -1|OC33
Blur Swing Open|open|swing .4 2 .2 1|blur .04 2 0 0|none|OC34
Slant Blur|blur|none|dir .35 .9 0 0|none|OC35
Rotation Closing|open|open 2 1 1 1.2|none|none|OC36
Rotation Opening|open|open 2 1.2 0 2.3|dir .12 .8 0 0|none|OC68
Shrink Close|open|open 11 .9 1 0|none|none|OC37
Diamond Close|open|open 6 1 1 0|none|none|OC49
Panel Fall Out|open|open 14 1.2 1 0|none|none|OC38
Panel Set|open|open 20 1.3 0 0|none|none|OC101
Quick Bars|open|open 0 .5 0 1.5708|none|none|OC42
Quick Bars Close|open|open 0 .5 1 1.5708|none|none|OC80
Top Bottom Close|open|open 0 1 1 1.5708|none|none|OC78
Motion Heartbeat|zoom|zoom .4 .9 2 0|radial .45 .9 .3 0|none|OC43
Throw Up|shake|slide 0 -.8 1.6 2.4|dir .2 1.5708 1.6 0|none|OC44
Star Beam Open|open|open 1 .7 0 0|flash 9 12 1 -1|lines 14 .7 .05 1|OC45
Big Shards|open|shatter 5 2.6 0 0|none|none|OC46
Memory Sway|frame|frame .5 4 .3 2.4|none|none|OC47
Four Screens|frame|grid 2 2 0 0|none|none|OC48
Dot Grid Out|open|open 21 1.2 1 0|none|none|OC50
Fly Opening|open|open 7 .8 0 1.5708|dir .15 1.5708 0 0|none|OC52
Soft Circle Open|open|open 1 1.4 0 0|glow .5 .6 0 -1|none|OC56,OC98
Fringe Square Open|open|open 9 .9 0 0|rgb .02 1.2 0 1|none|OC57
Rolling Screens Close|open|open 22 1.4 1 0|none|none|OC59
Rolling Screens Open|open|open 22 1.4 0 0|none|none|OC86
Dark Neon Lines|light|none|edge 1.3 1 .5 .8|none|OC61
Cloud Cover|bits|none|none|smoke 1.4 1 .3 -1|OC62
Falling Starlight|bits|none|tone 1 .9 0 -.12|dots 8 .8 .06 -1|OC64
Black Hole Out|open|open 12 1.2 1 0|none|none|OC74
Spinning Hole Close|open|open 12 2 1 0|glow .5 .5 0 .1|none|OC65
Rhythm Flash|flash|zoom .12 .6 2 0|flash .6 1.6 .8 .15|none|OC66
Rhythm Zoom|zoom|zoom .3 .75 2 0|flash .75 1.6 .7 -1|none|OC88
Scan Out|open|open 7 1 1 1.5708|dir .2 1.5708 0 0|none|OC67
Slant Page Wipe|open|open 7 1 0 .4|none|none|OC69
Teeth Wipe|open|open 17 1.2 0 0|none|none|OC71
Slanted Doors|open|open 0 .9 0 .5|none|none|OC72
Screen Capture|open|open 9 1 0 0|none|finder 1 0 0 0|OC73
Golden Flicker|flash|none|flash .7 1.2 1.2 .11|none|OC75
Wink Open|open|open 18 1 0 0|none|none|OC81
Blinds Close|open|open 4 1 1 0|none|none|OC87
Shock In|shake|shake .05 10 .04 2|none|none|OC90
Pulse Glow In|zoom|zoom .2 .6 2 0|glow .5 .5 .6 -1|none|OC91
Warp Blur|blur|wave .05 6 5 0|blur .012 0 0 0|none|OC92
Vinyl Spin|frame|swing 1 1.8 .4 2|none|none|OC97
Colour Ocean|tone|wave .03 8 4 1|duo .35 1.4 .6 1.1|none|OC100
Prism Closing|open|open 6 1.2 1 0|rgb .03 1 0 0|none|OC103
Fly Away|open|open 7 1 1 .6|dir .3 .6 0 0|none|OC105
Arcane Closing|open|open 1 .9 1 0|none|burst 1.6 .7 .8 .4|OC106
Staggered Close|open|open 4 1 1 .3|none|none|OC107
Smash Ripples|energy|ring .12 1.2 .3 0|flash 1.2 1.6 .6 -1|none|OC108
Magic Thread|energy|none|none|bolt .08 3 1.2 0|OC109
Fall Rush|shake|slide 0 1 1.1 2|dir .35 1.5708 1.1 0|none|SH2
Slight Jitter|shake|shake .012 7 .01 1|none|none|SH5
Camera Closeup|zoom|zoom .9 1.4 3 -.15|none|none|SH7
Afterimage Drift|blur|none|ghost .02 0 1 .03|none|SH8
Sequence Zoom|zoom|path .9 .6 8 .9|none|none|SH9,SH41
Dark Streamer|light|none|edge 1.4 .9 -1 .6|none|SH11
Red Negative Map|tone|none|spectrum .25 0 .5 .9|none|SH12
Heat Map|tone|none|spectrum .35 .3 1 1|none|SH13
Gravity Quake|shake|shake .04 8 0 2|none|none|SH14
Exposure Flicker|flash|none|flash .42 1 .45 .1|none|SH16
Swing Up Right|shake|slide .3 -.4 1.6 2|none|none|SH18
Silky Camera|shake|shake .03 1.6 .03 0|none|none|SH19
Handheld Camera|shake|shake .03 4 .05 0|none|none|SH20
Bounce Sky Flash|shake|slide 0 .4 1.2 3|flash 1.2 2 .8 .58|none|SH21
Hard Pulse Shake|shake|shake .05 7 0 2|none|none|SH24
Blue Map|tone|none|spectrum 0 .45 .3 .9|none|SH26
Colour Glitter|bits|none|duo .3 2 .35 1|dots 5 -.2 .08 2|SH28
Stretch Shake|shake|fish .7 .7 0 0|none|none|SH31
Steady Camera Shake|shake|shake .03 5 .03 1|none|none|SH33
Motion Trail|blur|none|ghost .025 .01 0 0|none|SH38
Soft Pulse|blur|zoom .2 .9 2 0|blur .03 .9 0 0|none|SH40
Ice Blocks|glitch|strips 7 .06 99 .785|none|none|SH42
Fine Ice|glitch|strips 12 .04 99 2.3|none|none|SH68
Punch Zoom|zoom|zoom .45 .8 3 0|flash .8 2 .5 .1|none|SH49
Ladder Zoom|zoom|zoom .4 1 3 0|none|dark 0 .7 0 .5|SH50
Warp Shake|shake|wave .03 10 8 0|none|none|SH51
Swing Right|shake|slide .5 0 1.6 2.6|dir .15 0 1.6 0|none|SH53
Swing Camera|shake|swing .25 1 .3 1|dir .2 1.5708 1 0|none|SH54
Fast Pan|shake|slide .9 0 .8 1.4|dir .3 0 .8 0|none|SH55
Shock Flicker|flash|shake .02 10 0 1|flash .5 2 .5 -1|none|SH56
Rocker Shake|shake|swing .12 .5 .2 0|rgb .01 2 0 1|none|SH57
Side Shiver|shake|slide .06 0 .25 1|rgb .015 4 0 1|none|SH59
Vertical Shiver|shake|slide 0 .06 .25 1|rgb .015 4 1.5708 1|none|SH92
Random Shake|shake|shake .035 6 .06 1|none|none|SH60
Slight Wobble|shake|swing .05 1.2 .1 0|none|none|SH64
Collision Hit|shake|shake .07 12 .03 2|flash 1.5 2.4 .4 -1|none|SH67
Up Down Hop|shake|slide 0 .15 .6 1.5|none|none|SH69
Elastic Jitter|shake|wave .04 5 14 0|blur .01 0 0 0|none|SH72,SH115
RGB Split Shake|shake|shake .015 9 0 1|rgb .014 9 0 2|none|SH74
Fringe Pulse Shake|shake|shake .03 8 0 2|rgb .012 1.5 0 1|none|SH75
Flash Lamp|flash|none|flash 1.2 .8 1.3 -1|none|SH76
Water Wave|shake|wave .015 14 3 0|none|none|SH78
Freeze Shock|shake|shake .04 14 0 1|tone 1.1 .6 -.02 0|none|SH79
Fringe Bulge|zoom|fish .6 0 0 0|rgb .012 0 0 0|none|SH80
Vertical Smear Shake|shake|shake .05 8 0 0|dir .25 1.5708 .6 0|none|SH81
Full Turn Camera|shake|swing 1 3 .5 2|none|none|SH82,SH139
Edge Warp|zoom|fish -.25 0 0 0|none|none|SH84
Lean Left 3D|frame|tilt .5 0 1.2 0|none|none|SH85
Lean Right 3D|frame|tilt -.5 0 1.2 0|none|none|SH86
Lean Up 3D|frame|tilt 0 .6 1.2 0|none|none|SH142
Fly Left 3D|frame|tilt -.9 .2 .95 3|none|none|SH141
Forward 3D|frame|tilt .3 -.6 1.1 2.4|none|none|SH109
Camera Sweep 3D|frame|tilt .4 .2 1.3 1.6|ghost .01 0 0 0|none|SH113
Bright Vibrate|shake|shake .02 16 0 1|tone 1.25 1.1 0 .08|none|SH87
Glow Vibrate|shake|shake .012 16 0 1|glow .5 .9 .4 -1|none|SH88
Heart Of Light|bits|zoom .1 1.6 2 0|none|heartdust .95 .2 2.2 0|SH89
Violet Yellow Map|tone|none|spectrum .3 .72 .5 .9|none|SH90
Soft Pulse Shake|shake|shake .02 9 0 2|blur .012 0 0 0|none|SH93
Echo Pulse|zoom|zoom .1 .5 2 0|ghost 0 0 .5 .06|none|SH95
Wiper Swing|shake|swing .3 .9 .35 0|none|none|SH96
Big Pendulum|shake|swing .5 2 .5 0|none|none|SH98
Left Right Hop|shake|slide .2 0 .7 1.5|none|none|SH99
Face Smear|blur|zoom .1 1.2 2 0|dir .3 1.5708 1.2 0|none|SH100
Quick Pulse|zoom|zoom .06 .4 2 0|rgb .01 2.5 0 1|none|SH103
Fringe Shake|shake|shake .015 10 0 1|rgb .02 5 0 1|none|SH104
Light Beam Shake|light|shake .012 8 0 1|none|rays .12 .35 .3 2|SH105
Freeze Smear|blur|shake .03 12 0 1|dir .3 1.5708 0 .4|none|SH108
Swing In|shake|swing .6 1.8 .3 1|dir .15 0 1.8 0|none|SH110
Cross Flash|flash|none|flash .7 1.2 .6 -1|none|SH117
Shake Flash Hit|flash|shake .04 9 0 2|flash 1.5 1.5 .8 -1|none|SH130
Electric Gold Outline|light|none|edge 1.6 .4 .15 0|none|SH118
Warm Soft Glow|light|none|glow .35 .6 0 .15|none|SH119
Exposure Jitter|blur|slide .4 0 .9 2|dir .35 1.2 .9 .3|none|SH120
Acid Colours|tone|none|spectrum .8 0 1.2 1|none|SH121
Steel Lines|retro|none|tone 1.05 .6 -.03 0|grille 40 .35 2 0|SH123
RGB Shadow|blur|none|rgb .016 0 .7 0|none|SH126
Whiplash Zoom|zoom|zoom 1.2 1 2 0|radial .3 1 0 0|none|SH127
Prism Shake|shake|shake .02 9 .02 1|rgb .02 9 1.5708 2|none|SH128
Spin Whip|shake|swing .9 1.1 .4 1|radial .4 1.1 0 1|none|SH129
Twist Pulse Shake|shake|shake .02 6 .04 2|none|none|SH131
Ripple Shake|shake|ring .03 .9 .2 0|none|none|SH132
Zoom Shake|zoom|zoom .08 .3 2 0|none|none|SH133
Jelly Bounce|shake|wave .03 4 10 1|none|none|SH134
Floating Window|frame|tilt .6 .1 .7 3|none|none|SH138
Gunshot Shake|shake|shake .06 10 .02 2|none|none|SH140
Side Panel Flash|flash|none|none|slab 0 1.4 .12 -1|FL1
Wide Panel Flash|flash|zoom .15 1.1 2 0|none|slab 0 1.1 .2 -1|FL2
Top Panel Flash|flash|none|none|slab 1.5708 1.4 .15 -1|FL3
Flash Drop|flash|none|none|slab 1.5708 .8 .07 -1|FL4
Aqua Panel Flash|flash|none|none|slab 1.5708 1.1 .18 .5|FL5
Cyber Shadow Pink|light|none|ghost .02 .01 0 0|leak .9 .4 1 .3|FL12
Cyber Shadow Teal|light|none|rgb .01 0 .4 0|leak .5 .3 .8 .9|FL13
Cyber Shadow Glitch|glitch|glitch 20 .04 5 .3|rgb .012 5 0 2|leak .88 .4 .8 .2|FL14
Cyber Shadow Blue|light|none|ghost .015 0 0 0|leak .65 .4 1 .75|FL15
Corner Flicker|flash|none|flash .8 1.2 -.85 -1|dark 0 .6 0 0|FL16
Glitch Soul|glitch|tear .03 6 0 0|bw 1.3 .1 .1 0|none|FL18
Light Smear|light|none|glow .55 .9 1.2 -1|none|FL19
Mist Surge|retro|none|bw .9 .05 0 .12|smoke 1.2 .4 .2 .05|FL20
Psychedelic Glitch|glitch|glitch 8 .12 7 .3|duo .8 3 .4 1|none|FL21
RGB Scale|blur|none|rgb .012 1.6 0 1|none|FL22
RGB Rush In|blur|zoom .2 1.4 2 0|rgb .05 .7 0 1|none|FL23
Blue Explosion|energy|none|duo .55 0 .6 1.2|burst 1.8 .58 .7 .5|FL25
Flash Shadow|blur|none|ghost -.02 0 .8 0|none|FL26
Yellow Edges|light|none|edge 1.4 0 .17 0|none|FL27
Shake Outline|light|shake .012 8 0 1|edge 1.4 .7 -1 0|none|FL28
Blue Orbs|energy|none|none|orbs .57 14 1.2 3|FL34
Ripple Flash|flash|ring .04 .7 .16 0|flash .7 2 .3 -1|none|FL35
Sharp Pop|tone|none|sharp 1.1 0 0 0|none|FL36
Flash Shut|open|open 0 .7 1 1.5708|blur .012 0 0 0|none|FL37
Flash Slit Open|open|open 0 .7 0 1.5708|blur .012 0 0 0|none|FL38
Up Echo Flash|flash|none|ghost 0 .015 .6 0|none|FL40
Long White Out|flash|none|flash 1.5 .5 1 -1|none|FL42
Warm Fade Flash|flash|none|flash 1.2 .8 .3 .14|none|FL43
Shiver Flash|flash|none|dir .08 0 .6 .2|none|FL44
Zoom In Flash|flash|zoom .5 1.1 2 0|flash 1.1 2 .4 -1|none|FL45
Nervous Flash|flash|shake .01 12 0 1|flash .6 1.5 .3 -1|none|FL46
Mini Fringe Beat|flash|none|rgb .008 3 0 1|none|FL52
Green Pink Flip|tone|none|duo .36 .6 .7 1.3|none|FL47
Colour Riot|glitch|glitch 7 .2 8 .5|swap 8 .02 0 0|none|FL48
Mirror Swap|glitch|mirror 0 0 0 0|swap 3 0 0 0|none|FL49
Thermal Flash|tone|none|spectrum .5 .6 1.5 1|none|FL51
Background Fit|frame|frame .74 6 0 0|none|none|
"""

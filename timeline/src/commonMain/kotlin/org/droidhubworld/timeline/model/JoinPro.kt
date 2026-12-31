package org.droidhubworld.timeline.model

import org.droidhubworld.timeline.preview.*
import kotlin.math.abs

/**
 * Naye transitions: har ek `RECIPES` ki ek pankti. Naam | samooh | aakar a1..a4 | kinara b1..b4 | paratein c1..c4 | chaal a1..a4 | roop b1..b4 | parat c1..c4.
 * Pehle teen = PARDA (jaati clip kahan tak, kinara kaisa), baaki teen = dono milkar bani tasveer ki harkat / rang / roshni. Sutra aur maan ka matlab: `FxJoin.kt`, `FxPro.kt`; badlo to `python3 scripts/fx_to_python.py`.
 * id = "j_" + naam; project me yahi jata hai, naam badalna ho to id wahi rakho.
 */
object JoinPro {
    /** Phone ke popup ke samooh (kram `Prop.JOIN_GROUPS` ka). */
    val GROUPS = listOf("tr", "in", "xm", "di", "zo", "ci", "ba", "gl", "li", "ro", "an", "lo", "ho", "sp", "3d", "br", "bl", "sm", "pa", "sl", "sh", "vf", "ma", "so", "ds", "mu")
    class Recipe(val id: String, val name: String, val groups: List<String>, val field: String, val edge: FloatArray, val move: String, val look: String, val over: String, val values: FloatArray) {
        /** Dono milkar bani tasveer par kuchh karna hai? */
        val moves get() = move != "none" || look != "none" || over != "none"
        /** Sirf ghulna / kataav: shader ki zaroorat nahi. */
        val plain get() = field == "cut"
    }
    val LIST: List<Recipe> by lazy {
        RECIPES.trim().lines().filter { it.isNotBlank() && !it.startsWith("#") }.map { line ->
            val c = line.split('|').map { it.trim() }
            fun part(i: Int, to: FloatArray, at: Int, named: Boolean = true) = c[i].split(' ').filter { it.isNotEmpty() }.let { p -> (if (named) p.drop(1) else p).forEachIndexed { k, n -> to[at + k] = n.toFloat() }; p.firstOrNull() ?: "none" }
            val e = FloatArray(12); val v = FloatArray(12)
            val field = part(2, e, 0); part(3, e, 4, false); part(4, e, 8, false)
            Recipe(Pro.id(c[0]).replaceFirst("p_", "j_"), c[0], c[1].split(' '), field, e, part(5, v, 0), part(6, v, 4), part(7, v, 8), v)
        }
    }
    val IDS: List<String> by lazy { LIST.map { it.id } }
    private val at by lazy { IDS.withIndex().associate { it.value to it.index } }
    fun of(id: String) = if (id.startsWith("j_")) at[id]?.let { LIST[it] } else null
    fun name(id: String) = of(id)?.name
    fun group(g: String) = LIST.filter { g in it.groups }
    /** Plan ya ad se kholna ho to yahan. */
    @Suppress("UNUSED_PARAMETER") fun locked(id: String) = false

    /** Jaati clip is pal: seedha ghulna, ya parde ka shader. */
    fun pose(id: String, p: Float): TransitionPose? = of(id)?.let { r ->
        if (p <= 0f) TransitionPose() else if (p >= 1f) TransitionPose(0f)
        else if (r.plain) TransitionPose(((.5f - p) / maxOf(r.edge[4], .0015f) + .5f).coerceIn(0f, 1f))
        else TransitionPose(veil = FxPass(VEIL_FIRST + at.getValue(id), p, 1f, r.edge))
    }
    /** Poori tasveer par; `p` = 0 / 1 par kuchh nahi badalta. */
    fun fx(id: String, p: Float): FxPass? = of(id)?.takeIf { it.moves }?.let { r -> val x = (1 - abs(2 * p - 1)).coerceIn(0f, 1f); FxPass(JOINT_FIRST + at.getValue(id), p, x * x * (3 - 2 * x), r.values) }
}

private const val RECIPES = """
# naam | samooh | aakar a1..a4 | kinara b1..b4 | paratein c1..c4 | chaal a1..a4 | roop b1..b4 | parat c1..c4
# --- dissolve
Soft Dissolve|di tr|cut|1 0 0 0||none|blur .012 0 0 0|none
Ink Dissolve|di br|noise 3.2 0 0 .25|.05 .02 -2 1||none|none|none
Colour Dissolve|di|noise 2.4 0 0 0|.3 0 0 0||none|hyper .3 2.2|none
Sand Dissolve|di|cells 90 .8 0 1|.02 0 0 0||none|none|none
Burn Away|di li|noise 3 0 0 .35|.02 .07 .08 6||none|none|dots 7 -.9 .06 .05
Bubble Dissolve|di|drops .55 1 0 0|.02 .02 -1 2||none|none|none
Bokeh Dissolve|di li|cut|1 0 0 0||none|glow .45 .9 0 .12|dots 3 -.2 .2 .12
White Fade Out|di li|cut|.02 0 0 0||none|cover 1 -1 0|none
Black Fade Out|di ci|cut|.02 0 0 0||none|cover 1 -2 0|none
Random Dissolve|di|cells 14 0 0 1|.01 0 0 0||none|none|none
Mist Dissolve|di sm|noise 1.8 .3 0 0|.35 0 0 0||none|blur .02 0 0 0|smoke 1.2 .4 .3 -1
Eraser Dissolve|di br|brush .5 6 .35|.02 0 0 0||none|none|none
Dream Dissolve|di lo|cut|1 0 0 0||jwave .02 9 5 .01|glow .3 1.1 0 .9|none
Magic Dust|di lo|noise 5 .6 0 0|.05 .06 .14 2||none|none|gleam 8 9 .14 .13
Shatter Light|di|shards 7 .4 0 0|.01 .02 -1 2||none|none|none
# --- zoom
Warp Zoom In|zo tr|cut|.02 0 0 0||jzoom 1.6 0 0 0|radial .45 0 0 0|none
Warp Zoom Out|zo tr|cut|.02 0 0 0||jzoom -1.4 0 0 0|radial .45 0 0 0|none
Fast Zoom In|zo|cut|.02 0 0 0||jzoom 2.2 0 0 0|radial .25 0 0 0|none
Fast Zoom Out|zo|cut|.02 0 0 0||jzoom -2 0 0 0|radial .25 0 0 0|none
Heartbeat Zoom|zo lo|cut|.5 0 0 0||jzoom .8 1 0 0|none|none
Twist Zoom In|zo ro|cut|.02 0 0 0||jroll 2.4 1.6 0 0|radial .3 0 0 1|none
Twist Zoom Out|zo ro|cut|.02 0 0 0||jroll -2.4 -.55 0 0|radial .3 0 0 1|none
RGB Zoom|zo gl|cut|.02 0 0 0||jzoom 1.4 0 0 0|rgb .03 0 0 0|none
Pixel Zoom|zo bl|cut|.02 0 0 0||jpixel .11 0 0 0|none|none
Flash Zoom In|zo li|cut|.02 0 0 0||jzoom 1.5 0 0 0|cover .8 -1 0|none
Left Eye Zoom|zo|cut|.02 0 0 0||jzoom 2.6 0 -.16 -.12|radial .2 0 0 0|none
Right Eye Zoom|zo|cut|.02 0 0 0||jzoom 2.6 0 .16 -.12|radial .2 0 0 0|none
Circle Zoom|zo sh|shape 0 0 0 0|.006 .02 -1 1||jzoom .5 1 0 0|none|none
Square Neon Zoom|zo vf|shape 2 0 0 0|.004 .03 .5 2||jzoom .4 1 0 0|none|none
Shake Zoom|zo|cut|.02 0 0 0||jshake .09 34 .5 0|radial .3 0 0 0|none
Slow Zoom|zo|cut|1 0 0 0||jzoom .35 0 0 0|none|none
Crop Zoom Left|zo sl|line 0 0 0 0|.004 0 0 0||jzoom .5 1 -.4 0|none|none
Crop Zoom Right|zo sl|line 3.1416 0 0 0|.004 0 0 0||jzoom .5 1 .4 0|none|none
Crop Zoom Up|zo sl|line 1.5708 0 0 0|.004 0 0 0||jzoom .5 1 0 -.4|none|none
Crop Zoom Down|zo sl|line -1.5708 0 0 0|.004 0 0 0||jzoom .5 1 0 .4|none|none
Glowing Zoom|zo li|cut|.02 0 0 0||jzoom 1.1 0 0 0|glow .35 1.5 0 .12|none
Freeze Tremor|zo|cut|.02 0 0 0||jshake .035 50 .22 0|hyper .5 .3|none
Colour Shape Zoom|zo sh|shape 5 0 .5 0|.004 .1 .58 5|3 .13 .75 1|jzoom .3 1 0 0|none|none
Wormhole Blue|zo vf|shape 0 0 0 .5|.04 .1 .58 2||jswirl 3 1.2 1.2 0|radial .5 0 0 0|rays .58 .5 0 6
Wormhole Violet|zo vf|shape 0 0 0 .5|.04 .1 .78 2||jswirl -3.4 1 1.4 0|radial .6 0 0 1|lines 90 .9 .08 0
Vignette Close|zo ci|cut|.02 0 0 0||jblink 1.1 .2 0 0|none|none
# --- cinematic
Film Burn Warm|ci li|noise 1.6 .7 .4 0|.12 .16 .08 2||none|burnt 1.2|leak .07 .9 5 0
Film Burn Red|ci li|noise 1.4 .8 2.6 0|.14 .18 .01 2||none|burnt .9|leak .01 1 4 0
Film Burn Gold|ci li|cut|.3 0 0 0||none|burnt 1.7|leak .12 1.1 6 0
Film Burn Edge|ci di|noise 2.6 0 0 -.8|.02 .09 .07 6||none|none|none
Old Film Cut|ci|cut|.02 0 0 0||jcam .06 .05 .05 0|film .9 .9 .5 .2|none
Film Roll Up|ci sl|cut|.01 0 0 0||jslide 0 1.6 0 0|dir .1 1.5708 0 0|grille 0 0 0 0
Film Roll Down|ci sl|cut|.01 0 0 0||jslide 0 -1.6 0 0|dir .1 1.5708 0 0|none
Blink Eyes|ci|cut|.002 0 0 0||jblink .62 1.1 0 0|blur .02 0 0 0|none
Sweet Memory|ci lo|cut|1 0 0 0||none|glow .25 1.2 0 .1|petals 5 .9 .5 .2
Shatter Glass|ci vf|shards 6 .5 0 0|.004 .015 -1 1||jcam .1 .08 .04 0|none|none
City Rush Left|ci sl|cut|.02 0 0 0||jslide 1.4 0 .1 0|dir .35 0 0 0|none
City Rush Right|ci sl|cut|.02 0 0 0||jslide -1.4 0 .1 0|dir .35 0 0 0|none
City Rush Up|ci sl|cut|.02 0 0 0||jslide 0 1.4 .1 0|dir .35 1.5708 0 0|none
Take A Photo|ci|cut|.01 0 0 0||jcam .12 0 0 0|cover .95 -1 0|finder .06 1 0 0
Camera Shutter|ci|shape 12 1 .9 0|.003 .02 -2 1||none|dimm .4|none
Letterbox Close|ci|split 1.5708 0 1 0|.003 .6 -2 1||none|none|none
Black Breath|ci|cut|.8 0 0 0||jzoom .15 1 0 0|cover .9 -2 0|none
Camera Flare|ci li|cut|.5 0 0 0||none|glow .5 .9 0 -1|flare .58 1 1.6 1.4
Golden Flare|ci li|cut|.5 0 0 0||none|glow .5 .9 0 .12|flare .1 1 1.8 1.4
Metal Shine|ci|line .4 0 0 0|.02 .06 -1 2||none|hyper .4 .2|scan -1 .4 1 .2
Action Hit|ci|cut|.01 0 0 0||jcam .25 .12 .09 0|dir .1 .5 0 .2|none
Trailer Fade|ci di|cut|.9 0 0 0||jzoom .12 0 0 0|cover .75 -2 0|none
# --- basic
Wipe Cos|ba|line 0 .12 1 0|.004 0 0 0||none|none|none
White Line|ba tr|line 3.1416 0 0 0|.002 .013 -1 1||none|none|none
White Line Right|ba|line 0 0 0 0|.002 .013 -1 1||none|none|none
Wipe Zigzag|ba|line 0 .1 -5 0|.004 0 0 0||none|none|none
Shutters|ba|blinds 0 7 0 0|.003 0 0 0||none|none|none
Horizontal Shutter|ba|blinds 1.5708 9 0 0|.003 0 0 0||none|none|none
Row Whisk|ba|strips 1.5708 6 1 .6|.004 0 0 0||none|none|none
Column Whisk|ba|strips 0 5 1 .6|.004 0 0 0||none|none|none
Cross Shutter|ba|tiles 6 0 4 1.2|.003 0 0 0||none|none|none
Row Split|ba|split 1.5708 0 0 0|.003 0 0 0||none|none|none
Clock Sweep|ba|clock 1 .25 -1 0|.003 0 0 0||none|none|none
Clock Reverse|ba|clock 1 .25 1 0|.003 0 0 0||none|none|none
Double Clock|ba|clock 2 0 1 0|.003 0 0 0||none|none|none
Pinwheel Six|ba|clock 6 0 1 0|.003 0 0 0||none|none|none
Fan Open|ba|clock 1 0 1 1|.003 0 0 0||none|none|none
Fan Corner|ba|clock 1 .75 1 2|.003 0 0 0||none|none|none
Page Curl|ba pa|line -.5 0 0 0|.003 .16 -1 4||none|none|none
Page Curl Back|ba pa|line 2.64 0 0 0|.003 .16 -1 4||none|none|none
Ripple Glass|ba ds|cut|.4 0 0 0||jwave .03 46 9 .03|none|none
Shadow Wipe|ba|line 0 0 0 0|.003 .14 -2 7||none|none|none
Grid Zoom In|ba|tiles 5 0 0 0|.003 0 0 0||none|none|none
Fast Bounce|ba|cut|.02 0 0 0||jslide 0 .5 0 1|dir .1 1.5708 0 0|none
Grey Fade|ba di|cut|1 0 0 0||none|hyper .1 0|none
Butterfly Wave|ba|line 0 .3 .7 0|.01 0 0 0||jwave .03 8 6 0|none|none
Corner Peel|ba pa|line .9 0 0 0|.003 .22 -1 4||none|none|none
# --- glitch
Glitch Blocks|gl tr|cut|.01 0 0 0||jblocks 18 .3 14 0|rgb .025 0 0 0|none
Glitch Blocks Fine|gl|cut|.01 0 0 0||jblocks 60 .18 20 0|rgb .02 0 0 0|none
Racing Glitch|gl sp|bars 24 0 9 1|.002 0 0 0||jblocks 12 .5 18 0|dir .12 0 0 0|none
Cyber Glitch|gl vf|bars 34 0 12 1|.002 0 0 0||jblocks 30 .25 22 1|duo .5 .8 1 1.2|bars 26 .3 14 .5
RGB Split|gl|cut|.3 0 0 0||none|rgb .06 0 0 0|none
RGB Shake|gl|cut|.02 0 0 0||jshake .05 40 .15 0|rgb .035 0 .8 0|none
Neon Signal|gl|bars 40 .4 0 0|.002 .03 .88 2||none|rgb .03 0 0 0|bars 40 .35 16 .85
Black Block|gl|tiles 7 0 3 1.4|.001 .5 -2 5|1 0 0 0|none|none|none
Data Crash|gl|cells 22 .5 1.57 .3|.001 0 0 0||jblocks 40 .2 25 1|none|bars 30 .4 20 -1
TV Off|gl|split 1.5708 0 1 0|.004 .4 -2 1||none|cover .4 -1 0|scan -1 1.57 1 .03
TV Signal|gl|cut|.01 0 0 0||jblocks 90 .1 30 0|vhs .02 6 .3 .5|bars 50 .3 20 -1
CRT Roll|gl|cut|.004 0 0 0||jslide 0 1 0 0|vhs .012 3 .4 0|none
Strobe Glitch|gl|cut|.001 0 0 0||jblocks 8 .4 16 0|neg .12 .5 0 0|none
Negative Glitch|gl|cut|.001 0 0 0||jblocks 14 .25 16 0|neg .3 .5 1 0|none
Pixel Drift|gl bl|cells 40 1.2 0 1|.001 0 0 0||jpixel .03 0 0 0|rgb .012 0 0 0|none
Earthquake Glitch|gl|cut|.01 0 0 0||jshake .13 46 .3 0|rgb .02 0 1.5708 0|none
Pinstripe Flash|gl li|blinds .785 26 .8 0|.002 0 0 0||none|cover .4 -1 0|none
Dispersion|gl|cells 60 1.6 0 .4|.001 0 0 0||none|rgb .03 0 0 0|none
Signal Break|gl|bars 14 0 7 1|.001 0 0 0||jblocks 14 .4 10 0|hyper .8 0|none
Offset Glitch|gl|strips 1.5708 9 2 .8|.001 0 0 0||none|rgb .02 0 0 0|none
Retro TV|gl ci|cut|.01 0 0 0||jcam .03 .03 .02 0|vhs .015 5 .35 .1|none
Block Corrupt|gl|tiles 9 0 3 1.2|.001 0 0 0||jblocks 20 .15 18 1|rgb .02 0 0 0|none
Freeze Flicker|gl|bars 3 0 14 1|.001 0 0 0||none|hyper .9 .2|none
# --- light
Glow Merge White|li|cut|.6 0 0 0||none|glow .15 2 0 -1|none
Glow Merge Pink|li lo|cut|.6 0 0 0||none|glow .15 2 0 .9|leak .9 .7 5 0
Glow Merge Blue|li|cut|.6 0 0 0||none|glow .15 2 0 .58|leak .58 .7 5 0
Glow Merge Gold|li|cut|.6 0 0 0||none|glow .15 2 0 .12|leak .12 .8 5 0
Light Leak Warm|li ci|cut|.7 0 0 0||none|cover .25 .09 .6|leak .08 1.6 7 0
Light Leak Rose|li ci|cut|.7 0 0 0||none|cover .25 .95 .5|leak .95 1.5 7 0
Light Leak Cool|li|cut|.7 0 0 0||none|cover .2 .55 .5|leak .53 1.5 7 0
Light Leak Rainbow|li|cut|.7 0 0 0||none|spectrum .7 1 0 0|leak .3 1.2 9 0
Light Speed|li|cut|.02 0 0 0||jzoom 1.2 0 0 0|radial .7 0 .3 0|lines 120 1 .1 -1
Gold Glow Wipe|li|line 0 0 0 0|.02 .13 .12 2||none|none|gleam 9 7 .12 .12
Gold Glow Ring|li|shape 0 0 0 0|.02 .1 .12 2||none|none|dots 9 .4 .08 .12
Gold Swirl|li|spiral 2 0 0 0|.04 .1 .12 2||none|none|gleam 9 7 .12 .12
Light Blur Slide|li sl|cut|.02 0 0 0||jslide .9 0 0 0|dir .4 0 0 .5|none
Light Shift Up|li sl|cut|.02 0 0 0||jslide 0 .9 0 0|dir .4 1.5708 0 .5|none
Fire Devour|li vf|line -1.5708 .1 1.6 .35|.02 .14 .07 6||none|none|dots 8 -1.4 .06 .06
Fire Right|li vf|line 0 .1 1.6 .35|.02 .14 .07 6||none|none|dots 8 -.8 .06 .06
Flame Eruption|li vf|shape 0 0 0 .9|.03 .14 .06 6||jcam .1 .08 .03 0|none|burst 1 .06 1.2 .8
Dazzle Light|li|cut|.02 0 0 0||none|cover .6 -1 0|rays -1 1.6 0 5
Glitter Particle|li lo|noise 4 .5 1.57 0|.06 .05 -1 2||none|none|gleam 10 12 .15 -1
Pink Star|li lo|noise 3 .5 1.57 0|.06 .05 .9 2||none|none|gleam 6 9 .2 .9
Summer Glow|li|cut|.8 0 0 0||none|cover .3 .13 .5|rays .12 1.3 -.3 2
Spotlight|li|shape 0 1 0 0|.12 0 0 0||none|none|none
Stage Lights|li mu|cut|.5 0 0 0||none|dimm .55|rays .8 2 .2 7
Sparks Burst|li|cut|.05 0 0 0||none|cover .3 .1 .6|fireworks .9 .08 1.4 0
Fireworks Night|li lo|cut|.6 0 0 0||none|dimm .7|fireworks .8 .6 1.5 0
Neon Flash|li gl|cut|.02 0 0 0||none|cover .5 .88 .8|neon .88 1.4 .05 9
Blue Tech|li gl|line 0 0 0 0|.004 .06 .52 2||none|none|bars 40 .3 14 .52
Prism Light|li|cut|.6 0 0 0||none|ghost .03 .02 0 .06|leak .4 1 8 0
Sun Sweep|li|line .3 0 0 0|.25 .3 .11 2||none|none|none
# --- simple roll
Fast Spin Right|ro tr|cut|.02 0 0 0||jroll 3.1416 .7 0 0|radial .3 0 0 1.5|none
Fast Spin Left|ro|cut|.02 0 0 0||jroll -3.1416 .7 0 0|radial .3 0 0 1.5|none
Quarter Spin|ro|cut|.02 0 0 0||jroll 1.5708 .8 0 0|radial .25 0 0 1.2|none
Full Spin|ro|cut|.02 0 0 0||jroll 6.2832 .8 0 0|radial .35 0 0 1.8|none
Swing Right|ro|cut|.02 0 0 0||jroll 1 .4 -.5 .5|dir .16 0 0 0|none
Swing Left|ro|cut|.02 0 0 0||jroll -1 .4 .5 .5|dir .16 0 0 0|none
Swing From Top|ro|cut|.02 0 0 0||jroll 1.2 .4 0 -.5|dir .16 0 0 0|none
Swirl In|ro ds|cut|.1 0 0 0||jswirl 5 2.2 .3 0|none|none
Swirl Out|ro ds|cut|.1 0 0 0||jswirl -5 2.2 .3 0|none|none
Twill|ro ds|cut|.05 0 0 0||jswirl 2.6 .6 .9 0|radial .3 0 0 1|none
Orb Roll|ro ds|cut|.02 0 0 0||jorb 1.6 .1 1.2 0|none|none
Orb Slide|ro ds|cut|.02 0 0 0||jorb 1.8 .1 0 1|dir .1 0 0 0|none
Orb Spin|ro ds|cut|.02 0 0 0||jorb 1.4 .1 3.1 0|radial .2 0 0 1|none
Lens Zoom In|ro zo|cut|.02 0 0 0||jorb 2.6 .9 0 0|none|none
Lens Zoom Out|ro zo|cut|.02 0 0 0||jorb -.9 -.5 0 0|none|none
Wobble Spin|ro|cut|.02 0 0 0||jroll .7 .4 0 0|radial .25 0 0 1.4|none
Box Turn Right|ro 3d|cut|.004 0 0 0||jflip 0 1 .5 0|none|none
Box Turn Left|ro 3d|cut|.004 0 0 0||jflip 0 -1 .5 0|none|none
Box Flip Up|ro 3d|cut|.004 0 0 0||jflip 1 1 .5 0|none|none
Box Flip Down|ro 3d|cut|.004 0 0 0||jflip 1 -1 .5 0|none|none
Stretch Left|ro ds|cut|.02 0 0 0||jstretch 4 1 0 0|none|none
Stretch Right|ro ds|cut|.02 0 0 0||jstretch 4 -1 0 0|none|none
Stretch Up|ro ds|cut|.02 0 0 0||jstretch 4 1 1 0|none|none
Stretch Down|ro ds|cut|.02 0 0 0||jstretch 4 -1 1 0|none|none
Blurry Roll|ro bl|cut|.02 0 0 0||jslide 0 2.4 0 0|dir .55 1.5708 0 0|none
Rolling Screen|ro sl|cut|.02 0 0 0||jslide 0 3 0 0|dir .2 1.5708 0 0|none
Train Pass|ro sl|cut|.02 0 0 0||jslide 3 0 0 0|dir .6 0 0 0|none
Jitter Slide|ro sl|cut|.02 0 0 0||jslide .8 0 .1 2|dir .1 0 0 0|none
Rotary Flash|ro li|cut|.02 0 0 0||jroll 2.4 .8 0 0|cover .6 -1 0|none
# --- animation
Marker Doodle White|an br|brush .785 5 .5 0|.004 .02 -1 1||none|none|none
Marker Doodle Yellow|an br|brush .785 6 .4 0|.004 .13 .13 5|1 0 .9 1|none|none|none
Comic Pop|an sh|shape 10 0 .6 0|.003 .1 .13 5|3 .87 .85 1|none|none|none
Anime Speed|an vf|cut|.004 0 0 0||jzoom .5 1 0 0|cover .5 -1 0|lines 160 1.4 .12 -1
Anime Flash|an vf|rays 40 .8 .6 0|.004 .1 .13 5|1 0 .5 1|none|none|lines 90 1 .1 .13
Curtain Red|an|split 0 .05 1 3|.004 .5 .99 5|2 0 .85 .62|none|none|none
Curtain Open|an|split 0 .05 0 3|.004 .22 .99 5|1 0 .85 .62|none|none|none
Water Fill|an ds|line -1.5708 .05 1.4 0|.004 .12 .55 5|2 .03 .6 1|none|none|none
Liquid Colour|an sh|line -1.2 .12 1.1 0|.004 .12 .6 5|3 .14 .75 1|none|none|none
Candy Stripes|an sh|blinds .6 6 .6 0|.003 .12 .92 5|2 .55 .55 1|none|none|none
Diamond Zoom|an zo|tiles 4 2 2 .8|.003 .08 .6 5|1 0 .6 1|none|none|none
Hexagon Zoom|an zo|tiles 5 3 2 1|.003 0 0 0||jzoom .3 1 0 0|none|none
Medical Pulse|an|line 0 .16 -2 0|.004 .03 .5 2||none|none|none
Commercial Break|an ba|strips 0 7 0 1|.003 .1 .6 5|1 0 .8 1|none|none|none
Paper Dance|an pa|line 0 0 0 .25|.004 .05 -1 3||jcam .03 .04 .02 0|none|none
Bounce Balls|an sh|drops .8 3 0 0|.003 .12 .05 5|2 .5 .75 1|none|none|none
Theatre Fade|an ci|shape 13 1 0 0|.06 0 0 0||none|dimm .4|none
# --- love
Heart Reveal|lo sh|shape 3 0 0 0|.003 0 0 0||none|none|none
Heart Close|lo sh|shape 3 1 0 0|.003 0 0 0||none|none|none
Heart Layers|lo sh|shape 3 0 0 0|.003 .09 .93 5|3 .03 .55 1|none|none|none
Heart Glow|lo li|shape 3 0 0 0|.01 .07 .92 2||none|none|hearts 5 .92 .8 0
Heart Rain|lo|cut|.7 0 0 0||none|cover .3 .92 .4|hearts 6 .95 .9 .3
Hearts Everywhere|lo|drops 1.1 2 0 3|.004 .1 .95 5|2 .96 .6 1|none|none|none
Petal Burst|lo|drops 1 5 .3 8|.004 .1 .92 5|1 0 .35 1|none|none|petals 5 .92 .8 .25
Rose Rain|lo|noise 2.4 .6 1.57 0|.05 0 0 0||none|none|petals 6 .98 1.3 .28
Cherry Blossom|lo|cut|.8 0 0 0||none|cover .25 .92 .3|petals 7 .93 1 .22
Flower Bloom|lo sh|shape 8 0 1.2 0|.003 .08 .9 5|2 .2 .45 1|none|none|none
Flower Field|lo|tiles 4 1 3 1.2|.004 .08 .14 5|1 0 .7 1|none|none|petals 5 .14 .5 .3
Love Beat|lo zo|cut|.5 0 0 0||jzoom .7 1 0 0|cover .3 .93 .5|heartdust .93 .3 1.5 0
Romantic Soft|lo di|cut|1 0 0 0||none|glow .2 1.4 0 .93|dots 3 -.2 .18 .93
Pink Particles|lo li|noise 5 .8 0 0|.05 .06 .92 2||none|none|dots 8 -.6 .07 .93
Balloon Rise|lo so|drops 1 8 0 13|.004 .12 .97 5|3 .3 .7 1|none|none|none
Heart Overlap|lo sh|tiles 3 0 2 1|.003 0 0 0||none|none|hearts 4 .95 .6 .5
Ring Of Light|lo li|shape 0 0 0 0|.02 .08 .93 2||none|none|halo .93 .3 .5 0
# --- horror
Blood Drip|ho|melt 9 .5 0 0|.006 .05 0 1||none|cover .25 0 1|none
Blood Splash|ho|drops .9 4 .5 0|.004 .1 0 5|1 0 1 .55|jcam .05 .05 .02 0|none|none
Blood Sweep|ho|brush 0 3 .5 0|.006 .09 0 5|1 0 1 .5|none|none|none
Dark Fog|ho sm|noise 2 .4 0 0|.3 0 0 0||none|cover .55 -2 0|smoke 1.4 .7 .8 -1
Red Glitch|ho gl|bars 20 0 10 1|.002 0 0 0||jblocks 16 .35 18 0|duo 0 1 1 1.4|bars 20 .3 14 0
Static Scream|ho gl|cut|.004 0 0 0||jshake .08 50 .3 0|hyper 1 0|bars 60 .4 24 -1
Toxic Green|ho sm|noise 2.6 0 0 .3|.08 .08 .33 2||none|cover .2 .33 .9|smoke 1.2 .7 .6 .33
Spooky Flicker|ho|bars 1 0 13 1|.004 0 0 0||none|hyper .8 .1|none
Orange Smoke|ho sm|noise 2.2 .3 -1.57 0|.12 .05 .07 2||none|none|smoke 1.4 .8 .8 .07
Lightning Strike|ho vf|cut|.004 0 0 0||jcam .1 .05 .03 0|cover .6 -1 0|bolt .62 8 1.8 0
Trick Circle|ho sh|shape 0 0 0 0|.003 .12 .07 5|3 .7 .9 .9|none|none|none
Night Terror|ho|cut|.004 0 0 0||jblink .6 1.4 0 0|hyper .9 .2|none
Claw Marks|ho|strips .5 5 0 .4|.003 .04 0 1||jcam .06 .05 .02 0|none|none
Ghost Fade|ho di|cut|.8 0 0 0||jwave .03 12 8 .02|neg 1 .5 .6 0|smoke 1.2 .5 .5 -1
Cursed Ink|ho br|noise 3 0 0 .5|.02 .07 -2 1||none|hyper .4 .3|none
# --- sports
Sport Slash|sp tr|strips .6 4 0 .6|.003 .1 0 5|2 .6 .85 .95|none|none|none
Sport Slash Blue|sp|strips .6 5 1 .7|.003 .1 .58 5|2 .55 .85 .95|none|none|none
Tricolour Wipe|sp in|line 0 .06 .9 0|.003 .14 10 5|3 0 .9 .95|none|none|none
Tricolour Rise|sp in|line -1.5708 .06 .9 0|.003 .14 10 5|3 0 .9 .95|none|none|none
Racing Stripes|sp|line .35 0 0 0|.003 .08 0 5|3 .14 .9 1|none|dir .15 .35 0 0|none
Flag Wave Red|sp|line .1 .1 1 0|.004 .16 0 5|2 .62 .85 .9|jwave .02 9 9 .01|none|none
Flag Wave Green|sp|line .1 .1 1 0|.004 .16 .36 5|2 .78 .85 .85|jwave .02 9 9 .01|none|none
Powerful Hit|sp vf|cut|.004 0 0 0||jcam .35 .16 .1 0|radial .25 0 0 0|burst 1 .08 1.2 .8
Esports Neon|sp gl|line .6 0 0 0|.003 .07 .8 2||jblocks 10 .12 14 0|none|neon .8 1 .03 8
Geometric Kick|sp sh|tiles 4 2 4 1.4|.003 .1 .02 5|2 .55 .8 1|none|none|none
Ball Roll|sp|shape 0 0 6 0|.003 .1 .07 5|1 0 .85 .9|none|none|none
Energy Dash|sp li|line 0 0 0 .1|.006 .1 .5 2||jslide .3 0 0 0|dir .25 0 0 0|lines 60 .7 .2 .5
Motor Speed|sp|cut|.02 0 0 0||jslide -2 0 .1 0|dir .7 0 0 .2|none
Scoreboard|sp|blinds 1.5708 8 .7 0|.003 .1 .6 5|1 0 .9 .5|none|none|none
Innovation Lines|sp|blinds .785 9 .9 1|.003 .1 .55 5|1 0 .7 1|none|none|none
Stadium Flash|sp li|cut|.02 0 0 0||none|cover .4 -1 0|rays -1 1.8 0 9
# --- 3d
Cube Right|3d tr|line 0 0 0 0|.003 .1 -2 7||jflip 0 .6 .35 0|none|none
Cube Up|3d|line -1.5708 0 0 0|.003 .1 -2 7||jflip 1 .6 .35 0|none|none
Box Whirl|3d|cut|.004 0 0 0||jflip 0 1 1.4 0|radial .15 0 0 0|none
Door Way|3d|split 0 0 0 0|.003 .08 -2 7||jzoom .5 1 0 0|none|none
Concentric Rings|3d|arcs 6 .5 0 0|.003 0 0 0||none|none|none
Concentric Boxes|3d|shape 2 0 0 0|.003 .07 .6 5|4 .06 .4 1|none|none|none
Rect Rotate|3d|shape 2 0 1.6 0|.003 .04 -1 1||none|none|none
Rect Gradient|3d sh|shape 2 0 .8 0|.003 .08 .8 5|4 .08 .6 1|none|none|none
Fold Screen|3d|cut|.5 0 0 0||jfold 6 .5 0 0|none|none
Fold Wide|3d|cut|.5 0 0 0||jfold 3 .6 0 0|none|none
Bubbles Move|3d|drops .75 6 0 0|.004 .03 .55 1||none|none|none
Screens Grid|3d mu|cut|.3 0 0 0||jgrid 3 0 0 0|none|none
Screens Spin|3d mu|cut|.3 0 0 0||jgrid 2 1.5 0 0|none|none
Falling Tiles|3d|tiles 5 0 3 1.6|.003 .05 -2 7||none|none|none
# --- brush
Brush Stroke|br tr|brush 0 3 .3 0|.004 0 0 0||none|none|none
Brush Stroke Up|br|brush 1.5708 5 .3 0|.004 0 0 0||none|none|none
Brush Slant|br|brush .785 5 .35 0|.004 0 0 0||none|none|none
Brush One Sweep|br|line 0 0 0 .6|.004 0 0 0||none|none|none
Golden Brush|br|brush 0 4 .35 0|.004 .08 .12 5|1 0 .65 .95|none|none|gleam 8 7 .12 .12
Colourful Brush|br|brush .6 5 .35 0|.004 .09 .9 5|3 .3 .75 1|none|none|none
Moonlight Ink|br di|noise 2 0 0 .5|.1 .12 .6 2||none|none|none
Black Ink Spread|br|noise 2.6 0 0 .7|.015 .1 -2 1||none|none|none
Ink Drops|br|drops .9 7 .6 0|.006 .02 -2 1||none|none|none
White Paint|br|drops 1 9 .5 0|.004 .13 -1 5|1 0 0 1|none|none|none
Beauty Brush|br lo|brush 0 4 .4 0|.004 .1 .94 5|2 .03 .35 1|none|none|none
Vintage Brush|br|brush .3 4 .5 0|.02 0 0 0||none|film .8 .4 .3 .2|none
Brush Drift|br|brush 0 6 .5 0|.004 0 0 0||jslide .2 0 0 0|dir .1 0 0 0|none
Watercolour Wash|br di|noise 1.7 .4 0 0|.06 .1 .52 2||none|hyper 0 1.6|none
Dry Brush|br|brush .2 2 1 0|.003 0 0 0||none|none|none
# --- blur
Action Blur|bl tr|cut|.1 0 0 0||none|dir .5 0 0 0|none
Action Blur Up|bl|cut|.1 0 0 0||none|dir .5 1.5708 0 0|none
Diagonal Blur|bl|cut|.1 0 0 0||none|dir .5 .785 0 0|none
Fast Blur|bl|cut|.4 0 0 0||none|blur .07 0 0 0|none
Radial Blur|bl zo|cut|.2 0 0 0||none|radial .7 0 0 0|none
Spin Blur|bl ro|cut|.2 0 0 0||none|radial .8 0 0 2|none
Star Zoom Blur|bl zo|shape 11 0 0 0|.02 0 0 0||none|radial .6 0 .2 0|none
Heart Blur|bl lo|shape 3 0 0 0|.05 0 0 0||none|blur .04 0 0 0|none
Pixelate|bl gl|cut|.004 0 0 0||jpixel .16 0 0 0|none|none
Pixels Fine|bl|cut|.004 0 0 0||jpixel .06 0 0 0|none|none
Mosaic Squares|bl|tiles 8 0 3 1|.002 0 0 0||jpixel .05 0 0 0|none|none
Mosaic Art|bl|cells 9 .7 .6 1|.002 .06 -1 5|1 0 0 1|none|none|none
Blur Move Left|bl sl|cut|.02 0 0 0||jslide 1 0 0 0|dir .5 0 0 0|none
Blur Move Up|bl sl|cut|.02 0 0 0||jslide 0 1 0 0|dir .5 1.5708 0 0|none
Morph Melt|bl ds|cut|.6 0 0 0||jliquid .5 3 0 0|none|none
Blur Bloom|bl li|cut|.6 0 0 0||none|glow .1 1.6 0 -1|dots 2.4 -.1 .24 -1
Exposure Blur|bl li|cut|.2 0 0 0||none|blur .05 0 0 0|flare -1 1 1.6 0
# --- smoke
Smoke Reveal|sm tr|noise 2.2 0 0 .2|.2 0 0 0||none|none|smoke 1.4 1 .8 -1
Smoke Rise|sm|noise 2.4 1 -1.57 0|.16 0 0 0||none|none|smoke 1.4 .9 1.2 -1
Smoke Left|sm|noise 2.4 1 0 0|.16 0 0 0||none|none|smoke 1.4 .9 .6 -1
Smoke Burst|sm|noise 3 0 0 1.4|.12 .1 -1 2||none|none|burst 1 -1 1 .8
Smoke Comic|sm an|drops 1 11 .3 0|.003 .05 -1 1||none|none|none
Smoke Black|sm ho|noise 2.2 0 0 .4|.12 .3 -2 1||none|cover .4 -2 0|none
Smoke Colour|sm lo|noise 2 .4 .6 0|.2 0 0 0||none|cover .25 .8 .7|smoke 1.4 .9 .8 .85
Dust Cloud|sm|noise 6 .5 0 0|.08 0 0 0||none|cover .3 .1 .25|dots 9 -.4 .05 .1
# --- paper
Paper Tear|pa tr|line 0 0 0 .22|.004 .03 -1 3||none|none|none
Paper Tear Down|pa|line 1.5708 0 0 .22|.004 .03 -1 3||none|none|none
Paper Tear Up|pa|line -1.5708 0 0 .22|.004 .03 -1 3||none|none|none
Paper Tear Slant|pa|line .785 0 0 .25|.004 .035 -1 3||none|none|none
Paper Tear Middle|pa|split 0 .25 0 -1|.004 .03 -1 3||none|none|none
Paper Tear Row|pa|split 1.5708 .25 0 -1|.004 .03 -1 3||none|none|none
Paper Tear Cross|pa|split .785 .25 0 -1|.004 .03 -1 3||none|none|none
Paper Hole|pa|shape 0 0 0 .5|.004 .035 -1 3||none|none|none
Paper Star Hole|pa|shape 4 0 0 .15|.004 .03 -1 3||none|none|none
Paper Pieces|pa|shards 5 .3 0 0|.003 .02 -1 3||none|none|none
Paper Strips|pa|strips 0 5 0 .7|.004 .02 -1 3||none|none|none
Page Turn|pa|line -.25 0 0 0|.003 .26 -1 4||none|none|none
Page Turn Up|pa|line -1.3 0 0 0|.003 .26 -1 4||none|none|none
Scroll Unroll|pa|line 1.5708 0 0 0|.003 .1 -1 4||none|none|none
Halftone|pa an|tiles 16 1 1 1.2|.002 0 0 0||none|none|none
Halftone Slant|pa an|tiles 18 1 4 1.2|.002 .06 -2 5|1 0 0 0|none|none|none
Colour Paper|pa|line .3 0 0 .2|.004 .1 .1 5|3 .24 .6 1|none|none|none
# --- slide
Split Slide|sl|strips 1.5708 2 1 0|.003 0 0 0||none|none|none
Split Slide Three|sl|strips 0 3 1 .3|.003 0 0 0||none|none|none
Offset Slide|sl|cut|.02 0 0 0||jstrips 5 1 0 0|none|none
Offset Slide Row|sl|cut|.02 0 0 0||jstrips 7 .7 1.5708 0|none|none
Offset Slant|sl|cut|.02 0 0 0||jstrips 6 1 .785 .6|none|none
Diagonal Slice|sl|split .785 0 0 0|.003 .02 -1 1||none|none|none
Polyline Split|sl|split 0 .12 0 4|.003 0 0 0||none|none|none
Fast Push Left|sl tr|cut|.02 0 0 0||jslide .6 0 0 0|dir .22 0 0 0|none
Fast Push Right|sl|cut|.02 0 0 0||jslide -.6 0 0 0|dir .22 0 0 0|none
Fast Push Up|sl|cut|.02 0 0 0||jslide 0 .6 0 0|dir .22 1.5708 0 0|none
Fast Push Down|sl|cut|.02 0 0 0||jslide 0 -.6 0 0|dir .22 1.5708 0 0|none
Travel Photo|sl ci|shape 2 0 0 0|.003 .03 -1 1||jzoom .15 1 0 0|none|none
Erase Down|sl|line 1.5708 0 0 0|.003 .012 -1 1||none|none|none
Rectangle Move|sl|blinds 0 4 1 0|.003 .1 -1 5|1 0 0 1|none|none|none
Grid Slide|sl|tiles 4 0 1 1.2|.003 0 0 0||none|none|none
Whip Diagonal|sl|cut|.02 0 0 0||jslide .8 .8 0 0|dir .3 .785 0 0|none
# --- shape
Shape Circles|sh|tiles 5 1 1 1|.003 0 0 0||none|none|none
Shape Diamonds|sh|tiles 5 2 4 1|.003 0 0 0||none|none|none
Shape Star|sh|shape 4 0 .6 0|.003 0 0 0||none|none|none
Shape Triangle|sh|shape 6 0 1 0|.003 0 0 0||none|none|none
Shape Hexagon|sh|shape 5 0 .5 0|.003 0 0 0||none|none|none
Shape Pentagon|sh|shape 9 0 .6 0|.003 .02 -1 1||none|none|none
Shape Cross|sh|shape 7 0 0 0|.003 0 0 0||none|none|none
Shape Spark|sh|shape 11 0 .4 0|.003 .03 .14 2||none|none|none
Colour Circles|sh tr|shape 0 0 0 0|.003 .09 .02 5|4 .2 .8 1|none|none|none
Colour Diamonds|sh|shape 1 0 0 0|.003 .09 .55 5|4 .11 .8 1|none|none|none
Colour Squares|sh|shape 2 0 0 0|.003 .09 .3 5|3 .3 .75 1|none|none|none
Colour Stars|sh|shape 4 0 .5 0|.003 .09 .13 5|3 .3 .85 1|none|none|none
Colour Corners|sh|line .785 0 0 0|.003 .1 .08 5|4 .22 .8 1|none|none|none
Colour Fan|sh|clock 1 .75 1 2|.003 .1 .6 5|3 .2 .75 1|none|none|none
Pastel Waves|sh|line -1.2 .1 1.3 0|.003 .1 .9 5|4 .2 .35 1|none|none|none
Modern Gradient|sh|line .5 .16 .8 0|.2 .2 .85 5|3 .1 .6 1|none|none|none
Liquid Wave|sh ds|line 0 .14 1.2 0|.003 .1 .55 5|2 .04 .7 1|none|none|none
Graffiti|sh br|drops .95 13 .8 0|.004 .1 .85 5|3 .38 .9 1|none|none|none
Radial Brush|sh br|clock 3 0 1 0|.02 .02 -1 1||none|none|none
Multi Prism|sh vf|clock 8 0 1 0|.003 .03 .55 2||jkal 6 1 0 0|rgb .02 0 0 0|none
Memphis|sh|tiles 4 2 3 1.5|.003 .1 .12 5|3 .4 .75 1|none|none|none
Echo Frame|sh|cut|.3 0 0 0||none|ghost 0 0 0 .14|none
Grid Collapse|sh|tiles 7 0 2 1.2|.003 .03 -2 7||none|none|none
Cut Slide|sh sl|strips .9 3 1 .6|.003 .08 .02 5|1 0 .85 1|none|none|none
Radar Sweep|sh|clock 1 .25 -1 0|.003 .08 .38 2||none|none|none
# --- vfx
Laser Wipe|vf|line 0 0 0 0|.002 .025 0 2||none|none|none
Laser Wipe Blue|vf|line .4 0 0 0|.002 .03 .58 2||none|none|none
Laser Cut|vf|split .785 0 0 0|.002 .03 .5 2||jcam .05 .03 .01 0|none|none
Beam Rise|vf li|line -1.5708 0 0 0|.01 .1 .55 2||none|none|rays .55 .8 0 5
Fire Explosion Cut|vf li|shape 0 0 0 .8|.02 .12 .06 6||jcam .2 .12 .05 0|none|burst 1 .07 1.8 .8
Energy Burst|vf|shape 0 0 0 .3|.01 .1 .52 2||jcam .15 .08 .03 0|radial .3 0 0 0|burst 1 .55 1.5 .7
Energy Ring|vf|shape 0 0 0 0|.01 .06 .8 2||none|none|halo .8 .35 .6 0
Magic Portal|vf|spiral 3 0 0 0|.05 .08 .78 2||jswirl 2 1.5 .3 0|none|gleam 8 9 .14 .8
Magic Portal Green|vf|spiral 3 0 0 0|.05 .08 .36 2||jswirl -2 1.5 .3 0|none|gleam 8 9 .14 .36
Ray Scan|vf gl|line 1.5708 0 0 0|.002 .05 .36 2||none|none|bars 60 .2 10 .36
Lightning Cut|vf|line 0 .05 -9 .1|.003 .05 .6 2||none|cover .3 -1 0|bolt .6 9 1.6 0
Oscillation|vf ds|cut|.02 0 0 0||jshake .07 60 .2 1|ghost .03 0 0 0|none
Neon Tunnel|vf|shape 2 0 1.2 0|.004 .06 .88 2||jzoom .8 0 0 0|none|neon .55 1.2 .05 8
Psychedelic|vf ds|cut|.6 0 0 0||jliquid .35 4 1 0|spectrum 1 1.4 0 0|none
Hero Beam|vf|split 0 0 0 0|.01 .1 .14 2||jcam .1 .06 .02 0|none|rays .14 1.4 0 4
Dream Energy|vf lo|noise 2.4 0 0 .5|.08 .12 .75 2||none|none|dots 6 -.8 .09 2
Kaleidoscope|vf|cut|.4 0 0 0||jkal 6 2 0 0|none|none
Kaleidoscope Eight|vf|cut|.4 0 0 0||jkal 8 -3 0 0|hyper 0 1.6|none
Shockwave|vf|shape 0 0 0 0|.02 .04 -1 2||jring .06 1 0 0|none|none
# --- mask
Mask Doors|ma|split 0 0 0 0|.003 .02 -1 1||none|none|none
Mask Slats|ma|blinds .5 5 0 1|.003 0 0 0||none|none|none
Mask Diamonds|ma|tiles 3 2 2 .7|.003 0 0 0||none|none|none
Mask Circles|ma|tiles 3 1 3 1|.003 0 0 0||none|none|none
Mask Hexagons|ma|tiles 4 3 1 1|.003 .02 -1 1||none|none|none
Mask Plaid|ma|plaid 4 0 0 0|.003 0 0 0||none|none|none
Mask Windows|ma|plaid 3 1 0 0|.003 0 0 0||none|none|none
Mask Arrows|ma|line 0 .2 -1 0|.003 .1 -1 5|2 0 0 1|none|none|none
Mask Chevron|ma|line 1.5708 .2 -1.78 0|.003 0 0 0||none|none|none
Mask Rays|ma|rays 24 .7 .8 0|.003 0 0 0||none|none|none
Mask Spiral|ma|spiral 4 0 0 0|.01 0 0 0||none|none|none
Mask Triangles|ma|shards 4 .8 0 0|.003 0 0 0||none|none|none
Mask Octagon|ma|shape 12 0 .4 0|.003 .03 -1 1||none|none|none
Mask Oval|ma|shape 13 0 0 0|.003 .02 -1 1||none|none|none
Mask Comic|ma an|shape 10 0 .3 0|.003 .03 -2 1||none|none|none
Photo Spread|ma|tiles 3 0 3 1.4|.003 .02 -1 1||none|none|none
# --- social
Pop Dots|so tr|tiles 6 1 2 1|.003 .1 .9 5|2 .6 .6 1|none|none|none
Pop Bubbles|so|drops 1 14 0 0|.004 .1 .58 5|2 .3 .55 1|none|none|none
Story Swipe|so sl|line 0 0 0 0|.003 .13 .88 5|2 .92 .85 1|none|none|none
Story Rise|so sl|line -1.5708 0 0 0|.003 .13 .88 5|2 .92 .85 1|none|none|none
Emoji Yellow|so|drops 1 15 0 0|.004 .1 .14 5|1 0 .85 1|none|none|none
Candy Flow|so|line -.9 .12 1.5 0|.003 .1 .92 5|4 .25 .45 1|none|none|none
Sticker Peel|so pa|line -.785 0 0 0|.003 .2 -1 4||none|none|none
Eco Green|so|drops 1 16 .4 8|.004 .1 .33 5|2 .05 .7 .8|none|none|none
Ink Landscape|so br|noise 1.5 .7 0 0|.12 .06 -2 1||none|hyper 0 .3|none
Tide Wave|so in|line -1.5708 .08 1.1 0|.004 .1 .02 5|3 .12 .75 .95|none|none|none
Minimal Bars|so|strips 0 4 1 .8|.003 .1 -2 5|1 0 0 0|none|none|none
Block Out|so|tiles 4 0 1 1.5|.003 .12 -2 5|1 0 0 0|none|none|none
Confetti Pop|so|cut|.02 0 0 0||jzoom .3 1 0 0|cover .3 -1 0|petals 7 2 .9 .2
Birthday Sparkle|so|cut|.5 0 0 0||none|none|fireworks 1 .9 1.3 0
# --- distortion
Ripple|ds tr|cut|.4 0 0 0||jring .1 1 .1 0|none|none
Ripple Double|ds|cut|.4 0 0 0||jwave .05 26 12 .05|none|none
Water Waves|ds|cut|.5 0 0 0||jwave .07 9 6 .04|none|none
Liquid Left|ds|line 0 .1 1.4 0|.05 0 0 0||jliquid .35 3 1 0|none|none
Liquid Up|ds|line -1.5708 .1 1.4 0|.05 0 0 0||jliquid .35 3 1 0|none|none
Power Distort|ds|cut|.02 0 0 0||jliquid .8 5 2 0|rgb .02 0 0 0|none
Spiral Distort|ds|cut|.1 0 0 0||jswirl 9 3 .2 0|none|none
Bowtie|ds|cut|.02 0 0 0||jorb 1.2 0 0 .5|none|none
Glass Texture|ds|tiles 9 0 1 1|.003 0 0 0||jwave .02 60 0 .02|none|none
Film Warp|ds ci|cut|.02 0 0 0||jslide 0 1.2 0 0|film .5 .5 .4 .3|none
Fast Whirl|ds ro|cut|.02 0 0 0||jswirl 6 .8 .8 0|radial .4 0 0 2|none
Colour Distort|ds gl|cut|.3 0 0 0||jliquid .4 4 0 0|spectrum .8 1 0 0|none
Heat Melt|ds|melt 6 .6 0 0|.03 0 0 0||jwave .02 22 14 .01|none|none
Melt Up|ds|melt 8 .5 1 0|.01 0 0 0||none|none|none
# --- music
Beat Bars|mu|strips 0 14 2 .7|.003 0 0 0||none|none|none
Beat Bars Neon|mu|strips 0 12 2 .7|.003 .04 .88 2||none|none|none
Equaliser|mu|melt 14 .7 1 0|.004 .05 .5 2||none|none|none
Disco Tiles|mu|tiles 6 0 3 1.5|.003 .1 .8 5|3 .27 .85 1|none|none|none
Disco Lights|mu li|cut|.3 0 0 0||none|cover .35 .8 .8|rays 2 2 0 9
Vinyl Spin|mu ro|clock 1 0 1 0|.004 .03 -2 1||jroll 2 .5 0 0|none|none
Party Flash|mu li|cut|.004 0 0 0||jcam .08 .06 .02 0|cover .7 .88 .7|none
Party Confetti|mu so|cut|.3 0 0 0||none|cover .2 .14 .5|petals 8 2 1 .18
Sound Rings|mu|arcs 9 .7 0 0|.004 .02 .55 2||none|none|none
Bass Shake|mu|cut|.01 0 0 0||jshake .05 30 .45 0|radial .3 0 0 0|none
DJ Scratch|mu gl|cut|.01 0 0 0||jroll .9 .4 0 0|rgb .03 0 0 0|none
Electronic|mu gl|cells 13 .6 1.57 .27|.002 .03 .5 2||none|none|bars 24 .3 16 .5
# --- india
Holi Colours|in tr|drops 1 21 .6 0|.03 .1 .9 5|4 .27 .85 1|none|none|dots 7 -.3 .12 2
Holi Splash|in|noise 2 0 0 .8|.06 .12 .88 5|3 .3 .8 1|none|none|dots 7 -.3 .12 2
Diwali Glow|in li|shape 0 0 0 .1|.02 .1 .1 2||none|none|gleam 8 8 .16 .12
Diwali Sparks|in li|cut|.5 0 0 0||none|cover .25 .09 .7|fireworks .9 .1 1.5 0
Rakhi Thread|in lo|line 0 .1 1.5 0|.003 .06 0 5|3 .12 .85 .95|none|none|gleam 7 7 .14 .12
Marigold|in lo|shape 8 0 1 0|.003 .08 .09 5|3 .03 .9 1|none|none|petals 6 .1 .8 .2
Rangoli|in sh|shape 8 0 1.4 0|.003 .07 .9 5|4 .23 .8 1|none|none|none
Festival Curtain|in an|split 0 .06 0 4|.004 .14 .09 5|3 .3 .85 .9|none|none|none
Mor Pankh|in|noise 3 .4 .7 0|.05 .1 .48 5|3 .07 .85 .8|none|none|none
Tiranga Smoke|in sm|line -1.5708 0 0 .5|.08 .16 10 5|3 0 .9 .95|none|none|none
# --- christmas
Snow Fall|xm|cut|.8 0 0 0||none|cover .25 -1 0|dots 8 -.9 .1 -1
Snow Storm|xm|noise 3 .8 0 0|.15 0 0 0||none|cover .4 -1 0|dots 9 -2 .09 -1
Snow Swirl|xm|spiral 2 0 0 0|.1 .1 -1 2||none|none|dots 9 .6 .08 -1
Frost Edge|xm|noise 6 0 0 -1.2|.03 .06 .53 2||none|cover .15 .55 .3|gleam 9 7 .12 .55
Ice Crystal|xm|shards 8 .8 0 0|.006 .02 .53 2||none|none|gleam 9 8 .14 .55
Ice Rings|xm|shape 5 0 .8 0|.004 .08 .53 5|3 .02 .35 1|none|none|none
Candy Cane|xm|blinds .785 7 .7 0|.003 .14 0 5|1 0 .85 .9|none|none|none
Santa Red|xm|line .4 .05 1.3 0|.004 .1 0 5|2 .33 .85 .8|none|none|dots 8 -.7 .08 -1
Golden Snow|xm li|noise 3.4 .5 1.57 0|.06 .06 .12 2||none|none|dots 9 -.8 .08 .12
Christmas Star|xm sh|shape 4 0 .5 0|.006 .07 .13 2||none|none|gleam 8 8 .16 .13
Winter Fade|xm di|cut|1 0 0 0||none|cover .5 .55 .25|dots 6 -.6 .1 -1
Gift Wrap|xm|tiles 4 2 4 1.2|.003 .1 .35 5|2 .66 .85 .8|none|none|none
Holly Lights|xm|cut|.5 0 0 0||none|dimm .35|dots 5 -.02 .16 2
"""

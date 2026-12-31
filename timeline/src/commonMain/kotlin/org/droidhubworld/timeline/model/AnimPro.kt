package org.droidhubworld.timeline.model

/** User ki animation recording wali In / Out animations (`FxAnim.kt` me inke shader); premium nishaan ke saath, abhi sabke liye khuli. Kram pakka: naye ant me. */
object AnimPro {
    /** shader | naam | samooh (`TABS`). */
    const val RECIPES = """
heartrise | Heart rise | mask
glitterwipe | Glitter wipe | sparkle
sandwipe | Sand wipe | sparkle
neonrays | Neon rays | light
origami | Origami | fold
cardslide | Card slide | cards
photowall | Photo wall | cards
swipecards | Swipe cards | cards
tumblecards | Tumble cards | cards
photostack | Photo stack | cards
tornpaper | Torn paper | mask
tornhalves | Torn halves | mask
boltsplit | Bolt split | light
dotsquare | Dot to square | motion
tripanel | Three panels | cards
brightdrop | Bright drop | motion
diamondhaze | Diamond haze | sparkle
dooropen | Sliding doors | mask
electricring | Electric ring | light
diagroll | Diagonal roll | motion
speedlines | Speed lines | light
goldswirl | Gold swirl | sparkle
pinkswirl | Pink swirl | sparkle
neonring | Neon ring | light
filmwheel | Film wheel | cards
burnedge | Burning edge | smoke
spincard | Spin card | fold
moonflash | Moon flash | light
mosaicpop | Mosaic pop | motion
zoompulse | Zoom pulse | motion
jumpzoom | Jump zoom | motion
rollblur | Roll blur | motion
marbleflow | Marble flow | motion
shardjoin | Shards join | fold
starflash | Star flash | light
tvwarm | Old TV on | light
confetticrush | Confetti crush | sparkle
filmtiles | Film tiles | cards
pageroll | Page roll | fold
lightband | Light band | light
furburn | Fur burn | smoke
zigzag | Zigzag | motion
slashsplit | Slash split | fold
cloudpuff | Cloud puff | mask
cardrain | Card rain | cards
stripglitch | Strip glitch | motion
crossshake | Cross shake | motion
windydrop | Windy drop | cards
dustsettle | Dust settle | sparkle
rotaryopen | Rotary open | mask
turnslit | Turning slit | mask
chalkrub | Chalk rub | mask
windowlight | Window lights | light
splicein | Splice | cards
rectopen | Rectangle open | mask
scenecuts | Scene cuts | motion
sootreveal | Soot reveal | smoke
backlight | Back light | light
negflash | Negative flash | light
filmburn | Film burn | light
bandslide | Band slide | cards
sliceslide | Slice by slice | light
whitesplit | White split | mask
noisewipe | Noise wipe | motion
blackhole | Black hole | light
zigzagslice | Zigzag slices | cards
mysteryshow | Mystery print | smoke
patchwork | Patchwork | cards
ghostlayers | Ghost layers | motion
whitefade | White fade | light
bwscrub | Black and white scrub | mask
speedslide | Speed slide | motion
rectangleout | Rectangle out | cards
annular | Drum roll | cards
"""
    class Recipe(val shader: String, val name: String, val tab: String) { val id = "a_$shader" }
    val LIST by lazy { RECIPES.trim().lines().map { l -> l.split('|').map(String::trim).let { Recipe(it[0], it[1], it[2]) } } }
    val IDS by lazy { LIST.map { it.id } }
    private val AT by lazy { IDS.withIndex().associate { it.value to it.index } }
    fun has(id: String) = id in AT
    fun index(id: String) = AT.getValue(id)
    fun name(id: String) = LIST[index(id)].name
    fun tab(name: String) = LIST.filter { it.tab == name }.map { it.id }
}

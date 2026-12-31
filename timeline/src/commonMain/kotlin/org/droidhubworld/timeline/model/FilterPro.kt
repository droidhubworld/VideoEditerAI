package org.droidhubworld.timeline.model

/**
 * Naye filter (user ki 29 disambar wali recordings ke samooh), ek pankti = ek filter: naam | samooh | rang kitna, contrast, roshni | kaala kis rang ka | safed kis rang ka.
 * Sab ek hi 3x3 + 3 jod me badal jate hain (`Filters.matrix` / `up`), isliye preview aur dono export me apne aap ek se. Naam aur rang apne hain.
 * id = "f_" + naam; project me yahi jata hai, naam badalna ho to id wahi rakho.
 */
object FilterPro {
    class Recipe(val id: String, val name: String, val groups: List<String>, val sat: Float, val contrast: Float, val light: Float, val dark: FloatArray, val bright: FloatArray)
    /** Phone ke popup ke samooh (`FILTER_TABS` inhe purane samoohon me jodta hai). */
    val GROUPS = listOf("tr", "ba", "ci", "re", "po", "fo", "tv", "sc", "ni", "lo", "st", "ig", "vi", "id", "sp", "au", "wi", "xm", "ho", "bw", "in", "wa", "co", "vv", "rd")
    val LIST: List<Recipe> by lazy {
        fun hex(v: String) = v.trim().toInt(16).let { c -> floatArrayOf((c shr 16 and 255) / 255f, (c shr 8 and 255) / 255f, (c and 255) / 255f) }
        RECIPES.trim().lines().filter { it.isNotBlank() && !it.startsWith("#") }.map { line ->
            val c = line.split('|').map { it.trim() }; val n = c[2].split(' ').map { it.toFloat() }
            Recipe("f_" + Pro.id(c[0]).drop(2), c[0], c[1].split(' '), n[0], n[1], n[2], hex(c[3]), hex(c[4]))
        }
    }
    val IDS by lazy { LIST.map { it.id } }
    private val at by lazy { LIST.associateBy { it.id } }
    fun of(id: String) = if (id.startsWith("f_")) at[id] else null
    fun group(g: String) = LIST.filter { g in it.groups }.map { it.id }
    @Suppress("UNUSED_PARAMETER") fun locked(id: String) = false

    /** 3x3: pehle rang ka gaadhapan, phir contrast, phir kaala -> `dark`, safed -> `bright`. */
    fun matrix(r: Recipe): FloatArray { val lum = floatArrayOf(.2126f, .7152f, .0722f)
        return FloatArray(9) { i -> (r.bright[i / 3] * r.light - r.dark[i / 3]) * r.contrast * ((1 - r.sat) * lum[i % 3] + if (i / 3 == i % 3) r.sat else 0f) } }
    fun up(r: Recipe) = FloatArray(3) { r.dark[it] + (r.bright[it] * r.light - r.dark[it]) * (1 - r.contrast) * .5f }
}

private const val RECIPES = """
# --- basic
Clear|ba tr|1.1 1.08 1.02|000000|FFFFFF
Clean Expose|ba tr|1.05 1.04 1.1|040404|FFFFFF
True Tone|ba|1.02 1.03 1|000000|FFFDF8
Natural Boost|ba tr|1.18 1.05 1.02|020202|FFFEFB
Soft Light|ba po|1 .92 1.06|0A0A0C|FFFFFF
Crisp|ba|1.12 1.18 1|000000|FFFFFF
4K|ba tr|1.08 1.077 .93|000000|FFFFFF
Smooth|ba|.96 .88 1.04|0C0C0C|FFFFFF
Hue Plus|ba vv|1.35 1.04 1|000000|FFFFFF
Dim Room|ba|.95 1.05 .84|000000|FFFFFF
Day Light|ba|1.06 1.02 1.12|020202|FFFCF2
White Balance|ba|1 1.02 1.04|000004|FBFDFF
Contrast Pop|ba|1.1 1.28 1.02|000000|FFFFFF
Faded|ba re|.86 .8 1|161616|F6F4F0
Pastel|ba|.82 .82 1.08|1A1620|FFFAFC
Deep Tone|ba|1.15 1.2 .94|000000|FFFDFA
Studio|ba po|1.04 1.1 1.06|030303|FFFEFC
# --- cinematic
Teal And Orange|ci tr|1.2 1.12 1|00121A|FFEBD2
Cine Rich|ci tr|1.15 1.15 .98|04080C|FFF0DC
Cine Soft|ci|.92 .92 1.02|10161A|FAF0E2
Cine Grain Gold|ci|.9 1.05 .98|0C0804|FFE8C0
Blockbuster|ci tr|1.1 1.22 .98|000C16|FFE4C4
Matrix Green|ci|.6 1.15 .95|001206|DCFFD2
Desert Epic|ci|.75 1.12 1.02|120800|FFE0B0
Cold War|ci co|.55 1.12 .96|04101A|E4F0FF
Night Hero|ci ni|.8 1.2 .88|000A1C|D8E6FF
Movie Blue|ci co|.85 1.1 .97|001024|F0F4FF
Movie Green|ci|.82 1.08 .96|021008|F2FFE8
Movie Gold|ci wa|.95 1.1 1|0E0600|FFE9BE
Muted Horizon|ci|.6 .95 1|10141A|F4ECE0
Dark Film|ci|.8 1.2 .84|000000|F2EAE0
Neutral Film|ci|.88 1.02 1|080808|F8F4EC
Silver Screen|ci bw|.25 1.15 1.02|06080A|F4F6F8
Space Epic|ci|.9 1.25 .92|020018|E8E4FF
Western|ci re|.7 1.1 1.02|180A00|FFE4B4
Thriller|ci ho|.5 1.25 .86|00080A|E0ECE6
Drama Red|ci rd|.9 1.2 .92|140004|FFE8DC
Lost City|ci|.95 1.05 .95|0A0420|FFD8E4
Soft Cinema|ci|.9 .9 1.03|0E1216|FFF4E6
Trailer|ci|.85 1.3 .94|000608|F8F0E4
Aegean|ci tv|1.08 1.02 1.02|001A20|FFF4E0
# --- retro
Retro War|re|.55 1.05 .98|1A1408|F0E4C0
Retro Halo|re|.85 .88 1.06|20140E|FFF0D0
Retro Bright|re|1 .9 1.1|160E08|FFF6DA
Retro Blue|re co|.75 .9 1|0C1626|E8EEF0
Retro Green|re|.75 .92 .98|0E180C|ECF2D0
Retro Lime|re|.95 .95 1.02|0A1404|F4FFC8
Retro Pink|re lo|.85 .9 1.02|241018|FFE8E6
Old TV Teal|re|.7 .95 .98|04201E|E6F4E4
Seventies|re wa|.9 .92 1|220E00|FFE2A8
Eighties|re|1.15 1.05 1|180428|FFE0F0
Polaroid|re tr|.85 .86 1.05|14181E|FFF4DC
Budapest|re|.9 .92 1.04|28101C|FFE4DC
Warm Nostalgia|re wa|.85 .9 1.02|1E1006|FFEAC4
Faded Glow|re|.7 .8 1.06|201C18|FFF6E6
Wash Out|re|.5 .74 1.08|262422|FAF6EE
Vinyl|re|.8 1.08 .94|120A04|F6E6CC
Memory Lane|re|.65 .86 1.04|1C1612|FFF2DA
Citrus Memory|re|1.05 .94 1.04|141002|FFF4B8
Dusty Road|re|.6 .96 1|1A140C|F6E8CE
Tape Warm|re|.9 .94 .98|1C0C0C|FFE6CA
Tape Cool|re co|.8 .94 .98|0A1220|E6F0F6
Amber Print|re wa|.7 1 1|1A0C00|FFDDA0
Rust|re|.7 1.1 .96|180800|FFD8B8
Classic Film|re tr|.9 1.04 1|0A0A08|FFF6E4
Timeless|re|.4 1 1.02|140E08|F8EEDC
Sicily|re tv|1.05 1 1.02|0A0C02|FFF0C4
Bronze Sun|re wa|.8 1.05 1|180A02|FFDCAA
Camera Noir|re bw|.1 1.12 .98|0C0A08|F4EEE4
# --- portrait
Nature Skin|po tr|1.02 .98 1.06|060404|FFF6F0
Creamy Skin|po|.94 .9 1.08|120E0C|FFF4EA
Peach Skin|po|1.04 .96 1.06|0A0404|FFEEE2
Rose Skin|po lo|1 .95 1.06|100608|FFEEEE
Porcelain|po|.85 .9 1.12|0C0C10|FCFAFF
Honey Skin|po wa|1.05 1 1.02|0A0600|FFECD0
Golden Era|po wa|.98 1.02 1.02|100800|FFE8C4
Soft Matte|po|.88 .84 1.04|181618|FBF6F2
Blush Bloom|po lo|1.02 .92 1.06|160A10|FFECEC
Choco|po|.8 1.08 .94|140A04|FCE8D4
Sienna|po|.85 1.05 .98|160A04|FFE4CC
Azure Shine|po co|1 1.02 1.05|000814|F2FAFF
Cozy Portrait|po id|.92 .95 1|140C06|FFF0DA
Vibrant Portrait|po|1.25 1.05 1.03|020202|FFF8F2
Stormy Gray|po|.45 1.05 .98|0A0C10|EEF0F4
Red Brown|po|.85 1.08 .95|180604|FFE4D4
Glow Skin|po tr|1.02 .9 1.12|0E0A0A|FFF8F4
Fashion Cover|po st|.9 1.18 1.05|020204|FFFAF8
Baby Soft|po|.92 .84 1.12|181418|FFFAF8
Tan Tone|po|.95 1.04 .98|100802|FFE6C8
# --- food
Fresh Dish|fo tr|1.25 1.06 1.05|020200|FFFDF2
Delicious|fo|1.3 1.08 1.03|060200|FFF6E0
Creamy Food|fo|1.05 .94 1.08|0E0A06|FFF8E8
Golden Toast|fo wa|1.12 1.06 1.02|0C0400|FFEAC0
Spicy Plate|fo|1.35 1.12 1|0C0000|FFECD6
Green Salad|fo|1.3 1.04 1.05|000400|F8FFEC
Sweet Dessert|fo|1.12 .95 1.08|10060A|FFF2F0
Coffee Time|fo|.8 1.06 .96|140A04|FCE8D0
Berry|fo|1.25 1.05 1.02|0A0010|FFF0F6
Street Food|fo|1.2 1.14 1|080400|FFF0D2
Honey Glaze|fo wa|1.1 1.04 1.02|0E0600|FFE6AE
Lime Fresh|fo|1.25 1.02 1.06|020600|FAFFDC
Tea Time|fo|.9 1 1|140A02|FFEACA
Ice Cream|fo|1.05 .88 1.1|140E18|FFF6FA
# --- travel
Blue Skies|tv tr|1.22 1.05 1.04|000410|F6FCFF
Hawaii|tv|1.28 1.04 1.05|001014|FFF6E2
Coastal|tv co|1.08 .98 1.06|021218|F6FCFC
Solar Glow|tv wa|1.12 1 1.06|0C0400|FFF0CC
Alpine|tv co|1.05 1.08 1.04|000A12|F6FAFF
Safari|tv|1 1.08 1|120A00|FFECC4
Desert Sand|tv wa|.9 1.02 1.04|120A02|FFE8C2
Island Time|tv|1.25 1 1.06|001416|FFF8E8
City Break|tv|1.05 1.14 1|020610|FFF6EC
Road Trip|tv|1.08 1 1.02|0E0A04|FFF2D8
Mountain Air|tv|1.05 1.06 1.05|000810|F8FCFF
Beach Day|tv|1.15 .96 1.1|04100E|FFFAEC
Lagoon|tv co|1.15 1.04 1.02|00161C|F0FFFC
Temple Gold|tv in|1.05 1.08 1|100600|FFE6B6
Old Town|tv re|.85 1 1|140C06|FFEED4
Santorini|tv|1.15 1.06 1.08|000824|FFFFFF
# --- scenery
Forest Amber|sc au|.95 1.06 .98|080A00|FFECC4
Emerald|sc|1.15 1.08 .98|001006|F2FFEE
Green Field|sc|1.28 1.04 1.03|000600|FAFFEA
Grass Whisper|sc|1.05 .94 1.04|0A1206|F8FFE6
Sun Ray|sc wa|1.1 1 1.06|0A0600|FFF2CA
Sunrise|sc wa|1.12 1 1.02|180606|FFE8C8
Golden Hour|sc tr wa|1.12 1.04 1.02|120400|FFE2B0
Before Dawn|sc|.85 1.02 .9|0A0C24|FFE6E4
Violet Eve|sc|1 1.04 .95|14062A|FFE8F0
Lilac Sky|sc|.98 .95 1.04|160E26|FAF0FF
Ocean Deep|sc co|1.05 1.1 .94|001022|E8FAFF
Misty Wood|sc|.65 .88 1.02|141C1A|F0F4EE
Spring Bloom|sc|1.22 .98 1.08|0A0608|FFFCF4
Lavender Field|sc|1.05 .96 1.03|120A22|FBF2FF
Meadow|sc|1.18 1 1.05|060800|FFFFE4
Rainy Day|sc co|.6 .98 .96|0C1218|E8F0F4
Storm Cloud|sc|.5 1.15 .9|060A10|E2E8F0
Lake Mirror|sc co|1.02 1.02 1.04|000E18|F2FCFF
# --- night
Night Out|ni tr|1.1 1.16 1|06001A|FFF0F0
Neon Night|ni|1.45 1.15 1.02|0C0028|FFE8FF
City Lights|ni|1.15 1.18 1.02|000618|FFF0D2
Cobalt Night|ni co|.95 1.12 .94|000A2A|E0EEFF
Purple Night|ni|1.1 1.1 .95|12002A|F6E4FF
Street Lamp|ni wa|.95 1.14 .96|0A0400|FFDEA2
Midnight|ni|.75 1.18 .86|00061A|D8E2FF
Moon Glow|ni|.6 1.05 .98|060C1C|E8EEFF
Club|ni|1.4 1.2 1|14001E|FFE0F8
Taxi Yellow|ni|1.1 1.15 .98|040408|FFE88A
Tokyo|ni|1.25 1.12 .98|0A0024|E8FFFF
Bonfire|ni|1.1 1.14 .95|100200|FFD8A0
# --- love
Rose Petal|lo|1.02 .94 1.05|1A080E|FFEAEA
Pink Amour|lo tr|1.08 .92 1.06|200C1A|FFE6EE
Sweet Glow|lo|1 .88 1.1|180C12|FFF2F0
Valentine|lo rd|1.15 1.04 1|1A0008|FFE6E4
Romance Gold|lo wa|.98 .96 1.04|180A06|FFEACC
First Date|lo|.95 .92 1.06|140E16|FFF0F0
Lilac Love|lo|.95 .9 1.06|18102A|FCEEFF
Wedding White|lo|.9 .92 1.14|0C0A0A|FFFEFC
Wedding Gold|lo|.95 1 1.06|0E0800|FFF0D0
Cherry|lo|1.12 1 1.02|180010|FFEEF2
Dreamy|lo|.9 .82 1.1|1E1620|FFF6F6
Love Letter|lo re|.6 .92 1.02|1E1210|FFEEDC
# --- style
Urban Edge|st tr|.75 1.25 1|020408|F8F6F2
Magazine|st|.95 1.2 1.05|020204|FFFCF8
Street Style|st|.85 1.2 .98|04060A|FFF2E2
Bold|st|1.35 1.25 1|000000|FFFFFF
Cyber|st ni|1.3 1.18 1|00081E|FFE4FF
Quantum|st|1.2 1.15 1|0A0020|E4FFFC
Color Shift|st|1.15 1.05 1|100022|F0FFDC
Acid Pop|st|1.6 1.15 1|04000A|FAFFD0
Blue Bear|st co|1 1.08 1|000A20|F2F8FF
Dynamic|st|1.22 1.24 1|020202|FFFCF6
Glossy|st|1.15 1.18 1.08|000002|FFFFFF
Double Life|st|1.1 1.1 .98|001A1E|FFE0DA
Ash|st|.35 1.1 1|080A0C|F2F2F0
Bleach|st|.55 1.3 1.08|060606|FFFEFA
Ink Blue|st|.4 1.2 .98|00081A|F4F6FF
Copper|st wa|.75 1.12 .98|100600|FFDCBC
# --- instagram jaisa
Party Pulse|ig|1.3 1.12 1.03|0C0014|FFF2F8
New Horizon|ig|1.05 .98 1.04|0A1018|FFF0DE
Magenta Coast|ig|1.15 1 1.02|1C0424|FFECE8
Deep Ocean|ig co|1.05 1.08 .97|001420|ECFAFF
Valley Breeze|ig|1.02 .95 1.05|0C1208|FFFBE6
Oceanic|ig co|1.1 1.02 1|00181E|F2FFFC
Monet Mist|ig|.85 .86 1.06|161A24|FBF4FA
Starlit Lagoon|ig|1.05 1.06 .96|000C26|EAFCFF
Citrus Glow|ig wa|1.15 1 1.06|0A0800|FFF4C2
Coastal Vibe|ig tr|1.06 .94 1.06|0A1416|FFF6EA
Velvet Night|ig ni|.95 1.12 .92|10041E|F8E8F4
Sunlit|ig wa|1.08 .98 1.08|0C0600|FFF6DA
Serene|ig|.92 .9 1.06|101618|FAFAF4
Azure Glen|ig|1.08 1.02 1.02|001216|F6FFEE
# --- vibe
Good Vibe|vi tr|1.18 1.02 1.05|0C0406|FFF4E0
Chill|vi co|.85 .92 1.02|0C1420|F0F6FA
Summer Vibe|vi|1.22 1 1.08|0A0600|FFF6D4
Lo Fi|vi|.8 .9 .98|180E20|FAE8DA
Vapor|vi|1.2 .98 1|1E0634|E8F4FF
Moody|vi tr|.7 1.12 .92|0A0C0E|F4E8DA
Calm|vi|.88 .9 1.05|0E1412|FAFAF0
Sunday|vi|.98 .92 1.08|120C08|FFF6E6
Indie|vi|.85 .92 1|1A1018|FFF0D4
Mellow|vi|.8 .86 1.04|18140E|FFF2DC
# --- indoor
Cozy Home|id wa|.95 .98 1.04|100802|FFEED0
Lamp Light|id wa|.98 1.02 1|0E0400|FFE6BA
Window Light|id|1 .98 1.1|040608|FFFEF8
Cafe|id|.85 1.02 .98|140A04|FFECD0
White Room|id|.92 .94 1.14|060608|FFFFFF
Reading|id|.8 .95 1.02|140E08|FFF2DA
Kitchen|id|1.12 1.02 1.06|040200|FFFAEC
Candle Light|id|.95 1.08 .92|120400|FFDC9E
# --- sports
Match Energy|sp tr|1.22 1.2 1.03|000208|FFFAF2
Champion|sp|1.15 1.22 1.02|040200|FFF2D6
Stadium|sp|1.2 1.18 1.05|000400|F8FFFA
Speed Quest|sp|1.05 1.25 .98|000814|F6F8FF
Thrill Ride|sp|1.3 1.2 1|0A0000|FFF2E0
Gym Hard|sp|.6 1.3 .95|040608|F4F2EE
Power Red|sp rd|1.1 1.22 .98|160000|FFF0EA
Aqua Sport|sp|1.18 1.12 1.03|000E1A|F2FFFF
# --- autumn
Olive Dusk|au|.75 1 .96|0C0E02|F8ECC8
Amber Dream|au|1.02 .98 1.02|160800|FFE4B0
Autumn Glow|au|1.08 1.04 1|140600|FFE2B4
Faded Autumn|au|.7 .86 1.02|1E140A|FAEAD0
Golden Leaf|au|1.05 1.04 1.02|100800|FFE49E
Mist Trail|au|.6 .9 1|141814|F2ECDC
Maple|au rd|1.12 1.06 .98|180400|FFDEBC
Harvest|au|.98 1.05 1|140A00|FFE6AA
Pumpkin|au|1.15 1.06 .98|140500|FFDCA4
# --- winter
First Snow|wi co|.85 .96 1.12|040A12|FAFDFF
Frozen Veil|wi co|.6 .95 1.08|0A1620|F2FAFF
Icy Dawn|wi|.8 .96 1.06|0E1224|FFF2F4
Moon Frost|wi|.5 1.04 1|061022|ECF2FF
Arctic Teal|wi co|.8 1.02 1.02|00181E|EEFCFF
Lavender Snow|wi|.8 .92 1.08|120E24|FBF6FF
Rose Frost|wi|.85 .92 1.08|180E16|FFF4F6
Mint Snow|wi|.8 .94 1.08|061614|F4FFFA
Honey Frost|wi|.85 .95 1.06|0C0C12|FFF4E0
Porcelain Snow|wi|.6 .92 1.14|080A0E|FFFFFF
Winter Mist|wi|.5 .84 1.06|161C22|F6FAFC
# --- christmas
Christmas Red|xm rd|1.15 1.08 1|140002|FFF0DC
Candy Cane|xm|1.2 1.04 1.05|0E0004|FFFAF6
Golden Noel|xm wa|1 1.04 1.02|120600|FFE6B2
Pine Green|xm|1 1.08 .96|001008|F8F6E2
Silent Night|xm ni|.7 1.1 .9|000A20|EAEEFF
Festive|xm tr|1.2 1.06 1.03|0A0404|FFF2D8
Gingerbread|xm|.85 1.04 1|160A02|FFE6C6
Snow Cheer|xm|1 .98 1.12|04060C|FFFFFF
Holly|xm|1.15 1.1 .98|0A0402|F6FFE8
Rose Champagne|xm|.9 .94 1.06|180E0C|FFF0E2
Fireplace|xm|1.02 1.1 .94|140400|FFD8A2
# --- horror
Blood Shade|ho rd|.55 1.25 .86|1A0000|FFDCD2
Witching|ho|.6 1.2 .86|0A0418|E4F0DC
Ghost Story|ho|.2 1.15 .92|060C0E|E2EEEE
Toxic|ho|.8 1.2 .92|021400|E6FFB8
Crimson Night|ho rd|.7 1.25 .84|1C0004|FFD4D0
Dead Army|ho|.4 1.15 .92|0C0E04|ECEBD0
Haunted|ho|.35 1.2 .84|040A14|DCE4EA
Silent Dread|ho|.3 1.1 .88|0C0C0A|E6E2D4
Dark Abyss|ho|.6 1.35 .8|000004|E4E8F0
Virus|ho|.55 1.18 .9|081400|F0FFC4
Grave|ho|.25 1.2 .84|0A0C0A|DEE2D8
Halloween|ho|1 1.18 .9|140018|FFD49A
# --- kaala safed
Mono Grace|bw tr|0 1.02 1.04|080808|FFFFFF
Mono Contrast|bw|0 1.35 1.02|000000|FFFFFF
Classic Noir|bw|0 1.28 .94|000000|F6F6F6
Silver|bw|0 1.05 1.08|0A0C0E|FAFCFF
Warm Mono|bw|0 1.05 1.02|100A06|FFF6EA
Cool Mono|bw|0 1.08 1|060A12|F2F6FF
Matte Mono|bw|0 .85 1.02|1C1C1C|F4F4F4
Ink Well|bw|0 1.45 .98|000000|FFFFFF
Selenium|bw|0 1.1 .98|0E0810|F6F0F4
Pencil Gray|bw|0 .92 1.1|141414|FFFFFF
Tint Sepia|bw re|0 1.02 1|1A0E04|FFECCC
Half Colour|bw|.35 1.08 1.02|060606|FCFCFA
Charcoal|bw|0 1.2 .86|040404|E8E8E8
Blue Print|bw|0 1.12 .98|001030|EAF4FF
# --- india
Desi Gold|in tr|1.12 1.06 1.02|100500|FFE8B4
Holi|in|1.5 1.05 1.05|080008|FFFAFA
Diwali Night|in ni|1.15 1.12 .98|100400|FFE2A6
Monsoon|in|.9 1 .97|001210|F0FCEE
Mughal|in re|.8 1.05 .98|160A02|FFE4BA
Kesari|in|1.12 1.04 1.02|160600|FFE0AE
Mehndi|in|.9 1.02 .98|0C0C00|FFF0C8
Shaadi|in lo|1.15 1.04 1.04|120004|FFEED2
Rajwada|in|1 1.1 .98|140606|FFE4B8
Village Morning|in|1 .96 1.05|100C02|FFF2CE
Bollywood|in ci|1.28 1.14 1.02|080008|FFF0DC
Marigold|in|1.2 1.02 1.03|0E0600|FFECA8
# --- garam, thanda, chatak, laal
Warm Gold|wa|1.05 1.02 1.02|0C0600|FFE8B8
Warm Haze|wa|.85 .86 1.05|1C1008|FFF0D6
Toasty|wa|1 1.04 1|120800|FFE6C0
Cool Breeze|co|1 1 1.04|000A14|F2FAFF
Cool Pop|co tr|1.2 1.1 1.02|000816|F4FAFF
Steel|co|.5 1.18 .98|060C14|F0F4FA
Cyan Mood|co|.85 1.05 .98|00161C|EAFFFF
Vivid Colour|vv tr|1.45 1.08 1.02|000000|FFFFFF
Vigor|vv|1.35 1.15 1|020000|FFFEF6
Juicy|vv|1.5 1.04 1.05|040002|FFFFF8
Rainbow|vv|1.6 1.05 1.03|000006|FFFFFC
Tropical|vv|1.42 1.06 1.05|000A08|FFFAE8
Scarlet|rd|.85 1.1 .98|1C0204|FFE2DA
Ruby|rd|1.1 1.12 .95|1E0008|FFE4E4
Burgundy|rd|.8 1.1 .9|1C040C|FAE0DC
Red Earth|rd|.75 1.08 .97|1A0800|FFDCC2
"""

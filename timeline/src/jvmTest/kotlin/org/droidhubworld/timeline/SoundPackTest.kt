package org.droidhubworld.timeline

import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.Shelves
import java.io.File
import javax.sound.sampled.AudioSystem
import kotlin.math.abs
import kotlin.test.*

/** App ke saath aane wali awaazein: soochi, samooh aur file teeno mel khayein; koi khali, phati ya "tak" wali na ho. */
class SoundPackTest {
    private val folder = File("../assets/sounds")
    @Test fun everySoundIsReal() {
        val rows = File(folder, "index.txt").readLines().map { it.split('|') }; val kinds = Shelves.SOUNDS + Shelves.SOUNDS_MORE
        assertEquals(rows.size, rows.map { it[0] }.toSet().size); assertEquals(rows.map { it[0] }.toSet(), folder.list()!!.filter { it.endsWith(".wav") || it.endsWith(".m4a") }.toSet())
        assertTrue(rows.all { it[1] in kinds }, rows.filter { it[1] !in kinds }.toString()); for (k in kinds) assertTrue(rows.count { it[1] == k } >= 3, k)
        // purani 15 .wav (purane projects inka naam rakhte hain), naye samooh .m4a
        assertTrue(rows.all { it[0].endsWith(if (it[1] in Shelves.SOUNDS) ".wav" else ".m4a") })
        for ((name, _, seconds) in rows.filter { it[0].endsWith(".m4a") }) { val b = File(folder, name).readBytes(); assertEquals("ftyp", String(b, 4, 4, Charsets.ISO_8859_1), name); assertTrue(b.size > 900 && seconds.toDouble() in .02..4.0, "$name ${b.size}") }
        for ((name, _, seconds) in rows.filter { it[0].endsWith(".wav") }) AudioSystem.getAudioInputStream(File(folder, name)).use { a -> val b = a.readAllBytes(); val x = ShortArray(b.size / 2) { ((b[it * 2 + 1].toInt() shl 8) or (b[it * 2].toInt() and 255)).toShort() }
            assertEquals(seconds.toDouble(), x.size / a.format.sampleRate.toDouble(), .02, name); val top = x.maxOf { abs(it.toInt()) }; assertTrue(top in 7000..32000, "$name $top") }
    }
    @Test fun phoneNamesMatchKinds() = assertEquals(Shelves.SOUNDS_MORE.size, EditorLabels().prop(Prop.SOUND_KINDS).split(',').size)
}

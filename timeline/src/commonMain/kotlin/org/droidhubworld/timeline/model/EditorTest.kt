package org.droidhubworld.timeline.model

/** Do bhasha ki likhai. */
data class Told(val hi: String, val en: String) { operator fun get(hindi: Boolean) = if (hindi) hi else en }

/** Editor ka ek test (server ki `tests.json`): kadam, kya dikhna chahiye, aur pichhla nateeja (ok / bad / change / retest / khali). */
data class EditorTest(val id: String, val group: Told, val name: Told, val where: Told, val steps: List<Told>, val expect: Told, val status: String = "") {
    /** Card ke panne: har kadam, phir "aisa dikhna chahiye". */
    val pages get() = steps.size + 1
    fun page(i: Int, hindi: Boolean) = (steps.getOrNull(i) ?: expect)[hindi].replace("**", "")
    /** Us panne par bolne ki baat; pehle panne par naam aur jagah bhi. */
    fun spoken(i: Int, hindi: Boolean, step: String, place: String, seen: String): String = Spoken.plain(
        (if (i == 0) "${name[hindi]}. $place: ${where[hindi]}. " else "") + (if (i < steps.size) "$step ${i + 1}: " else "$seen: ") + page(i, hindi), hindi)
    val todo get() = status.isEmpty() || status == "retest"
}

/** Likhai ke nishaan ki jagah bolne wale shabd. Website par yahi suchi `lib/speakText.js` me hai. */
object Spoken {
    private val HI = mapOf("→" to ", फिर ", "%" to " प्रतिशत", "°" to " डिग्री", "=" to " मतलब ", "&" to " और ", "＋" to " प्लस ", "−" to " माइनस ", "▶" to " play बटन ", "◀" to " पीछे वाला बटन ", "✕" to " बंद करने वाला बटन ",
        "↶" to " undo बटन ", "↷" to " redo बटन ", "✂" to " split बटन ", "◆" to " keyframe ", "◇" to " keyframe बटन ", "⋮" to " तीन बिंदु वाला menu ", "⛶" to " पूरी screen बटन ", "🗑" to " delete बटन ", "🔖" to " पसंदीदा बटन ", "🔍" to " खोज बटन ", "↺" to " reset बटन ", "⧓" to " जोड़ वाला बटन ")
    private val EN = mapOf("→" to ", then ", "%" to " percent", "°" to " degrees", "=" to " means ", "&" to " and ", "＋" to " plus ", "−" to " minus ", "▶" to " play button ", "◀" to " back button ", "✕" to " close button ",
        "↶" to " undo button ", "↷" to " redo button ", "✂" to " split button ", "◆" to " keyframe ", "◇" to " keyframe button ", "⋮" to " three dot menu ", "⛶" to " full screen button ", "🗑" to " delete button ", "🔖" to " bookmark button ", "🔍" to " search button ", "↺" to " reset button ", "⧓" to " joint button ")
    private val RATIO = Regex("(\\d)\\s*:\\s*(\\d)"); private val SLASH = Regex("\\s*/\\s*"); private val GAP = Regex("\\s+"); private val LOOSE = Regex("\\s+([,.।;:?!])"); private val TWICE = Regex("([,:;.।])\\s*,")
    fun plain(text: String, hindi: Boolean): String {
        var s = text.replace("**", ""); for ((k, v) in if (hindi) HI else EN) s = s.replace(k, v)
        s = s.replace(RATIO, if (hindi) "$1 बाय $2" else "$1 by $2").replace(SLASH, if (hindi) " या " else " or ")
        return s.replace(LOOSE, "$1").replace(TWICE, "$1").replace(GAP, " ").trim()
    }
}

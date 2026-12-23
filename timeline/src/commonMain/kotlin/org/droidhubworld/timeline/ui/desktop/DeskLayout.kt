package org.droidhubworld.timeline.ui.desktop

import androidx.compose.ui.graphics.Color
import org.droidhubworld.timeline.ui.BeatCache
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Baayen panel ke hisse. */
internal enum class Dock { MEDIA, AUDIO, VOICE, TEXT, STICKERS, EFFECTS, TRANSITIONS, PRESETS }

/** Inspector (daayan panel) ke tabs, isi kram me. */
internal enum class Inspect { BASIC, MOTION, ADJUST, SPEED, MASK }

/** View / Window menu ke chunav: kaun se panel dikhein, samay kaise dikhe. App band hone tak yaad rehte hain. */
/** Beat dot ke rang: peela, cyan, safed, laal. */
internal val BEAT_COLORS = listOf(Color(0xFFFFD60A), Color(0xFF00E5FF), Color.White, Color(0xFFFF453A))

internal object DeskLayout {
    var media by mutableStateOf(true)
    var preview by mutableStateOf(true)
    var inspector by mutableStateOf(true)
    var timeline by mutableStateOf(true)
    /** Preview par grid aur surakshit ghera. */
    var safe by mutableStateOf(false)
    /** Window ke andar wale menu me kaun sa khula hai (Windows, Ubuntu); -1 = koi nahi. */
    var menu by mutableStateOf(-1)
    /** Samay me frame bhi. */
    var frames by mutableStateOf(true)

    /** Baayen panel me kya khula hai; `tab` har hisse ka apna. */
    var dock by mutableStateOf(Dock.MEDIA)
        private set
    private val tabs = mutableStateMapOf<Dock, Int>()
    fun tab(d: Dock) = tabs[d] ?: 0
    fun open(d: Dock, tab: Int? = null) { dock = d; if (tab != null) tabs[d] = tab; media = true }

    /** Daayen Inspector me kaun sa tab khula hai (chuni clip badalne par bhi wahi rahta hai). */
    var inspect by mutableStateOf(Inspect.BASIC)
    fun open(i: Inspect) { inspect = i; inspector = true }

    /** Chuna hua text / effect / transition / preset; koi clip, overlay ya awaaz chunte hi `EditorCore` ise hata deta hai. */
    var part by mutableStateOf<Picked?>(null)
    /** Text Inspector ka khula tab (0 Basic, 1 Style, 2 Animation). */
    var textTab by mutableStateOf(0)
    /** Badhta hai = matn wale khane me keyboard lao (preview par text ko do baar click). */
    var typing by mutableStateOf(0)
    /** Adjust tab ke andar: 0 Color, 1 Curves, 2 Wheels. */
    var color by mutableStateOf(0)

    /** Timeline par beat ke dot, aur unse chipakna. */
    var beats by mutableStateOf(true)
    var snap by mutableStateOf(true)
    /** Dot ka rang (`BEAT_COLORS` me). */
    var dot by mutableStateOf(0)
    /** Audio Inspector ka khula tab (0 Basic, 1 Beat Sync, 2 Cleanup & EQ, 3 Voice). */
    var soundTab by mutableStateOf(0)
    /** Background ka Inspector khula hai, uska tab, aur preview par rang chuna ja raha hai. */
    /** Panel ki chaudai / timeline ki unchai (dp); 0 = apne aap. */
    var leftWidth by mutableStateOf(0f)
    var rightWidth by mutableStateOf(0f)
    var belowHeight by mutableStateOf(0f)
    fun sizes() = "$leftWidth,$rightWidth,$belowHeight"
    fun sizes(saved: String?) { val v = saved?.split(',')?.map { it.toFloatOrNull() ?: 0f }; if (v != null && v.size == 3) { leftWidth = v[0]; rightWidth = v[1]; belowHeight = v[2] } }
    /** Preview ka zoom (1 = Fit), bar-bar chalana, bina aawaz, aur I / O nishaan (second). */
    var view by mutableStateOf(1f)
    var loop by mutableStateOf(false)
    var mute by mutableStateOf(false)
    var markIn by mutableStateOf<Double?>(null)
    var markOut by mutableStateOf<Double?>(null)
    fun markStart(t: Double) { markIn = t; if ((markOut ?: (t + 1)) <= t) markOut = null }
    fun markEnd(t: Double) { markOut = t; if ((markIn ?: (t - 1)) >= t) markIn = null }
    /** Daayen caption editor khula hai, aur uska tab. */
    var captions by mutableStateOf(false)
    var captionTab = 0
    /** Daayen Pro tools: -1 band, 0 soochi, 1.. `ProTool`. */
    var pro by mutableStateOf(-1)
    var back by mutableStateOf(false)
    var backTab by mutableStateOf(0)
    var dropping by mutableStateOf(false)

    /** Kaam ke hisaab se panel: 0 sab, 1 rang, 2 aawaz, 3 text aur caption, 4 sirf dekhna. */
    fun workspace(n: Int) {
        reset(); preview = true; timeline = true; inspector = n != 4; media = n != 1 && n != 4
        captions = false; pro = -1; back = false
        when (n) {
            0 -> { open(Dock.MEDIA); inspect = Inspect.BASIC }
            1 -> { inspect = Inspect.ADJUST; color = 0; rightWidth = 380f }
            2 -> { open(Dock.AUDIO); belowHeight = 420f }
            3 -> open(Dock.TEXT)
        }
        space = n
    }
    var space by mutableStateOf(0)
    /** Ungli wali screen (tablet): pakadne ke kinare chaude. */
    var touch by mutableStateOf(false)

    fun reset() { leftWidth = 0f; rightWidth = 0f; belowHeight = 0f; view = 1f; loop = false; mute = false; markIn = null; markOut = null; captions = false; captionTab = 0; pro = -1; back = false; backTab = 0; dropping = false; soundTab = 0; beats = true; snap = true; dot = 0; BeatCache.every = 1; part = null; textTab = 0; color = 0; inspect = Inspect.BASIC; media = true; preview = true; inspector = true; timeline = true; dock = Dock.MEDIA; tabs.clear() }
}

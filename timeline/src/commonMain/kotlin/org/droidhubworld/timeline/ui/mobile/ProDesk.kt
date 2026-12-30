package org.droidhubworld.timeline.ui.mobile

import org.droidhubworld.timeline.ui.editor.ProJobs
import androidx.compose.runtime.*
import org.droidhubworld.timeline.host.TimelineHost
import org.droidhubworld.timeline.model.Clip
import org.droidhubworld.timeline.model.History
import org.droidhubworld.timeline.model.Timeline
import org.droidhubworld.timeline.model.TimelineModel
import org.droidhubworld.timeline.model.fitted
import org.droidhubworld.timeline.ui.frameShape

/*
 * Phone ke Captions, Background, Ratio, Keyframe, Multi-track aur Beats (design M50–M97, M158–M163) ka ek hi haal,
 * taaki `EditorCore` me ek hi cheez rahe. Sheets: CaptionSheets.kt, BackSheets.kt, KeySheets.kt, TrackSheets.kt.
 */

internal const val PRO_CAPTIONS = 1
internal const val PRO_BACK = 2
internal const val PRO_RATIO = 3
internal const val PRO_KEYS = 4
internal const val PRO_TRACKS = 5
internal const val PRO_BEATS = 6
internal const val PRO_MORE = 7
internal const val PRO_LAYERS = 8
internal const val PRO_COVER = 15
internal const val PRO_COLLAGE = 12   // 9..11 ki jagah doosre popup ke ank (31..33) hain

internal const val CP_EDIT_TAB = 3

/** `open`: PRO_* me se ek. */
internal class ProDesk : SheetDesk() {
    var line by mutableStateOf(-1)               // Captions: chuni line
    var style by mutableStateOf("yellow")        // Captions: naye captions ka roop
    var custom by mutableStateOf(false)          // Background: rang wala panna
    var dropping by mutableStateOf(false)        // Background: rang preview se
    var fit by mutableStateOf<Boolean?>(null)    // Ratio: aakhri baar Fit (true) ya Fill dabaya

    // Collage: chuni cheezein, kaunsa khaancha, grid ka aakar, beech ki jagah, kis pal par
    var pieces by mutableStateOf(emptyList<org.droidhubworld.timeline.model.Collage.Piece?>())   // null = khali block
    var grid by mutableStateOf(-1)               // `Collage.GRIDS`; -1 = abhi chuna nahi
    val cells get() = org.droidhubworld.timeline.model.Collage.GRIDS.getOrNull(grid).orEmpty()
    /** Bana hua collage timeline par kab se kab tak. */
    var span by mutableStateOf(0.0 to 0.0)
    var shape by mutableStateOf("")
    /** Khule Cover popup ka haal, aur preview se badlav. */
    var cover by mutableStateOf<org.droidhubworld.timeline.model.Cover?>(null); var onCover by mutableStateOf<((org.droidhubworld.timeline.model.Cover) -> Unit)?>(null)
    /** Arrange layers: chuna hua effect ya text; null = timeline par chuni overlay. */
    var spot by mutableStateOf<org.droidhubworld.timeline.model.Layers.Spot?>(null)
    var gap by mutableStateOf(.01)
    var from = 0.0
    var onto: Timeline? = null

    fun show(kind: Int, history: History, at: Int = 0) {
        custom = false; dropping = false; fit = null; line = -1; cover = null; spot = null
        history.present.captionStyle.takeIf { it.isNotEmpty() }?.let { style = it }
        begin(kind, history, at)
    }
    override fun close() { dropping = false; super.close() }
    /** Preview par ungli ka kaam sheet ke saath bhi chale (keyframe khinchna, PiP khiskana). */
    val touching get() = open == PRO_KEYS || open == PRO_TRACKS
}

/** Sheet ko editor se jo chahiye. */
internal class ProLink(
    val host: TimelineHost, override val history: History, override val onHistory: (History) -> Unit, val time: Double, val onSeek: (Double) -> Unit,
    /** Nishana: (1 = overlay, 0 = clip), kaunsa. */
    val aim: Pair<Int, Int>?,
    val onClip: (Int) -> Unit, val onOverlay: (Int) -> Unit, val addLayer: () -> Unit, val soon: () -> Unit, val jobs: ProJobs? = null,
    /** Filters / Presets / Adjust wala popup band (`true` = rakho). */ val lookOut: (Boolean) -> Unit = {},
) : SheetLink

/** ✕: khulne se pehle ka haal; chuni hui overlay hi na rahi ho to chunav bhi hatao. */
internal fun ProLink.cancel(desk: ProDesk) = restore(desk) { t -> if (aim?.first == 1 && aim.second >= t.overlays.size) onOverlay(-1) }

/** Playhead wali main clip ka number. */
internal val ProLink.clip get() = if (history.present.clips.isEmpty()) -1 else TimelineModel.sceneAt(history.present, time)

/** `from` ki un clips ko jinhe `which` chune: frame me poora dikhao (Fit) ya frame bharo (Fill). */
internal suspend fun ProLink.fit(desk: ProDesk, whole: Boolean, from: Timeline = history.present, which: (Int, Clip) -> Boolean) {
    var next = from
    from.clips.forEachIndexed { i, c -> if (which(i, c)) next = fitted(next, i, whole, host.resolve(from, c.source)?.let { frameShape(host, it, c.start) }) }
    desk.fit = whole
    commit(desk, next)
}

@Composable
internal fun PhoneProSheet(desk: ProDesk, link: ProLink, kind: Int) = when (kind) {
    PRO_CAPTIONS -> PhoneCaptionSheet(desk, link)
    PRO_BACK -> PhoneBackSheet(desk, link)
    PRO_RATIO -> PhoneRatioSheet(desk, link)
    PRO_KEYS -> PhoneKeySheet(desk, link)
    PRO_TRACKS -> PhoneTracksSheet(desk, link)
    PRO_MORE -> PhoneMoreSheet(desk, link)
    PRO_LAYERS -> PhoneArrangeSheet(desk, link)
    PRO_COLLAGE -> PhoneCollageSheet(desk, link)
    PRO_COVER -> PhoneCoverSheet(desk, link)
    else -> PhoneBeatSheet(desk, link)
}

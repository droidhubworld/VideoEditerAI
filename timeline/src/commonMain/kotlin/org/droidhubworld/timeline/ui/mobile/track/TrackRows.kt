package org.droidhubworld.timeline.ui.mobile.track

import org.droidhubworld.timeline.model.FxTrack
import org.droidhubworld.timeline.model.Timeline
import org.droidhubworld.timeline.model.TimelineModel
import org.droidhubworld.timeline.model.Voices
import org.droidhubworld.timeline.ui.isTake

/**
 * Video ke upar ki pattiyon ka naksha, neeche se: voiceover, awaaz, "Add audio", overlay, text, captions. Khada scroll.
 * `saved` = bina khinche wali timeline (pattiyon ki ginti khinchte waqt na badle), `region` = kitni oonchi jagah.
 */
internal class TrackRows(val shown: Timeline, saved: Timeline, dragging: Boolean, val region: Float, vscroll: Float) {
    val music = shown.music?.takeIf { it.isNotBlank() }
    val words = shown.clips.any { it.texts.isNotEmpty() }
    val said = shown.captionStyle.isNotEmpty() && shown.captions.isNotEmpty()
    val wordRow = words || shown.clips.isNotEmpty() && !said   // text na ho to "Add text" wali patti
    /** Voiceover (mic) aur baaki awaaz alag pattiyan; `voiceRow[i]` = i-vi aawaz ki patti. */
    val takes: Int
    val voiceRows: Int
    val voiceRow = IntArray(shown.voices.size)
    // "Add audio" wali jagah sirf tab jab koi sound na ho (ya purani ek music ho); ye sound pattiyon ke upar
    val addRow: Boolean
    init {
        val (spoken, others) = shown.voices.indices.partition { isTake(shown.voices[it].source) }
        val spokenRows = Voices.rows(spoken.map { shown.voices[it] })
        val otherRows = Voices.rows(others.map { shown.voices[it] })
        takes = (spokenRows.maxOrNull() ?: -1) + 1
        voiceRows = takes + (otherRows.maxOrNull() ?: -1) + 1
        spoken.forEachIndexed { k, i -> voiceRow[i] = spokenRows[k] }
        others.forEachIndexed { k, i -> voiceRow[i] = takes + otherRows[k] }
        addRow = music != null || others.isEmpty()
    }
    val base = AUDIO_STEP * (voiceRows + if (addRow) 1 else 0) - 1f   // overlay pattiyon ke neeche kitni jagah
    val lanes = TimelineModel.overlayLanes(saved.overlays)
    val count = (lanes.maxOrNull() ?: -1) + 1
    private val textBase = base + ROW * (maxOf(1, count) + if (dragging) 1 else 0)
    fun voiceTop(row: Int) = AUDIO_STEP * row + AUDIO + 1f
    val addTop = voiceTop(voiceRows)
    fun textTop(row: Int) = textBase + AUDIO_STEP * (row + 1)
    fun laneTop(lane: Int) = base + ROW * (lane + 1)
    /** Effects ki patti sabse upar (`fxRow[i]` = i-ve effect ki); effect na hon to jagah nahi leti. */
    val fxRow = FxTrack.rows(shown.fx)
    val fxRows = (fxRow.maxOrNull() ?: -1) + 1
    private val wordRows = (if (wordRow) 1 else 0) + (if (said) 1 else 0)
    fun fxTop(row: Int) = textTop(wordRows + row)
    val vmax = maxOf(0f, textTop(wordRows + fxRows - 1) + TOP_GAP - region)
    private val scrolled = vscroll.coerceIn(0f, vmax)
    /** Neeche se duri -> hisse ke andar y. */
    fun yOf(fromBottom: Float) = region - fromBottom + scrolled
}

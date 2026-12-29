package org.droidhubworld.timeline.ui.mobile.track

import org.droidhubworld.timeline.model.FxTrack
import org.droidhubworld.timeline.model.Timeline
import org.droidhubworld.timeline.model.TimelineModel
import org.droidhubworld.timeline.model.Voices
import org.droidhubworld.timeline.model.Words
import org.droidhubworld.timeline.ui.isTake

internal const val ONLY_FX = 1
internal const val ONLY_TEXT = 2
/** Mode me neeche tairti chhoti patti (kaato, copy, hatao) ki jagah: chuni patti uske peechhe na chhupe. */
internal const val FLOAT = 46f

/**
 * Video ke upar ki pattiyon ka naksha, neeche se: voiceover, awaaz, "Add audio", overlay, text, captions. Khada scroll.
 * `saved` = bina khinche wali timeline (pattiyon ki ginti khinchte waqt na badle), `region` = kitni oonchi jagah.
 */
internal class TrackRows(val shown: Timeline, saved: Timeline, dragging: Boolean, val region: Float, vscroll: Float,
    /** Effects / text mode (`ONLY_*`): sirf wahi pattiyan, main video ke NEECHE, upar se neeche. */
    private val mode: Int = 0) {
    val only = mode != 0
    val music = shown.music?.takeIf { it.isNotBlank() }
    val words = shown.clips.any { it.texts.isNotEmpty() } || shown.words.isNotEmpty()
    val wordLane = Words.lanes(shown)
    val said = !only && shown.captionStyle.isNotEmpty() && shown.captions.isNotEmpty()
    val wordRow = mode != ONLY_FX && (words || shown.clips.isNotEmpty() && !said)   // text na ho to "Add text" wali patti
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
        takes = if (only) 0 else (spokenRows.maxOrNull() ?: -1) + 1
        voiceRows = if (only) 0 else takes + (otherRows.maxOrNull() ?: -1) + 1
        spoken.forEachIndexed { k, i -> voiceRow[i] = spokenRows[k] }
        others.forEachIndexed { k, i -> voiceRow[i] = takes + otherRows[k] }
        addRow = !only && (music != null || others.isEmpty())
    }
    val base = AUDIO_STEP * (voiceRows + if (addRow) 1 else 0) - 1f   // overlay pattiyon ke neeche kitni jagah
    val lanes = TimelineModel.overlayLanes(saved.overlays)
    val count = if (only) 0 else (lanes.maxOrNull() ?: -1) + 1
    private val textBase = if (only) -1f else base + ROW * (maxOf(1, count) + if (dragging) 1 else 0)
    fun voiceTop(row: Int) = AUDIO_STEP * row + AUDIO + 1f
    val addTop = voiceTop(voiceRows)
    fun textTop(row: Int) = textBase + AUDIO_STEP * (row + 1)
    fun laneTop(lane: Int) = base + ROW * (lane + 1)
    /** Effects ki patti sabse upar (`fxRow[i]` = i-ve effect ki); effect na hon to jagah nahi leti. */
    val fxRow = FxTrack.rows(shown.fx)
    val fxRows = if (mode == ONLY_TEXT) 0 else (fxRow.maxOrNull() ?: -1) + 1
    /** Text ki kitni pattiyan; captions unke upar. */
    val textRows = if (!wordRow) 0 else maxOf(1, (wordLane.maxOrNull() ?: 0) + 1)
    private val wordRows = textRows + (if (said) 1 else 0)
    fun fxTop(row: Int) = textTop(wordRows + row)
    /** Saari upar wali pattiyon ki kul unchai. */
    val height = textTop(wordRows + fxRows - 1)
    /** Jis par kaam ho raha hai uski patti (neeche se duri); koi nahi to null. */
    fun aimed(overlay: Int, voice: Int, fx: Int, look: Int, word: Int = -1): Float? = when {
        look == LOOK_TEXT -> textTop(wordLane.getOrElse(word) { 0 })
        look == LOOK_CAPTIONS -> textTop(textRows)
        fx in fxRow.indices -> fxTop(fxRow[fx])
        overlay in lanes.indices -> laneTop(lanes[overlay])
        voice in voiceRow.indices -> voiceTop(voiceRow[voice])
        look == LOOK_SOUND -> if (voiceRows > 0) voiceTop(voiceRows - 1) else addTop
        else -> null
    }
    val vmax = maxOf(0f, if (only) AUDIO_STEP * (fxRows + textRows) + FLOAT - region else height + TOP_GAP - region)
    private val scrolled = vscroll.coerceIn(0f, vmax)
    /** Neeche se duri -> hisse ke andar y. */
    fun yOf(fromBottom: Float) = if (only) fromBottom + 1f - AUDIO_STEP - vmax + scrolled else region - fromBottom + scrolled
}

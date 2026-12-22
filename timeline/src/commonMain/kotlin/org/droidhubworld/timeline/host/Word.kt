package org.droidhubworld.timeline.host

/** `EditorLabels.deskMenu` ke shabd, usi kram me. */
enum class Word { OPEN, RECENT, NO_RECENT, SAVE_AS, QUIT, ALL, BEATS, FRAMES, SAFE,
    PRO, PREVIEW, TIMELINE, TUTORIALS, REPORT, UPDATE, ABOUT, VERSION, ADD, AS_OVERLAY, RENAME, SHOW, DETACH, COMPOUND, FREEZE,
    REPLACE, LINK, RIPPLE, PROPERTIES, REMOVED, PLAY, FRAME_STEP, SECOND_STEP, HOME, END, CLEAR, EXPORT, NEW, IMPORT }

private var words: Pair<String, List<String>> = "" to emptyList()

fun EditorLabels.word(w: Word): String {
    if (words.first != deskMenu) words = deskMenu to deskMenu.split('|')
    return words.second.getOrElse(w.ordinal) { "" }
}

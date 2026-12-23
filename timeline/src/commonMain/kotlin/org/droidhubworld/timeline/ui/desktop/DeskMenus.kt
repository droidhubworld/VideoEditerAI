package org.droidhubworld.timeline.ui.desktop

import androidx.compose.ui.input.key.Key
import androidx.compose.runtime.Composable
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.preview.hasNativePlayer
import org.droidhubworld.timeline.ui.PreviewQuality
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.Icon

/** Menu ke wo kaam jo desktop editor ke apne hain (`EditorCore` ke nahi). */
internal class DeskView(
    val ratio: String, val beats: Boolean, val onBeats: () -> Unit, val fit: () -> Unit, val zoomBy: (Float) -> Unit,
    val shortcuts: () -> Unit, val about: () -> Unit, val quality: (Int) -> Unit,
)

/** Workspace ke naam, `DeskLayout.workspace` ke kram me. */
internal fun spaces(s: EditorLabels) = s.prop(Prop.SPACES).split(',')

private fun one(label: String) = label.replace('\n', ' ')

/** Upar ki patti ke chhah menu. */
@Composable
internal fun deskMenus(state: DeskState, run: DeskCommands, view: DeskView): List<Pair<String, List<MenuEntry>>> {
    val s = LocalEditorLabels.current
    val titles = s.menuTitles.split(',')
    val n = s.menuItems.split(',')
    val desk = s.deskItems.split(',')
    val pro = s.soonPro.split(',')
    val timeline = state.timeline
    val some = timeline.clips.isNotEmpty()
    val picked = state.all || state.overlay in timeline.overlays.indices || state.selected in timeline.clips.indices || state.voicePick in timeline.voices.indices
    val project = state.project
    val free = !state.recording && !state.voice   // record ke dauran sirf band karna chale
    fun item(label: String, enabled: Boolean = true, key: Shortcut? = null, checked: Boolean? = null, anywhere: Boolean = false, click: () -> Unit) = MenuEntry(one(label), enabled && free, key = key, checked = checked, anywhere = anywhere, onClick = click)
    fun later(label: String) = MenuEntry(one(label), free, soon = true, onClick = run.soon)
    fun inside(label: String, items: List<MenuEntry>) = MenuEntry(one(label), free, items = items)
    fun on(name: Word) = s.word(name)
    return listOf(
        titles[0] to listOfNotNull(
            project?.onNew?.let { item(on(Word.NEW), key = DeskKey.NEW, anywhere = true, click = it) },
            project?.onOpen?.let { item(on(Word.OPEN), key = DeskKey.OPEN, anywhere = true, click = it) },
            project?.onOpen?.let { inside(on(Word.RECENT), project.recent.map { (name, go) -> item(name, click = go) }.ifEmpty { listOf(item(on(Word.NO_RECENT), false) {}) }) },
            MENU_LINE,
            project?.let { item(s.save, key = DeskKey.SAVE, anywhere = true, click = it.onSave) },
            project?.onSaveAs?.let { item(on(Word.SAVE_AS), key = DeskKey.SAVE_AS, anywhere = true, click = it) },
            MENU_LINE,
            item(on(Word.IMPORT), key = DeskKey.IMPORT, anywhere = true, click = run.import),
            item(on(Word.EXPORT), state.canExport, DeskKey.EXPORT, anywhere = true, click = run.export),
            project?.save?.let { save -> item(pro[8], some) { run.xml(save) } },
            project?.upload?.let { item(s.prop(Prop.UPLOAD_MENU), click = it) },
            MENU_LINE,
            item(desk[10]) { run.deselect(); DeskLayout.inspector = true },
            project?.onQuit?.let { MenuEntry(on(Word.QUIT), key = DeskKey.QUIT, anywhere = true, onClick = it) },
        ),
        titles[1] to listOf(
            item(n[0], state.history.past.isNotEmpty(), DeskKey.UNDO, click = run.undo),
            item(n[1], state.history.future.isNotEmpty(), DeskKey.REDO, click = run.redo),
            MENU_LINE,
            item(n[10], state.canDelete, DeskKey.CUT, click = run.cut),
            item(n[11], picked, DeskKey.COPY, click = run.copy),
            item(n[12], state.canPaste, DeskKey.PASTE, click = run.paste),
            MENU_LINE,
            item(n[2], state.canSplit, DeskKey.SPLIT, click = run.split),
            item(n[3], state.canDelete, DeskKey.DELETE, click = run.delete),
            item(n[4], picked || state.part?.part == Part.TEXT, DeskKey.DUPLICATE, click = run.duplicate),
            item(on(Word.ALL), some, DeskKey.ALL, click = run.selectAll),
            MENU_LINE,
            item(n[5], click = run.newScene),
        ),
        titles[2] to listOfNotNull(
            item(n[6], some, DeskKey.ZOOM_IN) { view.zoomBy(1.25f) },
            item(n[7], some, DeskKey.ZOOM_OUT) { view.zoomBy(0.8f) },
            item(n[8], some, DeskKey.FIT, click = view.fit),
            MENU_LINE,
            item(n[9], key = DeskKey.FULL, click = run.full),
            item(on(Word.SAFE), checked = DeskLayout.safe) { DeskLayout.safe = !DeskLayout.safe },
            item(s.prop(Prop.MARK_IN), key = Shortcut(Key.I, "I")) { DeskLayout.markStart(state.time) },
            item(s.prop(Prop.MARK_OUT), key = Shortcut(Key.O, "O")) { DeskLayout.markEnd(state.time) },
            item(s.prop(Prop.MARK_CLEAR), DeskLayout.markIn != null || DeskLayout.markOut != null) { DeskLayout.markIn = null; DeskLayout.markOut = null },
            // phone / tablet ka apna player poori saafai par hi chalta hai, wahan ye chunav nahi
            if (hasNativePlayer) null else inside(n[14], s.prop(Prop.PQ_FAST, PreviewQuality.WIDTHS.size).mapIndexed { i, name -> PreviewQuality.WIDTHS[i].let { w -> item(name, checked = PreviewQuality.width == w) { view.quality(w) } } }),
            MENU_LINE,
            item(on(Word.BEATS), checked = view.beats, click = view.onBeats),
            item(on(Word.FRAMES), checked = DeskLayout.frames) { DeskLayout.frames = !DeskLayout.frames },
        ),
        titles[3] to listOfNotNull(
            item(s.textTool) { DeskLayout.open(Dock.TEXT, 0) },
            item(s.soundTool) { DeskLayout.open(Dock.AUDIO) },
            item(s.sticker) { DeskLayout.open(Dock.STICKERS) },
            item(s.overlay, some, click = run.addOverlay),
            item(s.captions) { DeskLayout.open(Dock.TEXT, 1) },
            item(s.voiceover, some, DeskKey.VOICE, click = run.voiceover),
            item(s.prop(Prop.BACK_TITLE), click = run.canvas),
            inside(s.aspectRatio, listOf(item(s.prop(Prop.RT_ORIGINAL)) { run.setRatio(ExportSettings.ORIGINAL) }) + ExportSettings.RATIOS.drop(1).map { r -> item(r, checked = r == view.ratio) { run.setRatio(r) } }),
            MENU_LINE,
            project?.onAutocut?.let { item("Autocut", click = it) },
            project?.onBestClips?.let { item("Best Clips", click = it) },
            MENU_LINE,
            inside(on(Word.PRO), org.droidhubworld.timeline.ui.desktop.inspector.ProTool.entries.filter { it != org.droidhubworld.timeline.ui.desktop.inspector.ProTool.BATCH || project?.onQueue != null }.map { t -> item(s.prop(t.title)) { DeskLayout.pro = t.ordinal + 1; DeskLayout.inspector = true } }),
        ),
        titles[4] to listOf(
            item(desk[0], checked = DeskLayout.media) { DeskLayout.media = !DeskLayout.media },
            item(on(Word.PREVIEW), checked = DeskLayout.preview) { DeskLayout.preview = !DeskLayout.preview },
            item(desk[7], checked = DeskLayout.inspector) { DeskLayout.inspector = !DeskLayout.inspector },
            item(on(Word.TIMELINE), checked = DeskLayout.timeline) { DeskLayout.timeline = !DeskLayout.timeline },
            MENU_LINE,
            item(n[19], click = DeskLayout::reset),
            inside(n[20], spaces(s).mapIndexed { i, name -> item(name, checked = DeskLayout.space == i) { DeskLayout.workspace(i) } }),
        ),
        titles[5] to listOf(
            item(n[15], click = view.shortcuts),
            item(n[16]) { project?.help?.invoke(AppHelp.GUIDE) },
            MENU_LINE,
            item(on(Word.REPORT)) { project?.help?.invoke(AppHelp.REPORT) }, item(on(Word.UPDATE)) { project?.help?.invoke(AppHelp.UPDATES) },
            item(on(Word.ABOUT), click = view.about),
        ),
    ).map { (title, items) -> title to items.filterIndexed { i, e -> e.label.isNotEmpty() || i > 0 && items[i - 1].label.isNotEmpty() && i < items.lastIndex } }
}

/** Timeline par right-click: chuni hui clip / overlay / awaaz (ya sab) ke kaam. */
@Composable
internal fun clipMenu(state: DeskState, run: DeskCommands): List<MenuEntry> {
    val s = LocalEditorLabels.current
    val n = s.menuItems.split(',')
    val timeline = state.timeline
    val clip = timeline.clips.getOrNull(state.selected)
    val over = timeline.overlays.getOrNull(state.overlay)
    val one = !state.all && (clip != null || over != null)
    val sound = !state.all && (clip != null && mediaType(clip.source) == MediaType.VIDEO || over?.isVideo == true)
    val picked = state.all || one || state.voicePick in timeline.voices.indices
    val words = state.part?.part == Part.TEXT
    return listOf(
        MenuEntry(n[2], state.canSplit && !state.all, key = DeskKey.CUT_HERE, icon = Icon.Scissors, onClick = run.split),
        MenuEntry(s.word(Word.DETACH), sound, key = DeskKey.DETACH, icon = Icon.Speaker, onClick = run.detach),
        MenuEntry(if (clip != null && Compound.isOne(clip.source)) s.prop(Prop.COMP_OPEN) else s.word(Word.COMPOUND), clip != null || state.all, key = DeskKey.COMPOUND, icon = Icon.Elements) { run.jobs?.fold(if (state.all) timeline.clips.indices else state.selected..state.selected) },
        MenuEntry(s.word(Word.FREEZE), sound, key = DeskKey.FREEZE, icon = Icon.Camera, onClick = run.freeze),
        MenuEntry(s.word(Word.REPLACE), one, key = DeskKey.REPLACE, icon = Icon.Replace, onClick = run.replace),
        MenuEntry(s.word(Word.LINK), timeline.clips.isNotEmpty(), key = DeskKey.LINK, icon = if (timeline.linked) Icon.Chained else Icon.Link, onClick = run.linked),
        MENU_LINE,
        MenuEntry(n[10], state.canDelete, key = DeskKey.CUT, icon = Icon.Cut, onClick = run.cut),
        MenuEntry(n[11], picked, key = DeskKey.COPY, icon = Icon.Copy, onClick = run.copy),
        MenuEntry(n[12], state.canPaste, key = DeskKey.PASTE, icon = Icon.Folder, onClick = run.paste),
        MenuEntry(n[4], picked || words, key = DeskKey.DUPLICATE, icon = Icon.AddTrack, onClick = run.duplicate),
        MenuEntry(s.word(Word.RIPPLE), state.canDelete, key = DeskKey.RIPPLE, icon = Icon.Trash, onClick = run.ripple),
        MenuEntry(s.word(Word.PROPERTIES), one || state.voicePick in timeline.voices.indices, icon = Icon.Tune) { run.closeSheets(); DeskLayout.inspector = true },
    )
}

/** Timeline ki khali jagah par right-click. */
@Composable
internal fun emptyMenu(state: DeskState, run: DeskCommands): List<MenuEntry> {
    val s = LocalEditorLabels.current
    val n = s.menuItems.split(',')
    return listOf(
        MenuEntry(n[12], state.canPaste, key = DeskKey.PASTE, onClick = run.paste),
        MenuEntry(s.word(Word.ALL), state.timeline.clips.isNotEmpty(), key = DeskKey.ALL, onClick = run.selectAll),
        MENU_LINE,
        MenuEntry(s.word(Word.IMPORT), key = DeskKey.IMPORT, onClick = run.import),
        MenuEntry(n[5], onClick = run.newScene),
    )
}

/** Shortcut jo upar ke menu me nahi: right-click wale aur sirf keyboard wale (naam, key). */
@Composable
internal fun otherKeys(menus: List<Pair<String, List<MenuEntry>>>, clip: List<MenuEntry>): List<Pair<String, String>> {
    val s = LocalEditorLabels.current
    val tools = s.deskTools.split(',')
    val shown = menus.flatMap { it.second }.mapNotNull { it.key }.toSet()
    val shift = if (DeskSystem.os == DeskOs.MAC) "⇧" else "Shift+"
    return clip.filter { it.key != null && it.key !in shown }.map { it.label to it.key!!.label() } + listOf(
        tools[0] to DeskKey.SELECT.label(), tools[4] to DeskKey.MARK.label(), tools[12] to DeskKey.SNAP.label(),
        s.word(Word.PLAY) to "Space", s.word(Word.FRAME_STEP) to "← / →", s.word(Word.SECOND_STEP) to "$shift← / $shift→",
        s.word(Word.HOME) to "Home", s.word(Word.END) to "End", s.word(Word.CLEAR) to "Esc",
    )
}

/** Media ke khane par right-click (design D7). */
@Composable
internal fun mediaMenu(item: MediaItem, add: () -> Unit, overlay: () -> Unit, rename: () -> Unit, show: () -> Unit, delete: () -> Unit): List<MenuEntry> {
    val s = LocalEditorLabels.current
    return listOf(
        MenuEntry(s.word(Word.ADD), onClick = add),
        MenuEntry(s.word(Word.AS_OVERLAY), item.type != MediaType.AUDIO, onClick = overlay),
        MenuEntry(s.word(Word.RENAME), onClick = rename),
        MENU_LINE,
        MenuEntry(s.word(Word.SHOW), onClick = show),
        MENU_LINE,
        MenuEntry(one(s.delete), onClick = delete),
    )
}

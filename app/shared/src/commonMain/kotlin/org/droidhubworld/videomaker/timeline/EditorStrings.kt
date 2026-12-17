package org.droidhubworld.videomaker.timeline

import org.droidhubworld.timeline.host.EditorLabels
import org.droidhubworld.videomaker.i18n.Strings

/** ऐप ki chuni hui bhasha ke shabd editor ko. */
fun editorLabels(s: Strings) = EditorLabels(
    title = s.tl.title, split = s.tl.split, duplicate = s.tl.duplicate, moveBack = s.tl.moveBack, moveForward = s.tl.moveForward, newProject = s.tl.newShort, save = s.save, saved = s.saved, unsaved = s.unsaved,
    media = s.tl.media, music = s.tl.music, titles = s.tl.titles, transition = s.tl.transition, effects = s.tl.effects,
    elements = s.tl.elements, splitScreen = s.tl.splitScreen, export = s.tl.export, importMedia = s.tl.importMedia,
    search = s.tl.search, projectMedia = s.tl.projectMedia, inUse = s.tl.inUse, soon = s.tl.soon, video = s.tl.video,
    noMusic = s.noMusic, chooseFile = s.chooseFile, remove = s.remove, colorLabel = s.colorLabel, animLabel = s.animLabel,
    sizeLabel = s.sizeLabel, addLine = s.addLine, motionLabel = s.motionLabel, speedLabel = s.speedLabel, durationLabel = s.durationLabel,
    sceneN = s.sceneN, colorName = s.colorName, animName = s.animName, motionName = s.motionName,
)

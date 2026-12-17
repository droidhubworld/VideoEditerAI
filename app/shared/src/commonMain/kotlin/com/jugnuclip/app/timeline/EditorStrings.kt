package com.jugnuclip.app.timeline

import org.droidhubworld.timeline.host.EditorLabels
import com.jugnuclip.app.i18n.Strings

/** ऐप ki chuni hui bhasha ke shabd editor ko. */
fun editorLabels(s: Strings) = EditorLabels(
    title = s.tl.title, volumeLabel = s.tl.volume, cancel = s.tl.cancelEdit, applyAll = s.tl.applyAll, done = s.tl.doneEdit, canvasLabel = s.tl.canvas, addAudio = s.tl.addAudio, addOverlay = s.tl.addOverlay, transitions = s.tl.transitions, reset = s.tl.reset, overlay = s.tl.overlay, sticker = s.tl.sticker, captions = s.tl.captions, voiceover = s.tl.voiceover, adjust = s.tl.adjust, opacity = s.tl.opacity, keyframe = s.tl.keyframe, comingSoon = s.tl.comingSoon, delete = s.tl.deleteClip, removeBackground = s.tl.removeBackground, audioCleanup = s.tl.audioCleanup, voiceEffects = s.tl.voiceEffects, extractAudio = s.tl.extractAudio, reverse = s.tl.reverse, rotate = s.tl.rotate, replace = s.tl.replace, rearrange = s.tl.rearrange, animation = s.tl.animation, crop = s.tl.cropClip, stickers = s.tl.stickersTab, gifs = s.tl.gifsTab, emoji = s.tl.emojiTab, tapToRecord = s.tl.tapToRecord, stopRecording = s.tl.stopRecording, micDenied = s.tl.micDenied, recordFirst = s.tl.recordFirst, moveToPlayhead = s.tl.moveToPlayhead, tapOrHold = s.tl.tapOrHold, scriptHint = s.tl.scriptHint, teleprompter = s.tl.teleprompter, textSize = s.tl.textSize, audioSource = s.tl.audioSource, spokenLanguage = s.tl.spokenLanguage, translationLanguage = s.tl.translationLanguage, presetStyles = s.tl.presetStyles, allStyles = s.tl.allStyles, wordByWord = s.tl.wordByWord, lineByLine = s.tl.lineByLine, noTranslation = s.tl.noTranslation, generate = s.tl.generate, videoSource = s.tl.videoSource, autoDetect = s.tl.autoDetect, listening = s.tl.listening, noSpeech = s.tl.noSpeech, editCaption = s.tl.editCaption, applyStyle = s.tl.applyStyle, captionsFailed = s.tl.captionsFailed, rearrangeHint = s.tl.rearrangeHint, transitionNames = s.tl.transitionNames.split(","), firstClipNote = s.tl.firstClipNote, filterLabel = s.tl.filter, filterNames = s.tl.filterNames.split(","), split = s.tl.split, duplicate = s.tl.duplicate, moveBack = s.tl.moveBack, moveForward = s.tl.moveForward, newProject = s.tl.newShort, save = s.save, saved = s.saved, unsaved = s.unsaved,
    media = s.tl.media, music = s.tl.music, titles = s.tl.titles, transition = s.tl.transition, effects = s.tl.effects,
    elements = s.tl.elements, splitScreen = s.tl.splitScreen, export = s.tl.export, importMedia = s.tl.importMedia,
    search = s.tl.search, projectMedia = s.tl.projectMedia, inUse = s.tl.inUse, soon = s.tl.soon, video = s.tl.video,
    noMusic = s.noMusic, chooseFile = s.chooseFile, remove = s.remove, colorLabel = s.colorLabel, animLabel = s.animLabel,
    sizeLabel = s.sizeLabel, addLine = s.addLine, motionLabel = s.motionLabel, speedLabel = s.speedLabel, durationLabel = s.durationLabel,
    sceneN = s.sceneN, colorName = s.colorName, animName = s.animName, motionName = s.motionName,
)

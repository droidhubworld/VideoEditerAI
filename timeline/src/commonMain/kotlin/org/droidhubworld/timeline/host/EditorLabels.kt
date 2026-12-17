package org.droidhubworld.timeline.host

import androidx.compose.runtime.staticCompositionLocalOf

/** Editor ke saare shabd. App apni bhasha de; na de to English. */
class EditorLabels(
    val title: String = "Timeline editor",
    val split: String = "Split",
    val duplicate: String = "Duplicate",
    val moveBack: String = "Move left",
    val moveForward: String = "Move right",
    val newProject: String = "New",
    val save: String = "Save",
    val saved: String = "Saved",
    val unsaved: String = "Unsaved changes",
    val media: String = "Media",
    val music: String = "Music",
    val titles: String = "Titles",
    val transition: String = "Transition",
    val effects: String = "Effects",
    val elements: String = "Elements",
    val splitScreen: String = "Split screen",
    val export: String = "EXPORT",
    val importMedia: String = "Import",
    val search: String = "Search",
    val projectMedia: String = "Project media",
    val inUse: String = "In use",
    val soon: String = "Coming soon",
    val video: String = "Video",
    val noMusic: String = "No music",
    val chooseFile: String = "Choose file",
    val remove: String = "Remove",
    val colorLabel: String = "Color",
    val animLabel: String = "Animation",
    val sizeLabel: String = "Size",
    val addLine: String = "Add line",
    val motionLabel: String = "Motion",
    val speedLabel: String = "Speed",
    val durationLabel: String = "Duration",
    val sceneN: (Int) -> String = { "Scene $it" },
    val colorName: (String) -> String = { it },
    val animName: (String) -> String = { it },
    val motionName: (String) -> String = { it },
)

val LocalEditorLabels = staticCompositionLocalOf { EditorLabels() }

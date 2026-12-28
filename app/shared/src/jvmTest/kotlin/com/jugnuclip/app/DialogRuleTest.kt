package com.jugnuclip.app

import java.io.File
import kotlin.test.*

/**
 * Pakka niyam (user, 28 disambar 2026; claude_work.md): phone par dialog me ✕ ka icon nahi, button neeche daayen naam ke saath.
 * Naya `CloseCircle(` likha to ye test rukega: app me `DialogX` + `DialogCancel`, editor me `DialogButtons` lagao; timeline ke popup `ToolSheet` se banao.
 */
class DialogRuleTest {
    private fun using(root: String) = File(root).also { assertTrue(it.isDirectory, it.absolutePath) }.walkTopDown().filter { it.extension == "kt" }
        .filter { f -> f.readLines().any { "CloseCircle(" in it && "fun CloseCircle" !in it && !it.trim().startsWith("*") && !it.trim().startsWith("/") } }.map { it.name }.toSet()

    @Test fun appDialogs() = assertEquals(setOf("DialogClose.kt", "DeskExportDialogs.kt"), using("src/commonMain/kotlin"))

    /** Inme se phone par sirf `ToolSheet` (timeline popup) ka ✕ dikhta hai; BusyDialog, CaptionMaker, CaptionsSheet me wo desktop ke liye hai; baaki purane / desktop wale. */
    @Test fun editor() = assertEquals(setOf("ToolSheet.kt", "BusyDialog.kt", "CaptionMaker.kt", "CaptionsSheet.kt", "StickerSheet.kt", "VoicePanel.kt", "DeskDialogs.kt", "RecordPopup.kt",
        "AnimationSheet.kt", "MobilePanel.kt", "TransitionSheet.kt", "VolumeSheet.kt", "KeyScreen.kt", "CropScreen.kt", "RotateScreen.kt"), using("../../timeline/src/commonMain/kotlin"))
}

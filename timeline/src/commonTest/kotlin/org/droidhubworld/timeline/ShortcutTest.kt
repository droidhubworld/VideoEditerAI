package org.droidhubworld.timeline

import org.droidhubworld.timeline.host.DeskOs
import org.droidhubworld.timeline.host.DeskSystem
import org.droidhubworld.timeline.ui.desktop.DeskKey
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class ShortcutTest {
    private val before = DeskSystem.os
    @AfterTest fun back() { DeskSystem.os = before }

    private fun shown(os: DeskOs): List<String> { DeskSystem.os = os; return listOf(DeskKey.SAVE_AS, DeskKey.REDO, DeskKey.QUIT, DeskKey.DELETE, DeskKey.RIPPLE, DeskKey.FIT, DeskKey.COMPOUND, DeskKey.FULL).map { it.label() } }

    @Test fun labelsFollowTheSystem() {
        assertEquals(listOf("⇧⌘S", "⇧⌘Z", "⌘Q", "⌫", "⇧⌫", "⇧Z", "⌥G", "F"), shown(DeskOs.MAC))
        assertEquals(listOf("Ctrl+Shift+S", "Ctrl+Shift+Z", "Alt+F4", "Del", "Shift+Del", "Shift+Z", "Alt+G", "F"), shown(DeskOs.WINDOWS))
        assertEquals(listOf("Ctrl+Shift+S", "Ctrl+Shift+Z", "Ctrl+Q", "Del", "Shift+Del", "Shift+Z", "Alt+G", "F"), shown(DeskOs.LINUX))
    }
}

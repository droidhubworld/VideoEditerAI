package org.droidhubworld.timeline.host

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Desktop header aur File menu ke liye project ki jaankari aur kaam (host deta hai; phone par zarurat nahi). null = host nahi karta. */
class DesktopProject(
    val name: String, val onSave: () -> Unit, val onBack: (() -> Unit)? = null, val onNew: (() -> Unit)? = null,
    val autoSave: Boolean = false, val onAutoSave: ((Boolean) -> Unit)? = null,
    val onOpen: (() -> Unit)? = null, val onSaveAs: (() -> Unit)? = null, val onQuit: (() -> Unit)? = null,
    /** Haal ke project: naam aur kholna. */
    val recent: List<Pair<String, () -> Unit>> = emptyList(),
    val onAutocut: (() -> Unit)? = null, val onBestClips: (() -> Unit)? = null,
    /** Project ka folder (export dialog me "kahan banegi"). */
    val folder: String = "",
    /** Project folder me matn wali file likho (naam, andar); bana raasta ya null. */
    val save: (suspend (String, String) -> String?)? = null,
    /** Settings dialog ka app wala hissa: bhasha, jagah saaf karna. */
    val settings: (@androidx.compose.runtime.Composable () -> Unit)? = null,
    /** Folder chunne ka system panel (export ki jagah); null = yahan nahi. */
    val pickFolder: (suspend () -> String?)? = null,
    /** Is project ko export ki qataar me jodo, aur qataar ki soochi. */
    val onQueue: (() -> Unit)? = null, val queue: (@androidx.compose.runtime.Composable () -> Unit)? = null,
    /** Bani video bhejna (YouTube, Instagram, Facebook), app ke "madad" wale dialog. */
    val upload: (() -> Unit)? = null, val help: (AppHelp) -> Unit = {},
    /** Tablet: ungli se chalta hai. */
    val touch: Boolean = false,
)

/** Desktop ke wo button jinka dialog app deta hai. */
enum class AppHelp { GUIDE, REPORT, UPDATES, ACCOUNT, CLOUD }

/** Finder se files editor par daalna: desktop app ye deta hai (doosre platform par null). */
object FileDrop {
    var modifier: (@Composable (onHover: (Boolean) -> Unit, onFiles: (List<String>) -> Unit) -> Modifier)? = null
}

package org.droidhubworld.timeline.host

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Menu ka ek khana. `items` ho to uske andar doosra menu; `checked` ho to sahi ka nishan wala; khali naam = lakeer.
 * `anywhere` = kisi khane me likhte waqt bhi uska shortcut chale (Save, Open...).
 */
internal class MenuEntry(
    val label: String, val enabled: Boolean = true, val soon: Boolean = false, val key: Shortcut? = null, val checked: Boolean? = null,
    val items: List<MenuEntry>? = null, val anywhere: Boolean = false, val icon: org.droidhubworld.timeline.ui.Icon? = null, val onClick: () -> Unit = {},
)

/** Menu jaisa dikhta hai (kaam ke bina). */
data class MenuShape(val label: String, val enabled: Boolean, val soon: Boolean, val key: Shortcut?, val checked: Boolean?, val items: List<MenuShape>?)

/**
 * Editor ka menu window ke bahar (macOS me screen ke upar wali patti) dikhane ke liye pul.
 * Desktop app `available` chalu karta hai aur `shape` padh kar menu banata hai; editor `publish` karta hai.
 */
object NativeMenu {
    var available = false

    /** Sirf naam / chalu-band badalne par badalta hai: play ke dauran har frame par menu dobara na bane. */
    var shape by mutableStateOf<List<Pair<String, List<MenuShape>>>>(emptyList())
        private set
    private var latest: List<Pair<String, List<MenuEntry>>> = emptyList()

    internal fun publish(menus: List<Pair<String, List<MenuEntry>>>) {
        latest = menus
        val next = menus.map { (title, items) -> title to items.map(::shapeOf) }
        if (next != shape) shape = next
    }

    private fun shapeOf(e: MenuEntry): MenuShape = MenuShape(e.label, e.enabled, e.soon, e.key, e.checked, e.items?.map(::shapeOf))

    /**
     * `path` = menu, khana, (andar ka khana)...
     * `byKey`: shortcut se aaya. Editor ki keys pehle hi `DeskKeys` me chal chuki hoti hain; yahan sirf wo jo har jagah chalti hain.
     */
    fun click(path: List<Int>, byKey: Boolean = false) {
        var entry = latest.getOrNull(path[0])?.second?.getOrNull(path[1]) ?: return
        for (i in path.drop(2)) entry = entry.items?.getOrNull(i) ?: return
        if (entry.enabled && (!byKey || entry.anywhere)) entry.onClick()
    }
}

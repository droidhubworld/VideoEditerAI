package org.droidhubworld.videomaker.ui.state

import androidx.compose.runtime.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.droidhubworld.videomaker.engine.Engine

/**
 * Form ki bhari hui cheezein (paste kiya text, chuni file...) screen badalne par aur ऐप band karke kholne par bhi yaad rahein.
 * Compose me screen hatne par `remember` ki value chali jati hai, isliye yahan ek jagah rakhte hain; server (private folder) me bhi likhte hain.
 * Key me project ka id bhi hota hai.
 */
object FormMemory {
    internal val map = mutableMapOf<String, String>()
    private var engine: Engine? = null
    private var scope: CoroutineScope? = null
    private var pending: Job? = null

    /** ऐप shuru hote hi ek baar: purani yaad server se le aao. Na mile to khali se chalu. */
    suspend fun attach(engine: Engine, scope: CoroutineScope) {
        this.engine = engine; this.scope = scope
        runCatching { engine.loadForms() }.onSuccess { map.putAll(it) }
    }

    /** Bar-bar likhne se bachne ke liye thodi der ruk kar ek baar likho. */
    internal fun requestSave() {
        val e = engine ?: return; val sc = scope ?: return
        pending?.cancel()
        pending = sc.launch { delay(700); runCatching { e.saveForms(map.toMap()) } }
    }
}

/** `remember` jaisa, par value yaad bhi rakhi jati hai (screen badalne aur ऐप dobara kholne par bhi). */
@Composable
fun rememberForm(key: String, initial: String): MutableState<String> {
    val st = remember(key) { mutableStateOf(FormMemory.map[key] ?: initial) }
    LaunchedEffect(key, st.value) {
        if (FormMemory.map[key] != st.value) { FormMemory.map[key] = st.value; FormMemory.requestSave() }
    }
    return st
}

package com.jugnuclip.app.ui.state

/** App band karne ka har raasta (File > Quit, window ka X, Mac ka Quit) yahan se: chalta kaam aur bina save ke badlav pehle poochhe jayein. */
object QuitGuard {
    /** Khula editor deta hai: save kare ya poochhe, phir `go` chalaye. */
    var ask: ((go: () -> Unit) -> Unit)? = null
    /** Desktop app deta hai: asli band karna. */
    var exit: () -> Unit = {}

    fun quit() = RunGuard.leave { val go = exit; ask?.invoke(go) ?: go() }
}

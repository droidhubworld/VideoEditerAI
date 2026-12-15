package org.droidhubworld.videomaker.i18n

import androidx.compose.runtime.*

/** Screens me: `val s = LocalStrings.current; Text(s.navHome)`. */
val LocalStrings = staticCompositionLocalOf { StringsHi }

class LanguageState(initial: Lang = Lang.HI) {
    var lang by mutableStateOf(initial)
}

val LocalLanguage = staticCompositionLocalOf { LanguageState() }

/** App ke sabse upar lagao; `lang` badalte hi poora UI turant nayi bhasha me aa jata hai. */
@Composable
fun ProvideStrings(state: LanguageState, content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalLanguage provides state,
        LocalStrings provides stringsFor(state.lang),
        content = content,
    )
}

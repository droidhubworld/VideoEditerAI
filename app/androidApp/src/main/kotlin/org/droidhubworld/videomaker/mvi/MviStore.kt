package org.droidhubworld.videomaker.mvi

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * MVI ka dil: ek hi `State`, badlaav sirf `Intent` se, aur `reduce` ek shuddh function (pehle ka state + intent -> naya state).
 * Side-effect (network, file, tool chalana) store ke bahar rehta hai aur apna nateeja phir Intent bana kar bhejta hai.
 * Isse state hamesha ek jagah hota hai, jaanchna aasan (test me bas reduce chalao) aur UI ko bas `state` dekhna hota hai.
 */
class MviStore<S, I>(initial: S, private val reduce: (S, I) -> S) {
    private val _state = MutableStateFlow(initial)
    val state: StateFlow<S> = _state.asStateFlow()

    /** Kisi bhi thread se surakshit (compare-and-set). */
    fun dispatch(intent: I) { _state.update { reduce(it, intent) } }
}

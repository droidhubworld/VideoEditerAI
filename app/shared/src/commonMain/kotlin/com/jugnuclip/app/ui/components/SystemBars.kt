package com.jugnuclip.app.ui.components

/**
 * Phone par editor poori screen le: upar ki notification patti (status bar) chhupti hai, kinare se swipe karne par kuch der dikhti hai.
 * `MainActivity` hook lagata hai; desktop / web par kuchh nahi.
 */
object SystemBars {
    var hideStatus: ((Boolean) -> Unit)? = null
}

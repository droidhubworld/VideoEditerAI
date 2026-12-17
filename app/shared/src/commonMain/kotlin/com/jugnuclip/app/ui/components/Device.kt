package com.jugnuclip.app.ui.components

/** Phone (Android) par chal raha hai? Chhoti screen ke liye kam gap / chhote card isi se tay hote hain. */
val isPhone: Boolean = com.jugnuclip.app.getPlatform().name.startsWith("Android")

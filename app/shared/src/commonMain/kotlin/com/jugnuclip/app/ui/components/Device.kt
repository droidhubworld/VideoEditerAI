package com.jugnuclip.app.ui.components

/** Desktop wala UI: Mac / Windows / Ubuntu, aur Android tablet. Files ka tareeka `isPhone` se hi tay hota hai (tablet par bhi app ke andar). */
val deskUi: Boolean = !com.jugnuclip.app.getPlatform().let { it.name.startsWith("Android") && !it.tablet }

/** Android (phone ya tablet) par chal raha hai? Chhoti screen ke liye kam gap / chhote card isi se tay hote hain. */
val isPhone: Boolean = com.jugnuclip.app.getPlatform().name.startsWith("Android")

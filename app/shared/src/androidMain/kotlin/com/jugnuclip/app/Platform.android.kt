package com.jugnuclip.app

import android.os.Build

class AndroidPlatform : Platform {
    override val name: String = "Android ${Build.VERSION.SDK_INT}"
    override val tablet: Boolean get() = android.content.res.Resources.getSystem().configuration.smallestScreenWidthDp >= 600
}

actual fun getPlatform(): Platform = AndroidPlatform()

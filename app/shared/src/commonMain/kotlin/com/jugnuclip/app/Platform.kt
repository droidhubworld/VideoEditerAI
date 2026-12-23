package com.jugnuclip.app

interface Platform {
    val name: String
    /** Badi screen wala touch device (chhoti taraf 600 dp se zyada). */
    val tablet: Boolean get() = false
}

expect fun getPlatform(): Platform

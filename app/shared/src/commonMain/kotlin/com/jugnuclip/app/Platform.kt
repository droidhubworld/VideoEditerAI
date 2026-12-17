package com.jugnuclip.app

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform

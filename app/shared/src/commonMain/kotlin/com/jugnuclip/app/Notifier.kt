package com.jugnuclip.app

/** Sistem ki notification (desktop: Notification Centre, Android: status bar). Jahan sambhav nahi wahan kuch nahi hota. */
expect fun showSystemNotification(title: String, body: String)

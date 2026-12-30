package com.jugnuclip.app.usage

import android.annotation.SuppressLint
import android.content.Context
import android.provider.Settings

/**
 * Is phone ki pehchaan jo app hatakar dobara lagane par bhi wahi rahti hai (phone poora reset ho to nayi), taaki ek phone ek hi baar gina jaye.
 * Android ka asli number kabhi bahar nahi jata: sirf uska ek-tarfa chhaap (SHA-256), jisse wapas number nahi banta. Na mile to "" (tab sirf installId).
 */
object DeviceId {
    /** Purane kharab phone jin sab ka yahi ek number hai. */
    private const val BROKEN = "9774d56d682e549c"

    @SuppressLint("HardwareIds")
    fun of(context: Context): String = mark(runCatching { Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID) }.getOrNull())

    fun mark(raw: String?): String = if (raw.isNullOrBlank() || raw == BROKEN || raw.all { it == '0' }) "" else
        java.security.MessageDigest.getInstance("SHA-256").digest("jugnuclip-device:$raw".toByteArray()).joinToString("") { "%02x".format(it) }
}

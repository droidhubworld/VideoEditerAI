package com.jugnuclip.app.share

/**
 * App ko aur uske models ko doosre phone tak pahunchana (sirf hamare apne app se hamare apne app tak).
 * Phone (Android) hi `host` lagata hai; desktop / web par null, wahan ye menu dikhta hi nahi.
 */
interface ShareHost {
    /** Installed app (APK) ko system ke share menu se bhejo. */
    fun shareApp()
    /** Is phone ke models ginti (files, bytes); 0 ho to bhejne ko kuchh nahi. */
    fun modelsSummary(): Pair<Int, Long>
    /** Doosre phone ke liye server chalu. Null = Wi-Fi nahi mila. */
    suspend fun startSending(): SendSession?
    fun stopSending()
    /** Doosre phone se models lo. `onProgress(done, total, fileName)`. Galti par Failed. */
    suspend fun receive(address: String, code: String, onProgress: (Long, Long, String) -> Unit): ReceiveResult
}

class SendSession(val address: String, val code: String, val files: Int, val bytes: Long)

sealed class ReceiveResult {
    class Done(val files: Int) : ReceiveResult()
    class Failed(val message: String) : ReceiveResult()
}

object AppShare { var host: ShareHost? = null }

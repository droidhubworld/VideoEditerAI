package com.jugnuclip.app.device

import com.jugnuclip.app.i18n.tr
import com.jugnuclip.app.model.CheckResult

/** Phone ki jaankari (Android se padhi hui). Alag rakhi hai taaki `DeviceDoctor` bina Android ke jaanchi ja sake. */
data class DeviceFacts(val totalRamBytes: Long, val freeStorageBytes: Long, val abis: List<String>, val sdk: Int)

/**
 * Kam se kam 4 GB RAM wala phone. Dhyan: 4 GB likhe phone Android ko ~3.4–3.9 GB hi dikhate hain
 * (kuch hissa hardware le leta hai), isliye 4 GB ki jagah 3.4 GB se neeche ko "kam" mante hain.
 */
object DeviceDoctor {
    const val MIN_RAM_BYTES = 3_400_000_000L
    const val RELEASE_MIN_FREE_BYTES = 3_000_000_000L        // modelon + kaam ke liye
    /** Debug build me sirf 300 MB: jaanch ke phone par editor khulta rahe. Release me hamesha 3 GB. */
    val MIN_FREE_BYTES: Long get() = if (com.jugnuclip.app.BuildConfig.DEBUG) 300_000_000L else RELEASE_MIN_FREE_BYTES
    private const val GB = 1_000_000_000.0

    fun checks(f: DeviceFacts, modelsReady: Boolean): List<CheckResult> {
        fun gb(b: Long) = "%.1f GB".format(b / GB)
        val arm64 = "arm64-v8a" in f.abis
        return listOf(
            CheckResult("Phone", "RAM", f.totalRamBytes >= MIN_RAM_BYTES, gb(f.totalRamBytes),
                tr("This needs a phone with at least 4 GB RAM.", "इस काम के लिए कम से कम 4 GB RAM वाला फ़ोन चाहिए।", "इस काम के लिए कम से कम 4 GB RAM वाला phone चाहिए।"), "zaroori"),
            CheckResult("Phone", "Storage", f.freeStorageBytes >= MIN_FREE_BYTES, gb(f.freeStorageBytes),
                tr("Free at least 3 GB of space on the phone.", "फ़ोन में कम से कम 3 GB जगह खाली करो।", "phone में कम से कम 3 GB space खाली करो।"), "zaroori"),
            CheckResult("Phone", "64-bit processor", arm64, f.abis.firstOrNull() ?: "?",
                tr("This app only runs on 64-bit (arm64) phones.", "यह ऐप सिर्फ़ 64-bit (arm64) फ़ोन पर चलता है।", "यह app सिर्फ़ 64-bit (arm64) phone पर चलता है।"), "zaroori"),
            CheckResult("Models", "Voice and smart-match tools", modelsReady, if (modelsReady) "ready" else tr("not downloaded yet", "अभी डाउनलोड नहीं हुए", "अभी download नहीं हुए"),
                tr("Download the tools in Setup.", "Setup में औज़ार डाउनलोड करो।", "Setup में tools download करो।"), "optional"),
        )
    }
}

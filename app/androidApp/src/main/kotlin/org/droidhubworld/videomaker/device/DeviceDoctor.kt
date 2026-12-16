package org.droidhubworld.videomaker.device

import org.droidhubworld.videomaker.model.CheckResult

/** Phone ki jaankari (Android se padhi hui). Alag rakhi hai taaki `DeviceDoctor` bina Android ke jaanchi ja sake. */
data class DeviceFacts(val totalRamBytes: Long, val freeStorageBytes: Long, val abis: List<String>, val sdk: Int)

/**
 * Kam se kam 4 GB RAM wala phone. Dhyan: 4 GB likhe phone Android ko ~3.4–3.9 GB hi dikhate hain
 * (kuch hissa hardware le leta hai), isliye 4 GB ki jagah 3.4 GB se neeche ko "kam" mante hain.
 */
object DeviceDoctor {
    const val MIN_RAM_BYTES = 3_400_000_000L
    const val MIN_FREE_BYTES = 3_000_000_000L        // modelon + kaam ke liye
    private const val GB = 1_000_000_000.0

    fun checks(f: DeviceFacts, modelsReady: Boolean): List<CheckResult> {
        fun gb(b: Long) = "%.1f GB".format(b / GB)
        val arm64 = "arm64-v8a" in f.abis
        return listOf(
            CheckResult("Phone", "RAM", f.totalRamBytes >= MIN_RAM_BYTES, gb(f.totalRamBytes),
                "Is kaam ke liye kam se kam 4 GB RAM wala phone chahiye.", "zaroori"),
            CheckResult("Phone", "Khaali jagah", f.freeStorageBytes >= MIN_FREE_BYTES, gb(f.freeStorageBytes),
                "Phone me kam se kam 3 GB jagah khaali karo.", "zaroori"),
            CheckResult("Phone", "64-bit processor", arm64, f.abis.firstOrNull() ?: "?",
                "Ye ऐप sirf 64-bit (arm64) phone par chalta hai.", "zaroori"),
            CheckResult("Models", "Whisper + CLIP models", modelsReady, if (modelsReady) "taiyaar" else "abhi download nahi hue",
                "Setup me models download karo.", "optional"),
        )
    }
}

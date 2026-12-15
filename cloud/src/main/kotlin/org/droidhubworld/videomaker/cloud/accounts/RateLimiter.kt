package org.droidhubworld.videomaker.cloud.accounts

import java.util.concurrent.ConcurrentHashMap

/** Seedha sliding-window: `limit` koshishein `windowMs` me. Login guess karne aur nakli signup rokne ke liye. */
class RateLimiter(private val limit: Int, private val windowMs: Long) {
    private val hits = ConcurrentHashMap<String, ArrayDeque<Long>>()

    /** true = ijazat (aur ek koshish gini gayi). */
    fun allow(key: String, now: Long = System.currentTimeMillis()): Boolean {
        val q = hits.getOrPut(key) { ArrayDeque() }
        synchronized(q) {
            while (q.isNotEmpty() && now - q.first() > windowMs) q.removeFirst()
            if (q.size >= limit) return false
            q.addLast(now); return true
        }
    }
}

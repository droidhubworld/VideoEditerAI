package com.jugnuclip.app.cloud.platform

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

const val DAY_MS = 86_400_000L

/** ऐप se aane wala usage: sirf ginti. Video, text, file ke raaste kabhi nahi. */
data class UsageReport(val installId: String, val platform: String, val appVersion: String, val counts: Map<String, Long>)

/** Ek maalik (user, ya bina user wali kunji) ka saar. */
data class OwnerUsage(val lastSeen: Long?, val platform: String?, val appVersion: String?, val devices: Int, val jobs30d: Long, val downloadBytes30d: Long)

data class Notice(val id: Long, val title: String, val body: String, val createdAt: Long, val userId: String?)

/** Usage aur notifications. Do roop: MemoryPlatformStore (dev/tests) aur PgPlatformStore (asli). */
/** Free user ke liye vigyapan: dikhana hai ya nahi, aur loader kam se kam kitne second rahe (0 = intezaar nahi). Admin badalta hai. */
data class AdSettings(val enabled: Boolean = true, val waitSec: Int = DEFAULT_WAIT) {
    companion object { const val DEFAULT_WAIT = 5; const val MAX_WAIT = 30 }
}

interface PlatformStore {
    fun adSettings(): AdSettings
    fun setAdSettings(s: AdSettings)

    /** `owner` = userId, ya bina-user kunji ke liye "key:<id>". */
    fun recordUsage(owner: String, report: UsageReport, now: Long = System.currentTimeMillis())
    fun addDownloadBytes(owner: String, bytes: Long, now: Long = System.currentTimeMillis())
    fun downloadedToday(owner: String, now: Long = System.currentTimeMillis()): Long
    fun usageByOwner(now: Long = System.currentTimeMillis()): Map<String, OwnerUsage>

    /** Khata mitne par is user ka usage, device, crash report aur uske naam ke sandesh. */
    fun deleteOwner(userId: String)

    fun addCrash(owner: String, c: CrashRecord, now: Long = System.currentTimeMillis()): Long
    /** Naye pehle; list ke liye body pehle `maxBody` akshar hi (0 = body nahi). */
    fun recentCrashes(limit: Int = 300, maxBody: Int = 0): List<CrashRecord>
    fun crash(id: Long): CrashRecord?
    fun deleteCrash(id: Long): Boolean
    /** Kitne din baad crash report apne-aap hatti hai (default 7, 1..365). */
    fun crashRetentionDays(): Int
    fun setCrashRetentionDays(days: Int)
    /** Purani report hatao; kitni hati wo lautata hai. */
    fun purgeCrashes(now: Long = System.currentTimeMillis()): Int

    fun addNotice(title: String, body: String, userId: String?, now: Long = System.currentTimeMillis()): Notice
    /** Sabke liye (userId null) aur is user ke liye, `afterId` ke baad ke. */
    fun noticesFor(userId: String?, afterId: Long, limit: Int = 20): List<Notice>
    fun recentNotices(limit: Int = 50): List<Notice>
}

/** Taaki ऐप kuch bhi bheje, hamare data me gandagi na aaye. */
object UsageRules {
    private val kind = Regex("(job:[a-z0-9_]{1,30}|heartbeat)")
    fun clean(r: UsageReport): UsageReport? {
        if (!Regex("[A-Za-z0-9-]{8,64}").matches(r.installId)) return null
        val counts = r.counts.filter { (k, v) -> kind.matches(k) && v in 1..100_000 }.toMap()
        return UsageReport(r.installId, r.platform.take(20).filter { it.isLetterOrDigit() || it in " .-_" },
            r.appVersion.take(20).filter { it.isLetterOrDigit() || it in ".-_+" }, counts)
    }
}

class MemoryPlatformStore : PlatformStore {
    private data class Dev(val owner: String, var platform: String, var version: String, val first: Long, var last: Long)
    private val devices = ConcurrentHashMap<String, Dev>()
    private val usage = ConcurrentHashMap<Triple<String, Long, String>, LongArray>() // (owner, day, kind) -> [n, bytes]
    private val notices = java.util.Collections.synchronizedList(ArrayList<Notice>())
    private val seq = AtomicLong(0)

    private fun bump(owner: String, day: Long, kind: String, n: Long, bytes: Long) {
        usage.compute(Triple(owner, day, kind)) { _, v -> (v ?: LongArray(2)).also { it[0] += n; it[1] += bytes } }
    }

    override fun recordUsage(owner: String, report: UsageReport, now: Long) {
        devices.compute(report.installId) { _, d -> d?.also { it.platform = report.platform; it.version = report.appVersion; it.last = now }
            ?: Dev(owner, report.platform, report.appVersion, now, now) }
        report.counts.forEach { (k, v) -> bump(owner, now / DAY_MS, k, v, 0) }
    }

    override fun addDownloadBytes(owner: String, bytes: Long, now: Long) = bump(owner, now / DAY_MS, "download", 1, bytes)

    override fun downloadedToday(owner: String, now: Long) = usage[Triple(owner, now / DAY_MS, "download")]?.get(1) ?: 0L

    override fun usageByOwner(now: Long): Map<String, OwnerUsage> {
        val from = now / DAY_MS - 30
        val owners = (devices.values.map { it.owner } + usage.keys.map { it.first }).toSet()
        return owners.associateWith { o ->
            val ds = devices.values.filter { it.owner == o }; val latest = ds.maxByOrNull { it.last }
            val mine = usage.entries.filter { it.key.first == o && it.key.second >= from }
            OwnerUsage(latest?.last, latest?.platform, latest?.version, ds.size,
                mine.filter { it.key.third.startsWith("job:") }.sumOf { it.value[0] },
                mine.filter { it.key.third == "download" }.sumOf { it.value[1] })
        }
    }

    private val crashes = java.util.Collections.synchronizedList(ArrayList<CrashRecord>())
    override fun deleteOwner(userId: String) {
        devices.values.removeIf { it.owner == userId }
        usage.keys.removeIf { it.first == userId }
        synchronized(crashes) { crashes.removeIf { it.owner == userId } }
        synchronized(notices) { notices.removeIf { it.userId == userId } }
    }

    override fun addCrash(owner: String, c: CrashRecord, now: Long): Long {
        val id = seq.incrementAndGet(); crashes.add(c.copy(id = id, owner = owner, createdAt = now))
        synchronized(crashes) { while (crashes.size > 2000) crashes.removeAt(0) }
        return id
    }
    override fun recentCrashes(limit: Int, maxBody: Int) = synchronized(crashes) { crashes.takeLast(limit).reversed().map { it.copy(body = it.body.take(maxBody)) } }
    override fun crash(id: Long) = synchronized(crashes) { crashes.firstOrNull { it.id == id } }
    override fun deleteCrash(id: Long) = synchronized(crashes) { crashes.removeIf { it.id == id } }
    @Volatile private var retention = CrashRules.DEFAULT_DAYS
    @Volatile private var ads = AdSettings()
    override fun adSettings() = ads
    override fun setAdSettings(s: AdSettings) { ads = s }

    override fun crashRetentionDays() = retention
    override fun setCrashRetentionDays(days: Int) { retention = CrashRules.clampDays(days) }
    override fun purgeCrashes(now: Long): Int = synchronized(crashes) {
        val before = crashes.size; val limit = now - retention * DAY_MS
        crashes.removeIf { it.createdAt < limit }; before - crashes.size
    }

    override fun addNotice(title: String, body: String, userId: String?, now: Long) =
        Notice(seq.incrementAndGet(), title, body, now, userId).also { notices.add(it) }

    override fun noticesFor(userId: String?, afterId: Long, limit: Int) = synchronized(notices) {
        notices.filter { it.id > afterId && (it.userId == null || it.userId == userId) }.take(limit)
    }

    override fun recentNotices(limit: Int) = synchronized(notices) { notices.takeLast(limit).reversed() }
}

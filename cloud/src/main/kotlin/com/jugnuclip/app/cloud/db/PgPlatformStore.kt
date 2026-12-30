package com.jugnuclip.app.cloud.db

import com.jugnuclip.app.cloud.platform.*
import javax.sql.DataSource

class PgPlatformStore(private val ds: DataSource) : PlatformStore {
    private fun bump(c: java.sql.Connection, owner: String, day: Long, kind: String, n: Long, bytes: Long) {
        c.prepareStatement("INSERT INTO usage_daily (owner, day, kind, n, bytes) VALUES (?,?,?,?,?) ON CONFLICT (owner, day, kind) DO UPDATE SET n = usage_daily.n + EXCLUDED.n, bytes = usage_daily.bytes + EXCLUDED.bytes").use {
            it.setString(1, owner); it.setLong(2, day); it.setString(3, kind); it.setLong(4, n); it.setLong(5, bytes); it.executeUpdate()
        }
    }

    override fun recordUsage(owner: String, report: UsageReport, now: Long) = ds.connection.use { c ->
        c.autoCommit = false
        val key = report.deviceId.ifEmpty { report.installId }; var first = now
        // yahi install pehle bina pehchaan ke darj thi: usi me mila do
        if (report.deviceId.isNotEmpty()) c.prepareStatement("DELETE FROM devices WHERE device_id = ? AND owner = ? RETURNING first_seen").use {
            it.setString(1, report.installId); it.setString(2, owner); it.executeQuery().use { r -> if (r.next()) first = minOf(first, r.getLong(1)) } }
        c.prepareStatement("""INSERT INTO devices (device_id, install_id, owner, platform, app_version, first_seen, last_seen) VALUES (?,?,?,?,?,?,?)
            ON CONFLICT (device_id, owner) DO UPDATE SET install_id = EXCLUDED.install_id, platform = EXCLUDED.platform, app_version = EXCLUDED.app_version,
            first_seen = least(devices.first_seen, EXCLUDED.first_seen), last_seen = EXCLUDED.last_seen""").use {
            it.setString(1, key); it.setString(2, report.installId); it.setString(3, owner); it.setString(4, report.platform); it.setString(5, report.appVersion)
            it.setLong(6, first); it.setLong(7, now); it.executeUpdate()
        }
        report.counts.forEach { (k, v) -> bump(c, owner, now / DAY_MS, k, v, 0) }
        c.commit()
    }

    override fun addDownloadBytes(owner: String, bytes: Long, now: Long) = ds.connection.use { bump(it, owner, now / DAY_MS, "download", 1, bytes) }

    override fun downloadedToday(owner: String, now: Long): Long = ds.connection.use { c ->
        c.prepareStatement("SELECT coalesce(sum(bytes), 0) FROM usage_daily WHERE owner = ? AND day = ? AND kind = 'download'").use {
            it.setString(1, owner); it.setLong(2, now / DAY_MS); it.executeQuery().use { r -> r.next(); r.getLong(1) }
        }
    }

    override fun usageByOwner(now: Long): Map<String, OwnerUsage> = ds.connection.use { c ->
        val from = now / DAY_MS - 30
        val out = HashMap<String, OwnerUsage>()
        val dev = HashMap<String, Triple<Long?, String?, String?>>(); val cnt = HashMap<String, Int>()
        c.createStatement().use { st ->
            st.executeQuery("SELECT DISTINCT ON (owner) owner, last_seen, platform, app_version FROM devices ORDER BY owner, last_seen DESC").use { r ->
                while (r.next()) dev[r.getString(1)] = Triple(r.getLong(2), r.getString(3), r.getString(4))
            }
            st.executeQuery("SELECT owner, coalesce(nullif(count(*) FILTER (WHERE device_id <> install_id), 0), count(*)) FROM devices GROUP BY owner").use { r -> while (r.next()) cnt[r.getString(1)] = r.getInt(2) }
        }
        val jobs = HashMap<String, Long>(); val bytes = HashMap<String, Long>()
        c.prepareStatement("SELECT owner, kind, sum(n), sum(bytes) FROM usage_daily WHERE day >= ? GROUP BY owner, kind").use {
            it.setLong(1, from)
            it.executeQuery().use { r -> while (r.next()) {
                val o = r.getString(1); val k = r.getString(2)
                if (k.startsWith("job:")) jobs.merge(o, r.getLong(3), Long::plus) else if (k == "download") bytes.merge(o, r.getLong(4), Long::plus)
            } }
        }
        (dev.keys + jobs.keys + bytes.keys).forEach { o ->
            val d = dev[o]; out[o] = OwnerUsage(d?.first, d?.second, d?.third, cnt[o] ?: 0, jobs[o] ?: 0, bytes[o] ?: 0)
        }
        out
    }

    override fun deviceRows(owner: String?): List<DeviceRow> = ds.connection.use { c ->
        c.prepareStatement("SELECT device_id, owner, platform, app_version, first_seen, last_seen, device_id <> install_id FROM devices" + (if (owner == null) "" else " WHERE owner = ?") + " ORDER BY last_seen DESC").use {
            if (owner != null) it.setString(1, owner)
            it.executeQuery().use { r -> buildList { while (r.next()) add(DeviceRow(r.getString(1), r.getString(2), r.getString(3), r.getString(4), r.getLong(5), r.getLong(6), r.getBoolean(7))) } } } }
    override fun ownerDays(owner: String, now: Long): List<OwnerDay> = ds.connection.use { c -> c.prepareStatement("SELECT day, kind, n, bytes FROM usage_daily WHERE owner = ? AND day > ? AND kind <> 'heartbeat' ORDER BY day").use {
        it.setString(1, owner); it.setLong(2, now / DAY_MS - 30); it.executeQuery().use { r -> buildList { while (r.next()) add(OwnerDay(r.getLong(1), r.getString(2), r.getLong(3), r.getLong(4))) } } } }

    override fun deleteOwner(userId: String) {
        ds.connection.use { c ->
            listOf("devices" to "owner", "usage_daily" to "owner", "crash_reports" to "owner", "look_logs" to "owner", "notices" to "user_id").forEach { (table, column) ->
                c.prepareStatement("DELETE FROM $table WHERE $column = ?").use { it.setString(1, userId); it.executeUpdate() }
            }
        }
    }

    override fun addCrash(owner: String, c: CrashRecord, now: Long): Long = ds.connection.use { cn ->
        cn.prepareStatement("INSERT INTO crash_reports (owner, install_id, platform, app_version, kind, signature, title, body, created_at) VALUES (?,?,?,?,?,?,?,?,?) RETURNING id").use {
            it.setString(1, owner); it.setString(2, c.installId); it.setString(3, c.platform); it.setString(4, c.appVersion); it.setString(5, c.kind)
            it.setString(6, c.signature); it.setString(7, c.title); it.setString(8, c.body); it.setLong(9, now)
            val id = it.executeQuery().use { r -> r.next(); r.getLong(1) }
            cn.createStatement().use { st -> st.execute("DELETE FROM crash_reports WHERE id <= $id - 5000") } // sirf sabse nayi 5000 rakho
            id
        }
    }

    private fun crashRow(r: java.sql.ResultSet, maxBody: Int) = CrashRecord(r.getLong(1), r.getString(2), r.getString(3), r.getString(4), r.getString(5), r.getString(6),
        r.getString(7), r.getString(8), r.getString(9).let { b -> if (maxBody >= 0) b.take(maxBody) else b }, r.getLong(10))

    override fun recentCrashes(limit: Int, maxBody: Int): List<CrashRecord> = ds.connection.use { c ->
        c.prepareStatement("SELECT id, owner, install_id, platform, app_version, kind, signature, title, body, created_at FROM crash_reports ORDER BY id DESC LIMIT ?").use {
            it.setInt(1, limit); it.executeQuery().use { r -> buildList { while (r.next()) add(crashRow(r, maxBody)) } }
        }
    }

    override fun crash(id: Long): CrashRecord? = ds.connection.use { c ->
        c.prepareStatement("SELECT id, owner, install_id, platform, app_version, kind, signature, title, body, created_at FROM crash_reports WHERE id = ?").use {
            it.setLong(1, id); it.executeQuery().use { r -> if (r.next()) crashRow(r, -1) else null }
        }
    }

    override fun deleteCrash(id: Long): Boolean = ds.connection.use { c ->
        c.prepareStatement("DELETE FROM crash_reports WHERE id = ?").use { it.setLong(1, id); it.executeUpdate() > 0 }
    }

    override fun crashRetentionDays(): Int = ds.connection.use { c ->
        c.prepareStatement("SELECT value FROM settings WHERE key = 'crash_retention_days'").use {
            it.executeQuery().use { r -> if (r.next()) r.getString(1).toIntOrNull()?.let(CrashRules::clampDays) ?: CrashRules.DEFAULT_DAYS else CrashRules.DEFAULT_DAYS }
        }
    }

    override fun setCrashRetentionDays(days: Int) = ds.connection.use { c ->
        c.prepareStatement("INSERT INTO settings (key, value) VALUES ('crash_retention_days', ?) ON CONFLICT (key) DO UPDATE SET value = EXCLUDED.value").use {
            it.setString(1, CrashRules.clampDays(days).toString()); it.executeUpdate(); Unit
        }
    }

    override fun setting(key: String): String? = ds.connection.use { c -> c.prepareStatement("SELECT value FROM settings WHERE key = ?").use { it.setString(1, key); it.executeQuery().use { r -> if (r.next()) r.getString(1) else null } } }
    override fun setSetting(key: String, value: String) { ds.connection.use { c -> c.prepareStatement("INSERT INTO settings (key, value) VALUES (?, ?) ON CONFLICT (key) DO UPDATE SET value = EXCLUDED.value").use { it.setString(1, key); it.setString(2, value); it.executeUpdate() } } }
    override fun addLook(owner: String, body: String, now: Long): Long = ds.connection.use { c ->
        c.prepareStatement("DELETE FROM look_logs WHERE created_at < ? OR id <= (SELECT coalesce(max(id), 0) - ? FROM look_logs)").use { it.setLong(1, now - LookRules.DAYS * DAY_MS); it.setInt(2, LookRules.KEEP); it.executeUpdate() }
        c.prepareStatement("INSERT INTO look_logs (owner, created_at, body) VALUES (?,?,?) RETURNING id").use { it.setString(1, owner); it.setLong(2, now); it.setString(3, body); it.executeQuery().use { r -> r.next(); r.getLong(1) } }
    }
    override fun looks(limit: Int): List<LookRecord> = ds.connection.use { c -> c.prepareStatement("SELECT id, owner, created_at, body FROM look_logs ORDER BY id DESC LIMIT ?").use { it.setInt(1, limit); it.executeQuery().use { r -> buildList { while (r.next()) add(LookRecord(r.getLong(1), r.getString(2), r.getLong(3), r.getString(4))) } } } }
    override fun clearLooks(): Int = ds.connection.use { c -> c.createStatement().use { it.executeUpdate("DELETE FROM look_logs") } }

    override fun adSettings(): AdSettings = ds.connection.use { c ->
        c.prepareStatement("SELECT key, value FROM settings WHERE key IN ('ads_enabled', 'ad_wait_seconds')").use {
            it.executeQuery().use { r ->
                val m = buildMap { while (r.next()) put(r.getString(1), r.getString(2)) }
                AdSettings(m["ads_enabled"]?.toBooleanStrictOrNull() ?: true, m["ad_wait_seconds"]?.toIntOrNull()?.coerceIn(0, AdSettings.MAX_WAIT) ?: AdSettings.DEFAULT_WAIT)
            }
        }
    }

    override fun setAdSettings(s: AdSettings) = ds.connection.use { c ->
        c.prepareStatement("INSERT INTO settings (key, value) VALUES (?, ?) ON CONFLICT (key) DO UPDATE SET value = EXCLUDED.value").use {
            for ((k, v) in listOf("ads_enabled" to s.enabled.toString(), "ad_wait_seconds" to s.waitSec.toString())) { it.setString(1, k); it.setString(2, v); it.executeUpdate() }
        }
    }

    override fun purgeCrashes(now: Long): Int {
        val limit = now - crashRetentionDays() * DAY_MS
        return ds.connection.use { c -> c.prepareStatement("DELETE FROM crash_reports WHERE created_at < ?").use { it.setLong(1, limit); it.executeUpdate() } }
    }

    override fun addNotice(title: String, body: String, userId: String?, now: Long): Notice = ds.connection.use { c ->
        c.prepareStatement("INSERT INTO notices (title, body, created_at, user_id) VALUES (?,?,?,?) RETURNING id").use {
            it.setString(1, title); it.setString(2, body); it.setLong(3, now); it.setString(4, userId)
            it.executeQuery().use { r -> r.next(); Notice(r.getLong(1), title, body, now, userId) }
        }
    }

    private fun notices(rs: java.sql.ResultSet) = buildList { while (rs.next()) add(Notice(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getLong(4), rs.getString(5))) }

    override fun noticesFor(userId: String?, afterId: Long, limit: Int): List<Notice> = ds.connection.use { c ->
        c.prepareStatement("SELECT id, title, body, created_at, user_id FROM notices WHERE id > ? AND (user_id IS NULL OR user_id = ?) ORDER BY id LIMIT ?").use {
            it.setLong(1, afterId); it.setString(2, userId); it.setInt(3, limit); it.executeQuery().use(::notices)
        }
    }

    override fun recentNotices(limit: Int): List<Notice> = ds.connection.use { c ->
        c.prepareStatement("SELECT id, title, body, created_at, user_id FROM notices ORDER BY id DESC LIMIT ?").use {
            it.setInt(1, limit); it.executeQuery().use(::notices)
        }
    }
}

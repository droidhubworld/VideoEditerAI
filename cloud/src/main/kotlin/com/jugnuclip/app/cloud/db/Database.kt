package com.jugnuclip.app.cloud.db

import com.jugnuclip.app.cloud.config.Env
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import javax.sql.DataSource

/**
 * PostgreSQL se jodna. Environment:
 *   DATABASE_URL       jdbc:postgresql://host:5432/videomaker
 *   DATABASE_USER, DATABASE_PASSWORD
 * Table pehli baar apne aap ban jati hain (migrate).
 */
object Database {
    fun fromEnv(): DataSource? {
        val url = Env.get("DATABASE_URL")?.takeIf { it.isNotBlank() } ?: return null
        return connect(url, Env.get("DATABASE_USER"), Env.get("DATABASE_PASSWORD"))
    }

    fun connect(url: String, user: String?, password: String?): DataSource {
        require(url.startsWith("jdbc:postgresql:")) { "DATABASE_URL jdbc:postgresql:// se shuru ho" }
        val ds = HikariDataSource(HikariConfig().apply {
            jdbcUrl = url; if (!user.isNullOrBlank()) username = user; if (password != null) this.password = password
            maximumPoolSize = (Env.get("DATABASE_POOL")?.toIntOrNull() ?: 10)
            poolName = "videomaker-pg"
        })
        migrate(ds); return ds
    }

    /** Version se ginti: har naya badlaav list me neeche jodo, purana kabhi mat badlo. */
    private val migrations = listOf(
        """
        CREATE TABLE users (
            id text PRIMARY KEY, email text NOT NULL, salt text NOT NULL, hash text NOT NULL, iterations int NOT NULL,
            created_at bigint NOT NULL, plan text NOT NULL DEFAULT 'free');
        CREATE UNIQUE INDEX users_email_uq ON users (email);
        CREATE TABLE api_keys (
            id text PRIMARY KEY, label text NOT NULL, hash text NOT NULL UNIQUE, created_at bigint NOT NULL,
            revoked boolean NOT NULL DEFAULT false, user_id text REFERENCES users(id));
        CREATE UNIQUE INDEX api_keys_user_uq ON api_keys (user_id) WHERE user_id IS NOT NULL;
        CREATE TABLE sessions (
            token_hash text PRIMARY KEY, user_id text NOT NULL REFERENCES users(id) ON DELETE CASCADE,
            csrf text NOT NULL, expires bigint NOT NULL);
        CREATE INDEX sessions_expires_ix ON sessions (expires);
        """,
        """
        CREATE TABLE devices (
            install_id text PRIMARY KEY, owner text NOT NULL, platform text NOT NULL, app_version text NOT NULL,
            first_seen bigint NOT NULL, last_seen bigint NOT NULL);
        CREATE INDEX devices_owner_ix ON devices (owner);
        CREATE TABLE usage_daily (
            owner text NOT NULL, day bigint NOT NULL, kind text NOT NULL, n bigint NOT NULL DEFAULT 0, bytes bigint NOT NULL DEFAULT 0,
            PRIMARY KEY (owner, day, kind));
        CREATE TABLE notices (
            id bigserial PRIMARY KEY, title text NOT NULL, body text NOT NULL, created_at bigint NOT NULL, user_id text);
        CREATE INDEX notices_user_ix ON notices (user_id, id);
        """,
        """
        DROP INDEX IF EXISTS api_keys_user_uq;
        CREATE INDEX api_keys_user_ix ON api_keys (user_id);
        CREATE TABLE password_resets (
            token_hash text PRIMARY KEY, user_id text NOT NULL REFERENCES users(id) ON DELETE CASCADE, expires bigint NOT NULL);
        CREATE INDEX password_resets_user_ix ON password_resets (user_id);
        """,
        """
        CREATE TABLE crash_reports (
            id bigserial PRIMARY KEY, owner text NOT NULL, install_id text NOT NULL, platform text NOT NULL, app_version text NOT NULL,
            kind text NOT NULL, signature text NOT NULL, title text NOT NULL, body text NOT NULL, created_at bigint NOT NULL);
        CREATE INDEX crash_reports_sig_ix ON crash_reports (signature);
        """,
        """
        CREATE TABLE settings (key text PRIMARY KEY, value text NOT NULL);
        """,
        """
        CREATE TABLE social_links (owner text NOT NULL, provider text NOT NULL, secret text NOT NULL, PRIMARY KEY (owner, provider));
        """,
        """
        ALTER TABLE devices ADD COLUMN device_id text;
        UPDATE devices SET device_id = install_id;
        ALTER TABLE devices ALTER COLUMN device_id SET NOT NULL;
        ALTER TABLE devices DROP CONSTRAINT devices_pkey;
        ALTER TABLE devices ADD PRIMARY KEY (device_id, owner);
        """,
        """
        ALTER TABLE users ADD COLUMN name text NOT NULL DEFAULT '';
        """,
        """
        CREATE TABLE look_logs (id bigserial PRIMARY KEY, owner text NOT NULL, created_at bigint NOT NULL, body text NOT NULL);
        """,
    )

    fun migrate(ds: DataSource) = ds.connection.use { c ->
        c.autoCommit = false
        c.createStatement().use { it.execute("SELECT pg_advisory_xact_lock(727274)") } // do server ek saath chalein to ek hi migrate kare
        c.createStatement().use { it.execute("CREATE TABLE IF NOT EXISTS schema_version (v int NOT NULL)") }
        val cur = c.createStatement().use { st -> st.executeQuery("SELECT coalesce(max(v), 0) FROM schema_version").use { r -> r.next(); r.getInt(1) } }
        for (i in cur until migrations.size) {
            c.createStatement().use { it.execute(migrations[i]) }
            c.prepareStatement("INSERT INTO schema_version (v) VALUES (?)").use { it.setInt(1, i + 1); it.executeUpdate() }
        }
        c.commit()
    }

    /** Unique-pabandi tootne ki galti? */
    fun isUniqueViolation(e: java.sql.SQLException) = e.sqlState == "23505"
}

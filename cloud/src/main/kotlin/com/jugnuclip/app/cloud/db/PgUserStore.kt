package com.jugnuclip.app.cloud.db

import com.jugnuclip.app.cloud.accounts.Passwords
import com.jugnuclip.app.cloud.accounts.SignupRules
import com.jugnuclip.app.cloud.accounts.UserStore
import java.sql.ResultSet
import java.util.UUID
import javax.sql.DataSource

class PgUserStore(private val ds: DataSource) : UserStore {
    private fun row(r: ResultSet) = UserStore.User(r.getString("id"), r.getString("email"), r.getString("salt"), r.getString("hash"),
        r.getInt("iterations"), r.getLong("created_at"), r.getString("plan"), r.getString("name"))

    override fun signup(email: String, password: String, now: Long, name: String): UserStore.Signup {
        val e = normalize(email)
        SignupRules.check(e, password)?.let { return UserStore.Signup.Invalid(it) }
        val salt = Passwords.newSalt()
        val u = UserStore.User(UUID.randomUUID().toString().take(12), e, salt, Passwords.hash(password, salt), Passwords.ITERATIONS, now, name = SignupRules.name(name))
        return try {
            ds.connection.use { c -> c.prepareStatement("INSERT INTO users (id, email, salt, hash, iterations, created_at, plan, name) VALUES (?,?,?,?,?,?,?,?)").use {
                it.setString(1, u.id); it.setString(2, u.email); it.setString(3, u.salt); it.setString(4, u.hash)
                it.setInt(5, u.iterations); it.setLong(6, u.createdAt); it.setString(7, u.plan); it.setString(8, u.name); it.executeUpdate()
            } }
            UserStore.Signup.Ok(u)
        } catch (ex: java.sql.SQLException) {
            if (Database.isUniqueViolation(ex)) UserStore.Signup.EmailTaken else throw ex
        }
    }

    private val dummySalt = Passwords.newSalt()

    override fun authenticate(email: String, password: String): UserStore.User? {
        val u = ds.connection.use { c -> c.prepareStatement("SELECT * FROM users WHERE email = ?").use {
            it.setString(1, normalize(email)); it.executeQuery().use { r -> if (r.next()) row(r) else null }
        } }
        if (u == null) { Passwords.hash(password, dummySalt); return null } // galat email par bhi utna hi samay
        return u.takeIf { Passwords.verify(password, it.salt, it.hash, it.iterations) }
    }

    override fun get(id: String): UserStore.User? = ds.connection.use { c -> c.prepareStatement("SELECT * FROM users WHERE id = ?").use {
        it.setString(1, id); it.executeQuery().use { r -> if (r.next()) row(r) else null }
    } }

    override fun byEmail(email: String): UserStore.User? = ds.connection.use { c -> c.prepareStatement("SELECT * FROM users WHERE email = ?").use {
        it.setString(1, normalize(email)); it.executeQuery().use { r -> if (r.next()) row(r) else null }
    } }

    override fun setPassword(userId: String, newPassword: String): String? {
        if (!SignupRules.passwordOk(newPassword)) return "password"
        val salt = Passwords.newSalt()
        ds.connection.use { c -> c.prepareStatement("UPDATE users SET salt = ?, hash = ?, iterations = ? WHERE id = ?").use {
            it.setString(1, salt); it.setString(2, Passwords.hash(newPassword, salt)); it.setInt(3, Passwords.ITERATIONS); it.setString(4, userId); it.executeUpdate()
        } }
        return null
    }

    override fun delete(userId: String) { ds.connection.use { c -> c.prepareStatement("DELETE FROM users WHERE id = ?").use { it.setString(1, userId); it.executeUpdate() } } }

    override fun list(): List<UserStore.User> = ds.connection.use { c -> c.createStatement().use { st ->
        st.executeQuery("SELECT * FROM users ORDER BY created_at").use { r -> buildList { while (r.next()) add(row(r)) } }
    } }
}

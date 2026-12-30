package com.jugnuclip.app.cloud.accounts

import kotlinx.serialization.json.*
import java.io.File
import java.util.UUID

/** Users ka khata. `plan` abhi sab "free" hain; baad me payment isi se judega. */
class FileUserStore(private val file: File) : UserStore {
    private val lock = Any()
    private var users: List<UserStore.User> = load()

    private fun load(): List<UserStore.User> = runCatching {
        Json.parseToJsonElement(file.readText()).jsonArray.map {
            val o = it.jsonObject
            UserStore.User(o["id"]!!.jsonPrimitive.content, o["email"]!!.jsonPrimitive.content, o["salt"]!!.jsonPrimitive.content,
                o["hash"]!!.jsonPrimitive.content, o["iterations"]!!.jsonPrimitive.int, o["createdAt"]!!.jsonPrimitive.long,
                o["plan"]?.jsonPrimitive?.contentOrNull ?: "free", o["name"]?.jsonPrimitive?.contentOrNull.orEmpty())
        }
    }.getOrDefault(emptyList())

    private fun save() {
        file.parentFile?.mkdirs()
        file.writeText(JsonArray(users.map {
            buildJsonObject {
                put("id", it.id); put("email", it.email); put("salt", it.salt); put("hash", it.hash)
                put("iterations", it.iterations); put("createdAt", it.createdAt); put("plan", it.plan); put("name", it.name)
            }
        }).toString())
    }

    override fun signup(email: String, password: String, now: Long, name: String): UserStore.Signup {
        val e = normalize(email)
        SignupRules.check(e, password)?.let { return UserStore.Signup.Invalid(it) }
        val salt = Passwords.newSalt()
        val hash = Passwords.hash(password, salt)
        synchronized(lock) {
            if (users.any { it.email == e }) return UserStore.Signup.EmailTaken
            val u = UserStore.User(UUID.randomUUID().toString().take(12), e, salt, hash, Passwords.ITERATIONS, now, name = SignupRules.name(name))
            users = users + u; save(); return UserStore.Signup.Ok(u)
        }
    }

    private val dummySalt = Passwords.newSalt()

    /** Galat email par bhi utna hi samay lagta hai (kaun sa email registered hai, ye na khule). */
    override fun authenticate(email: String, password: String): UserStore.User? {
        val u = synchronized(lock) { users.firstOrNull { it.email == normalize(email) } }
        if (u == null) { Passwords.hash(password, dummySalt); return null }
        return u.takeIf { Passwords.verify(password, it.salt, it.hash, it.iterations) }
    }

    override fun get(id: String): UserStore.User? = synchronized(lock) { users.firstOrNull { it.id == id } }
    override fun byEmail(email: String): UserStore.User? = synchronized(lock) { users.firstOrNull { it.email == normalize(email) } }

    override fun setPassword(userId: String, newPassword: String): String? {
        if (!SignupRules.passwordOk(newPassword)) return "password"
        val salt = Passwords.newSalt(); val hash = Passwords.hash(newPassword, salt)
        synchronized(lock) {
            users = users.map { if (it.id == userId) it.copy(salt = salt, hash = hash, iterations = Passwords.ITERATIONS) else it }; save()
        }
        return null
    }
    override fun delete(userId: String) { synchronized(lock) { users = users.filter { it.id != userId }; save() } }
    override fun list(): List<UserStore.User> = synchronized(lock) { users }
}

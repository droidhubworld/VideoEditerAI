package com.jugnuclip.app.cloud.accounts

/** Users ka khata. Do roop: FileUserStore (dev) aur PgUserStore (asli, PostgreSQL). */
interface UserStore {
    data class User(
        val id: String, val email: String, val salt: String, val hash: String, val iterations: Int,
        val createdAt: Long, val plan: String = "free",
        /** User ne diya to; warna khali. */
        val name: String = "",
    )

    sealed interface Signup {
        data class Ok(val user: User) : Signup
        data object EmailTaken : Signup
        data class Invalid(val why: String) : Signup
    }

    fun normalize(email: String) = email.trim().lowercase()
    fun signup(email: String, password: String, now: Long = System.currentTimeMillis(), name: String = ""): Signup
    fun authenticate(email: String, password: String): User?
    fun get(id: String): User?
    fun byEmail(email: String): User?
    /** Naya password (rules wahi jo signup ke). Galat ho to Some("password"), theek ho to null. */
    fun setPassword(userId: String, newPassword: String): String?
    fun list(): List<User>
    /** Khata hamesha ke liye mitao (user ne khud maanga). */
    fun delete(userId: String)
}

/** Password bhoolne ka ek-baar chalne wala token. Store me sirf sha256; ek user ka naya token purane ko hata deta hai. */
interface ResetStore {
    /** Asli token (email me jata hai). */
    fun create(userId: String, now: Long = System.currentTimeMillis(), ttlMs: Long = 60 * 60_000L): String
    /** Token sahi aur na-expire ho to uska user id, aur token turant khatam (ek hi baar chalta hai). */
    fun consume(token: String?, now: Long = System.currentTimeMillis()): String?
}

/** Login session. Cookie me random token; store me uska sha256. */
interface SessionStore {
    data class Session(val userId: String, val csrf: String, val expires: Long)

    /** (cookie token, session) */
    fun create(userId: String, now: Long = System.currentTimeMillis()): Pair<String, Session>
    fun get(token: String?, now: Long = System.currentTimeMillis()): Session?
    fun destroy(token: String?)
    /** User ke sabhi login (password badalne par). */
    fun destroyAll(userId: String)
}

/** Email/password ke niyam, dono store me ek jaise. */
/** Password ki lambai ka niyam (routes se bhi). */
object PasswordRules { fun ok(p: String) = p.length in 8..200 }

internal object SignupRules {
    private val emailRegex = Regex("^[^\\s@]{1,64}@[^\\s@]{1,190}\\.[^\\s@]{2,}$")
    /** Naam marzi ka hai, isliye galat naam par signup kabhi nahi rukta: ek line, 60 akshar, chhupe akshar (ulti disha wale bhi) hata kar. */
    fun name(raw: String) = raw.replace(Regex("[\\p{Cc}\\u202A-\\u202E\\u2066-\\u2069\\s]+"), " ").trim().let { it.substring(0, it.offsetByCodePoints(0, minOf(60, it.codePointCount(0, it.length)))) }.trim()
    fun passwordOk(password: String) = PasswordRules.ok(password)
    fun check(email: String, password: String): String? = when {
        email.length > 254 || !emailRegex.matches(email) -> "email"
        !passwordOk(password) -> "password"
        else -> null
    }
}

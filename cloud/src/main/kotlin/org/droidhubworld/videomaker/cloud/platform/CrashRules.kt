package org.droidhubworld.videomaker.cloud.platform

/** ऐप se aayi crash / fail-job ki report (pehle se saaf ki hui). `signature` = ek jaisi galtiyon ko jodne wali chhoti pehchaan. */
data class CrashRecord(val id: Long, val owner: String, val installId: String, val platform: String, val appVersion: String,
                       val kind: String, val signature: String, val title: String, val body: String, val createdAt: Long)

/** Aane wali crash report ko saaf karo (ऐप kuch bhi bheje, gandagi/lambi cheez/nijee jaankari na ghuse). */
object CrashRules {
    private val kinds = setOf("crash", "job", "server")
    const val MAX_BODY = 20_000
    const val DEFAULT_DAYS = 7
    fun clampDays(d: Int) = d.coerceIn(1, 365)

    private val exName = Regex("""[\w.$]+(Exception|Error)\b""")

    /** Ek jaisi galtiyon ki pehchaan: pehli ...Exception/Error ka naam + uski pehli stack line; sankhya/hex hata kar. */
    fun signature(kind: String, title: String, body: String): String {
        val head = body.lineSequence().firstNotNullOfOrNull { exName.find(it)?.value } ?: title.take(60)
        val frame = body.lineSequence().firstOrNull { it.trim().startsWith("at ") }?.trim()?.take(120).orEmpty()
        return "$kind|$head|$frame".replace(Regex("""0x[0-9a-fA-F]+|\d{3,}"""), "#").take(200)
    }

    fun redact(s: String): String = s
        .replace(Regex("""/(Users|home)/[^/\s"']+"""), "/~")
        .replace(Regex("""/Volumes/[^\s"']+"""), "<path>")
        .replace(Regex("""vm_[A-Za-z0-9_-]{16,}"""), "vm_<hidden>")
        .replace(Regex("""(?i)(x-token|x-api-key|authorization|password|token)\s*[:=]\s*\S+"""), "$1=<hidden>")

    fun clean(installId: String, platform: String, appVersion: String, kind: String, title: String, body: String, now: Long): CrashRecord? {
        if (!Regex("[A-Za-z0-9-]{8,64}").matches(installId) || kind !in kinds || body.isBlank()) return null
        val b = redact(body).take(MAX_BODY); val t = redact(title).lineSequence().firstOrNull().orEmpty().take(200)
        return CrashRecord(0, "", installId, platform.take(20).filter { it.isLetterOrDigit() || it in " .-_" },
            appVersion.take(20).filter { it.isLetterOrDigit() || it in ".-_+" }, kind, signature(kind, t, b), t, b, now)
    }
}

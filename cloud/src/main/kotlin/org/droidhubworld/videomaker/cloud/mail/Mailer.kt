package org.droidhubworld.videomaker.cloud.mail

/**
 * Email bhejne ki saamanya parat. Kisi bhi email seva se chalti hai: `MAIL_PROVIDER` badlo, baaki code wahi.
 *   smtp / gmail / outlook / zoho / yahoo / sendgrid / mailgun / brevo / resend   (SMTP; naam wale me host pehle se bhara hai)
 *   webhook   koi bhi HTTP API (SES, Postmark, apna service...) ko JSON POST
 *   log       asli email nahi, server ke log me chhapta hai (sirf local jaanch ke liye)
 */
interface Mailer {
    val name: String
    /** Fail hone par exception (message me wajah). */
    fun send(to: String, subject: String, text: String)
}

class MailConfigException(message: String) : Exception(message)

object MailFactory {
    private data class Preset(val host: String, val port: Int, val security: String)
    private val presets = mapOf(
        "gmail" to Preset("smtp.gmail.com", 587, "starttls"),
        "outlook" to Preset("smtp.office365.com", 587, "starttls"),
        "zoho" to Preset("smtp.zoho.com", 587, "starttls"),       // India khate ke liye MAIL_SMTP_HOST=smtp.zoho.in
        "yahoo" to Preset("smtp.mail.yahoo.com", 587, "starttls"),
        "sendgrid" to Preset("smtp.sendgrid.net", 587, "starttls"), // user = apikey
        "mailgun" to Preset("smtp.mailgun.org", 587, "starttls"),
        "brevo" to Preset("smtp-relay.brevo.com", 587, "starttls"),
        "resend" to Preset("smtp.resend.com", 465, "ssl"),          // user = resend
    )
    val providers: Set<String> get() = presets.keys + setOf("smtp", "webhook", "log")

    /** Settings na ho to null (email band). Galat ho to MailConfigException (saaf wajah ke saath). */
    fun fromEnv(get: (String) -> String?): Mailer? {
        val provider = get("MAIL_PROVIDER")?.trim()?.lowercase().orEmpty()
        if (provider.isEmpty()) return null
        fun need(k: String) = get(k)?.trim()?.takeIf { it.isNotEmpty() } ?: throw MailConfigException("$k set karo ($provider ke liye zaroori)")
        if (provider == "log") return LogMailer()
        val from = need("MAIL_FROM")
        val fromName = get("MAIL_FROM_NAME")?.trim()?.takeIf { it.isNotEmpty() } ?: "VideoMaker"
        Smtp.checkAddress(from)?.let { throw MailConfigException("MAIL_FROM: $it") }
        if (provider == "webhook") {
            val url = need("MAIL_WEBHOOK_URL")
            if (!(url.startsWith("https://") || url.startsWith("http://localhost") || url.startsWith("http://127.0.0.1"))) throw MailConfigException("MAIL_WEBHOOK_URL https:// se shuru ho")
            return WebhookMailer(url, get("MAIL_WEBHOOK_TOKEN")?.takeIf { it.isNotBlank() }, from, fromName)
        }
        val preset = presets[provider]
        if (provider != "smtp" && preset == null) throw MailConfigException("MAIL_PROVIDER '$provider' nahi pehchana. Chuno: ${providers.sorted().joinToString(", ")}")
        val security = (get("MAIL_SMTP_SECURITY")?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: preset?.security ?: "starttls")
        if (security !in setOf("starttls", "ssl", "none")) throw MailConfigException("MAIL_SMTP_SECURITY: starttls, ssl ya none")
        val host = get("MAIL_SMTP_HOST")?.trim()?.takeIf { it.isNotEmpty() } ?: preset?.host ?: throw MailConfigException("MAIL_SMTP_HOST set karo")
        val port = get("MAIL_SMTP_PORT")?.trim()?.takeIf { it.isNotEmpty() }?.toIntOrNull()
            ?: preset?.port?.takeIf { get("MAIL_SMTP_SECURITY").isNullOrBlank() } ?: if (security == "ssl") 465 else if (security == "none") 25 else 587
        val user = get("MAIL_SMTP_USER")?.trim()?.takeIf { it.isNotEmpty() }
        val pass = get("MAIL_SMTP_PASSWORD")?.takeIf { it.isNotEmpty() }
        if ((user == null) != (pass == null)) throw MailConfigException("MAIL_SMTP_USER aur MAIL_SMTP_PASSWORD dono do (ya dono mat do)")
        return SmtpMailer(provider, host, port, security, user, pass, from, fromName)
    }
}

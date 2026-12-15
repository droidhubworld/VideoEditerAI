package org.droidhubworld.videomaker.cloud.mail

import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Base64
import java.util.Locale
import java.util.UUID
import javax.net.ssl.SNIHostName
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

object Smtp {
    /** Pate me CR/LF, space ya <> nahi (header injection roko). Theek ho to null, warna wajah. */
    fun checkAddress(a: String): String? =
        if (a.length > 254 || !Regex("^[A-Za-z0-9._%+'-]{1,64}@[A-Za-z0-9.-]{1,190}\\.[A-Za-z]{2,}$").matches(a)) "galat email pata" else null

    /** Subject/naam me non-ASCII ho to RFC 2047 (=?UTF-8?B?...?=); CR/LF hamesha hata do. */
    fun headerText(s: String): String {
        val clean = s.replace(Regex("[\\r\\n]+"), " ").trim()
        return if (clean.all { it.code in 32..126 }) clean else "=?UTF-8?B?" + Base64.getEncoder().encodeToString(clean.toByteArray(Charsets.UTF_8)) + "?="
    }

    fun message(from: String, fromName: String, to: String, subject: String, text: String): String {
        val body = Base64.getMimeEncoder(76, "\r\n".toByteArray()).encodeToString(text.toByteArray(Charsets.UTF_8))
        val domain = from.substringAfter('@')
        return buildString {
            append("From: ").append(headerText(fromName)).append(" <").append(from).append(">\r\n")
            append("To: <").append(to).append(">\r\n")
            append("Subject: ").append(headerText(subject)).append("\r\n")
            append("Date: ").append(DateTimeFormatter.RFC_1123_DATE_TIME.withLocale(Locale.ENGLISH).format(ZonedDateTime.now(ZoneOffset.UTC))).append("\r\n")
            append("Message-ID: <").append(UUID.randomUUID()).append('@').append(domain).append(">\r\n")
            append("MIME-Version: 1.0\r\nContent-Type: text/plain; charset=UTF-8\r\nContent-Transfer-Encoding: base64\r\n\r\n")
            append(body).append("\r\n")
        }
    }
}

/** SMTP (kisi bhi seva ka): ssl (465), starttls (587) ya none (sirf apne hi machine par). Sirf JDK, koi bahari library nahi. */
class SmtpMailer(
    override val name: String, private val host: String, private val port: Int, private val security: String,
    private val user: String?, private val password: String?, private val from: String, private val fromName: String,
    private val timeoutMs: Int = 20_000,
) : Mailer {

    init {
        // Bina encryption ke password sirf apne machine par bheja ja sakta hai
        if (security == "none" && user != null && host !in setOf("localhost", "127.0.0.1", "::1"))
            throw MailConfigException("MAIL_SMTP_SECURITY=none ke saath password dusre server ko nahi bheja jata; starttls ya ssl lo")
    }

    private class Conn(var sock: Socket) {
        lateinit var rd: BufferedReader; lateinit var out: OutputStream
        fun bind() { rd = BufferedReader(InputStreamReader(sock.getInputStream(), Charsets.ISO_8859_1)); out = sock.getOutputStream() }
    }

    /** Ek (ya kai) pankti ka jawab padho; (code, poora text). */
    private fun read(c: Conn): Pair<Int, String> {
        val sb = StringBuilder(); var code: Int
        while (true) {
            val l = c.rd.readLine() ?: throw java.io.IOException("server ne beech me connection band kar diya")
            sb.append(l).append('\n')
            code = l.take(3).toIntOrNull() ?: throw java.io.IOException("SMTP ka jawab samajh nahi aaya")
            if (l.length < 4 || l[3] != '-') break
        }
        return code to sb.toString()
    }

    private fun cmd(c: Conn, line: String, vararg ok: Int): String {
        c.out.write((line + "\r\n").toByteArray(Charsets.ISO_8859_1)); c.out.flush()
        val (code, text) = read(c)
        if (code !in ok) throw java.io.IOException("SMTP '${line.take(10).substringBefore(' ')}' par $code: ${text.trim().take(160)}")
        return text
    }

    private fun tls(raw: Socket): SSLSocket {
        val s = (SSLSocketFactory.getDefault() as SSLSocketFactory).createSocket(raw, host, port, true) as SSLSocket
        s.sslParameters = s.sslParameters.apply { endpointIdentificationAlgorithm = "HTTPS"; serverNames = listOf(SNIHostName(host)) } // naam ka milan zaroori
        s.soTimeout = timeoutMs; s.startHandshake(); return s
    }

    override fun send(to: String, subject: String, text: String) {
        Smtp.checkAddress(to)?.let { throw IllegalArgumentException("to: $it") }
        // (apply { } me `port` Socket.getPort() ban jata hai = 0; isliye seedha likha)
        val raw = Socket(); raw.soTimeout = timeoutMs; raw.connect(InetSocketAddress(host, port), timeoutMs)
        val c = Conn(if (security == "ssl") tls(raw) else raw)
        try {
            c.bind(); read(c).let { if (it.first != 220) throw java.io.IOException("server ne swagat nahi kiya: ${it.second.trim().take(120)}") }
            var caps = cmd(c, "EHLO videomaker.local", 250)
            if (security == "starttls") {
                if (!caps.contains("STARTTLS", ignoreCase = true)) throw java.io.IOException("server STARTTLS nahi deta; MAIL_SMTP_SECURITY=ssl try karo")
                cmd(c, "STARTTLS", 220); c.sock = tls(c.sock); c.bind()
                caps = cmd(c, "EHLO videomaker.local", 250)
            }
            if (user != null && password != null) {
                val up = caps.lineSequence().firstOrNull { it.contains("AUTH", ignoreCase = true) }?.uppercase().orEmpty()
                val enc = Base64.getEncoder()
                if (up.contains("PLAIN") || up.isEmpty()) cmd(c, "AUTH PLAIN " + enc.encodeToString("\u0000$user\u0000$password".toByteArray(Charsets.UTF_8)), 235)
                else {
                    cmd(c, "AUTH LOGIN", 334); cmd(c, enc.encodeToString(user.toByteArray()), 334); cmd(c, enc.encodeToString(password.toByteArray()), 235)
                }
            }
            cmd(c, "MAIL FROM:<$from>", 250); cmd(c, "RCPT TO:<$to>", 250, 251); cmd(c, "DATA", 354)
            val msg = Smtp.message(from, fromName, to, subject, text).replace("\r\n.", "\r\n..") // base64 me '.' nahi aata, phir bhi surakshit
            c.out.write((msg + ".\r\n").toByteArray(Charsets.ISO_8859_1)); c.out.flush()
            read(c).let { if (it.first != 250) throw java.io.IOException("email swikar nahi hua: ${it.second.trim().take(160)}") }
            runCatching { cmd(c, "QUIT", 221) }
        } finally { runCatching { c.sock.close() } }
    }
}

package org.droidhubworld.videomaker.cloud.mail

import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

/** Asli email nahi bhejta: server ke log me chhapta hai. Sirf local jaanch ke liye (link log me dikhta hai). */
class LogMailer : Mailer {
    override val name = "log"
    override fun send(to: String, subject: String, text: String) { println("--- EMAIL (log mode) ---\nTo: $to\nSubject: $subject\n\n$text\n------------------------") }
}

/**
 * Koi bhi HTTP email API: POST JSON {from, fromName, to, subject, text}. `Authorization: Bearer <token>` (agar diya).
 * Apni chhoti si service ya Zapier/n8n/Lambda iske peeche rakh kar SES, Postmark aadi kisi se bhi bhej sakte ho.
 */
class WebhookMailer(private val url: String, private val token: String?, private val from: String, private val fromName: String) : Mailer {
    override val name = "webhook"
    private val http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build()
    override fun send(to: String, subject: String, text: String) {
        Smtp.checkAddress(to)?.let { throw IllegalArgumentException("to: $it") }
        val body = buildJsonObject { put("from", from); put("fromName", fromName); put("to", to); put("subject", subject); put("text", text) }
        val b = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(20)).header("Content-Type", "application/json")
        if (token != null) b.header("Authorization", "Bearer $token")
        val r = http.send(b.POST(HttpRequest.BodyPublishers.ofString(body.toString())).build(), HttpResponse.BodyHandlers.ofString())
        if (r.statusCode() !in 200..299) throw java.io.IOException("webhook ne ${r.statusCode()} diya")
    }
}

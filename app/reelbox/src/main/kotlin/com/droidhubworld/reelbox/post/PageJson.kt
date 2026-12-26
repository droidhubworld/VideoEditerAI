package com.droidhubworld.reelbox.post

import kotlinx.serialization.json.*
import java.net.URI

/** Page ke `<script ... data-sjs>` me rakha JSON; Instagram aur Facebook dono isi tarah bhejte hain. `about` me se koi shabd ho wahi. */
internal fun pageJson(html: String, vararg about: String): Sequence<JsonElement> = sequence {
    var at = 0
    while (true) {
        val tag = html.indexOf("<script", at).takeIf { it >= 0 } ?: break
        val open = html.indexOf('>', tag).takeIf { it >= 0 } ?: break
        val end = html.indexOf("</script>", open).takeIf { it >= 0 } ?: break
        if ("data-sjs" in html.substring(tag, open)) {
            val json = html.substring(open + 1, end)
            if (about.any { it in json }) runCatching { Json.parseToJsonElement(json) }.getOrNull()?.let { yield(it) }
        }
        at = end
    }
}

/** Is element ke andar ke saare object, khud samet, upar se neeche. */
internal fun JsonElement.objects(): Sequence<JsonObject> = sequence {
    when (val e = this@objects) {
        is JsonArray -> for (x in e) yieldAll(x.objects())
        is JsonObject -> { yield(e); for (x in e.values) yieldAll(x.objects()) }
        else -> {}
    }
}

internal fun JsonObject.text(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull

/** File sirf Instagram / Facebook ke apne CDN se utaro. */
internal fun isMediaHost(url: String): Boolean {
    val u = runCatching { URI(url) }.getOrNull() ?: return false
    val h = u.host?.lowercase() ?: return false
    return u.scheme == "https" && (h.endsWith(".cdninstagram.com") || h.endsWith(".fbcdn.net"))
}

package org.droidhubworld.videomaker.cloud.platform

import java.util.concurrent.CopyOnWriteArrayList

/** Jude hue ऐप (WebSocket). Naya notice milte hi unhe turant bhejta hai. Ek hi process me; kai servers ho to har ek apne hi connections ko bhejta hai. */
class NoticeHub {
    class Conn(val userId: String?, val ownerId: String?, val send: (String) -> Unit)
    private val conns = CopyOnWriteArrayList<Conn>()

    fun add(c: Conn) { conns.add(c) }
    fun remove(c: Conn) { conns.remove(c) }
    val size get() = conns.size
    fun countFor(ownerId: String?) = conns.count { it.ownerId == ownerId }

    /** `n.userId == null` = sabko, warna sirf us user ke connections ko. */
    fun publish(n: Notice) {
        val json = kotlinx.serialization.json.buildJsonObject {
            put("id", kotlinx.serialization.json.JsonPrimitive(n.id)); put("title", kotlinx.serialization.json.JsonPrimitive(n.title))
            put("body", kotlinx.serialization.json.JsonPrimitive(n.body)); put("createdAt", kotlinx.serialization.json.JsonPrimitive(n.createdAt))
        }.toString()
        conns.filter { n.userId == null || it.userId == n.userId }.forEach { runCatching { it.send(json) } }
    }
}

package com.jugnuclip.app.cloud.platform

import kotlinx.serialization.json.*

/** "Video dekhkar banao" ka ek log: sirf ank aur option ke naam; tasveer, gaana ya file ka naam kabhi nahi. */
data class LookRecord(val id: Long, val owner: String, val at: Long, val body: String)

object LookRules {
    const val KEEP = 500; const val DAYS = 60
    /** `unknown` = app pehchan nahi paya, `missing` = user ne naam likha par app me nahi mila, `alias` = doosre naam se mila. */
    val KINDS = setOf("unknown", "missing", "alias"); val STATUSES = setOf("open", "doing", "done", "no")
    private val CODE = Regex("[a-z0-9_.-]{1,40}")
    private fun line(s: String?, n: Int = 60) = s.orEmpty().replace(Regex("[\\p{Cc}\\s]+"), " ").trim().take(n)

    /** App kuchh bhi bheje, sirf jaane-pehchane khane rakho. null = galat. */
    fun clean(b: JsonObject): JsonObject? {
        fun JsonObject.num(k: String, top: Double) = (this[k] as? JsonPrimitive)?.doubleOrNull?.takeIf { it.isFinite() }?.coerceIn(0.0, top) ?: 0.0
        fun JsonObject.str(k: String) = (this[k] as? JsonPrimitive)?.contentOrNull
        val shots = (b["shots"] as? JsonArray)?.take(120)?.mapNotNull { it as? JsonObject } ?: return null
        return buildJsonObject {
            put("app", line(b.str("appVersion"), 20)); put("ms", b.num("ms", 1e7).toLong()); put("seconds", b.num("seconds", 1e4)); put("made", (b["made"] as? JsonPrimitive)?.booleanOrNull ?: false); put("lesson", (b["lesson"] as? JsonPrimitive)?.booleanOrNull ?: false); put("cuts", b.num("cuts", 500.0).toInt()); put("onBeat", b.num("onBeat", 500.0).toInt())
            put("shots", JsonArray(shots.map { s -> buildJsonObject { put("at", s.num("at", 1e4)); put("len", s.num("len", 1e4)); put("photo", (s["photo"] as? JsonPrimitive)?.booleanOrNull ?: false)
                for (k in listOf("move", "join", "person")) put(k, s.str(k)?.lowercase()?.takeIf(CODE::matches).orEmpty()); put("ideas", JsonArray((s["ideas"] as? JsonArray).orEmpty().take(8).mapNotNull { line((it as? JsonPrimitive)?.contentOrNull).takeIf(String::isNotEmpty)?.let(::JsonPrimitive) })) } }))
            put("steps", JsonArray((b["steps"] as? JsonArray).orEmpty().take(60).mapNotNull { it as? JsonObject }.mapNotNull { g -> val name = line(g.str("name")).ifEmpty { return@mapNotNull null }; val have = g.str("have")?.takeIf { it in setOf("YES", "PART", "NO") } ?: return@mapNotNull null
                buildJsonObject { put("name", name); put("ours", line(g.str("ours"))); put("have", have); put("at", g.num("at", 1e4)) } }))
            put("gaps", JsonArray((b["gaps"] as? JsonArray).orEmpty().take(60).mapNotNull { it as? JsonObject }.mapNotNull { g -> val kind = g.str("kind")?.takeIf { it in KINDS } ?: return@mapNotNull null; val name = line(g.str("name")).ifEmpty { return@mapNotNull null }
                buildJsonObject { put("kind", kind); put("name", name); put("ours", line(g.str("ours"))); put("at", g.num("at", 1e4)) } }))
        }
    }
    /** Reel asal me kab chali (server band ho to log baad me aata hai). Aage ka ya 30 din se purana samay nahi maante. */
    fun at(b: JsonObject, now: Long): Long = (b["when"] as? JsonPrimitive)?.longOrNull?.takeIf { it in now - 30L * 86_400_000..now } ?: now
    /** Doosri apps ke naam aur hamare (`scripts/guide_content.py` banata hai). */
    val names: JsonElement by lazy { LookRules::class.java.getResource("/guide/names.json")?.readText()?.let { runCatching { Json.parseToJsonElement(it) }.getOrNull() } ?: JsonArray(emptyList()) }
    /** "Make one like this" kise dikhe: sabko, ya sirf maalik ke chune khate (shuru me koi nahi). Email milakar nahi: signup par email ki pushti nahi hoti. */
    fun forAll(p: PlatformStore) = p.setting("like_who") == "all"
    fun chosen(p: PlatformStore): Set<String> = p.setting("like_users").orEmpty().split(',').filter { it.isNotEmpty() }.toSet()
    fun allowed(p: PlatformStore, userId: String?) = forAll(p) || userId != null && userId in chosen(p)
    fun allow(p: PlatformStore, userId: String, yes: Boolean) = p.setSetting("like_users", (if (yes) chosen(p) + userId else chosen(p) - userId).joinToString(","))
    fun key(kind: String, name: String) = kind + ":" + name.lowercase()
}

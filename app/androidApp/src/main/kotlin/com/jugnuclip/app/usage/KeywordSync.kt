package com.jugnuclip.app.usage

import kotlinx.serialization.json.*
import java.io.File

/**
 * Cloud ki latest `bg_keywords.json` ko `config/` me rakhta hai (asset wali file se pehle yahi padhi jaati hai).
 * ETag yaad rehta hai, to badla na ho to 304 par kuch nahi utarta. Android par signature jaanch nahi (API 33 se pehle
 * Ed25519 nahi); release me https anivarya hai, aur file sirf shabdon ke niyam hain, koi code nahi.
 */
class KeywordSync(private val dir: File) {
    val file get() = File(dir, "bg_keywords.json")
    private val etagFile get() = File(dir, "bg_keywords.etag")

    /** `fetch(etag)` -> (status, body, etag). true = naya aaya. */
    fun sync(fetch: (String?) -> Triple<Int, String?, String?>): Boolean {
        val (status, body, etag) = fetch(etagFile.takeIf { it.exists() && file.exists() }?.readText()?.trim())
        if (status == 304 || body == null) return false
        val ok = runCatching { Json.parseToJsonElement(body).jsonObject["rules"] is JsonArray }.getOrDefault(false)
        if (!ok) return false   // galat file se purani achhi file na bigde
        dir.mkdirs()
        val tmp = File(dir, "bg_keywords.json.part")
        tmp.writeText(body); tmp.renameTo(file)
        etag?.let { etagFile.writeText(it) }
        return true
    }

    /** Synced file ho to wahi, warna ऐप ke saath aayi (asset) wali. */
    fun read(asset: () -> String): String = runCatching { file.readText().takeIf { it.isNotBlank() } }.getOrNull() ?: asset()
}

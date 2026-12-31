package com.jugnuclip.app.storage

import com.jugnuclip.app.i18n.tr
import com.jugnuclip.app.engine.AdConfig
import kotlinx.serialization.json.*
import com.jugnuclip.app.engine.AppProject
import java.io.File

/** Login chaabi aur chhoti settings (config/ folder, private). */
class SettingsStore(paths: AppPaths) {
    private val f = JsonFile(File(paths.config, "settings.json"))
    var apiKey: String
        get() = f.read()["apiKey"]?.jsonPrimitive?.contentOrNull.orEmpty()
        set(v) = f.edit { if (v.isEmpty()) it.remove("apiKey") else it["apiKey"] = JsonPrimitive(v) }
    var shareKeywords: Boolean?
        get() = f.read()["shareKeywords"]?.jsonPrimitive?.booleanOrNull
        set(v) = f.edit { if (v == null) it.remove("shareKeywords") else it["shareKeywords"] = JsonPrimitive(v) }
    var shareUsage: Boolean
        get() = f.read()["shareUsage"]?.jsonPrimitive?.booleanOrNull ?: true
        set(v) = f.edit { it["shareUsage"] = JsonPrimitive(v) }
    /** Aakhri baar cloud se mila plan (offline me yahi chalta hai). Pehle "free". */
    var adsEnabled: Boolean
        get() = f.read()["adsEnabled"]?.jsonPrimitive?.contentOrNull != "false"
        set(v) = f.edit { it["adsEnabled"] = JsonPrimitive(v.toString()) }
    var adWaitSec: Int
        get() = f.read()["adWaitSec"]?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: AdConfig.DEFAULT_WAIT
        set(v) = f.edit { it["adWaitSec"] = JsonPrimitive(v.toString()) }
    /** Maalik ne "reel log" chalu rakha hai? (cloud se) */
    var lookLog: Boolean
        get() = f.read()["lookLog"]?.jsonPrimitive?.contentOrNull == "true"
        set(v) = f.edit { it["lookLog"] = JsonPrimitive(v.toString()) }
    /** "Make one like this" is khate ko dikhana hai? (cloud se; shuru me sirf maalik ke chune khate) */
    var likeThis: Boolean
        get() = f.read()["likeThis"]?.jsonPrimitive?.contentOrNull == "true"
        set(v) = f.edit { it["likeThis"] = JsonPrimitive(v.toString()) }
    /** Editor ke test is khate ko mile? (cloud se) */
    var tests: Boolean
        get() = f.read()["tests"]?.jsonPrimitive?.contentOrNull == "true"
        set(v) = f.edit { it["tests"] = JsonPrimitive(v.toString()) }
    var plan: String
        get() = f.read()["plan"]?.jsonPrimitive?.contentOrNull ?: "free"
        set(v) = f.edit { it["plan"] = JsonPrimitive(v) }
    var noticeSeen: Long
        get() = f.read()["noticeSeen"]?.jsonPrimitive?.longOrNull ?: 0L
        set(v) = f.edit { it["noticeSeen"] = JsonPrimitive(v) }
    var installId: String
        get() = f.read()["installId"]?.jsonPrimitive?.contentOrNull ?: java.util.UUID.randomUUID().toString().also { id -> f.edit { it["installId"] = JsonPrimitive(id) } }
        set(_) {}
}

/** Form ki yaad (paste kiya text wagaira), ऐप band hone ke baad bhi. */
class FormStore(paths: AppPaths) {
    private val f = JsonFile(File(paths.config, "forms.json"))
    fun load(): Map<String, String> = f.read().mapValues { it.value.jsonPrimitive.contentOrNull.orEmpty() }
    fun save(v: Map<String, String>) = f.write(JsonObject(v.mapValues { JsonPrimitive(it.value) }))
}

/** User ke projects. Har project ka folder ऐप ke private `projects/` ke andar hi hota hai. */
class ProjectStore(private val paths: AppPaths, private val now: () -> Long = System::currentTimeMillis) {
    private val f = JsonFile(File(paths.config, "projects.json"))

    private fun all(): List<AppProject> = f.read()["items"]?.jsonArray.orEmpty().map {
        val o = it.jsonObject
        fun s(k: String) = o[k]?.jsonPrimitive?.contentOrNull.orEmpty()
        AppProject(s("id"), s("name"), s("path"), s("raw"), o["createdAt"]?.jsonPrimitive?.longOrNull ?: 0, o["updatedAt"]?.jsonPrimitive?.longOrNull ?: 0)
    }

    private fun save(l: List<AppProject>) = f.write(buildJsonObject {
        put("items", JsonArray(l.map { p -> buildJsonObject {
            put("id", p.id); put("name", p.name); put("path", p.path); put("raw", p.raw); put("createdAt", p.createdAt); put("updatedAt", p.updatedAt)
        } }))
    })

    @Synchronized fun list(): List<AppProject> = all().sortedByDescending { it.createdAt }

    /** `create` ne kyon mana kiya: wahi code jo server deta hai. "nameTaken" par home ka button agla naam ("Video 2") aazmata hai. */
    @Synchronized fun nameProblem(name: String) = name.trim().take(80).let { n -> if (n.isEmpty()) "nameEmpty" else if (all().any { it.name.equals(n, true) }) "nameTaken" else "badRequest" }

    /** `name` bhar saaf; folder ka naam hamesha apna banta hai (user ka diya path Android par nahi chalta). */
    @Synchronized fun create(name: String): AppProject {
        val n = name.trim().take(80)
        require(n.isNotEmpty()) { tr("Enter a project name", "प्रोजेक्ट का नाम लिखो", "Project का नाम लिखो") }
        require(all().none { it.name.equals(n, true) }) { tr("A project with this name already exists", "इस नाम का प्रोजेक्ट पहले से है", "इस नाम का project पहले से है") }
        val id = java.util.UUID.randomUUID().toString().take(8)
        val dir = File(paths.projects, id).apply { mkdirs() }
        val t = now()
        return AppProject(id, n, dir.path, "", t, t).also { save(all() + it) }
    }

    @Synchronized fun setRaw(id: String, raw: String): AppProject {
        val l = all(); val p = l.firstOrNull { it.id == id } ?: throw NoSuchElementException(tr("Project not found", "प्रोजेक्ट नहीं मिला", "Project नहीं मिला"))
        val u = p.copy(raw = raw, updatedAt = now()); save(l.map { if (it.id == id) u else it }); return u
    }

    @Synchronized fun delete(id: String) {
        val p = all().firstOrNull { it.id == id } ?: return
        File(p.path).takeIf { paths.safe(it.path) != null }?.deleteRecursively()    // project ka apna folder (sab private hai)
        save(all().filter { it.id != id })
    }
}

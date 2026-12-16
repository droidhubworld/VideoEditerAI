package org.droidhubworld.videomaker.config

import org.droidhubworld.videomaker.config.*
import org.droidhubworld.videomaker.jobs.*
import org.droidhubworld.videomaker.cloudclient.*
import org.droidhubworld.videomaker.setup.*

import kotlinx.serialization.json.*
import java.io.File
import java.util.UUID

/** App ki apni settings: <appHome>/config.json (private folder me). API key kabhi UI ko wapas nahi bheji jaati. */
object AppSettings {
    private val file get() = File(Config.appHome, "config.json")
    private val lock = Any()

    private fun read(): JsonObject = runCatching { Json.parseToJsonElement(file.readText()).jsonObject }.getOrDefault(JsonObject(emptyMap()))

    private fun update(f: (MutableMap<String, JsonElement>) -> Unit) = synchronized(lock) {
        val m = read().toMutableMap(); f(m)
        file.parentFile.mkdirs(); file.writeText(JsonObject(m).toString())
        // API kunji isme hai: sirf is user ko padhne ka haq
        runCatching { java.nio.file.Files.setPosixFilePermissions(file.toPath(), java.nio.file.attribute.PosixFilePermissions.fromString("rw-------")) }
    }

    /** Build (DMG) ke waqt bandha hua cloud ka pata. Khali = nahi bandha (dev), tab user/Settings se. Tests ke liye `bakedOverride`. */
    @Volatile var bakedOverride: String? = null
    private val bakedFromBuild: String by lazy { AppSettings::class.java.getResourceAsStream("/cloud_url.txt")?.bufferedReader()?.use { it.readText() }?.trim().orEmpty() }
    val bakedCloudUrl: String get() = (bakedOverride ?: bakedFromBuild).trim().trimEnd('/')
    /** Bandha ho to user use badal nahi sakta aur UI me bharne ka khana nahi dikhta. */
    val cloudUrlFixed: Boolean get() = bakedCloudUrl.isNotEmpty()

    /** Kram: env (dev) > build me bandha > user ka save kiya hua. */
    val cloudUrl: String get() = LocalEnv.get("VIDEOMAKER_CLOUD_URL")?.takeIf { it.isNotBlank() }
        ?: bakedCloudUrl.ifEmpty { read()["cloudUrl"]?.jsonPrimitive?.contentOrNull.orEmpty() }
    /** Kunji config.json me nahi, Keychain (ya 600 wali file) me. Purani config.json me padi kunji pehli baar me wahan chali jaati hai. */
    val apiKey: String get() = LocalEnv.get("VIDEOMAKER_API_KEY") ?: run {
        migrateLegacyKey()
        Secrets.store.get("apiKey").orEmpty()
    }

    private fun migrateLegacyKey() {
        val legacy = read()["apiKey"]?.jsonPrimitive?.contentOrNull ?: return
        runCatching { if (legacy.isNotBlank()) Secrets.store.set("apiKey", legacy) }.onSuccess { update { it.remove("apiKey") } }
    }

    /** User ka chuna hua folder (jaise external drive) jiske andar Tools ka private folder banega. null = default (ऐप ka apna folder). */
    val toolsParent: File? get() = read()["toolsParent"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }?.let(::File)

    /** User ka chuna hua kaam ka folder (Rew/Output/Export), jaise external drive par. null = ~/Movies/VideoMaker. */
    val workspace: File? get() = read()["workspace"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }?.let(::File)

    fun checkWorkspace(raw: String): File {
        val p = File(raw.trim())
        require(raw.isNotBlank() && p.isAbsolute) { "poora folder chuno (jaise /Volumes/Drive/Folder)" }
        require(!p.exists() || p.isDirectory) { "ye folder nahi hai" }
        require(runCatching { p.mkdirs(); p.isDirectory && p.canWrite() }.getOrDefault(false)) { "is folder me likhne ki ijazat nahi / drive juda nahi" }
        val c = p.canonicalFile
        require(!Config.isPrivate(c) && !(Config.tools.canonicalPath.startsWith(c.path + File.separator))) { "ye folder Tools/ऐप ke private folder ke andar ya upar hai" }
        return c
    }

    /** Wo folders jo user ne khud chune (Output/Raw jaise, workspace ke bahar): inhe ऐप padh/likh sakta hai. */
    val extraRoots: List<File> get() = (read()["extraRoots"] as? JsonArray).orEmpty().mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.let(::File) }

    /** User ke chune folder ko ijazat do. Poori disk/system folders nahi; private folders nahi. Galti par IllegalArgumentException. */
    fun allowFolder(raw: String): File {
        val p = File(raw.trim())
        require(raw.isNotBlank() && p.isAbsolute && p.isDirectory) { "folder nahi mila" }
        val c = p.canonicalFile
        val home = File(System.getProperty("user.home")).canonicalFile
        val blocked = listOf("/", "/Volumes", "/Users", "/System", "/Library", "/Applications", "/private", "/usr", "/bin", "/etc", "/var", "/opt", home.path)
        require(c.path !in blocked && c.toPath().nameCount >= 2) { "itna bada folder nahi; uske andar ka koi folder chuno" }
        require(!Config.isPrivate(c) && !Config.tools.canonicalPath.startsWith(c.path + File.separator) && !Config.appHome.canonicalPath.startsWith(c.path + File.separator)) { "ye ऐप ka private folder hai (ya uske upar)" }
        synchronized(lock) {
            if (extraRoots.none { it.canonicalPath == c.path }) update { m -> m["extraRoots"] = JsonArray((extraRoots.map { JsonPrimitive(it.path) } + JsonPrimitive(c.path)).takeLast(50)) }
        }
        return c
    }

    /** Naya folder rakhne ke niyam. Galti par IllegalArgumentException (message user ko dikhta hai). */
    fun checkToolsParent(raw: String): File {
        val p = File(raw.trim())
        require(raw.isNotBlank() && p.isAbsolute) { "poora folder chuno (jaise /Volumes/Drive/Folder)" }
        require(!p.exists() || p.isDirectory) { "ye folder nahi hai" }
        require(runCatching { p.mkdirs(); p.isDirectory && p.canWrite() }.getOrDefault(false)) { "is folder me likhne ki ijazat nahi / drive juda nahi" }
        val c = p.canonicalFile
        // Tools private rehte hain: kaam ke folder (jo UI me dikhta hai) ke andar ya usse upar nahi ho sakte
        val root = Config.root.canonicalFile
        require(!(c.path == root.path || c.path.startsWith(root.path + File.separator) || root.path.startsWith(c.path + File.separator))) { "Tools ko kaam ke folder (Movies/VideoMaker) ke andar ya upar mat rakho" }
        require(File(c, Config.TOOLS_DIR_NAME).let { !it.exists() || it.isDirectory }) { "is folder me ${Config.TOOLS_DIR_NAME} naam ki file hai" }
        return c
    }

    /** null = abhi poocha nahi gaya. true/false = user ka faisla. */
    val shareKeywords: Boolean? get() = read()["shareKeywords"]?.jsonPrimitive?.booleanOrNull

    /** Upyog ki ginti cloud ko bhejna (sirf script ke naam aur kitni baar; kabhi video, text ya path nahi). Default chalu, Settings me band kar sakte ho. */
    val shareUsage: Boolean get() = read()["shareUsage"]?.jsonPrimitive?.booleanOrNull ?: true


    /** Gumnaam random id (naam, email, ya mashin se koi sambandh nahi). */
    val installId: String
        get() = synchronized(lock) {
            read()["installId"]?.jsonPrimitive?.contentOrNull ?: UUID.randomUUID().toString().also { id -> update { it["installId"] = JsonPrimitive(id) } }
        }

    fun apply(body: JsonObject) = update { m ->
        if (!cloudUrlFixed) body["cloudUrl"]?.jsonPrimitive?.contentOrNull?.let {
            val u = it.trim().trimEnd('/')
            if (u.isNotEmpty()) CloudClient.requireSecure(u) // http://galat-site jaise pate ko yahin rok do
            m["cloudUrl"] = JsonPrimitive(u)
        }
        body["workspace"]?.let { v ->
            val raw = (v as? JsonPrimitive)?.contentOrNull.orEmpty()
            if (raw.isBlank()) m.remove("workspace") else m["workspace"] = JsonPrimitive(checkWorkspace(raw).path)
        }
        body["toolsParent"]?.let { v ->
            val raw = (v as? JsonPrimitive)?.contentOrNull.orEmpty()
            // Tools pehle se lage hon to unhe chhod kar naya folder nahi: purane wahin ashrit rah jate
            require(!Setup.installed()) { "Tools pehle se lage hain; folder badalna ab nahi ho sakta" }
            if (raw.isBlank()) m.remove("toolsParent") else m["toolsParent"] = JsonPrimitive(checkToolsParent(raw).path)
        }
        body["apiKey"]?.jsonPrimitive?.contentOrNull?.let { Secrets.store.set("apiKey", it.trim()); m.remove("apiKey") }
        body["shareUsage"]?.jsonPrimitive?.booleanOrNull?.let { m["shareUsage"] = JsonPrimitive(it) }
        body["shareKeywords"]?.let { if (it is JsonNull) m.remove("shareKeywords") else m["shareKeywords"] = it }
    }

    fun toJson() = buildJsonObject {
        put("cloudUrl", cloudUrl); put("apiKeySet", apiKey.isNotBlank()); put("shareKeywords", shareKeywords); put("shareUsage", shareUsage); put("cloudUrlFixed", cloudUrlFixed)
        // Tools kahan lagenge: sirf user ka chuna hua folder (Tools ka andar ka path nahi) aur us drive par kitni jagah khaali hai
        put("workspace", Config.root.path); put("workspaceCustom", workspace != null); put("workspaceFreeGb", (generateSequence(Config.root) { f -> f.parentFile }.firstOrNull { f -> f.exists() } ?: File("/")).usableSpace / 1_000_000_000.0)
        put("toolsParent", toolsParent?.path); put("toolsFreeGb", (toolsParent ?: Config.appHome.let { generateSequence(it) { f -> f.parentFile }.firstOrNull { f -> f.exists() } ?: File("/") }).usableSpace / 1_000_000_000.0)
    }
}

package org.droidhubworld.videomaker.config

import java.io.File
import java.util.concurrent.TimeUnit

/** Gupt cheezein (API kunji). macOS par Keychain, warna 600 anumati wali file. */
interface SecretStore {
    fun get(name: String): String?
    fun set(name: String, value: String?)
}

object Secrets {
    /** Tests me VIDEOMAKER_SECRET_STORE=file, taaki asli Keychain na chhuaa jaye. */
    val store: SecretStore by lazy {
        val mac = System.getProperty("os.name").lowercase().contains("mac")
        if (mac && LocalEnv.get("VIDEOMAKER_SECRET_STORE") != "file") MacKeychain("VideoMaker") else FileSecrets(File(Config.appHome, ".secrets"))
    }
}

/** Sirf asli characters: shell ya `security` ki command me kuch ghusaya na ja sake. */
private val SAFE = Regex("[A-Za-z0-9_.\\-]{1,512}")

class MacKeychain(private val service: String) : SecretStore {
    private fun run(vararg cmd: String, stdin: String? = null): Pair<Int, String> {
        val p = ProcessBuilder(*cmd).redirectErrorStream(true).start()
        if (stdin != null) p.outputStream.use { it.write(stdin.toByteArray()) } else p.outputStream.close()
        val out = p.inputStream.readBytes().toString(Charsets.UTF_8)
        if (!p.waitFor(15, TimeUnit.SECONDS)) { p.destroyForcibly(); return -1 to "" }
        return p.exitValue() to out.trim()
    }

    override fun get(name: String): String? {
        require(SAFE.matches(name)); val (c, o) = run("security", "find-generic-password", "-s", service, "-a", name, "-w")
        return o.takeIf { c == 0 && it.isNotEmpty() }
    }

    /** Kunji command-line ke argument me nahi jaati (ps me na dikhe): `security -i` ko stdin se di jaati hai. */
    override fun set(name: String, value: String?) {
        require(SAFE.matches(name))
        if (value.isNullOrEmpty()) { run("security", "delete-generic-password", "-s", service, "-a", name); return }
        require(SAFE.matches(value)) { "kunji me asurakshit akshar hain" }
        val (c, o) = run("security", "-i", stdin = "add-generic-password -U -s $service -a $name -w $value\n")
        check(c == 0) { "Keychain me nahi rakh paye: $o" }
    }
}

class FileSecrets(private val file: File) : SecretStore {
    private fun all(): MutableMap<String, String> = runCatching {
        file.readLines().mapNotNull { l -> l.split("=", limit = 2).takeIf { it.size == 2 }?.let { it[0] to it[1] } }.toMap().toMutableMap()
    }.getOrDefault(mutableMapOf())

    @Synchronized override fun get(name: String) = all()[name]?.takeIf { it.isNotEmpty() }

    @Synchronized override fun set(name: String, value: String?) {
        val m = all(); if (value.isNullOrEmpty()) m.remove(name) else m[name] = value
        file.parentFile.mkdirs(); file.writeText(m.entries.joinToString("\n") { "${it.key}=${it.value}" })
        runCatching { java.nio.file.Files.setPosixFilePermissions(file.toPath(), java.nio.file.attribute.PosixFilePermissions.fromString("rw-------")) }
    }
}

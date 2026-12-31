package com.jugnuclip.app.engine

import kotlinx.serialization.json.put
import com.jugnuclip.app.video.RemakeChain
import kotlinx.coroutines.isActive
import com.jugnuclip.app.i18n.tr
import com.jugnuclip.app.engine.AdConfig
import android.app.ActivityManager
import android.content.Context
import android.media.MediaMetadataRetriever
import android.os.StatFs
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.*
import com.jugnuclip.app.cloud.CloudApi
import com.jugnuclip.app.cloud.CloudException
import com.jugnuclip.app.config.AppConfig
import com.jugnuclip.app.device.DeviceDoctor
import com.jugnuclip.app.device.DeviceFacts
import com.jugnuclip.app.jobs.JobHost
import com.jugnuclip.app.jobs.ToolRegistry
import com.jugnuclip.app.model.*
import com.jugnuclip.app.storage.*
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * Android ka `Engine`: koi server nahi, sab kuch ऐप ke andar. Data sirf private `filesDir` me.
 * Cloud se sirf login, notifications aur (aage) models ka download.
 * Bhaari tools `ToolRegistry` se aayenge (abhi khaali: har tool "jald aayega" batata hai).
 */
class LocalEngine(
    private val context: Context,
    private val cloudUrl: String = AppConfig.cloudUrl,
    registry: ToolRegistry = ToolRegistry(),
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) : Engine {
    private val paths = AppPaths(context.filesDir)
    private val settings = SettingsStore(paths)
    private val looks = com.jugnuclip.app.usage.LookOutbox(paths.config)
    private val forms = FormStore(paths)
    private val projectStore = ProjectStore(paths)
    private val jobs = JobHost(scope, registry, paths.work, com.jugnuclip.app.logging.CrashReporter::jobFailed)
    init { runCatching { ProjectScope.pruneStaleInputs(paths) } }
    private val cloud get() = CloudApi(cloudUrl)

    /** Phone ka H.264 encoder jitna bada video bana sake (chhoti taraf): 1080 ya 2160; 8K phone par nahi. */
    override fun maxExportHeight(): Int = runCatching {
        val caps = android.media.MediaCodecList(android.media.MediaCodecList.REGULAR_CODECS).codecInfos
            .filter { it.isEncoder && "video/avc" in it.supportedTypes }.mapNotNull { it.getCapabilitiesForType("video/avc").videoCapabilities }
        if (caps.any { it.isSizeSupported(2160, 3840) || it.isSizeSupported(3840, 2160) }) 2160 else 1080
    }.getOrDefault(1080)

    private fun facts(): DeviceFacts {
        val mi = ActivityManager.MemoryInfo().also { (context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(it) }
        val free = runCatching { StatFs(paths.home.path).availableBytes }.getOrDefault(0L)
        return DeviceFacts(mi.totalMem, free, android.os.Build.SUPPORTED_ABIS.toList(), android.os.Build.VERSION.SDK_INT)
    }

    private val whisperSpec = com.jugnuclip.app.whisper.WhisperModels.small(cloudUrl)
    private fun modelsReady() = com.jugnuclip.app.whisper.WhisperModels.isReady(paths, whisperSpec)   // CLIP baad me

    private val cleaner get() = com.jugnuclip.app.storage.StorageCleaner(paths.home, context.cacheDir)

    override suspend fun storageUse() = kotlinx.coroutines.withContext(Dispatchers.IO) {
        cleaner.let { c -> com.jugnuclip.app.engine.StorageUse(c.temp().sumOf { it.length() }, c.unused().sumOf { it.length() }) }
    }

    override suspend fun cleanStorage(): Long? = if (jobs.busy) null else kotlinx.coroutines.withContext(Dispatchers.IO) { cleaner.clean() }

    // ---- jobs ----
    override suspend fun doctor(): List<CheckResult> = DeviceDoctor.checks(facts(), modelsReady())
    /** Kaam kisi project ka ho to uski inputs aur temp us project ke folder me; kisi aur project ko nahi chhuta. */
    override suspend fun startJob(script: String, args: List<String>): JobInfo = withContext(Dispatchers.IO) {
        val project = ProjectScope.projectOf(paths, args)
        if (project == null) jobs.start(script, args)
        else jobs.start(script, ProjectScope.adopt(paths, project, args)) { id -> ProjectScope.workDir(project, id) }
    }
    override fun events(jobId: String): Flow<EngineEvent> = jobs.events(jobId)
    override suspend fun job(jobId: String): JobInfo = jobs.job(jobId)
    override suspend fun stop(jobId: String) = jobs.stop(jobId)

    // ---- files (sirf ऐप ka private data) ----
    override suspend fun saveText(content: String, projectPath: String?): String = withContext(Dispatchers.IO) {
        val proj = projectPath?.let { paths.safe(it) }
        // Project ho to uske `input/text.txt` me (ek hi file, har baar badalti hai); warna ऐप ke inputs me
        val f = if (proj != null) File(proj, "input").apply { mkdirs() }.let { File(it, "text.txt") } else File(paths.inputs, "text-${System.currentTimeMillis()}.txt")
        f.also { it.writeText(content) }.path
    }
    override suspend fun inputFolder(name: String, clear: Boolean): String? = withContext(Dispatchers.IO) {
        require(name.matches(Regex("[a-z0-9-]+"))) { "galat naam" }
        File(paths.inputs, name).also { if (clear) it.deleteRecursively(); it.mkdirs() }.path
    }
    override suspend fun openFolder(path: String) { /* Android par folder nahi khulta; final video gallery me jaati hai */ }
    override suspend fun allowFolder(path: String) { /* zaroorat nahi: sab ऐप ke andar hai */ }
    override suspend fun loadForms(): Map<String, String> = withContext(Dispatchers.IO) { forms.load() }
    override suspend fun saveForms(values: Map<String, String>) = withContext(Dispatchers.IO) { forms.save(values) }

    override suspend fun projects(): List<Project> = withContext(Dispatchers.IO) {
        paths.projects.listFiles { f -> f.isDirectory }.orEmpty().map { d ->
            Project(d.name, d.path, File(d, "final.mp4").isFile, d.lastModified())
        }.sortedByDescending { it.modified }
    }
    override suspend fun myProjects(): List<AppProject> = withContext(Dispatchers.IO) { projectStore.list() }
    override suspend fun createProject(name: String, path: String): AppProject = withContext(Dispatchers.IO) {
        try { projectStore.create(name) } catch (e: IllegalArgumentException) { throw EngineException(e.message ?: "galat", projectStore.nameProblem(name)) }
    }
    override suspend fun setProjectRaw(id: String, raw: String): AppProject = withContext(Dispatchers.IO) { projectStore.setRaw(id, raw) }
    override suspend fun deleteProject(id: String, cleanup: Boolean) = withContext(Dispatchers.IO) {
        // folder poora hatta hai; uske bahar (cache) me bani preview files bhi
        projectStore.list().firstOrNull { it.id == id }?.let { p ->
            org.droidhubworld.timeline.preview.forgetPreviewCache(context, File(p.path).walkTopDown().filter { it.isFile }.map { it.path }.toList())
        }
        projectStore.delete(id)
    }
    override suspend fun projectCleanup(id: String): CleanupInfo = withContext(Dispatchers.IO) {
        val p = projectStore.list().firstOrNull { it.id == id }
        val files = p?.let { File(it.path).walkTopDown().filter { f -> f.isFile } }?.toList().orEmpty()
        CleanupInfo(files.size, files.sumOf { it.length() }, emptyList())
    }

    override suspend fun listFiles(path: String?): FileListing = withContext(Dispatchers.IO) {
        val dir = if (path.isNullOrBlank()) paths.projects else paths.safe(path) ?: throw EngineException(tr("This folder is outside the app", "यह फ़ोल्डर ऐप के बाहर है", "यह folder app के बाहर है"), "outside")
        val items = dir.listFiles().orEmpty().sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() })).map {
            FileEntry(it.name, it.path, kindOf(it), if (it.isFile) it.length() else 0L)
        }
        FileListing(dir.path, dir.parentFile?.takeIf { paths.safe(it.path) != null }?.path, items)
    }
    override suspend fun readText(path: String): String = withContext(Dispatchers.IO) {
        (paths.safe(path) ?: throw EngineException(tr("File not found", "फ़ाइल नहीं मिली", "File नहीं मिली"), "outside")).readText()
    }
    override suspend fun writeText(path: String, content: String) = withContext(Dispatchers.IO) {
        val f = paths.safe(path) ?: throw EngineException(tr("File not found", "फ़ाइल नहीं मिली", "File नहीं मिली"), "outside")
        if (f.name != "reel.json") throw EngineException(tr("Only reel.json can be changed", "सिर्फ़ reel.json बदल सकते हैं", "सिर्फ़ reel.json change कर सकते हैं"), "forbidden")
        val project = com.jugnuclip.app.storage.ProjectScope.projectOf(paths, listOf(f.path))
        f.parentFile?.mkdirs()   // andar ki chhoti project (`Compound.FOLDER`) pehli baar
        f.writeText(if (project != null) com.jugnuclip.app.storage.ProjectScope.adoptText(paths, project, content) else content)
    }
    override suspend fun thumbnail(path: String, seconds: Double) = frame(path, seconds, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
    override suspend fun frameAt(path: String, seconds: Double) = frame(path, seconds, MediaMetadataRetriever.OPTION_CLOSEST)
    override suspend fun still(dest: String, path: String, seconds: Double): String? = withContext(Dispatchers.IO) {
        val folder = paths.safe(dest) ?: return@withContext null
        val out = File(folder.apply { mkdirs() }, "${File(path).nameWithoutExtension}_still_${System.currentTimeMillis()}.jpg")
        // aakhri pal par frame na mile to zara pehle wala
        runCatching { frame(path, seconds, MediaMetadataRetriever.OPTION_CLOSEST, 95) }.recoverCatching { frame(path, maxOf(0.0, seconds - 0.1), MediaMetadataRetriever.OPTION_CLOSEST, 95) }
            .getOrNull()?.let { out.writeBytes(it); out.path }
    }

    private val templateStore = com.jugnuclip.app.storage.TemplateStore(paths)
    override val canTemplate get() = true
    override suspend fun templates() = withContext(Dispatchers.IO) { templateStore.list() }
    override suspend fun saveTemplate(project: String, name: String, reel: String, seconds: Double, slots: List<org.droidhubworld.timeline.model.Molds.Slot>): Boolean = withContext(Dispatchers.IO) {
        val dir = paths.safe(project)?.takeIf { it.isDirectory } ?: return@withContext false
        templateStore.save(dir, name, ProjectScope.adoptText(paths, dir, reel), seconds, slots) { s ->
            val bytes = frame(s.source, 0.0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC); val whole = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            val k = 480f / maxOf(whole.width, whole.height); val small = if (k >= 1) whole else android.graphics.Bitmap.createScaledBitmap(whole, (whole.width * k).toInt().coerceAtLeast(1), (whole.height * k).toInt().coerceAtLeast(1), true)
            ByteArrayOutputStream().also { small.compress(android.graphics.Bitmap.CompressFormat.JPEG, 80, it) }.toByteArray()
        }
    }
    override suspend fun useTemplate(id: String, project: String): String? = withContext(Dispatchers.IO) { paths.safe(project)?.let { templateStore.use(id, it) } }
    override suspend fun deleteTemplate(id: String) = withContext(Dispatchers.IO) { templateStore.delete(id) }

    override val canSaveFrame get() = true
    /** Video ka frame asli naap me; tasveer (jpg / png) jaisi hai waisi hi, baaki kism ki tasveer JPEG bankar. */
    override suspend fun saveFrame(path: String, seconds: Double): Boolean = withContext(Dispatchers.IO) {
        val f = paths.safe(path)?.takeIf { it.isFile } ?: return@withContext false
        val kind = f.extension.lowercase(); val name = "${f.nameWithoutExtension}_frame_${System.currentTimeMillis()}"
        if (kind in setOf("jpg", "jpeg", "png")) return@withContext GalleryExporter.save(context, f, "$name.$kind") != null
        val out = File(context.cacheDir, "$name.jpg")
        try {
            if (kind in setOf("webp", "heic", "heif", "bmp", "gif")) {
                val picture = com.jugnuclip.app.tools.makereel.loadPicture(f, 4096) ?: return@withContext false
                out.outputStream().use { picture.compress(android.graphics.Bitmap.CompressFormat.JPEG, 95, it) }
            } else {
                // aakhri pal par frame na mile to zara pehle wala
                val bytes = runCatching { frame(path, seconds, MediaMetadataRetriever.OPTION_CLOSEST, 95) }.recoverCatching { frame(path, maxOf(0.0, seconds - 0.1), MediaMetadataRetriever.OPTION_CLOSEST, 95) }
                out.writeBytes(bytes.getOrNull() ?: return@withContext false)
            }
            GalleryExporter.save(context, out) != null
        } catch (e: java.io.IOException) { false } finally { out.delete() }
    }

    private suspend fun frame(path: String, seconds: Double, option: Int, quality: Int = 80): ByteArray = withContext(Dispatchers.IO) {
        val f = paths.safe(path) ?: throw EngineException(tr("File not found", "फ़ाइल नहीं मिली", "File नहीं मिली"), "outside")
        // tasveer wali clip: retriever isse frame nahi nikaalta (preview aur thumbnail khali rahte)
        if (f.extension.lowercase() in setOf("jpg", "jpeg", "png", "webp", "heic", "heif", "bmp", "gif")) {
            val still = com.jugnuclip.app.tools.makereel.loadPicture(f, 1080) ?: throw EngineException(tr("Frame not found", "फ़्रेम नहीं मिला", "Frame नहीं मिला"))
            return@withContext ByteArrayOutputStream().also { still.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, it) }.toByteArray()
        }
        val r = MediaMetadataRetriever()
        try {
            r.setDataSource(f.path)
            val bmp = r.getFrameAtTime((seconds * 1_000_000).toLong(), option) ?: throw EngineException(tr("Frame not found", "फ़्रेम नहीं मिला", "Frame नहीं मिला"))
            ByteArrayOutputStream().also { bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, quality, it) }.toByteArray()
        } finally { r.release() }
    }
    override suspend fun imageBytes(path: String): ByteArray = withContext(Dispatchers.IO) {
        val f = paths.safe(path) ?: throw EngineException(tr("File not found", "फ़ाइल नहीं मिली", "File नहीं मिली"), "outside")
        val bmp = com.jugnuclip.app.tools.makereel.loadPicture(f, 1080) ?: throw EngineException(tr("Frame not found", "फ़्रेम नहीं मिला", "Frame नहीं मिला"))
        ByteArrayOutputStream().also { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
    }
    override fun fileUrl(path: String): String = "file://$path"
    override suspend fun mediaDuration(path: String): Double? = withContext(Dispatchers.IO) {
        paths.safe(path)?.let { com.jugnuclip.app.tools.autocut.AndroidAudioEnergy.durationSeconds(it) }?.takeIf { it > 0 }
    }

    // seedha motor: phone ki "touch vibration" setting band ho tab bhi mehsoos ho
    @Suppress("DEPRECATION")
    override val canMakeFiles: Boolean get() = true

    override fun buzz() {
        val motor = context.getSystemService(android.content.Context.VIBRATOR_SERVICE) as? android.os.Vibrator ?: return
        val use = android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_MEDIA).build()
        if (android.os.Build.VERSION.SDK_INT >= 26) motor.vibrate(android.os.VibrationEffect.createOneShot(20, android.os.VibrationEffect.DEFAULT_AMPLITUDE), use)
        else motor.vibrate(20, use)
    }

    /** App ke sound effects `assets/sounds` me hain; timeline aur export ko asli file chahiye, isliye ek baar khol kar rakhte hain. */
    override suspend fun sounds(): List<org.droidhubworld.timeline.host.LibrarySound> = withContext(Dispatchers.IO) {
        val folder = File(context.filesDir, "sounds").apply { mkdirs() }
        // app badli ho to dobara kholo: kisi awaaz ka naya roop purane naam se bhi pahunche
        val since = context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime
        context.assets.open("sounds/index.txt").use { it.bufferedReader().readLines() }.mapNotNull { row ->
            val (name, kind, seconds) = row.split('|').takeIf { it.size == 3 } ?: return@mapNotNull null
            val file = File(folder, name)
            if (file.length() == 0L || file.lastModified() < since) {
                // aadhi copy kabhi asli naam se na bache
                val part = File(folder, "$name.part")
                context.assets.open("sounds/$name").use { from -> part.outputStream().use { from.copyTo(it) } }
                if (!part.renameTo(file)) return@mapNotNull null
            }
            org.droidhubworld.timeline.host.LibrarySound(file.path, kind, seconds.toDoubleOrNull() ?: 0.0)
        }
    }

    private val listening = kotlinx.coroutines.sync.Mutex()   // lehar ke liye ek waqt me ek hi decoder: player ko jagah mile

    /** `from` se `seconds` tak: mono, 8000 Hz, s16le (timeline ki lehar aur level meter). */
    override suspend fun pcm(path: String, from: Double, seconds: Double): ByteArray? = listening.withLock { withContext(Dispatchers.Default) {
        val file = paths.safe(path) ?: return@withContext ByteArray(0)
        val out = java.io.ByteArrayOutputStream((seconds * 16_000).toInt().coerceAtMost(1_000_000))
        val rate = 8000; var passed = 0.0
        com.jugnuclip.app.tools.autocut.AudioDecoder.decode(file, from, from + seconds) { mono, n, source ->
            // har naye bindu par beech ke sabse tez pal: chhoti chot lehar se gayab na ho
            val step = source.toDouble() / rate
            while (passed < n) {
                val a = passed.toInt(); val b = minOf(n, maxOf(a + 1, (passed + step).toInt()))
                var top = 0f
                for (k in a until b) if (kotlin.math.abs(mono[k]) > kotlin.math.abs(top)) top = mono[k]
                val v = (top * 32767).toInt().coerceIn(-32768, 32767)
                out.write(v and 255); out.write(v shr 8 and 255)
                passed += step
            }
            passed -= n
        }
        out.toByteArray()
    } }

    override suspend fun beatLevels(path: String): List<Float> = withContext(Dispatchers.Default) {
        val file = paths.safe(path) ?: return@withContext emptyList()
        var meter: org.droidhubworld.timeline.model.Beats.Meter? = null
        com.jugnuclip.app.tools.autocut.AudioDecoder.decode(file) { mono, n, rate ->
            (meter ?: org.droidhubworld.timeline.model.Beats.Meter(rate).also { meter = it }).feed(mono, n)
        }
        meter?.levels.orEmpty()
    }

    override val canLook get() = settings.apiKey.isNotEmpty() && settings.likeThis
    override suspend fun lookReport(body: kotlinx.serialization.json.JsonObject) { withContext(Dispatchers.IO) {
        if (settings.apiKey.isEmpty() || !settings.shareUsage) return@withContext
        looks.add(kotlinx.serialization.json.JsonObject(body + mapOf("installId" to kotlinx.serialization.json.JsonPrimitive(settings.installId), "appVersion" to kotlinx.serialization.json.JsonPrimitive(appVersion)))); plan() } }
    override suspend fun readScreens(path: String, from: Double, seconds: Double, onReader: (Int) -> Unit, onProgress: (Int) -> Unit) =
        paths.safe(path)?.takeIf { it.isFile }?.let { com.jugnuclip.app.tools.blueprint.ScreenReader.read(context, it, from, seconds, 1.0, onReader, onProgress) }
    override suspend fun soundOf(video: String, from: Double, seconds: Double, folder: String, name: String): String? = withContext(Dispatchers.IO) {
        val v = paths.safe(video)?.takeIf { it.isFile } ?: return@withContext null; val d = paths.safe(folder) ?: return@withContext null
        com.jugnuclip.app.tools.blueprint.SoundCut.cut(v, from, seconds, d, name)?.path }
    override suspend fun dropReference(path: String) = withContext(Dispatchers.IO) { val f = paths.safe(path); if (f != null && f.isDirectory && f.name == "ref" && f.parentFile?.name == "input") f.deleteRecursively(); Unit }
    override suspend fun look(path: String, spans: List<Pair<Double, Double>>, step: Double, facesEvery: Double, onProgress: (Int) -> Unit): com.jugnuclip.app.engine.Look {
        val f = paths.safe(path) ?: throw EngineException(tr("File not found", "फ़ाइल नहीं मिली", "File नहीं मिली"), "outside")
        return if (spans.isEmpty()) com.jugnuclip.app.tools.blueprint.Looker.photo(f) else com.jugnuclip.app.tools.blueprint.Looker.video(f, spans, step, facesEvery, onProgress)
    }

    override suspend fun gifToVideo(dest: String, path: String): String? {
        val source = paths.safe(path) ?: return null
        val folder = paths.safe(dest) ?: return null
        val ffmpeg = java.io.File(context.applicationInfo.nativeLibraryDir, "libffmpeg.so").takeIf { it.canExecute() } ?: return null
        val out = java.io.File(folder, "${source.nameWithoutExtension}_gif.mp4")
        if (out.isFile && out.length() > 0 && out.lastModified() >= source.lastModified()) return out.path
        return out.path.takeIf { GifConverter.run(ffmpeg, source, out, java.io.File(context.cacheDir, "gif")) }
    }

    /** App ke chhote ffmpeg me kya-kya hai (filter aur encoder ke naam), ek hi baar poochha. */
    private val abilities by lazy {
        val ffmpeg = java.io.File(context.applicationInfo.nativeLibraryDir, "libffmpeg.so")
        listOf("-filters", "-encoders").flatMap { what -> runCatching {
            ProcessBuilder(ffmpeg.path, "-hide_banner", what).redirectErrorStream(true).start().inputStream.bufferedReader().readLines().mapNotNull { it.trim().split(Regex("\\s+")).getOrNull(1) }
        }.getOrDefault(emptyList()) }.toSet()
    }
    override fun canRemake(how: String) = how.startsWith("reverse") || how == "audio:wav" || RemakeChain.needs(how).let { it.isNotEmpty() && it in abilities }

    override suspend fun remake(dest: String, path: String, start: Double, seconds: Double, how: String, onProgress: (Int) -> Unit): String? {
        val source = paths.safe(path) ?: return null
        val folder = paths.safe(dest) ?: return null
        val ffmpeg = java.io.File(context.applicationInfo.nativeLibraryDir, "libffmpeg.so").takeIf { it.canExecute() } ?: return null
        fun file(tag: String, ext: String) = java.io.File(folder, "${source.nameWithoutExtension}_${tag}_${System.currentTimeMillis()}.$ext")
        if (how.startsWith("reverse")) { val out = file("rev", "mp4"); return out.path.takeIf { ClipReverser.run(ffmpeg, source, start, seconds, out, java.io.File(context.cacheDir, "reverse"), how == "reverse:straight", onProgress) } }
        if (how == "audio:wav") return file("audio", "wav").let { out -> out.path.takeIf { WavWriter.write(source, start, seconds, out, onProgress) } }
        if (!canRemake(how)) return null
        val cut = listOf("-ss", "$start", "-t", "$seconds", "-i", source.path)
        folder.mkdirs()
        RemakeChain.sound(how)?.let { (ext, codec) ->
            val out = file("audio", ext)
            return out.path.takeIf { ffmpegTo(ffmpeg, seconds, out, onProgress) { cut + listOf("-vn", "-map", "0:a:0") + codec + it.path } }
        }
        val filter = RemakeChain.filter(how, quick = true) ?: return null
        val out = file(how.replace(':', '-'), "mp4")
        return out.path.takeIf { PhoneEncoder.make(out) { h264 -> ffmpegTo(ffmpeg, seconds, out, onProgress) { cut + listOf("-map", "0:v:0", "-map", "0:a:0?", "-vf", "$filter,format=yuv420p") + h264 +
            listOf("-b:v", "14M", "-g", "30", "-bsf:v", ClipReverser.TAGS, "-c:a", "aac", "-b:a", "160k", "-movflags", "+faststart", "-f", "mp4", it.path) } }.also { ok -> if (!ok) out.delete() } }
    }

    override fun canSaveSound(type: String) = canRemake("audio:$type")
    override suspend fun saveSound(path: String, from: Double, seconds: Double, type: String, name: String, onProgress: (Int) -> Unit): Boolean = withContext(Dispatchers.IO) {
        val source = paths.safe(path)?.takeIf { it.isFile } ?: return@withContext false
        val dir = java.io.File(paths.inputs, "sound-out").also { it.deleteRecursively(); it.mkdirs() }
        try {
            // AAC pehle se ho to bina dobara dabaye wahi; warna banao
            val same = if (type == "aac") com.jugnuclip.app.tools.blueprint.SoundCut.cut(source, from, seconds, dir, "same")?.takeIf { it.extension == "m4a" } else null
            val made = same ?: remake(dir.path, path, from, seconds, "audio:$type", onProgress)?.let(::File)?.takeIf { it.length() > 0 } ?: return@withContext false
            val plain = com.jugnuclip.app.storage.ImportFile.safeName(name).trim('.', ' ').take(60).ifEmpty { "audio" }
            GalleryExporter.save(context, made, "$plain.${made.extension}") != null
        } catch (e: java.io.IOException) { false } finally { dir.deleteRecursively() }
    }

    override val canTest get() = settings.apiKey.isNotEmpty() && settings.tests
    /** Suchi aur nateeje phone me rehte hain; bina internet bhi chalta hai. */
    val testBook = com.jugnuclip.app.usage.TestBook(paths.config, { cloud.tests(settings.apiKey) }, { id, body -> cloud.testResult(settings.apiKey, id, body) })
    override suspend fun tests() = withContext(Dispatchers.IO) {
        // server dheema ho to phone wali suchi 4 second me; naya aata rahe to agli baar ke liye bach jata hai
        val old = testBook.saved(); val new = kotlinx.coroutines.CompletableDeferred<String?>(); Thread { new.complete(runCatching { testBook.fetch() }.getOrNull()) }.start()
        val text = (if (old == null) new.await() else kotlinx.coroutines.withTimeoutOrNull(4000) { new.await() }) ?: old; val mine = testBook.mine()
        runCatching { EditorTests.parse(text!!).map { t -> mine[t.id]?.let { t.copy(status = it) } ?: t } }.getOrNull()
    }
    override suspend fun testResult(id: String, status: String) = withContext(Dispatchers.IO) { runCatching { testBook.mark(id, status, "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}", System.currentTimeMillis()) }.getOrDefault(false) }
    override suspend fun say(text: String, hindi: Boolean) = Talker.say(context, text, hindi)
    override suspend fun speakers() = Speech.voices(context)
    override suspend fun speak(dest: String, text: String, speaker: String, rate: Double): String? = paths.safe(dest)?.let { Speech.speak(context, it, text, speaker, rate) }

    override suspend fun processAudio(dest: String, path: String, effects: String, onProgress: (Int) -> Unit): String? {
        val source = paths.safe(path) ?: return null
        val folder = paths.safe(dest) ?: return null
        val ffmpeg = java.io.File(context.applicationInfo.nativeLibraryDir, "libffmpeg.so").takeIf { it.canExecute() } ?: return null
        val out = AudioCleaner.target(source, folder, effects)
        val seconds = mediaDuration(path) ?: 0.0
        return out.path.takeIf { AudioCleaner.run(ffmpeg, source, effects, seconds, out, onProgress) }
    }

    override suspend fun cutoutDownload(): Boolean = withContext(Dispatchers.IO) {
        val spec = com.jugnuclip.app.cutout.cutoutModel(cloudUrl)
        File(paths.models, "cutout/${spec.name}").length() != spec.sizeBytes
    }

    override suspend fun cutout(path: String, from: Double, seconds: Double, onProgress: (Int) -> Unit): Boolean? {
        val source = paths.safe(path) ?: return false
        return withContext(Dispatchers.IO) {
            try {
                com.jugnuclip.app.cutout.CutoutMaker(paths, cloudUrl).make(source, from, seconds, { !isActive }, onProgress)
                true
            } catch (e: java.util.concurrent.CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.w("Cutout", "mask", e); false
            }
        }
    }

    override suspend fun followReady(path: String, from: Double, seconds: Double) {
        val source = paths.safe(path) ?: return
        withContext(Dispatchers.IO) {
            try { com.jugnuclip.app.cutout.ObjectMasks(paths).prepare(source, from, seconds) { !isActive } }
            catch (e: java.util.concurrent.CancellationException) { throw e }
            catch (e: Exception) { android.util.Log.w("Cutout", "taiyari", e) }
        }
    }

    override suspend fun follow(path: String, from: Double, seconds: Double, marks: List<org.droidhubworld.timeline.model.Marked>, onProgress: (Int) -> Unit): String? {
        val source = paths.safe(path) ?: return null
        return withContext(Dispatchers.Default) {
            try { com.jugnuclip.app.cutout.ObjectMasks(paths).make(source, from, seconds, marks, { !isActive }, onProgress) }
            catch (e: java.util.concurrent.CancellationException) { throw e }
            catch (e: Exception) { android.util.Log.w("Cutout", "follow", e); null }
        }
    }

    override suspend fun matte(path: String, seconds: Double): ByteArray? = withContext(Dispatchers.IO) {
        paths.safe(path)?.let { java.io.File(org.droidhubworld.timeline.model.Cutout.file(it.path, seconds)) }?.takeIf { it.isFile }?.readBytes()
    }

    // ---- setup / settings ----
    override suspend fun clipReady(): Boolean = withContext(Dispatchers.IO) { com.jugnuclip.app.tools.clip.ClipModels.isReady(paths, cloudUrl) }
    override suspend fun setupStatus(): SetupStatus = withContext(Dispatchers.IO) {
         SetupStatus(scripts = true, ready = modelsReady(), version = "android-0", cloudConfigured = cloudUrl.isNotBlank(), shareKeywords = settings.shareKeywords, ownTools = false)
    }
    override val appVersion: String get() = com.jugnuclip.app.BuildConfig.VERSION_NAME
    override suspend fun latest() = withContext(Dispatchers.IO) { cloud.latest(settings.apiKey.ifEmpty { null }) }
    override suspend fun report(text: String) = withContext(Dispatchers.IO) { cloud.postCrash(settings.apiKey, kotlinx.serialization.json.buildJsonObject {
        put("installId", settings.installId); put("platform", "Android"); put("appVersion", appVersion)
        put("kind", "report"); put("title", text.lineSequence().first().take(200)); put("body", text.take(20_000)) }) == 201 }
    override suspend fun cloudProjects(method: String, path: String, body: ByteArray?): ByteArray = withContext(Dispatchers.IO) {
        val key = settings.apiKey.ifEmpty { throw EngineException("login", "login") }
        try { cloud.projects(method, path, key, body) } catch (e: CloudException) { throw EngineException(e.message.orEmpty(), e.code) }
    }
    override suspend fun social(method: String, path: String): String = withContext(Dispatchers.IO) { cloud.social(method, path, settings.apiKey) }
    override suspend fun settings(): CloudSettings = CloudSettings(cloudUrl, settings.apiKey.isNotEmpty(), settings.shareKeywords, settings.shareUsage, cloudUrlFixed = true)
    override suspend fun saveSettings(cloudUrl: String?, apiKey: String?, shareKeywords: Boolean?, shareUsage: Boolean?, toolsParent: String?, workspace: String?) {
        // cloudUrl / toolsParent / workspace Android par badle nahi jaate (build me band / sab private)
        shareKeywords?.let { settings.shareKeywords = it }; shareUsage?.let { settings.shareUsage = it }
        apiKey?.let { if (it != settings.apiKey) { looks.clear(); testBook.clear(); settings.likeThis = false; settings.tests = false }; settings.apiKey = it }
    }
    override suspend fun loginForKey(email: String, password: String): String? = withContext(Dispatchers.IO) {
        try { settings.likeThis = false; settings.tests = false; testBook.clear(); settings.apiKey = cloud.login(email.trim(), password); null }
        catch (e: CloudException) { e.code ?: e.message }
        catch (e: java.io.IOException) { "Failed to connect: ${e.message}" }
    }
    override suspend fun plan(): String = withContext(Dispatchers.IO) {
        val key = settings.apiKey.ifEmpty { return@withContext "free" }
        runCatching { cloud.plan(key) }.onSuccess {
            settings.plan = it.plan; settings.adsEnabled = it.ads; settings.adWaitSec = (it.waitSec ?: AdConfig.DEFAULT_WAIT).coerceIn(0, 30); settings.lookLog = it.lookLog; settings.likeThis = it.likeThis; settings.tests = it.tests
            // maalik ne band kiya ya user ne sharing roki: ruka hua bhi mat bhejo
            if (it.lookLog && settings.shareUsage) looks.flush { b -> cloud.postLook(key, b) } else looks.clear()
        }.map { it.plan }.getOrElse { settings.plan }
    }
    override suspend fun adConfig(): AdConfig = withContext(Dispatchers.IO) { AdConfig(settings.adsEnabled, settings.adWaitSec) }
    override suspend fun notices(): List<Notice> = withContext(Dispatchers.IO) {
        val key = settings.apiKey.ifEmpty { return@withContext emptyList() }
        val items = runCatching { cloud.notices(key, settings.noticeSeen) }.getOrDefault(emptyList())
        items.maxOfOrNull { it.first }?.let { settings.noticeSeen = it }
        items.map { Notice(it.first, it.second, it.third) }
    }

    // ---- keywords: apne rules local; latest base list cloud se (usage/KeywordSync) ----
    private val kwFile = JsonFile(File(paths.config, "keywords.json"))
    override suspend fun keywords(): List<KeywordRule> = withContext(Dispatchers.IO) {
        kwFile.read()["rules"]?.let { r -> (r as JsonArray).map { e ->
            val o = e as JsonObject
            fun s(k: String) = (o[k] as? JsonPrimitive)?.content.orEmpty()
            KeywordRule((o["words"] as? JsonArray).orEmpty().map { (it as JsonPrimitive).content }, s("bg"), s("en"), s("speed").toDoubleOrNull() ?: 1.0, s("motion").ifEmpty { "in" })
        } }.orEmpty()
    }
    override suspend fun addKeyword(rule: KeywordRule): Boolean = withContext(Dispatchers.IO) {
        val all = keywords() + rule; saveKeywords(all)
        // sirf jab user ne ijazat di ho aur login ho: rule cloud ko sujhao
        val key = settings.apiKey
        settings.shareKeywords == true && key.isNotEmpty() && cloudUrl.isNotBlank() && cloud.suggest(key, buildJsonObject {
            put("installId", settings.installId)
            put("rule", buildJsonObject {
                put("words", JsonArray(rule.words.map { JsonPrimitive(it) })); put("bg", rule.bg); put("speed", rule.speed); put("motion", rule.motion); put("en", rule.en)
            })
        }) == 201
    }
    override suspend fun removeKeyword(index: Int) = withContext(Dispatchers.IO) { saveKeywords(keywords().filterIndexed { i, _ -> i != index }) }
    override suspend fun syncKeywords(): Boolean = withContext(Dispatchers.IO) {
        val key = settings.apiKey.ifEmpty { throw IllegalStateException(tr("Sign in first", "पहले login करो", "पहले login करो")) }
        com.jugnuclip.app.usage.BackgroundSync.sync(com.jugnuclip.app.usage.KeywordSync(paths.config), key, cloudUrl)
    }

    private fun saveKeywords(l: List<KeywordRule>) = kwFile.write(buildJsonObject {
        put("rules", JsonArray(l.map { r -> buildJsonObject {
            put("words", JsonArray(r.words.map { JsonPrimitive(it) }))
            put("bg", r.bg); put("en", r.en); put("speed", r.speed.toString()); put("motion", r.motion)
        } }))
    })

    private fun kindOf(f: File) = when {
        f.isDirectory -> "dir"
        f.extension.lowercase() in setOf("mp4", "mov", "m4v", "mkv", "webm", "3gp") -> "video"
        f.extension.lowercase() in setOf("jpg", "jpeg", "png", "webp") -> "image"
        f.extension.lowercase() in setOf("mp3", "wav", "m4a", "aac") -> "audio"
        f.extension.lowercase() == "json" -> "json"
        else -> "file"
    }
}

package com.jugnuclip.app

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withContext
import com.jugnuclip.app.ui.components.ImportLoader
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.jugnuclip.app.storage.AppPaths
import com.jugnuclip.app.storage.SettingsStore
import com.jugnuclip.app.config.AppConfig
import com.jugnuclip.app.whisper.*
import com.jugnuclip.app.jobs.ToolRegistry
import com.jugnuclip.app.tools.autocut.*
import com.jugnuclip.app.storage.ImportFile
import androidx.activity.enableEdgeToEdge
import kotlinx.serialization.json.put
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.jugnuclip.app.engine.LocalEngine

class MainActivity : ComponentActivity() {
    private var ads: com.jugnuclip.app.ads.AdMobAds? = null

    override fun onPause() { ads?.pause(); super.onPause() }
    override fun onResume() { super.onResume(); ads?.resume() }

    override fun onCreate(savedInstanceState: Bundle?) {
        // app hamesha gahra hai: status bar ke icon safed
        enableEdgeToEdge(
            statusBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)

        NotifierHost.init(this)
        var engineRef: LocalEngine? = null
        // DEBUG build: editor ka REC-log (upar ka REC button). Release me band.
        if ((applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
            val log = org.droidhubworld.timeline.debug.EditorLog
            log.available = true
            log.deviceInfo = "Device: ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}, Android ${android.os.Build.VERSION.RELEASE}, app ${runCatching { packageManager.getPackageInfo(packageName, 0).versionName }.getOrNull()}"
            log.memInfo = {
                val mi = android.app.ActivityManager.MemoryInfo()
                getSystemService(android.app.ActivityManager::class.java).getMemoryInfo(mi)
                val rt = Runtime.getRuntime(); val mb = { b: Long -> "${b / 1048576} MB" }
                val st = android.os.StatFs(filesDir.path)
                "RAM free ${mb(mi.availMem)} of ${mb(mi.totalMem)}${if (mi.lowMemory) " (LOW MEMORY)" else ""}, app heap ${mb(rt.totalMemory() - rt.freeMemory())} of ${mb(rt.maxMemory())}, native ${mb(android.os.Debug.getNativeHeapAllocatedSize())}, storage free ${mb(st.availableBytes)} of ${mb(st.totalBytes)}"
            }
            var recorder: android.media.MediaRecorder? = null
            var stamp = ""
            var audioFile: java.io.File? = null
            val dir = { java.io.File(getExternalFilesDir(null), "editor-logs").apply { mkdirs() } }
            // REC ke saath mic ki aawaz (kuchh bolo to wo bhi sunai de / script likh sake). Mic ki ijazat na ho to maange; is baar bina aawaz.
            log.audioStart = {
                stamp = java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.US).format(java.util.Date())
                audioFile = null
                if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO), 2)
                    showToast("Allow the microphone to record your voice with the log", true)
                } else runCatching {
                    val f = java.io.File(dir(), "editor-log-$stamp.m4a")
                    @Suppress("DEPRECATION") val r = if (android.os.Build.VERSION.SDK_INT >= 31) android.media.MediaRecorder(this) else android.media.MediaRecorder()
                    r.setAudioSource(android.media.MediaRecorder.AudioSource.MIC)
                    r.setOutputFormat(android.media.MediaRecorder.OutputFormat.MPEG_4)
                    r.setAudioEncoder(android.media.MediaRecorder.AudioEncoder.AAC)
                    r.setAudioSamplingRate(16000); r.setAudioEncodingBitRate(48000); r.setAudioChannels(1)
                    r.setOutputFile(f.absolutePath); r.prepare(); r.start()
                    recorder = r; audioFile = f
                }
            }
            log.audioStop = {
                runCatching { recorder?.stop() }; runCatching { recorder?.release() }; recorder = null
                audioFile?.takeIf { it.length() > 1000 }?.name
            }
            log.writer = { text, audio ->
                runCatching {
                    if (stamp.isEmpty()) stamp = java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.US).format(java.util.Date())
                    java.io.File(dir(), "editor-log-$stamp.txt").also { it.writeText("Saved: $stamp\nAudio: ${audio ?: "none"}\n" + text) }.absolutePath
                }.getOrNull().also { stamp = "" }
            }
        }
        // editor: notification patti chhupao (kinare se swipe par thodi der dikhe)
        com.jugnuclip.app.ui.components.SystemBars.hideStatus = { hide ->
            val c = androidx.core.view.WindowCompat.getInsetsController(window, window.decorView)
            c.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (hide) c.hide(androidx.core.view.WindowInsetsCompat.Type.statusBars()) else c.show(androidx.core.view.WindowInsetsCompat.Type.statusBars())
        }
        if (android.os.Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1)
        // Android par koi server nahi: ऐप ke andar ka engine, cloud ka pata build se (local.properties)
        val paths = AppPaths(filesDir)
        val whisper = WhisperModels.small(AppConfig.cloudUrl)
        val key = SettingsStore(paths)
        // debug: REC rokte hi log (+ aawaz) cloud par bhi bhejo, taaki admin web-app par dikhe
        org.droidhubworld.timeline.debug.EditorLog.let { log ->
            // log pehle phone me; bina internet wahin rukta hai aur net aate hi apne aap jata hai (pichhli baar ke ruke hue bhi)
            if (log.available) {
                val box = com.jugnuclip.app.usage.LogOutbox(java.io.File(getExternalFilesDir(null), "editor-logs"), { key.installId }, BuildConfig.VERSION_NAME) { com.jugnuclip.app.cloud.CloudApi(AppConfig.cloudUrl).postEditorLog(key.apiKey, it) }
                fun ready() = key.apiKey.isNotEmpty() && AppConfig.cloudUrl.isNotBlank()
                com.jugnuclip.app.usage.DebugSync.start(::ready, { box.waiting().isNotEmpty() || engineRef?.testBook?.waiting() == true }) { box.flush(); engineRef?.testBook?.flush() }
                log.onSaved = { path -> Thread {
                    if (ready()) box.flush(); val gone = !java.io.File(path).exists(); val left = box.waiting().size
                    runOnUiThread { showToast(if (gone) com.jugnuclip.app.i18n.tr("Log sent to the server", "Log server पर पहुँच गया", "Log server par pahunch gaya")
                        else com.jugnuclip.app.i18n.tr("Log saved on this phone ($left waiting). It will be sent when the server can be reached.", "Log phone में save है ($left रुके हैं)। Server मिलते ही अपने आप जाएगा।", "Log phone me save hai ($left ruke hain). Server milte hi apne aap jayega."), true) }
                }.start() }
            }
        }
        // debug: export aadi ki ghatnayen bhi REC log me (EditorLog sirf main thread par)
        val main = android.os.Handler(android.os.Looper.getMainLooper())
        com.jugnuclip.app.jobs.JobLog.sink = { text -> main.post {
            org.droidhubworld.timeline.debug.EditorLog.let { log ->
                if (log.available) log.event("JOB", text + (log.memInfo?.let { m -> "  [" + runCatching(m).getOrDefault("") + "]" }.orEmpty()))
            }
        } }
        // Android 9 aur neeche: Gallery me video likhne ki ijazat
        if (android.os.Build.VERSION.SDK_INT < 29 && checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE) != android.content.pm.PackageManager.PERMISSION_GRANTED)
            requestPermissions(arrayOf(android.Manifest.permission.WRITE_EXTERNAL_STORAGE), 3)
        com.jugnuclip.app.logging.CrashReporter.install(applicationContext, key, AppConfig.cloudUrl)
        com.jugnuclip.app.cutout.Ffmpeg.file = java.io.File(applicationInfo.nativeLibraryDir, "libffmpeg.so")
        val keywordSync = com.jugnuclip.app.usage.KeywordSync(paths.config)
        com.jugnuclip.app.usage.BackgroundSync.start(key, keywordSync, AppConfig.cloudUrl, com.jugnuclip.app.usage.DeviceId.of(applicationContext))
        val registry = ToolRegistry(mapOf(
            "autocut" to AutocutTool(paths, AndroidAudioEnergy(), AndroidAudioEnergy::durationSeconds, Media3Cutter(applicationContext),
                AndroidWhisperTranscriber(paths, whisper), exporter = { f -> com.jugnuclip.app.storage.GalleryExporter.save(applicationContext, f) != null }),
            "text2reel" to com.jugnuclip.app.tools.text2reel.Text2ReelTool(paths,
                baseKeywords = { keywordSync.read { assets.open("bg_keywords.json").bufferedReader(Charsets.UTF_8).use { it.readText() } } },
                userKeywords = { com.jugnuclip.app.tools.text2reel.UserKeywords.read(paths) },
                durationOf = AndroidAudioEnergy::durationSeconds,
                analyse = com.jugnuclip.app.tools.bestclips.VideoAnalyser()::analyse,
                clip = com.jugnuclip.app.tools.clip.ClipMatcher(paths, AppConfig.cloudUrl)),
            "bestclips" to com.jugnuclip.app.tools.bestclips.BestClipsTool(paths, com.jugnuclip.app.tools.bestclips.VideoAnalyser()::analyse,
                com.jugnuclip.app.tools.bestclips.Media3ClipMedia(applicationContext),
                exporter = { f -> com.jugnuclip.app.storage.GalleryExporter.save(applicationContext, f) != null }),
            "makereel" to com.jugnuclip.app.tools.makereel.MakeReelTool(paths, AndroidAudioEnergy::durationSeconds,
                com.jugnuclip.app.tools.makereel.Media3ReelRenderer(applicationContext),
                exporter = { f -> com.jugnuclip.app.storage.GalleryExporter.save(applicationContext, f) != null },
                ffmpeg = java.io.File(applicationInfo.nativeLibraryDir, "libffmpeg.so").takeIf { it.canExecute() }),
            "captions" to CaptionsTool(paths, whisper),
            "@download" to ModelDownloadTool(paths, whisper, AppConfig.cloudUrl) { key.apiKey },
            "setup_tools" to NoopTool(),
        ))
        val engine = LocalEngine(applicationContext, registry = registry)
        engineRef = engine
        // file chunna: system chooser -> ऐप ke private folder me copy -> path
        val chooser = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri == null) PickerHost.deliver(null)
            else CoroutineScope(Dispatchers.Main).launch {
                val copy = suspend { withContext(Dispatchers.IO) { ImportFile.copyIn(applicationContext, uri, paths) } }
                // video bada ho sakta hai: loader (free user ko vigyapan ke saath); text/audio turant
                val video = contentResolver.getType(uri)?.startsWith("video/") == true
                PickerHost.deliver(if (video) ImportLoader.run(copy) else copy())
            }
        }
        PickerHost.launcher = { mime -> chooser.launch(mime) }
        // Kai videos ek saath: project ke raw folder me copy
        var manyDest: java.io.File? = null
        var manyDone: kotlinx.coroutines.CompletableDeferred<Int>? = null
        val many = registerForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
            val d = manyDone; val dest = manyDest
            if (d == null || dest == null || uris.isEmpty()) d?.complete(0)
            else CoroutineScope(Dispatchers.Main).launch {
                d.complete(ImportLoader.run { withContext(Dispatchers.IO) { ImportFile.copyAll(applicationContext, uris, dest, paths) } })
            }
        }
        com.jugnuclip.app.ManyPicker.handler = { dest ->
            val d = kotlinx.coroutines.CompletableDeferred<Int>().also { manyDone?.complete(0); manyDone = it }
            manyDest = java.io.File(dest)
            kotlinx.coroutines.withContext(Dispatchers.Main) { many.launch("video/*") }
            d.await()
        }
        // Video editor: videos + photos ek saath, project ke andar copy
        var mediaDone: kotlinx.coroutines.CompletableDeferred<List<android.net.Uri>>? = null
        val media = registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris -> mediaDone?.complete(uris) }
        var micDone: CompletableDeferred<Boolean>? = null
        val micAsk = registerForActivityResult(ActivityResultContracts.RequestPermission()) { micDone?.complete(it) }
        com.jugnuclip.app.timeline.VoiceCapture.mic = com.jugnuclip.app.voice.PhoneMic(applicationContext) { permission ->
            val done = CompletableDeferred<Boolean>(); micDone = done
            micAsk.launch(permission)
            done.await()
        }
        var songDone: CompletableDeferred<Boolean>? = null
        val songAsk = registerForActivityResult(ActivityResultContracts.RequestPermission()) { songDone?.complete(it) }
        com.jugnuclip.app.timeline.MultiPick.songs = songs@{ ask ->
            val need = com.jugnuclip.app.storage.PhoneSongs.PERMISSION
            if (checkSelfPermission(need) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                if (!ask) return@songs null
                val done = CompletableDeferred<Boolean>().also { songDone?.complete(false); songDone = it }
                withContext(Dispatchers.Main) { songAsk.launch(need) }
                if (!done.await()) return@songs null
            }
            withContext(Dispatchers.IO) { com.jugnuclip.app.storage.PhoneSongs.list(applicationContext) }
        }
        // sirf sunna ho to copy nahi: player seedha phone wali file chalata hai
        com.jugnuclip.app.timeline.MultiPick.takeSong = { song, dest ->
            if (dest == null) song.id else withContext(Dispatchers.IO) { com.jugnuclip.app.storage.PhoneSongs.copy(applicationContext, song, java.io.File(dest)) }
        }
        com.jugnuclip.app.timeline.MultiPick.hearPart = { path, from, seconds, onEnd ->
            runCatching {
                val p = android.media.MediaPlayer(); val clock = android.os.Handler(mainLooper); var open = true; val end = ((from + seconds) * 1000).toInt()
                fun close() { if (open) { open = false; clock.removeCallbacksAndMessages(null); runCatching { p.release() } } }
                fun over() { if (open) { close(); onEnd() } }
                fun watch() { clock.postDelayed({ if (open) { if (runCatching { p.currentPosition }.getOrDefault(end) >= end) over() else watch() } }, 40) }
                p.setDataSource(path)
                p.setOnSeekCompleteListener { if (open && !it.isPlaying) { it.start(); watch() } }
                p.setOnPreparedListener { if (open) { val ms = (from * 1000).toLong(); if (android.os.Build.VERSION.SDK_INT >= 26) it.seekTo(ms, android.media.MediaPlayer.SEEK_CLOSEST) else it.seekTo(ms.toInt()) } }
                p.setOnCompletionListener { over() }
                p.setOnErrorListener { _, _, _ -> over(); true }
                p.prepareAsync();
                { close() }
            }.onFailure { android.util.Log.w("Hear", path, it) }.getOrNull()
        }
        com.jugnuclip.app.timeline.MultiPick.hear = { path, onEnd ->
            runCatching {
                val p = android.media.MediaPlayer()
                var open = true
                fun close() { if (open) { open = false; runCatching { p.release() } } }
                if (path.startsWith("content:")) p.setDataSource(this, android.net.Uri.parse(path)) else p.setDataSource(path)
                p.setOnPreparedListener { if (open) it.start() }
                p.setOnCompletionListener { close(); onEnd() }
                p.setOnErrorListener { _, _, _ -> close(); onEnd(); true }
                p.prepareAsync();
                { close() }
            }.onFailure { android.util.Log.w("Hear", path, it) }.getOrNull()
        }
        fun plain(path: String, rgb: Int, w: Int, h: Int): Boolean {   // ek rang ki tasveer; pehle se ho to wahi
            val f = paths.safe(path) ?: return false
            return f.length() > 0 || runCatching {
                f.parentFile?.mkdirs(); val b = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888); b.eraseColor(rgb or 0xFF000000.toInt())
                f.outputStream().use { b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }; b.recycle(); true
            }.getOrElse { f.delete(); false }
        }
        com.jugnuclip.app.timeline.MultiPick.blank = { path -> plain(path, 0, 108, 192) }
        com.jugnuclip.app.timeline.MultiPick.paint = ::plain
        com.jugnuclip.app.timeline.MultiPick.write = { path, bytes ->
            withContext(Dispatchers.IO) { runCatching { val f = paths.safe(path) ?: return@runCatching false; f.parentFile?.mkdirs(); f.writeBytes(bytes); true }.getOrDefault(false) }
        }
        suspend fun choose(kinds: Array<String>): List<android.net.Uri> {
            val d = kotlinx.coroutines.CompletableDeferred<List<android.net.Uri>>().also { mediaDone?.complete(emptyList()); mediaDone = it }
            withContext(Dispatchers.Main) { media.launch(kinds) }
            return d.await()
        }
        // Captions: subtitle file (phone .srt ka mime aksar nahi pehchanta, isliye sab dikhao). Baaki kism ke liye null = editor ka apna Picker.
        com.jugnuclip.app.timeline.MultiPick.files = files@{ types ->
            if (types != org.droidhubworld.timeline.model.Subtitles.TYPES) return@files null
            val uris = choose(arrayOf("*/*")).take(1)
            withContext(Dispatchers.IO) { ImportFile.copyFiles(applicationContext, uris, paths.inputs, paths) }
        }
        com.jugnuclip.app.timeline.MultiPick.handler = handler@{ dest, imagesOnly ->
            val uris = choose(if (imagesOnly) arrayOf("image/*") else arrayOf("video/*", "image/*"))
            val dir = java.io.File(dest ?: paths.inputs.path)
            if (uris.isEmpty()) return@handler emptyList()
            var copied = emptyList<String>()
            ImportLoader.run { withContext(Dispatchers.IO) { copied = ImportFile.copyFiles(applicationContext, uris, dir, paths) }; copied.size }
            copied
        }
        com.jugnuclip.app.share.AppShare.host = com.jugnuclip.app.share.AndroidShareHost(applicationContext, paths)
        ads = com.jugnuclip.app.ads.AdMobAds(this).also { com.jugnuclip.app.ui.components.Ads.provider = it }
        setContent {
            App(engine = engine)
        }
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}

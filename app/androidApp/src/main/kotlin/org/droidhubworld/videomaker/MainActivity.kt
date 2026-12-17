package org.droidhubworld.videomaker

import kotlinx.coroutines.withContext
import org.droidhubworld.videomaker.ui.components.ImportLoader
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.droidhubworld.videomaker.storage.AppPaths
import org.droidhubworld.videomaker.storage.SettingsStore
import org.droidhubworld.videomaker.config.AppConfig
import org.droidhubworld.videomaker.whisper.*
import org.droidhubworld.videomaker.jobs.ToolRegistry
import org.droidhubworld.videomaker.tools.autocut.*
import org.droidhubworld.videomaker.storage.ImportFile
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import org.droidhubworld.videomaker.engine.LocalEngine

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // halka (safed) theme: status bar ke icon kaale dikhen (warna safed patti par gayab)
        enableEdgeToEdge(
            statusBarStyle = androidx.activity.SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = androidx.activity.SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)

        NotifierHost.init(this)
        if (android.os.Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1)
        // Android par koi server nahi: ऐप ke andar ka engine, cloud ka pata build se (local.properties)
        val paths = AppPaths(filesDir)
        val whisper = WhisperModels.small(AppConfig.cloudUrl)
        val key = SettingsStore(paths)
        org.droidhubworld.videomaker.logging.CrashReporter.install(applicationContext, key, AppConfig.cloudUrl)
        val registry = ToolRegistry(mapOf(
            "autocut" to AutocutTool(paths, AndroidAudioEnergy(), AndroidAudioEnergy::durationSeconds, Media3Cutter(applicationContext),
                AndroidWhisperTranscriber(paths, whisper), exporter = { f -> org.droidhubworld.videomaker.storage.GalleryExporter.save(applicationContext, f) != null }),
            "text2reel" to org.droidhubworld.videomaker.tools.text2reel.Text2ReelTool(paths,
                baseKeywords = { assets.open("bg_keywords.json").bufferedReader(Charsets.UTF_8).use { it.readText() } },
                userKeywords = { org.droidhubworld.videomaker.tools.text2reel.UserKeywords.read(paths) },
                durationOf = AndroidAudioEnergy::durationSeconds,
                analyse = org.droidhubworld.videomaker.tools.bestclips.VideoAnalyser()::analyse),
            "bestclips" to org.droidhubworld.videomaker.tools.bestclips.BestClipsTool(paths, org.droidhubworld.videomaker.tools.bestclips.VideoAnalyser()::analyse,
                org.droidhubworld.videomaker.tools.bestclips.Media3ClipMedia(applicationContext),
                exporter = { f -> org.droidhubworld.videomaker.storage.GalleryExporter.save(applicationContext, f) != null }),
            "makereel" to org.droidhubworld.videomaker.tools.makereel.MakeReelTool(paths, AndroidAudioEnergy::durationSeconds,
                org.droidhubworld.videomaker.tools.makereel.Media3ReelRenderer(applicationContext),
                exporter = { f -> org.droidhubworld.videomaker.storage.GalleryExporter.save(applicationContext, f) != null }),
            "@download" to ModelDownloadTool(paths, whisper, AppConfig.cloudUrl) { key.apiKey },
            "setup_tools" to NoopTool(),
        ))
        val engine = LocalEngine(applicationContext, registry = registry)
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
        org.droidhubworld.videomaker.ManyPicker.handler = { dest ->
            val d = kotlinx.coroutines.CompletableDeferred<Int>().also { manyDone?.complete(0); manyDone = it }
            manyDest = java.io.File(dest)
            kotlinx.coroutines.withContext(Dispatchers.Main) { many.launch("video/*") }
            d.await()
        }
        // Timeline editor: videos + photos ek saath, project ke andar copy
        var mediaDone: kotlinx.coroutines.CompletableDeferred<List<android.net.Uri>>? = null
        val media = registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris -> mediaDone?.complete(uris) }
        org.droidhubworld.videomaker.timeline.MultiPick.handler = handler@{ dest ->
            val d = kotlinx.coroutines.CompletableDeferred<List<android.net.Uri>>().also { mediaDone?.complete(emptyList()); mediaDone = it }
            kotlinx.coroutines.withContext(Dispatchers.Main) { media.launch(arrayOf("video/*", "image/*")) }
            val uris = d.await()
            val dir = java.io.File(dest ?: paths.inputs.path)
            if (uris.isEmpty()) return@handler emptyList()
            var copied = emptyList<String>()
            ImportLoader.run { withContext(Dispatchers.IO) { copied = ImportFile.copyFiles(applicationContext, uris, dir, paths) }; copied.size }
            copied
        }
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

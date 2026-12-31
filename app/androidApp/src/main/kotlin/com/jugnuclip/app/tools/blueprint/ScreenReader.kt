package com.jugnuclip.app.tools.blueprint

import android.content.Context
import android.graphics.ImageFormat
import com.google.android.gms.common.moduleinstall.InstallStatusListener
import com.google.android.gms.common.moduleinstall.ModuleInstall
import com.google.android.gms.common.moduleinstall.ModuleInstallRequest
import com.google.android.gms.common.moduleinstall.ModuleInstallStatusUpdate
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.jugnuclip.app.tools.bestclips.walkFrames
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.droidhubworld.timeline.model.TutorialSteps
import java.io.File
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/** Video ki screen par likhe shabd (angrezi akshar). Padhna phone par hi hota hai, video bahar nahi jata; reader ka model Google Play pehli baar laata hai. */
object ScreenReader {
    /** null = reader abhi phone par nahi (Play nahi, ya download baaki): bulane wala kahe "thodi der baad". */
    suspend fun read(context: Context, video: File, from: Double, seconds: Double, every: Double, onReader: (Int) -> Unit, onProgress: (Int) -> Unit): List<TutorialSteps.Screen>? = withContext(Dispatchers.IO) {
        val reader = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            if (!ready(context, reader, onReader)) return@withContext null
            val out = ArrayList<TutorialSteps.Screen>(); var next = 0; var failed = 0
            walkFrames(video, (from * 1e6).toLong(), ((from + seconds) * 1e6).toLong()) { us, img, _, turn -> val t = us / 1e6
                if (t + 1e-4 >= next * every) { while (t + 1e-4 >= next * every) next++
                    val i = img()
                    // 10-bit video ke frame reader nahi leta
                    if (i.format == ImageFormat.YUV_420_888) try {
                        val w = (if (turn % 180 == 0) i.width else i.height).toDouble(); val h = (if (turn % 180 == 0) i.height else i.width).toDouble()
                        val text = Tasks.await(reader.process(InputImage.fromMediaImage(i, turn)), 8, TimeUnit.SECONDS)
                        out += TutorialSteps.Screen(from + t, text.textBlocks.flatMap { it.lines }.mapNotNull { l -> l.boundingBox?.let { b -> TutorialSteps.Line(l.text, b.left / w, b.top / h, b.width() / w, b.height() / h) } })
                    } catch (e: Exception) { if (e is CancellationException) throw e; failed++; android.util.Log.w("ScreenReader", "frame", e) }
                    onProgress((t / seconds * 100).toInt().coerceIn(0, 100)) } }
            if (out.isEmpty() && failed > 0) null else out
        } finally { reader.close() }
    }

    /** Model hai? Na ho to Play se mangao; jab tak utarna aage badh raha hai tab tak ruko. */
    private suspend fun ready(context: Context, reader: com.google.mlkit.vision.text.TextRecognizer, onReader: (Int) -> Unit): Boolean = try {
        val modules = ModuleInstall.getClient(context); fun here() = Tasks.await(modules.areModulesAvailable(reader), 5, TimeUnit.SECONDS).areModulesAvailable()
        if (here()) true else {
            val part = AtomicInteger(-1); val over = AtomicBoolean(false); val moved = AtomicLong(System.nanoTime()); onReader(-1)
            val listener = InstallStatusListener { u ->
                val p = u.progressInfo?.let { if (it.totalBytesToDownload > 0) (it.bytesDownloaded * 100 / it.totalBytesToDownload).toInt().coerceIn(0, 100) else -1 } ?: -1
                if (p != part.getAndSet(p)) moved.set(System.nanoTime())
                if (u.installState == ModuleInstallStatusUpdate.InstallState.STATE_FAILED || u.installState == ModuleInstallStatusUpdate.InstallState.STATE_CANCELED) over.set(true) }
            try {
                Tasks.await(modules.installModules(ModuleInstallRequest.newBuilder().addApi(reader).setListener(listener).build()), 10, TimeUnit.SECONDS)
                var ok = false
                while (!ok && !over.get() && System.nanoTime() - moved.get() < STUCK) { ok = here(); if (!ok) { onReader(part.get()); delay(700) } }
                ok || here()
            } finally { modules.unregisterListener(listener) }
        }
    } catch (e: Exception) { if (e is CancellationException) throw e; android.util.Log.w("ScreenReader", "model", e); false }
    /** Itni der (ns) kuchh aage na badhe to chhod do. */
    private const val STUCK = 45_000_000_000L
}

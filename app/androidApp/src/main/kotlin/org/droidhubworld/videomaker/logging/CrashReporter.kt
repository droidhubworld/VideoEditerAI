package org.droidhubworld.videomaker.logging

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.os.Build
import kotlinx.coroutines.*
import org.droidhubworld.videomaker.BuildConfig
import org.droidhubworld.videomaker.cloud.CloudApi
import org.droidhubworld.videomaker.storage.SettingsStore
import java.io.File

/** ऐप bhar me ek: uncaught crash pakadta hai, native crash / ANR agli baar uthata hai, aur har 5 minute cloud ko bhejta hai. */
object CrashReporter {
    private var store: CrashStore? = null

    @Synchronized
    fun install(context: Context, settings: SettingsStore, cloudUrl: String) {
        if (store != null) return
        val s = CrashStore(context.filesDir, "app ${BuildConfig.VERSION_NAME} · Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) · ${Build.MANUFACTURER} ${Build.MODEL}")
        store = s
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            s.record("crash", "uncaught ${e.javaClass.simpleName} (${t.name})", e)
            previous?.uncaughtException(t, e)
        }
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching { pastExits(context, s) }
            while (true) {
                val key = settings.apiKey
                if (key.isNotEmpty() && cloudUrl.isNotBlank()) runCatching {
                    CrashUpload.send(s, settings.installId, BuildConfig.VERSION_NAME) { CloudApi(cloudUrl).postCrash(key, it) }
                }
                delay(5 * 60_000L)
            }
        }
    }

    fun jobFailed(script: String, exit: Int, errors: List<String>, error: Throwable?) {
        store?.record("job", "job failed: $script (exit $exit)", error, errors.takeLast(5).joinToString("\n"))
    }

    /** Java handler ko native crash (Whisper), ANR, memory-kill nahi dikhte; Android 11+ agli shuruaat me batata hai. */
    private fun pastExits(context: Context, s: CrashStore) {
        if (Build.VERSION.SDK_INT < 30) return
        val seenFile = File(context.filesDir, "config/.exit-seen").apply { parentFile?.mkdirs() }
        val seen = runCatching { seenFile.readText().toLong() }.getOrNull()
        val list = context.getSystemService(ActivityManager::class.java).getHistoricalProcessExitReasons(null, 0, 10)
        list.firstOrNull()?.let { seenFile.writeText(it.timestamp.toString()) }
        if (seen == null) { if (list.isEmpty()) seenFile.writeText("0"); return }   // pehli baar: purana itihas nahi bhejte
        list.filter { it.timestamp > seen }.forEach {
            val name = when (it.reason) {
                ApplicationExitInfo.REASON_CRASH_NATIVE -> "native crash"
                ApplicationExitInfo.REASON_ANR -> "ANR"
                ApplicationExitInfo.REASON_LOW_MEMORY ->
                    if (it.importance <= ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND_SERVICE) "memory kill" else return@forEach
                else -> return@forEach
            }
            s.record("crash", "$name: ${it.description.orEmpty()}", null, "status ${it.status}, pss ${it.pss / 1024} MB, rss ${it.rss / 1024} MB")
        }
    }
}

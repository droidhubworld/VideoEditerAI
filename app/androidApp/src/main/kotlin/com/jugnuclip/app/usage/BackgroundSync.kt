package com.jugnuclip.app.usage

import com.jugnuclip.app.BuildConfig
import com.jugnuclip.app.cloud.CloudApi
import com.jugnuclip.app.storage.SettingsStore
import kotlinx.coroutines.*

/** ऐप bhar me ek: login ho tab har 10 minute upyog ki ginti, aur ghante me ek baar nayi keywords. */
object BackgroundSync {
    private var started = false

    @Synchronized
    fun start(settings: SettingsStore, keywords: KeywordSync, cloudUrl: String, deviceId: String = "") {
        if (started || cloudUrl.isBlank()) return
        started = true
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            var lastKeywords = 0L
            while (true) {
                val key = settings.apiKey
                if (key.isNotEmpty()) {
                    runCatching { UsageTelemetry.flush(settings.shareUsage, settings.installId, BuildConfig.VERSION_NAME, deviceId) { CloudApi(cloudUrl).postUsage(key, it) } }
                    if (System.currentTimeMillis() - lastKeywords > 60 * 60_000L) {
                        lastKeywords = System.currentTimeMillis()
                        runCatching { sync(keywords, key, cloudUrl) }
                    }
                }
                // naya login (ya doosra user) kuchh second me pahunche, agle 10 minute ka intezar nahi
                for (k in 0 until 60) { delay(10_000L); if (settings.apiKey.let { it.isNotEmpty() && it != key }) break }
            }
        }
    }

    fun sync(keywords: KeywordSync, key: String, cloudUrl: String): Boolean =
        keywords.sync { etag -> CloudApi(cloudUrl).keywords(key, etag).let { Triple(it.status, it.body, it.etag) } }
}

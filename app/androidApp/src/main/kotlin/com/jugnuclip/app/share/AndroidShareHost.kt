package com.jugnuclip.app.share

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.jugnuclip.app.i18n.tr
import com.jugnuclip.app.storage.AppPaths
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class AndroidShareHost(private val context: Context, private val paths: AppPaths) : ShareHost {
    private var server: ShareServer? = null

    override fun shareApp() {
        val src = File(context.applicationInfo.sourceDir)
        val dir = File(context.cacheDir, "share").apply { mkdirs() }
        val apk = File(dir, "JugnuClip.apk")
        src.copyTo(apk, overwrite = true)
        val uri = FileProvider.getUriForFile(context, context.packageName + ".share", apk)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "application/vnd.android.package-archive"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, tr("JugnuClip app. Open the file to install (allow installs from this source if asked).", "JugnuClip ऐप। इंस्टॉल करने के लिए फ़ाइल खोलो (पूछे तो इस स्रोत से install की अनुमति दो)।", "JugnuClip app। Install करने के लिए file खोलो (पूछे तो इस source से install की अनुमति दो)।"))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, tr("Share app", "ऐप साझा करो", "App share करो")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    override fun modelsSummary(): Pair<Int, Long> = shareableModels(paths, hash = false).let { it.size to it.sumOf { f -> f.size } }

    override suspend fun startSending(): SendSession? = withContext(Dispatchers.IO) {
        stopSending()
        val ip = wifiAddress() ?: return@withContext null
        val files = shareableModels(paths, hash = true)
        val code = newCode()
        val s = ShareServer(paths, files, code).also { it.start() }
        server = s
        SendSession("$ip:${s.port}", code, files.size, files.sumOf { it.size })
    }

    override fun stopSending() { server?.stop(); server = null }

    override suspend fun receive(address: String, code: String, onProgress: (Long, Long, String) -> Unit) = ShareClient(paths).receive(address, code, onProgress)
}

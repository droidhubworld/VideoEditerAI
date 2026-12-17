package com.jugnuclip.app.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import com.jugnuclip.app.i18n.LocalStrings
import kotlin.time.TimeSource

/**
 * Chune hue videos taiyar (copy) hote samay ka loader. Free user (`adsOn`): pehle vigyapan load hone do (na aaye to [AD_TIMEOUT_MS] baad
 * chalo), phir kaam; aur loader kam se kam `waitSec` second rahe (admin 0 kare to koi extra intezaar nahi). Kharide plan par bas kaam bhar.
 */
object ImportLoader {
    var visible by mutableStateOf(false)
        private set
    var adsOn = false
    var waitSec = 5
    private var ad: CompletableDeferred<Unit>? = null
    private const val AD_TIMEOUT_MS = 4_000L

    fun adLoaded() { ad?.complete(Unit) }

    suspend fun <T> run(block: suspend () -> T): T {
        val free = adsOn
        val ready = CompletableDeferred<Unit>().also { ad = it }
        val start = TimeSource.Monotonic.markNow()
        visible = true
        try {
            if (free) withTimeoutOrNull(AD_TIMEOUT_MS) { ready.await() }
            val result = block()
            if (free) (waitSec * 1000L - start.elapsedNow().inWholeMilliseconds).takeIf { it > 0 }?.let { delay(it) }
            return result
        } finally { visible = false; ad = null }
    }
}

/** App me ek baar lagao; `ImportLoader.run` chalte hi dikhta hai. Back / bahar chhune se band nahi hota. */
@Composable
fun ImportLoaderHost() {
    if (!ImportLoader.visible) return
    val s = LocalStrings.current
    Dialog(onDismissRequest = {}, properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false, usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxWidth(0.95f).widthIn(max = 420.dp), shape = RoundedCornerShape(24.dp), color = Color.White) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                CircularProgressIndicator(color = Brand.Violet)
                Text(s.preparingVideos, style = MaterialTheme.typography.titleSmall, color = Brand.Ink)
                AdSlot(AdSize.Medium, onLoaded = ImportLoader::adLoaded)
            }
        }
    }
}

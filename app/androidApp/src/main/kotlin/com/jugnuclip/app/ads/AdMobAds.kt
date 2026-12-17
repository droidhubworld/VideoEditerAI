package com.jugnuclip.app.ads

import android.app.Activity
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.jugnuclip.app.BuildConfig
import com.jugnuclip.app.ui.components.AdProvider
import com.jugnuclip.app.ui.components.AdSize
import com.google.android.gms.ads.AdSize as GmsSize

/**
 * AdMob. Pehla ad-slot dikhne par hi shuru hota hai (kharide plan par slot banta hi nahi, to SDK se koi request nahi jaati):
 * pehle consent (UMP), ijazat mile to SDK. Debug build me Google ki test IDs, release me asli (build.gradle.kts).
 */
class AdMobAds(private val activity: Activity) : AdProvider {
    private var asked = false
    private var initStarted = false
    private var ready by mutableStateOf(false)
    private val views = mutableSetOf<AdView>()
    private val consent: ConsentInformation by lazy { UserMessagingPlatform.getConsentInformation(activity) }

    override var privacyOptionsNeeded by mutableStateOf(false)
        private set

    override fun showPrivacyOptions() = UserMessagingPlatform.showPrivacyOptionsForm(activity) {}

    fun pause() = views.forEach { it.pause() }
    fun resume() = views.forEach { it.resume() }

    private fun start() {
        if (asked) return
        asked = true
        consent.requestConsentInfoUpdate(activity, ConsentRequestParameters.Builder().build(), {
            UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { afterConsent() }
        }, { afterConsent() })
        afterConsent()   // pichhli baar ki ijazat ho to intezaar nahi
    }

    private fun afterConsent() {
        privacyOptionsNeeded = consent.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        if (initStarted || !consent.canRequestAds()) return
        initStarted = true
        Thread { MobileAds.initialize(activity) { activity.runOnUiThread { ready = true } } }.start()
    }

    @Composable
    override fun Ad(size: AdSize, modifier: Modifier, onDone: () -> Unit) {
        LaunchedEffect(Unit) { start() }
        val unit = if (size == AdSize.Banner) BuildConfig.AD_BANNER else BuildConfig.AD_MEDIUM
        val gms = if (size == AdSize.Banner) GmsSize.BANNER else GmsSize.MEDIUM_RECTANGLE
        BoxWithConstraints(modifier.fillMaxWidth().height(size.height.dp), contentAlignment = Alignment.Center) {
            // jagah ad se patli ho to mat dikhao (kata hua ad AdMob niyam ke khilaf)
            if (maxWidth < gms.width.dp) LaunchedEffect(Unit) { onDone() }
            else if (ready) AndroidView(
                factory = { context ->
                    AdView(context).apply {
                        setAdSize(gms)
                        adUnitId = unit
                        adListener = object : AdListener() {
                            override fun onAdLoaded() = onDone()
                            override fun onAdFailedToLoad(error: LoadAdError) = onDone()
                        }
                        views.add(this)
                        loadAd(AdRequest.Builder().build())
                    }
                },
                onRelease = { views.remove(it); it.destroy() },
            )
        }
    }
}

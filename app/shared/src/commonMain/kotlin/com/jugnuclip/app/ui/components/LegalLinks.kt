package com.jugnuclip.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalUriHandler
import com.jugnuclip.app.i18n.Lang
import com.jugnuclip.app.i18n.LocalLanguage

/** Cloud website ke niyam-pages (Play Store ki shart: ऐप ke andar se privacy aur khata mitane ka rasta). */
@Composable
fun LegalLinks(serverUrl: String) {
    if (serverUrl.isBlank()) return
    val uri = LocalUriHandler.current
    val names = when (LocalLanguage.current.lang) {
        Lang.HI -> listOf("निजता नीति", "इस्तेमाल की शर्तें", "खाता मिटाएँ")
        Lang.EN -> listOf("Privacy Policy", "Terms of Use", "Delete account")
        Lang.HINGLISH -> listOf("Privacy Policy", "Terms of Use", "Account delete करें")
    }
    Column {
        Ads.provider?.takeIf { it.privacyOptionsNeeded }?.let { ads ->
            TextButton(onClick = { ads.showPrivacyOptions() }) {
                Text(when (LocalLanguage.current.lang) { Lang.HI -> "विज्ञापन की निजता पसंद"; Lang.EN -> "Ad privacy choices"; Lang.HINGLISH -> "Ad privacy choices" })
            }
        }
        listOf("/privacy", "/terms", "/delete-account").zip(names).forEach { (path, name) ->
            TextButton(onClick = { runCatching { uri.openUri(serverUrl.trim().trimEnd('/') + path) } }) { Text(name) }
        }
    }
}

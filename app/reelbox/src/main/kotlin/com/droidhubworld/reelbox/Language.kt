package com.droidhubworld.reelbox

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/** App ki apni bhasha (JugnuClip jaisi teen). Pehli baar phone ki bhasha. */
enum class Language(val tag: String, val label: String) {
    ENGLISH("en", "English"), HINDI("hi", "हिंदी"), HINGLISH("hi-Latn", "Hinglish");

    companion object {
        private fun store(c: Context) = c.getSharedPreferences("settings", Context.MODE_PRIVATE)
        fun chosen(c: Context) = store(c).getString("language", null)?.let { tag -> entries.firstOrNull { it.tag == tag } }
        fun choose(c: Context, language: Language) = store(c).edit().putString("language", language.tag).apply()

        fun wrap(base: Context): Context {
            val language = chosen(base) ?: return base
            return base.createConfigurationContext(Configuration(base.resources.configuration).apply { setLocale(Locale.forLanguageTag(language.tag)) })
        }
    }
}

package org.droidhubworld.videomaker.model

/** Server ki /setup/status: Tools download hue? Python/models lage? */
data class SetupStatus(
    val scripts: Boolean, val ready: Boolean, val version: String?,
    val cloudConfigured: Boolean, val shareKeywords: Boolean?, val ownTools: Boolean,
)

/** /settings. API key kabhi wapas nahi aati, sirf `apiKeySet`. */
data class CloudSettings(val cloudUrl: String, val apiKeySet: Boolean, val shareKeywords: Boolean?, val shareUsage: Boolean = true, val cloudUrlFixed: Boolean = false, val toolsParent: String? = null, val toolsFreeGb: Double = 0.0, val workspace: String = "", val workspaceCustom: Boolean = false, val workspaceFreeGb: Double = 0.0)

/** Platform ke maalik ka bheja sandesh. */
data class Notice(val id: Long, val title: String, val body: String)

/** User ka apna keyword rule (bg_keywords.json ke rules jaisa). */
data class KeywordRule(val words: List<String>, val bg: String, val en: String, val speed: Double = 1.0, val motion: String = "in")

package org.droidhubworld.videomaker.config

import org.droidhubworld.videomaker.BuildConfig

/** build ke waqt local.properties se aaya cloud ka pata (debug / release alag). Ye ऐप ke andar band hai, user nahi badal sakta. */
object AppConfig {
    val cloudUrl: String get() = BuildConfig.CLOUD_URL
    val isDebug: Boolean get() = BuildConfig.DEBUG
}

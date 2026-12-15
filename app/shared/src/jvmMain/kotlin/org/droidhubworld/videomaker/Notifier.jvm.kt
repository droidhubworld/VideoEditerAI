package org.droidhubworld.videomaker

/** macOS: osascript. Title/body argv se jaate hain, script text me nahi judte, isliye koi bhi sandesh command nahi ban sakta. */
actual fun showSystemNotification(title: String, body: String) {
    if (!System.getProperty("os.name").lowercase().contains("mac")) return
    runCatching {
        ProcessBuilder("osascript",
            "-e", "on run argv", "-e", "display notification (item 2 of argv) with title (item 1 of argv)", "-e", "end run",
            title.take(80), body.take(500)).redirectErrorStream(true).start()
    }
}

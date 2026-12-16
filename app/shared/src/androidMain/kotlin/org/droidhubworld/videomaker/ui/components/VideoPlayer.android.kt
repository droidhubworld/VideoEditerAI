package org.droidhubworld.videomaker.ui.components

import android.view.Gravity
import android.widget.FrameLayout
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

@Composable
actual fun VideoPlayer(path: String, modifier: Modifier) {
    AndroidView(
        modifier = modifier,
        factory = { c ->
            FrameLayout(c).apply {
                val video = VideoView(c)
                addView(video, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT, Gravity.CENTER))
                video.setMediaController(MediaController(c).also { it.setAnchorView(video) })
                video.setVideoPath(path)
                video.setOnPreparedListener { video.start() }
            }
        },
        onRelease = { (it.getChildAt(0) as VideoView).stopPlayback() },
    )
}

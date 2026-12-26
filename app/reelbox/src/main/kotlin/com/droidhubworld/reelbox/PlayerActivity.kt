package com.droidhubworld.reelbox

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.WindowManager
import android.widget.*

/** Utri hui video ya photo app ke andar, poori screen. */
class PlayerActivity : Activity() {
    private var video: VideoView? = null
    private var at = 0
    private var playing = true

    override fun attachBaseContext(base: Context) = super.attachBaseContext(Language.wrap(base))

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val id = intent.getLongExtra(ID, -1)
        val saver = Saver(applicationContext)
        val uri = saver.uri(id) ?: return gone(R.string.missing)
        val box = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        setContentView(box)
        if (intent.getBooleanExtra(PHOTO, false)) {
            val view = ImageView(this)
            box.addView(view, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
            Shots.get("big $id", { saver.file(id)?.use { Shot(Shots.photo(it, 1080), null) } }) { shot ->
                if (!isDestroyed) shot.picture?.let(view::setImageBitmap) ?: gone(R.string.cannot_play)
            }
            return
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        at = state?.getInt(AT) ?: 0
        video = VideoView(this).also { v ->
            box.addView(v, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, Gravity.CENTER))
            v.setMediaController(MediaController(this).apply { setAnchorView(v) })
            v.setOnErrorListener { _, _, _ -> gone(R.string.cannot_play); true }
            v.setVideoURI(uri)
        }
    }

    override fun onResume() { super.onResume(); video?.apply { seekTo(at); if (playing) start() } }
    override fun onPause() { video?.apply { playing = isPlaying; at = currentPosition; pause() }; super.onPause() }
    override fun onSaveInstanceState(out: Bundle) { super.onSaveInstanceState(out); out.putInt(AT, at) }

    private fun gone(text: Int) { Toast.makeText(this, text, Toast.LENGTH_LONG).show(); finish() }

    companion object {
        private const val ID = "id"; private const val PHOTO = "photo"; private const val AT = "at"
        fun open(from: Activity, s: Saved) = from.startActivity(Intent(from, PlayerActivity::class.java).putExtra(ID, s.id).putExtra(PHOTO, s.photo))
    }
}

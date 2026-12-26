package com.droidhubworld.reelbox

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.droidhubworld.reelbox.post.*
import java.util.concurrent.Executors

/** Link se video dhoondhna. Screen ghoomne par bhi kaam aur sandesh bana rahe, isliye activity se bahar. Sab kuchh main thread par badalta hai. */
object Finding {
    var busy = false; private set
    var message: Int? = null; private set
    var bad = false; private set
    /** Khuli screen (ek hi hoti hai). */
    var changed: (() -> Unit)? = null

    private val main = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor()
    private val finder = PostFinder(PhoneWeb)

    fun start(context: Context, text: String) {
        if (busy) return
        val saver = Saver(context.applicationContext)
        busy = true
        say(R.string.looking, false)
        worker.execute {
            val answer = runCatching { saver.save(finder.find(text)) }
            main.post {
                busy = false
                val e = answer.exceptionOrNull()
                say(if (e == null) R.string.started else words(e), e != null)
            }
        }
    }

    fun say(text: Int?, bad: Boolean) { message = text; this.bad = bad; changed?.invoke() }

    private fun words(e: Throwable) = when ((e as? PostException)?.problem) {
        PostProblem.BAD_LINK -> R.string.bad_link
        PostProblem.STORY -> R.string.story
        PostProblem.OFFLINE -> R.string.offline
        PostProblem.LOGIN -> R.string.login
        PostProblem.BUSY -> R.string.busy
        PostProblem.GONE -> R.string.gone
        PostProblem.NO_VIDEO -> R.string.no_video
        PostProblem.CHANGED -> R.string.changed
        null -> if (e is IllegalArgumentException) R.string.no_downloader else R.string.changed
    }
}

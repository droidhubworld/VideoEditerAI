package com.droidhubworld.reelbox

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.droidhubworld.reelbox.post.*
import java.util.concurrent.Executors

/** Link se post dhoondhna. Screen ghoomne par bhi kaam aur sandesh bana rahe, isliye activity se bahar. Sab kuchh main thread par badalta hai. */
object Finding {
    class Say(val text: Int, val bad: Boolean, vararg val with: Any)
    /** Link paste karne par dikhi post; `picked` = chune hue item. */
    class Preview(val text: String, val post: FoundPost, val picked: Set<Int>)

    var busy = false; private set
    var message: Say? = null; private set
    var preview: Preview? = null; private set
    /** Khuli screen (ek hi hoti hai). */
    var changed: (() -> Unit)? = null

    private val main = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor()
    private val finder = PostFinder(PhoneWeb)

    /** Paste: ek link ho to pehle dikhao. Kai link ho to Download dabne ka intezaar (sab ek saath utrenge). */
    fun look(text: String) {
        if (busy) return
        val link = try { PostLink.readAll(text).singleOrNull() } catch (e: PostException) { preview = null; return say(words(e)) }
        if (link == null) { preview = null; message = null; changed?.invoke(); return }
        work {
            val post = finder.find(link);
            { preview = Preview(text, post, post.items.indices.toSet()); null }
        }
    }

    fun pick(part: Int) {
        val p = preview ?: return
        preview = Preview(p.text, p.post, if (part in p.picked) p.picked - part else p.picked + part)
        changed?.invoke()
    }

    /** Link badal gaya: purani jhalak hatao. */
    fun typed(text: String) { if (!busy && preview != null && preview?.text != text) { preview = null; changed?.invoke() } }

    /** Download. Dikhi hui post ho to chune item, warna text ke saare link poore. */
    fun start(context: Context, text: String) {
        if (busy) return
        val saver = Saver(context.applicationContext)
        val seen = preview?.takeIf { it.text == text }
        work {
            if (seen != null) { val n = saver.save(seen.post, seen.picked.sorted()); return@work { preview = null; started(n) } }
            val links = PostLink.readAll(text)
            if (links.size == 1) { val n = saver.save(finder.find(links[0])); return@work { preview = null; started(n) } }
            var good = 0
            var last: Throwable? = null
            for ((i, link) in links.withIndex()) {
                main.post { say(Say(R.string.many_looking, false, i + 1, links.size)) }
                if (i > 0) Thread.sleep(1500)   // site par bojh na pade
                try { saver.save(finder.find(link)); good++ } catch (e: Exception) {
                    last = e
                    // net nahi, ya site mana kar rahi hai: baaki link bhi yahi kahenge
                    if (e !is PostException || e.problem in setOf(PostProblem.OFFLINE, PostProblem.BUSY)) break
                }
            }
            if (good == 0 && last != null) throw last;
            { preview = null; Say(R.string.many_done, good < links.size, good, links.size) }
        }
    }

    private fun started(n: Int) = Say(if (n > 0) R.string.started else R.string.already, false)

    /** `job` peeche chalta hai aur wo kaam lautata hai jo main thread par karna hai (uska jawab = sandesh). */
    private fun work(job: () -> (() -> Say?)) {
        busy = true
        say(Say(R.string.looking, false))
        worker.execute {
            val answer = runCatching(job)
            main.post {
                busy = false
                say(answer.fold({ it() }, { words(it) }))
            }
        }
    }

    fun say(what: Say?) { message = what; changed?.invoke() }

    private fun words(e: Throwable) = Say(when ((e as? PostException)?.problem) {
        PostProblem.BAD_LINK -> R.string.bad_link
        PostProblem.STORY -> R.string.story
        PostProblem.OFFLINE -> R.string.offline
        PostProblem.LOGIN -> R.string.login
        PostProblem.BUSY -> R.string.busy
        PostProblem.GONE -> R.string.gone
        PostProblem.NO_VIDEO -> R.string.no_video
        PostProblem.CHANGED -> R.string.changed
        null -> if (e is IllegalArgumentException) R.string.no_downloader else R.string.changed
    }, true)
}

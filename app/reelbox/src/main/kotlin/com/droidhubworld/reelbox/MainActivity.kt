package com.droidhubworld.reelbox

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.DownloadManager
import android.content.*
import android.content.ClipboardManager   // android.text me bhi isi naam ka purana hai
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.*
import android.text.*
import android.text.format.Formatter
import android.view.*
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.*

/** Poora app ek screen: upar link aur uski jhalak, neeche utri hui video / photo. */
class MainActivity : Activity() {
    private val saver by lazy { Saver(applicationContext) }
    private lateinit var link: EditText
    private lateinit var go: Button
    private lateinit var status: TextView
    private lateinit var looking: ProgressBar
    private lateinit var peek: LinearLayout
    private lateinit var search: EditText
    private lateinit var find: Button
    private lateinit var select: Button
    private lateinit var deleteSome: Button
    private lateinit var empty: TextView
    private val clock = Handler(Looper.getMainLooper())
    private var all: List<Saved> = emptyList()
    private var shown: List<Saved> = emptyList()
    /** null = chunna band; warna chune hue download. */
    private var chosen: Set<Long>? = null
    private var peeked: Finding.Preview? = null
    private var touching = false
    /** Android 9 aur neeche: ijazat milne ke baad yahi link chalega. */
    private var afterPermission: String? = null

    override fun attachBaseContext(base: Context) = super.attachBaseContext(Language.wrap(base))

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        setContentView(screen())
        state?.getString(LINK)?.let(link::setText)
        afterPermission = state?.getString(WAITING)
        // ghoomne ya Recents se lautne par wahi share dobara na chale
        if (state == null && intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY == 0) shared(intent)
    }

    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); setIntent(intent); shared(intent) }

    override fun onSaveInstanceState(out: Bundle) {
        super.onSaveInstanceState(out)
        out.putString(LINK, link.text.toString()); out.putString(WAITING, afterPermission)
    }

    override fun onStart() {
        super.onStart()
        Finding.changed = ::refresh
        refresh(); show(); tick.run()
    }

    override fun onStop() { Finding.changed = null; clock.removeCallbacks(tick); super.onStop() }

    private val tick: Runnable = object : Runnable { override fun run() { list(); clock.postDelayed(this, 1000) } }

    /** Ungli rakhi ho tab soochi mat badlo, warna dabta hua button gayab ho jata. */
    override fun dispatchTouchEvent(e: MotionEvent): Boolean {
        touching = e.actionMasked != MotionEvent.ACTION_UP && e.actionMasked != MotionEvent.ACTION_CANCEL
        return super.dispatchTouchEvent(e)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() { if (chosen != null) choosing(null) else @Suppress("DEPRECATION") super.onBackPressed() }

    /** Share se aaya link: kuchh poochhe bina seedha download. */
    private fun shared(from: Intent) {
        if (from.action != Intent.ACTION_SEND) return
        val text = from.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        link.setText(text)
        start(text)
    }

    private fun start(text: String) {
        getSystemService(InputMethodManager::class.java).hideSoftInputFromWindow(link.windowToken, 0)
        if (Build.VERSION.SDK_INT < 29 && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            afterPermission = text
            requestPermissions(arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE), 1)
        } else Finding.start(this, text)
    }

    override fun onRequestPermissionsResult(code: Int, names: Array<out String>, answers: IntArray) {
        val text = afterPermission ?: return
        afterPermission = null
        if (answers.firstOrNull() == PackageManager.PERMISSION_GRANTED) Finding.start(this, text) else Finding.say(Finding.Say(R.string.no_storage, true))
    }

    // ---- roop

    private fun dp(n: Int) = (n * resources.displayMetrics.density + 0.5f).toInt()
    private fun box(color: Int, round: Int = 14) = GradientDrawable().apply { setColor(getColor(color)); cornerRadius = dp(round).toFloat() }
    private fun words(text: String, size: Float, color: Int, bold: Boolean = false, lines: Int = 0) = TextView(this).apply {
        this.text = text; textSize = size; setTextColor(getColor(color)); if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
        if (lines > 0) { maxLines = lines; ellipsize = TextUtils.TruncateAt.END }
    }
    private fun button(text: Int, main: Boolean = false, click: (View) -> Unit) = Button(this).apply {
        setText(text); isAllCaps = false; textSize = if (main) 16f else 14f; stateListAnimator = null
        setTextColor(getColor(if (main) R.color.on_accent else R.color.ink)); background = box(if (main) R.color.accent else R.color.field)
        minWidth = 0; minimumWidth = 0; minHeight = dp(48); minimumHeight = dp(48); setPadding(dp(14), 0, dp(14), 0)
        setOnClickListener(click)
    }
    private fun field(hint: Int) = EditText(this).apply {
        setHint(hint); setHintTextColor(getColor(R.color.muted)); setTextColor(getColor(R.color.ink)); textSize = 16f
        background = box(R.color.field); setPadding(dp(14), dp(12), dp(14), dp(12)); isSingleLine = true
    }
    private fun LinearLayout.put(v: View, width: Int = MATCH, weight: Float = 0f, top: Int = 0, start: Int = 0, height: Int = WRAP) =
        addView(v, LinearLayout.LayoutParams(if (weight > 0) 0 else width, height, weight).apply { topMargin = dp(top); marginStart = dp(start) })
    private fun row() = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    private fun onText(then: (String) -> Unit) = object : TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        override fun afterTextChanged(s: Editable) = then(s.toString())
    }

    private fun screen(): View {
        val page = column()
        page.put(row().apply {
            put(words(getString(R.string.app_name), 24f, R.color.ink, true), weight = 1f)
            put(button(R.string.language) { languages() }, WRAP)
        })
        link = field(R.string.hint).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI; imeOptions = EditorInfo.IME_ACTION_GO
            setOnEditorActionListener { _, _, _ -> if (!Finding.busy) start(text.toString()); true }
            addTextChangedListener(onText(Finding::typed))
        }
        page.put(link, top = 12)
        go = button(R.string.download, true) { start(link.text.toString()) }
        page.put(row().apply { put(button(R.string.paste) { paste() }, WRAP); put(go, weight = 1f, start = 10) }, top = 8)
        looking = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply { isIndeterminate = true }
        page.put(looking, top = 6)
        status = words("", 15f, R.color.accent).apply { accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE }
        page.put(status, top = 6)
        peek = column()
        page.put(peek)

        select = button(R.string.select) { choosing(if (chosen == null) emptySet() else null) }
        deleteSome = button(R.string.delete) { chosen?.let(::askDelete) }
        search = field(R.string.search_hint).apply { imeOptions = EditorInfo.IME_ACTION_SEARCH; visibility = View.GONE; addTextChangedListener(onText { show() }) }
        page.put(row().apply {
            put(words(getString(R.string.mine), 18f, R.color.ink, true), weight = 1f)
            find = button(R.string.search) {
                if (search.visibility == View.VISIBLE) { search.setText(""); search.visibility = View.GONE } else { search.visibility = View.VISIBLE; search.requestFocus() }
            }
            put(find, WRAP)
            put(deleteSome, WRAP, start = 8)
            put(select, WRAP, start = 8)
        }, top = 14)
        page.put(search, top = 8)

        empty = words("", 14f, R.color.muted)
        val list = ListView(this).apply {
            divider = null; selector = android.graphics.drawable.ColorDrawable(Color.TRANSPARENT); isVerticalScrollBarEnabled = false; itemsCanFocus = true
            addFooterView(column().apply {
                put(empty, top = 8)
                put(words(getString(R.string.tip), 14f, R.color.muted), top = 12)
                put(words(getString(R.string.rights), 13f, R.color.muted), top = 8)
                setPadding(0, 0, 0, dp(18))
            }, null, false)
            adapter = cards
        }
        page.put(list, weight = 1f, height = 0)
        (list.layoutParams as LinearLayout.LayoutParams).width = MATCH
        // Android 15+ par app status bar ke neeche tak failta hai
        val side = dp(16)
        page.setPadding(side, dp(10), side, 0)
        page.setOnApplyWindowInsetsListener { v, i ->
            if (Build.VERSION.SDK_INT >= 30) i.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout() or WindowInsets.Type.ime()).let { v.setPadding(side + it.left, dp(10) + it.top, side + it.right, it.bottom) }
            else @Suppress("DEPRECATION") v.setPadding(side + i.systemWindowInsetLeft, dp(10) + i.systemWindowInsetTop, side + i.systemWindowInsetRight, i.systemWindowInsetBottom)
            i
        }
        return page
    }

    private fun refresh() {
        val picked = Finding.preview?.takeIf { it.post.items.size > 1 }?.picked
        val ready = !Finding.busy && picked?.isEmpty() != true
        go.isEnabled = ready; go.alpha = if (ready) 1f else 0.5f
        go.text = if (picked == null) getString(R.string.download) else getString(R.string.download_some, picked.size)
        looking.visibility = if (Finding.busy) View.VISIBLE else View.GONE
        val say = Finding.message
        status.visibility = if (say == null) View.GONE else View.VISIBLE
        if (say != null) { status.text = getString(say.text, *say.with); status.setTextColor(getColor(if (say.bad) R.color.bad else R.color.accent)) }
        if (Finding.preview !== peeked || peek.childCount == 0) { peeked = Finding.preview; peek(peeked) }
        list()
    }

    /** Link ki jhalak: kiska, kya likha hai, aur har video / photo (kai ho to chhoo kar chuno). */
    private fun peek(p: Finding.Preview?) {
        val old = (peek.getChildAt(0) as? HorizontalScrollView)?.scrollX ?: 0
        peek.removeAllViews()
        if (p == null) return
        val strip = row()
        p.post.items.forEachIndexed { i, item ->
            val on = i in p.picked
            strip.put(picture(84, 112, if (item.photo) null else "▶") { item.cover?.let { url -> Shots.ofWeb(url, it) } }.apply {
                if (p.post.items.size > 1) {
                    alpha = if (on) 1f else 0.4f
                    if (on) addView(tag("✓", R.color.accent, R.color.on_accent), FrameLayout.LayoutParams(WRAP, WRAP, Gravity.TOP or Gravity.END).apply { setMargins(0, dp(6), dp(6), 0) })
                    contentDescription = "${i + 1}"; isSelected = on
                    setOnClickListener { if (!Finding.busy) Finding.pick(i) }
                }
            }, dp(84), start = if (i == 0) 0 else 8, height = dp(112))
        }
        peek.put(HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; addView(strip); post { scrollX = old } }, top = 8)
        if (p.post.owner.isNotEmpty()) peek.put(words(if (' ' in p.post.owner) p.post.owner else "@${p.post.owner}", 14f, R.color.ink, true, 1), top = 6)
        if (p.post.caption.isNotEmpty()) peek.put(words(p.post.caption, 13f, R.color.muted, lines = 2), top = 2)
    }

    private fun tag(text: String, back: Int, ink: Int) = words(text, 12f, ink, true).apply { background = box(back, 8); setPadding(dp(6), dp(1), dp(6), dp(1)) }

    /** Gol kinaron wali tasveer; `load` tasveer (aur lambai) aane par bulata hai. */
    private fun picture(w: Int, h: Int, mark: String?, load: ((Shot) -> Unit) -> Unit) = FrameLayout(this).apply {
        background = box(R.color.field, 10); clipToOutline = true
        val image = ImageView(context).apply { scaleType = ImageView.ScaleType.CENTER_CROP }
        addView(image, FrameLayout.LayoutParams(dp(w), dp(h)))
        val label = mark?.let { tag(it, R.color.back, R.color.ink) }
        if (label != null) addView(label, FrameLayout.LayoutParams(WRAP, WRAP, Gravity.BOTTOM or Gravity.START).apply { setMargins(dp(6), 0, 0, dp(6)) })
        load { shot ->
            shot.picture?.let(image::setImageBitmap)
            shot.seconds?.let { label?.text = "$mark ${it / 60}:${(it % 60).toString().padStart(2, '0')}" }
        }
    }

    private val cards = object : BaseAdapter() {
        override fun getCount() = shown.size
        override fun getItem(i: Int) = shown[i]
        override fun getItemId(i: Int) = shown[i].id
        override fun getView(i: Int, old: View?, parent: ViewGroup): View = column().apply { put(card(shown[i]), top = 10) }
    }

    private fun list() {
        if (touching) return
        val now = runCatching { saver.list() }.getOrDefault(emptyList())
        if (now != all) { all = now; show() }
    }

    private fun show() {
        val wanted = search.text.toString().trim()
        shown = if (wanted.isEmpty()) all else all.filter { s -> listOf(s.title, s.name, s.note?.caption.orEmpty()).any { it.contains(wanted, ignoreCase = true) } }
        chosen = chosen?.let { c -> c intersect all.map { it.id }.toSet() }
        find.visibility = if (chosen == null) View.VISIBLE else View.GONE
        select.setText(if (chosen == null) R.string.select else R.string.cancel)
        deleteSome.visibility = if (chosen.isNullOrEmpty()) View.GONE else View.VISIBLE
        deleteSome.text = getString(R.string.delete_some, chosen?.size ?: 0)
        empty.visibility = if (shown.isEmpty()) View.VISIBLE else View.GONE
        empty.setText(if (wanted.isEmpty()) R.string.empty else R.string.none_found)
        cards.notifyDataSetChanged()
    }

    private fun choosing(ids: Set<Long>?) { chosen = ids; show() }

    private fun card(s: Saved) = row().apply {
        val picked = chosen?.contains(s.id)
        background = box(R.color.card).apply { if (picked == true) setStroke(dp(2), getColor(R.color.accent)) }
        setPadding(dp(10), dp(10), dp(10), dp(10))
        val done = s.state == Saved.State.DONE
        val play = { PlayerActivity.open(this@MainActivity, s) }
        put(picture(84, 112, if (s.photo) null else "▶") { show -> if (done) Shots.ofFile(saver, s, show) }.apply {
            if (done && picked == null) { contentDescription = getString(R.string.play); setOnClickListener { play() } }
        }, dp(84), height = dp(112))
        put(column().apply {
            put(words(s.title, 15f, R.color.ink, true, 1))
            s.note?.caption?.takeIf { it.isNotEmpty() }?.let { put(words(it.replace('\n', ' '), 13f, R.color.muted, lines = 1), top = 2) }
            when (s.state) {
                Saved.State.DONE -> put(words(Formatter.formatShortFileSize(context, s.bytes), 13f, R.color.muted), top = 2)
                Saved.State.FAILED -> put(words(getString(if (s.reason == DownloadManager.ERROR_INSUFFICIENT_SPACE) R.string.failed_space else R.string.failed), 14f, R.color.bad), top = 4)
                else -> {
                    put(words(when (s.state) { Saved.State.RUNNING -> s.percent?.let { "$it%" } ?: "…"; Saved.State.NO_NET -> getString(R.string.waiting_net); else -> getString(R.string.waiting) }, 14f, R.color.accent), top = 4)
                    put(ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply { isIndeterminate = s.percent == null; progress = s.percent ?: 0 }, top = 4)
                }
            }
            if (picked == null) put(row().apply {
                when (s.state) {
                    Saved.State.DONE -> { put(button(R.string.share) { open(s, Intent.ACTION_SEND) }, weight = 1f); put(button(R.string.more) { more(it, s) }, weight = 1f, start = 8) }
                    Saved.State.FAILED -> put(button(R.string.delete) { remove(setOf(s.id)) }, WRAP)
                    else -> put(button(R.string.stop) { remove(setOf(s.id)) }, WRAP)
                }
            }, top = 8)
        }, weight = 1f, start = 12)
        if (picked != null) setOnClickListener { choosing(if (picked) chosen.orEmpty() - s.id else chosen.orEmpty() + s.id) }
        else setOnLongClickListener { choosing(setOf(s.id)); true }
    }

    // ---- kaam

    private fun more(at: View, s: Saved) = PopupMenu(this, at).apply {
        fun item(text: Int, then: () -> Unit) = menu.add(text).setOnMenuItemClickListener { then(); true }
        s.note?.caption?.takeIf { it.isNotEmpty() }?.let { caption ->
            item(R.string.copy_caption) {
                getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(null, caption))
                if (Build.VERSION.SDK_INT < 33) toast(R.string.copied)   // naya Android khud batata hai
            }
        }
        if (!s.photo) item(R.string.audio) {
            toast(R.string.audio_wait)
            AudioSaver.save(this@MainActivity, s) { answer ->
                Toast.makeText(applicationContext, getString(when (answer) { AudioSaver.Answer.SAVED -> R.string.audio_saved; AudioSaver.Answer.SILENT -> R.string.audio_none; AudioSaver.Answer.FAILED -> R.string.audio_failed }), Toast.LENGTH_LONG).show()
            }
        }
        item(R.string.open_with) { open(s, Intent.ACTION_VIEW) }
        item(R.string.delete) { askDelete(setOf(s.id)) }
    }.show()

    private fun paste() {
        val text = getSystemService(ClipboardManager::class.java).primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this)?.toString()?.trim() ?: return
        link.setText(text); link.setSelection(link.length())
        Finding.look(link.text.toString())
    }

    private fun open(s: Saved, action: String) {
        val uri = saver.uri(s.id) ?: return toast(R.string.missing)
        val type = s.type.ifEmpty { if (s.photo) "image/*" else "video/*" }
        val intent = if (action == Intent.ACTION_VIEW) Intent(action).setDataAndType(uri, type) else Intent(action).setType(type).putExtra(Intent.EXTRA_STREAM, uri)
        intent.clipData = ClipData.newRawUri(null, uri)   // padhne ki ijazat chooser ke paar bhi jaye
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        try { startActivity(if (action == Intent.ACTION_SEND) Intent.createChooser(intent, null) else intent) }
        catch (_: ActivityNotFoundException) { toast(R.string.no_app) }
    }

    private fun askDelete(ids: Set<Long>) {
        AlertDialog.Builder(this).setMessage(getString(R.string.delete_ask, ids.size))
            .setPositiveButton(R.string.delete) { _, _ -> chosen = null; remove(ids) }.setNegativeButton(R.string.cancel, null).show()
    }

    private fun remove(ids: Set<Long>) { saver.remove(ids); all = saver.list(); show() }

    private fun languages() {
        val now = Language.chosen(this)
        AlertDialog.Builder(this).setTitle(R.string.language)
            .setSingleChoiceItems(Language.entries.map { it.label }.toTypedArray(), Language.entries.indexOf(now)) { d, i ->
                Language.choose(this, Language.entries[i]); d.dismiss(); recreate()
            }.show()
    }

    private fun toast(text: Int) = Toast.makeText(this, text, Toast.LENGTH_LONG).show()

    private companion object {
        const val LINK = "link"; const val WAITING = "waiting"
        const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT; const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
    }
}

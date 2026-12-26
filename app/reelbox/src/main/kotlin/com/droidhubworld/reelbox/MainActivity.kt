package com.droidhubworld.reelbox

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.DownloadManager
import android.content.*
import android.content.pm.PackageManager
import android.graphics.drawable.GradientDrawable
import android.os.*
import android.text.InputType
import android.view.*
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.*

/** Poora app ek screen: link, Download, aur neeche utri hui video. */
class MainActivity : Activity() {
    private val saver by lazy { Saver(applicationContext) }
    private lateinit var link: EditText
    private lateinit var go: Button
    private lateinit var status: TextView
    private lateinit var looking: ProgressBar
    private lateinit var rows: LinearLayout
    private val clock = Handler(Looper.getMainLooper())
    private var shown: List<Saved>? = null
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
        shown = null
        refresh(); tick.run()
    }

    override fun onStop() { Finding.changed = null; clock.removeCallbacks(tick); super.onStop() }

    private val tick: Runnable = object : Runnable { override fun run() { list(); clock.postDelayed(this, 1000) } }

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
        if (answers.firstOrNull() == PackageManager.PERMISSION_GRANTED) Finding.start(this, text) else Finding.say(R.string.no_storage, true)
    }

    // ---- roop

    private fun dp(n: Int) = (n * resources.displayMetrics.density + 0.5f).toInt()
    private fun box(color: Int) = GradientDrawable().apply { setColor(getColor(color)); cornerRadius = dp(14).toFloat() }
    private fun words(text: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        this.text = text; textSize = size; setTextColor(getColor(color)); if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
    }
    private fun button(text: Int, main: Boolean = false, click: () -> Unit) = Button(this).apply {
        setText(text); isAllCaps = false; textSize = if (main) 16f else 14f; stateListAnimator = null
        setTextColor(getColor(if (main) R.color.on_accent else R.color.ink)); background = box(if (main) R.color.accent else R.color.field)
        minWidth = 0; minimumWidth = 0; minHeight = dp(48); minimumHeight = dp(48); setPadding(dp(14), 0, dp(14), 0)
        setOnClickListener { click() }
    }
    private fun LinearLayout.put(v: View, width: Int = MATCH, weight: Float = 0f, top: Int = 0, start: Int = 0) =
        addView(v, LinearLayout.LayoutParams(if (weight > 0) 0 else width, WRAP, weight).apply { topMargin = dp(top); marginStart = dp(start) })
    private fun row() = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }

    private fun screen(): View {
        val page = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        page.put(row().apply {
            put(words(getString(R.string.app_name), 26f, R.color.ink, true), weight = 1f)
            put(button(R.string.language, click = ::languages), WRAP)
        })
        link = EditText(this).apply {
            setHint(R.string.hint); setHintTextColor(getColor(R.color.muted)); setTextColor(getColor(R.color.ink)); textSize = 16f
            background = box(R.color.field); setPadding(dp(14), dp(14), dp(14), dp(14)); isSingleLine = true
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI; imeOptions = EditorInfo.IME_ACTION_GO
            setOnEditorActionListener { _, _, _ -> if (!Finding.busy) start(text.toString()); true }
        }
        page.put(link, top = 18)
        go = button(R.string.download, true) { start(link.text.toString()) }
        page.put(row().apply { put(button(R.string.paste, click = ::paste), WRAP); put(go, weight = 1f, start = 10) }, top = 10)
        looking = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply { isIndeterminate = true }
        page.put(looking, top = 8)
        status = words("", 15f, R.color.accent).apply { accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE }
        page.put(status, top = 4)
        page.put(words(getString(R.string.tip), 14f, R.color.muted), top = 12)
        page.put(words(getString(R.string.rights), 13f, R.color.muted), top = 8)
        page.put(words(getString(R.string.mine), 18f, R.color.ink, true), top = 24)
        rows = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        page.put(rows)
        return ScrollView(this).apply {
            isFillViewport = true; clipToPadding = false
            addView(page)
            // Android 15+ par app status bar ke neeche tak failta hai
            setOnApplyWindowInsetsListener { v, i ->
                val side = dp(18)
                if (Build.VERSION.SDK_INT >= 30) i.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout() or WindowInsets.Type.ime()).let { v.setPadding(side + it.left, side + it.top, side + it.right, side + it.bottom) }
                else @Suppress("DEPRECATION") v.setPadding(side + i.systemWindowInsetLeft, side + i.systemWindowInsetTop, side + i.systemWindowInsetRight, side + i.systemWindowInsetBottom)
                i
            }
        }
    }

    private fun refresh() {
        go.isEnabled = !Finding.busy; go.alpha = if (Finding.busy) 0.5f else 1f
        looking.visibility = if (Finding.busy) View.VISIBLE else View.GONE
        status.visibility = if (Finding.message == null) View.GONE else View.VISIBLE
        Finding.message?.let(status::setText)
        status.setTextColor(getColor(if (Finding.bad) R.color.bad else R.color.accent))
        list()
    }

    private fun list() {
        val now = runCatching { saver.list() }.getOrDefault(emptyList())
        if (now == shown) return   // kuchh nahi badla: button dabte waqt soochi dobara na bane
        shown = now
        rows.removeAllViews()
        if (now.isEmpty()) rows.put(words(getString(R.string.empty), 14f, R.color.muted), top = 8)
        now.forEach { rows.put(card(it), top = 10) }
    }

    private fun card(s: Saved) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; background = box(R.color.card); setPadding(dp(14), dp(12), dp(14), dp(12))
        put(words(s.name, 14f, R.color.ink))
        when (s.state) {
            Saved.State.DONE -> {
                put(row().apply {
                    put(button(R.string.play, true) { open(s, Intent.ACTION_VIEW) }, weight = 1f)
                    put(button(R.string.share) { open(s, Intent.ACTION_SEND) }, weight = 1f, start = 8)
                    put(button(R.string.delete) { askDelete(s) }, weight = 1f, start = 8)
                }, top = 10)
                if (editor() != null) put(button(R.string.edit) { open(s, Intent.ACTION_SEND, EDITOR) }, top = 8)
            }
            Saved.State.FAILED -> {
                put(words(getString(if (s.reason == DownloadManager.ERROR_INSUFFICIENT_SPACE) R.string.failed_space else R.string.failed), 14f, R.color.bad), top = 4)
                put(button(R.string.delete) { remove(s) }, WRAP, top = 8)
            }
            else -> {
                put(words(when (s.state) { Saved.State.RUNNING -> s.percent?.let { "$it%" } ?: "…"; Saved.State.NO_NET -> getString(R.string.waiting_net); else -> getString(R.string.waiting) }, 14f, R.color.accent), top = 4)
                put(ProgressBar(this@MainActivity, null, android.R.attr.progressBarStyleHorizontal).apply { isIndeterminate = s.percent == null; progress = s.percent ?: 0 }, top = 4)
                put(button(R.string.stop) { remove(s) }, WRAP, top = 8)
            }
        }
    }

    // ---- kaam

    private fun paste() {
        val text = getSystemService(ClipboardManager::class.java).primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this) ?: return
        link.setText(text.toString().trim()); link.setSelection(link.length())
    }

    private fun send(to: String?) = Intent(Intent.ACTION_SEND).setType(Saver.MIME).setPackage(to)
    private fun editor() = send(EDITOR).resolveActivity(packageManager)

    private fun open(s: Saved, action: String, to: String? = null) {
        val uri = saver.uri(s.id) ?: return toast(R.string.missing)
        val intent = if (action == Intent.ACTION_VIEW) Intent(action).setDataAndType(uri, Saver.MIME) else send(to).putExtra(Intent.EXTRA_STREAM, uri)
        intent.clipData = ClipData.newRawUri(null, uri)   // padhne ki ijazat chooser ke paar bhi jaye
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        try { startActivity(if (action == Intent.ACTION_SEND && to == null) Intent.createChooser(intent, null) else intent) }
        catch (_: ActivityNotFoundException) { toast(R.string.no_app) }
    }

    private fun askDelete(s: Saved) {
        AlertDialog.Builder(this).setMessage(R.string.delete_ask).setPositiveButton(R.string.delete) { _, _ -> remove(s) }.setNegativeButton(R.string.cancel, null).show()
    }

    private fun remove(s: Saved) { saver.remove(s.id); list() }

    private fun languages() {
        val now = Language.chosen(this)
        AlertDialog.Builder(this).setTitle(R.string.language)
            .setSingleChoiceItems(Language.entries.map { it.label }.toTypedArray(), Language.entries.indexOf(now)) { d, i ->
                Language.choose(this, Language.entries[i]); d.dismiss(); recreate()
            }.show()
    }

    private fun toast(text: Int) = Toast.makeText(this, text, Toast.LENGTH_LONG).show()

    private companion object {
        const val LINK = "link"; const val WAITING = "waiting"; const val EDITOR = "com.jugnuclip.app"
        const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT; const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
    }
}

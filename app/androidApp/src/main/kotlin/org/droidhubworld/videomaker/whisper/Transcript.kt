package org.droidhubworld.videomaker.whisper

import kotlinx.serialization.json.*
import org.droidhubworld.videomaker.tools.autocut.Cue
import java.io.File

/** Whisper ke segments: file me Python Whisper ke `--output_format json` jaisi (segments: start, end, text), aur saaf karna. */
object Transcript {
    private val NON_SPEECH = Regex("""^\s*[\[(♪*].*[\])♪*]?\s*$""")

    /** "[BLANK_AUDIO]", "[संगीत]", "(music)" jaise tag bolna nahi hain; unhe rakhte to chuppi kat nahi pati. */
    fun clean(raw: List<Cue>): List<Cue> = raw.map { it.copy(text = it.text.trim()) }
        .filter { it.text.isNotEmpty() && !NON_SPEECH.matches(it.text) && it.end > it.start }

    fun write(f: File, cues: List<Cue>) {
        f.parentFile?.mkdirs()
        f.writeText(buildJsonObject {
            put("segments", JsonArray(cues.map { c -> buildJsonObject { put("start", c.start); put("end", c.end); put("text", c.text) } }))
        }.toString())
    }

    fun read(f: File): List<Cue>? = runCatching {
        Json.parseToJsonElement(f.readText()).jsonObject["segments"]!!.jsonArray.map {
            val o = it.jsonObject
            Cue(o["start"]!!.jsonPrimitive.double, o["end"]!!.jsonPrimitive.double, o["text"]!!.jsonPrimitive.content)
        }
    }.getOrNull()?.takeIf { it.isNotEmpty() }
}

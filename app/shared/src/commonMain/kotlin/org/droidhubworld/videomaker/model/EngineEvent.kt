package org.droidhubworld.videomaker.model

import kotlinx.serialization.json.*

/** Python script (`--json` mode) ki ek line. Format: Tools/picker.py ke upar likha hai. */
sealed interface EngineEvent {
    data class Step(val step: Int, val of: Int, val text: String) : EngineEvent
    data class Progress(val label: String, val done: Int, val total: Int, val note: String, val etaSeconds: Int) : EngineEvent {
        val fraction get() = if (total <= 0) 0f else (done.toFloat() / total).coerceIn(0f, 1f)
    }
    data class Spin(val text: String, val state: String, val secs: Int) : EngineEvent // state: start | ok | fail
    data class Log(val text: String) : EngineEvent
    data class Error(val text: String) : EngineEvent
    data class Input(val prompt: String, val default: String?) : EngineEvent
    data object End : EngineEvent

    companion object {
        /** JSON line ko event me badlo; samajh na aaye to Log bana do (crash nahi). */
        fun parse(line: String): EngineEvent? {
            val t = line.trim()
            if (t.isEmpty()) return null
            val o = runCatching { Json.parseToJsonElement(t).jsonObject }.getOrNull() ?: return Log(t)
            fun s(k: String) = o[k]?.jsonPrimitive?.contentOrNull ?: ""
            fun i(k: String) = o[k]?.jsonPrimitive?.intOrNull ?: 0
            return when (s("type")) {
                "step" -> Step(i("step"), i("of"), s("text"))
                "progress" -> Progress(s("label"), i("done"), i("total"), s("note"), i("eta"))
                "spin" -> Spin(s("text"), s("state"), i("secs"))
                "log" -> Log(s("text"))
                "error" -> Error(s("text"))
                "input" -> Input(s("prompt"), o["default"]?.jsonPrimitive?.contentOrNull)
                "end" -> End
                else -> Log(t)
            }
        }
    }
}

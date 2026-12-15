package org.droidhubworld.videomaker.model

import kotlinx.serialization.json.*

/** doctor.py --json ki ek jaanch. `need`: zaroori | autocut | optional | ... */
data class CheckResult(
    val group: String, val name: String, val ok: Boolean,
    val detail: String, val fix: String, val need: String,
) {
    val required get() = need == "zaroori"

    companion object {
        fun parseList(json: String): List<CheckResult> =
            Json.parseToJsonElement(json).jsonArray.map {
                val o = it.jsonObject
                fun s(k: String) = o[k]?.jsonPrimitive?.contentOrNull ?: ""
                CheckResult(s("group"), s("name"), o["ok"]?.jsonPrimitive?.booleanOrNull ?: false, s("detail"), s("fix"), s("need"))
            }
    }
}

/** Sab zaroori cheezein theek hain? (optional/autocut wali kami se Home band nahi hota.) */
fun List<CheckResult>.allRequiredOk() = none { !it.ok && it.required }

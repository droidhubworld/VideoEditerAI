package org.droidhubworld.videomaker.storage

import kotlinx.serialization.json.*
import java.io.File

/** Chhoti JSON file ka surakshit padhna/likhna: pehle temp me likho, phir badlo, taaki beech me band hone par file na bigde. */
class JsonFile(private val file: File) {
    @Synchronized fun read(): JsonObject =
        runCatching { Json.parseToJsonElement(file.readText()).jsonObject }.getOrDefault(JsonObject(emptyMap()))

    @Synchronized fun write(o: JsonObject) {
        file.parentFile?.mkdirs()
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeText(o.toString()); if (!tmp.renameTo(file)) { file.delete(); tmp.renameTo(file) }
    }

    @Synchronized fun edit(f: (MutableMap<String, JsonElement>) -> Unit) { write(JsonObject(read().toMutableMap().also(f))) }
}

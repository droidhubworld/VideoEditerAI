package com.jugnuclip.app.timeline

import com.jugnuclip.app.engine.Engine
import com.jugnuclip.app.model.Reel
import org.droidhubworld.timeline.model.ExportSettings

/** Khali timeline wala project: `reel.json` pehle se ho to use hargiz nahi chhedta. */
suspend fun startBlank(engine: Engine, path: String, ratio: String = "9:16") {
    engine.allowFolder(path)
    if (engine.listFiles(path).items.any { it.name == "reel.json" }) return
    val square = ratio == "1:1"
    val timeline = Reel().toTimeline().copy(format = if (square) "9:16" else ratio, export = if (square) ExportSettings(ratio = "1:1").encode() else "")
    engine.writeText("$path/reel.json", timeline.toReel().toJson())
}

package org.droidhubworld.timeline.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.LocalEditorLabels
import org.droidhubworld.timeline.host.TimelineHost
import org.droidhubworld.timeline.model.Sticker
import org.droidhubworld.timeline.model.StickerKind
import org.droidhubworld.timeline.model.Stickers
import kotlin.math.roundToInt

/** Sticker sheet ka ek frame, jagah me samaaya hua. */
@Composable
internal fun StickerImage(sheet: ImageBitmap, frame: Int, modifier: Modifier) {
    Canvas(modifier) {
        val side = minOf(size.width, size.height).roundToInt()
        drawPicture(sheet, true, frame, ((size.width - side) / 2).roundToInt(), ((size.height - side) / 2).roundToInt(), side, side)
    }
}

/** Sticker / GIF / Emoji chunne ki sheet: khoj, teen tab, chalte hue dabbe. */
@Composable
internal fun StickerSheet(host: TimelineHost, onPick: (Sticker) -> Unit, onClose: () -> Unit, onFile: () -> Unit, modifier: Modifier) {
    org.droidhubworld.timeline.ui.mobile.RegisterDismiss(onClose)
    val s = LocalEditorLabels.current
    var tab by remember { mutableStateOf(StickerKind.STICKER) }
    var query by remember { mutableStateOf("") }
    var frame by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        var first = -1L
        while (true) withFrameNanos { if (first < 0) first = it; frame = Stickers.frameAt((it - first) / 1e9) }
    }
    val shown = Stickers.all.filter { it.kind == tab && (query.isBlank() || it.words.contains(query.trim(), ignoreCase = true)) }
    val back = Color(0xFF212121)

    Column(modifier.clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)).background(back).pointerInput(Unit) { detectTapGestures { } }) {
        Box(Modifier.align(Alignment.CenterHorizontally).clickable(onClick = onClose).padding(horizontal = 30.dp, vertical = 10.dp)) {
            Box(Modifier.width(44.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFF777777)))
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CloseCircle(onClose)
            Box(Modifier.weight(1f).clip(RoundedCornerShape(24.dp)).background(Color(0xFF383838)).padding(horizontal = 18.dp, vertical = 13.dp)) {
                if (query.isEmpty()) Text(s.search, color = Color(0xFFAAAAAA), fontSize = 15.sp)
                BasicTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 15.sp), cursorBrush = SolidColor(Color.White))
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            listOf(StickerKind.STICKER to s.stickers, StickerKind.GIF to s.gifs, StickerKind.EMOJI to s.emoji).forEach { (kind, name) ->
                Column(Modifier.weight(1f).clickable { tab = kind }.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(name, color = if (tab == kind) Color.White else Color(0xFFBBBBBB), fontSize = 15.sp)
                    Box(Modifier.padding(top = 10.dp).fillMaxWidth(0.9f).height(2.dp).background(if (tab == kind) Color.White else Color.Transparent))
                }
            }
        }
        LazyVerticalGrid(GridCells.Fixed(if (tab == StickerKind.GIF) 2 else 4), Modifier.fillMaxSize().padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // apni file (photo / GIF / video) gallery se
            item(key = "gallery") {
                Box(Modifier.fillMaxWidth().aspectRatio(if (tab == StickerKind.GIF) 1f else 1f).clip(RoundedCornerShape(8.dp)).background(Color(0xFF383838)).clickable(onClick = onFile), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(28.dp)) {
                        val line = 3.dp.toPx()
                        drawLine(Color.White, androidx.compose.ui.geometry.Offset(size.width / 2, 0f), androidx.compose.ui.geometry.Offset(size.width / 2, size.height), line)
                        drawLine(Color.White, androidx.compose.ui.geometry.Offset(0f, size.height / 2), androidx.compose.ui.geometry.Offset(size.width, size.height / 2), line)
                    }
                }
            }
            items(shown, key = { it.id }) { sticker ->
                val sheet = rememberPicture(host, sticker.source)
                Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(8.dp)).clickable { onPick(sticker) }) {
                    if (sheet != null) StickerImage(sheet, frame, Modifier.fillMaxSize())
                }
            }
        }
    }
}

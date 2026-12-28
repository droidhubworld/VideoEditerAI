package com.jugnuclip.app.ui.screens

import com.jugnuclip.app.ui.components.DialogCancel
import com.jugnuclip.app.ui.components.DialogX
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jugnuclip.app.i18n.tr

// License notice: yahan asli naam likhna zaroori hai (baaki app me ye shabd nahi aate)
private const val NOTICES = """FFmpeg 8.1.4 — LGPL 2.1 or later
Used as a separate program, built without GPL or non-free parts.
Source: https://ffmpeg.org/releases/ffmpeg-8.1.4.tar.xz
License: https://www.gnu.org/licenses/old-licenses/lgpl-2.1.html

LAME 3.100 — LGPL 2 or later (MP3, inside FFmpeg)
Source: https://downloads.sourceforge.net/project/lame/lame/3.100/lame-3.100.tar.gz
License: https://www.gnu.org/licenses/old-licenses/lgpl-2.0.html

ONNX Runtime — MIT, Copyright (c) Microsoft Corporation
https://github.com/microsoft/onnxruntime

MODNet — Apache License 2.0
https://github.com/ZHKKKe/MODNet

whisper.cpp — MIT, Copyright (c) The ggml authors
https://github.com/ggml-org/whisper.cpp

Whisper model weights — MIT, Copyright (c) OpenAI
https://github.com/openai/whisper

CLIP — MIT, Copyright (c) OpenAI
https://github.com/openai/CLIP

AndroidX, Media3, Jetpack Compose, Compose Multiplatform, Kotlin, kotlinx, Ktor — Apache License 2.0
https://www.apache.org/licenses/LICENSE-2.0

deadair.py (youtube-agent) — MIT, Copyright (c) 2026 Jake Schincariol

Fonts: Hind, Rozha One, Teko, Khand, Yatra One, Inter, Bebas Neue, Montserrat, Playfair Display — SIL Open Font License 1.1
https://github.com/google/fonts (license texts are included with the font files)
https://openfontlicense.org

MIT License: https://opensource.org/license/mit"""

@Composable
internal fun LicensesLink() {
    var open by remember { mutableStateOf(false) }
    val title = tr("Open source licenses", "ओपन सोर्स लाइसेंस", "Open source licenses")
    TextButton(onClick = { open = true }) { Text(title) }
    if (open) AlertDialog(
        onDismissRequest = { open = false },
        title = { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { DialogX({ open = false }); Text(title) } },
        text = { SelectionContainer { Text(NOTICES, Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), style = MaterialTheme.typography.bodySmall) } },
        confirmButton = { DialogCancel({ open = false }, tr("Close", "बंद करें", "Band karein")) },
    )
}

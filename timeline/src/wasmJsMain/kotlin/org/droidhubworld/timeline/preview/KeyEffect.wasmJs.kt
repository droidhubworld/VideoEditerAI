package org.droidhubworld.timeline.preview

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RenderEffect
import org.droidhubworld.timeline.model.ChromaKey

internal actual fun keyEffect(key: ChromaKey): RenderEffect? = null

internal actual fun keyedCopy(image: ImageBitmap, key: ChromaKey): ImageBitmap = image

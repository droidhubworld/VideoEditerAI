package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Chhote popup ki tasveeron wali ek qataar (Filters, Effects, Transitions, Animation): baayen-daayen khiskti hai, taaki upar timeline khuli rahe.
 * Sirf dikhne wale dabbe bante aur chalte hain. Khulte hi chuni hui samne; `shelf` badle to shuru se.
 */
@Composable
internal fun TileRow(ids: List<String>, picked: String, shelf: Any, name: (String) -> String, dim: (String) -> Boolean = { false }, onPick: (String) -> Unit, picture: @Composable BoxScope.(String) -> Unit) = key(shelf) {
    LazyRow(Modifier.fillMaxWidth(), rememberLazyListState((ids.indexOf(picked) - 1).coerceAtLeast(0)), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(ids) { id -> SheetTile(name(id), id == picked, { onPick(id) }, Modifier.width(60.dp), inside = false, dim = dim(id)) { picture(id) } }
    }
}

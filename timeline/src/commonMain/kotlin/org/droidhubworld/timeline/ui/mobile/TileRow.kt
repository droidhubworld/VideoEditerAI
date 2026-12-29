package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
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
internal fun TileRow(ids: List<String>, picked: String, shelf: Any, name: (String) -> String, dim: (String) -> Boolean = { false }, crown: (String) -> Boolean = { false }, save: String = "", onPick: (String) -> Unit, picture: @Composable BoxScope.(String) -> Unit) = key(shelf) {
    LazyRow(Modifier.fillMaxWidth(), rememberLazyListState((ids.indexOf(picked) - 1).coerceAtLeast(0)), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(ids) { id -> SheetTile(name(id), id == picked, { onPick(id) }, Modifier.width(60.dp), inside = false, dim = dim(id), crown = crown(id), saved = save.isNotEmpty() && Saved.has(save, id), onHold = if (save.isEmpty() || id.isEmpty() || id == "none") null else ({ Saved.toggle(save, id) })) { picture(id) } }
    }
}

/** `TileRow` jaisa hi, par popup bada ho (poori timeline ke upar) to wahi dabbe paanch-paanch ki khadi grid me: kam khiskana, sab saamne. */
@Composable
internal fun ColumnScope.Tiles(ids: List<String>, picked: String, shelf: Any, name: (String) -> String, dim: (String) -> Boolean = { false }, crown: (String) -> Boolean = { false }, /** `Saved` ki kism. */ save: String = "", /** Hamesha upar-neeche khisakne wali grid, chhote phone par bhi. */ grid: Boolean = false, onPick: (String) -> Unit, picture: @Composable BoxScope.(String) -> Unit) =
    BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
        if (!grid && maxHeight < 170.dp) TileRow(ids, picked, shelf, name, dim, crown, save, onPick, picture)
        else key(shelf) {
            LazyVerticalGrid(GridCells.Fixed(5), Modifier.fillMaxSize(), rememberLazyGridState((ids.indexOf(picked) / 5 * 5 - 5).coerceAtLeast(0)), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ids) { id -> SheetTile(name(id), id == picked, { onPick(id) }, Modifier, inside = false, dim = dim(id), crown = crown(id), saved = save.isNotEmpty() && Saved.has(save, id), onHold = if (save.isEmpty() || id.isEmpty() || id == "none") null else ({ Saved.toggle(save, id) })) { picture(id) } }
            }
        }
    }

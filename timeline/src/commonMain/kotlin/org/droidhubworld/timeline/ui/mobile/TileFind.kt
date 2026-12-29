package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.LocalEditorLabels
import org.droidhubworld.timeline.host.Prop
import org.droidhubworld.timeline.host.prop
import org.droidhubworld.timeline.ui.*

/** Popup ki khoj: `query` null = band (chips dikhte hain). */
@Stable
internal class TileFind(/** `Saved` ki kism; khali = 🔖 nahi. */ val kind: String = "") { /** Sirf pasandida dikh rahe hain. */ var saved by mutableStateOf(false); var query by mutableStateOf<String?>(null); val on get() = query != null }

/** Naam se dhoondhna: har shabd kisi naam me ho. Jiska apna naam likhe hue se shuru ho wo pehle, phir naam me kahin, phir sirf samooh / English naam se mila. */
internal object Finder {
    private fun plain(s: String) = s.lowercase().replace('-', ' ').trim()
    /** `names(id)` ka pehla = dikhne wala naam; baaki = English naam, samooh ke naam. */
    fun match(query: String, ids: List<String>, names: (String) -> List<String>): List<String> {
        val words = plain(query).split(' ').filter { it.isNotEmpty() }
        if (words.isEmpty()) return ids
        return ids.mapNotNull { id ->
            val all = names(id).map(::plain); val own = all.first()
            if (!words.all { w -> all.any { w in it } }) null
            else id to when { own.startsWith(words[0]) -> 0; words.all { it in own } -> 1; all.any { it.startsWith(words[0]) } -> 2; else -> 3 }
        }.sortedBy { it.second }.map { it.first }
    }
}

/** Samooh ke chips, sabse pehle khoj ka gola. Khoj khuli ho to usi qataar me likhne ka khana, popup ki unchai wahi. */
@Composable
internal fun FindChips(find: TileFind, names: List<String>, picked: Int, onPick: (Int) -> Unit) {
    val s = LocalEditorLabels.current; val hint = s.prop(Prop.FIND_NAMES).substringBefore(',')
    val query = find.query; val marks = s.prop(Prop.SAVED_NAMES).split(',')
    if (query == null) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.padding(start = 12.dp).size(30.dp).clip(CircleShape).background(PaneFill).semantics { contentDescription = hint }.clickable { find.saved = false; find.query = "" }, contentAlignment = Alignment.Center) { EdIcon(Icon.Search, 16.dp, Mo.Text) }
        if (find.kind.isNotEmpty()) Box(Modifier.padding(start = 6.dp).size(30.dp).clip(CircleShape).background(if (find.saved) Mo.Pick else PaneFill).semantics { contentDescription = marks[0] }.clickable { find.saved = !find.saved }, contentAlignment = Alignment.Center) {
            BookMark(find.saved, if (find.saved) Color.Black else Mo.Sub, Modifier.size(15.dp)) }
        SheetChips(names, if (find.saved) -1 else picked) { find.saved = false; onPick(it) }
    } else {
        val focus = remember { FocusRequester() }; val hide = hideKeys()
        LaunchedEffect(Unit) { focus.requestFocus() }
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp).height(32.dp).clip(RoundedCornerShape(16.dp)).background(PaneFill).padding(start = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            EdIcon(Icon.Search, 15.dp, Mo.Sub)
            BasicTextField(query, { find.query = it }, Modifier.weight(1f).padding(horizontal = 8.dp).focusRequester(focus), singleLine = true, textStyle = TextStyle(Mo.Text, 13.sp), cursorBrush = SolidColor(Mo.Pick),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { hide() }),
                decorationBox = { field -> Box { if (query.isEmpty()) Text(hint, color = Mo.Dim, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis); field() } })
            Text("✕", Modifier.clip(CircleShape).clickable { find.query = null }.padding(horizontal = 12.dp, vertical = 6.dp), color = Mo.Sub, fontSize = 13.sp)
        }
    }
}

/** Khoj likhte waqt keyboard khula hai: popup me jagah kam, isliye neeche ke chips tab tak nahi (warna nateejon ke naam kat jate hain). */
@Composable
internal fun TileFind.typing() = on && WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current) > 0

/** Khoj se kuchh chun liya: keyboard band, taaki preview aur timeline dikhein (likha hua rahta hai). */
@Composable
internal fun hideKeys(): () -> Unit { val focus = androidx.compose.ui.platform.LocalFocusManager.current; return { focus.clearFocus() } }

/** Khoj me kuchh na mile. */
@Composable
internal fun FindNone(find: TileFind? = null) = Box(Modifier.fillMaxWidth().height(76.dp), contentAlignment = Alignment.Center) { Text(if (find?.saved == true) LocalEditorLabels.current.prop(Prop.SAVED_NAMES).split(',')[1] else LocalEditorLabels.current.prop(Prop.FIND_NAMES).substringAfter(','), color = Mo.Dim, fontSize = 13.sp) }

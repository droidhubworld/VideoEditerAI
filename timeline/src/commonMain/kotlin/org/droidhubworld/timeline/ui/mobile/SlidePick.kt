package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val STEP = 64f   // dp: ek icon ka khana

/**
 * Adjust: gol icon ki qataar jisme chuna hua hamesha beech me (pehle bhi aisa hi tha, user 29 disambar), neeche uska ruler.
 * Doosra chhuo to wo beech me aata hai aur pehla ek taraf; ungli se khiskao to jo beech me ruke wahi chuna. `ids` = har maan ki pehchaan (icon).
 */
@Composable
internal fun IconSlides(ids: List<String>, list: List<RulerValue>, start: String = "") {
    if (list.isEmpty()) return
    val step = with(LocalDensity.current) { STEP.dp.toPx() }; val scope = rememberCoroutineScope()
    val scroll = rememberScrollState((list.indexOfFirst { it.name == start }.coerceAtLeast(0) * step).roundToInt())
    val at by remember(list.size) { derivedStateOf { (scroll.value / step).roundToInt().coerceIn(0, list.lastIndex) } }
    suspend fun centre(i: Int) = scroll.animateScrollTo((i * step).roundToInt())
    // ruka to sabse paas wala theek beech me
    LaunchedEffect(scroll) { snapshotFlow { scroll.isScrollInProgress }.collect { if (!it && scroll.value != (at * step).roundToInt()) centre(at) } }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().horizontalScroll(scroll).padding(horizontal = ((maxWidth.value - STEP) / 2).coerceAtLeast(0f).dp)) {
            list.forEachIndexed { i, v ->
                val ink = if (i == at) Mo.Pick else Mo.Text
                Column(Modifier.width(STEP.dp).clickable(interactionSource = null, indication = null) { scope.launch { centre(i) } }.padding(top = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(38.dp).clip(CircleShape).background(if (i == at) Mo.Pick.copy(alpha = .14f) else Color.Transparent).border(1.dp, if (i == at) Mo.Pick else PaneEdge, CircleShape), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.size(18.dp)) { adjustIcon(ids[i], ink) }
                    }
                    Text(v.name, Modifier.padding(top = 3.dp), color = if (i == at) Mo.Pick else Mo.Sub, fontSize = 10.sp, lineHeight = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                    Box(Modifier.padding(top = 2.dp).size(4.dp).background(if (v.dot) Mo.Pick else Color.Transparent, CircleShape))
                }
            }
        }
    }
    val now = list[at]
    key(now.name) { Ruler(now.value, now.low, now.top, 7f, now.show, { it % 10 == 0 }) { now.set(it) } }   // ruler hi rahe (user)
}

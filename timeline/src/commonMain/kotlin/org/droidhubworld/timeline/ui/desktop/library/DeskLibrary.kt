package org.droidhubworld.timeline.ui.desktop.library

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.StickerKind
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.desktop.*

/** Baayan panel: khade naam, unke paas chune hisse ka saaman. Har hisse ki apni file isi folder me. */
@Composable
internal fun DeskLibrary(host: TimelineHost, state: DeskState, run: DeskCommands, drag: MediaDrag, beats: Boolean, onBeats: () -> Unit, modifier: Modifier) {
    val s = LocalEditorLabels.current
    val n = s.deskItems.split(',')
    val tools = s.deskTools.split(',')
    val dock = DeskLayout.dock
    val tab = DeskLayout.tab(dock)
    val onTab = { i: Int -> DeskLayout.open(dock, i) }
    Column(modifier) {
        Row(Modifier.fillMaxWidth().height(40.dp).padding(start = 12.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            // naam utna hi chauda jitni neeche ki patti: tabs saaman ke theek upar
            Text(n[0], Modifier.width(if (dock == Dock.VOICE) 240.dp else 118.dp).padding(end = 8.dp), color = Ed.Text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            when (dock) {
                Dock.MEDIA -> SegmentTabs(listOf(tools[DESK_ALL], tools[DESK_IMPORT], s.overlay), tab, strong = false, onPick = onTab)
                Dock.AUDIO -> SegmentTabs(s.shelf(Shelf.MY_AUDIO, 3), tab, onPick = onTab)
                Dock.VOICE -> {}
                Dock.TEXT -> UnderTabs(listOf(s.shelf(Shelf.TITLES), s.captions, s.shelf(Shelf.TEMPLATES)), tab, onPick = onTab)
                Dock.STICKERS -> UnderTabs(listOf(s.stickers, s.gifs, s.emoji), tab, onPick = onTab)
                Dock.EFFECTS -> UnderTabs(s.shelf(Shelf.VIDEO_FX, 3), tab, onPick = onTab)
                Dock.TRANSITIONS -> UnderTabs(transitionTabs(s), tab, onPick = onTab)
                Dock.PRESETS -> UnderTabs(s.shelf(Shelf.MY_PRESETS, 4), tab, onPick = onTab)
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Ed.Line))
        Row(Modifier.fillMaxWidth().weight(1f)) {
            Column(Modifier.width(124.dp).fillMaxHeight().verticalScroll(rememberScrollState()).padding(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                @Composable fun of(d: Dock, icon: Icon, name: String) {
                    val on = dock == d
                    val shape = RoundedCornerShape(8.dp)
                    Row(Modifier.fillMaxWidth().clip(shape).background(if (on) Ed.Accent.copy(alpha = 0.10f) else Color.Transparent)
                        .border(1.dp, if (on) Ed.Accent else Color.Transparent, shape).clickable { DeskLayout.open(d) }.padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EdIcon(icon, 16.dp, if (on) Ed.Accent else Ed.Text)
                        Text(name, color = if (on) Ed.Accent else Ed.Text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                of(Dock.MEDIA, Icon.Clapper, s.media)
                of(Dock.AUDIO, Icon.Music, n[1])
                of(Dock.VOICE, Icon.Mic, s.voiceover)
                of(Dock.TEXT, Icon.Titles, n[2])
                of(Dock.STICKERS, Icon.Sticker, n[3])
                of(Dock.EFFECTS, Icon.Sparkle, s.effects.replace('\n', ' '))
                of(Dock.TRANSITIONS, Icon.Shuffle, s.transitions)
                of(Dock.PRESETS, Icon.Palette, s.soonPro.substringBefore(','))
            }
            Box(Modifier.width(1.dp).fillMaxHeight().background(Ed.Line))
            BoxWithConstraints(Modifier.weight(1f).fillMaxHeight()) { CompositionLocalProvider(LocalShort provides (maxHeight < 220.dp)) { Column(Modifier.fillMaxSize()) {
                when (dock) {
                    Dock.MEDIA -> MediaGrid(host, state, run, drag, tab)
                    Dock.AUDIO -> AudioLibrary(host, state, run, drag, tab)
                    Dock.VOICE -> VoiceLibrary(host, state, run, drag, beats, onBeats)
                    Dock.TEXT -> if (tab == 1) CaptionsPane(host, state, run) else TextLibrary(host, state, run, drag, templates = tab == 2)
                    Dock.STICKERS -> StickerLibrary(host, state, run, drag, StickerKind.entries[tab])
                    Dock.EFFECTS -> EffectLibrary(host, state, run, drag, tab)
                    Dock.TRANSITIONS -> TransitionLibrary(host, state, run, drag, tab, onTab)
                    Dock.PRESETS -> PresetLibrary(host, state, run, drag, tab)
                }
            } } }
        }
    }
}

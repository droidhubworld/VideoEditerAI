package com.jugnuclip.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jugnuclip.app.engine.AppProject
import com.jugnuclip.app.i18n.LocalStrings
import com.jugnuclip.app.i18n.tr
import com.jugnuclip.app.showToast

/** Naye project ka shuruaati naap: naam, pixel, aur timeline ka format / export ratio. */
internal data class HubPreset(val ratio: String, val name: String, val size: String)

/** Desktop ka Home (D43): naya project, naap ke preset, khoj aur haal ke project. */
@Composable
internal fun DesktopHub(
    projects: List<AppProject>?, hint: String, toolsMissing: Boolean, onSetup: () -> Unit, onNew: (HubPreset?) -> Unit,
    onOpen: (AppProject) -> Unit, onEdit: (AppProject) -> Unit, onDelete: (AppProject) -> Unit,
) {
    val s = LocalStrings.current
    var query by remember { mutableStateOf("") }
    val soonText = tr("Coming soon", "जल्द आ रहा है", "Jald aa raha hai")
    val soon = { showToast(soonText) }
    val presets = listOf(
        HubPreset("16:9", "YouTube / Vlog", "1920×1080"), HubPreset("9:16", "Shorts / Reels", "1080×1920"), HubPreset("1:1", "Instagram Post", "1080×1080"),
    )
    val shown = projects.orEmpty().filter { it.name.contains(query.trim(), ignoreCase = true) }.sortedByDescending { it.updatedAt }
    MaterialTheme(colorScheme = darkColorScheme(primary = DeskAccent, onPrimary = Color(0xFF17181A), surface = DeskBack, onSurface = DeskText)) {
        CompositionLocalProvider(LocalContentColor provides DeskText) {
            Column(Modifier.fillMaxSize().background(Color(0xFF151618)).verticalScroll(rememberScrollState()).padding(28.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("✂ JugnuClip Pro", color = DeskAccent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text("${s.homeHello} 👋", fontSize = 26.sp, fontWeight = FontWeight.Bold)
                        Text(hint, color = DeskDim, fontSize = 13.sp)
                    }
                    OutlinedTextField(query, { query = it }, Modifier.width(280.dp), singleLine = true,
                        placeholder = { Text(tr("Search projects…", "प्रोजेक्ट खोजें…", "Project khojein…"), color = DeskDim, fontSize = 13.sp) })
                    Button({ onNew(null) }) { Text("+  " + s.homeNew, fontWeight = FontWeight.Bold) }
                }
                if (toolsMissing) Row(Modifier.fillMaxWidth().card().padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("⚠️ " + s.homeSetupWarn, Modifier.weight(1f), fontSize = 13.sp)
                    Button(onSetup) { Text(s.homeSetupBtn) }
                }
                Heading(tr("Quick start", "झटपट शुरू करें", "Jaldi shuru karein"))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    presets.forEach { p ->
                        Row(Modifier.weight(1f).card().clickable { onNew(p) }.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            val (w, h) = p.ratio.split(':').map { it.toInt() }
                            Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                                Box(Modifier.size((40f * w / maxOf(w, h)).dp, (40f * h / maxOf(w, h)).dp).border(2.dp, DeskAccent, RoundedCornerShape(4.dp)))
                            }
                            Column {
                                Text("${p.ratio}  ${p.name}", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(p.size, color = DeskDim, fontSize = 12.sp)
                            }
                        }
                    }
                }
                Heading(s.homeYour)
                if (projects != null && shown.isEmpty()) Text(if (query.isBlank()) s.homeEmpty else tr("No project with this name", "इस नाम का कोई प्रोजेक्ट नहीं", "Is naam ka koi project nahi"), color = DeskDim, fontSize = 13.sp)
                shown.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        row.forEach { p -> ProjectTile(p, Modifier.weight(1f), { onOpen(p) }, { onEdit(p) }, { onDelete(p) }) }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                Heading(tr("Templates and guides", "टेम्पलेट और गाइड", "Template aur guide"))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    listOf(tr("Caption templates", "कैप्शन टेम्पलेट", "Caption template"), tr("Colour presets", "कलर प्रीसेट", "Colour preset"), tr("Cloud projects", "क्लाउड प्रोजेक्ट", "Cloud project")).forEach { name ->
                        Column(Modifier.weight(1f).card().clickable(onClick = soon).padding(16.dp)) {
                            Text(name, fontSize = 13.sp)
                            Text(soonText, color = DeskDim, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

private fun Modifier.card() = clip(RoundedCornerShape(10.dp)).background(DeskBack).border(1.dp, DeskField, RoundedCornerShape(10.dp))

@Composable
private fun Heading(text: String) = Text(text, fontSize = 15.sp, fontWeight = FontWeight.Bold)

@Composable
private fun ProjectTile(p: AppProject, modifier: Modifier, onOpen: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    val s = LocalStrings.current
    var menu by remember { mutableStateOf(false) }
    Row(modifier.card().clickable(onClick = onOpen).padding(start = 12.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)).background(DeskField), contentAlignment = Alignment.Center) { Text("🎬", fontSize = 20.sp) }
        Column(Modifier.weight(1f)) {
            Text(p.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(dateText(p.updatedAt), color = DeskDim, fontSize = 12.sp)
        }
        Box {
            TextButton({ menu = true }) { Text("⋮", color = DeskDim, fontSize = 18.sp) }
            DropdownMenu(menu, { menu = false }) {
                DropdownMenuItem({ Text(tr("Open", "खोलें", "Kholein")) }, { menu = false; onOpen() })
                if (p.path.isNotBlank()) DropdownMenuItem({ Text(s.tl.title) }, { menu = false; onEdit() })
                DropdownMenuItem({ Text(s.projDelete, color = Color(0xFFFF7B72)) }, { menu = false; onDelete() })
            }
        }
    }
}

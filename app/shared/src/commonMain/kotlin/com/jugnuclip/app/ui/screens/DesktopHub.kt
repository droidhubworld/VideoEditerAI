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
import com.jugnuclip.app.ui.components.AppBackground
import com.jugnuclip.app.ui.components.Brand
import com.jugnuclip.app.ui.components.card

/** Naye project ka shuruaati naap: naam, pixel, aur timeline ka format / export ratio. */
internal data class HubPreset(val ratio: String, val name: String, val size: String)

/** Desktop ka Home (D43): naya project, naap ke preset, khoj aur haal ke project. */
@Composable
internal fun DesktopHub(
    projects: List<AppProject>?, hint: String, toolsMissing: Boolean, onSetup: () -> Unit, onNew: (HubPreset?) -> Unit,
    onOpen: (AppProject) -> Unit, onEdit: (AppProject) -> Unit, onCloud: () -> Unit, onSave: (AppProject) -> Unit, onDelete: (AppProject) -> Unit,
    onTemplate: (HomeTemplate) -> Unit,
) {
    val s = LocalStrings.current
    var query by remember { mutableStateOf("") }
    val presets = listOf(
        HubPreset("16:9", "YouTube / Vlog", "1920×1080"), HubPreset("9:16", "Shorts / Reels", "1080×1920"), HubPreset("1:1", "Instagram Post", "1080×1080"),
    )
    val shown = projects.orEmpty().filter { it.name.contains(query.trim(), ignoreCase = true) }.sortedByDescending { it.updatedAt }
    AppBackground {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(28.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("✂ JugnuClip Pro", color = DeskAccent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text("${s.homeHello} 👋", fontSize = 26.sp, fontWeight = FontWeight.Bold)
                        Text(hint, color = DeskDim, fontSize = 13.sp)
                    }
                    OutlinedTextField(query, { query = it }, Modifier.width(280.dp), singleLine = true,
                        placeholder = { Text(tr("Search projects…", "प्रोजेक्ट खोजें…", "Project khojein…"), color = DeskDim, fontSize = 13.sp) })
                    OutlinedButton(onCloud) { Text("☁️  " + tr("Cloud projects", "क्लाउड प्रोजेक्ट", "Cloud projects")) }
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
                        row.forEach { p -> ProjectTile(p, Modifier.weight(1f), { onOpen(p) }, { onEdit(p) }, { onSave(p) }, { onDelete(p) }) }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                Heading(tr("Templates", "टेम्पलेट", "Templates"))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    homeTemplates().filter { !it.phone }.forEach { t ->
                        Row(Modifier.weight(1f).card().clickable { onTemplate(t) }.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Text(t.icon, fontSize = 22.sp)
                            Column {
                                Text(t.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(t.hint, color = DeskDim, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
    }
}

@Composable
private fun Heading(text: String) = Text(text, fontSize = 15.sp, fontWeight = FontWeight.Bold)

/** Ek project ki patti: naam, tareekh, aur "⋮" me kholna / seedha editor / hatana. Desktop aur phone dono ka Home. */
@Composable
internal fun ProjectTile(p: AppProject, modifier: Modifier, onOpen: () -> Unit, onEdit: () -> Unit, onSave: () -> Unit, onDelete: () -> Unit) {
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
                if (p.path.isNotBlank()) DropdownMenuItem({ Text(tr("Save to cloud", "क्लाउड पर सेव करें", "Cloud par save karein")) }, { menu = false; onSave() })
                DropdownMenuItem({ Text(s.projDelete, color = Brand.Bad) }, { menu = false; onDelete() })
            }
        }
    }
}

package org.droidhubworld.videomaker.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.videomaker.engine.AppProject
import org.droidhubworld.videomaker.i18n.LocalStrings
import org.droidhubworld.videomaker.ui.components.Brand
import org.droidhubworld.videomaker.ui.components.FancyBackground
import org.droidhubworld.videomaker.ui.components.CardSparkle

/** Project ke andar: video banane ke saare kadam, har ek ka apna rang wala 3D button. */
@Composable
fun ProjectScreen(project: AppProject, reelReady: Boolean, needClips: Boolean, onBack: () -> Unit, onOpen: (Screen) -> Unit) {
    val s = LocalStrings.current
    fun g(a: Color, b: Color, c: Color = b) = Brush.linearGradient(listOf(a, b, c))
    val steps = listOf(
        Step("✍️", s.navText2Reel, s.descText2Reel, Screen.Text2Reel, g(Brand.Violet, Brand.Magenta, Brand.Orange)),
        // Naya kadam: sirf jab reel.json bani ho par kisi scene me video na ho
        *(if (needClips) arrayOf(Step("🎯", s.clipsTitle, s.clipsDesc, Screen.Clips, g(Color(0xFFFF8A3D), Color(0xFFFFB347), Color(0xFFFFD86B)))) else emptyArray<Step>()),
        Step("🎞", s.navEditor, if (reelReady) s.descEditor else s.needReelFirst, Screen.Editor, g(Color(0xFF2F7BF0), Brand.Cyan, Color(0xFF1FC8A4)), reelReady),
        Step("🎬", s.navRender, if (!reelReady) s.needReelFirst else if (needClips) s.clipsFirst else s.descMakeReel, Screen.MakeReel, g(Color(0xFFE5384F), Color(0xFFFF6A3D), Brand.Amber), reelReady && !needClips),
    )
    FancyBackground {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val cols = if (maxWidth >= 900.dp) 2 else 1
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = if (org.droidhubworld.videomaker.ui.components.isPhone) 12.dp else 28.dp, vertical = if (org.droidhubworld.videomaker.ui.components.isPhone) 16.dp else 28.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(16.dp)) {   // Back hamesha upar: screen badalne par hilta nahi
                    BackPill(s.projBack, onBack)
                    Column {
                        Text(s.projLabel.uppercase(), style = MaterialTheme.typography.labelMedium, color = Brand.Muted, letterSpacing = 2.sp)
                        Text(project.name, style = TextStyle(brush = Brand.Main, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold), maxLines = 1)
                    }
                }
                Spacer(Modifier.height(14.dp))
                steps.chunked(cols).forEachIndexed { r, row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                        row.forEachIndexed { c, st ->
                            val n = r * cols + c + 1
                            StepButton3D("$n", st.emoji, st.title, st.desc, "${s.projStepWord} $n", st.brush, Modifier.weight(1f).alpha(if (st.enabled) 1f else 0.45f), st.enabled) { onOpen(st.screen) }
                        }
                        if (row.size < cols) Spacer(Modifier.weight((cols - row.size).toFloat()))
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

private class Step(val emoji: String, val title: String, val desc: String, val screen: Screen, val brush: Brush, val enabled: Boolean = true)

@Composable
internal fun BackPill(label: String, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(99.dp), color = Color.White, shadowElevation = 4.dp) {
        Text("‹  $label", Modifier.padding(horizontal = 16.dp, vertical = 8.dp), color = Brand.Violet, fontWeight = FontWeight.Bold)
    }
}

/** Lamba 3D kadam-button: baayen gol number, bada emoji, naam + vivaran, daayen tir. Hover par ubharta hai, dabane par baith jata hai. */
@Composable
private fun StepButton3D(number: String, emoji: String, title: String, desc: String, tag: String, brush: Brush, modifier: Modifier, enabled: Boolean, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val hovered by src.collectIsHoveredAsState(); val pressed by src.collectIsPressedAsState()
    val lift by animateDpAsState(if (pressed) 4.dp else if (hovered) (-4).dp else 0.dp, spring(0.6f, Spring.StiffnessMedium), label = "lift")
    val tilt by animateFloatAsState(if (hovered) 0f else 3f, spring(0.7f, Spring.StiffnessLow), label = "tilt")
    val shape = RoundedCornerShape(26.dp)
    Box(modifier.padding(bottom = 4.dp)) {
        // neeche ki moti patti = 3D motai
        Box(Modifier.matchParentSize().offset(y = 4.dp).background(Brand.Indigo, shape))
        Row(
            Modifier.fillMaxWidth().offset(y = lift).graphicsLayer { rotationX = tilt; cameraDistance = 18f * density }
                .shadow(16.dp, shape, ambientColor = Brand.Magenta, spotColor = Brand.Violet).clip(shape).background(brush)
                .hoverable(src).clickable(interactionSource = src, indication = null, enabled = enabled, onClick = onClick),
            verticalAlignment = Alignment.CenterVertically,
        ) { Box {
            CardSparkle(Modifier.matchParentSize())
            Row(Modifier.fillMaxWidth().padding(22.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            Box(Modifier.size(64.dp).background(Color.White, CircleShape), contentAlignment = Alignment.Center) {
                Text(number, fontSize = 32.sp, fontWeight = FontWeight.Black, color = Brand.Violet)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(tag.uppercase(), color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelMedium, letterSpacing = 2.sp)
                Text("$emoji  $title", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                Text(desc, color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.bodyMedium)
            }
            Box(Modifier.size(46.dp).background(Color.White.copy(alpha = 0.25f), CircleShape), contentAlignment = Alignment.Center) {
                Text("→", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Black)
            }
            }
        } }
    }
}

private fun Modifier.clip(shape: androidx.compose.ui.graphics.Shape) = this.then(Modifier.graphicsLayer { clip = true; this.shape = shape })

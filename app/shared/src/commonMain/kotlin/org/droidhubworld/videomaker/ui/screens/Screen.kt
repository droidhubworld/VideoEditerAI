package org.droidhubworld.videomaker.ui.screens

import org.droidhubworld.videomaker.ui.components.*
import org.droidhubworld.videomaker.ui.state.*
import org.droidhubworld.videomaker.ui.screens.*

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import org.droidhubworld.videomaker.engine.Engine
import org.droidhubworld.videomaker.engine.Project
import org.droidhubworld.videomaker.i18n.*
import org.droidhubworld.videomaker.model.CheckResult
import org.droidhubworld.videomaker.model.allRequiredOk

enum class Screen { Setup, Check, Home, Project, Keywords, Text2Reel, BestClips, Editor, MakeReel, Autocut, Settings, Clips, Timeline }

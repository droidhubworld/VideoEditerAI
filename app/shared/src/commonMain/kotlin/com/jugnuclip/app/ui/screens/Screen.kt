package com.jugnuclip.app.ui.screens

import com.jugnuclip.app.ui.components.*
import com.jugnuclip.app.ui.state.*
import com.jugnuclip.app.ui.screens.*

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.jugnuclip.app.engine.Engine
import com.jugnuclip.app.engine.Project
import com.jugnuclip.app.i18n.*
import com.jugnuclip.app.model.CheckResult
import com.jugnuclip.app.model.allRequiredOk

enum class Screen { Setup, Check, Home, Project, Keywords, Text2Reel, BestClips, Editor, MakeReel, Autocut, SaveAudio, Settings, Clips, Timeline, Tools }

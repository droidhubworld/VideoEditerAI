package com.jugnuclip.app.ui.components

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.jugnuclip.app.i18n.LocalStrings
import org.droidhubworld.timeline.ui.CloseCircle

/*
 * Pakka niyam (user, 28 disambar): phone par dialog me ✕ ka icon nahi; band karne ka button neeche daayen, naam ke saath.
 * Har dialog me upar `DialogX` aur neeche ke buttonon me `DialogCancel` lagao. Desktop abhi pehle jaisa (✕ upar).
 */

@Composable
fun DialogX(onClose: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) { if (!isPhone) CloseCircle(onClose, modifier, enabled) }

/** `text` khali = "Cancel"; sirf dikhane wale dialog me "Close" do. */
@Composable
fun DialogCancel(onClose: () -> Unit, text: String = LocalStrings.current.cancel, enabled: Boolean = true) { if (isPhone) TextButton(onClose, enabled = enabled) { Text(text) } }

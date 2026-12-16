package org.droidhubworld.videomaker.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.input.VisualTransformation

/**
 * Sab edit field isi se: Desktop par wahi purana Material field (label kinare par).
 * Phone par label field ke OOPAR chhote text me aata hai, kyunki kinare wale label ke peeche rangeen peeche ka dabba dikhta tha.
 * Call karne wali file `import ...ui.components.OutlinedTextField` kar de to purane sab call bina badlav ke yahin aate hain.
 */
@Composable
fun OutlinedTextField(
    value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier,
    label: (@Composable () -> Unit)? = null, placeholder: (@Composable () -> Unit)? = null, singleLine: Boolean = false,
    isError: Boolean = false, supportingText: (@Composable () -> Unit)? = null, visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default, keyboardActions: KeyboardActions = KeyboardActions.Default,
    shape: Shape = OutlinedTextFieldDefaults.shape, colors: TextFieldColors = OutlinedTextFieldDefaults.colors(),
) {
    if (!isPhone || label == null) {
        androidx.compose.material3.OutlinedTextField(
            value, onValueChange, modifier, label = label, placeholder = placeholder, singleLine = singleLine, isError = isError, supportingText = supportingText,
            visualTransformation = visualTransformation, keyboardOptions = keyboardOptions, keyboardActions = keyboardActions, shape = shape, colors = colors,
        )
        return
    }
    // Kai line wala (paste) field: uski min-unchai field par hi lage; ek line wala: poora modifier (jaise weight) bahar ke Column par
    Column(if (singleLine) modifier else Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        ProvideTextStyle(MaterialTheme.typography.labelLarge) { label() }
        androidx.compose.material3.OutlinedTextField(
            value, onValueChange, if (singleLine) Modifier.fillMaxWidth() else modifier, placeholder = placeholder, singleLine = singleLine, isError = isError, supportingText = supportingText,
            visualTransformation = visualTransformation, keyboardOptions = keyboardOptions, keyboardActions = keyboardActions, shape = shape, colors = colors,
        )
    }
}



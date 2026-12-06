package com.casaceram.fournisseurs.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.casaceram.fournisseurs.ui.theme.Amber300
import com.casaceram.fournisseurs.ui.theme.Amber950
import com.casaceram.fournisseurs.ui.theme.Cyan400
import com.casaceram.fournisseurs.ui.theme.Navy900
import com.casaceram.fournisseurs.ui.theme.NumericTextStyle
import com.casaceram.fournisseurs.ui.theme.OnDark
import com.casaceram.fournisseurs.ui.theme.Rose400
import com.casaceram.fournisseurs.ui.theme.Rose500
import com.casaceram.fournisseurs.ui.theme.Rose950
import com.casaceram.fournisseurs.ui.theme.Slate100
import com.casaceram.fournisseurs.ui.theme.Slate400
import com.casaceram.fournisseurs.ui.theme.Slate700
import com.casaceram.fournisseurs.ui.theme.Slate800
import com.casaceram.fournisseurs.ui.theme.Slate850
import kotlin.math.roundToLong

fun applyKeypadInput(current: String, key: String, isPristine: Boolean): Pair<String, Boolean> {
    return when (key) {
        "C" -> "0" to true
        "BS" -> {
            val next = if (current.length <= 1) "0" else current.dropLast(1)
            next to (next == "0")
        }
        "000" -> {
            val base = if (isPristine || current == "0") "" else current
            if (base.isEmpty()) "0" to true else (base + "000").take(11) to false
        }
        else -> {
            val base = if (isPristine || current == "0") "" else current
            (base + key).take(11) to false
        }
    }
}

fun applyQuickDelta(current: String, delta: Double): String {
    val cur = current.toDoubleOrNull() ?: 0.0
    val next = (cur + delta).coerceAtLeast(0.0).roundToLong()
    return next.toString()
}

@Composable
fun ClearableTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onFocusGained: (() -> Unit)? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        placeholder = placeholder,
        leadingIcon = leadingIcon,
        trailingIcon = if (value.isNotEmpty()) {
            {
                IconButton(
                    onClick = { onValueChange("") },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Default.Clear, contentDescription = "Effacer", tint = Rose400, modifier = Modifier.size(18.dp))
                }
            }
        } else null,
        singleLine = singleLine,
        keyboardOptions = keyboardOptions,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = Slate100, fontWeight = FontWeight.SemiBold),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Cyan400,
            unfocusedBorderColor = Slate700,
            focusedContainerColor = Slate850,
            unfocusedContainerColor = Slate850,
            focusedLabelColor = Cyan400,
            unfocusedLabelColor = Slate400,
            cursorColor = Cyan400,
            focusedTextColor = Slate100,
            unfocusedTextColor = Slate100,
            focusedPlaceholderColor = Slate400,
            unfocusedPlaceholderColor = Slate400
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.onFocusChanged { if (it.isFocused) onFocusGained?.invoke() }
    )
}

@Composable
fun NumericDisplayBox(
    label: String,
    value: String,
    isActive: Boolean,
    accentColor: Color,
    onSelect: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable(onClick = onSelect),
        shape = RoundedCornerShape(12.dp),
        color = if (isActive) Navy900 else Slate850,
        border = BorderStroke(if (isActive) 2.dp else 1.dp, if (isActive) accentColor else Slate700)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = Slate400, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = "${value.ifBlank { "0" }} DA",
                    style = NumericTextStyle.copy(fontSize = 18.sp),
                    color = Slate100,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (value.isNotEmpty() && value != "0") {
                IconButton(onClick = onClear, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Clear, contentDescription = "Effacer montant", tint = Rose400, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
fun AmountNumericKeypad(
    onKeyPress: (String) -> Unit,
    onQuickDelta: (Double) -> Unit,
    quickChips: List<Pair<String, Double>> = listOf("+5 000" to 5000.0, "+20 000" to 20000.0, "+50 000" to 50000.0)
) {
    val haptic = LocalHapticFeedback.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            quickChips.forEach { (label, delta) ->
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onQuickDelta(delta)
                    },
                    modifier = Modifier.weight(1f).height(38.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = Amber950,
                    border = BorderStroke(1.dp, Amber300.copy(alpha = 0.55f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(label, style = MaterialTheme.typography.labelMedium, color = Amber300, fontWeight = FontWeight.Black)
                    }
                }
            }
        }
        val rows = listOf(
            listOf("7", "8", "9"),
            listOf("4", "5", "6"),
            listOf("1", "2", "3"),
            listOf("C", "0", "BS")
        )
        rows.forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { key ->
                    val isClear = key == "C"
                    val isBs = key == "BS"
                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onKeyPress(key)
                        },
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = when {
                                isClear -> Rose950
                                isBs -> Navy900
                                else -> Slate850
                            },
                            contentColor = when {
                                isClear -> Rose400
                                else -> OnDark
                            }
                        ),
                        border = BorderStroke(1.dp, if (isClear) Rose500.copy(alpha = 0.5f) else Slate800),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        if (isBs) {
                            Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Effacer chiffre", modifier = Modifier.size(20.dp))
                        } else {
                            Text(key, style = NumericTextStyle.copy(fontSize = 18.sp), fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }
    }
}

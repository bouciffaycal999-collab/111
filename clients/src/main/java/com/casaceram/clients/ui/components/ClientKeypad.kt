package com.casaceram.clients.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.casaceram.clients.data.formatDa
import com.casaceram.clients.ui.theme.Coral400
import com.casaceram.clients.ui.theme.Coral950
import com.casaceram.clients.ui.theme.GoldBanner
import com.casaceram.clients.ui.theme.NumericTextStyle
import com.casaceram.clients.ui.theme.OnDark
import com.casaceram.clients.ui.theme.Sky300
import com.casaceram.clients.ui.theme.TealBorder
import com.casaceram.clients.ui.theme.TealCard
import com.casaceram.clients.ui.theme.TealDeep950
import com.casaceram.clients.ui.theme.TealElevated
import com.casaceram.clients.ui.theme.TextMuted
import com.casaceram.clients.ui.theme.TextPrimary
import kotlin.math.roundToLong

@Composable
fun ClientTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onFocusGained: (() -> Unit)? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.onFocusChanged { if (it.isFocused) onFocusGained?.invoke() },
        label = label,
        placeholder = placeholder,
        leadingIcon = leadingIcon,
        trailingIcon = if (value.isNotEmpty()) {
            {
                IconButton(onClick = { onValueChange("") }, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Effacer", tint = TextMuted, modifier = Modifier.size(16.dp))
                }
            }
        } else null,
        singleLine = singleLine,
        keyboardOptions = keyboardOptions,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = GoldBanner,
            unfocusedBorderColor = TealBorder,
            focusedContainerColor = TealDeep950,
            unfocusedContainerColor = TealDeep950,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
            focusedLabelColor = GoldBanner,
            unfocusedLabelColor = TextMuted,
            cursorColor = GoldBanner
        )
    )
}

@Composable
fun ClientNumericBox(
    label: String,
    value: String,
    isActive: Boolean,
    accentColor: Color,
    onSelect: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val parsed = value.toDoubleOrNull() ?: 0.0
    Surface(
        onClick = onSelect,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = if (isActive) TealDeep950 else TealCard,
        border = BorderStroke(if (isActive) 2.dp else 1.dp, if (isActive) accentColor else TealBorder)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = if (isActive) accentColor else TextMuted, fontWeight = FontWeight.Bold)
                Text(
                    text = formatDa(parsed),
                    style = NumericTextStyle.copy(fontSize = 18.sp),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (parsed > 0.0) {
                IconButton(onClick = onClear, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Réinitialiser", tint = Coral400, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

fun applyClientKeypad(current: String, key: String, isPristine: Boolean): Pair<String, Boolean> {
    val clean = current.filter { it.isDigit() }
    return when (key) {
        "C" -> "0" to true
        "BS" -> {
            val next = if (clean.length <= 1) "0" else clean.dropLast(1)
            next to (next == "0")
        }
        "000" -> {
            if (isPristine || clean == "0" || clean.isEmpty()) "0" to true
            else (clean + "000").take(11) to false
        }
        else -> {
            val next = if (isPristine || clean == "0") key else (clean + key).take(11)
            next to false
        }
    }
}

fun applyClientQuickDelta(current: String, delta: Long): String {
    val base = current.toDoubleOrNull()?.roundToLong() ?: 0L
    return (base + delta).coerceAtLeast(0L).toString()
}

@Composable
fun ClientAmountKeypad(
    onKeyPress: (String) -> Unit,
    onQuickDelta: (Long) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(1_000L to "+1k", 5_000L to "+5k", 10_000L to "+10k", 50_000L to "+50k").forEach { (delta, label) ->
                Button(
                    onClick = { onQuickDelta(delta) },
                    modifier = Modifier.weight(1f).height(38.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TealElevated, contentColor = Sky300),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Black)
                }
            }
        }
        val rows = listOf(
            listOf("7", "8", "9"),
            listOf("4", "5", "6"),
            listOf("1", "2", "3"),
            listOf("000", "0", "BS")
        )
        rows.forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { key ->
                    val isBs = key == "BS"
                    Button(
                        onClick = { onKeyPress(key) },
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(11.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isBs) Coral950 else TealCard,
                            contentColor = if (isBs) Coral400 else OnDark
                        ),
                        border = BorderStroke(1.dp, TealBorder),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        if (isBs) {
                            Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Effacer", modifier = Modifier.size(19.dp))
                        } else {
                            Text(key, style = NumericTextStyle.copy(fontSize = 18.sp))
                        }
                    }
                }
            }
        }
    }
}

// Casaceram POS
package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Lock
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import android.content.res.Configuration
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.PlatformTextInputInterceptor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.awaitCancellation
import com.example.ui.theme.Amber300
import com.example.ui.theme.Amber400
import com.example.ui.theme.Amber500
import com.example.ui.theme.Amber950
import com.example.ui.theme.Cyan300
import com.example.ui.theme.Cyan400
import com.example.ui.theme.Cyan500
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Indigo400
import com.example.ui.theme.Indigo500
import com.example.ui.theme.Indigo950
import com.example.ui.theme.Navy950
import com.example.ui.theme.OnDark
import com.example.ui.theme.OnGold
import com.example.ui.theme.Rose300
import com.example.ui.theme.Rose500
import com.example.ui.theme.Rose950
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate850
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950

/**
 * Ensures any text OutlinedTextField immediately dismisses the in-app numeric keypad
 * when gaining focus so the Android IME and app keypad are never shown together.
 */
@Composable
fun Modifier.dismissKeypadOnTextFocus(onDismissKeypad: () -> Unit): Modifier {
    return this.onFocusChanged { state ->
        if (state.isFocused) {
            onDismissKeypad()
        }
    }
}

/**
 * Phone-friendly OutlinedTextField with instant clear button (✕),
 * optional auto-clear of placeholder defaults on focus, and crisp Showroom Porcelain styling.
 */
@Composable
fun ClearableOutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: @Composable (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    placeholder: @Composable (() -> Unit)? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 4,
    autoClearValues: Set<String> = emptySet(),
    onDismissKeypad: (() -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    readOnly: Boolean = false
) {
    val isNumericField = keyboardOptions.keyboardType == KeyboardType.Number ||
        keyboardOptions.keyboardType == KeyboardType.Decimal ||
        keyboardOptions.keyboardType == KeyboardType.NumberPassword
    var didAutoClearThisFocus by remember { mutableStateOf(false) }
    var previousValueOnFocus by remember { mutableStateOf("") }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        placeholder = placeholder,
        leadingIcon = leadingIcon,
        trailingIcon = if (!readOnly && value.isNotEmpty()) {
            {
                IconButton(
                    onClick = { onValueChange("") },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = "Effacer le texte",
                        tint = Rose500,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        } else null,
        singleLine = singleLine,
        maxLines = maxLines,
        readOnly = readOnly,
        keyboardOptions = keyboardOptions,
        textStyle = MaterialTheme.typography.bodyLarge.copy(
            color = Slate100,
            fontWeight = FontWeight.SemiBold
        ),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Cyan400,
            unfocusedBorderColor = Slate700,
            focusedContainerColor = Slate900,
            unfocusedContainerColor = Slate850.copy(alpha = 0.7f),
            focusedTextColor = Slate100,
            unfocusedTextColor = Slate100,
            focusedLabelColor = Cyan300,
            unfocusedLabelColor = Slate400,
            cursorColor = Cyan400
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.onFocusChanged { state ->
            if (state.isFocused) {
                onDismissKeypad?.invoke()
                if (!didAutoClearThisFocus && !readOnly) {
                    val shouldClear = (isNumericField && value.isNotBlank()) ||
                        autoClearValues.any { it.equals(value.trim(), ignoreCase = true) }
                    if (shouldClear) {
                        previousValueOnFocus = value
                        didAutoClearThisFocus = true
                        onValueChange("")
                    }
                }
            } else {
                if (didAutoClearThisFocus && value.isBlank() && isNumericField && previousValueOnFocus.isNotBlank()) {
                    onValueChange(previousValueOnFocus)
                }
                didAutoClearThisFocus = false
                previousValueOnFocus = ""
            }
        }
    )
}

/**
 * Luminous Jewel-Tinted Non-IME clickable numeric field with active dot badge & tactile porcelain depth.
 * Uses Surface + Row + Text (never TextField/BasicTextField), so Android's system
 * soft keyboard NEVER pops up when tapping a numeric field.
 */
@Composable
fun NumericDisplayField(
    label: String,
    value: String,
    isActive: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
    suffix: String = "",
    placeholder: String = "0",
    accentColor: Color = Cyan400,
    onClear: (() -> Unit)? = null,
    enabled: Boolean = true,
    compact: Boolean = false,
    testTag: String = "numeric_field"
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val haptics = LocalHapticFeedback.current
    val effectiveActive = isActive && enabled
    val activeSurfaceTint = remember(accentColor) {
        accentColor.copy(alpha = 0.11f).compositeOver(Slate900)
    }
    val inactiveSurfaceTint = remember(accentColor) {
        accentColor.copy(alpha = 0.04f).compositeOver(Slate900)
    }
    val bgColor by animateColorAsState(
        targetValue = when {
            !enabled -> Slate850
            effectiveActive -> activeSurfaceTint
            else -> inactiveSurfaceTint
        },
        label = "numeric_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            !enabled -> Slate800
            effectiveActive -> accentColor
            else -> accentColor.copy(alpha = 0.28f)
        },
        label = "numeric_border"
    )

    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = enabled) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                focusManager.clearFocus(force = true)
                keyboardController?.hide()
                onSelect()
            }
            .testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(
            width = if (effectiveActive) 2.2.dp else 1.2.dp,
            color = borderColor
        ),
        shadowElevation = if (effectiveActive) 5.dp else 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 9.dp else 13.dp, vertical = if (compact) 5.dp else 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (effectiveActive) 8.dp else 6.dp)
                            .clip(CircleShape)
                            .background(if (enabled) accentColor else Slate400)
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (effectiveActive) accentColor else Slate400,
                        fontWeight = if (effectiveActive) FontWeight.Black else FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!enabled) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Verrouillé",
                        tint = Slate400,
                        modifier = Modifier.size(15.dp)
                    )
                } else if (effectiveActive && value.isNotEmpty() && onClear != null) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = "Effacer",
                        tint = Rose500,
                        modifier = Modifier
                            .size(18.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onClear() }
                    )
                }
            }
            Spacer(modifier = Modifier.height(if (compact) 1.dp else 4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = value.ifEmpty { placeholder },
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = if (compact) 17.sp else 22.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.2.sp
                    ),
                    color = if (value.isEmpty()) Slate400 else Slate100,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (suffix.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (effectiveActive) accentColor else accentColor.copy(alpha = 0.14f)
                    ) {
                        val activeSuffixFg = if (accentColor == Emerald500 || accentColor == Rose500) OnDark else OnGold
                        Text(
                            text = suffix,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (effectiveActive) activeSuffixFg else accentColor,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Pure helper to edit a numeric input buffer via the in-app keypad.
 * Uses overwrite-on-first-digit when pristine == true so replacing a default value is instant.
 */
fun applyKeypadInput(
    current: String,
    key: String,
    allowDecimal: Boolean,
    isPristine: Boolean
): Pair<String, Boolean> {
    return when (key) {
        "C" -> "" to false
        "⌫" -> {
            if (isPristine || current.isEmpty()) "" to false
            else current.dropLast(1) to false
        }
        "." -> {
            if (!allowDecimal) return current to false
            if (isPristine) "0." to false
            else if (current.contains('.')) current to false
            else if (current.isEmpty()) "0." to false
            else "$current." to false
        }
        else -> {
            val base = if (isPristine) "" else current
            if (base == "0" && key == "0") "0" to false
            else if (base == "0" && key != ".") key to false
            else {
                val candidate = "$base$key"
                val parts = candidate.split('.')
                if (parts.size == 2 && parts[1].length > 2) current to false
                else if (candidate.length > 10) current to false
                else candidate to false
            }
        }
    }
}

fun applyKeypadQuickDelta(
    current: String,
    delta: Double,
    allowDecimal: Boolean
): String {
    val parsed = current.toDoubleOrNull() ?: 0.0
    val next = (parsed + delta).coerceAtLeast(0.0)
    return if (!allowDecimal) {
        next.toInt().toString()
    } else {
        val rounded = kotlin.math.round(next * 100.0) / 100.0
        if (rounded % 1.0 == 0.0) rounded.toInt().toString() else rounded.toString()
    }
}

@Composable
fun NonImeNumericKeypad(
    onKeyPress: (String) -> Unit,
    onValidate: (() -> Unit)? = null,
    allowDecimal: Boolean = true,
    quickChips: List<Pair<String, Double>> = emptyList(),
    onQuickDelta: ((Double) -> Unit)? = null,
    validateLabel: String = "Valider",
    accentColor: Color = Cyan500,
    compact: Boolean = false,
    ultraCompact: Boolean = false,
    tinyCompact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val validateForeground = if (accentColor == Emerald500 || accentColor == Rose500) OnDark else OnGold

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .testTag("in_app_numeric_keypad")
    ) {
        val isNarrow = maxWidth < 360.dp
        val keyHeight = when {
            tinyCompact -> 25.dp
            ultraCompact -> 32.dp
            compact && isNarrow -> 35.dp
            compact -> 37.dp
            isNarrow -> 48.dp
            else -> 52.dp
        }
        val chipHeight = when {
            tinyCompact -> 20.dp
            ultraCompact -> 24.dp
            compact -> 27.dp
            isNarrow -> 36.dp
            else -> 38.dp
        }
        val keySpacing = when {
            tinyCompact -> 2.dp
            ultraCompact -> 3.dp
            compact -> 4.dp
            isNarrow -> 6.dp
            else -> 8.dp
        }
        val outerPadding = when {
            ultraCompact -> 4.dp
            compact -> 6.dp
            isNarrow -> 9.dp
            else -> 11.dp
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(if (ultraCompact || compact) 18.dp else 22.dp),
            color = Slate850,
            border = BorderStroke(1.2.dp, Slate800),
            shadowElevation = 4.dp
        ) {
            Column(
                modifier = Modifier
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Slate900.copy(alpha = 0.65f),
                                Slate850
                            )
                        )
                    )
                    .padding(outerPadding),
                verticalArrangement = Arrangement.spacedBy(keySpacing)
            ) {
                if (quickChips.isNotEmpty() && onQuickDelta != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(keySpacing)
                    ) {
                        quickChips.forEach { (label, delta) ->
                            val isNeg = delta < 0
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(chipHeight)
                                    .clip(RoundedCornerShape(11.dp))
                                    .clickable {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onQuickDelta(delta)
                                    }
                                    .testTag("keypad_chip_${label.replace("+", "plus_")}"),
                                shape = RoundedCornerShape(11.dp),
                                color = if (isNeg) Rose950 else Indigo950,
                                border = BorderStroke(
                                    1.2.dp,
                                    if (isNeg) Rose500.copy(alpha = 0.45f) else Indigo500.copy(alpha = 0.45f)
                                ),
                                shadowElevation = 1.dp
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isNeg) Rose300 else Indigo400,
                                        fontWeight = FontWeight.Black,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                val rows = listOf(
                    listOf("7", "8", "9", "⌫"),
                    listOf("4", "5", "6", "C"),
                    listOf("1", "2", "3", if (allowDecimal) "." else "00"),
                    listOf("0", if (onValidate != null) "VALIDATE" else "00")
                )

                rows.forEachIndexed { rowIdx, keys ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(keySpacing)
                    ) {
                        if (rowIdx < 3) {
                            keys.forEach { key ->
                                val isAction = key == "⌫" || key == "C"
                                KeypadKeyButton(
                                    key = key,
                                    isAction = isAction,
                                    keyHeight = keyHeight,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onKeyPress(key)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        } else {
                            KeypadKeyButton(
                                key = "0",
                                isAction = false,
                                keyHeight = keyHeight,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onKeyPress("0")
                                },
                                modifier = Modifier.weight(1f)
                            )
                            if (onValidate != null) {
                                Button(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onValidate()
                                    },
                                    modifier = Modifier
                                        .weight(3f)
                                        .height(keyHeight)
                                        .testTag("keypad_validate_btn"),
                                    shape = RoundedCornerShape(15.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accentColor,
                                        contentColor = validateForeground
                                    ),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = validateLabel,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = validateLabel,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Black,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            } else {
                                KeypadKeyButton(
                                    key = "00",
                                    isAction = false,
                                    keyHeight = keyHeight,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onKeyPress("0")
                                        onKeyPress("0")
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.weight(2f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KeypadKeyButton(
    key: String,
    isAction: Boolean,
    keyHeight: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = when (key) {
        "C" -> Rose950
        "⌫" -> Amber950
        ".", "00" -> Indigo950
        else -> Slate900
    }
    val fg = when (key) {
        "C" -> Rose300
        "⌫" -> Amber300
        ".", "00" -> Indigo400
        else -> Slate100
    }
    val borderColor = when (key) {
        "C" -> Rose500.copy(alpha = 0.65f)
        "⌫" -> Amber500.copy(alpha = 0.65f)
        ".", "00" -> Indigo500.copy(alpha = 0.5f)
        else -> Slate700
    }

    val isSlim = keyHeight < 46.dp
    val cornerRadius = if (isSlim) 11.dp else 15.dp
    Surface(
        modifier = modifier
            .height(keyHeight)
            .let { if (!isSlim) it.minimumInteractiveComponentSize() else it }
            .clip(RoundedCornerShape(cornerRadius))
            .clickable(onClick = onClick)
            .testTag("keypad_key_$key"),
        shape = RoundedCornerShape(cornerRadius),
        color = bg,
        border = BorderStroke(1.2.dp, borderColor),
        shadowElevation = 2.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (key == "⌫") {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                    contentDescription = "Effacer",
                    tint = fg,
                    modifier = Modifier.size(if (isSlim) 18.dp else 21.dp)
                )
            } else {
                Text(
                    text = key,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = when {
                            isSlim && isAction -> 14.sp
                            isSlim -> 17.sp
                            isAction -> 16.sp
                            else -> 21.sp
                        },
                        fontWeight = FontWeight.Black
                    ),
                    color = fg
                )
            }
        }
    }
}

/**
 * Intercepts Android platform soft-keyboard (IME) requests inside forms that use CERALUX's
 * integrated in-app numeric & alphanumeric keypads so the OS keyboard never pops up over the UI.
 * Keeps `readOnly = false` on TextFields so Compose accessibility & Robolectric test actions continue working.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun SuppressSystemSoftKeyboard(
    suppress: Boolean = true,
    content: @Composable () -> Unit
) {
    val configuration = LocalConfiguration.current
    val hasActiveHardwareKeyboard =
        configuration.keyboard == Configuration.KEYBOARD_QWERTY &&
            configuration.hardKeyboardHidden == Configuration.HARDKEYBOARDHIDDEN_NO
    if (!suppress || hasActiveHardwareKeyboard) {
        content()
        return
    }
    val interceptor = remember {
        PlatformTextInputInterceptor { _, _ ->
            awaitCancellation()
        }
    }
    InterceptPlatformTextInput(
        interceptor = interceptor,
        content = content
    )
}

fun applyAlphanumericKeypadInput(
    current: String,
    key: String,
    isPristine: Boolean,
    uppercase: Boolean = true
): Pair<String, Boolean> {
    return when (key) {
        "EFF" -> "" to false
        "⌫" -> if (isPristine) "" to false else current.dropLast(1) to false
        "ESPACE" -> {
            val base = if (isPristine) "" else current
            "$base " to false
        }
        else -> {
            val base = if (isPristine) "" else current
            val ch = if (uppercase) key else key.lowercase()
            "$base$ch" to false
        }
    }
}

/**
 * Clean, legible in-app AZERTY alphanumeric + digits + comma/dot keyboard.
 * Strictly zero emojis or distracting symbols.
 */
@Composable
fun NonImeAlphanumericKeypad(
    onKeyPress: (String) -> Unit,
    onClear: () -> Unit = { onKeyPress("EFF") },
    onValidate: (() -> Unit)? = null,
    validateLabel: String = "OK",
    accentColor: Color = Cyan500,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    var uppercase by remember { mutableStateOf(true) }

    val digitRow = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
    val row1 = listOf("A", "Z", "E", "R", "T", "Y", "U", "I", "O", "P")
    val row2 = listOf("Q", "S", "D", "F", "G", "H", "J", "K", "L", "M")
    val row3 = listOf("W", "X", "C", "V", "B", "N", ",", ".")

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("alpha_keypad_root"),
        shape = RoundedCornerShape(18.dp),
        color = Navy950,
        border = BorderStroke(1.2.dp, Slate800),
        shadowElevation = 6.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // Row 0: Digits 1-0
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                digitRow.forEach { d ->
                    AlphaKeyButton(
                        label = d,
                        bg = Slate850,
                        fg = Cyan300,
                        border = Slate700,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onKeyPress(d)
                        },
                        modifier = Modifier.weight(1f),
                        testTag = "alpha_key_$d"
                    )
                }
            }

            // Row 1: AZERTYUIOP
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                row1.forEach { ch ->
                    val display = if (uppercase) ch else ch.lowercase()
                    AlphaKeyButton(
                        label = display,
                        bg = Slate900,
                        fg = Slate100,
                        border = Slate700,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onKeyPress(display)
                        },
                        modifier = Modifier.weight(1f),
                        testTag = "alpha_key_$ch"
                    )
                }
            }

            // Row 2: QSDFGHJKLM
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                row2.forEach { ch ->
                    val display = if (uppercase) ch else ch.lowercase()
                    AlphaKeyButton(
                        label = display,
                        bg = Slate900,
                        fg = Slate100,
                        border = Slate700,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onKeyPress(display)
                        },
                        modifier = Modifier.weight(1f),
                        testTag = "alpha_key_$ch"
                    )
                }
            }

            // Row 3: MAJ + WXCVBN , . + Backspace
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AlphaKeyButton(
                    label = if (uppercase) "MAJ" else "min",
                    bg = if (uppercase) Indigo950 else Slate850,
                    fg = if (uppercase) Indigo400 else Slate400,
                    border = if (uppercase) Indigo500 else Slate700,
                    fontSize = 11.sp,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        uppercase = !uppercase
                    },
                    modifier = Modifier.weight(1.25f),
                    testTag = "alpha_key_SHIFT"
                )
                row3.forEach { ch ->
                    val display = if (uppercase && ch.length == 1 && ch[0].isLetter()) ch else ch.lowercase()
                    AlphaKeyButton(
                        label = display,
                        bg = if (ch == "," || ch == ".") Indigo950 else Slate900,
                        fg = if (ch == "," || ch == ".") Indigo400 else Slate100,
                        border = Slate700,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onKeyPress(display)
                        },
                        modifier = Modifier.weight(1f),
                        testTag = "alpha_key_$ch"
                    )
                }
                AlphaKeyButton(
                    label = "⌫",
                    bg = Amber950,
                    fg = Amber300,
                    border = Amber500.copy(alpha = 0.7f),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onKeyPress("⌫")
                    },
                    modifier = Modifier.weight(1.35f),
                    isBackspace = true,
                    testTag = "alpha_key_BACK"
                )
            }

            // Row 4: EFF + / + - + ESPACE + OK
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AlphaKeyButton(
                    label = "EFF",
                    bg = Rose950,
                    fg = Rose300,
                    border = Rose500.copy(alpha = 0.65f),
                    fontSize = 11.sp,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClear()
                    },
                    modifier = Modifier.weight(1.2f),
                    testTag = "alpha_key_CLEAR"
                )
                AlphaKeyButton(
                    label = "/",
                    bg = Indigo950,
                    fg = Indigo400,
                    border = Slate700,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onKeyPress("/")
                    },
                    modifier = Modifier.weight(0.9f),
                    testTag = "alpha_key_SLASH"
                )
                AlphaKeyButton(
                    label = "-",
                    bg = Indigo950,
                    fg = Indigo400,
                    border = Slate700,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onKeyPress("-")
                    },
                    modifier = Modifier.weight(0.9f),
                    testTag = "alpha_key_DASH"
                )
                AlphaKeyButton(
                    label = "ESPACE",
                    bg = Slate850,
                    fg = Slate100,
                    border = Slate700,
                    fontSize = 12.sp,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onKeyPress("ESPACE")
                    },
                    modifier = Modifier.weight(2.8f),
                    testTag = "alpha_key_SPACE"
                )
                if (onValidate != null) {
                    Button(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onValidate()
                        },
                        modifier = Modifier
                            .weight(1.7f)
                            .height(44.dp)
                            .testTag("alpha_key_OK"),
                        shape = RoundedCornerShape(11.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentColor,
                            contentColor = if (accentColor == Emerald500) OnDark else OnGold
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = validateLabel, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(validateLabel, fontWeight = FontWeight.Black, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun AlphaKeyButton(
    label: String,
    bg: Color,
    fg: Color,
    border: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fontSize: androidx.compose.ui.unit.TextUnit = 15.sp,
    isBackspace: Boolean = false,
    testTag: String
) {
    Surface(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(10.dp),
        color = bg,
        border = BorderStroke(1.dp, border),
        shadowElevation = 2.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (isBackspace) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                    contentDescription = "Effacer caractère",
                    tint = fg,
                    modifier = Modifier.size(18.dp)
                )
            } else {
                Text(
                    text = label,
                    color = fg,
                    fontWeight = FontWeight.Black,
                    fontSize = fontSize,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

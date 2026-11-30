package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.POS_ACCESSORY_FILTER_OPTIONS
import com.example.data.model.formatFinitionChipLabel
import com.example.data.model.normalizeDimensionKey
import com.example.data.model.normalizeSearchText
import com.example.ui.theme.Amber300
import com.example.ui.theme.Amber500
import com.example.ui.theme.Amber950
import com.example.ui.theme.Cyan300
import com.example.ui.theme.Cyan500
import com.example.ui.theme.Cyan950
import com.example.ui.theme.Emerald300
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Emerald950
import com.example.ui.theme.OnDark
import com.example.ui.theme.OnGold
import com.example.ui.theme.Purple300
import com.example.ui.theme.Purple500
import com.example.ui.theme.Purple950
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950
import com.example.ui.theme.Yellow300
import com.example.ui.theme.Yellow500
import com.example.ui.theme.Yellow950
import com.example.ui.theme.dimensionBadgeTheme

private enum class PosDirectFilterCategory {
    FORMAT, USINE, COLOR, FINITION, ACCESSORY
}

/**
 * Practical 1-tap POS Filter Bar for Menu Vente:
 * - Always displays a single clean row of direct category pills:
 *   Format | Usine | Couleur | Finition | Accessoires
 * - Tapping any pill opens a spacious wrapping FlowRow sheet right below ONLY for that category.
 * - Tapping a single-select option applies it immediately and auto-closes the sheet so the
 *   product list stays maximally visible and fast to scan on phones & tablets.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PosCompactBottomFilterDrawer(
    expanded: Boolean = false,
    dimensions: List<String>,
    selectedDimension: String,
    onSelectDimension: (String) -> Unit,
    accessoryOptions: List<String> = POS_ACCESSORY_FILTER_OPTIONS,
    selectedAccessory: String,
    onSelectAccessory: (String) -> Unit,
    usines: List<String>,
    selectedUsine: String,
    onSelectUsine: (String) -> Unit,
    finitions: List<String>,
    selectedFinitions: Set<String>,
    onToggleFinition: (String) -> Unit,
    onClearFinitions: () -> Unit,
    colorOptions: List<String>,
    colorHexMap: Map<String, String>,
    selectedColor: String,
    onSelectColor: (String) -> Unit
) {
    var openCategory by remember { mutableStateOf<PosDirectFilterCategory?>(null) }

    val hasUsines = usines.size > 1
    val hasFinitions = finitions.size > 1
    val hasColors = colorOptions.size > 1

    val activeOpenCategory = when (openCategory) {
        PosDirectFilterCategory.USINE -> if (hasUsines) openCategory else null
        PosDirectFilterCategory.FINITION -> if (hasFinitions) openCategory else null
        PosDirectFilterCategory.COLOR -> if (hasColors) openCategory else null
        else -> openCategory
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pos_compact_filter_drawer"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Direct 1-tap Category Filter Bar (always visible, single tidy row)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DirectCategoryPill(
                label = if (selectedDimension == "Toutes") "Format" else selectedDimension,
                isOpen = activeOpenCategory == PosDirectFilterCategory.FORMAT,
                hasValue = selectedDimension != "Toutes",
                activeBg = Cyan950,
                accent = Cyan500,
                accentText = Cyan300,
                onClick = {
                    openCategory = if (activeOpenCategory == PosDirectFilterCategory.FORMAT) null else PosDirectFilterCategory.FORMAT
                },
                onClear = if (selectedDimension != "Toutes") ({ onSelectDimension("Toutes") }) else null,
                testTag = "pos_filter_tab_format"
            )

            if (hasUsines) {
                DirectCategoryPill(
                    label = if (selectedUsine == "Toutes") "Usine" else selectedUsine,
                    isOpen = activeOpenCategory == PosDirectFilterCategory.USINE,
                    hasValue = selectedUsine != "Toutes",
                    activeBg = Amber950,
                    accent = Amber500,
                    accentText = Amber300,
                    onClick = {
                        openCategory = if (activeOpenCategory == PosDirectFilterCategory.USINE) null else PosDirectFilterCategory.USINE
                    },
                    onClear = if (selectedUsine != "Toutes") ({ onSelectUsine("Toutes") }) else null,
                    testTag = "pos_filter_tab_usine"
                )
            }

            if (hasColors) {
                DirectCategoryPill(
                    label = if (selectedColor == "Toutes") "Couleur" else selectedColor,
                    isOpen = activeOpenCategory == PosDirectFilterCategory.COLOR,
                    hasValue = selectedColor != "Toutes",
                    activeBg = Emerald950,
                    accent = Emerald500,
                    accentText = Emerald300,
                    swatchHex = if (selectedColor != "Toutes") colorHexMap[selectedColor] else null,
                    onClick = {
                        openCategory = if (activeOpenCategory == PosDirectFilterCategory.COLOR) null else PosDirectFilterCategory.COLOR
                    },
                    onClear = if (selectedColor != "Toutes") ({ onSelectColor("Toutes") }) else null,
                    testTag = "pos_filter_tab_color"
                )
            }

            if (hasFinitions) {
                val finLabel = when {
                    selectedFinitions.isEmpty() -> "Finition"
                    selectedFinitions.size == 1 -> formatFinitionChipLabel(selectedFinitions.first()).ifBlank { selectedFinitions.first() }
                    else -> "Finition (${selectedFinitions.size})"
                }
                DirectCategoryPill(
                    label = finLabel,
                    isOpen = activeOpenCategory == PosDirectFilterCategory.FINITION,
                    hasValue = selectedFinitions.isNotEmpty(),
                    activeBg = Purple950,
                    accent = Purple500,
                    accentText = Purple300,
                    onClick = {
                        openCategory = if (activeOpenCategory == PosDirectFilterCategory.FINITION) null else PosDirectFilterCategory.FINITION
                    },
                    onClear = if (selectedFinitions.isNotEmpty()) onClearFinitions else null,
                    testTag = "pos_filter_tab_finition"
                )
            }

            DirectCategoryPill(
                label = if (selectedAccessory == "Tous") "Access." else selectedAccessory,
                isOpen = activeOpenCategory == PosDirectFilterCategory.ACCESSORY,
                hasValue = selectedAccessory != "Tous",
                activeBg = Yellow950,
                accent = Yellow500,
                accentText = Yellow300,
                onClick = {
                    openCategory = if (activeOpenCategory == PosDirectFilterCategory.ACCESSORY) null else PosDirectFilterCategory.ACCESSORY
                },
                onClear = if (selectedAccessory != "Tous") ({ onSelectAccessory("Tous") }) else null,
                testTag = "pos_filter_tab_accessory"
            )
        }

        // Focused wrapping panel ONLY for the tapped category
        AnimatedVisibility(
            visible = activeOpenCategory != null,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            val cat = activeOpenCategory ?: return@AnimatedVisibility
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Slate950,
                border = BorderStroke(
                    1.2.dp,
                    when (cat) {
                        PosDirectFilterCategory.FORMAT -> Cyan500.copy(alpha = 0.7f)
                        PosDirectFilterCategory.USINE -> Amber500.copy(alpha = 0.7f)
                        PosDirectFilterCategory.COLOR -> Emerald500.copy(alpha = 0.7f)
                        PosDirectFilterCategory.FINITION -> Purple500.copy(alpha = 0.7f)
                        PosDirectFilterCategory.ACCESSORY -> Yellow500.copy(alpha = 0.7f)
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when (cat) {
                                PosDirectFilterCategory.FORMAT -> "Choisir un Format"
                                PosDirectFilterCategory.USINE -> "Choisir une Usine"
                                PosDirectFilterCategory.COLOR -> "Choisir une Couleur"
                                PosDirectFilterCategory.FINITION -> "Choisir Finitions (multi-choix)"
                                PosDirectFilterCategory.ACCESSORY -> "Type / Accessoire"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate400,
                            fontWeight = FontWeight.Black
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Slate900,
                            border = BorderStroke(1.dp, Slate800),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { openCategory = null }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = if (cat == PosDirectFilterCategory.FINITION) Icons.Default.Check else Icons.Default.Close,
                                    contentDescription = "Fermer",
                                    tint = Slate200,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (cat == PosDirectFilterCategory.FINITION) "OK" else "Fermer",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Slate200,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        when (cat) {
                            PosDirectFilterCategory.FORMAT -> {
                                dimensions.forEach { opt ->
                                    val isSelected = normalizeDimensionKey(opt) == normalizeDimensionKey(selectedDimension)
                                    val dimTheme = if (opt == "Toutes") null else dimensionBadgeTheme(opt)
                                    CompactOptionChip(
                                        label = opt,
                                        selected = isSelected,
                                        selectedColor = dimTheme?.borderColor ?: Cyan500,
                                        selectedFg = OnDark,
                                        accentTint = dimTheme?.textColor,
                                        onClick = {
                                            val next = if (opt != "Toutes" && isSelected) "Toutes" else opt
                                            onSelectDimension(next)
                                            openCategory = null
                                        },
                                        testTag = "pos_filter_dim_${normalizeSearchText(opt).replace(" ", "_")}"
                                    )
                                }
                            }

                            PosDirectFilterCategory.ACCESSORY -> {
                                accessoryOptions.forEach { opt ->
                                    val isSelected = normalizeSearchText(opt) == normalizeSearchText(selectedAccessory)
                                    CompactOptionChip(
                                        label = opt,
                                        selected = isSelected,
                                        selectedColor = Yellow500,
                                        selectedFg = OnGold,
                                        onClick = {
                                            val next = if (opt != "Tous" && isSelected) "Tous" else opt
                                            onSelectAccessory(next)
                                            openCategory = null
                                        },
                                        testTag = "pos_filter_accessory_${normalizeSearchText(opt).replace(" ", "_")}"
                                    )
                                }
                            }

                            PosDirectFilterCategory.USINE -> {
                                usines.forEach { opt ->
                                    val isSelected = normalizeSearchText(opt) == normalizeSearchText(selectedUsine)
                                    CompactOptionChip(
                                        label = opt,
                                        selected = isSelected,
                                        selectedColor = Amber500,
                                        selectedFg = OnGold,
                                        onClick = {
                                            val next = if (opt != "Toutes" && isSelected) "Toutes" else opt
                                            onSelectUsine(next)
                                            openCategory = null
                                        },
                                        testTag = "pos_filter_usine_${normalizeSearchText(opt).replace(" ", "_")}"
                                    )
                                }
                            }

                            PosDirectFilterCategory.FINITION -> {
                                val normSelectedSet = selectedFinitions.map { normalizeSearchText(it) }.toSet()
                                finitions.forEach { opt ->
                                    val isToutes = opt == "Toutes"
                                    val isSelected = if (isToutes) {
                                        selectedFinitions.isEmpty()
                                    } else {
                                        normalizeSearchText(opt) in normSelectedSet
                                    }
                                    val baseDisplay = if (isToutes) opt else formatFinitionChipLabel(opt).ifBlank {
                                        opt.replaceFirstChar { it.uppercase() }
                                    }
                                    val display = if (!isToutes && isSelected) "✓ $baseDisplay" else baseDisplay
                                    CompactOptionChip(
                                        label = display,
                                        selected = isSelected,
                                        selectedColor = Purple500,
                                        selectedFg = OnDark,
                                        onClick = {
                                            if (isToutes) {
                                                onClearFinitions()
                                                openCategory = null
                                            } else {
                                                onToggleFinition(opt)
                                            }
                                        },
                                        testTag = "pos_filter_finition_${normalizeSearchText(opt).replace(" ", "_")}"
                                    )
                                }
                            }

                            PosDirectFilterCategory.COLOR -> {
                                colorOptions.forEach { opt ->
                                    val isSelected = normalizeSearchText(opt) == normalizeSearchText(selectedColor)
                                    val swatchHex = colorHexMap[opt]
                                    val visualSpec = remember(opt) {
                                        if (opt == "Toutes") null else resolveColorSpecForToken(opt.substringBefore(' '))
                                    }
                                    CompactOptionChip(
                                        label = opt,
                                        selected = isSelected,
                                        selectedColor = visualSpec?.accentBorderColor ?: Emerald500,
                                        selectedFg = if (visualSpec?.key in setOf("blanc", "jaune", "beige", "dore", "creme", "mouchete", "gris")) OnGold else OnDark,
                                        accentTint = if (visualSpec?.key == "noir") Slate100 else visualSpec?.textColor,
                                        colorHex = swatchHex,
                                        onClick = {
                                            val next = if (opt != "Toutes" && isSelected) "Toutes" else opt
                                            onSelectColor(next)
                                            openCategory = null
                                        },
                                        testTag = "pos_filter_color_${normalizeSearchText(opt).replace(" ", "_")}"
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DirectCategoryPill(
    label: String,
    isOpen: Boolean,
    hasValue: Boolean,
    activeBg: Color,
    accent: Color,
    accentText: Color,
    swatchHex: String? = null,
    onClick: () -> Unit,
    onClear: (() -> Unit)? = null,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(11.dp),
        color = when {
            isOpen -> accent
            hasValue -> activeBg
            else -> Slate900
        },
        border = BorderStroke(
            width = if (isOpen || hasValue) 1.4.dp else 1.dp,
            color = if (isOpen || hasValue) accent else Slate800
        ),
        modifier = Modifier
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(11.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (!swatchHex.isNullOrBlank()) {
                val parsed = remember(swatchHex) {
                    runCatching { Color(android.graphics.Color.parseColor(swatchHex)) }.getOrNull()
                }
                if (parsed != null) {
                    Box(
                        modifier = Modifier
                            .size(11.dp)
                            .clip(CircleShape)
                            .background(parsed)
                            .border(1.dp, Color.White.copy(alpha = 0.65f), CircleShape)
                    )
                }
            } else if (hasValue && !isOpen) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = when {
                    isOpen -> if (accent == Yellow500 || accent == Amber500) OnGold else OnDark
                    hasValue -> accentText
                    else -> Slate200
                },
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (onClear != null && !isOpen) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onClear),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Effacer $label",
                        tint = accentText,
                        modifier = Modifier.size(13.dp)
                    )
                }
            } else {
                Icon(
                    imageVector = if (isOpen) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = when {
                        isOpen -> if (accent == Yellow500 || accent == Amber500) OnGold else OnDark
                        hasValue -> accentText
                        else -> Slate400
                    },
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
private fun CompactOptionChip(
    label: String,
    selected: Boolean,
    selectedColor: Color,
    selectedFg: Color,
    accentTint: Color? = null,
    colorHex: String? = null,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) selectedColor else Color(0xFF131E33),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) selectedColor else Color(0xFF283754)
        ),
        modifier = Modifier
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (!colorHex.isNullOrBlank()) {
                val parsedColor = remember(colorHex) {
                    runCatching { Color(android.graphics.Color.parseColor(colorHex)) }.getOrNull()
                }
                if (parsedColor != null) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(parsedColor)
                            .border(1.dp, Color.White.copy(alpha = 0.55f), CircleShape)
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) selectedFg else (accentTint ?: Slate100),
                fontWeight = if (selected) FontWeight.Black else FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

package com.casaceram.depot.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.casaceram.depot.data.AdjustmentCategory
import com.casaceram.depot.data.BonAchat
import com.casaceram.depot.data.CaisseAdjustment
import com.casaceram.depot.data.DateKeyUtils
import com.casaceram.depot.data.DeliveryStatus
import com.casaceram.depot.data.StoreInfo
import com.casaceram.depot.data.formatDa
import com.casaceram.depot.ui.DepotUiState
import com.casaceram.depot.ui.components.BonPhotoThumbnail
import com.casaceram.depot.ui.components.showDatePicker
import com.casaceram.depot.ui.theme.DepotAmber
import com.casaceram.depot.ui.theme.DepotAmberSoft
import com.casaceram.depot.ui.theme.DepotAmberText
import com.casaceram.depot.ui.theme.DepotBorder
import com.casaceram.depot.ui.theme.DepotCanvas
import com.casaceram.depot.ui.theme.DepotCoral
import com.casaceram.depot.ui.theme.DepotCoralSoft
import com.casaceram.depot.ui.theme.DepotDeferredBg
import com.casaceram.depot.ui.theme.DepotDeferredBorder
import com.casaceram.depot.ui.theme.DepotEmerald
import com.casaceram.depot.ui.theme.DepotEmeraldSoft
import com.casaceram.depot.ui.theme.DepotSky
import com.casaceram.depot.ui.theme.DepotSkySoft
import com.casaceram.depot.ui.theme.DepotSurface
import com.casaceram.depot.ui.theme.DepotSurfaceHigh
import com.casaceram.depot.ui.theme.DepotTextMuted
import com.casaceram.depot.ui.theme.DepotTextPrimary
import com.casaceram.depot.ui.theme.parseStoreColor

@Composable
fun CaisseDailyScreen(
    state: DepotUiState,
    onStepDate: (Int) -> Unit,
    onPickDate: (String) -> Unit,
    onJumpToday: () -> Unit,
    onSelectStore: (String?) -> Unit,
    onOpenAddBon: () -> Unit,
    onOpenAddAdjustment: () -> Unit,
    onClickBon: (BonAchat) -> Unit,
    onOpenPhoto: (BonAchat) -> Unit,
    onDeleteAdjustment: (CaisseAdjustment) -> Unit,
    onPrintTodayA4: () -> Unit,
    onPrintTodayThermal: () -> Unit
) {
    val context = LocalContext.current
    val summary = state.daySummary
    val storeMap = state.stores.associateBy { it.id }
    val isToday = state.selectedDate == DateKeyUtils.todayKey()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(DepotCanvas),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Date Navigation Bar
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = DepotSurface,
                border = BorderStroke(1.dp, DepotBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onStepDate(-1) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("prev_day_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Jour précédent",
                            tint = DepotAmber
                        )
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showDatePicker(context, state.selectedDate, onPickDate) }
                            .padding(vertical = 8.dp, horizontal = 6.dp)
                            .testTag("date_picker_bar"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = "Choisir une date",
                            tint = DepotAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = DateKeyUtils.formatFrDisplay(state.selectedDate),
                            color = DepotTextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = { onStepDate(1) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("next_day_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Jour suivant",
                            tint = DepotAmber
                        )
                    }
                }
            }
        }

        if (!isToday) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = DepotAmberSoft,
                        border = BorderStroke(1.dp, DepotAmber.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onJumpToday() }
                    ) {
                        Text(
                            text = "Revenir à Aujourd'hui",
                            color = DepotAmberText,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // 2. Store Filter Bar (Tous + Ihab Showroom + Zohir Showroom + future stores)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val allSelected = state.selectedStoreId == null
                FilterChip(
                    selected = allSelected,
                    onClick = { onSelectStore(null) },
                    label = { Text("Tous (${state.stores.size})", fontWeight = FontWeight.Bold) },
                    leadingIcon = {
                        Icon(Icons.Rounded.Storefront, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = DepotAmber,
                        selectedLabelColor = Color(0xFF1B1510),
                        selectedLeadingIconColor = Color(0xFF1B1510),
                        containerColor = DepotSurface,
                        labelColor = DepotTextMuted
                    ),
                    modifier = Modifier.testTag("filter_store_all")
                )

                state.stores.forEach { store ->
                    val selected = state.selectedStoreId == store.id
                    val accent = parseStoreColor(store.colorHex)
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectStore(store.id) },
                        label = { Text(store.name, fontWeight = FontWeight.Bold) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) Color(0xFF1B1510) else accent)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accent,
                            selectedLabelColor = Color(0xFF1B1510),
                            containerColor = DepotSurface,
                            labelColor = DepotTextPrimary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = accent.copy(alpha = 0.45f),
                            selectedBorderColor = accent
                        ),
                        modifier = Modifier.testTag("filter_store_${store.id}")
                    )
                }
            }
        }

        // 3. Hero Daily Caisse Card
        item {
            val heroBrush = Brush.linearGradient(
                listOf(Color(0xFF2E2214), Color(0xFF1E1712), Color(0xFF281D13))
            )
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.Transparent,
                border = BorderStroke(1.2.dp, DepotAmber.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(heroBrush)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = if (state.selectedStoreId == null) {
                                    "CAISSE JOURNALIÈRE GLOBALE"
                                } else {
                                    "CAISSE • ${(storeMap[state.selectedStoreId]?.name ?: "").uppercase()}"
                                },
                                color = DepotAmberText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                            Text(
                                text = formatDa(summary.caisseNette),
                                color = DepotTextPrimary,
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.testTag("daily_caisse_total")
                            )
                        }
                        // Delivery readiness badge
                        val allOk = summary.incompleteCount == 0
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (allOk) DepotEmeraldSoft else DepotAmberSoft,
                            border = BorderStroke(1.dp, if (allOk) DepotEmerald else DepotAmber)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (allOk) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = if (allOk) DepotEmerald else DepotAmber,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (allOk) {
                                        "Livré (${summary.completeCount})"
                                    } else {
                                        "${summary.incompleteCount} incomplet"
                                    },
                                    color = if (allOk) DepotEmerald else DepotAmberText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // 3 Mini KPI breakdown pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MiniKpiBox(
                            label = "Bons (${summary.bonsOfDay.size})",
                            value = formatDa(summary.totalBons),
                            color = DepotTextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        MiniKpiBox(
                            label = "Ajouts (+)",
                            value = formatDa(summary.totalAdditions, showSign = summary.totalAdditions > 0),
                            color = DepotEmerald,
                            modifier = Modifier.weight(1f)
                        )
                        MiniKpiBox(
                            label = "Retraits (-)",
                            value = formatDa(-summary.totalRemovals),
                            color = DepotCoral,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Side-by-side Showroom Comparison (when viewing All stores)
                    if (state.selectedStoreId == null && summary.storeSummaries.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Ventes & Caisse par Showroom",
                                color = DepotTextMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                summary.storeSummaries.forEach { ss ->
                                    val c = parseStoreColor(ss.store.colorHex)
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = DepotCanvas.copy(alpha = 0.85f),
                                        border = BorderStroke(1.dp, c.copy(alpha = 0.55f)),
                                        modifier = Modifier
                                            .width(162.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onSelectStore(ss.store.id) }
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(c)
                                                )
                                                Text(
                                                    text = ss.store.name,
                                                    color = c,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Text(
                                                text = formatDa(ss.caisseNette),
                                                color = DepotTextPrimary,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Text(
                                                text = "${ss.bonsCount} bon(s)" +
                                                    if (ss.deferredPickupsCount > 0) " • +${ss.deferredPickupsCount} diff." else "",
                                                color = DepotTextMuted,
                                                fontSize = 10.5.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Quick Print Row (Day)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onPrintTodayA4,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .testTag("print_day_a4_btn"),
                            border = BorderStroke(1.dp, DepotBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DepotTextPrimary),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Imprimer A4", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onPrintTodayThermal,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .testTag("print_day_80mm_btn"),
                            border = BorderStroke(1.dp, DepotAmber.copy(alpha = 0.55f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DepotAmber),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Ticket 80mm", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 4. Primary Action Buttons (+ Bon d'Achat & ± Ajustement Caisse)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onOpenAddBon,
                    modifier = Modifier
                        .weight(1.25f)
                        .height(52.dp)
                        .testTag("add_bon_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DepotAmber,
                        contentColor = Color(0xFF1B1510)
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Bon d'Achat", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                }

                OutlinedButton(
                    onClick = onOpenAddAdjustment,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("add_adjustment_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.2.dp, DepotSky.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DepotSky),
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    Icon(Icons.Rounded.SwapVert, contentDescription = null, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("± Caisse", fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // 5. HIGHLIGHTED DEFERRED PICKUPS ON THIS DAY (0 DA — ALREADY COUNTED ON PURCHASE DATE!)
        if (summary.deferredPickupsOnDay.isNotEmpty()) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Icon(Icons.Rounded.History, contentDescription = null, tint = DepotAmber, modifier = Modifier.size(18.dp))
                    Text(
                        text = "ENLÈVEMENTS DIFFÉRÉS CE JOUR (${summary.deferredPickupsOnDay.size}) • 0 DA ICI",
                        color = DepotAmberText,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.5.sp
                    )
                }
            }

            items(summary.deferredPickupsOnDay, key = { "def_${it.id}" }) { bon ->
                BonCardItem(
                    bon = bon,
                    store = storeMap[bon.storeId],
                    isDeferredHighlight = true,
                    onClick = { onClickBon(bon) },
                    onPhotoClick = { onOpenPhoto(bon) }
                )
            }
        }

        // 6. BONS D'ACHAT COUNTED IN THIS DAY'S CAISSE
        item {
            Text(
                text = "BONS D'ACHAT DU ${DateKeyUtils.formatFrShort(state.selectedDate)} (${summary.bonsOfDay.size})",
                color = DepotTextMuted,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.5.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (summary.bonsOfDay.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = DepotSurface,
                    border = BorderStroke(1.dp, DepotBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = DepotTextMuted, modifier = Modifier.size(28.dp))
                        Text("Aucun bon d'achat sur cette date", color = DepotTextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(
                            text = "Appuyez sur « + Bon d'Achat » pour saisir un montant, photographier le bon et l'archiver.",
                            color = DepotTextMuted,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        } else {
            items(summary.bonsOfDay, key = { it.id }) { bon ->
                BonCardItem(
                    bon = bon,
                    store = storeMap[bon.storeId],
                    isDeferredHighlight = false,
                    onClick = { onClickBon(bon) },
                    onPhotoClick = { onOpenPhoto(bon) }
                )
            }
        }

        // 7. CAISSE ADJUSTMENTS (+/-)
        if (summary.adjustmentsOfDay.isNotEmpty()) {
            item {
                Text(
                    text = "AJUSTEMENTS DE CAISSE (${summary.adjustmentsOfDay.size})",
                    color = DepotTextMuted,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.5.sp,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            items(summary.adjustmentsOfDay, key = { it.id }) { adj ->
                AdjustmentCardItem(
                    adjustment = adj,
                    store = storeMap[adj.storeId],
                    onDelete = { onDeleteAdjustment(adj) }
                )
            }
        }
    }
}

@Composable
private fun MiniKpiBox(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = DepotCanvas.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, DepotBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(label, color = DepotTextMuted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(value, color = color, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun BonCardItem(
    bon: BonAchat,
    store: StoreInfo?,
    isDeferredHighlight: Boolean,
    onClick: () -> Unit,
    onPhotoClick: () -> Unit
) {
    val storeColor = parseStoreColor(store?.colorHex ?: "#F59E0B")
    val cardBg = if (isDeferredHighlight) DepotDeferredBg else DepotSurface
    val cardBorder = when {
        isDeferredHighlight -> DepotDeferredBorder
        bon.isIncomplete() -> DepotAmber.copy(alpha = 0.75f)
        else -> DepotBorder
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        border = BorderStroke(if (isDeferredHighlight) 1.5.dp else 1.dp, cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Highlight banner when displayed as a deferred pickup on pickup day
            if (isDeferredHighlight) {
                val gap = DateKeyUtils.daysBetween(bon.bonDate, bon.pickupDate)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = DepotAmber.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, DepotAmber.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "ENLÈVEMENT DIFFÉRÉ • Bon du ${DateKeyUtils.formatFrShort(bon.bonDate)}" +
                                if (gap > 0) " (+$gap j)" else "",
                            color = DepotAmberText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Déjà compté",
                            color = DepotAmber,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!bon.photoPath.isNullOrBlank()) {
                    BonPhotoThumbnail(
                        photoPath = bon.photoPath,
                        size = 54.dp,
                        onClick = onPhotoClick
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = storeColor.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = store?.name ?: "Magasin",
                                color = storeColor,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        if (bon.reference.isNotBlank()) {
                            Text(
                                text = "N° ${bon.reference}",
                                color = DepotTextMuted,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (bon.clientName.isNotBlank()) {
                        Text(
                            text = bon.clientName,
                            color = DepotTextPrimary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Status + Deferred info pill
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val (stColor, stIcon) = when (bon.deliveryStatus) {
                            DeliveryStatus.PARTIAL -> DepotAmber to Icons.Rounded.WarningAmber
                            DeliveryStatus.PENDING -> DepotSky to Icons.Rounded.Schedule
                            else -> DepotEmerald to Icons.Rounded.CheckCircle
                        }
                        Icon(stIcon, contentDescription = null, tint = stColor, modifier = Modifier.size(13.dp))
                        Text(
                            text = DeliveryStatus.label(bon.deliveryStatus),
                            color = stColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (!isDeferredHighlight && bon.isDeferredPickup()) {
                            Text(
                                text = "• Enlevé ${DateKeyUtils.formatFrShort(bon.pickupDate)}",
                                color = DepotSky,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatDa(bon.montant),
                        color = if (isDeferredHighlight) DepotAmberText else DepotTextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (isDeferredHighlight) {
                        Text(
                            text = "0 DA aujourd'hui",
                            color = DepotTextMuted,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            if (bon.note.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (bon.isIncomplete()) DepotAmberSoft.copy(alpha = 0.65f) else DepotSurfaceHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Note : ${bon.note}",
                        color = if (bon.isIncomplete()) DepotAmberText else DepotTextMuted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AdjustmentCardItem(
    adjustment: CaisseAdjustment,
    store: StoreInfo?,
    onDelete: () -> Unit
) {
    val accent = if (adjustment.isAdd) DepotEmerald else DepotCoral
    val bg = if (adjustment.isAdd) DepotEmeraldSoft.copy(alpha = 0.55f) else DepotCoralSoft.copy(alpha = 0.55f)
    val storeColor = parseStoreColor(store?.colorHex ?: "#F59E0B")

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (adjustment.isAdd) Icons.Rounded.AddCircleOutline else Icons.Rounded.RemoveCircleOutline,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = store?.name ?: "Magasin",
                        color = storeColor,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text("•", color = DepotTextMuted, fontSize = 10.sp)
                    Text(
                        text = AdjustmentCategory.label(adjustment.category, adjustment.direction),
                        color = DepotTextPrimary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (adjustment.note.isNotBlank()) {
                    Text(
                        text = adjustment.note,
                        color = DepotTextMuted,
                        fontSize = 12.sp
                    )
                }
            }
            Text(
                text = formatDa(adjustment.signedAmount, showSign = true),
                color = accent,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold
            )
            IconButton(onClick = onDelete, modifier = Modifier.size(44.dp)) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Supprimer ajustement", tint = DepotTextMuted, modifier = Modifier.size(18.dp))
            }
        }
    }
}

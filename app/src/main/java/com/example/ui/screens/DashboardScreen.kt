// Casaceram POS
package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Customer
import com.example.data.model.Invoice
import com.example.data.model.PosSeeds
import com.example.data.model.TileProduct
import com.example.data.model.formatDa
import com.example.data.model.formatM2
import com.example.ui.theme.Amber300
import com.example.ui.theme.Amber400
import com.example.ui.theme.Amber500
import com.example.ui.theme.Amber950
import com.example.ui.theme.BannerCyan
import com.example.ui.theme.Cyan300
import com.example.ui.theme.Cyan400
import com.example.ui.theme.Cyan500
import com.example.ui.theme.Cyan950
import com.example.ui.theme.Emerald300
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Emerald950
import com.example.ui.theme.Indigo400
import com.example.ui.theme.Indigo500
import com.example.ui.theme.Indigo950
import com.example.ui.theme.Navy900
import com.example.ui.theme.Navy950
import com.example.ui.theme.OnDark
import com.example.ui.theme.OnGold
import com.example.ui.theme.PosNumericTextStyle
import com.example.ui.theme.Purple300
import com.example.ui.theme.Purple500
import com.example.ui.theme.Purple950
import com.example.ui.theme.Rose300
import com.example.ui.theme.Rose500
import com.example.ui.theme.Rose950
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950
import com.example.ui.theme.Yellow300
import com.example.ui.theme.Yellow500
import com.example.ui.theme.Yellow950
import com.example.util.DailyClosingReportEngine
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    invoices: List<Invoice>,
    customers: List<Customer>,
    canViewPrixAchat: Boolean = false,
    products: List<TileProduct> = emptyList(),
    extraCategoryMap: Map<String, String> = emptyMap()
) {
    var siteFilter by remember { mutableStateOf("Tous") }
    var periodFilter by remember { mutableStateOf("Tout") }

    val todayPrefix = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val monthPrefix = remember { SimpleDateFormat("yyyy-MM", Locale.US).format(Date()) }
    val weekCutoff = remember { System.currentTimeMillis() - 7L * 24 * 3600 * 1000 }

    val filtered = remember(invoices, siteFilter, periodFilter) {
        invoices.filter { inv ->
            val matchSite = siteFilter == "Tous" || inv.magasin == siteFilter
            val matchPeriod = when (periodFilter) {
                "Aujourd'hui" -> inv.date.startsWith(todayPrefix)
                "7 Jours" -> parseIsoMillis(inv.date) >= weekCutoff
                "Ce Mois" -> inv.date.startsWith(monthPrefix)
                else -> true
            }
            matchSite && matchPeriod
        }
    }

    val summary = remember(filtered, products, extraCategoryMap) {
        DailyClosingReportEngine.computeSalesBreakdown(
            invoices = filtered,
            products = products,
            extraCategoryMap = extraCategoryMap
        )
    }
    val totalCreditClients = remember(customers) { customers.sumOf { it.dette } }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate950)
    ) {
        val isWide = maxWidth >= 840.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(color = Navy950, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (isWide) 20.dp else 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "Tableau de Bord & Tiroir Caisse",
                        style = MaterialTheme.typography.titleLarge,
                        color = OnDark,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        "Chiffre d'affaires, tiroir vendeur vs admin, m² par format/usine & catégories",
                        style = MaterialTheme.typography.labelSmall,
                        color = BannerCyan,
                        fontWeight = FontWeight.Bold
                    )
                    if (isWide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                (listOf("Tous") + PosSeeds.SITES).forEach { s ->
                                    FilterChip(
                                        selected = siteFilter == s,
                                        onClick = { siteFilter = s },
                                        label = { Text(s, fontWeight = FontWeight.Bold) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = Cyan500,
                                            selectedLabelColor = OnGold,
                                            containerColor = Navy900,
                                            labelColor = OnDark
                                        )
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("Tout", "Aujourd'hui", "7 Jours", "Ce Mois").forEach { p ->
                                    FilterChip(
                                        selected = periodFilter == p,
                                        onClick = { periodFilter = p },
                                        label = { Text(p, fontWeight = FontWeight.Bold) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = Amber500,
                                            selectedLabelColor = OnGold,
                                            containerColor = Navy900,
                                            labelColor = OnDark
                                        )
                                    )
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            (listOf("Tous") + PosSeeds.SITES).forEach { s ->
                                FilterChip(
                                    selected = siteFilter == s,
                                    onClick = { siteFilter = s },
                                    label = { Text(s, fontWeight = FontWeight.Bold) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Cyan500,
                                        selectedLabelColor = OnGold,
                                        containerColor = Navy900,
                                        labelColor = OnDark
                                    )
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("Tout", "Aujourd'hui", "7 Jours", "Ce Mois").forEach { p ->
                                FilterChip(
                                    selected = periodFilter == p,
                                    onClick = { periodFilter = p },
                                    label = { Text(p, fontWeight = FontWeight.Bold) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Amber500,
                                        selectedLabelColor = OnGold,
                                        containerColor = Navy900,
                                        labelColor = OnDark
                                    )
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = Amber500, thickness = 2.dp)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 1320.dp)
                    .padding(horizontal = if (isWide) 20.dp else 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 1. Core Drawer vs CA KPIs — 4-column desktop row on Laptop, 2x2 on phones
                if (isWide) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiCard(
                            title = "Encaissé Tiroir",
                            value = formatDa(summary.totalEncaisseTiroir),
                            sub = "Argent reçu (${summary.invoiceCount} ventes)",
                            accent = Emerald300,
                            cardBg = Emerald950,
                            borderColor = Emerald500,
                            modifier = Modifier.weight(1f).testTag("kpi_drawer_card")
                        )
                        KpiCard(
                            title = "Chiffre d'Affaires",
                            value = formatDa(summary.totalCa),
                            sub = if (summary.totalResteCredit > 0) "Reste: ${formatDa(summary.totalResteCredit)}" else "100% encaissé",
                            accent = Amber300,
                            cardBg = Amber950,
                            borderColor = Amber500,
                            modifier = Modifier.weight(1f).testTag("kpi_ca_card")
                        )
                        KpiCard(
                            title = "Surface Vendue",
                            value = "${formatM2(summary.totalM2)} m²",
                            sub = "${summary.totalCartons} ctn • ${summary.totalPieces} pcs",
                            accent = Cyan300,
                            cardBg = Cyan950,
                            borderColor = Cyan500,
                            modifier = Modifier.weight(1f)
                        )
                        KpiCard(
                            title = "Créances Clients",
                            value = formatDa(totalCreditClients),
                            sub = "${customers.count { it.dette > 0 }} débiteurs",
                            accent = Rose300,
                            cardBg = Rose950,
                            borderColor = Rose500,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiCard(
                            title = "Encaissé Tiroir",
                            value = formatDa(summary.totalEncaisseTiroir),
                            sub = "Argent reçu (${summary.invoiceCount} ventes)",
                            accent = Emerald300,
                            cardBg = Emerald950,
                            borderColor = Emerald500,
                            modifier = Modifier.weight(1f).testTag("kpi_drawer_card")
                        )
                        KpiCard(
                            title = "Chiffre d'Affaires",
                            value = formatDa(summary.totalCa),
                            sub = if (summary.totalResteCredit > 0) "Reste: ${formatDa(summary.totalResteCredit)}" else "100% encaissé",
                            accent = Amber300,
                            cardBg = Amber950,
                            borderColor = Amber500,
                            modifier = Modifier.weight(1f).testTag("kpi_ca_card")
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiCard(
                            title = "Surface Vendue",
                            value = "${formatM2(summary.totalM2)} m²",
                            sub = "${summary.totalCartons} ctn • ${summary.totalPieces} pcs",
                            accent = Cyan300,
                            cardBg = Cyan950,
                            borderColor = Cyan500,
                            modifier = Modifier.weight(1f)
                        )
                        KpiCard(
                            title = "Créances Clients",
                            value = formatDa(totalCreditClients),
                            sub = "${customers.count { it.dette > 0 }} débiteurs",
                            accent = Rose300,
                            cardBg = Rose950,
                            borderColor = Rose500,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

            // Admin-Only Executive Profit, Factory Reorder Alerts & Dormant Stock (60+ jours)
            if (canViewPrixAchat) {
                val productById = remember(products) { products.associateBy { it.id } }
                val profitStats = remember(filtered, productById) {
                    var revenue = 0.0
                    var cost = 0.0
                    var missingCostItems = 0
                    filtered.forEach { inv ->
                        when {
                            inv.isRealSale -> {
                                revenue += inv.totalNet
                                inv.articles.forEach { item ->
                                    val prod = productById[item.productId]
                                    val buyPrice = prod?.prixAchat ?: 0.0
                                    if (buyPrice <= 0.0) {
                                        missingCostItems++
                                    } else if (item.isSoldByPiece && item.cartons == 0) {
                                        val unitBuy = if (prod != null && prod.pcs > 0 && prod.m2Carton > 0.0) {
                                            buyPrice * (prod.m2Carton / prod.pcs)
                                        } else buyPrice
                                        cost += item.pieces * unitBuy
                                    } else {
                                        val qtyUnits = if (item.m2Total > 0.0) item.m2Total else item.cartons.toDouble()
                                        cost += qtyUnits * buyPrice
                                    }
                                }
                            }
                            inv.isAvoir -> {
                                revenue -= inv.totalNet
                                inv.articles.forEach { item ->
                                    val prod = productById[item.productId]
                                    val buyPrice = prod?.prixAchat ?: 0.0
                                    if (buyPrice > 0.0) {
                                        val qtyUnits = if (item.m2Total > 0.0) item.m2Total else item.cartons.toDouble()
                                        cost -= qtyUnits * buyPrice
                                    }
                                }
                            }
                        }
                    }
                    val netMargin = revenue - cost
                    val marginPct = if (revenue > 0.01) (netMargin / revenue) * 100.0 else 0.0
                    Triple(netMargin, marginPct, Pair(cost, missingCostItems))
                }
                val (netMarginDa, marginPct, costPair) = profitStats
                val (totalCostDa, missingCostCount) = costPair

                ElevatedCard(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.elevatedCardColors(containerColor = Slate900),
                    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
                    modifier = Modifier.testTag("dashboard_profit_card")
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Bénéfice Net & Marge Réelle (Admin)",
                            style = MaterialTheme.typography.titleMedium,
                            color = Emerald300,
                            fontWeight = FontWeight.Black
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KpiCard(
                                title = "Marge Brute Nette",
                                value = formatDa(netMarginDa),
                                sub = "Coût estimé: ${formatDa(totalCostDa)}",
                                accent = Emerald300,
                                cardBg = Emerald950,
                                borderColor = Emerald500,
                                modifier = Modifier.weight(1.2f)
                            )
                            KpiCard(
                                title = "Taux de Marge",
                                value = "${String.format(Locale.US, "%.1f", marginPct)}%",
                                sub = if (missingCostCount > 0) "$missingCostCount ligne(s) sans P.Achat" else "Prix d'achat complets ✓",
                                accent = Amber300,
                                cardBg = Amber950,
                                borderColor = Amber500,
                                modifier = Modifier.weight(0.95f)
                            )
                        }
                    }
                }
            }

            // 2. Comparatif Tiroir : Admin vs Vendeurs
            ElevatedCard(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = Slate900),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
                modifier = Modifier.testTag("stats_seller_drawer_section")
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Comparatif Tiroir & CA par Vendeur",
                        style = MaterialTheme.typography.titleMedium,
                        color = Slate100,
                        fontWeight = FontWeight.Black
                    )
                    if (summary.bySeller.isEmpty()) {
                        Text("Aucune vente sur la période sélectionnée.", style = MaterialTheme.typography.bodySmall, color = Slate400)
                    } else {
                        val maxDrawer = summary.bySeller.maxOf { maxOf(it.encaisseTiroir, it.totalCa) }.coerceAtLeast(1.0)
                        // Compact dual-bar graphic (Encaissé vs CA)
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height((summary.bySeller.size * 34).coerceIn(48, 160).dp)
                        ) {
                            listOf(0.25f, 0.5f, 0.75f, 1f).forEach { frac ->
                                val gx = size.width * 0.92f * frac
                                drawLine(
                                    color = Slate800.copy(alpha = 0.65f),
                                    start = Offset(gx, 0f),
                                    end = Offset(gx, size.height),
                                    strokeWidth = 1f
                                )
                            }
                            val rowHeight = size.height / summary.bySeller.size.coerceAtLeast(1)
                            summary.bySeller.forEachIndexed { idx, s ->
                                val y0 = idx * rowHeight
                                val barH = (rowHeight * 0.34f).coerceAtLeast(6f)
                                val caW = ((s.totalCa / maxDrawer).toFloat() * (size.width * 0.92f)).coerceAtLeast(4f)
                                val drawerW = ((s.encaisseTiroir / maxDrawer).toFloat() * (size.width * 0.92f)).coerceAtLeast(4f)
                                drawRoundRect(
                                    color = Amber500.copy(alpha = 0.7f),
                                    topLeft = Offset(0f, y0 + 2f),
                                    size = Size(caW, barH),
                                    cornerRadius = CornerRadius(4f, 4f)
                                )
                                drawRoundRect(
                                    color = Emerald500,
                                    topLeft = Offset(0f, y0 + barH + 5f),
                                    size = Size(drawerW, barH),
                                    cornerRadius = CornerRadius(4f, 4f)
                                )
                            }
                        }
                        summary.bySeller.forEach { seller ->
                            val ratio = if (maxDrawer > 0) (seller.encaisseTiroir / maxDrawer).toFloat().coerceIn(0f, 1f) else 0f
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Navy900,
                                border = BorderStroke(1.dp, Slate800)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "${seller.vendeur} (${seller.invoiceCount})",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Slate100,
                                            fontWeight = FontWeight.Black,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            "Tiroir: ${formatDa(seller.encaisseTiroir)}",
                                            style = PosNumericTextStyle.copy(fontSize = 14.sp),
                                            color = Emerald400
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            "CA: ${formatDa(seller.totalCa)} • ${formatM2(seller.totalM2)} m²",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Amber300,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (seller.resteCredit > 0.01) {
                                            Text(
                                                "Crédit: ${formatDa(seller.resteCredit)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Rose300,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    LinearProgressIndicator(
                                        progress = { ratio },
                                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                        color = Emerald500,
                                        trackColor = Emerald950
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Compteurs Clés : Plinthes, 120×60 Pièces, Motifs, Baguettes & Catégories
            ElevatedCard(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = Slate900),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
                modifier = Modifier.testTag("stats_special_counters_section")
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Compteurs Plinthes, 120×60, Motifs & Baguettes",
                        style = MaterialTheme.typography.titleMedium,
                        color = Slate100,
                        fontWeight = FontWeight.Black
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiCard(
                            title = "Plinthes Vendues",
                            value = "${summary.plinthesCartons} ctn • ${summary.plinthesPieces} pcs",
                            sub = formatDa(summary.plinthesCa),
                            accent = Yellow300,
                            cardBg = Yellow950,
                            borderColor = Yellow500,
                            modifier = Modifier.weight(1f)
                        )
                        KpiCard(
                            title = "Format 120×60",
                            value = "${summary.pieces120x60} pièces",
                            sub = "${summary.cartons120x60} ctn • ${formatM2(summary.m2120x60)} m²",
                            accent = Indigo400,
                            cardBg = Indigo950,
                            borderColor = Indigo500,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    // Dynamic category breakdown (Motif, Baguette, Sol, Faïence, custom categories...)
                    Column(
                        modifier = Modifier.fillMaxWidth().testTag("stats_categories_section"),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (summary.byCategory.isEmpty()) {
                            Text("Aucune catégorie enregistrée sur la période.", style = MaterialTheme.typography.bodySmall, color = Slate400)
                        } else {
                            val maxCatCa = summary.byCategory.maxOf { it.caTotal }.coerceAtLeast(1.0)
                            summary.byCategory.forEach { cat ->
                                val qtyText = buildList {
                                    if (cat.m2Total > 0.01) add("${formatM2(cat.m2Total)} m²")
                                    if (cat.cartons > 0) add("${cat.cartons} ctn")
                                    if (cat.pieces > 0) add("${cat.pieces} pcs")
                                    if (cat.freeQty > 0.01) add("${formatM2(cat.freeQty)} u")
                                }.joinToString(" • ").ifBlank { "${cat.itemsCount} lig." }
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(
                                            "${cat.label} (${cat.itemsCount})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Slate100,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            "$qtyText • ${formatDa(cat.caTotal)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Purple300,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { (cat.caTotal / maxCatCa).toFloat().coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                        color = Purple500,
                                        trackColor = Purple950
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. m² Vendus par Dimension
            ElevatedCard(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = Slate900),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
                modifier = Modifier.testTag("stats_dimensions_section")
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Volume Vendu par Dimension (m² & Pièces)",
                        style = MaterialTheme.typography.titleMedium,
                        color = Slate100,
                        fontWeight = FontWeight.Black
                    )
                    if (summary.byDimension.isEmpty()) {
                        Text("Aucune vente par dimension.", style = MaterialTheme.typography.bodySmall, color = Slate400)
                    } else {
                        val maxDim = summary.byDimension.maxOf { maxOf(it.m2Total, it.caTotal / 1000.0) }.coerceAtLeast(1.0)
                        summary.byDimension.forEach { dim ->
                            val score = maxOf(dim.m2Total, dim.caTotal / 1000.0)
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(
                                        dim.dimension,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Slate100,
                                        fontWeight = FontWeight.Black
                                    )
                                    Text(
                                        "${formatM2(dim.m2Total)} m² • ${dim.cartons} ctn • ${dim.pieces} pcs • ${formatDa(dim.caTotal)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Cyan300,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { (score / maxDim).toFloat().coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                    color = Cyan500,
                                    trackColor = Cyan950
                                )
                            }
                        }
                    }
                }
            }

            // 5. m² Vendus par Usine / Fabrique
            ElevatedCard(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = Slate900),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
                modifier = Modifier.testTag("stats_factories_section")
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Volume Vendu par Usine / Fabrique",
                        style = MaterialTheme.typography.titleMedium,
                        color = Slate100,
                        fontWeight = FontWeight.Black
                    )
                    if (summary.byFactory.isEmpty()) {
                        Text("Aucune donnée d'usine sur cette période.", style = MaterialTheme.typography.bodySmall, color = Slate400)
                    } else {
                        val maxFac = summary.byFactory.maxOf { maxOf(it.m2Total, it.caTotal / 1000.0) }.coerceAtLeast(1.0)
                        summary.byFactory.forEach { fac ->
                            val score = maxOf(fac.m2Total, fac.caTotal / 1000.0)
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(
                                        fac.usine,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (fac.isUnassigned) Slate200 else Slate100,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        "${formatM2(fac.m2Total)} m² • ${fac.cartons} ctn • ${formatDa(fac.caTotal)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Amber300,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { (score / maxFac).toFloat().coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                    color = Amber500,
                                    trackColor = Amber950
                                )
                            }
                        }
                    }
                }
            }

            // 6. Top 10 Articles Vendus
            ElevatedCard(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = Slate900),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
                modifier = Modifier.testTag("stats_top_articles_section")
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Articles les Plus Vendus (Top 10)",
                        style = MaterialTheme.typography.titleMedium,
                        color = Slate100,
                        fontWeight = FontWeight.Black
                    )
                    val top10 = summary.topArticles.take(10)
                    if (top10.isEmpty()) {
                        Text("Aucune vente sur la période sélectionnée.", style = MaterialTheme.typography.bodySmall, color = Slate400)
                    } else {
                        val maxCa = top10.maxOf { it.caTotal }.coerceAtLeast(1.0)
                        top10.forEachIndexed { idx, art ->
                            val qtyLabel = if (art.isFreeLine) {
                                "${formatM2(art.freeQty)} u"
                            } else {
                                buildList {
                                    if (art.m2Total > 0.01) add("${formatM2(art.m2Total)} m²")
                                    if (art.cartons > 0) add("${art.cartons} ctn")
                                    if (art.pieces > 0) add("${art.pieces} pcs")
                                }.joinToString(" • ")
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(
                                        "${idx + 1}. ${art.designation}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Slate100,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        "$qtyLabel • ${formatDa(art.caTotal)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Emerald300,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { (art.caTotal / maxCa).toFloat().coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                                    color = Emerald500,
                                    trackColor = Emerald950
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
        }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    sub: String,
    accent: Color,
    cardBg: Color,
    borderColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        border = BorderStroke(1.2.dp, borderColor.copy(alpha = 0.65f)),
        shadowElevation = 4.dp
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(12.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(borderColor)
                )
                Text(title, style = MaterialTheme.typography.labelMedium, color = accent, fontWeight = FontWeight.Black)
            }
            Text(value, style = PosNumericTextStyle.copy(fontSize = 18.sp), color = Slate100, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(sub, style = MaterialTheme.typography.labelSmall, color = accent.copy(alpha = 0.88f), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

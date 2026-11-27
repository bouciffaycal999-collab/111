// Casaceram POS
package com.example.util

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.data.model.CartItem
import com.example.data.model.FreeLineItem
import com.example.data.model.Invoice
import com.example.data.model.InvoiceClient
import com.example.data.model.TileProduct
import com.example.data.model.formatCartItemDesignation
import com.example.data.model.formatDimensionSlash
import com.example.data.model.isPlinthe8x45
import com.example.data.model.isPlinthe8x60
import com.example.data.model.isTile120x60
import com.example.data.model.normalizeDimensionKey
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

data class SellerSalesBreakdown(
    val vendeur: String,
    val invoiceCount: Int,
    val encaisseTiroir: Double,
    val totalCa: Double,
    val totalM2: Double,
    val resteCredit: Double
)

data class CategorySalesBreakdown(
    val label: String,
    val itemsCount: Int,
    val m2Total: Double,
    val cartons: Int,
    val pieces: Int,
    val freeQty: Double,
    val caTotal: Double
)

data class DimensionSalesBreakdown(
    val dimension: String,
    val m2Total: Double,
    val cartons: Int,
    val pieces: Int,
    val caTotal: Double
)

data class FactorySalesBreakdown(
    val usine: String,
    val isUnassigned: Boolean,
    val m2Total: Double,
    val cartons: Int,
    val caTotal: Double
)

data class ArticleSalesBreakdown(
    val designation: String,
    val isFreeLine: Boolean,
    val freeQty: Double,
    val m2Total: Double,
    val cartons: Int,
    val pieces: Int,
    val caTotal: Double
)

data class ReturnDeductionAuditItem(
    val invoiceId: String,
    val reference: String,
    val date: String,
    val vendeur: String,
    val clientNom: String,
    val amount: Double,
    val reason: String
)

data class InvoiceSequenceGap(
    val prefix: String,
    val missingNumbers: List<Int>,
    val fromSeq: Int,
    val toSeq: Int
)

data class SalesBreakdownSummary(
    val invoiceCount: Int,
    val totalEncaisseTiroir: Double,
    val totalCa: Double,
    val totalResteCredit: Double,
    val totalM2: Double,
    val totalCartons: Int,
    val totalPieces: Int,
    val plinthesCartons: Int,
    val plinthesPieces: Int,
    val plinthesCa: Double,
    val pieces120x60: Int,
    val cartons120x60: Int,
    val m2120x60: Double,
    val bySeller: List<SellerSalesBreakdown>,
    val byCategory: List<CategorySalesBreakdown>,
    val byDimension: List<DimensionSalesBreakdown>,
    val byFactory: List<FactorySalesBreakdown>,
    val topArticles: List<ArticleSalesBreakdown>,
    val totalReturnDeductions: Double = 0.0,
    val returnDeductionAudits: List<ReturnDeductionAuditItem> = emptyList(),
    val sequenceGaps: List<InvoiceSequenceGap> = emptyList()
)

data class ParsedClosingReport(
    val date: String,
    val sellerName: String,
    val sellerPhone: String,
    val site: String,
    val generatedAt: String,
    val invoices: List<Invoice>,
    val categoryMap: Map<String, String>
)

data class ClosingMergeResult(
    val newInvoicesOnly: List<Invoice>,
    val mergedCategoryMap: Map<String, String>,
    val duplicateSkippedCount: Int
)

object DailyClosingReportEngine {

    private const val REPORT_FORMAT_VERSION = 1
    private const val APP_TAG = "CERALUX_POS_OFFLINE"

    private data class SellerAcc(
        var invoiceCount: Int = 0,
        var encaisse: Double = 0.0,
        var ca: Double = 0.0,
        var m2: Double = 0.0,
        var credit: Double = 0.0
    )

    private data class CatAcc(
        val label: String,
        var itemsCount: Int = 0,
        var m2Total: Double = 0.0,
        var cartons: Int = 0,
        var pieces: Int = 0,
        var freeQty: Double = 0.0,
        var caTotal: Double = 0.0
    )

    private data class DimAcc(
        val dimension: String,
        var m2Total: Double = 0.0,
        var cartons: Int = 0,
        var pieces: Int = 0,
        var caTotal: Double = 0.0
    )

    private data class FacAcc(
        val usine: String,
        val isUnassigned: Boolean,
        var m2Total: Double = 0.0,
        var cartons: Int = 0,
        var caTotal: Double = 0.0
    )

    private data class ArtAcc(
        val designation: String,
        val isFreeLine: Boolean,
        var freeQty: Double = 0.0,
        var m2Total: Double = 0.0,
        var cartons: Int = 0,
        var pieces: Int = 0,
        var caTotal: Double = 0.0
    )

    fun computeSalesBreakdown(
        invoices: List<Invoice>,
        products: List<TileProduct>,
        extraCategoryMap: Map<String, String> = emptyMap()
    ): SalesBreakdownSummary {
        val productsById = products.associateBy { it.id }

        var totalEncaisse = 0.0
        var totalCa = 0.0
        var totalCredit = 0.0
        var totalM2 = 0.0
        var totalCartons = 0
        var totalPieces = 0

        var plinthesCartons = 0
        var plinthesPieces = 0
        var plinthesCa = 0.0

        var pieces120x60 = 0
        var cartons120x60 = 0
        var m2120x60 = 0.0

        val sellerMap = linkedMapOf<String, SellerAcc>()
        val categoryMap = linkedMapOf<String, CatAcc>()
        val dimensionMap = linkedMapOf<String, DimAcc>()
        val factoryMap = linkedMapOf<String, FacAcc>()
        val articleMap = linkedMapOf<String, ArtAcc>()

        val returnAudits = mutableListOf<ReturnDeductionAuditItem>()
        val realSales = invoices.filter { !it.isDevis }
        realSales.forEach { inv ->
            if (!inv.isAvoir && inv.deductionRetour > 0.01) {
                returnAudits.add(
                    ReturnDeductionAuditItem(
                        invoiceId = inv.id,
                        reference = inv.reference,
                        date = inv.date,
                        vendeur = inv.vendeur.trim().ifBlank { "Vendeur" },
                        clientNom = inv.client.nom.trim().ifBlank { "Client Comptoir" },
                        amount = round2(inv.deductionRetour),
                        reason = inv.notes.trim().ifBlank { "Aucun motif saisi" }
                    )
                )
            }
            val sign = if (inv.isAvoir) -1.0 else 1.0
            val net = inv.totalNet.coerceAtLeast(0.0) * sign
            val paid = inv.montantPaye.coerceAtLeast(0.0) * sign
            val credit = inv.resteAPayer.coerceAtLeast(0.0) * sign
            val invM2 = inv.articles.sumOf { it.m2Total } * sign

            totalCa += net
            totalEncaisse += paid
            totalCredit += credit

            val sellerKey = inv.vendeur.trim().ifBlank { "Vendeur" }
            val sAcc = sellerMap.getOrPut(sellerKey) { SellerAcc() }
            if (!inv.isAvoir) sAcc.invoiceCount += 1
            sAcc.encaisse += paid
            sAcc.ca += net
            sAcc.m2 += invM2
            sAcc.credit += credit
            if (inv.isAvoir) return@forEach

            inv.articles.forEach { item ->
                val catalogProd = productsById[item.productId]
                val effectivePieces = if (item.isSoldByPiece) {
                    (item.cartons * item.pcs.coerceAtLeast(1)) + item.pieces
                } else {
                    item.pieces
                }

                totalM2 += item.m2Total
                totalCartons += item.cartons
                totalPieces += effectivePieces

                val resolvedCat = resolveProductCategory(
                    item = item,
                    catalogProd = catalogProd,
                    extraCategoryMap = extraCategoryMap
                )
                val catKey = resolvedCat.lowercase(Locale.ROOT)
                val cAcc = categoryMap.getOrPut(catKey) { CatAcc(label = resolvedCat) }
                cAcc.itemsCount += 1
                cAcc.m2Total += item.m2Total
                cAcc.cartons += item.cartons
                cAcc.pieces += effectivePieces
                cAcc.caTotal += item.sousTotal

                val isPlinthe = catKey == "plinthe" ||
                    isPlinthe8x60(item.dimension) ||
                    isPlinthe8x45(item.dimension) ||
                    item.name.contains("plinth", ignoreCase = true) ||
                    item.name.contains("pleinth", ignoreCase = true)
                if (isPlinthe) {
                    if (isPlinthe8x45(item.dimension) || item.pricingUnit != "piece") {
                        plinthesCartons += item.cartons
                        plinthesPieces += item.pieces
                    } else {
                        plinthesPieces += (item.cartons * item.pcs.coerceAtLeast(1)) + item.pieces
                    }
                    plinthesCa += item.sousTotal
                }

                if (isTile120x60(item.dimension)) {
                    cartons120x60 += item.cartons
                    pieces120x60 += (item.cartons * item.pcs.coerceAtLeast(2)) + item.pieces
                    m2120x60 += item.m2Total
                }

                val dimLabel = formatDimensionSlash(item.dimension).ifBlank { "Autre" }
                val dimKey = normalizeDimensionKey(dimLabel).ifBlank { "autre" }
                val dAcc = dimensionMap.getOrPut(dimKey) { DimAcc(dimension = dimLabel) }
                dAcc.m2Total += item.m2Total
                dAcc.cartons += item.cartons
                dAcc.pieces += effectivePieces
                dAcc.caTotal += item.sousTotal

                val rawFac = (catalogProd?.usine?.ifBlank { item.usine } ?: item.usine).trim()
                val isUnassigned = rawFac.isBlank() || isPlinthe
                val facLabel = if (rawFac.isBlank()) "Sans usine (Plinthes / Divers)" else rawFac
                val facKey = if (rawFac.isBlank()) "__UNASSIGNED__" else rawFac.uppercase(Locale.ROOT)
                val fAcc = factoryMap.getOrPut(facKey) { FacAcc(usine = facLabel, isUnassigned = isUnassigned) }
                fAcc.m2Total += item.m2Total
                fAcc.cartons += item.cartons
                fAcc.caTotal += item.sousTotal

                val desig = formatCartItemDesignation(item, catalogProd)
                val artKey = "P|${desig.lowercase(Locale.ROOT)}"
                val aAcc = articleMap.getOrPut(artKey) { ArtAcc(designation = desig, isFreeLine = false) }
                aAcc.m2Total += item.m2Total
                aAcc.cartons += item.cartons
                aAcc.pieces += effectivePieces
                aAcc.caTotal += item.sousTotal
            }

            inv.lignesLibres.forEach { free ->
                val freeCat = resolveFreeLineCategory(free)
                val catKey = freeCat.lowercase(Locale.ROOT)
                val cAcc = categoryMap.getOrPut(catKey) { CatAcc(label = freeCat) }
                cAcc.itemsCount += 1
                cAcc.freeQty += free.quantite
                cAcc.caTotal += free.sousTotal

                val artKey = "F|${free.designation.trim().lowercase(Locale.ROOT)}"
                val aAcc = articleMap.getOrPut(artKey) { ArtAcc(designation = free.designation.trim(), isFreeLine = true) }
                aAcc.freeQty += free.quantite
                aAcc.caTotal += free.sousTotal
            }
        }

        return SalesBreakdownSummary(
            invoiceCount = realSales.count { !it.isAvoir },
            totalEncaisseTiroir = round2(totalEncaisse),
            totalCa = round2(totalCa),
            totalResteCredit = round2(totalCredit),
            totalM2 = round2(totalM2),
            totalCartons = totalCartons,
            totalPieces = totalPieces,
            plinthesCartons = plinthesCartons,
            plinthesPieces = plinthesPieces,
            plinthesCa = round2(plinthesCa),
            pieces120x60 = pieces120x60,
            cartons120x60 = cartons120x60,
            m2120x60 = round2(m2120x60),
            bySeller = sellerMap.entries.map { (name, acc) ->
                SellerSalesBreakdown(
                    vendeur = name,
                    invoiceCount = acc.invoiceCount,
                    encaisseTiroir = round2(acc.encaisse),
                    totalCa = round2(acc.ca),
                    totalM2 = round2(acc.m2),
                    resteCredit = round2(acc.credit)
                )
            }.sortedByDescending { it.encaisseTiroir },
            byCategory = categoryMap.values.map { acc ->
                CategorySalesBreakdown(
                    label = acc.label,
                    itemsCount = acc.itemsCount,
                    m2Total = round2(acc.m2Total),
                    cartons = acc.cartons,
                    pieces = acc.pieces,
                    freeQty = round2(acc.freeQty),
                    caTotal = round2(acc.caTotal)
                )
            }.sortedByDescending { it.caTotal },
            byDimension = dimensionMap.values.map { acc ->
                DimensionSalesBreakdown(
                    dimension = acc.dimension,
                    m2Total = round2(acc.m2Total),
                    cartons = acc.cartons,
                    pieces = acc.pieces,
                    caTotal = round2(acc.caTotal)
                )
            }.sortedWith(compareByDescending<DimensionSalesBreakdown> { it.m2Total }.thenByDescending { it.caTotal }),
            byFactory = factoryMap.values.map { acc ->
                FactorySalesBreakdown(
                    usine = acc.usine,
                    isUnassigned = acc.isUnassigned,
                    m2Total = round2(acc.m2Total),
                    cartons = acc.cartons,
                    caTotal = round2(acc.caTotal)
                )
            }.sortedWith(compareByDescending<FactorySalesBreakdown> { it.m2Total }.thenByDescending { it.caTotal }),
            topArticles = articleMap.values.map { acc ->
                ArticleSalesBreakdown(
                    designation = acc.designation,
                    isFreeLine = acc.isFreeLine,
                    freeQty = round2(acc.freeQty),
                    m2Total = round2(acc.m2Total),
                    cartons = acc.cartons,
                    pieces = acc.pieces,
                    caTotal = round2(acc.caTotal)
                )
            }.sortedByDescending { it.caTotal },
            totalReturnDeductions = round2(returnAudits.sumOf { it.amount }),
            returnDeductionAudits = returnAudits.sortedByDescending { it.amount },
            sequenceGaps = detectInvoiceSequenceGaps(invoices)
        )
    }

    /**
     * Detects skipped / deleted sequential invoice numbers (e.g., CAS-...-041 then CAS-...-043 -> missing 42).
     * Ignores Devis (DEV) and Avoirs (AVR) so normal quote numbering never creates false alarms.
     */
    fun detectInvoiceSequenceGaps(invoices: List<Invoice>): List<InvoiceSequenceGap> {
        val byPrefix = linkedMapOf<String, MutableSet<Int>>()
        val seqRegex = Regex("""^([A-Z]{2,5})-.*-(\d+)$""")
        invoices.asSequence()
            .filter { it.isRealSale }
            .forEach { inv ->
                val ref = inv.reference.trim().uppercase(Locale.ROOT)
                val match = seqRegex.matchEntire(ref) ?: return@forEach
                val prefix = match.groupValues[1]
                if (prefix == "DEV" || prefix == "AVR") return@forEach
                val seqNum = match.groupValues[2].toIntOrNull() ?: return@forEach
                if (seqNum > 0) {
                    byPrefix.getOrPut(prefix) { linkedSetOf() }.add(seqNum)
                }
            }
        val gaps = mutableListOf<InvoiceSequenceGap>()
        byPrefix.forEach { (prefix, numbers) ->
            if (numbers.size < 2) return@forEach
            val sorted = numbers.sorted()
            val minSeq = sorted.first()
            val maxSeq = sorted.last()
            // Guard against huge legacy jump ranges (e.g., manual test IDs 1..9999)
            if (maxSeq - minSeq > 500) return@forEach
            val missing = (minSeq..maxSeq).filter { it !in numbers }
            if (missing.isNotEmpty()) {
                gaps.add(
                    InvoiceSequenceGap(
                        prefix = prefix,
                        missingNumbers = missing,
                        fromSeq = minSeq,
                        toSeq = maxSeq
                    )
                )
            }
        }
        return gaps
    }

    fun serializeClosingReport(
        date: String,
        sellerName: String,
        sellerPhone: String,
        site: String,
        invoices: List<Invoice>,
        products: List<TileProduct>,
        extraCategoryMap: Map<String, String> = emptyMap()
    ): String {
        val targetDate = date.trim().take(10)
        val dayInvoices = if (targetDate.isBlank()) {
            invoices
        } else {
            invoices.filter { it.date.startsWith(targetDate) }
        }

        val productsById = products.associateBy { it.id }
        val exportedCatMap = linkedMapOf<String, String>()
        dayInvoices.forEach { inv ->
            inv.articles.forEach { item ->
                val cat = resolveProductCategory(item, productsById[item.productId], extraCategoryMap)
                if (item.productId.isNotBlank() && cat.isNotBlank()) {
                    exportedCatMap[item.productId] = cat
                }
            }
        }
        val summary = computeSalesBreakdown(dayInvoices, products, exportedCatMap)

        val root = JSONObject().apply {
            put("app", APP_TAG)
            put("version", REPORT_FORMAT_VERSION)
            put("date", targetDate.ifBlank { todayDateStr() })
            put("sellerName", sellerName.trim().ifBlank { "Vendeur" })
            put("sellerPhone", sellerPhone.trim())
            put("site", site.trim().ifBlank { "Depot Remchi" })
            put("generatedAt", nowIso())
            put("summary", JSONObject().apply {
                put("invoiceCount", summary.invoiceCount)
                put("totalEncaisseTiroir", summary.totalEncaisseTiroir)
                put("totalCa", summary.totalCa)
                put("totalResteCredit", summary.totalResteCredit)
                put("totalM2", summary.totalM2)
                put("totalCartons", summary.totalCartons)
                put("totalPieces", summary.totalPieces)
            })
            put("categoryMap", JSONObject().apply {
                exportedCatMap.forEach { (k, v) -> put(k, v) }
            })
            put("invoices", JSONArray().apply {
                dayInvoices.forEach { inv ->
                    put(invoiceToJson(inv))
                }
            })
        }
        return root.toString(2)
    }

    fun parseClosingReportJson(rawJson: String): ParsedClosingReport? {
        val trimmed = rawJson.trim()
        if (trimmed.isBlank()) return null
        return runCatching {
            val root = JSONObject(trimmed)
            val arr = root.optJSONArray("invoices") ?: return@runCatching null
            val catObj = root.optJSONObject("categoryMap")
            val catMap = buildMap<String, String> {
                if (catObj != null) {
                    val keys = catObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val v = catObj.optString(k, "").trim()
                        if (k.isNotBlank() && v.isNotBlank()) put(k, v)
                    }
                }
            }
            val parsedInvoices = buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val inv = jsonToInvoice(o)
                    if (inv.id.isNotBlank()) add(inv)
                }
            }
            val inferredDate = root.optString("date", "").trim()
                .ifBlank { parsedInvoices.firstOrNull()?.date?.take(10).orEmpty() }
                .ifBlank { todayDateStr() }
            ParsedClosingReport(
                date = inferredDate,
                sellerName = root.optString("sellerName", "Vendeur").ifBlank { "Vendeur" },
                sellerPhone = root.optString("sellerPhone", ""),
                site = root.optString("site", "Depot Remchi").ifBlank { "Depot Remchi" },
                generatedAt = root.optString("generatedAt", nowIso()),
                invoices = parsedInvoices,
                categoryMap = catMap
            )
        }.getOrNull()
    }

    fun mergeClosingReports(
        existingInvoices: List<Invoice>,
        reports: List<ParsedClosingReport>
    ): ClosingMergeResult {
        val seenIds = existingInvoices.map { it.id }.toMutableSet()
        val added = mutableListOf<Invoice>()
        val mergedCats = linkedMapOf<String, String>()
        var skipped = 0

        reports.forEach { report ->
            report.categoryMap.forEach { (k, v) ->
                if (k.isNotBlank() && v.isNotBlank()) mergedCats[k] = v
            }
            report.invoices.forEach { inv ->
                if (inv.id.isNotBlank() && seenIds.add(inv.id)) {
                    added.add(inv)
                } else {
                    skipped += 1
                }
            }
        }
        return ClosingMergeResult(
            newInvoicesOnly = added,
            mergedCategoryMap = mergedCats,
            duplicateSkippedCount = skipped
        )
    }

    fun saveClosingJsonFile(
        context: Context,
        fileName: String,
        jsonContent: String
    ): File {
        val dir = File(context.cacheDir, "cloture_reports").apply { mkdirs() }
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9_\\-.]"), "_")
        val file = File(dir, safeName)
        file.writeText(jsonContent, Charsets.UTF_8)
        return file
    }

    fun saveFileToPublicDownloads(
        context: Context,
        sourceFile: File,
        mimeType: String
    ): Result<String> = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, sourceFile.name)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/CASACERAM")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("MediaStore Downloads URI indisponible")
            resolver.openOutputStream(uri)?.use { out ->
                sourceFile.inputStream().use { input -> input.copyTo(out) }
            } ?: throw IllegalStateException("Flux écriture Downloads indisponible")
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            "Téléchargements/CASACERAM/${sourceFile.name}"
        } else {
            @Suppress("DEPRECATION")
            val dlDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "CASACERAM"
            ).apply { mkdirs() }
            val dest = File(dlDir, sourceFile.name)
            sourceFile.copyTo(dest, overwrite = true)
            dest.absolutePath
        }
    }

    private fun resolveProductCategory(
        item: CartItem,
        catalogProd: TileProduct?,
        extraCategoryMap: Map<String, String>
    ): String {
        val raw = catalogProd?.categorie?.trim()?.takeIf { it.isNotBlank() }
            ?: extraCategoryMap[item.productId]?.trim()?.takeIf { it.isNotBlank() }
            ?: inferCategoryFromItem(item)
        return formatCategoryLabel(raw)
    }

    private fun inferCategoryFromItem(item: CartItem): String {
        val n = item.name.lowercase(Locale.ROOT)
        return when {
            isPlinthe8x60(item.dimension) || isPlinthe8x45(item.dimension) ||
                n.contains("plinth") || n.contains("pleinth") -> "plinthe"
            n.contains("motif") -> "motif"
            n.contains("baguette") -> "baguette"
            n.contains("décor") || n.contains("decor") -> "décor"
            n.contains("faïence") || n.contains("faience") -> "faïence"
            n.contains("colle") -> "colle"
            else -> "sol"
        }
    }

    private fun resolveFreeLineCategory(line: FreeLineItem): String {
        val d = line.designation.lowercase(Locale.ROOT)
        return when {
            d.contains("baguette") -> "Baguette"
            d.contains("motif") -> "Motif"
            d.contains("plinth") || d.contains("pleinth") -> "Plinthe"
            d.contains("décor") || d.contains("decor") -> "Décor"
            d.contains("colle") || d.contains("joint") -> "Colle & Joint"
            d.contains("croisillon") -> "Accessoires"
            else -> "Divers / Accessoires"
        }
    }

    private fun formatCategoryLabel(raw: String): String {
        return when (raw.trim().lowercase(Locale.ROOT)) {
            "sol", "" -> "Dalle de Sol"
            "faience", "faïence" -> "Faïence"
            "plinthe", "plinthes" -> "Plinthe"
            "motif" -> "Motif"
            "baguette" -> "Baguette"
            "decor", "décor" -> "Décor"
            "colle" -> "Colle"
            else -> raw.trim().replaceFirstChar {
                if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString()
            }
        }
    }

    private fun invoiceToJson(inv: Invoice): JSONObject = JSONObject().apply {
        put("id", inv.id)
        put("reference", inv.reference)
        put("date", inv.date)
        put("vendeur", inv.vendeur)
        put("vendeurTel", inv.vendeurTel)
        put("magasin", inv.magasin)
        put("client", JSONObject().apply {
            put("id", inv.client.id ?: JSONObject.NULL)
            put("nom", inv.client.nom)
            put("tel", inv.client.tel)
            put("adresse", inv.client.adresse)
        })
        put("articles", JSONArray().apply {
            inv.articles.forEach { a ->
                put(JSONObject().apply {
                    put("id", a.id)
                    put("productId", a.productId)
                    put("name", a.name)
                    put("usine", a.usine)
                    put("dimension", a.dimension)
                    put("m2Carton", a.m2Carton)
                    put("pcs", a.pcs)
                    put("prixUnitaire", a.prixUnitaire)
                    put("prixAchat", a.prixAchat)
                    put("cartons", a.cartons)
                    put("pieces", a.pieces)
                    put("m2Total", a.m2Total)
                    put("sousTotal", a.sousTotal)
                    put("bain", a.bain)
                    put("calibre", a.calibre)
                    put("color", a.color)
                    put("colorName", a.colorName)
                    put("image", a.image)
                    put("prixPiece", a.prixPiece)
                    put("pricingUnit", a.pricingUnit)
                })
            }
        })
        put("lignesLibres", JSONArray().apply {
            inv.lignesLibres.forEach { f ->
                put(JSONObject().apply {
                    put("id", f.id)
                    put("designation", f.designation)
                    put("quantite", f.quantite)
                    put("unite", f.unite)
                    put("prixUnitaire", f.prixUnitaire)
                    put("sousTotal", f.sousTotal)
                })
            }
        })
        put("totalBrut", inv.totalBrut)
        put("remise", inv.remise)
        put("totalNet", inv.totalNet)
        put("montantPaye", inv.montantPaye)
        put("resteAPayer", inv.resteAPayer)
        put("modePaiement", inv.modePaiement)
        put("statut", inv.statut)
        put("notes", inv.notes)
        put("hidePrices", inv.hidePrices)
        put("hideDetails", inv.hideDetails)
        put("whatsappSentBeforePrint", inv.whatsappSentBeforePrint)
    }

    private fun jsonToInvoice(o: JSONObject): Invoice {
        val cObj = o.optJSONObject("client")
        val client = InvoiceClient(
            id = if (cObj == null || cObj.isNull("id")) null else cObj.optString("id"),
            nom = cObj?.optString("nom", "Client Passager") ?: "Client Passager",
            tel = cObj?.optString("tel", "") ?: "",
            adresse = cObj?.optString("adresse", "") ?: ""
        )
        val artArr = o.optJSONArray("articles") ?: JSONArray()
        val articles = buildList {
            for (i in 0 until artArr.length()) {
                val a = artArr.optJSONObject(i) ?: continue
                add(
                    CartItem(
                        id = a.optString("id"),
                        productId = a.optString("productId"),
                        name = a.optString("name"),
                        usine = a.optString("usine", ""),
                        dimension = a.optString("dimension", ""),
                        m2Carton = a.optDouble("m2Carton", 1.0),
                        pcs = a.optInt("pcs", 1),
                        prixUnitaire = a.optDouble("prixUnitaire", 0.0),
                        prixAchat = a.optDouble("prixAchat", 0.0),
                        cartons = a.optInt("cartons", 0),
                        pieces = a.optInt("pieces", 0),
                        m2Total = a.optDouble("m2Total", 0.0),
                        sousTotal = a.optDouble("sousTotal", 0.0),
                        bain = a.optString("bain", ""),
                        calibre = a.optString("calibre", ""),
                        color = a.optString("color", "#94a3b8"),
                        colorName = a.optString("colorName", ""),
                        image = a.optString("image", ""),
                        prixPiece = a.optDouble("prixPiece", 0.0),
                        pricingUnit = a.optString("pricingUnit", "carton").ifBlank { "carton" }
                    )
                )
            }
        }
        val freeArr = o.optJSONArray("lignesLibres") ?: JSONArray()
        val freeLines = buildList {
            for (i in 0 until freeArr.length()) {
                val f = freeArr.optJSONObject(i) ?: continue
                add(
                    FreeLineItem(
                        id = f.optString("id"),
                        designation = f.optString("designation"),
                        quantite = f.optDouble("quantite", 0.0),
                        unite = f.optString("unite", "u"),
                        prixUnitaire = f.optDouble("prixUnitaire", 0.0),
                        sousTotal = f.optDouble("sousTotal", 0.0)
                    )
                )
            }
        }
        return Invoice(
            id = o.optString("id"),
            reference = o.optString("reference"),
            date = o.optString("date"),
            vendeur = o.optString("vendeur", "Vendeur"),
            magasin = o.optString("magasin", "Depot Remchi"),
            client = client,
            articles = articles,
            lignesLibres = freeLines,
            totalBrut = o.optDouble("totalBrut", 0.0),
            remise = o.optDouble("remise", 0.0),
            totalNet = o.optDouble("totalNet", 0.0),
            montantPaye = o.optDouble("montantPaye", 0.0),
            resteAPayer = o.optDouble("resteAPayer", 0.0),
            modePaiement = o.optString("modePaiement", "Espèces"),
            statut = o.optString("statut", "Payé"),
            notes = o.optString("notes", ""),
            vendeurTel = o.optString("vendeurTel", ""),
            hidePrices = o.optBoolean("hidePrices", false),
            hideDetails = o.optBoolean("hideDetails", false),
            whatsappSentBeforePrint = o.optBoolean("whatsappSentBeforePrint", false)
        )
    }

    fun todayDateStr(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun nowIso(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }

    private fun round2(v: Double): Double = (v * 100.0).roundToInt() / 100.0
}

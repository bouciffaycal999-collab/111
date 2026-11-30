// Casaceram POS — Automatic Daily PDF Archive (Factures, Versements & État des Soldes)
package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Environment
import android.util.Log
import androidx.core.content.FileProvider
import com.example.data.model.CaisseMovement
import com.example.data.model.Customer
import com.example.data.model.Invoice
import com.example.data.model.StoreInfo
import com.example.data.model.Supplier
import com.example.data.model.VersementReceipt
import com.example.data.model.formatDa
import com.example.data.model.formatM2
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ArchivedPdfInfo(
    val relativePath: String,
    val fileName: String,
    val dayFolder: String,
    val category: String, // "facture" | "versement" | "etat_soldes"
    val sizeBytes: Long,
    val lastModifiedMs: Long
)

object DailyArchivePdfManager {
    private const val TAG = "DailyArchivePdfManager"
    private const val ROOT_DIR_NAME = "Casaceram_Archives"

    private fun todayFolderName(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun rootDir(context: Context): File {
        val base = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: context.filesDir
        val dir = File(base, ROOT_DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun dayDir(context: Context, day: String = todayFolderName()): File {
        val dir = File(rootDir(context), day)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun safeFileName(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(64).ifBlank { "doc" }

    fun archiveInvoicePdf(context: Context, invoice: Invoice, storeInfo: StoreInfo): File? {
        return runCatching {
            val day = invoice.date.take(10).takeIf { it.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) } ?: todayFolderName()
            val file = File(dayDir(context, day), "Facture_${safeFileName(invoice.reference)}.pdf")
            val doc = PdfDocument()
            val pageW = 595
            val pageH = 842
            var pageNum = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
            var canvas = page.canvas
            var y = 44f

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(15, 23, 42)
                textSize = 18f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(71, 85, 105)
                textSize = 10f
            }
            val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(15, 23, 42)
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(30, 41, 59)
                textSize = 10f
            }
            val linePaint = Paint().apply {
                color = Color.rgb(203, 213, 225)
                strokeWidth = 1f
            }

            canvas.drawText(storeInfo.nom.ifBlank { "CASACERAM" }, 36f, y, titlePaint)
            canvas.drawText("FACTURE #${invoice.reference}", 360f, y, boldPaint)
            y += 16f
            canvas.drawText("${storeInfo.adresse} • Tél: ${storeInfo.tel}", 36f, y, subPaint)
            canvas.drawText("Date: ${invoice.date.take(16).replace('T', ' ')}", 360f, y, subPaint)
            y += 14f
            canvas.drawText("Site: ${invoice.magasin} • Vendeur: ${invoice.vendeur}", 36f, y, subPaint)
            canvas.drawText("Statut: ${invoice.statut} (${invoice.modePaiement})", 360f, y, subPaint)
            y += 18f
            canvas.drawLine(36f, y, 559f, y, linePaint)
            y += 18f

            canvas.drawText("Client : ${invoice.client.nom}  ${invoice.client.tel}", 36f, y, boldPaint)
            if (invoice.destination.isNotBlank()) {
                y += 14f
                canvas.drawText("Destination / Chantier : ${invoice.destination}", 36f, y, subPaint)
            }
            y += 20f

            // Table Header
            canvas.drawText("Désignation", 36f, y, boldPaint)
            canvas.drawText("Qté / Surf.", 300f, y, boldPaint)
            canvas.drawText("P.U.", 415f, y, boldPaint)
            canvas.drawText("Total", 485f, y, boldPaint)
            y += 8f
            canvas.drawLine(36f, y, 559f, y, linePaint)
            y += 14f

            fun ensureSpace(needed: Float) {
                if (y + needed > pageH - 50f) {
                    doc.finishPage(page)
                    pageNum += 1
                    page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
                    canvas = page.canvas
                    y = 44f
                }
            }

            invoice.articles.forEach { item ->
                ensureSpace(22f)
                val label = "${item.name} (${item.dimension})".take(42)
                val qty = if (item.isSoldByPiece) {
                    "${item.pieces} pcs"
                } else {
                    val pStr = if (item.pieces > 0) "+${item.pieces}p" else ""
                    "${item.cartons} crt$pStr • ${formatM2(item.m2Total)} m²"
                }
                val pu = if (invoice.hidePrices) "-" else formatDa(if (item.isSoldByPiece && item.prixPiece > 0) item.prixPiece else item.prixUnitaire)
                val sub = if (invoice.hidePrices) "-" else formatDa(item.sousTotal)
                canvas.drawText(label, 36f, y, bodyPaint)
                canvas.drawText(qty.take(22), 300f, y, bodyPaint)
                canvas.drawText(pu, 415f, y, bodyPaint)
                canvas.drawText(sub, 485f, y, boldPaint)
                y += 17f
            }

            invoice.lignesLibres.forEach { fl ->
                ensureSpace(22f)
                canvas.drawText(fl.designation.take(42), 36f, y, bodyPaint)
                canvas.drawText("${fl.quantite} ${fl.unite}", 300f, y, bodyPaint)
                canvas.drawText(if (invoice.hidePrices) "-" else formatDa(fl.prixUnitaire), 415f, y, bodyPaint)
                canvas.drawText(if (invoice.hidePrices) "-" else formatDa(fl.sousTotal), 485f, y, boldPaint)
                y += 17f
            }

            ensureSpace(95f)
            y += 8f
            canvas.drawLine(36f, y, 559f, y, linePaint)
            y += 18f
            if (!invoice.hidePrices) {
                canvas.drawText("Total Brut : ${formatDa(invoice.totalBrut)}", 360f, y, bodyPaint)
                y += 15f
                if (invoice.remise > 0.0) {
                    canvas.drawText("Remise : -${formatDa(invoice.remise)}", 360f, y, bodyPaint)
                    y += 15f
                }
                canvas.drawText("TOTAL NET : ${formatDa(invoice.totalNet)}", 360f, y, titlePaint.apply { textSize = 13f })
                y += 16f
                canvas.drawText("Payé : ${formatDa(invoice.montantPaye)}   |   Reste : ${formatDa(invoice.resteAPayer)}", 360f, y, boldPaint)
            }

            doc.finishPage(page)
            FileOutputStream(file).use { doc.writeTo(it) }
            doc.close()
            file
        }.onFailure { Log.w(TAG, "Failed to archive invoice PDF: ${it.message}") }.getOrNull()
    }

    fun archiveVersementPdf(context: Context, receipt: VersementReceipt, storeInfo: StoreInfo): File? {
        return runCatching {
            val day = receipt.date.take(10).takeIf { it.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) } ?: todayFolderName()
            val timeTag = SimpleDateFormat("HHmmss", Locale.US).format(Date())
            val file = File(dayDir(context, day), "Versement_${safeFileName(receipt.customerName)}_$timeTag.pdf")
            val doc = PdfDocument()
            val page = doc.startPage(PdfDocument.PageInfo.Builder(595, 420, 1).create())
            val canvas = page.canvas
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(15, 23, 42)
                textSize = 18f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(15, 23, 42)
                textSize = 12f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(51, 65, 85)
                textSize = 11f
            }

            var y = 48f
            canvas.drawText("${storeInfo.nom.ifBlank { "CASACERAM" }} — REÇU DE VERSEMENT", 36f, y, titlePaint)
            y += 22f
            canvas.drawText("Date : ${receipt.date.take(16).replace('T', ' ')} • Encaissé par : ${receipt.auteur}", 36f, y, bodyPaint)
            y += 26f
            canvas.drawText("Client : ${receipt.customerName}  (${receipt.customerTel})", 36f, y, boldPaint)
            y += 24f
            canvas.drawText("Ancien Solde / Crédit : ${formatDa(receipt.ancienSolde)}", 36f, y, bodyPaint)
            y += 20f
            canvas.drawText("Montant Versé : ${formatDa(receipt.montant)}", 36f, y, titlePaint.apply { textSize = 15f })
            y += 22f
            canvas.drawText("Nouveau Solde Restant : ${formatDa(receipt.nouveauSolde)}", 36f, y, boldPaint)
            if (receipt.settledInvoiceRefs.isNotEmpty()) {
                y += 22f
                canvas.drawText("Factures réglées : ${receipt.settledInvoiceRefs.joinToString(", ")}", 36f, y, bodyPaint)
            }

            doc.finishPage(page)
            FileOutputStream(file).use { doc.writeTo(it) }
            doc.close()
            file
        }.onFailure { Log.w(TAG, "Failed to archive versement PDF: ${it.message}") }.getOrNull()
    }

    fun generateDailyEtatDesSoldesPdf(
        context: Context,
        storeInfo: StoreInfo,
        invoices: List<Invoice>,
        customers: List<Customer>,
        suppliers: List<Supplier>,
        caisseMovements: List<CaisseMovement>,
        day: String = todayFolderName()
    ): File? {
        return runCatching {
            val file = File(dayDir(context, day), "Etat_Soldes_$day.pdf")
            val doc = PdfDocument()
            val pageW = 595
            val pageH = 842
            var pageNum = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
            var canvas = page.canvas
            var y = 44f

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(15, 23, 42)
                textSize = 17f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(180, 83, 9)
                textSize = 12f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(15, 23, 42)
                textSize = 10.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(51, 65, 85)
                textSize = 10f
            }
            val linePaint = Paint().apply {
                color = Color.rgb(203, 213, 225)
                strokeWidth = 1f
            }

            fun ensureSpace(needed: Float) {
                if (y + needed > pageH - 45f) {
                    doc.finishPage(page)
                    pageNum += 1
                    page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
                    canvas = page.canvas
                    y = 44f
                }
            }

            val dayInvoices = invoices.filter { it.isRealSale && it.date.startsWith(day) }
            val dayCaisse = caisseMovements.filter { it.date.startsWith(day) }
            val daySalesTotal = dayInvoices.sumOf { it.totalNet }
            val dayPaidTotal = dayInvoices.sumOf { it.montantPaye }
            val dayEntrees = dayCaisse.filter { it.type == "entree" }.sumOf { it.montant }
            val daySorties = dayCaisse.filter { it.type == "sortie" }.sumOf { it.montant }
            val totalClientDebt = customers.sumOf { it.dette.coerceAtLeast(0.0) }
            val totalSupplierDebt = suppliers.sumOf { it.soldeDette }

            canvas.drawText("${storeInfo.nom.ifBlank { "CASACERAM" }} — ÉTAT DES SOLDES ($day)", 36f, y, titlePaint)
            y += 18f
            canvas.drawText(
                "Généré le ${SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE).format(Date())} • Sauvegarde Automatique",
                36f, y, bodyPaint
            )
            y += 16f
            canvas.drawLine(36f, y, 559f, y, linePaint)
            y += 20f

            // Summary KPIs
            canvas.drawText("1. RÉSUMÉ DU JOUR ($day)", 36f, y, sectionPaint)
            y += 18f
            canvas.drawText("Factures émises : ${dayInvoices.size}  •  Chiffre d'Affaires : ${formatDa(daySalesTotal)}", 36f, y, boldPaint)
            y += 15f
            canvas.drawText("Encaissé Ventes : ${formatDa(dayPaidTotal)}  •  Entrées Caisse : ${formatDa(dayEntrees)}  •  Sorties : ${formatDa(daySorties)}", 36f, y, bodyPaint)
            y += 15f
            canvas.drawText("Total Crédits Clients : ${formatDa(totalClientDebt)}  •  Solde Fournisseurs : ${formatDa(totalSupplierDebt)}", 36f, y, boldPaint)
            y += 22f

            // Today's Invoices
            ensureSpace(40f)
            canvas.drawText("2. FACTURES DU JOUR (${dayInvoices.size})", 36f, y, sectionPaint)
            y += 16f
            if (dayInvoices.isEmpty()) {
                canvas.drawText("Aucune facture enregistrée ce jour.", 36f, y, bodyPaint)
                y += 16f
            } else {
                dayInvoices.forEach { inv ->
                    ensureSpace(18f)
                    canvas.drawText(
                        "${inv.reference} • ${inv.client.nom.take(26)} • Net ${formatDa(inv.totalNet)} • Payé ${formatDa(inv.montantPaye)} • Reste ${formatDa(inv.resteAPayer)}",
                        36f, y, bodyPaint
                    )
                    y += 15f
                }
            }
            y += 12f

            // Client Debts
            val debtors = customers.filter { it.dette > 0.5 }.sortedByDescending { it.dette }
            ensureSpace(40f)
            canvas.drawText("3. ÉTAT DES SOLDES CLIENTS (${debtors.size} crédits ouverts)", 36f, y, sectionPaint)
            y += 16f
            if (debtors.isEmpty()) {
                canvas.drawText("Aucun crédit client ouvert.", 36f, y, bodyPaint)
                y += 16f
            } else {
                debtors.forEach { c ->
                    ensureSpace(18f)
                    canvas.drawText("${c.nom.take(30)} (${c.tel}) — Solde dû : ${formatDa(c.dette)} (Achats: ${formatDa(c.totalAchats)})", 36f, y, bodyPaint)
                    y += 15f
                }
            }
            y += 12f

            // Supplier Balances
            val activeSuppliers = suppliers.filter { kotlin.math.abs(it.soldeDette) > 0.5 || it.totalAchats > 0.5 }
            ensureSpace(40f)
            canvas.drawText("4. ÉTAT DES SOLDES FOURNISSEURS (${activeSuppliers.size})", 36f, y, sectionPaint)
            y += 16f
            if (activeSuppliers.isEmpty()) {
                canvas.drawText("Aucun solde fournisseur actif.", 36f, y, bodyPaint)
                y += 16f
            } else {
                activeSuppliers.forEach { s ->
                    ensureSpace(18f)
                    canvas.drawText("${s.nom.take(30)} (${s.usineRepresentee}) — Solde : ${formatDa(s.soldeDette)}", 36f, y, bodyPaint)
                    y += 15f
                }
            }

            doc.finishPage(page)
            FileOutputStream(file).use { doc.writeTo(it) }
            doc.close()
            file
        }.onFailure { Log.w(TAG, "Failed to generate État des Soldes PDF: ${it.message}") }.getOrNull()
    }

    fun listArchivedPdfs(context: Context): List<ArchivedPdfInfo> {
        val root = rootDir(context)
        val results = mutableListOf<ArchivedPdfInfo>()
        root.listFiles()?.filter { it.isDirectory }?.sortedByDescending { it.name }?.forEach { dayFolder ->
            dayFolder.listFiles()?.filter { it.isFile && it.name.endsWith(".pdf", ignoreCase = true) }
                ?.sortedByDescending { it.lastModified() }
                ?.forEach { file ->
                    val cat = when {
                        file.name.startsWith("Etat_Soldes", ignoreCase = true) -> "etat_soldes"
                        file.name.startsWith("Versement", ignoreCase = true) -> "versement"
                        else -> "facture"
                    }
                    results += ArchivedPdfInfo(
                        relativePath = "${dayFolder.name}/${file.name}",
                        fileName = file.name,
                        dayFolder = dayFolder.name,
                        category = cat,
                        sizeBytes = file.length(),
                        lastModifiedMs = file.lastModified()
                    )
                }
        }
        return results
    }

    fun resolveArchiveFile(context: Context, relativePath: String): File? {
        val clean = relativePath.trim().replace('\\', '/')
        if (clean.isBlank() || clean.contains("..") || clean.startsWith("/")) return null
        val root = rootDir(context).canonicalFile
        val candidate = File(root, clean).canonicalFile
        if (!candidate.path.startsWith(root.path)) return null
        return candidate.takeIf { it.exists() && it.isFile }
    }

    fun openOrSharePdf(context: Context, file: File) {
        runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = Intent.createChooser(intent, "Ouvrir / Partager ${file.name}").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }.onFailure { err ->
            Log.w(TAG, "Open PDF failed: ${err.message}")
        }
    }
}

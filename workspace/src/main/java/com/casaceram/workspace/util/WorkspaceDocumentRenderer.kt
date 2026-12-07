package com.casaceram.workspace.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.print.PrintAttributes
import androidx.core.content.FileProvider
import com.casaceram.workspace.data.*
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.abs

/**
 * Shared drawing primitives for executive-grade formatted PDFs, thermal 80mm tickets, and PNG receipts.
 */
private object DocPalette {
  val Cobalt = Color.parseColor("#18426E")
  val CobaltSoft = Color.parseColor("#E3ECF6")
  val Emerald = Color.parseColor("#135140")
  val EmeraldSoft = Color.parseColor("#E0F0EA")
  val Indigo = Color.parseColor("#3A2B6B")
  val IndigoSoft = Color.parseColor("#EAE6F5")

  val PageBg = Color.parseColor("#F5F8FC")
  val RowAlt = Color.parseColor("#EAF0F6")
  val Border = Color.parseColor("#B6C5D6")
  val Ink = Color.parseColor("#172738")
  val InkMuted = Color.parseColor("#4B6075")
  val OnHeader = Color.parseColor("#EDF3F9")
  val OnHeaderMuted = Color.parseColor("#C5D7EA")

  val Red = Color.parseColor("#C82828")
  val RedBg = Color.parseColor("#F8DADA")
  val Green = Color.parseColor("#0F7A46")
  val GreenBg = Color.parseColor("#D5EFE1")
  val Amber = Color.parseColor("#B54D10")
  val AmberBg = Color.parseColor("#F8E2D0")
}

private fun paintText(color: Int, size: Float, bold: Boolean = false, align: Paint.Align = Paint.Align.LEFT) =
  Paint(Paint.ANTI_ALIAS_FLAG).apply {
    this.color = color
    textSize = size
    textAlign = align
    typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
  }

private fun paintFill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
  this.color = color
  style = Paint.Style.FILL
}

private fun paintStroke(color: Int, width: Float = 1f, dashed: Boolean = false) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
  this.color = color
  style = Paint.Style.STROKE
  strokeWidth = width
  if (dashed) pathEffect = DashPathEffect(floatArrayOf(4f, 3f), 0f)
}

private fun drawA4HeaderBanner(
  c: Canvas,
  pageW: Int,
  accentColor: Int,
  companyName: String,
  companyPhone: String,
  companyAddress: String,
  docTypeBadge: String,
  subtitle: String,
  dateRight: String
): Float {
  // Subtle page background wash
  c.drawRect(0f, 0f, pageW.toFloat(), 96f, paintFill(accentColor))
  // Geometric W Monogram Emblem
  val badgeRect = RectF(28f, 20f, 76f, 68f)
  c.drawRoundRect(badgeRect, 12f, 12f, paintFill(Color.argb(42, 237, 243, 249)))
  c.drawRoundRect(badgeRect, 12f, 12f, paintStroke(Color.argb(120, 237, 243, 249), 1.4f))
  c.drawText("W", 52f, 54f, paintText(DocPalette.OnHeader, 28f, bold = true, align = Paint.Align.CENTER))

  c.drawText(companyName.uppercase(Locale.FRENCH).take(34), 88f, 40f, paintText(DocPalette.OnHeader, 17f, bold = true))
  val contactLine = listOf(companyPhone, companyAddress).filter { it.isNotBlank() }.joinToString("  •  ")
  if (contactLine.isNotBlank()) {
    c.drawText(contactLine.take(54), 88f, 58f, paintText(DocPalette.OnHeaderMuted, 9.5f))
  }
  c.drawText(subtitle.take(58), 88f, 76f, paintText(DocPalette.OnHeader, 10.5f, bold = true))

  // Right document type pill
  val pillW = 164f
  val pillRect = RectF(pageW - 28f - pillW, 20f, pageW - 28f, 44f)
  c.drawRoundRect(pillRect, 12f, 12f, paintFill(Color.argb(48, 237, 243, 249)))
  c.drawText(docTypeBadge, pillRect.centerX(), 36f, paintText(DocPalette.OnHeader, 9.5f, bold = true, align = Paint.Align.CENTER))
  c.drawText(dateRight, pageW - 28f, 64f, paintText(DocPalette.OnHeaderMuted, 9f, align = Paint.Align.RIGHT))
  return 112f
}

private fun drawKpiBox(
  c: Canvas,
  rect: RectF,
  bgColor: Int,
  borderColor: Int,
  label: String,
  value: String,
  valueColor: Int,
  voyantColor: Int? = null
) {
  c.drawRoundRect(rect, 10f, 10f, paintFill(bgColor))
  c.drawRoundRect(rect, 10f, 10f, paintStroke(borderColor, 1f))
  var labelX = rect.left + 10f
  if (voyantColor != null) {
    c.drawCircle(rect.left + 15f, rect.top + 15f, 4.5f, paintFill(voyantColor))
    labelX += 11f
  }
  c.drawText(label, labelX, rect.top + 18f, paintText(DocPalette.InkMuted, 8.2f, bold = true))
  c.drawText(value, rect.left + 10f, rect.bottom - 12f, paintText(valueColor, 12.5f, bold = true))
}

private fun drawA4Footer(c: Canvas, pageW: Int, pageH: Int, pageNum: Int, signatureLeft: String, signatureRight: String) {
  val yLine = pageH - 58f
  c.drawLine(28f, yLine, pageW - 28f, yLine, paintStroke(DocPalette.Border, 0.8f))
  c.drawText(signatureLeft, 32f, yLine + 16f, paintText(DocPalette.InkMuted, 8.5f, bold = true))
  c.drawText(signatureRight, pageW - 32f, yLine + 16f, paintText(DocPalette.InkMuted, 8.5f, bold = true, align = Paint.Align.RIGHT))
  c.drawText(
    "Workspace • Édité le ${formatShortDate(nowIso())}   |   Page $pageNum",
    pageW / 2f,
    pageH - 18f,
    paintText(DocPalette.InkMuted, 8f, align = Paint.Align.CENTER)
  )
}

private fun drawThermalKeyValue(c: Canvas, leftX: Float, rightX: Float, y: Float, label: String, value: String, bold: Boolean = false) {
  c.drawText(label, leftX, y, paintText(DocPalette.Ink, if (bold) 8.5f else 7.8f, bold = bold))
  c.drawText(value, rightX, y, paintText(DocPalette.Ink, if (bold) 8.8f else 7.8f, bold = bold, align = Paint.Align.RIGHT))
}

// ── 1. CAISSE PRINT MANAGER (Executive A4 Report & Crisp 80mm Ticket) ──────

object CaissePrintManager {
  fun printPeriodReport(
    context: Context,
    report: PeriodCaisseReport,
    settings: WorkspaceSettings,
    storesById: Map<String, StoreInfo>,
    thermal80mm: Boolean
  ): Boolean = runCatching {
    val file = File(context.cacheDir, "caisse_report_${System.currentTimeMillis()}.pdf")
    if (thermal80mm) {
      buildThermalCaisseTicket(file, report, settings, storesById)
      WorkspaceSystemActions.launchPdfPrint(context, file, "Ticket_Caisse_${report.startKey}", PrintAttributes.MediaSize.ISO_A7, monochrome = true)
    } else {
      buildExecutiveA4CaisseReport(file, report, settings, storesById)
      WorkspaceSystemActions.launchPdfPrint(context, file, "Rapport_Caisse_${report.startKey}", PrintAttributes.MediaSize.ISO_A4, monochrome = false)
    }
    true
  }.getOrDefault(false)

  private fun buildExecutiveA4CaisseReport(
    file: File,
    report: PeriodCaisseReport,
    settings: WorkspaceSettings,
    storesById: Map<String, StoreInfo>
  ) {
    val doc = PdfDocument()
    val pageW = 595
    val pageH = 842
    val margin = 28f
    val contentW = pageW - margin * 2f

    val periodStr = if (report.startKey == report.endKey) {
      "Journée du ${DateKeyUtils.formatFrenchLong(report.startKey)}"
    } else {
      "${report.period.label} : ${DateKeyUtils.formatFrenchShort(report.startKey)} → ${DateKeyUtils.formatFrenchShort(report.endKey)}"
    }

    var pageNum = 1
    var page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
    var c = page.canvas
    var y = drawA4HeaderBanner(
      c, pageW, DocPalette.Cobalt,
      settings.companyName, settings.companyPhone, settings.companyAddress,
      "RAPPORT CAISSE", "${report.storeName} • $periodStr",
      "Généré le ${DateKeyUtils.formatFrenchShort(DateKeyUtils.todayKey())}"
    )

    fun ensureSpace(needed: Float) {
      if (y + needed > pageH - 72f) {
        drawA4Footer(c, pageW, pageH, pageNum, "Visa Responsable Dépôt", "Cachet & Signature")
        doc.finishPage(page)
        pageNum++
        page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
        c = page.canvas
        y = 36f
      }
    }

    // 4-Column KPI Strip
    val gap = 8f
    val cardW = (contentW - gap * 3f) / 4f
    val cardH = 52f
    drawKpiBox(c, RectF(margin, y, margin + cardW, y + cardH), DocPalette.CobaltSoft, DocPalette.Border, "BONS (${report.bons.size})", formatDa(report.bonsTotal), DocPalette.Cobalt)
    drawKpiBox(c, RectF(margin + (cardW + gap), y, margin + cardW * 2 + gap, y + cardH), DocPalette.GreenBg, DocPalette.Green, "AJOUTS (+)", formatDa(report.additionsTotal), DocPalette.Green, DocPalette.Green)
    drawKpiBox(c, RectF(margin + (cardW + gap) * 2, y, margin + cardW * 3 + gap * 2, y + cardH), DocPalette.RedBg, DocPalette.Red, "RETRAITS (-)", formatDa(report.subtractionsTotal), DocPalette.Red, DocPalette.Red)
    val netPositive = report.netCaisse >= 0
    drawKpiBox(
      c, RectF(margin + (cardW + gap) * 3, y, margin + contentW, y + cardH),
      DocPalette.Cobalt, DocPalette.Cobalt, "CAISSE NETTE", formatDa(report.netCaisse),
      DocPalette.OnHeader, if (netPositive) DocPalette.Green else DocPalette.Red
    )
    // Re-draw label in light tint for dark net card
    c.drawRoundRect(RectF(margin + (cardW + gap) * 3, y, margin + contentW, y + cardH), 10f, 10f, paintFill(DocPalette.Cobalt))
    c.drawCircle(margin + (cardW + gap) * 3 + 14f, y + 15f, 4.5f, paintFill(if (netPositive) Color.parseColor("#34D399") else Color.parseColor("#F87171")))
    c.drawText("CAISSE NETTE", margin + (cardW + gap) * 3 + 24f, y + 18f, paintText(DocPalette.OnHeaderMuted, 8.2f, bold = true))
    c.drawText(formatDa(report.netCaisse), margin + (cardW + gap) * 3 + 10f, y + cardH - 12f, paintText(DocPalette.OnHeader, 12.5f, bold = true))
    y += cardH + 10f

    // Delivery Status Strip with LED dot
    val statusBg = if (report.allItemsDelivered) DocPalette.GreenBg else DocPalette.RedBg
    val statusFg = if (report.allItemsDelivered) DocPalette.Green else DocPalette.Red
    val statusRect = RectF(margin, y, margin + contentW, y + 26f)
    c.drawRoundRect(statusRect, 8f, 8f, paintFill(statusBg))
    c.drawRoundRect(statusRect, 8f, 8f, paintStroke(statusFg, 0.9f))
    c.drawCircle(margin + 14f, y + 13f, 5f, paintFill(statusFg))
    val statusText = if (report.allItemsDelivered) {
      "STATUT LIVRAISON : TOUTE LA MARCHANDISE EST LIVRÉE COMPLÈTE ✓"
    } else {
      "ATTENTION : ${report.incompleteBonsCount} BON(S) INCOMPLET(S) OU ARTICLES MANQUANTS"
    }
    c.drawText(statusText, margin + 26f, y + 16.5f, paintText(statusFg, 9.2f, bold = true))
    y += 38f

    // Per-Showroom Table (when multiple showrooms)
    if (report.perStore.size > 1) {
      c.drawText("VENTILATION PAR SHOWROOM", margin, y, paintText(DocPalette.Cobalt, 10f, bold = true))
      y += 6f
      val hdrRect = RectF(margin, y, margin + contentW, y + 22f)
      c.drawRect(hdrRect, paintFill(DocPalette.Cobalt))
      c.drawText("Showroom", margin + 8f, y + 14.5f, paintText(DocPalette.OnHeader, 8.8f, bold = true))
      c.drawText("Bons", margin + 210f, y + 14.5f, paintText(DocPalette.OnHeader, 8.8f, bold = true, align = Paint.Align.RIGHT))
      c.drawText("Total Bons", margin + 320f, y + 14.5f, paintText(DocPalette.OnHeader, 8.8f, bold = true, align = Paint.Align.RIGHT))
      c.drawText("Ajustements", margin + 425f, y + 14.5f, paintText(DocPalette.OnHeader, 8.8f, bold = true, align = Paint.Align.RIGHT))
      c.drawText("Caisse Nette", margin + contentW - 8f, y + 14.5f, paintText(DocPalette.OnHeader, 8.8f, bold = true, align = Paint.Align.RIGHT))
      y += 22f

      report.perStore.forEachIndexed { idx, sb ->
        val rowRect = RectF(margin, y, margin + contentW, y + 22f)
        c.drawRect(rowRect, paintFill(if (idx % 2 == 0) DocPalette.PageBg else DocPalette.RowAlt))
        c.drawRect(rowRect, paintStroke(DocPalette.Border, 0.5f))
        c.drawText(sb.store.name.take(26), margin + 8f, y + 14.5f, paintText(DocPalette.Ink, 9f, bold = true))
        c.drawText("${sb.bonsCount}", margin + 210f, y + 14.5f, paintText(DocPalette.InkMuted, 9f, align = Paint.Align.RIGHT))
        c.drawText(formatDa(sb.bonsTotal), margin + 320f, y + 14.5f, paintText(DocPalette.Ink, 9f, align = Paint.Align.RIGHT))
        c.drawText(formatDa(sb.adjustmentsNet), margin + 425f, y + 14.5f, paintText(if (sb.adjustmentsNet >= 0) DocPalette.Green else DocPalette.Red, 9f, align = Paint.Align.RIGHT))
        c.drawText(formatDa(sb.netCaisse), margin + contentW - 8f, y + 14.5f, paintText(DocPalette.Cobalt, 9.2f, bold = true, align = Paint.Align.RIGHT))
        y += 22f
      }
      y += 14f
    }

    // Bons d'Achat Detailed Table
    ensureSpace(46f)
    c.drawText("DÉTAIL DES BONS D'ACHAT (${report.bons.size})", margin, y, paintText(DocPalette.Cobalt, 10f, bold = true))
    y += 6f
    c.drawRect(RectF(margin, y, margin + contentW, y + 22f), paintFill(DocPalette.Cobalt))
    c.drawText("Date", margin + 6f, y + 14.5f, paintText(DocPalette.OnHeader, 8.5f, bold = true))
    c.drawText("Showroom", margin + 74f, y + 14.5f, paintText(DocPalette.OnHeader, 8.5f, bold = true))
    c.drawText("Client / Réf & Note", margin + 172f, y + 14.5f, paintText(DocPalette.OnHeader, 8.5f, bold = true))
    c.drawText("Statut", margin + 392f, y + 14.5f, paintText(DocPalette.OnHeader, 8.5f, bold = true))
    c.drawText("Montant", margin + contentW - 6f, y + 14.5f, paintText(DocPalette.OnHeader, 8.5f, bold = true, align = Paint.Align.RIGHT))
    y += 22f

    report.bons.forEachIndexed { idx, b ->
      val hasExtraLine = b.note.isNotBlank() || b.isDeferredPickup
      val rowH = if (hasExtraLine) 32f else 22f
      ensureSpace(rowH + 4f)
      val rowRect = RectF(margin, y, margin + contentW, y + rowH)
      c.drawRect(rowRect, paintFill(if (idx % 2 == 0) DocPalette.PageBg else DocPalette.RowAlt))
      c.drawRect(rowRect, paintStroke(DocPalette.Border, 0.5f))

      val storeName = storesById[b.storeId]?.name?.take(14) ?: "-"
      val label = listOf(b.bonRef.takeIf { it.isNotBlank() }?.let { "#$it" }, b.clientName.takeIf { it.isNotBlank() })
        .filterNotNull().joinToString(" • ").ifBlank { "Bon d'achat" }

      c.drawText(DateKeyUtils.formatFrenchShort(b.bonDate), margin + 6f, y + 14f, paintText(DocPalette.Ink, 8.5f))
      c.drawText(storeName, margin + 74f, y + 14f, paintText(DocPalette.InkMuted, 8.5f, bold = true))
      c.drawText(label.take(34), margin + 172f, y + 14f, paintText(DocPalette.Ink, 8.8f, bold = true))
      val stColor = if (b.hasDeliveryIssue) DocPalette.Red else DocPalette.Green
      c.drawCircle(margin + 396f, y + 11f, 3.5f, paintFill(stColor))
      c.drawText(if (b.hasDeliveryIssue) "Incomplet" else "Complet", margin + 404f, y + 14f, paintText(stColor, 8.2f, bold = true))
      c.drawText(formatDa(b.amount), margin + contentW - 6f, y + 14f, paintText(DocPalette.Ink, 9f, bold = true, align = Paint.Align.RIGHT))

      if (hasExtraLine) {
        val sub = buildString {
          if (b.isDeferredPickup) append("Retrait le ${DateKeyUtils.formatFrenchShort(b.pickupDate)}")
          if (b.isDeferredPickup && b.note.isNotBlank()) append("  •  ")
          if (b.note.isNotBlank()) append(b.note.take(52))
        }
        c.drawText(sub, margin + 172f, y + 26f, paintText(DocPalette.Amber, 7.8f))
      }
      y += rowH
    }

    if (report.adjustments.isNotEmpty()) {
      y += 14f
      ensureSpace(46f)
      c.drawText("AJUSTEMENTS DE CAISSE (${report.adjustments.size})", margin, y, paintText(DocPalette.Cobalt, 10f, bold = true))
      y += 6f
      c.drawRect(RectF(margin, y, margin + contentW, y + 22f), paintFill(DocPalette.Cobalt))
      c.drawText("Date", margin + 6f, y + 14.5f, paintText(DocPalette.OnHeader, 8.5f, bold = true))
      c.drawText("Showroom", margin + 74f, y + 14.5f, paintText(DocPalette.OnHeader, 8.5f, bold = true))
      c.drawText("Motif & Note", margin + 172f, y + 14.5f, paintText(DocPalette.OnHeader, 8.5f, bold = true))
      c.drawText("Montant", margin + contentW - 6f, y + 14.5f, paintText(DocPalette.OnHeader, 8.5f, bold = true, align = Paint.Align.RIGHT))
      y += 22f

      report.adjustments.forEachIndexed { idx, a ->
        ensureSpace(24f)
        val rowRect = RectF(margin, y, margin + contentW, y + 22f)
        c.drawRect(rowRect, paintFill(if (idx % 2 == 0) DocPalette.PageBg else DocPalette.RowAlt))
        c.drawRect(rowRect, paintStroke(DocPalette.Border, 0.5f))
        val isAdd = a.direction == AdjustmentDirection.ADD
        val amtColor = if (isAdd) DocPalette.Green else DocPalette.Red
        val desc = a.reason + if (a.note.isNotBlank()) " — ${a.note.take(32)}" else ""
        c.drawText(DateKeyUtils.formatFrenchShort(a.dateKey), margin + 6f, y + 14.5f, paintText(DocPalette.Ink, 8.5f))
        c.drawText((storesById[a.storeId]?.name ?: "-").take(14), margin + 74f, y + 14.5f, paintText(DocPalette.InkMuted, 8.5f))
        c.drawText(desc.take(44), margin + 172f, y + 14.5f, paintText(DocPalette.Ink, 8.5f))
        c.drawText((if (isAdd) "+" else "-") + formatDa(a.amount), margin + contentW - 6f, y + 14.5f, paintText(amtColor, 9f, bold = true, align = Paint.Align.RIGHT))
        y += 22f
      }
    }

    drawA4Footer(c, pageW, pageH, pageNum, "Visa Responsable Dépôt", "Cachet & Signature")
    doc.finishPage(page)
    FileOutputStream(file).use { doc.writeTo(it) }
    doc.close()
  }

  private fun buildThermalCaisseTicket(
    file: File,
    report: PeriodCaisseReport,
    settings: WorkspaceSettings,
    storesById: Map<String, StoreInfo>
  ) {
    val doc = PdfDocument()
    val pageW = 226
    val pageH = (340 + report.bons.size * 26 + report.adjustments.size * 22 + report.perStore.size * 14).coerceAtLeast(380)
    val left = 10f
    val right = pageW - 10f
    val page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, 1).create())
    val c = page.canvas
    var y = 20f

    // Framed Thermal Header
    c.drawRoundRect(RectF(left, 8f, right, 54f), 6f, 6f, paintStroke(DocPalette.Ink, 1.3f))
    c.drawText(settings.companyName.uppercase(Locale.FRENCH).take(22), pageW / 2f, 25f, paintText(DocPalette.Ink, 10.5f, bold = true, align = Paint.Align.CENTER))
    c.drawText("TICKET CAISSE • ${report.period.label.uppercase(Locale.FRENCH)}", pageW / 2f, 38f, paintText(DocPalette.Ink, 8f, bold = true, align = Paint.Align.CENTER))
    c.drawText(report.storeName.take(26), pageW / 2f, 49f, paintText(DocPalette.InkMuted, 7.5f, align = Paint.Align.CENTER))
    y = 68f

    val dateRange = if (report.startKey == report.endKey) DateKeyUtils.formatFrenchShort(report.startKey)
    else "${DateKeyUtils.formatFrenchShort(report.startKey)} - ${DateKeyUtils.formatFrenchShort(report.endKey)}"
    drawThermalKeyValue(c, left, right, y, "Période :", dateRange, bold = true)
    y += 12f
    drawThermalKeyValue(c, left, right, y, "Livraison :", if (report.allItemsDelivered) "TOUT LIVRÉ ✓" else "${report.incompleteBonsCount} INCOMPLET(S)", bold = true)
    y += 8f
    c.drawLine(left, y, right, y, paintStroke(DocPalette.Ink, 0.8f, dashed = true))
    y += 14f

    drawThermalKeyValue(c, left, right, y, "Total Bons (${report.bons.size})", formatDa(report.bonsTotal))
    y += 12f
    drawThermalKeyValue(c, left, right, y, "Ajouts (+)", formatDa(report.additionsTotal))
    y += 12f
    drawThermalKeyValue(c, left, right, y, "Retraits (-)", formatDa(report.subtractionsTotal))
    y += 8f

    // Highlighted Total Box
    c.drawRoundRect(RectF(left, y, right, y + 24f), 5f, 5f, paintFill(DocPalette.Ink))
    c.drawText("CAISSE NETTE", left + 8f, y + 15.5f, paintText(DocPalette.OnHeader, 8.8f, bold = true))
    c.drawText(formatDa(report.netCaisse), right - 8f, y + 15.5f, paintText(DocPalette.OnHeader, 9.5f, bold = true, align = Paint.Align.RIGHT))
    y += 36f

    if (report.perStore.size > 1) {
      c.drawText("PAR SHOWROOM", left, y, paintText(DocPalette.Ink, 8f, bold = true))
      y += 12f
      report.perStore.forEach { sb ->
        drawThermalKeyValue(c, left, right, y, "${sb.store.name.take(14)} (${sb.bonsCount})", formatDa(sb.netCaisse))
        y += 12f
      }
      c.drawLine(left, y, right, y, paintStroke(DocPalette.Ink, 0.7f, dashed = true))
      y += 12f
    }

    c.drawText("BONS D'ACHAT", left, y, paintText(DocPalette.Ink, 8f, bold = true))
    y += 12f
    report.bons.forEach { b ->
      val ref = (storesById[b.storeId]?.name?.take(7) ?: "") + " " + b.bonRef.ifBlank { b.clientName.ifBlank { "Bon" } }
      drawThermalKeyValue(c, left, right, y, ref.trim().take(18), formatDa(b.amount), bold = true)
      y += 10f
      val sub = DateKeyUtils.formatFrenchShort(b.bonDate) + if (b.hasDeliveryIssue) " [MANQUANT]" else " ✓"
      c.drawText(sub, left + 4f, y, paintText(DocPalette.InkMuted, 7f))
      y += 13f
    }

    if (report.adjustments.isNotEmpty()) {
      c.drawLine(left, y, right, y, paintStroke(DocPalette.Ink, 0.7f, dashed = true))
      y += 12f
      c.drawText("AJUSTEMENTS", left, y, paintText(DocPalette.Ink, 8f, bold = true))
      y += 12f
      report.adjustments.forEach { a ->
        val s = if (a.direction == AdjustmentDirection.ADD) "+" else "-"
        drawThermalKeyValue(c, left, right, y, a.reason.take(16), "$s${formatDa(a.amount)}")
        y += 12f
      }
    }

    y += 8f
    c.drawLine(left, y, right, y, paintStroke(DocPalette.Ink, 0.8f, dashed = true))
    y += 12f
    c.drawText("Édité le ${formatShortDate(nowIso())}", pageW / 2f, y, paintText(DocPalette.InkMuted, 7f, align = Paint.Align.CENTER))

    doc.finishPage(page)
    FileOutputStream(file).use { doc.writeTo(it) }
    doc.close()
  }
}

// ── 2. CLIENT PRINT MANAGER (Formatted Receipt 80mm/A5/A4 & Relevé A4) ─────

object ClientPrintManager {
  fun printOperationReceipt(
    context: Context,
    summary: ClientOperationSummary,
    settings: WorkspaceSettings,
    paper: ReceiptPaperFormat = settings.clientPaperFormat
  ): Boolean = runCatching {
    val file = File(context.cacheDir, "client_receipt_${System.currentTimeMillis()}.pdf")
    val doc = PdfDocument()
    val isThermal = paper == ReceiptPaperFormat.THERMAL_80MM
    val (pageW, pageH) = when (paper) {
      ReceiptPaperFormat.THERMAL_80MM -> 226 to 360
      ReceiptPaperFormat.A5 -> 420 to 595
      ReceiptPaperFormat.A4 -> 595 to 842
    }
    val page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, 1).create())
    val c = page.canvas
    val isVers = summary.movement.type == "versement"
    val opTitle = if (isVers) "REÇU DE VERSEMENT / AVANCE" else "BON MARCHANDISE CRÉDIT"
    val isRedNew = summary.newSolde > 0.005

    if (isThermal) {
      val left = 10f
      val right = pageW - 10f
      c.drawRoundRect(RectF(left, 8f, right, 54f), 6f, 6f, paintStroke(DocPalette.Ink, 1.3f))
      c.drawText(settings.companyName.uppercase(Locale.FRENCH).take(22), pageW / 2f, 24f, paintText(DocPalette.Ink, 10.5f, bold = true, align = Paint.Align.CENTER))
      if (settings.companyPhone.isNotBlank()) {
        c.drawText("Tél : ${settings.companyPhone}", pageW / 2f, 36f, paintText(DocPalette.InkMuted, 7.5f, align = Paint.Align.CENTER))
      }
      c.drawText(opTitle.take(26), pageW / 2f, 48f, paintText(DocPalette.Ink, 7.8f, bold = true, align = Paint.Align.CENTER))

      var y = 70f
      drawThermalKeyValue(c, left, right, y, "Client :", summary.client.nom.take(18), bold = true)
      y += 13f
      if (summary.client.chantierOuProjet.isNotBlank()) {
        drawThermalKeyValue(c, left, right, y, "Chantier :", summary.client.chantierOuProjet.take(18))
        y += 12f
      }
      drawThermalKeyValue(c, left, right, y, "Date :", formatShortDate(summary.movement.createdAt))
      y += 12f
      if (summary.movement.bonRef.isNotBlank()) {
        drawThermalKeyValue(c, left, right, y, "Réf Bon :", "#${summary.movement.bonRef}")
        y += 12f
      }
      c.drawLine(left, y, right, y, paintStroke(DocPalette.Ink, 0.8f, dashed = true))
      y += 14f

      drawThermalKeyValue(c, left, right, y, "Ancien solde", formatClientSoldeLabel(summary.previousSolde))
      y += 13f
      drawThermalKeyValue(c, left, right, y, if (isVers) "Montant versé" else "Montant bon", formatDa(summary.movement.amount), bold = true)
      y += 13f
      if (!isVers && summary.movement.paidNow > 0.0) {
        drawThermalKeyValue(c, left, right, y, "Payé comptant", formatDa(summary.movement.paidNow))
        y += 13f
      }
      y += 4f
      c.drawRoundRect(RectF(left, y, right, y + 28f), 6f, 6f, paintFill(DocPalette.Ink))
      c.drawText("NOUVEAU SOLDE", left + 8f, y + 11f, paintText(DocPalette.OnHeaderMuted, 6.8f, bold = true))
      c.drawText(formatClientSoldeLabel(summary.newSolde), right - 8f, y + 22f, paintText(DocPalette.OnHeader, 8.8f, bold = true, align = Paint.Align.RIGHT))
      y += 40f

      if (summary.movement.note.isNotBlank()) {
        c.drawText("Note : ${summary.movement.note.take(32)}", left, y, paintText(DocPalette.InkMuted, 7.4f))
        y += 14f
      }
      c.drawLine(left, y, right, y, paintStroke(DocPalette.Ink, 0.7f, dashed = true))
      y += 14f
      c.drawText("Merci pour votre confiance", pageW / 2f, y, paintText(DocPalette.InkMuted, 7.5f, align = Paint.Align.CENTER))
    } else {
      val margin = 28f
      val contentW = pageW - margin * 2f
      var y = drawA4HeaderBanner(
        c, pageW, DocPalette.Emerald,
        settings.companyName, settings.companyPhone, settings.companyAddress,
        if (isVers) "REÇU VERSEMENT" else "BON CRÉDIT",
        opTitle,
        formatShortDate(summary.movement.createdAt)
      )

      // Client Details Box
      val infoRect = RectF(margin, y, margin + contentW, y + 66f)
      c.drawRoundRect(infoRect, 10f, 10f, paintFill(DocPalette.EmeraldSoft))
      c.drawRoundRect(infoRect, 10f, 10f, paintStroke(DocPalette.Border, 1f))
      c.drawText("CLIENT", margin + 12f, y + 18f, paintText(DocPalette.Emerald, 8.5f, bold = true))
      c.drawText(summary.client.nom, margin + 12f, y + 36f, paintText(DocPalette.Ink, 14f, bold = true))
      val extraInfo = listOf(
        summary.client.chantierOuProjet.takeIf { it.isNotBlank() }?.let { "Chantier : $it" },
        summary.client.primaryPhone.takeIf { it.isNotBlank() }?.let { "Tél : $it" },
        summary.movement.bonRef.takeIf { it.isNotBlank() }?.let { "N° Bon : #$it" }
      ).filterNotNull().joinToString("   •   ")
      if (extraInfo.isNotBlank()) {
        c.drawText(extraInfo, margin + 12f, y + 54f, paintText(DocPalette.InkMuted, 9.5f))
      }
      y += 82f

      // Financial Summary Table Box
      val boxRect = RectF(margin, y, margin + contentW, y + (if (!isVers && summary.movement.paidNow > 0) 144f else 118f))
      c.drawRoundRect(boxRect, 12f, 12f, paintFill(DocPalette.PageBg))
      c.drawRoundRect(boxRect, 12f, 12f, paintStroke(DocPalette.Border, 1f))
      var ry = y + 24f
      c.drawText("Ancien solde", margin + 14f, ry, paintText(DocPalette.InkMuted, 10.5f))
      c.drawText(formatClientSoldeLabel(summary.previousSolde), margin + contentW - 14f, ry, paintText(DocPalette.Ink, 11f, bold = true, align = Paint.Align.RIGHT))
      ry += 26f
      c.drawLine(margin + 12f, ry - 14f, margin + contentW - 12f, ry - 14f, paintStroke(DocPalette.Border, 0.6f))
      c.drawText(if (isVers) "Montant versé / avance" else "Montant bon marchandise", margin + 14f, ry, paintText(DocPalette.Ink, 11f, bold = true))
      c.drawText(formatDa(summary.movement.amount), margin + contentW - 14f, ry, paintText(if (isVers) DocPalette.Green else DocPalette.Cobalt, 13f, bold = true, align = Paint.Align.RIGHT))
      ry += 26f
      if (!isVers && summary.movement.paidNow > 0.0) {
        c.drawText("Payé comptant sur place", margin + 14f, ry, paintText(DocPalette.Green, 10.5f))
        c.drawText(formatDa(summary.movement.paidNow), margin + contentW - 14f, ry, paintText(DocPalette.Green, 11f, bold = true, align = Paint.Align.RIGHT))
        ry += 26f
      }
      val soldeBar = RectF(margin + 10f, ry - 10f, margin + contentW - 10f, ry + 26f)
      c.drawRoundRect(soldeBar, 8f, 8f, paintFill(if (isRedNew) DocPalette.RedBg else DocPalette.GreenBg))
      c.drawCircle(margin + 24f, ry + 8f, 5f, paintFill(if (isRedNew) DocPalette.Red else DocPalette.Green))
      c.drawText("NOUVEAU SOLDE", margin + 36f, ry + 12f, paintText(if (isRedNew) DocPalette.Red else DocPalette.Green, 11f, bold = true))
      c.drawText(formatClientSoldeLabel(summary.newSolde), margin + contentW - 20f, ry + 12f, paintText(if (isRedNew) DocPalette.Red else DocPalette.Green, 13f, bold = true, align = Paint.Align.RIGHT))
      y = boxRect.bottom + 16f

      if (summary.movement.note.isNotBlank()) {
        val noteRect = RectF(margin, y, margin + contentW, y + 40f)
        c.drawRoundRect(noteRect, 8f, 8f, paintFill(DocPalette.RowAlt))
        c.drawText("Note : ${summary.movement.note.take(70)}", margin + 12f, y + 24f, paintText(DocPalette.Ink, 9.8f))
      }

      drawA4Footer(c, pageW, pageH, 1, "Signature Client", "Cachet & Visa Dépôt")
    }

    doc.finishPage(page)
    FileOutputStream(file).use { doc.writeTo(it) }
    doc.close()

    val media = when (paper) {
      ReceiptPaperFormat.THERMAL_80MM -> PrintAttributes.MediaSize.ISO_A7
      ReceiptPaperFormat.A5 -> PrintAttributes.MediaSize.ISO_A5
      ReceiptPaperFormat.A4 -> PrintAttributes.MediaSize.ISO_A4
    }
    WorkspaceSystemActions.launchPdfPrint(context, file, "Recu_${summary.client.nom}", media, monochrome = isThermal)
    true
  }.getOrDefault(false)

  fun printClientStatementA4(
    context: Context,
    client: CreditClient,
    ledger: List<ClientMovementWithBalance>,
    settings: WorkspaceSettings
  ): Boolean = runCatching {
    val file = File(context.cacheDir, "client_statement_${System.currentTimeMillis()}.pdf")
    val doc = PdfDocument()
    val pageW = 595
    val pageH = 842
    val margin = 28f
    val contentW = pageW - margin * 2f

    val totalVersements = round2(ledger.sumOf { if (it.movement.type == "versement") it.movement.amount else it.movement.paidNow })
    val isRed = client.soldeCredit > 0.005

    var pageNum = 1
    var page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
    var c = page.canvas
    var y = drawA4HeaderBanner(
      c, pageW, DocPalette.Emerald,
      settings.companyName, settings.companyPhone, settings.companyAddress,
      "RELEVÉ CLIENT",
      client.nom + if (client.chantierOuProjet.isNotBlank()) "  •  ${client.chantierOuProjet}" else "",
      DateKeyUtils.formatFrenchShort(DateKeyUtils.todayKey())
    )

    // 3 KPI Cards
    val gap = 10f
    val cardW = (contentW - gap * 2f) / 3f
    drawKpiBox(c, RectF(margin, y, margin + cardW, y + 52f), DocPalette.CobaltSoft, DocPalette.Border, "TOTAL MARCHANDISE", formatDa(client.totalMarchandise), DocPalette.Cobalt)
    drawKpiBox(c, RectF(margin + cardW + gap, y, margin + cardW * 2 + gap, y + 52f), DocPalette.GreenBg, DocPalette.Green, "TOTAL VERSÉ", formatDa(totalVersements), DocPalette.Green, DocPalette.Green)
    drawKpiBox(
      c, RectF(margin + (cardW + gap) * 2, y, margin + contentW, y + 52f),
      if (isRed) DocPalette.RedBg else DocPalette.GreenBg,
      if (isRed) DocPalette.Red else DocPalette.Green,
      "SOLDE ACTUEL", formatClientSoldeLabel(client.soldeCredit),
      if (isRed) DocPalette.Red else DocPalette.Green,
      if (isRed) DocPalette.Red else DocPalette.Green
    )
    y += 66f

    // Table Header
    fun drawTableHeader() {
      c.drawRect(RectF(margin, y, margin + contentW, y + 22f), paintFill(DocPalette.Emerald))
      c.drawText("Date", margin + 6f, y + 14.5f, paintText(DocPalette.OnHeader, 8.5f, bold = true))
      c.drawText("Opération / Référence", margin + 96f, y + 14.5f, paintText(DocPalette.OnHeader, 8.5f, bold = true))
      c.drawText("Bon (+)", margin + 335f, y + 14.5f, paintText(DocPalette.OnHeader, 8.5f, bold = true, align = Paint.Align.RIGHT))
      c.drawText("Versé (-)", margin + 425f, y + 14.5f, paintText(DocPalette.OnHeader, 8.5f, bold = true, align = Paint.Align.RIGHT))
      c.drawText("Solde Après", margin + contentW - 6f, y + 14.5f, paintText(DocPalette.OnHeader, 8.5f, bold = true, align = Paint.Align.RIGHT))
      y += 22f
    }

    drawTableHeader()
    ledger.reversed().forEachIndexed { idx, row ->
      val hasNote = row.movement.note.isNotBlank()
      val rowH = if (hasNote) 32f else 22f
      if (y + rowH > pageH - 72f) {
        drawA4Footer(c, pageW, pageH, pageNum, "Signature Client", "Visa Dépôt")
        doc.finishPage(page)
        pageNum++
        page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
        c = page.canvas
        y = 36f
        drawTableHeader()
      }
      val rect = RectF(margin, y, margin + contentW, y + rowH)
      c.drawRect(rect, paintFill(if (idx % 2 == 0) DocPalette.PageBg else DocPalette.RowAlt))
      c.drawRect(rect, paintStroke(DocPalette.Border, 0.5f))

      val mv = row.movement
      val isVers = mv.type == "versement"
      val desc = if (isVers) "Versement / Avance" else "Bon Marchandise" + if (mv.bonRef.isNotBlank()) " #${mv.bonRef}" else ""
      c.drawText(formatShortDate(mv.createdAt).take(16), margin + 6f, y + 14f, paintText(DocPalette.InkMuted, 8.2f))
      c.drawText(desc.take(30), margin + 96f, y + 14f, paintText(DocPalette.Ink, 8.8f, bold = true))
      c.drawText(if (!isVers) formatDa(mv.amount) else "-", margin + 335f, y + 14f, paintText(DocPalette.Red, 8.8f, align = Paint.Align.RIGHT))
      val paidVal = if (isVers) mv.amount else mv.paidNow
      c.drawText(if (paidVal > 0) formatDa(paidVal) else "-", margin + 425f, y + 14f, paintText(DocPalette.Green, 8.8f, align = Paint.Align.RIGHT))
      val balColor = if (row.balanceAfter > 0.005) DocPalette.Red else DocPalette.Green
      c.drawText(formatClientSoldeLabel(row.balanceAfter), margin + contentW - 6f, y + 14f, paintText(balColor, 8.5f, bold = true, align = Paint.Align.RIGHT))
      if (hasNote) {
        c.drawText(mv.note.take(64), margin + 96f, y + 26f, paintText(DocPalette.InkMuted, 7.6f))
      }
      y += rowH
    }

    drawA4Footer(c, pageW, pageH, pageNum, "Signature Client", "Visa Dépôt")
    doc.finishPage(page)
    FileOutputStream(file).use { doc.writeTo(it) }
    doc.close()

    WorkspaceSystemActions.launchPdfPrint(context, file, "Releve_${client.nom}", PrintAttributes.MediaSize.ISO_A4, monochrome = false)
    true
  }.getOrDefault(false)

  fun formatClientSoldeLabel(solde: Double): String = when {
    solde > 0.005 -> "Crédit ${formatDa(solde)}"
    solde < -0.005 -> "Avance ${formatDa(abs(solde))}"
    else -> "Soldé (0 DA)"
  }
}

// ── 3. SUPPLIER EXPORT MANAGER (Executive PDF A4 & PNG Receipt + WhatsApp) ─

object SupplierExportManager {
  fun generateCumulativePdf(
    context: Context,
    supplier: Supplier,
    ledger: List<SupplierMovementWithBalance>,
    settings: WorkspaceSettings
  ): File? = runCatching {
    val dir = File(context.filesDir, "supplier_statements").apply { mkdirs() }
    val safeName = supplier.displayTitle.replace(Regex("[^A-Za-z0-9_-]"), "_").take(24)
    val fileName = "Releve_${safeName}_${DateKeyUtils.todayKey()}.pdf"
    val file = File(dir, fileName)

    val doc = PdfDocument()
    val pageW = 595
    val pageH = 842
    val margin = 28f
    val contentW = pageW - margin * 2f

    val totalVersements = round2(ledger.sumOf { if (it.movement.type == "versement") it.movement.amount else it.movement.paidNow })
    val isRed = supplier.soldeDette > 0.005

    var pageNum = 1
    var page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
    var c = page.canvas
    val subLine = supplier.displayTitle + if (supplier.displaySubtitle.isNotBlank()) "  •  ${supplier.displaySubtitle}" else ""
    var y = drawA4HeaderBanner(
      c, pageW, DocPalette.Indigo,
      settings.companyName, settings.companyPhone, settings.companyAddress,
      "RELEVÉ FOURNISSEUR", subLine,
      DateKeyUtils.formatFrenchShort(DateKeyUtils.todayKey())
    )

    val gap = 10f
    val cardW = (contentW - gap * 2f) / 3f
    drawKpiBox(c, RectF(margin, y, margin + cardW, y + 52f), DocPalette.IndigoSoft, DocPalette.Border, "TOTAL CHARGEMENTS", formatDa(supplier.totalAchats), DocPalette.Indigo)
    drawKpiBox(c, RectF(margin + cardW + gap, y, margin + cardW * 2 + gap, y + 52f), DocPalette.GreenBg, DocPalette.Green, "TOTAL VERSÉ", formatDa(totalVersements), DocPalette.Green, DocPalette.Green)
    drawKpiBox(
      c, RectF(margin + (cardW + gap) * 2, y, margin + contentW, y + 52f),
      if (isRed) DocPalette.RedBg else DocPalette.GreenBg,
      if (isRed) DocPalette.Red else DocPalette.Green,
      "SITUATION ACTUELLE", formatSupplierDetteLabel(supplier.soldeDette),
      if (isRed) DocPalette.Red else DocPalette.Green,
      if (isRed) DocPalette.Red else DocPalette.Green
    )
    y += 66f

    fun drawTableHeader() {
      c.drawRect(RectF(margin, y, margin + contentW, y + 22f), paintFill(DocPalette.Indigo))
      c.drawText("Date", margin + 6f, y + 14.5f, paintText(DocPalette.OnHeader, 8.5f, bold = true))
      c.drawText("Opération / N° BL", margin + 96f, y + 14.5f, paintText(DocPalette.OnHeader, 8.5f, bold = true))
      c.drawText("Chargement", margin + 335f, y + 14.5f, paintText(DocPalette.OnHeader, 8.5f, bold = true, align = Paint.Align.RIGHT))
      c.drawText("Versement", margin + 425f, y + 14.5f, paintText(DocPalette.OnHeader, 8.5f, bold = true, align = Paint.Align.RIGHT))
      c.drawText("Solde Après", margin + contentW - 6f, y + 14.5f, paintText(DocPalette.OnHeader, 8.5f, bold = true, align = Paint.Align.RIGHT))
      y += 22f
    }

    drawTableHeader()
    ledger.reversed().forEachIndexed { idx, row ->
      val hasNote = row.movement.note.isNotBlank()
      val rowH = if (hasNote) 32f else 22f
      if (y + rowH > pageH - 72f) {
        drawA4Footer(c, pageW, pageH, pageNum, "Visa Fournisseur / Usine", "Cachet Dépôt")
        doc.finishPage(page)
        pageNum++
        page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
        c = page.canvas
        y = 36f
        drawTableHeader()
      }
      val rect = RectF(margin, y, margin + contentW, y + rowH)
      c.drawRect(rect, paintFill(if (idx % 2 == 0) DocPalette.PageBg else DocPalette.RowAlt))
      c.drawRect(rect, paintStroke(DocPalette.Border, 0.5f))

      val mv = row.movement
      val isVers = mv.type == "versement"
      val desc = if (isVers) "Versement" else "Chargement" + if (mv.reference.isNotBlank()) " #${mv.reference}" else ""
      c.drawText(formatShortDate(mv.createdAt).take(16), margin + 6f, y + 14f, paintText(DocPalette.InkMuted, 8.2f))
      c.drawText(desc.take(30), margin + 96f, y + 14f, paintText(DocPalette.Ink, 8.8f, bold = true))
      c.drawText(if (!isVers) formatDa(mv.amount) else "-", margin + 335f, y + 14f, paintText(DocPalette.Red, 8.8f, align = Paint.Align.RIGHT))
      val paidVal = if (isVers) mv.amount else mv.paidNow
      c.drawText(if (paidVal > 0) formatDa(paidVal) else "-", margin + 425f, y + 14f, paintText(DocPalette.Green, 8.8f, align = Paint.Align.RIGHT))
      val balColor = if (row.balanceAfter > 0.005) DocPalette.Red else DocPalette.Green
      c.drawText(formatSupplierDetteLabel(row.balanceAfter), margin + contentW - 6f, y + 14f, paintText(balColor, 8.5f, bold = true, align = Paint.Align.RIGHT))
      if (hasNote) {
        c.drawText(mv.note.take(64), margin + 96f, y + 26f, paintText(DocPalette.InkMuted, 7.6f))
      }
      y += rowH
    }

    drawA4Footer(c, pageW, pageH, pageNum, "Visa Fournisseur / Usine", "Cachet Dépôt")
    doc.finishPage(page)
    FileOutputStream(file).use { doc.writeTo(it) }
    doc.close()
    WorkspaceSystemActions.mirrorToDownloads(context, file, fileName, "application/pdf")
    file
  }.getOrNull()

  fun generateReceiptPng(
    context: Context,
    receipt: SupplierOperationReceipt,
    settings: WorkspaceSettings
  ): File? = runCatching {
    val dir = File(context.filesDir, "supplier_statements").apply { mkdirs() }
    val file = File(dir, "recu_fournisseur_${System.currentTimeMillis()}.png")

    val w = 860
    val h = 680
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    c.drawColor(Color.parseColor("#DFE6F2"))

    // Branded Royal Indigo Header
    c.drawRect(0f, 0f, w.toFloat(), 132f, paintFill(DocPalette.Indigo))
    c.drawRoundRect(RectF(32f, 28f, 102f, 98f), 16f, 16f, paintFill(Color.argb(46, 237, 243, 249)))
    c.drawText("W", 67f, 78f, paintText(DocPalette.OnHeader, 40f, bold = true, align = Paint.Align.CENTER))
    c.drawText(settings.companyName.uppercase(Locale.FRENCH), 124f, 60f, paintText(DocPalette.OnHeader, 30f, bold = true))
    val opType = if (receipt.movement.type == "versement") "REÇU DE VERSEMENT FOURNISSEUR" else "FICHE CHARGEMENT / FACTURE"
    c.drawText(opType, 124f, 98f, paintText(Color.parseColor("#A7D8DF"), 20f, bold = true))

    // Details Card
    val cardRect = RectF(32f, 158f, w - 32f, 636f)
    c.drawRoundRect(cardRect, 20f, 20f, paintFill(DocPalette.PageBg))
    c.drawRoundRect(cardRect, 20f, 20f, paintStroke(DocPalette.Border, 2f))

    var y = 212f
    fun drawPair(label: String, value: String, valueColor: Int = DocPalette.Ink) {
      c.drawText(label, 60f, y, paintText(DocPalette.InkMuted, 21f))
      c.drawText(value, w - 60f, y, paintText(valueColor, 23f, bold = true, align = Paint.Align.RIGHT))
      y += 48f
    }

    drawPair("Fournisseur / Usine", receipt.supplier.displayTitle)
    if (receipt.supplier.displaySubtitle.isNotBlank()) {
      drawPair("Usine représentée", receipt.supplier.displaySubtitle, DocPalette.Indigo)
    }
    drawPair("Date & Heure", formatShortDate(receipt.movement.createdAt))
    if (receipt.movement.reference.isNotBlank()) {
      drawPair("Référence Facture / BL", "#${receipt.movement.reference}")
    }

    c.drawLine(56f, y - 16f, w - 56f, y - 16f, paintStroke(DocPalette.Border, 1.5f))
    y += 18f
    drawPair("Ancien Solde", formatSupplierDetteLabel(receipt.previousDette))
    drawPair(
      if (receipt.movement.type == "versement") "Montant Versé" else "Montant Chargement",
      formatDa(receipt.movement.amount),
      if (receipt.movement.type == "versement") DocPalette.Green else DocPalette.Indigo
    )
    if (receipt.movement.paidNow > 0.0) {
      drawPair("Versé comptant", formatDa(receipt.movement.paidNow), DocPalette.Green)
    }

    val isRed = receipt.newDette > 0.005
    val soldeRect = RectF(56f, h - 134f, w - 56f, h - 66f)
    c.drawRoundRect(soldeRect, 14f, 14f, paintFill(if (isRed) DocPalette.RedBg else DocPalette.GreenBg))
    c.drawCircle(86f, soldeRect.centerY(), 11f, paintFill(if (isRed) DocPalette.Red else DocPalette.Green))
    c.drawText("NOUVEAU SOLDE", 112f, soldeRect.centerY() + 8f, paintText(if (isRed) DocPalette.Red else DocPalette.Green, 22f, bold = true))
    c.drawText(
      formatSupplierDetteLabel(receipt.newDette),
      w - 76f,
      soldeRect.centerY() + 9f,
      paintText(if (isRed) DocPalette.Red else DocPalette.Green, 25f, bold = true, align = Paint.Align.RIGHT)
    )

    FileOutputStream(file).use { out -> bmp.compress(Bitmap.CompressFormat.PNG, 95, out) }
    bmp.recycle()
    file
  }.getOrNull()

  fun shareFileViaWhatsAppOrChooser(
    context: Context,
    file: File,
    mimeType: String,
    caption: String,
    targetPhone: String?
  ): Boolean {
    val uri = FileProvider.getUriForFile(context, WorkspacePhotoStore.authority(context), file)
    val digits = targetPhone?.let { toDzWhatsAppDigits(it) }
    val waPackages = listOf("com.whatsapp.w4b", "com.whatsapp")
    for (pkg in waPackages) {
      val intent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        setPackage(pkg)
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, caption)
        if (!digits.isNullOrBlank()) {
          putExtra("jid", "$digits@s.whatsapp.net")
        }
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      if (intent.resolveActivity(context.packageManager) != null) {
        return runCatching {
          context.startActivity(intent)
          true
        }.getOrDefault(false)
      }
    }
    val chooser = Intent(Intent.ACTION_SEND).apply {
      type = mimeType
      putExtra(Intent.EXTRA_STREAM, uri)
      putExtra(Intent.EXTRA_TEXT, caption)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return runCatching {
      context.startActivity(Intent.createChooser(chooser, "Partager document fournisseur").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
      true
    }.getOrDefault(false)
  }

  fun formatSupplierDetteLabel(dette: Double): String = when {
    dette > 0.005 -> "Dette ${formatDa(dette)}"
    dette < -0.005 -> "Avance ${formatDa(abs(dette))}"
    else -> "Soldé (0 DA)"
  }
}

// Casaceram POS
package com.example.util

import com.example.data.model.TileProduct
import com.example.data.model.formatDimensionSlash
import com.example.data.model.isPlinthe8x45
import com.example.data.model.isPlinthe8x60
import com.example.data.model.isTile120x60
import com.example.data.model.normalizeCategoryForStorage
import com.example.data.model.normalizeModelNameForStorage
import com.example.data.model.resolveDefaultPricingUnitForDimension
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class SpreadsheetImportResult(
    val products: List<TileProduct>,
    val skippedRows: Int,
    val warnings: List<String> = emptyList(),
    val format: String
)

object CatalogSpreadsheetEngine {
    val HEADERS = listOf(
        "Nom",
        "Dimension",
        "Usine",
        "Categorie",
        "Finition",
        "Choix",
        "Unite",
        "Pcs_Par_Carton",
        "M2_Par_Carton",
        "Prix_Vente",
        "Prix_Piece",
        "Prix_Achat",
        "Quantite_Stock",
        "Couleur"
    )

    private val SAMPLE_EXAMPLE_ROW = listOf(
        "ARBERO BEIGE",
        "60/60",
        "BCRAM",
        "sol",
        "brillant",
        "1er Choix",
        "carton",
        "4",
        "1.44",
        "1450",
        "0",
        "1100",
        "120",
        "#D8C7AE"
    )

    fun exportBlankTemplateXlsx(file: File): File {
        val bytes = buildXlsxBytes(products = emptyList(), includeExampleRow = true)
        file.parentFile?.mkdirs()
        file.writeBytes(bytes)
        return file
    }

    fun exportProductsXlsx(file: File, products: List<TileProduct>): File {
        val bytes = buildXlsxBytes(products = products, includeExampleRow = false)
        file.parentFile?.mkdirs()
        file.writeBytes(bytes)
        return file
    }

    fun exportBlankTemplateCsv(file: File): File {
        val content = buildCsvString(products = emptyList(), includeExampleRow = true)
        file.parentFile?.mkdirs()
        file.writeBytes(content.toByteArray(StandardCharsets.UTF_8))
        return file
    }

    fun exportProductsCsv(file: File, products: List<TileProduct>): File {
        val content = buildCsvString(products = products, includeExampleRow = false)
        file.parentFile?.mkdirs()
        file.writeBytes(content.toByteArray(StandardCharsets.UTF_8))
        return file
    }

    fun buildCsvString(products: List<TileProduct>, includeExampleRow: Boolean = false): String {
        val sb = StringBuilder()
        sb.append('\uFEFF') // UTF-8 BOM for Microsoft Excel French locale compatibility
        sb.append(HEADERS.joinToString(";") { escapeCsv(it) }).append("\r\n")
        if (products.isEmpty() && includeExampleRow) {
            sb.append(SAMPLE_EXAMPLE_ROW.joinToString(";") { escapeCsv(it) }).append("\r\n")
        } else {
            products.forEach { p ->
                sb.append(productToRowValues(p).joinToString(";") { escapeCsv(it) }).append("\r\n")
            }
        }
        return sb.toString()
    }

    fun buildXlsxBytes(products: List<TileProduct>, includeExampleRow: Boolean = false): ByteArray {
        val bos = ByteArrayOutputStream()
        ZipOutputStream(bos).use { zos ->
            fun putEntry(name: String, xml: String) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(xml.toByteArray(StandardCharsets.UTF_8))
                zos.closeEntry()
            }

            putEntry(
                "[Content_Types].xml",
                """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
                  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                  <Default Extension="xml" ContentType="application/xml"/>
                  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
                  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
                  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
                </Types>
                """.trimIndent()
            )

            putEntry(
                "_rels/.rels",
                """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
                </Relationships>
                """.trimIndent()
            )

            putEntry(
                "xl/workbook.xml",
                """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
                  <sheets>
                    <sheet name="Catalogue CASACERAM" sheetId="1" r:id="rId1"/>
                  </sheets>
                </workbook>
                """.trimIndent()
            )

            putEntry(
                "xl/_rels/workbook.xml.rels",
                """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
                  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
                </Relationships>
                """.trimIndent()
            )

            putEntry(
                "xl/styles.xml",
                """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
                  <fonts count="2">
                    <font><sz val="11"/><name val="Calibri"/></font>
                    <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
                  </fonts>
                  <fills count="3">
                    <fill><patternFill patternType="none"/></fill>
                    <fill><patternFill patternType="gray125"/></fill>
                    <fill><patternFill patternType="solid"><fgColor rgb="FF182B49"/><bgColor indexed="64"/></patternFill></fill>
                  </fills>
                  <borders count="1">
                    <border><left/><right/><top/><bottom/><diagonal/></border>
                  </borders>
                  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
                  <cellXfs count="2">
                    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
                    <xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"/>
                  </cellXfs>
                </styleSheet>
                """.trimIndent()
            )

            val sheetXml = buildWorksheetXml(products, includeExampleRow)
            putEntry("xl/worksheets/sheet1.xml", sheetXml)
        }
        return bos.toByteArray()
    }

    private fun buildWorksheetXml(products: List<TileProduct>, includeExampleRow: Boolean): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        sb.append("<cols>")
        listOf(28, 12, 16, 12, 14, 14, 10, 14, 14, 13, 13, 13, 14, 12).forEachIndexed { idx, w ->
            val col = idx + 1
            sb.append("""<col min="$col" max="$col" width="$w" customWidth="1"/>""")
        }
        sb.append("</cols><sheetData>")

        fun appendRow(rowIndex: Int, values: List<String>, numericCols: Set<Int> = emptySet(), styleIndex: Int = 0) {
            sb.append("""<row r="$rowIndex">""")
            values.forEachIndexed { colIndex, rawVal ->
                val ref = "${colLetters(colIndex)}$rowIndex"
                val num = if (colIndex in numericCols) rawVal.replace(',', '.').toDoubleOrNull() else null
                if (num != null && styleIndex == 0) {
                    val formatted = if (num % 1.0 == 0.0 && colIndex in setOf(7, 12)) {
                        num.toInt().toString()
                    } else {
                        rawVal.replace(',', '.')
                    }
                    sb.append("""<c r="$ref" t="n"><v>$formatted</v></c>""")
                } else {
                    val sAttr = if (styleIndex > 0) """ s="$styleIndex"""" else ""
                    sb.append("""<c r="$ref"$sAttr t="inlineStr"><is><t>${escapeXml(rawVal)}</t></is></c>""")
                }
            }
            sb.append("</row>")
        }

        appendRow(1, HEADERS, styleIndex = 1)
        val numericCols = setOf(7, 8, 9, 10, 11, 12)
        if (products.isEmpty() && includeExampleRow) {
            appendRow(2, SAMPLE_EXAMPLE_ROW, numericCols = numericCols)
        } else {
            products.forEachIndexed { idx, product ->
                appendRow(idx + 2, productToRowValues(product), numericCols = numericCols)
            }
        }
        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private fun productToRowValues(p: TileProduct): List<String> = listOf(
        normalizeModelNameForStorage(p.name, p.dimension, p.usine).ifBlank { p.name },
        formatDimensionSlash(p.dimension),
        p.usine.trim(),
        p.categorie.trim(),
        p.finition.trim(),
        p.choix.trim(),
        p.pricingUnit.ifBlank { resolveDefaultPricingUnitForDimension(p.dimension) },
        p.pcs.toString(),
        String.format(Locale.US, "%.2f", p.m2Carton),
        String.format(Locale.US, "%.0f", p.prix),
        String.format(Locale.US, "%.0f", p.prixPiece),
        String.format(Locale.US, "%.0f", p.prixAchat),
        p.stock.toString(),
        p.color.ifBlank { "#94a3b8" }
    )

    fun parseSpreadsheet(inputStream: InputStream, fileName: String = ""): SpreadsheetImportResult {
        val rawBytes = inputStream.readBytes()
        if (rawBytes.isEmpty()) {
            return SpreadsheetImportResult(emptyList(), 0, listOf("Fichier vide."), "EMPTY")
        }
        val isZipXlsx = rawBytes.size >= 4 && rawBytes[0] == 0x50.toByte() && rawBytes[1] == 0x4B.toByte()
        return if (isZipXlsx || fileName.lowercase(Locale.ROOT).endsWith(".xlsx")) {
            parseXlsx(rawBytes)
        } else {
            parseCsv(String(rawBytes, StandardCharsets.UTF_8))
        }
    }

    private fun parseXlsx(bytes: ByteArray): SpreadsheetImportResult {
        var sharedStringsXml: ByteArray? = null
        var sheetXml: ByteArray? = null

        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val lower = entry.name.lowercase(Locale.ROOT)
                when {
                    lower == "xl/sharedstrings.xml" -> sharedStringsXml = zis.readBytes()
                    lower == "xl/worksheets/sheet1.xml" -> sheetXml = zis.readBytes()
                    lower.startsWith("xl/worksheets/sheet") && lower.endsWith(".xml") && sheetXml == null -> {
                        sheetXml = zis.readBytes()
                    }
                }
                entry = zis.nextEntry
            }
        }

        val targetSheet = sheetXml
            ?: return SpreadsheetImportResult(emptyList(), 0, listOf("Feuille Excel introuvable dans le fichier .xlsx."), "XLSX")

        val sharedStrings = sharedStringsXml?.let { parseSharedStringsXml(it) } ?: emptyList()
        val rows = parseSheetXmlRows(targetSheet, sharedStrings)
        return mapRowsToProducts(rows, "XLSX")
    }

    private fun parseSharedStringsXml(xmlBytes: ByteArray): List<String> {
        val result = mutableListOf<String>()
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val parser = factory.newPullParser()
        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")

        var inSi = false
        var current = StringBuilder()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "si" -> {
                            inSi = true
                            current = StringBuilder()
                        }
                        "t" -> if (inSi) {
                            current.append(parser.nextText())
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "si" && inSi) {
                        result.add(current.toString())
                        inSi = false
                    }
                }
            }
            event = parser.next()
        }
        return result
    }

    private fun parseSheetXmlRows(xmlBytes: ByteArray, sharedStrings: List<String>): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val parser = factory.newPullParser()
        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")

        var currentRow: MutableList<String>? = null
        var currentColIdx = -1
        var currentCellType = ""
        var currentCellText = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "row" -> currentRow = mutableListOf()
                        "c" -> {
                            val row = currentRow
                            if (row != null) {
                                val cellRef = parser.getAttributeValue(null, "r") ?: ""
                                currentColIdx = colRefToIndex(cellRef, row.size)
                                currentCellType = parser.getAttributeValue(null, "t") ?: ""
                                currentCellText = StringBuilder()
                            }
                        }
                        "v", "t" -> {
                            if (currentRow != null && currentColIdx >= 0) {
                                currentCellText.append(parser.nextText())
                            }
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "c" -> {
                            val row = currentRow
                            if (row != null && currentColIdx >= 0) {
                                val raw = currentCellText.toString()
                                val resolved = when (currentCellType) {
                                    "s" -> sharedStrings.getOrNull(raw.toIntOrNull() ?: -1) ?: ""
                                    else -> raw
                                }
                                while (row.size <= currentColIdx) row.add("")
                                row[currentColIdx] = resolved.trim()
                                currentColIdx = -1
                            }
                        }
                        "row" -> {
                            val row = currentRow
                            if (row != null && row.any { it.isNotBlank() }) {
                                rows.add(row)
                            }
                            currentRow = null
                        }
                    }
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun parseCsv(rawText: String): SpreadsheetImportResult {
        val cleaned = rawText.removePrefix("\uFEFF")
        val lines = cleaned.lineSequence().filter { it.isNotBlank() }.toList()
        if (lines.isEmpty()) {
            return SpreadsheetImportResult(emptyList(), 0, listOf("Fichier CSV vide."), "CSV")
        }
        val firstLine = lines.first()
        val delimiter = when {
            firstLine.count { it == ';' } >= firstLine.count { it == ',' } && firstLine.contains(';') -> ';'
            firstLine.contains('\t') -> '\t'
            else -> ','
        }
        val rows = lines.map { splitCsvLine(it, delimiter) }
        return mapRowsToProducts(rows, "CSV")
    }

    private fun mapRowsToProducts(rows: List<List<String>>, format: String): SpreadsheetImportResult {
        if (rows.isEmpty()) {
            return SpreadsheetImportResult(emptyList(), 0, listOf("Aucune ligne trouvée."), format)
        }
        val headerRow = rows.first()
        val colMap = buildHeaderMap(headerRow)
        val hasHeader = colMap.isNotEmpty()
        val dataRows = if (hasHeader) rows.drop(1) else rows

        if (dataRows.isEmpty()) {
            return SpreadsheetImportResult(emptyList(), 0, listOf("Aucune donnée article sous l'en-tête."), format)
        }

        val warnings = mutableListOf<String>()
        var skipped = 0
        val products = mutableListOf<TileProduct>()

        dataRows.forEachIndexed { idx, row ->
            fun cell(key: String, fallbackIdx: Int): String {
                val i = colMap[key] ?: if (!hasHeader) fallbackIdx else -1
                return if (i in row.indices) row[i].trim() else ""
            }

            val rawName = cell("nom", 0)
            val rawDim = cell("dimension", 1)
            if (rawName.isBlank() && rawDim.isBlank()) {
                skipped++
                return@forEachIndexed
            }

            val dimension = formatDimensionSlash(rawDim.ifBlank { "60/60" })
            val categorieRaw = cell("categorie", 3).ifBlank {
                if (isPlinthe8x60(dimension) || isPlinthe8x45(dimension)) "plinthe" else "sol"
            }
            val categorie = normalizeCategoryForStorage(categorieRaw, dimension)
            val rawUsine = cell("usine", 2).trim()
            val usine = if (categorie == "plinthe" || isPlinthe8x60(dimension) || isPlinthe8x45(dimension)) {
                rawUsine.uppercase(Locale.ROOT)
            } else {
                rawUsine.ifBlank { "BCRAM" }.uppercase(Locale.ROOT)
            }
            val finition = cell("finition", 4).ifBlank { "brillant" }.lowercase(Locale.ROOT)
            val choix = cell("choix", 5).ifBlank { "1er Choix" }

            val cleanModelName = normalizeModelNameForStorage(rawName, dimension, usine).ifBlank { rawName.trim() }

            val rawUnit = cell("unite", 6).lowercase(Locale.ROOT)
            val normalizedUnit = when {
                isPlinthe8x60(dimension) -> "piece"
                isPlinthe8x45(dimension) -> "carton"
                isTile120x60(dimension) -> when {
                    rawUnit.contains("carton") || rawUnit.contains("ctn") || rawUnit.contains("m2") || rawUnit.contains("m²") -> "carton"
                    else -> "piece"
                }
                rawUnit.contains("piece") || rawUnit.contains("pièce") || rawUnit == "pcs" || rawUnit == "u" -> "piece"
                rawUnit.contains("carton") || rawUnit.contains("ctn") || rawUnit.contains("m2") || rawUnit.contains("m²") -> "carton"
                else -> resolveDefaultPricingUnitForDimension(dimension)
            }

            val parsedPcs = cell("pcs", 7).toDoubleOrNull()?.toInt() ?: 0
            val defaultPcs = when {
                isTile120x60(dimension) -> 2
                isPlinthe8x60(dimension) -> 15
                isPlinthe8x45(dimension) -> 20
                dimension == "60/60" -> 4
                dimension == "45/45" -> 7
                else -> 4
            }
            val finalPcs = if (isTile120x60(dimension) && parsedPcs <= 0) 2 else (parsedPcs.takeIf { it > 0 } ?: defaultPcs)

            val parsedM2 = cell("m2", 8).replace(',', '.').toDoubleOrNull() ?: 0.0
            val defaultM2 = when {
                isTile120x60(dimension) -> 1.44
                dimension == "60/60" -> 1.44
                dimension == "45/45" -> 1.42
                else -> 1.0
            }
            val finalM2 = parsedM2.takeIf { it > 0.0 } ?: defaultM2

            val parsedPrix = cell("prix_vente", 9).replace(',', '.').replace(" ", "").toDoubleOrNull() ?: 0.0
            var parsedPrixPiece = cell("prix_piece", 10).replace(',', '.').replace(" ", "").toDoubleOrNull() ?: 0.0
            val parsedAchat = cell("prix_achat", 11).replace(',', '.').replace(" ", "").toDoubleOrNull() ?: 0.0
            val parsedStock = cell("stock", 12).replace(',', '.').replace(" ", "").toDoubleOrNull()?.toInt() ?: 0
            val color = cell("couleur", 13).ifBlank { "#94a3b8" }

            if (normalizedUnit == "piece" && parsedPrixPiece <= 0.0 && parsedPrix > 0.0) {
                parsedPrixPiece = parsedPrix
            }
            val finalPrix = if (parsedPrix <= 0.0 && normalizedUnit == "piece" && parsedPrixPiece > 0.0) {
                parsedPrixPiece
            } else {
                parsedPrix
            }

            val productId = "xl_${System.currentTimeMillis()}_${idx}_${UUID.randomUUID().toString().take(4)}"
            products.add(
                TileProduct(
                    id = productId,
                    name = cleanModelName,
                    usine = usine,
                    dimension = dimension,
                    m2Carton = finalM2,
                    pcs = finalPcs,
                    prix = finalPrix,
                    prixAchat = parsedAchat,
                    stock = parsedStock,
                    color = color,
                    colorName = "",
                    image = "",
                    finition = finition,
                    choix = choix,
                    categorie = categorie,
                    description = "$cleanModelName - $dimension, $usine, $choix",
                    pricingUnit = normalizedUnit,
                    prixPiece = parsedPrixPiece
                )
            )
        }

        if (products.isEmpty()) {
            warnings.add("Aucun article valide détecté dans le fichier.")
        }
        return SpreadsheetImportResult(
            products = products,
            skippedRows = skipped,
            warnings = warnings,
            format = format
        )
    }

    private fun buildHeaderMap(headerRow: List<String>): Map<String, Int> {
        val map = mutableMapOf<String, Int>()
        headerRow.forEachIndexed { idx, raw ->
            val key = raw.trim().lowercase(Locale.ROOT)
                .replace("é", "e")
                .replace("è", "e")
                .replace("²", "2")
                .replace(" ", "_")
            when {
                key in listOf("nom", "designation", "modele", "model", "name", "produit", "article") -> map["nom"] = idx
                key in listOf("dimension", "dim", "format", "taille") -> map["dimension"] = idx
                key in listOf("usine", "marque", "brand", "factory") -> map["usine"] = idx
                key in listOf("categorie", "category", "type") -> map["categorie"] = idx
                key in listOf("finition", "finish", "aspect") -> map["finition"] = idx
                key in listOf("choix", "choice", "qualite") -> map["choix"] = idx
                key in listOf("unite", "unit", "pricingunit", "unite_vente") -> map["unite"] = idx
                key.contains("pcs") || key.contains("piece_par") || key.contains("pieces_par") -> map["pcs"] = idx
                key.contains("m2") || key.contains("surface") -> map["m2"] = idx
                key in listOf("prix_vente", "prix", "price", "prix_m2", "pu") -> map["prix_vente"] = idx
                key in listOf("prix_piece", "prixpiece", "prix_pc", "prix_unitaire_piece") -> map["prix_piece"] = idx
                key in listOf("prix_achat", "prixachat", "achat", "cost") -> map["prix_achat"] = idx
                key in listOf("quantite_stock", "stock", "qte", "quantite") -> map["stock"] = idx
                key in listOf("couleur", "color") -> map["couleur"] = idx
            }
        }
        return if (map.containsKey("nom") || map.containsKey("dimension")) map else emptyMap()
    }

    private fun colLetters(colIdx: Int): String {
        var idx = colIdx
        val sb = StringBuilder()
        while (idx >= 0) {
            sb.insert(0, ('A' + (idx % 26)))
            idx = (idx / 26) - 1
        }
        return sb.toString()
    }

    private fun colRefToIndex(ref: String, fallback: Int): Int {
        val letters = ref.takeWhile { it.isLetter() }.uppercase(Locale.ROOT)
        if (letters.isBlank()) return fallback
        var result = 0
        letters.forEach { ch ->
            result = result * 26 + (ch - 'A' + 1)
        }
        return (result - 1).coerceAtLeast(0)
    }

    private fun splitCsvLine(line: String, delimiter: Char): List<String> {
        val out = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        cur.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == delimiter && !inQuotes -> {
                    out.add(cur.toString().trim())
                    cur.setLength(0)
                }
                else -> cur.append(ch)
            }
            i++
        }
        out.add(cur.toString().trim())
        return out
    }

    private fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(';') || value.contains(',') || value.contains('"') || value.contains('\n')
        return if (needsQuotes) "\"${value.replace("\"", "\"\"")}\"" else value
    }

    private fun escapeXml(value: String): String = buildString(value.length) {
        value.forEach { ch ->
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> append(ch)
            }
        }
    }
}

package com.casaceram.fournisseurs.data

import java.security.MessageDigest
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round

data class SupplierPhoneEntry(
    val label: String,
    val number: String
)

data class Supplier(
    val id: String,
    val nom: String,
    val contact: String = "",
    val tel: String = "",
    val contact2: String = "",
    val tel2: String = "",
    val contact3: String = "",
    val tel3: String = "",
    val adresse: String = "",
    val usineRepresentee: String = "",
    val soldeDette: Double = 0.0, // > 0 = Dû au fournisseur | < 0 = Avance (pour vous)
    val totalAchats: Double = 0.0
) {
    fun allPhones(): List<SupplierPhoneEntry> = buildList {
        if (tel.isNotBlank()) add(SupplierPhoneEntry(contact.trim().ifBlank { "Contact 1" }, tel.trim()))
        if (tel2.isNotBlank()) add(SupplierPhoneEntry(contact2.trim().ifBlank { "Contact 2" }, tel2.trim()))
        if (tel3.isNotBlank()) add(SupplierPhoneEntry(contact3.trim().ifBlank { "Contact 3" }, tel3.trim()))
    }

    fun primaryPhone(): String = allPhones().firstOrNull()?.number ?: ""

    fun displayTitle(): String = usineRepresentee.trim().ifBlank { nom.trim() }

    fun displaySubtitle(): String {
        val factory = usineRepresentee.trim()
        val name = nom.trim()
        return when {
            factory.isNotBlank() && name.isNotBlank() && !factory.equals(name, ignoreCase = true) -> name
            else -> ""
        }
    }
}

data class SupplierMovement(
    val id: String,
    val supplierId: String,
    val date: String,
    val type: String, // "versement" | "achat"
    val montant: Double,
    val motif: String,
    val pieceJointeRef: String? = null,
    val photoPath: String? = null,
    val auteur: String = "Gérant"
)

data class SupplierOperationReceipt(
    val id: String,
    val supplierId: String,
    val supplierName: String,
    val usine: String,
    val supplierTel: String,
    val supplierPhones: List<SupplierPhoneEntry> = emptyList(),
    val date: String,
    val type: String, // "versement" | "chargement"
    val montant: Double,
    val paidNow: Double = 0.0,
    val note: String,
    val blRef: String? = null,
    val facturePhotoPath: String? = null,
    val ancienSolde: Double,
    val nouveauSolde: Double,
    val auteur: String,
    val cumulativePdfPath: String? = null,
    val receiptPngPath: String? = null
)

data class RunningMovementEntry(
    val movement: SupplierMovement,
    val balanceAfter: Double
)

data class PrivateAppSettings(
    val companyName: String = "CASACERAM",
    val ownerWhatsAppPhone: String = "0676754124",
    val pinEnabled: Boolean = false,
    val pinHash: String = "",
    val autoShareWhatsAppPng: Boolean = true
)

enum class SupplierFilter(val label: String) {
    ALL("Tous"),
    DEBT("En Dette"),
    ADVANCE("Avance"),
    SETTLED("Soldé")
}

enum class SupplierSort(val label: String) {
    DEBT_DESC("Dette ↓"),
    NAME_ASC("Nom A→Z"),
    RECENT("Récent")
}

private val DA_FORMATTER = DecimalFormat("#,##0", DecimalFormatSymbols(Locale.FRANCE).apply {
    groupingSeparator = ' '
})

fun round2(v: Double): Double = round(v * 100.0) / 100.0

fun formatDa(amount: Double): String {
    val safe = if (amount.isNaN() || amount.isInfinite()) 0.0 else amount
    return "${DA_FORMATTER.format(round(safe))} DA"
}

fun formatSignedBalance(solde: Double): String = when {
    solde > 0.01 -> "-${formatDa(solde)} (Dû)"
    solde < -0.01 -> "+${formatDa(abs(solde))} (Avance)"
    else -> "0 DA (Soldé)"
}

fun formatShortDate(iso: String): String {
    return try {
        val cleaned = iso.take(19).replace("T", " ")
        if (cleaned.length >= 16) {
            val y = cleaned.substring(0, 4)
            val m = cleaned.substring(5, 7)
            val d = cleaned.substring(8, 10)
            val hm = cleaned.substring(11, 16)
            "$d/$m/$y $hm"
        } else {
            iso.take(10)
        }
    } catch (_: Exception) {
        iso.take(16)
    }
}

fun nowIso(): String = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date())

fun toDzWhatsAppDigits(rawPhone: String): String {
    val digits = rawPhone.filter { it.isDigit() }
    return when {
        digits.startsWith("213") -> digits
        digits.startsWith("0") && digits.length >= 9 -> "213" + digits.drop(1)
        digits.length == 9 -> "213$digits"
        else -> digits
    }
}

fun hashPrivatePin(pin: String): String {
    val salted = "casaceram_private_fournisseurs_v1:$pin"
    val digest = MessageDigest.getInstance("SHA-256").digest(salted.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
}

/**
 * Computes continuous cumulative running balance chronologically for a supplier.
 * Preserves any opening balance before recorded movements and never resets to 0.
 */
fun computeRunningLedger(
    supplier: Supplier,
    movements: List<SupplierMovement>
): List<RunningMovementEntry> {
    val chrono = movements
        .filter { it.supplierId == supplier.id }
        .sortedBy { it.date }
    val netMoves = chrono.sumOf { if (it.type == "versement") -it.montant else it.montant }
    val rawOpening = round2(supplier.soldeDette - netMoves)
    var running = if (abs(rawOpening) < 0.01) 0.0 else rawOpening
    return chrono.map { m ->
        running = round2(running + if (m.type == "versement") -m.montant else m.montant)
        if (abs(running) < 0.01) running = 0.0
        RunningMovementEntry(movement = m, balanceAfter = running)
    }
}

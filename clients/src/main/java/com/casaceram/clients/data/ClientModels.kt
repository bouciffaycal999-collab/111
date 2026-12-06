package com.casaceram.clients.data

import java.security.MessageDigest
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round

data class ClientPhoneEntry(
    val label: String,
    val number: String
)

/**
 * Private Client Credit & Advance account.
 * Convention:
 * - soldeCredit > 0 : Le client vous doit de l'argent (Crédit restant)
 * - soldeCredit < 0 : Le client a une Avance disponible (En sa faveur)
 * - soldeCredit == 0 : Compte soldé
 */
data class CreditClient(
    val id: String,
    val nom: String,
    val chantier: String = "", // Chantier / Projet / Activité (optionnel)
    val contact: String = "",
    val tel: String = "",
    val contact2: String = "",
    val tel2: String = "",
    val contact3: String = "",
    val tel3: String = "",
    val soldeCredit: Double = 0.0,
    val totalMarchandise: Double = 0.0
) {
    fun allPhones(): List<ClientPhoneEntry> = buildList {
        if (tel.isNotBlank()) add(ClientPhoneEntry(contact.trim().ifBlank { "Téléphone 1" }, tel.trim()))
        if (tel2.isNotBlank()) add(ClientPhoneEntry(contact2.trim().ifBlank { "Téléphone 2" }, tel2.trim()))
        if (tel3.isNotBlank()) add(ClientPhoneEntry(contact3.trim().ifBlank { "Téléphone 3" }, tel3.trim()))
    }

    fun primaryPhone(): String = allPhones().firstOrNull()?.number ?: ""
}

data class ClientMovement(
    val id: String,
    val clientId: String,
    val date: String,
    val type: String, // "versement" (client pays / gives advance) | "bon" (client takes marchandise on credit/deducted from advance)
    val montant: Double,
    val motif: String,
    val bonRef: String? = null,
    val photoPath: String? = null,
    val auteur: String = "Gérant"
)

data class ClientOperationSummary(
    val id: String,
    val clientId: String,
    val clientName: String,
    val chantier: String,
    val clientPhone: String,
    val date: String,
    val type: String, // "versement" | "bon"
    val montant: Double,
    val paidNow: Double = 0.0,
    val note: String,
    val bonRef: String? = null,
    val photoPath: String? = null,
    val ancienSolde: Double,
    val nouveauSolde: Double,
    val auteur: String
)

data class RunningClientEntry(
    val movement: ClientMovement,
    val balanceAfter: Double
)

enum class ReceiptPaperFormat(val key: String, val label: String) {
    TICKET_80MM("ticket_80mm", "Ticket 80mm"),
    A5_HALF("a5", "Reçu A5"),
    A4_FULL("a4", "Page A4");

    companion object {
        fun fromKey(key: String?): ReceiptPaperFormat =
            entries.find { it.key == key } ?: TICKET_80MM
    }
}

data class ClientAppSettings(
    val companyName: String = "CASACERAM",
    val companyPhone: String = "",
    val companyAddress: String = "",
    val paperFormat: ReceiptPaperFormat = ReceiptPaperFormat.TICKET_80MM,
    val pinEnabled: Boolean = false,
    val pinHash: String = ""
)

enum class ClientFilter(val label: String) {
    ALL("Tous"),
    CREDIT("Crédit Dû"),
    ADVANCE("En Avance"),
    SETTLED("Soldé")
}

enum class ClientSort(val label: String) {
    CREDIT_DESC("Crédit ↓"),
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

/**
 * Formats client balance clearly:
 * > 0 => "145 000 DA (Crédit dû)"
 * < 0 => "+50 000 DA (Avance)"
 * == 0 => "0 DA (Soldé)"
 */
fun formatClientBalance(solde: Double): String = when {
    solde > 0.01 -> "${formatDa(solde)} (Crédit)"
    solde < -0.01 -> "+${formatDa(abs(solde))} (Avance)"
    else -> "0 DA (Soldé)"
}

fun formatClientBalanceShort(solde: Double): String = when {
    solde > 0.01 -> "${formatDa(solde)} Cr."
    solde < -0.01 -> "+${formatDa(abs(solde))} Av."
    else -> "0 DA"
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

fun hashClientPin(pin: String): String {
    val salted = "casaceram_private_clients_credit_v1:$pin"
    val digest = MessageDigest.getInstance("SHA-256").digest(salted.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
}

/**
 * Computes continuous cumulative running balance chronologically for a client.
 * Preserves any opening balance before recorded movements and never resets to 0.
 *
 * - "versement" (client gives money / advance) => decreases soldeCredit (-montant)
 * - "bon" (client takes tiles/marchandise)     => increases soldeCredit (+montant)
 */
fun computeClientRunningLedger(
    client: CreditClient,
    movements: List<ClientMovement>
): List<RunningClientEntry> {
    val chrono = movements
        .filter { it.clientId == client.id }
        .sortedBy { it.date }
    val netMoves = chrono.sumOf { if (it.type == "versement") -it.montant else it.montant }
    val rawOpening = round2(client.soldeCredit - netMoves)
    var running = if (abs(rawOpening) < 0.01) 0.0 else rawOpening
    return chrono.map { m ->
        running = round2(running + if (m.type == "versement") -m.montant else m.montant)
        if (abs(running) < 0.01) running = 0.0
        RunningClientEntry(movement = m, balanceAfter = running)
    }
}

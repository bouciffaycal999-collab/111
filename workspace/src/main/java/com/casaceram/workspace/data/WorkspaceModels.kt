package com.casaceram.workspace.data

import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

// ── Shared Utilities ────────────────────────────────────────────────────────

fun round2(value: Double): Double = (value * 100.0).roundToLong() / 100.0

fun formatDa(value: Double): String {
  val rounded = round2(value)
  val sign = if (rounded < 0) "-" else ""
  val absVal = abs(rounded)
  val intPart = absVal.toLong()
  val decPart = ((absVal - intPart) * 100.0).roundToLong()
  val formattedInt = intPart.toString().reversed().chunked(3).joinToString(" ").reversed()
  return if (decPart == 0L) "$sign$formattedInt DA" else "$sign$formattedInt,${decPart.toString().padStart(2, '0')} DA"
}

fun nowIso(): String =
  SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date())

fun formatShortDate(iso: String): String {
  if (iso.length >= 16 && iso.contains("T")) {
    val date = iso.substring(0, 10)
    val time = iso.substring(11, 16)
    val p = date.split("-")
    if (p.size == 3) return "${p[2]}/${p[1]}/${p[0]} $time"
  } else if (iso.length >= 10) {
    val p = iso.substring(0, 10).split("-")
    if (p.size == 3) return "${p[2]}/${p[1]}/${p[0]}"
  }
  return iso
}

fun toDzWhatsAppDigits(rawPhone: String): String? {
  val digits = rawPhone.filter { it.isDigit() }
  if (digits.isBlank()) return null
  return when {
    digits.startsWith("213") && digits.length >= 11 -> digits
    digits.startsWith("0") && digits.length >= 9 -> "213${digits.drop(1)}"
    digits.length == 9 -> "213$digits"
    else -> digits
  }
}

fun hashWorkspacePin(pin: String): String {
  val bytes = MessageDigest.getInstance("SHA-256")
    .digest("workspace_private_vault::$pin".toByteArray(Charsets.UTF_8))
  return bytes.joinToString("") { "%02x".format(it) }
}

data class PhoneContact(
  val label: String,
  val number: String
)

object DateKeyUtils {
  private val keyFmt get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)

  fun todayKey(): String = keyFmt.format(Date())

  fun yesterdayKey(): String = shiftDays(todayKey(), -1)

  fun shiftDays(dateKey: String, deltaDays: Int): String {
    val cal = parseCalendar(dateKey)
    cal.add(Calendar.DAY_OF_MONTH, deltaDays)
    return keyFmt.format(cal.time)
  }

  fun parseCalendar(dateKey: String): Calendar {
    val cal = Calendar.getInstance()
    cal.set(Calendar.HOUR_OF_DAY, 12)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    val parts = dateKey.take(10).split("-")
    if (parts.size == 3) {
      val y = parts[0].toIntOrNull()
      val m = parts[1].toIntOrNull()
      val d = parts[2].toIntOrNull()
      if (y != null && m != null && d != null) {
        cal.set(y, (m - 1).coerceIn(0, 11), d.coerceIn(1, 31))
      }
    }
    return cal
  }

  fun fromMillis(millis: Long): String = keyFmt.format(Date(millis))

  fun toMillis(dateKey: String): Long = parseCalendar(dateKey).timeInMillis

  fun formatFrenchShort(dateKey: String): String {
    val p = dateKey.take(10).split("-")
    return if (p.size == 3) "${p[2]}/${p[1]}/${p[0]}" else dateKey
  }

  fun formatFrenchLong(dateKey: String): String {
    val cal = parseCalendar(dateKey)
    val fmt = SimpleDateFormat("EEE dd MMM yyyy", Locale.FRENCH)
    val raw = fmt.format(cal.time)
    return raw.replaceFirstChar { it.uppercase(Locale.FRENCH) }
  }

  fun weekRange(dateKey: String): Pair<String, String> {
    val cal = parseCalendar(dateKey)
    cal.firstDayOfWeek = Calendar.SATURDAY
    val dow = cal.get(Calendar.DAY_OF_WEEK)
    val offsetFromSat = (dow - Calendar.SATURDAY + 7) % 7
    cal.add(Calendar.DAY_OF_MONTH, -offsetFromSat)
    val start = keyFmt.format(cal.time)
    cal.add(Calendar.DAY_OF_MONTH, 6)
    val end = keyFmt.format(cal.time)
    return start to end
  }

  fun monthRange(dateKey: String): Pair<String, String> {
    val cal = parseCalendar(dateKey)
    cal.set(Calendar.DAY_OF_MONTH, 1)
    val start = keyFmt.format(cal.time)
    cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
    val end = keyFmt.format(cal.time)
    return start to end
  }

  fun isWithinRange(dateKey: String, startKey: String, endKey: String): Boolean {
    val d = dateKey.take(10)
    return d >= startKey.take(10) && d <= endKey.take(10)
  }
}

// ── Domain 1: Caisse Showrooms & Bons d'Achat ───────────────────────────────

object DeliveryStatus {
  const val COMPLETE = "complete"
  const val PARTIAL = "partial"
  const val PENDING = "pending"

  fun label(status: String): String = when (status) {
    PARTIAL -> "Livraison partielle"
    PENDING -> "En attente / Manquant"
    else -> "Livré complet"
  }
}

object AdjustmentDirection {
  const val ADD = "add"
  const val SUBTRACT = "subtract"
}

object AdjustmentReason {
  const val STORE_SALE = "Vente sur place"
  const val CHANGE_GIVEN = "Monnaie / Fond"
  const val ERROR_PLUS = "Correction (+)"
  const val CLIENT_REFUND = "Remboursement client"
  const val ERROR_MINUS = "Correction (-)"
  const val EXPENSE = "Dépense / Sortie"
  const val OTHER = "Autre"

  val addReasons = listOf(STORE_SALE, CHANGE_GIVEN, ERROR_PLUS, OTHER)
  val subtractReasons = listOf(CLIENT_REFUND, ERROR_MINUS, EXPENSE, OTHER)
}

enum class ReportPeriod(val label: String) {
  DAY("Jour"),
  WEEK("Semaine"),
  MONTH("Mois")
}

data class StoreInfo(
  val id: String,
  val name: String,
  val managerOrNote: String = "",
  val colorTag: String = "terracotta",
  val createdAt: String = nowIso()
)

data class BonAchat(
  val id: String,
  val storeId: String,
  val amount: Double,
  val bonDate: String,
  val pickupDate: String,
  val bonRef: String = "",
  val clientName: String = "",
  val deliveryStatus: String = DeliveryStatus.COMPLETE,
  val note: String = "",
  val photoPath: String = "",
  val createdAt: String = nowIso(),
  val updatedAt: String = nowIso()
) {
  val isDeferredPickup: Boolean
    get() = pickupDate.take(10) != bonDate.take(10)

  val hasDeliveryIssue: Boolean
    get() = deliveryStatus != DeliveryStatus.COMPLETE
}

data class CaisseAdjustment(
  val id: String,
  val storeId: String,
  val dateKey: String,
  val direction: String,
  val amount: Double,
  val reason: String,
  val note: String = "",
  val createdAt: String = nowIso()
) {
  val signedAmount: Double
    get() = if (direction == AdjustmentDirection.ADD) round2(amount) else -round2(amount)
}

data class DayCaisseSummary(
  val dateKey: String,
  val storeId: String?,
  val bonsCountedToday: List<BonAchat>,
  val deferredPickupsToday: List<BonAchat>,
  val adjustmentsToday: List<CaisseAdjustment>,
  val bonsTotal: Double,
  val additionsTotal: Double,
  val subtractionsTotal: Double,
  val netCaisse: Double,
  val incompleteCount: Int
)

data class StoreBreakdown(
  val store: StoreInfo,
  val bonsCount: Int,
  val bonsTotal: Double,
  val adjustmentsNet: Double,
  val netCaisse: Double,
  val incompleteCount: Int
)

data class PeriodCaisseReport(
  val period: ReportPeriod,
  val startKey: String,
  val endKey: String,
  val storeId: String?,
  val storeName: String,
  val bons: List<BonAchat>,
  val adjustments: List<CaisseAdjustment>,
  val bonsTotal: Double,
  val additionsTotal: Double,
  val subtractionsTotal: Double,
  val netCaisse: Double,
  val incompleteBonsCount: Int,
  val deferredBonsCount: Int,
  val perStore: List<StoreBreakdown>
) {
  val allItemsDelivered: Boolean
    get() = incompleteBonsCount == 0
}

// ── Domain 2: Clients Crédit & Avances ──────────────────────────────────────

enum class ReceiptPaperFormat(val code: String, val label: String) {
  THERMAL_80MM("80mm", "Ticket 80mm"),
  A5("A5", "Page A5"),
  A4("A4", "Page A4");

  companion object {
    fun fromCode(code: String?): ReceiptPaperFormat =
      entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: THERMAL_80MM
  }
}

data class CreditClient(
  val id: String,
  val nom: String,
  val chantierOuProjet: String = "",
  val telephone: String = "",
  val telephoneLabel: String = "",
  val telephone2: String = "",
  val telephone2Label: String = "",
  val telephone3: String = "",
  val telephone3Label: String = "",
  val adresse: String = "",
  val notes: String = "",
  val soldeCredit: Double = 0.0, // > 0 client owes credit; < 0 client has advance
  val totalMarchandise: Double = 0.0,
  val lastMovementAt: String = "",
  val createdAt: String = nowIso()
) {
  val allPhones: List<PhoneContact>
    get() = listOf(
      PhoneContact(telephoneLabel.ifBlank { "Principal" }, telephone.trim()),
      PhoneContact(telephone2Label.ifBlank { "Téléphone 2" }, telephone2.trim()),
      PhoneContact(telephone3Label.ifBlank { "Téléphone 3" }, telephone3.trim())
    ).filter { it.number.isNotBlank() }

  val primaryPhone: String
    get() = allPhones.firstOrNull()?.number.orEmpty()
}

data class ClientMovement(
  val id: String,
  val clientId: String,
  val type: String, // "versement" or "marchandise"
  val amount: Double,
  val paidNow: Double = 0.0,
  val bonRef: String = "",
  val note: String = "",
  val photoPath: String = "",
  val createdAt: String = nowIso()
) {
  val netSoldeDelta: Double
    get() = if (type == "versement") -round2(amount) else round2(amount - paidNow)
}

data class ClientMovementWithBalance(
  val movement: ClientMovement,
  val balanceBefore: Double,
  val balanceAfter: Double
)

data class ClientOperationSummary(
  val client: CreditClient,
  val movement: ClientMovement,
  val previousSolde: Double,
  val newSolde: Double
)

// ── Domain 3: Fournisseurs & Usines ─────────────────────────────────────────

data class Supplier(
  val id: String,
  val nom: String,
  val usineRepresentee: String = "",
  val telephone: String = "",
  val telephoneLabel: String = "",
  val telephone2: String = "",
  val telephone2Label: String = "",
  val telephone3: String = "",
  val telephone3Label: String = "",
  val adresse: String = "",
  val notes: String = "",
  val soldeDette: Double = 0.0, // > 0 owed to supplier; < 0 advance in our favor
  val totalAchats: Double = 0.0,
  val lastMovementAt: String = "",
  val createdAt: String = nowIso()
) {
  val displayTitle: String
    get() = nom.trim().ifBlank { usineRepresentee.trim().ifBlank { "Fournisseur" } }

  val displaySubtitle: String
    get() = if (nom.isNotBlank() && usineRepresentee.isNotBlank()) usineRepresentee.trim() else ""

  val allPhones: List<PhoneContact>
    get() = listOf(
      PhoneContact(telephoneLabel.ifBlank { "Principal" }, telephone.trim()),
      PhoneContact(telephone2Label.ifBlank { "Contact 2" }, telephone2.trim()),
      PhoneContact(telephone3Label.ifBlank { "Contact 3" }, telephone3.trim())
    ).filter { it.number.isNotBlank() }

  val primaryPhone: String
    get() = allPhones.firstOrNull()?.number.orEmpty()
}

data class SupplierMovement(
  val id: String,
  val supplierId: String,
  val type: String, // "versement" or "chargement"
  val amount: Double,
  val paidNow: Double = 0.0,
  val reference: String = "",
  val note: String = "",
  val photoPath: String = "",
  val createdAt: String = nowIso()
) {
  val netDetteDelta: Double
    get() = if (type == "versement") -round2(amount) else round2(amount - paidNow)
}

data class SupplierMovementWithBalance(
  val movement: SupplierMovement,
  val balanceBefore: Double,
  val balanceAfter: Double
)

data class SupplierOperationReceipt(
  val supplier: Supplier,
  val movement: SupplierMovement,
  val previousDette: Double,
  val newDette: Double
)

// ── Domain 4: Reste à Livrer (Carreaux / Notes Clients) ─────────────────────

data class DeliveryNote(
  val id: String,
  val clientName: String,
  val phone: String = "",
  val address: String = "",
  val remainingItems: String,
  val note: String = "",
  val isDelivered: Boolean = false,
  val createdAt: String = nowIso(),
  val deliveredAt: String = ""
)

// ── Unified Workspace Settings ──────────────────────────────────────────────

data class WorkspaceSettings(
  val companyName: String = "Casaceram Dépôt",
  val companyPhone: String = "",
  val companyAddress: String = "",
  val ownerWhatsAppPhone: String = "",
  val clientPaperFormat: ReceiptPaperFormat = ReceiptPaperFormat.THERMAL_80MM,
  val pinEnabled: Boolean = false,
  val lastBackupAt: String = ""
)

data class BackupStats(
  val storesCount: Int,
  val bonsCount: Int,
  val adjustmentsCount: Int,
  val clientsCount: Int,
  val clientMovementsCount: Int,
  val suppliersCount: Int,
  val supplierMovementsCount: Int,
  val deliveryNotesCount: Int = 0
)

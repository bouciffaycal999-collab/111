package com.casaceram.depot.data

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object DeliveryStatus {
    const val COMPLETE = "complete"
    const val PARTIAL = "partial"
    const val PENDING = "pending"

    fun label(status: String): String = when (status) {
        PARTIAL -> "Manquant / Partiel"
        PENDING -> "En attente"
        else -> "Livré complet"
    }
}

object AdjustmentDirection {
    const val ADD = "add"
    const val REMOVE = "remove"
}

object AdjustmentCategory {
    const val VENTE_MAGASIN = "vente_magasin"
    const val MONNAIE = "monnaie"
    const val CORRECTION_PLUS = "correction_plus"
    const val REMBOURSEMENT = "remboursement"
    const val CORRECTION_MINUS = "correction_minus"
    const val DEPENSE = "depense"
    const val AUTRE = "autre"

    fun label(cat: String, direction: String): String = when (cat) {
        VENTE_MAGASIN -> "Vente sur place magasin"
        MONNAIE -> "Monnaie / Fonds remis"
        CORRECTION_PLUS -> "Correction erreur (+)"
        REMBOURSEMENT -> "Remboursement client"
        CORRECTION_MINUS -> "Correction erreur (-)"
        DEPENSE -> "Dépense / Sortie caisse"
        else -> if (direction == AdjustmentDirection.ADD) "Ajout caisse" else "Retrait caisse"
    }

    val addPresets = listOf(
        VENTE_MAGASIN to "Vente magasin",
        MONNAIE to "Monnaie donnée",
        CORRECTION_PLUS to "Correction (+)",
        AUTRE to "Autre (+)"
    )

    val removePresets = listOf(
        REMBOURSEMENT to "Remboursement",
        CORRECTION_MINUS to "Correction (-)",
        DEPENSE to "Dépense / Sortie",
        AUTRE to "Autre (-)"
    )
}

enum class ReportPeriod(val label: String) {
    DAY("Jour"),
    WEEK("Semaine"),
    MONTH("Mois")
}

enum class PrintFormat(val label: String) {
    A4("Page A4"),
    THERMAL_80MM("Ticket 80mm")
}

data class StoreInfo(
    val id: String,
    val name: String,
    val managerName: String = "",
    val colorHex: String = "#F59E0B",
    val sortOrder: Int = 0
)

data class BonAchat(
    val id: String,
    val storeId: String,
    val montant: Double,
    /** Accounting date (date on the Bon d'achat, YYYY-MM-DD). ALWAYS determines which day's caisse counts this Bon. */
    val bonDate: String,
    /** Physical pickup/delivery date at depot (YYYY-MM-DD). May be days or weeks after bonDate. */
    val pickupDate: String,
    val reference: String = "",
    val clientName: String = "",
    val deliveryStatus: String = DeliveryStatus.COMPLETE,
    val note: String = "",
    val photoPath: String? = null,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun isDeferredPickup(): Boolean = pickupDate.isNotBlank() && pickupDate != bonDate
    fun isIncomplete(): Boolean = deliveryStatus != DeliveryStatus.COMPLETE
}

data class CaisseAdjustment(
    val id: String,
    val storeId: String,
    /** Accounting date (YYYY-MM-DD) this adjustment belongs to. */
    val entryDate: String,
    /** "add" or "remove" */
    val direction: String,
    val category: String,
    val montant: Double,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    val isAdd: Boolean get() = direction == AdjustmentDirection.ADD
    val signedAmount: Double get() = if (isAdd) montant else -montant
}

data class DepotSettings(
    val pinEnabled: Boolean = false,
    val pinHash: String = "",
    val depotName: String = "Dépôt Casaceram"
)

data class StoreCaisseSummary(
    val store: StoreInfo,
    val totalBons: Double,
    val bonsCount: Int,
    val totalAdditions: Double,
    val totalRemovals: Double,
    val caisseNette: Double,
    val deferredPickupsCount: Int,
    val incompleteBonsCount: Int
)

data class DayBreakdownRow(
    val dateKey: String,
    val bonsCount: Int,
    val totalBons: Double,
    val totalAdditions: Double,
    val totalRemovals: Double,
    val caisseNette: Double,
    val incompleteCount: Int
)

data class DayCaisseSummary(
    val dateKey: String,
    val storeFilterId: String?, // null = all stores
    val bonsOfDay: List<BonAchat>,
    val deferredPickupsOnDay: List<BonAchat>,
    val adjustmentsOfDay: List<CaisseAdjustment>,
    val totalBons: Double,
    val totalAdditions: Double,
    val totalRemovals: Double,
    val caisseNette: Double,
    val completeCount: Int,
    val incompleteCount: Int,
    val storeSummaries: List<StoreCaisseSummary>
)

data class PeriodCaisseReport(
    val period: ReportPeriod,
    val startDate: String,
    val endDate: String,
    val title: String,
    val storeFilterId: String?,
    val storeFilterName: String,
    val totalBons: Double,
    val bonsCount: Int,
    val totalAdditions: Double,
    val totalRemovals: Double,
    val caisseNette: Double,
    val completeBonsCount: Int,
    val incompleteBonsCount: Int,
    val bonsInPeriod: List<BonAchat>,
    val deferredPickupsInPeriod: List<BonAchat>,
    val adjustmentsInPeriod: List<CaisseAdjustment>,
    val incompleteBons: List<BonAchat>,
    val storeSummaries: List<StoreCaisseSummary>,
    val dailyBreakdown: List<DayBreakdownRow>
) {
    val allDeliveredComplete: Boolean get() = incompleteBonsCount == 0
}

fun round2(value: Double): Double = (value * 100.0).roundToLong() / 100.0

fun formatDa(amount: Double, showSign: Boolean = false): String {
    val symbols = DecimalFormatSymbols(Locale.FRANCE).apply {
        groupingSeparator = ' '
        decimalSeparator = ','
    }
    val hasDecimals = abs(amount - amount.toLong()) > 0.005
    val df = DecimalFormat(if (hasDecimals) "#,##0.00" else "#,##0", symbols)
    val absStr = df.format(abs(amount))
    val sign = when {
        amount < -0.005 -> "-"
        showSign && amount > 0.005 -> "+"
        else -> ""
    }
    return "$sign$absStr DA"
}

object DateKeyUtils {
    private val keyFmt get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val frShortFmt get() = SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE)
    private val frDayFmt get() = SimpleDateFormat("EEE dd MMM yyyy", Locale.FRANCE)
    private val frMonthFmt get() = SimpleDateFormat("MMMM yyyy", Locale.FRANCE)

    fun todayKey(): String = keyFmt.format(Date())

    fun parseCalendar(dateKey: String): Calendar {
        val cal = Calendar.getInstance()
        val parts = dateKey.split("-")
        if (parts.size == 3) {
            val y = parts[0].toIntOrNull()
            val m = parts[1].toIntOrNull()
            val d = parts[2].toIntOrNull()
            if (y != null && m != null && d != null) {
                cal.set(Calendar.YEAR, y)
                cal.set(Calendar.MONTH, (m - 1).coerceIn(0, 11))
                cal.set(Calendar.DAY_OF_MONTH, d.coerceIn(1, 31))
                cal.set(Calendar.HOUR_OF_DAY, 12)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                return cal
            }
        }
        cal.set(Calendar.HOUR_OF_DAY, 12)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal
    }

    fun formatKey(year: Int, month1to12: Int, day: Int): String =
        String.format(Locale.US, "%04d-%02d-%02d", year, month1to12, day)

    fun offsetDays(dateKey: String, deltaDays: Int): String {
        val cal = parseCalendar(dateKey)
        cal.add(Calendar.DAY_OF_MONTH, deltaDays)
        return keyFmt.format(cal.time)
    }

    fun offsetMonths(dateKey: String, deltaMonths: Int): String {
        val cal = parseCalendar(dateKey)
        cal.add(Calendar.MONTH, deltaMonths)
        return keyFmt.format(cal.time)
    }

    fun weekRange(dateKey: String): Pair<String, String> {
        val cal = parseCalendar(dateKey)
        cal.firstDayOfWeek = Calendar.MONDAY
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        val diffToMon = if (dow == Calendar.SUNDAY) -6 else Calendar.MONDAY - dow
        cal.add(Calendar.DAY_OF_MONTH, diffToMon)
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

    fun daysBetween(fromKey: String, toKey: String): Int {
        val a = parseCalendar(fromKey).timeInMillis
        val b = parseCalendar(toKey).timeInMillis
        return ((b - a) / (24L * 60L * 60L * 1000L)).toInt()
    }

    fun formatFrShort(dateKey: String): String = try {
        frShortFmt.format(parseCalendar(dateKey).time)
    } catch (_: Exception) {
        dateKey
    }

    fun formatFrDisplay(dateKey: String): String {
        val today = todayKey()
        val yesterday = offsetDays(today, -1)
        val formatted = try {
            frDayFmt.format(parseCalendar(dateKey).time).replaceFirstChar { it.uppercase() }
        } catch (_: Exception) {
            dateKey
        }
        return when (dateKey) {
            today -> "Aujourd'hui • $formatted"
            yesterday -> "Hier • $formatted"
            else -> formatted
        }
    }

    fun formatFrMonth(dateKey: String): String = try {
        frMonthFmt.format(parseCalendar(dateKey).time).replaceFirstChar { it.uppercase() }
    } catch (_: Exception) {
        dateKey
    }
}

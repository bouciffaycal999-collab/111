// Casaceram POS
package com.example.data.model

import kotlin.math.ceil
import kotlin.math.round

enum class FaienceInputMode {
    SURFACE_AND_HEIGHT,
    LINEAR_METER
}

enum class CourdonLengthMode {
    STANDARD_60CM,
    MATCH_MOTIF
}

data class FaienceFormatPreset(
    val id: String,
    val label: String,
    val heightCm: Double,
    val lengthCm: Double
) {
    val pieceAreaM2: Double
        get() = round((heightCm / 100.0) * (lengthCm / 100.0) * 10000.0) / 10000.0
}

val STANDARD_FAIENCE_FORMATS: List<FaienceFormatPreset> = listOf(
    FaienceFormatPreset("30_60", "30/60", 30.0, 60.0),
    FaienceFormatPreset("25_60", "25/60", 25.0, 60.0),
    FaienceFormatPreset("25_70", "25/70", 25.0, 70.0),
    FaienceFormatPreset("25_75", "25/75", 25.0, 75.0),
    FaienceFormatPreset("30_65", "30/65", 30.0, 65.0),
    FaienceFormatPreset("25_50", "25/50", 25.0, 50.0),
    FaienceFormatPreset("20_60", "20/60", 20.0, 60.0),
    FaienceFormatPreset("30_90", "30/90", 30.0, 90.0),
    FaienceFormatPreset("45_90", "45/90", 45.0, 90.0)
)

data class FaienceMotifPlan(
    val inputMode: FaienceInputMode,
    val totalSurfaceM2: Double,
    val wallHeightM: Double,
    val linearMetersMl: Double,
    val motifHeightCm: Double,
    val motifLengthCm: Double,
    val motifPieceAreaM2: Double,
    val motifRows: Int,
    val motifPiecesPerRow: Int,
    val totalMotifPieces: Int,
    val motifCoveredM2: Double,
    val netFaienceM2: Double,
    val hasNetFaience: Boolean,
    val courdonsPerRow: Int,
    val courdonLengthCm: Double,
    val courdonPiecesPerLine: Int,
    val totalCourdonPieces: Int
)

/**
 * Computes exact faïence (net after subtracting horizontal motif band), horizontal motif pieces,
 * and accompanying courdons (default 2 per motif row: 1 above + 1 below) from either:
 * - Total surface (m²) + Wall height (m) -> derives linear meters = surface / height
 * - Linear meters (ml) directly (+ optional wall height to also derive total & net faïence m²)
 *
 * Pure exact math — zero waste/chute percentage, zero Ciment Colle upsell.
 */
fun calculateFaienceMotifPlan(
    inputMode: FaienceInputMode,
    totalSurfaceInputM2: Double,
    wallHeightM: Double,
    linearMeterInputMl: Double,
    motifHeightCm: Double,
    motifLengthCm: Double,
    motifRows: Int = 1,
    courdonsPerRow: Int = 2,
    courdonLengthMode: CourdonLengthMode = CourdonLengthMode.STANDARD_60CM
): FaienceMotifPlan {
    val safeHeightM = wallHeightM.coerceAtLeast(0.0)
    val safeMotifH = motifHeightCm.coerceAtLeast(0.0)
    val safeMotifL = motifLengthCm.coerceAtLeast(0.0)
    val safeRows = motifRows.coerceIn(0, 10)
    val safeCourdonsPerRow = courdonsPerRow.coerceIn(0, 4)

    val linearMetersMl: Double
    val totalSurfaceM2: Double

    when (inputMode) {
        FaienceInputMode.SURFACE_AND_HEIGHT -> {
            totalSurfaceM2 = round2(totalSurfaceInputM2.coerceAtLeast(0.0))
            linearMetersMl = if (totalSurfaceM2 > 0.0 && safeHeightM > 0.0) {
                round2(totalSurfaceM2 / safeHeightM)
            } else {
                0.0
            }
        }

        FaienceInputMode.LINEAR_METER -> {
            linearMetersMl = round2(linearMeterInputMl.coerceAtLeast(0.0))
            totalSurfaceM2 = if (linearMetersMl > 0.0 && safeHeightM > 0.0) {
                round2(linearMetersMl * safeHeightM)
            } else {
                0.0
            }
        }
    }

    val motifLengthM = safeMotifL / 100.0
    val motifHeightM = safeMotifH / 100.0
    val pieceAreaExact = motifHeightM * motifLengthM
    val motifPieceAreaM2 = round4(pieceAreaExact)

    // Use unrounded ml ratio when surface & height are provided so 20 / 2.0 / 0.60 is exact.
    val rawMl = when (inputMode) {
        FaienceInputMode.SURFACE_AND_HEIGHT -> if (totalSurfaceInputM2 > 0.0 && safeHeightM > 0.0) {
            totalSurfaceInputM2 / safeHeightM
        } else 0.0
        FaienceInputMode.LINEAR_METER -> linearMeterInputMl.coerceAtLeast(0.0)
    }

    val motifPiecesPerRow = if (rawMl > 0.0 && motifLengthM > 0.0) {
        ceil((rawMl / motifLengthM) - 1e-9).toInt().coerceAtLeast(1)
    } else {
        0
    }

    val totalMotifPieces = motifPiecesPerRow * safeRows
    val motifCoveredM2 = round2(totalMotifPieces * pieceAreaExact)

    val hasNetFaience = totalSurfaceM2 > 0.0
    val netFaienceM2 = if (hasNetFaience) {
        round2((totalSurfaceM2 - motifCoveredM2).coerceAtLeast(0.0))
    } else {
        0.0
    }

    val effectiveCourdonLengthCm = when (courdonLengthMode) {
        CourdonLengthMode.STANDARD_60CM -> 60.0
        CourdonLengthMode.MATCH_MOTIF -> if (safeMotifL > 0.0) safeMotifL else 60.0
    }
    val effectiveCourdonLengthM = effectiveCourdonLengthCm / 100.0

    val courdonPiecesPerLine = if (rawMl > 0.0 && effectiveCourdonLengthM > 0.0 && safeRows > 0 && safeCourdonsPerRow > 0) {
        if (courdonLengthMode == CourdonLengthMode.MATCH_MOTIF) {
            motifPiecesPerRow
        } else {
            ceil((rawMl / effectiveCourdonLengthM) - 1e-9).toInt().coerceAtLeast(1)
        }
    } else {
        0
    }

    val totalCourdonPieces = courdonPiecesPerLine * safeCourdonsPerRow * safeRows

    return FaienceMotifPlan(
        inputMode = inputMode,
        totalSurfaceM2 = totalSurfaceM2,
        wallHeightM = round2(safeHeightM),
        linearMetersMl = linearMetersMl,
        motifHeightCm = safeMotifH,
        motifLengthCm = safeMotifL,
        motifPieceAreaM2 = motifPieceAreaM2,
        motifRows = safeRows,
        motifPiecesPerRow = motifPiecesPerRow,
        totalMotifPieces = totalMotifPieces,
        motifCoveredM2 = motifCoveredM2,
        netFaienceM2 = netFaienceM2,
        hasNetFaience = hasNetFaience,
        courdonsPerRow = safeCourdonsPerRow,
        courdonLengthCm = effectiveCourdonLengthCm,
        courdonPiecesPerLine = courdonPiecesPerLine,
        totalCourdonPieces = totalCourdonPieces
    )
}

private fun round2(value: Double): Double =
    if (!value.isFinite()) 0.0 else java.math.BigDecimal.valueOf(value).setScale(2, java.math.RoundingMode.HALF_UP).toDouble()

private fun round4(value: Double): Double =
    if (!value.isFinite()) 0.0 else java.math.BigDecimal.valueOf(value).setScale(4, java.math.RoundingMode.HALF_UP).toDouble()

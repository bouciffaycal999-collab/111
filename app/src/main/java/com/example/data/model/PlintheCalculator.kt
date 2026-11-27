// Casaceram POS
package com.example.data.model

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.ceil
import kotlin.math.sqrt

enum class PlintheInputMode {
    SURFACE_ESTIMATE,
    ROOM_DIMENSIONS,
    LINEAR_METER
}

enum class PlintheRoomShape(val label: String, val factor: Double) {
    SQUARE("Carrée", 1.0),
    RECTANGLE("Rectangulaire", 1.05),
    CORRIDOR("Couloir", 1.20)
}

data class PlinthePlan(
    val inputMode: PlintheInputMode,
    val floorSurfaceM2: Double,
    val roomLengthM: Double,
    val roomWidthM: Double,
    val roomCount: Int,
    val roomShape: PlintheRoomShape,
    val estimatedSquareSideM: Double,
    val rawPerimeterMl: Double,
    val doorCount: Int,
    val doorWidthM: Double,
    val doorDeductionMl: Double,
    val netLinearMetersMl: Double,
    // Plinthe 8/45 (0.45 m per piece, sold by carton)
    val pieces8x45: Int,
    val piecesPerCarton8x45: Int,
    val mlPerCarton8x45: Double,
    val cartons8x45: Int,
    val coveredMlByCartons8x45: Double,
    // Plinthe 8/60 (0.60 m per piece, sold by piece)
    val pieces8x60: Int,
    val coveredMl8x60: Double
)

/**
 * Pure exact Plinthe 8/45 & 8/60 calculator — zero automatic waste/chute percentage.
 *
 * Modes:
 * - SURFACE_ESTIMATE: client only knows floor area S (e.g. 25 m²).
 *   For N square rooms: P = N × 4 × √(S / N) = 4 × √(S × N).
 *   Example: 25 m², 1 square room -> side = 5 m -> P = 20.00 ml.
 *   Shape factor adjusts for rectangular (+5%) or narrow corridor (+20%) layouts.
 * - ROOM_DIMENSIONS: exact 2 × (L + l) perimeter from room length & width.
 * - LINEAR_METER: direct perimeter input in linear meters (ml).
 */
fun calculatePlinthePlan(
    inputMode: PlintheInputMode,
    surfaceInputM2: Double,
    roomLengthM: Double,
    roomWidthM: Double,
    linearMeterInputMl: Double,
    roomCount: Int = 1,
    roomShape: PlintheRoomShape = PlintheRoomShape.SQUARE,
    doorCount: Int = 0,
    doorWidthM: Double = 0.90,
    piecesPerCarton8x45: Int = 20
): PlinthePlan {
    val safeRooms = roomCount.coerceIn(1, 20)
    val safeDoors = doorCount.coerceIn(0, 20)
    val safeDoorWidth = doorWidthM.coerceIn(0.5, 2.5)
    val safePcsPerCtn = piecesPerCarton8x45.coerceIn(1, 100)

    val safeSurface = surfaceInputM2.coerceAtLeast(0.0)
    val safeL = roomLengthM.coerceAtLeast(0.0)
    val safeW = roomWidthM.coerceAtLeast(0.0)
    val safeMl = linearMeterInputMl.coerceAtLeast(0.0)

    val floorSurfaceM2: Double
    val estimatedSideM: Double
    val rawPerimeterExact: Double

    when (inputMode) {
        PlintheInputMode.SURFACE_ESTIMATE -> {
            floorSurfaceM2 = round2(safeSurface)
            estimatedSideM = if (safeSurface > 0.0) round2(sqrt(safeSurface / safeRooms)) else 0.0
            rawPerimeterExact = if (safeSurface > 0.0) {
                4.0 * sqrt(safeSurface * safeRooms) * roomShape.factor
            } else {
                0.0
            }
        }

        PlintheInputMode.ROOM_DIMENSIONS -> {
            floorSurfaceM2 = round2(safeL * safeW)
            estimatedSideM = 0.0
            rawPerimeterExact = if (safeL > 0.0 && safeW > 0.0) {
                2.0 * (safeL + safeW)
            } else {
                0.0
            }
        }

        PlintheInputMode.LINEAR_METER -> {
            floorSurfaceM2 = 0.0
            estimatedSideM = 0.0
            rawPerimeterExact = safeMl
        }
    }

    val rawPerimeterMl = round2(rawPerimeterExact)
    val doorDeductionMl = round2(safeDoors * safeDoorWidth)
    val netMlExact = (rawPerimeterExact - (safeDoors * safeDoorWidth)).coerceAtLeast(0.0)
    val netLinearMetersMl = round2(netMlExact)

    val pieces8x45 = if (netMlExact > 0.0) {
        ceil((netMlExact / 0.45) - 1e-9).toInt().coerceAtLeast(1)
    } else {
        0
    }
    val cartons8x45 = if (pieces8x45 > 0) {
        ceil(pieces8x45.toDouble() / safePcsPerCtn.toDouble()).toInt().coerceAtLeast(1)
    } else {
        0
    }
    val mlPerCarton8x45 = round2(safePcsPerCtn * 0.45)
    val coveredMlByCartons8x45 = round2(cartons8x45 * safePcsPerCtn * 0.45)

    val pieces8x60 = if (netMlExact > 0.0) {
        ceil((netMlExact / 0.60) - 1e-9).toInt().coerceAtLeast(1)
    } else {
        0
    }
    val coveredMl8x60 = round2(pieces8x60 * 0.60)

    return PlinthePlan(
        inputMode = inputMode,
        floorSurfaceM2 = floorSurfaceM2,
        roomLengthM = round2(safeL),
        roomWidthM = round2(safeW),
        roomCount = safeRooms,
        roomShape = roomShape,
        estimatedSquareSideM = estimatedSideM,
        rawPerimeterMl = rawPerimeterMl,
        doorCount = safeDoors,
        doorWidthM = safeDoorWidth,
        doorDeductionMl = doorDeductionMl,
        netLinearMetersMl = netLinearMetersMl,
        pieces8x45 = pieces8x45,
        piecesPerCarton8x45 = safePcsPerCtn,
        mlPerCarton8x45 = mlPerCarton8x45,
        cartons8x45 = cartons8x45,
        coveredMlByCartons8x45 = coveredMlByCartons8x45,
        pieces8x60 = pieces8x60,
        coveredMl8x60 = coveredMl8x60
    )
}

private fun round2(value: Double): Double =
    if (!value.isFinite()) 0.0 else BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).toDouble()

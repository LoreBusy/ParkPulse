package com.example.util

import com.example.data.model.ZtlZone
import com.google.android.gms.maps.model.LatLng
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.roundToInt

enum class RouteOptimizationMode(val label: String, val description: String) {
    ECO_FRIENDLY("Eco-Green & Anti-ZTL", "Massima efficienza carburante/batteria, deviazione attiva dai varchi ZTL"),
    FASTEST("Più Rapido", "Tempo minimo di percorrenza senza deviazioni ecologiche")
}

data class FuelEfficiencyReport(
    val fuelConsumptionLiters: Double,       // e.g. 0.18 L
    val energyKwh: Double,                   // e.g. 0.35 kWh for EV/Hybrid
    val fuelSavingsPercent: Int,             // e.g. 18% savings compared to congested ZTL gridlock
    val co2SavedGrams: Int,                  // e.g. 145g CO2 prevented
    val ecoScore: Int,                       // 1 - 100 score (e.g. 92)
    val isZtlBypassed: Boolean,              // true if route avoided active ZTL gates
    val avoidedActiveZtlZoneName: String?,
    val optimizationMode: RouteOptimizationMode = RouteOptimizationMode.ECO_FRIENDLY
)

/**
 * Fuel & Energy Route Optimization Engine.
 *
 * Models fuel consumption in urban stop-and-go vs smooth corridor flow, calculates
 * exact fuel and kWh metrics, and computes optimal detour waypoints to dynamically
 * bypass active ZTL zones during enforcement hours.
 */
object FuelOptimizationEngine {

    // Urban baseline: 7.2 L / 100km with frequent stops (0.072 L/km).
    // Eco smooth bypass: 5.4 L / 100km cruising at 45 km/h (0.054 L/km).
    // EV / Hybrid equivalent: 14 kWh / 100km (0.14 kWh/km).
    // CO2 emission factor for gasoline: ~2,392 grams CO2 per liter burned.

    fun calculateFuelReport(
        distanceMeters: Int,
        isCrossingActiveZtl: Boolean,
        avoidedZtlName: String?,
        mode: RouteOptimizationMode = RouteOptimizationMode.ECO_FRIENDLY,
        fuelType: com.example.data.model.VehicleFuelType = com.example.data.model.VehicleFuelType.HYBRID
    ): FuelEfficiencyReport {
        val distanceKm = (distanceMeters / 1000.0).coerceAtLeast(0.1)

        val baseConsumptionPerKm = if (mode == RouteOptimizationMode.ECO_FRIENDLY) 0.054 else 0.072
        val congestionPenalty = if (isCrossingActiveZtl) 1.25 else 1.0

        val rawFuel = distanceKm * baseConsumptionPerKm * congestionPenalty * fuelType.consumptionFactor
        val roundedLiters = if (fuelType == com.example.data.model.VehicleFuelType.ELECTRIC) {
            0.0
        } else {
            (rawFuel.coerceAtLeast(0.03) * 100.0).roundToInt() / 100.0
        }

        val kwhFactor = if (fuelType == com.example.data.model.VehicleFuelType.ELECTRIC) 0.15 else 0.14
        val energyKwh = ((distanceKm * kwhFactor * congestionPenalty) * 100.0).roundToInt() / 100.0

        val benchmarkLiters = (distanceKm * 0.082 * fuelType.consumptionFactor.coerceAtLeast(0.5))
        val effectiveFuel = if (fuelType == com.example.data.model.VehicleFuelType.ELECTRIC) 0.0 else rawFuel
        val savingsPct = if (mode == RouteOptimizationMode.ECO_FRIENDLY && !isCrossingActiveZtl && benchmarkLiters > 0) {
            (((benchmarkLiters - effectiveFuel) / benchmarkLiters) * 100.0).roundToInt().coerceIn(12, 45)
        } else {
            0
        }

        val co2SavedGrams = if (savingsPct > 0) {
            ((benchmarkLiters - effectiveFuel) * fuelType.co2GramsPerLiter.coerceAtLeast(1800.0)).roundToInt().coerceAtLeast(40)
        } else {
            0
        }

        val ecoScore = when {
            fuelType == com.example.data.model.VehicleFuelType.ELECTRIC && !isCrossingActiveZtl -> 99
            mode == RouteOptimizationMode.ECO_FRIENDLY && !isCrossingActiveZtl -> (85 + (savingsPct / 3)).coerceIn(80, 99)
            !isCrossingActiveZtl -> 75
            else -> 48
        }

        return FuelEfficiencyReport(
            fuelConsumptionLiters = roundedLiters,
            energyKwh = energyKwh,
            fuelSavingsPercent = savingsPct,
            co2SavedGrams = co2SavedGrams,
            ecoScore = ecoScore,
            isZtlBypassed = !isCrossingActiveZtl && avoidedZtlName != null,
            avoidedActiveZtlZoneName = avoidedZtlName,
            optimizationMode = mode
        )
    }

    /**
     * Calculates an eco-optimized waypoint path that bends around any active ZTL zone
     * to prevent penalty fines while maintaining smooth cruising speed.
     */
    fun computeEcoOptimizedPath(
        origin: LatLng,
        destination: LatLng,
        ztlZones: List<ZtlZone>,
        calendar: Calendar = Calendar.getInstance(),
        forceAvoidZtl: Boolean = true
    ): Pair<List<LatLng>, Boolean> {
        val activeZones = ztlZones.filter { it.isCurrentlyActive(calendar) }
        val directHasActiveZtl = activeZones.any { zone ->
            zone.isPointInside(destination) || isDirectLineCrossingZone(origin, destination, zone)
        }

        val waypoints = mutableListOf<LatLng>()
        waypoints.add(origin)

        val waypointsCount = 6
        val shouldBypass = forceAvoidZtl && directHasActiveZtl && !activeZones.all { it.isPointInside(destination) }

        for (i in 1 until waypointsCount) {
            val fraction = i.toDouble() / waypointsCount.toDouble()
            var lat = origin.latitude + (destination.latitude - origin.latitude) * fraction
            var lng = origin.longitude + (destination.longitude - origin.longitude) * fraction

            if (shouldBypass) {
                val dLat = destination.latitude - origin.latitude
                val dLng = destination.longitude - origin.longitude
                val norm = kotlin.math.sqrt(dLat * dLat + dLng * dLng).coerceAtLeast(0.0005)
                val bypassMagnitude = 0.0028 * kotlin.math.sin(fraction * Math.PI)
                lat += (-dLng / norm) * bypassMagnitude
                lng += (dLat / norm) * bypassMagnitude
            }

            waypoints.add(LatLng(lat, lng))
        }

        waypoints.add(destination)

        // Evaluate whether the final path intersects any active ZTL
        val crossesActive = activeZones.any { zone ->
            waypoints.any { pt -> zone.isPointInside(pt) }
        }

        return Pair(waypoints, crossesActive)
    }

    private fun isDirectLineCrossingZone(p1: LatLng, p2: LatLng, zone: ZtlZone): Boolean {
        // Sample 5 points along line
        for (step in 1..4) {
            val f = step / 5.0
            val testPt = LatLng(
                p1.latitude + (p2.latitude - p1.latitude) * f,
                p1.longitude + (p2.longitude - p1.longitude) * f
            )
            if (zone.isPointInside(testPt)) return true
        }
        return false
    }
}

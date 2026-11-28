package com.example.data.model

import com.google.android.gms.maps.model.LatLng
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

enum class VehicleFuelType(
    val id: String,
    val label: String,
    val consumptionFactor: Double,
    val co2GramsPerLiter: Double
) {
    ELECTRIC("electric", "Elettrico (EV 100%)", 0.0, 0.0),
    HYBRID("hybrid", "Ibrido (HEV / PHEV)", 0.72, 2392.0),
    PETROL("petrol", "Benzina", 1.0, 2392.0),
    LPG_CNG("lpg_cng", "GPL / Metano", 1.05, 1660.0),
    DIESEL("diesel", "Diesel", 0.90, 2640.0)
}

enum class VehicleEmissionClass(
    val id: String,
    val label: String,
    val euroRank: Int
) {
    EURO_6_EV("euro6", "Euro 6 / Zero Emissioni", 6),
    EURO_5("euro5", "Euro 5", 5),
    EURO_4("euro4", "Euro 4", 4),
    EURO_0_3("euro0_3", "Euro 0 - 3", 3)
}

enum class VehiclePermitType(
    val id: String,
    val label: String,
    val shortName: String,
    val description: String,
    val exemptsFromAllZtl: Boolean = false,
    val allowedZoneIds: Set<String> = emptySet()
) {
    NONE(
        id = "none",
        label = "Nessun Permesso (Standard)",
        shortName = "No Permesso",
        description = "Soggetto a tutti i varchi elettronici e divieti ZTL / LEZ"
    ),
    ELECTRIC_VEHICLE(
        id = "electric",
        label = "Veicolo 100% Elettrico (Accesso Libero)",
        shortName = "Elettrico (Libero)",
        description = "Transito e sosta agevolata in ZTL e Zone a Basse Emissioni (LEZ)",
        exemptsFromAllZtl = true
    ),
    RESIDENT_ESQUILINO_CENTRO(
        id = "resident_b",
        label = "Permesso Residente / Zona Locale",
        shortName = "Residente Locale",
        description = "Accesso autorizzato nella propria zona di residenza o settore",
        allowedZoneIds = setOf("centro_storico", "milan_area_c", "firenze_centro", "napoli_centro")
    ),
    DISABLED_BADGE(
        id = "cude",
        label = "Contrassegno Disabili (CUDE / EU)",
        shortName = "CUDE / Invalidi",
        description = "Accesso consentito a ZTL, corsie dedicate e stalli riservati",
        exemptsFromAllZtl = true
    ),
    MOTORCYCLE(
        id = "moto",
        label = "Moto / Scooter (2 Ruote)",
        shortName = "Moto / Scooter",
        description = "Accesso agevolato nelle principali ZTL urbane (salvo isole pedonali)",
        allowedZoneIds = setOf("centro_storico", "trastevere", "san_lorenzo", "testaccio", "firenze_centro", "napoli_centro")
    )
}

enum class DepartureSliderMode(val label: String, val description: String) {
    FREE_SPOT_WINDOW(
        label = "Posto libero per",
        description = "Indica per quanti minuti stimi che il posto rimanga libero per chi cerca"
    ),
    OCCUPY_UNTIL_DEPARTURE(
        label = "Lo occuperò ancora per",
        description = "Programma la partenza: indica tra quanto tempo libererai il posto"
    )
}

data class ZtlWarningAlert(
    val zone: ZtlZone,
    val distanceMeters: Int,
    val isInside: Boolean,
    val activeHours: String,
    val permitUsed: VehiclePermitType = VehiclePermitType.NONE,
    val isPermitAuthorized: Boolean = false,
    val timestampMs: Long = System.currentTimeMillis(),
    val approachingGateName: String? = null,
    val isGateApproach: Boolean = false
)

data class ZtlZone(
    val id: String,
    val name: String,
    val description: String,
    val polygonPoints: List<LatLng>,
    val dayActiveSchedule: String,
    val nightActiveSchedule: String,
    val fineInfo: String = "Possibile sanzione amministrativa per transito ZTL/LEZ non autorizzato",
    val gates: List<ZtlGate> = emptyList(),
    val minPetrolEuro: Int = 3,
    val minDieselEuro: Int = 5
) {
    /**
     * Checks whether the vehicle meets local Low Emission Zone (LEZ / Area B / ULEZ / Umweltzone) standards.
     */
    fun isVehicleEmissionAllowed(
        emissionClass: VehicleEmissionClass = VehicleEmissionClass.EURO_6_EV,
        fuelType: VehicleFuelType = VehicleFuelType.HYBRID
    ): Boolean {
        if (fuelType == VehicleFuelType.ELECTRIC) return true
        return when (fuelType) {
            VehicleFuelType.DIESEL -> emissionClass.euroRank >= minDieselEuro
            VehicleFuelType.PETROL, VehicleFuelType.HYBRID, VehicleFuelType.LPG_CNG -> emissionClass.euroRank >= minPetrolEuro
            VehicleFuelType.ELECTRIC -> true
        }
    }

    /**
     * Determines whether access is restricted for the specific vehicle permit (and optional emission profile).
     */
    fun isAccessRestrictedFor(
        permit: VehiclePermitType,
        calendar: Calendar = Calendar.getInstance(),
        emissionClass: VehicleEmissionClass = VehicleEmissionClass.EURO_6_EV,
        fuelType: VehicleFuelType = VehicleFuelType.HYBRID
    ): Boolean {
        if (permit == VehiclePermitType.DISABLED_BADGE) return false
        if (permit == VehiclePermitType.ELECTRIC_VEHICLE || fuelType == VehicleFuelType.ELECTRIC) return false
        if (!isVehicleEmissionAllowed(emissionClass, fuelType) && isCurrentlyActive(calendar)) return true
        if (permit.exemptsFromAllZtl) return false
        if (permit.allowedZoneIds.contains(id)) return false
        return isCurrentlyActive(calendar)
    }

    /**
     * Backward-compatible 2-arg overload.
     */
    fun isAccessRestrictedFor(
        permit: VehiclePermitType,
        calendar: Calendar = Calendar.getInstance()
    ): Boolean = isAccessRestrictedFor(
        permit = permit,
        calendar = calendar,
        emissionClass = VehicleEmissionClass.EURO_6_EV,
        fuelType = VehicleFuelType.HYBRID
    )

    /**
     * Determines whether this ZTL zone is active right now.
     */
    fun isCurrentlyActive(calendar: Calendar = Calendar.getInstance()): Boolean {
        val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK) // 1 = Sunday, 2 = Monday, ... 7 = Saturday
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        val minute = calendar.get(Calendar.MINUTE)
        val timeInMinutes = hour * 60 + minute

        return when (id) {
            "centro_storico" -> {
                // Diurna: Lun-Ven 06:30 - 18:00 (390..1080), Sab 14:00 - 18:00 (840..1080)
                // Notturna: Ven-Sab 23:00 - 03:00 (1380..1440 or 0..180)
                val isWeekdayDay = (dayOfWeek in Calendar.MONDAY..Calendar.FRIDAY) && (timeInMinutes in 390..1080)
                val isSaturdayDay = (dayOfWeek == Calendar.SATURDAY) && (timeInMinutes in 840..1080)
                val isFridayNight = (dayOfWeek == Calendar.FRIDAY && timeInMinutes >= 1380) ||
                    (dayOfWeek == Calendar.SATURDAY && timeInMinutes <= 180)
                val isSaturdayNight = (dayOfWeek == Calendar.SATURDAY && timeInMinutes >= 1380) ||
                    (dayOfWeek == Calendar.SUNDAY && timeInMinutes <= 180)

                isWeekdayDay || isSaturdayDay || isFridayNight || isSaturdayNight
            }
            "trastevere" -> {
                // Diurna: Lun-Sab 06:30 - 10:00 (390..600)
                // Notturna: Ven-Sab 21:30 - 03:00 (1290..1440 or 0..180)
                val isDay = (dayOfWeek in Calendar.MONDAY..Calendar.SATURDAY) && (timeInMinutes in 390..600)
                val isFriNight = (dayOfWeek == Calendar.FRIDAY && timeInMinutes >= 1290) ||
                    (dayOfWeek == Calendar.SATURDAY && timeInMinutes <= 180)
                val isSatNight = (dayOfWeek == Calendar.SATURDAY && timeInMinutes >= 1290) ||
                    (dayOfWeek == Calendar.SUNDAY && timeInMinutes <= 180)

                isDay || isFriNight || isSatNight
            }
            "san_lorenzo" -> {
                // Notturna: Ven-Sab 21:00 - 03:00 (1260..1440 or 0..180)
                val isFriNight = (dayOfWeek == Calendar.FRIDAY && timeInMinutes >= 1260) ||
                    (dayOfWeek == Calendar.SATURDAY && timeInMinutes <= 180)
                val isSatNight = (dayOfWeek == Calendar.SATURDAY && timeInMinutes >= 1260) ||
                    (dayOfWeek == Calendar.SUNDAY && timeInMinutes <= 180)

                isFriNight || isSatNight
            }
            "testaccio" -> {
                // Notturna: Ven-Sab 23:00 - 03:00 (1380..1440 or 0..180)
                val isFriNight = (dayOfWeek == Calendar.FRIDAY && timeInMinutes >= 1380) ||
                    (dayOfWeek == Calendar.SATURDAY && timeInMinutes <= 180)
                val isSatNight = (dayOfWeek == Calendar.SATURDAY && timeInMinutes >= 1380) ||
                    (dayOfWeek == Calendar.SUNDAY && timeInMinutes <= 180)

                isFriNight || isSatNight
            }
            "milan_area_c", "milan_area_b" -> {
                // Milano Area C: Lun-Ven 07:30 - 19:30 (450..1170)
                (dayOfWeek in Calendar.MONDAY..Calendar.FRIDAY) && (timeInMinutes in 450..1170)
            }
            "firenze_centro" -> {
                // Firenze Centro: Lun-Ven 07:30 - 20:00 (450..1200), Sab 07:30 - 16:00 (450..960)
                val isWeekday = (dayOfWeek in Calendar.MONDAY..Calendar.FRIDAY) && (timeInMinutes in 450..1200)
                val isSat = (dayOfWeek == Calendar.SATURDAY) && (timeInMinutes in 450..960)
                isWeekday || isSat
            }
            "torino_centrale" -> {
                // Torino ZTL Centrale: Lun-Ven 07:30 - 10:30 (450..630)
                (dayOfWeek in Calendar.MONDAY..Calendar.FRIDAY) && (timeInMinutes in 450..630)
            }
            "bologna_sirio" -> {
                // Bologna Sirio: Tutti i giorni 07:00 - 20:00 (420..1200)
                timeInMinutes in 420..1200
            }
            "napoli_centro" -> {
                // Napoli Centro Antico: Tutti i giorni 09:00 - 17:00 (540..1020)
                timeInMinutes in 540..1020
            }
            "paris_centre_ztl" -> {
                // Paris Centre ZTL: Attiva tutti i giorni h24 per transito non autorizzato
                true
            }
            "london_ulez" -> {
                // London Congestion / ULEZ: Attiva lun-ven 07:00-18:00, sab-dom 12:00-18:00
                val isWeekday = (dayOfWeek in Calendar.MONDAY..Calendar.FRIDAY) && (timeInMinutes in 420..1080)
                val isWeekend = (dayOfWeek == Calendar.SATURDAY || dayOfWeek == Calendar.SUNDAY) && (timeInMinutes in 720..1080)
                isWeekday || isWeekend
            }
            else -> true
        }
    }

    /**
     * Ray-casting algorithm to test whether a given LatLng is inside the polygon.
     */
    fun isPointInside(point: LatLng): Boolean {
        var intersectCount = 0
        val n = polygonPoints.size
        for (i in 0 until n) {
            val p1 = polygonPoints[i]
            val p2 = polygonPoints[(i + 1) % n]
            if ((p1.latitude > point.latitude) != (p2.latitude > point.latitude)) {
                val xIntersection = (point.latitude - p1.latitude) * (p2.longitude - p1.longitude) /
                    (p2.latitude - p1.latitude) + p1.longitude
                if (point.longitude < xIntersection) {
                    intersectCount++
                }
            }
        }
        return (intersectCount % 2) != 0
    }

    /**
     * Calculates the minimum distance in meters between a LatLng and the polygon boundary/gates.
     */
    fun distanceToZoneMeters(point: LatLng): Double {
        if (isPointInside(point)) return 0.0

        var minDistance = Double.MAX_VALUE
        // Distance to polygon vertices
        for (vertex in polygonPoints) {
            val d = haversineDistanceMeters(point.latitude, point.longitude, vertex.latitude, vertex.longitude)
            if (d < minDistance) minDistance = d
        }
        // Also check distance to gates
        for (gate in gates) {
            val d = haversineDistanceMeters(point.latitude, point.longitude, gate.latitude, gate.longitude)
            if (d < minDistance) minDistance = d
        }
        return minDistance
    }

    companion object {
        fun haversineDistanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val r = 6371000.0 // Earth radius in meters
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2) * sin(dLon / 2)
            val c = 2 * atan2(sqrt(a), sqrt(1 - a))
            return r * c
        }

        val ROMA_ZTL_ZONES: List<ZtlZone> = listOf(
            ZtlZone(
                id = "centro_storico",
                name = "ZTL Centro Storico",
                description = "Zona a Traffico Limitato centrale (Tridente, Navona, Colosseo, Monti). Confine orientale a Via Cavour.",
                polygonPoints = listOf(
                    LatLng(41.9105, 12.4760), // Piazza del Popolo
                    LatLng(41.9065, 12.4835), // Trinità dei Monti
                    LatLng(41.9040, 12.4890), // Via del Tritone
                    LatLng(41.8975, 12.4895), // Via Nazionale / Largo Magnanapoli
                    LatLng(41.8968, 12.4935), // Via Cavour / S. Maria Maggiore boundary
                    LatLng(41.8905, 12.4925), // Colosseo / Celio
                    LatLng(41.8860, 12.4855), // Circo Massimo
                    LatLng(41.8885, 12.4795), // Bocca della Verità / Lungotevere
                    LatLng(41.8935, 12.4715), // Lungotevere dei Tebaldi / Ponte Sisto
                    LatLng(41.9030, 12.4725), // Lungotevere Marzio
                    LatLng(41.9080, 12.4740)  // Lungotevere in Augusta
                ),
                dayActiveSchedule = "Lun-Ven 06:30 - 18:00 | Sab 14:00 - 18:00",
                nightActiveSchedule = "Ven-Sab 23:00 - 03:00",
                fineInfo = "Sanzione amministrativa €83,00 + spese di notifica (Art. 7 CdS)",
                gates = listOf(
                    ZtlGate("Varco Via Cavour", "Via Cavour alt. Via Farini", 41.8978, 12.4984, "06:30 - 18:00 (Lun-Ven), 14:00 - 18:00 (Sab)", true),
                    ZtlGate("Varco Via Nazionale", "Via Nazionale alt. Via Milano", 41.8990, 12.4910, "06:30 - 18:00 (Lun-Ven)", true),
                    ZtlGate("Varco Ripetta", "Via di Ripetta alt. Passeggiata di Ripetta", 41.9080, 12.4745, "06:30 - 18:00", true),
                    ZtlGate("Varco Teatro Marcello", "Via del Teatro di Marcello", 41.8920, 12.4800, "06:30 - 18:00", true)
                )
            ),
            ZtlZone(
                id = "trastevere",
                name = "ZTL Trastevere",
                description = "Rione Trastevere e Lungotevere interno. Attiva la mattina presto e notturna nei weekend.",
                polygonPoints = listOf(
                    LatLng(41.8930, 12.4700), // Ponte Sisto
                    LatLng(41.8905, 12.4750), // Ponte Garibaldi / P.za Sonnino
                    LatLng(41.8860, 12.4740), // Viale Trastevere / Piazza Mastai
                    LatLng(41.8825, 12.4715), // Porta Portese
                    LatLng(41.8840, 12.4645), // Gianicolo
                    LatLng(41.8920, 12.4645)  // Via della Lungara
                ),
                dayActiveSchedule = "Lun-Sab 06:30 - 10:00",
                nightActiveSchedule = "Ven-Sab 21:30 - 03:00",
                gates = listOf(
                    ZtlGate("Varco Trastevere (P.za Belli)", "Piazza Belli / Ponte Garibaldi", 41.8890, 12.4740, "06:30 - 10:00 / 21:30 - 03:00", true),
                    ZtlGate("Varco Porta Portese", "Via Portuense alt. Porta Portese", 41.8830, 12.4710, "Notturna Ven-Sab", true)
                )
            ),
            ZtlZone(
                id = "san_lorenzo",
                name = "ZTL San Lorenzo",
                description = "Quartiere San Lorenzo / Università La Sapienza. Attiva nelle ore notturne del fine settimana.",
                polygonPoints = listOf(
                    LatLng(41.9015, 12.5115), // P.le Tiburtino
                    LatLng(41.9030, 12.5210), // P.le del Verano
                    LatLng(41.8965, 12.5235), // Scalo San Lorenzo
                    LatLng(41.8950, 12.5140), // Porta Maggiore
                    LatLng(41.8980, 12.5110)  // Via dei Ramni
                ),
                dayActiveSchedule = "Non attiva diurna",
                nightActiveSchedule = "Ven-Sab 21:00 - 03:00",
                gates = listOf(
                    ZtlGate("Varco Tiburtina", "Via Tiburtina alt. Piazzale Verano", 41.9008, 12.5180, "21:00 - 03:00 (Ven-Sab)", true)
                )
            ),
            ZtlZone(
                id = "testaccio",
                name = "ZTL Testaccio",
                description = "Area Rione Testaccio e movida Monte dei Cocci.",
                polygonPoints = listOf(
                    LatLng(41.8810, 12.4725), // Lungotevere Testaccio
                    LatLng(41.8820, 12.4795), // Piazza dell'Emporio / Marmorata
                    LatLng(41.8765, 12.4815), // Piramide Cestia
                    LatLng(41.8745, 12.4755), // Via Beniamino Franklin
                    LatLng(41.8770, 12.4720)  // Ex Mattatoio
                ),
                dayActiveSchedule = "Non attiva diurna",
                nightActiveSchedule = "Ven-Sab 23:00 - 03:00",
                gates = listOf(
                    ZtlGate("Varco Marmorata", "Via Marmorata alt. Galvani", 41.8795, 12.4790, "23:00 - 03:00 (Ven-Sab)", true)
                )
            )
        )

        val MILAN_ZTL_ZONES: List<ZtlZone> = listOf(
            ZtlZone(
                id = "milan_area_c",
                name = "ZTL Area C (Cerchia dei Bastioni)",
                description = "Zona a traffico limitato e congestion charge di Milano. Accesso a pagamento per veicoli autorizzati, divieto Euro 0-2 benzina e fino a Euro 5 diesel.",
                polygonPoints = listOf(
                    LatLng(45.4780, 9.1880), // Piazza della Repubblica / Bastioni
                    LatLng(45.4745, 9.2045), // Porta Venezia
                    LatLng(45.4630, 9.2060), // Piazza San Babila / Porta Vittoria
                    LatLng(45.4520, 9.1990), // Porta Romana
                    LatLng(45.4505, 9.1820), // Porta Lodovica
                    LatLng(45.4550, 9.1720), // Porta Genova / Darsena
                    LatLng(45.4670, 9.1680), // Santa Maria delle Grazie / Magenta
                    LatLng(45.4750, 9.1750)  // Arco della Pace / Sempione
                ),
                dayActiveSchedule = "Lun-Ven 07:30 - 19:30",
                nightActiveSchedule = "Libero transito serale e weekend",
                gates = listOf(
                    ZtlGate("Varco Corso Venezia", "Corso Venezia / Palestro", 45.4720, 9.2020, "07:30 - 19:30 (Lun-Ven)", true),
                    ZtlGate("Varco Corso di Porta Romana", "Corso di Porta Romana 100", 45.4535, 9.1970, "07:30 - 19:30 (Lun-Ven)", true),
                    ZtlGate("Varco Moscova", "Via Moscova / Legnano", 45.4760, 9.1840, "07:30 - 19:30 (Lun-Ven)", true)
                )
            )
        )

        val FLORENCE_ZTL_ZONES: List<ZtlZone> = listOf(
            ZtlZone(
                id = "firenze_centro",
                name = "ZTL Firenze Centro Storico (Settori A-B)",
                description = "Zona a traffico limitato patrimonio UNESCO (Duomo, Santa Croce, Ponte Vecchio, Tornabuoni). Varchi telematici attivi con sanzione automatica.",
                polygonPoints = listOf(
                    LatLng(43.7765, 11.2480), // Piazza Santa Maria Novella
                    LatLng(43.7795, 11.2580), // Piazza San Marco
                    LatLng(43.7745, 11.2670), // Piazza D'Azeglio / Beccaria
                    LatLng(43.7660, 11.2650), // Lungarno della Zecca Vecchia
                    LatLng(43.7640, 11.2510), // Ponte Vecchio / Lungarno Acciaiuoli
                    LatLng(43.7700, 11.2460)  // Piazza Ognissanti
                ),
                dayActiveSchedule = "Lun-Ven 07:30 - 20:00 | Sab 07:30 - 16:00",
                nightActiveSchedule = "Estiva: Giov-Ven-Sab 23:00 - 03:00",
                gates = listOf(
                    ZtlGate("Varco Lungarno Vespucci", "Lungarno Amerigo Vespucci", 43.7710, 11.2440, "07:30 - 20:00", true),
                    ZtlGate("Varco Beccaria", "Viale Giovine Italia / Beccaria", 43.7705, 11.2680, "07:30 - 20:00", true)
                )
            )
        )

        val NAPLES_ZTL_ZONES: List<ZtlZone> = listOf(
            ZtlZone(
                id = "napoli_centro",
                name = "ZTL Centro Antico Napoli",
                description = "Centro Storico di Napoli: Spaccanapoli, San Gregorio Armeno, Via dei Tribunali.",
                polygonPoints = listOf(
                    LatLng(40.8540, 14.2540),
                    LatLng(40.8520, 14.2640),
                    LatLng(40.8460, 14.2620),
                    LatLng(40.8470, 14.2510)
                ),
                dayActiveSchedule = "Tutti i giorni 09:00 - 17:00",
                nightActiveSchedule = "Transito consentito notturno",
                gates = listOf(
                    ZtlGate("Varco Via Duomo", "Via Duomo alt. Museo Filangieri", 40.8490, 14.2610, "09:00 - 17:00", true),
                    ZtlGate("Varco Piazza Dante", "Piazza Dante", 40.8495, 14.2505, "09:00 - 17:00", true)
                )
            )
        )

        val PARIS_ZTL_ZONES: List<ZtlZone> = listOf(
            ZtlZone(
                id = "paris_centre_ztl",
                name = "ZTL Paris Centre (Arr. 1, 2, 3, 4)",
                description = "Zone à Trafic Limité au cœur de Paris. Transit interdit sans motif de destination.",
                polygonPoints = listOf(
                    LatLng(48.8680, 2.3380),
                    LatLng(48.8670, 2.3660),
                    LatLng(48.8520, 2.3620),
                    LatLng(48.8540, 2.3360)
                ),
                dayActiveSchedule = "Attiva h24 / 7 giorni su 7",
                nightActiveSchedule = "Attiva h24",
                gates = listOf(
                    ZtlGate("Contrôle Rue de Rivoli", "Rue de Rivoli", 48.8580, 2.3480, "24h/24", true)
                )
            )
        )

        val LONDON_ZTL_ZONES: List<ZtlZone> = listOf(
            ZtlZone(
                id = "london_ulez",
                name = "London Congestion & ULEZ Zone",
                description = "Central London Congestion Charging zone & Ultra Low Emission Zone.",
                polygonPoints = listOf(
                    LatLng(51.5230, -0.1450),
                    LatLng(51.5220, -0.0750),
                    LatLng(51.4920, -0.0820),
                    LatLng(51.4950, -0.1550)
                ),
                dayActiveSchedule = "Mon-Fri 07:00 - 18:00 | Sat-Sun 12:00 - 18:00",
                nightActiveSchedule = "ULEZ 24/7 (Congestion charge exempt at night)",
                gates = listOf(
                    ZtlGate("ANPR Tower Bridge", "Tower Bridge", 51.5055, -0.0754, "24/7 Monitoring", true)
                )
            )
        )

        val TURIN_ZTL_ZONES: List<ZtlZone> = listOf(
            ZtlZone(
                id = "torino_ztl_centrale",
                name = "ZTL Centrale Torino",
                description = "Zona a Traffico Limitato del centro di Torino (Corsi Vinzaglio, Matteotti, Regina Margherita, Cairoli).",
                polygonPoints = listOf(
                    LatLng(45.0760, 7.6720),
                    LatLng(45.0750, 7.6940),
                    LatLng(45.0630, 7.6920),
                    LatLng(45.0640, 7.6700)
                ),
                dayActiveSchedule = "Lun-Ven 07:30 - 10:30",
                nightActiveSchedule = "Libero dopo le 10:30 (escluse vie pedonali/TPL)",
                gates = listOf(
                    ZtlGate("Varco Via Po / Piazza Castello", "Via Po", 45.0706, 7.6869, "07:30 - 10:30", true)
                ),
                minPetrolEuro = 2,
                minDieselEuro = 5
            )
        )

        val BOLOGNA_ZTL_ZONES: List<ZtlZone> = listOf(
            ZtlZone(
                id = "bologna_ztl_sirio",
                name = "ZTL Centro Bologna (Sirio)",
                description = "Perimetro entro i viali di circonvallazione controllato dai varchi elettronici Sirio.",
                polygonPoints = listOf(
                    LatLng(44.5040, 11.3340),
                    LatLng(44.5030, 11.3560),
                    LatLng(44.4870, 11.3540),
                    LatLng(44.4880, 11.3320)
                ),
                dayActiveSchedule = "Tutti i giorni 07:00 - 20:00",
                nightActiveSchedule = "Accesso libero dopo le 20:00",
                gates = listOf(
                    ZtlGate("Varco Sirio Via Rizzoli", "Via Rizzoli", 44.4944, 11.3446, "07:00 - 20:00", true)
                ),
                minPetrolEuro = 3,
                minDieselEuro = 5
            )
        )

        val MADRID_ZTL_ZONES: List<ZtlZone> = listOf(
            ZtlZone(
                id = "madrid_distrito_centro",
                name = "ZBEDEP Distrito Centro Madrid",
                description = "Zona de Bajas Emisiones de Especial Protección (etiquetas ZERO / ECO / residentes).",
                polygonPoints = listOf(
                    LatLng(40.4290, -3.7140),
                    LatLng(40.4280, -3.6920),
                    LatLng(40.4060, -3.6930),
                    LatLng(40.4070, -3.7150)
                ),
                dayActiveSchedule = "Attiva 24h / 7 días (Distintivo Ambiental)",
                nightActiveSchedule = "Attiva h24",
                gates = listOf(
                    ZtlGate("Cámara Gran Vía", "Gran Vía, Madrid", 40.4203, -3.7058, "24/7", true)
                ),
                minPetrolEuro = 4,
                minDieselEuro = 6
            )
        )

        val BARCELONA_ZTL_ZONES: List<ZtlZone> = listOf(
            ZtlZone(
                id = "barcelona_zbe_rondies",
                name = "ZBE Rondes Barcelona",
                description = "Zona de Baixes Emissions amb control per càmeres per a vehicles sense distintiu DGT.",
                polygonPoints = listOf(
                    LatLng(41.4180, 2.1250),
                    LatLng(41.4160, 2.2100),
                    LatLng(41.3650, 2.1950),
                    LatLng(41.3700, 2.1180)
                ),
                dayActiveSchedule = "Dil-Div 07:00 - 20:00",
                nightActiveSchedule = "Cap de setmana i nits lliures",
                gates = listOf(
                    ZtlGate("Control Plaça Catalunya", "Plaça de Catalunya", 41.3870, 2.1700, "07:00 - 20:00", true)
                ),
                minPetrolEuro = 3,
                minDieselEuro = 4
            )
        )

        val BERLIN_ZTL_ZONES: List<ZtlZone> = listOf(
            ZtlZone(
                id = "berlin_umweltzone",
                name = "Umweltzone Berlin (Innenstadt)",
                description = "Berliner Umweltzone innerhalb des S-Bahn-Rings (Grüne Plakette erforderlich).",
                polygonPoints = listOf(
                    LatLng(52.5480, 13.3000),
                    LatLng(52.5450, 13.4600),
                    LatLng(52.4780, 13.4550),
                    LatLng(52.4820, 13.2950)
                ),
                dayActiveSchedule = "Dauerhaft 24/7 (Grüne Plakette / Euro 4+ Diesel)",
                nightActiveSchedule = "Dauerhaft 24/7",
                gates = listOf(
                    ZtlGate("Umweltzone Alexanderplatz", "Alexanderplatz", 52.5219, 13.4132, "24/7", true)
                ),
                minPetrolEuro = 1,
                minDieselEuro = 4
            )
        )

        val ALL_KNOWN_ZTL_ZONES: List<ZtlZone> by lazy {
            ROMA_ZTL_ZONES + MILAN_ZTL_ZONES + FLORENCE_ZTL_ZONES + NAPLES_ZTL_ZONES +
                TURIN_ZTL_ZONES + BOLOGNA_ZTL_ZONES + PARIS_ZTL_ZONES + LONDON_ZTL_ZONES +
                MADRID_ZTL_ZONES + BARCELONA_ZTL_ZONES + BERLIN_ZTL_ZONES
        }

        fun getZtlZonesForCity(cityId: String): List<ZtlZone> {
            return when (cityId.lowercase()) {
                "rome", "roma", "roma_termini" -> ROMA_ZTL_ZONES
                "milan", "milano" -> MILAN_ZTL_ZONES
                "florence", "firenze" -> FLORENCE_ZTL_ZONES
                "naples", "napoli" -> NAPLES_ZTL_ZONES
                "turin", "torino" -> TURIN_ZTL_ZONES
                "bologna" -> BOLOGNA_ZTL_ZONES
                "paris", "parigi" -> PARIS_ZTL_ZONES
                "london", "londra" -> LONDON_ZTL_ZONES
                "madrid" -> MADRID_ZTL_ZONES
                "barcelona", "barcellona" -> BARCELONA_ZTL_ZONES
                "berlin", "berlino" -> BERLIN_ZTL_ZONES
                else -> emptyList()
            }
        }

        /**
         * Returns only ZTL / LEZ zones physically near the given GPS coordinate (default 25 km),
         * so drivers in smaller towns or outer suburbs never receive phantom big-city ZTL alerts.
         */
        fun getZtlZonesNear(location: LatLng, maxDistanceKm: Double = 25.0): List<ZtlZone> {
            val maxMeters = maxDistanceKm * 1000.0
            return ALL_KNOWN_ZTL_ZONES.filter { zone ->
                if (zone.isPointInside(location)) return@filter true
                if (zone.polygonPoints.isEmpty()) return@filter false
                val centerLat = zone.polygonPoints.map { it.latitude }.average()
                val centerLng = zone.polygonPoints.map { it.longitude }.average()
                distanceMeters(location, LatLng(centerLat, centerLng)) <= maxMeters ||
                    zone.polygonPoints.any { distanceMeters(location, it) <= maxMeters }
            }
        }

        private fun distanceMeters(p1: LatLng, p2: LatLng): Double {
            val r = 6371000.0
            val dLat = Math.toRadians(p2.latitude - p1.latitude)
            val dLng = Math.toRadians(p2.longitude - p1.longitude)
            val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(p1.latitude)) * cos(Math.toRadians(p2.latitude)) *
                sin(dLng / 2) * sin(dLng / 2)
            val c = 2 * atan2(sqrt(a), sqrt(1 - a))
            return r * c
        }
    }
}

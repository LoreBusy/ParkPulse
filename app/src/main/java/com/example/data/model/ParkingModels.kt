package com.example.data.model

enum class ViewMode {
    MAP,
    LIST,
    RADAR,
    SAVED,
    ACTIVITY
}

enum class MapRendererType {
    GOOGLE_MAPS,
    TACTICAL_VECTOR
}

enum class FeedbackType {
    FOUND,
    NOT_FOUND,
    WRONG_DATA
}

enum class HazardType {
    ZTL,
    LAVAGGIO_STRADE,
    TARIFFA_BLU,
    STALLO_MERCI,
    DIVIETO_RIMOZIONE
}

enum class StayDuration(val label: String, val minutes: Int) {
    MIN_5("5 min (sosta lampo)", 5),
    MIN_10("10 min", 10),
    MIN_15("15 min (un quarto d'ora)", 15),
    MIN_30("30 min", 30),
    HOUR_1("1 ora", 60),
    HOUR_2("2 ore", 120),
    HOUR_3("3 ore", 180),
    HOUR_4_PLUS("4+ ore (lunga sosta)", 240)
}

enum class TimeOfDayFilter(val label: String) {
    ANY("Qualsiasi orario"),
    NEXT_HOUR("Prossima ora"),
    AFTER_6_PM("Dopo le 18:00")
}

enum class DurationNeededFilter(val label: String) {
    ANY("Qualsiasi durata"),
    SHORT_30_MIN("30 minuti"),
    MEDIUM_1_HOUR("1 ora"),
    LONG_2_PLUS_HOURS("2+ ore")
}

enum class ParkingTypeFilter(val label: String) {
    ALL("Tutti i tipi"),
    METERED_BLUE("Strisce Blu"),
    FREE_WHITE("Strisce Bianche (Gratis)"),
    EV_CHARGING("Colonnina EV")
}

data class ParkingSearchFilter(
    val timeOfDay: TimeOfDayFilter = TimeOfDayFilter.ANY,
    val durationNeeded: DurationNeededFilter = DurationNeededFilter.ANY,
    val parkingType: ParkingTypeFilter = ParkingTypeFilter.ALL
) {
    val isDefault: Boolean
        get() = timeOfDay == TimeOfDayFilter.ANY &&
                durationNeeded == DurationNeededFilter.ANY &&
                parkingType == ParkingTypeFilter.ALL
}

data class MicroArea(
    val id: String,
    val name: String,
    val streetName: String,
    val latitude: Double, // Real Rome coordinates
    val longitude: Double,
    val distanceMeters: Int,
    val radiusMeters: Int, // 30m - 75m anonymous zone
    val baselineAvailability: Int, // 0 - 100%
    val blueLineTariff: String,
    val whiteLineSpots: Int,
    val ztlZoneName: String,
    val isZtlBoundary: Boolean,
    val cleaningSchedule: String,
    val normX: Float, // Normalized for vector canvas
    val normY: Float,
    val activeSignalsCount: Int = 0,
    val upcomingDeparturesCount: Int = 0,
    val hasEvCharging: Boolean = false,
    val allowsLongStay: Boolean = true,
    val isEveningFree: Boolean = true,
    val availabilityNextHour: Int = 40,
    val availabilityAfter6Pm: Int = 75,
    val isPrivateGarage: Boolean = false,
    val isAccessibleDisabled: Boolean = true
) {
    val availabilityLevel: AvailabilityLevel
        get() = when {
            baselineAvailability >= 60 -> AvailabilityLevel.HIGH
            baselineAvailability >= 30 -> AvailabilityLevel.MEDIUM
            else -> AvailabilityLevel.LOW
        }

    val isInsideZtl: Boolean
        get() = ztlZoneName.isNotBlank() &&
                !ztlZoneName.contains("Fuori ZTL", ignoreCase = true) &&
                !ztlZoneName.contains("Nessuna ZTL", ignoreCase = true) &&
                !ztlZoneName.contains("Libero", ignoreCase = true)

    /**
     * Smart ranking score (0-100) weighting availability (45%), proximity (30%),
     * free/affordable tariff (15%), and ZTL safety (10%).
     */
    val smartValueScore: Int
        get() {
            val availPts = (baselineAvailability * 0.45).toInt()
            val distPts = (30 - (distanceMeters / 60)).coerceIn(0, 30)
            val pricePts = when {
                whiteLineSpots >= 4 || blueLineTariff.contains("Grat", ignoreCase = true) -> 15
                blueLineTariff.contains("1,00") || blueLineTariff.contains("1.00") -> 10
                else -> 4
            }
            val ztlPts = if (!isInsideZtl) 10 else 0
            return (availPts + distPts + pricePts + ztlPts).coerceIn(1, 100)
        }

    fun matchesCategory(category: ParkingTypeCategory): Boolean {
        return when (category) {
            ParkingTypeCategory.ALL -> true
            ParkingTypeCategory.PUBLIC -> !isPrivateGarage
            ParkingTypeCategory.PRIVATE -> isPrivateGarage
            ParkingTypeCategory.EV_CHARGING -> hasEvCharging
            ParkingTypeCategory.ACCESSIBLE -> isAccessibleDisabled
        }
    }

    fun matchesFilter(filter: ParkingSearchFilter): Boolean {
        when (filter.timeOfDay) {
            TimeOfDayFilter.ANY -> Unit
            TimeOfDayFilter.NEXT_HOUR -> {
                if (availabilityNextHour < 30) return false
            }
            TimeOfDayFilter.AFTER_6_PM -> {
                if (availabilityAfter6Pm < 40) return false
            }
        }

        when (filter.durationNeeded) {
            DurationNeededFilter.ANY -> Unit
            DurationNeededFilter.SHORT_30_MIN -> Unit
            DurationNeededFilter.MEDIUM_1_HOUR -> Unit
            DurationNeededFilter.LONG_2_PLUS_HOURS -> {
                if (!allowsLongStay) return false
            }
        }

        when (filter.parkingType) {
            ParkingTypeFilter.ALL -> Unit
            ParkingTypeFilter.METERED_BLUE -> {
                if (blueLineTariff.contains("Grat", ignoreCase = true)) return false
                if (!blueLineTariff.contains("€") && !blueLineTariff.contains("$") &&
                    !blueLineTariff.contains("£") && !blueLineTariff.contains("¥") &&
                    !blueLineTariff.contains("/h")) return false
            }
            ParkingTypeFilter.FREE_WHITE -> {
                if (whiteLineSpots <= 0 && !blueLineTariff.contains("Grat", ignoreCase = true)) return false
            }
            ParkingTypeFilter.EV_CHARGING -> {
                if (!hasEvCharging) return false
            }
        }

        return true
    }
}

enum class AvailabilityLevel {
    HIGH,
    MEDIUM,
    LOW
}

data class DepartureSignal(
    val id: String,
    val microAreaId: String,
    val microAreaName: String,
    val streetName: String,
    val latitude: Double,
    val longitude: Double,
    val createdEpochMs: Long,
    val expiryEpochMs: Long,
    val userReliabilityPercent: Int,
    val feedbackFoundCount: Int = 0,
    val feedbackNotFoundCount: Int = 0,
    val reportedAbuseCount: Int = 0,
    val isUserSubmitted: Boolean = false,
    val hasExpiredPenaltyApplied: Boolean = false
) {
    fun remainingSeconds(currentTimeMs: Long): Long {
        val diff = (expiryEpochMs - currentTimeMs) / 1000L
        return if (diff > 0) diff else 0
    }

    val isExpired: Boolean
        get() = remainingSeconds(System.currentTimeMillis()) <= 0
}

data class ParkedStay(
    val id: String,
    val microAreaId: String,
    val microAreaName: String,
    val streetName: String,
    val latitude: Double,
    val longitude: Double,
    val parkedAtEpochMs: Long,
    val duration: StayDuration,
    val expectedDepartureEpochMs: Long,
    val isUserVehicle: Boolean = false
) {
    fun remainingMinutes(currentTimeMs: Long): Long {
        val diff = (expectedDepartureEpochMs - currentTimeMs) / (60 * 1000L)
        return if (diff > 0) diff else 0
    }

    val isExpired: Boolean
        get() = remainingMinutes(System.currentTimeMillis()) <= 0
}

enum class BadgeCategory(val label: String) {
    FREQUENCY("Frequenza Segnalazioni"),
    ACCURACY("Precisione & Affidabilità"),
    COMMUNITY("Impatto Community & ZTL")
}

data class Badge(
    val id: String,
    val title: String,
    val description: String,
    val category: BadgeCategory = BadgeCategory.FREQUENCY,
    val currentProgress: Int = 0,
    val targetProgress: Int = 1,
    val tier: String = "Bronzo", // Bronzo, Argento, Oro, Platino
    val karmaReward: Int = 50,
    val isUnlocked: Boolean = false,
    val unlockedAtEpochMs: Long? = null
) {
    val progressFraction: Float
        get() = (currentProgress.toFloat() / targetProgress.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
}

data class DepartureCountdownSession(
    val spotId: String,
    val microAreaId: String,
    val microAreaName: String,
    val streetAddress: String,
    val latitude: Double,
    val longitude: Double,
    val startEpochMs: Long,
    val totalSeconds: Int = 300, // 5 min countdown
    val remainingSeconds: Int = 300,
    val isActive: Boolean = true
) {
    val progressFraction: Float
        get() = (remainingSeconds.toFloat() / totalSeconds.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    val formattedCountdown: String
        get() {
            val mins = remainingSeconds / 60
            val secs = remainingSeconds % 60
            return String.format(java.util.Locale.getDefault(), "%02d:%02d", mins, secs)
        }
}

data class ZtlGate(
    val name: String,
    val street: String,
    val latitude: Double,
    val longitude: Double,
    val activeHours: String,
    val isCameraActive: Boolean
)

data class HazardAlert(
    val type: HazardType,
    val title: String,
    val description: String,
    val location: String,
    val isCritical: Boolean = false
)

data class DistrictSector(
    val key: String,
    val title: String,
    val description: String,
    val availabilityPercent: Int,
    val availableSpotsEstimate: Int,
    val microAreaCount: Int,
    val ztlRiskLevel: String
)

data class RadarSubBlockDensity(
    val id: String,
    val name: String,
    val shortName: String,
    val description: String,
    val congestionPercent: Int, // 0 - 100%
    val estimatedSearchTimeMinutes: Int,
    val availableSpotsEstimate: Int,
    val normX: Float, // Normalized X on tactical radar canvas
    val normY: Float, // Normalized Y
    val latitude: Double,
    val longitude: Double,
    val heatRadiusDp: Float = 65f,
    val ztlStatusNote: String = "Fuori ZTL",
    val recommendation: String
) {
    val availabilityPercent: Int get() = (100 - congestionPercent).coerceIn(0, 100)

    val congestionLevelLabel: String
        get() = when {
            congestionPercent >= 80 -> "Critica"
            congestionPercent >= 60 -> "Elevata"
            congestionPercent >= 40 -> "Moderata"
            else -> "Fluida / Libera"
        }
}

data class UserProfile(
    val username: String = "Nuovo Utente",
    val email: String = "utente@parkpulse.app",
    val points: Int = 0,
    val levelRank: String = "Nuovo Pilota (Liv. 1)",
    val karmaScore: Int = 100,
    val signalsSharedCount: Int = 0,
    val signalsVerifiedCount: Int = 0,
    val parkingsRegisteredCount: Int = 0,
    val licensePlate: String = "",
    val vehicleModel: String = "",
    val vehiclePermit: VehiclePermitType = VehiclePermitType.NONE,
    val vehicleFuelType: VehicleFuelType = VehicleFuelType.HYBRID,
    val vehicleEmissionClass: VehicleEmissionClass = VehicleEmissionClass.EURO_6_EV,
    val permitNumber: String = "",
    val permitExpiryDate: String = "",
    val isPermitActive: Boolean = false,
    val activeDepartureCountdown: DepartureCountdownSession? = null,
    val notificationsEnabled: Boolean = true,
    val congestionAlertsEnabled: Boolean = true,
    val preferredSpotsAlertsEnabled: Boolean = true,
    val favoriteAreaIds: Set<String> = emptySet(),
    val favoriteAvailabilityAlertThreshold: Int = 50,
    val favoriteAvailabilityAlertsEnabled: Boolean = true,
    val monitoredSpotReleaseAlertsEnabled: Boolean = true,
    val surroundingDecongestionAlertsEnabled: Boolean = true,
    val lowSpotsAlertsEnabled: Boolean = true,
    val lowSpotsAlertThreshold: Int = 5,
    val mutedMonitoredAreaIds: Set<String> = emptySet(),
    val mutedLowSpotsAreaIds: Set<String> = emptySet(),
    val primaryWidgetFavoriteAreaId: String? = null,
    val activeStay: ParkedStay? = null,
    val hapticFeedbackEnabled: Boolean = true,
    val ecoPoints: Int = 0,
    val lowCongestionChoicesCount: Int = 0,
    val bikeUsageCount: Int = 0,
    val publicTransitCount: Int = 0,
    val occupancyUpdatesCount: Int = 0,
    val helpfulActionsCount: Int = 0,
    val badges: List<Badge> = listOf(
        Badge(
            id = "parking_scout",
            title = "Parking Scout",
            description = "Condividi 3 o più segnalazioni di posti auto liberi con la community",
            category = BadgeCategory.FREQUENCY,
            currentProgress = 0,
            targetProgress = 3,
            tier = "Oro",
            karmaReward = 60,
            isUnlocked = false
        ),
        Badge(
            id = "community_hero",
            title = "Community Hero",
            description = "Raggiungi almeno il 95% di accuratezza con 5+ conferme da altri utenti",
            category = BadgeCategory.ACCURACY,
            currentProgress = 0,
            targetProgress = 95,
            tier = "Platino",
            karmaReward = 150,
            isUnlocked = false
        ),
        Badge(
            id = "street_sentinel",
            title = "Street Sentinel",
            description = "Segnala 10 posti auto liberati nella tua città e lungo i tuoi percorsi",
            category = BadgeCategory.FREQUENCY,
            currentProgress = 0,
            targetProgress = 10,
            tier = "Argento",
            karmaReward = 80,
            isUnlocked = false
        ),
        Badge(
            id = "accurate_reporter",
            title = "Accurate Reporter",
            description = "Oltre il 90% di affidabilità confermata da altri guidatori",
            category = BadgeCategory.ACCURACY,
            currentProgress = 0,
            targetProgress = 90,
            tier = "Oro",
            karmaReward = 75,
            isUnlocked = false
        ),
        Badge(
            id = "ztl_guardian",
            title = "ZTL Guardian",
            description = "Zero violazioni varchi ZTL e utilizzo dei percorsi anti-multa intelligenti",
            category = BadgeCategory.COMMUNITY,
            currentProgress = 0,
            targetProgress = 3,
            tier = "Platino",
            karmaReward = 100,
            isUnlocked = false
        ),
        Badge(
            id = "esquilino_pioneer",
            title = "Pioniere Locale",
            description = "Condividi la prima segnalazione verificata nella tua zona attuale",
            category = BadgeCategory.COMMUNITY,
            currentProgress = 0,
            targetProgress = 1,
            tier = "Bronzo",
            karmaReward = 40,
            isUnlocked = false
        ),
        Badge(
            id = "gold_verifier",
            title = "Verificatore d'Oro",
            description = "Verifica lo stato di 15 segnalazioni create da altri guidatori",
            category = BadgeCategory.ACCURACY,
            currentProgress = 0,
            targetProgress = 15,
            tier = "Oro",
            karmaReward = 90,
            isUnlocked = false
        ),
        Badge(
            id = "centurione_500",
            title = "Centurione 500+",
            description = "Accumula 500 punti reputazione nella community di Roma",
            category = BadgeCategory.FREQUENCY,
            currentProgress = 0,
            targetProgress = 500,
            tier = "Oro",
            karmaReward = 120,
            isUnlocked = false
        ),
        Badge(
            id = "stay_planner",
            title = "Programmatore Sosta",
            description = "Registra 2 soste programmate per aiutare chi arriverà in seguito",
            category = BadgeCategory.FREQUENCY,
            currentProgress = 0,
            targetProgress = 2,
            tier = "Bronzo",
            karmaReward = 50,
            isUnlocked = false
        ),
        Badge(
            id = "contributor_bronze",
            title = "Community Contributor • Bronzo",
            description = "Invia almeno 1 segnalazione di disponibilità parcheggio con accuratezza verificata",
            category = BadgeCategory.FREQUENCY,
            currentProgress = 0,
            targetProgress = 1,
            tier = "Bronzo",
            karmaReward = 50,
            isUnlocked = false
        ),
        Badge(
            id = "contributor_silver",
            title = "Community Contributor • Argento",
            description = "Invia 5 o più segnalazioni di stalli liberi con accuratezza minima dell'80%",
            category = BadgeCategory.FREQUENCY,
            currentProgress = 0,
            targetProgress = 5,
            tier = "Argento",
            karmaReward = 100,
            isUnlocked = false
        ),
        Badge(
            id = "contributor_gold",
            title = "Community Contributor • Oro",
            description = "Invia 15 o più segnalazioni con il 90%+ di accuratezza e conferme reali",
            category = BadgeCategory.ACCURACY,
            currentProgress = 0,
            targetProgress = 15,
            tier = "Oro",
            karmaReward = 200,
            isUnlocked = false
        ),
        Badge(
            id = "contributor_platinum",
            title = "Community Contributor • Platino",
            description = "Invia 30 segnalazioni con il 95%+ di accuratezza da autista d'élite",
            category = BadgeCategory.ACCURACY,
            currentProgress = 0,
            targetProgress = 30,
            tier = "Platino",
            karmaReward = 350,
            isUnlocked = false
        ),
        Badge(
            id = "contributor_diamond",
            title = "Community Contributor • Diamante",
            description = "Raggiungi 50 segnalazioni e il 98% di accuratezza: Paladino Supremo della Sosta",
            category = BadgeCategory.ACCURACY,
            currentProgress = 0,
            targetProgress = 50,
            tier = "Diamante",
            karmaReward = 600,
            isUnlocked = false
        )
    )
) {
    val contributorStatus: CommunityContributorStatus
        get() = CommunityContributorStatus.calculate(
            reportsShared = signalsSharedCount,
            karmaScore = karmaScore,
            occupancyUpdates = occupancyUpdatesCount
        )

    val userRankInfo: UserRankBadgeInfo
        get() = UserRankBadgeInfo.fromPoints(points)
}

enum class ParkingOccupancyStatus(
    val id: String,
    val labelIt: String,
    val shortLabelIt: String,
    val availabilityPercent: Int,
    val baseVirtualPoints: Int,
    val ecoBonusPoints: Int
) {
    FREE(
        id = "free",
        labelIt = "Libero (Molti Posti)",
        shortLabelIt = "Libero",
        availabilityPercent = 85,
        baseVirtualPoints = 35,
        ecoBonusPoints = 10
    ),
    MODERATE(
        id = "moderate",
        labelIt = "Medio (Rotazione)",
        shortLabelIt = "Medio",
        availabilityPercent = 50,
        baseVirtualPoints = 35,
        ecoBonusPoints = 5
    ),
    FULL(
        id = "full",
        labelIt = "Pieno / Saturo",
        shortLabelIt = "Pieno",
        availabilityPercent = 15,
        baseVirtualPoints = 35,
        ecoBonusPoints = 0
    )
}

data class OccupancyStatusUpdateResult(
    val areaId: String,
    val areaName: String,
    val status: ParkingOccupancyStatus,
    val newAvailabilityPercent: Int,
    val virtualPointsAwarded: Int,
    val accuracyBonusPoints: Int,
    val ecoBonusPoints: Int,
    val totalVirtualPoints: Int,
    val contributorLevel: ContributorLevel,
    val userRankInfo: UserRankBadgeInfo
)

data class FavoriteAvailabilityAlert(
    val areaId: String,
    val areaName: String,
    val streetName: String,
    val currentAvailability: Int,
    val previousAvailability: Int,
    val threshold: Int,
    val availableSpots: Int,
    val isZtlActive: Boolean = false,
    val ztlZoneName: String? = null,
    val latitude: Double = 41.8992,
    val longitude: Double = 12.5028,
    val timestampEpochMs: Long = System.currentTimeMillis()
)

enum class UserActivityType(val label: String) {
    REPORTED_DEPARTURE("Segnalazione Posto Libero"),
    REGISTERED_STAY("Sosta Parcheggiata Registrata"),
    VERIFIED_SPOT("Verifica Segnalazione"),
    FOUND_SPOT("Posto Confermato Trovato"),
    COMMUNITY_BONUS("Bonus Community"),
    OCCUPANCY_STATUS_UPDATE("Aggiornamento Occupazione Stalli"),
    HELPED_DRIVER_SPOT("Aiuto Localizzazione Parcheggio"),
    ECO_LOW_CONGESTION_PARKING("Parcheggio Poco Congestionato (Eco)"),
    ECO_BIKE_MOBILITY("Mobilità in Bicicletta (Eco)"),
    ECO_PUBLIC_TRANSIT("Trasporto Pubblico (Eco)")
}

data class UserActivityRecord(
    val id: String,
    val type: UserActivityType,
    val title: String,
    val microAreaId: String,
    val microAreaName: String,
    val streetAddress: String,
    val latitude: Double,
    val longitude: Double,
    val timestampEpochMs: Long,
    val rewardPoints: Int,
    val statusNotes: String,
    val impactMetric: String
)

data class SavedCarLocation(
    val latitude: Double,
    val longitude: Double,
    val address: String,
    val parkedAtEpochMs: Long = System.currentTimeMillis(),
    val notes: String = "",
    val meterDurationMinutes: Int? = null,
    val meterExpiryEpochMs: Long? = null,
    val floorOrZone: String = ""
) {
    val isMeterActive: Boolean
        get() = meterExpiryEpochMs != null && meterExpiryEpochMs > System.currentTimeMillis()

    val remainingMeterMinutes: Int
        get() = if (meterExpiryEpochMs != null) {
            val diff = (meterExpiryEpochMs - System.currentTimeMillis()) / (1000 * 60)
            if (diff > 0) diff.toInt() else 0
        } else 0
}

enum class SpeedCameraType(val label: String, val iconName: String) {
    FIXED("Autovelox Fisso", "camera_fixed"),
    MOBILE("Postazione Mobile Polizia", "camera_mobile"),
    TUTOR_AVERAGE("Controllo Velocità Media (Tutor)", "tutor_avg"),
    TRAFFIC_LIGHT("Telecamera Semaforica (T-Red)", "traffic_light_cam")
}

enum class DataSourceReliability(val label: String, val sourceTag: String) {
    OFFICIAL_REGISTRY("Registro Ufficiale MIT / Prefettura", "MIT"),
    VERIFIED_PROVIDER("Fornitore Cartografico Verificato", "VERIFIED"),
    COMMUNITY_REPORTED("Segnalazione Community (Verificata)", "COMMUNITY")
}

data class SpeedCamera(
    val id: String,
    val name: String,
    val type: SpeedCameraType,
    val latitude: Double,
    val longitude: Double,
    val speedLimitKmh: Int,
    val roadName: String,
    val directionDegrees: Double? = null, // null if omni-directional
    val reliability: DataSourceReliability = DataSourceReliability.OFFICIAL_REGISTRY,
    val lastVerifiedDate: String = "2026-04-01",
    val notes: String = ""
)

data class MultiModalParkingOption(
    val parkingArea: MicroArea,
    val drivingTimeMinutes: Int,
    val detourMinutes: Int,
    val walkingTimeMinutes: Int,
    val walkingDistanceMeters: Int,
    val totalTripMinutes: Int,
    val estimatedCost: String,
    val recommendationScore: Int, // 0 - 100
    val recommendationReason: String
)

data class MonitoredSpotFreedAlert(
    val id: String = java.util.UUID.randomUUID().toString(),
    val areaId: String,
    val areaName: String,
    val streetName: String,
    val freedSpotsCount: Int,
    val totalAvailableSpots: Int,
    val nearbyAvailableSpots: Int,
    val isZtlActive: Boolean,
    val ztlZoneName: String?,
    val latitude: Double,
    val longitude: Double,
    val reason: String,
    val signalId: String? = null,
    val timestampEpochMs: Long = System.currentTimeMillis()
)

data class FavoriteParkingWidgetSnapshot(
    val hasFavorite: Boolean = false,
    val favoriteAreaId: String = "",
    val favoriteName: String = "Nessun preferito salvato",
    val streetName: String = "Salva un parcheggio nell'app",
    val nearbySpotsCount: Int = 0,
    val favoriteDirectSpotsCount: Int = 0,
    val nearbyAreasCount: Int = 0,
    val availabilityPercent: Int = 0,
    val isZtlActive: Boolean = false,
    val ztlLabel: String = "Fuori ZTL",
    val monitoredFavoritesCount: Int = 0,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val lastUpdatedEpochMs: Long = System.currentTimeMillis(),
    val aiNextHourAvailabilityPercent: Int? = null,
    val aiNextHourDeltaPercent: Int = 0,
    val aiNextHourLabel: String = "",
    val aiNextHourSummary: String = "",
    val isAiFirestoreBacked: Boolean = false
)

data class SurroundingZoneDecongestionAlert(
    val id: String = java.util.UUID.randomUUID().toString(),
    val favoriteAreaId: String,
    val favoriteAreaName: String,
    val streetName: String,
    val surroundingCongestionPercent: Int,
    val previousCongestionPercent: Int,
    val surroundingFreeSpots: Int,
    val nearbyAreasEvaluated: Int,
    val isZtlActive: Boolean,
    val latitude: Double,
    val longitude: Double,
    val summary: String,
    val timestampEpochMs: Long = System.currentTimeMillis()
)

enum class EcoMobilityChoice(
    val titleIt: String,
    val descriptionIt: String,
    val ecoPointsReward: Int,
    val bonusCo2Grams: Int
) {
    LOW_CONGESTION_PARKING(
        titleIt = "Parcheggio Poco Congestionato",
        descriptionIt = "Scegli una zona fluida (>= 60% posti liberi) riducendo i giri a vuoto",
        ecoPointsReward = 25,
        bonusCo2Grams = 320
    ),
    BICYCLE(
        titleIt = "Mobilità in Bicicletta",
        descriptionIt = "Completa l'ultimo miglio o lo spostamento urbano in bicicletta",
        ecoPointsReward = 40,
        bonusCo2Grams = 780
    ),
    PUBLIC_TRANSIT(
        titleIt = "Trasporto Pubblico",
        descriptionIt = "Parcheggio scambiatore + metro, tram o autobus urbano",
        ecoPointsReward = 35,
        bonusCo2Grams = 620
    )
}

data class FavoriteLowSpotsAlert(
    val id: String = java.util.UUID.randomUUID().toString(),
    val areaId: String,
    val areaName: String,
    val streetName: String,
    val remainingSpots: Int,
    val threshold: Int = 5,
    val availabilityPercent: Int,
    val isZtlActive: Boolean,
    val ztlZoneName: String? = null,
    val blueLineTariff: String = "1,50 €/h",
    val latitude: Double,
    val longitude: Double,
    val timestampEpochMs: Long = System.currentTimeMillis(),
    val summary: String = "Attenzione: solo $remainingSpots posti rimasti in $areaName (soglia < $threshold)."
)

data class FavoriteQuickAccessItem(
    val area: MicroArea,
    val usageCount: Int = 1,
    val lastUsedEpochMs: Long = System.currentTimeMillis(),
    val isPinnedQuickAccess: Boolean = false,
    val quickCategory: String = "Frequente",
    val availableSpots: Int = 8,
    val lowSpotsAlertEnabled: Boolean = true
)

enum class GarageRateSortOption(
    val labelIt: String,
    val labelEn: String
) {
    CHEAPEST("Più Economico", "Cheapest"),
    CLOSEST("Più Vicino", "Closest"),
    MOST_AVAILABLE("Più Posti", "Most Spots")
}

data class NearbyGarageRate(
    val id: String,
    val name: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val hourlyRateEur: Double,
    val currencySymbol: String = "€",
    val dailyMaxEur: Double,
    val isCovered: Boolean = true,
    val isOpen24Hours: Boolean = true,
    val availableSpotsEstimate: Int = 14,
    val distanceMeters: Int = 250,
    val evChargingAvailable: Boolean = false,
    val isLiveFetched: Boolean = false,
    val sourceLabel: String = "Tariffe Locali Verificate",
    val lastUpdatedEpochMs: Long = System.currentTimeMillis()
) {
    val formattedHourlyRate: String
        get() = if (hourlyRateEur <= 0.01) "Gratis"
        else "$currencySymbol${String.format(java.util.Locale.ITALIAN, "%.2f", hourlyRateEur)}/h"

    val formattedDailyMax: String
        get() = if (dailyMaxEur <= 0.01) "Gratis"
        else "$currencySymbol${String.format(java.util.Locale.ITALIAN, "%.2f", dailyMaxEur)}/24h"

    val estimatedThreeHoursCost: Double
        get() = kotlin.math.min(hourlyRateEur * 3.0, dailyMaxEur)
}

data class NearbyFavoriteReavailableAlert(
    val id: String = java.util.UUID.randomUUID().toString(),
    val areaId: String,
    val areaName: String,
    val streetName: String,
    val distanceFromUserMeters: Int,
    val previousAvailability: Int,
    val currentAvailability: Int,
    val availableSpots: Int,
    val blueLineTariff: String = "1,50 €/h",
    val isZtlActive: Boolean = false,
    val ztlZoneName: String? = null,
    val latitude: Double,
    val longitude: Double,
    val timestampEpochMs: Long = System.currentTimeMillis(),
    val summary: String = "Preferito tornato disponibile a ${distanceFromUserMeters}m: $areaName (~$availableSpots posti liberi)"
)

data class CrowdSourcedVacancyReport(
    val areaId: String,
    val areaName: String,
    val status: ParkingOccupancyStatus,
    val reportedAvailabilityPercent: Int,
    val reportCount: Int = 1,
    val fullReportCount: Int = if (status == ParkingOccupancyStatus.FULL) 1 else 0,
    val reporterName: String = "Community",
    val timestampEpochMs: Long = System.currentTimeMillis(),
    val isCloudSynced: Boolean = false
)

data class NextHourAiAreaForecast(
    val areaId: String,
    val areaName: String,
    val streetName: String,
    val currentAvailabilityPercent: Int,
    val predictedNextHourPercent: Int,
    val estimatedFreeSpotsNextHour: Int,
    val deltaPercent: Int,
    val targetTimeLabel: String,
    val isPeakCongestion: Boolean
)

data class NextHourAiWidgetForecast(
    val targetHourLabel: String = "+1h",
    val predictedAvailabilityPercent: Int = 50,
    val currentAvailabilityPercent: Int = 50,
    val deltaPercent: Int = 0,
    val estimatedTotalFreeSpotsNextHour: Int = 0,
    val confidencePercent: Int = 90,
    val trendLabel: String = "Stabile",
    val aiSummaryIt: String = "Analisi AI serie storiche Firestore per l'ora successiva",
    val aiSummaryEn: String = "AI analysis of Firestore historical trends for the next hour",
    val bestAreaId: String? = null,
    val bestAreaName: String = "",
    val bestAreaNextHourPercent: Int = 0,
    val bestAreaFreeSpotsNextHour: Int = 0,
    val areasAnalyzedCount: Int = 0,
    val historicalRecordsCount: Int = 0,
    val firestoreSource: String = "Cloud Firestore (/parking_historical_trends)",
    val modelUsed: String = "Gemini AI Historical Forecaster",
    val isFromRemoteGemini: Boolean = false,
    val isLoading: Boolean = false,
    val areaForecasts: List<NextHourAiAreaForecast> = emptyList(),
    val generatedAtEpochMs: Long = System.currentTimeMillis()
)


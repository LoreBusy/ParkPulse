package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.model.Badge
import com.example.data.model.EcoMobilityChoice
import com.example.data.model.FavoriteAvailabilityAlert
import com.example.data.model.FavoriteLowSpotsAlert
import com.example.data.model.MonitoredSpotFreedAlert
import com.example.data.model.NearbyFavoriteReavailableAlert
import com.example.data.model.SurroundingZoneDecongestionAlert
import com.example.data.local.UserPreferencesManager
import com.example.util.FavoriteAvailabilityWorker
import com.example.util.FavoriteLowSpotsMonitorService
import com.example.util.ParkingNotificationService
import com.example.widget.FavoriteParkingWidgetUpdater
import com.example.data.model.DepartureSignal
import com.example.data.model.DistrictSector
import com.example.data.model.FeedbackType
import com.example.data.model.HazardAlert
import com.example.data.model.HazardType
import com.example.data.model.CrowdSourcedVacancyReport
import com.example.data.model.MicroArea
import com.example.data.model.OccupancyStatusUpdateResult
import com.example.data.model.ParkedStay
import com.example.data.model.ParkingOccupancyStatus
import com.example.data.model.StayDuration
import com.example.data.model.UserProfile
import com.example.data.model.UserRankBadgeInfo
import com.example.data.model.ZtlGate
import com.example.data.model.ZtlZone
import com.example.data.model.HistoricalTariffRecord
import com.example.data.model.PriceEstimateResult
import com.example.util.ParkingPriceEstimator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import com.example.data.local.ParkingDatabase
import com.example.data.local.entity.DepartureSignalEntity
import com.example.data.local.entity.FavoriteParkingAreaEntity
import com.example.data.local.entity.MicroAreaEntity
import com.example.data.local.entity.UserActivityEntity
import com.example.data.local.entity.UserParkingReportEntity
import com.example.data.model.VehicleEmissionClass
import com.example.data.model.VehicleFuelType
import com.example.data.model.VehiclePermitType
import com.example.data.model.RadarSubBlockDensity
import com.example.data.model.UserActivityRecord
import com.example.data.model.UserActivityType
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID
import com.example.data.firestore.FirestoreSyncManager
import com.example.data.model.TrafficEtaResult
import com.example.data.provider.CityRegion
import com.example.data.provider.GlobalCityProvider
import com.example.util.TrafficEtaService
import com.example.util.PlacesAutocompleteService
import com.example.data.model.UserSettings
import com.example.data.model.PlacePrediction
import com.example.data.model.LeaderboardEntry
import com.google.android.gms.maps.model.LatLng
import com.example.data.model.UserSubmittedReport
import com.example.data.model.ReportCategory
import com.example.data.model.ReportStatus
import com.example.data.model.RoadClosureEvent
import com.example.data.model.TerminiEsquilinoRoadClosureFeed
import com.example.data.ai.GeminiCopilotService
import com.google.firebase.auth.FirebaseUser
import com.example.data.model.SavedCarLocation
import com.example.data.model.SpeedCamera
import com.example.data.model.MultiModalParkingOption
import com.example.data.provider.SpeedCameraDataProvider
import com.example.data.provider.OfficialMitSpeedCameraProvider
import com.example.data.provider.SpeedCameraWarning
import com.example.data.provider.ParkingDataProvider
import com.example.data.provider.DynamicParkingDataProvider
import com.example.data.provider.RomanZtlPublicDataProvider
import com.example.data.provider.ZtlLiveStatusFeed
import com.example.data.provider.ZtlZoneLiveStatus

class ParkingRepository {

    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    private val initialMicroAreas = listOf(
        MicroArea(
            id = "via_giolitti_stazione",
            name = "Stazione Termini (Ala Binari Giolitti)",
            streetName = "Via Giovanni Giolitti",
            latitude = 41.8992,
            longitude = 12.5035,
            distanceMeters = 80,
            radiusMeters = 50,
            baselineAvailability = 24,
            blueLineTariff = "€1,50/h (08:00 - 20:00)",
            whiteLineSpots = 0,
            ztlZoneName = "Fuori ZTL (Attenzione corsia preferenziale Taxi/Bus)",
            isZtlBoundary = false,
            cleaningSchedule = "Lunedì 00:00 - 06:00",
            normX = 0.35f,
            normY = 0.25f,
            activeSignalsCount = 1,
            upcomingDeparturesCount = 1,
            hasEvCharging = true,
            allowsLongStay = false,
            isEveningFree = true,
            availabilityNextHour = 20,
            availabilityAfter6Pm = 60
        ),
        MicroArea(
            id = "via_marsala_nord",
            name = "Termini Nord (Ingresso Marsala)",
            streetName = "Via Marsala",
            latitude = 41.9028,
            longitude = 12.5028,
            distanceMeters = 150,
            radiusMeters = 45,
            baselineAvailability = 35,
            blueLineTariff = "€1,50/h (08:00 - 20:00)",
            whiteLineSpots = 2,
            ztlZoneName = "Fuori ZTL",
            isZtlBoundary = false,
            cleaningSchedule = "Mercoledì 00:00 - 06:00",
            normX = 0.55f,
            normY = 0.15f,
            activeSignalsCount = 0,
            upcomingDeparturesCount = 0,
            hasEvCharging = false,
            allowsLongStay = true,
            isEveningFree = true,
            availabilityNextHour = 32,
            availabilityAfter6Pm = 50
        ),
        MicroArea(
            id = "via_filippo_turati",
            name = "Via Filippo Turati (Adiacente Termini)",
            streetName = "Via Filippo Turati",
            latitude = 41.8988,
            longitude = 12.5052,
            distanceMeters = 220,
            radiusMeters = 40,
            baselineAvailability = 32,
            blueLineTariff = "€1,50/h (08:00 - 20:00)",
            whiteLineSpots = 1,
            ztlZoneName = "Fuori ZTL (Strada a senso unico stretto)",
            isZtlBoundary = false,
            cleaningSchedule = "Martedì 00:00 - 06:00",
            normX = 0.45f,
            normY = 0.32f,
            activeSignalsCount = 0,
            upcomingDeparturesCount = 1,
            hasEvCharging = false,
            allowsLongStay = true,
            isEveningFree = true,
            availabilityNextHour = 28,
            availabilityAfter6Pm = 65
        ),
        MicroArea(
            id = "via_principe_amedeo",
            name = "Via Principe Amedeo (Centro Esquilino)",
            streetName = "Via Principe Amedeo",
            latitude = 41.8975,
            longitude = 12.5040,
            distanceMeters = 340,
            radiusMeters = 50,
            baselineAvailability = 52,
            blueLineTariff = "€1,00/h (08:00 - 20:00)",
            whiteLineSpots = 5,
            ztlZoneName = "Fuori ZTL",
            isZtlBoundary = false,
            cleaningSchedule = "Giovedì 00:00 - 06:00 (RIMOZIONE FORZATA)",
            normX = 0.42f,
            normY = 0.42f,
            activeSignalsCount = 1,
            upcomingDeparturesCount = 2,
            hasEvCharging = true,
            allowsLongStay = true,
            isEveningFree = true,
            availabilityNextHour = 48,
            availabilityAfter6Pm = 72
        ),
        MicroArea(
            id = "via_cavour_santa_maria",
            name = "Via Cavour (Basilica S. Maria Maggiore)",
            streetName = "Via Cavour",
            latitude = 41.8978,
            longitude = 12.4984,
            distanceMeters = 380,
            radiusMeters = 55,
            baselineAvailability = 18,
            blueLineTariff = "€1,50/h (08:00 - 20:00)",
            whiteLineSpots = 0,
            ztlZoneName = "LIMITE ZTL Centro Storico (Telecamera Varco)",
            isZtlBoundary = true,
            cleaningSchedule = "Venerdì 00:00 - 06:00",
            normX = 0.22f,
            normY = 0.45f,
            activeSignalsCount = 0,
            upcomingDeparturesCount = 0,
            hasEvCharging = false,
            allowsLongStay = false,
            isEveningFree = false,
            availabilityNextHour = 15,
            availabilityAfter6Pm = 30
        ),
        MicroArea(
            id = "pza_vittorio_nord",
            name = "Piazza Vittorio (Portici Nord)",
            streetName = "Piazza Vittorio Emanuele II",
            latitude = 41.8962,
            longitude = 12.5048,
            distanceMeters = 450,
            radiusMeters = 65,
            baselineAvailability = 74,
            blueLineTariff = "€1,00/h (08:00 - 20:00)",
            whiteLineSpots = 7,
            ztlZoneName = "Fuori ZTL",
            isZtlBoundary = false,
            cleaningSchedule = "Sabato 00:00 - 06:00",
            normX = 0.60f,
            normY = 0.55f,
            activeSignalsCount = 1,
            upcomingDeparturesCount = 3,
            hasEvCharging = true,
            allowsLongStay = true,
            isEveningFree = true,
            availabilityNextHour = 68,
            availabilityAfter6Pm = 85
        ),
        MicroArea(
            id = "pza_vittorio_sud",
            name = "Piazza Vittorio (Lato Carlo Alberto / Giardini)",
            streetName = "Via Carlo Alberto",
            latitude = 41.8950,
            longitude = 12.5038,
            distanceMeters = 520,
            radiusMeters = 60,
            baselineAvailability = 61,
            blueLineTariff = "€1,00/h (08:00 - 20:00)",
            whiteLineSpots = 4,
            ztlZoneName = "Fuori ZTL",
            isZtlBoundary = false,
            cleaningSchedule = "Lunedì 00:00 - 06:00",
            normX = 0.68f,
            normY = 0.68f,
            activeSignalsCount = 0,
            upcomingDeparturesCount = 1,
            hasEvCharging = false,
            allowsLongStay = true,
            isEveningFree = true,
            availabilityNextHour = 55,
            availabilityAfter6Pm = 80
        ),
        MicroArea(
            id = "via_merulana_dante",
            name = "Via Merulana (Tratto Piazza Dante)",
            streetName = "Via Merulana",
            latitude = 41.8918,
            longitude = 12.5034,
            distanceMeters = 610,
            radiusMeters = 70,
            baselineAvailability = 66,
            blueLineTariff = "€1,00/h (08:00 - 20:00)",
            whiteLineSpots = 4,
            ztlZoneName = "Fuori ZTL (Stalli carico merci fino ore 10:00)",
            isZtlBoundary = false,
            cleaningSchedule = "Martedì 00:00 - 06:00",
            normX = 0.48f,
            normY = 0.80f,
            activeSignalsCount = 0,
            upcomingDeparturesCount = 2,
            hasEvCharging = false,
            allowsLongStay = true,
            isEveningFree = true,
            availabilityNextHour = 62,
            availabilityAfter6Pm = 78
        ),
        MicroArea(
            id = "viale_manzoni",
            name = "Viale Manzoni (Asse Tramviario)",
            streetName = "Viale Manzoni",
            latitude = 41.8906,
            longitude = 12.5072,
            distanceMeters = 750,
            radiusMeters = 75,
            baselineAvailability = 68,
            blueLineTariff = "€1,00/h (08:00 - 20:00)",
            whiteLineSpots = 9,
            ztlZoneName = "Fuori ZTL (Divieto assoluto su sede rotaie)",
            isZtlBoundary = false,
            cleaningSchedule = "Mercoledì 00:00 - 06:00",
            normX = 0.78f,
            normY = 0.85f,
            activeSignalsCount = 0,
            upcomingDeparturesCount = 1,
            hasEvCharging = true,
            allowsLongStay = true,
            isEveningFree = true,
            availabilityNextHour = 65,
            availabilityAfter6Pm = 82
        )
    )

    val catalogMicroAreas: List<MicroArea> get() = initialMicroAreas

    private val _microAreas = MutableStateFlow<List<MicroArea>>(emptyList())
    val microAreas: StateFlow<List<MicroArea>> = _microAreas.asStateFlow()

    private val _crowdSourcedVacancyReports = MutableStateFlow<Map<String, CrowdSourcedVacancyReport>>(emptyMap())
    val crowdSourcedVacancyReports: StateFlow<Map<String, CrowdSourcedVacancyReport>> =
        _crowdSourcedVacancyReports.asStateFlow()


    private val _savedCarLocation = MutableStateFlow<SavedCarLocation?>(null)
    val savedCarLocation: StateFlow<SavedCarLocation?> = _savedCarLocation.asStateFlow()

    val speedCameraProvider: SpeedCameraDataProvider = OfficialMitSpeedCameraProvider()
    val parkingDataProvider: ParkingDataProvider = DynamicParkingDataProvider()

    private val _activeSignals = MutableStateFlow<List<DepartureSignal>>(emptyList())
    val activeSignals: StateFlow<List<DepartureSignal>> = _activeSignals.asStateFlow()

    private val _activeParkedStays = MutableStateFlow<List<ParkedStay>>(emptyList())
    val activeParkedStays: StateFlow<List<ParkedStay>> = _activeParkedStays.asStateFlow()

    private val _userProfile = MutableStateFlow(UserProfile())
    val userProfile: StateFlow<UserProfile> = _userProfile.asStateFlow()

    private val _userActivities = MutableStateFlow<List<UserActivityRecord>>(emptyList())
    val userActivities: StateFlow<List<UserActivityRecord>> = _userActivities.asStateFlow()

    private val _ztlZones = MutableStateFlow<List<ZtlZone>>(ZtlZone.ROMA_ZTL_ZONES)
    val ztlZones: List<ZtlZone> get() = _ztlZones.value
    val ztlZonesFlow: StateFlow<List<ZtlZone>> = _ztlZones.asStateFlow()

    // Historical Firestore Parking Tariffs for Municipal Price Estimation
    private val _historicalTariffs = MutableStateFlow<List<HistoricalTariffRecord>>(ParkingPriceEstimator.DEFAULT_HISTORICAL_TARIFFS)
    val historicalTariffs: StateFlow<List<HistoricalTariffRecord>> = _historicalTariffs.asStateFlow()

    // Authenticated User Submitted Reports ("My Reports" feature)
    private val _userSubmittedReports = MutableStateFlow<List<UserSubmittedReport>>(createInitialUserReports())
    val userSubmittedReports: StateFlow<List<UserSubmittedReport>> = _userSubmittedReports.asStateFlow()

    // Google Search Grounded Road Closures & Events (Termini-Esquilino)
    private val _roadClosureFeed = MutableStateFlow<TerminiEsquilinoRoadClosureFeed>(GeminiCopilotService().getVerifiedRomanRoadClosures())
    val roadClosureFeed: StateFlow<TerminiEsquilinoRoadClosureFeed> = _roadClosureFeed.asStateFlow()

    private fun createInitialUserReports(): List<UserSubmittedReport> {
        return emptyList()
    }

    private val defaultZtlGates = listOf(
        ZtlGate("Varco Via Cavour", "Via Cavour alt. Via Farini", 41.8978, 12.4984, "06:30 - 18:00 (Lun-Ven), 14:00 - 18:00 (Sab)", true),
        ZtlGate("Varco Via Giolitti", "Via Giolitti alt. Via di Santa Bibiana", 41.8960, 12.5090, "Vigile / Telecamera notturna", true),
        ZtlGate("Varco San Lorenzo (Tiburtina)", "Via Tiburtina alt. Piazzale Verano", 41.9008, 12.5180, "21:00 - 03:00 (Ven-Sab)", true),
        ZtlGate("Varco Trastevere", "Piazza Belli / Ponte Garibaldi", 41.8890, 12.4740, "06:30 - 10:00 (Tutti i giorni) / Notturna", true)
    )
    private val _ztlGates = MutableStateFlow(defaultZtlGates)
    val ztlGates: List<ZtlGate> get() = _ztlGates.value
    val ztlGatesFlow: StateFlow<List<ZtlGate>> = _ztlGates.asStateFlow()

    private val defaultRomanHazards = listOf(
        HazardAlert(
            type = HazardType.ZTL,
            title = "Attenzione Varco ZTL Centro Storico a 350m",
            description = "Il varco di Via Cavour è attivo. L'accesso non autorizzato comporta multa automatica da 83€ a 332€.",
            location = "Via Cavour / S. Maria Maggiore",
            isCritical = true
        ),
        HazardAlert(
            type = HazardType.LAVAGGIO_STRADE,
            title = "Lavaggio Strade Notturno in arrivo",
            description = "Controlla la segnaletica locale per eventuale pulizia meccanizzata notturna con rimozione.",
            location = "Zona Locale",
            isCritical = false
        ),
        HazardAlert(
            type = HazardType.TARIFFA_BLU,
            title = "Tariffe Sosta Differenziate",
            description = "Confronta le strisce blu con gli stalli gratuiti circostanti per massimizzare il risparmio.",
            location = "Asse Urbano",
            isCritical = false
        ),
        HazardAlert(
            type = HazardType.STALLO_MERCI,
            title = "Verifica stalli carico/scarico",
            description = "Gli stalli gialli merci sono riservati nelle fasce lavorative. Controlla sempre i cartelli prima della sosta.",
            location = "Arteria Commerciale",
            isCritical = true
        )
    )
    private val _hazards = MutableStateFlow(defaultRomanHazards)
    val romanHazards: List<HazardAlert> get() = _hazards.value
    val hazardsFlow: StateFlow<List<HazardAlert>> = _hazards.asStateFlow()

    private val defaultSectors = listOf(
        DistrictSector("termini_stazione", "Termini - Asse Ferroviario", "Elevata pressione, rotazione rapida, posti taxi e carico viaggiatori.", 26, 12, 3, "Basso (Fuori ZTL)"),
        DistrictSector("esquilino_nord", "Esquilino Nord - Turati/Amedeo", "Densità residenziale mista, strade a senso unico, media disponibilità.", 48, 28, 2, "Basso"),
        DistrictSector("piazza_vittorio", "Piazza Vittorio & Portici", "Ampio perimetro con strisce blu e bianche, ottima probabilità.", 68, 54, 2, "Basso"),
        DistrictSector("merulana_manzoni", "Merulana - Manzoni - Dante", "Arterie larghe, collegamento San Giovanni, buona disponibilità.", 67, 49, 2, "Medio (Confine Rione Monti)")
    )
    private val _sectors = MutableStateFlow(defaultSectors)
    val sectors: List<DistrictSector> get() = _sectors.value
    val sectorsFlow: StateFlow<List<DistrictSector>> = _sectors.asStateFlow()

    private val defaultRadarSubBlocks: List<RadarSubBlockDensity> = listOf(
        RadarSubBlockDensity(
            id = "termini_ala_giolitti",
            name = "Stazione Termini (Ala Binari Giolitti)",
            shortName = "Termini Giolitti",
            description = "Pressione massima per partenze/arrivi treni. Stalli a rotazione velocissima.",
            congestionPercent = 92,
            estimatedSearchTimeMinutes = 22,
            availableSpotsEstimate = 4,
            normX = 0.35f,
            normY = 0.22f,
            latitude = 41.8992,
            longitude = 12.5035,
            heatRadiusDp = 65f,
            ztlStatusNote = "Fuori ZTL (Corsia bus vigilata)",
            recommendation = "Sconsigliata sosta lunga. Usare sosta rapida carico/scarico."
        ),
        RadarSubBlockDensity(
            id = "termini_marsala_nord",
            name = "Termini Nord (Piazza Cinquecento / Marsala)",
            shortName = "Marsala Nord",
            description = "Fronte hotel e collegamenti navette aeroportuali. Elevato traffico taxi.",
            congestionPercent = 85,
            estimatedSearchTimeMinutes = 18,
            availableSpotsEstimate = 7,
            normX = 0.55f,
            normY = 0.14f,
            latitude = 41.9028,
            longitude = 12.5028,
            heatRadiusDp = 60f,
            ztlStatusNote = "Fuori ZTL",
            recommendation = "Ricerca difficile dopo le 09:00. Pochi stalli bianchi."
        ),
        RadarSubBlockDensity(
            id = "esquilino_turati_amedeo",
            name = "Esquilino Centro (Via Turati & Amedeo)",
            shortName = "Turati / Amedeo",
            description = "Strade rettilinee a senso unico ad alta densità commerciale.",
            congestionPercent = 74,
            estimatedSearchTimeMinutes = 14,
            availableSpotsEstimate = 14,
            normX = 0.46f,
            normY = 0.34f,
            latitude = 41.8988,
            longitude = 12.5052,
            heatRadiusDp = 58f,
            ztlStatusNote = "Fuori ZTL (Lavaggio strade Lun/Mar)",
            recommendation = "Controllare sempre i cartelli del lavaggio notturno."
        ),
        RadarSubBlockDensity(
            id = "piazza_vittorio_nord",
            name = "Piazza Vittorio Emanuele II (Portici Nord)",
            shortName = "P.zza Vittorio Nord",
            description = "Perimetro monumentale ampio con stalli blu e bianche a spina di pesce.",
            congestionPercent = 42,
            estimatedSearchTimeMinutes = 6,
            availableSpotsEstimate = 46,
            normX = 0.62f,
            normY = 0.50f,
            latitude = 41.8962,
            longitude = 12.5048,
            heatRadiusDp = 75f,
            ztlStatusNote = "Fuori ZTL (Ideale per raggiungere centro)",
            recommendation = "Zona consigliata: turnover costante e stalli bianchi gratuiti."
        ),
        RadarSubBlockDensity(
            id = "piazza_vittorio_sud",
            name = "Piazza Vittorio Sud (Machiavelli & Ferruccio)",
            shortName = "P.zza Vittorio Sud",
            description = "Area residenziale alberata, vicina a fermata Metro A e mercato rionale.",
            congestionPercent = 48,
            estimatedSearchTimeMinutes = 7,
            availableSpotsEstimate = 32,
            normX = 0.68f,
            normY = 0.66f,
            latitude = 41.8940,
            longitude = 12.5065,
            heatRadiusDp = 62f,
            ztlStatusNote = "Fuori ZTL (Presenza colonnine EV)",
            recommendation = "Ottima per soste superiori alle 2 ore con tariffa standard."
        ),
        RadarSubBlockDensity(
            id = "merulana_maggiore",
            name = "Asse Merulana (S. Maria Maggiore / S. Prassede)",
            shortName = "Merulana / Basilica",
            description = "Arteria di collegamento verso Rione Monti e Colosseo.",
            congestionPercent = 56,
            estimatedSearchTimeMinutes = 9,
            availableSpotsEstimate = 22,
            normX = 0.32f,
            normY = 0.58f,
            latitude = 41.8965,
            longitude = 12.5005,
            heatRadiusDp = 55f,
            ztlStatusNote = "Confine ZTL Centro Storico a 250m",
            recommendation = "Attenzione ai varchi ZTL attivi verso Via Cavour."
        ),
        RadarSubBlockDensity(
            id = "piazza_dante_manzoni",
            name = "Piazza Dante & Viale Manzoni",
            shortName = "P.zza Dante / Manzoni",
            description = "Zona silenziosa con strade ampie e parcheggio agevole anche in orari di punta.",
            congestionPercent = 32,
            estimatedSearchTimeMinutes = 3,
            availableSpotsEstimate = 42,
            normX = 0.52f,
            normY = 0.78f,
            latitude = 41.8912,
            longitude = 12.5058,
            heatRadiusDp = 70f,
            ztlStatusNote = "Fuori ZTL",
            recommendation = "Punto strategico: probabilità di trovare posto >80%."
        ),
        RadarSubBlockDensity(
            id = "san_lorenzo_bibiana",
            name = "Santa Bibiana / Varco San Lorenzo Est",
            shortName = "Varco S. Bibiana",
            description = "Strettoia sotto i binari ferroviari verso il quartiere universitario.",
            congestionPercent = 89,
            estimatedSearchTimeMinutes = 20,
            availableSpotsEstimate = 5,
            normX = 0.82f,
            normY = 0.38f,
            latitude = 41.8960,
            longitude = 12.5090,
            heatRadiusDp = 55f,
            ztlStatusNote = "ZTL San Lorenzo Notturna Ven-Sab",
            recommendation = "Rischio multa elevato la sera nel weekend."
        )
    )

    private val _radarSubBlocks = MutableStateFlow(defaultRadarSubBlocks)
    val radarSubBlocks: List<RadarSubBlockDensity> get() = _radarSubBlocks.value
    val radarSubBlocksFlow: StateFlow<List<RadarSubBlockDensity>> = _radarSubBlocks.asStateFlow()

    private var database: ParkingDatabase? = null
    private var attachDbJob: kotlinx.coroutines.Job? = null
    private var firestoreSyncJob: Job? = null

    @Volatile
    private var hasPerformedInitialFavoriteSeed: Boolean = false

    @Volatile
    private var citySelectionEpoch: Long = 0L
    private val pendingFavoriteAdds = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    private val pendingFavoriteRemoves = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    private val _favoriteEntities = MutableStateFlow<List<FavoriteParkingAreaEntity>>(emptyList())
    val favoriteEntities: StateFlow<List<FavoriteParkingAreaEntity>> = _favoriteEntities.asStateFlow()

    private val _latestLowSpotsAlert = MutableStateFlow<FavoriteLowSpotsAlert?>(null)
    val latestLowSpotsAlert: StateFlow<FavoriteLowSpotsAlert?> = _latestLowSpotsAlert.asStateFlow()

    private val _latestNearbyFavoriteReavailableAlert = MutableStateFlow<NearbyFavoriteReavailableAlert?>(null)
    val latestNearbyFavoriteReavailableAlert: StateFlow<NearbyFavoriteReavailableAlert?> = _latestNearbyFavoriteReavailableAlert.asStateFlow()

    private val previousUnavailableFavoriteIds = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    private val previousFavoriteAvailabilitySnapshot = java.util.concurrent.ConcurrentHashMap<String, Int>()

    private val _isOfflineMode = MutableStateFlow(false)
    val isOfflineMode: StateFlow<Boolean> = _isOfflineMode.asStateFlow()

    private val _lastCacheSyncEpochMs = MutableStateFlow(System.currentTimeMillis())
    val lastCacheSyncEpochMs: StateFlow<Long> = _lastCacheSyncEpochMs.asStateFlow()

    // Global Region & City Provider state (starts universal GPS-ready)
    private val _selectedCity = MutableStateFlow(GlobalCityProvider.GLOBAL_GPS_DEFAULT_CITY)
    val selectedCity: StateFlow<CityRegion> = _selectedCity.asStateFlow()

    // Real-Time Traffic ETA Service
    private val trafficEtaService = TrafficEtaService()
    private val _selectedAreaTrafficEta = MutableStateFlow<TrafficEtaResult?>(null)
    val selectedAreaTrafficEta: StateFlow<TrafficEtaResult?> = _selectedAreaTrafficEta.asStateFlow()

    // Language Preference state (en / it)
    private val _languagePreference = MutableStateFlow("it")
    val languagePreference: StateFlow<String> = _languagePreference.asStateFlow()

    // Places Autocomplete Service
    private val placesAutocompleteService = PlacesAutocompleteService()
    private var searchPlacesJob: Job? = null
    private val _recentSearchQueries = MutableStateFlow<List<String>>(emptyList())
    private val _partialQuerySuggestions = MutableStateFlow(
        placesAutocompleteService.suggestPartialQueries("", null)
    )
    val partialQuerySuggestions: StateFlow<List<PlacesAutocompleteService.PartialQuerySuggestion>> =
        _partialQuerySuggestions.asStateFlow()
    private val _placePredictions = MutableStateFlow<List<PlacePrediction>>(emptyList())
    val placePredictions: StateFlow<List<PlacePrediction>> = _placePredictions.asStateFlow()
    private val _isSearchingPlaces = MutableStateFlow(false)
    val isSearchingPlaces: StateFlow<Boolean> = _isSearchingPlaces.asStateFlow()

    // Dynamic User Preferences (Theme, Language, Units, Currency, Onboarding)
    private val _userSettings = MutableStateFlow(UserSettings())
    val userSettings: StateFlow<UserSettings> = _userSettings.asStateFlow()

    // Live Community Leaderboard
    private val _leaderboard = MutableStateFlow<List<LeaderboardEntry>>(LeaderboardEntry.DEFAULT_COMMUNITY_LEADERBOARD)
    val leaderboard: StateFlow<List<LeaderboardEntry>> = _leaderboard.asStateFlow()

    var firestoreSyncManager: FirestoreSyncManager? = null
        private set
    var currentUserId: String? = null
        private set

    // Roma Servizi per la Mobilità Public Open Data Feed
    private val ztlPublicDataProvider = RomanZtlPublicDataProvider()
    val ztlPublicStatusFeed: StateFlow<ZtlLiveStatusFeed> = ztlPublicDataProvider.liveStatusFeed

    fun refreshZtlPublicData(): ZtlLiveStatusFeed {
        return ztlPublicDataProvider.refreshLiveStatus()
    }


    fun detachFirestoreSync() {
        firestoreSyncJob?.cancel()
        firestoreSyncJob = null
        currentUserId = null
        firestoreSyncManager = null
    }

    fun attachFirestoreSync(manager: FirestoreSyncManager, userId: String? = null) {
        this.firestoreSyncManager = manager
        this.currentUserId = userId
        firestoreSyncJob?.cancel()
        firestoreSyncJob = scope.launch {
            launch {
                manager.observeLeaderboard(userId).collect { entries ->
                    if (entries.isNotEmpty()) {
                        _leaderboard.value = entries
                    }
                }
            }
            if (userId != null) {
                launch {
                    var initialRemoteSyncDone = false
                    var lastSeenRemoteIds = emptySet<String>()
                    manager.observeFavoriteSpots(userId).collect { remoteSpots ->
                        val activeRemote = remoteSpots.filter { !pendingFavoriteRemoves.contains(it.areaId) }
                        val remoteIds = activeRemote.map { it.areaId }.toSet()

                        // First sync on sign-in: push any pre-existing local Room favorites not yet in Firestore
                        if (!initialRemoteSyncDone) {
                            initialRemoteSyncDone = true
                            val localOnly = _favoriteEntities.value.filter {
                                !remoteIds.contains(it.areaId) && !pendingFavoriteRemoves.contains(it.areaId)
                            }
                            if (localOnly.isNotEmpty()) {
                                val prof = _userProfile.value
                                localOnly.forEach { entity ->
                                    manager.syncFavorite(
                                        userId = userId,
                                        area = entity.toMicroArea(),
                                        isFavorite = true,
                                        alertThresholdPercent = prof.favoriteAvailabilityAlertThreshold,
                                        alertsEnabled = prof.favoriteAvailabilityAlertsEnabled,
                                        isPinnedQuickAccess = entity.isPinnedQuickAccess
                                    )
                                }
                            }
                        }

                        if (activeRemote.isNotEmpty()) {
                            val remoteModels = activeRemote.map { it.toMicroArea() }
                            _microAreas.update { existing ->
                                val existingMap = existing.associateBy { it.id }.toMutableMap()
                                remoteModels.forEach { remoteArea ->
                                    val prev = existingMap[remoteArea.id]
                                    if (prev == null) {
                                        existingMap[remoteArea.id] = remoteArea
                                    } else {
                                        existingMap[remoteArea.id] = prev.copy(
                                            name = remoteArea.name,
                                            streetName = remoteArea.streetName,
                                            latitude = remoteArea.latitude,
                                            longitude = remoteArea.longitude
                                        )
                                    }
                                }
                                existingMap.values.toList()
                            }

                            val existingById = _favoriteEntities.value.associateBy { it.areaId }
                            val mergedEntities = activeRemote.map { spot ->
                                val prev = existingById[spot.areaId]
                                val micro = spot.toMicroArea()
                                FavoriteParkingAreaEntity(
                                    areaId = spot.areaId,
                                    name = micro.name,
                                    streetName = micro.streetName,
                                    latitude = micro.latitude,
                                    longitude = micro.longitude,
                                    baselineAvailability = micro.baselineAvailability,
                                    blueLineTariff = micro.blueLineTariff,
                                    hasEvCharging = micro.hasEvCharging,
                                    isZtlBoundary = micro.isZtlBoundary,
                                    savedAtEpochMs = prev?.savedAtEpochMs ?: spot.savedAtEpochMs.takeIf { it > 0L } ?: System.currentTimeMillis(),
                                    usageCount = prev?.usageCount ?: 1,
                                    lastUsedEpochMs = prev?.lastUsedEpochMs ?: spot.updatedAtEpochMs.takeIf { it > 0L } ?: System.currentTimeMillis(),
                                    isPinnedQuickAccess = spot.isPinnedQuickAccess || (prev?.isPinnedQuickAccess == true),
                                    quickCategory = prev?.quickCategory ?: "Cloud",
                                    estimatedTotalSpots = prev?.estimatedTotalSpots ?: 25,
                                    availableSpots = (micro.baselineAvailability / 10).coerceAtLeast(if (micro.baselineAvailability > 0) 1 else 0),
                                    lowSpotsAlertEnabled = prev?.lowSpotsAlertEnabled ?: true,
                                    lowSpotsThreshold = prev?.lowSpotsThreshold ?: 5
                                )
                            }

                            val removedRemotely = lastSeenRemoteIds - remoteIds - pendingFavoriteAdds
                            _favoriteEntities.update { current ->
                                val keptLocal = current.filter { local ->
                                    !remoteIds.contains(local.areaId) && !removedRemotely.contains(local.areaId)
                                }
                                (mergedEntities + keptLocal).distinctBy { it.areaId }
                            }
                            _userProfile.update { prof ->
                                val updatedIds = ((prof.favoriteAreaIds + remoteIds) - removedRemotely)
                                prof.copy(favoriteAreaIds = updatedIds)
                            }

                            database?.let { db ->
                                mergedEntities.forEach { entity ->
                                    try { db.favoriteParkingAreaDao().insertFavorite(entity) } catch (_: Exception) {}
                                }
                                removedRemotely.forEach { removedId ->
                                    try { db.favoriteParkingAreaDao().deleteFavoriteById(removedId) } catch (_: Exception) {}
                                }
                            }
                        } else if (lastSeenRemoteIds.isNotEmpty()) {
                            // User deleted all favorites on another device
                            val removedAll = lastSeenRemoteIds - pendingFavoriteAdds
                            if (removedAll.isNotEmpty()) {
                                _favoriteEntities.update { list -> list.filterNot { removedAll.contains(it.areaId) } }
                                _userProfile.update { prof -> prof.copy(favoriteAreaIds = prof.favoriteAreaIds - removedAll) }
                                database?.let { db ->
                                    removedAll.forEach { removedId ->
                                        try { db.favoriteParkingAreaDao().deleteFavoriteById(removedId) } catch (_: Exception) {}
                                    }
                                }
                            }
                        }
                        lastSeenRemoteIds = remoteIds
                    }
                }
                launch {
                    manager.observeUserProfile(userId).collect { remoteData ->
                        if (remoteData != null) {
                            val remoteThreshold = (remoteData["favoriteAvailabilityAlertThreshold"] as? Number)?.toInt()
                            val remoteAlertsEnabled = remoteData["favoriteAvailabilityAlertsEnabled"] as? Boolean
                            _userProfile.update { prof ->
                                prof.copy(
                                    favoriteAvailabilityAlertThreshold = remoteThreshold?.coerceIn(20, 95) ?: prof.favoriteAvailabilityAlertThreshold,
                                    favoriteAvailabilityAlertsEnabled = remoteAlertsEnabled ?: prof.favoriteAvailabilityAlertsEnabled
                                )
                            }
                        }
                    }
                }
            }
            launch {
                manager.observeMicroAreasLiveAvailability().collect { liveAvailMap ->
                    if (liveAvailMap.isNotEmpty()) {
                        _microAreas.update { areas ->
                            areas.map { area ->
                                val livePct = liveAvailMap[area.id]
                                if (livePct != null) area.copy(baselineAvailability = livePct) else area
                            }
                        }
                    }
                }
            }
            launch {
                manager.observeRecentDepartureSignals().collect { cloudSignals ->
                    if (cloudSignals.isNotEmpty()) {
                        val existingIds = _activeSignals.value.map { it.id }.toSet()
                        val incomingNew = cloudSignals.filter { !existingIds.contains(it.id) }
                        if (incomingNew.isNotEmpty()) {
                            _activeSignals.update { current ->
                                (incomingNew + current).distinctBy { it.id }
                            }
                            updateMicroAreaSignalCounts()
                            incomingNew.forEach { sig ->
                                checkMonitoredSpotReleasedBySignal(sig, context = null)
                            }
                        }
                    }
                }
            }
            launch {
                manager.observeRecentOccupancyReports().collect { cloudOccupancy ->
                    if (cloudOccupancy.isNotEmpty()) {
                        applyRemoteOccupancyReports(cloudOccupancy)
                    }
                }
            }
            launch {
                manager.observeHistoricalTariffs().collect { tariffs ->
                    if (tariffs.isNotEmpty()) {
                        _historicalTariffs.value = tariffs
                    }
                }
            }
        }
    }

    fun updatePartialQuerySuggestions(
        partialQuery: String,
        userLocation: com.google.android.gms.maps.model.LatLng? = null
    ) {
        _partialQuerySuggestions.value = placesAutocompleteService.suggestPartialQueries(
            partialQuery = partialQuery,
            userLocation = userLocation,
            recentQueries = _recentSearchQueries.value
        )
    }

    fun recordRecentSearchQuery(query: String) {
        val cleaned = query.trim()
        if (cleaned.length < 2) return
        _recentSearchQueries.update { current ->
            (listOf(cleaned) + current.filterNot { it.equals(cleaned, ignoreCase = true) }).take(6)
        }
    }

    fun searchPlaces(
        query: String,
        context: android.content.Context? = null,
        userLocation: com.google.android.gms.maps.model.LatLng? = null
    ) {
        updatePartialQuerySuggestions(query, userLocation)
        searchPlacesJob?.cancel()
        if (query.isBlank()) {
            _placePredictions.value = emptyList()
            _isSearchingPlaces.value = false
            return
        }
        _isSearchingPlaces.value = true
        searchPlacesJob = scope.launch {
            val results = placesAutocompleteService.searchPlaces(query, context, userLocation)
            _placePredictions.value = results
            _isSearchingPlaces.value = false
        }
    }

    suspend fun resolveLocation(
        query: String,
        context: android.content.Context? = null,
        userLocation: com.google.android.gms.maps.model.LatLng? = null
    ): PlacePrediction? {
        return placesAutocompleteService.resolveLocation(query, context, userLocation)
    }

    fun clearPlacePredictions(userLocation: com.google.android.gms.maps.model.LatLng? = null) {
        searchPlacesJob?.cancel()
        _placePredictions.value = emptyList()
        _isSearchingPlaces.value = false
        updatePartialQuerySuggestions("", userLocation)
    }

    fun updateUserSettings(settings: UserSettings) {
        _userSettings.value = settings
        _languagePreference.value = settings.languageCode
    }

    fun completeOnboarding() {
        _userSettings.update { it.copy(hasCompletedOnboarding = true) }
    }

    private fun syncUserToLeaderboard(profile: UserProfile, userId: String?) {
        val uid = userId ?: currentUserId ?: return
        val entry = com.example.data.model.LeaderboardEntry(
            userId = uid,
            username = profile.username,
            points = profile.points,
            karmaScore = profile.karmaScore,
            rank = 1,
            badgeTitle = profile.badges.firstOrNull { it.isUnlocked }?.title ?: "Driver Globale",
            signalsShared = profile.signalsSharedCount,
            isCurrentUser = true,
            ecoPoints = profile.ecoPoints,
            lowCongestionChoicesCount = profile.lowCongestionChoicesCount,
            bikeUsageCount = profile.bikeUsageCount,
            publicTransitCount = profile.publicTransitCount
        )
        scope.launch {
            firestoreSyncManager?.saveUserProfile(profile, uid)
            firestoreSyncManager?.syncLeaderboardEntry(entry)
        }
    }

    private fun updateLocalLeaderboardWithUser(profile: UserProfile) {
        val currentUid = currentUserId ?: "user_local_me"
        val userDisplayName = profile.username.ifBlank { "Pilota ParkPulse" }
        val userBadge = profile.badges.firstOrNull { it.isUnlocked }?.title ?: "Eco Driver"
        val meEntry = com.example.data.model.LeaderboardEntry(
            userId = currentUid,
            username = userDisplayName,
            points = profile.points,
            karmaScore = profile.karmaScore,
            rank = 1,
            badgeTitle = userBadge,
            signalsShared = profile.signalsSharedCount,
            isCurrentUser = true,
            ecoPoints = profile.ecoPoints,
            lowCongestionChoicesCount = profile.lowCongestionChoicesCount,
            bikeUsageCount = profile.bikeUsageCount,
            publicTransitCount = profile.publicTransitCount
        )
        val merged = (_leaderboard.value.filterNot { it.isCurrentUser || it.userId == currentUid } + meEntry)
            .sortedByDescending { it.points + it.ecoPoints }
            .mapIndexed { idx, entry -> entry.copy(rank = idx + 1) }
        _leaderboard.value = merged
    }

    fun setLanguagePreference(lang: String) {
        _languagePreference.value = lang
        _userSettings.update { it.copy(language = lang) }
    }

    fun selectCity(city: CityRegion) {
        citySelectionEpoch++
        _selectedCity.value = city
        val zones = ZtlZone.getZtlZonesForCity(city.id).ifEmpty {
            ZtlZone.getZtlZonesNear(city.center, 25.0)
        }
        _ztlZones.value = zones
        ztlPublicDataProvider.refreshLiveStatus(null, city.id)
        val regionalSpots = GlobalCityProvider.generateRegionalParkingData(city)
        _microAreas.value = regionalSpots
        refreshDynamicDistrictIntelligence(
            cityName = city.name,
            center = city.center,
            areas = regionalSpots,
            nearbyZtlZones = zones
        )
        scope.launch {
            try {
                database?.microAreaDao()?.clearAll()
                database?.microAreaDao()?.insertAll(regionalSpots.map { MicroAreaEntity.fromModel(it) })
            } catch (e: Exception) {}
        }
    }

    fun setNearestCityFromLocation(location: LatLng) {
        val nearest = GlobalCityProvider.findNearestCity(location)
        selectCity(nearest)
    }

    fun updateCurrentLocationCity(location: LatLng, cityName: String, countryName: String = "Locale") {
        val dynamicCity = GlobalCityProvider.createCityFromCoordinates(location, cityName, countryName)
        _selectedCity.value = dynamicCity
        val nearZones = ZtlZone.getZtlZonesNear(location, 25.0)
        val byName = ZtlZone.getZtlZonesForCity(cityName.lowercase().trim())
        val combinedZones = (nearZones + byName).distinctBy { it.id }
        _ztlZones.value = combinedZones
        ztlPublicDataProvider.refreshLiveStatus(null, dynamicCity.id)
        refreshDynamicDistrictIntelligence(
            cityName = dynamicCity.name,
            center = location,
            areas = _microAreas.value,
            nearbyZtlZones = combinedZones
        )
    }

    fun calculateTrafficEta(origin: LatLng, targetArea: MicroArea) {
        scope.launch {
            val eta = trafficEtaService.fetchRealtimeTrafficEta(
                origin = origin,
                destination = LatLng(targetArea.latitude, targetArea.longitude),
                destinationId = targetArea.id,
                destinationName = targetArea.name
            )
            _selectedAreaTrafficEta.value = eta
        }
    }

    fun clearTrafficEta() {
        _selectedAreaTrafficEta.value = null
    }

    fun saveCarLocation(location: SavedCarLocation) {
        _savedCarLocation.value = location
    }

    fun clearSavedCarLocation() {
        _savedCarLocation.value = null
    }

    fun updateMeterTimer(additionalMinutes: Int) {
        _savedCarLocation.update { current ->
            current?.let {
                val base = it.meterExpiryEpochMs ?: System.currentTimeMillis()
                val newExpiry = base + (additionalMinutes * 60 * 1000L)
                val duration = ((newExpiry - it.parkedAtEpochMs) / (60 * 1000L)).toInt().coerceAtLeast(additionalMinutes)
                it.copy(
                    meterDurationMinutes = duration,
                    meterExpiryEpochMs = newExpiry
                )
            }
        }
    }

    fun searchParkingAroundLocation(
        center: LatLng,
        radiusMeters: Double = 1500.0,
        localityLabel: String = _selectedCity.value.name
    ): List<MicroArea> {
        val nearbyZones = ZtlZone.getZtlZonesNear(center, 25.0)
        _ztlZones.value = nearbyZones
        val currency = _userSettings.value.currencyFormat.symbol
        val found = (parkingDataProvider as? DynamicParkingDataProvider)?.searchParkingAround(
            center = center,
            radiusMeters = radiusMeters,
            localityLabel = localityLabel,
            currencySymbol = currency,
            nearbyZtlZones = nearbyZones
        ) ?: parkingDataProvider.searchParkingAround(center, radiusMeters)
        _microAreas.value = found
        refreshDynamicDistrictIntelligence(
            cityName = localityLabel,
            center = center,
            areas = found,
            nearbyZtlZones = nearbyZones
        )
        scope.launch {
            try {
                database?.microAreaDao()?.clearAll()
                database?.microAreaDao()?.insertAll(found.map { MicroAreaEntity.fromModel(it) })
            } catch (e: Exception) {}
        }
        return found
    }

    private fun refreshDynamicDistrictIntelligence(
        cityName: String,
        center: LatLng,
        areas: List<MicroArea>,
        nearbyZtlZones: List<ZtlZone>
    ) {
        val cleanCity = cityName.ifBlank { "Zona Locale" }
        val isRomeArea = com.example.util.SmartNavigatorEngine.calculateDistanceMeters(
            center,
            LatLng(41.8992, 12.5028)
        ) <= 20_000.0 && cleanCity.contains("Roma", ignoreCase = true)

        if (isRomeArea) {
            _sectors.value = defaultSectors
            _radarSubBlocks.value = defaultRadarSubBlocks
            _ztlGates.value = defaultZtlGates
            _hazards.value = defaultRomanHazards
            return
        }

        val effectiveAreas = areas.ifEmpty {
            listOf(
                MicroArea(
                    id = "loc_center_${cleanCity.lowercase().replace(" ", "_")}",
                    name = "Centro • $cleanCity",
                    streetName = "Via Principale, $cleanCity",
                    latitude = center.latitude,
                    longitude = center.longitude,
                    distanceMeters = 180,
                    radiusMeters = 60,
                    baselineAvailability = 64,
                    blueLineTariff = "Sosta Locale",
                    whiteLineSpots = 8,
                    ztlZoneName = nearbyZtlZones.firstOrNull()?.name ?: "Fuori ZTL",
                    isZtlBoundary = nearbyZtlZones.isNotEmpty(),
                    cleaningSchedule = "Verifica cartelli stradali locali",
                    normX = 0.50f,
                    normY = 0.50f,
                    hasEvCharging = true,
                    allowsLongStay = true,
                    isEveningFree = true
                )
            )
        }

        // Dynamic Sectors tailored to exact city/town
        val avgAvail = effectiveAreas.map { it.baselineAvailability }.average().toInt().coerceIn(20, 90)
        val hasZtl = nearbyZtlZones.isNotEmpty()
        _sectors.value = listOf(
            DistrictSector(
                key = "sector_center_${cleanCity.lowercase()}",
                title = "$cleanCity • Centro Urbano",
                description = "Domanda elevata vicino ad attività centrali e piazze principali.",
                availabilityPercent = (avgAvail - 12).coerceIn(15, 85),
                availableSpotsEstimate = (effectiveAreas.size * 4).coerceAtLeast(10),
                microAreaCount = (effectiveAreas.size / 2).coerceAtLeast(2),
                ztlRiskLevel = if (hasZtl) "Attivo (ZTL Locale)" else "Nessuna ZTL"
            ),
            DistrictSector(
                key = "sector_hub_${cleanCity.lowercase()}",
                title = "$cleanCity • Polo Mobilità / Stazione",
                description = "Rotazione rapida e interscambio vicino a fermate e collegamenti.",
                availabilityPercent = avgAvail,
                availableSpotsEstimate = (effectiveAreas.size * 6).coerceAtLeast(14),
                microAreaCount = (effectiveAreas.size / 2).coerceAtLeast(2),
                ztlRiskLevel = "Basso"
            ),
            DistrictSector(
                key = "sector_residential_${cleanCity.lowercase()}",
                title = "$cleanCity • Zona Residenziale & Parchi",
                description = "Alta probabilità di strisce bianche gratuite e sosta prolungata.",
                availabilityPercent = (avgAvail + 16).coerceIn(35, 94),
                availableSpotsEstimate = (effectiveAreas.size * 8).coerceAtLeast(22),
                microAreaCount = (effectiveAreas.size / 2).coerceAtLeast(2),
                ztlRiskLevel = "Nullo (Libero Accesso)"
            ),
            DistrictSector(
                key = "sector_interchange_${cleanCity.lowercase()}",
                title = "$cleanCity • Scambiatore & Corona EV",
                description = "Aree ampie fuori dal traffico di punta con ricarica elettrica.",
                availabilityPercent = (avgAvail + 22).coerceIn(45, 96),
                availableSpotsEstimate = (effectiveAreas.size * 10).coerceAtLeast(28),
                microAreaCount = (effectiveAreas.size / 2).coerceAtLeast(2),
                ztlRiskLevel = "Libero Accesso"
            )
        )

        // Dynamic Radar Sub-Blocks from real localized MicroAreas
        _radarSubBlocks.value = effectiveAreas.take(8).mapIndexed { index, area ->
            val congestion = (100 - area.baselineAvailability).coerceIn(12, 95)
            val normPositions = listOf(
                0.35f to 0.25f, 0.65f to 0.28f, 0.50f to 0.45f, 0.26f to 0.56f,
                0.72f to 0.58f, 0.40f to 0.75f, 0.68f to 0.78f, 0.22f to 0.34f
            )
            val (nx, ny) = normPositions[index % normPositions.size]
            RadarSubBlockDensity(
                id = "block_${area.id}",
                name = area.name,
                shortName = area.streetName.take(22),
                description = "Monitoraggio live per ${area.streetName} ($cleanCity). Tariffa: ${area.blueLineTariff}.",
                congestionPercent = congestion,
                estimatedSearchTimeMinutes = ((congestion / 6).coerceIn(2, 22)),
                availableSpotsEstimate = ((area.baselineAvailability / 4) + area.whiteLineSpots).coerceAtLeast(2),
                normX = if (area.normX in 0.1f..0.9f) area.normX else nx,
                normY = if (area.normY in 0.1f..0.9f) area.normY else ny,
                latitude = area.latitude,
                longitude = area.longitude,
                heatRadiusDp = if (congestion > 70) 68f else 56f,
                ztlStatusNote = if (area.isInsideZtl) area.ztlZoneName else "Fuori ZTL ($cleanCity)",
                recommendation = when {
                    area.whiteLineSpots > 0 -> "Consigliata: ${area.whiteLineSpots} stalli bianchi gratuiti disponibili."
                    area.hasEvCharging -> "Presenza colonnine EV e buona rotazione oraria."
                    congestion >= 75 -> "Zona affollata: valuta i settori perimetrali di $cleanCity."
                    else -> "Buona probabilità di sosta entro ${((congestion / 10).coerceAtLeast(2))} minuti."
                }
            )
        }

        // Dynamic ZTL Gates strictly from nearby zones (empty outside ZTL cities!)
        _ztlGates.value = nearbyZtlZones.flatMap { it.gates }

        // Dynamic Hazards tailored to actual local zone data
        val localHazards = mutableListOf<HazardAlert>()
        nearbyZtlZones.firstOrNull()?.let { ztl ->
            localHazards.add(
                HazardAlert(
                    type = HazardType.ZTL,
                    title = "Zona ${ztl.name} rilevata nelle vicinanze",
                    description = "${ztl.description} • Orario: ${ztl.dayActiveSchedule}",
                    location = cleanCity,
                    isCritical = ztl.isCurrentlyActive()
                )
            )
        }
        localHazards.add(
            HazardAlert(
                type = HazardType.TARIFFA_BLU,
                title = "Panoramica Tariffe • $cleanCity",
                description = "Individuate ${effectiveAreas.size} micro-aree di sosta attorno a $cleanCity (${effectiveAreas.count { it.whiteLineSpots > 0 }} con stalli gratuiti).",
                location = cleanCity,
                isCritical = false
            )
        )
        localHazards.add(
            HazardAlert(
                type = HazardType.LAVAGGIO_STRADE,
                title = "Verifica segnaletica locale",
                description = "Controlla sempre i cartelli verticali per pulizia strade o fasce carico/scarico a $cleanCity.",
                location = cleanCity,
                isCritical = false
            )
        )
        _hazards.value = localHazards

        // Clear stale Rome-specific road closures when browsing non-Rome cities
        if (_roadClosureFeed.value.events.any {
                it.title.contains("Giubileo", ignoreCase = true) || it.streetAffected.contains("Giolitti", ignoreCase = true)
            }
        ) {
            _roadClosureFeed.value = TerminiEsquilinoRoadClosureFeed(
                events = emptyList(),
                queryUsed = "viabilità e cantieri locali $cleanCity",
                lastUpdated = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date()),
                summary = "Monitoraggio viabilità attiva per $cleanCity. Premi Aggiorna per verificare eventuali cantieri o deviazioni live."
            )
        }
    }

    fun calculateMultiModalTrip(parking: MicroArea, origin: LatLng, destination: LatLng): MultiModalParkingOption {
        return parkingDataProvider.calculateMultiModalTrip(parking, origin, destination)
    }

    fun getSpeedCamerasAround(center: LatLng, radiusMeters: Double = 5000.0): List<SpeedCamera> {
        return speedCameraProvider.getSpeedCamerasAround(center, radiusMeters)
    }

    suspend fun refreshLiveSpeedCamerasAround(center: LatLng, radiusMeters: Double = 6000.0): List<SpeedCamera> {
        return speedCameraProvider.fetchLiveSpeedCamerasAround(center, radiusMeters)
    }

    fun addCommunitySpeedCamera(camera: SpeedCamera) {
        speedCameraProvider.addCommunitySpeedCamera(camera)
    }

    fun dismissCommunitySpeedCamera(cameraId: String) {
        speedCameraProvider.dismissCommunitySpeedCamera(cameraId)
    }

    fun confirmSpeedCamera(cameraId: String) {
        speedCameraProvider.confirmSpeedCamera(cameraId)
    }

    fun checkSpeedCameraWarning(
        currentLocation: LatLng,
        currentSpeedKmh: Int,
        bearingDegrees: Float? = null
    ): SpeedCameraWarning? {
        return speedCameraProvider.getSpeedCameraWarning(currentLocation, currentSpeedKmh, bearingDegrees)
    }


    fun updateUserFromAuth(user: FirebaseUser) {
        this.currentUserId = user.uid
        _userProfile.update { current ->
            current.copy(
                email = user.email ?: current.email,
                username = user.displayName ?: current.username
            )
        }
        scope.launch {
            firestoreSyncManager?.saveUserProfile(_userProfile.value, user.uid)
            syncUserToLeaderboard(_userProfile.value, user.uid)
        }
    }

    fun attachDatabase(db: ParkingDatabase) {
        this.database = db
        val attachEpoch = citySelectionEpoch
        attachDbJob?.cancel()
        attachDbJob = scope.launch {
            try {
                val cachedCount = db.microAreaDao().count()
                if (cachedCount > 0 && citySelectionEpoch == attachEpoch && _microAreas.value.isEmpty()) {
                    // Read user-searched cached data from Room only if selectCity has not already populated areas
                    val cachedEntities = db.microAreaDao().getAllCachedAreasSnapshot()
                    if (cachedEntities.isNotEmpty() && citySelectionEpoch == attachEpoch) {
                        _microAreas.value = cachedEntities.map { it.toModel() }
                    }
                    val cachedSignals = db.departureSignalDao().getActiveCachedSignalsSnapshot(System.currentTimeMillis())
                    if (cachedSignals.isNotEmpty()) {
                        _activeSignals.value = cachedSignals.map { it.toModel() }
                    }
                }


                // Caching layer for User Activities in Room
                val activityCount = db.userActivityDao().getActivityCount()
                if (activityCount == 0) {
                    val currentActs = _userActivities.value
                    if (currentActs.isNotEmpty()) {
                        db.userActivityDao().insertAll(currentActs.map { UserActivityEntity.fromModel(it) })
                    }
                } else {
                    val cachedActs = db.userActivityDao().getAllActivities()
                    if (cachedActs.isNotEmpty()) {
                        _userActivities.value = cachedActs.map { it.toModel() }
                    }
                }

                // One-time initial favorite seed before observing Room stream (never re-seed inside collect)
                if (!hasPerformedInitialFavoriteSeed) {
                    hasPerformedInitialFavoriteSeed = true
                    val existingFavs = db.favoriteParkingAreaDao().getFavoritesForQuickAccessSnapshot()
                    if (existingFavs.isEmpty() && _userProfile.value.favoriteAreaIds.isNotEmpty()) {
                        val seeded = mutableListOf<FavoriteParkingAreaEntity>()
                        _userProfile.value.favoriteAreaIds.forEach { fid ->
                            val a = _microAreas.value.find { it.id == fid } ?: initialMicroAreas.find { it.id == fid }
                            if (a != null) {
                                val entity = FavoriteParkingAreaEntity.fromMicroArea(
                                    area = a,
                                    availableSpotsCount = FavoriteParkingWidgetUpdater.estimateDirectFreeSpots(a, _activeSignals.value),
                                    isPinnedQuickAccess = true
                                )
                                db.favoriteParkingAreaDao().insertFavorite(entity)
                                seeded.add(entity)
                            }
                        }
                        if (seeded.isNotEmpty()) {
                            _favoriteEntities.value = seeded
                        }
                    }
                }

                // Favorite areas in Room (ordered for Quick Access: pinned DESC, usageCount DESC, lastUsed DESC)
                launch {
                    db.favoriteParkingAreaDao().getFavoritesForQuickAccess().collect { rawFavEntities ->
                        rawFavEntities.forEach { entity ->
                            if (pendingFavoriteAdds.contains(entity.areaId)) {
                                pendingFavoriteAdds.remove(entity.areaId)
                            }
                        }
                        val dbIds = rawFavEntities.map { it.areaId }.toSet()
                        pendingFavoriteRemoves.removeAll { !dbIds.contains(it) }

                        val filteredDbEntities = rawFavEntities.filterNot { pendingFavoriteRemoves.contains(it.areaId) }
                        val preservedPendingEntities = _favoriteEntities.value.filter {
                            pendingFavoriteAdds.contains(it.areaId) && filteredDbEntities.none { e -> e.areaId == it.areaId }
                        }
                        val favEntities = filteredDbEntities + preservedPendingEntities

                        if (favEntities.isNotEmpty()) {
                            _favoriteEntities.value = favEntities
                            val mergedIds = favEntities.map { e -> e.areaId }.toSet() + pendingFavoriteAdds
                            _userProfile.update { it.copy(favoriteAreaIds = mergedIds) }
                            val currentIds = _microAreas.value.map { it.id }.toSet()
                            val missingCustomAreas = favEntities.filter { !currentIds.contains(it.areaId) }.map { it.toMicroArea() }
                            if (missingCustomAreas.isNotEmpty()) {
                                _microAreas.update { existing -> existing + missingCustomAreas }
                            }
                        } else {
                            _favoriteEntities.value = emptyList()
                            _userProfile.update { it.copy(favoriteAreaIds = pendingFavoriteAdds.toSet()) }
                        }
                    }
                }

                _lastCacheSyncEpochMs.value = System.currentTimeMillis()
                updateMicroAreaSignalCounts()
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (e: Exception) {
                // Room fallback
            }
        }
    }

    fun toggleOfflineMode() {
        _isOfflineMode.update { !it }
    }

    fun recordUserActivity(
        type: UserActivityType,
        title: String,
        microAreaId: String,
        microAreaName: String,
        streetAddress: String,
        latitude: Double,
        longitude: Double,
        rewardPoints: Int,
        statusNotes: String,
        impactMetric: String
    ) {
        val record = UserActivityRecord(
            id = UUID.randomUUID().toString(),
            type = type,
            title = title,
            microAreaId = microAreaId,
            microAreaName = microAreaName,
            streetAddress = streetAddress,
            latitude = latitude,
            longitude = longitude,
            timestampEpochMs = System.currentTimeMillis(),
            rewardPoints = rewardPoints,
            statusNotes = statusNotes,
            impactMetric = impactMetric
        )
        _userActivities.update { listOf(record) + it }
        database?.let { db ->
            scope.launch {
                try {
                    db.userActivityDao().insertActivity(UserActivityEntity.fromModel(record))
                    _lastCacheSyncEpochMs.value = System.currentTimeMillis()
                } catch (e: Exception) {}
            }
        }
    }

    init {
        val now = System.currentTimeMillis()
        val initialSignal = DepartureSignal(
            id = "seed-signal-1",
            microAreaId = "pza_vittorio_nord",
            microAreaName = "Piazza Vittorio (Portici Nord)",
            streetName = "Piazza Vittorio Emanuele II",
            latitude = 41.8962,
            longitude = 12.5048,
            createdEpochMs = now - 60_000L,
            expiryEpochMs = now + 240_000L,
            userReliabilityPercent = 95,
            feedbackFoundCount = 2,
            feedbackNotFoundCount = 0,
            isUserSubmitted = false
        )
        // Signals remain empty on initial startup so map view starts clean and uncluttered
        _activeSignals.value = emptyList()

        // Seed an upcoming departure in Via Giolitti (someone parked who leaves in 15 minutes)
        val seedStay = ParkedStay(
            id = "seed-stay-1",
            microAreaId = "via_giolitti_stazione",
            microAreaName = "Stazione Termini (Ala Binari Giolitti)",
            streetName = "Via Giovanni Giolitti",
            latitude = 41.8992,
            longitude = 12.5035,
            parkedAtEpochMs = now - (15 * 60 * 1000L),
            duration = StayDuration.MIN_30,
            expectedDepartureEpochMs = now + (15 * 60 * 1000L),
            isUserVehicle = false
        )
        _activeParkedStays.value = listOf(seedStay)

        // Fresh user profile starts with empty activities history
        _userActivities.value = emptyList()

        updateMicroAreaSignalCounts()
        startSignalDecayTicker()
    }

    private fun startSignalDecayTicker() {
        scope.launch {
            while (isActive) {
                delay(1000L)
                val now = System.currentTimeMillis()
                val currentSignals = _activeSignals.value

                // Expired signal penalty check
                val newlyExpired = currentSignals.filter {
                    it.isUserSubmitted && it.expiryEpochMs <= now && !it.hasExpiredPenaltyApplied
                }
                if (newlyExpired.isNotEmpty()) {
                    _userProfile.update { profile ->
                        val deduction = newlyExpired.size * 5
                        val newPoints = (profile.points - deduction).coerceAtLeast(0)
                        profile.copy(points = newPoints)
                    }
                }

                val updatedSignals = currentSignals.filter { it.expiryEpochMs > now }
                if (updatedSignals.size != currentSignals.size) {
                    _activeSignals.value = updatedSignals
                    updateMicroAreaSignalCounts()
                }

                // Check expired parked stays
                val currentStays = _activeParkedStays.value
                val updatedStays = currentStays.filter { it.expectedDepartureEpochMs > now }
                if (updatedStays.size != currentStays.size) {
                    _activeParkedStays.value = updatedStays
                    updateMicroAreaSignalCounts()
                }
            }
        }
    }

    private fun updateMicroAreaSignalCounts() {
        val signals = _activeSignals.value
        val stays = _activeParkedStays.value
        _microAreas.update { list ->
            list.map { area ->
                val signalCount = signals.count { it.microAreaId == area.id }
                val upcomingCount = stays.count { it.microAreaId == area.id }
                area.copy(
                    activeSignalsCount = signalCount,
                    upcomingDeparturesCount = upcomingCount
                )
            }
        }
    }

    fun submitDepartureSignal(microAreaId: String, durationMinutes: Int = 5): DepartureSignal {
        val area = _microAreas.value.find { it.id == microAreaId }
            ?: initialMicroAreas.find { it.id == microAreaId }
            ?: _microAreas.value.firstOrNull()
            ?: initialMicroAreas.first()
        val now = System.currentTimeMillis()
        val durationMs = durationMinutes.coerceIn(1, 60) * 60 * 1000L
        val newSignal = DepartureSignal(
            id = UUID.randomUUID().toString(),
            microAreaId = area.id,
            microAreaName = area.name,
            streetName = area.streetName,
            latitude = area.latitude,
            longitude = area.longitude,
            createdEpochMs = now,
            expiryEpochMs = now + durationMs,
            userReliabilityPercent = _userProfile.value.karmaScore,
            feedbackFoundCount = 0,
            feedbackNotFoundCount = 0,
            isUserSubmitted = true
        )

        _activeSignals.update { listOf(newSignal) + it }

        _userProfile.update { current ->
            val updatedShared = current.signalsSharedCount + 1
            val updatedPoints = current.points + 50
            val updatedKarma = (current.karmaScore + 2).coerceAtMost(100)
            val updatedProfile = current.copy(
                signalsSharedCount = updatedShared,
                points = updatedPoints,
                karmaScore = updatedKarma,
                levelRank = computeLevelRank(updatedPoints)
            )
            evaluateBadges(updatedProfile)
        }

        updateMicroAreaSignalCounts()

        recordUserActivity(
            type = UserActivityType.REPORTED_DEPARTURE,
            title = "Segnalato posto libero",
            microAreaId = area.id,
            microAreaName = area.name,
            streetAddress = area.streetName,
            latitude = area.latitude,
            longitude = area.longitude,
            rewardPoints = 50,
            statusNotes = "Segnalazione attiva (~$durationMinutes min) • Notificati guidatori vicini",
            impactMetric = "Risparmiati 15 min di traffico • Riduzione CO₂"
        )

        // Add to User's "My Reports" feed
        val submittedReport = UserSubmittedReport(
            reportId = newSignal.id,
            userId = currentUserId ?: "user_me",
            category = ReportCategory.PARKING_DEPARTURE,
            title = "Posto in liberazione (~${durationMinutes}m)",
            streetAddress = "${area.name} (${area.streetName})",
            cityName = _selectedCity.value.name,
            microAreaId = area.id,
            latitude = area.latitude,
            longitude = area.longitude,
            timestampEpochMs = now,
            status = ReportStatus.ACTIVE,
            confirmationsCount = 1,
            karmaAwarded = 50,
            estimatedMinutesValid = durationMinutes,
            statusNote = "Segnalazione attiva sulla mappa • Notificati guidatori vicini",
            isSyncedToCloud = true
        )
        _userSubmittedReports.update { listOf(submittedReport) + it }

        database?.let { db ->
            scope.launch {
                try {
                    db.departureSignalDao().insertSignal(DepartureSignalEntity.fromModel(newSignal))
                    db.userParkingReportDao().insertReport(
                        UserParkingReportEntity(
                            id = newSignal.id,
                            microAreaId = area.id,
                            microAreaName = area.name,
                            streetName = area.streetName,
                            latitude = area.latitude,
                            longitude = area.longitude,
                            status = "LIBERO_TRA_${durationMinutes}_MIN",
                            parkingType = if (area.whiteLineSpots > 0) "STRISCE_BIANCHE" else "STRISCE_BLU",
                            countdownMinutes = durationMinutes,
                            userReliabilityPercent = newSignal.userReliabilityPercent,
                            timestampEpochMs = now,
                            expiryEpochMs = newSignal.expiryEpochMs,
                            notes = "Posto in fase di liberazione segnalato dall'utente",
                            karmaEarned = 50
                        )
                    )
                    _lastCacheSyncEpochMs.value = System.currentTimeMillis()
                } catch (e: Exception) {}
            }
        }

        return newSignal
    }

    /**
     * Submits a ZTL hazard or road closure report and adds it to the user's report history.
     */
    fun submitZtlHazardReport(
        zoneId: String,
        title: String,
        description: String,
        streetName: String,
        lat: Double,
        lon: Double,
        category: ReportCategory = ReportCategory.ZTL_HAZARD
    ): UserSubmittedReport {
        val now = System.currentTimeMillis()
        val reportId = "rep_ztl_${System.currentTimeMillis()}"
        val report = UserSubmittedReport(
            reportId = reportId,
            userId = currentUserId ?: "user_me",
            category = category,
            title = title,
            streetAddress = streetName,
            cityName = _selectedCity.value.name,
            microAreaId = zoneId,
            latitude = lat,
            longitude = lon,
            timestampEpochMs = now,
            status = ReportStatus.VERIFIED,
            confirmationsCount = 2,
            karmaAwarded = 60,
            estimatedMinutesValid = 180,
            statusNote = description.ifBlank { "Varco ZTL o pericolo segnalato alla community con verifica automatica." },
            isSyncedToCloud = true
        )
        _userSubmittedReports.update { listOf(report) + it }

        _userProfile.update { current ->
            val updatedPoints = current.points + 60
            val updatedKarma = (current.karmaScore + 3).coerceAtMost(100)
            current.copy(
                points = updatedPoints,
                karmaScore = updatedKarma,
                levelRank = computeLevelRank(updatedPoints)
            )
        }

        recordUserActivity(
            type = UserActivityType.REPORTED_DEPARTURE,
            title = "Segnalato pericolo: $title",
            microAreaId = zoneId,
            microAreaName = title,
            streetAddress = streetName,
            latitude = lat,
            longitude = lon,
            rewardPoints = 60,
            statusNotes = "Segnalazione ZTL attiva sulla mappa",
            impactMetric = "Evitate sanzioni a 12 automobilisti"
        )

        return report
    }

    /**
     * Rewards the driver with reputation points and karma for reporting a parking hazard.
     */
    fun recordParkingHazardReward(points: Int = 40) {
        _userProfile.update { current ->
            val updatedPoints = current.points + points
            val updatedKarma = (current.karmaScore + 2).coerceAtMost(100)
            current.copy(
                points = updatedPoints,
                karmaScore = updatedKarma,
                levelRank = computeLevelRank(updatedPoints)
            )
        }
    }

    /**
     * Cancels an active report and marks it as resolved.
     */
    fun cancelUserReport(reportId: String): Boolean {
        var found = false
        _userSubmittedReports.update { reports ->
            reports.map {
                if (it.reportId == reportId) {
                    found = true
                    it.copy(status = ReportStatus.RESOLVED, statusNote = "Segnalazione conclusa dall'utente")
                } else it
            }
        }
        return found
    }

    /**
     * Deletes a report from user's history.
     */
    fun deleteUserReport(reportId: String): Boolean {
        val before = _userSubmittedReports.value.size
        _userSubmittedReports.update { reports ->
            reports.filterNot { it.reportId == reportId }
        }
        return _userSubmittedReports.value.size < before
    }

    /**
     * Refreshes user reports status based on expiry and confirmation state.
     */
    fun refreshUserReports(): List<UserSubmittedReport> {
        val now = System.currentTimeMillis()
        _userSubmittedReports.update { reports ->
            reports.map { rep ->
                if (rep.status == ReportStatus.ACTIVE && (now - rep.timestampEpochMs) > (rep.estimatedMinutesValid * 60_000L)) {
                    rep.copy(status = ReportStatus.RESOLVED, statusNote = "Tempo validità scaduto - posto occupato")
                } else rep
            }
        }
        return _userSubmittedReports.value
    }

    /**
     * Fetches fresh road closures and events using Google Search Grounding with Gemini.
     */
    suspend fun refreshRoadClosuresAndEvents(customApiKey: String? = null): TerminiEsquilinoRoadClosureFeed {
        val feed = GeminiCopilotService().fetchTerminiRoadClosuresAndEvents(customApiKey)
        _roadClosureFeed.value = feed
        return feed
    }

    /**
     * User specifies how long they will occupy the spot before freeing it (scheduled departure).
     */
    fun registerUpcomingDeparture(microAreaId: String, durationMinutes: Int): ParkedStay {
        val area = _microAreas.value.find { it.id == microAreaId }
            ?: initialMicroAreas.find { it.id == microAreaId }
            ?: _microAreas.value.firstOrNull()
            ?: initialMicroAreas.first()
        val now = System.currentTimeMillis()
        val matchedDuration = when {
            durationMinutes <= 5 -> StayDuration.MIN_5
            durationMinutes <= 10 -> StayDuration.MIN_10
            durationMinutes <= 15 -> StayDuration.MIN_15
            durationMinutes <= 30 -> StayDuration.MIN_30
            durationMinutes <= 60 -> StayDuration.HOUR_1
            durationMinutes <= 120 -> StayDuration.HOUR_2
            durationMinutes <= 180 -> StayDuration.HOUR_3
            else -> StayDuration.HOUR_4_PLUS
        }

        val stay = ParkedStay(
            id = UUID.randomUUID().toString(),
            microAreaId = area.id,
            microAreaName = area.name,
            streetName = area.streetName,
            latitude = area.latitude,
            longitude = area.longitude,
            parkedAtEpochMs = now,
            duration = matchedDuration,
            expectedDepartureEpochMs = now + (durationMinutes * 60 * 1000L),
            isUserVehicle = true
        )

        _activeParkedStays.update { listOf(stay) + it }

        _userProfile.update { current ->
            val updatedPoints = current.points + 50
            val updatedProfile = current.copy(
                parkingsRegisteredCount = current.parkingsRegisteredCount + 1,
                points = updatedPoints,
                activeStay = stay,
                levelRank = computeLevelRank(updatedPoints)
            )
            evaluateBadges(updatedProfile)
        }

        updateMicroAreaSignalCounts()

        recordUserActivity(
            type = UserActivityType.REPORTED_DEPARTURE,
            title = "Programmata partenza ($durationMinutes min)",
            microAreaId = area.id,
            microAreaName = area.name,
            streetAddress = area.streetName,
            latitude = area.latitude,
            longitude = area.longitude,
            rewardPoints = 50,
            statusNotes = "Notifica programmata alla community • Stallo in occupazione temporanea",
            impactMetric = "Pianificazione preventiva della rotazione stalli"
        )

        return stay
    }

    // NEW: Register stay duration when user parks their vehicle!
    fun registerParkedStay(microAreaId: String, duration: StayDuration): ParkedStay {
        val area = _microAreas.value.find { it.id == microAreaId }
            ?: initialMicroAreas.find { it.id == microAreaId }
            ?: _microAreas.value.firstOrNull()
            ?: initialMicroAreas.first()
        val now = System.currentTimeMillis()
        val stayDurationMs = duration.minutes * 60 * 1000L
        val stay = ParkedStay(
            id = UUID.randomUUID().toString(),
            microAreaId = area.id,
            microAreaName = area.name,
            streetName = area.streetName,
            latitude = area.latitude,
            longitude = area.longitude,
            parkedAtEpochMs = now,
            duration = duration,
            expectedDepartureEpochMs = now + stayDurationMs,
            isUserVehicle = true
        )

        _activeParkedStays.update { listOf(stay) + it }

        val ecoEligibleStay = area.baselineAvailability >= 60
        // Reward user with +25 points for helping community forecast parking availability (plus Eco bonus if low congestion)
        _userProfile.update { current ->
            val updatedPoints = current.points + 25
            val updatedEcoPoints = if (ecoEligibleStay) current.ecoPoints + EcoMobilityChoice.LOW_CONGESTION_PARKING.ecoPointsReward else current.ecoPoints
            val updatedLowCongestion = if (ecoEligibleStay) current.lowCongestionChoicesCount + 1 else current.lowCongestionChoicesCount
            val updatedProfile = current.copy(
                parkingsRegisteredCount = current.parkingsRegisteredCount + 1,
                points = updatedPoints,
                ecoPoints = updatedEcoPoints,
                lowCongestionChoicesCount = updatedLowCongestion,
                activeStay = stay,
                levelRank = computeLevelRank(updatedPoints)
            )
            evaluateBadges(updatedProfile)
        }
        if (ecoEligibleStay) {
            updateLocalLeaderboardWithUser(_userProfile.value)
            syncUserToLeaderboard(_userProfile.value, currentUserId)
        }

        updateMicroAreaSignalCounts()

        recordUserActivity(
            type = UserActivityType.REGISTERED_STAY,
            title = "Registrata sosta (${duration.label})",
            microAreaId = area.id,
            microAreaName = area.name,
            streetAddress = area.streetName,
            latitude = area.latitude,
            longitude = area.longitude,
            rewardPoints = 25,
            statusNotes = "Stallo registrato in ${area.name} • Partenza prevista calcolata",
            impactMetric = "Contributo alla trasparenza disponibilità locale"
        )

        return stay
    }

    // User is leaving early from their parked spot -> turn it into a 5-min departure signal
    fun convertStayToDepartureSignal(stay: ParkedStay): DepartureSignal {
        _activeParkedStays.update { list -> list.filterNot { it.id == stay.id } }
        _userProfile.update { it.copy(activeStay = null) }
        return submitDepartureSignal(stay.microAreaId)
    }

    fun clearActiveStay() {
        val stay = _userProfile.value.activeStay
        if (stay != null) {
            _activeParkedStays.update { list -> list.filterNot { it.id == stay.id } }
            _userProfile.update { it.copy(activeStay = null) }
            updateMicroAreaSignalCounts()
        }
    }

    fun submitFeedback(signalId: String, feedbackType: FeedbackType) {
        val targetSignal = _activeSignals.value.find { it.id == signalId }
        var isTargetUserSubmitted = false
        _activeSignals.update { list ->
            list.mapNotNull { signal ->
                if (signal.id == signalId) {
                    isTargetUserSubmitted = signal.isUserSubmitted
                    when (feedbackType) {
                        FeedbackType.FOUND -> signal.copy(
                            feedbackFoundCount = signal.feedbackFoundCount + 1,
                            userReliabilityPercent = (signal.userReliabilityPercent + 1).coerceAtMost(100)
                        )
                        FeedbackType.NOT_FOUND -> signal.copy(
                            feedbackNotFoundCount = signal.feedbackNotFoundCount + 1,
                            userReliabilityPercent = (signal.userReliabilityPercent - 4).coerceAtLeast(40)
                        )
                        FeedbackType.WRONG_DATA -> {
                            val abuses = signal.reportedAbuseCount + 1
                            if (abuses >= 2) null
                            else signal.copy(
                                reportedAbuseCount = abuses,
                                userReliabilityPercent = (signal.userReliabilityPercent - 15).coerceAtLeast(20)
                            )
                        }
                    }
                } else signal
            }
        }

        _userProfile.update { current ->
            val deltaPoints = when (feedbackType) {
                FeedbackType.FOUND -> 30
                FeedbackType.NOT_FOUND -> if (isTargetUserSubmitted) -20 else 5
                FeedbackType.WRONG_DATA -> if (isTargetUserSubmitted) -40 else 5
            }
            val deltaKarma = when (feedbackType) {
                FeedbackType.FOUND -> 2
                FeedbackType.NOT_FOUND -> if (isTargetUserSubmitted) -4 else 1
                FeedbackType.WRONG_DATA -> if (isTargetUserSubmitted) -10 else 1
            }

            val newPoints = (current.points + deltaPoints).coerceAtLeast(0)
            val newKarma = (current.karmaScore + deltaKarma).coerceIn(20, 100)
            val updatedProfile = current.copy(
                signalsVerifiedCount = current.signalsVerifiedCount + 1,
                helpfulActionsCount = current.helpfulActionsCount + if (feedbackType == FeedbackType.FOUND) 1 else 0,
                points = newPoints,
                karmaScore = newKarma,
                levelRank = computeLevelRank(newPoints)
            )
            evaluateBadges(updatedProfile)
        }
        updateLocalLeaderboardWithUser(_userProfile.value)
        updateMicroAreaSignalCounts()

        val feedTitle = when (feedbackType) {
            FeedbackType.FOUND -> "Posto confermato trovato"
            FeedbackType.NOT_FOUND -> "Segnalato posto già occupato"
            FeedbackType.WRONG_DATA -> "Segnalata discrepanza dati"
        }
        val feedPoints = when (feedbackType) {
            FeedbackType.FOUND -> 30
            FeedbackType.NOT_FOUND -> 5
            FeedbackType.WRONG_DATA -> 5
        }
        recordUserActivity(
            type = if (feedbackType == FeedbackType.FOUND) UserActivityType.FOUND_SPOT else UserActivityType.VERIFIED_SPOT,
            title = feedTitle,
            microAreaId = targetSignal?.microAreaId ?: "local_area",
            microAreaName = targetSignal?.microAreaName ?: _selectedCity.value.name,
            streetAddress = targetSignal?.streetName ?: "Posizione Corrente",
            latitude = targetSignal?.latitude ?: _selectedCity.value.center.latitude,
            longitude = targetSignal?.longitude ?: _selectedCity.value.center.longitude,
            rewardPoints = feedPoints,
            statusNotes = "Feedback community verificato • Karma aggiornato",
            impactMetric = "Qualità dati e affidabilità migliorata"
        )
    }

    /**
     * Quick 'Report Full' action: reports a parking lot as saturated (FULL), updates the
     * main occupancy map, persists to Room & Cloud Firestore, and rewards community points.
     */
    fun reportLotFull(
        microAreaId: String,
        context: Context? = null
    ): OccupancyStatusUpdateResult = updateParkingOccupancyStatus(
        microAreaId = microAreaId,
        status = ParkingOccupancyStatus.FULL,
        context = context
    )

    /**
     * Merges remote crowd-sourced occupancy updates from Cloud Firestore into the main map
     * state when newer than local snapshots.
     */
    fun applyRemoteOccupancyReports(reports: List<CrowdSourcedVacancyReport>) {
        if (reports.isEmpty()) return
        val updatedAreasToPersist = mutableListOf<MicroArea>()

        _crowdSourcedVacancyReports.update { existing ->
            val next = existing.toMutableMap()
            reports.forEach { incoming ->
                val prev = next[incoming.areaId]
                if (prev == null || incoming.timestampEpochMs >= prev.timestampEpochMs) {
                    next[incoming.areaId] = incoming
                }
            }
            next
        }

        val currentConsensus = _crowdSourcedVacancyReports.value
        _microAreas.update { list ->
            val target = list.ifEmpty { initialMicroAreas }
            target.map { area ->
                val report = currentConsensus[area.id]
                if (report != null && area.baselineAvailability != report.reportedAvailabilityPercent) {
                    val updated = area.copy(baselineAvailability = report.reportedAvailabilityPercent)
                    updatedAreasToPersist.add(updated)
                    updated
                } else {
                    area
                }
            }
        }

        if (updatedAreasToPersist.isNotEmpty()) {
            scope.launch(Dispatchers.IO) {
                try {
                    database?.microAreaDao()?.insertAll(
                        updatedAreasToPersist.map { MicroAreaEntity.fromModel(it) }
                    )
                } catch (_: Exception) {}
            }
        }
    }

    /**
     * Updates the real-time occupancy status (Libero / Medio / Pieno) of a parking micro-area,
     * persists crowd-sourced vacancy updates to Room & Cloud Firestore for the main occupancy map,
     * rewards the user with virtual points + accuracy bonus + Community Contributor badge progress,
     * and records the contribution.
     */
    fun updateParkingOccupancyStatus(
        microAreaId: String,
        status: ParkingOccupancyStatus,
        context: Context? = null
    ): OccupancyStatusUpdateResult {
        val candidateAreas = _microAreas.value.ifEmpty { initialMicroAreas }
        val area = candidateAreas.find { it.id == microAreaId }
            ?: initialMicroAreas.find { it.id == microAreaId }
            ?: candidateAreas.first()

        val currentProfile = _userProfile.value
        val accuracyBonus = if (currentProfile.karmaScore >= 85) 15 else 5
        val pointsAwarded = status.baseVirtualPoints + accuracyBonus
        val ecoBonus = status.ecoBonusPoints

        var updatedAreaModel: MicroArea? = null
        _microAreas.update { list ->
            val targetList = list.ifEmpty { initialMicroAreas }
            targetList.map { item ->
                if (item.id == area.id) {
                    item.copy(baselineAvailability = status.availabilityPercent).also {
                        updatedAreaModel = it
                    }
                } else {
                    item
                }
            }
        }

        val now = System.currentTimeMillis()
        _crowdSourcedVacancyReports.update { current ->
            val prev = current[area.id]
            val nextReportCount = (prev?.reportCount ?: 0) + 1
            val nextFullCount = (prev?.fullReportCount ?: 0) + if (status == ParkingOccupancyStatus.FULL) 1 else 0
            current + (area.id to CrowdSourcedVacancyReport(
                areaId = area.id,
                areaName = area.name,
                status = status,
                reportedAvailabilityPercent = status.availabilityPercent,
                reportCount = nextReportCount,
                fullReportCount = nextFullCount,
                reporterName = currentProfile.username,
                timestampEpochMs = now,
                isCloudSynced = firestoreSyncManager != null && !currentUserId.isNullOrBlank()
            ))
        }

        updatedAreaModel?.let { persisted ->
            scope.launch(Dispatchers.IO) {
                try {
                    database?.microAreaDao()?.insertAll(listOf(MicroAreaEntity.fromModel(persisted)))
                } catch (_: Exception) {}
            }
        }

        _userProfile.update { current ->
            val updatedPoints = current.points + pointsAwarded
            val updatedEcoPoints = current.ecoPoints + ecoBonus
            val updatedKarma = (current.karmaScore + 2).coerceIn(20, 100)
            val updatedProfile = current.copy(
                occupancyUpdatesCount = current.occupancyUpdatesCount + 1,
                points = updatedPoints,
                ecoPoints = updatedEcoPoints,
                karmaScore = updatedKarma,
                levelRank = computeLevelRank(updatedPoints)
            )
            evaluateBadges(updatedProfile)
        }

        val updatedProfileNow = _userProfile.value
        updateLocalLeaderboardWithUser(updatedProfileNow)
        syncUserToLeaderboard(updatedProfileNow, currentUserId)

        val statusLabel = if (status == ParkingOccupancyStatus.FULL) {
            "Segnalato Pieno (${area.name})"
        } else {
            "Stato occupazione: ${status.shortLabelIt} (${area.name})"
        }
        recordUserActivity(
            type = UserActivityType.OCCUPANCY_STATUS_UPDATE,
            title = statusLabel,
            microAreaId = area.id,
            microAreaName = area.name,
            streetAddress = area.streetName,
            latitude = area.latitude,
            longitude = area.longitude,
            rewardPoints = pointsAwarded,
            statusNotes = "Occupazione aggiornata a ${status.availabilityPercent}% liberi • +$pointsAwarded Punti Virtuali",
            impactMetric = "Aiuto community +${ecoBonus} Punti Eco"
        )

        val reportId = "occ_${UUID.randomUUID().toString().take(8)}"
        val report = UserSubmittedReport(
            reportId = reportId,
            userId = currentUserId ?: "user_me",
            category = ReportCategory.PARKING_DEPARTURE,
            title = if (status == ParkingOccupancyStatus.FULL) {
                "Segnalazione Parcheggio Pieno"
            } else {
                "Aggiornamento Stato: ${status.labelIt}"
            },
            streetAddress = "${area.name} (${area.streetName})",
            cityName = _selectedCity.value.name,
            microAreaId = area.id,
            latitude = area.latitude,
            longitude = area.longitude,
            timestampEpochMs = now,
            status = ReportStatus.VERIFIED,
            confirmationsCount = 1,
            karmaAwarded = pointsAwarded,
            estimatedMinutesValid = 20,
            statusNote = "Stato occupazione live aggiornato a ${status.availabilityPercent}% (+$pointsAwarded Punti Virtuali)",
            isSyncedToCloud = firestoreSyncManager != null && !currentUserId.isNullOrBlank()
        )
        _userSubmittedReports.update { listOf(report) + it }

        val manager = firestoreSyncManager
        val uid = currentUserId
        if (manager != null && !uid.isNullOrBlank()) {
            val actionKey = when (status) {
                ParkingOccupancyStatus.FULL -> "OCCUPANCY_FULL"
                ParkingOccupancyStatus.MODERATE -> "OCCUPANCY_MODERATE"
                ParkingOccupancyStatus.FREE -> "OCCUPANCY_FREE"
            }
            scope.launch(Dispatchers.IO) {
                manager.recordParkingReport(
                    userId = uid,
                    userEmail = updatedProfileNow.email.ifBlank { "driver@parcheggi.app" },
                    areaId = area.id,
                    areaName = area.name,
                    actionType = actionKey,
                    departureMinutes = 30,
                    latitude = area.latitude,
                    longitude = area.longitude,
                    userName = updatedProfileNow.username,
                    reportId = reportId,
                    reportedAvailabilityPercent = status.availabilityPercent
                )
            }
        }

        if (context != null && status == ParkingOccupancyStatus.FULL) {
            previousUnavailableFavoriteIds.add(area.id)
            UserPreferencesManager.setWasFavoriteUnavailable(context, area.id, true)
            evaluateLowSpotsAlertsNow(context = context, forceNotification = false)
        } else if (status != ParkingOccupancyStatus.FULL) {
            val savedCoords = context?.let { UserPreferencesManager.getLastKnownUserLocation(it) }
            val gpsLoc = savedCoords?.let { LatLng(it.first, it.second) }
            if (gpsLoc != null) {
                evaluateNearbyFavoriteReavailableNow(
                    userLocation = gpsLoc,
                    context = context,
                    forceNotification = false
                )
            }
        }

        return OccupancyStatusUpdateResult(
            areaId = area.id,
            areaName = area.name,
            status = status,
            newAvailabilityPercent = status.availabilityPercent,
            virtualPointsAwarded = pointsAwarded,
            accuracyBonusPoints = accuracyBonus,
            ecoBonusPoints = ecoBonus,
            totalVirtualPoints = updatedProfileNow.points,
            contributorLevel = updatedProfileNow.contributorStatus.level,
            userRankInfo = updatedProfileNow.userRankInfo
        )
    }

    /**
     * Awards virtual points in the Gamification Module when a user helps other drivers
     * locate an accurate parking spot or confirms real-time spot accuracy.
     */
    fun awardSpotHelpReward(
        microAreaId: String? = null,
        helperNote: String = "Aiuto localizzazione stallo preciso"
    ): Int {
        val candidateAreas = _microAreas.value.ifEmpty { initialMicroAreas }
        val area = microAreaId?.let { id -> candidateAreas.find { it.id == id } } ?: candidateAreas.first()
        val currentKarma = _userProfile.value.karmaScore
        val rewardPoints = if (currentKarma >= 90) 45 else 35

        _userProfile.update { current ->
            val updatedPoints = current.points + rewardPoints
            val updatedKarma = (current.karmaScore + 2).coerceIn(20, 100)
            val updatedProfile = current.copy(
                helpfulActionsCount = current.helpfulActionsCount + 1,
                signalsVerifiedCount = current.signalsVerifiedCount + 1,
                points = updatedPoints,
                karmaScore = updatedKarma,
                levelRank = computeLevelRank(updatedPoints)
            )
            evaluateBadges(updatedProfile)
        }

        val updatedProfileNow = _userProfile.value
        updateLocalLeaderboardWithUser(updatedProfileNow)
        syncUserToLeaderboard(updatedProfileNow, currentUserId)

        recordUserActivity(
            type = UserActivityType.HELPED_DRIVER_SPOT,
            title = "Aiuto Driver: ${area.name}",
            microAreaId = area.id,
            microAreaName = area.name,
            streetAddress = area.streetName,
            latitude = area.latitude,
            longitude = area.longitude,
            rewardPoints = rewardPoints,
            statusNotes = helperNote,
            impactMetric = "Rank aggiornato • +$rewardPoints Punti Virtuali"
        )
        return rewardPoints
    }

    private fun computeLevelRank(points: Int): String {
        val rank = UserRankBadgeInfo.fromPoints(points)
        return "${rank.titleIt} (Liv. ${rank.levelNumber})"
    }

    private fun evaluateBadges(profile: UserProfile): UserProfile {
        val now = System.currentTimeMillis()
        val totalContributorReports = profile.signalsSharedCount + profile.occupancyUpdatesCount
        val updatedBadges = profile.badges.map { badge ->
            when (badge.id) {
                "parking_scout" -> {
                    val unlocked = totalContributorReports >= 3
                    badge.copy(
                        currentProgress = totalContributorReports,
                        targetProgress = 3,
                        isUnlocked = unlocked,
                        unlockedAtEpochMs = if (unlocked && badge.unlockedAtEpochMs == null) now else badge.unlockedAtEpochMs
                    )
                }
                "community_hero" -> {
                    val unlocked = profile.karmaScore >= 95 && profile.signalsVerifiedCount >= 5
                    badge.copy(
                        currentProgress = profile.karmaScore,
                        targetProgress = 95,
                        isUnlocked = unlocked,
                        unlockedAtEpochMs = if (unlocked && badge.unlockedAtEpochMs == null) now else badge.unlockedAtEpochMs
                    )
                }
                "street_sentinel" -> {
                    val unlocked = totalContributorReports >= 10
                    badge.copy(
                        currentProgress = totalContributorReports,
                        targetProgress = 10,
                        isUnlocked = unlocked,
                        unlockedAtEpochMs = if (unlocked && badge.unlockedAtEpochMs == null) now else badge.unlockedAtEpochMs
                    )
                }
                "accurate_reporter" -> {
                    val unlocked = profile.karmaScore >= 90
                    badge.copy(
                        currentProgress = profile.karmaScore,
                        targetProgress = 90,
                        isUnlocked = unlocked,
                        unlockedAtEpochMs = if (unlocked && badge.unlockedAtEpochMs == null) now else badge.unlockedAtEpochMs
                    )
                }
                "ztl_guardian" -> {
                    val unlocked = profile.signalsVerifiedCount >= 3
                    badge.copy(
                        currentProgress = profile.signalsVerifiedCount.coerceAtMost(3),
                        targetProgress = 3,
                        isUnlocked = unlocked,
                        unlockedAtEpochMs = if (unlocked && badge.unlockedAtEpochMs == null) now else badge.unlockedAtEpochMs
                    )
                }
                "esquilino_pioneer" -> {
                    val unlocked = totalContributorReports >= 1
                    badge.copy(
                        currentProgress = totalContributorReports.coerceAtMost(1),
                        targetProgress = 1,
                        isUnlocked = unlocked,
                        unlockedAtEpochMs = if (unlocked && badge.unlockedAtEpochMs == null) now else badge.unlockedAtEpochMs
                    )
                }
                "gold_verifier" -> {
                    val unlocked = profile.signalsVerifiedCount >= 15
                    badge.copy(
                        currentProgress = profile.signalsVerifiedCount,
                        targetProgress = 15,
                        isUnlocked = unlocked,
                        unlockedAtEpochMs = if (unlocked && badge.unlockedAtEpochMs == null) now else badge.unlockedAtEpochMs
                    )
                }
                "centurione_500" -> {
                    val unlocked = profile.points >= 500
                    badge.copy(
                        currentProgress = profile.points,
                        targetProgress = 500,
                        isUnlocked = unlocked,
                        unlockedAtEpochMs = if (unlocked && badge.unlockedAtEpochMs == null) now else badge.unlockedAtEpochMs
                    )
                }
                "stay_planner" -> {
                    val unlocked = profile.parkingsRegisteredCount >= 2
                    badge.copy(
                        currentProgress = profile.parkingsRegisteredCount,
                        targetProgress = 2,
                        isUnlocked = unlocked,
                        unlockedAtEpochMs = if (unlocked && badge.unlockedAtEpochMs == null) now else badge.unlockedAtEpochMs
                    )
                }
                "contributor_bronze" -> {
                    val unlocked = totalContributorReports >= 1 && profile.karmaScore >= 65
                    badge.copy(
                        currentProgress = totalContributorReports.coerceAtMost(1),
                        targetProgress = 1,
                        isUnlocked = unlocked,
                        unlockedAtEpochMs = if (unlocked && badge.unlockedAtEpochMs == null) now else badge.unlockedAtEpochMs
                    )
                }
                "contributor_silver" -> {
                    val unlocked = totalContributorReports >= 5 && profile.karmaScore >= 80
                    badge.copy(
                        currentProgress = totalContributorReports.coerceAtMost(5),
                        targetProgress = 5,
                        isUnlocked = unlocked,
                        unlockedAtEpochMs = if (unlocked && badge.unlockedAtEpochMs == null) now else badge.unlockedAtEpochMs
                    )
                }
                "contributor_gold" -> {
                    val unlocked = totalContributorReports >= 15 && profile.karmaScore >= 90
                    badge.copy(
                        currentProgress = totalContributorReports.coerceAtMost(15),
                        targetProgress = 15,
                        isUnlocked = unlocked,
                        unlockedAtEpochMs = if (unlocked && badge.unlockedAtEpochMs == null) now else badge.unlockedAtEpochMs
                    )
                }
                "contributor_platinum" -> {
                    val unlocked = totalContributorReports >= 30 && profile.karmaScore >= 95
                    badge.copy(
                        currentProgress = totalContributorReports.coerceAtMost(30),
                        targetProgress = 30,
                        isUnlocked = unlocked,
                        unlockedAtEpochMs = if (unlocked && badge.unlockedAtEpochMs == null) now else badge.unlockedAtEpochMs
                    )
                }
                "contributor_diamond" -> {
                    val unlocked = totalContributorReports >= 50 && profile.karmaScore >= 98
                    badge.copy(
                        currentProgress = totalContributorReports.coerceAtMost(50),
                        targetProgress = 50,
                        isUnlocked = unlocked,
                        unlockedAtEpochMs = if (unlocked && badge.unlockedAtEpochMs == null) now else badge.unlockedAtEpochMs
                    )
                }
                else -> badge
            }
        }
        return profile.copy(badges = updatedBadges)
    }

    fun updateVehicleData(
        licensePlate: String,
        vehicleModel: String,
        vehiclePermit: VehiclePermitType,
        permitNumber: String,
        permitExpiryDate: String,
        isPermitActive: Boolean,
        vehicleFuelType: VehicleFuelType = _userProfile.value.vehicleFuelType,
        vehicleEmissionClass: VehicleEmissionClass = _userProfile.value.vehicleEmissionClass
    ) {
        _userProfile.update { current ->
            current.copy(
                licensePlate = licensePlate.trim().uppercase(),
                vehicleModel = vehicleModel.trim(),
                vehiclePermit = vehiclePermit,
                permitNumber = permitNumber.trim(),
                permitExpiryDate = permitExpiryDate.trim(),
                isPermitActive = isPermitActive,
                vehicleFuelType = vehicleFuelType,
                vehicleEmissionClass = vehicleEmissionClass
            )
        }
    }

    fun toggleFavorite(microAreaId: String, userId: String? = null) {
        val willBeFav = !_userProfile.value.favoriteAreaIds.contains(microAreaId)
        val targetUid = userId ?: currentUserId
        val area = _microAreas.value.find { it.id == microAreaId }
            ?: initialMicroAreas.find { it.id == microAreaId }
        if (willBeFav) {
            pendingFavoriteAdds.add(microAreaId)
            pendingFavoriteRemoves.remove(microAreaId)
        } else {
            pendingFavoriteRemoves.add(microAreaId)
            pendingFavoriteAdds.remove(microAreaId)
        }
        _userProfile.update { profile ->
            val favs = profile.favoriteAreaIds.toMutableSet()
            if (willBeFav) favs.add(microAreaId)
            else favs.remove(microAreaId)
            profile.copy(favoriteAreaIds = favs)
        }
        if (willBeFav && area != null) {
            val freeSpots = FavoriteParkingWidgetUpdater.estimateDirectFreeSpots(area, _activeSignals.value)
            val newEntity = FavoriteParkingAreaEntity.fromMicroArea(
                area = area,
                availableSpotsCount = freeSpots
            )
            _favoriteEntities.update { list ->
                if (list.any { it.areaId == microAreaId }) list else list + newEntity
            }
        } else if (!willBeFav) {
            _favoriteEntities.update { list -> list.filterNot { it.areaId == microAreaId } }
        }
        val currentProfile = _userProfile.value
        val existingPinned = _favoriteEntities.value.find { it.areaId == microAreaId }?.isPinnedQuickAccess ?: false
        if (targetUid != null && area != null) {
            scope.launch {
                try {
                    firestoreSyncManager?.syncFavorite(
                        userId = targetUid,
                        area = area,
                        isFavorite = willBeFav,
                        alertThresholdPercent = currentProfile.favoriteAvailabilityAlertThreshold,
                        alertsEnabled = currentProfile.favoriteAvailabilityAlertsEnabled,
                        isPinnedQuickAccess = existingPinned
                    )
                } finally {
                    pendingFavoriteAdds.remove(microAreaId)
                    pendingFavoriteRemoves.remove(microAreaId)
                }
            }
        }
        database?.let { db ->
            scope.launch {
                try {
                    if (willBeFav && area != null) {
                        val freeSpots = FavoriteParkingWidgetUpdater.estimateDirectFreeSpots(area, _activeSignals.value)
                        db.favoriteParkingAreaDao().insertFavorite(
                            FavoriteParkingAreaEntity.fromMicroArea(
                                area = area,
                                availableSpotsCount = freeSpots
                            )
                        )
                    } else {
                        db.favoriteParkingAreaDao().deleteFavoriteById(microAreaId)
                    }
                } catch (_: Exception) {}
            }
        }
    }

    private val previousAvailabilityMap = mutableMapOf<String, Int>()

    fun setFavoriteAvailabilityThreshold(threshold: Int) {
        val clamped = threshold.coerceIn(20, 95)
        _userProfile.update { it.copy(favoriteAvailabilityAlertThreshold = clamped) }
    }

    fun toggleFavoriteAvailabilityAlerts(enabled: Boolean) {
        _userProfile.update { it.copy(favoriteAvailabilityAlertsEnabled = enabled) }
    }

    fun syncFcmConfigurationToFirestore(
        userId: String? = currentUserId,
        thresholdPercent: Int = _userProfile.value.favoriteAvailabilityAlertThreshold,
        alertsEnabled: Boolean = _userProfile.value.favoriteAvailabilityAlertsEnabled,
        fcmToken: String? = null
    ) {
        val targetUid = userId ?: currentUserId ?: return
        val manager = firestoreSyncManager ?: return
        val favoriteIds = _userProfile.value.favoriteAreaIds
        scope.launch {
            manager.syncFavoriteAlertThreshold(
                userId = targetUid,
                favoriteIds = favoriteIds,
                thresholdPercent = thresholdPercent,
                alertsEnabled = alertsEnabled
            )
            if (!fcmToken.isNullOrBlank()) {
                manager.registerFcmToken(
                    userId = targetUid,
                    token = fcmToken,
                    thresholdPercent = thresholdPercent,
                    alertsEnabled = alertsEnabled,
                    favoriteAreaIds = favoriteIds
                )
            }
        }
    }

    /**
     * Evaluates all favorite micro-areas and sends push notifications whenever availability
     * increases above the configured user threshold.
     */
    fun evaluateFavoriteAvailabilityAlerts(context: Context? = null): List<FavoriteAvailabilityAlert> {
        val profile = _userProfile.value
        if (!profile.notificationsEnabled || !profile.favoriteAvailabilityAlertsEnabled) {
            return emptyList()
        }

        val threshold = profile.favoriteAvailabilityAlertThreshold
        val alerts = mutableListOf<FavoriteAvailabilityAlert>()
        val candidateAreas = _microAreas.value.ifEmpty { initialMicroAreas }
        val favoriteAreas = candidateAreas.filter { profile.favoriteAreaIds.contains(it.id) }

        for (area in favoriteAreas) {
            val prev = previousAvailabilityMap[area.id] ?: (area.baselineAvailability - 15).coerceAtLeast(10)
            val curr = area.baselineAvailability

            if (curr > threshold && (curr > prev || !previousAvailabilityMap.containsKey(area.id))) {
                val ztlActive = area.isInsideZtl
                val alert = FavoriteAvailabilityAlert(
                    areaId = area.id,
                    areaName = area.name,
                    streetName = area.streetName,
                    currentAvailability = curr,
                    previousAvailability = prev,
                    threshold = threshold,
                    availableSpots = (curr / 10).coerceAtLeast(2),
                    isZtlActive = ztlActive,
                    ztlZoneName = area.ztlZoneName,
                    latitude = area.latitude,
                    longitude = area.longitude
                )
                alerts.add(alert)

                if (context != null) {
                    ParkingNotificationService.notifyFavoriteAreaAvailabilityIncrease(
                        context = context,
                        area = area,
                        previousAvailability = prev,
                        currentAvailability = curr,
                        threshold = threshold,
                        availableSpots = alert.availableSpots,
                        isZtlActive = ztlActive,
                        ztlZoneName = area.ztlZoneName
                    )
                }
            }
            previousAvailabilityMap[area.id] = curr
        }
        return alerts
    }

    /**
     * Simulates an availability surge in a favorite area, immediately sending a system push notification
     * and generating an alert banner for interactive testing.
     */
    fun testFavoriteAvailabilityAlert(context: Context): FavoriteAvailabilityAlert {
        val profile = _userProfile.value
        val candidateAreas = _microAreas.value.ifEmpty { initialMicroAreas }
        val targetArea = candidateAreas.firstOrNull { profile.favoriteAreaIds.contains(it.id) }
            ?: candidateAreas.firstOrNull { it.id == "pza_vittorio_nord" }
            ?: candidateAreas.first()

        if (!profile.favoriteAreaIds.contains(targetArea.id)) {
            toggleFavorite(targetArea.id)
        }

        val threshold = profile.favoriteAvailabilityAlertThreshold
        val simulatedCurrentAvailability = (threshold + 22).coerceAtMost(98)
        val simulatedPreviousAvailability = (threshold - 15).coerceAtLeast(18)

        val alert = FavoriteAvailabilityAlert(
            areaId = targetArea.id,
            areaName = targetArea.name,
            streetName = targetArea.streetName,
            currentAvailability = simulatedCurrentAvailability,
            previousAvailability = simulatedPreviousAvailability,
            threshold = threshold,
            availableSpots = (simulatedCurrentAvailability / 10).coerceAtLeast(4),
            isZtlActive = targetArea.isInsideZtl,
            ztlZoneName = targetArea.ztlZoneName,
            latitude = targetArea.latitude,
            longitude = targetArea.longitude
        )

        previousAvailabilityMap[targetArea.id] = simulatedCurrentAvailability

        ParkingNotificationService.notifyFavoriteAreaAvailabilityIncrease(
            context = context,
            area = targetArea.copy(baselineAvailability = simulatedCurrentAvailability),
            previousAvailability = simulatedPreviousAvailability,
            currentAvailability = simulatedCurrentAvailability,
            threshold = threshold,
            availableSpots = alert.availableSpots,
            isZtlActive = targetArea.isInsideZtl,
            ztlZoneName = targetArea.ztlZoneName,
            forceNotification = true
        )

        return alert
    }

    private val _latestMonitoredSpotFreedAlert = MutableStateFlow<MonitoredSpotFreedAlert?>(null)
    val latestMonitoredSpotFreedAlert: StateFlow<MonitoredSpotFreedAlert?> = _latestMonitoredSpotFreedAlert.asStateFlow()

    fun clearMonitoredSpotFreedAlert() {
        _latestMonitoredSpotFreedAlert.value = null
    }

    fun syncMonitoringPreferencesToProfile(
        monitoredAlertsEnabled: Boolean,
        mutedAreaIds: Set<String>,
        primaryWidgetAreaId: String?
    ) {
        _userProfile.update {
            it.copy(
                monitoredSpotReleaseAlertsEnabled = monitoredAlertsEnabled,
                mutedMonitoredAreaIds = mutedAreaIds,
                primaryWidgetFavoriteAreaId = primaryWidgetAreaId
            )
        }
    }

    fun toggleMonitoredSpotAlerts(enabled: Boolean, context: Context? = null) {
        context?.let { UserPreferencesManager.setMonitoredSpotAlertsEnabled(it, enabled) }
        _userProfile.update { it.copy(monitoredSpotReleaseAlertsEnabled = enabled) }
    }

    fun toggleAreaSpotMonitoring(areaId: String, context: Context? = null): Boolean {
        val currentMuted = _userProfile.value.mutedMonitoredAreaIds
        val currentlyMonitored = _userProfile.value.favoriteAreaIds.contains(areaId) && !currentMuted.contains(areaId)
        val newMonitored = !currentlyMonitored
        val updatedMuted = if (context != null) {
            UserPreferencesManager.setAreaMonitoredForSpotRelease(context, areaId, newMonitored)
        } else {
            currentMuted.toMutableSet().apply {
                if (newMonitored) remove(areaId) else add(areaId)
            }.toSet()
        }
        _userProfile.update { it.copy(mutedMonitoredAreaIds = updatedMuted) }
        return newMonitored
    }

    fun isAreaMonitoredForSpotRelease(areaId: String): Boolean {
        val profile = _userProfile.value
        return profile.monitoredSpotReleaseAlertsEnabled &&
            profile.favoriteAreaIds.contains(areaId) &&
            !profile.mutedMonitoredAreaIds.contains(areaId)
    }

    /**
     * Evaluates a new departure signal against all monitored saved favorite parking areas.
     * Fires immediately when the signal matches a monitored area ID or lies within 250m of one.
     */
    fun checkMonitoredSpotReleasedBySignal(
        signal: DepartureSignal,
        context: Context? = null,
        forceNotification: Boolean = false
    ): MonitoredSpotFreedAlert? {
        val profile = _userProfile.value
        if (!profile.notificationsEnabled || !profile.monitoredSpotReleaseAlertsEnabled) return null

        val candidateAreas = _microAreas.value.ifEmpty { initialMicroAreas }
        val monitoredFavorites = candidateAreas.filter {
            profile.favoriteAreaIds.contains(it.id) && !profile.mutedMonitoredAreaIds.contains(it.id)
        }
        if (monitoredFavorites.isEmpty()) return null

        val matchedFav = monitoredFavorites.firstOrNull { it.id == signal.microAreaId }
            ?: monitoredFavorites.firstOrNull { fav ->
                ParkingNotificationService.calculateDistanceMeters(
                    fav.latitude, fav.longitude, signal.latitude, signal.longitude
                ) <= 250
            }
            ?: return null

        if (context != null) {
            val prevSigId = UserPreferencesManager.getLastNotifiedReleaseSignalId(context, matchedFav.id)
            if (!forceNotification && prevSigId == signal.id) return null
        }

        val activeSigs = _activeSignals.value
        val directSpots = com.example.widget.FavoriteParkingWidgetUpdater.estimateDirectFreeSpots(
            area = matchedFav,
            activeSignals = activeSigs
        )
        val nearbySpots = if (context != null) {
            com.example.widget.FavoriteParkingWidgetUpdater.computeSnapshot(
                context = context,
                favorites = listOf(matchedFav),
                candidateAreas = candidateAreas,
                activeSignals = activeSigs,
                preferredFavoriteId = matchedFav.id
            ).nearbySpotsCount
        } else {
            directSpots
        }

        val alert = MonitoredSpotFreedAlert(
            areaId = matchedFav.id,
            areaName = matchedFav.name,
            streetName = matchedFav.streetName,
            freedSpotsCount = 1,
            totalAvailableSpots = directSpots.coerceAtLeast(1),
            nearbyAvailableSpots = nearbySpots.coerceAtLeast(1),
            isZtlActive = matchedFav.isInsideZtl || matchedFav.isZtlBoundary,
            ztlZoneName = matchedFav.ztlZoneName.takeIf { matchedFav.isInsideZtl || matchedFav.isZtlBoundary },
            latitude = matchedFav.latitude,
            longitude = matchedFav.longitude,
            reason = "Nuovo posto auto appena liberato in ${matchedFav.streetName}",
            signalId = signal.id
        )

        _latestMonitoredSpotFreedAlert.value = alert
        if (context != null) {
            ParkingNotificationService.sendMonitoredSpotFreedAlert(
                context = context,
                alert = alert,
                forceNotification = forceNotification
            )
            UserPreferencesManager.setLastNotifiedReleaseSignalId(context, matchedFav.id, signal.id)
            UserPreferencesManager.setLastKnownFreeSpots(context, matchedFav.id, alert.totalAvailableSpots)
        }
        return alert
    }

    /**
     * Simulates a newly freed parking spot in a saved monitored favorite area, updates active signals
     * and dispatches the push notification + widget sync for real-time verification.
     */
    fun simulateMonitoredSpotFreed(areaId: String? = null, context: Context): MonitoredSpotFreedAlert {
        val profile = _userProfile.value
        val candidateAreas = _microAreas.value.ifEmpty { initialMicroAreas }
        val targetArea = candidateAreas.firstOrNull { it.id == areaId && profile.favoriteAreaIds.contains(it.id) }
            ?: candidateAreas.firstOrNull {
                profile.favoriteAreaIds.contains(it.id) && !profile.mutedMonitoredAreaIds.contains(it.id)
            }
            ?: candidateAreas.firstOrNull { profile.favoriteAreaIds.contains(it.id) }
            ?: candidateAreas.first()

        if (!profile.favoriteAreaIds.contains(targetArea.id)) {
            toggleFavorite(targetArea.id)
        }
        // Ensure monitoring is ON for this area
        if (_userProfile.value.mutedMonitoredAreaIds.contains(targetArea.id)) {
            toggleAreaSpotMonitoring(targetArea.id, context)
        }
        toggleMonitoredSpotAlerts(true, context)

        val boostedAvailability = (targetArea.baselineAvailability + 15).coerceAtLeast(65).coerceAtMost(98)
        _microAreas.update { list ->
            list.map {
                if (it.id == targetArea.id) it.copy(baselineAvailability = boostedAvailability) else it
            }
        }

        val createdSignal = submitDepartureSignal(targetArea.id, durationMinutes = 10)
        val refreshedAreas = _microAreas.value.ifEmpty { initialMicroAreas }
        val updatedTarget = refreshedAreas.find { it.id == targetArea.id }
            ?: targetArea.copy(baselineAvailability = boostedAvailability)

        val directSpots = com.example.widget.FavoriteParkingWidgetUpdater.estimateDirectFreeSpots(
            area = updatedTarget,
            activeSignals = _activeSignals.value
        ).coerceAtLeast(2)

        val favModels = refreshedAreas.filter { _userProfile.value.favoriteAreaIds.contains(it.id) }
        val snapshot = com.example.widget.FavoriteParkingWidgetUpdater.updateWidgetsWithState(
            context = context,
            favorites = favModels.ifEmpty { listOf(updatedTarget) },
            candidateAreas = refreshedAreas,
            activeSignals = _activeSignals.value,
            preferredFavoriteId = updatedTarget.id
        )

        val alert = MonitoredSpotFreedAlert(
            areaId = updatedTarget.id,
            areaName = updatedTarget.name,
            streetName = updatedTarget.streetName,
            freedSpotsCount = 1,
            totalAvailableSpots = directSpots,
            nearbyAvailableSpots = snapshot.nearbySpotsCount.coerceAtLeast(directSpots),
            isZtlActive = updatedTarget.isInsideZtl || updatedTarget.isZtlBoundary,
            ztlZoneName = updatedTarget.ztlZoneName.takeIf { updatedTarget.isInsideZtl || updatedTarget.isZtlBoundary },
            latitude = updatedTarget.latitude,
            longitude = updatedTarget.longitude,
            reason = "Posto auto appena liberato in ${updatedTarget.streetName} (Monitoraggio Attivo)",
            signalId = createdSignal.id
        )
        _latestMonitoredSpotFreedAlert.value = alert
        ParkingNotificationService.sendMonitoredSpotFreedAlert(
            context = context,
            alert = alert,
            forceNotification = true
        )
        UserPreferencesManager.setLastNotifiedReleaseSignalId(context, updatedTarget.id, createdSignal.id)
        UserPreferencesManager.setLastKnownFreeSpots(context, updatedTarget.id, directSpots)
        return alert
    }

    /**
     * Saves a specific parking area or street address anywhere in the world to Room
     * and synchronizes it with Cloud Firestore for quick access and instant navigation.
     */
    fun saveFavoriteAddress(
        name: String,
        streetName: String,
        latitude: Double,
        longitude: Double,
        baselineAvailability: Int = 75,
        blueLineTariff: String = "1,50 €/h",
        hasEvCharging: Boolean = false,
        isZtlBoundary: Boolean = false,
        userId: String? = null,
        quickCategory: String = "Preferito",
        isPinnedQuickAccess: Boolean = true
    ): MicroArea {
        val sanitizedId = "fav_saved_${name.lowercase().trim().replace(Regex("[^a-z0-9]"), "_")}"
        val customArea = MicroArea(
            id = sanitizedId,
            name = name.trim(),
            streetName = streetName.trim(),
            latitude = latitude,
            longitude = longitude,
            distanceMeters = 350,
            radiusMeters = 50,
            baselineAvailability = baselineAvailability,
            blueLineTariff = blueLineTariff,
            whiteLineSpots = if (blueLineTariff.contains("Gratis", ignoreCase = true) || blueLineTariff.contains("Grat", ignoreCase = true)) 20 else 0,
            ztlZoneName = if (isZtlBoundary) "Zona ZTL Locale" else "Fuori ZTL",
            isZtlBoundary = isZtlBoundary,
            cleaningSchedule = "Verifica segnaletica locale",
            normX = 0.5f,
            normY = 0.5f,
            hasEvCharging = hasEvCharging
        )

        // Add to microAreas if not present
        _microAreas.update { current ->
            if (current.any { it.id == sanitizedId }) current
            else listOf(customArea) + current
        }

        // Add to userProfile favoriteAreaIds and _favoriteEntities
        pendingFavoriteAdds.add(sanitizedId)
        pendingFavoriteRemoves.remove(sanitizedId)
        val freeSpotsSync = FavoriteParkingWidgetUpdater.estimateDirectFreeSpots(customArea, _activeSignals.value)
        val customEntitySync = FavoriteParkingAreaEntity.fromMicroArea(
            area = customArea,
            isPinnedQuickAccess = isPinnedQuickAccess,
            quickCategory = quickCategory,
            availableSpotsCount = freeSpotsSync
        )
        _favoriteEntities.update { list ->
            if (list.any { it.areaId == sanitizedId }) list else list + customEntitySync
        }
        _userProfile.update { profile ->
            val favs = profile.favoriteAreaIds.toMutableSet()
            favs.add(sanitizedId)
            profile.copy(favoriteAreaIds = favs)
        }

        // Insert into Room DB
        database?.let { db ->
            scope.launch {
                try {
                    db.favoriteParkingAreaDao().insertFavorite(customEntitySync)
                } catch (e: Exception) {
                    Log.e("ParkingRepo", "Failed to save favorite in Room: ${e.message}")
                }
            }
        }

        // Sync to Firestore if authenticated
        val targetUid = userId ?: currentUserId
        if (targetUid != null) {
            val prof = _userProfile.value
            scope.launch {
                try {
                    firestoreSyncManager?.syncFavorite(
                        userId = targetUid,
                        area = customArea,
                        isFavorite = true,
                        alertThresholdPercent = prof.favoriteAvailabilityAlertThreshold,
                        alertsEnabled = prof.favoriteAvailabilityAlertsEnabled,
                        isPinnedQuickAccess = isPinnedQuickAccess
                    )
                } finally {
                    pendingFavoriteAdds.remove(sanitizedId)
                }
            }
        }

        return customArea
    }

    fun toggleNotifications(enabled: Boolean) {
        _userProfile.update { it.copy(notificationsEnabled = enabled) }
    }

    fun toggleHapticFeedback(enabled: Boolean) {
        _userProfile.update { it.copy(hapticFeedbackEnabled = enabled) }
    }

    fun deleteAccountData() {
        _userProfile.value = UserProfile()
        _userActivities.value = emptyList()
        _userSubmittedReports.value = emptyList()
        _activeSignals.update { list -> list.filterNot { it.isUserSubmitted } }
        _activeParkedStays.update { list -> list.filterNot { it.isUserVehicle } }
        updateMicroAreaSignalCounts()
    }

    /**
     * Completely resets all user profile data, stats, points, vehicle registrations,
     * and submission history to pristine clean defaults ("azzera tutte le info dei profili").
     */
    fun resetProfileToNew() {
        deleteAccountData()
    }

    /**
     * Calculates projected parking costs based on user-inputted duration and historical data stored in Firestore.
     */
    fun estimateParkingPrice(
        durationMinutes: Int,
        area: MicroArea,
        vehiclePermit: VehiclePermitType = _userProfile.value.vehiclePermit,
        startEpochMs: Long = System.currentTimeMillis()
    ): PriceEstimateResult {
        return ParkingPriceEstimator.calculatePriceEstimate(
            durationMinutes = durationMinutes,
            startEpochMs = startEpochMs,
            area = area,
            vehiclePermit = vehiclePermit,
            historicalTariffs = _historicalTariffs.value
        )
    }

    private val _latestSurroundingDecongestionAlert = MutableStateFlow<SurroundingZoneDecongestionAlert?>(null)
    val latestSurroundingDecongestionAlert: StateFlow<SurroundingZoneDecongestionAlert?> = _latestSurroundingDecongestionAlert.asStateFlow()

    fun clearSurroundingDecongestionAlert() {
        _latestSurroundingDecongestionAlert.value = null
    }

    fun toggleSurroundingDecongestionAlerts(enabled: Boolean, context: Context? = null) {
        context?.let { UserPreferencesManager.setSurroundingDecongestionAlertsEnabled(it, enabled) }
        _userProfile.update { it.copy(surroundingDecongestionAlertsEnabled = enabled) }
    }

    /**
     * Evaluates surrounding zones (<= 850m) around each saved favorite parking area and triggers
     * an alert + push notification whenever surrounding traffic/occupancy noticeably drops.
     */
    fun evaluateSurroundingDecongestionAlerts(
        context: Context? = null,
        forceNotification: Boolean = false
    ): List<SurroundingZoneDecongestionAlert> {
        val profile = _userProfile.value
        if (!profile.notificationsEnabled || !profile.surroundingDecongestionAlertsEnabled) return emptyList()

        val candidateAreas = _microAreas.value.ifEmpty { initialMicroAreas }
        val favoriteAreas = candidateAreas.filter { profile.favoriteAreaIds.contains(it.id) }
        if (favoriteAreas.isEmpty()) return emptyList()

        val alerts = mutableListOf<SurroundingZoneDecongestionAlert>()
        for (fav in favoriteAreas) {
            val surrounding = candidateAreas.filter { cand ->
                cand.id != fav.id &&
                    ParkingNotificationService.calculateDistanceMeters(
                        fav.latitude, fav.longitude, cand.latitude, cand.longitude
                    ) <= 850
            }.ifEmpty {
                candidateAreas.filter { it.id != fav.id }.take(2)
            }
            if (surrounding.isEmpty()) continue

            val avgAvail = surrounding.map { it.baselineAvailability }.average().toInt().coerceIn(0, 100)
            val nowCongestion = (100 - avgAvail).coerceIn(0, 100)
            val prevCongestion = if (context != null) {
                UserPreferencesManager.getLastSurroundingCongestion(context, fav.id)
            } else {
                -1
            }
            val shouldAlert = forceNotification ||
                (prevCongestion >= 0 && prevCongestion - nowCongestion >= 12) ||
                (prevCongestion >= 55 && nowCongestion <= 45)

            if (shouldAlert) {
                val nearbySpots = surrounding.sumOf { area ->
                    com.example.widget.FavoriteParkingWidgetUpdater.estimateDirectFreeSpots(area, _activeSignals.value)
                }.coerceAtLeast(surrounding.size)
                val alert = SurroundingZoneDecongestionAlert(
                    favoriteAreaId = fav.id,
                    favoriteAreaName = fav.name,
                    streetName = fav.streetName,
                    surroundingCongestionPercent = nowCongestion,
                    previousCongestionPercent = if (prevCongestion >= 0) prevCongestion else (nowCongestion + 24).coerceAtMost(95),
                    surroundingFreeSpots = nearbySpots,
                    nearbyAreasEvaluated = surrounding.size,
                    isZtlActive = fav.isInsideZtl || fav.isZtlBoundary,
                    latitude = fav.latitude,
                    longitude = fav.longitude,
                    summary = "Congestione intorno a ${fav.name} scesa al $nowCongestion%: ~$nearbySpots posti liberi vicini."
                )
                alerts.add(alert)
                _latestSurroundingDecongestionAlert.value = alert
                if (context != null) {
                    ParkingNotificationService.sendSurroundingZoneDecongestionAlert(
                        context = context,
                        alert = alert,
                        forceNotification = forceNotification
                    )
                    UserPreferencesManager.setLastSurroundingNotifiedEpochMs(context, fav.id, System.currentTimeMillis())
                }
            }
            if (context != null) {
                UserPreferencesManager.setLastSurroundingCongestion(context, fav.id, nowCongestion)
            }
        }
        return alerts
    }

    /**
     * Simulates real-time decongestion in the surrounding blocks around a favorite area and
     * dispatches a push notification + in-app banner.
     */
    fun simulateSurroundingZoneDecongestion(
        areaId: String? = null,
        context: Context
    ): SurroundingZoneDecongestionAlert {
        val profile = _userProfile.value
        val candidateAreas = _microAreas.value.ifEmpty { initialMicroAreas }
        val targetFav = candidateAreas.firstOrNull { it.id == areaId && profile.favoriteAreaIds.contains(it.id) }
            ?: candidateAreas.firstOrNull { profile.favoriteAreaIds.contains(it.id) }
            ?: candidateAreas.first()

        if (!profile.favoriteAreaIds.contains(targetFav.id)) {
            toggleFavorite(targetFav.id)
        }
        toggleSurroundingDecongestionAlerts(true, context)

        // Ensure surrounding areas reflect decongested (higher availability) conditions
        val updatedIds = candidateAreas
            .filter { cand ->
                cand.id != targetFav.id &&
                    ParkingNotificationService.calculateDistanceMeters(
                        targetFav.latitude, targetFav.longitude, cand.latitude, cand.longitude
                    ) <= 850
            }
            .map { it.id }
            .toSet()
            .ifEmpty { candidateAreas.filter { it.id != targetFav.id }.take(2).map { it.id }.toSet() }

        _microAreas.update { list ->
            list.map { area ->
                if (updatedIds.contains(area.id)) {
                    area.copy(baselineAvailability = area.baselineAvailability.coerceAtLeast(72))
                } else area
            }
        }

        // Seed high previous congestion so decongestion transition is recorded cleanly
        UserPreferencesManager.setLastSurroundingCongestion(context, targetFav.id, 78)
        UserPreferencesManager.setLastSurroundingNotifiedEpochMs(context, targetFav.id, 0L)

        val alerts = evaluateSurroundingDecongestionAlerts(context = context, forceNotification = true)
        return alerts.firstOrNull() ?: SurroundingZoneDecongestionAlert(
            favoriteAreaId = targetFav.id,
            favoriteAreaName = targetFav.name,
            streetName = targetFav.streetName,
            surroundingCongestionPercent = 28,
            previousCongestionPercent = 78,
            surroundingFreeSpots = 14,
            nearbyAreasEvaluated = updatedIds.size.coerceAtLeast(1),
            isZtlActive = targetFav.isInsideZtl,
            latitude = targetFav.latitude,
            longitude = targetFav.longitude,
            summary = "La zona attorno a ${targetFav.name} è ora scorrevole (28% congestione)."
        ).also {
            _latestSurroundingDecongestionAlert.value = it
            ParkingNotificationService.sendSurroundingZoneDecongestionAlert(context, it, forceNotification = true)
        }
    }

    /**
     * Records a sustainable mobility action (low-congestion parking choice, bicycle trip,
     * or public transit usage), awards Punti Eco, logs activity, and updates the global leaderboard.
     */
    fun recordEcoMobilityChoice(
        choice: EcoMobilityChoice,
        targetArea: MicroArea? = null
    ): Int {
        val candidateAreas = _microAreas.value.ifEmpty { initialMicroAreas }
        val resolvedArea = when (choice) {
            EcoMobilityChoice.LOW_CONGESTION_PARKING -> {
                targetArea?.takeIf { it.baselineAvailability >= 60 }
                    ?: candidateAreas.filter { it.baselineAvailability >= 60 }.maxByOrNull { it.baselineAvailability }
                    ?: candidateAreas.maxByOrNull { it.baselineAvailability }
                    ?: candidateAreas.first()
            }
            EcoMobilityChoice.BICYCLE, EcoMobilityChoice.PUBLIC_TRANSIT -> {
                targetArea ?: candidateAreas.first()
            }
        }

        val reward = choice.ecoPointsReward
        _userProfile.update { current ->
            val newEcoPoints = current.ecoPoints + reward
            val newPoints = current.points + reward
            val updated = current.copy(
                ecoPoints = newEcoPoints,
                points = newPoints,
                lowCongestionChoicesCount = current.lowCongestionChoicesCount + if (choice == EcoMobilityChoice.LOW_CONGESTION_PARKING) 1 else 0,
                bikeUsageCount = current.bikeUsageCount + if (choice == EcoMobilityChoice.BICYCLE) 1 else 0,
                publicTransitCount = current.publicTransitCount + if (choice == EcoMobilityChoice.PUBLIC_TRANSIT) 1 else 0,
                levelRank = computeLevelRank(newPoints)
            )
            evaluateBadges(updated)
        }

        val activityType = when (choice) {
            EcoMobilityChoice.LOW_CONGESTION_PARKING -> UserActivityType.ECO_LOW_CONGESTION_PARKING
            EcoMobilityChoice.BICYCLE -> UserActivityType.ECO_BIKE_MOBILITY
            EcoMobilityChoice.PUBLIC_TRANSIT -> UserActivityType.ECO_PUBLIC_TRANSIT
        }

        recordUserActivity(
            type = activityType,
            title = "${choice.titleIt} (+$reward Punti Eco)",
            microAreaId = resolvedArea.id,
            microAreaName = resolvedArea.name,
            streetAddress = resolvedArea.streetName,
            latitude = resolvedArea.latitude,
            longitude = resolvedArea.longitude,
            rewardPoints = reward,
            statusNotes = choice.descriptionIt,
            impactMetric = "-${choice.bonusCo2Grams} g CO₂ evitate"
        )

        updateLocalLeaderboardWithUser(_userProfile.value)
        syncUserToLeaderboard(_userProfile.value, currentUserId)
        return reward
    }

    /**
     * Persists the computed price estimate to Cloud Firestore under the user's profile.
     */
    fun savePriceEstimate(estimate: PriceEstimateResult) {
        val uid = currentUserId
        val manager = firestoreSyncManager
        if (uid != null && manager != null) {
            scope.launch {
                manager.savePriceEstimate(uid, estimate)
            }
        }
    }

    fun clearLowSpotsAlert() {
        _latestLowSpotsAlert.value = null
        FavoriteLowSpotsMonitorService.clearLatestLowSpotsAlert()
    }

    fun syncLowSpotsPreferencesToProfile(
        alertsEnabled: Boolean,
        threshold: Int = 5,
        mutedIds: Set<String>
    ) {
        _userProfile.update {
            it.copy(
                lowSpotsAlertsEnabled = alertsEnabled,
                lowSpotsAlertThreshold = threshold.coerceIn(2, 10),
                mutedLowSpotsAreaIds = mutedIds
            )
        }
    }

    fun toggleLowSpotsAlerts(enabled: Boolean, context: Context? = null) {
        context?.let { UserPreferencesManager.setLowSpotsAlertsEnabled(it, enabled) }
        _userProfile.update { it.copy(lowSpotsAlertsEnabled = enabled) }
        if (context != null) {
            if (enabled) FavoriteLowSpotsMonitorService.startMonitoring(context)
            else FavoriteLowSpotsMonitorService.stopMonitoring(context)
        }
    }

    fun toggleAreaLowSpotsAlert(areaId: String, context: Context? = null): Boolean {
        val currentlyMuted = _userProfile.value.mutedLowSpotsAreaIds.contains(areaId)
        val nowMonitored = currentlyMuted
        context?.let { UserPreferencesManager.setAreaLowSpotsMonitored(it, areaId, nowMonitored) }
        _userProfile.update { profile ->
            val updatedMuted = profile.mutedLowSpotsAreaIds.toMutableSet()
            if (nowMonitored) updatedMuted.remove(areaId) else updatedMuted.add(areaId)
            profile.copy(mutedLowSpotsAreaIds = updatedMuted)
        }
        database?.let { db ->
            scope.launch {
                try {
                    db.favoriteParkingAreaDao().setLowSpotsAlertEnabled(areaId, nowMonitored)
                } catch (_: Exception) {}
            }
        }
        return nowMonitored
    }

    fun recordFavoriteUsage(areaId: String) {
        val now = System.currentTimeMillis()
        _favoriteEntities.update { list ->
            list.map {
                if (it.areaId == areaId) it.copy(usageCount = it.usageCount + 1, lastUsedEpochMs = now)
                else it
            }
        }
        database?.let { db ->
            scope.launch {
                try {
                    db.favoriteParkingAreaDao().incrementUsage(areaId, now)
                } catch (_: Exception) {}
            }
        }
    }

    fun toggleFavoriteQuickPin(areaId: String): Boolean {
        val existing = _favoriteEntities.value.find { it.areaId == areaId }
        val newPinned = !(existing?.isPinnedQuickAccess ?: false)
        _favoriteEntities.update { list ->
            list.map {
                if (it.areaId == areaId) it.copy(isPinnedQuickAccess = newPinned)
                else it
            }
        }
        database?.let { db ->
            scope.launch {
                try {
                    db.favoriteParkingAreaDao().setPinnedQuickAccess(areaId, newPinned)
                } catch (_: Exception) {}
            }
        }
        val uid = currentUserId
        val area = _microAreas.value.find { it.id == areaId } ?: existing?.toMicroArea()
        if (uid != null && area != null) {
            val prof = _userProfile.value
            scope.launch {
                firestoreSyncManager?.syncFavorite(
                    userId = uid,
                    area = area,
                    isFavorite = true,
                    alertThresholdPercent = prof.favoriteAvailabilityAlertThreshold,
                    alertsEnabled = prof.favoriteAvailabilityAlertsEnabled,
                    isPinnedQuickAccess = newPinned
                )
            }
        }
        return newPinned
    }

    fun evaluateLowSpotsAlertsNow(
        context: Context? = null,
        forceNotification: Boolean = false
    ): List<FavoriteLowSpotsAlert> {
        val profile = _userProfile.value
        if (!profile.notificationsEnabled || (!profile.lowSpotsAlertsEnabled && !forceNotification)) {
            return emptyList()
        }
        val threshold = profile.lowSpotsAlertThreshold.coerceIn(2, 10)
        val candidateAreas = _microAreas.value.ifEmpty { initialMicroAreas }
        val favoriteAreas = candidateAreas.filter { profile.favoriteAreaIds.contains(it.id) }
        val signals = _activeSignals.value
        val now = System.currentTimeMillis()
        val alerts = mutableListOf<FavoriteLowSpotsAlert>()

        for (area in favoriteAreas) {
            if (profile.mutedLowSpotsAreaIds.contains(area.id) && !forceNotification) continue
            val spots = FavoriteParkingWidgetUpdater.estimateDirectFreeSpots(area, signals, now)
            if (spots < threshold) {
                val wasBelow = context?.let { UserPreferencesManager.getWasBelowLowSpotsThreshold(it, area.id) } ?: false
                val shouldNotify = forceNotification || !wasBelow
                if (shouldNotify) {
                    val alert = FavoriteLowSpotsAlert(
                        areaId = area.id,
                        areaName = area.name,
                        streetName = area.streetName,
                        remainingSpots = spots,
                        threshold = threshold,
                        availabilityPercent = area.baselineAvailability,
                        isZtlActive = area.isInsideZtl || area.isZtlBoundary,
                        ztlZoneName = area.ztlZoneName.takeIf { area.isInsideZtl || area.isZtlBoundary },
                        blueLineTariff = area.blueLineTariff,
                        latitude = area.latitude,
                        longitude = area.longitude,
                        timestampEpochMs = now
                    )
                    alerts.add(alert)
                    _latestLowSpotsAlert.value = alert
                    FavoriteLowSpotsMonitorService.publishInAppLowSpotsAlert(alert)
                    if (context != null) {
                        ParkingNotificationService.sendFavoriteLowSpotsAlert(
                            context = context,
                            alert = alert,
                            forceNotification = forceNotification
                        )
                        UserPreferencesManager.setWasBelowLowSpotsThreshold(context, area.id, true)
                        UserPreferencesManager.setLastLowSpotsNotifiedEpochMs(context, area.id, now)
                    }
                }
            } else if (context != null) {
                UserPreferencesManager.setWasBelowLowSpotsThreshold(context, area.id, false)
            }
        }
        return alerts
    }

    fun simulateFavoriteLowSpotsAlert(
        areaId: String? = null,
        context: Context
    ): FavoriteLowSpotsAlert {
        val profile = _userProfile.value
        val candidateAreas = _microAreas.value.ifEmpty { initialMicroAreas }
        val target = candidateAreas.firstOrNull { it.id == areaId }
            ?: candidateAreas.firstOrNull { profile.favoriteAreaIds.contains(it.id) }
            ?: candidateAreas.first()

        if (!profile.favoriteAreaIds.contains(target.id)) {
            toggleFavorite(target.id)
        }
        toggleLowSpotsAlerts(true, context)

        // Reduce baseline availability so estimated spots drop to 2 (< 5)
        val lowAvailability = 18
        _microAreas.update { list ->
            list.map { if (it.id == target.id) it.copy(baselineAvailability = lowAvailability) else it }
        }
        val updatedTarget = target.copy(baselineAvailability = lowAvailability)
        val spotsNow = FavoriteParkingWidgetUpdater.estimateDirectFreeSpots(
            updatedTarget,
            _activeSignals.value
        ).coerceIn(1, 4)

        database?.let { db ->
            scope.launch {
                try {
                    db.favoriteParkingAreaDao().updateLiveSpotCount(
                        areaId = target.id,
                        availableSpots = spotsNow,
                        baselineAvailability = lowAvailability
                    )
                } catch (_: Exception) {}
            }
        }

        UserPreferencesManager.setWasBelowLowSpotsThreshold(context, target.id, false)
        UserPreferencesManager.setLastLowSpotsNotifiedEpochMs(context, target.id, 0L)

        val alert = FavoriteLowSpotsAlert(
            areaId = updatedTarget.id,
            areaName = updatedTarget.name,
            streetName = updatedTarget.streetName,
            remainingSpots = spotsNow,
            threshold = profile.lowSpotsAlertThreshold.coerceIn(2, 10),
            availabilityPercent = lowAvailability,
            isZtlActive = updatedTarget.isInsideZtl || updatedTarget.isZtlBoundary,
            ztlZoneName = updatedTarget.ztlZoneName.takeIf { updatedTarget.isInsideZtl || updatedTarget.isZtlBoundary },
            blueLineTariff = updatedTarget.blueLineTariff,
            latitude = updatedTarget.latitude,
            longitude = updatedTarget.longitude
        )
        _latestLowSpotsAlert.value = alert
        FavoriteLowSpotsMonitorService.publishInAppLowSpotsAlert(alert)
        ParkingNotificationService.sendFavoriteLowSpotsAlert(
            context = context,
            alert = alert,
            forceNotification = true
        )
        return alert
    }

    fun clearNearbyFavoriteReavailableAlert() {
        _latestNearbyFavoriteReavailableAlert.value = null
        FavoriteAvailabilityWorker.clearLatestNearbyFavoriteReavailableAlert()
    }

    /**
     * Evaluates favorite parking areas within [radiusMeters] of the user's real-time geolocation
     * [userLocation] and emits a local notification + in-app alert when any nearby favorite
     * transitions from full/unavailable (<= 25% or <= 1 spot) back to available (>= 30% & >= 2 spots).
     */
    fun evaluateNearbyFavoriteReavailableNow(
        userLocation: LatLng?,
        context: Context? = null,
        radiusMeters: Int = 1500,
        forceNotification: Boolean = false
    ): List<NearbyFavoriteReavailableAlert> {
        val profile = _userProfile.value
        val enabledInPrefs = context?.let { UserPreferencesManager.areNearbyFavoriteReavailableAlertsEnabled(it) } ?: true
        if (!profile.notificationsEnabled || (!enabledInPrefs && !forceNotification)) {
            return emptyList()
        }
        val effectiveUserLoc = userLocation ?: context?.let { ctx ->
            UserPreferencesManager.getLastKnownUserLocation(ctx)?.let { LatLng(it.first, it.second) }
        } ?: return emptyList()

        val effectiveRadius = context?.let { UserPreferencesManager.getNearbyFavoriteRadiusMeters(it) } ?: radiusMeters
        val candidateAreas = _microAreas.value.ifEmpty { initialMicroAreas }
        val favoriteAreas = candidateAreas.filter { profile.favoriteAreaIds.contains(it.id) }
        val signals = _activeSignals.value
        val now = System.currentTimeMillis()
        val alerts = mutableListOf<NearbyFavoriteReavailableAlert>()

        for (area in favoriteAreas) {
            val distMeters = ParkingNotificationService.calculateDistanceMeters(
                effectiveUserLoc.latitude,
                effectiveUserLoc.longitude,
                area.latitude,
                area.longitude
            )
            val currAvail = area.baselineAvailability.coerceIn(0, 100)
            val spotsNow = FavoriteParkingWidgetUpdater.estimateDirectFreeSpots(area, signals, now)
            val prevAvail = previousFavoriteAvailabilitySnapshot[area.id] ?: currAvail

            val isUnavailableNow = currAvail <= 25 || spotsNow <= 1
            val isAvailableNow = currAvail >= 30 && spotsNow >= 2
            val wasUnavailableMem = previousUnavailableFavoriteIds.contains(area.id)
            val wasUnavailablePref = context?.let { UserPreferencesManager.getWasFavoriteUnavailable(it, area.id) } ?: false

            if (isUnavailableNow) {
                previousUnavailableFavoriteIds.add(area.id)
                context?.let { UserPreferencesManager.setWasFavoriteUnavailable(it, area.id, true) }
            } else if (distMeters <= effectiveRadius && isAvailableNow && (wasUnavailableMem || wasUnavailablePref || forceNotification)) {
                val prevDisplay = if (prevAvail <= 25) prevAvail else 15
                val alert = NearbyFavoriteReavailableAlert(
                    areaId = area.id,
                    areaName = area.name,
                    streetName = area.streetName,
                    distanceFromUserMeters = distMeters,
                    previousAvailability = prevDisplay,
                    currentAvailability = currAvail,
                    availableSpots = spotsNow,
                    blueLineTariff = area.blueLineTariff,
                    isZtlActive = area.isInsideZtl || area.isZtlBoundary,
                    ztlZoneName = area.ztlZoneName.takeIf { area.isInsideZtl || area.isZtlBoundary },
                    latitude = area.latitude,
                    longitude = area.longitude,
                    timestampEpochMs = now
                )
                alerts.add(alert)
                _latestNearbyFavoriteReavailableAlert.value = alert
                previousUnavailableFavoriteIds.remove(area.id)
                if (context != null) {
                    ParkingNotificationService.sendNearbyFavoriteReavailableAlert(
                        context = context,
                        alert = alert,
                        forceNotification = forceNotification
                    )
                    UserPreferencesManager.setWasFavoriteUnavailable(context, area.id, false)
                    UserPreferencesManager.setLastNearbyReavailableNotifiedMs(context, area.id, now)
                }
            }
            previousFavoriteAvailabilitySnapshot[area.id] = currAvail
        }
        return alerts
    }

    fun simulateNearbyFavoriteReavailableAlert(
        userLocation: LatLng?,
        context: Context? = null
    ): NearbyFavoriteReavailableAlert {
        val profile = _userProfile.value
        val candidateAreas = _microAreas.value.ifEmpty { initialMicroAreas }
        val refLoc = userLocation ?: _selectedCity.value.center
        val target = candidateAreas.firstOrNull { profile.favoriteAreaIds.contains(it.id) }
            ?: candidateAreas.minByOrNull {
                ParkingNotificationService.calculateDistanceMeters(refLoc.latitude, refLoc.longitude, it.latitude, it.longitude)
            }
            ?: candidateAreas.first()

        if (!profile.favoriteAreaIds.contains(target.id)) {
            toggleFavorite(target.id)
        }
        previousUnavailableFavoriteIds.add(target.id)
        previousFavoriteAvailabilitySnapshot[target.id] = 15
        context?.let {
            UserPreferencesManager.setLastKnownUserLocation(it, refLoc.latitude, refLoc.longitude)
            UserPreferencesManager.setWasFavoriteUnavailable(it, target.id, true)
        }

        val recoveredAvail = 68
        _microAreas.update { list ->
            list.map { if (it.id == target.id) it.copy(baselineAvailability = recoveredAvail) else it }
        }
        val dist = ParkingNotificationService.calculateDistanceMeters(
            refLoc.latitude,
            refLoc.longitude,
            target.latitude,
            target.longitude
        ).coerceAtMost(950)
        val updatedArea = target.copy(baselineAvailability = recoveredAvail)
        val spotsNow = FavoriteParkingWidgetUpdater.estimateDirectFreeSpots(updatedArea, _activeSignals.value)
            .coerceAtLeast(4)

        val alert = NearbyFavoriteReavailableAlert(
            areaId = updatedArea.id,
            areaName = updatedArea.name,
            streetName = updatedArea.streetName,
            distanceFromUserMeters = dist,
            previousAvailability = 15,
            currentAvailability = recoveredAvail,
            availableSpots = spotsNow,
            blueLineTariff = updatedArea.blueLineTariff,
            isZtlActive = updatedArea.isInsideZtl || updatedArea.isZtlBoundary,
            ztlZoneName = updatedArea.ztlZoneName.takeIf { updatedArea.isInsideZtl || updatedArea.isZtlBoundary },
            latitude = updatedArea.latitude,
            longitude = updatedArea.longitude
        )
        _latestNearbyFavoriteReavailableAlert.value = alert
        if (context != null) {
            ParkingNotificationService.sendNearbyFavoriteReavailableAlert(
                context = context,
                alert = alert,
                forceNotification = true
            )
            UserPreferencesManager.setWasFavoriteUnavailable(context, updatedArea.id, false)
            UserPreferencesManager.setLastNearbyReavailableNotifiedMs(context, updatedArea.id, System.currentTimeMillis())
        }
        return alert
    }

    fun upsertSharedMicroArea(area: MicroArea) {
        _microAreas.update { existing ->
            val index = existing.indexOfFirst { it.id == area.id }
            if (index >= 0) {
                existing.toMutableList().apply { set(index, area) }
            } else {
                listOf(area) + existing
            }
        }
    }
}

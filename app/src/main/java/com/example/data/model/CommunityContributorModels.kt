package com.example.data.model

/**
 * ContributorLevel defines the progressive tiers in the Community Contributor badge system.
 * Tiers are awarded strictly based on real-time parking availability report frequency (minReports)
 * and verified community accuracy (minAccuracy).
 */
enum class ContributorLevel(
    val id: String,
    val titleIt: String,
    val titleEn: String,
    val minReports: Int,
    val minAccuracy: Int,
    val colorHex: Long,
    val badgeIconEmoji: String,
    val rankNumber: Int,
    val shortTag: String
) {
    NEWBIE(
        id = "newbie",
        titleIt = "Nuovo Segnalatore",
        titleEn = "New Contributor",
        minReports = 0,
        minAccuracy = 0,
        colorHex = 0xFF78909C,
        badgeIconEmoji = "🌱",
        rankNumber = 1,
        shortTag = "Newbie"
    ),
    BRONZE(
        id = "bronze",
        titleIt = "Community Contributor • Bronzo",
        titleEn = "Bronze Contributor",
        minReports = 1,
        minAccuracy = 65,
        colorHex = 0xFFCD7F32,
        badgeIconEmoji = "🥉",
        rankNumber = 2,
        shortTag = "Bronzo"
    ),
    SILVER(
        id = "silver",
        titleIt = "Community Contributor • Argento",
        titleEn = "Silver Contributor",
        minReports = 5,
        minAccuracy = 80,
        colorHex = 0xFFC0C0C0,
        badgeIconEmoji = "🥈",
        rankNumber = 3,
        shortTag = "Argento"
    ),
    GOLD(
        id = "gold",
        titleIt = "Community Contributor • Oro",
        titleEn = "Gold Contributor",
        minReports = 15,
        minAccuracy = 90,
        colorHex = 0xFFFFD700,
        badgeIconEmoji = "🥇",
        rankNumber = 4,
        shortTag = "Oro"
    ),
    PLATINUM(
        id = "platinum",
        titleIt = "Community Contributor • Platino",
        titleEn = "Platinum Contributor",
        minReports = 30,
        minAccuracy = 95,
        colorHex = 0xFFE0E0E0,
        badgeIconEmoji = "💎",
        rankNumber = 5,
        shortTag = "Platino"
    ),
    DIAMOND(
        id = "diamond",
        titleIt = "Community Contributor • Diamante",
        titleEn = "Diamond Contributor",
        minReports = 50,
        minAccuracy = 98,
        colorHex = 0xFF00E5FF,
        badgeIconEmoji = "👑",
        rankNumber = 6,
        shortTag = "Diamante"
    )
}

data class UserRankBadgeInfo(
    val levelNumber: Int,
    val titleIt: String,
    val titleEn: String,
    val badgeEmoji: String,
    val colorHex: Long,
    val virtualPoints: Int,
    val nextLevelPoints: Int?,
    val pointsToNextRank: Int,
    val progressFraction: Float
) {
    val shortBadgeLabel: String get() = "Rank Liv. $levelNumber"

    companion object {
        fun fromPoints(virtualPoints: Int): UserRankBadgeInfo {
            val safePoints = virtualPoints.coerceAtLeast(0)
            return when {
                safePoints >= 800 -> UserRankBadgeInfo(
                    levelNumber = 5,
                    titleIt = "Master della Mobilità",
                    titleEn = "Mobility Master",
                    badgeEmoji = "👑",
                    colorHex = 0xFF00E5FF,
                    virtualPoints = safePoints,
                    nextLevelPoints = null,
                    pointsToNextRank = 0,
                    progressFraction = 1f
                )
                safePoints >= 500 -> UserRankBadgeInfo(
                    levelNumber = 4,
                    titleIt = "Pilota Élite",
                    titleEn = "Elite Driver",
                    badgeEmoji = "🏆",
                    colorHex = 0xFFFFD700,
                    virtualPoints = safePoints,
                    nextLevelPoints = 800,
                    pointsToNextRank = 800 - safePoints,
                    progressFraction = ((safePoints - 500f) / 300f).coerceIn(0f, 1f)
                )
                safePoints >= 300 -> UserRankBadgeInfo(
                    levelNumber = 3,
                    titleIt = "Guida Esperta",
                    titleEn = "Expert Guide",
                    badgeEmoji = "⭐",
                    colorHex = 0xFFFFB300,
                    virtualPoints = safePoints,
                    nextLevelPoints = 500,
                    pointsToNextRank = 500 - safePoints,
                    progressFraction = ((safePoints - 300f) / 200f).coerceIn(0f, 1f)
                )
                safePoints >= 150 -> UserRankBadgeInfo(
                    levelNumber = 2,
                    titleIt = "Navigatore Urbano",
                    titleEn = "Urban Navigator",
                    badgeEmoji = "🧭",
                    colorHex = 0xFF00E676,
                    virtualPoints = safePoints,
                    nextLevelPoints = 300,
                    pointsToNextRank = 300 - safePoints,
                    progressFraction = ((safePoints - 150f) / 150f).coerceIn(0f, 1f)
                )
                else -> UserRankBadgeInfo(
                    levelNumber = 1,
                    titleIt = "Esploratore Urbano",
                    titleEn = "Urban Explorer",
                    badgeEmoji = "🛡️",
                    colorHex = 0xFF64B5F6,
                    virtualPoints = safePoints,
                    nextLevelPoints = 150,
                    pointsToNextRank = 150 - safePoints,
                    progressFraction = (safePoints / 150f).coerceIn(0f, 1f)
                )
            }
        }
    }
}

/**
 * CommunityContributorStatus represents the current evaluated contributor badge status of a user,
 * with real-time metrics, digital status icon attributes, unlocked perks, and next level progress.
 */
data class CommunityContributorStatus(
    val level: ContributorLevel,
    val reportsSharedCount: Int,
    val occupancyUpdatesCount: Int = 0,
    val accuracyPercent: Int,
    val nextLevel: ContributorLevel?,
    val reportsNeededForNext: Int,
    val accuracyNeededForNext: Int,
    val progressToNextFraction: Float,
    val perks: List<String>
) {
    val isMaxTier: Boolean get() = nextLevel == null
    val badgeColorHex: Long get() = level.colorHex
    val badgeEmoji: String get() = level.badgeIconEmoji
    val title: String get() = level.titleIt

    companion object {
        fun calculate(
            reportsShared: Int,
            karmaScore: Int,
            occupancyUpdates: Int = 0
        ): CommunityContributorStatus {
            val safeAccuracy = karmaScore.coerceIn(0, 100)
            val safeOccupancyUpdates = occupancyUpdates.coerceAtLeast(0)
            val safeReports = (reportsShared.coerceAtLeast(0) + safeOccupancyUpdates)

            // Determine highest qualified level based on BOTH frequency and accuracy
            val qualifiedLevel = when {
                safeReports >= ContributorLevel.DIAMOND.minReports && safeAccuracy >= ContributorLevel.DIAMOND.minAccuracy -> ContributorLevel.DIAMOND
                safeReports >= ContributorLevel.PLATINUM.minReports && safeAccuracy >= ContributorLevel.PLATINUM.minAccuracy -> ContributorLevel.PLATINUM
                safeReports >= ContributorLevel.GOLD.minReports && safeAccuracy >= ContributorLevel.GOLD.minAccuracy -> ContributorLevel.GOLD
                safeReports >= ContributorLevel.SILVER.minReports && safeAccuracy >= ContributorLevel.SILVER.minAccuracy -> ContributorLevel.SILVER
                safeReports >= ContributorLevel.BRONZE.minReports && safeAccuracy >= ContributorLevel.BRONZE.minAccuracy -> ContributorLevel.BRONZE
                else -> ContributorLevel.NEWBIE
            }

            val nextLevel = when (qualifiedLevel) {
                ContributorLevel.NEWBIE -> ContributorLevel.BRONZE
                ContributorLevel.BRONZE -> ContributorLevel.SILVER
                ContributorLevel.SILVER -> ContributorLevel.GOLD
                ContributorLevel.GOLD -> ContributorLevel.PLATINUM
                ContributorLevel.PLATINUM -> ContributorLevel.DIAMOND
                ContributorLevel.DIAMOND -> null
            }

            val reportsNeeded = if (nextLevel != null) {
                (nextLevel.minReports - safeReports).coerceAtLeast(0)
            } else 0

            val accuracyNeeded = if (nextLevel != null) {
                (nextLevel.minAccuracy - safeAccuracy).coerceAtLeast(0)
            } else 0

            val progressFraction = if (nextLevel != null) {
                val baseReports = qualifiedLevel.minReports
                val targetSpan = (nextLevel.minReports - baseReports).coerceAtLeast(1)
                val currentSpan = (safeReports - baseReports).coerceAtLeast(0)
                (currentSpan.toFloat() / targetSpan.toFloat()).coerceIn(0f, 1f)
            } else 1f

            val perks = getPerksForLevel(qualifiedLevel)

            return CommunityContributorStatus(
                level = qualifiedLevel,
                reportsSharedCount = safeReports,
                occupancyUpdatesCount = safeOccupancyUpdates,
                accuracyPercent = safeAccuracy,
                nextLevel = nextLevel,
                reportsNeededForNext = reportsNeeded,
                accuracyNeededForNext = accuracyNeeded,
                progressToNextFraction = progressFraction,
                perks = perks
            )
        }

        private fun getPerksForLevel(level: ContributorLevel): List<String> {
            return when (level) {
                ContributorLevel.NEWBIE -> listOf(
                    "Segnalazione stalli liberi & aggiornamento occupazione di base",
                    "Ricezione allerte tattili di zona monitorata"
                )
                ContributorLevel.BRONZE -> listOf(
                    "Icona stato digitale Bronzo sul profilo",
                    "Affidabilità verificata nella community (+10 pt bonus)",
                    "Notifiche tattili intelligenti per zone ad alta densità AI"
                )
                ContributorLevel.SILVER -> listOf(
                    "Icona stato digitale Argento con alone metallico",
                    "Priorità di broadcasting delle segnalazioni ai guidatori",
                    "Moltiplicatore Punti Karma x1.15",
                    "Accesso al radar predittivo alta densità"
                )
                ContributorLevel.GOLD -> listOf(
                    "Icona stato digitale Oro con corona civica",
                    "Badge guidatore verificato visibile sulla mappa globale",
                    "Moltiplicatore Punti Karma x1.25",
                    "Validazione istantanea senza attesa quorum"
                )
                ContributorLevel.PLATINUM -> listOf(
                    "Icona Platino con diamante olografico",
                    "Top 5% Contributor status mondiale",
                    "Accesso prioritario telecamere pubbliche CCTV & Vision AI",
                    "Moltiplicatore Punti Karma x1.40"
                )
                ContributorLevel.DIAMOND -> listOf(
                    "Icona Diamante Leggendario con corona radiosa",
                    "Paladino Supremo della Community della Mobilità",
                    "Tutti i vantaggi massimi sbloccati & Moltiplicatore Punti x1.50",
                    "Canale diretto per feedback prioritario e calibrazione sensori AI"
                )
            }
        }
    }
}

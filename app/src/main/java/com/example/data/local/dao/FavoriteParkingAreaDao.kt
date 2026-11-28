package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.FavoriteParkingAreaEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteParkingAreaDao {
    @Query("SELECT * FROM favorite_parking_areas ORDER BY isPinnedQuickAccess DESC, usageCount DESC, lastUsedEpochMs DESC, savedAtEpochMs DESC")
    fun getAllFavorites(): Flow<List<FavoriteParkingAreaEntity>>

    @Query("SELECT * FROM favorite_parking_areas ORDER BY isPinnedQuickAccess DESC, usageCount DESC, lastUsedEpochMs DESC")
    fun getFavoritesForQuickAccess(): Flow<List<FavoriteParkingAreaEntity>>

    @Query("SELECT * FROM favorite_parking_areas ORDER BY isPinnedQuickAccess DESC, usageCount DESC, lastUsedEpochMs DESC")
    suspend fun getFavoritesForQuickAccessSnapshot(): List<FavoriteParkingAreaEntity>

    @Query("SELECT * FROM favorite_parking_areas WHERE areaId = :areaId LIMIT 1")
    suspend fun getFavoriteById(areaId: String): FavoriteParkingAreaEntity?

    @Query("SELECT areaId FROM favorite_parking_areas ORDER BY isPinnedQuickAccess DESC, usageCount DESC, lastUsedEpochMs DESC")
    fun getAllFavoriteAreaIds(): Flow<List<String>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_parking_areas WHERE areaId = :areaId)")
    fun isFavorite(areaId: String): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(favorite: FavoriteParkingAreaEntity)

    @Query("UPDATE favorite_parking_areas SET usageCount = usageCount + 1, lastUsedEpochMs = :timestampMs WHERE areaId = :areaId")
    suspend fun incrementUsage(areaId: String, timestampMs: Long = System.currentTimeMillis())

    @Query("UPDATE favorite_parking_areas SET isPinnedQuickAccess = :pinned WHERE areaId = :areaId")
    suspend fun setPinnedQuickAccess(areaId: String, pinned: Boolean)

    @Query("UPDATE favorite_parking_areas SET lowSpotsAlertEnabled = :enabled WHERE areaId = :areaId")
    suspend fun setLowSpotsAlertEnabled(areaId: String, enabled: Boolean)

    @Query("UPDATE favorite_parking_areas SET quickCategory = :category WHERE areaId = :areaId")
    suspend fun updateQuickCategory(areaId: String, category: String)

    @Query("UPDATE favorite_parking_areas SET availableSpots = :availableSpots, baselineAvailability = :baselineAvailability WHERE areaId = :areaId")
    suspend fun updateLiveSpotCount(areaId: String, availableSpots: Int, baselineAvailability: Int)

    @Query("DELETE FROM favorite_parking_areas WHERE areaId = :areaId")
    suspend fun deleteFavoriteById(areaId: String)

    @Query("DELETE FROM favorite_parking_areas")
    suspend fun clearAll()
}

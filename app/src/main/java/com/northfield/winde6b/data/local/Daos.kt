package com.northfield.winde6b.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface AircraftProfileDao {
    @Query("SELECT * FROM aircraft_profiles ORDER BY isDefault DESC, updatedAtEpochMs DESC")
    fun observeAll(): Flow<List<AircraftProfileEntity>>

    @Query("SELECT * FROM aircraft_profiles ORDER BY isDefault DESC, updatedAtEpochMs DESC")
    suspend fun getAll(): List<AircraftProfileEntity>

    @Upsert
    suspend fun upsert(profile: AircraftProfileEntity)

    @Upsert
    suspend fun upsertAll(profiles: List<AircraftProfileEntity>)

    @Query("DELETE FROM aircraft_profiles WHERE id = :id AND isDefault = 0")
    suspend fun deleteCustomById(id: String)
}

@Dao
interface NavlogLegDao {
    @Query("SELECT * FROM navlog_legs ORDER BY legOrder ASC, updatedAtEpochMs ASC")
    fun observeAll(): Flow<List<NavlogLegEntity>>

    @Query("SELECT * FROM navlog_legs ORDER BY legOrder ASC, updatedAtEpochMs ASC")
    suspend fun getAll(): List<NavlogLegEntity>

    @Upsert
    suspend fun upsert(leg: NavlogLegEntity)

    @Upsert
    suspend fun upsertAll(legs: List<NavlogLegEntity>)

    @Query("DELETE FROM navlog_legs WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM navlog_legs")
    suspend fun clearAll()
}

@Dao
interface DecodedMetarDao {
    @Query("SELECT * FROM decoded_metars ORDER BY decodedAtEpochMs DESC LIMIT 20")
    fun observeRecent(): Flow<List<DecodedMetarEntity>>

    @Query("SELECT * FROM decoded_metars ORDER BY decodedAtEpochMs DESC LIMIT 20")
    suspend fun getRecent(): List<DecodedMetarEntity>

    @Upsert
    suspend fun upsert(metar: DecodedMetarEntity)

    @Query("DELETE FROM decoded_metars WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface AiBriefingDao {
    @Query("SELECT * FROM ai_briefings ORDER BY createdAtEpochMs DESC LIMIT 15")
    fun observeRecent(): Flow<List<AiBriefingEntity>>

    @Query("SELECT * FROM ai_briefings ORDER BY createdAtEpochMs DESC LIMIT 15")
    suspend fun getRecent(): List<AiBriefingEntity>

    @Upsert
    suspend fun upsert(briefing: AiBriefingEntity)
}

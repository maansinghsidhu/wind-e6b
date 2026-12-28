package com.northfield.winde6b.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "aircraft_profiles")
data class AircraftProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val tailNumber: String,
    val cruiseTasKt: Double,
    val fuelBurnGph: Double,
    val climbRateFpm: Int,
    val maxCrosswindKt: Int,
    val emptyWeightLbs: Int,
    val maxGrossWeightLbs: Int,
    val isDefault: Boolean = false,
    val updatedAtEpochMs: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(tableName = "navlog_legs")
data class NavlogLegEntity(
    @PrimaryKey val id: String,
    val planName: String,
    val legOrder: Int,
    val fromIdent: String,
    val toIdent: String,
    val trueCourseDeg: Double,
    val distanceNm: Double,
    val tasKt: Double,
    val windDirDeg: Double,
    val windSpeedKt: Double,
    val magVarDeg: Double,
    val fuelBurnGph: Double,
    val altitudeFt: Int,
    val oatCelsius: Double,
    val updatedAtEpochMs: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(tableName = "decoded_metars")
data class DecodedMetarEntity(
    @PrimaryKey val id: String,
    val stationId: String,
    val rawText: String,
    val flightCategory: String,
    val windSummary: String,
    val altimeterInHg: Double,
    val tempCelsius: Int?,
    val dewpointCelsius: Int?,
    val densityAltitudeFt: Int?,
    val decodedAtEpochMs: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(tableName = "ai_briefings")
data class AiBriefingEntity(
    @PrimaryKey val id: String,
    val routeSummary: String,
    val metarInput: String,
    val riskLevel: String,
    val icingRisk: String,
    val crosswindRisk: String,
    val oralQuestionsJson: String,
    val summaryText: String,
    val sourceLabel: String,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
)

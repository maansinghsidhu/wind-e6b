package com.northfield.winde6b.di

import android.content.Context
import com.northfield.winde6b.data.ai.PreFlightAiBriefingService
import com.northfield.winde6b.data.billing.PlayBillingEntitlementRepository
import com.northfield.winde6b.data.local.AircraftProfileEntity
import com.northfield.winde6b.data.local.UserPreferencesRepository
import com.northfield.winde6b.data.local.WindE6BDatabase
import com.northfield.winde6b.data.sync.CloudSyncRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val initScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: WindE6BDatabase = WindE6BDatabase.getInstance(appContext)
    val preferencesRepository = UserPreferencesRepository(appContext)
    val billingRepository = PlayBillingEntitlementRepository(appContext, preferencesRepository)
    val aiBriefingService = PreFlightAiBriefingService(appContext)
    val cloudSyncRepository = CloudSyncRepository(
        context = appContext,
        aircraftDao = database.aircraftProfileDao(),
        navlogDao = database.navlogLegDao(),
        metarDao = database.decodedMetarDao(),
    )

    init {
        initScope.launch {
            seedDefaultsIfNeeded()
        }
    }

    private suspend fun seedDefaultsIfNeeded() {
        val profiles = database.aircraftProfileDao().getAll()
        if (profiles.isEmpty()) {
            database.aircraftProfileDao().upsertAll(
                listOf(
                    AircraftProfileEntity(
                        id = "default-c172s",
                        name = "Cessna 172S Skyhawk",
                        tailNumber = "N172SP",
                        cruiseTasKt = 115.0,
                        fuelBurnGph = 9.2,
                        climbRateFpm = 730,
                        maxCrosswindKt = 15,
                        emptyWeightLbs = 1680,
                        maxGrossWeightLbs = 2550,
                        isDefault = true,
                    ),
                    AircraftProfileEntity(
                        id = "preset-pa28-181",
                        name = "Piper Archer III (PA-28)",
                        tailNumber = "N281PA",
                        cruiseTasKt = 122.0,
                        fuelBurnGph = 10.5,
                        climbRateFpm = 667,
                        maxCrosswindKt = 17,
                        emptyWeightLbs = 1690,
                        maxGrossWeightLbs = 2550,
                        isDefault = false,
                    ),
                    AircraftProfileEntity(
                        id = "preset-sr22",
                        name = "Cirrus SR22 G6",
                        tailNumber = "N220SR",
                        cruiseTasKt = 178.0,
                        fuelBurnGph = 16.5,
                        climbRateFpm = 1270,
                        maxCrosswindKt = 21,
                        emptyWeightLbs = 2360,
                        maxGrossWeightLbs = 3600,
                        isDefault = false,
                    ),
                ),
            )
        }
    }
}

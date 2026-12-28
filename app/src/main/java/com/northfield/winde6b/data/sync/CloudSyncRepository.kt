package com.northfield.winde6b.data.sync

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.northfield.winde6b.BuildConfig
import com.northfield.winde6b.data.local.AircraftProfileDao
import com.northfield.winde6b.data.local.AircraftProfileEntity
import com.northfield.winde6b.data.local.DecodedMetarDao
import com.northfield.winde6b.data.local.NavlogLegDao
import com.northfield.winde6b.data.local.NavlogLegEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

data class SyncStatusState(
    val firebaseAvailable: Boolean = false,
    val signedInEmail: String? = null,
    val signedInUid: String? = null,
    val isSyncing: Boolean = false,
    val lastSyncLabel: String = "Local Only",
    val errorMessage: String? = null,
)

class CloudSyncRepository(
    private val context: Context,
    private val aircraftDao: AircraftProfileDao,
    private val navlogDao: NavlogLegDao,
    private val metarDao: DecodedMetarDao,
) {
    private val appContext = context.applicationContext
    private val _state = MutableStateFlow(SyncStatusState())
    val state: StateFlow<SyncStatusState> = _state.asStateFlow()

    fun refreshAuthState() {
        val available = runCatching { FirebaseApp.getApps(appContext).isNotEmpty() }.getOrDefault(false)
        if (!available) {
            _state.value = SyncStatusState(
                firebaseAvailable = false,
                lastSyncLabel = "Offline / Preview Mode",
            )
            return
        }
        val auth = runCatching {
            FirebaseAuth.getInstance().apply { setTenantId(BuildConfig.FIREBASE_TENANT_ID) }
        }.getOrNull()
        val user = auth?.currentUser
        _state.value = _state.value.copy(
            firebaseAvailable = true,
            signedInEmail = user?.email ?: user?.displayName,
            signedInUid = user?.uid,
            lastSyncLabel = if (user != null) "Connected (${BuildConfig.FIRESTORE_DATABASE_ID})" else "Not signed in",
        )
    }

    suspend fun signInWithGoogle(activityContext: Context): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            check(FirebaseApp.getApps(appContext).isNotEmpty()) {
                "Cloud Sync requires Play Store Google Services configuration."
            }
            val clientIdRes = appContext.resources.getIdentifier(
                "default_web_client_id",
                "string",
                appContext.packageName,
            )
            check(clientIdRes != 0) {
                "Google Sign-In client ID is not configured in this build."
            }
            val webClientId = appContext.getString(clientIdRes)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(false)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val credentialManager = CredentialManager.create(activityContext)
            val response = credentialManager.getCredential(activityContext, request)
            val googleCred = GoogleIdTokenCredential.createFrom(response.credential.data)
            val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)

            val auth = FirebaseAuth.getInstance().apply { setTenantId(BuildConfig.FIREBASE_TENANT_ID) }
            auth.signInWithCredential(firebaseCred).await()
            refreshAuthState()
            syncNow().getOrThrow()
        }.onFailure { err ->
            _state.value = _state.value.copy(errorMessage = err.message ?: "Sign-in failed")
        }
    }

    fun signOut() {
        if (runCatching { FirebaseApp.getApps(appContext).isNotEmpty() }.getOrDefault(false)) {
            runCatching {
                FirebaseAuth.getInstance().apply { setTenantId(BuildConfig.FIREBASE_TENANT_ID) }.signOut()
            }
        }
        refreshAuthState()
    }

    suspend fun syncNow(): Result<Int> = withContext(Dispatchers.IO) {
        _state.value = _state.value.copy(isSyncing = true, errorMessage = null)
        return@withContext runCatching {
            check(FirebaseApp.getApps(appContext).isNotEmpty()) {
                "Firebase is unavailable in offline build."
            }
            val auth = FirebaseAuth.getInstance().apply { setTenantId(BuildConfig.FIREBASE_TENANT_ID) }
            val uid = auth.currentUser?.uid ?: error("Sign in to sync across devices.")
            val db = FirebaseFirestore.getInstance(FirebaseApp.getInstance(), BuildConfig.FIRESTORE_DATABASE_ID)

            val profiles = aircraftDao.getAll()
            val legs = navlogDao.getAll()
            val metars = metarDao.getRecent()

            var syncedCount = 0
            profiles.forEach { profile ->
                db.collection("users").document(uid)
                    .collection("records").document("aircraft_profiles")
                    .collection("items").document(profile.id)
                    .set(
                        mapOf(
                            "id" to profile.id,
                            "name" to profile.name,
                            "tailNumber" to profile.tailNumber,
                            "cruiseTasKt" to profile.cruiseTasKt,
                            "fuelBurnGph" to profile.fuelBurnGph,
                            "climbRateFpm" to profile.climbRateFpm,
                            "maxCrosswindKt" to profile.maxCrosswindKt,
                            "emptyWeightLbs" to profile.emptyWeightLbs,
                            "maxGrossWeightLbs" to profile.maxGrossWeightLbs,
                            "isDefault" to profile.isDefault,
                            "updatedAtEpochMs" to profile.updatedAtEpochMs,
                        ),
                        SetOptions.merge(),
                    ).await()
                syncedCount++
            }

            legs.forEach { leg ->
                db.collection("users").document(uid)
                    .collection("records").document("navlog_legs")
                    .collection("items").document(leg.id)
                    .set(
                        mapOf(
                            "id" to leg.id,
                            "planName" to leg.planName,
                            "legOrder" to leg.legOrder,
                            "fromIdent" to leg.fromIdent,
                            "toIdent" to leg.toIdent,
                            "trueCourseDeg" to leg.trueCourseDeg,
                            "distanceNm" to leg.distanceNm,
                            "tasKt" to leg.tasKt,
                            "windDirDeg" to leg.windDirDeg,
                            "windSpeedKt" to leg.windSpeedKt,
                            "magVarDeg" to leg.magVarDeg,
                            "fuelBurnGph" to leg.fuelBurnGph,
                            "altitudeFt" to leg.altitudeFt,
                            "oatCelsius" to leg.oatCelsius,
                            "updatedAtEpochMs" to leg.updatedAtEpochMs,
                        ),
                        SetOptions.merge(),
                    ).await()
                syncedCount++
            }

            metars.take(5).forEach { metar ->
                db.collection("users").document(uid)
                    .collection("records").document("decoded_briefings")
                    .collection("items").document(metar.id)
                    .set(
                        mapOf(
                            "id" to metar.id,
                            "stationId" to metar.stationId,
                            "rawText" to metar.rawText,
                            "flightCategory" to metar.flightCategory,
                            "windSummary" to metar.windSummary,
                            "altimeterInHg" to metar.altimeterInHg,
                            "decodedAtEpochMs" to metar.decodedAtEpochMs,
                        ),
                        SetOptions.merge(),
                    ).await()
            }

            // Pull remote legs & profiles created on other devices
            val remoteProfiles = db.collection("users").document(uid)
                .collection("records").document("aircraft_profiles")
                .collection("items").get().await()
            val pulledProfiles = remoteProfiles.documents.mapNotNull { doc ->
                val name = doc.getString("name") ?: return@mapNotNull null
                AircraftProfileEntity(
                    id = doc.id,
                    name = name,
                    tailNumber = doc.getString("tailNumber") ?: "N172SP",
                    cruiseTasKt = doc.getDouble("cruiseTasKt") ?: 115.0,
                    fuelBurnGph = doc.getDouble("fuelBurnGph") ?: 9.2,
                    climbRateFpm = (doc.getLong("climbRateFpm") ?: 700L).toInt(),
                    maxCrosswindKt = (doc.getLong("maxCrosswindKt") ?: 15L).toInt(),
                    emptyWeightLbs = (doc.getLong("emptyWeightLbs") ?: 1680L).toInt(),
                    maxGrossWeightLbs = (doc.getLong("maxGrossWeightLbs") ?: 2550L).toInt(),
                    isDefault = doc.getBoolean("isDefault") ?: false,
                    updatedAtEpochMs = doc.getLong("updatedAtEpochMs") ?: System.currentTimeMillis(),
                )
            }
            if (pulledProfiles.isNotEmpty()) {
                aircraftDao.upsertAll(pulledProfiles)
            }

            val remoteLegs = db.collection("users").document(uid)
                .collection("records").document("navlog_legs")
                .collection("items").get().await()
            val pulledLegs = remoteLegs.documents.mapNotNull { doc ->
                val from = doc.getString("fromIdent") ?: return@mapNotNull null
                val to = doc.getString("toIdent") ?: return@mapNotNull null
                NavlogLegEntity(
                    id = doc.id,
                    planName = doc.getString("planName") ?: "XC Plan",
                    legOrder = (doc.getLong("legOrder") ?: 1L).toInt(),
                    fromIdent = from,
                    toIdent = to,
                    trueCourseDeg = doc.getDouble("trueCourseDeg") ?: 90.0,
                    distanceNm = doc.getDouble("distanceNm") ?: 50.0,
                    tasKt = doc.getDouble("tasKt") ?: 115.0,
                    windDirDeg = doc.getDouble("windDirDeg") ?: 270.0,
                    windSpeedKt = doc.getDouble("windSpeedKt") ?: 15.0,
                    magVarDeg = doc.getDouble("magVarDeg") ?: 0.0,
                    fuelBurnGph = doc.getDouble("fuelBurnGph") ?: 9.0,
                    altitudeFt = (doc.getLong("altitudeFt") ?: 5500L).toInt(),
                    oatCelsius = doc.getDouble("oatCelsius") ?: 10.0,
                    updatedAtEpochMs = doc.getLong("updatedAtEpochMs") ?: System.currentTimeMillis(),
                )
            }
            if (pulledLegs.isNotEmpty()) {
                navlogDao.upsertAll(pulledLegs)
            }

            _state.value = _state.value.copy(
                isSyncing = false,
                lastSyncLabel = "Synced $syncedCount items",
                errorMessage = null,
            )
            syncedCount
        }.onFailure { err ->
            _state.value = _state.value.copy(
                isSyncing = false,
                errorMessage = err.message ?: "Sync failed",
            )
        }
    }
}

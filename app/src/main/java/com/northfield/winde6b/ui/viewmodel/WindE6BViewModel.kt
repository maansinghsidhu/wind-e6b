package com.northfield.winde6b.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.northfield.winde6b.WindE6BApplication
import com.northfield.winde6b.data.ai.AiBriefingPayload
import com.northfield.winde6b.data.billing.AppTier
import com.northfield.winde6b.data.billing.EntitlementState
import com.northfield.winde6b.data.billing.ProProduct
import com.northfield.winde6b.data.export.BriefingExportManager
import com.northfield.winde6b.data.local.AiBriefingEntity
import com.northfield.winde6b.data.local.AircraftProfileEntity
import com.northfield.winde6b.data.local.DecodedMetarEntity
import com.northfield.winde6b.data.local.FuelUnit
import com.northfield.winde6b.data.local.NavlogLegEntity
import com.northfield.winde6b.data.local.PressureUnit
import com.northfield.winde6b.data.local.TemperatureUnit
import com.northfield.winde6b.data.local.ThemePreference
import com.northfield.winde6b.data.local.UserPreferences
import com.northfield.winde6b.data.local.WidgetSnapshot
import com.northfield.winde6b.data.sync.SyncStatusState
import com.northfield.winde6b.di.AppContainer
import com.northfield.winde6b.domain.AltitudePerformanceResult
import com.northfield.winde6b.domain.AviationMath
import com.northfield.winde6b.domain.CrosswindResult
import com.northfield.winde6b.domain.DecodedMetarTaf
import com.northfield.winde6b.domain.MetarTafParser
import com.northfield.winde6b.domain.WindTriangleInput
import com.northfield.winde6b.domain.WindTriangleResult
import com.northfield.winde6b.widget.WindE6BGlanceWidget
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID
import kotlin.math.roundToInt

enum class CockpitBay {
    E6B_WIND,
    CROSSWIND_DA,
    METAR_TAF,
    NAVLOG,
}

data class WindE6BUiState(
    val activeBay: CockpitBay = CockpitBay.E6B_WIND,
    val preferences: UserPreferences = UserPreferences(),
    val entitlement: EntitlementState = EntitlementState(),
    val syncStatus: SyncStatusState = SyncStatusState(),
    val aircraftProfiles: List<AircraftProfileEntity> = emptyList(),
    val activeAircraft: AircraftProfileEntity? = null,
    val navlogLegs: List<NavlogLegEntity> = emptyList(),
    val recentMetars: List<DecodedMetarEntity> = emptyList(),
    val recentBriefings: List<AiBriefingEntity> = emptyList(),
    // E6B Wind Triangle inputs & outputs
    val e6bInput: WindTriangleInput = WindTriangleInput(),
    val e6bResult: WindTriangleResult = AviationMath.solveWindTriangle(WindTriangleInput()),
    val fromWaypoint: String = "KOSH",
    val toWaypoint: String = "KMSN",
    // Crosswind & Density Altitude inputs & outputs
    val runwayNumber: Int = 27,
    val runwayWindDirDeg: Double = 240.0,
    val runwayWindSpeedKt: Double = 16.0,
    val runwayGustKt: Double? = 22.0,
    val crosswindResult: CrosswindResult = AviationMath.computeCrosswind(27, 240.0, 16.0, 22.0),
    val fieldElevationFt: Double = 780.0,
    val altimeterInHg: Double = 29.92,
    val oatCelsius: Double = 22.0,
    val dewpointCelsius: Double? = 12.0,
    val altitudeResult: AltitudePerformanceResult = AviationMath.computeAltitudePerformance(780.0, 29.92, 22.0, 12.0),
    // METAR/TAF + AI Briefer
    val rawMetarInput: String = SAMPLE_METAR_VFR,
    val decodedMetar: DecodedMetarTaf = MetarTafParser.parse(SAMPLE_METAR_VFR),
    val aiBriefing: AiBriefingPayload? = null,
    val aiBriefingSource: String? = null,
    val isGeneratingBriefing: Boolean = false,
    val bannerMessage: String? = null,
) {
    companion object {
        const val SAMPLE_METAR_VFR =
            "METAR KOSH 181653Z 27014G21KT 10SM FEW045 SCT080 22/11 A2992 RMK AO2 SLP134"
        const val SAMPLE_METAR_IFR =
            "METAR KJFK 181751Z 06018G26KT 1 1/2SM -RA BR BKN007 OVC014 04/03 A2964 RMK AO2"
        const val SAMPLE_METAR_HIGH_DA =
            "METAR KDEN 181853Z 31020G30KT 10SM FEW090 31/M02 A2981 RMK AO2 DENSITY ALT 8400FT"
        const val SAMPLE_TAF =
            "TAF EGLL 181700Z 1818/1924 24015KT 9999 SCT035 TEMPO 1820/1902 25022G34KT 4000 SHRA BKN012"
    }
}

class WindE6BViewModel(
    application: Application,
    private val container: AppContainer,
) : AndroidViewModel(application) {

    @JvmOverloads
    constructor(application: Application) : this(
        application,
        (application as WindE6BApplication).container,
    )

    private val json = Json { ignoreUnknownKeys = true }
    private val localDraftState = MutableStateFlow(WindE6BUiState())

    val uiState: StateFlow<WindE6BUiState> = combine(
        localDraftState,
        container.preferencesRepository.preferencesFlow,
        container.billingRepository.state,
        container.cloudSyncRepository.state,
        container.database.aircraftProfileDao().observeAll(),
    ) { draft, prefs, entitlement, sync, profiles ->
        val activeAc = profiles.firstOrNull { it.id == prefs.activeAircraftId } ?: profiles.firstOrNull()
        draft.copy(
            preferences = prefs,
            entitlement = entitlement,
            syncStatus = sync,
            aircraftProfiles = profiles,
            activeAircraft = activeAc,
        )
    }.combine(container.database.navlogLegDao().observeAll()) { state, legs ->
        state.copy(navlogLegs = legs)
    }.combine(container.database.decodedMetarDao().observeRecent()) { state, metars ->
        state.copy(recentMetars = metars)
    }.combine(container.database.aiBriefingDao().observeRecent()) { state, briefings ->
        state.copy(recentBriefings = briefings)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = WindE6BUiState(),
    )

    init {
        container.billingRepository.startConnection()
        container.cloudSyncRepository.refreshAuthState()
        viewModelScope.launch {
            val prefs = container.preferencesRepository.getSnapshot()
            val restoredInput = WindTriangleInput(
                trueCourseDeg = prefs.lastTrueCourseDeg,
                trueAirspeedKt = prefs.lastTasKt,
                windDirDeg = prefs.lastWindDirDeg,
                windSpeedKt = prefs.lastWindSpeedKt,
                magneticVariationDeg = prefs.lastMagVarDeg,
            )
            localDraftState.update { state ->
                state.copy(
                    e6bInput = restoredInput,
                    e6bResult = AviationMath.solveWindTriangle(restoredInput),
                    runwayNumber = prefs.lastRunwayNumber,
                    crosswindResult = AviationMath.computeCrosswind(
                        prefs.lastRunwayNumber,
                        state.runwayWindDirDeg,
                        state.runwayWindSpeedKt,
                        state.runwayGustKt,
                    ),
                    fieldElevationFt = prefs.lastFieldElevationFt,
                    altimeterInHg = prefs.lastAltimeterInHg,
                    oatCelsius = prefs.lastOatCelsius,
                    altitudeResult = AviationMath.computeAltitudePerformance(
                        prefs.lastFieldElevationFt,
                        prefs.lastAltimeterInHg,
                        prefs.lastOatCelsius,
                        state.dewpointCelsius,
                    ),
                )
            }
        }
    }

    fun selectBay(bay: CockpitBay) {
        localDraftState.update { it.copy(activeBay = bay) }
    }

    fun updateE6BInput(
        trueCourseDeg: Double? = null,
        trueAirspeedKt: Double? = null,
        windDirDeg: Double? = null,
        windSpeedKt: Double? = null,
        magneticVariationDeg: Double? = null,
        compassDeviationDeg: Double? = null,
        distanceNm: Double? = null,
        fuelBurnGph: Double? = null,
    ) {
        localDraftState.update { state ->
            val current = state.e6bInput
            val next = current.copy(
                trueCourseDeg = trueCourseDeg ?: current.trueCourseDeg,
                trueAirspeedKt = (trueAirspeedKt ?: current.trueAirspeedKt).coerceIn(30.0, 600.0),
                windDirDeg = windDirDeg ?: current.windDirDeg,
                windSpeedKt = (windSpeedKt ?: current.windSpeedKt).coerceIn(0.0, 250.0),
                magneticVariationDeg = (magneticVariationDeg ?: current.magneticVariationDeg).coerceIn(-60.0, 60.0),
                compassDeviationDeg = (compassDeviationDeg ?: current.compassDeviationDeg).coerceIn(-30.0, 30.0),
                distanceNm = (distanceNm ?: current.distanceNm).coerceIn(0.0, 5000.0),
                fuelBurnGph = (fuelBurnGph ?: current.fuelBurnGph).coerceIn(0.0, 200.0),
            )
            state.copy(
                e6bInput = next,
                e6bResult = AviationMath.solveWindTriangle(next),
            )
        }
        val latest = localDraftState.value.e6bInput
        viewModelScope.launch {
            container.preferencesRepository.saveLastE6BState(
                tc = latest.trueCourseDeg,
                tas = latest.trueAirspeedKt,
                windDir = latest.windDirDeg,
                windSpd = latest.windSpeedKt,
                magVar = latest.magneticVariationDeg,
            )
        }
    }

    fun updateWaypoints(from: String, to: String) {
        localDraftState.update {
            it.copy(
                fromWaypoint = from.uppercase().take(6),
                toWaypoint = to.uppercase().take(6),
            )
        }
    }

    fun addCurrentE6BLegToNavlog(isPro: Boolean): Boolean {
        val current = uiState.value
        if (!isPro && current.navlogLegs.size >= 1) {
            return false
        }
        val nextOrder = (current.navlogLegs.maxOfOrNull { it.legOrder } ?: 0) + 1
        val leg = NavlogLegEntity(
            id = UUID.randomUUID().toString(),
            planName = "XC Flight Plan",
            legOrder = nextOrder,
            fromIdent = current.fromWaypoint.ifBlank { "DEP" },
            toIdent = current.toWaypoint.ifBlank { "DST" },
            trueCourseDeg = current.e6bInput.trueCourseDeg,
            distanceNm = current.e6bInput.distanceNm,
            tasKt = current.e6bInput.trueAirspeedKt,
            windDirDeg = current.e6bInput.windDirDeg,
            windSpeedKt = current.e6bInput.windSpeedKt,
            magVarDeg = current.e6bInput.magneticVariationDeg,
            fuelBurnGph = current.e6bInput.fuelBurnGph,
            altitudeFt = current.fieldElevationFt.roundToInt(),
            oatCelsius = current.oatCelsius,
        )
        viewModelScope.launch {
            container.database.navlogLegDao().upsert(leg)
            localDraftState.update {
                it.copy(bannerMessage = "${leg.fromIdent} → ${leg.toIdent} added to Navlog")
            }
        }
        return true
    }

    fun deleteNavlogLeg(id: String) {
        viewModelScope.launch {
            container.database.navlogLegDao().deleteById(id)
        }
    }

    fun updateCrosswindInputs(
        runwayNumber: Int? = null,
        windDirDeg: Double? = null,
        windSpeedKt: Double? = null,
        gustSpeedKt: Double? = null,
        clearGust: Boolean = false,
    ) {
        localDraftState.update { state ->
            val rwy = runwayNumber?.let { ((it - 1).mod(36)) + 1 } ?: state.runwayNumber
            val wDir = windDirDeg ?: state.runwayWindDirDeg
            val wSpd = (windSpeedKt ?: state.runwayWindSpeedKt).coerceIn(0.0, 150.0)
            val gust = if (clearGust) null else (gustSpeedKt ?: state.runwayGustKt)?.coerceIn(0.0, 180.0)
            state.copy(
                runwayNumber = rwy,
                runwayWindDirDeg = wDir,
                runwayWindSpeedKt = wSpd,
                runwayGustKt = gust,
                crosswindResult = AviationMath.computeCrosswind(rwy, wDir, wSpd, gust),
            )
        }
        persistCrosswindDaPrefs()
    }

    fun updateAltitudeInputs(
        fieldElevationFt: Double? = null,
        altimeterInHg: Double? = null,
        oatCelsius: Double? = null,
        dewpointCelsius: Double? = null,
    ) {
        localDraftState.update { state ->
            val elev = (fieldElevationFt ?: state.fieldElevationFt).coerceIn(-1500.0, 20000.0)
            val alt = (altimeterInHg ?: state.altimeterInHg).coerceIn(26.0, 32.0)
            val oat = (oatCelsius ?: state.oatCelsius).coerceIn(-60.0, 60.0)
            val dew = (dewpointCelsius ?: state.dewpointCelsius)?.coerceIn(-65.0, 50.0)
            state.copy(
                fieldElevationFt = elev,
                altimeterInHg = alt,
                oatCelsius = oat,
                dewpointCelsius = dew,
                altitudeResult = AviationMath.computeAltitudePerformance(elev, alt, oat, dew),
            )
        }
        persistCrosswindDaPrefs()
    }

    private fun persistCrosswindDaPrefs() {
        val state = localDraftState.value
        viewModelScope.launch {
            container.preferencesRepository.saveLastCrosswindDaState(
                runwayNum = state.runwayNumber,
                elevationFt = state.fieldElevationFt,
                altimeterInHg = state.altimeterInHg,
                oatCelsius = state.oatCelsius,
            )
        }
    }

    fun updateMetarInput(raw: String) {
        localDraftState.update { it.copy(rawMetarInput = raw) }
    }

    fun decodeMetar(rawOverride: String? = null) {
        val input = (rawOverride ?: localDraftState.value.rawMetarInput).trim()
        val parsed = MetarTafParser.parse(input)
        localDraftState.update {
            it.copy(
                rawMetarInput = input,
                decodedMetar = parsed,
                aiBriefing = null,
                aiBriefingSource = null,
            )
        }
        viewModelScope.launch {
            val altInHg = parsed.altimeterInHg ?: localDraftState.value.altimeterInHg
            val oat = (parsed.temperatureC ?: localDraftState.value.oatCelsius.roundToInt()).toDouble()
            val daResult = AviationMath.computeAltitudePerformance(
                fieldElevationFt = localDraftState.value.fieldElevationFt,
                altimeterInHg = altInHg,
                oatCelsius = oat,
                dewpointCelsius = parsed.dewpointC?.toDouble(),
            )
            val windText = buildString {
                if (parsed.isWindVariable) {
                    append("VRB")
                } else {
                    append((parsed.windDirectionDeg ?: 0).toString().padStart(3, '0'))
                }
                append("@")
                append(parsed.windSpeedKt ?: 0)
                parsed.windGustKt?.let { append("G$it") }
                append("KT")
            }
            if (parsed.stationId != "----") {
                container.database.decodedMetarDao().upsert(
                    DecodedMetarEntity(
                        id = parsed.stationId,
                        stationId = parsed.stationId,
                        rawText = parsed.rawText,
                        flightCategory = parsed.flightCategory.name,
                        windSummary = windText,
                        altimeterInHg = altInHg,
                        tempCelsius = parsed.temperatureC,
                        dewpointCelsius = parsed.dewpointC,
                        densityAltitudeFt = daResult.densityAltitudeFt,
                    ),
                )
            }
            container.preferencesRepository.saveWidgetSnapshot(
                WidgetSnapshot(
                    stationId = parsed.stationId,
                    flightCategory = parsed.flightCategory.name,
                    windSummary = windText,
                    altimeterDisplay = String.format(java.util.Locale.US, "%.2f inHg", altInHg),
                    densityAltitudeFt = daResult.densityAltitudeFt,
                    updatedLabel = parsed.observationTimeUtc,
                ),
            )
            runCatching { WindE6BGlanceWidget().updateAll(getApplication()) }
        }
    }

    fun applyDecodedMetarToInstruments() {
        val parsed = localDraftState.value.decodedMetar
        if (parsed.windDirectionDeg != null && parsed.windSpeedKt != null) {
            updateE6BInput(
                windDirDeg = parsed.windDirectionDeg.toDouble(),
                windSpeedKt = parsed.windSpeedKt.toDouble(),
            )
            updateCrosswindInputs(
                windDirDeg = parsed.windDirectionDeg.toDouble(),
                windSpeedKt = parsed.windSpeedKt.toDouble(),
                gustSpeedKt = parsed.windGustKt?.toDouble(),
                clearGust = parsed.windGustKt == null,
            )
        }
        updateAltitudeInputs(
            altimeterInHg = parsed.altimeterInHg,
            oatCelsius = parsed.temperatureC?.toDouble(),
            dewpointCelsius = parsed.dewpointC?.toDouble(),
        )
        localDraftState.update {
            it.copy(bannerMessage = "Loaded ${parsed.stationId} wind, altimeter & temp into E6B + Crosswind")
        }
    }

    fun generateAiPreFlightBriefing() {
        val current = uiState.value
        if (current.entitlement.tier != AppTier.PRO) return
        localDraftState.update { it.copy(isGeneratingBriefing = true) }
        viewModelScope.launch {
            val route = "${current.fromWaypoint} -> ${current.toWaypoint}"
            val result = container.aiBriefingService.generateBriefing(
                rawMetarOrTaf = current.rawMetarInput,
                routeSummary = route,
                runwayNumber = current.runwayNumber,
                fieldElevationFt = current.fieldElevationFt,
            )
            container.database.aiBriefingDao().upsert(
                AiBriefingEntity(
                    id = UUID.randomUUID().toString(),
                    routeSummary = route,
                    metarInput = current.rawMetarInput,
                    riskLevel = result.payload.overallRisk,
                    icingRisk = result.payload.icingAssessment,
                    crosswindRisk = result.payload.crosswindAssessment,
                    oralQuestionsJson = json.encodeToString(result.payload.checkrideOralPrompts),
                    summaryText = result.payload.weatherSummary,
                    sourceLabel = result.sourceLabel,
                ),
            )
            localDraftState.update {
                it.copy(
                    aiBriefing = result.payload,
                    aiBriefingSource = result.sourceLabel,
                    isGeneratingBriefing = false,
                )
            }
        }
    }

    fun selectAircraftProfile(profile: AircraftProfileEntity) {
        viewModelScope.launch {
            container.preferencesRepository.setActiveAircraftId(profile.id)
        }
        updateE6BInput(
            trueAirspeedKt = profile.cruiseTasKt,
            fuelBurnGph = profile.fuelBurnGph,
        )
    }

    fun saveCustomAircraftProfile(
        name: String,
        tailNumber: String,
        cruiseTasKt: Double,
        fuelBurnGph: Double,
        climbRateFpm: Int,
        maxCrosswindKt: Int,
    ) {
        if (name.isBlank()) return
        val profile = AircraftProfileEntity(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            tailNumber = tailNumber.trim().uppercase().ifBlank { "N-CUSTOM" },
            cruiseTasKt = cruiseTasKt.coerceIn(45.0, 450.0),
            fuelBurnGph = fuelBurnGph.coerceIn(2.0, 120.0),
            climbRateFpm = climbRateFpm.coerceIn(200, 4000),
            maxCrosswindKt = maxCrosswindKt.coerceIn(5, 45),
            emptyWeightLbs = 1700,
            maxGrossWeightLbs = 2550,
            isDefault = false,
        )
        viewModelScope.launch {
            container.database.aircraftProfileDao().upsert(profile)
            container.preferencesRepository.setActiveAircraftId(profile.id)
            localDraftState.update { it.copy(bannerMessage = "Saved ${profile.name}") }
        }
    }

    fun deleteCustomAircraftProfile(id: String) {
        viewModelScope.launch {
            container.database.aircraftProfileDao().deleteCustomById(id)
        }
    }

    fun shareNavlogText(context: Context) {
        val current = uiState.value
        val text = BriefingExportManager.buildPlainTextSummary(current.activeAircraft, current.navlogLegs)
        BriefingExportManager.shareText(context, "WindE6B Navlog Summary", text)
    }

    fun shareNavlogCsv(context: Context) {
        val csv = BriefingExportManager.buildSanitizedCsv(uiState.value.navlogLegs)
        BriefingExportManager.shareText(context, "WindE6B Navlog CSV", csv)
    }

    fun exportNavlogPdf(context: Context) {
        val current = uiState.value
        if (current.entitlement.tier != AppTier.PRO) return
        viewModelScope.launch {
            val res = BriefingExportManager.generatePdfBriefing(
                context = context,
                aircraft = current.activeAircraft,
                legs = current.navlogLegs,
            )
            res.onSuccess { uri ->
                BriefingExportManager.shareFileUri(
                    context = context,
                    title = "WindE6B Briefing PDF",
                    uri = uri,
                    mimeType = "application/pdf",
                )
            }.onFailure { err ->
                localDraftState.update {
                    it.copy(bannerMessage = err.message ?: "PDF export failed")
                }
            }
        }
    }

    fun exportBackupJson(context: Context) {
        val current = uiState.value
        viewModelScope.launch {
            val jsonText = BriefingExportManager.exportJsonBundle(current.aircraftProfiles, current.navlogLegs)
            BriefingExportManager.shareText(context, "WindE6B Backup JSON", jsonText)
        }
    }

    fun importBackupJson(context: Context, uri: Uri) {
        viewModelScope.launch {
            val result = BriefingExportManager.parseImportJson(context, uri)
            result.onSuccess { bundle ->
                if (bundle.aircraftProfiles.isNotEmpty()) {
                    container.database.aircraftProfileDao().upsertAll(bundle.aircraftProfiles)
                }
                if (bundle.navlogLegs.isNotEmpty()) {
                    container.database.navlogLegDao().upsertAll(bundle.navlogLegs)
                }
                localDraftState.update {
                    it.copy(
                        bannerMessage = "Imported ${bundle.aircraftProfiles.size} profiles, " +
                            "${bundle.navlogLegs.size} legs",
                    )
                }
            }.onFailure { err ->
                localDraftState.update {
                    it.copy(bannerMessage = err.message ?: "Import failed")
                }
            }
        }
    }

    fun setTheme(theme: ThemePreference) {
        viewModelScope.launch { container.preferencesRepository.setTheme(theme) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { container.preferencesRepository.setDynamicColor(enabled) }
    }

    fun setPressureUnit(unit: PressureUnit) {
        viewModelScope.launch { container.preferencesRepository.setPressureUnit(unit) }
    }

    fun setTemperatureUnit(unit: TemperatureUnit) {
        viewModelScope.launch { container.preferencesRepository.setTemperatureUnit(unit) }
    }

    fun setFuelUnit(unit: FuelUnit) {
        viewModelScope.launch { container.preferencesRepository.setFuelUnit(unit) }
    }

    fun setQaProPreview(enabled: Boolean) {
        container.billingRepository.setQaProPreview(enabled)
    }

    fun refreshPurchasesOnResume() {
        container.billingRepository.refreshPurchases()
    }

    fun restorePurchases() {
        container.billingRepository.restorePurchases()
    }

    fun purchasePro(activity: android.app.Activity, product: ProProduct) {
        container.billingRepository.launchPurchase(activity, product)
    }

    fun signInWithGoogle(activityContext: Context) {
        viewModelScope.launch {
            container.cloudSyncRepository.signInWithGoogle(activityContext)
        }
    }

    fun signOut() {
        container.cloudSyncRepository.signOut()
    }

    fun syncCloudNow() {
        viewModelScope.launch {
            container.cloudSyncRepository.syncNow().onSuccess { count ->
                localDraftState.update { it.copy(bannerMessage = "Cloud sync complete ($count records)") }
            }.onFailure { err ->
                localDraftState.update { it.copy(bannerMessage = err.message ?: "Sync unavailable") }
            }
        }
    }

    fun clearBanner() {
        localDraftState.update { it.copy(bannerMessage = null) }
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return WindE6BViewModel(application) as T
        }
    }
}

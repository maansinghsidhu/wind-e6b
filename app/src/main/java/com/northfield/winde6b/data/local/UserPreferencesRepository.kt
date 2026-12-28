package com.northfield.winde6b.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

private val Context.windE6BDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "winde6b_prefs",
)

enum class ThemePreference {
    DARK_COCKPIT,
    LIGHT_KNEEBOARD,
    SYSTEM,
}

enum class PressureUnit {
    INHG,
    HPA,
}

enum class TemperatureUnit {
    CELSIUS,
    FAHRENHEIT,
}

enum class FuelUnit {
    GALLONS,
    LITERS,
}

@Serializable
data class WidgetSnapshot(
    val stationId: String = "KOSH",
    val flightCategory: String = "VFR",
    val windSummary: String = "270@12KT",
    val altimeterDisplay: String = "29.92 inHg",
    val densityAltitudeFt: Int = 1420,
    val updatedLabel: String = "OFFLINE",
)

data class UserPreferences(
    val theme: ThemePreference = ThemePreference.DARK_COCKPIT,
    val dynamicColor: Boolean = false,
    val pressureUnit: PressureUnit = PressureUnit.INHG,
    val temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    val fuelUnit: FuelUnit = FuelUnit.GALLONS,
    val activeAircraftId: String = "default-c172s",
    val qaProPreviewEnabled: Boolean = false,
    val lastTrueCourseDeg: Double = 90.0,
    val lastTasKt: Double = 115.0,
    val lastWindDirDeg: Double = 30.0,
    val lastWindSpeedKt: Double = 22.0,
    val lastMagVarDeg: Double = -12.0,
    val lastRunwayNumber: Int = 27,
    val lastFieldElevationFt: Double = 780.0,
    val lastAltimeterInHg: Double = 29.92,
    val lastOatCelsius: Double = 22.0,
    val widgetSnapshot: WidgetSnapshot = WidgetSnapshot(),
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme_pref")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val PRESSURE_UNIT = stringPreferencesKey("pressure_unit")
        val TEMP_UNIT = stringPreferencesKey("temp_unit")
        val FUEL_UNIT = stringPreferencesKey("fuel_unit")
        val ACTIVE_AIRCRAFT = stringPreferencesKey("active_aircraft_id")
        val QA_PRO_PREVIEW = booleanPreferencesKey("qa_pro_preview")
        val LAST_TC = doublePreferencesKey("last_tc")
        val LAST_TAS = doublePreferencesKey("last_tas")
        val LAST_WDIR = doublePreferencesKey("last_wdir")
        val LAST_WSPD = doublePreferencesKey("last_wspd")
        val LAST_MV = doublePreferencesKey("last_mv")
        val LAST_RWY = intPreferencesKey("last_rwy")
        val LAST_ELEV = doublePreferencesKey("last_elev")
        val LAST_ALT = doublePreferencesKey("last_alt")
        val LAST_OAT = doublePreferencesKey("last_oat")
        val WIDGET_STATION = stringPreferencesKey("widget_station")
        val WIDGET_CAT = stringPreferencesKey("widget_cat")
        val WIDGET_WIND = stringPreferencesKey("widget_wind")
        val WIDGET_ALT = stringPreferencesKey("widget_alt")
        val WIDGET_DA = intPreferencesKey("widget_da")
        val WIDGET_UPDATED = stringPreferencesKey("widget_updated")
    }

    val preferencesFlow: Flow<UserPreferences> = context.windE6BDataStore.data.map { prefs ->
        UserPreferences(
            theme = prefs[Keys.THEME]?.let { runCatching { ThemePreference.valueOf(it) }.getOrNull() }
                ?: ThemePreference.DARK_COCKPIT,
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
            pressureUnit = prefs[Keys.PRESSURE_UNIT]?.let { runCatching { PressureUnit.valueOf(it) }.getOrNull() }
                ?: PressureUnit.INHG,
            temperatureUnit = prefs[Keys.TEMP_UNIT]?.let { runCatching { TemperatureUnit.valueOf(it) }.getOrNull() }
                ?: TemperatureUnit.CELSIUS,
            fuelUnit = prefs[Keys.FUEL_UNIT]?.let { runCatching { FuelUnit.valueOf(it) }.getOrNull() }
                ?: FuelUnit.GALLONS,
            activeAircraftId = prefs[Keys.ACTIVE_AIRCRAFT] ?: "default-c172s",
            qaProPreviewEnabled = prefs[Keys.QA_PRO_PREVIEW] ?: false,
            lastTrueCourseDeg = prefs[Keys.LAST_TC] ?: 90.0,
            lastTasKt = prefs[Keys.LAST_TAS] ?: 115.0,
            lastWindDirDeg = prefs[Keys.LAST_WDIR] ?: 30.0,
            lastWindSpeedKt = prefs[Keys.LAST_WSPD] ?: 22.0,
            lastMagVarDeg = prefs[Keys.LAST_MV] ?: -12.0,
            lastRunwayNumber = prefs[Keys.LAST_RWY] ?: 27,
            lastFieldElevationFt = prefs[Keys.LAST_ELEV] ?: 780.0,
            lastAltimeterInHg = prefs[Keys.LAST_ALT] ?: 29.92,
            lastOatCelsius = prefs[Keys.LAST_OAT] ?: 22.0,
            widgetSnapshot = WidgetSnapshot(
                stationId = prefs[Keys.WIDGET_STATION] ?: "KOSH",
                flightCategory = prefs[Keys.WIDGET_CAT] ?: "VFR",
                windSummary = prefs[Keys.WIDGET_WIND] ?: "270@12KT",
                altimeterDisplay = prefs[Keys.WIDGET_ALT] ?: "29.92 inHg",
                densityAltitudeFt = prefs[Keys.WIDGET_DA] ?: 1420,
                updatedLabel = prefs[Keys.WIDGET_UPDATED] ?: "OFFLINE",
            ),
        )
    }

    suspend fun getSnapshot(): UserPreferences = withContext(Dispatchers.IO) {
        preferencesFlow.first()
    }

    suspend fun setTheme(theme: ThemePreference) = withContext(Dispatchers.IO) {
        context.windE6BDataStore.edit { it[Keys.THEME] = theme.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) = withContext(Dispatchers.IO) {
        context.windE6BDataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setPressureUnit(unit: PressureUnit) = withContext(Dispatchers.IO) {
        context.windE6BDataStore.edit { it[Keys.PRESSURE_UNIT] = unit.name }
    }

    suspend fun setTemperatureUnit(unit: TemperatureUnit) = withContext(Dispatchers.IO) {
        context.windE6BDataStore.edit { it[Keys.TEMP_UNIT] = unit.name }
    }

    suspend fun setFuelUnit(unit: FuelUnit) = withContext(Dispatchers.IO) {
        context.windE6BDataStore.edit { it[Keys.FUEL_UNIT] = unit.name }
    }

    suspend fun setActiveAircraftId(id: String) = withContext(Dispatchers.IO) {
        context.windE6BDataStore.edit { it[Keys.ACTIVE_AIRCRAFT] = id }
    }

    suspend fun setQaProPreview(enabled: Boolean) = withContext(Dispatchers.IO) {
        context.windE6BDataStore.edit { it[Keys.QA_PRO_PREVIEW] = enabled }
    }

    suspend fun saveLastE6BState(
        tc: Double,
        tas: Double,
        windDir: Double,
        windSpd: Double,
        magVar: Double,
    ) = withContext(Dispatchers.IO) {
        context.windE6BDataStore.edit {
            it[Keys.LAST_TC] = tc
            it[Keys.LAST_TAS] = tas
            it[Keys.LAST_WDIR] = windDir
            it[Keys.LAST_WSPD] = windSpd
            it[Keys.LAST_MV] = magVar
        }
    }

    suspend fun saveLastCrosswindDaState(
        runwayNum: Int,
        elevationFt: Double,
        altimeterInHg: Double,
        oatCelsius: Double,
    ) = withContext(Dispatchers.IO) {
        context.windE6BDataStore.edit {
            it[Keys.LAST_RWY] = runwayNum
            it[Keys.LAST_ELEV] = elevationFt
            it[Keys.LAST_ALT] = altimeterInHg
            it[Keys.LAST_OAT] = oatCelsius
        }
    }

    suspend fun saveWidgetSnapshot(snapshot: WidgetSnapshot) = withContext(Dispatchers.IO) {
        context.windE6BDataStore.edit {
            it[Keys.WIDGET_STATION] = snapshot.stationId
            it[Keys.WIDGET_CAT] = snapshot.flightCategory
            it[Keys.WIDGET_WIND] = snapshot.windSummary
            it[Keys.WIDGET_ALT] = snapshot.altimeterDisplay
            it[Keys.WIDGET_DA] = snapshot.densityAltitudeFt
            it[Keys.WIDGET_UPDATED] = snapshot.updatedLabel
        }
    }
}

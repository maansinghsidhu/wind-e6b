package com.northfield.winde6b.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.northfield.winde6b.R
import com.northfield.winde6b.data.local.PressureUnit
import com.northfield.winde6b.data.local.TemperatureUnit
import com.northfield.winde6b.domain.AviationMath
import com.northfield.winde6b.domain.CrosswindAdvisory
import com.northfield.winde6b.ui.components.AviationKeypadSheet
import com.northfield.winde6b.ui.components.RunwayCompassCanvas
import com.northfield.winde6b.ui.theme.CautionAmber
import com.northfield.winde6b.ui.theme.IfrRed
import com.northfield.winde6b.ui.theme.TelemetryTextStyle
import com.northfield.winde6b.ui.theme.VfrGreen
import com.northfield.winde6b.ui.viewmodel.WindE6BUiState
import com.northfield.winde6b.ui.viewmodel.WindE6BViewModel
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class XwindKeypadTarget {
    RUNWAY,
    WIND_DIR,
    WIND_SPD,
    FIELD_ELEV,
    ALTIMETER,
    OAT,
    DEWPOINT,
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CrosswindDaScreen(
    state: WindE6BUiState,
    viewModel: WindE6BViewModel,
    modifier: Modifier = Modifier,
) {
    var activeKeypad by rememberSaveable { mutableStateOf<XwindKeypadTarget?>(null) }
    val xwind = state.crosswindResult
    val altResult = state.altitudeResult
    val pUnit = state.preferences.pressureUnit
    val tUnit = state.preferences.temperatureUnit

    val advisoryColor = when (xwind.advisory) {
        CrosswindAdvisory.SAFE -> VfrGreen
        CrosswindAdvisory.CAUTION -> CautionAmber
        CrosswindAdvisory.LIMIT -> IfrRed
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Signature 360-degree Runway Crosswind Compass Rose
        RunwayCompassCanvas(
            result = xwind,
            windDirDeg = state.runwayWindDirDeg,
            onRotateWindDirection = { deg -> viewModel.updateCrosswindInputs(windDirDeg = deg) },
        )

        // Runway Advisory Banner
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.5.dp, advisoryColor),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(
                        R.string.rwy_heading_pair,
                        xwind.runwayNumber.toString().padStart(2, '0'),
                        xwind.reciprocalRunwayNumber.toString().padStart(2, '0'),
                    ),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Surface(
                    color = advisoryColor,
                    shape = MaterialTheme.shapes.small,
                ) {
                    Text(
                        text = when (xwind.advisory) {
                            CrosswindAdvisory.SAFE -> stringResource(R.string.advisory_safe)
                            CrosswindAdvisory.CAUTION -> stringResource(R.string.advisory_caution)
                            CrosswindAdvisory.LIMIT -> stringResource(R.string.advisory_limit)
                        },
                        style = TelemetryTextStyle,
                        color = Color.White,
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .testTag("txt_xwind_advisory"),
                    )
                }
            }
        }

        // Crosswind & Headwind Telemetry Tiles
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            maxItemsInEachRow = 2,
        ) {
            val sideTag = if (xwind.crosswindFromRight) "R" else "L"
            TelemetryReadoutTile(
                label = stringResource(R.string.label_crosswind),
                value = "${abs(xwind.crosswindKt).roundToInt()} KT ($sideTag)",
                tag = "txt_xwind_component",
                highlight = true,
                modifier = Modifier.weight(1f),
            )
            val flowPrefix = if (xwind.isTailwind) {
                stringResource(R.string.label_tailwind_short)
            } else {
                stringResource(R.string.label_headwind_short)
            }
            TelemetryReadoutTile(
                label = flowPrefix,
                value = "${abs(xwind.headwindKt).roundToInt()} KT",
                tag = "txt_headwind_component",
                highlight = false,
                modifier = Modifier.weight(1f),
            )
        }

        InstrumentControlRow(
            label = stringResource(R.string.input_runway_number),
            valueText = "RWY ${state.runwayNumber.toString().padStart(2, '0')} (${state.runwayNumber * 10}°)",
            minusTag = "btn_rwy_prev",
            plusTag = "btn_rwy_next",
            valueTag = "btn_edit_rwy",
            onMinus = { viewModel.updateCrosswindInputs(runwayNumber = state.runwayNumber - 1) },
            onPlus = { viewModel.updateCrosswindInputs(runwayNumber = state.runwayNumber + 1) },
            onTapValue = { activeKeypad = XwindKeypadTarget.RUNWAY },
        )

        InstrumentControlRow(
            label = stringResource(R.string.input_wind_dir),
            valueText = "${AviationMath.normalizeHeading(state.runwayWindDirDeg).toString().padStart(3, '0')}°",
            minusTag = "btn_xwind_dir_minus",
            plusTag = "btn_xwind_dir_plus",
            valueTag = "btn_edit_xwind_dir",
            onMinus = { viewModel.updateCrosswindInputs(windDirDeg = state.runwayWindDirDeg - 10.0) },
            onPlus = { viewModel.updateCrosswindInputs(windDirDeg = state.runwayWindDirDeg + 10.0) },
            onTapValue = { activeKeypad = XwindKeypadTarget.WIND_DIR },
        )

        InstrumentControlRow(
            label = stringResource(R.string.input_wind_speed),
            valueText = buildString {
                append("${state.runwayWindSpeedKt.roundToInt()} KT")
                state.runwayGustKt?.let { append(" G${it.roundToInt()}") }
            },
            minusTag = "btn_xwind_spd_minus",
            plusTag = "btn_xwind_spd_plus",
            valueTag = "btn_edit_xwind_spd",
            onMinus = { viewModel.updateCrosswindInputs(windSpeedKt = state.runwayWindSpeedKt - 3.0) },
            onPlus = { viewModel.updateCrosswindInputs(windSpeedKt = state.runwayWindSpeedKt + 3.0) },
            onTapValue = { activeKeypad = XwindKeypadTarget.WIND_SPD },
        )

        // ISA Density & Pressure Altitude Section
        Text(
            text = stringResource(R.string.section_density_altitude),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
        )

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            maxItemsInEachRow = 2,
        ) {
            TelemetryReadoutTile(
                label = stringResource(R.string.label_density_alt),
                value = "${altResult.densityAltitudeFt} FT",
                tag = "txt_density_altitude",
                highlight = true,
                modifier = Modifier.weight(1f),
            )
            TelemetryReadoutTile(
                label = stringResource(R.string.label_pressure_alt),
                value = "${altResult.pressureAltitudeFt} FT",
                tag = "txt_pressure_altitude",
                highlight = false,
                modifier = Modifier.weight(1f),
            )
            TelemetryReadoutTile(
                label = stringResource(R.string.label_isa_deviation),
                value = String.format(Locale.US, "%+.1f°C", altResult.isaDeviationCelsius),
                tag = "txt_isa_deviation",
                highlight = false,
                modifier = Modifier.weight(1f),
            )
            TelemetryReadoutTile(
                label = stringResource(R.string.label_takeoff_factor),
                value = String.format(Locale.US, "%.2fx", altResult.takeoffDistanceFactor),
                tag = "txt_takeoff_factor",
                highlight = false,
                modifier = Modifier.weight(1f),
            )
        }

        InstrumentControlRow(
            label = stringResource(R.string.input_field_elev),
            valueText = "${state.fieldElevationFt.roundToInt()} FT",
            minusTag = "btn_elev_minus",
            plusTag = "btn_elev_plus",
            valueTag = "btn_edit_elev",
            onMinus = { viewModel.updateAltitudeInputs(fieldElevationFt = state.fieldElevationFt - 250.0) },
            onPlus = { viewModel.updateAltitudeInputs(fieldElevationFt = state.fieldElevationFt + 250.0) },
            onTapValue = { activeKeypad = XwindKeypadTarget.FIELD_ELEV },
        )

        val altDisplay = if (pUnit == PressureUnit.HPA) {
            "${AviationMath.inHgToHpa(state.altimeterInHg).roundToInt()} hPa"
        } else {
            String.format(Locale.US, "%.2f inHg", state.altimeterInHg)
        }
        InstrumentControlRow(
            label = stringResource(R.string.input_altimeter),
            valueText = altDisplay,
            minusTag = "btn_alt_minus",
            plusTag = "btn_alt_plus",
            valueTag = "btn_edit_alt",
            onMinus = { viewModel.updateAltitudeInputs(altimeterInHg = state.altimeterInHg - 0.05) },
            onPlus = { viewModel.updateAltitudeInputs(altimeterInHg = state.altimeterInHg + 0.05) },
            onTapValue = { activeKeypad = XwindKeypadTarget.ALTIMETER },
        )

        val oatDisplay = if (tUnit == TemperatureUnit.FAHRENHEIT) {
            "${AviationMath.celsiusToFahrenheit(state.oatCelsius).roundToInt()}°F"
        } else {
            "${state.oatCelsius.roundToInt()}°C"
        }
        InstrumentControlRow(
            label = stringResource(R.string.input_oat),
            valueText = oatDisplay,
            minusTag = "btn_oat_minus",
            plusTag = "btn_oat_plus",
            valueTag = "btn_edit_oat",
            onMinus = { viewModel.updateAltitudeInputs(oatCelsius = state.oatCelsius - 2.0) },
            onPlus = { viewModel.updateAltitudeInputs(oatCelsius = state.oatCelsius + 2.0) },
            onTapValue = { activeKeypad = XwindKeypadTarget.OAT },
        )

        Spacer(modifier = Modifier.height(6.dp))
    }

    activeKeypad?.let { target ->
        val cfg = when (target) {
            XwindKeypadTarget.RUNWAY -> TripleConfig(
                R.string.input_runway_number,
                state.runwayNumber.toString(),
                "01 - 36",
                false,
                false,
            )
            XwindKeypadTarget.WIND_DIR -> TripleConfig(
                R.string.input_wind_dir,
                state.runwayWindDirDeg.roundToInt().toString(),
                "DEG",
                false,
                false,
            )
            XwindKeypadTarget.WIND_SPD -> TripleConfig(
                R.string.input_wind_speed,
                state.runwayWindSpeedKt.roundToInt().toString(),
                "KT",
                false,
                false,
            )
            XwindKeypadTarget.FIELD_ELEV -> TripleConfig(
                R.string.input_field_elev,
                state.fieldElevationFt.roundToInt().toString(),
                "FT MSL",
                true,
                false,
            )
            XwindKeypadTarget.ALTIMETER -> {
                val initVal = if (pUnit == PressureUnit.HPA) {
                    AviationMath.inHgToHpa(state.altimeterInHg).roundToInt().toString()
                } else {
                    String.format(Locale.US, "%.2f", state.altimeterInHg)
                }
                TripleConfig(
                    R.string.input_altimeter,
                    initVal,
                    if (pUnit == PressureUnit.HPA) "hPa" else "inHg",
                    false,
                    pUnit == PressureUnit.INHG,
                )
            }
            XwindKeypadTarget.OAT -> {
                val initVal = if (tUnit == TemperatureUnit.FAHRENHEIT) {
                    AviationMath.celsiusToFahrenheit(state.oatCelsius).roundToInt().toString()
                } else {
                    state.oatCelsius.roundToInt().toString()
                }
                TripleConfig(
                    R.string.input_oat,
                    initVal,
                    if (tUnit == TemperatureUnit.FAHRENHEIT) "°F" else "°C",
                    true,
                    true,
                )
            }
            XwindKeypadTarget.DEWPOINT -> TripleConfig(
                R.string.input_dewpoint,
                (state.dewpointCelsius ?: 10.0).roundToInt().toString(),
                "°C",
                true,
                true,
            )
        }
        AviationKeypadSheet(
            title = stringResource(cfg.titleRes),
            initialValue = cfg.initial,
            unitLabel = cfg.unit,
            allowNegative = cfg.allowNeg,
            allowDecimal = cfg.allowDec,
            onDismiss = { activeKeypad = null },
            onConfirm = { value ->
                when (target) {
                    XwindKeypadTarget.RUNWAY -> viewModel.updateCrosswindInputs(runwayNumber = value.roundToInt())
                    XwindKeypadTarget.WIND_DIR -> viewModel.updateCrosswindInputs(windDirDeg = value)
                    XwindKeypadTarget.WIND_SPD -> viewModel.updateCrosswindInputs(windSpeedKt = value)
                    XwindKeypadTarget.FIELD_ELEV -> viewModel.updateAltitudeInputs(fieldElevationFt = value)
                    XwindKeypadTarget.ALTIMETER -> {
                        val inHg = if (pUnit == PressureUnit.HPA) AviationMath.hpaToInHg(value) else value
                        viewModel.updateAltitudeInputs(altimeterInHg = inHg)
                    }
                    XwindKeypadTarget.OAT -> {
                        val c = if (tUnit == TemperatureUnit.FAHRENHEIT) {
                            AviationMath.fahrenheitToCelsius(value)
                        } else {
                            value
                        }
                        viewModel.updateAltitudeInputs(oatCelsius = c)
                    }
                    XwindKeypadTarget.DEWPOINT -> viewModel.updateAltitudeInputs(dewpointCelsius = value)
                }
            },
        )
    }
}

private data class TripleConfig(
    val titleRes: Int,
    val initial: String,
    val unit: String,
    val allowNeg: Boolean,
    val allowDec: Boolean,
)

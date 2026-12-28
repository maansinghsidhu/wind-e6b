package com.northfield.winde6b.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.northfield.winde6b.R
import com.northfield.winde6b.data.billing.AppTier
import com.northfield.winde6b.data.local.FuelUnit
import com.northfield.winde6b.domain.AviationMath
import com.northfield.winde6b.ui.components.AviationKeypadSheet
import com.northfield.winde6b.ui.components.E6BRotaryCanvas
import com.northfield.winde6b.ui.theme.TelemetryTextStyle
import com.northfield.winde6b.ui.viewmodel.WindE6BUiState
import com.northfield.winde6b.ui.viewmodel.WindE6BViewModel
import java.util.Locale
import kotlin.math.roundToInt

private enum class E6BKeypadTarget {
    TRUE_COURSE,
    TAS,
    WIND_DIR,
    WIND_SPD,
    MAG_VAR,
    DISTANCE,
    FUEL_BURN,
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WindTriangleScreen(
    state: WindE6BUiState,
    viewModel: WindE6BViewModel,
    onRequirePro: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var activeKeypad by rememberSaveable { mutableStateOf<E6BKeypadTarget?>(null) }
    val result = state.e6bResult
    val input = state.e6bInput
    val fuelUnit = state.preferences.fuelUnit
    val maxTileCols = if (LocalDensity.current.fontScale >= 1.3f) 2 else 3

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Signature Interactive Rotary E6B Vector Bezel
        E6BRotaryCanvas(
            result = result,
            onRotateTrueCourse = { tc -> viewModel.updateE6BInput(trueCourseDeg = tc) },
        )

        if (result.isWindExceedingTas) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                    )
                    Text(
                        text = stringResource(R.string.e6b_wind_exceeds_tas),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                }
            }
        }

        // Primary Vector Solution Telemetry Grid
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            maxItemsInEachRow = maxTileCols,
        ) {
            TelemetryReadoutTile(
                label = stringResource(R.string.label_true_heading),
                value = "${result.trueHeadingDeg.toString().padStart(3, '0')}°",
                tag = "txt_e6b_true_heading",
                highlight = true,
                modifier = Modifier.weight(1f),
            )
            TelemetryReadoutTile(
                label = stringResource(R.string.label_mag_heading),
                value = "${result.magneticHeadingDeg.toString().padStart(3, '0')}°",
                tag = "txt_e6b_mag_heading",
                highlight = false,
                modifier = Modifier.weight(1f),
            )
            TelemetryReadoutTile(
                label = stringResource(R.string.label_groundspeed),
                value = "${result.groundspeedKt.roundToInt()} KT",
                tag = "txt_e6b_groundspeed",
                highlight = true,
                modifier = Modifier.weight(1f),
            )
            TelemetryReadoutTile(
                label = stringResource(R.string.label_wca),
                value = String.format(Locale.US, "%+.1f°", result.windCorrectionAngleDeg),
                tag = "txt_e6b_wca",
                highlight = false,
                modifier = Modifier.weight(1f),
            )
            TelemetryReadoutTile(
                label = stringResource(R.string.label_ete),
                value = "${result.eteMinutes.roundToInt()} MIN",
                tag = "txt_e6b_ete",
                highlight = false,
                modifier = Modifier.weight(1f),
            )
            val fuelVal = if (fuelUnit == FuelUnit.LITERS) {
                AviationMath.gallonsToLiters(result.fuelRequiredGal)
            } else {
                result.fuelRequiredGal
            }
            val fuelSuffix = if (fuelUnit == FuelUnit.LITERS) "L" else "GAL"
            TelemetryReadoutTile(
                label = stringResource(R.string.label_fuel_req),
                value = String.format(Locale.US, "%.1f %s", fuelVal, fuelSuffix),
                tag = "txt_e6b_fuel",
                highlight = false,
                modifier = Modifier.weight(1f),
            )
        }

        // Tactile Aviation Input Steppers + Keypad Triggers
        InstrumentControlRow(
            label = stringResource(R.string.input_true_course),
            valueText = "${result.trueCourseDeg.toString().padStart(3, '0')}°",
            minusTag = "btn_tc_minus_10",
            plusTag = "btn_tc_plus_10",
            valueTag = "btn_edit_tc",
            onMinus = { viewModel.updateE6BInput(trueCourseDeg = input.trueCourseDeg - 10.0) },
            onPlus = { viewModel.updateE6BInput(trueCourseDeg = input.trueCourseDeg + 10.0) },
            onTapValue = { activeKeypad = E6BKeypadTarget.TRUE_COURSE },
        )

        InstrumentControlRow(
            label = stringResource(R.string.input_wind_dir),
            valueText = "${result.windDirDeg.toString().padStart(3, '0')}°",
            minusTag = "btn_wdir_minus",
            plusTag = "btn_wdir_plus",
            valueTag = "btn_edit_wdir",
            onMinus = { viewModel.updateE6BInput(windDirDeg = input.windDirDeg - 10.0) },
            onPlus = { viewModel.updateE6BInput(windDirDeg = input.windDirDeg + 10.0) },
            onTapValue = { activeKeypad = E6BKeypadTarget.WIND_DIR },
        )

        InstrumentControlRow(
            label = stringResource(R.string.input_wind_speed),
            valueText = "${input.windSpeedKt.roundToInt()} KT",
            minusTag = "btn_wind_spd_minus",
            plusTag = "btn_wind_spd_plus",
            valueTag = "btn_edit_wspd",
            onMinus = { viewModel.updateE6BInput(windSpeedKt = input.windSpeedKt - 5.0) },
            onPlus = { viewModel.updateE6BInput(windSpeedKt = input.windSpeedKt + 5.0) },
            onTapValue = { activeKeypad = E6BKeypadTarget.WIND_SPD },
        )

        InstrumentControlRow(
            label = stringResource(R.string.input_tas),
            valueText = "${input.trueAirspeedKt.roundToInt()} KTAS",
            minusTag = "btn_tas_minus",
            plusTag = "btn_tas_plus",
            valueTag = "btn_edit_tas",
            onMinus = { viewModel.updateE6BInput(trueAirspeedKt = input.trueAirspeedKt - 5.0) },
            onPlus = { viewModel.updateE6BInput(trueAirspeedKt = input.trueAirspeedKt + 5.0) },
            onTapValue = { activeKeypad = E6BKeypadTarget.TAS },
        )

        InstrumentControlRow(
            label = stringResource(R.string.input_mag_var),
            valueText = String.format(Locale.US, "%+.1f°", input.magneticVariationDeg),
            minusTag = "btn_mv_minus",
            plusTag = "btn_mv_plus",
            valueTag = "btn_edit_mv",
            onMinus = { viewModel.updateE6BInput(magneticVariationDeg = input.magneticVariationDeg - 1.0) },
            onPlus = { viewModel.updateE6BInput(magneticVariationDeg = input.magneticVariationDeg + 1.0) },
            onTapValue = { activeKeypad = E6BKeypadTarget.MAG_VAR },
        )

        InstrumentControlRow(
            label = stringResource(R.string.input_leg_distance),
            valueText = "${input.distanceNm.roundToInt()} NM",
            minusTag = "btn_dist_minus",
            plusTag = "btn_dist_plus",
            valueTag = "btn_edit_dist",
            onMinus = { viewModel.updateE6BInput(distanceNm = input.distanceNm - 10.0) },
            onPlus = { viewModel.updateE6BInput(distanceNm = input.distanceNm + 10.0) },
            onTapValue = { activeKeypad = E6BKeypadTarget.DISTANCE },
        )

        InstrumentControlRow(
            label = stringResource(R.string.input_fuel_burn),
            valueText = String.format(Locale.US, "%.1f GPH", input.fuelBurnGph),
            minusTag = "btn_burn_minus",
            plusTag = "btn_burn_plus",
            valueTag = "btn_edit_burn",
            onMinus = { viewModel.updateE6BInput(fuelBurnGph = input.fuelBurnGph - 0.5) },
            onPlus = { viewModel.updateE6BInput(fuelBurnGph = input.fuelBurnGph + 0.5) },
            onTapValue = { activeKeypad = E6BKeypadTarget.FUEL_BURN },
        )

        // Waypoint Leg Capture & Share
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = state.fromWaypoint,
                        onValueChange = { viewModel.updateWaypoints(it, state.toWaypoint) },
                        label = { Text(stringResource(R.string.label_from_ident)) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_from_ident"),
                    )
                    OutlinedTextField(
                        value = state.toWaypoint,
                        onValueChange = { viewModel.updateWaypoints(state.fromWaypoint, it) },
                        label = { Text(stringResource(R.string.label_to_ident)) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_to_ident"),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = {
                            val added = viewModel.addCurrentE6BLegToNavlog(
                                isPro = state.entitlement.tier == AppTier.PRO,
                            )
                            if (!added) onRequirePro()
                        },
                        modifier = Modifier
                            .weight(1.3f)
                            .heightIn(min = 48.dp)
                            .testTag("btn_add_navlog_leg"),
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.padding(horizontal = 3.dp))
                        Text(text = stringResource(R.string.action_add_leg))
                    }
                    OutlinedButton(
                        onClick = { viewModel.shareNavlogText(context) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("btn_share_e6b_leg"),
                    ) {
                        Icon(imageVector = Icons.Default.Share, contentDescription = null)
                        Spacer(modifier = Modifier.padding(horizontal = 3.dp))
                        Text(text = stringResource(R.string.action_share))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }

    activeKeypad?.let { target ->
        val cfg = when (target) {
            E6BKeypadTarget.TRUE_COURSE -> KeypadConfig(
                R.string.input_true_course,
                input.trueCourseDeg.roundToInt().toString(),
                "DEG",
                false,
                false,
            )
            E6BKeypadTarget.TAS -> KeypadConfig(
                R.string.input_tas,
                input.trueAirspeedKt.roundToInt().toString(),
                "KTAS",
                false,
                true,
            )
            E6BKeypadTarget.WIND_DIR -> KeypadConfig(
                R.string.input_wind_dir,
                input.windDirDeg.roundToInt().toString(),
                "DEG",
                false,
                false,
            )
            E6BKeypadTarget.WIND_SPD -> KeypadConfig(
                R.string.input_wind_speed,
                input.windSpeedKt.roundToInt().toString(),
                "KT",
                false,
                false,
            )
            E6BKeypadTarget.MAG_VAR -> KeypadConfig(
                R.string.input_mag_var,
                input.magneticVariationDeg.toString(),
                "DEG (E- / W+)",
                true,
                true,
            )
            E6BKeypadTarget.DISTANCE -> KeypadConfig(
                R.string.input_leg_distance,
                input.distanceNm.roundToInt().toString(),
                "NM",
                false,
                true,
            )
            E6BKeypadTarget.FUEL_BURN -> KeypadConfig(
                R.string.input_fuel_burn,
                input.fuelBurnGph.toString(),
                "GPH",
                false,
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
            onConfirm = { num ->
                when (target) {
                    E6BKeypadTarget.TRUE_COURSE -> viewModel.updateE6BInput(trueCourseDeg = num)
                    E6BKeypadTarget.TAS -> viewModel.updateE6BInput(trueAirspeedKt = num)
                    E6BKeypadTarget.WIND_DIR -> viewModel.updateE6BInput(windDirDeg = num)
                    E6BKeypadTarget.WIND_SPD -> viewModel.updateE6BInput(windSpeedKt = num)
                    E6BKeypadTarget.MAG_VAR -> viewModel.updateE6BInput(magneticVariationDeg = num)
                    E6BKeypadTarget.DISTANCE -> viewModel.updateE6BInput(distanceNm = num)
                    E6BKeypadTarget.FUEL_BURN -> viewModel.updateE6BInput(fuelBurnGph = num)
                }
            },
        )
    }
}

private data class KeypadConfig(
    val titleRes: Int,
    val initial: String,
    val unit: String,
    val allowNeg: Boolean,
    val allowDec: Boolean,
)

@Composable
internal fun TelemetryReadoutTile(
    label: String,
    value: String,
    tag: String,
    highlight: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = if (highlight) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(
            1.dp,
            if (highlight) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
            },
        ),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = TelemetryTextStyle.copy(
                    fontSize = MaterialTheme.typography.titleLarge.fontSize,
                ),
                color = if (highlight) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                modifier = Modifier.testTag(tag),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun InstrumentControlRow(
    label: String,
    valueText: String,
    minusTag: String,
    plusTag: String,
    valueTag: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    onTapValue: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag(valueTag)
                        .clickable(onClick = onTapValue),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        text = valueText,
                        style = TelemetryTextStyle.copy(
                            fontSize = MaterialTheme.typography.titleMedium.fontSize,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilledTonalButton(
                    onClick = onMinus,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag(minusTag),
                ) {
                    Text(text = "-", style = TelemetryTextStyle)
                }
                FilledTonalButton(
                    onClick = onPlus,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag(plusTag),
                ) {
                    Text(text = "+", style = TelemetryTextStyle)
                }
            }
        }
    }
}

package com.northfield.winde6b.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import com.northfield.winde6b.R
import com.northfield.winde6b.data.billing.AppTier
import com.northfield.winde6b.domain.AviationMath
import com.northfield.winde6b.domain.WindTriangleInput
import com.northfield.winde6b.ui.theme.TelemetryTextStyle
import com.northfield.winde6b.ui.viewmodel.WindE6BUiState
import com.northfield.winde6b.ui.viewmodel.WindE6BViewModel
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun NavlogProfilesScreen(
    state: WindE6BUiState,
    viewModel: WindE6BViewModel,
    onRequirePro: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isPro = state.entitlement.tier == AppTier.PRO
    var showAddAircraftDialog by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.section_navlog_legs),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )

        if (state.navlogLegs.isEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.empty_navlog_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = stringResource(R.string.empty_navlog_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = { viewModel.addCurrentE6BLegToNavlog(isPro) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("btn_empty_add_leg"),
                    ) {
                        Text(text = stringResource(R.string.action_add_leg))
                    }
                }
            }
        } else {
            var totalNm = 0.0
            var totalMin = 0.0
            var totalGal = 0.0

            state.navlogLegs.forEach { leg ->
                val solved = AviationMath.solveWindTriangle(
                    WindTriangleInput(
                        trueCourseDeg = leg.trueCourseDeg,
                        trueAirspeedKt = leg.tasKt,
                        windDirDeg = leg.windDirDeg,
                        windSpeedKt = leg.windSpeedKt,
                        magneticVariationDeg = leg.magVarDeg,
                        distanceNm = leg.distanceNm,
                        fuelBurnGph = leg.fuelBurnGph,
                    ),
                )
                totalNm += leg.distanceNm
                totalMin += solved.eteMinutes
                totalGal += solved.fuelRequiredGal

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${leg.fromIdent} → ${leg.toIdent}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "MH ${solved.magneticHeadingDeg.toString().padStart(3, '0')}° • " +
                                    "GS ${solved.groundspeedKt.roundToInt()}kt • " +
                                    "${leg.distanceNm.roundToInt()} NM • " +
                                    "${solved.eteMinutes.roundToInt()}m • " +
                                    "${String.format(Locale.US, "%.1f", solved.fuelRequiredGal)} gal",
                                style = TelemetryTextStyle.copy(
                                    fontSize = MaterialTheme.typography.labelMedium.fontSize,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        IconButton(
                            onClick = { viewModel.deleteNavlogLeg(leg.id) },
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = stringResource(R.string.action_delete_leg),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(
                        R.string.navlog_totals_line,
                        totalNm.roundToInt(),
                        totalMin.roundToInt(),
                        String.format(Locale.US, "%.1f", totalGal),
                    ),
                    style = TelemetryTextStyle,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        // Export Actions Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = { viewModel.shareNavlogCsv(context) },
                enabled = state.navlogLegs.isNotEmpty(),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("btn_share_navlog_csv"),
            ) {
                Icon(imageVector = Icons.Default.Share, contentDescription = null)
                Spacer(modifier = Modifier.padding(horizontal = 3.dp))
                Text(text = stringResource(R.string.action_export_csv))
            }
            Button(
                onClick = {
                    if (isPro) viewModel.exportNavlogPdf(context) else onRequirePro()
                },
                enabled = state.navlogLegs.isNotEmpty() || !isPro,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("btn_export_pdf"),
            ) {
                Icon(imageVector = Icons.Default.PictureAsPdf, contentDescription = null)
                Spacer(modifier = Modifier.padding(horizontal = 3.dp))
                Text(text = stringResource(R.string.action_export_pdf))
            }
        }

        // Aircraft POH Performance Profiles
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.section_aircraft_profiles),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            OutlinedButton(
                onClick = {
                    if (isPro) showAddAircraftDialog = true else onRequirePro()
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("btn_add_aircraft_profile"),
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.padding(horizontal = 2.dp))
                Text(text = stringResource(R.string.action_add_aircraft))
            }
        }

        state.aircraftProfiles.forEach { profile ->
            val selected = profile.id == state.activeAircraft?.id
            Surface(
                color = if (selected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                    },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (profile.isDefault || isPro) {
                            viewModel.selectAircraftProfile(profile)
                        } else {
                            onRequirePro()
                        }
                    },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${profile.name} (${profile.tailNumber})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${profile.cruiseTasKt.roundToInt()} KTAS • ${profile.fuelBurnGph} GPH • " +
                                "${profile.climbRateFpm} FPM • Max XW ${profile.maxCrosswindKt} kt",
                            style = TelemetryTextStyle.copy(
                                fontSize = MaterialTheme.typography.labelMedium.fontSize,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (selected) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }

    if (showAddAircraftDialog) {
        var name by rememberSaveable { mutableStateOf("") }
        var tail by rememberSaveable { mutableStateOf("N412WE") }
        var tas by rememberSaveable { mutableStateOf("135") }
        var burn by rememberSaveable { mutableStateOf("11.0") }

        AlertDialog(
            onDismissRequest = { showAddAircraftDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.dialog_new_aircraft_title),
                    modifier = Modifier.semantics { testTagsAsResourceId = true },
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { testTagsAsResourceId = true },
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(stringResource(R.string.field_aircraft_name)) },
                        singleLine = true,
                        modifier = Modifier.testTag("input_aircraft_name"),
                    )
                    OutlinedTextField(
                        value = tail,
                        onValueChange = { tail = it },
                        label = { Text(stringResource(R.string.field_tail_number)) },
                        singleLine = true,
                        modifier = Modifier.testTag("input_tail_number"),
                    )
                    OutlinedTextField(
                        value = tas,
                        onValueChange = { tas = it },
                        label = { Text(stringResource(R.string.input_tas)) },
                        singleLine = true,
                        modifier = Modifier.testTag("input_aircraft_tas"),
                    )
                    OutlinedTextField(
                        value = burn,
                        onValueChange = { burn = it },
                        label = { Text(stringResource(R.string.input_fuel_burn)) },
                        singleLine = true,
                        modifier = Modifier.testTag("input_aircraft_burn"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveCustomAircraftProfile(
                            name = name,
                            tailNumber = tail,
                            cruiseTasKt = tas.toDoubleOrNull() ?: 120.0,
                            fuelBurnGph = burn.toDoubleOrNull() ?: 10.0,
                            climbRateFpm = 800,
                            maxCrosswindKt = 17,
                        )
                        showAddAircraftDialog = false
                    },
                    modifier = Modifier
                        .semantics { testTagsAsResourceId = true }
                        .testTag("btn_save_aircraft"),
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddAircraftDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

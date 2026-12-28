package com.northfield.winde6b.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.northfield.winde6b.R
import com.northfield.winde6b.data.billing.AppTier
import com.northfield.winde6b.domain.FlightCategory
import com.northfield.winde6b.ui.theme.IfrRed
import com.northfield.winde6b.ui.theme.LifrMagenta
import com.northfield.winde6b.ui.theme.MvfrBlue
import com.northfield.winde6b.ui.theme.TelemetryTextStyle
import com.northfield.winde6b.ui.theme.UnknownSlate
import com.northfield.winde6b.ui.theme.VfrGreen
import com.northfield.winde6b.ui.viewmodel.WindE6BUiState
import com.northfield.winde6b.ui.viewmodel.WindE6BViewModel
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MetarTafScreen(
    state: WindE6BUiState,
    viewModel: WindE6BViewModel,
    onRequirePro: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val decoded = state.decodedMetar
    val catColor = when (decoded.flightCategory) {
        FlightCategory.VFR -> VfrGreen
        FlightCategory.MVFR -> MvfrBlue
        FlightCategory.IFR -> IfrRed
        FlightCategory.LIFR -> LifrMagenta
        FlightCategory.UNKNOWN -> UnknownSlate
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Sample METAR / TAF Presets
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = state.rawMetarInput == WindE6BUiState.SAMPLE_METAR_VFR,
                onClick = { viewModel.decodeMetar(WindE6BUiState.SAMPLE_METAR_VFR) },
                label = { Text("KOSH VFR") },
                modifier = Modifier.testTag("btn_sample_vfr"),
            )
            FilterChip(
                selected = state.rawMetarInput == WindE6BUiState.SAMPLE_METAR_IFR,
                onClick = { viewModel.decodeMetar(WindE6BUiState.SAMPLE_METAR_IFR) },
                label = { Text("KJFK IFR") },
                modifier = Modifier.testTag("btn_sample_ifr"),
            )
            FilterChip(
                selected = state.rawMetarInput == WindE6BUiState.SAMPLE_METAR_HIGH_DA,
                onClick = { viewModel.decodeMetar(WindE6BUiState.SAMPLE_METAR_HIGH_DA) },
                label = { Text("KDEN High DA") },
                modifier = Modifier.testTag("btn_sample_high_da"),
            )
            FilterChip(
                selected = state.rawMetarInput == WindE6BUiState.SAMPLE_TAF,
                onClick = { viewModel.decodeMetar(WindE6BUiState.SAMPLE_TAF) },
                label = { Text("EGLL TAF") },
                modifier = Modifier.testTag("btn_sample_taf"),
            )
        }

        OutlinedTextField(
            value = state.rawMetarInput,
            onValueChange = viewModel::updateMetarInput,
            label = { Text(stringResource(R.string.input_metar_raw)) },
            textStyle = TelemetryTextStyle.copy(
                fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                color = MaterialTheme.colorScheme.onSurface,
            ),
            minLines = 3,
            maxLines = 5,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_metar_raw"),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = { viewModel.decodeMetar() },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("btn_decode_metar"),
            ) {
                Text(text = stringResource(R.string.action_decode_metar))
            }
            OutlinedButton(
                onClick = { viewModel.applyDecodedMetarToInstruments() },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("btn_load_metar_to_e6b"),
            ) {
                Icon(imageVector = Icons.Default.Sync, contentDescription = null)
                Spacer(modifier = Modifier.padding(horizontal = 3.dp))
                Text(text = stringResource(R.string.action_apply_to_e6b))
            }
        }

        // Decoded Flight Category Header
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.5.dp, catColor),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "${decoded.reportType} • ${decoded.stationId}",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = decoded.observationTimeUtc,
                        style = TelemetryTextStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    color = catColor,
                    shape = MaterialTheme.shapes.small,
                ) {
                    Text(
                        text = decoded.flightCategory.name,
                        style = TelemetryTextStyle,
                        color = Color.White,
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("txt_flight_category"),
                    )
                }
            }
        }

        // Decoded Grid
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            maxItemsInEachRow = 2,
        ) {
            val windLabel = buildString {
                if (decoded.isWindVariable) {
                    append("VRB")
                } else {
                    append((decoded.windDirectionDeg ?: 0).toString().padStart(3, '0'))
                    append("°")
                }
                append(" @ ${decoded.windSpeedKt ?: 0} KT")
                decoded.windGustKt?.let { append(" G$it") }
            }
            TelemetryReadoutTile(
                label = stringResource(R.string.label_surface_wind),
                value = windLabel,
                tag = "txt_metar_wind",
                highlight = false,
                modifier = Modifier.weight(1f),
            )
            TelemetryReadoutTile(
                label = stringResource(R.string.label_visibility),
                value = decoded.visibilityDisplay,
                tag = "txt_metar_vis",
                highlight = false,
                modifier = Modifier.weight(1f),
            )
            TelemetryReadoutTile(
                label = stringResource(R.string.label_ceiling),
                value = decoded.ceilingAglFt?.let { "$it FT AGL" } ?: stringResource(R.string.label_unlimited),
                tag = "txt_metar_ceiling",
                highlight = false,
                modifier = Modifier.weight(1f),
            )
            TelemetryReadoutTile(
                label = stringResource(R.string.label_temp_dew),
                value = "${decoded.temperatureC ?: "--"}°C / ${decoded.dewpointC ?: "--"}°C",
                tag = "txt_metar_temp",
                highlight = false,
                modifier = Modifier.weight(1f),
            )
            TelemetryReadoutTile(
                label = stringResource(R.string.input_altimeter),
                value = decoded.altimeterInHg?.let {
                    String.format(Locale.US, "%.2f inHg", it)
                } ?: decoded.altimeterHpa?.let { "$it hPa" } ?: "--",
                tag = "txt_metar_altimeter",
                highlight = false,
                modifier = Modifier.weight(1f),
            )
            TelemetryReadoutTile(
                label = stringResource(R.string.label_weather_wx),
                value = decoded.weatherPhenomena.ifEmpty { listOf("NSW") }.joinToString(" "),
                tag = "txt_metar_wx",
                highlight = false,
                modifier = Modifier.weight(1f),
            )
        }

        if (decoded.cloudLayers.isNotEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.label_cloud_layers),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = decoded.cloudLayers.joinToString(" • ") { layer ->
                            val base = layer.baseAglFt?.let { "${it}ft" } ?: ""
                            val mod = layer.modifier ?: ""
                            "${layer.coverage} $base $mod".trim()
                        },
                        style = TelemetryTextStyle,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        if (decoded.tafPeriods.isNotEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.label_taf_periods),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    decoded.tafPeriods.forEach { period ->
                        Text(
                            text = "${period.indicator}: ${period.windSummary ?: "--"} • " +
                                (period.visibilityText ?: "--"),
                            style = TelemetryTextStyle,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }

        // Pro Firebase AI Logic Pre-Flight Weather & Checkride Oral Briefer
        val isPro = state.entitlement.tier == AppTier.PRO
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = if (isPro) Icons.Default.AutoAwesome else Icons.Default.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                    )
                    Text(
                        text = stringResource(R.string.ai_briefer_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Text(
                    text = stringResource(R.string.ai_briefer_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Button(
                    onClick = {
                        if (isPro) viewModel.generateAiPreFlightBriefing() else onRequirePro()
                    },
                    enabled = !state.isGeneratingBriefing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("btn_ai_briefing"),
                ) {
                    if (state.isGeneratingBriefing) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(end = 8.dp),
                        )
                    }
                    Text(
                        text = if (isPro) {
                            stringResource(R.string.action_run_ai_briefer)
                        } else {
                            stringResource(R.string.action_unlock_ai_briefer)
                        },
                    )
                }

                state.aiBriefing?.let { briefing ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("card_ai_briefing_output"),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "${briefing.overallRisk} • ${state.aiBriefingSource ?: ""}",
                                style = TelemetryTextStyle,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(text = briefing.weatherSummary, style = MaterialTheme.typography.bodyMedium)
                            Text(text = briefing.icingAssessment, style = MaterialTheme.typography.bodyMedium)
                            Text(text = briefing.crosswindAssessment, style = MaterialTheme.typography.bodyMedium)
                            Text(text = briefing.densityAltitudeCallout, style = MaterialTheme.typography.bodyMedium)
                            briefing.checkrideOralPrompts.forEach { qa ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = "Q: ${qa.question}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.secondary,
                                        )
                                        Text(
                                            text = qa.expectedBriefAnswer,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }
}

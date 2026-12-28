package com.northfield.winde6b.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.northfield.winde6b.data.local.FuelUnit
import com.northfield.winde6b.data.local.PressureUnit
import com.northfield.winde6b.data.local.TemperatureUnit
import com.northfield.winde6b.data.local.ThemePreference
import com.northfield.winde6b.ui.viewmodel.WindE6BUiState
import com.northfield.winde6b.ui.viewmodel.WindE6BViewModel

private const val PRIVACY_POLICY_URL =
    "https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#wind-e6b"

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalComposeUiApi::class)
@Composable
fun SettingsSheet(
    state: WindE6BUiState,
    viewModel: WindE6BViewModel,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val prefs = state.preferences
    val sync = state.syncStatus

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.importBackupJson(context, uri)
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { testTagsAsResourceId = true }
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineMedium,
                )
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("btn_close_settings"),
                ) {
                    Text(text = stringResource(R.string.action_close))
                }
            }

            // Theme selector
            Text(text = stringResource(R.string.settings_theme), style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = prefs.theme == ThemePreference.DARK_COCKPIT,
                    onClick = { viewModel.setTheme(ThemePreference.DARK_COCKPIT) },
                    label = { Text(stringResource(R.string.theme_dark_cockpit)) },
                )
                FilterChip(
                    selected = prefs.theme == ThemePreference.LIGHT_KNEEBOARD,
                    onClick = { viewModel.setTheme(ThemePreference.LIGHT_KNEEBOARD) },
                    label = { Text(stringResource(R.string.theme_light_kneeboard)) },
                )
                FilterChip(
                    selected = prefs.theme == ThemePreference.SYSTEM,
                    onClick = { viewModel.setTheme(ThemePreference.SYSTEM) },
                    label = { Text(stringResource(R.string.theme_system)) },
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.settings_dynamic_color),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = prefs.dynamicColor,
                    onCheckedChange = viewModel::setDynamicColor,
                )
            }

            // Aviation Units
            Text(text = stringResource(R.string.settings_units), style = MaterialTheme.typography.titleMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = prefs.pressureUnit == PressureUnit.INHG,
                    onClick = { viewModel.setPressureUnit(PressureUnit.INHG) },
                    label = { Text("inHg") },
                )
                FilterChip(
                    selected = prefs.pressureUnit == PressureUnit.HPA,
                    onClick = { viewModel.setPressureUnit(PressureUnit.HPA) },
                    label = { Text("hPa") },
                )
                FilterChip(
                    selected = prefs.temperatureUnit == TemperatureUnit.CELSIUS,
                    onClick = { viewModel.setTemperatureUnit(TemperatureUnit.CELSIUS) },
                    label = { Text("°C") },
                )
                FilterChip(
                    selected = prefs.temperatureUnit == TemperatureUnit.FAHRENHEIT,
                    onClick = { viewModel.setTemperatureUnit(TemperatureUnit.FAHRENHEIT) },
                    label = { Text("°F") },
                )
                FilterChip(
                    selected = prefs.fuelUnit == FuelUnit.GALLONS,
                    onClick = { viewModel.setFuelUnit(FuelUnit.GALLONS) },
                    label = { Text("GAL") },
                )
                FilterChip(
                    selected = prefs.fuelUnit == FuelUnit.LITERS,
                    onClick = { viewModel.setFuelUnit(FuelUnit.LITERS) },
                    label = { Text("L") },
                )
            }

            // Optional Cloud Sync
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.settings_cloud_sync),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = sync.signedInEmail ?: sync.lastSyncLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    sync.errorMessage?.let { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (sync.signedInUid == null) {
                            Button(
                                onClick = { viewModel.signInWithGoogle(context) },
                                enabled = sync.firebaseAvailable,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_google_signin"),
                            ) {
                                Text(stringResource(R.string.action_google_signin))
                            }
                        } else {
                            Button(
                                onClick = { viewModel.syncCloudNow() },
                                enabled = !sync.isSyncing,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_sync_now"),
                            ) {
                                Text(stringResource(R.string.action_sync_now))
                            }
                            OutlinedButton(
                                onClick = { viewModel.signOut() },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_signout"),
                            ) {
                                Text(stringResource(R.string.action_signout))
                            }
                        }
                    }
                }
            }

            // JSON Backup & Restore
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { viewModel.exportBackupJson(context) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("btn_export_json"),
                ) {
                    Text(stringResource(R.string.action_export_json))
                }
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("btn_import_json"),
                ) {
                    Text(stringResource(R.string.action_import_json))
                }
            }

            // Privacy Policy & Aviation Disclaimer
            OutlinedButton(
                onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_POLICY_URL)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    runCatching { context.startActivity(intent) }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) {
                Text(text = stringResource(R.string.action_privacy_policy))
            }

            Text(
                text = stringResource(R.string.aviation_disclaimer),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

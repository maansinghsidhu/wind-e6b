package com.northfield.winde6b.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import com.northfield.winde6b.R
import com.northfield.winde6b.ui.theme.TelemetryTextStyle

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun AviationKeypadSheet(
    title: String,
    initialValue: String,
    unitLabel: String,
    allowNegative: Boolean,
    allowDecimal: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit,
) {
    var buffer by rememberSaveable(initialValue) { mutableStateOf(initialValue) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { testTagsAsResourceId = true }
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = buffer.ifEmpty { "0" },
                        style = TelemetryTextStyle.copy(
                            fontSize = MaterialTheme.typography.headlineMedium.fontSize,
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("txt_keypad_buffer"),
                    )
                    Text(
                        text = unitLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            val rows = listOf(
                listOf("7", "8", "9"),
                listOf("4", "5", "6"),
                listOf("1", "2", "3"),
            )
            rows.forEach { rowDigits ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowDigits.forEach { digit ->
                        FilledTonalButton(
                            onClick = {
                                buffer = if (buffer == "0") digit else buffer + digit
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .testTag("key_$digit"),
                        ) {
                            Text(text = digit, style = TelemetryTextStyle)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalButton(
                    onClick = {
                        if (allowNegative) {
                            buffer = if (buffer.startsWith("-")) buffer.drop(1) else "-$buffer"
                        }
                    },
                    enabled = allowNegative,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .testTag("key_negate"),
                ) {
                    Text(text = "±", style = TelemetryTextStyle)
                }

                FilledTonalButton(
                    onClick = {
                        buffer = if (buffer == "0") "0" else "${buffer}0"
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .testTag("key_0"),
                ) {
                    Text(text = "0", style = TelemetryTextStyle)
                }

                FilledTonalButton(
                    onClick = {
                        if (allowDecimal && !buffer.contains(".")) {
                            buffer = if (buffer.isEmpty() || buffer == "-") "${buffer}0." else "$buffer."
                        }
                    },
                    enabled = allowDecimal,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .testTag("key_dot"),
                ) {
                    Text(text = ".", style = TelemetryTextStyle)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { buffer = "" },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("key_clear"),
                ) {
                    Text(text = stringResource(R.string.action_clear))
                }
                OutlinedButton(
                    onClick = {
                        if (buffer.isNotEmpty()) {
                            buffer = buffer.dropLast(1)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("key_backspace"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                        contentDescription = stringResource(R.string.action_backspace),
                    )
                }
                Button(
                    onClick = {
                        val parsed = buffer.toDoubleOrNull()
                        if (parsed != null) {
                            onConfirm(parsed)
                        }
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = 48.dp)
                        .testTag("key_apply"),
                ) {
                    Text(text = stringResource(R.string.action_apply))
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

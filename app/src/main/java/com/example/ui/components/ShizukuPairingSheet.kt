package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeveloperMode
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.theme.TelemetryMonoFamily
import com.example.util.ShizukuHelper
import com.example.util.ShizukuMode
import com.example.util.ShizukuStatusSnapshot

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShizukuPairingSheet(
    selectedMode: ShizukuMode,
    status: ShizukuStatusSnapshot,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSelectMode: (ShizukuMode) -> Unit,
    onRefreshStatus: () -> Unit,
    onOpenDeveloperOptions: () -> Unit,
    onOpenShizukuOrGuide: () -> Unit,
    onProbeRoot: () -> Unit,
    onStartShizukuViaRoot: () -> Unit,
    onCopiedCommand: (String) -> Unit,
) {
    val semantic = LocalSemanticColors.current
    val clipboard = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Shizuku & elevated pairing",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Optional Wireless Debugging or Root bridge for stronger keep-alive diagnostics.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedButton(
                    onClick = onRefreshStatus,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Refresh status", modifier = Modifier.size(18.dp))
                }
            }

            // Detected Status Summary Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatusLine(
                        label = "Shizuku app",
                        value = if (status.shizukuInstalled) {
                            "Installed${status.shizukuVersionName?.let { " (v$it)" } ?: ""}"
                        } else {
                            "Not installed"
                        },
                        isPositive = status.shizukuInstalled,
                    )
                    StatusLine(
                        label = "Wireless debugging",
                        value = when (status.wirelessDebugEnabled) {
                            true -> "Enabled"
                            false -> "Off"
                            null -> "Android 11+ or restricted"
                        },
                        isPositive = status.wirelessDebugEnabled == true,
                    )
                    StatusLine(
                        label = "Root (su binary)",
                        value = if (status.rootBinaryDetected) {
                            "Detected (${status.rootBinaryPath ?: "su"})"
                        } else {
                            "Not rooted"
                        },
                        isPositive = status.rootBinaryDetected,
                    )
                    status.lastProbeOutput?.let { out ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = out,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = TelemetryMonoFamily),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }
                }
            }

            // Mode Selection
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Pairing mode",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ShizukuMode.entries.forEach { mode ->
                    val selected = mode == selectedMode
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectMode(mode) }
                            .testTag("shizuku_mode_${mode.name.lowercase()}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            RadioButton(selected = selected, onClick = { onSelectMode(mode) })
                            Column(modifier = Modifier.weight(1f)) {
                                Text(mode.label, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    mode.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // Wireless Debugging Guide Card
            if (selectedMode == ShizukuMode.WIRELESS_DEBUG || selectedMode == ShizukuMode.NONE) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                            Icon(Icons.Outlined.Wifi, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Pair via Wireless Debugging", style = MaterialTheme.typography.titleSmall)
                        }
                        Text(
                            text = "1. Open Developer Options and turn ON Wireless debugging.\n2. Inside Shizuku, tap Pairing → Enter the 6-digit pairing code.\n3. Tap Start in Shizuku (or run the ADB command below).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        CommandCopyBox(
                            command = ShizukuHelper.WIRELESS_ADB_START_CMD,
                            onCopy = {
                                clipboard.setText(AnnotatedString(ShizukuHelper.WIRELESS_ADB_START_CMD))
                                onCopiedCommand("Wireless ADB start command copied")
                            },
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = onOpenDeveloperOptions,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Outlined.DeveloperMode, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Dev options")
                            }
                            Button(
                                onClick = onOpenShizukuOrGuide,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (status.shizukuInstalled) "Open Shizuku" else "Get Shizuku")
                            }
                        }
                    }
                }
            }

            // Root Pairing Card
            if (selectedMode == ShizukuMode.ROOT || status.rootBinaryDetected) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (status.rootBinaryDetected) {
                        semantic.warningContainer.copy(alpha = 0.35f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = BorderStroke(
                        1.dp,
                        if (status.rootBinaryDetected) semantic.warning.copy(alpha = 0.5f)
                        else MaterialTheme.colorScheme.outlineVariant,
                    ),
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
                            Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, tint = semantic.warning)
                            Text("Root (Magisk / KernelSU / APatch)", style = MaterialTheme.typography.titleSmall)
                        }
                        Text(
                            text = if (status.rootBinaryDetected) {
                                "Root binary detected. Tap Test root to prompt your root manager, or start Shizuku directly via su."
                            } else {
                                "No su binary detected on this device. Use Wireless Debugging pairing instead, or enable root access first."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        CommandCopyBox(
                            command = ShizukuHelper.ROOT_START_CMD,
                            onCopy = {
                                clipboard.setText(AnnotatedString(ShizukuHelper.ROOT_START_CMD))
                                onCopiedCommand("Root start command copied")
                            },
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = onProbeRoot,
                                enabled = !isBusy,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("shizuku_probe_root_button"),
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                } else {
                                    Icon(Icons.Outlined.Terminal, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Test root")
                                }
                            }
                            Button(
                                onClick = onStartShizukuViaRoot,
                                enabled = !isBusy && status.shizukuInstalled && status.rootBinaryDetected,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                            ) {
                                Text("Start via root")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusLine(
    label: String,
    value: String,
    isPositive: Boolean,
) {
    val semantic = LocalSemanticColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (isPositive) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = semantic.allowed,
                    modifier = Modifier.size(14.dp),
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall,
                color = if (isPositive) semantic.allowed else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun CommandCopyBox(
    command: String,
    onCopy: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onCopy),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = command,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = TelemetryMonoFamily),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = Icons.Outlined.ContentCopy,
                contentDescription = "Copy command",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

package com.sameer.deletedmessageviewer.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.sameer.deletedmessageviewer.data.model.SupportedPackages
import com.sameer.deletedmessageviewer.data.model.ThemeMode
import com.sameer.deletedmessageviewer.data.model.UserPreferences
import com.sameer.deletedmessageviewer.ui.SystemStatusUiState
import com.sameer.deletedmessageviewer.ui.components.ConfirmActionDialog

@Composable
fun SettingsScreen(
    systemStatus: SystemStatusUiState,
    preferences: UserPreferences,
    totalCount: Int,
    onMonitoringToggle: (Boolean) -> Unit,
    onWhatsappToggle: (Boolean) -> Unit,
    onWhatsappBusinessToggle: (Boolean) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onClearAllHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showClearDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .testTag("settings_screen")
        ) {
            item {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            // Monitoring
            item {
                SettingsSectionCard(title = stringResource(R.string.settings_section_monitoring)) {
                    ToggleRow(
                        title = stringResource(R.string.settings_monitoring_toggle),
                        subtitle = stringResource(R.string.settings_monitoring_toggle_desc),
                        checked = preferences.monitoringEnabled,
                        onCheckedChange = onMonitoringToggle,
                        testTag = "settings_monitoring_switch"
                    )
                }
            }

            // Supported packages
            item {
                SettingsSectionCard(title = stringResource(R.string.settings_section_packages)) {
                    PackageToggleRow(
                        title = stringResource(R.string.settings_whatsapp_title),
                        packageName = SupportedPackages.WHATSAPP,
                        isInstalled = systemStatus.isWhatsappInstalled,
                        checked = preferences.whatsappEnabled,
                        enabled = preferences.monitoringEnabled,
                        onCheckedChange = onWhatsappToggle,
                        testTag = "settings_whatsapp_switch"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    PackageToggleRow(
                        title = stringResource(R.string.settings_whatsapp_business_title),
                        packageName = SupportedPackages.WHATSAPP_BUSINESS,
                        isInstalled = systemStatus.isWhatsappBusinessInstalled,
                        checked = preferences.whatsappBusinessEnabled,
                        enabled = preferences.monitoringEnabled,
                        onCheckedChange = onWhatsappBusinessToggle,
                        testTag = "settings_whatsapp_business_switch"
                    )
                }
            }

            // Appearance
            item {
                SettingsSectionCard(title = stringResource(R.string.settings_section_appearance)) {
                    val options = listOf(
                        ThemeMode.SYSTEM to stringResource(R.string.settings_theme_system),
                        ThemeMode.LIGHT to stringResource(R.string.settings_theme_light),
                        ThemeMode.DARK to stringResource(R.string.settings_theme_dark)
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        options.forEachIndexed { index, (mode, label) ->
                            SegmentedButton(
                                selected = preferences.themeMode == mode,
                                onClick = { onThemeModeChange(mode) },
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                                modifier = Modifier.testTag("settings_theme_${mode.name.lowercase()}")
                            ) {
                                Text(label, maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Storage & Clear History
            item {
                SettingsSectionCard(title = stringResource(R.string.settings_section_data)) {
                    Text(
                        text = stringResource(R.string.settings_storage_summary),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { showClearDialog = true },
                        enabled = totalCount > 0,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_clear_history_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteSweep,
                            contentDescription = null,
                            tint = if (totalCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline
                        )
                        Text(
                            text = "  ${stringResource(R.string.settings_clear_history_title)} ($totalCount)",
                            color = if (totalCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }

            // Privacy Guarantee
            item {
                SettingsSectionCard(title = stringResource(R.string.settings_section_privacy)) {
                    Text(
                        text = stringResource(R.string.settings_privacy_items),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Limitations
            item {
                SettingsSectionCard(title = stringResource(R.string.settings_section_limitations)) {
                    Text(
                        text = stringResource(R.string.settings_limitations_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // About
            item {
                SettingsSectionCard(title = stringResource(R.string.settings_section_about)) {
                    AboutRow(
                        label = stringResource(R.string.settings_about_version),
                        value = systemStatus.appVersion
                    )
                    AboutRow(
                        label = stringResource(R.string.settings_about_package),
                        value = "com.sameer.deletedmessageviewer"
                    )
                    AboutRow(
                        label = stringResource(R.string.settings_about_storage),
                        value = stringResource(R.string.settings_about_storage_value)
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (showClearDialog) {
        ConfirmActionDialog(
            title = stringResource(R.string.history_clear_dialog_title),
            body = stringResource(R.string.history_clear_dialog_body),
            confirmLabel = stringResource(R.string.action_clear_all),
            onConfirm = {
                onClearAllHistory()
                showClearDialog = false
            },
            onDismiss = { showClearDialog = false }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun PackageToggleRow(
    title: String,
    packageName: String,
    isInstalled: Boolean,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = packageName,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = stringResource(
                    if (isInstalled) R.string.settings_installed
                    else R.string.settings_not_installed
                ),
                style = MaterialTheme.typography.labelSmall,
                color = if (isInstalled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun AboutRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

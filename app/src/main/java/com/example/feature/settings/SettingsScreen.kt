package com.example.feature.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.SettingsApplications
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.common.LocalizedLabels
import com.example.core.database.entity.AppSettingsEntity
import com.example.core.telephony.SamsungDeviceCompatibilityHelper
import com.example.feature.components.OneUiCard
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    settings: AppSettingsEntity,
    onSetLanguage: (String) -> Unit,
    onUpdateSettings: ((AppSettingsEntity) -> AppSettingsEntity) -> Unit,
    onExportBackupJson: suspend () -> String,
    onImportBackupJson: (String) -> Unit,
    onDeleteAllData: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var providerUrlDraft by remember(settings.customProviderUrl) {
        mutableStateOf(settings.customProviderUrl)
    }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val payload = onExportBackupJson()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(payload.toByteArray(Charsets.UTF_8))
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val content = context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader().readText()
            }
            if (content != null) {
                onImportBackupJson(content)
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(stringResource(R.string.nav_settings), style = MaterialTheme.typography.headlineMedium)
        }

        // Language & Appearance (Vietnamese primary, English secondary)
        item {
            OneUiCard {
                Text(stringResource(R.string.language_label), style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = settings.languageCode != "en",
                        onClick = { onSetLanguage("vi") },
                        label = { Text(stringResource(R.string.language_vi)) },
                        modifier = Modifier.testTag("lang_vi_chip")
                    )
                    FilterChip(
                        selected = settings.languageCode == "en",
                        onClick = { onSetLanguage("en") },
                        label = { Text(stringResource(R.string.language_en)) },
                        modifier = Modifier.testTag("lang_en_chip")
                    )
                }

                Text(stringResource(R.string.theme_label), style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("SYSTEM", "LIGHT", "DARK").forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onUpdateSettings { it.copy(themeMode = mode) } },
                            label = { Text(stringResource(LocalizedLabels.themeModeRes(mode))) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.dynamic_color_label), modifier = Modifier.weight(1f))
                    Switch(
                        checked = settings.dynamicColorEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(dynamicColorEnabled = v) } }
                    )
                }
            }
        }

        // Privacy & Optional Remote Provider
        item {
            OneUiCard {
                Text(stringResource(R.string.privacy_and_network), style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(R.string.consent_remote_lookup),
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = settings.privacyConsentGiven,
                        onCheckedChange = { v ->
                            onUpdateSettings {
                                it.copy(
                                    privacyConsentGiven = v,
                                    onlineLookupEnabled = if (!v) false else it.onlineLookupEnabled,
                                    autoSyncEnabled = if (!v) false else it.autoSyncEnabled
                                )
                            }
                        }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.enable_online_lookup), modifier = Modifier.weight(1f))
                    Switch(
                        checked = settings.onlineLookupEnabled,
                        enabled = settings.privacyConsentGiven,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(onlineLookupEnabled = v) } }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.enable_auto_sync), modifier = Modifier.weight(1f))
                    Switch(
                        checked = settings.autoSyncEnabled,
                        enabled = settings.privacyConsentGiven,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(autoSyncEnabled = v) } }
                    )
                }
                OutlinedTextField(
                    value = providerUrlDraft,
                    onValueChange = { providerUrlDraft = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.remote_url_label)) },
                    singleLine = true
                )
                OutlinedButton(
                    onClick = {
                        onUpdateSettings { it.copy(customProviderUrl = providerUrlDraft.trim()) }
                    }
                ) {
                    Text(stringResource(R.string.btn_save_endpoint))
                }
            }
        }

        // Samsung One UI Deep Links
        item {
            OneUiCard {
                Text(stringResource(R.string.samsung_system_links), style = MaterialTheme.typography.titleMedium)
                OutlinedButton(
                    onClick = {
                        context.startActivity(SamsungDeviceCompatibilityHelper.createDefaultAppsSettingsIntent())
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.SettingsApplications, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.btn_default_caller_id_app))
                }
                OutlinedButton(
                    onClick = {
                        context.startActivity(SamsungDeviceCompatibilityHelper.createBatteryOptimizationSettingsIntent())
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.BatteryStd, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.btn_battery_optimization))
                }
                OutlinedButton(
                    onClick = {
                        context.startActivity(SamsungDeviceCompatibilityHelper.createAppDetailsSettingsIntent(context))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.btn_app_info_permissions))
                }
            }
        }

        // Backup & Data Deletion
        item {
            OneUiCard {
                Text(stringResource(R.string.backup_and_restore), style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { exportLauncher.launch("sscm_backup.json") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Upload, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.export_backup))
                    }
                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("application/json")) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.import_backup))
                    }
                }
                OutlinedButton(
                    onClick = { showPrivacyDialog = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Policy, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.privacy_policy_title))
                }
                Button(
                    onClick = { showDeleteConfirmDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("delete_all_data_button")
                ) {
                    Icon(Icons.Filled.DeleteForever, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.delete_all_data))
                }
            }
        }
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text(stringResource(R.string.privacy_policy_title)) },
            text = { Text(stringResource(R.string.privacy_policy_body)) },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text(stringResource(R.string.btn_close))
                }
            }
        )
    }

    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text(stringResource(R.string.dialog_erase_title)) },
            text = { Text(stringResource(R.string.dialog_erase_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteAllData()
                        showDeleteConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text(stringResource(R.string.btn_erase_everything)) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }
}

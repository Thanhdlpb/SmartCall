package com.example.feature.spamprotection

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.core.database.entity.UserRuleEntity
import com.example.core.domain.model.BlockingMode
import com.example.core.domain.model.RuleAction
import com.example.core.domain.model.ScreeningDecision
import com.example.core.domain.model.UserRuleType
import com.example.feature.components.CategoryBadge
import com.example.feature.components.OneUiCard
import com.example.feature.components.formatActionLabel
import kotlin.math.roundToInt

@Composable
fun SpamProtectionScreen(
    settings: AppSettingsEntity,
    rules: List<UserRuleEntity>,
    dryRunDecision: ScreeningDecision?,
    onToggleProtection: (Boolean) -> Unit,
    onUpdateBlockingMode: (BlockingMode) -> Unit,
    onUpdateSensitivity: (Float) -> Unit,
    onUpdateSettings: ((AppSettingsEntity) -> AppSettingsEntity) -> Unit,
    onAddRule: (String, UserRuleType, String, RuleAction) -> Unit,
    onToggleRule: (Long, Boolean) -> Unit,
    onDeleteRule: (Long) -> Unit,
    onRunDryTest: (String) -> Unit
) {
    val context = LocalContext.current
    var showAddRuleDialog by remember { mutableStateOf(false) }
    var dryRunNumber by remember { mutableStateOf("0901234567") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(stringResource(R.string.nav_protect), style = MaterialTheme.typography.headlineMedium)
        }

        // Master Toggle + Blocking Mode
        item {
            OneUiCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(R.string.master_protection),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = settings.protectionEnabled,
                        onCheckedChange = onToggleProtection,
                        modifier = Modifier.testTag("protect_master_switch")
                    )
                }

                Text(stringResource(R.string.blocking_mode), style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BlockingMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.blockingMode == mode,
                            onClick = { onUpdateBlockingMode(mode) },
                            label = { Text(stringResource(LocalizedLabels.blockingModeRes(mode))) }
                        )
                    }
                }

                Text(
                    text = stringResource(
                        R.string.sensitivity_label,
                        (settings.sensitivityLevel * 100).roundToInt()
                    ),
                    style = MaterialTheme.typography.titleMedium
                )
                Slider(
                    value = settings.sensitivityLevel,
                    onValueChange = onUpdateSensitivity,
                    valueRange = 0.3f..0.9f
                )
            }
        }

        // Category Switches
        item {
            OneUiCard {
                Text(stringResource(R.string.category_switches), style = MaterialTheme.typography.titleMedium)
                SettingSwitchRow(
                    title = stringResource(R.string.switch_block_scam),
                    checked = settings.blockScam,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(blockScam = v) } }
                )
                SettingSwitchRow(
                    title = stringResource(R.string.switch_block_known_spam),
                    checked = settings.blockKnownSpam,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(blockKnownSpam = v) } }
                )
                SettingSwitchRow(
                    title = stringResource(R.string.switch_block_telemarketing),
                    checked = settings.blockTelemarketing,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(blockTelemarketing = v) } }
                )
                SettingSwitchRow(
                    title = stringResource(R.string.switch_block_repeated, settings.repeatedCallerThreshold),
                    checked = settings.blockRepeatedCallers,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(blockRepeatedCallers = v) } }
                )
                SettingSwitchRow(
                    title = stringResource(R.string.switch_block_hidden),
                    checked = settings.blockHiddenNumbers,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(blockHiddenNumbers = v) } }
                )
                SettingSwitchRow(
                    title = stringResource(R.string.switch_block_international),
                    checked = settings.blockInternationalNumbers,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(blockInternationalNumbers = v) } }
                )
                SettingSwitchRow(
                    title = stringResource(R.string.switch_whitelist_override),
                    checked = settings.allowWhitelistOverride,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(allowWhitelistOverride = v) } }
                )
            }
        }

        // Dry-Run Screening Simulator
        item {
            OneUiCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                Text(stringResource(R.string.test_engine_title), style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = dryRunNumber,
                    onValueChange = { dryRunNumber = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dry_run_input"),
                    label = { Text(stringResource(R.string.dry_run_input_label)) },
                    singleLine = true
                )
                Button(
                    onClick = { onRunDryTest(dryRunNumber) },
                    modifier = Modifier.testTag("dry_run_button")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.run_dry_test))
                }

                if (dryRunDecision != null) {
                    val localizedReasons = LocalizedLabels.formatReasons(
                        context,
                        dryRunDecision.classification.reasonCodes
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(
                                    R.string.dry_run_decision_format,
                                    formatActionLabel(dryRunDecision.action),
                                    dryRunDecision.evaluationTimeMs
                                ),
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = stringResource(R.string.reasons_prefix, localizedReasons),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        CategoryBadge(dryRunDecision.classification.category)
                    }
                }
            }
        }

        // Custom Rules Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(R.string.custom_rules),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { showAddRuleDialog = true },
                    modifier = Modifier.testTag("add_rule_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.add_rule))
                }
            }
        }

        items(rules, key = { it.id }) { rule ->
            OneUiCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(rule.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = stringResource(
                                R.string.rule_summary_format,
                                stringResource(LocalizedLabels.ruleTypeRes(rule.ruleType)),
                                rule.pattern,
                                stringResource(LocalizedLabels.ruleActionRes(rule.action))
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(
                            checked = rule.isEnabled,
                            onCheckedChange = { onToggleRule(rule.id, it) }
                        )
                        IconButton(onClick = { onDeleteRule(rule.id) }) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = stringResource(R.string.cd_delete_rule)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddRuleDialog) {
        AddRuleDialog(
            onDismiss = { showAddRuleDialog = false },
            onSave = { name, type, pattern, action ->
                onAddRule(name, type, pattern, action)
                showAddRuleDialog = false
            }
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun AddRuleDialog(
    onDismiss: () -> Unit,
    onSave: (String, UserRuleType, String, RuleAction) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var pattern by remember { mutableStateOf("") }
    var ruleType by remember { mutableStateOf(UserRuleType.PREFIX) }
    var action by remember { mutableStateOf(RuleAction.BLOCK) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_create_rule_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.rule_name_label)) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = pattern,
                    onValueChange = { pattern = it },
                    label = { Text(stringResource(R.string.rule_pattern_label)) },
                    singleLine = true
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    UserRuleType.entries.forEach { t ->
                        FilterChip(
                            selected = ruleType == t,
                            onClick = { ruleType = t },
                            label = { Text(stringResource(LocalizedLabels.ruleTypeRes(t))) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    RuleAction.entries.forEach { a ->
                        FilterChip(
                            selected = action == a,
                            onClick = { action = a },
                            label = { Text(stringResource(LocalizedLabels.ruleActionRes(a))) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name, ruleType, pattern, action) }) {
                Text(stringResource(R.string.btn_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.btn_cancel)) }
        }
    )
}

package com.example.feature.lists

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.core.common.LocalizedLabels
import com.example.core.database.entity.BlocklistEntity
import com.example.core.database.entity.WhitelistEntity
import com.example.core.domain.model.WhitelistTrustType
import com.example.feature.components.OneUiCard
import com.example.feature.components.formatTimestamp
import com.example.ui.theme.MonoPhoneTextStyle

@Composable
fun BlocklistScreen(
    entries: List<BlocklistEntity>,
    onAddBlocklist: (String, Boolean, String, Int?) -> Unit,
    onBulkDelete: (List<Long>) -> Unit
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("ALL") }
    val selectedIds = remember { mutableStateListOf<Long>() }
    var showAddDialog by remember { mutableStateOf(false) }

    val filtered = remember(entries, query, filterMode) {
        entries.filter { entry ->
            val matchesQ = query.isBlank() ||
                entry.normalizedNumberOrPrefix.contains(query, ignoreCase = true) ||
                entry.label.contains(query, ignoreCase = true)
            val matchesMode = when (filterMode) {
                "PREFIX" -> entry.isPrefix
                "TEMP" -> entry.expiresAt != null
                "NUMBER" -> !entry.isPrefix
                else -> true
            }
            matchesQ && matchesMode
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(R.string.nav_blocklist),
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.testTag("blocklist_add_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.add_entry))
                }
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                placeholder = { Text(stringResource(R.string.search_number_hint)) },
                singleLine = true
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "ALL" to R.string.filter_all,
                    "NUMBER" to R.string.filter_numbers,
                    "PREFIX" to R.string.filter_prefixes,
                    "TEMP" to R.string.filter_temporary
                ).forEach { (key, labelRes) ->
                    FilterChip(
                        selected = filterMode == key,
                        onClick = { filterMode = key },
                        label = { Text(stringResource(labelRes)) }
                    )
                }
            }
            if (selectedIds.isNotEmpty()) {
                OutlinedButton(
                    onClick = {
                        onBulkDelete(selectedIds.toList())
                        selectedIds.clear()
                    },
                    modifier = Modifier.testTag("blocklist_bulk_delete")
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.delete_selected_count, selectedIds.size))
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                OneUiCard {
                    Text(
                        stringResource(R.string.blocklist_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { item ->
                val checked = item.id in selectedIds
                val typeLabel = stringResource(
                    if (item.isPrefix) R.string.block_type_prefix else R.string.block_type_exact
                )
                val groupLabel = LocalizedLabels.formatBlocklistGroup(context, item.groupName)
                OneUiCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = {
                                if (it) selectedIds.add(item.id) else selectedIds.remove(item.id)
                            }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                LocalizedLabels.formatPhoneDisplay(context, item.normalizedNumberOrPrefix),
                                style = MonoPhoneTextStyle
                            )
                            Text(
                                stringResource(
                                    R.string.block_entry_meta_format,
                                    item.label,
                                    typeLabel,
                                    groupLabel
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            item.expiresAt?.let { exp ->
                                Text(
                                    stringResource(R.string.expires_format, formatTimestamp(exp)),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var number by remember { mutableStateOf("") }
        var label by remember { mutableStateOf("") }
        var isPrefix by remember { mutableStateOf(false) }
        var tempHours by remember { mutableStateOf<Int?>(null) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(stringResource(R.string.dialog_add_block_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = number,
                        onValueChange = { number = it },
                        label = {
                            Text(
                                stringResource(
                                    if (isPrefix) R.string.label_prefix_hint else R.string.label_phone_number
                                )
                            )
                        },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text(stringResource(R.string.label_note)) },
                        singleLine = true
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.switch_prefix_match))
                        Switch(checked = isPrefix, onCheckedChange = { isPrefix = it })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            null to R.string.duration_permanent,
                            24 to R.string.duration_24h,
                            168 to R.string.duration_7d
                        ).forEach { (h, textRes) ->
                            FilterChip(
                                selected = tempHours == h,
                                onClick = { tempHours = h },
                                label = { Text(stringResource(textRes)) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAddBlocklist(number, isPrefix, label, tempHours)
                    showAddDialog = false
                }) { Text(stringResource(R.string.btn_block)) }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text(stringResource(R.string.btn_cancel)) }
            }
        )
    }
}

@Composable
fun WhitelistScreen(
    entries: List<WhitelistEntity>,
    onAddWhitelist: (String, String, WhitelistTrustType) -> Unit,
    onBulkDelete: (List<Long>) -> Unit,
    onImportContactUri: (Uri) -> Unit
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val selectedIds = remember { mutableStateListOf<Long>() }
    var showAddDialog by remember { mutableStateOf(false) }

    val contactPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickContact()
    ) { uri ->
        if (uri != null) {
            onImportContactUri(uri)
        }
    }

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            contactPickerLauncher.launch(null)
        }
    }

    val filtered = remember(entries, query) {
        entries.filter {
            query.isBlank() ||
                it.normalizedNumber.contains(query, ignoreCase = true) ||
                it.displayName.contains(query, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(stringResource(R.string.nav_whitelist), style = MaterialTheme.typography.headlineMedium)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.testTag("whitelist_add_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.add_entry))
                }
                OutlinedButton(
                    onClick = {
                        val hasPerm = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.READ_CONTACTS
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasPerm) {
                            contactPickerLauncher.launch(null)
                        } else {
                            contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                        }
                    },
                    modifier = Modifier.testTag("whitelist_import_contact_button")
                ) {
                    Icon(Icons.Filled.Contacts, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.import_from_contacts))
                }
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                placeholder = { Text(stringResource(R.string.search_number_hint)) },
                singleLine = true
            )
            if (selectedIds.isNotEmpty()) {
                OutlinedButton(
                    onClick = {
                        onBulkDelete(selectedIds.toList())
                        selectedIds.clear()
                    }
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.delete_selected_count, selectedIds.size))
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                OneUiCard {
                    Text(
                        stringResource(R.string.whitelist_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { item ->
                val checked = item.id in selectedIds
                val trustText = stringResource(LocalizedLabels.trustTypeRes(item.trustType))
                val overrideText = stringResource(if (item.priorityOverride) R.string.value_yes else R.string.value_no)
                OneUiCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = {
                                if (it) selectedIds.add(item.id) else selectedIds.remove(item.id)
                            }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.displayName, style = MaterialTheme.typography.titleMedium)
                            Text(item.normalizedNumber, style = MonoPhoneTextStyle)
                            Text(
                                stringResource(
                                    R.string.whitelist_meta_format,
                                    trustText,
                                    overrideText
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var number by remember { mutableStateOf("") }
        var name by remember { mutableStateOf("") }
        var trustType by remember { mutableStateOf(WhitelistTrustType.CUSTOM) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(stringResource(R.string.dialog_add_whitelist_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = number,
                        onValueChange = { number = it },
                        label = { Text(stringResource(R.string.label_phone_number)) },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(stringResource(R.string.label_display_name)) },
                        singleLine = true
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WhitelistTrustType.entries.forEach { t ->
                            FilterChip(
                                selected = trustType == t,
                                onClick = { trustType = t },
                                label = { Text(stringResource(LocalizedLabels.trustTypeRes(t))) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAddWhitelist(number, name, trustType)
                    showAddDialog = false
                }) { Text(stringResource(R.string.btn_trust)) }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text(stringResource(R.string.btn_cancel)) }
            }
        )
    }
}

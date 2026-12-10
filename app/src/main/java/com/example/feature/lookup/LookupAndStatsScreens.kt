package com.example.feature.lookup

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.common.LocalizedLabels
import com.example.core.common.PhoneNumberNormalizer
import com.example.core.database.entity.CallScreeningEventEntity
import com.example.core.database.entity.DatabaseSyncEntity
import com.example.core.domain.model.CallerCategory
import com.example.core.domain.model.ScreeningAction
import com.example.feature.components.CategoryBadge
import com.example.feature.components.IdentitySourceChip
import com.example.feature.components.OneUiCard
import com.example.feature.components.formatTimestamp
import com.example.feature.viewmodel.DashboardStatsUiState
import com.example.feature.viewmodel.LookupUiState
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.MonoPhoneTextStyle
import com.example.ui.theme.SafeTeal
import com.example.ui.theme.WarnAmber
import java.util.Calendar

@Composable
fun NumberLookupScreen(
    lookupState: LookupUiState,
    onLookup: (String, Boolean) -> Unit,
    onSubmitReport: (String, CallerCategory, String) -> Unit,
    onReportFalsePositive: (String) -> Unit,
    onBlockNumber: (String) -> Unit,
    onWhitelistNumber: (String) -> Unit,
    onAnalyzeWithAi: (String) -> Unit
) {
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }
    var queryExternal by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }

    val livePreview = remember(input) {
        if (input.isNotBlank()) PhoneNumberNormalizer.normalize(input) else null
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(stringResource(R.string.nav_lookup), style = MaterialTheme.typography.headlineMedium)
        }

        item {
            OneUiCard {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lookup_input"),
                    label = { Text(stringResource(R.string.lookup_hint)) },
                    singleLine = true
                )
                if (livePreview != null) {
                    val regionText = LocalizedLabels.formatRegion(context, livePreview)
                    val carrierText = LocalizedLabels.formatCarrier(context, livePreview.carrierHint)
                    val previewDetail = if (carrierText != null) "$regionText • $carrierText" else regionText
                    Text(
                        text = stringResource(
                            R.string.lookup_preview_format,
                            LocalizedLabels.formatPhoneDisplay(context, livePreview.e164),
                            previewDetail
                        ),
                        style = MonoPhoneTextStyle,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.query_external_toggle),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = queryExternal, onCheckedChange = { queryExternal = it })
                }
                Button(
                    onClick = { onLookup(input, queryExternal) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lookup_submit_button")
                ) {
                    Icon(Icons.Filled.Search, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.lookup_button))
                }
            }
        }

        when (lookupState) {
            LookupUiState.Idle -> Unit
            LookupUiState.Loading -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }
            is LookupUiState.Error -> {
                item {
                    OneUiCard(containerColor = MaterialTheme.colorScheme.errorContainer) {
                        Text(
                            lookupState.message,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
            is LookupUiState.Success -> {
                val res = lookupState.result
                val cls = res.classification
                val regionText = LocalizedLabels.formatRegion(context, res.normalized)
                val carrierText = LocalizedLabels.formatCarrier(context, res.normalized.carrierHint)
                val localizedReasons = LocalizedLabels.formatReasons(context, cls.reasonCodes)
                val localizedSource = LocalizedLabels.formatDataSource(context, cls.dataSource)
                val displayNumber = LocalizedLabels.formatPhoneDisplay(context, res.normalized.e164)

                item {
                    val reportsText = pluralStringResource(
                        R.plurals.plurals_reports_count,
                        cls.communityReportCount,
                        cls.communityReportCount
                    )
                    OneUiCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(displayNumber, style = MonoPhoneTextStyle, fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (carrierText != null) "$regionText • $carrierText" else regionText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            CategoryBadge(cls.category)
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IdentitySourceChip(cls.identityType)
                        }

                        Text(
                            text = stringResource(
                                R.string.lookup_confidence_reports_format,
                                (cls.confidenceScore * 100).toInt(),
                                reportsText
                            ),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = stringResource(R.string.lookup_source_format, localizedSource),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = stringResource(R.string.reasons_prefix, localizedReasons),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        res.externalStatusNote?.let { note ->
                            Text(
                                text = stringResource(
                                    R.string.lookup_remote_format,
                                    LocalizedLabels.formatExternalNote(context, note)
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showReportDialog = true },
                                modifier = Modifier.testTag("lookup_report_button")
                            ) {
                                Icon(Icons.Filled.Flag, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.report_spam_button))
                            }
                            OutlinedButton(onClick = { onBlockNumber(res.normalized.e164) }) {
                                Icon(Icons.Filled.Block, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.add_to_blocklist))
                            }
                            OutlinedButton(onClick = { onWhitelistNumber(res.normalized.e164) }) {
                                Icon(Icons.Filled.VerifiedUser, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.add_to_whitelist))
                            }
                            OutlinedButton(onClick = { onReportFalsePositive(res.normalized.e164) }) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.report_false_positive))
                            }
                        }

                        Button(
                            onClick = {
                                val catText = context.getString(LocalizedLabels.categoryRes(cls.category))
                                val idText = context.getString(LocalizedLabels.identitySourceRes(cls.identityType))
                                val unknownCarrier = context.getString(R.string.carrier_unknown)
                                onAnalyzeWithAi(
                                    context.getString(
                                        R.string.ai_prompt_analyze_number,
                                        displayNumber,
                                        regionText,
                                        carrierText ?: unknownCarrier,
                                        catText,
                                        (cls.confidenceScore * 100).toInt(),
                                        idText
                                    )
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("lookup_analyze_ai_button")
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.analyze_with_ai))
                        }
                    }
                }
            }
        }
    }

    if (showReportDialog && lookupState is LookupUiState.Success) {
        var category by remember { mutableStateOf(CallerCategory.CONFIRMED_SPAM) }
        var comment by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text(stringResource(R.string.dialog_report_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            CallerCategory.SCAM,
                            CallerCategory.CONFIRMED_SPAM,
                            CallerCategory.TELEMARKETING
                        ).forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(stringResource(LocalizedLabels.categoryRes(cat))) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        label = { Text(stringResource(R.string.report_details_hint)) },
                        maxLines = 3
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSubmitReport(lookupState.result.normalized.e164, category, comment)
                    showReportDialog = false
                }) { Text(stringResource(R.string.btn_submit)) }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) { Text(stringResource(R.string.btn_cancel)) }
            }
        )
    }
}

@Composable
fun StatisticsScreen(
    events: List<CallScreeningEventEntity>,
    stats: DashboardStatsUiState,
    syncLogs: List<DatabaseSyncEntity>,
    onSyncNow: () -> Unit
) {
    val context = LocalContext.current

    val dailyCounts = remember(events) {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val todayStart = cal.timeInMillis
        (6 downTo 0).map { daysAgo ->
            val start = todayStart - daysAgo * 86_400_000L
            val end = start + 86_400_000L
            val dayEvents = events.filter { it.timestamp in start until end }
            val blocked = dayEvents.count {
                it.screeningAction == ScreeningAction.BLOCKED_REJECTED ||
                    it.screeningAction == ScreeningAction.BLOCKED_SILENT
            }
            val allowed = dayEvents.size - blocked
            blocked to allowed
        }
    }

    val categoryCounts = remember(events) {
        CallerCategory.entries.mapNotNull { cat ->
            val count = events.count { it.classificationCategory == cat }
            if (count > 0) cat to count else null
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(stringResource(R.string.nav_stats), style = MaterialTheme.typography.headlineMedium)
        }

        item {
            OneUiCard {
                Text(stringResource(R.string.daily_blocked), style = MaterialTheme.typography.titleMedium)
                val maxTotal = (dailyCounts.maxOfOrNull { it.first + it.second } ?: 1).coerceAtLeast(1)
                val primaryColor = MaterialTheme.colorScheme.primary
                val blockedColor = DangerCrimson
                val trackColor = MaterialTheme.colorScheme.surfaceVariant

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                ) {
                    val slotWidth = size.width / 7f
                    val barWidth = slotWidth * 0.48f
                    dailyCounts.forEachIndexed { idx, (blocked, allowed) ->
                        val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset(x, 0f),
                            size = Size(barWidth, size.height),
                            cornerRadius = CornerRadius(12f, 12f)
                        )
                        val total = blocked + allowed
                        if (total > 0) {
                            val totalHeight = (total.toFloat() / maxTotal) * size.height
                            val blockedHeight = (blocked.toFloat() / total) * totalHeight
                            val allowedHeight = totalHeight - blockedHeight
                            if (allowedHeight > 0f) {
                                drawRoundRect(
                                    color = primaryColor,
                                    topLeft = Offset(x, size.height - totalHeight),
                                    size = Size(barWidth, allowedHeight),
                                    cornerRadius = CornerRadius(10f, 10f)
                                )
                            }
                            if (blockedHeight > 0f) {
                                drawRoundRect(
                                    color = blockedColor,
                                    topLeft = Offset(x, size.height - blockedHeight),
                                    size = Size(barWidth, blockedHeight),
                                    cornerRadius = CornerRadius(10f, 10f)
                                )
                            }
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.chart_legend),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            OneUiCard {
                Text(stringResource(R.string.category_breakdown), style = MaterialTheme.typography.titleMedium)
                if (categoryCounts.isEmpty()) {
                    Text(
                        stringResource(R.string.no_screening_events),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    val total = events.size.coerceAtLeast(1)
                    categoryCounts.forEach { (cat, count) ->
                        val ratio = count.toFloat() / total
                        val color = when (cat) {
                            CallerCategory.SCAM, CallerCategory.CONFIRMED_SPAM, CallerCategory.USER_BLOCKED -> DangerCrimson
                            CallerCategory.TELEMARKETING, CallerCategory.SUSPECTED_SPAM -> WarnAmber
                            else -> SafeTeal
                        }
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    stringResource(LocalizedLabels.categoryRes(cat)),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text("$count", style = MaterialTheme.typography.labelLarge)
                            }
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp),
                                color = color
                            )
                        }
                    }
                }
            }
        }

        item {
            OneUiCard {
                Text(stringResource(R.string.local_db_stats), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.stats_screened_events, stats.totalScreened))
                Text(stringResource(R.string.stats_trusted_entries, stats.trustedCount))
                Text(stringResource(R.string.stats_reputation_records, stats.reputationCount))
                val latestSync = syncLogs.firstOrNull()
                Text(
                    text = if (latestSync != null) {
                        stringResource(
                            R.string.stats_last_sync,
                            LocalizedLabels.formatSyncStatus(context, latestSync.status),
                            formatTimestamp(latestSync.lastSyncAt)
                        )
                    } else {
                        stringResource(R.string.stats_last_sync_offline)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(onClick = onSyncNow) {
                    Icon(Icons.Filled.Sync, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.btn_run_sync))
                }
            }
        }
    }
}

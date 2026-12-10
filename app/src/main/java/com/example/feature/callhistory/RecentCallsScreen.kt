package com.example.feature.callhistory

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.common.LocalizedLabels
import com.example.core.database.entity.CallScreeningEventEntity
import com.example.core.domain.model.CallerCategory
import com.example.core.domain.model.ScreeningAction
import com.example.feature.components.CategoryBadge
import com.example.feature.components.IdentitySourceChip
import com.example.feature.components.OneUiCard
import com.example.feature.components.formatActionLabel
import com.example.feature.components.formatTimestamp
import com.example.ui.theme.MonoPhoneTextStyle

private enum class CallFilterTab { ALL, BLOCKED, SPAM, ALLOWED, UNKNOWN }
private enum class DateFilterTab { ALL_TIME, LAST_24H, LAST_7D }

@Composable
fun RecentCallsScreen(
    events: List<CallScreeningEventEntity>,
    onBlockNumber: (String) -> Unit,
    onWhitelistNumber: (String) -> Unit,
    onReportFalsePositive: (Long, String) -> Unit,
    onDeleteEvent: (Long) -> Unit,
    onAnalyzeWithAi: (String) -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(CallFilterTab.ALL) }
    var dateFilter by remember { mutableStateOf(DateFilterTab.ALL_TIME) }

    val now = remember(events.size) { System.currentTimeMillis() }
    val filtered = remember(events, searchQuery, selectedFilter, dateFilter) {
        events.filter { ev ->
            val matchesQuery = searchQuery.isBlank() ||
                ev.rawNumber.contains(searchQuery, ignoreCase = true) ||
                ev.normalizedNumber.contains(searchQuery, ignoreCase = true) ||
                (ev.callerName?.contains(searchQuery, ignoreCase = true) == true)

            val matchesCat = when (selectedFilter) {
                CallFilterTab.ALL -> true
                CallFilterTab.BLOCKED -> ev.screeningAction == ScreeningAction.BLOCKED_REJECTED ||
                    ev.screeningAction == ScreeningAction.BLOCKED_SILENT
                CallFilterTab.SPAM -> ev.classificationCategory in setOf(
                    CallerCategory.SCAM,
                    CallerCategory.CONFIRMED_SPAM,
                    CallerCategory.SUSPECTED_SPAM,
                    CallerCategory.TELEMARKETING
                )
                CallFilterTab.ALLOWED -> ev.screeningAction == ScreeningAction.ALLOWED
                CallFilterTab.UNKNOWN -> ev.classificationCategory == CallerCategory.UNKNOWN
            }

            val matchesDate = when (dateFilter) {
                DateFilterTab.ALL_TIME -> true
                DateFilterTab.LAST_24H -> ev.timestamp >= now - 86_400_000L
                DateFilterTab.LAST_7D -> ev.timestamp >= now - 7 * 86_400_000L
            }

            matchesQuery && matchesCat && matchesDate
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(stringResource(R.string.nav_calls), style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("calls_search_input"),
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                placeholder = { Text(stringResource(R.string.search_number_hint)) },
                singleLine = true,
                shape = MaterialTheme.shapes.medium
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CallFilterTab.entries.forEach { tab ->
                    val labelRes = when (tab) {
                        CallFilterTab.ALL -> R.string.filter_all
                        CallFilterTab.BLOCKED -> R.string.filter_blocked
                        CallFilterTab.SPAM -> R.string.filter_spam
                        CallFilterTab.ALLOWED -> R.string.filter_allowed
                        CallFilterTab.UNKNOWN -> R.string.filter_unknown
                    }
                    FilterChip(
                        selected = selectedFilter == tab,
                        onClick = { selectedFilter = tab },
                        label = { Text(stringResource(labelRes)) }
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = dateFilter == DateFilterTab.ALL_TIME,
                    onClick = { dateFilter = DateFilterTab.ALL_TIME },
                    label = { Text(stringResource(R.string.date_all)) }
                )
                FilterChip(
                    selected = dateFilter == DateFilterTab.LAST_24H,
                    onClick = { dateFilter = DateFilterTab.LAST_24H },
                    label = { Text(stringResource(R.string.date_24h)) }
                )
                FilterChip(
                    selected = dateFilter == DateFilterTab.LAST_7D,
                    onClick = { dateFilter = DateFilterTab.LAST_7D },
                    label = { Text(stringResource(R.string.date_7d)) }
                )
            }
        }

        if (filtered.isEmpty()) {
            item {
                OneUiCard {
                    Text(
                        text = stringResource(R.string.no_calls_recorded),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { ev ->
                val localizedReasons = LocalizedLabels.formatReasonsCsv(context, ev.reasonCodesCsv)
                val localizedCaller = LocalizedLabels.formatCallerLabel(context, ev.callerName)
                val displayNum = LocalizedLabels.formatPhoneDisplay(context, ev.normalizedNumber)
                val categoryText = stringResource(LocalizedLabels.categoryRes(ev.classificationCategory))

                OneUiCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayNum,
                                style = MonoPhoneTextStyle,
                                fontWeight = FontWeight.Bold
                            )
                            if (localizedCaller != null) {
                                Text(
                                    text = localizedCaller,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Text(
                                text = stringResource(
                                    R.string.call_meta_format,
                                    formatActionLabel(ev.screeningAction),
                                    (ev.confidenceScore * 100).toInt(),
                                    formatTimestamp(ev.timestamp)
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        CategoryBadge(ev.classificationCategory)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IdentitySourceChip(ev.identityType)
                        if (ev.isFalsePositiveReported) {
                            Text(
                                text = stringResource(R.string.false_positive_reported),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.reasons_prefix, localizedReasons),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(onClick = { onBlockNumber(ev.normalizedNumber) }) {
                            Icon(Icons.Filled.Block, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.add_to_blocklist))
                        }
                        OutlinedButton(onClick = { onWhitelistNumber(ev.normalizedNumber) }) {
                            Icon(Icons.Filled.VerifiedUser, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.add_to_whitelist))
                        }
                        if (!ev.isFalsePositiveReported && ev.classificationCategory != CallerCategory.SAFE) {
                            OutlinedButton(onClick = { onReportFalsePositive(ev.id, ev.normalizedNumber) }) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.report_false_positive))
                            }
                        }
                        OutlinedButton(onClick = {
                            onAnalyzeWithAi(
                                context.getString(
                                    R.string.ai_prompt_analyze_call,
                                    displayNum,
                                    categoryText,
                                    localizedReasons
                                )
                            )
                        }) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.btn_ai_short))
                        }
                        IconButton(onClick = { onDeleteEvent(ev.id) }) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = stringResource(R.string.cd_delete_record)
                            )
                        }
                    }
                }
            }
        }
    }
}

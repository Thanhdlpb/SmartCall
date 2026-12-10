package com.example.feature.home

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PhoneLocked
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.common.LocalizedLabels
import com.example.core.database.entity.AppSettingsEntity
import com.example.core.database.entity.CallScreeningEventEntity
import com.example.core.telephony.SamsungCompatibilityStatus
import com.example.core.telephony.SamsungDeviceCompatibilityHelper
import com.example.feature.components.CategoryBadge
import com.example.feature.components.OneUiCard
import com.example.feature.components.formatActionLabel
import com.example.feature.components.formatTimestamp
import com.example.feature.viewmodel.DashboardStatsUiState
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.MonoPhoneTextStyle
import com.example.ui.theme.SafeTeal
import com.example.ui.theme.WarnAmber

@Composable
fun HomeScreen(
    settings: AppSettingsEntity,
    stats: DashboardStatsUiState,
    latestAlerts: List<CallScreeningEventEntity>,
    compatibility: SamsungCompatibilityStatus?,
    onRefreshCompatibility: () -> Unit,
    onToggleProtection: (Boolean) -> Unit,
    onOpenBlocklist: () -> Unit,
    onOpenWhitelist: () -> Unit,
    onOpenStatistics: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAiAssistant: () -> Unit
) {
    val context = LocalContext.current

    val roleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        onRefreshCompatibility()
    }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        onRefreshCompatibility()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Row with Quick Settings & Stats buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = compatibility?.oneUiHint ?: stringResource(R.string.android_call_protection),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    IconButton(
                        onClick = onOpenStatistics,
                        modifier = Modifier.testTag("home_stats_button")
                    ) {
                        Icon(Icons.Filled.BarChart, contentDescription = stringResource(R.string.nav_stats))
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("home_settings_button")
                    ) {
                        Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.nav_settings))
                    }
                }
            }
        }

        // Protection Hero Banner Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .clip(MaterialTheme.shapes.large)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_protection_banner_1796924936917),
                    contentDescription = stringResource(R.string.cd_protection_banner),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xDE08142B),
                                    Color(0xAA0A2558),
                                    Color(0x660B57D0)
                                )
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Shield,
                                    contentDescription = null,
                                    tint = if (settings.protectionEnabled) Color(0xFF5EEAD4) else Color(0xFFFBBF24),
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = stringResource(
                                        if (settings.protectionEnabled) R.string.protection_active
                                        else R.string.protection_paused
                                    ),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White
                                )
                            }
                            Switch(
                                checked = settings.protectionEnabled,
                                onCheckedChange = onToggleProtection,
                                modifier = Modifier.testTag("home_protection_toggle")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val modeLabel = stringResource(LocalizedLabels.blockingModeRes(settings.blockingMode))
                            Text(
                                text = stringResource(R.string.home_mode_privacy_format, modeLabel),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFDCE8FF)
                            )
                        }
                    }
                }
            }
        }

        // Call Screening Role Onboarding Card (when not yet granted)
        if (compatibility != null && !compatibility.isCallScreeningRoleHeld) {
            item {
                OneUiCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.PhoneLocked,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.screening_role_missing),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Text(
                        text = stringResource(R.string.screening_role_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Button(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            val intent = SamsungDeviceCompatibilityHelper.createCallScreeningRoleIntent(context)
                            if (intent != null) {
                                roleLauncher.launch(intent)
                            }
                        },
                        modifier = Modifier.testTag("grant_role_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text(stringResource(R.string.grant_screening_role))
                    }
                }
            }
        } else if (compatibility?.isCallScreeningRoleHeld == true) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.screening_role_granted),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        // 2x2 Metrics Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatTile(
                        title = stringResource(R.string.calls_screened),
                        value = stats.totalScreened.toString(),
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        title = stringResource(R.string.spam_detected),
                        value = stats.spamDetected.toString(),
                        accent = WarnAmber,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatTile(
                        title = stringResource(R.string.calls_blocked),
                        value = stats.callsBlocked.toString(),
                        accent = DangerCrimson,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        title = stringResource(R.string.trusted_numbers),
                        value = stats.trustedCount.toString(),
                        accent = SafeTeal,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // AI Security Analyst Card
        item {
            OneUiCard(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .testTag("open_ai_analyst_card")
                    .clickable(onClick = onOpenAiAssistant)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                stringResource(R.string.ask_ai_analyst),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                stringResource(R.string.ask_ai_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                }
            }
        }

        // Management & Insights Quick Hub
        item {
            Text(stringResource(R.string.quick_actions), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickNavChip(
                    label = stringResource(R.string.nav_blocklist),
                    icon = Icons.Filled.Block,
                    onClick = onOpenBlocklist,
                    modifier = Modifier.weight(1f).testTag("quick_blocklist_button")
                )
                QuickNavChip(
                    label = stringResource(R.string.nav_whitelist),
                    icon = Icons.Filled.VerifiedUser,
                    onClick = onOpenWhitelist,
                    modifier = Modifier.weight(1f).testTag("quick_whitelist_button")
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickNavChip(
                    label = stringResource(R.string.nav_stats),
                    icon = Icons.Filled.BarChart,
                    onClick = onOpenStatistics,
                    modifier = Modifier.weight(1f).testTag("quick_stats_button")
                )
                QuickNavChip(
                    label = stringResource(R.string.nav_settings),
                    icon = Icons.Filled.Settings,
                    onClick = onOpenSettings,
                    modifier = Modifier.weight(1f).testTag("quick_settings_button")
                )
            }
        }

        // Samsung One UI Battery / Compatibility Row
        if (compatibility != null) {
            item {
                OneUiCard(
                    modifier = Modifier.clickable {
                        if (!compatibility.isIgnoringBatteryOptimizations) {
                            context.startActivity(
                                SamsungDeviceCompatibilityHelper.createBatteryOptimizationSettingsIntent()
                            )
                        }
                    }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (compatibility.isIgnoringBatteryOptimizations) {
                                Icons.Filled.BatteryChargingFull
                            } else {
                                Icons.Filled.Warning
                            },
                            contentDescription = null,
                            tint = if (compatibility.isIgnoringBatteryOptimizations) SafeTeal else WarnAmber
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                stringResource(R.string.samsung_one_ui_ready),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = stringResource(
                                    if (compatibility.isIgnoringBatteryOptimizations) {
                                        R.string.device_battery_unrestricted
                                    } else {
                                        R.string.device_battery_restricted
                                    },
                                    compatibility.manufacturer,
                                    compatibility.model
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Latest Spam Alerts / Screening Activity
        item {
            Text(stringResource(R.string.latest_alerts), style = MaterialTheme.typography.titleMedium)
        }

        if (latestAlerts.isEmpty()) {
            item {
                OneUiCard {
                    Text(
                        text = stringResource(R.string.no_alerts_yet),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(latestAlerts.take(5), key = { it.id }) { event ->
                val displayLabel = LocalizedLabels.formatCallerLabel(context, event.callerName)
                    ?: LocalizedLabels.formatPhoneDisplay(context, event.normalizedNumber)
                OneUiCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayLabel,
                                style = MonoPhoneTextStyle,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${formatActionLabel(event.screeningAction)} • ${formatTimestamp(event.timestamp)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        CategoryBadge(event.classificationCategory)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    title: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    OneUiCard(modifier = modifier) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = accent
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun QuickNavChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.height(54.dp),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(10.dp))
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

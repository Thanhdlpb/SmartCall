package com.example.feature.navigation

import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.R
import com.example.core.common.LocaleHelper
import com.example.feature.ai.AiAssistantScreen
import com.example.feature.callhistory.RecentCallsScreen
import com.example.feature.home.HomeScreen
import com.example.feature.lists.BlocklistScreen
import com.example.feature.lists.WhitelistScreen
import com.example.feature.lookup.NumberLookupScreen
import com.example.feature.lookup.StatisticsScreen
import com.example.feature.settings.SettingsScreen
import com.example.feature.spamprotection.SpamProtectionScreen
import com.example.feature.viewmodel.AiChatViewModel
import com.example.feature.viewmodel.SscmViewModel
import com.example.ui.theme.SscmTheme
import kotlinx.serialization.Serializable

@Serializable data object HomeRoute
@Serializable data object RecentCallsRoute
@Serializable data object SpamProtectionRoute
@Serializable data object NumberLookupRoute
@Serializable data class AiAssistantRoute(val initialPrompt: String? = null)
@Serializable data object BlocklistRoute
@Serializable data object WhitelistRoute
@Serializable data object StatisticsRoute
@Serializable data object SettingsRoute

private data class TopNavItem(
    val route: Any,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SscmAppShell(
    sscmViewModel: SscmViewModel,
    aiChatViewModel: AiChatViewModel
) {
    val settings by sscmViewModel.settings.collectAsStateWithLifecycle()
    val baseContext = LocalContext.current
    val activityResultOwner = LocalActivityResultRegistryOwner.current
    val backPressedOwner = LocalOnBackPressedDispatcherOwner.current
    val localizedContext = remember(settings.languageCode, baseContext) {
        LocaleHelper.wrapUiContext(baseContext, settings.languageCode)
    }

    SscmTheme(
        themeMode = settings.themeMode,
        dynamicColor = settings.dynamicColorEnabled
    ) {
        val providers = buildList {
            add(LocalContext provides localizedContext)
            add(LocalConfiguration provides localizedContext.resources.configuration)
            if (activityResultOwner != null) {
                add(LocalActivityResultRegistryOwner provides activityResultOwner)
            }
            if (backPressedOwner != null) {
                add(LocalOnBackPressedDispatcherOwner provides backPressedOwner)
            }
        }.toTypedArray()

        CompositionLocalProvider(*providers) {
            val navController = rememberNavController()
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentDest = navBackStackEntry?.destination
            val snackbarHostState = remember { SnackbarHostState() }
            val context = LocalContext.current

            val stats by sscmViewModel.stats.collectAsStateWithLifecycle()
            val latestAlerts by sscmViewModel.latestAlerts.collectAsStateWithLifecycle()
            val recentEvents by sscmViewModel.recentEvents.collectAsStateWithLifecycle()
            val blocklist by sscmViewModel.blocklist.collectAsStateWithLifecycle()
            val whitelist by sscmViewModel.whitelist.collectAsStateWithLifecycle()
            val rules by sscmViewModel.rules.collectAsStateWithLifecycle()
            val syncLogs by sscmViewModel.syncLogs.collectAsStateWithLifecycle()
            val compatibility by sscmViewModel.compatibilityStatus.collectAsStateWithLifecycle()
            val lookupState by sscmViewModel.lookupState.collectAsStateWithLifecycle()
            val dryRunDecision by sscmViewModel.dryRunDecision.collectAsStateWithLifecycle()
            val aiUiState by aiChatViewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(Unit) {
                sscmViewModel.messages.collect { msg ->
                    snackbarHostState.showSnackbar(msg)
                }
            }

            LaunchedEffect(settings.languageCode) {
                sscmViewModel.refreshDeviceCompatibility(context)
            }

            val topNavItems = listOf(
                TopNavItem(HomeRoute, stringResource(R.string.nav_home), Icons.Filled.Home, "nav_home"),
                TopNavItem(RecentCallsRoute, stringResource(R.string.nav_calls), Icons.Filled.Call, "nav_calls"),
                TopNavItem(SpamProtectionRoute, stringResource(R.string.nav_protect), Icons.Filled.Shield, "nav_protect"),
                TopNavItem(NumberLookupRoute, stringResource(R.string.nav_lookup), Icons.Filled.Search, "nav_lookup"),
                TopNavItem(AiAssistantRoute(), stringResource(R.string.nav_ai_chat), Icons.Filled.AutoAwesome, "nav_ai")
            )

            val isSubScreen = currentDest?.hasRoute(BlocklistRoute::class) == true ||
                currentDest?.hasRoute(WhitelistRoute::class) == true ||
                currentDest?.hasRoute(StatisticsRoute::class) == true ||
                currentDest?.hasRoute(SettingsRoute::class) == true

            val subScreenTitle = when {
                currentDest?.hasRoute(BlocklistRoute::class) == true -> stringResource(R.string.nav_blocklist)
                currentDest?.hasRoute(WhitelistRoute::class) == true -> stringResource(R.string.nav_whitelist)
                currentDest?.hasRoute(StatisticsRoute::class) == true -> stringResource(R.string.nav_stats)
                currentDest?.hasRoute(SettingsRoute::class) == true -> stringResource(R.string.nav_settings)
                else -> ""
            }

            fun navigateTopLevel(route: Any) {
                navController.navigate(route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        if (isSubScreen) {
                            TopAppBar(
                                title = { Text(subScreenTitle) },
                                navigationIcon = {
                                    IconButton(onClick = { navController.popBackStack() }) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = stringResource(R.string.cd_back)
                                        )
                                    }
                                }
                            )
                        }
                    },
                    bottomBar = {
                        if (!useRail && !isSubScreen) {
                            NavigationBar {
                                topNavItems.forEach { item ->
                                    val selected = when (item.route) {
                                        is HomeRoute -> currentDest?.hasRoute(HomeRoute::class) == true
                                        is RecentCallsRoute -> currentDest?.hasRoute(RecentCallsRoute::class) == true
                                        is SpamProtectionRoute -> currentDest?.hasRoute(SpamProtectionRoute::class) == true
                                        is NumberLookupRoute -> currentDest?.hasRoute(NumberLookupRoute::class) == true
                                        is AiAssistantRoute -> currentDest?.hasRoute(AiAssistantRoute::class) == true
                                        else -> false
                                    }
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateTopLevel(item.route) },
                                        icon = { Icon(item.icon, contentDescription = item.label) },
                                        label = { Text(item.label, maxLines = 1) },
                                        modifier = Modifier.testTag(item.testTag)
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useRail && !isSubScreen) {
                            NavigationRail {
                                topNavItems.forEach { item ->
                                    val selected = when (item.route) {
                                        is HomeRoute -> currentDest?.hasRoute(HomeRoute::class) == true
                                        is RecentCallsRoute -> currentDest?.hasRoute(RecentCallsRoute::class) == true
                                        is SpamProtectionRoute -> currentDest?.hasRoute(SpamProtectionRoute::class) == true
                                        is NumberLookupRoute -> currentDest?.hasRoute(NumberLookupRoute::class) == true
                                        is AiAssistantRoute -> currentDest?.hasRoute(AiAssistantRoute::class) == true
                                        else -> false
                                    }
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateTopLevel(item.route) },
                                        icon = { Icon(item.icon, contentDescription = item.label) },
                                        label = { Text(item.label) }
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxSize()) {
                                NavHost(
                                    navController = navController,
                                    startDestination = HomeRoute
                                ) {
                                    composable<HomeRoute> {
                                        HomeScreen(
                                            settings = settings,
                                            stats = stats,
                                            latestAlerts = latestAlerts,
                                            compatibility = compatibility,
                                            onRefreshCompatibility = { sscmViewModel.refreshDeviceCompatibility(context) },
                                            onToggleProtection = sscmViewModel::toggleMasterProtection,
                                            onOpenBlocklist = { navController.navigate(BlocklistRoute) },
                                            onOpenWhitelist = { navController.navigate(WhitelistRoute) },
                                            onOpenStatistics = { navController.navigate(StatisticsRoute) },
                                            onOpenSettings = { navController.navigate(SettingsRoute) },
                                            onOpenAiAssistant = { navigateTopLevel(AiAssistantRoute()) }
                                        )
                                    }
                                    composable<RecentCallsRoute> {
                                        RecentCallsScreen(
                                            events = recentEvents,
                                            onBlockNumber = { num ->
                                                sscmViewModel.addBlocklist(
                                                    numberOrPrefix = num,
                                                    isPrefix = false,
                                                    label = context.getString(R.string.reason_blocked_from_calls),
                                                    reason = context.getString(R.string.reason_blocked_from_calls)
                                                )
                                            },
                                            onWhitelistNumber = { num ->
                                                sscmViewModel.addWhitelist(num, num)
                                            },
                                            onReportFalsePositive = sscmViewModel::reportFalsePositive,
                                            onDeleteEvent = sscmViewModel::deleteEvent,
                                            onAnalyzeWithAi = { prompt ->
                                                navController.navigate(AiAssistantRoute(initialPrompt = prompt))
                                            }
                                        )
                                    }
                                    composable<SpamProtectionRoute> {
                                        SpamProtectionScreen(
                                            settings = settings,
                                            rules = rules,
                                            dryRunDecision = dryRunDecision,
                                            onToggleProtection = sscmViewModel::toggleMasterProtection,
                                            onUpdateBlockingMode = sscmViewModel::updateBlockingMode,
                                            onUpdateSensitivity = sscmViewModel::updateSensitivity,
                                            onUpdateSettings = sscmViewModel::updateSettings,
                                            onAddRule = sscmViewModel::addCustomRule,
                                            onToggleRule = sscmViewModel::toggleRule,
                                            onDeleteRule = sscmViewModel::deleteRule,
                                            onRunDryTest = sscmViewModel::runDryScreeningTest
                                        )
                                    }
                                    composable<NumberLookupRoute> {
                                        NumberLookupScreen(
                                            lookupState = lookupState,
                                            onLookup = sscmViewModel::lookupNumber,
                                            onSubmitReport = sscmViewModel::submitSpamReport,
                                            onReportFalsePositive = { num -> sscmViewModel.reportFalsePositive(null, num) },
                                            onBlockNumber = { num ->
                                                sscmViewModel.addBlocklist(
                                                    numberOrPrefix = num,
                                                    isPrefix = false,
                                                    label = context.getString(R.string.reason_blocked_from_lookup),
                                                    reason = context.getString(R.string.reason_blocked_from_lookup)
                                                )
                                            },
                                            onWhitelistNumber = { num -> sscmViewModel.addWhitelist(num, num) },
                                            onAnalyzeWithAi = { prompt ->
                                                navController.navigate(AiAssistantRoute(initialPrompt = prompt))
                                            }
                                        )
                                    }
                                    composable<AiAssistantRoute> { backStack ->
                                        val route = backStack.toRoute<AiAssistantRoute>()
                                        AiAssistantScreen(
                                            uiState = aiUiState,
                                            initialPrompt = route.initialPrompt,
                                            onToggleHighThinking = aiChatViewModel::setHighThinking,
                                            onSendMessage = aiChatViewModel::sendMessage,
                                            onClearHistory = aiChatViewModel::clearHistory,
                                            onDismissError = aiChatViewModel::dismissError
                                        )
                                    }
                                    composable<BlocklistRoute> {
                                        BlocklistScreen(
                                            entries = blocklist,
                                            onAddBlocklist = { numberOrPrefix, isPrefix, label, durationHours ->
                                                sscmViewModel.addBlocklist(
                                                    numberOrPrefix = numberOrPrefix,
                                                    isPrefix = isPrefix,
                                                    label = label,
                                                    durationHours = durationHours
                                                )
                                            },
                                            onBulkDelete = sscmViewModel::removeBlocklistItems
                                        )
                                    }
                                    composable<WhitelistRoute> {
                                        WhitelistScreen(
                                            entries = whitelist,
                                            onAddWhitelist = sscmViewModel::addWhitelist,
                                            onBulkDelete = sscmViewModel::removeWhitelistItems,
                                            onImportContactUri = { uri -> sscmViewModel.importPickedContact(context, uri) }
                                        )
                                    }
                                    composable<StatisticsRoute> {
                                        StatisticsScreen(
                                            events = recentEvents,
                                            stats = stats,
                                            syncLogs = syncLogs,
                                            onSyncNow = sscmViewModel::triggerSyncNow
                                        )
                                    }
                                    composable<SettingsRoute> {
                                        SettingsScreen(
                                            settings = settings,
                                            onSetLanguage = sscmViewModel::setLanguage,
                                            onUpdateSettings = sscmViewModel::updateSettings,
                                            onExportBackupJson = sscmViewModel::exportBackupJson,
                                            onImportBackupJson = sscmViewModel::importBackupJson,
                                            onDeleteAllData = sscmViewModel::deleteAllData
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

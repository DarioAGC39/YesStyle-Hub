package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ApplicationStatus
import com.example.data.MainDestination
import com.example.ui.components.AddOrAnalyzeSheet
import com.example.ui.components.MascotWidgetStudioSheet
import com.example.ui.components.OpportunityDetailSheet
import com.example.ui.components.ShareAppSheet
import com.example.ui.components.UpdateAvailableDialog
import com.example.ui.components.WelcomeNameDialog
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.GuideScreen
import com.example.ui.screens.RadarScreen
import com.example.ui.screens.SavedScreen
import com.example.util.copyTextToClipboard
import com.example.util.openExternalUrl
import com.example.util.shareOpportunity
import com.example.widget.WidgetTheme
import com.example.widget.WidgetUpdater
import kotlinx.coroutines.launch

@Composable
fun YesStyleHubApp(
    viewModel: HubViewModel = viewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var currentDestination by remember { mutableStateOf(MainDestination.EXPLORE) }
    var showAddSheet by remember { mutableStateOf(false) }
    var showWidgetStudio by remember { mutableStateOf(false) }
    var showShareSheet by remember { mutableStateOf(false) }

    val allOpportunities by viewModel.allOpportunities.collectAsStateWithLifecycle()
    val filteredOpportunities by viewModel.filteredOpportunities.collectAsStateWithLifecycle()
    val savedOpportunities by viewModel.savedOpportunities.collectAsStateWithLifecycle()
    val stats by viewModel.dashboardStats.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val selectedDeadline by viewModel.selectedDeadline.collectAsStateWithLifecycle()
    val onlyGoogleForms by viewModel.onlyGoogleForms.collectAsStateWithLifecycle()
    val onlySocialProfiles by viewModel.onlySocialProfiles.collectAsStateWithLifecycle()
    val savedTabFilter by viewModel.savedTabFilter.collectAsStateWithLifecycle()
    val radarState by viewModel.radarState.collectAsStateWithLifecycle()
    val directSyncState by viewModel.directSyncState.collectAsStateWithLifecycle()
    val updateUiState by viewModel.updateUiState.collectAsStateWithLifecycle()
    val minedBundle by viewModel.minedBundle.collectAsStateWithLifecycle()
    val scanLogs by viewModel.scanLogs.collectAsStateWithLifecycle()
    val analyzeState by viewModel.analyzeState.collectAsStateWithLifecycle()
    val selectedOpportunity by viewModel.selectedOpportunity.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Back from secondary tabs returns to Explore
    BackHandler(enabled = currentDestination != MainDestination.EXPLORE) {
        currentDestination = MainDestination.EXPLORE
    }

    val openUrl: (String) -> Unit = { url ->
        val ok = openExternalUrl(context, url)
        if (!ok) {
            scope.launch {
                snackbarHostState.showSnackbar("No se pudo abrir el enlace en tu navegador.")
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 840.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            floatingActionButton = {
                if (currentDestination == MainDestination.EXPLORE || currentDestination == MainDestination.SAVED) {
                    ExtendedFloatingActionButton(
                        onClick = { showAddSheet = true },
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Analizar o agregar formulario"
                            )
                        },
                        text = { Text("Agregar") },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_add_opportunity")
                    )
                }
            },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        MainDestination.entries.forEach { dest ->
                            val selected = currentDestination == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentDestination = dest },
                                modifier = Modifier.testTag("nav_${dest.name.lowercase()}"),
                                icon = {
                                    Icon(
                                        imageVector = destinationIcon(dest, selected),
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) }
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
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        MainDestination.entries.forEach { dest ->
                            val selected = currentDestination == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentDestination = dest },
                                modifier = Modifier.testTag("rail_${dest.name.lowercase()}"),
                                icon = {
                                    Icon(
                                        imageVector = destinationIcon(dest, selected),
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) }
                            )
                        }
                    }
                }

                when (currentDestination) {
                    MainDestination.EXPLORE -> {
                        ExploreScreen(
                            opportunities = filteredOpportunities,
                            stats = stats,
                            searchQuery = searchQuery,
                            selectedCategory = selectedCategory,
                            selectedDeadline = selectedDeadline,
                            onlyGoogleForms = onlyGoogleForms,
                            onlySocialProfiles = onlySocialProfiles,
                            onSearchQueryChange = { viewModel.searchQuery.value = it },
                            onSelectCategory = viewModel::selectCategory,
                            onSelectDeadline = viewModel::selectDeadline,
                            onToggleGoogleForms = viewModel::toggleOnlyGoogleForms,
                            onToggleSocialProfiles = viewModel::toggleOnlySocialProfiles,
                            onClearFilters = viewModel::clearFilters,
                            onOpenDetail = { opp ->
                                viewModel.clearUnseenNewForms()
                                viewModel.openDetail(opp)
                            },
                            onToggleSave = viewModel::toggleQuickSave,
                            onOpenUrl = openUrl,
                            onGoToRadar = { currentDestination = MainDestination.RADAR },
                            syncSettings = directSyncState.settings,
                            isSyncing = directSyncState.isSyncing,
                            onPokeMascot = viewModel::pokeMascot,
                            onOpenWidgetStudio = { showWidgetStudio = true },
                            onShareApp = { showShareSheet = true },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    MainDestination.RADAR -> {
                        RadarScreen(
                            radarState = radarState,
                            directSyncState = directSyncState,
                            minedBundle = minedBundle,
                            scanLogs = scanLogs,
                            onStartScan = viewModel::runDeepRadarScan,
                            onRunDirectSync = { viewModel.runDirectFreeSync(isAuto = false) },
                            onToggleAutoSync = viewModel::setAutoSyncEnabled,
                            onSelectSyncInterval = viewModel::setSyncIntervalHours,
                            onResyncMined = viewModel::resyncMinedForms,
                            onOpenWidgetStudio = { showWidgetStudio = true },
                            onOpenUrl = openUrl,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    MainDestination.SAVED -> {
                        val savedCount = allOpportunities.count { it.statusEnum == ApplicationStatus.SAVED }
                        val appliedCount = allOpportunities.count { it.statusEnum == ApplicationStatus.APPLIED }
                        val selectedCount = allOpportunities.count { it.statusEnum == ApplicationStatus.SELECTED }
                        val totalTracked = savedCount + appliedCount + selectedCount

                        SavedScreen(
                            allTrackedCount = totalTracked,
                            savedCount = savedCount,
                            appliedCount = appliedCount,
                            selectedCount = selectedCount,
                            opportunities = savedOpportunities,
                            activeFilter = savedTabFilter,
                            onSelectFilter = { viewModel.savedTabFilter.value = it },
                            onOpenDetail = viewModel::openDetail,
                            onToggleSave = viewModel::toggleQuickSave,
                            onOpenUrl = openUrl,
                            onExploreClick = { currentDestination = MainDestination.EXPLORE },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    MainDestination.GUIDE -> {
                        GuideScreen(
                            githubRepo = directSyncState.settings.githubRepo,
                            updateUiState = updateUiState,
                            onCopyTemplate = { label, text ->
                                copyTextToClipboard(context, label, text)
                                scope.launch {
                                    snackbarHostState.showSnackbar("$label copiada al portapapeles")
                                }
                            },
                            onShareApp = { showShareSheet = true },
                            onSaveGithubRepo = viewModel::saveGithubRepoAndCheck,
                            onCheckForUpdate = { viewModel.checkForAppUpdate(isManual = true) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    selectedOpportunity?.let { opp ->
        OpportunityDetailSheet(
            opportunity = opp,
            onDismiss = viewModel::closeDetail,
            onOpenUrl = openUrl,
            onCopyUrl = { url ->
                copyTextToClipboard(context, opp.title, url)
                scope.launch {
                    snackbarHostState.showSnackbar("Enlace copiado")
                }
            },
            onShare = { shareOpportunity(context, opp.title, opp.brand, opp.formUrl) },
            onUpdateStatus = { newStatus -> viewModel.updateStatus(opp.id, newStatus) },
            onSaveNotes = { notes -> viewModel.updateNotes(opp.id, notes) },
            onDelete = { viewModel.deleteOpportunity(opp.id) }
        )
    }

    if (showAddSheet) {
        AddOrAnalyzeSheet(
            analyzeState = analyzeState,
            onDismiss = { showAddSheet = false },
            onAnalyzeInput = viewModel::analyzeUrlOrPost,
            onSaveAnalyzed = viewModel::saveAnalyzedDraft,
            onResetAnalyze = viewModel::resetAnalyzeState,
            onSaveManual = viewModel::saveManualOpportunity
        )
    }

    if (showWidgetStudio) {
        val settings = directSyncState.settings
        MascotWidgetStudioSheet(
            userName = settings.userName,
            selectedTheme = WidgetTheme.fromId(settings.widgetTheme),
            notificationsEnabled = settings.notificationsEnabled,
            message = WidgetUpdater.buildMascotMessage(settings, isRefreshing = directSyncState.isSyncing),
            badgeText = WidgetUpdater.buildBadgeText(settings, mini = false),
            miniBadgeText = WidgetUpdater.buildBadgeText(settings, mini = true),
            pokeCount = settings.mascotPokeCount,
            onSaveUserName = viewModel::setUserName,
            onSelectTheme = viewModel::setWidgetTheme,
            onToggleNotifications = viewModel::setNotificationsEnabled,
            onPokeMascot = viewModel::pokeMascot,
            onPinWidget = viewModel::pinWidgetToHome,
            onSendTestNotification = viewModel::sendTestNotification,
            onShareApp = {
                showWidgetStudio = false
                showShareSheet = true
            },
            onDismiss = { showWidgetStudio = false }
        )
    }

    if (showShareSheet) {
        ShareAppSheet(
            onFeedback = { msg ->
                scope.launch { snackbarHostState.showSnackbar(msg) }
            },
            onDismiss = { showShareSheet = false }
        )
    }

    val currentSettings = directSyncState.settings
    if (!currentSettings.hasAskedUserName && currentSettings.userName.isBlank()) {
        WelcomeNameDialog(
            initialName = currentSettings.userName,
            onSaveName = viewModel::setUserName,
            onSkip = viewModel::dismissNamePrompt
        )
    }

    updateUiState.availableUpdate?.let { info ->
        UpdateAvailableDialog(
            updateInfo = info,
            userName = currentSettings.userName,
            onUpdateNow = { downloadUrl ->
                viewModel.dismissUpdateDialog()
                openUrl(downloadUrl)
            },
            onLater = viewModel::dismissUpdateDialog,
            onSkipVersion = viewModel::skipUpdateVersion
        )
    }
}

private fun destinationIcon(dest: MainDestination, selected: Boolean) = when (dest) {
    MainDestination.EXPLORE -> if (selected) Icons.Rounded.Explore else Icons.Outlined.Explore
    MainDestination.RADAR -> if (selected) Icons.Rounded.TravelExplore else Icons.Outlined.TravelExplore
    MainDestination.SAVED -> if (selected) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder
    MainDestination.GUIDE -> if (selected) Icons.Rounded.MenuBook else Icons.Outlined.MenuBook
}

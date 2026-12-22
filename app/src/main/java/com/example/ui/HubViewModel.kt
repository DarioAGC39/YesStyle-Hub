package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiRadarRepository
import com.example.data.AnalyzeState
import com.example.data.AppDatabase
import com.example.data.ApplicationStatus
import com.example.data.DeadlineFilter
import com.example.data.MinedFormsBundle
import com.example.data.OpportunityEntity
import com.example.data.OpportunityRepository
import com.example.data.ProductCategory
import com.example.data.RadarScanState
import com.example.data.ScanLogEntity
import com.example.data.SocialChannel
import com.example.data.SourceType
import com.example.notify.FormNotificationHelper
import com.example.sync.DirectFormMiner
import com.example.sync.SyncPreferences
import com.example.sync.SyncScheduler
import com.example.sync.SyncSettings
import com.example.update.AppUpdateChecker
import com.example.update.AppUpdateInfo
import com.example.update.UpdateCheckResult
import com.example.util.daysUntilDeadline
import com.example.widget.WidgetTheme
import com.example.widget.WidgetUpdater
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "HubViewModel"

data class DashboardStats(
    val totalCount: Int = 0,
    val closingSoonCount: Int = 0,
    val savedCount: Int = 0,
    val appliedCount: Int = 0,
    val googleFormsCount: Int = 0
)

data class DirectSyncUiState(
    val isSyncing: Boolean = false,
    val progressMessage: String = "",
    val settings: SyncSettings = SyncSettings()
)

data class UpdateUiState(
    val isChecking: Boolean = false,
    val availableUpdate: AppUpdateInfo? = null,
    val statusMessage: String = ""
)

class HubViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    private val repository = OpportunityRepository(database.opportunityDao())
    private val aiRadar = AiRadarRepository()
    private val syncPrefs = SyncPreferences(application)

    val searchQuery = MutableStateFlow("")
    val selectedCategory = MutableStateFlow(ProductCategory.ALL)
    val selectedDeadline = MutableStateFlow(DeadlineFilter.ALL)
    val onlyGoogleForms = MutableStateFlow(false)
    val onlySocialProfiles = MutableStateFlow(false)

    // Saved screen tab filter
    val savedTabFilter = MutableStateFlow<ApplicationStatus?>(null)

    private val _radarState = MutableStateFlow<RadarScanState>(RadarScanState.Idle)
    val radarState: StateFlow<RadarScanState> = _radarState.asStateFlow()

    private val _analyzeState = MutableStateFlow<AnalyzeState>(AnalyzeState.Idle)
    val analyzeState: StateFlow<AnalyzeState> = _analyzeState.asStateFlow()

    private val _selectedOpportunity = MutableStateFlow<OpportunityEntity?>(null)
    val selectedOpportunity: StateFlow<OpportunityEntity?> = _selectedOpportunity.asStateFlow()

    private val _minedBundle = MutableStateFlow<MinedFormsBundle?>(null)
    val minedBundle: StateFlow<MinedFormsBundle?> = _minedBundle.asStateFlow()

    private val _directSyncState = MutableStateFlow(DirectSyncUiState(settings = syncPrefs.read()))
    val directSyncState: StateFlow<DirectSyncUiState> = _directSyncState.asStateFlow()

    private val _updateUiState = MutableStateFlow(UpdateUiState())
    val updateUiState: StateFlow<UpdateUiState> = _updateUiState.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    val allOpportunities: StateFlow<List<OpportunityEntity>> = repository.allOpportunities
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val scanLogs: StateFlow<List<ScanLogEntity>> = repository.scanLogs
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val dashboardStats: StateFlow<DashboardStats> = allOpportunities
        .combine(MutableStateFlow(System.currentTimeMillis())) { list, now ->
            DashboardStats(
                totalCount = list.size,
                closingSoonCount = list.count { opp ->
                    val d = daysUntilDeadline(opp.deadlineEpochMillis, now)
                    d != null && d in 0..7
                },
                savedCount = list.count { it.statusEnum == ApplicationStatus.SAVED },
                appliedCount = list.count {
                    it.statusEnum == ApplicationStatus.APPLIED ||
                        it.statusEnum == ApplicationStatus.SELECTED
                },
                googleFormsCount = list.count { it.sourceTypeEnum == SourceType.GOOGLE_FORM }
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = DashboardStats()
        )

    val filteredOpportunities: StateFlow<List<OpportunityEntity>> = combine(
        allOpportunities,
        searchQuery,
        selectedCategory,
        selectedDeadline,
        combine(onlyGoogleForms, onlySocialProfiles) { forms, social -> forms to social }
    ) { list, query, category, deadline, (formsOnly, socialOnly) ->
        val now = System.currentTimeMillis()
        val normalizedQuery = query.trim().lowercase()
        list.filter { item ->
            val matchesQuery = normalizedQuery.isEmpty() ||
                item.title.lowercase().contains(normalizedQuery) ||
                item.brand.lowercase().contains(normalizedQuery) ||
                item.description.lowercase().contains(normalizedQuery) ||
                item.requirements.lowercase().contains(normalizedQuery) ||
                item.formUrl.lowercase().contains(normalizedQuery)

            val matchesCategory = category == ProductCategory.ALL ||
                item.categoryEnum == category ||
                (category != ProductCategory.MULTI && item.categoryEnum == ProductCategory.MULTI)

            val matchesForms = !formsOnly ||
                item.sourceTypeEnum == SourceType.GOOGLE_FORM ||
                item.sourceTypeEnum == SourceType.FORM_HUB ||
                item.formUrl.contains("forms.cloud.microsoft", true) ||
                item.formUrl.contains("forms.office.com", true) ||
                item.formUrl.contains("paperform.co", true) ||
                item.formUrl.contains("typeform.com", true) ||
                item.formUrl.contains("tally.so", true) ||
                item.formUrl.contains("socialladder.rkiapps.com", true) ||
                item.formUrl.contains("notion.site", true)

            val matchesSocial = !socialOnly ||
                item.sourceTypeEnum == SourceType.SOCIAL_PROFILE ||
                item.formUrl.contains("instagram.com", true) ||
                item.formUrl.contains("tiktok.com", true) ||
                item.formUrl.contains("linktr.ee", true) ||
                item.formUrl.contains("beacons.ai", true)

            val days = daysUntilDeadline(item.deadlineEpochMillis, now)
            val matchesDeadline = when (deadline) {
                DeadlineFilter.ALL -> true
                DeadlineFilter.CLOSING_SOON -> days != null && days in 0..7
                DeadlineFilter.THIS_MONTH -> days != null && days in 0..30
                DeadlineFilter.CONTINUOUS -> item.deadlineEpochMillis == null
                DeadlineFilter.EXACT_DATE -> item.deadlineEpochMillis != null
            }

            matchesQuery && matchesCategory && matchesForms && matchesSocial && matchesDeadline
        }.sortedWith(
            compareBy<OpportunityEntity>(
                {
                    val d = daysUntilDeadline(it.deadlineEpochMillis, now)
                    when {
                        d != null && d in 0..7 -> 0
                        d != null && d in 8..30 -> 1
                        it.sourceTypeEnum == SourceType.GOOGLE_FORM -> 2
                        it.discoveredByRadar -> 3
                        it.isOfficialVerified -> 4
                        else -> 5
                    }
                },
                { it.deadlineEpochMillis ?: Long.MAX_VALUE },
                { -it.lastUpdatedMillis }
            )
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val savedOpportunities: StateFlow<List<OpportunityEntity>> = combine(
        allOpportunities,
        savedTabFilter
    ) { list, filter ->
        val tracked = list.filter { it.statusEnum != ApplicationStatus.NONE }
        if (filter == null) tracked else tracked.filter { it.statusEnum == filter }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    init {
        FormNotificationHelper.createChannel(application)
        viewModelScope.launch {
            allOpportunities.collect { list ->
                if (list.isNotEmpty()) {
                    val now = System.currentTimeMillis()
                    val closingSoon = list.count { opp ->
                        val d = daysUntilDeadline(opp.deadlineEpochMillis, now)
                        d != null && d in 0..7
                    }
                    syncPrefs.updateCatalogCounts(list.size, closingSoon)
                    _directSyncState.value = _directSyncState.value.copy(settings = syncPrefs.read())
                    WidgetUpdater.updateAll(getApplication(), isRefreshing = _directSyncState.value.isSyncing)
                }
            }
        }
        viewModelScope.launch {
            _minedBundle.value = repository.ensureSeeded(getApplication())
            val settings = syncPrefs.read()
            _directSyncState.value = _directSyncState.value.copy(settings = settings)
            SyncScheduler.scheduleOrCancel(getApplication(), settings.autoSyncEnabled, settings.intervalHours)
            val intervalMs = TimeUnit.HOURS.toMillis(settings.intervalHours.coerceAtLeast(12L))
            val now = System.currentTimeMillis()
            val isDue = settings.lastSyncMillis == 0L || (now - settings.lastSyncMillis) >= intervalMs
            if (settings.autoSyncEnabled && isDue) {
                runDirectFreeSync(isAuto = true)
            }
            val updateDue = settings.githubRepo.isNotBlank() &&
                (now - settings.lastUpdateCheckMillis) >= TimeUnit.HOURS.toMillis(6L)
            if (updateDue) {
                checkForAppUpdate(isManual = false)
            }
        }
    }

    fun runDirectFreeSync(isAuto: Boolean = false) {
        if (_directSyncState.value.isSyncing) return
        viewModelScope.launch {
            _directSyncState.value = _directSyncState.value.copy(
                isSyncing = true,
                progressMessage = "Conectando con los hubs oficiales…"
            )
            WidgetUpdater.updateAll(getApplication(), isRefreshing = true)
            try {
                val result = DirectFormMiner.mineAllHubs { msg ->
                    _directSyncState.value = _directSyncState.value.copy(progressMessage = msg)
                }
                val inserted = repository.insertNewOpportunities(result.items)
                if (result.hubsSucceeded > 0) {
                    syncPrefs.recordSyncResult(
                        timestampMillis = result.timestampMillis,
                        newCount = inserted,
                        hubsOk = result.hubsSucceeded,
                        closedSkipped = result.closedSkipped
                    )
                }
                if (inserted > 0) {
                    syncPrefs.addUnseenNewForms(inserted)
                    if (isAuto) {
                        val brands = result.items.take(3).map { it.brand }
                        FormNotificationHelper.notifyNewForms(getApplication(), inserted, brands)
                    }
                }
                _directSyncState.value = _directSyncState.value.copy(
                    isSyncing = false,
                    progressMessage = "",
                    settings = syncPrefs.read()
                )
                WidgetUpdater.updateAll(getApplication(), isRefreshing = false)
                if (result.hubsSucceeded == 0) {
                    if (!isAuto) {
                        _snackbarEvents.emit("Sin conexión a los hubs. Revisa tu internet e inténtalo de nuevo.")
                    }
                } else if (!isAuto) {
                    val msg = if (inserted > 0) {
                        "Actualización gratis lista: $inserted nuevos formularios (${result.hubsSucceeded} hubs revisados)"
                    } else {
                        "Todo al día: ${result.hubsSucceeded} hubs revisados · ${result.closedSkipped} cerrados omitidos"
                    }
                    _snackbarEvents.emit(msg)
                } else if (inserted > 0) {
                    _snackbarEvents.emit("Actualización automática: $inserted nuevos formularios añadidos")
                }
            } catch (e: CancellationException) {
                _directSyncState.value = _directSyncState.value.copy(
                    isSyncing = false,
                    progressMessage = ""
                )
                WidgetUpdater.updateAll(getApplication(), isRefreshing = false)
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Direct free sync failed", e)
                _directSyncState.value = _directSyncState.value.copy(
                    isSyncing = false,
                    progressMessage = ""
                )
                WidgetUpdater.updateAll(getApplication(), isRefreshing = false)
                if (!isAuto) {
                    _snackbarEvents.emit("No se pudo actualizar ahora. Verifica tu conexión a internet.")
                }
            }
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        syncPrefs.setNotificationsEnabled(enabled)
        _directSyncState.value = _directSyncState.value.copy(settings = syncPrefs.read())
        viewModelScope.launch {
            _snackbarEvents.emit(
                if (enabled) "Notificaciones de Yuri activadas" else "Notificaciones pausadas"
            )
        }
    }

    fun setWidgetTheme(theme: WidgetTheme) {
        syncPrefs.setWidgetTheme(theme.id)
        _directSyncState.value = _directSyncState.value.copy(settings = syncPrefs.read())
        WidgetUpdater.updateAll(getApplication(), isRefreshing = false)
    }

    fun setUserName(rawName: String) {
        syncPrefs.setUserName(rawName)
        val updated = syncPrefs.read()
        _directSyncState.value = _directSyncState.value.copy(settings = updated)
        WidgetUpdater.updateAll(getApplication(), isRefreshing = false)
        viewModelScope.launch {
            val first = WidgetUpdater.firstNameOf(updated.userName)
            _snackbarEvents.emit(
                if (first != null) "¡Encantada, $first! Yuri te avisará por tu nombre"
                else "Nombre eliminado; Yuri usará un saludo general"
            )
        }
    }

    fun dismissNamePrompt() {
        syncPrefs.markUserNameAsked()
        _directSyncState.value = _directSyncState.value.copy(settings = syncPrefs.read())
    }

    fun saveGithubRepoAndCheck(rawInput: String) {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            syncPrefs.setGithubRepo("")
            _directSyncState.value = _directSyncState.value.copy(settings = syncPrefs.read())
            _updateUiState.value = UpdateUiState(statusMessage = "Repositorio eliminado.")
            return
        }
        val slug = AppUpdateChecker.normalizeRepoSlug(trimmed)
        if (slug == null) {
            _updateUiState.value = _updateUiState.value.copy(
                statusMessage = "Formato inválido. Usa usuario/repositorio o la URL de GitHub."
            )
            return
        }
        syncPrefs.setGithubRepo(slug)
        _directSyncState.value = _directSyncState.value.copy(settings = syncPrefs.read())
        checkForAppUpdate(isManual = true)
    }

    fun checkForAppUpdate(isManual: Boolean = true) {
        if (_updateUiState.value.isChecking) return
        val settings = syncPrefs.read()
        if (settings.githubRepo.isBlank()) {
            if (isManual) {
                _updateUiState.value = _updateUiState.value.copy(
                    statusMessage = "Primero guarda tu repositorio público de GitHub (usuario/repositorio)."
                )
            }
            return
        }
        viewModelScope.launch {
            _updateUiState.value = _updateUiState.value.copy(
                isChecking = true,
                statusMessage = if (isManual) "Buscando nueva versión en GitHub…" else _updateUiState.value.statusMessage
            )
            val result = AppUpdateChecker.checkLatestRelease(settings.githubRepo)
            syncPrefs.recordUpdateCheck(System.currentTimeMillis())
            _directSyncState.value = _directSyncState.value.copy(settings = syncPrefs.read())
            when (result) {
                is UpdateCheckResult.UpdateAvailable -> {
                    val info = result.info
                    val shouldPopup = isManual || info.latestTag != settings.skippedUpdateTag
                    _updateUiState.value = UpdateUiState(
                        isChecking = false,
                        availableUpdate = if (shouldPopup) info else null,
                        statusMessage = "¡Nueva versión v${info.latestVersion} disponible!"
                    )
                    if (!isManual && shouldPopup && info.latestTag != settings.notifiedUpdateTag) {
                        if (FormNotificationHelper.notifyAppUpdate(getApplication(), info)) {
                            syncPrefs.setNotifiedUpdateTag(info.latestTag)
                        }
                    }
                }
                is UpdateCheckResult.UpToDate -> {
                    _updateUiState.value = UpdateUiState(
                        isChecking = false,
                        availableUpdate = null,
                        statusMessage = "Tienes la última versión (v${result.currentVersion})."
                    )
                    if (isManual) {
                        _snackbarEvents.emit("¡Ya tienes la última versión (v${result.currentVersion})!")
                    }
                }
                is UpdateCheckResult.Error -> {
                    _updateUiState.value = _updateUiState.value.copy(
                        isChecking = false,
                        statusMessage = result.message
                    )
                    if (isManual) {
                        _snackbarEvents.emit(result.message)
                    }
                }
            }
        }
    }

    fun dismissUpdateDialog() {
        _updateUiState.value = _updateUiState.value.copy(availableUpdate = null)
    }

    fun skipUpdateVersion(tag: String) {
        syncPrefs.setSkippedUpdateTag(tag)
        _directSyncState.value = _directSyncState.value.copy(settings = syncPrefs.read())
        _updateUiState.value = _updateUiState.value.copy(availableUpdate = null)
    }

    fun pokeMascot() {
        syncPrefs.incrementMascotPoke()
        if (syncPrefs.read().unseenNewForms > 0) {
            syncPrefs.clearUnseenNewForms()
        }
        _directSyncState.value = _directSyncState.value.copy(settings = syncPrefs.read())
        WidgetUpdater.updateAll(getApplication(), isRefreshing = false)
    }

    fun clearUnseenNewForms() {
        if (syncPrefs.read().unseenNewForms > 0) {
            syncPrefs.clearUnseenNewForms()
            _directSyncState.value = _directSyncState.value.copy(settings = syncPrefs.read())
            WidgetUpdater.updateAll(getApplication(), isRefreshing = false)
        }
    }

    fun sendTestNotification() {
        val sent = FormNotificationHelper.notifyNewForms(
            context = getApplication(),
            newCount = 2,
            sampleBrands = listOf("Beauty of Joseon", "COSRX"),
            isTest = true
        )
        viewModelScope.launch {
            _snackbarEvents.emit(
                if (sent) "Notificación de prueba enviada" else "Permite las notificaciones en los ajustes de tu móvil"
            )
        }
    }

    fun pinWidgetToHome(mini: Boolean) {
        val ok = WidgetUpdater.requestPinWidget(getApplication(), mini = mini)
        viewModelScope.launch {
            _snackbarEvents.emit(
                if (ok) "Confirma añadir el widget en tu pantalla principal"
                else "Mantén presionada la pantalla de inicio → Widgets → YesStyle Hub"
            )
        }
    }

    fun setAutoSyncEnabled(enabled: Boolean) {
        syncPrefs.setEnabled(enabled)
        val updated = syncPrefs.read()
        _directSyncState.value = _directSyncState.value.copy(settings = updated)
        SyncScheduler.scheduleOrCancel(getApplication(), updated.autoSyncEnabled, updated.intervalHours)
        viewModelScope.launch {
            _snackbarEvents.emit(
                if (enabled) "Auto-actualización gratuita activada" else "Auto-actualización pausada"
            )
        }
    }

    fun setSyncIntervalHours(hours: Long) {
        val safeHours = hours.coerceAtLeast(12L)
        syncPrefs.setIntervalHours(safeHours)
        val updated = syncPrefs.read()
        _directSyncState.value = _directSyncState.value.copy(settings = updated)
        SyncScheduler.scheduleOrCancel(getApplication(), updated.autoSyncEnabled, updated.intervalHours)
    }

    fun resyncMinedForms() {
        viewModelScope.launch {
            val bundle = repository.ensureSeeded(getApplication())
            _minedBundle.value = bundle
            if (bundle != null) {
                _snackbarEvents.emit(
                    "Base verificada cargada: ${bundle.totalForms} forms (${bundle.googleFormsCount} Google Forms)"
                )
            }
        }
    }

    fun selectCategory(category: ProductCategory) {
        selectedCategory.value = category
    }

    fun selectDeadline(filter: DeadlineFilter) {
        selectedDeadline.value = filter
    }

    fun toggleOnlyGoogleForms() {
        onlyGoogleForms.value = !onlyGoogleForms.value
    }

    fun toggleOnlySocialProfiles() {
        onlySocialProfiles.value = !onlySocialProfiles.value
    }

    fun clearFilters() {
        searchQuery.value = ""
        selectedCategory.value = ProductCategory.ALL
        selectedDeadline.value = DeadlineFilter.ALL
        onlyGoogleForms.value = false
        onlySocialProfiles.value = false
    }

    fun openDetail(opportunity: OpportunityEntity) {
        _selectedOpportunity.value = opportunity
    }

    fun closeDetail() {
        _selectedOpportunity.value = null
    }

    fun toggleQuickSave(opportunity: OpportunityEntity) {
        val next = if (opportunity.statusEnum == ApplicationStatus.NONE) {
            ApplicationStatus.SAVED
        } else {
            ApplicationStatus.NONE
        }
        viewModelScope.launch {
            repository.updateStatus(opportunity.id, next)
            _selectedOpportunity.value = _selectedOpportunity.value?.let {
                if (it.id == opportunity.id) it.copy(status = next.name) else it
            }
            val msg = if (next == ApplicationStatus.SAVED) {
                "Guardada en Mis envíos"
            } else {
                "Quitada de guardadas"
            }
            _snackbarEvents.emit(msg)
        }
    }

    fun updateStatus(id: String, status: ApplicationStatus) {
        viewModelScope.launch {
            repository.updateStatus(id, status)
            _selectedOpportunity.value = _selectedOpportunity.value?.let {
                if (it.id == id) it.copy(status = status.name) else it
            }
            _snackbarEvents.emit("Estado actualizado: ${status.label}")
        }
    }

    fun updateNotes(id: String, notes: String) {
        viewModelScope.launch {
            repository.updateNotes(id, notes)
            _selectedOpportunity.value = _selectedOpportunity.value?.let {
                if (it.id == id) it.copy(personalNotes = notes) else it
            }
            _snackbarEvents.emit("Notas guardadas")
        }
    }

    fun deleteOpportunity(id: String) {
        viewModelScope.launch {
            repository.deleteOpportunity(id)
            if (_selectedOpportunity.value?.id == id) {
                _selectedOpportunity.value = null
            }
            _snackbarEvents.emit("Oportunidad eliminada")
        }
    }

    fun runDeepRadarScan(
        category: ProductCategory,
        region: String,
        prioritizeGoogleForms: Boolean,
        selectedChannels: Set<SocialChannel>
    ) {
        if (_radarState.value is RadarScanState.Running) return
        viewModelScope.launch {
            _radarState.value = RadarScanState.Running("Iniciando radar web y redes sociales…")
            try {
                val result = aiRadar.runDeepWebSearch(
                    category = category,
                    region = region,
                    prioritizeGoogleForms = prioritizeGoogleForms,
                    selectedChannels = selectedChannels,
                    onProgress = { msg ->
                        _radarState.value = RadarScanState.Running(msg)
                    }
                )
                val inserted = repository.insertNewOpportunities(result.opportunities)
                val channelLabel = if (selectedChannels.size == SocialChannel.entries.size) {
                    "Web + Redes"
                } else {
                    selectedChannels.joinToString("/") { it.label.substringBefore(" ") }
                }
                val summaryTitle = "${category.label} · $region · $channelLabel"
                repository.logScan(summaryTitle, result)
                _radarState.value = RadarScanState.Success(result, inserted)
                _snackbarEvents.emit(
                    if (inserted > 0) {
                        "Radar IA añadió $inserted nuevas oportunidades"
                    } else {
                        "Búsqueda completada (${result.groundedSources.size} fuentes verificadas)"
                    }
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Deep radar scan timed out", e)
                _radarState.value = RadarScanState.Error(
                    "La búsqueda superó el tiempo límite. Inténtalo de nuevo."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Deep radar scan failed", e)
                _radarState.value = RadarScanState.Error(
                    e.localizedMessage ?: "No se pudo completar la búsqueda automatizada."
                )
            }
        }
    }

    fun resetRadarState() {
        _radarState.value = RadarScanState.Idle
    }

    fun analyzeUrlOrPost(rawInput: String) {
        viewModelScope.launch {
            _analyzeState.value = AnalyzeState.Analyzing
            try {
                val (draft, risk) = aiRadar.analyzeUrlOrPost(rawInput)
                _analyzeState.value = AnalyzeState.Ready(draft, risk)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Analyze timed out", e)
                _analyzeState.value = AnalyzeState.Error("El análisis tardó demasiado. Inténtalo de nuevo.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Analyze failed", e)
                _analyzeState.value = AnalyzeState.Error(
                    e.localizedMessage ?: "No se pudo analizar ese enlace o texto."
                )
            }
        }
    }

    fun saveAnalyzedDraft(draft: OpportunityEntity) {
        viewModelScope.launch {
            repository.saveOpportunity(draft)
            _analyzeState.value = AnalyzeState.Idle
            _snackbarEvents.emit("Agregada a Explorar y Mis envíos")
        }
    }

    fun saveManualOpportunity(
        title: String,
        brand: String,
        formUrl: String,
        category: ProductCategory,
        deadlineText: String,
        deadlineMillis: Long?,
        requirements: String,
        region: String
    ) {
        viewModelScope.launch {
            val cleanUrl = formUrl.trim().let {
                if (it.startsWith("http://") || it.startsWith("https://")) it else "https://$it"
            }
            val type = when {
                cleanUrl.contains("docs.google.com/forms", true) || cleanUrl.contains("forms.gle", true) ->
                    SourceType.GOOGLE_FORM
                cleanUrl.contains("yesstyle.com", true) ->
                    SourceType.OFFICIAL_PORTAL
                cleanUrl.contains("linktr.ee", true) ->
                    SourceType.FORM_HUB
                else -> SourceType.BRAND_PR
            }
            val now = System.currentTimeMillis()
            val item = OpportunityEntity(
                id = "manual_${now}_${cleanUrl.hashCode()}",
                title = title.trim(),
                brand = brand.trim().ifBlank { "YesStyle / Marca PR" },
                category = category.name,
                sourceType = type.name,
                formUrl = cleanUrl,
                sourceUrl = cleanUrl,
                deadlineText = deadlineText.trim().ifBlank { "Abierta / sin fecha" },
                deadlineEpochMillis = deadlineMillis,
                requirements = requirements.trim().ifBlank { "Revisar formulario" },
                regionEligibility = region.trim().ifBlank { "Global" },
                description = "Oportunidad guardada manualmente por ti.",
                isOfficialVerified = cleanUrl.contains("yesstyle.com", true),
                isUserAdded = true,
                status = ApplicationStatus.SAVED.name,
                safetyNote = "Verifica el origen antes de enviar datos sensibles.",
                createdAtMillis = now,
                lastUpdatedMillis = now
            )
            repository.saveOpportunity(item)
            _snackbarEvents.emit("Formulario agregado correctamente")
        }
    }

    fun resetAnalyzeState() {
        _analyzeState.value = AnalyzeState.Idle
    }
}

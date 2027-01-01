package com.sortify.aurora.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sortify.aurora.SortifyApp
import com.sortify.aurora.automation.AutomationScheduler
import com.sortify.aurora.automation.AutomationSettings
import com.sortify.aurora.automation.Rule
import com.sortify.aurora.automation.RuleEngine
import com.sortify.aurora.convert.ConversionResult
import com.sortify.aurora.convert.ConvertOptions
import com.sortify.aurora.convert.ConverterRunner
import com.sortify.aurora.convert.TargetFormat
import com.sortify.aurora.notify.Notifications
import com.sortify.aurora.data.LocationStats
import com.sortify.aurora.data.MoveRecordEntity
import com.sortify.aurora.data.StatsCache
import com.sortify.aurora.data.OrganizeBatchEntity
import com.sortify.aurora.data.WatchedLocationEntity
import com.sortify.aurora.domain.Category
import com.sortify.aurora.domain.MappingConfig
import com.sortify.aurora.domain.asFolderPath
import com.sortify.aurora.domain.isInsideOrganizeRoot
import com.sortify.aurora.domain.OrganizeAction
import com.sortify.aurora.domain.OrganizePlan
import com.sortify.aurora.domain.OrganizePlanner
import com.sortify.aurora.domain.ScanResult
import com.sortify.aurora.data.ConvertHistoryStore
import com.sortify.aurora.data.ConvertRecord
import com.sortify.aurora.domain.ScannedFile
import com.sortify.aurora.domain.categoryStats
import com.sortify.aurora.engine.BrokenFileChecker
import com.sortify.aurora.engine.DuplicateFinder
import com.sortify.aurora.engine.ScanProgress
import com.sortify.aurora.permission.AllFilesAccess
import com.sortify.aurora.permission.AllFilesStatus
import com.sortify.aurora.ui.theme.ThemeMode
import com.sortify.aurora.util.StorageInfo
import com.sortify.aurora.util.readStorage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.sortify.aurora.engine.ScanOptionsStore
import com.sortify.aurora.R
import com.sortify.aurora.util.AppStrings
import com.sortify.aurora.domain.ExternalDestination
import com.sortify.aurora.data.ExternalDestinationStore
import com.sortify.aurora.engine.PathAccessOps
import com.sortify.aurora.engine.PathBatchRunner
import com.sortify.aurora.engine.PathScanner
import com.sortify.aurora.engine.PathUndo
import com.sortify.aurora.fs.PathAccess
import com.sortify.aurora.fs.StorageRef
import com.sortify.aurora.fs.StoragePaths
import java.io.File
import com.sortify.aurora.automation.DefaultLocations
import com.sortify.aurora.automation.StatsRefreshScheduler
import com.sortify.aurora.engine.GlobalIndex
import com.sortify.aurora.engine.IndexedFile
import com.sortify.aurora.notify.BackgroundJobs

class AppViewModel(private val app: SortifyApp) : ViewModel() {
    private val locationDao = app.database.locationDao()
    private val batchDao = app.database.batchDao()
    private val pathScanner = PathScanner(list = { PathAccess.list(it) }, readHead = { PathAccess.readHead(it) })
    private val pathRunner = PathBatchRunner(app.database.batchDao(), app.gate)
    private val pathUndo = PathUndo(app.database.batchDao(), locationDao, app.gate)
    private val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val statsCache = StatsCache(app)

    val locations: StateFlow<List<WatchedLocationEntity>> =
        locationDao.observeAll().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val batches: StateFlow<List<OrganizeBatchEntity>> =
        batchDao.observeBatches().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _selectedId = MutableStateFlow<Long?>(null)

    private var pendingSelection: WatchedLocationEntity? = null
    val selectedId: StateFlow<Long?> = _selectedId.asStateFlow()

    private val _scanResult = MutableStateFlow<ScanResult?>(null)
    val scanResult: StateFlow<ScanResult?> = _scanResult.asStateFlow()

    private val _deepLink = MutableStateFlow<Destination?>(null)
    val deepLink: StateFlow<Destination?> = _deepLink.asStateFlow()

    private val _automation = MutableStateFlow(app.automationStore.settings())
    val automation: StateFlow<AutomationSettings> = _automation.asStateFlow()

    private val _rules = MutableStateFlow(app.automationStore.rules())
    val rules: StateFlow<List<Rule>> = _rules.asStateFlow()

    private val _convert = MutableStateFlow(ConvertUi())
    val convert: StateFlow<ConvertUi> = _convert.asStateFlow()

    private var lastNotifyMs = 0L

    private val _excluded = MutableStateFlow<Set<String>>(emptySet())
    val excluded: StateFlow<Set<String>> = _excluded.asStateFlow()

    private val _renames = MutableStateFlow<Map<String, String>>(emptyMap())
    val renames: StateFlow<Map<String, String>> = _renames.asStateFlow()

    private val _lowRes = MutableStateFlow(app.performance.lowResource())
    val lowResource: StateFlow<Boolean> = _lowRes.asStateFlow()

    private val _pending = MutableStateFlow(0)
    val pendingCount: StateFlow<Int> = _pending.asStateFlow()

    private val _cachedStats = MutableStateFlow<LocationStats?>(null)
    val cachedStats: StateFlow<LocationStats?> = _cachedStats.asStateFlow()

    private val _scan = MutableStateFlow(ScanUi())
    val scan: StateFlow<ScanUi> = _scan.asStateFlow()

    private val _config = MutableStateFlow(MappingConfig(externalDestinations = ExternalDestinationStore.load(app)))
    val config: StateFlow<MappingConfig> = _config.asStateFlow()

    private val _plan = MutableStateFlow<OrganizePlan?>(null)
    val plan: StateFlow<OrganizePlan?> = _plan.asStateFlow()

    private val _run = MutableStateFlow(RunUi())
    val run: StateFlow<RunUi> = _run.asStateFlow()

    private val _analysis = MutableStateFlow(AnalysisUi())
    val analysis: StateFlow<AnalysisUi> = _analysis.asStateFlow()

    private val _defaultAction = MutableStateFlow(
        prefs.getString(KEY_ACTION, null)
            ?.let { name -> runCatching { OrganizeAction.valueOf(name) }.getOrNull() }
            ?: OrganizeAction.COPY
    )
    val defaultAction: StateFlow<OrganizeAction> = _defaultAction.asStateFlow()

    private val _themeMode = MutableStateFlow(readThemeMode())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _storage = MutableStateFlow(readStorage(app))
    val storage: StateFlow<StorageInfo?> = _storage.asStateFlow()

    private val _allFiles = MutableStateFlow(AllFilesUi(AllFilesAccess.status(), false))
    val allFiles: StateFlow<AllFilesUi> = _allFiles.asStateFlow()

    val onboardingDone: Boolean get() = prefs.getBoolean(KEY_ONBOARDING, false)

    private val _notices = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val notices: SharedFlow<String> = _notices.asSharedFlow()

    private var scanJob: Job? = null
    private var planJob: Job? = null
    private var runJob: Job? = null
    private var analysisJob: Job? = null

    private fun selected(): WatchedLocationEntity? =
        locations.value.firstOrNull { it.id == _selectedId.value }
            ?: pendingSelection?.takeIf { it.id == _selectedId.value }

    private fun clearDerived() {
        _scanResult.value = null
        _plan.value = null
        _analysis.value = AnalysisUi()
        _excluded.value = emptySet()
        _renames.value = emptyMap()
    }

    fun select(id: Long) {
        if (_selectedId.value == id) return
        _selectedId.value = id
        _cachedStats.value = statsCache.load(id)
        clearDerived()
        _scan.value = ScanUi()
    }

    init {
        BackgroundJobs.organize = { runJob?.cancel() }
        BackgroundJobs.convert = { convertJob?.cancel() }

        viewModelScope.launch {
            locations.collect { list ->
                if (_selectedId.value == null && list.isNotEmpty()) select(list.first().id)
            }
        }
    }

    fun seedDefaultLocations() = viewModelScope.launch(Dispatchers.IO) {
        DefaultLocations.seedIfNeeded(app)
        StatsRefreshScheduler.runNow(app)
    }

    private val _globalIndex = MutableStateFlow<List<IndexedFile>?>(null)

    private val _sourceFilter = MutableStateFlow<SourceFilter?>(null)

    val sourceFilter: StateFlow<SourceFilter?> = _sourceFilter

    fun clearSourceFilter() {
        _sourceFilter.value = null
    }

    fun prepareOrganize(items: List<Pair<String, Boolean>>) {
        if (items.isEmpty()) return
        val folders = items.filter { it.second }
        if (folders.isNotEmpty()) {
            if (items.size > 1) {
                _scan.value = ScanUi(message = AppStrings.get(R.string.organize_pick_one_folder))
                return
            }
            _sourceFilter.value = null
            addPathLocation(folders.first().first)
            return
        }
        val parents = items.map { java.io.File(it.first).parent }.distinct()
        val parent = parents.singleOrNull()
        if (parent == null) {
            _scan.value = ScanUi(message = AppStrings.get(R.string.organize_pick_one_folder))
            return
        }
        _sourceFilter.value = SourceFilter(
            locationRef = StorageRef.ofPath(parent),
            uris = items.map { StorageRef.ofPath(it.first) }.toSet()
        )
        addPathLocation(parent)
    }

    val globalIndex: StateFlow<List<IndexedFile>?> = _globalIndex

    fun loadGlobalIndex() = viewModelScope.launch(Dispatchers.IO) {
        _globalIndex.value = GlobalIndex.load(app)
    }

    fun addPathLocation(path: String) = viewModelScope.launch(Dispatchers.IO) {
        val ref = StorageRef.ofPath(path)
        val id = locationDao.getByUri(ref)?.id ?: locationDao.insert(
            WatchedLocationEntity(
                treeUri = ref,
                displayPath = path,
                addedAt = System.currentTimeMillis()
            )
        )
        pendingSelection = WatchedLocationEntity(
            id = id,
            treeUri = ref,
            displayPath = path,
            addedAt = System.currentTimeMillis()
        )
        select(id)
    }

    fun removeLocation(id: Long) {
        if (_run.value.running) {
            viewModelScope.launch { _notices.emit(AppStrings.get(R.string.wait_before_remove)) }
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val location = locationDao.getById(id) ?: return@launch
            locationDao.delete(id)
            statsCache.remove(id)
            app.indexStore.remove(id)
            if (_selectedId.value == id) {
                _selectedId.value = null
                _cachedStats.value = null
                clearDerived()
                _scan.value = ScanUi()
            }
        }
    }

    fun setExcludedFolders(folders: Set<String>) {
        val location = selected() ?: return
        val current = ScanOptionsStore.load(app, location.id)
        ScanOptionsStore.save(app, location.id, current.copy(excludedFolders = folders))
        scanSelected()
    }

    fun scanSelected() {
        val location = selected() ?: run {
            viewModelScope.launch { _notices.emit(AppStrings.get(R.string.scan_no_location)) }
            return
        }
        if (scanJob?.isActive == true || _run.value.running) return
        scanJob = viewModelScope.launch(Dispatchers.IO) {
            _scan.value = ScanUi(scanning = true)
            Notifications.scanStarted(app, location.displayPath)
            try {
                val previous = app.indexStore.load(location.id)
                val scanProgress: (ScanProgress) -> Unit = { p ->
                    _scan.update { it.copy(progress = p) }
                    if (throttled()) Notifications.scanProgress(app, location.displayPath, p.filesFound)
                }
                val scanOptions = ScanOptionsStore.load(app, location.id)
                val pathRoot = pathRootFor(location.treeUri) ?: error(AppStrings.get(R.string.scan_legacy_location))
                val result = pathScanner.scan(pathRoot, previous, scanOptions, scanProgress)
                app.indexStore.save(location.id, result.files)
                Notifications.scanDone(app, location.displayPath, result.files.size)
                when {
                    result.files.isEmpty() && result.unreadableFolders > 0 && !File(pathRoot).exists() ->
                        _notices.emit(AppStrings.get(R.string.scan_root_missing, pathRoot))
                    result.files.isEmpty() && result.unreadableFolders > 0 ->
                        _notices.emit(AppStrings.get(R.string.scan_unreadable))
                    result.files.isEmpty() -> _notices.emit(AppStrings.get(R.string.scan_empty))
                }
                _scanResult.value = result
                val stats = LocationStats(
                    scannedAt = result.scannedAt,
                    fileCount = result.files.size,
                    folderCount = result.folderCount,
                    totalBytes = result.totalBytes,
                    categories = result.files.categoryStats()
                )
                statsCache.save(location.id, stats)
                _cachedStats.value = stats
                _analysis.value = AnalysisUi()
                locationDao.updateScan(
                    location.id,
                    result.scannedAt,
                    result.files.size,
                    result.folderCount,
                    result.totalBytes
                )
                _scan.value = ScanUi(
                    message = if (result.unreadableFolders > 0) {
                        AppStrings.get(R.string.vm_unreadable_folders, result.unreadableFolders)
                    } else {
                        null
                    }
                )
                replan()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _scan.value = ScanUi(message = AppStrings.get(R.string.scan_failed, e.message ?: AppStrings.get(R.string.unknown_label)))
            }
        }
    }

    fun cancelScan() {
        if (scanJob?.isActive != true) return
        scanJob?.cancel()
        _scan.value = ScanUi(message = AppStrings.get(R.string.scan_cancelled_msg))
        Notifications.scanCancelled(app)
    }

    fun toggleExcluded(documentId: String) {
        _excluded.update { current -> if (documentId in current) current - documentId else current + documentId }
        replan()
    }

    fun renameFile(documentId: String, name: String) {
        val trimmed = name.trim()
        _renames.update { current ->
            if (trimmed.isEmpty()) current - documentId else current + (documentId to trimmed)
        }
        replan()
    }

    fun resetPerFile() {
        _excluded.value = emptySet()
        _renames.value = emptyMap()
        _config.update { it.copy(categoryOverrides = emptyMap()) }
        replan()
    }

    private fun pathRootFor(stored: String): String? = when {
        StorageRef.isPath(stored) -> StorageRef.pathOf(stored)
        PathAccess.hasDirectAccess() -> StorageRef.rootPathOf(stored)
        else -> null
    }

    private fun existingNames(stored: String, dir: String): Set<String> {
        val root = pathRootFor(stored) ?: return emptySet()
        return PathAccessOps.listNames(if (dir.isEmpty()) root else "$root/$dir")
    }

    private fun replan() {
        val result = _scanResult.value ?: return
        val location = selected() ?: return
        planJob?.cancel()
        planJob = viewModelScope.launch(Dispatchers.IO) {
            val cfg = _config.value
            val planFiles = _sourceFilter.value
                ?.takeIf { it.locationRef == location.treeUri }
                ?.let { filter -> result.files.filter { it.uri in filter.uris } }
                ?: result.files
            val overrides = ruleOverrides(planFiles, cfg)
            val existing = OrganizePlanner.destinationDirs(planFiles, cfg, overrides).associateWith { dir ->
                existingNames(location.treeUri, dir)
            }
            val externalExisting = cfg.externalDestinations.values.associate { ext ->
                val extDir = StorageRef.pathOf(ext.treeUri)
                "ext:${ext.treeUri}" to (extDir?.let { PathAccessOps.listNames(it) } ?: emptySet())
            }
            _plan.value = OrganizePlanner.plan(planFiles, cfg, existing + externalExisting, overrides, _excluded.value, _renames.value)
        }
    }

    fun setRootName(name: String) {
        _config.update { it.copy(rootName = name) }
        replan()
    }

    private fun inOrganizeRootOfAnyLocation(path: String): Boolean = isInsideOrganizeRoot(
        path,
        locations.value.mapNotNull { StorageRef.pathOf(it.treeUri) },
        _config.value.rootName.asFolderPath(MappingConfig.DEFAULT_ROOT)
    )

    fun setExternalDestination(category: Category, path: String): Boolean {
        if (!PathAccess.hasDirectAccess()) return false
        val dir = runCatching { File(path).canonicalFile }.getOrNull() ?: return false
        val canonical = dir.path
        if (!dir.isDirectory || !dir.canWrite()) return false
        if (!StoragePaths.isAllowed(canonical) || StoragePaths.isRestricted(canonical)) return false
        if (inOrganizeRootOfAnyLocation(canonical)) return false
        _config.update {
            it.copy(externalDestinations = it.externalDestinations + (category to ExternalDestination(StorageRef.ofPath(canonical), canonical)))
        }
        ExternalDestinationStore.save(app, _config.value.externalDestinations)
        replan()
        return true
    }

    fun clearExternalDestination(category: Category) {
        _config.update { it.copy(externalDestinations = it.externalDestinations - category) }
        ExternalDestinationStore.save(app, _config.value.externalDestinations)
        replan()
    }

    fun setFolderName(category: Category, name: String) {
        _config.update { it.copy(categoryFolders = it.categoryFolders + (category to name)) }
        replan()
    }

    fun setFileCategory(documentId: String, category: Category?) {
        _config.update { cfg ->
            cfg.copy(
                categoryOverrides = if (category == null) {
                    cfg.categoryOverrides - documentId
                } else {
                    cfg.categoryOverrides + (documentId to category)
                }
            )
        }
        replan()
    }

    fun setDefaultAction(action: OrganizeAction) {
        _defaultAction.value = action
        prefs.edit().putString(KEY_ACTION, action.name).apply()
    }

    fun startOrganize(action: OrganizeAction) {
        val location = selected() ?: return
        val plan = _plan.value ?: return
        if (plan.moves.isEmpty() || _run.value.running) return
        val pathRoot = pathRootFor(location.treeUri)
        if (pathRoot == null) {
            _run.value = RunUi(error = AppStrings.get(R.string.scan_legacy_location))
            return
        }
        val externalInsideRoot = _config.value.externalDestinations.values.any { ext ->
            StorageRef.pathOf(ext.treeUri)?.let { inOrganizeRootOfAnyLocation(it) } == true
        }
        if (externalInsideRoot) {
            _run.value = RunUi(error = AppStrings.get(R.string.external_dest_inside_root))
            return
        }
        _run.value = RunUi(running = true)
        runJob = viewModelScope.launch(Dispatchers.IO) {
            Notifications.organizeStarted(app, plan.moves.size)
            try {
                val result = pathRunner.run(location.id, pathRoot, plan, action) { p ->
                    _run.update { it.copy(progress = p) }
                    if (throttled()) Notifications.organizeProgress(app, p.processed, p.total)
                }
                Notifications.organizeDone(app, result.done, result.failed)
                _run.value = RunUi(result = result)
                clearDerived()
                _scan.value = ScanUi(message = AppStrings.get(R.string.location_changed))
            } catch (e: CancellationException) {
                _run.value = RunUi(error = AppStrings.get(R.string.organize_cancelled_msg))
                throw e
            } catch (e: Exception) {
                _run.value = RunUi(error = AppStrings.get(R.string.organize_failed, e.message ?: AppStrings.get(R.string.unknown_label)).also { com.sortify.aurora.engine.AppLog.error(it, e) })
            }
        }
    }

    fun cancelRun() {
        runJob?.cancel()
    }

    fun dismissRun() {
        _run.value = RunUi()
    }

    fun undo(batchId: Long) {
        if (_run.value.running) {
            viewModelScope.launch { _notices.emit(AppStrings.get(R.string.wait_before_undo)) }
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val r = pathUndo.undoIfPath(batchId) ?: error(AppStrings.get(R.string.scan_legacy_location))
                clearDerived()
                StatsRefreshScheduler.runNow(app)
                _scan.value = ScanUi(message = AppStrings.get(R.string.location_changed))
                _notices.emit(AppStrings.get(R.string.vm_undo_result, r.restored, r.copiesRemoved, r.failed))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _notices.emit(e.message ?: AppStrings.get(R.string.undo_failed_msg))
            }
        }
    }

    fun findDuplicates() {
        val result = _scanResult.value ?: return
        if (analysisJob?.isActive == true) return
        analysisJob = viewModelScope.launch(Dispatchers.IO) {
            _analysis.update { it.copy(running = true, done = 0, total = 0, message = AppStrings.get(R.string.finding_duplicates)) }
            try {
                val groups = DuplicateFinder.find(app, result.files, partialBytes = app.performance.partialHashBytes()) { done, total ->
                    _analysis.update { it.copy(done = done, total = total) }
                }
                _analysis.update { it.copy(running = false, done = 0, total = 0, duplicates = groups, message = null) }
            } catch (e: CancellationException) {
                _analysis.update { it.copy(running = false, message = AppStrings.get(R.string.search_cancelled)) }
                throw e
            } catch (e: Exception) {
                _analysis.update { it.copy(running = false, message = AppStrings.get(R.string.failed_prefix, e.message ?: AppStrings.get(R.string.unknown_label))) }
            }
        }
    }

    fun checkBroken() {
        val result = _scanResult.value ?: return
        if (analysisJob?.isActive == true) return
        analysisJob = viewModelScope.launch(Dispatchers.IO) {
            _analysis.update { it.copy(running = true, done = 0, total = 0, message = AppStrings.get(R.string.checking_files)) }
            try {
                val broken = BrokenFileChecker.check(app, result.files) { done, total ->
                    _analysis.update { it.copy(done = done, total = total) }
                }
                _analysis.update { it.copy(running = false, done = 0, total = 0, broken = broken, message = null) }
            } catch (e: CancellationException) {
                _analysis.update { it.copy(running = false, message = AppStrings.get(R.string.check_cancelled)) }
                throw e
            } catch (e: Exception) {
                _analysis.update { it.copy(running = false, message = AppStrings.get(R.string.failed_prefix, e.message ?: AppStrings.get(R.string.unknown_label))) }
            }
        }
    }

    fun cancelAnalysis() {
        analysisJob?.cancel()
    }

    fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
        prefs.edit().putString(KEY_THEME, mode.name).apply()
    }

    private var changeJob: kotlinx.coroutines.Job? = null

    fun onStorageChanged() {
        changeJob?.cancel()
        changeJob = viewModelScope.launch {
            kotlinx.coroutines.delay(3_000)
            refreshStorage()
            refreshAllFiles()
            if (selectedId.value != null && !scan.value.scanning) scanSelected()
        }
    }

    fun refreshStorage() {
        _storage.value = readStorage(app)
    }

    fun refreshAllFiles() {
        val status = AllFilesAccess.status()
        if (status == AllFilesStatus.GRANTED) {
            prefs.edit().putBoolean(KEY_ALL_FILES_SEEN, true).putBoolean(KEY_REVOKED, false).apply()
        } else if (status == AllFilesStatus.NOT_GRANTED && prefs.getBoolean(KEY_ALL_FILES_SEEN, false)) {
            prefs.edit().putBoolean(KEY_ALL_FILES_SEEN, false).putBoolean(KEY_REVOKED, true).apply()
        }
        val notice = status == AllFilesStatus.NOT_GRANTED && prefs.getBoolean(KEY_REVOKED, false)
        _allFiles.value = AllFilesUi(status, notice)
    }

    fun dismissRevokedNotice() {
        prefs.edit().putBoolean(KEY_REVOKED, false).apply()
        _allFiles.update { it.copy(revokedNotice = false) }
    }

    fun completeOnboarding() {
        prefs.edit().putBoolean(KEY_ONBOARDING, true).apply()
    }

    private fun readThemeMode(): ThemeMode =
        prefs.getString(KEY_THEME, null)
            ?.let { name -> runCatching { ThemeMode.valueOf(name) }.getOrNull() }
            ?: ThemeMode.DARK

    fun recordsOf(batchId: Long): Flow<List<MoveRecordEntity>> = batchDao.observeRecords(batchId)

    private fun ruleOverrides(files: List<ScannedFile>, cfg: MappingConfig): Map<String, String> {
        val enabled = _rules.value.filter { it.enabled }
        if (enabled.isEmpty()) return emptyMap()
        return files.mapNotNull { file ->
            if (cfg.categoryOverrides.containsKey(file.documentId)) return@mapNotNull null
            RuleEngine.match(file, enabled)?.let { rule ->
                file.documentId to RuleEngine.destinationPath(rule, cfg.rootName)
            }
        }.toMap()
    }

    private fun throttled(): Boolean {
        val now = System.currentTimeMillis()
        if (now - lastNotifyMs < app.performance.notifyIntervalMs()) return false
        lastNotifyMs = now
        return true
    }

    fun setLowResource(on: Boolean) {
        app.performance.setLowResource(on)
        _lowRes.value = on
        AutomationScheduler.apply(app, _automation.value)
    }

    fun openFromNotification(intent: Intent?) {
        val name = intent?.getStringExtra(Notifications.EXTRA_DESTINATION) ?: return
        runCatching { Destination.valueOf(name) }.getOrNull()?.let { _deepLink.value = it }
    }

    fun consumeDeepLink() {
        _deepLink.value = null
    }

    fun setAutomation(settings: AutomationSettings) {
        app.automationStore.save(settings)
        _automation.value = settings
        AutomationScheduler.apply(app, settings)
    }

    fun saveRules(rules: List<Rule>) {
        app.automationStore.saveRules(rules)
        _rules.value = rules
        replan()
    }

    fun refreshCache() {
        _selectedId.value?.let { id -> _cachedStats.value = statsCache.load(id) }
        _pending.value = locations.value.sumOf { app.automationStore.pending(it.id) }
    }

    fun notice(message: String) {
        viewModelScope.launch { _notices.emit(message) }
    }

    private val convertHistoryStore = ConvertHistoryStore(app)
    private val _convertHistory = MutableStateFlow(convertHistoryStore.all())
    val convertHistory: StateFlow<List<ConvertRecord>> = _convertHistory.asStateFlow()
    private var convertJob: Job? = null

    fun convertFile(
        source: Uri,
        sourceName: String,
        target: TargetFormat,
        quality: Int,
        outputDir: File,
        options: ConvertOptions = ConvertOptions()
    ) {
        if (_convert.value.running) return
        _convert.value = ConvertUi(running = true)
        Notifications.conversionStarted(app, sourceName)
        convertJob = viewModelScope.launch(Dispatchers.IO) {
            val runner = ConverterRunner(app)
            try {
                val result = if (target == TargetFormat.EXTRACT) {
                    val outcome = runner.extract(source, sourceName, outputDir)
                    val skippedNote = if (outcome.skipped > 0) AppStrings.get(R.string.entries_skipped, outcome.skipped) else ""
                    ConversionResult(
                        savedName = "${outcome.folderName} (${AppStrings.get(R.string.count_files, outcome.files)}$skippedNote)",
                        bytes = outcome.bytes
                    )
                } else {
                    runner.run(source, sourceName, target, quality, outputDir, options)
                }
                recordConvert(sourceName, target, result.savedName, true, AppStrings.get(R.string.success_title))
                Notifications.conversionDone(app, sourceName, result.savedName)
                _convert.value = ConvertUi(result = result)
            } catch (e: CancellationException) {
                recordConvert(sourceName, target, "", false, AppStrings.get(R.string.eng_cancelled))
                _convert.value = ConvertUi(message = AppStrings.get(R.string.convert_cancelled))
                throw e
            } catch (e: Exception) {
                val message = e.message ?: AppStrings.get(R.string.unknown_label)
                recordConvert(sourceName, target, "", false, message)
                Notifications.conversionFailed(app, sourceName, message)
                _convert.value = ConvertUi(message = AppStrings.get(R.string.failed_prefix, message))
            }
        }
    }

    fun mergePdfs(sources: List<Uri>, outputDir: File) {
        if (_convert.value.running) return
        _convert.value = ConvertUi(running = true)
        val label = "${sources.size} PDF"
        Notifications.conversionStarted(app, label)
        convertJob = viewModelScope.launch(Dispatchers.IO) {
            val runner = ConverterRunner(app)
            try {
                val result = runner.merge(sources, outputDir)
                recordConvert(label, TargetFormat.MERGE, result.savedName, true, AppStrings.get(R.string.success_title))
                Notifications.conversionDone(app, label, result.savedName)
                _convert.value = ConvertUi(result = result)
            } catch (e: CancellationException) {
                recordConvert(label, TargetFormat.MERGE, "", false, AppStrings.get(R.string.eng_cancelled))
                _convert.value = ConvertUi(message = AppStrings.get(R.string.convert_cancelled))
                throw e
            } catch (e: Exception) {
                val message = e.message ?: AppStrings.get(R.string.unknown_label)
                recordConvert(label, TargetFormat.MERGE, "", false, message)
                Notifications.conversionFailed(app, label, message)
                _convert.value = ConvertUi(message = AppStrings.get(R.string.failed_prefix, message))
            }
        }
    }

    fun convertBatch(
        items: List<Pair<Uri, String>>,
        target: TargetFormat,
        quality: Int,
        options: ConvertOptions,
        outputDir: File
    ) {
        if (_convert.value.running || items.isEmpty()) return
        _convert.value = ConvertUi(running = true)
        val label = AppStrings.get(R.string.count_files, items.size)
        Notifications.conversionStarted(app, label)
        convertJob = viewModelScope.launch(Dispatchers.IO) {
            val runner = ConverterRunner(app)
            var done = 0
            var failed = 0
            try {
                for ((uri, name) in items) {
                    try {
                        val result = runner.run(uri, name, target, quality, outputDir, options)
                        done++
                        recordConvert(name, target, result.savedName, true, AppStrings.get(R.string.success_title))
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        failed++
                        recordConvert(name, target, "", false, e.message ?: AppStrings.get(R.string.eng_failed_short))
                    }
                }
                val summary = AppStrings.get(R.string.batch_done, done, failed)
                Notifications.conversionDone(app, label, summary)
                _convert.value = ConvertUi(message = summary)
            } catch (e: CancellationException) {
                recordConvert(label, target, "", false, AppStrings.get(R.string.eng_cancelled))
                _convert.value = ConvertUi(message = AppStrings.get(R.string.batch_cancelled))
                throw e
            }
        }
    }

    fun convertBatchCombined(items: List<Pair<Uri, String>>, archive: TargetFormat, outputDir: File) {
        if (_convert.value.running || items.size < 2) return
        _convert.value = ConvertUi(running = true)
        val label = AppStrings.get(R.string.count_files, items.size)
        Notifications.conversionStarted(app, label)
        convertJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                val savedName = ConverterRunner(app).combine(items, archive, outputDir)
                recordConvert(label, archive, savedName, true, AppStrings.get(R.string.success_title))
                val summary = AppStrings.get(R.string.combine_done, items.size, savedName)
                Notifications.conversionDone(app, label, summary)
                _convert.value = ConvertUi(message = summary)
            } catch (e: CancellationException) {
                recordConvert(label, archive, "", false, AppStrings.get(R.string.eng_cancelled))
                _convert.value = ConvertUi(message = AppStrings.get(R.string.batch_cancelled))
                throw e
            } catch (e: Exception) {
                val message = e.message ?: AppStrings.get(R.string.eng_failed_short)
                recordConvert(label, archive, "", false, message)
                _convert.value = ConvertUi(message = message)
            }
        }
    }

        override fun onCleared() {
        BackgroundJobs.organize = null
        BackgroundJobs.convert = null
        super.onCleared()
    }

    fun cancelConvert() {
        convertJob?.cancel()
    }

    private fun recordConvert(sourceName: String, target: TargetFormat, outputName: String, ok: Boolean, message: String) {
        convertHistoryStore.add(
            ConvertRecord(
                sourceName = sourceName,
                target = target.label,
                outputName = outputName,
                ok = ok,
                message = message,
                at = System.currentTimeMillis()
            )
        )
        _convertHistory.value = convertHistoryStore.all()
    }

    fun clearConvert() {
        _convert.value = ConvertUi()
    }

    private companion object {
        const val PREFS = "settings"
        const val KEY_ACTION = "default_action"
        const val KEY_THEME = "theme_mode"
        const val KEY_ONBOARDING = "onboarding_done"
        const val KEY_ALL_FILES_SEEN = "all_files_seen"
        const val KEY_REVOKED = "all_files_revoked_notice"
    }
}

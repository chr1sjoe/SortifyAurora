package com.sortify.aurora.ui.screens

import com.sortify.aurora.ui.components.glassDialogColor
import com.sortify.aurora.ui.components.DialogBlurBehind
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import com.sortify.aurora.ui.icons.SortifyIcons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sortify.aurora.R
import com.sortify.aurora.external.ExternalEdit
import com.sortify.aurora.engine.TransferResult
import com.sortify.aurora.convert.ArchiveType
import com.sortify.aurora.convert.PathArchiver
import com.sortify.aurora.engine.NameRules
import com.sortify.aurora.fs.FsEntry
import com.sortify.aurora.fs.PathAccess
import com.sortify.aurora.fs.StoragePaths
import com.sortify.aurora.util.AppStrings
import com.sortify.aurora.util.FileOpener
import com.sortify.aurora.util.toReadableSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import com.sortify.aurora.ui.theme.SortifyMonoFont
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import com.sortify.aurora.ui.preview.FilePreviewPanel
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.draw.rotate
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.sortify.aurora.ui.theme.SortifyBrand
import com.sortify.aurora.ui.theme.MotionTokens
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import com.sortify.aurora.ui.components.sharedFileBounds
import com.sortify.aurora.ui.components.sharedFallbackEnter
import com.sortify.aurora.ui.components.sharedFallbackExit
import com.sortify.aurora.ui.components.ambientBlueGlow
import com.sortify.aurora.util.MotionCompat
import androidx.compose.foundation.layout.fillMaxSize
import com.sortify.aurora.ui.components.frostedGlass
import com.sortify.aurora.ui.theme.LocalSortifyDark

internal const val SORT_NAME = 0
internal const val SORT_SIZE = 1
internal const val SORT_TYPE = 2
internal const val SORT_DATE = 3
private const val DEVICE_PATH = "/storage/emulated/0"
internal const val FS_ROOT = "/"

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ColumnScope.PathBrowser(
    onSearch: (() -> Unit)? = null,
    rootPath: String,
    startPath: String,
    jumpTargets: List<Pair<String, String>>,
    onManageLocations: () -> Unit,
    onOrganize: (List<Pair<String, Boolean>>) -> Unit,
    extraMenu: List<Pair<String, () -> Unit>> = emptyList()
) {
    var current by remember(rootPath) { mutableStateOf(startPath) }
    var entries by remember(rootPath) { mutableStateOf<List<FsEntry>?>(null) }
    var loading by remember(rootPath) { mutableStateOf(true) }
    var reload by remember(rootPath) { mutableStateOf(0) }
    var loadedPath by remember(rootPath) { mutableStateOf<String?>(null) }
    var message by remember(rootPath) { mutableStateOf<String?>(null) }
    var renaming by remember(rootPath) { mutableStateOf<FsEntry?>(null) }
    var deleting by remember(rootPath) { mutableStateOf<List<FsEntry>?>(null) }
    val floatContext = androidx.compose.ui.platform.LocalContext.current
    var copying by remember(rootPath) { mutableStateOf<List<FsEntry>?>(null) }
    var moving by remember(rootPath) { mutableStateOf(false) }
    var archiving by remember(rootPath) { mutableStateOf<List<FsEntry>?>(null) }
    var selected by remember(rootPath) { mutableStateOf<Set<String>>(emptySet()) }
    var selectMode by remember(rootPath) { mutableStateOf(false) }
    var sortKey by remember(rootPath) { mutableStateOf(SORT_NAME) }
    var sortDesc by remember(rootPath) { mutableStateOf(false) }
    var topMenu by remember(rootPath) { mutableStateOf(false) }
    var jumpMenu by remember(rootPath) { mutableStateOf(false) }
    var fabMenu by remember(rootPath) { mutableStateOf(false) }
    val fabRotation by animateFloatAsState(
        targetValue = if (fabMenu) 45f else 0f,
        animationSpec = MotionTokens.defaultSpatial<Float>(),
        label = "fab-rotation"
    )
    var previewing by remember { mutableStateOf<FsEntry?>(null) }
    var creating by remember(rootPath) { mutableStateOf(false) }
    var creatingFile by remember(rootPath) { mutableStateOf(false) }
    var editing by remember(rootPath) { mutableStateOf<String?>(null) }
    var archivePath by remember(rootPath) { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var marksKey by remember(rootPath) { mutableStateOf<String?>(null) }
    var showTrash by remember(rootPath) { mutableStateOf(false) }
    var showLog by remember(rootPath) { mutableStateOf(false) }
    if (showLog) LogDialog { showLog = false }

    if (showTrash) {
        TrashDialog {
            showTrash = false
            reload++
        }
    }

    LaunchedEffect(current) { com.sortify.aurora.engine.AppLog.info("folder $current") }

    LaunchedEffect(current, reload) {
        if (loadedPath != current) {
            entries = null
            loading = true
        }
        do {
            val target = current
            val fresh = withContext(Dispatchers.IO) { runCatching { PathAccess.browse(target) }.getOrNull() }
            if (fresh == null || !sameListing(entries, fresh)) entries = fresh
            loadedPath = target
            loading = false
            val poll = PathAccess.isPrivilegedFolder(target)
            if (poll) kotlinx.coroutines.delay(4_000)
        } while (poll)
    }
    LaunchedEffect(current) {
        selected = emptySet()
        selectMode = false
    }

    val refreshHandler = remember { android.os.Handler(android.os.Looper.getMainLooper()) }
    DisposableEffect(current) {
        val dir = java.io.File(current)
        val bump = Runnable { reload++ }
        val mask = android.os.FileObserver.CREATE or android.os.FileObserver.DELETE or
            android.os.FileObserver.MOVED_FROM or android.os.FileObserver.MOVED_TO or
            android.os.FileObserver.MODIFY or android.os.FileObserver.CLOSE_WRITE
        val observer = if (dir.isDirectory && PathAccess.canObserve(current)) {
            object : android.os.FileObserver(dir, mask) {
                override fun onEvent(event: Int, path: String?) {
                    refreshHandler.removeCallbacks(bump)
                    refreshHandler.postDelayed(bump, 400)
                }
            }
        } else null
        observer?.startWatching()
        onDispose {
            observer?.stopWatching()
            refreshHandler.removeCallbacks(bump)
        }
    }
    fun openStaged(entry: FsEntry, use: (File) -> Unit) {
        if (!PathAccess.isPrivilegedFolder(entry.path)) {
            use(File(entry.path))
            return
        }
        scope.launch {
            val file = withContext(Dispatchers.IO) { PathAccess.stage(entry.path, context.cacheDir) }
            if (file == null) message = AppStrings.get(R.string.access_denied) else use(file)
        }
    }

    marksKey?.let { key ->
        MarksDialog(
            key = key,
            onDismiss = { marksKey = null },
            onOpen = { path ->
                marksKey = null
                scope.launch {
                    val parent = path.substringBeforeLast('/')
                    val entry = withContext(Dispatchers.IO) {
                        runCatching { PathAccess.browse(parent)?.firstOrNull { it.name == path.substringAfterLast('/') } }.getOrNull()
                    }
                    if (entry == null) {
                        message = AppStrings.get(R.string.marks_missing)
                    } else if (entry.isDirectory) {
                        previewing = null
                        current = entry.path
                    } else {
                        current = parent
                        com.sortify.aurora.engine.AppLog.info("open ${path}")
                        openStaged(entry) { file -> previewing = entry.copy(path = file.path) }
                    }
                }
            }
        )
    }

    fun launchAction(items: List<FsEntry>, singleFailMessage: Int, action: (FsEntry) -> Boolean) {
        scope.launch {
            message = runAll(items, singleFailMessage, action)
            selected = emptySet()
            selectMode = false
            reload++
        }
    }

    var deletePercent by remember(rootPath) { mutableStateOf<Int?>(null) }

    val failures = remember(rootPath) { mutableListOf<String>() }
    var failedReport by remember(rootPath) { mutableStateOf<List<String>>(emptyList()) }

    if (failedReport.isNotEmpty()) {
        ReportDialog(stringResource(R.string.op_delete_failed, failedReport.size), failedReport) {
            failedReport = emptyList()
        }
    }

    var operation by remember(rootPath) { mutableStateOf<Int?>(null) }
    var report by remember(rootPath) { mutableStateOf<Pair<String, List<String>>?>(null) }
    val cancel = remember(rootPath) { java.util.concurrent.atomic.AtomicBoolean(false) }

    operation?.let { TransferProgressDialog(it) { cancel.set(true) } }
    report?.let { ReportDialog(it.first, it.second) { report = null } }

    var collision by remember(rootPath) { mutableStateOf<Triple<List<FsEntry>, String, Boolean>?>(null) }
    var conflicts by remember(rootPath) { mutableStateOf<List<Conflict>>(emptyList()) }
    var choices by remember(rootPath) { mutableStateOf<Map<String, CollisionChoice>>(emptyMap()) }

    fun launchTransfer(items: List<FsEntry>, dest: String, move: Boolean, picked: Map<String, CollisionChoice> = emptyMap()) {
        cancel.set(false)
        operation = 0
        com.sortify.aurora.external.OperationService.start(floatContext)
        scope.launch {
            val lines = withContext(Dispatchers.IO) {
                var succeeded = 0
                val problems = mutableListOf<String>()
                items.forEachIndexed { index, item ->
                    val names = PathAccess.list(dest)
                    val taken = names.orEmpty().map { it.name }.toSet()
                    val choice = picked[item.name]
                    val name = if (choice == CollisionChoice.KEEP_BOTH) com.sortify.aurora.engine.UniqueName.of(item.name, item.isDirectory, taken) else item.name
                    val target = "$dest/$name"
                    val size = runCatching {
                        java.io.File(item.path).walkTopDown().filter { it.isFile }.sumOf { it.length() }
                    }.getOrDefault(0L)
                    val result = when {
                        cancel.get() -> TransferResult.CANCELLED
                        names == null -> TransferResult.FAILED
                        name in taken && (choice != CollisionChoice.REPLACE || item.path == target ||
                            item.path.startsWith("$target/")) -> TransferResult.TARGET_EXISTS
                        else -> {
                            val run = {
                                PathAccess.transfer(item.path, target, move, { cancel.get() }) { bytes ->
                                    val part = if (size > 0) bytes.toFloat() / size else 0f
                                    operation = ((index + part.coerceAtMost(1f)) * 100 / items.size).toInt()
                                }
                            }
                            if (name !in taken) run() else com.sortify.aurora.engine.SafeFiles.replace(
                                target,
                                "$dest/" + com.sortify.aurora.engine.UniqueName.of("$name.lama", true, taken),
                                { from, to -> PathAccess.move(from, to) },
                                run
                            ) { old -> discardReplaced(floatContext, old) }
                        }
                    }
                    if (result == TransferResult.DONE) {
                        succeeded++
                        if (move) com.sortify.aurora.engine.FileMarks.renamed(context, item.path, target)
                    } else {
                        val reason = when (result) {
                            TransferResult.TARGET_EXISTS -> R.string.op_reason_exists
                            TransferResult.SOURCE_MISSING -> R.string.op_reason_missing
                            TransferResult.CANCELLED -> R.string.op_reason_cancelled
                            TransferResult.SOURCE_KEPT -> R.string.op_reason_source_kept
                            TransferResult.NOT_WRITABLE -> R.string.op_reason_not_writable
                            TransferResult.NO_SPACE -> R.string.op_reason_no_space
                            else -> R.string.op_reason_failed
                        }
                        problems.add("${item.name}: ${AppStrings.get(reason)}")
                    }
                }
                succeeded to problems
            }
            com.sortify.aurora.external.OperationService.stop(floatContext)
            operation = null
            report = AppStrings.get(R.string.op_summary, lines.first, items.size) to lines.second
            selected = emptySet()
            selectMode = false
            reload++
        }
    }

    collision?.let { (items, dest, move) ->
        val conflict = conflicts.firstOrNull() ?: return@let
        CollisionDialog(
            conflict = conflict,
            onChoose = { choice, all ->
                val answered = if (all) conflicts else listOf(conflict)
                val next = choices + answered.associate { it.name to choice }
                choices = next
                conflicts = conflicts - answered.toSet()
                if (conflicts.isEmpty()) {
                    collision = null
                    launchTransfer(items, dest, move, next)
                }
            },
            onDismiss = { collision = null }
        )
    }

    fun launchDelete(items: List<FsEntry>, singleFailMessage: Int, action: (FsEntry) -> Boolean) {
        var done = 0
        deletePercent = 0
        failures.clear()
        failedReport = emptyList()
        launchAction(items, singleFailMessage) { item ->
            val before = failures.size
            val ok = action(item)
            if (!ok && failures.size == before) failures.add(item.path)
            done++
            if (done == items.size) failedReport = failures.toList()
            deletePercent = if (done == items.size) null else done * 100 / items.size
            ok
        }
    }

    deletePercent?.let { ProgressPercentDialog(it) }

    val stale = loadedPath != current
    val list = if (stale) null else entries
    val sorted = list?.let { sortEntries(it, sortKey, sortDesc) }
    val allPaths = sorted.orEmpty().map { it.path }.toSet()
    val selectedItems = sorted.orEmpty().filter { it.path in selected }
    val folderCount = sorted.orEmpty().count { it.isDirectory }
    val fileCount = sorted.orEmpty().count { !it.isDirectory }
    val totalBytes = sorted.orEmpty().filter { !it.isDirectory }.sumOf { it.size }
    val storage = remember(current) { storageOf(current) }
    val atRoot = current == rootPath
    val opened = archivePath

    BackHandler(enabled = !atRoot && opened == null) { current = parentOf(current) }

    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (opened != null) {
            ArchiveView(
                archivePath = opened,
                onBack = { archivePath = null },
                onChanged = { reload++ }
            )
        } else {
            Row(Modifier.ambientBlueGlow(), verticalAlignment = Alignment.CenterVertically) {
                if (!atRoot) {
                    TextButton(onClick = { current = parentOf(current) }) {
                        Text(stringResource(R.string.path_pick_up))
                    }
                }
                Box(modifier = Modifier.weight(1f)) {
                    Text(
                        current,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = SortifyMonoFont),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { jumpMenu = true }
                    )
                    DropdownMenu(expanded = jumpMenu, onDismissRequest = { jumpMenu = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.path_jump_root)) },
                            onClick = { jumpMenu = false; current = FS_ROOT }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.path_jump_device)) },
                            onClick = { jumpMenu = false; current = DEVICE_PATH }
                        )
                        jumpTargets.forEach { (label, path) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = { jumpMenu = false; current = path }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.path_jump_manage)) },
                            onClick = { jumpMenu = false; onManageLocations() }
                        )
                    }
                }
                if (onSearch != null) {
                    CircleIconButton(SortifyIcons.Search, label = stringResource(R.string.search_title), onClick = onSearch)
                    Spacer(Modifier.width(4.dp))
                }
                Box {
                    CircleIconButton(SortifyIcons.MoreVert, label = stringResource(R.string.path_action_more), onClick = { topMenu = true })
                    DropdownMenu(expanded = topMenu, onDismissRequest = { topMenu = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.marks_favorites)) },
                            onClick = { topMenu = false; marksKey = com.sortify.aurora.engine.FileMarks.FAVORITES }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.log_title)) },
                            onClick = { topMenu = false; showLog = true }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.trash_title)) },
                            onClick = { topMenu = false; showTrash = true }
                        )
                        extraMenu.forEach { (label, action) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = {
                                    topMenu = false
                                    action()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.path_sort_name)) },
                            onClick = { topMenu = false; sortKey = SORT_NAME }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.path_sort_size)) },
                            onClick = { topMenu = false; sortKey = SORT_SIZE }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.path_sort_type)) },
                            onClick = { topMenu = false; sortKey = SORT_TYPE }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.path_sort_date)) },
                            onClick = { topMenu = false; sortKey = SORT_DATE }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.path_sort_desc)) },
                            onClick = { topMenu = false; sortDesc = !sortDesc }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.path_select_many)) },
                            onClick = {
                                topMenu = false
                                selectMode = !selectMode
                                if (!selectMode) selected = emptySet()
                            }
                        )
                    }
                }
            }
            MutedText(stringResource(R.string.path_actions_hint))
            message?.let { MutedText(it) }

            if (selectMode && sorted != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.path_selected_of, selectedItems.size, sorted.size),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { selected = allPaths }) {
                        Text(stringResource(R.string.path_select_all))
                    }
                    TextButton(onClick = { selected = allPaths - selected }) {
                        Text(stringResource(R.string.path_invert_selection))
                    }
                    TextButton(onClick = { selected = emptySet(); selectMode = false }) {
                        Text(stringResource(R.string.path_clear_selection))
                    }
                }
            }
            if (selectedItems.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .frostedGlass(MaterialTheme.shapes.medium, LocalSortifyDark.current, emphasis = true)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (selectedItems.size == 1 && !selectedItems.first().isDirectory) {
                        TextButton(onClick = {
                            val path = selectedItems.first().path
                            scope.launch {
                                val session = withContext(Dispatchers.IO) { ExternalEdit.prepare(floatContext, path) }
                                if (session == null || !ExternalEdit.open(floatContext, session)) {
                                    message = AppStrings.get(R.string.edit_no_app)
                                }
                            }
                        }) {
                            Text(stringResource(R.string.edit_with))
                        }
                    }
                    TextButton(onClick = { moving = true; copying = selectedItems }) {
                        Text(stringResource(R.string.path_action_move))
                    }
                    TextButton(onClick = { moving = false; copying = selectedItems }) {
                        Text(stringResource(R.string.path_action_copy))
                    }
                    TextButton(onClick = {
                        val paths = selectedItems
                            .filter { java.io.File(it.path).exists() && !StoragePaths.isRestricted(it.path) }
                            .map { it.path }
                        if (paths.isEmpty()) {
                            message = AppStrings.get(R.string.float_no_files)
                        } else if (!android.provider.Settings.canDrawOverlays(floatContext)) {
                            message = AppStrings.get(R.string.float_need_permission)
                            floatContext.startActivity(
                                android.content.Intent(
                                    android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    android.net.Uri.parse("package:${floatContext.packageName}")
                                )
                            )
                        } else {
                            com.sortify.aurora.floating.FloatingDragService.add(floatContext, paths)
                        }
                    }) {
                        Text(stringResource(R.string.float_add))
                    }
                    TextButton(onClick = { onOrganize(selectedItems.map { it.path to it.isDirectory }) }) {
                        Text(stringResource(R.string.path_action_organize))
                    }
                    TextButton(onClick = {
                        val paths = selectedItems.map { it.path }
                        val saved = com.sortify.aurora.engine.FileMarks.list(context, com.sortify.aurora.engine.FileMarks.FAVORITES)
                        val remove = saved.containsAll(paths)
                        val next = if (remove) saved - paths.toSet() else (paths + saved).distinct()
                        com.sortify.aurora.engine.FileMarks.save(context, com.sortify.aurora.engine.FileMarks.FAVORITES, next)
                        message = AppStrings.get(if (remove) R.string.marks_removed else R.string.marks_added)
                    }) {
                        Text(stringResource(R.string.marks_toggle))
                    }
                    TextButton(onClick = { deleting = selectedItems }) {
                        Text(stringResource(R.string.path_action_delete))
                    }
                    TextButton(onClick = { archiving = selectedItems }) {
                        Text(stringResource(R.string.path_action_compress))
                    }
                }
            }

            when {
                !PathAccess.hasDirectAccess() -> MutedText(stringResource(R.string.path_pick_no_access))
                loading || stale -> MutedText(stringResource(R.string.path_pick_loading))
                sorted == null -> MutedText(
                    stringResource(
                        if (StoragePaths.isRestricted(current)) R.string.access_denied
                        else R.string.path_pick_unreadable
                    )
                )
                sorted.isEmpty() -> MutedText(
                    stringResource(
                        R.string.files_empty_folder
                    )
                )
                else -> AnimatedContent(
                    targetState = previewing,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    transitionSpec = {
                        if (MotionCompat.supportsSharedBounds) {
                            fadeIn(animationSpec = MotionTokens.defaultEffects<Float>()) togetherWith
                                fadeOut(animationSpec = MotionTokens.fastEffects<Float>())
                        } else {
                            sharedFallbackEnter() togetherWith sharedFallbackExit()
                        }
                    },
                    label = "preview-or-list"
                ) { shown ->
                    if (shown != null) {
                        FilePreviewPanel(shown, this) { previewing = null }
                    } else LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 120.dp)) {
                    items(sorted, key = { it.path }) { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .combinedClickable(
                                    onClick = {
                                    if (selectMode) {
                                        selected = if (entry.path in selected) selected - entry.path else selected + entry.path
                                    } else if (entry.isDirectory) {
                                        current = entry.path
                                    } else {
                                        com.sortify.aurora.engine.AppLog.info("open ${entry.path}")
                                        openStaged(entry) { file -> previewing = entry.copy(path = file.path) }
                                    }
                                },
                                    onLongClick = {
                                        if (!selectMode) selectMode = true
                                        selected = selected + entry.path
                                    }
                                )
                                .padding(vertical = 4.dp)
                                .sharedFileBounds(entry.path, this@AnimatedContent),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (selectMode) {
                                Checkbox(
                                    checked = entry.path in selected,
                                    onCheckedChange = { checked ->
                                        selected = if (checked) selected + entry.path else selected - entry.path
                                    }
                                )
                            }
                            Box(
                                Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        (if (entry.isDirectory) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant).copy(alpha = 0.14f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    if (entry.isDirectory) SortifyIcons.Folder else SortifyIcons.Document,
                                    contentDescription = null,
                                    tint = if (entry.isDirectory) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    entry.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                MutedText(
                                    if (entry.isDirectory) stringResource(R.string.path_folder_label)
                                    else entry.size.toReadableSize()
                                )
                            }
                            FileMenu(
                                name = entry.name,
                                canOpen = !entry.isDirectory,
                                onOpen = { openStaged(entry) { file -> FileOpener.open(context, file) } },
                                onEdit = if (entry.isDirectory) null else ({ editing = entry.path }),
                                canOpenArchive = !entry.isDirectory && isArchiveName(entry.name),
                                onOpenArchive = { archivePath = entry.path },
                                onRename = { renaming = entry },
                                onCopy = { copying = listOf(entry) },
                                onOrganize = { onOrganize(listOf(entry.path to entry.isDirectory)) },
                                onArchive = { archiving = listOf(entry) },
                                onDelete = { deleting = listOf(entry) }
                            )
                        }
                    }
                }
                }
            }

            MutedText(
                stringResource(R.string.path_info_counts, folderCount, fileCount) + "  ·  " +
                    stringResource(R.string.path_info_size, totalBytes.toReadableSize())
            )
            storage?.let { (free, total) ->
                MutedText(stringResource(R.string.path_info_free, free.toReadableSize(), total.toReadableSize()))
            }
        }
    }
    if (opened == null && previewing == null) {
        Box(modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 96.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box {
                    Box(
                        Modifier
                            .size(56.dp)
                            .shadow(8.dp, CircleShape, spotColor = SortifyBrand.Cyan.copy(alpha = 0.45f))
                            .clip(CircleShape)
                            .background(Brush.linearGradient(SortifyBrand.CtaDark), CircleShape)
                            .springClickable { fabMenu = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            SortifyIcons.Add,
                            contentDescription = stringResource(R.string.path_fab_add),
                            tint = Color(0xFF0B1220),
                            modifier = Modifier.size(24.dp).rotate(fabRotation)
                        )
                    }
                    DropdownMenu(expanded = fabMenu, onDismissRequest = { fabMenu = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.path_new_file)) },
                            onClick = { fabMenu = false; creatingFile = true }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.path_new_folder)) },
                            onClick = { fabMenu = false; creating = true }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.path_action_archive)) },
                            enabled = selectedItems.isNotEmpty(),
                            onClick = { fabMenu = false; archiving = selectedItems }
                        )
                    }
                }
            }
        }
    }
    }

    if (creating) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            containerColor = glassDialogColor(),
            onDismissRequest = { creating = false },
            title = { DialogBlurBehind(); Text(stringResource(R.string.path_new_folder)) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val folderName = name.trim()
                    val error = NameRules.validate(folderName)
                    creating = false
                    if (error != null) {
                        message = error
                    } else {
                        val parent = current
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) { PathAccess.mkdirs("$parent/$folderName") }
                            message = AppStrings.get(
                                if (ok) R.string.path_op_done
                                else if (StoragePaths.isRestricted(parent)) R.string.access_denied
                                else R.string.path_op_failed
                            )
                            reload++
                        }
                    }
                }) { Text(stringResource(R.string.path_action_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { creating = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    if (creatingFile) {
        NewFileDialog(
            onDismiss = { creatingFile = false },
            onCreate = { fileName ->
                creatingFile = false
                val error = NameRules.validate(fileName)
                if (error != null) {
                    message = error
                } else {
                    val path = "$current/$fileName"
                    scope.launch {
                        val ok = withContext(Dispatchers.IO) { PathAccess.createFile(path) }
                        reload++
                        if (ok) editing = path
                        else message = AppStrings.get(
                            if (StoragePaths.isRestricted(current)) R.string.access_denied else R.string.path_op_failed
                        )
                    }
                }
            }
        )
    }

    editing?.let { path -> TextEditorDialog(path, onClose = { editing = null; reload++ }) }

    val renamingNow = renaming
    if (renamingNow != null) {
        var name by remember(renamingNow.path) { mutableStateOf(renamingNow.name) }
        AlertDialog(
            containerColor = glassDialogColor(),
            onDismissRequest = { renaming = null },
            title = { DialogBlurBehind(); Text(stringResource(R.string.path_rename_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (renamingNow.isDirectory) MutedText(stringResource(R.string.path_rename_folder_warning))
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val newName = name.trim()
                    val source = renamingNow
                    val error = NameRules.validate(newName)
                    renaming = null
                    if (error != null) {
                        message = error
                    } else {
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) {
                                val parent = source.path.substringBeforeLast('/')
                                val taken = PathAccess.list(parent)?.any { it.name == newName } ?: true
                                !taken && (
                                    if (source.isDirectory) PathAccess.renameDir(source.path, newName)
                                    else PathAccess.move(source.path, "$parent/$newName")
                                )
                            }
                            if (ok) com.sortify.aurora.engine.FileMarks.renamed(context, source.path, source.path.substringBeforeLast('/') + "/" + newName)
                            message = AppStrings.get(if (ok) R.string.path_op_done else R.string.path_op_failed)
                            reload++
                        }
                    }
                }) { Text(stringResource(R.string.path_action_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { renaming = null }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    val copyingNow = copying
    if (copyingNow != null) {
        PathPickerDialog(
            onPick = { dest ->
                copying = null
                val move = moving
                scope.launch {
                    val found = withContext(Dispatchers.IO) {
                        val existing = PathAccess.list(dest).orEmpty().map { it.name }.toSet()
                        copyingNow.filter { it.name in existing }.map {
                            Conflict(it.name, describe(it.path), describe("$dest/${it.name}"))
                        }
                    }
                    choices = emptyMap()
                    conflicts = found
                    if (found.isEmpty()) launchTransfer(copyingNow, dest, move)
                    else collision = Triple(copyingNow, dest, move)
                }
            },
            onDismiss = { copying = null }
        )
    }

    val archivingNow = archiving
    if (archivingNow != null) {
        val single = archivingNow.size == 1
        val first = archivingNow.first()
        val initialName = when {
            single && first.isDirectory -> first.name
            single -> first.name.substringBeforeLast('.', first.name)
            else -> File(current).name.ifBlank { AppStrings.get(R.string.default_archive_name) }
        }
        ArchiveDialog(
            initialName = initialName,
            folder = current,
            hasFolders = archivingNow.any { it.isDirectory },
            onDismiss = { archiving = null },
            onCreate = { type, level, password, name ->
                archiving = null
                val ext = if (type == ArchiveType.ZIP) ".zip" else ".7z"
                val fileName = if (name.endsWith(ext, ignoreCase = true)) name else name + ext
                message = AppStrings.get(R.string.archive_creating)
                scope.launch {
                    val result = withContext(Dispatchers.IO) {
                        runCatching {
                            PathArchiver.create(
                                archiveEntries(archivingNow),
                                File(current, fileName),
                                type,
                                level,
                                password
                            )
                            fileName
                        }
                    }
                    message = result.fold(
                        onSuccess = { AppStrings.get(R.string.archive_created, it) },
                        onFailure = { it.message ?: AppStrings.get(R.string.eng_failed_short) }
                    )
                    selected = emptySet()
                    selectMode = false
                    reload++
                }
            }
        )
    }

    val deletingNow = deleting
    if (deletingNow != null) {
        val roots = volumeRoots(floatContext)
        fun rootOf(path: String) = roots.firstOrNull { path.startsWith(it.path + "/") }
        val trashable = PathAccess.hasDirectAccess() && deletingNow.all {
            rootOf(it.path) != null && !StoragePaths.isRestricted(it.path)
        }
        AlertDialog(
            containerColor = glassDialogColor(),
            onDismissRequest = { deleting = null },
            title = { DialogBlurBehind(); Text(stringResource(R.string.path_confirm_delete_title)) },
            text = {
                val body = if (deletingNow.size == 1) stringResource(R.string.path_confirm_delete_body, deletingNow.first().name)
                else stringResource(R.string.path_confirm_delete_many, deletingNow.size)
                Text(
                    if (deletingNow.any { it.isDirectory }) body + "\n\n" + stringResource(R.string.path_confirm_delete_folders)
                    else body
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    deleting = null
                    launchDelete(
                        deletingNow,
                        if (StoragePaths.isRestricted(current) && deletingNow.none { it.isDirectory }) R.string.access_denied
                        else R.string.path_delete_partial
                    ) { item ->
                        if (item.isDirectory) PathAccess.deleteTree(item.path).also { failures.addAll(it) }.isEmpty() else PathAccess.delete(item.path)
                    }
                }) { Text(stringResource(R.string.trash_purge)) }
            },
            dismissButton = {
                androidx.compose.foundation.layout.Row {
                    TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.cancel)) }
                    if (trashable) {
                        TextButton(onClick = {
                            deleting = null
                            launchDelete(deletingNow, R.string.trash_failed) { item ->
                                val root = rootOf(item.path)
                                root != null && com.sortify.aurora.engine.TrashStore.trash(java.io.File(item.path), root)
                            }
                        }) { Text(stringResource(R.string.trash_move)) }
                    }
                }
            }
        )
    }
}

private fun describe(path: String): String {
    val file = java.io.File(path)
    if (!file.exists()) return "-"
    val date = java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT, java.text.DateFormat.SHORT)
        .format(java.util.Date(file.lastModified()))
    return if (file.isDirectory) date else "${file.length() / 1024} KB, $date"
}

private fun discardReplaced(context: android.content.Context, path: String) {
    val root = volumeRoots(context).firstOrNull { path.startsWith(it.path + "/") }
    val trashed = root != null && !StoragePaths.isRestricted(path) &&
        com.sortify.aurora.engine.TrashStore.trash(java.io.File(path), root)
    if (!trashed) {
        if (java.io.File(path).isDirectory) PathAccess.deleteTree(path) else PathAccess.delete(path)
    }
}

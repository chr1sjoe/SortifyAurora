package com.sortify.aurora.automation

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ListenableWorker.Result
import androidx.work.WorkerParameters
import com.sortify.aurora.SortifyApp
import com.sortify.aurora.domain.MappingConfig
import com.sortify.aurora.domain.OrganizePlanner
import com.sortify.aurora.notify.Notifications
import kotlinx.coroutines.flow.first
import com.sortify.aurora.engine.ScanOptionsStore
import com.sortify.aurora.fs.StorageRef
import com.sortify.aurora.engine.PathBatchRunner
import com.sortify.aurora.engine.PathScanner
import com.sortify.aurora.fs.PathAccess

class AutomationWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as SortifyApp
        val store = app.automationStore
        val settings = store.settings()
        if (!settings.enabled) return Result.success()
        val rules = store.rules().filter { it.enabled }

        val locations = app.database.locationDao().observeAll().first()
        for (location in locations) {
            if (settings.watched.isNotEmpty() && location.id !in settings.watched) continue
            val pathRoot = StorageRef.pathOf(location.treeUri) ?: continue
            runCatching { checkPathLocation(app, settings, rules, location.id, pathRoot, location.displayPath) }
        }
        return Result.success()
    }

    private suspend fun checkPathLocation(
        app: SortifyApp,
        settings: AutomationSettings,
        rules: List<Rule>,
        locationId: Long,
        rootPath: String,
        label: String
    ) {
        val store = app.automationStore
        val previous = app.indexStore.load(locationId)
        val result = PathScanner(list = { PathAccess.list(it) }, readHead = { PathAccess.readHead(it) })
            .scan(rootPath, previous, ScanOptionsStore.load(app, locationId)) { }
        app.indexStore.save(locationId, result.files)

        val rootFiles = result.files.filter { it.relativeDir.isEmpty() }
        if (previous.isEmpty()) {
            store.markHandled(locationId, rootFiles.map { it.uri })
            store.setPending(locationId, 0)
            return
        }

        val now = System.currentTimeMillis()
        val handled = store.handled(locationId)
        val stable = rootFiles.filter { f ->
            val old = previous[f.uri]
            val newOrChanged = old == null || old.size != f.size || old.lastModified != f.lastModified
            newOrChanged && isStableForAutomation(f.lastModified, now) && f.uri !in handled
        }
        if (stable.isEmpty()) {
            store.setPending(locationId, 0)
            return
        }
        if (!settings.autoApply) {
            val before = store.pending(locationId)
            store.setPending(locationId, stable.size)
            if (settings.notify && before != stable.size) {
                Notifications.automationPending(app, label, stable.size)
            }
            return
        }

        val overrides = stable.mapNotNull { f ->
            RuleEngine.match(f, rules)?.let { rule -> f.documentId to RuleEngine.destinationPath(rule) }
        }.toMap()
        val plan = OrganizePlanner.plan(stable, MappingConfig(includeSubfolders = false), emptyMap(), overrides)
        if (plan.moves.isEmpty()) {
            store.markHandled(locationId, stable.map { it.uri })
            return
        }
        if (settings.notify) Notifications.automationTriggered(app, label, plan.moves.size)
        val batch = PathBatchRunner(app.database.batchDao(), app.gate)
            .run(locationId, rootPath, plan, settings.action) { }
        store.markHandled(locationId, stable.map { it.uri })
        store.setPending(locationId, 0)
        if (settings.notify) Notifications.automationDone(app, label, batch.done, batch.failed)
    }

}

internal const val AUTOMATION_STABLE_MS = 30L * 1000L

internal fun isStableForAutomation(lastModified: Long, now: Long): Boolean =
    now - lastModified > AUTOMATION_STABLE_MS

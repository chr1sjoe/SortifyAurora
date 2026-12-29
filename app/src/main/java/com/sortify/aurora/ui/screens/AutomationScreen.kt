package com.sortify.aurora.ui.screens

import com.sortify.aurora.ui.components.glassDialogColor
import com.sortify.aurora.ui.components.DialogBlurBehind
import com.sortify.aurora.ui.components.GlassButton
import com.sortify.aurora.ui.components.GradientButton
import com.sortify.aurora.ui.components.PillChip
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import com.sortify.aurora.ui.icons.SortifyIcons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sortify.aurora.automation.Rule
import com.sortify.aurora.automation.RuleConditions
import com.sortify.aurora.domain.Category
import com.sortify.aurora.domain.OrganizeAction
import com.sortify.aurora.ui.label
import com.sortify.aurora.notify.Notifications
import com.sortify.aurora.ui.AppViewModel
import androidx.compose.ui.res.stringResource
import com.sortify.aurora.R
import com.sortify.aurora.util.AppStrings

private const val MB = 1024L * 1024L

@Composable
fun AutomationScreen(vm: AppViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val settings by vm.automation.collectAsStateWithLifecycle()
    val rules by vm.rules.collectAsStateWithLifecycle()
    val locations by vm.locations.collectAsStateWithLifecycle()
    var notifyTick by remember { mutableStateOf(0) }
    var editing by remember { mutableStateOf<Rule?>(null) }
    var adding by remember { mutableStateOf(false) }
    val notifyLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        notifyTick++
    }

    val allIds = locations.map { it.id }.toSet()
    fun toggleWatch(id: Long, checked: Boolean) {
        val current = if (settings.watched.isEmpty()) allIds else settings.watched
        val next = if (checked) current + id else current - id
        val allSelected = next.containsAll(allIds)
        vm.setAutomation(settings.copy(watched = if (allSelected) emptySet() else next))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircleIconButton(SortifyIcons.ArrowBack, label = stringResource(R.string.back), onClick = onBack)
                Heading(stringResource(R.string.automation_row))
            }
        }
        item {
            MutedText(
                stringResource(R.string.automation_intro)
            )
        }

        item { SectionLabel(stringResource(R.string.status)) }
        item {
            AutoGroup {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (settings.enabled) stringResource(R.string.active_plain) else stringResource(R.string.auto_off),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = settings.enabled,
                        onCheckedChange = { on -> vm.setAutomation(settings.copy(enabled = on)) }
                    )
                }
                MutedText(stringResource(R.string.no_realtime))
            }
        }

        item { SectionLabel(stringResource(R.string.mode)) }
        item {
            AutoGroup {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillChip(
                        label = stringResource(R.string.review_first),
                        selected = !settings.autoApply,
                        onClick = { vm.setAutomation(settings.copy(autoApply = false)) }
                    )
                    PillChip(
                        label = stringResource(R.string.automatic),
                        selected = settings.autoApply,
                        onClick = { vm.setAutomation(settings.copy(autoApply = true)) }
                    )
                }
                MutedText(
                    if (settings.autoApply) stringResource(R.string.mode_auto_text)
                    else stringResource(R.string.mode_review_text)
                )
            }
        }

        item { SectionLabel(stringResource(R.string.ops_schedule)) }
        item {
            AutoGroup {
                MutedText(stringResource(R.string.ops_in_auto))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillChip(
                        label = stringResource(R.string.copy_safe),
                        selected = settings.action == OrganizeAction.COPY,
                        onClick = { vm.setAutomation(settings.copy(action = OrganizeAction.COPY)) }
                    )
                    PillChip(
                        label = stringResource(R.string.move_action),
                        selected = settings.action == OrganizeAction.MOVE,
                        onClick = { vm.setAutomation(settings.copy(action = OrganizeAction.MOVE)) }
                    )
                }
                MutedText(stringResource(R.string.check_interval))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(1, 6, 24).forEach { hours ->
                        PillChip(
                            label = stringResource(R.string.hours_label, hours),
                            selected = settings.intervalHours == hours,
                            onClick = { vm.setAutomation(settings.copy(intervalHours = hours)) }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.notifications), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Switch(
                        checked = settings.notify,
                        onCheckedChange = { on -> vm.setAutomation(settings.copy(notify = on)) }
                    )
                }
                val allowed = notifyTick >= 0 && Notifications.canNotify(context)
                if (settings.notify && !allowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    GlassButton(
                        onClick = { notifyLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text(stringResource(R.string.allow_notifications)) }
                }
            }
        }

        item { SectionLabel(stringResource(R.string.watched_folders)) }
        item {
            AutoGroup {
                if (locations.isEmpty()) {
                    MutedText(stringResource(R.string.automation_no_locations))
                } else {
                    MutedText(stringResource(R.string.all_watched))
                    locations.forEach { location ->
                        Row(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = settings.watched.isEmpty() || location.id in settings.watched,
                                onCheckedChange = { checked -> toggleWatch(location.id, checked) }
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                location.displayPath,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        item { SectionLabel(stringResource(R.string.rules_title)) }
        item {
            AutoGroup {
                MutedText(
                    stringResource(R.string.rules_intro)
                )
                rules.sortedBy { it.priority }.forEach { rule ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(rule.name, style = MaterialTheme.typography.bodyMedium)
                            MutedText(
                                summaryOf(rule) + " · " + (
                                    if (rule.locationIds.isEmpty()) AppStrings.get(R.string.rule_scope_all)
                                    else locations.filter { it.id in rule.locationIds }.joinToString(", ") { it.displayPath }
                                )
                            )
                        }
                        Switch(
                            checked = rule.enabled,
                            onCheckedChange = { on ->
                                vm.saveRules(rules.map { old -> if (old.id == rule.id) old.copy(enabled = on) else old })
                            }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { editing = rule }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(stringResource(R.string.edit))
                        }
                        TextButton(
                            onClick = { vm.saveRules(rules.filterNot { it.id == rule.id }) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text(stringResource(R.string.delete)) }
                    }
                }
                GradientButton(
                    text = stringResource(R.string.add_rule),
                    onClick = { adding = true },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    editing?.let { rule ->
        RuleDialog(
            initial = rule,
            locationOptions = locations.map { it.id to it.displayPath },
            onSave = { saved ->
                vm.saveRules(rules.map { old -> if (old.id == saved.id) saved else old })
                editing = null
            },
            onDismiss = { editing = null }
        )
    }
    if (adding) {
        RuleDialog(
            initial = null,
            locationOptions = locations.map { it.id to it.displayPath },
            onSave = { saved ->
                vm.saveRules(rules + saved)
                adding = false
            },
            onDismiss = { adding = false }
        )
    }
}

@Composable
private fun AutoGroup(content: @Composable ColumnScope.() -> Unit) {
    GroupCard {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

@Composable
private fun RuleDialog(
    initial: Rule?,
    locationOptions: List<Pair<Long, String>>,
    onSave: (Rule) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var extensions by remember { mutableStateOf(initial?.conditions?.extensions?.joinToString(", ") ?: "") }
    var contains by remember { mutableStateOf(initial?.conditions?.nameContains ?: "") }
    var minMb by remember { mutableStateOf(((initial?.conditions?.minSizeBytes ?: 0L) / MB).toString()) }
    var destination by remember { mutableStateOf(initial?.destination ?: "") }
    var priority by remember { mutableStateOf((initial?.priority ?: 50).toString()) }
    var mimeText by remember { mutableStateOf(initial?.conditions?.mimePrefixes?.joinToString(", ") ?: "") }
    var categorySet by remember { mutableStateOf(initial?.conditions?.categories ?: emptySet()) }
    var olderText by remember { mutableStateOf((initial?.conditions?.olderThanDays ?: 0).toString()) }
    var newerText by remember { mutableStateOf((initial?.conditions?.newerThanDays ?: 0).toString()) }
    var appliesTo by remember { mutableStateOf(initial?.locationIds ?: emptySet<Long>()) }

    val priorityValue = priority.toIntOrNull()
    val minValue = minMb.toLongOrNull()
    val hasCondition = extensions.isNotBlank() || contains.isNotBlank() || (minValue ?: 0L) > 0L ||
        mimeText.isNotBlank() || categorySet.isNotEmpty() ||
        (olderText.toIntOrNull() ?: 0) > 0 || (newerText.toIntOrNull() ?: 0) > 0
    val valid = name.isNotBlank() && destination.isNotBlank() && priorityValue != null &&
        minValue != null && hasCondition

    AlertDialog(
        containerColor = glassDialogColor(),
        onDismissRequest = onDismiss,
        title = { DialogBlurBehind(); Text(if (initial == null) stringResource(R.string.rule_new) else stringResource(R.string.rule_edit)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.rule_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = extensions,
                    onValueChange = { extensions = it },
                    label = { Text(stringResource(R.string.rule_extensions)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = contains,
                    onValueChange = { contains = it },
                    label = { Text(stringResource(R.string.rule_name_contains)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = minMb,
                    onValueChange = { minMb = it },
                    label = { Text(stringResource(R.string.rule_min_mb)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = mimeText,
                    onValueChange = { mimeText = it },
                    label = { Text(stringResource(R.string.rule_mime)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                MutedText(stringResource(R.string.rule_category))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Category.entries.forEach { category ->
                        PillChip(
                            label = category.label(),
                            selected = category in categorySet,
                            onClick = {
                                categorySet = if (category in categorySet) categorySet - category else categorySet + category
                            }
                        )
                    }
                }
                MutedText(stringResource(R.string.rule_applies_to))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PillChip(
                        label = stringResource(R.string.rule_scope_all),
                        selected = appliesTo.isEmpty(),
                        onClick = { appliesTo = emptySet() }
                    )
                    locationOptions.forEach { (id, path) ->
                        PillChip(
                            label = path,
                            selected = id in appliesTo,
                            onClick = { appliesTo = if (id in appliesTo) appliesTo - id else appliesTo + id }
                        )
                    }
                }
                OutlinedTextField(
                    value = olderText,
                    onValueChange = { olderText = it },
                    label = { Text(stringResource(R.string.rule_older)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newerText,
                    onValueChange = { newerText = it },
                    label = { Text(stringResource(R.string.rule_newer)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = destination,
                    onValueChange = { destination = it },
                    label = { Text(stringResource(R.string.rule_destination)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = priority,
                    onValueChange = { priority = it },
                    label = { Text(stringResource(R.string.rule_priority)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (!valid) {
                    MutedText(stringResource(R.string.rule_validation))
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = valid,
                onClick = {
                    val prio = priorityValue ?: return@TextButton
                    val min = minValue ?: return@TextButton
                    val exts = extensions.split(',')
                        .map { it.trim().trimStart('.').lowercase() }
                        .filter { it.isNotEmpty() }
                        .toSet()
                    onSave(
                        Rule(
                            id = initial?.id ?: "r-${System.currentTimeMillis()}",
                            name = name.trim(),
                            enabled = initial?.enabled ?: true,
                            priority = prio,
                            conditions = RuleConditions(
                                extensions = exts,
                                nameContains = contains.trim(),
                                minSizeBytes = min * MB,
                                maxSizeBytes = Long.MAX_VALUE,
                                mimePrefixes = mimeText.split(',').map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet(),
                                categories = categorySet,
                                olderThanDays = olderText.toIntOrNull()?.coerceAtLeast(0) ?: 0,
                                newerThanDays = newerText.toIntOrNull()?.coerceAtLeast(0) ?: 0
                            ),
                            destination = destination.trim(),
                            locationIds = appliesTo
                        )
                    )
                }
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

private fun summaryOf(rule: Rule): String {
    val parts = mutableListOf<String>()
    if (rule.conditions.extensions.isNotEmpty()) {
        parts += rule.conditions.extensions.sorted().joinToString(" / ") { it.uppercase() }
    }
    if (rule.conditions.nameContains.isNotBlank()) {
        parts += AppStrings.get(R.string.summary_name_contains, rule.conditions.nameContains)
    }
    if (rule.conditions.minSizeBytes > 0L) {
        parts += AppStrings.get(R.string.summary_min_size, rule.conditions.minSizeBytes / MB)
    }
    if (rule.conditions.mimePrefixes.isNotEmpty()) {
        parts += AppStrings.get(R.string.summary_type, rule.conditions.mimePrefixes.sorted().joinToString(" / "))
    }
    if (rule.conditions.categories.isNotEmpty()) {
        parts += AppStrings.get(R.string.summary_category, rule.conditions.categories.joinToString(" / ") { it.label() })
    }
    if (rule.conditions.olderThanDays > 0) parts += AppStrings.get(R.string.summary_older, rule.conditions.olderThanDays)
    if (rule.conditions.newerThanDays > 0) parts += AppStrings.get(R.string.summary_newer, rule.conditions.newerThanDays)
    val conditions = parts.joinToString(" ${AppStrings.get(R.string.summary_and)} ")
    return "$conditions → ${rule.destination} · ${AppStrings.get(R.string.summary_priority, rule.priority)}"
}

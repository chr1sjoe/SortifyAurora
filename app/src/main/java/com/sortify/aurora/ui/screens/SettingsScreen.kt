package com.sortify.aurora.ui.screens

import com.sortify.aurora.ui.components.LocalDockPadding
import com.sortify.aurora.ui.components.GlassButton
import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sortify.aurora.BuildConfig
import com.sortify.aurora.R
import com.sortify.aurora.domain.OrganizeAction
import com.sortify.aurora.notify.Notifications
import com.sortify.aurora.permission.AllFilesAccess
import com.sortify.aurora.permission.AllFilesStatus
import com.sortify.aurora.ui.AppViewModel
import com.sortify.aurora.ui.components.PillChip
import com.sortify.aurora.ui.icons.SortifyIcons
import com.sortify.aurora.ui.theme.ThemeMode
import com.sortify.aurora.util.AppLanguage
import com.sortify.aurora.util.AppLocale

@Composable
fun SettingsScreen(
    vm: AppViewModel,
    onBack: (() -> Unit)? = null,
    onOpenAbout: () -> Unit,
    onOpenOnboarding: () -> Unit
) {
    val context = LocalContext.current
    val themeMode by vm.themeMode.collectAsStateWithLifecycle()
    val defaultAction by vm.defaultAction.collectAsStateWithLifecycle()
    val allFiles by vm.allFiles.collectAsStateWithLifecycle()
    val lowResource by vm.lowResource.collectAsStateWithLifecycle()
    var notifyTick by remember { mutableStateOf(0) }
    val notifyLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        notifyTick++
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 16.dp + LocalDockPadding.current),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null) {
                    CircleIconButton(SortifyIcons.ArrowBack, label = stringResource(R.string.back), onClick = onBack)
                }
                Heading(stringResource(R.string.nav_settings))
            }
        }

        item { SectionLabel(stringResource(R.string.language_title)) }
        item {
            var currentLanguage by remember { mutableStateOf(AppLocale.saved(context)) }
            SettingsGroup {
                MutedText(stringResource(R.string.language_hint))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        AppLanguage.SYSTEM to R.string.language_system,
                        AppLanguage.ENGLISH to R.string.language_english,
                        AppLanguage.INDONESIAN to R.string.language_indonesian
                    ).forEach { (language, labelRes) ->
                        PillChip(
                            label = stringResource(labelRes),
                            selected = currentLanguage == language,
                            onClick = {
                                if (currentLanguage != language) {
                                    AppLocale.save(context, language)
                                    currentLanguage = language
                                    findActivity(context)?.recreate()
                                }
                            }
                        )
                    }
                }
            }
        }

        item { SectionLabel(stringResource(R.string.appearance)) }
        item {
            SettingsGroup {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PillChip(
                        label = stringResource(R.string.theme_dark),
                        selected = themeMode == ThemeMode.DARK,
                        onClick = { vm.setThemeMode(ThemeMode.DARK) }
                    )
                    PillChip(
                        label = stringResource(R.string.theme_light),
                        selected = themeMode == ThemeMode.LIGHT,
                        onClick = { vm.setThemeMode(ThemeMode.LIGHT) }
                    )
                    PillChip(
                        label = stringResource(R.string.theme_system),
                        selected = themeMode == ThemeMode.SYSTEM,
                        onClick = { vm.setThemeMode(ThemeMode.SYSTEM) }
                    )
                }
                MutedText(stringResource(R.string.theme_hint))
            }
        }

        item { SectionLabel(stringResource(R.string.default_operation)) }
        item {
            SettingsGroup {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PillChip(
                        label = stringResource(R.string.copy_safe),
                        selected = defaultAction == OrganizeAction.COPY,
                        onClick = { vm.setDefaultAction(OrganizeAction.COPY) }
                    )
                    PillChip(
                        label = stringResource(R.string.move_action),
                        selected = defaultAction == OrganizeAction.MOVE,
                        onClick = { vm.setDefaultAction(OrganizeAction.MOVE) }
                    )
                }
                MutedText(stringResource(R.string.default_op_hint))
            }
        }

        item { SectionLabel(stringResource(R.string.storage_permission)) }
        item {
            SettingsGroup {
                when (allFiles.status) {
                    AllFilesStatus.NOT_APPLICABLE -> MutedText(stringResource(R.string.all_files_unavailable))
                    AllFilesStatus.GRANTED -> MutedText(stringResource(R.string.all_files_granted))
                    AllFilesStatus.NOT_GRANTED -> MutedText(stringResource(R.string.all_files_not_granted))
                }
                if (AllFilesAccess.isSupported() && allFiles.status != AllFilesStatus.GRANTED) {
                    GlassButton(
                        onClick = {
                            try {
                                context.startActivity(AllFilesAccess.settingsIntent(context))
                            } catch (e: ActivityNotFoundException) {
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text(stringResource(R.string.open_all_files_settings)) }
                }
                GlassButton(primary = true, 
                    onClick = onOpenOnboarding,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text(stringResource(R.string.see_permission_help)) }
            }
        }

        item { SectionLabel(stringResource(R.string.performance)) }
        item {
            SettingsGroup {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.low_resource_mode),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = lowResource, onCheckedChange = { vm.setLowResource(it) })
                }
                MutedText(stringResource(R.string.low_resource_hint))
            }
        }

        item { SectionLabel(stringResource(R.string.notifications)) }
        item {
            SettingsGroup {
                val allowed = notifyTick >= 0 && Notifications.canNotify(context)
                MutedText(
                    if (allowed) stringResource(R.string.notif_allowed)
                    else stringResource(R.string.notif_not_allowed)
                )
                if (!allowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    GlassButton(
                        onClick = { notifyLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text(stringResource(R.string.allow_notifications)) }
                }
            }
        }

        item { SectionLabel(stringResource(R.string.priv_title)) }
        item { PrivilegedSection() }

        item { SectionLabel(stringResource(R.string.about_title)) }
        item {
            GroupCard {
                InfoRow(stringResource(R.string.version_plain), BuildConfig.VERSION_NAME)
                InfoRow(stringResource(R.string.source_license), "Apache License 2.0")
                InfoRow(stringResource(R.string.deletion), stringResource(R.string.no_auto_delete))
                InfoRow(stringResource(R.string.history_title), stringResource(R.string.stored_on_device))
                NavRow(
                    title = stringResource(R.string.about_sortify),
                    subtitle = stringResource(R.string.third_party_and_assets),
                    onClick = onOpenAbout
                )
            }
        }
    }
}

@Composable
private fun SettingsGroup(content: @Composable ColumnScope.() -> Unit) {
    GroupCard {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        MutedText(label)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun findActivity(context: Context): Activity? {
    var current: Context? = context
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return current as? Activity
}

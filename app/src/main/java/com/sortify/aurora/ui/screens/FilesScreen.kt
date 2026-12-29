package com.sortify.aurora.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sortify.aurora.ui.AppViewModel
import com.sortify.aurora.R
import com.sortify.aurora.util.AppStrings
import com.sortify.aurora.fs.StorageRef
import com.sortify.aurora.ui.icons.SortifyIcons
import androidx.compose.runtime.getValue
import com.sortify.aurora.ui.components.SortifySharedTransitionHost

@Composable
fun FilesScreen(vm: AppViewModel, onOpenLocations: () -> Unit, onBack: () -> Unit, onOpenOrganize: () -> Unit, onOpenSearch: () -> Unit) {
    val locations by vm.locations.collectAsStateWithLifecycle()
    SortifySharedTransitionHost {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircleIconButton(SortifyIcons.ArrowBack, label = AppStrings.get(R.string.back), onClick = onBack)
        }
        PathBrowser(
            rootPath = "/",
            startPath = "/storage/emulated/0",
            jumpTargets = listOf(
                AppStrings.get(R.string.files_device_storage) to "/storage/emulated/0",
                AppStrings.get(R.string.files_root_label) to "/"
            ) + locations
                .filter { StorageRef.isPath(it.treeUri) }
                .mapNotNull { loc -> StorageRef.pathOf(loc.treeUri)?.let { path -> loc.displayPath to path } },
            onManageLocations = onOpenLocations,
            onSearch = onOpenSearch,
            onOrganize = { items ->
                vm.prepareOrganize(items)
                onOpenOrganize()
            }
        )
    }
    }
}

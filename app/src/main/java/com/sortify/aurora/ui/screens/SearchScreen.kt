package com.sortify.aurora.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sortify.aurora.R
import com.sortify.aurora.domain.Category
import com.sortify.aurora.engine.IndexedFile
import com.sortify.aurora.engine.MediaSearch
import com.sortify.aurora.fs.StorageRef
import com.sortify.aurora.ui.AppViewModel
import com.sortify.aurora.ui.components.PillChip
import com.sortify.aurora.ui.icons.SortifyIcons
import com.sortify.aurora.ui.label
import com.sortify.aurora.util.FileOpener
import com.sortify.aurora.util.toReadableSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

private const val MB = 1024L * 1024L
private const val SHOW_LIMIT = 200

private val SIZE_OPTIONS = listOf(0 to R.string.size_all, 1 to R.string.size_over_1mb, 100 to R.string.size_over_100mb)

@Composable
fun SearchScreen(vm: AppViewModel, onBack: () -> Unit) {
    val indexed by vm.globalIndex.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf<Category?>(null) }
    var minMb by rememberSaveable { mutableStateOf(0) }
    var mediaHits by remember { mutableStateOf<List<IndexedFile>>(emptyList()) }
    val context = LocalContext.current
    val needle = query.trim().removePrefix(".")

    LaunchedEffect(Unit) { vm.loadGlobalIndex() }
    LaunchedEffect(needle) {
        if (needle.isBlank()) {
            mediaHits = emptyList()
        } else {
            delay(250)
            mediaHits = withContext(Dispatchers.IO) { MediaSearch.query(context, needle) }
        }
    }

    fun openResult(file: IndexedFile) {
        val path = if (file.uri.startsWith("file:")) Uri.parse(file.uri).path else StorageRef.pathOf(file.uri)
        if (path == null) {
            Toast.makeText(context, context.getString(R.string.open_unsupported), Toast.LENGTH_SHORT).show()
        } else {
            FileOpener.open(context, File(path))
        }
    }

    fun passesFilters(file: IndexedFile): Boolean =
        (category == null || file.category == category) && file.size >= minMb * MB

    val indexMatches = indexed.orEmpty().filter { file ->
        val textMatch = needle.isEmpty() ||
            file.name.contains(needle, ignoreCase = true) ||
            file.name.substringAfterLast('.', "").equals(needle, ignoreCase = true)
        textMatch && passesFilters(file)
    }
    val matches = (indexMatches + mediaHits.filter { passesFilters(it) }).distinctBy { it.uri }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircleIconButton(SortifyIcons.ArrowBack, label = stringResource(R.string.back), onClick = onBack)
                Spacer(Modifier.width(8.dp))
                Heading(stringResource(R.string.search_title))
            }
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text(stringResource(R.string.search_placeholder)) },
                leadingIcon = {
                    Icon(
                        SortifyIcons.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                },
                singleLine = true,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PillChip(
                    selected = category == null,
                    onClick = { category = null },
                    label = stringResource(R.string.all_categories)
                )
                Category.entries.forEach { option ->
                    PillChip(
                        selected = category == option,
                        onClick = { category = option },
                        label = option.label()
                    )
                }
            }
        }
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SIZE_OPTIONS.forEach { (mb, textRes) ->
                    PillChip(
                        selected = minMb == mb,
                        onClick = { minMb = mb },
                        label = stringResource(textRes)
                    )
                }
            }
        }
        item {
            MutedText(
                when {
                    needle.isEmpty() && matches.isEmpty() -> stringResource(R.string.search_desc)
                    matches.size > SHOW_LIMIT -> stringResource(R.string.matches_showing, matches.size, SHOW_LIMIT)
                    else -> stringResource(R.string.matches_count, matches.size)
                }
            )
        }
        items(matches.take(SHOW_LIMIT), key = { "${it.locationId}|${it.uri}" }) { file ->
            SearchResultRow(file = file, onClick = { openResult(file) })
        }
    }
}

@Composable
private fun SearchResultRow(file: IndexedFile, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CategoryIconBox(file.category, 18.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                file.name,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            MutedText("${file.locationLabel} · ${file.size.toReadableSize()}")
        }
    }
}

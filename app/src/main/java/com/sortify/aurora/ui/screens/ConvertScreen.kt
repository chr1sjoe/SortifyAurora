package com.sortify.aurora.ui.screens

import com.sortify.aurora.ui.components.glassDialogColor
import com.sortify.aurora.ui.components.DialogBlurBehind
import com.sortify.aurora.ui.components.LocalDockPadding
import com.sortify.aurora.ui.components.GlassButton
import com.sortify.aurora.ui.components.PillChip
import android.net.Uri
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import com.sortify.aurora.ui.icons.SortifyIcons
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sortify.aurora.convert.ConversionCatalog
import com.sortify.aurora.convert.ConvertOptions
import com.sortify.aurora.convert.PdfMerger
import com.sortify.aurora.convert.SourceKind
import com.sortify.aurora.convert.TargetFormat
import com.sortify.aurora.ui.AppViewModel
import com.sortify.aurora.ui.components.GradientButton
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import com.sortify.aurora.util.toReadableSize
import androidx.compose.ui.res.stringResource
import com.sortify.aurora.R
import com.sortify.aurora.data.ConvertPresetStore
import com.sortify.aurora.data.UserPreset
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import com.sortify.aurora.data.WatchFolder
import com.sortify.aurora.data.WatchFolderStore
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Alignment
import com.sortify.aurora.convert.ConvertOutput
import java.io.File

private data class PickedFile(val uri: Uri, val name: String)

@Composable
fun ConvertScreen(vm: AppViewModel) {
    val context = LocalContext.current
    val convert by vm.convert.collectAsStateWithLifecycle()
    var source by remember { mutableStateOf<PickedFile?>(null) }
    var target by remember { mutableStateOf<TargetFormat?>(null) }
    var quality by remember { mutableStateOf(90) }
    var maxSide by remember { mutableStateOf<Int?>(null) }
    var squareCrop by remember { mutableStateOf(false) }
    var mergeSources by remember { mutableStateOf<List<PickedFile>>(emptyList()) }
    var batchItems by remember { mutableStateOf<List<PickedFile>>(emptyList()) }
    var batchTarget by remember { mutableStateOf<TargetFormat?>(null) }
    var batchQuality by remember { mutableStateOf(90) }
    var batchMaxSide by remember { mutableStateOf<Int?>(null) }
    var batchSquare by remember { mutableStateOf(false) }
    var userPresets by remember { mutableStateOf(ConvertPresetStore.load(context)) }
    var savingPreset by remember { mutableStateOf(false) }
    var presetName by remember { mutableStateOf("") }
    var watches by remember { mutableStateOf(WatchFolderStore.load(context)) }
    var watchMessage by remember { mutableStateOf<String?>(null) }
    var outputDir by remember { mutableStateOf(ConvertOutput.load(context)) }
    var pickingOutput by remember { mutableStateOf(false) }

    var pickMode by remember { mutableStateOf<PickMode?>(null) }

    var selectedMode by remember { mutableStateOf(PickMode.SINGLE) }
    var pickingWatch by remember { mutableStateOf(false) }
    if (pickingWatch) {
        PathPickerDialog(
            onPick = { path ->
                pickingWatch = false
                val target = batchTarget
                if (target == null) {
                    watchMessage = context.getString(R.string.watch_need_settings)
                } else {
                    WatchFolderStore.add(
                        context,
                        WatchFolder(
                            id = "w-${System.currentTimeMillis()}",
                            inputUri = path,
                            outputUri = outputDir.path,
                            label = path + " → " + outputDir.path,
                            target = target,
                            quality = batchQuality,
                            maxSide = batchMaxSide,
                            square = batchSquare
                        )
                    )
                    watches = WatchFolderStore.load(context)
                    watchMessage = context.getString(R.string.watch_added)
                }
            },
            onDismiss = { pickingWatch = false }
        )
    }

    if (pickingOutput) {
        PathPickerDialog(
            onPick = { path ->
                outputDir = File(path)
                ConvertOutput.save(context, outputDir)
                pickingOutput = false
            },
            onDismiss = { pickingOutput = false }
        )
    }
    val pickNow = pickMode
    if (pickNow != null) {
        PathFilePickerDialog(
            startPath = "/storage/emulated/0",
            multi = pickNow != PickMode.SINGLE,
            accept = { name -> pickNow != PickMode.MERGE || name.endsWith(".pdf", ignoreCase = true) },
            onPick = { files ->
                val mode = pickNow
                pickMode = null
                if (mode == PickMode.SINGLE) {
                    val file = files.firstOrNull()
                    if (file != null) {
                        source = PickedFile(Uri.fromFile(file), file.name)
                        target = ConversionCatalog.targetsFor(file.name).firstOrNull()
                        vm.clearConvert()
                    }
                } else if (mode == PickMode.MERGE) {
                    if (files.isNotEmpty()) {
                        mergeSources = files.map { PickedFile(Uri.fromFile(it), it.name) }
                        vm.clearConvert()
                    }
                } else if (mode == PickMode.BATCH) {
                    if (files.isNotEmpty()) {
                        batchItems = files.map { PickedFile(Uri.fromFile(it), it.name) }
                        batchTarget = null
                        vm.clearConvert()
                    }
                }
            },
            onDismiss = { pickMode = null }
        )
    }
    val picked = source
    val kind = picked?.let { ConversionCatalog.sourceKind(it.name) }
    val targets = picked?.let { ConversionCatalog.targetsFor(it.name) }.orEmpty()
    val lossy = target == TargetFormat.JPG || target == TargetFormat.WEBP || target == TargetFormat.PDF_IMAGES
    val imageOptions = kind == SourceKind.IMAGE && (
        target == TargetFormat.JPG || target == TargetFormat.PNG ||
            target == TargetFormat.WEBP || target == TargetFormat.PDF
    )
    val canStart = picked != null && target != null && !convert.running

    Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp + LocalDockPadding.current),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Heading(stringResource(R.string.nav_convert)) }
        item {
            MutedText(
                stringResource(R.string.convert_intro)
            )
        }

        item {
            StepHeader(1, stringResource(R.string.step_pick_file))
        }
        item {
            Panel {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PillChip(
                        label = stringResource(R.string.pick_file),
                        selected = selectedMode == PickMode.SINGLE,
                        onClick = { selectedMode = PickMode.SINGLE }
                    )
                    PillChip(
                        label = stringResource(R.string.merge_title),
                        selected = selectedMode == PickMode.MERGE,
                        onClick = { selectedMode = PickMode.MERGE }
                    )
                    PillChip(
                        label = stringResource(R.string.batch_title),
                        selected = selectedMode == PickMode.BATCH,
                        onClick = { selectedMode = PickMode.BATCH }
                    )
                }
                when (selectedMode) {
                    PickMode.SINGLE -> {
                GlassButton(primary = true, 
                    onClick = { pickMode = PickMode.SINGLE },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text(stringResource(R.string.pick_file)) }
                if (picked != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            SortifyIcons.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            picked.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    MutedText(
                        when (kind) {
                            SourceKind.IMAGE -> stringResource(R.string.kind_image)
                            SourceKind.TEXT -> stringResource(R.string.kind_text)
                            SourceKind.AUDIO -> stringResource(R.string.kind_audio)
                            SourceKind.VIDEO -> stringResource(R.string.kind_video)
                            SourceKind.ARCHIVE -> stringResource(R.string.kind_archive)
                            SourceKind.PDF -> stringResource(R.string.kind_pdf)
                            else -> stringResource(R.string.kind_unsupported)
                        }
                    )
                }
                                }
                    PickMode.MERGE -> {
                MutedText(stringResource(R.string.merge_hint))
                GlassButton(
                    onClick = { pickMode = PickMode.MERGE },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text(stringResource(R.string.merge_pick)) }
                mergeSources.forEach { MutedText(it.name) }
                GlassButton(primary = true, 
                    onClick = {
                        val folder = outputDir
                        vm.mergePdfs(mergeSources.map { it.uri }, folder)
                    },
                    enabled = mergeSources.size in 2..PdfMerger.MAX_FILES && !convert.running,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text(stringResource(R.string.merge_start)) }
                                }
                    PickMode.BATCH -> {
            val commonTargets = batchItems
                .map { ConversionCatalog.targetsFor(it.name).toSet() }
                .reduceOrNull { a, b -> a intersect b }
                .orEmpty()
                .toList()

                MutedText(stringResource(R.string.batch_hint))
                GlassButton(
                    onClick = { pickMode = PickMode.BATCH },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text(stringResource(R.string.batch_pick)) }
                if (batchItems.isNotEmpty()) {
                    MutedText(stringResource(R.string.files_selected_count, batchItems.size))
                    if (commonTargets.isEmpty()) {
                        MutedText(stringResource(R.string.batch_no_common))
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BATCH_PRESETS.filter { it.target in commonTargets }.forEach { preset ->
                                PillChip(
                                    label = stringResource(preset.labelRes),
                                    selected = false,
                                    onClick = {
                                        batchTarget = preset.target
                                        batchQuality = preset.quality
                                        batchMaxSide = preset.maxSide
                                        batchSquare = preset.square
                                    }
                                )
                            }
                        }
                        val usable = userPresets.filter { it.target in commonTargets }
                        if (usable.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                usable.forEach { preset ->
                                    PillChip(
                                        label = preset.name,
                                        selected = false,
                                        onClick = {
                                            batchTarget = preset.target
                                            batchQuality = preset.quality
                                            batchMaxSide = preset.maxSide
                                            batchSquare = preset.square
                                        }
                                    )
                                }
                            }
                        }
                        userPresets.forEach { preset ->
                            TextButton(
                                onClick = {
                                    userPresets = userPresets.filter { it.name != preset.name }
                                    ConvertPresetStore.save(context, userPresets)
                                }
                            ) { Text(stringResource(R.string.preset_delete, preset.name)) }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            commonTargets.forEach { target ->
                                PillChip(
                                    label = target.label,
                                    selected = batchTarget == target,
                                    onClick = { batchTarget = target }
                                )
                            }
                        }
                        MutedText(stringResource(R.string.batch_combine_hint))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(TargetFormat.ZIP, TargetFormat.SEVEN_Z).forEach { archive ->
                                GlassButton(
                                    onClick = {
                                        val folder = outputDir
                                        vm.convertBatchCombined(batchItems.map { it.uri to it.name }, archive, folder)
                                    },
                                    enabled = batchItems.size > 1,
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) { Text(stringResource(R.string.batch_combine, archive.label)) }
                            }
                        }
                        GlassButton(primary = true, 
                            onClick = {
                                val folder = outputDir
                                val target = batchTarget ?: return@GlassButton
                                vm.convertBatch(
                                    batchItems.map { it.uri to it.name },
                                    target,
                                    batchQuality,
                                    ConvertOptions(batchMaxSide, batchSquare),
                                    folder
                                )
                            },
                            enabled = batchTarget != null && !convert.running,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) { Text(stringResource(R.string.batch_start)) }
                        GlassButton(
                            onClick = {
                                presetName = ""
                                savingPreset = true
                            },
                            enabled = batchTarget != null,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) { Text(stringResource(R.string.preset_save)) }
                        if (savingPreset) {
                            AlertDialog(
                                containerColor = glassDialogColor(),
                                onDismissRequest = { savingPreset = false },
                                title = { DialogBlurBehind(); Text(stringResource(R.string.preset_save)) },
                                text = {
                                    OutlinedTextField(
                                        value = presetName,
                                        onValueChange = { presetName = it },
                                        singleLine = true,
                                        label = { Text(stringResource(R.string.preset_name)) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                },
                                confirmButton = {
                                    TextButton(
                                        onClick = {
                                            val target = batchTarget ?: return@TextButton
                                            val name = presetName.trim()
                                            val updated = userPresets.filter { it.name != name } +
                                                UserPreset(name, target, batchQuality, batchMaxSide, batchSquare)
                                            userPresets = updated
                                            ConvertPresetStore.save(context, updated)
                                            savingPreset = false
                                        },
                                        enabled = presetName.isNotBlank() && batchTarget != null
                                    ) { Text(stringResource(R.string.save)) }
                                },
                                dismissButton = {
                                    TextButton(onClick = { savingPreset = false }) { Text(stringResource(R.string.cancel)) }
                                }
                            )
                        }
                    }
                }
                                }
                    else -> {}
                }
            }
        }

        if (selectedMode == PickMode.SINGLE && picked != null && targets.isNotEmpty()) {
            item {
                StepHeader(2, stringResource(R.string.step_target))
            }
            item {
                Panel {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        targets.forEach { option ->
                            PillChip(
                                label = option.label,
                                selected = target == option,
                                onClick = { target = option }
                            )
                        }
                    }
                }
            }
            item {
                StepHeader(3, stringResource(R.string.step_settings))
            }
            item {
                Panel {
                    if (imageOptions) {
                        MutedText(stringResource(R.string.convert_image_hint))
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                null to R.string.convert_size_original,
                                1280 to R.string.convert_size_1280,
                                720 to R.string.convert_size_720
                            ).forEach { (side, labelRes) ->
                                PillChip(
                                    label = stringResource(labelRes),
                                    selected = maxSide == side,
                                    onClick = { maxSide = side }
                                )
                            }
                        }
                        PillChip(
                            label = stringResource(R.string.convert_square_crop),
                            selected = squareCrop,
                            onClick = { squareCrop = !squareCrop }
                        )
                    }
                    when {
                        lossy -> {
                            MutedText(stringResource(R.string.quality_hint))
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(60, 80, 90, 100).forEach { level ->
                                    PillChip(
                                        label = "$level",
                                        selected = quality == level,
                                        onClick = { quality = level }
                                    )
                                }
                            }
                        }
                        target == TargetFormat.PDF_SPLIT ->
                            MutedText(stringResource(R.string.convert_split_note))
                        target == TargetFormat.EXTRACT ->
                            Column {
                                MutedText(stringResource(R.string.extract_note))
                                MutedText(stringResource(R.string.archive_engine_warning))
                            }
                        target == TargetFormat.ZIP ->
                            MutedText(stringResource(R.string.zip_note))
                        else -> MutedText(stringResource(R.string.no_extra_settings))
                    }
                }
            }
        }

        item {
            StepHeader(4, stringResource(R.string.step_folder))
        }
        item {
            Panel {
                GlassButton(
                    onClick = { pickingOutput = true },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text(stringResource(R.string.pick_target_folder)) }
                MutedText(outputDir.path)
            }
        }

        item { SectionLabel(stringResource(R.string.watch_title)) }
        item {
            Panel {
                MutedText(stringResource(R.string.watch_hint))
                GlassButton(
                    onClick = { pickingWatch = true },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text(stringResource(R.string.watch_pick)) }
                watchMessage?.let { MutedText(it) }
                watches.forEach { watch ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            MutedText(watch.label)
                            if (!watch.inputUri.startsWith("/")) MutedText(stringResource(R.string.watch_legacy_inactive))
                        }
                        TextButton(
                            onClick = {
                                WatchFolderStore.remove(context, watch.id)
                                watches = WatchFolderStore.load(context)
                            }
                        ) { Text(stringResource(R.string.watch_stop)) }
                    }
                }
            }
        }

        if (convert.running) {
            item {
                Panel {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    MutedText(stringResource(R.string.converting_note))
                    TextButton(onClick = { vm.cancelConvert() }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.cancel_action))
                    }
                }
            }
        }
        convert.result?.let { result ->
            item {
                Panel {
                    Title(stringResource(R.string.success_title))
                    Text(
                        "${result.savedName} · ${result.bytes.toReadableSize()}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    MutedText(stringResource(R.string.saved_note))
                }
            }
        }
        convert.message?.let { message ->
            item { MutedText(message) }
        }

        item { SectionLabel(stringResource(R.string.limits)) }
        item {
            Panel {
                ConversionCatalog.unsupportedNotes().forEach { note -> MutedText(note) }
            }
        }
    }
    if (canStart && selectedMode == PickMode.SINGLE) {
    Box(
        Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = LocalDockPadding.current)
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        GradientButton(
            text = stringResource(R.string.start_convert),
            onClick = {
                val file = picked ?: return@GradientButton
                val format = target ?: return@GradientButton
                val folder = outputDir
                val options = if (imageOptions) ConvertOptions(maxSide, squareCrop) else ConvertOptions()
                vm.convertFile(file.uri, file.name, format, quality, folder, options)
            },
            enabled = canStart,
            modifier = Modifier.fillMaxWidth()
        )
    }
    }
    }
}

private data class BatchPreset(val labelRes: Int, val target: TargetFormat, val quality: Int, val maxSide: Int?, val square: Boolean)

private val BATCH_PRESETS = listOf(
    BatchPreset(R.string.preset_web, TargetFormat.JPG, 70, 1280, false),
    BatchPreset(R.string.preset_gallery, TargetFormat.JPG, 90, null, false),
    BatchPreset(R.string.preset_small, TargetFormat.WEBP, 75, 720, false),
)

private enum class PickMode { SINGLE, MERGE, BATCH }

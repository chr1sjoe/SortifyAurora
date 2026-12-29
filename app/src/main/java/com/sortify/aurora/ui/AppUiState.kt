package com.sortify.aurora.ui

import com.sortify.aurora.convert.ConversionResult
import com.sortify.aurora.engine.BatchResult
import com.sortify.aurora.engine.BrokenFile
import com.sortify.aurora.engine.DuplicateGroup
import com.sortify.aurora.engine.MoveProgress
import com.sortify.aurora.engine.ScanProgress
import com.sortify.aurora.permission.AllFilesStatus

data class ScanUi(
    val scanning: Boolean = false,
    val progress: ScanProgress? = null,
    val message: String? = null
)

data class RunUi(
    val running: Boolean = false,
    val progress: MoveProgress? = null,
    val result: BatchResult? = null,
    val error: String? = null
)

data class ConvertUi(
    val running: Boolean = false,
    val message: String? = null,
    val result: ConversionResult? = null
)

data class AllFilesUi(val status: AllFilesStatus, val revokedNotice: Boolean)

data class AnalysisUi(
    val running: Boolean = false,
    val done: Int = 0,
    val total: Int = 0,
    val duplicates: List<DuplicateGroup>? = null,
    val broken: List<BrokenFile>? = null,
    val message: String? = null
)

data class SourceFilter(val locationRef: String, val uris: Set<String>)

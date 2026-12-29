package com.sortify.aurora.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

object SortifyIcons {
    val Home: ImageVector by lazy {
        line("Home", "M4 10.5V19a1 1 0 0 0 1 1h4v-5h6v5h4a1 1 0 0 0 1-1v-8.5L12 4z")
    }
    val Folder: ImageVector by lazy {
        line("Folder", "M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z")
    }
    val Layers: ImageVector by lazy {
        line("Layers", "M12 3l9 5-9 5-9-5z", "M3 13l9 5 9-5", "M3 17.5l9 4.5 9-4.5")
    }
    val Convert: ImageVector by lazy {
        line("Convert", "M4 12a8 8 0 0 1 13.7-5.6L20 9", "M20 4v5h-5", "M20 12a8 8 0 0 1-13.7 5.6L4 15", "M4 20v-5h5")
    }
    val Refresh: ImageVector by lazy {
        line("Refresh", "M20 11a8 8 0 1 0-2.3 5.7", "M20 4v7h-7")
    }
    val Settings: ImageVector by lazy {
        line("Settings", "M4 7h6", "M14 7h6", "M10 7a2 2 0 1 0 4 0a2 2 0 1 0-4 0",
            "M4 17h10", "M18 17h2", "M14 17a2 2 0 1 0 4 0a2 2 0 1 0-4 0")
    }
    val ArrowBack: ImageVector by lazy {
        line("ArrowBack", "M19 12H5", "M11 18l-6-6 6-6")
    }
    val MoreVert: ImageVector by lazy {
        line("MoreVert", "M12 5h.01", "M12 12h.01", "M12 19h.01")
    }
    val Check: ImageVector by lazy {
        line("Check", "M5 12.5l4.5 4.5L19 7.5")
    }
    val Add: ImageVector by lazy {
        line("Add", "M12 5v14", "M5 12h14")
    }
    val Close: ImageVector by lazy {
        line("Close", "M6 6l12 12", "M18 6L6 18")
    }
    val Delete: ImageVector by lazy {
        line("Delete", "M4 7h16", "M9 7V4.5h6V7", "M6.5 7l1 12.5h9l1-12.5")
    }
    val Search: ImageVector by lazy {
        line("Search", "M10.5 4a6.5 6.5 0 1 0 0 13 6.5 6.5 0 1 0 0-13z", "M16 16l4.5 4.5")
    }
    val Star: ImageVector by lazy {
        line("Star", "M12 3.5l2.6 5.3 5.8.8-4.2 4.1 1 5.8L12 16.9l-5.2 2.6 1-5.8-4.2-4.1 5.8-.8z")
    }
    val Clock: ImageVector by lazy {
        line("Clock", "M12 3a9 9 0 1 0 0 18 9 9 0 1 0 0-18z", "M12 7.5V12l3 2")
    }
    val Bell: ImageVector by lazy {
        line("Bell", "M6 10a6 6 0 0 1 12 0v4l1.6 2.6a.6.6 0 0 1-.5.9H4.9a.6.6 0 0 1-.5-.9L6 14z", "M10 19.5a2 2 0 0 0 4 0")
    }
    val Eye: ImageVector by lazy {
        line("Eye", "M2.5 12S5.5 6 12 6s9.5 6 9.5 6-3 6-9.5 6-9.5-6-9.5-6z", "M12 9.5a2.5 2.5 0 1 0 0 5 2.5 2.5 0 1 0 0-5z")
    }
    val Document: ImageVector by lazy {
        line("Document", "M6 3h8l4 4v12a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2z", "M14 3v4h4")
    }
    val Image: ImageVector by lazy {
        line("Image", "M3 6a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z",
            "M3 16l5-5 4 4 3-3 6 6", "M8.5 8.5a1.5 1.5 0 1 0 0 3 1.5 1.5 0 1 0 0-3z")
    }
    val Video: ImageVector by lazy {
        line("Video", "M3 7a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z", "M16 10.5l5-3v9l-5-3")
    }
    val Audio: ImageVector by lazy {
        line("Audio", "M9 18V5.5l10-2V16", "M3 18a3 3 0 1 0 6 0a3 3 0 1 0-6 0", "M13 16a3 3 0 1 0 6 0a3 3 0 1 0-6 0")
    }
    val Archive: ImageVector by lazy {
        line("Archive", "M3 7h18v3H3z", "M5 10v9a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2v-9", "M10 14h4")
    }
    val Package: ImageVector by lazy {
        line("Package", "M12 3l8 4.5v9L12 21l-8-4.5v-9z", "M4 7.5l8 4.5 8-4.5", "M12 12v9")
    }
    val Sort: ImageVector by lazy {
        line("Sort", "M7 4v16", "M4 17l3 3 3-3", "M17 20V4", "M14 7l3-3 3 3")
    }

    val Code: ImageVector by lazy {
        line("Code", "M8 8l-4 4 4 4", "M16 8l4 4-4 4", "M13.5 5l-3 14")
    }

    private fun line(name: String, vararg paths: String): ImageVector {
        val builder = ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        )
        for (data in paths) {
            builder.addPath(
                pathData = addPathNodes(data),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            )
        }
        return builder.build()
    }
}

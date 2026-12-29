package com.sortify.aurora.engine

import com.sortify.aurora.SortifyApp
import com.sortify.aurora.domain.Category
import kotlinx.coroutines.flow.first

data class IndexedFile(
    val locationId: Long,
    val locationLabel: String,
    val uri: String,
    val name: String,
    val size: Long,
    val category: Category
)

object GlobalIndex {
    suspend fun load(app: SortifyApp): List<IndexedFile> {
        val locations = app.database.locationDao().observeAll().first()
        return locations
            .flatMap { location ->
                app.indexStore.load(location.id).map { (uri, entry) ->
                    IndexedFile(
                        locationId = location.id,
                        locationLabel = location.displayPath,
                        uri = uri,
                        name = entry.name,
                        size = entry.size,
                        category = entry.category
                    )
                }
            }
            .sortedBy { it.name.lowercase() }
    }
}

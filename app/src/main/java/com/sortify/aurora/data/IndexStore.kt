package com.sortify.aurora.data

import android.content.Context
import com.sortify.aurora.domain.Category
import com.sortify.aurora.domain.IdMethod
import com.sortify.aurora.domain.ScannedFile
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.File

data class IndexEntry(
    val name: String,
    val size: Long,
    val lastModified: Long,
    val category: Category,
    val subfolder: String?,
    val method: IdMethod
)

class IndexStore(context: Context) {
    private val dir = File(context.filesDir, "index").apply { mkdirs() }

    fun load(locationId: Long): Map<String, IndexEntry> {
        val file = File(dir, fileName(locationId))
        if (!file.exists()) return emptyMap()
        return try {
            val array = JSONArray(file.readText())
            val result = HashMap<String, IndexEntry>(array.length())
            for (i in 0 until array.length()) {
                val o = array.getJSONObject(i)
                val category = Category.valueOf(o.getString("c"))
                val method = IdMethod.valueOf(o.getString("i"))
                val subfolder = o.getString("k").ifEmpty { null }
                result[o.getString("u")] = IndexEntry(
                    name = o.getString("n"),
                    size = o.getLong("s"),
                    lastModified = o.getLong("m"),
                    category = category,
                    subfolder = subfolder,
                    method = method
                )
            }
            result
        } catch (e: JSONException) {
            emptyMap()
        } catch (e: IllegalArgumentException) {
            emptyMap()
        }
    }

    fun save(locationId: Long, files: List<ScannedFile>) {
        val array = JSONArray()
        files.forEach { f ->
            array.put(
                JSONObject()
                    .put("u", f.uri)
                    .put("n", f.name)
                    .put("s", f.size)
                    .put("m", f.lastModified)
                    .put("c", f.category.name)
                    .put("k", f.kind.subfolder ?: "")
                    .put("i", f.method.name)
            )
        }
        val target = File(dir, fileName(locationId))
        val temp = File(dir, "${target.name}.tmp")
        temp.writeText(array.toString())
        if (!temp.renameTo(target)) {
            target.delete()
            temp.renameTo(target)
        }
    }

    fun remove(locationId: Long) {
        File(dir, fileName(locationId)).delete()
    }

    private fun fileName(locationId: Long): String = "loc_$locationId.json"
}

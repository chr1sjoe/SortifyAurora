package com.sortify.aurora.engine

object UniqueName {
    fun of(name: String, isDirectory: Boolean, taken: Set<String>): String {
        if (name !in taken) return name
        val dot = name.lastIndexOf('.')
        val extension = if (!isDirectory && dot > 0) name.substring(dot) else ""
        val stem = name.removeSuffix(extension)
        var index = 1
        while ("$stem ($index)$extension" in taken) index++
        return "$stem ($index)$extension"
    }
}

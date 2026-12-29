package com.sortify.aurora.domain

object FileSignatures {
    private fun ascii(text: String): ByteArray = text.toByteArray(Charsets.US_ASCII)

    private fun bytes(vararg values: Int): ByteArray = ByteArray(values.size) { values[it].toByte() }

    private val zip = listOf(bytes(0x50, 0x4B, 0x03, 0x04))

    private val table: Map<String, List<ByteArray>> = buildMap {
        put("pdf", listOf(ascii("%PDF")))
        put("png", listOf(bytes(0x89, 0x50, 0x4E, 0x47)))
        put("jpg", listOf(bytes(0xFF, 0xD8, 0xFF)))
        put("jpeg", listOf(bytes(0xFF, 0xD8, 0xFF)))
        put("gif", listOf(ascii("GIF8")))
        put("zip", zip)
        put("docx", zip)
        put("xlsx", zip)
        put("pptx", zip)
        put("apk", zip)
        put("xapk", zip)
        put("apks", zip)
        put("7z", listOf(bytes(0x37, 0x7A, 0xBC, 0xAF, 0x27, 0x1C)))
        put("rar", listOf(ascii("Rar!")))
        put("gz", listOf(bytes(0x1F, 0x8B)))
    }

    private fun extensionOf(fileName: String): String = fileName.substringAfterLast('.', "").lowercase()

    fun hasSignature(fileName: String): Boolean = table.containsKey(extensionOf(fileName))

    fun matches(fileName: String, head: ByteArray): Boolean? {
        val signatures = table[extensionOf(fileName)] ?: return null
        return signatures.any { sig ->
            head.size >= sig.size && sig.indices.all { head[it] == sig[it] }
        }
    }
}

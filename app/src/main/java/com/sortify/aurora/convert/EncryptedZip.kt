package com.sortify.aurora.convert

import net.lingala.zip4j.ZipFile
import net.lingala.zip4j.model.ZipParameters
import net.lingala.zip4j.model.enums.AesKeyStrength
import net.lingala.zip4j.model.enums.CompressionLevel
import net.lingala.zip4j.model.enums.EncryptionMethod
import java.io.File

object EncryptedZip {
    fun create(files: List<File>, out: File, level: Int, password: String) {
        require(password.isNotEmpty())
        out.delete()
        val zip = ZipFile(out, password.toCharArray())
        val params = ZipParameters().apply {
            compressionLevel = if (level >= 9) CompressionLevel.MAXIMUM else CompressionLevel.NORMAL
            isEncryptFiles = true
            encryptionMethod = EncryptionMethod.AES
            aesKeyStrength = AesKeyStrength.KEY_STRENGTH_256
        }
        zip.addFiles(files, params)
    }
}

package com.sortify.aurora.engine

import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class AppLogTest {
    @get:Rule
    val temp = TemporaryFolder()

    @Test
    fun writesSingleLineEntriesToSessionFile() {
        AppLog.start(temp.root)
        AppLog.info("buka a\nb")
        AppLog.flush()
        val text = File(AppLog.path).readText()
        assertTrue(text, text.contains(" I buka a b\n"))
    }
}

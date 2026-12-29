package com.sortify.aurora.automation

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutomationStabilityTest {

    private val now = 1_000_000_000L

    @Test
    fun fileModifiedJustNowIsNotStable() {
        assertFalse(isStableForAutomation(now - 10_000L, now))
    }

    @Test
    fun fileQuietLongerThanThresholdIsStable() {
        assertTrue(isStableForAutomation(now - (AUTOMATION_STABLE_MS + 1_000L), now))
    }
}

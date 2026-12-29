package com.sortify.aurora.domain

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReputationTest {

    @Test
    fun disabledProviderNeverReportsAResult() = runBlocking {
        val hash = "a".repeat(64)
        assertEquals(Reputation.Unavailable, DisabledReputationProvider.lookup(hash))
        assertEquals("nonaktif", DisabledReputationProvider.name)
    }

    @Test
    fun validSha256IsSixtyFourHexCharacters() {
        assertTrue(isValidSha256("0123456789abcdefABCDEF0123456789abcdefABCDEF0123456789abcdef0123".take(64)))
        assertFalse(isValidSha256("abc"))
        assertFalse(isValidSha256("g".repeat(64)))
        assertFalse(isValidSha256("a".repeat(63)))
    }
}

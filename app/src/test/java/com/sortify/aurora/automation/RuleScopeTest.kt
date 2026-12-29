package com.sortify.aurora.automation

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RuleScopeTest {

    private fun rule(locations: Set<Long>) = Rule(
        id = "r1",
        name = "Tes",
        enabled = true,
        priority = 1,
        conditions = RuleConditions(),
        destination = "Documents",
        locationIds = locations
    )

    @Test
    fun emptyScopeAppliesToEveryLocation() {
        val r = rule(emptySet())
        assertTrue(r.appliesTo(1L))
        assertTrue(r.appliesTo(99L))
    }

    @Test
    fun scopedRuleAppliesOnlyToListedLocations() {
        val r = rule(setOf(1L, 3L))
        assertTrue(r.appliesTo(1L))
        assertTrue(r.appliesTo(3L))
        assertFalse(r.appliesTo(2L))
    }
}

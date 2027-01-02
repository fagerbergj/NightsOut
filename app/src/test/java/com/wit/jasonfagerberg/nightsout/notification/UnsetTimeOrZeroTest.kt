package com.wit.jasonfagerberg.nightsout.notification

import org.junit.Assert.assertEquals
import org.junit.Test

class UnsetTimeOrZeroTest {

    @Test
    fun `unset sentinel falls back to midnight`() {
        assertEquals(0, unsetTimeOrZero(-1))
    }

    @Test
    fun `real times pass through unchanged`() {
        assertEquals(0, unsetTimeOrZero(0))
        assertEquals(1260, unsetTimeOrZero(1260))
    }
}

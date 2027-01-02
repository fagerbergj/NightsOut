package com.wit.jasonfagerberg.nightsout.home

import com.wit.jasonfagerberg.nightsout.home.ui.homeDrinkListKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class HomeDrinkListKeyTest {

    @Test
    fun `identical drinks at different positions get different keys`() {
        // two servings of the same drink resolve to one drink id; keying by
        // id would collide in LazyColumn, keying by position does not
        assertEquals(0, homeDrinkListKey(0))
        assertEquals(1, homeDrinkListKey(1))
        assertNotEquals(homeDrinkListKey(0), homeDrinkListKey(1))
    }
}

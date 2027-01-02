package com.wit.jasonfagerberg.nightsout.addDrink

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class AddDrinkUiStateTest {

    @Test
    fun `clearing an abandoned edit resets every entered field including measurement`() {
        val prefilled = AddDrinkUiState(
            name = "Beer",
            abvText = "5.0",
            amountText = "12",
            measurement = "ml",
            favorited = true,
            inputErrors = listOf("abv")
        )

        val cleared = prefilled.clearingAbandonedEdit()

        assertEquals("", cleared.name)
        assertEquals("", cleared.abvText)
        assertEquals("", cleared.amountText)
        assertEquals("oz", cleared.measurement)
        assertFalse(cleared.favorited)
        assertEquals(emptyList<String>(), cleared.inputErrors)
    }
}

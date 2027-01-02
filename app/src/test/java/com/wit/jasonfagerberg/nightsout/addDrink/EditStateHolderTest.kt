package com.wit.jasonfagerberg.nightsout.addDrink

import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EditStateHolderTest {

    @Test
    fun `not editing by default`() {
        val holder = EditStateHolder()
        assertFalse(holder.isEditing)
        assertNull(holder.drinkId)
        assertEquals(-1, holder.position)
    }

    @Test
    fun `begin records drink id and position`() {
        val holder = EditStateHolder()
        val id = UUID.randomUUID()
        holder.begin(id, 2)
        assertTrue(holder.isEditing)
        assertEquals(id, holder.drinkId)
        assertEquals(2, holder.position)
    }

    @Test
    fun `clear after begin returns to not editing`() {
        // navigateBack() and quick-pick selection clear via this path, so a
        // stale edit target cannot hijack the next submit
        val holder = EditStateHolder()
        holder.begin(UUID.randomUUID(), 1)
        holder.clear()
        assertFalse(holder.isEditing)
        assertNull(holder.drinkId)
        assertEquals(-1, holder.position)
    }
}

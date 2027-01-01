package com.wit.jasonfagerberg.nightsout.database

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import androidx.test.platform.app.InstrumentationRegistry
import com.wit.jasonfagerberg.nightsout.models.Drink
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.JUnit4

/**
 * Persistence regression tests for #132: a submitted drink must land in
 * tonight's session exactly once, and editing must replace in place.
 * Uses an in-memory Room database with the same legacy-table callback as
 * the production AppModule.
 */
@RunWith(JUnit4::class)
class CurrentSessionPersistenceTest {

    private lateinit var context: Context
    private lateinit var db: NightsOutDatabase
    private lateinit var repository: NightsOutRepository

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, NightsOutDatabase::class.java)
            .addCallback(object : RoomDatabase.Callback() {
                override fun onCreate(connection: SQLiteConnection) {
                    CREATE_LEGACY_TABLES.forEach { connection.execSQL(it) }
                }
            })
            .build()
        repository = NightsOutRepository(db, db.drinkDao(), db.logDao(), context)
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun drink(name: String, abv: Double, amount: Double = 12.0, favorited: Boolean = false) =
        Drink(UUID.randomUUID(), name, abv, amount, "oz", favorited, true, 123456789L)

    @Test
    fun `addDrinkToCurrentSession makes the drink visible in the current session`() = runBlocking {
        repository.addDrinkToCurrentSession(drink("Beer", 5.0), addToSession = true)

        val session = repository.pullCurrentSessionDrinks()
        assertEquals(1, session.size)
        assertEquals("Beer", session[0].name)
        assertEquals(5.0, session[0].abv, 0.0)
    }

    @Test
    fun `resubmitting the same drink reuses the drink row and appends a session entry`() = runBlocking {
        // the session is a per-add serving list: two beers added means two
        // entries, but both must reference the single reused drinks row
        repository.addDrinkToCurrentSession(drink("Beer", 5.0), addToSession = true)
        repository.addDrinkToCurrentSession(drink("Beer", 5.0), addToSession = true)

        val session = repository.pullCurrentSessionDrinks()
        assertEquals(2, session.size)
        assertEquals(session[0].id, session[1].id)
    }

    @Test
    fun `replaceCurrentSessionDrink preserves position and count`() = runBlocking {
        repository.addDrinkToCurrentSession(drink("Beer", 5.0), addToSession = true)
        repository.addDrinkToCurrentSession(drink("Wine", 12.0, amount = 5.0), addToSession = true)

        repository.replaceCurrentSessionDrink(drink("Beer", 6.0), position = 0)

        val session = repository.pullCurrentSessionDrinks()
        assertEquals(2, session.size)
        assertEquals("Beer", session[0].name)
        assertEquals(6.0, session[0].abv, 0.0)
        assertEquals("Wine", session[1].name)
    }

    @Test
    fun `editing the second of two identical drinks keeps both servings`() = runBlocking {
        // both Beers resolve to one drink id; replacing by drink_id would
        // delete both session rows and lose the first serving
        repository.addDrinkToCurrentSession(drink("Beer", 5.0), addToSession = true)
        repository.addDrinkToCurrentSession(drink("Beer", 5.0), addToSession = true)

        repository.replaceCurrentSessionDrink(drink("Beer", 6.0), position = 1)

        val session = repository.pullCurrentSessionDrinks()
        assertEquals(2, session.size)
        assertEquals(5.0, session[0].abv, 0.0)
        assertEquals(6.0, session[1].abv, 0.0)
    }

    @Test
    fun `non-session add favorites without touching the current session`() = runBlocking {
        repository.addDrinkToCurrentSession(drink("Beer", 5.0, favorited = true), addToSession = false)

        assertTrue(repository.pullCurrentSessionDrinks().isEmpty())
        assertEquals(1, repository.pullFavoriteDrinks().size)
    }
}

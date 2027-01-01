package com.wit.jasonfagerberg.nightsout.settings

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsRepositoryTest {

    private fun repositoryIn(dir: File): SettingsRepository = SettingsRepository(
        PreferenceDataStoreFactory.create(
            produceFile = { File(dir, "settings.preferences_pb") }
        )
    )

    @Test
    fun `session times default to the -1 unset sentinel`() = runBlocking {
        val repository = repositoryIn(Files.createTempDirectory("settings-test").toFile())
        assertEquals(-1, repository.startTimeMin.first())
        assertEquals(-1, repository.endTimeMin.first())
    }

    @Test
    fun `set session times round trip`() = runBlocking {
        val repository = repositoryIn(Files.createTempDirectory("settings-test").toFile())
        repository.setStartTimeMin(1260)
        repository.setEndTimeMin(60)
        assertEquals(1260, repository.startTimeMin.first())
        assertEquals(60, repository.endTimeMin.first())
    }
}

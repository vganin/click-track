package com.vsevolodganin.clicktrack.common

import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.storage.ClickTrackRepository
import com.vsevolodganin.clicktrack.testutil.createTestDatabase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.json.Json

class NewClickTrackNameSuggesterTest {
    private val repository = ClickTrackRepository(createTestDatabase(), Json)
    private val suggester = NewClickTrackNameSuggester(repository)

    @Test
    fun `given no click tracks when suggesting name then first number is used`() {
        val baseName = "Unnamed"

        val name = suggester.suggest(baseName)

        assertEquals("Unnamed 1", name)
    }

    @Test
    fun `given numbered click tracks when suggesting name then next after maximum is used`() {
        listOf("Unnamed 1", "Unnamed 5", "Other 9", "Custom").forEach { repository.insert(ClickTrack(it, emptyList(), loop = false)) }

        val name = suggester.suggest("Unnamed")

        assertEquals("Unnamed 6", name)
    }
}

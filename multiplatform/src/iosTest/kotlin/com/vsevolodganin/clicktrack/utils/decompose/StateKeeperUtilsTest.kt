package com.vsevolodganin.clicktrack.utils.decompose

import com.arkivanov.essenty.statekeeper.SerializableContainer
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.serialization.builtins.serializer
import platform.Foundation.NSKeyedArchiver
import platform.Foundation.NSKeyedUnarchiver
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalForeignApi::class)
class StateKeeperUtilsTest {
    private fun archive(write: (NSKeyedArchiver) -> Unit) = NSKeyedArchiver(requiringSecureCoding = true).apply {
        write(this)
        finishEncoding()
    }.encodedData

    private fun unarchiver(data: platform.Foundation.NSData) = NSKeyedUnarchiver(forReadingFromData = data, error = null)

    @Test
    fun `given saved state keeper when restoring then registered state is consumed`() {
        val dispatcher = createStateKeeperDispatcher()
        dispatcher.register("key", String.serializer()) { "saved" }
        val data = archive { save(it, dispatcher.save()) }

        val restored = restore(unarchiver(data))

        assertEquals("saved", createStateKeeperDispatcher(restored).consume("key", String.serializer()))
    }

    @Test
    fun `given archive without state when restoring then nothing is returned`() {
        val data = archive {}

        val restored = restore(unarchiver(data))

        assertNull(restored)
    }

    @Test
    fun `given corrupted state when restoring then nothing is returned`() {
        val data = archive { it.encodeObject("not json", forKey = "state") }

        val restored: SerializableContainer? = restore(unarchiver(data))

        assertNull(restored)
    }
}

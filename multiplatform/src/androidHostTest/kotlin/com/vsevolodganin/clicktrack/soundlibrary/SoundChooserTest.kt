package com.vsevolodganin.clicktrack.soundlibrary

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.IntentCompat
import com.arkivanov.essenty.statekeeper.StateKeeperDispatcher
import com.arkivanov.essenty.statekeeper.StateKeeperOwner
import com.vsevolodganin.clicktrack.model.ClickSoundSource
import com.vsevolodganin.clicktrack.model.ClickSoundType
import com.vsevolodganin.clicktrack.model.ClickSounds
import com.vsevolodganin.clicktrack.model.ClickSoundsId
import com.vsevolodganin.clicktrack.storage.ClickSoundsRepository
import com.vsevolodganin.clicktrack.testutil.PlatformTest
import com.vsevolodganin.clicktrack.testutil.createTestDatabase
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Test
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf

class SoundChooserTest : PlatformTest() {
    private val repository = ClickSoundsRepository(createTestDatabase(), Json)
    private val id = ClickSoundsId.Database(1)
    private val pickedUri = Uri.parse("content://picked/sound")

    private fun chooser(stateKeeper: StateKeeperDispatcher = StateKeeperDispatcher()): Pair<AppCompatActivity, SoundChooser> {
        val controller = Robolectric.buildActivity(AppCompatActivity::class.java).apply {
            get().setTheme(androidx.appcompat.R.style.Theme_AppCompat)
            create()
        }
        val chooser = SoundChooser(
            controller.get(),
            repository,
            object : StateKeeperOwner {
                override val stateKeeper = stateKeeper
            },
        )
        controller.start().resume()
        return controller.get() to chooser
    }

    private fun AppCompatActivity.pick(uri: Uri?, resultCode: Int = Activity.RESULT_OK) {
        val request = shadowOf(this).nextStartedActivityForResult
        shadowOf(this).receiveResult(request.intent, resultCode, Intent().setData(uri))
    }

    @Test
    fun `given stored sound when launching chooser then audio picker starts at current sound`() = runTest {
        repository.insert(ClickSounds(ClickSoundSource("content://current"), null))
        val (activity, chooser) = chooser()

        chooser.launchFor(id, ClickSoundType.STRONG)

        val intent = shadowOf(activity).nextStartedActivityForResult.intent
        assertEquals(Intent.ACTION_OPEN_DOCUMENT, intent.action)
        assertEquals("audio/*", intent.type)
        assertEquals(
            Uri.parse("content://current"),
            IntentCompat.getParcelableExtra(intent, DocumentsContract.EXTRA_INITIAL_URI, Uri::class.java),
        )
    }

    @Test
    fun `given launched chooser when user picks sound then it is stored for requested beat`() = runTest {
        repository.insert(ClickSounds(null, null))
        val (activity, chooser) = chooser()
        chooser.launchFor(id, ClickSoundType.WEAK)

        activity.pick(pickedUri)

        assertEquals(ClickSoundSource(pickedUri.toString()), repository.getById(id).first()?.value?.weakBeat)
    }

    @Test
    fun `given launched chooser when user cancels then nothing is stored`() = runTest {
        repository.insert(ClickSounds(null, null))
        val (activity, chooser) = chooser()
        chooser.launchFor(id, ClickSoundType.WEAK)

        activity.pick(pickedUri, resultCode = Activity.RESULT_CANCELED)

        assertNull(repository.getById(id).first()?.value?.weakBeat)
    }
}

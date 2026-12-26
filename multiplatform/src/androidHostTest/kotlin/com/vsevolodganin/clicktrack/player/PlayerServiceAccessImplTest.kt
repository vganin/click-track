package com.vsevolodganin.clicktrack.player

import android.app.Activity
import android.content.ComponentName
import com.arkivanov.essenty.lifecycle.LifecycleOwner
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.create
import com.arkivanov.essenty.lifecycle.destroy
import com.vsevolodganin.clicktrack.model.ClickSoundsId
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.CueSection
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.testutil.PlatformTest
import com.vsevolodganin.clicktrack.testutil.awaitOnMainLooper
import com.vsevolodganin.clicktrack.testutil.awaitValue
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf

class PlayerServiceAccessImplTest : PlatformTest() {
    private val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
    private val lifecycle = LifecycleRegistry().apply { create() }
    private val lifecycleOwner = object : LifecycleOwner {
        override val lifecycle = this@PlayerServiceAccessImplTest.lifecycle
    }
    private val servicePlaybackState = MutableStateFlow<PlaybackState?>(null)

    init {
        shadowOf(activity.application).setComponentNameAndServiceForBindService(
            ComponentName(activity, PlayerService::class.java),
            PlayerServiceBinder(servicePlaybackState),
        )
    }

    private val access = PlayerServiceAccessImpl(activity, lifecycleOwner)

    @Before
    fun awaitServiceBinding() {
        awaitOnMainLooper { servicePlaybackState.subscriptionCount.value > 0 }
    }

    private fun nextServiceIntent() = generateSequence { shadowOf(activity.application).nextStartedService }.first { it.action != null }

    @Test
    fun `given access when starting playback then start command with arguments is sent`() {
        val id = ClickTrackId.Database(2)

        access.start(id, atProgress = 0.5, soundsId = ClickSoundsId.Database(3))

        val intent = nextServiceIntent()
        assertEquals("start", intent.action)
        assertEquals(PlayerService::class.java.name, intent.component?.className)
        assertTrue(intent.getStringExtra("start_arguments")!!.contains("0.5"))
    }

    @Test
    fun `given access when pausing resuming and stopping then matching commands are sent`() {
        val commands =
            listOf(access::pause, access::resume, access::stop, { access.changeSection(CueSection(1, 2)) }, access::continuePastVamp)

        val actions = commands.map { command ->
            command()
            nextServiceIntent().action
        }

        assertEquals(listOf("pause", "resume", "stop", "change_section", "continue_past_vamp"), actions)
    }

    @Test
    fun `given bound service when it reports playback then access emits it`() = runTest {
        val state = PlaybackState(ClickTrackId.Database(1), PlayProgress(1.seconds))

        servicePlaybackState.value = state

        access.playbackState().awaitValue { it == state }
    }

    @Test
    fun `given bound service when lifecycle is destroyed then service is unbound`() {
        lifecycle.destroy()

        awaitOnMainLooper { shadowOf(activity.application).unboundServiceConnections.isNotEmpty() }
    }
}

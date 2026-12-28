package com.vsevolodganin.clicktrack.storage

import app.cash.turbine.test
import com.russhwolf.settings.ExperimentalSettingsApi
import com.vsevolodganin.clicktrack.model.BuiltinClickSounds
import com.vsevolodganin.clicktrack.model.ClickSoundsId
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.NotePattern
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythm
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.player.PlaybackControls
import com.vsevolodganin.clicktrack.player.defaultPlaybackControls
import com.vsevolodganin.clicktrack.testutil.TestUserPreferences
import com.vsevolodganin.clicktrack.testutil.awaitValue
import com.vsevolodganin.clicktrack.theme.Theme
import com.vsevolodganin.clicktrack.training.TrainingMode
import com.vsevolodganin.clicktrack.training.TrainingValidState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalSettingsApi::class)
class UserPreferencesRepositoryTest {
    @Test
    fun `given empty settings when creating repository then simple defaults are used`() {
        val preferences = TestUserPreferences()

        val repository = preferences.repository

        assertEquals(UserPreferencesRepository.Const.NO_APP_VERSION_CODE, repository.appVersionCode.value)
        assertEquals(UserPreferencesRepository.Const.REVIEW_NOT_REQUESTED, repository.reviewRequestTimestamp.value)
        assertEquals(120.bpm, repository.metronomeBpm.value)
        assertEquals(NotePattern.STRAIGHT_X1, repository.metronomePattern.value)
        assertEquals(TimeSignature(4, 4), repository.metronomeTimeSignature.value)
        assertEquals(Theme.SYSTEM, repository.theme.value)
        assertEquals(ClickSoundsId.Builtin(BuiltinClickSounds.BEEP), repository.selectedSoundsId.value)
        assertEquals(TwoLayerPolyrhythm(120.bpm, 3, 2), repository.polyrhythm.value)
        assertEquals(false, repository.ignoreAudioFocus.value)
        assertEquals(defaultPlaybackControls, repository.playbackControls.value)
    }

    @Test
    fun `given empty settings when creating repository then default training state is used`() {
        val preferences = TestUserPreferences()

        val state = preferences.repository.trainingState.value

        assertEquals(120.bpm, state.startingTempo)
        assertEquals(TrainingMode.INCREASE_TEMPO, state.mode)
        assertEquals(CueDuration.Measures(4), state.segmentLength)
        assertEquals(5.bpm, state.tempoChange)
        assertEquals(160.bpm, assertIs<TrainingValidState.Ending.ByTempo>(state.ending).endingTempo)
    }

    @Test
    fun `given stored values when creating repository then they are read`() {
        val preferences = TestUserPreferences(
            mapOf(
                "app_version_code" to 7,
                "review_request_timestamp" to 100L,
                "metronome_bpm" to 90,
                "metronome_pattern" to "TRIPLET_X2",
                "metronome_time_signature" to """{"noteCount":3,"noteDuration":8}""",
                "theme" to "DARK",
                "ignore_audio_focus" to true,
                "playback_controls" to "BOTH",
                "polyrhythm" to """{"bpm":{"value":60},"layer1":5,"layer2":4}""",
            ),
        )

        val repository = preferences.repository

        assertEquals(7, repository.appVersionCode.value)
        assertEquals(100L, repository.reviewRequestTimestamp.value)
        assertEquals(90.bpm, repository.metronomeBpm.value)
        assertEquals(NotePattern.TRIPLET_X2, repository.metronomePattern.value)
        assertEquals(TimeSignature(3, 8), repository.metronomeTimeSignature.value)
        assertEquals(Theme.DARK, repository.theme.value)
        assertEquals(true, repository.ignoreAudioFocus.value)
        assertEquals(PlaybackControls.BOTH, repository.playbackControls.value)
        assertEquals(TwoLayerPolyrhythm(60.bpm, 5, 4), repository.polyrhythm.value)
    }

    @Test
    fun `given stored notification choice when creating repository then it is kept`() {
        val preferences = TestUserPreferences(mapOf("playback_controls" to "NOTIFICATION"))

        val controls = preferences.repository.playbackControls.value

        assertEquals(PlaybackControls.NOTIFICATION, controls)
    }

    @Test
    fun `given stored numeric sounds id when creating repository then database sounds are selected`() {
        val preferences = TestUserPreferences(mapOf("selected_sounds_id" to "12"))

        val selected = preferences.repository.selectedSoundsId.value

        assertEquals(ClickSoundsId.Database(12), selected)
    }

    @Test
    fun `given stored builtin storage key when creating repository then builtin sounds are selected`() {
        val preferences = TestUserPreferences(mapOf("selected_sounds_id" to "drum kit"))

        val selected = preferences.repository.selectedSoundsId.value

        assertEquals(ClickSoundsId.Builtin(BuiltinClickSounds.DRUMS), selected)
    }

    @Test
    fun `given stored unknown sounds id when creating repository then beep is selected`() {
        val preferences = TestUserPreferences(mapOf("selected_sounds_id" to "unknown"))

        val selected = preferences.repository.selectedSoundsId.value

        assertEquals(ClickSoundsId.Builtin(BuiltinClickSounds.BEEP), selected)
    }

    @Test
    fun `given observed property when setting value then it is emitted and persisted`() = runTest {
        val preferences = TestUserPreferences()
        preferences.repository.metronomeBpm.flow.test {
            skipItems(1)

            preferences.repository.metronomeBpm.value = 100.bpm

            assertEquals(100.bpm, awaitItem())
        }
        preferences.settings.getIntOrNullFlow("metronome_bpm").awaitValue { it == 100 }
    }

    @Test
    fun `given observed property when editing value then transformed value is emitted`() = runTest {
        val preferences = TestUserPreferences()
        preferences.repository.metronomeBpm.flow.test {
            skipItems(1)

            preferences.repository.metronomeBpm.edit { it - 10.bpm }

            assertEquals(110.bpm, awaitItem())
        }
    }

    @Test
    fun `given repository when selecting builtin sounds then storage key is persisted`() = runTest {
        val preferences = TestUserPreferences()

        preferences.repository.selectedSoundsId.value = ClickSoundsId.Builtin(BuiltinClickSounds.CLAVES)

        preferences.settings.getStringOrNullFlow("selected_sounds_id").awaitValue { it == "claves" }
    }

    @Test
    fun `given repository when selecting database sounds then id is persisted`() = runTest {
        val preferences = TestUserPreferences()

        preferences.repository.selectedSoundsId.value = ClickSoundsId.Database(3)

        preferences.settings.getStringOrNullFlow("selected_sounds_id").awaitValue { it == "3" }
    }

    @Test
    fun `given persisted training state when creating new repository then state is restored`() = runTest {
        val preferences = TestUserPreferences()
        preferences.repository.trainingState.value = TrainingValidState(
            startingTempo = 80.bpm,
            mode = TrainingMode.DECREASE_TEMPO,
            segmentLength = CueDuration.Beats(8),
            tempoChange = 2.bpm,
            ending = TrainingValidState.Ending.ByTime(3.minutes),
        )
        val stored = assertNotNull(preferences.settings.getStringOrNullFlow("training_state").awaitValue { it != null })

        val restored = TestUserPreferences(mapOf("training_state" to stored)).repository.trainingState.value

        assertEquals(80.bpm, restored.startingTempo)
        assertEquals(TrainingMode.DECREASE_TEMPO, restored.mode)
        assertEquals(CueDuration.Beats(8), restored.segmentLength)
        assertEquals(2.bpm, restored.tempoChange)
        assertEquals(3.minutes, assertIs<TrainingValidState.Ending.ByTime>(restored.ending).duration)
    }

    @Test
    fun `given training state stored with the old names when creating repository then state is restored`() {
        val ending = "com.vsevolodganin.clicktrack.state.redux.TrainingPersistableState.Ending.ByTempo"
        val stored = """{"startingTempo":{"value":80},"mode":"INCREASE_TEMPO",""" +
            """"segmentLength":{"type":"com.vsevolodganin.clicktrack.lib.CueDuration.Beats","value":8},""" +
            """"tempoChange":{"value":2},"ending":{"type":"$ending","endingTempo":{"value":160}}}"""

        val restored = TestUserPreferences(mapOf("training_state" to stored)).repository.trainingState.value

        assertEquals(80.bpm, restored.startingTempo)
        assertEquals(CueDuration.Beats(8), restored.segmentLength)
    }

    @Test
    fun `given metronome time signature stored with the old name when creating repository then it is restored`() {
        val stored = """{"noteCount":7,"noteDuration":8}"""

        val preferences = TestUserPreferences(mapOf("metronome_time_signature" to stored))

        assertEquals(TimeSignature(7, 8), preferences.repository.metronomeTimeSignature.value)
    }
}

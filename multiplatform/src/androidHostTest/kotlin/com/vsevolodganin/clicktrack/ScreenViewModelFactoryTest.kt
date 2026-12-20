package com.vsevolodganin.clicktrack

import com.arkivanov.decompose.ComponentContext
import com.vsevolodganin.clicktrack.about.AboutViewModelImpl
import com.vsevolodganin.clicktrack.calibration.AudioOffsetCalibrationViewModelImpl
import com.vsevolodganin.clicktrack.edit.EditClickTrackViewModelImpl
import com.vsevolodganin.clicktrack.list.ClickTrackListViewModelImpl
import com.vsevolodganin.clicktrack.metronome.MetronomeViewModelImpl
import com.vsevolodganin.clicktrack.play.PlayClickTrackViewModelImpl
import com.vsevolodganin.clicktrack.polyrhythm.PolyrhythmsViewModelImpl
import com.vsevolodganin.clicktrack.settings.SettingsViewModelImpl
import com.vsevolodganin.clicktrack.soundlibrary.SoundLibraryViewModelImpl
import com.vsevolodganin.clicktrack.training.TrainingViewModelImpl
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlin.test.Test

class ScreenViewModelFactoryTest {
    @Test
    fun `given click track list config when creating view model then corresponding factory is invoked`() {
        test<(ComponentContext) -> ClickTrackListViewModelImpl, _, _>(
            config = ScreenConfiguration.ClickTrackList,
            screenViewModelFactoryProvider = { screenViewModelFactory(clickTrackListViewModelFactory = it) },
            viewModelFactoryInvoke = { componentContext, _ -> invoke(componentContext) },
        )
    }

    @Test
    fun `given play click track config when creating view model then corresponding factory is invoked`() {
        test<(ComponentContext, ScreenConfiguration.PlayClickTrack) -> PlayClickTrackViewModelImpl, _, _>(
            config = ScreenConfiguration.PlayClickTrack(mockk()),
            screenViewModelFactoryProvider = { screenViewModelFactory(playClickTrackViewModelFactory = it) },
            viewModelFactoryInvoke = { componentContext, config -> invoke(componentContext, config) },
        )
    }

    @Test
    fun `given edit click track config when creating view model then corresponding factory is invoked`() {
        test<(ComponentContext, ScreenConfiguration.EditClickTrack) -> EditClickTrackViewModelImpl, _, _>(
            config = ScreenConfiguration.EditClickTrack(mockk(), true),
            screenViewModelFactoryProvider = { screenViewModelFactory(editClickTrackViewModelFactory = it) },
            viewModelFactoryInvoke = { componentContext, config -> invoke(componentContext, config) },
        )
    }

    @Test
    fun `given metronome config when creating view model then corresponding factory is invoked`() {
        test<(ComponentContext) -> MetronomeViewModelImpl, _, _>(
            config = ScreenConfiguration.Metronome,
            screenViewModelFactoryProvider = { screenViewModelFactory(metronomeViewModelFactory = it) },
            viewModelFactoryInvoke = { componentContext, _ -> invoke(componentContext) },
        )
    }

    @Test
    fun `given settings config when creating view model then corresponding factory is invoked`() {
        test<(ComponentContext) -> SettingsViewModelImpl, _, _>(
            config = ScreenConfiguration.Settings,
            screenViewModelFactoryProvider = { screenViewModelFactory(settingsViewModelFactory = it) },
            viewModelFactoryInvoke = { componentContext, _ -> invoke(componentContext) },
        )
    }

    @Test
    fun `given sound library config when creating view model then corresponding factory is invoked`() {
        test<(ComponentContext) -> SoundLibraryViewModelImpl, _, _>(
            config = ScreenConfiguration.SoundLibrary,
            screenViewModelFactoryProvider = { screenViewModelFactory(soundLibraryViewModelFactory = it) },
            viewModelFactoryInvoke = { componentContext, _ -> invoke(componentContext) },
        )
    }

    @Test
    fun `given training config when creating view model then corresponding factory is invoked`() {
        test<(ComponentContext) -> TrainingViewModelImpl, _, _>(
            config = ScreenConfiguration.Training,
            screenViewModelFactoryProvider = { screenViewModelFactory(trainingViewModelFactory = it) },
            viewModelFactoryInvoke = { componentContext, _ -> invoke(componentContext) },
        )
    }

    @Test
    fun `given about config when creating view model then corresponding factory is invoked`() {
        test<(ComponentContext) -> AboutViewModelImpl, _, _>(
            config = ScreenConfiguration.About,
            screenViewModelFactoryProvider = { screenViewModelFactory(aboutViewModelFactory = it) },
            viewModelFactoryInvoke = { componentContext, _ -> invoke(componentContext) },
        )
    }

    @Test
    fun `given polyrhythms config when creating view model then corresponding factory is invoked`() {
        test<(ComponentContext) -> PolyrhythmsViewModelImpl, _, _>(
            config = ScreenConfiguration.Polyrhythms,
            screenViewModelFactoryProvider = { screenViewModelFactory(polyrhythmsViewModelFactory = it) },
            viewModelFactoryInvoke = { componentContext, _ -> invoke(componentContext) },
        )
    }

    @Test
    fun `given audio offset calibration config when creating view model then corresponding factory is invoked`() {
        test<(ComponentContext) -> AudioOffsetCalibrationViewModelImpl, _, _>(
            config = ScreenConfiguration.AudioOffsetCalibration,
            screenViewModelFactoryProvider = { screenViewModelFactory(audioOffsetCalibrationViewModelFactory = it) },
            viewModelFactoryInvoke = { componentContext, _ -> invoke(componentContext) },
        )
    }

    private inline fun <reified VMF : Any, reified VM : Any, SC : ScreenConfiguration> test(
        config: SC,
        screenViewModelFactoryProvider: (VMF) -> ScreenViewModelFactory,
        noinline viewModelFactoryInvoke: VMF.(ComponentContext, SC) -> VM,
    ) {
        val componentContext = mockk<ComponentContext>()
        val factoryDelegate = mockk<VMF> {
            every { viewModelFactoryInvoke(componentContext, config) } returns mockk()
        }
        val factory = screenViewModelFactoryProvider(factoryDelegate)

        factory.create(config, componentContext)

        verify(exactly = 1) {
            val _ = factoryDelegate.viewModelFactoryInvoke(componentContext, config)
        }
    }

    private fun screenViewModelFactory(
        clickTrackListViewModelFactory: (ComponentContext) -> ClickTrackListViewModelImpl = mockk(),
        playClickTrackViewModelFactory: (ComponentContext, ScreenConfiguration.PlayClickTrack) -> PlayClickTrackViewModelImpl = mockk(),
        editClickTrackViewModelFactory: (ComponentContext, ScreenConfiguration.EditClickTrack) -> EditClickTrackViewModelImpl = mockk(),
        metronomeViewModelFactory: (ComponentContext) -> MetronomeViewModelImpl = mockk(),
        settingsViewModelFactory: (ComponentContext) -> SettingsViewModelImpl = mockk(),
        soundLibraryViewModelFactory: (ComponentContext) -> SoundLibraryViewModelImpl = mockk(),
        trainingViewModelFactory: (ComponentContext) -> TrainingViewModelImpl = mockk(),
        aboutViewModelFactory: (ComponentContext) -> AboutViewModelImpl = mockk(),
        polyrhythmsViewModelFactory: (ComponentContext) -> PolyrhythmsViewModelImpl = mockk(),
        audioOffsetCalibrationViewModelFactory: (ComponentContext) -> AudioOffsetCalibrationViewModelImpl = mockk(),
    ) = ScreenViewModelFactory(
        clickTrackListViewModelFactory = clickTrackListViewModelFactory,
        playClickTrackViewModelFactory = playClickTrackViewModelFactory,
        editClickTrackViewModelFactory = editClickTrackViewModelFactory,
        metronomeViewModelFactory = metronomeViewModelFactory,
        settingsViewModelFactory = settingsViewModelFactory,
        soundLibraryViewModelFactory = soundLibraryViewModelFactory,
        trainingViewModelFactory = trainingViewModelFactory,
        aboutViewModelFactory = aboutViewModelFactory,
        polyrhythmsViewModelFactory = polyrhythmsViewModelFactory,
        audioOffsetCalibrationViewModelFactory = audioOffsetCalibrationViewModelFactory,
    )
}

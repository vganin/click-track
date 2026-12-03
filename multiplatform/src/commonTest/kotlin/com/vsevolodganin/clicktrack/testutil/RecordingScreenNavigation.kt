package com.vsevolodganin.clicktrack.testutil

import com.arkivanov.decompose.router.stack.StackNavigation
import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.ScreenStackNavigation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class RecordingScreenNavigation(initialStack: List<ScreenConfiguration> = listOf(ScreenConfiguration.ClickTrackList)) {
    private val _stackFlow = MutableStateFlow(initialStack)
    val stackFlow: StateFlow<List<ScreenConfiguration>> = _stackFlow

    val stack: List<ScreenConfiguration> get() = _stackFlow.value

    val navigation: ScreenStackNavigation = StackNavigation<ScreenConfiguration>().apply {
        subscribe { event -> _stackFlow.value = event.transformer(_stackFlow.value) }
    }
}

package com.vsevolodganin.clicktrack.testutil

import com.arkivanov.decompose.Child
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.value.MutableValue
import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.ScreenStack
import com.vsevolodganin.clicktrack.ScreenViewModel
import com.vsevolodganin.clicktrack.about.AboutState
import com.vsevolodganin.clicktrack.about.AboutViewModel
import kotlinx.coroutines.flow.MutableStateFlow

private val stubViewModel = ScreenViewModel.About(
    object : AboutViewModel {
        override val state = MutableStateFlow(AboutState(displayVersion = ""))

        override fun onBackClick() = Unit

        override fun onRateClick() = Unit

        override fun onFeedbackClick() = Unit

        override fun onHomeClick() = Unit

        override fun onTwitterClick() = Unit

        override fun onEmailClick() = Unit

        override fun onArtstationClick() = Unit

        override fun onProjectLinkClick() = Unit
    },
)

fun screenStackOf(vararg configurations: ScreenConfiguration): ScreenStack = ChildStack(
    active = Child.Created(configurations.last(), stubViewModel),
    backStack = configurations.dropLast(1).map { Child.Created(it, stubViewModel) },
)

fun mutableScreenStackOf(vararg configurations: ScreenConfiguration) = MutableValue(screenStackOf(*configurations))

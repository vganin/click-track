package com.vsevolodganin.clicktrack.about

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.pop
import com.vsevolodganin.clicktrack.ScreenStackNavigation
import com.vsevolodganin.clicktrack.common.ApplicationBuildConfig
import com.vsevolodganin.clicktrack.common.DeviceInfo
import com.vsevolodganin.clicktrack.common.LinkOpener
import com.vsevolodganin.clicktrack.common.ProjectLinks
import com.vsevolodganin.clicktrack.common.storeReviewUrl
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

@AssistedInject
class AboutViewModelImpl(
    @Assisted componentContext: ComponentContext,
    private val navigation: ScreenStackNavigation,
    private val linkOpener: LinkOpener,
    private val applicationBuildConfig: ApplicationBuildConfig,
    private val deviceInfo: DeviceInfo,
) : AboutViewModel, ComponentContext by componentContext {

    @AssistedFactory
    fun interface Factory {
        fun create(
            componentContext: ComponentContext,
        ): AboutViewModelImpl
    }

    override val state: StateFlow<AboutState> = MutableStateFlow(
        AboutState(displayVersion = applicationBuildConfig.versionName),
    )

    override fun onBackClick() = navigation.pop()

    override fun onRateClick() = linkOpener.url(storeReviewUrl)

    override fun onFeedbackClick() {
        val version = "${applicationBuildConfig.versionName} (${applicationBuildConfig.versionCode})"
        linkOpener.email(
            email = ProjectLinks.EMAIL,
            subject = "Click Track $version feedback",
            body = "\n\n---\nClick Track $version\n${deviceInfo.description}",
        )
    }

    override fun onHomeClick() = linkOpener.url(ProjectLinks.HOME_PAGE)

    override fun onTwitterClick() = linkOpener.url(ProjectLinks.TWITTER)

    override fun onEmailClick() = linkOpener.email(ProjectLinks.EMAIL)

    override fun onArtstationClick() = linkOpener.url(ProjectLinks.ARTSTATION)

    override fun onProjectLinkClick() = linkOpener.url(ProjectLinks.GITHUB_PROJECT)
}

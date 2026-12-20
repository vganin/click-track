package com.vsevolodganin.clicktrack.about

import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.common.ApplicationBuildConfig
import com.vsevolodganin.clicktrack.common.DeviceInfo
import com.vsevolodganin.clicktrack.common.LinkOpener
import com.vsevolodganin.clicktrack.common.storeReviewUrl
import com.vsevolodganin.clicktrack.testutil.RecordingScreenNavigation
import com.vsevolodganin.clicktrack.testutil.TestComponentContext
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlin.test.assertEquals
import org.junit.Test

class AboutViewModelImplTest {
    private val navigation = RecordingScreenNavigation(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.About))
    private val linkOpener = mockk<LinkOpener>(relaxed = true)
    private val buildConfig = mockk<ApplicationBuildConfig> {
        every { versionName } returns "1.2.3"
        every { versionCode } returns 45
    }
    private val deviceInfo = mockk<DeviceInfo> {
        every { description } returns "Android 16 (API 36), Google Pixel 9"
    }
    private val viewModel = AboutViewModelImpl(TestComponentContext().context, navigation.navigation, linkOpener, buildConfig, deviceInfo)

    @Test
    fun `given build version when reading state then version is displayed`() {
        val state = viewModel.state

        val version = state.value.displayVersion

        assertEquals("1.2.3", version)
    }

    @Test
    fun `given about screen when back is clicked then screen is popped`() {
        val about = viewModel

        about.onBackClick()

        assertEquals(listOf(ScreenConfiguration.ClickTrackList), navigation.stack)
    }

    @Test
    fun `given about screen when rate is clicked then store review page is opened`() {
        val about = viewModel

        about.onRateClick()

        verify { linkOpener.url(storeReviewUrl) }
    }

    @Test
    fun `given about screen when feedback is clicked then email with version and device is composed`() {
        val about = viewModel

        about.onFeedbackClick()

        verify {
            linkOpener.email(
                email = "contact@vsevolodganin.com",
                subject = "Click Track 1.2.3 (45) feedback",
                body = "\n\n---\nClick Track 1.2.3 (45)\nAndroid 16 (API 36), Google Pixel 9",
            )
        }
    }

    @Test
    fun `given about screen when home is clicked then home page is opened`() {
        val about = viewModel

        about.onHomeClick()

        verify { linkOpener.url("https://vsevolodganin.com") }
    }

    @Test
    fun `given about screen when twitter is clicked then twitter page is opened`() {
        val about = viewModel

        about.onTwitterClick()

        verify { linkOpener.url("https://twitter.com/vsga_dev") }
    }

    @Test
    fun `given about screen when email is clicked then email is composed`() {
        val about = viewModel

        about.onEmailClick()

        verify { linkOpener.email("contact@vsevolodganin.com", null, null) }
    }

    @Test
    fun `given about screen when artstation is clicked then artstation page is opened`() {
        val about = viewModel

        about.onArtstationClick()

        verify { linkOpener.url("https://varvara_furu.artstation.com") }
    }

    @Test
    fun `given about screen when project link is clicked then repository is opened`() {
        val about = viewModel

        about.onProjectLinkClick()

        verify { linkOpener.url("https://github.com/vganin/click-track") }
    }
}

package com.vsevolodganin.clicktrack.common

import android.app.Activity
import com.google.android.play.core.review.ReviewManager
import com.google.android.play.core.review.testing.FakeReviewManager
import com.vsevolodganin.clicktrack.storage.UserPreferencesRepository
import com.vsevolodganin.clicktrack.testutil.PlatformTest
import com.vsevolodganin.clicktrack.testutil.TestUserPreferences
import com.vsevolodganin.clicktrack.testutil.awaitOnMainLooper
import com.vsevolodganin.clicktrack.utils.log.Logger
import dev.zacsweers.metro.provider
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import org.junit.Test
import org.robolectric.Robolectric

class InAppReviewTest : PlatformTest() {
    private val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
    private val preferences = TestUserPreferences().repository
    private val logger = mockk<Logger>(relaxed = true)
    private var reviewManager: ReviewManager = FakeReviewManager(activity)

    private val inAppReview = InAppReview(provider { reviewManager }, activity, preferences, logger)

    @Test
    fun `given review never requested when trying to review then only timestamp is remembered`() {
        val before = System.currentTimeMillis()

        inAppReview.tryLaunchRequestReview()

        awaitOnMainLooper { preferences.reviewRequestTimestamp.value != UserPreferencesRepository.Const.REVIEW_NOT_REQUESTED }
        assertEquals(true, preferences.reviewRequestTimestamp.value >= before)
    }

    @Test
    fun `given review requested long ago when trying to review then review is launched and timestamp updated`() {
        val longAgo = System.currentTimeMillis() - 31.days.inWholeMilliseconds
        preferences.reviewRequestTimestamp.value = longAgo

        inAppReview.tryLaunchRequestReview()

        awaitOnMainLooper { preferences.reviewRequestTimestamp.value > longAgo }
    }

    @Test
    fun `given review requested recently when trying to review then nothing changes`() {
        val recently = System.currentTimeMillis() - 1.days.inWholeMilliseconds
        preferences.reviewRequestTimestamp.value = recently

        inAppReview.tryLaunchRequestReview()
        awaitOnMainLooper { true }

        assertEquals(recently, preferences.reviewRequestTimestamp.value)
    }

    @Test
    fun `given failing review manager when trying to review then error is logged`() {
        preferences.reviewRequestTimestamp.value = 0
        reviewManager = mockk { every { requestReviewFlow() } throws IllegalStateException() }

        inAppReview.tryLaunchRequestReview()

        awaitOnMainLooper { runCatching { verify { logger.logError(any(), any(), any<IllegalStateException>()) } }.isSuccess }
    }
}

package com.vsevolodganin.clicktrack.common

import android.app.Activity
import android.content.Intent
import com.vsevolodganin.clicktrack.testutil.PlatformTest
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.Test
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf

class LinkOpenerTest : PlatformTest() {
    private val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
    private val linkOpener = LinkOpener(activity)

    @Test
    fun `given url when opening it then view intent is started`() {
        val url = "https://example.com"

        linkOpener.url(url)

        val intent = shadowOf(activity).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals(url, intent.dataString)
    }

    @Test
    fun `given email when composing it then sendto intent with address is started`() {
        val email = "user@example.com"

        linkOpener.email(email)

        val intent = shadowOf(activity).nextStartedActivity
        assertEquals(Intent.ACTION_SENDTO, intent.action)
        assertEquals("mailto:", intent.dataString)
        assertEquals(listOf(email), intent.getStringArrayExtra(Intent.EXTRA_EMAIL)?.toList())
    }

    @Test
    fun `given subject and body when composing email then they are passed as extras`() {
        val subject = "Subject"

        linkOpener.email("user@example.com", subject = subject, body = "Body")

        val intent = shadowOf(activity).nextStartedActivity
        assertEquals(subject to "Body", intent.getStringExtra(Intent.EXTRA_SUBJECT) to intent.getStringExtra(Intent.EXTRA_TEXT))
    }

    @Test
    fun `given no app to handle link when opening it then nothing is started`() {
        shadowOf(activity.application).checkActivities(true)

        linkOpener.url("https://example.com")

        assertNull(shadowOf(activity).nextStartedActivity)
    }
}

package com.vsevolodganin.clicktrack.export

import android.app.Application
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequest
import androidx.work.WorkManager
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.testutil.PlatformTest
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkObject
import io.mockk.verify
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import org.junit.Test

class ExportRetryReceiverTest : PlatformTest() {
    private val application = ApplicationProvider.getApplicationContext<Application>()
    private val workManager = mockk<WorkManager>(relaxed = true)
    private val receiver = ExportRetryReceiver()

    @BeforeTest
    fun setUpWorkManager() {
        mockkObject(WorkManager.Companion)
        every { WorkManager.getInstance(any()) } returns workManager
    }

    @AfterTest
    fun tearDownWorkManager() = unmockkObject(WorkManager.Companion)

    @Test
    fun `given retry intent when receiving it then click track is exported again`() {
        val id = ClickTrackId.Database(7)

        receiver.onReceive(application, ExportRetryReceiver.intent(application, id))

        verify { workManager.enqueueUniqueWork(id.toString(), ExistingWorkPolicy.REPLACE, any<OneTimeWorkRequest>()) }
    }

    @Test
    fun `given intent without click track when receiving it then nothing is exported`() {
        val intent = Intent(application, ExportRetryReceiver::class.java)

        receiver.onReceive(application, intent)

        verify(exactly = 0) { workManager.enqueueUniqueWork(any(), any(), any<OneTimeWorkRequest>()) }
    }
}

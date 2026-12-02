package com.vsevolodganin.clicktrack.export

import android.Manifest
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequest
import androidx.work.WorkManager
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.testutil.MainDispatcherTest
import com.vsevolodganin.clicktrack.utils.android.PermissionsHelper
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class ExportWorkLauncherImplTest : MainDispatcherTest() {
    private val workManager = mockk<WorkManager>(relaxed = true)
    private val permissionsHelper = mockk<PermissionsHelper>()
    private val launcher = ExportWorkLauncherImpl(workManager, permissionsHelper)
    private val id = ClickTrackId.Database(7)

    @Test
    fun `given modern android when launching export then unique work replaces previous one without asking permission`() = runTest {
        val clickTrackId = id

        launcher.launchExportToAudioFile(clickTrackId)

        verify { workManager.enqueueUniqueWork(id.toString(), ExistingWorkPolicy.REPLACE, any<OneTimeWorkRequest>()) }
        coVerify(exactly = 0) { permissionsHelper.requestPermission(any()) }
    }

    @Test
    @Config(sdk = [28])
    fun `given old android with storage permission granted when launching export then work is enqueued`() = runTest {
        coEvery { permissionsHelper.requestPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) } returns true

        launcher.launchExportToAudioFile(id)

        verify { workManager.enqueueUniqueWork(id.toString(), ExistingWorkPolicy.REPLACE, any<OneTimeWorkRequest>()) }
    }

    @Test
    @Config(sdk = [28])
    fun `given old android with storage permission denied when launching export then nothing is enqueued`() = runTest {
        coEvery { permissionsHelper.requestPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) } returns false

        launcher.launchExportToAudioFile(id)

        verify(exactly = 0) { workManager.enqueueUniqueWork(any(), any(), any<OneTimeWorkRequest>()) }
    }

    @Test
    fun `given export when stopping it then unique work is cancelled`() {
        val clickTrackId = id

        launcher.stopExportToAudioFile(clickTrackId)

        verify { workManager.cancelUniqueWork(id.toString()) }
    }
}

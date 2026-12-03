package com.vsevolodganin.clicktrack.utils.android

import android.Manifest
import android.content.pm.PackageManager
import androidx.appcompat.app.AppCompatActivity
import com.vsevolodganin.clicktrack.testutil.PlatformTest
import com.vsevolodganin.clicktrack.testutil.awaitOnMainLooper
import kotlin.test.assertEquals
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.async
import org.junit.Test
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf

@OptIn(DelicateCoroutinesApi::class, ExperimentalCoroutinesApi::class)
class PermissionsHelperTest : PlatformTest() {
    private val controller = Robolectric.buildActivity(AppCompatActivity::class.java).apply {
        get().setTheme(androidx.appcompat.R.style.Theme_AppCompat)
        create()
    }
    private val activity = controller.get()
    private val helper = PermissionsHelper(activity).also { controller.start().resume() }

    private fun request() = GlobalScope.async(Dispatchers.Unconfined) { helper.requestPermission(Manifest.permission.CAMERA) }

    @Test
    fun `given granted permission when requesting it then it is reported granted without dialog`() {
        shadowOf(activity.application).grantPermissions(Manifest.permission.CAMERA)

        val result = request()

        awaitOnMainLooper { result.isCompleted }
        assertEquals(true, result.getCompleted())
    }

    @Test
    fun `given requested permission when user denies it then it is reported denied`() {
        val result = request()
        val request = shadowOf(activity).lastRequestedPermission

        activity.onRequestPermissionsResult(request.requestCode, request.requestedPermissions, intArrayOf(PackageManager.PERMISSION_DENIED))

        awaitOnMainLooper { result.isCompleted }
        assertEquals(false, result.getCompleted())
    }
}

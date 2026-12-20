package com.vsevolodganin.clicktrack.common

import com.vsevolodganin.clicktrack.di.component.ApplicationScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.toKString
import platform.UIKit.UIDevice
import platform.posix.uname
import platform.posix.utsname

@SingleIn(ApplicationScope::class)
@Inject
actual class DeviceInfo {
    actual val description: String
        get() {
            val device = UIDevice.currentDevice
            return "${device.systemName} ${device.systemVersion}, ${hardwareModel()}"
        }
}

@OptIn(ExperimentalForeignApi::class)
private fun hardwareModel(): String = memScoped {
    val systemInfo = alloc<utsname>()
    uname(systemInfo.ptr)
    systemInfo.machine.toKString()
}

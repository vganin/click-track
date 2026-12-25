package com.vsevolodganin.clicktrack.crash

import com.vsevolodganin.clicktrack.crash.crashlytics.FIRCLSExceptionRecordNSException
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.setUnhandledExceptionHook
import kotlin.native.terminateWithUnhandledException
import kotlinx.cinterop.ExperimentalForeignApi

@OptIn(ExperimentalNativeApi::class, ExperimentalForeignApi::class)
fun reportUnhandledExceptions() {
    setUnhandledExceptionHook { throwable ->
        FIRCLSExceptionRecordNSException(throwable.toNSException())
        terminateWithUnhandledException(throwable)
    }
}

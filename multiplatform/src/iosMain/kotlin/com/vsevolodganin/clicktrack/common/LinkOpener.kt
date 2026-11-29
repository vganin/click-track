package com.vsevolodganin.clicktrack.common

import com.vsevolodganin.clicktrack.di.component.MainControllerScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import platform.Foundation.NSURL.Companion.URLWithString
import platform.UIKit.UIApplication

@SingleIn(MainControllerScope::class)
@Inject
actual class LinkOpener {
    actual fun url(url: String) = open(url)

    actual fun email(email: String) = open("mailto:$email")

    private fun open(url: String) {
        val nsUrl = URLWithString(url) ?: return
        UIApplication.sharedApplication.openURL(nsUrl, options = emptyMap<Any?, Any?>(), completionHandler = null)
    }
}

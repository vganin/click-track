package com.vsevolodganin.clicktrack.utils.uikit

import platform.UIKit.UIApplication
import platform.UIKit.UIViewController

fun topViewController(): UIViewController? {
    var viewController = UIApplication.sharedApplication.keyWindow?.rootViewController ?: return null
    while (true) {
        viewController = viewController.presentedViewController ?: return viewController
    }
}

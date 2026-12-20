package com.vsevolodganin.clicktrack.utils.compose

import androidx.compose.ui.platform.ClipEntry

expect fun plainTextClipEntry(text: String): ClipEntry

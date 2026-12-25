package com.vsevolodganin.clicktrack.utils.decompose

import com.arkivanov.essenty.statekeeper.SerializableContainer
import com.arkivanov.essenty.statekeeper.StateKeeperDispatcher
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.serialization.json.Json
import platform.Foundation.NSBundle
import platform.Foundation.NSCoder
import platform.Foundation.NSError
import platform.Foundation.NSString
import platform.Foundation.containsValueForKey
import platform.Foundation.decodeTopLevelObjectOfClass
import platform.Foundation.encodeObject

fun createStateKeeperDispatcher(savedState: SerializableContainer? = null) = StateKeeperDispatcher(savedState)

fun save(coder: NSCoder, state: SerializableContainer) = save(coder, state, currentBuild())

internal fun save(coder: NSCoder, state: SerializableContainer, build: String) {
    coder.encodeObject(`object` = build, forKey = BUILD_KEY)
    coder.encodeObject(`object` = json.encodeToString(SerializableContainer.serializer(), state), forKey = STATE_KEY)
}

fun restore(coder: NSCoder): SerializableContainer? = restore(coder, currentBuild())

internal fun restore(coder: NSCoder, build: String): SerializableContainer? {
    if (coder.decodeString(BUILD_KEY) != build) return null
    return coder.decodeString(STATE_KEY)?.let {
        try {
            json.decodeFromString(SerializableContainer.serializer(), it)
        } catch (e: Exception) {
            println("Failed to restore state: $e")
            null
        }
    }
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private fun NSCoder.decodeString(key: String): String? {
    if (!containsValueForKey(key)) return null
    return memScoped {
        val error = alloc<ObjCObjectVar<NSError?>>()
        decodeTopLevelObjectOfClass(aClass = NSString, forKey = key, error = error.ptr) as String?
    }
}

private fun currentBuild(): String = NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleVersion") as? String ?: ""

private const val STATE_KEY = "state"
private const val BUILD_KEY = "build"

private val json = Json {
    allowStructuredMapKeys = true
}

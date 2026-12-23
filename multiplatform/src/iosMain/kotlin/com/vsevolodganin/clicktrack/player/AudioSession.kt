package com.vsevolodganin.clicktrack.player

import com.vsevolodganin.clicktrack.di.component.PlayerServiceScope
import com.vsevolodganin.clicktrack.utils.log.Logger
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryOptionMixWithOthers
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.AVAudioSessionInterruptionNotification
import platform.AVFAudio.AVAudioSessionInterruptionTypeBegan
import platform.AVFAudio.AVAudioSessionInterruptionTypeKey
import platform.AVFAudio.AVAudioSessionModeDefault
import platform.AVFAudio.AVAudioSessionRouteChangeNotification
import platform.AVFAudio.AVAudioSessionRouteChangeReasonKey
import platform.AVFAudio.AVAudioSessionRouteChangeReasonOldDeviceUnavailable
import platform.AVFAudio.setActive
import platform.Foundation.NSError
import platform.Foundation.NSLock
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSNumber

@SingleIn(PlayerServiceScope::class)
@Inject
class AudioSession(
    private val logger: Logger,
) {
    enum class User { PLAYER, EXPORT_PREVIEW }

    private val lock = NSLock()
    private val users = mutableSetOf<User>()
    private val session = AVAudioSession.sharedInstance()
    private val playbackFailures = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private var mixWithOthers: Boolean? = null

    suspend fun followMixing(mixWithOthers: Flow<Boolean>) = mixWithOthers.distinctUntilChanged().collect(::configure)

    fun configure(mixWithOthers: Boolean) = withLock {
        this.mixWithOthers = mixWithOthers
        setCategory(mixWithOthers)
    }

    @OptIn(ExperimentalForeignApi::class)
    private fun setCategory(mixWithOthers: Boolean) = logFailure("set category") { error ->
        session.setCategory(
            category = AVAudioSessionCategoryPlayback,
            mode = AVAudioSessionModeDefault,
            options = if (mixWithOthers) AVAudioSessionCategoryOptionMixWithOthers else 0uL,
            error = error,
        )
    }

    @OptIn(ExperimentalForeignApi::class)
    fun activate(user: User) = withLock {
        users += user
        mixWithOthers?.let(::setCategory)
        logFailure("activate") { error -> session.setActive(true, error = error) }
    }

    @OptIn(ExperimentalForeignApi::class)
    fun deactivate(user: User) = withLock {
        if (users.remove(user) && users.isEmpty()) {
            logFailure("deactivate") { error -> session.setActive(false, error = error) }
        }
    }

    private fun withLock(block: () -> Unit) {
        lock.lock()
        try {
            block()
        } finally {
            lock.unlock()
        }
    }

    @OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
    private fun logFailure(action: String, block: (CPointer<ObjCObjectVar<NSError?>>) -> Boolean) = memScoped {
        val error = alloc<ObjCObjectVar<NSError?>>()
        if (!block(error.ptr)) {
            logger.logError(TAG, "Failed to $action: ${error.value?.localizedDescription}")
        }
    }

    fun reportPlaybackFailure() {
        playbackFailures.tryEmit(Unit)
    }

    fun playbackFailures(): Flow<Unit> = playbackFailures

    fun interruptions(): Flow<Unit> = events(
        notificationName = AVAudioSessionInterruptionNotification,
        key = AVAudioSessionInterruptionTypeKey,
        value = AVAudioSessionInterruptionTypeBegan,
    )

    fun outputDisconnections(): Flow<Unit> = events(
        notificationName = AVAudioSessionRouteChangeNotification,
        key = AVAudioSessionRouteChangeReasonKey,
        value = AVAudioSessionRouteChangeReasonOldDeviceUnavailable,
    )

    private fun events(notificationName: String?, key: String?, value: ULong): Flow<Unit> = callbackFlow {
        val notificationCenter = NSNotificationCenter.defaultCenter
        val observer = notificationCenter.addObserverForName(
            name = notificationName,
            `object` = session,
            queue = null,
        ) { notification ->
            val received = notification?.userInfo?.get(key) as? NSNumber
            if (received?.unsignedLongValue == value) {
                trySend(Unit)
            }
        }
        awaitClose { notificationCenter.removeObserver(observer) }
    }

    private companion object {
        const val TAG = "AudioSession"
    }
}

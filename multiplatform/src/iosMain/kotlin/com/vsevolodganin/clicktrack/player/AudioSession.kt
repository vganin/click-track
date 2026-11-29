package com.vsevolodganin.clicktrack.player

import com.vsevolodganin.clicktrack.di.component.PlayerServiceScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryOptionMixWithOthers
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.AVAudioSessionInterruptionNotification
import platform.AVFAudio.AVAudioSessionInterruptionTypeBegan
import platform.AVFAudio.AVAudioSessionInterruptionTypeKey
import platform.AVFAudio.AVAudioSessionModeDefault
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSNumber

@SingleIn(PlayerServiceScope::class)
@Inject
class AudioSession {
    private val session = AVAudioSession.sharedInstance()

    @OptIn(ExperimentalForeignApi::class)
    fun configure(mixWithOthers: Boolean) {
        session.setCategory(
            category = AVAudioSessionCategoryPlayback,
            mode = AVAudioSessionModeDefault,
            options = if (mixWithOthers) AVAudioSessionCategoryOptionMixWithOthers else 0uL,
            error = null,
        )
    }

    fun interruptions(): Flow<Unit> = callbackFlow {
        val notificationCenter = NSNotificationCenter.defaultCenter
        val observer = notificationCenter.addObserverForName(
            name = AVAudioSessionInterruptionNotification,
            `object` = session,
            queue = null,
        ) { notification ->
            val type = notification?.userInfo?.get(AVAudioSessionInterruptionTypeKey) as? NSNumber
            if (type?.unsignedLongValue == AVAudioSessionInterruptionTypeBegan) {
                trySend(Unit)
            }
        }
        awaitClose { notificationCenter.removeObserver(observer) }
    }
}

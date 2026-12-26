package com.vsevolodganin.clicktrack.player

import clicktrack.multiplatform.generated.resources.cue_default_name
import clicktrack.multiplatform.generated.resources.player_service_notification_cue
import clicktrack.multiplatform.generated.resources.player_service_notification_next_cue
import clicktrack.multiplatform.generated.resources.player_service_notification_next_end
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.nextCueIndex
import com.vsevolodganin.clicktrack.utils.MultiplatformRes
import com.vsevolodganin.clicktrack.utils.string
import org.jetbrains.compose.resources.getString

suspend fun ClickTrack.cueName(index: Int): String {
    return cues[index].name?.takeIf(String::isNotBlank) ?: getString(MultiplatformRes.string.cue_default_name, index + 1)
}

suspend fun ClickTrack.cueDescription(index: Int): String {
    val cue = cues.getOrNull(index) ?: return ""
    return getString(
        MultiplatformRes.string.player_service_notification_cue,
        cueName(index),
        (cue.bpm + tempoOffset).value,
        cue.timeSignature.noteCount,
        cue.timeSignature.noteValue,
    )
}

suspend fun ClickTrack.nextCueDescription(index: Int): String {
    val nextCueIndex = nextCueIndex(index) ?: return getString(MultiplatformRes.string.player_service_notification_next_end)
    return getString(MultiplatformRes.string.player_service_notification_next_cue, cueDescription(nextCueIndex))
}

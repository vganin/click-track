package com.vsevolodganin.clicktrack.player

import clicktrack.multiplatform.generated.resources.cue_default_name
import clicktrack.multiplatform.generated.resources.player_service_notification_cue
import clicktrack.multiplatform.generated.resources.player_service_notification_held_next_cue
import clicktrack.multiplatform.generated.resources.player_service_notification_held_next_end
import clicktrack.multiplatform.generated.resources.player_service_notification_next_cue
import clicktrack.multiplatform.generated.resources.player_service_notification_next_end
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.nextCueIndex
import com.vsevolodganin.clicktrack.model.tempoText
import com.vsevolodganin.clicktrack.utils.MultiplatformRes
import com.vsevolodganin.clicktrack.utils.string
import org.jetbrains.compose.resources.getString

suspend fun ClickTrack.cueName(index: Int): String =
    cues[index].name?.takeIf(String::isNotBlank) ?: getString(MultiplatformRes.string.cue_default_name, index + 1)

suspend fun ClickTrack.cueDescription(index: Int): String {
    val cue = cues.getOrNull(index) ?: return ""
    return getString(
        MultiplatformRes.string.player_service_notification_cue,
        cueName(index),
        cue.tempoText(tempoOffset),
        cue.timeSignature.noteCount,
        cue.timeSignature.noteValue,
    )
}

suspend fun ClickTrack.nextCueLabel(index: Int, isHeld: Boolean): String {
    val strings = MultiplatformRes.string
    val nextIndex = nextCueIndex(index)
        ?: return getString(
            if (isHeld) strings.player_service_notification_held_next_end else strings.player_service_notification_next_end,
        )
    return getString(
        if (isHeld) strings.player_service_notification_held_next_cue else strings.player_service_notification_next_cue,
        cueDescription(nextIndex),
    )
}

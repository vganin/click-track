package com.vsevolodganin.clicktrack.player

import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.SessionCommand

val SLOWER_COMMAND = SessionCommand("slower", Bundle.EMPTY)
val FASTER_COMMAND = SessionCommand("faster", Bundle.EMPTY)

fun PlayingNowNotificationContent.mediaButtons(showsPlayer: Boolean): List<CommandButton> = actions.mapNotNull { action ->
    when (action.type) {
        PlayingNowAction.SLOWER -> action.takeIf { showsPlayer }?.tempoButton(SLOWER_COMMAND, CommandButton.SLOT_BACK)
        PlayingNowAction.FASTER -> action.takeIf { showsPlayer }?.tempoButton(FASTER_COMMAND, CommandButton.SLOT_FORWARD)
        PlayingNowAction.STOP -> action.stopButton()
        PlayingNowAction.PREVIOUS_CUE, PlayingNowAction.NEXT_CUE, PlayingNowAction.PAUSE, PlayingNowAction.RESUME -> null
    }
}

@OptIn(UnstableApi::class)
private fun PlayingNowNotificationContent.Action.tempoButton(command: SessionCommand, slot: Int): CommandButton {
    return CommandButton.Builder(CommandButton.ICON_UNDEFINED)
        .setCustomIconResId(type.icon)
        .setSessionCommand(command)
        .setDisplayName(label)
        .setSlots(slot)
        .build()
}

private fun PlayingNowNotificationContent.Action.stopButton(): CommandButton {
    return CommandButton.Builder(CommandButton.ICON_STOP)
        .setPlayerCommand(Player.COMMAND_STOP)
        .setDisplayName(label)
        .build()
}

package com.vsevolodganin.clicktrack.player

import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.SessionCommand

val SLOWER_COMMAND = SessionCommand("slower", Bundle.EMPTY)
val FASTER_COMMAND = SessionCommand("faster", Bundle.EMPTY)

fun PlayingNowNotificationContent.mediaButtons(showsPlayer: Boolean): List<CommandButton> = buttons.mapNotNull { button ->
    when (button.action) {
        PlayingNowAction.SLOWER -> button.takeIf { showsPlayer }?.toTempoButton(SLOWER_COMMAND, CommandButton.SLOT_BACK)
        PlayingNowAction.FASTER -> button.takeIf { showsPlayer }?.toTempoButton(FASTER_COMMAND, CommandButton.SLOT_FORWARD)
        PlayingNowAction.STOP -> button.toStopButton()
        PlayingNowAction.PREVIOUS_CUE, PlayingNowAction.NEXT_CUE, PlayingNowAction.PAUSE, PlayingNowAction.RESUME -> null
    }
}

@OptIn(UnstableApi::class)
private fun PlayingNowButton.toTempoButton(command: SessionCommand, slot: Int): CommandButton {
    return CommandButton.Builder(CommandButton.ICON_UNDEFINED)
        .setCustomIconResId(action.icon)
        .setSessionCommand(command)
        .setDisplayName(label)
        .setSlots(slot)
        .build()
}

private fun PlayingNowButton.toStopButton(): CommandButton {
    return CommandButton.Builder(CommandButton.ICON_STOP)
        .setPlayerCommand(Player.COMMAND_STOP)
        .setDisplayName(label)
        .build()
}

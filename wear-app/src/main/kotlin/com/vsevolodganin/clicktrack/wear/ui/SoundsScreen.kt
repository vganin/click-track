package com.vsevolodganin.clicktrack.wear.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.RadioButton
import androidx.wear.compose.material3.Text
import com.vsevolodganin.clicktrack.model.BuiltinClickSounds
import com.vsevolodganin.clicktrack.model.ClickSoundsId
import com.vsevolodganin.clicktrack.multiplatform.R as SharedR
import com.vsevolodganin.clicktrack.ui.piece.soundsName
import com.vsevolodganin.clicktrack.wear.R

@Composable
fun SoundsScreen(
    selectedId: ClickSoundsId,
    isPlaying: Boolean,
    canListen: Boolean,
    onSelect: (ClickSoundsId) -> Unit,
    onListenToggle: () -> Unit,
) {
    val ids = BuiltinClickSounds.entries.map(ClickSoundsId::Builtin)
    EditList(title = stringResource(R.string.wear_click_sound)) {
        items(ids.size) { index ->
            RadioButton(
                selected = ids[index] == selectedId,
                onSelect = { onSelect(ids[index]) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(soundsName(ids[index])) },
            )
        }
        item {
            Button(
                onClick = onListenToggle,
                modifier = Modifier.fillMaxWidth(),
                enabled = canListen || isPlaying,
                icon = {
                    val icon = if (isPlaying) SharedR.drawable.ic_notification_stop else SharedR.drawable.ic_notification_play
                    Icon(painterResource(icon), contentDescription = null)
                },
                label = { Text(stringResource(if (isPlaying) R.string.wear_stop else R.string.wear_listen)) },
            )
        }
    }
}

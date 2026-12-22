package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.runtime.Composable
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.sound_library_user_sounds
import com.vsevolodganin.clicktrack.model.ClickSoundsId
import org.jetbrains.compose.resources.stringResource

@Composable
fun soundsName(id: ClickSoundsId): String = when (id) {
    is ClickSoundsId.Builtin -> stringResource(id.value.nameResource)
    is ClickSoundsId.Database -> stringResource(Res.string.sound_library_user_sounds, id.value.toInt())
}

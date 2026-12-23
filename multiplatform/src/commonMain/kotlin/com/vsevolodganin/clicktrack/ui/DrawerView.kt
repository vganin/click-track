package com.vsevolodganin.clicktrack.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material3.DrawerDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.app_name
import clicktrack.multiplatform.generated.resources.drawer_about
import clicktrack.multiplatform.generated.resources.drawer_exports
import clicktrack.multiplatform.generated.resources.drawer_exports_none
import clicktrack.multiplatform.generated.resources.drawer_metronome
import clicktrack.multiplatform.generated.resources.drawer_metronome_value
import clicktrack.multiplatform.generated.resources.drawer_polyrhythms
import clicktrack.multiplatform.generated.resources.drawer_polyrhythms_value
import clicktrack.multiplatform.generated.resources.drawer_settings
import clicktrack.multiplatform.generated.resources.drawer_sound_library
import clicktrack.multiplatform.generated.resources.drawer_training
import clicktrack.multiplatform.generated.resources.metronome
import clicktrack.multiplatform.generated.resources.polyrhythm
import com.vsevolodganin.clicktrack.drawer.DrawerMessage
import com.vsevolodganin.clicktrack.drawer.DrawerState
import com.vsevolodganin.clicktrack.drawer.DrawerViewModel
import com.vsevolodganin.clicktrack.model.BuiltinClickSounds
import com.vsevolodganin.clicktrack.model.ClickSoundsId
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythm
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.ui.piece.LogoTile
import com.vsevolodganin.clicktrack.ui.piece.soundsName
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import com.vsevolodganin.clicktrack.ui.theme.controlContainer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun DrawerView(viewModel: DrawerViewModel) {
    val topInset = DrawerDefaults.windowInsets.only(WindowInsetsSides.Top)
    ModalDrawerSheet(
        modifier = Modifier.widthIn(max = 320.dp),
        windowInsets = DrawerDefaults.windowInsets.exclude(topInset),
    ) {
        val state by viewModel.state.collectAsState()

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsTopHeight(topInset)
                .consumeWindowInsets(topInset)
                .background(
                    if (isSystemInDarkTheme()) {
                        Color.Transparent
                    } else {
                        Color.Black.copy(alpha = 0.25f)
                    },
                ),
        )

        BoxWithConstraints {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .padding(horizontal = 8.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Header()

                    DrawerButton(
                        icon = painterResource(Res.drawable.metronome),
                        label = stringResource(Res.string.drawer_metronome),
                        value = state.metronomeBpm?.let { stringResource(Res.string.drawer_metronome_value, it.value) },
                        isSelected = state.selectedItem == DrawerState.SelectedItem.METRONOME,
                        action = viewModel::navigateToMetronome,
                    )

                    DrawerButton(
                        icon = rememberVectorPainter(Icons.Filled.SignalCellularAlt),
                        label = stringResource(Res.string.drawer_training),
                        isSelected = state.selectedItem == DrawerState.SelectedItem.TRAINING,
                        action = viewModel::navigateToTraining,
                    )

                    DrawerButton(
                        icon = painterResource(Res.drawable.polyrhythm),
                        label = stringResource(Res.string.drawer_polyrhythms),
                        value = state.polyrhythm?.let { stringResource(Res.string.drawer_polyrhythms_value, it.layer1, it.layer2) },
                        isSelected = state.selectedItem == DrawerState.SelectedItem.POLYRHYTHMS,
                        action = viewModel::navigateToPolyrhythms,
                    )

                    DrawerButton(
                        icon = rememberVectorPainter(Icons.Filled.MusicNote),
                        label = stringResource(Res.string.drawer_sound_library),
                        value = state.soundsId?.let { soundsName(it) },
                        isSelected = state.selectedItem == DrawerState.SelectedItem.SOUND_LIBRARY,
                        action = viewModel::navigateToSoundLibrary,
                    )

                    DrawerButton(
                        icon = rememberVectorPainter(Icons.Filled.Folder),
                        label = stringResource(Res.string.drawer_exports),
                        value = stringResource(Res.string.drawer_exports_none).takeIf { state.hasExports == false },
                        isSelected = false,
                        action = viewModel::openExports,
                        opensAnotherApp = state.hasExports != false,
                    )
                }

                Column(
                    modifier = Modifier.padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    DrawerButton(
                        icon = rememberVectorPainter(Icons.Filled.Settings),
                        label = stringResource(Res.string.drawer_settings),
                        isSelected = state.selectedItem == DrawerState.SelectedItem.SETTINGS,
                        action = viewModel::navigateToSettings,
                    )

                    DrawerButton(
                        icon = rememberVectorPainter(Icons.Filled.Info),
                        label = stringResource(Res.string.drawer_about),
                        isSelected = state.selectedItem == DrawerState.SelectedItem.ABOUT,
                        action = viewModel::navigateToAbout,
                    )
                }
            }
        }
    }
}

@Composable
private fun Header() {
    Row(
        modifier = Modifier.padding(start = 12.dp, top = 4.dp, end = 12.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LogoTile()
        Text(text = stringResource(Res.string.app_name), style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun DrawerButton(
    icon: Painter,
    label: String,
    isSelected: Boolean,
    action: () -> Unit,
    modifier: Modifier = Modifier,
    value: String? = null,
    opensAnotherApp: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        selected = isSelected,
        onClick = action,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = if (isSelected) colors.controlContainer else Color.Transparent,
        contentColor = colors.onSurface,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 52.dp)
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painter = icon, contentDescription = null, modifier = Modifier.size(24.dp))
            Text(
                text = label,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (value != null) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (opensAnotherApp) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Preview
@Composable
fun DrawerPreview() = DrawerPreview(hasExports = true)

@Preview
@Composable
fun DrawerWithoutExportsPreview() = DrawerPreview(hasExports = false)

@Composable
private fun DrawerPreview(hasExports: Boolean) = ClickTrackTheme {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box {
            DrawerView(
                viewModel = object : DrawerViewModel {
                    override val state: StateFlow<DrawerState> = MutableStateFlow(
                        DrawerState(
                            isOpened = true,
                            selectedItem = null,
                            metronomeBpm = 90.bpm,
                            polyrhythm = TwoLayerPolyrhythm(bpm = 120.bpm, layer1 = 3, layer2 = 2),
                            soundsId = ClickSoundsId.Builtin(BuiltinClickSounds.BEEP),
                            hasExports = hasExports,
                        ),
                    )
                    override val messages: Flow<DrawerMessage> = emptyFlow()

                    override fun openDrawer() = Unit

                    override fun closeDrawer() = Unit

                    override fun navigateToMetronome() = Unit

                    override fun navigateToTraining() = Unit

                    override fun navigateToPolyrhythms() = Unit

                    override fun navigateToSoundLibrary() = Unit

                    override fun openExports() = Unit

                    override fun navigateToSettings() = Unit

                    override fun navigateToAbout() = Unit
                },
            )
        }
    }
}

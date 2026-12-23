package com.vsevolodganin.clicktrack.ui.screen

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.about_developed_by
import clicktrack.multiplatform.generated.resources.about_developer_name
import clicktrack.multiplatform.generated.resources.about_email
import clicktrack.multiplatform.generated.resources.about_logo_by
import clicktrack.multiplatform.generated.resources.about_logo_link
import clicktrack.multiplatform.generated.resources.about_photo
import clicktrack.multiplatform.generated.resources.about_privacy_policy
import clicktrack.multiplatform.generated.resources.about_privacy_policy_link
import clicktrack.multiplatform.generated.resources.about_screen_title
import clicktrack.multiplatform.generated.resources.about_source_code
import clicktrack.multiplatform.generated.resources.about_source_code_link
import clicktrack.multiplatform.generated.resources.about_version
import clicktrack.multiplatform.generated.resources.about_website
import clicktrack.multiplatform.generated.resources.about_x
import clicktrack.multiplatform.generated.resources.myself
import clicktrack.multiplatform.generated.resources.x
import com.vsevolodganin.clicktrack.about.AboutState
import com.vsevolodganin.clicktrack.about.AboutViewModel
import com.vsevolodganin.clicktrack.ui.piece.DarkTopAppBarWithBack
import com.vsevolodganin.clicktrack.ui.piece.LogoTile
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import com.vsevolodganin.clicktrack.ui.theme.controlContainer
import com.vsevolodganin.clicktrack.utils.compose.isSystemInLandscape
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun AboutScreenView(viewModel: AboutViewModel, modifier: Modifier = Modifier) {
    Scaffold(
        topBar = {
            DarkTopAppBarWithBack(
                onBackClick = viewModel::onBackClick,
                title = { Text(stringResource(Res.string.about_screen_title)) },
            )
        },
        modifier = modifier,
    ) { paddingValues ->
        Content(
            viewModel = viewModel,
            modifier = Modifier.padding(paddingValues),
        )
    }
}

@Composable
private fun Content(viewModel: AboutViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.state.collectAsState()

    if (isSystemInLandscape()) {
        Row(modifier = modifier.fillMaxSize()) {
            Photo(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            ScrollableColumn(modifier = Modifier.weight(1f)) {
                Details(
                    viewModel = viewModel,
                    state = state,
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    } else {
        ScrollableColumn(modifier = modifier) {
            Photo(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp),
            )
            Details(
                viewModel = viewModel,
                state = state,
                contentPadding = PaddingValues(start = 16.dp, top = 20.dp, end = 16.dp, bottom = 24.dp),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ScrollableColumn(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .fillMaxWidth()
                .heightIn(min = maxHeight)
                .height(IntrinsicSize.Max),
            content = content,
        )
    }
}

@Composable
private fun Photo(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(Res.drawable.myself),
        contentDescription = stringResource(Res.string.about_photo),
        alignment = Alignment.TopEnd,
        contentScale = ContentScale.Crop,
        modifier = modifier,
    )
}

@Composable
private fun Details(viewModel: AboutViewModel, state: AboutState, contentPadding: PaddingValues, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column {
            Text(
                text = stringResource(Res.string.about_developed_by),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(Res.string.about_developer_name),
                style = MaterialTheme.typography.headlineMedium,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ContactButton(
                icon = rememberVectorPainter(Icons.Default.Public),
                label = stringResource(Res.string.about_website),
                onClick = viewModel::onHomeClick,
                modifier = Modifier.weight(1f),
            )
            ContactButton(
                icon = painterResource(Res.drawable.x),
                label = stringResource(Res.string.about_x),
                onClick = viewModel::onTwitterClick,
                modifier = Modifier.weight(1f),
            )
            ContactButton(
                icon = rememberVectorPainter(Icons.Default.Email),
                label = stringResource(Res.string.about_email),
                onClick = viewModel::onEmailClick,
                modifier = Modifier.weight(1f),
            )
        }
        LinkCard(
            icon = { LogoTile() },
            title = stringResource(Res.string.about_logo_by),
            description = stringResource(Res.string.about_logo_link),
            onClick = viewModel::onArtstationClick,
        )
        LinkCard(
            icon = { LinkIcon(Icons.Default.Code) },
            title = stringResource(Res.string.about_source_code),
            description = stringResource(Res.string.about_source_code_link),
            onClick = viewModel::onProjectLinkClick,
        )
        LinkCard(
            icon = { LinkIcon(Icons.Default.PrivacyTip) },
            title = stringResource(Res.string.about_privacy_policy),
            description = stringResource(Res.string.about_privacy_policy_link),
            onClick = viewModel::onPrivacyPolicyClick,
        )
        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = stringResource(Res.string.about_version, state.displayVersion),
            modifier = Modifier.align(Alignment.CenterHorizontally),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ContactButton(icon: Painter, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        contentPadding = PaddingValues(horizontal = 8.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.controlContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Icon(painter = icon, contentDescription = null, modifier = Modifier.size(20.dp))
        Text(
            text = label,
            modifier = Modifier.padding(start = 6.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun LinkCard(icon: @Composable () -> Unit, title: String, description: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icon()
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun LinkIcon(imageVector: ImageVector) {
    Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
        Icon(imageVector = imageVector, contentDescription = null, modifier = Modifier.size(26.dp))
    }
}

@Preview
@Composable
fun AboutScreenPreview() = ClickTrackTheme {
    AboutScreenView(
        viewModel = object : AboutViewModel {
            override val state: StateFlow<AboutState> = MutableStateFlow(
                AboutState(
                    displayVersion = "6.6.6",
                ),
            )

            override fun onBackClick() = Unit

            override fun onHomeClick() = Unit

            override fun onTwitterClick() = Unit

            override fun onEmailClick() = Unit

            override fun onArtstationClick() = Unit

            override fun onProjectLinkClick() = Unit

            override fun onPrivacyPolicyClick() = Unit
        },
    )
}

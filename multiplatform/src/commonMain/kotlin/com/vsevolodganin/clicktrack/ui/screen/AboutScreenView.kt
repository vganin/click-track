package com.vsevolodganin.clicktrack.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.about_back
import clicktrack.multiplatform.generated.resources.about_copy_version
import clicktrack.multiplatform.generated.resources.about_developer_name
import clicktrack.multiplatform.generated.resources.about_developer_role
import clicktrack.multiplatform.generated.resources.about_email
import clicktrack.multiplatform.generated.resources.about_feedback
import clicktrack.multiplatform.generated.resources.about_feedback_description
import clicktrack.multiplatform.generated.resources.about_footer
import clicktrack.multiplatform.generated.resources.about_logo_developer_name
import clicktrack.multiplatform.generated.resources.about_logo_role
import clicktrack.multiplatform.generated.resources.about_rate
import clicktrack.multiplatform.generated.resources.about_rate_description
import clicktrack.multiplatform.generated.resources.about_section_made_by
import clicktrack.multiplatform.generated.resources.about_section_open_source
import clicktrack.multiplatform.generated.resources.about_source_code
import clicktrack.multiplatform.generated.resources.about_source_code_description
import clicktrack.multiplatform.generated.resources.about_tagline
import clicktrack.multiplatform.generated.resources.about_version
import clicktrack.multiplatform.generated.resources.about_version_copied
import clicktrack.multiplatform.generated.resources.about_website
import clicktrack.multiplatform.generated.resources.logo_mark
import clicktrack.multiplatform.generated.resources.myself
import com.vsevolodganin.clicktrack.about.AboutState
import com.vsevolodganin.clicktrack.about.AboutViewModel
import com.vsevolodganin.clicktrack.ui.piece.BrandGlowSubtext
import com.vsevolodganin.clicktrack.ui.piece.BrandGlowText
import com.vsevolodganin.clicktrack.ui.piece.brandGlow
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import com.vsevolodganin.clicktrack.utils.compose.isSystemInLandscape
import com.vsevolodganin.clicktrack.utils.compose.plainTextClipEntry
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun AboutScreenView(viewModel: AboutViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.state.collectAsState()

    Surface(color = MaterialTheme.colorScheme.background, modifier = modifier.fillMaxSize()) {
        if (isSystemInLandscape()) {
            Row(modifier = Modifier.fillMaxSize()) {
                Hero(
                    state = state,
                    onBackClick = viewModel::onBackClick,
                    modifier = Modifier
                        .width(320.dp)
                        .fillMaxHeight(),
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.End))
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                ) {
                    Sections(viewModel)
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                Hero(
                    state = state,
                    onBackClick = viewModel::onBackClick,
                    modifier = Modifier.fillMaxWidth(),
                )
                Column(
                    modifier = Modifier
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                        .padding(horizontal = 16.dp, vertical = 24.dp),
                ) {
                    Sections(viewModel)
                }
            }
        }
    }
}

@Composable
private fun Hero(state: AboutState, onBackClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .brandGlow()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Start)),
    ) {
        IconButton(onClick = onBackClick, modifier = Modifier.padding(4.dp)) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(Res.string.about_back),
                tint = BrandGlowText,
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(start = 24.dp, end = 24.dp, top = 64.dp, bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                painter = painterResource(Res.drawable.logo_mark),
                contentDescription = null,
                modifier = Modifier.size(width = 74.dp, height = 112.dp),
            )
            Text(
                text = APP_NAME,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Medium,
                color = BrandGlowText,
                modifier = Modifier.padding(top = 16.dp),
            )
            Text(
                text = stringResource(Res.string.about_tagline),
                style = MaterialTheme.typography.bodyMedium,
                color = BrandGlowSubtext,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp),
            )
            VersionChip(version = state.displayVersion, modifier = Modifier.padding(top = 16.dp))
        }
    }
}

@Composable
private fun VersionChip(version: String, modifier: Modifier = Modifier) {
    val clipboard = LocalClipboard.current
    val coroutineScope = rememberCoroutineScope()
    var copied by remember { mutableStateOf(false) }
    val copyDescription = stringResource(Res.string.about_copy_version)

    LaunchedEffect(copied) {
        if (copied) {
            delay(COPIED_LABEL_DURATION_MILLIS)
            copied = false
        }
    }

    Surface(
        onClick = {
            coroutineScope.launch { clipboard.setClipEntry(plainTextClipEntry(version)) }
            copied = true
        },
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.08f),
        contentColor = BrandGlowText,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        modifier = modifier
            .heightIn(min = 40.dp)
            .semantics { contentDescription = copyDescription },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = if (copied) stringResource(Res.string.about_version_copied) else stringResource(Res.string.about_version, version),
                style = MaterialTheme.typography.labelLarge,
            )
            Icon(imageVector = Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun Sections(viewModel: AboutViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
        Card {
            LinkRow(
                icon = Icons.Outlined.StarOutline,
                title = stringResource(Res.string.about_rate),
                description = stringResource(Res.string.about_rate_description),
                onClick = viewModel::onRateClick,
            )
            RowDivider()
            LinkRow(
                icon = Icons.Outlined.ChatBubbleOutline,
                title = stringResource(Res.string.about_feedback),
                description = stringResource(Res.string.about_feedback_description),
                onClick = viewModel::onFeedbackClick,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionLabel(stringResource(Res.string.about_section_made_by))
            PersonCard(
                name = stringResource(Res.string.about_developer_name),
                role = stringResource(Res.string.about_developer_role),
                avatar = {
                    Image(
                        painter = painterResource(Res.drawable.myself),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                },
            ) {
                LinkChip(icon = Icons.Outlined.Public, label = stringResource(Res.string.about_website), onClick = viewModel::onHomeClick)
                LinkChip(icon = XLogo, label = X_NAME, onClick = viewModel::onTwitterClick)
                LinkChip(icon = Icons.Outlined.Email, label = stringResource(Res.string.about_email), onClick = viewModel::onEmailClick)
            }
            PersonCard(
                name = stringResource(Res.string.about_logo_developer_name),
                role = stringResource(Res.string.about_logo_role),
                avatar = {
                    Box(modifier = Modifier.fillMaxSize().brandGlow(), contentAlignment = Alignment.Center) {
                        Image(
                            painter = painterResource(Res.drawable.logo_mark),
                            contentDescription = null,
                            modifier = Modifier.size(width = 23.dp, height = 35.dp),
                        )
                    }
                },
            ) {
                LinkChip(icon = Icons.Outlined.Brush, label = ARTSTATION_NAME, onClick = viewModel::onArtstationClick)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionLabel(stringResource(Res.string.about_section_open_source))
            Card {
                LinkRow(
                    icon = Icons.Outlined.Code,
                    title = stringResource(Res.string.about_source_code),
                    description = stringResource(Res.string.about_source_code_description),
                    onClick = viewModel::onProjectLinkClick,
                    tonal = false,
                    external = true,
                )
            }
        }

        Text(
            text = stringResource(Res.string.about_footer),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.2.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .padding(horizontal = 4.dp)
            .semantics { heading() },
    )
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column { content() }
    }
}

@Composable
private fun RowDivider() {
    HorizontalDivider(modifier = Modifier.padding(start = 72.dp), color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun LinkRow(
    icon: ImageVector,
    title: String,
    description: String,
    onClick: () -> Unit,
    tonal: Boolean = true,
    external: Boolean = false,
) {
    Surface(onClick = onClick, color = Color.Transparent, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .heightIn(min = 64.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        color = if (tonal) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (tonal) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = if (external) Icons.AutoMirrored.Outlined.OpenInNew else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PersonCard(name: String, role: String, avatar: @Composable () -> Unit, links: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(modifier = Modifier.size(56.dp).clip(CircleShape)) { avatar() }
                Column {
                    Text(text = name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = role,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                links()
            }
        }
    }
}

@Composable
private fun LinkChip(icon: ImageVector, label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = Modifier.heightIn(min = 44.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(text = label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

private val XLogo: ImageVector by lazy {
    ImageVector.Builder(name = "XLogo", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .path(fill = SolidColor(Color.Black)) {
            moveTo(17.8f, 3f)
            horizontalLineTo(20.9f)
            lineTo(14.1f, 10.7f)
            lineTo(22f, 21f)
            horizontalLineTo(15.8f)
            lineTo(10.9f, 14.6f)
            lineTo(5.3f, 21f)
            horizontalLineTo(2.2f)
            lineTo(9.5f, 12.7f)
            lineTo(2f, 3f)
            horizontalLineTo(8.4f)
            lineTo(12.8f, 8.8f)
            close()
            moveTo(16.7f, 19.2f)
            horizontalLineTo(18.4f)
            lineTo(7.4f, 4.7f)
            horizontalLineTo(5.6f)
            close()
        }
        .build()
}

private const val APP_NAME = "Click Track"
private const val X_NAME = "X"
private const val ARTSTATION_NAME = "ArtStation"
private const val COPIED_LABEL_DURATION_MILLIS = 2000L

@Preview
@Composable
fun AboutScreenPreview() = ClickTrackTheme {
    AboutScreenView(
        viewModel = object : AboutViewModel {
            override val state: StateFlow<AboutState> = MutableStateFlow(AboutState(displayVersion = "6.6.6"))

            override fun onBackClick() = Unit

            override fun onRateClick() = Unit

            override fun onFeedbackClick() = Unit

            override fun onHomeClick() = Unit

            override fun onTwitterClick() = Unit

            override fun onEmailClick() = Unit

            override fun onArtstationClick() = Unit

            override fun onProjectLinkClick() = Unit
        },
    )
}

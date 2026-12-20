package com.vsevolodganin.clicktrack.ui.piece.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.logo_mark
import clicktrack.multiplatform.generated.resources.settings_logo_description
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun SettingsHeader(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 132.dp)
            .clip(RoundedCornerShape(24.dp))
            .drawBehind {
                drawRect(
                    Brush.radialGradient(
                        colorStops = arrayOf(0f to GlowCenter, 0.45f to GlowMiddle, 1f to GlowEdge),
                        center = Offset(size.width / 2, size.height * 1.05f),
                        radius = size.width * 0.75f,
                    ),
                )
            }
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Image(
            painter = painterResource(Res.drawable.logo_mark),
            contentDescription = stringResource(Res.string.settings_logo_description),
            modifier = Modifier.size(width = 52.dp, height = 80.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = HeaderText,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = HeaderSubtext,
            )
        }
    }
}

private val GlowCenter = Color(0xFF5A1210)
private val GlowMiddle = Color(0xFF1E0808)
private val GlowEdge = Color(0xFF060404)
private val HeaderText = Color(0xFFEFEEEE)
private val HeaderSubtext = Color(0xFFC9C2C2)

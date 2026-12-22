package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.logo
import org.jetbrains.compose.resources.painterResource

@Composable
fun LogoTile(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(40.dp)
            .background(color = Color(0xFF1E0808), shape = RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Image(painter = painterResource(Res.drawable.logo), contentDescription = null, modifier = Modifier.size(30.dp))
    }
}

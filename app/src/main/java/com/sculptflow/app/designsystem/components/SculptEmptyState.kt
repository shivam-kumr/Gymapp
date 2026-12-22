package com.sculptflow.app.designsystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sculptflow.app.designsystem.theme.LocalSplitAccent
import com.sculptflow.app.designsystem.theme.SculptShapes

/**
 * The one empty state used everywhere (Progress, Library search, Perks, muscle details), so a
 * screen with nothing in it yet still looks designed and always says what to do next.
 * The "illustration" is a small drawn emblem: concentric accent rings, an orbiting dot and the
 * screen's own icon, tinted with the active split colour.
 */
@Composable
fun SculptEmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    compact: Boolean = false
) {
    val accent = LocalSplitAccent.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = if (compact) 12.dp else 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val emblemSize = if (compact) 72.dp else 104.dp
        Box(modifier = Modifier.size(emblemSize), contentAlignment = Alignment.Center) {
            val ring = accent.primary
            Canvas(modifier = Modifier.size(emblemSize)) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val r = size.minDimension / 2f
                drawCircle(color = accent.softContainer, radius = r * 0.78f, center = c)
                drawCircle(
                    color = ring.copy(alpha = 0.22f),
                    radius = r * 0.94f,
                    center = c,
                    style = Stroke(width = 1.5.dp.toPx())
                )
                drawCircle(
                    color = ring.copy(alpha = 0.10f),
                    radius = r * 0.6f,
                    center = c,
                    style = Stroke(width = 1.dp.toPx())
                )
                drawCircle(
                    color = ring,
                    radius = 3.5.dp.toPx(),
                    center = Offset(c.x + r * 0.66f, c.y - r * 0.66f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.9f),
                    radius = 1.6.dp.toPx(),
                    center = Offset(c.x + r * 0.66f, c.y - r * 0.66f)
                )
            }
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent.onSoftContainer,
                modifier = Modifier.size(if (compact) 26.dp else 36.dp)
            )
        }
        Text(
            text = title,
            style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Button(
                onClick = onAction,
                shape = SculptShapes.PillRadius,
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent.primary,
                    contentColor = accent.onPrimary
                ),
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                Text(text = actionLabel, fontWeight = FontWeight.Bold)
            }
        }
    }
}

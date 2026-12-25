package com.sculptflow.app.presentation.components

import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.rounded.Close
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sculptflow.app.designsystem.theme.LocalDarkTheme
import com.sculptflow.app.designsystem.theme.SculptPalette
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.domain.model.CycleDayNote

/**
 * A soft, non-prescriptive note for a likely harder day. It never says she is weaker and never
 * changes a target by itself: only a Hard rating does that. Shown only inside the app.
 */
@Composable
fun CycleDayNoteCard(
    note: CycleDayNote,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    /** Shows a small X at the top right; the screen remembers that she closed it. */
    onDismiss: (() -> Unit)? = null
) {
    val darkTheme = LocalDarkTheme.current
    val tint = SculptPalette.GluteRose
    Surface(
        shape = if (compact) SculptShapes.PillRadius else SculptShapes.RowRadius,
        color = tint.copy(alpha = if (darkTheme) 0.16f else 0.09f),
        modifier = modifier.fillMaxWidth()
    ) {
        if (compact) {
            Row(
                modifier = Modifier.padding(start = 14.dp, end = if (onDismiss != null) 2.dp else 14.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Spa, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${note.title} · targets can flex",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 4.dp)
                )
                if (onDismiss != null) CloseNoteButton(onDismiss)
            }
        } else {
            Row(
                modifier = Modifier.padding(
                    start = 16.dp,
                    end = if (onDismiss != null) 4.dp else 16.dp,
                    top = if (onDismiss != null) 4.dp else 14.dp,
                    bottom = 14.dp
                ),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    Icons.Rounded.Spa,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier
                        .padding(top = if (onDismiss != null) 12.dp else 0.dp)
                        .size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = if (onDismiss != null) 10.dp else 0.dp)
                ) {
                    Text(
                        text = note.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = note.message,
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (onDismiss != null) CloseNoteButton(onDismiss)
            }
        }
    }
}

/** A small X with a full-size touch target. */
@Composable
private fun CloseNoteButton(onDismiss: () -> Unit) {
    IconButton(onClick = onDismiss, modifier = Modifier.size(40.dp)) {
        Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = "Close this note",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}

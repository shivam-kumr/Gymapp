package com.sculptflow.app.presentation.components

import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sculptflow.app.R
import com.sculptflow.app.data.local.PROFILE_AVATAR_PREFIX
import com.sculptflow.app.data.local.PROFILE_PHOTO
import com.sculptflow.app.designsystem.theme.LocalSplitAccent
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.app.designsystem.theme.SculptText
import com.sculptflow.app.platform.ProfilePhotoStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The avatars she can pick, all drawn for dishé in its colours. Ids are saved, so never rename one. */
enum class ProfileAvatar(val id: String, val label: String, @DrawableRes val drawable: Int) {
    BUNNY("bunny", "Bunny with a dumbbell", R.drawable.avatar_bunny),
    LAWYER("lawyer", "Lawyer with her gym bag", R.drawable.avatar_lawyer),
    PEACH("peach", "Peach with a water bottle", R.drawable.avatar_peach),
    PANDA("panda", "Panda stretching", R.drawable.avatar_panda),
    CAT("cat", "Cat with a kettlebell", R.drawable.avatar_cat),
    LAWYER_LIFTS("lawyer_lifts", "Curly-haired lawyer with a dumbbell", R.drawable.avatar_lawyer_lifts),
    BEAR("bear", "Bear lifting a barbell", R.drawable.avatar_bear),
    PENGUIN("penguin", "Penguin with a towel", R.drawable.avatar_penguin),
    PUP("pup", "Pup with headphones", R.drawable.avatar_pup),
    DUCK("duck", "Duck with a yoga mat", R.drawable.avatar_duck);

    companion object {
        fun fromPicture(picture: String?): ProfileAvatar? =
            picture?.takeIf { it.startsWith(PROFILE_AVATAR_PREFIX) }
                ?.removePrefix(PROFILE_AVATAR_PREFIX)
                ?.let { id -> entries.firstOrNull { it.id == id } }
    }
}

/**
 * Her profile picture in a circle: her photo, the avatar she picked, or a plain person icon.
 * [photoStamp] changes with the photo, so a new one is read again.
 */
@Composable
fun ProfilePictureImage(picture: String?, photoStamp: Long, size: Dp, modifier: Modifier = Modifier) {
    val accent = LocalSplitAccent.current
    val context = LocalContext.current
    val avatar = ProfileAvatar.fromPicture(picture)
    val photo by produceState<ImageBitmap?>(initialValue = null, picture, photoStamp) {
        value = if (picture == PROFILE_PHOTO) {
            withContext(Dispatchers.IO) {
                runCatching { BitmapFactory.decodeFile(ProfilePhotoStore.file(context).path)?.asImageBitmap() }.getOrNull()
            }
        } else {
            null
        }
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(accent.softContainer),
        contentAlignment = Alignment.Center
    ) {
        val shown = photo
        when {
            shown != null -> Image(
                bitmap = shown,
                contentDescription = "Your photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            avatar != null -> Image(
                painter = painterResource(avatar.drawable),
                contentDescription = avatar.label,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            else -> Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = null,
                tint = accent.text,
                modifier = Modifier.size(size / 2)
            )
        }
    }
}

/** Upload her own photo, or pick one of the drawn avatars. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfilePictureSheet(
    picture: String?,
    photoStamp: Long,
    onUploadPhoto: () -> Unit,
    onChooseAvatar: (ProfileAvatar) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    val accent = LocalSplitAccent.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val chosen = ProfileAvatar.fromPicture(picture)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.statusBarsPadding(),
        shape = SculptShapes.SheetRadius,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(text = "Profile picture", style = SculptText.SheetTitle, color = MaterialTheme.colorScheme.onSurface)
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                ProfilePictureImage(picture = picture, photoStamp = photoStamp, size = 96.dp)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(SculptShapes.PillRadius)
                    .background(accent.softContainer)
                    .clickable(role = Role.Button, onClick = onUploadPhoto)
                    .heightIn(min = 52.dp)
                    .padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = accent.onSoftContainer)
                Text(
                    text = if (picture == PROFILE_PHOTO) "Choose a different photo" else "Upload a photo",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = accent.onSoftContainer
                )
            }
            Text(
                text = "Your photo stays on this phone and in your own backup file.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Or pick one",
                style = SculptText.CardTitle,
                color = MaterialTheme.colorScheme.onSurface
            )
            ProfileAvatar.entries.chunked(AVATARS_PER_ROW).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { avatar ->
                        AvatarChoice(
                            avatar = avatar,
                            selected = avatar == chosen,
                            onClick = { onChooseAvatar(avatar) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(AVATARS_PER_ROW - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            if (picture != null) {
                Text(
                    text = "Remove picture",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clip(SculptShapes.PillRadius)
                        .clickable(role = Role.Button, onClick = onRemove)
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                )
            }
        }
    }
}

private const val AVATARS_PER_ROW = 5

@Composable
private fun AvatarChoice(avatar: ProfileAvatar, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val accent = LocalSplitAccent.current
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .semantics {
                contentDescription = avatar.label
                this.selected = selected
            }
            .clip(CircleShape)
            .border(if (selected) 3.dp else 0.dp, if (selected) accent.primary else accent.softContainer, CircleShape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(if (selected) 4.dp else 0.dp),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(avatar.drawable),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
        )
        if (selected) {
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(accent.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = accent.onPrimary, modifier = Modifier.size(14.dp))
            }
        }
    }
}

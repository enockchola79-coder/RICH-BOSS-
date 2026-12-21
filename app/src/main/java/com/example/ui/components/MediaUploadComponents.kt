package com.example.ui.components

import android.graphics.Bitmap
import android.media.MediaPlayer
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.LocalMediaVault
import com.example.data.MediaAttachment
import com.example.data.MediaAttachmentBounds
import com.example.data.MediaKind
import com.example.ui.theme.GhostLineTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

fun MediaKind.icon(): ImageVector = when (this) {
    MediaKind.AUDIO -> Icons.Rounded.AudioFile
    MediaKind.VIDEO -> Icons.Rounded.Videocam
    MediaKind.IMAGE -> Icons.Rounded.Image
    MediaKind.DOCUMENT -> Icons.Rounded.Description
}

@Composable
fun mediaKindAccent(kind: MediaKind): Color {
    val ops = GhostLineTheme.opsColors
    return when (kind) {
        MediaKind.AUDIO -> MaterialTheme.colorScheme.primary
        MediaKind.VIDEO -> ops.pending
        MediaKind.IMAGE -> MaterialTheme.colorScheme.tertiary
        MediaKind.DOCUMENT -> ops.inProgress
    }
}

/**
 * Zero-permission upload picker for Audio, Video, Pictures, and (optionally) Files/PDFs.
 * Copies selected files into the app-private vault for offline playback & preview, and
 * generates a compact cover thumbnail so listings and entries show real visual previews.
 */
@Composable
fun MediaUploadPickerCard(
    title: String,
    bucket: String,
    attachments: List<MediaAttachment>,
    onAttachmentsChanged: (List<MediaAttachment>, String) -> Unit,
    allowDocuments: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isImporting by remember { mutableStateOf(false) }
    var importError by remember { mutableStateOf<String?>(null) }
    var previewTarget by remember { mutableStateOf<MediaAttachment?>(null) }

    val canAddMore = attachments.size < MediaAttachmentBounds.MAX_ATTACHMENTS

    fun importUri(uri: android.net.Uri?, fallbackKind: MediaKind) {
        if (uri == null) return
        if (!canAddMore) {
            importError = "Maximum ${MediaAttachmentBounds.MAX_ATTACHMENTS} files per entry."
            return
        }
        isImporting = true
        importError = null
        scope.launch {
            val result = LocalMediaVault.importFromUri(context, uri, bucket, fallbackKind)
            result.fold(
                onSuccess = { added ->
                    val updated = (attachments + added).take(MediaAttachmentBounds.MAX_ATTACHMENTS)
                    val coverSource = updated.firstOrNull { it.parsedKind == MediaKind.IMAGE }
                        ?: updated.firstOrNull { it.parsedKind == MediaKind.VIDEO }
                    val coverB64 = if (coverSource != null) {
                        LocalMediaVault.buildCoverThumbnailBase64(context, coverSource)
                    } else ""
                    onAttachmentsChanged(updated, coverB64)
                },
                onFailure = { err ->
                    importError = err.message ?: "Could not attach selected file."
                },
            )
            isImporting = false
        }
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri -> importUri(uri, MediaKind.AUDIO) },
    )
    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> importUri(uri, MediaKind.IMAGE) },
    )
    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> importUri(uri, MediaKind.VIDEO) },
    )
    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri -> importUri(uri, MediaKind.DOCUMENT) },
    )

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, GhostLineTheme.opsColors.cardBorder),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconicSectionLabel(
                    icon = Icons.Rounded.CloudUpload,
                    text = "$title (${attachments.size}/${MediaAttachmentBounds.MAX_ATTACHMENTS})",
                    color = MaterialTheme.colorScheme.primary,
                )
                if (isImporting) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                }
            }

            // Iconic zero-permission upload action tiles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                UploadTileButton(
                    icon = MediaKind.AUDIO.icon(),
                    label = "Audio",
                    accent = mediaKindAccent(MediaKind.AUDIO),
                    enabled = !isImporting && canAddMore,
                    onClick = { audioPicker.launch(arrayOf("audio/*")) },
                    modifier = Modifier.weight(1f).testTag("upload_audio_button"),
                )
                UploadTileButton(
                    icon = MediaKind.VIDEO.icon(),
                    label = "Video",
                    accent = mediaKindAccent(MediaKind.VIDEO),
                    enabled = !isImporting && canAddMore,
                    onClick = {
                        videoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        )
                    },
                    modifier = Modifier.weight(1f).testTag("upload_video_button"),
                )
                UploadTileButton(
                    icon = MediaKind.IMAGE.icon(),
                    label = "Picture",
                    accent = mediaKindAccent(MediaKind.IMAGE),
                    enabled = !isImporting && canAddMore,
                    onClick = {
                        imagePicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.weight(1f).testTag("upload_image_button"),
                )
                if (allowDocuments) {
                    UploadTileButton(
                        icon = MediaKind.DOCUMENT.icon(),
                        label = "File",
                        accent = mediaKindAccent(MediaKind.DOCUMENT),
                        enabled = !isImporting && canAddMore,
                        onClick = { docPicker.launch(arrayOf("application/pdf", "application/*", "*/*")) },
                        modifier = Modifier.weight(1f).testTag("upload_file_button"),
                    )
                }
            }

            if (importError != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = importError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(8.dp),
                    )
                }
            }

            if (attachments.isNotEmpty()) {
                val coverId = attachments.firstOrNull { it.parsedKind == MediaKind.IMAGE }?.id
                    ?: attachments.firstOrNull { it.parsedKind == MediaKind.VIDEO }?.id
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    attachments.forEach { item ->
                        UploadedAttachmentRow(
                            attachment = item,
                            isCover = item.id == coverId,
                            onPreview = { previewTarget = item },
                            onRemove = {
                                scope.launch {
                                    LocalMediaVault.deleteLocalFile(context, item.localPath)
                                    val updated = attachments.filterNot { it.id == item.id }
                                    val nextCover = updated.firstOrNull { it.parsedKind == MediaKind.IMAGE }
                                        ?: updated.firstOrNull { it.parsedKind == MediaKind.VIDEO }
                                    val coverB64 = if (nextCover != null) {
                                        LocalMediaVault.buildCoverThumbnailBase64(context, nextCover)
                                    } else ""
                                    onAttachmentsChanged(updated, coverB64)
                                }
                            },
                        )
                    }
                }
            }

            Text(
                text = "Files save privately on this device (max 50 MB each) for offline preview & playback. Cover photo & file details sync to the cloud; full cross-device audio/video streaming requires Cloud Storage.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (previewTarget != null) {
        MediaPreviewDialog(
            attachment = previewTarget!!,
            fallbackThumbBase64 = "",
            onDismiss = { previewTarget = null },
        )
    }
}

@Composable
private fun UploadTileButton(
    icon: ImageVector,
    label: String,
    accent: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val alpha = if (enabled) 1f else 0.42f
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.12f * alpha),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f * alpha)),
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.minimumInteractiveComponentSize(),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.20f * alpha)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = "Upload $label",
                    tint = accent.copy(alpha = alpha),
                    modifier = Modifier.size(17.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun UploadedAttachmentRow(
    attachment: MediaAttachment,
    isCover: Boolean,
    onPreview: () -> Unit,
    onRemove: () -> Unit,
) {
    val context = LocalContext.current
    val kind = attachment.parsedKind
    val accent = mediaKindAccent(kind)
    val thumbBitmap = remember(attachment.localPath, kind) {
        when (kind) {
            MediaKind.IMAGE -> LocalMediaVault.decodeLocalImageBitmap(context, attachment.localPath, maxPx = 180)
            MediaKind.VIDEO -> LocalMediaVault.buildVideoThumbnailBitmap(context, attachment.localPath)
            else -> null
        }
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        onClick = onPreview,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(start = 8.dp, top = 6.dp, bottom = 6.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                if (thumbBitmap != null) {
                    Image(
                        bitmap = thumbBitmap.asImageBitmap(),
                        contentDescription = attachment.fileName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (kind == MediaKind.VIDEO) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.6f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        }
                    }
                } else {
                    Icon(kind.icon(), contentDescription = kind.label, tint = accent, modifier = Modifier.size(22.dp))
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = attachment.fileName,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = buildString {
                            append(kind.label)
                            append(" · ")
                            append(attachment.formattedSize)
                            if (attachment.formattedDuration.isNotEmpty()) {
                                append(" · ")
                                append(attachment.formattedDuration)
                            }
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                    if (isCover) {
                        Surface(shape = CircleShape, color = accent.copy(alpha = 0.18f)) {
                            Text(
                                text = "COVER",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = accent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                            )
                        }
                    }
                }
            }

            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Remove ${attachment.fileName}",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/**
 * Real cover photo/video frame banner rendered on Royalty and Marketplace cards.
 * Uses the high-res local file when available on the uploader's device, otherwise falls back
 * to the cloud-synced Base64 cover thumbnail so all signed-in members can see it.
 */
@Composable
fun MediaCoverBanner(
    attachments: List<MediaAttachment>,
    coverThumbBase64: String,
    height: Dp = 148.dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val coverAttachment = remember(attachments) {
        attachments.firstOrNull { it.parsedKind == MediaKind.IMAGE }
            ?: attachments.firstOrNull { it.parsedKind == MediaKind.VIDEO }
    }
    val bitmap: Bitmap? = remember(coverAttachment?.localPath, coverThumbBase64) {
        val local = if (coverAttachment != null) {
            when (coverAttachment.parsedKind) {
                MediaKind.IMAGE -> LocalMediaVault.decodeLocalImageBitmap(context, coverAttachment.localPath, maxPx = 720)
                MediaKind.VIDEO -> LocalMediaVault.buildVideoThumbnailBitmap(context, coverAttachment.localPath)
                else -> null
            }
        } else null
        local ?: LocalMediaVault.decodeThumbnailBase64(coverThumbBase64)
    }

    if (bitmap == null) return

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
    ) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = coverAttachment?.fileName ?: "Uploaded media cover",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))
                    )
                ),
        )
        if (coverAttachment?.parsedKind == MediaKind.VIDEO) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.60f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play video", tint = Color.White, modifier = Modifier.size(26.dp))
            }
        }
        if (attachments.isNotEmpty()) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.62f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = (coverAttachment?.parsedKind ?: MediaKind.IMAGE).icon(),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = if (attachments.size == 1) "1 file" else "${attachments.size} files",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                    )
                }
            }
        }
    }
}

/**
 * Compact horizontal strip of tappable attachment chips shown on Royalty and Marketplace cards.
 */
@Composable
fun MediaAttachmentStrip(
    attachments: List<MediaAttachment>,
    onSelect: (MediaAttachment) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (attachments.isEmpty()) return
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        attachments.forEach { item ->
            val kind = item.parsedKind
            val accent = mediaKindAccent(kind)
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable { onSelect(item) },
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = CircleShape,
                    color = accent.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(kind.icon(), contentDescription = kind.label, tint = accent, modifier = Modifier.size(14.dp))
                        Text(
                            text = buildString {
                                append(kind.label)
                                if (item.formattedDuration.isNotEmpty()) {
                                    append(" ")
                                    append(item.formattedDuration)
                                }
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = accent,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Full in-app preview & playback dialog for Audio (MediaPlayer), Video (VideoView),
 * Picture (Bitmap), and Document metadata (with safe link open if available).
 */
@Composable
fun MediaPreviewDialog(
    attachment: MediaAttachment,
    fallbackThumbBase64: String,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val kind = attachment.parsedKind
    val accent = mediaKindAccent(kind)
    val localFile = remember(attachment.localPath) {
        LocalMediaVault.resolveLocalFile(context, attachment.localPath)?.takeIf { it.exists() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, GhostLineTheme.opsColors.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(kind.icon(), contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = attachment.fileName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${kind.label} · ${attachment.formattedSize}${if (attachment.formattedDuration.isNotEmpty()) " · ${attachment.formattedDuration}" else ""}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close preview")
                    }
                }

                when (kind) {
                    MediaKind.IMAGE -> {
                        val bmp = remember(localFile?.absolutePath, fallbackThumbBase64) {
                            (if (localFile != null) LocalMediaVault.decodeLocalImageBitmap(context, attachment.localPath, maxPx = 1280) else null)
                                ?: LocalMediaVault.decodeThumbnailBase64(fallbackThumbBase64)
                        }
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = attachment.fileName,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(300.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.Black),
                            )
                        } else {
                            MissingLocalFileNotice(attachment = attachment)
                        }
                    }

                    MediaKind.VIDEO -> {
                        if (localFile != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(260.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.Black),
                            ) {
                                AndroidView(
                                    factory = { ctx ->
                                        VideoView(ctx).apply {
                                            val controller = MediaController(ctx)
                                            controller.setAnchorView(this)
                                            setMediaController(controller)
                                            setVideoPath(localFile.absolutePath)
                                            setOnPreparedListener { mp ->
                                                mp.isLooping = false
                                                start()
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        } else {
                            val fallbackBmp = remember(fallbackThumbBase64) {
                                LocalMediaVault.decodeThumbnailBase64(fallbackThumbBase64)
                            }
                            if (fallbackBmp != null) {
                                Image(
                                    bitmap = fallbackBmp.asImageBitmap(),
                                    contentDescription = attachment.fileName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(180.dp)
                                        .clip(RoundedCornerShape(12.dp)),
                                )
                            }
                            MissingLocalFileNotice(attachment = attachment)
                        }
                    }

                    MediaKind.AUDIO -> {
                        if (localFile != null) {
                            InlineAudioPlayer(filePath = localFile.absolutePath, accent = accent)
                        } else {
                            MissingLocalFileNotice(attachment = attachment)
                        }
                    }

                    MediaKind.DOCUMENT -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(Icons.Rounded.InsertDriveFile, contentDescription = null, tint = accent, modifier = Modifier.size(32.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(attachment.mimeType, style = MaterialTheme.typography.labelMedium)
                                    Text(
                                        text = if (localFile != null) "Stored privately on this device." else "Uploaded on seller/artist device.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                if (attachment.remoteUrl.isNotBlank()) {
                    OutlinedButton(
                        onClick = { openSafePlatformUrl(context, attachment.remoteUrl) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Open External Link")
                    }
                }

                Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Text("Done")
                }
            }
        }
    }
}

@Composable
private fun InlineAudioPlayer(filePath: String, accent: Color) {
    var isPlaying by remember { mutableStateOf(false) }
    var durationMs by remember { mutableIntStateOf(1) }
    var positionMs by remember { mutableIntStateOf(0) }
    var sliderFraction by remember { mutableFloatStateOf(0f) }
    var playerError by remember { mutableStateOf<String?>(null) }

    val mediaPlayer = remember(filePath) {
        MediaPlayer().apply {
            try {
                setDataSource(filePath)
                prepare()
                durationMs = duration.coerceAtLeast(1)
            } catch (e: Exception) {
                playerError = "Unable to play this audio format."
            }
        }
    }

    DisposableEffect(mediaPlayer) {
        mediaPlayer.setOnCompletionListener {
            isPlaying = false
            positionMs = 0
            sliderFraction = 0f
        }
        onDispose {
            try {
                if (mediaPlayer.isPlaying) mediaPlayer.stop()
            } catch (_: Exception) {
            }
            mediaPlayer.release()
        }
    }

    LaunchedEffect(isPlaying, mediaPlayer) {
        while (isPlaying) {
            try {
                val cur = mediaPlayer.currentPosition
                positionMs = cur
                sliderFraction = (cur.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
            } catch (_: Exception) {
                break
            }
            delay(200L)
        }
    }

    if (playerError != null) {
        Text(playerError.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        return
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.11f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.30f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(accent)
                    .clickable {
                        try {
                            if (isPlaying) {
                                mediaPlayer.pause()
                                isPlaying = false
                            } else {
                                mediaPlayer.start()
                                isPlaying = true
                            }
                        } catch (_: Exception) {
                            playerError = "Playback failed."
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause audio" else "Play audio",
                    tint = if (accent.red * 0.299f + accent.green * 0.587f + accent.blue * 0.114f > 0.55f) Color.Black else Color.White,
                    modifier = Modifier.size(26.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Slider(
                    value = sliderFraction,
                    onValueChange = { frac ->
                        sliderFraction = frac
                        val target = (frac * durationMs).toInt()
                        positionMs = target
                        try {
                            mediaPlayer.seekTo(target)
                        } catch (_: Exception) {
                        }
                    },
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(formatMillis(positionMs), style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily))
                    Text(formatMillis(durationMs), style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily))
                }
            }
        }
    }
}

@Composable
private fun MissingLocalFileNotice(attachment: MediaAttachment) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = "${attachment.fileName} is stored on the device where it was uploaded. Connect Cloud Storage for cross-device streaming or open an external link.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(12.dp),
        )
    }
}

private fun formatMillis(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(Locale.US, totalSec / 60, totalSec % 60)
}

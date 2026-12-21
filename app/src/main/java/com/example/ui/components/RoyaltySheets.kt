package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ai.RoyaltyClaimDraft
import com.example.data.DistributionPlatforms
import com.example.data.MediaAttachment
import com.example.data.MediaAttachmentBounds
import com.example.data.PaymentProviders
import com.example.data.PaymentRail
import com.example.data.PlatformCategory
import com.example.data.RoyaltyEntry
import com.example.data.RoyaltyInput
import com.example.data.RoyaltyStatus
import com.example.data.RoyaltyWorkType
import com.example.data.SupportedCurrency
import com.example.data.parseAmountToCents
import com.example.ui.AiUiState
import com.example.ui.theme.GhostLineTheme
import com.example.ui.theme.JetBrainsMonoFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoyaltyEditorSheet(
    editing: RoyaltyEntry?,
    defaultArtistName: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (RoyaltyInput) -> Unit,
    onSaveBatch: ((List<RoyaltyInput>) -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var workTitle by remember(editing?.id) { mutableStateOf(editing?.workTitle.orEmpty()) }
    var artistName by remember(editing?.id) { mutableStateOf(editing?.artistName ?: defaultArtistName) }
    var workType by remember(editing?.id) { mutableStateOf(editing?.parsedWorkType ?: RoyaltyWorkType.MUSIC) }
    var platform by remember(editing?.id) { mutableStateOf(editing?.platform ?: DistributionPlatforms.DISTRIBUTORS.first()) }
    var selectedPlatforms by remember(editing?.id) {
        mutableStateOf(
            if (editing != null) setOf(editing.platform)
            else setOf(DistributionPlatforms.DISTRIBUTORS.first())
        )
    }
    var platformTab by remember(editing?.id) {
        mutableStateOf(
            if (editing != null) DistributionPlatforms.categoryOf(editing.platform)
            else PlatformCategory.DISTRIBUTOR
        )
    }
    var customPlatformText by remember(editing?.id) {
        mutableStateOf(
            if (editing != null && editing.platform !in DistributionPlatforms.ALL) editing.platform else ""
        )
    }
    var showCustomPlatform by remember(editing?.id) {
        mutableStateOf(editing != null && editing.platform !in DistributionPlatforms.ALL)
    }
    var isrc by remember(editing?.id) { mutableStateOf(editing?.isrcCode.orEmpty()) }
    var url by remember(editing?.id) { mutableStateOf(editing?.distributionUrl.orEmpty()) }
    var splitText by remember(editing?.id) { mutableStateOf((editing?.royaltySplitPct ?: 100).toString()) }
    var streamsText by remember(editing?.id) { mutableStateOf((editing?.streamsCount ?: 0L).toString()) }
    var amountText by remember(editing?.id) {
        mutableStateOf(
            if (editing != null) "%.2f".format(editing.accruedCents / 100.0) else "0.00"
        )
    }
    var currency by remember(editing?.id) {
        mutableStateOf(editing?.let { SupportedCurrency.fromCode(it.currency) } ?: SupportedCurrency.ZMW)
    }
    var status by remember(editing?.id) { mutableStateOf(editing?.parsedStatus ?: RoyaltyStatus.TRACKING) }
    var notes by remember(editing?.id) { mutableStateOf(editing?.claimNotes.orEmpty()) }
    var payoutRail by remember(editing?.id) {
        mutableStateOf(
            if (editing != null && editing.payoutRail.isNotBlank()) PaymentRail.fromKey(editing.payoutRail)
            else PaymentRail.MOBILE_MONEY
        )
    }
    var payoutProvider by remember(editing?.id) {
        mutableStateOf(
            editing?.payoutProvider?.takeIf { it.isNotBlank() } ?: PaymentProviders.MOBILE_MONEY.first()
        )
    }
    var showMoreDetails by remember(editing?.id) {
        mutableStateOf(
            editing != null && (
                editing.isrcCode.isNotBlank() ||
                    editing.distributionUrl.isNotBlank() ||
                    editing.claimNotes.isNotBlank() ||
                    editing.royaltySplitPct != 100
                )
        )
    }
    var mediaAttachments by remember(editing?.id) { mutableStateOf(editing?.mediaAttachments.orEmpty()) }
    var coverThumbBase64 by remember(editing?.id) { mutableStateOf(editing?.coverThumbBase64.orEmpty()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val previewCents = parseAmountToCents(amountText) ?: 0L
    val previewSplit = (splitText.toIntOrNull() ?: 100).coerceIn(1, 100)
    val previewShareCents = (previewCents * previewSplit) / 100L

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                    Text(
                        text = if (editing == null) "Quick Add Work" else "Update Royalty",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            if (errorText != null) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = errorText.orEmpty(),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            // Live iconic checklist of artistic royalty essentials
            val hasSourceNow = if (editing == null && onSaveBatch != null) {
                selectedPlatforms.isNotEmpty() || customPlatformText.trim().length >= 2
            } else {
                platform.trim().length >= 2
            }
            IconicEditorChecklistBar(
                hasTitle = workTitle.trim().length >= 2,
                hasSource = hasSourceNow,
                hasArtist = artistName.trim().isNotEmpty(),
                hasIsrc = isrc.trim().isNotEmpty(),
                hasLink = url.trim().isNotEmpty(),
                hasPayout = payoutProvider.trim().isNotEmpty(),
            )

            // 1. Artistic Medium (Iconic Emblem Picker)
            IconicSectionLabel(icon = workType.icon(), text = "Artistic Content Type")
            IconicWorkTypePicker(
                selected = workType,
                onSelect = { workType = it },
            )

            // 2. Work Title
            OutlinedTextField(
                value = workTitle,
                onValueChange = { workTitle = it; errorText = null },
                label = { Text("Song, Video, or Artwork Title *") },
                leadingIcon = { Icon(RoyaltyFieldIcons.Title, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("royalty_title_input"),
            )

            // 2b. Upload Audio, Video or Picture content
            MediaUploadPickerCard(
                title = "Upload Audio, Video or Picture",
                bucket = MediaAttachmentBounds.BUCKET_ROYALTIES,
                attachments = mediaAttachments,
                onAttachmentsChanged = { updated, coverB64 ->
                    mediaAttachments = updated
                    coverThumbBase64 = coverB64
                },
                allowDocuments = false,
            )

            // 3. Categorized Distributor / Platform / Social Picker
            val isMultiMode = editing == null && onSaveBatch != null
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconicSectionLabel(
                    icon = Icons.Rounded.Public,
                    text = if (isMultiMode) "Distributors, Platforms & Socials (${selectedPlatforms.size})" else "Platform",
                )
                if (isMultiMode && selectedPlatforms.size > 1) {
                    TextButton(onClick = { selectedPlatforms = emptySet() }) {
                        Text("Clear")
                    }
                }
            }

            // Category tabs
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PlatformCategory.entries.forEach { cat ->
                    val label = when (cat) {
                        PlatformCategory.DISTRIBUTOR -> "Distributors (${DistributionPlatforms.DISTRIBUTORS.size})"
                        PlatformCategory.STREAMING -> "Platforms (${DistributionPlatforms.DISTRIBUTION_PLATFORMS.size})"
                        PlatformCategory.SOCIAL_MEDIA -> "Social (${DistributionPlatforms.SOCIAL_MEDIA_PLATFORMS.size})"
                        PlatformCategory.CUSTOM -> "Custom"
                    }
                    CompactSelectChip(
                        label = label,
                        selected = platformTab == cat,
                        icon = cat.icon(),
                        onClick = {
                            platformTab = cat
                            if (cat == PlatformCategory.CUSTOM) showCustomPlatform = true
                        },
                    )
                }
            }

            // One-tap multi-platform bundle presets when creating a new work
            if (isMultiMode) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    CompactSelectChip(
                        label = "Top Distributors",
                        selected = DistributionPlatforms.PRESET_TOP_DISTRIBUTORS.all { it in selectedPlatforms },
                        icon = PlatformCategory.DISTRIBUTOR.icon(),
                        onClick = {
                            selectedPlatforms = selectedPlatforms + DistributionPlatforms.PRESET_TOP_DISTRIBUTORS
                        },
                    )
                    CompactSelectChip(
                        label = "Africa Streaming",
                        selected = DistributionPlatforms.PRESET_AFRICA_STREAMING.all { it in selectedPlatforms },
                        icon = PlatformCategory.STREAMING.icon(),
                        onClick = {
                            selectedPlatforms = selectedPlatforms + DistributionPlatforms.PRESET_AFRICA_STREAMING
                        },
                    )
                    CompactSelectChip(
                        label = "Major Socials",
                        selected = DistributionPlatforms.PRESET_MAJOR_SOCIALS.all { it in selectedPlatforms },
                        icon = PlatformCategory.SOCIAL_MEDIA.icon(),
                        onClick = {
                            selectedPlatforms = selectedPlatforms + DistributionPlatforms.PRESET_MAJOR_SOCIALS
                        },
                    )
                }
            }

            val visiblePlatforms = when (platformTab) {
                PlatformCategory.DISTRIBUTOR -> DistributionPlatforms.DISTRIBUTORS
                PlatformCategory.STREAMING -> DistributionPlatforms.DISTRIBUTION_PLATFORMS
                PlatformCategory.SOCIAL_MEDIA -> DistributionPlatforms.SOCIAL_MEDIA_PLATFORMS
                PlatformCategory.CUSTOM -> emptyList()
            }

            if (visiblePlatforms.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    visiblePlatforms.forEach { p ->
                        val isSelected = if (isMultiMode) p in selectedPlatforms else (!showCustomPlatform && platform == p)
                        CompactSelectChip(
                            label = p,
                            selected = isSelected,
                            icon = platformIcon(p),
                            onClick = {
                                if (isMultiMode) {
                                    selectedPlatforms = if (p in selectedPlatforms) {
                                        selectedPlatforms - p
                                    } else {
                                        selectedPlatforms + p
                                    }
                                    errorText = null
                                } else {
                                    showCustomPlatform = false
                                    platform = p
                                }
                            },
                        )
                    }
                }
            }

            if (platformTab == PlatformCategory.CUSTOM || showCustomPlatform) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = if (isMultiMode) customPlatformText else platform,
                        onValueChange = {
                            if (isMultiMode) customPlatformText = it else platform = it
                            errorText = null
                        },
                        label = { Text("Any Other Distributor / Platform") },
                        placeholder = { Text("e.g., SAMRO, BandLab, Triller") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    if (isMultiMode) {
                        Button(
                            onClick = {
                                val cleaned = customPlatformText.trim()
                                if (cleaned.length >= 2) {
                                    selectedPlatforms = selectedPlatforms + cleaned
                                    customPlatformText = ""
                                    errorText = null
                                }
                            },
                            enabled = customPlatformText.trim().length >= 2,
                            modifier = Modifier.height(52.dp),
                        ) {
                            Text("Add")
                        }
                    }
                }
            }

            if (isMultiMode && selectedPlatforms.isNotEmpty()) {
                Text(
                    text = "Selected: ${selectedPlatforms.joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            // 4. Plays & Earnings
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = streamsText,
                    onValueChange = { streamsText = it.filter(Char::isDigit).take(10) },
                    label = { Text("Plays / Views") },
                    leadingIcon = { Icon(RoyaltyFieldIcons.Plays, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Earned (${currency.code})") },
                    leadingIcon = { Icon(RoyaltyFieldIcons.Earnings, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            // One-tap play boosters & currency toggle
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf("+1K" to 1_000L, "+10K" to 10_000L, "+100K" to 100_000L).forEach { (label, delta) ->
                    CompactSelectChip(
                        label = label,
                        selected = false,
                        onClick = {
                            val current = streamsText.toLongOrNull() ?: 0L
                            streamsText = (current + delta).coerceAtMost(2_000_000_000L).toString()
                        },
                    )
                }
                SupportedCurrency.entries.forEach { cur ->
                    CompactSelectChip(
                        label = cur.code,
                        selected = currency == cur,
                        onClick = { currency = cur },
                    )
                }
            }

            // Live net share summary pill
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = GhostLineTheme.opsColors.completedContainer.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Your share ($previewSplit%)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${currency.symbol}${"%.2f".format(previewShareCents / 100.0)}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = GhostLineTheme.opsColors.completed,
                    )
                }
            }

            // Expandable optional details
            val optionalFilled = listOf(
                artistName.isNotBlank(),
                isrc.isNotBlank(),
                url.isNotBlank(),
                payoutProvider.isNotBlank(),
                notes.isNotBlank(),
            ).count { it }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                onClick = { showMoreDetails = !showMoreDetails },
                modifier = Modifier.fillMaxWidth().testTag("royalty_more_details_toggle"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconicSectionLabel(
                        icon = RoyaltyFieldIcons.Isrc,
                        text = "Artist · ISRC · Split · Link · Payout ($optionalFilled/5)",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = if (showMoreDetails) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (showMoreDetails) "Hide optional details" else "Show optional details",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (showMoreDetails) {
                OutlinedTextField(
                    value = artistName,
                    onValueChange = { artistName = it },
                    label = { Text("Artist / Rights Holder") },
                    leadingIcon = { Icon(RoyaltyFieldIcons.Artist, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = isrc,
                        onValueChange = { isrc = it.uppercase() },
                        label = { Text("ISRC / Content ID") },
                        leadingIcon = { Icon(RoyaltyFieldIcons.Isrc, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = splitText,
                        onValueChange = { splitText = it.filter(Char::isDigit).take(3) },
                        label = { Text("Split %") },
                        leadingIcon = { Icon(RoyaltyFieldIcons.Split, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.width(120.dp),
                    )
                }

                IconicSectionLabel(icon = Icons.Rounded.Paid, text = "Claim Status")
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RoyaltyStatus.entries.forEach { s ->
                        CompactSelectChip(
                            label = s.label,
                            selected = status == s,
                            icon = s.icon(),
                            onClick = { status = s },
                        )
                    }
                }

                PaymentRailPicker(
                    title = "Payout Method (Bank / MoMo / Card)",
                    selectedRail = payoutRail,
                    selectedProvider = payoutProvider,
                    onRailChange = { payoutRail = it },
                    onProviderChange = { payoutProvider = it },
                )

                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it; errorText = null },
                    label = { Text("Distribution / Post Link (https://)") },
                    leadingIcon = { Icon(RoyaltyFieldIcons.Link, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Rights / Panel Ticket Notes") },
                    leadingIcon = { Icon(RoyaltyFieldIcons.Notes, contentDescription = null) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Button(
                onClick = {
                    val split = splitText.toIntOrNull()
                    val streams = streamsText.toLongOrNull() ?: 0L
                    val cents = parseAmountToCents(amountText)
                    val trimmedUrl = url.trim()
                    val isMultiMode = editing == null && onSaveBatch != null
                    val finalTargets = if (isMultiMode) {
                        val extra = customPlatformText.trim().takeIf { it.length >= 2 }
                        (selectedPlatforms + listOfNotNull(extra)).filter { it.trim().length >= 2 }.distinct()
                    } else {
                        listOf(platform.trim()).filter { it.length >= 2 }
                    }

                    when {
                        workTitle.trim().length < 2 -> errorText = "Enter a work title (at least 2 characters)."
                        finalTargets.isEmpty() -> errorText = "Select or add at least one distributor, platform, or social network."
                        split == null || split !in 1..100 -> errorText = "Split % must be between 1 and 100."
                        cents == null -> errorText = "Enter a valid earned royalty amount."
                        trimmedUrl.isNotEmpty() && !trimmedUrl.startsWith("https://", true) && !trimmedUrl.startsWith("http://", true) ->
                            errorText = "Link must start with https:// or http://."
                        isMultiMode && finalTargets.size > 1 -> {
                            val inputs = finalTargets.map { targetPlatform ->
                                RoyaltyInput(
                                    workTitle = workTitle,
                                    artistName = artistName,
                                    workType = workType,
                                    platform = targetPlatform,
                                    isrcCode = isrc,
                                    distributionUrl = trimmedUrl,
                                    royaltySplitPct = split,
                                    streamsCount = streams,
                                    accruedCents = cents,
                                    currency = currency,
                                    status = status,
                                    claimNotes = notes,
                                    payoutRail = payoutRail,
                                    payoutProvider = payoutProvider.trim(),
                                    mediaAttachments = mediaAttachments,
                                    coverThumbBase64 = coverThumbBase64,
                                )
                            }
                            onSaveBatch(inputs)
                        }
                        else -> onSave(
                            RoyaltyInput(
                                workTitle = workTitle,
                                artistName = artistName,
                                workType = workType,
                                platform = finalTargets.first(),
                                isrcCode = isrc,
                                distributionUrl = trimmedUrl,
                                royaltySplitPct = split,
                                streamsCount = streams,
                                accruedCents = cents,
                                currency = currency,
                                status = status,
                                claimNotes = notes,
                                payoutRail = payoutRail,
                                payoutProvider = payoutProvider.trim(),
                                mediaAttachments = mediaAttachments,
                                coverThumbBase64 = coverThumbBase64,
                            )
                        )
                    }
                },
                enabled = !isSaving,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_royalty_button"),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    val count = if (editing == null && onSaveBatch != null) selectedPlatforms.size else 1
                    val buttonText = when {
                        editing != null -> "Save Changes"
                        count > 1 -> "Save & Track ($count Platforms)"
                        else -> "Save & Track"
                    }
                    Text(buttonText)
                }
            }

            if (onDelete != null) {
                TextButton(
                    onClick = onDelete,
                    modifier = Modifier.fillMaxWidth().testTag("delete_royalty_button"),
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.width(8.dp))
                    Text("Remove Entry", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoyaltyClaimSheet(
    entry: RoyaltyEntry,
    draftState: AiUiState<RoyaltyClaimDraft>,
    onDismiss: () -> Unit,
    onGenerateClaim: () -> Unit,
    onSaveDraft: (String) -> Unit,
    onMarkClaimSubmitted: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var previewTarget by remember { mutableStateOf<MediaAttachment?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ArtisticWorkEmblem(workType = entry.parsedWorkType, size = 46.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text("Royalty Claim Assistant", style = MaterialTheme.typography.headlineSmall)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconicBadgePill(
                            icon = entry.parsedWorkType.icon(),
                            text = entry.parsedWorkType.shortLabel().uppercase(),
                            containerColor = workTypeAccentColor(entry.parsedWorkType).copy(alpha = 0.16f),
                            contentColor = workTypeAccentColor(entry.parsedWorkType),
                        )
                        IconicBadgePill(
                            icon = platformIcon(entry.platform),
                            text = entry.platform.uppercase(),
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, GhostLineTheme.opsColors.cardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("REPORTED BALANCE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = entry.formattedAccrued,
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                                color = GhostLineTheme.opsColors.completed,
                            )
                        }
                        IconicReadinessRing(
                            filled = entry.artisticReadiness().filledCount,
                            total = entry.artisticReadiness().totalCount,
                            accent = if (entry.artisticReadiness().filledCount == 6) GhostLineTheme.opsColors.completed else MaterialTheme.colorScheme.primary,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        IconicSectionLabel(
                            icon = RoyaltyFieldIcons.Split,
                            text = "${entry.royaltySplitPct}% split",
                            color = MaterialTheme.colorScheme.primary,
                        )
                        IconicSectionLabel(
                            icon = RoyaltyFieldIcons.Plays,
                            text = "${formatCompactPlayCount(entry.streamsCount)} plays",
                            color = GhostLineTheme.opsColors.pending,
                        )
                        IconicSectionLabel(
                            icon = RoyaltyFieldIcons.Isrc,
                            text = entry.isrcCode.ifBlank { "No ISRC" },
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (entry.payoutProvider.isNotBlank()) {
                            IconicSectionLabel(
                                icon = PaymentRail.fromKey(entry.payoutRail).icon(),
                                text = entry.payoutProvider,
                                color = GhostLineTheme.opsColors.completed,
                            )
                        }
                    }
                    if (entry.mediaAttachments.isNotEmpty()) {
                        MediaAttachmentStrip(
                            attachments = entry.mediaAttachments,
                            onSelect = { previewTarget = it },
                        )
                    }
                }
            }

            Button(
                onClick = onGenerateClaim,
                enabled = draftState !is AiUiState.Loading,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("generate_royalty_claim_button"),
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (draftState is AiUiState.Loading) "Drafting Notice…" else "Draft Formal Claim Notice")
            }

            when (draftState) {
                is AiUiState.Idle -> {
                    if (entry.lastClaimDraft.isNotBlank()) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, GhostLineTheme.opsColors.cardBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("LAST SAVED CLAIM NOTICE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                Text(entry.lastClaimDraft, style = MaterialTheme.typography.bodySmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { copyTextToClipboard(context, "Claim Notice", entry.lastClaimDraft) }) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Copy")
                                    }
                                    OutlinedButton(onClick = { shareTextToPlatform(context, entry.lastClaimDraft, "Submit royalty claim") }) {
                                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Share")
                                    }
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "Generate a tailored verification & payout claim notice ready to submit directly to ${entry.platform}.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                is AiUiState.Loading -> {
                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                is AiUiState.Error -> {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(draftState.message, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(12.dp))
                    }
                }

                is AiUiState.Success -> {
                    val draft = draftState.data
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(draft.subject, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text(draft.claimLetter, style = MaterialTheme.typography.bodySmall)
                            if (draft.checklist.isNotEmpty()) {
                                Text("ATTACH BEFORE SUBMITTING", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                draft.checklist.forEach { item ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = GhostLineTheme.opsColors.completed, modifier = Modifier.size(16.dp))
                                        Text(item, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(onClick = { copyTextToClipboard(context, draft.subject, "${draft.subject}\n\n${draft.claimLetter}") }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Copy")
                                }
                                OutlinedButton(onClick = { onSaveDraft("${draft.subject}\n\n${draft.claimLetter}") }) {
                                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Save")
                                }
                                OutlinedButton(onClick = { shareTextToPlatform(context, "${draft.subject}\n\n${draft.claimLetter}", "Send royalty claim") }) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Send")
                                }
                            }
                        }
                    }
                }
            }

            if (entry.distributionUrl.isNotBlank()) {
                OutlinedButton(
                    onClick = { openSafePlatformUrl(context, entry.distributionUrl) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Open ${entry.platform}")
                }
            }

            if (entry.parsedStatus == RoyaltyStatus.TRACKING) {
                TextButton(
                    onClick = {
                        onMarkClaimSubmitted()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Mark Claim Submitted")
                }
            }
        }
    }

    if (previewTarget != null) {
        MediaPreviewDialog(
            attachment = previewTarget!!,
            fallbackThumbBase64 = entry.coverThumbBase64,
            onDismiss = { previewTarget = null },
        )
    }
}

@Composable
fun CompactSelectChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    val contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(
                1.dp,
                if (selected) MaterialTheme.colorScheme.primary else GhostLineTheme.opsColors.cardBorder,
            ),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) contentColor else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = contentColor,
                    maxLines = 1,
                )
            }
        }
    }
}

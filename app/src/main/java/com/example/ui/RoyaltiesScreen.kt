package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.DistributionPlatforms
import com.example.data.MediaAttachment
import com.example.data.PlatformCategory
import com.example.data.RoyaltyEntry
import com.example.data.RoyaltyStatus
import com.example.data.formatMoneyCents
import com.example.ui.components.ArtisticWorkEmblem
import com.example.ui.components.AsyncDrawableImage
import com.example.ui.components.CompactSelectChip
import com.example.ui.components.ErrorDeckState
import com.example.ui.components.IconicBadgePill
import com.example.ui.components.IconicCatalogKitStrip
import com.example.ui.components.IconicReadinessRing
import com.example.ui.components.IconicSectionLabel
import com.example.ui.components.IconicTrackingBlueprintGrid
import com.example.ui.components.MediaAttachmentStrip
import com.example.ui.components.MediaCoverBanner
import com.example.ui.components.MediaPreviewDialog
import com.example.ui.components.RoyaltyArtisticMetaGrid
import com.example.ui.components.RoyaltyClaimSheet
import com.example.ui.components.RoyaltyEditorSheet
import com.example.ui.components.artisticReadiness
import com.example.ui.components.formatCompactPlayCount
import com.example.ui.components.icon
import com.example.ui.components.openSafePlatformUrl
import com.example.ui.components.platformIcon
import com.example.ui.components.shortLabel
import com.example.ui.components.workTypeAccentColor
import com.example.ui.theme.GhostLineTheme
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun RoyaltiesScreen(
    hubViewModel: HubViewModel,
    artistDisplayName: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val state by hubViewModel.royaltiesState.collectAsStateWithLifecycle()
    val isMutating by hubViewModel.isMutating.collectAsStateWithLifecycle()
    val claimDraftState by hubViewModel.claimDraftState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var statusFilter by remember { mutableStateOf<RoyaltyStatus?>(null) }
    var categoryFilter by remember { mutableStateOf<PlatformCategory?>(null) }
    var platformFilter by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showEditor by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<RoyaltyEntry?>(null) }
    var claimTargetId by remember { mutableStateOf<String?>(null) }
    var previewState by remember { mutableStateOf<Pair<MediaAttachment, String>?>(null) }

    val claimTarget = remember(state, claimTargetId) {
        (state as? UiState.Success)?.data?.firstOrNull { it.id == claimTargetId }
    }

    LaunchedEffect(Unit) {
        hubViewModel.messages.collect { snackbarHostState.showSnackbar(it) }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingEntry = null
                    showEditor = true
                },
                icon = { Icon(Icons.Rounded.Add, contentDescription = "Add artistic work") },
                text = { Text("Add Work", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.testTag("fab_register_royalty"),
            )
        },
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxWidth().height(165.dp)) {
                AsyncDrawableImage(
                    resId = R.drawable.img_cockpit_banner,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    placeholderColor = MaterialTheme.colorScheme.background,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    GhostLineTheme.opsColors.bannerScrimTop,
                                    MaterialTheme.colorScheme.background.copy(alpha = 0.88f),
                                    MaterialTheme.colorScheme.background,
                                )
                            )
                        ),
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 920.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "header") {
                    Column(modifier = Modifier.statusBarsPadding().padding(top = 6.dp)) {
                        IconicSectionLabel(
                            icon = Icons.Rounded.AccountBalanceWallet,
                            text = "CREATOR RIGHTS & PAYOUTS",
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text("Artist Royalties", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.onBackground)
                        Text(
                            text = "Add works in seconds, track plays, and step each payout from Track to Paid.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                when (val s = state) {
                    is UiState.Loading -> {
                        item(key = "loading") {
                            Box(modifier = Modifier.fillMaxWidth().padding(vertical = 56.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }
                    }

                    is UiState.Error -> {
                        item(key = "error") {
                            ErrorDeckState(message = s.message, onRetry = hubViewModel::refreshAll)
                        }
                    }

                    is UiState.Success -> {
                        val all = s.data
                        val primaryCurrency = all.firstOrNull()?.currency ?: "ZMW"
                        val totalShareCents = all.filter { it.currency == primaryCurrency }.sumOf { it.artistShareCents }
                        val paidCents = all.filter { it.currency == primaryCurrency && it.parsedStatus == RoyaltyStatus.PAID }.sumOf { it.artistShareCents }
                        val pendingCents = (totalShareCents - paidCents).coerceAtLeast(0L)
                        val totalStreams = all.sumOf { it.streamsCount }
                        val platforms = all.map { it.platform.trim() }.filter { it.isNotEmpty() }.distinct().sorted()
                        val query = searchQuery.trim()
                        val filtered = all.filter { entry ->
                            (statusFilter == null || entry.parsedStatus == statusFilter) &&
                                (categoryFilter == null || DistributionPlatforms.categoryOf(entry.platform) == categoryFilter) &&
                                (platformFilter == null || entry.platform.equals(platformFilter, ignoreCase = true)) &&
                                (query.isEmpty() ||
                                    entry.workTitle.contains(query, ignoreCase = true) ||
                                    entry.platform.contains(query, ignoreCase = true) ||
                                    entry.isrcCode.contains(query, ignoreCase = true))
                        }

                        item(key = "summary") {
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, GhostLineTheme.opsColors.cardBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column {
                                            Text("YOUR TOTAL SHARE ($primaryCurrency)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(
                                                text = formatMoneyCents(totalShareCents, primaryCurrency),
                                                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                                                color = GhostLineTheme.opsColors.completed,
                                            )
                                        }
                                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                                            Text(
                                                text = "${all.size} WORKS",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            )
                                        }
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        RoyaltyMetricBox(
                                            icon = Icons.Rounded.HourglassTop,
                                            label = "Pending",
                                            value = formatMoneyCents(pendingCents, primaryCurrency),
                                            accent = GhostLineTheme.opsColors.pending,
                                            modifier = Modifier.weight(1f),
                                        )
                                        RoyaltyMetricBox(
                                            icon = Icons.Rounded.Paid,
                                            label = "Paid Out",
                                            value = formatMoneyCents(paidCents, primaryCurrency),
                                            accent = GhostLineTheme.opsColors.completed,
                                            modifier = Modifier.weight(1f),
                                        )
                                        RoyaltyMetricBox(
                                            icon = Icons.Rounded.PlayArrow,
                                            label = "Plays",
                                            value = formatCompactPlayCount(totalStreams),
                                            accent = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    if (all.isNotEmpty()) {
                                        IconicCatalogKitStrip(entries = all)
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        IconicBadgePill(
                                            icon = PlatformCategory.DISTRIBUTOR.icon(),
                                            text = "${DistributionPlatforms.DISTRIBUTORS.size} DISTRIBUTORS",
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            contentColor = MaterialTheme.colorScheme.primary,
                                        )
                                        IconicBadgePill(
                                            icon = PlatformCategory.STREAMING.icon(),
                                            text = "${DistributionPlatforms.DISTRIBUTION_PLATFORMS.size} PLATFORMS",
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            contentColor = GhostLineTheme.opsColors.inProgress,
                                        )
                                        IconicBadgePill(
                                            icon = PlatformCategory.SOCIAL_MEDIA.icon(),
                                            text = "${DistributionPlatforms.SOCIAL_MEDIA_PLATFORMS.size} SOCIALS",
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            contentColor = GhostLineTheme.opsColors.pending,
                                        )
                                    }
                                    Text(
                                        text = "Statement tracking only; live API sync requires distributor partner credentials.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        if (all.size >= 2) {
                            item(key = "search") {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    placeholder = { Text("Search song, video, platform, or ISRC…") },
                                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                    trailingIcon = if (searchQuery.isNotBlank()) {
                                        {
                                            IconButton(onClick = { searchQuery = "" }) {
                                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                            }
                                        }
                                    } else null,
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("royalty_search_input"),
                                )
                            }
                        }

                        item(key = "filters") {
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                CompactSelectChip(
                                    label = "All (${all.size})",
                                    selected = statusFilter == null,
                                    icon = Icons.Rounded.ViewList,
                                    onClick = { statusFilter = null },
                                )
                                RoyaltyStatus.entries.forEach { st ->
                                    val count = all.count { it.parsedStatus == st }
                                    CompactSelectChip(
                                        label = "${st.shortLabel} ($count)",
                                        selected = statusFilter == st,
                                        icon = st.icon(),
                                        onClick = { statusFilter = if (statusFilter == st) null else st },
                                    )
                                }
                            }
                        }

                        if (all.isNotEmpty()) {
                            item(key = "category_filters") {
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    CompactSelectChip(
                                        label = "All Sources",
                                        selected = categoryFilter == null,
                                        icon = Icons.Rounded.Public,
                                        onClick = { categoryFilter = null },
                                    )
                                    PlatformCategory.entries.forEach { cat ->
                                        val count = all.count { DistributionPlatforms.categoryOf(it.platform) == cat }
                                        if (count > 0 || cat != PlatformCategory.CUSTOM) {
                                            CompactSelectChip(
                                                label = "${cat.label} ($count)",
                                                selected = categoryFilter == cat,
                                                icon = cat.icon(),
                                                onClick = { categoryFilter = if (categoryFilter == cat) null else cat },
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (platforms.size >= 2) {
                            item(key = "platform_filters") {
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    CompactSelectChip(
                                        label = "All Platforms",
                                        selected = platformFilter == null,
                                        icon = Icons.Rounded.Public,
                                        onClick = { platformFilter = null },
                                    )
                                    platforms.forEach { p ->
                                        val count = all.count { it.platform.equals(p, ignoreCase = true) }
                                        CompactSelectChip(
                                            label = "$p ($count)",
                                            selected = platformFilter == p,
                                            icon = platformIcon(p),
                                            onClick = { platformFilter = if (platformFilter == p) null else p },
                                        )
                                    }
                                }
                            }
                        }

                        if (filtered.isEmpty()) {
                            item(key = "empty") {
                                Surface(
                                    shape = MaterialTheme.shapes.large,
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, GhostLineTheme.opsColors.cardBorder),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(22.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(38.dp))
                                        Text(
                                            text = if (all.isEmpty()) "Iconic Royalty Tracking" else "No Matches Found",
                                            style = MaterialTheme.typography.titleLarge,
                                        )
                                        if (all.isEmpty()) {
                                            IconicTrackingBlueprintGrid()
                                            Text(
                                                text = "Every creative element needed for royalty claims — displayed at a glance.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center,
                                            )
                                            Button(onClick = { editingEntry = null; showEditor = true }) {
                                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(8.dp))
                                                Text("Add First Work")
                                            }
                                        } else {
                                            Text(
                                                text = "Try clearing your search or switching category/platform filters.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center,
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            items(items = filtered, key = { it.id }) { entry ->
                                RoyaltyCard(
                                    entry = entry,
                                    onEdit = { editingEntry = entry; showEditor = true },
                                    onAdvanceStatus = { hubViewModel.cycleRoyaltyStatus(entry) },
                                    onOpenClaim = {
                                        hubViewModel.clearClaimDraft()
                                        claimTargetId = entry.id
                                    },
                                    onOpenLink = { openSafePlatformUrl(context, entry.distributionUrl) },
                                    onPreviewMedia = { att -> previewState = att to entry.coverThumbBase64 },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        val target = editingEntry
        RoyaltyEditorSheet(
            editing = target,
            defaultArtistName = artistDisplayName,
            isSaving = isMutating,
            onDismiss = { showEditor = false; editingEntry = null },
            onSave = { input ->
                hubViewModel.saveRoyalty(target?.id, input) { ok ->
                    if (ok) {
                        showEditor = false
                        editingEntry = null
                    }
                }
            },
            onSaveBatch = { inputs ->
                hubViewModel.saveRoyaltiesBatch(inputs) { ok ->
                    if (ok) {
                        showEditor = false
                        editingEntry = null
                    }
                }
            },
            onDelete = if (target != null) {
                {
                    hubViewModel.deleteRoyalty(target.id) { ok ->
                        if (ok) {
                            showEditor = false
                            editingEntry = null
                        }
                    }
                }
            } else null,
        )
    }

    if (claimTarget != null) {
        RoyaltyClaimSheet(
            entry = claimTarget,
            draftState = claimDraftState,
            onDismiss = { claimTargetId = null },
            onGenerateClaim = { hubViewModel.generateRoyaltyClaim(claimTarget) },
            onSaveDraft = { draft -> hubViewModel.saveClaimDraft(claimTarget.id, draft) },
            onMarkClaimSubmitted = { hubViewModel.setRoyaltyStatus(claimTarget.id, RoyaltyStatus.CLAIM_SUBMITTED) },
        )
    }

    val preview = previewState
    if (preview != null) {
        MediaPreviewDialog(
            attachment = preview.first,
            fallbackThumbBase64 = preview.second,
            onDismiss = { previewState = null },
        )
    }
}

@Composable
private fun RoyaltyMetricBox(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(13.dp))
                Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = accent, maxLines = 1)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun RoyaltyCard(
    entry: RoyaltyEntry,
    onEdit: () -> Unit,
    onAdvanceStatus: () -> Unit,
    onOpenClaim: () -> Unit,
    onOpenLink: () -> Unit,
    onPreviewMedia: (MediaAttachment) -> Unit,
) {
    val ops = GhostLineTheme.opsColors
    val stepIndex = RoyaltyStatus.entries.indexOf(entry.parsedStatus)
    val statusColor = when (entry.parsedStatus) {
        RoyaltyStatus.TRACKING -> ops.inProgress
        RoyaltyStatus.CLAIM_SUBMITTED -> ops.pending
        RoyaltyStatus.VERIFIED -> MaterialTheme.colorScheme.primary
        RoyaltyStatus.PAID -> ops.completed
    }
    val nextActionLabel = when (entry.parsedStatus) {
        RoyaltyStatus.TRACKING -> "Mark Claimed"
        RoyaltyStatus.CLAIM_SUBMITTED -> "Mark Verified"
        RoyaltyStatus.VERIFIED -> "Mark Paid"
        RoyaltyStatus.PAID -> "Paid"
    }

    val workType = entry.parsedWorkType
    val mediumAccent = workTypeAccentColor(workType)
    val category = DistributionPlatforms.categoryOf(entry.platform)
    val readiness = entry.artisticReadiness()

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ops.cardBorder),
        onClick = onEdit,
        modifier = Modifier.fillMaxWidth().testTag("royalty_card_${entry.id}"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Artistic hero header: Emblem + Title + Medium/Source badges + Net Share + Readiness ring
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ArtisticWorkEmblem(
                    workType = workType,
                    size = 54.dp,
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = entry.workTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconicBadgePill(
                            icon = workType.icon(),
                            text = workType.shortLabel().uppercase(),
                            containerColor = mediumAccent.copy(alpha = 0.16f),
                            contentColor = mediumAccent,
                        )
                        IconicBadgePill(
                            icon = platformIcon(entry.platform),
                            text = entry.platform.uppercase(),
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        IconicBadgePill(
                            icon = category.icon(),
                            text = category.badge,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = formatMoneyCents(entry.artistShareCents, entry.currency),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = ops.completed,
                    )
                    IconicReadinessRing(
                        filled = readiness.filledCount,
                        total = readiness.totalCount,
                        accent = if (readiness.filledCount == readiness.totalCount) ops.completed else mediumAccent,
                    )
                }
            }

            // Uploaded cover banner (picture or video frame) + tappable audio/video/picture chips
            if (entry.mediaAttachments.isNotEmpty() || entry.coverThumbBase64.isNotBlank()) {
                MediaCoverBanner(
                    attachments = entry.mediaAttachments,
                    coverThumbBase64 = entry.coverThumbBase64,
                    height = 136.dp,
                    onClick = {
                        val first = entry.mediaAttachments.firstOrNull()
                        if (first != null) onPreviewMedia(first)
                    },
                )
                MediaAttachmentStrip(
                    attachments = entry.mediaAttachments,
                    onSelect = onPreviewMedia,
                )
            }

            // Iconic 6-tile artistic metadata grid (Artist, ISRC/ID, Split %, Plays, Proof Link, Payout)
            RoyaltyArtisticMetaGrid(
                entry = entry,
                onOpenLink = onOpenLink,
            )

            // Visual 4-step payout progress strip with icons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                RoyaltyStatus.entries.forEachIndexed { idx, step ->
                    val reached = idx <= stepIndex
                    val stepTint = when {
                        idx == stepIndex -> statusColor
                        reached -> statusColor.copy(alpha = 0.78f)
                        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.50f)
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    if (reached) statusColor else MaterialTheme.colorScheme.surfaceContainerHigh
                                ),
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = step.icon(),
                                contentDescription = null,
                                tint = stepTint,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = step.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = stepTint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(onClick = onOpenClaim)
                            .testTag("royalty_claim_${entry.id}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = "Draft royalty claim",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = "CLAIM",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                    if (entry.distributionUrl.isNotBlank()) {
                        IconButton(onClick = onOpenLink) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = "Open distribution link", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(19.dp))
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable(onClick = onAdvanceStatus)
                        .testTag("royalty_status_${entry.id}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = statusColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.55f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = if (entry.parsedStatus == RoyaltyStatus.PAID) Icons.Rounded.CheckCircle else entry.parsedStatus.icon(),
                                contentDescription = null,
                                tint = statusColor,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = nextActionLabel.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = statusColor,
                            )
                        }
                    }
                }
            }
        }
    }
}

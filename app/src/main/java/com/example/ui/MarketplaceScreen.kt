package com.example.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AdCampaign
import com.example.data.ExternalMarketplaces
import com.example.data.LinkSecurityStatus
import com.example.data.ListingStatus
import com.example.data.ListingType
import com.example.data.MarketplaceListing
import com.example.data.MarketplaceRegion
import com.example.data.MediaAttachment
import com.example.data.OrderStatus
import com.example.data.TradeOrder
import com.example.data.buildCrossPostListingText
import com.example.data.inspectListingLink
import com.example.ui.components.CompactSelectChip
import com.example.ui.components.ConnectedMarketplacesHeaderCard
import com.example.ui.components.ConnectedPlatformsTeaserStrip
import com.example.ui.components.ErrorDeckState
import com.example.ui.components.EscrowPaymentDialog
import com.example.ui.components.ExternalLinkSafetyDialog
import com.example.ui.components.ExternalMarketplaceCard
import com.example.ui.components.ExternalPlatformLinkBadge
import com.example.ui.components.IconicBadgePill
import com.example.ui.components.IconicSectionLabel
import com.example.ui.components.ListingEditorSheet
import com.example.ui.components.MediaAttachmentStrip
import com.example.ui.components.MediaCoverBanner
import com.example.ui.components.MediaPreviewDialog
import com.example.ui.components.OfferSheet
import com.example.ui.components.TradeNoteActionDialog
import com.example.ui.components.icon
import com.example.ui.components.openSafePlatformUrl
import com.example.ui.components.shareTextToPlatform
import com.example.ui.theme.GhostLineTheme
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun MarketplaceScreen(
    hubViewModel: HubViewModel,
    displayName: String,
    initialTab: Int = 0,
    tabJumpNonce: Int = 0,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val publicListingsState by hubViewModel.publicListingsState.collectAsStateWithLifecycle()
    val myListingsState by hubViewModel.myListingsState.collectAsStateWithLifecycle()
    val ordersState by hubViewModel.myOrdersState.collectAsStateWithLifecycle()
    val activeAdsState by hubViewModel.activeAdsState.collectAsStateWithLifecycle()
    val isMutating by hubViewModel.isMutating.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by remember(initialTab, tabJumpNonce) { mutableIntStateOf(initialTab) } // 0 = Browse, 1 = My Listings, 2 = Trades, 3 = Platforms
    var typeFilter by remember { mutableStateOf<ListingType?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var externalSearchQuery by remember { mutableStateOf("") }
    var externalRegionFilter by remember { mutableStateOf<MarketplaceRegion?>(null) }
    var showCreateListing by remember { mutableStateOf(false) }
    var offerTarget by remember { mutableStateOf<MarketplaceListing?>(null) }
    var activeDialog by remember { mutableStateOf<TradeActionDialogState?>(null) }
    var previewState by remember { mutableStateOf<Pair<MediaAttachment, String>?>(null) }
    var pendingWarningUrl by remember { mutableStateOf<String?>(null) }

    fun openListingUrlSafely(rawUrl: String) {
        val check = inspectListingLink(rawUrl)
        when (check.status) {
            LinkSecurityStatus.VERIFIED_HTTPS -> openSafePlatformUrl(context, rawUrl)
            LinkSecurityStatus.UNVERIFIED_HTTPS, LinkSecurityStatus.INSECURE_HTTP -> pendingWarningUrl = rawUrl
            else -> Unit
        }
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
            if (selectedTab != 2 && selectedTab != 3) {
                ExtendedFloatingActionButton(
                    onClick = { showCreateListing = true },
                    icon = { Icon(Icons.Rounded.Add, contentDescription = "Post listing") },
                    text = { Text("Post Listing", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.testTag("fab_post_listing"),
                )
            }
        },
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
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
                            icon = Icons.Rounded.Storefront,
                            text = "VERIFIED BUSINESS COMMERCE",
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text("Marketplace", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.onBackground)
                        Text(
                            text = "Upload products & services with photos, videos, audio demos, or files — buy and sell safely.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                item(key = "tabs") {
                    val ordersCount = (ordersState as? UiState.Success)?.data?.size ?: 0
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CompactSelectChip(
                            label = "Browse Market",
                            selected = selectedTab == 0,
                            icon = Icons.Rounded.Storefront,
                            onClick = { selectedTab = 0 },
                        )
                        CompactSelectChip(
                            label = "My Listings",
                            selected = selectedTab == 1,
                            icon = Icons.Rounded.Inventory2,
                            onClick = { selectedTab = 1 },
                        )
                        CompactSelectChip(
                            label = "Trades ($ordersCount)",
                            selected = selectedTab == 2,
                            icon = Icons.Rounded.Handshake,
                            onClick = { selectedTab = 2 },
                        )
                        CompactSelectChip(
                            label = "Platforms (${ExternalMarketplaces.ALL.size})",
                            selected = selectedTab == 3,
                            icon = Icons.Rounded.Public,
                            onClick = { selectedTab = 3 },
                        )
                    }
                }

                when (selectedTab) {
                    0 -> {
                        // Sponsored Showcase Banner
                        val activeAds = (activeAdsState as? UiState.Success)?.data.orEmpty()
                        if (activeAds.isNotEmpty()) {
                            item(key = "sponsored_header") {
                                val topAd = activeAds.first()
                                SponsoredAdCard(
                                    ad = topAd,
                                    onClickCta = {
                                        hubViewModel.recordAdClick(topAd.id)
                                        if (topAd.ctaUrl.isNotBlank()) {
                                            openSafePlatformUrl(context, topAd.ctaUrl)
                                        }
                                    },
                                )
                            }
                        }

                        item(key = "connected_teaser") {
                            ConnectedPlatformsTeaserStrip(
                                onOpenPlatform = { mp -> openSafePlatformUrl(context, mp.baseUrl) },
                                onViewAll = { selectedTab = 3 },
                            )
                        }

                        item(key = "search_filters") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    placeholder = { Text("Search listings, licenses, merch, services") },
                                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CompactSelectChip(
                                        label = "All",
                                        selected = typeFilter == null,
                                        icon = Icons.Rounded.ViewList,
                                        onClick = { typeFilter = null },
                                    )
                                    ListingType.entries.forEach { t ->
                                        CompactSelectChip(
                                            label = t.label,
                                            selected = typeFilter == t,
                                            icon = t.icon(),
                                            onClick = { typeFilter = if (typeFilter == t) null else t },
                                        )
                                    }
                                }
                            }
                        }

                        when (val s = publicListingsState) {
                            is UiState.Loading -> item(key = "m_load") {
                                Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                            }
                            is UiState.Error -> item(key = "m_err") {
                                ErrorDeckState(message = s.message, onRetry = hubViewModel::refreshAll)
                            }
                            is UiState.Success -> {
                                val q = searchQuery.trim().lowercase()
                                val itemsList = s.data.filter { listing ->
                                    val matchesType = typeFilter == null || listing.parsedType == typeFilter
                                    val matchesQ = q.isEmpty() ||
                                        listing.title.lowercase().contains(q) ||
                                        listing.description.lowercase().contains(q) ||
                                        listing.sellerName.lowercase().contains(q) ||
                                        listing.parsedCategory.label.lowercase().contains(q)
                                    matchesType && matchesQ && listing.parsedStatus == ListingStatus.ACTIVE
                                }
                                if (itemsList.isEmpty()) {
                                    item(key = "m_empty") {
                                        MarketEmptyCard(
                                            title = "No Active Listings Yet",
                                            subtitle = "Be the first business or artist to post a verified offer or buy request.",
                                            onAction = { showCreateListing = true },
                                        )
                                    }
                                } else {
                                    items(items = itemsList, key = { it.id }) { listing ->
                                        ListingCard(
                                            listing = listing,
                                            isOwn = listing.sellerId == hubViewModel.currentUserId,
                                            onMakeOffer = { offerTarget = listing },
                                            onOpenProof = { openListingUrlSafely(listing.proofUrl) },
                                            onShare = {
                                                shareTextToPlatform(
                                                    context,
                                                    buildCrossPostListingText(listing),
                                                    "Share listing to Facebook or apps",
                                                )
                                            },
                                            onPreviewMedia = { att -> previewState = att to listing.coverThumbBase64 },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        when (val s = myListingsState) {
                            is UiState.Loading -> item(key = "ml_load") {
                                Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                            }
                            is UiState.Error -> item(key = "ml_err") {
                                ErrorDeckState(message = s.message, onRetry = hubViewModel::refreshAll)
                            }
                            is UiState.Success -> {
                                if (s.data.isEmpty()) {
                                    item(key = "ml_empty") {
                                        MarketEmptyCard(
                                            title = "No Listings Posted",
                                            subtitle = "Publish licenses, beats, brand slots, or product deals for verified buyers.",
                                            onAction = { showCreateListing = true },
                                        )
                                    }
                                } else {
                                    items(items = s.data, key = { it.id }) { listing ->
                                        MyListingCard(
                                            listing = listing,
                                            onToggleSold = {
                                                val next = if (listing.parsedStatus == ListingStatus.ACTIVE) ListingStatus.SOLD else ListingStatus.ACTIVE
                                                hubViewModel.setListingStatus(listing.id, next)
                                            },
                                            onShare = {
                                                shareTextToPlatform(
                                                    context,
                                                    buildCrossPostListingText(listing),
                                                    "Post to Facebook Marketplace or apps",
                                                )
                                            },
                                            onOpenProof = { openListingUrlSafely(listing.proofUrl) },
                                            onDelete = { hubViewModel.deleteListing(listing.id) },
                                            onPreviewMedia = { att -> previewState = att to listing.coverThumbBase64 },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        when (val s = ordersState) {
                            is UiState.Loading -> item(key = "o_load") {
                                Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                            }
                            is UiState.Error -> item(key = "o_err") {
                                ErrorDeckState(message = s.message, onRetry = hubViewModel::refreshAll)
                            }
                            is UiState.Success -> {
                                if (s.data.isEmpty()) {
                                    item(key = "o_empty") {
                                        Surface(
                                            shape = MaterialTheme.shapes.large,
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, GhostLineTheme.opsColors.cardBorder),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Column(
                                                modifier = Modifier.fillMaxWidth().padding(24.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Icon(Icons.Rounded.Shield, contentDescription = null, tint = GhostLineTheme.opsColors.completed, modifier = Modifier.size(36.dp))
                                                Text("No Protected Trades Yet", style = MaterialTheme.typography.titleLarge)
                                                Text(
                                                    text = "When you send or receive an offer on a listing, both parties share an immutable escrow-style verification log here.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    items(items = s.data, key = { it.id }) { order ->
                                        val isBuyer = order.buyerId == hubViewModel.currentUserId
                                        TradeOrderCard(
                                            order = order,
                                            isBuyer = isBuyer,
                                            onVerifyEscrow = {
                                                activeDialog = TradeActionDialogState(order.id, TradeActionKind.ESCROW)
                                            },
                                            onMarkDelivered = {
                                                activeDialog = TradeActionDialogState(order.id, TradeActionKind.DELIVER)
                                            },
                                            onConfirmComplete = {
                                                hubViewModel.confirmOrderCompleted(order.id)
                                            },
                                            onDispute = {
                                                activeDialog = TradeActionDialogState(order.id, TradeActionKind.DISPUTE)
                                            },
                                            onCancel = { hubViewModel.cancelOrder(order.id) },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    3 -> {
                        item(key = "external_header") {
                            ConnectedMarketplacesHeaderCard(
                                searchQuery = externalSearchQuery,
                                onSearchChange = { externalSearchQuery = it },
                                selectedRegion = externalRegionFilter,
                                onRegionChange = { externalRegionFilter = it },
                            )
                        }
                        val visiblePlatforms = ExternalMarketplaces.ALL.filter {
                            externalRegionFilter == null || it.region == externalRegionFilter
                        }
                        items(items = visiblePlatforms, key = { it.id }) { platform ->
                            ExternalMarketplaceCard(
                                platform = platform,
                                searchQuery = externalSearchQuery,
                                onOpenBrowse = {
                                    openSafePlatformUrl(context, platform.buildSearchUrl(externalSearchQuery))
                                },
                                onOpenSell = {
                                    openSafePlatformUrl(context, platform.sellUrl)
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateListing) {
        ListingEditorSheet(
            defaultSellerName = displayName,
            isSaving = isMutating,
            onDismiss = { showCreateListing = false },
            onSubmit = { input ->
                hubViewModel.createListing(input) { ok ->
                    if (ok) showCreateListing = false
                }
            },
        )
    }

    if (offerTarget != null) {
        val target = offerTarget!!
        OfferSheet(
            listing = target,
            isSaving = isMutating,
            onDismiss = { offerTarget = null },
            onConfirmOffer = { note ->
                hubViewModel.placeTradeOrder(target, note) { ok ->
                    if (ok) {
                        offerTarget = null
                        selectedTab = 2
                    }
                }
            },
        )
    }

    val dialog = activeDialog
    if (dialog != null) {
        when (dialog.kind) {
            TradeActionKind.ESCROW -> EscrowPaymentDialog(
                onDismiss = { activeDialog = null },
                onConfirm = { rail, provider, escrowRef ->
                    hubViewModel.verifyOrderEscrow(
                        orderId = dialog.orderId,
                        escrowRef = escrowRef,
                        paymentRail = rail,
                        paymentProvider = provider,
                    )
                    activeDialog = null
                },
            )
            TradeActionKind.DELIVER -> TradeNoteActionDialog(
                title = "Confirm Delivery",
                label = "Delivery / License Proof Note",
                placeholder = "e.g., Sent signed license & stems",
                confirmText = "Mark Delivered",
                onDismiss = { activeDialog = null },
                onConfirm = { value ->
                    hubViewModel.markOrderDelivered(dialog.orderId, value)
                    activeDialog = null
                },
            )
            TradeActionKind.DISPUTE -> TradeNoteActionDialog(
                title = "Raise Trade Dispute",
                label = "Reason for Dispute",
                placeholder = "Explain the discrepancy clearly",
                confirmText = "Log Dispute",
                onDismiss = { activeDialog = null },
                onConfirm = { value ->
                    hubViewModel.raiseOrderDispute(dialog.orderId, value)
                    activeDialog = null
                },
            )
        }
    }

    val preview = previewState
    if (preview != null) {
        MediaPreviewDialog(
            attachment = preview.first,
            fallbackThumbBase64 = preview.second,
            onDismiss = { previewState = null },
        )
    }

    val warningUrl = pendingWarningUrl
    if (warningUrl != null) {
        ExternalLinkSafetyDialog(
            url = warningUrl,
            onDismiss = { pendingWarningUrl = null },
            onProceed = {
                pendingWarningUrl = null
                openSafePlatformUrl(context, warningUrl)
            },
        )
    }
}

private enum class TradeActionKind { ESCROW, DELIVER, DISPUTE }
private data class TradeActionDialogState(val orderId: String, val kind: TradeActionKind)

@Composable
private fun SponsoredAdCard(ad: AdCampaign, onClickCta: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Text("SPONSORED · ${ad.advertiserName.uppercase()}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            Text(ad.headline, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(ad.bodyCopy, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
            OutlinedButton(onClick = onClickCta, shape = RoundedCornerShape(10.dp)) {
                Text(ad.ctaLabel)
                if (ad.ctaUrl.isNotBlank()) {
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun ListingCard(
    listing: MarketplaceListing,
    isOwn: Boolean,
    onMakeOffer: () -> Unit,
    onOpenProof: () -> Unit,
    onShare: () -> Unit,
    onPreviewMedia: (MediaAttachment) -> Unit,
) {
    val ops = GhostLineTheme.opsColors
    val typeAccent = if (listing.parsedType == ListingType.SELL) ops.completed else ops.pending
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ops.cardBorder),
        modifier = Modifier.fillMaxWidth().testTag("listing_card_${listing.id}"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (listing.mediaAttachments.isNotEmpty() || listing.coverThumbBase64.isNotBlank()) {
                MediaCoverBanner(
                    attachments = listing.mediaAttachments,
                    coverThumbBase64 = listing.coverThumbBase64,
                    height = 152.dp,
                    onClick = {
                        val first = listing.mediaAttachments.firstOrNull()
                        if (first != null) onPreviewMedia(first)
                    },
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconicBadgePill(
                        icon = listing.parsedType.icon(),
                        text = listing.parsedType.label.uppercase(),
                        containerColor = typeAccent.copy(alpha = 0.16f),
                        contentColor = typeAccent,
                    )
                    IconicBadgePill(
                        icon = listing.parsedCategory.icon(),
                        text = listing.parsedCategory.label,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = listing.formattedPrice,
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Text(listing.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (listing.description.isNotBlank()) {
                Text(listing.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
            if (listing.proofUrl.isNotBlank()) {
                ExternalPlatformLinkBadge(rawUrl = listing.proofUrl)
            }
            if (listing.mediaAttachments.isNotEmpty()) {
                MediaAttachmentStrip(
                    attachments = listing.mediaAttachments,
                    onSelect = onPreviewMedia,
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = ops.completed, modifier = Modifier.size(14.dp))
                Text(listing.sellerName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                if (listing.platformTag.isNotBlank()) {
                    Text("· ${listing.platformTag}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listing.parsedAcceptedRails.forEach { rail ->
                    IconicBadgePill(
                        icon = rail.icon(),
                        text = rail.shortLabel,
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (listing.proofUrl.isNotBlank()) {
                        IconButton(onClick = onOpenProof) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = "Open verified online link", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp))
                        }
                    }
                    IconButton(onClick = onShare) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share listing to Facebook or other apps", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(19.dp))
                    }
                }
                if (isOwn) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                        Text("Your Listing", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                    }
                } else {
                    Button(onClick = onMakeOffer, shape = RoundedCornerShape(10.dp), modifier = Modifier.testTag("make_offer_${listing.id}")) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Protected Offer")
                    }
                }
            }
        }
    }
}

@Composable
private fun MyListingCard(
    listing: MarketplaceListing,
    onToggleSold: () -> Unit,
    onShare: () -> Unit,
    onOpenProof: () -> Unit,
    onDelete: () -> Unit,
    onPreviewMedia: (MediaAttachment) -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, GhostLineTheme.opsColors.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (listing.mediaAttachments.isNotEmpty() || listing.coverThumbBase64.isNotBlank()) {
                MediaCoverBanner(
                    attachments = listing.mediaAttachments,
                    coverThumbBase64 = listing.coverThumbBase64,
                    height = 120.dp,
                    onClick = {
                        val first = listing.mediaAttachments.firstOrNull()
                        if (first != null) onPreviewMedia(first)
                    },
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(listing.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(listing.formattedPrice, style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
            }
            IconicSectionLabel(
                icon = listing.parsedStatus.icon(),
                text = "${listing.parsedType.label} · ${listing.parsedStatus.label}",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (listing.proofUrl.isNotBlank()) {
                ExternalPlatformLinkBadge(rawUrl = listing.proofUrl)
            }
            if (listing.mediaAttachments.isNotEmpty()) {
                MediaAttachmentStrip(
                    attachments = listing.mediaAttachments,
                    onSelect = onPreviewMedia,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = onToggleSold) {
                    Icon(
                        imageVector = if (listing.parsedStatus == ListingStatus.ACTIVE) Icons.Rounded.TaskAlt else Icons.Rounded.Storefront,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (listing.parsedStatus == ListingStatus.ACTIVE) "Mark Sold" else "Reactivate")
                }
                IconButton(onClick = onShare) {
                    Icon(Icons.Rounded.Share, contentDescription = "Cross-post to Facebook or apps", tint = MaterialTheme.colorScheme.primary)
                }
                if (listing.proofUrl.isNotBlank()) {
                    IconButton(onClick = onOpenProof) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = "Open external link", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete listing", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun TradeOrderCard(
    order: TradeOrder,
    isBuyer: Boolean,
    onVerifyEscrow: () -> Unit,
    onMarkDelivered: () -> Unit,
    onConfirmComplete: () -> Unit,
    onDispute: () -> Unit,
    onCancel: () -> Unit,
) {
    val ops = GhostLineTheme.opsColors
    val statusColor = when (order.parsedStatus) {
        OrderStatus.REQUESTED -> ops.pending
        OrderStatus.ESCROW_HELD -> ops.inProgress
        OrderStatus.DELIVERED -> MaterialTheme.colorScheme.primary
        OrderStatus.COMPLETED -> ops.completed
        OrderStatus.DISPUTED -> ops.critical
        OrderStatus.CANCELLED -> ops.low
    }
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                IconicBadgePill(
                    icon = order.parsedStatus.icon(),
                    text = order.parsedStatus.label.uppercase(),
                    containerColor = statusColor.copy(alpha = 0.14f),
                    contentColor = statusColor,
                )
                Text(order.formattedPrice, style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold))
            }
            Text(order.listingTitle, style = MaterialTheme.typography.titleMedium)
            Text(
                text = if (isBuyer) "Buying from ${order.sellerName}" else "Selling to ${order.buyerName}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (order.offerNote.isNotBlank()) Text("Offer: ${order.offerNote}", style = MaterialTheme.typography.bodySmall)
            if (order.escrowRef.isNotBlank()) {
                val via = if (order.paymentProvider.isNotBlank()) " · ${order.paymentProvider}" else ""
                Text("Escrow Ref: ${order.escrowRef}$via", style = MaterialTheme.typography.labelSmall, color = ops.inProgress)
            }
            if (order.deliveryNote.isNotBlank()) Text("Delivery: ${order.deliveryNote}", style = MaterialTheme.typography.bodySmall, color = ops.completed)
            if (order.disputeReason.isNotBlank()) Text("Dispute: ${order.disputeReason}", style = MaterialTheme.typography.bodySmall, color = ops.critical)

            if (!order.parsedStatus.isTerminal) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (isBuyer && order.parsedStatus == OrderStatus.REQUESTED) {
                        Button(onClick = onVerifyEscrow) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Verify Escrow")
                        }
                    }
                    if (!isBuyer && order.parsedStatus == OrderStatus.ESCROW_HELD) {
                        Button(onClick = onMarkDelivered) {
                            Icon(Icons.Rounded.LocalShipping, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Mark Delivered")
                        }
                    }
                    if (isBuyer && order.parsedStatus == OrderStatus.DELIVERED) {
                        Button(onClick = onConfirmComplete) {
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Confirm & Complete")
                        }
                    }
                    if (order.parsedStatus == OrderStatus.ESCROW_HELD || order.parsedStatus == OrderStatus.DELIVERED) {
                        OutlinedButton(onClick = onDispute) {
                            Icon(Icons.Rounded.ReportProblem, contentDescription = null, tint = ops.critical, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Raise Dispute", color = ops.critical)
                        }
                    }
                    if (order.parsedStatus == OrderStatus.REQUESTED) {
                        TextButton(onClick = onCancel) {
                            Icon(Icons.Rounded.Cancel, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Cancel")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MarketEmptyCard(title: String, subtitle: String, onAction: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, GhostLineTheme.opsColors.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Rounded.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(38.dp))
            Text(title, style = MaterialTheme.typography.titleLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(onClick = onAction) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Post First Listing")
            }
        }
    }
}

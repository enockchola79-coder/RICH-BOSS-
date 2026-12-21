package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GppMaybe
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ExternalMarketplace
import com.example.data.ExternalMarketplaces
import com.example.data.LinkSecurityReport
import com.example.data.LinkSecurityStatus
import com.example.data.MarketplaceRegion
import com.example.data.inspectListingLink
import com.example.ui.theme.GhostLineTheme
import com.example.ui.theme.JetBrainsMonoFontFamily

fun externalMarketplaceIcon(platform: ExternalMarketplace): ImageVector = when (platform.id) {
    "facebook_marketplace" -> Icons.Rounded.Storefront
    "whatsapp_business", "instagram_shopping", "tiktok_shop" -> Icons.Rounded.Public
    "beatstars" -> Icons.Rounded.Album
    "fiverr" -> Icons.Rounded.Work
    "gumroad" -> Icons.Rounded.Link
    else -> when (platform.region) {
        MarketplaceRegion.SOCIAL_LOCAL -> Icons.Rounded.Public
        MarketplaceRegion.AFRICA -> Icons.Rounded.ShoppingBag
        MarketplaceRegion.GLOBAL -> Icons.Rounded.Language
        MarketplaceRegion.CREATIVE_DIGITAL -> Icons.Rounded.Storefront
    }
}

@Composable
fun regionAccent(region: MarketplaceRegion): Color {
    val ops = GhostLineTheme.opsColors
    return when (region) {
        MarketplaceRegion.SOCIAL_LOCAL -> MaterialTheme.colorScheme.primary
        MarketplaceRegion.AFRICA -> ops.completed
        MarketplaceRegion.GLOBAL -> ops.pending
        MarketplaceRegion.CREATIVE_DIGITAL -> MaterialTheme.colorScheme.tertiary
    }
}

@Composable
fun ExternalPlatformLinkBadge(
    rawUrl: String,
    modifier: Modifier = Modifier,
    showDetail: Boolean = false,
) {
    val report = remember(rawUrl) { inspectListingLink(rawUrl) }
    if (report.status == LinkSecurityStatus.EMPTY) return

    val ops = GhostLineTheme.opsColors
    val (accent, icon) = when (report.status) {
        LinkSecurityStatus.VERIFIED_HTTPS -> ops.completed to Icons.Rounded.VerifiedUser
        LinkSecurityStatus.UNVERIFIED_HTTPS -> MaterialTheme.colorScheme.primary to Icons.Rounded.Lock
        LinkSecurityStatus.INSECURE_HTTP -> ops.pending to Icons.Rounded.WarningAmber
        LinkSecurityStatus.INVALID -> ops.critical to Icons.Rounded.GppMaybe
        LinkSecurityStatus.EMPTY -> ops.low to Icons.Rounded.Link
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(imageVector = icon, contentDescription = report.label, tint = accent, modifier = Modifier.size(14.dp))
                Text(
                    text = report.label.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (showDetail && report.detail.isNotBlank()) {
                Text(
                    text = report.detail,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun ExternalLinkSafetyDialog(
    url: String,
    onDismiss: () -> Unit,
    onProceed: () -> Unit,
) {
    val report: LinkSecurityReport = remember(url) { inspectListingLink(url) }
    val ops = GhostLineTheme.opsColors
    val warnColor = if (report.status == LinkSecurityStatus.INSECURE_HTTP) ops.critical else ops.pending

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = warnColor)
        },
        title = {
            Text(
                if (report.status == LinkSecurityStatus.INSECURE_HTTP) "Unencrypted Link Warning"
                else "Verify External Seller",
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = report.detail,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = url.trim(),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(8.dp),
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onProceed) {
                Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Open Link")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
fun ConnectedPlatformsTeaserStrip(
    onOpenPlatform: (ExternalMarketplace) -> Unit,
    onViewAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val featured = remember {
        listOfNotNull(
            ExternalMarketplaces.byId("facebook_marketplace"),
            ExternalMarketplaces.byId("whatsapp_business"),
            ExternalMarketplaces.byId("jumia"),
            ExternalMarketplaces.byId("ebay"),
            ExternalMarketplaces.byId("amazon"),
        )
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, GhostLineTheme.opsColors.cardBorder),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconicSectionLabel(
                    icon = Icons.Rounded.VerifiedUser,
                    text = "CONNECTED ONLINE STORES",
                    color = GhostLineTheme.opsColors.completed,
                )
                TextButton(onClick = onViewAll) {
                    Text("All (${ExternalMarketplaces.ALL.size})")
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                featured.forEach { platform ->
                    val accent = regionAccent(platform.region)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable { onOpenPlatform(platform) }
                            .testTag("teaser_platform_${platform.id}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = accent.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = externalMarketplaceIcon(platform),
                                    contentDescription = platform.name,
                                    tint = accent,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = platform.shortName,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ConnectedMarketplacesHeaderCard(
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    selectedRegion: MarketplaceRegion?,
    onRegionChange: (MarketplaceRegion?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showLinkChecker by remember { mutableStateOf(false) }
    var checkUrl by remember { mutableStateOf("") }
    val ops = GhostLineTheme.opsColors

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Security banner
        Surface(
            shape = MaterialTheme.shapes.large,
            color = ops.completedContainer.copy(alpha = 0.38f),
            border = BorderStroke(1.dp, ops.completed.copy(alpha = 0.40f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                IconicSectionLabel(
                    icon = Icons.Rounded.Shield,
                    text = "SECURE MARKETPLACE CONNECTIONS",
                    color = ops.completed,
                )
                Text(
                    text = "Buy & sell across Facebook Marketplace and ${ExternalMarketplaces.ALL.size - 1} trusted platforms with HTTPS verification and safety checks.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Opens official sites directly in your browser. Automatic live inventory sync requires each platform's official seller API.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Cross-platform product search
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("Search products/services on Facebook, eBay, Amazon…") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = if (searchQuery.isNotBlank()) {
                {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                    }
                }
            } else null,
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("external_market_search_input"),
        )

        // Expandable Safe Link Checker
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            onClick = { showLinkChecker = !showLinkChecker },
            modifier = Modifier.fillMaxWidth().testTag("link_checker_toggle"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconicSectionLabel(
                    icon = Icons.Rounded.VerifiedUser,
                    text = "Verify an Online Product or Seller Link",
                    color = MaterialTheme.colorScheme.primary,
                )
                Icon(
                    imageVector = if (showLinkChecker) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (showLinkChecker) "Collapse link checker" else "Expand link checker",
                )
            }
        }

        if (showLinkChecker) {
            val report = remember(checkUrl) { inspectListingLink(checkUrl) }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ops.cardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = checkUrl,
                        onValueChange = { checkUrl = it },
                        label = { Text("Paste product link (https://…)") },
                        leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("link_checker_input"),
                    )
                    if (checkUrl.isNotBlank()) {
                        ExternalPlatformLinkBadge(
                            rawUrl = checkUrl,
                            showDetail = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (report.status == LinkSecurityStatus.VERIFIED_HTTPS || report.status == LinkSecurityStatus.UNVERIFIED_HTTPS) {
                            OutlinedButton(
                                onClick = { openSafePlatformUrl(context, checkUrl) },
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                            ) {
                                Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Open Verified Link")
                            }
                        }
                    }
                }
            }
        }

        // Region chips
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CompactSelectChip(
                label = "All (${ExternalMarketplaces.ALL.size})",
                selected = selectedRegion == null,
                icon = Icons.Rounded.Public,
                onClick = { onRegionChange(null) },
            )
            MarketplaceRegion.entries.forEach { region ->
                val count = ExternalMarketplaces.ALL.count { it.region == region }
                CompactSelectChip(
                    label = "${region.label} ($count)",
                    selected = selectedRegion == region,
                    onClick = { onRegionChange(if (selectedRegion == region) null else region) },
                )
            }
        }
    }
}

@Composable
fun ExternalMarketplaceCard(
    platform: ExternalMarketplace,
    searchQuery: String,
    onOpenBrowse: () -> Unit,
    onOpenSell: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ops = GhostLineTheme.opsColors
    val accent = regionAccent(platform.region)
    val isFacebook = platform.id == "facebook_marketplace"

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isFacebook) 1.5.dp else 1.dp,
            color = if (isFacebook) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f) else ops.cardBorder,
        ),
        modifier = modifier.fillMaxWidth().testTag("platform_card_${platform.id}"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = externalMarketplaceIcon(platform),
                        contentDescription = platform.name,
                        tint = accent,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = platform.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        IconicBadgePill(
                            icon = Icons.Rounded.Lock,
                            text = platform.verifiedDomains.first(),
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (platform.supportsBuyerProtection) {
                            IconicBadgePill(
                                icon = Icons.Rounded.VerifiedUser,
                                text = "PROTECTED",
                                containerColor = ops.completed.copy(alpha = 0.14f),
                                contentColor = ops.completed,
                            )
                        }
                    }
                }
            }

            Text(
                text = platform.safetyNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onOpenBrowse,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Icon(
                        imageVector = if (searchQuery.isNotBlank()) Icons.Rounded.Search else Icons.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (searchQuery.isNotBlank()) "Search" else "Browse",
                        maxLines = 1,
                    )
                }
                OutlinedButton(
                    onClick = onOpenSell,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Icon(Icons.Rounded.Sell, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Sell", maxLines = 1)
                }
            }
        }
    }
}

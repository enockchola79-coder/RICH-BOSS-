package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AdStatus
import com.example.data.ListingStatus
import com.example.data.ReturningMemberSnapshot
import com.example.data.RoyaltyStatus
import com.example.data.SecurityReportStatus
import com.example.data.TaskStatus
import com.example.data.formatMoneyCents
import com.example.ui.components.AccountDialog
import com.example.ui.components.AiAssistMode
import com.example.ui.components.AiAssistSheet
import com.example.ui.components.AppDistributionSheet
import com.example.ui.components.AsyncDrawableImage
import com.example.ui.components.IconicBadgePill
import com.example.ui.components.IconicSectionLabel
import com.example.ui.components.openSafePlatformUrl
import com.example.ui.theme.GhostLineTheme
import com.example.ui.theme.JetBrainsMonoFontFamily

private data class HomeFeatureItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val icon: ImageVector,
    val accent: Color,
    val container: Color,
    val onClick: () -> Unit,
)

@Composable
fun HomeScreen(
    taskViewModel: TaskViewModel,
    hubViewModel: HubViewModel,
    feedbackViewModel: FeedbackViewModel,
    paymentAccountsViewModel: PaymentAccountsViewModel,
    referralsViewModel: ReferralsViewModel,
    displayName: String,
    email: String,
    isDarkTheme: Boolean,
    hideSponsoredSpotlights: Boolean = false,
    onToggleTheme: (Boolean) -> Unit,
    onSignOut: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenRoyalties: () -> Unit,
    onOpenMarket: (initialSubTab: Int) -> Unit,
    onOpenAdsTrust: (initialSubTab: Int) -> Unit,
    onOpenFeedback: (initialSubTab: Int) -> Unit,
    onOpenPayments: () -> Unit,
    onOpenReferrals: () -> Unit,
    onOpenPublisherConsole: (() -> Unit)? = null,
    memberSnapshot: ReturningMemberSnapshot = ReturningMemberSnapshot(),
    isOnline: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val ops = GhostLineTheme.opsColors

    val dashboard by taskViewModel.dashboard.collectAsStateWithLifecycle()
    val aiReplyState by taskViewModel.aiReplyState.collectAsStateWithLifecycle()
    val aiPlanState by taskViewModel.aiPlanState.collectAsStateWithLifecycle()

    val royaltiesState by hubViewModel.royaltiesState.collectAsStateWithLifecycle()
    val listingsState by hubViewModel.publicListingsState.collectAsStateWithLifecycle()
    val ordersState by hubViewModel.myOrdersState.collectAsStateWithLifecycle()
    val myAdsState by hubViewModel.myAdsState.collectAsStateWithLifecycle()
    val activeAdsState by hubViewModel.activeAdsState.collectAsStateWithLifecycle()
    val reportsState by hubViewModel.reportsState.collectAsStateWithLifecycle()
    val commentsState by feedbackViewModel.commentsState.collectAsStateWithLifecycle()
    val actionsState by feedbackViewModel.actionsState.collectAsStateWithLifecycle()
    val paymentAccountsState by paymentAccountsViewModel.accountsState.collectAsStateWithLifecycle()
    val referralRedemptionsState by referralsViewModel.incomingRedemptionsState.collectAsStateWithLifecycle()

    var showAccountDialog by remember { mutableStateOf(false) }
    var showCopilotSheet by remember { mutableStateOf(false) }
    var showDistributionSheet by remember { mutableStateOf(false) }

    val openTasksCount = dashboard.metrics.pendingCount + dashboard.metrics.inProgressCount
    val royalties = (royaltiesState as? UiState.Success)?.data.orEmpty()
    val primaryCurrency = royalties.firstOrNull()?.currency ?: "USD"
    val netRoyaltyCents = royalties.filter { it.currency == primaryCurrency }.sumOf { it.artistShareCents }
    val activeClaimsCount = royalties.count {
        it.parsedStatus == RoyaltyStatus.TRACKING || it.parsedStatus == RoyaltyStatus.CLAIM_SUBMITTED
    }
    val activeListingsCount = (listingsState as? UiState.Success)?.data
        ?.count { it.parsedStatus == ListingStatus.ACTIVE } ?: 0
    val activeTradesCount = (ordersState as? UiState.Success)?.data
        ?.count { !it.parsedStatus.isTerminal } ?: 0
    val activeMyAdsCount = (myAdsState as? UiState.Success)?.data
        ?.count { it.parsedStatus == AdStatus.ACTIVE } ?: 0
    val openReportsCount = (reportsState as? UiState.Success)?.data
        ?.count { it.parsedStatus != SecurityReportStatus.RESOLVED } ?: 0
    val commentsCount = (commentsState as? UiState.Success)?.data?.size ?: 0
    val roadmapCount = (actionsState as? UiState.Success)?.data?.size ?: 0
    val savedPaymentsCount = (paymentAccountsState as? UiState.Success)?.data?.size ?: 0
    val referralRedemptions = (referralRedemptionsState as? UiState.Success)?.data.orEmpty()
    val referralAccessedCount = referralRedemptions.count { it.appAccessed }
    val referralPendingCount = referralRedemptions.count { !it.appAccessed }
    val spotlightAd = (activeAdsState as? UiState.Success)?.data?.firstOrNull()

    val features = listOf(
        HomeFeatureItem(
            id = "tasks",
            title = "Task Deck",
            subtitle = "Pilot checklists & status filters",
            badge = if (openTasksCount > 0) "$openTasksCount open" else "Clear",
            icon = Icons.Rounded.Checklist,
            accent = ops.inProgress,
            container = ops.inProgressContainer,
            onClick = onOpenTasks,
        ),
        HomeFeatureItem(
            id = "copilot",
            title = "Ops Copilot",
            subtitle = "AI replies & unfinished tasks",
            badge = "AI Assist",
            icon = Icons.Rounded.AutoAwesome,
            accent = MaterialTheme.colorScheme.primary,
            container = MaterialTheme.colorScheme.primaryContainer,
            onClick = {
                taskViewModel.clearAiResults()
                showCopilotSheet = true
            },
        ),
        HomeFeatureItem(
            id = "royalties",
            title = "Royalties",
            subtitle = "Social & distribution earnings",
            badge = if (royalties.isNotEmpty()) "${royalties.size} works" else "Track",
            icon = Icons.Rounded.Paid,
            accent = ops.completed,
            container = ops.completedContainer,
            onClick = onOpenRoyalties,
        ),
        HomeFeatureItem(
            id = "claims",
            title = "Claim Drafter",
            subtitle = "ISRC splits & payout notices",
            badge = if (activeClaimsCount > 0) "$activeClaimsCount active" else "Ready",
            icon = Icons.Rounded.ReceiptLong,
            accent = ops.pending,
            container = ops.pendingContainer,
            onClick = onOpenRoyalties,
        ),
        HomeFeatureItem(
            id = "market",
            title = "Buy & Sell",
            subtitle = "Licenses, merch & brand deals",
            badge = if (activeListingsCount > 0) "$activeListingsCount live" else "Browse",
            icon = Icons.Rounded.Storefront,
            accent = ops.medium,
            container = ops.mediumContainer,
            onClick = { onOpenMarket(0) },
        ),
        HomeFeatureItem(
            id = "trades",
            title = "Protected Trades",
            subtitle = "Escrow-verified order ledger",
            badge = if (activeTradesCount > 0) "$activeTradesCount active" else "Secure",
            icon = Icons.Rounded.Handshake,
            accent = ops.completed,
            container = ops.completedContainer,
            onClick = { onOpenMarket(2) },
        ),
        HomeFeatureItem(
            id = "ads",
            title = "Ad Studio",
            subtitle = "Sponsored promos & AI copy",
            badge = if (activeMyAdsCount > 0) "$activeMyAdsCount live" else "Launch",
            icon = Icons.Rounded.Campaign,
            accent = ops.high,
            container = ops.highContainer,
            onClick = { onOpenAdsTrust(0) },
        ),
        HomeFeatureItem(
            id = "security",
            title = "Trust & Security",
            subtitle = "Reports, copyright & safeguards",
            badge = if (openReportsCount > 0) "$openReportsCount open" else "Protected",
            icon = Icons.Rounded.Shield,
            accent = if (openReportsCount > 0) ops.critical else ops.completed,
            container = if (openReportsCount > 0) ops.criticalContainer else ops.completedContainer,
            onClick = { onOpenAdsTrust(1) },
        ),
        HomeFeatureItem(
            id = "feedback",
            title = "Member Feedback",
            subtitle = "Comment & vote where to improve",
            badge = if (commentsCount > 0) "$commentsCount ideas" else "Voice",
            icon = Icons.Rounded.Forum,
            accent = ops.inProgress,
            container = ops.inProgressContainer,
            onClick = { onOpenFeedback(0) },
        ),
        HomeFeatureItem(
            id = "modernize",
            title = "Modernize Lab",
            subtitle = "AI consensus & live modern UX",
            badge = if (roadmapCount > 0) "$roadmapCount plans" else "AI Lab",
            icon = Icons.Rounded.RocketLaunch,
            accent = MaterialTheme.colorScheme.primary,
            container = MaterialTheme.colorScheme.primaryContainer,
            onClick = { onOpenFeedback(1) },
        ),
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { _ ->
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 680.dp
            val maxContentWidth = if (isWide) 980.dp else 600.dp
            val columns = if (isWide) 4 else 2

            // Atmospheric top flight-line banner decoded asynchronously
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp),
            ) {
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
                                colors = listOf(
                                    ops.bannerScrimTop,
                                    MaterialTheme.colorScheme.background.copy(alpha = 0.85f),
                                    MaterialTheme.colorScheme.background,
                                ),
                            ),
                        ),
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = maxContentWidth)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Header
                item(key = "home_header") {
                    val firstLetter = displayName.firstOrNull()?.uppercase() ?: "G"
                    Row(
                        modifier = Modifier
                            .statusBarsPadding()
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            IconicSectionLabel(
                                icon = Icons.Rounded.GraphicEq,
                                text = stringResource(R.string.brand_org),
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "Ghost Line Hub",
                                style = MaterialTheme.typography.displaySmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "All tools in one command deck",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onToggleTheme(!isDarkTheme) },
                                modifier = Modifier.testTag("home_theme_toggle"),
                            ) {
                                Icon(
                                    imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                    contentDescription = stringResource(R.string.cd_toggle_theme),
                                    tint = MaterialTheme.colorScheme.onBackground,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable(role = Role.Button, onClick = { showAccountDialog = true })
                                    .testTag("home_account_avatar"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = firstLetter,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Returning Member + Live Online/Offline + Share/Stores Status Strip
                item(key = "home_status_strip") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconicBadgePill(
                            icon = if (isOnline) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                            text = if (isOnline) "Online" else "Offline Cache",
                            containerColor = if (isOnline) ops.completedContainer else ops.pendingContainer,
                            contentColor = if (isOnline) ops.completed else ops.pending,
                        )
                        if (memberSnapshot.hasLoggedInBefore) {
                            IconicBadgePill(
                                icon = Icons.Rounded.VerifiedUser,
                                text = if (memberSnapshot.isReturning) "Returning · #${memberSnapshot.loginCount}" else "New Member",
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, ops.cardBorder),
                            onClick = { showDistributionSheet = true },
                            modifier = Modifier.testTag("home_get_app_chip"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = "Get app and store platforms",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "Get App",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }

                // Live Snapshot Metrics Strip
                item(key = "home_snapshot") {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ops.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            HomePulsePill(
                                icon = Icons.Rounded.Checklist,
                                label = "TASKS",
                                value = openTasksCount.toString(),
                                color = ops.inProgress,
                                onClick = onOpenTasks,
                                modifier = Modifier.weight(1f),
                            )
                            HomePulsePill(
                                icon = Icons.Rounded.Paid,
                                label = "ROYALTIES",
                                value = formatMoneyCents(netRoyaltyCents, primaryCurrency),
                                color = ops.completed,
                                onClick = onOpenRoyalties,
                                modifier = Modifier.weight(1.25f),
                            )
                            HomePulsePill(
                                icon = Icons.Rounded.Storefront,
                                label = "MARKET",
                                value = activeListingsCount.toString(),
                                color = ops.pending,
                                onClick = { onOpenMarket(0) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // Universal Payment Methods Banner
                item(key = "home_payments_banner") {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        tonalElevation = 2.dp,
                        onClick = onOpenPayments,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_payments_banner"),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(44.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                                contentDescription = "Banks, Mobile Money and Cards",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(22.dp),
                                            )
                                        }
                                    }
                                    Column {
                                        Text(
                                            text = "Banks, MoMo & Cards",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "All banks · MTN, Airtel, Zamtel & more · Cards",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                    ) {
                                        Text(
                                            text = if (savedPaymentsCount > 0) "$savedPaymentsCount saved" else "Add",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = "Open payment wallet",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                IconicBadgePill(
                                    icon = Icons.Rounded.PhoneAndroid,
                                    text = "MTN · Airtel · Zamtel",
                                    containerColor = ops.pendingContainer,
                                    contentColor = ops.pending,
                                )
                                IconicBadgePill(
                                    icon = Icons.Rounded.AccountBalance,
                                    text = "All Banks",
                                    containerColor = ops.inProgressContainer,
                                    contentColor = ops.inProgress,
                                )
                                IconicBadgePill(
                                    icon = Icons.Rounded.CreditCard,
                                    text = "Cards",
                                    containerColor = ops.completedContainer,
                                    contentColor = ops.completed,
                                )
                            }
                        }
                    }
                }

                // Share & Earn K10 Referral Banner
                item(key = "home_referrals_banner") {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = ops.completedContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, ops.completed.copy(alpha = 0.45f)),
                        onClick = onOpenReferrals,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_referrals_banner"),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = ops.completedContainer,
                                    modifier = Modifier.size(44.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.CardGiftcard,
                                            contentDescription = "Share and earn K10",
                                            tint = ops.completed,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "Share & Earn K10",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = if (referralPendingCount > 0) {
                                            "Code ${referralsViewModel.myReferralCode} · $referralAccessedCount/5 accessed ($referralPendingCount pending)"
                                        } else {
                                            "Code ${referralsViewModel.myReferralCode} · $referralAccessedCount/5 accessed · MoMo or Bank"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = ops.completed.copy(alpha = 0.16f),
                                ) {
                                    Text(
                                        text = "K10",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = ops.completed,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = "Open referral rewards",
                                    tint = ops.completed,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                // Section Title
                item(key = "features_title") {
                    IconicSectionLabel(
                        icon = Icons.Rounded.Apps,
                        text = "ALL FEATURES (${features.size})",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                // Iconic Feature Grid
                item(key = "features_grid") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        features.chunked(columns).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                rowItems.forEach { feature ->
                                    IconicFeatureCard(
                                        item = feature,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                repeat(columns - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                // Sponsored Spotlight (only if an active public ad exists and Focus Mode is off)
                if (spotlightAd != null && !hideSponsoredSpotlights) {
                    item(key = "home_sponsored") {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                IconicBadgePill(
                                    icon = Icons.Rounded.Campaign,
                                    text = "SPONSORED · ${spotlightAd.advertiserName.uppercase()}",
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.primary,
                                )
                                Text(spotlightAd.headline, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = spotlightAd.bodyCopy,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                OutlinedButton(
                                    onClick = {
                                        hubViewModel.recordAdClick(spotlightAd.id)
                                        if (spotlightAd.ctaUrl.isNotBlank()) {
                                            openSafePlatformUrl(context, spotlightAd.ctaUrl)
                                        } else {
                                            onOpenMarket(0)
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Text(spotlightAd.ctaLabel)
                                    Spacer(Modifier.width(6.dp))
                                    Icon(
                                        imageVector = if (spotlightAd.ctaUrl.isNotBlank()) Icons.Rounded.OpenInNew else Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCopilotSheet) {
        AiAssistSheet(
            task = null,
            replyState = aiReplyState,
            planState = aiPlanState,
            initialMode = AiAssistMode.CONVERSATION,
            onDismiss = { showCopilotSheet = false },
            onGenerateReplies = taskViewModel::generateConversationReplies,
            onGeneratePlan = taskViewModel::generateTaskCompletionPlan,
            onSaveDraft = taskViewModel::saveAiDraftToTask,
            onUpdateTaskStatus = { task, newStatus: TaskStatus ->
                taskViewModel.setTaskStatus(task, newStatus)
            },
        )
    }

    if (showAccountDialog) {
        AccountDialog(
            displayName = displayName,
            email = email,
            isDarkTheme = isDarkTheme,
            onToggleTheme = onToggleTheme,
            onSignOut = {
                showAccountDialog = false
                onSignOut()
            },
            onDismiss = { showAccountDialog = false },
            memberSnapshot = memberSnapshot,
            isOnline = isOnline,
            onOpenDistribution = { showDistributionSheet = true },
            onOpenPublisherConsole = onOpenPublisherConsole,
        )
    }

    if (showDistributionSheet) {
        AppDistributionSheet(onDismiss = { showDistributionSheet = false })
    }
}

@Composable
private fun HomePulsePill(
    icon: ImageVector,
    label: String,
    value: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        onClick = onClick,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(13.dp))
                Text(label, style = MaterialTheme.typography.labelSmall, color = color, maxLines = 1)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun IconicFeatureCard(
    item: HomeFeatureItem,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, GhostLineTheme.opsColors.cardBorder),
        tonalElevation = 2.dp,
        onClick = item.onClick,
        modifier = modifier.testTag("home_feature_${item.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = item.container,
                    border = BorderStroke(1.dp, item.accent.copy(alpha = 0.4f)),
                    modifier = Modifier.size(46.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.title,
                            tint = item.accent,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = item.accent.copy(alpha = 0.14f),
                ) {
                    Text(
                        text = item.badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = item.accent,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

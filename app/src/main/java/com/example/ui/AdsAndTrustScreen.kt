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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdsClick
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AdCampaign
import com.example.data.AdStatus
import com.example.data.PaymentRail
import com.example.data.SecurityReport
import com.example.data.SecurityReportStatus
import com.example.data.formatMoneyCents
import com.example.ui.components.AdEditorSheet
import com.example.ui.components.CompactSelectChip
import com.example.ui.components.ErrorDeckState
import com.example.ui.components.IconicBadgePill
import com.example.ui.components.IconicSectionLabel
import com.example.ui.components.SecurityReportSheet
import com.example.ui.components.icon
import com.example.ui.theme.GhostLineTheme
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun AdsAndTrustScreen(
    hubViewModel: HubViewModel,
    displayName: String,
    email: String,
    isDarkTheme: Boolean,
    onToggleTheme: (Boolean) -> Unit,
    onSignOut: () -> Unit,
    initialTab: Int = 0,
    tabJumpNonce: Int = 0,
    modifier: Modifier = Modifier,
) {
    val myAdsState by hubViewModel.myAdsState.collectAsStateWithLifecycle()
    val reportsState by hubViewModel.reportsState.collectAsStateWithLifecycle()
    val adCopyState by hubViewModel.adCopyState.collectAsStateWithLifecycle()
    val isMutating by hubViewModel.isMutating.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by remember(initialTab, tabJumpNonce) { mutableIntStateOf(initialTab) } // 0 = Ad Studio, 1 = Security & Trust
    var showAdEditor by remember { mutableStateOf(false) }
    var showReportSheet by remember { mutableStateOf(false) }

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
                    if (selectedTab == 0) {
                        hubViewModel.clearAdCopyDraft()
                        showAdEditor = true
                    } else {
                        showReportSheet = true
                    }
                },
                icon = {
                    Icon(
                        imageVector = if (selectedTab == 0) Icons.Rounded.Add else Icons.Rounded.Security,
                        contentDescription = null,
                    )
                },
                text = {
                    Text(
                        text = if (selectedTab == 0) "New Ad" else "File Report",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.testTag(if (selectedTab == 0) "fab_new_ad" else "fab_file_report"),
            )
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
                            icon = Icons.Rounded.Shield,
                            text = "PROMOTIONS & PROTECTION",
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text("Ads & Security", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.onBackground)
                        Text(
                            text = "Launch sponsored campaigns with AI copy and protect your rights & trades.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                item(key = "tabs") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CompactSelectChip(
                            label = "Ad Studio",
                            selected = selectedTab == 0,
                            icon = Icons.Rounded.Campaign,
                            onClick = { selectedTab = 0 },
                        )
                        CompactSelectChip(
                            label = "Trust & Security",
                            selected = selectedTab == 1,
                            icon = Icons.Rounded.Security,
                            onClick = { selectedTab = 1 },
                        )
                    }
                }

                if (selectedTab == 0) {
                    when (val s = myAdsState) {
                        is UiState.Loading -> item(key = "ad_load") {
                            Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                        }
                        is UiState.Error -> item(key = "ad_err") {
                            ErrorDeckState(message = s.message, onRetry = hubViewModel::refreshAll)
                        }
                        is UiState.Success -> {
                            val ads = s.data
                            val activeCount = ads.count { it.parsedStatus == AdStatus.ACTIVE }
                            val totalClicks = ads.sumOf { it.clicksCount }
                            val budgetCur = ads.firstOrNull()?.currency ?: "USD"
                            val totalBudget = ads.filter { it.currency == budgetCur }.sumOf { it.budgetCents }

                            item(key = "ad_summary") {
                                Surface(
                                    shape = MaterialTheme.shapes.large,
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, GhostLineTheme.opsColors.cardBorder),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        AdStatColumn(Icons.Rounded.PlayCircle, "ACTIVE", activeCount.toString(), GhostLineTheme.opsColors.completed)
                                        AdStatColumn(Icons.Rounded.AccountBalanceWallet, "BUDGET", formatMoneyCents(totalBudget, budgetCur), MaterialTheme.colorScheme.primary)
                                        AdStatColumn(Icons.Rounded.AdsClick, "CLICKS", totalClicks.toString(), GhostLineTheme.opsColors.pending)
                                    }
                                }
                            }

                            if (ads.isEmpty()) {
                                item(key = "ad_empty") {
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
                                            Icon(Icons.Rounded.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(38.dp))
                                            Text("No Ad Campaigns Yet", style = MaterialTheme.typography.titleLarge)
                                            Text(
                                                text = "Promote your music, artwork, merch, or business services directly inside the Ghost Line Marketplace with AI-assisted ad copy.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            Button(onClick = { hubViewModel.clearAdCopyDraft(); showAdEditor = true }) {
                                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(8.dp))
                                                Text("Launch First Ad")
                                            }
                                        }
                                    }
                                }
                            } else {
                                items(items = ads, key = { it.id }) { ad ->
                                    AdCampaignCard(
                                        ad = ad,
                                        onToggleStatus = {
                                            val next = if (ad.parsedStatus == AdStatus.ACTIVE) AdStatus.PAUSED else AdStatus.ACTIVE
                                            hubViewModel.setAdStatus(ad.id, next)
                                        },
                                        onDelete = { hubViewModel.deleteAdCampaign(ad.id) },
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Security Posture Checklist
                    item(key = "security_posture") {
                        val ops = GhostLineTheme.opsColors
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, ops.completed.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = ops.completed)
                                    Text("Active Security Protections", style = MaterialTheme.typography.titleMedium)
                                }
                                SecurityCheckRow("Verified Google Sign-In Session", email.ifBlank { displayName })
                                SecurityCheckRow("Firebase App Check Protection", "API requests verified before access")
                                SecurityCheckRow("Strict Database Access Isolation", "Private royalties & reports locked to your UID")
                                SecurityCheckRow("Immutable Trade Ledger & Escrow Locks", "Prices & parties cannot change after offer creation")
                                SecurityCheckRow("Safe HTTPS Link Validation", "Unsafe URL schemes blocked across all forms")
                            }
                        }
                    }

                    // Account Controls
                    item(key = "account_card") {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, GhostLineTheme.opsColors.cardBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(displayName, style = MaterialTheme.typography.titleSmall)
                                    if (email.isNotBlank()) {
                                        Text(email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                Row {
                                    IconButton(onClick = { onToggleTheme(!isDarkTheme) }) {
                                        Icon(
                                            imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                            contentDescription = "Toggle theme",
                                        )
                                    }
                                    IconButton(onClick = onSignOut, modifier = Modifier.testTag("security_sign_out_button")) {
                                        Icon(Icons.Rounded.Logout, contentDescription = "Sign out", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }

                    item(key = "reports_header") {
                        IconicSectionLabel(
                            icon = Icons.Rounded.Security,
                            text = "YOUR SECURITY & DISPUTE REPORTS",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    when (val r = reportsState) {
                        is UiState.Loading -> item(key = "rep_load") {
                            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                        }
                        is UiState.Error -> item(key = "rep_err") {
                            ErrorDeckState(message = r.message, onRetry = hubViewModel::refreshAll)
                        }
                        is UiState.Success -> {
                            if (r.data.isEmpty()) {
                                item(key = "rep_empty") {
                                    Surface(
                                        shape = MaterialTheme.shapes.medium,
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, GhostLineTheme.opsColors.cardBorder),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = "No disputes or security reports filed. Tap File Report to document a copyright claim, royalty dispute, or suspicious trade.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(16.dp),
                                        )
                                    }
                                }
                            } else {
                                items(items = r.data, key = { it.id }) { report ->
                                    SecurityReportCard(
                                        report = report,
                                        onToggleResolve = {
                                            val next = if (report.parsedStatus == SecurityReportStatus.RESOLVED) SecurityReportStatus.OPEN else SecurityReportStatus.RESOLVED
                                            hubViewModel.updateReportStatus(report.id, next)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdEditor) {
        AdEditorSheet(
            defaultBusinessName = displayName,
            aiDraftState = adCopyState,
            isSaving = isMutating,
            onDismiss = { showAdEditor = false },
            onGenerateAiCopy = hubViewModel::generateAdCopy,
            onLaunch = { input ->
                hubViewModel.createAdCampaign(input) { ok ->
                    if (ok) showAdEditor = false
                }
            },
        )
    }

    if (showReportSheet) {
        SecurityReportSheet(
            isSaving = isMutating,
            onDismiss = { showReportSheet = false },
            onSubmit = { input ->
                hubViewModel.submitSecurityReport(input) { ok ->
                    if (ok) showReportSheet = false
                }
            },
        )
    }
}

@Composable
private fun AdStatColumn(icon: ImageVector, label: String, value: String, color: Color) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
            color = color,
        )
    }
}

@Composable
private fun AdCampaignCard(
    ad: AdCampaign,
    onToggleStatus: () -> Unit,
    onDelete: () -> Unit,
) {
    val ops = GhostLineTheme.opsColors
    val color = if (ad.parsedStatus == AdStatus.ACTIVE) ops.completed else ops.pending
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ops.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                IconicBadgePill(
                    icon = ad.parsedStatus.icon(),
                    text = ad.parsedStatus.label.uppercase(),
                    containerColor = color.copy(alpha = 0.14f),
                    contentColor = color,
                )
                Text(ad.formattedBudget, style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold))
            }
            Text(ad.headline, style = MaterialTheme.typography.titleMedium)
            Text(ad.bodyCopy, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                IconicSectionLabel(icon = ad.parsedPlacement.icon(), text = ad.parsedPlacement.label, color = MaterialTheme.colorScheme.onSurfaceVariant)
                IconicSectionLabel(icon = Icons.Rounded.AdsClick, text = "${ad.clicksCount} clicks", color = MaterialTheme.colorScheme.primary)
            }
            if (ad.fundingProvider.isNotBlank()) {
                IconicSectionLabel(
                    icon = PaymentRail.fromKey(ad.fundingRail).icon(),
                    text = "Funded via ${ad.fundingProvider}",
                    color = ops.completed,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(onClick = onToggleStatus) {
                    Icon(
                        imageVector = if (ad.parsedStatus == AdStatus.ACTIVE) Icons.Rounded.PauseCircle else Icons.Rounded.PlayCircle,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (ad.parsedStatus == AdStatus.ACTIVE) "Pause Ad" else "Activate Ad")
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete ad", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun SecurityCheckRow(title: String, detail: String) {
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = GhostLineTheme.opsColors.completed, modifier = Modifier.size(18.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SecurityReportCard(
    report: SecurityReport,
    onToggleResolve: () -> Unit,
) {
    val ops = GhostLineTheme.opsColors
    val badgeColor = if (report.parsedStatus == SecurityReportStatus.RESOLVED) ops.completed else ops.pending
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ops.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                IconicSectionLabel(
                    icon = report.parsedType.icon(),
                    text = report.parsedType.label.uppercase(),
                    color = MaterialTheme.colorScheme.primary,
                )
                IconicBadgePill(
                    icon = report.parsedStatus.icon(),
                    text = report.parsedStatus.label.uppercase(),
                    containerColor = badgeColor.copy(alpha = 0.14f),
                    contentColor = badgeColor,
                )
            }
            Text(report.subject, style = MaterialTheme.typography.titleSmall)
            Text(report.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
            if (report.referenceId.isNotBlank()) {
                Text("Ref: ${report.referenceId}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedButton(onClick = onToggleResolve) {
                Icon(
                    imageVector = if (report.parsedStatus == SecurityReportStatus.RESOLVED) Icons.Rounded.Replay else Icons.Rounded.TaskAlt,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(if (report.parsedStatus == SecurityReportStatus.RESOLVED) "Reopen Report" else "Mark Resolved")
            }
        }
    }
}

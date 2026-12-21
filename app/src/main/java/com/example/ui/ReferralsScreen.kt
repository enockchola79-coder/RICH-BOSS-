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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppDistributionInfo
import com.example.data.PaymentAccount
import com.example.data.PaymentBounds
import com.example.data.PaymentProviders
import com.example.data.PaymentRail
import com.example.data.ReferralPayoutClaim
import com.example.data.ReferralPayoutInput
import com.example.data.ReferralPayoutStatus
import com.example.data.ReferralRedemption
import com.example.data.ReferralRules
import com.example.data.sanitizeMaskedPaymentRef
import com.example.ui.components.CompactSelectChip
import com.example.ui.components.ErrorDeckState
import com.example.ui.components.IconicBadgePill
import com.example.ui.components.IconicSectionLabel
import com.example.ui.components.copyTextToClipboard
import com.example.ui.components.icon
import com.example.ui.components.shareTextToPlatform
import com.example.ui.theme.GhostLineTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.text.DateFormat

@Composable
fun ReferralsScreen(
    viewModel: ReferralsViewModel,
    paymentAccountsViewModel: PaymentAccountsViewModel,
    defaultAccountHolder: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val ops = GhostLineTheme.opsColors
    val snackbarHostState = remember { SnackbarHostState() }

    val redemptionsState by viewModel.incomingRedemptionsState.collectAsStateWithLifecycle()
    val myRedemptionState by viewModel.myRedemptionState.collectAsStateWithLifecycle()
    val payoutsState by viewModel.payoutClaimsState.collectAsStateWithLifecycle()
    val savedAccountsState by paymentAccountsViewModel.accountsState.collectAsStateWithLifecycle()
    val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()

    var redeemCodeText by remember { mutableStateOf("") }
    var showClaimSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it) }
    }

    val allInvitees = (redemptionsState as? UiState.Success)?.data.orEmpty()
    val claims = (payoutsState as? UiState.Success)?.data.orEmpty()
    val claimedUids = remember(claims) { claims.flatMap { it.inviteeUids }.toSet() }
    val unclaimedAccessedCount = remember(allInvitees, claimedUids) {
        allInvitees.count { it.appAccessed && it.inviteeUid !in claimedUids }
    }
    val pendingAccessCount = remember(allInvitees, claimedUids) {
        allInvitees.count { !it.appAccessed && it.inviteeUid !in claimedUids }
    }
    val progressFraction = (unclaimedAccessedCount.coerceAtMost(ReferralRules.REQUIRED_INVITES).toFloat()) /
        ReferralRules.REQUIRED_INVITES.toFloat()
    val canClaimK10 = unclaimedAccessedCount >= ReferralRules.REQUIRED_INVITES

    val eligibleSavedAccounts = (savedAccountsState as? UiState.Success)?.data.orEmpty()
        .filter { it.parsedRail == PaymentRail.MOBILE_MONEY || it.parsedRail == PaymentRail.BANK_TRANSFER }

    val shareMessage = "Join me on Ghost Line Ltd Pilot Task App! Access the app here: ${AppDistributionInfo.SHARED_APP_URL} and sign in with my referral code ${viewModel.myReferralCode} inside Share & Earn K10."

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding(),
            )
        },
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 860.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 48.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Header
                item(key = "ref_header") {
                    Row(
                        modifier = Modifier
                            .statusBarsPadding()
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("referrals_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            IconicSectionLabel(
                                icon = Icons.Rounded.CardGiftcard,
                                text = "GHOST LINE SHARE REWARDS",
                                color = ops.completed,
                            )
                            Text(
                                text = "Share & Earn K10",
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                // Your Unique Referral Code Hero Card
                item(key = "ref_code_card") {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconicSectionLabel(
                                    icon = Icons.Rounded.Redeem,
                                    text = "YOUR INVITE CODE",
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                IconicBadgePill(
                                    icon = Icons.Rounded.Paid,
                                    text = "K10 / 5 INVITES",
                                    containerColor = ops.completedContainer,
                                    contentColor = ops.completed,
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = viewModel.myReferralCode,
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.testTag("my_referral_code_text"),
                                    )
                                    IconButton(
                                        onClick = {
                                            copyTextToClipboard(
                                                context = context,
                                                label = "Ghost Line Referral Code",
                                                text = viewModel.myReferralCode,
                                            )
                                        },
                                        modifier = Modifier.testTag("copy_referral_code_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = "Copy referral code",
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }

                            Text(
                                text = "Share your code with 5 unique individuals. Earnings only count after each person accesses the Ghost Line app and signs in with your code — unlocking a K10.00 payout request to Mobile Money (MTN, Airtel, Zamtel, etc.) or any Bank Account.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = {
                                        shareTextToPlatform(
                                            context = context,
                                            text = shareMessage,
                                            chooserTitle = "Share Ghost Line & Earn K10",
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("share_referral_button"),
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Share to 5 Friends")
                                }
                                OutlinedButton(
                                    onClick = {
                                        copyTextToClipboard(
                                            context = context,
                                            label = "Ghost Line Invite Message",
                                            text = shareMessage,
                                        )
                                    },
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Copy")
                                }
                            }
                        }
                    }
                }

                // 5-Friend Progress & K10 Claim Card
                item(key = "ref_progress_card") {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (canClaimK10) 1.5.dp else 1.dp,
                            color = if (canClaimK10) ops.completed else ops.cardBorder,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconicSectionLabel(
                                    icon = Icons.Rounded.GroupAdd,
                                    text = "APP-ACCESSED INVITES",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "${unclaimedAccessedCount.coerceAtMost(ReferralRules.REQUIRED_INVITES)} / ${ReferralRules.REQUIRED_INVITES}",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = if (canClaimK10) ops.completed else MaterialTheme.colorScheme.primary,
                                )
                            }

                            LinearProgressIndicator(
                                progress = { progressFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(6.dp)),
                                color = if (canClaimK10) ops.completed else MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            )

                            if (pendingAccessCount > 0) {
                                IconicBadgePill(
                                    icon = Icons.Rounded.HourglassTop,
                                    text = "$pendingAccessCount AWAITING APP ACCESS",
                                    containerColor = ops.pendingContainer,
                                    contentColor = ops.pending,
                                )
                            }

                            Text(
                                text = if (canClaimK10) {
                                    "Reward unlocked! All 5 invited members have accessed the app. Submit your K10.00 Mobile Money or Bank payout claim below."
                                } else {
                                    val left = ReferralRules.REQUIRED_INVITES - unclaimedAccessedCount
                                    "Earnings count only after each person accesses the app. $left more friend${if (left == 1) "" else "s"} need to open and sign in with your code to unlock K10.00."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (canClaimK10) ops.completed else MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            Button(
                                onClick = { showClaimSheet = true },
                                enabled = canClaimK10 && !isMutating,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("claim_k10_button"),
                            ) {
                                Icon(
                                    imageVector = if (canClaimK10) Icons.Rounded.Paid else Icons.Rounded.Lock,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (canClaimK10) "Claim K10.00 Payout" else "Unlock After 5 Access the App",
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "Disbursement note: Claims queue as Pending Disbursement for Ghost Line Ltd treasury verification and payout via Mobile Money or Bank transfer. Live instant deposits require connecting a licensed payment processor.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }
                    }
                }

                // Enter a Friend's Code Card
                item(key = "ref_redeem_card") {
                    val myRedemption = (myRedemptionState as? UiState.Success)?.data
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ops.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            IconicSectionLabel(
                                icon = Icons.Rounded.VerifiedUser,
                                text = "REDEEM A FRIEND'S CODE",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (myRedemption != null && myRedemption.appAccessed) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = ops.completed, modifier = Modifier.size(20.dp))
                                    Text(
                                        text = "You accessed the app with code ${myRedemption.code}. Your friend's K10.00 progress is now credited.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ops.completed,
                                    )
                                }
                            } else if (myRedemption != null) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(Icons.Rounded.HourglassTop, contentDescription = null, tint = ops.pending, modifier = Modifier.size(20.dp))
                                        Text(
                                            text = "Code ${myRedemption.code} is registered. Confirm your app access so your friend's earning unlocks.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ops.pending,
                                        )
                                    }
                                    Button(
                                        onClick = viewModel::confirmMyAccess,
                                        enabled = !isMutating,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("confirm_referral_access_button"),
                                    ) {
                                        Text("Confirm App Access")
                                    }
                                }
                            } else {
                                Text(
                                    text = "Invited by a member? Enter their GL-XXXXXX code now that you have accessed the app to credit their K10.00 goal.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    OutlinedTextField(
                                        value = redeemCodeText,
                                        onValueChange = { redeemCodeText = it.uppercase().take(9) },
                                        placeholder = { Text("GL-XXXXXX") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("redeem_code_input"),
                                    )
                                    Button(
                                        onClick = {
                                            viewModel.redeemCode(redeemCodeText) { ok ->
                                                if (ok) redeemCodeText = ""
                                            }
                                        },
                                        enabled = redeemCodeText.trim().length == 9 && !isMutating,
                                        modifier = Modifier
                                            .height(52.dp)
                                            .testTag("redeem_code_submit_button"),
                                    ) {
                                        Text("Apply")
                                    }
                                }
                            }
                        }
                    }
                }

                // Payout Claims History
                if (claims.isNotEmpty()) {
                    item(key = "ref_claims_title") {
                        IconicSectionLabel(
                            icon = Icons.Rounded.AccountBalanceWallet,
                            text = "YOUR K10.00 PAYOUT CLAIMS (${claims.size})",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    items(items = claims, key = { it.id }) { claim ->
                        PayoutClaimCard(claim = claim)
                    }
                }

                // Invites List
                item(key = "ref_invites_title") {
                    val totalAccessed = allInvitees.count { it.appAccessed }
                    val totalPending = allInvitees.count { !it.appAccessed }
                    val title = if (totalPending > 0) {
                        "INVITES ($totalAccessed ACCESSED · $totalPending PENDING)"
                    } else {
                        "INVITES ($totalAccessed ACCESSED)"
                    }
                    IconicSectionLabel(
                        icon = Icons.Rounded.GroupAdd,
                        text = title,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                when (val s = redemptionsState) {
                    is UiState.Loading -> item(key = "ref_load") {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    is UiState.Error -> item(key = "ref_err") {
                        ErrorDeckState(message = s.message, onRetry = viewModel::retry)
                    }
                    is UiState.Success -> {
                        if (s.data.isEmpty()) {
                            item(key = "ref_empty") {
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, ops.cardBorder),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = "No invited members have accessed the app with your code yet. Share ${viewModel.myReferralCode} — each friend counts once they open and sign in.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp),
                                    )
                                }
                            }
                        } else {
                            items(items = s.data, key = { it.id }) { item ->
                                RedemptionRowCard(item = item, isClaimed = item.inviteeUid in claimedUids)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClaimSheet) {
        ClaimK10Sheet(
            savedAccounts = eligibleSavedAccounts,
            defaultAccountHolder = defaultAccountHolder,
            isSaving = isMutating,
            onDismiss = { showClaimSheet = false },
            onSubmit = { input ->
                viewModel.claimK10Reward(input) { ok ->
                    if (ok) showClaimSheet = false
                }
            },
        )
    }
}

@Composable
private fun RedemptionRowCard(item: ReferralRedemption, isClaimed: Boolean) {
    val ops = GhostLineTheme.opsColors
    val displayDate = (if (item.appAccessed) item.appAccessedAt else item.createdAt)?.toDate()?.let {
        DateFormat.getDateInstance(DateFormat.MEDIUM).format(it)
    } ?: "Just now"
    val accessed = item.appAccessed

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (accessed) ops.cardBorder else ops.pending.copy(alpha = 0.45f),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = if (accessed) Icons.Rounded.CheckCircle else Icons.Rounded.HourglassTop,
                    contentDescription = if (accessed) "App accessed" else "Pending app access",
                    tint = if (accessed) ops.completed else ops.pending,
                    modifier = Modifier.size(20.dp),
                )
                Column {
                    Text(
                        text = item.inviteeName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (accessed) {
                            "Accessed app with ${item.code} · $displayDate"
                        } else {
                            "Code ${item.code} · Awaiting app access"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (accessed) MaterialTheme.colorScheme.onSurfaceVariant else ops.pending,
                    )
                }
            }
            when {
                !accessed -> IconicBadgePill(
                    icon = Icons.Rounded.HourglassTop,
                    text = "PENDING",
                    containerColor = ops.pendingContainer,
                    contentColor = ops.pending,
                )
                isClaimed -> IconicBadgePill(
                    icon = Icons.Rounded.Paid,
                    text = "CLAIMED",
                    containerColor = ops.completedContainer,
                    contentColor = ops.completed,
                )
                else -> IconicBadgePill(
                    icon = Icons.Rounded.VerifiedUser,
                    text = "ACCESSED",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun PayoutClaimCard(claim: ReferralPayoutClaim) {
    val ops = GhostLineTheme.opsColors
    val accent = when (claim.parsedStatus) {
        ReferralPayoutStatus.PAID -> ops.completed
        ReferralPayoutStatus.APPROVED -> MaterialTheme.colorScheme.primary
        ReferralPayoutStatus.PENDING_REVIEW -> ops.pending
        ReferralPayoutStatus.REJECTED -> ops.critical
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconicBadgePill(
                    icon = if (claim.parsedStatus == ReferralPayoutStatus.PAID) Icons.Rounded.CheckCircle else Icons.Rounded.HourglassTop,
                    text = claim.parsedStatus.label.uppercase(),
                    containerColor = accent.copy(alpha = 0.14f),
                    contentColor = accent,
                )
                Text(
                    text = claim.formattedReward,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = ops.completed,
                )
            }
            Text(
                text = "${claim.payoutProvider} · ${claim.maskedRef}",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            )
            Text(
                text = "Ref: ${claim.claimRef} · ${claim.accountHolder}",
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ClaimK10Sheet(
    savedAccounts: List<PaymentAccount>,
    defaultAccountHolder: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (ReferralPayoutInput) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var rail by remember { mutableStateOf(PaymentRail.MOBILE_MONEY) }
    var provider by remember { mutableStateOf(PaymentProviders.MOBILE_MONEY.first()) }
    var accountHolder by remember { mutableStateOf(defaultAccountHolder) }
    var rawRef by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val providers = if (rail == PaymentRail.MOBILE_MONEY) PaymentProviders.MOBILE_MONEY else PaymentProviders.BANKS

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
                    Icon(Icons.Rounded.Paid, contentDescription = null, tint = GhostLineTheme.opsColors.completed)
                    Text("Claim K10.00 Payout", style = MaterialTheme.typography.headlineSmall)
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
                    Text(errorText.orEmpty(), color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(12.dp))
                }
            }

            if (savedAccounts.isNotEmpty()) {
                IconicSectionLabel(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    text = "USE SAVED ACCOUNT",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    savedAccounts.forEach { acc ->
                        CompactSelectChip(
                            label = "${acc.provider} · ${acc.maskedRef}",
                            selected = provider == acc.provider && rawRef == acc.maskedRef,
                            icon = acc.parsedRail.icon(),
                            onClick = {
                                rail = acc.parsedRail
                                provider = acc.provider
                                accountHolder = acc.accountHolder
                                rawRef = acc.maskedRef
                                errorText = null
                            },
                        )
                    }
                }
            }

            IconicSectionLabel(icon = Icons.Rounded.AccountBalance, text = "Payout Channel")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CompactSelectChip(
                    label = "Mobile Money",
                    selected = rail == PaymentRail.MOBILE_MONEY,
                    icon = Icons.Rounded.PhoneAndroid,
                    onClick = {
                        rail = PaymentRail.MOBILE_MONEY
                        provider = PaymentProviders.MOBILE_MONEY.first()
                    },
                )
                CompactSelectChip(
                    label = "Bank Account",
                    selected = rail == PaymentRail.BANK_TRANSFER,
                    icon = Icons.Rounded.AccountBalance,
                    onClick = {
                        rail = PaymentRail.BANK_TRANSFER
                        provider = PaymentProviders.BANKS.first()
                    },
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                providers.forEach { p ->
                    CompactSelectChip(
                        label = p,
                        selected = provider == p,
                        onClick = { provider = p },
                    )
                }
            }

            OutlinedTextField(
                value = provider,
                onValueChange = { if (it.length <= PaymentBounds.PROVIDER_MAX) provider = it },
                label = { Text(if (rail == PaymentRail.MOBILE_MONEY) "Mobile Money Network *" else "Bank Name *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = accountHolder,
                onValueChange = { if (it.length <= PaymentBounds.HOLDER_MAX) accountHolder = it },
                label = { Text("Account Holder Name *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = rawRef,
                onValueChange = { rawRef = it.take(40); errorText = null },
                label = {
                    Text(if (rail == PaymentRail.MOBILE_MONEY) "Mobile Money Number *" else "Bank Account Suffix (Auto-Masked) *")
                },
                placeholder = { Text(if (rail == PaymentRail.MOBILE_MONEY) "e.g., 0977 123 456" else "e.g., last 4 digits") },
                supportingText = {
                    val masked = if (rawRef.isBlank()) "" else sanitizeMaskedPaymentRef(rail, rawRef)
                    Text(if (masked.isNotBlank()) "Saved safely as: $masked" else "Never enter PINs, CVVs, or passwords.")
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Button(
                onClick = {
                    val masked = sanitizeMaskedPaymentRef(rail, rawRef)
                    when {
                        provider.trim().length < PaymentBounds.PROVIDER_MIN -> errorText = "Enter a provider or bank name."
                        accountHolder.trim().length < PaymentBounds.HOLDER_MIN -> errorText = "Enter the account holder name."
                        masked.length < PaymentBounds.REF_MIN -> errorText = "Enter a valid mobile number or bank suffix."
                        else -> onSubmit(
                            ReferralPayoutInput(
                                payoutRail = rail,
                                payoutProvider = provider.trim(),
                                accountHolder = accountHolder.trim(),
                                rawRef = rawRef,
                            )
                        )
                    }
                },
                enabled = !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("submit_k10_claim_button"),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Text("Submit K10.00 Payout Claim")
                }
            }
        }
    }
}

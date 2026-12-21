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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.PaymentBounds
import com.example.data.PaymentRail
import com.example.data.PublisherPayoutAccount
import com.example.data.PublisherPayoutInput
import com.example.data.PublisherVaultConfig
import com.example.data.computePublisherSummary
import com.example.data.formatMoneyMinor
import com.example.data.sanitizeMaskedPaymentRef
import com.example.ui.components.CompactSelectChip
import com.example.ui.components.ErrorDeckState
import com.example.ui.components.IconicBadgePill
import com.example.ui.components.IconicSectionLabel
import com.example.ui.components.icon
import com.example.ui.theme.GhostLineTheme
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun PublisherConsoleScreen(
    viewModel: PublisherViewModel,
    defaultHolderName: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ops = GhostLineTheme.opsColors
    val snackbarHostState = remember { SnackbarHostState() }

    val metricsState by viewModel.metricsState.collectAsStateWithLifecycle()
    val configState by viewModel.vaultConfigState.collectAsStateWithLifecycle()
    val accountsState by viewModel.payoutAccountsState.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    var showRateSheet by remember { mutableStateOf(false) }
    var showAddPayoutSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it) }
    }

    val metrics = (metricsState as? UiState.Success)?.data.orEmpty()
    val config = (configState as? UiState.Success)?.data ?: PublisherVaultConfig()
    val accounts = (accountsState as? UiState.Success)?.data.orEmpty()
    val summary = remember(metrics, config) { computePublisherSummary(metrics, config) }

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
                item(key = "pub_header") {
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
                            modifier = Modifier.testTag("publisher_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            IconicSectionLabel(
                                icon = Icons.Rounded.AdminPanelSettings,
                                text = "PRIVATE · PUBLISHER ONLY",
                                color = ops.critical,
                            )
                            Text(
                                text = "Publisher Console",
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconicBadgePill(
                            icon = Icons.Rounded.Lock,
                            text = "HIDDEN",
                            containerColor = ops.criticalContainer,
                            contentColor = ops.critical,
                        )
                    }
                }

                // Confidentiality Note
                item(key = "pub_lock_note") {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = ops.criticalContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, ops.critical.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = ops.critical,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "This console, all aggregate usage figures, and your masked payout vault are strictly locked to your verified publisher account. Regular members cannot see or access any of these screens or records.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                // Aggregate Live App Metrics
                item(key = "pub_metrics_header") {
                    IconicSectionLabel(
                        icon = Icons.Rounded.Analytics,
                        text = "LIVE APP USAGE & ACCESS METRICS",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                when (val ms = metricsState) {
                    is UiState.Loading -> item(key = "pub_metrics_load") {
                        Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    is UiState.Error -> item(key = "pub_metrics_err") {
                        ErrorDeckState(message = ms.message, onRetry = viewModel::retry)
                    }
                    is UiState.Success -> {
                        item(key = "pub_metrics_grid") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    PublisherStatCard(
                                        icon = Icons.Rounded.Download,
                                        label = "Downloads",
                                        value = summary.totalInstalls.toString(),
                                        accent = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.weight(1f),
                                    )
                                    PublisherStatCard(
                                        icon = Icons.Rounded.VerifiedUser,
                                        label = "Accessed",
                                        value = summary.accessedMembers.toString(),
                                        accent = ops.completed,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    PublisherStatCard(
                                        icon = Icons.Rounded.Schedule,
                                        label = "Time Spent",
                                        value = summary.formattedDuration,
                                        accent = ops.pending,
                                        modifier = Modifier.weight(1f),
                                    )
                                    PublisherStatCard(
                                        icon = Icons.Rounded.Subscriptions,
                                        label = "Paid Subs",
                                        value = "${summary.paidSubscribers} / ${metrics.size}",
                                        accent = ops.inProgress,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = "Total active sessions recorded across all members: ${summary.totalSessions}  ·  Free tier: ${summary.freeMembers}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(12.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Estimated Revenue Projection Card
                item(key = "pub_est_card") {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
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
                                    icon = Icons.Rounded.TrendingUp,
                                    text = "PROJECTED REVENUE MODEL",
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                IconicBadgePill(
                                    icon = Icons.Rounded.Info,
                                    text = "ESTIMATED ONLY",
                                    containerColor = ops.pendingContainer,
                                    contentColor = ops.pending,
                                )
                            }

                            Text(
                                text = formatMoneyMinor(summary.totalEstimatedCents, config.currency),
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = MaterialTheme.colorScheme.primary,
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                RevenueBreakdownRow(
                                    label = "Downloads (${summary.totalInstalls} × ${formatMoneyMinor(config.downloadRateCents, config.currency)})",
                                    value = formatMoneyMinor(summary.estimatedDownloadsCents, config.currency),
                                )
                                RevenueBreakdownRow(
                                    label = "Subscriptions (${summary.paidSubscribers} × ${formatMoneyMinor(config.subscriptionMonthlyCents, config.currency)}/mo)",
                                    value = formatMoneyMinor(summary.estimatedSubscriptionsCents, config.currency),
                                )
                                RevenueBreakdownRow(
                                    label = "Time spent (${summary.formattedDuration} @ ${formatMoneyMinor(config.hourlyEngagementRateCents, config.currency)}/hr)",
                                    value = formatMoneyMinor(summary.estimatedEngagementCents, config.currency),
                                )
                            }

                            OutlinedButton(
                                onClick = { showRateSheet = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("edit_publisher_rates_button"),
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Configure Estimate Rates")
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "Not deposited automatically: This calculator estimates potential value from live app usage. Real revenue requires connecting Google Play Billing (for paid downloads & subscriptions), Play Console payout rails, and Google AdMob (for compliant ad monetization of time spent).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }
                    }
                }

                // Private Masked Payout Vault
                item(key = "pub_vault_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconicSectionLabel(
                            icon = Icons.Rounded.AccountBalanceWallet,
                            text = "PRIVATE PAYOUT VAULT (${accounts.size})",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedButton(
                            onClick = { showAddPayoutSheet = true },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("add_publisher_payout_button"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Masked")
                        }
                    }
                }

                item(key = "pub_pci_notice") {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "PCI security safeguard: Store only masked mobile money numbers or last 4 digits of cards (e.g., Airtel Money, MTN MoMo, Airtel Pay Card). Full 16-digit card numbers, CVVs, and PINs are strictly rejected and never stored in the app.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                if (accounts.isEmpty()) {
                    item(key = "pub_vault_empty") {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, ops.cardBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "No masked payout destinations saved yet. Tap \"Add Masked\" to record your Airtel Money, MTN MoMo, Airtel Pay Card suffix, or Bank destination privately.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    }
                } else {
                    items(items = accounts, key = { it.id }) { account ->
                        PublisherPayoutCard(
                            account = account,
                            onDelete = { viewModel.deletePayoutAccount(account.id) },
                        )
                    }
                }

                // Go-Live Monetization Checklist
                item(key = "pub_golive_card") {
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
                                icon = Icons.Rounded.CheckCircle,
                                text = "LIVE MONETIZATION CHECKLIST",
                                color = ops.completed,
                            )
                            ChecklistStep(
                                title = "Google Play Console Merchant Profile",
                                detail = "Register your supported payout bank/account in Play Console to receive real download & subscription proceeds.",
                            )
                            ChecklistStep(
                                title = "Google Play Billing Library",
                                detail = "Wire paid downloads or recurring Supporter/Pro subscription SKUs so Google verifies and collects payments securely.",
                            )
                            ChecklistStep(
                                title = "Google AdMob & Data Safety Disclosure",
                                detail = "Monetize active screen time transparently with compliant ad units and accurate Play Store privacy disclosures.",
                            )
                        }
                    }
                }
            }
        }
    }

    if (showRateSheet) {
        EditPublisherRatesSheet(
            current = config,
            isSaving = isSaving,
            onDismiss = { showRateSheet = false },
            onSave = { updated ->
                viewModel.saveConfig(updated) { ok ->
                    if (ok) showRateSheet = false
                }
            },
        )
    }

    if (showAddPayoutSheet) {
        AddPublisherPayoutSheet(
            defaultHolderName = defaultHolderName,
            isSaving = isSaving,
            onDismiss = { showAddPayoutSheet = false },
            onSave = { input ->
                viewModel.addPayoutAccount(input) { ok ->
                    if (ok) showAddPayoutSheet = false
                }
            },
        )
    }
}

@Composable
private fun PublisherStatCard(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(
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
private fun RevenueBreakdownRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.SemiBold,
            ),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun PublisherPayoutCard(
    account: PublisherPayoutAccount,
    onDelete: () -> Unit,
) {
    val ops = GhostLineTheme.opsColors
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ops.cardBorder),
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
                    imageVector = account.parsedRail.icon(),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
                Column {
                    Text(
                        text = account.provider,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    )
                    Text(
                        text = "${account.maskedRef} · ${account.accountHolder}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (account.notes.isNotBlank()) {
                        Text(
                            text = account.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Remove payout destination",
                    tint = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun ChecklistStep(title: String, detail: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = "• $title",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = detail,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditPublisherRatesSheet(
    current: PublisherVaultConfig,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (PublisherVaultConfig) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var downloadRate by remember { mutableStateOf("%.2f".format(current.downloadRateCents / 100.0)) }
    var subRate by remember { mutableStateOf("%.2f".format(current.subscriptionMonthlyCents / 100.0)) }
    var hourRate by remember { mutableStateOf("%.2f".format(current.hourlyEngagementRateCents / 100.0)) }
    var currency by remember { mutableStateOf(current.currency) }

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
                Text("Estimate Rate Model", style = MaterialTheme.typography.headlineSmall)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("ZMW", "USD", "EUR", "GBP").forEach { code ->
                    CompactSelectChip(
                        label = code,
                        selected = currency == code,
                        onClick = { currency = code },
                    )
                }
            }

            OutlinedTextField(
                value = downloadRate,
                onValueChange = { downloadRate = it.take(10) },
                label = { Text("Per Unique Download ($currency)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = subRate,
                onValueChange = { subRate = it.take(10) },
                label = { Text("Per Monthly Subscriber ($currency)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = hourRate,
                onValueChange = { hourRate = it.take(10) },
                label = { Text("Per Active Hour ($currency)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Button(
                onClick = {
                    val dlCents = ((downloadRate.toDoubleOrNull() ?: 0.0) * 100).toLong().coerceAtLeast(0L)
                    val subCents = ((subRate.toDoubleOrNull() ?: 0.0) * 100).toLong().coerceAtLeast(0L)
                    val hrCents = ((hourRate.toDoubleOrNull() ?: 0.0) * 100).toLong().coerceAtLeast(0L)
                    onSave(
                        current.copy(
                            downloadRateCents = dlCents,
                            subscriptionMonthlyCents = subCents,
                            hourlyEngagementRateCents = hrCents,
                            currency = currency,
                        )
                    )
                },
                enabled = !isSaving,
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) {
                Text("Save Rate Estimates")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddPublisherPayoutSheet(
    defaultHolderName: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (PublisherPayoutInput) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var rail by remember { mutableStateOf(PaymentRail.MOBILE_MONEY) }
    var provider by remember { mutableStateOf("Airtel Money") }
    var holder by remember { mutableStateOf(defaultHolderName) }
    var rawRef by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val providerPresets = when (rail) {
        PaymentRail.MOBILE_MONEY -> listOf("Airtel Money", "MTN MoMo", "Zamtel Kwacha")
        PaymentRail.CARD -> listOf("Airtel Pay Card", "Visa Debit", "Mastercard")
        PaymentRail.BANK_TRANSFER -> listOf("Zanaco", "Stanbic", "FNB Zambia", "Absa")
    }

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
                Text("Add Masked Payout Destination", style = MaterialTheme.typography.headlineSmall)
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

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CompactSelectChip(
                    label = "Mobile Money",
                    selected = rail == PaymentRail.MOBILE_MONEY,
                    icon = Icons.Rounded.PhoneAndroid,
                    onClick = {
                        rail = PaymentRail.MOBILE_MONEY
                        provider = "Airtel Money"
                    },
                )
                CompactSelectChip(
                    label = "Card (Last 4)",
                    selected = rail == PaymentRail.CARD,
                    icon = Icons.Rounded.CreditCard,
                    onClick = {
                        rail = PaymentRail.CARD
                        provider = "Airtel Pay Card"
                    },
                )
                CompactSelectChip(
                    label = "Bank",
                    selected = rail == PaymentRail.BANK_TRANSFER,
                    icon = Icons.Rounded.AccountBalance,
                    onClick = {
                        rail = PaymentRail.BANK_TRANSFER
                        provider = "Zanaco"
                    },
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                providerPresets.forEach { p ->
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
                label = { Text("Provider / Card Label *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = holder,
                onValueChange = { if (it.length <= PaymentBounds.HOLDER_MAX) holder = it },
                label = { Text("Account Holder *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = rawRef,
                onValueChange = { rawRef = it.take(30); errorText = null },
                label = {
                    Text(
                        when (rail) {
                            PaymentRail.MOBILE_MONEY -> "Phone Suffix (Auto-Masked) *"
                            PaymentRail.CARD -> "Last 4 Digits ONLY *"
                            PaymentRail.BANK_TRANSFER -> "Account Suffix (Auto-Masked) *"
                        }
                    )
                },
                placeholder = { Text(if (rail == PaymentRail.CARD) "e.g., 4 digits only" else "e.g., last 3-4 digits") },
                supportingText = {
                    val masked = if (rawRef.isBlank()) "" else sanitizeMaskedPaymentRef(rail, rawRef)
                    Text(
                        if (masked.isNotBlank()) "Stored safely as: $masked"
                        else "Never enter full 16-digit card numbers, CVVs, or PINs."
                    )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(120) },
                label = { Text("Private Note (Optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Button(
                onClick = {
                    val masked = sanitizeMaskedPaymentRef(rail, rawRef)
                    when {
                        provider.trim().length < PaymentBounds.PROVIDER_MIN -> errorText = "Enter a provider name."
                        holder.trim().length < PaymentBounds.HOLDER_MIN -> errorText = "Enter an account holder name."
                        masked.length < PaymentBounds.REF_MIN -> errorText = "Enter at least 3-4 suffix digits."
                        Regex("[0-9]{13,}").containsMatchIn(masked) -> errorText = "Full card numbers are not permitted."
                        else -> onSave(
                            PublisherPayoutInput(
                                rail = rail,
                                provider = provider.trim(),
                                accountHolder = holder.trim(),
                                rawRef = rawRef,
                                notes = notes.trim(),
                            )
                        )
                    }
                },
                enabled = !isSaving,
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) {
                Text("Save Masked Destination")
            }
        }
    }
}

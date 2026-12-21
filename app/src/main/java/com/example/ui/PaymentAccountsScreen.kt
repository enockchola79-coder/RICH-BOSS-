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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.PaymentAccount
import com.example.data.PaymentAccountInput
import com.example.data.PaymentBounds
import com.example.data.PaymentProviders
import com.example.data.PaymentRail
import com.example.data.SupportedCurrency
import com.example.data.sanitizeMaskedPaymentRef
import com.example.ui.components.CompactSelectChip
import com.example.ui.components.ErrorDeckState
import com.example.ui.components.IconicBadgePill
import com.example.ui.components.IconicSectionLabel
import com.example.ui.components.PaymentRailPicker
import com.example.ui.components.currencyIcon
import com.example.ui.components.icon
import com.example.ui.theme.GhostLineTheme
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun PaymentAccountsScreen(
    viewModel: PaymentAccountsViewModel,
    defaultAccountHolder: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accountsState by viewModel.accountsState.collectAsStateWithLifecycle()
    val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var railFilter by remember { mutableStateOf<PaymentRail?>(null) }
    var showAddSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it) }
    }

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
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddSheet = true },
                icon = { Icon(Icons.Rounded.Add, contentDescription = "Add payment method") },
                text = {
                    Text(
                        text = "Add Account",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .navigationBarsPadding()
                    .testTag("fab_add_payment_account"),
            )
        },
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 880.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = 112.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "payments_header") {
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
                            modifier = Modifier.testTag("payments_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            IconicSectionLabel(
                                icon = Icons.Rounded.AccountBalanceWallet,
                                text = "UNIVERSAL PAYOUT & PAYMENT WALLET",
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "Banks, MoMo & Cards",
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                // Security / PCI honesty banner
                item(key = "payments_security_banner") {
                    val ops = GhostLineTheme.opsColors
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = ops.completedContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, ops.completed.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = ops.completed,
                                modifier = Modifier.size(22.dp),
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Safe Masked References Only",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ops.completed,
                                )
                                Text(
                                    text = "Your private wallet stores only masked references (like •••• 4242 or a mobile money number) — never full card numbers, CVVs, or PINs. Live payouts and charges require connecting a licensed payment processor.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }

                // Supported networks overview
                item(key = "supported_networks") {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, GhostLineTheme.opsColors.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            IconicSectionLabel(
                                icon = Icons.Rounded.Public,
                                text = "SUPPORTED NETWORKS",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            SupportedNetworkRow(
                                icon = Icons.Rounded.PhoneAndroid,
                                title = "Mobile Money",
                                detail = "MTN MoMo, Airtel Money, Zamtel Kwacha, M-Pesa, Orange Money, Tigo Pesa, EcoCash, Wave & any others",
                            )
                            SupportedNetworkRow(
                                icon = Icons.Rounded.AccountBalance,
                                title = "All Banks",
                                detail = "Zanaco, Stanbic, Absa, FNB, Standard Chartered, Access, Indo Zambia, Atlas Mara, Ecobank, UBA & any bank",
                            )
                            SupportedNetworkRow(
                                icon = Icons.Rounded.CreditCard,
                                title = "Bank Cards",
                                detail = "Visa, Mastercard, Verve, Amex & UnionPay (last-4 masked reference only)",
                            )
                        }
                    }
                }

                // Rail filter chips
                item(key = "rail_filters") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CompactSelectChip(
                            label = "All",
                            selected = railFilter == null,
                            icon = Icons.Rounded.ViewList,
                            onClick = { railFilter = null },
                        )
                        PaymentRail.entries.forEach { rail ->
                            CompactSelectChip(
                                label = rail.label,
                                selected = railFilter == rail,
                                icon = rail.icon(),
                                onClick = { railFilter = if (railFilter == rail) null else rail },
                            )
                        }
                    }
                }

                when (val state = accountsState) {
                    is UiState.Loading -> item(key = "pay_loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(48.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator()
                        }
                    }

                    is UiState.Error -> item(key = "pay_error") {
                        ErrorDeckState(message = state.message, onRetry = viewModel::retry)
                    }

                    is UiState.Success -> {
                        val filtered = if (railFilter == null) {
                            state.data
                        } else {
                            state.data.filter { it.parsedRail == railFilter }
                        }

                        if (filtered.isEmpty()) {
                            item(key = "pay_empty") {
                                Surface(
                                    shape = MaterialTheme.shapes.large,
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, GhostLineTheme.opsColors.cardBorder),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AccountBalanceWallet,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(40.dp),
                                        )
                                        Text(
                                            text = if (railFilter == null) "No Saved Accounts Yet" else "No ${railFilter!!.label} Saved",
                                            style = MaterialTheme.typography.titleLarge,
                                        )
                                        Text(
                                            text = "Save your MTN MoMo, Airtel Money, Zamtel Kwacha, bank account, or masked card reference for faster royalties, trades, and ads.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Button(
                                            onClick = { showAddSheet = true },
                                            modifier = Modifier.testTag("empty_add_payment_button"),
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Add Payment Account")
                                        }
                                    }
                                }
                            }
                        } else {
                            items(items = filtered, key = { it.id }) { account ->
                                PaymentAccountCard(
                                    account = account,
                                    onTogglePreferred = { viewModel.togglePreferred(account) },
                                    onDelete = { viewModel.deleteAccount(account.id) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        AddPaymentAccountSheet(
            defaultAccountHolder = defaultAccountHolder,
            isSaving = isMutating,
            onDismiss = { showAddSheet = false },
            onSave = { input ->
                viewModel.addAccount(input) { ok ->
                    if (ok) showAddSheet = false
                }
            },
        )
    }
}

@Composable
private fun SupportedNetworkRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    detail: String,
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp),
        )
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PaymentAccountCard(
    account: PaymentAccount,
    onTogglePreferred: () -> Unit,
    onDelete: () -> Unit,
) {
    val ops = GhostLineTheme.opsColors
    val rail = account.parsedRail
    val accent = when (rail) {
        PaymentRail.MOBILE_MONEY -> ops.pending
        PaymentRail.BANK_TRANSFER -> ops.inProgress
        PaymentRail.CARD -> MaterialTheme.colorScheme.primary
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (account.preferredAccount) 1.5.dp else 1.dp,
            color = if (account.preferredAccount) accent.copy(alpha = 0.65f) else ops.cardBorder,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("payment_account_card_${account.id}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    IconicBadgePill(
                        icon = rail.icon(),
                        text = rail.shortLabel.uppercase(),
                        containerColor = accent.copy(alpha = 0.14f),
                        contentColor = accent,
                    )
                    if (account.preferredAccount) {
                        IconicBadgePill(
                            icon = Icons.Rounded.Star,
                            text = "PREFERRED",
                            containerColor = ops.completedContainer,
                            contentColor = ops.completed,
                        )
                    }
                }
                Text(
                    text = account.currency,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = account.provider,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = account.maskedRef,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = accent,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onTogglePreferred,
                        modifier = Modifier.testTag("toggle_preferred_${account.id}"),
                    ) {
                        Icon(
                            imageVector = if (account.preferredAccount) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = if (account.preferredAccount) "Unset preferred account" else "Set as preferred account",
                            tint = if (account.preferredAccount) ops.completed else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_account_${account.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Remove payment method",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = account.accountHolder,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (account.countryLabel.isNotBlank()) {
                    Text(
                        text = "· ${account.countryLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddPaymentAccountSheet(
    defaultAccountHolder: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (PaymentAccountInput) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var rail by remember { mutableStateOf(PaymentRail.MOBILE_MONEY) }
    var provider by remember { mutableStateOf(PaymentProviders.MOBILE_MONEY.first()) }
    var accountHolder by remember { mutableStateOf(defaultAccountHolder) }
    var rawRef by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf(SupportedCurrency.ZMW) }
    var countryLabel by remember { mutableStateOf("") }
    var preferred by remember { mutableStateOf(true) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val previewMasked = remember(rail, rawRef) {
        if (rawRef.isBlank()) "" else sanitizeMaskedPaymentRef(rail, rawRef)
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Add Payment Account", style = MaterialTheme.typography.headlineSmall)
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

            PaymentRailPicker(
                title = "Select Rail & Provider",
                selectedRail = rail,
                selectedProvider = provider,
                onRailChange = { rail = it; errorText = null },
                onProviderChange = { provider = it; errorText = null },
            )

            OutlinedTextField(
                value = accountHolder,
                onValueChange = { if (it.length <= PaymentBounds.HOLDER_MAX) accountHolder = it; errorText = null },
                label = { Text("Account Holder Name *") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("payment_holder_input"),
            )

            OutlinedTextField(
                value = rawRef,
                onValueChange = { rawRef = it.take(40); errorText = null },
                label = {
                    Text(
                        when (rail) {
                            PaymentRail.MOBILE_MONEY -> "Mobile Money Number / Handle *"
                            PaymentRail.BANK_TRANSFER -> "Account Number (Auto-Masked) *"
                            PaymentRail.CARD -> "Last 4 Digits of Card Only *"
                        }
                    )
                },
                placeholder = {
                    Text(
                        when (rail) {
                            PaymentRail.MOBILE_MONEY -> "e.g., 0977 123 456"
                            PaymentRail.BANK_TRANSFER -> "e.g., last 4 digits or account #"
                            PaymentRail.CARD -> "e.g., 4242 (never CVV or PIN)"
                        }
                    )
                },
                supportingText = {
                    val text = when {
                        previewMasked.isNotBlank() -> "Stored safely as: $previewMasked (never stores CVV or PIN)"
                        rail == PaymentRail.CARD -> "Enter only the last 4 digits. Never enter full card numbers, CVVs, or PINs."
                        rail == PaymentRail.BANK_TRANSFER -> "Long account numbers are automatically masked to the last 4 digits."
                        else -> "Supports MTN MoMo, Airtel Money, Zamtel Kwacha, and any other mobile wallet."
                    }
                    Text(text)
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (rail == PaymentRail.CARD) KeyboardType.Number else KeyboardType.Phone
                ),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("payment_ref_input"),
            )

            IconicSectionLabel(icon = currencyIcon(), text = "Primary Currency")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SupportedCurrency.entries.forEach { cur ->
                    CompactSelectChip(
                        label = "${cur.symbol} ${cur.code}",
                        selected = currency == cur,
                        onClick = { currency = cur },
                    )
                }
            }

            OutlinedTextField(
                value = countryLabel,
                onValueChange = { if (it.length <= PaymentBounds.COUNTRY_MAX) countryLabel = it },
                label = { Text("Country / Region (Optional)") },
                placeholder = { Text("e.g., Zambia, Kenya, Nigeria, Global") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Set as Preferred", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Pinned at the top of your private wallet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = preferred, onCheckedChange = { preferred = it })
            }

            Button(
                onClick = {
                    val trimmedProvider = provider.trim()
                    val trimmedHolder = accountHolder.trim()
                    val masked = sanitizeMaskedPaymentRef(rail, rawRef)
                    when {
                        trimmedProvider.length < PaymentBounds.PROVIDER_MIN ->
                            errorText = "Enter a bank, mobile money network, or card brand."
                        trimmedHolder.length < PaymentBounds.HOLDER_MIN ->
                            errorText = "Enter the account holder name."
                        masked.length < PaymentBounds.REF_MIN ->
                            errorText = when (rail) {
                                PaymentRail.CARD -> "Enter the last 4 digits of the card."
                                else -> "Enter a valid wallet number or account reference."
                            }
                        else -> onSave(
                            PaymentAccountInput(
                                rail = rail,
                                provider = trimmedProvider,
                                accountHolder = trimmedHolder,
                                rawRef = rawRef,
                                currency = currency,
                                countryLabel = countryLabel.trim(),
                                preferredAccount = preferred,
                            )
                        )
                    }
                },
                enabled = !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_payment_account_button"),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Text("Save Masked Account")
                }
            }
        }
    }
}

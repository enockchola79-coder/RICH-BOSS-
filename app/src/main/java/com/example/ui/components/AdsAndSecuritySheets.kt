package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.ViewStream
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ai.AdCopyDraft
import com.example.data.AdCampaignInput
import com.example.data.AdPlacement
import com.example.data.AdStatus
import com.example.data.PaymentProviders
import com.example.data.PaymentRail
import com.example.data.SecurityReportInput
import com.example.data.SecurityReportType
import com.example.data.SecuritySeverity
import com.example.data.SupportedCurrency
import com.example.data.parseAmountToCents
import com.example.ui.AiUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdEditorSheet(
    defaultBusinessName: String,
    aiDraftState: AiUiState<AdCopyDraft>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onGenerateAiCopy: (business: String, offer: String, audience: String, placement: AdPlacement) -> Unit,
    onLaunch: (AdCampaignInput) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var businessName by remember { mutableStateOf(defaultBusinessName) }
    var productBrief by remember { mutableStateOf("") }
    var headline by remember { mutableStateOf("") }
    var bodyCopy by remember { mutableStateOf("") }
    var audience by remember { mutableStateOf("Artists & business buyers") }
    var placement by remember { mutableStateOf(AdPlacement.MARKETPLACE_FEED) }
    var budgetText by remember { mutableStateOf("50.00") }
    var currency by remember { mutableStateOf(SupportedCurrency.USD) }
    var ctaLabel by remember { mutableStateOf("View Offer") }
    var ctaUrl by remember { mutableStateOf("") }
    var fundingRail by remember { mutableStateOf(PaymentRail.MOBILE_MONEY) }
    var fundingProvider by remember { mutableStateOf(PaymentProviders.MOBILE_MONEY.first()) }
    var launchActive by remember { mutableStateOf(true) }
    var errorText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(aiDraftState) {
        if (aiDraftState is AiUiState.Success) {
            headline = aiDraftState.data.headline
            bodyCopy = aiDraftState.data.bodyCopy
            ctaLabel = aiDraftState.data.ctaLabel
        }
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
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Create Sponsored Ad", style = MaterialTheme.typography.headlineSmall)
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

            OutlinedTextField(
                value = businessName,
                onValueChange = { businessName = it },
                label = { Text("Brand / Business Name *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = productBrief,
                onValueChange = { productBrief = it },
                label = { Text("What are you promoting? (for AI Ad Writer)") },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedButton(
                onClick = {
                    if (productBrief.trim().length < 3) {
                        errorText = "Describe what you are promoting first to generate AI ad copy."
                    } else {
                        errorText = null
                        onGenerateAiCopy(businessName, productBrief, audience, placement)
                    }
                },
                enabled = aiDraftState !is AiUiState.Loading,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("generate_ad_copy_button"),
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (aiDraftState is AiUiState.Loading) "Writing Ad Copy…" else "Generate Ad Copy with AI")
            }

            if (aiDraftState is AiUiState.Error) {
                Text(aiDraftState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            } else if (aiDraftState is AiUiState.Success && aiDraftState.data.audienceTip.isNotBlank()) {
                Text(
                    text = "Tip: ${aiDraftState.data.audienceTip}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            OutlinedTextField(
                value = headline,
                onValueChange = { headline = it; errorText = null },
                label = { Text("Ad Headline *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("ad_headline_input"),
            )

            OutlinedTextField(
                value = bodyCopy,
                onValueChange = { bodyCopy = it; errorText = null },
                label = { Text("Ad Body Copy *") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth().testTag("ad_body_input"),
            )

            OutlinedTextField(
                value = audience,
                onValueChange = { audience = it },
                label = { Text("Target Audience *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            IconicSectionLabel(icon = Icons.Rounded.ViewStream, text = "Placement Slot")
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AdPlacement.entries.forEach { slot ->
                    CompactSelectChip(
                        label = slot.label,
                        selected = placement == slot,
                        icon = slot.icon(),
                        onClick = { placement = slot },
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = budgetText,
                    onValueChange = { budgetText = it },
                    label = { Text("Budget (${currency.code})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = ctaLabel,
                    onValueChange = { ctaLabel = it },
                    label = { Text("Button Label *") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            IconicSectionLabel(icon = currencyIcon(), text = "Currency")
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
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

            PaymentRailPicker(
                title = "Funding Method (Bank / MoMo / Card)",
                selectedRail = fundingRail,
                selectedProvider = fundingProvider,
                onRailChange = { fundingRail = it },
                onProviderChange = { fundingProvider = it },
            )

            OutlinedTextField(
                value = ctaUrl,
                onValueChange = { ctaUrl = it; errorText = null },
                label = { Text("Destination Link (https://)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CompactSelectChip(
                    label = "Publish Active",
                    selected = launchActive,
                    icon = Icons.Rounded.PlayCircle,
                    onClick = { launchActive = true },
                )
                CompactSelectChip(
                    label = "Save as Draft",
                    selected = !launchActive,
                    icon = Icons.Rounded.EditNote,
                    onClick = { launchActive = false },
                )
            }

            Button(
                onClick = {
                    val cents = parseAmountToCents(budgetText)
                    val trimmedUrl = ctaUrl.trim()
                    when {
                        headline.trim().length < 3 -> errorText = "Headline must be at least 3 characters."
                        bodyCopy.trim().length < 5 -> errorText = "Ad copy must be at least 5 characters."
                        audience.trim().length < 2 -> errorText = "Enter a target audience."
                        ctaLabel.trim().length < 2 -> errorText = "Enter a button label."
                        cents == null -> errorText = "Enter a valid budget amount."
                        trimmedUrl.isNotEmpty() && !trimmedUrl.startsWith("https://", true) && !trimmedUrl.startsWith("http://", true) ->
                            errorText = "Destination link must start with https:// or http://."
                        else -> onLaunch(
                            AdCampaignInput(
                                advertiserName = businessName,
                                headline = headline,
                                bodyCopy = bodyCopy,
                                targetAudience = audience,
                                placement = placement,
                                budgetCents = cents,
                                currency = currency,
                                ctaLabel = ctaLabel,
                                ctaUrl = trimmedUrl,
                                status = if (launchActive) AdStatus.ACTIVE else AdStatus.DRAFT,
                                fundingRail = fundingRail,
                                fundingProvider = fundingProvider.trim(),
                            )
                        )
                    }
                },
                enabled = !isSaving,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("launch_ad_button"),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Text(if (launchActive) "Launch Sponsored Ad" else "Save Draft")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecurityReportSheet(
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (SecurityReportInput) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var subject by remember { mutableStateOf("") }
    var reportType by remember { mutableStateOf(SecurityReportType.ROYALTY_DISPUTE) }
    var severity by remember { mutableStateOf(SecuritySeverity.HIGH) }
    var details by remember { mutableStateOf("") }
    var refId by remember { mutableStateOf("") }
    var evidenceUrl by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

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
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("File Security / Rights Report", style = MaterialTheme.typography.headlineSmall)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            if (errorText != null) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.errorContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(errorText.orEmpty(), color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(12.dp))
                }
            }

            IconicSectionLabel(icon = Icons.Rounded.Security, text = "Report Category")
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SecurityReportType.entries.forEach { t ->
                    CompactSelectChip(
                        label = t.label,
                        selected = reportType == t,
                        icon = t.icon(),
                        onClick = { reportType = t },
                    )
                }
            }

            IconicSectionLabel(icon = Icons.Rounded.PriorityHigh, text = "Severity")
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SecuritySeverity.entries.forEach { s ->
                    CompactSelectChip(
                        label = s.label,
                        selected = severity == s,
                        icon = s.icon(),
                        onClick = { severity = s },
                    )
                }
            }

            OutlinedTextField(
                value = subject,
                onValueChange = { subject = it; errorText = null },
                label = { Text("Subject *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("report_subject_input"),
            )

            OutlinedTextField(
                value = refId,
                onValueChange = { refId = it },
                label = { Text("ISRC, Listing ID, or Order Reference") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = evidenceUrl,
                onValueChange = { evidenceUrl = it; errorText = null },
                label = { Text("Evidence Link (https://)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = details,
                onValueChange = { details = it; errorText = null },
                label = { Text("Describe the issue (min 10 characters) *") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth().testTag("report_details_input"),
            )

            Button(
                onClick = {
                    val trimmedUrl = evidenceUrl.trim()
                    when {
                        subject.trim().length < 3 -> errorText = "Subject must be at least 3 characters."
                        details.trim().length < 10 -> errorText = "Please provide at least 10 characters of detail."
                        trimmedUrl.isNotEmpty() && !trimmedUrl.startsWith("https://", true) && !trimmedUrl.startsWith("http://", true) ->
                            errorText = "Evidence link must start with https:// or http://."
                        else -> onSubmit(
                            SecurityReportInput(
                                subject = subject,
                                reportType = reportType,
                                severity = severity,
                                details = details,
                                referenceId = refId,
                                evidenceUrl = trimmedUrl,
                            )
                        )
                    }
                },
                enabled = !isSaving,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("submit_report_button"),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Text("Submit Protected Report")
                }
            }
        }
    }
}

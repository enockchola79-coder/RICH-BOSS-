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
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ExternalMarketplaces
import com.example.data.ListingCategory
import com.example.data.ListingStatus
import com.example.data.ListingType
import com.example.data.MarketplaceListing
import com.example.data.MarketplaceListingInput
import com.example.data.MediaAttachment
import com.example.data.MediaAttachmentBounds
import com.example.data.PaymentRail
import com.example.data.SupportedCurrency
import com.example.data.parseAmountToCents
import com.example.ui.theme.GhostLineTheme
import com.example.ui.theme.JetBrainsMonoFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListingEditorSheet(
    defaultSellerName: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (MarketplaceListingInput) -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var sellerName by remember { mutableStateOf(defaultSellerName) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var listingType by remember { mutableStateOf(ListingType.SELL) }
    var category by remember { mutableStateOf(ListingCategory.ART_LICENSE) }
    var priceText by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf(SupportedCurrency.USD) }
    var terms by remember { mutableStateOf("Escrow verification recommended before digital delivery.") }
    var proofUrl by remember { mutableStateOf("") }
    var platformTag by remember { mutableStateOf("") }
    var isPublic by remember { mutableStateOf(true) }
    var acceptedRails by remember { mutableStateOf(PaymentRail.entries.toSet()) }
    var mediaAttachments by remember { mutableStateOf<List<MediaAttachment>>(emptyList()) }
    var coverThumbBase64 by remember { mutableStateOf("") }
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
                    Icon(Icons.Rounded.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Upload Product / Service", style = MaterialTheme.typography.headlineSmall)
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

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ListingType.entries.forEach { t ->
                    CompactSelectChip(
                        label = t.label,
                        selected = listingType == t,
                        icon = t.icon(),
                        onClick = { listingType = t },
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it; errorText = null },
                label = { Text("Listing Title *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("listing_title_input"),
            )

            OutlinedTextField(
                value = sellerName,
                onValueChange = { sellerName = it },
                label = { Text("Public Business / Artist Name (No Email/Phone)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            IconicSectionLabel(icon = Icons.Rounded.Category, text = "Product / Service Category")
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ListingCategory.entries.forEach { cat ->
                    CompactSelectChip(
                        label = cat.label,
                        selected = category == cat,
                        icon = cat.icon(),
                        onClick = { category = cat },
                    )
                }
            }

            MediaUploadPickerCard(
                title = "Upload Product / Service Media",
                bucket = MediaAttachmentBounds.BUCKET_MARKETPLACE,
                attachments = mediaAttachments,
                onAttachmentsChanged = { updated, coverB64 ->
                    mediaAttachments = updated
                    coverThumbBase64 = coverB64
                },
                allowDocuments = true,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("Price (${currency.code})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("listing_price_input"),
                )
                OutlinedTextField(
                    value = platformTag,
                    onValueChange = { platformTag = it },
                    label = { Text("Channel / Platform") },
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

            AcceptedRailsPicker(
                selectedRails = acceptedRails,
                onToggleRail = { rail ->
                    acceptedRails = if (rail in acceptedRails) {
                        if (acceptedRails.size > 1) acceptedRails - rail else acceptedRails
                    } else {
                        acceptedRails + rail
                    }
                },
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Offer Details / Deliverables") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = terms,
                onValueChange = { terms = it },
                label = { Text("License & Escrow Agreement Terms") },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )

            IconicSectionLabel(icon = Icons.Rounded.Public, text = "Connect Online Marketplace (Optional)")
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ExternalMarketplaces.QUICK_CHIPS.forEach { mp ->
                    CompactSelectChip(
                        label = mp.shortName,
                        selected = platformTag.equals(mp.name, ignoreCase = true),
                        icon = externalMarketplaceIcon(mp),
                        onClick = {
                            platformTag = mp.name
                        },
                    )
                }
            }

            val matchedPlatform = remember(platformTag, proofUrl) {
                ExternalMarketplaces.matchByUrl(proofUrl) ?: ExternalMarketplaces.matchByTag(platformTag)
            }

            OutlinedTextField(
                value = proofUrl,
                onValueChange = { proofUrl = it; errorText = null },
                label = { Text("Online Listing / Product Link (https://)") },
                placeholder = { Text("e.g., https://www.facebook.com/marketplace/item/…") },
                leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("listing_link_input"),
            )

            if (proofUrl.isNotBlank()) {
                ExternalPlatformLinkBadge(
                    rawUrl = proofUrl,
                    showDetail = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (matchedPlatform != null && proofUrl.isBlank()) {
                OutlinedButton(
                    onClick = { openSafePlatformUrl(context, matchedPlatform.sellUrl) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Open ${matchedPlatform.name} to Copy Link")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Public Marketplace Visibility", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Only verified signed-in members can browse listings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = isPublic, onCheckedChange = { isPublic = it })
            }

            Button(
                onClick = {
                    val cents = parseAmountToCents(priceText)
                    val trimmedUrl = proofUrl.trim()
                    when {
                        title.trim().length < 2 -> errorText = "Enter a listing title (at least 2 characters)."
                        cents == null -> errorText = "Enter a valid price amount."
                        trimmedUrl.isNotEmpty() && !trimmedUrl.startsWith("https://", true) && !trimmedUrl.startsWith("http://", true) ->
                            errorText = "Verification link must start with https:// or http://."
                        else -> onSubmit(
                            MarketplaceListingInput(
                                sellerName = sellerName,
                                title = title,
                                description = description,
                                listingType = listingType,
                                category = category,
                                priceCents = cents,
                                currency = currency,
                                licenseTerms = terms,
                                proofUrl = trimmedUrl,
                                platformTag = platformTag,
                                status = ListingStatus.ACTIVE,
                                isPublic = isPublic,
                                acceptedRails = acceptedRails.toList(),
                                mediaAttachments = mediaAttachments,
                                coverThumbBase64 = coverThumbBase64,
                            )
                        )
                    }
                },
                enabled = !isSaving,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("publish_listing_button"),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Text("Publish Listing")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfferSheet(
    listing: MarketplaceListing,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirmOffer: (String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var note by remember { mutableStateOf("") }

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
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = GhostLineTheme.opsColors.completed)
                Text("Start Protected Trade", style = MaterialTheme.typography.headlineSmall)
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, GhostLineTheme.opsColors.cardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(listing.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = listing.formattedPrice,
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text("Counterparty: ${listing.sellerName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (listing.licenseTerms.isNotBlank()) {
                        Text("Terms: ${listing.licenseTerms}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Surface(
                shape = MaterialTheme.shapes.small,
                color = GhostLineTheme.opsColors.completedContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = GhostLineTheme.opsColors.completed, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Price & parties lock permanently in the trade audit log. Record your escrow reference before delivery.",
                        style = MaterialTheme.typography.bodySmall,
                        color = GhostLineTheme.opsColors.completed,
                    )
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Offer Note / Delivery Expectations") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth().testTag("offer_note_input"),
            )

            Button(
                onClick = { onConfirmOffer(note) },
                enabled = !isSaving,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("confirm_offer_button"),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Text("Send Protected Offer")
                }
            }
        }
    }
}

@Composable
fun TradeNoteActionDialog(
    title: String,
    label: String,
    placeholder: String,
    confirmText: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var value by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                label = { Text(label) },
                placeholder = { Text(placeholder) },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(onClick = { onConfirm(value) }) {
                Text(confirmText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PaymentProviders
import com.example.data.PaymentRail
import com.example.ui.theme.GhostLineTheme

@Composable
fun PaymentRailPicker(
    title: String,
    selectedRail: PaymentRail,
    selectedProvider: String,
    onRailChange: (PaymentRail) -> Unit,
    onProviderChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val presets = PaymentProviders.forRail(selectedRail)
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IconicSectionLabel(icon = Icons.Rounded.AccountBalanceWallet, text = title)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PaymentRail.entries.forEach { rail ->
                CompactSelectChip(
                    label = rail.label,
                    selected = selectedRail == rail,
                    icon = rail.icon(),
                    onClick = {
                        onRailChange(rail)
                        if (selectedProvider !in PaymentProviders.forRail(rail)) {
                            onProviderChange(PaymentProviders.forRail(rail).first())
                        }
                    },
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            presets.forEach { provider ->
                CompactSelectChip(
                    label = provider,
                    selected = selectedProvider == provider,
                    onClick = { onProviderChange(provider) },
                )
            }
        }
        OutlinedTextField(
            value = selectedProvider,
            onValueChange = { if (it.length <= 60) onProviderChange(it) },
            label = {
                Text(
                    when (selectedRail) {
                        PaymentRail.MOBILE_MONEY -> "Mobile Money Network (MTN, Airtel, Zamtel, etc.)"
                        PaymentRail.BANK_TRANSFER -> "Bank Name (Any Bank)"
                        PaymentRail.CARD -> "Card Brand (Visa, Mastercard, Verve, etc.)"
                    }
                )
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun AcceptedRailsPicker(
    selectedRails: Set<PaymentRail>,
    onToggleRail: (PaymentRail) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        IconicSectionLabel(
            icon = Icons.Rounded.AccountBalanceWallet,
            text = "Accepted Payment Methods",
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PaymentRail.entries.forEach { rail ->
                CompactSelectChip(
                    label = rail.label,
                    selected = rail in selectedRails,
                    icon = rail.icon(),
                    onClick = { onToggleRail(rail) },
                )
            }
        }
    }
}

@Composable
fun EscrowPaymentDialog(
    onDismiss: () -> Unit,
    onConfirm: (rail: PaymentRail, provider: String, escrowRef: String) -> Unit,
) {
    var rail by remember { mutableStateOf(PaymentRail.MOBILE_MONEY) }
    var provider by remember { mutableStateOf("MTN MoMo") }
    var reference by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = GhostLineTheme.opsColors.completed)
                Spacer(Modifier.width(8.dp))
                Text("Verify Escrow Payment")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PaymentRailPicker(
                    title = "Select Payment Method",
                    selectedRail = rail,
                    selectedProvider = provider,
                    onRailChange = { rail = it },
                    onProviderChange = { provider = it },
                )
                OutlinedTextField(
                    value = reference,
                    onValueChange = { if (it.length <= 120) reference = it },
                    label = { Text("Transaction / Receipt Reference") },
                    placeholder = { Text("e.g., MOMO-ZM-88412 or BANK-REF-901") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = GhostLineTheme.opsColors.completedContainer.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, GhostLineTheme.opsColors.completed.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Enter only your receipt reference—never enter card CVVs, full card numbers, or mobile money PINs.",
                        style = MaterialTheme.typography.bodySmall,
                        color = GhostLineTheme.opsColors.completed,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(rail, provider.ifBlank { rail.label }, reference) },
            ) {
                Text("Save Verification")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
